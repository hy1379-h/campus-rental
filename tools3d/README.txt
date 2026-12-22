3D 重建脚本（运行时副本）

实际运行时位于：
  - Python 环境：..\_ai3d\venv\Scripts\python.exe（Python 3.11 + CPU 版 torch + transformers 等）
  - 推理脚本与权重：%USERPROFILE%\triposr_runtime\
      run_infer.py       单图 TripoSR 重建（照片 < 4 张时使用）
      visual_hull.py     多视角轮廓重建（照片 >= 4 张时使用，前 4~6 张按 正面/背面/左侧/右侧/顶部/底面 排序）
      model.ckpt         TripoSR 权重（约 1.6GB）
      dino_local\        DINO ViT-B/16 权重
      u2net.onnx         U2Net 抠图模型（约 168MB）
  - 本目录是脚本副本，便于随源码阅读/答辩讲解，不参与 Java 构建。

Java 侧入口：com.campusrent.service.Model3dService
  - 可通过 -Dcampus.model3d.python=... / -Dcampus.model3d.script=... / -Dcampus.model3d.hullScript=... 覆盖路径
  - 未配置推理环境时，发布与拍照展示仍可用；3D 生成会失败并回退到实拍照片。
  - 生成结果存放在项目 data/models/ 下，item-<id>.glb。

多视角重建算法（visual_hull.py）：
  U2Net 抠出 6 张图主体 -> 按 宽/高/长 共享物理轴自动对齐比例（底面照片横拍会自动旋转 90°）-> 6 个正交视角轮廓在 224^3 体素上取交集
  -> marching cubes 提取网格 -> Taubin 平滑去台阶 -> 按顶点法线加权融合多视角实拍像素着色 -> 居中缩放导出 GLB。
  局限：要求同一物品、正前/正后/正左/正右/正上/正下、主体居中；近似正交假设；对透明、强反光、
  细长结构、凹陷/镂空不擅长，表面会偏方块。



--- 多视角神经重建（Hunyuan3D-2mv，2026-12 新增）---
运行时（独立环境，不依赖 _ai3d）：
  C:\Users\hy060\hy3d_runtime\
    venv\                     Python 3.11 + torch 2.5.1+cu124 + transformers 4.49 / diffusers 0.32.2 等
    models\tencent\Hunyuan3D-2mv\hunyuan3d-dit-v2-mv-turbo\   model.fp16.safetensors (4.7GB) + config.yaml
    models\tencent\Hunyuan3D-2\hunyuan3d-vae-v2-0-turbo\       model.fp16.safetensors (0.39GB) + config.yaml
    neural_3d.py              入口：先用 4 视角 (front/back/left/right) 跑 Hunyuan3D-2mv 出白模，
                              再把 4~6 张实拍照片反投影成顶点色；单次约 2–3 分钟（8GB 显存可跑，256 octree，5 steps，FlashVDM；视内存/负载）
    hunyuan_shape.py          形状生成（hy3dgen.shapegen.Hunyuan3DDiTFlowMatchingPipeline）
    hunyuan_texture.py        实拍反投影着色（复用 visual_hull 的归一化 / 视角约定）
  - 需要 NVIDIA 显卡 + CUDA torch；本机 RTX 4060 Laptop 8GB 实测占用约 6.8GB VRAM，模型加载约 52–111s（视内存压力），形状生成约 11–13s，实拍反投影约 23–30s。
  - 显存不足 / 环境缺失时，Model3dService 会自动回退 visual hull（见上），不会让发布失败。
  - 因为 8GB 显存无法跑 16GB 的 Hunyuan3D-Paint 贴图模型，这里用“神经形状 + 实拍照片投影着色”的折中方案；
    颜色来自真实照片，不是 AI 生成纹理。

  - 浏览器端优化：hunyuan_texture.py 默认先剔除退化三角形，再用 fast-simplification 把网格简化到约 14 万面（70k 顶点），然后做照片反投影着色；GLB 从约 10.5MB 降到约 3.6MB，页面渲染更轻。

  - 额外依赖：fast-simplification==0.1.7（已装入 hy3d_runtime venv）。

