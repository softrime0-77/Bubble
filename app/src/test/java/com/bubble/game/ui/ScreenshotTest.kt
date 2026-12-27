package com.bubble.game.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.bubble.game.game.Board
import com.bubble.game.game.Side
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 화면 확인용 스크린샷. SCREENSHOT_DIR 환경변수가 있을 때만 파일로 저장합니다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class ScreenshotTest {
    private companion object {
        /** SHOT_LANG=en/ja/zh/… 이면 그 언어 화면으로 (스토어 스크린샷용, 기본은 한국어) */
        val LANG = com.bubble.game.i18n.Lang.Code.entries.firstOrNull { it.tag == System.getenv("SHOT_LANG") } ?: com.bubble.game.i18n.Lang.Code.KO
        val EN = LANG == com.bubble.game.i18n.Lang.Code.EN
        val KO = LANG == com.bubble.game.i18n.Lang.Code.KO
        /** 스토어 스크린샷 언어별 문구 (한국어 · 영어 · 일본어, 나머지 언어는 영어 이름) */
        fun pick(ko: String, en: String, ja: String) = when (LANG) {
            com.bubble.game.i18n.Lang.Code.KO -> ko
            com.bubble.game.i18n.Lang.Code.JA -> ja
            else -> en
        }
        /** VS 화면의 내 나라 (그 나라 스토어 스크린샷처럼) */
        val MY_COUNTRY = mapOf("ko" to "KR", "en" to "KR", "ja" to "JP", "zh" to "CN", "hi" to "IN", "es" to "ES", "fr" to "FR", "ar" to "SA",
            "de" to "DE", "pt" to "BR", "ru" to "RU", "th" to "TH", "vi" to "VN", "id" to "ID", "tw" to "TW").getValue(LANG.tag)
        val OPP_COUNTRY = if (LANG == com.bubble.game.i18n.Lang.Code.JA) "TW" else "JP"
        fun nextLabel() = com.bubble.game.i18n.tr("다음 ▶", "Next ▶", zh = "下一页 ▶", ja = "つぎ ▶", th = "ถัดไป ▶", vi = "Tiếp ▶", id = "Lanjut ▶", hi = "आगे ▶", ar = "التالي ▶", es = "Siguiente ▶", fr = "Suivant ▶", de = "Weiter ▶", pt = "Próximo ▶", ru = "Далее ▶", tw = "下一頁 ▶")
        fun shopLabel() = com.bubble.game.i18n.tr("🛒 상점", "🛒 Shop", zh = "🛒 商店", hi = "🛒 दुकान", es = "🛒 Tienda", fr = "🛒 Boutique", ar = "🛒 المتجر", de = "🛒 Shop", pt = "🛒 Loja", ru = "🛒 Магазин", ja = "🛒 ショップ", th = "🛒 ร้านค้า", vi = "🛒 Cửa hàng", id = "🛒 Toko", tw = "🛒 商店")
    }

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @org.junit.Before
    fun korean() {
        // SHOT_LANG=en/ja 이면 그 언어 화면으로 (스토어 스크린샷용, 기본은 한국어)
        com.bubble.game.i18n.Lang.setForTest(LANG)
        // 다른 화면 스크린샷이 📜 프롤로그에 가려지지 않게 (프롤로그 테스트는 직접 띄움)
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("bubble_prefs", android.content.Context.MODE_PRIVATE).edit().putBoolean("prologueSeen", true)
            // 하루 한 번 저절로 뜨는 출석 팝업이 다른 화면을 가리지 않게
            .putString("checkinPopupDay", com.bubble.game.data.OnlineRepository.today()).commit()
    }

    @Test
    fun prologue() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215)) }
        rule.setContent { BubbleApp(vm) }
        vm.showPrologue()
        for (page in 1..4) {
            shot("prologue_$page", 1_200)
            if (page < 4) rule.onNodeWithText(nextLabel()).performClick()
        }
    }

    @Test
    fun landEnding() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215).copy(land = true, landAt = 1_764_400_000_000, tutorialDone = true, tutorialSeen = true), landEnding = true) }
        rule.setContent { BubbleApp(vm) }
        // 7컷: 다음 ▶ 으로 넘기며 한 장씩
        for (page in 1..7) {
            shot("land_ending_$page", 2_500)
            if (page < 7) rule.onNodeWithText(nextLabel()).performClick()
        }
    }

    /** 👑 왕관 햄스터 VS 입장 (레드카펫 + 왕관) → 대전 이름표의 👑 */
    @Test
    fun vsIntroCrown() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.HARD)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, gameId = "g1", myName = pick("말랑고양이42", "FluffyCat42", "ふわふわネコ42"), opponentName = "SleepyCat77",
                myCountry = "KR", opponentCountry = "JP", myScore = 7300, opponentScore = 2400,
                mySide = Side.CAT, turn = Side.CAT, busy = false,
                mySkin = com.bubble.game.game.Animal.CROWN, opponentSkin = com.bubble.game.game.Animal.PIRATE,
            )
        }
        shot("vs_crown", 1_800)
        shot("game_crown_tag", 3_000)
    }

    /** 🚩 독립 햄스터끼리 만났을 때 VS 입장 연출 */
    @Test
    fun vsIntroLand() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.HARD)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, gameId = "g1", myName = pick("말랑고양이42", "FluffyCat42", "ふわふわネコ42"), opponentName = "SleepyCat77",
                myCountry = "KR", opponentCountry = "JP", myScore = 7300, opponentScore = 2400,
                mySide = Side.CAT, turn = Side.CAT, busy = false, myLand = true, opponentLand = true,
            )
        }
        shot("vs_land", 1_400)
    }

    /** 🔁 로비에서도 뒤에서 사람 상대를 찾는 중 (아래 작은 표시) */
    @Test
    fun lobbyBackgroundMatch() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215).copy(tutorialSeen = true), bgMatchUntil = System.currentTimeMillis() + 9 * 60_000L + 41_000L) }
        rule.setContent { BubbleApp(vm) }
        shot("bg_match_lobby")
    }

    /** 🔁 매칭을 기다리며 AI와 두는 중: 위쪽 줄에 "사람 찾는 중" + VS 소개 안내 */
    @Test
    fun aiGameBackgroundMatch() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215).copy(tutorialSeen = true), bgMatchUntil = System.currentTimeMillis() + 9 * 60_000L + 41_000L) }
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame { it.copy(fallbackAi = true, showIntro = true, gameId = "g1", online = true, myName = "말랑햄스터42") }
        shot("bg_match_vs_intro", 1_000)
        vm.debugSetGame { it.copy(showIntro = false) }
        shot("bg_match_game", 4_000)
    }

    /** 🌾 땅 수확이 붙은 출석 팝업 */
    @Test
    fun checkinHarvest() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(500).copy(land = true, tutorialDone = true, tutorialSeen = true), checkin = CheckinReward(3, 10, false, panda = 10, harvest = 15)) }
        rule.setContent { BubbleApp(vm) }
        shot("checkin_harvest", 2_500)
    }

    @Test
    fun landShopAndBadge() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(100_500)) }
        rule.setContent { BubbleApp(vm) }
        shot("land_lobby_before", 900)
        vm.openShop()
        rule.mainClock.advanceTimeBy(900)
        // 🚩 땅은 🧪 아이템 탭 맨 아래
        rule.onNodeWithText(com.bubble.game.i18n.tr("🧪 아이템", "🧪 Items", zh = "🧪 道具", hi = "🧪 आइटम", es = "🧪 Objetos", fr = "🧪 Objets", ar = "🧪 العناصر", de = "🧪 Items", pt = "🧪 Itens", ru = "🧪 Предметы", ja = "🧪 アイテム", th = "🧪 ไอเทม", vi = "🧪 Vật phẩm", id = "🧪 Item", tw = "🧪 道具")).performClick()
        rule.mainClock.advanceTimeBy(600)
        // 상점 맨 아래(🚩 땅)까지 쓸어 올리기
        repeat(8) {
            rule.onNodeWithText(shopLabel(), useUnmergedTree = true).performTouchInput { swipeUp(startY = bottom + 1500f, endY = top - 1500f) }
            rule.mainClock.advanceTimeBy(400)
        }
        shot("land_shop", 900)
        vm.debugSetLobby { it.copy(profile = richProfile(500).copy(land = true)) }
        vm.closeShop()
        shot("land_lobby_badge", 900)
    }

    @Test
    fun shopSkinArt() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215)) }
        rule.setContent { BubbleApp(vm) }
        vm.openShop()
        rule.mainClock.advanceTimeBy(900)
        // 상점을 조금씩 쓸어 올리며 캐릭터 카드들 찍기
        for (i in 1..4) {
            repeat(2) {
                rule.onNodeWithText(shopLabel(), useUnmergedTree = true).performTouchInput { swipeUp(startY = bottom + 1400f, endY = top - 600f) }
                rule.mainClock.advanceTimeBy(300)
            }
            shot("shop_skins_$i", 600)
        }
    }

    @Test
    fun landRankingRows() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            androidx.compose.foundation.layout.Column(
                androidx.compose.ui.Modifier.background(androidx.compose.ui.graphics.Color.White).padding(16.dp),
            ) { rankedSample().take(6).mapIndexed { i, r -> r.copy(land = i % 2 == 1) }.forEach { RankingRow(it, me = false) {} } }
        }
        shot("land_ranking_rows", 700)
    }

    /** 다이얼로그는 별도 창이라, 가장 위에 떠 있는 창을 찍습니다. */
    private fun topWindowView(): android.view.View? = runCatching {
        val wmg = Class.forName("android.view.WindowManagerGlobal")
        val inst = wmg.getMethod("getInstance").invoke(null)
        val f = wmg.getDeclaredField("mViews").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        (f.get(inst) as List<android.view.View>).lastOrNull { it.isShown && it.width > 0 }
    }.getOrNull()

    private fun shot(name: String, advanceMs: Long = 600) {
        rule.mainClock.advanceTimeBy(advanceMs)
        val dir = System.getenv("SCREENSHOT_DIR") ?: return
        val root = rule.activity.window.decorView.rootView
        val top = topWindowView() ?: root
        val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread {
            val c = android.graphics.Canvas(bmp)
            root.draw(c)
            // AlertDialog 같은 작은 창: 화면 위에 어둡게 깔고 제자리에 그림 (전체 화면 창은 그대로)
            if (top !== root) {
                if (top.width < root.width || top.height < root.height) c.drawColor(0x99000000.toInt())
                val at = IntArray(2).also { top.getLocationOnScreen(it) }
                val x = if (at[0] == 0 && top.width < root.width) (root.width - top.width) / 2f else at[0].toFloat()
                val y = if (at[1] == 0 && top.height < root.height) (root.height - top.height) / 2f else at[1].toFloat()
                c.save(); c.translate(x, y); top.draw(c); c.restore()
            }
        }
        File(dir).mkdirs()
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** 🐾 로비 캐릭터 → 설명 팝업 → 캐릭터 바꾸기 · 🔄 버튼은 바로 바꾸기 · 기본 햄스터 팝업 */
    @Test
    fun heroInfo() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        val oracle = richProfile(1215).copy(
            tutorialSeen = true, tutorialDone = true,
            skins = setOf(com.bubble.game.game.Animal.ORACLE, com.bubble.game.game.Animal.TREASURE, com.bubble.game.game.Animal.LUCKY_CAT),
            equipped = com.bubble.game.game.Animal.ORACLE,
        )
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = oracle) }
        rule.setContent { BubbleApp(vm) }
        shot("hero_0_lobby", 900)
        rule.onNodeWithTag("lobbyHero").performClick()
        shot("hero_1_info", 700)
        rule.onNodeWithText(HeroText.change).performClick()
        shot("hero_2_picker", 700)
        rule.onNodeWithText(HeroText.close).performClick()
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText(com.bubble.game.i18n.tr("🔄 캐릭터 바꾸기", "🔄 Change character")).performClick()
        shot("hero_3_picker_direct", 700)
        rule.onNodeWithText(HeroText.close).performClick()
        rule.mainClock.advanceTimeBy(500)
        vm.debugSetLobby { it.copy(profile = oracle.copy(equipped = null)) }
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithTag("lobbyHero").performClick()
        shot("hero_4_basic", 700)
    }

    /** 🚀 ×3 부스터 묶음 할인 카드 */
    @Test
    fun boostBundles() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215).copy(tutorialSeen = true, tutorialDone = true)) }
        rule.setContent { BubbleApp(vm) }
        vm.openShop()
        rule.mainClock.advanceTimeBy(900)
        rule.onNodeWithText(pick("🧪 아이템", "🧪 Items", "🧪 アイテム")).performClick()
        rule.mainClock.advanceTimeBy(500)
        // 아이템 탭을 조금씩 쓸어 올리며 찍기 (물약 · 뽁뽁이 · 변경권 · 부스터)
        shot("shop_items_0", 300)
        for (i in 1..4) {
            rule.onNodeWithText(shopLabel(), useUnmergedTree = true).performTouchInput { swipeUp(startY = bottom + 900f, endY = bottom + 300f) }
            shot("shop_items_$i", 500)
        }
    }

    /** 🍼🥷🕶️ 새 고양이 흔적: 길냥이 발도장 · 닌자냥 수리검 · 스파이냥 발톱 (애니메이션 중간 두 순간) */
    @Test
    fun newCatMarks() {
        rule.mainClock.autoAdvance = false
        val cats = listOf(
            com.bubble.game.game.Animal.STRAY_CAT, com.bubble.game.game.Animal.NINJA_CAT, com.bubble.game.game.Animal.SPY_CAT,
        )
        rule.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            val c = with(d) { androidx.compose.ui.geometry.Offset(90.dp.toPx(), 90.dp.toPx()) }
            androidx.compose.foundation.layout.Column(
                Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFFFFF1F6)).padding(top = 30.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            ) {
                cats.forEachIndexed { i, a ->
                    androidx.compose.material3.Text(a.label, fontSize = androidx.compose.ui.unit.TextUnit(18f, androidx.compose.ui.unit.TextUnitType.Sp))
                    androidx.compose.foundation.layout.Row {
                        for (j in 0..1) {
                            androidx.compose.foundation.layout.Box(Modifier.size(180.dp)) {
                                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                    drawCircle(androidx.compose.ui.graphics.Color(0xFFE7D6FF), 58.dp.toPx(), c)
                                    drawCircle(androidx.compose.ui.graphics.Color.White, 58.dp.toPx(), c, style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
                                }
                                // 두 칸은 시작 시각을 달리해서 서로 다른 순간을 찍음
                                var on by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(j == 0) }
                                androidx.compose.runtime.LaunchedEffect(Unit) { if (j == 1) { kotlinx.coroutines.delay(300); on = true } }
                                if (on) HitMarkFx(HitMark(i * 10L + j, c, markKind(a, Side.CAT))) {}
                            }
                        }
                    }
                }
            }
        }
        // 날아오는 중 · 막 박힘 · 박혀서 멈춤
        shot("marks_new_cats_0", 150)
        shot("marks_new_cats_1", 250)
        shot("marks_new_cats_2", 350)
    }

    @Test
    fun lobby() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        shot("lobby")
    }

    private fun richProfile(score: Int) = com.bubble.game.data.Profile(
        uid = "me", name = pick("말랑고양이42", "FluffyCat42", "ふわふわネコ42"), score = score, wins = 12, losses = 5, potions = 2,
        animals = mapOf(com.bubble.game.game.Animal.SHEEP to 3, com.bubble.game.game.Animal.GIRAFFE to 1), clock = com.bubble.game.game.Animal.SHEEP,
        refCode = "K7Q2MX", referrals = 3, coins = 1200, boosts = 2, boostOn = true,
    )

    private fun rankedSample() = listOf(1, 2, 3, 4, 5, 7, 10, 11, 20, 30, 31, 45).mapIndexed { i, pos ->
        RankedPlayer(pos, "u$pos", if (pos == 1) "엄청나게긴닉네임을가진다이아냥이123" else "플레이어$pos", if (i % 2 == 0) "KR" else "JP",
            20000 - pos * 300, 40 - i, i, if (pos == 1 || pos == 4 || pos == 20) com.bubble.game.game.Animal.UNICORN else if (pos == 2) com.bubble.game.game.Animal.GOLD_HAMSTER else null)
    }

    @Test
    fun rabbitRibbons() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            androidx.compose.foundation.layout.Row(androidx.compose.ui.Modifier.background(androidx.compose.ui.graphics.Color.White).padding(16.dp)) {
                listOf(2, 4, 5).forEach { n ->
                    com.bubble.game.ui.Critter(Side.HAMSTER, androidx.compose.ui.Modifier.size(110.dp), skin = com.bubble.game.game.Animal.RABBIT, ribbons = n)
                }
            }
        }
        shot("rabbit_ribbons", 500)
    }

    @Test
    fun rankingRows() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            androidx.compose.foundation.layout.Column(
                androidx.compose.ui.Modifier.background(androidx.compose.ui.graphics.Color.White).padding(16.dp),
            ) { rankedSample().forEach { RankingRow(it, me = it.position == 5) {} } }
        }
        shot("ranking_rows", 700)
    }

    @Test
    fun rankingCardFirst() {
        rule.mainClock.autoAdvance = false
        rule.setContent { PlayerCardDialog(rankedSample()[0], me = false) {} }
        repeat(5) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("ranking_card_1", 300)
    }

    @Test
    fun rankingCardTwenty() {
        rule.mainClock.autoAdvance = false
        rule.setContent { PlayerCardDialog(rankedSample()[8], me = false) {} }
        repeat(5) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("ranking_card_20", 300)
    }

    @Test
    fun lobbyAdmin() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(28510).copy(admin = true, tutorialSeen = true), onlineCount = 1) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_admin", 900)
        // 🛠 관리자 도구 창
        rule.onNodeWithText("🛠").performClick()
        repeat(4) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("lobby_admin_tool", 300)
    }

    /** 🟢 접속자 수를 누르면 목록 창이 뜸 (테스트에는 서버가 없어서 실패 안내) */
    @Test
    fun lobbyAdminOnline() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(28510).copy(admin = true, tutorialSeen = true), onlineCount = 1) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_admin_online_before", 900)
        rule.onNodeWithText("🟢 1", substring = true).performClick()
        repeat(4) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        rule.onNodeWithText("🟢 접속자").assertExists()
        shot("lobby_admin_online", 300)
    }

    @Test
    fun adminOnlineList() {
        fun p(n: Int, name: String, on: Boolean) = com.bubble.game.data.SocialPlayer(
            "u$n", name, 1000 + n * 120, if (n % 2 == 0) "TH" else "KR", null, on, seen = System.currentTimeMillis() - n * 1_800_000L)
        rule.setContent {
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.background(androidx.compose.ui.graphics.Color.White)) {
                AdminOnlineList(listOf(p(0, "말랑고양이42", true)), listOf(p(1, "졸린햄스터7", false), p(2, "SleepyHamster42", false)))
            }
        }
        shot("admin_online_list", 300)
    }

    @Test
    fun lobbyWithRanks() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby {
            it.copy(
                onlineAvailable = true, loading = false, profile = richProfile(1215),
                onlineCount = 12,
                leaderboard = listOf(12400, 7300, 5200, 2600, 1600, 1100, 980).mapIndexed { i, sc ->
                    com.bubble.game.data.Profile("u$i", listOf("다이아냥", "말랑고양이42", "루비햄찌", "금빛냥", "은빛햄찌", "구리댕댕", "흙수저양")[i], sc, 0, 0)
                }.let { l -> l.toMutableList().also { it[1] = richProfile(7300) } },
                weeklyTab = false,
            )
        }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_ranks", 900)
    }

    @Test
    fun lobbyWeeklyRanks() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        val me = richProfile(1215)
        val names = listOf("다이아냥", "루비햄찌", "금빛냥", "은빛햄찌", "구리댕댕", "흙수저양")
        vm.debugSetLobby {
            it.copy(
                onlineAvailable = true, loading = false, profile = me.copy(tutorialSeen = true), weeklyTab = true,
                weekly = com.bubble.game.data.WeeklyRanking(
                    week = "2026-W48",
                    endsAt = System.currentTimeMillis() + 3 * 86_400_000L + 5 * 3_600_000L,
                    rows = listOf(420, 300, 210, 150, 90, 40).mapIndexed { i, pts ->
                        com.bubble.game.data.RankRow(if (i == 3) me.uid else "u$i", i + 1, if (i == 3) me.name else names[i],
                            listOf(7300, 5200, 2600, 1215, 1100, 980)[i], "KR", wins = pts / 30, losses = i, weekPts = pts)
                    },
                    myRank = 4, myPts = 150, myCoins = 300,
                    lastTop = listOf(380 to "루비햄찌", 260 to "말랑고양이42", 190 to "금빛냥").mapIndexed { i, (pts, n) ->
                        com.bubble.game.data.RankRow(if (i == 1) me.uid else "l$i", i + 1, n, 2000, "KR", weekPts = pts)
                    },
                ),
            )
        }
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(600)
        // 🏆 랭킹 버튼 → 📅 주간 탭 (지난주 TOP 3 단상 + 이번 주 순위)
        rule.onNodeWithText(pick("랭킹", "Ranking", "ランキング")).performClick()
        repeat(4) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("lobby_weekly", 300)
        // 순위 줄(이름)을 누르면 프로필 카드가 떠야 함
        rule.onNodeWithText("다이아냥").performClick()
        repeat(4) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("lobby_weekly_card", 300)
    }

    @Test
    fun ranksDialog() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(7300), onlineCount = 12) }
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("  계급표 ›").performClick()
        repeat(5) {
            rule.mainClock.advanceTimeBy(200)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
        shot("ranks", 300)
    }

    @Test
    fun lobbyEnglish() {
        com.bubble.game.i18n.Lang.setForTest(com.bubble.game.i18n.Lang.Code.EN)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215)) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_en", 900)
    }

    /** 영어 긴 계급 이름 (Triple Pink Diamond): 로비 프로필 · 계급표 · 랭킹에서 안 깨지는지 */
    @Test
    fun lobbyEnglishTriplePink() {
        com.bubble.game.i18n.Lang.setForTest(com.bubble.game.i18n.Lang.Code.EN)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby {
            it.copy(
                onlineAvailable = true, loading = false, profile = richProfile(120_500).copy(tutorialSeen = true), weeklyTab = false,
                leaderboard = listOf(120_500, 80_000, 40_000, 22_000).mapIndexed { i, sc ->
                    com.bubble.game.data.Profile("u$i", listOf("PinkQueen", "DoublePink", "TripleDia", "DoubleDia")[i], sc, 0, 0)
                },
            )
        }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_en_triple_pink", 900)
        rule.onNodeWithText("  Ranks ›").performClick()
        repeat(5) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("ranks_en_triple_pink", 300)
    }

    @Test
    fun ranksSpanish() {
        com.bubble.game.i18n.Lang.setForTest(com.bubble.game.i18n.Lang.Code.ES)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(120_500).copy(tutorialSeen = true), weeklyTab = false) }
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(900)
        rule.onNodeWithText("Rangos", substring = true).performClick()
        repeat(5) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("ranks_es", 300)
    }

    @Test
    fun lobbyLang_ru() {
        com.bubble.game.i18n.Lang.setForTest(com.bubble.game.i18n.Lang.Code.RU)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215).copy(tutorialSeen = true)) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_ru", 900)
    }

    @Test
    fun lobbyLang_de() {
        com.bubble.game.i18n.Lang.setForTest(com.bubble.game.i18n.Lang.Code.DE)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215).copy(tutorialSeen = true)) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_de", 900)
    }

    @Test
    fun lobbyLang_hi() {
        com.bubble.game.i18n.Lang.setForTest(com.bubble.game.i18n.Lang.Code.HI)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215).copy(tutorialSeen = true)) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_hi", 900)
    }

    @Test
    fun lobbyLang_fr() {
        com.bubble.game.i18n.Lang.setForTest(com.bubble.game.i18n.Lang.Code.FR)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215).copy(tutorialSeen = true)) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_fr", 900)
    }

    @Test
    fun lobbyJapanese() {
        com.bubble.game.i18n.Lang.setForTest(com.bubble.game.i18n.Lang.Code.JA)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215)) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_ja", 900)
    }

    @Test
    fun gameArabic() {
        com.bubble.game.i18n.Lang.setForTest(com.bubble.game.i18n.Lang.Code.AR)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.HARD)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(4, 0), ham = listOf(2, 3), catSplits = 1, hamSplits = 3), mySide = Side.CAT, turn = Side.CAT, busy = false)
        }
        shot("game_ar", 1200)
    }

    @Test
    fun gameEnglish() {
        com.bubble.game.i18n.Lang.setForTest(com.bubble.game.i18n.Lang.Code.EN)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.HARD)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(4, 0), ham = listOf(2, 3), catSplits = 1, hamSplits = 3),
                mySide = Side.CAT, turn = Side.CAT, busy = false,
                log = listOf("Hamster: Set 2 (3) attacks their Set 2 → 💥 POP!"),
            )
        }
        shot("game_en", 1200)
    }

    @Test
    fun gameRibbons() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(2, 1), ham = listOf(1, 3), catSplits = 3, hamSplits = 3),
                mySide = Side.CAT, turn = Side.CAT, busy = false,
                mySkin = com.bubble.game.game.Animal.RABBIT, myRibbons = 3,
                opponentSkin = com.bubble.game.game.Animal.RABBIT, opponentRibbons = 5,
            )
        }
        shot("game_ribbons", 1200)
    }

    @Test
    fun welcome() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1000), welcome = "new" to 1000) }
        rule.setContent { BubbleApp(vm) }
        repeat(5) {
            rule.mainClock.advanceTimeBy(200)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
        shot("welcome", 300)
    }

    @Test
    fun vsIntro() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.HARD)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, gameId = "g1", myName = pick("말랑고양이42", "FluffyCat42", "ふわふわネコ42"), opponentName = "SleepyCat77",
                myCountry = MY_COUNTRY, opponentCountry = OPP_COUNTRY, myScore = 7300, opponentScore = 2400,
                mySide = Side.CAT, turn = Side.CAT, busy = false, myClock = com.bubble.game.game.Animal.SHEEP, opponentClock = com.bubble.game.game.Animal.GIRAFFE,
            )
        }
        shot("vs", 600)
    }

    /** 🧭 새 로비: 가운데 내 캐릭터 + 양옆 메뉴 + 아래 랜덤 매칭 (작은 폰에서도 안 겹치는지) */
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
    fun lobbyHubSmallPhone() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(7300).copy(tutorialSeen = true)) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_hub_small", 900)
    }

    /** 🔠 큰 글씨 폰 + 아래 안내 문구: 왼쪽 세 번째 버튼(친구) 글자가 잘리지 않는지 */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h880dp-xxhdpi")
    fun lobbyHubBigFont() {
        org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby {
            it.copy(onlineAvailable = true, loading = false, info = "🎅 산타 햄스터 장착!",
                profile = richProfile(1413).copy(tutorialSeen = true, starterPack = true, equipped = com.bubble.game.game.Animal.SANTA))
        }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_hub_bigfont", 900)
    }

    /** 📴 오프라인 로비 (Firebase 설정 없음): 옆 버튼이 없어도 캐릭터가 너무 커지지 않는지 */
    @Test
    fun lobbyOffline() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = false, loading = false, profile = null) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_offline", 900)
    }

    /** 🧭 새 로비 메뉴 팝업: 🏆 랭킹 · 📅 출석 · 🤖 AI 대전 · ⚙️ 설정 */
    @Test
    fun lobbyHubPopups() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby {
            it.copy(
                onlineAvailable = true, loading = false, profile = richProfile(1215).copy(tutorialSeen = true), weeklyTab = false,
                leaderboard = listOf(12400, 7300, 5200).mapIndexed { i, sc -> com.bubble.game.data.Profile("u$i", listOf("다이아냥", "말랑고양이42", "루비햄찌")[i], sc, 0, 0) },
            )
        }
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(600)
        fun open(label: String, name: String) {
            rule.onNodeWithText(label).performClick()
            repeat(4) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
            shot(name, 300)
            rule.onAllNodesWithText("✕").onFirst().performClick()
            repeat(3) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        }
        open(pick("랭킹", "Ranking", "ランキング"), "lobby_hub_ranking")
        open(pick("출석", "Check-in", "出席"), "lobby_hub_daily")
        open(pick("🤖  AI 대전", "🤖  AI Battle", "🤖  AI対戦"), "lobby_hub_ai")
        open("⚙️", "lobby_hub_settings")
        open(pick("선물", "Gift", "プレゼント"), "lobby_hub_gift")
    }

    /** 🎨 캐릭터마다 다른 로비 배경 */
    @Test
    fun lobbyScenes() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        val base = richProfile(1215).copy(tutorialSeen = true, starterPack = true)
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = base) }
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(600)
        val skins = listOf(null) + com.bubble.game.game.Animal.entries.filter { (it.cosmetic && !it.retired) || it.rankOnly }
        skins.forEach { a ->
            vm.debugSetLobby { it.copy(profile = base.copy(equipped = a, skins = setOfNotNull(a), score = if (a?.rankOnly == true) 30000 else 1215)) }
            shot("scene_" + (a?.name?.lowercase() ?: "default"), 3_000)
        }
    }

    /** [text]가 화면 안쪽(위아래 여유 300px)에 보이는지 */
    private fun isOnScreen(text: String): Boolean {
        val n = rule.onAllNodesWithText(text).fetchSemanticsNodes().firstOrNull() ?: return false
        val h = rule.activity.window.decorView.height
        return n.boundsInWindow.top > 300 && n.boundsInWindow.bottom < h - 300
    }

    /** 👑 · 🌌 · 🏴‍☠️ 새 캐릭터: 로비 배경 + 상점 설명 */
    @Test
    fun premiumChars() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        val news = listOf(com.bubble.game.game.Animal.CROWN, com.bubble.game.game.Animal.SPACE, com.bubble.game.game.Animal.PIRATE)
        val base = richProfile(1215).copy(tutorialSeen = true, starterPack = true, spaceStars = 7)
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = base) }
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(600)
        news.forEach { a ->
            vm.debugSetLobby { it.copy(profile = base.copy(equipped = a, skins = setOf(a))) }
            shot("premium_scene_" + a.name.lowercase(), 3_000)
        }
        vm.debugSetLobby { it.copy(profile = base.copy(equipped = null, skins = emptySet())) }
        vm.openShop()
        rule.mainClock.advanceTimeBy(900)
        rule.onNodeWithText(pick("✨ 스킨", "✨ Skins", "✨ スキン")).performClick()
        news.forEach { a ->
            var tries = 0
            while (!isOnScreen(a.label) && tries++ < 30) {
                rule.onNodeWithText(shopLabel(), useUnmergedTree = true).performTouchInput { swipeUp(startY = bottom + 1400f, endY = top - 200f) }
                rule.mainClock.advanceTimeBy(300)
            }
            rule.onAllNodesWithText(a.label).onFirst().performClick()
            repeat(4) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
            shot("premium_shop_" + a.name.lowercase(), 300)
            rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
            rule.mainClock.advanceTimeBy(400)
        }
    }

    /** 🗂 상점 탭: 💰 포인트 · 🧪 아이템 · ✨ 스킨 (+ 스킨 자세히 보기) */
    @Test
    fun shopTabs() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215).copy(tutorialSeen = true, skins = setOf(com.bubble.game.game.Animal.PINK_CAT), equipped = com.bubble.game.game.Animal.PINK_CAT)) }
        rule.setContent { BubbleApp(vm) }
        vm.openShop()
        // 상점에 들어오면 ✨ 스킨 탭부터
        shot("shop_tab_skins", 900)
        rule.onNodeWithText(pick("💰 포인트", "💰 Points", "💰 ポイント")).performClick()
        shot("shop_tab_points", 600)
        rule.onNodeWithText(pick("🧪 아이템", "🧪 Items", "🧪 アイテム")).performClick()
        shot("shop_tab_items", 600)
        rule.onNodeWithText(pick("✨ 스킨", "✨ Skins", "✨ スキン")).performClick()
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText(com.bubble.game.game.Animal.DRAGON.label).performClick()
        repeat(4) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("shop_skin_detail", 300)
    }

    /** 계급표를 열면 바로 내 계급 줄이 보이는지 (맨 위 · 중간 · 맨 아래 계급) */
    private fun ranksOpenAtMine(score: Int) {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(score)) }
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("  계급표 ›").performClick()
        repeat(5) {
            rule.mainClock.advanceTimeBy(200)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
        shot("ranks_mine_$score", 300)
        rule.onNodeWithText("👈 지금 내 계급").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
    fun ranksOpenAtMineDirt() = ranksOpenAtMine(900)

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
    fun ranksOpenAtMineSilver() = ranksOpenAtMine(1500)

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
    fun ranksOpenAtMineTop() = ranksOpenAtMine(120_500)

    /** 작은 폰(360×640dp)에서 계급표가 잘리지 않는지 (스크롤로 끝까지 보임) */
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
    fun ranksDialogSmallPhone() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(7300)) }
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("  계급표 ›").performClick()
        repeat(5) {
            rule.mainClock.advanceTimeBy(200)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
        shot("ranks_small_top", 300)
        // 위로 쓸어 올려 맨 아래(흙)까지 스크롤
        rule.onNodeWithText("보너스 없음").performTouchInput { swipeUp(startY = bottom, endY = top) }
        rule.onNodeWithText("7001 ~ 10000점").performTouchInput { swipeUp(startY = bottom, endY = top - 2000f) }
        repeat(3) {
            rule.mainClock.advanceTimeBy(200)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
        shot("ranks_small_bottom", 300)
    }

    @Test
    fun shop() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215)) }
        rule.setContent { BubbleApp(vm) }
        vm.openShop()
        shot("shop", 900)
    }

    @Test
    fun rankUp() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(10200), rankUpScore = 10200) }
        rule.setContent { BubbleApp(vm) }
        shot("rankup", 700)
    }

    @Test
    fun login() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, needsLogin = true) }
        rule.setContent { BubbleApp(vm) }
        shot("login")
    }

    @Test
    fun gameDefaultArt() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(1, 3), ham = listOf(4, 2), catSplits = 3, hamSplits = 2),
                // 실제 진영은 고양이여도 화면에서는 내가 햄스터로 보여야 함
                mySide = Side.CAT, turn = Side.CAT, busy = false,
                turnSec = 20, turnDeadline = System.currentTimeMillis() + 14_000,
                mySkin = null, opponentSkin = null,
                log = listOf(com.bubble.game.game.MoveText.describe(com.bubble.game.game.MoveInfo(Side.HAMSTER, com.bubble.game.game.Move.Add(0, true, 1), 1, 3, false, 3))),
            )
        }
        shot("game_default_art", 1200)
    }

    /** 상대 이름표가 길어도(긴 캐릭터 이름·다이아 배지·큰 점수) 한 줄로 유지되어 아래 버튼이 밀리지 않아야 함 */
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h780dp-xxhdpi")
    fun gameLongTags() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, showIntro = false,
                board = Board(cat = listOf(1, 3), ham = listOf(0, 1), hamRevives = 1),
                mySide = Side.HAMSTER, turn = Side.HAMSTER, busy = false,
                turnSec = 20, turnDeadline = System.currentTimeMillis() + 18_000,
                myName = "말랑햄찌천재42", opponentName = "엄청나게긴닉네임고양이",
                opponentScore = 14565, myScore = 10234, opponentCountry = "KR", myCountry = "KR",
                mySkin = com.bubble.game.game.Animal.SNOW_HAMSTER, opponentSkin = com.bubble.game.game.Animal.UNICORN,
            )
        }
        shot("game_long_tags", 1200)
    }

    @Test
    fun game() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(4, 0), ham = listOf(2, 3), catSplits = 1, hamSplits = 3, catRevives = 2),
                mySide = Side.CAT, turn = Side.CAT, busy = false,
                turnSec = 15, turnDeadline = System.currentTimeMillis() + 9_400,
                myClock = com.bubble.game.game.Animal.GIRAFFE, opponentClock = com.bubble.game.game.Animal.DOG,
                log = if (!EN && !KO) listOf(com.bubble.game.game.MoveText.describe(com.bubble.game.game.MoveInfo(Side.HAMSTER, com.bubble.game.game.Move.Add(1, true, 1), 3, 7, true, 3)), com.bubble.game.game.MoveText.describe(com.bubble.game.game.MoveInfo(Side.CAT, com.bubble.game.game.Move.Split(0), 4, 2, false, 1))) else if (EN) listOf("Hamster: Set 2 (3) attacks their Set 2 → 💥 POP!", "Cat: split Set 1 → 2 and 2 ✂️ (1 split left)") else listOf("햄스터: 2번 세트(3)로 상대 2번 세트 공격 → 💥 펑!", "고양이: 1번 세트 분할 → 2마리, 2마리 ✂️ (분할 -1, 남은 1회)"),
            )
        }
        shot("game", 1200)
    }

    @Test
    fun checkin() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215), checkin = CheckinReward(7, 100, true)) }
        rule.setContent { BubbleApp(vm) }
        shot("checkin_stamp", 560)
        shot("checkin", 1400)
    }

    /** 상대 방울이 날아와 내 방울을 치는 효과 + 캐릭터별 터짐 */
    @Test
    fun shotFx() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(2, 3), ham = listOf(4, 2)),
                mySide = Side.CAT, turn = Side.HAMSTER, busy = false, showIntro = false,
                mySkin = com.bubble.game.game.Animal.PINK_CAT, opponentSkin = com.bubble.game.game.Animal.SNOW_HAMSTER,
            )
        }
        rule.mainClock.advanceTimeBy(500)
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(0, 3), ham = listOf(4, 2)), turn = Side.CAT,
                lastShot = Shot(Side.HAMSTER, 0, true, 0, 1),
                explosion = Explosion(Side.CAT, 0, 99),
            )
        }
        shot("shot_fly", 330)
        shot("shot_hit", 330)
        shot("shot_pop", 200)
    }

    /** 🧶📦🌙🐈‍⬛ 새 고양이 4종 대전 화면: 내 차례(타이머 테마 · 대전 기록 한 줄) → 공격 흔적 → 승리 효과 · 결과 문구 */
    @Test
    fun newCatGames() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        val cats = listOf(
            com.bubble.game.game.Animal.YARN_CAT to NewCatText.yarnLine(2),
            com.bubble.game.game.Animal.BOX_CAT to NewCatText.boxLine,
            com.bubble.game.game.Animal.NIGHT_CAT to null,
            com.bubble.game.game.Animal.NINE_CAT to NewCatText.nineLine,
        )
        cats.forEachIndexed { k, (a, line) ->
            val n = a.name.lowercase()
            vm.debugSetGame {
                it.copy(
                    board = Board(cat = listOf(2, 3), ham = listOf(1, 2)), lastShot = null, explosion = null, finished = false, winner = null,
                    mySide = Side.CAT, turn = Side.CAT, busy = false, showIntro = false, online = true, aiLevel = null, gameId = "g$k",
                    myName = "말랑고양이42", opponentName = "SleepyHam77",
                    mySkin = a, myFx = listOf(a), opponentSkin = com.bubble.game.game.Animal.HAMSTER,
                    turnSec = 20, turnDeadline = System.currentTimeMillis() + 14_000,
                    log = listOfNotNull(line, "고양이: 1번 세트(3)로 상대 2번 세트 공격 → 💥 펑!"),
                )
            }
            shot("newcat_${n}_turn", 900)
            // 공격 흔적: 상대가 이 고양이로 내 방울을 때림 (날아감 → 맞음 → 흔적)
            vm.debugSetGame {
                it.copy(board = Board(cat = listOf(2, 3), ham = listOf(4, 2)), turn = Side.HAMSTER, turnDeadline = null,
                    mySkin = com.bubble.game.game.Animal.HAMSTER, opponentSkin = a, lastShot = null)
            }
            rule.mainClock.advanceTimeBy(1_500)
            vm.debugSetGame {
                it.copy(board = Board(cat = listOf(4, 3), ham = listOf(4, 2)), turn = Side.CAT,
                    lastShot = Shot(Side.HAMSTER, 1, true, 0, 100 + k))
            }
            shot("newcat_${n}_hit1", 600)
            shot("newcat_${n}_hit2", 400)
            shot("newcat_${n}_hit3", 500)
            rule.mainClock.advanceTimeBy(2_000)
            vm.debugSetGame { it.copy(mySkin = a, opponentSkin = com.bubble.game.game.Animal.HAMSTER) }
            // 이김: 승리 효과 + 결과 문구
            vm.debugSetGame {
                it.copy(board = Board(cat = listOf(2, 0), ham = listOf(0, 0)), finished = true, winner = Side.CAT, reason = "normal",
                    lastShot = null, turnDeadline = null, scoreDelta = 31,
                    nightCoins = if (a == com.bubble.game.game.Animal.NIGHT_CAT) 8 else 0)
            }
            shot("newcat_${n}_win1", 700)
            shot("newcat_${n}_win2", 800)
            rule.mainClock.advanceTimeBy(3_000)
        }
    }

    /** 📦 상자냥: 상대 공격을 뽁뽁이가 막음 → 상자가 나와 뽁뽁이를 쏙 → "보유 뽁뽁이 -1 → 3개 그대로" */
    @Test
    fun boxCatSave() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        val box = com.bubble.game.game.Animal.BOX_CAT
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(3, 2), ham = listOf(2, 3), catWraps = 1), lastShot = null, explosion = null,
                mySide = Side.CAT, turn = Side.HAMSTER, busy = false, showIntro = false, online = true, aiLevel = null, gameId = "b1",
                myName = "말랑고양이42", opponentName = "SleepyHam77", finished = false, winner = null,
                mySkin = box, myFx = listOf(box), opponentSkin = com.bubble.game.game.Animal.HAMSTER, turnDeadline = null, log = emptyList(),
            )
        }
        rule.mainClock.advanceTimeBy(1_000)
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(3, 2), ham = listOf(2, 3), catWraps = 0), turn = Side.CAT,
                lastShot = Shot(Side.HAMSTER, 1, true, 0, 400), boxSave = BoxSave(Side.CAT, 0, 400, 3),
                log = listOf(NewCatText.boxLine, "햄스터: 2번 세트(3)로 상대 1번 세트 공격 → 🫧 막힘!"),
            )
        }
        shot("box_save_1", 700)
        shot("box_save_2", 500)
        shot("box_save_3", 400)
        shot("box_save_4", 500)
        shot("box_save_5", 700)
    }

    /** 🧶 털실냥 분할: 가위로 싹둑 → 분할한 내 방울에서 💰 +2 */
    @Test
    fun yarnSplitCoins() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        val yarn = com.bubble.game.game.Animal.YARN_CAT
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(4, 0), ham = listOf(2, 3)), lastShot = null, explosion = null,
                mySide = Side.CAT, turn = Side.CAT, busy = false, showIntro = false, online = true, aiLevel = null, gameId = "y1",
                myName = "말랑고양이42", opponentName = "SleepyHam77", finished = false, winner = null,
                mySkin = yarn, myFx = listOf(yarn), opponentSkin = com.bubble.game.game.Animal.HAMSTER, turnDeadline = null, log = emptyList(),
            )
        }
        rule.mainClock.advanceTimeBy(1_000)
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(2, 2), ham = listOf(2, 3), catSplits = 2), turn = Side.HAMSTER,
                lastShot = Shot(Side.CAT, 0, false, 1, 300, ShotKind.SPLIT), lucky = LuckyHit(Side.CAT, 0, 300, 2, own = true),
                log = listOf(NewCatText.yarnLine(2), "고양이: 1번 세트 분할"),
            )
        }
        shot("yarn_split_1", 400)
        shot("yarn_split_2", 400)
        shot("yarn_split_3", 400)
    }

    /** 🐈‍⬛ 아홉목숨냥 목숨 부활: 불꽃 아치 → 하나가 뛰어듦 → 펑 → "고양이 목숨 3/9 → 2/9" */
    @Test
    fun nineLifeRevive() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        val nine = com.bubble.game.game.Animal.NINE_CAT
        listOf(Side.CAT, Side.HAMSTER).forEachIndexed { k, who ->
            vm.debugSetGame {
                it.copy(
                    board = Board(cat = listOf(0, 3), ham = listOf(2, 0), catRevives = 1, hamRevives = 1), lastShot = null, explosion = null,
                    mySide = Side.CAT, turn = who, busy = false, showIntro = false, online = true, aiLevel = null, gameId = "n$k",
                    myName = "말랑고양이42", opponentName = "SleepyHam77", finished = false, winner = null,
                    mySkin = if (who == Side.CAT) nine else null, myFx = if (who == Side.CAT) listOf(nine) else emptyList(),
                    opponentSkin = if (who == Side.HAMSTER) nine else com.bubble.game.game.Animal.HAMSTER,
                    turnSec = 20, turnDeadline = null, log = emptyList(),
                )
            }
            rule.mainClock.advanceTimeBy(1_000)
            val idx = if (who == Side.CAT) 0 else 1
            vm.debugSetGame {
                it.copy(
                    board = if (who == Side.CAT) Board(cat = listOf(1, 3), ham = listOf(2, 0)) else Board(cat = listOf(0, 3), ham = listOf(2, 1)),
                    turn = who.opponent, log = listOf(NewCatText.nineLine, "부활!"),
                    lastShot = Shot(who, idx, false, idx, 200 + k, ShotKind.REVIVE, nine = true, nineLeft = if (who == Side.CAT) 2 else 5),
                )
            }
            val n = if (who == Side.CAT) "me" else "opp"
            shot("nine_${n}_1", 300)
            shot("nine_${n}_2", 400)
            shot("nine_${n}_3", 500)
            shot("nine_${n}_4", 500)
            shot("nine_${n}_5", 700)
            rule.mainClock.advanceTimeBy(1_500)
        }
    }

    /** 👑 · 🌌 · 🏴‍☠️ 새 캐릭터가 공격할 때: 날아감 → 맞음(흔적) → 펑 */
    @Test
    fun premiumAttackFx() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        for (a in listOf(com.bubble.game.game.Animal.CROWN, com.bubble.game.game.Animal.SPACE, com.bubble.game.game.Animal.PIRATE)) {
            vm.debugSetGame {
                it.copy(
                    board = Board(cat = listOf(2, 3), ham = listOf(4, 2)), lastShot = null, explosion = null,
                    mySide = Side.CAT, turn = Side.HAMSTER, busy = false, showIntro = false,
                    mySkin = com.bubble.game.game.Animal.HAMSTER, opponentSkin = a,
                )
            }
            rule.mainClock.advanceTimeBy(1_500)
            vm.debugSetGame {
                it.copy(
                    board = Board(cat = listOf(0, 3), ham = listOf(4, 2)), turn = Side.CAT,
                    lastShot = Shot(Side.HAMSTER, 0, true, 0, 1),
                    explosion = Explosion(Side.CAT, 0, 99),
                )
            }
            val n = a.name.lowercase()
            shot("attack_${n}_1", 330)
            shot("attack_${n}_2", 250)
            shot("attack_${n}_3", 250)
            shot("attack_${n}_4", 250)
            rule.mainClock.advanceTimeBy(2_000)
            // 안 터지는 공격: 맞은 방울에 남는 흔적
            vm.debugSetGame {
                it.copy(board = Board(cat = listOf(4, 3), ham = listOf(4, 2)), turn = Side.CAT,
                    lastShot = Shot(Side.HAMSTER, 1, true, 0, 2), explosion = null)
            }
            shot("attack_${n}_5", 330)
            shot("attack_${n}_6", 250)
            shot("attack_${n}_7", 300)
            shot("attack_${n}_8", 300)
            rule.mainClock.advanceTimeBy(2_000)
        }
    }

    @Test
    fun timeHamsterAlert() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(1, 1), ham = listOf(1, 1)), mySide = Side.HAMSTER, turn = Side.CAT, busy = false,
                gameId = "t1", showIntro = false,
                myClock = com.bubble.game.game.Animal.SHEEP, opponentClock = com.bubble.game.game.Animal.GIRAFFE,
            )
        }
        shot("time_alert_mine", 1_000)
        rule.mainClock.advanceTimeBy(2_700)
        shot("time_alert_theirs", 600)
    }

    /** 맞은 방울 흔적 */
    @Test
    @Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
    fun hitMarks() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFFF6EEFF))) {
                val d = androidx.compose.ui.platform.LocalDensity.current
                MarkKind.entries.forEachIndexed { i, k ->
                    val cx = with(d) { (55 + (i % 4) * 97).dp.toPx() }
                    val cy = with(d) { (75 + (i / 4) * 150).dp.toPx() }
                    androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.fillMaxSize()) {
                        drawCircle(androidx.compose.ui.graphics.Color(0xFFE9D8FF), 56.dp.toPx(), androidx.compose.ui.geometry.Offset(cx, cy))
                    }
                    HitMarkFx(HitMark(i.toLong() + 1, androidx.compose.ui.geometry.Offset(cx, cy), k)) {}
                }
            }
        }
        shot("hit_marks", 520)
    }

    /** ⚔️ 기사 칼 베기 · 🍃 변신 나뭇잎 흔적: 시간에 따라 몇 장 */
    @Test
    @Config(sdk = [34], qualifiers = "w400dp-h400dp-xxhdpi")
    fun hitMarksKnightMorph() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFFF6EEFF))) {
                val d = androidx.compose.ui.platform.LocalDensity.current
                listOf(MarkKind.SLASH, MarkKind.LEAF).forEachIndexed { i, k ->
                    val cx = with(d) { (100 + i * 200).dp.toPx() }
                    val cy = with(d) { 200.dp.toPx() }
                    androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.fillMaxSize()) {
                        drawCircle(androidx.compose.ui.graphics.Color(0xFFE9D8FF), 62.dp.toPx(), androidx.compose.ui.geometry.Offset(cx, cy))
                    }
                    HitMarkFx(HitMark(i.toLong() + 1, androidx.compose.ui.geometry.Offset(cx, cy), k)) {}
                }
            }
        }
        shot("marks_km_1", 120)
        shot("marks_km_2", 250)
        shot("marks_km_3", 500)
        shot("marks_km_4", 300)
    }

    /** 🎓 튜토리얼: 첫 단계 안내, 상대 반격 뒤, 분할·물약 단계, 끝 화면 */
    @Test
    fun tutorial() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startTutorial()
        rule.mainClock.advanceTimeBy(900)
        // 👋 첫 단계: 손가락이 💬 버튼을 가리킴 → 메뉴에서 👋 안녕이 반짝 → 보내면 연습 친구가 👋로 답함
        shot("tutorial_greet", 300)
        rule.onAllNodesWithText("💬").onFirst().performClick()
        repeat(5) { rule.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("tutorial_greet_menu", 300)
        rule.onAllNodesWithText("👋").onFirst().performClick()
        org.robolectric.shadows.ShadowLooper.idleMainLooper(1_500, java.util.concurrent.TimeUnit.MILLISECONDS)
        rule.mainClock.advanceTimeBy(600)
        shot("tutorial_greet_reply", 300)
        rule.mainClock.advanceTimeBy(2_500)
        shot("tutorial_1", 300)
        // 내가 두면 상대도 정해진 수로 반격 (1.7초 뒤)
        TutorialScript.moves.forEachIndexed { i, m ->
            vm.play(m)
            // 상대 반격은 viewModelScope(메인 루퍼)의 delay 뒤에 오므로 루퍼 시간도 흘려 줌
            org.robolectric.shadows.ShadowLooper.idleMainLooper(2_000, java.util.concurrent.TimeUnit.MILLISECONDS)
            rule.mainClock.advanceTimeBy(3000)
            // 날아가는 중(실제 시계 기준)이 끝나야 손가락 안내가 보임
            Thread.sleep(700)
            rule.mainClock.advanceTimeBy(200)
            when (i) {
                0 -> shot("tutorial_2", 300)
                1 -> shot("tutorial_split", 300)
                2 -> shot("tutorial_revive", 300)
            }
        }
        shot("tutorial_done", 300)
    }

    @Test
    fun tutorialDoneRewarded() {
        rule.mainClock.autoAdvance = false
        rule.setContent { TutorialDone(alreadyRewarded = true) {} }
        shot("tutorial_done_rewarded", 500)
        // 🎮 두 번째 장: 대전 방법 (랜덤 매칭 · 🔁 AI(보통) 먼저 · 친구 · AI)
        rule.onNodeWithText("다음 ›").performClick()
        shot("tutorial_done_ways", 500)
    }

    @Test
    fun shopTour() {
        rule.mainClock.autoAdvance = false
        rule.setContent { ShopTourCard {} }
        shot("shop_tour", 300)
    }

    @Test
    fun selectedSparkles() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(2, 3), ham = listOf(1, 2)),
                mySide = Side.CAT, turn = Side.CAT, busy = false, showIntro = false,
                mySkin = com.bubble.game.game.Animal.BLACK_CAT, opponentSkin = com.bubble.game.game.Animal.GOLD_HAMSTER,
            )
        }
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithText("1번 세트 · 2마리").performClick()
        shot("selected", 700)
    }

    @Test
    fun missionDone() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215), mission = MissionReward("2판 이기기", 30)) }
        rule.setContent { BubbleApp(vm) }
        shot("mission_done", 1400)
    }

    @Test
    fun shopFirstBuy() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby {
            it.copy(onlineAvailable = true, loading = false,
                profile = richProfile(1215).copy(firstBuyDone = false, createdAt = System.currentTimeMillis() - 2 * 86_400_000L - 3_600_000L))
        }
        rule.setContent { BubbleApp(vm) }
        vm.openShop()
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText(pick("💰 포인트", "💰 Points", "💰 ポイント")).performClick()
        shot("shop_firstbuy", 800)
    }

    @Test
    fun shopLucky() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby {
            it.copy(onlineAvailable = true, loading = false,
                profile = richProfile(1215).copy(skins = setOf(com.bubble.game.game.Animal.LUCKY_CAT), equipped = com.bubble.game.game.Animal.LUCKY_CAT,
                    luckyDay = com.bubble.game.data.OnlineRepository.today(), luckyCoins = 7))
        }
        rule.setContent { BubbleApp(vm) }
        vm.openShop()
        rule.mainClock.advanceTimeBy(500)
        shot("shop_lucky", 800)
    }

    /** 복냥이로 공격 → 맞은 방울에서 💰 +1 */
    @Test
    fun luckyCoin() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                board = Board(cat = listOf(2, 3), ham = listOf(2, 2)),
                mySide = Side.CAT, turn = Side.HAMSTER, busy = false, showIntro = false,
                mySkin = com.bubble.game.game.Animal.LUCKY_CAT, opponentSkin = com.bubble.game.game.Animal.HAMSTER,
            )
        }
        rule.mainClock.advanceTimeBy(500)
        vm.debugSetGame { it.copy(board = Board(cat = listOf(2, 3), ham = listOf(4, 2)), lucky = LuckyHit(Side.CAT, 0, 7)) }
        shot("lucky_coin", 350)
        shot("lucky_coin2", 450)
    }

    /** 분할: 가위로 싹둑 → 절반이 옆 방울로 */
    @Test
    fun splitFx() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(4, 0), ham = listOf(2, 2)), mySide = Side.CAT, turn = Side.CAT, busy = false, showIntro = false,
                myClock = com.bubble.game.game.Animal.DOG)
        }
        rule.mainClock.advanceTimeBy(500)
        vm.debugSetGame { it.copy(board = Board(cat = listOf(2, 2), ham = listOf(2, 2), catSplits = 2), turn = Side.HAMSTER,
            lastShot = Shot(Side.CAT, 0, false, 1, 5, ShotKind.SPLIT)) }
        shot("split_slash", 160)
        shot("split_fly", 220)
    }

    /** 부활: 빛기둥 + 물약 + 하트 */
    @Test
    fun reviveFx() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(0, 3), ham = listOf(2, 2), catRevives = 2), mySide = Side.CAT, turn = Side.CAT, busy = false, showIntro = false)
        }
        rule.mainClock.advanceTimeBy(500)
        vm.debugSetGame { it.copy(board = Board(cat = listOf(1, 3), ham = listOf(2, 2), catRevives = 1), turn = Side.HAMSTER,
            lastShot = Shot(Side.CAT, 0, false, 0, 6, ShotKind.REVIVE)) }
        shot("revive_drop", 300)
        shot("revive_burst", 500)
    }

    /** 🫧 뽁뽁이: 상대 공격이 내 방울을 터뜨리려는 순간 막이 감싸고 튕겨 냄 */
    @Test
    fun wrapBlockFx() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(3, 1), ham = listOf(2, 2), catWraps = 1, hamWraps = 1), mySide = Side.CAT, turn = Side.HAMSTER, busy = false, showIntro = false)
        }
        rule.mainClock.advanceTimeBy(500)
        // 상대(햄스터) 2마리로 내 3마리 방울 공격 → 5마리라 터질 뻔했지만 뽁뽁이가 막음
        vm.debugSetGame { it.copy(board = Board(cat = listOf(3, 1), ham = listOf(2, 2), catWraps = 0, hamWraps = 1), turn = Side.CAT,
            lastShot = Shot(Side.HAMSTER, 0, true, 0, 7)) }
        shot("wrap_fly", 300)
        shot("wrap_hit", 350)
        shot("wrap_bounce", 250)
        shot("wrap_pop", 400)
        shot("wrap_end", 700)
    }

    /** 새 캐릭터 6마리 그림 확인 */
    @Test
    fun newCritters() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            androidx.compose.foundation.layout.Column(
                androidx.compose.ui.Modifier.fillMaxSize().background(Ui.bgTop).padding(16.dp),
            ) {
                listOf(
                    listOf(com.bubble.game.game.Animal.OCTOPUS, com.bubble.game.game.Animal.PENGUIN, com.bubble.game.game.Animal.PANDA),
                    listOf(com.bubble.game.game.Animal.DRAGON, com.bubble.game.game.Animal.RABBIT, com.bubble.game.game.Animal.UNICORN),
                ).forEach { row ->
                    androidx.compose.foundation.layout.Row {
                        row.forEach { a ->
                            Critter(Side.CAT, androidx.compose.ui.Modifier.size(120.dp), skin = a, ribbons = if (a == com.bubble.game.game.Animal.RABBIT) 5 else 0)
                        }
                    }
                }
                SetBubble(Side.CAT, 3, "1번 세트", BubbleMode.NORMAL, 150.dp, skin = com.bubble.game.game.Animal.RABBIT, ribbons = 2)
            }
        }
        shot("new_critters", 300)
    }

    /** 긴 화면으로 상점 전체 (묶음 할인 버튼 확인) */
    @Test
    @Config(sdk = [34], qualifiers = "w400dp-h4800dp-xhdpi")
    fun shopTall() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215)) }
        rule.setContent { BubbleApp(vm) }
        vm.openShop()
        shot("shop_tall", 900)
    }

    /** 황금 햄스터로 이기면 금가루 폭죽 + 금화 비 */
    @Test
    fun winGold() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(2, 0), ham = listOf(0, 0)), mySide = Side.CAT, finished = true, winner = Side.CAT,
                reason = "normal", busy = false, showIntro = false, mySkin = com.bubble.game.game.Animal.GOLD_HAMSTER)
        }
        shot("win_gold", 900)
    }

    /** 눈송이 햄스터: 내 시간 게이지가 얼음 테마 */
    @Test
    fun timerSnow() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(2, 3), ham = listOf(1, 2)), mySide = Side.CAT, turn = Side.CAT, busy = false, showIntro = false,
                mySkin = com.bubble.game.game.Animal.SNOW_HAMSTER, turnSec = 15, turnDeadline = System.currentTimeMillis() + 11_000)
        }
        shot("timer_snow", 600)
    }

    /** 눈송이 햄스터로 이기면 눈보라 */
    @Test
    fun winSnow() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(2, 0), ham = listOf(0, 0)), mySide = Side.CAT, finished = true, winner = Side.CAT,
                reason = "normal", busy = false, showIntro = false, mySkin = com.bubble.game.game.Animal.SNOW_HAMSTER)
        }
        shot("win_snow", 900)
    }

    /** 🎭 변신 햄스터: 불꽃 햄스터로 변신한 판 + 상대도 변신 햄스터, 🛡️ 방패 안내 */
    @Test
    fun vsIntroMorph() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.HARD)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, gameId = "g1", myName = "말랑햄찌42", opponentName = "SleepyCat77",
                myCountry = "KR", opponentCountry = "JP", myScore = 2300, opponentScore = 2400,
                mySide = Side.CAT, turn = Side.CAT, busy = false, mySkin = com.bubble.game.game.Animal.MORPH, myMorph = true,
                opponentSkin = com.bubble.game.game.Animal.MORPH, opponentMorph = true,
            )
        }
        shot("vs_morph", 600)
        vm.debugSetGame { it.copy(mySkin = com.bubble.game.game.Animal.KNIGHT, myMorph = false, opponentMorph = false, shieldReady = true, opponentSkin = com.bubble.game.game.Animal.MORPH) }
        shot("vs_knight", 600)
        // 첫 수 뒤 변신: 대전 화면 맨 위 기록 줄
        vm.debugSetGame { it.copy(showIntro = false, mySkin = com.bubble.game.game.Animal.DRAGON, myMorph = true, myMorphed = true,
            log = listOf("🎭 펑! 불꽃 햄스터 변신! 이제부터 효과도 그대로", "고양이: 1번 세트로 상대 2번 세트 공격")) }
        shot("game_morphed", 600)
    }

    /** 🛡️ 기사 햄스터: 오늘 첫 패배라 점수를 지킨 결과 화면 */
    @Test
    fun loseKnightShield() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(0, 0), ham = listOf(2, 0)), mySide = Side.CAT, finished = true, winner = Side.HAMSTER,
                reason = "normal", busy = false, showIntro = false, online = true, aiLevel = null, mySkin = com.bubble.game.game.Animal.KNIGHT,
                scoreDelta = 0, myShield = true)
        }
        shot("lose_knight_shield", 1500)
    }

    @Test
    fun winRabbitRibbons() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(2, 0), ham = listOf(0, 0)), mySide = Side.CAT, finished = true, winner = Side.CAT,
                reason = "normal", busy = false, showIntro = false, online = true, mySkin = com.bubble.game.game.Animal.RABBIT,
                myRibbons = 2, rabbitStreak = 3, rabbitCoins = 5)
        }
        shot("win_rabbit_ribbons", 2500)
    }

    @Test
    fun lobbyRabbit() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215).copy(equipped = com.bubble.game.game.Animal.RABBIT, winStreak = 4, tutorialSeen = true)) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_rabbit", 900)
    }

    private fun winShot(name: String, skin: com.bubble.game.game.Animal?) {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(2, 0), ham = listOf(0, 0)), mySide = Side.CAT, finished = true, winner = Side.CAT,
                reason = "normal", busy = false, showIntro = false, mySkin = skin)
        }
        shot(name, 1500)
    }

    /** 💰 결과 화면: 져도 이번 판 캐릭터 효과로 받은 💰 */
    @Test
    fun loseLuckyCoins() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(0, 0), ham = listOf(2, 0)), mySide = Side.CAT, finished = true, winner = Side.HAMSTER,
                reason = "normal", busy = false, showIntro = false, online = true, scoreDelta = -10,
                mySkin = com.bubble.game.game.Animal.LUCKY_CAT, gameCoins = 7)
        }
        shot("lose_lucky_coins", 900)
    }

    /** 💰 결과 화면: 이기면 캐릭터 효과 + 승리 보상 합계 */
    @Test
    fun winCoinsTotal() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(2, 0), ham = listOf(0, 0)), mySide = Side.CAT, finished = true, winner = Side.CAT,
                reason = "normal", busy = false, showIntro = false, online = true, scoreDelta = 36,
                mySkin = com.bubble.game.game.Animal.UNICORN, gameCoins = 4, unicornCoins = 3)
        }
        shot("win_coins_total", 900)
    }

    @Test fun winPenguin() = winShot("win_penguin", com.bubble.game.game.Animal.PENGUIN)
    @Test fun winUnicorn() = winShot("win_unicorn", com.bubble.game.game.Animal.UNICORN)
    @Test fun winDragon() = winShot("win_dragon", com.bubble.game.game.Animal.DRAGON)
    @Test fun winOctopus() = winShot("win_octopus", com.bubble.game.game.Animal.OCTOPUS)
    @Test fun winBlackCat() = winShot("win_blackcat", com.bubble.game.game.Animal.BLACK_CAT)
    @Test fun winCat() = winShot("win_cat", null)

    /** 펭귄 공격: 썰매를 타고 날아감 */
    @Test
    fun penguinShot() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(com.bubble.game.game.AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(board = Board(cat = listOf(2, 3), ham = listOf(2, 2)), mySide = Side.CAT, turn = Side.HAMSTER, busy = false, showIntro = false,
                opponentSkin = com.bubble.game.game.Animal.PENGUIN)
        }
        rule.mainClock.advanceTimeBy(500)
        vm.debugSetGame { it.copy(board = Board(cat = listOf(4, 3), ham = listOf(2, 2)), turn = Side.CAT, lastShot = Shot(Side.HAMSTER, 0, true, 0, 1)) }
        shot("penguin_fly", 360)
    }

    @Test
    fun rankDown() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(3990), rankDown = com.bubble.game.game.Tier.of(4001) to 3990) }
        rule.setContent { BubbleApp(vm) }
        shot("rank_down", 1200)
    }

    /** 글자 크기 1.3배 폰에서도 묶음 가격이 잘리지 않는지 */
    @Test
    @Config(sdk = [34], qualifiers = "w400dp-h3200dp-xhdpi")
    fun shopBigFont() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, profile = richProfile(1215)) }
        rule.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, 1.3f)) { BubbleApp(vm) }
        }
        vm.openShop()
        shot("shop_bigfont", 900)
    }
}
