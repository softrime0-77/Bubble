"""기간 한정 캐릭터 그림: 시안 한 장(2×2: 산타 기본·신년 기본 / 산타 기쁨·신년 기쁨)을 잘라 배경을 투명하게.

    python3 tools/art/limited_skins.py 시안.png
→ 안드로이드 webp(320) · iOS png(256) · docs/art webp(기본만)
"""
import os
import sys

import numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SIDE = 350  # 네 칸 모두 같은 크기로 잘라야 기본·기쁨 그림의 크기가 같음


def cutout(sheet: np.ndarray, cell_x: int, cell_y: int) -> Image.Image:
    h, w, _ = sheet.shape
    cw, ch = w // 2, h // 2
    cell = sheet[cell_y * ch:(cell_y + 1) * ch, cell_x * cw:(cell_x + 1) * cw].copy()
    dark = cell.min(axis=2) < 235
    # 위쪽 제목 글씨(첫 번째 덩어리 줄)는 지움
    rows = np.where(dark.any(axis=1))[0]
    gap = next(i for i in range(1, len(rows)) if rows[i] > rows[i - 1] + 3)
    cell[: rows[gap]] = 255
    dark[: rows[gap]] = False
    ys, xs = np.where(dark)
    cy, cx = (ys.min() + ys.max()) // 2, (xs.min() + xs.max()) // 2
    # 정사각형으로 (칸 밖은 흰색으로 채움)
    pad = np.full((ch + 2 * SIDE, cw + 2 * SIDE, 3), 255, dtype=cell.dtype)
    pad[SIDE:SIDE + ch, SIDE:SIDE + cw] = cell
    y0, x0 = cy + SIDE - SIDE // 2, cx + SIDE - SIDE // 2
    sq = pad[y0:y0 + SIDE, x0:x0 + SIDE].astype(np.int32)
    # 배경: 가장자리와 이어진 거의 흰 부분 → 투명 (캐릭터 안의 흰 털은 그대로)
    whiteish = sq.min(axis=2) > 238
    lab, _ = ndimage.label(whiteish)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    bg = np.isin(lab, list(edge))
    # 테두리를 부드럽게: 배경 가까이의 밝은 픽셀은 밝기만큼 투명하게
    near = ndimage.binary_dilation(bg, iterations=2) & ~bg
    light = sq.min(axis=2)
    alpha = np.where(bg, 0, 255).astype(np.float32)
    soft = np.clip((255 - light) / (255 - 200) * 255, 0, 255)
    alpha[near] = np.maximum(soft[near], 0)
    a = Image.fromarray(alpha.astype(np.uint8)).filter(ImageFilter.GaussianBlur(0.6))
    rgba = Image.fromarray(sq.astype(np.uint8), "RGB").convert("RGBA")
    rgba.putalpha(a)
    return rgba


def save(name: str, im: Image.Image) -> None:
    src = os.path.join(ROOT, "app/src/main/res/drawable-nodpi")
    small = im.resize((320, 320), Image.LANCZOS)
    small.save(os.path.join(src, f"{name}.webp"), "WEBP", quality=90, method=6)
    ios = os.path.join(ROOT, f"ios/Bubble/Assets.xcassets/{name}.imageset")
    os.makedirs(ios, exist_ok=True)
    im.resize((256, 256), Image.LANCZOS).save(os.path.join(ios, f"{name}.png"), optimize=True)
    with open(os.path.join(ios, "Contents.json"), "w") as f:
        f.write('{\n  "images": [\n    {\n      "filename": "%s.png",\n      "idiom": "universal"\n    }\n  ],\n  "info": {\n    "author": "xcode",\n    "version": 1\n  }\n}' % name)
    if name.endswith("_idle"):
        small.save(os.path.join(ROOT, f"docs/art/{name}.webp"), "WEBP", quality=90, method=6)


if __name__ == "__main__":
    sheet = np.array(Image.open(sys.argv[1]).convert("RGB"))
    save("skin_santa_idle", cutout(sheet, 0, 0))
    save("skin_new_year_idle", cutout(sheet, 1, 0))
    save("skin_santa_happy", cutout(sheet, 0, 1))
    save("skin_new_year_happy", cutout(sheet, 1, 1))
    print("ok")
