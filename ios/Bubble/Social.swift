import BubbleCore
import SwiftUI

// 👥 친구(최대 30명) · 최근 대전 5판 · 온라인 표시 · ⚔️ 대전 요청 · 🎁 친구 선물
// 서버: functions/src/index.ts getSocial · friendRequest · friendRespond · removeFriend · findPlayer ·
//       challengePlayer · declineChallenge · giftFriend (안드로이드 Social.kt와 같은 기능)

/// 서버 social.ts와 같게
enum SocialRules {
    static let maxFriends = 30
    static let giftPoints = 10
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
            return tr("🎁 친구 선물 \(p)점을 받았어요!", "🎁 You got \(p) pts from friends!", zh: "🎁 收到好友礼物 \(p) 分！", es: "🎁 ¡Recibiste \(p) pts de tus amigos!", ja: "🎁 友だちから\(p)点を受け取りました！")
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
        tr("🎉 \(name)님과 친구가 됐어요!", "🎉 You and \(name) are now friends!", zh: "🎉 你和 \(name) 成为好友了！", es: "🎉 ¡Ahora eres amigo de \(name)!", ja: "🎉 \(name)さんと友だちになりました！")
    }

    func addFriend(_ p: SocialPlayer) async {
        await socialAction {
            let st = try await call("friendRequest", ["uid": p.uid])["status"] as? String ?? "sent"
            search = search?.map { (x: SocialPlayer) -> SocialPlayer in
                guard x.uid == p.uid else { return x }
                var y = x; y.friend = st == "friends"; y.requested = st != "friends"; return y
            }
            return st == "friends" ? friendsNow(p.name)
                : tr("📨 \(p.name)님에게 친구 요청을 보냈어요", "📨 Friend request sent to \(p.name)", zh: "📨 已向 \(p.name) 发送好友请求", es: "📨 Solicitud enviada a \(p.name)", ja: "📨 \(p.name)さんに友だち申請を送りました")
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

    /// 🎁 친구 한 명에게 하루 한 번 점수 +10 (친구에게 적립, 내 점수는 그대로)
    func giftFriend(_ p: SocialPlayer) async {
        await socialAction {
            _ = try await call("giftFriend", ["uid": p.uid])
            let g = SocialRules.giftPoints
            return tr("🎁 \(p.name)님에게 \(g)점을 선물했어요!", "🎁 Gave \(p.name) \(g) pts!", zh: "🎁 已送给 \(p.name) \(g) 分！", es: "🎁 ¡Regalaste \(g) pts a \(p.name)!", ja: "🎁 \(p.name)さんに\(g)点をプレゼントしました！")
        }
    }

    /// 🎁 오늘 아직 안 준 친구 모두에게
    func giftAllFriends() async {
        await socialAction {
            let r = try await call("giftFriend", ["all": true])
            let n = num(r["gifted"]) ?? 0
            let g = SocialRules.giftPoints
            if n == 0 { return tr("오늘은 모든 친구에게 이미 선물했어요", "You already gifted all your friends today", zh: "今天已经给所有好友送过了", es: "Hoy ya regalaste a todos tus amigos", ja: "今日はもう全員にプレゼントしました") }
            return tr("🎁 친구 \(n)명에게 \(g)점씩 선물했어요!", "🎁 Gave \(g) pts to \(n) friends!", zh: "🎁 已给 \(n) 位好友各送 \(g) 分！", es: "🎁 ¡Regalaste \(g) pts a \(n) amigos!", ja: "🎁 友だち\(n)人に\(g)点ずつプレゼントしました！")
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
    on ? tr("온라인", "Online", zh: "在线", es: "En línea", ja: "オンライン") : tr("오프라인", "Offline", zh: "离线", es: "Desconectado", ja: "オフライン")
}

private func battleLabel() -> String { tr("⚔️ 대전", "⚔️ Battle", zh: "⚔️ 对战", es: "⚔️ Retar", ja: "⚔️ 対戦") }
private func friendPlus() -> String { tr("+친구", "+Friend", zh: "+好友", es: "+Amigo", ja: "+友だち") }
private func sentText() -> String { tr("요청됨", "Sent", zh: "已申请", es: "Enviada", ja: "申請済み") }

/// 작은 알약 버튼
private struct Pill: View {
    let text: String
    var enabled = true
    var color: Color = UiColor.accent
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(text).font(.system(size: 12, weight: .bold)).lineLimit(1)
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
    @ViewBuilder let actions: () -> Actions

    var body: some View {
        HStack(spacing: 8) {
            Circle().fill(p.online ? onlineGreen : offlineGray).frame(width: 10, height: 10)
            Text(flag(p.country)).font(.system(size: 15))
            VStack(alignment: .leading, spacing: 1) {
                Text(OnlineService.shared.shownName(p.uid, p.name)).font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.text).lineLimit(1)
                Text([sub, p.score.map { "\($0)" + tr("점", " pts", zh: "分", ja: "点") }, onlineText(p.online)].compactMap { $0 }.joined(separator: " · "))
                    .font(.system(size: 11)).foregroundColor(sub != nil ? subColor : UiColor.text.opacity(0.6)).lineLimit(1)
            }
            Spacer(minLength: 4)
            HStack(spacing: 6) { actions() }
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
                Text(tr("⚔️ 최근 대전", "⚔️ Recent battles", zh: "⚔️ 最近对战", es: "⚔️ Partidas recientes", ja: "⚔️ 最近の対戦"))
                    .font(.system(size: 17, weight: .bold)).foregroundColor(UiColor.text)
                Spacer()
                let onlineFriends = social?.friends.filter { $0.online }.count ?? 0
                let req = social?.incoming.count ?? 0
                Button {
                    showFriends = true
                    Task { await online.refreshSocial() }
                } label: {
                    Text("👥 " + tr("친구", "Friends", zh: "好友", es: "Amigos", ja: "友だち")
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
                            zh: "还没有对战记录。试试随机匹配或好友对战吧！", es: "Aún no hay partidas. ¡Prueba una partida aleatoria!", ja: "まだ対戦記録がありません。ランダムマッチや友だち対戦をしてみよう！"))
                        .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6)).frame(maxWidth: .infinity, alignment: .leading)
                }
                ForEach(social.recent) { g in
                    let p = g.player
                    PersonRow(p: p,
                              sub: g.won ? tr("🏆 승", "🏆 Won", zh: "🏆 胜", es: "🏆 Ganó", ja: "🏆 勝ち") : tr("💔 패", "💔 Lost", zh: "💔 负", es: "💔 Perdió", ja: "💔 負け"),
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
                Text(tr("불러오는 중…", "Loading…", zh: "加载中…", es: "Cargando…", ja: "読み込み中…"))
                    .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6)).frame(maxWidth: .infinity, alignment: .leading)
            }
            Text(tr("🟢 온라인인 상대에게 1:1 대전을 신청할 수 있어요 · 승리 +\(Shop.friendWinPoints) · 패배 -\(Shop.friendLosePoints) (같은 상대와 하루 \(Shop.friendRatedPerDay)판까지)",
                    "🟢 Challenge online players to a 1:1 · Win +\(Shop.friendWinPoints) · Lose -\(Shop.friendLosePoints) (\(Shop.friendRatedPerDay) scored games per person per day)",
                    zh: "🟢 可向在线玩家发起 1:1 对战 · 胜 +\(Shop.friendWinPoints) · 负 -\(Shop.friendLosePoints)（同一对手每天 \(Shop.friendRatedPerDay) 局计分）",
                    ja: "🟢 オンラインの相手に1対1を申し込めます · 勝ち +\(Shop.friendWinPoints) · 負け -\(Shop.friendLosePoints)（同じ相手とは1日\(Shop.friendRatedPerDay)戦まで）"))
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
                    Text("👥 " + tr("친구", "Friends", zh: "好友", es: "Amigos", ja: "友だち") + " \(friends.count)/\(social?.max ?? SocialRules.maxFriends)")
                        .font(.system(size: 20, weight: .black)).foregroundColor(UiColor.text)
                    Spacer()
                    Button("✕", action: onClose).font(.system(size: 18)).foregroundColor(UiColor.text)
                }

                // 🎁 친구가 준 선물 받기 + 선물 팝업 켜기/끄기
                if let gifts = social?.pendingGifts, !gifts.isEmpty {
                    HStack {
                        Text(tr("🎁 친구 선물 \(gifts.count)개 · +\(social?.pendingTotal ?? 0)점", "🎁 \(gifts.count) friend gifts · +\(social?.pendingTotal ?? 0) pts",
                                zh: "🎁 好友礼物 \(gifts.count) 个 · +\(social?.pendingTotal ?? 0) 分", es: "🎁 \(gifts.count) regalos · +\(social?.pendingTotal ?? 0) pts", ja: "🎁 友だちのプレゼント \(gifts.count)件 · +\(social?.pendingTotal ?? 0)点"))
                            .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.accent)
                        Spacer()
                        Pill(text: tr("받기", "Claim", zh: "领取", es: "Recibir", ja: "受け取る"), enabled: !online.socialBusy, color: Color(red: 0.9, green: 0.6, blue: 0.1)) {
                            Task { await online.claimGifts() }
                        }
                    }
                }
                Toggle(isOn: $online.giftPopupOn) {
                    Text(tr("🎁 선물 받으면 팝업 띄우기", "🎁 Show a popup for friend gifts", zh: "🎁 收到礼物时弹窗提醒", es: "🎁 Avisar con ventana al recibir regalos", ja: "🎁 プレゼントが届いたらポップアップ"))
                        .font(.system(size: 13)).foregroundColor(UiColor.text)
                }

                // 닉네임으로 찾기
                HStack {
                    TextField(tr("닉네임으로 찾기", "Find by nickname", zh: "按昵称查找", es: "Buscar por apodo", ja: "ニックネームで探す"), text: $query)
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
                        Text(tr("그 닉네임은 없어요 (정확히 입력해 주세요)", "No one with that nickname (type it exactly)", zh: "没有这个昵称（请准确输入）", es: "Nadie con ese apodo (escríbelo exacto)", ja: "そのニックネームはいません（正確に入力してください）"))
                            .font(.system(size: 12)).foregroundColor(UiColor.danger)
                    }
                    ForEach(found) { p in
                        PersonRow(p: p) {
                            if p.friend {
                                Text(tr("친구", "Friend", zh: "好友", es: "Amigo", ja: "友だち")).font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.accent)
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
                    Text(tr("📨 받은 친구 요청", "📨 Friend requests", zh: "📨 好友请求", es: "📨 Solicitudes", ja: "📨 友だち申請"))
                        .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text).padding(.top, 6)
                    ForEach(incoming) { p in
                        PersonRow(p: p) {
                            Pill(text: tr("수락", "Accept", zh: "接受", es: "Aceptar", ja: "承認"), enabled: !online.socialBusy, color: onlineGreen) {
                                Task { await online.respondFriend(p, accept: true) }
                            }
                            Pill(text: tr("거절", "Decline", zh: "拒绝", es: "Rechazar", ja: "拒否"), enabled: !online.socialBusy, color: offlineGray) {
                                Task { await online.respondFriend(p, accept: false) }
                            }
                            PlayerActionsMenu(uid: p.uid, name: p.name)
                        }
                    }
                }

                // 친구 목록 (서버가 온라인 먼저 정렬)
                Text(tr("내 친구", "My friends", zh: "我的好友", es: "Mis amigos", ja: "友だち一覧") + "  🟢 \(friends.filter { $0.online }.count)")
                    .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text).padding(.top, 6)
                if !friends.isEmpty {
                    // 🎁 하루 한 번 친구에게 점수 선물
                    let left = friends.filter { !$0.giftedToday }.count
                    HStack {
                        Text(tr("🎁 하루 한 번 친구에게 +\(pts)점 (친구에게 적립)", "🎁 Once a day, give each friend +\(pts) pts (goes to them)",
                                zh: "🎁 每天可给每位好友 +\(pts) 分（加给好友）", es: "🎁 Una vez al día, regala +\(pts) pts a cada amigo", ja: "🎁 1日1回、友だちに+\(pts)点（友だちに加算）"))
                            .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.75))
                        Spacer()
                        Pill(text: tr("모두 주기 (\(left))", "Gift all (\(left))", zh: "全部赠送 (\(left))", es: "Regalar a todos (\(left))", ja: "全員に (\(left))"),
                             enabled: left > 0 && !online.socialBusy, color: Color(hex: 0xE59A1A)) {
                            Task { await online.giftAllFriends() }
                        }
                    }
                } else {
                    Text(tr("아직 친구가 없어요. 최근 대전 상대에게 +친구를 누르거나 닉네임으로 찾아보세요",
                            "No friends yet. Tap +Friend on a recent opponent or search by nickname",
                            zh: "还没有好友。在最近对手旁点 +好友，或按昵称查找", es: "Aún no tienes amigos. Toca +Amigo en un rival reciente o busca por apodo",
                            ja: "まだ友だちがいません。最近の対戦相手の +友だち か、ニックネーム検索で追加しよう"))
                        .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6))
                }
                ForEach(friends) { p in
                    PersonRow(p: p,
                              sub: p.giftedMeToday ? tr("💝 나에게 +\(pts)", "💝 gave you +\(pts)", zh: "💝 送你 +\(pts)", es: "💝 te dio +\(pts)", ja: "💝 自分に+\(pts)") : nil,
                              subColor: UiColor.primaryDark) {
                        Pill(text: p.giftedToday ? "🎁 ✓" : "🎁 +\(pts)", enabled: !p.giftedToday && !online.socialBusy, color: Color(hex: 0xE59A1A)) {
                            Task { await online.giftFriend(p) }
                        }
                        Pill(text: battleLabel(), enabled: p.online) { onChallenge(p) }
                        PlayerActionsMenu(uid: p.uid, name: p.name, extra: {
                            Button(role: .destructive) { removing = p } label: {
                                Label(tr("친구 끊기", "Remove friend", zh: "删除好友", es: "Eliminar amigo", ja: "友だち解除"), systemImage: "person.badge.minus")
                            }
                        })
                    }
                }
                // 🚫 차단한 사람 (해제 가능)
                if let blocked = social?.blocked, !blocked.isEmpty {
                    Text(tr("🚫 차단한 플레이어", "🚫 Blocked players", zh: "🚫 已屏蔽的玩家", es: "🚫 Jugadores bloqueados", fr: "🚫 Joueurs bloqués",
                            de: "🚫 Blockierte Spieler", pt: "🚫 Jogadores bloqueados", ru: "🚫 Заблокированные", ja: "🚫 ブロックしたプレイヤー"))
                        .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text).padding(.top, 6)
                    ForEach(blocked) { p in
                        HStack {
                            Text(p.name).font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.text.opacity(0.7)).lineLimit(1)
                            Spacer()
                            Pill(text: tr("차단 해제", "Unblock", zh: "解除屏蔽", es: "Desbloquear", fr: "Débloquer", de: "Aufheben", pt: "Desbloquear", ru: "Разблокировать", ja: "解除"),
                                 enabled: !online.socialBusy, color: offlineGray) {
                                Task { await online.unblockPlayer(uid: p.uid) }
                            }
                        }
                        .padding(.vertical, 4)
                    }
                }
                Text(tr("친구는 \(SocialRules.maxFriends)명까지 · 🟢 온라인 친구에게만 대전을 신청할 수 있어요 (앱을 켜 둔 친구)",
                        "Up to \(SocialRules.maxFriends) friends · You can only challenge 🟢 online friends (app open)",
                        zh: "最多 \(SocialRules.maxFriends) 位好友 · 只能向 🟢 在线好友发起对战", es: "Hasta \(SocialRules.maxFriends) amigos · Solo puedes retar a amigos 🟢 en línea",
                        ja: "友だちは\(SocialRules.maxFriends)人まで · 🟢 オンラインの友だちにだけ対戦を申し込めます"))
                    .font(.system(size: 11)).foregroundColor(UiColor.text.opacity(0.55)).padding(.top, 6)
                if let i = online.info {
                    Text(i).font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent)
                }
            }
            .padding(18)
        }
        .alert(tr("친구를 끊을까요?", "Remove friend?", zh: "删除好友？", es: "¿Eliminar amigo?", ja: "友だちを解除しますか？"),
               isPresented: Binding(get: { removing != nil }, set: { if !$0 { removing = nil } })) {
            Button(tr("끊기", "Remove", zh: "删除", es: "Eliminar", ja: "解除"), role: .destructive) {
                if let p = removing { Task { await online.removeFriend(p) } }
                removing = nil
            }
            Button(t("취소"), role: .cancel) { removing = nil }
        } message: {
            Text(removing.map { p in tr("\(p.name)님을 친구 목록에서 지워요", "\(p.name) will be removed from your friends", zh: "将 \(p.name) 从好友中删除", es: "\(p.name) se eliminará de tus amigos", ja: "\(p.name)さんを友だちから外します") } ?? "")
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
            ? tr("\(first)님이", first, zh: first, es: first, ja: "\(first)さんが")
            : tr("\(first)님 외 \(gifts.count - 1)명이", "\(first) and \(gifts.count - 1) more", zh: "\(first) 等 \(gifts.count) 人", es: "\(first) y \(gifts.count - 1) más", ja: "\(first)さんほか\(gifts.count - 1)人が")
        ZStack {
            Color.black.opacity(0.35).ignoresSafeArea().onTapGesture(perform: onClose)
            VStack(spacing: 10) {
                Text("🎁").font(.system(size: 44))
                Text(tr("친구가 포인트를 줬어요!", "Friends sent you points!", zh: "好友送你积分了！", es: "¡Tus amigos te enviaron puntos!", ja: "友だちがポイントをくれました！"))
                    .font(.system(size: 22, weight: .black)).foregroundColor(UiColor.text)
                Text(tr("\(who) +\(total)점을 줬어요\n어서 받으러 가요!", "\(who) sent you +\(total) pts.\nGo grab them!",
                        zh: "\(who) 送了你 +\(total) 分\n快去领取吧！", es: "\(who) te enviaron +\(total) pts.\n¡Ve a recogerlos!", ja: "\(who)+\(total)点をくれました\nさっそく受け取ろう！"))
                    .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                HStack(spacing: 12) {
                    Button(action: onClose) {
                        Text(tr("나중에", "Later", zh: "稍后", es: "Luego", ja: "あとで")).font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text)
                            .padding(.horizontal, 22).padding(.vertical, 10).overlay(Capsule().stroke(UiColor.text.opacity(0.4)))
                    }
                    Button(action: onClaim) {
                        Text(tr("받기", "Claim", zh: "领取", es: "Recibir", ja: "受け取る")).font(.system(size: 15, weight: .black)).foregroundColor(.white)
                            .padding(.horizontal, 26).padding(.vertical, 10).background(Capsule().fill(UiColor.accent))
                    }
                    .disabled(busy)
                }
                .padding(.top, 4)
                Button(action: onTurnOff) {
                    Text(tr("팝업 그만 보기 (친구 창에서 다시 켤 수 있어요)", "Don't show this popup (turn it back on in Friends)",
                            zh: "不再弹出（可在好友列表重新开启）", es: "No mostrar más (actívalo en Amigos)", ja: "ポップアップを表示しない（友だち画面で戻せます）"))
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
                        Text(tr("⚔️ 대전 요청!", "⚔️ Battle request!", zh: "⚔️ 对战请求！", es: "⚔️ ¡Desafío!", ja: "⚔️ 対戦の申し込み！"))
                            .font(.system(size: 22, weight: .black)).foregroundColor(UiColor.text)
                        Text(tr("\(c.fromName)님이 1:1 대전을 신청했어요", "\(c.fromName) wants a 1:1 battle", zh: "\(c.fromName) 向你发起 1:1 对战", es: "\(c.fromName) te reta a un 1:1", ja: "\(c.fromName)さんが1対1の対戦を申し込みました"))
                            .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                        if let s = c.fromScore { RankBadge(score: s) }
                        Text("⏱ \(left)" + tr("초", "s", zh: "秒", ja: "秒"))
                            .font(.system(size: 18, weight: .black)).foregroundColor(left <= 10 ? UiColor.danger : UiColor.accent)
                        Text(tr("승리 +\(Shop.friendWinPoints) · 패배 -\(Shop.friendLosePoints)", "Win +\(Shop.friendWinPoints) · Lose -\(Shop.friendLosePoints)"))
                            .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6))
                        HStack(spacing: 12) {
                            Button(action: onDecline) {
                                Text(tr("거절", "Decline", zh: "拒绝", es: "Rechazar", ja: "断る")).font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text)
                                    .padding(.horizontal, 22).padding(.vertical, 10).overlay(Capsule().stroke(UiColor.text.opacity(0.4)))
                            }
                            Button(action: onAccept) {
                                Text(tr("수락", "Accept", zh: "接受", es: "Aceptar", ja: "受ける")).font(.system(size: 15, weight: .black)).foregroundColor(.white)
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
                Text(tr("\(target)님에게 대전을 신청했어요", "Battle request sent to \(target)", zh: "已向 \(target) 发起对战", es: "Desafío enviado a \(target)", ja: "\(target)さんに対戦を申し込みました"))
                    .font(.system(size: 20, weight: .bold)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                ProgressView()
                Text(tr("수락을 기다리는 중", "Waiting for them to accept", zh: "等待对方接受", es: "Esperando respuesta", ja: "返事を待っています")
                     + String(repeating: ".", count: max(0, sec) % 4) + "  \(left)" + tr("초", "s", zh: "秒", ja: "秒"))
                    .foregroundColor(UiColor.text.opacity(0.75))
                Text(tr("승리 +\(Shop.friendWinPoints)점 · 패배 -\(Shop.friendLosePoints)점", "Win +\(Shop.friendWinPoints) · Lose -\(Shop.friendLosePoints)"))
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
