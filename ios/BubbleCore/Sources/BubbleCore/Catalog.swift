import Foundation

/// 계급. 값은 서버(functions/src/catalog.ts RANKS)·안드로이드와 같아야 합니다.
public enum Rank: Int, CaseIterable, Sendable {
    case dirt, copper, silver, gold, ruby, sapphire, diamond, pinkDiamond

    public var minScore: Int {
        switch self {
        case .dirt: return Int.min
        case .copper: return 1001
        case .silver: return 1401
        case .gold: return 2001
        case .ruby: return 4001
        case .sapphire: return 7001
        case .diamond: return 10001
        case .pinkDiamond: return 50001
        }
    }

    /// 반짝임 단계 (흙 0 ~ 핑크다이아 7)
    public var sparkle: Int { rawValue }
    /// 이겨서 얻는 점수에 붙는 보너스 % (다이아·핑크다이아는 I단계 값, 단계별 값은 Tier)
    public var bonusPercent: Int { [0, 5, 10, 15, 20, 25, 30, 40][rawValue] }
    public var emoji: String { ["🟫", "🟠", "⚪", "🟡", "🔴", "🔷", "💎", "🌸"][rawValue] }

    public static func of(_ score: Int) -> Rank {
        Rank.allCases.last { score >= $0.minScore } ?? .dirt
    }

    public func bonus(for base: Int) -> Int {
        base > 0 ? Int((Double(base * bonusPercent) / 100).rounded()) : 0
    }
}

/// 계급 단계. 다이아·핑크다이아는 I·II·III으로 나뉘고 단계마다 보너스가 조금씩 올라감.
/// 나머지 계급은 단계 없음(step 0). 배지 모양은 rank를 따름. 서버 RANKS·안드로이드 Tier와 같아야 합니다.
public struct Tier: Equatable, Hashable, Sendable {
    public let rank: Rank
    public let step: Int
    public let minScore: Int
    public let bonusPercent: Int

    public static let all: [Tier] = [
        Tier(rank: .dirt, step: 0, minScore: Int.min, bonusPercent: 0),
        Tier(rank: .copper, step: 0, minScore: 1001, bonusPercent: 5),
        Tier(rank: .silver, step: 0, minScore: 1401, bonusPercent: 10),
        Tier(rank: .gold, step: 0, minScore: 2001, bonusPercent: 15),
        Tier(rank: .ruby, step: 0, minScore: 4001, bonusPercent: 20),
        Tier(rank: .sapphire, step: 0, minScore: 7001, bonusPercent: 25),
        Tier(rank: .diamond, step: 1, minScore: 10001, bonusPercent: 30),
        Tier(rank: .diamond, step: 2, minScore: 20001, bonusPercent: 33),
        Tier(rank: .diamond, step: 3, minScore: 35001, bonusPercent: 36),
        Tier(rank: .pinkDiamond, step: 1, minScore: 50001, bonusPercent: 40),
        Tier(rank: .pinkDiamond, step: 2, minScore: 70001, bonusPercent: 43),
        Tier(rank: .pinkDiamond, step: 3, minScore: 100001, bonusPercent: 46),
    ]

    public static func of(_ score: Int) -> Tier {
        all.last { score >= $0.minScore } ?? all[0]
    }

    /// 낮은 계급부터 0, 1, 2… (승급·강등 비교용)
    public var index: Int { Tier.all.firstIndex(of: self) ?? 0 }
    public var next: Tier? { index + 1 < Tier.all.count ? Tier.all[index + 1] : nil }
    /// 단계만큼 아이콘을 늘어놓음: 💎 · 💎💎 · 💎💎💎
    public var emoji: String { String(repeating: rank.emoji, count: max(step, 1)) }
    public var sparkle: Int { rank.sparkle }
    /// 단계 표시 ("II"), 단계 없는 계급은 빈 문자열
    public var roman: String { ["", "I", "II", "III"][step] }

    public func bonus(for base: Int) -> Int {
        base > 0 ? Int((Double(base * bonusPercent) / 100).rounded()) : 0
    }
}

/// 상점 동물 (소모품: 랜덤 매칭 1판에 1개)
public enum Animal: String, CaseIterable, Sendable {
    case dog = "DOG"
    case sheep = "SHEEP"
    case giraffe = "GIRAFFE"
    /// 무료 캐릭터: 모습만 햄스터로, 효과 없음·소모되지 않음
    case hamster = "HAMSTER"
    // 유료 스킨 (한 번 사면 계속, 효과 없음). 서버 COSMETIC_SKINS와 같은 가격
    case pinkCat = "PINK_CAT"
    case blackCat = "BLACK_CAT"
    case snowHamster = "SNOW_HAMSTER"
    case goldHamster = "GOLD_HAMSTER"
    /// 🐱 배신냥: 고양이 왕국을 배신하고 햄스터 독립을 돕는 고양이 (모습만)
    case traitorCat = "TRAITOR_CAT"
    /// 💰 복냥이: 한 번 사면 계속. 공격할 때마다 50% 확률로 상점 포인트 +1 (하루 최대 30)
    case luckyCat = "LUCKY_CAT"
    /// 🐙 문어 · 🐧 펭귄: 모습 + 효과만
    case octopus = "OCTOPUS"
    case penguin = "PENGUIN"
    /// 🐼 출석 판다: 장착하고 출석하면 💰 +5
    case panda = "PANDA"
    /// 🐉 아기 용: 상대 방울을 터뜨리면 💰 +2 (하루 최대 10)
    case dragon = "DRAGON"
    /// 🐰 연승 토끼: 연승할수록 리본 (최대 5)
    case rabbit = "RABBIT"
    /// 🛡️ 기사 햄스터: 하루 첫 패배(랜덤 매칭·점수 걸린 친구 대전)는 점수가 안 깎임
    case knight = "KNIGHT"
    /// 🎭 변신 햄스터: 판마다 가진 캐릭터 중 하나로 랜덤 변신 (그 캐릭터의 대전 효과도 같이)
    case morph = "MORPH"
    /// 📦 보물 햄스터: 랜덤 매칭에서 이기면 20% 확률로 보물상자 (💰 5~30 또는 💖 1개, 하루 2번)
    case treasure = "TREASURE"
    /// 🔮 예언 햄스터: AI 대전에서 한 판 1번 추천 수 힌트 (쓴 판은 이겨도 점수 절반)
    case oracle = "ORACLE"
    /// 👯 쌍둥이 햄스터: 가진 캐릭터 2개를 골라 그 효과를 같이 씀
    case twin = "TWIN"
    /// 🎅 산타 햄스터 (기간 한정 ~12/31): 이기면 산타의 선물 💰 (하루 첫 승리 +40, 그다음 +5, 하루 최대 80)
    case santa = "SANTA"
    /// 🧧 신년 햄스터 (기간 한정 1/1~2/28): 장착하고 출석하면 세뱃돈 💰 20~100
    case newYear = "NEW_YEAR"
    /// 👑 왕관 햄스터: 랜덤 매칭·점수 걸린 친구 대전을 이기면 왕의 하사금 (하루 첫 승리 💰 +30, 그다음 +3, 하루 최대 60)
    case crown = "CROWN"
    /// 🌌 우주 햄스터: 이기면 ⭐ 별 조각 (랜덤 매칭 2 · 점수 걸린 친구 대전 1), 10개면 💖 1개 (하루 최대 3개)
    case space = "SPACE"
    /// 🏴‍☠️ 해적 햄스터: 랜덤 매칭을 이기면 약탈 💰 +5 (상대가 👑 왕관이면 +10), 하루 최대 40
    case pirate = "PIRATE"
    /// 🍼 길냥이: 랜덤 매칭·점수 걸린 친구 대전에서 지면 동냥 💰 +5 (하루 최대 20, 기권은 빼고)
    case strayCat = "STRAY_CAT"
    /// 🥷 닌자냥: 3초 안에 두면 💰 +1 (하루 최대 20, AI 대전 빼고) · 상대 화면에 내 시간이 연막으로 가려짐 (마지막 5초는 보임)
    case ninjaCat = "NINJA_CAT"
    /// 🕶️ 스파이냥: 랜덤 매칭을 이기면 진 상대의 캐릭터 효과를 훔쳐 다음 한 판 같이 씀
    case spyCat = "SPY_CAT"
    /// 🧶 털실냥: 분할(✂️)할 때마다 💰 +2 (하루 최대 20)
    case yarnCat = "YARN_CAT"
    /// 📦 상자냥: 내 🫧 뽁뽁이가 막았을 때 50% 확률로 뽁뽁이를 다시 챙김 (하루 최대 2번)
    case boxCat = "BOX_CAT"
    /// 🌙 밤냥이: 밤(폰 시간 21시~새벽 3시)에 랜덤 매칭을 이기면 💰 +8 (하루 최대 40)
    case nightCat = "NIGHT_CAT"
    /// 🐈‍⬛ 아홉목숨냥: 매달 1일 목숨 9개, 부활할 때 💖 부활물약 대신 목숨을 먼저 씀
    case nineCat = "NINE_CAT"
    /// 🦄 유니콘: 팔지 않음. 다이아 계급 이상이면 장착
    case unicorn = "UNICORN"

    public var price: Int {
        switch self {
        case .sheep: return 40
        case .dog: return 20
        case .giraffe: return 70
        case .hamster: return 0
        case .pinkCat, .blackCat, .snowHamster: return 300
        case .goldHamster: return 500
        case .traitorCat: return 200
        case .luckyCat: return 1000
        case .octopus, .penguin: return 400
        case .panda: return 500
        case .dragon: return 700
        case .rabbit: return 600
        case .knight: return 1000
        case .morph: return 2000
        case .treasure: return 1000
        case .oracle, .twin: return 2000
        case .santa, .newYear: return 1500
        case .crown, .space: return 3000
        case .pirate: return 2000
        case .strayCat: return 1000
        case .ninjaCat, .spyCat: return 2000
        case .yarnCat: return 1000
        case .boxCat: return 1500
        case .nightCat: return 2000
        case .nineCat: return 3000
        case .unicorn: return 0
        }
    }
    public var opponentTurnSec: Int {
        switch self {
        case .sheep: return 12
        case .dog: return 15
        case .giraffe: return 8
        case .hamster, .pinkCat, .blackCat, .snowHamster, .goldHamster, .traitorCat, .luckyCat, .octopus, .penguin, .panda, .dragon, .rabbit, .knight, .morph, .treasure, .oracle, .twin, .santa, .newYear, .crown, .space, .pirate, .strayCat, .ninjaCat, .spyCat, .yarnCat, .boxCat, .nightCat, .nineCat, .unicorn: return Shop.defaultTurnSec
        }
    }
    /// 유료 스킨 (한 번 사면 계속, 모습만)
    public var cosmetic: Bool { [.pinkCat, .blackCat, .snowHamster, .goldHamster, .traitorCat, .luckyCat, .octopus, .penguin, .panda, .dragon, .rabbit, .knight, .morph, .treasure, .oracle, .twin, .santa, .newYear, .crown, .space, .pirate, .strayCat, .ninjaCat, .spyCat, .yarnCat, .boxCat, .nightCat, .nineCat].contains(self) }
    /// 계급 캐릭터 (팔지 않음): 🦄 유니콘은 다이아(10001점) 이상이면 무료로 장착
    public var rankOnly: Bool { self == .unicorn }
    public var rankMin: Int { self == .unicorn ? 10_001 : 0 }
    /// 효과가 있는 영구 캐릭터 (복냥이)
    public var lucky: Bool { self == .luckyCat }
    /// 소모품 동물 (랜덤 매칭 1판에 1개)
    public var consumable: Bool { !free && !cosmetic && !rankOnly }
    /// 그릴 때 고양이 모양인지 (상점 미리보기용). 세계관상 내 캐릭터는 모두 햄스터
    public var looksLikeCat: Bool { [.traitorCat, .strayCat, .ninjaCat, .spyCat, .yarnCat, .boxCat, .nightCat, .nineCat].contains(self) }
    /// 🐧 판매 중단 (상점·캐릭터 목록에서 숨김, 서버도 안 팖)
    public var retired: Bool { self == .penguin }
    /// 무료 캐릭터 (사지 않고 바로 장착, 효과 없음)
    public var free: Bool { price == 0 && !rankOnly }
    /// ⏳ 기간 한정 판매 날짜: 사용자 **현지 날짜**로 시작일 0시부터 끝나는 날 0시 직전까지.
    /// 기간이 지나도 산 사람은 계속 씀. functions/src/catalog.ts LIMITED_SALES와 같은 날짜
    private var saleDates: (from: (Int, Int, Int), until: (Int, Int, Int))? {
        switch self {
        case .santa: return ((2026, 12, 1), (2027, 1, 1))
        case .newYear: return ((2027, 1, 1), (2027, 3, 1))
        default: return nil
        }
    }
    public var limited: Bool { saleDates != nil }
    /// 판매 시작·끝: tz 시간대(기본은 폰 시간대)의 0시
    public func saleFrom(_ tz: TimeZone = .current) -> Date? {
        saleDates.map { Shop.midnight($0.from.0, $0.from.1, $0.from.2, tz) }
    }
    public func saleUntil(_ tz: TimeZone = .current) -> Date? {
        saleDates.map { Shop.midnight($0.until.0, $0.until.1, $0.until.2, tz) }
    }
    /// 지금(now) 살 수 있는지 (기간 한정이 아니면 늘 true). 서버는 어느 시간대든 판매 중이면 허용
    public func onSale(_ now: Date = Date(), _ tz: TimeZone = .current) -> Bool {
        guard let from = saleFrom(tz), let until = saleUntil(tz) else { return true }
        return now >= from && now < until
    }
}

public enum Shop {
    public static let potionPrice = 50
    /// 🫧 뽁뽁이: 장착해 두면 모든 대전에 1개 들고 감, 막았을 때만 1개 소모. functions/src/catalog.ts WRAP_PRICE와 같게
    public static let wrapPrice = 70
    public static let maxWrapsPerGame = 1
    /// ✏️ 닉네임 변경권 (첫 변경은 무료). functions/src/catalog.ts RENAME_PRICE와 같게
    public static let renamePrice = 100
    /// 🌈 땅: 계급·랭킹 점수로 사는 최종 목표 (랭킹 점수에서 빠짐, 💰 상점 포인트 사용 불가, 한 번만). functions/src/catalog.ts LAND_PRICE와 같게
    public static let landPrice = 100_000
    /// 🌾 땅 수확: 땅이 있으면 매일 출석할 때 💰 +15. functions/src/catalog.ts LAND_HARVEST_COINS와 같게
    public static let landHarvestCoins = 15
    public static let boostPrice = 100
    public static let boostMultiplier = 3
    public static let maxRevivesPerGame = 3
    public static let defaultTurnSec = 20
    public static let winPoints = 30
    public static let losePoints = 10
    /// 친구 대전 점수 (functions/src/friend.ts와 같게): 승리 +30, 패배 -10, 같은 친구와 하루 5판까지
    public static let friendWinPoints = 30
    public static let friendLosePoints = 10
    public static let friendRatedPerDay = 5
    /// 💰 복냥이: 공격할 때 💰 +1 확률(%)과 하루 최대 (functions/src/catalog.ts LUCKY_*와 같게)
    public static let luckyChancePct = 50
    public static let luckyDailyMax = 30
    /// 🐼 판다 보너스, 🐉 아기 용(터뜨릴 때 💰, 하루 최대), 🐰 리본 최대 (functions/src/catalog.ts와 같게)
    /// 묶음 할인 (개수, 가격). functions/src/catalog.ts BUNDLES와 같게. 부활물약·뽁뽁이·×3 부스터 1·3·5·10개, 동물 1·3개
    public static func bundles(_ item: String) -> [(qty: Int, price: Int)] {
        switch item {
        case "POTION": return [(1, 50), (3, 135), (5, 200), (10, 350)]
        // 🫧 뽁뽁이: 부활물약과 같은 할인율 (3개 10% · 5개 20% · 10개 30%)
        case "WRAP": return [(1, 70), (3, 189), (5, 280), (10, 490)]
        // 🚀 ×3 점수 부스터: 같은 할인율
        case "BOOST": return [(1, 100), (3, 270), (5, 400), (10, 700)]
        case "SHEEP": return [(1, 40), (3, 100)]
        case "DOG": return [(1, 20), (3, 50)]
        case "GIRAFFE": return [(1, 70), (3, 180)]
        default: return []
        }
    }

    public static let pandaCheckinBonus = 10
    public static let dragonPopCoins = 2
    public static let dragonDailyMax = 10
    public static let rabbitMaxRibbons = 5
    /// 🐰 연승 보상: 3연승 💰5 · 5연승 💰15 · 6연승부터 💰2, 하루 최대 30 (functions/src/catalog.ts rabbitCoins와 같게)
    public static let rabbit3Coins = 5
    public static let rabbit5Coins = 15
    public static let rabbitMoreCoins = 2
    public static let rabbitDailyMax = 30
    /// 🦄 유니콘 무지개 축복: 이길 때마다 💰3, 하루 최대 30 (functions/src/catalog.ts와 같게)
    public static let unicornWinCoins = 3
    public static let unicornDailyMax = 30
    /// 📦 보물 햄스터: 랜덤 매칭 승리 때 상자가 열릴 확률(%), 하루 최대 (functions/src/catalog.ts TREASURE_*와 같게)
    public static let treasureChancePct = 20
    public static let treasureDailyMax = 2
    /// 👯 쌍둥이가 같이 쓰는 효과 수
    public static let twinCount = 2
    /// 🎅 산타의 선물: 하루 첫 승리 💰, 그다음 승리마다 💰, 하루 최대 (functions/src/catalog.ts SANTA_*와 같게)
    public static let santaFirstWinCoins = 40
    public static let santaWinCoins = 5
    public static let santaDailyMax = 80
    /// 👑 왕의 하사금: 하루 첫 승리 💰, 그다음 승리마다 💰, 하루 최대 (functions/src/catalog.ts CROWN_*와 같게)
    public static let crownFirstWinCoins = 30
    public static let crownWinCoins = 3
    public static let crownDailyMax = 60
    /// 🌌 별 조각: 승리 때 ⭐, ⭐ 몇 개면 💖 1개, 하루 최대 💖 (functions/src/catalog.ts SPACE_*와 같게)
    public static let spaceStarsRandom = 2
    public static let spaceStarsFriend = 1
    public static let spaceStarsPerPotion = 10
    public static let spaceDailyPotions = 3
    /// 🏴‍☠️ 약탈: 랜덤 매칭 승리 💰, 상대가 👑 왕관이면 💰, 하루 최대 (functions/src/catalog.ts PIRATE_*와 같게)
    public static let pirateWinCoins = 5
    public static let pirateBigCoins = 10
    public static let pirateDailyMax = 40
    /// 🗺️ 보물지도: 몇 연승마다, 💰, 하루 몇 번 (functions/src/catalog.ts PIRATE_MAP_*와 같게)
    public static let pirateMapStreak = 3
    public static let pirateMapCoins = 20
    public static let pirateMapDaily = 2
    /// 🍼 길냥이 동냥: 질 때 💰, 하루 최대 (functions/src/catalog.ts STRAY_*와 같게)
    public static let strayLossCoins = 5
    public static let strayDailyMax = 20
    /// 🥷 닌자냥 번개 손: 몇 초 안에 두면 💰 +1, 하루 최대 · 연막이 걷히는 마지막 초 (functions/src/catalog.ts NINJA_*와 같게)
    public static let ninjaQuickSec = 3
    public static let ninjaDailyMax = 20
    public static let ninjaRevealSec = 5
    /// 🧶 털실냥 · 📦 상자냥 · 🌙 밤냥이 · 🐈‍⬛ 아홉목숨냥 (functions/src/catalog.ts YARN_* · BOX_* · NIGHT_* · NINE_*와 같게)
    public static let yarnSplitCoins = 2
    public static let yarnDailyMax = 20
    public static let boxSavePct = 50
    public static let boxDailyMax = 2
    public static let nightWinCoins = 8
    public static let nightDailyMax = 40
    public static let nightFrom = 21
    public static let nightUntil = 3
    public static let nineLives = 9
    /// 🧧 세뱃돈 범위와 대박(100) 확률(%) (functions/src/catalog.ts NEW_YEAR_TABLE과 같게)
    public static let newYearMin = 20
    public static let newYearMax = 100
    public static let newYearJackpotPct = 10

    /// tz 시간대의 y년 m월 d일 0시
    public static func midnight(_ y: Int, _ m: Int, _ d: Int, _ tz: TimeZone) -> Date {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = tz
        return cal.date(from: DateComponents(year: y, month: m, day: d))!
    }
    /// 한국 시간 y년 m월 d일 0시
    public static func kst(_ y: Int, _ m: Int, _ d: Int) -> Date {
        midnight(y, m, d, TimeZone(secondsFromGMT: 9 * 3600)!)
    }

    /// 👯 쌍둥이가 고를 수 있는 캐릭터: 가진 유료 스킨(쌍둥이·변신 빼고) + 계급이 되는 계급 캐릭터 (functions/src/catalog.ts twinPool과 같게)
    public static func twinPool(_ owned: Set<Animal>, score: Int) -> [Animal] {
        Animal.allCases.filter { ($0.cosmetic && owned.contains($0) && $0 != .twin && $0 != .morph) || ($0.rankOnly && score >= $0.rankMin) }
    }

    /// 👯 이번 판에 쓸 효과: 고른 것 중 가진 것, 안 골랐으면(nil) 앞의 2개 (functions/src/catalog.ts twinFx와 같게)
    public static func twinFx(_ pick: [String]?, owned: Set<Animal>, score: Int) -> [Animal] {
        let pool = twinPool(owned, score: score)
        guard let pick else { return Array(pool.prefix(twinCount)) }
        var out: [Animal] = []
        for id in pick { if let a = Animal(rawValue: id), pool.contains(a), !out.contains(a) { out.append(a) } }
        return Array(out.prefix(twinCount))
    }
}
