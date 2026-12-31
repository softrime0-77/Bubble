import BubbleCore
import GoogleSignIn
import SwiftUI

@main
struct BubbleApp: App {
    /// 🔔 APNs 기기 토큰 받기용
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate

    var body: some Scene {
        WindowGroup {
            RootView()
                // 구글 로그인 창에서 돌아올 때, 또는 친구 초대 링크(bubble://invite?code=…)
                .onOpenURL { url in
                    if !GIDSignIn.sharedInstance.handle(url) { OnlineService.shared.receiveInvite(url) }
                }
                .onContinueUserActivity(NSUserActivityTypeBrowsingWeb) { activity in
                    if let url = activity.webpageURL { OnlineService.shared.receiveInvite(url) }
                }
        }
    }
}

enum AppScreen {
    case lobby
    case shop
    case matching(Date)
    /// 친구 대전: 링크를 보내고 기다리는 중 (코드가 nil이면 방 만드는 중)
    case friendWait(String?, Date)
    /// ⚔️ 친구·최근 상대에게 대전 요청을 보내고 수락을 기다리는 중 (상대 닉네임)
    case challengeWait(String, Date)
    case local(LocalGame)
    case online(OnlineGame)

    var key: String {
        switch self {
        case .lobby: return "lobby"
        case .shop: return "shop"
        case .matching: return "matching"
        case .friendWait: return "friendWait"
        case .challengeWait: return "challengeWait"
        case let .local(g): return "local-\(ObjectIdentifier(g).hashValue)"
        case let .online(g): return "online-\(g.gameId)"
        }
    }
}

struct RootView: View {
    @ObservedObject private var lang = LangStore.shared
    @ObservedObject private var online = OnlineService.shared
    @ObservedObject private var story = StoryState.shared
    @Environment(\.scenePhase) private var scenePhase
    @State private var screen: AppScreen = .lobby
    @State private var matchTask: Task<Void, Never>? = nil
    @State private var friendTask: Task<Void, Never>? = nil
    @State private var showVs = false
    /// 📸 "-demo marks": 캐릭터 흔적 스크린샷 화면
    @State private var demoMarks = false
    /// 🔁 AI 대전·로비·상점에 있는 동안에도 사람 상대를 찾는 중이면 그 마감 시각
    @State private var bgMatchUntil: Date? = nil
    @ObservedObject private var ads = Ads.shared
    /// 보상형 광고 안내 중: (uid, gameId, 돌려받는 점수)
    @State private var reward: (uid: String, gameId: String, points: Int)? = nil

    /// 패배 후 보상형 광고로 돌려받는 최대 점수 (서버 AD_REFUND_POINTS와 같음)
    static let adRefundPoints = 8

    var body: some View {
        BubbleBackground {
            switch screen {
            case .lobby:
                LobbyView(onStartAi: { startAi($0) }, onRandomMatch: startMatching, onFriendBattle: startFriendBattle, onShop: { screen = .shop },
                          onTutorial: { stopBackgroundMatch(); screen = .local(LocalGame(tutorial: true)) }, onChallenge: startChallenge,
                          searchingUntil: bgMatchUntil, onStopSearching: stopBackgroundMatch, onStartStage: startStage).transition(.opacity)
            case .shop:
                ShopView(onClose: { online.shopTour = false; screen = .lobby }).transition(.move(edge: .trailing))
            case let .matching(started):
                MatchingView(startedAt: started, onCancel: cancelMatching).transition(.opacity)
            case let .friendWait(code, started):
                FriendWaitView(code: code, startedAt: started, onCancel: cancelFriendBattle).transition(.opacity)
            case let .challengeWait(target, started):
                ChallengeWaitView(target: target, startedAt: started, onCancel: cancelFriendBattle).transition(.opacity)
            case let .local(game):
                GameView(game: game,
                         onLeave: {
                             let finished = game.finished
                             game.stop()
                             // 🎓 튜토리얼을 끝내지 않고 나가면 건너뛴 것으로 (다시 안 띄움)
                             if let step = game.tutorial {
                                 if !finished { Track.tutorialSkip(TutorialScript.number(step, greet: game.tutorialGreet)) }
                                 // (로그인 전에는 끝까지 한 것도 여기서 기억해 둠: 완료 화면이 뜨기 전에 나갔을 때)
                                 if !finished || online.uid == nil { Task { await online.finishTutorial(completed: finished) } }
                                 screen = .lobby
                                 return
                             }
                             if finished { Ads.shared.maybeShowInterstitial { screen = .lobby } } else { screen = .lobby }
                         },
                         onAgain: { game.stop(); screen = .local(LocalGame(level: game.level)) },
                         onTutorialShop: game.tutorial == nil ? nil : {
                             // 🎓 튜토리얼 끝 → 상점으로 들어가 캐릭터 안내
                             game.stop()
                             online.shopTour = true
                             screen = .shop
                         },
                         onTutorialPractice: game.tutorial == nil ? nil : {
                             // 🎓 로그인 전에 튜토리얼 끝 → 로그인 없이 AI(쉬움)와 연습
                             game.stop()
                             screen = .local(LocalGame(level: .easy))
                         })
                    .overlay { TimeHamsterAlerts(mine: game.myClock, theirs: game.opponentClock, delay: 0.3) }
                    .transition(.opacity)
            case let .online(game):
                ZStack {
                    GameView(game: game,
                             onLeave: { leaveOnline(game) },
                             onAgain: againAction(game),
                             rewardOffer: refundOffer(game),
                             searchingUntil: game.isAi ? bgMatchUntil : nil,
                             onStopSearching: stopBackgroundMatch,
                             onNextStage: nextStageAction(game))
                    if showVs { VsIntro(game: game) { showVs = false }.transition(.opacity) }
                    // ⏱ 시계 햄스터를 썼으면 시작 때 알림 (VS 소개가 있으면 그다음에)
                    TimeHamsterAlerts(mine: game.myClock, theirs: game.opponentClock, delay: showVs ? 3.1 : 0.3)
                        .id(game.gameId + "\(game.myClock?.rawValue ?? "")\(game.opponentClock?.rawValue ?? "")")
                }
                .transition(.opacity)
            }
        }
        .overlay {
            if let r = reward {
                RewardIntro(points: r.points, onSkip: { reward = nil }, onWatch: {
                    reward = nil
                    Ads.shared.showRewarded(uid: r.uid, gameId: r.gameId, earned: {
                        online.show(t("📺 광고 보상 확인 중… 곧 점수가 돌아와요"))
                    }, done: {})
                })
            } else if screen.key == "lobby", let c = online.challenges.first(where: { $0.expiresAt > Date() }) {
                // ⚔️ 친구·최근 상대가 보낸 대전 요청
                ChallengePopup(c: c, onAccept: { acceptChallenge(c) }, onDecline: { online.declineChallenge(c) })
                    .id(c.code)
                    .transition(.opacity)
            } else if screen.key == "lobby", online.giftPopupOn, !online.giftPopupClosed, online.welcome == nil,
                      let gifts = online.social?.pendingGifts, !gifts.isEmpty {
                // 🎁 친구가 준 선물 (여러 명이 줬어도 팝업은 하나)
                GiftPopup(gifts: gifts, busy: online.socialBusy,
                          onClaim: { Task { await online.claimGifts() } },
                          onClose: { online.giftPopupClosed = true },
                          onTurnOff: { online.giftPopupOn = false })
                    .transition(.opacity)
            } else if let m = online.mission, screen.key == "lobby" {
                MissionCelebration(label: m.label, coins: m.coins) { online.mission = nil }
                    .transition(.opacity)
                    .onAppear { Music.shared.sfx(.mission) }
            } else if let c = online.checkin, screen.key == "lobby" {
                CheckinCelebration(day: c.day, coins: c.coins, potion: c.potion, panda: c.panda, harvest: c.harvest, sebae: c.sebae) { online.checkin = nil }
                    .transition(.opacity)
                    .onAppear { Music.shared.sfx(.checkin) }
            } else if let d = online.rankDown, screen.key == "lobby" {
                RankDownNotice(from: d.from, score: d.score) { online.rankDown = nil }
                    .transition(.opacity)
                    .onAppear { Music.shared.sfx(.rankDown) }
            } else if let score = online.rankUpScore, screen.key == "lobby" {
                RankUpCelebration(score: score) { online.rankUpScore = nil }
                    .onAppear { Music.shared.sfx(.rankUp) }
            }
        }
        // 🔁 상점에서도 뒤에서 사람 상대를 찾는 중이면 아래에 작게 (로비는 랜덤 매칭 버튼 바로 위, 대전 화면은 위쪽 줄에)
        .overlay(alignment: .bottom) {
            if let until = bgMatchUntil, screen.key == "shop" {
                BackgroundMatchChip(until: until, compact: false, onCancel: stopBackgroundMatch)
                    .background(Capsule().fill(Color.white).shadow(radius: 3))
                    .padding(.horizontal, 16).padding(.bottom, 10)
            }
        }
        // 🌈 독립 엔딩 · 📜 프롤로그 (전체 화면, 가장 위)
        .overlay {
            if demoMarks { MarksDemoView() }
        }
        .overlay {
            if online.landEnding, screen.key == "lobby" || screen.key == "shop" {
                LandEnding(name: online.profile?.name, wins: online.profile?.wins, landAt: online.profile?.landAt) { online.landEnding = false }.transition(.opacity)
            } else if story.showPrologue, screen.key == "lobby" {
                PrologueView { finishPrologue() }.transition(.opacity)
            }
        }
        .animation(.easeInOut(duration: 0.3), value: story.showPrologue)
        .animation(.easeInOut(duration: 0.3), value: online.landEnding)
        .animation(.easeInOut(duration: 0.3), value: screen.key)
        .animation(.easeInOut(duration: 0.3), value: showVs)
        // 아랍어는 오른쪽에서 왼쪽
        .environment(\.layoutDirection, lang.code.isRTL ? .rightToLeft : .leftToRight)
        .id(lang.code)
        .onAppear {
            Music.shared.playLobby()
            online.start()
            applyDemoArguments()
            Ads.shared.start()
            if online.uid != nil { PointStore.shared.start() }
        }
        .onChange(of: online.uid) { id in
            // 로그인하면 결제 상품·밀린 결제 처리
            if id != nil { PointStore.shared.start() }
            // 🔔 로그인하면 이 기기 알림 토큰을 서버에 알려줌
            if id != nil { PushService.shared.sync() }
        }
        // 🔔 알림 문구도 바꾼 언어로 오게
        .onChange(of: lang.code) { _ in PushService.shared.sync() }
        // 친구 대전 링크: 로그인돼 있고 로비에 있으면 바로 대전방에 들어감
        .onChange(of: online.pendingBattle) { _ in joinPendingBattle() }
        .onChange(of: online.profile?.uid) { _ in joinPendingBattle() }
        // 🎵 로비 음악으로 고른 캐릭터를 산 게 확인되면 (로그인 직후 등) 그 곡으로
        .onChange(of: online.profile?.skins) { _ in
            if !screen.key.hasPrefix("local") && !screen.key.hasPrefix("online") && screen.key != "matching" && screen.key != "friendWait" && screen.key != "challengeWait" { Music.shared.playLobby() }
        }
        // 🎵 앱이 뒤로 가면 음악을 멈춤
        .onChange(of: scenePhase) { phase in
            Music.shared.setActive(phase == .active)
            // 👥 앱이 보이는 동안만 친구 목록에 온라인으로 표시
            if phase == .active { online.setActive(true) } else if phase == .background { online.setActive(false) }
            // 🔁 앱이 내려가면 뒤에서 찾던 매칭은 그만 (잡혀도 들어올 수 없어서 상대만 기다리게 됨)
            if phase == .background { stopBackgroundMatch() }
            // 🔔 설정에서 알림 허용을 바꾸고 돌아왔을 수 있음
            if phase == .active { Task { await PushService.shared.refreshState() } }
        }
        .onChange(of: screen.key) { key in
            // 게임이 아닌 화면은 로비 곡 (게임 곡은 GameView가 정함)
            if key == "matching" || key == "friendWait" || key == "challengeWait" { Music.shared.play(Music.matching) }
            else if !key.hasPrefix("local") && !key.hasPrefix("online") { Music.shared.playLobby() }
            joinPendingBattle()
            // 로비로 돌아오면 랭킹 새로고침 (대전 결과 반영)
            if key == "lobby" { Task { await online.refreshLeaderboard(); await online.refreshSocial() } }
        }
    }

    /// 로그인했으면 점수가 걸린 서버 AI 대전, 아니면 폰 안에서 연습
    /// noLoss: 매칭 대기 중 판에서 이어 누른 "한 판 더" (져도 감점 없음, 대기열은 서버가 확인)
    private func startAi(_ level: AiLevel, noLoss: Bool = false) {
        guard online.available, let uid = online.uid, online.profile != nil else {
            screen = .local(LocalGame(level: level))
            return
        }
        Task {
            do {
                let id = try await online.startAiGame(level, fromMatch: noLoss)
                openOnline(id, uid: uid, fallback: false, intro: false)
            } catch {
                screen = .local(LocalGame(level: level))
            }
        }
    }

    /// 🗺️ 햄스터 모험 스테이지 시작. 보상을 서버가 주므로 서버에 연결됐을 때만 (안 되면 로비에 안내)
    private func startStage(_ n: Int) {
        guard let uid = online.uid, online.profile != nil else { return }
        stopBackgroundMatch()
        online.adventure = nil
        online.error = nil
        Task {
            do {
                let id = try await online.startStage(n)
                openOnline(id, uid: uid, fallback: false, intro: false)
            } catch {
                screen = .lobby
                online.error = StageText.failed
            }
        }
    }

    /// 🗺️ 이긴 스테이지 다음이 있으면: 로비로 돌아가 다음 이야기를 펼침 (전면 광고가 있으면 닫힌 뒤에)
    private func nextStageAction(_ game: OnlineGame) -> (() -> Void)? {
        guard let n = game.stage, n < Stages.all.count else { return nil }
        return {
            game.leave()
            screen = .lobby
            Ads.shared.maybeShowInterstitial {
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) { online.adventure = n + 1 }
            }
        }
    }

    /// 랜덤 매칭: 10초 동안 매칭 화면에서 찾고, 없으면 AI와 먼저 대결.
    /// 🔁 그동안에도 (매칭 버튼을 누른 때부터) 10분까지 대기열에 남아 사람 상대를 계속 찾다가,
    /// 잡히면 AI 대전은 점수 없이 끝내고 바로 사람과의 대전으로 넘어감. 로비·상점에 있어도 마찬가지.
    private func startMatching() {
        guard let uid = online.uid else { return }
        // 뒤에서 찾는 중에 다시 누르면 처음부터 새로 (매칭 화면 10초 + 10분)
        let old = matchTask
        bgMatchUntil = nil
        let started = Date()
        // 지난번 매칭 오류 문구가 남아 있지 않게
        online.error = nil
        screen = .matching(started)
        matchTask = Task {
            if let old { old.cancel(); _ = await old.value }
            do {
                if let id = try await online.findMatch(leaveOnTimeout: false) {
                    openOnline(id, uid: uid, fallback: false)
                    return
                }
                // 10초 동안 사람 상대가 없으면 AI 보통 (AI라고 밝힘), 그동안에도 뒤에서 계속 찾음
                let keepLooking = UIApplication.shared.applicationState == .active
                // 서버가 "매칭에서 넘어옴"을 확인하면 져도 감점 없음 (계속 찾지 않으면 확인 뒤 대기열에서 뺌)
                let aiId = try await online.startAiGame(.normal, fromMatch: true, leaveQueue: !keepLooking)
                openOnline(aiId, uid: uid, fallback: true)
                guard keepLooking else { return }
                let until = started.addingTimeInterval(OnlineService.matchBackground)
                bgMatchUntil = until
                let found = try await online.findMatch(timeout: until.timeIntervalSinceNow, poll: OnlineService.matchBackgroundPoll)
                bgMatchUntil = nil
                if let found { await switchToHuman(found, uid: uid) }
            } catch is CancellationError {
            } catch {
                // 취소(그만 찾기·다시 매칭) 중에 난 오류는 화면을 건드리지 않음
                if Task.isCancelled { await online.leaveQueue(); return }
                if bgMatchUntil != nil {
                    // 뒤에서 찾다가 난 오류는 조용히 그만 찾기 (하던 AI 대전은 그대로)
                    bgMatchUntil = nil
                    await online.leaveQueue()
                    return
                }
                await online.leaveQueue()
                online.error = error.localizedDescription
                screen = .lobby
            }
        }
    }

    /// 🔁 뒤에서 찾던 사람 상대가 잡힘: AI 대전 중이면 점수 없이 끝내고(서버가 확인) 바로 입장.
    /// 로비·상점에 있었어도 바로 입장 (그 사람은 이미 대전을 시작했으니까).
    private func switchToHuman(_ id: String, uid: String) async {
        switch screen {
        case let .online(g):
            if g.isAi && !g.finished { _ = try? await online.call("forfeit", ["gameId": g.gameId]) }
            g.stop()
        case let .local(g):
            g.stop()
        default:
            break
        }
        openOnline(id, uid: uid, fallback: false)
        online.show(tr("🎉 사람 상대를 찾았어요! AI 대전은 점수 없이 끝났어요", "🎉 Found a real opponent! The AI game ended with no score change",
                       zh: "🎉 找到真人对手了！AI 对战不计分结束", hi: "🎉 असली विरोधी मिल गया! AI गेम बिना अंकों के खत्म हुआ", es: "🎉 ¡Encontramos un rival real! La partida con la IA terminó sin puntos",
                       fr: "🎉 Un vrai adversaire est là ! La partie contre l’IA s’arrête sans points", ar: "🎉 وجدنا خصمًا حقيقيًا! انتهت مباراة الذكاء الاصطناعي بلا نقاط", de: "🎉 Echter Gegner gefunden! Die KI-Partie endet ohne Punkte",
                       pt: "🎉 Rival de verdade encontrado! A partida contra a IA terminou sem pontos", ru: "🎉 Найден живой соперник! Игра с ИИ закончилась без очков",
                       ja: "🎉 人の相手が見つかった！AI対戦は点数なしで終了", th: "🎉 เจอคู่แข่งตัวจริงแล้ว! เกม AI จบแบบไม่นับแต้ม",
                       vi: "🎉 Đã tìm thấy đối thủ thật! Trận với AI kết thúc không tính điểm", id: "🎉 Lawan sungguhan ditemukan! Laga AI selesai tanpa poin", tw: "🎉 找到真人對手了！AI 對戰不計分結束"))
    }

    /// 🔁 뒤에서 사람 상대 찾기 그만 (대기열에서 빠짐). 하던 대전·화면은 그대로
    private func stopBackgroundMatch() {
        guard bgMatchUntil != nil else { return }
        matchTask?.cancel()
        matchTask = nil
        bgMatchUntil = nil
    }

    /// 친구 대전방을 만들고 친구가 링크로 들어올 때까지 기다림 (최대 10분)
    private func startFriendBattle() {
        guard let uid = online.uid, online.profile != nil, friendTask == nil else { return }
        stopBackgroundMatch()
        screen = .friendWait(nil, Date())
        friendTask = Task {
            var code: String? = nil
            defer { friendTask = nil }
            do {
                let c = try await online.createFriendRoom()
                code = c
                let started = Date()
                screen = .friendWait(c, started)
                while !Task.isCancelled {
                    try await Task.sleep(nanoseconds: 2_500_000_000)
                    guard let st = try? await online.pollFriendRoom(c) else { continue }
                    if let id = st.gameId {
                        code = nil
                        openOnline(id, uid: uid, fallback: false)
                        return
                    }
                    if st.expired || Date().timeIntervalSince(started) > OnlineService.friendWait {
                        code = nil
                        online.show(tr("친구가 오지 않아 대전방을 닫았어요", "Your friend didn't come, so the room was closed",
                                       zh: "朋友没有来，房间已关闭", hi: "दोस्त नहीं आया, इसलिए कमरा बंद कर दिया गया", es: "Tu amigo no llegó, así que se cerró la sala",
                                       fr: "Ton ami n’est pas venu, la salle est fermée", ar: "لم يحضر صديقك، لذا أُغلقت الغرفة", de: "Dein Freund kam nicht, der Raum wurde geschlossen",
                                       pt: "Seu amigo não veio, a sala foi fechada", ru: "Друг не пришёл, комната закрыта", ja: "友だちが来なかったのでルームを閉じました", th: "เพื่อนไม่มา ห้องจึงถูกปิด", vi: "Bạn bè không vào nên phòng đã đóng", id: "Temanmu tidak datang, jadi ruang ditutup", tw: "朋友沒有來，房間已關閉"))
                        screen = .lobby
                        return
                    }
                }
            } catch is CancellationError {
            } catch {
                online.error = error.localizedDescription
                screen = .lobby
            }
            if let c = code { await online.cancelFriendRoom(c) }
        }
    }

    /// ⚔️ 온라인인 친구·최근 상대에게 1:1 대전 요청 (60초 동안 수락을 기다림)
    private func startChallenge(_ p: SocialPlayer) {
        guard p.online, let uid = online.uid, online.profile != nil, friendTask == nil else { return }
        stopBackgroundMatch()
        screen = .challengeWait(p.name, Date())
        friendTask = Task {
            var code: String? = nil
            defer { friendTask = nil }
            do {
                let c = try await online.challengePlayer(p)
                code = c
                let started = Date()
                screen = .challengeWait(p.name, started)
                while !Task.isCancelled {
                    try await Task.sleep(nanoseconds: 1_500_000_000)
                    guard let st = try? await online.pollFriendRoom(c) else { continue }
                    if let id = st.gameId {
                        code = nil
                        openOnline(id, uid: uid, fallback: false)
                        return
                    }
                    if st.expired || Date().timeIntervalSince(started) > SocialRules.challengeWait {
                        // 시간이 다 됐는데 방이 남아 있으면 닫음 (늦은 수락 방지)
                        if !st.expired { await online.cancelFriendRoom(c) }
                        code = nil
                        online.show(st.declined
                                    ? tr("\(p.name)님이 대전을 거절했어요", "\(p.name) declined your battle request", zh: "\(p.name) 拒绝了对战请求", hi: "\(p.name) ने आपका मुकाबला अनुरोध ठुकरा दिया", es: "\(p.name) rechazó tu desafío", fr: "\(p.name) a refusé ta demande de combat", ar: "رفض \(p.name) طلب المباراة", de: "\(p.name) hat deine Duellanfrage abgelehnt", pt: "\(p.name) recusou seu pedido de batalha", ru: "\(p.name) отклонил ваш вызов", ja: "\(p.name)さんが対戦を断りました", th: "\(p.name) ปฏิเสธคำท้าของคุณ", vi: "\(p.name) đã từ chối lời thách đấu", id: "\(p.name) menolak tantanganmu", tw: "\(p.name) 拒絕了對戰請求")
                                    : tr("\(p.name)님이 응답하지 않았어요", "\(p.name) didn't answer", zh: "\(p.name) 没有回应", hi: "\(p.name) ने जवाब नहीं दिया", es: "\(p.name) no respondió", fr: "\(p.name) n’a pas répondu", ar: "لم يردّ \(p.name)", de: "\(p.name) hat nicht geantwortet", pt: "\(p.name) não respondeu", ru: "\(p.name) не ответил", ja: "\(p.name)さんから返事がありませんでした", th: "\(p.name) ไม่ตอบ", vi: "\(p.name) không trả lời", id: "\(p.name) tidak menjawab", tw: "\(p.name) 沒有回應"))
                        screen = .lobby
                        return
                    }
                }
            } catch is CancellationError {
            } catch {
                online.show(error.localizedDescription)
                screen = .lobby
            }
            if let c = code { await online.cancelFriendRoom(c) }
        }
    }

    /// 받은 대전 요청 수락 → 바로 대전
    private func acceptChallenge(_ c: IncomingChallenge) {
        online.dismissChallenge(c)
        guard let uid = online.uid, screen.key == "lobby" else { return }
        stopBackgroundMatch()
        Task {
            do {
                let id = try await online.joinFriendRoom(c.code)
                openOnline(id, uid: uid, fallback: false)
            } catch {
                online.show(error.localizedDescription)
            }
        }
    }

    private func cancelFriendBattle() {
        friendTask?.cancel()
        screen = .lobby
    }

    /// 📜 프롤로그 끝: 처음 켰고 아직 로그인 전이면 로그인보다 🎓 튜토리얼 먼저 (친구 대전 링크로 들어왔으면 로그인부터)
    private func finishPrologue() {
        let first = story.finish()
        guard first, online.uid == nil, online.guestTutorial == nil, online.pendingBattle == nil else { return }
        online.guestTutorial = .started
        screen = .local(LocalGame(tutorial: true))
    }

    private func joinPendingBattle() {
        guard let code = online.pendingBattle, let uid = online.uid, online.profile != nil, screen.key == "lobby" else { return }
        stopBackgroundMatch()
        online.pendingBattle = nil
        Task {
            do {
                let id = try await online.joinFriendRoom(code)
                openOnline(id, uid: uid, fallback: false)
            } catch {
                online.error = error.localizedDescription
            }
        }
    }

    /// 사람과의 대전에서 졌고 보상형 광고가 준비됐으면 돌려받을 점수
    private func refundOffer(_ game: OnlineGame) -> Int? {
        guard game.finished, !game.isAi, !game.isFriend, let w = game.winner, w != game.mySide, ads.rewardedReady,
              let d = game.scoreDelta, d < 0 else { return nil }
        return min(Self.adRefundPoints, -d)
    }

    /// 서버 대전에서 나가기: 진행 중이면 기권. 끝났으면 보상형 광고 안내 또는 전면 광고 후 로비로
    private func leaveOnline(_ game: OnlineGame) {
        let finished = game.finished
        let offer = refundOffer(game)
        game.leave()
        screen = .lobby
        if let offer, let uid = online.uid {
            reward = (uid, game.gameId, offer)
        } else if finished {
            Ads.shared.maybeShowInterstitial {}
        }
    }

    /// AI 대전이 끝났을 때 "한 판 더" (사람 상대면 없음)
    private func againAction(_ game: OnlineGame) -> (() -> Void)? {
        guard let level = game.aiLevel else { return nil }
        // 🗺️ 모험은 같은 스테이지를 다시
        if let n = game.stage { return { game.stop(); startStage(n) } }
        return {
            // 🎲 매칭 대기 중 판(감점 없음)에서 이어 하는 판만 감점 없음, 로비에서 고른 판은 감점
            let noLoss = game.noLossPenalty && bgMatchUntil != nil
            game.stop()
            startAi(level, noLoss: noLoss)
        }
    }

    private func cancelMatching() {
        matchTask?.cancel()
        matchTask = nil
        bgMatchUntil = nil
        screen = .lobby
    }

    /// intro: VS 소개 화면 (직접 고른 AI 대전은 바로 시작)
    private func openOnline(_ id: String, uid: String, fallback: Bool, intro: Bool = true) {
        screen = .online(OnlineGame(gameId: id, uid: uid, fallbackAi: fallback))
        guard intro else { showVs = false; return }
        showVs = true
        Task {
            try? await Task.sleep(nanoseconds: 3_000_000_000)
            showVs = false
        }
    }

    /// CI 스크린샷용: "-lang ja", "-demo game"
    private func applyDemoArguments() {
        let args = ProcessInfo.processInfo.arguments
        if let i = args.firstIndex(of: "-lang"), i + 1 < args.count, let code = LangCode(rawValue: args[i + 1]) {
            lang.code = code
        }
        let demoArg = args.firstIndex(of: "-demo").flatMap { i in i + 1 < args.count ? args[i + 1] : nil }
        // CI 스크린샷은 프롤로그에 가리지 않게 (프롤로그 스크린샷만 띄움)
        if args.contains("-lang") || demoArg != nil { story.showPrologue = demoArg == "prologue" }
        guard let demo = demoArg else { return }
        online.quiet = true
        var profile = Profile(uid: "demo", name: t("고양이") + "77", score: 1980, wins: 42, losses: 17, potions: 2, coins: 500,
                              boosts: 1, boostOn: true, animals: [.dog: 2], clock: .dog, refCode: "ABC234", referrals: 3)
        // "-skin SPY_CAT": 그 캐릭터를 장착한 모습으로 (로비 배경·캐릭터 스크린샷용)
        if let i = args.firstIndex(of: "-skin"), i + 1 < args.count, let skin = Animal(rawValue: args[i + 1]) {
            profile.equipped = skin
            profile.skins = [skin, .strayCat, .ninjaCat, .spyCat, .pinkCat, .luckyCat]
        }
        switch demo {
        case "game":
            let g = LocalGame(level: .easy, mySide: .cat)
            g.setDemo(board: Board(cat: [4, 0], ham: [2, 3], catSplits: 1), log: [t("고양이") + ": " + setName(0) + " ✂️"])
            screen = .local(g)
        case "revive":
            let g = LocalGame(level: .easy, mySide: .cat)
            g.setDemo(board: Board(cat: [0, 3], ham: [2, 4], catSplits: 0, catRevives: 2), log: [t("햄스터") + ": " + t("💥 펑!")])
            screen = .local(g)
        case "lobby":
            online.setDemoProfile(profile)
        case "marks":
            demoMarks = true
        case "lobbyclean":
            // 📱 작은 화면 확인용: 튜토리얼 안내창 없이 로비만 (분홍 고양이 배경)
            var p = profile
            p.tutorialDone = true
            p.tutorialSeen = true
            if !args.contains("-skin") {
                p.skins = [.pinkCat]
                p.equipped = .pinkCat
            }
            online.setDemoProfile(p)
        case "adventure":
            // 🗺️ 햄스터 모험 팝업 ("-step 3"이면 3번 이야기를 펼침, 앞 스테이지는 깬 것으로)
            var p = profile
            p.tutorialDone = true
            p.tutorialSeen = true
            let step = args.firstIndex(of: "-step").flatMap { i in i + 1 < args.count ? Int(args[i + 1]) : nil } ?? 1
            p.stageClear = step - 1
            online.setDemoProfile(p)
            DispatchQueue.main.asyncAfter(deadline: .now() + 1) { online.adventure = step }
        case "tour":
            // 🧭 새로 온 사람의 로비 안내 ("-step 4"면 그 단계부터)
            var p = profile
            p.tutorialDone = true
            p.tutorialSeen = true
            p.wins = 0
            p.losses = 0
            online.setDemoProfile(p)
        case "independent":
            // 🌈 땅을 산 독립 햄스터 로비 (칭호 배지)
            var p = profile
            p.land = true
            online.setDemoProfile(p)
        case "ending":
            online.setDemoProfile(profile)
            online.landEnding = true
        case "timealert":
            // ⏱ 내가 중간 시계 햄스터, 상대가 큰 시계 햄스터: 시작 알림 (모습은 기본 햄스터·고양이)
            let g = LocalGame(level: .easy, mySide: .cat)
            g.setDemo(board: Board(cat: [1, 1], ham: [1, 1]), log: [])
            g.myClock = .sheep
            g.opponentClock = .giraffe
            screen = .local(g)
        case "shop":
            online.setDemoProfile(profile)
            screen = .shop
        case "rankup":
            online.setDemoProfile(profile)
            online.rankUpScore = 2000
        case "checkin":
            online.setDemoProfile(profile)
            online.checkin = CheckinReward(day: 7, coins: 100, potion: true)
        case "mission":
            online.setDemoProfile(profile)
            online.mission = MissionReward(label: tr("2판 이기기", "Win 2 battles", zh: "赢 2 场", hi: "2 मुकाबले जीतें", es: "Gana 2 batallas", fr: "Gagne 2 combats", ar: "اربح معركتين", de: "Gewinne 2 Duelle", pt: "Vença 2 batalhas", ru: "Выиграйте 2 боя", ja: "2回勝つ", th: "ชนะ 2 เกม", vi: "Thắng 2 trận", id: "Menangkan 2 laga", tw: "贏 2 場"), coins: 30)
        default:
            break
        }
    }
}
