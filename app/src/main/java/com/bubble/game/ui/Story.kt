package com.bubble.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bubble.game.R
import com.bubble.game.i18n.tr
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.launch

/*
 * 📜 세계관: 거대한 고양이 왕국에 살던 햄스터들이 "우리 땅!"을 외치며 독립을 선언했고,
 * 그래서 고양이와 햄스터의 방울 대결이 시작됐다. 💰 대신 점수를 모아 🌈 땅을 사면 독립 엔딩.
 */

/** 꿈꾸는 밤하늘 배경 (파스텔 보라 → 분홍) + 반짝이는 별 */
@Composable
private fun DreamSky(colors: List<Color> = listOf(Color(0xFF8F86D9), Color(0xFFC6A8E8), Color(0xFFF6C9DE)), content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "sky")
    val tw by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2_400)), label = "tw")
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors))
            // 뒤에 있는 화면을 누르지 않게
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        Canvas(Modifier.fillMaxSize()) {
            for (i in 0 until 40) {
                val x = ((i * 73 + 17) % 101) / 101f * size.width
                val y = ((i * 37 + 11) % 97) / 97f * size.height * 0.75f
                val a = 0.35f + 0.65f * ((sin((tw + i * 0.13f) * 2 * PI) + 1) / 2).toFloat()
                drawCircle(Color.White.copy(alpha = a), radius = if (i % 5 == 0) 4f else 2.2f, center = Offset(x, y))
            }
            // 아래쪽 구름
            val cloud = Color.White.copy(alpha = 0.55f)
            for (i in 0..6) {
                drawCircle(cloud, size.width * 0.16f, Offset(size.width * (i / 6f), size.height * 1.02f))
            }
        }
        content()
    }
}

@Composable
private fun Art(id: Int, size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(id), contentDescription = null, modifier = modifier.size(size))
}

/** 살짝 둥실둥실 */
@Composable
private fun floatY(period: Int = 1_800, amp: Float = 8f): Float {
    val t = rememberInfiniteTransition(label = "float")
    val v by t.animateFloat(-amp, amp, infiniteRepeatable(tween(period, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y")
    return v
}

private fun prologueText(page: Int): String = when (page) {
    0 -> tr(
        "구름 위 거대한 고양이 왕국.\n작은 햄스터들도 그곳에서\n고양이들과 함께 살았어요.",
        "High above the clouds lies the great Cat Kingdom.\nLittle hamsters lived there too, alongside the cats.",
        zh = "云朵之上，有一个巨大的猫咪王国。\n小仓鼠们也和猫咪们一起住在那里。",
        de = "Hoch über den Wolken liegt das große Katzenkönigreich.\nAuch kleine Hamster lebten dort, Seite an Seite mit den Katzen.", pt = "Bem acima das nuvens fica o grande Reino dos Gatos.\nOs hamsterzinhos também moravam lá, junto com os gatos.", es = "Muy por encima de las nubes está el gran Reino de los Gatos.\nLos hamstercitos también vivían allí, junto a los gatos.", fr = "Tout là-haut, au-dessus des nuages, se trouve le grand Royaume des Chats.\nDe petits hamsters y vivaient aussi, aux côtés des chats.", ar = "فوق السحاب تقع مملكة القطط العظيمة.\nوكانت الهامسترات الصغيرة تعيش هناك أيضًا مع القطط.", ru = "Высоко над облаками раскинулось великое Кошачье королевство.\nТам жили и маленькие хомячки, бок о бок с котиками.", hi = "बादलों के ऊपर बसा है विशाल बिल्ली साम्राज्य।\nछोटे हैम्स्टर भी वहीं बिल्लियों के साथ रहते थे।", ja = "雲の上の大きなネコ王国。\n小さなハムスターたちも、ネコといっしょに暮らしていました。", th = "เหนือเมฆสูงลิบมีอาณาจักรแมวอันยิ่งใหญ่\nแฮมสเตอร์ตัวน้อยก็อาศัยอยู่ที่นั่นกับแมวด้วย", vi = "Trên những tầng mây cao là Vương quốc Mèo rộng lớn.\nNhững chú hamster nhỏ cũng sống ở đó cùng loài mèo.", id = "Jauh di atas awan ada Kerajaan Kucing yang megah.\nHamster-hamster kecil juga tinggal di sana bersama para kucing.", tw = "雲朵之上，有一個巨大的貓咪王國。\n小倉鼠們也和貓咪們一起住在那裡。",
    )
    1 -> tr(
        "어느 날, 햄스터들이 외쳤어요.\n\"우리도 우리 땅을 갖고 싶다! 독립이다!\"",
        "One day, the hamsters cried out:\n\"We want a land of our own! Independence!\"",
        zh = "有一天，仓鼠们大喊：\n“我们也想要自己的土地！我们要独立！”",
        de = "Eines Tages riefen die Hamster:\n\"Wir wollen unser eigenes Land! Unabhängigkeit!\"", pt = "Um dia, os hamsters gritaram:\n\"Queremos uma terra só nossa! Independência!\"", es = "Un día, los hámsteres gritaron:\n\"¡Queremos una tierra propia! ¡Independencia!\"", fr = "Un jour, les hamsters se sont écriés :\n\"Nous voulons notre propre terre ! Indépendance !\"", ar = "في يوم من الأيام صرخت الهامسترات:\n\"نريد أرضًا خاصة بنا! استقلال!\"", ru = "Однажды хомяки закричали:\n\"Мы хотим свою землю! Независимость!\"", hi = "एक दिन हैम्स्टर चिल्ला उठे:\n\"हमें अपनी ज़मीन चाहिए! आज़ादी!\"", ja = "ある日、ハムスターたちがさけびました。\n「ぼくらも自分の土地がほしい！独立だ！」", th = "วันหนึ่ง เหล่าแฮมสเตอร์ตะโกนขึ้น:\n\"เราอยากมีดินแดนของตัวเอง! อิสรภาพ!\"", vi = "Một ngày nọ, bầy hamster hô vang:\n\"Chúng tôi muốn có vùng đất riêng! Độc lập!\"", id = "Suatu hari, para hamster berseru:\n\"Kami ingin lahan sendiri! Merdeka!\"", tw = "有一天，倉鼠們大喊：\n「我們也想要自己的土地！我們要獨立！」",
    )
    2 -> tr(
        "깜짝 놀란 고양이 왕국!\n그렇게 고양이와 햄스터의\n💥 방울 대결이 시작됐어요.",
        "The Cat Kingdom was shocked!\nAnd so the 💥 bubble battle between cats and hamsters began.",
        zh = "猫咪王国大吃一惊！\n猫咪和仓鼠的 💥 泡泡对决就此开始。",
        de = "Das Katzenkönigreich war schockiert!\nSo begann das 💥 Blasen-Duell zwischen Katzen und Hamstern.", pt = "O Reino dos Gatos ficou chocado!\nE assim começou a 💥 batalha de bolhas entre gatos e hamsters.", es = "¡El Reino de los Gatos quedó en shock!\nY así empezó la 💥 batalla de burbujas entre gatos y hámsteres.", fr = "Le Royaume des Chats était sous le choc !\nAinsi commença la 💥 bataille de bulles entre chats et hamsters.", ar = "صُدمت مملكة القطط!\nوهكذا بدأت 💥 معركة الفقاعات بين القطط والهامسترات.", ru = "Кошачье королевство было потрясено!\nТак началась 💥 пузырьковая битва котиков и хомяков.", hi = "बिल्ली साम्राज्य हैरान रह गया!\nऔर ऐसे शुरू हुई बिल्लियों और हैम्स्टरों की 💥 बबल लड़ाई।", ja = "びっくりしたネコ王国！\nこうしてネコとハムスターの💥バブル対決がはじまりました。", th = "อาณาจักรแมวตกตะลึง!\nศึก 💥 ฟองสบู่ระหว่างแมวกับแฮมสเตอร์จึงเริ่มขึ้น", vi = "Vương quốc Mèo bàng hoàng!\nVà thế là trận 💥 chiến bong bóng giữa mèo và hamster bắt đầu.", id = "Kerajaan Kucing terkejut!\nMaka dimulailah 💥 duel gelembung antara kucing dan hamster.", tw = "貓咪王國大吃一驚！\n貓咪和倉鼠的 💥 泡泡對決就此開始。",
    )
    else -> tr(
        "꼬마 햄스터야, 고양이들을 이기고\n점수를 모아 🌈 우리 땅을 되찾자!",
        "Little hamster, beat the cats, collect points,\nand win back 🌈 our own land!",
        zh = "小仓鼠，打败猫咪、收集分数，\n夺回 🌈 我们的土地吧！",
        de = "Kleiner Hamster, besiege die Katzen, sammle Punkte\nund hol dir 🌈 unser eigenes Land zurück!", pt = "Hamsterzinho, vença os gatos, junte pontos\ne reconquiste 🌈 a nossa terra!", es = "Hamstercito, vence a los gatos, junta puntos\ny recupera 🌈 nuestra propia tierra.", fr = "Petit hamster, bats les chats, gagne des points\net reprends 🌈 notre propre terre !", ar = "أيها الهامستر الصغير، اهزم القطط واجمع النقاط\nواستعد 🌈 أرضنا!", ru = "Маленький хомяк, побеждай котиков, собирай очки\nи верни 🌈 нашу землю!", hi = "नन्हे हैम्स्टर, बिल्लियों को हराओ, अंक जमा करो\nऔर 🌈 हमारी अपनी ज़मीन वापस जीतो!", ja = "ちびハムスター、ネコたちに勝ってスコアを集めて、\n🌈 ぼくらの土地を取りもどそう！", th = "แฮมสเตอร์น้อยเอ๋ย เอาชนะแมว สะสมแต้ม\nแล้วชิง 🌈 ดินแดนของเรากลับมา!", vi = "Hamster nhỏ ơi, hãy đánh bại mèo, gom điểm\nvà giành lại 🌈 vùng đất của chúng ta!", id = "Hamster kecil, kalahkan kucing, kumpulkan poin,\ndan rebut kembali 🌈 lahan kita!", tw = "小倉鼠，打敗貓咪、收集分數，\n奪回 🌈 我們的土地吧！",
    )
}

/** 프롤로그·엔딩의 "다음 ▶" 버튼 (스크린샷 테스트도 이걸로 버튼을 찾음) */
internal fun storyNextLabel(): String = tr("다음 ▶", "Next ▶", zh = "下一页 ▶", de = "Weiter ▶", pt = "Próximo ▶", es = "Siguiente ▶", fr = "Suivant ▶", ar = "التالي ▶", ru = "Далее ▶", hi = "आगे ▶", ja = "つぎ ▶", th = "ถัดไป ▶", vi = "Tiếp ▶", id = "Lanjut ▶", tw = "下一頁 ▶")

private const val PROLOGUE_PAGES = 4

/** 📜 프롤로그 4컷. 화면을 누르면 다음, 건너뛰기 가능. */
@Composable
fun PrologueScreen(onDone: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    BackHandler(onBack = onDone)
    DreamSky {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(remember { MutableInteractionSource() }, indication = null) {
                    if (page < PROLOGUE_PAGES - 1) page++ else onDone()
                }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // 몇 번째 컷인지 점으로
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(PROLOGUE_PAGES) { i ->
                        Box(
                            Modifier
                                .size(if (i == page) 12.dp else 8.dp)
                                .background(Color.White.copy(alpha = if (i <= page) 1f else 0.45f), CircleShape),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDone) {
                    Text(tr("건너뛰기 ▶▶", "Skip ▶▶", zh = "跳过 ▶▶", de = "Überspringen ▶▶", pt = "Pular ▶▶", es = "Saltar ▶▶", fr = "Passer ▶▶", ar = "تخطٍّ ▶▶", ru = "Пропустить ▶▶", hi = "छोड़ें ▶▶", ja = "スキップ ▶▶", th = "ข้าม ▶▶", vi = "Bỏ qua ▶▶", id = "Lewati ▶▶", tw = "跳過 ▶▶"), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            AnimatedContent(
                targetState = page,
                transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(250)) },
                modifier = Modifier.weight(1f),
                label = "prologue",
            ) { p ->
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.Center) {
                        PrologueArt(p)
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        prologueText(p),
                        color = Color(0xFF4A3466),
                        fontSize = 19.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.82f), RoundedCornerShape(24.dp))
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                    )
                }
            }
            Button(
                onClick = { if (page < PROLOGUE_PAGES - 1) page++ else onDone() },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Text(
                    if (page < PROLOGUE_PAGES - 1) storyNextLabel()
                    else tr("🐹 독립하러 가자!", "🐹 Let's go!", zh = "🐹 出发吧！", de = "🐹 Los geht's!", pt = "🐹 Vamos lá!", es = "🐹 ¡Vamos!", fr = "🐹 C'est parti !", ar = "🐹 هيا بنا!", ru = "🐹 Вперёд!", hi = "🐹 चलो!", ja = "🐹 独立しにいこう！", th = "🐹 ไปกันเลย!", vi = "🐹 Đi thôi!", id = "🐹 Ayo!", tw = "🐹 出發吧！"),
                    fontSize = 18.sp, fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

@Composable
private fun PrologueArt(page: Int) {
    val y = floatY()
    when (page) {
        // 1컷: 커다란 고양이 왕과 그 앞의 작은 햄스터들
        0 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("👑", fontSize = 40.sp, modifier = Modifier.offset(y = (-138).dp + y.dp))
            Art(R.drawable.art_cat_idle, 250.dp, Modifier.offset(y = (-10).dp + y.dp))
            Row(Modifier.align(Alignment.BottomCenter), horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                Art(R.drawable.art_ham_idle, 74.dp, Modifier.offset(y = (-y * 0.6f).dp))
                Art(R.drawable.art_ham_idle, 84.dp, Modifier.offset(y = (y * 0.6f).dp))
                Art(R.drawable.art_ham_idle, 74.dp, Modifier.offset(y = (-y * 0.6f).dp))
            }
        }
        // 2컷: 햄스터들의 외침 + 깃발
        1 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Row(horizontalArrangement = Arrangement.spacedBy((-30).dp), verticalAlignment = Alignment.Bottom) {
                Art(R.drawable.art_ham_happy, 120.dp, Modifier.offset(y = (y * 0.7f).dp))
                Art(R.drawable.art_ham_surprised, 170.dp, Modifier.offset(y = (-y).dp))
                Art(R.drawable.art_ham_happy, 120.dp, Modifier.offset(y = (y * 0.7f).dp))
            }
            WavingFlag(Modifier.size(90.dp).align(Alignment.TopCenter).offset(x = 70.dp, y = 6.dp))
        }
        // 3컷: 고양이 vs 햄스터, 💥
        2 -> {
            val t = rememberInfiniteTransition(label = "clash")
            val pulse by t.animateFloat(0.85f, 1.2f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "p")
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Art(R.drawable.art_cat_surprised, 160.dp, Modifier.offset(x = 10.dp, y = y.dp))
                    Art(R.drawable.art_ham_surprised, 160.dp, Modifier.offset(x = (-10).dp, y = (-y).dp))
                }
                Text("💥", fontSize = 56.sp, modifier = Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse })
            }
        }
        // 4컷: 플레이어 햄스터
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Art(R.drawable.art_ham_happy, 260.dp, Modifier.offset(y = y.dp))
            WavingFlag(Modifier.size(84.dp).align(Alignment.TopEnd).offset(x = (-24).dp, y = 10.dp))
        }
    }
}

/** 🏳️ 펄럭이는 햄스터 나라 깃발 (파스텔 무지개 줄무늬) */
@Composable
fun WavingFlag(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "flag")
    val ph by t.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(1_100)), label = "ph")
    Canvas(modifier) { drawFlag(ph) }
}

private fun DrawScope.drawFlag(phase: Float) {
    val w = size.width
    val h = size.height
    val poleX = w * 0.18f
    // 깃대
    drawRoundRect(Color(0xFF9C6B3E), Offset(poleX - w * 0.03f, h * 0.06f), Size(w * 0.06f, h * 0.92f), androidx.compose.ui.geometry.CornerRadius(6f))
    drawCircle(Color(0xFFFFD34D), w * 0.06f, Offset(poleX, h * 0.06f))
    // 천: 물결치게
    val top = h * 0.1f
    val fh = h * 0.42f
    val fw = w * 0.74f
    val path = Path()
    val steps = 16
    path.moveTo(poleX, top)
    for (i in 1..steps) {
        val x = poleX + fw * i / steps
        val wave = sin(phase + i * 0.55f) * h * 0.035f * (i / steps.toFloat())
        path.lineTo(x, top + wave)
    }
    for (i in steps downTo 0) {
        val x = poleX + fw * i / steps
        val wave = sin(phase + i * 0.55f) * h * 0.035f * (i / steps.toFloat())
        path.lineTo(x, top + fh + wave)
    }
    path.close()
    // 🌈 파스텔 무지개 줄무늬 (펄럭이는 천 모양 안에만)
    val stripes = listOf(
        Color(0xFFFFB3C7), Color(0xFFFFD1A6), Color(0xFFFFF0A8),
        Color(0xFFBDEBC1), Color(0xFFB5D8FF), Color(0xFFD6C2FF),
    )
    clipPath(path) {
        val sh = (fh + h * 0.08f) / stripes.size
        stripes.forEachIndexed { i, c ->
            drawRect(c, Offset(poleX, top - h * 0.04f + i * sh), Size(fw + 2f, sh + 1f))
        }
        // 살짝 반짝이는 광택
        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent), top, top + fh * 0.5f), Offset(poleX, top - h * 0.04f), Size(fw, fh * 0.5f))
    }
    drawPath(path, Color.White.copy(alpha = 0.6f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.012f))
}

// ======================= 🌈 독립 엔딩 =======================
/*
 * 땅을 사면 나오는 7컷 엔딩. 화면을 누르면 다음 컷, 건너뛰기 가능.
 * 0 고양이 왕궁에 소식 → 1 깃발 쿵 → 2 독립 축제 → 3 고양이 왕의 인정 → 4 밤의 마을
 * → 5 THE END (내 기록 · 얻은 효과) → 6 쿠키 영상 (다른 왕국의 고양이들…)
 */

private const val ENDING_PAGES = 7

private val SkyDusk = listOf(Color(0xFF8F86D9), Color(0xFFC6A8E8), Color(0xFFF6C9DE))
private val SkyFestival = listOf(Color(0xFF2E2463), Color(0xFF5B3F8F), Color(0xFFB06AA8))
private val SkyNight = listOf(Color(0xFF141A3D), Color(0xFF2A2F6B), Color(0xFF4B3F7A))
private val SkyStorm = listOf(Color(0xFF14101F), Color(0xFF2B2140), Color(0xFF4A3550))
private val Rainbow = listOf(
    Color(0xFFFF7FAE), Color(0xFFFFB86B), Color(0xFFFFE066),
    Color(0xFF8EDB9F), Color(0xFF7FB8FF), Color(0xFFB58CFF),
)

private fun endingSky(page: Int) = when (page) {
    2 -> SkyFestival
    4 -> SkyNight
    6 -> SkyStorm
    else -> SkyDusk
}

private fun endingText(page: Int, n: String): String = when (page) {
    0 -> tr(
        "고양이 왕궁에 놀라운 소식이 날아들었어요.\n\"꼬마 햄스터가… 10만 점을 모았다고?!\"",
        "Shocking news reached the Cat Palace.\n\"A little hamster collected… 100,000 points?!\"",
        zh = "惊人的消息传到了猫咪王宫。\n“一只小仓鼠……攒到了 10 万分？！”",
        de = "Eine Schocknachricht erreichte den Katzenpalast.\n\"Ein kleiner Hamster hat… 100.000 Punkte gesammelt?!\"", pt = "Uma notícia chocante chegou ao Palácio dos Gatos.\n\"Um hamsterzinho juntou… 100.000 pontos?!\"", es = "Una noticia impactante llegó al Palacio de los Gatos.\n\"¿Un hamstercito juntó… 100.000 puntos?!\"", fr = "Une nouvelle choc parvint au Palais des Chats.\n\"Un petit hamster a réuni… 100 000 points ?!\"", ar = "وصل خبر صادم إلى قصر القطط.\n\"هامستر صغير جمع… 100,000 نقطة؟!\"", ru = "В Кошачий дворец пришла невероятная новость.\n\"Маленький хомяк собрал… 100 000 очков?!\"", hi = "बिल्ली महल में चौंकाने वाली ख़बर पहुँची।\n\"एक नन्हे हैम्स्टर ने… 1,00,000 अंक जमा कर लिए?!\"", ja = "ネコ王宮におどろきの知らせが届きました。\n「ちびハムスターが…10万点を集めただと！？」", th = "ข่าวช็อกถึงวังแมว\n\"แฮมสเตอร์ตัวน้อยสะสมได้… 100,000 แต้ม?!\"", vi = "Tin sốc truyền đến Cung điện Mèo.\n\"Một chú hamster nhỏ đã gom được… 100.000 điểm?!\"", id = "Kabar mengejutkan sampai ke Istana Kucing.\n\"Seekor hamster kecil mengumpulkan… 100.000 poin?!\"", tw = "驚人的消息傳到了貓咪王宮。\n「一隻小倉鼠……攢到了 10 萬分？！」",
    )
    1 -> tr(
        "고양이 왕국 한가운데,\n🚩 깃발을 쿵! 꽂은 건 바로 $n!",
        "Right in the middle of the Cat Kingdom,\n$n planted the 🚩 flag with a THUD!",
        zh = "在猫咪王国的正中央，\n“咚！”插下 🚩 旗帜的正是 $n！",
        de = "Mitten im Katzenkönigreich\nrammte $n die 🚩 Flagge in den Boden. RUMMS!", pt = "Bem no meio do Reino dos Gatos,\n$n fincou a 🚩 bandeira com um TUM!", es = "Justo en medio del Reino de los Gatos,\n$n clavó la 🚩 bandera. ¡PUM!", fr = "En plein milieu du Royaume des Chats,\n$n planta le 🚩 drapeau dans un grand BOUM !", ar = "في قلب مملكة القطط تمامًا\nغرس $n 🚩 العلم بقوة. بوم!", ru = "Прямо посреди Кошачьего королевства\n$n с грохотом воткнул 🚩 флаг. БУМ!", hi = "बिल्ली साम्राज्य के ठीक बीचों-बीच\n$n ने 🚩 झंडा गाड़ दिया। धम्म!", ja = "ネコ王国のまんなかに\n🚩 旗をドン！と立てたのは $n！", th = "กลางอาณาจักรแมว\n${n} ปัก 🚩 ธงลงไป ปึก!", vi = "Ngay giữa Vương quốc Mèo,\n${n} cắm 🚩 lá cờ xuống, PHẬP!", id = "Tepat di tengah Kerajaan Kucing,\n${n} menancapkan 🚩 bendera, JLEB!", tw = "在貓咪王國的正中央，\n「咚！」插下 🚩 旗幟的正是 ${n}！",
    )
    2 -> tr(
        "숨어 있던 햄스터들이 하나둘 모여들었어요.\n밤새도록 🎆 독립 축제가 열렸답니다!",
        "Hamsters came out of hiding one by one.\nThe 🎆 Independence Festival lasted all night!",
        zh = "躲起来的仓鼠们一只只聚了过来。\n🎆 独立庆典热闹了一整夜！",
        de = "Einer nach dem anderen kamen die Hamster aus ihren Verstecken.\nDas 🎆 Unabhängigkeitsfest dauerte die ganze Nacht!", pt = "Um por um, os hamsters saíram dos esconderijos.\nA 🎆 Festa da Independência durou a noite toda!", es = "Los hámsteres salieron de sus escondites uno a uno.\n¡La 🎆 Fiesta de la Independencia duró toda la noche!", fr = "Un à un, les hamsters sortirent de leurs cachettes.\nLa 🎆 Fête de l'Indépendance dura toute la nuit !", ar = "خرجت الهامسترات من مخابئها واحدًا تلو الآخر.\nواستمر 🎆 مهرجان الاستقلال طوال الليل!", ru = "Один за другим хомяки вышли из укрытий.\n🎆 Праздник независимости длился всю ночь!", hi = "एक-एक करके हैम्स्टर छिपने की जगहों से निकल आए।\n🎆 आज़ादी का जश्न पूरी रात चला!", ja = "かくれていたハムスターたちが集まってきて、\n🎆 独立のお祭りは夜どおし続きました！", th = "แฮมสเตอร์ออกมาจากที่ซ่อนทีละตัว\n🎆 เทศกาลอิสรภาพจัดกันทั้งคืน!", vi = "Từng chú hamster rời chỗ trốn bước ra.\n🎆 Lễ hội Độc lập kéo dài suốt đêm!", id = "Satu per satu hamster keluar dari persembunyian.\n🎆 Pesta Kemerdekaan berlangsung semalaman!", tw = "躲起來的倉鼠們一隻隻聚了過來。\n🎆 獨立慶典熱鬧了一整夜！",
    )
    3 -> tr(
        "고양이 왕이 왕관을 살짝 들어 인사했어요.\n\"…인정한다, 꼬마. 이제 너희 땅이다.\"",
        "The Cat King tipped his crown.\n\"…Well played, little one. This land is yours.\"",
        zh = "猫咪国王轻轻抬起王冠致意。\n“……我认了，小家伙。这是你们的土地了。”",
        de = "Der Katzenkönig lüftete seine Krone.\n\"…Gut gespielt, Kleiner. Dieses Land gehört dir.\"", pt = "O Rei dos Gatos ergueu a coroa.\n\"…Bem jogado, pequenino. Esta terra é sua.\"", es = "El Rey de los Gatos alzó su corona.\n\"…Bien jugado, pequeño. Esta tierra es tuya.\"", fr = "Le Roi des Chats souleva sa couronne.\n\"…Bien joué, petit. Cette terre est à toi.\"", ar = "رفع ملك القطط تاجه.\n\"…أحسنت يا صغيري. هذه الأرض لك.\"", ru = "Кошачий король приподнял корону.\n\"…Хорошо сыграно, малыш. Эта земля твоя.\"", hi = "बिल्ली राजा ने अपना मुकुट उठाया।\n\"…शाबाश, नन्हे। यह ज़मीन तुम्हारी है।\"", ja = "ネコの王さまが王冠をちょっと上げてあいさつ。\n「…みとめよう、ちびすけ。ここはおまえたちの土地だ」", th = "ราชาแมวถอดมงกุฎคำนับ\n\"…เก่งมาก เจ้าตัวน้อย ดินแดนนี้เป็นของเจ้า\"", vi = "Vua Mèo ngả mũ miện.\n\"…Giỏi lắm, nhóc. Vùng đất này là của ngươi.\"", id = "Raja Kucing mengangkat mahkotanya.\n\"…Hebat, si kecil. Lahan ini milikmu.\"", tw = "貓咪國王輕輕抬起王冠致意。\n「……我認了，小家夥。這是你們的土地了。」",
    )
    4 -> tr(
        "작은 집들에 하나둘 불이 켜지고…\n이곳은 이제 🏡 '$n 마을'이에요.",
        "One by one, lights came on in the little houses…\nThis is now 🏡 '$n Village'.",
        zh = "小房子里一盏盏亮起了灯……\n这里现在是 🏡「$n 村」。",
        de = "Nach und nach gingen in den kleinen Häusern die Lichter an…\nDas ist jetzt 🏡 'Dorf $n'.", pt = "Uma a uma, as luzes das casinhas se acenderam…\nAgora este é o 🏡 'Vilarejo $n'.", es = "Una a una, se encendieron las luces de las casitas…\nAhora esto es la 🏡 'Aldea $n'.", fr = "Une à une, les lumières des petites maisons s'allumèrent…\nVoici désormais le 🏡 'Village $n'.", ar = "أُضيئت أنوار البيوت الصغيرة واحدًا تلو الآخر…\nهذه الآن 🏡 'قرية $n'.", ru = "Один за другим в домиках зажглись огни…\nТеперь это 🏡 'Деревня $n'.", hi = "एक-एक करके छोटे घरों में रोशनी जल उठी…\nअब यह है 🏡 '$n गाँव'।", ja = "小さな家にひとつ、またひとつと明かりがともり…\nここはもう 🏡「$n 村」です。", th = "ไฟในบ้านหลังน้อยค่อยๆ สว่างขึ้นทีละหลัง…\nที่นี่คือ 🏡 'หมู่บ้าน${n}' แล้ว", vi = "Từng ngọn đèn sáng lên trong những ngôi nhà nhỏ…\nNơi đây giờ là 🏡 'Làng ${n}'.", id = "Satu per satu lampu menyala di rumah-rumah kecil…\nKini inilah 🏡 'Desa ${n}'.", tw = "小房子裡一盞盞亮起了燈……\n這裡現在是 🏡「${n} 村」。",
    )
    6 -> tr(
        "…그런데 구름 너머 다른 고양이 왕국에도\n이 소식이 전해졌어요. 👀",
        "…but beyond the clouds, other Cat Kingdoms\nheard the news too. 👀",
        zh = "……然而，云的另一边，其他猫咪王国\n也听说了这个消息。👀",
        de = "…doch jenseits der Wolken hörten auch\nandere Katzenkönigreiche davon. 👀", pt = "…mas, além das nuvens, outros Reinos dos Gatos\ntambém ouviram a notícia. 👀", es = "…pero más allá de las nubes, otros Reinos de los Gatos\ntambién se enteraron. 👀", fr = "…mais au-delà des nuages, d'autres Royaumes des Chats\nont aussi appris la nouvelle. 👀", ar = "…لكن وراء السحاب، سمعت ممالك قطط أخرى\nبالخبر أيضًا. 👀", ru = "…но за облаками другие Кошачьи королевства\nтоже услышали эту новость. 👀", hi = "…पर बादलों के पार दूसरे बिल्ली साम्राज्यों ने\nभी यह ख़बर सुन ली। 👀", ja = "…でも、雲の向こうのほかのネコ王国にも\nこの知らせが届いていました。👀", th = "…แต่ไกลออกไปหลังเมฆ อาณาจักรแมวอื่นๆ\nก็ได้ยินข่าวนี้เหมือนกัน 👀", vi = "…nhưng bên kia những đám mây, các Vương quốc Mèo khác\ncũng đã nghe tin. 👀", id = "…tapi di balik awan, Kerajaan Kucing lainnya\njuga mendengar kabar ini. 👀", tw = "……然而，雲的另一邊，其他貓咪王國\n也聽說了這個消息。👀",
    )
    else -> ""
}

/** 🌈 땅을 사면 나오는 독립 엔딩 (7컷). [wins]·[landAt]은 크레딧에 표시 */
@Composable
fun LandEnding(name: String?, onDismiss: () -> Unit, wins: Int? = null, landAt: Long? = null) {
    var page by remember { mutableIntStateOf(0) }
    BackHandler(onBack = onDismiss)
    val n = name ?: tr("꼬마 햄스터", "Little Hamster", zh = "小仓鼠", de = "Kleiner Hamster", pt = "Hamsterzinho", es = "Hamstercito", fr = "Petit hamster", ar = "هامستر صغير", ru = "Маленький хомяк", hi = "नन्हा हैम्स्टर", ja = "ちびハムスター", th = "แฮมสเตอร์ตัวน้อย", vi = "Hamster Nhỏ", id = "Hamster Kecil", tw = "小倉鼠")
    val next: () -> Unit = { if (page < ENDING_PAGES - 1) page++ else onDismiss() }
    // 컷마다 하늘색이 천천히 바뀜
    val sky = endingSky(page).map { androidx.compose.animation.animateColorAsState(it, tween(700), label = "sky").value }
    DreamSky(sky) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(remember { MutableInteractionSource() }, indication = null) { next() }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(ENDING_PAGES) { i ->
                        Box(
                            Modifier
                                .size(if (i == page) 12.dp else 8.dp)
                                .background(Color.White.copy(alpha = if (i <= page) 1f else 0.45f), CircleShape),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text(tr("건너뛰기 ▶▶", "Skip ▶▶", zh = "跳过 ▶▶", de = "Überspringen ▶▶", pt = "Pular ▶▶", es = "Saltar ▶▶", fr = "Passer ▶▶", ar = "تخطٍّ ▶▶", ru = "Пропустить ▶▶", hi = "छोड़ें ▶▶", ja = "スキップ ▶▶", th = "ข้าม ▶▶", vi = "Bỏ qua ▶▶", id = "Lewati ▶▶", tw = "跳過 ▶▶"), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            AnimatedContent(
                targetState = page,
                transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(300)) },
                modifier = Modifier.weight(1f),
                label = "ending",
            ) { p ->
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (p == 5) {
                        EndingCredits(n, wins, landAt)
                    } else {
                        Box(Modifier.fillMaxWidth().height(330.dp), contentAlignment = Alignment.Center) { EndingArt(p, n) }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            endingText(p, n),
                            color = Color(0xFF4A3466),
                            fontSize = 18.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.86f), RoundedCornerShape(24.dp))
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                        )
                        if (p == 6) {
                            Spacer(Modifier.height(12.dp))
                            val t = rememberInfiniteTransition(label = "tbc")
                            val a by t.animateFloat(0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
                            Text("To be continued…", color = Color.White.copy(alpha = a), fontSize = 20.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
            Button(
                onClick = next,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Text(
                    if (page < ENDING_PAGES - 1) storyNextLabel()
                    else tr("🌈 우리 마을로", "🌈 Back to my village", zh = "🌈 回到我们的村子", de = "🌈 Zurück in mein Dorf", pt = "🌈 Voltar ao meu vilarejo", es = "🌈 Volver a mi aldea", fr = "🌈 Retour à mon village", ar = "🌈 العودة إلى قريتي", ru = "🌈 Назад в мою деревню", hi = "🌈 मेरे गाँव वापस", ja = "🌈 ぼくらの村へ", th = "🌈 กลับหมู่บ้านของฉัน", vi = "🌈 Về làng của tôi", id = "🌈 Kembali ke desaku", tw = "🌈 回到我們的村子"),
                    fontSize = 18.sp, fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

@Composable
private fun EndingArt(page: Int, n: String) {
    val y = floatY()
    when (page) {
        0 -> PalaceNews(y)
        1 -> FlagPlant(y)
        2 -> Festival()
        3 -> KingBows(y)
        4 -> NightVillage(n)
        else -> CloudCats()
    }
}

/** 0컷: 깜짝 놀란 고양이 왕에게 편지가 날아옴 */
@Composable
private fun PalaceNews(y: Float) {
    val fly = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fly.animateTo(1f, tween(1_100, easing = FastOutSlowInEasing)) }
    val t = rememberInfiniteTransition(label = "palace")
    val shock by t.animateFloat(0.9f, 1.15f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "s")
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // 왕궁 기둥
        Canvas(Modifier.fillMaxSize()) {
            val col = Color.White.copy(alpha = 0.35f)
            for (fx in listOf(0.08f, 0.86f)) {
                drawRoundRect(col, Offset(size.width * fx, size.height * 0.12f), Size(size.width * 0.06f, size.height * 0.8f), androidx.compose.ui.geometry.CornerRadius(8f))
                drawRoundRect(col, Offset(size.width * (fx - 0.02f), size.height * 0.08f), Size(size.width * 0.1f, size.height * 0.05f), androidx.compose.ui.geometry.CornerRadius(6f))
            }
        }
        Text("👑", fontSize = 40.sp, modifier = Modifier.offset(y = (-132).dp + y.dp))
        Art(R.drawable.art_cat_surprised, 240.dp, Modifier.offset(y = (-4).dp + y.dp))
        Text("‼️", fontSize = 34.sp, modifier = Modifier.offset(x = 92.dp, y = (-96).dp).graphicsLayer { scaleX = shock; scaleY = shock })
        // 📜 편지가 화면 밖에서 빙글 날아옴
        val f = fly.value
        Text(
            "📜", fontSize = 44.sp,
            modifier = Modifier
                .offset(x = (-190 + 120 * f).dp, y = (120 - 40 * f - 60 * sin(f * PI).toFloat()).dp)
                .graphicsLayer { rotationZ = 360f * (1 - f) },
        )
    }
}

/** 1컷: 깃발이 하늘에서 떨어져 쿵! 화면이 흔들리고 먼지가 일어남 */
@Composable
private fun FlagPlant(y: Float) {
    val plant = remember { Animatable(-320f) }
    val shake = remember { Animatable(0f) }
    val dust = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(250)
        plant.animateTo(0f, tween(420, easing = androidx.compose.animation.core.CubicBezierEasing(0.55f, 0f, 1f, 0.45f)))
        com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.MARK_STAMP)
        launch { dust.animateTo(1f, tween(800)) }
        shake.snapTo(1f)
        shake.animateTo(0f, tween(500))
        kotlinx.coroutines.delay(200)
        com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.RANK_UP)
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { translationX = sin(shake.value * 40f) * 14f * shake.value; translationY = shake.value * 6f },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Hill(Modifier.fillMaxWidth().height(100.dp))
        WavingFlag(Modifier.size(170.dp).align(Alignment.Center).offset(x = 50.dp, y = (plant.value - 40).dp))
        Art(R.drawable.art_ham_happy, 190.dp, Modifier.align(Alignment.BottomStart).offset(x = 4.dp, y = (-30 + y).dp))
        // 먼지
        if (dust.value in 0.01f..0.99f) Canvas(Modifier.fillMaxSize()) {
            val base = Offset(size.width * 0.5f + 50.dp.toPx() - 170.dp.toPx() * 0.32f, size.height * 0.5f - 40.dp.toPx() + 170.dp.toPx() * 0.48f)
            val q = dust.value
            for (i in 0 until 10) {
                val ang = PI.toFloat() * (i / 9f)
                val d = 20.dp.toPx() + q * 70.dp.toPx()
                drawCircle(Color.White.copy(alpha = 0.7f * (1 - q)), (6 + i % 3 * 3).dp.toPx() * (1 - q * 0.5f), Offset(base.x - kotlin.math.cos(ang) * d, base.y - sin(ang) * d * 0.35f))
            }
        }
    }
}

/** 2컷: 폭죽이 터지고 햄스터들이 줄지어 콩콩 */
@Composable
private fun Festival() {
    LaunchedEffect(Unit) { com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.WEEKLY) }
    val t = rememberInfiniteTransition(label = "fest")
    val ph by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2_400, easing = androidx.compose.animation.core.LinearEasing)), label = "ph")
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val spots = listOf(0.2f to 0.18f, 0.75f to 0.12f, 0.5f to 0.3f, 0.88f to 0.38f, 0.12f to 0.42f)
            spots.forEachIndexed { k, (fx, fy) ->
                val q = (ph + k / spots.size.toFloat()) % 1f
                val c = Offset(size.width * fx, size.height * fy)
                if (q < 0.18f) {
                    // 쏘아 올라가는 불꽃
                    val up = q / 0.18f
                    drawCircle(Color.White, 3.dp.toPx(), Offset(c.x, c.y + (1 - up) * size.height * 0.4f))
                } else {
                    val b = (q - 0.18f) / 0.82f
                    val r = 26.dp.toPx() + b * 44.dp.toPx()
                    for (i in 0 until 14) {
                        val ang = i / 14f * 2 * PI.toFloat()
                        val col = Rainbow[(i + k) % Rainbow.size].copy(alpha = (1 - b))
                        val p = Offset(c.x + kotlin.math.cos(ang) * r, c.y + sin(ang) * r + b * b * 30.dp.toPx())
                        drawLine(col.copy(alpha = col.alpha * 0.5f), Offset(c.x + kotlin.math.cos(ang) * r * 0.6f, c.y + sin(ang) * r * 0.6f + b * b * 18.dp.toPx()), p, 2.dp.toPx())
                        drawCircle(col, 3.5f.dp.toPx(), p)
                    }
                }
            }
        }
        Hill(Modifier.fillMaxWidth().height(70.dp), night = true)
        Row(Modifier.padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy((-22).dp), verticalAlignment = Alignment.Bottom) {
            for (i in 0 until 5) {
                val hop = kotlin.math.abs(sin((ph * 4 + i * 0.37f) * PI.toFloat())) * 26f
                Art(if (i == 2) R.drawable.art_ham_happy else R.drawable.art_ham_idle, if (i == 2) 120.dp else 86.dp, Modifier.offset(y = (-hop).dp))
            }
        }
        WavingFlag(Modifier.size(80.dp).align(Alignment.BottomEnd).offset(x = (-8).dp, y = (-80).dp))
    }
}

/** 3컷: 고양이 왕이 왕관을 들어 인사 */
@Composable
private fun KingBows(y: Float) {
    val bow = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(500)
        bow.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val b = bow.value
        Text(
            "👑", fontSize = 40.sp,
            modifier = Modifier
                .offset(x = (-40 + 28 * b).dp, y = (-118 - 40 * b).dp + y.dp)
                .graphicsLayer { rotationZ = -24f * b },
        )
        Art(R.drawable.art_cat_idle, 210.dp, Modifier.offset(x = (-40).dp, y = (-4).dp + y.dp).graphicsLayer { rotationZ = -6f * b })
        Art(R.drawable.art_ham_happy, 130.dp, Modifier.align(Alignment.BottomEnd).offset(x = (-10).dp, y = (-20 - y * 0.6f).dp))
        if (b > 0.9f) Text("✨", fontSize = 30.sp, modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-110).dp, y = (-120).dp))
    }
}

/** 4컷: 밤의 마을. 집집마다 창문에 불이 하나씩 켜지고 팻말이 섬 */
@Composable
private fun NightVillage(n: String) {
    val lights = remember { Animatable(0f) }
    LaunchedEffect(Unit) { lights.animateTo(1f, tween(2_200)) }
    val t = rememberInfiniteTransition(label = "night")
    val glow by t.animateFloat(0.75f, 1f, infiniteRepeatable(tween(1_200), RepeatMode.Reverse), label = "g")
    val houses = listOf(Triple(0.06f, 0.62f, 0.2f), Triple(0.3f, 0.52f, 0.26f), Triple(0.6f, 0.58f, 0.22f), Triple(0.8f, 0.66f, 0.17f))
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            // 🌙 달
            val moon = Offset(size.width * 0.82f, size.height * 0.14f)
            drawCircle(Color(0xFFFFF3B0).copy(alpha = 0.25f), 46.dp.toPx(), moon)
            drawCircle(Color(0xFFFFF3B0), 28.dp.toPx(), moon)
            drawCircle(Color(0xFF2A2F6B), 24.dp.toPx(), Offset(moon.x + 12.dp.toPx(), moon.y - 6.dp.toPx()))
            // 집
            houses.forEachIndexed { i, (fx, fy, fw) ->
                val w = size.width * fw
                val x = size.width * fx
                val top = size.height * fy
                val h = w * 0.75f
                val roof = Path().apply {
                    moveTo(x - w * 0.08f, top); lineTo(x + w / 2, top - w * 0.5f); lineTo(x + w * 1.08f, top); close()
                }
                drawRect(Color(0xFF6E5A8F), Offset(x, top), Size(w, h))
                drawPath(roof, Color(0xFFB0557E))
                val on = lights.value * houses.size > i + 0.3f
                val win = if (on) Color(0xFFFFE27A).copy(alpha = glow) else Color(0xFF3B3160)
                if (on) drawCircle(Color(0xFFFFE27A).copy(alpha = 0.18f * glow), w * 0.5f, Offset(x + w * 0.3f, top + h * 0.38f))
                drawRect(win, Offset(x + w * 0.16f, top + h * 0.22f), Size(w * 0.26f, h * 0.3f))
                drawRect(win, Offset(x + w * 0.58f, top + h * 0.22f), Size(w * 0.26f, h * 0.3f))
                drawRect(Color(0xFF4A3466), Offset(x + w * 0.4f, top + h * 0.58f), Size(w * 0.2f, h * 0.42f))
            }
        }
        Hill(Modifier.fillMaxWidth().height(80.dp), night = true)
        // 팻말
        Column(
            Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 34.dp).alpha(((lights.value - 0.6f) / 0.4f).coerceIn(0f, 1f)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                tr("🏡 $n 마을", "🏡 $n Village", zh = "🏡 $n 村", de = "🏡 Dorf $n", pt = "🏡 Vilarejo $n", es = "🏡 Aldea $n", fr = "🏡 Village $n", ar = "🏡 قرية $n", ru = "🏡 Деревня $n", hi = "🏡 $n गाँव", ja = "🏡 $n 村", th = "🏡 หมู่บ้าน${n}", vi = "🏡 Làng ${n}", id = "🏡 Desa ${n}", tw = "🏡 ${n} 村"),
                fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color(0xFF5A3A1E), maxLines = 1,
                modifier = Modifier.background(Color(0xFFE9C38E), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
            )
            Box(Modifier.size(width = 6.dp, height = 30.dp).background(Color(0xFF9C6B3E)))
        }
        WavingFlag(Modifier.size(70.dp).align(Alignment.BottomEnd).offset(x = (-14).dp, y = (-74).dp))
    }
}

/** 6컷 (쿠키 영상): 구름 사이로 낯선 고양이 그림자들이 빼꼼 */
@Composable
private fun CloudCats() {
    val t = rememberInfiniteTransition(label = "cloudcats")
    val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2_600, easing = androidx.compose.animation.core.LinearEasing)), label = "b")
    val shadow = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF0B0814).copy(alpha = 0.92f))
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val cats = listOf(Triple(-110, -40, 120), Triple(0, -90, 150), Triple(110, -30, 120))
        cats.forEachIndexed { i, (x, yy, s) ->
            val up = sin((bob + i * 0.3f) * 2 * PI).toFloat() * 8f
            Box(Modifier.offset(x = x.dp, y = (yy + up).dp)) {
                Image(painterResource(R.drawable.art_cat_idle), null, Modifier.size(s.dp), colorFilter = shadow)
                // 반짝이는 눈
                val blink = if (((bob * 3 + i * 0.4f) % 1f) < 0.08f) 0.1f else 1f
                Canvas(Modifier.size(s.dp)) {
                    // 뾰족 귀 (방울 그림이라 실루엣이 동그라미뿐이어서)
                    val dark = Color(0xFF0B0814)
                    for (sx in listOf(-1f, 1f)) {
                        val ear = Path().apply {
                            moveTo(size.width * (0.5f + sx * 0.08f), size.height * 0.3f)
                            lineTo(size.width * (0.5f + sx * 0.3f), size.height * 0.04f)
                            lineTo(size.width * (0.5f + sx * 0.36f), size.height * 0.42f)
                            close()
                        }
                        drawPath(ear, dark)
                    }
                    for (ex in listOf(0.38f, 0.62f)) drawOval(Color(0xFFFFE066), Offset(size.width * ex - 5.dp.toPx(), size.height * 0.42f), Size(10.dp.toPx(), 12.dp.toPx() * blink))
                }
            }
        }
        // 앞 구름
        Canvas(Modifier.fillMaxSize()) {
            val cloud = Color(0xFF6B5A86)
            for (i in 0..6) drawCircle(cloud, size.width * 0.15f, Offset(size.width * (i / 6f), size.height * 0.72f + (i % 2) * 16.dp.toPx()))
            drawRect(cloud, Offset(0f, size.height * 0.76f), Size(size.width, size.height * 0.24f))
        }
    }
}

/** 5컷: THE END. 내 기록 + 독립 햄스터가 된 뒤 얻은 효과 */
@Composable
private fun EndingCredits(n: String, wins: Int?, landAt: Long?) {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.WIN)
        pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 220f))
    }
    val y = floatY(amp = 5f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "🎉 THE END 🎉", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.graphicsLayer { scaleX = 0.5f + 0.5f * pop.value; scaleY = 0.5f + 0.5f * pop.value },
        )
        Spacer(Modifier.height(6.dp))
        Box(Modifier.size(width = 260.dp, height = 170.dp), contentAlignment = Alignment.BottomCenter) {
            Hill(Modifier.fillMaxWidth().height(60.dp))
            WavingFlag(Modifier.size(110.dp).align(Alignment.TopEnd).offset(x = (-10).dp, y = 4.dp))
            Art(R.drawable.art_ham_happy, 140.dp, Modifier.align(Alignment.BottomStart).offset(x = 16.dp, y = (-18 + y).dp))
        }
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(24.dp))
                .padding(18.dp)
                .alpha(pop.value.coerceIn(0f, 1f)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IndependentBadge()
            Spacer(Modifier.height(6.dp))
            Text(n, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color(0xFF4A3466), maxLines = 1)
            val stats = listOfNotNull(
                landAt?.let {
                    val d = java.text.SimpleDateFormat("yyyy.MM.dd", java.util.Locale.ROOT).format(java.util.Date(it))
                    tr("🗓 독립한 날 $d", "🗓 Freed on $d", zh = "🗓 独立日 $d", de = "🗓 Befreit am $d", pt = "🗓 Livre desde $d", es = "🗓 Libre desde $d", fr = "🗓 Libéré le $d", ar = "🗓 حرّ منذ $d", ru = "🗓 Свободен с $d", hi = "🗓 आज़ाद हुए: $d", ja = "🗓 独立した日 $d", th = "🗓 ได้อิสรภาพเมื่อ ${d}", vi = "🗓 Độc lập ngày ${d}", id = "🗓 Merdeka pada ${d}", tw = "🗓 獨立日 ${d}")
                },
                wins?.takeIf { it > 0 }?.let { tr("🏆 승리 ${it}번", "🏆 $it wins", zh = "🏆 胜利 $it 次", de = "🏆 $it Siege", pt = "🏆 $it vitórias", es = "🏆 $it victorias", fr = "🏆 $it victoires", ar = "🏆 $it فوز", ru = "🏆 Побед: $it", hi = "🏆 $it जीत", ja = "🏆 勝利 ${it}回", th = "🏆 ชนะ ${it} ครั้ง", vi = "🏆 ${it} trận thắng", id = "🏆 ${it} kemenangan", tw = "🏆 勝利 ${it} 次") },
            )
            if (stats.isNotEmpty()) {
                Text(stats.joinToString("  ·  "), fontSize = 14.sp, color = Color(0xFF8A6FA8), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                tr("독립 햄스터 특권", "Free Hamster perks", zh = "独立仓鼠特权", de = "Vorteile freier Hamster", pt = "Vantagens do Hamster Livre", es = "Ventajas del Hámster Libre", fr = "Avantages du Hamster Libre", ar = "مزايا الهامستر الحر", ru = "Привилегии свободного хомяка", hi = "आज़ाद हैम्स्टर के फ़ायदे", ja = "独立ハムスターの特典", th = "สิทธิพิเศษแฮมสเตอร์อิสระ", vi = "Đặc quyền Hamster Độc lập", id = "Keistimewaan Hamster Merdeka", tw = "獨立倉鼠特權"),
                fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color(0xFF4A3466),
            )
            Spacer(Modifier.height(6.dp))
            for (line in landPerks()) {
                Text(line, fontSize = 14.sp, lineHeight = 20.sp, color = Color(0xFF4A3466), textAlign = TextAlign.Center)
            }
        }
    }
}

/** 독립 햄스터가 받는 효과 목록 (엔딩 크레딧 · 상점 설명) */
fun landPerks(): List<String> = listOf(
    tr("🌾 매일 출석하면 땅 수확 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS}", "🌾 Land harvest: 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS} every check-in",
        zh = "🌾 每天签到收获 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS}", de = "🌾 Landernte: 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS} bei jedem Check-in", pt = "🌾 Colheita da terra: 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS} a cada presença diária", es = "🌾 Cosecha de la tierra: 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS} con cada asistencia", fr = "🌾 Récolte de la terre : 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS} à chaque présence", ar = "🌾 حصاد الأرض: 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS} مع كل تسجيل حضور", ru = "🌾 Урожай с земли: 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS} за каждый ежедневный вход", hi = "🌾 ज़मीन की फ़सल: हर हाज़िरी पर 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS}", ja = "🌾 毎日の出席で収穫 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS}", th = "🌾 เก็บเกี่ยวดินแดน: 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS} ทุกครั้งที่เช็กอิน", vi = "🌾 Thu hoạch vùng đất: 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS} mỗi lần điểm danh", id = "🌾 Panen lahan: 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS} tiap absen", tw = "🌾 每天簽到收穫 💰 +${com.bubble.game.game.Shop.LAND_HARVEST_COINS}"),
    tr("🚩 공격하면 상대 방울에 무지개 깃발", "🚩 Rainbow flag on bubbles you hit", zh = "🚩 攻击时在对方泡泡插上彩虹旗", de = "🚩 Regenbogenflagge auf getroffenen Blasen", pt = "🚩 Bandeira arco-íris nas bolhas atacadas", es = "🚩 Bandera arcoíris en las burbujas que atacas", fr = "🚩 Drapeau arc-en-ciel sur les bulles touchées", ar = "🚩 علم قوس قزح على الفقاعات التي تهاجمها", ru = "🚩 Радужный флаг на атакованных пузырях", hi = "🚩 जिन बबल पर हमला करो उन पर इंद्रधनुषी झंडा", ja = "🚩 攻撃した泡に虹の旗", th = "🚩 ธงสายรุ้งบนฟองที่คุณโจมตี", vi = "🚩 Cờ cầu vồng trên bong bóng bạn đánh trúng", id = "🚩 Bendera pelangi di gelembung yang kamu serang", tw = "🚩 攻擊時在對方泡泡插上彩虹旗"),
    tr("🏳️ 대전 입장 때 무지개 카드와 깃발", "🏳️ Rainbow card & flag when a battle starts", zh = "🏳️ 对战入场时的彩虹卡片和旗帜", de = "🏳️ Regenbogenkarte & Flagge zum Duellbeginn", pt = "🏳️ Cartão e bandeira arco-íris no início da batalha", es = "🏳️ Tarjeta y bandera arcoíris al empezar la batalla", fr = "🏳️ Carte et drapeau arc-en-ciel au début du combat", ar = "🏳️ بطاقة وعلم قوس قزح عند بدء المعركة", ru = "🏳️ Радужная карточка и флаг в начале боя", hi = "🏳️ लड़ाई शुरू होने पर इंद्रधनुषी कार्ड और झंडा", ja = "🏳️ 対戦入場で虹のカードと旗", th = "🏳️ การ์ดและธงสายรุ้งเมื่อเริ่มแข่ง", vi = "🏳️ Thẻ & cờ cầu vồng khi trận bắt đầu", id = "🏳️ Kartu & bendera pelangi saat laga dimulai", tw = "🏳️ 對戰入場時的彩虹卡片和旗幟"),
    tr("🌈 칭호 '독립 햄스터' · 랭킹 깃발", "🌈 'Free Hamster' title · flag on the ranking", zh = "🌈 称号“独立仓鼠”· 排行榜旗帜", de = "🌈 Titel 'Freier Hamster' · Flagge in der Rangliste", pt = "🌈 Título 'Hamster Livre' · bandeira no ranking", es = "🌈 Título 'Hámster Libre' · bandera en el ranking", fr = "🌈 Titre 'Hamster Libre' · drapeau au classement", ar = "🌈 لقب 'الهامستر الحر' · علم في الترتيب", ru = "🌈 Титул 'Свободный хомяк' · флаг в рейтинге", hi = "🌈 'आज़ाद हैम्स्टर' उपाधि · रैंकिंग में झंडा", ja = "🌈 称号「独立ハムスター」· ランキングの旗", th = "🌈 ฉายา 'แฮมสเตอร์อิสระ' · ธงในกระดานอันดับ", vi = "🌈 Danh hiệu 'Hamster Độc lập' · cờ trên bảng xếp hạng", id = "🌈 Gelar 'Hamster Merdeka' · bendera di peringkat", tw = "🌈 稱號「獨立倉鼠」· 排行榜旗幟"),
)

/** 초록 언덕 + 작은 꽃 ([night]면 어둡게) */
@Composable
private fun Hill(modifier: Modifier, night: Boolean = false) {
    Canvas(modifier) {
        val a = if (night) Color(0xFF3E6B5A) else Color(0xFF9BD58A)
        val b = if (night) Color(0xFF4F7F69) else Color(0xFFB9E7A5)
        drawOval(a, Offset(-size.width * 0.1f, size.height * 0.25f), Size(size.width * 1.2f, size.height * 1.5f))
        drawOval(b, Offset(size.width * 0.08f, size.height * 0.32f), Size(size.width * 0.84f, size.height * 0.55f))
        if (!night) {
            val flowers = listOf(0.15f to 0.62f, 0.3f to 0.48f, 0.72f to 0.52f, 0.86f to 0.66f)
            for ((fx, fy) in flowers) {
                drawCircle(Color(0xFFFFB3CF), 7f, Offset(size.width * fx, size.height * fy))
                drawCircle(Color(0xFFFFE066), 3f, Offset(size.width * fx, size.height * fy))
            }
        }
    }
}

/** "🌈 독립 햄스터" 칭호 배지 */
@Composable
fun IndependentBadge(modifier: Modifier = Modifier) {
    Text(
        tr("🌈 독립 햄스터", "🌈 Free Hamster", zh = "🌈 独立仓鼠", de = "🌈 Freier Hamster", pt = "🌈 Hamster Livre", es = "🌈 Hámster Libre", fr = "🌈 Hamster Libre", ar = "🌈 الهامستر الحر", ru = "🌈 Свободный хомяк", hi = "🌈 आज़ाद हैम्स्टर", ja = "🌈 独立ハムスター", th = "🌈 แฮมสเตอร์อิสระ", vi = "🌈 Hamster Độc lập", id = "🌈 Hamster Merdeka", tw = "🌈 獨立倉鼠"),
        fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White,
        modifier = modifier
            .background(Brush.horizontalGradient(listOf(Color(0xFFFF7FAE), Color(0xFFB58CFF))), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** 아직 독립 전 (🌈 땅을 사지 않음) 표시 */
@Composable
fun NotIndependentBadge(modifier: Modifier = Modifier) {
    Text(
        tr("🏰 아직 고양이 왕국", "🏰 Not free yet", zh = "🏰 尚未独立", de = "🏰 Noch nicht frei", pt = "🏰 Ainda não é livre", es = "🏰 Aún no eres libre", fr = "🏰 Pas encore libre", ar = "🏰 لست حرًا بعد", ru = "🏰 Пока не свободен", hi = "🏰 अभी आज़ाद नहीं", ja = "🏰 まだネコ王国", th = "🏰 ยังไม่อิสระ", vi = "🏰 Chưa độc lập", id = "🏰 Belum merdeka", tw = "🏰 尚未獨立"),
        fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.6f),
        modifier = modifier
            .background(Ui.text.copy(alpha = 0.08f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** 상점의 땅 그림: 작은 언덕 위 깃발 */
@Composable
fun LandArt(modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxWidth().height(30.dp)) {
            drawOval(Color(0xFF9BD58A), Offset(0f, size.height * 0.2f), Size(size.width, size.height * 1.4f))
        }
        WavingFlag(Modifier.size(64.dp).align(Alignment.TopCenter).offset(x = 8.dp, y = (-2).dp))
        Art(R.drawable.art_ham_idle, 44.dp, Modifier.align(Alignment.BottomStart).offset(x = 2.dp, y = (-4).dp))
    }
}
