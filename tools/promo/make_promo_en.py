# 영어 홍보 영상(docs/promo/promo_en.mp4): 한국어 영상(promo.mp4)과 같은 흐름 8장면 × 3초 = 24초, 1080×1920, 30fps
#   1 제목 · 2 이야기 · 3 1:1 매칭 · 4 Chopsticks 규칙(5면 POP) · 5 승리 연출 · 6 햄스터 친구들 · 7 독립 엔딩 · 8 마지막 화면
# 앱 화면은 영어 스토어 스크린샷(docs/store/phone_en)의 폰 테두리 부분을 잘라 씀. 배경 음악은 한국어 영상 것을 그대로.
#
# 준비: pip install pillow · ffmpeg · Jua 글꼴 (npm pack @fontsource/jua → package/files/jua-latin-400-normal.woff) · Noto Color Emoji
# 사용: python3 tools/promo/make_promo_en.py <Jua 글꼴 파일>
import math, os, random, re, shutil, subprocess, sys, tempfile
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
FONT = sys.argv[1]
AUDIO = os.path.join(ROOT, "docs/promo/promo.mp4")
OUT = os.path.join(ROOT, "docs/promo/promo_en.mp4")
POSTER = os.path.join(ROOT, "docs/promo/promo_en_poster.jpg")
SHOTS = os.path.join(ROOT, "docs/store/phone_en")
ART = os.path.join(ROOT, "docs/art")
ICON = os.path.join(ROOT, "ios/Bubble/Assets.xcassets/AppIcon.appiconset/icon_1024.png")
EMOJI = "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf"

W, H, FPS, SCENE = 1080, 1920, 30, 3.0
N = int(FPS * SCENE)
VIOLET, PINK_DARK, TEXT = (124, 108, 242), (224, 81, 143), (74, 59, 92)
EMOJI_RE = re.compile("[\U0001F000-\U0001FFFF☀-➿]️?")

FRIENDS = [  # (그림, 이름, NEW)
    ("skin_knight_idle", "Knight", True),
    ("skin_morph_idle", "Morph", True),
    ("skin_lucky_cat_idle", "Lucky", False),
    ("skin_dragon_idle", "Fire", False),
    ("skin_unicorn_idle", "Unicorn", False),
    ("skin_rabbit_idle", "Streak", False),
    ("skin_octopus_idle", "Water", False),
    ("skin_gold_hamster_idle", "Golden", False),
    ("skin_panda_idle", "Check-in", False),
]

# 앱 화면 장면: (스크린샷, 첫 줄(보라), 둘째 줄(분홍))
PHONE_SCENES = {
    "story": ("6_story", "High above the clouds,", "the hamsters revolt!"),
    "vs": ("2_vs", "Players worldwide", "1:1 real-time battles"),
    "pop": ("1_game", "The Chopsticks finger game", "Hit 5 and 💥 POP!"),
    "win": ("4_win_unicorn", "Every hamster has its own", "🌈 victory show"),
    "ending": ("8_land_ending", "Save up points and", "🚩 win our land back!"),
}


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


def emoji_img(ch, size):
    f = ImageFont.truetype(EMOJI, 109)
    im = Image.new("RGBA", (140, 140))
    ImageDraw.Draw(im).text((0, 0), ch, font=f, embedded_color=True)
    im = im.crop(im.getbbox())
    return im.resize((round(im.width * size / im.height), size), Image.LANCZOS)


def text_layer(s, size, fill, shadow=True, max_w=W - 80):
    """가운데 정렬 한 줄(이모지 섞임). 너무 길면 글자를 줄임"""
    parts, i = [], 0
    for m in EMOJI_RE.finditer(s):
        if m.start() > i:
            parts.append(("t", s[i:m.start()]))
        parts.append(("e", m.group()))
        i = m.end()
    if i < len(s):
        parts.append(("t", s[i:]))
    while True:
        f = font(size)
        w = sum(f.getlength(p) if k == "t" else emoji_img(p, size).width + 8 for k, p in parts)
        if w <= max_w:
            break
        size -= 2
    lay = Image.new("RGBA", (W, int(size * 1.5)), (0, 0, 0, 0))
    d = ImageDraw.Draw(lay)
    for dy, col in ([(5, (255, 255, 255, 230))] if shadow else []) + [(0, fill)]:
        x = (W - w) / 2
        for k, p in parts:
            if k == "t":
                d.text((x, 8 + dy), p, font=f, fill=col)
                x += f.getlength(p)
            else:
                e = emoji_img(p, size)
                if dy == 0:
                    lay.alpha_composite(e, (round(x + 4), round(8 + size * 0.1)))
                x += e.width + 8
    return lay


def scaled(layer, scale, alpha):
    if layer is None or scale <= 0.01 or alpha <= 0:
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


def save(im, frames_dir, i):
    im.convert("RGB").save(os.path.join(frames_dir, f"{i:04d}.png"))


def title_pair(l1, l2):
    lay = Image.new("RGBA", (W, 240), (0, 0, 0, 0))
    lay.alpha_composite(text_layer(l1, 62, VIOLET), (0, 0))
    lay.alpha_composite(text_layer(l2, 84, PINK_DARK), (0, 92))
    return lay


# ---------- 앱 화면 장면 ----------

def phone_from_store(name):
    """스토어 스크린샷에서 폰(테두리 포함)만 잘라 둥근 모서리 투명하게"""
    im = Image.open(os.path.join(SHOTS, name + ".jpg")).convert("RGB")
    ys = [y for y in range(H) if sum(im.getpixel((540, y))) < 200]
    xs = [x for x in range(W) if sum(im.getpixel((x, 1000))) < 200]
    box = (xs[0], ys[0], xs[-1] + 1, ys[-1] + 1)
    ph = im.crop(box).convert("RGBA")
    m = Image.new("L", ph.size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, ph.width - 1, ph.height - 1), 70, fill=255)
    ph.putalpha(m)
    s = 0.93
    ph = ph.resize((int(ph.width * s), int(ph.height * s)), Image.LANCZOS)
    out = Image.new("RGBA", (ph.width + 120, ph.height + 120), (0, 0, 0, 0))
    out.alpha_composite(shadow_of(ph, 24, (124, 108, 242, 70), 16), (0, 0))
    out.alpha_composite(ph, (48, 48))
    return out


def scene_phone(key, seed):
    shot, l1, l2 = PHONE_SCENES[key]

    def render(bg, frames_dir):
        bubbles = Bubbles(seed)
        title = title_pair(l1, l2)
        ph = phone_from_store(shot)
        cy_end = 300 + ph.height / 2 - 30
        for i in range(N):
            t = i / FPS
            out_a = 1 - ease_out((t - 2.7) / 0.3) if t > 2.7 else 1
            im = bg.copy()
            bubbles.draw(im, t + seed)
            paste_center(im, scaled(title, 0.9 + 0.1 * ease_out_back(t / 0.45), ease_out(t / 0.35) * out_a), W / 2, 150)
            p = ease_out((t - 0.1) / 0.6)
            rot = (1 - p) * 6 + 0.6 * math.sin(t * 2)
            phn = scaled(ph, 0.92 + 0.08 * p, min(1, p * 1.6) * out_a)
            if phn is not None:
                phn = phn.rotate(rot, resample=Image.BICUBIC, expand=True)
            paste_center(im, phn, W / 2, cy_end + (1 - p) * 260 + 6 * math.sin(t * 2.4))
            save(im, frames_dir, i)
    return render


# ---------- 첫 화면 ----------

def scene_title(bg, frames_dir):
    bubbles = Bubbles(3)
    t1 = text_layer("Bubble", 190, PINK_DARK)
    t2 = text_layer("Chopsticks", 92, PINK_DARK)
    t3 = text_layer("Cats vs Hamsters 1:1 bubble battle", 52, VIOLET, shadow=False)
    ham = Image.open(os.path.join(ART, "art_ham_happy.webp")).convert("RGBA").resize((470, 470), Image.LANCZOS)
    cat = Image.open(os.path.join(ART, "art_cat_idle.webp")).convert("RGBA").resize((400, 400), Image.LANCZOS)
    for i in range(N):
        t = i / FPS
        out_a = 1 - ease_out((t - 2.7) / 0.3) if t > 2.7 else 1
        im = bg.copy()
        bubbles.draw(im, t)
        paste_center(im, scaled(t1, 0.85 + 0.15 * ease_out_back(t / 0.5), ease_out(t / 0.4) * out_a), W / 2, 420)
        paste_center(im, scaled(t2, 1, ease_out((t - 0.25) / 0.35) * out_a), W / 2, 620)
        paste_center(im, scaled(t3, 1, ease_out((t - 0.45) / 0.35) * out_a), W / 2, 740)
        ph, pc = ease_out_back((t - 0.2) / 0.6), ease_out_back((t - 0.5) / 0.6)
        paste_center(im, scaled(ham, 1, min(1, max(0, (t - 0.2) / 0.3)) * out_a), 330 - (1 - ph) * 300, 1230 + (1 - ph) * 500 + 14 * math.sin(t * 2.6))
        paste_center(im, scaled(cat, 1, min(1, max(0, (t - 0.5) / 0.3)) * out_a), 780 + (1 - pc) * 300, 1390 + (1 - pc) * 500 + 14 * math.sin(t * 2.6 + 1.3))
        save(im, frames_dir, i)


# ---------- 햄스터 친구들 ----------

def friend_card(name, img, new):
    cw, ch = 300, 330
    card = Image.new("RGBA", (cw + 40, ch + 40), (0, 0, 0, 0))
    d = ImageDraw.Draw(card)
    d.rounded_rectangle((20, 20, 20 + cw, 20 + ch), 34, fill=(255, 255, 255, 235))
    art = Image.open(os.path.join(ART, img + ".webp")).convert("RGBA").resize((236, 236), Image.LANCZOS)
    card.alpha_composite(art, (20 + (cw - 236) // 2, 34))
    f = font(44)
    tw = d.textlength(name, font=f)
    d.text((20 + (cw - tw) / 2, 20 + ch - 66), name, font=f, fill=TEXT)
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
    title.alpha_composite(text_layer("Meet the cute", 62, VIOLET), (0, 10))
    title.alpha_composite(text_layer("Hamster Squad", 100, PINK_DARK), (0, 96))
    sub = text_layer("Some even earn you points!", 52, VIOLET, shadow=False)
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
        save(im, frames_dir, i)


# ---------- 마지막 화면 ----------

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
    else:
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
    title = text_layer("Chopsticks", 124, PINK_DARK)
    sub = text_layer("Cats vs Hamsters: play free now!", 54, VIOLET, shadow=False)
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
        paste_center(im, scaled(sub, 1, ease_out((t - 0.6) / 0.3)), W / 2, 1090)
        pulse = 1 + 0.03 * math.sin(max(0, t - 1.2) * 5)
        paste_center(im, scaled(play, ease_out_back((t - 0.8) / 0.4) * pulse, min(1, max(0, (t - 0.8) / 0.2))), W / 2, 1290)
        paste_center(im, scaled(apple, ease_out_back((t - 0.95) / 0.4) * pulse, min(1, max(0, (t - 0.95) / 0.2))), W / 2, 1450)
        save(im, frames_dir, i)


def run(*args):
    subprocess.run(args, check=True)


def main():
    tmp = tempfile.mkdtemp()
    bg = background()
    scenes = [scene_title, scene_phone("story", 3), scene_phone("vs", 6), scene_phone("pop", 9),
              scene_phone("win", 12), scene_friends, scene_phone("ending", 18), scene_end]
    fd = os.path.join(tmp, "frames")
    os.makedirs(fd)
    for k, fn in enumerate(scenes):
        sd = os.path.join(tmp, f"s{k}")
        os.makedirs(sd)
        fn(bg, sd)
        for f in sorted(os.listdir(sd)):
            os.rename(os.path.join(sd, f), os.path.join(fd, f"{k * N + int(f[:4]):05d}.png"))
        print("scene", k + 1, "done", flush=True)
    run("ffmpeg", "-v", "error", "-y", "-framerate", str(FPS), "-i", os.path.join(fd, "%05d.png"), "-i", AUDIO,
        "-map", "0:v", "-map", "1:a", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-b:v", "1500k", "-maxrate", "2500k",
        "-bufsize", "4000k", "-preset", "slow", "-c:a", "copy", "-movflags", "+faststart", "-shortest", OUT)
    # 포스터: 제목이 다 나온 순간
    shutil.copy(os.path.join(fd, "00030.png"), os.path.join(tmp, "poster.png"))
    Image.open(os.path.join(tmp, "poster.png")).convert("RGB").save(POSTER, quality=85)
    shutil.rmtree(tmp)
    print("saved", OUT, POSTER)


if __name__ == "__main__":
    main()
