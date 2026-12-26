package com.bubble.game.ui

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.bubble.game.analytics.Track
import com.bubble.game.i18n.Lang
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** 📊 프롤로그·튜토리얼 단계별 기록: 순서대로 한 번씩, 건너뛴 자리까지 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h740dp-xhdpi")
class StepTrackTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val prefs get() = app.getSharedPreferences("bubble_prefs", Context.MODE_PRIVATE)
    private val events = mutableListOf<String>()

    @Before fun setUp() {
        prefs.edit().clear().commit()
        Lang.setForTest(Lang.Code.KO)
        Track.onLog = { name, p -> events += name + (p["step"]?.let { ":$it" } ?: "") }
    }

    @After fun tearDown() { Track.onLog = null }

    private fun wait(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    @Test
    fun wholeTutorialIsLoggedStepByStep() {
        val vm = AppViewModel(app)
        vm.finishPrologue()
        vm.sendEmote(Emote.HI)
        wait(1_500)
        TutorialScript.moves.forEach { vm.play(it); wait(3_000) }
        assertTrue(vm.game.value.finished)
        vm.finishTutorial(true)
        assertEquals(
            listOf("tutorial_begin") + (1..6).map { "tutorial_step_$it" } + listOf("tutorial_win", "tutorial_complete"),
            events,
        )
    }

    @Test
    fun wrongTapIsNotAStepAndSkipRemembersWhere() {
        val vm = AppViewModel(app)
        vm.finishPrologue()
        vm.play(TutorialScript.moves[3])
        vm.sendEmote(Emote.HI)
        wait(1_500)
        vm.play(TutorialScript.moves[0])
        wait(3_000)
        vm.finishTutorial(false)
        assertEquals(listOf("tutorial_begin", "tutorial_step_1", "tutorial_step_2", "tutorial_step_3", "tutorial_skip:3"), events)
    }

    @Test
    fun prologuePagesAreLoggedOnFirstRunOnly() {
        val vm = AppViewModel(app)
        rule.mainClock.autoAdvance = false
        rule.setContent { PrologueScreen(onDone = vm::finishPrologue, onSkip = vm::skipPrologue, onPage = vm::onProloguePage) }
        repeat(2) {
            rule.mainClock.advanceTimeBy(600)
            rule.onNodeWithText("다음 ▶").performClick()
        }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("건너뛰기 ▶▶").performClick()
        assertEquals(listOf("prologue_1", "prologue_2", "prologue_3", "prologue_skip:3", "tutorial_begin", "tutorial_step_1"), events)
        events.clear()
        // 설정에서 다시 보는 이야기는 기록하지 않음
        vm.onProloguePage(1)
        vm.skipPrologue(1)
        assertTrue(events.isEmpty())
    }

    @Test
    fun infoPagesAreLogged() {
        rule.mainClock.autoAdvance = false
        rule.setContent { TutorialDone(onLogin = {}, onPractice = {}) {} }
        repeat(3) {
            rule.mainClock.advanceTimeBy(600)
            rule.onNodeWithText("다음 ›").performClick()
        }
        rule.mainClock.advanceTimeBy(600)
        assertEquals((1..4).map { "tutorial_info_$it" }, events)
    }
}
