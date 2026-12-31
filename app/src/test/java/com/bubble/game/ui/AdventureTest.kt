package com.bubble.game.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.bubble.game.data.OnlineRepository
import com.bubble.game.data.Profile
import com.bubble.game.game.AiLevel
import com.bubble.game.game.Board
import com.bubble.game.game.Side
import com.bubble.game.game.Stages
import com.bubble.game.i18n.Lang
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 🗺️ 햄스터 모험: 로비 버튼 → 이야기 팝업 → 결과 화면 (언어마다, 작은 폰). SCREENSHOT_DIR가 있으면 그림도 저장 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h740dp-xxhdpi")
class AdventureTest(private val lang: Lang.Code) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun langs(): List<Array<Any>> = Lang.Code.entries.map { arrayOf<Any>(it) }
    }

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @org.junit.Before
    fun setUp() {
        Lang.setForTest(lang)
        rule.mainClock.autoAdvance = false
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("bubble_prefs", android.content.Context.MODE_PRIVATE).edit().putBoolean("prologueSeen", true)
            .putString("checkinPopupDay", OnlineRepository.today()).commit()
    }

    private fun lobby(cleared: Int) = AppViewModel(ApplicationProvider.getApplicationContext()).also { vm ->
        val p = Profile(uid = "me", name = "Bubble42", score = 1000, wins = 1, losses = 0, coins = 100, potions = 1, tutorialDone = true, tutorialSeen = true, stageClear = cleared)
        vm.debugSetLobby { it.copy(onlineAvailable = true, loading = false, needsLogin = false, profile = p) }
        rule.setContent { BubbleApp(vm) }
        rule.mainClock.advanceTimeBy(800)
    }

    private fun shot(name: String) {
        rule.mainClock.advanceTimeBy(600)
        val dir = System.getenv("SCREENSHOT_DIR") ?: return
        val wmg = Class.forName("android.view.WindowManagerGlobal")
        val views = wmg.getDeclaredField("mViews").apply { isAccessible = true }.get(wmg.getMethod("getInstance").invoke(null)) as List<*>
        val view = views.filterIsInstance<android.view.View>().last { it.isShown && it.width > 0 }
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(android.graphics.Canvas(bmp)) }
        File(dir).mkdirs()
        File(dir, "${name}_${lang.tag}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun lobbyButtonOpensNextStage() {
        val vm = lobby(cleared = 2)
        shot("adv_lobby")
        rule.onAllNodesWithText(StageText.menu).onFirst().performClick()
        rule.mainClock.advanceTimeBy(600)
        assertEquals(3, vm.adventure.value)
        rule.onNodeWithText(StageText.cat3).assertExists()
        // 깬 스테이지를 누르면 그 이야기로 바뀜, 잠긴 스테이지는 안 열림
        shot("adv_list")
        rule.onNodeWithText(StageText.start).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("${StageText.stage(5)} · ${StageText.place5}").performClick()
        rule.mainClock.advanceTimeBy(300)
        assertEquals(3, vm.adventure.value)
        rule.onNodeWithText("${StageText.stage(1)} · ${StageText.place1}").performScrollTo().performClick()
        rule.mainClock.advanceTimeBy(300)
        assertEquals(1, vm.adventure.value)
        rule.onNodeWithText(StageText.again).assertExists()
    }

    /** 마지막 스테이지를 펼쳐도 스크롤 없이 시작 버튼이 보임 */
    @Test
    fun lastStageStartButtonIsVisible() {
        val vm = lobby(cleared = 4)
        vm.openAdventure()
        repeat(5) { rule.mainClock.advanceTimeBy(400); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("adv_last")
        rule.onNodeWithText(StageText.start).assertIsDisplayed()
    }

    private fun result(vm: AppViewModel, n: Int, won: Boolean) {
        val s = Stages.of(n)
        // 서버 없이 결과 화면만 (연습 판을 띄운 뒤 끝난 스테이지로 바꿈)
        vm.startAiGame(AiLevel.EASY)
        rule.mainClock.advanceTimeBy(800)
        vm.debugSetGame {
            it.copy(
                online = true, stage = n, stageCoins = if (won) s.coins else 0, stagePotions = if (won) s.potions else 0, stageWraps = if (won) s.wraps else 0, aiLevel = AiLevel.EASY,
                board = if (won) Board(cat = listOf(2, 1), ham = listOf(0, 0)) else Board(cat = listOf(0, 0), ham = listOf(2, 1)),
                mySide = Side.CAT, busy = false, showIntro = false, finished = true, winner = if (won) Side.CAT else Side.HAMSTER,
                reason = "pop", scoreDelta = 0, opponentName = s.cat.label, opponentSkin = s.cat,
            )
        }
        rule.mainClock.advanceTimeBy(1_500)
    }

    /** 스테이지마다 대전 첫 화면 (상대의 방울·분할·부활·뽁뽁이는 서버 functions/src/stages.ts와 같게) */
    @Test
    fun battleStart() {
        val vm = lobby(cleared = 4)
        vm.startAiGame(AiLevel.EASY)
        rule.mainClock.advanceTimeBy(800)
        Stages.all.forEach { s ->
            vm.debugSetGame {
                it.copy(
                    online = true, stage = s.n, aiLevel = AiLevel.EASY, gameId = "s${s.n}", showIntro = false, busy = false, finished = false, winner = null, log = emptyList(),
                    board = Board(
                        cat = listOf(1, 1), ham = if (s.n == 1) listOf(1, 0) else listOf(1, 1), hamSplits = if (s.n == 1) 0 else 3,
                        hamRevives = if (s.n == 5) 1 else 0, hamWraps = if (s.n == 3) 1 else 0,
                    ),
                    mySide = Side.CAT, turn = Side.CAT, myName = "Bubble42", mySkin = null, opponentName = s.cat.label, opponentSkin = s.cat,
                    turnSec = s.turnSec, turnDeadline = System.currentTimeMillis() + s.turnSec * 1000L,
                )
            }
            rule.mainClock.advanceTimeBy(1_500)
            rule.onAllNodesWithText(s.cat.label).onFirst().assertExists()
            shot("adv_battle_${s.n}")
        }
    }

    @Test
    fun winShowsRewardAndNextStory() {
        val vm = lobby(cleared = 1)
        result(vm, 1, won = true)
        rule.onNodeWithText(StageText.got(20, 1)).assertExists()
        shot("adv_win")
        rule.onNodeWithText(StageText.next).performClick()
        rule.mainClock.advanceTimeBy(800)
        assertEquals(2, vm.adventure.value)
        rule.onNodeWithText(StageText.cat2).assertExists()
    }

    @Test
    fun lastStageShowsFinale() {
        result(lobby(cleared = 5), 5, won = true)
        rule.onNodeWithText(StageText.finale).assertExists()
        rule.onNodeWithText("${StageText.got(100, 3)}\n${WrapText.title} +1").assertExists()
        shot("adv_finale")
    }

    @Test
    fun loseEncourages() {
        result(lobby(cleared = 0), 1, won = false)
        rule.onNodeWithText(StageText.lose).assertExists()
        rule.onNodeWithText(StageText.retry).assertExists()
        shot("adv_lose")
    }
}
