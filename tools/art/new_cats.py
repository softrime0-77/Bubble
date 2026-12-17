"""🧶 털실냥 · 📦 상자냥 · 🌙 밤냥이 · 🐈‍⬛ 아홉목숨냥 그림: 흰 배경 시안(1024×1024, 위에 제목 글씨)에서
제목을 지우고 배경을 투명하게, 로비 배경은 9:16으로.

    python3 tools/art/new_cats.py 폴더
폴더 안에 yarn_cat_idle.png · yarn_cat_happy.png · yarn_cat_bg.png (box_cat_*, night_cat_*, nine_cat_*도 같게)
→ 안드로이드 webp(320) · iOS png(256) · docs/art webp(기본만) · 로비 배경 (안드로이드 webp · iOS jpg, 756×1344)
"""
import os
import sys
import tempfile

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from cat_skins import ROOT, portrait, save_ios_bg  # noqa: E402  (cat_skins가 흰 구멍까지 지우는 matte로 바꿔 둠)
from limited_skins import save  # noqa: E402
import cat_skins  # noqa: E402
import premium_skins  # noqa: E402
from premium_skins import pair  # noqa: E402

NAMES = ["yarn_cat", "box_cat", "night_cat", "nine_cat"]
# 털이 하얀 캐릭터: 얼굴·배의 흰 털이 "갇힌 흰 구멍"으로 지워지지 않게, 가장자리와 이어진 흰 바탕만 지움
WHITE_FUR = {"nine_cat"}


def drop_title(path: str, out: str) -> None:
    """맨 위 제목 글씨 줄(첫 번째 덩어리 줄)을 흰색으로 지움"""
    im = np.array(Image.open(path).convert("RGB"))
    dark = im.min(axis=2) < 235
    rows = np.where(dark.any(axis=1))[0]
    gap = next(i for i in range(1, len(rows)) if rows[i] > rows[i - 1] + 3)
    im[: rows[gap]] = 255
    Image.fromarray(im).save(out)


if __name__ == "__main__":
    src = sys.argv[1]
    tmp = tempfile.mkdtemp()
    for n in NAMES:
        paths = []
        for kind in ("idle", "happy"):
            p = os.path.join(tmp, f"{n}_{kind}.png")
            drop_title(os.path.join(src, f"{n}_{kind}.png"), p)
            paths.append(p)
        premium_skins.matte = cat_skins._matte if n in WHITE_FUR else cat_skins.matte_holes
        idle, happy = pair(*paths)
        save(f"skin_{n}_idle", idle)
        save(f"skin_{n}_happy", happy)
        bg = portrait(Image.open(os.path.join(src, f"{n}_bg.png")).convert("RGB"))
        bg.save(os.path.join(ROOT, f"app/src/main/res/drawable-nodpi/lobby_bg_{n}.webp"), "WEBP", quality=82, method=6)
        save_ios_bg(f"lobby_bg_{n}", bg)
    print("ok")
