# 홍보 영상(docs/promo/promo.mp4) 갱신: 기존 영상의 장면 2개를 새로 그려 바꿔 끼움
#   15~18초 "귀여운 햄스터 친구들" (9종, 🛡️ 기사 · 🎭 변신 NEW)
#   21~24초 마지막 화면 (Google Play + App Store 버튼)
# 나머지 장면과 배경 음악은 그대로 둠. 장면은 모두 3초, 1080×1920, 30fps.
#
# 준비: pip install pillow · ffmpeg · 둥근 한글 글꼴 Jua (npm pack @fontsource/jua → files/jua-korean-400-normal.woff)
# 사용: python3 tools/promo/make_promo.py <Jua 글꼴 파일> [원본 mp4] [결과 mp4]
import math, os, random, shutil, subprocess, sys, tempfile
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
FONT = sys.argv[1]
SRC = sys.argv[2] if len(sys.argv) > 2 else os.path.join(ROOT, "docs/promo/promo.mp4")
OUT = sys.argv[3] if len(sys.argv) > 3 else SRC
ART = os.path.join(ROOT, "app/src/main/res/drawable-nodpi")
ICON = os.path.join(ROOT, "ios/Bubble/Assets.xcassets/AppIcon.appiconset/icon_1024.png")

W, H, FPS, SCENE = 1080, 1920, 30, 3.0
N = int(FPS * SCENE)
VIOLET, PINK_DARK, TEXT = (124, 108, 242), (224, 81, 143), (74, 59, 92)

FRIENDS = [  # (그림, 이름, NEW)
    ("skin_knight_idle", "기사 햄스터", True),
    ("skin_morph_idle", "변신 햄스터", True),
    ("skin_lucky_cat_idle", "복햄이", False),
    ("skin_dragon_idle", "불꽃 햄스터", False),
    ("skin_unicorn_idle", "유니콘 햄스터", False),
    ("skin_rabbit_idle", "연승 햄스터", False),
    ("skin_octopus_idle", "물햄스터", False),
    ("skin_gold_hamster_idle", "황금 햄스터", False),
    ("skin_panda_idle", "출석 햄스터", False),
]


def font(size):
    return ImageFont.truetype(FONT, size)


def ease_out_back(t):
    t = max(0.0, min(1.0, t))
    c1, c3 = 1.70158, 2.70158
    return 1 + c3 * (t - 1) ** 3 + c1 * (t - 1) ** 2


def ease_out(t):
    t = max(0.0, min(1.0, t))
    return 1 - (1 - t) ** 3


def background():
    # 원본 영상과 같은 대각선 분홍 → 보라 그라데이션
    a, b = (255, 213, 235), (207, 197, 255)
    small = Image.new("RGB", (W // 8, H // 8))
    px = small.load()
    for y in range(small.height):
        for x in range(small.width):
            t = (x / small.width * 0.35 + y / small.height * 0.65)
            px[x, y] = tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))
    return small.resize((W, H), Image.BICUBIC).convert("RGBA")


def bubble_sprite(r):
    s = Image.new("RGBA", (r * 2 + 4, r * 2 + 4), (0, 0, 0, 0))
    d = ImageDraw.Draw(s)
    d.ellipse((2, 2, r * 2 + 2, r * 2 + 2), fill=(255, 255, 255, 50), outline=(255, 255, 255, 170), width=2)
    d.ellipse((r * 0.55, r * 0.45, r * 0.95, r * 0.8), fill=(255, 255, 255, 170))
    return s.filter(ImageFilter.GaussianBlur(1))


class Bubbles:
    def __init__(self, seed):
        rnd = random.Random(seed)
        self.items = [(rnd.uniform(0, W), rnd.uniform(0, H + 200), rnd.randint(14, 48), rnd.uniform(90, 200)) for _ in range(16)]
        self.sprites = {}

    def draw(self, im, t):
        for x, y0, r, speed in self.items:
            y = (y0 - speed * t) % (H + 200) - 100
            sp = self.sprites.setdefault(r, bubble_sprite(r))
            im.alpha_composite(sp, (int(x + 14 * math.sin(t * 1.3 + r)), int(y)))


def text_center(d, y, s, f, fill, shadow=True):
    w = d.textlength(s, font=f)
    if shadow:
        d.text(((W - w) / 2, y + 5), s, font=f, fill=(255, 255, 255, 230))
    d.text(((W - w) / 2, y), s, font=f, fill=fill)


def scaled(layer, scale, alpha):
    """layer를 가운데 기준으로 scale, 투명도 alpha"""
    if scale <= 0.01 or alpha <= 0:
        return None
    w, h = layer.size
    im = layer.resize((max(1, int(w * scale)), max(1, int(h * scale))), Image.BICUBIC)
    if alpha < 1:
        a = im.getchannel("A").point(lambda v: int(v * alpha))
        im.putalpha(a)
    return im


def paste_center(base, im, cx, cy):
    if im is not None:
        base.alpha_composite(im, (int(cx - im.width / 2), int(cy - im.height / 2)))


def shadow_of(layer, blur=18, color=(124, 108, 242, 50), dy=10):
    sh = Image.new("RGBA", (layer.width + blur * 4, layer.height + blur * 4), (0, 0, 0, 0))
    m = layer.getchannel("A").point(lambda v: color[3] if v > 0 else 0)
    sh.paste(Image.new("RGBA", layer.size, color[:3] + (255,)), (blur * 2, blur * 2 + dy), m)
    return sh.filter(ImageFilter.GaussianBlur(blur))


# ---------- 장면 1: 귀여운 햄스터 친구들 ----------

def friend_card(name, img, new):
    cw, ch = 300, 330
    card = Image.new("RGBA", (cw + 40, ch + 40), (0, 0, 0, 0))
    d = ImageDraw.Draw(card)
    d.rounded_rectangle((20, 20, 20 + cw, 20 + ch), 34, fill=(255, 255, 255, 235))
    art = Image.open(os.path.join(ART, img + ".webp")).convert("RGBA").resize((236, 236), Image.LANCZOS)
    card.alpha_composite(art, (20 + (cw - 236) // 2, 34))
    f = font(40)
    tw = d.textlength(name, font=f)
    d.text((20 + (cw - tw) / 2, 20 + ch - 64), name, font=f, fill=TEXT)
    if new:
        f2 = font(30)
        d.rounded_rectangle((cw - 72, 6, cw + 34, 52), 23, fill=PINK_DARK)
        tw = d.textlength("NEW", font=f2)
        d.text((cw - 72 + (106 - tw) / 2, 11), "NEW", font=f2, fill="white")
    sh = shadow_of(card, 16, (124, 108, 242, 40), 8)
    out = Image.new("RGBA", sh.size, (0, 0, 0, 0))
    out.alpha_composite(sh)
    out.alpha_composite(card, (32, 32))
    return out


def scene_friends(bg, frames_dir):
    bubbles = Bubbles(7)
    cards = [friend_card(n, i, new) for i, n, new in FRIENDS]
    title = Image.new("RGBA", (W, 260), (0, 0, 0, 0))
    d = ImageDraw.Draw(title)
    text_center(d, 20, "귀여운", font(58), VIOLET)
    text_center(d, 100, "햄스터 친구들", font(96), PINK_DARK)
    sub = Image.new("RGBA", (W, 90), (0, 0, 0, 0))
    text_center(ImageDraw.Draw(sub), 10, "포인트를 모아 주는 특별한 친구까지!", font(48), VIOLET, shadow=False)
    gx, gy, step_x, step_y = W / 2 - 330, 640, 330, 362
    for i in range(N):
        t = i / FPS
        out_a = 1 - ease_out((t - 2.7) / 0.3) if t > 2.7 else 1
        im = bg.copy()
        bubbles.draw(im, t + 15)
        a = ease_out(t / 0.35) * out_a
        paste_center(im, scaled(title, 0.9 + 0.1 * ease_out_back(t / 0.45), a), W / 2, 230)
        for k, c in enumerate(cards):
            row, col = divmod(k, 3)
            p = (t - 0.25 - k * 0.09) / 0.4
            s = ease_out_back(p) * (1 + 0.02 * math.sin(t * 3 + k))
            bob = 6 * math.sin(t * 2.4 + k * 0.8)
            paste_center(im, scaled(c, s, min(1, p * 2) * out_a), gx + col * step_x, gy + row * step_y + bob)
        paste_center(im, scaled(sub, 1, ease_out((t - 1.3) / 0.4) * out_a), W / 2, 1735)
        im.convert("RGB").save(os.path.join(frames_dir, f"{i:04d}.png"))


# ---------- 장면 2: 마지막 화면 ----------

def pill(label, glyph, colors, w=600, h=124):
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    grad = Image.new("RGBA", (w, h))
    gd = ImageDraw.Draw(grad)
    for x in range(w):
        t = x / (w - 1)
        gd.line([(x, 0), (x, h)], fill=tuple(round(colors[0][j] + (colors[1][j] - colors[0][j]) * t) for j in range(3)) + (255,))
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), h // 2, fill=255)
    im.paste(grad, (0, 0), mask)
    d = ImageDraw.Draw(im)
    f = font(56)
    tw = d.textlength(label, font=f)
    gw = 54
    x0 = (w - (gw + 22 + tw)) / 2
    cy = h / 2
    if glyph == "play":
        d.polygon([(x0 + 6, cy - 27), (x0 + 6, cy + 27), (x0 + 50, cy)], fill="white")
    else:  # App Store: 둥근 사각형 안에 A
        d.rounded_rectangle((x0, cy - 27, x0 + 54, cy + 27), 14, outline="white", width=5)
        fa = font(40)
        aw = d.textlength("A", font=fa)
        d.text((x0 + 27 - aw / 2, cy - 23), "A", font=fa, fill="white")
    d.text((x0 + gw + 22, cy - 34), label, font=f, fill="white")
    sh = shadow_of(im, 20, (124, 108, 242, 70), 12)
    out = Image.new("RGBA", sh.size, (0, 0, 0, 0))
    out.alpha_composite(sh)
    out.alpha_composite(im, (40, 40))
    return out


def scene_end(bg, frames_dir):
    bubbles = Bubbles(11)
    icon = Image.open(ICON).convert("RGBA").resize((440, 440), Image.LANCZOS)
    m = Image.new("L", icon.size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, 439, 439), 100, fill=255)
    icon.putalpha(m)
    ic = Image.new("RGBA", (600, 600), (0, 0, 0, 0))
    ic.alpha_composite(shadow_of(icon, 24, (224, 81, 143, 80), 18), (80 - 48, 80 - 48))
    ic.alpha_composite(icon, (80, 80))
    title = Image.new("RGBA", (W, 150), (0, 0, 0, 0))
    text_center(ImageDraw.Draw(title), 10, "Bubble 냥햄대전", font(112), PINK_DARK)
    sub = Image.new("RGBA", (W, 90), (0, 0, 0, 0))
    text_center(ImageDraw.Draw(sub), 10, "지금 무료로 시작하세요!", font(58), VIOLET, shadow=False)
    play = pill("Google Play", "play", [(255, 126, 179), (124, 108, 242)])
    apple = pill("App Store", "apple", [(74, 59, 92), (43, 34, 56)])
    for i in range(N):
        t = i / FPS
        im = bg.copy()
        bubbles.draw(im, t + 21)
        s = ease_out_back(t / 0.5)
        rot = -4 + 2 * math.sin(t * 2.2)
        icn = scaled(ic, s, min(1, t / 0.2))
        if icn is not None:
            icn = icn.rotate(rot, resample=Image.BICUBIC, expand=True)
        paste_center(im, icn, W / 2, 520 + 10 * math.sin(t * 2.4))
        paste_center(im, scaled(title, 0.85 + 0.15 * ease_out_back((t - 0.3) / 0.4), ease_out((t - 0.3) / 0.3)), W / 2, 960)
        paste_center(im, scaled(sub, 1, ease_out((t - 0.6) / 0.3)), W / 2, 1080)
        pulse = 1 + 0.03 * math.sin(max(0, t - 1.2) * 5)
        paste_center(im, scaled(play, ease_out_back((t - 0.8) / 0.4) * pulse, min(1, max(0, (t - 0.8) / 0.2))), W / 2, 1290)
        paste_center(im, scaled(apple, ease_out_back((t - 0.95) / 0.4) * pulse, min(1, max(0, (t - 0.95) / 0.2))), W / 2, 1450)
        im.convert("RGB").save(os.path.join(frames_dir, f"{i:04d}.png"))


def run(*args):
    subprocess.run(args, check=True)


def main():
    tmp = tempfile.mkdtemp()
    bg = background()
    enc = ["-c:v", "libx264", "-pix_fmt", "yuv420p", "-r", str(FPS), "-crf", "18", "-preset", "slow"]
    parts = []
    for name, start, fn in [("a", 0, None), ("friends", 15, scene_friends), ("b", 18, None), ("end", 21, scene_end)]:
        out = os.path.join(tmp, name + ".mp4")
        if fn is None:  # 원본에서 그대로 잘라 씀 (0~15초, 18~21초)
            dur = 15 if name == "a" else 3
            run("ffmpeg", "-v", "error", "-y", "-ss", str(start), "-t", str(dur), "-i", SRC, "-an", *enc, out)
        else:
            fd = os.path.join(tmp, name)
            os.makedirs(fd)
            fn(bg, fd)
            run("ffmpeg", "-v", "error", "-y", "-framerate", str(FPS), "-i", os.path.join(fd, "%04d.png"), *enc, out)
        parts.append(out)
    lst = os.path.join(tmp, "list.txt")
    with open(lst, "w") as f:
        f.writelines(f"file '{p}'\n" for p in parts)
    video = os.path.join(tmp, "video.mp4")
    run("ffmpeg", "-v", "error", "-y", "-f", "concat", "-safe", "0", "-i", lst, "-c", "copy", video)
    # 원본 배경 음악을 그대로 붙임. 웹용으로 용량을 맞추고 faststart
    final = os.path.join(tmp, "final.mp4")
    run("ffmpeg", "-v", "error", "-y", "-i", video, "-i", SRC, "-map", "0:v", "-map", "1:a", "-c:v", "libx264", "-pix_fmt", "yuv420p",
        "-b:v", "1500k", "-maxrate", "2500k", "-bufsize", "4000k", "-preset", "slow", "-c:a", "copy", "-movflags", "+faststart", "-shortest", final)
    shutil.copy(final, OUT)
    # 포스터(첫 화면)는 원본과 같은 0초 장면이라 그대로
    print("saved", OUT)


if __name__ == "__main__":
    main()
