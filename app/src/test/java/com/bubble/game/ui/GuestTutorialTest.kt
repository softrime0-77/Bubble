package com.bubble.game.ui

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bubble.game.game.Animal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 🎓 처음 켜면 로그인보다 튜토리얼이 먼저 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GuestTutorialTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val prefs get() = app.getSharedPreferences("bubble_prefs", Context.MODE_PRIVATE)
    private val saved get() = prefs.getString("guestTutorial", null)

    @Before fun clear() { prefs.edit().clear().commit() }

    @Test
    fun firstRunGoesFromPrologueToTutorialAsUnicorn() {
        val vm = AppViewModel(app)
        assertTrue(vm.prologue.value)
        vm.finishPrologue()
        assertFalse(vm.prologue.value)
        assertEquals(Screen.Game, vm.screen.value)
        assertNotNull(vm.game.value.tutorial)
        assertEquals(Animal.UNICORN, vm.game.value.mySkin)
        assertEquals("started", saved)
    }

    @Test
    fun replayingPrologueDoesNotStartTutorial() {
        prefs.edit().putBoolean("prologueSeen", true).commit()
        val vm = AppViewModel(app)
        vm.showPrologue()
        vm.finishPrologue()
        assertEquals(Screen.Lobby, vm.screen.value)
        assertNull(saved)
    }

    @Test
    fun finishedTutorialIsRememberedUntilLogin() {
        val vm = AppViewModel(app)
        vm.finishPrologue()
        vm.finishTutorial(true)
        assertEquals(Screen.Lobby, vm.screen.value)
        assertTrue(vm.guestReward.value)
        // 다시 해 보다가 중간에 나가도 받을 보상은 그대로
        vm.startTutorial()
        vm.leaveGame()
        assertEquals("done", saved)
        // 앱을 껐다 켜도 남아 있음
        assertTrue(AppViewModel(app).guestReward.value)
    }

    @Test
    fun skippingGivesNoReward() {
        val vm = AppViewModel(app)
        vm.finishPrologue()
        vm.leaveGame()
        assertEquals("skipped", saved)
        assertFalse(vm.guestReward.value)
        assertEquals(Screen.Lobby, vm.screen.value)
    }
}
