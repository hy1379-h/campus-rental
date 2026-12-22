package com.campusrent.service;

import com.campusrent.db.Db;
import com.campusrent.model.Item;
import com.campusrent.model.ItemPhoto;
import com.campusrent.repo.ItemPhotoRepo;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * 可选的 3D 重建：把物品第 1 张实拍图（正面）交给本机 TripoSR 推理，产出 GLB。
 * 推理在后台单线程执行，不阻塞发布请求；失败时物品页自动回退到实拍照片。
 */
public final class Model3dService {

    public static final String NONE = "NONE";
    public static final String GENERATING = "GENERATING";
    public static final String READY = "READY";
    public static final String FAILED = "FAILED";
    public static final String DEMO = "DEMO";

    private static final Set<Long> RUNNING = ConcurrentHashMap.newKeySet();
    private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "model3d-worker");
        t.setDaemon(true);
        return t;
    });

    private Model3dService() {
    }

    private static String setting(String property, String env, String fallback) {
        String v = System.getProperty(property);
        if (v != null && !v.trim().isEmpty()) {
            return v.trim();
        }
        v = System.getenv(env);
        if (v != null && !v.trim().isEmpty()) {
            return v.trim();
        }
        return fallback;
    }

    public static File modelDir() {
        String d = setting("campus.model.dir", "CAMPUS_3D_MODEL_DIR", "data/models");
        File dir = new File(d);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static String pythonPath() {
        String fallback = "python";
        File local = new File("../_ai3d/venv/Scripts/python.exe");
        if (local.exists()) {
            fallback = local.getAbsolutePath();
        } else {
            File home = new File(System.getProperty("user.home"), "triposr_runtime/venv/Scripts/python.exe");
            if (home.exists()) {
                fallback = home.getAbsolutePath();
            }
        }
        return setting("campus.model3d.python", "CAMPUS_3D_PYTHON", fallback);
    }

    public static String scriptPath() {
        String fallback = new File(System.getProperty("user.home"), "triposr_runtime/run_infer.py").getAbsolutePath();
        return setting("campus.model3d.script", "CAMPUS_3D_SCRIPT", fallback);
    }

    public static String visualHullScript() {
        String fallback = new File(System.getProperty("user.home"), "triposr_runtime/visual_hull.py").getAbsolutePath();
        return setting("campus.model3d.hullScript", "CAMPUS_3D_HULL_SCRIPT", fallback);
    }

    /** Hunyuan3D-2mv 多视角神经重建的 Python 环境（独立 venv，不污染 TripoSR 环境）。 */
    public static String neuralPython() {
        String fallback = new File(System.getProperty("user.home"), "hy3d_runtime/venv/Scripts/python.exe").getAbsolutePath();
        return setting("campus.model3d.neuralPython", "CAMPUS_3D_NEURAL_PYTHON", fallback);
    }

    /** Hunyuan3D-2mv + 实拍照片投影着色 的一站式脚本。 */
    public static String neuralScript() {
        String fallback = new File(System.getProperty("user.home"), "hy3d_runtime/neural_3d.py").getAbsolutePath();
        return setting("campus.model3d.neuralScript", "CAMPUS_3D_NEURAL_SCRIPT", fallback);
    }

    public static boolean neuralAvailable() {
        return new File(neuralPython()).isFile() && new File(neuralScript()).isFile();
    }

    public static boolean isRunning(long itemId) {
        return RUNNING.contains(itemId);
    }

    public static File resolveModelFile(Item item) {
        if (item == null || !item.isModelReady()) {
            return null;
        }
        String name = item.getModel3dFile();
        if (name == null || name.isEmpty() || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0 || name.contains("..")) {
            return null;
        }
        File f = new File(modelDir(), name);
        return f.isFile() ? f : null;
    }

    /** 被服务重启打断的 GENERATING 任务：恢复为 FAILED，让主人可以重试。 */
    public static boolean resetIfStale(Item item) {
        if (item != null && item.isModelGenerating() && !isRunning(item.getId())) {
            updateStatus(item.getId(), FAILED, "");
            return true;
        }
        return false;
    }

    public static boolean available() {
        return neuralAvailable() || (new File(pythonPath()).isFile()
                && (new File(scriptPath()).isFile() || new File(visualHullScript()).isFile()));
    }

    /**
     * 开始一次后台重建。使用第 1 张实拍图（正面）作为重建主图，其余照片保留在实拍环视中。
     */
    public static boolean start(Item item) {
        if (item == null) {
            return false;
        }
        final long itemId = item.getId();
        if (RUNNING.contains(itemId)) {
            return false;
        }
        List<ItemPhoto> photos = ItemPhotoRepo.byItem(itemId);
        if (photos.isEmpty()) {
            updateStatus(itemId, FAILED, "");
            return false;
        }
        final List<File> inputs = new ArrayList<File>();
        // sort_no 就是角度槽位：0 正面 1 背面 2 左侧 3 右侧 4 顶部 5 底面 6/7 细节
        File[] slots = new File[8];
        for (ItemPhoto ph : photos) {
            int sn = ph.getSortNo();
            if (sn < 0 || sn > 7 || slots[sn] != null) {
                continue;
            }
            File f = PhotoService.resolveItemPhoto(itemId, ph.getFileName(), false);
            if (f != null && f.isFile()) {
                slots[sn] = f;
            }
        }
        boolean coreReady = slots[0] != null && slots[1] != null && slots[2] != null && slots[3] != null;
        if (coreReady) {
            // 四个必需角度齐全：按 正面/背面/左侧/右侧/顶部/底面 的顺序交给多视角引擎
            for (int i = 0; i < 6; i++) {
                if (slots[i] != null) {
                    inputs.add(slots[i]);
                }
            }
        } else {
            // 角度不齐：用第一张可用照片（优先正面）做单图重建
            for (int i = 0; i < 8; i++) {
                if (slots[i] != null) {
                    inputs.add(slots[i]);
                    break;
                }
            }
        }
        if (inputs.isEmpty()) {
            updateStatus(itemId, FAILED, "");
            return false;
        }
        RUNNING.add(itemId);
        try {
            updateStatus(itemId, GENERATING, "");
        } catch (RuntimeException ex) {
            RUNNING.remove(itemId);
            throw ex;
        }
        POOL.submit(() -> run(itemId, inputs));
        return true;
    }

    private static void run(long itemId, List<File> inputs) {
        File out = new File(modelDir(), "item-" + itemId + ".glb");
        File tmp = new File(modelDir(), "item-" + itemId + ".tmp.glb");
        File log = new File(modelDir(), "item-" + itemId + ".log");
        try {
            tmp.delete();
            if (out.exists()) {
                out.delete();
            }
            try (FileWriter fw = new FileWriter(log, false)) {
                fw.write("[model3d] item " + itemId + ", views=" + inputs.size() + "\n");
            }
            boolean ok = false;
            if (inputs.size() >= 4) {
                // 1) 优先用 Hunyuan3D-2mv（4 视角）做神经重建；2) 失败/环境不可用时回退到 visual hull
                if (neuralAvailable()) {
                    appendLog(log, "\n[engine] Hunyuan3D-2mv 多视角神经重建（约 1–2 分钟，首次加载模型较慢；失败会自动回退）\n");
                    List<String> cmd = new ArrayList<String>();
                    cmd.add(neuralPython());
                    cmd.add("-u");
                    cmd.add(neuralScript());
                    cmd.add("--inputs");
                    for (File f : inputs) {
                        cmd.add(f.getAbsolutePath());
                    }
                    cmd.add("--output");
                    cmd.add(tmp.getAbsolutePath());
                    cmd.add("--octree");
                    cmd.add(setting("campus.model3d.neural.octree", "CAMPUS_3D_NEURAL_OCTREE", "256"));
                    cmd.add("--steps");
                    cmd.add(setting("campus.model3d.neural.steps", "CAMPUS_3D_NEURAL_STEPS", "5"));
                    cmd.add("--seed");
                    cmd.add(setting("campus.model3d.neural.seed", "CAMPUS_3D_NEURAL_SEED", "1234"));
                    ok = runProcess(cmd, log, 8 * 60);
                    if (!ok || !tmp.isFile() || tmp.length() < 2000) {
                        appendLog(log, "\n[engine] 神经重建不可用或失败，自动回退到 visual hull 轮廓重建...\n");
                        try {
                            tmp.delete();
                        } catch (RuntimeException ignore) {
                        }
                        ok = false;
                    }
                } else {
                    appendLog(log, "\n[engine] 未发现 Hunyuan3D 运行环境，使用 visual hull 轮廓重建\n");
                }
                if (!ok && new File(visualHullScript()).isFile() && new File(pythonPath()).isFile()) {
                    appendLog(log, "\n[engine] visual hull 多视角轮廓重建\n");
                    List<String> cmd = new ArrayList<String>();
                    cmd.add(pythonPath());
                    cmd.add("-u");
                    cmd.add(visualHullScript());
                    cmd.add("--inputs");
                    for (File f : inputs) {
                        cmd.add(f.getAbsolutePath());
                    }
                    cmd.add("--output");
                    cmd.add(tmp.getAbsolutePath());
                    cmd.add("--resolution");
                    cmd.add(setting("campus.model3d.hull.resolution", "CAMPUS_3D_HULL_RESOLUTION", "224"));
                    cmd.add("--sigma");
                    cmd.add("1.5");
                    cmd.add("--smooth");
                    cmd.add(setting("campus.model3d.hull.smooth", "CAMPUS_3D_HULL_SMOOTH", "10"));
                    ok = runProcess(cmd, log, 4 * 60);
                }
                if (!ok) {
                    throw new IllegalStateException("多视角 3D 重建失败（神经与轮廓引擎都未成功）");
                }
            } else {
                // 少于 4 个视角：单图 TripoSR 重建
                if (!new File(pythonPath()).isFile()) {
                    throw new IllegalStateException("找不到 3D 推理环境: " + pythonPath());
                }
                if (!new File(scriptPath()).isFile()) {
                    throw new IllegalStateException("找不到推理脚本: " + scriptPath());
                }
                appendLog(log, "\n[engine] 单图 TripoSR 重建（照片少于 4 张）\n");
                List<String> cmd = new ArrayList<String>();
                cmd.add(pythonPath());
                cmd.add("-u");
                cmd.add(scriptPath());
                cmd.add("--input");
                cmd.add(inputs.get(0).getAbsolutePath());
                cmd.add("--output");
                cmd.add(tmp.getAbsolutePath());
                cmd.add("--resolution");
                cmd.add(setting("campus.model3d.resolution", "CAMPUS_3D_RESOLUTION", "112"));
                cmd.add("--chunk");
                cmd.add("4096");
                ok = runProcess(cmd, log, 10 * 60);
                if (!ok) {
                    throw new IllegalStateException("单图 3D 重建失败");
                }
            }
            if (!tmp.isFile() || tmp.length() < 2000) {
                throw new IllegalStateException("没有产出有效的 GLB 文件");
            }
            Files.move(tmp.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
            updateStatus(itemId, READY, out.getName());
        } catch (Throwable ex) {
            appendLog(log, "\n[ERROR] " + ex + "\n");
            try {
                if (out.exists()) {
                    out.delete();
                }
                updateStatus(itemId, FAILED, "");
            } catch (RuntimeException ignore) {
            }
        } finally {
            try {
                if (tmp.exists()) {
                    tmp.delete();
                }
            } catch (RuntimeException ignore) {
            }
            RUNNING.remove(itemId);
        }
    }

    private static void appendLog(File log, String text) {
        try (FileWriter fw = new FileWriter(log, true)) {
            fw.write(text);
        } catch (IOException ignore) {
        }
    }

    /** 运行子进程并把 stdout/stderr 追加到日志；带超时，避免卡死占用后台线程。 */
    private static boolean runProcess(List<String> cmd, File log, int timeoutSeconds) {
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            pb.directory(new File(System.getProperty("user.dir")));
            pb.redirectOutput(ProcessBuilder.Redirect.appendTo(log));
            File hf = new File(modelDir(), "hf");
            if (!hf.exists()) {
                hf.mkdirs();
            }
            pb.environment().put("HF_HOME", hf.getAbsolutePath());
            pb.environment().put("PYTHONIOENCODING", "utf-8");
            pb.environment().put("PYTHONUTF8", "1");
            pb.environment().put("PYTHONUNBUFFERED", "1");
            Process p = pb.start();
            boolean finished = p.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
                p.waitFor(10, TimeUnit.SECONDS);
                appendLog(log, "\n[timeout] 超过 " + timeoutSeconds + " 秒，已终止\n");
                return false;
            }
            return p.exitValue() == 0;
        } catch (Exception ex) {
            appendLog(log, "\n[process error] " + ex + "\n");
            return false;
        }
    }

    public static void updateStatus(long itemId, String status, String file) {
        Db.update("UPDATE items SET model3d_status = ?, model3d_file = ? WHERE id = ?",
                status, file == null ? "" : file, itemId);
    }
}
