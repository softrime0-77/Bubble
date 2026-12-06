# 스토어용 9:16 휴대전화 스크린샷(1080×1920): 위쪽 두 줄 문구 + 폰 테두리 속 앱 화면. docs/store/phone_ko와 같은 모양.
#
# 1) 앱 화면 찍기 (영어 en / 일본어 ja):
#    SHOT_LANG=en SCREENSHOT_DIR=/tmp/shots_en ./gradlew testDebugUnitTest --tests '*.ScreenshotTest'
# 2) 합성 (마지막 인자는 문구 언어, 없으면 en):
#    python3 tools/store/phone_shots.py /tmp/shots_en <Jua 글꼴(.woff/.ttf)> docs/store/phone_en
#    python3 tools/store/phone_shots.py /tmp/shots_ja <Zen Maru Gothic Black(.ttf)> docs/store/phone_ja ja
#    python3 tools/store/phone_shots.py /tmp/shots_de <Fredoka 700(.woff)> docs/store/phone_de de
#    python3 tools/store/phone_shots.py /tmp/shots_pt <Fredoka 700(.woff)> docs/store/phone_pt pt
#    다른 언어 글꼴 (github.com/google/fonts ofl/…): zh NotoSansSC · hi Baloo2 · ar BalooBhaijaan2 · th Mali-Bold · ru·vi Nunito · es·fr·id Fredoka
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
    "zh": [
        ("1_game", "game", "经典手指游戏「碰手指」", "加到5就 💥 啪！"),
        ("2_vs", "vs", "实时1对1对战", "和全世界玩家一较高下"),
        ("3_shot_pop", "shot_pop", "攻击、分裂、复活", "一步就能翻盘"),
        ("4_win_unicorn", "win_unicorn", "每只仓鼠都有", "🌈 专属胜利演出"),
        ("5_lobby", "lobby_rabbit", "段位赛、好友对战", "AI对战一应俱全"),
        ("6_story", "prologue_1", "猫咪王国 vs", "🐹 仓鼠的独立运动"),
        ("7_land_shop", "land_shop", "收集可爱的仓鼠", "攒分买下 🌈 土地"),
        ("8_land_ending", "land_ending_6", "终于有了自己的土地", "🚩 解锁结局"),
    ],
    "tw": [
        ("1_game", "game", "經典手指遊戲「碰手指」", "加到5就 💥 啪！"),
        ("2_vs", "vs", "即時1對1對戰", "和全世界玩家一較高下"),
        ("3_shot_pop", "shot_pop", "攻擊、分裂、復活", "一步就能翻盤"),
        ("4_win_unicorn", "win_unicorn", "每隻倉鼠都有", "🌈 專屬勝利演出"),
        ("5_lobby", "lobby_rabbit", "段位賽、好友對戰", "AI對戰一應俱全"),
        ("6_story", "prologue_1", "貓咪王國 vs", "🐹 倉鼠的獨立運動"),
        ("7_land_shop", "land_shop", "收集可愛的倉鼠", "攢分買下 🌈 土地"),
        ("8_land_ending", "land_ending_6", "終於有了自己的土地", "🚩 解鎖結局"),
    ],
    "hi": [
        ("1_game", "game", "बचपन का उंगलियों वाला खेल", "5 हुआ तो 💥 फट!"),
        ("2_vs", "vs", "रियल-टाइम 1:1 मुकाबले", "दुनिया भर के खिलाड़ियों से"),
        ("3_shot_pop", "shot_pop", "हमला करो, बाँटो, बचाओ", "एक चाल से बाज़ी पलटो"),
        ("4_win_unicorn", "win_unicorn", "हर हैम्स्टर का अपना", "🌈 जीत का जश्न"),
        ("5_lobby", "lobby_rabbit", "रैंक, दोस्तों से मुकाबला", "और AI मैच एक ही जगह"),
        ("6_story", "prologue_1", "बिल्ली साम्राज्य बनाम", "🐹 हैम्स्टरों की बगावत"),
        ("7_land_shop", "land_shop", "प्यारे हैम्स्टर जमा करो", "और 🌈 ज़मीन के लिए अंक बचाओ"),
        ("8_land_ending", "land_ending_6", "आख़िरकार अपनी ज़मीन", "🚩 एंडिंग अनलॉक करो"),
    ],
    "es": [
        ("1_game", "game", "El juego de dedos del recreo", "¿Llegaste a 5? 💥 ¡PUM!"),
        ("2_vs", "vs", "Batallas 1 vs 1 en tiempo real", "contra jugadores de todo el mundo"),
        ("3_shot_pop", "shot_pop", "Ataca, divide, revive", "una jugada lo cambia todo"),
        ("4_win_unicorn", "win_unicorn", "Cada hámster tiene su propio", "🌈 show de victoria"),
        ("5_lobby", "lobby_rabbit", "Rangos, retos con amigos", "y batallas contra la IA"),
        ("6_story", "prologue_1", "El Reino de los Gatos contra", "🐹 la revuelta de los hámsteres"),
        ("7_land_shop", "land_shop", "Colecciona hámsteres tiernos", "y ahorra para la 🌈 Tierra"),
        ("8_land_ending", "land_ending_6", "Por fin, una tierra propia", "🚩 desbloquea el final"),
    ],
    "fr": [
        ("1_game", "game", "Le jeu de doigts de la récré", "À 5, ça fait 💥 POP !"),
        ("2_vs", "vs", "Duels 1 contre 1 en temps réel", "contre des joueurs du monde entier"),
        ("3_shot_pop", "shot_pop", "Attaque, divise, ressuscite", "un seul coup change tout"),
        ("4_win_unicorn", "win_unicorn", "Chaque hamster a son propre", "🌈 show de victoire"),
        ("5_lobby", "lobby_rabbit", "Rangs, duels entre amis", "et matchs contre l'IA"),
        ("6_story", "prologue_1", "Le Royaume des Chats contre", "🐹 la révolte des hamsters"),
        ("7_land_shop", "land_shop", "Collectionne des hamsters mignons", "et économise pour la 🌈 Terre"),
        ("8_land_ending", "land_ending_6", "Enfin une terre à nous", "🚩 débloque la fin"),
    ],
    "ar": [
        ("1_game", "game", "لعبة الأصابع من أيام المدرسة", "وصلت 5؟ 💥 بوب!"),
        ("2_vs", "vs", "معارك 1 ضد 1 مباشرة", "مع لاعبين من كل العالم"),
        ("3_shot_pop", "shot_pop", "هاجم، قسّم، أنعش", "حركة واحدة تقلب اللعبة"),
        ("4_win_unicorn", "win_unicorn", "لكل هامستر", "🌈 احتفال فوز خاص به"),
        ("5_lobby", "lobby_rabbit", "رتب وتحدي الأصدقاء", "ومعارك ضد الذكاء الاصطناعي"),
        ("6_story", "prologue_1", "مملكة القطط ضد", "🐹 ثورة الهامسترات"),
        ("7_land_shop", "land_shop", "اجمع هامسترات لطيفة", "ووفّر لشراء 🌈 الأرض"),
        ("8_land_ending", "land_ending_6", "أخيرًا أرض خاصة بنا", "🚩 افتح النهاية"),
    ],
    "ru": [
        ("1_game", "game", "Та самая игра на пальцах", "Набрал 5? 💥 ХЛОП!"),
        ("2_vs", "vs", "Бои 1 на 1 в реальном времени", "с игроками со всего мира"),
        ("3_shot_pop", "shot_pop", "Атакуй, дели, воскрешай", "один ход меняет всё"),
        ("4_win_unicorn", "win_unicorn", "У каждого хомяка", "🌈 своё шоу победы"),
        ("5_lobby", "lobby_rabbit", "Ранги, бои с друзьями", "и матчи против ИИ"),
        ("6_story", "prologue_1", "Кошачье королевство против", "🐹 восстания хомяков"),
        ("7_land_shop", "land_shop", "Собирай милых хомяков", "и копи на 🌈 Землю"),
        ("8_land_ending", "land_ending_6", "Наконец-то своя земля", "🚩 открой концовку"),
    ],
    "th": [
        ("1_game", "game", "เกมนิ้วมือสมัยเด็ก", "ครบ 5 เมื่อไหร่ 💥 ป๊อป!"),
        ("2_vs", "vs", "ดวลสด 1 ต่อ 1", "กับผู้เล่นทั่วโลก"),
        ("3_shot_pop", "shot_pop", "โจมตี แยก ชุบชีวิต", "พลิกเกมได้ในตาเดียว"),
        ("4_win_unicorn", "win_unicorn", "แฮมสเตอร์แต่ละตัว", "🌈 มีโชว์ชัยชนะของตัวเอง"),
        ("5_lobby", "lobby_rabbit", "แรงก์ ดวลกับเพื่อน", "และดวลกับ AI ในที่เดียว"),
        ("6_story", "prologue_1", "อาณาจักรแมว ปะทะ", "🐹 การปฏิวัติของแฮมสเตอร์"),
        ("7_land_shop", "land_shop", "สะสมแฮมสเตอร์สุดน่ารัก", "แล้วเก็บแต้มซื้อ 🌈 ดินแดน"),
        ("8_land_ending", "land_ending_6", "ในที่สุดก็มีดินแดนของเรา", "🚩 ปลดล็อกตอนจบ"),
    ],
    "vi": [
        ("1_game", "game", "Trò chơi ngón tay tuổi thơ", "Đủ 5 là 💥 BỤP!"),
        ("2_vs", "vs", "Đấu 1:1 thời gian thực", "với người chơi khắp thế giới"),
        ("3_shot_pop", "shot_pop", "Tấn công, chia, hồi sinh", "một nước lật ngược thế cờ"),
        ("4_win_unicorn", "win_unicorn", "Mỗi hamster có màn", "🌈 ăn mừng chiến thắng riêng"),
        ("5_lobby", "lobby_rabbit", "Xếp hạng, đấu với bạn bè", "và đấu với AI"),
        ("6_story", "prologue_1", "Vương quốc Mèo đối đầu", "🐹 cuộc nổi dậy của hamster"),
        ("7_land_shop", "land_shop", "Sưu tầm hamster dễ thương", "và tích điểm mua 🌈 Vùng đất"),
        ("8_land_ending", "land_ending_6", "Cuối cùng cũng có đất riêng", "🚩 mở khóa kết thúc"),
    ],
    "id": [
        ("1_game", "game", "Permainan jari masa kecil", "Sampai 5? 💥 POP!"),
        ("2_vs", "vs", "Duel 1 lawan 1 real-time", "dengan pemain di seluruh dunia"),
        ("3_shot_pop", "shot_pop", "Serang, belah, hidupkan lagi", "satu langkah membalikkan keadaan"),
        ("4_win_unicorn", "win_unicorn", "Setiap hamster punya", "🌈 pertunjukan kemenangan sendiri"),
        ("5_lobby", "lobby_rabbit", "Peringkat, duel teman", "dan duel melawan AI"),
        ("6_story", "prologue_1", "Kerajaan Kucing melawan", "🐹 pemberontakan hamster"),
        ("7_land_shop", "land_shop", "Koleksi hamster lucu", "dan menabung untuk 🌈 Lahan"),
        ("8_land_ending", "land_ending_6", "Akhirnya punya lahan sendiri", "🚩 buka ending-nya"),
    ],
}
SHOTS = SHOTS_BY_LANG[LANG]
RTL = LANG == "ar"


def load_font(size):
    """가변 글꼴(Noto Sans SC · Baloo 2 · Nunito 등)은 가장 굵게"""
    f = ImageFont.truetype(FONT, size)
    try:
        axes = f.get_variation_axes()
        f.set_variation_by_axes([ax["maximum"] for ax in axes])
    except Exception:
        pass
    return f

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
    if RTL:  # 아랍어: 글자 덩어리를 오른쪽부터 (덩어리 안은 raqm이 RTL로 그림)
        parts = parts[::-1]
    while True:
        f = load_font(size)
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
