// Bubble 냥햄대전 서버.
// 매칭, 수 두기, 승패 판정, 점수 계산을 전부 서버에서 처리합니다.
// 앱은 games/queue 문서를 직접 쓸 수 없고(firestore.rules), 이 함수들을 호출만 합니다.

import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { DocumentReference, DocumentSnapshot, FieldPath, FieldValue, getFirestore, Query, QueryDocumentSnapshot, QuerySnapshot, Transaction } from "firebase-admin/firestore";
import { setGlobalOptions } from "firebase-functions/v2";
import { CallableRequest, HttpsError, onCall, onRequest } from "firebase-functions/v2/https";
import { logger } from "firebase-functions";
import { googleKeyLookup, verifySsv } from "./ssv";
import { appAccountToken, verifyAppleJws, verifyAppleNotification } from "./apple";
import { appleNotificationAction, ONESTORE_RECHECK_MS, PLAY_VOIDED_WINDOW_MS, playVoidedUrl, purchaseDocId, refundDeduction, VoidedPage } from "./refunds";
import { ONESTORE_HOST, ONESTORE_MARKET, ONESTORE_SANDBOX_HOST, OneStorePurchase, oneStorePaid, oneStorePurchaseUrl, oneStoreTokenBody, oneStoreTokenUrl, validOneStoreToken } from "./onestore";
import { defineBoolean, defineString } from "firebase-functions/params";
import { normalizeCode, randomCode } from "./referral";
import { MATCH_TRIES, NEAR_LIMIT, OLDEST_LIMIT, canSwitchFromAi, isAbandoned, isMatchFallback, matchAiOf, nextMatchAi, rankOpponents } from "./matching";
import { GoogleAuth } from "google-auth-library";
import { createHash } from "node:crypto";
import { AiLevel, chooseMove, isAiLevel } from "./ai";
import { clearedStages, STAGES, stageOpen, stageReward } from "./stages";
import { nameCandidates, nameKey, withSuffix } from "./catalog";
import { ANIMALS, BOOST_PRICE, cleanCountry, COSMETIC_SKINS, isCosmetic, isFreeSkin, lookSkin, DEFAULT_TURN_MS, POTION_PRICE, winPoints, rankBonus, revivesForGame, splitPayment, turnLimitAgainst, firstBuyBonus, LUCKY_SKIN, luckyRoll, isRankSkin, RANK_SKINS, PANDA_CHECKIN_BONUS, pandaEquipped, DRAGON_SKIN, dragonCoins, RABBIT_MAX_RIBBONS, RABBIT_SKIN, rabbitCoins, UNICORN_SKIN, unicornCoins, TUTORIAL_COINS, TUTORIAL_POTIONS, RANKED_MAX_REVIVES, BUNDLES, WRAP_PRICE, wrapsForGame, bundlePrice, RENAME_PRICE, cleanName, renameCost, adminValue, LAND_PRICE, landCheck, landHarvest, isBadName, knightShield, KNIGHT_SKIN, MORPH_SKIN, morphPick, TREASURE_SKIN, treasureRoll, ORACLE_SKIN, oracleWin, TWIN_SKIN, TWIN_COUNT, twinFx, twinPool, onSale, SANTA_SKIN, santaCoins, CROWN_SKIN, crownCoins, SPACE_SKIN, spaceStars, SPACE_STARS_RANDOM, SPACE_STARS_FRIEND, PIRATE_SKIN, pirateCoins, pirateMapCoins, NEW_YEAR_SKIN, newYearCoins, STRAY_SKIN, strayCoins, NINJA_SKIN, ninjaCoins, SPY_SKIN, spyLoot, cleanLoot, YARN_SKIN, yarnCoins, BOX_SKIN, boxSave, NIGHT_SKIN, nightCoins, cleanTz, NINE_SKIN, livesLeft, monthKey, skinEquipped, clockOf, isClock } from "./catalog";
import { CHECKIN_COINS, CHECKIN_POTION_DAY, MISSIONS, completesAll, dailyMissions, MISSION_ALL_BONUS, missionProgress, nextStreak, POTION_ADS_PER_DAY, potionAdsToday, weekEndsAt, weekKey, weeklyReward } from "./rewards";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { getMessaging } from "firebase-admin/messaging";
import { cleanLang, pushMessage, pushPlan } from "./push";
import { BANNED_DETAILS, cleanResolution, groupReports, placeholderName, ReportDoc } from "./moderation";
import { dayKey, friendDeltas, isRated, notEntered, pairKey, roomJoinable, roomTtl, shouldAbort, someoneMissing, FRIEND_ROOM_TTL_MS } from "./friend";
import { daysBack, PaidStat, PERIODS, PurchaseRow, saleDelta, sumPaid, sumSales } from "./sales";
import { cleanDays, cleanPendingGifts, pendingTotal, giftTargets, GIFT_POINTS, canChallenge, CHALLENGE_TTL_MS, cleanMap, cleanRecent, incomingOverflow, isOnline, isOnlineBySavedAt, isUid, MAX_FRIENDS, ONLINE_WINDOW_MS, pushRecent, lastSeen, SEEN_EVERY_MS, blockedEither, blockedOverflow, cleanReason } from "./social";
import { AD_REWARD_KEEP_MS, FRIEND_ROOM_KEEP_MS, GAME_KEEP_MS, oldWeeks, ssvFresh } from "./cleanup";
import { applyMove, Board, decodeMove, encodeMove, isLegal, MAX_SPLITS, opponent, Side, winner } from "./game";

initializeApp();
const db = getFirestore();

/** 오류: message는 한국어, details.en은 영어 (앱이 화면 언어에 맞춰 고름) */

/**
 * 계급 점수 바꾸기 + 바뀐 시각. 랭킹은 점수 높은 순, 동점이면 그 점수에 먼저 도달한 사람(scoreAt 작은 쪽)이 위.
 * score를 바꾸는 곳은 모두 이걸 씀.
 */
/**
 * 💰 쓸 수 있는 점수(wallet). 상점·땅은 여기서만 빠지고, 계급·누적 랭킹 점수(score)는 그대로.
 * wallet이 없는 예전 문서는 score와 같다고 봄 (tools/migrate/wallet.mjs가 채움).
 */
function walletOf(s: DocumentSnapshot): number {
  const w = s.get("wallet");
  if (typeof w === "number") return w;
  return (s.get("score") as number | undefined) ?? START_SCORE;
}

/** wallet을 [delta]만큼 (0 밑으로는 안 내려감). 예전 문서(필드 없음)는 값을 직접 씀 */
function walletInc(s: DocumentSnapshot, delta: number): { wallet?: FieldValue | number } {
  const cur = walletOf(s);
  const d = Math.max(delta, -cur);
  if (typeof s.get("wallet") !== "number") return { wallet: cur + d };
  return d === 0 ? {} : { wallet: FieldValue.increment(d) };
}

/**
 * 대전·선물·보상으로 점수가 바뀔 때: 계급 점수(score)와 쓸 수 있는 점수(wallet)를 같이 바꿈.
 * [s]는 같은 트랜잭션에서 읽은 그 사람 문서.
 */
function scoreInc(s: DocumentSnapshot, delta: number): Record<string, FieldValue | number> {
  // 점수가 그대로면(예: 상점 포인트로만 산 경우) 시각도 그대로 둠
  if (delta === 0) return {};
  return { score: FieldValue.increment(delta), scoreAt: Date.now(), ...walletInc(s, delta) };
}

/** 상점에서 점수를 쓸 때: 🏅 계급·랭킹 점수(score)에서 빠짐 (wallet도 같이, 0 밑으로는 안 내려감) */
function spendScore(s: DocumentSnapshot, amount: number): Record<string, FieldValue | number> {
  return amount === 0 ? {} : scoreInc(s, -amount);
}

function err(code: ConstructorParameters<typeof HttpsError>[0], ko: string, en: string): HttpsError {
  return new HttpsError(code, ko, { en });
}

// ======================= 🪪 닉네임 중복 금지 =======================
// names/{nameKey} → { uid, name }. 대소문자·띄어쓰기 무시. 서버만 읽고 씀 (firestore.rules 기본 거부)

function nameRef(name: string): DocumentReference {
  return db.collection("names").doc(nameKey(name));
}

const NAME_TAKEN = () => err("already-exists", "이미 쓰는 닉네임이에요. 다른 닉네임을 써 주세요", "That nickname is taken. Please choose another");

/**
 * 비어 있는 닉네임 하나 고르기 (그대로 → 뒤에 2~9 → 랜덤 4자리). 트랜잭션 안에서 읽기만 함:
 * 쓰기는 돌려받은 이름으로 [claimName]. 모두 차 있으면 시각 끝자리를 붙임.
 */
async function pickFreeName(tx: Transaction, uid: string, base: string): Promise<string> {
  const cands = nameCandidates(base, Math.random);
  const snaps = await tx.getAll(...cands.map(nameRef));
  const i = snaps.findIndex((s) => !s.exists || s.get("uid") === uid);
  return i >= 0 ? cands[i] : withSuffix(base, String(Date.now()).slice(-6));
}

/** 닉네임 차지 (+ 예전 닉네임이 내 것이면 놓아 줌). 트랜잭션 읽기를 다 한 뒤에 부름 */
function claimName(tx: Transaction, uid: string, name: string, old: { name: string; snap: DocumentSnapshot } | null): void {
  if (old && old.snap.exists && old.snap.get("uid") === uid && nameKey(old.name) !== nameKey(name)) tx.delete(old.snap.ref);
  tx.set(nameRef(name), { uid, name, at: Date.now() });
}

setGlobalOptions({ region: "asia-northeast3", maxInstances: 10 });

/** 서버 버전 (로그 확인용). 바꾸면 모든 함수가 다시 배포되어 공개 호출 권한도 다시 설정됨 */
const SERVER_VERSION = "2026-11-22";
logger.debug("server version", { SERVER_VERSION });

const START_SCORE = 1000;
const WIN_POINTS = 30;
const LOSE_POINTS = 10;
const TURN_LIMIT_MS = DEFAULT_TURN_MS;
/** 턴 시간 판정 여유 (네트워크 지연용). 시간 판단은 서버 시계로만 함 */
const TIMEOUT_GRACE_MS = 2_000;
const QUEUE_STALE_MS = 15_000;
/** 패배 후 보상형 광고를 보면 돌려주는 점수 (잃은 점수가 이보다 적으면 잃은 만큼만) */
const AD_REFUND_POINTS = 8;
/** AI 대전 점수 (난이도별 승리/패배). 승패 기록(wins/losses)에는 넣지 않음. */
const AI_POINTS: Record<AiLevel, { win: number; lose: number }> = {
  EASY: { win: 1, lose: 0 },
  NORMAL: { win: 5, lose: -1 },
  HARD: { win: 10, lose: -2 },
};
const AI_UID = "AI";
/** AI 대전에서 사람 쪽 턴 시간 (난이도별) */
const AI_TURN_MS: Record<AiLevel, number> = { EASY: 20_000, NORMAL: 15_000, HARD: 8_000 };
const AI_LABEL: Record<AiLevel, string> = { EASY: "쉬움", NORMAL: "보통", HARD: "어려움" };
/** AI가 두기 전에 뜸 들이는 시간. 쉬움(처음 온 사람이 만남)은 무슨 일이 있었는지 볼 수 있게 천천히 */
const AI_THINK_MS: Record<AiLevel, number> = { EASY: 1_900, NORMAL: 900, HARD: 900 };
/** AI 차례가 이보다 오래 이어지면 멈춘 것으로 봄 (앱은 이보다 조금 뒤에 claimTimeout을 부름) */
const AI_STUCK_MS = 6_000;
const sleep = (ms: number) => new Promise((r) => setTimeout(r, ms));

/**
 * 우리 보상형 전면 광고 단위 번호. 테스트 광고 단위는 거절.
 * 안드로이드: ca-app-pub-…/6715010091, 아이폰: ca-app-pub-…/9985608059 (보상형 전면).
 */
const REWARDED_AD_UNITS = ["6715010091", "9985608059"];

/** 구글로 로그인한 사용자만 허용합니다. */
/**
 * 미리 깨우기: 하루 한 번 쓰는 보상 함수는 거의 늘 잠들어 있어서(콜드 스타트) 첫 호출이 몇 초 걸림.
 * 앱이 로비에 들어올 때 { warm: true }로 한 번 불러 서버를 깨워 두면, 버튼을 누를 때 바로 응답함. 아무것도 바꾸지 않음
 */
function isWarmup(req: CallableRequest): boolean {
  return (req.data as { warm?: unknown } | null)?.warm === true;
}

/** ⛔ 이용 정지된 계정이면 막음 (프로필 문서의 banned). 정지하면 로그인도 막히지만, 이미 받은 토큰은 최대 1시간 남아 있어서 여기서도 바로 막음 */
function denyBanned(user: DocumentSnapshot) {
  if (user.get("banned") === true) {
    throw new HttpsError("permission-denied", "이용이 정지된 계정이에요", { ...BANNED_DETAILS, en: "This account has been suspended" });
  }
}

function requireUser(req: CallableRequest): string {
  const uid = req.auth?.uid;
  if (!uid) throw err("unauthenticated", "로그인이 필요해요", "Please sign in");
  const provider = req.auth?.token.firebase?.sign_in_provider;
  if (provider !== "google.com" && provider !== "apple.com") {
    throw err("permission-denied", "구글 또는 Apple 계정으로 로그인해 주세요", "Please sign in with Google or Apple");
  }
  return uid;
}

function requireGameId(data: unknown): string {
  const id = (data as { gameId?: unknown } | null)?.gameId;
  if (typeof id !== "string" || !/^[A-Za-z0-9]{1,40}$/.test(id)) {
    throw err("invalid-argument", "잘못된 게임이에요", "Invalid game");
  }
  return id;
}

interface Game {
  catUid: string;
  hamUid: string;
  catName?: string;
  hamName?: string;
  cat: [number, number];
  ham: [number, number];
  /** 남은 분할 횟수 (예전 게임 문서엔 없을 수 있음) */
  catSplits?: number;
  hamSplits?: number;
  catRevives?: number;
  hamRevives?: number;
  /** 🫧 이번 판에 들고 온 뽁뽁이 수 (0·1) */
  catWraps?: number;
  hamWraps?: number;
  /** 각자 자기 차례에 쓸 수 있는 시간 (상대가 장착한 동물에 따라 줄어듦) */
  catTurnMs?: number;
  hamTurnMs?: number;
  turn: Side;
  status: "playing" | "finished";
  /** AI 대전이면 난이도 */
  vsAi?: AiLevel;
  /** 🎲 랜덤 매칭에서 상대가 없어 넘어온 AI 대전 (져도 감점 없음) */
  fromMatch?: boolean;
  /** 🗺️ 햄스터 모험 스테이지 번호 (1~5). 점수 없이 처음 이기면 💰·💖 보상 */
  stage?: number;
  /** 친구 대전 (초대 링크) */
  vsFriend?: boolean;
  /** 친구 대전에서 점수가 걸린 판인지 (같은 친구와 하루 5판까지) */
  rated?: boolean;
  /** 이번 판에 ✖️3 부스터를 쓴 사람 */
  catBoost?: boolean;
  hamBoost?: boolean;
  /** 이번 판에 장착한 캐릭터 (모습, 복냥이 효과 판정에도 씀) */
  catSkin?: string | null;
  hamSkin?: string | null;
  /** ⏱ 이번 판에 쓴 시계 햄스터 (장착 캐릭터와 따로). 상대 턴 시간이 줄어듦 */
  catClock?: string | null;
  hamClock?: string | null;
  /** 🎭 변신 햄스터: 첫 수를 두면 변신할 캐릭터 (변신하면 null, catMorphed = true) */
  catMorphTo?: string | null;
  hamMorphTo?: string | null;
  /** 👯 쌍둥이 햄스터가 이번 판에 같이 쓰는 효과 (다른 캐릭터면 없음) */
  catFx?: string[];
  hamFx?: string[];
  /** 🔮 AI 대전에서 예언 힌트를 썼는지 (이기면 점수 절반) */
  hintUsed?: boolean;
  /** 🐰 시작할 때의 연승 리본 수 */
  catStreak?: number;
  hamStreak?: number;
  moveNo: number;
  turnStartedAt: number;
  createdAt?: number;
  /** 친구 대전: 각자 게임에 들어왔는지 (false면 아직 안 들어옴 → 그 사람 시계는 안 감) */
  catIn?: boolean;
  hamIn?: boolean;
}

function sideOf(g: Game, uid: string): Side | null {
  if (uid === g.catUid) return "CAT";
  if (uid === g.hamUid) return "HAMSTER";
  return null;
}

async function loadGame(tx: Transaction, gameId: string, uid: string) {
  const ref = db.collection("games").doc(gameId);
  const snap = await tx.get(ref);
  if (!snap.exists) throw err("not-found", "게임을 찾을 수 없어요", "Game not found");
  const game = snap.data() as Game;
  const side = sideOf(game, uid);
  if (!side) throw err("permission-denied", "내 게임이 아니에요", "This is not your game");
  return { ref, game, side };
}

/**
 * 🎭 변신 햄스터면 이번 판에 변신할 캐릭터를 미리 정해 둠 (가진 캐릭터 중 하나, 그 캐릭터의 효과도 같이).
 * 실제 변신은 내 첫 수를 둔 뒤에 펑! (submitMove). 변신 햄스터가 아니면 null
 */
function morphTarget(profile: DocumentSnapshot): string | null {
  if (!isMorph(profile)) return null;
  return morphPick(profile.get("skins"), (profile.get("score") as number | undefined) ?? START_SCORE, Math.random());
}

/** 🎭 변신 햄스터를 장착하고 들어왔는지 (앱이 "변신!" 연출을 보여줌) */
function isMorph(profile: DocumentSnapshot): boolean {
  return lookSkin(profile.get("equipped"), profile.get("skins"), (profile.get("score") as number | undefined) ?? START_SCORE) === MORPH_SKIN;
}

/**
 * 이 판에서 [side]에게 적용되는 캐릭터 효과들: 지금 캐릭터 + 👯 쌍둥이가 고른 효과.
 * 효과 판정(복햄이·불꽃·기사·연승·유니콘·보물·예언)은 모두 이걸로 봄
 */
function fxOf(game: Game, side: Side): string[] {
  const skin = side === "CAT" ? game.catSkin : game.hamSkin;
  const fx = (side === "CAT" ? game.catFx : game.hamFx) ?? [];
  return skin ? [skin, ...fx] : [...fx];
}

/** 👯 쌍둥이 햄스터로 들어오면 이번 판에 같이 쓸 효과 2개 (아니면 빈 목록) */
function twinFxOf(profile: DocumentSnapshot, skin: string | null): string[] {
  if (skin !== TWIN_SKIN) return [];
  return twinFx(profile.get("twinPick"), profile.get("skins"), (profile.get("score") as number | undefined) ?? START_SCORE);
}

/**
 * 🛡️ 기사의 방패: 진 쪽이 기사 햄스터이고 오늘 아직 안 썼으면 잃을 점수를 0으로.
 * 돌려주는 user 필드는 진 사람 문서에 더함 (오늘 썼다고 표시).
 */
function shieldLoss(loser: DocumentSnapshot, fx: string[], delta: number) {
  const today = dayKey(Date.now());
  if (!knightShield(fx.includes(KNIGHT_SKIN) ? KNIGHT_SKIN : null, delta, loser.get("knightDay"), today)) return { delta, used: false, user: {} };
  return { delta: 0, used: true, user: { knightDay: today } };
}

/**
 * 🐰 연승(리본) 기록: 연승 토끼를 장착하고 이겼을 때만 +1, 지면 처음부터(0).
 * 다른 캐릭터로 이긴 판은 리본이 늘지 않음 (그대로 둠).
 */
function streakField(won: boolean, fx: string[]): Record<string, unknown> {
  if (!won) return { winStreak: 0 };
  return fx.includes(RABBIT_SKIN) ? { winStreak: FieldValue.increment(1) } : {};
}

/**
 * 🐰 연승 토끼 보상: 이 판을 토끼로 이겨서 새 연승이 3·5·6+가 되면 💰.
 * 이긴 사람 문서에 넣을 필드와 게임 문서에 남길 값(앱 결과 화면용)을 돌려줌.
 */
function rabbitWin(winner: DocumentSnapshot, fx: string[]) {
  if (!fx.includes(RABBIT_SKIN)) return { user: {}, coins: 0, streak: 0 };
  const streak = ((winner.get("winStreak") as number | undefined) ?? 0) + 1;
  const today = dayKey(Date.now());
  const got = winner.get("rabbitDay") === today ? ((winner.get("rabbitCoins") as number | undefined) ?? 0) : 0;
  const coins = rabbitCoins(streak, got);
  if (coins <= 0) return { user: {}, coins: 0, streak };
  return { user: { rabbitDay: today, rabbitCoins: got + coins }, coins, streak };
}

/** 🦄 유니콘 무지개 축복: 이 판을 유니콘으로 이기면 💰 +3 (하루 최대 30) */
function unicornWin(winner: DocumentSnapshot, fx: string[]) {
  if (!fx.includes(UNICORN_SKIN)) return { user: {}, coins: 0 };
  const today = dayKey(Date.now());
  const got = winner.get("unicornDay") === today ? ((winner.get("unicornCoins") as number | undefined) ?? 0) : 0;
  const coins = unicornCoins(got);
  if (coins <= 0) return { user: {}, coins: 0 };
  return { user: { unicornDay: today, unicornCoins: got + coins }, coins };
}

/** 🎅 산타 햄스터: 이기면 산타의 선물 (하루 첫 승리 💰 +40, 그다음 💰 +5, 하루 최대 80) */
function santaWin(winner: DocumentSnapshot, fx: string[]) {
  if (!fx.includes(SANTA_SKIN)) return { user: {}, coins: 0 };
  const today = dayKey(Date.now());
  const got = winner.get("santaDay") === today ? ((winner.get("santaCoins") as number | undefined) ?? 0) : 0;
  const coins = santaCoins(got);
  if (coins <= 0) return { user: {}, coins: 0 };
  return { user: { santaDay: today, santaCoins: got + coins }, coins };
}

/** 👑 왕관 햄스터: 이기면 왕의 하사금 (하루 첫 승리 💰 +30, 그다음 💰 +3, 하루 최대 60) */
function crownWin(winner: DocumentSnapshot, fx: string[]) {
  if (!fx.includes(CROWN_SKIN)) return { user: {}, coins: 0 };
  const today = dayKey(Date.now());
  const got = winner.get("crownDay") === today ? ((winner.get("crownCoins") as number | undefined) ?? 0) : 0;
  const coins = crownCoins(got);
  if (coins <= 0) return { user: {}, coins: 0 };
  return { user: { crownDay: today, crownCoins: got + coins }, coins };
}

/** 🌌 우주 햄스터: 이기면 ⭐ 별 조각, 10개 모이면 💖 (하루 최대 3개) */
function spaceWin(winner: DocumentSnapshot, fx: string[], random: boolean) {
  if (!fx.includes(SPACE_SKIN)) return { user: {}, stars: 0, potions: 0 };
  const today = dayKey(Date.now());
  const todayPotions = winner.get("spaceDay") === today ? ((winner.get("spacePotions") as number | undefined) ?? 0) : 0;
  const r = spaceStars((winner.get("spaceStars") as number | undefined) ?? 0, random ? SPACE_STARS_RANDOM : SPACE_STARS_FRIEND, todayPotions);
  if (r.gained <= 0) return { user: {}, stars: 0, potions: 0 };
  const user: Record<string, unknown> = { spaceStars: r.stars, spaceDay: today, spacePotions: todayPotions + r.potions };
  return { user, stars: r.gained, potions: r.potions };
}

/**
 * 🏴‍☠️ 해적 햄스터: 랜덤 매칭을 이기면 약탈 💰 (상대가 👑 왕관이면 더, 하루 최대 40)
 * + 해적으로 3연승마다 🗺️ 보물지도 💰 +20 (하루 2번). 연승은 랜덤 매칭에서 지면 처음부터
 */
function pirateWin(winner: DocumentSnapshot, fx: string[], preyFx: string[]) {
  if (!fx.includes(PIRATE_SKIN)) return { user: {}, coins: 0, map: 0 };
  const today = dayKey(Date.now());
  const got = winner.get("pirateDay") === today ? ((winner.get("pirateCoins") as number | undefined) ?? 0) : 0;
  const maps = winner.get("pirateMapDay") === today ? ((winner.get("pirateMaps") as number | undefined) ?? 0) : 0;
  const streak = ((winner.get("pirateStreak") as number | undefined) ?? 0) + 1;
  const coins = pirateCoins(preyFx, got);
  const map = pirateMapCoins(streak, maps);
  const user: Record<string, unknown> = { pirateStreak: streak };
  if (coins > 0) Object.assign(user, { pirateDay: today, pirateCoins: got + coins });
  if (map > 0) Object.assign(user, { pirateMapDay: today, pirateMaps: maps + 1 });
  return { user, coins, map };
}

/**
 * 이긴 사람 보상(토끼·유니콘·산타·왕관·우주, 랜덤 매칭이면 해적까지)을 합침: 💰·💖은 한 번에 더함.
 * [preyFx]는 진 상대의 효과 목록 (해적용)
 */
function winRewards(winner: DocumentSnapshot, fx: string[], random: boolean, preyFx: string[] = []) {
  const r = rabbitWin(winner, fx);
  const u = unicornWin(winner, fx);
  const sa = santaWin(winner, fx);
  const cr = crownWin(winner, fx);
  const sp = spaceWin(winner, fx, random);
  const pi = random ? pirateWin(winner, fx, preyFx) : { user: {}, coins: 0, map: 0 };
  const ni = random ? nightWin(winner, fx) : { user: {}, coins: 0 };
  const coins = r.coins + u.coins + sa.coins + cr.coins + pi.coins + pi.map + ni.coins;
  const user: Record<string, unknown> = { ...r.user, ...u.user, ...sa.user, ...cr.user, ...sp.user, ...pi.user, ...ni.user };
  if (coins > 0) user.coins = FieldValue.increment(coins);
  if (sp.potions > 0) user.potions = FieldValue.increment(sp.potions);
  return {
    user, coins, rabbitCoins: r.coins, rabbitStreak: r.streak, unicornCoins: u.coins, santaCoins: sa.coins,
    crownCoins: cr.coins, spaceStars: sp.stars, spacePotions: sp.potions, pirateCoins: pi.coins, pirateMap: pi.map,
    nightCoins: ni.coins,
  };
}

/** 🏴‍☠️ 랜덤 매칭에서 지면 해적 연승이 처음부터 (연승 중이었을 때만 씀) */
function pirateReset(loser: DocumentSnapshot): Record<string, unknown> {
  return ((loser.get("pirateStreak") as number | undefined) ?? 0) > 0 ? { pirateStreak: 0 } : {};
}

/** 결과 화면용으로 게임 문서에 남길 이긴 사람 보상 */
function rewardFields(r: ReturnType<typeof winRewards>) {
  return {
    rabbitCoins: r.rabbitCoins, rabbitStreak: r.rabbitStreak, unicornCoins: r.unicornCoins, santaCoins: r.santaCoins,
    crownCoins: r.crownCoins, spaceStars: r.spaceStars, spacePotions: r.spacePotions, pirateCoins: r.pirateCoins, pirateMap: r.pirateMap,
    nightCoins: r.nightCoins,
  };
}

/**
 * 🍼 길냥이: 랜덤 매칭·점수 걸린 친구 대전에서 지면 동냥 💰 +5 (하루 최대 20).
 * 기권한 판은 안 줌 (일부러 져서 받기 방지). 진 사람 문서에 넣을 필드를 돌려줌
 */
function strayLoss(loser: DocumentSnapshot, fx: string[], reason: string) {
  if (!fx.includes(STRAY_SKIN) || reason === "forfeit") return { user: {}, coins: 0 };
  const today = dayKey(Date.now());
  const got = loser.get("strayDay") === today ? ((loser.get("strayCoins") as number | undefined) ?? 0) : 0;
  const coins = strayCoins(got);
  if (coins <= 0) return { user: {}, coins: 0 };
  return { user: { strayDay: today, strayCoins: got + coins, coins: FieldValue.increment(coins) }, coins };
}

/** 🕶️ 스파이냥: 랜덤 매칭을 이기면 진 상대의 효과를 훔쳐 둠 (다음 판에 같이 씀). 훔칠 게 없으면 그대로 */
function spyWin(fx: string[], preyFx: string[]) {
  if (!fx.includes(SPY_SKIN)) return { user: {}, loot: [] as string[] };
  const loot = spyLoot(preyFx);
  if (loot.length === 0) return { user: {}, loot };
  return { user: { spyLoot: loot }, loot };
}

/** 🕶️ 새 판(랜덤 매칭·친구 대전)에 같이 쓸 훔친 효과. 쓰고 나면 [spyClear]로 지움 */
function lootOf(profile: DocumentSnapshot): string[] {
  return cleanLoot(profile.get("spyLoot"));
}

function spyClear(tx: Transaction, profile: DocumentSnapshot) {
  if (profile.get("spyLoot") !== undefined) tx.update(profile.ref, { spyLoot: FieldValue.delete() });
}

/** 효과 목록 두 개를 겹치지 않게 합침 */
function mergeFx(a: string[], b: string[]): string[] {
  return [...new Set([...a, ...b])];
}

/** 🌙 밤냥이: 밤(현지 21시~새벽 3시)에 랜덤 매칭을 이기면 💰 +8 (하루 최대 40). 시간대는 매칭 때 앱이 보낸 값 */
function nightWin(winner: DocumentSnapshot, fx: string[]) {
  if (!fx.includes(NIGHT_SKIN)) return { user: {}, coins: 0 };
  const today = dayKey(Date.now());
  const got = winner.get("nightDay") === today ? ((winner.get("nightCoins") as number | undefined) ?? 0) : 0;
  const coins = nightCoins(Date.now(), winner.get("tzMin"), got);
  if (coins <= 0) return { user: {}, coins: 0 };
  return { user: { nightDay: today, nightCoins: got + coins }, coins };
}

/** 🐈‍⬛ 아홉목숨냥: 이번 주에 남은 목숨 */
function nineLeft(profile: DocumentSnapshot): number {
  return livesLeft(profile.get("nineMonth"), profile.get("nineUsed"), monthKey(Date.now()));
}

/** 이번 판에 쓸 수 있는 부활 수: 💖 부활물약 + (🐈‍⬛ 아홉목숨냥이면) 남은 목숨 */
function revivesOf(profile: DocumentSnapshot, fx: (string | null)[], max?: number): number {
  const potions = (profile.get("potions") as number | undefined) ?? 0;
  const lives = fx.includes(NINE_SKIN) ? nineLeft(profile) : 0;
  return revivesForGame(Math.max(0, potions) + lives, max);
}

/**
 * 📦 보물 햄스터: 랜덤 매칭을 이기면 20% 확률로 보물상자 (💰 5~30 또는 💖 1개, 하루 2번).
 * 이긴 사람 문서에 넣을 필드와 결과 화면용 값을 돌려줌
 */
function treasureWin(winner: DocumentSnapshot, fx: string[]) {
  if (!fx.includes(TREASURE_SKIN)) return { user: {}, coins: 0, potions: 0 };
  const today = dayKey(Date.now());
  const opened = winner.get("treasureDay") === today ? ((winner.get("treasureCount") as number | undefined) ?? 0) : 0;
  const got = treasureRoll(opened, Math.random(), Math.random(), Math.random());
  if (!got) return { user: {}, coins: 0, potions: 0 };
  return { user: { treasureDay: today, treasureCount: opened + 1 }, coins: got.coins, potions: got.potions };
}

/**
 * 친구 대전에서 한 사람이 끝내 안 들어왔을 때: 아무도 이기거나 지지 않고 취소 (점수 변화 없음).
 * 점수 걸린 판이었으면 오늘의 판 수(하루 5판)도 돌려줌.
 */
function abortFriendGame(tx: Transaction, gameRef: DocumentReference, game: Game) {
  tx.update(gameRef, { status: "finished", winner: null, reason: "abort", catDelta: 0, hamDelta: 0 });
  if (game.rated) {
    const day = dayKey(game.createdAt ?? game.turnStartedAt);
    tx.set(db.collection("friendPairs").doc(`${pairKey(game.catUid, game.hamUid)}_${day}`), { rated: FieldValue.increment(-1) }, { merge: true });
  }
}

/**
 * 게임을 끝내고 두 사람의 점수를 반영합니다.
 * 트랜잭션 규칙상 읽기를 먼저 모두 끝낸 다음 호출해야 하므로, 사용자 문서는 미리 읽어 둡니다.
 */
function finishGame(
  tx: Transaction,
  gameRef: DocumentReference,
  game: Game,
  win: Side,
  reason: "normal" | "forfeit" | "timeout",
  users: Players,
  extra: Record<string, unknown> = {},
) {
  const score = (s: DocumentSnapshot) => (s.get("score") as number | undefined) ?? START_SCORE;
  const catWon = win === "CAT";
  if (game.vsAi) {
    // AI 대전: 사람 쪽 점수만 난이도표대로 (0점 밑으로는 안 내려감)
    const human: Side = game.catUid === AI_UID ? "HAMSTER" : "CAT";
    const humanSnap = human === "CAT" ? users.cat : users.ham;
    if (game.stage) {
      // 🗺️ 모험: 점수·연승·주간 랭킹은 그대로, 처음 깬 스테이지만 보상. 일일 미션에는 들어감
      const won = win === human;
      const cleared = clearedStages(humanSnap.get("stageClear"));
      const reward = won ? stageReward(game.stage, cleared) : { coins: 0, potions: 0, wraps: 0, first: false };
      tx.update(gameRef, {
        ...extra, status: "finished", winner: win, reason, catDelta: 0, hamDelta: 0,
        stageCoins: reward.coins, stagePotions: reward.potions, stageWraps: reward.wraps,
      });
      tx.update(humanSnap.ref, {
        ...missionProgress(humanSnap.data() ?? {}, dayKey(Date.now()), { play: 1, win: won ? 1 : 0, random: 0 }),
        ...(reward.first
          ? { stageClear: game.stage, coins: FieldValue.increment(reward.coins), potions: FieldValue.increment(reward.potions) }
          : {}),
        // 🫧 뽁뽁이는 상점에서 살 때처럼 받으면 바로 켜짐
        ...(reward.wraps > 0 ? { wraps: FieldValue.increment(reward.wraps), wrapOn: true } : {}),
      });
      return;
    }
    // 🎲 랜덤 매칭에서 넘어온 판은 서버가 난이도를 고르므로(쉬움일 수도 있음) 이기면 늘 보통 점수
    const pts = AI_POINTS[game.fromMatch ? "NORMAL" : game.vsAi];
    const bonus = win === human ? rankBonus(pts.win, score(humanSnap)) : 0;
    const boosted = (human === "CAT" ? game.catBoost : game.hamBoost) === true;
    // 🎲 랜덤 매칭에서 넘어온 AI 대전은 져도 감점 없음 (내가 고른 AI 대전이 아니니까)
    // 🔮 예언 힌트를 쓴 판은 이겨도 점수 절반
    const delta = win === human ? oracleWin(winPoints(pts.win, bonus, boosted), game.hintUsed === true) : game.fromMatch ? 0 : -Math.min(-pts.lose, score(humanSnap));
    // 🐰 연승 토끼: AI 대전도 연승(리본)과 연승 보상에 들어감 (하루 최대가 있어서 괜찮음)
    const humanWon = win === human;
    const rabbit = humanWon ? rabbitWin(humanSnap, fxOf(game, human)) : { user: {}, coins: 0, streak: 0 };
    tx.update(gameRef, {
      ...extra, status: "finished", winner: win, reason,
      [human === "CAT" ? "catDelta" : "hamDelta"]: delta,
      [human === "CAT" ? "catBonus" : "hamBonus"]: bonus,
      rabbitCoins: rabbit.coins, rabbitStreak: rabbit.streak,
    });
    // 일일 미션: AI 대전도 "대전 하기"·"이기기"에 들어감
    tx.update(humanSnap.ref, {
      ...missionProgress(humanSnap.data() ?? {}, dayKey(Date.now()), { play: 1, win: humanWon ? 1 : 0, random: 0 }),
      ...scoreInc(humanSnap, delta),
      ...streakField(humanWon, fxOf(game, human)),
      ...rabbit.user,
      ...(rabbit.coins > 0 ? { coins: FieldValue.increment(rabbit.coins) } : {}),
      ...(game.fromMatch
        ? { matchAi: nextMatchAi(matchAiOf(humanSnap.get("matchAi"), humanSnap.get("wins"), humanSnap.get("losses")), humanWon) }
        : {}),
    });
    weeklyPoints(tx, humanSnap, delta, null);
    return;
  }
  if (game.vsFriend) {
    // 친구 대전: 이기면 +30, 지면 -10 (계급 보너스·부스터 없음). 하루 제한을 넘긴 판은 점수 없음
    const loserSnap = catWon ? users.ham : users.cat;
    const d = friendDeltas(game.rated === true, score(loserSnap));
    // 🛡️ 점수 걸린 판에서만 방패를 씀
    const shield = game.rated
      ? shieldLoss(loserSnap, fxOf(game, catWon ? "HAMSTER" : "CAT"), d.lose)
      : { delta: d.lose, used: false, user: {} };
    const catDelta = catWon ? d.win : shield.delta;
    const hamDelta = catWon ? shield.delta : d.win;
    const rabbit = game.rated ? winRewards(catWon ? users.cat : users.ham, fxOf(game, win), false) : null;
    // 🍼 길냥이 동냥 (점수 걸린 판에서 진 쪽만)
    const stray = game.rated ? strayLoss(loserSnap, fxOf(game, catWon ? "HAMSTER" : "CAT"), reason) : { user: {}, coins: 0 };
    tx.update(gameRef, {
      ...extra, status: "finished", winner: win, reason, catDelta, hamDelta, catBonus: 0, hamBonus: 0,
      ...(rabbit ? rewardFields(rabbit) : { rabbitCoins: 0, rabbitStreak: 0, unicornCoins: 0, santaCoins: 0 }),
      catShield: !catWon && shield.used, hamShield: catWon && shield.used,
      strayCoins: stray.coins,
    });
    recordRecent(tx, gameRef.id, game, win, users);
    if (game.rated) {
      // 점수 걸린 친구 대전만 미션에 들어감 (친선전으로 미션 채우기 방지)
      const today = dayKey(Date.now());
      tx.update(users.cat.ref, {
        ...missionProgress(users.cat.data() ?? {}, today, { play: 1, win: catWon ? 1 : 0, random: 0 }),
        ...scoreInc(users.cat, catDelta), [catWon ? "wins" : "losses"]: FieldValue.increment(1),
        ...streakField(catWon, fxOf(game, "CAT")),
        ...(catWon ? { ...rabbit?.user } : { ...shield.user, ...stray.user }),
      });
      tx.update(users.ham.ref, {
        ...missionProgress(users.ham.data() ?? {}, today, { play: 1, win: catWon ? 0 : 1, random: 0 }),
        ...scoreInc(users.ham, hamDelta), [catWon ? "losses" : "wins"]: FieldValue.increment(1),
        ...streakField(!catWon, fxOf(game, "HAMSTER")),
        ...(catWon ? { ...shield.user, ...stray.user } : { ...rabbit?.user }),
      });
      weeklyPoints(tx, users.cat, catDelta, catWon);
      weeklyPoints(tx, users.ham, hamDelta, !catWon);
    }
    return;
  }
  // 이긴 쪽은 계급 보너스(구리 5% ~ 다이아 20%)를 더 받음
  const catBonus = catWon ? rankBonus(WIN_POINTS, score(users.cat)) : 0;
  const hamBonus = catWon ? 0 : rankBonus(WIN_POINTS, score(users.ham));
  // 🛡️ 기사 햄스터: 진 쪽이 오늘 첫 패배면 점수가 안 깎임
  const shield = catWon
    ? shieldLoss(users.ham, fxOf(game, "HAMSTER"), -Math.min(LOSE_POINTS, score(users.ham)))
    : shieldLoss(users.cat, fxOf(game, "CAT"), -Math.min(LOSE_POINTS, score(users.cat)));
  const catDelta = catWon ? winPoints(WIN_POINTS, catBonus, game.catBoost === true) : shield.delta;
  const hamDelta = catWon ? shield.delta : winPoints(WIN_POINTS, hamBonus, game.hamBoost === true);
  // 🐰 연승 토끼 · 🦄 유니콘 보상 (이긴 쪽만)
  const rabbit = winRewards(catWon ? users.cat : users.ham, fxOf(game, win), true, fxOf(game, catWon ? "HAMSTER" : "CAT"));
  // 📦 보물상자 (이긴 쪽만)
  const chest = treasureWin(catWon ? users.cat : users.ham, fxOf(game, win));
  const chestUser: Record<string, unknown> = { ...chest.user };
  // rabbit.user의 coins·potions는 아래에서 보물과 합친 값으로 덮어씀
  const winUser: Record<string, unknown> = { ...rabbit.user, ...chestUser };
  // 토끼·유니콘·산타·왕관·해적 💰과 보물 💰, 우주·보물 💖은 한 번에 더함
  const winCoins = rabbit.coins + chest.coins;
  if (winCoins > 0) winUser.coins = FieldValue.increment(winCoins);
  const winPotions = rabbit.spacePotions + chest.potions;
  if (winPotions > 0) winUser.potions = FieldValue.increment(winPotions);
  // 🕶️ 스파이냥: 진 상대의 효과를 훔쳐 둠 (다음 판에 같이 씀)
  const spy = spyWin(fxOf(game, win), fxOf(game, catWon ? "HAMSTER" : "CAT"));
  Object.assign(winUser, spy.user);
  // 🍼 길냥이: 진 쪽 동냥
  const stray = strayLoss(catWon ? users.ham : users.cat, fxOf(game, catWon ? "HAMSTER" : "CAT"), reason);
  recordRecent(tx, gameRef.id, game, win, users);
  tx.update(gameRef, {
    ...extra, status: "finished", winner: win, reason, catDelta, hamDelta, catBonus, hamBonus,
    ...rewardFields(rabbit),
    catShield: !catWon && shield.used, hamShield: catWon && shield.used,
    treasureCoins: chest.coins, treasurePotions: chest.potions,
    strayCoins: stray.coins, spyLoot: spy.loot,
  });
  const today = dayKey(Date.now());
  tx.update(users.cat.ref, {
    ...missionProgress(users.cat.data() ?? {}, today, { play: 1, win: catWon ? 1 : 0, random: 1 }),
    ...scoreInc(users.cat, catDelta),
    [catWon ? "wins" : "losses"]: FieldValue.increment(1),
    ...streakField(catWon, fxOf(game, "CAT")),
    ...(catWon ? { ...winUser, ...boostSpend(users.cat, game.catBoost === true) } : { ...shield.user, ...pirateReset(users.cat), ...stray.user }),
  });
  tx.update(users.ham.ref, {
    ...missionProgress(users.ham.data() ?? {}, today, { play: 1, win: catWon ? 0 : 1, random: 1 }),
    ...scoreInc(users.ham, hamDelta),
    [catWon ? "losses" : "wins"]: FieldValue.increment(1),
    ...streakField(!catWon, fxOf(game, "HAMSTER")),
    ...(catWon ? { ...shield.user, ...pirateReset(users.ham), ...stray.user } : { ...winUser, ...boostSpend(users.ham, game.hamBoost === true) }),
  });
  weeklyPoints(tx, users.cat, catDelta, catWon);
  weeklyPoints(tx, users.ham, hamDelta, !catWon);
}

/** 주간 랭킹 한 줄: weekly/{주}/rows/{uid} (주가 바뀌면 새 문서라서 자동으로 0부터) */
function weeklyRowRef(week: string, uid: string): DocumentReference {
  return db.collection("weekly").doc(week).collection("rows").doc(uid);
}

/**
 * 📅 주간 랭킹: 이번 주(한국 시간 월요일 0시~) 대전으로 얻고 잃은 점수를 더함.
 * 랜덤 매칭 · 점수 걸린 친구 대전 · AI 대전만 (상점 구매·선물·출석 등은 안 셈).
 * [won]이 null이면(AI 대전) 승패 수는 안 셈. 트랜잭션의 읽기가 끝난 뒤에 불러야 함.
 */
function weeklyPoints(tx: Transaction, snap: DocumentSnapshot, delta: number, won: boolean | null) {
  if (delta === 0 && won === null) return;
  const total = ((snap.get("score") as number | undefined) ?? START_SCORE) + delta;
  tx.set(weeklyRowRef(weekKey(Date.now()), snap.id), {
    pts: FieldValue.increment(delta),
    // 동점이면 이 점수에 먼저 도달한 사람이 위 (ptsAt 오름차순)
    ptsAt: Date.now(),
    ...(won === null ? {} : { [won ? "wins" : "losses"]: FieldValue.increment(1) }),
    // 랭킹에 바로 보여줄 값 (그 판이 끝났을 때 기준)
    name: (snap.get("name") as string | undefined) ?? "Player",
    country: (snap.get("country") as string | undefined) ?? null,
    look: shownAnimal(snap),
    land: snap.get("land") === true,
    total,
    at: Date.now(),
  }, { merge: true });
}

/** 🐰 연승 토끼 리본 수 (토끼로 이긴 연승 수, 최대 5). 앱은 토끼를 장착했을 때만 그림 */
function ribbons(profile: DocumentSnapshot): number {
  const s = (profile.get("winStreak") as number | undefined) ?? 0;
  return Math.max(0, Math.min(RABBIT_MAX_RIBBONS, Math.floor(s)));
}

/** 부스터를 켜뒀고 남아 있으면 1개 쓰고 true. 다 쓰면 자동으로 끔. */
/**
 * 🚀 ×3 부스터를 이번 판에 걸지. 매칭 때는 쓰지 않고(개수 그대로), 이겼을 때만 1개 씀 (boostSpend).
 * 켜 뒀는데 남은 게 없으면 꺼 둠.
 */
function useBoost(tx: Transaction, profile: DocumentSnapshot): boolean {
  if (profile.get("boostOn") !== true) return false;
  const left = (profile.get("boosts") as number | undefined) ?? 0;
  if (left <= 0) {
    tx.update(profile.ref, { boostOn: false });
    return false;
  }
  return true;
}

/** 부스터를 건 판을 이겼으면 1개 씀 (지면 그대로 남음). 이긴 사람 문서에 더할 필드 */
function boostSpend(winner: DocumentSnapshot, used: boolean): Record<string, unknown> {
  if (!used) return {};
  const left = (winner.get("boosts") as number | undefined) ?? 0;
  return left - 1 > 0 ? { boosts: FieldValue.increment(-1) } : { boosts: 0, boostOn: false };
}

/** 🫧 뽁뽁이가 막았을 때 그 사람 문서에서 1개 뺌. 다 쓰면 장착도 풀어 둠 */
function wrapSpend(owner: DocumentSnapshot): { wraps: number | FieldValue; wrapOn?: boolean } {
  const left = (owner.get("wraps") as number | undefined) ?? 0;
  return left - 1 > 0 ? { wraps: FieldValue.increment(-1) } : { wraps: 0, wrapOn: false };
}

/** 📦 상자냥이 막은 뽁뽁이를 다시 챙김: 뽁뽁이는 그대로, 오늘 챙긴 횟수만 +1 */
function boxSpend(owner: DocumentSnapshot, today: string): { boxDay: string; boxSaves: number } {
  const saves = owner.get("boxDay") === today ? ((owner.get("boxSaves") as number | undefined) ?? 0) : 0;
  return { boxDay: today, boxSaves: saves + 1 };
}

/** 🐈‍⬛ 아홉목숨냥: 부활에 목숨 1개 씀 (주가 바뀌었으면 새 주로) */
function nineSpend(owner: DocumentSnapshot): { nineMonth: string; nineUsed: number } {
  const month = monthKey(Date.now());
  const used = owner.get("nineMonth") === month ? ((owner.get("nineUsed") as number | undefined) ?? 0) : 0;
  return { nineMonth: month, nineUsed: used + 1 };
}

/** 게임 문서 → 규칙 계산용 판 */
function boardOf(game: Game): Board {
  return {
    cat: game.cat, ham: game.ham,
    catSplits: game.catSplits ?? MAX_SPLITS, hamSplits: game.hamSplits ?? MAX_SPLITS,
    catRevives: game.catRevives ?? 0, hamRevives: game.hamRevives ?? 0,
    catWraps: game.catWraps ?? 0, hamWraps: game.hamWraps ?? 0,
  };
}

/** 🫧 뽁뽁이를 장착해 뒀으면 이번 판에 1개 들고 감 (막았을 때만 줄어듦). 장착했는데 없으면 장착을 풀어 둠 */
function useWrap(tx: Transaction, profile: DocumentSnapshot): number {
  const n = wrapsForGame(profile.get("wrapOn"), profile.get("wraps"));
  if (n === 0 && profile.get("wrapOn") === true) tx.update(profile.ref, { wrapOn: false });
  return n;
}

/** 지금 차례인 사람이 제한 시간을 넘겼는지 (서버 시계 기준) */
function isLate(game: Game): boolean {
  // 친구 대전에서 아직 들어오지 않은 사람은 시간 초과로 지지 않음 (대신 FRIEND_ENTER_MS 뒤 대전 취소)
  if (notEntered(game, game.turn)) return false;
  const limit = (game.turn === "CAT" ? game.catTurnMs : game.hamTurnMs) ?? TURN_LIMIT_MS;
  return Date.now() - game.turnStartedAt > limit + TIMEOUT_GRACE_MS;
}

/** 이번 판에 보일 장착 캐릭터 (무료 햄스터·유료 스킨·계급 캐릭터). 시계 햄스터는 여기 없음 → null */
function lookOf(profile: DocumentSnapshot): string | null {
  return lookSkin(profile.get("equipped"), profile.get("skins"), (profile.get("score") as number | undefined) ?? START_SCORE);
}

/**
 * ⏱ 적용해 둔 시계 햄스터가 남아 있으면 1개를 쓰고 그 id를, 없으면 null.
 * 장착 캐릭터와 따로라서 캐릭터 효과도 같이 적용됨. 다 쓰면 적용도 풀림.
 */
function useClock(tx: Transaction, profile: DocumentSnapshot): string | null {
  const animals = profile.get("animals");
  const clock = clockOf(profile.get("clock"), profile.get("equipped"), animals);
  if (!clock) {
    // 다 쓴 시계 햄스터가 적용(또는 예전 방식으로 장착)된 채 남아 있으면 정리
    const stale: Record<string, null> = {};
    if (isClock(profile.get("clock"))) stale.clock = null;
    if (isClock(profile.get("equipped"))) stale.equipped = null;
    if (Object.keys(stale).length > 0) tx.update(profile.ref, stale);
    return null;
  }
  const left = (animals as Record<string, number>)[clock];
  const done = left - 1 <= 0;
  tx.update(profile.ref, {
    [`animals.${clock}`]: done ? 0 : FieldValue.increment(-1),
    ...(done ? { clock: null } : {}),
    // 예전 방식(시계 햄스터를 장착)이면 다 썼을 때 장착도 풀기
    ...(done && profile.get("equipped") === clock ? { equipped: null } : {}),
  });
  return clock;
}

/** 게임을 끝낼 때 필요한 두 사람 문서 (사람끼리 대전이면 최근 대전 기록용 social 문서도) */
interface Players {
  cat: DocumentSnapshot;
  ham: DocumentSnapshot;
  catSocial?: DocumentSnapshot;
  hamSocial?: DocumentSnapshot;
}

async function readPlayers(tx: Transaction, game: Game): Promise<Players> {
  // AI 쪽은 사용자 문서가 없으므로, 사람 문서를 두 자리에 모두 넣어 둠 (finishGame이 사람 쪽만 씀)
  if (game.vsAi) {
    const human = await tx.get(db.collection("users").doc(game.catUid === AI_UID ? game.hamUid : game.catUid));
    return { cat: human, ham: human };
  }
  const [cat, ham, catSocial, hamSocial] = await Promise.all([
    tx.get(db.collection("users").doc(game.catUid)),
    tx.get(db.collection("users").doc(game.hamUid)),
    tx.get(db.collection("social").doc(game.catUid)),
    tx.get(db.collection("social").doc(game.hamUid)),
  ]);
  return { cat, ham, catSocial, hamSocial };
}

/** 👥 사람끼리 대전이 끝나면 두 사람의 "최근 대전 5판"에 상대를 남김 (다시 대전 요청·친구 추가용) */
function recordRecent(tx: Transaction, gameId: string, game: Game, win: Side, users: Players) {
  if (!users.catSocial || !users.hamSocial) return;
  const at = Date.now();
  tx.set(users.catSocial.ref, {
    recent: pushRecent(users.catSocial.get("recent"), { gameId, uid: game.hamUid, name: game.hamName ?? "Player", won: win === "CAT", at }),
  }, { merge: true });
  tx.set(users.hamSocial.ref, {
    recent: pushRecent(users.hamSocial.get("recent"), { gameId, uid: game.catUid, name: game.catName ?? "Player", won: win === "HAMSTER", at }),
  }, { merge: true });
}

/**
 * 랜덤 매칭. 앱은 상대를 찾을 때까지 몇 초마다 이 함수를 호출합니다(호출 자체가 "아직 기다리는 중" 신호).
 * 기다리는 다른 사람이 있으면 게임을 만들고 gameId를, 없으면 null을 돌려줍니다.
 * 앱은 기다리는 동안 queue/{내 uid} 문서를 실시간으로 보다가, 다른 사람이 나를 잡으면(status "matched") 바로 들어갑니다.
 *
 * 많은 사람이 동시에 기다려도 서로 막히지 않도록 세 단계로 나눕니다.
 *  ① 내 대기열 문서 하나만 잠그는 트랜잭션: 이미 잡혔으면 그 게임, 아니면 "기다리는 중" 갱신
 *  ② 후보 찾기: 트랜잭션 밖에서 읽기만 (내 점수 위·아래 가까운 사람 + 가장 오래 기다린 사람)
 *  ③ 확정: 나와 고른 상대, 두 사람 문서만 잠그는 트랜잭션에서 둘 다 아직 기다리는지 확인하고 게임 생성
 */
export const matchmake = onCall(async (req) => {
  const uid = requireUser(req);
  const myCountry = cleanCountry((req.data as { country?: unknown } | null)?.country);
  // 🌙 밤냥이용: 폰의 UTC와의 시차(분)
  const myTz = cleanTz((req.data as { tz?: unknown } | null)?.tz);
  const meRef = db.collection("queue").doc(uid);

  const [myProfile, mySocial] = await Promise.all([db.collection("users").doc(uid).get(), socialRef(uid).get()]);
  if (!myProfile.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
  denyBanned(myProfile);
  // 랭킹에 국기를 보여주려고 나라를 프로필에도 저장
  if (myCountry && myProfile.get("country") !== myCountry) await myProfile.ref.update({ country: myCountry });
  if (myTz !== null && myProfile.get("tzMin") !== myTz) await myProfile.ref.update({ tzMin: myTz });
  const myBlocked = cleanMap(mySocial.get("blocked"));
  const myScore = (myProfile.get("score") as number | undefined) ?? START_SCORE;

  // ① 내 문서만 잠금
  const joined = await db.runTransaction(async (tx) => {
    const now = Date.now();
    const me = await tx.get(meRef);
    // 이미 매칭됐고 그 게임이 아직 진행 중이면 그대로 돌려줌 (재접속 · 다른 사람이 나를 잡음)
    if (me.exists && me.get("status") === "matched") {
      const g = await tx.get(db.collection("games").doc(me.get("gameId")));
      if (g.exists && g.get("status") === "playing") {
        const old = g.data() as Game;
        // 두 사람 다 나가서 버려진 판이면 그 판으로 다시 들어가지 않음: 차례였던 사람의 시간 초과 패배로 정리하고 새 상대를 찾음
        if (!isAbandoned(old.turnStartedAt, now)) return { gameId: g.id };
        finishGame(tx, g.ref, old, opponent(old.turn), "timeout", await readPlayers(tx, old));
      }
    }
    const createdAt = me.exists && me.get("status") === "waiting" ? (me.get("createdAt") as number) : now;
    tx.set(meRef, {
      status: "waiting",
      heartbeat: now,
      createdAt,
      score: myScore,
      country: myCountry,
      blocked: Object.keys(myBlocked).filter(isUid),
      gameId: null,
    });
    return { createdAt };
  });
  if ("gameId" in joined) return { gameId: joined.gameId };

  // ② 후보 찾기 (잠그지 않음)
  const now = Date.now();
  const fresh: QueryDocumentSnapshot[] = [];
  const stale: QueryDocumentSnapshot[] = [];
  for (const d of await queueCandidates(myScore)) {
    if (d.id === uid) continue;
    if (now - ((d.get("heartbeat") as number) ?? 0) >= QUEUE_STALE_MS) stale.push(d);
    // 🚫 내가 차단했거나 나를 차단한 사람과는 매칭하지 않음 (대기열 문서에 각자의 차단 목록을 실어 둠)
    else if (!blockedEither(uid, myBlocked, d.id, Object.fromEntries(((d.get("blocked") as unknown[] | undefined) ?? []).filter(isUid).map((b) => [b, 1])))) fresh.push(d);
  }
  // 앱을 끄고 사라진 사람의 대기열 문서 정리 (그사이 바뀌었으면 지우지 않음)
  await Promise.all(stale.slice(0, 10).map((d) => d.ref.delete({ lastUpdateTime: d.updateTime }).catch(() => undefined)));

  // 비슷한 점수끼리 (오래 기다릴수록 범위가 넓어지고 5초 뒤엔 아무나)
  const ranked = rankOpponents(
    { id: uid, score: myScore, createdAt: joined.createdAt },
    fresh.map((d) => ({ id: d.id, score: (d.get("score") as number | undefined) ?? START_SCORE, createdAt: d.get("createdAt") as number })),
    now,
  );

  // ③ 두 사람만 잠그고 확정
  for (const c of ranked.slice(0, MATCH_TRIES)) {
    const r = await confirmMatch(uid, c.id, myCountry);
    if (r === "left") return { gameId: null };
    if (r) return { gameId: r };
  }
  return { gameId: null };
});

/**
 * 기다리는 사람 중 상대 후보: 내 점수 바로 위·아래 가까운 사람들 + 가장 오래 기다린 사람들(허용 범위가 넓음).
 * 대기자가 아무리 많아도 읽는 양이 일정합니다.
 */
async function queueCandidates(myScore: number): Promise<QueryDocumentSnapshot[]> {
  const waiting = db.collection("queue").where("status", "==", "waiting");
  try {
    const [above, below, oldest] = await Promise.all([
      waiting.where("score", ">=", myScore).orderBy("score").limit(NEAR_LIMIT).get(),
      waiting.where("score", "<", myScore).orderBy("score", "desc").limit(NEAR_LIMIT).get(),
      waiting.orderBy("createdAt").limit(OLDEST_LIMIT).get(),
    ]);
    return [...above.docs, ...below.docs, ...oldest.docs];
  } catch (e) {
    // 색인(firestore.indexes.json)이 아직 만들어지는 중이면(배포 직후 몇 분) 예전처럼 100명까지 읽음
    logger.warn("queue index not ready, falling back", { error: String(e) });
    return (await waiting.limit(100).get()).docs;
  }
}

/**
 * 나(uid)와 상대(oppId) 두 사람 문서만 잠그고 매칭을 확정합니다.
 * gameId: 게임을 만들었거나 그사이 다른 사람이 나를 잡음 · null: 상대가 이미 떠남(다음 후보로) · "left": 내가 대기열에서 빠짐
 */
async function confirmMatch(uid: string, oppId: string, myCountry: string | null): Promise<string | null | "left"> {
  return db.runTransaction(async (tx) => {
    const now = Date.now();
    const meRef = db.collection("queue").doc(uid);
    const oppRef = db.collection("queue").doc(oppId);
    const [me, opp, myProfile, oppProfile] = await Promise.all([
      tx.get(meRef),
      tx.get(oppRef),
      tx.get(db.collection("users").doc(uid)),
      tx.get(db.collection("users").doc(oppId)),
    ]);
    if (!me.exists) return "left";
    if (me.get("status") === "matched") {
      const g = await tx.get(db.collection("games").doc(me.get("gameId")));
      return g.exists && g.get("status") === "playing" ? g.id : "left";
    }
    if (me.get("status") !== "waiting" || !myProfile.exists) return "left";
    if (!opp.exists || opp.get("status") !== "waiting" || now - ((opp.get("heartbeat") as number) ?? 0) >= QUEUE_STALE_MS) return null;
    if (!oppProfile.exists) return null;

    const gameRef = db.collection("games").doc();
    const iAmCat = Math.random() < 0.5;
    const [cat, ham] = iAmCat ? [myProfile, oppProfile] : [oppProfile, myProfile];
    // 장착 캐릭터(모습·효과)와 ⏱ 시계 햄스터(소모품, 적용해 두면 이번 판에 1개 사용)는 따로
    const catAnimal = lookOf(cat);
    const hamAnimal = lookOf(ham);
    const catClock = useClock(tx, cat);
    const hamClock = useClock(tx, ham);
    const catBoost = useBoost(tx, cat);
    const hamBoost = useBoost(tx, ham);
    const catWraps = useWrap(tx, cat);
    const hamWraps = useWrap(tx, ham);
    const catFx = mergeFx(twinFxOf(cat, catAnimal), lootOf(cat));
    const hamFx = mergeFx(twinFxOf(ham, hamAnimal), lootOf(ham));
    tx.set(gameRef, {
      catUid: cat.id,
      hamUid: ham.id,
      catName: cat.get("name") ?? "고양이",
      hamName: ham.get("name") ?? "햄스터",
      catScore: cat.get("score") ?? START_SCORE,
      hamScore: ham.get("score") ?? START_SCORE,
      cat: [1, 1],
      ham: [1, 1],
      catSplits: MAX_SPLITS,
      hamSplits: MAX_SPLITS,
      // 랜덤 매칭은 부활 1번까지
      // 🐈‍⬛ 아홉목숨냥이면 남은 목숨도 부활에 셈
      catRevives: revivesOf(cat, [catAnimal, ...catFx], RANKED_MAX_REVIVES),
      hamRevives: revivesOf(ham, [hamAnimal, ...hamFx], RANKED_MAX_REVIVES),
      catWraps,
      hamWraps,
      catCountry: iAmCat ? myCountry : cleanCountry(opp.get("country")),
      hamCountry: iAmCat ? cleanCountry(opp.get("country")) : myCountry,
      // 🚩 독립 햄스터 (땅 주인): 대전 입장 연출 · 깃발 자국
      catLand: cat.get("land") === true,
      hamLand: ham.get("land") === true,
      // 캐릭터가 없으면 예전 앱도 시계 햄스터 알림을 보이도록 시계 햄스터를 모습 칸에도 (새 앱은 catClock을 봄)
      catSkin: catAnimal ?? catClock,
      hamSkin: hamAnimal ?? hamClock,
      catClock,
      hamClock,
      // 🕶️ 스파이냥이 훔쳐 둔 효과도 이번 판에 같이 (쓰고 나면 지움)
      catFx,
      hamFx,
      catMorph: isMorph(cat),
      hamMorph: isMorph(ham),
      catMorphTo: morphTarget(cat),
      hamMorphTo: morphTarget(ham),
      catStreak: ribbons(cat),
      hamStreak: ribbons(ham),
      catBoost,
      hamBoost,
      catTurnMs: turnLimitAgainst(hamClock),
      hamTurnMs: turnLimitAgainst(catClock),
      turn: "CAT",
      status: "playing",
      winner: null,
      reason: "",
      lastDesc: "",
      explodedSide: null,
      explodedIndex: -1,
      moveNo: 0,
      turnStartedAt: now,
      createdAt: now,
    });
    // 상대 앱은 자기 대기열 문서가 "matched"로 바뀌는 걸 실시간으로 보고 바로 들어옴
    const matched = { status: "matched", gameId: gameRef.id, heartbeat: now };
    tx.update(meRef, matched);
    tx.update(oppRef, matched);
    spyClear(tx, cat);
    spyClear(tx, ham);
    return gameRef.id;
  });
}

/** 매칭 취소. */
export const leaveQueue = onCall(async (req) => {
  const uid = requireUser(req);
  const ref = db.collection("queue").doc(uid);
  await db.runTransaction(async (tx) => {
    const s = await tx.get(ref);
    if (s.exists && s.get("status") === "waiting") tx.delete(ref);
  });
  return { ok: true };
});

/** 수 두기. 차례·규칙을 서버에서 검증하고, 끝나면 점수까지 반영합니다. */
export const submitMove = onCall(async (req) => {
  const uid = requireUser(req);
  const gameId = requireGameId(req.data);
  const move = decodeMove((req.data as { move?: unknown }).move);
  if (!move) throw err("invalid-argument", "잘못된 수예요", "Invalid move");

  await db.runTransaction(async (tx) => {
    const { ref, game, side } = await loadGame(tx, gameId, uid);
    if (game.status !== "playing") throw err("failed-precondition", "이미 끝난 게임이에요", "This game is already over");
    if (game.turn !== side) throw err("failed-precondition", "내 차례가 아니에요", "It's not your turn");
    // 시간을 넘겨 도착한 수는 받지 않고 시간 초과 패배
    if (isLate(game)) {
      finishGame(tx, ref, game, opponent(side), "timeout", await readPlayers(tx, game));
      return false;
    }
    const board = boardOf(game);
    if (!isLegal(board, side, move)) throw err("invalid-argument", "규칙에 맞지 않는 수예요", "That move breaks the rules");

    // 부활물약은 실제로 가진 물약을 하나 소모 (읽기는 쓰기보다 먼저)
    const myRef = db.collection("users").doc(uid);
    const mySkin = side === "CAT" ? game.catSkin : game.hamSkin;
    const myFx = fxOf(game, side);
    const luckyAttack = myFx.includes(LUCKY_SKIN) && move.kind === "add" && move.toOpponent;
    // 수 결과는 계산만 먼저 (읽기는 모두 쓰기 전에)
    const r = applyMove(board, side, move);
    // 🐉 아기 용: 상대 방울을 터뜨리면 💰 +2 (하루 최대 10)
    const dragonPop = myFx.includes(DRAGON_SKIN) && r.exploded !== null && r.exploded.side !== side;
    // 🥷 닌자냥: 차례가 온 뒤 3초 안에 두면 💰 +1 (하루 최대 20, AI 대전은 시간 제한이 없어서 뺌)
    const ninjaQuick = myFx.includes(NINJA_SKIN) && !game.vsAi && ninjaCoins(Date.now() - game.turnStartedAt, 0) > 0;
    // 🧶 털실냥: 분할하면 💰 +2 (하루 최대 20)
    const yarnSplit = myFx.includes(YARN_SKIN) && move.kind === "split";
    const mine = move.kind === "revive" || luckyAttack || dragonPop || ninjaQuick || yarnSplit ? await tx.get(myRef) : null;
    // (🗺️ 모험의 상자냥 같은 AI는 가진 물건이 없으니 판에서만 줄어듦)
    // 🫧 상대 뽁뽁이가 막았으면 상대가 가진 뽁뽁이 1개 소모 (읽기는 쓰기보다 먼저)
    const oppRef = db.collection("users").doc(side === "CAT" ? game.hamUid : game.catUid);
    const oppWrapSnap = r.blocked && !game.vsAi ? await tx.get(oppRef) : null;
    // 🐈‍⬛ 아홉목숨냥: 부활할 때 이번 달 목숨이 남았으면 물약 대신 목숨을 씀
    const nineLife = move.kind === "revive" && mine !== null && myFx.includes(NINE_SKIN) && nineLeft(mine) > 0;
    if (move.kind === "revive" && !nineLife && (((mine?.get("potions") as number | undefined) ?? 0) < 1)) {
      throw err("failed-precondition", "부활물약이 없어요", "You have no revive potions");
    }
    // 💰 복냥이: 공격하면 50% 확률로 상점 포인트 +1 (하루 최대 30, 판정은 서버에서만)
    const today = dayKey(Date.now());
    const luckyToday = mine && mine.get("luckyDay") === today ? ((mine.get("luckyCoins") as number | undefined) ?? 0) : 0;
    const lucky = luckyAttack && mine !== null && luckyRoll(luckyToday, Math.random());
    const dragonToday = mine && mine.get("dragonDay") === today ? ((mine.get("dragonCoins") as number | undefined) ?? 0) : 0;
    const dragonGot = dragonPop && mine !== null ? dragonCoins(dragonToday) : 0;
    const ninjaToday = mine && mine.get("ninjaDay") === today ? ((mine.get("ninjaCoins") as number | undefined) ?? 0) : 0;
    const ninjaGot = ninjaQuick && mine !== null ? ninjaCoins(Date.now() - game.turnStartedAt, ninjaToday) : 0;
    const yarnToday = mine && mine.get("yarnDay") === today ? ((mine.get("yarnCoins") as number | undefined) ?? 0) : 0;
    const yarnGot = yarnSplit && mine !== null ? yarnCoins(yarnToday) : 0;
    const moveCoins = (lucky ? 1 : 0) + dragonGot + ninjaGot + yarnGot;
    // 📦 상자냥: 막은 쪽(상대)이 상자냥이면 50% 확률로 뽁뽁이를 다시 챙김 (하루 최대 2번)
    const boxed = oppWrapSnap !== null && fxOf(game, opponent(side)).includes(BOX_SKIN) &&
      boxSave(oppWrapSnap.get("boxDay") === today ? ((oppWrapSnap.get("boxSaves") as number | undefined) ?? 0) : 0, Math.random());
    const update = {
      cat: r.board.cat,
      ham: r.board.ham,
      catSplits: r.board.catSplits,
      hamSplits: r.board.hamSplits,
      catRevives: r.board.catRevives ?? 0,
      hamRevives: r.board.hamRevives ?? 0,
      catWraps: r.board.catWraps ?? 0,
      hamWraps: r.board.hamWraps ?? 0,
      lastBlocked: r.blocked,
      turn: opponent(side),
      lastDesc: r.description,
      lastDescEn: r.descriptionEn,
      lastBy: side,
      lastMove: encodeMove(move),
      lastPower: r.info.power,
      lastSum: r.info.sum,
      lastBoom: r.info.boom,
      lastLeft: r.info.splitsLeft,
      explodedSide: r.exploded?.side ?? null,
      explodedIndex: r.exploded?.index ?? -1,
      lastLucky: lucky,
      /** 이번 수로 받은 💰 (복냥이 1 · 아기 용 2 · 닌자냥 1 · 털실냥 2) */
      lastCoins: moveCoins,
      lastNinja: ninjaGot > 0,
      /** 📦 막은 뽁뽁이를 상자냥이 다시 챙겼는지 · 🐈‍⬛ 이번 부활에 목숨을 썼는지 */
      lastBoxSave: boxed,
      /** 📦 상자냥이 챙겼을 때 막은 쪽이 가진 뽁뽁이 (그대로인 개수, 아니면 -1) */
      lastBoxWraps: boxed && oppWrapSnap ? ((oppWrapSnap.get("wraps") as number | undefined) ?? 0) : -1,
      lastNineLife: nineLife,
      /** 🐈‍⬛ 목숨을 쓰고 이번 달에 남은 목숨 (목숨을 안 썼으면 -1) */
      lastNineLeft: nineLife && mine ? nineLeft(mine) - 1 : -1,
      moveNo: game.moveNo + 1,
      turnStartedAt: Date.now(),
      // 이번 판에 캐릭터로 받은 💰 합계 (결과 화면에 보여줌)
      ...(moveCoins > 0 ? { [side === "CAT" ? "catCoins" : "hamCoins"]: FieldValue.increment(moveCoins) } : {}),
    };
    // 🎭 변신 햄스터: 내 첫 수를 두고 나면 펑! 미리 정한 캐릭터로 변신 (다음 수부터 그 캐릭터 효과)
    const morphTo = side === "CAT" ? game.catMorphTo : game.hamMorphTo;
    if (mySkin === MORPH_SKIN && morphTo) {
      Object.assign(update, side === "CAT"
        ? { catSkin: morphTo, catMorphTo: null, catMorphed: true }
        : { hamSkin: morphTo, hamMorphTo: null, hamMorphed: true });
    }
    const win = winner(r.board);
    const players = win ? await readPlayers(tx, game) : null;
    if (nineLife && mine) tx.update(myRef, nineSpend(mine));
    else if (move.kind === "revive") tx.update(myRef, { potions: FieldValue.increment(-1) });
    if (oppWrapSnap) tx.update(oppRef, boxed ? boxSpend(oppWrapSnap, today) : wrapSpend(oppWrapSnap));
    if (lucky) tx.update(myRef, { coins: FieldValue.increment(1), luckyDay: today, luckyCoins: luckyToday + 1 });
    if (dragonGot > 0) tx.update(myRef, { coins: FieldValue.increment(dragonGot), dragonDay: today, dragonCoins: dragonToday + dragonGot });
    if (ninjaGot > 0) tx.update(myRef, { coins: FieldValue.increment(ninjaGot), ninjaDay: today, ninjaCoins: ninjaToday + ninjaGot });
    if (yarnGot > 0) tx.update(myRef, { coins: FieldValue.increment(yarnGot), yarnDay: today, yarnCoins: yarnToday + yarnGot });
    if (win && players) {
      finishGame(tx, ref, game, win, "normal", players, update);
    } else {
      tx.update(ref, update);
    }
    return !win && game.vsAi ? game.vsAi : null;
  }).then(async (aiNext) => {
    if (aiNext) {
      await sleep(AI_THINK_MS[aiNext]);
      await aiTurnSafe(gameId);
    }
  });
  return { ok: true };
});

/** AI가 두다가 순간 오류가 나면 몇 번 더 해 봄. 그래도 안 되면 앱이 claimTimeout으로 다시 부름 (내 수는 이미 들어갔으므로 오류로 알리지 않음) */
async function aiTurnSafe(gameId: string) {
  for (let i = 1; ; i++) {
    try {
      return await aiTurn(gameId);
    } catch (e) {
      logger.warn("ai turn failed", { gameId, try: i, error: String(e) });
      if (i >= 3) return;
      await sleep(300 * i);
    }
  }
}

/** AI 차례면 AI가 한 수 둡니다. */
async function aiTurn(gameId: string) {
  const ref = db.collection("games").doc(gameId);
  await db.runTransaction(async (tx) => {
    const snap = await tx.get(ref);
    if (!snap.exists) return;
    const game = snap.data() as Game;
    if (!game.vsAi || game.status !== "playing") return;
    const aiSide: Side = game.catUid === AI_UID ? "CAT" : "HAMSTER";
    if (game.turn !== aiSide) return;
    const board = boardOf(game);
    const aiMove = chooseMove(board, aiSide, game.stage ? STAGES[game.stage - 1].skill : game.vsAi);
    const r = applyMove(board, aiSide, aiMove);
    // 🫧 사람의 뽁뽁이가 AI 공격을 막았으면 1개 소모 (읽기는 쓰기보다 먼저)
    const humanRef = db.collection("users").doc(aiSide === "CAT" ? game.hamUid : game.catUid);
    const humanWrapSnap = r.blocked ? await tx.get(humanRef) : null;
    const today = dayKey(Date.now());
    const boxed = humanWrapSnap !== null && fxOf(game, opponent(aiSide)).includes(BOX_SKIN) &&
      boxSave(humanWrapSnap.get("boxDay") === today ? ((humanWrapSnap.get("boxSaves") as number | undefined) ?? 0) : 0, Math.random());
    const update = {
      cat: r.board.cat, ham: r.board.ham,
      catSplits: r.board.catSplits, hamSplits: r.board.hamSplits,
      catRevives: r.board.catRevives ?? 0, hamRevives: r.board.hamRevives ?? 0,
      catWraps: r.board.catWraps ?? 0, hamWraps: r.board.hamWraps ?? 0,
      lastBlocked: r.blocked,
      turn: opponent(aiSide),
      lastDesc: r.description,
      lastDescEn: r.descriptionEn,
      lastBy: aiSide,
      lastMove: encodeMove(aiMove),
      lastPower: r.info.power,
      lastSum: r.info.sum,
      lastBoom: r.info.boom,
      lastLeft: r.info.splitsLeft,
      explodedSide: r.exploded?.side ?? null,
      explodedIndex: r.exploded?.index ?? -1,
      lastLucky: false,
      lastCoins: 0,
      lastBoxSave: boxed,
      lastBoxWraps: boxed && humanWrapSnap ? ((humanWrapSnap.get("wraps") as number | undefined) ?? 0) : -1,
      // 🗺️ 모험의 아홉목숨냥은 물약이 아니라 목숨으로 부활
      lastNineLife: aiMove.kind === "revive" && fxOf(game, aiSide).includes(NINE_SKIN),
      lastNineLeft: -1,
      moveNo: game.moveNo + 1,
      turnStartedAt: Date.now(),
    };
    if (humanWrapSnap) tx.update(humanRef, boxed ? boxSpend(humanWrapSnap, today) : wrapSpend(humanWrapSnap));
    const win = winner(r.board);
    if (win) {
      finishGame(tx, ref, game, win, "normal", await readPlayers(tx, game), update);
    } else {
      tx.update(ref, update);
    }
  });
}

/**
 * AI 대전 시작 (점수가 걸린 대전). 판과 AI의 수는 모두 서버가 처리합니다.
 * 점수: 쉬움 +1/0, 보통 +5/-1, 어려움 +10/-2. 랜덤 매칭 대기 중에 하는 판(fromMatch: 자동으로 넘어온 판과 거기서 이어 한 "한 판 더", 로비에서 고른 판은 제외)은 져도 0.
 */
export const startAiGame = onCall(async (req) => {
  const uid = requireUser(req);
  const asked = (req.data as { level?: unknown } | null)?.level;
  const country = cleanCountry((req.data as { country?: unknown } | null)?.country);
  if (!isAiLevel(asked)) throw err("invalid-argument", "난이도를 골라 주세요", "Please choose a difficulty");
  // 🎲 랜덤 매칭에서 넘어왔다고 하면 대기열에 실제로 있는지 서버가 확인 (leaveQueue면 확인 뒤 대기열에서 뺌)
  const askedFallback = (req.data as { fromMatch?: unknown } | null)?.fromMatch === true;
  const leave = (req.data as { leaveQueue?: unknown } | null)?.leaveQueue === true;
  let fromMatch = false;
  if (askedFallback) {
    const qRef = db.collection("queue").doc(uid);
    fromMatch = await db.runTransaction(async (tx) => {
      const q = await tx.get(qRef);
      const ok = isMatchFallback(q.exists ? { status: q.get("status"), heartbeat: q.get("heartbeat") } : null, Date.now(), QUEUE_STALE_MS);
      if (ok && leave) tx.delete(qRef);
      return ok;
    });
  }
  // ×3 부스터는 랜덤 매칭 전용이라 AI 대전에서는 쓰지 않음
  const me = await db.collection("users").doc(uid).get();
  if (!me.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
  if (country && me.get("country") !== country) await me.ref.update({ country });
  // 🎲 랜덤 매칭에서 넘어온 판은 난이도를 서버가 고름: 처음 온 사람은 쉬움부터, 연승·연패에 따라 오르내림
  const level: AiLevel = fromMatch ? matchAiOf(me.get("matchAi"), me.get("wins"), me.get("losses")).lv : asked;
  return createAiGame(uid, me, { level, fromMatch, country });
});

/**
 * 🗺️ 햄스터 모험 스테이지 시작. 점수 없음, 처음 이기면 💰·💖 (finishGame). 앞 스테이지를 깨야 열림.
 * 사람이 늘 먼저 둠.
 */
export const startStage = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const n = (req.data as { stage?: unknown } | null)?.stage;
  const country = cleanCountry((req.data as { country?: unknown } | null)?.country);
  const me = await db.collection("users").doc(uid).get();
  if (!me.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
  denyBanned(me);
  if (!stageOpen(n, me.get("stageClear"))) throw err("failed-precondition", "앞 스테이지를 먼저 깨 주세요", "Clear the previous stage first");
  return createAiGame(uid, me, { level: STAGES[n - 1].level, fromMatch: false, country, stage: n });
});

/** AI 대전 판을 만들고, AI가 먼저면 첫 수까지 둠 ([stage]가 있으면 🗺️ 모험: 상대 고양이의 모습·방울·물건으로) */
async function createAiGame(
  uid: string, me: DocumentSnapshot,
  { level, fromMatch, country, stage }: { level: AiLevel; fromMatch: boolean; country: string | null; stage?: number },
) {
  const foe = stage ? STAGES[stage - 1] : null;
  const humanIsCat = foe !== null || Math.random() < 0.5;
  const now = Date.now();
  const turnMs = foe ? foe.turnMs : AI_TURN_MS[level];
  const gameRef = db.collection("games").doc();
  const aiName = foe ? foe.name : `AI 친구 (${AI_LABEL[level]})`;
  const myName = me.get("name") ?? "나";
  const myScore = me.get("score") ?? START_SCORE;
  const myWraps = wrapsForGame(me.get("wrapOn"), me.get("wraps"));
  // AI 대전에서는 ⏱ 시계 햄스터를 쓰지 않음 (모습도 장착 캐릭터만)
  const aiSkin = lookOf(me);
  const myRevives = revivesOf(me, [aiSkin, ...twinFxOf(me, aiSkin)]);
  await gameRef.set({
    vsAi: level,
    fromMatch,
    ...(stage ? { stage } : {}),
    catCountry: humanIsCat ? country : null,
    hamCountry: humanIsCat ? null : country,
    catLand: humanIsCat && me.get("land") === true,
    hamLand: !humanIsCat && me.get("land") === true,
    catUid: humanIsCat ? uid : AI_UID,
    hamUid: humanIsCat ? AI_UID : uid,
    catName: humanIsCat ? myName : aiName,
    hamName: humanIsCat ? aiName : myName,
    catScore: humanIsCat ? myScore : 0,
    hamScore: humanIsCat ? 0 : myScore,
    // AI 대전은 시간 제한이 없어 동물을 쓰지 않음 (남아 있으면 모습만)
    catSkin: humanIsCat ? aiSkin : null,
    hamSkin: humanIsCat ? foe?.skin ?? null : aiSkin,
    catFx: humanIsCat ? twinFxOf(me, aiSkin) : [],
    hamFx: humanIsCat ? [] : twinFxOf(me, aiSkin),
    catMorph: humanIsCat && isMorph(me),
    hamMorph: !humanIsCat && isMorph(me),
    catMorphTo: humanIsCat ? morphTarget(me) : null,
    hamMorphTo: humanIsCat ? null : morphTarget(me),
    catStreak: humanIsCat ? ribbons(me) : 0,
    hamStreak: humanIsCat ? 0 : ribbons(me),
    cat: [1, 1],
    ham: foe ? foe.start : [1, 1],
    catSplits: MAX_SPLITS,
    hamSplits: foe ? foe.splits : MAX_SPLITS,
    catRevives: humanIsCat ? myRevives : 0,
    hamRevives: humanIsCat ? foe?.revives ?? 0 : myRevives,
    catWraps: humanIsCat ? myWraps : 0,
    hamWraps: humanIsCat ? foe?.wraps ?? 0 : myWraps,
    catTurnMs: turnMs,
    hamTurnMs: turnMs,
    turn: "CAT",
    status: "playing",
    winner: null,
    reason: "",
    lastDesc: "",
    explodedSide: null,
    explodedIndex: -1,
    moveNo: 0,
    turnStartedAt: now,
    createdAt: now,
  });
  if (!humanIsCat) {
    // AI가 고양이면 먼저 둠 (앱이 화면을 띄울 시간을 조금 줌)
    await sleep(AI_THINK_MS[level] + 300);
    await aiTurnSafe(gameRef.id);
  }
  return { gameId: gameRef.id };
}

/** 기권 (게임 중 나가기). */
export const forfeit = onCall(async (req) => {
  const uid = requireUser(req);
  const gameId = requireGameId(req.data);
  await db.runTransaction(async (tx) => {
    const { ref, game, side } = await loadGame(tx, gameId, uid);
    if (game.status !== "playing") return;
    // 친구가 아직 안 들어왔는데 나가면 기권이 아니라 취소 (점수 변화 없음)
    if (someoneMissing(game)) {
      abortFriendGame(tx, ref, game);
      return;
    }
    // 🔁 매칭을 기다리며 하던 AI 대전인데 그사이 사람 상대가 잡혔으면: 기권이 아니라 점수 없이 끝냄
    if (game.vsAi) {
      const queue = await tx.get(db.collection("queue").doc(uid));
      const matchedId = queue.exists ? queue.get("gameId") : null;
      const matched = typeof matchedId === "string" ? await tx.get(db.collection("games").doc(matchedId)) : null;
      if (canSwitchFromAi(
        { id: gameId, vsAi: game.vsAi, status: game.status, createdAt: game.createdAt },
        queue.exists ? { status: queue.get("status"), gameId: matchedId } : null,
        matched?.exists ? { id: matched.id, status: matched.get("status"), createdAt: matched.get("createdAt"), vsAi: matched.get("vsAi") } : null,
      )) {
        tx.update(ref, { status: "finished", winner: null, reason: "switch", catDelta: 0, hamDelta: 0 });
        return;
      }
    }
    const players = await readPlayers(tx, game);
    finishGame(tx, ref, game, opponent(side), "forfeit", players);
  });
  return { ok: true };
});

/** 상대가 제한 시간을 넘겼을 때 승리를 가져옵니다. 시간은 서버 시계로 판단합니다. */
export const claimTimeout = onCall(async (req) => {
  const uid = requireUser(req);
  const gameId = requireGameId(req.data);
  let aiStuck = false;
  const won = await db.runTransaction(async (tx) => {
    const { ref, game, side } = await loadGame(tx, gameId, uid);
    aiStuck = false;
    if (game.status !== "playing") return false;
    // 🤖 AI 차례인데 한참 안 뒀으면(서버 순간 오류) 이어서 두게 함
    if (game.vsAi && game.turn !== side) {
      aiStuck = Date.now() - game.turnStartedAt > AI_STUCK_MS;
      return false;
    }
    // 친구 대전에서 한 사람이 끝내 안 들어옴 → 승패 없이 취소
    if (shouldAbort(game, Date.now())) {
      abortFriendGame(tx, ref, game);
      return false;
    }
    // 온라인: 상대 차례가 시간 초과면 내가 승리 / AI 대전: 내 차례가 시간 초과면 AI 승리
    const lateSide = game.vsAi ? side : opponent(side);
    if (game.turn !== lateSide || !isLate(game)) return false;
    finishGame(tx, ref, game, opponent(lateSide), "timeout", await readPlayers(tx, game));
    return !game.vsAi;
  });
  if (aiStuck) await aiTurnSafe(gameId);
  return { won };
});

const lookupKey = googleKeyLookup();

/**
 * AdMob 서버 측 확인(SSV) 콜백. AdMob 콘솔의 보상형 광고 단위 설정에 이 함수의 URL을 넣습니다.
 * 서명이 맞고, 그 사용자가 해당 게임에서 졌고, 아직 보상받지 않았으면 점수를 돌려줍니다.
 */
export const admobSsv = onRequest(async (req, res) => {
  const raw = req.originalUrl.split("?")[1] ?? "";
  // AdMob 콘솔의 "확인" 버튼은 파라미터 없이 호출하므로 200으로 응답
  if (!raw) {
    res.status(200).send("ok");
    return;
  }
  let p;
  try {
    p = await verifySsv(raw, lookupKey);
  } catch (e) {
    logger.error("SSV verify error", e);
    res.status(500).send("verify error");
    return;
  }
  if (!p) {
    res.status(403).send("bad signature");
    return;
  }
  if (!REWARDED_AD_UNITS.includes(p.adUnit)) {
    logger.info("SSV for other ad unit ignored", { adUnit: p.adUnit });
    res.status(200).send("ignored");
    return;
  }
  // 🧹 오래된 콜백은 거절 (adRewards 중복 확인 기록은 AD_REWARD_KEEP_MS 뒤 지워지므로, 그보다 오래된 콜백을 다시 보내 보상받지 못하게)
  if (!ssvFresh(p.timestampMs, Date.now())) {
    logger.warn("SSV too old", { timestampMs: p.timestampMs, transactionId: p.transactionId });
    res.status(200).send("too old");
    return;
  }
  const gameId = p.customData;
  if (!p.userId || !p.transactionId || !/^[A-Za-z0-9]{1,40}$/.test(gameId)) {
    res.status(200).send("ignored");
    return;
  }

  // 상점의 "광고 보고 💖 부활물약 받기" (하루 POTION_ADS_PER_DAY번)
  if (gameId === "potion") {
    const potionResult = await db.runTransaction(async (tx) => {
      const rewardRef = db.collection("adRewards").doc(p.transactionId.replace(/[^A-Za-z0-9_-]/g, "_"));
      const userRef = db.collection("users").doc(p.userId);
      const [done, u] = await Promise.all([tx.get(rewardRef), tx.get(userRef)]);
      if (done.exists) return "duplicate";
      if (!u.exists) return "no user";
      const today = dayKey(Date.now());
      const used = potionAdsToday(u.data() ?? {}, today);
      tx.create(rewardRef, { uid: p.userId, kind: "potion", at: Date.now(), granted: used < POTION_ADS_PER_DAY });
      if (used >= POTION_ADS_PER_DAY) return "daily limit";
      tx.update(userRef, { potions: FieldValue.increment(1), potionAdDay: today, potionAds: used + 1 });
      return "potion +1";
    });
    logger.info("SSV potion", { uid: p.userId, result: potionResult });
    res.status(200).send(potionResult);
    return;
  }

  const result = await db.runTransaction(async (tx) => {
    const rewardRef = db.collection("adRewards").doc(p.transactionId.replace(/[^A-Za-z0-9_-]/g, "_"));
    if ((await tx.get(rewardRef)).exists) return "duplicate";
    const gameRef = db.collection("games").doc(gameId);
    const gameSnap = await tx.get(gameRef);
    if (!gameSnap.exists) return "no game";
    const game = gameSnap.data() as Game & { winner?: Side; catDelta?: number; hamDelta?: number; catRefund?: number; hamRefund?: number };
    const side = sideOf(game, p.userId);
    if (!side || game.status !== "finished" || game.winner === side) return "not a loss";
    if (game.vsAi) return "ai game";
    if (game.vsFriend) return "friend game";
    const refundField = side === "CAT" ? "catRefund" : "hamRefund";
    if ((game[refundField] ?? 0) > 0) return "already refunded";
    const lost = -((side === "CAT" ? game.catDelta : game.hamDelta) ?? 0);
    const refund = Math.min(AD_REFUND_POINTS, Math.max(0, lost));
    const userSnap = await tx.get(db.collection("users").doc(p.userId));
    if (!userSnap.exists) return "no user";
    tx.create(rewardRef, { uid: p.userId, gameId, refund, at: Date.now() });
    if (refund > 0) {
      tx.update(gameRef, { [refundField]: refund });
      tx.update(userSnap.ref, { ...scoreInc(userSnap, refund) });
    }
    return `refunded ${refund}`;
  });
  logger.info("SSV", { uid: p.userId, gameId, result });
  res.status(200).send(result);
});

/**
 * 상점 구매. 상점 포인트(coins, 결제로 충전)를 먼저 쓰고 모자라면 점수에서 씁니다.
 * - POTION: 부활물약 (묶음 1·3·5·10개)
 * - WRAP: 🫧 뽁뽁이 (묶음 1·3·5·10개, 사면 바로 장착)
 * - SHEEP / DOG / GIRAFFE: 동물 캐릭터 (사면 바로 장착)
 */
export const buyItem = onCall(async (req) => {
  const uid = requireUser(req);
  const item = (req.data as { item?: unknown } | null)?.item;
  const rawQty = (req.data as { qty?: unknown } | null)?.qty;
  const qty = rawQty === undefined || rawQty === null ? 1 : rawQty;
  if (item === "LAND") {
    // 🚩 땅: 점수로만 (💰 상점 포인트는 결제로 살 수 있어서 안 씀), 계정당 한 번
    if (qty !== 1) throw err("invalid-argument", "없는 묶음이에요", "No such bundle");
    const ref = db.collection("users").doc(uid);
    await db.runTransaction(async (tx) => {
      const u = await tx.get(ref);
      if (!u.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
      // 🏅 계급·랭킹 점수(score)로 삼: 랭킹 점수에서 빠지고 쓸 수 있는 점수(wallet)도 같이 빠짐 (0 밑으로는 안 내려감)
      const score = (u.get("score") as number | undefined) ?? START_SCORE;
      const check = landCheck(u.get("land"), score);
      if (check === "owned") throw err("already-exists", "이미 우리 땅이 있어요", "You already own the land");
      if (check === "short") throw err("failed-precondition", `점수가 부족해요 (${LAND_PRICE}점 필요)`, `Not enough score (${LAND_PRICE} needed)`);
      // landPaid: 환불할 때 어디서 얼마 빠졌는지 (tools/admin/reset-skins.mjs)
      const landPaid = { score: LAND_PRICE, wallet: Math.min(LAND_PRICE, walletOf(u)) };
      tx.update(ref, { ...scoreInc(u, -LAND_PRICE), land: true, landAt: Date.now(), landRank: true, landPaid });
    });
    logger.info("land bought", { uid });
    await recordSale("LAND", 1, 0, LAND_PRICE);
    return { ok: true };
  }
  if (typeof item !== "string" || (item !== "POTION" && item !== "WRAP" && item !== "BOOST" && item !== "RENAME" && !ANIMALS[item] && !isCosmetic(item))) {
    throw err("invalid-argument", "없는 상품이에요", "No such item");
  }
  // 물약·뽁뽁이·부스터·동물은 묶음 할인 (1·3·5·10개), 나머지는 1개씩
  const bundle = BUNDLES[item] ? bundlePrice(item, qty) : (qty === 1 ? 0 : null);
  if (bundle === null) throw err("invalid-argument", "없는 묶음이에요", "No such bundle");
  const count = BUNDLES[item] ? (qty as number) : 1;
  const price = BUNDLES[item] ? bundle : item === "POTION" ? POTION_PRICE : item === "WRAP" ? WRAP_PRICE : item === "BOOST" ? BOOST_PRICE : item === "RENAME" ? RENAME_PRICE
    : isCosmetic(item) ? COSMETIC_SKINS[item] : ANIMALS[item].price;
  const userRef = db.collection("users").doc(uid);
  const paid = await db.runTransaction(async (tx) => {
    const u = await tx.get(userRef);
    if (!u.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    if (isCosmetic(item) && ((u.get("skins") as unknown[] | undefined) ?? []).includes(item)) {
      throw err("already-exists", "이미 가진 스킨이에요", "You already own this skin");
    }
    // ⏳ 기간 한정 캐릭터는 판매 기간에만 (서버 시계 기준)
    if (!onSale(item, Date.now())) throw err("failed-precondition", "판매 기간이 아니에요", "This item is not on sale now");
    const coins = (u.get("coins") as number | undefined) ?? 0;
    // 상점 포인트(결제)를 먼저 쓰고, 모자라는 만큼 계급·랭킹 점수(score)에서
    const pay = splitPayment(price, coins, (u.get("score") as number | undefined) ?? START_SCORE);
    if (!pay) throw err("failed-precondition", `포인트가 부족해요 (${price} 필요)`, `Not enough points (${price} needed)`);
    const { fromCoins, fromScore } = pay;
    tx.update(
      userRef,
      item === "POTION"
        ? { ...spendScore(u, fromScore), coins: FieldValue.increment(-fromCoins), potions: FieldValue.increment(count) }
        : item === "WRAP"
        // 🫧 뽁뽁이: 개수를 더하고 바로 장착 (상점에서 장착/해제)
        ? { ...spendScore(u, fromScore), coins: FieldValue.increment(-fromCoins), wraps: FieldValue.increment(count), wrapOn: true }
        : isCosmetic(item)
        // 유료 스킨: 한 번 사면 계속 (바로 장착)
        ? { ...spendScore(u, fromScore), coins: FieldValue.increment(-fromCoins), skins: FieldValue.arrayUnion(item), equipped: item }
        : item === "RENAME"
        // ✏️ 닉네임 변경권 1장
        ? { ...spendScore(u, fromScore), coins: FieldValue.increment(-fromCoins), renameTickets: FieldValue.increment(1) }
        : item === "BOOST"
        // 부스터: 산 개수만큼 추가하고 바로 켬
        ? { ...spendScore(u, fromScore), coins: FieldValue.increment(-fromCoins), boosts: FieldValue.increment(count), boostOn: true }
        : {
          // ⏱ 시계 햄스터는 소모품: 개수를 더하고 바로 적용 (장착 캐릭터는 그대로)
          ...spendScore(u, fromScore), coins: FieldValue.increment(-fromCoins),
          [`animals.${item}`]: FieldValue.increment(count), clock: item,
          // 예전 방식으로 다른 시계 햄스터를 장착해 둔 상태였으면 장착은 풀어 둠 (적용으로 옮김)
          ...(isClock(u.get("equipped")) ? { equipped: null } : {}),
        },
    );
    return pay;
  });
  await recordSale(item, count, paid.fromCoins, paid.fromScore);
  return { ok: true };
});

/**
 * 📊 상점에서 판 것을 그날(한국 날짜) salesDaily 문서에 더함.
 * 구매 트랜잭션 밖에서 씀: 한 문서에 몰리는 쓰기가 구매를 막지 않게, 실패해도 구매는 그대로.
 */
async function recordSale(item: string, count: number, fromCoins: number, fromScore: number): Promise<void> {
  const d = saleDelta(count, fromCoins, fromScore);
  await db.collection("salesDaily").doc(dayKey(Date.now())).set({
    items: {
      [item]: {
        qty: FieldValue.increment(d.qty), orders: FieldValue.increment(d.orders),
        coins: FieldValue.increment(d.coins), score: FieldValue.increment(d.score),
      },
    },
    at: Date.now(),
  }, { merge: true }).catch((e) => logger.warn("sale not recorded", { item, count, error: String(e) }));
}

/** 가진 동물 캐릭터 장착 (null이면 기본 고양이/햄스터). 다음 판부터 적용됩니다. */
export const equipAnimal = onCall(async (req) => {
  const uid = requireUser(req);
  const animal = (req.data as { animal?: unknown } | null)?.animal ?? null;
  if (animal !== null && (typeof animal !== "string" || (!ANIMALS[animal] && !isFreeSkin(animal) && !isCosmetic(animal) && !isRankSkin(animal)))) {
    throw err("invalid-argument", "없는 캐릭터예요", "No such character");
  }
  const userRef = db.collection("users").doc(uid);
  await db.runTransaction(async (tx) => {
    const u = await tx.get(userRef);
    const left = animal === null ? 0 : ((u.get(`animals.${animal}`) as number | undefined) ?? 0);
    // 무료 캐릭터는 가진 개수와 상관없이 장착
    if (isRankSkin(animal)) {
      // 🦄 계급 캐릭터: 팔지 않고, 계급이 되면 장착
      if (((u.get("score") as number | undefined) ?? START_SCORE) < RANK_SKINS[animal]) {
        throw err("failed-precondition", "다이아 계급부터 장착할 수 있어요", "Unlocks at Diamond rank");
      }
    } else if (isCosmetic(animal)) {
      const skins = u.get("skins") as unknown;
      if (!Array.isArray(skins) || !skins.includes(animal)) {
        throw err("failed-precondition", "아직 없는 스킨이에요", "You don't own this skin yet");
      }
    } else if (animal !== null && !isFreeSkin(animal) && left <= 0) {
      throw err("failed-precondition", "아직 없는 캐릭터예요", "You don't own this character yet");
    }
    // 예전 앱이 ⏱ 시계 햄스터를 "장착"하면: 예전처럼 장착하고 적용도 같이 (새 앱은 applyClock)
    tx.update(userRef, isClock(animal) ? { equipped: animal, clock: animal } : { equipped: animal });
  });
  return { ok: true };
});

/**
 * 👯 쌍둥이 햄스터가 같이 쓸 효과 고르기 (가진 캐릭터 중 최대 2개). 다음 판부터 적용
 */
export const setTwinPick = onCall(async (req) => {
  const uid = requireUser(req);
  const raw = (req.data as { skins?: unknown } | null)?.skins;
  if (!Array.isArray(raw) || raw.length > TWIN_COUNT || raw.some((s) => typeof s !== "string")) {
    throw err("invalid-argument", "캐릭터를 2개까지 골라 주세요", "Pick up to 2 characters");
  }
  const pick = [...new Set(raw as string[])];
  const userRef = db.collection("users").doc(uid);
  await db.runTransaction(async (tx) => {
    const u = await tx.get(userRef);
    if (!u.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    const skins = u.get("skins") as unknown;
    if (!Array.isArray(skins) || !skins.includes(TWIN_SKIN)) {
      throw err("failed-precondition", "아직 없는 스킨이에요", "You don't own this skin yet");
    }
    const pool = twinPool(skins, (u.get("score") as number | undefined) ?? START_SCORE);
    if (pick.some((s) => !pool.includes(s))) throw err("failed-precondition", "아직 없는 캐릭터예요", "You don't own this character yet");
    tx.update(userRef, { twinPick: pick });
  });
  return { ok: true };
});

/**
 * 🔮 예언 햄스터 힌트: AI 대전에서 내 차례에 한 판 1번, 가장 좋은 수(어려움 AI 기준)를 알려 줌.
 * 힌트를 쓴 판은 이겨도 점수가 절반 (finishGame). 두는 건 직접
 */
export const oracleHint = onCall(async (req) => {
  const uid = requireUser(req);
  const gameId = requireGameId(req.data);
  const move = await db.runTransaction(async (tx) => {
    const { ref, game, side } = await loadGame(tx, gameId, uid);
    if (!game.vsAi) throw err("failed-precondition", "AI 대전에서만 쓸 수 있어요", "Only in AI battles");
    if (game.status !== "playing") throw err("failed-precondition", "이미 끝난 게임이에요", "This game is already over");
    if (game.turn !== side) throw err("failed-precondition", "내 차례가 아니에요", "It's not your turn");
    if (!fxOf(game, side).includes(ORACLE_SKIN)) throw err("failed-precondition", "예언 햄스터가 필요해요", "You need the Oracle Hamster");
    if (game.hintUsed === true) throw err("already-exists", "이번 판 예언은 이미 썼어요", "You've already used this game's prophecy");
    const board = boardOf(game);
    const best = chooseMove(board, side, "HARD");
    tx.update(ref, { hintUsed: true, hintMove: encodeMove(best) });
    return best;
  });
  return { move: encodeMove(move) };
});

/**
 * 계정 삭제 (플레이 스토어 정책: 앱 안에서 계정과 데이터를 지울 수 있어야 함).
 * 1) 진행 중인 대전은 기권 처리 (상대 승리, 점수 반영)
 * 2) 매칭 대기열과 프로필(점수·아이템) 삭제
 * 3) 구글 로그인 계정(Firebase Auth) 삭제
 * 끝난 대전 기록은 부정행위 확인을 위해 남겨 두며, 개인정보처리방침에 적힌 대로 최대 1년 보관합니다.
 */
export const deleteAccount = onCall(async (req) => {
  const uid = requireUser(req);
  const games = db.collection("games");
  const [asCat, asHam] = await Promise.all([
    games.where("catUid", "==", uid).where("status", "==", "playing").get(),
    games.where("hamUid", "==", uid).where("status", "==", "playing").get(),
  ]);
  for (const g of [...asCat.docs, ...asHam.docs]) {
    await db.runTransaction(async (tx) => {
      const { ref, game, side } = await loadGame(tx, g.id, uid);
      if (game.status !== "playing") return;
      finishGame(tx, ref, game, opponent(side), "forfeit", await readPlayers(tx, game));
    });
  }
  // 같은 구글 계정으로 다시 가입하면 0점에서 시작하도록, 이메일 대신 해시만 남김
  const email = req.auth?.token.email;
  if (typeof email === "string") {
    await db.collection("deletedAccounts").doc(emailHash(email)).set({ at: Date.now() });
  }
  await db.collection("queue").doc(uid).delete();
  await db.collection("presence").doc(uid).delete();
  // 이번 주 📅 주간 랭킹에서도 빠짐 · 🔔 알림 토큰도 지움
  await weeklyRowRef(weekKey(Date.now()), uid).delete();
  await db.collection("pushTokens").doc(uid).delete();
  // 👥 친구들 목록과 받은 요청에서 나를 지우고, 내 social 문서도 지움
  const social = await db.collection("social").doc(uid).get();
  const others = new Set([...Object.keys(cleanMap(social.get("friends"))), ...Object.keys(cleanMap(social.get("outgoing"))), ...Object.keys(cleanMap(social.get("incoming")))]);
  for (const o of others) {
    if (!isUid(o)) continue;
    await db.collection("social").doc(o).set({
      friends: { [uid]: FieldValue.delete() }, incoming: { [uid]: FieldValue.delete() }, outgoing: { [uid]: FieldValue.delete() },
    }, { merge: true }).catch(() => undefined);
  }
  await social.ref.delete();
  // 🪪 내 닉네임을 놓아 줌 (다른 사람이 쓸 수 있게)
  const myName = (await db.collection("users").doc(uid).get()).get("name") as string | undefined;
  if (myName) {
    const n = await nameRef(myName).get();
    if (n.exists && n.get("uid") === uid) await n.ref.delete();
  }
  await db.collection("users").doc(uid).delete();
  try {
    await getAuth().deleteUser(uid);
  } catch (e) {
    logger.error("auth delete failed", { uid, e });
    throw err("internal", "계정 삭제 중 문제가 생겼어요. 다시 시도해 주세요", "Something went wrong deleting your account. Please try again");
  }
  logger.info("account deleted", { uid, forfeited: asCat.size + asHam.size });
  return { ok: true };
});

// ======================= 친구 추천 =======================

/** 친구를 초대한 사람이 받는 점수 */
const REFERRAL_POINTS = 30;
/** 한 사람이 초대 보상을 받을 수 있는 최대 인원 (부계정 악용 방지) */
const MAX_REFERRALS = 100;

/** 내 추천 코드 (없으면 새로 만듦). refCodes/{code} → uid 로 중복을 막습니다. */
export const getReferralCode = onCall(async (req) => {
  const uid = requireUser(req);
  const userRef = db.collection("users").doc(uid);
  const existing = (await userRef.get()).get("refCode") as string | undefined;
  if (existing) return { code: existing };
  for (let attempt = 0; attempt < 5; attempt++) {
    const code = randomCode();
    const codeRef = db.collection("refCodes").doc(code);
    const made = await db.runTransaction(async (tx) => {
      const [u, c] = await Promise.all([tx.get(userRef), tx.get(codeRef)]);
      if (!u.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
      const already = u.get("refCode") as string | undefined;
      if (already) return already;
      if (c.exists) return null;
      tx.set(codeRef, { uid });
      tx.update(userRef, { refCode: code });
      return code;
    });
    if (made) return { code: made };
  }
  throw err("internal", "코드를 만들지 못했어요. 다시 시도해 주세요", "Could not create a code. Please try again");
});

/** 친구의 추천 코드 입력. 계정당 한 번, 초대한 사람과 초대받은 사람 둘 다 +30점. */
export const redeemReferral = onCall(async (req) => {
  const uid = requireUser(req);
  const code = normalizeCode((req.data as { code?: unknown } | null)?.code);
  if (!code) throw err("invalid-argument", "코드 형식이 맞지 않아요 (6자리)", "That code doesn't look right (6 characters)");
  const meRef = db.collection("users").doc(uid);
  const codeRef = db.collection("refCodes").doc(code);
  await db.runTransaction(async (tx) => {
    const [me, c] = await Promise.all([tx.get(meRef), tx.get(codeRef)]);
    if (!me.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    if (me.get("referredBy")) throw err("already-exists", "이미 추천 코드를 입력했어요", "You've already entered a referral code");
    if (!c.exists) throw err("not-found", "없는 추천 코드예요", "No such referral code");
    const inviter = c.get("uid") as string;
    if (inviter === uid) throw err("invalid-argument", "내 코드는 입력할 수 없어요", "You can't use your own code");
    const inviterRef = db.collection("users").doc(inviter);
    const inv = await tx.get(inviterRef);
    if (!inv.exists) throw err("not-found", "없는 추천 코드예요", "No such referral code");
    const count = (inv.get("referrals") as number | undefined) ?? 0;
    // 초대받은 사람: 항상 +30 (계정당 한 번) / 초대한 사람: 최대 MAX_REFERRALS명까지 +30
    tx.update(meRef, { referredBy: inviter, ...scoreInc(me, REFERRAL_POINTS) });
    if (count < MAX_REFERRALS) {
      tx.update(inviterRef, { ...scoreInc(inv, REFERRAL_POINTS), referrals: FieldValue.increment(1) });
    }
  });
  return { ok: true };
});

// ======================= 인앱 결제 =======================

const PACKAGE_NAME = "com.softrime.bubble";
/** 아이폰 앱 번들 ID (App Store). 안드로이드 패키지 이름과 같음 */
const APPLE_BUNDLE_ID = "com.softrime.bubble";
/** Play Console에 만든 소모성 상품 ID → 지급 점수 */
/** 결제로 받는 것은 "상점 포인트(coins)" — 상점 전용이라 점수·계급에는 들어가지 않음 */
// points_500은 판매 중단 (앱에서 뺌). 예전에 결제하고 아직 확인 안 된 영수증을 처리하려고 서버에는 남겨 둠
const PRODUCTS: Record<string, number> = { points_500: 500, points_1000: 1000, points_2000: 2000, points_3000: 3000, points_5000: 5000 };
/** 광고 제거 (한 번 사면 계속, 비소모성). 전면 광고만 안 나오고, 보고 싶을 때 보는 보상형 광고는 그대로 */
const REMOVE_ADS = "remove_ads";

/**
 * 영수증 한 건을 계정에 반영 (트랜잭션 안).
 * - 포인트 상품: 상점 포인트 지급. 가입 후 7일 안의 첫 포인트 구매면 2배 (스타터 혜택)
 * - 광고 제거: noAds = true
 * 돌려주는 값: 지급한 포인트 (광고 제거는 0)
 */
function grantPurchase(tx: Transaction, user: DocumentSnapshot, productId: string): number {
  if (productId === REMOVE_ADS) {
    tx.update(user.ref, { noAds: true });
    return 0;
  }
  const base = PRODUCTS[productId] ?? 0;
  // 첫 구매 2배: 가입 후 7일 안에 처음 사는 포인트만
  const first = firstBuyBonus(user.get("firstBuyDone"), user.get("createdAt"), Date.now());
  const points = first ? base * 2 : base;
  tx.update(user.ref, { coins: FieldValue.increment(points), firstBuyDone: true });
  return points;
}

const playAuth = new GoogleAuth({ scopes: ["https://www.googleapis.com/auth/androidpublisher"] });

function refundedErr(): HttpsError {
  return err("failed-precondition", "환불된 결제예요", "This purchase was refunded");
}

/** Google Play 영수증 조회 (purchaseState 0 완료, 1 취소·환불, 2 대기) */
async function playLookup(uid: string, productId: string, token: string): Promise<{ purchaseState?: number; consumptionState?: number; orderId?: string }> {
  const client = await playAuth.getClient();
  const url =
    `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${PACKAGE_NAME}` +
    `/purchases/products/${encodeURIComponent(productId)}/tokens/${encodeURIComponent(token)}`;
  try {
    return (await client.request({ url })).data as { purchaseState?: number; consumptionState?: number; orderId?: string };
  } catch (e) {
    logger.error("play verify failed", { uid, productId, e });
    throw err("failed-precondition", "결제를 확인하지 못했어요. 잠시 후 다시 시도해 주세요", "Couldn't verify the purchase. Please try again shortly");
  }
}

/**
 * 결제 영수증 확인 후 점수 지급.
 * Google Play Developer API로 영수증이 진짜이고 결제 완료 상태인지 확인하고,
 * purchases/{token} 기록으로 같은 영수증을 두 번 쓰지 못하게 합니다.
 * (Cloud Functions 서비스 계정을 Play Console 사용자로 초대해 두어야 합니다 — README 참고)
 */
export const verifyPurchase = onCall(async (req) => {
  const uid = requireUser(req);
  const data = (req.data ?? {}) as { productId?: unknown; token?: unknown };
  const productId = typeof data.productId === "string" ? data.productId : "";
  const token = typeof data.token === "string" ? data.token : "";
  const points = PRODUCTS[productId];
  if ((!points && productId !== REMOVE_ADS) || !token || token.length > 4096) throw err("invalid-argument", "잘못된 결제 정보예요", "Invalid purchase");

  const purchaseRef = db.collection("purchases").doc(purchaseDocId(token));
  const done = await purchaseRef.get();
  if (done.exists) {
    if (done.get("uid") !== uid) throw err("permission-denied", "다른 계정의 결제예요", "This purchase belongs to another account");
    if (done.get("revokedAt")) throw refundedErr();
    // 광고 제거는 앱을 다시 깔아도 다시 확인됨: 지금도 결제 완료 상태인지 Google에 다시 물어본 뒤 표시를 다시 켬
    if (productId === REMOVE_ADS) {
      const again = await playLookup(uid, productId, token);
      if (again.purchaseState === 1) {
        await revokePurchase(purchaseRef, "play-restore", "cancelled");
        throw refundedErr();
      }
      if (again.purchaseState === 0) await db.collection("users").doc(uid).update({ noAds: true });
    }
    return { granted: 0, already: true };
  }

  const info = await playLookup(uid, productId, token);
  // purchaseState 0 = 결제 완료 (1 취소, 2 대기)
  if (info.purchaseState !== 0) throw err("failed-precondition", "결제가 아직 완료되지 않았어요", "The payment isn't complete yet");

  const granted = await db.runTransaction(async (tx) => {
    const [again, user] = await Promise.all([tx.get(purchaseRef), tx.get(db.collection("users").doc(uid))]);
    if (again.exists) return 0;
    if (!user.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    const g = grantPurchase(tx, user, productId);
    tx.create(purchaseRef, { uid, productId, points: g, orderId: info.orderId ?? null, at: Date.now() });
    return g;
  });
  logger.info("purchase granted", { uid, productId, orderId: info.orderId, granted });
  return { granted };
});

/**
 * App Store 결제 확인 후 상점 포인트 지급 (아이폰).
 * 앱이 보낸 StoreKit 2 거래 JWS의 Apple 서명을 확인하고(apple.ts), 상품·앱·계정이 맞는지 본 뒤
 * purchases/apple_{transactionId} 기록으로 같은 거래를 두 번 쓰지 못하게 합니다.
 */
export const verifyApplePurchase = onCall(async (req) => {
  const uid = requireUser(req);
  const jws = (req.data as { jws?: unknown } | null)?.jws;
  if (typeof jws !== "string") throw err("invalid-argument", "잘못된 결제 정보예요", "Invalid purchase");
  const t = verifyAppleJws(jws);
  if (!t) throw err("permission-denied", "결제를 확인하지 못했어요", "Couldn't verify the purchase");
  const points = PRODUCTS[t.productId];
  if (t.bundleId !== APPLE_BUNDLE_ID || (!points && t.productId !== REMOVE_ADS)) throw err("invalid-argument", "잘못된 결제 정보예요", "Invalid purchase");
  const purchaseRef = db.collection("purchases").doc(`apple_${t.transactionId.replace(/[^0-9A-Za-z]/g, "")}`);
  if (t.revocationDate) {
    // 환불된 거래: 예전에 반영해 둔 것이 있으면 되돌림
    await revokePurchase(purchaseRef, "apple-verify", "revocationDate");
    throw refundedErr();
  }
  // 앱이 결제할 때 넣은 계정 표시와 같아야 함 (다른 계정의 영수증 재사용 방지)
  if (!t.appAccountToken || t.appAccountToken.toLowerCase() !== appAccountToken(uid)) {
    throw err("permission-denied", "다른 계정의 결제예요", "This purchase belongs to another account");
  }
  const granted = await db.runTransaction(async (tx) => {
    const userRef = db.collection("users").doc(uid);
    const [done, user] = await Promise.all([tx.get(purchaseRef), tx.get(userRef)]);
    if (!user.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    if (done.exists) {
      if (done.get("uid") !== uid) throw err("permission-denied", "다른 계정의 결제예요", "This purchase belongs to another account");
      if (done.get("revokedAt")) throw refundedErr();
      // 구매 복원: 광고 제거 표시만 다시 켬
      if (t.productId === REMOVE_ADS) tx.update(userRef, { noAds: true });
      return 0;
    }
    const g = grantPurchase(tx, user, t.productId);
    tx.create(purchaseRef, {
      uid, productId: t.productId, points: g, store: "apple", environment: t.environment ?? null,
      orderId: t.transactionId, at: Date.now(),
    });
    return g;
  });
  logger.info("apple purchase granted", { uid, productId: t.productId, transactionId: t.transactionId, env: t.environment, granted });
  return { granted };
});

// ======================= 원스토어 결제 =======================

/** 원스토어 개발자센터 > 앱 > 라이선스 관리의 Client ID (앱을 새로 등록하면 바뀜) */
const ONESTORE_CLIENT_ID = defineString("ONESTORE_CLIENT_ID", { default: "0001014175" });
/**
 * 같은 화면의 Client Secret. 저장소에는 넣지 않음:
 * GitHub 저장소 Secret ONESTORE_CLIENT_SECRET → "Deploy server"가 배포할 때 functions/.env.bubble-422ef 로 넣음.
 * 비어 있으면 서버는 그대로 배포되고, 원스토어 결제 확인만 실패함 (지급 안 함)
 */
const ONESTORE_CLIENT_SECRET = defineString("ONESTORE_CLIENT_SECRET", { default: "" });
/**
 * true면 상용 서버에서 못 찾은 영수증을 개발(샌드박스) 서버에서도 확인 (원스토어 "결제 테스트"용).
 * 테스트 결제는 돈이 안 나가므로 출시 뒤에는 false로 (functions/.env 의 ONESTORE_SANDBOX)
 */
const ONESTORE_SANDBOX = defineBoolean("ONESTORE_SANDBOX", { default: false });

/** 원스토어 접근 토큰 (서버별로 만료 1분 전까지 재사용) */
const oneStoreTokens = new Map<string, { token: string; until: number }>();

async function oneStoreAccessToken(host: string): Promise<string> {
  const cached = oneStoreTokens.get(host);
  if (cached && cached.until > Date.now()) return cached.token;
  const res = await fetch(oneStoreTokenUrl(host), {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8", "x-market-code": ONESTORE_MARKET },
    body: oneStoreTokenBody(ONESTORE_CLIENT_ID.value(), ONESTORE_CLIENT_SECRET.value()),
  });
  const body = (await res.json().catch(() => ({}))) as { access_token?: string; expires_in?: number };
  if (!res.ok || !body.access_token) throw new Error(`onestore token ${res.status} ${JSON.stringify(body).slice(0, 300)}`);
  const ttl = Math.max(60, Number(body.expires_in) || 3600) * 1000;
  oneStoreTokens.set(host, { token: body.access_token, until: Date.now() + ttl - 60_000 });
  return body.access_token;
}

/** 예전에 확인한 영수증을 그 서버(상용·샌드박스)에서 다시 조회 */
async function oneStoreRecheck(productId: string, token: string, environment: unknown): Promise<OneStorePurchase | null> {
  if (!ONESTORE_CLIENT_SECRET.value()) return null;
  return oneStoreLookup(environment === "sandbox" ? ONESTORE_SANDBOX_HOST : ONESTORE_HOST, productId, token);
}

/** 영수증 조회. 그 서버에 없으면 null */
async function oneStoreLookup(host: string, productId: string, token: string): Promise<OneStorePurchase | null> {
  const access = await oneStoreAccessToken(host);
  const res = await fetch(oneStorePurchaseUrl(host, ONESTORE_CLIENT_ID.value(), productId, token), {
    headers: { Authorization: `Bearer ${access}`, "x-market-code": ONESTORE_MARKET },
  });
  if (res.status === 401) oneStoreTokens.delete(host);
  const body = (await res.json().catch(() => null)) as OneStorePurchase | null;
  if (res.ok && body && typeof body.purchaseState === "number") return body;
  logger.warn("onestore lookup miss", { host, productId, status: res.status, body: JSON.stringify(body).slice(0, 300) });
  return null;
}

/**
 * 원스토어 결제 영수증 확인 후 상점 포인트 지급 (원스토어 빌드).
 * 원스토어 서버 API(V7)로 결제 완료인지 확인하고, purchases/onestore_{token} 기록으로 같은 영수증을 두 번 쓰지 못하게 함.
 * 소모(consume)·확인(acknowledge)은 지급 뒤 앱이 원스토어 SDK로 함.
 */
export const verifyOneStorePurchase = onCall(async (req) => {
  const uid = requireUser(req);
  const data = (req.data ?? {}) as { productId?: unknown; token?: unknown };
  const productId = typeof data.productId === "string" ? data.productId : "";
  const token = typeof data.token === "string" ? data.token : "";
  if ((!PRODUCTS[productId] && productId !== REMOVE_ADS) || !validOneStoreToken(token)) {
    throw err("invalid-argument", "잘못된 결제 정보예요", "Invalid purchase");
  }

  const purchaseRef = db.collection("purchases").doc(purchaseDocId(token, "onestore_"));
  const done = await purchaseRef.get();
  if (done.exists) {
    if (done.get("uid") !== uid) throw err("permission-denied", "다른 계정의 결제예요", "This purchase belongs to another account");
    if (done.get("revokedAt")) throw refundedErr();
    // 광고 제거 복원: 지금도 결제 완료인지 원스토어에 다시 물어본 뒤 표시를 다시 켬 (조회 실패면 예전처럼 켬)
    if (productId === REMOVE_ADS) {
      const again = await oneStoreRecheck(productId, token, done.get("environment")).catch(() => null);
      if (again && again.purchaseState === 1) {
        await revokePurchase(purchaseRef, "onestore-restore", "cancelled");
        throw refundedErr();
      }
      await db.collection("users").doc(uid).update({ noAds: true });
    }
    return { granted: 0, already: true };
  }

  if (!ONESTORE_CLIENT_SECRET.value()) {
    logger.error("ONESTORE_CLIENT_SECRET is not set");
    throw err("failed-precondition", "결제를 확인하지 못했어요. 잠시 후 다시 시도해 주세요", "Couldn't verify the purchase. Please try again shortly");
  }
  let info: OneStorePurchase | null = null;
  let environment = "production";
  try {
    info = await oneStoreLookup(ONESTORE_HOST, productId, token);
    if (!info && ONESTORE_SANDBOX.value()) {
      info = await oneStoreLookup(ONESTORE_SANDBOX_HOST, productId, token);
      environment = "sandbox";
    }
  } catch (e) {
    logger.error("onestore verify failed", { uid, productId, e: String(e) });
    throw err("failed-precondition", "결제를 확인하지 못했어요. 잠시 후 다시 시도해 주세요", "Couldn't verify the purchase. Please try again shortly");
  }
  if (!info) throw err("failed-precondition", "결제를 확인하지 못했어요. 잠시 후 다시 시도해 주세요", "Couldn't verify the purchase. Please try again shortly");
  if (!oneStorePaid(info)) throw err("failed-precondition", "결제가 완료되지 않았거나 취소된 결제예요", "The payment isn't complete or was cancelled");

  const granted = await db.runTransaction(async (tx) => {
    const [again, user] = await Promise.all([tx.get(purchaseRef), tx.get(db.collection("users").doc(uid))]);
    if (again.exists) return 0;
    if (!user.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    const g = grantPurchase(tx, user, productId);
    // token: 하루 한 번 환불 여부를 다시 조회할 때 씀 (문서 id는 글자를 바꿔 원래 토큰을 알 수 없음)
    tx.create(purchaseRef, { uid, productId, points: g, store: "onestore", environment, token, orderId: info.purchaseId ?? null, at: Date.now() });
    return g;
  });
  logger.info("onestore purchase granted", { uid, productId, purchaseId: info.purchaseId, environment, granted });
  return { granted };
});

// ======================= 💸 환불 반영 =======================

/**
 * 환불·취소된 결제를 계정에서 되돌림 (몇 번 불려도 한 번만).
 * - 광고 제거: noAds 끄기. 단, 같은 계정에 환불 안 된 광고 제거 영수증이 또 있으면(다른 스토어 등) 그대로
 * - 포인트 상품: 지급했던 포인트만큼 빼기. 이미 써서 모자라면 가진 만큼만(0 아래로 안 내려감)
 * 돌려주는 값: 로그용 결과
 */
async function revokePurchase(purchaseRef: DocumentReference, source: string, reason: unknown): Promise<string> {
  return db.runTransaction(async (tx) => {
    const p = await tx.get(purchaseRef);
    if (!p.exists) return "unknown";
    if (p.get("revokedAt")) return "already";
    const uid = String(p.get("uid") ?? "");
    const productId = String(p.get("productId") ?? "");
    const userRef = db.collection("users").doc(uid || "_");
    const others = productId === REMOVE_ADS && uid
      ? await tx.get(db.collection("purchases").where("uid", "==", uid).where("productId", "==", REMOVE_ADS))
      : null;
    const user = uid ? await tx.get(userRef) : null;
    let deduct = 0;
    let shortfall = 0;
    let noAdsOff = false;
    if (user?.exists) {
      if (productId === REMOVE_ADS) {
        noAdsOff = !(others?.docs ?? []).some((d) => d.id !== p.id && !d.get("revokedAt"));
        if (noAdsOff) tx.update(userRef, { noAds: false });
      } else {
        ({ deduct, shortfall } = refundDeduction(Number(p.get("points") ?? 0), Number(user.get("coins") ?? 0)));
        if (deduct > 0) tx.update(userRef, { coins: FieldValue.increment(-deduct) });
      }
    }
    tx.update(purchaseRef, {
      revokedAt: Date.now(), revokeSource: source, revokeReason: reason ?? null,
      deducted: deduct, shortfall, noAdsOff,
    });
    logger.info("purchase revoked", { uid, productId, source, reason, deduct, shortfall, noAdsOff, id: p.id });
    return productId === REMOVE_ADS ? `noAds ${noAdsOff ? "off" : "kept"}` : `-${deduct}`;
  });
}

/** 환불이 취소됨(App Store REFUND_REVERSED): 되돌렸던 것을 다시 줌 */
async function reinstatePurchase(purchaseRef: DocumentReference, source: string): Promise<string> {
  return db.runTransaction(async (tx) => {
    const p = await tx.get(purchaseRef);
    if (!p.exists || !p.get("revokedAt")) return "nothing";
    const userRef = db.collection("users").doc(String(p.get("uid") ?? "_"));
    const user = await tx.get(userRef);
    if (user.exists) {
      if (p.get("productId") === REMOVE_ADS) tx.update(userRef, { noAds: true });
      else if (Number(p.get("deducted") ?? 0) > 0) tx.update(userRef, { coins: FieldValue.increment(Number(p.get("deducted"))) });
    }
    tx.update(purchaseRef, {
      revokedAt: FieldValue.delete(), deducted: FieldValue.delete(), shortfall: FieldValue.delete(), noAdsOff: FieldValue.delete(),
      reinstatedAt: Date.now(), reinstateSource: source,
    });
    logger.info("purchase reinstated", { id: p.id, source });
    return "reinstated";
  });
}

/**
 * 💸 Google Play: 하루 한 번 최근 30일 동안 환불·취소된 결제(Voided Purchases API)를 가져와 되돌림.
 * 이미 되돌린 영수증은 건너뜀. 서비스 계정에 Play Console "재무 데이터 보기" 권한이 필요함 (README).
 */
export const syncPlayRefunds = onSchedule({ schedule: "17 4 * * *", timeZone: "Asia/Seoul" }, async () => {
  const client = await playAuth.getClient();
  let pageToken: string | undefined;
  let seen = 0;
  const results: Record<string, number> = {};
  for (let page = 0; page < 20; page++) {
    const body = (await client.request({ url: playVoidedUrl(PACKAGE_NAME, Date.now() - PLAY_VOIDED_WINDOW_MS + 60_000, pageToken) })).data as VoidedPage;
    for (const v of body.voidedPurchases ?? []) {
      if (!v.purchaseToken) continue;
      seen++;
      const r = await revokePurchase(db.collection("purchases").doc(purchaseDocId(v.purchaseToken)), "play-voided", v.voidedReason ?? null)
        .catch((e) => { logger.error("play refund failed", { orderId: v.orderId, e: String(e) }); return "error"; });
      results[r] = (results[r] ?? 0) + 1;
    }
    pageToken = body.tokenPagination?.nextPageToken;
    if (!pageToken) break;
  }
  logger.info("play refunds synced", { seen, results });
});

/**
 * 💸 App Store Server Notifications V2 받는 곳 (App Store Connect > 앱 > 앱 정보 > App Store 서버 알림에 이 함수 URL 등록).
 * Apple 서명을 확인한 뒤 REFUND·REVOKE면 되돌리고, REFUND_REVERSED면 다시 줌. 다른 알림은 무시.
 * 200이 아니면 Apple이 다시 보냄.
 */
export const appStoreNotifications = onRequest(async (req, res) => {
  if (req.method !== "POST") { res.status(405).send("POST only"); return; }
  const signed = (req.body as { signedPayload?: unknown } | undefined)?.signedPayload;
  const n = typeof signed === "string" ? verifyAppleNotification(signed) : null;
  if (!n) { res.status(400).send("bad signature"); return; }
  const action = appleNotificationAction(n.notificationType);
  if (!action || n.data?.bundleId !== APPLE_BUNDLE_ID || typeof n.data?.signedTransactionInfo !== "string") {
    res.status(200).send("ignored");
    return;
  }
  const t = verifyAppleJws(n.data.signedTransactionInfo);
  if (!t || t.bundleId !== APPLE_BUNDLE_ID) { res.status(400).send("bad transaction"); return; }
  const ref = db.collection("purchases").doc(`apple_${t.transactionId.replace(/[^0-9A-Za-z]/g, "")}`);
  try {
    const r = action === "revoke"
      ? await revokePurchase(ref, "apple-notification", n.subtype ?? n.notificationType)
      : await reinstatePurchase(ref, "apple-notification");
    logger.info("app store notification", { type: n.notificationType, subtype: n.subtype, transactionId: t.transactionId, env: n.data.environment, r });
    res.status(200).send(r);
  } catch (e) {
    logger.error("app store notification failed", { type: n.notificationType, transactionId: t.transactionId, e: String(e) });
    res.status(500).send("retry");
  }
});

/**
 * 💸 원스토어: 하루 한 번 최근 60일 결제를 다시 조회해 취소·환불(purchaseState 1)이면 되돌림.
 * 토큰을 저장해 둔 결제만 볼 수 있음 (환불 반영을 넣은 뒤의 결제).
 */
export const syncOneStoreRefunds = onSchedule({ schedule: "27 4 * * *", timeZone: "Asia/Seoul" }, async () => {
  if (!ONESTORE_CLIENT_SECRET.value()) { logger.warn("ONESTORE_CLIENT_SECRET is not set: skip onestore refunds"); return; }
  const cutoff = Date.now() - ONESTORE_RECHECK_MS;
  const snap = await db.collection("purchases").where("store", "==", "onestore").get();
  let checked = 0;
  let revoked = 0;
  for (const d of snap.docs) {
    const token = d.get("token");
    if (typeof token !== "string" || d.get("revokedAt") || Number(d.get("at") ?? 0) < cutoff) continue;
    checked++;
    try {
      const info = await oneStoreRecheck(String(d.get("productId")), token, d.get("environment"));
      if (info && info.purchaseState === 1) {
        await revokePurchase(d.ref, "onestore-recheck", "cancelled");
        revoked++;
      }
    } catch (e) {
      logger.warn("onestore recheck failed", { id: d.id, e: String(e) });
    }
  }
  logger.info("onestore refunds synced", { checked, revoked });
});

// ======================= 가입 / 관리자 / 동시 접속 =======================

/** 관리자 계정 (가입 시 일반 회원과 같은 1000점, 동시 접속자 수 보기) */
const ADMIN_EMAILS = ["softrime0@gmail.com"];
const ADMIN_START_SCORE = START_SCORE;
/** 탈퇴했다가 같은 구글 계정으로 다시 가입하면 시작 점수 */
const RETURNING_START_SCORE = 0;
/** 이 시간 안에 신호를 보낸 사용자를 "접속 중"으로 셈 */

function emailHash(email: string): string {
  return createHash("sha256").update(email.trim().toLowerCase()).digest("hex");
}

function isAdmin(req: CallableRequest): boolean {
  const email = req.auth?.token.email;
  return typeof email === "string" && req.auth?.token.email_verified === true &&
    ADMIN_EMAILS.includes(email.toLowerCase());
}

/**
 * 🛠 관리자: 닉네임(대소문자·띄어쓰기 무시, 닉네임 장부)이나 uid로 사용자 찾기. 빈 칸이면 나 자신.
 * 관리자 이메일(구글 로그인, 인증됨)만 쓸 수 있음.
 */
export const adminFindUser = onCall(async (req) => {
  const me = requireUser(req);
  if (!isAdmin(req)) throw err("permission-denied", "관리자만 쓸 수 있어요", "Admins only");
  const q = typeof (req.data as { query?: unknown } | null)?.query === "string" ? ((req.data as { query: string }).query).trim() : "";
  const users = db.collection("users");
  const docs: DocumentSnapshot[] = [];
  if (!q) {
    docs.push(await users.doc(me).get());
  } else {
    const byId = await users.doc(q).get().catch(() => null);
    if (byId?.exists) docs.push(byId);
    // 🪪 닉네임 장부로 찾기: 대소문자·띄어쓰기를 달리 쳐도 그 사람
    const owner = (await nameRef(q).get()).get("uid") as string | undefined;
    if (owner && !docs.some((x) => x.id === owner)) {
      const d = await users.doc(owner).get();
      if (d.exists) docs.push(d);
    }
    const byName = await users.where("name", "==", q).limit(10).get();
    for (const d of byName.docs) if (!docs.some((x) => x.id === d.id)) docs.push(d);
  }
  return {
    users: docs.filter((d) => d.exists).map((d) => ({
      uid: d.id,
      name: (d.get("name") as string | undefined) ?? "",
      score: (d.get("score") as number | undefined) ?? START_SCORE,
      coins: (d.get("coins") as number | undefined) ?? 0,
      potions: (d.get("potions") as number | undefined) ?? 0,
      banned: d.get("banned") === true,
    })),
  };
});

/**
 * 🛠 관리자: 점수 · 💰 상점 포인트 · 💖 물약 수정 (넣은 값으로 바꿈, 0 ~ 1000만).
 * 바꾼 기록은 adminLogs에 남김.
 */
export const adminSetPoints = onCall(async (req) => {
  const me = requireUser(req);
  if (!isAdmin(req)) throw err("permission-denied", "관리자만 쓸 수 있어요", "Admins only");
  const data = (req.data ?? {}) as { uid?: unknown; score?: unknown; coins?: unknown; potions?: unknown };
  const target = typeof data.uid === "string" && data.uid ? data.uid : me;
  const score = adminValue(data.score);
  const coins = adminValue(data.coins);
  const potions = adminValue(data.potions);
  if (score === null || coins === null || potions === null) {
    throw err("invalid-argument", "0 이상 1000만 이하 숫자만 넣을 수 있어요", "Only whole numbers from 0 to 10,000,000");
  }
  const change: Record<string, number> = {};
  if (score !== undefined) {
    change.score = score;
    change.scoreAt = Date.now();
  }
  if (coins !== undefined) change.coins = coins;
  if (potions !== undefined) change.potions = potions;
  if (Object.keys(change).length === 0) throw err("invalid-argument", "바꿀 값이 없어요", "Nothing to change");
  const ref = db.collection("users").doc(target);
  return db.runTransaction(async (tx) => {
    const u = await tx.get(ref);
    if (!u.exists) throw err("not-found", "없는 사용자예요", "No such user");
    const before = { score: u.get("score") ?? null, wallet: u.get("wallet") ?? null, coins: u.get("coins") ?? null, potions: u.get("potions") ?? null };
    // 계급 점수를 바꾼 만큼 쓸 수 있는 점수(wallet)도 같이 (0 밑으로는 안 내려감)
    if (change.score !== undefined) {
      change.wallet = Math.max(0, walletOf(u) + change.score - ((u.get("score") as number | undefined) ?? START_SCORE));
    }
    tx.update(ref, change);
    tx.set(db.collection("adminLogs").doc(), { by: me, uid: target, before, after: change, at: Date.now() });
    return { ok: true, uid: target, ...change };
  });
});

/**
 * 첫 로그인 때 프로필 만들기 (서버만 만들 수 있음).
 * 시작 점수: 보통 1000점 · 탈퇴 후 재가입 0점 · 관리자 1000점.
 * 돌려주는 kind로 앱이 가입 환영 팝업을 띄웁니다 (이미 있으면 null).
 */
export const ensureProfile = onCall(async (req) => {
  const uid = requireUser(req);
  const admin = isAdmin(req);
  const rawName = (req.data as { name?: unknown } | null)?.name;
  const trimmed = typeof rawName === "string" ? [...rawName.trim()].slice(0, 12).join("") : "";
  const name = trimmed && !isBadName(trimmed) ? trimmed : "Player";
  const country = cleanCountry((req.data as { country?: unknown } | null)?.country);
  const email = req.auth?.token.email;
  const deletedBefore = typeof email === "string"
    ? (await db.collection("deletedAccounts").doc(emailHash(email)).get()).exists
    : false;
  const ref = db.collection("users").doc(uid);
  return db.runTransaction(async (tx) => {
    const snap = await tx.get(ref);
    if (snap.exists) {
      denyBanned(snap);
      if (country && snap.get("country") !== country) tx.update(ref, { country });
      // 관리자는 처음 한 번 시작 점수(1000)까지 채워줌
      if (admin && !snap.get("adminSeeded")) {
        const score = (snap.get("score") as number | undefined) ?? START_SCORE;
        const add = Math.max(0, ADMIN_START_SCORE - score);
        tx.update(ref, { admin: true, adminSeeded: true, score: score + add, scoreAt: Date.now(), wallet: walletOf(snap) + add });
      }
      return { kind: null };
    }
    const kind = admin ? "admin" : deletedBefore ? "returning" : "new";
    const score = admin ? ADMIN_START_SCORE : deletedBefore ? RETURNING_START_SCORE : START_SCORE;
    // 🪪 같은 닉네임이 있으면 뒤에 숫자를 붙임 (민수 → 민수2)
    const free = await pickFreeName(tx, uid, name);
    claimName(tx, uid, free, null);
    tx.set(ref, {
      name: free, score, wallet: score, scoreAt: Date.now(), wins: 0, losses: 0, createdAt: Date.now(),
      ...(country ? { country } : {}),
      ...(admin ? { admin: true, adminSeeded: true } : {}),
    });
    return { kind, score };
  });
});

/** 동시 접속자 수 (관리자 전용). 앱은 presence/{uid}에 1분마다 신호를 남깁니다. */
export const onlineCount = onCall(async (req) => {
  requireUser(req);
  if (!isAdmin(req)) throw err("permission-denied", "관리자만 볼 수 있어요", "Admins only");
  const since = Date.now() - ONLINE_WINDOW_MS;
  const agg = await db.collection("presence").where("at", ">", since).count().get();
  return { online: agg.data().count };
});

/** 접속자 목록에서 각각 최대 이만큼 */
const ADMIN_ONLINE_LIMIT = 100;

/**
 * 🟢 관리자: 지금 접속 중인 사람(online) + 최근 24시간 안에 다녀간 사람(recent, 최근 순).
 * 로그인한 사람만 나옴 (로그인 전 튜토리얼만 하는 사람은 서버가 모름).
 */
export const adminOnline = onCall(async (req) => {
  requireUser(req);
  if (!isAdmin(req)) throw err("permission-denied", "관리자만 볼 수 있어요", "Admins only");
  const now = Date.now();
  const [signals, seen] = await Promise.all([
    db.collection("presence").where("at", ">", now - ONLINE_WINDOW_MS).orderBy("at", "desc").limit(ADMIN_ONLINE_LIMIT).get(),
    db.collection("users").where("seenAt", ">", now - 24 * 3600_000).orderBy("seenAt", "desc").limit(ADMIN_ONLINE_LIMIT).get(),
  ]);
  const ids = [...new Set([...signals.docs.map((d) => d.id), ...seen.docs.map((d) => d.id)])];
  if (ids.length === 0) return { online: [], recent: [] };
  const [us, ps] = await Promise.all([
    db.getAll(...ids.map((id) => db.collection("users").doc(id))),
    db.getAll(...ids.map((id) => db.collection("presence").doc(id))),
  ]);
  const cards = us.flatMap((u, i) => {
    if (!u.exists) return [];
    const at = ps[i].get("at");
    const savedAt = ps[i].updateTime?.toMillis();
    const online = isOnlineBySavedAt(at, savedAt, now);
    // 앱을 내려놓은 순간(at=0 저장)도 savedAt에 남으므로 그대로 마지막 접속 시각이 됨
    return [{ ...playerCard(u, at, now), online, seen: lastSeen(u.get("seenAt"), savedAt) }];
  }).sort((a, b) => (b.seen ?? 0) - (a.seen ?? 0));
  return { online: cards.filter((c) => c.online), recent: cards.filter((c) => !c.online) };
});

/**
 * ⏱ 시계 햄스터 적용/해제 (null이면 해제). 장착 캐릭터와 따로, 한 번에 1개만.
 * 적용해 두면 다음 랜덤 매칭 시작 때 1개 사용 (AI·친구 대전에는 안 씀).
 */
export const applyClock = onCall(async (req) => {
  const uid = requireUser(req);
  const clock = (req.data as { clock?: unknown } | null)?.clock ?? null;
  if (clock !== null && !isClock(clock)) throw err("invalid-argument", "없는 시계 햄스터예요", "No such Time Hamster");
  const ref = db.collection("users").doc(uid);
  await db.runTransaction(async (tx) => {
    const u = await tx.get(ref);
    if (clock !== null && ((u.get(`animals.${clock}`) as number | undefined) ?? 0) <= 0) {
      throw err("failed-precondition", "아직 없는 시계 햄스터예요", "You don't own this Time Hamster yet");
    }
    // 예전 방식으로 시계 햄스터를 장착해 둔 상태였으면 장착은 풀어 둠 (이제 적용 칸에서 관리)
    tx.update(ref, { clock, ...(isClock(u.get("equipped")) ? { equipped: null } : {}) });
  });
  return { ok: true };
});

/** ×3 부스터 켜기/끄기 (켜두면 다음 랜덤 매칭 시작 때 1개 사용, AI 대전에는 안 씀) */
export const setBoost = onCall(async (req) => {
  const uid = requireUser(req);
  const on = (req.data as { on?: unknown } | null)?.on === true;
  const ref = db.collection("users").doc(uid);
  await db.runTransaction(async (tx) => {
    const u = await tx.get(ref);
    if (on && ((u.get("boosts") as number | undefined) ?? 0) <= 0) {
      throw err("failed-precondition", "부스터가 없어요", "You have no boosters");
    }
    tx.update(ref, { boostOn: on });
  });
  return { ok: true };
});

/** 🫧 뽁뽁이 장착/해제 (장착해 두면 모든 대전에 1개 들고 감) */
export const setWrap = onCall(async (req) => {
  const uid = requireUser(req);
  const on = (req.data as { on?: unknown } | null)?.on === true;
  const ref = db.collection("users").doc(uid);
  await db.runTransaction(async (tx) => {
    const u = await tx.get(ref);
    if (on && ((u.get("wraps") as number | undefined) ?? 0) <= 0) {
      throw err("failed-precondition", "뽁뽁이가 없어요", "You have no Bubble Wrap");
    }
    tx.update(ref, { wrapOn: on });
  });
  return { ok: true };
});

// ======================= 랭킹 (내 주변 순위) =======================

/** 랭킹 TOP 100 밖일 때 보여줄 내 위아래 인원 (누적·주간 같음) */
const AROUND_ME = 2;

/**
 * 내 순위와 내 위아래 2명씩 (AROUND_ME). 순서는 점수 높은 순, 같은 점수면 그 점수에 먼저 도달한 사람이 위
 * (앱의 TOP 100 목록 orderBy("score", desc).orderBy("scoreAt")와 같은 순서).
 */
/** 다른 사람에게 보이는 캐릭터: 스킨(lookSkin) 또는 남아 있는 소모품 동물. 없으면 null(기본 고양이) */
function shownAnimal(d: DocumentSnapshot): string | null {
  const eq = d.get("equipped");
  const skin = lookSkin(eq, d.get("skins"), (d.get("score") as number | undefined) ?? START_SCORE);
  if (skin) return skin;
  return typeof eq === "string" && ANIMALS[eq] && ((d.get(`animals.${eq}`) as number | undefined) ?? 0) > 0 ? eq : null;
}

export const myRanking = onCall(async (req) => {
  const uid = requireUser(req);
  const users = db.collection("users");
  const me = await users.doc(uid).get();
  if (!me.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
  const myScore = (me.get("score") as number | undefined) ?? START_SCORE;
  const myAt = (me.get("scoreAt") as number | undefined) ?? 0;
  // 순서: 점수 높은 순 → 동점이면 그 점수에 먼저 도달한 사람(scoreAt 작은 쪽) → 그래도 같으면 문서 ID 순
  const [higher, tiedAhead, aboveSnap, belowSnap] = await Promise.all([
    users.where("score", ">", myScore).count().get(),
    users.where("score", "==", myScore).where("scoreAt", "<", myAt).count().get(),
    users.orderBy("score", "asc").orderBy("scoreAt", "desc").orderBy(FieldPath.documentId(), "desc").startAfter(myScore, myAt, uid).limit(AROUND_ME).get(),
    users.orderBy("score", "desc").orderBy("scoreAt", "asc").orderBy(FieldPath.documentId(), "asc").startAfter(myScore, myAt, uid).limit(AROUND_ME).get(),
  ]);
  const rank = higher.data().count + tiedAhead.data().count + 1;
  const row = (d: DocumentSnapshot, r: number) => ({
    uid: d.id, rank: r, name: (d.get("name") as string | undefined) ?? "Player",
    score: (d.get("score") as number | undefined) ?? START_SCORE, country: (d.get("country") as string | undefined) ?? null,
    wins: (d.get("wins") as number | undefined) ?? 0, losses: (d.get("losses") as number | undefined) ?? 0,
    look: shownAnimal(d),
    land: d.get("land") === true,
  });
  // ⛔ 이용 정지된 계정은 내 주변 목록에서 뺌 (순위 숫자는 그대로)
  const above = aboveSnap.docs.reverse().map((d, i, arr) => ({ d, r: rank - (arr.length - i) })).filter(({ d }) => d.get("banned") !== true).map(({ d, r }) => row(d, r));
  const below = belowSnap.docs.map((d, i) => ({ d, r: rank + i + 1 })).filter(({ d }) => d.get("banned") !== true).map(({ d, r }) => row(d, r));
  return { rank, rows: [...above, row(me, rank), ...below] };
});

// ======================= 친구 대전 (초대 링크) =======================

function requireRoomCode(data: unknown): string {
  const code = normalizeCode((data as { code?: unknown } | null)?.code);
  if (!code) throw err("invalid-argument", "대전 코드가 맞지 않아요", "Invalid battle code");
  return code;
}

/** 친구 대전방 만들기. 돌려준 코드를 링크로 친구에게 보냄 (10분 동안 유효). */
export const createFriendRoom = onCall(async (req) => {
  const uid = requireUser(req);
  const country = cleanCountry((req.data as { country?: unknown } | null)?.country);
  const me = await db.collection("users").doc(uid).get();
  if (!me.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
  denyBanned(me);
  return { code: await makeFriendRoom(uid, { hostCountry: country }) };
});

/** 친구 대전방을 새 코드로 만듦. [fields]는 방 문서에 더 넣을 값 (대전 요청이면 invitee·ttlMs 등) */
async function makeFriendRoom(uid: string, fields: Record<string, unknown>): Promise<string> {
  for (let attempt = 0; attempt < 5; attempt++) {
    const code = randomCode();
    const ref = db.collection("friendRooms").doc(code);
    const made = await db.runTransaction(async (tx) => {
      const r = await tx.get(ref);
      if (r.exists && Date.now() - ((r.get("createdAt") as number | undefined) ?? 0) < FRIEND_ROOM_TTL_MS) return false;
      const now = Date.now();
      tx.set(ref, { ...fields, host: uid, status: "waiting", gameId: null, createdAt: now, heartbeat: now });
      return true;
    });
    if (made) return code;
  }
  throw err("internal", "대전방을 만들지 못했어요. 다시 시도해 주세요", "Could not create a room. Please try again");
}

/** 방장이 몇 초마다 호출: 친구가 들어왔으면 gameId, 아니면 null. 만료되면 expired. */
export const pollFriendRoom = onCall(async (req) => {
  const uid = requireUser(req);
  const code = requireRoomCode(req.data);
  const ref = db.collection("friendRooms").doc(code);
  return db.runTransaction(async (tx) => {
    const r = await tx.get(ref);
    if (!r.exists || r.get("host") !== uid) return { gameId: null, expired: true };
    if (r.get("status") === "matched") {
      const gameId = r.get("gameId") as string;
      // 방장이 게임 번호를 받은 순간 = 게임에 들어옴. 방장 차례였으면 지금부터 시간을 잼
      const gameRef = db.collection("games").doc(gameId);
      const g = await tx.get(gameRef);
      const game = g.data() as Game | undefined;
      const hostSide = game ? sideOf(game, uid) : null;
      if (game && hostSide && game.status === "playing" && notEntered(game, hostSide)) {
        tx.update(gameRef, {
          [hostSide === "CAT" ? "catIn" : "hamIn"]: true,
          ...(game.turn === hostSide ? { turnStartedAt: Date.now() } : {}),
        });
      }
      return { gameId, expired: false };
    }
    // 대전 요청을 상대가 거절함
    if (r.get("status") === "declined") {
      tx.delete(ref);
      return { gameId: null, expired: true, declined: true };
    }
    const now = Date.now();
    if (now - ((r.get("createdAt") as number | undefined) ?? 0) >= roomTtl(r.data() ?? {})) {
      tx.delete(ref);
      return { gameId: null, expired: true };
    }
    tx.update(ref, { heartbeat: now });
    return { gameId: null, expired: false };
  });
});

/** 방장이 기다리기를 취소. */
export const cancelFriendRoom = onCall(async (req) => {
  const uid = requireUser(req);
  const code = requireRoomCode(req.data);
  const ref = db.collection("friendRooms").doc(code);
  await db.runTransaction(async (tx) => {
    const r = await tx.get(ref);
    if (r.exists && r.get("host") === uid && r.get("status") === "waiting") tx.delete(ref);
  });
  return { ok: true };
});

/**
 * 친구가 링크로 들어옴 → 바로 대전 시작.
 * 점수: 이기면 +30, 지면 -10. 같은 두 사람은 하루(한국 시간) 5판까지만 점수가 걸리고, 그 뒤는 친선전.
 * 동물·×3 부스터는 쓰지 않음 (턴 시간 20초). 부활물약은 랜덤 매칭처럼 가진 만큼 쓸 수 있음.
 */
export const joinFriendRoom = onCall(async (req) => {
  const uid = requireUser(req);
  const code = requireRoomCode(req.data);
  const myCountry = cleanCountry((req.data as { country?: unknown } | null)?.country);
  const roomRef = db.collection("friendRooms").doc(code);
  denyBanned(await db.collection("users").doc(uid).get());
  return db.runTransaction(async (tx) => {
    const now = Date.now();
    const room = await tx.get(roomRef);
    if (!room.exists) throw err("not-found", "대전방이 없거나 끝났어요", "This battle room is gone");
    const host = room.get("host") as string;
    if (host === uid) throw err("invalid-argument", "내가 만든 방이에요. 친구에게 링크를 보내 주세요", "That's your own room. Send the link to a friend");
    // 대전 요청 방은 요청받은 사람만 들어올 수 있음
    const invitee = room.get("invitee") as string | undefined;
    if (invitee && invitee !== uid) throw err("permission-denied", "다른 사람에게 보낸 대전 요청이에요", "This battle request was sent to someone else");
    if (room.get("status") === "matched") throw err("failed-precondition", "이미 다른 사람이 들어간 방이에요", "Someone already joined this room");
    if (!roomJoinable(room.data() ?? {}, now)) throw err("failed-precondition", "친구가 기다리기를 끝냈어요. 다시 초대해 달라고 해 주세요", "Your friend stopped waiting. Ask them to invite you again");
    const pairRef = db.collection("friendPairs").doc(`${pairKey(uid, host)}_${dayKey(now)}`);
    const [hostProfile, myProfile, pair] = await Promise.all([
      tx.get(db.collection("users").doc(host)),
      tx.get(db.collection("users").doc(uid)),
      tx.get(pairRef),
    ]);
    if (!myProfile.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    if (!hostProfile.exists) throw err("not-found", "대전방이 없거나 끝났어요", "This battle room is gone");
    const rated = isRated((pair.get("rated") as number | undefined) ?? 0);
    const hostCountry = cleanCountry(room.get("hostCountry"));
    const gameRef = db.collection("games").doc();
    const iAmCat = Math.random() < 0.5;
    const [cat, ham] = iAmCat ? [myProfile, hostProfile] : [hostProfile, myProfile];
    const catLook = lookSkin(cat.get("equipped"), cat.get("skins"), (cat.get("score") as number | undefined) ?? START_SCORE);
    const hamLook = lookSkin(ham.get("equipped"), ham.get("skins"), (ham.get("score") as number | undefined) ?? START_SCORE);
    const catFx = mergeFx(twinFxOf(cat, catLook), rated ? lootOf(cat) : []);
    const hamFx = mergeFx(twinFxOf(ham, hamLook), rated ? lootOf(ham) : []);
    tx.set(gameRef, {
      vsFriend: true,
      rated,
      catUid: cat.id,
      hamUid: ham.id,
      catName: cat.get("name") ?? "고양이",
      hamName: ham.get("name") ?? "햄스터",
      catScore: cat.get("score") ?? START_SCORE,
      hamScore: ham.get("score") ?? START_SCORE,
      cat: [1, 1],
      ham: [1, 1],
      catSplits: MAX_SPLITS,
      hamSplits: MAX_SPLITS,
      catRevives: revivesOf(cat, [catLook, ...catFx]),
      hamRevives: revivesOf(ham, [hamLook, ...hamFx]),
      catWraps: useWrap(tx, cat),
      hamWraps: useWrap(tx, ham),
      catCountry: iAmCat ? myCountry : hostCountry,
      hamCountry: iAmCat ? hostCountry : myCountry,
      catLand: cat.get("land") === true,
      hamLand: ham.get("land") === true,
      // 친구 대전: 동물(효과)은 안 쓰고, 무료 캐릭터(햄스터 옷)는 모습만 보여줌
      catSkin: catLook,
      hamSkin: hamLook,
      catFx,
      hamFx,
      catMorph: isMorph(cat),
      hamMorph: isMorph(ham),
      catMorphTo: morphTarget(cat),
      hamMorphTo: morphTarget(ham),
      catStreak: ribbons(cat),
      hamStreak: ribbons(ham),
      catBoost: false,
      hamBoost: false,
      catTurnMs: TURN_LIMIT_MS,
      hamTurnMs: TURN_LIMIT_MS,
      turn: "CAT",
      status: "playing",
      winner: null,
      reason: "",
      lastDesc: "",
      explodedSide: null,
      explodedIndex: -1,
      moveNo: 0,
      turnStartedAt: now,
      createdAt: now,
      // 들어온 사람(나)은 바로 시작, 방장은 다음 확인 신호 때 들어온 것으로 표시
      catIn: iAmCat,
      hamIn: !iAmCat,
    });
    if (rated) tx.set(pairRef, { rated: FieldValue.increment(1), at: now }, { merge: true });
    if (myCountry && myProfile.get("country") !== myCountry) tx.update(myProfile.ref, { country: myCountry });
    tx.update(roomRef, { status: "matched", gameId: gameRef.id, guest: uid });
    // 🕶️ 훔친 효과는 점수 걸린 친구 대전에서만 쓰고 지움 (점수 없는 친선전은 보상이 없어서 다음 판으로 남겨 둠)
    if (rated) {
      spyClear(tx, cat);
      spyClear(tx, ham);
    }
    return { gameId: gameRef.id, rated };
  });
});

// ======================= 👥 친구 · 최근 대전 · 대전 요청 =======================

function requireTarget(data: unknown, me: string): string {
  const t = (data as { uid?: unknown } | null)?.uid;
  if (!isUid(t)) throw err("invalid-argument", "잘못된 사용자예요", "Invalid player");
  if (t === me) throw err("invalid-argument", "나 자신이에요", "That's you");
  return t;
}

const socialRef = (uid: string) => db.collection("social").doc(uid);

/** 다른 사람에게 보이는 짧은 프로필 + 온라인 여부 + 마지막 접속 시각 */
function playerCard(u: DocumentSnapshot, presenceAt: unknown, now: number) {
  return {
    uid: u.id,
    name: (u.get("name") as string | undefined) ?? "Player",
    score: (u.get("score") as number | undefined) ?? START_SCORE,
    country: (u.get("country") as string | undefined) ?? null,
    look: shownAnimal(u),
    online: isOnline(presenceAt, now),
    seen: lastSeen(u.get("seenAt"), presenceAt),
  };
}

/**
 * 친구 목록(온라인 먼저) · 받은 친구 요청 · 보낸 요청 · 최근 대전 5판을 한 번에.
 * 앱은 로비에 있는 동안 몇십 초마다 불러서 온라인 표시를 새로 고침.
 */
export const getSocial = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const meRef = db.collection("users").doc(uid);
  const [s, me] = await Promise.all([socialRef(uid).get(), meRef.get()]);
  // 👥 앱이 켜져 있는 동안 이 함수가 계속 불리므로, 여기서 마지막 접속 시각을 남김 (친구 목록 "마지막 접속 · N일째 미접속")
  const seenNow = Date.now();
  const seenAt = me.get("seenAt");
  if (me.exists && !(typeof seenAt === "number" && seenNow - seenAt < SEEN_EVERY_MS)) {
    await meRef.update({ seenAt: seenNow }).catch(() => undefined);
  }
  const friends = cleanMap(s.get("friends"));
  const incoming = cleanMap(s.get("incoming"));
  const outgoing = cleanMap(s.get("outgoing"));
  const recent = cleanRecent(s.get("recent"));
  const today = dayKey(Date.now());
  const gave = cleanDays(s.get("gaveDay"));
  const got = cleanDays(s.get("gotDay"));
  const blocked = cleanMap(s.get("blocked"));
  for (const b of Object.keys(blocked)) delete incoming[b];
  const ids = [...new Set([...Object.keys(friends), ...Object.keys(incoming), ...recent.map((r) => r.uid), ...Object.keys(blocked)])].filter(isUid);
  const now = Date.now();
  const cards = new Map<string, ReturnType<typeof playerCard>>();
  if (ids.length > 0) {
    const [us, ps] = await Promise.all([
      db.getAll(...ids.map((id) => db.collection("users").doc(id))),
      db.getAll(...ids.map((id) => db.collection("presence").doc(id))),
    ]);
    us.forEach((u, i) => { if (u.exists) cards.set(u.id, playerCard(u, ps[i].get("at"), now)); });
  }
  const friendList = Object.keys(friends)
    .map((id) => { const c = cards.get(id); return c && { ...c, giftedToday: gave[id] === today, giftedMeToday: got[id] === today }; })
    .filter((c): c is ReturnType<typeof playerCard> & { giftedToday: boolean; giftedMeToday: boolean } => !!c)
    .sort((a, b) => Number(b.online) - Number(a.online) || a.name.localeCompare(b.name));
  const incomingList = Object.keys(incoming)
    .sort((a, b) => incoming[b] - incoming[a])
    .map((id) => cards.get(id))
    .filter((c): c is ReturnType<typeof playerCard> => c !== undefined);
  const recentList = recent.map((r) => {
    const c = cards.get(r.uid);
    return {
      gameId: r.gameId, uid: r.uid, won: r.won, at: r.at,
      name: c?.name ?? r.name, score: c?.score ?? null, country: c?.country ?? null, look: c?.look ?? null,
      online: c?.online ?? false, friend: r.uid in friends, requested: r.uid in outgoing, gone: c === undefined,
      blocked: r.uid in blocked,
    };
  });
  // 🚫 차단한 사람 목록 (차단 해제용). 탈퇴한 사람은 저장된 이름이 없어 "Player"
  const blockedList = Object.keys(blocked)
    .sort((a, b) => blocked[b] - blocked[a])
    .map((id) => ({ uid: id, name: cards.get(id)?.name ?? "Player", score: null, country: null, online: false }));
  const pending = cleanPendingGifts(s.get("pendingGifts"));
  const pendingGifts = Object.entries(pending)
    .sort(([, a], [, b]) => b.at - a.at)
    .map(([id, g]) => ({ uid: id, name: cards.get(id)?.name ?? g.name, points: g.points }));
  return { friends: friendList, incoming: incomingList, outgoing: Object.keys(outgoing), recent: recentList, blocked: blockedList, max: MAX_FRIENDS, giftPoints: GIFT_POINTS, pendingGifts };
});

/**
 * 🎁 친구가 준 선물 받기: 쌓여 있는 선물 점수를 모두 내 점수에 더하고 비움.
 * 돌려주는 값: 받은 점수 합계 · 준 친구 수
 */
export const claimGifts = onCall({ invoker: "public" }, async (req) => {
  if (isWarmup(req)) return { warm: true };
  const uid = requireUser(req);
  return db.runTransaction(async (tx) => {
    const userRef = db.collection("users").doc(uid);
    const [s, u] = await Promise.all([tx.get(socialRef(uid)), tx.get(userRef)]);
    const pending = cleanPendingGifts(s.get("pendingGifts"));
    const total = pendingTotal(pending);
    const count = Object.keys(pending).length;
    if (count === 0 || !u.exists) return { points: 0, count: 0 };
    tx.update(userRef, { ...scoreInc(u, total) });
    tx.set(socialRef(uid), { pendingGifts: FieldValue.delete() }, { merge: true });
    return { points: total, count };
  });
});

/**
 * 🎁 친구에게 점수 선물: 친구 한 명당 하루(한국 시간) 한 번, 친구에게 +3을 받을 선물로 쌓음 (친구가 받기를 누르면 점수에 들어감 · 내 점수는 그대로).
 * uid를 주면 그 친구만, all: true면 오늘 아직 안 준 친구 모두에게. 돌려주는 값: 선물한 친구 수
 */
export const giftFriend = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const all = (req.data as { all?: unknown } | null)?.all === true;
  const only = all ? undefined : requireTarget(req.data, uid);
  return db.runTransaction(async (tx) => {
    const [me, meUser] = await Promise.all([tx.get(socialRef(uid)), tx.get(db.collection("users").doc(uid))]);
    const today = dayKey(Date.now());
    const friends = cleanMap(me.get("friends"));
    if (only !== undefined && !(only in friends)) throw err("permission-denied", "친구에게만 선물할 수 있어요", "You can only gift friends");
    const targets = giftTargets(friends, cleanDays(me.get("gaveDay")), today, only).filter(isUid);
    if (targets.length === 0) {
      if (only !== undefined) throw err("failed-precondition", "오늘은 이미 선물했어요. 내일 다시 줄 수 있어요", "Already gifted today. Try again tomorrow");
      return { gifted: 0, points: GIFT_POINTS };
    }
    const users = await Promise.all(targets.map((t) => tx.get(db.collection("users").doc(t))));
    const alive = users.filter((u) => u.exists);
    // 바로 점수에 넣지 않고 받을 선물로 쌓아 둠 → 친구가 앱에서 '받기'를 눌러야 점수가 오름 (claimGifts)
    const myName = typeof meUser.get("name") === "string" ? meUser.get("name") as string : "Player";
    const now = Date.now();
    for (const u of alive) {
      tx.set(socialRef(u.id), {
        gotDay: { [uid]: today },
        pendingGifts: { [uid]: { name: myName, points: FieldValue.increment(GIFT_POINTS), at: now } },
      }, { merge: true });
    }
    tx.set(socialRef(uid), { gaveDay: Object.fromEntries(alive.map((u) => [u.id, today])) }, { merge: true });
    // 🎯 일일 미션 "친구 3명에게 선물하기" 진행도 (선물한 친구 수만큼)
    if (meUser.exists && alive.length > 0) {
      tx.set(meUser.ref, missionProgress(meUser.data() ?? {}, today, { play: 0, win: 0, random: 0, gift: alive.length }), { merge: true });
    }
    return { gifted: alive.length, points: GIFT_POINTS };
  });
});

/** 두 사람을 친구로 (요청 기록은 지움). 트랜잭션 안에서 읽기를 끝낸 뒤 호출 */
function makeFriends(tx: Transaction, a: string, b: string, now: number) {
  tx.set(socialRef(a), { friends: { [b]: now }, incoming: { [b]: FieldValue.delete() }, outgoing: { [b]: FieldValue.delete() } }, { merge: true });
  tx.set(socialRef(b), { friends: { [a]: now }, incoming: { [a]: FieldValue.delete() }, outgoing: { [a]: FieldValue.delete() } }, { merge: true });
}

function friendsFull(): HttpsError {
  return err("resource-exhausted", `친구는 ${MAX_FRIENDS}명까지 맺을 수 있어요`, `You can have up to ${MAX_FRIENDS} friends`);
}

/**
 * 친구 요청 보내기. 상대가 이미 나에게 요청을 보냈으면 바로 친구가 됨.
 * 돌려주는 status: "sent"(요청 보냄) / "friends"(친구가 됨)
 */
export const friendRequest = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const target = requireTarget(req.data, uid);
  return db.runTransaction(async (tx) => {
    const now = Date.now();
    const [me, them, themUser] = await Promise.all([tx.get(socialRef(uid)), tx.get(socialRef(target)), tx.get(db.collection("users").doc(target))]);
    if (!themUser.exists) throw err("not-found", "없는 사용자예요", "Player not found");
    if (target in cleanMap(me.get("blocked"))) throw unblockFirst();
    // 상대가 나를 차단했으면 알리지 않고 보낸 것처럼만 (요청은 전달되지 않음)
    if (uid in cleanMap(them.get("blocked"))) return { status: "sent" };
    const myFriends = cleanMap(me.get("friends"));
    const theirFriends = cleanMap(them.get("friends"));
    if (target in myFriends) return { status: "friends" };
    const full = Object.keys(myFriends).length >= MAX_FRIENDS;
    const theyFull = Object.keys(theirFriends).length >= MAX_FRIENDS;
    // 상대가 먼저 요청했으면 수락으로 처리
    if (target in cleanMap(me.get("incoming"))) {
      if (full || theyFull) throw full ? friendsFull() : err("resource-exhausted", "상대의 친구 목록이 가득 찼어요", "Their friend list is full");
      makeFriends(tx, uid, target, now);
      return { status: "friends" };
    }
    if (full) throw friendsFull();
    if (theyFull) throw err("resource-exhausted", "상대의 친구 목록이 가득 찼어요", "Their friend list is full");
    const theirIncoming = cleanMap(them.get("incoming"));
    const dropped = Object.fromEntries(incomingOverflow(theirIncoming, uid).map((k) => [k, FieldValue.delete()]));
    tx.set(socialRef(uid), { outgoing: { [target]: now } }, { merge: true });
    tx.set(socialRef(target), { incoming: { ...dropped, [uid]: now } }, { merge: true });
    return { status: "sent" };
  });
});

/** 받은 친구 요청에 답하기 (accept: true면 친구 맺기, false면 거절) */
export const friendRespond = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const from = requireTarget(req.data, uid);
  const accept = (req.data as { accept?: unknown }).accept === true;
  return db.runTransaction(async (tx) => {
    const [me, them, themUser] = await Promise.all([tx.get(socialRef(uid)), tx.get(socialRef(from)), tx.get(db.collection("users").doc(from))]);
    const myFriends = cleanMap(me.get("friends"));
    if (from in myFriends) return { status: "friends" };
    if (!(from in cleanMap(me.get("incoming")))) throw err("not-found", "친구 요청이 없어요", "No friend request");
    if (!accept || !themUser.exists) {
      tx.set(socialRef(uid), { incoming: { [from]: FieldValue.delete() } }, { merge: true });
      tx.set(socialRef(from), { outgoing: { [uid]: FieldValue.delete() } }, { merge: true });
      return { status: "declined" };
    }
    if (Object.keys(myFriends).length >= MAX_FRIENDS) throw friendsFull();
    if (Object.keys(cleanMap(them.get("friends"))).length >= MAX_FRIENDS) throw err("resource-exhausted", "상대의 친구 목록이 가득 찼어요", "Their friend list is full");
    makeFriends(tx, uid, from, Date.now());
    return { status: "friends" };
  });
});

/** 친구 끊기 (보낸 요청 취소도 이걸로) */
export const removeFriend = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const other = requireTarget(req.data, uid);
  const batch = db.batch();
  batch.set(socialRef(uid), { friends: { [other]: FieldValue.delete() }, outgoing: { [other]: FieldValue.delete() } }, { merge: true });
  batch.set(socialRef(other), { friends: { [uid]: FieldValue.delete() }, incoming: { [uid]: FieldValue.delete() } }, { merge: true });
  await batch.commit();
  return { ok: true };
});

/** 닉네임으로 사람 찾기 (정확히 같은 닉네임, 최대 10명) → 친구 요청용 */
export const findPlayer = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const name = cleanName((req.data as { name?: unknown } | null)?.name);
  if (!name) throw err("invalid-argument", "닉네임을 입력해 주세요", "Please enter a nickname");
  const [found, mine] = await Promise.all([
    db.collection("users").where("name", "==", name).limit(11).get(),
    socialRef(uid).get(),
  ]);
  const docs = found.docs.filter((d) => d.id !== uid).slice(0, 10);
  const ps = docs.length > 0 ? await db.getAll(...docs.map((d) => db.collection("presence").doc(d.id))) : [];
  const friends = cleanMap(mine.get("friends"));
  const outgoing = cleanMap(mine.get("outgoing"));
  const now = Date.now();
  return {
    players: docs.map((d, i) => ({ ...playerCard(d, ps[i].get("at"), now), friend: d.id in friends, requested: d.id in outgoing })),
  };
});

/**
 * ⚔️ 대전 요청: 친구나 최근 5판 상대가 온라인이면 1:1 대전을 신청.
 * 친구 대전방(friendRooms)을 invitee가 적힌 채로 만들고, 상대 앱은 그 방을 실시간으로 보고 있다가 수락 팝업을 띄움.
 * 수락하면 joinFriendRoom으로 들어옴 (점수 규칙은 친구 대전과 같음). 요청은 60초 동안 유효.
 */
export const challengePlayer = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const target = requireTarget(req.data, uid);
  const country = cleanCountry((req.data as { country?: unknown } | null)?.country);
  const [me, mine, them, presence, theirs] = await Promise.all([
    db.collection("users").doc(uid).get(),
    socialRef(uid).get(),
    db.collection("users").doc(target).get(),
    db.collection("presence").doc(target).get(),
    socialRef(target).get(),
  ]);
  if (!me.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
  denyBanned(me);
  if (!them.exists) throw err("not-found", "없는 사용자예요", "Player not found");
  if (target in cleanMap(mine.get("blocked"))) throw unblockFirst();
  if (uid in cleanMap(theirs.get("blocked"))) throw err("failed-precondition", "지금은 이 상대에게 대전을 신청할 수 없어요", "You can't challenge this player right now");
  if (!canChallenge(cleanMap(mine.get("friends")), cleanRecent(mine.get("recent")), target)) {
    throw err("permission-denied", "친구나 최근에 대전한 사람에게만 대전을 신청할 수 있어요", "You can only challenge friends or recent opponents");
  }
  if (!isOnline(presence.get("at"), Date.now())) throw err("failed-precondition", "상대가 지금 오프라인이에요", "That player is offline right now");
  const code = await makeFriendRoom(uid, {
    hostCountry: country,
    hostName: (me.get("name") as string | undefined) ?? "Player",
    hostScore: (me.get("score") as number | undefined) ?? START_SCORE,
    invitee: target,
    ttlMs: CHALLENGE_TTL_MS,
  });
  return { code, ttlMs: CHALLENGE_TTL_MS };
});

/** 받은 대전 요청 거절 (요청한 사람 화면에 "거절했어요"가 뜸) */
export const declineChallenge = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const code = requireRoomCode(req.data);
  const ref = db.collection("friendRooms").doc(code);
  await db.runTransaction(async (tx) => {
    const r = await tx.get(ref);
    if (r.exists && r.get("invitee") === uid && r.get("status") === "waiting") tx.update(ref, { status: "declined" });
  });
  return { ok: true };
});

function unblockFirst(): HttpsError {
  return err("failed-precondition", "차단한 사람이에요. 친구 창에서 차단을 먼저 풀어 주세요", "You blocked this player. Unblock them in Friends first");
}

/**
 * 🚫 차단: 친구·친구 요청을 양쪽에서 지우고, 서로 친구 요청·대전 요청을 막고, 랜덤 매칭에서 만나지 않게 함.
 * 앱은 랭킹·최근 대전에서 차단한 사람의 닉네임을 가림.
 */
export const blockPlayer = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const target = requireTarget(req.data, uid);
  await db.runTransaction(async (tx) => {
    const me = await tx.get(socialRef(uid));
    const now = Date.now();
    const dropped = Object.fromEntries(blockedOverflow(cleanMap(me.get("blocked")), target).map((k) => [k, FieldValue.delete()]));
    tx.set(socialRef(uid), {
      blocked: { ...dropped, [target]: now },
      friends: { [target]: FieldValue.delete() }, incoming: { [target]: FieldValue.delete() }, outgoing: { [target]: FieldValue.delete() },
    }, { merge: true });
    tx.set(socialRef(target), {
      friends: { [uid]: FieldValue.delete() }, incoming: { [uid]: FieldValue.delete() }, outgoing: { [uid]: FieldValue.delete() },
    }, { merge: true });
  });
  return { ok: true };
});

/** 차단 해제 */
export const unblockPlayer = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const target = requireTarget(req.data, uid);
  await socialRef(uid).set({ blocked: { [target]: FieldValue.delete() } }, { merge: true });
  return { ok: true };
});

/**
 * 🚩 신고: reports/{신고자_대상} 에 남김 (같은 사람을 다시 신고하면 사유·시각만 갱신).
 * 운영자가 Firestore 콘솔에서 확인하고, 부적절한 닉네임은 관리자 창에서 바꾸거나 계정을 정지함.
 */
export const reportPlayer = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const target = requireTarget(req.data, uid);
  const d = req.data as { reason?: unknown; gameId?: unknown } | null;
  const reason = cleanReason(d?.reason);
  if (!reason) throw err("invalid-argument", "신고 사유를 골라 주세요", "Please choose a reason");
  const them = await db.collection("users").doc(target).get();
  if (!them.exists) throw err("not-found", "없는 사용자예요", "Player not found");
  const gameId = typeof d?.gameId === "string" && /^[A-Za-z0-9]{1,64}$/.test(d.gameId) ? d.gameId : null;
  const reportRef = db.collection("reports").doc(`${uid}_${target}`);
  const before = await reportRef.get();
  await reportRef.set({
    reporter: uid,
    target,
    targetName: (them.get("name") as string | undefined) ?? "Player",
    reason,
    gameId,
    at: Date.now(),
    status: "open",
  });
  logger.info("player reported", { reporter: uid, target, reason });
  // 🔔 새 신고(또는 처리했던 신고가 다시 열림)면 관리자 폰으로 알림. 실패해도 신고는 그대로
  if (!before.exists || before.get("status") !== "open") {
    const name = (them.get("name") as string | undefined) ?? "Player";
    await notifyAdmins("🚩 새 신고", `${name} · ${REASON_KO[reason] ?? reason}`).catch((e) => logger.warn("admin push failed", { e: String(e) }));
  }
  return { ok: true };
});

const REASON_KO: Record<string, string> = { name: "닉네임", cheat: "부정행위", abuse: "비매너", other: "기타" };

/** 관리자 계정(users.admin) 폰으로 푸시. 알림을 켜 둔 관리자만 */
async function notifyAdmins(title: string, body: string) {
  const admins = await db.collection("users").where("admin", "==", true).limit(5).get();
  const tokens = await Promise.all(admins.docs.map((a) => db.collection("pushTokens").doc(a.id).get()));
  await Promise.all(tokens.filter((t) => t.exists && t.get("on") === true && typeof t.get("token") === "string").map((t) =>
    getMessaging().send({ token: t.get("token") as string, notification: { title, body }, data: { kind: "report" } })));
}

// ======================= 🛠 관리자: 신고 처리 · 닉네임 변경 · 이용 정지 =======================

function requireAdmin(req: CallableRequest): string {
  const me = requireUser(req);
  if (!isAdmin(req)) throw err("permission-denied", "관리자만 쓸 수 있어요", "Admins only");
  return me;
}

/** 🚩 처리 안 된 신고를 대상별로 (최근 500건 안에서). 대상의 지금 닉네임·점수·정지 여부·로그인 이메일도 함께 */
export const adminReports = onCall(async (req) => {
  requireAdmin(req);
  const snap = await db.collection("reports").orderBy("at", "desc").limit(500).get();
  const groups = groupReports(snap.docs.map((d) => ({
    reporter: (d.get("reporter") as string | undefined) ?? "",
    target: (d.get("target") as string | undefined) ?? "",
    targetName: (d.get("targetName") as string | undefined) ?? "Player",
    reason: (d.get("reason") as string | undefined) ?? "other",
    gameId: (d.get("gameId") as string | null | undefined) ?? null,
    at: (d.get("at") as number | undefined) ?? 0,
    status: (d.get("status") as string | undefined) ?? "open",
  } satisfies ReportDoc))).slice(0, 50);
  if (groups.length === 0) return { reports: [] };
  const users = await db.getAll(...groups.map((g) => db.collection("users").doc(g.target)));
  const emails = await Promise.all(groups.map((g) => getAuth().getUser(g.target).then((u) => u.email ?? null).catch(() => null)));
  return {
    reports: groups.map((g, i) => ({
      ...g,
      exists: users[i].exists,
      name: (users[i].get("name") as string | undefined) ?? g.targetName,
      score: (users[i].get("score") as number | undefined) ?? null,
      banned: users[i].get("banned") === true,
      email: emails[i],
    })),
  };
});

/**
 * 📊 관리자: 판매 통계.
 * - items: 상점에서 💰/점수로 산 것 (salesDaily, 배포한 날부터) · 오늘 / 7일 / 30일 / 전체
 * - paid: 현금 결제 (purchases, 처음부터) · 상품별 건수와 환불 건수, 스토어별 건수
 * - owners: 지금 가진 사람 수 (한 번 사면 계속인 🚩 땅 · 유료 스킨). 기록 전 판매까지 들어감 (탈퇴한 사람은 빠짐)
 */
export const adminSales = onCall(async (req) => {
  requireAdmin(req);
  const today = dayKey(Date.now());
  const [salesSnap, paidSnap, landCount, skinCounts] = await Promise.all([
    db.collection("salesDaily").get(),
    db.collection("purchases").select("productId", "at", "revokedAt").get(),
    db.collection("users").where("land", "==", true).count().get(),
    Promise.all(Object.keys(COSMETIC_SKINS).map(async (id) =>
      [id, (await db.collection("users").where("skins", "array-contains", id).count().get()).data().count] as const)),
  ]);
  const items = sumSales(salesSnap.docs.map((d) => ({ id: d.id, items: d.get("items") })), today);
  const paid = sumPaid(paidSnap.docs.map((d): PurchaseRow => ({
    id: d.id, productId: d.get("productId"), at: d.get("at"), revokedAt: d.get("revokedAt"),
  })), today);
  const since = salesSnap.docs.map((d) => d.id).sort()[0] ?? null;
  // 최근 30일 날짜별 상점 판매 건수 (그래프·흐름 보기용)
  const byDay = new Map(salesSnap.docs.map((d) => [d.id, d.get("items")]));
  const days = daysBack(today, 30).map((day) => {
    const its = byDay.get(day) as Record<string, { orders?: unknown; coins?: unknown; score?: unknown }> | undefined;
    let orders = 0, coins = 0, score = 0;
    for (const v of Object.values(its ?? {})) {
      orders += typeof v?.orders === "number" ? v.orders : 0;
      coins += typeof v?.coins === "number" ? v.coins : 0;
      score += typeof v?.score === "number" ? v.score : 0;
    }
    return { day, orders, coins, score };
  });
  const paidOut: Record<string, Record<string, PaidStat>> = {};
  for (const p of PERIODS) paidOut[p] = paid.periods[p];
  return {
    today, since, items, paid: paidOut, stores: paid.stores, days,
    owners: { LAND: landCount.data().count, ...Object.fromEntries(skinCounts) },
  };
});

/** 대상에 대한 열린 신고를 모두 처리 완료로 (dismissed: 문제없음 · renamed · banned) */
async function resolveReports(target: string, resolution: string, by: string): Promise<number> {
  const open = await db.collection("reports").where("target", "==", target).where("status", "==", "open").get();
  const batch = db.batch();
  for (const d of open.docs) batch.update(d.ref, { status: resolution, resolvedAt: Date.now(), resolvedBy: by });
  if (!open.empty) await batch.commit();
  return open.size;
}

/** 🚩 신고 처리 완료 표시 (문제없음 등) */
export const adminResolveReports = onCall(async (req) => {
  const me = requireAdmin(req);
  const data = (req.data ?? {}) as { uid?: unknown; resolution?: unknown };
  if (!isUid(data.uid)) throw err("invalid-argument", "대상이 없어요", "No target");
  const resolution = cleanResolution(data.resolution) ?? "dismissed";
  const n = await resolveReports(data.uid, resolution, me);
  await db.collection("adminLogs").doc().set({ by: me, uid: data.uid, action: "resolve", resolution, count: n, at: Date.now() });
  return { ok: true, resolved: n };
});

/** ✏️ 닉네임 강제 변경. 이름을 안 주면 Player#### (금칙어는 관리자도 못 씀) */
export const adminRename = onCall(async (req) => {
  const me = requireAdmin(req);
  const data = (req.data ?? {}) as { uid?: unknown; name?: unknown };
  if (!isUid(data.uid)) throw err("invalid-argument", "대상이 없어요", "No target");
  const given = cleanName(data.name);
  const target = data.uid;
  if (given && isBadName(given)) throw err("invalid-argument", "쓸 수 없는 닉네임이에요", "That nickname isn't allowed");
  const ref = db.collection("users").doc(target);
  const { u, name } = await db.runTransaction(async (tx) => {
    const u = await tx.get(ref);
    if (!u.exists) throw err("not-found", "없는 사용자예요", "No such user");
    const oldName = (u.get("name") as string | undefined) ?? "";
    const oldSnap = await tx.get(nameRef(oldName || " "));
    let name: string;
    if (given) {
      // 🪪 정한 닉네임이 다른 사람 것이면 막음
      const taken = await tx.get(nameRef(given));
      if (taken.exists && taken.get("uid") !== target) throw NAME_TAKEN();
      name = given;
    } else {
      // 빈 칸이면 Player1234 같은 비어 있는 이름
      name = await pickFreeName(tx, target, placeholderName(Math.random()));
    }
    claimName(tx, target, name, oldName ? { name: oldName, snap: oldSnap } : null);
    tx.update(ref, { name });
    return { u, name };
  });
  // 이번 주 주간 랭킹에 보이는 이름도 바로 바꿈 (없으면 그냥 넘어감)
  await weeklyRowRef(weekKey(Date.now()), data.uid).update({ name }).catch(() => undefined);
  const resolved = await resolveReports(data.uid, "renamed", me);
  await db.collection("adminLogs").doc().set({ by: me, uid: data.uid, action: "rename", before: u.get("name") ?? null, after: name, at: Date.now() });
  return { ok: true, name, resolved };
});

/**
 * ⛔ 이용 정지 / 해제.
 * 정지: 프로필에 banned 표시(대전·친구 대전·가입 확인을 바로 막음) + 로그인 계정 사용 중지 + 로그인 토큰 무효화
 *       + 대기열에서 빼고 이번 주 주간 랭킹에서 지움 + 열린 신고는 처리 완료. 같은 구글 계정으로 다시 가입도 못 함.
 * 해제: 표시를 지우고 로그인 계정을 다시 켬 (주간 점수는 돌아오지 않음).
 */
export const adminBan = onCall(async (req) => {
  const me = requireAdmin(req);
  const data = (req.data ?? {}) as { uid?: unknown; ban?: unknown; note?: unknown };
  if (!isUid(data.uid)) throw err("invalid-argument", "대상이 없어요", "No target");
  if (data.uid === me) throw err("invalid-argument", "나 자신은 정지할 수 없어요", "You can't suspend yourself");
  const ban = data.ban !== false;
  const note = typeof data.note === "string" ? data.note.slice(0, 200) : null;
  const ref = db.collection("users").doc(data.uid);
  const u = await ref.get();
  if (!u.exists) throw err("not-found", "없는 사용자예요", "No such user");
  if (u.get("admin") === true) throw err("permission-denied", "관리자 계정은 정지할 수 없어요", "Admin accounts can't be suspended");
  if (ban) {
    await ref.update({ banned: true, bannedAt: Date.now(), bannedBy: me, ...(note ? { bannedNote: note } : {}) });
    await getAuth().updateUser(data.uid, { disabled: true }).catch((e) => logger.warn("disable failed", { e: String(e) }));
    await getAuth().revokeRefreshTokens(data.uid).catch(() => undefined);
    await db.collection("queue").doc(data.uid).delete().catch(() => undefined);
    await weeklyRowRef(weekKey(Date.now()), data.uid).delete().catch(() => undefined);
  } else {
    await ref.update({ banned: FieldValue.delete(), bannedAt: FieldValue.delete(), bannedBy: FieldValue.delete(), bannedNote: FieldValue.delete() });
    await getAuth().updateUser(data.uid, { disabled: false }).catch((e) => logger.warn("enable failed", { e: String(e) }));
  }
  const resolved = ban ? await resolveReports(data.uid, "banned", me) : 0;
  await db.collection("adminLogs").doc().set({ by: me, uid: data.uid, action: ban ? "ban" : "unban", note, at: Date.now() });
  logger.info(ban ? "user banned" : "user unbanned", { by: me, uid: data.uid });
  return { ok: true, banned: ban, resolved };
});

/**
 * ✏️ 닉네임 바꾸기: 처음 한 번은 무료, 그다음부터는 닉네임 변경권 1장 사용.
 * (예전에는 앱이 직접 바꿨지만 이제 서버만 바꿈 — firestore.rules에서 막음)
 */
export const rename = onCall(async (req) => {
  const uid = requireUser(req);
  const name = cleanName((req.data as { name?: unknown } | null)?.name);
  if (!name) throw err("invalid-argument", "닉네임을 입력해 주세요", "Please enter a nickname");
  if (isBadName(name)) throw err("invalid-argument", "사용할 수 없는 단어가 들어 있어요. 다른 닉네임을 써 주세요", "That nickname isn't allowed. Please choose another");
  const ref = db.collection("users").doc(uid);
  const result = await db.runTransaction(async (tx) => {
    const u = await tx.get(ref);
    if (!u.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    if (u.get("name") === name) return { used: "same" };
    // 🪪 다른 사람이 쓰는 닉네임이면 막음 (변경권은 안 씀). 대소문자·띄어쓰기만 다른 것도 같은 닉네임
    const oldName = (u.get("name") as string | undefined) ?? "";
    const [taken, oldSnap] = await tx.getAll(nameRef(name), nameRef(oldName || " "));
    if (taken.exists && taken.get("uid") !== uid) throw NAME_TAKEN();
    const cost = renameCost(u.get("freeRenameUsed"), u.get("renameTickets"));
    if (cost === "none") throw err("failed-precondition", "닉네임 변경권이 필요해요 (상점)", "You need a rename ticket (shop)");
    claimName(tx, uid, name, oldName ? { name: oldName, snap: oldSnap } : null);
    tx.update(ref, {
      name,
      ...(cost === "free" ? { freeRenameUsed: true } : { renameTickets: FieldValue.increment(-1) }),
    });
    return { used: cost };
  });
  // 📅 이번 주 주간 랭킹 줄에는 이름이 따로 저장돼 있어서 같이 바꿈 (이번 주 기록이 없으면 줄이 없으니 그냥 넘어감)
  await weeklyRowRef(weekKey(Date.now()), uid).update({ name }).catch(() => undefined);
  return result;
});

// ======================= 출석 · 일일 미션 · 주간 랭킹 보상 =======================

/** 오늘 출석 보상 받기 (한국 시간 하루 한 번). 7일 주기, 7일째는 💖 부활물약도 */
// 첫 배포 때 공개 호출 권한 설정이 실패했던 함수: 배포할 때마다 권한을 확실히 다시 설정하도록 명시
export const claimDaily = onCall({ invoker: "public" }, async (req) => {
  if (isWarmup(req)) return { warm: true };
  const uid = requireUser(req);
  const ref = db.collection("users").doc(uid);
  return db.runTransaction(async (tx) => {
    const u = await tx.get(ref);
    if (!u.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    const today = dayKey(Date.now());
    const day = nextStreak(u.get("checkinDay"), u.get("checkinStreak"), today);
    if (day === null) throw err("already-exists", "오늘은 이미 출석했어요", "You've already checked in today");
    const coins = CHECKIN_COINS[day - 1];
    const potion = day === CHECKIN_POTION_DAY;
    // 🐼 출석 판다를 장착하고 있으면 💰 +5
    const panda = pandaEquipped(u.get("equipped"), u.get("skins"), u.get("twinPick")) ? PANDA_CHECKIN_BONUS : 0;
    // 🧧 신년 햄스터를 장착하고 있으면 세뱃돈 💰 20~100
    const sebae = skinEquipped(NEW_YEAR_SKIN, u.get("equipped"), u.get("skins"), u.get("twinPick")) ? newYearCoins(Math.random()) : 0;
    // 🌾 땅이 있으면 수확 💰
    const harvest = landHarvest(u.get("land"));
    tx.update(ref, {
      checkinDay: today, checkinStreak: day, coins: FieldValue.increment(coins + panda + harvest + sebae),
      ...(potion ? { potions: FieldValue.increment(1) } : {}),
    });
    return { day, coins, potion, panda, harvest, sebae };
  });
});

/** 일일 미션 보상 받기 */
// 첫 배포 때 공개 호출 권한 설정이 실패했던 함수: 배포할 때마다 권한을 확실히 다시 설정하도록 명시
export const claimMission = onCall({ invoker: "public" }, async (req) => {
  if (isWarmup(req)) return { warm: true };
  const uid = requireUser(req);
  const id = (req.data as { id?: unknown } | null)?.id;
  const m = typeof id === "string" ? MISSIONS[id] : undefined;
  if (!m) throw err("invalid-argument", "없는 미션이에요", "No such mission");
  const ref = db.collection("users").doc(uid);
  return db.runTransaction(async (tx) => {
    const u = await tx.get(ref);
    if (!u.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    const today = dayKey(Date.now());
    const sameDay = u.get("missionDay") === today;
    const progress = sameDay ? ((u.get(m.field) as number | undefined) ?? 0) : 0;
    const claimed = sameDay ? ((u.get("mClaimed") as string[] | undefined) ?? []) : [];
    if (claimed.includes(id as string)) throw err("already-exists", "이미 받은 보상이에요", "Already claimed");
    // 오늘은 4가지 중 3가지만 나옴
    const todays = dailyMissions(uid, today);
    if (!todays.includes(id as string)) throw err("failed-precondition", "오늘의 미션이 아니에요", "Not one of today's missions");
    if (progress < m.goal) throw err("failed-precondition", "아직 미션을 다 하지 않았어요", "Mission not complete yet");
    // 오늘의 미션 3개를 모두 받으면 점수 +30 보너스
    const bonus = completesAll(todays, claimed, id as string) ? MISSION_ALL_BONUS : 0;
    tx.update(ref, {
      coins: FieldValue.increment(m.coins), mClaimed: FieldValue.arrayUnion(id),
      ...scoreInc(u, bonus),
    });
    return { coins: m.coins, bonus };
  });
});

/**
 * 🎓 튜토리얼: 끝까지 했으면(completed) 계정당 한 번 💰 +20 · 💖 +1, 건너뛰었으면 다시 안 띄우게 표시만.
 * 보상을 받은 뒤 다시 해도 또 주지 않음.
 */
export const finishTutorial = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const completed = (req.data as { completed?: unknown } | undefined)?.completed === true;
  const ref = db.collection("users").doc(uid);
  return db.runTransaction(async (tx) => {
    const snap = await tx.get(ref);
    if (!snap.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    const done = snap.get("tutorialDone") === true;
    if (completed && !done) {
      tx.update(ref, {
        tutorialDone: true, tutorialSeen: true,
        coins: FieldValue.increment(TUTORIAL_COINS), potions: FieldValue.increment(TUTORIAL_POTIONS),
      });
      return { reward: true, coins: TUTORIAL_COINS, potions: TUTORIAL_POTIONS };
    }
    tx.update(ref, { tutorialSeen: true });
    return { reward: false, coins: 0, potions: 0 };
  });
});

/** 주간 랭킹 보상 안내를 봤다고 표시 */
// 첫 배포 때 공개 호출 권한 설정이 실패했던 함수: 배포할 때마다 권한을 확실히 다시 설정하도록 명시
export const ackWeeklyReward = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  await db.collection("users").doc(uid).update({ "weeklyReward.seen": true });
  return { ok: true };
});

/**
 * 📅 주간 랭킹 TOP 100 + 내 순위. 순위는 이번 주에 대전으로 얻은 점수(pts) 높은 순.
 * 앱은 로비의 주간 탭을 보고 있을 때만 1분마다 부름.
 */
export const weeklyRanking = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const now = Date.now();
  const week = weekKey(now);
  const rows = db.collection("weekly").doc(week).collection("rows");
  // 🏆 지난주 TOP 3 (이번 주 목록 위에 보여줌)
  const lastWeek = weekKey(now - 7 * 86_400_000);
  const [top, mine, lastTop] = await Promise.all([
    rows.orderBy("pts", "desc").orderBy("ptsAt", "asc").limit(100).get(),
    rows.doc(uid).get(),
    db.collection("weekly").doc(lastWeek).collection("rows").orderBy("pts", "desc").orderBy("ptsAt", "asc").limit(3).get(),
  ]);
  const row = (d: DocumentSnapshot, rank: number) => ({
    uid: d.id, rank, name: (d.get("name") as string | undefined) ?? "Player",
    pts: (d.get("pts") as number | undefined) ?? 0,
    score: (d.get("total") as number | undefined) ?? START_SCORE,
    country: (d.get("country") as string | undefined) ?? null,
    wins: (d.get("wins") as number | undefined) ?? 0, losses: (d.get("losses") as number | undefined) ?? 0,
    look: (d.get("look") as string | undefined) ?? null,
    land: d.get("land") === true,
  });
  let me: { rank: number; pts: number; coins: number } | null = null;
  // TOP 100 밖이면 내 위아래 AROUND_ME명 + 나 (누적 랭킹 myRanking과 같은 방식)
  let around: ReturnType<typeof row>[] = [];
  if (mine.exists) {
    const pts = (mine.get("pts") as number | undefined) ?? 0;
    const i = top.docs.findIndex((d) => d.id === uid);
    const ptsAt = (mine.get("ptsAt") as number | undefined) ?? 0;
    const rank = i >= 0 ? i + 1 : await (async () => {
      const [more, tied] = await Promise.all([
        rows.where("pts", ">", pts).count().get(),
        rows.where("pts", "==", pts).where("ptsAt", "<", ptsAt).count().get(),
      ]);
      return more.data().count + tied.data().count + 1;
    })();
    const battles = ((mine.get("wins") as number | undefined) ?? 0) + ((mine.get("losses") as number | undefined) ?? 0);
    me = { rank, pts, coins: weeklyReward(rank, pts, battles).coins };
    if (i < 0) {
      // 순서: 점수 높은 순 → 동점이면 먼저 도달한 사람(ptsAt 작은 쪽) → 그래도 같으면 문서 ID 순.
      // 인덱스(rows: pts asc · ptsAt desc)가 아직 없거나 실패해도 랭킹 자체는 보여줌
      try {
        const [aboveSnap, belowSnap] = await Promise.all([
          rows.orderBy("pts", "asc").orderBy("ptsAt", "desc").orderBy(FieldPath.documentId(), "desc").startAfter(pts, ptsAt, uid).limit(AROUND_ME).get(),
          rows.orderBy("pts", "desc").orderBy("ptsAt", "asc").orderBy(FieldPath.documentId(), "asc").startAfter(pts, ptsAt, uid).limit(AROUND_ME).get(),
        ]);
        const above = aboveSnap.docs.reverse().map((d, j, arr) => row(d, rank - (arr.length - j)));
        const below = belowSnap.docs.map((d, j) => row(d, rank + j + 1));
        around = [...above, row(mine, rank), ...below];
      } catch (e) {
        logger.warn("weekly around-me failed", { error: String(e) });
      }
    }
  }
  return {
    week, endsAt: weekEndsAt(now), rows: top.docs.map((d, i) => row(d, i + 1)), me, around,
    // 보상 받은 사람만 (그 주 점수가 0보다 많아야 보상)
    lastWeek, lastTop: lastTop.docs.map((d, i) => row(d, i + 1)).filter((r) => r.pts > 0),
  };
});

/**
 * 매주 월요일 0시 5분(한국 시간): 지난주 📅 주간 랭킹(그 주에 대전으로 얻은 점수) 보상으로 💰 상점 포인트 지급.
 * TOP 100: 1위 1000 · 2위 700 · 3위 500 · 4~10위 300 · 11~100위 100 (그 주 점수가 0보다 많아야 함).
 * 그 밖에 랜덤 매칭·점수 걸린 친구 대전을 1판 이상 한 사람은 참여 보상 50.
 * weeklyRewards/{주}로 한 번만 돌고, 중간에 멈춰도 다시 돌리면 이어서 줌 (users.weeklyReward.week로 이미 받은 사람은 건너뜀).
 */
export const weeklyRankingRewards = onSchedule({ schedule: "5 0 * * 1", timeZone: "Asia/Seoul" }, async () => {
  // 지금은 새 주의 월요일 → 보상은 지난주 순위에 대한 것
  const week = weekKey(Date.now() - 86_400_000);
  const markRef = db.collection("weeklyRewards").doc(week);
  try {
    await markRef.create({ at: Date.now(), status: "running" });
  } catch {
    const mark = await markRef.get();
    // 다 끝났거나, 다른 실행이 아직 도는 중(10분 이내)이면 그만
    if (mark.get("status") === "done" || Date.now() - ((mark.get("at") as number | undefined) ?? 0) < 600_000) {
      logger.info("weekly rewards already done", { week });
      return;
    }
    await markRef.update({ at: Date.now() });
  }
  // 동점이면 그 점수에 먼저 도달한 사람이 위 (보상도 이 순서)
  const rows = db.collection("weekly").doc(week).collection("rows").orderBy("pts", "desc").orderBy("ptsAt", "asc");
  const PAGE = 400; // 일괄 쓰기 한도(500) 안쪽
  let rank = 0;
  let count = 0;
  let play = 0;
  let last: DocumentSnapshot | null = null;
  for (;;) {
    const page = await (last ? rows.startAfter(last) : rows).limit(PAGE).get();
    if (page.empty) break;
    last = page.docs[page.docs.length - 1];
    const grants = page.docs.map((d) => {
      rank++;
      const pts = (d.get("pts") as number | undefined) ?? 0;
      const battles = ((d.get("wins") as number | undefined) ?? 0) + ((d.get("losses") as number | undefined) ?? 0);
      return { uid: d.id, rank, pts, ...weeklyReward(rank, pts, battles) };
    }).filter((g) => g.coins > 0);
    if (grants.length > 0) {
      const userSnaps = await db.getAll(...grants.map((g) => db.collection("users").doc(g.uid)));
      const batch = db.batch();
      let n = 0;
      grants.forEach((g, i) => {
        const u = userSnaps[i];
        // 탈퇴한 사람은 건너뜀 (없는 문서에 update하면 일괄 쓰기 전체가 실패) · 이미 받은 사람도 건너뜀
        if (!u.exists || u.get("weeklyReward.week") === week || u.get("banned") === true) return;
        n++;
        if (g.play) play++;
        batch.update(u.ref, {
          coins: FieldValue.increment(g.coins),
          weeklyReward: { week, rank: g.rank, coins: g.coins, pts: g.pts, play: g.play, seen: false },
        });
      });
      if (n > 0) await batch.commit();
      count += n;
    }
    if (page.size < PAGE) break;
  }
  await markRef.update({ status: "done", count, play });
  logger.info("weekly rewards granted", { week, count, play });
});

// ======================= 🔔 푸시 알림 (주간 랭킹 마감 전) =======================

/**
 * 앱이 알림 토큰을 알려줌 (로그인할 때 · 토큰이 바뀔 때 · 알림 켜기/끄기).
 * pushTokens/{uid}: 계정당 기기 하나 (마지막으로 알려준 기기). 서버 전용 (Firestore 규칙에 없음 → 앱은 못 읽음).
 */
export const registerPush = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const d = (req.data ?? {}) as { token?: unknown; lang?: unknown; platform?: unknown; enabled?: unknown };
  const ref = db.collection("pushTokens").doc(uid);
  if (d.enabled === false) {
    await ref.set({ on: false, at: Date.now() }, { merge: true });
    return { on: false };
  }
  const token = typeof d.token === "string" ? d.token.slice(0, 4096) : "";
  if (!token) throw err("invalid-argument", "알림 토큰이 없어요", "Missing push token");
  await ref.set({
    token, on: true, lang: cleanLang(d.lang),
    platform: d.platform === "ios" ? "ios" : "android", at: Date.now(),
  });
  return { on: true };
});

/**
 * 매주 일요일 19시(한국 시간): 이번 주 대전한 사람에게 "📅 주간 랭킹 마감 5시간 전" 알림.
 * 순위에 따라 문구가 다름 (1~3위 지키기 · 4~10위 → 3위 · 11~100위 → 10위 · 101~150위 → 100위 · 그 밖).
 * 이번 주 한 판도 안 한 사람(주간 랭킹에 없는 사람)이나 알림을 끈 사람에게는 안 보냄. weeklyPush/{주}로 한 번만.
 */
export const weeklyEndingPush = onSchedule({ schedule: "0 19 * * 0", timeZone: "Asia/Seoul" }, async () => {
  const week = weekKey(Date.now());
  const markRef = db.collection("weeklyPush").doc(week);
  try {
    await markRef.create({ at: Date.now(), status: "running" });
  } catch {
    logger.info("weekly push already sent", { week });
    return;
  }
  const rows = await db.collection("weekly").doc(week).collection("rows").orderBy("pts", "desc").orderBy("ptsAt", "asc").select("pts").get();
  const ids = rows.docs.map((d) => d.id);
  const ranked = rows.docs.map((d) => (d.get("pts") as number | undefined) ?? 0);
  const messages: { uid: string; msg: import("firebase-admin/messaging").TokenMessage }[] = [];
  for (let start = 0; start < ids.length; start += 100) {
    const chunk = ids.slice(start, start + 100);
    const snaps = await db.getAll(...chunk.map((id) => db.collection("pushTokens").doc(id)));
    snaps.forEach((t, k) => {
      const token = t.get("token");
      if (!t.exists || t.get("on") !== true || typeof token !== "string") return;
      const m = pushMessage(cleanLang(t.get("lang")), pushPlan(ranked, start + k));
      messages.push({
        uid: chunk[k],
        msg: {
          token,
          notification: { title: m.title, body: m.body },
          data: { screen: "weekly" },
          android: { priority: "high", notification: { channelId: "weekly" } },
          apns: { payload: { aps: { sound: "default" } } },
        },
      });
    });
  }
  let sent = 0;
  let dropped = 0;
  for (let start = 0; start < messages.length; start += 500) {
    const chunk = messages.slice(start, start + 500);
    const res = await getMessaging().sendEach(chunk.map((c) => c.msg));
    sent += res.successCount;
    // 앱을 지웠거나 토큰이 바뀐 기기는 지움
    const dead = res.responses
      .map((r, k) => (!r.success && ["messaging/registration-token-not-registered", "messaging/invalid-argument", "messaging/invalid-registration-token"].includes(r.error?.code ?? "") ? chunk[k].uid : null))
      .filter((u): u is string => u !== null);
    await Promise.all(dead.map((u) => db.collection("pushTokens").doc(u).delete()));
    dropped += dead.length;
  }
  await markRef.update({ status: "done", players: ids.length, targets: messages.length, sent, dropped });
  logger.info("weekly push sent", { week, players: ids.length, targets: messages.length, sent, dropped });
});

/**
 * 🛠 관리자: 🔔 주간 랭킹 마감 알림을 지금 나에게만 보내 보기 (지금 내 주간 순위로 만든 문구, 앞에 [테스트]).
 * 알림을 켜 둔 기기(pushTokens/{uid})가 있어야 함.
 */
export const testWeeklyPush = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  if (!isAdmin(req)) throw err("permission-denied", "관리자만 쓸 수 있어요", "Admins only");
  const t = await db.collection("pushTokens").doc(uid).get();
  const token = t.get("token");
  if (!t.exists || typeof token !== "string") throw err("failed-precondition", "이 계정에 알림 토큰이 없어요. 새 앱에서 🔔 알림을 켜 주세요", "No push token for this account");
  if (t.get("on") !== true) throw err("failed-precondition", "🔔 알림이 꺼져 있어요. 주간 탭에서 켜 주세요", "Push is turned off");
  const week = weekKey(Date.now());
  const rows = await db.collection("weekly").doc(week).collection("rows").orderBy("pts", "desc").orderBy("ptsAt", "asc").select("pts").get();
  const i = rows.docs.findIndex((d) => d.id === uid);
  const ranked = rows.docs.map((d) => (d.get("pts") as number | undefined) ?? 0);
  const plan = i >= 0 ? pushPlan(ranked, i) : pushPlan([0], 0);
  const hours = Math.max(1, Math.round((weekEndsAt(Date.now()) - Date.now()) / 3_600_000));
  const m = pushMessage(cleanLang(t.get("lang")), plan, hours);
  await getMessaging().send({
    token,
    notification: { title: `[테스트] ${m.title}`, body: m.body },
    data: { screen: "weekly" },
    android: { priority: "high", notification: { channelId: "weekly" } },
    apns: { payload: { aps: { sound: "default" } } },
  });
  return { title: m.title, body: m.body, platform: t.get("platform") ?? null };
});

// ======================= 🎁 스타터팩 =======================

/** 🎁 스타터팩: ×3 부스터 개수 */
const STARTER_BOOSTS = 3;
/** 🎁 스타터팩: 💖 부활물약 개수 */
const STARTER_POTIONS = 3;
/** 🎁 스타터팩: 🫧 뽁뽁이(방어막) 개수 */
const STARTER_WRAPS = 3;

/**
 * 🎁 스타터팩 받기: ×3 부스터 3개 (켜 둔 상태로) + 💖 부활물약 3개 + 🫧 뽁뽁이 3개 (장착 상태로) 무료. 구글 계정(이메일)당 딱 한 번.
 * 탈퇴 후 재가입해도 다시 못 받게 starterPacks/{이메일 해시}로 기록 (서버 전용).
 */
export const claimStarterPack = onCall({ invoker: "public" }, async (req) => {
  const uid = requireUser(req);
  const email = req.auth?.token.email;
  // 이메일이 없는 로그인(드묾)은 계정 ID로 한 번
  const key = typeof email === "string" && email ? emailHash(email) : `uid-${uid}`;
  const ref = db.collection("users").doc(uid);
  const markRef = db.collection("starterPacks").doc(key);
  return db.runTransaction(async (tx) => {
    const [u, mark] = await Promise.all([tx.get(ref), tx.get(markRef)]);
    if (!u.exists) throw err("failed-precondition", "프로필이 없어요", "Profile not found");
    if (u.get("starterPack") === true || mark.exists) {
      // 이미 받은 계정 (탈퇴 후 재가입 등): 버튼이 다시 안 뜨게 표시만 (오류를 던지면 이 기록도 안 남아서 돌려줌)
      if (u.get("starterPack") !== true) tx.update(ref, { starterPack: true });
      return { boosts: 0, potions: 0, wraps: 0, already: true };
    }
    tx.set(markRef, { at: Date.now() });
    tx.update(ref, {
      starterPack: true, boosts: FieldValue.increment(STARTER_BOOSTS), boostOn: true,
      potions: FieldValue.increment(STARTER_POTIONS),
      wraps: FieldValue.increment(STARTER_WRAPS), wrapOn: true,
    });
    return { boosts: STARTER_BOOSTS, potions: STARTER_POTIONS, wraps: STARTER_WRAPS };
  });
});

// ======================= 🧹 오래된 데이터 정리 =======================

/** [query]에 걸리는 문서를 [keep]이 true인 것만 빼고 하위 컬렉션까지 지움. 한 번에 [max]개까지 */
async function deleteOld(query: Query, keep: (d: QueryDocumentSnapshot) => boolean, max: number): Promise<number> {
  let deleted = 0;
  let last: QueryDocumentSnapshot | null = null;
  while (deleted < max) {
    const page: QuerySnapshot = await (last ? query.startAfter(last) : query).limit(200).get();
    if (page.empty) break;
    last = page.docs[page.docs.length - 1];
    const targets = page.docs.filter((d) => !keep(d));
    for (const d of targets) await db.recursiveDelete(d.ref);
    deleted += targets.length;
    if (page.size < 200) break;
  }
  return deleted;
}

/**
 * 매일 4시 37분(한국 시간): 쌓이기만 하는 데이터 정리.
 * - games: 1년 지난 대전 기록 (+ emotes). 진행 중인 대전은 남김
 * - friendRooms: 하루 지난 친구 대전방 (방장이 앱을 꺼서 남은 방)
 * - weekly/{주}/rows: 4주보다 오래된 주간 랭킹
 * - adRewards: 60일 지난 광고 보상 중복 확인 기록
 * 한 번에 다 못 지우면 다음 날 이어서 지움.
 */
export const cleanupOldData = onSchedule({ schedule: "37 4 * * *", timeZone: "Asia/Seoul", timeoutSeconds: 540 }, async () => {
  const now = Date.now();
  const games = await deleteOld(
    db.collection("games").where("createdAt", "<", now - GAME_KEEP_MS).orderBy("createdAt"),
    (d) => d.get("status") === "playing",
    5000,
  );
  const rooms = await deleteOld(
    db.collection("friendRooms").where("createdAt", "<", now - FRIEND_ROOM_KEEP_MS).orderBy("createdAt"),
    () => false,
    5000,
  );
  const weekRefs = await db.collection("weekly").listDocuments();
  const weeks = oldWeeks(weekRefs.map((r) => r.id), now);
  for (const w of weeks) await db.recursiveDelete(db.collection("weekly").doc(w));
  const ads = await deleteOld(
    db.collection("adRewards").where("at", "<", now - AD_REWARD_KEEP_MS).orderBy("at"),
    () => false,
    5000,
  );
  logger.info("cleanup done", { games, rooms, weeks, ads });
});
