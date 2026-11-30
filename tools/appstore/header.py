# App Store 제품 페이지 헤더(5244×2950, 3840×1646)
# 사용: python3 tools/appstore/header.py app/src/main/res/drawable-nodpi docs/store/appstore_header
import sys, os, random
from PIL import Image, ImageDraw, ImageFilter
res, out = sys.argv[1], sys.argv[2]
TOP, BOT = (253, 226, 240), (220, 212, 252)   # 앱 배경과 같은 분홍 → 연보라

def art(name, d):
    return Image.open(os.path.join(res, name)).convert('RGBA').resize((d, d), Image.LANCZOS)

def bubble(d, tint, alpha=70):
    """반투명 광택 방울 (테두리 + 하이라이트). 블러가 잘리지 않게 안쪽에만 그림"""
    b = Image.new('RGBA', (d, d), (0, 0, 0, 0))
    g = ImageDraw.Draw(b)
    g.ellipse((0, 0, d - 1, d - 1), fill=tint + (alpha,), outline=(255, 255, 255, 230), width=max(3, d // 70))
    h = Image.new('RGBA', (d, d), (0, 0, 0, 0))
    ImageDraw.Draw(h).ellipse((d * .2, d * .14, d * .34, d * .26), fill=(255, 255, 255, 200))
    return Image.alpha_composite(b, h.filter(ImageFilter.GaussianBlur(d / 90)))

def shadow(d):
    m = d // 4
    sh = Image.new('RGBA', (d + 2 * m, d + 2 * m), (0, 0, 0, 0))
    ImageDraw.Draw(sh).ellipse((m, m, m + d, m + d), fill=(120, 80, 170, 55))
    return sh.filter(ImageFilter.GaussianBlur(d / 20)), m

def make(W, H, path):
    random.seed(7)
    img = Image.new('RGBA', (W, H))
    px = ImageDraw.Draw(img)
    for y in range(H):
        t = y / (H - 1)
        px.line([(0, y), (W, y)], fill=tuple(round(a + (b - a) * t) for a, b in zip(TOP, BOT)) + (255,))
    # 배경의 작은 방울들
    for _ in range(40):
        d = random.randint(H // 40, H // 9)
        img.alpha_composite(bubble(d, (255, 255, 255), 60),
                            (random.randint(0, W - d), random.randint(0, H - d)))
    cx, cy, u = W // 2, H // 2, H
    def put(name, tint, d, x, y, own_bubble=False):
        sh, m = shadow(int(d * (.86 if own_bubble else 1)))
        img.alpha_composite(sh, (int(x - sh.width / 2), int(y - sh.height / 2 + d * .04)))
        if own_bubble:   # 고양이·햄스터 그림은 방울이 이미 그려져 있음
            a = art(name, d)
            img.alpha_composite(a, (int(x - d / 2), int(y - d / 2)))
        else:
            bb = bubble(d, tint)
            a = art(name, int(d * .82))
            bb.alpha_composite(a, ((d - a.width) // 2, (d - a.height) // 2 + d // 30))
            img.alpha_composite(bb, (int(x - d / 2), int(y - d / 2)))
    # 가운데: 고양이 vs 햄스터 (주요 요소는 가운데에 모아 어느 방향으로 잘려도 보이게)
    put('art_cat_happy.webp', (250, 205, 170), int(u * .62), cx - u * .36, cy, True)
    put('art_ham_happy.webp', (215, 190, 250), int(u * .62), cx + u * .36, cy, True)
    # 양옆 작은 친구들
    for name, tint, dx, dy, s in [
        ('skin_rabbit_idle.webp', (255, 220, 235), -.82, -.18, .24),
        ('skin_unicorn_idle.webp', (230, 215, 255), .82, -.2, .24),
        ('skin_lucky_cat_idle.webp', (255, 230, 200), -.78, .25, .2),
        ('skin_gold_hamster_idle.webp', (255, 240, 200), .8, .24, .2),
    ]:
        d = int(u * s)
        off = min(u * abs(dx), W / 2 - d * .65)
        put(name, tint, d, cx + (off if dx > 0 else -off), cy + u * dy)
    img.convert('RGB').save(path, optimize=True)
    print(path, img.size)

os.makedirs(out, exist_ok=True)
make(5244, 2950, os.path.join(out, 'header_5244x2950.png'))
make(3840, 1646, os.path.join(out, 'header_3840x1646.png'))
