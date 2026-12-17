package com.bubble.game.game

import com.bubble.game.i18n.Lang

/**
 * 계급. 흙(~1000) · 구리(1001~) · 은(1401~) · 금(2001~) · 루비(4001~) · 사파이어(7001~) · 다이아(10001~) · 핑크다이아(50001~).
 * 다이아·핑크다이아의 단계(I·II·III)와 단계별 보너스는 [Tier]. 값은 functions/src/catalog.ts의 RANKS와 같아야 합니다.
 * [sparkle]이 클수록 배지의 반짝임 효과가 화려해집니다.
 * [bonusPercent]: 이겨서 얻는 점수에 추가로 붙는 비율 (다이아·핑크다이아는 I단계 값, 단계별 값은 [Tier]).
 */
enum class Rank(
    private val ko: String,
    private val en: String,
    val emoji: String,
    val minScore: Int,
    val sparkle: Int,
    val bonusPercent: Int,
) {
    DIRT("흙", "Dirt", "🟫", Int.MIN_VALUE, 0, 0),
    COPPER("구리", "Copper", "🟠", 1001, 1, 5),
    SILVER("은", "Silver", "⚪", 1401, 2, 10),
    GOLD("금", "Gold", "🟡", 2001, 3, 15),
    RUBY("루비", "Ruby", "🔴", 4001, 4, 20),
    SAPPHIRE("사파이어", "Sapphire", "🔷", 7001, 5, 25),
    DIAMOND("다이아", "Diamond", "💎", 10001, 6, 30),
    // 최고 계급: 분홍빛으로 흐르는 배지 + 하트 반짝이 + 궤도를 도는 별빛 + 빛 고리 (가장 화려함)
    PINK_DIAMOND("핑크다이아", "Pink Diamond", "🌸", 50001, 7, 40);

    /** 순서: zh, hi, es, fr, ar, de, pt, ru, ja */
    private val others: List<String>
        get() = when (this) {
            DIRT -> listOf("泥土", "मिट्टी", "Tierra", "Terre", "تراب", "Erde", "Terra", "Земля", "土", "ดิน", "Đất", "Tanah", "泥土")
            COPPER -> listOf("铜", "कॉपर", "Cobre", "Cuivre", "نحاس", "Kupfer", "Cobre", "Медь", "銅", "ทองแดง", "Đồng", "Tembaga", "銅")
            SILVER -> listOf("银", "सिल्वर", "Plata", "Argent", "فضة", "Silber", "Prata", "Серебро", "銀", "เงิน", "Bạc", "Perak", "銀")
            GOLD -> listOf("金", "गोल्ड", "Oro", "Or", "ذهب", "Gold", "Ouro", "Золото", "金", "ทอง", "Vàng", "Emas", "金")
            RUBY -> listOf("红宝石", "रूबी", "Rubí", "Rubis", "ياقوت أحمر", "Rubin", "Rubi", "Рубин", "ルビー", "ทับทิม", "Hồng ngọc", "Rubi", "紅寶石")
            SAPPHIRE -> listOf("蓝宝石", "नीलम", "Zafiro", "Saphir", "ياقوت أزرق", "Saphir", "Safira", "Сапфир", "サファイア", "ไพลิน", "Lam ngọc", "Safir", "藍寶石")
            DIAMOND -> listOf("钻石", "डायमंड", "Diamante", "Diamant", "ماس", "Diamant", "Diamante", "Алмаз", "ダイヤ", "เพชร", "Kim cương", "Berlian", "鑽石")
            PINK_DIAMOND -> listOf("粉钻", "पिंक डायमंड", "Diamante rosa", "Diamant rose", "ماس وردي", "Pinker Diamant", "Diamante rosa", "Розовый алмаз", "ピンクダイヤ", "เพชรชมพู", "Kim cương hồng", "Berlian Pink", "粉鑽")
        }

    val label: String get() = Lang.pick(listOf(ko, en) + others)

    /** 이겨서 얻는 점수 [base]에 붙는 보너스 (반올림). functions/src/catalog.ts의 rankBonus와 같게. */
    fun bonusFor(base: Int): Int = if (base > 0) Math.round(base * bonusPercent / 100.0).toInt() else 0

    companion object {
        fun of(score: Int): Rank = entries.last { score >= it.minScore }
    }
}

/**
 * 계급 단계. 다이아·핑크다이아는 I·II·III으로 나뉘고 단계마다 보너스가 조금씩 올라갑니다.
 * 나머지 계급은 단계 없음([step] 0). 배지 모양·반짝임은 [rank]를 따릅니다.
 * 값은 functions/src/catalog.ts의 RANKS와 같아야 합니다.
 */
data class Tier(val rank: Rank, val step: Int, val minScore: Int, val bonusPercent: Int) {
    /** 단계만큼 아이콘을 늘어놓음: 💎 · 💎💎 · 💎💎💎 */
    val emoji: String get() = rank.emoji.repeat(maxOf(step, 1))
    val sparkle: Int get() = rank.sparkle
    /** 다이아 · 더블다이아 · 트리플다이아 / 핑크다이아 · 더블핑크다이아 · 트리플핑크다이아 (단계 없는 계급은 이름만) */
    val label: String get() = if (step <= 1) rank.label else Lang.pick(NAMES.getValue(rank to step))
    /** 낮은 계급부터 0, 1, 2… (승급·강등 비교용) */
    val index: Int get() = ALL.indexOf(this)

    /** 이겨서 얻는 점수 [base]에 붙는 보너스 (반올림). functions/src/catalog.ts의 rankBonus와 같게. */
    fun bonusFor(base: Int): Int = if (base > 0) Math.round(base * bonusPercent / 100.0).toInt() else 0

    companion object {
        /** 순서: ko, en, zh, hi, es, fr, ar, de, pt, ru, ja, th, vi, id, tw */
        private val NAMES: Map<Pair<Rank, Int>, List<String>> = mapOf(
            (Rank.DIAMOND to 2) to listOf("더블다이아", "Double Diamond", "双钻", "डबल डायमंड", "Diamante doble", "Double diamant", "ماس مزدوج", "Doppeldiamant", "Diamante duplo", "Двойной алмаз", "ダブルダイヤ", "เพชรคู่", "Kim cương đôi", "Berlian Ganda", "雙鑽"),
            (Rank.DIAMOND to 3) to listOf("트리플다이아", "Triple Diamond", "三钻", "ट्रिपल डायमंड", "Diamante triple", "Triple diamant", "ماس ثلاثي", "Dreifachdiamant", "Diamante triplo", "Тройной алмаз", "トリプルダイヤ", "เพชรสามดวง", "Kim cương ba", "Berlian Tripel", "三鑽"),
            (Rank.PINK_DIAMOND to 2) to listOf("더블핑크다이아", "Double Pink Diamond", "双粉钻", "डबल पिंक डायमंड", "Diamante rosa doble", "Double diamant rose", "ماس وردي مزدوج", "Pinker Doppeldiamant", "Diamante rosa duplo", "Двойной розовый алмаз", "ダブルピンクダイヤ", "เพชรชมพูคู่", "Kim cương hồng đôi", "Berlian Pink Ganda", "雙粉鑽"),
            (Rank.PINK_DIAMOND to 3) to listOf("트리플핑크다이아", "Triple Pink Diamond", "三粉钻", "ट्रिपल पिंक डायमंड", "Diamante rosa triple", "Triple diamant rose", "ماس وردي ثلاثي", "Pinker Dreifachdiamant", "Diamante rosa triplo", "Тройной розовый алмаз", "トリプルピンクダイヤ", "เพชรชมพูสามดวง", "Kim cương hồng ba", "Berlian Pink Tripel", "三粉鑽"),
        )
        val ALL: List<Tier> = listOf(
            Tier(Rank.DIRT, 0, Rank.DIRT.minScore, 0),
            Tier(Rank.COPPER, 0, 1001, 5),
            Tier(Rank.SILVER, 0, 1401, 10),
            Tier(Rank.GOLD, 0, 2001, 15),
            Tier(Rank.RUBY, 0, 4001, 20),
            Tier(Rank.SAPPHIRE, 0, 7001, 25),
            Tier(Rank.DIAMOND, 1, 10001, 30),
            Tier(Rank.DIAMOND, 2, 20001, 33),
            Tier(Rank.DIAMOND, 3, 35001, 36),
            Tier(Rank.PINK_DIAMOND, 1, 50001, 40),
            Tier(Rank.PINK_DIAMOND, 2, 70001, 43),
            Tier(Rank.PINK_DIAMOND, 3, 100001, 46),
        )

        fun of(score: Int): Tier = ALL.last { score >= it.minScore }
    }
}

/**
 * 상점에서 파는 동물 캐릭터 (소모품). 장착한 채 랜덤 매칭이 잡히면 1개를 쓰고,
 * 그 판에 내 캐릭터가 바뀌고 상대의 턴 제한 시간이 줄어듭니다.
 * 값은 functions/src/catalog.ts와 같아야 합니다.
 */
enum class Animal(
    private val ko: String,
    private val en: String,
    val price: Int,
    val opponentTurnSec: Int,
    /** 유료 스킨: 한 번 사면 계속 쓰고, 모습만 바뀜 (효과 없음) */
    val cosmetic: Boolean = false,
) {
    DOG("작은 시계 햄스터", "Small Time Hamster", 20, 15),
    SHEEP("중간 시계 햄스터", "Medium Time Hamster", 40, 12),
    GIRAFFE("큰 시계 햄스터", "Big Time Hamster", 70, 8),
    /** 무료 캐릭터: 모습만 햄스터로 바뀌고 효과 없음, 소모되지 않음 */
    HAMSTER("햄스터", "Hamster", 0, Shop.DEFAULT_TURN_SEC),
    // 유료 스킨 (functions/src/catalog.ts COSMETIC_SKINS와 같은 가격)
    PINK_CAT("핑크 햄스터", "Pink Hamster", 300, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    BLACK_CAT("까망 햄스터", "Black Hamster", 300, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    SNOW_HAMSTER("눈송이 햄스터", "Snow Hamster", 300, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    GOLD_HAMSTER("황금 햄스터", "Golden Hamster", 500, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🐱 배신냥: 고양이 왕국을 배신하고 햄스터 독립을 돕는 고양이 (무지개 스카프 · 햄스터 배지, 효과 없음) */
    TRAITOR_CAT("배신냥", "Traitor Cat", 200, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 💰 복냥이: 한 번 사면 계속. 공격할 때마다 50% 확률로 상점 포인트 +1 (하루 최대 30) */
    LUCKY_CAT("복햄이", "Lucky Hamster", 1000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 💧 물햄스터: 분할할 때 물보라가 촤악 */
    OCTOPUS("물햄스터", "Water Hamster", 400, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🐧 펭귄: 공격할 때 얼음 썰매 */
    PENGUIN("펭귄", "Penguin", 400, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🐼 출석 판다: 장착하고 출석하면 💰 +10 */
    PANDA("출석 햄스터", "Check-in Hamster", 500, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🐉 아기 용: 상대 방울을 터뜨리면 💰 +2 (하루 최대 10) */
    DRAGON("불꽃 햄스터", "Fire Hamster", 700, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🐰 연승 토끼: 연승할수록 리본이 늘어남 (최대 5) */
    RABBIT("연승 햄스터", "Streak Hamster", 600, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🛡️ 기사 햄스터: 하루 첫 패배(랜덤 매칭·점수 걸린 친구 대전)는 점수가 안 깎임 */
    KNIGHT("기사 햄스터", "Knight Hamster", 1000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🎭 변신 햄스터: 판마다 가진 캐릭터 중 하나로 랜덤 변신 (그 캐릭터의 대전 효과도 같이) */
    MORPH("변신 햄스터", "Morph Hamster", 2000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 📦 보물 햄스터: 랜덤 매칭에서 이기면 20% 확률로 보물상자 (💰 5~30 또는 💖 1개, 하루 2번) */
    TREASURE("보물 햄스터", "Treasure Hamster", 1000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🔮 예언 햄스터: AI 대전에서 한 판 1번 추천 수 힌트 (쓴 판은 이겨도 점수 절반) */
    ORACLE("예언 햄스터", "Oracle Hamster", 2000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 👯 쌍둥이 햄스터: 가진 캐릭터 2개를 골라 그 효과를 같이 씀 */
    TWIN("쌍둥이 햄스터", "Twin Hamsters", 2000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🎅 산타 햄스터 (기간 한정 ~12/31): 이기면 산타의 선물 💰 (하루 첫 승리 +40, 그다음 +5, 하루 최대 80) */
    SANTA("산타 햄스터", "Santa Hamster", 1500, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🧧 신년 햄스터 (기간 한정 1/1~2/28): 장착하고 출석하면 세뱃돈 💰 20~100 */
    NEW_YEAR("신년 햄스터", "New Year Hamster", 1500, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 👑 왕관 햄스터: 랜덤 매칭·점수 걸린 친구 대전을 이기면 왕의 하사금 (하루 첫 승리 💰 +30, 그다음 +3, 하루 최대 60) */
    CROWN("왕관 햄스터", "Crown Hamster", 3000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🌌 우주 햄스터: 이기면 ⭐ 별 조각 (랜덤 매칭 2 · 점수 걸린 친구 대전 1), 10개면 💖 1개 (하루 최대 3개) */
    SPACE("우주 햄스터", "Space Hamster", 3000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🏴‍☠️ 해적 햄스터: 랜덤 매칭을 이기면 약탈 💰 +5 (상대가 👑 왕관이면 +10), 하루 최대 40 */
    PIRATE("해적 햄스터", "Pirate Hamster", 2000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🍼 길냥이: 랜덤 매칭·점수 걸린 친구 대전에서 지면 동냥 💰 +5 (하루 최대 20, 기권은 빼고) */
    STRAY_CAT("길냥이", "Stray Cat", 1000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🥷 닌자냥: 3초 안에 두면 번개 손 💰 +1 (하루 최대 20, AI 대전 빼고) · 상대 화면에 내 시간이 연막으로 가려짐 (마지막 5초는 보임) */
    NINJA_CAT("닌자냥", "Ninja Cat", 2000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🕶️ 스파이냥: 랜덤 매칭을 이기면 진 상대의 캐릭터 효과를 훔쳐 다음 한 판 같이 씀 */
    SPY_CAT("스파이냥", "Spy Cat", 2000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🧶 털실냥: 분할(✂️)할 때마다 💰 +2 (하루 최대 20) */
    YARN_CAT("털실냥", "Yarn Cat", 1000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 📦 상자냥: 내 🫧 뽁뽁이가 막았을 때 50% 확률로 뽁뽁이를 다시 챙김 (하루 최대 2번) */
    BOX_CAT("상자냥", "Box Cat", 1500, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🌙 밤냥이: 밤(폰 시간 21시~새벽 3시)에 랜덤 매칭을 이기면 💰 +8 (하루 최대 40) */
    NIGHT_CAT("밤냥이", "Night Cat", 2000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🐈‍⬛ 아홉목숨냥: 매달 1일 목숨 9개, 부활할 때 💖 부활물약 대신 목숨을 먼저 씀 */
    NINE_CAT("아홉목숨냥", "Nine-Lives Cat", 3000, Shop.DEFAULT_TURN_SEC, cosmetic = true),
    /** 🦄 유니콘: 팔지 않음. 다이아 계급 이상이면 장착 */
    UNICORN("유니콘 햄스터", "Unicorn Hamster", 0, Shop.DEFAULT_TURN_SEC),
    ;

    /** 🐧 판매 중단 (상점·음악 목록에서 숨김, 서버도 안 팖) */
    val retired: Boolean get() = this == PENGUIN

    /**
     * ⏳ 기간 한정 판매 날짜 (년, 월, 일): 사용자 **현지 날짜**로 시작일 0시부터 끝나는 날 0시 직전까지.
     * 기간이 지나도 산 사람은 계속 씀. functions/src/catalog.ts LIMITED_SALES와 같은 날짜.
     */
    private val saleDates: Pair<Triple<Int, Int, Int>, Triple<Int, Int, Int>>? get() = when (this) {
        SANTA -> Triple(2026, 12, 1) to Triple(2027, 1, 1)
        NEW_YEAR -> Triple(2027, 1, 1) to Triple(2027, 3, 1)
        else -> null
    }
    val limited: Boolean get() = saleDates != null

    /** 판매 시작·끝 (밀리초): [tz] 시간대(기본은 폰 시간대)의 0시 */
    fun saleFrom(tz: java.util.TimeZone = java.util.TimeZone.getDefault()): Long? =
        saleDates?.first?.let { (y, m, d) -> Shop.midnight(y, m, d, tz) }
    fun saleUntil(tz: java.util.TimeZone = java.util.TimeZone.getDefault()): Long? =
        saleDates?.second?.let { (y, m, d) -> Shop.midnight(y, m, d, tz) }

    /** 지금([now]) 살 수 있는지 (기간 한정이 아니면 늘 true). 서버는 어느 시간대든 판매 중이면 허용 */
    fun onSale(now: Long, tz: java.util.TimeZone = java.util.TimeZone.getDefault()): Boolean {
        val from = saleFrom(tz) ?: return true
        return now >= from && now < saleUntil(tz)!!
    }

    /** 효과가 있는 영구 캐릭터 (복냥이) */
    val lucky: Boolean get() = this == LUCKY_CAT

    /** 그릴 때 고양이 모양인지 (상점 미리보기용). 세계관상 내 캐릭터는 모두 햄스터 */
    val looksLikeCat: Boolean get() = this == TRAITOR_CAT || this == STRAY_CAT || this == NINJA_CAT || this == SPY_CAT ||
        this == YARN_CAT || this == BOX_CAT || this == NIGHT_CAT || this == NINE_CAT

    /** 소모품 동물 (랜덤 매칭 1판에 1개, 상대 턴을 줄임) */
    val consumable: Boolean get() = !free && !cosmetic && !rankOnly

    /** 계급 캐릭터 (팔지 않음): 🦄 유니콘은 다이아(10001점) 이상이면 무료로 장착 */
    val rankOnly: Boolean get() = this == UNICORN
    val rankMin: Int get() = if (this == UNICORN) 10_001 else 0

    /** 무료 캐릭터 (사지 않고 바로 장착, 효과 없음) */
    val free: Boolean get() = price == 0 && !rankOnly

    /** 순서: zh, hi, es, fr, ar, de, pt, ru, ja */
    private val others: List<String>
        get() = when (this) {
            SHEEP -> listOf("中时间仓鼠", "मध्यम टाइम हैम्स्टर", "Hámster del tiempo mediano", "Hamster du temps moyen", "هامستر الوقت المتوسط", "Mittlerer Zeithamster", "Hamster do tempo médio", "Средний хомяк времени", "ちゅうくらいのとけいハムスター", "แฮมสเตอร์นาฬิกากลาง", "Hamster đồng hồ vừa", "Hamster Waktu Sedang", "中時間倉鼠")
            DOG -> listOf("小时间仓鼠", "छोटा टाइम हैम्स्टर", "Hámster del tiempo pequeño", "Petit hamster du temps", "هامستر الوقت الصغير", "Kleiner Zeithamster", "Hamster do tempo pequeno", "Маленький хомяк времени", "ちいさなとけいハムスター", "แฮมสเตอร์นาฬิกาเล็ก", "Hamster đồng hồ nhỏ", "Hamster Waktu Kecil", "小時間倉鼠")
            GIRAFFE -> listOf("大时间仓鼠", "बड़ा टाइम हैम्स्टर", "Hámster del tiempo grande", "Grand hamster du temps", "هامستر الوقت الكبير", "Großer Zeithamster", "Hamster do tempo grande", "Большой хомяк времени", "おおきなとけいハムスター", "แฮมสเตอร์นาฬิกาใหญ่", "Hamster đồng hồ lớn", "Hamster Waktu Besar", "大時間倉鼠")
            HAMSTER -> listOf("仓鼠", "हैम्स्टर", "Hámster", "Hamster", "هامستر", "Hamster", "Hamster", "Хомяк", "ハムスター", "แฮมสเตอร์", "Hamster", "Hamster", "倉鼠")
            PINK_CAT -> listOf("粉红仓鼠", "गुलाबी हैम्स्टर", "Hámster rosa", "Hamster rose", "هامستر وردي", "Pinker Hamster", "Hamster rosa", "Розовый хомяк", "ピンクハムスター", "แฮมสเตอร์ชมพู", "Hamster hồng", "Hamster Pink", "粉紅倉鼠")
            BLACK_CAT -> listOf("小黑仓鼠", "काला हैम्स्टर", "Hámster negro", "Hamster noir", "هامستر أسود", "Schwarzer Hamster", "Hamster preto", "Чёрный хомяк", "くろハムスター", "แฮมสเตอร์ดำ", "Hamster đen", "Hamster Hitam", "小黑倉鼠")
            SNOW_HAMSTER -> listOf("雪花仓鼠", "स्नो हैम्स्टर", "Hámster nieve", "Hamster neige", "هامستر الثلج", "Schneehamster", "Hamster neve", "Снежный хомяк", "ゆきハムスター", "แฮมสเตอร์หิมะ", "Hamster tuyết", "Hamster Salju", "雪花倉鼠")
            TRAITOR_CAT -> listOf("叛逃猫", "बागी बिल्ली", "Gato traidor", "Chat traître", "القط الخائن", "Verräterkatze", "Gato traidor", "Кот-предатель", "うらぎりネコ", "แมวทรยศ", "Mèo phản bội", "Kucing pembelot", "叛逃貓")
            GOLD_HAMSTER -> listOf("黄金仓鼠", "गोल्डन हैम्स्टर", "Hámster dorado", "Hamster doré", "هامستر ذهبي", "Goldhamster", "Hamster dourado", "Золотой хомяк", "きんハムスター", "แฮมสเตอร์ทองคำ", "Hamster vàng", "Hamster Emas", "黃金倉鼠")
            LUCKY_CAT -> listOf("招财仓鼠", "लकी हैम्स्टर", "Hámster de la suerte", "Hamster porte-bonheur", "هامستر الحظ", "Glückshamster", "Hamster da sorte", "Хомяк удачи", "まねきハムスター", "แฮมสเตอร์นำโชค", "Hamster may mắn", "Hamster Hoki", "招財倉鼠")
            OCTOPUS -> listOf("水仓鼠", "पानी हैम्स्टर", "Hámster de agua", "Hamster d’eau", "هامستر الماء", "Wasserhamster", "Hamster d’água", "Водяной хомяк", "みずハムスター", "แฮมสเตอร์น้ำ", "Hamster nước", "Hamster Air", "水倉鼠")
            PENGUIN -> listOf("企鹅", "पेंगुइन", "Pingüino", "Pingouin", "بطريق", "Pinguin", "Pinguim", "Пингвин", "ペンギン", "เพนกวิน", "Chim cánh cụt", "Penguin", "企鵝")
            PANDA -> listOf("签到仓鼠", "हाज़िरी हैम्स्टर", "Hámster asistente", "Hamster de présence", "هامستر الحضور", "Check-in-Hamster", "Hamster da presença", "Хомяк-отметка", "しゅっせきハムスター", "แฮมสเตอร์เช็กอิน", "Hamster điểm danh", "Hamster Absen", "簽到倉鼠")
            DRAGON -> listOf("火焰仓鼠", "आग हैम्स्टर", "Hámster de fuego", "Hamster de feu", "هامستر النار", "Feuerhamster", "Hamster de fogo", "Огненный хомяк", "ほのおハムスター", "แฮมสเตอร์ไฟ", "Hamster lửa", "Hamster Api", "火焰倉鼠")
            RABBIT -> listOf("连胜仓鼠", "जीत हैम्स्टर", "Hámster racha", "Hamster série", "هامستر الانتصارات", "Siegeshamster", "Hamster da sequência", "Хомяк-серия", "れんしょうハムスター", "แฮมสเตอร์ชนะรวด", "Hamster chuỗi thắng", "Hamster Beruntun", "連勝倉鼠")
            KNIGHT -> listOf("骑士仓鼠", "नाइट हैम्स्टर", "Hámster caballero", "Hamster chevalier", "هامستر الفارس", "Ritterhamster", "Hamster cavaleiro", "Хомяк-рыцарь", "きしハムスター", "แฮมสเตอร์อัศวิน", "Hamster hiệp sĩ", "Hamster Ksatria", "騎士倉鼠")
            MORPH -> listOf("变身仓鼠", "रूप बदलू हैम्स्टर", "Hámster cambiaformas", "Hamster métamorphe", "هامستر المتحوّل", "Verwandlungshamster", "Hamster transformista", "Хомяк-оборотень", "へんしんハムスター", "แฮมสเตอร์แปลงร่าง", "Hamster biến hình", "Hamster Berubah", "變身倉鼠")
            TREASURE -> listOf("宝藏仓鼠", "खज़ाना हैम्स्टर", "Hámster del tesoro", "Hamster au trésor", "هامستر الكنز", "Schatzhamster", "Hamster do tesouro", "Хомяк-кладоискатель", "たからハムスター", "แฮมสเตอร์สมบัติ", "Hamster kho báu", "Hamster Harta", "寶藏倉鼠")
            ORACLE -> listOf("预言仓鼠", "भविष्यवक्ता हैम्स्टर", "Hámster oráculo", "Hamster oracle", "هامستر العرّاف", "Orakelhamster", "Hamster oráculo", "Хомяк-провидец", "よげんハムスター", "แฮมสเตอร์พยากรณ์", "Hamster tiên tri", "Hamster Peramal", "預言倉鼠")
            TWIN -> listOf("双胞胎仓鼠", "जुड़वाँ हैम्स्टर", "Hámsteres gemelos", "Hamsters jumeaux", "الهامستر التوأم", "Zwillingshamster", "Hamsters gêmeos", "Хомяки-близнецы", "ふたごハムスター", "แฮมสเตอร์ฝาแฝด", "Hamster sinh đôi", "Hamster Kembar", "雙胞胎倉鼠")
            SANTA -> listOf("圣诞老人仓鼠", "सांता हैम्स्टर", "Hámster Santa", "Hamster Père Noël", "هامستر سانتا", "Weihnachtshamster", "Hamster Papai Noel", "Хомяк-Санта", "サンタハムスター", "แฮมสเตอร์ซานต้า", "Hamster ông già Noel", "Hamster Sinterklas", "聖誕老人倉鼠")
            NEW_YEAR -> listOf("新年仓鼠", "नववर्ष हैम्स्टर", "Hámster de Año Nuevo", "Hamster du Nouvel An", "هامستر رأس السنة", "Neujahrshamster", "Hamster de Ano Novo", "Новогодний хомяк", "おしょうがつハムスター", "แฮมสเตอร์ปีใหม่", "Hamster năm mới", "Hamster Tahun Baru", "新年倉鼠")
            CROWN -> listOf("王冠仓鼠", "क्राउन हैम्स्टर", "Hámster corona", "Hamster couronne", "هامستر التاج", "Kronenhamster", "Hamster coroa", "Хомяк в короне", "おうかんハムスター", "แฮมสเตอร์มงกุฎ", "Hamster vương miện", "Hamster mahkota", "王冠倉鼠")
            SPACE -> listOf("宇宙仓鼠", "अंतरिक्ष हैम्स्टर", "Hámster espacial", "Hamster de l’espace", "هامستر الفضاء", "Weltraumhamster", "Hamster espacial", "Космический хомяк", "うちゅうハムスター", "แฮมสเตอร์อวกาศ", "Hamster vũ trụ", "Hamster antariksa", "宇宙倉鼠")
            PIRATE -> listOf("海盗仓鼠", "समुद्री डाकू हैम्स्टर", "Hámster pirata", "Hamster pirate", "هامستر القرصان", "Piratenhamster", "Hamster pirata", "Хомяк-пират", "かいぞくハムスター", "แฮมสเตอร์โจรสลัด", "Hamster cướp biển", "Hamster bajak laut", "海盜倉鼠")
            STRAY_CAT -> listOf("流浪猫", "आवारा बिल्ली", "Gato callejero", "Chat errant", "القط الشارد", "Streunerkatze", "Gato de rua", "Бродячий кот", "のらネコ", "แมวจร", "Mèo hoang", "Kucing jalanan", "流浪貓")
            NINJA_CAT -> listOf("忍者猫", "निंजा बिल्ली", "Gato ninja", "Chat ninja", "القط النينجا", "Ninjakatze", "Gato ninja", "Кот-ниндзя", "にんじゃネコ", "แมวนินจา", "Mèo ninja", "Kucing ninja", "忍者貓")
            SPY_CAT -> listOf("间谍猫", "जासूस बिल्ली", "Gato espía", "Chat espion", "القط الجاسوس", "Spionkatze", "Gato espião", "Кот-шпион", "スパイネコ", "แมวสายลับ", "Mèo điệp viên", "Kucing mata-mata", "間諜貓")
            YARN_CAT -> listOf("毛线猫", "ऊन बिल्ली", "Gata ovillo", "Chat pelote", "قطة الصوف", "Wollkatze", "Gato novelo", "Кошка-клубок", "けいとネコ", "แมวไหมพรม", "Mèo len", "Kucing benang", "毛線貓")
            BOX_CAT -> listOf("箱子猫", "डिब्बा बिल्ली", "Gata caja", "Chat carton", "قطة الصندوق", "Kistenkatze", "Gato da caixa", "Коробочная кошка", "はこネコ", "แมวกล่อง", "Mèo hộp", "Kucing kardus", "箱子貓")
            NIGHT_CAT -> listOf("夜猫子", "रात की बिल्ली", "Gata nocturna", "Chat de nuit", "قطة الليل", "Nachtkatze", "Gato noturno", "Ночная кошка", "よるネコ", "แมวราตรี", "Mèo đêm", "Kucing malam", "夜貓子")
            NINE_CAT -> listOf("九命猫", "नौ जानों वाली बिल्ली", "Gata de nueve vidas", "Chat aux neuf vies", "قطة الأرواح التسع", "Neun-Leben-Katze", "Gato de nove vidas", "Кошка девяти жизней", "ここのついのちネコ", "แมวเก้าชีวิต", "Mèo chín mạng", "Kucing sembilan nyawa", "九命貓")
            UNICORN -> listOf("独角兽仓鼠", "यूनिकॉर्न हैम्स्टर", "Hámster unicornio", "Hamster licorne", "هامستر وحيد القرن", "Einhorn-Hamster", "Hamster unicórnio", "Хомяк-единорог", "ユニコーンハムスター", "แฮมสเตอร์ยูนิคอร์น", "Hamster kỳ lân", "Hamster Unicorn", "獨角獸倉鼠")
        }

    val label: String get() = Lang.pick(listOf(ko, en) + others)

    companion object {
        fun of(id: String?): Animal? = entries.firstOrNull { it.name == id }
    }
}

/**
 * 화면에 보이는 내 모습: ⏱ 시계 햄스터(소모품)는 모습을 바꾸지 않고
 * 게임 시작 때 알림으로만 보여줌 → 기본 햄스터로 그림.
 */
fun Animal?.shownSkin(): Animal? = this?.takeUnless { it.consumable }

object Shop {
    const val POTION_PRICE = 50

    /** 🫧 뽁뽁이: 장착해 두면 모든 대전에 1개 들고 감, 막았을 때만 1개 소모. functions/src/catalog.ts WRAP_PRICE와 같게 */
    const val WRAP_PRICE = 70
    const val MAX_WRAPS_PER_GAME = 1

    /** ✏️ 닉네임 변경권 (첫 변경은 무료). functions/src/catalog.ts RENAME_PRICE와 같게 */
    const val RENAME_PRICE = 100

    /** ×3 점수 부스터 (소모품). functions/src/catalog.ts의 BOOST_PRICE와 같게 */
    const val BOOST_PRICE = 100
    const val BOOST_MULTIPLIER = 3

    /** 💰 복냥이: 공격할 때 💰 +1 확률(%)과 하루 최대 (functions/src/catalog.ts LUCKY_*와 같게) */
    const val LUCKY_CHANCE_PCT = 50
    const val LUCKY_DAILY_MAX = 30

    /** 🐼 출석 판다 보너스, 🐉 아기 용 (터뜨릴 때 💰, 하루 최대), 🐰 리본 최대 (functions/src/catalog.ts와 같게) */
    /**
     * 묶음 할인 (개수 → 가격). functions/src/catalog.ts BUNDLES와 같게.
     * 부활물약·뽁뽁이·×3 부스터 1·3·5·10개, 동물 1·3개.
     */
    fun bundles(item: String): List<Pair<Int, Int>> = when (item) {
        "POTION" -> listOf(1 to 50, 3 to 135, 5 to 200, 10 to 350)
        // 🫧 뽁뽁이: 부활물약과 같은 할인율 (3개 10% · 5개 20% · 10개 30%)
        "WRAP" -> listOf(1 to 70, 3 to 189, 5 to 280, 10 to 490)
        // 🚀 ×3 점수 부스터: 같은 할인율
        "BOOST" -> listOf(1 to 100, 3 to 270, 5 to 400, 10 to 700)
        "SHEEP" -> listOf(1 to 40, 3 to 100)
        "DOG" -> listOf(1 to 20, 3 to 50)
        "GIRAFFE" -> listOf(1 to 70, 3 to 180)
        else -> emptyList()
    }

    const val PANDA_CHECKIN_BONUS = 10
    const val DRAGON_POP_COINS = 2
    const val DRAGON_DAILY_MAX = 10
    const val RABBIT_MAX_RIBBONS = 5
    /** 🐰 연승 보상: 3연승 💰5 · 5연승 💰15 · 6연승부터 💰2, 하루 최대 30 (functions/src/catalog.ts rabbitCoins와 같게) */
    const val RABBIT_3_COINS = 5
    const val RABBIT_5_COINS = 15
    const val RABBIT_MORE_COINS = 2
    const val RABBIT_DAILY_MAX = 30
    /** 🦄 유니콘 무지개 축복: 이길 때마다 💰3, 하루 최대 30 (functions/src/catalog.ts와 같게) */
    const val UNICORN_WIN_COINS = 3
    const val UNICORN_DAILY_MAX = 30
    /** 📦 보물 햄스터: 랜덤 매칭 승리 때 상자가 열릴 확률(%), 하루 최대 (functions/src/catalog.ts TREASURE_*와 같게) */
    const val TREASURE_CHANCE_PCT = 20
    const val TREASURE_DAILY_MAX = 2
    /** 🎅 산타의 선물: 하루 첫 승리 💰, 그다음 승리마다 💰, 하루 최대 (functions/src/catalog.ts SANTA_*와 같게) */
    const val SANTA_FIRST_WIN_COINS = 40
    const val SANTA_WIN_COINS = 5
    const val SANTA_DAILY_MAX = 80
    /** 👑 왕의 하사금: 하루 첫 승리 💰, 그다음 승리마다 💰, 하루 최대 (functions/src/catalog.ts CROWN_*와 같게) */
    const val CROWN_FIRST_WIN_COINS = 30
    const val CROWN_WIN_COINS = 3
    const val CROWN_DAILY_MAX = 60
    /** 🌌 별 조각: 랜덤 매칭·친구 대전 승리 때 ⭐, ⭐ 몇 개면 💖 1개, 하루 최대 💖 (functions/src/catalog.ts SPACE_*와 같게) */
    const val SPACE_STARS_RANDOM = 2
    const val SPACE_STARS_FRIEND = 1
    const val SPACE_STARS_PER_POTION = 10
    const val SPACE_DAILY_POTIONS = 3
    /** 🏴‍☠️ 약탈: 랜덤 매칭 승리 💰, 상대가 👑 왕관이면 💰, 하루 최대 (functions/src/catalog.ts PIRATE_*와 같게) */
    const val PIRATE_WIN_COINS = 5
    const val PIRATE_BIG_COINS = 10
    const val PIRATE_DAILY_MAX = 40
    /** 🗺️ 보물지도: 몇 연승마다, 💰, 하루 몇 번 (functions/src/catalog.ts PIRATE_MAP_*와 같게) */
    const val PIRATE_MAP_STREAK = 3
    const val PIRATE_MAP_COINS = 20
    const val PIRATE_MAP_DAILY = 2
    /** 🍼 길냥이 동냥: 질 때 💰, 하루 최대 (functions/src/catalog.ts STRAY_*와 같게) */
    const val STRAY_LOSS_COINS = 5
    const val STRAY_DAILY_MAX = 20
    /** 🥷 닌자냥 번개 손: 몇 초 안에 두면 💰 +1, 하루 최대 · 연막이 걷히는 마지막 초 (functions/src/catalog.ts NINJA_*와 같게) */
    const val NINJA_QUICK_SEC = 3
    const val NINJA_DAILY_MAX = 20
    const val NINJA_REVEAL_SEC = 5
    /** 🧶 털실냥 · 📦 상자냥 · 🌙 밤냥이 · 🐈‍⬛ 아홉목숨냥 (functions/src/catalog.ts YARN_* · BOX_* · NIGHT_* · NINE_*와 같게) */
    const val YARN_SPLIT_COINS = 2
    const val YARN_DAILY_MAX = 20
    const val BOX_SAVE_PCT = 50
    const val BOX_DAILY_MAX = 2
    const val NIGHT_WIN_COINS = 8
    const val NIGHT_DAILY_MAX = 40
    const val NIGHT_FROM = 21
    const val NIGHT_UNTIL = 3
    const val NINE_LIVES = 9
    /** 🧧 세뱃돈 범위와 대박(100)이 나올 확률(%) (functions/src/catalog.ts NEW_YEAR_TABLE과 같게) */
    const val NEW_YEAR_MIN = 20
    const val NEW_YEAR_MAX = 100
    const val NEW_YEAR_JACKPOT_PCT = 10

    /** [tz] 시간대의 [y]년 [m]월 [d]일 0시 (밀리초) */
    fun midnight(y: Int, m: Int, d: Int, tz: java.util.TimeZone): Long =
        java.util.Calendar.getInstance(tz).apply {
            clear()
            set(y, m - 1, d, 0, 0, 0)
        }.timeInMillis

    /** 한국 시간 [y]년 [m]월 [d]일 0시 (밀리초) */
    fun kst(y: Int, m: Int, d: Int): Long = midnight(y, m, d, java.util.TimeZone.getTimeZone("GMT+09:00"))

    /** 👯 쌍둥이가 같이 쓰는 효과 수 */
    const val TWIN_COUNT = 2

    /** 👯 쌍둥이가 고를 수 있는 캐릭터: 가진 유료 스킨(쌍둥이·변신 빼고) + 계급이 되는 계급 캐릭터 (functions/src/catalog.ts twinPool과 같게) */
    fun twinPool(owned: Collection<Animal>, score: Int): List<Animal> =
        Animal.entries.filter { (it.cosmetic && it in owned && it != Animal.TWIN && it != Animal.MORPH) || (it.rankOnly && score >= it.rankMin) }

    /** 👯 이번 판에 쓸 효과: 고른 것 중 가진 것, 안 골랐으면([pick] null) 앞의 2개 (functions/src/catalog.ts twinFx와 같게) */
    fun twinFx(pick: List<String>?, owned: Collection<Animal>, score: Int): List<Animal> {
        val pool = twinPool(owned, score)
        if (pick == null) return pool.take(TWIN_COUNT)
        return pick.mapNotNull { Animal.of(it) }.filter { it in pool }.distinct().take(TWIN_COUNT)
    }

    /** 한 판에서 쓸 수 있는 부활물약 최대 개수 */
    const val MAX_REVIVES_PER_GAME = 3

    const val DEFAULT_TURN_SEC = 20

    /** 🌈 땅: 계급·랭킹 점수로 사는 최종 목표 (랭킹 점수에서 빠짐, 💰 상점 포인트 사용 불가, 한 번만). functions/src/catalog.ts LAND_PRICE와 같게 */
    const val LAND_PRICE = 100_000
    /** 🌾 땅 수확: 땅이 있으면 매일 출석할 때 💰 +15. functions/src/catalog.ts LAND_HARVEST_COINS와 같게 */
    const val LAND_HARVEST_COINS = 15
}
