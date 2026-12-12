#!/usr/bin/env python3
"""
🐾 로비 "내 캐릭터" 설명 팝업 문구 (15개 언어).
로비 캐릭터를 누르면 설명 팝업 → [캐릭터 바꾸기]로 고르기 창.
한 곳에 적어 두고 Android(HeroText.kt)와 iOS(HeroText.swift)를 같이 만듭니다.
  python3 tools/i18n/hero_text.py
문구 안의 {이름}은 함수 인자로 바뀝니다.
"""
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANGS = ["ko", "en", "zh", "hi", "es", "fr", "ar", "de", "pt", "ru", "ja", "th", "vi", "id", "tw"]
I = ("Int", "Int")
S = ("String", "String")

T = [
    ("title", [], dict(
        ko="🐾 내 캐릭터", en="🐾 My character", zh="🐾 我的角色", hi="🐾 मेरा किरदार", es="🐾 Mi personaje", fr="🐾 Mon perso",
        ar="🐾 شخصيتي", de="🐾 Meine Figur", pt="🐾 Meu personagem", ru="🐾 Мой персонаж", ja="🐾 わたしのキャラ",
        th="🐾 ตัวละครของฉัน", vi="🐾 Nhân vật của tôi", id="🐾 Karakterku", tw="🐾 我的角色",
    )),
    ("change", [], dict(
        ko="🐾 캐릭터 바꾸기", en="🐾 Change character", zh="🐾 更换角色", hi="🐾 किरदार बदलें", es="🐾 Cambiar personaje", fr="🐾 Changer de perso",
        ar="🐾 تغيير الشخصية", de="🐾 Figur wechseln", pt="🐾 Trocar personagem", ru="🐾 Сменить персонажа", ja="🐾 キャラを変える",
        th="🐾 เปลี่ยนตัวละคร", vi="🐾 Đổi nhân vật", id="🐾 Ganti karakter", tw="🐾 更換角色",
    )),
    ("equipped", [], dict(
        ko="✅ 장착 중", en="✅ Equipped", zh="✅ 已装备", hi="✅ लगाया हुआ", es="✅ Equipado", fr="✅ Équipé", ar="✅ مُجهَّز",
        de="✅ Ausgerüstet", pt="✅ Equipado", ru="✅ Надет", ja="✅ 装備中", th="✅ ใส่อยู่", vi="✅ Đang dùng", id="✅ Dipakai", tw="✅ 已裝備",
    )),
    ("basicName", [], dict(
        ko="🐹 기본 햄스터", en="🐹 Basic hamster", zh="🐹 基础仓鼠", hi="🐹 बेसिक हैम्स्टर", es="🐹 Hámster básico", fr="🐹 Hamster de base",
        ar="🐹 الهامستر الأساسي", de="🐹 Standard-Hamster", pt="🐹 Hamster básico", ru="🐹 Обычный хомяк", ja="🐹 ふつうのハムスター",
        th="🐹 แฮมสเตอร์พื้นฐาน", vi="🐹 Hamster cơ bản", id="🐹 Hamster dasar", tw="🐹 基礎倉鼠",
    )),
    ("basicDesc", [], dict(
        ko="기본 햄스터예요. 특별한 효과는 없어요.\n💰 상점에서 다른 캐릭터를 모아 보세요!",
        en="This is the basic hamster. It has no special effect.\nCollect other characters in the 💰 shop!",
        zh="这是基础仓鼠，没有特殊效果。\n去 💰 商店收集其他角色吧！",
        hi="यह बेसिक हैम्स्टर है। इसका कोई खास असर नहीं।\n💰 दुकान से दूसरे किरदार जुटाएँ!",
        es="Es el hámster básico. No tiene efecto especial.\n¡Consigue otros personajes en la 💰 tienda!",
        fr="C’est le hamster de base. Il n’a pas d’effet spécial.\nCollectionne d’autres persos dans la 💰 boutique !",
        ar="هذا هو الهامستر الأساسي، بلا تأثير خاص.\nاجمع شخصيات أخرى من 💰 المتجر!",
        de="Das ist der Standard-Hamster. Er hat keinen besonderen Effekt.\nSammle andere Figuren im 💰 Shop!",
        pt="Este é o hamster básico. Não tem efeito especial.\nColecione outros personagens na 💰 loja!",
        ru="Это обычный хомяк, без особых эффектов.\nСобирайте других персонажей в 💰 магазине!",
        ja="ふつうのハムスターです。特別な効果はありません。\n💰 ショップでほかのキャラを集めよう！",
        th="นี่คือแฮมสเตอร์พื้นฐาน ไม่มีเอฟเฟกต์พิเศษ\nสะสมตัวละครอื่นได้ใน 💰 ร้านค้า!",
        vi="Đây là hamster cơ bản, không có hiệu ứng đặc biệt.\nHãy sưu tầm nhân vật khác ở 💰 cửa hàng!",
        id="Ini hamster dasar, tanpa efek khusus.\nKumpulkan karakter lain di 💰 toko!",
        tw="這是基礎倉鼠，沒有特殊效果。\n去 💰 商店收集其他角色吧！",
    )),
    ("shop", [], dict(
        ko="🛒 상점 가기", en="🛒 Go to shop", zh="🛒 去商店", hi="🛒 दुकान जाएँ", es="🛒 Ir a la tienda", fr="🛒 Aller à la boutique",
        ar="🛒 إلى المتجر", de="🛒 Zum Shop", pt="🛒 Ir à loja", ru="🛒 В магазин", ja="🛒 ショップへ", th="🛒 ไปร้านค้า",
        vi="🛒 Tới cửa hàng", id="🛒 Ke toko", tw="🛒 去商店",
    )),
    ("close", [], dict(
        ko="닫기", en="Close", zh="关闭", hi="बंद करें", es="Cerrar", fr="Fermer", ar="إغلاق", de="Schließen", pt="Fechar",
        ru="Закрыть", ja="閉じる", th="ปิด", vi="Đóng", id="Tutup", tw="關閉",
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
    head = "// 자동 생성: tools/i18n/hero_text.py (직접 고치지 말고 거기서 고친 뒤 다시 만드세요)"
    kt = [head, "package com.bubble.game.ui", "", "import com.bubble.game.i18n.tr", "",
          "/** 🐾 로비 \"내 캐릭터\" 설명 팝업 문구 */", "object HeroText {"]
    sw = [head, "", "/// 🐾 로비 \"내 캐릭터\" 설명 팝업 문구", "enum HeroText {"]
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
    open(os.path.join(ROOT, "app/src/main/java/com/bubble/game/ui/HeroText.kt"), "w").write("\n".join(kt) + "\n")
    open(os.path.join(ROOT, "ios/Bubble/HeroText.swift"), "w").write("\n".join(sw) + "\n")
    print("ok", len(T))


if __name__ == "__main__":
    main()
