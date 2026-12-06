import FirebaseMessaging
import SwiftUI
import UIKit
import UserNotifications

/// 🔔 푸시 알림 (📅 주간 랭킹 마감 전, 일요일 저녁 · functions/src/index.ts weeklyEndingPush).
/// 켜고 끄기는 폰에 저장하고, 서버에는 이 기기의 토큰·언어를 알려줌 (registerPush).
@MainActor
final class PushService: NSObject, ObservableObject {
    static let shared = PushService()

    /// 실제로 알림을 받는 상태 (켜 둠 + 알림 허용)
    @Published private(set) var on = false
    private var authorized = false

    private static let onKey = "push_on"
    private static let askedKey = "push_asked"

    /// 사용자가 켜 둔 상태 (기본 켜짐)
    var enabled: Bool { UserDefaults.standard.object(forKey: Self.onKey) as? Bool ?? true }
    /// 알림 허용을 한 번 물어봤는지 (처음 한 번만 자동으로 물어봄)
    var asked: Bool { UserDefaults.standard.bool(forKey: Self.askedKey) }

    /// 앱 시작 때 한 번 (Firebase가 준비된 뒤)
    func setup() {
        guard OnlineService.shared.available else { return }
        UNUserNotificationCenter.current().delegate = self
        Messaging.messaging().delegate = self
        Task { await refreshState() }
    }

    /// 알림 허용 상태를 다시 읽음 (설정에서 바꾸고 돌아왔을 때도)
    func refreshState() async {
        let s = await UNUserNotificationCenter.current().notificationSettings()
        authorized = s.authorizationStatus == .authorized || s.authorizationStatus == .provisional
        let now = enabled && authorized
        let changed = now != on
        on = now
        if authorized { UIApplication.shared.registerForRemoteNotifications() }
        if changed { sync() }
    }

    /// 알림 켜기: 처음이면 허용 창, 거절해 둔 상태에서 직접 눌렀으면 설정 앱의 알림 화면
    func requestOn(manual: Bool) async {
        UserDefaults.standard.set(true, forKey: Self.askedKey)
        let s = await UNUserNotificationCenter.current().notificationSettings()
        switch s.authorizationStatus {
        case .notDetermined:
            let ok = (try? await UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge])) ?? false
            if ok { UserDefaults.standard.set(true, forKey: Self.onKey) }
        case .denied:
            if manual, let url = URL(string: UIApplication.openNotificationSettingsURLString) {
                _ = await UIApplication.shared.open(url)
            }
        default:
            UserDefaults.standard.set(true, forKey: Self.onKey)
        }
        await refreshState()
        sync()
    }

    /// 처음 한 번만 자동으로 물어봄 (주간 탭을 볼 때, 튜토리얼·환영 팝업이 끝난 뒤)
    func autoAsk() {
        guard !asked, enabled else { return }
        Task { await requestOn(manual: false) }
    }

    func setOff() {
        UserDefaults.standard.set(false, forKey: Self.onKey)
        on = false
        sync()
    }

    /// 로그인돼 있으면 서버에 이 기기 토큰(또는 꺼짐)을 알려줌
    func sync() {
        guard OnlineService.shared.available, OnlineService.shared.uid != nil else { return }
        let active = on
        Task {
            if active {
                guard let token = try? await Messaging.messaging().token() else { return }
                _ = try? await OnlineService.shared.call("registerPush", [
                    "token": token, "lang": LangStore.shared.code.rawValue, "platform": "ios", "enabled": true,
                ])
            } else {
                _ = try? await OnlineService.shared.call("registerPush", ["enabled": false])
            }
        }
    }
}

extension PushService: MessagingDelegate {
    nonisolated func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        Task { @MainActor in PushService.shared.sync() }
    }
}

extension PushService: UNUserNotificationCenterDelegate {
    /// 앱이 켜져 있을 때 온 알림도 위에 보여줌
    nonisolated func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification,
                                            withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        completionHandler([.banner, .sound])
    }

    /// 알림을 누르면 로비의 📅 주간 랭킹 탭
    nonisolated func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse,
                                            withCompletionHandler completionHandler: @escaping () -> Void) {
        let screen = response.notification.request.content.userInfo["screen"] as? String
        if screen == "weekly" { Task { @MainActor in OnlineService.shared.openWeekly() } }
        completionHandler()
    }
}

/// APNs 기기 토큰을 Firebase에 넘겨줌 (SwiftUI 앱이라 앱 델리게이트를 따로 둠)
final class AppDelegate: NSObject, UIApplicationDelegate {
    /// 알림을 눌러 앱이 처음 켜질 때도 받으려고, 화면이 뜨기 전에 알림 델리게이트를 붙임
    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        PushService.shared.setup()
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        Messaging.messaging().apnsToken = deviceToken
    }
}

/// 🔔 주간 탭의 "일요일 저녁 마감 전 알림" 켜기/끄기 줄
struct PushToggleRow: View {
    @ObservedObject var push = PushService.shared
    let autoAsk: Bool

    var body: some View {
        Button {
            if push.on { push.setOff() } else { Task { await push.requestOn(manual: true) } }
        } label: {
            HStack(spacing: 8) {
                Text(push.on ? "🔔" : "🔕").font(.system(size: 18))
                Text(tr("일요일 저녁 마감 전 알림", "Sunday reminder before it ends", zh: "周日截止前提醒", hi: "रविवार को खत्म होने से पहले याद", es: "Aviso el domingo antes del cierre", fr: "Rappel dimanche avant la fin", ar: "تذكير يوم الأحد قبل الانتهاء", de: "Sonntags-Erinnerung vor Ende", pt: "Lembrete no domingo antes do fim", ru: "Напоминание в воскресенье", ja: "日曜夜の締め切り前のお知らせ", th: "เตือนวันอาทิตย์ก่อนปิด", vi: "Nhắc vào Chủ nhật trước khi kết thúc", id: "Pengingat Minggu sebelum berakhir", tw: "週日截止前提醒"))
                    .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.text)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Text(push.on ? tr("켜짐", "On", zh: "开", hi: "चालू", es: "Sí", fr: "Oui", ar: "تشغيل", de: "An", pt: "Lig.", ru: "Вкл", ja: "オン", th: "เปิด", vi: "Bật", id: "Aktif", tw: "開")
                             : tr("꺼짐", "Off", zh: "关", hi: "बंद", es: "No", fr: "Non", ar: "إيقاف", de: "Aus", pt: "Desl.", ru: "Выкл", ja: "オフ", th: "ปิด", vi: "Tắt", id: "Mati", tw: "關"))
                    .font(.system(size: 13, weight: .black)).foregroundColor(.white)
                    .padding(.horizontal, 12).padding(.vertical, 3)
                    .background(Capsule().fill(push.on ? UiColor.primary : UiColor.text.opacity(0.35)))
            }
            .padding(.horizontal, 12).padding(.vertical, 8)
            .background(RoundedRectangle(cornerRadius: 14).fill(UiColor.primary.opacity(0.08)))
        }
        .buttonStyle(.plain)
        .onAppear { if autoAsk { push.autoAsk() } }
        .onChange(of: autoAsk) { a in if a { push.autoAsk() } }
    }
}
