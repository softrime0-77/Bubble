"""🍼 길냥이 · 🥷 닌자냥 · 🕶️ 스파이냥 그림: 흰 배경 그림(1024×1024)에서 배경을 투명하게, 로비 배경은 webp로.

    python3 tools/art/cat_skins.py 폴더
폴더 안에 stray_cat_idle.png · stray_cat_happy.png · stray_cat_bg.png (ninja_cat_*, spy_cat_*도 같게)
→ 안드로이드 webp(320) · iOS png(256) · docs/art webp(기본만) · 로비 배경 (안드로이드 webp · iOS jpg, 756×1344)
배경 그림은 세로 9:16이 아니면 가운데를 9:16으로 잘라서 씀
"""
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from limited_skins import ROOT, save  # noqa: E402
import premium_skins  # noqa: E402
from premium_skins import pair  # noqa: E402

HOLE_MIN = 250  # 이보다 큰 "안쪽 흰 구멍"은 배경 (수염·팔 사이로 보이는 흰 바탕). 작은 건 흰 털이라 그대로


def matte_holes(rgb: np.ndarray) -> np.ndarray:
    """가장자리와 이어진 흰 바탕 + 팔·수염에 갇힌 큰 흰 구멍까지 투명하게"""
    alpha = _matte(rgb)
    white = rgb.astype(np.int32).min(axis=2) > 240
    lab, n = ndimage.label(white)
    sizes = ndimage.sum(white, lab, range(1, n + 1))
    holes = [i + 1 for i, sz in enumerate(sizes) if sz > HOLE_MIN]
    alpha[np.isin(lab, holes)] = 0
    return alpha


_matte = premium_skins.matte
premium_skins.matte = matte_holes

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


def save_ios_bg(name: str, bg: Image.Image) -> None:
    """iOS 로비 배경 (Assets.xcassets, jpg)"""
    d = os.path.join(ROOT, f"ios/Bubble/Assets.xcassets/{name}.imageset")
    os.makedirs(d, exist_ok=True)
    bg.save(os.path.join(d, f"{name}.jpg"), "JPEG", quality=82, optimize=True, progressive=True)
    with open(os.path.join(d, "Contents.json"), "w") as f:
        f.write('{\n  "images": [\n    {\n      "filename": "%s.jpg",\n      "idiom": "universal"\n    }\n  ],\n  "info": {\n    "author": "xcode",\n    "version": 1\n  }\n}' % name)


if __name__ == "__main__":
    src = sys.argv[1]
    for n in NAMES:
        idle, happy = pair(os.path.join(src, f"{n}_idle.png"), os.path.join(src, f"{n}_happy.png"))
        save(f"skin_{n}_idle", idle)
        save(f"skin_{n}_happy", happy)
        bg = portrait(Image.open(os.path.join(src, f"{n}_bg.png")).convert("RGB"))
        bg.save(os.path.join(ROOT, f"app/src/main/res/drawable-nodpi/lobby_bg_{n}.webp"), "WEBP", quality=82, method=6)
        save_ios_bg(f"lobby_bg_{n}", bg)
    print("ok")
