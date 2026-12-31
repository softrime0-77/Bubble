import BubbleCore
import Foundation

/// 게임 화면이 쓰는 공통 모양. 폰 안의 AI 연습(LocalGame)과 서버 대전(OnlineGame)이 같이 따름.
@MainActor
protocol GameModel: ObservableObject {
    var board: Board { get }
    var mySide: Side { get }
    var turn: Side { get }
    var finished: Bool { get }
    var winner: Side? { get }
    var reason: String { get }
    var log: [String] { get }
    var explosion: (Explosion, Int)? { get }
    /// 상대가 방금 둔 "더하기" 수 (방울이 날아가는 효과). 판은 날아가 부딪힌 뒤에 바뀜.
    var lastShot: ShotInfo? { get }
    /// 마지막 💰 복냥이 효과 (맞은 방울에서 동전이 튀어나옴). 서버 대전만
    var lucky: LuckyHit? { get }
    /// 📦 마지막으로 상자냥이 뽁뽁이를 챙긴 일 (가운데 카드). 서버 대전만
    var boxSave: BoxSave? { get }
    /// 🐰 연승 토끼 리본 수
    var myRibbons: Int { get }
    var opponentRibbons: Int { get }
    /// 🚩 독립 햄스터 (🌈 땅 주인)인지: 공격하면 무지개 깃발 (서버 대전만)
    var myLand: Bool { get }
    var opponentLand: Bool { get }
    /// 🐰 내가 연승 토끼로 이겼을 때: 이번 판으로 된 연승과 받은 💰
    var rabbitStreak: Int { get }
    var rabbitCoins: Int { get }
    /// 🦄 내가 유니콘으로 이겼을 때 받은 💰
    var unicornCoins: Int { get }
    /// 🛡️ 내가 기사의 방패로 점수를 지켰는지 (서버 대전만)
    var myShield: Bool { get }
    /// 이번 판에 내 캐릭터(복냥이·아기 용)로 받은 💰 합계
    var gameCoins: Int { get }
    var deadline: Date? { get }
    /// 이번 차례 제한 시간 (초)
    var turnSec: Int { get }
    var myTurn: Bool { get }
    var selected: Int? { get set }
    var myName: String { get }
    var opponentName: String { get }
    var mySkin: Animal? { get }
    var opponentSkin: Animal? { get }
    /// ⏱ 이번 판에 쓴 시계 햄스터 (장착 캐릭터와 따로: 시작 알림 · 승리 효과에 한 겹 더)
    var myClock: Animal? { get }
    var opponentClock: Animal? { get }
    /// AI 상대인지 (로컬 연습 또는 점수가 걸린 서버 AI 대전)
    var isAi: Bool { get }
    /// 서버 대전인지 (점수가 걸림)
    var isOnline: Bool { get }
    /// 끝난 뒤 바뀐 점수 (서버 대전), 그중 계급 보너스
    var scoreDelta: Int? { get }
    var scoreBonus: Int { get }
    var notice: String? { get }
    /// 이번 판에 ×3 부스터를 썼는지 (서버 랜덤 매칭)
    var myBoost: Bool { get }
    /// 친구 대전인데 하루 제한을 넘겨 점수가 없는 친선전인지
    var friendlyMatch: Bool { get }
    /// 🎲 랜덤 매칭에서 넘어온 AI 대전 (서버 확인): 져도·나가도 감점 없음
    var noLossPenalty: Bool { get }
    /// 🗺️ 햄스터 모험 스테이지 번호 (아니면 nil)와 처음 이겨서 받은 💰 · 💖
    var stage: Int? { get }
    var stageCoins: Int { get }
    var stagePotions: Int { get }
    var stageWraps: Int { get }
    /// 🎓 튜토리얼 단계 (서버 대전은 항상 nil)
    var tutorial: Int? { get }
    func play(_ move: Move)
    /// 👋 이모지를 주고받을 수 있는 판 (사람끼리 온라인 대전)
    var canEmote: Bool { get }
    var myEmote: EmoteShow? { get }
    var opponentEmote: EmoteShow? { get }
    var emotesMuted: Bool { get }
    func sendEmote(_ e: Emote)
    func toggleEmoteMute()
    /// 🎓 튜토리얼 첫 단계: 💬로 👋 인사하기
    var tutorialGreet: Bool { get }
}

/// 로컬 연습 · 튜토리얼은 이모지 없음
extension GameModel {
    var canEmote: Bool { false }
    var myEmote: EmoteShow? { nil }
    var opponentEmote: EmoteShow? { nil }
    var emotesMuted: Bool { false }
    func sendEmote(_ e: Emote) {}
    func toggleEmoteMute() {}
    var tutorialGreet: Bool { false }
    var stage: Int? { nil }
    var stageCoins: Int { 0 }
    var stagePotions: Int { 0 }
    var stageWraps: Int { 0 }
}

/// [side]가 [from] 방울로 (상대 or 자기) [to] 방울을 침. [id]가 바뀔 때마다 한 번 날림.
struct ShotInfo: Equatable {
    let side: Side
    let from: Int
    let toOpponent: Bool
    let to: Int
    let id: Int
    var kind: ShotKind = .add
    /// 🐈‍⬛ 부활물약 대신 아홉목숨냥 목숨으로 부활했는지 · 쓰고 남은 목숨 (모르면 -1)
    var nine = false
    var nineLeft = -1

    /// 수 하나를 효과 표식으로 (분할은 빈 옆 방울로, 부활은 그 자리)
    static func of(_ side: Side, _ move: Move, id: Int) -> ShotInfo {
        switch move {
        case let .add(from, toOpponent, to): return ShotInfo(side: side, from: from, toOpponent: toOpponent, to: to, id: id)
        case let .split(from): return ShotInfo(side: side, from: from, toOpponent: false, to: 1 - from, id: id, kind: .split)
        case let .revive(index): return ShotInfo(side: side, from: index, toOpponent: false, to: index, id: id, kind: .revive)
        }
    }

    /// 판이 바뀌기 전에 효과를 보여줄 시간 (초)
    var holdSec: Double { kind == .revive ? ReviveBurst.dropSec : FlyingShot.flySec }
}

/// 효과 종류: 더하기(날아가 치기) · 분할(가위로 잘라 옆으로) · 부활(물약)
enum ShotKind { case add, split, revive }

/// 💰 복냥이 효과가 터짐: [side]가 상대 [to] 방울을 쳐서 💰 +1
/// 📦 상자냥이 막은 뽁뽁이를 챙김: [side] 막은 쪽, [index] 막은 방울, [wraps] 그대로인 보유 뽁뽁이 (모르면 -1)
struct BoxSave: Equatable {
    let side: Side
    let index: Int
    let id: Int
    var wraps: Int = -1
}

struct LuckyHit: Equatable {
    let side: Side
    let to: Int
    let id: Int
    var coins: Int = 1
    /// 동전이 튀어나올 방울: 공격이면 맞은 상대 방울, own이면 내 방울 (🧶 털실냥 분할)
    var own: Bool = false
}
