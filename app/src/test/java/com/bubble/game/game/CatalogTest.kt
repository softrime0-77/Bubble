package com.bubble.game.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    @Test
    fun ranksFollowScoreBands() {
        val cases = mapOf(
            0 to Rank.DIRT, 1000 to Rank.DIRT, 1001 to Rank.COPPER, 1400 to Rank.COPPER,
            1401 to Rank.SILVER, 2000 to Rank.SILVER, 2001 to Rank.GOLD, 4000 to Rank.GOLD,
            4001 to Rank.RUBY, 7000 to Rank.RUBY, 7001 to Rank.SAPPHIRE, 10000 to Rank.SAPPHIRE,
            10001 to Rank.DIAMOND, 50000 to Rank.DIAMOND, 50001 to Rank.PINK_DIAMOND, 999999 to Rank.PINK_DIAMOND,
        )
        cases.forEach { (score, rank) -> assertEquals("score $score", rank, Rank.of(score)) }
    }

    @Test
    fun rankBonusMatchesServer() {
        assertEquals(listOf(0, 5, 10, 15, 20, 25, 30, 40), Rank.entries.map { it.bonusPercent })
        assertEquals(0, Rank.DIRT.bonusFor(30))
        assertEquals(2, Rank.COPPER.bonusFor(30))
        assertEquals(3, Rank.SILVER.bonusFor(30))
        assertEquals(5, Rank.GOLD.bonusFor(30))
        assertEquals(6, Rank.RUBY.bonusFor(30))
        assertEquals(8, Rank.SAPPHIRE.bonusFor(30))
        assertEquals(9, Rank.DIAMOND.bonusFor(30))
        assertEquals(12, Rank.PINK_DIAMOND.bonusFor(30))
        assertEquals(0, Rank.DIAMOND.bonusFor(-15))
    }

    @Test
    fun tiersSplitDiamondAndPinkDiamond() {
        val cases = mapOf(
            10000 to "SAPPHIRE 0", 10001 to "DIAMOND 1", 20000 to "DIAMOND 1", 20001 to "DIAMOND 2",
            35000 to "DIAMOND 2", 35001 to "DIAMOND 3", 50000 to "DIAMOND 3", 50001 to "PINK_DIAMOND 1",
            70000 to "PINK_DIAMOND 1", 70001 to "PINK_DIAMOND 2", 100000 to "PINK_DIAMOND 2", 100001 to "PINK_DIAMOND 3",
        )
        cases.forEach { (score, want) -> Tier.of(score).let { assertEquals("score $score", want, "${it.rank} ${it.step}") } }
        // 서버 RANKS와 같은 보너스: 기본 30점에 다이아 39·40·41, 핑크다이아 42·43·44
        assertEquals(listOf(0, 5, 10, 15, 20, 25, 30, 33, 36, 40, 43, 46), Tier.ALL.map { it.bonusPercent })
        assertEquals(listOf(9, 10, 11, 12, 13, 14), Tier.ALL.drop(6).map { it.bonusFor(30) })
        // 계급(Rank)도 단계와 맞음
        Tier.ALL.forEach { assertEquals(it.rank, Rank.of(it.minScore.coerceAtLeast(0))) }
    }

    @Test
    fun animalsMatchServerCatalog() {
        val paid = Animal.entries.filter { it.consumable }
        assertEquals(listOf(20, 40, 70), paid.map { it.price })
        // 묶음 할인 (서버 BUNDLES와 같게)
        assertEquals(listOf(1 to 50, 3 to 135, 5 to 200, 10 to 350), Shop.bundles("POTION"))
        // 🫧 뽁뽁이: 70점, 부활물약과 같은 할인율
        assertEquals(70, Shop.WRAP_PRICE)
        assertEquals(listOf(1 to 70, 3 to 189, 5 to 280, 10 to 490), Shop.bundles("WRAP"))
        assertEquals(listOf(1 to 70, 3 to 180), Shop.bundles("GIRAFFE"))
        assertEquals(paid.map { it.price }, paid.map { Shop.bundles(it.name).first().second })
        assertEquals(listOf(15, 12, 8), paid.map { it.opponentTurnSec })
        // 무료 햄스터: 효과 없음 (상대 턴 시간 그대로)
        assertEquals(listOf(Animal.HAMSTER), Animal.entries.filter { it.free })
        // 유료 스킨 가격 (서버 COSMETIC_SKINS와 같게)
        assertEquals(listOf(300, 300, 300, 500, 200, 1000, 400, 400, 500, 700, 600, 1000, 2000, 1000, 2000, 2000, 1500, 1500, 3000, 3000, 2000, 1000, 2000, 2000, 1000, 1500, 2000, 3000), Animal.entries.filter { it.cosmetic }.map { it.price })
        assertEquals(listOf(Animal.UNICORN), Animal.entries.filter { it.rankOnly })
        assertEquals(10_001, Animal.UNICORN.rankMin)
        assertEquals(listOf(Animal.LUCKY_CAT), Animal.entries.filter { it.lucky })
        assertEquals(Shop.DEFAULT_TURN_SEC, Animal.HAMSTER.opponentTurnSec)
        assertEquals(Animal.DOG, Animal.of("DOG"))
        assertEquals(null, Animal.of(null))
    }

    @Test
    fun limitedSaleByLocalDate() {
        // 사용자 폰 시간대의 현지 날짜로 판매 (functions/src/catalog.ts LIMITED_SALES와 같은 날짜)
        val seoul = java.util.TimeZone.getTimeZone("Asia/Seoul")
        val la = java.util.TimeZone.getTimeZone("America/Los_Angeles")
        val at = { tz: java.util.TimeZone, y: Int, m: Int, d: Int, h: Int, mi: Int -> Shop.midnight(y, m, d, tz) + (h * 60 + mi) * 60_000L }
        assertEquals(1_796_050_800_000L, Shop.kst(2026, 12, 1)) // 2026-11-30T15:00Z
        assertTrue(Animal.SANTA.onSale(at(seoul, 2026, 12, 31, 23, 59), seoul))
        assertFalse(Animal.SANTA.onSale(at(seoul, 2027, 1, 1, 0, 0), seoul))
        // 한국이 1월 1일 아침이어도 로스앤젤레스는 아직 12월 31일 → 판매 중
        val koreaNewYearMorning = at(seoul, 2027, 1, 1, 9, 0)
        assertTrue(Animal.SANTA.onSale(koreaNewYearMorning, la))
        assertFalse(Animal.NEW_YEAR.onSale(koreaNewYearMorning, la))
        assertTrue(Animal.NEW_YEAR.onSale(koreaNewYearMorning, seoul))
        assertTrue(Animal.NEW_YEAR.onSale(at(la, 2027, 2, 28, 23, 59), la))
        assertFalse(Animal.NEW_YEAR.onSale(at(la, 2027, 3, 1, 0, 0), la))
        assertTrue(Animal.PANDA.onSale(0L))
        assertEquals(listOf(Animal.SANTA, Animal.NEW_YEAR), Animal.entries.filter { it.limited })
    }
}
