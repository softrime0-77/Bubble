#!/usr/bin/env python3
"""
👑 왕관 · 🌌 우주 · 🏴‍☠️ 해적 햄스터 문구 (15개 언어).
한 곳에 적어 두고 Android(PremiumText.kt)와 iOS(PremiumText.swift)를 같이 만듭니다.
  python3 tools/i18n/premium_chars.py
문구 안의 {이름}은 함수 인자로 바뀝니다.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from limited_chars import ROOT, LANGS, I, kt_str, sw_str  # noqa: E402

T = [
    ("crownDesc", [("first",) + I, ("more",) + I, ("mx",) + I, ("today",) + I], dict(
        ko="👑 왕의 하사금!\n· 랜덤 매칭·점수 걸린 친구 대전을 이기면 💰\n· 하루 첫 승리 +{first} · 그다음 승리마다 +{more}\n(하루 최대 {mx} · 오늘 {today}/{mx})\n· 대전 이름표에 👑 · 입장할 때 레드카펫 · 영구",
        en="👑 Royal reward!\n· Win a Random Match or a scored friend battle for 💰\n· First win of the day +{first} · every win after +{more}\n(max {mx} a day · today {today}/{mx})\n· 👑 on your battle name tag · red carpet entrance · permanent",
        zh="👑 国王的赏赐！\n· 赢得随机匹配或计分好友对战获得 💰\n· 每天首胜 +{first} · 之后每胜 +{more}\n（每天最多 {mx} · 今天 {today}/{mx}）\n· 对战名牌带 👑 · 入场铺红地毯 · 永久",
        hi="👑 शाही इनाम!\n· रैंडम मैच या अंकों वाला दोस्त मुकाबला जीतें तो 💰\n· दिन की पहली जीत +{first} · उसके बाद हर जीत +{more}\n(दिन में अधिकतम {mx} · आज {today}/{mx})\n· मुकाबले के नाम पर 👑 · रेड कार्पेट एंट्री · स्थायी",
        es="👑 ¡Recompensa real!\n· Gana una Partida aleatoria o un duelo con puntos para 💰\n· Primera victoria del día +{first} · cada victoria después +{more}\n(máx. {mx} al día · hoy {today}/{mx})e\n· 👑 en tu nombre de batalla · entrada con alfombra roja · permanente",
        fr="👑 Récompense royale !\n· Gagne un Match aléatoire ou un duel noté pour des 💰\n· 1re victoire du jour +{first} · chaque victoire ensuite +{more}\n(max {mx} par jour · aujourd’hui {today}/{mx})\n· 👑 sur ton nom en combat · entrée sur tapis rouge · permanent",
        ar="👑 مكافأة ملكية!\n· اربح مباراة عشوائية أو مباراة أصدقاء بنقاط لتحصل على 💰\n· أول فوز في اليوم +{first} · كل فوز بعده +{more}\n(الحد {mx} يوميًا · اليوم {today}/{mx})\n· 👑 على اسمك في المباراة · دخول على السجادة الحمراء · دائم",
        de="👑 Königliche Belohnung!\n· Gewinne ein Zufallsmatch oder gewertetes Freundesduell für 💰\n· Erster Sieg des Tages +{first} · danach jeder Sieg +{more}\n(max. {mx} pro Tag · heute {today}/{mx})\n· 👑 an deinem Namensschild · Auftritt mit rotem Teppich · dauerhaft",
        pt="👑 Recompensa real!\n· Vença uma Partida aleatória ou duelo valendo pontos para ganhar 💰\n· 1ª vitória do dia +{first} · cada vitória depois +{more}\n(máx. {mx} por dia · hoje {today}/{mx})e\n· 👑 no seu nome na batalha · entrada com tapete vermelho · permanente",
        ru="👑 Королевская награда!\n· Побеждайте в случайном матче или в бою с другом на очки — 💰\n· Первая победа за день +{first} · каждая следующая +{more}\n(макс. {mx} в день · сегодня {today}/{mx})\n· 👑 у имени в бою · выход по красной дорожке · навсегда",
        ja="👑 王さまのごほうび！\n· ランダムマッチ・点数付きの友だち対戦に勝つと💰\n· その日の初勝利 +{first} · そのあとは勝つたびに +{more}\n（1日最大 {mx} · 今日 {today}/{mx}）\n· 対戦の名札に👑 · 入場でレッドカーペット · 永久",
        th="👑 รางวัลจากพระราชา!\n· ชนะแมตช์สุ่มหรือแข่งเพื่อนแบบนับแต้มได้ 💰\n· ชนะครั้งแรกของวัน +{first} · หลังจากนั้นชนะครั้งละ +{more}\n(สูงสุด {mx} ต่อวัน · วันนี้ {today}/{mx})\n· 👑 บนป้ายชื่อตอนแข่ง · เดินพรมแดงตอนเข้า · ถาวร",
        vi="👑 Phần thưởng hoàng gia!\n· Thắng Trận ngẫu nhiên hoặc đấu bạn bè tính điểm để nhận 💰\n· Trận thắng đầu tiên trong ngày +{first} · mỗi trận thắng sau +{more}\n(tối đa {mx} mỗi ngày · hôm nay {today}/{mx})\n· 👑 trên bảng tên khi đấu · bước vào trên thảm đỏ · vĩnh viễn",
        id="👑 Hadiah kerajaan!\n· Menangkan Laga acak atau tanding teman berpoin untuk 💰\n· Menang pertama hari ini +{first} · tiap menang berikutnya +{more}\n(maks {mx} sehari · hari ini {today}/{mx})\n· 👑 di papan nama laga · masuk lewat karpet merah · permanen",
        tw="👑 國王的賞賜！\n· 贏得隨機配對或計分好友對戰獲得 💰\n· 每天首勝 +{first} · 之後每勝 +{more}\n（每天最多 {mx} · 今天 {today}/{mx}）\n· 對戰名牌帶 👑 · 入場鋪紅地毯 · 永久",
    )),
    ("spaceDesc", [("rnd",) + I, ("friend",) + I, ("per",) + I, ("mx",) + I, ("stars",) + I, ("today",) + I], dict(
        ko="🌌 별 조각 모으기!\n· 이기면 ⭐ 별 조각 (랜덤 매칭 {rnd}개 · 점수 걸린 친구 대전 {friend}개)\n· ⭐ {per}개가 모이면 💖 부활물약 1개 (하루 최대 {mx}개 · 오늘 {today}/{mx})\n· 지금 ⭐ {stars}/{per} · 영구",
        en="🌌 Collect star pieces!\n· Win for ⭐ star pieces (Random Match {rnd} · scored friend battle {friend})\n· Every {per} ⭐ become 💖 1 revive potion (max {mx} a day · today {today}/{mx})\n· Now ⭐ {stars}/{per} · permanent",
        zh="🌌 收集星星碎片！\n· 获胜得到 ⭐ 星星碎片（随机匹配 {rnd} 个 · 计分好友对战 {friend} 个）\n· 集满 {per} 个 ⭐ 换 💖 复活药水 1 瓶（每天最多 {mx} 瓶 · 今天 {today}/{mx}）\n· 现在 ⭐ {stars}/{per} · 永久",
        hi="🌌 तारे के टुकड़े जमा करें!\n· जीतने पर ⭐ टुकड़े (रैंडम मैच {rnd} · अंकों वाला दोस्त मुकाबला {friend})\n· हर {per} ⭐ = 💖 1 रिवाइव पोशन (दिन में अधिकतम {mx} · आज {today}/{mx})\n· अभी ⭐ {stars}/{per} · स्थायी",
        es="🌌 ¡Junta trozos de estrella!\n· Gana para conseguir ⭐ (Partida aleatoria {rnd} · duelo con puntos {friend})\n· Cada {per} ⭐ se vuelven 💖 1 poción de revivir (máx. {mx} al día · hoy {today}/{mx})\n· Ahora ⭐ {stars}/{per} · permanente",
        fr="🌌 Collectionne des éclats d’étoile !\n· Gagne pour des ⭐ (Match aléatoire {rnd} · duel noté {friend})\n· {per} ⭐ deviennent 💖 1 potion de résurrection (max {mx} par jour · aujourd’hui {today}/{mx})\n· Maintenant ⭐ {stars}/{per} · permanent",
        ar="🌌 اجمع قطع النجوم!\n· اربح لتحصل على ⭐ (مباراة عشوائية {rnd} · مباراة أصدقاء بنقاط {friend})\n· كل {per} ⭐ تصبح 💖 جرعة إحياء واحدة (الحد {mx} يوميًا · اليوم {today}/{mx})\n· الآن ⭐ {stars}/{per} · دائم",
        de="🌌 Sammle Sternensplitter!\n· Siege bringen ⭐ (Zufallsmatch {rnd} · gewertetes Freundesduell {friend})\n· {per} ⭐ werden zu 💖 1 Wiederbelebungstrank (max. {mx} pro Tag · heute {today}/{mx})\n· Jetzt ⭐ {stars}/{per} · dauerhaft",
        pt="🌌 Junte pedaços de estrela!\n· Vença para ganhar ⭐ (Partida aleatória {rnd} · duelo valendo pontos {friend})\n· Cada {per} ⭐ viram 💖 1 poção de reviver (máx. {mx} por dia · hoje {today}/{mx})\n· Agora ⭐ {stars}/{per} · permanente",
        ru="🌌 Собирайте осколки звёзд!\n· За победу ⭐ (случайный матч {rnd} · бой с другом на очки {friend})\n· {per} ⭐ превращаются в 💖 1 зелье оживления (макс. {mx} в день · сегодня {today}/{mx})\n· Сейчас ⭐ {stars}/{per} · навсегда",
        ja="🌌 星のかけらを集めよう！\n· 勝つと ⭐ 星のかけら（ランダムマッチ {rnd}個 · 点数付きの友だち対戦 {friend}個）\n· ⭐ {per}個で 💖 復活薬1個（1日最大 {mx}個 · 今日 {today}/{mx}）\n· いま ⭐ {stars}/{per} · 永久",
        th="🌌 สะสมเศษดาว!\n· ชนะได้ ⭐ เศษดาว (แมตช์สุ่ม {rnd} · แข่งเพื่อนแบบนับแต้ม {friend})\n· ครบ {per} ⭐ แลก 💖 ยาชุบชีวิต 1 ขวด (สูงสุด {mx} ต่อวัน · วันนี้ {today}/{mx})\n· ตอนนี้ ⭐ {stars}/{per} · ถาวร",
        vi="🌌 Thu thập mảnh sao!\n· Thắng để nhận ⭐ (Trận ngẫu nhiên {rnd} · đấu bạn bè tính điểm {friend})\n· Mỗi {per} ⭐ thành 💖 1 thuốc hồi sinh (tối đa {mx} mỗi ngày · hôm nay {today}/{mx})\n· Hiện có ⭐ {stars}/{per} · vĩnh viễn",
        id="🌌 Kumpulkan pecahan bintang!\n· Menang dapat ⭐ (Laga acak {rnd} · tanding teman berpoin {friend})\n· Tiap {per} ⭐ jadi 💖 1 ramuan hidup (maks {mx} sehari · hari ini {today}/{mx})\n· Sekarang ⭐ {stars}/{per} · permanen",
        tw="🌌 收集星星碎片！\n· 獲勝得到 ⭐ 星星碎片（隨機配對 {rnd} 個 · 計分好友對戰 {friend} 個）\n· 集滿 {per} 個 ⭐ 換 💖 復活藥水 1 瓶（每天最多 {mx} 瓶 · 今天 {today}/{mx}）\n· 現在 ⭐ {stars}/{per} · 永久",
    )),
    ("pirateDesc", [("win",) + I, ("big",) + I, ("mx",) + I, ("today",) + I, ("every",) + I, ("map",) + I, ("maps",) + I, ("streak",) + I], dict(
        ko="🏴‍☠️ 약탈!\n· 랜덤 매칭을 이기면 💰 +{win}\n· 상대가 👑 왕관 햄스터면 대어! 💰 +{big}\n(하루 최대 {mx} · 오늘 {today}/{mx} · 상대 💰는 안 줄어요)\n· 🗺️ {every}연승마다 보물지도 💰 +{map} (하루 {maps}번) · 지금 {streak}연승 · 영구",
        en="🏴‍☠️ Plunder!\n· Win a Random Match for 💰 +{win}\n· Beat a 👑 Crown Hamster for a big catch! 💰 +{big}\n(max {mx} a day · today {today}/{mx} · the rival loses no 💰)\n· 🗺️ Treasure map every {every} wins in a row 💰 +{map} ({maps}× a day) · streak {streak} · permanent",
        zh="🏴‍☠️ 掠夺！\n· 赢得随机匹配 💰 +{win}\n· 对手是 👑 王冠仓鼠就是大鱼！💰 +{big}\n（每天最多 {mx} · 今天 {today}/{mx} · 对手的 💰 不会减少）\n· 🗺️ 每 {every} 连胜得藏宝图 💰 +{map}（每天 {maps} 次）· 现在 {streak} 连胜 · 永久",
        hi="🏴‍☠️ लूट!\n· रैंडम मैच जीतें तो 💰 +{win}\n· सामने 👑 क्राउन हैम्स्टर हो तो बड़ी मछली! 💰 +{big}\n(दिन में अधिकतम {mx} · आज {today}/{mx} · विरोधी के 💰 कम नहीं होते)\n· 🗺️ हर {every} लगातार जीत पर खज़ाने का नक्शा 💰 +{map} (दिन में {maps} बार) · अभी {streak} जीत · स्थायी",
        es="🏴‍☠️ ¡Botín!\n· Gana una Partida aleatoria: 💰 +{win}\n· ¡Si el rival es un hámster 👑 Corona, gran presa! 💰 +{big}\n(máx. {mx} al día · hoy {today}/{mx} · el rival no pierde 💰)\n· 🗺️ Mapa del tesoro cada {every} victorias seguidas 💰 +{map} ({maps} al día) · racha {streak} · permanente",
        fr="🏴‍☠️ Pillage !\n· Gagne un Match aléatoire : 💰 +{win}\n· Contre un hamster 👑 couronne, gros butin ! 💰 +{big}\n(max {mx} par jour · aujourd’hui {today}/{mx} · le rival ne perd pas de 💰)\n· 🗺️ Carte au trésor toutes les {every} victoires d’affilée 💰 +{map} ({maps}×/jour) · série {streak} · permanent",
        ar="🏴‍☠️ غنيمة!\n· اربح مباراة عشوائية: 💰 +{win}\n· إذا كان الخصم 👑 هامستر التاج فهي صيدة كبيرة! 💰 +{big}\n(الحد {mx} يوميًا · اليوم {today}/{mx} · لا يخسر الخصم 💰)\n· 🗺️ خريطة كنز كل {every} انتصارات متتالية 💰 +{map} ({maps} مرات يوميًا) · السلسلة {streak} · دائم",
        de="🏴‍☠️ Beute!\n· Gewinne ein Zufallsmatch: 💰 +{win}\n· Gegen einen 👑 Kronenhamster ein dicker Fang! 💰 +{big}\n(max. {mx} pro Tag · heute {today}/{mx} · der Gegner verliert keine 💰)\n· 🗺️ Schatzkarte alle {every} Siege in Folge 💰 +{map} ({maps}× am Tag) · Serie {streak} · dauerhaft",
        pt="🏴‍☠️ Saque!\n· Vença uma Partida aleatória: 💰 +{win}\n· Contra um hamster 👑 coroa, peixe grande! 💰 +{big}\n(máx. {mx} por dia · hoje {today}/{mx} · o rival não perde 💰)\n· 🗺️ Mapa do tesouro a cada {every} vitórias seguidas 💰 +{map} ({maps}× por dia) · sequência {streak} · permanente",
        ru="🏴‍☠️ Добыча!\n· Победа в случайном матче: 💰 +{win}\n· Против 👑 хомяка в короне — крупный улов! 💰 +{big}\n(макс. {mx} в день · сегодня {today}/{mx} · соперник 💰 не теряет)\n· 🗺️ Карта сокровищ за каждые {every} победы подряд 💰 +{map} ({maps} р. в день) · серия {streak} · навсегда",
        ja="🏴‍☠️ おたから強奪！\n· ランダムマッチに勝つと 💰 +{win}\n· 相手が 👑 おうかんハムスターなら大物！💰 +{big}\n（1日最大 {mx} · 今日 {today}/{mx} · 相手の💰は減らないよ）\n· 🗺️ {every}連勝ごとに宝の地図 💰 +{map}（1日{maps}回）· いま {streak}連勝 · 永久",
        th="🏴‍☠️ ปล้นสมบัติ!\n· ชนะแมตช์สุ่ม 💰 +{win}\n· ถ้าคู่แข่งเป็น 👑 แฮมสเตอร์มงกุฎ ได้ปลาใหญ่! 💰 +{big}\n(สูงสุด {mx} ต่อวัน · วันนี้ {today}/{mx} · 💰 ของคู่แข่งไม่ลด)\n· 🗺️ ชนะติดกันทุก {every} ครั้งได้แผนที่สมบัติ 💰 +{map} (วันละ {maps} ครั้ง) · ตอนนี้ชนะติด {streak} · ถาวร",
        vi="🏴‍☠️ Cướp kho báu!\n· Thắng Trận ngẫu nhiên: 💰 +{win}\n· Gặp 👑 Hamster vương miện là cá lớn! 💰 +{big}\n(tối đa {mx} mỗi ngày · hôm nay {today}/{mx} · đối thủ không mất 💰)\n· 🗺️ Mỗi {every} trận thắng liên tiếp được bản đồ kho báu 💰 +{map} ({maps} lần/ngày) · chuỗi {streak} · vĩnh viễn",
        id="🏴‍☠️ Jarahan!\n· Menang Laga acak: 💰 +{win}\n· Lawan 👑 Hamster mahkota itu tangkapan besar! 💰 +{big}\n(maks {mx} sehari · hari ini {today}/{mx} · 💰 lawan tidak berkurang)\n· 🗺️ Peta harta tiap {every} kemenangan beruntun 💰 +{map} ({maps}× sehari) · beruntun {streak} · permanen",
        tw="🏴‍☠️ 掠奪！\n· 贏得隨機配對 💰 +{win}\n· 對手是 👑 王冠倉鼠就是大魚！💰 +{big}\n（每天最多 {mx} · 今天 {today}/{mx} · 對手的 💰 不會減少）\n· 🗺️ 每 {every} 連勝得藏寶圖 💰 +{map}（每天 {maps} 次）· 現在 {streak} 連勝 · 永久",
    )),
    ("markCrown", [], dict(
        ko="👑 공격하면 맞은 방울이 금빛으로 반짝 (모습만)", en="👑 Hit bubbles shine royal gold (look only)", zh="👑 被攻击的泡泡闪耀王室金光（仅外观）",
        hi="👑 मारे गए बुलबुले शाही सुनहरे चमकते हैं (सिर्फ़ रूप)", es="👑 Las burbujas golpeadas brillan en oro real (solo aspecto)",
        fr="👑 Les bulles touchées brillent d’or royal (apparence)", ar="👑 تلمع الفقاعات المصابة بذهب ملكي (مظهر فقط)",
        de="👑 Getroffene Blasen glänzen königlich golden (nur Optik)", pt="👑 Bolhas atingidas brilham em ouro real (só visual)",
        ru="👑 Задетые пузыри сияют королевским золотом (только вид)", ja="👑 攻撃した泡が王さまの金色にキラリ（見た目だけ）",
        th="👑 ฟองที่โดนโจมตีเปล่งแสงทองแบบราชา (แค่หน้าตา)", vi="👑 Bong bóng bị đánh sáng vàng hoàng gia (chỉ ngoại hình)",
        id="👑 Gelembung yang kena berkilau emas kerajaan (hanya tampilan)", tw="👑 被攻擊的泡泡閃耀王室金光（僅外觀）",
    )),
    ("markSpace", [], dict(
        ko="🌌 공격하면 맞은 방울에 별가루가 반짝반짝 (모습만)", en="🌌 Hit bubbles sparkle with stardust (look only)", zh="🌌 被攻击的泡泡洒满星尘（仅外观）",
        hi="🌌 मारे गए बुलबुलों पर तारों की धूल चमकती है (सिर्फ़ रूप)", es="🌌 Las burbujas golpeadas brillan con polvo de estrellas (solo aspecto)",
        fr="🌌 Les bulles touchées scintillent de poussière d’étoiles (apparence)", ar="🌌 تتلألأ الفقاعات المصابة بغبار النجوم (مظهر فقط)",
        de="🌌 Getroffene Blasen funkeln vor Sternenstaub (nur Optik)", pt="🌌 Bolhas atingidas brilham com poeira estelar (só visual)",
        ru="🌌 Задетые пузыри мерцают звёздной пылью (только вид)", ja="🌌 攻撃した泡に星くずがキラキラ（見た目だけ）",
        th="🌌 ฟองที่โดนโจมตีระยิบระยับด้วยละอองดาว (แค่หน้าตา)", vi="🌌 Bong bóng bị đánh lấp lánh bụi sao (chỉ ngoại hình)",
        id="🌌 Gelembung yang kena berkilau debu bintang (hanya tampilan)", tw="🌌 被攻擊的泡泡灑滿星塵（僅外觀）",
    )),
    ("markPirate", [], dict(
        ko="🌊 공격하면 맞은 방울에 파도가 촤악 (모습만)", en="🌊 Hit bubbles get splashed by a wave (look only)", zh="🌊 被攻击的泡泡被海浪拍打（仅外观）",
        hi="🌊 मारे गए बुलबुलों पर लहर की छपाक (सिर्फ़ रूप)", es="🌊 Una ola salpica las burbujas golpeadas (solo aspecto)",
        fr="🌊 Une vague éclabousse les bulles touchées (apparence)", ar="🌊 موجة ترشّ الفقاعات المصابة (مظهر فقط)",
        de="🌊 Eine Welle spritzt über getroffene Blasen (nur Optik)", pt="🌊 Uma onda respinga nas bolhas atingidas (só visual)",
        ru="🌊 Волна окатывает задетые пузыри (только вид)", ja="🌊 攻撃した泡に波がザバーン（見た目だけ）",
        th="🌊 คลื่นสาดใส่ฟองที่โดนโจมตี (แค่หน้าตา)", vi="🌊 Sóng biển tạt vào bong bóng bị đánh (chỉ ngoại hình)",
        id="🌊 Ombak memercik gelembung yang kena (hanya tampilan)", tw="🌊 被攻擊的泡泡被海浪拍打（僅外觀）",
    )),
    ("crownGift", [("n",) + I], dict(
        ko="👑 왕의 하사금! 💰 +{n}", en="👑 Royal reward! 💰 +{n}", zh="👑 国王的赏赐！💰 +{n}", hi="👑 शाही इनाम! 💰 +{n}",
        es="👑 ¡Recompensa real! 💰 +{n}", fr="👑 Récompense royale ! 💰 +{n}", ar="👑 مكافأة ملكية! 💰 +{n}", de="👑 Königliche Belohnung! 💰 +{n}",
        pt="👑 Recompensa real! 💰 +{n}", ru="👑 Королевская награда! 💰 +{n}", ja="👑 王さまのごほうび！💰 +{n}", th="👑 รางวัลจากพระราชา! 💰 +{n}",
        vi="👑 Phần thưởng hoàng gia! 💰 +{n}", id="👑 Hadiah kerajaan! 💰 +{n}", tw="👑 國王的賞賜！💰 +{n}",
    )),
    ("spaceStarsGot", [("n",) + I], dict(
        ko="🌌 별 조각 ⭐ +{n}", en="🌌 Star pieces ⭐ +{n}", zh="🌌 星星碎片 ⭐ +{n}", hi="🌌 तारे के टुकड़े ⭐ +{n}",
        es="🌌 Trozos de estrella ⭐ +{n}", fr="🌌 Éclats d’étoile ⭐ +{n}", ar="🌌 قطع النجوم ⭐ +{n}", de="🌌 Sternensplitter ⭐ +{n}",
        pt="🌌 Pedaços de estrela ⭐ +{n}", ru="🌌 Осколки звёзд ⭐ +{n}", ja="🌌 星のかけら ⭐ +{n}", th="🌌 เศษดาว ⭐ +{n}",
        vi="🌌 Mảnh sao ⭐ +{n}", id="🌌 Pecahan bintang ⭐ +{n}", tw="🌌 星星碎片 ⭐ +{n}",
    )),
    ("spacePotion", [("n",) + I], dict(
        ko="🌌 별 조각이 모였어요! 💖 부활물약 +{n}", en="🌌 Star pieces complete! 💖 +{n} revive potion", zh="🌌 星星碎片集满了！💖 复活药水 +{n}",
        hi="🌌 तारे के टुकड़े पूरे! 💖 रिवाइव पोशन +{n}", es="🌌 ¡Estrella completa! 💖 +{n} poción de revivir", fr="🌌 Étoile complète ! 💖 +{n} potion de résurrection",
        ar="🌌 اكتملت قطع النجوم! 💖 +{n} جرعة إحياء", de="🌌 Stern komplett! 💖 +{n} Wiederbelebungstrank", pt="🌌 Estrela completa! 💖 +{n} poção de reviver",
        ru="🌌 Звезда собрана! 💖 +{n} зелье оживления", ja="🌌 星のかけらがそろった！💖 復活薬 +{n}", th="🌌 เศษดาวครบแล้ว! 💖 ยาชุบชีวิต +{n}",
        vi="🌌 Đã đủ mảnh sao! 💖 +{n} thuốc hồi sinh", id="🌌 Pecahan bintang lengkap! 💖 +{n} ramuan hidup", tw="🌌 星星碎片集滿了！💖 復活藥水 +{n}",
    )),
    ("pirateMap", [("n",) + I], dict(
        ko="🗺️ 보물지도 발견! 💰 +{n}", en="🗺️ Treasure map found! 💰 +{n}", zh="🗺️ 发现藏宝图！💰 +{n}", hi="🗺️ खज़ाने का नक्शा मिला! 💰 +{n}",
        es="🗺️ ¡Mapa del tesoro! 💰 +{n}", fr="🗺️ Carte au trésor trouvée ! 💰 +{n}", ar="🗺️ وجدت خريطة كنز! 💰 +{n}", de="🗺️ Schatzkarte gefunden! 💰 +{n}",
        pt="🗺️ Mapa do tesouro! 💰 +{n}", ru="🗺️ Найдена карта сокровищ! 💰 +{n}", ja="🗺️ 宝の地図を見つけた！💰 +{n}", th="🗺️ เจอแผนที่สมบัติ! 💰 +{n}",
        vi="🗺️ Tìm thấy bản đồ kho báu! 💰 +{n}", id="🗺️ Peta harta ditemukan! 💰 +{n}", tw="🗺️ 發現藏寶圖！💰 +{n}",
    )),
    ("crownEnterMine", [], dict(
        ko="👑 왕관 햄스터 입장! 레드카펫을 깔아라~", en="👑 The Crown Hamster enters! Roll out the red carpet~", zh="👑 王冠仓鼠入场！铺上红地毯~",
        hi="👑 क्राउन हैम्स्टर आ गया! रेड कार्पेट बिछाओ~", es="👑 ¡Entra el hámster corona! Extiendan la alfombra roja~", fr="👑 Le hamster couronne entre ! Déroulez le tapis rouge~",
        ar="👑 دخل هامستر التاج! افرشوا السجادة الحمراء~", de="👑 Der Kronenhamster kommt! Roten Teppich ausrollen~", pt="👑 O hamster coroa chegou! Estendam o tapete vermelho~",
        ru="👑 Входит хомяк в короне! Расстелите красную дорожку~", ja="👑 おうかんハムスター入場！レッドカーペットを敷け〜", th="👑 แฮมสเตอร์มงกุฎมาแล้ว! ปูพรมแดงเลย~",
        vi="👑 Hamster vương miện xuất hiện! Trải thảm đỏ nào~", id="👑 Hamster mahkota masuk! Gelar karpet merah~", tw="👑 王冠倉鼠入場！鋪上紅地毯~",
    )),
    ("crownEnterRival", [], dict(
        ko="👑 상대는 왕관 햄스터! 왕을 이겨 보세요", en="👑 Your rival is a Crown Hamster! Dethrone the king", zh="👑 对手是王冠仓鼠！打败国王吧",
        hi="👑 सामने क्राउन हैम्स्टर है! राजा को हराओ", es="👑 ¡Tu rival es un hámster corona! Destrona al rey", fr="👑 L’adversaire est un hamster couronne ! Détrône le roi",
        ar="👑 خصمك هامستر التاج! أطِح بالملك", de="👑 Dein Gegner ist ein Kronenhamster! Stürze den König", pt="👑 O rival é um hamster coroa! Derrube o rei",
        ru="👑 Соперник — хомяк в короне! Свергните короля", ja="👑 相手はおうかんハムスター！王さまを倒そう", th="👑 คู่แข่งคือแฮมสเตอร์มงกุฎ! โค่นพระราชาเลย",
        vi="👑 Đối thủ là Hamster vương miện! Hạ bệ nhà vua nào", id="👑 Lawanmu Hamster mahkota! Jatuhkan sang raja", tw="👑 對手是王冠倉鼠！打敗國王吧",
    )),
    ("pirateLoot", [("n",) + I], dict(
        ko="🏴‍☠️ 약탈 성공! 💰 +{n}", en="🏴‍☠️ Plunder! 💰 +{n}", zh="🏴‍☠️ 掠夺成功！💰 +{n}", hi="🏴‍☠️ लूट कामयाब! 💰 +{n}",
        es="🏴‍☠️ ¡Botín! 💰 +{n}", fr="🏴‍☠️ Pillage réussi ! 💰 +{n}", ar="🏴‍☠️ غنيمة! 💰 +{n}", de="🏴‍☠️ Beute gemacht! 💰 +{n}",
        pt="🏴‍☠️ Saque feito! 💰 +{n}", ru="🏴‍☠️ Добыча! 💰 +{n}", ja="🏴‍☠️ おたから強奪！💰 +{n}", th="🏴‍☠️ ปล้นสำเร็จ! 💰 +{n}",
        vi="🏴‍☠️ Cướp thành công! 💰 +{n}", id="🏴‍☠️ Jarahan berhasil! 💰 +{n}", tw="🏴‍☠️ 掠奪成功！💰 +{n}",
    )),
]


def main():
    for name, args, d in T:
        assert set(d) == set(LANGS), (name, set(LANGS) ^ set(d))
        for l in LANGS:
            for a, _, _ in args:
                assert "{" + a + "}" in d[l], (name, l, a)
    head = "// 자동 생성: tools/i18n/premium_chars.py (직접 고치지 말고 거기서 고친 뒤 다시 만드세요)"
    kt = [head, "package com.bubble.game.ui", "", "import com.bubble.game.i18n.tr", "",
          "/** 👑 왕관 · 🌌 우주 · 🏴‍☠️ 해적 햄스터 문구 */", "object PremiumText {"]
    sw = [head, "", "/// 👑 왕관 · 🌌 우주 · 🏴‍☠️ 해적 햄스터 문구", "enum PremiumText {"]
    for name, args, d in T:
        kparams = ", ".join(f"{a}: {k}" for a, k, _ in args)
        sparams = ", ".join(f"_ {a}: {s}" for a, _, s in args)
        rest_k = ", ".join(f"{l} = {kt_str(d[l], args)}" for l in LANGS[2:])
        rest_s = ", ".join(f"{l}: {sw_str(d[l], args)}" for l in LANGS[2:])
        head_k = f"    fun {name}({kparams}): String = " if args else f"    val {name}: String get() = "
        kt.append(head_k + f"tr({kt_str(d['ko'], args)}, {kt_str(d['en'], args)}, {rest_k})")
        if args:
            sw.append(f"    static func {name}({sparams}) -> String {{ tr({sw_str(d['ko'], args)}, {sw_str(d['en'], args)}, {rest_s}) }}")
        else:
            sw.append(f"    static var {name}: String {{ tr({sw_str(d['ko'], args)}, {sw_str(d['en'], args)}, {rest_s}) }}")
    kt.append("}")
    sw.append("}")
    open(os.path.join(ROOT, "app/src/main/java/com/bubble/game/ui/PremiumText.kt"), "w").write("\n".join(kt) + "\n")
    open(os.path.join(ROOT, "ios/Bubble/PremiumText.swift"), "w").write("\n".join(sw) + "\n")
    print("ok", len(T))


if __name__ == "__main__":
    main()
