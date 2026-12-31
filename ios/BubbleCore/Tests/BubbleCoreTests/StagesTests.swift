import XCTest
@testable import BubbleCore

final class StagesTests: XCTestCase {
    func testStagesOpenInOrder() {
        XCTAssertEqual(Stages.all.map(\.n), [1, 2, 3, 4, 5])
        XCTAssertTrue(Stages.isOpen(1, cleared: 0))
        XCTAssertFalse(Stages.isOpen(2, cleared: 0))
        XCTAssertTrue(Stages.isOpen(1, cleared: 5))
        XCTAssertFalse(Stages.isOpen(6, cleared: 5))
        XCTAssertEqual(Stages.next(cleared: 0), 1)
        XCTAssertEqual(Stages.next(cleared: 5), 5)
    }

    /// 서버(functions/src/stages.ts)와 같은 보상
    func testRewardsMatchServer() {
        XCTAssertEqual(Stages.all.map(\.coins), [20, 30, 40, 60, 100])
        XCTAssertEqual(Stages.all.map(\.potions), [1, 1, 1, 2, 3])
        XCTAssertEqual(Stages.all.map(\.wraps), [0, 0, 1, 0, 1])
        XCTAssertEqual(Stages.all.map(\.turnSec), [30, 25, 20, 12, 15])
    }
}
