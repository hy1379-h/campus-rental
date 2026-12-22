import argparse, os, sys, time, json

ROOT = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(ROOT, "TripoSR"))

def log(msg):
    print(msg, flush=True)

def remove_background_u2net(pil_image, model_path):
    """用 U2Net 抠掉背景，只保留主体，避免把桌面/环境也重建成模型。"""
    import numpy as np
    import onnxruntime as ort
    from PIL import Image

    img = pil_image.convert("RGB")
    w, h = img.size
    small = img.resize((320, 320), Image.LANCZOS)
    arr = np.asarray(small).astype(np.float32) / 255.0
    arr = (arr - np.array([0.485, 0.456, 0.406], dtype=np.float32)) / np.array([0.229, 0.224, 0.225], dtype=np.float32)
    arr = np.transpose(arr, (2, 0, 1))[None, :, :, :].astype(np.float32)
    sess = ort.InferenceSession(model_path, providers=["CPUExecutionProvider"])
    inp = sess.get_inputs()[0].name
    out = sess.run(None, {inp: arr})[0]
    pred = out[0][0].astype(np.float32)
    mn, mx = float(pred.min()), float(pred.max())
    pred = (pred - mn) / (mx - mn + 1e-8)
    mask = Image.fromarray((pred * 255).astype(np.uint8)).resize((w, h), Image.LANCZOS)
    alpha = np.asarray(mask).astype(np.float32) / 255.0
    alpha = np.clip((alpha - 0.06) / 0.88, 0.0, 1.0)
    rgb = np.asarray(img)
    rgba = np.dstack([rgb, (alpha * 255).astype(np.uint8)])
    return Image.fromarray(rgba, "RGBA")

def prepare_foreground(rgba, ratio=0.85, out_size=512):
    """把前景裁出来、居中放进正方形，并铺 50% 灰底（与 TripoSR 官方预处理一致）。"""
    import numpy as np
    from PIL import Image

    alpha = np.asarray(rgba)[:, :, 3]
    ys, xs = np.where(alpha > 16)
    if len(xs) == 0 or len(ys) == 0:
        return None
    x0, x1, y0, y1 = int(xs.min()), int(xs.max()) + 1, int(ys.min()), int(ys.max()) + 1
    crop = rgba.crop((x0, y0, x1, y1))
    cw, ch = crop.size
    side = max(1, int(round(max(cw, ch) / ratio)))
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    canvas.paste(crop, ((side - cw) // 2, (side - ch) // 2), crop)
    canvas = canvas.resize((out_size, out_size), Image.LANCZOS)
    a = np.asarray(canvas).astype(np.float32) / 255.0
    arr = a[:, :, :3] * a[:, :, 3:4] + (1.0 - a[:, :, 3:4]) * 0.5
    return arr.astype(np.float32)

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--input", required=True)
    ap.add_argument("--output", required=True)
    ap.add_argument("--resolution", type=int, default=112)
    ap.add_argument("--chunk", type=int, default=4096)
    ap.add_argument("--size", type=float, default=2.0)
    ap.add_argument("--threads", type=int, default=0)
    ap.add_argument("--no-remove-bg", action="store_true")
    ap.add_argument("--bg-model", default=os.path.join(ROOT, "u2net.onnx"))
    args = ap.parse_args()

    import numpy as np
    import torch
    from PIL import Image

    threads = args.threads or min(8, max(2, os.cpu_count() or 4))
    torch.set_num_threads(threads)
    log("[1/4] loading model (threads=%d)" % threads)
    t0 = time.time()
    from tsr.system import TSR
    model = TSR.from_pretrained(ROOT, config_name="config.yaml", weight_name="model.ckpt")
    model.renderer.set_chunk_size(args.chunk)
    model.to("cpu")
    model.eval()
    log("[1/4] model loaded in %.1fs" % (time.time() - t0))

    image = Image.open(args.input).convert("RGB")
    arr = None
    if not args.no_remove_bg and os.path.isfile(args.bg_model):
        log("[2/4] removing background with U2Net")
        tbg = time.time()
        try:
            rgba = remove_background_u2net(image, args.bg_model)
            arr = prepare_foreground(rgba, 0.85, 512)
            log("[2/4] background removed in %.1fs" % (time.time() - tbg))
        except Exception as ex:
            log("[2/4] background removal failed: %s; fallback to original image" % ex)
            arr = None
    if arr is None:
        # 没有抠图模型或关闭抠图时：原图居中铺灰底，仍交给 TripoSR 重建
        if max(image.size) > 768:
            r = 768.0 / max(image.size)
            image = image.resize((max(1, int(image.width * r)), max(1, int(image.height * r))), Image.LANCZOS)
        arr = np.asarray(image).astype(np.float32) / 255.0
        log("[2/4] using original image (%dx%d)" % (image.width, image.height))
    log("[2/4] encoding image")
    t1 = time.time()
    with torch.no_grad():
        scene_codes = model([arr], device="cpu")
    log("[2/4] encoded in %.1fs" % (time.time() - t1))

    log("[3/4] extracting mesh at resolution %d" % args.resolution)
    t2 = time.time()
    with torch.no_grad():
        meshes = model.extract_mesh(scene_codes, True, resolution=args.resolution)
    mesh = meshes[0]
    log("[3/4] mesh extracted in %.1fs: %d vertices, %d faces" % (time.time() - t2, len(mesh.vertices), len(mesh.faces)))

    import trimesh
    # TripoSR 原始输出已经是 Y 轴朝上，与 Three.js 一致，不需要再套 Gradio 的坐标转换

    # 顶点色整理：有些版本输出 0-255，有些输出 0-1
    try:
        vc = mesh.visual.vertex_colors
        arrc = np.asarray(vc)
        if arrc.dtype != np.uint8:
            arrc = arrc.astype(np.float32)
            if arrc.max() <= 1.01:
                arrc = arrc * 255.0
            mesh.visual.vertex_colors = np.clip(arrc, 0, 255).astype(np.uint8)
    except Exception as ex:
        log("color normalize skipped: %s" % ex)

    # 居中、缩放到统一大小，底部落在 y=0
    b = mesh.bounds
    ext = b[1] - b[0]
    s = args.size / max(float(ext[0]), float(ext[1]), float(ext[2]), 1e-6)
    mesh.apply_scale(s)
    b = mesh.bounds
    c = (b[0] + b[1]) / 2.0
    mesh.apply_translation([-c[0], -b[0][1], -c[2]])

    out = args.output
    os.makedirs(os.path.dirname(out), exist_ok=True)
    mesh.export(out, file_type="glb")
    log("[4/4] saved %s (%.2f MB, %.1fs total)" % (out, os.path.getsize(out) / 1e6, time.time() - t0))

if __name__ == "__main__":
    main()
