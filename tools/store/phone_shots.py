# 스토어용 9:16 휴대전화 스크린샷(1080×1920): 위쪽 두 줄 문구 + 폰 테두리 속 앱 화면. docs/store/phone_ko와 같은 모양.
#
# 1) 앱 화면 찍기 (영어 en / 일본어 ja):
#    SHOT_LANG=en SCREENSHOT_DIR=/tmp/shots_en ./gradlew testDebugUnitTest --tests '*.ScreenshotTest'
# 2) 합성 (마지막 인자는 문구 언어, 없으면 en):
#    python3 tools/store/phone_shots.py /tmp/shots_en <Jua 글꼴(.woff/.ttf)> docs/store/phone_en
#    python3 tools/store/phone_shots.py /tmp/shots_ja <Zen Maru Gothic Black(.ttf)> docs/store/phone_ja ja
#    python3 tools/store/phone_shots.py /tmp/shots_de <Fredoka 700(.woff)> docs/store/phone_de de
#    python3 tools/store/phone_shots.py /tmp/shots_pt <Fredoka 700(.woff)> docs/store/phone_pt pt
#    (Jua: npm pack @fontsource/jua → package/files/jua-latin-400-normal.woff
#     Fredoka(독일어: Jua에는 ä·ö·ü·ß가 없음): npm pack @fontsource/fredoka → package/files/fredoka-latin-700-normal.woff
#     Zen Maru Gothic: github.com/google/fonts ofl/zenmarugothic/ZenMaruGothic-Black.ttf · 이모지: Noto Color Emoji)
import os, random, re, sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont

SRC, FONT, OUT = sys.argv[1], sys.argv[2], sys.argv[3]
LANG = sys.argv[4] if len(sys.argv) > 4 else "en"
EMOJI = "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf"
W, H = 1080, 1920
VIOLET, PINK = (124, 108, 242), (224, 81, 143)

# (파일 이름, 앱 화면, 첫 줄, 둘째 줄) · 첫 장은 검색해서 들어온 사람이 바로 "그 손가락 게임"인 걸 알게
SHOTS_BY_LANG = {
    "en": [
        ("1_game", "game", "The Chopsticks finger game", "Hit 5 and 💥 POP!"),
        ("2_vs", "vs", "Real-time 1:1 battles", "with players worldwide"),
        ("3_shot_pop", "shot_pop", "Attack, split, revive", "one move flips the game"),
        ("4_win_unicorn", "win_unicorn", "Every hamster has its own", "🌈 victory show"),
        ("5_lobby", "lobby_rabbit", "Ranks, friend battles", "and AI battles in one place"),
        ("6_story", "prologue_1", "The Cat Kingdom vs", "🐹 the hamsters' revolt"),
        ("7_land_shop", "land_shop", "Collect cute hamsters", "and save up for 🌈 Land"),
        ("8_land_ending", "land_ending_6", "Our very own land at last", "🚩 unlock the ending"),
    ],
    # 일본에서는 젓가락 손가락 게임을 「割り箸(わりばし)」라고 부름 → 첫 장에 그 이름
    "ja": [
        ("1_game", "game", "あの指遊び「割り箸」が", "5になったら💥パン！"),
        ("2_vs", "vs", "リアルタイム1対1バトル", "世界中のプレイヤーと"),
        ("3_shot_pop", "shot_pop", "攻撃・分割・復活", "一手で形勢逆転！"),
        ("4_win_unicorn", "win_unicorn", "ハムスターごとにちがう", "🌈 勝利の演出"),
        ("5_lobby", "lobby_rabbit", "ランク戦・友だち対戦", "AI対戦もこれひとつで"),
        ("6_story", "prologue_1", "ネコ王国 vs", "🐹 ハムスターの独立運動"),
        ("7_land_shop", "land_shop", "かわいいハムスターを集めて", "🌈 土地を手に入れよう"),
        ("8_land_ending", "land_ending_6", "ついに自分たちの土地へ", "🚩 エンディング解放"),
    ],
    "de": [
        ("1_game", "game", "Das Fingerspiel vom Schulhof", "Bei 5 macht's 💥 PLOPP!"),
        ("2_vs", "vs", "Echtzeit-Duelle 1:1", "gegen Spieler weltweit"),
        ("3_shot_pop", "shot_pop", "Angreifen, teilen, retten", "ein Zug dreht das Spiel"),
        ("4_win_unicorn", "win_unicorn", "Jeder Hamster hat seine", "🌈 eigene Siegesshow"),
        ("5_lobby", "lobby_rabbit", "Ränge, Freundesduelle", "und KI-Duelle an einem Ort"),
        ("6_story", "prologue_1", "Das Katzenkönigreich gegen", "🐹 den Aufstand der Hamster"),
        ("7_land_shop", "land_shop", "Sammle süße Hamster", "und spar auf 🌈 dein Land"),
        ("8_land_ending", "land_ending_6", "Endlich ein eigenes Land", "🚩 schalte das Ende frei"),
    ],
    "pt": [
        ("1_game", "game", "O jogo de dedos do recreio", "Chegou a 5? 💥 POP!"),
        ("2_vs", "vs", "Batalhas 1x1 em tempo real", "contra jogadores do mundo todo"),
        ("3_shot_pop", "shot_pop", "Ataque, divida, reviva", "uma jogada vira o jogo"),
        ("4_win_unicorn", "win_unicorn", "Cada hamster tem seu próprio", "🌈 show de vitória"),
        ("5_lobby", "lobby_rabbit", "Ranks, duelos com amigos", "e batalhas contra a IA"),
        ("6_story", "prologue_1", "O Reino dos Gatos contra", "🐹 a revolta dos hamsters"),
        ("7_land_shop", "land_shop", "Colecione hamsters fofos", "e junte pontos para a 🌈 Terra"),
        ("8_land_ending", "land_ending_6", "Enfim, uma terra só nossa", "🚩 desbloqueie o final"),
    ],
}
SHOTS = SHOTS_BY_LANG[LANG]

EMOJI_RE = re.compile("[\U0001F000-\U0001FFFF☀-➿]️?")


def background():
    a, b = (255, 213, 235), (207, 197, 255)
    small = Image.new("RGB", (W // 8, H // 8))
    px = small.load()
    for y in range(small.height):
        for x in range(small.width):
            t = x / small.width * 0.35 + y / small.height * 0.65
            px[x, y] = tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))
    return small.resize((W, H), Image.BICUBIC).convert("RGBA")


def bubble(r):
    s = r * 2 + 4
    im = Image.new("RGBA", (s, s))
    d = ImageDraw.Draw(im)
    d.ellipse((2, 2, s - 2, s - 2), fill=(255, 255, 255, 70), outline=(255, 255, 255, 200), width=max(2, r // 30))
    hr = r // 4
    d.ellipse((r // 2, r // 2, r // 2 + hr, r // 2 + hr), fill=(255, 255, 255, 220))
    return im


def emoji_img(ch, size):
    f = ImageFont.truetype(EMOJI, 109)
    im = Image.new("RGBA", (140, 140))
    ImageDraw.Draw(im).text((0, 0), ch, font=f, embedded_color=True)
    im = im.crop(im.getbbox())
    return im.resize((round(im.width * size / im.height), size), Image.LANCZOS)


def runs(text):
    out, i = [], 0
    for m in EMOJI_RE.finditer(text):
        if m.start() > i:
            out.append(("t", text[i:m.start()]))
        out.append(("e", m.group()))
        i = m.end()
    if i < len(text):
        out.append(("t", text[i:]))
    return out


def line_width(parts, f, size):
    w = 0
    for kind, s in parts:
        w += f.getlength(s) if kind == "t" else emoji_img(s, size).width + 4
    return w


def draw_line(base, text, y, color, size):
    parts = runs(text)
    while True:
        f = ImageFont.truetype(FONT, size)
        w = line_width(parts, f, size)
        if w <= W - 90:
            break
        size -= 2
    layer = Image.new("RGBA", base.size)
    d = ImageDraw.Draw(layer)
    x = (W - w) / 2
    for kind, s in parts:
        if kind == "t":
            d.text((x, y), s, font=f, fill=color + (255,), stroke_width=6, stroke_fill=(255, 255, 255, 255))
            x += f.getlength(s)
        else:
            e = emoji_img(s, size)
            layer.alpha_composite(e, (round(x + 2), round(y + size * 0.12)))
            x += e.width + 4
    shadow = layer.split()[3].filter(ImageFilter.GaussianBlur(8)).point(lambda v: v * 0.35)
    sh = Image.new("RGBA", base.size, VIOLET + (0,))
    sh.putalpha(shadow)
    base.alpha_composite(sh, (0, 6))
    base.alpha_composite(layer)


def phone(shot):
    sw = 638
    scr = shot.convert("RGBA").resize((sw, round(shot.height * sw / shot.width)), Image.LANCZOS)
    sh = scr.height
    bez = 14
    fw, fh = sw + bez * 2, sh + bez * 2
    frame = Image.new("RGBA", (fw, fh))
    ImageDraw.Draw(frame).rounded_rectangle((0, 0, fw - 1, fh - 1), radius=70, fill=(42, 34, 54, 255))
    mask = Image.new("L", scr.size)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, sw - 1, sh - 1), radius=58, fill=255)
    frame.paste(scr, (bez, bez), mask)
    return frame


def main():
    os.makedirs(OUT, exist_ok=True)
    for i, (name, src, l1, l2) in enumerate(SHOTS):
        rnd = random.Random(i * 7 + 3)
        im = background()
        for _ in range(6):
            r = rnd.randint(36, 90)
            im.alpha_composite(bubble(r), (rnd.choice([rnd.randint(-40, 160), rnd.randint(860, 1040)]), rnd.randint(250, 1800)))
        draw_line(im, l1, 86, VIOLET, 84)
        draw_line(im, l2, 190, PINK, 96)
        p = phone(Image.open(os.path.join(SRC, src + ".png")))
        top = 380
        if top + p.height > H - 30:  # 길면 아래를 잘라 냄 (한국어판처럼 화면 아래가 살짝 잘려도 됨)
            p = p.crop((0, 0, p.width, H - 30 - top))
        sh = Image.new("RGBA", im.size)
        ImageDraw.Draw(sh).rounded_rectangle(((W - p.width) // 2, top + 18, (W + p.width) // 2, top + p.height + 18), 70, fill=VIOLET + (70,))
        im.alpha_composite(sh.filter(ImageFilter.GaussianBlur(22)))
        im.alpha_composite(p, ((W - p.width) // 2, top))
        im.convert("RGB").save(os.path.join(OUT, name + ".jpg"), quality=92)
        print("saved", name)


main()
