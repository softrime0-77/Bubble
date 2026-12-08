#!/usr/bin/env python3
"""
⏳ 기간 한정 캐릭터(🎅 산타 · 🧧 신년 햄스터) 문구 (15개 언어).
한 곳에 적어 두고 Android(LimitedText.kt)와 iOS(LimitedText.swift)를 같이 만듭니다.
  python3 tools/i18n/limited_chars.py
문구 안의 {이름}은 함수 인자로 바뀝니다.
"""
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANGS = ["ko", "en", "zh", "hi", "es", "fr", "ar", "de", "pt", "ru", "ja", "th", "vi", "id", "tw"]
I = ("Int", "Int")
S = ("String", "String")
R = "#1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100"

T = [
    ("badge", [], dict(
        ko="⏳ 기간 한정", en="⏳ Limited time", zh="⏳ 限时", hi="⏳ सीमित समय", es="⏳ Tiempo limitado", fr="⏳ Édition limitée",
        ar="⏳ لفترة محدودة", de="⏳ Nur kurze Zeit", pt="⏳ Tempo limitado", ru="⏳ Ограниченное время", ja="⏳ 期間限定",
        th="⏳ จำกัดเวลา", vi="⏳ Giới hạn thời gian", id="⏳ Waktu terbatas", tw="⏳ 限時",
    )),
    ("leftDays", [("d",) + I, ("h",) + I], dict(
        ko="판매 종료까지 {d}일 {h}시간", en="Sale ends in {d}d {h}h", zh="距离停售还有 {d} 天 {h} 小时", hi="बिक्री खत्म होने में {d} दिन {h} घंटे",
        es="Termina en {d} d {h} h", fr="Fin de la vente dans {d} j {h} h", ar="ينتهي البيع بعد {d} يوم و{h} ساعة", de="Verkauf endet in {d} T {h} Std",
        pt="Termina em {d}d {h}h", ru="До конца продажи {d} дн. {h} ч", ja="販売終了まで {d}日{h}時間", th="หมดเขตขายในอีก {d} วัน {h} ชม.",
        vi="Còn {d} ngày {h} giờ là ngừng bán", id="Penjualan berakhir dalam {d} hari {h} jam", tw="距離停售還有 {d} 天 {h} 小時",
    )),
    ("leftHours", [("h",) + I, ("m",) + I], dict(
        ko="판매 종료까지 {h}시간 {m}분", en="Sale ends in {h}h {m}m", zh="距离停售还有 {h} 小时 {m} 分", hi="बिक्री खत्म होने में {h} घंटे {m} मिनट",
        es="Termina en {h} h {m} min", fr="Fin de la vente dans {h} h {m} min", ar="ينتهي البيع بعد {h} ساعة و{m} دقيقة", de="Verkauf endet in {h} Std {m} Min",
        pt="Termina em {h}h {m}min", ru="До конца продажи {h} ч {m} мин", ja="販売終了まで {h}時間{m}分", th="หมดเขตขายในอีก {h} ชม. {m} นาที",
        vi="Còn {h} giờ {m} phút là ngừng bán", id="Penjualan berakhir dalam {h} jam {m} menit", tw="距離停售還有 {h} 小時 {m} 分",
    )),
    ("leftMinutes", [("m",) + I], dict(
        ko="판매 종료까지 {m}분!", en="Sale ends in {m}m!", zh="距离停售还有 {m} 分！", hi="बिक्री खत्म होने में {m} मिनट!",
        es="¡Termina en {m} min!", fr="Fin de la vente dans {m} min !", ar="ينتهي البيع بعد {m} دقيقة!", de="Verkauf endet in {m} Min!",
        pt="Termina em {m}min!", ru="До конца продажи {m} мин!", ja="販売終了まで {m}分！", th="หมดเขตขายในอีก {m} นาที!",
        vi="Còn {m} phút là ngừng bán!", id="Penjualan berakhir dalam {m} menit!", tw="距離停售還有 {m} 分！",
    )),
    ("ended", [], dict(
        ko="판매 종료 · 이미 가진 캐릭터는 계속 써요", en="No longer sold · you keep it if you own it", zh="已停售 · 已拥有的可继续使用",
        hi="बिक्री बंद · जिनके पास है वे इस्तेमाल करते रहेंगे", es="Ya no se vende · si lo tienes, sigue siendo tuyo", fr="Plus en vente · si tu l’as, il reste à toi",
        ar="لم يعد يُباع · إن كنت تملكه فهو لك", de="Nicht mehr erhältlich · wer ihn hat, behält ihn", pt="Não está mais à venda · se você tem, continua seu",
        ru="Больше не продаётся · купленный остаётся у вас", ja="販売終了 · 持っているキャラはずっと使えるよ", th="หยุดขายแล้ว · ถ้ามีอยู่แล้วใช้ต่อได้",
        vi="Đã ngừng bán · đã có thì vẫn dùng được", id="Sudah tidak dijual · yang sudah punya tetap bisa pakai", tw="已停售 · 已擁有的可繼續使用",
    )),
    ("santaDesc", [("first",) + I, ("more",) + I, ("mx",) + I, ("today",) + I], dict(
        ko="🎅 산타의 선물!\n· 랜덤 매칭·점수 걸린 친구 대전을 이기면 💰\n· 하루 첫 승리 +{first} · 그다음 승리마다 +{more}\n· 하루 최대 {mx} (오늘 {today}/{mx}) · 이기면 선물 폭죽과 눈보라\n· 승패에는 영향 없음 · 영구",
        en="🎅 Santa's gift!\n· Win a Random Match or a rated Friend match for 💰\n· First win of the day +{first} · every win after +{more}\n· Max {mx} a day (today {today}/{mx}) · gift fireworks and snow when you win\n· No effect on winning · permanent",
        zh="🎅 圣诞老人的礼物！\n· 赢下随机匹配或计分好友对战得 💰\n· 每天首胜 +{first} · 之后每胜 +{more}\n· 每天最多 {mx}（今天 {today}/{mx}）· 获胜时礼物烟花和雪花\n· 不影响胜负 · 永久",
        hi="🎅 सांता का तोहफ़ा!\n· रैंडम मैच या अंक वाला दोस्त मुकाबला जीतें और 💰 पाएँ\n· दिन की पहली जीत +{first} · उसके बाद हर जीत +{more}\n· दिन में अधिकतम {mx} (आज {today}/{mx}) · जीत पर तोहफ़ों की आतिशबाज़ी और बर्फ़\n· जीत पर कोई असर नहीं · हमेशा के लिए",
        es="🎅 ¡El regalo de Santa!\n· Gana una partida aleatoria o con amigos con puntos y recibe 💰\n· Primera victoria del día +{first} · cada victoria después +{more}\n· Máx. {mx} al día (hoy {today}/{mx}) · fuegos de regalos y nieve al ganar\n· No afecta al resultado · permanente",
        fr="🎅 Le cadeau du Père Noël !\n· Gagne un match aléatoire ou entre amis classé pour des 💰\n· 1re victoire du jour +{first} · chaque victoire suivante +{more}\n· Max {mx} par jour (aujourd’hui {today}/{mx}) · feux de cadeaux et neige à la victoire\n· Sans effet sur la victoire · permanent",
        ar="🎅 هدية سانتا!\n· اربح مباراة عشوائية أو مباراة أصدقاء بنقاط لتحصل على 💰\n· أول فوز في اليوم +{first} · وكل فوز بعده +{more}\n· حتى {mx} يوميًا (اليوم {today}/{mx}) · ألعاب نارية من الهدايا وثلج عند الفوز\n· لا يؤثر في الفوز · دائم",
        de="🎅 Santas Geschenk!\n· Gewinne ein Zufallsmatch oder ein gewertetes Freundesduell für 💰\n· Erster Sieg des Tages +{first} · jeder weitere Sieg +{more}\n· Max. {mx} pro Tag (heute {today}/{mx}) · Geschenk-Feuerwerk und Schnee beim Sieg\n· Kein Einfluss auf den Sieg · dauerhaft",
        pt="🎅 O presente do Papai Noel!\n· Vença uma partida aleatória ou com amigos valendo pontos e ganhe 💰\n· 1ª vitória do dia +{first} · cada vitória depois +{more}\n· Máx. {mx} por dia (hoje {today}/{mx}) · fogos de presentes e neve ao vencer\n· Não afeta a vitória · permanente",
        ru="🎅 Подарок Санты!\n· Побеждайте в случайном матче или рейтинговом матче с другом — получайте 💰\n· Первая победа за день +{first} · каждая следующая +{more}\n· Макс. {mx} в день (сегодня {today}/{mx}) · салют из подарков и снег при победе\n· На победу не влияет · навсегда",
        ja="🎅 サンタのプレゼント！\n· ランダムマッチ・点数ありのフレンド対戦に勝つと 💰\n· 1日の初勝利 +{first} · そのあとは勝つたびに +{more}\n· 1日最大{mx}（今日 {today}/{mx}）· 勝つとプレゼントの花火と雪\n· 勝敗に影響なし · 永久",
        th="🎅 ของขวัญจากซานต้า!\n· ชนะแมตช์สุ่มหรือดวลเพื่อนแบบมีแต้ม ได้ 💰\n· ชนะครั้งแรกของวัน +{first} · ชนะครั้งต่อไป +{more}\n· สูงสุด {mx} ต่อวัน (วันนี้ {today}/{mx}) · ชนะแล้วมีพลุของขวัญและหิมะ\n· ไม่มีผลต่อการชนะ · ถาวร",
        vi="🎅 Quà của ông già Noel!\n· Thắng trận ngẫu nhiên hoặc đấu bạn tính điểm để nhận 💰\n· Trận thắng đầu tiên trong ngày +{first} · mỗi trận thắng sau +{more}\n· Tối đa {mx}/ngày (hôm nay {today}/{mx}) · thắng có pháo quà và tuyết\n· Không ảnh hưởng thắng thua · vĩnh viễn",
        id="🎅 Hadiah Sinterklas!\n· Menangkan Match Acak atau duel teman berpoin untuk 💰\n· Kemenangan pertama hari ini +{first} · tiap kemenangan berikutnya +{more}\n· Maks. {mx} sehari (hari ini {today}/{mx}) · kembang api hadiah dan salju saat menang\n· Tidak memengaruhi kemenangan · permanen",
        tw="🎅 聖誕老人的禮物！\n· 贏下隨機配對或計分好友對戰得 💰\n· 每天首勝 +{first} · 之後每勝 +{more}\n· 每天最多 {mx}（今天 {today}/{mx}）· 獲勝時禮物煙火和雪花\n· 不影響勝負 · 永久",
    )),
    ("newYearDesc", [("lo",) + I, ("hi",) + I, ("pct",) + I], dict(
        ko="🧧 세뱃돈!\n· 장착하고 출석하면 세뱃돈 💰 {lo}~{hi} (하루 1번)\n· {pct}% 확률로 대박 💰 {hi}!\n· 이기면 복주머니 금화 폭죽 · 승패에는 영향 없음 · 영구",
        en="🧧 New Year money!\n· Check in while equipped for 💰 {lo}–{hi} (once a day)\n· {pct}% chance of a 💰 {hi} jackpot!\n· Lucky-pouch coin fireworks when you win · no effect on winning · permanent",
        zh="🧧 压岁钱！\n· 装备后签到得压岁钱 💰 {lo}~{hi}（每天 1 次）\n· {pct}% 几率中大奖 💰 {hi}！\n· 获胜时福袋金币烟花 · 不影响胜负 · 永久",
        hi="🧧 नए साल का शगुन!\n· लगाकर हाज़िरी दें और 💰 {lo}–{hi} पाएँ (दिन में 1 बार)\n· {pct}% संभावना से 💰 {hi} का जैकपॉट!\n· जीत पर लकी थैली के सिक्कों की आतिशबाज़ी · जीत पर कोई असर नहीं · हमेशा के लिए",
        es="🧧 ¡Aguinaldo de Año Nuevo!\n· Regístrate con él equipado y recibe 💰 {lo}–{hi} (1 al día)\n· ¡{pct}% de probabilidad de premio gordo de 💰 {hi}!\n· Fuegos de monedas de la bolsa de la suerte al ganar · no afecta al resultado · permanente",
        fr="🧧 Étrennes du Nouvel An !\n· Fais ta présence équipé pour 💰 {lo}–{hi} (1/jour)\n· {pct} % de chance de jackpot à 💰 {hi} !\n· Feux de pièces du sac porte-bonheur à la victoire · sans effet sur la victoire · permanent",
        ar="🧧 عيدية رأس السنة!\n· سجّل حضورك وهو مُجهَّز لتحصل على 💰 {lo}–{hi} (مرة يوميًا)\n· فرصة {pct}% للجائزة الكبرى 💰 {hi}!\n· ألعاب نارية من عملات كيس الحظ عند الفوز · لا يؤثر في الفوز · دائم",
        de="🧧 Neujahrsgeld!\n· Check-in mit ihm ausgerüstet: 💰 {lo}–{hi} (1×/Tag)\n· {pct} % Chance auf den 💰-{hi}-Jackpot!\n· Glücksbeutel-Münzfeuerwerk beim Sieg · kein Einfluss auf den Sieg · dauerhaft",
        pt="🧧 Dinheirinho de Ano Novo!\n· Marque presença com ele equipado e ganhe 💰 {lo}–{hi} (1 por dia)\n· {pct}% de chance de prêmio de 💰 {hi}!\n· Fogos de moedas da bolsa da sorte ao vencer · não afeta a vitória · permanente",
        ru="🧧 Новогодние деньги!\n· Отмечайтесь с ним и получайте 💰 {lo}–{hi} (раз в день)\n· {pct}% шанс сорвать джекпот 💰 {hi}!\n· Салют из монет мешочка удачи при победе · на победу не влияет · навсегда",
        ja="🧧 お年玉！\n· 装備して出席するとお年玉 💰 {lo}〜{hi}（1日1回）\n· {pct}% の確率で大当たり 💰 {hi}！\n· 勝つと福袋の金貨花火 · 勝敗に影響なし · 永久",
        th="🧧 แต๊ะเอียปีใหม่!\n· เช็กอินขณะใส่อยู่ ได้ 💰 {lo}–{hi} (วันละครั้ง)\n· มีโอกาส {pct}% ได้แจ็กพอต 💰 {hi}!\n· ชนะแล้วมีพลุเหรียญจากถุงนำโชค · ไม่มีผลต่อการชนะ · ถาวร",
        vi="🧧 Lì xì năm mới!\n· Điểm danh khi đang dùng để nhận 💰 {lo}–{hi} (1 lần/ngày)\n· {pct}% cơ hội trúng lớn 💰 {hi}!\n· Thắng có pháo đồng xu túi may mắn · không ảnh hưởng thắng thua · vĩnh viễn",
        id="🧧 Angpao Tahun Baru!\n· Absen sambil memakainya untuk 💰 {lo}–{hi} (sekali sehari)\n· Peluang {pct}% dapat jackpot 💰 {hi}!\n· Kembang api koin kantong hoki saat menang · tidak memengaruhi kemenangan · permanen",
        tw="🧧 壓歲錢！\n· 裝備後簽到得壓歲錢 💰 {lo}~{hi}（每天 1 次）\n· {pct}% 機率中大獎 💰 {hi}！\n· 獲勝時福袋金幣煙火 · 不影響勝負 · 永久",
    )),
    ("santaGift", [("n",) + I], dict(
        ko="🎅 산타의 선물! 💰 +{n}", en="🎅 Santa's gift! 💰 +{n}", zh="🎅 圣诞老人的礼物！💰 +{n}", hi="🎅 सांता का तोहफ़ा! 💰 +{n}",
        es="🎅 ¡Regalo de Santa! 💰 +{n}", fr="🎅 Cadeau du Père Noël ! 💰 +{n}", ar="🎅 هدية سانتا! 💰 +{n}", de="🎅 Santas Geschenk! 💰 +{n}",
        pt="🎅 Presente do Papai Noel! 💰 +{n}", ru="🎅 Подарок Санты! 💰 +{n}", ja="🎅 サンタのプレゼント！💰 +{n}", th="🎅 ของขวัญจากซานต้า! 💰 +{n}",
        vi="🎅 Quà ông già Noel! 💰 +{n}", id="🎅 Hadiah Sinterklas! 💰 +{n}", tw="🎅 聖誕老人的禮物！💰 +{n}",
    )),
    ("sebae", [("n",) + I], dict(
        ko="🧧 세뱃돈 💰 +{n}", en="🧧 New Year money 💰 +{n}", zh="🧧 压岁钱 💰 +{n}", hi="🧧 नए साल का शगुन 💰 +{n}",
        es="🧧 Aguinaldo 💰 +{n}", fr="🧧 Étrennes 💰 +{n}", ar="🧧 العيدية 💰 +{n}", de="🧧 Neujahrsgeld 💰 +{n}",
        pt="🧧 Dinheirinho de Ano Novo 💰 +{n}", ru="🧧 Новогодние деньги 💰 +{n}", ja="🧧 お年玉 💰 +{n}", th="🧧 แต๊ะเอีย 💰 +{n}",
        vi="🧧 Lì xì 💰 +{n}", id="🧧 Angpao 💰 +{n}", tw="🧧 壓歲錢 💰 +{n}",
    )),

    # 🕛 하루·주간 기준 시각을 **사용자 폰 시간**으로 보여 줌 ({at}은 앱에서 폰 시간대·앱 언어로 만든 시각)
    ("dayReset", [("at",) + S, ("left",) + S], dict(
        ko="🕛 하루 기준: 매일 {at} (내 폰 시간) · 다음까지 {left}", en="🕛 New day starts daily at {at} (your time) · next in {left}",
        zh="🕛 每天 {at}（你的手机时间）开始新的一天 · 还有 {left}", hi="🕛 नया दिन रोज़ {at} (आपका समय) पर · अगला {left} में",
        es="🕛 El día empieza a las {at} (tu hora) · faltan {left}", fr="🕛 Nouveau jour chaque jour à {at} (ton heure) · dans {left}",
        ar="🕛 يبدأ اليوم الجديد يوميًا الساعة {at} (بتوقيتك) · بعد {left}", de="🕛 Neuer Tag täglich um {at} (deine Zeit) · in {left}",
        pt="🕛 Novo dia todo dia às {at} (seu horário) · faltam {left}", ru="🕛 Новый день каждый день в {at} (ваше время) · через {left}",
        ja="🕛 1日の切り替え: 毎日 {at}（あなたの時間）· あと {left}", th="🕛 วันใหม่เริ่มทุกวันเวลา {at} (เวลาของคุณ) · อีก {left}",
        vi="🕛 Ngày mới bắt đầu lúc {at} mỗi ngày (giờ của bạn) · còn {left}", id="🕛 Hari baru mulai tiap hari pukul {at} (waktumu) · {left} lagi",
        tw="🕛 每天 {at}（你的手機時間）開始新的一天 · 還有 {left}",
    )),
    ("missionReset", [("at",) + S], dict(
        ko="AI 대전·친구 대전(점수 걸린 판)도 들어가요 · 매일 {at}에 새로 시작", en="AI and scored friend battles count too · resets daily at {at}",
        zh="AI 对战和计分好友对战也算 · 每天 {at} 重置", hi="AI और अंकों वाले दोस्त मुकाबले भी गिने जाते हैं · रोज़ {at} पर रीसेट",
        es="Cuentan la IA y los duelos con puntos · se reinicia a las {at}", fr="L’IA et les duels notés comptent aussi · remise à zéro à {at}",
        ar="تُحتسب أيضًا مباريات الذكاء الاصطناعي ومباريات الأصدقاء بنقاط · تُعاد يوميًا الساعة {at}", de="KI- und gewertete Freundesduelle zählen · Neustart täglich um {at}",
        pt="IA e duelos valendo pontos contam · reinicia às {at}", ru="Бои с ИИ и с друзьями на очки тоже считаются · сброс в {at}",
        ja="AI対戦・点数付きの友だち対戦も対象 · 毎日 {at} にリセット", th="แข่ง AI และแข่งเพื่อนแบบนับแต้มก็นับ · รีเซ็ตทุกวันเวลา {at}",
        vi="Đấu AI và đấu bạn bè tính điểm cũng được tính · đặt lại lúc {at} mỗi ngày", id="Laga AI dan tanding teman berpoin juga dihitung · reset tiap hari {at}",
        tw="AI 對戰和計分好友對戰也算 · 每天 {at} 重置",
    )),
    ("weeklyIntro", [("at",) + S], dict(
        ko="이번 주({at}부터, 내 폰 시간) 대전으로 얻은 점수 순위예요. 매주 0점부터 다시 시작!",
        en="Ranked by points won in battles this week (since {at}, your time). Everyone restarts at 0 each week!",
        zh="按本周（从你的时间 {at} 起）对战获得的分数排名。每周从 0 分重新开始！",
        hi="इस हफ़्ते मुकाबलों में जीते अंकों से रैंकिंग ({at} से, आपका समय)। हर हफ़्ते सब 0 से शुरू!",
        es="Puntos ganados en batallas esta semana (desde el {at}, tu hora). ¡Cada semana se empieza de 0!",
        fr="Points gagnés en combat cette semaine (depuis {at}, ton heure). Tout le monde repart de 0 chaque semaine !",
        ar="الترتيب حسب النقاط المكتسبة في مباريات هذا الأسبوع (منذ {at} بتوقيتك). الجميع يبدأ من 0 كل أسبوع!",
        de="Punkte aus Duellen dieser Woche (seit {at}, deine Zeit). Jede Woche startet alle bei 0!",
        pt="Pontos ganhos em batalhas nesta semana (desde {at}, seu horário). Toda semana recomeça do 0!",
        ru="Очки за бои на этой неделе (с {at}, ваше время). Каждую неделю все начинают с 0!",
        ja="今週（あなたの時間で {at} から）対戦で得た点数の順位。毎週0点から再スタート！",
        th="จัดอันดับตามแต้มที่ได้จากการแข่งสัปดาห์นี้ (ตั้งแต่ {at} เวลาของคุณ) ทุกคนเริ่มจาก 0 ใหม่ทุกสัปดาห์!",
        vi="Xếp theo điểm thắng được trong tuần (từ {at}, giờ của bạn). Mọi người về 0 mỗi tuần!",
        id="Diurutkan dari poin yang didapat di laga minggu ini (sejak {at}, waktumu). Semua mulai dari 0 tiap minggu!",
        tw="按本週（從你的時間 {at} 起）對戰獲得的分數排名。每週從 0 分重新開始！",
    )),
    ("weeklyReward", [("at",) + S], dict(
        ko="🎁 보상은 {at}(내 폰 시간)에 들어와요 · 1위 💰1000 · 2위 700 · 3위 500 · 4~10위 300 · 11~100위 100 · 그 밖에 1판 이상 50",
        en="🎁 Rewards arrive {at} (your time) · " + R + " · Everyone else with 1+ battle 50",
        zh="🎁 奖励在 {at}（你的时间）发放 · 第1名 💰1000 · 第2名 700 · 第3名 500 · 4–10名 300 · 11–100名 100 · 其他对战 1 局以上 50",
        hi="🎁 इनाम {at} (आपका समय) को · " + R + " · 1+ मुकाबला खेलने वाले बाकी सभी 50",
        es="🎁 Los premios llegan el {at} (tu hora) · " + R + " · Resto con 1+ batalla 50",
        fr="🎁 Récompenses {at} (ton heure) · " + R + " · Les autres avec 1+ combat 50",
        ar="🎁 تصل المكافآت {at} (بتوقيتك) · " + R + " · كل من لعب مباراة واحدة على الأقل 50",
        de="🎁 Belohnung {at} (deine Zeit) · " + R + " · Alle anderen ab 1 Duell 50",
        pt="🎁 Prêmios chegam {at} (seu horário) · " + R + " · Demais com 1+ batalha 50",
        ru="🎁 Награды: {at} (ваше время) · " + R + " · Остальным за 1+ бой 50",
        ja="🎁 報酬は {at}（あなたの時間）に届くよ · 1位💰1000 · 2位700 · 3位500 · 4〜10位300 · 11〜100位100 · それ以外も対戦1回以上で50",
        th="🎁 รางวัลมาถึง {at} (เวลาของคุณ) · " + R + " · คนอื่นที่แข่ง 1 ครั้งขึ้นไป 50",
        vi="🎁 Thưởng phát lúc {at} (giờ của bạn) · " + R + " · Người khác chơi 1+ trận 50",
        id="🎁 Hadiah tiba {at} (waktumu) · " + R + " · Lainnya dengan 1+ laga 50",
        tw="🎁 獎勵在 {at}（你的時間）發放 · 第1名 💰1000 · 第2名 700 · 第3名 500 · 4–10名 300 · 11–100名 100 · 其他對戰 1 局以上 50",
    )),
    ("tutorialWeekly", [("at",) + S], dict(
        ko="📅 주간 랭킹은 매주 0점부터! {at}(내 폰 시간)에 TOP 100에게 💰 보상 · 1위 1000 · 2위 700 · 3위 500",
        en="📅 The weekly ranking restarts at 0 every week! {at} (your time) the TOP 100 get 💰 · #1 1000 · #2 700 · #3 500",
        zh="📅 每周排行每周从 0 分开始！{at}（你的时间）TOP 100 获得 💰 · 第1名 1000 · 第2名 700 · 第3名 500",
        hi="📅 साप्ताहिक रैंकिंग हर हफ़्ते 0 से शुरू! {at} (आपका समय) को TOP 100 को 💰 · #1 1000 · #2 700 · #3 500",
        es="📅 ¡El ranking semanal vuelve a 0 cada semana! El {at} (tu hora) el TOP 100 recibe 💰 · #1 1000 · #2 700 · #3 500",
        fr="📅 Le classement de la semaine repart de 0 chaque semaine ! {at} (ton heure), le TOP 100 reçoit 💰 · #1 1000 · #2 700 · #3 500",
        ar="📅 الترتيب الأسبوعي يبدأ من 0 كل أسبوع! {at} (بتوقيتك) يحصل أفضل 100 على 💰 · #1 1000 · #2 700 · #3 500",
        de="📅 Das Wochenranking startet jede Woche bei 0! {at} (deine Zeit) bekommen die TOP 100 💰 · #1 1000 · #2 700 · #3 500",
        pt="📅 O ranking semanal zera toda semana! {at} (seu horário) o TOP 100 recebe 💰 · #1 1000 · #2 700 · #3 500",
        ru="📅 Недельный рейтинг каждую неделю начинается с 0! {at} (ваше время) ТОП-100 получают 💰 · #1 1000 · #2 700 · #3 500",
        ja="📅 週間ランキングは毎週0点から！{at}（あなたの時間）にTOP100へ💰 · 1位1000 · 2位700 · 3位500",
        th="📅 อันดับประจำสัปดาห์เริ่มจาก 0 ใหม่ทุกสัปดาห์! {at} (เวลาของคุณ) TOP 100 ได้ 💰 · #1 1000 · #2 700 · #3 500",
        vi="📅 Xếp hạng tuần bắt đầu lại từ 0 mỗi tuần! {at} (giờ của bạn) TOP 100 nhận 💰 · #1 1000 · #2 700 · #3 500",
        id="📅 Peringkat mingguan mulai dari 0 tiap minggu! {at} (waktumu) TOP 100 dapat 💰 · #1 1000 · #2 700 · #3 500",
        tw="📅 每週排行每週從 0 分開始！{at}（你的時間）TOP 100 獲得 💰 · 第1名 1000 · 第2名 700 · 第3名 500",
    )),
    ("durHM", [("h",) + I, ("m",) + I], dict(
        ko="{h}시간 {m}분", en="{h}h {m}m", zh="{h}小时{m}分", hi="{h} घंटे {m} मिनट", es="{h} h {m} min", fr="{h} h {m} min",
        ar="{h} س {m} د", de="{h} Std {m} Min", pt="{h} h {m} min", ru="{h} ч {m} мин", ja="{h}時間{m}分", th="{h} ชม. {m} นาที",
        vi="{h} giờ {m} phút", id="{h} j {m} m", tw="{h}小時{m}分",
    )),
    ("durM", [("m",) + I], dict(
        ko="{m}분", en="{m}m", zh="{m}分", hi="{m} मिनट", es="{m} min", fr="{m} min", ar="{m} د", de="{m} Min", pt="{m} min",
        ru="{m} мин", ja="{m}分", th="{m} นาที", vi="{m} phút", id="{m} m", tw="{m}分",
    )),
]


def kt_str(s, args):
    s = s.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n").replace("$", "\\$")
    for a, _, _ in args:
        s = s.replace("{" + a + "}", "${" + a + "}")
    return '"' + s + '"'


def sw_str(s, args):
    s = s.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n")
    for a, _, _ in args:
        s = s.replace("{" + a + "}", "\\(" + a + ")")
    return '"' + s + '"'


def main():
    for name, args, d in T:
        assert set(d) == set(LANGS), (name, set(LANGS) ^ set(d))
        for l in LANGS:
            for a, _, _ in args:
                assert "{" + a + "}" in d[l], (name, l, a)
    head = "// 자동 생성: tools/i18n/limited_chars.py (직접 고치지 말고 거기서 고친 뒤 다시 만드세요)"
    kt = [head, "package com.bubble.game.ui", "", "import com.bubble.game.i18n.tr", "",
          "/** ⏳ 기간 한정 캐릭터(🎅 산타 · 🧧 신년 햄스터) 문구 */", "object LimitedText {"]
    sw = [head, "", "/// ⏳ 기간 한정 캐릭터(🎅 산타 · 🧧 신년 햄스터) 문구", "enum LimitedText {"]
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
    open(os.path.join(ROOT, "app/src/main/java/com/bubble/game/ui/LimitedText.kt"), "w").write("\n".join(kt) + "\n")
    open(os.path.join(ROOT, "ios/Bubble/LimitedText.swift"), "w").write("\n".join(sw) + "\n")
    print("ok", len(T))


if __name__ == "__main__":
    main()
