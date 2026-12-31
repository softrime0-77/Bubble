package com.bubble.game.game

/**
 * 🗺️ 햄스터 모험: 처음 온 사람을 위한 이야기 스테이지 (상대는 고양이 AI, 판·보상은 서버가 처리).
 * 순서·턴 시간·보상은 서버(functions/src/stages.ts)·iOS(BubbleCore Stages.swift)와 같아야 합니다. 문구는 ui/StageText.kt
 */
data class Stage(val n: Int, val cat: Animal, val turnSec: Int, val coins: Int, val potions: Int, /** 🫧 뽁뽁이 */ val wraps: Int = 0)

object Stages {
    val all = listOf(
        Stage(1, Animal.STRAY_CAT, turnSec = 30, coins = 20, potions = 1),
        Stage(2, Animal.YARN_CAT, turnSec = 25, coins = 30, potions = 1),
        Stage(3, Animal.BOX_CAT, turnSec = 20, coins = 40, potions = 1, wraps = 1),
        Stage(4, Animal.NINJA_CAT, turnSec = 12, coins = 60, potions = 2),
        Stage(5, Animal.NINE_CAT, turnSec = 15, coins = 100, potions = 3, wraps = 1),
    )

    /** [n]번 스테이지 (범위를 벗어나면 가장 가까운 것) */
    fun of(n: Int): Stage = all[(n - 1).coerceIn(all.indices)]

    /** 다음에 할 스테이지 (다 깼으면 마지막) */
    fun next(cleared: Int): Int = (cleared + 1).coerceIn(1, all.size)

    /** 1번부터 차례로 열림 */
    fun open(n: Int, cleared: Int): Boolean = n in 1..all.size && n <= cleared + 1
}
