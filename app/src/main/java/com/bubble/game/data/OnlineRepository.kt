package com.bubble.game.data

import com.bubble.game.i18n.Lang
import com.bubble.game.i18n.tr

import android.content.Context
import com.bubble.game.game.AiLevel
import com.bubble.game.billing.BillingManager
import com.bubble.game.game.Animal
import com.bubble.game.game.Board
import com.bubble.game.game.GameLogic
import com.bubble.game.game.Move
import com.bubble.game.game.MoveInfo
import com.bubble.game.game.MoveText
import com.bubble.game.game.Rank
import com.bubble.game.game.Tier
import com.bubble.game.game.Side
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random

data class Profile(
    val uid: String,
    val name: String,
    /** 계급·누적 랭킹 점수 (상점에서 써도 안 줄어듦) */
    val score: Int,
    val wins: Int,
    val losses: Int,
    /** 가진 부활물약 수 */
    val potions: Int = 0,
    /** 동물별 남은 개수 (소모품: 랜덤 매칭 1판에 1개) */
    val animals: Map<Animal, Int> = emptyMap(),
    /** 장착한 캐릭터 (null이면 기본 햄스터). ⏱ 시계 햄스터는 여기 없고 [clock]에 */
    val equipped: Animal? = null,
    /** ⏱ 적용 중인 시계 햄스터 (장착 캐릭터와 따로, 1개만. 남은 개수가 없으면 null) */
    val clock: Animal? = null,
    /** 내 추천 코드 (처음 친구 초대를 열 때 서버가 만듦) */
    val refCode: String? = null,
    /** 다른 사람의 추천 코드를 이미 입력했는지 */
    val referred: Boolean = false,
    /** 내가 초대한 친구 수 */
    val referrals: Int = 0,
    /** 관리자 계정 (동시 접속자 수가 보임) */
    val admin: Boolean = false,
    /** 상점 포인트 (결제로 충전, 상점 전용 — 점수·계급과 별개) */
    val coins: Int = 0,
    /** ×3 부스터 남은 개수와 켜짐 여부 */
    val boosts: Int = 0,
    val boostOn: Boolean = false,
    /** 🫧 뽁뽁이 남은 개수와 장착 여부 (장착하면 모든 대전에 1개 들고 감) */
    val wraps: Int = 0,
    val wrapOn: Boolean = false,
    /** 나라 (ISO 2글자, 랭킹 국기용. 모르면 null) */
    val country: String? = null,
    /** 산 유료 스킨들 */
    val skins: Set<Animal> = emptySet(),
    /** 광고 제거 상품을 샀는지 (전면 광고 안 나옴) */
    val noAds: Boolean = false,
    /** 첫 포인트 구매를 했는지 (안 했으면 첫 구매 2배) */
    val firstBuyDone: Boolean = false,
    /** 가입 시각 (ms). 첫 구매 2배는 가입 후 7일 동안만 */
    val createdAt: Long? = null,
    /** 💰 복냥이로 오늘 받은 포인트 (luckyDay가 오늘일 때만 유효) */
    val luckyDay: String? = null,
    val luckyCoins: Int = 0,
    /** 🐉 아기 용으로 오늘 받은 포인트 (dragonDay가 오늘일 때만 유효) */
    val dragonDay: String? = null,
    val dragonCoins: Int = 0,
    /** 🐰 연승 토끼로 오늘 받은 포인트 (rabbitDay가 오늘일 때만 유효) */
    val rabbitDay: String? = null,
    val rabbitCoins: Int = 0,
    /** 🦄 유니콘 무지개 축복으로 오늘 받은 포인트 (unicornDay가 오늘일 때만 유효) */
    val unicornDay: String? = null,
    val unicornCoins: Int = 0,
    /** 🛡️ 기사의 방패를 마지막으로 쓴 날 (오늘이면 오늘은 이미 씀) */
    val knightDay: String? = null,
    /** 📦 보물상자를 오늘 연 횟수 (treasureDay가 오늘일 때만 유효) */
    val treasureDay: String? = null,
    val treasureCount: Int = 0,
    /** 🎅 산타의 선물로 오늘 받은 💰 (santaDay가 오늘일 때만 유효) */
    val santaDay: String? = null,
    val santaCoins: Int = 0,
    /** 👑 왕의 하사금으로 오늘 받은 💰 (crownDay가 오늘일 때만 유효) */
    val crownDay: String? = null,
    val crownCoins: Int = 0,
    /** 🌌 지금 모은 ⭐ 별 조각 (0~9)과 오늘 바꾼 💖 (spaceDay가 오늘일 때만 유효) */
    val spaceStars: Int = 0,
    val spaceDay: String? = null,
    val spacePotions: Int = 0,
    /** 🏴‍☠️ 약탈로 오늘 받은 💰 (pirateDay가 오늘일 때만 유효) */
    val pirateDay: String? = null,
    val pirateCoins: Int = 0,
    /** 🏴‍☠️ 해적으로 랜덤 매칭 연승 수 (🗺️ 보물지도용) */
    val pirateStreak: Int = 0,
    /** 🍼 길냥이 동냥 · 🥷 닌자냥 번개 손으로 오늘 받은 💰 (Day가 오늘일 때만 유효) */
    val strayDay: String? = null,
    val strayCoins: Int = 0,
    val ninjaDay: String? = null,
    val ninjaCoins: Int = 0,
    /** 🕶️ 스파이냥이 훔쳐 둔 효과 (다음 판에 같이 씀) */
    val spyLoot: List<Animal> = emptyList(),
    /** 🧶 털실냥 · 🌙 밤냥이로 오늘 받은 💰, 📦 상자냥이 오늘 챙긴 뽁뽁이 수 (Day가 오늘일 때만 유효) */
    val yarnDay: String? = null,
    val yarnCoins: Int = 0,
    val nightDay: String? = null,
    val nightCoins: Int = 0,
    val boxDay: String? = null,
    val boxSaves: Int = 0,
    /** 🐈‍⬛ 아홉목숨냥: 목숨을 쓴 달(서버 monthKey)과 그 달에 쓴 수 */
    val nineMonth: String? = null,
    val nineUsed: Int = 0,
    /** 👯 쌍둥이 햄스터가 같이 쓸 캐릭터 (null이면 아직 안 고름 → 서버가 앞의 2개) */
    val twinPick: List<String>? = null,
    /** 🐰 연승 (랜덤 매칭·점수 걸린 친구 대전) */
    val winStreak: Int = 0,
    /** ✏️ 닉네임: 첫 무료 변경을 썼는지, 가진 변경권 수 */
    val freeRenameUsed: Boolean = false,
    val renameTickets: Int = 0,
    /** 🎓 튜토리얼: 보상까지 받았는지 / 한 번 봤는지(건너뛰기 포함) */
    val tutorialDone: Boolean = false,
    /** 🗺️ 햄스터 모험에서 깬 스테이지 수 (0~5) */
    val stageClear: Int = 0,
    val tutorialSeen: Boolean = false,
    /** 출석: 마지막으로 받은 날(한국 시간)과 연속 일수 */
    val checkinDay: String? = null,
    val checkinStreak: Int = 0,
    /** 일일 미션 진행도 (missionDay가 오늘일 때만 유효) */
    val missionDay: String? = null,
    val mPlay: Int = 0,
    val mWin: Int = 0,
    val mRandom: Int = 0,
    val mClaimed: Set<String> = emptySet(),
    /** 🎁 오늘 점수를 선물한 친구 수 (미션 GIFT3) */
    val mGift: Int = 0,
    /** 광고로 받은 부활물약 (오늘 몇 번) */
    val potionAdDay: String? = null,
    val potionAds: Int = 0,
    /** 주간 랭킹 보상 (아직 안 봤으면 팝업) */
    val weeklyReward: WeeklyReward? = null,
    /** 🌈 땅을 사서 독립했는지 ("독립 햄스터" 칭호, 랭킹 깃발) */
    val land: Boolean = false,
    /** 🌈 독립한 날 (밀리초, 엔딩 크레딧용) */
    val landAt: Long? = null,
    /** 🎁 스타터팩(×3 부스터 3개)을 받았는지 */
    val starterPack: Boolean = false,
    /** 💰 쓸 수 있는 점수: 상점·땅은 여기서만 빠짐 (없으면 score와 같음) */
    val wallet: Int = score,
) {
    val rank: Rank get() = Rank.of(score)
    /** 다이아·핑크다이아 단계(I·II·III)까지 */
    val tier: Tier get() = Tier.of(score)

    /** 남아 있는 동물들 */
    val owned: Set<Animal> get() = animals.filterValues { it > 0 }.keys

    fun animalCount(a: Animal): Int = animals[a] ?: 0
}

/** 주간 랭킹 보상 안내 */
/** [play]: 순위 보상이 아니라 참여 보상(💰50, 대전 1판 이상) */
data class WeeklyReward(val week: String, val rank: Int, val coins: Int, val seen: Boolean, val play: Boolean = false)

/** 랭킹 한 줄 (내 주변 순위 · 주간 랭킹) */
data class RankRow(
    val uid: String, val rank: Int, val name: String, val score: Int, val country: String?,
    val wins: Int? = null, val losses: Int? = null,
    /** 지금 보이는 캐릭터 (null이면 기본 고양이) */
    val look: Animal? = null,
    /** 🌈 독립 햄스터 */
    val land: Boolean = false,
    /** 📅 주간 랭킹: 이번 주에 대전으로 얻은 점수 (누적 랭킹이면 null) */
    val weekPts: Int? = null,
)

/** 📅 주간 랭킹: TOP 100 + 내 순위 · 이번 주가 끝나는 시각 */
data class WeeklyRanking(
    val week: String,
    val endsAt: Long,
    val rows: List<RankRow>,
    /** 내 순위 (이번 주 대전을 안 했으면 null) */
    val myRank: Int?,
    val myPts: Int,
    /** 지금 순위대로 끝나면 받을 💰 */
    val myCoins: Int,
    /** 🏆 지난주 TOP 3 (보상 받은 사람만) */
    val lastTop: List<RankRow> = emptyList(),
    /** TOP 100 밖이면 내 위아래 2명 + 나 (안이면 비어 있음) */
    val around: List<RankRow> = emptyList(),
)

/** 친구 대전방 상태: 친구가 들어왔으면 gameId, 방이 끝났으면 expired (대전 요청을 거절당했으면 declined도) */
data class FriendRoomState(val gameId: String?, val expired: Boolean, val declined: Boolean = false)

/** 👥 친구·최근 상대 한 명 (online: 최근 2분 안에 앱을 켜 둔 사람) */
data class SocialPlayer(
    val uid: String,
    val name: String,
    val score: Int?,
    val country: String?,
    val look: Animal?,
    val online: Boolean,
    /** 마지막 접속 시각 (ms). 모르면 null */
    val seen: Long? = null,
    /** 이미 친구인지 / 내가 친구 요청을 보냈는지 */
    val friend: Boolean = false,
    val requested: Boolean = false,
    /** 🎁 오늘 내가 이 친구에게 점수를 줬는지 / 이 친구가 나에게 줬는지 */
    val giftedToday: Boolean = false,
    val giftedMeToday: Boolean = false,
)

/** 최근 대전 한 판 (gone: 상대가 탈퇴함) */
data class RecentGame(val gameId: String, val player: SocialPlayer, val won: Boolean, val at: Long, val gone: Boolean)

/** 친구 목록(온라인 먼저) · 받은 친구 요청 · 최근 대전 5판 */
data class Social(
    val friends: List<SocialPlayer> = emptyList(),
    val incoming: List<SocialPlayer> = emptyList(),
    val outgoing: Set<String> = emptySet(),
    val recent: List<RecentGame> = emptyList(),
    /** 🚫 내가 차단한 사람들 (차단 해제용) */
    val blocked: List<SocialPlayer> = emptyList(),
    val max: Int = OnlineRepository.MAX_FRIENDS,
    /** 🎁 친구 선물 점수 (하루 한 번, 친구에게 적립) */
    val giftPoints: Int = OnlineRepository.GIFT_POINTS,
    /** 🎁 친구들이 준, 아직 '받기'를 안 누른 선물 (준 사람마다 한 줄) */
    val pendingGifts: List<PendingGift> = emptyList(),
) {
    val pendingTotal: Int get() = pendingGifts.sumOf { it.points }
}

/** 🎁 친구가 준 선물 (받기를 눌러야 점수에 들어감) */
data class PendingGift(val uid: String, val name: String, val points: Int)

/** ⚔️ 나에게 온 대전 요청 (expiresAt까지 수락할 수 있음) */
data class IncomingChallenge(val code: String, val fromUid: String, val fromName: String, val fromScore: Int?, val expiresAt: Long)

data class OnlineGame(
    val id: String,
    val catUid: String,
    val hamUid: String,
    val catName: String,
    val hamName: String,
    val catScore: Int,
    val hamScore: Int,
    val board: Board,
    val turn: Side,
    val finished: Boolean,
    val winner: Side?,
    val reason: String,
    val lastDesc: String,
    val explodedSide: Side?,
    val explodedIndex: Int,
    val moveNo: Int,
    val turnStartedAt: Long,
    val catDelta: Int?,
    val hamDelta: Int?,
    /** 이긴 쪽이 받은 계급 보너스 점수 (catDelta/hamDelta에 포함됨) */
    val catBonus: Int,
    val hamBonus: Int,
    val catSkin: Animal?,
    val hamSkin: Animal?,
    /** ⏱ 이번 판에 쓴 시계 햄스터 (장착 캐릭터와 따로) */
    val catClock: Animal? = null,
    val hamClock: Animal? = null,
    /** 각자 자기 차례에 쓸 수 있는 시간 */
    val catTurnMs: Long,
    val hamTurnMs: Long,
    /** AI 대전이면 난이도 (점수가 걸린 서버 AI 대전) */
    val vsAi: AiLevel?,
    /** 각 플레이어의 나라 (ISO 2글자, 모르면 null) */
    val catCountry: String?,
    val hamCountry: String?,
    /** 이번 판에 ×3 부스터를 쓴 사람 */
    val catBoost: Boolean,
    val hamBoost: Boolean,
    /** 마지막 수와 둔 쪽 (방울이 날아가는 효과용) */
    val lastMove: Move? = null,
    val lastBy: Side? = null,
    /** 마지막 공격에서 💰 복냥이 효과가 터졌는지 */
    val lastLucky: Boolean = false,
    /** 이번 수로 받은 💰 (복냥이 1 · 아기 용 2 · 닌자냥 1 · 털실냥 2) */
    val lastCoins: Int = 0,
    /** 📦 막은 뽁뽁이를 상자냥이 다시 챙겼는지 · 🐈‍⬛ 방금 부활에 목숨을 썼는지 */
    val lastBoxSave: Boolean = false,
    val lastNineLife: Boolean = false,
    /** 📦 상자냥이 챙겼을 때 막은 쪽이 가진 뽁뽁이 (그대로인 개수, 모르면 -1) */
    val lastBoxWraps: Int = -1,
    /** 🐈‍⬛ 목숨을 쓰고 이번 달에 남은 목숨 (모르면 -1) */
    val lastNineLeft: Int = -1,
    /** 🐰 시작할 때의 연승 리본 수 */
    val catStreak: Int = 0,
    val hamStreak: Int = 0,
    /** 🐰 이긴 쪽이 이 판으로 된 연승과 받은 💰 (연승 토끼일 때만) */
    val rabbitStreak: Int = 0,
    val rabbitCoins: Int = 0,
    /** 🦄 이긴 쪽이 유니콘 무지개 축복으로 받은 💰 */
    val unicornCoins: Int = 0,
    /** 이번 판에 캐릭터(복냥이·아기 용)로 받은 💰 합계 */
    val catCoins: Int = 0,
    val hamCoins: Int = 0,
    /** 친구 대전이면 true, 점수가 걸린 판이면 rated */
    val vsFriend: Boolean = false,
    val rated: Boolean = false,
    /** 🎲 랜덤 매칭에서 상대가 없어 넘어온 AI 대전 (서버가 확인함): 져도·나가도 감점 없음 */
    val fromMatch: Boolean = false,
    /** 🗺️ 햄스터 모험 스테이지 번호 (아니면 null)와 처음 이겨서 받은 💰 · 💖 */
    val stage: Int? = null,
    val stageCoins: Int = 0,
    val stagePotions: Int = 0,
    val stageWraps: Int = 0,
    /** 🚩 독립 햄스터 (🌈 땅 주인) */
    val catLand: Boolean = false,
    val hamLand: Boolean = false,
    /** 🛡️ 이 판에서 기사의 방패로 점수를 지켰는지 */
    val catShield: Boolean = false,
    val hamShield: Boolean = false,
    /** 🎭 변신 햄스터로 들어와서 catSkin/hamSkin으로 변신했는지 */
    val catMorph: Boolean = false,
    val hamMorph: Boolean = false,
    /** 🎭 첫 수를 두고 변신을 마쳤는지 (변신 실패면 skin은 그대로 MORPH) */
    val catMorphed: Boolean = false,
    val hamMorphed: Boolean = false,
    /** 👯 쌍둥이 햄스터가 이번 판에 같이 쓰는 효과 */
    val catFx: List<Animal> = emptyList(),
    val hamFx: List<Animal> = emptyList(),
    /** 🔮 예언 힌트를 썼는지 (이기면 점수 절반)와 그 수 */
    val hintUsed: Boolean = false,
    val hintMove: Move? = null,
    /** 📦 이긴 쪽이 보물상자에서 받은 것 */
    val treasureCoins: Int = 0,
    val treasurePotions: Int = 0,
    /** 🎅 이긴 쪽이 산타의 선물로 받은 💰 */
    val santaCoins: Int = 0,
    /** 👑 왕의 하사금 💰 · 🌌 별 조각 ⭐와 바꾼 💖 · 🏴‍☠️ 약탈 💰 (이긴 쪽) */
    val crownCoins: Int = 0,
    val spaceStars: Int = 0,
    val spacePotions: Int = 0,
    val pirateCoins: Int = 0,
    /** 🗺️ 이긴 쪽이 보물지도로 받은 💰 */
    val pirateMap: Int = 0,
    /** 🍼 진 쪽이 길냥이 동냥으로 받은 💰 */
    val strayCoins: Int = 0,
    /** 🕶️ 이긴 쪽이 스파이냥으로 훔친 효과 */
    val spyLoot: List<Animal> = emptyList(),
    /** 🌙 이긴 쪽이 밤냥이로 받은 💰 */
    val nightCoins: Int = 0,
) {
    /** 이 판에서 [side]에게 적용되는 캐릭터 효과 (지금 캐릭터 + 👯 쌍둥이가 고른 것). 서버 fxOf와 같게 */
    fun fxOf(side: Side): List<Animal> = listOfNotNull(skinOf(side)) + (if (side == Side.CAT) catFx else hamFx)

    fun landOf(side: Side): Boolean = if (side == Side.CAT) catLand else hamLand

    fun boostOf(side: Side): Boolean = if (side == Side.CAT) catBoost else hamBoost

    fun countryOf(side: Side): String? = if (side == Side.CAT) catCountry else hamCountry

    fun scoreOf(side: Side): Int = if (side == Side.CAT) catScore else hamScore

    fun skinOf(side: Side): Animal? = if (side == Side.CAT) catSkin else hamSkin
    fun clockOf(side: Side): Animal? = if (side == Side.CAT) catClock else hamClock
    fun ribbonsOf(side: Side): Int = if (side == Side.CAT) catStreak else hamStreak

    fun turnMsOf(side: Side): Long = if (side == Side.CAT) catTurnMs else hamTurnMs

    fun sideOf(uid: String): Side? = when (uid) {
        catUid -> Side.CAT
        hamUid -> Side.HAMSTER
        else -> null
    }

    fun deltaFor(side: Side): Int? = if (side == Side.CAT) catDelta else hamDelta

    fun bonusFor(side: Side): Int = if (side == Side.CAT) catBonus else hamBonus
}

/** 서버가 거절한 요청. [message]는 사용자에게 그대로 보여줘도 되는 한국어 문장입니다. */
class ServerException(
    message: String,
    /** 통신 끊김·서버 순간 오류처럼 다시 하면 될 수 있는 오류 */
    val temporary: Boolean = false,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Firebase(구글 로그인 + Firestore + Cloud Functions)로 매칭, 대전, 점수를 처리합니다.
 *
 * 점수 조작을 막기 위해 앱은 games/queue 문서와 점수를 직접 쓰지 않습니다.
 * 매칭·수 두기·승패·점수는 모두 Cloud Functions(functions/src/index.ts)가 검증하고 기록하며,
 * 앱은 결과를 Firestore에서 읽기만 합니다.
 */
class OnlineRepository(context: Context) {

    val available: Boolean = FirebaseApp.getApps(context).isNotEmpty()

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }
    private val functions by lazy { FirebaseFunctions.getInstance(REGION) }
    private val users get() = db.collection("users")
    private val games get() = db.collection("games")

    /** 구글로 로그인된 사용자 uid. 로그인 전(또는 예전 익명 계정)이면 null. */
    val currentUid: String?
        get() = auth.currentUser?.takeUnless { it.isAnonymous }?.uid

    suspend fun signInWithGoogle(idToken: String): String {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        return auth.signInWithCredential(credential).await().user!!.uid
    }

    fun signOut() = auth.signOut()

    /**
     * 첫 로그인이면 서버가 프로필을 만듭니다 (보통 1000점 · 탈퇴 후 재가입 0점 · 관리자 1000점).
     * 새로 만들었으면 종류("new" / "returning" / "admin")와 시작 점수, 이미 있으면 null.
     */
    suspend fun ensureProfile(country: String?): Pair<String, Int>? {
        val r = call("ensureProfile", mapOf("name" to randomNickname(), "country" to country))
        val kind = r["kind"] as? String ?: return null
        return kind to ((r["score"] as? Number)?.toInt() ?: START_SCORE)
    }

    /** 접속 중 신호 (관리자 화면의 동시 접속자 수에 쓰임) */
    suspend fun pingPresence(uid: String) {
        db.collection("presence").document(uid).set(mapOf("at" to System.currentTimeMillis())).await()
    }

    /** 앱을 내려놓으면 바로 오프라인으로 보이게 (접속 신호를 0으로) */
    suspend fun setOffline(uid: String) {
        db.collection("presence").document(uid).set(mapOf("at" to 0L)).await()
    }

    /** 동시 접속자 수 (관리자만) */
    suspend fun onlineCount(): Int =
        (call("onlineCount")["online"] as? Number)?.toInt() ?: 0

    /** 🟢 관리자: 지금 접속 중인 사람 to 최근 24시간 안에 다녀간 사람 */
    suspend fun adminOnline(): Pair<List<SocialPlayer>, List<SocialPlayer>> {
        val r = call("adminOnline")
        return (r["online"] as? List<*>).players() to (r["recent"] as? List<*>).players()
    }

    /** 🛠 관리자: 닉네임(정확히)이나 uid로 찾기. 빈 칸이면 나 */
    suspend fun adminFind(query: String): List<AdminUser> {
        val list = call("adminFindUser", mapOf("query" to query.trim()))["users"] as? List<*> ?: return emptyList()
        return list.mapNotNull { m ->
            (m as? Map<*, *>)?.let {
                AdminUser(
                    uid = it["uid"] as? String ?: return@let null,
                    name = it["name"] as? String ?: "",
                    score = (it["score"] as? Number)?.toInt() ?: 0,
                    coins = (it["coins"] as? Number)?.toInt() ?: 0,
                    potions = (it["potions"] as? Number)?.toInt() ?: 0,
                    banned = it["banned"] == true,
                )
            }
        }
    }

    /** 🛠 관리자: 🚩 처리 안 된 신고 (대상별) */
    suspend fun adminReports(): List<AdminReport> {
        val list = call("adminReports")["reports"] as? List<*> ?: return emptyList()
        return list.mapNotNull { m ->
            (m as? Map<*, *>)?.let {
                AdminReport(
                    uid = it["target"] as? String ?: return@let null,
                    name = it["name"] as? String ?: "",
                    reportedName = it["targetName"] as? String ?: "",
                    reasons = (it["reasons"] as? Map<*, *>)?.mapNotNull { (k, v) -> (k as? String)?.let { key -> key to ((v as? Number)?.toInt() ?: 0) } }?.toMap() ?: emptyMap(),
                    reporters = (it["reporters"] as? Number)?.toInt() ?: 0,
                    lastAt = (it["lastAt"] as? Number)?.toLong() ?: 0L,
                    gameIds = (it["gameIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                    score = (it["score"] as? Number)?.toInt(),
                    banned = it["banned"] == true,
                    exists = it["exists"] != false,
                    email = it["email"] as? String,
                )
            }
        }
    }

    /** 🛠 관리자: 📊 판매 통계 (상점 판매 · 현금 결제 · 가진 사람 수) */
    suspend fun adminSales(): AdminSales {
        val r = call("adminSales")
        fun n(v: Any?) = (v as? Number)?.toLong() ?: 0L
        fun <T> periods(v: Any?, row: (Map<*, *>) -> T): Map<String, Map<String, T>> =
            (v as? Map<*, *>)?.mapNotNull { (p, m) ->
                val items: Map<String, T> = (m as? Map<*, *>)?.mapNotNull { (k, x) ->
                    val key = k as? String
                    val stat = x as? Map<*, *>
                    if (key != null && stat != null) Pair(key, row(stat)) else null
                }?.toMap() ?: emptyMap()
                val period = p as? String
                if (period != null) Pair(period, items) else null
            }?.toMap() ?: emptyMap()
        return AdminSales(
            today = r["today"] as? String ?: "",
            since = r["since"] as? String,
            items = periods(r["items"]) { SaleStat(n(it["qty"]), n(it["orders"]), n(it["coins"]), n(it["score"])) },
            paid = periods(r["paid"]) { PaidStat(n(it["n"]), n(it["refunded"])) },
            stores = (r["stores"] as? Map<*, *>)?.mapNotNull { (k, v) -> (k as? String)?.let { it to n(v) } }?.toMap() ?: emptyMap(),
            owners = (r["owners"] as? Map<*, *>)?.mapNotNull { (k, v) -> (k as? String)?.let { it to n(v) } }?.toMap() ?: emptyMap(),
            days = (r["days"] as? List<*>)?.mapNotNull { d ->
                (d as? Map<*, *>)?.let { SaleDay(it["day"] as? String ?: "", n(it["orders"]), n(it["coins"]), n(it["score"])) }
            } ?: emptyList(),
        )
    }

    /** 🛠 관리자: 신고 처리 완료 (dismissed = 문제없음) */
    suspend fun adminResolve(uid: String, resolution: String = "dismissed") {
        call("adminResolveReports", mapOf("uid" to uid, "resolution" to resolution))
    }

    /** 🛠 관리자: 닉네임 강제 변경 (빈 이름이면 Player####) → 바뀐 이름 */
    suspend fun adminRename(uid: String, name: String? = null): String =
        call("adminRename", mapOf("uid" to uid, "name" to name))["name"] as? String ?: ""

    /** 🛠 관리자: ⛔ 이용 정지 / 해제 */
    suspend fun adminBan(uid: String, ban: Boolean) {
        call("adminBan", mapOf("uid" to uid, "ban" to ban))
    }

    /** 🎁 스타터팩 받기 → (받은 ×3 부스터 수, 💖 부활물약 수, 🫧 뽁뽁이 수). 이미 받았으면 전부 0 */
    suspend fun claimStarterPack(): Triple<Int, Int, Int> {
        val r = call("claimStarterPack")
        fun n(k: String) = (r[k] as? Number)?.toInt() ?: 0
        return Triple(n("boosts"), n("potions"), n("wraps"))
    }

    /** 🛠 관리자: 🔔 주간 랭킹 알림을 지금 나에게만 보내 보기 */
    suspend fun testWeeklyPush() {
        call("testWeeklyPush")
    }

    suspend fun adminSet(uid: String, score: Int, coins: Int, potions: Int) {
        call("adminSetPoints", mapOf("uid" to uid, "score" to score, "coins" to coins, "potions" to potions))
    }

    /** 닉네임 바꾸기 (서버): 첫 변경 무료, 그다음은 변경권 1장. 돌려주는 값: "free" / "ticket" / "same" */
    suspend fun rename(name: String): String =
        (call("rename", mapOf("name" to name.trim().take(12)))["used"] as? String) ?: "free"

    fun profileFlow(uid: String): Flow<Profile?> = callbackFlow {
        val reg = users.document(uid).addSnapshotListener { s, _ ->
            trySend(s?.takeIf { it.exists() }?.toProfile())
        }
        awaitClose { reg.remove() }
    }

    /**
     * 랭킹 TOP 100 한 번 불러오기. 실시간 구독은 상위권 점수가 바뀔 때마다 보고 있는 모두에게
     * 다시 전송돼 사용자가 많아지면 읽기 비용이 크게 늘어서, 로비에서 1분마다 새로고침합니다.
     */
    suspend fun leaderboard(): List<Profile> =
        // 동점이면 그 점수에 먼저 도달한 사람(scoreAt 작은 쪽)이 위 (서버 myRanking·주간 랭킹과 같은 규칙)
        users.orderBy("score", Query.Direction.DESCENDING).orderBy("scoreAt", Query.Direction.ASCENDING).limit(LEADERBOARD_SIZE.toLong())
            .get().await().documents.filter { it.getBoolean("banned") != true }.map { it.toProfile() }

    /** 내 순위와 내 위아래 2명 (TOP 100 밖일 때 보여줌) */
    suspend fun myRanking(): Pair<Int, List<RankRow>> {
        val r = call("myRanking")
        val rows = (r["rows"] as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.toRankRow() }
        return ((r["rank"] as? Number)?.toInt() ?: 0) to rows
    }

    /** 📅 주간 랭킹 (이번 주 대전으로 얻은 점수 순) */
    suspend fun weeklyRanking(): WeeklyRanking {
        val r = call("weeklyRanking")
        val rows = (r["rows"] as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.toRankRow() }
        val me = r["me"] as? Map<*, *>
        return WeeklyRanking(
            week = r["week"] as? String ?: "",
            endsAt = (r["endsAt"] as? Number)?.toLong() ?: 0L,
            rows = rows,
            myRank = (me?.get("rank") as? Number)?.toInt(),
            myPts = (me?.get("pts") as? Number)?.toInt() ?: 0,
            myCoins = (me?.get("coins") as? Number)?.toInt() ?: 0,
            lastTop = (r["lastTop"] as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.toRankRow() },
            around = (r["around"] as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.toRankRow() },
        )
    }

    private fun Map<*, *>.toRankRow(): RankRow? {
        val uid = this["uid"] as? String ?: return null
        val rank = (this["rank"] as? Number)?.toInt() ?: return null
        return RankRow(
            uid = uid,
            rank = rank,
            name = this["name"] as? String ?: "Player",
            score = (this["score"] as? Number)?.toInt() ?: START_SCORE,
            country = this["country"] as? String,
            wins = (this["wins"] as? Number)?.toInt(),
            losses = (this["losses"] as? Number)?.toInt(),
            look = Animal.of(this["look"] as? String),
            land = this["land"] == true,
            weekPts = (this["pts"] as? Number)?.toInt(),
        )
    }

    // ---------- 친구 대전 ----------

    /** 친구 대전방 만들기 → 대전 코드 */
    suspend fun createFriendRoom(country: String?): String =
        call("createFriendRoom", mapOf("country" to country))["code"] as? String ?: throw ServerException("no code")

    suspend fun pollFriendRoom(code: String): FriendRoomState {
        val r = call("pollFriendRoom", mapOf("code" to code))
        return FriendRoomState(r["gameId"] as? String, r["expired"] == true, r["declined"] == true)
    }

    suspend fun cancelFriendRoom(code: String) {
        runCatching { call("cancelFriendRoom", mapOf("code" to code)) }
    }

    // ---------- 👥 친구 · 최근 대전 · 대전 요청 ----------

    private fun Map<*, *>.toSocialPlayer(): SocialPlayer? {
        val uid = this["uid"] as? String ?: return null
        return SocialPlayer(
            uid = uid,
            name = this["name"] as? String ?: "Player",
            score = (this["score"] as? Number)?.toInt(),
            country = this["country"] as? String,
            look = Animal.of(this["look"] as? String),
            online = this["online"] == true,
            seen = (this["seen"] as? Number)?.toLong()?.takeIf { it > 0 },
            friend = this["friend"] == true,
            requested = this["requested"] == true,
            giftedToday = this["giftedToday"] == true,
            giftedMeToday = this["giftedMeToday"] == true,
        )
    }

    private fun List<*>?.players(): List<SocialPlayer> = orEmpty().mapNotNull { (it as? Map<*, *>)?.toSocialPlayer() }

    /** 친구 목록 · 받은 요청 · 최근 5판 (온라인 표시 포함) */
    suspend fun social(): Social {
        val r = call("getSocial")
        val recent = (r["recent"] as? List<*>).orEmpty().mapNotNull { m ->
            val row = m as? Map<*, *> ?: return@mapNotNull null
            val p = row.toSocialPlayer() ?: return@mapNotNull null
            RecentGame(row["gameId"] as? String ?: "", p, row["won"] == true, (row["at"] as? Number)?.toLong() ?: 0L, row["gone"] == true)
        }
        return Social(
            friends = (r["friends"] as? List<*>).players().map { it.copy(friend = true) },
            incoming = (r["incoming"] as? List<*>).players(),
            outgoing = (r["outgoing"] as? List<*>).orEmpty().filterIsInstance<String>().toSet(),
            recent = recent,
            blocked = (r["blocked"] as? List<*>).players(),
            max = (r["max"] as? Number)?.toInt() ?: MAX_FRIENDS,
            giftPoints = (r["giftPoints"] as? Number)?.toInt() ?: GIFT_POINTS,
            pendingGifts = (r["pendingGifts"] as? List<*>).orEmpty().mapNotNull { m ->
                val row = m as? Map<*, *> ?: return@mapNotNull null
                val pts = (row["points"] as? Number)?.toInt() ?: 0
                if (pts <= 0) null else PendingGift(row["uid"] as? String ?: "", row["name"] as? String ?: "Player", pts)
            },
        )
    }

    /** 🎁 친구가 준 선물 모두 받기 → 받은 점수 합계 */
    suspend fun claimGifts(): Int =
        (call("claimGifts")["points"] as? Number)?.toInt() ?: 0

    /** 친구 요청 → "sent"(보냄) 또는 "friends"(상대도 요청해 둬서 바로 친구) */
    suspend fun friendRequest(uid: String): String =
        call("friendRequest", mapOf("uid" to uid))["status"] as? String ?: "sent"

    suspend fun friendRespond(uid: String, accept: Boolean) {
        call("friendRespond", mapOf("uid" to uid, "accept" to accept))
    }

    /** 🎁 친구에게 점수 선물 (uid가 null이면 오늘 아직 안 준 친구 모두) → 선물한 친구 수 */
    suspend fun giftFriend(uid: String?): Int =
        (call("giftFriend", if (uid == null) mapOf("all" to true) else mapOf("uid" to uid))["gifted"] as? Number)?.toInt() ?: 0

    suspend fun removeFriend(uid: String) {
        call("removeFriend", mapOf("uid" to uid))
    }

    /** 🚩 신고 (reason: name · cheat · abuse · other — 서버 social.ts REPORT_REASONS) */
    suspend fun reportPlayer(uid: String, reason: String, gameId: String? = null) {
        call("reportPlayer", mapOf("uid" to uid, "reason" to reason, "gameId" to gameId))
    }

    /** 🚫 차단: 친구·요청이 끊기고, 서로 요청을 못 보내고, 랜덤 매칭에서 만나지 않음 */
    suspend fun blockPlayer(uid: String) {
        call("blockPlayer", mapOf("uid" to uid))
    }

    suspend fun unblockPlayer(uid: String) {
        call("unblockPlayer", mapOf("uid" to uid))
    }

    /** 닉네임(정확히)으로 찾기 */
    suspend fun findPlayer(name: String): List<SocialPlayer> =
        (call("findPlayer", mapOf("name" to name.trim().take(12)))["players"] as? List<*>).players()

    /** ⚔️ 온라인인 친구·최근 상대에게 대전 요청 → 대전 코드 (상대가 수락하면 pollFriendRoom에 gameId) */
    suspend fun challengePlayer(uid: String, country: String?): String =
        call("challengePlayer", mapOf("uid" to uid, "country" to country))["code"] as? String ?: throw ServerException("no code")

    suspend fun declineChallenge(code: String) {
        runCatching { call("declineChallenge", mapOf("code" to code)) }
    }

    /** 나에게 온 대전 요청을 실시간으로 (기다리는 중인 방만) */
    fun challengesFlow(uid: String): Flow<List<IncomingChallenge>> = callbackFlow {
        val reg = db.collection("friendRooms")
            .whereEqualTo("invitee", uid)
            .whereEqualTo("status", "waiting")
            .addSnapshotListener { s, _ ->
                if (s == null) return@addSnapshotListener
                trySend(s.documents.mapNotNull { d ->
                    val host = d.getString("host") ?: return@mapNotNull null
                    val created = d.getLong("createdAt") ?: return@mapNotNull null
                    val ttl = d.getLong("ttlMs") ?: CHALLENGE_TTL_MS
                    IncomingChallenge(d.id, host, d.getString("hostName") ?: "Player", d.getLong("hostScore")?.toInt(), created + ttl)
                })
            }
        awaitClose { reg.remove() }
    }

    /** 친구의 대전 링크로 들어가기 → gameId */
    suspend fun joinFriendRoom(code: String, country: String?): String =
        call("joinFriendRoom", mapOf("code" to code, "country" to country))["gameId"] as? String ?: throw ServerException("no game")

    /**
     * 랜덤 매칭. 서버에 "기다리는 중"을 알리고(그때 상대도 찾아봄), 사이사이에는 내 대기열 문서(queue/{uid})를
     * 실시간으로 봅니다. 다른 사람이 나를 잡으면 문서가 "matched"로 바뀌므로 다음 호출을 기다리지 않고 바로 들어갑니다.
     * [timeoutMs] 안에 상대가 없으면 null. [leaveOnTimeout]이면 그때 대기열에서 빠지고, 아니면 대기열에 남겨 둠
     * (→ 앱이 AI 대전으로 넘어간 뒤에도 [pollMs] 간격으로 계속 찾음).
     * 코루틴이 취소되면(매칭 취소) 대기열에서 빠집니다.
     */
    suspend fun findMatch(
        country: String?,
        timeoutMs: Long = MATCH_TIMEOUT_MS,
        pollMs: Long = MATCH_POLL_MS,
        leaveOnTimeout: Boolean = true,
    ): String? {
        val deadline = System.currentTimeMillis() + timeoutMs
        // 🌙 밤냥이: 서버가 내 밤 시간을 알 수 있게 폰의 UTC와의 시차(분)도 보냄
        val tz = java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60_000
        val data = mapOf("country" to country, "tz" to tz)
        val matched = CompletableDeferred<String>()
        var reg: ListenerRegistration? = null
        // 통신이 잠깐 끊겨도 매칭이 끝나지 않게 몇 번 더 해 봄 (이미 잡혔으면 서버가 같은 게임을 돌려주므로 다시 불러도 됨)
        suspend fun matchmake(): String? {
            var tries = 0
            while (true) {
                val at = System.currentTimeMillis()
                try {
                    return call("matchmake", data)["gameId"] as? String
                } catch (e: ServerException) {
                    // 한참 기다리다 난 시간 초과는 다시 하지 않음 (매칭 화면에 너무 오래 머물지 않게)
                    if (!e.temporary || tries >= MATCH_RETRIES || System.currentTimeMillis() - at > MATCH_TIMEOUT_MS) throw e
                    tries++
                    withTimeoutOrNull(MATCH_RETRY_MS * tries) { matched.await() }?.let { return it }
                }
            }
        }
        try {
            while (System.currentTimeMillis() < deadline) {
                val gameId = matchmake()
                if (gameId != null) return gameId
                // 첫 호출로 서버가 내 문서를 "waiting"으로 바꾼 뒤에 구독 (예전 판의 "matched"를 잘못 보지 않게).
                // 캐시에 남은 옛 문서도 무시하고 서버에서 온 것만 봄. 규칙상 못 읽어도 위의 주기 호출로 매칭됨
                if (reg == null) {
                    reg = currentUid?.let { uid ->
                        db.collection("queue").document(uid).addSnapshotListener { s, _ ->
                            if (s == null || s.metadata.isFromCache) return@addSnapshotListener
                            if (s.getString("status") == "matched") s.getString("gameId")?.let { matched.complete(it) }
                        }
                    }
                }
                val wait = minOf(pollMs, deadline - System.currentTimeMillis()).coerceAtLeast(0)
                withTimeoutOrNull(wait) { matched.await() }?.let { return it }
            }
            // 시간이 다 됐으면 마지막으로 한 번 더 확인 (그사이 누가 나를 잡았을 수 있음)
            matchmake()?.let { return it }
            if (leaveOnTimeout) call("leaveQueue")
            return null
        } catch (e: CancellationException) {
            withContext(NonCancellable) { runCatching { call("leaveQueue") } }
            throw e
        } finally {
            reg?.remove()
        }
    }

    /** 랜덤 매칭 대기열에서 빠지기 */
    suspend fun leaveQueue() {
        call("leaveQueue")
    }

    fun gameFlow(id: String): Flow<OnlineGame?> = callbackFlow {
        val reg = games.document(id).addSnapshotListener { s, _ ->
            if (s != null) trySend(s.takeIf { it.exists() }?.toGame())
        }
        awaitClose { reg.remove() }
    }

    /** 👋 대전 중 이모지 보내기 (0~3). 참가자·쿨타임 확인은 firestore.rules가 함 */
    suspend fun sendEmote(gameId: String, uid: String, emote: Int) {
        games.document(gameId).collection("emotes").document(uid)
            .set(mapOf("e" to emote, "at" to FieldValue.serverTimestamp())).await()
    }

    /** 상대가 보낸 이모지: (번호, 서버 시각 ms). 아직 안 보냈으면 null */
    fun emoteFlow(gameId: String, uid: String): Flow<Pair<Int, Long>?> = callbackFlow {
        val reg = games.document(gameId).collection("emotes").document(uid).addSnapshotListener { s, _ ->
            if (s == null || s.metadata.hasPendingWrites()) return@addSnapshotListener
            val e = s.getLong("e")?.toInt()
            val at = s.getTimestamp("at")?.toDate()?.time
            trySend(if (e != null && at != null) e to at else null)
        }
        awaitClose { reg.remove() }
    }

    suspend fun submitMove(gameId: String, move: Move) {
        call("submitMove", mapOf("gameId" to gameId, "move" to move.encode()))
    }

    suspend fun forfeit(gameId: String) {
        runCatching { call("forfeit", mapOf("gameId" to gameId)) }
    }

    /** 상대가 제한 시간을 넘겼으면 승리를 가져옵니다 (시간 판단은 서버가 함). */
    suspend fun claimTimeout(gameId: String) {
        runCatching { call("claimTimeout", mapOf("gameId" to gameId)) }
    }

    /** 내 추천 코드 (없으면 서버가 새로 만듦) */
    suspend fun referralCode(): String =
        call("getReferralCode")["code"] as? String ?: throw ServerException("no code")

    /** 친구의 추천 코드 입력 (초대한 친구와 나 둘 다 +30점) */
    suspend fun redeemReferral(code: String) {
        call("redeemReferral", mapOf("code" to code))
    }

    /** 인앱 결제 영수증을 서버가 확인하고 점수를 지급. 지급(또는 이미 지급됨)이면 true. */
    /** 영수증 확인 → (처리됐는지, 새로 받은 포인트). 광고 제거는 포인트 0으로 처리됨 */
    suspend fun verifyPurchase(productId: String, token: String): Pair<Boolean, Int> {
        // 원스토어 빌드는 원스토어 서버 API로 확인하는 함수
        val fn = if (com.bubble.game.BuildConfig.ONESTORE) "verifyOneStorePurchase" else "verifyPurchase"
        val r = call(fn, mapOf("productId" to productId, "token" to token))
        val granted = (r["granted"] as? Number)?.toInt() ?: 0
        // 광고 제거는 포인트가 없어도 처리 완료 (granted 0)
        val ok = granted > 0 || r["already"] == true || productId == BillingManager.REMOVE_ADS
        return ok to granted
    }

    /** 계정 삭제: 서버가 진행 중 대전 기권 → 프로필·아이템 삭제 → 로그인 계정 삭제. */
    suspend fun deleteAccount() {
        call("deleteAccount")
        auth.signOut()
    }

    /**
     * 점수가 걸린 AI 대전 시작 (판과 AI의 수는 서버가 처리).
     * [fromMatch]: 🎲 랜덤 매칭에서 상대가 없어 넘어온 판 (서버가 대기열을 확인하면 져도 감점 없음).
     * [leaveQueue]: 그 확인 뒤 대기열에서 빠짐 (뒤에서 계속 찾지 않을 때).
     */
    suspend fun startAiGame(level: AiLevel, country: String?, fromMatch: Boolean = false, leaveQueue: Boolean = false): String =
        call("startAiGame", mapOf("level" to level.name, "country" to country, "fromMatch" to fromMatch, "leaveQueue" to leaveQueue))["gameId"] as? String
            ?: throw ServerException(tr("AI 대전을 시작하지 못했어요", "Could not start the AI battle", zh = "无法开始 AI 对战", hi = "AI मुकाबला शुरू नहीं हो सका", es = "No se pudo iniciar la batalla contra la IA", fr = "Impossible de lancer le combat contre l’IA", ar = "تعذّر بدء معركة الذكاء الاصطناعي", de = "KI-Duell konnte nicht gestartet werden", pt = "Não foi possível iniciar a batalha contra a IA", ru = "Не удалось начать бой с ИИ", ja = "AI対戦を開始できませんでした", th = "เริ่มการแข่งกับ AI ไม่ได้", vi = "Không thể bắt đầu trận với AI", id = "Tidak bisa memulai laga AI", tw = "無法開始 AI 對戰"))

    /** 🗺️ 햄스터 모험 [stage]번 시작 (앞 스테이지를 깼는지, 보상은 서버가 확인) */
    suspend fun startStage(stage: Int, country: String?): String =
        call("startStage", mapOf("stage" to stage, "country" to country))["gameId"] as? String
            ?: throw ServerException(com.bubble.game.ui.StageText.failed)

    /** 오늘 출석 보상 받기 → (며칠째, 받은 💰, 물약 받았는지) */
    /** 출석 보상 → (며칠째, 💰, 💖 물약, 🐼 판다 보너스) */
    suspend fun claimDaily(): CheckinResult {
        val r = call("claimDaily")
        return CheckinResult(
            (r["day"] as? Number)?.toInt() ?: 1, (r["coins"] as? Number)?.toInt() ?: 0, r["potion"] == true,
            (r["panda"] as? Number)?.toInt() ?: 0,
            (r["harvest"] as? Number)?.toInt() ?: 0,
            (r["sebae"] as? Number)?.toInt() ?: 0,
        )
    }

    /** 일일 미션 보상 받기 → 받은 💰 */
    /** 미션 보상 → (받은 💰, 오늘의 미션을 다 받았으면 보너스 점수) */
    suspend fun claimMission(id: String): Pair<Int, Int> {
        val r = call("claimMission", mapOf("id" to id))
        return ((r["coins"] as? Number)?.toInt() ?: 0) to ((r["bonus"] as? Number)?.toInt() ?: 0)
    }

    /** 🎓 튜토리얼 끝(또는 건너뛰기). 처음 끝까지 했으면 true (💰 +20 · 💖 +1 지급) */
    suspend fun finishTutorial(completed: Boolean): Boolean =
        call("finishTutorial", mapOf("completed" to completed))["reward"] as? Boolean ?: false

    suspend fun ackWeeklyReward() {
        runCatching { call("ackWeeklyReward") }
    }

    /** 상점 구매: "POTION" 또는 동물 이름(SHEEP/DOG/GIRAFFE). 점수 차감은 서버가 함. */
    suspend fun buyItem(item: String, qty: Int = 1) {
        call("buyItem", mapOf("item" to item, "qty" to qty))
    }

    /** ×3 부스터 켜기/끄기 */
    suspend fun setBoost(on: Boolean) {
        call("setBoost", mapOf("on" to on))
    }

    /** 🫧 뽁뽁이 장착/해제 */
    suspend fun setWrap(on: Boolean) {
        call("setWrap", mapOf("on" to on))
    }

    /** ⏱ 시계 햄스터 적용/해제 (null이면 해제). 장착 캐릭터와 따로 1개만 */
    suspend fun applyClock(clock: Animal?) {
        call("applyClock", mapOf("clock" to clock?.name))
    }

    /** 동물 장착 (null이면 기본 캐릭터). */
    suspend fun equipAnimal(animal: Animal?) {
        call("equipAnimal", mapOf("animal" to animal?.name))
    }

    /** 👯 쌍둥이 햄스터가 같이 쓸 캐릭터 고르기 (최대 2개) */
    suspend fun setTwinPick(pick: List<Animal>) {
        call("setTwinPick", mapOf("skins" to pick.map { it.name }))
    }

    /** 🔮 예언 힌트: AI 대전 내 차례에 한 판 1번. 서버가 고른 가장 좋은 수 */
    suspend fun oracleHint(gameId: String): Move? {
        val r = call("oracleHint", mapOf("gameId" to gameId))
        return (r["move"] as? String)?.let { Move.decode(it) }
    }

    /** 🔥 보상 함수 미리 깨우기 (서버는 아무것도 바꾸지 않고 바로 응답). 실패해도 무시 */
    suspend fun warmUp() {
        for (name in listOf("claimDaily", "claimMission", "claimGifts")) runCatching { call(name, mapOf("warm" to true)) }
    }

    private suspend fun call(name: String, data: Map<String, Any?> = emptyMap()): Map<*, *> {
        try {
            val result = functions.getHttpsCallable(name).call(data).await()
            return result.getData() as? Map<*, *> ?: emptyMap<String, Any?>()
        } catch (e: FirebaseFunctionsException) {
            // 서버는 오류 문구를 한국어(message)와 영어(details.en)로 함께 보냄
            val en = (e.details as? Map<*, *>)?.get("en") as? String
            // 통신이 끊겨도, 서버에서 예상 못 한 오류가 나도 앱에는 똑같이 INTERNAL로 옴 (서버가 직접 쓴 안내에는 en이 있음)
            val temporary = en == null && e.code in TEMPORARY_CODES
            val msg = if (temporary) unstableText() else if (Lang.isKo || en == null) e.message else en
            throw ServerException(msg ?: tr("서버 오류 (${e.code})", "Server error (${e.code})", zh = "服务器错误（${e.code}）", hi = "सर्वर त्रुटि (${e.code})", es = "Error del servidor (${e.code})", fr = "Erreur serveur (${e.code})", ar = "خطأ في الخادم (${e.code})", de = "Serverfehler (${e.code})", pt = "Erro do servidor (${e.code})", ru = "Ошибка сервера (${e.code})", ja = "サーバーエラー（${e.code}）", th = "เซิร์ฟเวอร์ผิดพลาด (${e.code})", vi = "Lỗi máy chủ (${e.code})", id = "Kesalahan server (${e.code})", tw = "伺服器錯誤（${e.code}）"), temporary)
        } catch (e: FirebaseNetworkException) {
            // 로그인 토큰을 새로 받다가 통신이 끊긴 경우 (로그인 화면이 원인을 보고 인터넷 안내를 하므로 cause도 넘김)
            throw ServerException(unstableText(), temporary = true, cause = e)
        }
    }

    private fun unstableText() = tr("연결이 불안정해요. 잠시 후 다시 눌러 주세요", "The connection is unstable. Please try again in a moment",
        zh = "网络不稳定，请稍后再点一次", hi = "कनेक्शन अस्थिर है। थोड़ी देर बाद फिर दबाएँ", es = "La conexión es inestable. Inténtalo de nuevo en un momento", fr = "Connexion instable. Réessaie dans un instant", ar = "الاتصال غير مستقر. حاول مرة أخرى بعد قليل", de = "Die Verbindung ist instabil. Versuch es gleich noch einmal", pt = "A conexão está instável. Tente de novo daqui a pouco", ru = "Соединение нестабильно. Попробуйте ещё раз чуть позже", ja = "接続が不安定です。少ししてからもう一度押してください", th = "การเชื่อมต่อไม่เสถียร ลองกดอีกครั้งในอีกสักครู่", vi = "Kết nối không ổn định. Hãy thử lại sau giây lát", id = "Koneksi tidak stabil. Coba lagi sebentar lagi", tw = "網路不穩定，請稍後再按一次")

    private fun DocumentSnapshot.toProfile() = Profile(
        uid = id,
        name = getString("name") ?: tr("익명", "Anonymous", zh = "匿名", hi = "गुमनाम", es = "Anónimo", fr = "Anonyme", ar = "مجهول", de = "Anonym", pt = "Anônimo", ru = "Аноним", ja = "匿名", th = "ไม่ระบุชื่อ", vi = "Ẩn danh", id = "Anonim", tw = "匿名"),
        score = (getLong("score") ?: START_SCORE.toLong()).toInt(),
        wallet = (getLong("wallet") ?: getLong("score") ?: START_SCORE.toLong()).toInt(),
        wins = (getLong("wins") ?: 0).toInt(),
        losses = (getLong("losses") ?: 0).toInt(),
        potions = (getLong("potions") ?: 0).toInt(),
        animals = (get("animals") as? Map<*, *>)
            ?.mapNotNull { (k, v) -> Animal.of(k as? String)?.let { a -> a to ((v as? Number)?.toInt() ?: 0) } }
            ?.toMap() ?: emptyMap(),
        // 예전 방식(시계 햄스터를 장착)은 장착이 아니라 적용으로 봄 (서버 clockOf와 같은 규칙)
        equipped = Animal.of(getString("equipped"))?.takeUnless { it.consumable },
        clock = (if (contains("clock")) Animal.of(getString("clock")) else Animal.of(getString("equipped")))
            ?.takeIf { a -> a.consumable && ((get("animals.${a.name}") as? Number)?.toInt() ?: 0) > 0 },
        refCode = getString("refCode"),
        referred = getString("referredBy") != null,
        referrals = (getLong("referrals") ?: 0).toInt(),
        admin = getBoolean("admin") ?: false,
        coins = (getLong("coins") ?: 0).toInt(),
        boosts = (getLong("boosts") ?: 0).toInt(),
        boostOn = getBoolean("boostOn") ?: false,
        wraps = (getLong("wraps") ?: 0).toInt(),
        wrapOn = getBoolean("wrapOn") ?: false,
        country = getString("country"),
        skins = (get("skins") as? List<*>).orEmpty().mapNotNull { Animal.of(it as? String) }.toSet(),
        noAds = getBoolean("noAds") ?: false,
        firstBuyDone = getBoolean("firstBuyDone") ?: false,
        createdAt = getLong("createdAt"),
        luckyDay = getString("luckyDay"),
        luckyCoins = (getLong("luckyCoins") ?: 0).toInt(),
        dragonDay = getString("dragonDay"),
        dragonCoins = (getLong("dragonCoins") ?: 0).toInt(),
        rabbitDay = getString("rabbitDay"),
        rabbitCoins = (getLong("rabbitCoins") ?: 0).toInt(),
        unicornDay = getString("unicornDay"),
        unicornCoins = (getLong("unicornCoins") ?: 0).toInt(),
        knightDay = getString("knightDay"),
        treasureDay = getString("treasureDay"),
        treasureCount = (getLong("treasureCount") ?: 0).toInt(),
        santaDay = getString("santaDay"),
        santaCoins = (getLong("santaCoins") ?: 0).toInt(),
        crownDay = getString("crownDay"),
        crownCoins = (getLong("crownCoins") ?: 0).toInt(),
        spaceStars = (getLong("spaceStars") ?: 0).toInt(),
        spaceDay = getString("spaceDay"),
        spacePotions = (getLong("spacePotions") ?: 0).toInt(),
        pirateDay = getString("pirateDay"),
        pirateCoins = (getLong("pirateCoins") ?: 0).toInt(),
        pirateStreak = (getLong("pirateStreak") ?: 0).toInt(),
        strayDay = getString("strayDay"),
        strayCoins = (getLong("strayCoins") ?: 0).toInt(),
        ninjaDay = getString("ninjaDay"),
        ninjaCoins = (getLong("ninjaCoins") ?: 0).toInt(),
        spyLoot = (get("spyLoot") as? List<*>).orEmpty().mapNotNull { Animal.of(it as? String) },
        yarnDay = getString("yarnDay"),
        yarnCoins = (getLong("yarnCoins") ?: 0).toInt(),
        nightDay = getString("nightDay"),
        nightCoins = (getLong("nightCoins") ?: 0).toInt(),
        boxDay = getString("boxDay"),
        boxSaves = (getLong("boxSaves") ?: 0).toInt(),
        nineMonth = getString("nineMonth"),
        nineUsed = (getLong("nineUsed") ?: 0).toInt(),
        twinPick = (get("twinPick") as? List<*>)?.mapNotNull { it as? String },
        winStreak = (getLong("winStreak") ?: 0).toInt(),
        freeRenameUsed = getBoolean("freeRenameUsed") ?: false,
        renameTickets = (getLong("renameTickets") ?: 0).toInt(),
        tutorialDone = getBoolean("tutorialDone") ?: false,
        stageClear = (getLong("stageClear") ?: 0).toInt(),
        tutorialSeen = getBoolean("tutorialSeen") ?: false,
        checkinDay = getString("checkinDay"),
        checkinStreak = (getLong("checkinStreak") ?: 0).toInt(),
        missionDay = getString("missionDay"),
        mPlay = (getLong("mPlay") ?: 0).toInt(),
        mWin = (getLong("mWin") ?: 0).toInt(),
        mRandom = (getLong("mRandom") ?: 0).toInt(),
        mClaimed = (get("mClaimed") as? List<*>).orEmpty().mapNotNull { it as? String }.toSet(),
        mGift = (getLong("mGift") ?: 0).toInt(),
        potionAdDay = getString("potionAdDay"),
        potionAds = (getLong("potionAds") ?: 0).toInt(),
        land = getBoolean("land") ?: false,
        landAt = getLong("landAt"),
        starterPack = getBoolean("starterPack") ?: false,
        weeklyReward = (get("weeklyReward") as? Map<*, *>)?.let { w ->
            WeeklyReward(
                week = w["week"] as? String ?: "",
                rank = (w["rank"] as? Number)?.toInt() ?: 0,
                coins = (w["coins"] as? Number)?.toInt() ?: 0,
                seen = w["seen"] == true,
                play = w["play"] == true,
            )
        },
    )

    /** 서버가 보낸 수 정보로 화면 언어의 설명을 만듭니다. 정보가 없으면 서버 문구(한/영). */
    private fun DocumentSnapshot.lastMoveText(): String {
        val move = getString("lastMove")?.let { Move.decode(it) }
        val by = getString("lastBy")?.let { runCatching { Side.valueOf(it) }.getOrNull() }
        if (move != null && by != null) {
            return MoveText.describe(
                MoveInfo(
                    side = by,
                    move = move,
                    power = (getLong("lastPower") ?: 0).toInt(),
                    sum = (getLong("lastSum") ?: 0).toInt(),
                    boom = getBoolean("lastBoom") ?: false,
                    splitsLeft = (getLong("lastLeft") ?: 0).toInt(),
                    blocked = getBoolean("lastBlocked") ?: false,
                ),
            )
        }
        val ko = getString("lastDesc") ?: ""
        return if (Lang.isKo) ko else getString("lastDescEn") ?: ko
    }

    private fun DocumentSnapshot.toGame(): OnlineGame {
        fun sets(field: String): List<Int> =
            (get(field) as? List<*>)?.map { (it as Number).toInt() } ?: listOf(1, 1)
        return OnlineGame(
            id = id,
            catUid = getString("catUid") ?: "",
            hamUid = getString("hamUid") ?: "",
            catName = getString("catName") ?: tr("고양이", "Cat", zh = "猫咪", hi = "बिल्ली", es = "Gato", fr = "Chat", ar = "قطة", de = "Katze", pt = "Gato", ru = "Котик", ja = "ネコ", th = "แมว", vi = "Mèo", id = "Kucing", tw = "貓咪"),
            hamName = getString("hamName") ?: tr("햄스터", "Hamster", zh = "仓鼠", hi = "हैम्स्टर", es = "Hámster", fr = "Hamster", ar = "هامستر", de = "Hamster", pt = "Hamster", ru = "Хомяк", ja = "ハムスター", th = "แฮมสเตอร์", vi = "Hamster", id = "Hamster", tw = "倉鼠"),
            catScore = (getLong("catScore") ?: 0).toInt(),
            hamScore = (getLong("hamScore") ?: 0).toInt(),
            board = Board(
                cat = sets("cat"),
                ham = sets("ham"),
                catSplits = (getLong("catSplits") ?: GameLogic.MAX_SPLITS.toLong()).toInt(),
                hamSplits = (getLong("hamSplits") ?: GameLogic.MAX_SPLITS.toLong()).toInt(),
                catRevives = (getLong("catRevives") ?: 0).toInt(),
                hamRevives = (getLong("hamRevives") ?: 0).toInt(),
                catWraps = (getLong("catWraps") ?: 0).toInt(),
                hamWraps = (getLong("hamWraps") ?: 0).toInt(),
            ),
            turn = getString("turn")?.let { Side.valueOf(it) } ?: Side.CAT,
            finished = getString("status") == "finished",
            winner = getString("winner")?.let { Side.valueOf(it) },
            reason = getString("reason") ?: "",
            lastDesc = lastMoveText(),
            explodedSide = getString("explodedSide")?.let { Side.valueOf(it) },
            explodedIndex = (getLong("explodedIndex") ?: -1).toInt(),
            moveNo = (getLong("moveNo") ?: 0).toInt(),
            lastMove = getString("lastMove")?.let { Move.decode(it) },
            lastBy = getString("lastBy")?.let { runCatching { Side.valueOf(it) }.getOrNull() },
            lastLucky = getBoolean("lastLucky") ?: false,
            lastCoins = (getLong("lastCoins") ?: 0).toInt(),
            lastBoxSave = getBoolean("lastBoxSave") ?: false,
            lastNineLife = getBoolean("lastNineLife") ?: false,
            lastNineLeft = getLong("lastNineLeft")?.toInt() ?: -1,
            lastBoxWraps = getLong("lastBoxWraps")?.toInt() ?: -1,
            catStreak = (getLong("catStreak") ?: 0).toInt(),
            hamStreak = (getLong("hamStreak") ?: 0).toInt(),
            rabbitStreak = (getLong("rabbitStreak") ?: 0).toInt(),
            rabbitCoins = (getLong("rabbitCoins") ?: 0).toInt(),
            unicornCoins = (getLong("unicornCoins") ?: 0).toInt(),
            catCoins = (getLong("catCoins") ?: 0).toInt(),
            hamCoins = (getLong("hamCoins") ?: 0).toInt(),
            catShield = getBoolean("catShield") ?: false,
            hamShield = getBoolean("hamShield") ?: false,
            catMorph = getBoolean("catMorph") ?: false,
            hamMorph = getBoolean("hamMorph") ?: false,
            catMorphed = getBoolean("catMorphed") ?: false,
            hamMorphed = getBoolean("hamMorphed") ?: false,
            catFx = (get("catFx") as? List<*>).orEmpty().mapNotNull { Animal.of(it as? String) },
            hamFx = (get("hamFx") as? List<*>).orEmpty().mapNotNull { Animal.of(it as? String) },
            hintUsed = getBoolean("hintUsed") ?: false,
            hintMove = getString("hintMove")?.let { Move.decode(it) },
            treasureCoins = (getLong("treasureCoins") ?: 0).toInt(),
            santaCoins = (getLong("santaCoins") ?: 0).toInt(),
            crownCoins = (getLong("crownCoins") ?: 0).toInt(),
            spaceStars = (getLong("spaceStars") ?: 0).toInt(),
            spacePotions = (getLong("spacePotions") ?: 0).toInt(),
            pirateCoins = (getLong("pirateCoins") ?: 0).toInt(),
            pirateMap = (getLong("pirateMap") ?: 0).toInt(),
            strayCoins = (getLong("strayCoins") ?: 0).toInt(),
            spyLoot = (get("spyLoot") as? List<*>).orEmpty().mapNotNull { Animal.of(it as? String) },
            nightCoins = (getLong("nightCoins") ?: 0).toInt(),
            treasurePotions = (getLong("treasurePotions") ?: 0).toInt(),
            turnStartedAt = getLong("turnStartedAt") ?: System.currentTimeMillis(),
            catDelta = getLong("catDelta")?.toInt(),
            hamDelta = getLong("hamDelta")?.toInt(),
            catBonus = (getLong("catBonus") ?: 0).toInt(),
            hamBonus = (getLong("hamBonus") ?: 0).toInt(),
            catSkin = Animal.of(getString("catSkin")),
            hamSkin = Animal.of(getString("hamSkin")),
            // 예전 서버는 시계 햄스터를 모습 칸(catSkin)에 넣었음
            catClock = if (contains("catClock")) Animal.of(getString("catClock"))?.takeIf { it.consumable } else Animal.of(getString("catSkin"))?.takeIf { it.consumable },
            hamClock = if (contains("hamClock")) Animal.of(getString("hamClock"))?.takeIf { it.consumable } else Animal.of(getString("hamSkin"))?.takeIf { it.consumable },
            catTurnMs = getLong("catTurnMs") ?: TURN_LIMIT_MS,
            hamTurnMs = getLong("hamTurnMs") ?: TURN_LIMIT_MS,
            vsAi = getString("vsAi")?.let { v -> AiLevel.entries.firstOrNull { it.name == v } },
            catCountry = getString("catCountry"),
            hamCountry = getString("hamCountry"),
            catBoost = getBoolean("catBoost") ?: false,
            hamBoost = getBoolean("hamBoost") ?: false,
            vsFriend = getBoolean("vsFriend") ?: false,
            rated = getBoolean("rated") ?: false,
            fromMatch = getBoolean("fromMatch") ?: false,
            stage = getLong("stage")?.toInt(),
            stageCoins = (getLong("stageCoins") ?: 0).toInt(),
            stagePotions = (getLong("stagePotions") ?: 0).toInt(),
            stageWraps = (getLong("stageWraps") ?: 0).toInt(),
            catLand = getBoolean("catLand") ?: false,
            hamLand = getBoolean("hamLand") ?: false,
        )
    }

    companion object {
        /** functions/src/index.ts 의 region과 같아야 합니다. */
        const val REGION = "asia-northeast3"
        const val START_SCORE = 1000
        const val WIN_POINTS = 30
        const val LOSE_POINTS = 10
        /** 패배 후 보상형 광고를 보면 돌려받는 점수 (functions/src/index.ts의 AD_REFUND_POINTS와 같게) */
        const val AD_REFUND_POINTS = 8
        const val TURN_LIMIT_MS = 20_000L
        /** 서버의 시간 판정 여유(2초)보다 조금 길게 */
        const val TIMEOUT_GRACE_MS = 2_500L
        /**
         * 랜덤 매칭 중 서버 호출 간격 ("아직 기다리는 중" 신호 + 상대 찾기).
         * 잡히는 건 대기열 문서 실시간 구독으로 바로 알기 때문에 길어도 됨 (서버의 QUEUE_STALE_MS 15초보다 충분히 짧게)
         */
        private const val MATCH_POLL_MS = 3_000L
        /** AI 차례가 이보다 오래 이어지면 서버에 이어서 두게 함 (서버 기준 6초보다 조금 길게) */
        const val AI_STUCK_MS = 8_000L
        /** 매칭 호출이 일시적 오류로 실패했을 때 이어서 다시 해 보는 횟수와 간격 (0.7초, 1.4초 뒤) */
        private const val MATCH_RETRIES = 2
        private const val MATCH_RETRY_MS = 700L
        private val TEMPORARY_CODES = setOf(
            FirebaseFunctionsException.Code.INTERNAL,
            FirebaseFunctionsException.Code.UNAVAILABLE,
            FirebaseFunctionsException.Code.DEADLINE_EXCEEDED,
        )
        /** 이 시간 안에 사람 상대가 없으면 AI와 대결 */
        const val MATCH_TIMEOUT_MS = 10_000L
        /** 🔁 AI 대전으로 넘어간 뒤에도 사람 상대를 찾는 시간 (매칭 버튼을 누른 때부터) */
        const val MATCH_BACKGROUND_MS = 10 * 60_000L
        /** 그동안 서버에 "아직 기다려요"를 보내는 간격 (서버는 15초 소식이 없으면 대기열에서 뺌) */
        const val MATCH_BACKGROUND_POLL_MS = 5_000L
        /** 랭킹 목록에 보여줄 인원 */
        const val LEADERBOARD_SIZE = 100
        /** 친구 대전 점수 (functions/src/friend.ts와 같게) */
        const val FRIEND_WIN_POINTS = 30
        const val FRIEND_LOSE_POINTS = 10
        const val FRIEND_RATED_PER_DAY = 5
        /** 친구를 기다리는 최대 시간 (서버 FRIEND_ROOM_TTL_MS와 같게) */
        const val FRIEND_WAIT_MS = 10 * 60_000L
        /** 👥 친구 최대 수 · 대전 요청 유효 시간 (서버 social.ts와 같게) */
        const val MAX_FRIENDS = 30
        const val GIFT_POINTS = 3
        const val CHALLENGE_TTL_MS = 60_000L
        /** 출석 7일 보상 💰 (functions/src/rewards.ts CHECKIN_COINS와 같게). 7일째는 💖도 */
        val CHECKIN_COINS = listOf(20, 20, 30, 30, 50, 50, 100)
        /** 첫 구매 2배 기간: 가입 후 7일 (functions/src/catalog.ts FIRST_BUY_WINDOW_MS와 같게) */
        const val FIRST_BUY_WINDOW_MS = 7 * 86_400_000L

        /** 첫 구매 2배가 끝나기까지 남은 시간 (ms). 이미 샀거나 기간이 지났으면 null */
        fun firstBuyLeftMs(p: Profile?, now: Long = System.currentTimeMillis()): Long? {
            if (p == null || p.firstBuyDone) return null
            val joined = p.createdAt ?: return null
            return (joined + FIRST_BUY_WINDOW_MS - now).takeIf { it > 0 }
        }
        /** 광고 보고 물약: 하루 최대 */
        const val POTION_ADS_PER_DAY = 3

        /** 미션 순서 (서버 rewards.ts MISSION_IDS와 같아야 함) */
        val MISSION_IDS = listOf("PLAY3", "WIN2", "RANDOM1", "GIFT3")
        /** 오늘의 미션 3개를 모두 받으면 추가 점수 */
        const val MISSION_ALL_BONUS = 30

        /** 오늘 나오는 미션 3가지 (4가지 중): 서버 dailyMissions와 같은 식 — (uid+날짜) 글자 코드 합 % 4 번째가 빠짐 */
        fun dailyMissions(uid: String, day: String): List<String> {
            val skip = (uid + day).sumOf { it.code } % MISSION_IDS.size
            return MISSION_IDS.filterIndexed { i, _ -> i != skip }
        }

        /** 한국 시간 기준 이번 달 (서버 monthKey와 같게: "2026-12") */
        fun monthKey(now: Long = System.currentTimeMillis()): String {
            val c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Seoul"), java.util.Locale.US).apply { timeInMillis = now }
            return String.format(java.util.Locale.US, "%d-%02d", c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1)
        }

        /** 🐈‍⬛ 아홉목숨냥: 이번 달에 남은 목숨 (서버 livesLeft와 같게) */
        fun livesLeft(p: Profile, now: Long = System.currentTimeMillis()): Int =
            if (p.nineMonth != monthKey(now)) com.bubble.game.game.Shop.NINE_LIVES
            else (com.bubble.game.game.Shop.NINE_LIVES - p.nineUsed).coerceAtLeast(0)

        /** 한국 시간 오늘 (서버 dayKey와 같게) */
        fun today(now: Long = System.currentTimeMillis()): String =
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Seoul") }
                .format(java.util.Date(now))

        private val adjectives = listOf("말랑", "몽글", "졸린", "배고픈", "용감한", "수줍은", "통통", "보송", "새침한", "씩씩한")
        private val animals = listOf("고양이", "햄스터", "냥이", "햄찌", "치즈냥", "골든햄")
        private val adjectivesEn = listOf("Fluffy", "Sleepy", "Hungry", "Brave", "Shy", "Chubby", "Bouncy", "Sassy", "Cozy", "Zippy")
        private val animalsEn = listOf("Cat", "Hammy", "Kitty", "Paws", "Whisker", "Nibbles")

        /** 첫 로그인 닉네임 (화면 언어에 맞춰 한국어/영어) */
        fun randomNickname(): String =
            if (Lang.isKo) adjectives.random() + animals.random() + Random.nextInt(10, 100)
            else adjectivesEn.random() + animalsEn.random() + Random.nextInt(10, 100)
    }
}

/** 출석 보상 결과 */
data class CheckinResult(val day: Int, val coins: Int, val potion: Boolean, val panda: Int, val harvest: Int = 0, val sebae: Int = 0)

/** 🛠 관리자 화면에서 고친 사용자 */
data class AdminUser(val uid: String, val name: String, val score: Int, val coins: Int, val potions: Int, val banned: Boolean = false)

/** 🛠 관리자 화면의 신고 묶음 (대상 한 명) */
/** 📊 상점 판매 한 줄: 산 개수 · 구매 건수 · 쓴 💰 · 쓴 점수 */
data class SaleStat(val qty: Long, val orders: Long, val coins: Long, val score: Long)

/** 💳 현금 결제 한 줄: 건수 · 그중 환불 */
data class PaidStat(val n: Long, val refunded: Long)

/** 📈 하루 상점 판매 */
data class SaleDay(val day: String, val orders: Long, val coins: Long, val score: Long)

/**
 * 🛠 관리자 📊 판매 통계. items·paid는 기간("today" · "week" · "month" · "all") → 상품 → 값.
 * since: 상점 판매 기록이 시작된 날 (없으면 null). owners: 지금 가진 사람 수 (땅 · 유료 스킨)
 */
data class AdminSales(
    val today: String,
    val since: String?,
    val items: Map<String, Map<String, SaleStat>>,
    val paid: Map<String, Map<String, PaidStat>>,
    val stores: Map<String, Long>,
    val owners: Map<String, Long>,
    val days: List<SaleDay>,
)

data class AdminReport(
    val uid: String,
    /** 지금 닉네임 */
    val name: String,
    /** 신고 당시 닉네임 */
    val reportedName: String,
    /** 사유별 건수: name · cheat · abuse · other */
    val reasons: Map<String, Int>,
    /** 서로 다른 신고자 수 */
    val reporters: Int,
    val lastAt: Long,
    val gameIds: List<String>,
    val score: Int?,
    val banned: Boolean,
    val exists: Boolean,
    /** 로그인 이메일 (관리자만 봄) */
    val email: String?,
)
