"""
Texture a normalized Y-up mesh (from hunyuan_shape.py) by back-projecting the
same front/back/left/right/top/bottom photos (U2Net-masked) onto its vertices.
Reuses the alignment / view-convention helpers from visual_hull.py.
"""
import argparse
import math
import os
import sys
import time

import numpy as np
import trimesh

TRIPOSR_RT = os.environ.get("CAMPUS_TRIPOSR_RUNTIME", os.path.join(os.path.expanduser("~"), "triposr_runtime"))
sys.path.insert(0, TRIPOSR_RT)
import visual_hull as vh


def log(msg):
    print(msg, flush=True)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--mesh", required=True)
    ap.add_argument("--inputs", nargs="+", required=True)
    ap.add_argument("--output", required=True)
    ap.add_argument("--u2net", default=os.path.join(TRIPOSR_RT, "u2net.onnx"))
    ap.add_argument("--flip-z", action="store_true", help="if the neural mesh has front along -z")
    ap.add_argument("--faces", type=int, default=140000, help="simplify for the web viewer; 0 disables")
    args = ap.parse_args()
    t0 = time.time()
    raw = {}
    for i, p in enumerate(args.inputs[:6]):
        raw[vh.VIEWS[i]] = vh.load_raw(p, args.u2net)
    views = vh.build_canvases(raw, S=256, fill=0.86)
    bottom_rotated = False
    if "bottom" in raw and "top" in raw:
        at = raw["top"]["w"] / float(raw["top"]["h"])
        ab = raw["bottom"]["w"] / float(raw["bottom"]["h"])
        bottom_rotated = abs(math.log(ab * at)) < abs(math.log(ab / at))
    # extents of the photo silhouettes in the shared canvas coordinate (-1..1)
    meas = {"x": [], "y": [], "z": []}
    axes = dict(vh.AXES)
    if bottom_rotated:
        axes["bottom"] = ("z", "x")
    for v, vd in raw.items():
        a1, a2 = axes[v]
        meas[a1].append(vd["w"])
        meas[a2].append(vd["h"])
    D = {k: float(np.mean(v)) for k, v in meas.items() if v}
    mx = max(D.values())
    U = {k: 0.86 * v / mx for k, v in D.items()}

    mesh = trimesh.load(args.mesh, force="mesh", process=True)
    # Hunyuan 的 marching-cubes 输出里约一半是零面积退化三角形，先剔除（画面不变）
    mesh.update_faces(mesh.nondegenerate_faces())
    mesh.remove_unreferenced_vertices()
    before = len(mesh.faces)
    if args.faces and before > args.faces:
        # 浏览器端实时渲染 54 万面太重，用二次误差简化到约 14 万面，再做照片反投影着色
        try:
            import fast_simplification
            v0 = np.ascontiguousarray(mesh.vertices, dtype=np.float32)
            f0 = np.ascontiguousarray(mesh.faces, dtype=np.int32)
            red = max(0.0, min(0.98, 1.0 - args.faces / float(before)))
            v2, f2 = fast_simplification.simplify(v0, f0, target_reduction=red)
            if len(v2) > 100 and len(f2) > 100:
                mesh = trimesh.Trimesh(vertices=v2, faces=f2, process=True)
                log("[tex] mesh simplified: %d -> %d faces" % (before, len(mesh.faces)))
            else:
                log("[tex] simplify returned invalid mesh; keep %d faces" % before)
        except Exception as ex:
            log("[tex] simplify failed (%s); keep %d faces" % (ex, before))
    v = np.asarray(mesh.vertices, dtype=np.float64)
    n = np.asarray(mesh.vertex_normals, dtype=np.float32)
    b = mesh.bounds
    ext = b[1] - b[0]
    cy = (b[0][1] + b[1][1]) / 2.0
    kx = U["x"] / max(ext[0] / 2.0, 1e-6)
    ky = U["y"] / max(ext[1] / 2.0, 1e-6)
    kz = U["z"] / max(ext[2] / 2.0, 1e-6)
    log("[tex] mesh %.0f verts, extents %.3f %.3f %.3f, canvas U x=%.2f y=%.2f z=%.2f" % (
        len(v), ext[0], ext[1], ext[2], U["x"], U["y"], U["z"]))

    # normalized coords for sampling
    X = v[:, 0] * kx
    Y = (v[:, 1] - cy) * ky
    Z = v[:, 2] * kz
    if args.flip_z:
        Z = -Z
    acc = np.zeros((len(v), 3), dtype=np.float32)
    wsum = np.zeros(len(v), dtype=np.float32)
    for name, vd in views.items():
        d = np.clip(n @ np.array(vh.CAM_DIR[name], dtype=np.float32), 0.0, None) ** 2
        if name == "front":
            u, w = X, Y
        elif name == "back":
            u, w = -X, Y
        elif name == "left":
            u, w = Z, Y
        elif name == "right":
            u, w = -Z, Y
        elif name == "top":
            u, w = X, -Z
        else:  # bottom
            u, w = (Z, X) if bottom_rotated else (X, Z)
        inside, ix, iy = vh.sample_mask(vd, u.astype(np.float32), w.astype(np.float32))
        wt = np.where(inside, d, 0.0).astype(np.float32)
        acc += vd["rgb"][iy, ix] * wt[:, None]
        wsum += wt
    colors = np.full((len(v), 3), 0.72, dtype=np.float32)
    ok = wsum > 1e-6
    colors[ok] = acc[ok] / wsum[ok, None]
    mesh.visual = trimesh.visual.ColorVisuals(mesh, vertex_colors=np.hstack([
        np.clip(colors * 255, 0, 255).astype(np.uint8), np.full((len(v), 1), 255, dtype=np.uint8)]))
    mesh.export(args.output, file_type="glb")
    log("[tex] saved %s (%.1f MB, %.1fs)" % (args.output, os.path.getsize(args.output) / 1e6, time.time() - t0))


if __name__ == "__main__":
    main()
