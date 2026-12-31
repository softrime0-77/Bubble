import BubbleCore
import FirebaseFirestore
import Foundation

/// 서버에서 진행하는 대전 (랜덤 매칭, 또는 점수가 걸린 AI 대전). 판정·점수는 서버가 함.
@MainActor
final class OnlineGame: GameModel {
    let gameId: String
    let fallbackAi: Bool
    private let myUid: String

    @Published private(set) var board = Board()
    @Published private(set) var mySide: Side = .cat
    @Published private(set) var turn: Side = .cat
    @Published private(set) var finished = false
    @Published private(set) var winner: Side? = nil
    @Published private(set) var reason = ""
    @Published private(set) var log: [String] = []
    @Published private(set) var explosion: (Explosion, Int)? = nil
    @Published private(set) var lastShot: ShotInfo? = nil
    @Published private(set) var lucky: LuckyHit? = nil
    @Published private(set) var boxSave: BoxSave? = nil
    @Published private(set) var myRibbons = 0
    @Published private(set) var opponentRibbons = 0
    @Published private(set) var myLand = false
    @Published private(set) var opponentLand = false
    var tutorial: Int? { nil }
    @Published private(set) var rabbitStreak = 0
    @Published private(set) var rabbitCoins = 0
    @Published private(set) var unicornCoins = 0
    /// 🛡️ 기사의 방패로 점수를 지켰는지 · 🎭 변신 햄스터로 들어와 변신했는지
    @Published private(set) var myShield = false
    @Published private(set) var myMorph = false
    @Published private(set) var opponentMorph = false
    private var myMorphed = false
    private var opponentMorphed = false
    @Published private(set) var gameCoins = 0
    /// 이 판에서 내게 적용되는 캐릭터 효과 (지금 캐릭터 + 👯 쌍둥이가 고른 것)
    @Published private(set) var myFx: [Animal] = []
    @Published private(set) var opponentFx: [Animal] = []
    /// 🔮 이번 판에 예언을 썼는지, 지금 보여줄 힌트 (내가 수를 두면 사라짐)
    @Published private(set) var hintUsed = false
    @Published private(set) var hint: Move? = nil
    /// 📦 이긴 판에 보물상자에서 받은 것
    @Published private(set) var treasureCoins = 0
    @Published private(set) var treasurePotions = 0
    /// 🎅 이긴 판에 산타의 선물로 받은 💰
    @Published private(set) var santaCoins = 0
    /// 👑 왕의 하사금 💰 · 🌌 별 조각 ⭐와 💖 · 🏴‍☠️ 약탈 💰 (이긴 판)
    @Published private(set) var crownCoins = 0
    @Published private(set) var spaceStars = 0
    @Published private(set) var spacePotions = 0
    @Published private(set) var pirateCoins = 0
    @Published private(set) var pirateMap = 0
    /// 🍼 진 판에 받은 길냥이 동냥 💰 · 🕶️ 이긴 판에 훔친 효과
    @Published private(set) var strayCoins = 0
    @Published private(set) var spyLoot: [Animal] = []
    /// 🌙 이긴 판에 받은 밤냥이 💰
    @Published private(set) var nightCoins = 0
    @Published private(set) var deadline: Date? = nil
    /// 🤖 AI 차례가 시작된 때 (내 차례·사람 대전이면 nil)
    private var aiTurnSince: Date? = nil
    @Published private(set) var turnSec = Shop.defaultTurnSec
    @Published private(set) var busy = true
    @Published var selected: Int? = nil
    @Published private(set) var myName = ""
    @Published private(set) var opponentName = ""
    @Published private(set) var mySkin: Animal? = nil
    @Published private(set) var opponentSkin: Animal? = nil
    @Published private(set) var myClock: Animal? = nil
    @Published private(set) var opponentClock: Animal? = nil
    @Published private(set) var aiLevel: AiLevel? = nil
    @Published private(set) var scoreDelta: Int? = nil
    @Published private(set) var scoreBonus = 0
    @Published private(set) var notice: String? = nil
    @Published private(set) var myCountry: String? = nil
    @Published private(set) var opponentCountry: String? = nil
    @Published private(set) var myScore = 0
    @Published private(set) var opponentScore = 0
    @Published private(set) var loaded = false
    @Published private(set) var myBoost = false
    /// 친구 대전 / 그중 점수가 걸린 판
    @Published private(set) var isFriend = false
    @Published private(set) var friendRated = false
    @Published private(set) var noLossPenalty = false
    @Published private(set) var stage: Int? = nil
    @Published private(set) var stageCoins = 0
    @Published private(set) var stagePotions = 0
    @Published private(set) var stageWraps = 0
    /// 👋 이모지
    @Published private(set) var canEmote = false
    @Published private(set) var myEmote: EmoteShow? = nil
    @Published private(set) var opponentEmote: EmoteShow? = nil
    @Published private(set) var emotesMuted = false
    private var emoteListener: ListenerRegistration?
    private var lastEmoteSent = Date.distantPast
    private var lastEmoteAt: Date? = nil
    private var firstEmote = true

    private var lastMove = -1
    /// 상대 방울이 날아가는 동안 들어온 서버 상태 (부딪힌 뒤에 반영)
    private var holding = false
    private var heldDoc: OnlineGameDoc?
    private var listener: ListenerRegistration?
    private var timerTask: Task<Void, Never>?

    var myTurn: Bool { loaded && !finished && !busy && turn == mySide }
    var isAi: Bool { aiLevel != nil }
    var isOnline: Bool { true }
    var friendlyMatch: Bool { isFriend && !friendRated }
    /// 🔮 예언을 쓸 수 있는 판 (점수가 걸린 AI 대전 + 예언 효과)
    var canOracle: Bool { isAi && stage == nil && !finished && myFx.contains(.oracle) }

    /// 🔮 예언 보기: 서버가 고른 가장 좋은 수를 받아 화면에 보여줌 (한 판 1번, 이기면 점수 절반)
    func oracleHint() {
        guard canOracle, !hintUsed, myTurn else { return }
        let id = gameId
        Task {
            do {
                let m = try await OnlineService.shared.oracleHint(id)
                hint = m
                hintUsed = true
            } catch {
                notice = error.localizedDescription
            }
        }
    }

    init(gameId: String, uid: String, fallbackAi: Bool = false) {
        self.gameId = gameId
        self.myUid = uid
        self.fallbackAi = fallbackAi
        listener = OnlineService.shared.listenGame(gameId) { [weak self] g in self?.merge(g) }
        // 시간 초과 감시: 온라인은 상대가, AI 대전은 내가 시간을 넘기면 서버에 알림 (판정은 서버)
        timerTask = Task { [weak self] in
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 1_000_000_000)
                guard let self, !self.finished else { continue }
                // 🤖 AI 차례가 너무 오래 이어지면(서버 순간 오류) 서버에 이어서 두게 함
                if let since = self.aiTurnSince, Date().timeIntervalSince(since) > 8 {
                    self.aiTurnSince = Date()
                    _ = try? await OnlineService.shared.call("claimTimeout", ["gameId": self.gameId])
                }
                guard let d = self.deadline else { continue }
                let lateIsMe = self.isAi
                if (self.turn == self.mySide) == lateIsMe,
                   Date() > d.addingTimeInterval(Double(OnlineService.timeoutGraceMs) / 1000) {
                    _ = try? await OnlineService.shared.call("claimTimeout", ["gameId": self.gameId])
                }
            }
        }
    }

    private func merge(_ g: OnlineGameDoc) {
        if holding { heldDoc = g; return }
        guard let side = g.side(of: myUid) else { return }
        // 상대가 둔 수: 효과(날아가기 · 분할 · 부활)를 먼저 보여주고, 끝난 뒤에 판을 바꿈
        if g.moveNo != lastMove, lastMove >= 0, let by = g.lastBy, by != side, let mv = g.lastMove {
            var shot = ShotInfo.of(by, mv, id: g.moveNo)
            if shot.kind == .revive && g.lastNineLife { shot.nine = true; shot.nineLeft = g.lastNineLeft }
            lastShot = shot
            holding = true
            heldDoc = g
            Task { [weak self] in
                try? await Task.sleep(nanoseconds: UInt64(shot.holdSec * 1_000_000_000))
                guard let self else { return }
                self.holding = false
                if let d = self.heldDoc {
                    self.heldDoc = nil
                    self.apply(d)
                }
            }
            return
        }
        apply(g)
    }

    /// 🎭 변신 알림 한 줄 ([skin]이 morph 그대로면 변신 실패)
    private static func morphLine(_ skin: Animal?, mine: Bool) -> String {
        let a = skin ?? .morph
        if a == .morph {
            return mine
                ? tr("🎭 변신… 실패! 이번 판은 그대로예요", "🎭 Transform… fail! Staying as is this time",
                     zh: "🎭 变身……失败！这局保持原样", hi: "🎭 रूप बदलना… विफल! इस बार वैसे ही रहेंगे", es: "🎭 Transformación… ¡fallida!", fr: "🎭 Transformation… ratée !",
                     ar: "🎭 تحوّل… فشل! ستبقى كما أنت هذه المرة", de: "🎭 Verwandlung… misslungen!", pt: "🎭 Transformação… falhou!", ru: "🎭 Превращение… не вышло!", ja: "🎭 へんしん…失敗！今回はそのまま", th: "🎭 แปลงร่าง… ไม่สำเร็จ! ตานี้เป็นแบบเดิม", vi: "🎭 Biến hình… thất bại! Trận này giữ nguyên", id: "🎭 Berubah… gagal! Kali ini tetap seperti semula", tw: "🎭 變身……失敗！這局保持原樣")
                : tr("🎭 상대 변신… 실패!", "🎭 Rival's transform… failed!", zh: "🎭 对手变身……失败！", hi: "🎭 विरोधी का रूप बदलना… विफल!", es: "🎭 ¡El rival no logró transformarse!",
                     fr: "🎭 L’adversaire a raté sa transformation !", ar: "🎭 تحوّل الخصم… فشل!", de: "🎭 Gegner-Verwandlung misslungen!", pt: "🎭 O rival falhou na transformação!", ru: "🎭 Соперник не превратился!", ja: "🎭 相手のへんしん…失敗！", th: "🎭 คู่แข่งแปลงร่าง… ไม่สำเร็จ!", vi: "🎭 Đối thủ biến hình… thất bại!", id: "🎭 Lawan berubah… gagal!", tw: "🎭 對手變身……失敗！")
        }
        let n = a.label
        return mine
            ? tr("🎭 펑! \(n) 변신! 이제부터 효과도 그대로", "🎭 Poof! You became \(n) — its effect is on!",
                 zh: "🎭 砰！变身为\(n)！效果开启", hi: "🎭 पूफ़! आप \(n) बन गए — उसका असर चालू है!", es: "🎭 ¡Puf! Ahora eres \(n), con su efecto", fr: "🎭 Pouf ! Tu deviens \(n), avec son effet",
                 ar: "🎭 بوف! أصبحت \(n) — تأثيره يعمل الآن!", de: "🎭 Puff! Du bist jetzt \(n) – mit Effekt", pt: "🎭 Puf! Você virou \(n), com o efeito", ru: "🎭 Пуф! Теперь вы \(n) — с эффектом", ja: "🎭 ポン！\(n)にへんしん！効果もそのまま", th: "🎭 ปุ๊บ! คุณกลายเป็น \(n) — ได้พลังด้วย!", vi: "🎭 Bùm! Bạn biến thành \(n) — hiệu ứng đã bật!", id: "🎭 Puf! Kamu jadi \(n) — efeknya aktif!", tw: "🎭 砰！變身為\(n)！效果開啟")
            : tr("🎭 펑! 상대 변신 → \(n)", "🎭 Poof! Your rival became \(n)",
                 zh: "🎭 砰！对手变成了\(n)", hi: "🎭 पूफ़! विरोधी \(n) बन गया", es: "🎭 ¡Puf! Tu rival ahora es \(n)", fr: "🎭 Pouf ! L’adversaire devient \(n)",
                 ar: "🎭 بوف! أصبح خصمك \(n)", de: "🎭 Puff! Dein Gegner ist jetzt \(n)", pt: "🎭 Puf! O rival virou \(n)", ru: "🎭 Пуф! Соперник стал: \(n)", ja: "🎭 ポン！相手が\(n)にへんしん", th: "🎭 ปุ๊บ! คู่แข่งกลายเป็น \(n)", vi: "🎭 Bùm! Đối thủ biến thành \(n)", id: "🎭 Puf! Lawan jadi \(n)", tw: "🎭 砰！對手變成了\(n)")
    }

    private func apply(_ g: OnlineGameDoc) {
        guard let side = g.side(of: myUid) else { return }
        let newMove = g.moveNo != lastMove && g.moveNo > 0
        if newMove && !g.lastText.isEmpty { log = Array(([g.lastText] + log).prefix(30)) }
        // 🧶 털실냥 분할 💰 · 📦 상자냥이 뽁뽁이를 챙김 · 🐈‍⬛ 목숨으로 부활: 수 설명 위에 한 줄
        if newMove {
            var catLines: [String] = []
            if case .split? = g.lastMove, g.lastCoins > 0, g.fx(g.lastBy ?? side).contains(.yarnCat) { catLines.append(NewCatText.yarnLine(g.lastCoins)) }
            if g.lastBoxSave { catLines.append(NewCatText.boxLine) }
            if g.lastNineLife { catLines.append(NewCatText.nineLine) }
            if !catLines.isEmpty { log = Array((catLines + log).prefix(30)) }
        }
        // 🎭 방금 변신했으면 맨 위에 "펑! ○○ 변신!" 한 줄
        let iMorphed = side == .cat ? g.catMorphed : g.hamMorphed
        let theyMorphed = side == .cat ? g.hamMorphed : g.catMorphed
        if theyMorphed && !opponentMorphed { log = Array(([Self.morphLine(g.skin(side.opponent), mine: false)] + log).prefix(30)) }
        if iMorphed && !myMorphed { log = Array(([Self.morphLine(g.skin(side), mine: true)] + log).prefix(30)) }
        myMorphed = iMorphed
        opponentMorphed = theyMorphed
        if newMove, let es = g.explodedSide { explosion = (Explosion(side: es, index: g.explodedIndex), g.moveNo) }
        // 💰 복냥이(+1) · 🐉 아기 용(+2)
        let gained = g.lastCoins > 0 ? g.lastCoins : (g.lastLucky ? 1 : 0)
        if newMove, gained > 0, let by = g.lastBy, case let .add(_, _, to)? = g.lastMove {
            lucky = LuckyHit(side: by, to: to, id: g.moveNo, coins: gained)
        }
        // 📦 상자냥: 막은 방울에서 상자에 쏙 + 가운데 카드
        if newMove, g.lastBoxSave, let by = g.lastBy, case let .add(_, _, to)? = g.lastMove {
            boxSave = BoxSave(side: by.opponent, index: to, id: g.moveNo, wraps: g.lastBoxWraps)
        }
        // 🧶 털실냥: 분할한 내 방울에서 💰 +2
        if newMove, gained > 0, let by = g.lastBy, case let .split(from)? = g.lastMove {
            lucky = LuckyHit(side: by, to: from, id: g.moveNo, coins: gained, own: true)
        }
        if newMove { notice = nil }
        if newMove || g.finished { hint = nil }
        lastMove = g.moveNo
        mySide = side
        board = g.board
        turn = g.turn
        finished = g.finished
        winner = g.winner
        reason = g.reason
        aiLevel = g.vsAi
        myName = g.name(side)
        opponentName = g.vsAi.map { lv in
            tr("AI 친구 (\(lv.label))", "AI Buddy (\(lv.label))", zh: "AI 伙伴（\(lv.label)）", hi: "AI दोस्त (\(lv.label))", es: "Amigo IA (\(lv.label))",
               fr: "Copain IA (\(lv.label))", ar: "رفيق الذكاء الاصطناعي (\(lv.label))", de: "KI-Kumpel (\(lv.label))", pt: "Amigo IA (\(lv.label))", ru: "ИИ-друг (\(lv.label))", ja: "AIフレンド（\(lv.label)）", th: "เพื่อน AI (\(lv.label))", vi: "Bạn AI (\(lv.label))", id: "Teman AI (\(lv.label))", tw: "AI 夥伴（\(lv.label)）")
        } ?? g.name(side.opponent)
        mySkin = g.skin(side)
        myClock = g.clock(side)
        opponentClock = g.clock(side.opponent)
        myRibbons = side == .cat ? g.catStreak : g.hamStreak
        opponentRibbons = side == .cat ? g.hamStreak : g.catStreak
        rabbitStreak = g.winner == side ? g.rabbitStreak : 0
        rabbitCoins = g.winner == side ? g.rabbitCoins : 0
        unicornCoins = g.winner == side ? g.unicornCoins : 0
        myShield = side == .cat ? g.catShield : g.hamShield
        myMorph = side == .cat ? g.catMorph : g.hamMorph
        opponentMorph = side == .cat ? g.hamMorph : g.catMorph
        gameCoins = side == .cat ? g.catCoins : g.hamCoins
        myFx = g.fx(side)
        opponentFx = g.fx(side.opponent)
        hintUsed = g.hintUsed || hintUsed
        treasureCoins = g.winner == side ? g.treasureCoins : 0
        treasurePotions = g.winner == side ? g.treasurePotions : 0
        santaCoins = g.winner == side ? g.santaCoins : 0
        crownCoins = g.winner == side ? g.crownCoins : 0
        spaceStars = g.winner == side ? g.spaceStars : 0
        spacePotions = g.winner == side ? g.spacePotions : 0
        pirateCoins = g.winner == side ? g.pirateCoins : 0
        pirateMap = g.winner == side ? g.pirateMap : 0
        strayCoins = g.winner != nil && g.winner != side ? g.strayCoins : 0
        spyLoot = g.winner == side ? g.spyLoot : []
        nightCoins = g.winner == side ? g.nightCoins : 0
        opponentSkin = g.skin(side.opponent)
        myCountry = g.country(side)
        opponentCountry = g.country(side.opponent)
        myLand = g.land(side)
        opponentLand = g.land(side.opponent)
        myScore = g.score(side)
        opponentScore = g.score(side.opponent)
        scoreDelta = g.delta(side)
        scoreBonus = g.bonus(side)
        myBoost = g.boost(side)
        isFriend = g.vsFriend
        friendRated = g.rated
        noLossPenalty = g.vsAi != nil && g.fromMatch
        stage = g.stage
        stageCoins = g.stageCoins
        stagePotions = g.stagePotions
        stageWraps = g.stageWraps
        // 🗺️ 모험의 상대는 "AI 친구" 대신 고양이 이름
        if let n = g.stage { opponentName = Stages.of(n).cat.label }
        canEmote = g.vsAi == nil && !g.finished
        // 👋 상대 이모지 듣기 (사람끼리 대전만, 한 번)
        if emoteListener == nil && g.vsAi == nil {
            let oppUid = side == .cat ? g.hamUid : g.catUid
            emoteListener = OnlineService.shared.listenEmotes(gameId: gameId, uid: oppUid) { [weak self] e, at in
                self?.receiveEmote(e, at: at)
            }
        }
        // AI 대전은 내 차례에만 시간 제한
        let timed = !(g.vsAi != nil && g.turn != side)
        turnSec = g.turnMs(g.turn) / 1000
        aiTurnSince = !timed && !g.finished ? Date() : nil
        deadline = timed && !g.finished ? g.turnStartedAt.addingTimeInterval(Double(g.turnMs(g.turn)) / 1000) : nil
        busy = false
        loaded = true
        if g.turn != side { selected = nil }
    }

    func play(_ move: Move) {
        guard myTurn, GameLogic.isLegal(board, mySide, move) else { return }
        busy = true
        selected = nil
        Task {
            do {
                _ = try await OnlineService.shared.call("submitMove", ["gameId": gameId, "move": move.encoded])
            } catch {
                busy = false
                notice = error.localizedDescription
            }
        }
    }

    private func receiveEmote(_ i: Int, at: Date) {
        // 들어오기 전에 보낸 오래된 이모지는 띄우지 않음
        let fresh = !firstEmote || Date().timeIntervalSince(at) < 10
        firstEmote = false
        guard at != lastEmoteAt else { return }
        lastEmoteAt = at
        guard fresh, let e = Emote(rawValue: i), !emotesMuted, !finished else { return }
        opponentEmote = EmoteShow(emote: e)
        Music.shared.sfx(.select)
    }

    /// 👋 이모지 보내기: 내 말풍선은 바로 띄우고, 서버에는 조용히 보냄
    func sendEmote(_ e: Emote) {
        guard canEmote, !finished, Date().timeIntervalSince(lastEmoteSent) >= Emote.cooldown else { return }
        lastEmoteSent = Date()
        myEmote = EmoteShow(emote: e)
        let id = gameId, uid = myUid
        Task { try? await OnlineService.shared.sendEmote(gameId: id, uid: uid, emote: e.rawValue) }
    }

    func toggleEmoteMute() {
        emotesMuted.toggle()
        if emotesMuted { opponentEmote = nil }
    }

    /// 나가기: 진행 중이면 기권
    func leave() {
        if !finished {
            let id = gameId
            Task { _ = try? await OnlineService.shared.call("forfeit", ["gameId": id]) }
        }
        stop()
    }

    func stop() {
        listener?.remove()
        listener = nil
        emoteListener?.remove()
        emoteListener = nil
        timerTask?.cancel()
    }
}
