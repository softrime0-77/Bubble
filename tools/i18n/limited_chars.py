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
