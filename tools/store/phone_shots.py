# 스토어용 9:16 휴대전화 스크린샷(1080×1920): 위쪽 두 줄 문구 + 폰 테두리 속 앱 화면. docs/store/phone_ko와 같은 모양.
#
# 1) 앱 화면 찍기 (영어):
#    SHOT_LANG=en SCREENSHOT_DIR=/tmp/shots_en ./gradlew testDebugUnitTest --tests '*.ScreenshotTest'
# 2) 합성:
#    python3 tools/store/phone_shots.py /tmp/shots_en <Jua 글꼴(.woff/.ttf)> docs/store/phone_en
#    (Jua: npm pack @fontsource/jua → package/files/jua-latin-400-normal.woff · 이모지: Noto Color Emoji)
#
# 일본어: SHOT_LANG=ja 로 찍은 뒤, 넷째 인자에 ja
#    python3 tools/store/phone_shots.py /tmp/shots_ja <M PLUS Rounded 1c 800 .ttf> docs/store/phone_ja ja
#    (글꼴: npm pack @fontsource/m-plus-rounded-1c → files/*-800-normal.woff 조각들을 fontTools로 합쳐 한 .ttf로)
#
# 다른 언어도 같은 방법 (넷째 인자 = 언어 코드). 글꼴은 fontsource 조각을 합친 것:
#    es fr de pt ru vi id: m-plus-rounded-1c 800 · zh: zcool-kuaile 400 · tw(번체): Noto Sans SC(번체 글자 포함) · hi: baloo-2 800
#    ar: baloo-bhaijaan-2 800 (Pillow raqm 필요) · th: mitr 600
import os, random, re, sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont

SRC, FONT, OUT = sys.argv[1], sys.argv[2], sys.argv[3]
LANG = sys.argv[4] if len(sys.argv) > 4 else "en"
EMOJI = "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf"
W, H = 1080, 1920
VIOLET, PINK = (124, 108, 242), (224, 81, 143)

# (파일 이름, 앱 화면, 첫 줄, 둘째 줄) · 첫 장은 검색해서 들어온 사람이 바로 "그 손가락 게임"인 걸 알게
SHOTS = [
    ("1_game", "game", "The Chopsticks finger game", "Hit 5 and 💥 POP!"),
    ("2_vs", "vs", "Real-time 1:1 battles", "with players worldwide"),
    ("3_shot_pop", "shot_pop", "Attack, split, revive", "one move flips the game"),
    ("4_win_unicorn", "win_unicorn", "Every hamster has its own", "🌈 victory show"),
    ("5_lobby", "lobby_rabbit", "Ranks, friend battles", "and AI battles in one place"),
    ("6_story", "prologue_1", "The Cat Kingdom vs", "🐹 the hamsters' revolt"),
    ("7_land_shop", "land_shop", "Collect cute hamsters", "and save up for 🌈 Land"),
    ("8_land_ending", "land_ending_6", "Our very own land at last", "🚩 unlock the ending"),
]

# 언어별 문구 (첫 줄, 둘째 줄) · 순서는 SHOTS와 같음. 일본에서는 이 손가락 놀이를 「わりばし」라고 부름
CAPTIONS = {
    "ja": [("あの指遊び「わりばし」が", "5になったら 💥 パン！"), ("リアルタイム1対1バトル", "世界中のプレイヤーと"),
           ("攻撃・分割・復活", "一手で形勢逆転！"), ("ハムスターごとにちがう", "🌈 勝利の演出"),
           ("ランク・友だち対戦", "AI対戦もここで遊べる"), ("大きなネコ王国 vs", "🐹 ハムスターの独立大作戦"),
           ("かわいいハムスターを集めて", "🌈 土地を目指そう"), ("ついに自分たちの土地！", "🚩 エンディングを解放")],
    "zh": [("童年的手指游戏", "加到5就 💥 砰！"), ("实时1对1对战", "和全世界玩家一起"),
           ("攻击、分割、复活", "一步扭转局势！"), ("每只仓鼠都有专属", "🌈 胜利表演"),
           ("段位、好友对战", "AI对战也在这里"), ("巨大的猫咪王国 vs", "🐹 仓鼠独立大作战"),
           ("收集可爱的仓鼠", "攒分买下 🌈 土地"), ("终于有了自己的土地！", "🚩 解锁结局")],
    "tw": [("童年的手指遊戲", "加到5就 💥 砰！"), ("即時1對1對戰", "和全世界玩家一起"),
           ("攻擊、分割、復活", "一步扭轉局勢！"), ("每隻倉鼠都有專屬", "🌈 勝利表演"),
           ("段位、好友對戰", "AI對戰也在這裡"), ("巨大的貓咪王國 vs", "🐹 倉鼠獨立大作戰"),
           ("收集可愛的倉鼠", "攢分買下 🌈 土地"), ("終於有了自己的土地！", "🚩 解鎖結局")],
    "hi": [("बचपन का उंगलियों वाला खेल", "5 होते ही 💥 पॉप!"), ("रियल-टाइम 1:1 मुकाबले", "दुनिया भर के खिलाड़ियों से"),
           ("हमला, बाँटना, वापस लाना", "एक चाल से बाज़ी पलटो!"), ("हर हैम्स्टर का अपना", "🌈 जीत का जश्न"),
           ("रैंक, दोस्तों से मुकाबला", "और AI मुकाबले भी"), ("बड़ा बिल्ली साम्राज्य बनाम", "🐹 हैम्स्टरों की आज़ादी"),
           ("प्यारे हैम्स्टर इकट्ठा करो", "और 🌈 ज़मीन के लिए बचत करो"), ("आख़िरकार अपनी ज़मीन!", "🚩 एंडिंग अनलॉक करो")],
    "es": [("El clásico juego de dedos", "¡Llega a 5 y 💥 POP!"), ("Duelos 1 vs 1 en vivo", "con todo el mundo"),
           ("Ataca, divide, revive", "¡una jugada lo cambia todo!"), ("Cada hámster tiene su propio", "🌈 show de victoria"),
           ("Rangos, duelos con amigos", "y partidas contra la IA"), ("El Reino de los Gatos vs", "🐹 la revolución hámster"),
           ("Colecciona hámsteres", "y ahorra para la 🌈 Tierra"), ("¡Por fin, nuestra tierra!", "🚩 desbloquea el final")],
    "fr": [("Le jeu de doigts d’enfance", "Atteins 5 et 💥 POP !"), ("Duels 1 contre 1 en direct", "contre le monde entier"),
           ("Attaque, divise, ressuscite", "un coup peut tout changer !"), ("Chaque hamster a son propre", "🌈 show de victoire"),
           ("Rangs, duels entre amis", "et parties contre l’IA"), ("Le Royaume des Chats vs", "🐹 la révolte des hamsters"),
           ("Collectionne les hamsters", "et économise pour la 🌈 Terre"), ("Enfin notre propre terre !", "🚩 débloque la fin")],
    "ar": [("لعبة الأصابع الكلاسيكية", "اوصل إلى 5 و 💥 فرقعة!"), ("مباريات 1 ضد 1 مباشرة", "مع لاعبين من كل العالم"),
           ("هجوم، تقسيم، إحياء", "حركة واحدة تقلب اللعبة!"), ("لكل هامستر عرض خاص", "🌈 للفوز"),
           ("رتب ومباريات مع الأصدقاء", "ومباريات ضد الذكاء الاصطناعي"), ("مملكة القطط ضد", "🐹 ثورة الهامستر"),
           ("اجمع هامسترات لطيفة", "وادّخر لشراء 🌈 الأرض"), ("أخيرًا أرض خاصة بنا!", "🚩 افتح النهاية")],
    "de": [("Das Fingerspiel von früher", "Bei 5 macht es 💥 PLOPP!"), ("1-gegen-1 in Echtzeit", "gegen Spieler weltweit"),
           ("Angreifen, teilen, retten", "ein Zug dreht alles!"), ("Jeder Hamster hat seine eigene", "🌈 Siegesshow"),
           ("Ränge, Duelle mit Freunden", "und KI-Matches"), ("Das Katzenkönigreich vs", "🐹 die Hamster-Revolte"),
           ("Sammle süße Hamster", "und spare für das 🌈 Land"), ("Endlich unser eigenes Land!", "🚩 schalte das Ende frei")],
    "pt": [("O jogo de dedos da infância", "Chegou a 5, 💥 POP!"), ("Duelos 1 x 1 ao vivo", "com o mundo todo"),
           ("Ataque, divida, reviva", "uma jogada vira o jogo!"), ("Cada hamster tem seu próprio", "🌈 show de vitória"),
           ("Ranks, duelos com amigos", "e partidas contra a IA"), ("O Reino dos Gatos vs", "🐹 a revolta dos hamsters"),
           ("Colecione hamsters fofos", "e junte para a 🌈 Terra"), ("Enfim, nossa própria terra!", "🚩 desbloqueie o final")],
    "ru": [("Игра на пальцах из детства", "Набрал 5 — 💥 ПУФ!"), ("Дуэли 1 на 1 онлайн", "с игроками всего мира"),
           ("Атакуй, дели, возрождай", "один ход решает всё!"), ("У каждого хомяка своё", "🌈 шоу победы"),
           ("Ранги, бои с друзьями", "и матчи против ИИ"), ("Королевство кошек против", "🐹 восстания хомяков"),
           ("Собирай милых хомяков", "и копи на 🌈 Землю"), ("Наконец своя земля!", "🚩 открой концовку")],
    "th": [("เกมนิ้วมือสมัยเด็ก", "ครบ 5 แล้ว 💥 ป๊อป!"), ("ดวล 1 ต่อ 1 แบบเรียลไทม์", "กับผู้เล่นทั่วโลก"),
           ("โจมตี แยก ชุบชีวิต", "ตาเดียวพลิกเกมได้!"), ("แฮมสเตอร์แต่ละตัวมี", "🌈 โชว์ชัยชนะของตัวเอง"),
           ("แรงก์ ดวลกับเพื่อน", "และเล่นกับ AI ได้ที่นี่"), ("อาณาจักรแมวยักษ์ ปะทะ", "🐹 การปฏิวัติของแฮมสเตอร์"),
           ("สะสมแฮมสเตอร์น่ารัก", "แล้วเก็บแต้มซื้อ 🌈 ที่ดิน"), ("ในที่สุดก็มีที่ดินของเรา!", "🚩 ปลดล็อกตอนจบ")],
    "vi": [("Trò chơi ngón tay tuổi thơ", "Chạm 5 là 💥 BỤP!"), ("Đấu 1 vs 1 thời gian thực", "với người chơi khắp thế giới"),
           ("Tấn công, tách, hồi sinh", "một nước lật ngược thế cờ!"), ("Mỗi hamster có riêng", "🌈 màn mừng chiến thắng"),
           ("Hạng, đấu với bạn bè", "và đấu với AI"), ("Vương quốc Mèo khổng lồ vs", "🐹 cuộc nổi dậy của hamster"),
           ("Sưu tầm hamster dễ thương", "và tích điểm mua 🌈 Đất"), ("Cuối cùng cũng có đất riêng!", "🚩 mở khóa cái kết")],
    "id": [("Permainan jari masa kecil", "Sampai 5, 💥 POP!"), ("Duel 1 lawan 1 real-time", "dengan pemain di seluruh dunia"),
           ("Serang, belah, hidupkan lagi", "satu langkah membalik keadaan!"), ("Setiap hamster punya", "🌈 aksi menang sendiri"),
           ("Peringkat, duel dengan teman", "dan lawan AI di sini"), ("Kerajaan Kucing raksasa vs", "🐹 pemberontakan hamster"),
           ("Kumpulkan hamster lucu", "dan menabung untuk 🌈 Tanah"), ("Akhirnya tanah kita sendiri!", "🚩 buka endingnya")],
}
RTL = LANG == "ar"
if LANG in CAPTIONS:
    SHOTS = [(n, src, *CAPTIONS[LANG][i]) for i, (n, src, _, _) in enumerate(SHOTS)]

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
    if RTL:  # 아랍어: 글자 덩어리 순서를 뒤집어 오른쪽부터 (각 덩어리 안은 raqm이 알아서)
        parts = parts[::-1]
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
