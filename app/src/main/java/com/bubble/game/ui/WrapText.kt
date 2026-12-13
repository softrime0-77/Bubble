package com.bubble.game.ui

import com.bubble.game.game.Shop
import com.bubble.game.i18n.tr

/** 🫧 뽁뽁이 문구 (상점·대전·도움말). 내 방울이 상대 공격에 펑 터질 때 자동으로 한 번 막아 줌 */
object WrapText {
    val name: String get() = tr(
        "뽁뽁이", "Bubble Wrap", zh = "泡泡膜", hi = "बबल रैप", es = "Plástico de burbujas", fr = "Papier bulle", ar = "غلاف الفقاعات",
        de = "Luftpolster", pt = "Plástico bolha", ru = "Пупырка", ja = "プチプチ", th = "บับเบิ้ลกันกระแทก", vi = "Xốp nổ", id = "Plastik Gelembung", tw = "泡泡膜",
    )

    val title: String get() = "🫧 $name"

    val desc: String get() = tr(
        "장착해 두면 모든 대전에 ${Shop.MAX_WRAPS_PER_GAME}개를 들고 가요.\n상대 공격에 내 방울이 펑 터질 때 자동으로 한 번 막아 줘요 · 막았을 때만 1개 소모",
        "Equip it to bring ${Shop.MAX_WRAPS_PER_GAME} into every battle.\nWhen an attack would pop your bubble, it blocks it once automatically · used only when it blocks",
        zh = "装备后每场对战带 ${Shop.MAX_WRAPS_PER_GAME} 个。\n对手的攻击要让你的泡泡破掉时，自动挡住一次 · 只有挡住时才消耗 1 个",
        hi = "लगाकर रखें तो हर मुकाबले में ${Shop.MAX_WRAPS_PER_GAME} साथ जाएगा।\nजब हमले से आपका बबल फटने वाला हो, यह अपने-आप एक बार रोक लेगा · सिर्फ़ रोकने पर 1 खर्च",
        es = "Equípalo para llevar ${Shop.MAX_WRAPS_PER_GAME} a cada batalla.\nSi un ataque fuera a reventar tu burbuja, lo bloquea una vez automáticamente · solo se gasta al bloquear",
        fr = "Équipe-le pour en emporter ${Shop.MAX_WRAPS_PER_GAME} dans chaque combat.\nQuand une attaque ferait éclater ta bulle, il la bloque une fois automatiquement · utilisé seulement s’il bloque",
        ar = "جهّزه لتأخذ ${Shop.MAX_WRAPS_PER_GAME} إلى كل مباراة.\nعندما يوشك هجوم على تفجير فقاعتك، يصدّه تلقائيًا مرة واحدة · يُستهلك فقط عندما يصدّ",
        de = "Ausrüsten, um in jedes Duell ${Shop.MAX_WRAPS_PER_GAME} mitzunehmen.\nWürde ein Angriff deine Blase platzen lassen, blockt es ihn einmal automatisch · wird nur beim Blocken verbraucht",
        pt = "Equipe para levar ${Shop.MAX_WRAPS_PER_GAME} a cada batalha.\nQuando um ataque fosse estourar sua bolha, ele bloqueia uma vez automaticamente · só é gasto quando bloqueia",
        ru = "Наденьте, чтобы брать ${Shop.MAX_WRAPS_PER_GAME} в каждый бой.\nКогда атака должна лопнуть ваш пузырь, пупырка один раз блокирует её сама · тратится, только когда блокирует",
        ja = "装備すると、すべての対戦に${Shop.MAX_WRAPS_PER_GAME}個持っていけます。\n相手の攻撃で自分のバブルが割れるとき、自動で1回防ぎます · 防いだときだけ1個消費",
        th = "สวมไว้แล้วจะพกไป ${Shop.MAX_WRAPS_PER_GAME} อันในทุกการแข่ง\nเมื่อการโจมตีจะทำให้ฟองของคุณแตก จะกันให้อัตโนมัติ 1 ครั้ง · ใช้ไปเฉพาะตอนที่กันได้",
        vi = "Trang bị để mang ${Shop.MAX_WRAPS_PER_GAME} cái vào mọi trận.\nKhi đòn tấn công sắp làm vỡ bong bóng của bạn, nó tự chặn 1 lần · chỉ mất khi chặn được",
        id = "Pasang untuk membawa ${Shop.MAX_WRAPS_PER_GAME} ke setiap laga.\nSaat serangan akan memecahkan gelembungmu, ia menahannya sekali otomatis · terpakai hanya saat menahan",
        tw = "裝備後每場對戰帶 ${Shop.MAX_WRAPS_PER_GAME} 個。\n對手的攻擊要讓你的泡泡破掉時，自動擋住一次 · 只有擋住時才消耗 1 個",
    )

    fun owned(n: Int): String = tr(
        "보유 ${n}개", "Owned: $n", zh = "拥有 $n 个", hi = "पास में: $n", es = "Tienes: $n", fr = "Possédés : $n", ar = "لديك: $n",
        de = "Im Besitz: $n", pt = "Você tem: $n", ru = "Есть: $n", ja = "所持 ${n}個", th = "มี $n", vi = "Có: $n", id = "Punya: $n", tw = "擁有 $n 個",
    )

    val equippedTag: String get() = tr(
        "  ·  🫧 장착 중", "  ·  🫧 Equipped", zh = "  ·  🫧 已装备", hi = "  ·  🫧 लगा है", es = "  ·  🫧 Equipado", fr = "  ·  🫧 Équipé", ar = "  ·  🫧 مُجهَّز",
        de = "  ·  🫧 Ausgerüstet", pt = "  ·  🫧 Equipado", ru = "  ·  🫧 Надето", ja = "  ·  🫧 装備中", th = "  ·  🫧 สวมอยู่", vi = "  ·  🫧 Đang trang bị", id = "  ·  🫧 Terpasang", tw = "  ·  🫧 已裝備",
    )

    val equip: String get() = tr(
        "장착", "Equip", zh = "装备", hi = "लगाएँ", es = "Equipar", fr = "Équiper", ar = "تجهيز",
        de = "Ausrüsten", pt = "Equipar", ru = "Надеть", ja = "装備する", th = "สวม", vi = "Trang bị", id = "Pasang", tw = "裝備",
    )

    val unequip: String get() = tr(
        "해제", "Unequip", zh = "卸下", hi = "हटाएँ", es = "Quitar", fr = "Retirer", ar = "إزالة",
        de = "Ablegen", pt = "Remover", ru = "Снять", ja = "外す", th = "ถอด", vi = "Gỡ", id = "Lepas", tw = "卸下",
    )

    val equippedToast: String get() = tr(
        "🫧 뽁뽁이 장착! 대전마다 1개를 들고 가요", "🫧 Bubble Wrap equipped! You'll bring 1 into each battle",
        zh = "🫧 已装备泡泡膜！每场对战带 1 个", hi = "🫧 बबल रैप लगा दिया! हर मुकाबले में 1 साथ जाएगा",
        es = "🫧 ¡Plástico de burbujas equipado! Llevarás 1 a cada batalla", fr = "🫧 Papier bulle équipé ! Tu en emporteras 1 par combat",
        ar = "🫧 تم تجهيز غلاف الفقاعات! ستأخذ واحدًا إلى كل مباراة", de = "🫧 Luftpolster ausgerüstet! 1 kommt in jedes Duell mit",
        pt = "🫧 Plástico bolha equipado! Você leva 1 a cada batalha", ru = "🫧 Пупырка надета! Возьмёте 1 в каждый бой",
        ja = "🫧 プチプチを装備！対戦ごとに1個持っていきます", th = "🫧 สวมบับเบิ้ลกันกระแทกแล้ว! จะพกไป 1 อันทุกการแข่ง",
        vi = "🫧 Đã trang bị Xốp nổ! Mỗi trận mang theo 1 cái", id = "🫧 Plastik Gelembung terpasang! Bawa 1 ke setiap laga", tw = "🫧 已裝備泡泡膜！每場對戰帶 1 個",
    )

    val removedToast: String get() = tr(
        "🫧 뽁뽁이를 뺐어요", "🫧 Bubble Wrap unequipped", zh = "🫧 已卸下泡泡膜", hi = "🫧 बबल रैप हटा दिया",
        es = "🫧 Plástico de burbujas quitado", fr = "🫧 Papier bulle retiré", ar = "🫧 تمت إزالة غلاف الفقاعات", de = "🫧 Luftpolster abgelegt",
        pt = "🫧 Plástico bolha removido", ru = "🫧 Пупырка снята", ja = "🫧 プチプチを外しました", th = "🫧 ถอดบับเบิ้ลกันกระแทกแล้ว",
        vi = "🫧 Đã gỡ Xốp nổ", id = "🫧 Plastik Gelembung dilepas", tw = "🫧 已卸下泡泡膜",
    )

    /** 막았을 때 방울 위에 뜨는 글자 */
    val blockedPop: String get() = tr(
        "🫧 막았다!", "🫧 Blocked!", zh = "🫧 挡住了！", hi = "🫧 रोक लिया!", es = "🫧 ¡Bloqueado!", fr = "🫧 Bloqué !", ar = "🫧 تم الصد!",
        de = "🫧 Geblockt!", pt = "🫧 Bloqueado!", ru = "🫧 Блок!", ja = "🫧 ガード！", th = "🫧 กันได้!", vi = "🫧 Chặn rồi!", id = "🫧 Ditahan!", tw = "🫧 擋住了！",
    )

    /** 도움말 규칙 한 줄 */
    val rule: String get() = tr(
        "• 🫧 뽁뽁이(상점)를 장착하면 내 방울이 상대 공격에 펑 터질 때 한 번 막아 줘요. 모든 대전에 1개씩!\n",
        "• 🫧 Equip Bubble Wrap (shop) and it blocks one attack that would pop your bubble. 1 per battle, in every mode!\n",
        zh = "• 🫧 装备泡泡膜（商店）后，对手的攻击要让你的泡泡破掉时会挡住一次。所有对战每场 1 个！\n",
        hi = "• 🫧 बबल रैप (दुकान) लगाएँ तो आपका बबल फोड़ने वाला एक हमला रुक जाएगा। हर मुकाबले में 1!\n",
        es = "• 🫧 Equipa el plástico de burbujas (tienda) y bloqueará un ataque que reventaría tu burbuja. ¡1 por batalla, en todos los modos!\n",
        fr = "• 🫧 Équipe le papier bulle (boutique) : il bloque une attaque qui ferait éclater ta bulle. 1 par combat, dans tous les modes !\n",
        ar = "• 🫧 جهّز غلاف الفقاعات (المتجر) ليصدّ هجومًا واحدًا كان سيفجّر فقاعتك. واحد في كل مباراة، في كل الأنماط!\n",
        de = "• 🫧 Rüste Luftpolster (Shop) aus: Es blockt einen Angriff, der deine Blase platzen ließe. 1 pro Duell, in jedem Modus!\n",
        pt = "• 🫧 Equipe o plástico bolha (loja) e ele bloqueia um ataque que estouraria sua bolha. 1 por batalha, em todos os modos!\n",
        ru = "• 🫧 Наденьте пупырку (магазин) — она отразит одну атаку, которая лопнула бы ваш пузырь. По 1 на бой во всех режимах!\n",
        ja = "• 🫧 プチプチ（ショップ）を装備すると、自分のバブルが割れる攻撃を1回防ぎます。すべての対戦で1個ずつ！\n",
        th = "• 🫧 สวมบับเบิ้ลกันกระแทก (ร้านค้า) จะกันการโจมตีที่ทำให้ฟองแตกได้ 1 ครั้ง ทุกการแข่งครั้งละ 1 อัน!\n",
        vi = "• 🫧 Trang bị Xốp nổ (cửa hàng) để chặn 1 đòn sẽ làm vỡ bong bóng của bạn. Mỗi trận 1 cái, mọi chế độ!\n",
        id = "• 🫧 Pasang Plastik Gelembung (toko) untuk menahan 1 serangan yang akan memecahkan gelembungmu. 1 per laga, di semua mode!\n",
        tw = "• 🫧 裝備泡泡膜（商店）後，對手的攻擊要讓你的泡泡破掉時會擋住一次。所有對戰每場 1 個！\n",
    )

    /** 튜토리얼 규칙 한 줄 (부활물약처럼 상점에서 사는 소모품) */
    val tutorial: String get() = tr(
        "🫧 뽁뽁이: 💖 부활물약처럼 상점에서 사는 소모품이에요. 장착해 두면 내 방울이 상대 공격에 펑 터질 때 자동으로 한 번 막아 주고, 막았을 때만 1개 없어져요 (한 판 1개)",
        "🫧 Bubble Wrap: a consumable you buy in the shop, just like 💖 revive potions. Equip it and it automatically blocks one attack that would pop your bubble — one is used only when it blocks (1 per game)",
        zh = "🫧 泡泡膜：和 💖 复活药水一样，是在商店购买的消耗品。装备后，对手的攻击要让你的泡泡破掉时会自动挡住一次，只有挡住时才少 1 个（每局 1 个）",
        hi = "🫧 बबल रैप: 💖 रिवाइव पोशन की तरह दुकान से खरीदी जाने वाली खपत वस्तु। लगाकर रखें तो आपका बबल फोड़ने वाला एक हमला अपने-आप रोकेगा — सिर्फ़ रोकने पर 1 खर्च (हर गेम 1)",
        es = "🫧 Plástico de burbujas: un consumible que se compra en la tienda, igual que las 💖 pociones. Equípalo y bloquea solo un ataque que reventaría tu burbuja; solo se gasta al bloquear (1 por partida)",
        fr = "🫧 Papier bulle : un consommable qui s’achète en boutique, comme les 💖 potions. Équipe-le : il bloque tout seul une attaque qui ferait éclater ta bulle, et n’est utilisé que s’il bloque (1 par partie)",
        ar = "🫧 غلاف الفقاعات: عنصر استهلاكي يُشترى من المتجر مثل 💖 جرعات الإحياء. جهّزه ليصدّ تلقائيًا هجومًا واحدًا كان سيفجّر فقاعتك، ولا يُستهلك إلا عند الصد (واحد في كل مباراة)",
        de = "🫧 Luftpolster: ein Verbrauchsitem aus dem Shop, genau wie 💖 Wiederbelebungstränke. Ausgerüstet blockt es automatisch einen Angriff, der deine Blase platzen ließe – verbraucht wird es nur beim Blocken (1 pro Partie)",
        pt = "🫧 Plástico bolha: um consumível comprado na loja, assim como as 💖 poções. Equipe e ele bloqueia sozinho um ataque que estouraria sua bolha; só é gasto quando bloqueia (1 por partida)",
        ru = "🫧 Пупырка: расходный предмет из магазина, как и 💖 зелья оживления. Наденьте её — она сама отразит одну атаку, которая лопнула бы ваш пузырь; тратится только при защите (1 за партию)",
        ja = "🫧 プチプチ：💖 復活薬と同じく、ショップで買う消耗品。装備しておくと、自分のバブルが割れる攻撃を自動で1回防ぎ、防いだときだけ1個減るよ（1試合1個）",
        th = "🫧 บับเบิ้ลกันกระแทก: ไอเทมใช้แล้วหมดที่ซื้อในร้านค้า เหมือน 💖 ยาชุบชีวิต สวมไว้จะกันการโจมตีที่ทำให้ฟองแตกให้อัตโนมัติ 1 ครั้ง และจะหมดไป 1 อันเฉพาะตอนกันได้ (เกมละ 1)",
        vi = "🫧 Xốp nổ: vật phẩm tiêu hao mua ở cửa hàng, giống 💖 thuốc hồi sinh. Trang bị vào, nó tự chặn 1 đòn sẽ làm vỡ bong bóng của bạn — chỉ mất 1 cái khi chặn được (mỗi trận 1)",
        id = "🫧 Plastik Gelembung: item habis pakai yang dibeli di toko, sama seperti 💖 ramuan hidup. Pasang, dan ia otomatis menahan 1 serangan yang akan memecahkan gelembungmu — hanya terpakai saat menahan (1 per laga)",
        tw = "🫧 泡泡膜：和 💖 復活藥水一樣，是在商店購買的消耗品。裝備後，對手的攻擊要讓你的泡泡破掉時會自動擋住一次，只有擋住時才少 1 個（每局 1 個）",
    )

    /** 튜토리얼 상점 한 줄: 소모품 아이템은 상점에서 사야 함 */
    val tutorialShop: String get() = tr(
        "🧪 소모품 아이템: 💖 부활물약 · 🫧 뽁뽁이 · 🚀 ×3 부스터는 쓰면 1개씩 없어져요. 💰 상점에서 사야만 생겨요! (3·5·10개 묶음은 할인)",
        "🧪 Consumable items: 💖 revive potions · 🫧 bubble wrap · 🚀 x3 boosters are used up one at a time. You can only get them by buying in the 💰 shop! (3·5·10 bundles are discounted)",
        zh = "🧪 消耗品道具：💖 复活药水 · 🫧 泡泡膜 · 🚀 ×3 加成，用一次少一个，只能在 💰 商店购买！（3·5·10 个组合有折扣）",
        hi = "🧪 खपत वाले आइटम: 💖 रिवाइव पोशन · 🫧 बबल रैप · 🚀 ×3 बूस्टर इस्तेमाल पर एक-एक करके खत्म होते हैं। ये सिर्फ़ 💰 दुकान से खरीदकर मिलते हैं! (3·5·10 के बंडल पर छूट)",
        es = "🧪 Objetos consumibles: 💖 pociones · 🫧 plástico de burbujas · 🚀 potenciadores x3 se gastan de uno en uno. ¡Solo se consiguen comprándolos en la 💰 tienda! (packs de 3·5·10 con descuento)",
        fr = "🧪 Objets consommables : 💖 potions · 🫧 papier bulle · 🚀 boosters x3 s’utilisent un par un. On ne les obtient qu’en les achetant en 💰 boutique ! (lots de 3·5·10 en promo)",
        ar = "🧪 عناصر استهلاكية: 💖 جرعات الإحياء · 🫧 غلاف الفقاعات · 🚀 المضاعِفات ×3 تُستهلك واحدًا تلو الآخر. لا تحصل عليها إلا بشرائها من 💰 المتجر! (حزم 3·5·10 بخصم)",
        de = "🧪 Verbrauchsitems: 💖 Wiederbelebungstränke · 🫧 Luftpolster · 🚀 x3-Booster werden einzeln verbraucht. Du bekommst sie nur durch Kauf im 💰 Shop! (3er·5er·10er-Pakete mit Rabatt)",
        pt = "🧪 Itens consumíveis: 💖 poções · 🫧 plástico bolha · 🚀 boosters x3 são gastos um a um. Só dá para conseguir comprando na 💰 loja! (pacotes de 3·5·10 com desconto)",
        ru = "🧪 Расходные предметы: 💖 зелья · 🫧 пупырка · 🚀 бустеры x3 тратятся по одному. Получить их можно только покупкой в 💰 магазине! (наборы 3·5·10 со скидкой)",
        ja = "🧪 消耗品アイテム：💖 復活薬 · 🫧 プチプチ · 🚀 ×3ブースターは使うと1個ずつ減るよ。💰 ショップで買わないと手に入らない！（3·5·10個セットは割引）",
        th = "🧪 ไอเทมใช้แล้วหมด: 💖 ยาชุบชีวิต · 🫧 บับเบิ้ลกันกระแทก · 🚀 บูสเตอร์ x3 ใช้แล้วหมดทีละ 1 ต้องซื้อใน 💰 ร้านค้าเท่านั้น! (แพ็ก 3·5·10 ลดราคา)",
        vi = "🧪 Vật phẩm tiêu hao: 💖 thuốc hồi sinh · 🫧 xốp nổ · 🚀 booster x3 dùng là mất từng cái. Chỉ có được khi mua ở 💰 cửa hàng! (gói 3·5·10 được giảm giá)",
        id = "🧪 Item habis pakai: 💖 ramuan hidup · 🫧 plastik gelembung · 🚀 booster x3 berkurang satu tiap dipakai. Hanya bisa didapat dengan membeli di 💰 toko! (paket 3·5·10 lebih hemat)",
        tw = "🧪 消耗品道具：💖 復活藥水 · 🫧 泡泡膜 · 🚀 ×3 加成，用一次少一個，只能在 💰 商店購買！（3·5·10 個組合有折扣）",
    )
}
