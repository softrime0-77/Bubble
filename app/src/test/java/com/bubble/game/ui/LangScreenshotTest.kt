package com.bubble.game.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.bubble.game.data.PendingGift
import com.bubble.game.data.RecentGame
import com.bubble.game.data.Social
import com.bubble.game.data.SocialPlayer
import com.bubble.game.game.AiLevel
import com.bubble.game.game.Animal
import com.bubble.game.game.Board
import com.bubble.game.game.Side
import com.bubble.game.i18n.Lang
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/**
 * 언어별 화면 확인용 스크린샷 (글자가 넘치거나 잘리는지 눈으로 봄).
 * SCREENSHOT_DIR 환경변수가 있을 때만 파일로 저장합니다. 360dp(작은 폰) 기준.
 *
 *   SCREENSHOT_DIR=/tmp/shots ./gradlew :app:testDebugUnitTest --tests '*LangScreenshotTest*'
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h740dp-xxhdpi")
class LangScreenshotTest(private val lang: Lang.Code) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun langs(): List<Array<Any>> = Lang.Code.entries.map { arrayOf<Any>(it) }
    }

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @org.junit.Before
    fun setUp() {
        Lang.setForTest(lang)
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("bubble_prefs", android.content.Context.MODE_PRIVATE).edit().putBoolean("prologueSeen", true)
            // 하루 한 번 저절로 뜨는 출석 팝업이 다른 화면을 가리지 않게
            .putString("checkinPopupDay", com.bubble.game.data.OnlineRepository.today()).commit()
    }

    private val tag get() = lang.tag

    private fun topWindowView(): android.view.View? = runCatching {
        val wmg = Class.forName("android.view.WindowManagerGlobal")
        val inst = wmg.getMethod("getInstance").invoke(null)
        val f = wmg.getDeclaredField("mViews").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        (f.get(inst) as List<android.view.View>).lastOrNull { it.isShown && it.width > 0 }
    }.getOrNull()

    private fun settle() = repeat(5) {
        rule.mainClock.advanceTimeBy(200)
        ShadowLooper.idleMainLooper()
    }

    private fun shot(name: String, advanceMs: Long = 600) {
        rule.mainClock.advanceTimeBy(advanceMs)
        val dir = System.getenv("SCREENSHOT_DIR") ?: return
        val view = topWindowView() ?: rule.activity.window.decorView.rootView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(android.graphics.Canvas(bmp)) }
        File(dir).mkdirs()
        File(dir, "${tag}_$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun profile(score: Int = 1215) = com.bubble.game.data.Profile(
        uid = "me", name = "SleepyHamster42", score = score, wins = 12, losses = 5, potions = 2,
        animals = mapOf(Animal.SHEEP to 3, Animal.GIRAFFE to 1), clock = Animal.SHEEP,
        refCode = "K7Q2MX", referrals = 3, coins = 1200, boosts = 2, boostOn = true, tutorialSeen = true, tutorialDone = true,
    )

    private fun player(n: Int, online: Boolean, friend: Boolean = true) =
        SocialPlayer("u$n", "LongNickname$n", 1000 + n * 450, if (n % 2 == 0) "TH" else "VN", if (n == 1) Animal.UNICORN else null, online, friend = friend, giftedMeToday = n == 2)

    private fun social() = Social(
        friends = listOf(player(1, true), player(2, false), player(3, true)),
        incoming = listOf(player(4, true, friend = false)),
        recent = listOf(
            RecentGame("g1", player(5, true, friend = false), won = true, at = System.currentTimeMillis() - 60_000, gone = false),
            RecentGame("g2", player(6, false, friend = false), won = false, at = System.currentTimeMillis() - 3_600_000, gone = false),
        ),
        pendingGifts = listOf(PendingGift("u2", "LongNickname2", 3)),
    )

    private fun lobbyVm(f: (LobbyUi) -> LobbyUi = { it }): AppViewModel {
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        // 선물 팝업은 따로 찍음 (로비를 가리지 않게)
        vm.debugSetLobby { f(it.copy(onlineAvailable = true, loading = false, profile = profile(), social = social().copy(pendingGifts = emptyList()))) }
        return vm
    }

    /** 로비 전체 (세로로 아주 긴 화면이라 스크롤 없이 끝까지 보임) */
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h4200dp-xhdpi")
    fun lobby() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm()
        rule.setContent { BubbleApp(vm) }
        shot("lobby", 900)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h4200dp-xhdpi")
    fun lobbyWeekly() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm { it.copy(weeklyTab = false) }
        rule.setContent { BubbleApp(vm) }
        shot("lobby_alltime", 900)
    }

    @Test
    fun login() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, needsLogin = true) }
        rule.setContent { BubbleApp(vm) }
        shot("login")
    }

    /** 상점 전체 */
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h7600dp-xhdpi")
    fun shop() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm { it.copy(profile = profile().copy(firstBuyDone = false, createdAt = System.currentTimeMillis() - 86_400_000L)) }
        rule.setContent { BubbleApp(vm) }
        vm.openShop()
        shot("shop", 900)
    }

    /** 상점 맨 아래(🌈 땅 카드)까지 스크롤 */
    @Test
    fun shopEnd() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm()
        rule.setContent { BubbleApp(vm) }
        vm.openShop()
        rule.mainClock.advanceTimeBy(600)
        repeat(30) {
            rule.onRoot().performTouchInput { swipeUp(startY = bottom - 10f, endY = top + 10f) }
            rule.mainClock.advanceTimeBy(400)
        }
        shot("shop_end", 600)
    }

    @Test
    fun rules() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm()
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(600)
        // 새 로비: ⚙️ 설정 안에 📖 게임 규칙
        rule.onNodeWithText("⚙️").performClick()
        settle()
        rule.onAllNodesWithText("📖", substring = true).onFirst().performClick()
        settle()
        shot("rules", 300)
    }

    @Test
    fun ranks() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm()
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(600)
        rule.onAllNodesWithText(" ›", substring = true).onFirst().performClick()
        settle()
        shot("ranks", 300)
    }

    @Test
    fun friends() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm()
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(600)
        // 새 로비: 👥 친구 팝업 안에 👫 친구와 대전
        rule.onAllNodesWithText("👥", substring = true).onFirst().performClick()
        settle()
        rule.onAllNodesWithText("👫", substring = true).onFirst().performClick()
        settle()
        shot("friends", 300)
    }

    @Test
    fun giftPopup() {
        rule.mainClock.autoAdvance = false
        rule.setContent { GiftPopup(listOf(PendingGift("u2", "LongNickname2", 3), PendingGift("u3", "Somchai", 3)), busy = false, onClaim = {}, onClose = {}, onTurnOff = {}) }
        shot("gift_popup", 500)
    }

    @Test
    fun challengePopup() {
        rule.mainClock.autoAdvance = false
        rule.setContent { ChallengePopup(com.bubble.game.data.IncomingChallenge("C1", "u9", "LongNickname9", 4200, System.currentTimeMillis() + 60_000), {}, {}) }
        shot("challenge_popup", 500)
    }

    @Test
    fun welcome() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm { it.copy(welcome = "new" to 1000) }
        rule.setContent { BubbleApp(vm) }
        settle()
        shot("welcome", 300)
    }

    @Test
    fun checkin() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm { it.copy(checkin = CheckinReward(7, 100, true, panda = 20, harvest = 30)) }
        rule.setContent { BubbleApp(vm) }
        shot("checkin", 1400)
    }

    @Test
    fun mission() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm { it.copy(mission = MissionReward(com.bubble.game.i18n.tr("2판 이기기", "Win 2 games", zh = "赢 2 局", hi = "2 गेम जीतें", es = "Gana 2 partidas", fr = "Gagne 2 parties", ar = "اربح مباراتين", de = "Gewinne 2 Spiele", pt = "Vença 2 partidas", ru = "Выиграйте 2 игры", ja = "2回勝つ", th = "ชนะ 2 เกม", vi = "Thắng 2 ván", id = "Menangkan 2 game"), 30)) }
        rule.setContent { BubbleApp(vm) }
        shot("mission", 1400)
    }

    @Test
    fun rankUpDown() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm { it.copy(profile = profile(19990), rankDown = com.bubble.game.game.Tier.of(20001) to 19990) }
        rule.setContent { BubbleApp(vm) }
        shot("rank_down", 1200)
    }

    @Test
    fun rankUp() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm { it.copy(profile = profile(100200), rankUpScore = 100200) }
        rule.setContent { BubbleApp(vm) }
        shot("rank_up", 700)
    }

    private fun gameVm(): AppViewModel {
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { BubbleApp(vm) }
        vm.startAiGame(AiLevel.NORMAL)
        rule.mainClock.advanceTimeBy(800)
        return vm
    }

    /** 작은 폰(360×640)에서 대전 화면: 긴 이름표 · 분할 버튼 · 기록 두 줄 */
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
    fun gameSmall() {
        rule.mainClock.autoAdvance = false
        val vm = gameVm()
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, showIntro = false,
                board = Board(cat = listOf(4, 0), ham = listOf(2, 3), catSplits = 1, hamSplits = 3, catRevives = 2),
                mySide = Side.CAT, turn = Side.CAT, busy = false,
                turnSec = 20, turnDeadline = System.currentTimeMillis() + 14_000,
                myName = "SleepyHamster42", opponentName = "LongNicknameCat99", opponentScore = 14565, myScore = 10234,
                opponentCountry = "TH", myCountry = "VN", myBoost = true,
                mySkin = Animal.SNOW_HAMSTER, opponentSkin = Animal.UNICORN,
                log = listOf(
                    com.bubble.game.game.MoveText.describe(com.bubble.game.game.MoveInfo(Side.HAMSTER, com.bubble.game.game.Move.Add(1, true, 1), 3, 7, true, 3)),
                    com.bubble.game.game.MoveText.describe(com.bubble.game.game.MoveInfo(Side.CAT, com.bubble.game.game.Move.Split(0), 4, 2, false, 1)),
                ),
            )
        }
        rule.mainClock.advanceTimeBy(300)
        // 4마리 방울을 골라 ✂️ 분할 버튼까지 보이게
        rule.onAllNodesWithText("4", substring = true).onFirst().runCatching { performClick() }
        shot("game_small", 900)
    }

    /** 💬 이모지: 고르는 메뉴 + 양쪽 말풍선 */
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
    fun emotes() {
        rule.mainClock.autoAdvance = false
        val vm = gameVm()
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, showIntro = false, canEmote = true,
                board = Board(cat = listOf(2, 3), ham = listOf(1, 4), catRevives = 1),
                mySide = Side.CAT, turn = Side.HAMSTER, busy = false, myBoost = true,
                myName = "SleepyHamster42", opponentName = "LongNicknameCat99",
                myEmote = EmoteShow(Emote.HURRY, 1), opponentEmote = EmoteShow(Emote.YIKES, 2),
            )
        }
        rule.mainClock.advanceTimeBy(500)
        shot("emote_bubbles", 300)
        rule.onAllNodesWithText("💬").onFirst().performClick()
        settle()
        shot("emote_menu", 300)
    }

    @Test
    fun gameRevive() {
        rule.mainClock.autoAdvance = false
        val vm = gameVm()
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, showIntro = false,
                board = Board(cat = listOf(0, 3), ham = listOf(2, 2), catRevives = 0),
                mySide = Side.CAT, turn = Side.CAT, busy = false, notice = com.bubble.game.i18n.tr("실패했어요", "Something went wrong", th = "เกิดข้อผิดพลาด", vi = "Có lỗi xảy ra", id = "Terjadi kesalahan"),
            )
        }
        shot("game_revive", 900)
    }

    @Test
    fun vsIntro() {
        rule.mainClock.autoAdvance = false
        val vm = gameVm()
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, gameId = "g1", myName = "SleepyHamster42", opponentName = "LongNicknameCat99",
                myCountry = "VN", opponentCountry = "TH", myScore = 7300, opponentScore = 2400,
                mySide = Side.CAT, turn = Side.CAT, busy = false, myClock = Animal.SHEEP, opponentClock = Animal.GIRAFFE,
            )
        }
        shot("vs", 600)
    }

    @Test
    fun vsIntroUnicorn() {
        rule.mainClock.autoAdvance = false
        val vm = gameVm()
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, gameId = "g2", myName = "SleepyHamster42", opponentName = "LongNicknameCat99",
                myScore = 12000, opponentScore = 7400, myRibbons = 5, opponentRibbons = 6,
                mySide = Side.CAT, turn = Side.CAT, busy = false, mySkin = Animal.UNICORN, opponentSkin = Animal.RABBIT,
            )
        }
        shot("vs_unicorn", 600)
    }

    @Test
    fun resultWin() {
        rule.mainClock.autoAdvance = false
        val vm = gameVm()
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, showIntro = false, board = Board(cat = listOf(2, 0), ham = listOf(0, 0)),
                mySide = Side.CAT, finished = true, winner = Side.CAT, reason = "normal", busy = false,
                scoreDelta = 117, scoreBonus = 9, myBoost = true, mySkin = Animal.RABBIT, rabbitStreak = 5, rabbitCoins = 30, gameCoins = 4,
            )
        }
        shot("result_win", 1500)
    }

    @Test
    fun resultLose() {
        rule.mainClock.autoAdvance = false
        val vm = gameVm()
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, showIntro = false, board = Board(cat = listOf(0, 0), ham = listOf(2, 1)),
                mySide = Side.CAT, finished = true, winner = Side.HAMSTER, reason = "timeout", busy = false, scoreDelta = -10,
            )
        }
        shot("result_lose", 1500)
    }

    @Test
    fun resultFriendly() {
        rule.mainClock.autoAdvance = false
        val vm = gameVm()
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, showIntro = false, board = Board(cat = listOf(2, 0), ham = listOf(0, 0)),
                mySide = Side.CAT, finished = true, winner = Side.CAT, reason = "normal", busy = false, friend = true, friendRated = false, scoreDelta = 0,
            )
        }
        shot("result_friendly", 1500)
    }

    @Test
    fun leaveDialog() {
        rule.mainClock.autoAdvance = false
        val vm = gameVm()
        vm.debugSetGame { it.copy(online = true, aiLevel = null, showIntro = false, mySide = Side.CAT, turn = Side.CAT, busy = false) }
        rule.mainClock.advanceTimeBy(300)
        // 오른쪽→왼쪽 언어(아랍어)는 나가기 화살표가 →
        rule.onAllNodesWithText(if (lang.rtl) "→" else "←", substring = true).onFirst().performClick()
        settle()
        shot("leave", 300)
    }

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
        TutorialScript.moves.forEachIndexed { i, m ->
            vm.play(m)
            ShadowLooper.idleMainLooper(2_000, java.util.concurrent.TimeUnit.MILLISECONDS)
            rule.mainClock.advanceTimeBy(3000)
            Thread.sleep(700)
            rule.mainClock.advanceTimeBy(200)
            when (i) {
                1 -> shot("tutorial_split", 300)
                2 -> shot("tutorial_revive", 300)
            }
        }
        shot("tutorial_done", 300)
    }

    /** 🎓 튜토리얼 끝 화면 2쪽 "이렇게 대전해요" (💬 이모지 안내 포함) */
    @Test
    fun tutorialWaysToPlay() {
        rule.mainClock.autoAdvance = false
        rule.setContent { TutorialDone(alreadyRewarded = true) {} }
        rule.mainClock.advanceTimeBy(500)
        rule.onAllNodesWithText("›", substring = true).fetchSemanticsNodes().let {
            rule.onAllNodesWithText("›", substring = true)[it.size - 1].performClick()
        }
        shot("tutorial_ways", 600)
    }

    /** 🧭 새로 온 사람의 로비 안내 5단계: 아무 데나 누르면 다음, 마지막은 "대전 시작" */
    @Test
    fun lobbyTour() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm { it.copy(profile = profile().copy(wins = 0, losses = 0)) }
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(600)
        TourSpot.entries.forEachIndexed { i, s ->
            rule.onNodeWithText(TourText.of(s)).assertExists()
            shot("tour_${i + 1}", 600)
            if (i < TourSpot.entries.lastIndex) {
                rule.onNodeWithText(TourText.next).performClick()
                rule.mainClock.advanceTimeBy(500)
            }
        }
        rule.onNodeWithText(TourText.skip).performClick()
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithText(TourText.start).assertDoesNotExist()
        org.junit.Assert.assertFalse(vm.lobbyTour.value)
    }

    /** 🎓 로그인 전에 튜토리얼을 끝냈을 때의 마지막 쪽 */
    @Test
    fun tutorialDoneGuest() {
        rule.mainClock.autoAdvance = false
        rule.setContent { TutorialDone(canShop = false, onLogin = {}, onPractice = {}) {} }
        rule.mainClock.advanceTimeBy(500)
        while (rule.onAllNodesWithText(GuestText.login).fetchSemanticsNodes().isEmpty()) {
            val n = rule.onAllNodesWithText("›", substring = true).fetchSemanticsNodes().size
            rule.onAllNodesWithText("›", substring = true)[n - 1].performClick()
            rule.mainClock.advanceTimeBy(300)
        }
        shot("tutorial_done_guest", 600)
    }

    /** 로그인 카드: 튜토리얼 보상 안내 + "로그인 없이도 연습" */
    @Test
    fun loginWithReward() {
        rule.mainClock.autoAdvance = false
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("bubble_prefs", android.content.Context.MODE_PRIVATE).edit().putString("guestTutorial", "done").commit()
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, needsLogin = true) }
        rule.setContent { BubbleApp(vm) }
        shot("login_reward")
    }

    @Test
    fun shopTour() {
        rule.mainClock.autoAdvance = false
        rule.setContent { ShopTourCard {} }
        shot("shop_tour", 300)
    }

    @Test
    fun prologue() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm()
        rule.setContent { BubbleApp(vm) }
        vm.showPrologue()
        for (page in 1..4) {
            shot("prologue_$page", 1_200)
            if (page < 4) rule.onAllNodesWithText("▶", substring = true).fetchSemanticsNodes().let {
                rule.onAllNodesWithText("▶", substring = true)[it.size - 1].performClick()
            }
        }
    }

    @Test
    fun landEnding() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm { it.copy(profile = profile().copy(land = true, landAt = 1_764_400_000_000), landEnding = true) }
        rule.setContent { BubbleApp(vm) }
        for (page in 1..7) {
            shot("land_$page", 2_500)
            if (page < 7) rule.onAllNodesWithText("▶", substring = true).fetchSemanticsNodes().let {
                rule.onAllNodesWithText("▶", substring = true)[it.size - 1].performClick()
            }
        }
    }

    /** 🔮 예언 힌트: 버튼을 누른 뒤 점선 화살표 + 설명 */
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
    fun gameOracleHint() {
        rule.mainClock.autoAdvance = false
        val vm = gameVm()
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = AiLevel.HARD, showIntro = false,
                board = Board(cat = listOf(3, 1), ham = listOf(2, 4)),
                mySide = Side.CAT, turn = Side.CAT, busy = false,
                myName = "SleepyHamster42", opponentName = "AI",
                mySkin = Animal.ORACLE, myFx = listOf(Animal.ORACLE), hintUsed = true,
                hint = com.bubble.game.game.Move.Add(0, true, 1),
            )
        }
        shot("oracle_hint", 900)
        vm.debugSetGame { it.copy(hint = null, hintUsed = false) }
        shot("oracle_button", 600)
    }

    /** 📦 보물상자 결과 */
    @Test
    fun resultTreasure() {
        rule.mainClock.autoAdvance = false
        val vm = gameVm()
        vm.debugSetGame {
            it.copy(
                online = true, aiLevel = null, showIntro = false, board = Board(cat = listOf(2, 0), ham = listOf(0, 0)),
                mySide = Side.CAT, finished = true, winner = Side.CAT, reason = "normal", busy = false,
                scoreDelta = 25, mySkin = Animal.TWIN, myFx = listOf(Animal.TWIN, Animal.TREASURE, Animal.RABBIT),
                treasureCoins = 20, treasurePotions = 1, gameCoins = 4,
            )
        }
        shot("result_treasure", 1500)
    }

    /** 👯 쌍둥이 효과 고르기 창 */
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h7600dp-xhdpi")
    fun twinPicker() {
        rule.mainClock.autoAdvance = false
        val vm = lobbyVm {
            it.copy(profile = profile().copy(
                skins = setOf(Animal.TWIN, Animal.TREASURE, Animal.ORACLE, Animal.RABBIT, Animal.KNIGHT, Animal.PANDA),
                equipped = Animal.TWIN, twinPick = listOf("TREASURE", "RABBIT"),
            ))
        }
        rule.setContent { BubbleApp(vm) }
        vm.openShop()
        rule.mainClock.advanceTimeBy(900)
        // 새 상점: ✨ 스킨 탭 → 쌍둥이 햄스터 칸 → 자세히 보기 창 안의 버튼
        rule.onAllNodesWithText("✨", substring = true).onFirst().performClick()
        settle()
        rule.onAllNodesWithText(Animal.TWIN.label).onFirst().performClick()
        settle()
        shot("shop_twin", 300)
        rule.onAllNodesWithText(CharText.twinPickButton).onFirst().performClick()
        settle()
        shot("twin_picker", 300)
    }
}
