import FirebaseAnalytics
import FirebaseCore
import StoreKit

/// 📊 Firebase Analytics 이벤트 (Google Ads 앱 캠페인이 설치·결제·대전을 보고 배우는 데 씀). 안드로이드 Track.kt와 같은 이름.
///
/// 자동으로 잡히는 것: first_open(설치) · session_start.
/// 여기서 직접 보내는 것: sign_up · tutorial_begin · tutorial_complete · battle_end · share · in_app_purchase(StoreKit 2 거래).
/// 개인정보(닉네임·이메일·uid)는 보내지 않음. Firebase 설정(GoogleService-Info.plist)이 없으면 아무것도 안 함.
enum Track {
    private static var ready: Bool { FirebaseApp.app() != nil }

    private static func log(_ name: String, _ params: [String: Any]? = nil) {
        guard ready else { return }
        Analytics.logEvent(name, parameters: params)
    }

    /// 새 계정 가입 (서버가 처음 프로필을 만들었을 때). method: google · apple
    static func signUp(method: String) { log(AnalyticsEventSignUp, [AnalyticsParameterMethod: method]) }

    static func tutorialBegin() { log(AnalyticsEventTutorialBegin) }
    static func tutorialComplete() { log(AnalyticsEventTutorialComplete) }

    // 📍 단계별 기록: 어디서 나가는지 보려고 단계를 이벤트 이름에 넣음 (애널리틱스 이벤트 표에 설정 없이 바로 보임)

    /// 📜 처음 켰을 때 프롤로그 [page]번째 컷을 봄 (1~4)
    static func prologuePage(_ page: Int) { log("prologue_\(page)") }
    /// 📜 처음 켰을 때 프롤로그를 [page]번째 컷에서 건너뜀
    static func prologueSkip(_ page: Int) { log("prologue_skip", ["step": "\(page)"]) }
    /// 🎓 튜토리얼 [step]단계에 옴 (2 = 첫 공격 ~ 6 = 마지막 공격. 화면의 "튜토리얼 n/5"보다 1 큼, TutorialScript.trackNumber)
    static func tutorialStep(_ step: Int) { log("tutorial_step_\(step)") }
    /// 🎓 마지막 수까지 둬서 이김 (이다음이 설명 쪽)
    static func tutorialWin() { log("tutorial_win") }
    /// 🎓 이긴 뒤 설명 [page]번째 장을 봄 (1~4)
    static func tutorialInfo(_ page: Int) { log("tutorial_info_\(page)") }
    /// 🎓 [step]단계에서 건너뛰거나 나감
    static func tutorialSkip(_ step: Int) { log("tutorial_skip", ["step": "\(step)"]) }
    /// 🎓 로그인 전 마지막 장에서 누른 버튼: login(로그인하고 보상) · practice(로그인 없이 AI 연습)
    static func tutorialChoice(_ choice: String) { log("tutorial_end_\(choice)") }

    /// 🧭 로비 안내가 끝남. result: play(끝에서 바로 대전) · skip(건너뜀)
    static func lobbyTour(_ result: String) { log("lobby_tour", ["result": result]) }

    /// 대전 한 판이 끝남. mode: random · friend · ai_rated · ai_practice / result: win · lose · none
    static func battleEnd(mode: String, result: String, reason: String) {
        log("battle_end", ["mode": mode, "result": result, "reason": reason.isEmpty ? "normal" : reason])
    }

    /// 공유: battle_link(친구 대전 링크) · referral(초대 코드) · win_card(승리 카드)
    static func share(_ contentType: String) {
        log(AnalyticsEventShare, [AnalyticsParameterContentType: contentType, AnalyticsParameterMethod: "system_share"])
    }

    /// 💳 StoreKit 2 결제는 Analytics가 저절로 못 잡아서 직접 알려 줌 (in_app_purchase 이벤트가 됨)
    static func purchase(_ transaction: Transaction) {
        guard ready else { return }
        Analytics.logTransaction(transaction)
    }
}
