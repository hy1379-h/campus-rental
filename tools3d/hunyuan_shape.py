"""
Hunyuan3D-2mv (turbo, 4-view) shape generation for campus-rental.

Inputs (in order): front, back, left, right (top/bottom/detail images are ignored).
Runs on NVIDIA GPU (>= 6GB VRAM recommended); loads weights from local runtime models/.
Outputs a GLB (shape only, no AI texture yet).
"""
import argparse
import os
import sys
import time
import gc

RT = os.path.dirname(os.path.abspath(__file__))
os.environ.setdefault("HY3DGEN_MODELS", os.path.join(RT, "models"))
os.environ.setdefault("HF_HOME", os.path.join(RT, "hf_cache"))
os.environ.setdefault("HF_HUB_OFFLINE", "1")
os.environ.setdefault("TRANSFORMERS_OFFLINE", "1")
os.environ.setdefault("PYTORCH_CUDA_ALLOC_CONF", "expandable_segments:True")
os.environ.setdefault("PYTHONIOENCODING", "utf-8")
# U2Net helper lives in the existing TripoSR runtime (uses onnxruntime + PIL only)
TRIPOSR_RT = os.environ.get("CAMPUS_TRIPOSR_RUNTIME", os.path.join(os.path.expanduser("~"), "triposr_runtime"))
sys.path.insert(0, TRIPOSR_RT)


def log(msg):
    print(msg, flush=True)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--inputs", nargs="+", required=True, help="front back left right [top bottom] images")
    ap.add_argument("--output", required=True)
    ap.add_argument("--steps", type=int, default=5)
    ap.add_argument("--guidance", type=float, default=5.0)
    ap.add_argument("--octree", type=int, default=256)
    ap.add_argument("--seed", type=int, default=1234)
    ap.add_argument("--chunks", type=int, default=20000)
    ap.add_argument("--u2net", default=os.path.join(TRIPOSR_RT, "u2net.onnx"))
    ap.add_argument("--no-mask", action="store_true")
    ap.add_argument("--no-flashvdm", action="store_true")
    args = ap.parse_args()

    t0 = time.time()
    names = ["front", "back", "left", "right"]
    paths = args.inputs[:4]
    if len(paths) < 1:
        raise SystemExit("at least one view image required")
    log("[1/4] preparing %d view images" % len(paths))
    from PIL import Image
    images = {}
    if not args.no_mask:
        from run_infer import remove_background_u2net
    for i, p in enumerate(paths):
        im = Image.open(p).convert("RGB")
        if args.no_mask:
            rgba = im.convert("RGBA")
        else:
            rgba = remove_background_u2net(im, args.u2net)
        images[names[i]] = rgba
        log("  %s: %s -> %s" % (names[i], os.path.basename(p), rgba.size))
    log("[1/4] images ready in %.1fs" % (time.time() - t0))

    import torch
    if not torch.cuda.is_available():
        raise SystemExit("CUDA is not available: " + torch.__version__)
    log("[2/4] torch %s | GPU: %s | free VRAM %.2f GB" % (
        torch.__version__, torch.cuda.get_device_name(0),
        torch.cuda.mem_get_info()[1] / 1e9))
    from hy3dgen.shapegen import Hunyuan3DDiTFlowMatchingPipeline

    t1 = time.time()
    log("[2/4] loading Hunyuan3D-2mv turbo weights (this can take a minute)...")
    pipeline = Hunyuan3DDiTFlowMatchingPipeline.from_pretrained(
        "tencent/Hunyuan3D-2mv",
        subfolder="hunyuan3d-dit-v2-mv-turbo",
        variant="fp16",
        use_safetensors=True,
        device="cuda",
    )
    allocated = torch.cuda.memory_allocated() / 1e9
    log("[2/4] loaded in %.1fs, VRAM allocated %.2f GB" % (time.time() - t1, allocated))
    if not args.no_flashvdm:
        log("[2/4] enabling FlashVDM decoder (turbo VAE, mc surfaces)...")
        pipeline.enable_flashvdm(mc_algo="mc")
        gc.collect()
        torch.cuda.empty_cache()
        log("[2/4] VRAM allocated after flashvdm %.2f GB, reserved %.2f GB" % (
            torch.cuda.memory_allocated() / 1e9, torch.cuda.memory_reserved() / 1e9))

    log("[3/4] generating shape: %d steps, guidance %.1f, octree %d..." % (args.steps, args.guidance, args.octree))
    t2 = time.time()
    generator = torch.Generator().manual_seed(args.seed)
    mesh = pipeline(
        image=images,
        num_inference_steps=args.steps,
        guidance_scale=args.guidance,
        generator=generator,
        octree_resolution=args.octree,
        num_chunks=args.chunks,
        output_type="trimesh",
        enable_pbar=False,
    )[0]
    log("[3/4] generated in %.1fs: %d vertices, %d faces" % (time.time() - t2, len(mesh.vertices), len(mesh.faces)))

    import numpy as np
    import trimesh
    # 统一为 Y-up、底部 y=0、最长边 2.0（与现有 viewer 的取景一致）
    b = mesh.bounds
    ext = b[1] - b[0]
    sc = 2.0 / float(max(ext[0], ext[1], ext[2], 1e-6))
    mesh.apply_scale(sc)
    b = mesh.bounds
    c = (b[0] + b[1]) / 2.0
    mesh.apply_translation([-c[0], -b[0][1], -c[2]])
    os.makedirs(os.path.dirname(args.output) or ".", exist_ok=True)
    # 清掉材质/纹理，保留纯几何；颜色由后续贴图或 viewer 默认材质决定
    try:
        mesh.visual = trimesh.visual.ColorVisuals(mesh)
    except Exception:
        pass
    mesh.export(args.output, file_type="glb")
    log("[4/4] saved %s (%.1f KB, %.1fs total)" % (args.output, os.path.getsize(args.output) / 1024.0, time.time() - t0))


if __name__ == "__main__":
    main()
