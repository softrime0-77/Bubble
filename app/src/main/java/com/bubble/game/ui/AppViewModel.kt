package com.bubble.game.ui

import com.bubble.game.i18n.tr

import android.app.Application
import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bubble.game.ads.AdManager
import com.bubble.game.analytics.Track
import com.bubble.game.billing.BillingManager
import com.bubble.game.data.Country
import com.bubble.game.data.GoogleSignIn
import com.bubble.game.data.Invite
import com.bubble.game.data.OnlineGame
import com.bubble.game.data.OnlineRepository
import com.bubble.game.data.Profile
import com.bubble.game.data.RankRow
import com.bubble.game.data.ServerException
import com.bubble.game.data.WeeklyRanking
import com.bubble.game.data.IncomingChallenge
import com.bubble.game.data.Social
import com.bubble.game.data.SocialPlayer
import com.bubble.game.game.Ai
import com.bubble.game.game.AiLevel
import com.bubble.game.game.Animal
import com.bubble.game.game.Board
import com.bubble.game.game.GameLogic
import com.bubble.game.game.Move
import com.bubble.game.game.Rank
import com.bubble.game.game.Tier
import com.bubble.game.game.Side
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface Screen {
    data object Lobby : Screen
    data class Matching(val startedAt: Long) : Screen
    /** 친구 대전: 링크를 보내고 친구를 기다리는 중 (code가 null이면 방 만드는 중) */
    data class FriendWait(
        val code: String?,
        val startedAt: Long,
        /** ⚔️ 대전 요청이면 상대 닉네임 (링크 공유 대신 "수락을 기다리는 중") */
        val target: String? = null,
        val waitMs: Long = OnlineRepository.FRIEND_WAIT_MS,
    ) : Screen
    data object Game : Screen
    data object Shop : Screen
}

/** 터짐 애니메이션을 한 번만 틀기 위한 표식. */
data class Explosion(val side: Side, val index: Int, val id: Int)

/** 방울이 날아가 부딪히는 효과를 한 번만 틀기 위한 표식: [side]가 [from] 방울로 (상대 or 자기) [to] 방울을 침 */
data class Shot(
    val side: Side, val from: Int, val toOpponent: Boolean, val to: Int, val id: Int, val kind: ShotKind = ShotKind.ADD,
    /** 🐈‍⬛ 부활물약 대신 아홉목숨냥 목숨으로 부활했는지 · 쓰고 남은 목숨 (모르면 -1) */
    val nine: Boolean = false, val nineLeft: Int = -1,
)

/** 효과 종류: 더하기(날아가 치기) · 분할(가위로 잘라 옆으로 보내기) · 부활(물약) */
enum class ShotKind { ADD, SPLIT, REVIVE }

/** 수 하나를 효과 표식으로 (분할은 빈 옆 방울로, 부활은 그 자리) */
fun shotOf(side: Side, move: Move, id: Int): Shot = when (move) {
    is Move.Add -> Shot(side, move.from, move.toOpponent, move.to, id)
    is Move.Split -> Shot(side, move.from, false, 1 - move.from, id, ShotKind.SPLIT)
    is Move.Revive -> Shot(side, move.index, false, move.index, id, ShotKind.REVIVE)
}

/** 💰 복냥이 효과가 터짐: [side]가 상대 [to] 방울을 쳐서 💰 +1 */
/** 동전이 튀어나올 방울: 공격이면 맞은 상대 방울, [own]이면 내 방울 (🧶 털실냥 분할) */
/** 📦 상자냥이 막은 뽁뽁이를 챙김: [side] 막은 쪽, [index] 막은 방울, [wraps] 그대로인 보유 뽁뽁이 (모르면 -1) */
data class BoxSave(val side: Side, val index: Int, val id: Int, val wraps: Int = -1)

data class LuckyHit(val side: Side, val to: Int, val id: Int, val coins: Int = 1, val own: Boolean = false)

/** 출석 보상 받은 결과 (축하 팝업용) */
data class CheckinReward(val day: Int, val coins: Int, val potion: Boolean, val panda: Int = 0, val harvest: Int = 0, val sebae: Int = 0)

/** 미션 보상 받은 결과 (축하 팝업용) */
data class MissionReward(val label: String, val coins: Int)

data class GameUi(
    val online: Boolean,
    val board: Board = Board(),
    val mySide: Side = Side.CAT,
    val turn: Side = Side.CAT,
    val myName: String = tr("나", "Me", zh = "我", hi = "मैं", es = "Yo", fr = "Moi", ar = "أنا", de = "Ich", pt = "Eu", ru = "Я", ja = "自分", th = "ฉัน", vi = "Tôi", id = "Aku", tw = "我"),
    val opponentName: String = tr("상대", "Opponent", zh = "对手", hi = "विरोधी", es = "Rival", fr = "Adversaire", ar = "الخصم", de = "Gegner", pt = "Rival", ru = "Соперник", ja = "相手", th = "คู่แข่ง", vi = "Đối thủ", id = "Lawan", tw = "對手"),
    val opponentScore: Int? = null,
    val finished: Boolean = false,
    val winner: Side? = null,
    val reason: String = "",
    val log: List<String> = emptyList(),
    val explosion: Explosion? = null,
    /** 마지막으로 둔 "더하기" 수 (방울이 날아가는 효과) */
    val lastShot: Shot? = null,
    /** 마지막 💰 복냥이 효과 (동전이 튀어나오는 효과) */
    val lucky: LuckyHit? = null,
    /** 📦 마지막으로 상자냥이 뽁뽁이를 챙긴 일 (가운데 카드로 보여줌) */
    val boxSave: BoxSave? = null,
    val turnDeadline: Long? = null,
    val scoreDelta: Int? = null,
    /** scoreDelta 중 계급 보너스 */
    val scoreBonus: Int = 0,
    /** 🐰 내가 연승 토끼로 이겼을 때: 이번 판으로 된 연승과 받은 💰 */
    val rabbitStreak: Int = 0,
    val rabbitCoins: Int = 0,
    /** 🦄 내가 유니콘으로 이겼을 때 받은 💰 */
    val unicornCoins: Int = 0,
    /** 🛡️ 내가 기사의 방패로 점수를 지켰는지 / 시작할 때 오늘 방패가 남아 있었는지 */
    val myShield: Boolean = false,
    val shieldReady: Boolean = false,
    /** 🎭 변신 햄스터로 들어왔는지 / 첫 수를 두고 변신을 마쳤는지 */
    val myMorph: Boolean = false,
    val opponentMorph: Boolean = false,
    val myMorphed: Boolean = false,
    val opponentMorphed: Boolean = false,
    /** 이번 판에 내 캐릭터(복냥이·아기 용)로 받은 💰 합계 */
    val gameCoins: Int = 0,
    /** 서버가 수를 거절했을 때 등 잠깐 보여줄 안내 문구. */
    val notice: String? = null,
    val busy: Boolean = false,
    /** 장착한 동물 캐릭터 (null이면 기본 고양이/햄스터) */
    val mySkin: Animal? = null,
    val opponentSkin: Animal? = null,
    /** ⏱ 이번 판에 쓴 시계 햄스터 (장착 캐릭터와 따로: 시작 알림 · 승리 효과에 한 겹 더) */
    val myClock: Animal? = null,
    val opponentClock: Animal? = null,
    /** 🐰 연승 토끼 리본 수 */
    val myRibbons: Int = 0,
    val opponentRibbons: Int = 0,
    /** 이번 차례의 제한 시간(초) */
    val turnSec: Int? = null,
    /** AI 대전 난이도 (로컬 연습이든 점수가 걸린 서버 대전이든) */
    val aiLevel: AiLevel? = null,
    /** 🎓 튜토리얼 단계 (0~3 = 손가락 안내 중, 4 = 끝). null이면 튜토리얼 아님 */
    val tutorial: Int? = null,
    /** 온라인 게임 ID (VS 소개 화면을 게임마다 한 번 띄우는 데 씀) */
    val gameId: String? = null,
    /** 양쪽 나라 (ISO 2글자) */
    val myCountry: String? = null,
    val opponentCountry: String? = null,
    /** 🚩 독립 햄스터 (🌈 땅 주인)인지: VS 입장 연출 · 깃발 자국 */
    val myLand: Boolean = false,
    val opponentLand: Boolean = false,
    /** 내 점수 (VS 화면의 계급 표시용) */
    val myScore: Int? = null,
    /** 랜덤 매칭에서 10초 동안 상대가 없어 AI로 넘어온 게임 */
    val fallbackAi: Boolean = false,
    /** 서버가 확인한 "매칭에서 넘어온 AI 대전": 져도·나가도 감점 없음 */
    val noLossPenalty: Boolean = false,
    /** 🗺️ 햄스터 모험 스테이지 번호 (아니면 null)와 처음 이겨서 받은 💰 · 💖 */
    val stage: Int? = null,
    val stageCoins: Int = 0,
    val stagePotions: Int = 0,
    val stageWraps: Int = 0,
    /** 시작할 때 VS 소개 화면을 띄울지 (직접 고른 AI 대전은 바로 시작) */
    val showIntro: Boolean = true,
    /** 이번 판에 내가 ×3 부스터를 썼는지 */
    val myBoost: Boolean = false,
    /** 친구 대전 / 그중 점수가 걸린 판 (같은 친구와 하루 5판까지) */
    val friend: Boolean = false,
    val friendRated: Boolean = false,
    /** 👋 이모지를 주고받을 수 있는 판 (사람끼리 온라인 대전) */
    val canEmote: Boolean = false,
    val myEmote: EmoteShow? = null,
    val opponentEmote: EmoteShow? = null,
    /** 🔇 상대 이모지 끄기 (이번 판만) */
    val emotesMuted: Boolean = false,
    /** 🎓 튜토리얼 첫 단계: 💬로 상대에게 👋 인사하기 (보내면 연습 친구가 답하고 방울 안내로 넘어감) */
    val tutorialGreet: Boolean = false,
    /** 이 판에서 내게 적용되는 캐릭터 효과 (지금 캐릭터 + 👯 쌍둥이가 고른 것) */
    val myFx: List<Animal> = emptyList(),
    val opponentFx: List<Animal> = emptyList(),
    /** 🔮 이번 판에 예언을 썼는지, 지금 보여줄 힌트 (내가 수를 두면 사라짐) */
    val hintUsed: Boolean = false,
    val hint: Move? = null,
    /** 📦 이긴 판에 보물상자에서 받은 것 */
    val treasureCoins: Int = 0,
    val treasurePotions: Int = 0,
    /** 🎅 이긴 판에 산타의 선물로 받은 💰 */
    val santaCoins: Int = 0,
    /** 👑 왕의 하사금 💰 · 🌌 별 조각 ⭐와 💖 · 🏴‍☠️ 약탈 💰 (이긴 판) */
    val crownCoins: Int = 0,
    val spaceStars: Int = 0,
    val spacePotions: Int = 0,
    val pirateCoins: Int = 0,
    val pirateMap: Int = 0,
    /** 🍼 진 판에 받은 길냥이 동냥 💰 · 🕶️ 이긴 판에 훔친 효과 */
    val strayCoins: Int = 0,
    val spyLoot: List<Animal> = emptyList(),
    /** 🌙 이긴 판에 받은 밤냥이 💰 */
    val nightCoins: Int = 0,
) {
    /** 🔮 예언을 쓸 수 있는 판 (점수가 걸린 AI 대전 + 예언 효과) */
    val canOracle: Boolean get() = scoredAi && stage == null && !finished && Animal.ORACLE in myFx

    /** 서버에서 진행하는 점수 걸린 AI 대전 */
    val scoredAi: Boolean get() = online && aiLevel != null
    val myTurn: Boolean get() = !finished && !busy && turn == mySide
}

data class LobbyUi(
    val loading: Boolean = true,
    /** 🎓 튜토리얼 끝에 상점으로 들어왔으면 상점 맨 위에 캐릭터 안내 */
    val shopTour: Boolean = false,
    val onlineAvailable: Boolean = false,
    val needsLogin: Boolean = false,
    /** 🎓 로그인 전에 튜토리얼을 이미 했음 → 로그인 뒤 튜토리얼을 또 권하지 않음 */
    val guestTutorialUsed: Boolean = false,
    /** 🎓 튜토리얼 결과를 서버에 알리는 중 (보상 축하가 곧 뜰 수 있어 로비 안내는 기다림) */
    val tutorialSaving: Boolean = false,
    val error: String? = null,
    /** 잠깐 보여줄 안내 (예: 광고 보상 처리 중). */
    val info: String? = null,
    /** 계급이 올랐을 때 축하 화면을 띄울 점수 */
    val rankUpScore: Int? = null,
    /** 계급이 내려갔을 때 안내 팝업: (예전 계급, 지금 점수) */
    val rankDown: Pair<Tier, Int>? = null,
    /** 상점 구매/장착 처리 중 */
    val shopBusy: Boolean = false,
    /** 출석 완료 축하 팝업 */
    val checkin: CheckinReward? = null,
    /** 미션 완료 축하 팝업 */
    val mission: MissionReward? = null,
    /** 가입 환영 팝업: ("new" / "returning" / "admin", 시작 점수) */
    val welcome: Pair<String, Int>? = null,
    /** 동시 접속자 수 (관리자만) */
    val onlineCount: Int? = null,
    val profile: Profile? = null,
    val leaderboard: List<Profile> = emptyList(),
    /** 내 순위 (TOP 100 밖이면 아래에 내 위아래 2명을 따로 보여줌) */
    val myRank: Int? = null,
    val aroundMe: List<RankRow> = emptyList(),
    /** 로비 랭킹 탭: true 📅 주간 (기본) · false 🏆 누적 */
    val weeklyTab: Boolean = true,
    /** 📅 주간 랭킹 (null이면 아직 못 불러옴) */
    val weekly: WeeklyRanking? = null,
    /** 🔔 주간 랭킹 마감 알림을 받는 중 (켜 둠 + 알림 권한) */
    val pushOn: Boolean = false,
    /** 👥 친구 · 받은 친구 요청 · 최근 대전 5판 (null이면 아직 못 불러옴) */
    val social: Social? = null,
    /** 🎁 친구 선물 팝업을 띄울지 (설정에서 켜고 끔) */
    val giftPopupOn: Boolean = true,
    /** 이번 접속에서 선물 팝업을 이미 닫았는지 (닫으면 다음 접속 때 다시 뜸) */
    val giftPopupClosed: Boolean = false,
    /** 친구 찾기 결과 (null이면 아직 안 찾음) */
    val search: List<SocialPlayer>? = null,
    val socialBusy: Boolean = false,
    /** ⚔️ 나에게 온 대전 요청들 (만료된 것은 화면에서 거름) */
    val challenges: List<IncomingChallenge> = emptyList(),
    /** 🌈 땅을 사서 독립! 엔딩 컷 */
    val landEnding: Boolean = false,
    /** 🔁 AI 대전·로비에 있는 동안에도 사람 상대를 찾는 중이면 그 마감 시각 (null이면 안 찾음) */
    val bgMatchUntil: Long? = null,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private companion object {
        /** 로비에 있을 때 랭킹 새로고침 간격 */
        const val LEADERBOARD_REFRESH_MS = 60_000L

        /** 로그인 전 튜토리얼 상태 (prefs "guestTutorial"): 시작함 · 건너뜀 · 끝까지 함 · 계정에 반영함 */
        const val GUEST_STARTED = "started"
        const val GUEST_SKIPPED = "skipped"
        const val GUEST_DONE = "done"
        const val GUEST_USED = "used"
    }

    private val repo = OnlineRepository(app)

    private val _screen = MutableStateFlow<Screen>(Screen.Lobby)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _lobby = MutableStateFlow(LobbyUi(onlineAvailable = repo.available))
    val lobby: StateFlow<LobbyUi> = _lobby.asStateFlow()

    private val _game = MutableStateFlow(GameUi(online = false))
    val game: StateFlow<GameUi> = _game.asStateFlow()

    private var uid: String? = null
    /** 앱이 화면에 보이는지 (MainActivity onStart/onStop). 내려가면 바로 오프라인으로 */
    @Volatile private var foreground = true
    /** 이미 수락/거절한 대전 요청 (목록에서 바로 숨김) */
    private val dismissedChallenges = mutableSetOf<String>()
    private var socialJob: Job? = null

    /** 상대에게 보여줄 내 나라 */
    private val country: String? by lazy { Country.detect(getApplication()) }
    private var matchJob: Job? = null
    private var gameJob: Job? = null
    private var onlineGameId: String? = null

    private var sessionJob: Job? = null
    private var lastRank: Tier? = null

    // ---------- 📜 프롤로그 (처음 실행할 때 한 번, 로비에서 다시 보기) ----------

    private val prefs = app.getSharedPreferences("bubble_prefs", android.content.Context.MODE_PRIVATE)
    init {
        _lobby.update { it.copy(giftPopupOn = prefs.getBoolean("giftPopupOn", true)) }
        Track.init(app)
        // 📊 대전 한 판이 끝날 때마다 한 번 (튜토리얼은 빼고)
        viewModelScope.launch {
            var wasFinished = true
            _game.collect { g ->
                if (g.finished && !wasFinished && g.tutorial == null) {
                    val mode = when {
                        g.friend -> "friend"
                        !g.online -> "ai_practice"
                        g.stage != null -> "stage"
                        g.aiLevel != null -> "ai_rated"
                        else -> "random"
                    }
                    val result = when (g.winner) { null -> "none"; g.mySide -> "win"; else -> "lose" }
                    Track.battleEnd(mode, result, g.reason)
                }
                wasFinished = g.finished
            }
        }
    }

    private val _prologue = MutableStateFlow(!prefs.getBoolean("prologueSeen", false))
    val prologue: StateFlow<Boolean> = _prologue.asStateFlow()

    fun showPrologue() {
        _prologue.value = true
    }

    /** 📊 처음 켰을 때만 기록 (설정의 "📜 이야기"로 다시 보는 건 빼고) */
    fun onProloguePage(page: Int) { if (!prefs.getBoolean("prologueSeen", false)) Track.prologuePage(page) }

    fun skipPrologue(page: Int) {
        if (!prefs.getBoolean("prologueSeen", false)) Track.prologueSkip(page)
        finishPrologue()
    }

    fun finishPrologue() {
        val firstRun = !prefs.getBoolean("prologueSeen", false)
        _prologue.value = false
        prefs.edit().putBoolean("prologueSeen", true).apply()
        // 🎓 처음 켰고 아직 로그인 전이면 로그인보다 튜토리얼 먼저 (친구 대전 링크로 들어왔으면 로그인부터)
        if (firstRun && uid == null && guestTutorial == null && pendingBattle == null) {
            setGuestTutorial(GUEST_STARTED)
            startTutorial()
        }
    }

    // ---------- 🎓 로그인 전에 한 튜토리얼 (폰에 기억해 두었다가 로그인하면 서버에 알리고 보상) ----------

    private val guestTutorial: String? get() = prefs.getString("guestTutorial", null)

    private val _guestReward = MutableStateFlow(guestTutorial == GUEST_DONE)
    /** 로그인하면 받을 튜토리얼 보상이 있는지 (로그인 카드에 안내) */
    val guestReward: StateFlow<Boolean> = _guestReward.asStateFlow()

    private fun setGuestTutorial(v: String) {
        prefs.edit().putString("guestTutorial", v).apply()
        _guestReward.value = v == GUEST_DONE
    }

    /** 로그인 뒤: 로그인 전에 끝낸(또는 건너뛴) 튜토리얼을 이 계정에 반영. 보상은 서버가 계정당 한 번만 줌 */
    private suspend fun claimGuestTutorial() {
        val state = guestTutorial
        if (state != GUEST_DONE && state != GUEST_SKIPPED) return
        // 실패하면 기록을 남겨 두고 다음에 접속할 때 다시
        val got = try {
            repo.finishTutorial(state == GUEST_DONE)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            return
        }
        setGuestTutorial(GUEST_USED)
        if (!got) return
        // 환영 팝업에 가리지 않게 닫힌 뒤에 보상 축하
        _lobby.first { it.welcome == null }
        showTutorialReward()
    }

    // ---------- 🧭 로비 안내 (처음 한 번) · 📅 출석 팝업 (하루 한 번) ----------

    private val _lobbyTour = MutableStateFlow(!prefs.getBoolean("lobbyTourSeen", false))
    /** 로비 안내를 아직 안 봤는지 */
    val lobbyTour: StateFlow<Boolean> = _lobbyTour.asStateFlow()

    /** 로비 안내 끝 (또는 건너뛰기). [play]면 바로 랜덤 매칭 */
    fun finishLobbyTour(play: Boolean) {
        if (!_lobbyTour.value) return
        _lobbyTour.value = false
        prefs.edit().putBoolean("lobbyTourSeen", true).apply()
        Track.lobbyTour(if (play) "play" else "skip")
        if (play) startMatching()
    }

    /** 오늘 출석을 아직 안 했고, 이 폰에서 오늘 출석 팝업을 띄운 적도 없으면 true */
    fun checkinPopupDue(): Boolean {
        val p = _lobby.value.profile ?: return false
        val today = OnlineRepository.today()
        return p.checkinDay != today && prefs.getString("checkinPopupDay", null) != today
    }

    fun checkinPopupShown() = prefs.edit().putString("checkinPopupDay", OnlineRepository.today()).apply()

    fun dismissRankUp() = _lobby.update { it.copy(rankUpScore = null) }
    fun dismissRankDown() = _lobby.update { it.copy(rankDown = null) }

    // ---------- 🛠 관리자 ----------

    /** 관리자: 사용자 찾기 (결과는 [onResult], 실패는 오류 문구) */
    fun adminFind(query: String, onResult: (List<com.bubble.game.data.AdminUser>) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(repo.adminFind(query))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(error = e.message) }
            }
        }
    }

    /** 🟢 관리자: 접속자 목록 (지금 접속 중 to 최근 24시간). 실패하면 null */
    fun adminOnline(onResult: (Pair<List<com.bubble.game.data.SocialPlayer>, List<com.bubble.game.data.SocialPlayer>>?) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(repo.adminOnline())
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onResult(null)
            }
        }
    }

    /** 관리자: 점수 · 💰 · 💖 수정 */
    fun adminSet(u: com.bubble.game.data.AdminUser, score: Int, coins: Int, potions: Int) =
        shopAction(tr("🛠 ${u.name} 수정 완료 (점수 $score · 💰 $coins · 💖 $potions)", "🛠 Updated ${u.name} (score $score · 💰 $coins · 💖 $potions)", th = "🛠 อัปเดต ${u.name} แล้ว (คะแนน ${score} · 💰 ${coins} · 💖 ${potions})", vi = "🛠 Đã cập nhật ${u.name} (điểm ${score} · 💰 ${coins} · 💖 ${potions})", id = "🛠 ${u.name} diperbarui (skor ${score} · 💰 ${coins} · 💖 ${potions})", hi = "🛠 ${u.name} अपडेट हुआ (स्कोर ${score} · 💰 ${coins} · 💖 ${potions})", ar = "🛠 تم تحديث ${u.name} (النقاط ${score} · 💰 ${coins} · 💖 ${potions})", zh = "🛠 已更新 ${u.name}（分数 ${score} · 💰 ${coins} · 💖 ${potions}）", es = "🛠 ${u.name} actualizado (puntos ${score} · 💰 ${coins} · 💖 ${potions})", fr = "🛠 ${u.name} mis à jour (score ${score} · 💰 ${coins} · 💖 ${potions})", de = "🛠 ${u.name} aktualisiert (Punkte ${score} · 💰 ${coins} · 💖 ${potions})", pt = "🛠 ${u.name} atualizado (pontos ${score} · 💰 ${coins} · 💖 ${potions})", ru = "🛠 ${u.name} обновлён (очки ${score} · 💰 ${coins} · 💖 ${potions})", ja = "🛠 ${u.name} を更新しました（スコア ${score} · 💰 ${coins} · 💖 ${potions}）", tw = "🛠 已更新 ${u.name}（分數 ${score} · 💰 ${coins} · 💖 ${potions}）")) {
            repo.adminSet(u.uid, score, coins, potions)
        }

    /** 🛠 관리자: 📊 판매 통계 불러오기 */
    fun adminSales(onResult: (com.bubble.game.data.AdminSales) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(repo.adminSales())
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(error = e.message) }
            }
        }
    }

    /** 🛠 관리자: 🚩 신고 목록 불러오기 */
    fun adminReports(onResult: (List<com.bubble.game.data.AdminReport>) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(repo.adminReports())
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(error = e.message) }
            }
        }
    }

    /** 🛠 관리자: 신고를 문제없음으로 처리 */
    fun adminDismiss(uid: String, name: String, then: () -> Unit) =
        shopAction("🛠 $name 신고를 처리했어요 (문제없음)") { repo.adminResolve(uid, "dismissed"); then() }

    /** 🛠 관리자: 닉네임을 Player####로 바꿈 */
    fun adminResetName(uid: String, name: String, then: () -> Unit) =
        shopAction("🛠 $name 닉네임을 Player####로 바꿨어요") { repo.adminRename(uid); then() }

    /** 🛠 관리자: ⛔ 이용 정지 / 해제 */
    fun adminBan(uid: String, name: String, ban: Boolean, then: () -> Unit) =
        shopAction(if (ban) "⛔ $name 이용을 정지했어요" else "✅ $name 정지를 풀었어요") { repo.adminBan(uid, ban); then() }

    /** 🛠 관리자: 🔔 주간 랭킹 알림 테스트 (나에게만) */
    fun adminTestPush() = shopAction(tr("🔔 테스트 알림을 보냈어요. 몇 초 안에 와요", "🔔 Test notification sent", th = "🔔 ส่งการแจ้งเตือนทดสอบแล้ว", vi = "🔔 Đã gửi thông báo thử", id = "🔔 Notifikasi uji terkirim", hi = "🔔 टेस्ट सूचना भेजी गई", ar = "🔔 تم إرسال إشعار تجريبي", zh = "🔔 已发送测试通知", es = "🔔 Notificación de prueba enviada", fr = "🔔 Notification de test envoyée", de = "🔔 Testbenachrichtigung gesendet", pt = "🔔 Notificação de teste enviada", ru = "🔔 Тестовое уведомление отправлено", ja = "🔔 テスト通知を送りました", tw = "🔔 已發送測試通知")) {
        com.bubble.game.push.Push.sync(getApplication())
        repo.testWeeklyPush()
    }

    fun dismissWelcome() = _lobby.update { it.copy(welcome = null) }

    // ---------- 인앱 결제 ----------

    /** 포인트 상품 결제. 서버가 영수증을 확인한 뒤에 점수가 들어옵니다. */
    val billing = com.bubble.game.billing.createStoreBilling(app, viewModelScope) { productId, token ->
        val (ok, amount) = repo.verifyPurchase(productId, token)
        if (ok && productId == BillingManager.REMOVE_ADS) {
            _lobby.update {
                it.copy(info = tr("광고 제거 완료! 이제 전면 광고가 나오지 않아요 🎉", "Ads removed! No more full-screen ads 🎉",
                    zh = "已去除广告！不再显示全屏广告 🎉", hi = "विज्ञापन हटाए गए! अब फ़ुल-स्क्रीन विज्ञापन नहीं 🎉",
                    es = "¡Anuncios eliminados! Ya no verás anuncios a pantalla completa 🎉", fr = "Pubs supprimées ! Plus de pubs plein écran 🎉",
                    ar = "تمت إزالة الإعلانات! لا مزيد من الإعلانات بملء الشاشة 🎉", de = "Werbung entfernt! Keine Vollbild-Werbung mehr 🎉",
                    pt = "Anúncios removidos! Sem mais anúncios em tela cheia 🎉", ru = "Реклама отключена! Больше никаких полноэкранных объявлений 🎉",
                    ja = "広告を削除しました！全画面広告は表示されません 🎉", th = "ลบโฆษณาแล้ว! ไม่มีโฆษณาเต็มจออีก 🎉", vi = "Đã gỡ quảng cáo! Không còn quảng cáo toàn màn hình 🎉", id = "Iklan dihapus! Tak ada lagi iklan layar penuh 🎉", tw = "已去除廣告！不再顯示全螢幕廣告 🎉"))
            }
        } else if (ok && amount > 0) {
            _lobby.update {
                it.copy(
                    info = tr(
                        "결제 완료! 💰 상점 포인트 +$amount 🎉", "Payment complete! 💰 +$amount shop points 🎉",
                        zh = "支付完成！💰 商店积分 +$amount 🎉", hi = "भुगतान पूरा! 💰 +$amount शॉप पॉइंट 🎉",
                        es = "¡Pago completado! 💰 +$amount puntos de tienda 🎉", fr = "Paiement effectué ! 💰 +$amount points boutique 🎉",
                        ar = "تم الدفع! 💰 +$amount من نقاط المتجر 🎉", de = "Zahlung abgeschlossen! 💰 +$amount Shop-Punkte 🎉",
                        pt = "Pagamento concluído! 💰 +$amount pontos da loja 🎉", ru = "Оплата прошла! 💰 +$amount очков магазина 🎉",
                        ja = "購入完了！💰 ショップポイント +$amount 🎉", th = "ชำระเงินเสร็จ! 💰 +${amount} แต้มร้านค้า 🎉", vi = "Thanh toán xong! 💰 +${amount} điểm cửa hàng 🎉", id = "Pembayaran selesai! 💰 +${amount} poin toko 🎉", tw = "付款完成！💰 商店積分 +${amount} 🎉",
                    ),
                )
            }
        }
        ok
    }

    fun buyPoints(activity: android.app.Activity, productId: String) {
        if (!billing.buy(activity, productId)) {
            _lobby.update {
                it.copy(
                    error = tr(
                        "플레이 스토어에서 설치한 앱에서만 구매할 수 있어요", "Purchases are only available in the Play Store version",
                        zh = "仅限从 Play 商店安装的版本购买", hi = "खरीदारी सिर्फ़ Play Store वाले वर्ज़न में उपलब्ध है",
                        es = "Las compras solo están disponibles en la versión de Play Store", fr = "Les achats ne sont possibles que dans la version Play Store",
                        ar = "الشراء متاح فقط في نسخة متجر Play", de = "Käufe sind nur in der Play-Store-Version möglich",
                        pt = "Compras só estão disponíveis na versão da Play Store", ru = "Покупки доступны только в версии из Play Маркета",
                        ja = "購入はPlayストア版でのみ利用できます", th = "ซื้อได้เฉพาะเวอร์ชัน Play Store", vi = "Chỉ mua được trên bản Play Store", id = "Pembelian hanya ada di versi Play Store", tw = "僅限從 Play 商店安裝的版本購買",
                    ),
                )
            }
        }
    }

    // ---------- 친구 추천 ----------

    private var redeemingInvite = false

    /** 초대 링크·설치 정보로 받은 코드. 로그인되어 있으면 바로, 아니면 로그인 후 자동 입력. */
    fun receiveInvite(code: String) {
        Invite.savePending(getApplication(), code)
        _lobby.value.profile?.let { tryRedeemPendingInvite(it) }
    }

    private fun tryRedeemPendingInvite(p: Profile) {
        val app = getApplication<Application>()
        val code = Invite.pending(app) ?: return
        if (p.referred || p.refCode == code) {
            Invite.clearPending(app)
            return
        }
        if (redeemingInvite) return
        redeemingInvite = true
        viewModelScope.launch {
            try {
                repo.redeemReferral(code)
                _lobby.update {
                    it.copy(
                        info = tr(
                            "초대 코드 ${code}가 입력됐어요! 나도 친구도 +30점 🎁", "Invite code ${code} applied! You and your friend both got +30 pts 🎁",
                            zh = "已使用邀请码 ${code}！你和朋友都获得 +30 分 🎁", hi = "इनवाइट कोड ${code} लग गया! आप दोनों को +30 अंक 🎁", es = "¡Código ${code} aplicado! Tú y tu amigo reciben +30 pts 🎁", fr = "Code ${code} appliqué ! Toi et ton ami recevez +30 pts 🎁", ar = "تم تطبيق رمز الدعوة ${code}! حصلت أنت وصديقك على +30 نقطة 🎁", de = "Code ${code} eingelöst! Du und dein Freund bekommt je +30 Pkt 🎁", pt = "Código ${code} aplicado! Você e seu amigo ganharam +30 pts 🎁", ru = "Код ${code} принят! Вы и друг получили по +30 очк. 🎁", ja = "招待コード ${code} を入力しました！自分も友だちも +30点 🎁", th = "ใช้รหัสเชิญ ${code} แล้ว! คุณและเพื่อนได้ +30 แต้มทั้งคู่ 🎁", vi = "Đã dùng mã mời ${code}! Bạn và bạn bè đều được +30 điểm 🎁", id = "Kode undangan ${code} dipakai! Kamu dan temanmu sama-sama dapat +30 poin 🎁", tw = "已使用邀請碼 ${code}！你和朋友都獲得 +30 分 🎁",
                        ),
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(error = e.message) }
            } finally {
                Invite.clearPending(app)
                redeemingInvite = false
            }
        }
    }

    /** 내 추천 코드 불러오기 (없으면 서버가 만듦). */
    fun loadReferralCode() {
        if (_lobby.value.profile?.refCode != null || uid == null) return
        viewModelScope.launch { runCatching { repo.referralCode() } }
    }

    fun redeemReferral(code: String) = shopAction(
        tr(
            "코드를 입력했어요! 나도 친구도 +30점 🎁", "Code applied! You and your friend both got +30 pts 🎁",
            zh = "已使用邀请码！你和朋友都获得 +30 分 🎁", hi = "कोड लग गया! आप और आपके दोस्त दोनों को +30 अंक 🎁", es = "¡Código aplicado! Tú y tu amigo reciben +30 pts 🎁", fr = "Code appliqué ! Toi et ton ami recevez +30 pts 🎁", ar = "تم تطبيق الرمز! حصلت أنت وصديقك على +30 نقطة 🎁", de = "Code eingelöst! Du und dein Freund bekommt je +30 Pkt 🎁", pt = "Código aplicado! Você e seu amigo ganharam +30 pts 🎁", ru = "Код принят! Вы и друг получили по +30 очк. 🎁", ja = "コードを入力しました！自分も友だちも +30点 🎁", th = "ใช้รหัสแล้ว! คุณและเพื่อนได้ +30 แต้มทั้งคู่ 🎁", vi = "Đã dùng mã! Bạn và bạn bè đều được +30 điểm 🎁", id = "Kode dipakai! Kamu dan temanmu sama-sama dapat +30 poin 🎁", tw = "已使用邀請碼！你和朋友都獲得 +30 分 🎁",
        ),
    ) { repo.redeemReferral(code) }

    // ---------- 상점 ----------

    fun openShop() {
        if (_lobby.value.profile != null) _screen.value = Screen.Shop
    }

    fun closeShop() {
        _lobby.update { it.copy(shopTour = false) }
        _screen.value = Screen.Lobby
    }

    /** "POTION" 또는 동물 이름. 점수 검사·차감은 서버가 합니다. */
    fun buy(item: String, label: String, qty: Int = 1) = shopAction(tr("$label 구매 완료! 🎉", "Bought $label! 🎉", zh = "已购买 ${label}！🎉", hi = "$label खरीद लिया! 🎉", es = "¡Compraste $label! 🎉", fr = "$label acheté ! 🎉", ar = "تم شراء $label! 🎉", de = "$label gekauft! 🎉", pt = "Você comprou $label! 🎉", ru = "Куплено: $label! 🎉", ja = "${label}を買いました！🎉", th = "ซื้อ ${label} แล้ว! 🎉", vi = "Đã mua ${label}! 🎉", id = "${label} dibeli! 🎉", tw = "已購買 ${label}！🎉"), com.bubble.game.audio.Music.Sfx.BUY) { repo.buyItem(item, qty) }

    /** 🌈 땅 사기 (점수로만). 성공하면 엔딩 컷. 점수가 크게 줄지만 계급 하락 팝업은 띄우지 않음 */
    fun buyLand() = shopAction(
        tr("🌈 우리 땅이 생겼어요! 햄스터 독립 만세!", "🌈 We have our own land! Hamster independence!",
            zh = "🌈 我们有自己的土地了！仓鼠独立万岁！", ja = "🌈 ぼくらの土地ができた！ハムスター独立ばんざい！", th = "🌈 เรามีดินแดนของเราแล้ว! แฮมสเตอร์ได้อิสรภาพ!", vi = "🌈 Ta đã có vùng đất riêng! Hamster độc lập!", id = "🌈 Kita punya lahan sendiri! Hamster merdeka!", hi = "🌈 हमारी अपनी ज़मीन! हैम्स्टर आज़ाद!", ar = "🌈 صارت لنا أرضنا! استقلال الهامستر!", es = "🌈 ¡Tenemos nuestra propia tierra! ¡Independencia hámster!", fr = "🌈 On a notre propre terre ! Indépendance des hamsters !", de = "🌈 Wir haben unser eigenes Land! Hamster-Unabhängigkeit!", pt = "🌈 Temos nossa própria terra! Independência dos hamsters!", ru = "🌈 У нас своя земля! Хомяки свободны!", tw = "🌈 我們有自己的土地了！倉鼠獨立萬歲！"),
        com.bubble.game.audio.Music.Sfx.BUY,
    ) {
        lastRank = null
        repo.buyItem("LAND")
        lastRank = null
        _lobby.update { it.copy(landEnding = true, rankDown = null) }
    }

    fun showLandEnding() = _lobby.update { it.copy(landEnding = true) }

    fun dismissLandEnding() = _lobby.update { it.copy(landEnding = false, rankDown = null) }

    /** ⏱ 시계 햄스터 적용/해제 (장착 캐릭터와 따로 1개) */
    fun applyClock(clock: Animal?) = shopAction(
        clock?.let { ClockText.appliedToast(it.label) } ?: ClockText.removedToast,
        com.bubble.game.audio.Music.Sfx.EQUIP,
    ) { repo.applyClock(clock) }

    fun equip(animal: Animal?) = shopAction(if (animal == null) tr("기본 캐릭터로 바꿨어요", "Switched back to the default character", zh = "已换回默认角色", hi = "डिफ़ॉल्ट किरदार पर वापस", es = "Volviste al personaje por defecto", fr = "Retour au personnage par défaut", ar = "تمت العودة إلى الشخصية الافتراضية", de = "Zurück zur Standardfigur", pt = "Voltou ao personagem padrão", ru = "Возвращён обычный персонаж", ja = "デフォルトのキャラに戻しました", th = "กลับไปใช้ตัวละครพื้นฐานแล้ว", vi = "Đã đổi về nhân vật mặc định", id = "Kembali ke karakter bawaan", tw = "已換回預設角色") else tr("${animal.label} 장착!", "${animal.label} equipped!", zh = "已装备${animal.label}！", hi = "${animal.label} लगा दिया!", es = "¡${animal.label} equipado!", fr = "${animal.label} équipé !", ar = "تم تجهيز ${animal.label}!", de = "${animal.label} ausgerüstet!", pt = "${animal.label} equipado!", ru = "${animal.label}: надето!", ja = "${animal.label}を装備しました！", th = "ใส่ ${animal.label} แล้ว!", vi = "Đã trang bị ${animal.label}!", id = "${animal.label} dipakai!", tw = "已裝備${animal.label}！"), com.bubble.game.audio.Music.Sfx.EQUIP) {
        repo.equipAnimal(animal)
        // 🎵 캐릭터를 바꾸면 로비 음악도 그 캐릭터 곡으로 (배경은 장착 캐릭터를 따라 자동으로 바뀜).
        // 기본 캐릭터면 기본 로비 곡. 바꾼 뒤에도 🎵 버튼으로 다른 곡을 고를 수 있음
        com.bubble.game.audio.Music.chooseLobby(animal?.name)
    }

    /** 👯 쌍둥이 햄스터가 같이 쓸 캐릭터 고르기 */
    fun setTwinPick(pick: List<Animal>) = shopAction(CharText.twinSaved, com.bubble.game.audio.Music.Sfx.EQUIP) {
        repo.setTwinPick(pick)
    }

    /** 🔮 예언 보기: 서버가 고른 가장 좋은 수를 받아 화면에 보여줌 (한 판 1번, 이기면 점수 절반) */
    fun oracleHint() {
        val g = _game.value
        if (!g.canOracle || g.hintUsed || !g.myTurn) return
        val id = onlineGameId ?: return
        viewModelScope.launch {
            runCatching { repo.oracleHint(id) }
                .onSuccess { m -> _game.update { it.copy(hint = m, hintUsed = true) } }
                .onFailure { e -> _game.update { it.copy(notice = e.message) } }
        }
    }

    fun setBoost(on: Boolean) = shopAction(
        if (on) {
            tr("×3 부스터를 켰어요! 다음 게임에서 1개 써요", "x3 booster on! One is used next game",
                zh = "已开启 ×3 加成！下一局会使用 1 个", hi = "×3 बूस्टर चालू! अगले गेम में 1 इस्तेमाल होगा",
                es = "¡Potenciador x3 activado! Se usa uno en la próxima partida", fr = "Booster x3 activé ! Un sera utilisé à la prochaine partie",
                ar = "تم تشغيل المضاعِف ×3! يُستخدم واحد في المباراة التالية", de = "x3-Booster an! Einer wird im nächsten Spiel verbraucht",
                pt = "Impulso x3 ligado! Um será usado na próxima partida", ru = "Бустер x3 включён! Один потратится в следующей игре",
                ja = "×3 ブースターON！次のゲームで1個使います", th = "เปิดบูสเตอร์ x3! จะใช้ 1 อันในเกมถัดไป", vi = "Đã bật booster x3! Dùng 1 cái ở trận sau", id = "Booster x3 aktif! Terpakai 1 di laga berikutnya", tw = "已開啟 ×3 加成！下一局會使用 1 個")
        } else {
            tr("×3 부스터를 껐어요", "x3 booster off", zh = "已关闭 ×3 加成", hi = "×3 बूस्टर बंद", es = "Potenciador x3 desactivado",
                fr = "Booster x3 désactivé", ar = "تم إيقاف المضاعِف ×3", de = "x3-Booster aus", pt = "Impulso x3 desligado",
                ru = "Бустер x3 выключен", ja = "×3 ブースターOFF", th = "ปิดบูสเตอร์ x3 แล้ว", vi = "Đã tắt booster x3", id = "Booster x3 mati", tw = "已關閉 ×3 加成")
        },
    ) { repo.setBoost(on) }

    /** 🫧 뽁뽁이 장착/해제 */
    fun setWrap(on: Boolean) = shopAction(if (on) WrapText.equippedToast else WrapText.removedToast, com.bubble.game.audio.Music.Sfx.EQUIP) {
        repo.setWrap(on)
    }

    /** 상점 동작. 성공하면 [sound] 효과음 (🛒 구매 · ✨ 장착) */
    private fun shopAction(success: String, sound: com.bubble.game.audio.Music.Sfx? = null, action: suspend () -> Unit) {
        if (_lobby.value.shopBusy) return
        _lobby.update { it.copy(shopBusy = true, error = null, info = null) }
        viewModelScope.launch {
            try {
                action()
                sound?.let(com.bubble.game.audio.Music::sfx)
                _lobby.update { it.copy(shopBusy = false, info = success) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(shopBusy = false, error = e.message ?: tr("실패했어요", "Something went wrong", zh = "出错了", hi = "कुछ गड़बड़ हो गई", es = "Algo salió mal", fr = "Un problème est survenu", ar = "حدث خطأ ما", de = "Etwas ist schiefgelaufen", pt = "Algo deu errado", ru = "Что-то пошло не так", ja = "問題が発生しました", th = "เกิดข้อผิดพลาด", vi = "Có lỗi xảy ra", id = "Terjadi kesalahan", tw = "出錯了")) }
            }
        }
    }

    init {
        val id = if (repo.available) repo.currentUid else null
        when {
            !repo.available -> _lobby.update { it.copy(loading = false) }
            id == null -> _lobby.update { it.copy(loading = false, needsLogin = true) }
            else -> startSession(id)
        }
    }

    /** 예전 방식 구글 로그인 창을 띄워 달라는 요청 (화면이 띄우고 [onLegacySignInResult]로 결과를 돌려줌) */
    private val _legacySignIn = MutableStateFlow<android.content.Intent?>(null)
    val legacySignIn: StateFlow<android.content.Intent?> = _legacySignIn.asStateFlow()

    fun onLegacySignInLaunched() { _legacySignIn.value = null }

    fun onLegacySignInResult(data: android.content.Intent?) {
        viewModelScope.launch {
            try {
                val token = GoogleSignIn.legacyToken(data)
                startSession(repo.signInWithGoogle(token))
            } catch (e: GoogleSignIn.LegacySignInException) {
                android.util.Log.e("Bubble", "Legacy Google sign-in failed: ${e.code}")
                _lobby.update { it.copy(loading = false, error = if (e.code == 12501) null else tr(
                    "구글 로그인에 실패했어요 (코드 ${e.code}${if (e.code == 10) ": 앱 서명/OAuth 설정" else ""})",
                    "Google sign-in failed (code ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""})", th = "เข้าสู่ระบบ Google ไม่สำเร็จ (รหัส ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""})", vi = "Đăng nhập Google thất bại (mã ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""})", id = "Gagal masuk Google (kode ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""})", hi = "Google साइन इन विफल (कोड ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""})", ar = "فشل تسجيل الدخول عبر Google (الرمز ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""})", zh = "Google 登录失败（代码 ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""}）", es = "Error al iniciar sesión con Google (código ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""})", fr = "Échec de la connexion Google (code ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""})", de = "Google-Anmeldung fehlgeschlagen (Code ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""})", pt = "Falha no login com Google (código ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""})", ru = "Не удалось войти через Google (код ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""})", ja = "Googleログインに失敗しました（コード ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""}）", tw = "Google 登入失敗（代碼 ${e.code}${if (e.code == 10) ": app signing/OAuth setup" else ""}）")) }
            } catch (e: Exception) {
                if (isBanned(e)) { _lobby.update { it.copy(loading = false, error = bannedText()) }; return@launch }
                android.util.Log.e("Bubble", "Legacy Google sign-in failed", e)
                _lobby.update { it.copy(loading = false, error = tr(
                    "구글 로그인에 실패했어요: ${e.javaClass.simpleName}: ${e.message}",
                    "Google sign-in failed: ${e.javaClass.simpleName}: ${e.message}", th = "เข้าสู่ระบบ Google ไม่สำเร็จ: ${e.javaClass.simpleName}: ${e.message}", vi = "Đăng nhập Google thất bại: ${e.javaClass.simpleName}: ${e.message}", id = "Gagal masuk Google: ${e.javaClass.simpleName}: ${e.message}", hi = "Google साइन इन विफल: ${e.javaClass.simpleName}: ${e.message}", ar = "فشل تسجيل الدخول عبر Google: ${e.javaClass.simpleName}: ${e.message}", zh = "Google 登录失败：${e.javaClass.simpleName}: ${e.message}", es = "Error al iniciar sesión con Google: ${e.javaClass.simpleName}: ${e.message}", fr = "Échec de la connexion Google : ${e.javaClass.simpleName} : ${e.message}", de = "Google-Anmeldung fehlgeschlagen: ${e.javaClass.simpleName}: ${e.message}", pt = "Falha no login com Google: ${e.javaClass.simpleName}: ${e.message}", ru = "Не удалось войти через Google: ${e.javaClass.simpleName}: ${e.message}", ja = "Googleログインに失敗しました：${e.javaClass.simpleName}: ${e.message}", tw = "Google 登入失敗：${e.javaClass.simpleName}: ${e.message}")) }
            }
        }
    }

    /** 구글 계정으로 로그인. [activityContext]는 계정 선택 창을 띄울 Activity. */
    fun signInWithGoogle(activityContext: Context) {
        if (_lobby.value.loading) return
        val clientId = GoogleSignIn.webClientId(getApplication())
        if (clientId == null) {
            _lobby.update {
                it.copy(error = tr("Firebase 콘솔에서 Google 로그인을 켜고 google-services.json을 다시 받아 넣어야 해요.", "Enable Google sign-in in the Firebase console and add a fresh google-services.json.", th = "เปิดการเข้าสู่ระบบ Google ในคอนโซล Firebase และเพิ่ม google-services.json ใหม่", vi = "Bật đăng nhập Google trong Firebase console và thêm google-services.json mới.", id = "Aktifkan login Google di konsol Firebase dan tambahkan google-services.json baru.", hi = "Firebase कंसोल में Google साइन इन चालू करें और नई google-services.json डालें।", ar = "فعّل تسجيل الدخول عبر Google في لوحة Firebase وأضف ملف google-services.json جديدًا.", zh = "请在 Firebase 控制台启用 Google 登录，并重新放入 google-services.json。", es = "Activa el inicio de sesión con Google en la consola de Firebase y añade un google-services.json nuevo.", fr = "Active la connexion Google dans la console Firebase et ajoute un nouveau google-services.json.", de = "Aktiviere die Google-Anmeldung in der Firebase-Konsole und füge eine neue google-services.json hinzu.", pt = "Ative o login com Google no console do Firebase e adicione um novo google-services.json.", ru = "Включите вход через Google в консоли Firebase и добавьте новый google-services.json.", ja = "FirebaseコンソールでGoogleログインを有効にし、google-services.jsonを入れ直してください。", tw = "請在 Firebase 控制台啟用 Google 登入，並重新放入 google-services.json。"))
            }
            return
        }
        _lobby.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val token = GoogleSignIn.requestIdToken(activityContext, clientId)
                startSession(repo.signInWithGoogle(token))
            } catch (e: GetCredentialCancellationException) {
                // 사용자가 창을 닫은 경우 말고도 "[16] Account reauth failed" 같은 취소 오류로 돌아오는 기기가 있음
                // → 예전 방식 구글 로그인 창으로 한 번 더 시도 (화면에서 띄움)
                android.util.Log.w("Bubble", "Google sign-in cancelled", e)
                val userClosed = e.message.isNullOrBlank() || e.message!!.contains("cancelled by the user", ignoreCase = true)
                if (userClosed) {
                    _lobby.update { it.copy(loading = false) }
                } else {
                    _legacySignIn.value = GoogleSignIn.legacyIntent(getApplication(), clientId)
                }
            } catch (e: Exception) {
                if (isBanned(e)) { _lobby.update { it.copy(loading = false, error = bannedText()) }; return@launch }
                android.util.Log.e("Bubble", "Google sign-in failed", e)
                _lobby.update { it.copy(loading = false, error = tr(
"구글 로그인에 실패했어요: ${e.javaClass.simpleName}: ${e.message}",
"Google sign-in failed: ${e.javaClass.simpleName}: ${e.message}",
zh = "Google 登录失败：${e.message}", hi = "Google साइन-इन विफल: ${e.message}", es = "Error al iniciar sesión con Google: ${e.message}", fr = "Échec de la connexion Google : ${e.message}", ar = "فشل تسجيل الدخول عبر Google: ${e.message}", de = "Google-Anmeldung fehlgeschlagen: ${e.message}", pt = "Falha no login com Google: ${e.message}", ru = "Не удалось войти через Google: ${e.message}", ja = "Googleログインに失敗しました：${e.message}", th = "เข้าสู่ระบบ Google ไม่สำเร็จ: ${e.javaClass.simpleName}: ${e.message}", vi = "Đăng nhập Google thất bại: ${e.javaClass.simpleName}: ${e.message}", id = "Gagal masuk Google: ${e.javaClass.simpleName}: ${e.message}", tw = "Google 登入失敗：${e.message}",
)) }
            }
        }
    }

    /** ⛔ 이용 정지: 서버가 banned 표시로 막았거나, 로그인 계정이 사용 중지됨 */
    private fun isBanned(e: Throwable): Boolean = generateSequence(e) { it.cause }.any {
        (it is com.google.firebase.functions.FirebaseFunctionsException && (it.details as? Map<*, *>)?.get("banned") == true) ||
            (it is com.google.firebase.auth.FirebaseAuthException && it.errorCode == "ERROR_USER_DISABLED")
    }

    private fun bannedText() = tr("⛔ 이용이 정지된 계정이에요. 문의: softrime0@gmail.com", "⛔ This account has been suspended. Contact: softrime0@gmail.com",
        zh = "⛔ 此账号已被停用。联系：softrime0@gmail.com", es = "⛔ Esta cuenta ha sido suspendida. Contacto: softrime0@gmail.com",
        fr = "⛔ Ce compte a été suspendu. Contact : softrime0@gmail.com", de = "⛔ Dieses Konto wurde gesperrt. Kontakt: softrime0@gmail.com",
        pt = "⛔ Esta conta foi suspensa. Contato: softrime0@gmail.com", ru = "⛔ Аккаунт заблокирован. Связь: softrime0@gmail.com",
        ja = "⛔ このアカウントは利用停止中です。お問い合わせ：softrime0@gmail.com", th = "⛔ บัญชีนี้ถูกระงับ ติดต่อ: softrime0@gmail.com",
        vi = "⛔ Tài khoản này đã bị tạm khóa. Liên hệ: softrime0@gmail.com", id = "⛔ Akun ini ditangguhkan. Kontak: softrime0@gmail.com", hi = "⛔ यह खाता निलंबित है। संपर्क: softrime0@gmail.com", ar = "⛔ تم إيقاف هذا الحساب. للتواصل: softrime0@gmail.com", tw = "⛔ 此帳號已被停用。聯繫：softrime0@gmail.com")

    /**
     * 로그인 정보가 쓸모없어진 경우: 계정이 지워졌거나(탈퇴·서버 초기화) 사용 중지됨,
     * 또는 재설치 때 안드로이드 자동 백업이 예전 로그인을 되살렸는데 토큰을 못 받아 서버가 "로그인이 필요해요"(UNAUTHENTICATED)
     */
    private fun authGone(e: Throwable): Boolean = generateSequence(e) { it.cause }.any {
        it is com.google.firebase.auth.FirebaseAuthInvalidUserException ||
            (it is com.google.firebase.functions.FirebaseFunctionsException &&
                it.code == com.google.firebase.functions.FirebaseFunctionsException.Code.UNAUTHENTICATED) ||
            (it is com.google.firebase.auth.FirebaseAuthException &&
                it.errorCode in setOf("ERROR_USER_NOT_FOUND", "ERROR_USER_DISABLED", "ERROR_USER_TOKEN_EXPIRED", "ERROR_INVALID_USER_TOKEN"))
    }

    fun signOut() {
        sessionJob?.cancel()
        sessionJob = null
        uid = null
        lastRank = null
        repo.signOut()
        GoogleSignIn.webClientId(getApplication())?.let { GoogleSignIn.legacySignOut(getApplication(), it) }
        _lobby.value = LobbyUi(onlineAvailable = true, loading = false, needsLogin = true)
    }

    /** 계정과 모든 게임 데이터를 지우고 로그인 화면으로 돌아갑니다. */
    fun deleteAccount() {
        if (_lobby.value.loading) return
        _lobby.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                repo.deleteAccount()
                sessionJob?.cancel()
                sessionJob = null
                uid = null
                lastRank = null
                _lobby.value = LobbyUi(
                    onlineAvailable = true,
                    loading = false,
                    needsLogin = true,
                    info = tr(
"계정이 삭제됐어요. 이용해 주셔서 고마워요 🐾",
"Your account was deleted. Thanks for playing 🐾",
zh = "你的账号已删除。感谢游玩 🐾", hi = "आपका खाता हटा दिया गया। खेलने के लिए धन्यवाद 🐾", es = "Tu cuenta se eliminó. ¡Gracias por jugar! 🐾", fr = "Ton compte a été supprimé. Merci d’avoir joué 🐾", ar = "تم حذف حسابك. شكرًا للعب 🐾", de = "Dein Konto wurde gelöscht. Danke fürs Spielen 🐾", pt = "Sua conta foi excluída. Obrigado por jogar 🐾", ru = "Аккаунт удалён. Спасибо за игру 🐾", ja = "アカウントを削除しました。遊んでくれてありがとう 🐾", th = "ลบบัญชีแล้ว ขอบคุณที่เล่นนะ 🐾", vi = "Đã xóa tài khoản. Cảm ơn bạn đã chơi 🐾", id = "Akunmu sudah dihapus. Terima kasih sudah bermain 🐾", tw = "你的帳號已刪除。感謝遊玩 🐾",
),
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update {
                    it.copy(loading = false, error = e.message ?: tr("계정을 삭제하지 못했어요", "Could not delete your account", zh = "无法删除账号", hi = "खाता हटाया नहीं जा सका", es = "No se pudo eliminar tu cuenta", fr = "Impossible de supprimer ton compte", ar = "تعذّر حذف حسابك", de = "Konto konnte nicht gelöscht werden", pt = "Não foi possível excluir sua conta", ru = "Не удалось удалить аккаунт", ja = "アカウントを削除できませんでした", th = "ลบบัญชีไม่ได้", vi = "Không xóa được tài khoản", id = "Tidak bisa menghapus akun", tw = "無法刪除帳號"))
                }
            }
        }
    }

    /** 로그인된 상태에서 프로필/랭킹을 다시 불러옵니다. */
    fun connect() {
        uid?.let { startSession(it) }
    }

    private fun startSession(id: String) {
        uid = id
        // 구글 플레이 빌드는 Play 결제, 원스토어 빌드는 원스토어 결제
        billing.start()
        sessionJob?.cancel()
        _lobby.update { it.copy(loading = true, needsLogin = false, error = null) }
        sessionJob = viewModelScope.launch {
            try {
                // 서버가 응답하지 않아도 "접속 중"에 영원히 머물지 않게 30초 제한 (넘기면 오류 + 다시 시도)
                kotlinx.coroutines.withTimeout(30_000) { repo.ensureProfile(country) }
                    ?.let { w ->
                        Track.signUp("google")
                        _lobby.update { it.copy(welcome = w) }
                        // 새로 가입한 계정이면 이 폰에서 전에 봤어도 📜 프롤로그부터 (프롤로그 → 환영 → 튜토리얼)
                        // 단, 방금 로그인 전에 프롤로그·튜토리얼을 본 사람에게는 또 보여 주지 않음
                        if (guestTutorial == null || guestTutorial == GUEST_USED) _prologue.value = true
                    }
                // 🎓 로그인 전에 튜토리얼을 했으면 권하는 팝업은 띄우지 않고 결과만 반영
                if (guestTutorial == GUEST_DONE || guestTutorial == GUEST_SKIPPED) {
                    _lobby.update { it.copy(guestTutorialUsed = true, tutorialSaving = true) }
                    launch {
                        try { claimGuestTutorial() } finally { _lobby.update { it.copy(tutorialSaving = false) } }
                    }
                }
                // 🔥 출석·미션·선물 받기 서버를 미리 깨워 둠 (버튼을 누를 때 바로 받게)
                launch { repo.warmUp() }
                // 🔔 이 기기의 알림 토큰(또는 꺼짐)을 서버에 알려줌
                refreshPush()
                // 앱이 화면에 있는 동안 45초마다 접속 신호 (친구 목록의 🟢 온라인 표시 · 관리자 접속자 수)
                launch {
                    while (isActive) {
                        if (foreground) runCatching { repo.pingPresence(id) }
                        delay(45_000)
                    }
                }
                // ⚔️ 나에게 온 대전 요청 (실시간)
                launch {
                    repo.challengesFlow(id).collect { list ->
                        _lobby.update { it.copy(challenges = list.filter { c -> c.code !in dismissedChallenges }) }
                    }
                }
                // 👥 친구 · 최근 대전: 로비에 있는 동안 20초마다 새로고침 (온라인 표시)
                launch {
                    while (isActive) {
                        if (_screen.value == Screen.Lobby && foreground) refreshSocial()
                        delay(20_000)
                    }
                }
                // 관리자면 30초마다 동시 접속자 수
                launch {
                    while (isActive) {
                        if (_lobby.value.profile?.admin == true) {
                            runCatching { repo.onlineCount() }.onSuccess { n -> _lobby.update { it.copy(onlineCount = n) } }
                        }
                        delay(30_000)
                    }
                }
                launch {
                    repo.profileFlow(id).collect { p ->
                        AdManager.noAds = p?.noAds == true
                        // 다이아·핑크다이아 단계(I·II·III)가 바뀌어도 승급·강등으로 봄
                        val rank = p?.tier
                        val prev = lastRank
                        val rankedUp = rank != null && prev != null && rank.index > prev.index
                        val rankedDown = rank != null && prev != null && rank.index < prev.index
                        if (rank != null) lastRank = rank
                        if (p != null) tryRedeemPendingInvite(p)
                        if (p != null) tryJoinPendingBattle()
                        _lobby.update {
                            it.copy(
                                profile = p,
                                loading = false,
                                rankUpScore = if (rankedUp) p!!.score else it.rankUpScore,
                                rankDown = if (rankedDown) prev!! to p!!.score else if (rankedUp) null else it.rankDown,
                            )
                        }
                        refreshMyRanking()
                    }
                }
                // 랭킹: 로비로 돌아올 때 + 로비에 있는 동안 1분마다 새로고침 (실시간 구독보다 훨씬 저렴)
                launch { _screen.collect { if (it == Screen.Lobby) { refreshLeaderboard(); refreshSocial() } } }
                launch {
                    while (isActive) {
                        delay(LEADERBOARD_REFRESH_MS)
                        if (_screen.value == Screen.Lobby) refreshLeaderboard(force = true)
                    }
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                _lobby.update { it.copy(loading = false, error = tr("서버 응답이 없어요. 인터넷 연결을 확인하고 다시 시도해 주세요.", "The server is not responding. Check your connection and try again.", th = "เซิร์ฟเวอร์ไม่ตอบสนอง ตรวจสอบการเชื่อมต่อแล้วลองอีกครั้ง", vi = "Máy chủ không phản hồi. Kiểm tra kết nối rồi thử lại.", id = "Server tidak merespons. Cek koneksi lalu coba lagi.", hi = "सर्वर जवाब नहीं दे रहा। कनेक्शन जाँचकर फिर कोशिश करें।", ar = "الخادم لا يستجيب. تحقّق من اتصالك وحاول مجددًا.", zh = "服务器没有响应。请检查网络后重试。", es = "El servidor no responde. Revisa tu conexión e inténtalo de nuevo.", fr = "Le serveur ne répond pas. Vérifie ta connexion et réessaie.", de = "Der Server antwortet nicht. Prüfe deine Verbindung und versuche es erneut.", pt = "O servidor não está respondendo. Verifique sua conexão e tente de novo.", ru = "Сервер не отвечает. Проверьте подключение и попробуйте снова.", ja = "サーバーが応答しません。接続を確認してもう一度お試しください。", tw = "伺服器沒有響應。請檢查網路後重試。")) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // ⛔ 이용 정지된 계정: 로그아웃하고 정지 안내
                if (isBanned(e)) {
                    signOut()
                    _lobby.update { it.copy(error = bannedText()) }
                    return@launch
                }
                // 로그인 정보가 서버에 없음(탈퇴·서버 초기화로 계정 삭제, 사용 중지 등) → 로그아웃하고 다시 로그인하게
                if (authGone(e)) {
                    signOut()
                    _lobby.update { it.copy(error = tr("로그인 정보가 만료됐어요. 다시 로그인해 주세요", "Your sign-in has expired. Please sign in again",
                        zh = "登录已过期，请重新登录", es = "Tu sesión ha caducado. Vuelve a iniciar sesión", fr = "Ta connexion a expiré. Reconnecte-toi",
                        de = "Deine Anmeldung ist abgelaufen. Bitte melde dich erneut an", pt = "Sua sessão expirou. Entre novamente",
                        ru = "Срок входа истёк. Войдите снова", ja = "ログインの有効期限が切れました。もう一度ログインしてください",
                        th = "การเข้าสู่ระบบหมดอายุ กรุณาเข้าสู่ระบบอีกครั้ง", vi = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại", id = "Sesi masuk berakhir. Silakan masuk lagi", hi = "आपका साइन इन खत्म हो गया। कृपया फिर से साइन इन करें", ar = "انتهت صلاحية تسجيل دخولك. سجّل الدخول مرة أخرى", tw = "登入已過期，請重新登入")) }
                    return@launch
                }
                if (generateSequence(e as Throwable) { it.cause }.any { it is com.google.firebase.FirebaseNetworkException }) {
                    _lobby.update { it.copy(loading = false, error = tr("인터넷 연결이 불안정해요. 연결을 확인하고 다시 시도해 주세요.", "Your connection is unstable. Check it and try again.",
                        zh = "网络连接不稳定，请检查后重试", es = "La conexión es inestable. Revísala e inténtalo de nuevo", fr = "Connexion instable. Vérifie-la et réessaie",
                        de = "Die Verbindung ist instabil. Bitte prüfen und erneut versuchen", pt = "A conexão está instável. Verifique e tente de novo",
                        ru = "Связь нестабильна. Проверьте подключение и попробуйте снова", ja = "接続が不安定です。確認してからもう一度お試しください",
                        th = "การเชื่อมต่อไม่เสถียร ตรวจสอบแล้วลองอีกครั้ง", vi = "Kết nối không ổn định. Kiểm tra rồi thử lại", id = "Koneksi tidak stabil. Cek lalu coba lagi", hi = "कनेक्शन अस्थिर है। जाँचकर फिर कोशिश करें।", ar = "اتصالك غير مستقر. تحقّق منه وحاول مجددًا.", tw = "網路連接不穩定，請檢查後重試")) }
                    return@launch
                }
                _lobby.update { it.copy(loading = false, error = tr(
"서버에 연결하지 못했어요: ${e.message}",
"Could not connect to the server: ${e.message}",
zh = "无法连接服务器：${e.message}", hi = "सर्वर से कनेक्ट नहीं हो सका: ${e.message}", es = "No se pudo conectar con el servidor: ${e.message}", fr = "Connexion au serveur impossible : ${e.message}", ar = "تعذّر الاتصال بالخادم: ${e.message}", de = "Keine Verbindung zum Server: ${e.message}", pt = "Não foi possível conectar ao servidor: ${e.message}", ru = "Не удалось подключиться к серверу: ${e.message}", ja = "サーバーに接続できませんでした：${e.message}", th = "เชื่อมต่อเซิร์ฟเวอร์ไม่ได้: ${e.message}", vi = "Không kết nối được máy chủ: ${e.message}", id = "Tidak bisa terhubung ke server: ${e.message}", tw = "無法連接伺服器：${e.message}",
)) }
            }
        }
    }

    private var leaderboardAt = 0L
    private var leaderboardJob: Job? = null

    /** 🔔 알림 켜짐 상태를 다시 읽고 서버에 알려줌 (권한을 바꾸고 돌아왔을 때도) */
    fun refreshPush() {
        val app = getApplication<Application>()
        _lobby.update { it.copy(pushOn = com.bubble.game.push.Push.active(app)) }
        com.bubble.game.push.Push.syncAsync(app)
    }

    /** 🔔 알림 켜기/끄기 (켜기는 알림 권한이 있을 때만: 화면이 먼저 권한을 물어봄) */
    fun setPush(on: Boolean) {
        val app = getApplication<Application>()
        com.bubble.game.push.Push.setEnabled(app, on)
        _lobby.update { it.copy(pushOn = com.bubble.game.push.Push.active(app)) }
    }

    /** 화면에 보이는 🔔 상태만 다시 읽음 (서버 호출 없음) */
    fun refreshPushState() {
        val on = com.bubble.game.push.Push.active(getApplication())
        if (_lobby.value.pushOn != on) refreshPush()
    }

    /** 🔔 알림을 눌러 앱이 열림 → 로비의 📅 주간 랭킹 탭 */
    fun openWeekly() {
        if (!_lobby.value.weeklyTab) selectRankTab(true) else refreshLeaderboard(force = true)
    }

    /** 로비 랭킹 탭 바꾸기 (📅 주간 / 🏆 누적). 바꾼 탭을 바로 새로고침 */
    fun selectRankTab(weekly: Boolean) {
        if (_lobby.value.weeklyTab == weekly) return
        _lobby.update { it.copy(weeklyTab = weekly) }
        refreshLeaderboard()
    }

    private var weeklyAt = 0L
    private var weeklyJob: Job? = null

    /** 📅 주간 랭킹 새로고침 (주간 탭을 보고 있을 때만) */
    private fun refreshWeekly(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - weeklyAt < 10_000L) return
        if (weeklyJob?.isActive == true) return
        weeklyAt = now
        weeklyJob = viewModelScope.launch {
            runCatching { repo.weeklyRanking() }.onSuccess { w -> _lobby.update { it.copy(weekly = w) } }
        }
    }

    /** 보고 있는 랭킹 탭 새로고침 (10초 안에 다시 부르면 건너뜀, [force]면 바로) */
    private fun refreshLeaderboard(force: Boolean = false) {
        if (_lobby.value.weeklyTab) return refreshWeekly(force)
        val now = System.currentTimeMillis()
        if (!force && now - leaderboardAt < 10_000L) return
        if (leaderboardJob?.isActive == true) return
        leaderboardAt = now
        leaderboardJob = viewModelScope.launch {
            runCatching { repo.leaderboard() }.onSuccess { l ->
                _lobby.update { it.copy(leaderboard = l) }
                refreshMyRanking()
            }
        }
    }

    /** 마지막으로 내 순위를 불러온 점수 (점수가 바뀔 때만 다시 불러옴) */
    private var rankedAtScore: Int? = null
    private var rankJob: Job? = null

    /** TOP 100 밖이면 내 순위와 위아래 2명을 서버에서 불러옴 */
    private fun refreshMyRanking() {
        val ui = _lobby.value
        val p = ui.profile ?: return
        if (ui.leaderboard.any { it.uid == p.uid }) {
            rankedAtScore = null
            _lobby.update { it.copy(myRank = null, aroundMe = emptyList()) }
            return
        }
        if (ui.leaderboard.size < OnlineRepository.LEADERBOARD_SIZE) return
        if (rankedAtScore == p.score || rankJob?.isActive == true) return
        rankedAtScore = p.score
        rankJob = viewModelScope.launch {
            runCatching { repo.myRanking() }
                .onSuccess { (rank, rows) -> _lobby.update { it.copy(myRank = rank, aroundMe = rows) } }
                .onFailure { rankedAtScore = null }
        }
    }

    // ---------- 친구 대전 ----------

    private var friendJob: Job? = null
    /** 친구가 보낸 대전 링크의 코드 (로그인되면 들어감) */
    private var pendingBattle: String? = null
    private var joiningBattle = false

    /** 친구 대전방을 만들고, 친구가 링크로 들어올 때까지 기다림 */
    fun startFriendBattle() {
        hostRoom(target = null, waitMs = OnlineRepository.FRIEND_WAIT_MS) { repo.createFriendRoom(country) }
    }

    /** ⚔️ 온라인인 친구·최근 상대에게 1:1 대전 요청 (60초 동안 수락을 기다림) */
    fun challenge(p: SocialPlayer) {
        if (!p.online) return
        hostRoom(target = p.name, waitMs = OnlineRepository.CHALLENGE_TTL_MS) { repo.challengePlayer(p.uid, country) }
    }

    /** 방을 만들고 상대가 들어올 때까지 기다림 (링크 초대와 대전 요청이 같이 씀) */
    private fun hostRoom(target: String?, waitMs: Long, create: suspend () -> String) {
        if (_lobby.value.profile == null || friendJob?.isActive == true) return
        stopBackgroundMatch()
        _screen.value = Screen.FriendWait(null, System.currentTimeMillis(), target, waitMs)
        friendJob = viewModelScope.launch {
            var code: String? = null
            try {
                val c = create()
                code = c
                val started = System.currentTimeMillis()
                _screen.value = Screen.FriendWait(c, started, target, waitMs)
                while (isActive) {
                    delay(if (target != null) 1_500 else 2_500)
                    val st = runCatching { repo.pollFriendRoom(c) }.getOrNull() ?: continue
                    if (st.gameId != null) {
                        code = null
                        startOnlineGame(st.gameId)
                        return@launch
                    }
                    if (st.expired || System.currentTimeMillis() - started > waitMs) {
                        val msg = when {
                            target != null && st.declined -> tr("${target}님이 대전을 거절했어요", "$target declined your battle request", zh = "${target} 拒绝了对战请求", es = "$target rechazó tu desafío", ja = "${target}さんが対戦を断りました", th = "${target} ปฏิเสธคำท้าของคุณ", vi = "${target} đã từ chối lời thách đấu", id = "${target} menolak tantanganmu", hi = "${target} ने आपका मुकाबला अनुरोध ठुकरा दिया", ar = "رفض ${target} طلب المباراة", fr = "${target} a refusé ta demande de combat", de = "${target} hat deine Duellanfrage abgelehnt", pt = "${target} recusou seu pedido de batalha", ru = "${target} отклонил ваш вызов", tw = "${target} 拒絕了對戰請求")
                            target != null -> tr("${target}님이 응답하지 않았어요", "$target didn't answer", zh = "${target} 没有回应", es = "$target no respondió", ja = "${target}さんから返事がありませんでした", th = "${target} ไม่ตอบ", vi = "${target} không trả lời", id = "${target} tidak menjawab", hi = "${target} ने जवाब नहीं दिया", ar = "لم يردّ ${target}", fr = "${target} n’a pas répondu", de = "${target} hat nicht geantwortet", pt = "${target} não respondeu", ru = "${target} не ответил", tw = "${target} 沒有回應")
                            else -> tr("친구가 오지 않아 대전방을 닫았어요", "Your friend didn't come, so the room was closed", zh = "朋友没有来，房间已关闭", es = "Tu amigo no llegó, así que se cerró la sala", fr = "Ton ami n’est pas venu, la salle est fermée", de = "Dein Freund kam nicht, der Raum wurde geschlossen", pt = "Seu amigo não veio, a sala foi fechada", ru = "Друг не пришёл, комната закрыта", ja = "友だちが来なかったのでルームを閉じました", th = "เพื่อนไม่มา ห้องจึงถูกปิด", vi = "Bạn bè không vào nên phòng đã đóng", id = "Temanmu tidak datang, jadi ruang ditutup", hi = "दोस्त नहीं आया, इसलिए कमरा बंद कर दिया गया", ar = "لم يحضر صديقك، لذا أُغلقت الغرفة", tw = "朋友沒有來，房間已關閉")
                        }
                        // 시간이 다 됐는데 방이 아직 있으면 닫음 (늦은 수락 방지)
                        if (!st.expired) withContext(NonCancellable) { repo.cancelFriendRoom(c) }
                        code = null
                        _lobby.update { it.copy(info = msg) }
                        _screen.value = Screen.Lobby
                        return@launch
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                code?.let { withContext(NonCancellable) { repo.cancelFriendRoom(it) } }
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(error = e.message) }
                _screen.value = Screen.Lobby
            }
        }
    }

    fun cancelFriendBattle() {
        friendJob?.cancel()
        friendJob = null
        _screen.value = Screen.Lobby
    }

    /** 친구의 대전 링크로 앱이 열림 */
    fun receiveBattle(code: String) {
        pendingBattle = code
        if (_lobby.value.profile == null) {
            _lobby.update { it.copy(info = tr("로그인하면 친구와 대전을 시작해요 ⚔️", "Sign in to start the battle with your friend ⚔️", zh = "登录后即可开始与朋友对战 ⚔️", es = "Inicia sesión para empezar la batalla con tu amigo ⚔️", fr = "Connecte-toi pour lancer le duel avec ton ami ⚔️", de = "Melde dich an, um gegen deinen Freund zu spielen ⚔️", pt = "Entre para começar a batalha com seu amigo ⚔️", ru = "Войдите, чтобы начать бой с другом ⚔️", ja = "ログインすると友だちとの対戦が始まります ⚔️", th = "เข้าสู่ระบบเพื่อเริ่มแข่งกับเพื่อน ⚔️", vi = "Đăng nhập để đấu với bạn bè ⚔️", id = "Masuk untuk mulai tanding dengan teman ⚔️", hi = "दोस्त से मुकाबला शुरू करने के लिए साइन इन करें ⚔️", ar = "سجّل الدخول لبدء المباراة مع صديقك ⚔️", tw = "登入後即可開始與朋友對戰 ⚔️")) }
        }
        tryJoinPendingBattle()
    }

    private fun tryJoinPendingBattle() {
        val code = pendingBattle ?: return
        if (_lobby.value.profile == null || joiningBattle || _screen.value != Screen.Lobby) return
        stopBackgroundMatch()
        pendingBattle = null
        joiningBattle = true
        viewModelScope.launch {
            try {
                startOnlineGame(repo.joinFriendRoom(code, country))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(error = e.message) }
            } finally {
                joiningBattle = false
            }
        }
    }

    // ---------- 👥 친구 · 최근 대전 · 대전 요청 ----------


    fun setForeground(fg: Boolean) {
        if (foreground == fg) return
        foreground = fg
        // 🔁 앱이 내려가면 뒤에서 찾던 매칭은 그만 (잡혀도 들어올 수 없어서 상대만 기다리게 됨)
        if (!fg) stopBackgroundMatch()
        val id = uid ?: return
        viewModelScope.launch {
            withContext(NonCancellable) {
                runCatching { if (fg) repo.pingPresence(id) else repo.setOffline(id) }
            }
            if (fg && _screen.value == Screen.Lobby) refreshSocial()
        }
    }

    fun refreshSocial() {
        if (_lobby.value.profile == null && uid == null) return
        if (socialJob?.isActive == true) return
        socialJob = viewModelScope.launch {
            runCatching { repo.social() }.onSuccess { s -> Blocked.set(s); _lobby.update { it.copy(social = s) } }
        }
    }

    /** 친구 일 하나 하고 목록 새로고침 */
    private fun socialAction(done: ((String?) -> String?)? = null, block: suspend () -> String?) {
        if (_lobby.value.socialBusy) return
        _lobby.update { it.copy(socialBusy = true) }
        viewModelScope.launch {
            try {
                val r = block()
                done?.invoke(r)?.let { msg -> _lobby.update { it.copy(info = msg) } }
                runCatching { repo.social() }.onSuccess { s -> Blocked.set(s); _lobby.update { it.copy(social = s) } }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(info = e.message) }
            } finally {
                _lobby.update { it.copy(socialBusy = false) }
            }
        }
    }

    fun addFriend(p: SocialPlayer) = socialAction({ status ->
        if (status == "friends") tr("🎉 ${p.name}님과 친구가 됐어요!", "🎉 You and ${p.name} are now friends!", zh = "🎉 你和 ${p.name} 成为好友了！", es = "🎉 ¡Ahora eres amigo de ${p.name}!", ja = "🎉 ${p.name}さんと友だちになりました！", th = "🎉 คุณกับ ${p.name} เป็นเพื่อนกันแล้ว!", vi = "🎉 Bạn và ${p.name} đã là bạn bè!", id = "🎉 Kamu dan ${p.name} sekarang berteman!", hi = "🎉 आप और ${p.name} अब दोस्त हैं!", ar = "🎉 أنت و${p.name} صديقان الآن!", fr = "🎉 Toi et ${p.name}, vous êtes amis !", de = "🎉 Du und ${p.name} seid jetzt Freunde!", pt = "🎉 Você e ${p.name} agora são amigos!", ru = "🎉 Вы с ${p.name} теперь друзья!", tw = "🎉 你和 ${p.name} 成為好友了！")
        else tr("📨 ${p.name}님에게 친구 요청을 보냈어요", "📨 Friend request sent to ${p.name}", zh = "📨 已向 ${p.name} 发送好友请求", es = "📨 Solicitud enviada a ${p.name}", ja = "📨 ${p.name}さんに友だち申請を送りました", th = "📨 ส่งคำขอเป็นเพื่อนถึง ${p.name} แล้ว", vi = "📨 Đã gửi lời mời kết bạn tới ${p.name}", id = "📨 Permintaan teman terkirim ke ${p.name}", hi = "📨 ${p.name} को दोस्ती अनुरोध भेजा", ar = "📨 تم إرسال طلب صداقة إلى ${p.name}", fr = "📨 Demande d’ami envoyée à ${p.name}", de = "📨 Freundschaftsanfrage an ${p.name} gesendet", pt = "📨 Pedido de amizade enviado para ${p.name}", ru = "📨 Заявка в друзья отправлена: ${p.name}", tw = "📨 已向 ${p.name} 發送好友請求")
    }) {
        val st = repo.friendRequest(p.uid)
        _lobby.update { ui -> ui.copy(search = ui.search?.map { if (it.uid == p.uid) it.copy(requested = st != "friends", friend = st == "friends") else it }) }
        st
    }

    fun respondFriend(p: SocialPlayer, accept: Boolean) = socialAction({
        if (accept) tr("🎉 ${p.name}님과 친구가 됐어요!", "🎉 You and ${p.name} are now friends!", zh = "🎉 你和 ${p.name} 成为好友了！", es = "🎉 ¡Ahora eres amigo de ${p.name}!", ja = "🎉 ${p.name}さんと友だちになりました！", th = "🎉 คุณกับ ${p.name} เป็นเพื่อนกันแล้ว!", vi = "🎉 Bạn và ${p.name} đã là bạn bè!", id = "🎉 Kamu dan ${p.name} sekarang berteman!", hi = "🎉 आप और ${p.name} अब दोस्त हैं!", ar = "🎉 أنت و${p.name} صديقان الآن!", fr = "🎉 Toi et ${p.name}, vous êtes amis !", de = "🎉 Du und ${p.name} seid jetzt Freunde!", pt = "🎉 Você e ${p.name} agora são amigos!", ru = "🎉 Вы с ${p.name} теперь друзья!", tw = "🎉 你和 ${p.name} 成為好友了！") else null
    }) { repo.friendRespond(p.uid, accept); null }

    fun removeFriend(p: SocialPlayer) = socialAction { repo.removeFriend(p.uid); null }

    /** 🚩 신고 (App Store·Play 사용자 생성 콘텐츠 정책: 닉네임) */
    fun reportPlayer(uid: String, reason: ReportReason, gameId: String? = null) {
        viewModelScope.launch {
            val msg = try {
                repo.reportPlayer(uid, reason.id, gameId)
                tr("🚩 신고가 접수됐어요. 운영자가 24시간 안에 확인할게요. 이 사람을 차단하려면 🚫 차단을 눌러 주세요",
                    "🚩 Report received. We'll review it within 24 hours. Tap 🚫 Block to stop seeing this player",
                    zh = "🚩 举报已提交，我们会在 24 小时内处理。要屏蔽此玩家请点 🚫 屏蔽", es = "🚩 Denuncia recibida. La revisaremos en 24 horas",
                    fr = "🚩 Signalement reçu. Nous le traiterons sous 24 h", de = "🚩 Meldung erhalten. Wir prüfen sie innerhalb von 24 Stunden",
                    pt = "🚩 Denúncia recebida. Vamos analisar em até 24 horas", ru = "🚩 Жалоба получена. Мы рассмотрим её в течение 24 часов",
                    ja = "🚩 通報を受け付けました。24時間以内に確認します", th = "🚩 รับเรื่องรายงานแล้ว จะตรวจสอบภายใน 24 ชม. แตะ 🚫 บล็อก เพื่อไม่ให้เจอผู้เล่นนี้", vi = "🚩 Đã nhận báo cáo. Sẽ xem xét trong 24 giờ. Nhấn 🚫 Chặn để không gặp người này", id = "🚩 Laporan diterima. Akan ditinjau dalam 24 jam. Ketuk 🚫 Blokir agar tak bertemu pemain ini", hi = "🚩 रिपोर्ट मिल गई। हम 24 घंटे में जाँच करेंगे। इस खिलाड़ी को न देखने के लिए 🚫 ब्लॉक दबाएँ", ar = "🚩 تم استلام البلاغ. سنراجعه خلال 24 ساعة. اضغط 🚫 حظر كي لا ترى هذا اللاعب", tw = "🚩 檢舉已提交，我們會在 24 小時內處理。要封鎖此玩家請點 🚫 封鎖")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message
            }
            _lobby.update { it.copy(info = msg) }
        }
    }

    /** 🚫 차단 */
    fun blockPlayer(uid: String, name: String) = socialAction({
        tr("🚫 ${name}님을 차단했어요. 서로 만나거나 요청을 보낼 수 없어요 (친구 창에서 해제)",
            "🚫 Blocked $name. You won't be matched or receive requests from them (unblock in Friends)",
            zh = "🚫 已屏蔽 $name。你们不会再匹配或收到请求（可在好友中解除）", es = "🚫 Bloqueaste a $name. No os emparejaremos (desbloquea en Amigos)",
            fr = "🚫 $name est bloqué. Vous ne serez plus mis en relation (débloquer dans Amis)",
            de = "🚫 $name blockiert. Ihr werdet nicht mehr zusammen gematcht (in Freunde aufheben)",
            pt = "🚫 $name bloqueado. Vocês não serão pareados (desbloqueie em Amigos)",
            ru = "🚫 $name заблокирован. Вас больше не сведут в матче (разблокировать в «Друзья»)",
            ja = "🚫 ${name}さんをブロックしました。マッチングや申請は届きません（友だち画面で解除）", th = "🚫 บล็อก ${name} แล้ว จะไม่ถูกจับคู่หรือได้รับคำขอจากเขา (ปลดบล็อกได้ที่เพื่อน)", vi = "🚫 Đã chặn ${name}. Sẽ không ghép trận hay nhận lời mời từ họ (bỏ chặn trong Bạn bè)", id = "🚫 ${name} diblokir. Kamu tak akan dipasangkan atau menerima permintaan darinya (buka blokir di Teman)", hi = "🚫 ${name} को ब्लॉक किया। उनसे मैच या अनुरोध नहीं आएँगे (दोस्त में अनब्लॉक करें)", ar = "🚫 تم حظر ${name}. لن تُطابَق معه ولن تصلك طلباته (إلغاء الحظر من الأصدقاء)", tw = "🚫 已封鎖 ${name}。你們不會再配對或收到請求（可在好友中解除）")
    }) { repo.blockPlayer(uid); null }

    fun unblockPlayer(uid: String) = socialAction({
        tr("차단을 해제했어요", "Unblocked", zh = "已解除屏蔽", es = "Desbloqueado", fr = "Débloqué", de = "Blockierung aufgehoben", pt = "Desbloqueado", ru = "Разблокировано", ja = "ブロックを解除しました", th = "ปลดบล็อกแล้ว", vi = "Đã bỏ chặn", id = "Blokir dibuka", hi = "अनब्लॉक किया", ar = "تم إلغاء الحظر", tw = "已解除封鎖")
    }) { repo.unblockPlayer(uid); null }

    /** 🎁 친구 한 명에게 점수 선물 (하루 한 번, 친구 점수 +3 · 내 점수는 그대로) */
    fun giftFriend(p: SocialPlayer) = socialAction({
        tr("🎁 ${p.name}님에게 ${OnlineRepository.GIFT_POINTS}점을 선물했어요!", "🎁 Gave ${p.name} ${OnlineRepository.GIFT_POINTS} pts!",
            zh = "🎁 已送给 ${p.name} ${OnlineRepository.GIFT_POINTS} 分！", es = "🎁 ¡Regalaste ${OnlineRepository.GIFT_POINTS} pts a ${p.name}!", ja = "🎁 ${p.name}さんに${OnlineRepository.GIFT_POINTS}点をプレゼントしました！", th = "🎁 ให้ ${p.name} ${OnlineRepository.GIFT_POINTS} แต้มแล้ว!", vi = "🎁 Đã tặng ${p.name} ${OnlineRepository.GIFT_POINTS} điểm!", id = "🎁 Memberi ${p.name} ${OnlineRepository.GIFT_POINTS} poin!", hi = "🎁 ${p.name} को ${OnlineRepository.GIFT_POINTS} अंक दिए!", ar = "🎁 أهديت ${p.name} ${OnlineRepository.GIFT_POINTS} نقطة!", fr = "🎁 Tu as offert ${OnlineRepository.GIFT_POINTS} pts à ${p.name} !", de = "🎁 ${p.name} ${OnlineRepository.GIFT_POINTS} Pkt geschenkt!", pt = "🎁 Você deu ${OnlineRepository.GIFT_POINTS} pts para ${p.name}!", ru = "🎁 Вы подарили ${p.name} ${OnlineRepository.GIFT_POINTS} очк.!", tw = "🎁 已送給 ${p.name} ${OnlineRepository.GIFT_POINTS} 分！")
    }) { repo.giftFriend(p.uid); null }

    /** 🎁 친구들이 준 선물 모두 받기 (팝업 · 친구 목록의 받기 버튼) */
    fun claimGifts() = socialAction({ n ->
        val pts = n?.toIntOrNull() ?: 0
        _lobby.update { it.copy(giftPopupClosed = true) }
        if (pts <= 0) null
        else tr("🎁 친구 선물 ${pts}점을 받았어요!", "🎁 You got $pts pts from friends!", zh = "🎁 收到好友礼物 $pts 分！", es = "🎁 ¡Recibiste $pts pts de tus amigos!", ja = "🎁 友だちから${pts}点を受け取りました！", th = "🎁 ได้ ${pts} แต้มจากเพื่อน!", vi = "🎁 Nhận ${pts} điểm từ bạn bè!", id = "🎁 Dapat ${pts} poin dari teman!", hi = "🎁 दोस्तों से ${pts} अंक मिले!", ar = "🎁 حصلت على ${pts} نقطة من أصدقائك!", fr = "🎁 Tes amis t’ont offert ${pts} pts !", de = "🎁 Du hast ${pts} Pkt von Freunden bekommen!", pt = "🎁 Você ganhou ${pts} pts dos amigos!", ru = "🎁 Друзья подарили вам ${pts} очк.!", tw = "🎁 收到好友禮物 ${pts} 分！")
    }) { repo.claimGifts().toString() }

    /** 선물 팝업 닫기 (선물은 그대로 남아 친구 목록에서 받을 수 있음) */
    fun closeGiftPopup() = _lobby.update { it.copy(giftPopupClosed = true) }

    /** 🎁 선물 팝업 켜기/끄기 (이 기기에 저장) */
    fun setGiftPopup(on: Boolean) {
        prefs.edit().putBoolean("giftPopupOn", on).apply()
        _lobby.update { it.copy(giftPopupOn = on) }
    }

    /** 🎁 오늘 아직 안 준 친구 모두에게 선물 */
    fun giftAllFriends() = socialAction({ n ->
        val c = n?.toIntOrNull() ?: 0
        if (c == 0) tr("오늘은 모든 친구에게 이미 선물했어요", "You already gifted all your friends today", zh = "今天已经给所有好友送过了", es = "Hoy ya regalaste a todos tus amigos", ja = "今日はもう全員にプレゼントしました", th = "วันนี้คุณให้ของขวัญเพื่อนครบทุกคนแล้ว", vi = "Hôm nay bạn đã tặng quà hết bạn bè rồi", id = "Hari ini kamu sudah memberi hadiah ke semua teman", hi = "आज आप सभी दोस्तों को तोहफ़ा दे चुके हैं", ar = "لقد أهديت كل أصدقائك اليوم", fr = "Tu as déjà fait un cadeau à tous tes amis aujourd’hui", de = "Du hast heute schon allen Freunden etwas geschenkt", pt = "Você já presenteou todos os amigos hoje", ru = "Сегодня вы уже подарили очки всем друзьям", tw = "今天已經給所有好友送過了")
        else tr("🎁 친구 ${c}명에게 ${OnlineRepository.GIFT_POINTS}점씩 선물했어요!", "🎁 Gave ${OnlineRepository.GIFT_POINTS} pts to $c friends!",
            zh = "🎁 已给 $c 位好友各送 ${OnlineRepository.GIFT_POINTS} 分！", es = "🎁 ¡Regalaste ${OnlineRepository.GIFT_POINTS} pts a $c amigos!", ja = "🎁 友だち${c}人に${OnlineRepository.GIFT_POINTS}点ずつプレゼントしました！", th = "🎁 ให้ ${OnlineRepository.GIFT_POINTS} แต้มแก่เพื่อน ${c} คน!", vi = "🎁 Đã tặng ${OnlineRepository.GIFT_POINTS} điểm cho ${c} bạn!", id = "🎁 Memberi ${OnlineRepository.GIFT_POINTS} poin ke ${c} teman!", hi = "🎁 ${c} दोस्तों को ${OnlineRepository.GIFT_POINTS} अंक दिए!", ar = "🎁 أهديت ${OnlineRepository.GIFT_POINTS} نقطة إلى ${c} أصدقاء!", fr = "🎁 ${OnlineRepository.GIFT_POINTS} pts offerts à ${c} amis !", de = "🎁 ${OnlineRepository.GIFT_POINTS} Pkt an ${c} Freunde verschenkt!", pt = "🎁 ${OnlineRepository.GIFT_POINTS} pts dados para ${c} amigos!", ru = "🎁 ${OnlineRepository.GIFT_POINTS} очк. подарено ${c} друзьям!", tw = "🎁 已給 ${c} 位好友各送 ${OnlineRepository.GIFT_POINTS} 分！")
    }) { repo.giftFriend(null).toString() }

    fun searchPlayer(name: String) {
        if (name.isBlank()) return
        socialAction {
            val found = repo.findPlayer(name)
            _lobby.update { it.copy(search = found) }
            null
        }
    }

    fun clearSearch() = _lobby.update { it.copy(search = null) }

    /** 받은 대전 요청 수락 → 바로 대전 시작 */
    fun acceptChallenge(c: IncomingChallenge) {
        dismissedChallenges += c.code
        _lobby.update { ui -> ui.copy(challenges = ui.challenges.filter { it.code != c.code }) }
        if (_screen.value != Screen.Lobby || joiningBattle) return
        stopBackgroundMatch()
        joiningBattle = true
        viewModelScope.launch {
            try {
                startOnlineGame(repo.joinFriendRoom(c.code, country))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(info = e.message) }
            } finally {
                joiningBattle = false
            }
        }
    }

    fun declineChallenge(c: IncomingChallenge) {
        dismissedChallenges += c.code
        _lobby.update { ui -> ui.copy(challenges = ui.challenges.filter { it.code != c.code }) }
        viewModelScope.launch { repo.declineChallenge(c.code) }
    }

    /** 닉네임 바꾸기: 첫 변경은 무료, 그다음은 ✏️ 변경권 1장 (서버가 판단) */
    fun rename(name: String) {
        if (uid == null || name.isBlank()) return
        shopAction(tr("✏️ 닉네임을 바꿨어요!", "✏️ Nickname changed!", zh = "✏️ 昵称已更改！", es = "✏️ ¡Apodo cambiado!", fr = "✏️ Pseudo modifié !",
            de = "✏️ Spitzname geändert!", pt = "✏️ Apelido alterado!", ru = "✏️ Ник изменён!", ja = "✏️ ニックネームを変更しました！", th = "✏️ เปลี่ยนชื่อเล่นแล้ว!", vi = "✏️ Đã đổi biệt danh!", id = "✏️ Nama panggilan diganti!", hi = "✏️ निकनेम बदल गया!", ar = "✏️ تم تغيير الاسم المستعار!", tw = "✏️ 暱稱已更改！")) { repo.rename(name) }
    }

    // ---------- 랜덤 매칭 ----------

    /**
     * 랜덤 매칭: 10초 동안 매칭 화면에서 찾고, 없으면 AI와 먼저 대결.
     * 🔁 그동안에도 (매칭 버튼을 누른 때부터) 10분까지 대기열에 남아 사람 상대를 계속 찾다가,
     * 잡히면 AI 대전은 점수 없이 끝내고 바로 사람과의 대전으로 넘어감. 로비·상점에 있어도 마찬가지.
     */
    fun startMatching() {
        if (_lobby.value.profile == null) return
        // 뒤에서 찾는 중에 다시 누르면 처음부터 새로 (매칭 화면 10초 + 10분)
        val old = matchJob?.takeIf { it.isActive }
        if (old != null && _lobby.value.bgMatchUntil == null) return
        val started = System.currentTimeMillis()
        // 지난번 매칭 오류 문구가 남아 있지 않게
        _lobby.update { it.copy(error = null) }
        _screen.value = Screen.Matching(started)
        matchJob = viewModelScope.launch {
            old?.cancelAndJoin()
            try {
                val gameId = repo.findMatch(country, leaveOnTimeout = false)
                if (gameId != null) {
                    startOnlineGame(gameId)
                    return@launch
                }
                // 10초 동안 사람 상대가 없으면 AI와 대결, 그동안에도 뒤에서 계속 찾음
                if (!foreground) {
                    // 서버가 "매칭에서 넘어옴"을 확인한 뒤 대기열에서 뺌
                    startAiGame(AiLevel.NORMAL, fallback = true, leaveQueue = true)
                    return@launch
                }
                val until = started + OnlineRepository.MATCH_BACKGROUND_MS
                _lobby.update { it.copy(bgMatchUntil = until) }
                startAiGame(AiLevel.NORMAL, fallback = true)
                val found = repo.findMatch(
                    country,
                    timeoutMs = (until - System.currentTimeMillis()).coerceAtLeast(0),
                    pollMs = OnlineRepository.MATCH_BACKGROUND_POLL_MS,
                )
                _lobby.update { it.copy(bgMatchUntil = null) }
                if (found != null) switchToHumanGame(found)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_lobby.value.bgMatchUntil != null) {
                    // 뒤에서 찾다가 난 오류는 조용히 그만 찾기 (하던 AI 대전은 그대로)
                    _lobby.update { it.copy(bgMatchUntil = null) }
                    withContext(NonCancellable) { runCatching { repo.leaveQueue() } }
                    return@launch
                }
                withContext(NonCancellable) { runCatching { repo.leaveQueue() } }
                // 일시적 오류는 안내 문장 그대로 (앞에 "매칭 중 문제가…"를 붙이지 않음)
                val temporary = (e as? ServerException)?.temporary == true
                _lobby.update { it.copy(error = if (temporary) e.message else tr("매칭 중 문제가 생겼어요: ${e.message}", "Matching failed: ${e.message}", zh = "匹配失败：${e.message}", hi = "मैचिंग विफल: ${e.message}", es = "Error al emparejar: ${e.message}", fr = "Échec du matchmaking : ${e.message}", ar = "فشلت المطابقة: ${e.message}", de = "Matchmaking fehlgeschlagen: ${e.message}", pt = "Falha no pareamento: ${e.message}", ru = "Ошибка подбора: ${e.message}", ja = "マッチングに失敗しました：${e.message}", th = "จับคู่ไม่สำเร็จ: ${e.message}", vi = "Ghép trận thất bại: ${e.message}", id = "Gagal mencari lawan: ${e.message}", tw = "配對失敗：${e.message}")) }
                _screen.value = Screen.Lobby
            }
        }
    }

    fun cancelMatching() {
        matchJob?.cancel()
        matchJob = null
        _lobby.update { it.copy(bgMatchUntil = null) }
        _screen.value = Screen.Lobby
        tryJoinPendingBattle()
    }

    /** 🔁 뒤에서 사람 상대 찾기 그만 (대기열에서 빠짐). 하던 AI 대전·화면은 그대로 */
    fun stopBackgroundMatch() {
        if (_lobby.value.bgMatchUntil == null) return
        matchJob?.cancel()
        matchJob = null
        _lobby.update { it.copy(bgMatchUntil = null) }
    }

    /**
     * 🔁 뒤에서 찾던 사람 상대가 잡힘: 매칭을 기다리며 하던 AI 대전은 점수 없이 끝내고(서버가 확인) 바로 입장.
     * 로비·상점에 있었어도 바로 입장 (그 사람은 이미 대전을 시작했으니까).
     */
    private suspend fun switchToHumanGame(gameId: String) {
        val g = _game.value
        val aiId = onlineGameId
        if (_screen.value == Screen.Game && g.scoredAi && !g.finished && aiId != null) {
            // 서버: 대기열이 AI 대전보다 나중에 만든 게임으로 잡혀 있으면 기권이 아니라 점수 없이 끝냄
            withContext(NonCancellable) { repo.forfeit(aiId) }
        }
        localTimerJob?.cancel()
        localTimerJob = null
        startOnlineGame(gameId)
        _game.update {
            it.copy(notice = tr("🎉 사람 상대를 찾았어요! AI 대전은 점수 없이 끝났어요", "🎉 Found a real opponent! The AI game ended with no score change",
                zh = "🎉 找到真人对手了！AI 对战不计分结束", hi = "🎉 असली विरोधी मिल गया! AI गेम बिना अंकों के खत्म हुआ",
                es = "🎉 ¡Encontramos un rival real! La partida con la IA terminó sin puntos", fr = "🎉 Un vrai adversaire est là ! La partie contre l’IA s’arrête sans points",
                ar = "🎉 وجدنا خصمًا حقيقيًا! انتهت مباراة الذكاء الاصطناعي بلا نقاط", de = "🎉 Echter Gegner gefunden! Die KI-Partie endet ohne Punkte",
                pt = "🎉 Rival de verdade encontrado! A partida contra a IA terminou sem pontos", ru = "🎉 Найден живой соперник! Игра с ИИ закончилась без очков",
                ja = "🎉 人の相手が見つかった！AI対戦は点数なしで終了", th = "🎉 เจอคู่แข่งตัวจริงแล้ว! เกม AI จบแบบไม่นับแต้ม",
                vi = "🎉 Đã tìm thấy đối thủ thật! Trận với AI kết thúc không tính điểm", id = "🎉 Lawan sungguhan ditemukan! Laga AI selesai tanpa poin", tw = "🎉 找到真人對手了！AI 對戰不計分結束"))
        }
    }

    private fun startOnlineGame(gameId: String, fallbackAi: Boolean = false, showIntro: Boolean = true) {
        val me = uid ?: return
        onlineGameId = gameId
        gameJob?.cancel()
        _game.value = GameUi(online = true, busy = true, gameId = gameId, fallbackAi = fallbackAi, showIntro = showIntro)
        _screen.value = Screen.Game
        gameJob = viewModelScope.launch {
            var lastMove = -1
            // 🤖 AI 차례가 시작된 때 (AI가 멈춘 것 같으면 서버에 이어서 두게 함)
            var aiTurnSince: Long? = null
            launch {
                // 상대 시간 초과 감시
                while (isActive) {
                    delay(1_000)
                    val g = _game.value
                    aiTurnSince?.let {
                        if (!g.finished && System.currentTimeMillis() - it > OnlineRepository.AI_STUCK_MS) {
                            aiTurnSince = System.currentTimeMillis()
                            repo.claimTimeout(gameId)
                        }
                    }
                    val deadline = g.turnDeadline ?: continue
                    // 온라인은 상대가 시간 초과면, AI 대전은 내가 시간 초과면 서버에 알림 (판정은 서버가)
                    val lateIsMe = g.aiLevel != null
                    if (!g.finished && (g.turn == g.mySide) == lateIsMe &&
                        System.currentTimeMillis() > deadline + OnlineRepository.TIMEOUT_GRACE_MS
                    ) {
                        repo.claimTimeout(gameId)
                    }
                }
            }
            var emotesStarted = false
            repo.gameFlow(gameId).collect { og ->
                if (og == null) return@collect
                val side = og.sideOf(me) ?: return@collect
                _game.update { cur -> cur.merge(og, side, lastMove) }
                lastMove = og.moveNo
                aiTurnSince = if (og.vsAi != null && !og.finished && og.turn != side) System.currentTimeMillis() else null
                // 👋 상대 이모지 듣기 (사람끼리 대전만)
                if (!emotesStarted && og.vsAi == null) {
                    emotesStarted = true
                    val oppUid = if (side == Side.CAT) og.hamUid else og.catUid
                    launch { listenEmotes(gameId, oppUid) }
                }
            }
        }
    }

    /** 🎭 변신 알림 한 줄 ([skin]이 MORPH 그대로면 변신 실패) */
    private fun morphLine(skin: Animal?, mine: Boolean): String {
        val a = skin ?: Animal.MORPH
        if (a == Animal.MORPH) {
            return if (mine) tr("🎭 변신… 실패! 이번 판은 그대로예요", "🎭 Transform… fail! Staying as is this time",
                zh = "🎭 变身……失败！这局保持原样", es = "🎭 Transformación… ¡fallida!", fr = "🎭 Transformation… ratée !",
                de = "🎭 Verwandlung… misslungen!", pt = "🎭 Transformação… falhou!", ru = "🎭 Превращение… не вышло!", ja = "🎭 へんしん…失敗！今回はそのまま", th = "🎭 แปลงร่าง… ไม่สำเร็จ! ตานี้เป็นแบบเดิม", vi = "🎭 Biến hình… thất bại! Trận này giữ nguyên", id = "🎭 Berubah… gagal! Kali ini tetap seperti semula", hi = "🎭 रूप बदलना… विफल! इस बार वैसे ही रहेंगे", ar = "🎭 تحوّل… فشل! ستبقى كما أنت هذه المرة", tw = "🎭 變身……失敗！這局保持原樣")
            else tr("🎭 상대 변신… 실패!", "🎭 Rival's transform… failed!", zh = "🎭 对手变身……失败！", es = "🎭 ¡El rival no logró transformarse!",
                fr = "🎭 L’adversaire a raté sa transformation !", de = "🎭 Gegner-Verwandlung misslungen!", pt = "🎭 O rival falhou na transformação!", ru = "🎭 Соперник не превратился!", ja = "🎭 相手のへんしん…失敗！", th = "🎭 คู่แข่งแปลงร่าง… ไม่สำเร็จ!", vi = "🎭 Đối thủ biến hình… thất bại!", id = "🎭 Lawan berubah… gagal!", hi = "🎭 विरोधी का रूप बदलना… विफल!", ar = "🎭 تحوّل الخصم… فشل!", tw = "🎭 對手變身……失敗！")
        }
        return if (mine) tr("🎭 펑! ${a.label} 변신! 이제부터 효과도 그대로", "🎭 Poof! You became ${a.label} — its effect is on!",
            zh = "🎭 砰！变身为${a.label}！效果开启", es = "🎭 ¡Puf! Ahora eres ${a.label}, con su efecto", fr = "🎭 Pouf ! Tu deviens ${a.label}, avec son effet",
            de = "🎭 Puff! Du bist jetzt ${a.label} – mit Effekt", pt = "🎭 Puf! Você virou ${a.label}, com o efeito", ru = "🎭 Пуф! Теперь вы ${a.label} — с эффектом", ja = "🎭 ポン！${a.label}にへんしん！効果もそのまま", th = "🎭 ปุ๊บ! คุณกลายเป็น ${a.label} — ได้พลังด้วย!", vi = "🎭 Bùm! Bạn biến thành ${a.label} — hiệu ứng đã bật!", id = "🎭 Puf! Kamu jadi ${a.label} — efeknya aktif!", hi = "🎭 पूफ़! आप ${a.label} बन गए — उसका असर चालू है!", ar = "🎭 بوف! أصبحت ${a.label} — تأثيره يعمل الآن!", tw = "🎭 砰！變身為${a.label}！效果開啟")
        else tr("🎭 펑! 상대 변신 → ${a.label}", "🎭 Poof! Your rival became ${a.label}",
            zh = "🎭 砰！对手变成了${a.label}", es = "🎭 ¡Puf! Tu rival ahora es ${a.label}", fr = "🎭 Pouf ! L’adversaire devient ${a.label}",
            de = "🎭 Puff! Dein Gegner ist jetzt ${a.label}", pt = "🎭 Puf! O rival virou ${a.label}", ru = "🎭 Пуф! Соперник стал: ${a.label}", ja = "🎭 ポン！相手が${a.label}にへんしん", th = "🎭 ปุ๊บ! คู่แข่งกลายเป็น ${a.label}", vi = "🎭 Bùm! Đối thủ biến thành ${a.label}", id = "🎭 Puf! Lawan jadi ${a.label}", hi = "🎭 पूफ़! विरोधी ${a.label} बन गया", ar = "🎭 بوف! أصبح خصمك ${a.label}", tw = "🎭 砰！對手變成了${a.label}")
    }

    private fun GameUi.merge(og: OnlineGame, side: Side, lastMove: Int): GameUi {
        val newMove = og.moveNo != lastMove && og.moveNo > 0
        // 🧶 털실냥 분할 💰 · 📦 상자냥이 뽁뽁이를 챙김 · 🐈‍⬛ 목숨으로 부활: 수 설명 위에 한 줄
        val catLines = if (!newMove) emptyList() else listOfNotNull(
            if (og.lastMove is Move.Split && og.lastCoins > 0 && Animal.YARN_CAT in og.fxOf(og.lastBy ?: side)) NewCatText.yarnLine(og.lastCoins) else null,
            if (og.lastBoxSave) NewCatText.boxLine else null,
            if (og.lastNineLife) NewCatText.nineLine else null,
        )
        val moveLog = if (newMove && og.lastDesc.isNotBlank()) (catLines + listOf(og.lastDesc) + log).take(30) else log
        // 🎭 방금 변신했으면 맨 위에 "펑! ○○ 변신!" 한 줄
        val iMorphed = if (side == Side.CAT) og.catMorphed else og.hamMorphed
        val theyMorphed = if (side == Side.CAT) og.hamMorphed else og.catMorphed
        val morphLines = listOfNotNull(
            if (iMorphed && !myMorphed) morphLine(og.skinOf(side), mine = true) else null,
            if (theyMorphed && !opponentMorphed) morphLine(og.skinOf(side.opponent), mine = false) else null,
        )
        val log = if (morphLines.isEmpty()) moveLog else (morphLines + moveLog).take(30)
        val explosion = if (newMove && og.explodedSide != null) {
            Explosion(og.explodedSide, og.explodedIndex, og.moveNo)
        } else {
            explosion
        }
        val shot = og.lastMove?.takeIf { newMove && lastMove >= 0 && og.lastBy != null }
            ?.let { shotOf(og.lastBy!!, it, og.moveNo) }
            ?.let { if (it.kind == ShotKind.REVIVE && og.lastNineLife) it.copy(nine = true, nineLeft = og.lastNineLeft) else it }
        // 💰 복냥이(+1) · 🐉 아기 용(+2): 맞은 방울에서 동전이 튀어나옴
        val gained = if (og.lastCoins > 0) og.lastCoins else if (og.lastLucky) 1 else 0
        // 📦 상자냥: 막은 방울에서 상자에 쏙 + 가운데 카드
        val boxHit = (og.lastMove as? Move.Add)?.takeIf { newMove && og.lastBoxSave && og.lastBy != null }
            ?.let { BoxSave(og.lastBy!!.opponent, it.to, og.moveNo, og.lastBoxWraps) }
        // 🧶 털실냥: 분할한 내 방울에서 💰 +2
        val luckyHit = og.lastBy?.takeIf { newMove && gained > 0 }?.let { by ->
            when (val m = og.lastMove) {
                is Move.Add -> LuckyHit(by, m.to, og.moveNo, gained)
                is Move.Split -> LuckyHit(by, m.from, og.moveNo, gained, own = true)
                else -> null
            }
        }
        return copy(
            lastShot = shot ?: lastShot,
            lucky = luckyHit ?: lucky,
            boxSave = boxHit ?: boxSave,
            board = og.board,
            mySide = side,
            turn = og.turn,
            myName = if (side == Side.CAT) og.catName else og.hamName,
            opponentName = og.stage?.let { com.bubble.game.game.Stages.of(it).cat.label } ?: og.vsAi?.let { tr("AI 친구 (${it.label})", "AI Buddy (${it.label})", zh = "AI 伙伴（${it.label}）", hi = "AI दोस्त (${it.label})", es = "Amigo IA (${it.label})", fr = "Copain IA (${it.label})", ar = "رفيق الذكاء الاصطناعي (${it.label})", de = "KI-Kumpel (${it.label})", pt = "Amigo IA (${it.label})", ru = "ИИ-друг (${it.label})", ja = "AIフレンド（${it.label}）", th = "เพื่อน AI (${it.label})", vi = "Bạn AI (${it.label})", id = "Teman AI (${it.label})", tw = "AI 夥伴（${it.label}）") }
                ?: if (side == Side.CAT) og.hamName else og.catName,
            opponentScore = if (side == Side.CAT) og.hamScore else og.catScore,
            finished = og.finished,
            winner = og.winner,
            reason = og.reason,
            log = log,
            explosion = explosion,
            // AI 대전은 시간 제한 없음
            // AI 대전은 내 차례에만 시간 제한 (AI 차례는 표시 안 함)
            turnDeadline = if (og.vsAi != null && og.turn != side) null else og.turnStartedAt + og.turnMsOf(og.turn),
            turnSec = if (og.vsAi != null && og.turn != side) null else (og.turnMsOf(og.turn) / 1000).toInt(),
            aiLevel = og.vsAi,
            stage = og.stage,
            stageCoins = og.stageCoins,
            stagePotions = og.stagePotions,
            stageWraps = og.stageWraps,
            mySkin = og.skinOf(side),
            myClock = og.clockOf(side),
            opponentClock = og.clockOf(side.opponent),
            myFx = og.fxOf(side),
            opponentFx = og.fxOf(side.opponent),
            hintUsed = og.hintUsed,
            hint = if (newMove || og.finished) null else hint,
            treasureCoins = if (og.winner == side) og.treasureCoins else 0,
            treasurePotions = if (og.winner == side) og.treasurePotions else 0,
            santaCoins = if (og.winner == side) og.santaCoins else 0,
            crownCoins = if (og.winner == side) og.crownCoins else 0,
            spaceStars = if (og.winner == side) og.spaceStars else 0,
            spacePotions = if (og.winner == side) og.spacePotions else 0,
            pirateCoins = if (og.winner == side) og.pirateCoins else 0,
            pirateMap = if (og.winner == side) og.pirateMap else 0,
            strayCoins = if (og.winner != null && og.winner != side) og.strayCoins else 0,
            spyLoot = if (og.winner == side) og.spyLoot else emptyList(),
            nightCoins = if (og.winner == side) og.nightCoins else 0,
            myRibbons = og.ribbonsOf(side),
            opponentRibbons = og.ribbonsOf(side.opponent),
            myCountry = og.countryOf(side),
            opponentCountry = og.countryOf(side.opponent),
            myLand = og.landOf(side),
            opponentLand = og.landOf(side.opponent),
            myScore = og.scoreOf(side),
            myBoost = og.boostOf(side),
            friend = og.vsFriend,
            canEmote = og.vsAi == null && !og.finished,
            friendRated = og.rated,
            noLossPenalty = og.vsAi != null && og.fromMatch,
            opponentSkin = og.skinOf(side.opponent),
            scoreDelta = og.deltaFor(side),
            scoreBonus = og.bonusFor(side),
            rabbitStreak = if (og.winner == side) og.rabbitStreak else 0,
            rabbitCoins = if (og.winner == side) og.rabbitCoins else 0,
            unicornCoins = if (og.winner == side) og.unicornCoins else 0,
            myShield = if (side == Side.CAT) og.catShield else og.hamShield,
            shieldReady = _lobby.value.profile?.knightDay != com.bubble.game.data.OnlineRepository.today(),
            myMorph = if (side == Side.CAT) og.catMorph else og.hamMorph,
            opponentMorph = if (side == Side.CAT) og.hamMorph else og.catMorph,
            myMorphed = iMorphed,
            opponentMorphed = theyMorphed,
            gameCoins = if (side == Side.CAT) og.catCoins else og.hamCoins,
            notice = if (newMove) null else notice,
            busy = false,
        )
    }

    // ---------- 🗺️ 햄스터 모험 (이야기 스테이지) ----------

    /** 로비의 모험 팝업에서 펼친 스테이지 번호 (null = 팝업 닫힘) */
    private val _adventure = MutableStateFlow<Int?>(null)
    val adventure: StateFlow<Int?> = _adventure

    fun openAdventure(stage: Int = com.bubble.game.game.Stages.next(_lobby.value.profile?.stageClear ?: 0)) {
        _adventure.value = stage
    }

    fun closeAdventure() { _adventure.value = null }

    /** 스테이지 대전 시작. 보상을 서버가 주므로 서버에 연결됐을 때만 (안 되면 로비에 안내) */
    fun startStage(stage: Int) {
        if (uid == null) return
        stopBackgroundMatch()
        _adventure.value = null
        gameJob?.cancel()
        localTimerJob?.cancel()
        onlineGameId = null
        val s = com.bubble.game.game.Stages.of(stage)
        _lobby.update { it.copy(error = null) }
        _game.value = GameUi(
            online = true, busy = true, aiLevel = AiLevel.EASY, stage = stage, showIntro = false,
            opponentName = s.cat.label, opponentSkin = s.cat,
        )
        _screen.value = Screen.Game
        gameJob = viewModelScope.launch {
            try {
                startOnlineGame(repo.startStage(stage, country), showIntro = false)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _screen.value = Screen.Lobby
                _lobby.update { it.copy(error = StageText.failed) }
            }
        }
    }

    /** 결과 화면의 "다음 이야기": 로비로 돌아가 [stage]번 이야기를 펼침 */
    fun nextStage(stage: Int) {
        leaveGame()
        openAdventure(stage)
    }

    // ---------- AI 연습 ----------

    private var ai: Ai? = null

    /** [again]: 끝난 AI 판에서 "한 판 더" (직전 판이 매칭 대기 중 판이었고 아직 찾는 중이면 이 판도 져서 감점 없음) */
    fun startAiGame(level: AiLevel, fallback: Boolean = false, leaveQueue: Boolean = false, again: Boolean = false) {
        // 🔁 뒤에서 사람 상대를 찾는 중이어도 AI 대전은 그대로 (한 판 더 해도 계속 찾고, 잡히면 넘어감)
        // 로그인했으면 점수가 걸린 서버 AI 대전, 아니면 폰 안에서 하는 연습
        if (repo.available && uid != null && _lobby.value.profile != null) {
            // 🎲 매칭에서 넘어온 판, 그 판에서 이어 누른 "한 판 더"만 져도 감점 없음 (로비에서 고른 판은 감점, 대기열은 서버가 확인)
            val fromMatch = fallback || (again && _game.value.noLossPenalty && _lobby.value.bgMatchUntil != null)
            gameJob?.cancel()
            onlineGameId = null
            _game.value = GameUi(online = true, busy = true, aiLevel = level, opponentName = tr("AI 친구 (${level.label})", "AI Buddy (${level.label})", zh = "AI 伙伴（${level.label}）", hi = "AI दोस्त (${level.label})", es = "Amigo IA (${level.label})", fr = "Copain IA (${level.label})", ar = "رفيق الذكاء الاصطناعي (${level.label})", de = "KI-Kumpel (${level.label})", pt = "Amigo IA (${level.label})", ru = "ИИ-друг (${level.label})", ja = "AIフレンド（${level.label}）", th = "เพื่อน AI (${level.label})", vi = "Bạn AI (${level.label})", id = "Teman AI (${level.label})", tw = "AI 夥伴（${level.label}）"))
            _screen.value = Screen.Game
            gameJob = viewModelScope.launch {
                try {
                    // 직접 고른 AI 대전은 VS 소개 없이 바로 (매칭 실패로 넘어온 AI 대전만 안내)
                    startOnlineGame(repo.startAiGame(level, country, fromMatch = fromMatch, leaveQueue = leaveQueue), fallbackAi = fallback, showIntro = fallback)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // 서버에 연결할 수 없으면 점수 없는 연습으로라도 계속 플레이
                    startLocalAiGame(level)
                    _game.update {
                        it.copy(
                            notice = tr(
"서버에 연결할 수 없어 점수 없는 연습으로 진행해요",
"Can't reach the server, so this is an unscored practice game",
zh = "无法连接服务器，本局为不计分练习", hi = "सर्वर तक नहीं पहुँच पाए, यह बिना अंकों का अभ्यास गेम है", es = "No hay conexión con el servidor; esta es una práctica sin puntos", fr = "Serveur injoignable : partie d’entraînement sans points", ar = "تعذّر الوصول إلى الخادم، هذه مباراة تدريب بلا نقاط", de = "Server nicht erreichbar, das ist eine Übungspartie ohne Punkte", pt = "Sem conexão com o servidor; esta é uma partida de treino sem pontos", ru = "Сервер недоступен, это тренировка без очков", ja = "サーバーに接続できないため、点数なしの練習になります", th = "ติดต่อเซิร์ฟเวอร์ไม่ได้ เกมนี้จึงเป็นการฝึกที่ไม่นับแต้ม", vi = "Không kết nối được máy chủ nên đây là trận tập không tính điểm", id = "Server tak terjangkau, jadi ini laga latihan tanpa poin", tw = "無法連接伺服器，本局為不計分練習",
) + " (${e.message ?: "error"})",
                        )
                    }
                }
            }
            return
        }
        startLocalAiGame(level)
    }

    private fun startLocalAiGame(level: AiLevel) {
        gameJob?.cancel()
        onlineGameId = null
        ai = Ai(level)
        val mySide = if (Random.nextBoolean()) Side.CAT else Side.HAMSTER
        _game.value = GameUi(
            online = false,
            mySide = mySide,
            myName = _lobby.value.profile?.name ?: tr("나", "Me", zh = "我", hi = "मैं", es = "Yo", fr = "Moi", ar = "أنا", de = "Ich", pt = "Eu", ru = "Я", ja = "自分", th = "ฉัน", vi = "Tôi", id = "Aku", tw = "我"),
            opponentName = tr("AI 친구 (${level.label})", "AI Buddy (${level.label})", zh = "AI 伙伴（${level.label}）", hi = "AI दोस्त (${level.label})", es = "Amigo IA (${level.label})", fr = "Copain IA (${level.label})", ar = "رفيق الذكاء الاصطناعي (${level.label})", de = "KI-Kumpel (${level.label})", pt = "Amigo IA (${level.label})", ru = "ИИ-друг (${level.label})", ja = "AIフレンド（${level.label}）", th = "เพื่อน AI (${level.label})", vi = "Bạn AI (${level.label})", id = "Teman AI (${level.label})", tw = "AI 夥伴（${level.label}）"),
            mySkin = _lobby.value.profile?.equipped?.takeUnless { it.rankOnly && (_lobby.value.profile?.score ?: 0) < it.rankMin },
            myRibbons = (_lobby.value.profile?.winStreak ?: 0).coerceIn(0, com.bubble.game.game.Shop.RABBIT_MAX_RIBBONS),
            aiLevel = level,
            turnDeadline = if (mySide == Side.CAT) System.currentTimeMillis() + level.turnSec * 1000L else null,
            turnSec = if (mySide == Side.CAT) level.turnSec else null,
        )
        _screen.value = Screen.Game
        gameJob = viewModelScope.launch { aiTurnIfNeeded() }
        // 연습 게임도 내 차례 시간 제한 (넘기면 패배)
        localTimerJob?.cancel()
        localTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(200)
                val g = _game.value
                val deadline = g.turnDeadline ?: continue
                if (!g.online && !g.finished && g.turn == g.mySide && System.currentTimeMillis() > deadline) {
                    _game.value = g.copy(finished = true, winner = g.mySide.opponent, reason = "timeout", busy = false, turnDeadline = null)
                }
            }
        }
    }

    private var localTimerJob: Job? = null

    private suspend fun aiTurnIfNeeded() {
        val g = _game.value
        if (g.online || g.finished || g.turn == g.mySide) return
        _game.update { it.copy(busy = true) }
        // 생각하는 척. 쉬움은 처음 하는 사람이 판을 볼 수 있게 1초쯤 더 천천히
        delay(Random.nextLong(700, 1_400) + if (g.aiLevel == AiLevel.EASY) 1_000 else 0)
        val move = ai?.choose(g.board, g.turn) ?: return
        applyLocal(g.turn, move)
    }

    private fun applyLocal(side: Side, move: Move) {
        val g = _game.value
        if (!GameLogic.isLegal(g.board, side, move)) return
        val r = GameLogic.apply(g.board, side, move)
        val w = r.board.winner()
        val id = (g.explosion?.id ?: 0) + 1
        _game.value = g.copy(
            board = r.board,
            turn = side.opponent,
            finished = w != null,
            winner = w,
            reason = if (w != null) "normal" else "",
            log = (listOf(r.localized) + g.log).take(30),
            // 🎓 튜토리얼은 시간 제한 없음
            turnDeadline = if (w == null && side.opponent == g.mySide && g.tutorial == null) System.currentTimeMillis() + (g.aiLevel?.turnSec ?: 20) * 1000L else null,
            turnSec = if (w == null && side.opponent == g.mySide && g.tutorial == null) g.aiLevel?.turnSec else null,
            explosion = r.exploded?.let { Explosion(it.first, it.second, id) } ?: g.explosion,
            lastShot = shotOf(side, move, (g.lastShot?.id ?: 0) + 1),
            busy = false,
        )
    }

    /** 테스트(스크린샷)용: 로비 상태를 직접 바꿉니다. */
    /** 보상형 광고의 서버 확인(SSV)에 실어 보낼 (uid, gameId). 온라인 게임에서 졌을 때만. */
    fun rewardTarget(): Pair<String, String>? {
        val g = _game.value
        val me = uid ?: return null
        val id = onlineGameId ?: return null
        if (g.scoredAi) return null
        return if (g.online && g.finished && g.winner != null && g.winner != g.mySide) me to id else null
    }

    // ---------- 출석 · 일일 미션 · 주간 보상 · 광고 보고 물약 ----------

    /** 출석 보상 받기 → 화려한 축하 팝업 */
    fun claimDaily() {
        if (_lobby.value.shopBusy) return
        _lobby.update { it.copy(shopBusy = true, error = null) }
        viewModelScope.launch {
            try {
                val r = repo.claimDaily()
                _lobby.update { it.copy(shopBusy = false, checkin = CheckinReward(r.day, r.coins, r.potion, r.panda, r.harvest, r.sebae)) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(shopBusy = false, error = e.message) }
            }
        }
    }

    fun dismissCheckin() = _lobby.update { it.copy(checkin = null) }

    /** 언어를 바꾸면 이전 언어로 만들어 둔 안내·오류 문구를 지움 (예: 한국어로 남아 있던 "산타 햄스터 장착!") */
    fun clearLobbyMessages() = _lobby.update { it.copy(info = null, error = null) }

    /** 🎁 스타터팩 받기 (×3 부스터 3개 + 💖 부활물약 3개 + 🫧 뽁뽁이 3개, 구글 계정당 한 번) */
    fun claimStarterPack() {
        if (_lobby.value.shopBusy) return
        _lobby.update { it.copy(shopBusy = true, error = null, info = null) }
        viewModelScope.launch {
            try {
                val (n, p, w) = repo.claimStarterPack()
                if (n > 0) com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.BUY)
                _lobby.update {
                    it.copy(
                        shopBusy = false,
                        info = if (n > 0) tr(
                            "🎁 스타터팩 도착! 🚀 ×3 부스터 ${n}개가 켜졌고 💖 부활물약 ${p}개도 받았어요. 랜덤 매칭에서 이기면 점수 3배!",
                            "🎁 Starter pack! 🚀 $n ×3 boosters are on, plus 💖 $p revive potions. Win a random match for triple points!",
                            zh = "🎁 新手礼包到啦！🚀 ×3 加成 ${n} 个已开启，还有 💖 复活药水 ${p} 瓶。随机匹配获胜得 3 倍分数！",
                            hi = "🎁 स्टार्टर पैक! 🚀 $n ×3 बूस्टर चालू, साथ में 💖 $p रिवाइव पोशन। रैंडम मैच जीतो, तिगुने अंक!",
                            es = "🎁 ¡Pack de inicio! 🚀 $n potenciadores ×3 activados y 💖 $p pociones de revivir. ¡Gana una partida aleatoria y triplica los puntos!",
                            fr = "🎁 Pack de départ ! 🚀 $n boosts ×3 activés et 💖 $p potions de résurrection. Gagne un match aléatoire pour tripler tes points !",
                            ar = "🎁 حزمة البداية! 🚀 تم تفعيل $n معززات ×3 مع 💖 $p جرعات إحياء. اربح مباراة عشوائية لتحصل على 3 أضعاف النقاط!",
                            de = "🎁 Starterpaket! 🚀 $n ×3-Booster aktiv, dazu 💖 $p Wiederbelebungstränke. Gewinne ein Zufallsduell für dreifache Punkte!",
                            pt = "🎁 Pacote inicial! 🚀 $n boosters ×3 ativados e 💖 $p poções de reviver. Vença uma partida aleatória e triplique os pontos!",
                            ru = "🎁 Стартовый набор! 🚀 $n бустеров ×3 включены, плюс 💖 $p зелья оживления. Победа в случайном бою — тройные очки!",
                            ja = "🎁 スターターパック到着！🚀 ×3ブースター${n}個がオン、💖 復活薬${p}個も入りました。ランダムマッチで勝つと点数3倍！", th = "🎁 แพ็กเริ่มต้น! 🚀 เปิดบูสเตอร์ x3 ${n} อัน พร้อม 💖 ยาชุบชีวิต ${p} ขวด ชนะแมตช์สุ่มรับแต้ม 3 เท่า!", vi = "🎁 Gói khởi đầu! 🚀 Bật ${n} booster x3, kèm 💖 ${p} thuốc hồi sinh. Thắng trận ngẫu nhiên để nhận gấp 3 điểm!", id = "🎁 Paket awal! 🚀 ${n} booster x3 aktif, plus 💖 ${p} ramuan hidup. Menangkan laga acak untuk poin 3 kali lipat!", tw = "🎁 新手禮包到啦！🚀 ×3 加成 ${n} 個已開啟，還有 💖 復活藥水 ${p} 瓶。隨機配對獲勝得 3 倍分數！",
                        ) + (if (w > 0) "\n" + tr("🫧 뽁뽁이 ${w}개도 장착됐어요 (내 방울이 터질 때 한 번 막아 줘요)", "🫧 ${w} bubble wraps are equipped too (they block one pop)", zh = "🫧 ${w} 个泡泡膜也装备好了（可挡一次爆破）", hi = "🫧 ${w} बबल रैप भी लगे हैं (एक बार फूटने से बचाते हैं)", es = "🫧 También tienes ${w} plásticos de burbujas equipados (bloquean un estallido)", fr = "🫧 ${w} papiers bulle équipés aussi (ils bloquent un éclatement)", ar = "🫧 تم تجهيز ${w} أغلفة فقاعات أيضًا (تصد فرقعة واحدة)", de = "🫧 Außerdem ${w} Luftpolsterfolien ausgerüstet (blocken ein Platzen)", pt = "🫧 ${w} plásticos-bolha também equipados (bloqueiam um estouro)", ru = "🫧 Ещё ${w} пупырки надеты (блокируют один лопнувший пузырь)", ja = "🫧 プチプチ${w}個も装備したよ（1回だけ破裂を防ぐ）", th = "🫧 ติดบับเบิ้ลกันกระแทก ${w} อันแล้ว (กันการแตกได้ 1 ครั้ง)", vi = "🫧 Đã trang bị thêm ${w} màng bong bóng (chặn một lần nổ)", id = "🫧 ${w} bubble wrap juga terpasang (menahan satu letusan)", tw = "🫧 ${w} 個泡泡紙也裝備好了（可擋一次爆破）") else "")
                        else tr("🎁 이 계정은 이미 스타터팩을 받았어요", "🎁 This account already got its starter pack",
                            zh = "🎁 此账号已领取过新手礼包", es = "🎁 Esta cuenta ya recibió su pack de inicio", ja = "🎁 このアカウントはスターターパックを受け取り済みです", th = "🎁 บัญชีนี้รับแพ็กเริ่มต้นไปแล้ว", vi = "🎁 Tài khoản này đã nhận gói khởi đầu", id = "🎁 Akun ini sudah menerima paket awal", hi = "🎁 इस खाते को स्टार्टर पैक पहले ही मिल चुका है", ar = "🎁 حصل هذا الحساب على حزمة البداية من قبل", fr = "🎁 Ce compte a déjà reçu son pack de départ", de = "🎁 Dieses Konto hat sein Starterpaket schon bekommen", pt = "🎁 Esta conta já recebeu o pacote inicial", ru = "🎁 Этот аккаунт уже получил стартовый набор", tw = "🎁 此帳號已領取過新手禮包"),
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(shopBusy = false, error = e.message) }
            }
        }
    }

    /** 미션 보상 받기 → 축하 팝업 ([label]은 팝업에 보여줄 미션 이름) */
    fun claimMission(id: String, label: String) {
        if (_lobby.value.shopBusy) return
        _lobby.update { it.copy(shopBusy = true, error = null) }
        viewModelScope.launch {
            try {
                val (coins, bonus) = repo.claimMission(id)
                _lobby.update {
                    it.copy(
                        shopBusy = false, mission = MissionReward(label, coins),
                        info = if (bonus > 0) tr("🎉 오늘의 미션 모두 완료! 보너스 +${bonus}점", "🎉 All of today's missions done! Bonus +$bonus pts",
                            zh = "🎉 今日任务全部完成！奖励 +${bonus} 分", es = "🎉 ¡Todas las misiones de hoy! Bono +$bonus pts", ja = "🎉 今日のミッション全部達成！ボーナス +${bonus}点", th = "🎉 ทำภารกิจวันนี้ครบแล้ว! โบนัส +${bonus} แต้ม", vi = "🎉 Xong hết nhiệm vụ hôm nay! Thưởng +${bonus} điểm", id = "🎉 Semua misi hari ini selesai! Bonus +${bonus} poin", hi = "🎉 आज के सारे मिशन पूरे! बोनस +${bonus} अंक", ar = "🎉 أنجزت كل مهام اليوم! مكافأة +${bonus} نقطة", fr = "🎉 Toutes les missions du jour sont faites ! Bonus +${bonus} pts", de = "🎉 Alle Missionen von heute geschafft! Bonus +${bonus} Pkt", pt = "🎉 Todas as missões de hoje concluídas! Bônus +${bonus} pts", ru = "🎉 Все задания дня выполнены! Бонус +${bonus} очк.", tw = "🎉 今日任務全部完成！獎勵 +${bonus} 分") else it.info,
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobby.update { it.copy(shopBusy = false, error = e.message) }
            }
        }
    }

    fun dismissMission() = _lobby.update { it.copy(mission = null) }

    fun ackWeeklyReward() {
        viewModelScope.launch { repo.ackWeeklyReward() }
    }

    /** 상점: 광고 보고 💖 부활물약 받기 → AdMob이 서버에 알려주면 물약이 들어옴 */
    fun watchAdForPotion(activity: android.app.Activity) {
        val me = uid ?: return
        AdManager.showRewarded(activity, me, "potion", onEarned = {
            _lobby.update { it.copy(info = tr("📺 확인 중… 곧 💖 부활물약이 들어와요", "📺 Checking… your 💖 potion arrives soon",
                zh = "📺 确认中… 💖 复活药水马上到账", es = "📺 Comprobando… tu 💖 poción llega pronto", fr = "📺 Vérification… ta 💖 potion arrive",
                de = "📺 Wird geprüft… dein 💖 Trank kommt gleich", pt = "📺 Verificando… sua 💖 poção chega logo", ru = "📺 Проверяем… 💖 зелье скоро придёт",
                ja = "📺 確認中… まもなく 💖 復活薬が届きます", th = "📺 กำลังตรวจสอบ… 💖 ยาจะมาเร็วๆ นี้", vi = "📺 Đang kiểm tra… 💖 thuốc sắp tới", id = "📺 Memeriksa… 💖 ramuan segera datang", hi = "📺 जाँच हो रही है… आपका 💖 पोशन जल्द आएगा", ar = "📺 جارٍ التحقق… ستصلك 💖 الجرعة قريبًا", tw = "📺 確認中… 💖 復活藥水馬上到帳")) }
        }, onDone = {})
    }

    /** 광고를 끝까지 봤을 때 (점수는 서버가 AdMob 확인 후 반영). */
    fun onAdRewardEarned() {
        _lobby.update { it.copy(info = tr(
"📺 광고 보상 확인 중… 곧 점수가 돌아와요",
"📺 Checking your ad reward… points coming soon",
zh = "📺 正在确认广告奖励… 分数马上返还", hi = "📺 विज्ञापन इनाम जाँच रहे हैं… अंक जल्द मिलेंगे", es = "📺 Comprobando tu recompensa… los puntos llegan pronto", fr = "📺 Vérification de ta récompense… les points arrivent", ar = "📺 جارٍ التحقق من مكافأة الإعلان… ستصل النقاط قريبًا", de = "📺 Werbebelohnung wird geprüft… Punkte kommen gleich", pt = "📺 Verificando sua recompensa… os pontos chegam logo", ru = "📺 Проверяем награду за рекламу… очки скоро вернутся", ja = "📺 広告報酬を確認中… まもなく点数が戻ります", th = "📺 กำลังตรวจรางวัลโฆษณา… แต้มจะมาเร็วๆ นี้", vi = "📺 Đang kiểm tra thưởng quảng cáo… điểm sắp tới", id = "📺 Memeriksa hadiah iklan… poin segera datang", tw = "📺 正在確認廣告獎勵… 分數馬上返還",
)) }
        viewModelScope.launch {
            delay(15_000)
            _lobby.update { it.copy(info = null) }
        }
    }

    internal fun debugSetLobby(f: (LobbyUi) -> LobbyUi) = _lobby.update(f)

    /** 테스트(스크린샷)용: 게임 상태를 직접 바꿉니다. */
    internal fun debugSetGame(f: (GameUi) -> GameUi) {
        gameJob?.cancel()
        _game.update(f)
    }

    // ---------- 🎓 튜토리얼 ----------

    /** 정해진 판에서 손가락 안내를 따라 두는 연습 (상대도 정해진 수로 공격, 점수 없음) */
    fun startTutorial() {
        stopBackgroundMatch()
        gameJob?.cancel()
        localTimerJob?.cancel()
        onlineGameId = null
        ai = null
        _game.value = GameUi(
            online = false,
            mySide = Side.CAT,
            turn = Side.CAT,
            board = TutorialScript.board,
            myName = _lobby.value.profile?.name ?: tr("나", "Me", ja = "自分", zh = "我", th = "ฉัน", vi = "Tôi", id = "Aku", hi = "मैं", ar = "أنا", es = "Yo", fr = "Moi", de = "Ich", pt = "Eu", ru = "Я", tw = "我"),
            opponentName = tr("연습 친구", "Practice buddy", ja = "れんしゅう相手", zh = "练习伙伴", th = "เพื่อนซ้อม", vi = "Bạn tập", id = "Teman latihan", hi = "अभ्यास साथी", ar = "رفيق التدريب", es = "Compañero de práctica", fr = "Partenaire d’entraînement", de = "Trainingspartner", pt = "Parceiro de treino", ru = "Напарник по тренировке", tw = "練習夥伴"),
            // 🦄 튜토리얼에서는 내 캐릭터를 유니콘 햄스터로 (맛보기, 모습만)
            mySkin = Animal.UNICORN,
            tutorial = 0,
            tutorialGreet = true,
        )
        _screen.value = Screen.Game
        Track.tutorialBegin()
        Track.tutorialStep(1)
    }

    private fun playTutorial(move: Move) {
        val g = _game.value
        val step = g.tutorial ?: return
        if (step !in TutorialScript.moves.indices || !g.myTurn) return
        if (g.tutorialGreet || move != TutorialScript.moves[step]) {
            _game.update { it.copy(notice = tr("👆 손가락이 가리키는 곳을 눌러 주세요", "👆 Tap where the finger points", ja = "👆 指がさしているところをタップしてね", zh = "👆 请点手指指着的地方", th = "👆 แตะตรงที่นิ้วชี้", vi = "👆 Chạm vào chỗ ngón tay chỉ", id = "👆 Ketuk yang ditunjuk jari", hi = "👆 जहाँ उंगली दिखा रही है वहाँ दबाएँ", ar = "👆 اضغط حيث يشير الإصبع", es = "👆 Toca donde señala el dedo", fr = "👆 Touche là où le doigt montre", de = "👆 Tippe dort, wo der Finger zeigt", pt = "👆 Toque onde o dedo aponta", ru = "👆 Нажмите туда, куда показывает палец", tw = "👆 請點手指指著的地方")) }
            return
        }
        applyLocal(g.mySide, move)
        if (_game.value.finished) Track.tutorialWin() else Track.tutorialStep(TutorialScript.number(step + 1, greet = false))
        val reply = TutorialScript.replies.getOrNull(step)
        if (reply == null || _game.value.finished) {
            _game.update { it.copy(turn = it.mySide, tutorial = step + 1, notice = null) }
            return
        }
        // 이번엔 상대 차례: 내 방울이 부딪힌 걸 보여 준 뒤 정해진 수로 반격
        _game.update { it.copy(tutorial = step + 1, notice = null, busy = true) }
        gameJob = viewModelScope.launch {
            delay(2_400)
            if (_game.value.tutorial == null) return@launch
            applyLocal(g.mySide.opponent, reply)
        }
    }

    /**
     * 튜토리얼 끝: [completed]면 보상(계정당 한 번), 아니면 건너뛰기. 다시 안 띄움.
     * [toShop]이면 로비 대신 상점으로 들어가 캐릭터 안내를 보여 줌.
     */
    fun finishTutorial(completed: Boolean, toShop: Boolean = false) {
        val wasTutorial = _game.value.tutorial != null
        if (wasTutorial && completed) Track.tutorialComplete()
        else if (wasTutorial) _game.value.let { Track.tutorialSkip(TutorialScript.number(it.tutorial ?: 0, it.tutorialGreet)) }
        if (wasTutorial) {
            gameJob?.cancel()
            _game.update { it.copy(tutorial = null) }
            leaveGame()
        }
        if (toShop && _lobby.value.profile != null) {
            _lobby.update { it.copy(shopTour = true) }
            _screen.value = Screen.Shop
        }
        if (uid == null) {
            // 로그인 전: 폰에 기억해 두었다가 로그인하면 반영 (끝까지 한 기록은 건너뛰기로 덮어쓰지 않음)
            if (completed) setGuestTutorial(GUEST_DONE)
            else if (guestTutorial != GUEST_DONE) setGuestTutorial(GUEST_SKIPPED)
            return
        }
        if (_lobby.value.profile == null) return
        _lobby.update { it.copy(tutorialSaving = true) }
        viewModelScope.launch {
            val got = runCatching { repo.finishTutorial(completed) }.getOrDefault(false)
            if (got) showTutorialReward()
            _lobby.update { it.copy(tutorialSaving = false) }
        }
    }

    private fun showTutorialReward() = _lobby.update {
        it.copy(mission = MissionReward(tr("🎓 튜토리얼 완료! 💖 부활물약 +1도 받았어요", "🎓 Tutorial done! You also got a 💖 revive potion", ja = "🎓 チュートリアル完了！💖 復活薬も1つ", zh = "🎓 教程完成！还获得 💖 复活药水 1 个", th = "🎓 จบบทสอนแล้ว! ได้ 💖 ยาชุบชีวิตด้วย", vi = "🎓 Xong hướng dẫn! Bạn còn nhận 💖 thuốc hồi sinh", id = "🎓 Tutorial selesai! Kamu juga dapat 💖 ramuan hidup", hi = "🎓 ट्यूटोरियल पूरा! साथ में 💖 रिवाइव पोशन भी मिला", ar = "🎓 انتهى الدرس التعليمي! وحصلت أيضًا على 💖 جرعة إحياء", es = "🎓 ¡Tutorial completado! También recibiste una 💖 poción de revivir", fr = "🎓 Tutoriel terminé ! Tu reçois aussi une 💖 potion de résurrection", de = "🎓 Tutorial geschafft! Dazu gibt’s einen 💖 Wiederbelebungstrank", pt = "🎓 Tutorial concluído! Você também ganhou uma 💖 poção de reviver", ru = "🎓 Обучение пройдено! А ещё вы получили 💖 зелье оживления", tw = "🎓 教學完成！還獲得 💖 復活藥水 1 個"), TutorialScript.COINS))
    }

    /** 🛒 상점 캐릭터 안내 닫기 */
    fun dismissShopTour() = _lobby.update { it.copy(shopTour = false) }

    // ---------- 공통 ----------

    fun play(move: Move) {
        val g = _game.value
        if (g.tutorial != null) { playTutorial(move); return }
        if (!g.myTurn || !GameLogic.isLegal(g.board, g.mySide, move)) return
        if (g.online) {
            val id = onlineGameId ?: return
            _game.update { it.copy(busy = true) }
            viewModelScope.launch {
                runCatching { repo.submitMove(id, move) }
                    .onFailure { e -> _game.update { it.copy(busy = false, notice = e.message) } }
            }
        } else {
            applyLocal(g.mySide, move)
            gameJob = viewModelScope.launch { aiTurnIfNeeded() }
        }
    }

    /** 게임에서 나가기. 온라인 대전 중이면 기권 처리됩니다. */
    private suspend fun listenEmotes(gameId: String, oppUid: String) {
        var lastAt: Long? = null
        var first = true
        runCatching {
            repo.emoteFlow(gameId, oppUid).collect { v ->
                val (i, at) = v ?: run { first = false; return@collect }
                // 들어오기 전에 보낸 오래된 이모지는 띄우지 않음
                val fresh = !first || System.currentTimeMillis() - at < 10_000
                first = false
                if (at == lastAt) return@collect
                lastAt = at
                val e = Emote.of(i) ?: return@collect
                if (!fresh) return@collect
                _game.update { g ->
                    if (g.emotesMuted || g.finished || g.gameId != gameId) g
                    else g.copy(opponentEmote = EmoteShow(e, System.nanoTime()))
                }
                if (!_game.value.emotesMuted) com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.SELECT)
            }
        }
    }

    /** 👋 이모지 보내기: 내 말풍선은 바로 띄우고, 서버에는 조용히 보냄 */
    fun sendEmote(e: Emote) {
        val g = _game.value
        // 🎓 튜토리얼: 서버 없이 화면에만. 첫 인사면 연습 친구가 👋로 답하고 방울 안내로 넘어감
        if (g.tutorial != null) {
            if (System.currentTimeMillis() - lastEmoteSentAt < Emote.COOLDOWN_MS) return
            lastEmoteSentAt = System.currentTimeMillis()
            _game.update { it.copy(myEmote = EmoteShow(e, System.nanoTime())) }
            if (g.tutorialGreet) {
                viewModelScope.launch {
                    delay(1_200)
                    if (_game.value.tutorial == null) return@launch
                    _game.update { it.copy(opponentEmote = EmoteShow(Emote.HI, System.nanoTime()), tutorialGreet = false) }
                    Track.tutorialStep(2)
                    com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.SELECT)
                }
            }
            return
        }
        val id = onlineGameId ?: return
        val me = uid ?: return
        if (!g.canEmote || g.finished) return
        if (System.currentTimeMillis() - lastEmoteSentAt < Emote.COOLDOWN_MS) return
        lastEmoteSentAt = System.currentTimeMillis()
        _game.update { it.copy(myEmote = EmoteShow(e, System.nanoTime())) }
        viewModelScope.launch { runCatching { repo.sendEmote(id, me, e.ordinal) } }
    }

    fun toggleEmoteMute() {
        _game.update { it.copy(emotesMuted = !it.emotesMuted, opponentEmote = if (it.emotesMuted) it.opponentEmote else null) }
    }

    private var lastEmoteSentAt = 0L

    fun leaveGame() {
        val g = _game.value
        // 튜토리얼 중에 나가면 건너뛴 것으로 (다시 안 띄움)
        if (g.tutorial != null) { finishTutorial(completed = g.finished); return }
        val id = onlineGameId
        if (g.online && !g.finished && id != null) {
            viewModelScope.launch { repo.forfeit(id) }
        }
        gameJob?.cancel()
        gameJob = null
        localTimerJob?.cancel()
        localTimerJob = null
        onlineGameId = null
        _screen.value = Screen.Lobby
        tryJoinPendingBattle()
    }
}
