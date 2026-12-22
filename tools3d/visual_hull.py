"""
多视角轮廓重建（visual hull / shape-from-silhouette）。

输入顺序：正面、背面、左侧、右侧、顶部、底面（缺少的视角可跳过）。
1. U2Net 抠出每张图的主体轮廓（透明 PNG 则直接用 alpha）
2. 自动估计各视角的相对比例（按 长/宽/高 的共享物理轴做最小二乘对齐），并自动识别底面照片是否旋转 90°
3. 在三维体素上做“所有视角轮廓的交集”切割
4. 提取网格，并用对应视角的实拍像素给顶点上色
完全本机 CPU 运行；不需要大模型权重，只需要 u2net.onnx。
"""
import argparse
import math
import os
import sys
import time

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, ROOT)

VIEWS = ["front", "back", "left", "right", "top", "bottom"]
CAM_DIR = {
    "front": (0, 0, 1), "back": (0, 0, -1),
    "left": (-1, 0, 0), "right": (1, 0, 0),
    "top": (0, 1, 0), "bottom": (0, -1, 0),
}
# 每个视角图片的两个像素轴分别对应世界坐标的哪两个轴（左上角为 w→axis1, h→axis2）
AXES = {
    "front": ("x", "y"), "back": ("x", "y"),
    "left": ("z", "y"), "right": ("z", "y"),
    "top": ("x", "z"), "bottom": ("x", "z"),
}


def log(msg):
    print(msg, flush=True)


def load_raw(path, bg_model):
    """抠图并裁到主体 bbox，返回原始像素尺寸下的裁剪图与 bbox 宽高。"""
    from run_infer import remove_background_u2net

    im = Image.open(path)
    alpha = None
    if im.mode in ("RGBA", "LA"):
        a = np.asarray(im.convert("RGBA"))[:, :, 3]
        if a.min() < 250:
            alpha = a
    if alpha is not None:
        rgb = np.asarray(im.convert("RGBA"))[:, :, :3]
        mask = alpha > 40
        log("  %s: using transparent alpha as mask" % os.path.basename(path))
    else:
        rgba = remove_background_u2net(im.convert("RGB"), bg_model)
        arr = np.asarray(rgba)
        rgb = arr[:, :, :3]
        mask = arr[:, :, 3] > 110
        log("  %s: U2Net mask" % os.path.basename(path))

    ys, xs = np.where(mask)
    if len(xs) == 0:
        raise ValueError("没有识别到主体: " + path)
    x0, x1, y0, y1 = int(xs.min()), int(xs.max()) + 1, int(ys.min()), int(ys.max()) + 1
    return {
        "mask": mask[y0:y1, x0:x1],
        "rgb": rgb[y0:y1, x0:x1],
        "w": x1 - x0,
        "h": y1 - y0,
    }


def build_canvases(raw, S=256, fill=0.86):
    """
    统一各视角比例：物理上 宽=x、高=y、长=z。
    front/back: w=x, h=y; left/right: w=z, h=y; top: w=x, h=z;
    bottom 通常会被横着拍：自动判断 w 对应 x 还是 z。
    """
    rotated_bottom = False
    if "bottom" in raw and "top" in raw:
        at = raw["top"]["w"] / float(raw["top"]["h"])
        ab = raw["bottom"]["w"] / float(raw["bottom"]["h"])
        rotated_bottom = abs(math.log(ab * at)) < abs(math.log(ab / at))
        log("  bottom orientation: %s" % ("rotated 90deg" if rotated_bottom else "same as top"))
    axes = dict(AXES)
    if rotated_bottom:
        axes["bottom"] = ("z", "x")

    # 1) 各轴原始像素尺寸的均值 -> 相对物理比例
    meas = {"x": [], "y": [], "z": []}
    for v, vd in raw.items():
        a1, a2 = axes[v]
        meas[a1].append(vd["w"])
        meas[a2].append(vd["h"])
    D = {k: float(np.mean(v)) for k, v in meas.items() if v}

    # 2) 每个视角自身的像素缩放系数（把本视角的像素统一到同一“物理像素”）
    s = {}
    for v, vd in raw.items():
        a1, a2 = axes[v]
        s[v] = 0.5 * (D[a1] / vd["w"] + D[a2] / vd["h"])

    # 3) 统一到画布：最长物理轴占 fill*S
    scaled = {"x": [], "y": [], "z": []}
    for v, vd in raw.items():
        a1, a2 = axes[v]
        scaled[a1].append(vd["w"] * s[v])
        scaled[a2].append(vd["h"] * s[v])
    g = fill * S / max(float(np.mean(v)) for v in scaled.values() if v)

    out = {}
    for v, vd in raw.items():
        sc = s[v] * g
        w = vd["w"]
        h = vd["h"]
        nw, nh = max(1, int(round(w * sc))), max(1, int(round(h * sc)))
        padx = (S - nw) // 2
        pady = (S - nh) // 2
        mcrop = Image.fromarray((vd["mask"].astype(np.uint8) * 255)).resize((nw, nh), Image.LANCZOS)
        mcanvas = Image.new("L", (S, S), 0)
        mcanvas.paste(mcrop, (padx, pady))
        rcrop = Image.fromarray(vd["rgb"]).resize((nw, nh), Image.LANCZOS)
        rcanvas = Image.new("RGB", (S, S), (128, 128, 128))
        rcanvas.paste(rcrop, (padx, pady))
        out[v] = {
            "mask": np.asarray(mcanvas) > 100,
            "rgb": np.asarray(rcanvas).astype(np.float32) / 255.0,
            "S": S,
            "raw": (w, h),
            "canvas": (nw, nh),
        }
    return out


def proj_uv(view, x, y, z, bottom_rotated=False):
    if view == "front":
        return x, y
    if view == "back":
        return -x, y
    if view == "left":
        return z, y
    if view == "right":
        return -z, y
    if view == "top":
        return x, -z
    if view == "bottom":
        return (z, x) if bottom_rotated else (x, z)
    raise ValueError(view)


def sample_mask(vd, u, v):
    S = vd["S"]
    ix = np.floor((u * 0.5 + 0.5) * S).astype(np.int32)
    iy = np.floor((1.0 - (v * 0.5 + 0.5)) * S).astype(np.int32)
    inside = (u >= -1) & (u <= 1) & (v >= -1) & (v <= 1)
    ix = np.clip(ix, 0, S - 1)
    iy = np.clip(iy, 0, S - 1)
    return inside & vd["mask"][iy, ix], ix, iy


def taubin_smooth(verts, faces, iterations=6, lamb=0.5, mu=-0.53):
    """Taubin 平滑：去掉 marching cubes 的台阶感，同时基本保持体积。"""
    import scipy.sparse as sp
    n = len(verts)
    f = np.asarray(faces, dtype=np.int64)
    rows = np.concatenate([f[:, 0], f[:, 1], f[:, 2], f[:, 1], f[:, 2], f[:, 0]])
    cols = np.concatenate([f[:, 1], f[:, 2], f[:, 0], f[:, 0], f[:, 1], f[:, 2]])
    adj = sp.coo_matrix((np.ones(len(rows), dtype=np.float32), (rows, cols)), shape=(n, n)).tocsr()
    adj.data[:] = 1.0
    deg = np.asarray(adj.sum(axis=1)).ravel()
    deg[deg == 0] = 1.0
    inv = sp.diags(1.0 / deg)
    v = np.asarray(verts, dtype=np.float32).copy()
    for _ in range(iterations):
        avg = inv.dot(adj.dot(v))
        v += lamb * (avg - v)
        avg = inv.dot(adj.dot(v))
        v += mu * (avg - v)
    return v.astype(np.float64)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--inputs", nargs="+", required=True, help="front back left right [top bottom] 顺序的图片")
    ap.add_argument("--output", required=True)
    ap.add_argument("--bg-model", default=os.path.join(ROOT, "u2net.onnx"))
    ap.add_argument("--resolution", type=int, default=160)
    ap.add_argument("--sigma", type=float, default=0.95)
    ap.add_argument("--smooth", type=int, default=8, help="Taubin 平滑迭代次数，0 为关闭")
    ap.add_argument("--no-blend", action="store_true", help="关闭多视角颜色融合")
    ap.add_argument("--size", type=float, default=2.0)
    args = ap.parse_args()

    t0 = time.time()
    n = len(args.inputs)
    log("[1/4] loading %d views" % n)
    raw = {}
    for i, p in enumerate(args.inputs[:6]):
        raw[VIEWS[i]] = load_raw(p, args.bg_model)
    if len(raw) < 2:
        raise ValueError("至少需要 2 个视角")
    log("[1/4] masks ready in %.1fs" % (time.time() - t0))

    views = build_canvases(raw)
    bottom_rotated = "bottom" in views and proj_uv("bottom", 0.1, 0.2, 0.3, False) != proj_uv("bottom", 0.1, 0.2, 0.3, True)
    # 重新判定（与 build_canvases 中的判断一致，避免上面 proj_uv 的占位比较歧义）
    bottom_rotated = False
    if "bottom" in raw and "top" in raw:
        at = raw["top"]["w"] / float(raw["top"]["h"])
        ab = raw["bottom"]["w"] / float(raw["bottom"]["h"])
        bottom_rotated = abs(math.log(ab * at)) < abs(math.log(ab / at))

    R = args.resolution
    log("[2/4] carving voxel grid %d^3 from views: %s" % (R, ", ".join(views.keys())))
    t1 = time.time()
    xs = np.linspace(-1, 1, R, dtype=np.float32)
    X, Y, Z = np.meshgrid(xs, xs, xs, indexing="ij")
    occ = np.ones((R, R, R), dtype=bool)
    for v, vd in views.items():
        u, w = proj_uv(v, X, Y, Z, bottom_rotated)
        inside, _, _ = sample_mask(vd, u, w)
        occ &= inside
    frac = float(occ.mean())
    log("[2/4] occupied %.2f%% of grid in %.1fs" % (frac * 100.0, time.time() - t1))
    if frac <= 0:
        raise ValueError("视角之间没有交集：请确认照片是同一物品、方向写对（前/后/左/右/顶/底）")

    from scipy.ndimage import gaussian_filter
    import mcubes
    vol = gaussian_filter(occ.astype(np.float32), sigma=args.sigma)
    v_pos, faces = mcubes.marching_cubes(vol, 0.5)
    log("[3/4] mesh: %d vertices, %d faces" % (len(v_pos), len(faces)))

    verts = (v_pos / float(R - 1) * 2.0 - 1.0).astype(np.float64)

    import trimesh
    mesh = trimesh.Trimesh(vertices=verts, faces=faces.astype(np.int64), process=True)
    mesh.remove_unreferenced_vertices()
    if args.smooth > 0:
        mesh.vertices = taubin_smooth(np.asarray(mesh.vertices), np.asarray(mesh.faces), iterations=args.smooth)
    normals = np.asarray(mesh.vertex_normals)
    vv = np.asarray(mesh.vertices)

    # 每个顶点按法线朝向给各视角加权，融合真实像素（减少单视角贴图的接缝）
    colors = np.full((len(vv), 3), 110.0 / 255.0, dtype=np.float32)
    if args.no_blend:
        best_dot = np.full(len(vv), -2.0, dtype=np.float32)
        for v, vd in views.items():
            d = normals @ np.array(CAM_DIR[v], dtype=np.float32)
            u, w = proj_uv(v, vv[:, 0], vv[:, 1], vv[:, 2], bottom_rotated)
            inside, ix, iy = sample_mask(vd, u.astype(np.float32), w.astype(np.float32))
            ok = inside & (d > best_dot)
            if ok.any():
                colors[ok] = vd["rgb"][iy[ok], ix[ok]]
                best_dot[ok] = d[ok]
    else:
        acc = np.zeros((len(vv), 3), dtype=np.float32)
        wsum = np.zeros(len(vv), dtype=np.float32)
        for v, vd in views.items():
            d = np.clip(normals @ np.array(CAM_DIR[v], dtype=np.float32), 0.0, None) ** 2
            u, w = proj_uv(v, vv[:, 0], vv[:, 1], vv[:, 2], bottom_rotated)
            inside, ix, iy = sample_mask(vd, u.astype(np.float32), w.astype(np.float32))
            wt = np.where(inside, d, 0.0).astype(np.float32)
            acc += vd["rgb"][iy, ix] * wt[:, None]
            wsum += wt
        ok = wsum > 1e-6
        colors[ok] = acc[ok] / wsum[ok, None]
    mesh.visual.vertex_colors = np.hstack([np.clip(colors * 255, 0, 255).astype(np.uint8),
                                           np.full((len(vv), 1), 255, dtype=np.uint8)])

    b = mesh.bounds
    ext = b[1] - b[0]
    sc = args.size / float(max(ext[0], ext[1], ext[2], 1e-6))
    mesh.apply_scale(sc)
    b = mesh.bounds
    c = (b[0] + b[1]) / 2.0
    mesh.apply_translation([-c[0], -b[0][1], -c[2]])

    os.makedirs(os.path.dirname(args.output) or ".", exist_ok=True)
    mesh.export(args.output, file_type="glb")
    log("[4/4] saved %s (%.1f KB, %.1fs total)" % (args.output, os.path.getsize(args.output) / 1024.0, time.time() - t0))


if __name__ == "__main__":
    main()
