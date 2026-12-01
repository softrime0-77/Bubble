// 랜덤 매칭 상대 고르기 (순수 함수, 테스트용으로 분리)
// 비슷한 점수끼리 먼저 매칭하고, 오래 기다릴수록 허용 범위를 넓힙니다.

export interface Waiter {
  id: string;
  score: number;
  /** 대기열에 들어온 시각 (ms) */
  createdAt: number;
}

/** 이 시간이 지나면 점수와 상관없이 매칭 (앱은 30초가 지나면 AI 대전으로 넘어감) */
export const ANYONE_AFTER_MS = 20_000;

/** 처음 허용 점수 차 */
export const START_WINDOW = 1000;
/** 1초 기다릴 때마다 늘어나는 허용 점수 차 */
export const WINDOW_PER_SECOND = 1000;

/** 기다린 시간에 따른 허용 점수 차: 처음 ±1000, 1초마다 +1000, 20초 지나면 무제한 */
export function scoreWindow(waitMs: number): number {
  if (waitMs >= ANYONE_AFTER_MS) return Number.POSITIVE_INFINITY;
  return START_WINDOW + Math.floor(Math.max(0, waitMs) / 1000) * WINDOW_PER_SECOND;
}

/** 상대 후보를 찾을 때 내 점수 위·아래로 각각 읽는 인원 */
export const NEAR_LIMIT = 20;
/** 오래 기다린 사람(허용 범위가 넓은 사람)도 놓치지 않도록 따로 읽는 인원 */
export const OLDEST_LIMIT = 20;
/** 한 번 호출에서 확정을 시도할 상대 수 (그사이 다른 사람과 잡혔으면 다음 후보로) */
export const MATCH_TRIES = 3;

/**
 * 매칭 가능한 상대들을 좋은 순서대로: 두 사람 중 더 오래 기다린 쪽의 범위 안에 있어야 하고,
 * 점수 차가 작은 순 (같으면 먼저 온 사람부터).
 */
export function rankOpponents(me: Waiter, candidates: Waiter[], now: number): Waiter[] {
  const seen = new Set<string>();
  const ok: { c: Waiter; diff: number }[] = [];
  for (const c of candidates) {
    if (c.id === me.id || seen.has(c.id)) continue;
    seen.add(c.id);
    const diff = Math.abs(c.score - me.score);
    const allowed = Math.max(scoreWindow(now - me.createdAt), scoreWindow(now - c.createdAt));
    if (diff > allowed) continue;
    ok.push({ c, diff });
  }
  ok.sort((a, b) => a.diff - b.diff || a.c.createdAt - b.c.createdAt);
  return ok.map((x) => x.c);
}

/** 나와 매칭할 가장 좋은 상대 (없으면 null) */
export function pickOpponent(me: Waiter, candidates: Waiter[], now: number): Waiter | null {
  return rankOpponents(me, candidates, now)[0] ?? null;
}
