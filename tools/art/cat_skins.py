"""🍼 길냥이 · 🥷 닌자냥 · 🕶️ 스파이냥 그림: 흰 배경 그림(1024×1024)에서 배경을 투명하게, 로비 배경은 webp로.

    python3 tools/art/cat_skins.py 폴더
폴더 안에 stray_cat_idle.png · stray_cat_happy.png · stray_cat_bg.png (ninja_cat_*, spy_cat_*도 같게)
→ 안드로이드 webp(320) · iOS png(256) · docs/art webp(기본만) · 로비 배경 webp(756×1344)
배경 그림은 세로 9:16이 아니면 가운데를 9:16으로 잘라서 씀
"""
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from limited_skins import ROOT, save  # noqa: E402
from premium_skins import pair  # noqa: E402

NAMES = ["stray_cat", "ninja_cat", "spy_cat"]
BG_W, BG_H = 756, 1344


def portrait(im: Image.Image) -> Image.Image:
    """가운데를 9:16으로 잘라 756×1344로"""
    w, h = im.size
    if w * BG_H > h * BG_W:  # 너무 넓음 → 좌우를 자름
        nw = h * BG_W // BG_H
        im = im.crop(((w - nw) // 2, 0, (w - nw) // 2 + nw, h))
    else:  # 너무 김 → 위아래를 자름
        nh = w * BG_H // BG_W
        im = im.crop((0, (h - nh) // 2, w, (h - nh) // 2 + nh))
    return im.resize((BG_W, BG_H), Image.LANCZOS)


if __name__ == "__main__":
    src = sys.argv[1]
    for n in NAMES:
        idle, happy = pair(os.path.join(src, f"{n}_idle.png"), os.path.join(src, f"{n}_happy.png"))
        save(f"skin_{n}_idle", idle)
        save(f"skin_{n}_happy", happy)
        bg = portrait(Image.open(os.path.join(src, f"{n}_bg.png")).convert("RGB"))
        bg.save(os.path.join(ROOT, f"app/src/main/res/drawable-nodpi/lobby_bg_{n}.webp"), "WEBP", quality=82, method=6)
    print("ok")
