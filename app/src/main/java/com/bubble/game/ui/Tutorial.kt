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
        0 -> if (!selected) tr("👆 내 방울(2마리)을 콕 눌러 골라요", "👆 Tap your bubble with 2 to pick it", ja = "👆 自分のバブル(2匹)をタップして選ぼう", zh = "👆 点一下自己的泡泡（2只）选中它", th = "👆 แตะฟองของคุณที่มี 2 เพื่อเลือก", vi = "👆 Chạm bong bóng có 2 của bạn để chọn", id = "👆 Ketuk gelembungmu yang berisi 2", hi = "👆 चुनने के लिए 2 वाले अपने बबल को दबाएँ", ar = "👆 اضغط على فقاعتك التي فيها 2 لاختيارها")
        else tr("👆 이제 상대 방울을 콕! 내 방울 수만큼 더해져요 (1+2=3)", "👆 Now tap a rival bubble! Your count gets added (1+2=3)", ja = "👆 相手のバブルをタップ！数が足されるよ (1+2=3)", zh = "👆 点对手的泡泡！会加上你的数量（1+2=3）", th = "👆 แตะฟองคู่แข่งเลย! จำนวนของคุณจะถูกบวกเข้าไป (1+2=3)", vi = "👆 Giờ chạm bong bóng đối thủ! Số của bạn được cộng vào (1+2=3)", id = "👆 Sekarang ketuk gelembung lawan! Jumlahmu ditambahkan (1+2=3)", hi = "👆 अब विरोधी के बबल को दबाएँ! आपकी गिनती जुड़ जाएगी (1+2=3)", ar = "👆 الآن اضغط على فقاعة الخصم! يُضاف عددك إليها (1+2=3)")
        1 -> if (!selected) tr("😮 상대도 공격했어요! 내 방울이 1+3=4로 커졌어요.\n👆 4마리 방울을 골라요", "😮 They attacked back! Your bubble grew to 1+3=4.\n👆 Pick your bubble with 4", ja = "😮 相手も攻撃してきた！自分のバブルが1+3=4に。\n👆 4匹のバブルを選んで", zh = "😮 对手也攻击了！你的泡泡变成 1+3=4。\n👆 选4只的泡泡", th = "😮 เขาโจมตีกลับ! ฟองของคุณกลายเป็น 1+3=4\n👆 เลือกฟองของคุณที่มี 4", vi = "😮 Họ đánh trả! Bong bóng của bạn thành 1+3=4.\n👆 Chọn bong bóng có 4 của bạn", id = "😮 Lawan balas menyerang! Gelembungmu jadi 1+3=4.\n👆 Pilih gelembungmu yang berisi 4", hi = "😮 उन्होंने पलटवार किया! आपका बबल 1+3=4 हो गया।\n👆 4 वाला अपना बबल चुनें", ar = "😮 ردّ الهجوم! صارت فقاعتك 1+3=4.\n👆 اختر فقاعتك التي فيها 4")
        else tr("👆 상대 3마리 방울을 콕! 3+4=7, 5 이상이면 💥 펑!", "👆 Tap their bubble with 3! 3+4=7, 5 or more = 💥 POP!", ja = "👆 相手の3匹のバブルをタップ！3+4=7、5以上で💥パン！", zh = "👆 点对手3只的泡泡！3+4=7，达到5就💥砰！", th = "👆 แตะฟองเขาที่มี 3! 3+4=7 ตั้งแต่ 5 ขึ้นไป = 💥 ป๊อป!", vi = "👆 Chạm bong bóng có 3 của họ! 3+4=7, từ 5 trở lên = 💥 BỤP!", id = "👆 Ketuk gelembung lawan berisi 3! 3+4=7, 5 atau lebih = 💥 POP!", hi = "👆 उनके 3 वाले बबल को दबाएँ! 3+4=7, 5 या ज़्यादा = 💥 फट!", ar = "👆 اضغط على فقاعتهم التي فيها 3! 3+4=7، و5 أو أكثر = 💥 انفجار!")
        2 -> if (!selected) tr("💥 앗, 상대가 내 방울을 터뜨렸어요!\n👆 남은 2마리 방울을 골라요", "💥 Oops, they popped your bubble!\n👆 Pick your remaining bubble with 2", ja = "💥 あっ、自分のバブルが割られた！\n👆 残った2匹のバブルを選んで", zh = "💥 哎呀，你的泡泡被打爆了！\n👆 选剩下的2只泡泡", th = "💥 แย่แล้ว เขาทำฟองคุณแตก!\n👆 เลือกฟองที่เหลือของคุณที่มี 2", vi = "💥 Ôi, họ làm vỡ bong bóng của bạn!\n👆 Chọn bong bóng còn lại có 2", id = "💥 Waduh, gelembungmu dipecahkan!\n👆 Pilih gelembungmu yang tersisa berisi 2", hi = "💥 अरे, उन्होंने आपका बबल फोड़ दिया!\n👆 2 वाला बचा हुआ बबल चुनें", ar = "💥 أوه، فجّروا فقاعتك!\n👆 اختر فقاعتك المتبقية التي فيها 2")
        else tr("✂️ 분할은 남은 방울이 짝수(2·4마리)이고 다른 방울이 비었을 때만 돼요. 한 판에 ${com.bubble.game.game.GameLogic.MAX_SPLITS}번까지!\n👆 아래 ✂️ 분할하기 버튼을 눌러요", "✂️ You can split only when the bubble is even (2 or 4) and the other is empty. Up to ${com.bubble.game.game.GameLogic.MAX_SPLITS} per game!\n👆 Tap the ✂️ Split button below", ja = "✂️ 分割できるのは残りが偶数(2·4匹)で、もう片方が空の時だけ。1試合${com.bubble.game.game.GameLogic.MAX_SPLITS}回まで！\n👆 下の✂️分割ボタンをタップ", zh = "✂️ 只有剩下的泡泡是偶数（2或4只）且另一个为空时才能分裂，每局最多${com.bubble.game.game.GameLogic.MAX_SPLITS}次！\n👆 点下面的 ✂️ 分裂按钮", th = "✂️ แยกได้เฉพาะตอนฟองเป็นจำนวนคู่ (2 หรือ 4) และอีกฟองว่าง สูงสุด ${com.bubble.game.game.GameLogic.MAX_SPLITS} ครั้งต่อเกม!\n👆 แตะปุ่ม ✂️ แยก ด้านล่าง", vi = "✂️ Chỉ chia được khi bong bóng là số chẵn (2 hoặc 4) và cái kia trống. Tối đa ${com.bubble.game.game.GameLogic.MAX_SPLITS} lần mỗi trận!\n👆 Nhấn nút ✂️ Chia bên dưới", id = "✂️ Belah hanya bisa saat gelembung genap (2 atau 4) dan yang lain kosong. Maks ${com.bubble.game.game.GameLogic.MAX_SPLITS} per laga!\n👆 Ketuk tombol ✂️ Belah di bawah", hi = "✂️ बाँट तभी सकते हैं जब बबल सम (2 या 4) हो और दूसरा खाली हो। हर गेम में अधिकतम ${com.bubble.game.game.GameLogic.MAX_SPLITS}!\n👆 नीचे ✂️ बाँटें बटन दबाएँ", ar = "✂️ يمكنك التقسيم فقط عندما تكون الفقاعة زوجية (2 أو 4) والأخرى فارغة. حتى ${com.bubble.game.game.GameLogic.MAX_SPLITS} في كل مباراة!\n👆 اضغط زر ✂️ تقسيم بالأسفل")
        3 -> tr("😱 또 터졌어요! 💖 부활물약이면 터진 방울을 1마리로 살려요.\n물약은 상점에서 사는 소모품이라 쓰면 1개 없어져요 (지금은 연습용!)\n👆 아래 💖 버튼을 눌러요", "😱 Popped again! A 💖 revive potion brings it back with 1.\nPotions are consumables bought in the shop, used up when you drink one (this one is for practice!)\n👆 Tap the 💖 button below", ja = "😱 また割られた！💖 復活薬で1匹に戻せるよ。\n復活薬はショップで買う消耗品で、使うと1個なくなるよ（今は練習用！）\n👆 下の💖ボタンをタップ", zh = "😱 又被打爆了！💖 复活药水能让它以1只复活。\n药水是在商店购买的消耗品，用一次少一个（这次是练习用的！）\n👆 点下面的 💖 按钮", th = "😱 แตกอีกแล้ว! 💖 ยาชุบชีวิตทำให้กลับมาพร้อม 1\nยาเป็นของใช้แล้วหมดที่ซื้อในร้านค้า ดื่มแล้วหมด (ขวดนี้ไว้ฝึก!)\n👆 แตะปุ่ม 💖 ด้านล่าง", vi = "😱 Lại vỡ rồi! 💖 Thuốc hồi sinh đưa nó trở lại với 1.\nThuốc là vật phẩm tiêu hao mua ở cửa hàng, dùng là hết (chai này để tập!)\n👆 Nhấn nút 💖 bên dưới", id = "😱 Pecah lagi! 💖 Ramuan hidup mengembalikannya dengan 1.\nRamuan dibeli di toko dan habis saat diminum (yang ini untuk latihan!)\n👆 Ketuk tombol 💖 di bawah", hi = "😱 फिर फट गया! 💖 रिवाइव पोशन उसे 1 के साथ वापस लाता है।\nपोशन दुकान से खरीदी जाने वाली उपभोग्य चीज़ है, पीने पर खत्म होती है (यह वाली अभ्यास के लिए है!)\n👆 नीचे 💖 बटन दबाएँ", ar = "😱 انفجرت مرة أخرى! 💖 جرعة الإحياء تعيدها بـ 1.\nالجرعات مواد استهلاكية تُشترى من المتجر وتنفد عند شربها (هذه للتدريب!)\n👆 اضغط زر 💖 بالأسفل")
        4 -> if (!selected) tr("😤 또 터졌지만 괜찮아요! 상대도 4마리 하나뿐.\n👆 남은 1마리 방울을 골라요", "😤 Popped again, but it's fine! They only have one bubble of 4.\n👆 Pick your bubble with 1", ja = "😤 また割られたけど大丈夫！相手も4匹のバブル1つだけ。\n👆 残った1匹のバブルを選んで", zh = "😤 又被打爆了，没关系！对手也只剩一个4只的泡泡。\n👆 选剩下的1只泡泡", th = "😤 แตกอีกแล้ว แต่ไม่เป็นไร! เขาเหลือฟองเดียวที่มี 4\n👆 เลือกฟองของคุณที่มี 1", vi = "😤 Lại vỡ, nhưng không sao! Họ chỉ còn một bong bóng có 4.\n👆 Chọn bong bóng có 1 của bạn", id = "😤 Pecah lagi, tapi tak apa! Lawan cuma punya satu gelembung berisi 4.\n👆 Pilih gelembungmu yang berisi 1", hi = "😤 फिर फट गया, पर कोई बात नहीं! उनके पास 4 वाला सिर्फ़ एक बबल है।\n👆 1 वाला अपना बबल चुनें", ar = "😤 انفجرت مجددًا، لكن لا بأس! لديهم فقاعة واحدة فيها 4 فقط.\n👆 اختر فقاعتك التي فيها 1")
        else tr("👆 상대 4마리 방울을 콕! 4+1=5 💥 펑! 다 터뜨리면 승리!", "👆 Tap their bubble with 4! 4+1=5 💥 POP! Pop them all to win!", ja = "👆 相手の4匹のバブルをタップ！4+1=5 💥パン！全部割れば勝ち！", zh = "👆 点对手4只的泡泡！4+1=5 💥砰！全部打爆就赢了！", th = "👆 แตะฟองเขาที่มี 4! 4+1=5 💥 ป๊อป! ทำแตกหมดเพื่อชนะ!", vi = "👆 Chạm bong bóng có 4 của họ! 4+1=5 💥 BỤP! Làm vỡ hết để thắng!", id = "👆 Ketuk gelembung lawan berisi 4! 4+1=5 💥 POP! Pecahkan semua untuk menang!", hi = "👆 उनके 4 वाले बबल को दबाएँ! 4+1=5 💥 फट! सबको फोड़ो और जीतो!", ar = "👆 اضغط على فقاعتهم التي فيها 4! 4+1=5 💥 انفجار! فجّرها كلها لتفوز!")
        else -> ""
    }

    /** 첫 단계: 💬로 👋 인사하기 */
    fun greetText(): String = tr("👋 대전 시작! 먼저 상대에게 인사해 볼까요?\n👆 오른쪽 위 💬 버튼을 누르고 👋 안녕!을 골라요", "👋 The battle begins! Say hi to your opponent first.\n👆 Tap 💬 at the top right and pick 👋 Hi!", ja = "👋 対戦スタート！まず相手にあいさつしよう\n👆 右上の💬をタップして👋やあ！を選んでね", zh = "👋 对战开始！先和对手打个招呼吧\n👆 点右上角的 💬，选 👋 你好！", th = "👋 เริ่มแข่งแล้ว! ทักทายคู่แข่งก่อนกัน\n👆 แตะ 💬 มุมขวาบน แล้วเลือก 👋 หวัดดี!", vi = "👋 Trận đấu bắt đầu! Hãy chào đối thủ trước nhé\n👆 Nhấn 💬 góc trên bên phải rồi chọn 👋 Xin chào!", id = "👋 Laga dimulai! Sapa lawanmu dulu, yuk\n👆 Ketuk 💬 di kanan atas lalu pilih 👋 Hai!", hi = "👋 मुकाबला शुरू! पहले विरोधी को नमस्ते कहें।\n👆 ऊपर दाईं ओर 💬 दबाएँ और 👋 नमस्ते चुनें!", ar = "👋 بدأت المباراة! قل مرحبًا لخصمك أولًا.\n👆 اضغط 💬 أعلى اليمين واختر 👋 مرحبًا!")

    /** 인사 단계까지 센 전체 단계 수 */
    val totalSteps: Int get() = moves.size + 1

    /** 상대 차례에 보여 줄 말 */
    fun opponentText(): String = tr("🤔 이번엔 상대 차례! 상대도 나를 공격해요…", "🤔 Their turn now! They attack you too…", ja = "🤔 今度は相手の番！相手も攻撃してくるよ…", zh = "🤔 轮到对手了！对手也会攻击你…", th = "🤔 ตาเขาแล้ว! เขาก็โจมตีคุณเหมือนกัน…", vi = "🤔 Đến lượt họ! Họ cũng tấn công bạn…", id = "🤔 Giliran lawan! Dia juga menyerangmu…", hi = "🤔 अब उनकी बारी! वे भी आप पर हमला करते हैं…", ar = "🤔 الآن دورهم! سيهاجمونك أيضًا…")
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
        target?.let { centers[it] }?.let { c ->
            val p = c - layerOrigin
            // 버튼은 작으니 손가락을 조금 더 가까이
            val gap = if (target == "split" || target == "revive" || target == "emote") 2 else 10
            Text(
                "👆", fontSize = 52.sp,
                modifier = Modifier.offset {
                    IntOffset((p.x - with(density) { 18.dp.toPx() }).toInt(), (p.y + with(density) { (gap + bob * 14).dp.toPx() }).toInt())
                },
            )
        }
        Column(
            Modifier.fillMaxWidth().statusBarsPadding().padding(top = 290.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                // 인사 단계가 1번, 방울 단계는 2번부터
                (if (greet) 1 else step + 2).let { n -> val total = TutorialScript.totalSteps
                tr("🎓 튜토리얼 $n/$total", "🎓 Tutorial $n/$total", ja = "🎓 チュートリアル $n/$total", zh = "🎓 教程 $n/$total", th = "🎓 บทสอน $n/$total", vi = "🎓 Hướng dẫn $n/$total", id = "🎓 Tutorial $n/$total", hi = "🎓 ट्यूटोरियल ${n}/${total}", ar = "🎓 الدرس التعليمي ${n}/${total}") },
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
            tr("건너뛰기 ›", "Skip ›", ja = "スキップ ›", zh = "跳过 ›", th = "ข้าม ›", vi = "Bỏ qua ›", id = "Lewati ›", hi = "छोड़ें ›", ar = "تخطَّ ›"),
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

/** 끝난 뒤 안내 한 장: 제목 + 줄들 (+ 그림) */
private class TutorialPage(val emoji: String, val title: String, val lines: List<String>, val art: (@Composable () -> Unit)? = null)

private fun tutorialPages(): List<TutorialPage> = listOf(
    TutorialPage(
        "🎉", tr("승리! 기본은 끝!", "Victory! You know the basics!", ja = "勝利！基本はばっちり！", zh = "胜利！基础学会了！", th = "ชนะ! คุณรู้พื้นฐานแล้ว!", vi = "Chiến thắng! Bạn đã nắm cơ bản!", id = "Menang! Kamu sudah paham dasarnya!", hi = "जीत! आपने बुनियादी बातें सीख लीं!", ar = "فوز! تعلّمت الأساسيات!"),
        listOf(
            tr("⚔️ 공격하면 상대 방울에 더해져요. 상대도 똑같이 나를 공격해요",
                "⚔️ Attacking adds to their bubble. They attack you the same way",
                ja = "⚔️ 攻撃すると相手のバブルに足される。相手も同じように攻撃してくるよ", zh = "⚔️ 攻击会加到对手的泡泡上，对手也会这样攻击你", th = "⚔️ โจมตีคือการบวกเข้าฟองของเขา เขาก็โจมตีคุณแบบเดียวกัน", vi = "⚔️ Tấn công là cộng vào bong bóng của họ. Họ cũng tấn công bạn như vậy", id = "⚔️ Menyerang berarti menambah ke gelembung lawan. Lawan juga menyerangmu begitu", hi = "⚔️ हमला करने पर आपकी गिनती उनके बबल में जुड़ती है। वे भी ऐसे ही हमला करते हैं", ar = "⚔️ الهجوم يضيف عددك إلى فقاعتهم. وهم يهاجمونك بالطريقة نفسها"),
            tr("💥 5마리 이상이 되면 펑! 방울 2개가 다 터지면 져요",
                "💥 5 or more = POP! Lose both bubbles and you lose",
                ja = "💥 5匹以上でパン！バブルが2つとも割れたら負け", zh = "💥 达到5只就砰！两个泡泡都破了就输了", th = "💥 5 ขึ้นไป = ป๊อป! ฟองหมดทั้ง 2 คือแพ้", vi = "💥 Từ 5 trở lên = BỤP! Mất cả 2 bong bóng là thua", id = "💥 5 atau lebih = POP! Kedua gelembung habis berarti kalah", hi = "💥 5 या ज़्यादा = फट! दोनों बबल गए तो आप हारे", ar = "💥 5 أو أكثر = انفجار! إذا خسرت الفقاعتين تخسر"),
            tr("✂️ 분할: 남은 방울이 짝수(2·4마리)이고 다른 방울이 0일 때만 반으로 나눠요. 한 판에 ${com.bubble.game.game.GameLogic.MAX_SPLITS}번까지!",
                "✂️ Split: only when your bubble is even (2 or 4) and the other is empty, halve it. Up to ${com.bubble.game.game.GameLogic.MAX_SPLITS} per game!",
                ja = "✂️ 分割：残りが偶数(2·4匹)で、もう片方が0の時だけ半分に。1試合${com.bubble.game.game.GameLogic.MAX_SPLITS}回まで！", zh = "✂️ 分裂：只有剩下的泡泡是偶数（2或4只）且另一个为0时才能对半分，每局最多${com.bubble.game.game.GameLogic.MAX_SPLITS}次！", th = "✂️ แยก: เฉพาะตอนฟองเป็นจำนวนคู่ (2 หรือ 4) และอีกฟองว่าง แบ่งครึ่ง สูงสุด ${com.bubble.game.game.GameLogic.MAX_SPLITS} ครั้งต่อเกม!", vi = "✂️ Chia: chỉ khi bong bóng là số chẵn (2 hoặc 4) và cái kia trống, chia đôi. Tối đa ${com.bubble.game.game.GameLogic.MAX_SPLITS} lần mỗi trận!", id = "✂️ Belah: hanya saat gelembung genap (2 atau 4) dan yang lain kosong, bagi dua. Maks ${com.bubble.game.game.GameLogic.MAX_SPLITS} per laga!", hi = "✂️ बाँटना: सिर्फ़ तब जब आपका बबल सम (2 या 4) हो और दूसरा खाली हो, उसे आधा करें। हर गेम में अधिकतम ${com.bubble.game.game.GameLogic.MAX_SPLITS}!", ar = "✂️ التقسيم: فقط عندما تكون فقاعتك زوجية (2 أو 4) والأخرى فارغة، قسّمها نصفين. حتى ${com.bubble.game.game.GameLogic.MAX_SPLITS} في كل مباراة!"),
            tr("💖 부활물약: 상점에서 사는 소모품이에요. 쓸 때마다 1개씩 없어지고, 터진 방울을 1마리로 살려요. 한 판 최대 ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME}번 (랜덤 매칭 1번)",
                "💖 Revive potion: a consumable you buy in the shop. Each use spends one and brings a popped bubble back with 1. Up to ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} per game (1 in random matches)",
                ja = "💖 復活薬：ショップで買う消耗品。使うたびに1個減り、割れたバブルを1匹で復活。1試合最大${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME}回（ランダムは1回）", zh = "💖 复活药水：在商店购买的消耗品，每用一次少一个，让破掉的泡泡以1只复活。每局最多${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME}次（随机匹配1次）", th = "💖 ยาชุบชีวิต: ของใช้แล้วหมดที่ซื้อในร้านค้า ใช้ครั้งละ 1 ทำให้ฟองที่แตกกลับมาพร้อม 1 สูงสุด ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} ครั้งต่อเกม (จับคู่สุ่ม 1 ครั้ง)", vi = "💖 Thuốc hồi sinh: vật phẩm tiêu hao mua ở cửa hàng. Mỗi lần dùng 1 chai để đưa bong bóng đã vỡ trở lại với 1. Tối đa ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} lần mỗi trận (1 ở trận ngẫu nhiên)", id = "💖 Ramuan hidup: barang habis pakai dari toko. Tiap pakai menghabiskan satu dan mengembalikan gelembung pecah dengan 1. Maks ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} per laga (1 di laga acak)", hi = "💖 रिवाइव पोशन: दुकान से खरीदी जाने वाली उपभोग्य चीज़। हर इस्तेमाल पर एक खर्च होता है और फटा बबल 1 के साथ लौटता है। हर गेम में अधिकतम ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} (रैंडम मैच में 1)", ar = "💖 جرعة الإحياء: مادة استهلاكية تُشترى من المتجر. كل استخدام يستهلك واحدة ويعيد فقاعة منفجرة بـ 1. حتى ${com.bubble.game.game.Shop.MAX_REVIVES_PER_GAME} في كل مباراة (1 في المباريات العشوائية)"),
            tr("⏱ 온라인 대전은 한 턴 ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000}초! 시간을 넘기면 패배예요",
                "⏱ Online turns are ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000}s. Run out of time and you lose!",
                ja = "⏱ オンライン対戦は1ターン${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000}秒！時間切れで負け", zh = "⏱ 在线对战每回合${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000}秒，超时判负！", th = "⏱ ออนไลน์ตาละ ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} วิ หมดเวลาคือแพ้!", vi = "⏱ Mỗi lượt online ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000}s. Hết giờ là thua!", id = "⏱ Giliran online ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} dtk. Waktu habis berarti kalah!", hi = "⏱ ऑनलाइन बारी ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} सेकंड की है। समय खत्म तो आप हारे!", ar = "⏱ الدور عبر الإنترنت ${com.bubble.game.data.OnlineRepository.TURN_LIMIT_MS / 1000} ث. إذا نفد الوقت تخسر!"),
        ),
    ),
    TutorialPage(
        "🎮", tr("이렇게 대전해요", "Ways to play", ja = "対戦のしかた", zh = "对战方式", th = "วิธีแข่ง", vi = "Các cách chơi", id = "Cara bermain", hi = "खेलने के तरीके", ar = "طرق اللعب"),
        listOf(
            tr("🎲 랜덤 매칭: 전 세계의 모르는 상대와 1:1! 이기면 +${com.bubble.game.data.OnlineRepository.WIN_POINTS}점, 지면 -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}점",
                "🎲 Random Match: 1:1 with a stranger anywhere in the world! Win +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, lose -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}",
                ja = "🎲 ランダムマッチ：世界のだれかと1対1！勝ち +${com.bubble.game.data.OnlineRepository.WIN_POINTS}点、負け -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}点", zh = "🎲 随机匹配：和世界各地的陌生人 1:1！胜 +${com.bubble.game.data.OnlineRepository.WIN_POINTS}，负 -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", th = "🎲 จับคู่สุ่ม: 1:1 กับคนแปลกหน้าทั่วโลก! ชนะ +${com.bubble.game.data.OnlineRepository.WIN_POINTS} แพ้ -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", vi = "🎲 Ghép ngẫu nhiên: 1:1 với người lạ khắp thế giới! Thắng +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, thua -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", id = "🎲 Laga Acak: 1:1 dengan orang asing di seluruh dunia! Menang +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, kalah -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", hi = "🎲 रैंडम मैच: दुनिया में कहीं के भी अजनबी से 1:1! जीत +${com.bubble.game.data.OnlineRepository.WIN_POINTS}, हार -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}", ar = "🎲 مباراة عشوائية: 1:1 مع غريب من أي مكان في العالم! فوز +${com.bubble.game.data.OnlineRepository.WIN_POINTS}، خسارة -${com.bubble.game.data.OnlineRepository.LOSE_POINTS}"),
            tr("🔁 10초 안에 상대가 없으면 AI(보통)와 먼저 대결해요. 이 판은 져도 감점 없고, 그동안에도 10분까지 사람을 찾다가 나타나면 바로 넘어가요",
                "🔁 No opponent in 10s? You play the Normal AI first — no points lost if you lose. We keep looking for up to 10 min and switch you over as soon as someone shows up",
                zh = "🔁 10 秒内没有对手就先和 AI（普通）对战，输了也不扣分。期间最多 10 分钟继续找真人，一出现就立刻切换", hi = "🔁 10 सेकंड में विरोधी नहीं मिला तो पहले AI (सामान्य) से खेलें — हारने पर अंक नहीं कटेंगे। 10 मिनट तक खोज जारी रहती है और कोई आते ही आप वहाँ चले जाते हैं", es = "🔁 ¿Sin rival en 10 s? Juegas primero contra la IA (Normal) y, si pierdes, no pierdes puntos. Seguimos buscando hasta 10 min y te cambiamos en cuanto aparezca alguien", fr = "🔁 Pas d’adversaire en 10 s ? Tu joues d’abord contre l’IA (Normal), sans perte de points si tu perds. On cherche encore jusqu’à 10 min et on te bascule dès que quelqu’un arrive", ar = "🔁 لا خصم خلال 10 ث؟ تلعب أولًا ضد الذكاء الاصطناعي (عادي) دون خسارة نقاط إن خسرت. نواصل البحث حتى 10 دقائق وننقلك فور ظهور أحد", de = "🔁 Kein Gegner in 10 s? Du spielst zuerst gegen die KI (Normal) – ohne Punktverlust bei einer Niederlage. Wir suchen bis zu 10 Min. weiter und wechseln, sobald jemand kommt", pt = "🔁 Sem rival em 10 s? Você joga antes contra a IA (Normal), sem perder pontos se perder. Seguimos procurando por até 10 min e trocamos assim que alguém aparecer", ru = "🔁 Нет соперника за 10 с? Сначала играете с ИИ (Нормально) — без потери очков при поражении. Поиск идёт ещё до 10 минут, и как только кто-то найдётся, вас переключат", ja = "🔁 10秒以内に相手がいなければ、まずAI（ふつう）と対戦。負けても減点なし。その間も最大10分まで人をさがし、見つかったらすぐ移ります", th = "🔁 ไม่มีคู่แข่งใน 10 วิ? เล่นกับ AI (ปกติ) ไปก่อน แพ้ก็ไม่เสียแต้ม ระหว่างนั้นจะหาคนต่อได้ถึง 10 นาที เจอเมื่อไหร่ย้ายไปทันที", vi = "🔁 Không có đối thủ trong 10s? Bạn đấu AI (Thường) trước, thua cũng không bị trừ điểm. Vẫn tìm người tới 10 phút và chuyển ngay khi có người", id = "🔁 Tak ada lawan dalam 10 dtk? Kamu lawan AI (Normal) dulu, kalah pun poin tidak berkurang. Pencarian berlanjut hingga 10 menit dan langsung pindah begitu ada orang"),
            tr("👫 친구와 대전: 링크를 보내면 친구가 눌러 바로 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS}점)",
                "👫 Battle a Friend: send a link, they tap it, and you're 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})",
                ja = "👫 友だちと対戦：リンクを送ればタップですぐ1対1！（+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS}点）", zh = "👫 好友对战：发送链接，好友点开马上 1:1！（+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS}）", th = "👫 แข่งกับเพื่อน: ส่งลิงก์ เพื่อนแตะ แล้วแข่ง 1:1 เลย! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", vi = "👫 Đấu bạn bè: gửi link, bạn nhấn vào là đấu 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", id = "👫 Tanding Teman: kirim link, teman mengetuknya, langsung 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", hi = "👫 दोस्त से मुकाबला: लिंक भेजें, वे दबाएँ, और आप 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})", ar = "👫 مباراة صديق: أرسل رابطًا، يضغطه، وتلعبان 1:1! (+${com.bubble.game.data.OnlineRepository.FRIEND_WIN_POINTS} / -${com.bubble.game.data.OnlineRepository.FRIEND_LOSE_POINTS})"),
            tr("🤖 AI 대전: ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} 중에 골라 언제든! 로그인하면 점수도 걸려요",
                "🤖 AI Battle: pick ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} and play anytime! Sign in to earn points too",
                ja = "🤖 AI対戦：${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} から選んでいつでも！ログインすればポイントも", zh = "🤖 AI 对战：从 ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} 中选择，随时开打！登录后还能得分", th = "🤖 แข่งกับ AI: เลือก ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} แล้วเล่นได้ทุกเมื่อ! เข้าสู่ระบบเพื่อรับแต้มด้วย", vi = "🤖 Đấu AI: chọn ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} và chơi bất cứ lúc nào! Đăng nhập để nhận điểm nữa", id = "🤖 Laga AI: pilih ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} dan main kapan saja! Masuk untuk dapat poin juga", hi = "🤖 AI मुकाबला: ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} चुनें और कभी भी खेलें! साइन इन करने पर अंक भी मिलते हैं", ar = "🤖 مباراة الذكاء الاصطناعي: اختر ${com.bubble.game.game.AiLevel.entries.joinToString(" · ") { it.label }} والعب في أي وقت! سجّل الدخول لتكسب نقاطًا أيضًا"),
            tr("💬 온라인 대전 중엔 오른쪽 위 💬 버튼으로 이모지를 보낼 수 있어요 (👋 안녕 · ⏰ 빨리빨리 · 👍 나이스 · 😱 으악). 상대 이모지는 🔇로 끌 수 있어요",
                "💬 In online battles, tap 💬 at the top right to send an emote (👋 Hi · ⏰ Hurry · 👍 Nice · 😱 Yikes). Mute your opponent's with 🔇",
                zh = "💬 在线对战时点右上角 💬 发送表情（👋 你好 · ⏰ 快点 · 👍 漂亮 · 😱 啊啊）。可用 🔇 屏蔽对手的表情", hi = "💬 ऑनलाइन मैच में ऊपर दाईं ओर 💬 दबाकर इमोजी भेजें (👋 नमस्ते · ⏰ जल्दी · 👍 बढ़िया · 😱 अरे)। 🔇 से विरोधी के इमोजी बंद करें", es = "💬 En partidas online, toca 💬 arriba a la derecha para enviar un emoji (👋 Hola · ⏰ Prisa · 👍 Bien · 😱 Ay). Silencia los del rival con 🔇", fr = "💬 En ligne, touche 💬 en haut à droite pour envoyer un émoji (👋 Salut · ⏰ Vite · 👍 Bien joué · 😱 Aïe). Masque ceux de l’adversaire avec 🔇", ar = "💬 في المباريات عبر الإنترنت، اضغط 💬 أعلى اليمين لإرسال رمز (👋 مرحبًا · ⏰ أسرع · 👍 رائع · 😱 يا إلهي). اكتم رموز الخصم بـ 🔇", de = "💬 Online tippst du oben rechts auf 💬, um ein Emoji zu senden (👋 Hallo · ⏰ Schneller · 👍 Stark · 😱 Oh nein). Mit 🔇 blendest du die des Gegners aus", pt = "💬 Online, toque em 💬 no canto superior direito para enviar um emoji (👋 Oi · ⏰ Anda · 👍 Boa · 😱 Ai). Silencie os do rival com 🔇", ru = "💬 В онлайн-боях нажмите 💬 справа вверху, чтобы отправить эмодзи (👋 Привет · ⏰ Быстрее · 👍 Отлично · 😱 Ой). Скрыть эмодзи соперника — 🔇", ja = "💬 オンライン対戦では右上の 💬 でスタンプを送れるよ（👋 やあ · ⏰ はやく · 👍 ナイス · 😱 うわっ）。相手のスタンプは 🔇 で非表示に", th = "💬 ตอนแข่งออนไลน์ แตะ 💬 มุมขวาบนเพื่อส่งอีโมจิ (👋 หวัดดี · ⏰ เร็วๆ · 👍 เยี่ยม · 😱 ว้าย) ปิดอีโมจิของคู่แข่งได้ด้วย 🔇", vi = "💬 Khi đấu online, nhấn 💬 góc trên bên phải để gửi biểu cảm (👋 Chào · ⏰ Nhanh lên · 👍 Hay quá · 😱 Úi). Tắt biểu cảm đối thủ bằng 🔇", id = "💬 Saat laga online, ketuk 💬 di kanan atas untuk kirim emoji (👋 Hai · ⏰ Cepat · 👍 Mantap · 😱 Waduh). Bisukan emoji lawan dengan 🔇"),
            tr("💡 처음엔 AI 쉬움으로 연습하고, 자신 있으면 랜덤 매칭에 도전해 보세요!",
                "💡 Warm up against the Easy AI, then try a Random Match when you're ready!",
                ja = "💡 まずはAIのやさしいで練習して、自信がついたらランダムマッチへ！", zh = "💡 先和简单 AI 练习，有信心了再挑战随机匹配！", th = "💡 อุ่นเครื่องกับ AI ง่ายก่อน พร้อมแล้วค่อยลองจับคู่สุ่ม!", vi = "💡 Khởi động với AI Dễ, sẵn sàng rồi thử trận ngẫu nhiên!", id = "💡 Pemanasan lawan AI Mudah, lalu coba Laga Acak saat siap!", hi = "💡 आसान AI से अभ्यास करें, फिर तैयार होने पर रैंडम मैच आज़माएँ!", ar = "💡 تمرّن ضد الذكاء الاصطناعي السهل، ثم جرّب مباراة عشوائية عندما تكون مستعدًا!"),
        ),
    ),
    TutorialPage(
        "🏆", tr("랭킹과 계급", "Rankings & ranks", ja = "ランキングとランク", zh = "排行榜与等级", th = "อันดับและระดับ", vi = "Xếp hạng & hạng", id = "Peringkat & pangkat", hi = "रैंकिंग और रैंक", ar = "الترتيب والرتب"),
        listOf(
            tr("📈 이기면 점수가 올라 로비의 🏆 누적 랭킹에 올라가요 (1분마다 갱신)",
                "📈 Wins raise your score and your spot on the lobby 🏆 all-time leaderboard (updates every minute)",
                ja = "📈 勝つとスコアが上がり、ロビーの🏆累計ランキングに載るよ（1分ごとに更新）", zh = "📈 获胜会提升分数，登上大厅的 🏆 累计排行榜（每分钟更新）", th = "📈 ชนะแล้วคะแนนเพิ่ม อันดับใน 🏆 กระดานตลอดกาลในล็อบบี้ก็ขึ้น (อัปเดตทุกนาที)", vi = "📈 Thắng sẽ tăng điểm và thứ hạng trên 🏆 bảng mọi thời đại ở sảnh (cập nhật mỗi phút)", id = "📈 Menang menaikkan skor dan posisimu di 🏆 peringkat sepanjang masa di lobi (diperbarui tiap menit)", hi = "📈 जीतने से आपका स्कोर और लॉबी के 🏆 ऑल-टाइम लीडरबोर्ड पर जगह बढ़ती है (हर मिनट अपडेट)", ar = "📈 الفوز يرفع نقاطك ومكانك في 🏆 لوحة المتصدرين الدائمة في الردهة (تتحدّث كل دقيقة)"),
            tr("📅 주간 랭킹은 매주 0점부터! 월요일 0시 5분에 TOP 100에게 💰 보상 · 1위 1000 · 2위 700 · 3위 500",
                "📅 The weekly ranking restarts at 0 every week! Monday 00:05 (KST) the TOP 100 get 💰 · #1 1000 · #2 700 · #3 500",
                ja = "📅 週間ランキングは毎週0点から！月曜0時5分（韓国時間）にTOP100へ💰 · 1位1000 · 2位700 · 3位500", zh = "📅 每周排行每周从 0 分开始！周一 0:05（韩国时间）TOP 100 获得 💰 · 第1名 1000 · 第2名 700 · 第3名 500", th = "📅 อันดับประจำสัปดาห์เริ่มจาก 0 ใหม่ทุกสัปดาห์! วันจันทร์ 00:05 (เวลาเกาหลี) TOP 100 ได้ 💰 · #1 1000 · #2 700 · #3 500", vi = "📅 Xếp hạng tuần bắt đầu lại từ 0 mỗi tuần! 00:05 thứ Hai (giờ Hàn) TOP 100 nhận 💰 · #1 1000 · #2 700 · #3 500", id = "📅 Peringkat mingguan mulai dari 0 tiap minggu! Senin 00:05 (KST) TOP 100 dapat 💰 · #1 1000 · #2 700 · #3 500", hi = "📅 साप्ताहिक रैंकिंग हर हफ़्ते 0 से शुरू! सोमवार 00:05 (KST) को TOP 100 को 💰 · #1 1000 · #2 700 · #3 500", ar = "📅 الترتيب الأسبوعي يبدأ من 0 كل أسبوع! الاثنين 00:05 (بتوقيت كوريا) يحصل أفضل 100 على 💰 · #1 1000 · #2 700 · #3 500"),
            tr("🎖 점수에 따라 계급이 올라가요. 계급이 높을수록 이길 때 보너스 점수가 더 붙어요!",
                "🎖 Your rank goes up with your score. Higher ranks earn bonus points on every win!",
                ja = "🎖 スコアでランクが上がる。ランクが高いほど勝った時のボーナスが増えるよ！", zh = "🎖 分数越高等级越高，等级越高获胜时的奖励分越多！", th = "🎖 ระดับจะขึ้นตามคะแนน ระดับสูงได้แต้มโบนัสทุกครั้งที่ชนะ!", vi = "🎖 Hạng tăng theo điểm. Hạng cao được thưởng điểm mỗi trận thắng!", id = "🎖 Pangkat naik seiring skor. Pangkat tinggi dapat bonus poin tiap menang!", hi = "🎖 स्कोर के साथ रैंक बढ़ती है। ऊँची रैंक पर हर जीत में बोनस अंक!", ar = "🎖 ترتفع رتبتك مع نقاطك. الرتب الأعلى تكسب نقاطًا إضافية مع كل فوز!"),
            com.bubble.game.game.Rank.entries.joinToString(" → ") { it.emoji },
        ),
    ),
    TutorialPage(
        "🛒", tr("상점과 캐릭터", "Shop & characters", ja = "ショップとキャラ", zh = "商店与角色", th = "ร้านค้าและตัวละคร", vi = "Cửa hàng & nhân vật", id = "Toko & karakter", hi = "दुकान और किरदार", ar = "المتجر والشخصيات"),
        listOf(
            tr("💖 부활물약 · 🚀 ×3 부스터 · ✏️ 닉네임 변경권을 💰 상점 포인트나 점수로 사요",
                "💖 Revive potions · 🚀 x3 boosters · ✏️ rename tickets, bought with 💰 shop points or score",
                ja = "💖 復活薬 · 🚀 ×3ブースター · ✏️ ニックネーム変更券を💰ポイントやスコアで買えるよ", zh = "💖 复活药水 · 🚀 ×3 加成 · ✏️ 改名券，可用 💰 商店积分或分数购买", th = "💖 ยาชุบชีวิต · 🚀 บูสเตอร์ x3 · ✏️ ตั๋วเปลี่ยนชื่อ ซื้อด้วย 💰 แต้มร้านค้าหรือคะแนน", vi = "💖 Thuốc hồi sinh · 🚀 booster x3 · ✏️ vé đổi tên, mua bằng 💰 điểm cửa hàng hoặc điểm hạng", id = "💖 Ramuan hidup · 🚀 booster x3 · ✏️ tiket ganti nama, dibeli dengan 💰 poin toko atau skor", hi = "💖 रिवाइव पोशन · 🚀 ×3 बूस्टर · ✏️ निकनेम टिकट, 💰 शॉप पॉइंट या स्कोर से खरीदें", ar = "💖 جرعات الإحياء · 🚀 المضاعِفات ×3 · ✏️ تذاكر تغيير الاسم، تُشترى بـ 💰 نقاط المتجر أو بنقاطك"),
            tr("⏰ 시계 햄스터(소모품): 랜덤 매칭에서 상대의 턴 시간을 줄여요 (1판에 1개)",
                "⏰ Time Hamsters (consumable): shorten your opponent's turn in random matches (1 per game)",
                ja = "⏰ とけいハムスター（消耗品）：ランダムマッチで相手のターン時間を短く（1試合1個）", zh = "⏰ 时间仓鼠（消耗品）：随机匹配中缩短对手的回合时间（每局1个）", th = "⏰ แฮมสเตอร์นาฬิกา (ใช้แล้วหมด): ทำให้ตาของคู่แข่งสั้นลงในจับคู่สุ่ม (เกมละ 1)", vi = "⏰ Hamster đồng hồ (tiêu hao): rút ngắn lượt đối thủ ở trận ngẫu nhiên (1 mỗi trận)", id = "⏰ Hamster Waktu (habis pakai): memperpendek giliran lawan di laga acak (1 per laga)", hi = "⏰ टाइम हैम्स्टर (उपभोग्य): रैंडम मैच में विरोधी की बारी छोटी करते हैं (हर गेम में 1)", ar = "⏰ هامستر الوقت (استهلاكي): يقصّر دور خصمك في المباريات العشوائية (1 لكل مباراة)"),
            tr("✨ 스킨은 한 번 사면 계속! 💰 복햄이 · 📜 출석 햄스터 · 🔥 불꽃 햄스터는 포인트 보너스, 🚩 연승 햄스터는 연승 리본",
                "✨ Skins are yours forever! 💰 Lucky · 📜 Check-in · 🔥 Fire Hamsters give point bonuses, 🚩 Streak Hamster wears win-streak ribbons",
                ja = "✨ スキンは買い切り！💰 まねきハムスター · 📜 しゅっせきハムスター · 🔥 ほのおハムスターはポイントボーナス、🚩 れんしょうハムスターは連勝リボン", zh = "✨ 皮肤买一次永久拥有！💰 招财仓鼠 · 📜 签到仓鼠 · 🔥 火焰仓鼠有积分奖励，🚩 连胜仓鼠戴连胜丝带", th = "✨ สกินเป็นของคุณตลอดไป! แฮมสเตอร์ 💰 นำโชค · 📜 เช็กอิน · 🔥 ไฟ ให้โบนัสแต้ม 🚩 แฮมสเตอร์ชนะรวดได้ริบบิ้นชนะรวด", vi = "✨ Skin là của bạn mãi mãi! Hamster 💰 May mắn · 📜 Điểm danh · 🔥 Lửa cho thưởng điểm, 🚩 Hamster chuỗi thắng đeo ruy băng chuỗi thắng", id = "✨ Skin milikmu selamanya! Hamster 💰 Hoki · 📜 Absen · 🔥 Api memberi bonus poin, 🚩 Hamster Beruntun memakai pita beruntun", hi = "✨ स्किन हमेशा आपकी! 💰 लकी · 📜 हाज़िरी · 🔥 आग हैम्स्टर अंक बोनस देते हैं, 🚩 जीत हैम्स्टर लगातार जीत के रिबन पहनता है", ar = "✨ المظاهر لك إلى الأبد! هامستر 💰 الحظ · 📜 الحضور · 🔥 النار يمنح مكافآت نقاط، و🚩 هامستر الانتصارات يرتدي أشرطة الانتصارات المتتالية"),
            tr("🦄 유니콘 햄스터는 팔지 않아요. 다이아 계급이 되면 무료!",
                "🦄 The Unicorn Hamster isn't for sale. Reach Diamond rank to get it free!",
                ja = "🦄 ユニコーンハムスターは非売品。ダイヤランクになれば無料！", zh = "🦄 独角兽仓鼠不出售，达到钻石等级即可免费获得！", th = "🦄 แฮมสเตอร์ยูนิคอร์นไม่ขาย ถึงระดับเพชรแล้วได้ฟรี!", vi = "🦄 Hamster Kỳ lân không bán. Lên hạng Kim cương để nhận miễn phí!", id = "🦄 Hamster Unicorn tidak dijual. Capai pangkat Berlian untuk dapat gratis!", hi = "🦄 यूनिकॉर्न हैम्स्टर बिक्री के लिए नहीं है। डायमंड रैंक पर पहुँचें और मुफ़्त पाएँ!", ar = "🦄 هامستر وحيد القرن ليس للبيع. ابلغ رتبة الماس لتحصل عليه مجانًا!"),
            tr("👆 산 캐릭터는 로비에서 내 캐릭터를 눌러 바로 바꿔요",
                "👆 Tap your character in the lobby to switch to one you own",
                ja = "👆 買ったキャラはロビーで自分のキャラをタップしてすぐ変更", zh = "👆 在大厅点你的角色即可换成已拥有的角色", th = "👆 แตะตัวละครในล็อบบี้เพื่อเปลี่ยนเป็นตัวที่มี", vi = "👆 Chạm nhân vật ở sảnh để đổi sang nhân vật bạn có", id = "👆 Ketuk karaktermu di lobi untuk ganti ke yang kamu punya", hi = "👆 अपने किरदार में बदलने के लिए लॉबी में किरदार को दबाएँ", ar = "👆 اضغط على شخصيتك في الردهة لتبدّلها بشخصية تملكها"),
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
fun TutorialDone(alreadyRewarded: Boolean = false, canShop: Boolean = true, onClaim: (toShop: Boolean) -> Unit) {
    val t = rememberInfiniteTransition(label = "tutDone")
    val glow by t.animateFloat(0.85f, 1.05f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "glow")
    val pages = remember { tutorialPages() }
    var page by remember { mutableIntStateOf(0) }
    val last = page == pages.lastIndex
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
            Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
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
                        ) { Text(tr("‹ 이전", "‹ Back", ja = "‹ 戻る", zh = "‹ 上一页", th = "‹ ย้อนกลับ", vi = "‹ Trước", id = "‹ Kembali", hi = "‹ पीछे", ar = "‹ رجوع"), color = Ui.text, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                    }
                    Box(
                        Modifier
                            .weight(2f)
                            .background(Brush.horizontalGradient(listOf(Ui.primary, Ui.accent)), RoundedCornerShape(50))
                            .clickable { page++ }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(tr("다음 ›", "Next ›", ja = "次へ ›", zh = "下一页 ›", th = "ถัดไป ›", vi = "Tiếp ›", id = "Lanjut ›", hi = "आगे ›", ar = "التالي ›"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp) }
                }
            } else {
                if (alreadyRewarded) {
                    // 이미 보상을 받은 계정: 보상 버튼은 비활성
                    Text(
                        tr("✅ 보상은 이미 받았어요", "✅ Reward already claimed", ja = "✅ 報酬は受け取り済み", zh = "✅ 奖励已领取", th = "✅ รับรางวัลไปแล้ว", vi = "✅ Đã nhận thưởng", id = "✅ Hadiah sudah diambil", hi = "✅ इनाम पहले ही ले लिया", ar = "✅ تم استلام المكافأة من قبل"),
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.45f), textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().background(Color(0x14000000), RoundedCornerShape(50)).padding(vertical = 12.dp),
                    )
                } else {
                    Text(
                        tr("🎁 보상: 💰 +${TutorialScript.COINS} · 💖 +1", "🎁 Reward: 💰 +${TutorialScript.COINS} · 💖 +1", ja = "🎁 報酬：💰 +${TutorialScript.COINS} · 💖 +1", zh = "🎁 奖励：💰 +${TutorialScript.COINS} · 💖 +1", th = "🎁 รางวัล: 💰 +${TutorialScript.COINS} · 💖 +1", vi = "🎁 Thưởng: 💰 +${TutorialScript.COINS} · 💖 +1", id = "🎁 Hadiah: 💰 +${TutorialScript.COINS} · 💖 +1", hi = "🎁 इनाम: 💰 +${TutorialScript.COINS} · 💖 +1", ar = "🎁 المكافأة: 💰 +${TutorialScript.COINS} · 💖 +1"),
                        fontSize = (16 * glow).sp, fontWeight = FontWeight.Black, color = Color(0xFFC88A00),
                    )
                }
                Spacer(Modifier.height(8.dp))
                val claim = if (alreadyRewarded) "" else tr("보상 받고 ", "Claim & ", ja = "報酬を受け取って", zh = "领取奖励并", th = "รับรางวัลแล้ว ", vi = "Nhận thưởng & ", id = "Ambil & ", hi = "लें और ", ar = "استلم و")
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
                            "🛒 " + claim + tr("상점 들어가 보기", "visit the shop", ja = "ショップをのぞく", zh = "逛逛商店", th = "ไปดูร้านค้า", vi = "ghé cửa hàng", id = "kunjungi toko", hi = "दुकान देखें", ar = "زُر المتجر"),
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
                        claim + tr("로비로", "back to lobby", ja = "ロビーへ", zh = "返回大厅", th = "กลับล็อบบี้", vi = "về sảnh", id = "kembali ke lobi", hi = "लॉबी पर लौटें", ar = "عُد إلى الردهة"),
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
        Text(tr("🎓 상점 둘러보기", "🎓 Shop tour", ja = "🎓 ショップ案内", zh = "🎓 商店导览", th = "🎓 ทัวร์ร้านค้า", vi = "🎓 Tham quan cửa hàng", id = "🎓 Tur toko", hi = "🎓 दुकान की सैर", ar = "🎓 جولة في المتجر"), fontWeight = FontWeight.Black, fontSize = 18.sp, color = Ui.primaryDark)
        Spacer(Modifier.height(6.dp))
        listOf(
            tr("1️⃣ 위쪽: 💖 부활물약 · ✏️ 닉네임 변경권 · 🚀 ×3 부스터", "1️⃣ Up top: 💖 revive potions · ✏️ rename tickets · 🚀 x3 boosters",
                ja = "1️⃣ 上：💖 復活薬 · ✏️ ニックネーム変更券 · 🚀 ×3ブースター", zh = "1️⃣ 上方：💖 复活药水 · ✏️ 改名券 · 🚀 ×3 加成", th = "1️⃣ ด้านบน: 💖 ยาชุบชีวิต · ✏️ ตั๋วเปลี่ยนชื่อ · 🚀 บูสเตอร์ x3", vi = "1️⃣ Phía trên: 💖 thuốc hồi sinh · ✏️ vé đổi tên · 🚀 booster x3", id = "1️⃣ Di atas: 💖 ramuan hidup · ✏️ tiket ganti nama · 🚀 booster x3", hi = "1️⃣ ऊपर: 💖 रिवाइव पोशन · ✏️ निकनेम टिकट · 🚀 ×3 बूस्टर", ar = "1️⃣ في الأعلى: 💖 جرعات الإحياء · ✏️ تذاكر تغيير الاسم · 🚀 المضاعِفات ×3"),
            tr("2️⃣ 아래로 내리면 캐릭터들! 🐹 햄스터는 무료, ✨ 스킨은 한 번 사면 계속", "2️⃣ Scroll down for characters! 🐹 Hamster is free, ✨ skins are yours forever",
                ja = "2️⃣ 下にスクロールするとキャラ！🐹 ハムスターは無料、✨ スキンは買い切り", zh = "2️⃣ 往下滑就是角色！🐹 仓鼠免费，✨ 皮肤买一次永久拥有", th = "2️⃣ เลื่อนลงดูตัวละคร! 🐹 แฮมสเตอร์ฟรี ✨ สกินเป็นของคุณตลอดไป", vi = "2️⃣ Cuộn xuống để xem nhân vật! 🐹 Hamster miễn phí, ✨ skin là của bạn mãi mãi", id = "2️⃣ Gulir ke bawah untuk karakter! 🐹 Hamster gratis, ✨ skin milikmu selamanya", hi = "2️⃣ नीचे स्क्रॉल करें, किरदार वहाँ हैं! 🐹 हैम्स्टर मुफ़्त है, ✨ स्किन हमेशा आपकी", ar = "2️⃣ مرّر للأسفل لترى الشخصيات! 🐹 الهامستر مجاني، و✨ المظاهر لك إلى الأبد"),
            tr("3️⃣ 카드마다 능력(💰 보너스·리본 등)과 맞은 방울에 남는 흔적이 적혀 있어요", "3️⃣ Each card lists its power (💰 bonuses, ribbons…) and the mark it leaves on bubbles",
                ja = "3️⃣ カードごとに能力（💰ボーナス・リボンなど）と残る跡が書いてあるよ", zh = "3️⃣ 每张卡片都写着能力（💰 奖励、丝带等）和留在泡泡上的痕迹", th = "3️⃣ การ์ดแต่ละใบบอกพลัง (โบนัส 💰 ริบบิ้น…) และรอยที่ทิ้งไว้บนฟอง", vi = "3️⃣ Mỗi thẻ ghi sức mạnh (thưởng 💰, ruy băng…) và dấu để lại trên bong bóng", id = "3️⃣ Tiap kartu menjelaskan kekuatannya (bonus 💰, pita…) dan tanda yang ditinggalkan di gelembung", hi = "3️⃣ हर कार्ड पर उसकी ताकत (💰 बोनस, रिबन…) और बबल पर छोड़ा जाने वाला निशान लिखा है", ar = "3️⃣ كل بطاقة تذكر قوتها (مكافآت 💰، أشرطة…) والأثر الذي تتركه على الفقاعات"),
            tr("4️⃣ ⏰ 시계 햄스터는 랜덤 매칭에서 상대 턴을 줄여요", "4️⃣ ⏰ Time Hamsters shorten your opponent's turn in random matches",
                ja = "4️⃣ ⏰ とけいハムスターはランダムマッチで相手のターンを短く", zh = "4️⃣ ⏰ 时间仓鼠在随机匹配中缩短对手回合", th = "4️⃣ ⏰ แฮมสเตอร์นาฬิกาทำให้ตาของคู่แข่งสั้นลงในจับคู่สุ่ม", vi = "4️⃣ ⏰ Hamster đồng hồ rút ngắn lượt đối thủ ở trận ngẫu nhiên", id = "4️⃣ ⏰ Hamster Waktu memperpendek giliran lawan di laga acak", hi = "4️⃣ ⏰ टाइम हैम्स्टर रैंडम मैच में विरोधी की बारी छोटी करते हैं", ar = "4️⃣ ⏰ هامستر الوقت يقصّر دور خصمك في المباريات العشوائية"),
            tr("5️⃣ 산 캐릭터는 로비에서 내 캐릭터를 눌러 바꿀 수 있어요", "5️⃣ Tap your character in the lobby to switch to one you own",
                ja = "5️⃣ 買ったキャラはロビーで自分のキャラをタップして変更", zh = "5️⃣ 在大厅点你的角色即可更换已拥有的角色", th = "5️⃣ แตะตัวละครในล็อบบี้เพื่อเปลี่ยนเป็นตัวที่มี", vi = "5️⃣ Chạm nhân vật ở sảnh để đổi sang nhân vật bạn có", id = "5️⃣ Ketuk karaktermu di lobi untuk ganti ke yang kamu punya", hi = "5️⃣ अपने किरदार में बदलने के लिए लॉबी में किरदार को दबाएँ", ar = "5️⃣ اضغط على شخصيتك في الردهة لتبدّلها بشخصية تملكها"),
        ).forEach { Text(it, fontSize = 13.sp, color = Ui.text, lineHeight = 18.sp, modifier = Modifier.padding(vertical = 2.dp)) }
        Spacer(Modifier.height(6.dp))
        Text(
            tr("알겠어요!", "Got it!", ja = "わかった！", zh = "知道了！", th = "รับแล้ว!", vi = "Đã nhận!", id = "Siap!", hi = "मिल गया!", ar = "تم!"),
            color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Ui.primary, Ui.accent)), RoundedCornerShape(50))
                .clickable(onClick = onDismiss)
                .padding(vertical = 10.dp),
        )
    }
}

/** 로비: 처음 한 번 튜토리얼 권하기 */
@Composable
fun TutorialPrompt(onStart: () -> Unit, onLater: () -> Unit) {
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text(tr("🎓 1분 튜토리얼", "🎓 1-minute tutorial", ja = "🎓 1分チュートリアル", zh = "🎓 1分钟教程", th = "🎓 บทสอน 1 นาที", vi = "🎓 Hướng dẫn 1 phút", id = "🎓 Tutorial 1 menit", hi = "🎓 1 मिनट का ट्यूटोरियल", ar = "🎓 درس تعليمي في دقيقة"), fontWeight = FontWeight.Black, fontSize = 22.sp) },
        text = {
            Text(
                tr("방울 대전, 처음이세요? 따라 하면서 금방 배워요!\n끝까지 하면 💰 +${TutorialScript.COINS} · 💖 부활물약 +1 선물!",
                    "New to bubble battles? Learn by playing along!\nFinish it for 💰 +${TutorialScript.COINS} and a 💖 revive potion!",
                    ja = "バブル対戦は初めて？やりながらすぐ覚えられるよ！\n最後までやると 💰 +${TutorialScript.COINS} と 💖 復活薬をプレゼント！",
                    zh = "第一次玩泡泡对战？跟着做马上就会！\n完成可得 💰 +${TutorialScript.COINS} 和 💖 复活药水！", th = "เพิ่งเคยเล่นศึกฟองสบู่? เรียนรู้ด้วยการเล่นตาม!\nเล่นจบรับ 💰 +${TutorialScript.COINS} และ 💖 ยาชุบชีวิต!", vi = "Mới chơi đại chiến bong bóng? Vừa chơi vừa học nhé!\nHoàn thành để nhận 💰 +${TutorialScript.COINS} và 💖 thuốc hồi sinh!", id = "Baru main duel gelembung? Belajar sambil main!\nSelesaikan untuk dapat 💰 +${TutorialScript.COINS} dan 💖 ramuan hidup!", hi = "बबल बैटल में नए हैं? साथ खेलकर सीखें!\nपूरा करें और पाएँ 💰 +${TutorialScript.COINS} और 💖 रिवाइव पोशन!", ar = "جديد على معارك الفقاعات؟ تعلّم وأنت تلعب!\nأنهِه لتحصل على 💰 +${TutorialScript.COINS} و💖 جرعة إحياء!"),
                fontSize = 15.sp, color = Ui.text,
            )
        },
        confirmButton = { TextButton(onClick = onStart) { Text(tr("시작하기!", "Start!", ja = "はじめる！", zh = "开始！", th = "เริ่ม!", vi = "Bắt đầu!", id = "Mulai!", hi = "शुरू!", ar = "ابدأ!"), fontWeight = FontWeight.Black, color = Ui.primaryDark) } },
        dismissButton = { TextButton(onClick = onLater) { Text(tr("나중에", "Later", ja = "あとで", zh = "以后再说", th = "ไว้ทีหลัง", vi = "Để sau", id = "Nanti", hi = "बाद में", ar = "لاحقًا"), color = Ui.text.copy(alpha = 0.6f)) } },
    )
}
