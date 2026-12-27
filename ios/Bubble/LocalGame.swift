import BubbleCore
import Foundation

/// 폰 안에서 하는 AI 연습 게임 (점수 없음). 1단계 범위.
@MainActor
final class LocalGame: GameModel {
    let level: AiLevel
    let mySide: Side
    private let ai: Ai

    @Published private(set) var board = Board()
    @Published private(set) var turn: Side = .cat
    @Published private(set) var finished = false
    @Published private(set) var winner: Side? = nil
    @Published private(set) var reason = ""
    @Published private(set) var log: [String] = []
    @Published private(set) var explosion: (Explosion, Int)? = nil
    @Published private(set) var lastShot: ShotInfo? = nil
    var lucky: LuckyHit? { nil }
    var boxSave: BoxSave? { nil }
    var myRibbons: Int { 0 }
    var myLand: Bool { false }
    var opponentLand: Bool { false }
    var opponentRibbons: Int { 0 }
    var rabbitStreak: Int { 0 }
    var rabbitCoins: Int { 0 }
    var unicornCoins: Int { 0 }
    var myShield: Bool { false }
    var gameCoins: Int { 0 }
    @Published private(set) var deadline: Date? = nil
    @Published private(set) var busy = false
    @Published var selected: Int? = nil

    private var explosionId = 0
    private var timerTask: Task<Void, Never>?

    var myTurn: Bool { !finished && !busy && turn == mySide }
    var turnSec: Int { level.turnSec }
    var myName: String { t("나") }
    /// 로컬 연습은 캐릭터를 쓰지 않음 (🎓 튜토리얼의 유니콘과 CI 데모 스크린샷에서만 넣음)
    @Published var mySkin: Animal? = nil
    @Published var opponentSkin: Animal? = nil
    /// ⏱ 로컬 연습은 시계 햄스터를 쓰지 않음 (CI 데모 스크린샷에서만 넣음)
    @Published var myClock: Animal? = nil
    @Published var opponentClock: Animal? = nil
    var isAi: Bool { true }
    var isOnline: Bool { false }
    var scoreDelta: Int? { nil }
    var scoreBonus: Int { 0 }
    @Published private(set) var notice: String? = nil
    /// 🎓 튜토리얼 단계 (0~3 안내 중, 4 끝). nil이면 일반 연습
    @Published private(set) var tutorial: Int? = nil
    /// 👋 튜토리얼에서 💬 이모지를 직접 눌러 봄 (서버 없이 화면에만)
    @Published private(set) var tutorialGreet = false
    @Published private(set) var myEmote: EmoteShow? = nil
    @Published private(set) var opponentEmote: EmoteShow? = nil
    @Published private(set) var emotesMuted = false
    var canEmote: Bool { tutorial != nil }
    private var lastEmoteSent = Date.distantPast
    var myBoost: Bool { false }
    var friendlyMatch: Bool { false }
    var noLossPenalty: Bool { false }
    var opponentName: String {
        if tutorial != nil { return tr("연습 친구", "Practice buddy", zh: "练习伙伴", hi: "अभ्यास साथी", es: "Compañero de práctica", fr: "Partenaire d’entraînement", ar: "رفيق التدريب", de: "Trainingspartner", pt: "Parceiro de treino", ru: "Напарник по тренировке", ja: "れんしゅう相手", th: "เพื่อนซ้อม", vi: "Bạn tập", id: "Teman latihan", tw: "練習夥伴") }
        return tr("AI 친구 (\(level.label))", "AI Buddy (\(level.label))", zh: "AI 伙伴（\(level.label)）", hi: "AI दोस्त (\(level.label))",
           es: "Amigo IA (\(level.label))", fr: "Copain IA (\(level.label))", ar: "رفيق الذكاء الاصطناعي (\(level.label))",
           de: "KI-Kumpel (\(level.label))", pt: "Amigo IA (\(level.label))", ru: "ИИ-друг (\(level.label))", ja: "AIフレンド（\(level.label)）", th: "เพื่อน AI (\(level.label))", vi: "Bạn AI (\(level.label))", id: "Teman AI (\(level.label))", tw: "AI 夥伴（\(level.label)）")
    }

    init(level: AiLevel, mySide: Side? = nil) {
        self.level = level
        self.ai = Ai(level: level)
        self.mySide = mySide ?? (Bool.random() ? .cat : .hamster)
        startTurn()
        timerTask = Task { [weak self] in
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 200_000_000)
                self?.checkTimeout()
            }
        }
    }

    /// 🎓 튜토리얼: 정해진 판, 상대는 정해진 수로 반격, 시간 제한 없음
    init(tutorial: Bool) {
        self.level = .easy
        self.ai = Ai(level: .easy)
        self.mySide = .cat
        self.board = TutorialScript.board
        self.tutorial = 0
        self.tutorialGreet = true
        // 🦄 튜토리얼에서는 내 캐릭터를 유니콘 햄스터로 (맛보기, 모습만)
        self.mySkin = .unicorn
        self.turn = .cat
        Track.tutorialBegin()
        Track.tutorialStep(1)
    }

    /// 👋 튜토리얼: 첫 인사면 연습 친구가 👋로 답하고 방울 안내로 넘어감
    func sendEmote(_ e: Emote) {
        guard tutorial != nil, Date().timeIntervalSince(lastEmoteSent) >= Emote.cooldown else { return }
        lastEmoteSent = Date()
        myEmote = EmoteShow(emote: e)
        guard tutorialGreet else { return }
        Task { [weak self] in
            try? await Task.sleep(nanoseconds: 1_200_000_000)
            guard let self, self.tutorial != nil else { return }
            self.opponentEmote = EmoteShow(emote: .hi)
            self.tutorialGreet = false
            Track.tutorialStep(2)
            Music.shared.sfx(.select)
        }
    }

    func toggleEmoteMute() {
        emotesMuted.toggle()
        if emotesMuted { opponentEmote = nil }
    }

    deinit { timerTask?.cancel() }

    /// 스크린샷/미리보기용 판 설정
    func setDemo(board: Board, log: [String]) {
        self.board = board
        self.log = log
        turn = mySide
        // CI 스크린샷이 실행 8초 뒤에 찍히므로 그때 게이지가 반쯤 남아 있게
        deadline = Date().addingTimeInterval(Double(level.turnSec) + 2)
    }

    func play(_ move: Move) {
        if let step = tutorial {
            guard step < TutorialScript.moves.count, myTurn else { return }
            guard !tutorialGreet, move == TutorialScript.moves[step] else {
                notice = tr("👆 손가락이 가리키는 곳을 눌러 주세요", "👆 Tap where the finger points", zh: "👆 请点手指指着的地方", hi: "👆 जहाँ उंगली दिखा रही है वहाँ दबाएँ", es: "👆 Toca donde señala el dedo", fr: "👆 Touche là où le doigt montre", ar: "👆 اضغط حيث يشير الإصبع", de: "👆 Tippe dort, wo der Finger zeigt", pt: "👆 Toque onde o dedo aponta", ru: "👆 Нажмите туда, куда показывает палец", ja: "👆 指がさしているところをタップしてね", th: "👆 แตะตรงที่นิ้วชี้", vi: "👆 Chạm vào chỗ ngón tay chỉ", id: "👆 Ketuk yang ditunjuk jari", tw: "👆 請點手指指著的地方")
                selected = nil
                return
            }
            notice = nil
            apply(mySide, move)
            selected = nil
            tutorial = step + 1
            if finished { Track.tutorialWin() } else { Track.tutorialStep(TutorialScript.number(step + 1, greet: false)) }
            guard !finished, step < TutorialScript.replies.count, let reply = TutorialScript.replies[step] else {
                turn = mySide
                return
            }
            // 이번엔 상대 차례: 잠깐 뒤 정해진 수로 반격 (방울이 날아가 부딪힌 뒤 판이 바뀜)
            busy = true
            Task { [weak self] in
                try? await Task.sleep(nanoseconds: 1_600_000_000)
                guard let self, self.tutorial != nil, !self.finished else { return }
                let shot = ShotInfo.of(self.mySide.opponent, reply, id: (self.lastShot?.id ?? 0) + 1)
                self.lastShot = shot
                try? await Task.sleep(nanoseconds: UInt64(shot.holdSec * 1_000_000_000))
                guard self.tutorial != nil, !self.finished else { return }
                self.apply(self.mySide.opponent, reply)
                self.busy = false
            }
            return
        }
        guard myTurn, GameLogic.isLegal(board, mySide, move) else { return }
        apply(mySide, move)
        selected = nil
        startTurn()
    }

    func stop() { timerTask?.cancel() }

    private func apply(_ side: Side, _ move: Move) {
        guard let r = try? GameLogic.apply(board, side, move) else { return }
        board = r.board
        turn = side.opponent
        log = Array(([MoveText.describe(r.info)] + log).prefix(30))
        if let e = r.exploded {
            explosionId += 1
            explosion = (e, explosionId)
        }
        if let w = r.board.winner {
            finished = true
            winner = w
            reason = "normal"
            deadline = nil
        }
    }

    /// 차례 시작: 내 차례면 타이머, AI 차례면 잠시 생각한 뒤 둠
    private func startTurn() {
        guard !finished else { return }
        if turn == mySide {
            deadline = Date().addingTimeInterval(Double(level.turnSec))
            busy = false
        } else {
            deadline = nil
            busy = true
            // 쉬움은 처음 하는 사람이 판을 볼 수 있게 1초쯤 더 천천히
            let extra: UInt64 = level == .easy ? 1_000_000_000 : 0
            Task { [weak self] in
                try? await Task.sleep(nanoseconds: UInt64.random(in: 700_000_000...1_400_000_000) + extra)
                guard let self, !self.finished else { return }
                let m = self.ai.choose(self.board, self.turn)
                // 방울이 날아가 부딪힌 뒤(분할·부활도 효과가 끝난 뒤)에 판을 바꿈
                let shot = ShotInfo.of(self.turn, m, id: (self.lastShot?.id ?? 0) + 1)
                self.lastShot = shot
                try? await Task.sleep(nanoseconds: UInt64(shot.holdSec * 1_000_000_000))
                guard !self.finished else { return }
                self.apply(self.turn, m)
                self.busy = false
                self.startTurn()
            }
        }
    }

    private func checkTimeout() {
        guard !finished, turn == mySide, let d = deadline, Date() > d else { return }
        finished = true
        winner = mySide.opponent
        reason = "timeout"
        deadline = nil
    }
}
