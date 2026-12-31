import BubbleCore
import SwiftUI

struct GameView<M: GameModel>: View {
    @ObservedObject var game: M
    var onLeave: () -> Void
    /// AI 대전이면 "한 판 더"
    var onAgain: (() -> Void)?
    /// 졌을 때 로비로 가며 광고를 보면 돌려받는 점수 (없으면 nil)
    var rewardOffer: Int? = nil
    /// 🎓 튜토리얼 끝에 "상점 들어가 보기" (nil이면 로비로만)
    var onTutorialShop: (() -> Void)? = nil
    /// 🎓 로그인 전에 튜토리얼을 끝내고 "로그인 없이 AI와 연습"을 누름
    var onTutorialPractice: (() -> Void)? = nil
    /// 🔁 AI와 두는 동안에도 뒤에서 사람 상대를 찾는 중이면 그 마감 시각 (위쪽 줄에 작게 표시)
    var searchingUntil: Date? = nil
    var onStopSearching: (() -> Void)? = nil
    /// 🗺️ 모험에서 이겼고 다음 스테이지가 있으면 "다음 이야기"
    var onNextStage: (() -> Void)? = nil

    @State private var confirmLeave = false
    /// 날아가는 방울들, 방울 가운데 위치, 화면 흔들림, 내 방울이 날아가는 중인 시각
    @State private var shots: [FlyingShot] = []
    @State private var centers: [String: CGPoint] = [:]
    /// 방울 원 반지름 (맞는 효과를 방울 크기에 맞춤)
    @State private var radii: [String: CGFloat] = [:]
    @State private var shakes: CGFloat = 0
    @State private var inFlightUntil = Date.distantPast
    /// 💰 복냥이 동전
    @State private var coins: [CoinPop] = []
    /// 공격받았지만 안 터진 방울에 남는 캐릭터 흔적
    @State private var marks: [HitMark] = []
    @State private var showTutorialDone = false
    /// 💖 부활 효과
    @State private var revives: [ReviveBurst] = []
    @State private var wrapBlocks: [WrapBlock] = []
    @State private var boxes: [BoxSaveBurst] = []

    /// 승리 공유 카드 내용 (추천 코드 링크 포함 → 친구가 들어오면 둘 다 +30점)
    private var winShare: WinShare {
        let online = OnlineService.shared
        let code = online.profile?.refCode
        let rank = Tier.of(online.profile?.score ?? 0)
        let gain: String = (game.isOnline ? game.scoreDelta : nil).flatMap { d in d > 0 ? "+" + pts(d) + " · " : nil } ?? ""
        let link = code.map { OnlineService.inviteLink($0) } ?? "https://softrime0-77.github.io/Bubble/invite.html"
        let opp = game.opponentName
        let codeLine = code.map { c in
            tr("\n내 추천 코드 \(c) 넣으면 우리 둘 다 +30점 🎁", "\nUse my code \(c) and we both get +30 pts 🎁",
               zh: "\n输入我的邀请码 \(c)，我们各得 +30 分 🎁", hi: "\nमेरा कोड \(c) डालो, हम दोनों को +30 अंक 🎁", es: "\nUsa mi código \(c) y ambos ganamos +30 pts 🎁",
               fr: "\nAvec mon code \(c), on gagne +30 pts chacun 🎁", ar: "\nاستخدم رمزي \(c) ونحصل كلانا على +30 نقطة 🎁", de: "\nMit meinem Code \(c) bekommen wir beide +30 Pkt 🎁",
               pt: "\nUse meu código \(c) e nós dois ganhamos +30 pts 🎁", ru: "\nВведи мой код \(c) — получим по +30 очк. 🎁",
               ja: "\n招待コード \(c) を入れると2人とも +30点 🎁", th: "\nใช้รหัสของฉัน \(c) แล้วเราได้ +30 แต้มทั้งคู่ 🎁", vi: "\nDùng mã \(c) của mình, cả hai được +30 điểm 🎁", id: "\nPakai kodeku \(c), kita sama-sama dapat +30 poin 🎁", tw: "\n輸入我的邀請碼 \(c)，我們各得 +30 分 🎁")
        } ?? ""
        let message = tr("Bubble 냥햄대전에서 \(opp)을(를) 이겼어! 🏆 너도 한 판 해볼래?", "I beat \(opp) in Bubble: Cats vs Hamsters! 🏆 Wanna try?",
                         zh: "我在 Bubble 猫咪大战仓鼠里赢了 \(opp)！🏆 你也来一局？", hi: "मैंने Bubble: बिल्ली बनाम हैम्स्टर में \(opp) को हराया! 🏆 तुम भी आज़माओगे?", es: "¡Le gané a \(opp) en Bubble! 🏆 ¿Te animas?",
                         fr: "J’ai battu \(opp) dans Bubble ! 🏆 Tu tentes ?", ar: "هزمت \(opp) في Bubble: القطط ضد الهامستر! 🏆 تريد أن تجرّب؟", de: "Ich habe \(opp) in Bubble besiegt! 🏆 Probierst du’s?",
                         pt: "Venci \(opp) no Bubble! 🏆 Bora jogar?", ru: "Я победил \(opp) в Bubble! 🏆 Сыграешь?",
                         ja: "Bubble で \(opp) に勝ったよ！🏆 一緒にやろう？", th: "ฉันชนะ \(opp) ใน Bubble: แมว vs แฮมสเตอร์! 🏆 ลองเล่นไหม?", vi: "Mình đã thắng \(opp) trong Bubble: Mèo vs Hamster! 🏆 Thử không?", id: "Aku mengalahkan \(opp) di Bubble: Kucing vs Hamster! 🏆 Mau coba?", tw: "我在 Bubble 貓咪大戰倉鼠裡贏了 \(opp)！🏆 你也來一局？") + codeLine + "\n" + link
        let footer = code.map { c in
            tr("추천 코드 \(c) · 둘 다 +30점 🎁", "Code \(c) · we both get +30 🎁", zh: "邀请码 \(c) · 双方各 +30 🎁", hi: "कोड \(c) · हम दोनों को +30 🎁", es: "Código \(c) · ambos +30 🎁",
               fr: "Code \(c) · +30 pour nous deux 🎁", ar: "الرمز \(c) · كلانا يحصل على +30 🎁", de: "Code \(c) · beide +30 🎁", pt: "Código \(c) · os dois +30 🎁", ru: "Код \(c) · обоим +30 🎁",
               ja: "招待コード \(c) · 2人とも+30 🎁", th: "รหัส \(c) · ได้ +30 ทั้งคู่ 🎁", vi: "Mã \(c) · cả hai được +30 🎁", id: "Kode \(c) · kita sama-sama +30 🎁", tw: "邀請碼 \(c) · 雙方各 +30 🎁")
        } ?? tr("고양이 vs 햄스터 1:1 방울 대결", "Cats vs Hamsters 1:1 bubble battle", zh: "猫咪 vs 仓鼠 1:1 泡泡对决", hi: "बिल्ली बनाम हैम्स्टर 1:1 बबल बैटल", es: "Gatos vs Hámsteres 1:1",
                fr: "Chats contre Hamsters 1:1", ar: "القطط ضد الهامستر: معركة فقاعات 1:1", de: "Katzen gegen Hamster 1:1", pt: "Gatos vs Hamsters 1:1", ru: "Котики против хомяков 1:1", ja: "ネコ vs ハムスター 1対1", th: "ศึกฟองสบู่ 1:1 แมว vs แฮมสเตอร์", vi: "Đại chiến bong bóng 1:1 Mèo vs Hamster", id: "Duel gelembung 1:1 Kucing vs Hamster", tw: "貓咪 vs 倉鼠 1:1 泡泡對決")
        return WinShare(
            title: tr("승리!", "Victory!", zh: "胜利！", hi: "जीत!", es: "¡Victoria!", fr: "Victoire !", ar: "فوز!", de: "Sieg!", pt: "Vitória!", ru: "Победа!", ja: "勝利！", th: "ชนะ!", vi: "Chiến thắng!", id: "Menang!", tw: "勝利！"),
            matchLine: "\(game.myName) vs \(opp)",
            scoreLine: gain + "\(rank.emoji) \(rank.label)",
            side: game.mySide,
            skin: myLook,
            footer: footer,
            message: message)
    }

    private func resultOverlay(_ w: Side) -> ResultOverlay {
        let won = w == me
        let delta: Int? = game.isOnline ? game.scoreDelta : nil
        return ResultOverlay(won: won, side: me, skin: myLook, clock: game.myClock, reason: game.reason, delta: delta,
                             online: game.isOnline, bonus: game.scoreBonus, boosted: game.myBoost, friendly: game.friendlyMatch, rewardOffer: rewardOffer,
                             rabbitStreak: game.rabbitStreak, ribbonsBefore: game.myRibbons,
                             rabbitCoins: game.rabbitCoins, unicornCoins: game.unicornCoins, gameCoins: game.gameCoins,
                             treasureCoins: (game as? OnlineGame).map { $0.treasureCoins + $0.santaCoins + $0.crownCoins + $0.pirateCoins + $0.pirateMap } ?? 0,
                             shield: game.myShield,
                             noLoss: game.isAi && game.noLossPenalty,
                             extraLines: (game as? OnlineGame).map { newCharResultLines($0) } ?? [],
                             share: won ? winShare : nil,
                             stage: game.stage.map { StageResult(n: $0, won: won, coins: game.stageCoins, potions: game.stagePotions, wraps: game.stageWraps) },
                             onNextStage: won ? onNextStage : nil,
                             onLobby: onLeave, onAgain: onAgain)
    }

    private var me: Side { game.mySide }
    /// ⏱ 시계 햄스터(소모품)는 모습을 바꾸지 않음 → 기본 햄스터로 그림 (시작 때 알림만)
    private var myLook: Animal? { game.mySkin.shownSkin }
    private var oppLook: Animal? { game.opponentSkin.shownSkin }
    /// 🐰 연승 리본: 연승 햄스터이거나 👯 쌍둥이가 연승 효과를 골랐을 때
    private var myRabbit: Bool { (game as? OnlineGame)?.myFx.contains(.rabbit) ?? (myLook == .rabbit) }
    private var oppRabbit: Bool { (game as? OnlineGame)?.opponentFx.contains(.rabbit) ?? (oppLook == .rabbit) }

    /// 🎓 튜토리얼 끝: 끝까지 했으면 보상(계정당 한 번), 아니면 건너뛰기. 그다음 로비로
    private func finishTutorial(_ completed: Bool, toShop: Bool = false, then next: (() -> Void)? = nil) {
        if completed { Track.tutorialComplete() }
        Task { await OnlineService.shared.finishTutorial(completed: completed) }
        if let next { next() } else if toShop, let go = onTutorialShop { go() } else { onLeave() }
    }
    private var opp: Side { game.mySide.opponent }

    var body: some View {
        let _ = SideLook.set(game.mySide)
        ZStack {
            VStack(spacing: 0) {
                HStack {
                    Button(t("← 나가기")) { if game.finished { onLeave() } else { confirmLeave = true } }
                        .foregroundColor(UiColor.text)
                    Spacer(minLength: 4)
                    if let until = searchingUntil, let stop = onStopSearching {
                        BackgroundMatchChip(until: until, compact: true, onCancel: stop)
                        Spacer(minLength: 4)
                    }
                    // 👋 이모지 (사람끼리 온라인 대전만)
                    if game.canEmote && !game.finished {
                        EmoteButton(myTurn: game.turn == game.mySide, muted: game.emotesMuted,
                                    onSend: { game.sendEmote($0) }, onToggleMute: { game.toggleEmoteMute() },
                                    highlight: game.tutorialGreet ? .hi : nil)
                            // 🎓 튜토리얼 손가락이 가리킬 자리
                            .background(centerReader("emote"))
                    }
                    MusicToggle()
                }
                .padding(.horizontal, 16)

                HStack(spacing: 8) {
                    PlayerTag(side: opp, name: game.opponentName, active: game.turn == opp && !game.finished, skin: oppLook)
                    SplitCounter(left: game.board.splitsLeft(opp), compact: game.board.revivesLeft(opp) > 0 || game.board.wrapsLeft(opp) > 0 || oppRabbit)
                    ReviveCounter(left: game.board.revivesLeft(opp))
                    WrapCounter(left: game.board.wrapsLeft(opp))
                    if oppRabbit { RibbonBadge(n: game.opponentRibbons) }
                }
                // 💬 말풍선은 이름표 줄에 끼지 않고 위에 겹쳐 뜸 (이름표 · 글자가 줄어들지 않게)
                .overlay(alignment: .bottomTrailing) {
                    EmoteBubble(show: game.opponentEmote, mine: false).fixedSize().offset(y: 40)
                }
                .zIndex(1)
                .padding(.top, 6)

                // 방울 크기는 남는 공간에 맞춤 (화면이 짧거나 안내가 두 줄이어도 아래 버튼이 잘리지 않게)
                GeometryReader { geo in
                    let size = bubbleFit(140, geo.size, inset: 48)
                    HStack {
                        ForEach(0..<GameLogic.setCount, id: \.self) { i in
                            opponentBubble(i, size: size)
                            if i == 0 { Spacer() }
                        }
                    }
                    .padding(.horizontal, 24)
                    .frame(width: geo.size.width, height: geo.size.height)
                }
                .padding(.top, 6)

                turnBanner
                if let d = game.deadline, !game.finished {
                    TurnTimerView(deadline: d, totalSec: game.turnSec, mine: game.turn == me, skin: myLook,
                                  smoky: (game as? OnlineGame)?.opponentFx.contains(.ninjaCat) == true)
                        .padding(.top, 10)
                }
                GeometryReader { geo in
                    let size = bubbleFit(150, geo.size, inset: 40)
                    HStack {
                        ForEach(0..<GameLogic.setCount, id: \.self) { i in
                            myBubble(i, size: size)
                            if i == 0 { Spacer() }
                        }
                    }
                    .padding(.horizontal, 20)
                    .frame(width: geo.size.width, height: geo.size.height)
                }

                HStack(spacing: 8) {
                    PlayerTag(side: me, name: game.myName, active: game.myTurn, skin: myLook)
                    SplitCounter(left: game.board.splitsLeft(me), compact: game.board.revivesLeft(me) > 0 || game.board.wrapsLeft(me) > 0 || game.myBoost || myRabbit)
                    ReviveCounter(left: game.board.revivesLeft(me))
                    WrapCounter(left: game.board.wrapsLeft(me))
                    if myRabbit { RibbonBadge(n: game.myRibbons) }
                    if game.myBoost {
                        Text("🚀×3").font(.system(size: 13, weight: .black)).foregroundColor(Color(hex: 0xB23C00))
                            .padding(.horizontal, 8).padding(.vertical, 4)
                            .background(Capsule().fill(UiColor.gold.opacity(0.6)))
                    }
                }
                .overlay(alignment: .topTrailing) {
                    EmoteBubble(show: game.myEmote, mine: true).fixedSize().offset(y: -40)
                }
                .zIndex(1)
                .padding(.top, 16)

                splitButton
                reviveButton
                // 🔮 예언 햄스터: AI 대전 내 차례에 한 판 1번
                if let og = game as? OnlineGame { OracleBar(game: og) }
                logView
            }
            .padding(.vertical, 12)
            .modifier(ShakeEffect(animatableData: shakes))

            ForEach(shots) { s in ShotFx(shot: s, live: liveTarget(s)) }
            ForEach(marks) { HitMarkFx(mark: $0) }
            // 🔮 예언 힌트 화살표
            if let og = game as? OnlineGame, let h = og.hint, og.myTurn, Date() >= inFlightUntil {
                OracleHintFx(move: h, me: me, centers: centers, radii: radii)
            }
            ForEach(coins) { CoinPopFx(pop: $0) }
            ForEach(revives) { r in if r.nine { NineLifeFx(burst: r) } else { ReviveFx(burst: r) } }
            ForEach(wrapBlocks) { WrapBlockFx(block: $0) }
            ForEach(boxes) { BoxSaveFx(burst: $0) }

            // 🎓 튜토리얼 손가락 안내
            if let step = game.tutorial, !game.finished, Date() >= inFlightUntil {
                TutorialGuide(step: step, mySide: me, myTurn: game.myTurn, selected: game.selected, centers: centers, radii: radii, onSkip: { finishTutorial(false) }, greet: game.tutorialGreet)
            }
            if game.finished, game.tutorial != nil {
                if showTutorialDone {
                    TutorialDone(alreadyRewarded: OnlineService.shared.profile?.tutorialDone == true,
                                 canShop: onTutorialShop != nil && OnlineService.shared.profile != nil,
                                 // 로그인 전이면 로비(로그인 버튼)로 가거나 바로 AI와 연습
                                 onLogin: OnlineService.shared.needsLogin ? { Track.tutorialChoice("login"); finishTutorial(true) } : nil,
                                 onPractice: OnlineService.shared.needsLogin ? { Track.tutorialChoice("practice"); finishTutorial(true, then: onTutorialPractice) } : nil) { toShop in finishTutorial(true, toShop: toShop) }
                        .transition(.opacity)
                }
            } else if game.finished, game.reason == "abort" {
                AbortOverlay(onLobby: onLeave)
            } else if game.finished, let w = game.winner {
                resultOverlay(w)
            }
        }
        .coordinateSpace(name: "game")
        .onPreferenceChange(BubbleCentersKey.self) { centers = $0 }
        .onPreferenceChange(BubbleRadiiKey.self) { radii = $0 }
        // 🎵 게임 곡: 내 캐릭터별 (서버 대전은 캐릭터가 조금 늦게 정해지므로 바뀌면 다시)
        .onAppear { Music.shared.play(Music.gameTrack(myLook, .hamster)) }
        .onChange(of: Music.gameTrack(myLook, .hamster)) { track in Music.shared.play(track) }
        // 🐹 대전 화면에서는 "나 = 햄스터, 상대 = 고양이" (나가면 원래대로)
        .onDisappear { SideLook.mySide = nil }
        // ⏰ 내 차례가 되면 띵동
        .onChange(of: game.turn) { t in if t == me && !game.finished { Music.shared.sfx(.turn) } }
        // 🎓 튜토리얼이 끝나면 펑 이펙트를 잠깐 보여 준 뒤 완료 화면
        .onChange(of: game.finished) { done in
            if done && game.tutorial != nil {
                DispatchQueue.main.asyncAfter(deadline: .now() + 1.2) { withAnimation { showTutorialDone = true } }
            }
        }
        // 🔊 끝나면 승리/패배 징글
        .onChange(of: game.finished) { done in
            guard done, let w = game.winner else { return }
            Music.shared.sfx(w == me ? .win : .lose)
        }
        // 📊 대전 한 판이 끝날 때마다 한 번 (튜토리얼은 빼고)
        .onChange(of: game.finished) { done in
            guard done, game.tutorial == nil else { return }
            let mode: String
            if (game as? OnlineGame)?.isFriend == true { mode = "friend" }
            else if !game.isOnline { mode = "ai_practice" }
            else if game.stage != nil { mode = "stage" }
            else if game.isAi { mode = "ai_rated" }
            else { mode = "random" }
            let result = game.winner.map { $0 == me ? "win" : "lose" } ?? "none"
            Track.battleEnd(mode: mode, result: result, reason: game.reason)
        }
        .onChange(of: game.lucky) { l in
            // 맞은 방울에서 금화가 튀어나옴 (판이 바뀌는 순간 = 방울이 부딪힌 순간)
            guard let l, let at = centers["\(l.own ? l.side : l.side.opponent)\(l.to)"] else { return }
            let pop = CoinPop(at: at, amount: l.coins)
            coins.append(pop)
            Music.shared.sfx(Music.coinSfx(l.side == me ? myLook : oppLook))
            DispatchQueue.main.asyncAfter(deadline: .now() + CoinPop.sec + 0.05) { coins.removeAll { $0.id == pop.id } }
        }
        .onChange(of: game.boxSave) { bx in
            // 📦 막은 뒤(뽁뽁이 효과가 조금 지나고) 상자가 나와 뽁뽁이를 챙김
            guard let bx else { return }
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) {
                let key = "\(bx.side)\(bx.index)"
                guard let at = centers[key] else { return }
                let b = BoxSaveBurst(at: at, radius: radii[key] ?? 0, wraps: bx.wraps)
                boxes.append(b)
                Music.shared.sfx(.splitBoing)
                DispatchQueue.main.asyncAfter(deadline: .now() + BoxSaveBurst.sec + 0.05) { boxes.removeAll { $0.id == b.id } }
            }
        }
        .onChange(of: game.lastShot) { s in
            // 상대가 둔 수: 효과를 보여줌 (판은 효과가 끝난 뒤에 바뀜). 내 수는 누를 때 이미 보여줌
            guard let s, s.side != me else { return }
            switch s.kind {
            case .add: fire(side: s.side, from: s.from, toOpponent: s.toOpponent, to: s.to)
            case .split: fire(side: s.side, from: s.from, toOpponent: false, to: s.to, split: true)
            case .revive: revive(side: s.side, index: s.to, nine: s.nine, nineLeft: s.nineLeft)
            }
        }
        .alert(t("게임에서 나갈까요?"), isPresented: $confirmLeave) {
            Button(t("계속하기"), role: .cancel) {}
            Button(t("나가기"), role: .destructive) { onLeave() }
        } message: {
            Text(game.stage != nil ? StageText.leave
                 : !game.isOnline ? t("연습 게임이 끝나요.")
                 : game.isAi && game.noLossPenalty ? tr("지금 나가면 패배로 처리되지만 이 판은 감점이 없어요. 사람 상대는 계속 찾아요.",
                                "Leaving counts as a loss, but you won't lose points in this game. We'll keep looking for a real opponent.",
                                zh: "现在离开会判负，但这局不扣分。会继续为你寻找真人对手。", hi: "छोड़ने पर हार मानी जाएगी, पर इस गेम में अंक नहीं कटेंगे। असली विरोधी की खोज जारी रहेगी।", es: "Salir cuenta como derrota, pero en esta partida no pierdes puntos. Seguiremos buscando un rival real.",
                                fr: "Partir compte comme une défaite, mais tu ne perds pas de points sur cette partie. On continue de chercher un vrai adversaire.", ar: "المغادرة تُحتسب خسارة، لكن لن تخسر نقاطًا في هذه المباراة. سنواصل البحث عن خصم حقيقي.", de: "Verlassen zählt als Niederlage, aber in dieser Partie verlierst du keine Punkte. Wir suchen weiter nach einem echten Gegner.",
                                pt: "Sair conta como derrota, mas nesta partida você não perde pontos. Vamos continuar procurando um rival de verdade.", ru: "Выход — поражение, но очки в этой игре не снимут. Мы продолжим искать живого соперника.",
                                ja: "退出すると負けになりますが、この対戦は減点なしです。人の相手は引き続きさがします。", th: "ออกตอนนี้นับเป็นแพ้ แต่ตานี้ไม่เสียแต้ม เราจะหาคู่แข่งตัวจริงต่อให้",
                                vi: "Rời trận sẽ tính là thua, nhưng trận này không bị trừ điểm. Chúng tôi vẫn tiếp tục tìm đối thủ thật.", id: "Keluar dihitung kalah, tapi laga ini tak mengurangi poin. Kami tetap mencari lawan sungguhan.", tw: "現在離開會判負，但這局不扣分。會繼續為你尋找真人對手。")
                 : game.isAi ? tr("지금 나가면 패배로 처리돼요.", "Leaving now counts as a loss.", zh: "现在离开将判负。", hi: "अभी छोड़ने पर हार मानी जाएगी।", es: "Salir ahora cuenta como derrota.",
                                fr: "Partir maintenant compte comme une défaite.", ar: "المغادرة الآن تُحتسب خسارة.", de: "Jetzt zu gehen zählt als Niederlage.",
                                pt: "Sair agora conta como derrota.", ru: "Выход сейчас — поражение.", ja: "今退出すると負けになります。", th: "ออกตอนนี้นับเป็นแพ้", vi: "Rời bây giờ sẽ tính là thua.", id: "Keluar sekarang dihitung kalah.", tw: "現在離開將判負。")
                 : tr("지금 나가면 기권패로 처리돼요 (-\(Shop.losePoints)점).", "Leaving now counts as a forfeit (-\(Shop.losePoints) pts).",
                      zh: "现在离开将判为弃权（-\(Shop.losePoints) 分）。", hi: "अभी छोड़ने पर हार मानी जाएगी (-\(Shop.losePoints) अंक)।", es: "Salir ahora cuenta como abandono (-\(Shop.losePoints) pts).",
                      fr: "Partir maintenant compte comme un abandon (-\(Shop.losePoints) pts).", ar: "المغادرة الآن تُحتسب انسحابًا (-\(Shop.losePoints) نقطة).", de: "Jetzt zu gehen zählt als Aufgabe (-\(Shop.losePoints) Pkt).",
                      pt: "Sair agora conta como desistência (-\(Shop.losePoints) pts).", ru: "Выход сейчас — техническое поражение (-\(Shop.losePoints) очк.).",
                      ja: "今退出すると棄権負けになります（-\(Shop.losePoints)点）。", th: "ออกตอนนี้นับเป็นยอมแพ้ (-\(Shop.losePoints) แต้ม)", vi: "Rời bây giờ sẽ tính là bỏ cuộc (-\(Shop.losePoints) điểm).", id: "Keluar sekarang dihitung menyerah (-\(Shop.losePoints) poin).", tw: "現在離開將判為棄權（-\(Shop.losePoints) 分）。"))
        }
    }

    private var power: Int { game.selected.map { game.board.sets(me)[$0] } ?? 0 }

    private func previewFor(_ target: Int) -> String {
        target + power >= GameLogic.explodeAt ? t("💥 펑!") : "→ \(target + power)"
    }

    private func explodeKey(_ side: Side, _ i: Int) -> Int? {
        guard let ex = game.explosion, ex.0.side == side, ex.0.index == i else { return nil }
        return ex.1
    }

    /// [side]의 [from] 방울이 [to] 방울로 반짝이 꼬리를 남기며 날아가 부딪힘
    private func fire(side: Side, from: Int, toOpponent: Bool, to: Int, split: Bool = false) {
        let target = toOpponent ? side.opponent : side
        guard let a = centers["\(side)\(from)"], let b = centers["\(target)\(to)"] else { return }
        // 분할은 절반이 옆 방울로 날아감
        let count = game.board.sets(side)[from]
        let power = split ? count / 2 : count
        guard power > 0 else { return }
        let key = "\(target)\(to)"
        let reaches = game.board.sets(target)[to] + power >= GameLogic.explodeAt
        // 🫧 터질 공격인데 상대에게 뽁뽁이가 남아 있으면 막힘 (수를 두기 전 판으로 미리 앎)
        let blocked = !split && toOpponent && reaches && game.board.wrapsLeft(target) > 0
        let shot = FlyingShot(from: a, to: b, side: side, skin: side == me ? myLook : oppLook, power: power,
                              attack: toOpponent, boom: !split && !blocked && reaches, split: split,
                              toRadius: radii[key] ?? 0, toKey: key)
        shots.append(shot)
        Music.shared.sfx(split ? Music.splitSfx(side == me ? myLook : oppLook) : .shoot)
        DispatchQueue.main.asyncAfter(deadline: .now() + FlyingShot.flySec) {
            // 🔊 맞는 소리: 막히면 뽁, 터지면 펑, 아니면 통 (분할은 소리 없이)
            if blocked {
                let w = WrapBlock(at: centers[key] ?? b, radius: radii[key] ?? shot.toRadius, from: a)
                wrapBlocks.append(w)
                Music.shared.sfx(.wrap)
                DispatchQueue.main.asyncAfter(deadline: .now() + WrapBlock.sec + 0.05) { wrapBlocks.removeAll { $0.id == w.id } }
            } else if shot.boom {
                Music.shared.sfx(.pop)
            } else if shot.attack && !shot.split {
                // 상대 방울에 캐릭터 흔적 (얼음·하트·발톱… 모습만)
                // 🚩 독립 햄스터면 무지개 깃발도 꽂힘
                let m = HitMark(at: centers[key] ?? b, kind: MarkKind.of(shot.skin, side), landFlag: side == me ? game.myLand : game.opponentLand)
                marks.append(m)
                Music.shared.sfx(m.kind.sfx)
                DispatchQueue.main.asyncAfter(deadline: .now() + HitMark.sec + 0.05) { marks.removeAll { $0.id == m.id } }
            } else if !shot.split {
                Music.shared.sfx(.hit)
            }
            if shot.attack || shot.boom {
                withAnimation(.linear(duration: shot.boom ? 0.6 : 0.42)) { shakes += 1 }
            }
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + FlyingShot.flySec + FlyingShot.impactSec + 0.05) {
            shots.removeAll { $0.id == shot.id }
        }
    }

    /// 💖 부활: 빛기둥 · 물약 · 하트
    private func revive(side: Side, index: Int, nine: Bool = false, nineLeft: Int = -1) {
        guard let at = centers["\(side)\(index)"] else { return }
        let b = ReviveBurst(at: at, nine: nine, nineLeft: nineLeft)
        revives.append(b)
        // 🐈‍⬛ 목숨 부활은 불꽃 소리
        Music.shared.sfx(nine ? .splitFire : .potion)
        DispatchQueue.main.asyncAfter(deadline: .now() + (nine ? NineLifeFx.sec : ReviveBurst.sec) + 0.05) { revives.removeAll { $0.id == b.id } }
    }

    /// 내 분할·부활: 효과를 먼저 보여주고 (연습 게임은 효과가 끝난 뒤에) 수를 둠
    private func playWithFx(_ move: Move) {
        guard Date() >= inFlightUntil else { return }
        var hold = FlyingShot.flySec
        switch move {
        case let .split(from): fire(side: me, from: from, toOpponent: false, to: 1 - from, split: true)
        case let .revive(index):
            // 🐈‍⬛ 아홉목숨냥: 이번 달 목숨이 남았으면 물약 대신 목숨을 씀 (서버와 같은 판단)
            let lives = (game as? OnlineGame)?.myFx.contains(.nineCat) == true ? OnlineService.shared.profile.map { OnlineService.livesLeft($0) } ?? 0 : 0
            revive(side: me, index: index, nine: lives > 0, nineLeft: lives - 1); hold = ReviveBurst.dropSec
        case .add: break
        }
        inFlightUntil = Date().addingTimeInterval(hold)
        game.selected = nil
        if game.isOnline {
            game.play(move)
        } else {
            DispatchQueue.main.asyncAfter(deadline: .now() + hold) { game.play(move) }
        }
    }

    /// 내 방울을 날려서 치기. 연습 게임은 부딪힌 뒤에 판이 바뀌고, 서버 대전은 바로 보냄 (응답이 오는 동안 날아감).
    private func shoot(from: Int, toOpponent: Bool, to: Int) {
        guard Date() >= inFlightUntil else { return }
        fire(side: me, from: from, toOpponent: toOpponent, to: to)
        inFlightUntil = Date().addingTimeInterval(FlyingShot.flySec)
        game.selected = nil
        let move = Move.add(from: from, toOpponent: toOpponent, to: to)
        if game.isOnline {
            game.play(move)
        } else {
            DispatchQueue.main.asyncAfter(deadline: .now() + FlyingShot.flySec) { game.play(move) }
        }
    }

    private func centerReader(_ side: Side, _ i: Int) -> some View {
        let key = "\(side)\(i)"
        return GeometryReader { geo in
            let f = geo.frame(in: .named("game"))
            Color.clear
                .preference(key: BubbleCentersKey.self, value: [key: CGPoint(x: f.midX, y: f.midY)])
                .preference(key: BubbleRadiiKey.self, value: [key: min(f.width, f.height) / 2 * 0.92])
        }
    }

    /// 날아가는 방울이 맞을 방울의 지금 가운데 · 반지름
    private func liveTarget(_ s: FlyingShot) -> (CGPoint, CGFloat)? {
        guard let c = centers[s.toKey] else { return nil }
        return (c, radii[s.toKey] ?? s.toRadius)
    }

    /// 🎓 튜토리얼 손가락이 가리킬 자리 (방울 · "split" · "revive" 버튼)
    private func centerReader(_ key: String) -> some View {
        GeometryReader { geo in
            let f = geo.frame(in: .named("game"))
            Color.clear
                .preference(key: BubbleCentersKey.self, value: [key: CGPoint(x: f.midX, y: f.midY)])
                // 🔦 튜토리얼 동그라미 크기 (버튼을 감싸게)
                .preference(key: BubbleRadiiKey.self, value: [key: max(f.width, f.height) / 2])
        }
    }

    /// 대전 방울 크기: 기본 [max]에서 칸 높이(미리보기 · 이름표가 튀어나오는 몫 28 빼고)와
    /// 폭(방울 2개, 좌우 여백 [inset])에 맞게 줄임. 최소 72
    private func bubbleFit(_ max: CGFloat, _ area: CGSize, inset: CGFloat) -> CGFloat {
        Swift.max(72, Swift.min(max, area.height - 28, (area.width - inset) / 2 - 8))
    }

    private func opponentBubble(_ i: Int, size: CGFloat) -> some View {
        let count = game.board.sets(opp)[i]
        let target = game.selected != nil && count > 0
        var action: (() -> Void)? = nil
        if target {
            action = { if let s = game.selected { shoot(from: s, toOpponent: true, to: i) } }
        }
        return SetBubbleView(
            side: opp, count: count, title: setName(i), mode: target ? .target : .normal, size: size,
            preview: target ? previewFor(count) : nil, explodeKey: explodeKey(opp, i),
            skin: oppLook, ribbons: game.opponentRibbons, onTap: action,
            boomBy: boomBy(hit: opp)
        )
        .background(centerReader(opp, i))
    }

    /// 상대 공격에 터졌으면 공격한 쪽 캐릭터로 펑!
    private func boomBy(hit side: Side) -> (side: Side, skin: Animal?)? {
        guard let s = game.lastShot, s.toOpponent, s.side != side else { return nil }
        return (s.side, s.side == me ? myLook : oppLook)
    }

    private func myBubble(_ i: Int, size: CGFloat) -> some View {
        let mine = game.board.sets(me)
        let isSel = game.selected == i
        let boostTarget = game.selected != nil && game.selected != i && mine[i] > 0
        let pickable = game.myTurn && mine[i] > 0
        let mode: BubbleMode = isSel ? .selected : boostTarget ? .target : (pickable ? .normal : .disabled)
        return SetBubbleView(
            side: me, count: mine[i], title: setName(i), mode: mode, size: size,
            preview: boostTarget ? "💪 " + previewFor(mine[i]) : nil, explodeKey: explodeKey(me, i),
            skin: myLook,
            ribbons: game.myRibbons,
            onTap: {
                if boostTarget, let s = game.selected {
                    shoot(from: s, toOpponent: false, to: i)
                } else if pickable && Date() >= inFlightUntil {
                    if !isSel { Music.shared.sfx(.select) }
                    game.selected = isSel ? nil : i
                }
            },
            boomBy: boomBy(hit: me)
        )
        .background(centerReader(me, i))
    }

    private var turnBanner: some View {
        let text: String
        if game.tutorialGreet {
            text = tr("👋 먼저 💬로 인사해요", "👋 Say hi with 💬 first", zh: "👋 先用 💬 打个招呼", hi: "👋 पहले 💬 से नमस्ते कहें", es: "👋 Saluda primero con 💬", fr: "👋 Dis d’abord bonjour avec 💬", ar: "👋 قل مرحبًا بـ 💬 أولًا", de: "👋 Sag zuerst Hallo mit 💬", pt: "👋 Diga oi primeiro com 💬", ru: "👋 Сначала поздоровайтесь через 💬", ja: "👋 まず💬であいさつ", th: "👋 ทักทายด้วย 💬 ก่อน", vi: "👋 Chào bằng 💬 trước nhé", id: "👋 Sapa dulu dengan 💬", tw: "👋 先用 💬 打個招呼")
        } else if game.finished {
            text = t("게임 끝!")
        } else if game.turn != me {
            text = game.isAi ? t("AI가 생각 중… 🤔") : t("상대가 고민 중이에요…")
        } else if game.selected != nil {
            text = t("어디에 더할까요? 반짝이는 방울을 눌러요")
        } else {
            text = t("내 차례! 내 방울을 하나 골라요")
        }
        return Text(text)
            .font(.system(size: 22, weight: .black))
            .multilineTextAlignment(.center)
            .foregroundColor(game.turn == me && !game.finished ? UiColor.primaryDark : UiColor.text)
            .padding(.horizontal, 20).padding(.vertical, 12)
            .background(RoundedRectangle(cornerRadius: 24).fill(.white.opacity(0.8)))
            .padding(.horizontal, 16)
            .animation(.spring(), value: text)
    }

    @ViewBuilder private var splitButton: some View {
        if let s = game.selected, GameLogic.splitShapeOk(game.board, me, s) {
            let left = game.board.splitsLeft(me)
            Button {
                playWithFx(.split(from: s))
            } label: {
                Text(left > 0
                     ? tr("✂️ 분할하기 (\(power / 2) + \(power / 2)) · 남은 \(left)회", "✂️ Split (\(power / 2) + \(power / 2)) · \(left) left",
                          zh: "✂️ 分裂 (\(power / 2) + \(power / 2)) · 剩 \(left) 次", hi: "✂️ स्प्लिट (\(power / 2) + \(power / 2)) · \(left) बाकी", es: "✂️ Dividir (\(power / 2) + \(power / 2)) · quedan \(left)",
                          fr: "✂️ Diviser (\(power / 2) + \(power / 2)) · \(left) restantes", ar: "✂️ تقسيم (\(power / 2) + \(power / 2)) · متبقٍ \(left)", de: "✂️ Teilen (\(power / 2) + \(power / 2)) · noch \(left)",
                          pt: "✂️ Dividir (\(power / 2) + \(power / 2)) · restam \(left)", ru: "✂️ Разделить (\(power / 2) + \(power / 2)) · осталось \(left)",
                          ja: "✂️ 分割 (\(power / 2) + \(power / 2)) · 残り\(left)回", th: "✂️ แยก (\(power / 2) + \(power / 2)) · เหลือ \(left)", vi: "✂️ Chia (\(power / 2) + \(power / 2)) · còn \(left)", id: "✂️ Belah (\(power / 2) + \(power / 2)) · sisa \(left)", tw: "✂️ 分裂 (\(power / 2) + \(power / 2)) · 剩 \(left) 次")
                     : t("✂️ 분할 횟수를 모두 썼어요"))
                    .font(.system(size: 15, weight: .bold))
                    .foregroundColor(.white)
                    .padding(.horizontal, 18).padding(.vertical, 10)
                    .background(Capsule().fill(left > 0 ? UiColor.accent : Color.gray))
            }
            .disabled(left == 0)
            .background(centerReader("split"))
            .padding(.top, 10)
            .transition(.move(edge: .bottom).combined(with: .opacity))
        }
    }

    /// 💖 부활물약: 내 차례에 터진 방울이 있고 이번 판 물약이 남았으면
    @ViewBuilder private var reviveButton: some View {
        // 🎓 튜토리얼에선 물약 단계에서만 보여 줌
        if game.myTurn, TutorialScript.allowsRevive(game.tutorial),
           let target = (0..<GameLogic.setCount).first(where: { GameLogic.canRevive(game.board, me, $0) }) {
            Button {
                playWithFx(.revive(index: target))
            } label: {
                Text(tf("💖 {0} 살리기 · 물약 {1}개", setName(target), game.board.revivesLeft(me)))
                    .font(.system(size: 15, weight: .bold)).foregroundColor(.white)
                    .padding(.horizontal, 18).padding(.vertical, 10)
                    .background(Capsule().fill(Color(hex: 0xE0457B)))
            }
            .background(centerReader("revive"))
            .padding(.top, 8)
            .transition(.move(edge: .bottom).combined(with: .opacity))
        }
    }

    private var logView: some View {
        VStack(spacing: 2) {
            if let n = game.notice {
                Text(n).font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.danger).multilineTextAlignment(.center)
            }
            ForEach(Array(game.log.prefix(2).enumerated()), id: \.offset) { i, line in
                Text(line)
                    .font(.system(size: i == 0 ? 16 : 14, weight: i == 0 ? .heavy : .semibold))
                    .foregroundColor(UiColor.text.opacity(i == 0 ? 1 : 0.55))
                    .multilineTextAlignment(.center)
            }
        }
        .padding(.top, 8)
        .padding(.horizontal, 16)
    }
}

struct ResultOverlay: View {
    let won: Bool
    let side: Side
    /// 내 스킨 (이기면 스킨 테마로 비가 쏟아짐)
    var skin: Animal? = nil
    /// ⏱ 이번 판에 쓴 시계 햄스터 (이기면 그 효과가 한 겹 더: 🦴 · ☁️ · 🍃)
    var clock: Animal? = nil
    let reason: String
    var delta: Int? = nil
    var online = false
    var bonus = 0
    var boosted = false
    var friendly = false
    var rewardOffer: Int? = nil
    var rabbitStreak = 0
    /// 🐰 판 시작할 때의 연승 리본 수 (이기면 결과 화면에서 바로 늘어남)
    var ribbonsBefore = 0
    @State var shownRibbons: Int? = nil
    @State var ribbonPop: CGFloat = 1
    var rabbitCoins = 0
    var unicornCoins = 0
    var gameCoins = 0
    /// 📦 보물상자에서 받은 💰
    var treasureCoins = 0
    /// 🛡️ 기사의 방패로 점수를 지켰는지
    var shield = false
    /// 😌 매칭 대기 중 판 (져도 감점 없음, 찾기가 끝나면 다음 판부터 감점)
    var noLoss = false
    /// 📦 보물상자 · 🔮 예언 점수 절반 안내
    var extraLines: [String] = []
    /// 이겼으면 승리 공유 카드
    var share: WinShare? = nil
    /// 🗺️ 모험이면 점수 대신 이야기 · 보상, 이겼고 다음 스테이지가 있으면 "다음 이야기"
    var stage: StageResult? = nil
    var onNextStage: (() -> Void)? = nil
    let onLobby: () -> Void
    let onAgain: (() -> Void)?

    /// 💰 이겨도 져도: 이번 판 캐릭터 효과로 받은 💰, 승리 보상까지 있으면 총액
    @ViewBuilder private var coinSummary: some View {
        let bonus = won ? rabbitCoins + unicornCoins + treasureCoins : 0
        if gameCoins > 0 {
            let who = skin?.label ?? tr("내 캐릭터", "your character", zh: "我的角色", hi: "आपका किरदार", es: "tu personaje", fr: "ton perso", ar: "شخصيتك", de: "deinem Charakter", pt: "seu personagem", ru: "персонаж", ja: "キャラ", th: "ตัวละครของคุณ", vi: "nhân vật của bạn", id: "karaktermu", tw: "我的角色")
            let n = gameCoins
            Text(tr("💰 이번 판 \(who) 효과로 +\(n)", "💰 +\(n) this game from \(who)", zh: "💰 本局 \(who) 效果 +\(n)", hi: "💰 इस गेम में \(who) से +\(n)", es: "💰 +\(n) en esta partida con \(who)",
                    fr: "💰 +\(n) cette partie grâce à \(who)", ar: "💰 +\(n) في هذه المباراة من \(who)", de: "💰 +\(n) in dieser Partie durch \(who)", pt: "💰 +\(n) nesta partida com \(who)",
                    ru: "💰 +\(n) за партию: \(who)", ja: "💰 この対戦で\(who)の効果 +\(n)", th: "💰 +\(n) ในเกมนี้จาก \(who)", vi: "💰 +\(n) trận này từ \(who)", id: "💰 +\(n) di laga ini dari \(who)", tw: "💰 本局 \(who) 效果 +\(n)"))
                .font(.system(size: 16, weight: .black)).multilineTextAlignment(.center).foregroundColor(Color(hex: 0xC77700))
                .padding(.horizontal, 12).padding(.vertical, 6)
                .background(RoundedRectangle(cornerRadius: 14).fill(Color(hex: 0xFFF3C4)))
                .padding(.top, 6)
        }
        if gameCoins > 0 && bonus > 0 {
            let total = gameCoins + bonus
            Text(tr("💰 이번 판 총 +\(total)", "💰 Total this game +\(total)", zh: "💰 本局合计 +\(total)", hi: "💰 इस गेम में कुल +\(total)", es: "💰 Total de la partida +\(total)",
                    fr: "💰 Total de la partie +\(total)", ar: "💰 المجموع في هذه المباراة +\(total)", de: "💰 Gesamt in dieser Partie +\(total)", pt: "💰 Total da partida +\(total)",
                    ru: "💰 Всего за партию +\(total)", ja: "💰 この対戦の合計 +\(total)", th: "💰 รวมเกมนี้ +\(total)", vi: "💰 Tổng trận này +\(total)", id: "💰 Total laga ini +\(total)", tw: "💰 本局合計 +\(total)"))
                .font(.system(size: 18, weight: .black)).foregroundColor(Color(hex: 0xC77700)).padding(.top, 4)
        }
    }

    /// 🦄 무지개 축복 💰
    private var unicornResult: some View {
        let c = unicornCoins
        let text = tr("🦄 무지개 축복 💰+\(c)!", "🦄 Rainbow blessing 💰+\(c)!", zh: "🦄 彩虹祝福 💰+\(c)！", hi: "🦄 इंद्रधनुषी आशीर्वाद 💰+\(c)!", es: "🦄 ¡Bendición arcoíris 💰+\(c)!",
                      fr: "🦄 Bénédiction arc-en-ciel 💰+\(c) !", ar: "🦄 بركة قوس قزح 💰+\(c)!", de: "🦄 Regenbogensegen 💰+\(c)!", pt: "🦄 Bênção arco-íris 💰+\(c)!",
                      ru: "🦄 Радужное благословение 💰+\(c)!", ja: "🦄 にじの祝福 💰+\(c)！", th: "🦄 พรสายรุ้ง 💰+\(c)!", vi: "🦄 Phước lành cầu vồng 💰+\(c)!", id: "🦄 Berkah pelangi 💰+\(c)!", tw: "🦄 彩虹祝福 💰+\(c)！")
        return RainbowText(text: text, size: 17)
            .padding(.horizontal, 12).padding(.vertical, 6)
            .background(RoundedRectangle(cornerRadius: 14).fill(Color(hex: 0xF6EEFF)))
            .padding(.top, 6)
            .onAppear { DispatchQueue.main.asyncAfter(deadline: .now() + 0.7) { Music.shared.sfx(.coinUnicorn) } }
    }

    /// 🚩 연승 보상 또는 다음 보상 안내
    private var rabbitResult: some View {
        let n = rabbitStreak, c = rabbitCoins
        let text: String
        if c > 0 {
            text = tr("🚩 \(n)연승 보상 💰+\(c)!", "🚩 \(n)-win streak reward 💰+\(c)!", zh: "🚩 \(n)连胜奖励 💰+\(c)！",
                      hi: "🚩 लगातार \(n) जीत का इनाम 💰+\(c)!", es: "🚩 ¡Premio por \(n) seguidas 💰+\(c)!", fr: "🚩 Récompense \(n) victoires 💰+\(c) !", ar: "🚩 مكافأة \(n) انتصارات متتالية 💰+\(c)!", de: "🚩 \(n) Siege in Folge 💰+\(c)!",
                      pt: "🚩 Prêmio por \(n) seguidas 💰+\(c)!", ru: "🚩 Награда за \(n) побед подряд 💰+\(c)!", ja: "🚩 \(n)連勝ボーナス 💰+\(c)！", th: "🚩 รางวัลชนะรวด \(n) ครั้ง 💰+\(c)!", vi: "🚩 Thưởng chuỗi \(n) trận thắng 💰+\(c)!", id: "🚩 Hadiah \(n) menang beruntun 💰+\(c)!", tw: "🚩 \(n)連勝獎勵 💰+\(c)！")
        } else if n < 3 {
            let a = Shop.rabbit3Coins
            text = tr("🚩 \(n)연승! 3연승이면 💰+\(a)", "🚩 \(n) in a row! 3 wins = 💰+\(a)", zh: "🚩 \(n)连胜！3连胜 💰+\(a)",
                      hi: "🚩 लगातार \(n)! 3 जीत = 💰+\(a)", es: "🚩 ¡\(n) seguidas! 3 = 💰+\(a)", fr: "🚩 \(n) d’affilée ! 3 = 💰+\(a)", ar: "🚩 \(n) على التوالي! 3 انتصارات = 💰+\(a)", de: "🚩 \(n) in Folge! 3 = 💰+\(a)",
                      pt: "🚩 \(n) seguidas! 3 = 💰+\(a)", ru: "🚩 \(n) подряд! 3 = 💰+\(a)", ja: "🚩 \(n)連勝！3連勝で 💰+\(a)", th: "🚩 ชนะรวด \(n)! ชนะ 3 = 💰+\(a)", vi: "🚩 Thắng \(n) liên tiếp! 3 trận = 💰+\(a)", id: "🚩 \(n) beruntun! 3 menang = 💰+\(a)", tw: "🚩 \(n)連勝！3連勝 💰+\(a)")
        } else if n == 4 {
            let b = Shop.rabbit5Coins
            text = tr("🚩 4연승! 한 번 더 이기면 💰+\(b)", "🚩 4 in a row! One more win = 💰+\(b)", zh: "🚩 4连胜！再赢一次 💰+\(b)",
                      hi: "🚩 लगातार 4! एक और जीत = 💰+\(b)", es: "🚩 ¡4 seguidas! Una más = 💰+\(b)", fr: "🚩 4 d’affilée ! Encore une = 💰+\(b)", ar: "🚩 4 على التوالي! فوز آخر = 💰+\(b)", de: "🚩 4 in Folge! Noch einer = 💰+\(b)",
                      pt: "🚩 4 seguidas! Mais uma = 💰+\(b)", ru: "🚩 4 подряд! Ещё одна = 💰+\(b)", ja: "🚩 4連勝！あと1勝で 💰+\(b)", th: "🚩 ชนะรวด 4! ชนะอีก 1 = 💰+\(b)", vi: "🚩 Thắng 4 liên tiếp! Thêm 1 trận = 💰+\(b)", id: "🚩 4 beruntun! Menang sekali lagi = 💰+\(b)", tw: "🚩 4連勝！再贏一次 💰+\(b)")
        } else {
            text = tr("🚩 \(n)연승! 오늘 연승 보상은 다 받았어요 (최대 💰\(Shop.rabbitDailyMax))", "🚩 \(n) in a row! Today's streak rewards are maxed (💰\(Shop.rabbitDailyMax))",
                      zh: "🚩 \(n)连胜！今天的连胜奖励已领满", hi: "🚩 लगातार \(n)! आज के सिलसिला इनाम पूरे (💰\(Shop.rabbitDailyMax))", es: "🚩 ¡\(n) seguidas! Premios de hoy al máximo", fr: "🚩 \(n) d’affilée ! Récompenses du jour au max",
                      ar: "🚩 \(n) على التوالي! بلغت مكافآت اليوم حدّها (💰\(Shop.rabbitDailyMax))", de: "🚩 \(n) in Folge! Tagesmaximum erreicht", pt: "🚩 \(n) seguidas! Prêmios de hoje no máximo", ru: "🚩 \(n) подряд! Лимит наград на сегодня", ja: "🚩 \(n)連勝！今日の連勝ボーナスは上限です", th: "🚩 ชนะรวด \(n)! รางวัลชนะรวดวันนี้เต็มแล้ว (💰\(Shop.rabbitDailyMax))", vi: "🚩 Thắng \(n) liên tiếp! Thưởng chuỗi hôm nay đã đầy (💰\(Shop.rabbitDailyMax))", id: "🚩 \(n) beruntun! Hadiah beruntun hari ini sudah maksimal (💰\(Shop.rabbitDailyMax))", tw: "🚩 \(n)連勝！今天的連勝獎勵已領滿")
        }
        return Text(text)
            .font(.system(size: c > 0 ? 17 : 14, weight: .black)).multilineTextAlignment(.center)
            .foregroundColor(c > 0 ? Color(hex: 0xC77700) : UiColor.primaryDark)
            .padding(.horizontal, 12).padding(.vertical, 6)
            .background(RoundedRectangle(cornerRadius: 14).fill(c > 0 ? Color(hex: 0xFFF3C4) : Color(hex: 0xFFE6F2)))
            .padding(.top, 6)
            .onAppear { if c > 0 { DispatchQueue.main.asyncAfter(deadline: .now() + 0.7) { Music.shared.sfx(.coinRabbit) } } }
    }

    private func ribbonText(_ n: Int) -> String {
        tr("🎀 \(n)연승", "🎀 \(n) in a row", zh: "🎀 \(n)连胜", hi: "🎀 लगातार \(n)", es: "🎀 \(n) seguidas", fr: "🎀 \(n) d’affilée",
           ar: "🎀 \(n) على التوالي", de: "🎀 \(n) in Folge", pt: "🎀 \(n) seguidas", ru: "🎀 \(n) подряд", ja: "🎀 \(n)連勝", th: "🎀 ชนะรวด \(n)", vi: "🎀 \(n) liên tiếp", id: "🎀 \(n) beruntun", tw: "🎀 \(n)連勝")
    }

    var body: some View {
        ZStack {
            Color(hex: 0x302040, alpha: 0.53).ignoresSafeArea()
            // 이기면 내 스킨 테마로 하트 · 달 · 눈송이 · 금가루가 쏟아짐 (모습만)
            if won {
                WinRain(side: side, skin: skin)
                if let clock, clock.consumable { ClockWinRain(clock: clock) }
            }
            VStack(spacing: 8) {
                Critter(side: side, skin: skin, happy: won,
                        ribbons: min(max(shownRibbons ?? ribbonsBefore, 0), Shop.rabbitMaxRibbons)).frame(width: 120, height: 120)
                    .onAppear {
                        // 🐰 이기면 서버가 알려 준 새 연승으로 리본이 하나 늘어남
                        guard won, skin == .rabbit, rabbitStreak > 0, rabbitStreak != ribbonsBefore else { return }
                        DispatchQueue.main.asyncAfter(deadline: .now() + 0.6) {
                            shownRibbons = rabbitStreak
                            ribbonPop = 1.6
                            withAnimation(.spring(response: 0.45, dampingFraction: 0.4)) { ribbonPop = 1 }
                        }
                    }
                if skin == .rabbit && (shownRibbons ?? ribbonsBefore) > 0 {
                    Text(ribbonText(shownRibbons ?? ribbonsBefore))
                        .font(.system(size: 14, weight: .black)).foregroundColor(.white)
                        .padding(.horizontal, 10).padding(.vertical, 4)
                        .background(Capsule().fill(LinearGradient(colors: [Color(hex: 0xFF7EB3), Color(hex: 0xFF5C8A)], startPoint: .leading, endPoint: .trailing)))
                        .scaleEffect(ribbonPop)
                }
                Text(won ? t("승리! 🎉") : t("아쉬운 패배…"))
                    .font(.system(size: 32, weight: .black))
                    .foregroundColor(won ? UiColor.primaryDark : UiColor.text)
                Text(reasonText).foregroundColor(UiColor.text.opacity(0.7))
                if let stage {
                    stage
                    coinSummary
                } else if online {
                    Text(delta.map { d in d >= 0 ? "+" + pts(d) : pts(d) } ?? t("점수 계산 중…"))
                        .font(.system(size: 26, weight: .black))
                        .foregroundColor((delta ?? 0) >= 0 ? UiColor.accent : UiColor.danger)
                    if bonus > 0 {
                        Text(tr("✨ 계급 보너스 +\(bonus)점 포함", "✨ Includes rank bonus +\(bonus)", zh: "✨ 含等级奖励 +\(bonus)",
                                hi: "✨ रैंक बोनस +\(bonus) शामिल", es: "✨ Incluye bonus de rango +\(bonus)", fr: "✨ Bonus de rang inclus +\(bonus)", ar: "✨ يشمل مكافأة الرتبة +\(bonus)", de: "✨ Inkl. Rangbonus +\(bonus)",
                                pt: "✨ Inclui bônus de rank +\(bonus)", ru: "✨ С бонусом ранга +\(bonus)", ja: "✨ ランクボーナス +\(bonus) 込み", th: "✨ รวมโบนัสระดับ +\(bonus)", vi: "✨ Gồm thưởng hạng +\(bonus)", id: "✨ Termasuk bonus pangkat +\(bonus)", tw: "✨ 含等級獎勵 +\(bonus)"))
                            .font(.system(size: 14, weight: .bold)).foregroundColor(Color(hex: 0xD08A00))
                    }
                    if noLoss {
                        Text(tr("😌 사람 찾는 중에 하는 판이라 져도 감점 없어요", "😌 You're still searching for a player, so losing this game costs no points", zh: "😌 正在寻找真人对手，这局输了也不扣分", hi: "😌 खिलाड़ी की खोज जारी है, इसलिए यह गेम हारने पर अंक नहीं कटेंगे", es: "😌 Sigues buscando rival, así que perder esta partida no resta puntos", fr: "😌 La recherche d’un joueur continue : perdre cette partie ne coûte aucun point", ar: "😌 ما زال البحث عن لاعب جاريًا، لذا لن تخسر نقاطًا إذا خسرت هذه المباراة", de: "😌 Die Suche nach einem Spieler läuft noch – eine Niederlage kostet hier keine Punkte", pt: "😌 Ainda procurando um jogador, então perder esta partida não tira pontos", ru: "😌 Поиск игрока продолжается, поэтому за поражение в этой игре очки не снимаются", ja: "😌 人をさがしている間の対戦なので、負けても減点なし", th: "😌 ยังหาผู้เล่นอยู่ แพ้เกมนี้ก็ไม่เสียแต้ม", vi: "😌 Vẫn đang tìm người chơi nên thua trận này không bị trừ điểm", id: "😌 Masih mencari pemain, jadi kalah di laga ini tidak mengurangi poin", tw: "😌 正在尋找真人對手，這局輸了也不扣分"))
                            .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent).multilineTextAlignment(.center)
                        Text(tr("⏱ 사람 찾기가 끝나면 (10분이 지나거나 멈추면) 다음 판부터는 감점돼요", "⏱ Once the search ends (after 10 min or if you stop it), losses cost points again from the next game", zh: "⏱ 寻找结束后（10 分钟到了或手动停止），从下一局起输了会扣分", hi: "⏱ खोज खत्म होने पर (10 मिनट बाद या रोकने पर) अगले गेम से हार पर अंक कटेंगे", es: "⏱ Cuando termine la búsqueda (a los 10 min o si la detienes), desde la siguiente partida perder resta puntos", fr: "⏱ Une fois la recherche terminée (après 10 min ou si tu l’arrêtes), perdre coûte des points dès la partie suivante", ar: "⏱ عند انتهاء البحث (بعد 10 دقائق أو إذا أوقفته) ستُخصم النقاط عند الخسارة بدءًا من المباراة التالية", de: "⏱ Endet die Suche (nach 10 Min. oder wenn du sie stoppst), kosten Niederlagen ab der nächsten Partie wieder Punkte", pt: "⏱ Quando a busca terminar (após 10 min ou se você parar), perder tira pontos a partir da próxima partida", ru: "⏱ Когда поиск закончится (через 10 мин или если остановить), со следующей игры за поражение снова снимаются очки", ja: "⏱ さがすのが終わったら（10分たつか止めたら）、次の対戦から負けると減点されます", th: "⏱ เมื่อเลิกหา (ครบ 10 นาทีหรือกดหยุด) ตั้งแต่เกมถัดไปแพ้จะเสียแต้ม", vi: "⏱ Khi ngừng tìm (sau 10 phút hoặc khi bạn dừng), từ trận sau thua sẽ bị trừ điểm", id: "⏱ Setelah pencarian selesai (10 menit atau kamu hentikan), mulai laga berikutnya kalah akan mengurangi poin", tw: "⏱ 尋找結束後（10 分鐘到了或手動停止），從下一局起輸了會扣分"))
                            .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.7)).multilineTextAlignment(.center)
                    }
                    if !won && shield {
                        Text(tr("🛡️ 기사의 방패! 오늘 첫 패배라 점수를 지켰어요", "🛡️ Knight's shield! First loss today — no points lost",
                                zh: "🛡️ 骑士之盾！今天第一次输，分数保住了", hi: "🛡️ नाइट की ढाल! आज की पहली हार — कोई अंक नहीं कटे", es: "🛡️ ¡Escudo de caballero! Primera derrota de hoy: sin perder puntos",
                                fr: "🛡️ Bouclier du chevalier ! 1re défaite du jour : aucun point perdu", ar: "🛡️ درع الفارس! أول خسارة اليوم — لم تخسر نقاطًا", de: "🛡️ Ritterschild! Erste Niederlage heute – keine Punkte verloren",
                                pt: "🛡️ Escudo do cavaleiro! 1ª derrota de hoje: sem perder pontos", ru: "🛡️ Щит рыцаря! Первое поражение сегодня — очки сохранены",
                                ja: "🛡️ 騎士の盾！今日最初の負けなので点数を守ったよ", th: "🛡️ โล่อัศวิน! แพ้ครั้งแรกของวันนี้ — ไม่เสียแต้ม", vi: "🛡️ Khiên hiệp sĩ! Thua lần đầu hôm nay — không mất điểm", id: "🛡️ Perisai ksatria! Kalah pertama hari ini — poin aman", tw: "🛡️ 騎士之盾！今天第一次輸，分數保住了"))
                            .font(.system(size: 15, weight: .black)).multilineTextAlignment(.center).foregroundColor(Color(hex: 0x4F6FB8))
                    }
                    if won && rabbitStreak > 0 { rabbitResult }
                    if won && unicornCoins > 0 { unicornResult }
                    // 📦 보물상자 · 🔮 예언 점수 절반
                    ForEach(extraLines, id: \.self) { line in
                        Text(line).font(.system(size: 15, weight: .black)).multilineTextAlignment(.center).foregroundColor(Color(hex: 0x6A4FD8))
                    }
                    coinSummary
                    if friendly {
                        Text(tr("🤝 친선전 (오늘 이 친구와는 점수가 걸린 \(Shop.friendRatedPerDay)판을 다 했어요)",
                                "🤝 Friendly match (you've played today's \(Shop.friendRatedPerDay) scored games with this friend)",
                                zh: "🤝 友谊赛（今天与这位好友的 \(Shop.friendRatedPerDay) 局计分赛已用完）",
                                hi: "🤝 दोस्ताना मैच (आज इस दोस्त के साथ \(Shop.friendRatedPerDay) अंकों वाले गेम हो चुके)", es: "🤝 Amistoso (ya jugaste las \(Shop.friendRatedPerDay) partidas con puntos de hoy con este amigo)",
                                fr: "🤝 Match amical (les \(Shop.friendRatedPerDay) parties notées du jour avec cet ami sont jouées)",
                                ar: "🤝 مباراة ودية (لعبت اليوم \(Shop.friendRatedPerDay) مباريات بنقاط مع هذا الصديق)", de: "🤝 Freundschaftsspiel (die \(Shop.friendRatedPerDay) gewerteten Partien mit diesem Freund sind heute gespielt)",
                                pt: "🤝 Amistoso (as \(Shop.friendRatedPerDay) partidas com pontos de hoje com este amigo já foram jogadas)",
                                ru: "🤝 Товарищеский матч (сегодняшние \(Shop.friendRatedPerDay) игр на очки с этим другом сыграны)",
                                ja: "🤝 フレンドリーマッチ（今日はこの友だちとの点数付き\(Shop.friendRatedPerDay)戦を終えました）", th: "🤝 แมตช์มิตรภาพ (วันนี้เล่นนับแต้มกับเพื่อนคนนี้ครบ \(Shop.friendRatedPerDay) เกมแล้ว)", vi: "🤝 Trận giao hữu (hôm nay đã đủ \(Shop.friendRatedPerDay) trận tính điểm với bạn này)", id: "🤝 Laga persahabatan (sudah \(Shop.friendRatedPerDay) laga berpoin dengan teman ini hari ini)", tw: "🤝 友誼賽（今天與這位好友的 \(Shop.friendRatedPerDay) 局計分賽已用完）"))
                            .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.text.opacity(0.75)).multilineTextAlignment(.center)
                    }
                    if boosted, (delta ?? 0) > 0 {
                        Text(t("🚀 ×3 부스터 적용!")).font(.system(size: 16, weight: .black)).foregroundColor(UiColor.primaryDark)
                    }
                    if let r = rewardOffer {
                        Text(tf("📺 로비로 갈 때 광고를 보면 {0}점을 돌려받아요", r))
                            .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent).multilineTextAlignment(.center)
                    }
                }
                if let share { WinShareButton(share: share).padding(.top, 6) }
                HStack(spacing: 10) {
                    if let again = onNextStage ?? onAgain {
                        Button(againLabel, action: again)
                            .foregroundColor(UiColor.text)
                            .padding(.horizontal, 18).padding(.vertical, 10)
                            .overlay(Capsule().stroke(UiColor.text.opacity(0.4)))
                    }
                    Button(t("로비로"), action: onLobby)
                        .foregroundColor(.white)
                        .padding(.horizontal, 18).padding(.vertical, 10)
                        .background(Capsule().fill(UiColor.primary))
                }
                .padding(.top, 10)
            }
            .padding(28)
            .background(RoundedRectangle(cornerRadius: 32).fill(.white))
            .padding(32)
        }
    }

    /// 🗺️ 모험: 이겼으면 다음 이야기(마지막이면 다시 하기), 졌으면 다시 도전
    private var againLabel: String {
        guard stage != nil else { return t("한 판 더") }
        if onNextStage != nil { return StageText.next }
        return won ? StageText.again : StageText.retry
    }

    private var reasonText: String {
        switch reason {
        case "forfeit": return won ? t("상대가 나갔어요") : t("기권했어요")
        case "timeout": return won ? t("상대가 시간을 넘겼어요") : t("시간을 넘겼어요")
        default: return won ? t("상대 방울을 모두 터뜨렸어요!") : t("내 방울이 모두 터졌어요")
        }
    }
}

/// 친구 대전에서 한 사람이 끝내 안 들어와 승패 없이 취소된 판
struct AbortOverlay: View {
    let onLobby: () -> Void

    var body: some View {
        ZStack {
            Color(red: 0x30 / 255, green: 0x20 / 255, blue: 0x40 / 255).opacity(0.53).ignoresSafeArea()
            VStack(spacing: 10) {
                Text(tr("대전 취소", "Battle cancelled", zh: "对战已取消", hi: "मुकाबला रद्द", es: "Batalla cancelada", fr: "Duel annulé", ar: "أُلغيت المباراة", de: "Duell abgebrochen", pt: "Batalha cancelada", ru: "Бой отменён", ja: "対戦キャンセル", th: "ยกเลิกการแข่ง", vi: "Đã hủy trận", id: "Laga dibatalkan", tw: "對戰已取消"))
                    .font(.system(size: 28, weight: .black)).foregroundColor(UiColor.text)
                Text(tr("상대가 들어오지 않아 대전을 취소했어요. 점수는 그대로예요", "Your opponent never joined, so the battle was cancelled. No points changed",
                        zh: "对手没有进入，对战已取消，分数不变", hi: "विरोधी कभी नहीं आया, इसलिए मुकाबला रद्द हुआ। अंक नहीं बदले", es: "Tu rival no entró, así que se canceló. Sin cambios de puntos",
                        fr: "Ton adversaire n’est pas venu, le duel est annulé. Aucun point changé", ar: "لم ينضم خصمك أبدًا، لذا أُلغيت المباراة. لم تتغير النقاط", de: "Dein Gegner kam nicht, das Duell wurde abgebrochen. Keine Punkte verändert",
                        pt: "Seu rival não entrou, a batalha foi cancelada. Pontos sem mudança", ru: "Соперник не зашёл, бой отменён. Очки не изменились",
                        ja: "相手が入ってこなかったので対戦をキャンセルしました。点数は変わりません", th: "คู่แข่งไม่เข้ามา การแข่งจึงถูกยกเลิก แต้มไม่เปลี่ยน", vi: "Đối thủ không vào nên trận bị hủy. Điểm không đổi", id: "Lawan tidak masuk, jadi laga dibatalkan. Poin tidak berubah", tw: "對手沒有進入，對戰已取消，分數不變"))
                    .foregroundColor(UiColor.text.opacity(0.7)).multilineTextAlignment(.center)
                Button(t("로비로"), action: onLobby)
                    .foregroundColor(.white)
                    .padding(.horizontal, 18).padding(.vertical, 10)
                    .background(Capsule().fill(UiColor.primary))
                    .padding(.top, 6)
            }
            .padding(28)
            .background(RoundedRectangle(cornerRadius: 32).fill(.white))
            .padding(32)
        }
    }
}

/// 방울 원 반지름 (맞는 효과 크기)
private struct BubbleRadiiKey: PreferenceKey {
    static let defaultValue: [String: CGFloat] = [:]
    static func reduce(value: inout [String: CGFloat], nextValue: () -> [String: CGFloat]) {
        value.merge(nextValue()) { $1 }
    }
}

/// 방울 가운데 위치 (날아가는 효과의 출발·도착점)
private struct BubbleCentersKey: PreferenceKey {
    static let defaultValue: [String: CGPoint] = [:]
    static func reduce(value: inout [String: CGPoint], nextValue: () -> [String: CGPoint]) {
        value.merge(nextValue()) { $1 }
    }
}
