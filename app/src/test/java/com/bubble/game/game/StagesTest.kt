package com.bubble.game.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StagesTest {
    @Test
    fun `stages open in order`() {
        assertEquals(listOf(1, 2, 3, 4, 5), Stages.all.map { it.n })
        assertTrue(Stages.open(1, 0))
        assertFalse(Stages.open(2, 0))
        assertTrue(Stages.open(1, 5))
        assertFalse(Stages.open(6, 5))
        assertEquals(1, Stages.next(0))
        assertEquals(5, Stages.next(5))
    }

    /** 서버(functions/src/stages.ts)와 같은 값 */
    @Test
    fun `rewards and turn times match the server`() {
        assertEquals(listOf(20, 30, 40, 60, 100), Stages.all.map { it.coins })
        assertEquals(listOf(1, 1, 1, 2, 3), Stages.all.map { it.potions })
        assertEquals(listOf(0, 0, 1, 0, 1), Stages.all.map { it.wraps })
        assertEquals(listOf(30, 25, 20, 12, 15), Stages.all.map { it.turnSec })
    }
}
