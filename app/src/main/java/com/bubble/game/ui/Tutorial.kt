package com.bubble.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bubble.game.analytics.Track
import com.bubble.game.game.Animal
import com.bubble.game.game.Board
import com.bubble.game.game.Move
import com.bubble.game.game.Side
import com.bubble.game.i18n.tr

/**
 * 🎓 첫 접속 튜토리얼: 정해진 판에서 손가락 안내를 따라 5수를 둬요. 내가 두면 상대(연습 친구)도 정해진 수로 공격해요.
 * 1) 공격하면 더해져요 → (상대도 공격) 2) 커진 방울로 펑 → (상대가 내 방울을 펑) 3) ✂️ 분할 → (또 펑)
 * 4) 💖 부활물약 → (또 펑) 5) 마지막 1마리로 상대 4를 펑 = 승리
 * 끝나면 대전 방법(랜덤·친구·AI) · 랭킹 · 상점 캐릭터 안내 후 보상(💰 +20 · 💖 +1, 서버가 계정당 한 번).
 */
object TutorialScript {
    val board = Board(cat = listOf(1, 2), ham = listOf(1, 4), catRevives = 1)
    /** 내가 둘 수 (손가락 안내) */
    val moves: List<Move> = listOf(
        Move.Add(1, true, 0),   // 2로 상대 1 공격 → 3
        Move.Add(0, true, 0),   // (상대 공격으로 4가 된) 4로 상대 3 공격 → 7 펑!
        Move.Split(1),          // 내 1번이 터짐 → 남은 2를 1 + 1로 분할
        Move.Revive(0),         // 또 터짐 → 💖 부활물약으로 1마리 살리기
        Move.Add(0, true, 1),   // 1로 상대 4 공격 → 5 펑! 승리
    )
    /** 내 수 다음에 상대가 두는 수 (null이면 안 둠) */
    val replies: List<Move?> = listOf(
        Move.Add(0, true, 0),   // 상대 3으로 내 1 공격 → 4
        Move.Add(1, true, 0),   // 상대 4로 내 4 공격 → 펑
        Move.Add(1, true, 0),   // 상대 4로 내 1 공격 → 펑
        Move.Add(1, true, 1),   // 상대 4로 내 1 공격 → 펑
        null,
    )
    const val COINS = 20

    /** 이 단계에서 💖 부활 버튼을 보여 줄지 (다른 단계에선 헷갈리지 않게 숨김) */
    fun allowsRevive(step: Int?): Boolean = step == null || moves.getOrNull(step) is Move.Revive

    /** 단계별 안내 문구: (방울 고르기 전, 고른 뒤) */
    fun text(step: Int, selected: Boolean): String = when (step) {
        0 -> if (!selected) tr("👆 내 방울(2마리)을 콕 눌러 골라요", "👆 Tap your bubble with 2 to pick it", ja = "👆 自分のバブル(2匹)をタップして選ぼう", zh = "👆 点一下自己的泡泡（2只）选中它", th = "👆 แตะฟองของคุณที่มี 2 เพื่อเลือก", vi = "👆 Chạm bong bóng có 2 của bạn để chọn", id = "👆 Ketuk gelembungmu yang berisi 2", hi = "👆 चुनने के लिए 2 वाले अपने बबल को दबाएँ", ar = "👆 اضغط على فقاعتك التي فيها 2 لاختيارها", es = "👆 Toca tu burbuja con 2 para elegirla", fr = "👆 Touche ta bulle à 2 pour la choisir", de = "👆 Tippe auf deine Blase mit 2, um sie zu wählen", pt = "👆 Toque na sua bolha com 2 para escolhê-la", ru = "👆 Нажмите на свой пузырь с 2, чтобы выбрать его", tw = "👆 點一下自己的泡泡（2隻）選中它")
        else tr("👆 이제 상대 방울을 콕! 내 방울 수만큼 더해져요 (1+2=3)", "👆 Now tap a rival bubble! Your count gets added (1+2=3)", ja = "👆 相手のバブルをタップ！数が足されるよ (1+2=3)", zh = "👆 点对手的泡泡！会加上你的数量（1+2=3）", th = "👆 แตะฟองคู่แข่งเลย! จำนวนของคุณจะถูกบวกเข้าไป (1+2=3)", vi = "👆 Giờ chạm bong bóng đối thủ! Số của bạn được cộng vào (1+2=3)", id = "👆 Sekarang ketuk gelembung lawan! Jumlahmu ditambahkan (1+2=3)", hi = "👆 अब विरोधी के बबल को दबाएँ! आपकी गिनती जुड़ जाएगी (1+2=3)", ar = "👆 الآن اضغط على فقاعة الخصم! يُضاف عددك إليها (1+2=3)", es = "👆 ¡Ahora toca una burbuja rival! Se le suma tu número (1+2=3)", fr = "👆 Touche maintenant une bulle adverse ! Ton nombre s’y ajoute (1+2=3)", de = "👆 Tippe jetzt auf eine gegnerische Blase! Deine Zahl wird addiert (1+2=3)", pt = "👆 Agora toque numa bolha do rival! Seu número é somado (1+2=3)", ru = "👆 Теперь нажмите на пузырь соперника! Ваше число прибавится (1+2=3)", tw = "👆 點對手的泡泡！會加上你的數量（1+2=3）")
        1 -> if (!selected) tr("😮 상대도 공격했어요! 내 방울이 1+3=4로 커졌어요.\n👆 4마리 방울을 골라요", "😮 They attacked back! Your bubble grew to 1+3=4.\n👆 Pick your bubble with 4", ja = "😮 相手も攻撃してきた！自分のバブルが1+3=4に。\n👆 4匹のバブルを選んで", zh = "😮 对手也攻击了！你的泡泡变成 1+3=4。\n👆 选4只的泡泡", th = "😮 เขาโจมตีกลับ! ฟองของคุณกลายเป็น 1+3=4\n👆 เลือกฟองของคุณที่มี 4", vi = "😮 Họ đánh trả! Bong bóng của bạn thành 1+3=4.\n👆 Chọn bong bóng có 4 của bạn", id = "😮 Lawan balas menyerang! Gelembungmu jadi 1+3=4.\n👆 Pilih gelembungmu yang berisi 4", hi = "😮 उन्होंने पलटवार किया! आपका बबल 1+3=4 हो गया।\n👆 4 वाला अपना बबल चुनें", ar = "😮 ردّ الهجوم! صارت فقاعتك 1+3=4.\n👆 اختر فقاعتك التي فيها 4", es = "😮 ¡Contraatacaron! Tu burbuja creció a 1+3=4.\n👆 Elige tu burbuja con 4", fr = "😮 Contre-attaque ! Ta bulle passe à 1+3=4.\n👆 Choisis ta bulle à 4", de = "😮 Gegenangriff! Deine Blase ist jetzt 1+3=4.\n👆 Wähle deine Blase mit 4", pt = "😮 Contra-ataque! Sua bolha cresceu para 1+3=4.\n👆 Escolha sua bolha com 4", ru = "😮 Ответный удар! Ваш пузырь вырос до 1+3=4.\n👆 Выберите свой пузырь с 4", tw = "😮 對手也攻擊了！你的泡泡變成 1+3=4。\n👆 選4隻的泡泡")
        else tr("👆 상대 3마리 방울을 콕! 3+4=7, 5 이상이면 💥 펑!", "👆 Tap their bubble with 3! 3+4=7, 5 or more = 💥 POP!", ja = "👆 相手の3匹のバブルをタップ！3+4=7、5以上で💥パン！", zh = "👆 点对手3只的泡泡！3+4=7，达到5就💥砰！", th = "👆 แตะฟองเขาที่มี 3! 3+4=7 ตั้งแต่ 5 ขึ้นไป = 💥 ป๊อป!", vi = "👆 Chạm bong bóng có 3 của họ! 3+4=7, từ 5 trở lên = 💥 BỤP!", id = "👆 Ketuk gelembung lawan berisi 3! 3+4=7, 5 atau lebih = 💥 POP!", hi = "👆 उनके 3 वाले बबल को दबाएँ! 3+4=7, 5 या ज़्यादा = 💥 फट!", ar = "👆 اضغط على فقاعتهم التي فيها 3! 3+4=7، و5 أو أكثر = 💥 انفجار!", es = "👆 ¡Toca su burbuja con 3! 3+4=7, 5 o más = 💥 ¡PUM!", fr = "👆 Touche sa bulle à 3 ! 3+4=7, 5 ou plus = 💥 POP !", de = "👆 Tippe auf ihre Blase mit 3! 3+4=7, ab 5 = 💥 PLOPP!", pt = "👆 Toque na bolha dele com 3! 3+4=7, 5 ou mais = 💥 POP!", ru = "👆 Нажмите на его пузырь с 3! 3+4=7, 5 и больше = 💥 ХЛОП!", tw = "👆 點對手3隻的泡泡！3+4=7，達到5就💥砰！")
        2 -> if (!selected) tr("💥 앗, 상대가 내 방울을 터뜨렸어요!\n👆 남은 2마리 방울을 골라요", "💥 Oops, they popped your bubble!\n👆 Pick your remaining bubble with 2", ja = "💥 あっ、自分のバブルが割られた！\n👆 残った2匹のバブルを選んで", zh = "💥 哎呀，你的泡泡被打爆了！\n👆 选剩下的2只泡泡", th = "💥 แย่แล้ว เขาทำฟองคุณแตก!\n👆 เลือกฟองที่เหลือของคุณที่มี 2", vi = "💥 Ôi, họ làm vỡ bong bóng của bạn!\n👆 Chọn bong bóng còn lại có 2", id = "💥 Waduh, gelembungmu dipecahkan!\n👆 Pilih gelembungmu yang tersisa berisi 2", hi = "💥 अरे, उन्होंने आपका बबल फोड़ दिया!\n👆 2 वाला बचा हुआ बबल चुनें", ar = "💥 أوه، فجّروا فقاعتك!\n👆 اختر فقاعتك المتبقية التي فيها 2", es = "💥 ¡Uy, reventaron tu burbuja!\n👆 Elige tu burbuja restante con 2", fr = "💥 Oups, ta bulle a éclaté !\n👆 Choisis ta bulle restante à 2", de = "💥 Hoppla, deine Blase ist geplatzt!\n👆 Wähle deine übrige Blase mit 2", pt = "💥 Ops, estouraram sua bolha!\n👆 Escolha a bolha que sobrou, com 2", ru = "💥 Ой, ваш пузырь лопнул!\n👆 Выберите оставшийся пузырь с 2", tw = "💥 哎呀，你的泡泡被打爆了！\n👆 選剩下的2隻泡泡")
        else tr("✂️ 분할은 남은 방울이 짝수(2·4마리)이고 다른 방울이 비었을 때만 돼요. 한 판에 ${com.bubble.game.game.GameLogic.MAX_SPLITS}번까지!\n👆 아래 ✂️ 분할하기 버튼을 눌러요", "✂️ You can split only when the bubble is even (2 or 4) and the other is empty. Up to ${com.bubble.game.game.GameLogic.MAX_SPLITS} per game!\n👆 Tap the ✂️ Split button below", ja = "✂️ 分割できるのは残りが偶数(2·4匹)で、もう片方が空の時だけ。1試合${com.bubble.game.game.GameLogic.MAX_SPLITS}回まで！\n👆 下の✂️分割ボタンをタップ", zh = "✂️ 只有剩下的泡泡是偶数（2或4只）且另一个为空时才能分裂，每局最多${com.bubble.game.game.GameLogic.MAX_SPLITS}次！\n👆 点下面的 ✂️ 分裂按钮", th = "✂️ แยกได้เฉพาะตอนฟองเป็นจำนวนคู่ (2 หรือ 4) และอีกฟองว่าง สูงสุด ${com.bubble.game.game.GameLogic.MAX_SPLITS} ครั้งต่อเกม!\n👆 แตะปุ่ม ✂️ แยก ด้านล่าง", vi = "✂️ Chỉ chia được khi bong bóng là số chẵn (2 hoặc 4) và cái kia trống. Tối đa ${com.bubble.game.game.GameLogic.MAX_SPLITS} lần mỗi trận!\n👆 Nhấn nút ✂️ Chia bên dưới", id = "✂️ Belah hanya bisa saat gelembung genap (2 atau 4) dan yang lain kosong. Maks ${com.bubble.game.game.GameLogic.MAX_SPLITS} per laga!\n👆 Ketuk tombol ✂️ Belah di bawah", hi = "✂️ बाँट तभी सकते हैं जब बबल सम (2 या 4) हो और दूसरा खाली हो। हर गेम में अधिकतम ${com.bubble.game.game.GameLogic.MAX_SPLITS}!\n👆 नीचे ✂️ बाँटें बटन दबाएँ", ar = "✂️ يمكنك التقسيم فقط عندما تكون الفقاعة زوجية (2 أو 4) والأخرى فارغة. حتى ${com.bubble.game.game.GameLogic.MAX_SPLITS} في كل مباراة!\n👆 اضغط زر ✂️ تقسيم بالأسفل", es = "✂️ Solo puedes dividir si la burbuja es par (2 o 4) y la otra está vacía. ¡Hasta ${com.bubble.game.game.GameLogic.MAX_SPLITS} por partida!\n👆 Toca el botón ✂️ Dividir de abajo", fr = "✂️ Tu ne peux diviser que si la bulle est paire (2 ou 4) et l’autre vide. Jusqu’à ${com.bubble.game.game.GameLogic.MAX_SPLITS} par partie !\n👆 Touche le bouton ✂️ Diviser en bas", de = "✂️ Teilen geht nur, wenn die Blase gerade ist (2 oder 4) und die andere leer. Bis zu ${com.bubble.game.game.GameLogic.MAX_SPLITS} pro Spiel!\n👆 Tippe unten auf ✂️ Teilen", pt = "✂️ Só dá para dividir se a bolha for par (2 ou 4) e a outra estiver vazia. Até ${com.bubble.game.game.GameLogic.MAX_SPLITS} por partida!\n👆 Toque no botão ✂️ Dividir abaixo", ru = "✂️ Делить можно, только если в пузыре чётное число (2 или 4), а другой пуст. До ${com.bubble.game.game.GameLogic.MAX_SPLITS} за игру!\n👆 Нажмите кнопку ✂️ Разделить внизу", tw = "✂️ 只有剩下的泡泡是偶數（2或4隻）且另一個為空時才能分裂，每局最多${com.bubble.game.game.GameLogic.MAX_SPLITS}次！\n👆 點下面的 ✂️ 分裂按鈕")
        3 -> tr("😱 또 터졌어요! 💖 부활물약이면 터진 방울을 1마리로 살려요.\n물약은 상점에서 사는 소모품이라 쓰면 1개 없어져요 (지금은 연습용!)\n👆 아래 💖 버튼을 눌러요", "😱 Popped again! A 💖 revive potion brings it back with 1.\nPotions are consumables bought in the shop, used up when you drink one (this one is for practice!)\n👆 Tap the 💖 button below", ja = "😱 また割られた！💖 復活薬で1匹に戻せるよ。\n復活薬はショップで買う消耗品で、使うと1個なくなるよ（今は練習用！）\n👆 下の💖ボタンをタップ", zh = "😱 又被打爆了！💖 复活药水能让它以1只复活。\n药水是在商店购买的消耗品，用一次少一个（这次是练习用的！）\n👆 点下面的 💖 按钮", th = "😱 แตกอีกแล้ว! 💖 ยาชุบชีวิตทำให้กลับมาพร้อม 1\nยาเป็นของใช้แล้วหมดที่ซื้อในร้านค้า ดื่มแล้วหมด (ขวดนี้ไว้ฝึก!)\n👆 แตะปุ่ม 💖 ด้านล่าง", vi = "😱 Lại vỡ rồi! 💖 Thuốc hồi sinh đưa nó trở lại với 1.\nThuốc là vật phẩm tiêu hao mua ở cửa hàng, dùng là hết (chai này để tập!)\n👆 Nhấn nút 💖 bên dưới", id = "😱 Pecah lagi! 💖 Ramuan hidup mengembalikannya dengan 1.\nRamuan dibeli di toko dan habis saat diminum (yang ini untuk latihan!)\n👆 Ketuk tombol 💖 di bawah", hi = "😱 फिर फट गया! 💖 रिवाइव पोशन उसे 1 के साथ वापस लाता है।\nपोशन दुकान से खरीदी जाने वाली उपभोग्य चीज़ है, पीने पर खत्म होती है (यह वाली अभ्यास के लिए है!)\n👆 नीचे 💖 बटन दबाएँ", ar = "😱 انفجرت مرة أخرى! 💖 جرعة الإحياء تعيدها بـ 1.\nالجرعات مواد استهلاكية تُشترى من المتجر وتنفد عند شربها (هذه للتدريب!)\n👆 اضغط زر 💖 بالأسفل", es = "😱 ¡Reventó otra vez! Una 💖 poción de revivir la trae de vuelta con 1.\nLas pociones son consumibles de la tienda y se gastan al usarlas (¡esta es de práctica!)\n👆 Toca el botón 💖 de abajo", fr = "😱 Encore éclatée ! Une 💖 potion de résurrection la ramène avec 1.\nLes potions sont des consommables de la boutique, utilisées une fois bues (celle-ci est pour l’entraînement !)\n👆 Touche le bouton 💖 en bas", de = "😱 Schon wieder geplatzt! Ein 💖 Wiederbelebungstrank holt sie mit 1 zurück.\nTränke sind Verbrauchsgegenstände aus dem Shop und weg, sobald du einen trinkst (der hier ist zum Üben!)\n👆 Tippe unten auf 💖", pt = "😱 Estourou de novo! Uma 💖 poção de reviver traz a bolha de volta com 1.\nPoções são consumíveis da loja e acabam ao usar (esta é de treino!)\n👆 Toque no botão 💖 abaixo", ru = "😱 Снова лопнул! 💖 Зелье оживления вернёт его с 1.\nЗелья — расходники из магазина, тратятся при использовании (это — тренировочное!)\n👆 Нажмите кнопку 💖 внизу", tw = "😱 又被打爆了！💖 復活藥水能讓它以1隻復活。\n藥水是在商店購買的消耗品，用一次少一個（這次是練習用的！）\n👆 點下面的 💖 按鈕")
        4 -> if (!selected) tr("😤 또 터졌지만 괜찮아요! 상대도 4마리 하나뿐.\n👆 남은 1마리 방울을 골라요", "😤 Popped again, but it's fine! They only have one bubble of 4.\n👆 Pick your bubble with 1", ja = "😤 また割られたけど大丈夫！相手も4匹のバブル1つだけ。\n👆 残った1匹のバブルを選んで", zh = "😤 又被打爆了，没关系！对手也只剩一个4只的泡泡。\n👆 选剩下的1只泡泡", th = "😤 แตกอีกแล้ว แต่ไม่เป็นไร! เขาเหลือฟองเดียวที่มี 4\n👆 เลือกฟองของคุณที่มี 1", vi = "😤 Lại vỡ, nhưng không sao! Họ chỉ còn một bong bóng có 4.\n👆 Chọn bong bóng có 1 của bạn", id = "😤 Pecah lagi, tapi tak apa! Lawan cuma punya satu gelembung berisi 4.\n👆 Pilih gelembungmu yang berisi 1", hi = "😤 फिर फट गया, पर कोई बात नहीं! उनके पास 4 वाला सिर्फ़ एक बबल है।\n👆 1 वाला अपना बबल चुनें", ar = "😤 انفجرت مجددًا، لكن لا بأس! لديهم فقاعة واحدة فيها 4 فقط.\n👆 اختر فقاعتك التي فيها 1", es = "😤 ¡Reventó otra vez, pero tranquilo! Solo tienen una burbuja de 4.\n👆 Elige tu burbuja con 1", fr = "😤 Encore éclatée, mais pas de souci ! Il n’a qu’une bulle à 4.\n👆 Choisis ta bulle à 1", de = "😤 Wieder geplatzt, aber kein Problem! Sie haben nur eine Blase mit 4.\n👆 Wähle deine Blase mit 1", pt = "😤 Estourou de novo, mas tudo bem! Ele só tem uma bolha de 4.\n👆 Escolha sua bolha com 1", ru = "😤 Снова лопнул, но не страшно! У него только один пузырь с 4.\n👆 Выберите свой пузырь с 1", tw = "😤 又被打爆了，沒關係！對手也只剩一個4隻的泡泡。\n👆 選剩下的1隻泡泡")
        else tr("👆 상대 4마리 방울을 콕! 4+1=5 💥 펑! 다 터뜨리면 승리!", "👆 Tap their bubble with 4! 4+1=5 💥 POP! Pop them all to win!", ja = "👆 相手の4匹のバブルをタップ！4+1=5 💥パン！全部割れば勝ち！", zh = "👆 点对手4只的泡泡！4+1=5 💥砰！全部打爆就赢了！", th = "👆 แตะฟองเขาที่มี 4! 4+1=5 💥 ป๊อป! ทำแตกหมดเพื่อชนะ!", vi = "👆 Chạm bong bóng có 4 của họ! 4+1=5 💥 BỤP! Làm vỡ hết để thắng!", id = "👆 Ketuk gelembung lawan berisi 4! 4+1=5 💥 POP! Pecahkan semua untuk menang!", hi = "👆 उनके 4 वाले बबल को दबाएँ! 4+1=5 💥 फट! सबको फोड़ो और जीतो!", ar = "👆 اضغط على فقاعتهم التي فيها 4! 4+1=5 💥 انفجار! فجّرها كلها لتفوز!", es = "👆 ¡Toca su burbuja con 4! 4+1=5 💥 ¡PUM! ¡Revienta todas para ganar!", fr = "👆 Touche sa bulle à 4 ! 4+1=5 💥 POP ! Éclate-les toutes pour gagner !", de = "👆 Tippe auf ihre Blase mit 4! 4+1=5 💥 PLOPP! Lass alle platzen, um zu gewinnen!", pt = "👆 Toque na bolha dele com 4! 4+1=5 💥 POP! Estoure todas para vencer!", ru = "👆 Нажмите на его пузырь с 4! 4+1=5 💥 ХЛОП! Лопните все, чтобы победить!", tw = "👆 點對手4隻的泡泡！4+1=5 💥砰！全部打爆就贏了！")
        else -> ""
    }

    /** 첫 단계: 💬로 👋 인사하기 */
    fun greetText(): String = tr("👋 대전 시작! 먼저 상대에게 인사해 볼까요?\n👆 오른쪽 위 💬 버튼을 누르고 👋 안녕!을 골라요", "👋 The battle begins! Say hi to your opponent first.\n👆 Tap 💬 at the top right and pick 👋 Hi!", ja = "👋 対戦スタート！まず相手にあいさつしよう\n👆 右上の💬をタップして👋やあ！を選んでね", zh = "👋 对战开始！先和对手打个招呼吧\n👆 点右上角的 💬，选 👋 你好！", th = "👋 เริ่มแข่งแล้ว! ทักทายคู่แข่งก่อนกัน\n👆 แตะ 💬 มุมขวาบน แล้วเลือก 👋 หวัดดี!", vi = "👋 Trận đấu bắt đầu! Hãy chào đối thủ trước nhé\n👆 Nhấn 💬 góc trên bên phải rồi chọn 👋 Xin chào!", id = "👋 Laga dimulai! Sapa lawanmu dulu, yuk\n👆 Ketuk 💬 di kanan atas lalu pilih 👋 Hai!", hi = "👋 मुकाबला शुरू! पहले विरोधी को नमस्ते कहें।\n👆 ऊपर दाईं ओर 💬 दबाएँ और 👋 नमस्ते चुनें!", ar = "👋 بدأت المباراة! قل مرحبًا لخصمك أولًا.\n👆 اضغط 💬 أعلى اليسار واختر 👋 مرحبًا!", es = "👋 ¡Empieza la batalla! Primero saluda a tu rival.\n👆 Toca 💬 arriba a la derecha y elige 👋 ¡Hola!", fr = "👋 Le combat commence ! Dis d’abord bonjour à ton adversaire.\n👆 Touche 💬 en haut à droite et choisis 👋 Salut !", de = "👋 Das Duell beginnt! Sag deinem Gegner zuerst Hallo.\n👆 Tippe oben rechts auf 💬 und wähle 👋 Hallo!", pt = "👋 A batalha começou! Primeiro diga oi ao rival.\n👆 Toque em 💬 no canto superior direito e escolha 👋 Oi!", ru = "👋 Бой начинается! Сначала поздоровайтесь с соперником.\n👆 Нажмите 💬 вверху справа и выберите 👋 Привет!", tw = "👋 對戰開始！先和對手打個招呼吧\n👆 點右上角的 💬，選 👋 你好！")

    /** 인사 단계까지 센 전체 단계 수 */
    val totalSteps: Int get() = moves.size + 1

    /** 화면에 보이는 단계 번호: 인사 단계가 1번, 방울 단계는 2번부터 */
    fun number(step: Int, greet: Boolean): Int = if (greet) 1 else step + 2

    /** 상대 차례에 보여 줄 말 */
    fun opponentText(): String = tr("🤔 이번엔 상대 차례! 상대도 나를 공격해요…", "🤔 Their turn now! They attack you too…", ja = "🤔 今度は相手の番！相手も攻撃してくるよ…", zh = "🤔 轮到对手了！对手也会攻击你…", th = "🤔 ตาเขาแล้ว! เขาก็โจมตีคุณเหมือนกัน…", vi = "🤔 Đến lượt họ! Họ cũng tấn công bạn…", id = "🤔 Giliran lawan! Dia juga menyerangmu…", hi = "🤔 अब उनकी बारी! वे भी आप पर हमला करते हैं…", ar = "🤔 الآن دورهم! سيهاجمونك أيضًا…", es = "🤔 ¡Ahora es su turno! Ellos también te atacan…", fr = "🤔 À son tour ! Il t’attaque aussi…", de = "🤔 Jetzt sind sie dran! Sie greifen dich auch an …", pt = "🤔 Agora é a vez dele! Ele também ataca você…", ru = "🤔 Теперь его ход! Он тоже атакует…", tw = "🤔 輪到對手了！對手也會攻擊你…")
}

/**
 * 게임 화면 위 안내: 말풍선 + 가리키는 손가락 + 건너뛰기.
 * [centers]의 키: 방울은 "CAT0" 처럼, 버튼은 "split" · "revive".
 */
@Composable
fun TutorialGuide(
    step: Int,
    mySide: Side,
    myTurn: Boolean,
    selected: Int?,
    centers: Map<String, Offset>,
    layerOrigin: Offset,
    onSkip: () -> Unit,
    /** 첫 단계: 💬 버튼을 가리키며 👋 인사 안내 */
    greet: Boolean = false,
    /** 강조할 자리의 반지름(px): 방울 원 · 버튼 크기 */
    radii: Map<String, Float> = emptyMap(),
) {
    if (step !in TutorialScript.moves.indices) return
    val m = TutorialScript.moves[step]
    val picked = when (m) {
        is Move.Add -> selected == m.from
        is Move.Split -> selected == m.from
        is Move.Revive -> false
    }
    val target: String? = when {
        greet -> "emote"
        !myTurn -> null
        m is Move.Add -> if (!picked) "$mySide${m.from}" else "${if (m.toOpponent) mySide.opponent else mySide}${m.to}"
        m is Move.Split -> if (!picked) "$mySide${m.from}" else "split"
        else -> "revive"
    }
    val t = rememberInfiniteTransition(label = "tut")
    val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "bob")
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize()) {
        // 🔦 화면 밖에서 빠르게 줄어들며 눌러야 할 곳에 동그라미 (다른 곳을 누르면 다시)
        target?.let { k -> centers[k]?.let { k to it } }?.let { (k, c) ->
            val isButton = k == "split" || k == "revive" || k == "emote"
            val r = (radii[k] ?: with(density) { 40.dp.toPx() }) + with(density) { (if (isButton) 10 else 16).dp.toPx() }
            Spotlight(c - layerOrigin, r, k)
        }
        // 📍 centers는 화면 절대 좌표라서, 아랍어(오른쪽→왼쪽)에서도 좌우가 뒤집히지 않게 LTR로 배치
        target?.let { centers[it] }?.let { c -> androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) { Box(Modifier.fillMaxSize()) {
            val p = c - layerOrigin
            // 버튼은 작으니 손가락을 조금 더 가까이
            val gap = if (target == "split" || target == "revive" || target == "emote") 2 else 10
            Text(
                "👆", fontSize = 52.sp,
                modifier = Modifier.offset {
                    IntOffset((p.x - with(density) { 18.dp.toPx() }).toInt(), (p.y + with(density) { (gap + bob * 14).dp.toPx() }).toInt())
                },
            )
        } } }
        Column(
            Modifier.fillMaxWidth().statusBarsPadding().padding(top = 290.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                TutorialScript.number(step, greet).let { n -> val total = TutorialScript.totalSteps
                tr("🎓 튜토리얼 $n/$total", "🎓 Tutorial $n/$total", ja = "🎓 チュートリアル $n/$total", zh = "🎓 教程 $n/$total", th = "🎓 บทสอน $n/$total", vi = "🎓 Hướng dẫn $n/$total", id = "🎓 Tutorial $n/$total", hi = "🎓 ट्यूटोरियल ${n}/${total}", ar = "🎓 الدرس التعليمي ${n}/${total}", es = "🎓 Tutorial ${n}/${total}", fr = "🎓 Tutoriel ${n}/${total}", de = "🎓 Tutorial ${n}/${total}", pt = "🎓 Tutorial ${n}/${total}", ru = "🎓 Обучение ${n}/${total}", tw = "🎓 教學 ${n}/${total}") },
                fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White,
                modifier = Modifier.background(Ui.accent, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (greet) TutorialScript.greetText() else if (myTurn) TutorialScript.text(step, picked) else TutorialScript.opponentText(),
                fontSize = 17.sp, fontWeight = FontWeight.Black, color = Ui.text, textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Color.White, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        Text(
            tr("건너뛰기 ›", "Skip ›", ja = "スキップ ›", zh = "跳过 ›", th = "ข้าม ›", vi = "Bỏ qua ›", id = "Lewati ›", hi = "छोड़ें ›", ar = "تخطَّ ›", es = "Saltar ›", fr = "Passer ›", de = "Überspringen ›", pt = "Pular ›", ru = "Пропустить ›", tw = "跳過 ›"),
            fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                // 오른쪽 위 💬 · 🔊 버튼을 가리지 않게 그 왼쪽에
                .padding(top = 22.dp, end = 128.dp)
                .background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(50))
                .clickable(onClick = onSkip)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/**
 * 🔦 눌러야 할 곳만 동그랗게 밝히고 나머지는 어둡게 (iOS Tutorial.swift의 Spotlight와 같음).
 * 화면을 다 덮는 큰 원에서 빠르게 조여 들어와 [center]에 멈춤.
 * 원 밖을 누르면 막고 다시 조여 옴. 원 안(을 감싼 네모)은 아래 방울·버튼으로 그대로 전달.
 */
@Composable
private fun Spotlight(center: Offset, radius: Float, focusKey: String) {
    var misses by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(focusKey, misses) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
    }
    val breathe by rememberInfiniteTransition(label = "spot").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart), label = "breathe",
    )
    val density = LocalDensity.current
    val gold = Ui.gold
    // 📍 center는 화면 절대 좌표: 아랍어(오른쪽→왼쪽)에서 막는 영역이 뒤집혀 버튼을 덮지 않게 LTR로 배치
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val far = kotlin.math.hypot(w, h) + 40f
        Canvas(Modifier.fillMaxSize()) {
            val r = far + (radius - far) * progress.value
            val hole = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(-far, -far, size.width + far, size.height + far))
                addOval(Rect(center, r))
            }
            drawPath(hole, Color(0x8C302040))
            drawCircle(gold.copy(alpha = 0.45f), r + 3.dp.toPx(), center, style = Stroke(8.dp.toPx()))
            drawCircle(gold, r, center, style = Stroke(4.dp.toPx()))
            // 멈춘 뒤엔 숨 쉬듯 퍼지는 고리
            if (progress.value >= 1f) {
                drawCircle(Color.White.copy(alpha = (1f - breathe) * 0.8f), radius + breathe * 18.dp.toPx(), center, style = Stroke(3.dp.toPx()))
            }
        }
        // 원을 감싼 네모 밖 네 조각만 터치를 막음 (Compose는 위에 있는 뷰가 터치를 다 가져가므로 구멍 자리는 비워 둠)
        // offset을 pointerInput보다 먼저 둬야 터치 영역도 같이 옮겨짐
        val miss = Modifier.pointerInput(Unit) {
            detectTapGestures {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                misses++
            }
        }
        val left = (center.x - radius).coerceIn(0f, w)
        val right = (center.x + radius).coerceIn(0f, w)
        val top = (center.y - radius).coerceIn(0f, h)
        val bottom = (center.y + radius).coerceIn(0f, h)
        with(density) {
            Box(Modifier.offset { IntOffset(0, 0) }.size(w.toDp(), top.toDp()).then(miss))
            Box(Modifier.offset { IntOffset(0, bottom.toInt()) }.size(w.toDp(), (h - bottom).toDp()).then(miss))
            Box(Modifier.offset { IntOffset(0, top.toInt()) }.size(left.toDp(), (bottom - top).toDp()).then(miss))
            Box(Modifier.offset { IntOffset(right.toInt(), top.toInt()) }.size((w - right).toDp(), (bottom - top).toDp()).then(miss))
        }
    }
    }
}

/** 끝난 뒤 안내 한 장: 제목 + 줄들 (+ 그림) */
private class TutorialPage(val emoji: String, val title: String, val lines: List<String>, val art: (@Composable () -> Unit)? = null)

private fun tutorialPages(): List<TutorialPage> = listOf(
    TutorialPage(
        "🎉", tr("승리! 기본은 끝!", "Victory! You know the basics!", ja = "勝利！基本はばっちり！", zh = "胜利！基础学会了！", th = "ชนะ! คุณรู้พื้นฐานแล้ว!", vi = "Chiến thắng! Bạn đã nắm cơ bản!", id = "Menang! Kamu sudah paham dasarnya!", hi = "जीत! आपने बुनियादी बातें सीख लीं!", ar = "فوز! تعلّمت الأساسيات!", es = "¡Victoria! ¡Ya sabes lo básico!", fr = "Victoire ! Tu connais les bases !", de = "Sieg! Du kennst die Grundlagen!", pt = "Vitória! Você já sabe o básico!", ru = "Победа! Основы вы знаете!", tw = "勝利！基礎學會了！"),
        listOf(
            tr("⚔️ 공격하면 상대 방울에 더해져요. 상대도 똑같이 나를 공격해요",
                "⚔️ Attacking adds to their bubble. They attack you the same way",
                ja = "⚔️ 攻撃すると相手のバブルに足される。相手も同じように攻撃してくるよ", zh = "⚔️ 攻击会加到对手的泡泡上，对手也会这样攻击你", th = "⚔️ โจมตีคือการบวกเข้าฟองของเขา เขาก็โจมตีคุณแบบเดียวกัน", vi = "⚔️ Tấn công là cộng vào bong bóng của họ. Họ cũng tấn công bạn như vậy", id = "⚔️ Menyerang berarti menambah ke gelembung lawan. Lawan juga menyerangmu begitu", hi = "⚔️ हमला करने पर आपकी गिनती उनके बबल में जुड़ती है। वे भी ऐसे ही हमला करते हैं", ar = "⚔️ الهجوم يضيف عددك إلى فقاعتهم. وهم يهاجمونك بالطريقة نفسها", es = "⚔️ Atacar suma a su burbuja. Ellos te atacan igual", fr = "⚔️ Attaquer ajoute à sa bulle. Il t’attaque de la même façon", de = "⚔️ Angreifen addiert zu ihrer Blase. Sie greifen dich genauso an", pt = "⚔️ Atacar soma na bolha dele. Ele ataca você do mesmo jeito", ru = "⚔️ Атака прибавляет к его пузырю. Он атакует вас так же", tw = "⚔️ 攻擊會加到對手的泡泡上，對手也會這樣攻擊你"),
            tr("💥 5마리 이상이 되면 펑! 방울 2개가 다 터지면 져요",
                "💥 5 or more = POP! Lose both bubbles and you lose",
                ja = "💥 5匹以上でパン！バブルが2つとも割れたら負け", zh = "💥 达到5只就砰！两个泡泡都破了就输了", th = "💥 5 ขึ้นไป = ป๊อป! ฟองหมดทั้ง 2 คือแพ้", vi = "💥 Từ 5 trở lên = BỤP! Mất cả 2 bong bóng là thua", id = "💥 5 atau lebih = POP! Kedua gelembung habis berarti kalah", hi = "💥 5 या ज़्यादा = फट! दोनों बबल गए तो आप हारे", ar = "💥 5 أو أكثر = انفجار! إذا خسرت الفقاعتين تخسر", es = "💥 ¡5 o más = PUM! Si pierdes las dos burbujas, pierdes", fr = "💥 5 ou plus = POP ! Perds tes deux bulles et tu perds", de = "💥 Ab 5 = PLOPP! Verlierst du beide Blasen, hast du verloren", pt = "💥 5 ou mais = POP! Perdeu as duas bolhas, perdeu a partida", ru = "💥 5 и больше = ХЛОП! Потеряли оба пузыря — проиграли", tw = "💥 達到5隻就砰！兩個泡泡都破了就輸了"),
            tr("✂️ 분할: 남은 방울이 짝수(2·4마리)이고 다른 방울이 0일 때만 반으로 나눠요. 한 판에 ${com.bubble.game.game.GameLogic.MAX_SPLITS}번까지!",
                "✂️ Split: only when your bubble is even (2 or 4) and the other is empty, halve it. Up to ${com.bubble.game.game.GameLogic.MAX_SPLITS} per game!",
                ja = "✂️ 分割：残りが偶数(2·4匹)で、もう片方が0の時だけ半分に。1試合${com.bubble.game.game.GameLogic.MAX_SPLITS}回まで！", zh = "✂️ 分裂：只有剩下的泡泡是偶数（2或4只）且另一个为0时才能对半分，每局最多${com.bubble.game.game.GameLogic.MAX_SPLITS}次！", th = "✂️ แยก: เฉพาะตอนฟองเป็นจำนวนคู่ (2 หรือ 4) และอีกฟองว่าง แบ่งครึ่ง สูงสุด ${com.bubble.game.game.GameLogic.MAX_SPLITS} ครั้งต่อเกม!", vi = "✂️ Chia: chỉ khi bong bóng là số chẵn (2 hoặc 4) và cái kia trống, chia đôi. Tối đa ${com.bubble.game.game.GameLogic.MAX_SPLITS} lần mỗi trận!", id = "✂️ Belah: hanya saat gelembung genap (2 atau 4) dan yang lain kosong, bagi dua. Maks ${com.bubble.game.game.GameLogic.MAX_SPLITS} per laga!", hi = "✂️ बाँटना: सिर्फ़ तब जब आपका बबल सम (2 या 4) हो और दूसरा खाली हो, उसे आधा करें। हर गेम में अधिकतम ${com.bubble.game.game.GameLogic.MAX_SPLITS}!", ar = "✂️ التقسيم: فقط عندما تكون فقاعتك زوجية (2 أو 4) والأخرى فارغة، قسّمها نصفين. حتى ${com.bubble.game.game.GameLogic.MAX_SPLITS} في كل مباراة!", es = "✂️ Dividir: solo cuando tu burbuja es par (2 o 4) y la otra está vacía, pártela a la mitad. ¡Hasta ${com.bubble.game.game.GameLogic.MAX_SPLITS} por partida!", fr = "✂️ Diviser : seulement si ta bulle est paire (2 ou 4) et l’autre vide, coupe-la en deux. Jusqu’à ${com.bubble.game.game.GameLogic.MAX_SPLITS} par partie !", de = "✂️ Teilen: nur wenn deine Blase gerade ist (2 oder 4) und die andere leer, halbiere sie. Bis zu ${com.bubble.game.game.GameLogic.MAX_SPLITS} pro Spiel!", pt = "✂️ Dividir: só quando sua bolha é par (2 ou 4) e a outra está vazia, divida ao meio. Até ${com.bubble.game.game.GameLogic.MAX_SPLITS} por partida!", ru = "✂️ Деление: только если в пузыре чётное число (2 или 4), а другой пуст, — разделите пополам. До ${com.bubble.game.game.GameLogic.MAX_SPLITS} за игру!", tw = "✂️ 分裂：只有剩下的泡泡是偶數（2或4隻）且另一個為0時才能對半分，每局最多${com.bubble.game.game.GameLogic.MAX_SPLITS}次！"),
            tr("💖 부활물약: 상점에서 사는 소모품이에요. 쓸 때마다 1개씩 없어지고, 터진 방울을 1마리로 살려요. 한 판 최대 ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME}번 (랜덤 매칭 1번)",
                "💖 Revive potion: a consumable you buy in the shop. Each use spends one and brings a popped bubble back with 1. Up to ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} per game (1 in random matches)",
                ja = "💖 復活薬：ショップで買う消耗品。使うたびに1個減り、割れたバブルを1匹で復活。1試合最大${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME}回（ランダムは1回）", zh = "💖 复活药水：在商店购买的消耗品，每用一次少一个，让破掉的泡泡以1只复活。每局最多${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME}次（随机匹配1次）", th = "💖 ยาชุบชีวิต: ของใช้แล้วหมดที่ซื้อในร้านค้า ใช้ครั้งละ 1 ทำให้ฟองที่แตกกลับมาพร้อม 1 สูงสุด ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} ครั้งต่อเกม (จับคู่สุ่ม 1 ครั้ง)", vi = "💖 Thuốc hồi sinh: vật phẩm tiêu hao mua ở cửa hàng. Mỗi lần dùng 1 chai để đưa bong bóng đã vỡ trở lại với 1. Tối đa ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} lần mỗi trận (1 ở trận ngẫu nhiên)", id = "💖 Ramuan hidup: barang habis pakai dari toko. Tiap pakai menghabiskan satu dan mengembalikan gelembung pecah dengan 1. Maks ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} per laga (1 di laga acak)", hi = "💖 रिवाइव पोशन: दुकान से खरीदी जाने वाली उपभोग्य चीज़। हर इस्तेमाल पर एक खर्च होता है और फटा बबल 1 के साथ लौटता है। हर गेम में अधिकतम ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} (रैंडम मैच में 1)", ar = "💖 جرعة الإحياء: مادة استهلاكية تُشترى من المتجر. كل استخدام يستهلك واحدة ويعيد فقاعة منفجرة بـ 1. حتى ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} في كل مباراة (1 في المباريات العشوائية)", es = "💖 Poción de revivir: un consumible de la tienda. Cada uso gasta una y revive una burbuja reventada con 1. Hasta ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} por partida (1 en partidas aleatorias)", fr = "💖 Potion de résurrection : un consommable de la boutique. Chaque utilisation en dépense une et ramène une bulle éclatée avec 1. Jusqu’à ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} par partie (1 en match aléatoire)", de = "💖 Wiederbelebungstrank: ein Verbrauchsgegenstand aus dem Shop. Jede Nutzung verbraucht einen und holt eine geplatzte Blase mit 1 zurück. Bis zu ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} pro Spiel (1 im Zufallsmatch)", pt = "💖 Poção de reviver: um consumível da loja. Cada uso gasta uma e traz uma bolha estourada de volta com 1. Até ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} por partida (1 em partidas aleatórias)", ru = "💖 Зелье оживления: расходник из магазина. Каждое использование тратит одно и возвращает лопнувший пузырь с 1. До ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} за игру (1 в случайном матче)", tw = "💖 復活藥水：在商店購買的消耗品，每用一次少一個，讓破掉的泡泡以1隻復活。每局最多${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME}次（隨機配對1次）"),
            WrapText.tutorial,
            tr("⏱ 온라인 대전은 한 턴 ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000}초! 시간을 넘기면 패배예요",
                "⏱ Online turns are ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000}s. Run out of time and you lose!",
                ja = "⏱ オンライン対戦は1ターン${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000}秒！時間切れで負け", zh = "⏱ 在线对战每回合${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000}秒，超时判负！", th = "⏱ ออนไลน์ตาละ ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} วิ หมดเวลาคือแพ้!", vi = "⏱ Mỗi lượt online ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000}s. Hết giờ là thua!", id = "⏱ Giliran online ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} dtk. Waktu habis berarti kalah!", hi = "⏱ ऑनलाइन बारी ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} सेकंड की है। समय खत्म तो आप हारे!", ar = "⏱ الدور عبر الإنترنت ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} ث. إذا نفد الوقت تخسر!", es = "⏱ Los turnos en línea son de ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} s. ¡Si se acaba el tiempo, pierdes!", fr = "⏱ En ligne, un tour dure ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} s. Temps écoulé = défaite !", de = "⏱ Online dauert ein Zug ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} s. Läuft die Zeit ab, verlierst du!", pt = "⏱ Online, cada turno tem ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} s. Se o tempo acabar, você perde!", ru = "⏱ В онлайне ход длится ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} с. Время вышло — поражение!", tw = "⏱ 線上對戰每回合${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000}秒，超時判負！"),
        ),
    ),
    TutorialPage(
        "🎮", tr("이렇게 대전해요", "Ways to play", ja = "対戦のしかた", zh = "对战方式", th = "วิธีแข่ง", vi = "Các cách chơi", id = "Cara bermain", hi = "खेलने के तरीके", ar = "طرق اللعب", es = "Formas de jugar", fr = "Modes de jeu", de = "Spielarten", pt = "Modos de jogar", ru = "Как играть", tw = "對戰方式"),
        listOf(
            tr("🎲 랜덤 매칭: 전 세계의 모르는 상대와 1:1! 이기면 +${com.bubble.game.data.OnlineRepository.WIN_POINTS}점, 지면 -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}점",
                "🎲 Random Match: 1:1 with a stranger anywhere in the world! Win +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, lose -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}",
                ja = "🎲 ランダムマッチ：世界のだれかと1対1！勝ち +${com.bubble.game.data.OnlineRepository.WIN_POINTS}点、負け -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}点", zh = "🎲 随机匹配：和世界各地的陌生人 1:1！胜 +${com.bubble.game.data.OnlineRepository.WIN_POINTS}，负 -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", th = "🎲 จับคู่สุ่ม: 1:1 กับคนแปลกหน้าทั่วโลก! ชนะ +${com.bubble.game.data.OnlineRepository.WIN_POINTS} แพ้ -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", vi = "🎲 Ghép ngẫu nhiên: 1:1 với người lạ khắp thế giới! Thắng +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, thua -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", id = "🎲 Laga Acak: 1:1 dengan orang asing di seluruh dunia! Menang +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, kalah -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", hi = "🎲 रैंडम मैच: दुनिया में कहीं के भी अजनबी से 1:1! जीत +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, हार -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", ar = "🎲 مباراة عشوائية: 1:1 مع غريب من أي مكان في العالم! فوز +${com.bubble.game.data.OnlineRepository.WIN_POINTS}، خسارة -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", es = "🎲 Partida aleatoria: ¡1:1 con un desconocido de cualquier parte del mundo! Gana +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, pierde -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", fr = "🎲 Match aléatoire : 1:1 contre un inconnu du monde entier ! Victoire +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, défaite -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", de = "🎲 Zufallsmatch: 1:1 gegen Fremde aus aller Welt! Sieg +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, Niederlage -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", pt = "🎲 Partida aleatória: 1:1 com alguém de qualquer lugar do mundo! Vitória +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, derrota -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", ru = "🎲 Случайный матч: 1:1 с незнакомцем со всего мира! Победа +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, поражение -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", tw = "🎲 隨機配對：和世界各地的陌生人 1:1！勝 +${com.bubble.game.data.OnlineRepository.WIN_POINTS}，負 -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}"),
            tr("🔁 10초 안에 상대가 없으면 AI(보통)와 먼저 대결해요. 이 판은 져도 감점 없고, 그동안에도 10분까지 사람을 찾다가 나타나면 바로 넘어가요",
                "🔁 No opponent in 10s? You play the Normal AI first — no points lost if you lose. We keep looking for up to 10 min and switch you over as soon as someone shows up",
                zh = "🔁 10 秒内没有对手就先和 AI（普通）对战，输了也不扣分。期间最多 10 分钟继续找真人，一出现就立刻切换", hi = "🔁 10 सेकंड में विरोधी नहीं मिला तो पहले AI (सामान्य) से खेलें — हारने पर अंक नहीं कटेंगे। 10 मिनट तक खोज जारी रहती है और कोई आते ही आप वहाँ चले जाते हैं", es = "🔁 ¿Sin rival en 10 s? Juegas primero contra la IA (Normal) y, si pierdes, no pierdes puntos. Seguimos buscando hasta 10 min y te cambiamos en cuanto aparezca alguien", fr = "🔁 Pas d’adversaire en 10 s ? Tu joues d’abord contre l’IA (Normal), sans perte de points si tu perds. On cherche encore jusqu’à 10 min et on te bascule dès que quelqu’un arrive", ar = "🔁 لا خصم خلال 10 ث؟ تلعب أولًا ضد الذكاء الاصطناعي (عادي) دون خسارة نقاط إن خسرت. نواصل البحث حتى 10 دقائق وننقلك فور ظهور أحد", de = "🔁 Kein Gegner in 10 s? Du spielst zuerst gegen die KI (Normal) – ohne Punktverlust bei einer Niederlage. Wir suchen bis zu 10 Min. weiter und wechseln, sobald jemand kommt", pt = "🔁 Sem rival em 10 s? Você joga antes contra a IA (Normal), sem perder pontos se perder. Seguimos procurando por até 10 min e trocamos assim que alguém aparecer", ru = "🔁 Нет соперника за 10 с? Сначала играете с ИИ (Нормально) — без потери очков при поражении. Поиск идёт ещё до 10 минут, и как только кто-то найдётся, вас переключат", ja = "🔁 10秒以内に相手がいなければ、まずAI（ふつう）と対戦。負けても減点なし。その間も最大10分まで人をさがし、見つかったらすぐ移ります", th = "🔁 ไม่มีคู่แข่งใน 10 วิ? เล่นกับ AI (ปกติ) ไปก่อน แพ้ก็ไม่เสียแต้ม ระหว่างนั้นจะหาคนต่อได้ถึง 10 นาที เจอเมื่อไหร่ย้ายไปทันที", vi = "🔁 Không có đối thủ trong 10s? Bạn đấu AI (Thường) trước, thua cũng không bị trừ điểm. Vẫn tìm người tới 10 phút và chuyển ngay khi có người", id = "🔁 Tak ada lawan dalam 10 dtk? Kamu lawan AI (Normal) dulu, kalah pun poin tidak berkurang. Pencarian berlanjut hingga 10 menit dan langsung pindah begitu ada orang", tw = "🔁 10 秒內沒有對手就先和 AI（普通）對戰，輸了也不扣分。期間最多 10 分鐘繼續找真人，一出現就立刻切換"),
            tr("👫 친구와 대전: 링크를 보내면 친구가 눌러 바로 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS}점)",
                "👫 Battle a Friend: send a link, they tap it, and you're 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})",
                ja = "👫 友だちと対戦：リンクを送ればタップですぐ1対1！（+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS}点）", zh = "👫 好友对战：发送链接，好友点开马上 1:1！（+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS}）", th = "👫 แข่งกับเพื่อน: ส่งลิงก์ เพื่อนแตะ แล้วแข่ง 1:1 เลย! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", vi = "👫 Đấu bạn bè: gửi link, bạn nhấn vào là đấu 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", id = "👫 Tanding Teman: kirim link, teman mengetuknya, langsung 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", hi = "👫 दोस्त से मुकाबला: लिंक भेजें, वे दबाएँ, और आप 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", ar = "👫 مباراة صديق: أرسل رابطًا، يضغطه، وتلعبان 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", es = "👫 Batalla con amigo: envía un enlace, tu amigo lo toca ¡y a jugar 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", fr = "👫 Combat entre amis : envoie un lien, ton ami le touche, et c’est parti en 1:1 ! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", de = "👫 Freundesduell: Link schicken, antippen lassen und schon geht’s 1:1 los! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", pt = "👫 Batalha com amigo: mande um link, ele toca e vocês jogam 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", ru = "👫 Бой с другом: отправьте ссылку, друг нажмёт — и вы играете 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", tw = "👫 好友對戰：發送連結，好友點開馬上 1:1！（+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS}）"),
            tr("🤖 AI 대전: ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} 중에 골라 언제든! 로그인하면 점수도 걸려요",
                "🤖 AI Battle: pick ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} and play anytime! Sign in to earn points too",
                ja = "🤖 AI対戦：${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} から選んでいつでも！ログインすればポイントも", zh = "🤖 AI 对战：从 ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} 中选择，随时开打！登录后还能得分", th = "🤖 แข่งกับ AI: เลือก ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} แล้วเล่นได้ทุกเมื่อ! เข้าสู่ระบบเพื่อรับแต้มด้วย", vi = "🤖 Đấu AI: chọn ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} và chơi bất cứ lúc nào! Đăng nhập để nhận điểm nữa", id = "🤖 Laga AI: pilih ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} dan main kapan saja! Masuk untuk dapat poin juga", hi = "🤖 AI मुकाबला: ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} चुनें और कभी भी खेलें! साइन इन करने पर अंक भी मिलते हैं", ar = "🤖 مباراة الذكاء الاصطناعي: اختر ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} والعب في أي وقت! سجّل الدخول لتكسب نقاطًا أيضًا", es = "🤖 Batalla contra la IA: ¡elige ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} y juega cuando quieras! Inicia sesión para ganar puntos también", fr = "🤖 Combat contre l’IA : choisis ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} et joue quand tu veux ! Connecte-toi pour gagner des points aussi", de = "🤖 KI-Duell: wähle ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} und spiel jederzeit! Melde dich an, um auch Punkte zu sammeln", pt = "🤖 Batalha contra IA: escolha ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} e jogue quando quiser! Entre para ganhar pontos também", ru = "🤖 Бой с ИИ: выберите ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} и играйте когда угодно! Войдите, чтобы получать и очки", tw = "🤖 AI 對戰：從 ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} 中選擇，隨時開打！登入後還能得分"),
            tr("💬 온라인 대전 중엔 오른쪽 위 💬 버튼으로 이모지를 보낼 수 있어요 (👋 안녕 · ⏰ 빨리빨리 · 👍 나이스 · 😱 으악). 상대 이모지는 🔇로 끌 수 있어요",
                "💬 In online battles, tap 💬 at the top right to send an emote (👋 Hi · ⏰ Hurry · 👍 Nice · 😱 Yikes). Mute your opponent's with 🔇",
                zh = "💬 在线对战时点右上角 💬 发送表情（👋 你好 · ⏰ 快点 · 👍 漂亮 · 😱 啊啊）。可用 🔇 屏蔽对手的表情", hi = "💬 ऑनलाइन मैच में ऊपर दाईं ओर 💬 दबाकर इमोजी भेजें (👋 नमस्ते · ⏰ जल्दी · 👍 बढ़िया · 😱 अरे)। 🔇 से विरोधी के इमोजी बंद करें", es = "💬 En partidas online, toca 💬 arriba a la derecha para enviar un emoji (👋 Hola · ⏰ Prisa · 👍 Bien · 😱 Ay). Silencia los del rival con 🔇", fr = "💬 En ligne, touche 💬 en haut à droite pour envoyer un émoji (👋 Salut · ⏰ Vite · 👍 Bien joué · 😱 Aïe). Masque ceux de l’adversaire avec 🔇", ar = "💬 في المباريات عبر الإنترنت، اضغط 💬 أعلى اليسار لإرسال رمز (👋 مرحبًا · ⏰ أسرع · 👍 رائع · 😱 يا إلهي). اكتم رموز الخصم بـ 🔇", de = "💬 Online tippst du oben rechts auf 💬, um ein Emoji zu senden (👋 Hallo · ⏰ Schneller · 👍 Stark · 😱 Oh nein). Mit 🔇 blendest du die des Gegners aus", pt = "💬 Online, toque em 💬 no canto superior direito para enviar um emoji (👋 Oi · ⏰ Anda · 👍 Boa · 😱 Ai). Silencie os do rival com 🔇", ru = "💬 В онлайн-боях нажмите 💬 справа вверху, чтобы отправить эмодзи (👋 Привет · ⏰ Быстрее · 👍 Отлично · 😱 Ой). Скрыть эмодзи соперника — 🔇", ja = "💬 オンライン対戦では右上の 💬 でスタンプを送れるよ（👋 やあ · ⏰ はやく · 👍 ナイス · 😱 うわっ）。相手のスタンプは 🔇 で非表示に", th = "💬 ตอนแข่งออนไลน์ แตะ 💬 มุมขวาบนเพื่อส่งอีโมจิ (👋 หวัดดี · ⏰ เร็วๆ · 👍 เยี่ยม · 😱 ว้าย) ปิดอีโมจิของคู่แข่งได้ด้วย 🔇", vi = "💬 Khi đấu online, nhấn 💬 góc trên bên phải để gửi biểu cảm (👋 Chào · ⏰ Nhanh lên · 👍 Hay quá · 😱 Úi). Tắt biểu cảm đối thủ bằng 🔇", id = "💬 Saat laga online, ketuk 💬 di kanan atas untuk kirim emoji (👋 Hai · ⏰ Cepat · 👍 Mantap · 😱 Waduh). Bisukan emoji lawan dengan 🔇", tw = "💬 線上對戰時點右上角 💬 發送表情（👋 你好 · ⏰ 快點 · 👍 漂亮 · 😱 啊啊）。可用 🔇 封鎖對手的表情"),
            tr("💡 처음엔 AI 쉬움으로 연습하고, 자신 있으면 랜덤 매칭에 도전해 보세요!",
                "💡 Warm up against the Easy AI, then try a Random Match when you're ready!",
                ja = "💡 まずはAIのやさしいで練習して、自信がついたらランダムマッチへ！", zh = "💡 先和简单 AI 练习，有信心了再挑战随机匹配！", th = "💡 อุ่นเครื่องกับ AI ง่ายก่อน พร้อมแล้วค่อยลองจับคู่สุ่ม!", vi = "💡 Khởi động với AI Dễ, sẵn sàng rồi thử trận ngẫu nhiên!", id = "💡 Pemanasan lawan AI Mudah, lalu coba Laga Acak saat siap!", hi = "💡 आसान AI से अभ्यास करें, फिर तैयार होने पर रैंडम मैच आज़माएँ!", ar = "💡 تمرّن ضد الذكاء الاصطناعي السهل، ثم جرّب مباراة عشوائية عندما تكون مستعدًا!", es = "💡 Calienta contra la IA fácil y, cuando estés listo, ¡prueba una partida aleatoria!", fr = "💡 Échauffe-toi contre l’IA facile, puis tente un match aléatoire quand tu es prêt !", de = "💡 Wärm dich gegen die leichte KI auf und probier dann ein Zufallsmatch!", pt = "💡 Aqueça contra a IA fácil e, quando estiver pronto, tente uma partida aleatória!", ru = "💡 Разомнитесь с лёгким ИИ, а когда будете готовы — попробуйте случайный матч!", tw = "💡 先和簡單 AI 練習，有信心了再挑戰隨機配對！"),
        ),
    ),
    TutorialPage(
        "🏆", tr("랭킹과 계급", "Rankings & ranks", ja = "ランキングとランク", zh = "排行榜与等级", th = "อันดับและระดับ", vi = "Xếp hạng & hạng", id = "Peringkat & pangkat", hi = "रैंकिंग और रैंक", ar = "الترتيب والرتب", es = "Rankings y rangos", fr = "Classements et rangs", de = "Rankings und Ränge", pt = "Rankings e ranks", ru = "Рейтинги и ранги", tw = "排行榜與等級"),
        listOf(
            tr("📈 이기면 점수가 올라 로비의 🏆 누적 랭킹에 올라가요 (1분마다 갱신)",
                "📈 Wins raise your score and your spot on the lobby 🏆 all-time leaderboard (updates every minute)",
                ja = "📈 勝つとスコアが上がり、ロビーの🏆累計ランキングに載るよ（1分ごとに更新）", zh = "📈 获胜会提升分数，登上大厅的 🏆 累计排行榜（每分钟更新）", th = "📈 ชนะแล้วคะแนนเพิ่ม อันดับใน 🏆 กระดานตลอดกาลในล็อบบี้ก็ขึ้น (อัปเดตทุกนาที)", vi = "📈 Thắng sẽ tăng điểm và thứ hạng trên 🏆 bảng mọi thời đại ở sảnh (cập nhật mỗi phút)", id = "📈 Menang menaikkan skor dan posisimu di 🏆 peringkat sepanjang masa di lobi (diperbarui tiap menit)", hi = "📈 जीतने से आपका स्कोर और लॉबी के 🏆 ऑल-टाइम लीडरबोर्ड पर जगह बढ़ती है (हर मिनट अपडेट)", ar = "📈 الفوز يرفع نقاطك ومكانك في 🏆 لوحة المتصدرين الدائمة في الردهة (تتحدّث كل دقيقة)", es = "📈 Ganar sube tu puntuación y tu puesto en el 🏆 ranking histórico del vestíbulo (se actualiza cada minuto)", fr = "📈 Gagner augmente ton score et ta place au 🏆 classement général du lobby (mis à jour chaque minute)", de = "📈 Siege erhöhen deine Punkte und deinen Platz im 🏆 Gesamtranking der Lobby (minütlich aktualisiert)", pt = "📈 Vencer aumenta seus pontos e sua posição no 🏆 ranking geral do lobby (atualiza a cada minuto)", ru = "📈 Победы повышают очки и место в 🏆 общем рейтинге в лобби (обновляется каждую минуту)", tw = "📈 獲勝會提升分數，登上大廳的 🏆 累計排行榜（每分鐘更新）"),
            LimitedText.tutorialWeekly(LocalClock.weekdayTime(LocalClock.nextWeeklyReward(System.currentTimeMillis()))),
            tr("🎖 점수에 따라 계급이 올라가요. 계급이 높을수록 이길 때 보너스 점수가 더 붙어요!",
                "🎖 Your rank goes up with your score. Higher ranks earn bonus points on every win!",
                ja = "🎖 スコアでランクが上がる。ランクが高いほど勝った時のボーナスが増えるよ！", zh = "🎖 分数越高等级越高，等级越高获胜时的奖励分越多！", th = "🎖 ระดับจะขึ้นตามคะแนน ระดับสูงได้แต้มโบนัสทุกครั้งที่ชนะ!", vi = "🎖 Hạng tăng theo điểm. Hạng cao được thưởng điểm mỗi trận thắng!", id = "🎖 Pangkat naik seiring skor. Pangkat tinggi dapat bonus poin tiap menang!", hi = "🎖 स्कोर के साथ रैंक बढ़ती है। ऊँची रैंक पर हर जीत में बोनस अंक!", ar = "🎖 ترتفع رتبتك مع نقاطك. الرتب الأعلى تكسب نقاطًا إضافية مع كل فوز!", es = "🎖 Tu rango sube con tu puntuación. ¡Los rangos altos ganan puntos extra en cada victoria!", fr = "🎖 Ton rang monte avec ton score. Les rangs élevés gagnent des points bonus à chaque victoire !", de = "🎖 Dein Rang steigt mit deinen Punkten. Höhere Ränge bekommen bei jedem Sieg Bonuspunkte!", pt = "🎖 Seu rank sobe com seus pontos. Ranks altos ganham pontos extras a cada vitória!", ru = "🎖 Ранг растёт вместе с очками. На высоких рангах за каждую победу — бонусные очки!", tw = "🎖 分數越高等級越高，等級越高獲勝時的獎勵分越多！"),
            com.bubble.game.game.Rank.entries.joinToString(" → ") { it.emoji },
        ),
    ),
    TutorialPage(
        "🛒", tr("상점과 캐릭터", "Shop & characters", ja = "ショップとキャラ", zh = "商店与角色", th = "ร้านค้าและตัวละคร", vi = "Cửa hàng & nhân vật", id = "Toko & karakter", hi = "दुकान और किरदार", ar = "المتجر والشخصيات", es = "Tienda y personajes", fr = "Boutique et persos", de = "Shop und Figuren", pt = "Loja e personagens", ru = "Магазин и персонажи", tw = "商店與角色"),
        listOf(
            WrapText.tutorialShop,
            tr("💖 부활물약 · 🚀 ×3 부스터 · ✏️ 닉네임 변경권을 💰 상점 포인트나 점수로 사요",
                "💖 Revive potions · 🚀 x3 boosters · ✏️ rename tickets, bought with 💰 shop points or score",
                ja = "💖 復活薬 · 🚀 ×3ブースター · ✏️ ニックネーム変更券を💰ポイントやスコアで買えるよ", zh = "💖 复活药水 · 🚀 ×3 加成 · ✏️ 改名券，可用 💰 商店积分或分数购买", th = "💖 ยาชุบชีวิต · 🚀 บูสเตอร์ x3 · ✏️ ตั๋วเปลี่ยนชื่อ ซื้อด้วย 💰 แต้มร้านค้าหรือคะแนน", vi = "💖 Thuốc hồi sinh · 🚀 booster x3 · ✏️ vé đổi tên, mua bằng 💰 điểm cửa hàng hoặc điểm hạng", id = "💖 Ramuan hidup · 🚀 booster x3 · ✏️ tiket ganti nama, dibeli dengan 💰 poin toko atau skor", hi = "💖 रिवाइव पोशन · 🚀 ×3 बूस्टर · ✏️ निकनेम टिकट, 💰 शॉप पॉइंट या स्कोर से खरीदें", ar = "💖 جرعات الإحياء · 🚀 المضاعِفات ×3 · ✏️ تذاكر تغيير الاسم، تُشترى بـ 💰 نقاط المتجر أو بنقاطك", es = "💖 Pociones de revivir · 🚀 potenciadores x3 · ✏️ cupones de cambio, con 💰 puntos de tienda o puntos", fr = "💖 Potions de résurrection · 🚀 boosters x3 · ✏️ tickets de pseudo, avec 💰 points boutique ou score", de = "💖 Wiederbelebungstränke · 🚀 x3-Booster · ✏️ Namenstickets, mit 💰 Shop-Punkten oder Punkten", pt = "💖 Poções de reviver · 🚀 boosters x3 · ✏️ cupons de troca, com 💰 pontos da loja ou pontos", ru = "💖 Зелья оживления · 🚀 бустеры x3 · ✏️ талоны на смену ника — за 💰 очки магазина или очки", tw = "💖 復活藥水 · 🚀 ×3 加成 · ✏️ 改名券，可用 💰 商店積分或分數購買"),
            tr("⏰ 시계 햄스터(소모품): 랜덤 매칭에서 상대의 턴 시간을 줄여요 (1판에 1개)",
                "⏰ Time Hamsters (consumable): shorten your opponent's turn in random matches (1 per game)",
                ja = "⏰ とけいハムスター（消耗品）：ランダムマッチで相手のターン時間を短く（1試合1個）", zh = "⏰ 时间仓鼠（消耗品）：随机匹配中缩短对手的回合时间（每局1个）", th = "⏰ แฮมสเตอร์นาฬิกา (ใช้แล้วหมด): ทำให้ตาของคู่แข่งสั้นลงในจับคู่สุ่ม (เกมละ 1)", vi = "⏰ Hamster đồng hồ (tiêu hao): rút ngắn lượt đối thủ ở trận ngẫu nhiên (1 mỗi trận)", id = "⏰ Hamster Waktu (habis pakai): memperpendek giliran lawan di laga acak (1 per laga)", hi = "⏰ टाइम हैम्स्टर (उपभोग्य): रैंडम मैच में विरोधी की बारी छोटी करते हैं (हर गेम में 1)", ar = "⏰ هامستر الوقت (استهلاكي): يقصّر دور خصمك في المباريات العشوائية (1 لكل مباراة)", es = "⏰ Hámsteres del tiempo (consumibles): acortan el turno de tu rival en partidas aleatorias (1 por partida)", fr = "⏰ Hamsters du temps (consommables) : raccourcissent le tour de l’adversaire en match aléatoire (1 par partie)", de = "⏰ Zeithamster (Verbrauch): verkürzen den Zug deines Gegners im Zufallsmatch (1 pro Spiel)", pt = "⏰ Hamsters do tempo (consumíveis): encurtam o turno do rival em partidas aleatórias (1 por partida)", ru = "⏰ Хомяки времени (расходники): сокращают ход соперника в случайных матчах (1 за игру)", tw = "⏰ 時間倉鼠（消耗品）：隨機配對中縮短對手的回合時間（每局1個）"),
            tr("✨ 스킨은 한 번 사면 계속! 💰 복햄이 · 📜 출석 햄스터 · 🔥 불꽃 햄스터는 포인트 보너스, 🚩 연승 햄스터는 연승 리본",
                "✨ Skins are yours forever! 💰 Lucky · 📜 Check-in · 🔥 Fire Hamsters give point bonuses, 🚩 Streak Hamster wears win-streak ribbons",
                ja = "✨ スキンは買い切り！💰 まねきハムスター · 📜 しゅっせきハムスター · 🔥 ほのおハムスターはポイントボーナス、🚩 れんしょうハムスターは連勝リボン", zh = "✨ 皮肤买一次永久拥有！💰 招财仓鼠 · 📜 签到仓鼠 · 🔥 火焰仓鼠有积分奖励，🚩 连胜仓鼠戴连胜丝带", th = "✨ สกินเป็นของคุณตลอดไป! แฮมสเตอร์ 💰 นำโชค · 📜 เช็กอิน · 🔥 ไฟ ให้โบนัสแต้ม 🚩 แฮมสเตอร์ชนะรวดได้ริบบิ้นชนะรวด", vi = "✨ Skin là của bạn mãi mãi! Hamster 💰 May mắn · 📜 Điểm danh · 🔥 Lửa cho thưởng điểm, 🚩 Hamster chuỗi thắng đeo ruy băng chuỗi thắng", id = "✨ Skin milikmu selamanya! Hamster 💰 Hoki · 📜 Absen · 🔥 Api memberi bonus poin, 🚩 Hamster Beruntun memakai pita beruntun", hi = "✨ स्किन हमेशा आपकी! 💰 लकी · 📜 हाज़िरी · 🔥 आग हैम्स्टर अंक बोनस देते हैं, 🚩 जीत हैम्स्टर लगातार जीत के रिबन पहनता है", ar = "✨ المظاهر لك إلى الأبد! هامستر 💰 الحظ · 📜 الحضور · 🔥 النار يمنح مكافآت نقاط، و🚩 هامستر الانتصارات يرتدي أشرطة الانتصارات المتتالية", es = "✨ ¡Los aspectos son tuyos para siempre! 💰 Suerte · 📜 Asistente · 🔥 Fuego dan bonus de puntos, y 🚩 Hámster racha luce lazos de racha", fr = "✨ Les skins sont à toi pour toujours ! 💰 Porte-bonheur · 📜 Présence · 🔥 Feu donnent des bonus de points, 🚩 Hamster série porte des rubans de séries", de = "✨ Skins gehören dir für immer! 💰 Glücks- · 📜 Check-in- · 🔥 Feuerhamster geben Punktebonus, 🚩 Siegeshamster trägt Siegesschleifen", pt = "✨ As skins são suas para sempre! 💰 Sorte · 📜 Presença · 🔥 Fogo dão bônus de pontos, e 🚩 Hamster da sequência usa laços de vitória", ru = "✨ Скины ваши навсегда! 💰 Удача · 📜 Отметка · 🔥 Огненный дают бонусные очки, а 🚩 Хомяк-серия носит ленточки за серии", tw = "✨ 造型買一次永久擁有！💰 招財倉鼠 · 📜 簽到倉鼠 · 🔥 火焰倉鼠有積分獎勵，🚩 連勝倉鼠戴連勝絲帶"),
            tr("🦄 유니콘 햄스터는 팔지 않아요. 다이아 계급이 되면 무료!",
                "🦄 The Unicorn Hamster isn't for sale. Reach Diamond rank to get it free!",
                ja = "🦄 ユニコーンハムスターは非売品。ダイヤランクになれば無料！", zh = "🦄 独角兽仓鼠不出售，达到钻石等级即可免费获得！", th = "🦄 แฮมสเตอร์ยูนิคอร์นไม่ขาย ถึงระดับเพชรแล้วได้ฟรี!", vi = "🦄 Hamster Kỳ lân không bán. Lên hạng Kim cương để nhận miễn phí!", id = "🦄 Hamster Unicorn tidak dijual. Capai pangkat Berlian untuk dapat gratis!", hi = "🦄 यूनिकॉर्न हैम्स्टर बिक्री के लिए नहीं है। डायमंड रैंक पर पहुँचें और मुफ़्त पाएँ!", ar = "🦄 هامستر وحيد القرن ليس للبيع. ابلغ رتبة الماس لتحصل عليه مجانًا!", es = "🦄 El Hámster unicornio no se vende. ¡Llega al rango Diamante y consíguelo gratis!", fr = "🦄 Le Hamster licorne n’est pas à vendre. Atteins le rang Diamant pour l’avoir gratuitement !", de = "🦄 Den Einhorn-Hamster gibt’s nicht zu kaufen. Erreiche Diamant und hol ihn dir gratis!", pt = "🦄 O Hamster unicórnio não está à venda. Chegue ao rank Diamante e ganhe de graça!", ru = "🦄 Хомяк-единорог не продаётся. Достигните ранга «Алмаз» — и он ваш бесплатно!", tw = "🦄 獨角獸倉鼠不出售，達到鑽石等級即可免費獲得！"),
            tr("👆 산 캐릭터는 로비에서 내 캐릭터를 눌러 바로 바꿔요",
                "👆 Tap your character in the lobby to switch to one you own",
                ja = "👆 買ったキャラはロビーで自分のキャラをタップしてすぐ変更", zh = "👆 在大厅点你的角色即可换成已拥有的角色", th = "👆 แตะตัวละครในล็อบบี้เพื่อเปลี่ยนเป็นตัวที่มี", vi = "👆 Chạm nhân vật ở sảnh để đổi sang nhân vật bạn có", id = "👆 Ketuk karaktermu di lobi untuk ganti ke yang kamu punya", hi = "👆 अपने किरदार में बदलने के लिए लॉबी में किरदार को दबाएँ", ar = "👆 اضغط على شخصيتك في الردهة لتبدّلها بشخصية تملكها", es = "👆 Toca tu personaje en el vestíbulo para cambiar a otro que tengas", fr = "👆 Touche ton perso dans le lobby pour passer à un autre que tu possèdes", de = "👆 Tippe in der Lobby auf deine Figur, um zu einer anderen zu wechseln", pt = "👆 Toque no seu personagem no lobby para trocar por outro que você tem", ru = "👆 Нажмите на персонажа в лобби, чтобы сменить его на другого из ваших", tw = "👆 在大廳點你的角色即可換成已擁有的角色"),
        ),
        art = {
            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                listOf(Animal.LUCKY_CAT, Animal.PANDA, Animal.DRAGON, Animal.RABBIT, Animal.UNICORN).forEach { a ->
                    Critter(if (a.looksLikeCat) Side.CAT else Side.HAMSTER, Modifier.size(52.dp), skin = a, ribbons = if (a == Animal.RABBIT) 3 else 0)
                }
            }
        },
    ),
)

/**
 * 다 끝나면: 대전 방법 · 랭킹 · 상점 안내를 한 장씩 넘겨 본 뒤 보상 받기.
 * [canShop]이면 마지막 장에서 상점으로 바로 들어가 볼 수 있어요 ([onClaim]의 인자 true).
 */
@Composable
fun TutorialDone(
    alreadyRewarded: Boolean = false,
    canShop: Boolean = true,
    /** 로그인 전이면: 로그인하고 보상 받기 / 로그인 없이 AI와 연습 (둘 다 있을 때만 로비 버튼 대신 나옴) */
    onLogin: (() -> Unit)? = null,
    onPractice: (() -> Unit)? = null,
    onClaim: (toShop: Boolean) -> Unit,
) {
    val t = rememberInfiniteTransition(label = "tutDone")
    val glow by t.animateFloat(0.85f, 1.05f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "glow")
    val pages = remember { tutorialPages() }
    var page by remember { mutableIntStateOf(0) }
    val last = page == pages.lastIndex
    LaunchedEffect(page) { Track.tutorialInfo(page + 1) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xCC302040))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(20.dp)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF6EEFF))), RoundedCornerShape(28.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val p = pages[page]
            Text(p.emoji, fontSize = 44.sp)
            Text(p.title, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ui.primaryDark, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            p.art?.let { it(); Spacer(Modifier.height(6.dp)) }
            // 글이 길면 글만 스크롤 (아래 버튼은 늘 다 보이게)
            Column(Modifier.weight(1f, fill = false).heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                p.lines.forEach { line ->
                    Text(line, fontSize = 14.sp, color = Ui.text, lineHeight = 19.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            // 몇 번째 장인지 점으로
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pages.indices.forEach { i ->
                    Box(Modifier.size(8.dp).background(if (i == page) Ui.primary else Ui.text.copy(alpha = 0.2f), RoundedCornerShape(50)))
                }
            }
            Spacer(Modifier.height(12.dp))
            if (!last) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (page > 0) {
                        Box(
                            Modifier
                                .weight(1f)
                                .background(Color(0x14000000), RoundedCornerShape(50))
                                .clickable { page-- }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(tr("‹ 이전", "‹ Back", ja = "‹ 戻る", zh = "‹ 上一页", th = "‹ ย้อนกลับ", vi = "‹ Trước", id = "‹ Kembali", hi = "‹ पीछे", ar = "‹ رجوع", es = "‹ Atrás", fr = "‹ Retour", de = "‹ Zurück", pt = "‹ Voltar", ru = "‹ Назад", tw = "‹ 上一頁"), color = Ui.text, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                    }
                    Box(
                        Modifier
                            .weight(2f)
                            .background(Brush.horizontalGradient(listOf(Ui.primary, Ui.accent)), RoundedCornerShape(50))
                            .clickable { page++ }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(tr("다음 ›", "Next ›", ja = "次へ ›", zh = "下一页 ›", th = "ถัดไป ›", vi = "Tiếp ›", id = "Lanjut ›", hi = "आगे ›", ar = "التالي ›", es = "Siguiente ›", fr = "Suivant ›", de = "Weiter ›", pt = "Próximo ›", ru = "Далее ›", tw = "下一頁 ›"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp) }
                }
            } else {
                if (alreadyRewarded) {
                    // 이미 보상을 받은 계정: 보상 버튼은 비활성
                    Text(
                        tr("✅ 보상은 이미 받았어요", "✅ Reward already claimed", ja = "✅ 報酬は受け取り済み", zh = "✅ 奖励已领取", th = "✅ รับรางวัลไปแล้ว", vi = "✅ Đã nhận thưởng", id = "✅ Hadiah sudah diambil", hi = "✅ इनाम पहले ही ले लिया", ar = "✅ تم استلام المكافأة من قبل", es = "✅ Recompensa ya recibida", fr = "✅ Récompense déjà reçue", de = "✅ Belohnung schon abgeholt", pt = "✅ Recompensa já resgatada", ru = "✅ Награда уже получена", tw = "✅ 獎勵已領取"),
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.45f), textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().background(Color(0x14000000), RoundedCornerShape(50)).padding(vertical = 12.dp),
                    )
                } else {
                    Text(
                        tr("🎁 보상: 💰 +${TutorialScript.COINS} · 💖 +1", "🎁 Reward: 💰 +${TutorialScript.COINS} · 💖 +1", ja = "🎁 報酬：💰 +${TutorialScript.COINS} · 💖 +1", zh = "🎁 奖励：💰 +${TutorialScript.COINS} · 💖 +1", th = "🎁 รางวัล: 💰 +${TutorialScript.COINS} · 💖 +1", vi = "🎁 Thưởng: 💰 +${TutorialScript.COINS} · 💖 +1", id = "🎁 Hadiah: 💰 +${TutorialScript.COINS} · 💖 +1", hi = "🎁 इनाम: 💰 +${TutorialScript.COINS} · 💖 +1", ar = "🎁 المكافأة: 💰 +${TutorialScript.COINS} · 💖 +1", es = "🎁 Recompensa: 💰 +${TutorialScript.COINS} · 💖 +1", fr = "🎁 Récompense : 💰 +${TutorialScript.COINS} · 💖 +1", de = "🎁 Belohnung: 💰 +${TutorialScript.COINS} · 💖 +1", pt = "🎁 Recompensa: 💰 +${TutorialScript.COINS} · 💖 +1", ru = "🎁 Награда: 💰 +${TutorialScript.COINS} · 💖 +1", tw = "🎁 獎勵：💰 +${TutorialScript.COINS} · 💖 +1"),
                        fontSize = (16 * glow).sp, fontWeight = FontWeight.Black, color = Color(0xFFC88A00),
                    )
                }
                if (onLogin != null && onPractice != null) {
                    Spacer(Modifier.height(8.dp))
                    GuestDoneButtons(onLogin, onPractice)
                    return@Column
                }
                Spacer(Modifier.height(8.dp))
                val claim = if (alreadyRewarded) "" else tr("보상 받고 ", "Claim & ", ja = "報酬を受け取って", zh = "领取奖励并", th = "รับรางวัลแล้ว ", vi = "Nhận thưởng & ", id = "Ambil & ", hi = "लें और ", ar = "استلم و", es = "Recibir e ", fr = "Récupérer et ", de = "Abholen & ", pt = "Resgatar e ", ru = "Забрать и ", tw = "領取獎勵並")
                if (canShop) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Color(0xFFFFB300), Ui.primary, Ui.accent)), RoundedCornerShape(50))
                            .clickable { onClaim(true) }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "🛒 " + claim + tr("상점 들어가 보기", "visit the shop", ja = "ショップをのぞく", zh = "逛逛商店", th = "ไปดูร้านค้า", vi = "ghé cửa hàng", id = "kunjungi toko", hi = "दुकान देखें", ar = "زُر المتجر", es = "ir a la tienda", fr = "aller à la boutique", de = "zum Shop", pt = "ir à loja", ru = "в магазин", tw = "逛逛商店"),
                            color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (canShop) Modifier.background(Color(0x14000000), RoundedCornerShape(50))
                            else Modifier.background(Brush.horizontalGradient(listOf(Ui.primary, Ui.accent)), RoundedCornerShape(50)),
                        )
                        .clickable { onClaim(false) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        claim + tr("로비로", "back to lobby", ja = "ロビーへ", zh = "返回大厅", th = "กลับล็อบบี้", vi = "về sảnh", id = "kembali ke lobi", hi = "लॉबी पर लौटें", ar = "عُد إلى الردهة", es = "volver al vestíbulo", fr = "retour au lobby", de = "zur Lobby", pt = "voltar ao lobby", ru = "в лобби", tw = "返回大廳"),
                        color = if (canShop) Ui.text else Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp,
                    )
                }
            }
        }
    }
}

/** 🛒 튜토리얼에서 상점으로 들어오면 맨 위에 보여 주는 캐릭터 안내 */
@Composable
fun ShopTourCard(onDismiss: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF4D6), Color(0xFFF6EEFF))), RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        Text(tr("🎓 상점 둘러보기", "🎓 Shop tour", ja = "🎓 ショップ案内", zh = "🎓 商店导览", th = "🎓 ทัวร์ร้านค้า", vi = "🎓 Tham quan cửa hàng", id = "🎓 Tur toko", hi = "🎓 दुकान की सैर", ar = "🎓 جولة في المتجر", es = "🎓 Recorrido por la tienda", fr = "🎓 Visite de la boutique", de = "🎓 Shop-Tour", pt = "🎓 Tour pela loja", ru = "🎓 Экскурсия по магазину", tw = "🎓 商店導覽"), fontWeight = FontWeight.Black, fontSize = 18.sp, color = Ui.primaryDark)
        Spacer(Modifier.height(6.dp))
        listOf(
            tr("1️⃣ 🧪 아이템 탭: 💖 부활물약 · 🫧 뽁뽁이 · ✏️ 닉네임 변경권 · 🚀 ×3 부스터", "1️⃣ 🧪 Items tab: 💖 revive potions · 🫧 bubble wrap · ✏️ rename tickets · 🚀 x3 boosters",
                ja = "1️⃣ 🧪 アイテムタブ：💖 復活薬 · 🫧 プチプチ · ✏️ ニックネーム変更券 · 🚀 ×3ブースター", zh = "1️⃣ 🧪 道具页：💖 复活药水 · 🫧 泡泡膜 · ✏️ 改名券 · 🚀 ×3 加成", th = "1️⃣ 🧪 แท็บไอเทม: 💖 ยาชุบชีวิต · 🫧 บับเบิ้ลกันกระแทก · ✏️ ตั๋วเปลี่ยนชื่อ · 🚀 บูสเตอร์ x3", vi = "1️⃣ 🧪 Tab vật phẩm: 💖 thuốc hồi sinh · 🫧 màng bong bóng · ✏️ vé đổi tên · 🚀 tăng tốc x3", id = "1️⃣ 🧪 Tab item: 💖 ramuan hidup · 🫧 bubble wrap · ✏️ tiket ganti nama · 🚀 booster x3", hi = "1️⃣ 🧪 आइटम टैब: 💖 रिवाइव पोशन · 🫧 बबल रैप · ✏️ नाम टिकट · 🚀 x3 बूस्टर", ar = "1️⃣ 🧪 تبويب العناصر: 💖 جرعات الإحياء · 🫧 غلاف الفقاعات · ✏️ تذاكر تغيير الاسم · 🚀 معززات x3", es = "1️⃣ 🧪 Pestaña Objetos: 💖 pociones · 🫧 plástico de burbujas · ✏️ cupones de apodo · 🚀 potenciadores x3", fr = "1️⃣ 🧪 Onglet Objets : 💖 potions · 🫧 papier bulle · ✏️ tickets de pseudo · 🚀 boosts x3", de = "1️⃣ 🧪 Tab Items: 💖 Tränke · 🫧 Luftpolsterfolie · ✏️ Namenstickets · 🚀 x3-Booster", pt = "1️⃣ 🧪 Aba Itens: 💖 poções · 🫧 plástico-bolha · ✏️ cupons de apelido · 🚀 boosters x3", ru = "1️⃣ 🧪 Вкладка «Предметы»: 💖 зелья · 🫧 пупырка · ✏️ талоны ника · 🚀 бустеры x3", tw = "1️⃣ 🧪 道具頁：💖 復活藥水 · 🫧 泡泡紙 · ✏️ 改名券 · 🚀 ×3 加成"),
            tr("2️⃣ ✨ 스킨 탭에 캐릭터들! 🐹 햄스터는 무료, ✨ 스킨은 한 번 사면 계속", "2️⃣ Characters are in the ✨ Skins tab! 🐹 Hamster is free, ✨ skins are yours forever",
                ja = "2️⃣ ✨ スキンタブにキャラ！🐹 ハムスターは無料、✨ スキンは買い切り", zh = "2️⃣ 角色在 ✨ 皮肤页！🐹 仓鼠免费，✨ 皮肤买一次永久拥有", th = "2️⃣ ตัวละครอยู่ในแท็บ ✨ สกิน! 🐹 แฮมสเตอร์ฟรี ✨ สกินซื้อครั้งเดียวใช้ตลอด", vi = "2️⃣ Nhân vật ở tab ✨ Trang phục! 🐹 Hamster miễn phí, ✨ mua một lần dùng mãi", id = "2️⃣ Karakter ada di tab ✨ Skin! 🐹 Hamster gratis, ✨ skin milikmu selamanya", hi = "2️⃣ किरदार ✨ स्किन टैब में! 🐹 हैम्स्टर मुफ़्त, ✨ स्किन हमेशा आपकी", ar = "2️⃣ الشخصيات في تبويب ✨ المظاهر! 🐹 الهامستر مجاني و✨ المظاهر لك للأبد", es = "2️⃣ ¡Los personajes están en ✨ Aspectos! 🐹 El hámster es gratis y ✨ los aspectos son para siempre", fr = "2️⃣ Les persos sont dans l’onglet ✨ Skins ! 🐹 Le hamster est gratuit, ✨ les skins sont à vie", de = "2️⃣ Figuren im Tab ✨ Skins! 🐹 Hamster gratis, ✨ Skins gehören dir für immer", pt = "2️⃣ Personagens na aba ✨ Skins! 🐹 Hamster grátis, ✨ skins são para sempre", ru = "2️⃣ Персонажи во вкладке ✨ Скины! 🐹 Хомяк бесплатно, ✨ скины навсегда", tw = "2️⃣ 角色在 ✨ 造型頁！🐹 倉鼠免費，✨ 造型買一次永久擁有"),
            tr("3️⃣ 캐릭터를 누르면 능력(💰 보너스·리본 등)과 맞은 방울에 남는 흔적을 볼 수 있어요", "3️⃣ Tap a character to see its perks (💰 bonus, ribbons…) and the mark it leaves",
                ja = "3️⃣ キャラをタップすると能力（💰ボーナス・リボンなど）と残る跡が見られるよ", zh = "3️⃣ 点角色可查看能力（💰 奖励、缎带等）和留下的痕迹", th = "3️⃣ แตะตัวละครเพื่อดูความสามารถ (💰 โบนัส ริบบิ้น…) และร่องรอยที่ทิ้งไว้", vi = "3️⃣ Chạm nhân vật để xem khả năng (💰 thưởng, ruy băng…) và dấu vết để lại", id = "3️⃣ Ketuk karakter untuk lihat kemampuan (💰 bonus, pita…) dan jejaknya", hi = "3️⃣ किरदार दबाएँ और उसकी खूबियाँ (💰 बोनस, रिबन…) व निशान देखें", ar = "3️⃣ اضغط على شخصية لترى مزاياها (💰 مكافأة، شرائط…) والأثر الذي تتركه", es = "3️⃣ Toca un personaje para ver sus ventajas (💰 bonus, lazos…) y la marca que deja", fr = "3️⃣ Touche un perso pour voir ses atouts (💰 bonus, rubans…) et la trace qu’il laisse", de = "3️⃣ Tippe auf eine Figur für ihre Vorteile (💰 Bonus, Schleifen…) und ihre Spur", pt = "3️⃣ Toque num personagem para ver vantagens (💰 bônus, laços…) e a marca que deixa", ru = "3️⃣ Нажмите на персонажа, чтобы увидеть бонусы (💰, ленточки…) и его след", tw = "3️⃣ 點角色可查看能力（💰 獎勵、緞帶等）和留下的痕跡"),
            tr("4️⃣ ⏰ 시계 햄스터는 랜덤 매칭에서 상대 턴을 줄여요", "4️⃣ ⏰ Time Hamsters shorten your opponent's turn in random matches",
                ja = "4️⃣ ⏰ とけいハムスターはランダムマッチで相手のターンを短く", zh = "4️⃣ ⏰ 时间仓鼠在随机匹配中缩短对手回合", th = "4️⃣ ⏰ แฮมสเตอร์นาฬิกาทำให้ตาของคู่แข่งสั้นลงในจับคู่สุ่ม", vi = "4️⃣ ⏰ Hamster đồng hồ rút ngắn lượt đối thủ ở trận ngẫu nhiên", id = "4️⃣ ⏰ Hamster Waktu memperpendek giliran lawan di laga acak", hi = "4️⃣ ⏰ टाइम हैम्स्टर रैंडम मैच में विरोधी की बारी छोटी करते हैं", ar = "4️⃣ ⏰ هامستر الوقت يقصّر دور خصمك في المباريات العشوائية", es = "4️⃣ ⏰ Los hámsteres del tiempo acortan el turno de tu rival en partidas aleatorias", fr = "4️⃣ ⏰ Les hamsters du temps raccourcissent le tour de l’adversaire en match aléatoire", de = "4️⃣ ⏰ Zeithamster verkürzen im Zufallsmatch den Zug deines Gegners", pt = "4️⃣ ⏰ Hamsters do tempo encurtam o turno do rival em partidas aleatórias", ru = "4️⃣ ⏰ Хомяки времени сокращают ход соперника в случайных матчах", tw = "4️⃣ ⏰ 時間倉鼠在隨機配對中縮短對手回合"),
            tr("5️⃣ 산 캐릭터는 로비에서 내 캐릭터를 눌러 바꿀 수 있어요", "5️⃣ Tap your character in the lobby to switch to one you own",
                ja = "5️⃣ 買ったキャラはロビーで自分のキャラをタップして変更", zh = "5️⃣ 在大厅点你的角色即可更换已拥有的角色", th = "5️⃣ แตะตัวละครในล็อบบี้เพื่อเปลี่ยนเป็นตัวที่มี", vi = "5️⃣ Chạm nhân vật ở sảnh để đổi sang nhân vật bạn có", id = "5️⃣ Ketuk karaktermu di lobi untuk ganti ke yang kamu punya", hi = "5️⃣ अपने किरदार में बदलने के लिए लॉबी में किरदार को दबाएँ", ar = "5️⃣ اضغط على شخصيتك في الردهة لتبدّلها بشخصية تملكها", es = "5️⃣ Toca tu personaje en el vestíbulo para cambiar a otro que tengas", fr = "5️⃣ Touche ton perso dans le lobby pour passer à un autre que tu possèdes", de = "5️⃣ Tippe in der Lobby auf deine Figur, um zu einer anderen zu wechseln", pt = "5️⃣ Toque no seu personagem no lobby para trocar por outro que você tem", ru = "5️⃣ Нажмите на персонажа в лобби, чтобы сменить его на другого из ваших", tw = "5️⃣ 在大廳點你的角色即可更換已擁有的角色"),
        ).forEach { Text(it, fontSize = 13.sp, color = Ui.text, lineHeight = 18.sp, modifier = Modifier.padding(vertical = 2.dp)) }
        Spacer(Modifier.height(6.dp))
        Text(
            tr("알겠어요!", "Got it!", ja = "わかった！", zh = "知道了！", th = "รับแล้ว!", vi = "Đã nhận!", id = "Siap!", hi = "मिल गया!", ar = "تم!", es = "¡Genial!", fr = "Super !", de = "Danke!", pt = "Valeu!", ru = "Ура!", tw = "知道了！"),
            color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Ui.primary, Ui.accent)), RoundedCornerShape(50))
                .clickable(onClick = onDismiss)
                .padding(vertical = 10.dp),
        )
    }
}

/** 로그인 전에 끝낸 튜토리얼의 마지막 버튼 두 개 */
@Composable
private fun GuestDoneButtons(onLogin: () -> Unit, onPractice: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Color(0xFFFFB300), Ui.primary, Ui.accent)), RoundedCornerShape(50))
            .clickable(onClick = onLogin)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) { Text(GuestText.login, color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp, textAlign = TextAlign.Center) }
    Spacer(Modifier.height(8.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .background(Color(0x14000000), RoundedCornerShape(50))
            .clickable(onClick = onPractice)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(GuestText.practice, color = Ui.text, fontWeight = FontWeight.Black, fontSize = 15.sp, textAlign = TextAlign.Center) }
}

/** 로그인 전 안내 문구 */
internal object GuestText {
    val login: String get() = tr("🎁 로그인하고 보상 받기", "🎁 Sign in & claim reward",
        zh = "🎁 登录领取奖励", hi = "🎁 साइन इन करें और इनाम लें", es = "🎁 Inicia sesión y recibe el premio", fr = "🎁 Se connecter et récupérer", ar = "🎁 سجّل الدخول واستلم المكافأة", de = "🎁 Anmelden & Belohnung holen", pt = "🎁 Entrar e resgatar prêmio", ru = "🎁 Войти и забрать награду", ja = "🎁 ログインして報酬を受け取る", th = "🎁 เข้าสู่ระบบรับรางวัล", vi = "🎁 Đăng nhập nhận thưởng", id = "🎁 Masuk & ambil hadiah", tw = "🎁 登入領取獎勵")
    val practice: String get() = tr("🤖 로그인 없이 AI와 연습", "🤖 Practice vs AI, no sign-in",
        zh = "🤖 不登录，先和 AI 练习", hi = "🤖 बिना साइन इन AI से अभ्यास", es = "🤖 Practicar con la IA sin cuenta", fr = "🤖 S’entraîner contre l’IA sans compte", ar = "🤖 تدرّب ضد الذكاء الاصطناعي دون تسجيل", de = "🤖 Ohne Anmeldung gegen KI üben", pt = "🤖 Treinar com a IA sem entrar", ru = "🤖 Тренировка с ИИ без входа", ja = "🤖 ログインせずAIと練習", th = "🤖 ฝึกกับ AI โดยไม่ต้องเข้าสู่ระบบ", vi = "🤖 Luyện với AI, không cần đăng nhập", id = "🤖 Latihan lawan AI tanpa masuk", tw = "🤖 不登入，先和 AI 練習")
    val waiting: String get() = tr("🎁 로그인하면 튜토리얼 보상을 받아요!\n💰 +${TutorialScript.COINS} · 💖 +1", "🎁 Sign in to get your tutorial reward!\n💰 +${TutorialScript.COINS} · 💖 +1",
        zh = "🎁 登录即可领取教程奖励！\n💰 +${TutorialScript.COINS} · 💖 +1", hi = "🎁 ट्यूटोरियल का इनाम पाने के लिए साइन इन करें!\n💰 +${TutorialScript.COINS} · 💖 +1", es = "🎁 ¡Inicia sesión y recibe el premio del tutorial!\n💰 +${TutorialScript.COINS} · 💖 +1", fr = "🎁 Connecte-toi pour recevoir la récompense du tutoriel !\n💰 +${TutorialScript.COINS} · 💖 +1", ar = "🎁 سجّل الدخول لاستلام مكافأة الدرس!\n💰 +${TutorialScript.COINS} · 💖 +1", de = "🎁 Melde dich an und hol dir die Tutorial-Belohnung!\n💰 +${TutorialScript.COINS} · 💖 +1", pt = "🎁 Entre para receber o prêmio do tutorial!\n💰 +${TutorialScript.COINS} · 💖 +1", ru = "🎁 Войдите, чтобы получить награду за обучение!\n💰 +${TutorialScript.COINS} · 💖 +1", ja = "🎁 ログインするとチュートリアル報酬がもらえるよ！\n💰 +${TutorialScript.COINS} · 💖 +1", th = "🎁 เข้าสู่ระบบเพื่อรับรางวัลบทสอน!\n💰 +${TutorialScript.COINS} · 💖 +1", vi = "🎁 Đăng nhập để nhận thưởng hướng dẫn!\n💰 +${TutorialScript.COINS} · 💖 +1", id = "🎁 Masuk untuk ambil hadiah tutorial!\n💰 +${TutorialScript.COINS} · 💖 +1", tw = "🎁 登入即可領取教學獎勵！\n💰 +${TutorialScript.COINS} · 💖 +1")
    val noLogin: String get() = tr("로그인 없이도 🤖 AI 대전으로 연습할 수 있어요", "No sign-in needed to practice in 🤖 AI Battle",
        zh = "不登录也能在 🤖 AI 对战中练习", hi = "बिना साइन इन भी 🤖 AI मुकाबला में अभ्यास कर सकते हैं", es = "Puedes practicar en 🤖 Batalla contra IA sin iniciar sesión", fr = "Tu peux t’entraîner en 🤖 Combat contre l’IA sans te connecter", ar = "يمكنك التدرّب في 🤖 معركة ضد الذكاء الاصطناعي دون تسجيل الدخول", de = "Im 🤖 KI-Duell kannst du auch ohne Anmeldung üben", pt = "Dá para treinar na 🤖 Batalha contra IA sem entrar", ru = "В 🤖 бою с ИИ можно тренироваться без входа", ja = "ログインしなくても 🤖 AI対戦で練習できるよ", th = "ฝึกใน 🤖 แข่งกับ AI ได้โดยไม่ต้องเข้าสู่ระบบ", vi = "Không cần đăng nhập vẫn luyện được ở 🤖 Đấu với AI", id = "Bisa latihan di 🤖 Laga AI tanpa masuk", tw = "不登入也能在 🤖 AI 對戰中練習")
}

/** 로비: 처음 한 번 튜토리얼 권하기 */
@Composable
fun TutorialPrompt(onStart: () -> Unit, onLater: () -> Unit) {
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text(tr("🎓 1분 튜토리얼", "🎓 1-minute tutorial", ja = "🎓 1分チュートリアル", zh = "🎓 1分钟教程", th = "🎓 บทสอน 1 นาที", vi = "🎓 Hướng dẫn 1 phút", id = "🎓 Tutorial 1 menit", hi = "🎓 1 मिनट का ट्यूटोरियल", ar = "🎓 درس تعليمي في دقيقة", es = "🎓 Tutorial de 1 minuto", fr = "🎓 Tutoriel d’1 minute", de = "🎓 1-Minuten-Tutorial", pt = "🎓 Tutorial de 1 minuto", ru = "🎓 Обучение за 1 минуту", tw = "🎓 1分鐘教學"), fontWeight = FontWeight.Black, fontSize = 22.sp) },
        text = {
            Text(
                tr("방울 대전, 처음이세요? 따라 하면서 금방 배워요!\n끝까지 하면 💰 +${TutorialScript.COINS} · 💖 부활물약 +1 선물!",
                    "New to bubble battles? Learn by playing along!\nFinish it for 💰 +${TutorialScript.COINS} and a 💖 revive potion!",
                    ja = "バブル対戦は初めて？やりながらすぐ覚えられるよ！\n最後までやると 💰 +${TutorialScript.COINS} と 💖 復活薬をプレゼント！",
                    zh = "第一次玩泡泡对战？跟着做马上就会！\n完成可得 💰 +${TutorialScript.COINS} 和 💖 复活药水！", th = "เพิ่งเคยเล่นศึกฟองสบู่? เรียนรู้ด้วยการเล่นตาม!\nเล่นจบรับ 💰 +${TutorialScript.COINS} และ 💖 ยาชุบชีวิต!", vi = "Mới chơi đại chiến bong bóng? Vừa chơi vừa học nhé!\nHoàn thành để nhận 💰 +${TutorialScript.COINS} và 💖 thuốc hồi sinh!", id = "Baru main duel gelembung? Belajar sambil main!\nSelesaikan untuk dapat 💰 +${TutorialScript.COINS} dan 💖 ramuan hidup!", hi = "बबल बैटल में नए हैं? साथ खेलकर सीखें!\nपूरा करें और पाएँ 💰 +${TutorialScript.COINS} और 💖 रिवाइव पोशन!", ar = "جديد على معارك الفقاعات؟ تعلّم وأنت تلعب!\nأنهِه لتحصل على 💰 +${TutorialScript.COINS} و💖 جرعة إحياء!", es = "¿Nuevo en las batallas de burbujas? ¡Aprende jugando!\n¡Termínalo y gana 💰 +${TutorialScript.COINS} y una 💖 poción de revivir!", fr = "Nouveau dans les combats de bulles ? Apprends en jouant !\nTermine-le pour 💰 +${TutorialScript.COINS} et une 💖 potion de résurrection !", de = "Neu bei Blasenkämpfen? Lern es beim Spielen!\nSchaff es für 💰 +${TutorialScript.COINS} und einen 💖 Wiederbelebungstrank!", pt = "Novo nas batalhas de bolhas? Aprenda jogando!\nTermine e ganhe 💰 +${TutorialScript.COINS} e uma 💖 poção de reviver!", ru = "Впервые в пузырьковых битвах? Учитесь, играя!\nПройдите и получите 💰 +${TutorialScript.COINS} и 💖 зелье оживления!", tw = "第一次玩泡泡對戰？跟著做馬上就會！\n完成可得 💰 +${TutorialScript.COINS} 和 💖 復活藥水！"),
                fontSize = 15.sp, color = Ui.text,
            )
        },
        confirmButton = { TextButton(onClick = onStart) { Text(tr("시작하기!", "Start!", ja = "はじめる！", zh = "开始！", th = "เริ่ม!", vi = "Bắt đầu!", id = "Mulai!", hi = "शुरू!", ar = "ابدأ!", es = "¡Empezar!", fr = "C’est parti !", de = "Los!", pt = "Começar!", ru = "Начать!", tw = "開始！"), fontWeight = FontWeight.Black, color = Ui.primaryDark) } },
        dismissButton = { TextButton(onClick = onLater) { Text(tr("나중에", "Later", ja = "あとで", zh = "以后再说", th = "ไว้ทีหลัง", vi = "Để sau", id = "Nanti", hi = "बाद में", ar = "لاحقًا", es = "Luego", fr = "Plus tard", de = "Später", pt = "Depois", ru = "Позже", tw = "以後再說"), color = Ui.text.copy(alpha = 0.6f)) } },
    )
}
