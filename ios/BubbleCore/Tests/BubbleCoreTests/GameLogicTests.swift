import XCTest
@testable import BubbleCore

final class GameLogicTests: XCTestCase {
    func testAttackAddsAttackerCount() throws {
        let b = Board(cat: [1, 2], ham: [1, 1])
        let r = try GameLogic.apply(b, .cat, .add(from: 1, toOpponent: true, to: 0))
        XCTAssertEqual(r.board.ham, [3, 1])
        XCTAssertNil(r.exploded)
    }

    func testFiveOrMoreExplodes() throws {
        let r = try GameLogic.apply(Board(cat: [4, 1], ham: [1, 3]), .cat, .add(from: 0, toOpponent: true, to: 1))
        XCTAssertEqual(r.board.ham, [1, 0])
        XCTAssertEqual(r.exploded, Explosion(side: .hamster, index: 1))
    }

    func testDeadSetsCannotBeBoostedOrAttacked() {
        let b = Board(cat: [3, 0], ham: [0, 2])
        XCTAssertFalse(GameLogic.isLegal(b, .cat, .add(from: 0, toOpponent: false, to: 1)))
        XCTAssertFalse(GameLogic.isLegal(b, .cat, .add(from: 0, toOpponent: true, to: 0)))
        XCTAssertTrue(GameLogic.isLegal(b, .cat, .add(from: 0, toOpponent: true, to: 1)))
    }

    func testSplitLimitedToThree() throws {
        var b = Board(cat: [2, 0], ham: [1, 1])
        b = try GameLogic.apply(b, .cat, .split(from: 0)).board
        XCTAssertEqual(b.cat, [1, 1])
        XCTAssertEqual(b.catSplits, 2)
        XCTAssertFalse(GameLogic.isLegal(Board(cat: [4, 0], ham: [1, 1], catSplits: 0), .cat, .split(from: 0)))
    }

    func testReviveUsesPotion() throws {
        let b = Board(cat: [3, 0], ham: [1, 1], catRevives: 1)
        let r = try GameLogic.apply(b, .cat, .revive(index: 1))
        XCTAssertEqual(r.board.cat, [3, 1])
        XCTAssertEqual(r.board.catRevives, 0)
    }

    func testBubbleWrapBlocksOnePoppingAttack() throws {
        let b = Board(cat: [4, 1], ham: [1, 3], hamWraps: 1)
        let r = try GameLogic.apply(b, .cat, .add(from: 0, toOpponent: true, to: 1))
        XCTAssertTrue(r.info.blocked)
        XCTAssertNil(r.exploded)
        XCTAssertEqual(r.board.ham, [1, 3])
        XCTAssertEqual(r.board.hamWraps, 0)
        // 두 번째는 막지 못하고 펑
        let r2 = try GameLogic.apply(r.board, .cat, .add(from: 0, toOpponent: true, to: 1))
        XCTAssertFalse(r2.info.blocked)
        XCTAssertEqual(r2.board.ham, [1, 0])
    }

    func testBubbleWrapIgnoresSafeAttacksAndOwnBoosts() throws {
        let b = Board(cat: [1, 1], ham: [3, 2], catWraps: 1, hamWraps: 1)
        let hit = try GameLogic.apply(b, .cat, .add(from: 0, toOpponent: true, to: 0))
        XCTAssertFalse(hit.info.blocked)
        XCTAssertEqual(hit.board.ham, [4, 2])
        XCTAssertEqual(hit.board.hamWraps, 1)
        let selfPop = try GameLogic.apply(b, .hamster, .add(from: 0, toOpponent: false, to: 1))
        XCTAssertFalse(selfPop.info.blocked)
        XCTAssertEqual(selfPop.board.ham, [3, 0])
        XCTAssertEqual(selfPop.board.hamWraps, 1)
        XCTAssertEqual(Shop.wrapPrice, 70)
        XCTAssertEqual(Shop.bundles("WRAP").map { $0.price }, [70, 189, 280, 490])
        XCTAssertEqual(Shop.bundles("BOOST").map { $0.price }, [100, 270, 400, 700])
    }

    func testWinnerWhenBothSetsPop() throws {
        let r = try GameLogic.apply(Board(cat: [4, 1], ham: [0, 1]), .cat, .add(from: 0, toOpponent: true, to: 1))
        XCTAssertEqual(r.board.winner, .cat)
        XCTAssertTrue(GameLogic.legalMoves(r.board, .hamster).isEmpty)
    }

    func testMoveEncodingMatchesServer() {
        XCTAssertEqual(Move.add(from: 1, toOpponent: true, to: 0).encoded, "A:1:1:0")
        for m in [Move.add(from: 0, toOpponent: false, to: 1), .split(from: 1), .revive(index: 0)] {
            XCTAssertEqual(Move.decode(m.encoded), m)
        }
        XCTAssertNil(Move.decode("A:2:1:0"))
    }

    func testHardAiTakesImmediateWin() throws {
        let b = Board(cat: [4, 0], ham: [0, 1])
        let m = Ai(level: .hard).choose(b, .cat)
        XCTAssertEqual(try GameLogic.apply(b, .cat, m).board.winner, .cat)
    }

    func testAiGamesAlwaysFinishOrStayLegal() throws {
        for g in 0..<20 {
            var b = Board()
            var side = Side.cat
            var turns = 0
            while b.winner == nil && turns < 200 {
                let lv = AiLevel.allCases[(g + turns) % 3]
                b = try GameLogic.apply(b, side, Ai(level: lv).choose(b, side)).board
                side = side.opponent
                turns += 1
            }
        }
    }

    func testRanksAndBonusMatchServer() {
        XCTAssertEqual(Rank.of(1000), .dirt)
        XCTAssertEqual(Rank.of(1001), .copper)
        XCTAssertEqual(Rank.of(1400), .copper)
        XCTAssertEqual(Rank.of(1401), .silver)
        XCTAssertEqual(Rank.of(2001), .gold)
        XCTAssertEqual(Rank.of(4001), .ruby)
        XCTAssertEqual(Rank.of(7001), .sapphire)
        XCTAssertEqual(Rank.of(10000), .sapphire)
        XCTAssertEqual(Rank.of(10001), .diamond)
        XCTAssertEqual(Rank.of(50000), .diamond)
        XCTAssertEqual(Rank.of(50001), .pinkDiamond)
        XCTAssertEqual(Rank.diamond.bonus(for: 30), 9)
        XCTAssertEqual(Rank.pinkDiamond.bonus(for: 30), 12)
        XCTAssertEqual(Rank.copper.bonus(for: 30), 2)
    }

    func testTiersSplitDiamondAndPinkDiamond() {
        XCTAssertEqual(Tier.of(10000).rank, .sapphire)
        XCTAssertEqual(Tier.of(20000).step, 1)
        XCTAssertEqual(Tier.of(20001).step, 2)
        XCTAssertEqual(Tier.of(35001).step, 3)
        XCTAssertEqual(Tier.of(50000).rank, .diamond)
        XCTAssertEqual(Tier.of(50001).rank, .pinkDiamond)
        XCTAssertEqual(Tier.of(70001).step, 2)
        XCTAssertEqual(Tier.of(100001).step, 3)
        // 서버 RANKS와 같은 보너스: 기본 30점에 다이아 39·40·41, 핑크다이아 42·43·44
        XCTAssertEqual(Tier.all.map(\.bonusPercent), [0, 5, 10, 15, 20, 25, 30, 33, 36, 40, 43, 46])
        XCTAssertEqual(Tier.all.dropFirst(6).map { $0.bonus(for: 30) }, [9, 10, 11, 12, 13, 14])
        XCTAssertTrue(Tier.of(20001).index > Tier.of(20000).index)
    }

    func testLimitedSaleByLocalDate() {
        // 사용자 폰 시간대의 현지 날짜로 판매 (functions/src/catalog.ts LIMITED_SALES와 같은 날짜)
        let seoul = TimeZone(identifier: "Asia/Seoul")!, la = TimeZone(identifier: "America/Los_Angeles")!
        func at(_ tz: TimeZone, _ y: Int, _ m: Int, _ d: Int, _ h: Int, _ mi: Int) -> Date {
            Shop.midnight(y, m, d, tz).addingTimeInterval(Double(h * 3600 + mi * 60))
        }
        XCTAssertEqual(Shop.kst(2026, 12, 1).timeIntervalSince1970, 1_796_050_800)
        XCTAssertTrue(Animal.santa.onSale(at(seoul, 2026, 12, 31, 23, 59), seoul))
        XCTAssertFalse(Animal.santa.onSale(at(seoul, 2027, 1, 1, 0, 0), seoul))
        // 한국이 1월 1일 아침이어도 로스앤젤레스는 아직 12월 31일 → 판매 중
        let koreaNewYearMorning = at(seoul, 2027, 1, 1, 9, 0)
        XCTAssertTrue(Animal.santa.onSale(koreaNewYearMorning, la))
        XCTAssertFalse(Animal.newYear.onSale(koreaNewYearMorning, la))
        XCTAssertTrue(Animal.newYear.onSale(koreaNewYearMorning, seoul))
        XCTAssertTrue(Animal.newYear.onSale(at(la, 2027, 2, 28, 23, 59), la))
        XCTAssertFalse(Animal.newYear.onSale(at(la, 2027, 3, 1, 0, 0), la))
        XCTAssertTrue(Animal.panda.onSale(Date(timeIntervalSince1970: 0)))
        XCTAssertEqual(Animal.allCases.filter(\.limited), [.santa, .newYear])
        XCTAssertEqual([Animal.santa.price, Animal.newYear.price], [1500, 1500])
    }
}
