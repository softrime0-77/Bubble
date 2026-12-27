package com.bubble.game.game

import com.bubble.game.i18n.Lang

import kotlin.random.Random

/** [winPoints]/[losePoints]: 로그인 상태의 AI 대전 점수 (functions/src/index.ts의 AI_POINTS와 같게). */
enum class AiLevel(
    private val ko: String,
    private val en: String,
    val depth: Int,
    val mistakeRate: Double,
    /** 이 확률로 상대(사람)의 방울을 터뜨리지 않는 수만 둠 (봐주기). 서버 ai.ts와 같게 */
    val mercyRate: Double,
    val winPoints: Int,
    val losePoints: Int,
    /** 내 턴 시간(초). functions/src/index.ts의 AI_TURN_MS와 같게 */
    val turnSec: Int,
) {
    EASY("쉬움", "Easy", 1, 0.7, 0.6, 1, 0, 20),
    NORMAL("보통", "Normal", 4, 0.12, 0.0, 5, -1, 15),
    HARD("어려움", "Hard", 9, 0.0, 0.0, 10, -2, 8),
    ;

    /** 순서: zh, hi, es, fr, ar, de, pt, ru, ja */
    private val others: List<String>
        get() = when (this) {
            EASY -> listOf("简单", "आसान", "Fácil", "Facile", "سهل", "Leicht", "Fácil", "Легко", "かんたん", "ง่าย", "Dễ", "Mudah", "簡單")
            NORMAL -> listOf("普通", "सामान्य", "Normal", "Normal", "عادي", "Normal", "Normal", "Нормально", "ふつう", "ปกติ", "Thường", "Normal", "普通")
            HARD -> listOf("困难", "कठिन", "Difícil", "Difficile", "صعب", "Schwer", "Difícil", "Сложно", "むずかしい", "ยาก", "Khó", "Sulit", "困難")
        }

    val label: String get() = Lang.pick(listOf(ko, en) + others)
}

/** 알파-베타 미니맥스 AI. 판이 작아서 깊게 읽어도 순식간에 끝납니다. */
class Ai(private val level: AiLevel, private val random: Random = Random.Default) {

    fun choose(board: Board, side: Side): Move {
        val moves = GameLogic.legalMoves(board, side)
        require(moves.isNotEmpty()) { "둘 수 있는 수가 없습니다" }
        if (level.mercyRate > 0 && random.nextDouble() < level.mercyRate) {
            val alive = board.sets(side.opponent).count { it > 0 }
            val kind = moves.filter { m -> GameLogic.apply(board, side, m).board.sets(side.opponent).count { it > 0 } >= alive }
            if (kind.isNotEmpty()) return kind.random(random)
        }
        if (random.nextDouble() < level.mistakeRate) return moves.random(random)

        var best = Int.MIN_VALUE
        val bestMoves = mutableListOf<Move>()
        for (m in moves) {
            val next = GameLogic.apply(board, side, m).board
            val score = -search(next, side.opponent, level.depth - 1, -WIN * 2, WIN * 2)
            if (score > best) {
                best = score
                bestMoves.clear()
                bestMoves += m
            } else if (score == best) {
                bestMoves += m
            }
        }
        return bestMoves.random(random)
    }

    /** [toMove] 입장에서의 점수 (네가맥스). */
    private fun search(board: Board, toMove: Side, depth: Int, alphaIn: Int, beta: Int): Int {
        board.winner()?.let { w -> return if (w == toMove) WIN + depth else -WIN - depth }
        if (depth <= 0) return evaluate(board, toMove)
        var alpha = alphaIn
        var best = Int.MIN_VALUE
        for (m in GameLogic.legalMoves(board, toMove)) {
            val next = GameLogic.apply(board, toMove, m).board
            val score = -search(next, toMove.opponent, depth - 1, -beta, -alpha)
            if (score > best) best = score
            if (best > alpha) alpha = best
            if (alpha >= beta) break
        }
        return best
    }

    /** 살아있는 세트 수가 중요하고, 4마리 세트는 터지기 직전이라 위험합니다. */
    private fun evaluate(board: Board, side: Side): Int {
        fun value(sets: List<Int>): Int {
            var v = 0
            for (n in sets) {
                if (n > 0) v += 100
                v += when (n) { 1 -> 6; 2 -> 10; 3 -> 8; 4 -> -4; else -> 0 }
            }
            return v
        }
        return value(board.sets(side)) - value(board.sets(side.opponent))
    }

    private companion object {
        const val WIN = 100_000
    }
}
