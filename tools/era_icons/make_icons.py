# -*- coding: utf-8 -*-
"""era 徽标 isometric 块图标渲染器（批 G 管线）

规格对齐 minecraft.wiki Help:Isometric_renders + 现有件形制测量：
  - dimetric 2:1（非 true isometric），无抗锯齿、无缩放插值
  - 画布 300x300，空白不裁（内容 bbox 对齐 img_old_cobblestone：x16-283 y1-298）
  - 三面亮度：顶 0.98 / 左 0.80 / 右 0.608
  - PNG 透明底

用法:
  python make_icons.py <terrain.png> <row> <col> <out.png>
"""
import argparse
import sys

import numpy as np
from PIL import Image

CANVAS = 300
MARGIN_X = 16          # 内容宽 268（对参考件量定）
TOP_Y = 1
SHADE_TOP, SHADE_LEFT, SHADE_RIGHT = 0.98, 0.80, 0.608


def render_cube(tile: np.ndarray, top_tile: np.ndarray | None = None) -> Image.Image:
    """tile=侧面纹（左右两面），top_tile 可选=顶面异纹（活塞/南瓜类多面方块）。"""
    w = CANVAS - MARGIN_X * 2            # 268
    a = w / 2.0                          # 菱形半宽 134
    b = a / 2.0                          # 菱形半高 67（2:1）
    sh = 164.0                           # 侧面竖直高（收 1px，底点落 y298 对齐参考系）
    cx = CANVAS / 2.0
    ty = TOP_Y + b                       # 菱形左右顶点 y = 68

    out = np.zeros((CANVAS, CANVAS, 3), dtype=np.uint8)
    alpha = np.zeros((CANVAS, CANVAS), dtype=np.uint8)

    ys, xs = np.mgrid[0:CANVAS, 0:CANVAS]
    # 像素中心判定内外（3D 渲染器惯例）：底尖等对称处左右各半，消除 3px 不对称尖
    xs = xs + 0.5
    ys = ys + 0.5
    n = tile.shape[0]                    # 16

    def sample(u, v, mask, factor, src=None):
        src = tile if src is None else src
        m = src.shape[0]
        ui = np.floor(u * m).astype(int)
        vi = np.floor(v * m).astype(int)
        mm = mask & (ui >= 0) & (ui < m) & (vi >= 0) & (vi < m)
        face = np.clip(src.astype(float) * factor, 0, 255).astype(np.uint8)
        out[mm] = face[vi[mm], ui[mm]]
        alpha[mm] = 255

    dx = xs - cx
    dy = ys - ty
    # 顶菱：T 上顶点 y=ty-b；u 沿 T->R，v 沿 T->L
    u_top = (dx / a + (ys - (ty - b)) / b) / 2.0
    v_top = (-dx / a + (ys - (ty - b)) / b) / 2.0
    mask_top = (u_top >= 0) & (u_top < 1) & (v_top >= 0) & (v_top < 1)
    sample(u_top, v_top, mask_top, SHADE_TOP, top_tile if top_tile is not None else tile)

    # 左面：顶边 L(16,ty)->C(cx,ty+b)，u 沿此边，v 向下 sh
    u_l = (dx + a) / a
    v_l = (ys - (ty + u_l * b)) / sh
    mask_l = (u_l >= 0) & (u_l < 1) & (v_l >= 0) & (v_l < 1)
    sample(u_l, v_l, mask_l, SHADE_LEFT)

    # 右面：顶边 C(cx,ty+b)->R(284,ty)，u 自 C 起（纹理不镜像）
    u_r = dx / a
    v_r = (ys - (ty + b - u_r * b)) / sh
    mask_r = (u_r >= 0) & (u_r < 1) & (v_r >= 0) & (v_r < 1)
    sample(u_r, v_r, mask_r, SHADE_RIGHT)

    rgba = np.dstack([out, alpha])
    return Image.fromarray(rgba, "RGBA")


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("terrain")
    ap.add_argument("row", type=int)
    ap.add_argument("col", type=int)
    ap.add_argument("out")
    ap.add_argument("--top-tile", help="顶面异纹坐标 r,c（0 基，同 terrain）")
    args = ap.parse_args()

    im = Image.open(args.terrain).convert("RGB")
    tile = np.array(im.crop((args.col * 16, args.row * 16,
                             args.col * 16 + 16, args.row * 16 + 16)))
    top_tile = None
    if args.top_tile:
        tr, tc = (int(x) for x in args.top_tile.split(","))
        top_tile = np.array(im.crop((tc * 16, tr * 16, tc * 16 + 16, tr * 16 + 16)))
    cube = render_cube(tile, top_tile)
    cube.save(args.out)
    print(f"saved {args.out} ({cube.size})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
