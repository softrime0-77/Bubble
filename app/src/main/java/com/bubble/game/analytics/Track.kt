package com.bubble.game.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * 📊 Firebase Analytics 이벤트 (Google Ads 앱 캠페인이 설치·결제·대전을 보고 배우는 데 씀).
 *
 * 자동으로 잡히는 것: first_open(설치) · session_start · in_app_purchase(구글 플레이 결제).
 * 여기서 직접 보내는 것: sign_up · tutorial_begin · tutorial_complete · battle_end · share
 * · prologue_1~4 · tutorial_step_2~6 · tutorial_info_1~4 같은 단계별 기록 (README 📊 표).
 * 개인정보(닉네임·이메일·uid)는 보내지 않음. Firebase 설정(google-services.json)이 없으면 아무것도 안 함.
 */
object Track {
    private var fa: FirebaseAnalytics? = null

    fun init(context: Context) {
        if (fa != null || FirebaseApp.getApps(context).isEmpty()) return
        fa = runCatching { FirebaseAnalytics.getInstance(context.applicationContext) }.getOrNull()
    }

    /** 테스트용: 보내려는 이벤트를 엿봄 */
    internal var onLog: ((name: String, params: Map<String, String>) -> Unit)? = null

    private fun log(name: String, vararg params: Pair<String, String>) {
        onLog?.invoke(name, params.toMap())
        val a = fa ?: return
        runCatching { a.logEvent(name, Bundle().apply { params.forEach { (k, v) -> putString(k, v) } }) }
    }

    /** 새 계정 가입 (서버가 처음 프로필을 만들었을 때) */
    fun signUp(method: String) = log(FirebaseAnalytics.Event.SIGN_UP, FirebaseAnalytics.Param.METHOD to method)

    fun tutorialBegin() = log(FirebaseAnalytics.Event.TUTORIAL_BEGIN)
    fun tutorialComplete() = log(FirebaseAnalytics.Event.TUTORIAL_COMPLETE)

    // 📍 단계별 기록: 어디서 나가는지 보려고 단계를 이벤트 이름에 넣음 (애널리틱스 이벤트 표에 설정 없이 바로 보임)

    /** 📜 처음 켰을 때 프롤로그 [page]번째 컷을 봄 (1~4) */
    fun prologuePage(page: Int) = log("prologue_$page")
    /** 📜 처음 켰을 때 프롤로그를 [page]번째 컷에서 건너뜀 */
    fun prologueSkip(page: Int) = log("prologue_skip", "step" to "$page")
    /** 🎓 튜토리얼 [step]단계에 옴 (2 = 첫 공격 ~ 6 = 마지막 공격. 화면의 "튜토리얼 n/5"보다 1 큼, TutorialScript.trackNumber) */
    fun tutorialStep(step: Int) = log("tutorial_step_$step")
    /** 🎓 마지막 수까지 둬서 이김 (이다음이 설명 쪽) */
    fun tutorialWin() = log("tutorial_win")
    /** 🎓 이긴 뒤 설명 [page]번째 장을 봄 (1~4) */
    fun tutorialInfo(page: Int) = log("tutorial_info_$page")
    /** 🎓 [step]단계에서 건너뛰거나 나감 */
    fun tutorialSkip(step: Int) = log("tutorial_skip", "step" to "$step")
    /** 🎓 로그인 전 마지막 장에서 누른 버튼: login(로그인하고 보상) · practice(로그인 없이 AI 연습) */
    fun tutorialChoice(choice: String) = log("tutorial_end_$choice")

    /** 🧭 로비 안내가 끝남. result: play(끝에서 바로 대전) · skip(건너뜀) */
    fun lobbyTour(result: String) = log("lobby_tour", "result" to result)

    /**
     * 대전 한 판이 끝남.
     * mode: random(랜덤 매칭) · friend(친구 대전) · ai_rated(점수 걸린 AI 대전) · ai_practice(오프라인 연습) · stage(🗺️ 햄스터 모험)
     * result: win · lose · none
     */
    fun battleEnd(mode: String, result: String, reason: String) =
        log("battle_end", "mode" to mode, "result" to result, "reason" to reason.ifBlank { "normal" })

    /** 공유: content_type = battle_link(친구 대전 링크) · referral(초대 코드) · win_card(승리 카드) */
    fun share(contentType: String) =
        log(FirebaseAnalytics.Event.SHARE, FirebaseAnalytics.Param.CONTENT_TYPE to contentType, FirebaseAnalytics.Param.METHOD to "system_share")
}
