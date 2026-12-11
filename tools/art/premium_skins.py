"""👑 왕관 · 🌌 우주 · 🏴‍☠️ 해적 햄스터 그림: 흰 배경 그림(1024×1024)에서 배경을 투명하게, 로비 배경은 webp로.

    python3 tools/art/premium_skins.py 폴더
폴더 안에 crown_idle.png · crown_happy.png · crown_bg.png (space_*, pirate_*도 같게)
→ 안드로이드 webp(320) · iOS png(256) · docs/art webp(기본만) · 로비 배경 webp(756×1344)
"""
import os
import sys

import numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from limited_skins import ROOT, save  # noqa: E402

NAMES = ["crown", "space", "pirate"]


def matte(rgb: np.ndarray) -> np.ndarray:
    """가장자리와 이어진 거의 흰 부분 → 투명 (캐릭터 안의 흰 털은 그대로). 0~255 알파"""
    sq = rgb.astype(np.int32)
    whiteish = sq.min(axis=2) > 236
    lab, _ = ndimage.label(whiteish)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    bg = np.isin(lab, list(edge))
    near = ndimage.binary_dilation(bg, iterations=2) & ~bg
    light = sq.min(axis=2)
    alpha = np.where(bg, 0, 255).astype(np.float32)
    soft = np.clip((255 - light) / (255 - 200) * 255, 0, 255)
    alpha[near] = soft[near]
    return alpha


def bbox(alpha: np.ndarray):
    ys, xs = np.where(alpha > 40)
    return ys.min(), ys.max(), xs.min(), xs.max()


def pair(idle_path: str, happy_path: str):
    """기본·기쁨 그림을 같은 크기의 정사각형으로 잘라 캐릭터 크기를 맞춤"""
    ims = [np.array(Image.open(p).convert("RGB")) for p in (idle_path, happy_path)]
    alphas = [matte(im) for im in ims]
    boxes = [bbox(a) for a in alphas]
    side = int(max(max(b[1] - b[0], b[3] - b[2]) for b in boxes) * 1.04)
    out = []
    for im, a, (y0, y1, x0, x1) in zip(ims, alphas, boxes):
        h, w, _ = im.shape
        cy, cx = (y0 + y1) // 2, (x0 + x1) // 2
        rgba = np.zeros((side, side, 4), dtype=np.uint8)
        rgba[..., :3] = 255
        sy, sx = cy - side // 2, cx - side // 2
        ty0, tx0 = max(0, -sy), max(0, -sx)
        fy0, fx0 = max(0, sy), max(0, sx)
        fy1, fx1 = min(h, sy + side), min(w, sx + side)
        rgba[ty0:ty0 + fy1 - fy0, tx0:tx0 + fx1 - fx0, :3] = im[fy0:fy1, fx0:fx1]
        rgba[ty0:ty0 + fy1 - fy0, tx0:tx0 + fx1 - fx0, 3] = a[fy0:fy1, fx0:fx1].astype(np.uint8)
        img = Image.fromarray(rgba, "RGBA")
        img.putalpha(img.getchannel("A").filter(ImageFilter.GaussianBlur(0.6)))
        out.append(img)
    return out


if __name__ == "__main__":
    src = sys.argv[1]
    for n in NAMES:
        idle, happy = pair(os.path.join(src, f"{n}_idle.png"), os.path.join(src, f"{n}_happy.png"))
        save(f"skin_{n}_idle", idle)
        save(f"skin_{n}_happy", happy)
        bg = Image.open(os.path.join(src, f"{n}_bg.png")).convert("RGB").resize((756, 1344), Image.LANCZOS)
        bg.save(os.path.join(ROOT, f"app/src/main/res/drawable-nodpi/lobby_bg_{n}.webp"), "WEBP", quality=82, method=6)
    print("ok")
