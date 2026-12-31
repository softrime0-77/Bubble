import Foundation

/// 🗺️ 햄스터 모험: 처음 온 사람을 위한 이야기 스테이지 (상대는 고양이 AI, 판·보상은 서버가 처리).
/// 순서·턴 시간·보상은 서버(functions/src/stages.ts)·안드로이드(game/Stages.kt)와 같아야 합니다. 문구는 Bubble/StageText.swift
public struct Stage: Identifiable, Equatable, Sendable {
    public let n: Int
    public let cat: Animal
    public let turnSec: Int
    public let coins: Int
    public let potions: Int
    /// 🫧 뽁뽁이
    public let wraps: Int
    public var id: Int { n }
}

public enum Stages {
    public static let all: [Stage] = [
        Stage(n: 1, cat: .strayCat, turnSec: 30, coins: 20, potions: 1, wraps: 0),
        Stage(n: 2, cat: .yarnCat, turnSec: 25, coins: 30, potions: 1, wraps: 0),
        Stage(n: 3, cat: .boxCat, turnSec: 20, coins: 40, potions: 1, wraps: 1),
        Stage(n: 4, cat: .ninjaCat, turnSec: 12, coins: 60, potions: 2, wraps: 0),
        Stage(n: 5, cat: .nineCat, turnSec: 15, coins: 100, potions: 3, wraps: 1),
    ]

    /// [n]번 스테이지 (범위를 벗어나면 가장 가까운 것)
    public static func of(_ n: Int) -> Stage { all[min(max(n - 1, 0), all.count - 1)] }

    /// 다음에 할 스테이지 (다 깼으면 마지막)
    public static func next(cleared: Int) -> Int { min(max(cleared + 1, 1), all.count) }

    /// 1번부터 차례로 열림
    public static func isOpen(_ n: Int, cleared: Int) -> Bool { n >= 1 && n <= all.count && n <= cleared + 1 }
}
