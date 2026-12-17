"""🧶 털실냥 · 📦 상자냥 · 🌙 밤냥이 · 🐈‍⬛ 아홉목숨냥 문구 (15개 언어)를 안드로이드·iOS 파일로.

    python3 tools/text/new_cats_text.py
→ app/src/main/java/com/bubble/game/ui/NewCatText.kt · ios/Bubble/NewCatText.swift
문구 안의 {이름}은 함수 인자로 바뀜
"""
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANGS = ["ko", "en", "zh", "hi", "es", "fr", "ar", "de", "pt", "ru", "ja", "th", "vi", "id", "tw"]

# (이름, 인자, {언어: 문구})  인자가 없으면 속성(val / static var)
TEXTS = [
    ("yarnDesc", ["coins", "mx", "today"], {
        "ko": "🧶 털실 굴리기!\n· ✂️ 분할할 때마다 💰 +{coins}\n(하루 최대 {mx} · 오늘 {today}/{mx})\n· 털실 공을 굴리며 방울을 반으로 나누는 고양이 · 영구",
        "en": "🧶 Yarn roll!\n· Every ✂️ split: 💰 +{coins}\n(max {mx} a day · today {today}/{mx})\n· A cat who splits bubbles in half by rolling a ball of yarn · permanent",
        "zh": "🧶 滚毛线！\n· 每次 ✂️ 分裂 💰 +{coins}\n（每天最多 {mx} · 今天 {today}/{mx}）\n· 滚着毛线球把泡泡一分为二的猫咪 · 永久",
        "hi": "🧶 ऊन का गोला!\n· हर ✂️ बाँटने पर 💰 +{coins}\n(दिन में अधिकतम {mx} · आज {today}/{mx})\n· ऊन का गोला लुढ़काकर बबल को आधा बाँटने वाली बिल्ली · स्थायी",
        "es": "🧶 ¡Ovillo rodante!\n· Cada ✂️ división: 💰 +{coins}\n(máx. {mx} al día · hoy {today}/{mx})\n· Una gata que parte burbujas por la mitad rodando un ovillo · permanente",
        "fr": "🧶 Pelote roulante !\n· Chaque ✂️ division : 💰 +{coins}\n(max {mx} par jour · aujourd’hui {today}/{mx})\n· Un chat qui coupe les bulles en deux en roulant une pelote · permanent",
        "ar": "🧶 كرة الصوف!\n· كل ✂️ تقسيم: 💰 +{coins}\n(الحد {mx} يوميًا · اليوم {today}/{mx})\n· قطة تقسم الفقاعات نصفين بدحرجة كرة صوف · دائم",
        "de": "🧶 Wollknäuel!\n· Bei jedem ✂️ Teilen: 💰 +{coins}\n(max. {mx} pro Tag · heute {today}/{mx})\n· Eine Katze, die Blasen mit einem Wollknäuel halbiert · dauerhaft",
        "pt": "🧶 Novelo rolando!\n· A cada ✂️ divisão: 💰 +{coins}\n(máx. {mx} por dia · hoje {today}/{mx})\n· Um gato que divide bolhas ao meio rolando um novelo · permanente",
        "ru": "🧶 Клубок!\n· За каждое ✂️ деление 💰 +{coins}\n(макс. {mx} в день · сегодня {today}/{mx})\n· Кошка, что делит пузыри пополам, катая клубок · навсегда",
        "ja": "🧶 毛糸ころころ！\n· ✂️ 分けるたびに 💰 +{coins}\n（1日最大 {mx} · 今日 {today}/{mx}）\n· 毛糸玉をころがして泡をはんぶんこするネコ · 永久",
        "th": "🧶 กลิ้งไหมพรม!\n· ทุกครั้งที่ ✂️ แบ่ง 💰 +{coins}\n(สูงสุด {mx} ต่อวัน · วันนี้ {today}/{mx})\n· แมวที่กลิ้งลูกไหมพรมแบ่งฟองเป็นสองส่วน · ถาวร",
        "vi": "🧶 Lăn cuộn len!\n· Mỗi lần ✂️ chia: 💰 +{coins}\n(tối đa {mx} mỗi ngày · hôm nay {today}/{mx})\n· Chú mèo lăn cuộn len chia đôi bong bóng · vĩnh viễn",
        "id": "🧶 Gulungan benang!\n· Setiap ✂️ membagi: 💰 +{coins}\n(maks {mx} sehari · hari ini {today}/{mx})\n· Kucing yang membagi gelembung jadi dua sambil menggulung benang · permanen",
        "tw": "🧶 滾毛線！\n· 每次 ✂️ 分裂 💰 +{coins}\n（每天最多 {mx} · 今天 {today}/{mx}）\n· 滾著毛線球把泡泡一分為二的貓咪 · 永久",
    }),
    ("boxDesc", ["pct", "mx", "today"], {
        "ko": "📦 상자 속 비상금!\n· 내 🫧 뽁뽁이가 공격을 막으면 {pct}% 확률로 뽁뽁이를 상자에 다시 챙겨요 (줄지 않음)\n(하루 최대 {mx}번 · 오늘 {today}/{mx})\n· 상자만 보면 쏙 들어가는 고양이 · 영구",
        "en": "📦 Box stash!\n· When your 🫧 Bubble Wrap blocks a hit, {pct}% chance to tuck it back in the box (not used up)\n(max {mx} times a day · today {today}/{mx})\n· A cat who hops into every box it sees · permanent",
        "zh": "📦 箱子里的私房钱！\n· 我的 🫧 泡泡纸挡住攻击时，{pct}% 几率把泡泡纸收回箱子（不消耗）\n（每天最多 {mx} 次 · 今天 {today}/{mx}）\n· 一看到箱子就钻进去的猫咪 · 永久",
        "hi": "📦 डिब्बे का ख़ज़ाना!\n· जब आपका 🫧 बबल रैप हमला रोके, {pct}% संभावना कि वह वापस डिब्बे में (ख़र्च नहीं)\n(दिन में अधिकतम {mx} बार · आज {today}/{mx})\n· हर डिब्बे में घुस जाने वाली बिल्ली · स्थायी",
        "es": "📦 ¡Alijo en la caja!\n· Cuando tu 🫧 Plástico de burbujas bloquea un golpe, {pct}% de probabilidad de guardarlo otra vez en la caja (no se gasta)\n(máx. {mx} veces al día · hoy {today}/{mx})\n· Una gata que se mete en cada caja que ve · permanente",
        "fr": "📦 Planque dans la boîte !\n· Quand ton 🫧 Papier bulle bloque un coup, {pct}% de chances de le ranger dans la boîte (pas consommé)\n(max {mx} fois par jour · aujourd’hui {today}/{mx})\n· Un chat qui saute dans chaque boîte · permanent",
        "ar": "📦 مخبأ الصندوق!\n· عندما يصدّ 🫧 غلاف الفقاعات ضربة، فرصة {pct}% لإعادته إلى الصندوق (لا يُستهلك)\n(الحد {mx} مرات يوميًا · اليوم {today}/{mx})\n· قطة تقفز في كل صندوق تراه · دائم",
        "de": "📦 Kisten-Versteck!\n· Blockt deine 🫧 Luftpolsterfolie einen Treffer, kommt sie mit {pct}% Chance zurück in die Kiste (nicht verbraucht)\n(max. {mx}-mal pro Tag · heute {today}/{mx})\n· Eine Katze, die in jede Kiste springt · dauerhaft",
        "pt": "📦 Esconderijo na caixa!\n· Quando seu 🫧 Plástico bolha bloqueia um golpe, {pct}% de chance de guardá-lo de volta na caixa (não gasta)\n(máx. {mx} vezes por dia · hoje {today}/{mx})\n· Um gato que pula em toda caixa que vê · permanente",
        "ru": "📦 Заначка в коробке!\n· Когда твоя 🫧 Пупырка блокирует удар, с шансом {pct}% она возвращается в коробку (не тратится)\n(макс. {mx} раза в день · сегодня {today}/{mx})\n· Кошка, что залезает в каждую коробку · навсегда",
        "ja": "📦 はこの中のへそくり！\n· 自分の 🫧 プチプチが攻撃を防ぐと、{pct}% の確率でプチプチをはこにしまい直すよ（へらない）\n（1日最大 {mx} 回 · 今日 {today}/{mx}）\n· はこを見るとすぐ入っちゃうネコ · 永久",
        "th": "📦 ของสำรองในกล่อง!\n· เมื่อ 🫧 บับเบิ้ลแรปของคุณกันการโจมตีได้ มีโอกาส {pct}% เก็บกลับเข้ากล่อง (ไม่หมด)\n(สูงสุด {mx} ครั้งต่อวัน · วันนี้ {today}/{mx})\n· แมวที่เห็นกล่องเป็นต้องมุดเข้าไป · ถาวร",
        "vi": "📦 Kho trong hộp!\n· Khi 🫧 Giấy bóng khí của bạn chặn đòn, {pct}% cơ hội cất lại vào hộp (không bị mất)\n(tối đa {mx} lần mỗi ngày · hôm nay {today}/{mx})\n· Chú mèo thấy hộp là chui vào · vĩnh viễn",
        "id": "📦 Simpanan di kardus!\n· Saat 🫧 Bubble Wrap-mu menahan serangan, {pct}% peluang disimpan lagi di kardus (tidak berkurang)\n(maks {mx} kali sehari · hari ini {today}/{mx})\n· Kucing yang masuk ke setiap kardus · permanen",
        "tw": "📦 箱子裡的私房錢！\n· 我的 🫧 泡泡紙擋住攻擊時，{pct}% 機率把泡泡紙收回箱子（不消耗）\n（每天最多 {mx} 次 · 今天 {today}/{mx}）\n· 一看到箱子就鑽進去的貓咪 · 永久",
    }),
    ("nightDesc", ["coins", "mx", "today", "from", "until"], {
        "ko": "🌙 야행성!\n· 밤 {from}시~새벽 {until}시(내 폰 시간)에 랜덤 매칭을 이기면 💰 +{coins}\n(하루 최대 {mx} · 오늘 {today}/{mx})\n· 밤이 되면 눈이 반짝 빛나는 고양이 · 영구",
        "en": "🌙 Night owl!\n· Win a Random Match between {from}:00 and {until}:00 (your phone's time): 💰 +{coins}\n(max {mx} a day · today {today}/{mx})\n· A cat whose eyes sparkle when night falls · permanent",
        "zh": "🌙 夜猫子！\n· 晚上 {from} 点～凌晨 {until} 点（手机时间）赢下随机匹配 💰 +{coins}\n（每天最多 {mx} · 今天 {today}/{mx}）\n· 一到晚上眼睛就闪闪发光的猫咪 · 永久",
        "hi": "🌙 रात की बिल्ली!\n· रात {from}:00 से {until}:00 बजे (आपके फ़ोन का समय) तक रैंडम मैच जीतें: 💰 +{coins}\n(दिन में अधिकतम {mx} · आज {today}/{mx})\n· रात होते ही आँखें चमकाने वाली बिल्ली · स्थायी",
        "es": "🌙 ¡Noctámbula!\n· Gana una Partida aleatoria entre las {from}:00 y las {until}:00 (hora de tu móvil): 💰 +{coins}\n(máx. {mx} al día · hoy {today}/{mx})\n· Una gata cuyos ojos brillan al caer la noche · permanente",
        "fr": "🌙 Oiseau de nuit !\n· Gagne un Match aléatoire entre {from} h et {until} h (heure de ton téléphone) : 💰 +{coins}\n(max {mx} par jour · aujourd’hui {today}/{mx})\n· Un chat dont les yeux brillent à la tombée de la nuit · permanent",
        "ar": "🌙 ساهرة الليل!\n· اربح مباراة عشوائية بين {from}:00 و{until}:00 (وقت هاتفك): 💰 +{coins}\n(الحد {mx} يوميًا · اليوم {today}/{mx})\n· قطة تلمع عيناها عند حلول الليل · دائم",
        "de": "🌙 Nachteule!\n· Gewinne ein Zufallsmatch zwischen {from}:00 und {until}:00 Uhr (Zeit deines Handys): 💰 +{coins}\n(max. {mx} pro Tag · heute {today}/{mx})\n· Eine Katze, deren Augen nachts funkeln · dauerhaft",
        "pt": "🌙 Coruja da noite!\n· Vença uma Partida aleatória entre {from}h e {until}h (hora do seu celular): 💰 +{coins}\n(máx. {mx} por dia · hoje {today}/{mx})\n· Um gato cujos olhos brilham quando anoitece · permanente",
        "ru": "🌙 Ночная кошка!\n· Победи в случайном матче с {from}:00 до {until}:00 (время телефона): 💰 +{coins}\n(макс. {mx} в день · сегодня {today}/{mx})\n· Кошка, у которой ночью сверкают глаза · навсегда",
        "ja": "🌙 夜ふかしネコ！\n· 夜{from}時～深夜{until}時（スマホの時間）にランダムマッチで勝つと 💰 +{coins}\n（1日最大 {mx} · 今日 {today}/{mx}）\n· 夜になると目がキラッと光るネコ · 永久",
        "th": "🌙 แมวกลางคืน!\n· ชนะแมตช์สุ่มช่วง {from}:00–{until}:00 น. (เวลาในมือถือ) 💰 +{coins}\n(สูงสุด {mx} ต่อวัน · วันนี้ {today}/{mx})\n· แมวที่ตาเป็นประกายเมื่อถึงกลางคืน · ถาวร",
        "vi": "🌙 Cú đêm!\n· Thắng Trận ngẫu nhiên từ {from}:00 đến {until}:00 (giờ điện thoại): 💰 +{coins}\n(tối đa {mx} mỗi ngày · hôm nay {today}/{mx})\n· Chú mèo có đôi mắt lấp lánh khi đêm xuống · vĩnh viễn",
        "id": "🌙 Burung hantu malam!\n· Menang Laga acak pukul {from}.00–{until}.00 (waktu HP-mu): 💰 +{coins}\n(maks {mx} sehari · hari ini {today}/{mx})\n· Kucing yang matanya berkilau saat malam tiba · permanen",
        "tw": "🌙 夜貓子！\n· 晚上 {from} 點～凌晨 {until} 點（手機時間）贏下隨機配對 💰 +{coins}\n（每天最多 {mx} · 今天 {today}/{mx}）\n· 一到晚上眼睛就閃閃發光的貓咪 · 永久",
    }),
    ("nineDesc", ["lives", "left"], {
        "ko": "🔥 아홉 개의 목숨!\n· 매달 1일(한국 시간) 목숨 {lives}개 충전 · 이번 달 남은 목숨 {left}/{lives}\n· 💖 부활할 때 부활물약 대신 목숨을 먼저 써요 (물약이 없어도 부활!)\n· 꼬리에 목숨 불꽃이 아홉 개 · 영구",
        "en": "🔥 Nine lives!\n· {lives} lives on the 1st of every month (Korea time) · left this month {left}/{lives}\n· 💖 Reviving uses a life before a Revive Potion (revive even with no potions!)\n· Nine little life flames on the tails · permanent",
        "zh": "🔥 九条命！\n· 每月1日（韩国时间）补满 {lives} 条命 · 本月剩余 {left}/{lives}\n· 💖 复活时先用命，不用复活药水（没有药水也能复活！）\n· 尾巴上有九朵生命火焰 · 永久",
        "hi": "🔥 नौ जानें!\n· हर महीने की 1 तारीख़ (कोरिया समय) {lives} जानें · इस महीने बाकी {left}/{lives}\n· 💖 वापस लाते समय पहले जान ख़र्च होती है, दवा नहीं (दवा न हो तब भी!)\n· पूँछों पर नौ छोटी जीवन-लपटें · स्थायी",
        "es": "🔥 ¡Siete vidas… o nueve!\n· {lives} vidas el día 1 de cada mes (hora de Corea) · quedan este mes {left}/{lives}\n· 💖 Al revivir se usa una vida antes que una Poción (¡revive aunque no tengas pociones!)\n· Nueve llamitas de vida en las colas · permanente",
        "fr": "🔥 Neuf vies !\n· {lives} vies le 1er de chaque mois (heure de Corée) · restantes ce mois-ci {left}/{lives}\n· 💖 Ranimer utilise une vie avant une Potion (même sans potion !)\n· Neuf petites flammes de vie sur les queues · permanent",
        "ar": "🔥 تسع أرواح!\n· {lives} أرواح في أول كل شهر (توقيت كوريا) · المتبقي هذا الشهر {left}/{lives}\n· 💖 الإحياء يستخدم روحًا قبل جرعة الإحياء (حتى بلا جرعات!)\n· تسع شعلات حياة صغيرة على الذيول · دائم",
        "de": "🔥 Neun Leben!\n· Am 1. jedes Monats (Korea-Zeit) {lives} Leben · diesen Monat übrig {left}/{lives}\n· 💖 Wiederbeleben nutzt erst ein Leben statt eines Tranks (auch ohne Tränke!)\n· Neun kleine Lebensflammen an den Schwänzen · dauerhaft",
        "pt": "🔥 Nove vidas!\n· {lives} vidas todo dia 1 do mês (horário da Coreia) · restam neste mês {left}/{lives}\n· 💖 Reviver usa uma vida antes da Poção (revive mesmo sem poções!)\n· Nove chaminhas de vida nas caudas · permanente",
        "ru": "🔥 Девять жизней!\n· {lives} жизней 1-го числа каждого месяца (время Кореи) · осталось в этом месяце {left}/{lives}\n· 💖 Оживление сначала тратит жизнь, а не зелье (даже без зелий!)\n· Девять огоньков жизни на хвостах · навсегда",
        "ja": "🔥 九つのいのち！\n· 毎月1日（韓国時間）にいのち {lives} 個 · 今月の残り {left}/{lives}\n· 💖 復活するとき、復活薬より先にいのちを使うよ（薬がなくても復活！）\n· しっぽにいのちの炎が九つ · 永久",
        "th": "🔥 เก้าชีวิต!\n· ได้ {lives} ชีวิตทุกวันที่ 1 ของเดือน (เวลาเกาหลี) · เดือนนี้เหลือ {left}/{lives}\n· 💖 ชุบชีวิตจะใช้ชีวิตก่อนยาชุบชีวิต (ไม่มียาก็ชุบได้!)\n· เปลวไฟชีวิตเก้าดวงบนหาง · ถาวร",
        "vi": "🔥 Chín mạng!\n· {lives} mạng vào ngày 1 mỗi tháng (giờ Hàn Quốc) · tháng này còn {left}/{lives}\n· 💖 Hồi sinh dùng mạng trước thuốc hồi sinh (không có thuốc vẫn hồi sinh!)\n· Chín ngọn lửa sinh mệnh trên đuôi · vĩnh viễn",
        "id": "🔥 Sembilan nyawa!\n· {lives} nyawa tiap tanggal 1 (waktu Korea) · sisa bulan ini {left}/{lives}\n· 💖 Menghidupkan memakai nyawa dulu, bukan ramuan (tanpa ramuan pun bisa!)\n· Sembilan api nyawa kecil di ekor · permanen",
        "tw": "🔥 九條命！\n· 每月1日（韓國時間）補滿 {lives} 條命 · 本月剩餘 {left}/{lives}\n· 💖 復活時先用命，不用復活藥水（沒有藥水也能復活！）\n· 尾巴上有九朵生命火焰 · 永久",
    }),
    ("nightGot", ["n"], {
        "ko": "🌙 밤냥이의 달빛 보너스 💰 +{n}", "en": "🌙 Night cat's moonlight bonus 💰 +{n}",
        "zh": "🌙 夜猫子的月光奖励 💰 +{n}", "hi": "🌙 रात की बिल्ली का चाँदनी बोनस 💰 +{n}", "es": "🌙 Bonus de luz de luna 💰 +{n}",
        "fr": "🌙 Bonus clair de lune 💰 +{n}", "ar": "🌙 مكافأة ضوء القمر 💰 +{n}", "de": "🌙 Mondschein-Bonus 💰 +{n}",
        "pt": "🌙 Bônus do luar 💰 +{n}", "ru": "🌙 Лунный бонус 💰 +{n}", "ja": "🌙 夜ふかしネコの月あかりボーナス 💰 +{n}",
        "th": "🌙 โบนัสแสงจันทร์ 💰 +{n}", "vi": "🌙 Thưởng ánh trăng 💰 +{n}", "id": "🌙 Bonus cahaya bulan 💰 +{n}",
        "tw": "🌙 夜貓子的月光獎勵 💰 +{n}",
    }),
    ("yarnLine", ["n"], {
        "ko": "🧶 털실냥 분할 보너스 💰 +{n}", "en": "🧶 Yarn cat split bonus 💰 +{n}",
        "zh": "🧶 毛线猫分裂奖励 💰 +{n}", "hi": "🧶 ऊन बिल्ली बाँटने का बोनस 💰 +{n}", "es": "🧶 Bonus de división 💰 +{n}",
        "fr": "🧶 Bonus de division 💰 +{n}", "ar": "🧶 مكافأة التقسيم 💰 +{n}", "de": "🧶 Teilungsbonus 💰 +{n}",
        "pt": "🧶 Bônus de divisão 💰 +{n}", "ru": "🧶 Бонус за деление 💰 +{n}", "ja": "🧶 毛糸ネコの分けボーナス 💰 +{n}",
        "th": "🧶 โบนัสแบ่งฟอง 💰 +{n}", "vi": "🧶 Thưởng chia bong bóng 💰 +{n}", "id": "🧶 Bonus membagi 💰 +{n}",
        "tw": "🧶 毛線貓分裂獎勵 💰 +{n}",
    }),
    ("boxLine", [], {
        "ko": "📦 상자냥이 뽁뽁이를 상자에 다시 챙겼어요!", "en": "📦 Box cat tucked the Bubble Wrap back in the box!",
        "zh": "📦 箱子猫把泡泡纸收回箱子了！", "hi": "📦 डिब्बा बिल्ली ने बबल रैप वापस डिब्बे में रख लिया!", "es": "📦 ¡La gata caja guardó el plástico de burbujas otra vez!",
        "fr": "📦 Le chat carton a rangé le papier bulle dans la boîte !", "ar": "📦 قطة الصندوق أعادت غلاف الفقاعات إلى الصندوق!", "de": "📦 Die Kistenkatze hat die Folie wieder eingepackt!",
        "pt": "📦 O gato da caixa guardou o plástico bolha de volta!", "ru": "📦 Коробочная кошка убрала пупырку обратно!", "ja": "📦 はこネコがプチプチをはこにしまい直したよ！",
        "th": "📦 แมวกล่องเก็บบับเบิ้ลแรปกลับเข้ากล่องแล้ว!", "vi": "📦 Mèo hộp đã cất giấy bóng khí lại vào hộp!", "id": "📦 Kucing kardus menyimpan Bubble Wrap lagi!",
        "tw": "📦 箱子貓把泡泡紙收回箱子了！",
    }),
    ("nineLine", [], {
        "ko": "🔥 목숨 하나로 부활! (부활물약은 그대로)", "en": "🔥 Revived with a life! (potions kept)",
        "zh": "🔥 用一条命复活！（药水没用掉）", "hi": "🔥 एक जान से वापसी! (दवा बची रही)", "es": "🔥 ¡Revivió con una vida! (pociones intactas)",
        "fr": "🔥 Ranimé avec une vie ! (potions gardées)", "ar": "🔥 عادت بروح! (الجرعات باقية)", "de": "🔥 Mit einem Leben wiederbelebt! (Tränke bleiben)",
        "pt": "🔥 Reviveu com uma vida! (poções mantidas)", "ru": "🔥 Ожила за счёт жизни! (зелья целы)", "ja": "🔥 いのちひとつで復活！（復活薬はそのまま）",
        "th": "🔥 ชุบชีวิตด้วยหนึ่งชีวิต! (ยายังอยู่)", "vi": "🔥 Hồi sinh bằng một mạng! (thuốc vẫn còn)", "id": "🔥 Hidup lagi dengan satu nyawa! (ramuan utuh)",
        "tw": "🔥 用一條命復活！（藥水沒用掉）",
    }),
    ("nineLobby", ["left", "lives"], {
        "ko": "🔥 아홉목숨 {left}/{lives} · 매달 1일 충전", "en": "🔥 Lives {left}/{lives} · refills on the 1st",
        "zh": "🔥 九条命 {left}/{lives} · 每月1日补满", "hi": "🔥 जानें {left}/{lives} · हर महीने 1 तारीख़ को भरती", "es": "🔥 Vidas {left}/{lives} · se recargan el día 1",
        "fr": "🔥 Vies {left}/{lives} · rechargées le 1er", "ar": "🔥 الأرواح {left}/{lives} · تمتلئ في أول الشهر", "de": "🔥 Leben {left}/{lives} · neu am 1.",
        "pt": "🔥 Vidas {left}/{lives} · recarrega no dia 1", "ru": "🔥 Жизни {left}/{lives} · 1-го числа снова", "ja": "🔥 いのち {left}/{lives} · 毎月1日に回復",
        "th": "🔥 ชีวิต {left}/{lives} · เติมทุกวันที่ 1", "vi": "🔥 Mạng {left}/{lives} · hồi lại ngày 1", "id": "🔥 Nyawa {left}/{lives} · terisi tiap tanggal 1",
        "tw": "🔥 九條命 {left}/{lives} · 每月1日補滿",
    }),
    ("nineFxTitle", [], {
        "ko": "목숨으로 부활!", "en": "Revived with a life!",
        "zh": "用命复活！", "hi": "जान से वापसी!", "es": "¡Revive con una vida!",
        "fr": "Ranimé avec une vie !", "ar": "عادت بروح!", "de": "Mit einem Leben zurück!",
        "pt": "Reviveu com uma vida!", "ru": "Ожила за счёт жизни!", "ja": "いのちで復活！",
        "th": "ชุบด้วยชีวิต!", "vi": "Hồi sinh bằng mạng!", "id": "Hidup lagi pakai nyawa!",
        "tw": "用命復活！",
    }),
    ("nineFxLives", [], {
        "ko": "고양이 목숨", "en": "Cat lives",
        "zh": "猫的命", "hi": "बिल्ली की जानें", "es": "Vidas",
        "fr": "Vies", "ar": "أرواح القطة", "de": "Katzenleben",
        "pt": "Vidas", "ru": "Жизни", "ja": "ネコのいのち",
        "th": "ชีวิตแมว", "vi": "Mạng mèo", "id": "Nyawa kucing",
        "tw": "貓的命",
    }),
    ("nineFxKept", [], {
        "ko": "💖 부활물약은 그대로!", "en": "💖 Potions untouched!",
        "zh": "💖 复活药水没用掉！", "hi": "💖 दवा बची रही!", "es": "💖 ¡Pociones intactas!",
        "fr": "💖 Potions gardées !", "ar": "💖 الجرعات باقية!", "de": "💖 Tränke bleiben!",
        "pt": "💖 Poções intactas!", "ru": "💖 Зелья целы!", "ja": "💖 復活薬はそのまま！",
        "th": "💖 ยายังอยู่ครบ!", "vi": "💖 Thuốc vẫn còn nguyên!", "id": "💖 Ramuan tetap utuh!",
        "tw": "💖 復活藥水沒用掉！",
    }),
    ("boxFxTitle", [], {
        "ko": "상자에 쏙! 뽁뽁이 챙김", "en": "Tucked in the box!",
        "zh": "收进箱子啦！", "hi": "डिब्बे में रख लिया!", "es": "¡Guardado en la caja!",
        "fr": "Rangé dans la boîte !", "ar": "دخل الصندوق!", "de": "Ab in die Kiste!",
        "pt": "Guardado na caixa!", "ru": "Спрятано в коробку!", "ja": "はこにしまったよ！",
        "th": "เก็บเข้ากล่องแล้ว!", "vi": "Cất vào hộp rồi!", "id": "Masuk kardus!",
        "tw": "收進箱子啦！",
    }),
    ("boxFxWraps", [], {
        "ko": "보유 뽁뽁이", "en": "Bubble Wrap",
        "zh": "泡泡纸", "hi": "बबल रैप", "es": "Plástico de burbujas",
        "fr": "Papier bulle", "ar": "غلاف الفقاعات", "de": "Luftpolsterfolie",
        "pt": "Plástico bolha", "ru": "Пупырка", "ja": "プチプチ",
        "th": "บับเบิ้ลแรป", "vi": "Giấy bóng khí", "id": "Bubble Wrap",
        "tw": "泡泡紙",
    }),
    ("boxFxSame", ["n"], {
        "ko": "{n}개 그대로", "en": "still {n}",
        "zh": "还是 {n} 个", "hi": "अब भी {n}", "es": "siguen {n}",
        "fr": "toujours {n}", "ar": "ما زالت {n}", "de": "weiter {n}",
        "pt": "ainda {n}", "ru": "всё ещё {n}", "ja": "{n}個のまま",
        "th": "ยังมี {n}", "vi": "vẫn còn {n}", "id": "tetap {n}",
        "tw": "還是 {n} 個",
    }),
    ("boxFxKept", [], {
        "ko": "차감 없음!", "en": "not used up!",
        "zh": "没有消耗！", "hi": "ख़र्च नहीं हुआ!", "es": "¡no se gastó!",
        "fr": "pas utilisé !", "ar": "لم يُستهلك!", "de": "nicht verbraucht!",
        "pt": "não gastou!", "ru": "не потрачена!", "ja": "減らないよ！",
        "th": "ไม่เสีย!", "vi": "không bị trừ!", "id": "tidak terpakai!",
        "tw": "沒有消耗！",
    }),
    ("boxFxLuck", ["pct"], {
        "ko": "🍀 {pct}% 확률 성공!", "en": "🍀 {pct}% chance hit!",
        "zh": "🍀 {pct}% 几率成功！", "hi": "🍀 {pct}% मौका लगा!", "es": "🍀 ¡{pct}% de suerte!",
        "fr": "🍀 {pct}% de chance !", "ar": "🍀 نجحت فرصة {pct}%!", "de": "🍀 {pct}%-Glück!",
        "pt": "🍀 Sorte de {pct}%!", "ru": "🍀 Шанс {pct}% сработал!", "ja": "🍀 {pct}%の確率で成功！",
        "th": "🍀 โชค {pct}% สำเร็จ!", "vi": "🍀 Trúng {pct}%!", "id": "🍀 Peluang {pct}% berhasil!",
        "tw": "🍀 {pct}% 機率成功！",
    }),
    ("markYarn", [], {
        "ko": "💕 공격하면 맞은 방울에 털실 하트가 뿅뿅 (모습만)", "en": "💕 Yarn hearts pop out of hit bubbles (look only)",
        "zh": "💕 被攻击的泡泡冒出毛线爱心（仅外观）", "hi": "💕 मारे गए बुलबुलों से ऊन के दिल निकलते हैं (सिर्फ़ रूप)", "es": "💕 De las burbujas golpeadas salen corazones de lana (solo aspecto)",
        "fr": "💕 Des cœurs en laine jaillissent des bulles touchées (apparence)", "ar": "💕 قلوب من الصوف تخرج من الفقاعات المصابة (مظهر فقط)", "de": "💕 Aus getroffenen Blasen hüpfen Wollherzen (nur Optik)",
        "pt": "💕 Corações de lã saltam das bolhas atingidas (só visual)", "ru": "💕 Из задетых пузырей выпрыгивают вязаные сердечки (только вид)", "ja": "💕 攻撃した泡から毛糸のハートがポンポン（見た目だけ）",
        "th": "💕 หัวใจไหมพรมเด้งออกจากฟองที่โดนโจมตี (แค่หน้าตา)", "vi": "💕 Trái tim len bật ra từ bong bóng bị đánh (chỉ ngoại hình)", "id": "💕 Hati benang muncul dari gelembung yang kena (hanya tampilan)",
        "tw": "💕 被攻擊的泡泡冒出毛線愛心（僅外觀）",
    }),
    ("markBox", [], {
        "ko": "🐾 공격하면 맞은 방울에 말랑 젤리 발도장 콩! (모습만)", "en": "🐾 Hit bubbles get a squishy paw print! (look only)",
        "zh": "🐾 被攻击的泡泡留下软软的肉垫印！（仅外观）", "hi": "🐾 मारे गए बुलबुलों पर मुलायम पंजे की छाप! (सिर्फ़ रूप)", "es": "🐾 ¡Las burbujas golpeadas reciben una huellita blandita! (solo aspecto)",
        "fr": "🐾 Les bulles touchées reçoivent une douce empreinte de patte ! (apparence)", "ar": "🐾 أثر مخلب ناعم على الفقاعات المصابة! (مظهر فقط)", "de": "🐾 Getroffene Blasen bekommen einen weichen Pfotenabdruck! (nur Optik)",
        "pt": "🐾 As bolhas atingidas ganham uma patinha fofa! (só visual)", "ru": "🐾 На задетых пузырях — мягкий отпечаток лапки! (только вид)", "ja": "🐾 攻撃した泡にぷにぷに肉球スタンプ！（見た目だけ）",
        "th": "🐾 ฟองที่โดนโจมตีมีรอยเท้านุ่มนิ่ม! (แค่หน้าตา)", "vi": "🐾 Bong bóng bị đánh có dấu chân mềm mại! (chỉ ngoại hình)", "id": "🐾 Gelembung yang kena dapat cap kaki empuk! (hanya tampilan)",
        "tw": "🐾 被攻擊的泡泡留下軟軟的肉墊印！（僅外觀）",
    }),
    ("markNight", [], {
        "ko": "🌙 공격하면 맞은 방울에 별빛 가루가 반짝 (모습만)", "en": "🌙 Hit bubbles sparkle with stardust (look only)",
        "zh": "🌙 被攻击的泡泡闪着星光粉（仅外观）", "hi": "🌙 मारे गए बुलबुलों पर तारों की धूल चमकती है (सिर्फ़ रूप)", "es": "🌙 Las burbujas golpeadas brillan con polvo de estrellas (solo aspecto)",
        "fr": "🌙 Les bulles touchées scintillent de poussière d’étoiles (apparence)", "ar": "🌙 الفقاعات المصابة تتلألأ بغبار النجوم (مظهر فقط)", "de": "🌙 Getroffene Blasen funkeln vor Sternenstaub (nur Optik)",
        "pt": "🌙 As bolhas atingidas brilham com poeira estelar (só visual)", "ru": "🌙 Задетые пузыри сверкают звёздной пылью (только вид)", "ja": "🌙 攻撃した泡に星くずがキラキラ（見た目だけ）",
        "th": "🌙 ฟองที่โดนโจมตีระยิบด้วยละอองดาว (แค่หน้าตา)", "vi": "🌙 Bong bóng bị đánh lấp lánh bụi sao (chỉ ngoại hình)", "id": "🌙 Gelembung yang kena berkilau debu bintang (hanya tampilan)",
        "tw": "🌙 被攻擊的泡泡閃著星光粉（僅外觀）",
    }),
    ("markNine", [], {
        "ko": "🔥 공격하면 맞은 방울에 작은 목숨 불꽃이 화르륵 (모습만)", "en": "🔥 Little life flames flicker on hit bubbles (look only)",
        "zh": "🔥 被攻击的泡泡燃起小小的生命火焰（仅外观）", "hi": "🔥 मारे गए बुलबुलों पर छोटी जीवन-लपटें (सिर्फ़ रूप)", "es": "🔥 Llamitas de vida titilan en las burbujas golpeadas (solo aspecto)",
        "fr": "🔥 De petites flammes de vie dansent sur les bulles touchées (apparence)", "ar": "🔥 شعلات حياة صغيرة على الفقاعات المصابة (مظهر فقط)", "de": "🔥 Kleine Lebensflammen flackern auf getroffenen Blasen (nur Optik)",
        "pt": "🔥 Chaminhas de vida tremulam nas bolhas atingidas (só visual)", "ru": "🔥 На задетых пузырях мерцают огоньки жизни (только вид)", "ja": "🔥 攻撃した泡に小さないのちの炎がボッ（見た目だけ）",
        "th": "🔥 เปลวไฟชีวิตดวงเล็กลุกบนฟองที่โดนโจมตี (แค่หน้าตา)", "vi": "🔥 Ngọn lửa sinh mệnh nhỏ bùng lên trên bong bóng bị đánh (chỉ ngoại hình)", "id": "🔥 Api nyawa kecil menyala di gelembung yang kena (hanya tampilan)",
        "tw": "🔥 被攻擊的泡泡燃起小小的生命火焰（僅外觀）",
    }),
]

PH = re.compile(r"\{(\w+)\}")


def esc(s: str) -> str:
    return s.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n")


def kt(s: str) -> str:
    return '"' + PH.sub(lambda m: "${" + m.group(1) + "}", esc(s).replace("$", "\\$")) + '"'


def swift(s: str) -> str:
    return '"' + PH.sub(lambda m: "\\(" + m.group(1) + ")", esc(s)) + '"'


def kotlin() -> str:
    out = ["// 만든 파일: tools/text/new_cats_text.py를 고치고 다시 돌리세요", "package com.bubble.game.ui", "", "import com.bubble.game.i18n.tr", "",
           "/** 🧶 털실냥 · 📦 상자냥 · 🌙 밤냥이 · 🐈‍⬛ 아홉목숨냥 문구 (15개 언어) */", "object NewCatText {"]
    for name, args, t in TEXTS:
        head = f"    fun {name}({', '.join(a + ': Int' for a in args)}): String = tr(" if args else f"    val {name}: String get() = tr("
        out.append(head)
        out.append(f"        {kt(t['ko'])},")
        out.append(f"        {kt(t['en'])},")
        for lang in LANGS[2:]:
            out.append(f"        {lang} = {kt(t[lang])},")
        out.append("    )")
        out.append("")
    out[-1] = "}"
    return "\n".join(out) + "\n"


def swift_file() -> str:
    out = ["// 만든 파일: tools/text/new_cats_text.py를 고치고 다시 돌리세요 (안드로이드 NewCatText.kt와 같은 문구)", "",
           "/// 🧶 털실냥 · 📦 상자냥 · 🌙 밤냥이 · 🐈‍⬛ 아홉목숨냥 문구 (15개 언어)", "enum NewCatText {"]
    for name, args, t in TEXTS:
        if args:
            out.append(f"    static func {name}({', '.join('_ ' + a + ': Int' for a in args)}) -> String {{ tr(")
        else:
            out.append(f"    static var {name}: String {{ tr(")
        out.append(f"        {swift(t['ko'])},")
        out.append(f"        {swift(t['en'])},")
        for i, lang in enumerate(LANGS[2:]):
            comma = "," if i < len(LANGS) - 3 else ""
            out.append(f"        {lang}: {swift(t[lang])}{comma}")
        out.append("    ) }")
        out.append("")
    out[-1] = "}"
    return "\n".join(out) + "\n"


if __name__ == "__main__":
    for _, _, t in TEXTS:
        assert set(t) == set(LANGS), set(LANGS) ^ set(t)
    with open(os.path.join(ROOT, "app/src/main/java/com/bubble/game/ui/NewCatText.kt"), "w") as f:
        f.write(kotlin())
    with open(os.path.join(ROOT, "ios/Bubble/NewCatText.swift"), "w") as f:
        f.write(swift_file())
    print("ok")
