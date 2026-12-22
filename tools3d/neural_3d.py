"""One-shot multi-view neural reconstruction wrapper.

1) Hunyuan3D-2mv (turbo, 4 views) -> detailed shape
2) photo back-projection (all 4-6 views) -> vertex colors
Prints logs to stdout; exit 0 only if a valid GLB was produced.
"""
import argparse
import os
import shutil
import subprocess
import sys

RT = os.path.dirname(os.path.abspath(__file__))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--inputs", nargs="+", required=True)
    ap.add_argument("--output", required=True)
    ap.add_argument("--octree", type=int, default=256)
    ap.add_argument("--steps", type=int, default=5)
    ap.add_argument("--guidance", type=float, default=5.0)
    ap.add_argument("--seed", type=int, default=1234)
    args = ap.parse_args()
    if len(args.inputs) < 4:
        print("[neural] need at least 4 views (front/back/left/right)", flush=True)
        sys.exit(2)
    out = os.path.abspath(args.output)
    raw = out + ".raw.glb"
    try:
        if os.path.exists(raw):
            os.remove(raw)
    except OSError:
        pass

    print("[neural] step 1/2 Hunyuan3D-2mv shape generation...", flush=True)
    cmd = [sys.executable, "-u", os.path.join(RT, "hunyuan_shape.py"),
           "--inputs"] + args.inputs[:4] + [
           "--output", raw,
           "--octree", str(args.octree),
           "--steps", str(args.steps),
           "--guidance", str(args.guidance),
           "--seed", str(args.seed)]
    rc = subprocess.call(cmd)
    if rc != 0 or not os.path.exists(raw) or os.path.getsize(raw) < 2000:
        print("[neural] shape generation failed (exit %s)" % rc, flush=True)
        sys.exit(3)

    print("[neural] step 2/2 project real photos onto the mesh...", flush=True)
    cmd = [sys.executable, "-u", os.path.join(RT, "hunyuan_texture.py"),
           "--mesh", raw, "--inputs"] + args.inputs[:6] + ["--output", out]
    rc = subprocess.call(cmd)
    if rc != 0 or not os.path.exists(out) or os.path.getsize(out) < 2000:
        print("[neural] texture projection failed (exit %s); fallback to untextured shape" % rc, flush=True)
        shutil.copyfile(raw, out)
    try:
        os.remove(raw)
    except OSError:
        pass
    print("[neural] done: %s (%.1f MB)" % (out, os.path.getsize(out) / 1e6), flush=True)


if __name__ == "__main__":
    main()
