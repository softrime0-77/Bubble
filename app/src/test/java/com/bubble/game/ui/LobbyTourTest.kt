package com.bubble.game.ui

import android.app.Application
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import com.bubble.game.data.OnlineRepository
import com.bubble.game.data.Profile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 🧭 로비 안내(새로 온 사람만, 한 번) · 📅 출석 팝업(하루 한 번, 안내가 끝난 뒤) */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h740dp-xhdpi")
class LobbyTourTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val prefs get() = app.getSharedPreferences("bubble_prefs", Context.MODE_PRIVATE)
    private val newbie = Profile(uid = "me", name = "Newbie", score = 1000, wins = 0, losses = 0, potions = 1, tutorialSeen = true, tutorialDone = true)

    @Before fun clear() { prefs.edit().clear().putBoolean("prologueSeen", true).commit() }

    private fun show(p: Profile, f: (LobbyUi) -> LobbyUi = { it }): AppViewModel {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(app)
        vm.debugSetLobby { f(it.copy(onlineAvailable = true, loading = false, needsLogin = false, profile = p)) }
        rule.setContent { BubbleApp(vm) }
        tick(1_500)
        return vm
    }

    private fun tick(ms: Long) { repeat((ms / 100).toInt()) { rule.mainClock.advanceTimeBy(100) } }
    private fun visible(text: String) = rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    private val tourOn get() = visible(TourText.of(TourSpot.CHECKIN))
    private val popupShown get() = prefs.getString("checkinPopupDay", null) == OnlineRepository.today()

    @Test
    fun newcomerSeesTourFirstThenCheckinPopup() {
        val vm = show(newbie)
        assertTrue(tourOn)
        assertFalse(popupShown)
        vm.finishLobbyTour(false)
        tick(1_500)
        assertFalse(tourOn)
        assertTrue(popupShown)
        assertFalse(vm.checkinPopupDue())
        assertFalse(AppViewModel(app).lobbyTour.value)
    }

    @Test
    fun finishingTourWithPlayStartsFirstStage() {
        val vm = show(newbie)
        // 스테이지는 로그인했을 때만 시작되므로 로그인한 것처럼
        AppViewModel::class.java.getDeclaredField("uid").apply { isAccessible = true }.set(vm, "me")
        assertEquals(null, vm.lobby.value.error)
        vm.finishLobbyTour(true)
        // 서버가 없어 곧 로비로 돌아오지만, 랜덤 매칭이 아니라 1번 스테이지를 시작했는지 확인
        assertEquals(1, vm.game.value.stage)
        assertFalse(vm.screen.value is Screen.Matching)
    }

    @Test
    fun existingPlayerGetsOnlyCheckinPopup() {
        show(newbie.copy(wins = 3))
        assertFalse(tourOn)
        assertTrue(popupShown)
    }

    @Test
    fun noPopupWhenAlreadyCheckedIn() {
        show(newbie.copy(wins = 3, checkinDay = OnlineRepository.today()))
        assertFalse(popupShown)
    }

    @Test
    fun waitsForWelcomeAndTutorialReward() {
        val vm = show(newbie) { it.copy(welcome = "new" to 1000) }
        assertFalse(tourOn)
        vm.debugSetLobby { it.copy(welcome = null, tutorialSaving = true) }
        tick(1_500)
        assertFalse(tourOn)
        assertFalse(popupShown)
        vm.debugSetLobby { it.copy(tutorialSaving = false) }
        tick(500)
        assertTrue(tourOn)
        assertEquals(Screen.Lobby, vm.screen.value)
    }
}
