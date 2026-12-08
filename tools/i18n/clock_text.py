#!/usr/bin/env python3
"""
⏱ 시계 햄스터 "적용" 문구 (15개 언어).
시계 햄스터는 장착 캐릭터와 따로 1개만 적용 → 캐릭터 효과와 같이 씀.
한 곳에 적어 두고 Android(ClockText.kt)와 iOS(ClockText.swift)를 같이 만듭니다.
  python3 tools/i18n/clock_text.py
문구 안의 {이름}은 함수 인자로 바뀝니다.
"""
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANGS = ["ko", "en", "zh", "hi", "es", "fr", "ar", "de", "pt", "ru", "ja", "th", "vi", "id", "tw"]
I = ("Int", "Int")
S = ("String", "String")

T = [
    ("apply", [], dict(
        ko="적용하기", en="Apply", zh="使用", hi="लागू करें", es="Aplicar", fr="Activer", ar="تفعيل", de="Aktivieren",
        pt="Aplicar", ru="Применить", ja="セットする", th="ใช้งาน", vi="Áp dụng", id="Terapkan", tw="使用",
    )),
    ("unapply", [], dict(
        ko="적용 해제", en="Remove", zh="取消使用", hi="हटाएँ", es="Quitar", fr="Désactiver", ar="إلغاء التفعيل", de="Deaktivieren",
        pt="Remover", ru="Убрать", ja="セット解除", th="ยกเลิกใช้งาน", vi="Bỏ áp dụng", id="Lepas", tw="取消使用",
    )),
    ("applied", [], dict(
        ko="✅ 적용 중", en="✅ Applied", zh="✅ 使用中", hi="✅ लागू", es="✅ Aplicado", fr="✅ Activé", ar="✅ مُفعَّل", de="✅ Aktiv",
        pt="✅ Aplicado", ru="✅ Применён", ja="✅ セット中", th="✅ ใช้งานอยู่", vi="✅ Đang áp dụng", id="✅ Aktif", tw="✅ 使用中",
    )),
    ("ownedApplied", [("n",) + I], dict(
        ko="보유 {n}개  ·  ✅ 적용 중", en="Owned: {n}  ·  ✅ Applied", zh="拥有 {n} 个  ·  ✅ 使用中", hi="पास में: {n}  ·  ✅ लागू",
        es="Tienes: {n}  ·  ✅ Aplicado", fr="Possédés : {n}  ·  ✅ Activé", ar="لديك: {n}  ·  ✅ مُفعَّل", de="Im Besitz: {n}  ·  ✅ Aktiv",
        pt="Você tem: {n}  ·  ✅ Aplicado", ru="Есть: {n}  ·  ✅ Применён", ja="所持 {n}個  ·  ✅ セット中", th="มี {n}  ·  ✅ ใช้งานอยู่",
        vi="Có: {n}  ·  ✅ Đang áp dụng", id="Punya: {n}  ·  ✅ Aktif", tw="擁有 {n} 個  ·  ✅ 使用中",
    )),
    ("shopTitle", [], dict(
        ko="⏱ 시계 햄스터 (소모품)", en="⏱ Time Hamsters (consumable)", zh="⏱ 时间仓鼠（消耗品）", hi="⏱ टाइम हैम्स्टर (उपभोग्य)",
        es="⏱ Hámsteres del tiempo (consumibles)", fr="⏱ Hamsters du temps (consommables)", ar="⏱ هامستر الوقت (استهلاكي)",
        de="⏱ Zeithamster (Verbrauch)", pt="⏱ Hamsters do tempo (consumíveis)", ru="⏱ Хомяки времени (расходники)",
        ja="⏱ とけいハムスター（消耗品）", th="⏱ แฮมสเตอร์นาฬิกา (ใช้แล้วหมด)", vi="⏱ Hamster đồng hồ (tiêu hao)",
        id="⏱ Hamster Waktu (habis pakai)", tw="⏱ 時間倉鼠（消耗品）",
    )),
    ("shopNote", [], dict(
        ko="1개 = 랜덤 매칭 1판. 적용해 두면 매칭될 때 1개를 쓰고 상대 턴이 짧아져요.\n장착 캐릭터와 따로라서 캐릭터 효과도 같이 나와요 (한 번에 1개만 적용)",
        en="1 = one random match. Apply one and it's used when a match starts, shortening your rival's turn.\nIt's separate from your character, so your character's effect still works (one applied at a time)",
        zh="1 个 = 1 局随机匹配。使用后，匹配成功时消耗 1 个，对手回合变短。\n与装备的角色分开，角色效果也会一起生效（一次只能使用 1 种）",
        hi="1 = एक रैंडम मैच। लागू करने पर मैच शुरू होते ही 1 खर्च होगा और विरोधी की बारी छोटी होगी।\nयह आपके किरदार से अलग है, इसलिए किरदार का असर भी चलता है (एक बार में 1 ही)",
        es="1 = una partida aleatoria. Aplícalo y se gasta uno al empezar la partida: el turno rival se acorta.\nVa aparte de tu personaje, así que su efecto también funciona (solo uno aplicado a la vez)",
        fr="1 = un match aléatoire. Active-le : un est utilisé au début du match et le tour adverse raccourcit.\nIl est séparé de ton perso, donc l’effet de ton perso marche aussi (un seul activé à la fois)",
        ar="1 = مباراة عشوائية واحدة. فعّله ليُستخدم واحد عند بدء المباراة ويقصر دور خصمك.\nمنفصل عن شخصيتك، لذا يعمل تأثير شخصيتك أيضًا (واحد مفعّل في كل مرة)",
        de="1 = ein Zufallsmatch. Aktiviert wird beim Matchstart einer verbraucht und der Gegnerzug wird kürzer.\nGetrennt von deiner Figur – ihr Effekt wirkt also weiter (immer nur einer aktiv)",
        pt="1 = uma partida aleatória. Aplique e um é usado ao começar a partida, encurtando o turno do rival.\nÉ separado do seu personagem, então o efeito dele também funciona (só um aplicado por vez)",
        ru="1 шт. = один случайный матч. Примените — при старте матча тратится 1 и ход соперника короче.\nОтдельно от персонажа, поэтому его эффект тоже работает (применён только один)",
        ja="1個 = ランダムマッチ1回。セットしておくとマッチ開始時に1個使い、相手のターンが短くなります。\n装備キャラとは別なので、キャラの効果もいっしょに出ます（セットは1つだけ）",
        th="1 ตัว = 1 แมตช์สุ่ม ใช้งานไว้แล้วจะใช้ 1 ตัวตอนเริ่มแมตช์ ตาคู่แข่งจะสั้นลง\nแยกจากตัวละครที่ใส่ จึงได้เอฟเฟกต์ตัวละครด้วย (ใช้งานได้ทีละ 1 ตัว)",
        vi="1 = một trận ngẫu nhiên. Áp dụng rồi, khi bắt đầu trận sẽ dùng 1 và lượt đối thủ ngắn lại.\nTách riêng với nhân vật nên hiệu ứng nhân vật vẫn có (mỗi lần chỉ áp dụng 1)",
        id="1 = satu Match Acak. Terapkan, lalu 1 dipakai saat match dimulai dan giliran lawan jadi lebih singkat.\nTerpisah dari karaktermu, jadi efek karakter tetap jalan (hanya 1 yang aktif)",
        tw="1 個 = 1 局隨機配對。使用後，配對成功時消耗 1 個，對手回合變短。\n與裝備的角色分開，角色效果也會一起生效（一次只能使用 1 種）",
    )),
    ("pickerTitle", [], dict(
        ko="⏱ 시계 햄스터 (1개만 적용)", en="⏱ Time Hamster (apply one)", zh="⏱ 时间仓鼠（只能使用 1 种）", hi="⏱ टाइम हैम्स्टर (एक लागू करें)",
        es="⏱ Hámster del tiempo (aplica uno)", fr="⏱ Hamster du temps (un seul)", ar="⏱ هامستر الوقت (فعّل واحدًا)",
        de="⏱ Zeithamster (einen aktivieren)", pt="⏱ Hamster do tempo (aplique um)", ru="⏱ Хомяк времени (только один)",
        ja="⏱ とけいハムスター（1つだけセット）", th="⏱ แฮมสเตอร์นาฬิกา (ใช้ได้ 1 ตัว)", vi="⏱ Hamster đồng hồ (áp dụng 1)",
        id="⏱ Hamster Waktu (terapkan 1)", tw="⏱ 時間倉鼠（只能使用 1 種）",
    )),
    ("pickerHint", [], dict(
        ko="캐릭터 효과와 같이 써요 · 다시 누르면 해제", en="Works with your character's effect · tap again to remove",
        zh="与角色效果一起生效 · 再点一下取消", hi="किरदार के असर के साथ चलता है · हटाने के लिए फिर दबाएँ",
        es="Funciona junto al efecto de tu personaje · toca otra vez para quitar", fr="Marche avec l’effet de ton perso · touche encore pour retirer",
        ar="يعمل مع تأثير شخصيتك · اضغط مرة أخرى للإلغاء", de="Wirkt zusammen mit deiner Figur · nochmal tippen zum Entfernen",
        pt="Funciona com o efeito do seu personagem · toque de novo para remover", ru="Работает вместе с эффектом персонажа · нажмите ещё раз, чтобы убрать",
        ja="キャラの効果といっしょに使えます · もう一度タップで解除", th="ใช้คู่กับเอฟเฟกต์ตัวละคร · แตะอีกครั้งเพื่อยกเลิก",
        vi="Dùng cùng hiệu ứng nhân vật · chạm lần nữa để bỏ", id="Bisa bersama efek karakter · ketuk lagi untuk melepas",
        tw="與角色效果一起生效 · 再點一下取消",
    )),
    ("lobbyBadge", [("name",) + S, ("n",) + I], dict(
        ko="⏱ {name} 적용 중 · {n}개", en="⏱ {name} applied · ×{n}", zh="⏱ {name} 使用中 · {n} 个", hi="⏱ {name} लागू · ×{n}",
        es="⏱ {name} aplicado · ×{n}", fr="⏱ {name} activé · ×{n}", ar="⏱ {name} مُفعَّل · ×{n}", de="⏱ {name} aktiv · ×{n}",
        pt="⏱ {name} aplicado · ×{n}", ru="⏱ {name} применён · ×{n}", ja="⏱ {name} セット中 · {n}個", th="⏱ {name} ใช้งานอยู่ · ×{n}",
        vi="⏱ {name} đang áp dụng · ×{n}", id="⏱ {name} aktif · ×{n}", tw="⏱ {name} 使用中 · {n} 個",
    )),
    ("appliedToast", [("name",) + S], dict(
        ko="⏱ {name} 적용! 다음 랜덤 매칭에서 1개 써요", en="⏱ {name} applied! One is used in your next random match",
        zh="⏱ 已使用{name}！下一局随机匹配会消耗 1 个", hi="⏱ {name} लागू! अगले रैंडम मैच में 1 खर्च होगा",
        es="⏱ ¡{name} aplicado! Se gasta uno en tu próxima partida aleatoria", fr="⏱ {name} activé ! Un sera utilisé au prochain match aléatoire",
        ar="⏱ تم تفعيل {name}! يُستخدم واحد في مباراتك العشوائية التالية", de="⏱ {name} aktiv! Einer wird im nächsten Zufallsmatch verbraucht",
        pt="⏱ {name} aplicado! Um será usado na próxima partida aleatória", ru="⏱ {name} применён! Один потратится в следующем случайном матче",
        ja="⏱ {name}をセット！次のランダムマッチで1個使います", th="⏱ ใช้งาน {name} แล้ว! จะใช้ 1 ตัวในแมตช์สุ่มถัดไป",
        vi="⏱ Đã áp dụng {name}! Trận ngẫu nhiên tới sẽ dùng 1", id="⏱ {name} aktif! 1 dipakai di Match Acak berikutnya",
        tw="⏱ 已使用{name}！下一局隨機配對會消耗 1 個",
    )),
    ("removedToast", [], dict(
        ko="⏱ 시계 햄스터 적용을 해제했어요", en="⏱ Time Hamster removed", zh="⏱ 已取消使用时间仓鼠", hi="⏱ टाइम हैम्स्टर हटाया गया",
        es="⏱ Hámster del tiempo quitado", fr="⏱ Hamster du temps désactivé", ar="⏱ تم إلغاء تفعيل هامستر الوقت", de="⏱ Zeithamster deaktiviert",
        pt="⏱ Hamster do tempo removido", ru="⏱ Хомяк времени убран", ja="⏱ とけいハムスターのセットを解除しました", th="⏱ ยกเลิกใช้งานแฮมสเตอร์นาฬิกาแล้ว",
        vi="⏱ Đã bỏ áp dụng hamster đồng hồ", id="⏱ Hamster Waktu dilepas", tw="⏱ 已取消使用時間倉鼠",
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
    head = "// 자동 생성: tools/i18n/clock_text.py (직접 고치지 말고 거기서 고친 뒤 다시 만드세요)"
    kt = [head, "package com.bubble.game.ui", "", "import com.bubble.game.i18n.tr", "",
          "/** ⏱ 시계 햄스터 \"적용\" 문구 (장착 캐릭터와 따로 1개) */", "object ClockText {"]
    sw = [head, "", "/// ⏱ 시계 햄스터 \"적용\" 문구 (장착 캐릭터와 따로 1개)", "enum ClockText {"]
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
    open(os.path.join(ROOT, "app/src/main/java/com/bubble/game/ui/ClockText.kt"), "w").write("\n".join(kt) + "\n")
    open(os.path.join(ROOT, "ios/Bubble/ClockText.swift"), "w").write("\n".join(sw) + "\n")
    print("ok", len(T))


if __name__ == "__main__":
    main()
