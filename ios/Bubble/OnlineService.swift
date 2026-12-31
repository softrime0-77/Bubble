import AuthenticationServices
import BubbleCore
import FirebaseAuth
import FirebaseCore
import FirebaseFirestore
import FirebaseFunctions
import GoogleSignIn
import SwiftUI
import UIKit

/// 프로필 (users/{uid})
struct Profile: Equatable {
    var uid: String
    var name: String
    var score: Int
    var wins: Int
    var losses: Int
    var potions: Int = 0
    var coins: Int = 0
    var admin: Bool = false
    var boosts: Int = 0
    var boostOn: Bool = false
    /// 🫧 뽁뽁이 남은 개수와 장착 여부 (장착하면 모든 대전에 1개 들고 감)
    var wraps: Int = 0
    var wrapOn: Bool = false
    var animals: [Animal: Int] = [:]
    /// 장착한 캐릭터 (nil이면 기본 햄스터). ⏱ 시계 햄스터는 여기 없고 clock에
    var equipped: Animal? = nil
    /// ⏱ 적용 중인 시계 햄스터 (장착 캐릭터와 따로, 1개만. 남은 개수가 없으면 nil)
    var clock: Animal? = nil
    var refCode: String? = nil
    var referrals: Int = 0
    var referred: Bool = false
    /// 나라 (ISO 2글자, 랭킹 국기용)
    var country: String? = nil
    /// 산 유료 스킨들
    var skins: Set<Animal> = []
    /// 광고 제거를 샀는지 (전면 광고 안 나옴)
    var noAds = false
    /// 첫 포인트 구매를 했는지 (안 했으면 첫 구매 2배)
    var firstBuyDone = false
    /// 가입 시각 (ms). 첫 구매 2배는 가입 후 7일 동안만
    var createdAt: Int? = nil
    /// 💰 복냥이로 오늘 받은 포인트 (luckyDay가 오늘일 때만 유효)
    var luckyDay: String? = nil
    var luckyCoins = 0
    /// 🐉 아기 용으로 오늘 받은 포인트, 🐰 연승
    var dragonDay: String? = nil
    var dragonCoins = 0
    /// 🐰 연승 토끼로 오늘 받은 포인트 (rabbitDay가 오늘일 때만 유효)
    var rabbitDay: String? = nil
    var rabbitCoins = 0
    /// 🦄 유니콘 무지개 축복으로 오늘 받은 포인트 (unicornDay가 오늘일 때만 유효)
    var unicornDay: String? = nil
    var unicornCoins = 0
    /// 🛡️ 기사의 방패를 마지막으로 쓴 날 (오늘이면 오늘은 이미 씀)
    var knightDay: String? = nil
    /// 📦 보물상자를 오늘 연 횟수 (treasureDay가 오늘일 때만 유효)
    var treasureDay: String? = nil
    var treasureCount = 0
    /// 🎅 산타의 선물로 오늘 받은 💰 (santaDay가 오늘일 때만 유효)
    var santaDay: String? = nil
    var santaCoins = 0
    /// 👑 왕의 하사금으로 오늘 받은 💰 (crownDay가 오늘일 때만 유효)
    var crownDay: String? = nil
    var crownCoins = 0
    /// 🌌 지금 모은 ⭐ 별 조각 (0~9)과 오늘 바꾼 💖 (spaceDay가 오늘일 때만 유효)
    var spaceStars = 0
    var spaceDay: String? = nil
    var spacePotions = 0
    /// 🏴‍☠️ 약탈로 오늘 받은 💰 (pirateDay가 오늘일 때만 유효)
    var pirateDay: String? = nil
    var pirateCoins = 0
    /// 🏴‍☠️ 해적으로 랜덤 매칭 연승 수 (🗺️ 보물지도용)
    var pirateStreak = 0
    /// 🍼 길냥이 동냥 · 🥷 닌자냥 번개 손으로 오늘 받은 💰 (Day가 오늘일 때만 유효)
    var strayDay: String? = nil
    var strayCoins = 0
    var ninjaDay: String? = nil
    var ninjaCoins = 0
    /// 🕶️ 스파이냥이 훔쳐 둔 효과 (다음 판에 같이 씀)
    var spyLoot: [Animal] = []
    /// 🧶 털실냥 · 🌙 밤냥이로 오늘 받은 💰, 📦 상자냥이 오늘 챙긴 뽁뽁이 수 (Day가 오늘일 때만 유효)
    var yarnDay: String? = nil
    var yarnCoins = 0
    var nightDay: String? = nil
    var nightCoins = 0
    var boxDay: String? = nil
    var boxSaves = 0
    /// 🐈‍⬛ 아홉목숨냥: 목숨을 쓴 달(서버 monthKey)과 그 달에 쓴 수
    var nineMonth: String? = nil
    var nineUsed = 0
    /// 👯 쌍둥이 햄스터가 같이 쓸 캐릭터 (nil이면 아직 안 고름 → 서버가 앞의 2개)
    var twinPick: [String]? = nil
    var winStreak = 0
    /// ✏️ 닉네임: 첫 무료 변경을 썼는지, 가진 변경권 수
    var freeRenameUsed = false
    var renameTickets = 0
    /// 🎓 튜토리얼: 보상까지 받았는지 / 한 번 봤는지(건너뛰기 포함)
    var tutorialDone = false
    /// 🗺️ 햄스터 모험에서 깬 스테이지 수 (0~5)
    var stageClear = 0
    var tutorialSeen = false
    /// 출석: 마지막으로 받은 날(한국 시간)과 연속 일수
    var checkinDay: String? = nil
    var checkinStreak = 0
    /// 일일 미션 진행도 (missionDay가 오늘일 때만 유효)
    var missionDay: String? = nil
    var mPlay = 0
    var mWin = 0
    var mRandom = 0
    var mClaimed: Set<String> = []
    /// 🎁 오늘 점수를 선물한 친구 수 (미션 GIFT3)
    var mGift = 0
    /// 광고로 받은 부활물약 (오늘 몇 번)
    var potionAdDay: String? = nil
    var potionAds = 0
    /// 주간 랭킹 보상 (아직 안 봤으면 팝업)
    var weeklyReward: WeeklyReward? = nil
    /// 🌈 땅을 사서 독립했는지 ("독립 햄스터" 칭호, 랭킹 표시)
    var land = false
    /// 🌈 독립한 날 (엔딩 크레딧용)
    var landAt: Date? = nil
    /// 🎁 스타터팩(×3 부스터 3개)을 받았는지
    var starterPack = false
    /// 💰 쓸 수 있는 점수(서버 wallet). 상점·땅은 여기서만 빠지고 score(계급·랭킹)는 그대로. 없으면 score와 같음
    var walletRaw: Int? = nil
    var wallet: Int { walletRaw ?? score }
    var rank: Rank { Rank.of(score) }
    /// 다이아·핑크다이아 단계(I·II·III)까지
    var tier: Tier { Tier.of(score) }
    func animalCount(_ a: Animal) -> Int { animals[a] ?? 0 }
}

/// 주간 랭킹 보상 안내
struct WeeklyReward: Equatable {
    var week: String
    var rank: Int
    var coins: Int
    var seen: Bool
    /// 순위 보상이 아니라 참여 보상(💰50, 대전 1판 이상)
    var play: Bool = false
}

/// 📅 주간 랭킹: TOP 100 + 내 순위 · 이번 주가 끝나는 시각
struct WeeklyRanking: Equatable {
    var week: String
    var endsAt: Date
    var rows: [RankRow]
    /// 내 순위 (이번 주 대전을 안 했으면 nil)
    var myRank: Int?
    var myPts: Int
    /// 지금 순위대로 끝나면 받을 💰
    var myCoins: Int
    /// 🏆 지난주 TOP 3 (보상 받은 사람만)
    var lastTop: [RankRow] = []
    /// TOP 100 밖이면 내 위아래 2명 + 나 (안이면 비어 있음)
    var around: [RankRow] = []
}

/// 랭킹 한 줄 (내 주변 순위 · 주간 랭킹)
struct RankRow: Identifiable, Equatable {
    var uid: String
    var rank: Int
    var name: String
    var score: Int
    var country: String?
    var wins: Int? = nil
    var losses: Int? = nil
    /// 지금 보이는 캐릭터 (nil이면 기본 고양이)
    var look: Animal? = nil
    /// 🌈 독립 햄스터
    var land = false
    /// 📅 주간 랭킹: 이번 주에 대전으로 얻은 점수 (누적 랭킹이면 nil)
    var weekPts: Int? = nil
    var id: String { uid }
}

/// 게임 문서 (games/{id}) — 안드로이드 OnlineRepository.toGame과 같은 필드
struct OnlineGameDoc {
    var id: String
    var catUid: String
    var hamUid: String
    var catName: String
    var hamName: String
    var catScore: Int
    var hamScore: Int
    var board: Board
    var turn: Side
    var finished: Bool
    var winner: Side?
    var reason: String
    var lastText: String
    var explodedSide: Side?
    var explodedIndex: Int
    var moveNo: Int
    var turnStartedAt: Date
    var catTurnMs: Int
    var hamTurnMs: Int
    var catDelta: Int?
    var hamDelta: Int?
    var catBonus: Int
    var hamBonus: Int
    var catSkin: Animal?
    var hamSkin: Animal?
    /// ⏱ 이번 판에 쓴 시계 햄스터 (장착 캐릭터와 따로)
    var catClock: Animal? = nil
    var hamClock: Animal? = nil
    var catCountry: String?
    var hamCountry: String?
    var vsAi: AiLevel?
    var catBoost: Bool
    var hamBoost: Bool
    var vsFriend: Bool = false
    var rated: Bool = false
    /// 🎲 랜덤 매칭에서 상대가 없어 넘어온 AI 대전 (서버가 확인함): 져도·나가도 감점 없음
    var fromMatch: Bool = false
    /// 🗺️ 햄스터 모험 스테이지 번호 (아니면 nil)와 처음 이겨서 받은 💰 · 💖
    var stage: Int? = nil
    var stageCoins: Int = 0
    var stagePotions: Int = 0
    var stageWraps: Int = 0
    /// 🚩 독립 햄스터 (🌈 땅 주인): VS 입장 연출 · 깃발 자국
    var catLand: Bool = false
    var hamLand: Bool = false
    /// 마지막 수와 둔 쪽 (방울이 날아가는 효과용)
    var lastMove: Move? = nil
    var lastBy: Side? = nil
    /// 마지막 공격에서 💰 복냥이 효과가 터졌는지
    var lastLucky: Bool = false
    /// 이번 수로 받은 💰 (복냥이 1 · 아기 용 2), 🐰 시작할 때 연승 리본 수
    var lastCoins: Int = 0
    /// 📦 막은 뽁뽁이를 상자냥이 다시 챙겼는지 · 🐈‍⬛ 방금 부활에 목숨을 썼는지
    var lastBoxSave: Bool = false
    var lastNineLife: Bool = false
    /// 🐈‍⬛ 목숨을 쓰고 이번 달에 남은 목숨 (모르면 -1)
    var lastNineLeft: Int = -1
    /// 📦 상자냥이 챙겼을 때 막은 쪽이 가진 뽁뽁이 (그대로인 개수, 모르면 -1)
    var lastBoxWraps: Int = -1
    var catStreak: Int = 0
    var hamStreak: Int = 0
    /// 🐰 이긴 쪽이 이 판으로 된 연승과 받은 💰 (연승 토끼일 때만)
    var rabbitStreak: Int = 0
    var rabbitCoins: Int = 0
    /// 🦄 이긴 쪽이 유니콘 무지개 축복으로 받은 💰
    var unicornCoins: Int = 0
    /// 이번 판에 캐릭터(복냥이·아기 용)로 받은 💰 합계
    var catCoins: Int = 0
    var hamCoins: Int = 0
    /// 🛡️ 이 판에서 기사의 방패로 점수를 지켰는지, 🎭 변신 햄스터로 들어와 변신했는지
    var catShield: Bool = false
    var hamShield: Bool = false
    var catMorph: Bool = false
    var hamMorph: Bool = false
    /// 🎭 첫 수를 두고 변신을 마쳤는지 (변신 실패면 skin은 그대로 morph)
    var catMorphed: Bool = false
    var hamMorphed: Bool = false
    /// 👯 쌍둥이 햄스터가 이번 판에 같이 쓰는 효과
    var catFx: [Animal] = []
    var hamFx: [Animal] = []
    /// 🔮 예언 힌트를 썼는지 (이기면 점수 절반)
    var hintUsed: Bool = false
    /// 📦 이긴 쪽이 보물상자에서 받은 것
    var treasureCoins: Int = 0
    var treasurePotions: Int = 0
    /// 🎅 이긴 쪽이 산타의 선물로 받은 💰
    var santaCoins: Int = 0
    /// 👑 왕의 하사금 💰 · 🌌 별 조각 ⭐와 바꾼 💖 · 🏴‍☠️ 약탈 💰 (이긴 쪽)
    var crownCoins: Int = 0
    var spaceStars: Int = 0
    var spacePotions: Int = 0
    var pirateCoins: Int = 0
    /// 🗺️ 이긴 쪽이 보물지도로 받은 💰
    var pirateMap: Int = 0
    /// 🍼 진 쪽이 길냥이 동냥으로 받은 💰 · 🕶️ 이긴 쪽이 훔친 효과
    var strayCoins: Int = 0
    var spyLoot: [Animal] = []
    /// 🌙 이긴 쪽이 밤냥이로 받은 💰
    var nightCoins: Int = 0

    /// 이 판에서 [s]에게 적용되는 캐릭터 효과 (지금 캐릭터 + 👯 쌍둥이가 고른 것). 서버 fxOf와 같게
    func fx(_ s: Side) -> [Animal] { (skin(s).map { [$0] } ?? []) + (s == .cat ? catFx : hamFx) }

    func side(of uid: String) -> Side? { uid == catUid ? .cat : uid == hamUid ? .hamster : nil }
    func name(_ s: Side) -> String { s == .cat ? catName : hamName }
    func score(_ s: Side) -> Int { s == .cat ? catScore : hamScore }
    func turnMs(_ s: Side) -> Int { s == .cat ? catTurnMs : hamTurnMs }
    func delta(_ s: Side) -> Int? { s == .cat ? catDelta : hamDelta }
    func bonus(_ s: Side) -> Int { s == .cat ? catBonus : hamBonus }
    func skin(_ s: Side) -> Animal? { s == .cat ? catSkin : hamSkin }
    func clock(_ s: Side) -> Animal? { s == .cat ? catClock : hamClock }
    func country(_ s: Side) -> String? { s == .cat ? catCountry : hamCountry }
    func boost(_ s: Side) -> Bool { s == .cat ? catBoost : hamBoost }
    func land(_ s: Side) -> Bool { s == .cat ? catLand : hamLand }
}

struct ServerError: LocalizedError {
    let message: String
    /// 통신 끊김·서버 순간 오류처럼 다시 하면 될 수 있는 오류
    var temporary = false
    var errorDescription: String? { message }
}

/// Firebase 연결: 구글 로그인, 프로필, 매칭, 대전. 점수·판정은 모두 서버(Cloud Functions)가 함.
@MainActor
final class OnlineService: ObservableObject {
    static let shared = OnlineService()

    static let startScore = 1000
    static let turnLimitMs = 20_000
    static let timeoutGraceMs = 2_500
    static let matchTimeout: TimeInterval = 10
    /// 랜덤 매칭 중 서버 호출 간격 ("아직 기다리는 중" 신호 + 상대 찾기).
    /// 잡히는 건 대기열 문서 실시간 구독으로 바로 알기 때문에 길어도 됨 (서버의 QUEUE_STALE_MS 15초보다 충분히 짧게)
    static let matchPollInterval: TimeInterval = 3
    /// 매칭 호출이 일시적 오류로 실패했을 때 이어서 다시 해 보는 횟수와 간격 (0.7초, 1.4초 뒤)
    static let matchRetries = 2
    static let matchRetryNs: UInt64 = 700_000_000
    /// 🔁 AI 대전으로 넘어간 뒤에도 사람 상대를 찾는 시간 (매칭 버튼을 누른 때부터)
    static let matchBackground: TimeInterval = 10 * 60
    /// 그동안 서버에 "아직 기다려요"를 보내는 간격 (서버는 15초 소식이 없으면 대기열에서 뺌)
    static let matchBackgroundPoll: TimeInterval = 5
    /// 매칭 중 다른 사람이 나를 잡으면 대기열 문서 구독이 여기에 gameId를 넣음
    private var matchedGameId: String?

    /// GoogleService-Info.plist가 있어야 온라인 기능이 켜짐
    let available: Bool

    @Published private(set) var uid: String? = nil
    @Published private(set) var profile: Profile? = nil
    @Published private(set) var leaderboard: [Profile] = []
    /// TOP 100 밖이면 내 순위와 내 위아래 2명
    @Published private(set) var myRank: Int? = nil
    @Published private(set) var aroundMe: [RankRow] = []
    /// 로비 랭킹 탭: true 📅 주간 (기본) · false 🏆 누적
    @Published private(set) var weeklyTab = true
    /// 📅 주간 랭킹 (nil이면 아직 못 불러옴)
    @Published private(set) var weekly: WeeklyRanking? = nil
    /// 친구가 보낸 대전 링크의 코드 (로그인돼 있고 로비면 RootView가 바로 들어감)
    @Published var pendingBattle: String? = nil
    static let leaderboardSize = 100
    /// 친구를 기다리는 최대 시간 (서버 FRIEND_ROOM_TTL_MS와 같게)
    static let friendWait: TimeInterval = 600
    private var rankedAtScore: Int? = nil
    private var rankTask: Task<Void, Never>? = nil
    @Published private(set) var loading = false
    @Published var error: String? = nil
    @Published var welcome: (kind: String, score: Int)? = nil
    @Published private(set) var onlineCount: Int? = nil
    /// 상점·초대 등 버튼 처리 중
    @Published private(set) var busy = false
    /// 잠깐 보여주는 안내 (구매 완료 등)
    @Published var info: String? = nil
    /// 승급 축하 화면 (새 점수)
    @Published var rankUpScore: Int? = nil
    /// 계급이 내려갔을 때 안내 팝업: (예전 계급, 지금 점수)
    @Published var rankDown: (from: Tier, score: Int)? = nil
    /// 출석 완료 축하 팝업 (몇 일째, 💰, 💖 물약)
    @Published var checkin: CheckinReward? = nil
    /// 미션 완료 축하 팝업 (미션 이름, 💰)
    @Published var mission: MissionReward? = nil
    /// 👥 친구 · 받은 친구 요청 · 최근 대전 5판 (nil이면 아직 못 불러옴)
    @Published var social: SocialInfo? = nil
    /// 친구 찾기 결과 (nil이면 아직 안 찾음)
    @Published var search: [SocialPlayer]? = nil
    @Published var socialBusy = false
    /// 🎁 친구 선물 팝업을 띄울지 (이 기기에 저장, 친구 창에서 켜고 끔)
    @Published var giftPopupOn = UserDefaults.standard.object(forKey: "gift_popup_on") as? Bool ?? true {
        didSet { UserDefaults.standard.set(giftPopupOn, forKey: "gift_popup_on") }
    }
    /// 이번 접속에서 선물 팝업을 닫았는지 (닫으면 다음 접속 때 다시 뜸)
    @Published var giftPopupClosed = false
    /// ⚔️ 나에게 온 대전 요청들
    @Published var challenges: [IncomingChallenge] = []
    /// 이미 수락/거절한 대전 요청
    var dismissedChallenges: Set<String> = []
    /// 앱이 화면에 있는지 (내려가면 바로 오프라인)
    var appActive = true
    /// 🎓 튜토리얼 끝에 상점으로 들어왔으면 상점 맨 위에 캐릭터 안내
    @Published var shopTour = false
    /// 🗺️ 로비의 햄스터 모험 팝업에서 펼친 스테이지 번호 (nil = 팝업 닫힘)
    @Published var adventure: Int? = nil
    /// 🌈 땅을 사서 독립! 엔딩 컷
    @Published var landEnding = false

    private var appleNonce: String? = nil
    private var infoTask: Task<Void, Never>? = nil
    private static let pendingInviteKey = "pending_invite"

    private var listeners: [ListenerRegistration] = []
    private var sessionTasks: [Task<Void, Never>] = []

    private lazy var db = Firestore.firestore()
    private lazy var functions = Functions.functions(region: "asia-northeast3")

    var needsLogin: Bool { available && uid == nil && !loading }

    /// 🎓 로그인 전에 한 튜토리얼: 폰에 기억해 두었다가 로그인하면 서버에 알리고 보상
    enum GuestTutorial: String { case started, skipped, done, used }
    @Published var guestTutorial = UserDefaults.standard.string(forKey: "guest_tutorial").flatMap(GuestTutorial.init(rawValue:)) {
        didSet { UserDefaults.standard.set(guestTutorial?.rawValue, forKey: "guest_tutorial") }
    }
    /// 이번 로그인에서는 튜토리얼 권하기를 띄우지 않음
    private(set) var guestTutorialUsed = false
    /// 🎓 튜토리얼 결과를 서버에 알리는 중 (보상 축하가 곧 뜰 수 있어 로비 안내는 기다림)
    @Published private(set) var tutorialSaving = false

    // MARK: 🧭 로비 안내 (처음 한 번) · 📅 출석 팝업 (하루 한 번)

    @Published private(set) var lobbyTourSeen = UserDefaults.standard.bool(forKey: "lobby_tour_seen")
    @Published private var checkinPopupDay = UserDefaults.standard.string(forKey: "checkin_popup_day")
    /// CI 스크린샷에서는 저절로 뜨는 팝업을 끔
    var quiet = false

    /// 다른 팝업·축하 화면이 없는 조용한 로비인지
    var lobbyCalm: Bool {
        guard let p = profile, available || quiet, !loading, !tutorialSaving, welcome == nil, !landEnding else { return false }
        guard mission == nil, checkin == nil, rankUpScore == nil, rankDown == nil else { return false }
        guard p.weeklyReward.map({ $0.seen }) ?? true, p.tutorialDone || p.tutorialSeen || guestTutorialUsed else { return false }
        if challenges.contains(where: { $0.expiresAt > Date() }) { return false }
        return !giftPopupOn || giftPopupClosed || (social?.pendingGifts.isEmpty ?? true)
    }

    func finishLobbyTour(play: Bool) {
        lobbyTourSeen = true
        UserDefaults.standard.set(true, forKey: "lobby_tour_seen")
        Track.lobbyTour(play ? "play" : "skip")
    }

    /// 오늘 출석을 아직 안 했고, 이 폰에서 오늘 출석 팝업을 띄운 적도 없음
    var checkinPopupDue: Bool {
        guard !quiet, let p = profile else { return false }
        let today = Self.today()
        return p.checkinDay != today && checkinPopupDay != today
    }

    func checkinPopupShown() {
        checkinPopupDay = Self.today()
        UserDefaults.standard.set(checkinPopupDay, forKey: "checkin_popup_day")
    }

    private init() {
        if Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil {
            FirebaseApp.configure()
            available = true
        } else {
            available = false
        }
    }

    func start() {
        guard available else { return }
        if let user = Auth.auth().currentUser, !user.isAnonymous {
            startSession(user.uid)
        }
    }

    // MARK: 로그인

    func signInWithGoogle() async {
        guard available, let clientID = FirebaseApp.app()?.options.clientID,
              let root = UIApplication.shared.connectedScenes
                .compactMap({ ($0 as? UIWindowScene)?.keyWindow?.rootViewController }).first
        else { return }
        GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: clientID)
        loading = true
        error = nil
        do {
            let result = try await GIDSignIn.sharedInstance.signIn(withPresenting: root)
            guard let idToken = result.user.idToken?.tokenString else { throw ServerError(message: "no token") }
            let credential = GoogleAuthProvider.credential(withIDToken: idToken, accessToken: result.user.accessToken.tokenString)
            let auth = try await Auth.auth().signIn(with: credential)
            startSession(auth.user.uid)
        } catch {
            loading = false
            let code = (error as NSError).code
            if Self.isBanned(error) {
                self.error = Self.bannedText
            } else if code != GIDSignInError.Code.canceled.rawValue {
                self.error = tr("구글 로그인에 실패했어요: \(error.localizedDescription)", "Google sign-in failed: \(error.localizedDescription)", zh: "Google 登录失败：\(error.localizedDescription)", hi: "Google साइन इन विफल: \(error.localizedDescription)", es: "Error al iniciar sesión con Google: \(error.localizedDescription)", fr: "Échec de la connexion Google : \(error.localizedDescription)", ar: "فشل تسجيل الدخول عبر Google: \(error.localizedDescription)", de: "Google-Anmeldung fehlgeschlagen: \(error.localizedDescription)", pt: "Falha no login com Google: \(error.localizedDescription)", ru: "Не удалось войти через Google: \(error.localizedDescription)", ja: "Googleログインに失敗しました：\(error.localizedDescription)", th: "เข้าสู่ระบบ Google ไม่สำเร็จ: \(error.localizedDescription)", vi: "Đăng nhập Google thất bại: \(error.localizedDescription)", id: "Gagal masuk Google: \(error.localizedDescription)", tw: "Google 登入失敗：\(error.localizedDescription)")
            }
        }
    }

    /// Sign in with Apple 버튼이 요청을 만들 때
    func prepareAppleRequest(_ request: ASAuthorizationAppleIDRequest) {
        let nonce = AppleNonce.make()
        appleNonce = nonce
        request.requestedScopes = [.email]
        request.nonce = AppleNonce.sha256(nonce)
    }

    /// Sign in with Apple 결과 → Firebase 로그인
    func finishAppleSignIn(_ result: Result<ASAuthorization, Error>) async {
        error = nil
        switch result {
        case let .failure(e):
            if (e as? ASAuthorizationError)?.code != .canceled { self.error = appleFailed(Self.errorDetail(e)) }
        case let .success(auth):
            // 어느 단계에서 막혔는지 문구로 구분 (심사 반려 때 원인 파악용)
            guard available else { error = appleFailed("server unavailable"); return }
            guard let cred = auth.credential as? ASAuthorizationAppleIDCredential else { error = appleFailed("no Apple credential"); return }
            guard let data = cred.identityToken, let token = String(data: data, encoding: .utf8) else { error = appleFailed("no token"); return }
            guard let nonce = appleNonce else { error = appleFailed("no nonce"); return }
            loading = true
            do {
                let credential = OAuthProvider.appleCredential(withIDToken: token, rawNonce: nonce, fullName: nil)
                let r = try await Auth.auth().signIn(with: credential)
                startSession(r.user.uid)
            } catch {
                loading = false
                self.error = Self.isBanned(error) ? Self.bannedText : appleFailed(Self.errorDetail(error))
            }
        }
    }

    /// 오류 문구 + 오류 영역·코드 (예: "... [FIRAuthErrorDomain 17004]") → 사용자가 캡처만 보내도 원인을 알 수 있게
    nonisolated static func errorDetail(_ error: Error) -> String {
        let ns = error as NSError
        var text = "\(ns.localizedDescription) [\(ns.domain) \(ns.code)]"
        if let under = ns.userInfo[NSUnderlyingErrorKey] as? NSError {
            text += " ← [\(under.domain) \(under.code)]"
        }
        return text
    }

    private func appleFailed(_ why: String) -> String {
        tr("Apple 로그인에 실패했어요: \(why)", "Apple sign-in failed: \(why)", zh: "Apple 登录失败：\(why)",
           hi: "Apple साइन इन विफल: \(why)", es: "Error al iniciar sesión con Apple: \(why)", fr: "Échec de la connexion Apple : \(why)",
           ar: "فشل تسجيل الدخول عبر Apple: \(why)", de: "Apple-Anmeldung fehlgeschlagen: \(why)", pt: "Falha ao entrar com a Apple: \(why)",
           ru: "Не удалось войти через Apple: \(why)", ja: "Appleでのログインに失敗しました：\(why)", th: "เข้าสู่ระบบ Apple ไม่สำเร็จ: \(why)", vi: "Đăng nhập Apple thất bại: \(why)", id: "Gagal masuk Apple: \(why)", tw: "Apple 登入失敗：\(why)")
    }

    /// Apple로 로그인한 계정인지 (계정 삭제 때 토큰 취소 필요)
    var signedInWithApple: Bool {
        Auth.auth().currentUser?.providerData.contains { $0.providerID == "apple.com" } ?? false
    }

    /// 계정 삭제: Apple 계정이면 Apple 토큰을 먼저 취소하고, 서버가 대전 기권·데이터·로그인 계정을 지움
    func deleteAccount() async {
        guard available, uid != nil, !busy else { return }
        busy = true
        defer { busy = false }
        do {
            if signedInWithApple {
                let nonce = AppleNonce.make()
                let cred = try await AppleAuthorizer().authorize(nonce: nonce)
                if let data = cred.authorizationCode, let code = String(data: data, encoding: .utf8) {
                    try await Auth.auth().revokeToken(withAuthorizationCode: code)
                }
            }
            _ = try await call("deleteAccount")
            signOut()
            show(t("계정이 삭제됐어요. 이용해 주셔서 고마워요 🐾"))
        } catch {
            if (error as? ASAuthorizationError)?.code == .canceled { return }
            self.error = t("계정을 삭제하지 못했어요") + ": " + error.localizedDescription
        }
    }

    // MARK: 닉네임 · 상점 · 초대

    /// 🛠 관리자: 닉네임(정확히)이나 uid로 찾기. 빈 칸이면 나
    func adminFind(_ query: String) async -> [AdminUser] {
        do {
            let r = try await call("adminFindUser", ["query": query.trimmingCharacters(in: .whitespaces)])
            let list = r["users"] as? [[String: Any]] ?? []
            return list.compactMap { m in
                guard let uid = m["uid"] as? String else { return nil }
                return AdminUser(uid: uid, name: m["name"] as? String ?? "", score: Self.int(m["score"]) ?? 0,
                                 coins: Self.int(m["coins"]) ?? 0, potions: Self.int(m["potions"]) ?? 0,
                                 banned: m["banned"] as? Bool ?? false)
            }
        } catch {
            self.error = error.localizedDescription
            return []
        }
    }

    /// 🟢 관리자: 접속자 목록 (지금 접속 중 · 최근 24시간). 실패하면 nil
    func adminOnline() async -> (online: [SocialPlayer], recent: [SocialPlayer])? {
        guard let r = try? await call("adminOnline") else { return nil }
        func players(_ key: String) -> [SocialPlayer] { (r[key] as? [[String: Any]] ?? []).compactMap { SocialPlayer($0) } }
        return (players("online"), players("recent"))
    }

    /// 🛠 관리자: 🔔 주간 랭킹 알림을 지금 나에게만 보내 보기
    func adminTestPush() async {
        await shopAction("🔔 테스트 알림을 보냈어요. 몇 초 안에 와요") {
            _ = try await call("testWeeklyPush")
        }
    }

    /// 🛠 관리자: 📊 판매 통계 (상점 판매 · 현금 결제 · 가진 사람 수)
    func adminSales() async -> AdminSales? {
        do {
            let r = try await call("adminSales")
            func n(_ v: Any?) -> Int { Self.int(v) ?? 0 }
            func periods<T>(_ v: Any?, _ row: ([String: Any]) -> T) -> [String: [String: T]] {
                var out: [String: [String: T]] = [:]
                for (p, m) in v as? [String: Any] ?? [:] {
                    var items: [String: T] = [:]
                    for (k, x) in m as? [String: Any] ?? [:] { if let d = x as? [String: Any] { items[k] = row(d) } }
                    out[p] = items
                }
                return out
            }
            var stores: [String: Int] = [:]
            for (k, v) in r["stores"] as? [String: Any] ?? [:] { stores[k] = n(v) }
            var owners: [String: Int] = [:]
            for (k, v) in r["owners"] as? [String: Any] ?? [:] { owners[k] = n(v) }
            return AdminSales(
                today: r["today"] as? String ?? "",
                since: r["since"] as? String,
                items: periods(r["items"]) { SaleStat(qty: n($0["qty"]), orders: n($0["orders"]), coins: n($0["coins"]), score: n($0["score"])) },
                paid: periods(r["paid"]) { PaidStat(n: n($0["n"]), refunded: n($0["refunded"])) },
                stores: stores, owners: owners,
                days: (r["days"] as? [[String: Any]] ?? []).map { SaleDay(day: $0["day"] as? String ?? "", orders: n($0["orders"]), coins: n($0["coins"]), score: n($0["score"])) })
        } catch {
            self.error = error.localizedDescription
            return nil
        }
    }

    /// 🛠 관리자: 🚩 처리 안 된 신고 (대상별)
    func adminReports() async -> [AdminReport]? {
        do {
            let r = try await call("adminReports")
            let list = r["reports"] as? [[String: Any]] ?? []
            return list.compactMap { m in
                guard let uid = m["target"] as? String else { return nil }
                var reasons: [String: Int] = [:]
                for (k, v) in (m["reasons"] as? [String: Any] ?? [:]) { reasons[k] = Self.int(v) ?? 0 }
                return AdminReport(uid: uid, name: m["name"] as? String ?? "", reportedName: m["targetName"] as? String ?? "",
                                   reasons: reasons, reporters: Self.int(m["reporters"]) ?? 0,
                                   lastAt: Double(Self.int(m["lastAt"]) ?? 0) / 1000, gameIds: m["gameIds"] as? [String] ?? [],
                                   score: Self.int(m["score"]), banned: m["banned"] as? Bool ?? false,
                                   exists: m["exists"] as? Bool ?? true, email: m["email"] as? String)
            }
        } catch {
            self.error = error.localizedDescription
            return nil
        }
    }

    /// 🛠 관리자: 신고를 문제없음으로 처리
    func adminDismiss(_ uid: String, name: String) async {
        await shopAction("🛠 \(name) 신고를 처리했어요 (문제없음)") {
            _ = try await call("adminResolveReports", ["uid": uid, "resolution": "dismissed"])
        }
    }

    /// 🛠 관리자: 닉네임을 Player####로 바꿈
    func adminResetName(_ uid: String, name: String) async {
        await shopAction("🛠 \(name) 닉네임을 Player####로 바꿨어요") {
            _ = try await call("adminRename", ["uid": uid])
        }
    }

    /// 🛠 관리자: ⛔ 이용 정지 / 해제
    func adminBan(_ uid: String, name: String, ban: Bool) async {
        await shopAction(ban ? "⛔ \(name) 이용을 정지했어요" : "✅ \(name) 정지를 풀었어요") {
            _ = try await call("adminBan", ["uid": uid, "ban": ban])
        }
    }

    /// 🛠 관리자: 점수 · 💰 · 💖 를 넣은 값으로 바꿈
    func adminSet(_ u: AdminUser, score: Int, coins: Int, potions: Int) async {
        await shopAction("🛠 \(u.name) 수정 완료 (점수 \(score) · 💰 \(coins) · 💖 \(potions))") {
            _ = try await call("adminSetPoints", ["uid": u.uid, "score": score, "coins": coins, "potions": potions])
        }
    }

    /// 닉네임 바꾸기 (서버): 첫 변경은 무료, 그다음은 ✏️ 변경권 1장
    func rename(_ raw: String) {
        let name = String(raw.trimmingCharacters(in: .whitespacesAndNewlines).prefix(12))
        guard uid != nil, !name.isEmpty else { return }
        Task {
            await shopAction(tr("✏️ 닉네임을 바꿨어요!", "✏️ Nickname changed!", zh: "✏️ 昵称已更改！", hi: "✏️ निकनेम बदल गया!", es: "✏️ ¡Apodo cambiado!", fr: "✏️ Pseudo modifié !",
                                ar: "✏️ تم تغيير الاسم المستعار!", de: "✏️ Spitzname geändert!", pt: "✏️ Apelido alterado!", ru: "✏️ Ник изменён!", ja: "✏️ ニックネームを変更しました！", th: "✏️ เปลี่ยนชื่อเล่นแล้ว!", vi: "✏️ Đã đổi biệt danh!", id: "✏️ Nama panggilan diganti!", tw: "✏️ 暱稱已更改！")) {
                _ = try await call("rename", ["name": name])
            }
        }
    }

    /// 잠깐 보여주는 안내
    func show(_ message: String) {
        info = message
        infoTask?.cancel()
        infoTask = Task {
            try? await Task.sleep(nanoseconds: 4_000_000_000)
            if !Task.isCancelled { info = nil }
        }
    }

    /// 상점 동작. 성공하면 [sound] 효과음 (🛒 구매 · ✨ 장착)
    private func shopAction(_ success: String, sound: Music.Sfx? = nil, _ action: () async throws -> Void) async {
        guard !busy else { return }
        busy = true
        error = nil
        defer { busy = false }
        do {
            try await action()
            if let sound { Music.shared.sfx(sound) }
            if !success.isEmpty { show(success) }
        } catch {
            self.error = error.localizedDescription
        }
    }

    func buy(_ item: String, label: String, qty: Int = 1) async {
        await shopAction(tf("{0} 구매 완료! 🎉", label), sound: .buy) { _ = try await call("buyItem", ["item": item, "qty": qty]) }
    }

    /// 🌈 땅 사기: 점수로만 (💰 상점 포인트 불가, 서버가 검사). 성공하면 독립 엔딩
    func buyLand() async {
        var ok = false
        await shopAction(tr("🌈 우리 땅이 생겼어요! 햄스터 독립 만세!", "🌈 We have our own land! Hamster independence!",
                            zh: "🌈 我们有自己的土地了！仓鼠独立万岁！", hi: "🌈 हमारी अपनी ज़मीन! हैम्स्टर आज़ाद!", es: "🌈 ¡Tenemos nuestra propia tierra! ¡Independencia hámster!", fr: "🌈 On a notre propre terre ! Indépendance des hamsters !", ar: "🌈 صارت لنا أرضنا! استقلال الهامستر!", de: "🌈 Wir haben unser eigenes Land! Hamster-Unabhängigkeit!", pt: "🌈 Temos nossa própria terra! Independência dos hamsters!", ru: "🌈 У нас своя земля! Хомяки свободны!", ja: "🌈 ぼくらの土地ができた！ハムスター独立ばんざい！", th: "🌈 เรามีดินแดนของเราแล้ว! แฮมสเตอร์ได้อิสรภาพ!", vi: "🌈 Ta đã có vùng đất riêng! Hamster độc lập!", id: "🌈 Kita punya lahan sendiri! Hamster merdeka!", tw: "🌈 我們有自己的土地了！倉鼠獨立萬歲！"), sound: .buy) {
            _ = try await call("buyItem", ["item": "LAND", "qty": 1])
            ok = true
        }
        if ok { rankDown = nil; landEnding = true }
    }

    func equip(_ animal: Animal?) async {
        await shopAction(animal.map { tf("{0} 장착!", $0.label) } ?? t("기본 캐릭터로 바꿨어요"), sound: .equip) {
            _ = try await call("equipAnimal", ["animal": animal.map { $0.rawValue as Any } ?? NSNull()])
        }
    }

    /// ⏱ 시계 햄스터 적용/해제 (nil이면 해제). 장착 캐릭터와 따로 1개만
    func applyClock(_ clock: Animal?) async {
        await shopAction(clock.map { ClockText.appliedToast($0.label) } ?? ClockText.removedToast, sound: .equip) {
            _ = try await call("applyClock", ["clock": clock.map { $0.rawValue as Any } ?? NSNull()])
        }
    }

    /// 👯 쌍둥이 햄스터가 같이 쓸 캐릭터 고르기 (최대 2개)
    func setTwinPick(_ pick: [Animal]) async {
        await shopAction(CharText.twinSaved, sound: .equip) {
            _ = try await call("setTwinPick", ["skins": pick.map { $0.rawValue }])
        }
    }

    /// 🔮 예언 힌트: AI 대전 내 차례에 한 판 1번. 서버가 고른 가장 좋은 수
    func oracleHint(_ gameId: String) async throws -> Move? {
        let r = try await call("oracleHint", ["gameId": gameId])
        return (r["move"] as? String).flatMap(Move.decode)
    }

    /// 🫧 뽁뽁이 장착/해제
    func setWrap(_ on: Bool) async {
        await shopAction(on ? WrapText.equippedToast : WrapText.removedToast) {
            _ = try await call("setWrap", ["on": on])
        }
    }

    func setBoost(_ on: Bool) async {
        await shopAction(on ? t("×3 부스터를 켰어요! 다음 게임에서 1개 써요") : t("×3 부스터를 껐어요")) {
            _ = try await call("setBoost", ["on": on])
        }
    }

    /// 내 추천 코드 만들기 (서버가 프로필 refCode에 저장)
    func loadReferralCode() {
        guard profile?.refCode == nil else { return }
        Task { _ = try? await call("getReferralCode") }
    }

    func redeemReferral(_ raw: String) async {
        guard let code = Self.normalizeCode(raw) else { return }
        await shopAction(t("코드를 입력했어요! 나도 친구도 +30점 🎁")) {
            _ = try await call("redeemReferral", ["code": code])
        }
    }

    /// 초대 링크로 앱이 열렸을 때: bubble://invite?code=… 또는 https://softrime0-77.github.io/Bubble/invite.html?code=…
    func receiveInvite(_ url: URL) {
        guard let c = URLComponents(url: url, resolvingAgainstBaseURL: false) else { return }
        let isApp = c.scheme == "bubble" && c.host == "invite"
        let isWeb = c.scheme == "https" && c.host == "softrime0-77.github.io" && c.path.hasPrefix("/Bubble/invite")
        guard isApp || isWeb else { return }
        // 친구 대전 링크: …?battle=ABC234
        if let battle = Self.normalizeCode(c.queryItems?.first { $0.name == "battle" }?.value) {
            pendingBattle = battle
            if profile == nil { show(tr("로그인하면 친구와 대전을 시작해요 ⚔️", "Sign in to start the battle with your friend ⚔️", zh: "登录后即可开始与朋友对战 ⚔️", hi: "दोस्त से मुकाबला शुरू करने के लिए साइन इन करें ⚔️", es: "Inicia sesión para empezar la batalla con tu amigo ⚔️", fr: "Connecte-toi pour lancer le duel avec ton ami ⚔️", ar: "سجّل الدخول لبدء المباراة مع صديقك ⚔️", de: "Melde dich an, um gegen deinen Freund zu spielen ⚔️", pt: "Entre para começar a batalha com seu amigo ⚔️", ru: "Войдите, чтобы начать бой с другом ⚔️", ja: "ログインすると友だちとの対戦が始まります ⚔️", th: "เข้าสู่ระบบเพื่อเริ่มแข่งกับเพื่อน ⚔️", vi: "Đăng nhập để đấu với bạn bè ⚔️", id: "Masuk untuk mulai tanding dengan teman ⚔️", tw: "登入後即可開始與朋友對戰 ⚔️")) }
            return
        }
        guard let code = Self.normalizeCode(c.queryItems?.first { $0.name == "code" }?.value) else { return }
        UserDefaults.standard.set(code, forKey: Self.pendingInviteKey)
        if let p = profile { redeemPendingInvite(p) }
    }

    /// 로그인 후 받아 둔 초대 코드를 자동으로 입력
    private func redeemPendingInvite(_ p: Profile) {
        guard let code = UserDefaults.standard.string(forKey: Self.pendingInviteKey) else { return }
        UserDefaults.standard.removeObject(forKey: Self.pendingInviteKey)
        guard !p.referred, code != p.refCode else { return }
        Task {
            do {
                _ = try await call("redeemReferral", ["code": code])
                show(tf("초대 코드 {0}가 입력됐어요! 나도 친구도 +30점 🎁", code))
            } catch {
                self.error = error.localizedDescription
            }
        }
    }

    static func normalizeCode(_ raw: String?) -> String? {
        let c = (raw ?? "").uppercased().filter { $0.isASCII && ($0.isLetter || $0.isNumber) }
        return c.count == 6 ? c : nil
    }

    static func inviteLink(_ code: String) -> String { "https://softrime0-77.github.io/Bubble/invite.html?code=\(code)" }
    static func battleLink(_ code: String) -> String { "https://softrime0-77.github.io/Bubble/invite.html?battle=\(code)" }

    /// 기기의 나라 (VS 화면·랭킹 국기)
    static var deviceCountry: String { Locale.current.region?.identifier ?? "" }

    private var leaderboardAt = Date.distantPast
    private var weeklyAt = Date.distantPast

    /// 🔔 알림을 눌러 앱이 열림 → 로비의 📅 주간 랭킹 탭
    func openWeekly() {
        if weeklyTab { Task { await refreshLeaderboard(force: true) } } else { selectRankTab(weekly: true) }
    }

    /// 로비 랭킹 탭 바꾸기 (📅 주간 / 🏆 누적). 바꾼 탭을 바로 새로고침
    func selectRankTab(weekly: Bool) {
        guard weeklyTab != weekly else { return }
        weeklyTab = weekly
        Task { await refreshLeaderboard() }
    }

    /// 📅 주간 랭킹 새로고침 (이번 주 대전으로 얻은 점수 순)
    private func refreshWeekly(force: Bool) async {
        guard uid != nil, force || Date().timeIntervalSince(weeklyAt) > 10 else { return }
        weeklyAt = Date()
        guard let r = try? await call("weeklyRanking") else { return }
        let me = r["me"] as? [String: Any]
        weekly = WeeklyRanking(
            week: r["week"] as? String ?? "",
            endsAt: Date(timeIntervalSince1970: Double(Self.int(r["endsAt"]) ?? 0) / 1000),
            rows: ((r["rows"] as? [[String: Any]]) ?? []).compactMap(Self.rankRow(from:)),
            myRank: me.flatMap { Self.int($0["rank"]) },
            myPts: me.flatMap { Self.int($0["pts"]) } ?? 0,
            myCoins: me.flatMap { Self.int($0["coins"]) } ?? 0,
            lastTop: ((r["lastTop"] as? [[String: Any]]) ?? []).compactMap(Self.rankRow(from:)),
            around: ((r["around"] as? [[String: Any]]) ?? []).compactMap(Self.rankRow(from:)))
    }

    private static func rankRow(from d: [String: Any]) -> RankRow? {
        guard let uid = d["uid"] as? String, let rank = int(d["rank"]) else { return nil }
        return RankRow(uid: uid, rank: rank, name: d["name"] as? String ?? "Player",
                       score: int(d["score"]) ?? startScore, country: d["country"] as? String,
                       wins: int(d["wins"]), losses: int(d["losses"]),
                       look: (d["look"] as? String).flatMap { Animal(rawValue: $0) },
                       land: d["land"] as? Bool ?? false, weekPts: int(d["pts"]))
    }

    /// 보고 있는 랭킹 탭 새로고침 (10초 안에 다시 부르면 건너뜀, force면 바로)
    func refreshLeaderboard(force: Bool = false) async {
        if weeklyTab { return await refreshWeekly(force: force) }
        guard uid != nil, force || Date().timeIntervalSince(leaderboardAt) > 10 else { return }
        leaderboardAt = Date()
        guard let snap = try? await db.collection("users").order(by: "score", descending: true).order(by: "scoreAt")
            .limit(to: Self.leaderboardSize).getDocuments() else { return }
        leaderboard = snap.documents.filter { ($0.data()["banned"] as? Bool) != true }.compactMap(Self.profile(from:))
        refreshMyRanking()
    }

    /// TOP 100 밖이면 내 순위와 위아래 2명을 서버에서 불러옴 (내 점수가 바뀔 때만)
    private func refreshMyRanking() {
        guard let p = profile else { return }
        if leaderboard.contains(where: { $0.uid == p.uid }) {
            rankedAtScore = nil
            myRank = nil
            aroundMe = []
            return
        }
        guard leaderboard.count >= Self.leaderboardSize, rankedAtScore != p.score, rankTask == nil else { return }
        rankedAtScore = p.score
        rankTask = Task {
            defer { rankTask = nil }
            guard let r = try? await call("myRanking") else { rankedAtScore = nil; return }
            myRank = Self.int(r["rank"])
            aroundMe = ((r["rows"] as? [[String: Any]]) ?? []).compactMap(Self.rankRow(from:))
        }
    }

    // MARK: 출석 · 일일 미션 · 주간 보상

    /// 출석 7일 보상 💰 (functions/src/rewards.ts CHECKIN_COINS와 같게). 7일째는 💖도
    static let checkinCoins = [20, 20, 30, 30, 50, 50, 100]
    static let potionAdsPerDay = 3

    /// 한국 시간 기준 이번 달 (서버 monthKey와 같게: "2026-12")
    static func monthKey(_ date: Date = Date()) -> String {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = TimeZone(identifier: "Asia/Seoul")!
        let c = cal.dateComponents([.year, .month], from: date)
        return String(format: "%d-%02d", c.year ?? 0, c.month ?? 0)
    }

    /// 🐈‍⬛ 아홉목숨냥: 이번 달에 남은 목숨 (서버 livesLeft와 같게)
    static func livesLeft(_ p: Profile, _ date: Date = Date()) -> Int {
        p.nineMonth == monthKey(date) ? max(0, Shop.nineLives - p.nineUsed) : Shop.nineLives
    }

    /// 한국 시간 날짜 (서버 dayKey와 같게)
    static func today(_ date: Date = Date()) -> String {
        let f = DateFormatter()
        f.locale = Locale(identifier: "en_US_POSIX")
        f.timeZone = TimeZone(identifier: "Asia/Seoul")
        f.dateFormat = "yyyy-MM-dd"
        return f.string(from: date)
    }

    func claimDaily() async {
        await shopAction("") {
            let r = try await call("claimDaily")
            let day = Self.int(r["day"]) ?? 1, coins = Self.int(r["coins"]) ?? 0
            let potion = r["potion"] as? Bool ?? false
            checkin = CheckinReward(day: day, coins: coins, potion: potion, panda: Self.int(r["panda"]) ?? 0, harvest: Self.int(r["harvest"]) ?? 0, sebae: Self.int(r["sebae"]) ?? 0)
        }
    }

    /// 🎁 스타터팩 받기 (×3 부스터 3개 + 💖 부활물약 3개, 구글 계정당 한 번)
    func claimStarterPack() async {
        var n = 0
        var p = 0
        var w = 0
        await shopAction("") {
            let r = try await call("claimStarterPack")
            n = Self.int(r["boosts"]) ?? 0
            p = Self.int(r["potions"]) ?? 0
            w = Self.int(r["wraps"]) ?? 0
        }
        guard error == nil else { return }
        if n > 0 {
            Music.shared.sfx(.buy)
            show(tr("🎁 스타터팩 도착! 🚀 ×3 부스터 \(n)개가 켜졌고 💖 부활물약 \(p)개도 받았어요. 랜덤 매칭에서 이기면 점수 3배!",
                    "🎁 Starter pack! 🚀 \(n) ×3 boosters are on, plus 💖 \(p) revive potions. Win a random match for triple points!",
                    zh: "🎁 新手礼包到啦！🚀 ×3 加成 \(n) 个已开启，还有 💖 复活药水 \(p) 瓶。随机匹配获胜得 3 倍分数！",
                    hi: "🎁 स्टार्टर पैक! 🚀 \(n) ×3 बूस्टर चालू, साथ में 💖 \(p) रिवाइव पोशन। रैंडम मैच जीतो, तिगुने अंक!",
                    es: "🎁 ¡Pack de inicio! 🚀 \(n) potenciadores ×3 activados y 💖 \(p) pociones de revivir. ¡Gana una partida aleatoria y triplica los puntos!",
                    fr: "🎁 Pack de départ ! 🚀 \(n) boosts ×3 activés et 💖 \(p) potions de résurrection. Gagne un match aléatoire pour tripler tes points !",
                    ar: "🎁 حزمة البداية! 🚀 تم تفعيل \(n) معززات ×3 مع 💖 \(p) جرعات إحياء. اربح مباراة عشوائية لتحصل على 3 أضعاف النقاط!",
                    de: "🎁 Starterpaket! 🚀 \(n) ×3-Booster aktiv, dazu 💖 \(p) Wiederbelebungstränke. Gewinne ein Zufallsduell für dreifache Punkte!",
                    pt: "🎁 Pacote inicial! 🚀 \(n) boosters ×3 ativados e 💖 \(p) poções de reviver. Vença uma partida aleatória e triplique os pontos!",
                    ru: "🎁 Стартовый набор! 🚀 \(n) бустеров ×3 включены, плюс 💖 \(p) зелья оживления. Победа в случайном бою — тройные очки!",
                    ja: "🎁 スターターパック到着！🚀 ×3ブースター\(n)個がオン、💖 復活薬\(p)個も入りました。ランダムマッチで勝つと点数3倍！", th: "🎁 แพ็กเริ่มต้น! 🚀 เปิดบูสเตอร์ x3 \(n) อัน พร้อม 💖 ยาชุบชีวิต \(p) ขวด ชนะแมตช์สุ่มรับแต้ม 3 เท่า!", vi: "🎁 Gói khởi đầu! 🚀 Bật \(n) booster x3, kèm 💖 \(p) thuốc hồi sinh. Thắng trận ngẫu nhiên để nhận gấp 3 điểm!", id: "🎁 Paket awal! 🚀 \(n) booster x3 aktif, plus 💖 \(p) ramuan hidup. Menangkan laga acak untuk poin 3 kali lipat!", tw: "🎁 新手禮包到啦！🚀 ×3 加成 \(n) 個已開啟，還有 💖 復活藥水 \(p) 瓶。隨機配對獲勝得 3 倍分數！") + (w > 0 ? "\n" + tr("🫧 뽁뽁이 \(w)개도 장착됐어요 (내 방울이 터질 때 한 번 막아 줘요)", "🫧 \(w) bubble wraps are equipped too (they block one pop)", zh: "🫧 \(w) 个泡泡膜也装备好了（可挡一次爆破）", hi: "🫧 \(w) बबल रैप भी लगे हैं (एक बार फूटने से बचाते हैं)", es: "🫧 También tienes \(w) plásticos de burbujas equipados (bloquean un estallido)", fr: "🫧 \(w) papiers bulle équipés aussi (ils bloquent un éclatement)", ar: "🫧 تم تجهيز \(w) أغلفة فقاعات أيضًا (تصد فرقعة واحدة)", de: "🫧 Außerdem \(w) Luftpolsterfolien ausgerüstet (blocken ein Platzen)", pt: "🫧 \(w) plásticos-bolha também equipados (bloqueiam um estouro)", ru: "🫧 Ещё \(w) пупырки надеты (блокируют один лопнувший пузырь)", ja: "🫧 プチプチ\(w)個も装備したよ（1回だけ破裂を防ぐ）", th: "🫧 ติดบับเบิ้ลกันกระแทก \(w) อันแล้ว (กันการแตกได้ 1 ครั้ง)", vi: "🫧 Đã trang bị thêm \(w) màng bong bóng (chặn một lần nổ)", id: "🫧 \(w) bubble wrap juga terpasang (menahan satu letusan)", tw: "🫧 \(w) 個泡泡紙也裝備好了（可擋一次爆破）") : ""))
        } else {
            show(tr("🎁 이 계정은 이미 스타터팩을 받았어요", "🎁 This account already got its starter pack",
                    zh: "🎁 此账号已领取过新手礼包", hi: "🎁 इस खाते को स्टार्टर पैक पहले ही मिल चुका है", es: "🎁 Esta cuenta ya recibió su pack de inicio", fr: "🎁 Ce compte a déjà reçu son pack de départ", ar: "🎁 حصل هذا الحساب على حزمة البداية من قبل", de: "🎁 Dieses Konto hat sein Starterpaket schon bekommen", pt: "🎁 Esta conta já recebeu o pacote inicial", ru: "🎁 Этот аккаунт уже получил стартовый набор", ja: "🎁 このアカウントはスターターパックを受け取り済みです", th: "🎁 บัญชีนี้รับแพ็กเริ่มต้นไปแล้ว", vi: "🎁 Tài khoản này đã nhận gói khởi đầu", id: "🎁 Akun ini sudah menerima paket awal", tw: "🎁 此帳號已領取過新手禮包"))
        }
    }

    /// 미션 보상 받기 → 축하 팝업 ([label]은 팝업에 보여줄 미션 이름)
    /// 🎓 튜토리얼 끝(또는 건너뛰기). 처음 끝까지 했으면 💰 +20 · 💖 +1 (서버가 계정당 한 번)
    func finishTutorial(completed: Bool) async {
        if uid == nil {
            // 로그인 전: 폰에 기억해 두었다가 로그인하면 반영 (끝까지 한 기록은 건너뛰기로 덮어쓰지 않음)
            if completed { guestTutorial = .done } else if guestTutorial != .done { guestTutorial = .skipped }
            return
        }
        guard profile != nil else { return }
        tutorialSaving = true
        _ = await sendTutorial(completed: completed)
        tutorialSaving = false
    }

    /// 로그인 뒤: 로그인 전에 끝낸(또는 건너뛴) 튜토리얼을 이 계정에 반영. 보상은 서버가 계정당 한 번만 줌
    private func claimGuestTutorial() async {
        guard guestTutorial == .done || guestTutorial == .skipped else { return }
        // 실패하면 기록을 남겨 두고 다음에 접속할 때 다시
        tutorialSaving = true
        if await sendTutorial(completed: guestTutorial == .done) { guestTutorial = .used }
        tutorialSaving = false
    }

    /// 서버에 튜토리얼 결과를 알리고, 보상을 받았으면 축하 화면. 서버에 닿았으면 true
    private func sendTutorial(completed: Bool) async -> Bool {
        guard let r = try? await call("finishTutorial", ["completed": completed]) else { return false }
        if r["reward"] as? Bool == true {
            // 환영 안내에 가리지 않게 닫힌 뒤에 보상 축하
            while welcome != nil, !Task.isCancelled { try? await Task.sleep(nanoseconds: 300_000_000) }
            mission = MissionReward(label: tr("🎓 튜토리얼 완료! 💖 부활물약 +1도 받았어요", "🎓 Tutorial done! You also got a 💖 revive potion",
                                              zh: "🎓 教程完成！还获得 💖 复活药水 1 个", hi: "🎓 ट्यूटोरियल पूरा! साथ में 💖 रिवाइव पोशन भी मिला", es: "🎓 ¡Tutorial completado! También recibiste una 💖 poción de revivir", fr: "🎓 Tutoriel terminé ! Tu reçois aussi une 💖 potion de résurrection", ar: "🎓 انتهى الدرس التعليمي! وحصلت أيضًا على 💖 جرعة إحياء", de: "🎓 Tutorial geschafft! Dazu gibt’s einen 💖 Wiederbelebungstrank", pt: "🎓 Tutorial concluído! Você também ganhou uma 💖 poção de reviver", ru: "🎓 Обучение пройдено! А ещё вы получили 💖 зелье оживления", ja: "🎓 チュートリアル完了！💖 復活薬も1つ", th: "🎓 จบบทสอนแล้ว! ได้ 💖 ยาชุบชีวิตด้วย", vi: "🎓 Xong hướng dẫn! Bạn còn nhận 💖 thuốc hồi sinh", id: "🎓 Tutorial selesai! Kamu juga dapat 💖 ramuan hidup", tw: "🎓 教學完成！還獲得 💖 復活藥水 1 個"),
                                    coins: TutorialScript.coins)
        }
        return true
    }

    func claimMission(_ id: String, label: String) async {
        await shopAction("") {
            let r = try await call("claimMission", ["id": id])
            let coins = Self.int(r["coins"]) ?? 0
            mission = MissionReward(label: label, coins: coins)
            // 오늘의 미션 3개를 모두 받으면 보너스 점수
            if let bonus = Self.int(r["bonus"]), bonus > 0 {
                show(tr("🎉 오늘의 미션 모두 완료! 보너스 +\(bonus)점", "🎉 All of today's missions done! Bonus +\(bonus) pts",
                        zh: "🎉 今日任务全部完成！奖励 +\(bonus) 分", hi: "🎉 आज के सारे मिशन पूरे! बोनस +\(bonus) अंक", es: "🎉 ¡Todas las misiones de hoy! Bono +\(bonus) pts", fr: "🎉 Toutes les missions du jour sont faites ! Bonus +\(bonus) pts", ar: "🎉 أنجزت كل مهام اليوم! مكافأة +\(bonus) نقطة", de: "🎉 Alle Missionen von heute geschafft! Bonus +\(bonus) Pkt", pt: "🎉 Todas as missões de hoje concluídas! Bônus +\(bonus) pts", ru: "🎉 Все задания дня выполнены! Бонус +\(bonus) очк.", ja: "🎉 今日のミッション全部達成！ボーナス +\(bonus)点", th: "🎉 ทำภารกิจวันนี้ครบแล้ว! โบนัส +\(bonus) แต้ม", vi: "🎉 Xong hết nhiệm vụ hôm nay! Thưởng +\(bonus) điểm", id: "🎉 Semua misi hari ini selesai! Bonus +\(bonus) poin", tw: "🎉 今日任務全部完成！獎勵 +\(bonus) 分"))
            }
        }
    }

    /// 첫 구매 2배 기간: 가입 후 7일 (functions/src/catalog.ts FIRST_BUY_WINDOW_MS와 같게)
    static let firstBuyWindowMs = 7 * 86_400_000

    /// 첫 구매 2배가 끝나기까지 남은 초. 이미 샀거나 기간이 지났으면 nil
    static func firstBuyLeft(_ p: Profile?, now: Date = Date()) -> TimeInterval? {
        guard let p, !p.firstBuyDone, let joined = p.createdAt else { return nil }
        let left = Double(joined + firstBuyWindowMs) / 1000 - now.timeIntervalSince1970
        return left > 0 ? left : nil
    }

    func ackWeeklyReward() {
        Task { _ = try? await call("ackWeeklyReward") }
    }

    // MARK: 친구 대전

    func createFriendRoom() async throws -> String {
        guard let code = try await call("createFriendRoom", ["country": Self.deviceCountry])["code"] as? String else {
            throw ServerError(message: "no code")
        }
        return code
    }

    /// 친구가 들어왔으면 gameId, 방이 끝났으면 expired (대전 요청을 거절당했으면 declined도)
    func pollFriendRoom(_ code: String) async throws -> (gameId: String?, expired: Bool, declined: Bool) {
        let r = try await call("pollFriendRoom", ["code": code])
        return (r["gameId"] as? String, r["expired"] as? Bool ?? false, r["declined"] as? Bool ?? false)
    }

    func cancelFriendRoom(_ code: String) async {
        _ = try? await call("cancelFriendRoom", ["code": code])
    }

    func joinFriendRoom(_ code: String) async throws -> String {
        guard let id = try await call("joinFriendRoom", ["code": code, "country": Self.deviceCountry])["gameId"] as? String else {
            throw ServerError(message: "no game")
        }
        return id
    }

    func signOut() {
        stopSession()
        try? Auth.auth().signOut()
        GIDSignIn.sharedInstance.signOut()
        uid = nil
        profile = nil
        leaderboard = []
        myRank = nil
        aroundMe = []
        weekly = nil
        rankedAtScore = nil
        onlineCount = nil
        social = nil
        search = nil
        challenges = []
    }

    private func stopSession() {
        listeners.forEach { $0.remove() }
        listeners = []
        sessionTasks.forEach { $0.cancel() }
        sessionTasks = []
    }

    /// ⛔ 이용 정지: 서버가 banned 표시로 막았거나(Functions details.banned) 로그인 계정이 사용 중지됨(FIRAuthErrorDomain 17005)
    nonisolated static func isBanned(_ error: Error) -> Bool {
        var e: NSError? = error as NSError
        while let cur = e {
            if cur.domain == "FIRAuthErrorDomain", cur.code == 17005 { return true }
            if cur.domain == "com.firebase.functions", (cur.userInfo["details"] as? [String: Any])?["banned"] as? Bool == true { return true }
            e = cur.userInfo[NSUnderlyingErrorKey] as? NSError
        }
        return false
    }

    static var bannedText: String {
        tr("⛔ 이용이 정지된 계정이에요. 문의: softrime0@gmail.com", "⛔ This account has been suspended. Contact: softrime0@gmail.com",
           zh: "⛔ 此账号已被停用。联系：softrime0@gmail.com", hi: "⛔ यह खाता निलंबित है। संपर्क: softrime0@gmail.com", es: "⛔ Esta cuenta ha sido suspendida. Contacto: softrime0@gmail.com",
           fr: "⛔ Ce compte a été suspendu. Contact : softrime0@gmail.com", ar: "⛔ تم إيقاف هذا الحساب. للتواصل: softrime0@gmail.com", de: "⛔ Dieses Konto wurde gesperrt. Kontakt: softrime0@gmail.com",
           pt: "⛔ Esta conta foi suspensa. Contato: softrime0@gmail.com", ru: "⛔ Аккаунт заблокирован. Связь: softrime0@gmail.com",
           ja: "⛔ このアカウントは利用停止中です。お問い合わせ：softrime0@gmail.com", th: "⛔ บัญชีนี้ถูกระงับ ติดต่อ: softrime0@gmail.com",
           vi: "⛔ Tài khoản này đã bị tạm khóa. Liên hệ: softrime0@gmail.com", id: "⛔ Akun ini ditangguhkan. Kontak: softrime0@gmail.com", tw: "⛔ 此帳號已被停用。聯繫：softrime0@gmail.com")
    }

    /// 로그인 토큰을 새로 받지 못하는 경우: 계정이 지워졌거나(탈퇴·서버 초기화) 사용 중지됨
    /// (FIRAuthErrorDomain: 17011 사용자 없음 · 17005 사용 중지 · 17021 토큰 만료 · 17017 잘못된 토큰, Functions 16 = unauthenticated)
    nonisolated static func authGone(_ error: Error) -> Bool {
        var e: NSError? = error as NSError
        while let cur = e {
            if cur.domain == "FIRAuthErrorDomain", [17011, 17005, 17021, 17017].contains(cur.code) { return true }
            // 서버가 "로그인이 필요해요" (토큰 없이 도착)
            if cur.domain == "com.firebase.functions", cur.code == 16 { return true }
            e = cur.userInfo[NSUnderlyingErrorKey] as? NSError
        }
        return false
    }

    private func startSession(_ id: String) {
        stopSession()
        uid = id
        loading = true
        // 🎓 로그인 전에 튜토리얼을 했으면 로그인 뒤 또 권하지 않음
        guestTutorialUsed = guestTutorial == .done || guestTutorial == .skipped
        tutorialSaving = false
        sessionTasks.append(Task {
            do {
                let r = try await call("ensureProfile", ["name": Self.randomNickname(), "country": Self.deviceCountry])
                if let kind = r["kind"] as? String {
                    welcome = (kind, (r["score"] as? Int) ?? Self.startScore)
                    Track.signUp(method: signedInWithApple ? "apple" : "google")
                    // 새로 가입한 계정이면 이 폰에서 전에 봤어도 📜 프롤로그부터 (프롤로그 → 환영 → 튜토리얼)
                    // 단, 방금 로그인 전에 프롤로그·튜토리얼을 본 사람에게는 또 보여 주지 않음
                    if guestTutorial == nil || guestTutorial == .used { StoryState.shared.showPrologue = true }
                }
                // 🎓 로그인 전에 튜토리얼을 했으면 그 결과를 반영 (보상)
                if guestTutorialUsed { tutorialSaving = true }
                Task { [weak self] in await self?.claimGuestTutorial() }
                // 🔥 출석·미션·선물 받기 서버를 미리 깨워 둠 (버튼을 누를 때 바로 받게). 실패해도 무시
                Task { [weak self] in
                    for name in ["claimDaily", "claimMission", "claimGifts"] { _ = try? await self?.call(name, ["warm": true]) }
                }
            } catch {
                if Self.isBanned(error) {
                    // ⛔ 이용 정지된 계정: 로그아웃하고 정지 안내
                    signOut()
                    self.error = Self.bannedText
                    loading = false
                    return
                }
                if Self.authGone(error) {
                    // 로그인 정보가 서버에 없음(탈퇴·서버 초기화로 계정 삭제, 사용 중지 등) → 로그아웃하고 다시 로그인하게
                    signOut()
                    self.error = tr("로그인 정보가 만료됐어요. 다시 로그인해 주세요", "Your sign-in has expired. Please sign in again",
                                    zh: "登录已过期，请重新登录", hi: "आपका साइन इन खत्म हो गया। कृपया फिर से साइन इन करें", es: "Tu sesión ha caducado. Vuelve a iniciar sesión", fr: "Ta connexion a expiré. Reconnecte-toi",
                                    ar: "انتهت صلاحية تسجيل دخولك. سجّل الدخول مرة أخرى", de: "Deine Anmeldung ist abgelaufen. Bitte melde dich erneut an", pt: "Sua sessão expirou. Entre novamente",
                                    ru: "Срок входа истёк. Войдите снова", ja: "ログインの有効期限が切れました。もう一度ログインしてください",
                                    th: "การเข้าสู่ระบบหมดอายุ กรุณาเข้าสู่ระบบอีกครั้ง", vi: "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại", id: "Sesi masuk berakhir. Silakan masuk lagi", tw: "登入已過期，請重新登入")
                    loading = false
                    return
                }
                self.error = tr("서버에 연결하지 못했어요: \(error.localizedDescription)", "Could not connect to the server: \(error.localizedDescription)", zh: "无法连接服务器：\(error.localizedDescription)", hi: "सर्वर से कनेक्ट नहीं हो सका: \(error.localizedDescription)", es: "No se pudo conectar con el servidor: \(error.localizedDescription)", fr: "Connexion au serveur impossible : \(error.localizedDescription)", ar: "تعذّر الاتصال بالخادم: \(error.localizedDescription)", de: "Keine Verbindung zum Server: \(error.localizedDescription)", pt: "Não foi possível conectar ao servidor: \(error.localizedDescription)", ru: "Не удалось подключиться к серверу: \(error.localizedDescription)", ja: "サーバーに接続できませんでした：\(error.localizedDescription)", th: "เชื่อมต่อเซิร์ฟเวอร์ไม่ได้: \(error.localizedDescription)", vi: "Không kết nối được máy chủ: \(error.localizedDescription)", id: "Tidak bisa terhubung ke server: \(error.localizedDescription)", tw: "無法連接伺服器：\(error.localizedDescription)")
            }
            loading = false
        })
        listeners.append(db.collection("users").document(id).addSnapshotListener { [weak self] snap, _ in
            Task { @MainActor in self?.updateProfile(snap.flatMap(Self.profile(from:))) }
        })
        // 랭킹: 실시간 구독 대신 1분마다 새로고침 (상위권 점수가 바뀔 때마다 모두에게 다시 보내지 않게, 비용 절약)
        // 로비로 돌아올 때도 RootView가 refreshLeaderboard()를 부름
        sessionTasks.append(Task { [weak self] in
            while !Task.isCancelled {
                await self?.refreshLeaderboard(force: true)
                try? await Task.sleep(nanoseconds: 60_000_000_000)
            }
        })
        // 앱이 화면에 있는 동안 45초마다 접속 신호 (친구 목록 🟢 온라인 표시), 관리자는 30초마다 동시 접속자 수
        sessionTasks.append(Task {
            while !Task.isCancelled {
                if appActive { try? await db.collection("presence").document(id).setData(["at": Int(Date().timeIntervalSince1970 * 1000)]) }
                try? await Task.sleep(nanoseconds: 45_000_000_000)
            }
        })
        // ⚔️ 나에게 온 대전 요청 (실시간)
        listeners.append(db.collection("friendRooms").whereField("invitee", isEqualTo: id).whereField("status", isEqualTo: "waiting")
            .addSnapshotListener { [weak self] snap, _ in
                guard let docs = snap?.documents else { return }
                let list: [IncomingChallenge] = docs.compactMap { d in IncomingChallenge(id: d.documentID, data: d.data()) }
                Task { @MainActor in
                    guard let self else { return }
                    self.challenges = list.filter { !self.dismissedChallenges.contains($0.code) }
                }
            })
        // 👥 친구 · 최근 대전: 20초마다 새로고침 (온라인 표시)
        sessionTasks.append(Task { [weak self] in
            while !Task.isCancelled {
                if self?.appActive == true { await self?.refreshSocial() }
                try? await Task.sleep(nanoseconds: 20_000_000_000)
            }
        })
        sessionTasks.append(Task {
            while !Task.isCancelled {
                if profile?.admin == true, let r = try? await call("onlineCount") {
                    onlineCount = r["online"] as? Int
                }
                try? await Task.sleep(nanoseconds: 30_000_000_000)
            }
        })
    }

    /// 앱이 화면에 보이면 바로 접속 신호, 내려가면 바로 오프라인 (친구 목록 🟢 표시)
    func setActive(_ active: Bool) {
        guard appActive != active else { return }
        appActive = active
        guard let id = uid else { return }
        Task {
            let at = active ? Int(Date().timeIntervalSince1970 * 1000) : 0
            try? await db.collection("presence").document(id).setData(["at": at])
            if active { await refreshSocial() }
        }
    }

    private func updateProfile(_ p: Profile?) {
        let old = profile
        profile = p
        guard let p else { return }
        Ads.shared.noAds = p.noAds
        // 같은 계정에서 계급이 올라가면 축하 화면
        // (다이아·핑크다이아 단계 I·II·III가 바뀌어도 승급·강등으로 봄)
        if let old, old.uid == p.uid, p.tier.index > old.tier.index { rankUpScore = p.score; rankDown = nil }
        // 계급이 내려가면 응원 팝업
        // (🌈 땅을 사서 점수가 크게 줄어든 건 독립 엔딩이 대신하므로 계급 하락 팝업 없음)
        if let old, old.uid == p.uid, p.tier.index < old.tier.index, !(p.land && !old.land) { rankDown = (old.tier, p.score) }
        if old == nil { redeemPendingInvite(p) }
        refreshMyRanking()
    }

    /// CI 스크린샷용: 로그인한 것처럼 프로필만 채움 (서버에는 연결 안 함)
    func setDemoProfile(_ p: Profile) {
        uid = p.uid
        profile = p
        weeklyTab = false
        leaderboard = [p, Profile(uid: "b", name: "보송햄찌42", score: 2140, wins: 30, losses: 12),
                       Profile(uid: "c", name: "SleepyCat17", score: 1320, wins: 11, losses: 9)]
            .sorted { $0.score > $1.score }
    }

    // MARK: 서버 함수

    func call(_ name: String, _ data: [String: Any] = [:]) async throws -> [String: Any] {
        do {
            let result = try await functions.httpsCallable(name).call(data)
            return result.data as? [String: Any] ?? [:]
        } catch {
            // 서버는 오류 문구를 한국어(message)와 영어(details.en)로 보냄
            let ns = error as NSError
            let details = ns.userInfo[FunctionsErrorDetailsKey] as? [String: Any]
            let en = details?["en"] as? String
            // 서버에서 예상 못 한 오류가 나거나 통신이 끊긴 경우 (서버가 직접 쓴 안내에는 en이 있음)
            if en == nil, Self.isTemporary(ns) { throw ServerError(message: Self.unstableText, temporary: true) }
            let msg = LangStore.shared.code == .ko || en == nil ? ns.localizedDescription : en!
            throw ServerError(message: msg)
        }
    }

    /// 다시 하면 될 수 있는 오류인지 (Functions 4 = 시간 초과 · 13 = INTERNAL · 14 = 연결 안 됨, FIRAuthErrorDomain 17020 = 통신 오류)
    nonisolated static func isTemporary(_ e: NSError) -> Bool {
        switch e.domain {
        case "com.firebase.functions": return [4, 13, 14].contains(e.code)
        case NSURLErrorDomain: return e.code != NSURLErrorCancelled
        case "FIRAuthErrorDomain": return e.code == 17020
        default: return false
        }
    }

    static var unstableText: String {
        tr("연결이 불안정해요. 잠시 후 다시 눌러 주세요", "The connection is unstable. Please try again in a moment",
           zh: "网络不稳定，请稍后再点一次", hi: "कनेक्शन अस्थिर है। थोड़ी देर बाद फिर दबाएँ", es: "La conexión es inestable. Inténtalo de nuevo en un momento", fr: "Connexion instable. Réessaie dans un instant", ar: "الاتصال غير مستقر. حاول مرة أخرى بعد قليل", de: "Die Verbindung ist instabil. Versuch es gleich noch einmal", pt: "A conexão está instável. Tente de novo daqui a pouco", ru: "Соединение нестабильно. Попробуйте ещё раз чуть позже", ja: "接続が不安定です。少ししてからもう一度押してください", th: "การเชื่อมต่อไม่เสถียร ลองกดอีกครั้งในอีกสักครู่", vi: "Kết nối không ổn định. Hãy thử lại sau giây lát", id: "Koneksi tidak stabil. Coba lagi sebentar lagi", tw: "網路不穩定，請稍後再按一次")
    }

    /// 매칭 호출. 통신이 잠깐 끊겨도 매칭이 끝나지 않게 몇 번 더 해 봄 (이미 잡혔으면 서버가 같은 게임을 돌려주므로 다시 불러도 됨)
    private func matchmake(_ data: [String: Any]) async throws -> String? {
        var tries = 0
        while true {
            let at = Date()
            do {
                return try await call("matchmake", data)["gameId"] as? String
            } catch let e as ServerError {
                // 한참 기다리다 난 시간 초과는 다시 하지 않음 (매칭 화면에 너무 오래 머물지 않게)
                guard e.temporary, tries < Self.matchRetries, Date().timeIntervalSince(at) <= Self.matchTimeout else { throw e }
                tries += 1
                try await Task.sleep(nanoseconds: UInt64(tries) * Self.matchRetryNs)
                if let id = matchedGameId { return id }
            }
        }
    }

    /// 랜덤 매칭. 10초 안에 사람이 없으면 nil (→ AI 보통으로)
    /// 서버에 "기다리는 중"을 알리고(그때 상대도 찾아봄), 사이사이에는 내 대기열 문서(queue/{uid})를 실시간으로 봄.
    /// 다른 사람이 나를 잡으면 문서가 "matched"로 바뀌므로 다음 호출을 기다리지 않고 바로 들어감
    /// timeout 안에 없으면 nil. leaveOnTimeout이 false면 대기열에 남겨 둠 (→ AI 대전 중에도 poll 간격으로 계속 찾음)
    func findMatch(timeout: TimeInterval = OnlineService.matchTimeout, poll: TimeInterval = OnlineService.matchPollInterval,
                   leaveOnTimeout: Bool = true) async throws -> String? {
        // 🌙 밤냥이: 서버가 내 밤 시간을 알 수 있게 폰의 UTC와의 시차(분)도 보냄
        let data: [String: Any] = ["country": Self.deviceCountry, "tz": TimeZone.current.secondsFromGMT() / 60]
        let deadline = Date().addingTimeInterval(max(0, timeout))
        matchedGameId = nil
        var reg: ListenerRegistration?
        defer { reg?.remove() }
        do {
            while Date() < deadline {
                if let id = try await matchmake(data) { return id }
                // 첫 호출로 서버가 내 문서를 "waiting"으로 바꾼 뒤에 구독 (예전 판의 "matched"를 잘못 보지 않게).
                // 캐시에 남은 옛 문서도 무시하고 서버에서 온 것만 봄. 규칙상 못 읽어도 위의 주기 호출로 매칭됨
                if reg == nil, let me = uid {
                    reg = db.collection("queue").document(me).addSnapshotListener { [weak self] snap, _ in
                        guard let snap, !snap.metadata.isFromCache, snap.get("status") as? String == "matched",
                              let id = snap.get("gameId") as? String else { return }
                        Task { @MainActor in self?.matchedGameId = id }
                    }
                }
                let until = min(Date().addingTimeInterval(poll), deadline)
                while Date() < until {
                    if let id = matchedGameId { return id }
                    try await Task.sleep(nanoseconds: 200_000_000)
                }
            }
            if let id = try await matchmake(data) { return id }
            if leaveOnTimeout { _ = try? await call("leaveQueue") }
            return nil
        } catch is CancellationError {
            _ = try? await call("leaveQueue")
            throw CancellationError()
        }
    }

    /// 랜덤 매칭 대기열에서 빠지기
    func leaveQueue() async {
        _ = try? await call("leaveQueue")
    }

    /// fromMatch: 🎲 랜덤 매칭에서 상대가 없어 넘어온 판 (서버가 대기열을 확인하면 져도 감점 없음)
    /// leaveQueue: 그 확인 뒤 대기열에서 빠짐 (뒤에서 계속 찾지 않을 때)
    func startAiGame(_ level: AiLevel, fromMatch: Bool = false, leaveQueue: Bool = false) async throws -> String {
        let r = try await call("startAiGame", ["level": level.rawValue, "country": Self.deviceCountry,
                                               "fromMatch": fromMatch, "leaveQueue": leaveQueue])
        guard let id = r["gameId"] as? String else { throw ServerError(message: t("AI 대전을 시작하지 못했어요")) }
        return id
    }

    /// 🗺️ 햄스터 모험 스테이지 시작 (앞 스테이지를 깼는지, 보상은 서버가 확인)
    func startStage(_ stage: Int) async throws -> String {
        let r = try await call("startStage", ["stage": stage, "country": Self.deviceCountry])
        guard let id = r["gameId"] as? String else { throw ServerError(message: StageText.failed) }
        return id
    }

    func listenGame(_ id: String, _ onChange: @escaping (OnlineGameDoc) -> Void) -> ListenerRegistration {
        db.collection("games").document(id).addSnapshotListener { snap, _ in
            guard let snap, snap.exists, let g = Self.game(from: snap) else { return }
            Task { @MainActor in onChange(g) }
        }
    }

    /// 👋 대전 중 이모지 보내기 (0~3). 참가자·쿨타임 확인은 firestore.rules가 함
    func sendEmote(gameId: String, uid: String, emote: Int) async throws {
        try await db.collection("games").document(gameId).collection("emotes").document(uid)
            .setData(["e": emote, "at": FieldValue.serverTimestamp()])
    }

    /// 상대가 보낸 이모지: (번호, 서버 시각)
    func listenEmotes(gameId: String, uid: String, _ onChange: @escaping (Int, Date) -> Void) -> ListenerRegistration {
        db.collection("games").document(gameId).collection("emotes").document(uid).addSnapshotListener { snap, _ in
            guard let snap, !snap.metadata.hasPendingWrites, let d = snap.data(),
                  let e = Self.int(d["e"]), let at = (d["at"] as? Timestamp)?.dateValue() else { return }
            Task { @MainActor in onChange(e, at) }
        }
    }

    // MARK: 변환

    private static func int(_ v: Any?) -> Int? { (v as? NSNumber)?.intValue }

    private static func profile(from snap: DocumentSnapshot) -> Profile? {
        guard let d = snap.data() else { return nil }
        return Profile(
            uid: snap.documentID,
            name: d["name"] as? String ?? t("익명"),
            score: int(d["score"]) ?? startScore,
            wins: int(d["wins"]) ?? 0,
            losses: int(d["losses"]) ?? 0,
            potions: int(d["potions"]) ?? 0,
            coins: int(d["coins"]) ?? 0,
            admin: d["admin"] as? Bool ?? false,
            boosts: int(d["boosts"]) ?? 0,
            boostOn: d["boostOn"] as? Bool ?? false,
            wraps: int(d["wraps"]) ?? 0,
            wrapOn: d["wrapOn"] as? Bool ?? false,
            animals: Dictionary(uniqueKeysWithValues: ((d["animals"] as? [String: Any]) ?? [:]).compactMap { pair in
                Animal(rawValue: pair.key).map { ($0, int(pair.value) ?? 0) }
            }),
            // 예전 방식(시계 햄스터를 장착)은 장착이 아니라 적용으로 봄 (서버 clockOf와 같은 규칙)
            equipped: (d["equipped"] as? String).flatMap(Animal.init(rawValue:)).flatMap { a -> Animal? in a.consumable ? nil : a },
            clock: ((d.keys.contains("clock") ? d["clock"] : d["equipped"]) as? String).flatMap(Animal.init(rawValue:))
                .flatMap { a -> Animal? in a.consumable && (int((d["animals"] as? [String: Any])?[a.rawValue]) ?? 0) > 0 ? a : nil },
            refCode: d["refCode"] as? String,
            referrals: int(d["referrals"]) ?? 0,
            referred: d["referredBy"] != nil,
            country: d["country"] as? String,
            skins: Set(((d["skins"] as? [Any]) ?? []).compactMap { ($0 as? String).flatMap(Animal.init(rawValue:)) }),
            noAds: d["noAds"] as? Bool ?? false,
            firstBuyDone: d["firstBuyDone"] as? Bool ?? false,
            createdAt: int(d["createdAt"]),
            luckyDay: d["luckyDay"] as? String,
            luckyCoins: int(d["luckyCoins"]) ?? 0,
            dragonDay: d["dragonDay"] as? String,
            dragonCoins: int(d["dragonCoins"]) ?? 0,
            rabbitDay: d["rabbitDay"] as? String,
            rabbitCoins: int(d["rabbitCoins"]) ?? 0,
            unicornDay: d["unicornDay"] as? String,
            unicornCoins: int(d["unicornCoins"]) ?? 0,
            knightDay: d["knightDay"] as? String,
            treasureDay: d["treasureDay"] as? String,
            treasureCount: int(d["treasureCount"]) ?? 0,
            santaDay: d["santaDay"] as? String,
            santaCoins: int(d["santaCoins"]) ?? 0,
            crownDay: d["crownDay"] as? String,
            crownCoins: int(d["crownCoins"]) ?? 0,
            spaceStars: int(d["spaceStars"]) ?? 0,
            spaceDay: d["spaceDay"] as? String,
            spacePotions: int(d["spacePotions"]) ?? 0,
            pirateDay: d["pirateDay"] as? String,
            pirateCoins: int(d["pirateCoins"]) ?? 0,
            pirateStreak: int(d["pirateStreak"]) ?? 0,
            strayDay: d["strayDay"] as? String,
            strayCoins: int(d["strayCoins"]) ?? 0,
            ninjaDay: d["ninjaDay"] as? String,
            ninjaCoins: int(d["ninjaCoins"]) ?? 0,
            spyLoot: ((d["spyLoot"] as? [Any]) ?? []).compactMap { ($0 as? String).flatMap(Animal.init(rawValue:)) },
            yarnDay: d["yarnDay"] as? String,
            yarnCoins: int(d["yarnCoins"]) ?? 0,
            nightDay: d["nightDay"] as? String,
            nightCoins: int(d["nightCoins"]) ?? 0,
            boxDay: d["boxDay"] as? String,
            boxSaves: int(d["boxSaves"]) ?? 0,
            nineMonth: d["nineMonth"] as? String,
            nineUsed: int(d["nineUsed"]) ?? 0,
            twinPick: (d["twinPick"] as? [Any])?.compactMap { $0 as? String },
            winStreak: int(d["winStreak"]) ?? 0,
            freeRenameUsed: d["freeRenameUsed"] as? Bool ?? false,
            renameTickets: int(d["renameTickets"]) ?? 0,
            tutorialDone: d["tutorialDone"] as? Bool ?? false,
            stageClear: int(d["stageClear"]) ?? 0,
            tutorialSeen: d["tutorialSeen"] as? Bool ?? false,
            checkinDay: d["checkinDay"] as? String,
            checkinStreak: int(d["checkinStreak"]) ?? 0,
            missionDay: d["missionDay"] as? String,
            mPlay: int(d["mPlay"]) ?? 0,
            mWin: int(d["mWin"]) ?? 0,
            mRandom: int(d["mRandom"]) ?? 0,
            mClaimed: Set(((d["mClaimed"] as? [Any]) ?? []).compactMap { $0 as? String }),
            mGift: int(d["mGift"]) ?? 0,
            potionAdDay: d["potionAdDay"] as? String,
            potionAds: int(d["potionAds"]) ?? 0,
            weeklyReward: (d["weeklyReward"] as? [String: Any]).map { w in
                WeeklyReward(week: w["week"] as? String ?? "", rank: int(w["rank"]) ?? 0, coins: int(w["coins"]) ?? 0, seen: w["seen"] as? Bool ?? false, play: w["play"] as? Bool ?? false)
            },
            land: d["land"] as? Bool ?? false,
            landAt: int(d["landAt"]).map { Date(timeIntervalSince1970: Double($0) / 1000) },
            starterPack: d["starterPack"] as? Bool ?? false,
            walletRaw: int(d["wallet"])
        )
    }

    private static func game(from snap: DocumentSnapshot) -> OnlineGameDoc? {
        guard let d = snap.data() else { return nil }
        func sets(_ k: String) -> [Int] { (d[k] as? [Any])?.compactMap { int($0) } ?? [1, 1] }
        func side(_ k: String) -> Side? { (d[k] as? String).flatMap(Side.init(rawValue:)) }
        let board = Board(
            cat: sets("cat"), ham: sets("ham"),
            catSplits: int(d["catSplits"]) ?? GameLogic.maxSplits, hamSplits: int(d["hamSplits"]) ?? GameLogic.maxSplits,
            catRevives: int(d["catRevives"]) ?? 0, hamRevives: int(d["hamRevives"]) ?? 0,
            catWraps: int(d["catWraps"]) ?? 0, hamWraps: int(d["hamWraps"]) ?? 0
        )
        // 서버가 보낸 수 정보로 화면 언어 설명을 만듦
        var text = d["lastDesc"] as? String ?? ""
        if let mv = (d["lastMove"] as? String).flatMap(Move.decode), let by = side("lastBy") {
            text = MoveText.describe(MoveInfo(
                side: by, move: mv, power: int(d["lastPower"]) ?? 0, sum: int(d["lastSum"]) ?? 0,
                boom: d["lastBoom"] as? Bool ?? false, splitsLeft: int(d["lastLeft"]) ?? 0,
                blocked: d["lastBlocked"] as? Bool ?? false))
        }
        return OnlineGameDoc(
            id: snap.documentID,
            catUid: d["catUid"] as? String ?? "", hamUid: d["hamUid"] as? String ?? "",
            catName: d["catName"] as? String ?? t("고양이"), hamName: d["hamName"] as? String ?? t("햄스터"),
            catScore: int(d["catScore"]) ?? 0, hamScore: int(d["hamScore"]) ?? 0,
            board: board, turn: side("turn") ?? .cat,
            finished: d["status"] as? String == "finished", winner: side("winner"), reason: d["reason"] as? String ?? "",
            lastText: text, explodedSide: side("explodedSide"), explodedIndex: int(d["explodedIndex"]) ?? -1,
            moveNo: int(d["moveNo"]) ?? 0,
            turnStartedAt: Date(timeIntervalSince1970: Double(int(d["turnStartedAt"]) ?? 0) / 1000),
            catTurnMs: int(d["catTurnMs"]) ?? turnLimitMs, hamTurnMs: int(d["hamTurnMs"]) ?? turnLimitMs,
            catDelta: int(d["catDelta"]), hamDelta: int(d["hamDelta"]),
            catBonus: int(d["catBonus"]) ?? 0, hamBonus: int(d["hamBonus"]) ?? 0,
            catSkin: (d["catSkin"] as? String).flatMap(Animal.init(rawValue:)),
            hamSkin: (d["hamSkin"] as? String).flatMap(Animal.init(rawValue:)),
            // 예전 서버는 시계 햄스터를 모습 칸(catSkin)에 넣었음
            catClock: ((d.keys.contains("catClock") ? d["catClock"] : d["catSkin"]) as? String).flatMap(Animal.init(rawValue:)).flatMap { a -> Animal? in a.consumable ? a : nil },
            hamClock: ((d.keys.contains("hamClock") ? d["hamClock"] : d["hamSkin"]) as? String).flatMap(Animal.init(rawValue:)).flatMap { a -> Animal? in a.consumable ? a : nil },
            catCountry: d["catCountry"] as? String, hamCountry: d["hamCountry"] as? String,
            vsAi: (d["vsAi"] as? String).flatMap(AiLevel.init(rawValue:)),
            catBoost: d["catBoost"] as? Bool ?? false,
            hamBoost: d["hamBoost"] as? Bool ?? false,
            vsFriend: d["vsFriend"] as? Bool ?? false,
            rated: d["rated"] as? Bool ?? false,
            fromMatch: d["fromMatch"] as? Bool ?? false,
            stage: int(d["stage"]),
            stageCoins: int(d["stageCoins"]) ?? 0,
            stagePotions: int(d["stagePotions"]) ?? 0,
            stageWraps: int(d["stageWraps"]) ?? 0,
            catLand: d["catLand"] as? Bool ?? false,
            hamLand: d["hamLand"] as? Bool ?? false,
            lastMove: (d["lastMove"] as? String).flatMap(Move.decode),
            lastBy: side("lastBy"),
            lastLucky: d["lastLucky"] as? Bool ?? false,
            lastCoins: int(d["lastCoins"]) ?? 0,
            lastBoxSave: d["lastBoxSave"] as? Bool ?? false,
            lastNineLife: d["lastNineLife"] as? Bool ?? false,
            lastNineLeft: int(d["lastNineLeft"]) ?? -1,
            lastBoxWraps: int(d["lastBoxWraps"]) ?? -1,
            catStreak: int(d["catStreak"]) ?? 0,
            hamStreak: int(d["hamStreak"]) ?? 0,
            rabbitStreak: int(d["rabbitStreak"]) ?? 0,
            rabbitCoins: int(d["rabbitCoins"]) ?? 0,
            unicornCoins: int(d["unicornCoins"]) ?? 0,
            catCoins: int(d["catCoins"]) ?? 0,
            hamCoins: int(d["hamCoins"]) ?? 0,
            catShield: d["catShield"] as? Bool ?? false,
            hamShield: d["hamShield"] as? Bool ?? false,
            catMorph: d["catMorph"] as? Bool ?? false,
            hamMorph: d["hamMorph"] as? Bool ?? false,
            catMorphed: d["catMorphed"] as? Bool ?? false,
            hamMorphed: d["hamMorphed"] as? Bool ?? false,
            catFx: ((d["catFx"] as? [Any]) ?? []).compactMap { ($0 as? String).flatMap(Animal.init(rawValue:)) },
            hamFx: ((d["hamFx"] as? [Any]) ?? []).compactMap { ($0 as? String).flatMap(Animal.init(rawValue:)) },
            hintUsed: d["hintUsed"] as? Bool ?? false,
            treasureCoins: int(d["treasureCoins"]) ?? 0,
            treasurePotions: int(d["treasurePotions"]) ?? 0,
            santaCoins: int(d["santaCoins"]) ?? 0,
            crownCoins: int(d["crownCoins"]) ?? 0,
            spaceStars: int(d["spaceStars"]) ?? 0,
            spacePotions: int(d["spacePotions"]) ?? 0,
            pirateCoins: int(d["pirateCoins"]) ?? 0,
            pirateMap: int(d["pirateMap"]) ?? 0,
            strayCoins: int(d["strayCoins"]) ?? 0,
            spyLoot: ((d["spyLoot"] as? [Any]) ?? []).compactMap { ($0 as? String).flatMap(Animal.init(rawValue:)) },
            nightCoins: int(d["nightCoins"]) ?? 0
        )
    }

    private static func randomNickname() -> String {
        if LangStore.shared.code == .ko {
            return ["말랑", "몽글", "졸린", "배고픈", "용감한", "수줍은", "통통", "보송", "새침한", "씩씩한"].randomElement()!
                + ["고양이", "햄스터", "냥이", "햄찌", "치즈냥", "골든햄"].randomElement()! + String(Int.random(in: 10..<100))
        }
        return ["Fluffy", "Sleepy", "Hungry", "Brave", "Shy", "Chubby", "Bouncy", "Sassy", "Cozy", "Zippy"].randomElement()!
            + ["Cat", "Hammy", "Kitty", "Paws", "Whisker", "Nibbles"].randomElement()! + String(Int.random(in: 10..<100))
    }
}

/// 출석 보상 받은 결과 (축하 팝업용)
struct CheckinReward: Equatable {
    let day: Int
    let coins: Int
    let potion: Bool
    var panda: Int = 0
    var harvest: Int = 0
    /// 🧧 신년 햄스터 세뱃돈
    var sebae: Int = 0
}

/// 미션 보상 받은 결과 (축하 팝업용)
struct MissionReward: Equatable {
    let label: String
    let coins: Int
}

/// 🛠 관리자 화면에서 고칠 사용자
struct AdminUser: Identifiable, Equatable {
    var id: String { uid }
    let uid: String
    let name: String
    let score: Int
    let coins: Int
    let potions: Int
    var banned: Bool = false
}

/// 🛠 관리자 화면의 신고 묶음 (대상 한 명)
/// 📊 상점 판매 한 줄: 산 개수 · 구매 건수 · 쓴 💰 · 쓴 점수
struct SaleStat { let qty: Int; let orders: Int; let coins: Int; let score: Int }
/// 💳 현금 결제 한 줄: 건수 · 그중 환불
struct PaidStat { let n: Int; let refunded: Int }
/// 📈 하루 상점 판매
struct SaleDay: Identifiable { var id: String { day }; let day: String; let orders: Int; let coins: Int; let score: Int }

/// 🛠 관리자 📊 판매 통계. items·paid는 기간("today" · "week" · "month" · "all") → 상품 → 값.
/// since: 상점 판매 기록이 시작된 날 (없으면 nil). owners: 지금 가진 사람 수 (땅 · 유료 스킨)
struct AdminSales {
    let today: String
    let since: String?
    let items: [String: [String: SaleStat]]
    let paid: [String: [String: PaidStat]]
    let stores: [String: Int]
    let owners: [String: Int]
    let days: [SaleDay]
}

struct AdminReport: Identifiable {
    var id: String { uid }
    let uid: String
    /// 지금 닉네임 / 신고 당시 닉네임
    let name: String
    let reportedName: String
    /// 사유별 건수: name · cheat · abuse · other
    let reasons: [String: Int]
    /// 서로 다른 신고자 수
    let reporters: Int
    /// 최근 신고 (초)
    let lastAt: Double
    let gameIds: [String]
    let score: Int?
    let banned: Bool
    let exists: Bool
    /// 로그인 이메일 (관리자만 봄)
    let email: String?
}
