package com.bubble.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bubble.game.i18n.tr

/** 🧭 로비 안내에서 짚는 곳, 순서대로 (iOS LobbyTour.swift와 같음) */
internal enum class TourSpot { CHECKIN, SHOP, FRIENDS, MATCH, ADVENTURE }

/** 다른 팝업·축하 화면이 없는 조용한 로비인지 (🧭 로비 안내와 📅 출석 팝업은 이때만 띄움) */
internal fun LobbyUi.isCalm(now: Long = System.currentTimeMillis()): Boolean {
    val p = profile ?: return false
    return !loading && !tutorialSaving && welcome == null && !landEnding &&
        mission == null && checkin == null && rankUpScore == null && rankDown == null &&
        p.weeklyReward?.seen != false &&
        (p.tutorialDone || p.tutorialSeen || guestTutorialUsed) &&
        challenges.none { it.expiresAt > now } &&
        (!giftPopupOn || giftPopupClosed || social?.pendingGifts.isNullOrEmpty())
}

/** 아직 한 판도 안 둔 계정 = 새로 온 사람 (하던 사람에게는 로비 안내를 띄우지 않음) */
internal fun LobbyUi.isNewcomer(): Boolean = profile?.let { it.wins + it.losses == 0 } == true

/**
 * 🧭 로그인하고 처음 온 로비에서 메뉴를 하나씩 짚어 주는 안내. 화면 아무 데나 누르면 다음.
 * [bounds]는 화면 절대 좌표(root). 끝나면 [onDone] (true면 바로 🗺️ 모험 스테이지 시작).
 */
@Composable
internal fun LobbyTour(bounds: Map<TourSpot, Rect>, onDone: (play: Boolean) -> Unit) {
    val spots = TourSpot.entries.filter { it in bounds }
    if (spots.isEmpty()) return
    var step by rememberSaveable { mutableIntStateOf(0) }
    val i = step.coerceAtMost(spots.lastIndex)
    val last = i == spots.lastIndex
    val spot = spots[i]
    var origin by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val target = bounds.getValue(spot).translate(-origin).inflate(with(density) { 6.dp.toPx() })
    val hole by animateRectAsState(target, tween(350, easing = FastOutSlowInEasing), label = "tourHole")
    val t = rememberInfiniteTransition(label = "tour")
    val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "bob")
    val next = { if (last) onDone(true) else step = i + 1 }
    val onTap by rememberUpdatedState { at: Offset ->
        // 마지막은 실수로 대전이 시작되지 않게 🗺️ 버튼 자리를 눌렀을 때만
        if (!last || target.contains(at)) next()
    }
    BackHandler { onDone(false) }
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot(); size = it.size }
            .pointerInput(Unit) { detectTapGestures { onTap(it) } },
    ) {
        val gold = Ui.gold
        Canvas(Modifier.fillMaxSize()) {
            val r = CornerRadius(minOf(hole.height / 2, 26.dp.toPx()))
            drawPath(
                Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(Offset.Zero, this@Canvas.size))
                    addRoundRect(RoundRect(hole, r))
                },
                Color(0xA6302040),
            )
            drawRoundRect(gold.copy(alpha = 0.25f + 0.35f * bob), hole.topLeft, Size(hole.width, hole.height), r, style = Stroke((5 + 5 * bob).dp.toPx()))
            drawRoundRect(gold, hole.topLeft, Size(hole.width, hole.height), r, style = Stroke(3.dp.toPx()))
        }
        // 위쪽을 짚으면 설명은 아래에, 아래쪽을 짚으면 위에
        val below = target.center.y < size.height * 0.55f
        // 📍 절대 좌표라서 아랍어(오른쪽→왼쪽)에서도 뒤집히지 않게 LTR로 배치
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            // 바깥 Box가 오른쪽부터 놓지 않게 LTR 상자로 한 번 더 감쌈
            Box(Modifier.fillMaxSize()) { Text(
                if (below) "👆" else "👇", fontSize = 40.sp,
                modifier = Modifier.offset {
                    IntOffset(
                        (hole.center.x - 20.dp.toPx()).toInt(),
                        (if (below) hole.bottom + (2 + 8 * bob).dp.toPx() else hole.top - (54 + 8 * bob).dp.toPx()).toInt(),
                    )
                },
            ) }
        }
        val gap = 68.dp
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
            if (below) Spacer(Modifier.height(with(density) { target.bottom.coerceAtLeast(0f).toDp() } + gap)) else Spacer(Modifier.weight(1f))
            TourCard(i, spots.size, spot, last, onSkip = { onDone(false) }, onNext = next)
            if (!below) Spacer(Modifier.height(with(density) { (size.height - target.top).coerceAtLeast(0f).toDp() } + gap))
        }
    }
}

@Composable
private fun TourCard(i: Int, total: Int, spot: TourSpot, last: Boolean, onSkip: () -> Unit, onNext: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("${i + 1} / $total", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Ui.accent)
        Text(
            TourText.of(spot), fontSize = 17.sp, fontWeight = FontWeight.Black, color = Ui.text,
            textAlign = TextAlign.Center, lineHeight = 23.sp, modifier = Modifier.padding(vertical = 8.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                TourText.skip, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.6f), textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).clickable(onClick = onSkip).padding(vertical = 11.dp),
            )
            Text(
                if (last) TourText.start else TourText.next, fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1.6f)
                    .background(Brush.horizontalGradient(listOf(Ui.primary, Ui.accent)), RoundedCornerShape(50))
                    .clickable(onClick = onNext)
                    .padding(horizontal = 8.dp, vertical = 11.dp),
            )
        }
    }
}

internal object TourText {
    fun of(s: TourSpot): String = when (s) {
        TourSpot.CHECKIN -> tr("📅 매일 출석하고 선물을 받아요", "📅 Check in every day for gifts",
        zh = "📅 每天签到领礼物", hi = "📅 रोज़ हाज़िरी लगाएँ और तोहफ़े पाएँ", es = "📅 Regístrate cada día y recibe regalos", fr = "📅 Pointe chaque jour pour des cadeaux", ar = "📅 سجّل حضورك يوميًا واحصل على هدايا", de = "📅 Täglich einchecken und Geschenke holen", pt = "📅 Faça check-in todo dia e ganhe presentes", ru = "📅 Отмечайтесь каждый день и получайте подарки", ja = "📅 毎日出席してプレゼントをもらおう", th = "📅 เช็คอินทุกวันเพื่อรับของขวัญ", vi = "📅 Điểm danh mỗi ngày để nhận quà", id = "📅 Absen tiap hari dan dapatkan hadiah", tw = "📅 每天簽到領禮物")
        TourSpot.SHOP -> tr("🛒 모은 포인트로 캐릭터,\n뽁뽁이 아이템, 부활물약을 살 수 있어요", "🛒 Spend points on characters, Bubble Wrap and Revive Potions",
        zh = "🛒 用积分购买角色、泡泡膜和复活药水", hi = "🛒 पॉइंट से किरदार, बबल रैप और रिवाइव पोशन खरीदें", es = "🛒 Compra con tus puntos: personajes, plástico de burbujas y poción de revivir", fr = "🛒 Achète avec tes points : persos, papier bulle et potion de résurrection", ar = "🛒 اشترِ بنقاطك الشخصيات وغلاف الفقاعات وجرعة الإحياء", de = "🛒 Mit Punkten kaufen: Figuren, Luftpolster und Wiederbelebungstrank", pt = "🛒 Compre com seus pontos: personagens, plástico bolha e poção de reviver", ru = "🛒 Покупайте за очки: персонажи, пупырка и зелье оживления", ja = "🛒 ためたポイントでキャラ、プチプチ、復活薬が買えるよ", th = "🛒 ใช้แต้มซื้อตัวละคร บับเบิ้ลกันกระแทก และยาชุบชีวิต", vi = "🛒 Dùng điểm mua nhân vật, xốp nổ và thuốc hồi sinh", id = "🛒 Beli karakter, Plastik Gelembung, dan Ramuan Hidup dengan poinmu", tw = "🛒 用積分購買角色、泡泡膜和復活藥水")
        TourSpot.FRIENDS -> tr("👥 친구와 대전하고 선물도 주고받아요", "👥 Battle friends and trade gifts",
        zh = "👥 和好友对战，互送礼物", hi = "👥 दोस्तों से खेलें और तोहफ़े दें-लें", es = "👥 Juega con amigos e intercambien regalos", fr = "👥 Affronte tes amis et échangez des cadeaux", ar = "👥 العب مع أصدقائك وتبادلوا الهدايا", de = "👥 Spiele mit Freunden und tauscht Geschenke", pt = "👥 Jogue com amigos e troquem presentes", ru = "👥 Играйте с друзьями и обменивайтесь подарками", ja = "👥 友だちと対戦してプレゼントも贈り合おう", th = "👥 สู้กับเพื่อนและแลกของขวัญกัน", vi = "👥 Đấu với bạn bè và tặng quà cho nhau", id = "👥 Main bareng teman dan saling kirim hadiah", tw = "👥 和好友對戰，互送禮物")
        TourSpot.MATCH -> tr("🤖 AI와 연습하거나\n🎲 진짜 상대와 겨뤄요", "Practice with 🤖 AI\nor face 🎲 real opponents",
        zh = "和 🤖 AI 练习，\n或与 🎲 真人对手较量", hi = "🤖 AI के साथ अभ्यास करें\nया 🎲 असली विरोधी से खेलें", es = "Practica con la 🤖 IA\no juega contra 🎲 rivales de verdad", fr = "Entraîne-toi contre l’🤖 IA\nou affronte de 🎲 vrais adversaires", ar = "تدرّب مع 🤖 الذكاء الاصطناعي\nأو واجه 🎲 خصومًا حقيقيين", de = "Übe gegen die 🤖 KI\noder spiele gegen 🎲 echte Gegner", pt = "Treine com a 🤖 IA\nou enfrente 🎲 rivais de verdade", ru = "Тренируйтесь с 🤖 ИИ\nили играйте с 🎲 настоящими соперниками", ja = "🤖 AIと練習したり、\n🎲 本当の相手と勝負しよう", th = "ฝึกกับ 🤖 AI\nหรือสู้กับ 🎲 คู่แข่งจริง", vi = "Luyện tập với 🤖 AI\nhoặc đấu với 🎲 đối thủ thật", id = "Latihan dengan 🤖 AI\natau lawan 🎲 pemain sungguhan", tw = "和 🤖 AI 練習，\n或與 🎲 真人對手較量")
        TourSpot.ADVENTURE -> tr("🗺️ 햄스터 모험!\n쉬운 첫 스테이지부터 시작해 볼까요?", "🗺️ Hamster Adventure!\nReady to start with an easy first stage?",
        zh = "🗺️ 仓鼠大冒险！\n从简单的第一关开始吧？", hi = "🗺️ हैम्स्टर का सफ़र!\nआसान पहले स्टेज से शुरू करें?", es = "🗺️ ¡Aventura hámster!\n¿Empezamos por un primer nivel fácil?", fr = "🗺️ L’aventure du hamster !\nOn commence par une première étape facile ?", ar = "🗺️ مغامرة الهامستر!\nهل نبدأ بالمرحلة الأولى السهلة؟", de = "🗺️ Hamster-Abenteuer!\nStarten wir mit der leichten ersten Stufe?", pt = "🗺️ Aventura do hamster!\nVamos começar pela primeira fase, bem fácil?", ru = "🗺️ Приключение хомяка!\nНачнём с лёгкого первого этапа?", ja = "🗺️ ハムスターの冒険！\nやさしい最初のステージから始めてみる？", th = "🗺️ การผจญภัยของแฮมสเตอร์!\nเริ่มจากด่านแรกง่าย ๆ กันไหม?", vi = "🗺️ Cuộc phiêu lưu của Hamster!\nBắt đầu từ màn đầu tiên thật dễ nhé?", id = "🗺️ Petualangan Hamster!\nMulai dari tahap pertama yang mudah?", tw = "🗺️ 倉鼠大冒險！\n從簡單的第一關開始吧？")
    }

    val start: String get() = tr("대전 시작!", "Start battle!",
        zh = "开始对战！", hi = "मुकाबला शुरू!", es = "¡A jugar!", fr = "C’est parti !", ar = "ابدأ المعركة!", de = "Los geht’s!", pt = "Começar!", ru = "В бой!", ja = "対戦スタート！", th = "เริ่มสู้!", vi = "Vào trận!", id = "Mulai duel!", tw = "開始對戰！")
    val next: String get() = tr("다음 ›", "Next ›", ja = "次へ ›", zh = "下一页 ›", th = "ถัดไป ›", vi = "Tiếp ›", id = "Lanjut ›", hi = "आगे ›", ar = "التالي ›", es = "Siguiente ›", fr = "Suivant ›", de = "Weiter ›", pt = "Próximo ›", ru = "Далее ›", tw = "下一頁 ›")
    val skip: String get() = tr("건너뛰기 ›", "Skip ›", ja = "スキップ ›", zh = "跳过 ›", th = "ข้าม ›", vi = "Bỏ qua ›", id = "Lewati ›", hi = "छोड़ें ›", ar = "تخطَّ ›", es = "Saltar ›", fr = "Passer ›", de = "Überspringen ›", pt = "Pular ›", ru = "Пропустить ›", tw = "跳過 ›")
}
