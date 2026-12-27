import BubbleCore
import SwiftUI

// 👥 친구(최대 30명) · 최근 대전 5판 · 온라인 표시 · ⚔️ 대전 요청 · 🎁 친구 선물
// 서버: functions/src/index.ts getSocial · friendRequest · friendRespond · removeFriend · findPlayer ·
//       challengePlayer · declineChallenge · giftFriend (안드로이드 Social.kt와 같은 기능)

/// 서버 social.ts와 같게
enum SocialRules {
    static let maxFriends = 30
    static let giftPoints = 3
    static let challengeWait: TimeInterval = 60
    static let missionAllBonus = 30
    /// 미션 순서 (서버 rewards.ts MISSION_IDS와 같아야 함)
    static let missionIds = ["PLAY3", "WIN2", "RANDOM1", "GIFT3"]

    /// 오늘 나오는 미션 3가지 (4가지 중): (uid+날짜) 글자 코드 합 % 4 번째가 빠짐 — 서버 dailyMissions와 같은 식
    static func dailyMissions(uid: String, day: String) -> [String] {
        let sum = (uid + day).unicodeScalars.reduce(0) { $0 + Int($1.value) }
        let skip = sum % missionIds.count
        return missionIds.enumerated().filter { $0.offset != skip }.map { $0.element }
    }
}

private func num(_ v: Any?) -> Int? { (v as? NSNumber)?.intValue }

/// 친구·최근 상대 한 명 (online: 최근 2분 안에 앱을 켜 둔 사람)
struct SocialPlayer: Identifiable, Equatable {
    var id: String { uid }
    let uid: String
    let name: String
    let score: Int?
    let country: String?
    let online: Bool
    /// 마지막 접속 시각 (ms). 모르면 nil
    var seen: Double? = nil
    var friend = false
    var requested = false
    /// 🎁 오늘 내가 이 친구에게 줬는지 / 이 친구가 나에게 줬는지
    var giftedToday = false
    var giftedMeToday = false

    init?(_ m: [String: Any]) {
        guard let uid = m["uid"] as? String else { return nil }
        self.uid = uid
        name = m["name"] as? String ?? "Player"
        score = num(m["score"])
        country = m["country"] as? String
        online = m["online"] as? Bool ?? false
        if let t = (m["seen"] as? NSNumber)?.doubleValue, t > 0 { seen = t }
        friend = m["friend"] as? Bool ?? false
        requested = m["requested"] as? Bool ?? false
        giftedToday = m["giftedToday"] as? Bool ?? false
        giftedMeToday = m["giftedMeToday"] as? Bool ?? false
    }
}

/// 최근 대전 한 판 (gone: 상대가 탈퇴함)
struct RecentGame: Identifiable, Equatable {
    var id: String { gameId }
    let gameId: String
    let player: SocialPlayer
    let won: Bool
    let gone: Bool
}

struct SocialInfo: Equatable {
    var friends: [SocialPlayer] = []
    var incoming: [SocialPlayer] = []
    var outgoing: Set<String> = []
    var recent: [RecentGame] = []
    /// 🚫 내가 차단한 사람들 (차단 해제용)
    var blocked: [SocialPlayer] = []
    var max = SocialRules.maxFriends
    var giftPoints = SocialRules.giftPoints
    /// 🎁 친구들이 준, 아직 '받기'를 안 누른 선물 (준 사람마다 하나)
    var pendingGifts: [PendingGift] = []
    var pendingTotal: Int { pendingGifts.reduce(0) { $0 + $1.points } }
}

/// 🎁 친구가 준 선물 (받기를 눌러야 점수에 들어감)
struct PendingGift: Identifiable, Equatable {
    var id: String { uid }
    let uid: String
    let name: String
    let points: Int
}

/// ⚔️ 나에게 온 대전 요청 (expiresAt까지 수락할 수 있음)
struct IncomingChallenge: Identifiable, Equatable {
    var id: String { code }
    let code: String
    let fromUid: String
    let fromName: String
    let fromScore: Int?
    let expiresAt: Date

    /// friendRooms 문서에서
    init?(id: String, data x: [String: Any]) {
        guard let host = x["host"] as? String, let created = (x["createdAt"] as? NSNumber)?.doubleValue else { return nil }
        let ttl = (x["ttlMs"] as? NSNumber)?.doubleValue ?? SocialRules.challengeWait * 1000
        code = id
        fromUid = host
        fromName = x["hostName"] as? String ?? "Player"
        fromScore = (x["hostScore"] as? NSNumber)?.intValue
        expiresAt = Date(timeIntervalSince1970: (created + ttl) / 1000)
    }
}

extension OnlineService {
    func refreshSocial() async {
        guard uid != nil, let r = try? await call("getSocial") else { return }
        let players = { (k: String) -> [SocialPlayer] in ((r[k] as? [Any]) ?? []).compactMap { ($0 as? [String: Any]).flatMap(SocialPlayer.init) } }
        let recent: [RecentGame] = ((r["recent"] as? [Any]) ?? []).compactMap { x in
            guard let m = x as? [String: Any], let p = SocialPlayer(m) else { return nil }
            return RecentGame(gameId: m["gameId"] as? String ?? UUID().uuidString, player: p, won: m["won"] as? Bool ?? false, gone: m["gone"] as? Bool ?? false)
        }
        social = SocialInfo(
            friends: players("friends").map { var f = $0; f.friend = true; return f },
            incoming: players("incoming"),
            outgoing: Set(((r["outgoing"] as? [Any]) ?? []).compactMap { $0 as? String }),
            recent: recent,
            blocked: players("blocked"),
            max: num(r["max"]) ?? SocialRules.maxFriends,
            giftPoints: num(r["giftPoints"]) ?? SocialRules.giftPoints,
            pendingGifts: ((r["pendingGifts"] as? [Any]) ?? []).compactMap { x in
                guard let m = x as? [String: Any], let pts = num(m["points"]), pts > 0 else { return nil }
                return PendingGift(uid: m["uid"] as? String ?? UUID().uuidString, name: m["name"] as? String ?? "Player", points: pts)
            }
        )
    }

    /// 🎁 친구들이 준 선물 모두 받기 (팝업 · 친구 창의 받기 버튼)
    func claimGifts() async {
        await socialAction {
            let r = try await call("claimGifts")
            giftPopupClosed = true
            let p = num(r["points"]) ?? 0
            if p <= 0 { return nil }
            return tr("🎁 친구 선물 \(p)점을 받았어요!", "🎁 You got \(p) pts from friends!", zh: "🎁 收到好友礼物 \(p) 分！", hi: "🎁 दोस्तों से \(p) अंक मिले!", es: "🎁 ¡Recibiste \(p) pts de tus amigos!", fr: "🎁 Tes amis t’ont offert \(p) pts !", ar: "🎁 حصلت على \(p) نقطة من أصدقائك!", de: "🎁 Du hast \(p) Pkt von Freunden bekommen!", pt: "🎁 Você ganhou \(p) pts dos amigos!", ru: "🎁 Друзья подарили вам \(p) очк.!", ja: "🎁 友だちから\(p)点を受け取りました！", th: "🎁 ได้ \(p) แต้มจากเพื่อน!", vi: "🎁 Nhận \(p) điểm từ bạn bè!", id: "🎁 Dapat \(p) poin dari teman!", tw: "🎁 收到好友禮物 \(p) 分！")
        }
    }

    /// 친구 일 하나 하고 목록 새로고침. block이 돌려준 문장을 안내로 보여줌
    private func socialAction(_ block: () async throws -> String?) async {
        guard !socialBusy else { return }
        socialBusy = true
        defer { socialBusy = false }
        do {
            if let msg = try await block() { show(msg) }
        } catch {
            show(error.localizedDescription)
        }
        await refreshSocial()
    }

    private func friendsNow(_ name: String) -> String {
        tr("🎉 \(name)님과 친구가 됐어요!", "🎉 You and \(name) are now friends!", zh: "🎉 你和 \(name) 成为好友了！", hi: "🎉 आप और \(name) अब दोस्त हैं!", es: "🎉 ¡Ahora eres amigo de \(name)!", fr: "🎉 Toi et \(name), vous êtes amis !", ar: "🎉 أنت و\(name) صديقان الآن!", de: "🎉 Du und \(name) seid jetzt Freunde!", pt: "🎉 Você e \(name) agora são amigos!", ru: "🎉 Вы с \(name) теперь друзья!", ja: "🎉 \(name)さんと友だちになりました！", th: "🎉 คุณกับ \(name) เป็นเพื่อนกันแล้ว!", vi: "🎉 Bạn và \(name) đã là bạn bè!", id: "🎉 Kamu dan \(name) sekarang berteman!", tw: "🎉 你和 \(name) 成為好友了！")
    }

    func addFriend(_ p: SocialPlayer) async {
        await socialAction {
            let st = try await call("friendRequest", ["uid": p.uid])["status"] as? String ?? "sent"
            search = search?.map { (x: SocialPlayer) -> SocialPlayer in
                guard x.uid == p.uid else { return x }
                var y = x; y.friend = st == "friends"; y.requested = st != "friends"; return y
            }
            return st == "friends" ? friendsNow(p.name)
                : tr("📨 \(p.name)님에게 친구 요청을 보냈어요", "📨 Friend request sent to \(p.name)", zh: "📨 已向 \(p.name) 发送好友请求", hi: "📨 \(p.name) को दोस्ती अनुरोध भेजा", es: "📨 Solicitud enviada a \(p.name)", fr: "📨 Demande d’ami envoyée à \(p.name)", ar: "📨 تم إرسال طلب صداقة إلى \(p.name)", de: "📨 Freundschaftsanfrage an \(p.name) gesendet", pt: "📨 Pedido de amizade enviado para \(p.name)", ru: "📨 Заявка в друзья отправлена: \(p.name)", ja: "📨 \(p.name)さんに友だち申請を送りました", th: "📨 ส่งคำขอเป็นเพื่อนถึง \(p.name) แล้ว", vi: "📨 Đã gửi lời mời kết bạn tới \(p.name)", id: "📨 Permintaan teman terkirim ke \(p.name)", tw: "📨 已向 \(p.name) 發送好友請求")
        }
    }

    func respondFriend(_ p: SocialPlayer, accept: Bool) async {
        await socialAction {
            _ = try await call("friendRespond", ["uid": p.uid, "accept": accept])
            return accept ? friendsNow(p.name) : nil
        }
    }

    func removeFriend(_ p: SocialPlayer) async {
        await socialAction {
            _ = try await call("removeFriend", ["uid": p.uid])
            return nil
        }
    }

    /// 🎁 친구 한 명에게 하루 한 번 점수 +3 (친구에게 적립, 내 점수는 그대로)
    func giftFriend(_ p: SocialPlayer) async {
        await socialAction {
            _ = try await call("giftFriend", ["uid": p.uid])
            let g = SocialRules.giftPoints
            return tr("🎁 \(p.name)님에게 \(g)점을 선물했어요!", "🎁 Gave \(p.name) \(g) pts!", zh: "🎁 已送给 \(p.name) \(g) 分！", hi: "🎁 \(p.name) को \(g) अंक दिए!", es: "🎁 ¡Regalaste \(g) pts a \(p.name)!", fr: "🎁 Tu as offert \(g) pts à \(p.name) !", ar: "🎁 أهديت \(p.name) \(g) نقطة!", de: "🎁 \(p.name) \(g) Pkt geschenkt!", pt: "🎁 Você deu \(g) pts para \(p.name)!", ru: "🎁 Вы подарили \(p.name) \(g) очк.!", ja: "🎁 \(p.name)さんに\(g)点をプレゼントしました！", th: "🎁 ให้ \(p.name) \(g) แต้มแล้ว!", vi: "🎁 Đã tặng \(p.name) \(g) điểm!", id: "🎁 Memberi \(p.name) \(g) poin!", tw: "🎁 已送給 \(p.name) \(g) 分！")
        }
    }

    /// 🎁 오늘 아직 안 준 친구 모두에게
    func giftAllFriends() async {
        await socialAction {
            let r = try await call("giftFriend", ["all": true])
            let n = num(r["gifted"]) ?? 0
            let g = SocialRules.giftPoints
            if n == 0 { return tr("오늘은 모든 친구에게 이미 선물했어요", "You already gifted all your friends today", zh: "今天已经给所有好友送过了", hi: "आज आप सभी दोस्तों को तोहफ़ा दे चुके हैं", es: "Hoy ya regalaste a todos tus amigos", fr: "Tu as déjà fait un cadeau à tous tes amis aujourd’hui", ar: "لقد أهديت كل أصدقائك اليوم", de: "Du hast heute schon allen Freunden etwas geschenkt", pt: "Você já presenteou todos os amigos hoje", ru: "Сегодня вы уже подарили очки всем друзьям", ja: "今日はもう全員にプレゼントしました", th: "วันนี้คุณให้ของขวัญเพื่อนครบทุกคนแล้ว", vi: "Hôm nay bạn đã tặng quà hết bạn bè rồi", id: "Hari ini kamu sudah memberi hadiah ke semua teman", tw: "今天已經給所有好友送過了") }
            return tr("🎁 친구 \(n)명에게 \(g)점씩 선물했어요!", "🎁 Gave \(g) pts to \(n) friends!", zh: "🎁 已给 \(n) 位好友各送 \(g) 分！", hi: "🎁 \(n) दोस्तों को \(g) अंक दिए!", es: "🎁 ¡Regalaste \(g) pts a \(n) amigos!", fr: "🎁 \(g) pts offerts à \(n) amis !", ar: "🎁 أهديت \(g) نقطة إلى \(n) أصدقاء!", de: "🎁 \(g) Pkt an \(n) Freunde verschenkt!", pt: "🎁 \(g) pts dados para \(n) amigos!", ru: "🎁 \(g) очк. подарено \(n) друзьям!", ja: "🎁 友だち\(n)人に\(g)点ずつプレゼントしました！", th: "🎁 ให้ \(g) แต้มแก่เพื่อน \(n) คน!", vi: "🎁 Đã tặng \(g) điểm cho \(n) bạn!", id: "🎁 Memberi \(g) poin ke \(n) teman!", tw: "🎁 已給 \(n) 位好友各送 \(g) 分！")
        }
    }

    func searchPlayer(_ name: String) async {
        let q = String(name.trimmingCharacters(in: .whitespaces).prefix(12))
        guard !q.isEmpty else { return }
        await socialAction {
            let r = try await call("findPlayer", ["name": q])
            search = ((r["players"] as? [Any]) ?? []).compactMap { ($0 as? [String: Any]).flatMap(SocialPlayer.init) }
            return nil
        }
    }

    /// ⚔️ 온라인인 친구·최근 상대에게 대전 요청 → 대전 코드
    func challengePlayer(_ p: SocialPlayer) async throws -> String {
        guard let code = try await call("challengePlayer", ["uid": p.uid, "country": Self.deviceCountry])["code"] as? String else {
            throw ServerError(message: "no code")
        }
        return code
    }

    /// 받은 대전 요청 목록에서 지움 (수락·거절 둘 다)
    func dismissChallenge(_ c: IncomingChallenge) {
        dismissedChallenges.insert(c.code)
        challenges.removeAll { $0.code == c.code }
    }

    func declineChallenge(_ c: IncomingChallenge) {
        dismissChallenge(c)
        Task { _ = try? await call("declineChallenge", ["code": c.code]) }
    }
}

// MARK: - 화면

private let onlineGreen = Color(hex: 0x3CC46B)
private let offlineGray = Color(hex: 0xB9B2C4)

private func onlineText(_ on: Bool) -> String {
    on ? tr("온라인", "Online", zh: "在线", hi: "ऑनलाइन", es: "En línea", fr: "En ligne", ar: "متصل", de: "Online", pt: "Online", ru: "В сети", ja: "オンライン", th: "ออนไลน์", vi: "Online", id: "Online", tw: "線上") : tr("오프라인", "Offline", zh: "离线", hi: "ऑफ़लाइन", es: "Desconectado", fr: "Hors ligne", ar: "غير متصل", de: "Offline", pt: "Offline", ru: "Не в сети", ja: "オフライン", th: "ออฟไลน์", vi: "Offline", id: "Offline", tw: "離線")
}

/// 오프라인 친구 밑에 보이는 "마지막 접속 12.01 21:30 · 6일째 미접속" (휴대폰 시간대, 달력 날짜로 셈)
private func seenText(_ seenMs: Double, now: Date = Date()) -> String {
    let then = Date(timeIntervalSince1970: seenMs / 1000)
    let cal = Calendar.current
    let days = max(0, cal.dateComponents([.day], from: cal.startOfDay(for: then), to: cal.startOfDay(for: now)).day ?? 0)
    let f = DateFormatter()
    f.locale = Locale(identifier: "en_US_POSIX")
    f.dateFormat = cal.component(.year, from: then) == cal.component(.year, from: now) ? "MM.dd HH:mm" : "yyyy.MM.dd"
    let date = f.string(from: then)
    let last = tr("마지막 접속 \(date)", "Last seen \(date)", zh: "最后上线 \(date)", hi: "आख़िरी बार \(date)", es: "Última conexión \(date)", fr: "Dernière connexion \(date)", ar: "آخر ظهور \(date)", de: "Zuletzt online \(date)", pt: "Último acesso \(date)", ru: "Последний вход \(date)", ja: "最終ログイン \(date)", th: "เข้าล่าสุด \(date)", vi: "Truy cập lần cuối \(date)", id: "Terakhir aktif \(date)", tw: "最後上線 \(date)")
    let n = days
    let one = days == 1
    let gap = days == 0
        ? tr("오늘 접속", "On today", zh: "今天上线过", hi: "आज आए थे", es: "Entró hoy", fr: "Venu aujourd’hui", ar: "ظهر اليوم", de: "Heute online", pt: "Entrou hoje", ru: "Заходил(а) сегодня", ja: "今日ログイン", th: "เข้าวันนี้", vi: "Hôm nay có vào", id: "Aktif hari ini", tw: "今天上線過")
        : tr("\(n)일째 미접속", one ? "Away 1 day" : "Away \(n) days", zh: "已 \(n) 天未登录", hi: "\(n) दिन से नहीं आए", es: one ? "1 día sin entrar" : "\(n) días sin entrar", fr: one ? "Absent depuis 1 jour" : "Absent depuis \(n) jours", ar: "غائب منذ \(n) يوم", de: one ? "Seit 1 Tag offline" : "Seit \(n) Tagen offline", pt: one ? "1 dia sem entrar" : "\(n) dias sem entrar", ru: "Не заходил(а) \(n) дн.", ja: "\(n)日間ログインなし", th: "ไม่ได้เข้า \(n) วัน", vi: "\(n) ngày chưa vào", id: "\(n) hari tidak aktif", tw: "已 \(n) 天未登入")
    return "\(last) · \(gap)"
}

private func battleLabel() -> String { tr("⚔️ 대전", "⚔️ Battle", zh: "⚔️ 对战", hi: "⚔️ मुकाबला", es: "⚔️ Retar", fr: "⚔️ Combat", ar: "⚔️ مباراة", de: "⚔️ Duell", pt: "⚔️ Batalha", ru: "⚔️ Бой", ja: "⚔️ 対戦", th: "⚔️ แข่ง", vi: "⚔️ Đấu", id: "⚔️ Tanding", tw: "⚔️ 對戰") }
private func friendPlus() -> String { tr("+친구", "+Friend", zh: "+好友", hi: "+दोस्त", es: "+Amigo", fr: "+Ami", ar: "+صديق", de: "+Freund", pt: "+Amigo", ru: "+Друг", ja: "+友だち", th: "+เพื่อน", vi: "+Bạn", id: "+Teman", tw: "+好友") }
private func sentText() -> String { tr("요청됨", "Sent", zh: "已申请", hi: "भेजा", es: "Enviada", fr: "Envoyé", ar: "أُرسل", de: "Gesendet", pt: "Enviado", ru: "Отправлено", ja: "申請済み", th: "ส่งแล้ว", vi: "Đã gửi", id: "Terkirim", tw: "已申請") }

/// 작은 알약 버튼
private struct Pill: View {
    let text: String
    var enabled = true
    var color: Color = UiColor.accent
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            // 줄 자리가 모자라도 버튼 글씨가 '…'로 잘리지 않게 (닉네임 쪽이 먼저 줄어듦)
            Text(text).font(.system(size: 12, weight: .bold)).lineLimit(1).fixedSize()
                .foregroundColor(enabled ? .white : UiColor.text.opacity(0.45))
                .padding(.horizontal, 10).padding(.vertical, 5)
                .background(Capsule().fill(enabled ? color : UiColor.text.opacity(0.08)))
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}

/// 사람 한 줄: 접속 점 · 국기 · 닉네임 · (부가 글씨 · 점수 · 온라인) · 오른쪽 버튼들
private struct PersonRow<Actions: View>: View {
    let p: SocialPlayer
    var sub: String? = nil
    var subColor: Color = UiColor.text.opacity(0.6)
    /// 오프라인이면 그 밑에 마지막 접속 시각 · 며칠째 미접속 (내 친구 목록)
    var showSeen = false
    @ViewBuilder let actions: () -> Actions

    var body: some View {
        VStack(alignment: .leading, spacing: 1) {
            HStack(spacing: 8) {
                Circle().fill(p.online ? onlineGreen : offlineGray).frame(width: 10, height: 10)
                Text(flag(p.country)).font(.system(size: 15))
                VStack(alignment: .leading, spacing: 1) {
                    Text(OnlineService.shared.shownName(p.uid, p.name)).font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.text).lineLimit(1)
                    Text([sub, p.score.map { "\($0)" + tr("점", " pts", zh: "分", hi: " अंक", es: " pts", fr: " pts", ar: " نقطة", de: " Pkt", pt: " pts", ru: " очк.", ja: "点", th: " แต้ม", vi: " điểm", id: " poin", tw: "分") }, onlineText(p.online)].compactMap { $0 }.joined(separator: " · "))
                        .font(.system(size: 11)).foregroundColor(sub != nil ? subColor : UiColor.text.opacity(0.6)).lineLimit(1)
                }
                Spacer(minLength: 4)
                HStack(spacing: 6) { actions() }.fixedSize().layoutPriority(1)
            }
            // 마지막 접속은 버튼 아래 줄로 빼서 가로 전체를 씀 (버튼 옆에 두면 잘림). 닉네임 줄 시작에 맞춰 들여쓰기
            if showSeen, !p.online, let seen = p.seen {
                Text(seenText(seen)).font(.system(size: 10)).foregroundColor(UiColor.text.opacity(0.5)).lineLimit(2)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.leading, 46)
            }
        }
        .padding(.vertical, 4)
    }
}

/// 로비 카드: 최근 대전 5판 (+ 친구 목록 버튼)
struct SocialCard: View {
    @ObservedObject var online = OnlineService.shared
    let onChallenge: (SocialPlayer) -> Void
    @State private var showFriends = false

    var body: some View {
        let social = online.social
        card {
            HStack {
                Text(tr("⚔️ 최근 대전", "⚔️ Recent battles", zh: "⚔️ 最近对战", hi: "⚔️ हाल के मुकाबले", es: "⚔️ Partidas recientes", fr: "⚔️ Combats récents", ar: "⚔️ المباريات الأخيرة", de: "⚔️ Letzte Duelle", pt: "⚔️ Batalhas recentes", ru: "⚔️ Последние бои", ja: "⚔️ 最近の対戦", th: "⚔️ การแข่งล่าสุด", vi: "⚔️ Trận gần đây", id: "⚔️ Laga terbaru", tw: "⚔️ 最近對戰"))
                    .font(.system(size: 17, weight: .bold)).foregroundColor(UiColor.text)
                Spacer()
                let onlineFriends = social?.friends.filter { $0.online }.count ?? 0
                let req = social?.incoming.count ?? 0
                Button {
                    showFriends = true
                    Task { await online.refreshSocial() }
                } label: {
                    Text("👥 " + tr("친구", "Friends", zh: "好友", hi: "दोस्त", es: "Amigos", fr: "Amis", ar: "الأصدقاء", de: "Freunde", pt: "Amigos", ru: "Друзья", ja: "友だち", th: "เพื่อน", vi: "Bạn bè", id: "Teman", tw: "好友")
                         + " \(social?.friends.count ?? 0)/\(social?.max ?? SocialRules.maxFriends)"
                         + (onlineFriends > 0 ? "  🟢\(onlineFriends)" : ""))
                        .font(.system(size: 13, weight: .bold)).foregroundColor(.white)
                        .padding(.horizontal, 12).padding(.vertical, 6)
                        .background(Capsule().fill(UiColor.primary))
                        .overlay(alignment: .topTrailing) {
                            if req > 0 {
                                Text("\(req)").font(.system(size: 11, weight: .black)).foregroundColor(.white)
                                    .padding(.horizontal, 6).padding(.vertical, 1)
                                    .background(Capsule().fill(UiColor.danger)).offset(x: 6, y: -6)
                            } else if social?.friends.contains(where: { !$0.giftedToday }) == true {
                                Text("🎁").font(.system(size: 13)).offset(x: 6, y: -8)
                            }
                        }
                }
            }
            if let social {
                if social.recent.isEmpty {
                    Text(tr("아직 대전 기록이 없어요. 랜덤 매칭이나 친구 대전을 해 보세요!", "No battles yet. Try a random match or a friend battle!",
                            zh: "还没有对战记录。试试随机匹配或好友对战吧！", hi: "अभी कोई मुकाबला नहीं। रैंडम मैच या दोस्त से मुकाबला आज़माएँ!", es: "Aún no hay partidas. ¡Prueba una partida aleatoria!", fr: "Aucun combat pour l’instant. Essaie un match aléatoire ou un combat entre amis !", ar: "لا مباريات بعد. جرّب مباراة عشوائية أو مباراة صديق!", de: "Noch keine Duelle. Probier ein Zufallsmatch oder ein Freundesduell!", pt: "Nenhuma batalha ainda. Tente uma partida aleatória ou com amigo!", ru: "Боёв пока нет. Попробуйте случайный матч или бой с другом!", ja: "まだ対戦記録がありません。ランダムマッチや友だち対戦をしてみよう！", th: "ยังไม่มีการแข่ง ลองจับคู่สุ่มหรือแข่งกับเพื่อนสิ!", vi: "Chưa có trận nào. Thử trận ngẫu nhiên hoặc đấu bạn bè nhé!", id: "Belum ada laga. Coba laga acak atau tanding teman!", tw: "還沒有對戰記錄。試試隨機配對或好友對戰吧！"))
                        .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6)).frame(maxWidth: .infinity, alignment: .leading)
                }
                ForEach(social.recent) { g in
                    let p = g.player
                    PersonRow(p: p,
                              sub: g.won ? tr("🏆 승", "🏆 Won", zh: "🏆 胜", hi: "🏆 जीते", es: "🏆 Ganó", fr: "🏆 Gagné", ar: "🏆 فوز", de: "🏆 Gewonnen", pt: "🏆 Venceu", ru: "🏆 Победа", ja: "🏆 勝ち", th: "🏆 ชนะ", vi: "🏆 Thắng", id: "🏆 Menang", tw: "🏆 勝") : tr("💔 패", "💔 Lost", zh: "💔 负", hi: "💔 हारे", es: "💔 Perdió", fr: "💔 Perdu", ar: "💔 خسارة", de: "💔 Verloren", pt: "💔 Perdeu", ru: "💔 Поражение", ja: "💔 負け", th: "💔 แพ้", vi: "💔 Thua", id: "💔 Kalah", tw: "💔 負"),
                              subColor: g.won ? UiColor.accent : UiColor.danger) {
                        let blocked = online.blockedIds.contains(p.uid)
                        if !g.gone && !p.friend && !blocked {
                            let requested = p.requested || social.outgoing.contains(p.uid)
                            Pill(text: requested ? sentText() : friendPlus(), enabled: !requested && !online.socialBusy, color: UiColor.primary) {
                                Task { await online.addFriend(p) }
                            }
                        }
                        if !blocked {
                            Pill(text: battleLabel(), enabled: p.online && !g.gone) { onChallenge(p) }
                        }
                        if !g.gone {
                            PlayerActionsMenu(uid: p.uid, name: p.name, gameId: g.gameId)
                        }
                    }
                }
            } else {
                Text(tr("불러오는 중…", "Loading…", zh: "加载中…", hi: "लोड हो रहा है…", es: "Cargando…", fr: "Chargement…", ar: "جارٍ التحميل…", de: "Lädt…", pt: "Carregando…", ru: "Загрузка…", ja: "読み込み中…", th: "กำลังโหลด…", vi: "Đang tải…", id: "Memuat…", tw: "載入中…"))
                    .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6)).frame(maxWidth: .infinity, alignment: .leading)
            }
            Text(tr("🟢 온라인인 상대에게 1:1 대전을 신청할 수 있어요 · 승리 +\(Shop.friendWinPoints) · 패배 -\(Shop.friendLosePoints) (같은 상대와 하루 \(Shop.friendRatedPerDay)판까지)",
                    "🟢 Challenge online players to a 1:1 · Win +\(Shop.friendWinPoints) · Lose -\(Shop.friendLosePoints) (\(Shop.friendRatedPerDay) scored games per person per day)",
                    zh: "🟢 可向在线玩家发起 1:1 对战 · 胜 +\(Shop.friendWinPoints) · 负 -\(Shop.friendLosePoints)（同一对手每天 \(Shop.friendRatedPerDay) 局计分）",
                    hi: "🟢 ऑनलाइन खिलाड़ियों को 1:1 की चुनौती दें · जीत +\(Shop.friendWinPoints) · हार -\(Shop.friendLosePoints) (हर व्यक्ति के साथ दिन में \(Shop.friendRatedPerDay) अंकों वाले गेम)", es: "🟢 Reta a jugadores en línea 1:1 · Gana +\(Shop.friendWinPoints) · Pierde -\(Shop.friendLosePoints) (\(Shop.friendRatedPerDay) partidas con puntos por persona al día)", fr: "🟢 Défie les joueurs en ligne en 1:1 · Victoire +\(Shop.friendWinPoints) · Défaite -\(Shop.friendLosePoints) (\(Shop.friendRatedPerDay) parties notées par personne et par jour)", ar: "🟢 تحدَّ اللاعبين المتصلين 1:1 · فوز +\(Shop.friendWinPoints) · خسارة -\(Shop.friendLosePoints) (\(Shop.friendRatedPerDay) مباريات بنقاط مع كل شخص يوميًا)", de: "🟢 Fordere Online-Spieler 1:1 heraus · Sieg +\(Shop.friendWinPoints) · Niederlage -\(Shop.friendLosePoints) (\(Shop.friendRatedPerDay) gewertete Partien pro Person und Tag)", pt: "🟢 Desafie jogadores online 1:1 · Vitória +\(Shop.friendWinPoints) · Derrota -\(Shop.friendLosePoints) (\(Shop.friendRatedPerDay) partidas valendo pontos por pessoa por dia)", ru: "🟢 Вызывайте игроков онлайн на бой 1:1 · Победа +\(Shop.friendWinPoints) · Поражение -\(Shop.friendLosePoints) (\(Shop.friendRatedPerDay) игр на очки с каждым в день)", ja: "🟢 オンラインの相手に1対1を申し込めます · 勝ち +\(Shop.friendWinPoints) · 負け -\(Shop.friendLosePoints)（同じ相手とは1日\(Shop.friendRatedPerDay)戦まで）", th: "🟢 ท้าผู้เล่นออนไลน์แบบ 1:1 · ชนะ +\(Shop.friendWinPoints) · แพ้ -\(Shop.friendLosePoints) (นับแต้ม \(Shop.friendRatedPerDay) เกมต่อคนต่อวัน)", vi: "🟢 Thách đấu 1:1 người đang online · Thắng +\(Shop.friendWinPoints) · Thua -\(Shop.friendLosePoints) (\(Shop.friendRatedPerDay) trận tính điểm mỗi người mỗi ngày)", id: "🟢 Tantang pemain online 1:1 · Menang +\(Shop.friendWinPoints) · Kalah -\(Shop.friendLosePoints) (\(Shop.friendRatedPerDay) laga berpoin per orang per hari)", tw: "🟢 可向線上玩家發起 1:1 對戰 · 勝 +\(Shop.friendWinPoints) · 負 -\(Shop.friendLosePoints)（同一對手每天 \(Shop.friendRatedPerDay) 局計分）"))
                .font(.system(size: 11)).foregroundColor(UiColor.text.opacity(0.55)).frame(maxWidth: .infinity, alignment: .leading)
        }
        .sheet(isPresented: $showFriends, onDismiss: { online.search = nil }) {
            FriendsSheet(onChallenge: { p in showFriends = false; onChallenge(p) }, onClose: { showFriends = false })
        }
    }
}

/// 👥 친구 창: 닉네임으로 찾기 · 받은 친구 요청 · 친구 목록(온라인 먼저) · 🎁 선물
struct FriendsSheet: View {
    @ObservedObject var online = OnlineService.shared
    let onChallenge: (SocialPlayer) -> Void
    let onClose: () -> Void
    @State private var query = ""
    @State private var removing: SocialPlayer? = nil

    var body: some View {
        let social = online.social
        let friends = social?.friends ?? []
        let pts = social?.giftPoints ?? SocialRules.giftPoints
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Text("👥 " + tr("친구", "Friends", zh: "好友", hi: "दोस्त", es: "Amigos", fr: "Amis", ar: "الأصدقاء", de: "Freunde", pt: "Amigos", ru: "Друзья", ja: "友だち", th: "เพื่อน", vi: "Bạn bè", id: "Teman", tw: "好友") + " \(friends.count)/\(social?.max ?? SocialRules.maxFriends)")
                        .font(.system(size: 20, weight: .black)).foregroundColor(UiColor.text)
                    Spacer()
                    Button("✕", action: onClose).font(.system(size: 18)).foregroundColor(UiColor.text)
                }

                // 🎁 친구가 준 선물 받기 + 선물 팝업 켜기/끄기
                if let gifts = social?.pendingGifts, !gifts.isEmpty {
                    HStack {
                        Text(tr("🎁 친구 선물 \(gifts.count)개 · +\(social?.pendingTotal ?? 0)점", "🎁 \(gifts.count) friend gifts · +\(social?.pendingTotal ?? 0) pts",
                                zh: "🎁 好友礼物 \(gifts.count) 个 · +\(social?.pendingTotal ?? 0) 分", hi: "🎁 \(gifts.count) दोस्तों के तोहफ़े · +\(social?.pendingTotal ?? 0) अंक", es: "🎁 \(gifts.count) regalos · +\(social?.pendingTotal ?? 0) pts", fr: "🎁 \(gifts.count) cadeaux d’amis · +\(social?.pendingTotal ?? 0) pts", ar: "🎁 \(gifts.count) هدايا من الأصدقاء · +\(social?.pendingTotal ?? 0) نقطة", de: "🎁 \(gifts.count) Geschenke von Freunden · +\(social?.pendingTotal ?? 0) Pkt", pt: "🎁 \(gifts.count) presentes de amigos · +\(social?.pendingTotal ?? 0) pts", ru: "🎁 Подарков от друзей: \(gifts.count) · +\(social?.pendingTotal ?? 0) очк.", ja: "🎁 友だちのプレゼント \(gifts.count)件 · +\(social?.pendingTotal ?? 0)点", th: "🎁 ของขวัญจากเพื่อน \(gifts.count) รายการ · +\(social?.pendingTotal ?? 0) แต้ม", vi: "🎁 \(gifts.count) quà từ bạn bè · +\(social?.pendingTotal ?? 0) điểm", id: "🎁 \(gifts.count) hadiah teman · +\(social?.pendingTotal ?? 0) poin", tw: "🎁 好友禮物 \(gifts.count) 個 · +\(social?.pendingTotal ?? 0) 分"))
                            .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.accent)
                        Spacer()
                        Pill(text: tr("받기", "Claim", zh: "领取", hi: "लें", es: "Recibir", fr: "Prendre", ar: "استلم", de: "Holen", pt: "Pegar", ru: "Забрать", ja: "受け取る", th: "รับ", vi: "Nhận", id: "Ambil", tw: "領取"), enabled: !online.socialBusy, color: Color(red: 0.9, green: 0.6, blue: 0.1)) {
                            Task { await online.claimGifts() }
                        }
                    }
                }
                Toggle(isOn: $online.giftPopupOn) {
                    Text(tr("🎁 선물 받으면 팝업 띄우기", "🎁 Show a popup for friend gifts", zh: "🎁 收到礼物时弹窗提醒", hi: "🎁 दोस्तों के तोहफ़ों के लिए पॉपअप दिखाएँ", es: "🎁 Avisar con ventana al recibir regalos", fr: "🎁 Afficher une fenêtre pour les cadeaux d’amis", ar: "🎁 إظهار نافذة لهدايا الأصدقاء", de: "🎁 Popup für Geschenke von Freunden anzeigen", pt: "🎁 Mostrar janela para presentes de amigos", ru: "🎁 Показывать окно о подарках друзей", ja: "🎁 プレゼントが届いたらポップアップ", th: "🎁 แสดงป๊อปอัปเมื่อได้ของขวัญจากเพื่อน", vi: "🎁 Hiện popup khi có quà từ bạn bè", id: "🎁 Tampilkan popup hadiah teman", tw: "🎁 收到禮物時彈窗提醒"))
                        .font(.system(size: 13)).foregroundColor(UiColor.text)
                }

                // 닉네임으로 찾기
                HStack {
                    TextField(tr("닉네임으로 찾기", "Find by nickname", zh: "按昵称查找", hi: "निकनेम से खोजें", es: "Buscar por apodo", fr: "Chercher par pseudo", ar: "ابحث بالاسم المستعار", de: "Nach Spitzname suchen", pt: "Buscar por apelido", ru: "Найти по нику", ja: "ニックネームで探す", th: "ค้นหาด้วยชื่อเล่น", vi: "Tìm theo biệt danh", id: "Cari lewat nama panggilan", tw: "按暱稱查找"), text: $query)
                        .textFieldStyle(.roundedBorder)
                        .submitLabel(.search)
                        .onSubmit { Task { await online.searchPlayer(query) } }
                        .onChange(of: query) { q in if q.count > 12 { query = String(q.prefix(12)) } }
                    Pill(text: "🔍", enabled: !query.trimmingCharacters(in: .whitespaces).isEmpty && !online.socialBusy) {
                        Task { await online.searchPlayer(query) }
                    }
                }
                if let found = online.search {
                    if found.isEmpty {
                        Text(tr("그 닉네임은 없어요 (정확히 입력해 주세요)", "No one with that nickname (type it exactly)", zh: "没有这个昵称（请准确输入）", hi: "इस निकनेम का कोई नहीं (पूरा सही लिखें)", es: "Nadie con ese apodo (escríbelo exacto)", fr: "Personne avec ce pseudo (écris-le exactement)", ar: "لا أحد بهذا الاسم المستعار (اكتبه بدقة)", de: "Niemand mit diesem Spitznamen (genau eintippen)", pt: "Ninguém com esse apelido (digite exatamente)", ru: "Нет никого с таким ником (введите точно)", ja: "そのニックネームはいません（正確に入力してください）", th: "ไม่มีใครใช้ชื่อเล่นนี้ (พิมพ์ให้ตรงทุกตัว)", vi: "Không có ai với biệt danh đó (gõ chính xác)", id: "Tak ada yang memakai nama itu (ketik persis)", tw: "沒有這個暱稱（請準確輸入）"))
                            .font(.system(size: 12)).foregroundColor(UiColor.danger)
                    }
                    ForEach(found) { p in
                        PersonRow(p: p) {
                            if p.friend {
                                Text(tr("친구", "Friend", zh: "好友", hi: "दोस्त", es: "Amigo", fr: "Ami", ar: "صديق", de: "Freund", pt: "Amigo", ru: "Друг", ja: "友だち", th: "เพื่อน", vi: "Bạn bè", id: "Teman", tw: "好友")).font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.accent)
                            } else if p.requested {
                                Pill(text: sentText(), enabled: false) {}
                            } else {
                                Pill(text: friendPlus(), enabled: !online.socialBusy, color: UiColor.primary) { Task { await online.addFriend(p) } }
                            }
                            PlayerActionsMenu(uid: p.uid, name: p.name)
                        }
                    }
                }

                // 받은 친구 요청
                if let incoming = social?.incoming, !incoming.isEmpty {
                    Text(tr("📨 받은 친구 요청", "📨 Friend requests", zh: "📨 好友请求", hi: "📨 दोस्ती अनुरोध", es: "📨 Solicitudes", fr: "📨 Demandes d’ami", ar: "📨 طلبات الصداقة", de: "📨 Freundschaftsanfragen", pt: "📨 Pedidos de amizade", ru: "📨 Заявки в друзья", ja: "📨 友だち申請", th: "📨 คำขอเป็นเพื่อน", vi: "📨 Lời mời kết bạn", id: "📨 Permintaan teman", tw: "📨 好友請求"))
                        .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text).padding(.top, 6)
                    ForEach(incoming) { p in
                        PersonRow(p: p) {
                            Pill(text: tr("수락", "Accept", zh: "接受", hi: "स्वीकार करें", es: "Aceptar", fr: "Accepter", ar: "قبول", de: "Annehmen", pt: "Aceitar", ru: "Принять", ja: "承認", th: "ยอมรับ", vi: "Chấp nhận", id: "Terima", tw: "接受"), enabled: !online.socialBusy, color: onlineGreen) {
                                Task { await online.respondFriend(p, accept: true) }
                            }
                            Pill(text: tr("거절", "Decline", zh: "拒绝", hi: "ठुकराएँ", es: "Rechazar", fr: "Refuser", ar: "رفض", de: "Ablehnen", pt: "Recusar", ru: "Отклонить", ja: "拒否", th: "ปฏิเสธ", vi: "Từ chối", id: "Tolak", tw: "拒絕"), enabled: !online.socialBusy, color: offlineGray) {
                                Task { await online.respondFriend(p, accept: false) }
                            }
                            PlayerActionsMenu(uid: p.uid, name: p.name)
                        }
                    }
                }

                // 친구 목록 (서버가 온라인 먼저 정렬)
                Text(tr("내 친구", "My friends", zh: "我的好友", hi: "मेरे दोस्त", es: "Mis amigos", fr: "Mes amis", ar: "أصدقائي", de: "Meine Freunde", pt: "Meus amigos", ru: "Мои друзья", ja: "友だち一覧", th: "เพื่อนของฉัน", vi: "Bạn bè của tôi", id: "Temanku", tw: "我的好友") + "  🟢 \(friends.filter { $0.online }.count)")
                    .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text).padding(.top, 6)
                if !friends.isEmpty {
                    // 🎁 하루 한 번 친구에게 점수 선물
                    let left = friends.filter { !$0.giftedToday }.count
                    HStack {
                        Text(tr("🎁 하루 한 번 친구에게 +\(pts)점 (친구에게 적립)", "🎁 Once a day, give each friend +\(pts) pts (goes to them)",
                                zh: "🎁 每天可给每位好友 +\(pts) 分（加给好友）", hi: "🎁 दिन में एक बार हर दोस्त को +\(pts) अंक दें (उन्हें मिलते हैं)", es: "🎁 Una vez al día, regala +\(pts) pts a cada amigo", fr: "🎁 Une fois par jour, offre +\(pts) pts à chaque ami (ça va chez lui)", ar: "🎁 مرة يوميًا، أهدِ كل صديق +\(pts) نقطة (تذهب إليه)", de: "🎁 Einmal am Tag jedem Freund +\(pts) Pkt schenken (gehen an ihn)", pt: "🎁 Uma vez por dia, dê +\(pts) pts para cada amigo (vai para ele)", ru: "🎁 Раз в день дарите каждому другу +\(pts) очк. (они уходят ему)", ja: "🎁 1日1回、友だちに+\(pts)点（友だちに加算）", th: "🎁 วันละครั้ง ให้เพื่อนแต่ละคน +\(pts) แต้ม (เข้าที่เพื่อน)", vi: "🎁 Mỗi ngày một lần, tặng mỗi bạn +\(pts) điểm (vào tài khoản của họ)", id: "🎁 Sekali sehari, beri tiap teman +\(pts) poin (masuk ke mereka)", tw: "🎁 每天可給每位好友 +\(pts) 分（加給好友）"))
                            .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.75))
                        Spacer()
                        Pill(text: tr("모두 주기 (\(left))", "Gift all (\(left))", zh: "全部赠送 (\(left))", hi: "सबको दें (\(left))", es: "Regalar a todos (\(left))", fr: "Tout offrir (\(left))", ar: "أهدِ الجميع (\(left))", de: "Allen schenken (\(left))", pt: "Dar para todos (\(left))", ru: "Подарить всем (\(left))", ja: "全員に (\(left))", th: "ให้ทั้งหมด (\(left))", vi: "Tặng tất cả (\(left))", id: "Beri semua (\(left))", tw: "全部贈送 (\(left))"),
                             enabled: left > 0 && !online.socialBusy, color: Color(hex: 0xE59A1A)) {
                            Task { await online.giftAllFriends() }
                        }
                    }
                } else {
                    Text(tr("아직 친구가 없어요. 최근 대전 상대에게 +친구를 누르거나 닉네임으로 찾아보세요",
                            "No friends yet. Tap +Friend on a recent opponent or search by nickname",
                            zh: "还没有好友。在最近对手旁点 +好友，或按昵称查找", hi: "अभी कोई दोस्त नहीं। हाल के विरोधी पर +दोस्त दबाएँ या निकनेम से खोजें", es: "Aún no tienes amigos. Toca +Amigo en un rival reciente o busca por apodo",
                            fr: "Pas encore d’amis. Touche +Ami sur un adversaire récent ou cherche par pseudo", ar: "لا أصدقاء بعد. اضغط +صديق على خصم حديث أو ابحث بالاسم المستعار", de: "Noch keine Freunde. Tippe bei einem letzten Gegner auf +Freund oder suche nach Spitznamen", pt: "Nenhum amigo ainda. Toque em +Amigo num rival recente ou busque por apelido", ru: "Друзей пока нет. Нажмите +Друг у недавнего соперника или найдите по нику", ja: "まだ友だちがいません。最近の対戦相手の +友だち か、ニックネーム検索で追加しよう", th: "ยังไม่มีเพื่อน แตะ +เพื่อน ที่คู่แข่งล่าสุดหรือค้นหาด้วยชื่อเล่น", vi: "Chưa có bạn nào. Nhấn +Bạn ở đối thủ gần đây hoặc tìm theo biệt danh", id: "Belum punya teman. Ketuk +Teman di lawan terbaru atau cari lewat nama panggilan", tw: "還沒有好友。在最近對手旁點 +好友，或按暱稱查找"))
                        .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6))
                }
                ForEach(friends) { p in
                    PersonRow(p: p,
                              sub: p.giftedMeToday ? tr("💝 나에게 +\(pts)", "💝 gave you +\(pts)", zh: "💝 送你 +\(pts)", hi: "💝 ने आपको +\(pts) दिए", es: "💝 te dio +\(pts)", fr: "💝 t’a offert +\(pts)", ar: "💝 أهداك +\(pts)", de: "💝 hat dir +\(pts) geschenkt", pt: "💝 te deu +\(pts)", ru: "💝 подарил вам +\(pts)", ja: "💝 自分に+\(pts)", th: "💝 ให้คุณ +\(pts)", vi: "💝 tặng bạn +\(pts)", id: "💝 memberimu +\(pts)", tw: "💝 送你 +\(pts)") : nil,
                              subColor: UiColor.primaryDark, showSeen: true) {
                        Pill(text: p.giftedToday ? "🎁 ✓" : "🎁 +\(pts)", enabled: !p.giftedToday && !online.socialBusy, color: Color(hex: 0xE59A1A)) {
                            Task { await online.giftFriend(p) }
                        }
                        Pill(text: battleLabel(), enabled: p.online) { onChallenge(p) }
                        PlayerActionsMenu(uid: p.uid, name: p.name, extra: {
                            Button(role: .destructive) { removing = p } label: {
                                Label(tr("친구 끊기", "Remove friend", zh: "删除好友", hi: "दोस्त हटाएँ", es: "Eliminar amigo", fr: "Retirer l’ami", ar: "إزالة الصديق", de: "Freund entfernen", pt: "Remover amigo", ru: "Удалить из друзей", ja: "友だち解除", th: "ลบเพื่อน", vi: "Hủy kết bạn", id: "Hapus teman", tw: "刪除好友"), systemImage: "person.badge.minus")
                            }
                        })
                    }
                }
                // 🚫 차단한 사람 (해제 가능)
                if let blocked = social?.blocked, !blocked.isEmpty {
                    Text(tr("🚫 차단한 플레이어", "🚫 Blocked players", zh: "🚫 已屏蔽的玩家", hi: "🚫 ब्लॉक किए खिलाड़ी", es: "🚫 Jugadores bloqueados", fr: "🚫 Joueurs bloqués",
                            ar: "🚫 اللاعبون المحظورون", de: "🚫 Blockierte Spieler", pt: "🚫 Jogadores bloqueados", ru: "🚫 Заблокированные", ja: "🚫 ブロックしたプレイヤー", th: "🚫 ผู้เล่นที่บล็อก", vi: "🚫 Người chơi đã chặn", id: "🚫 Pemain diblokir", tw: "🚫 已封鎖的玩家"))
                        .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text).padding(.top, 6)
                    ForEach(blocked) { p in
                        HStack {
                            Text(p.name).font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.text.opacity(0.7)).lineLimit(1)
                            Spacer()
                            Pill(text: tr("차단 해제", "Unblock", zh: "解除屏蔽", hi: "अनब्लॉक", es: "Desbloquear", fr: "Débloquer", ar: "إلغاء الحظر", de: "Aufheben", pt: "Desbloquear", ru: "Разблокировать", ja: "解除", th: "ปลดบล็อก", vi: "Bỏ chặn", id: "Buka blokir", tw: "解除封鎖"),
                                 enabled: !online.socialBusy, color: offlineGray) {
                                Task { await online.unblockPlayer(uid: p.uid) }
                            }
                        }
                        .padding(.vertical, 4)
                    }
                }
                Text(tr("친구는 \(SocialRules.maxFriends)명까지 · 🟢 온라인 친구에게만 대전을 신청할 수 있어요 (앱을 켜 둔 친구)",
                        "Up to \(SocialRules.maxFriends) friends · You can only challenge 🟢 online friends (app open)",
                        zh: "最多 \(SocialRules.maxFriends) 位好友 · 只能向 🟢 在线好友发起对战", hi: "अधिकतम \(SocialRules.maxFriends) दोस्त · सिर्फ़ 🟢 ऑनलाइन दोस्तों (ऐप खुला हो) को चुनौती दे सकते हैं", es: "Hasta \(SocialRules.maxFriends) amigos · Solo puedes retar a amigos 🟢 en línea",
                        fr: "Jusqu’à \(SocialRules.maxFriends) amis · Tu ne peux défier que les amis 🟢 en ligne (app ouverte)", ar: "حتى \(SocialRules.maxFriends) أصدقاء · يمكنك تحدي 🟢 الأصدقاء المتصلين فقط (التطبيق مفتوح)", de: "Bis zu \(SocialRules.maxFriends) Freunde · Herausfordern kannst du nur 🟢 Online-Freunde (App offen)", pt: "Até \(SocialRules.maxFriends) amigos · Só dá para desafiar amigos 🟢 online (app aberto)", ru: "До \(SocialRules.maxFriends) друзей · Вызывать можно только 🟢 друзей в сети (приложение открыто)", ja: "友だちは\(SocialRules.maxFriends)人まで · 🟢 オンラインの友だちにだけ対戦を申し込めます", th: "เพื่อนได้สูงสุด \(SocialRules.maxFriends) คน · ท้าได้เฉพาะเพื่อนที่ 🟢 ออนไลน์ (เปิดแอปอยู่)", vi: "Tối đa \(SocialRules.maxFriends) bạn · Chỉ thách đấu được bạn 🟢 đang online (đang mở app)", id: "Maks \(SocialRules.maxFriends) teman · Hanya bisa menantang teman yang 🟢 online (aplikasi terbuka)", tw: "最多 \(SocialRules.maxFriends) 位好友 · 只能向 🟢 線上好友發起對戰"))
                    .font(.system(size: 11)).foregroundColor(UiColor.text.opacity(0.55)).padding(.top, 6)
                if let i = online.info {
                    Text(i).font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent)
                }
            }
            .padding(18)
        }
        .alert(tr("친구를 끊을까요?", "Remove friend?", zh: "删除好友？", hi: "दोस्त हटाएँ?", es: "¿Eliminar amigo?", fr: "Retirer cet ami ?", ar: "إزالة الصديق؟", de: "Freund entfernen?", pt: "Remover amigo?", ru: "Удалить из друзей?", ja: "友だちを解除しますか？", th: "ลบเพื่อนไหม?", vi: "Hủy kết bạn?", id: "Hapus teman?", tw: "刪除好友？"),
               isPresented: Binding(get: { removing != nil }, set: { if !$0 { removing = nil } })) {
            Button(tr("끊기", "Remove", zh: "删除", hi: "हटाएँ", es: "Eliminar", fr: "Retirer", ar: "إزالة", de: "Entfernen", pt: "Remover", ru: "Удалить", ja: "解除", th: "ลบ", vi: "Hủy", id: "Hapus", tw: "刪除"), role: .destructive) {
                if let p = removing { Task { await online.removeFriend(p) } }
                removing = nil
            }
            Button(t("취소"), role: .cancel) { removing = nil }
        } message: {
            Text(removing.map { p in tr("\(p.name)님을 친구 목록에서 지워요", "\(p.name) will be removed from your friends", zh: "将 \(p.name) 从好友中删除", hi: "\(p.name) आपके दोस्तों से हट जाएँगे", es: "\(p.name) se eliminará de tus amigos", fr: "\(p.name) sera retiré de tes amis", ar: "ستتم إزالة \(p.name) من أصدقائك", de: "\(p.name) wird aus deinen Freunden entfernt", pt: "\(p.name) será removido dos seus amigos", ru: "\(p.name) будет удалён из друзей", ja: "\(p.name)さんを友だちから外します", th: "\(p.name) จะถูกลบออกจากเพื่อน", vi: "\(p.name) sẽ bị xóa khỏi bạn bè", id: "\(p.name) akan dihapus dari temanmu", tw: "將 \(p.name) 從好友中刪除") } ?? "")
        }
    }
}

/// 🎁 친구가 포인트를 줬어요 팝업 (여러 명이 줬어도 하나로 모아서)
struct GiftPopup: View {
    let gifts: [PendingGift]
    let busy: Bool
    let onClaim: () -> Void
    let onClose: () -> Void
    let onTurnOff: () -> Void

    var body: some View {
        let total = gifts.reduce(0) { $0 + $1.points }
        let first = gifts.first?.name ?? "Player"
        let who = gifts.count == 1
            ? tr("\(first)님이", first, zh: first, hi: first, es: first, fr: first, ar: first, de: first, pt: first, ru: first, ja: "\(first)さんが", th: first, vi: first, id: first)
            : tr("\(first)님 외 \(gifts.count - 1)명이", "\(first) and \(gifts.count - 1) more", zh: "\(first) 等 \(gifts.count) 人", hi: "\(first) और \(gifts.count - 1) अन्य", es: "\(first) y \(gifts.count - 1) más", fr: "\(first) et \(gifts.count - 1) autres", ar: "\(first) و\(gifts.count - 1) آخرون", de: "\(first) und \(gifts.count - 1) weitere", pt: "\(first) e mais \(gifts.count - 1)", ru: "\(first) и ещё \(gifts.count - 1)", ja: "\(first)さんほか\(gifts.count - 1)人が", th: "\(first) และอีก \(gifts.count - 1) คน", vi: "\(first) và \(gifts.count - 1) người khác", id: "\(first) dan \(gifts.count - 1) lainnya", tw: "\(first) 等 \(gifts.count) 人")
        ZStack {
            Color.black.opacity(0.35).ignoresSafeArea().onTapGesture(perform: onClose)
            VStack(spacing: 10) {
                Text("🎁").font(.system(size: 44))
                Text(tr("친구가 포인트를 줬어요!", "Friends sent you points!", zh: "好友送你积分了！", hi: "दोस्तों ने आपको अंक भेजे!", es: "¡Tus amigos te enviaron puntos!", fr: "Tes amis t’ont envoyé des points !", ar: "أرسل لك أصدقاؤك نقاطًا!", de: "Freunde haben dir Punkte geschickt!", pt: "Seus amigos mandaram pontos!", ru: "Друзья прислали вам очки!", ja: "友だちがポイントをくれました！", th: "เพื่อนส่งแต้มมาให้!", vi: "Bạn bè gửi điểm cho bạn!", id: "Teman mengirimimu poin!", tw: "好友送你積分了！"))
                    .font(.system(size: 22, weight: .black)).foregroundColor(UiColor.text)
                Text(tr("\(who) +\(total)점을 줬어요\n어서 받으러 가요!", "\(who) sent you +\(total) pts.\nGo grab them!",
                        zh: "\(who) 送了你 +\(total) 分\n快去领取吧！", hi: "\(who) ने आपको +\(total) अंक भेजे।\nजाकर ले लीजिए!", es: "\(who) te enviaron +\(total) pts.\n¡Ve a recogerlos!", fr: "\(who) t’a envoyé +\(total) pts.\nVa les récupérer !", ar: "أرسل لك \(who) +\(total) نقطة.\nاذهب واستلمها!", de: "\(who) hat dir +\(total) Pkt geschickt.\nHol sie dir!", pt: "\(who) te mandou +\(total) pts.\nVai lá pegar!", ru: "\(who) прислал вам +\(total) очк.\nЗаберите их!", ja: "\(who)+\(total)点をくれました\nさっそく受け取ろう！", th: "\(who) ส่ง +\(total) แต้มให้คุณ\nไปรับเลย!", vi: "\(who) đã gửi bạn +\(total) điểm.\nNhận ngay nào!", id: "\(who) mengirimimu +\(total) poin.\nAyo ambil!", tw: "\(who) 送了你 +\(total) 分\n快去領取吧！"))
                    .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                HStack(spacing: 12) {
                    Button(action: onClose) {
                        Text(tr("나중에", "Later", zh: "稍后", hi: "बाद में", es: "Luego", fr: "Plus tard", ar: "لاحقًا", de: "Später", pt: "Depois", ru: "Позже", ja: "あとで", th: "ไว้ทีหลัง", vi: "Để sau", id: "Nanti", tw: "稍後")).font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text)
                            .padding(.horizontal, 22).padding(.vertical, 10).overlay(Capsule().stroke(UiColor.text.opacity(0.4)))
                    }
                    Button(action: onClaim) {
                        Text(tr("받기", "Claim", zh: "领取", hi: "लें", es: "Recibir", fr: "Prendre", ar: "استلم", de: "Holen", pt: "Pegar", ru: "Забрать", ja: "受け取る", th: "รับ", vi: "Nhận", id: "Ambil", tw: "領取")).font(.system(size: 15, weight: .black)).foregroundColor(.white)
                            .padding(.horizontal, 26).padding(.vertical, 10).background(Capsule().fill(UiColor.accent))
                    }
                    .disabled(busy)
                }
                .padding(.top, 4)
                Button(action: onTurnOff) {
                    Text(tr("팝업 그만 보기 (친구 창에서 다시 켤 수 있어요)", "Don't show this popup (turn it back on in Friends)",
                            zh: "不再弹出（可在好友列表重新开启）", hi: "यह पॉपअप न दिखाएँ (दोस्त में फिर से चालू करें)", es: "No mostrar más (actívalo en Amigos)", fr: "Ne plus afficher cette fenêtre (réactivable dans Amis)", ar: "لا تُظهر هذه النافذة (أعد تشغيلها من الأصدقاء)", de: "Dieses Popup nicht mehr zeigen (unter Freunde wieder einschalten)", pt: "Não mostrar esta janela (reative em Amigos)", ru: "Больше не показывать (включить снова в «Друзьях»)", ja: "ポップアップを表示しない（友だち画面で戻せます）", th: "ไม่ต้องแสดงป๊อปอัปนี้ (เปิดใหม่ได้ที่เพื่อน)", vi: "Không hiện popup này (bật lại trong Bạn bè)", id: "Jangan tampilkan popup ini (nyalakan lagi di Teman)", tw: "不再彈出（可在好友列表重新開啟）"))
                        .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6))
                }
            }
            .padding(22)
            .background(RoundedRectangle(cornerRadius: 24).fill(.white))
            .padding(28)
        }
    }
}

/// ⚔️ 받은 대전 요청 팝업 (남은 시간이 지나면 저절로 사라짐)
struct ChallengePopup: View {
    let c: IncomingChallenge
    let onAccept: () -> Void
    let onDecline: () -> Void

    var body: some View {
        TimelineView(.periodic(from: .now, by: 0.5)) { tl in
            let left = max(0, Int(c.expiresAt.timeIntervalSince(tl.date).rounded(.up)))
            if left > 0 {
                ZStack {
                    Color.black.opacity(0.35).ignoresSafeArea()
                    VStack(spacing: 10) {
                        Text(tr("⚔️ 대전 요청!", "⚔️ Battle request!", zh: "⚔️ 对战请求！", hi: "⚔️ मुकाबला अनुरोध!", es: "⚔️ ¡Desafío!", fr: "⚔️ Demande de combat !", ar: "⚔️ طلب مباراة!", de: "⚔️ Duellanfrage!", pt: "⚔️ Pedido de batalha!", ru: "⚔️ Вызов на бой!", ja: "⚔️ 対戦の申し込み！", th: "⚔️ คำท้าแข่ง!", vi: "⚔️ Lời thách đấu!", id: "⚔️ Tantangan tanding!", tw: "⚔️ 對戰請求！"))
                            .font(.system(size: 22, weight: .black)).foregroundColor(UiColor.text)
                        Text(tr("\(c.fromName)님이 1:1 대전을 신청했어요", "\(c.fromName) wants a 1:1 battle", zh: "\(c.fromName) 向你发起 1:1 对战", hi: "\(c.fromName) 1:1 मुकाबला चाहते हैं", es: "\(c.fromName) te reta a un 1:1", fr: "\(c.fromName) veut un combat 1:1", ar: "\(c.fromName) يريد مباراة 1:1", de: "\(c.fromName) will ein 1:1-Duell", pt: "\(c.fromName) quer uma batalha 1:1", ru: "\(c.fromName) вызывает вас на бой 1:1", ja: "\(c.fromName)さんが1対1の対戦を申し込みました", th: "\(c.fromName) อยากแข่ง 1:1", vi: "\(c.fromName) muốn đấu 1:1", id: "\(c.fromName) ingin tanding 1:1", tw: "\(c.fromName) 向你發起 1:1 對戰"))
                            .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                        if let s = c.fromScore { RankBadge(score: s) }
                        Text("⏱ \(left)" + tr("초", "s", zh: "秒", hi: "से", es: "s", fr: " s", ar: "ث", de: " s", pt: " s", ru: " с", ja: "秒", th: "วิ", vi: "s", id: "dtk", tw: "秒"))
                            .font(.system(size: 18, weight: .black)).foregroundColor(left <= 10 ? UiColor.danger : UiColor.accent)
                        Text(tr("승리 +\(Shop.friendWinPoints) · 패배 -\(Shop.friendLosePoints)", "Win +\(Shop.friendWinPoints) · Lose -\(Shop.friendLosePoints)", zh: "胜 +\(Shop.friendWinPoints) · 负 -\(Shop.friendLosePoints)", hi: "जीत +\(Shop.friendWinPoints) · हार -\(Shop.friendLosePoints)", es: "Gana +\(Shop.friendWinPoints) · Pierde -\(Shop.friendLosePoints)", fr: "Victoire +\(Shop.friendWinPoints) · Défaite -\(Shop.friendLosePoints)", ar: "فوز +\(Shop.friendWinPoints) · خسارة -\(Shop.friendLosePoints)", de: "Sieg +\(Shop.friendWinPoints) · Niederlage -\(Shop.friendLosePoints)", pt: "Vitória +\(Shop.friendWinPoints) · Derrota -\(Shop.friendLosePoints)", ru: "Победа +\(Shop.friendWinPoints) · Поражение -\(Shop.friendLosePoints)", ja: "勝ち +\(Shop.friendWinPoints) · 負け -\(Shop.friendLosePoints)", th: "ชนะ +\(Shop.friendWinPoints) · แพ้ -\(Shop.friendLosePoints)", vi: "Thắng +\(Shop.friendWinPoints) · Thua -\(Shop.friendLosePoints)", id: "Menang +\(Shop.friendWinPoints) · Kalah -\(Shop.friendLosePoints)", tw: "勝 +\(Shop.friendWinPoints) · 負 -\(Shop.friendLosePoints)"))
                            .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6))
                        HStack(spacing: 12) {
                            Button(action: onDecline) {
                                Text(tr("거절", "Decline", zh: "拒绝", hi: "ठुकराएँ", es: "Rechazar", fr: "Refuser", ar: "رفض", de: "Ablehnen", pt: "Recusar", ru: "Отклонить", ja: "断る", th: "ปฏิเสธ", vi: "Từ chối", id: "Tolak", tw: "拒絕")).font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text)
                                    .padding(.horizontal, 22).padding(.vertical, 10).overlay(Capsule().stroke(UiColor.text.opacity(0.4)))
                            }
                            Button(action: onAccept) {
                                Text(tr("수락", "Accept", zh: "接受", hi: "स्वीकार करें", es: "Aceptar", fr: "Accepter", ar: "قبول", de: "Annehmen", pt: "Aceitar", ru: "Принять", ja: "受ける", th: "ยอมรับ", vi: "Chấp nhận", id: "Terima", tw: "接受")).font(.system(size: 15, weight: .black)).foregroundColor(.white)
                                    .padding(.horizontal, 26).padding(.vertical, 10).background(Capsule().fill(UiColor.accent))
                            }
                        }
                        .padding(.top, 4)
                    }
                    .padding(22)
                    .background(RoundedRectangle(cornerRadius: 24).fill(.white))
                    .padding(28)
                }
                .onAppear { Music.shared.sfx(.match) }
            }
        }
    }
}

/// ⚔️ 대전 요청을 보내고 상대의 수락을 기다리는 화면
struct ChallengeWaitView: View {
    let target: String
    let startedAt: Date
    let onCancel: () -> Void

    var body: some View {
        TimelineView(.periodic(from: .now, by: 1)) { tl in
            let sec = Int(tl.date.timeIntervalSince(startedAt))
            let left = max(0, Int(SocialRules.challengeWait) - sec)
            let swing = sin(tl.date.timeIntervalSinceReferenceDate * 2 * .pi / 1.3)
            VStack(spacing: 14) {
                Spacer()
                HStack {
                    Critter(side: .cat).frame(width: 96, height: 96).offset(x: swing * 10)
                    Text("⚔️").font(.system(size: 34))
                    Critter(side: .hamster).frame(width: 96, height: 96).offset(x: -swing * 10)
                }
                Text(tr("\(target)님에게 대전을 신청했어요", "Battle request sent to \(target)", zh: "已向 \(target) 发起对战", hi: "\(target) को मुकाबला अनुरोध भेजा", es: "Desafío enviado a \(target)", fr: "Demande de combat envoyée à \(target)", ar: "تم إرسال طلب مباراة إلى \(target)", de: "Duellanfrage an \(target) gesendet", pt: "Pedido de batalha enviado para \(target)", ru: "Вызов отправлен: \(target)", ja: "\(target)さんに対戦を申し込みました", th: "ส่งคำท้าถึง \(target) แล้ว", vi: "Đã gửi lời thách đấu tới \(target)", id: "Tantangan terkirim ke \(target)", tw: "已向 \(target) 發起對戰"))
                    .font(.system(size: 20, weight: .bold)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                ProgressView()
                Text(tr("수락을 기다리는 중", "Waiting for them to accept", zh: "等待对方接受", hi: "उनके स्वीकार करने का इंतज़ार", es: "Esperando respuesta", fr: "En attente de son accord", ar: "بانتظار قبوله", de: "Warte auf Zusage", pt: "Esperando ele aceitar", ru: "Ждём, пока примет", ja: "返事を待っています", th: "รอให้เขาตอบรับ", vi: "Đang chờ họ chấp nhận", id: "Menunggu dia menerima", tw: "等待對方接受")
                     + String(repeating: ".", count: max(0, sec) % 4) + "  \(left)" + tr("초", "s", zh: "秒", hi: "से", es: "s", fr: " s", ar: "ث", de: " s", pt: " s", ru: " с", ja: "秒", th: "วิ", vi: "s", id: "dtk", tw: "秒"))
                    .foregroundColor(UiColor.text.opacity(0.75))
                Text(tr("승리 +\(Shop.friendWinPoints)점 · 패배 -\(Shop.friendLosePoints)점", "Win +\(Shop.friendWinPoints) · Lose -\(Shop.friendLosePoints)", zh: "胜 +\(Shop.friendWinPoints) · 负 -\(Shop.friendLosePoints)", hi: "जीत +\(Shop.friendWinPoints) · हार -\(Shop.friendLosePoints)", es: "Gana +\(Shop.friendWinPoints) · Pierde -\(Shop.friendLosePoints)", fr: "Victoire +\(Shop.friendWinPoints) · Défaite -\(Shop.friendLosePoints)", ar: "فوز +\(Shop.friendWinPoints) · خسارة -\(Shop.friendLosePoints)", de: "Sieg +\(Shop.friendWinPoints) · Niederlage -\(Shop.friendLosePoints)", pt: "Vitória +\(Shop.friendWinPoints) · Derrota -\(Shop.friendLosePoints)", ru: "Победа +\(Shop.friendWinPoints) · Поражение -\(Shop.friendLosePoints)", ja: "勝ち +\(Shop.friendWinPoints) · 負け -\(Shop.friendLosePoints)", th: "ชนะ +\(Shop.friendWinPoints) · แพ้ -\(Shop.friendLosePoints)", vi: "Thắng +\(Shop.friendWinPoints) · Thua -\(Shop.friendLosePoints)", id: "Menang +\(Shop.friendWinPoints) · Kalah -\(Shop.friendLosePoints)", tw: "勝 +\(Shop.friendWinPoints) · 負 -\(Shop.friendLosePoints)"))
                    .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent)
                Button(t("취소"), action: onCancel)
                    .foregroundColor(UiColor.text)
                    .padding(.horizontal, 22).padding(.vertical, 10)
                    .overlay(Capsule().stroke(UiColor.text.opacity(0.4)))
                    .padding(.top, 18)
                Spacer()
            }
            .padding(24)
        }
    }
}

/// 🟢 관리자: 접속자 수를 누르면 지금 접속 중인 사람 + 최근 24시간 안에 다녀간 사람
struct AdminOnlineSheet: View {
    let onClose: () -> Void
    @State private var now: [SocialPlayer] = []
    @State private var recent: [SocialPlayer] = []
    @State private var loading = true
    @State private var failed = false

    private func load() async {
        loading = true
        let r = await OnlineService.shared.adminOnline()
        failed = r == nil
        if let r { now = r.online; recent = r.recent }
        loading = false
    }

    var body: some View {
        NavigationView {
            Form {
                if failed { Text("목록을 불러오지 못했어요. 새로고침을 눌러 주세요").foregroundColor(UiColor.danger) }
                Section(header: Text(loading ? "불러오는 중…" : "지금 접속 중 \(now.count)명")) {
                    ForEach(now) { p in PersonRow(p: p) { EmptyView() } }
                }
                Section(header: Text("최근 24시간 안에 다녀감 \(recent.count)명"),
                        footer: Text("로그인하고 앱을 화면에 켜 둔 사람만 접속 중으로 세요. 로그인 전에 튜토리얼만 하는 사람은 안 나와요. (최근 100명 정도까지)")) {
                    ForEach(recent) { p in PersonRow(p: p, showSeen: true) { EmptyView() } }
                }
            }
            .navigationTitle("🟢 접속자")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("닫기") { onClose() } }
                ToolbarItem(placement: .primaryAction) { Button("새로고침") { Task { await load() } }.disabled(loading) }
            }
        }
        .task { await load() }
    }
}
