# 언어별 홍보 영상(docs/promo/promo_<언어>.mp4): 영어 영상(make_promo_en.py)과 같은 8장면 × 3초 = 24초, 1080×1920, 30fps
# 앱 화면은 그 언어 스토어 스크린샷(docs/store/phone_<언어>)에서 잘라 씀. 배경 음악은 한국어 영상 것을 그대로.
# 사용: python3 tools/promo/make_promo_i18n.py <언어> <글꼴 파일>
#   글꼴은 tools/store/phone_shots.py와 같은 것 (ja·es·fr·de·pt·ru·vi·id: M PLUS Rounded 1c 800, zh: ZCOOL KuaiLe,
#   hi: Baloo 2 800, ar: Baloo Bhaijaan 2 800, th: Mitr 600)
import math, os, random, re, shutil, subprocess, sys, tempfile
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANG, FONT = sys.argv[1], sys.argv[2]
RTL = LANG == "ar"
AUDIO = os.path.join(ROOT, "docs/promo/promo.mp4")
OUT = os.path.join(ROOT, f"docs/promo/promo_{LANG}.mp4")
POSTER = os.path.join(ROOT, f"docs/promo/promo_{LANG}_poster.jpg")
SHOTS = os.path.join(ROOT, f"docs/store/phone_{LANG}")
ART = os.path.join(ROOT, "docs/art")
ICON = os.path.join(ROOT, "ios/Bubble/Assets.xcassets/AppIcon.appiconset/icon_1024.png")
EMOJI = "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf"

W, H, FPS, SCENE = 1080, 1920, 30, 3.0
N = int(FPS * SCENE)
VIOLET, PINK_DARK, TEXT = (124, 108, 242), (224, 81, 143), (74, 59, 92)
EMOJI_RE = re.compile("[\U0001F000-\U0001FFFF☀-➿]️?")

FRIEND_ART = [("skin_treasure_idle", True), ("skin_oracle_idle", True), ("skin_twin_idle", True), ("skin_knight_idle", False),
              ("skin_lucky_cat_idle", False), ("skin_dragon_idle", False), ("skin_unicorn_idle", False), ("skin_rabbit_idle", False),
              ("skin_octopus_idle", False)]

# 언어별 문구: title(큰 제목, 부제), story/vs/pop/win/ending(첫 줄, 둘째 줄), squad(작은 제목, 큰 제목, 아랫줄), end(제목, 부제),
# names(FRIEND_ART 순서의 짧은 이름)
T = {
    "ja": dict(title=("わりばし", "ネコvsハムスター 1対1バブル対戦"), story=("雲の上のネコ王国で", "ハムスターが独立宣言！"),
               vs=("世界中のプレイヤーと", "リアルタイム1対1対戦"), pop=("あの指遊び「わりばし」", "5になったら 💥 パン！"),
               win=("ハムスターごとにちがう", "🌈 勝利の演出"), ending=("スコアを集めて", "🚩 自分たちの土地を！"),
               squad=("かわいい", "ハムスターたち", "スコアがもらえる子も！"), end=("わりばし", "ネコvsハムスター 無料で今すぐ！"),
               names=["たから", "よげん", "ふたご", "きし", "まねき", "ほのお", "ユニコーン", "れんしょう", "みず"]),
    "zh": dict(title=("猫鼠泡泡大战", "猫咪 vs 仓鼠 1对1泡泡对战"), story=("云朵之上的猫咪王国", "仓鼠们宣布独立！"),
               vs=("和全世界玩家", "实时1对1对战"), pop=("童年的手指游戏", "加到5就 💥 砰！"),
               win=("每只仓鼠都有专属", "🌈 胜利表演"), ending=("攒够分数", "🚩 夺回我们的土地！"),
               squad=("来认识", "可爱的仓鼠们", "有的还能帮你赚分！"), end=("猫鼠泡泡大战", "猫咪 vs 仓鼠，免费开玩！"),
               names=["宝藏", "预言", "双胞胎", "骑士", "招财", "火焰", "独角兽", "连胜", "水"]),
    "hi": dict(title=("बबल बैटल", "बिल्ली बनाम हैम्स्टर 1:1 बबल मुकाबला"), story=("बादलों के ऊपर", "हैम्स्टरों की बग़ावत!"),
               vs=("दुनिया भर के खिलाड़ी", "रियल-टाइम 1:1 मुकाबले"), pop=("बचपन का उंगलियों वाला खेल", "5 होते ही 💥 पॉप!"),
               win=("हर हैम्स्टर का अपना", "🌈 जीत का जश्न"), ending=("अंक जमा करो और", "🚩 अपनी ज़मीन वापस लो!"),
               squad=("मिलो प्यारे", "हैम्स्टर दोस्तों से", "कुछ तो अंक भी दिलाते हैं!"), end=("बबल बैटल", "बिल्ली बनाम हैम्स्टर: अभी मुफ़्त खेलो!"),
               names=["खज़ाना", "भविष्य", "जुड़वाँ", "नाइट", "लकी", "आग", "यूनिकॉर्न", "जीत", "पानी"]),
    "es": dict(title=("Batalla de burbujas", "Gatos vs hámsteres, duelo 1 vs 1"), story=("Sobre las nubes,", "¡los hámsteres se rebelan!"),
               vs=("Jugadores de todo el mundo", "duelos 1 vs 1 en vivo"), pop=("El clásico juego de dedos", "¡Llega a 5 y 💥 POP!"),
               win=("Cada hámster tiene su", "🌈 show de victoria"), ending=("Junta puntos y", "🚩 ¡recupera nuestra tierra!"),
               squad=("Conoce a los", "hámsteres más tiernos", "¡Algunos hasta te dan puntos!"), end=("Batalla de burbujas", "Gatos vs hámsteres: ¡juega gratis!"),
               names=["Tesoro", "Oráculo", "Gemelos", "Caballero", "Suerte", "Fuego", "Unicornio", "Racha", "Agua"]),
    "fr": dict(title=("Bataille de bulles", "Chats contre hamsters, duel 1 contre 1"), story=("Au-dessus des nuages,", "les hamsters se révoltent !"),
               vs=("Des joueurs du monde entier", "duels 1 contre 1 en direct"), pop=("Le jeu de doigts d’enfance", "Atteins 5 et 💥 POP !"),
               win=("Chaque hamster a son", "🌈 show de victoire"), ending=("Gagne des points et", "🚩 reprends notre terre !"),
               squad=("Découvre les", "hamsters trop mignons", "Certains te font gagner des points !"), end=("Bataille de bulles", "Chats contre hamsters : joue gratuitement !"),
               names=["Trésor", "Oracle", "Jumeaux", "Chevalier", "Chance", "Feu", "Licorne", "Série", "Eau"]),
    "ar": dict(title=("معركة الفقاعات", "قطط ضد هامستر، مواجهة 1 ضد 1"), story=("فوق السحاب،", "الهامستر يعلن الثورة!"),
               vs=("لاعبون من كل العالم", "مباريات 1 ضد 1 مباشرة"), pop=("لعبة الأصابع الكلاسيكية", "اوصل إلى 5 و 💥 فرقعة!"),
               win=("لكل هامستر عرض خاص", "🌈 للفوز"), ending=("اجمع النقاط و", "🚩 استعد أرضنا!"),
               squad=("تعرّف على", "أصدقاء الهامستر اللطفاء", "بعضهم يمنحك نقاطًا أيضًا!"), end=("معركة الفقاعات", "قطط ضد هامستر: العب مجانًا الآن!"),
               names=["الكنز", "العرّاف", "التوأم", "الفارس", "الحظ", "النار", "يونيكورن", "الانتصارات", "الماء"]),
    "de": dict(title=("Blasen-Duell", "Katzen gegen Hamster, 1-gegen-1"), story=("Hoch über den Wolken", "rebellieren die Hamster!"),
               vs=("Spieler aus aller Welt", "1-gegen-1 in Echtzeit"), pop=("Das Fingerspiel von früher", "Bei 5 macht es 💥 PLOPP!"),
               win=("Jeder Hamster hat seine", "🌈 eigene Siegesshow"), ending=("Sammle Punkte und", "🚩 hol unser Land zurück!"),
               squad=("Triff die", "süße Hamster-Bande", "Manche bringen dir sogar Punkte!"), end=("Blasen-Duell", "Katzen gegen Hamster: jetzt gratis spielen!"),
               names=["Schatz", "Orakel", "Zwillinge", "Ritter", "Glück", "Feuer", "Einhorn", "Serie", "Wasser"]),
    "pt": dict(title=("Batalha de bolhas", "Gatos x hamsters, duelo 1 x 1"), story=("Acima das nuvens,", "os hamsters se rebelam!"),
               vs=("Jogadores do mundo todo", "duelos 1 x 1 ao vivo"), pop=("O jogo de dedos da infância", "Chegou a 5, 💥 POP!"),
               win=("Cada hamster tem seu", "🌈 show de vitória"), ending=("Junte pontos e", "🚩 recupere nossa terra!"),
               squad=("Conheça os", "hamsters mais fofos", "Alguns até dão pontos!"), end=("Batalha de bolhas", "Gatos x hamsters: jogue grátis agora!"),
               names=["Tesouro", "Oráculo", "Gêmeos", "Cavaleiro", "Sorte", "Fogo", "Unicórnio", "Sequência", "Água"]),
    "ru": dict(title=("Битва пузырей", "Кошки против хомяков, дуэль 1 на 1"), story=("Высоко над облаками", "хомяки поднимают бунт!"),
               vs=("Игроки со всего мира", "дуэли 1 на 1 онлайн"), pop=("Игра на пальцах из детства", "Набрал 5 — 💥 ПУФ!"),
               win=("У каждого хомяка своё", "🌈 шоу победы"), ending=("Копи очки и", "🚩 верни нашу землю!"),
               squad=("Знакомься:", "милые хомяки", "Некоторые даже приносят очки!"), end=("Битва пузырей", "Кошки против хомяков: играй бесплатно!"),
               names=["Клад", "Оракул", "Близнецы", "Рыцарь", "Удача", "Огонь", "Единорог", "Серия", "Вода"]),
    "th": dict(title=("ศึกฟองสบู่", "แมว ปะทะ แฮมสเตอร์ ดวล 1 ต่อ 1"), story=("เหนือก้อนเมฆ", "แฮมสเตอร์ลุกฮือ!"),
               vs=("ผู้เล่นทั่วโลก", "ดวล 1 ต่อ 1 แบบเรียลไทม์"), pop=("เกมนิ้วมือสมัยเด็ก", "ครบ 5 แล้ว 💥 ป๊อป!"),
               win=("แฮมสเตอร์แต่ละตัวมี", "🌈 โชว์ชัยชนะของตัวเอง"), ending=("สะสมแต้มแล้ว", "🚩 ทวงที่ดินของเราคืน!"),
               squad=("มารู้จัก", "แก๊งแฮมสเตอร์สุดน่ารัก", "บางตัวยังช่วยหาแต้มด้วย!"), end=("ศึกฟองสบู่", "แมว ปะทะ แฮมสเตอร์ เล่นฟรีเลย!"),
               names=["สมบัติ", "พยากรณ์", "แฝด", "อัศวิน", "นำโชค", "ไฟ", "ยูนิคอร์น", "ชนะรวด", "น้ำ"]),
    "vi": dict(title=("Đại chiến bong bóng", "Mèo đấu hamster, solo 1 vs 1"), story=("Trên những đám mây,", "hamster nổi dậy!"),
               vs=("Người chơi khắp thế giới", "đấu 1 vs 1 thời gian thực"), pop=("Trò chơi ngón tay tuổi thơ", "Chạm 5 là 💥 BỤP!"),
               win=("Mỗi chú hamster có riêng", "🌈 màn ăn mừng"), ending=("Tích điểm và", "🚩 giành lại đất của chúng ta!"),
               squad=("Làm quen với", "biệt đội hamster", "Có bé còn giúp bạn kiếm điểm!"), end=("Đại chiến bong bóng", "Mèo đấu hamster: chơi miễn phí ngay!"),
               names=["Kho báu", "Tiên tri", "Song sinh", "Hiệp sĩ", "May mắn", "Lửa", "Kỳ lân", "Chuỗi thắng", "Nước"]),
    "id": dict(title=("Perang Gelembung", "Kucing vs hamster, duel 1 lawan 1"), story=("Di atas awan,", "para hamster memberontak!"),
               vs=("Pemain dari seluruh dunia", "duel 1 lawan 1 real-time"), pop=("Permainan jari masa kecil", "Sampai 5, 💥 POP!"),
               win=("Setiap hamster punya", "🌈 pertunjukan kemenangan"), ending=("Kumpulkan poin dan", "🚩 rebut kembali tanah kita!"),
               squad=("Kenalan dengan", "geng hamster lucu", "Ada juga yang bikin kamu dapat poin!"), end=("Perang Gelembung", "Kucing vs hamster: main gratis sekarang!"),
               names=["Harta", "Peramal", "Kembar", "Ksatria", "Hoki", "Api", "Unicorn", "Beruntun", "Air"]),
}[LANG]

FRIENDS = [(img, name, new) for (img, new), name in zip(FRIEND_ART, T["names"])]

# 앱 화면 장면: (스크린샷, 첫 줄(보라), 둘째 줄(분홍))
PHONE_SCENES = {
    "story": ("6_story", *T["story"]),
    "vs": ("2_vs", *T["vs"]),
    "pop": ("1_game", *T["pop"]),
    "win": ("4_win_unicorn", *T["win"]),
    "ending": ("8_land_ending", *T["ending"]),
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
    if RTL:  # 아랍어: 덩어리 순서를 뒤집어 오른쪽부터
        parts = parts[::-1]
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
    t2 = text_layer(T["title"][0], 92, PINK_DARK)
    t3 = text_layer(T["title"][1], 52, VIOLET, shadow=False)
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
    size = 44
    f = font(size)
    while d.textlength(name, font=f) > cw - 24 and size > 20:
        size -= 2
        f = font(size)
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
    title.alpha_composite(text_layer(T["squad"][0], 62, VIOLET), (0, 10))
    title.alpha_composite(text_layer(T["squad"][1], 100, PINK_DARK), (0, 96))
    sub = text_layer(T["squad"][2], 52, VIOLET, shadow=False)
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
    title = text_layer(T["end"][0], 124, PINK_DARK)
    sub = text_layer(T["end"][1], 54, VIOLET, shadow=False)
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
