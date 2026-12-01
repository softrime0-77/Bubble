// 출석 보상 · 일일 미션 · 주간 랭킹 보상 · 광고 보고 물약 (순수 함수, 테스트용으로 분리)
// 보상은 모두 💰 상점 포인트(coins)로 줌 → 계급·랭킹 점수에는 영향 없음

import { dayKey } from "./friend";

/** 출석 7일 주기 보상 (💰). 7일째는 💖 부활물약 1개도 같이 */
export const CHECKIN_COINS = [20, 20, 30, 30, 50, 50, 100];
export const CHECKIN_POTION_DAY = 7;

/** 한국 시간 날짜(YYYY-MM-DD)의 하루 전 */
export function prevDay(day: string): string {
  const t = Date.parse(`${day}T00:00:00Z`) - 86_400_000;
  return new Date(t).toISOString().slice(0, 10);
}

/**
 * 오늘 출석하면 몇 일째가 되는지 (1~7). 이미 오늘 받았으면 null.
 * 어제 받았으면 이어서(7일 다음은 다시 1일), 아니면 1일부터.
 */
export function nextStreak(lastDay: unknown, streak: unknown, today: string): number | null {
  if (lastDay === today) return null;
  const s = typeof streak === "number" && streak >= 1 && streak <= 7 ? streak : 0;
  return lastDay === prevDay(today) ? (s % 7) + 1 : 1;
}

/** 일일 미션 (한국 시간 하루 기준). field는 users 문서의 진행도 필드 */
export const MISSIONS: Record<string, { goal: number; field: "mPlay" | "mWin" | "mRandom" | "mGift"; coins: number }> = {
  PLAY3: { goal: 3, field: "mPlay", coins: 20 },
  WIN2: { goal: 2, field: "mWin", coins: 30 },
  RANDOM1: { goal: 1, field: "mRandom", coins: 20 },
  // 🎁 친구 3명에게 3점 선물하기
  GIFT3: { goal: 3, field: "mGift", coins: 20 },
};

/** 미션 순서 (오늘의 미션을 고를 때 씀 · 앱과 순서가 같아야 함) */
export const MISSION_IDS = ["PLAY3", "WIN2", "RANDOM1", "GIFT3"];
/** 하루에 나오는 미션 수 (4가지 중 3가지) */
export const MISSIONS_PER_DAY = 3;
/** 오늘의 미션 3개를 모두 받으면 추가로 주는 점수 (계급 점수) */
export const MISSION_ALL_BONUS = 30;

/**
 * 오늘 나오는 미션 3가지: 사람마다·날마다 달라지지만 저장 없이 서버와 앱이 똑같이 계산.
 * (uid + 날짜) 글자 코드 합을 4로 나눈 나머지 번째 미션이 오늘 빠짐. 앱 OnlineRepository.dailyMissions와 같은 식.
 */
export function dailyMissions(uid: string, day: string): string[] {
  let sum = 0;
  for (const ch of uid + day) sum += ch.charCodeAt(0);
  const skip = sum % MISSION_IDS.length;
  return MISSION_IDS.filter((_, i) => i !== skip);
}

/** 이번 미션을 받으면 오늘의 미션을 모두 받은 게 되는지 (보너스는 하루 한 번) */
export function completesAll(todays: string[], claimed: string[], id: string): boolean {
  return !claimed.includes(id) && todays.every((m) => m === id || claimed.includes(m));
}

/**
 * 대전이 끝났을 때 미션 진행도 갱신 필드. 날짜가 바뀌었으면 0부터 새로 셈.
 * [user]는 끝나기 전의 users 문서 값.
 */
export function missionProgress(
  user: { missionDay?: unknown; mPlay?: unknown; mWin?: unknown; mRandom?: unknown; mGift?: unknown },
  today: string,
  inc: { play: number; win: number; random: number; gift?: number },
): Record<string, unknown> {
  const same = user.missionDay === today;
  const n = (v: unknown) => (same && typeof v === "number" ? v : 0);
  return {
    missionDay: today,
    mPlay: n(user.mPlay) + inc.play,
    mWin: n(user.mWin) + inc.win,
    mRandom: n(user.mRandom) + inc.random,
    // 선물 진행도는 선물할 때만 바뀌므로, 같은 날 대전 결과가 들어와도 지우지 않음
    ...(inc.gift !== undefined || !same ? { mGift: n(user.mGift) + (inc.gift ?? 0) } : {}),
    ...(same ? {} : { mClaimed: [] }),
  };
}

/** 주간 랭킹 보상 (💰, 그 주에 대전으로 얻은 점수 순위): 1위 1000 · 2위 700 · 3위 500 · 4~10위 300 · 11~100위 100 */
export function weeklyCoins(rank: number): number {
  if (rank === 1) return 1000;
  if (rank === 2) return 700;
  if (rank === 3) return 500;
  if (rank >= 4 && rank <= 10) return 300;
  if (rank >= 11 && rank <= 100) return 100;
  return 0;
}

/** 🎁 주간 랭킹 참여 보상: 순위 보상을 못 받아도 그 주에 랜덤 매칭·점수 걸린 친구 대전을 1판 이상 했으면 💰50 */
export const WEEKLY_PLAY_COINS = 50;
export const WEEKLY_PLAY_MIN_BATTLES = 1;

/**
 * 지난주 주간 랭킹에서 받을 💰. [battles]는 그 주 랜덤 매칭·점수 걸린 친구 대전 판수(승+패, AI 대전은 안 셈).
 * TOP 100이면서 점수가 0보다 많으면 순위 보상, 아니면 대전을 했을 때 참여 보상.
 */
export function weeklyReward(rank: number, pts: number, battles: number): { coins: number; play: boolean } {
  const ranked = pts > 0 ? weeklyCoins(rank) : 0;
  if (ranked > 0) return { coins: ranked, play: false };
  if (battles >= WEEKLY_PLAY_MIN_BATTLES) return { coins: WEEKLY_PLAY_COINS, play: true };
  return { coins: 0, play: false };
}

/** 주 표시 (한국 시간, ISO 주): 예 "2026-W47" */
export function weekKey(now: number): string {
  const d = new Date(Date.parse(`${dayKey(now)}T00:00:00Z`));
  const dow = (d.getUTCDay() + 6) % 7; // 월요일 0
  d.setUTCDate(d.getUTCDate() - dow + 3); // 그 주의 목요일
  const year = d.getUTCFullYear();
  const week = Math.ceil(((d.getTime() - Date.UTC(year, 0, 1)) / 86_400_000 + 1) / 7);
  return `${year}-W${String(week).padStart(2, "0")}`;
}

/** 이번 주(한국 시간 월요일 0시 시작)가 끝나는 시각 = 다음 월요일 0시 (한국 시간), ms */
export function weekEndsAt(now: number): number {
  const KST = 9 * 3_600_000;
  const d = new Date(now + KST);
  const dow = (d.getUTCDay() + 6) % 7; // 월요일 0
  const todayStart = Date.UTC(d.getUTCFullYear(), d.getUTCMonth(), d.getUTCDate()) - KST;
  return todayStart + (7 - dow) * 86_400_000;
}

/** 광고 보고 💖 부활물약: 하루 최대 횟수 */
export const POTION_ADS_PER_DAY = 3;

/** 오늘 광고로 받은 물약 수 */
export function potionAdsToday(user: { potionAdDay?: unknown; potionAds?: unknown }, today: string): number {
  return user.potionAdDay === today && typeof user.potionAds === "number" ? user.potionAds : 0;
}
