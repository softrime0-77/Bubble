import Foundation

/// 🕛 서버의 하루·주간 기준(한국 시간 0시, 월요일 0시, 보상은 월요일 0시 5분)을
/// **사용자 폰 시간대**의 시각으로 바꿔 보여 줌. 서버 기준 자체는 그대로 (functions/src dayKey와 같게).
enum LocalClock {
    private static let day: TimeInterval = 86_400
    private static let kstOffset: TimeInterval = 9 * 3600

    /// 지금 한국 날짜(1970-01-01부터 며칠째)
    private static func kstDay(_ now: Date) -> Int {
        Int(((now.timeIntervalSince1970 + kstOffset) / day).rounded(.down))
    }

    /// 다음 하루 시작 (한국 시간 0시)
    static func nextDay(_ now: Date = Date()) -> Date {
        Date(timeIntervalSince1970: Double(kstDay(now) + 1) * day - kstOffset)
    }

    /// 이번 주 시작 (한국 시간 월요일 0시). 1970-01-01은 목요일 → (일 + 3) % 7 == 0 이 월요일
    static func weekStart(_ now: Date = Date()) -> Date {
        let d = kstDay(now)
        let back = ((d + 3) % 7 + 7) % 7
        return Date(timeIntervalSince1970: Double(d - back) * day - kstOffset)
    }

    /// 다음 주간 보상 (한국 시간 월요일 0시 5분)
    static func nextWeeklyReward(_ now: Date = Date()) -> Date {
        weekStart(now).addingTimeInterval(7 * day + 5 * 60)
    }

    /// 앱 언어 로캘 (번체는 zh-TW)
    private static var locale: Locale {
        let code = LangStore.shared.code
        return Locale(identifier: code == .tw ? "zh-TW" : code.rawValue)
    }

    /// 폰 시간대 · 앱 언어로 시각만 ("오전 12:00", "4:00 PM")
    static func time(_ date: Date) -> String {
        let f = DateFormatter()
        f.locale = locale
        f.timeZone = .current
        f.dateStyle = .none
        f.timeStyle = .short
        return f.string(from: date)
    }

    /// 폰 시간대 · 앱 언어로 요일 + 시각 ("월요일 오전 12:05", "Sunday 7:05 AM")
    static func weekdayTime(_ date: Date) -> String {
        let f = DateFormatter()
        f.locale = locale
        f.timeZone = .current
        f.dateFormat = "EEEE"
        return f.string(from: date) + " " + time(date)
    }

    /// 남은 시간 ("3시간 20분", "5분")
    static func left(_ interval: TimeInterval) -> String {
        let mins = max(1, Int((interval / 60).rounded(.up)))
        let h = mins / 60, m = mins % 60
        return h > 0 ? LimitedText.durHM(h, m) : LimitedText.durM(m)
    }
}
