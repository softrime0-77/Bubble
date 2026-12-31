// 랜덤 매칭 상대 고르기 (순수 함수, 테스트용으로 분리)
// 비슷한 점수끼리 먼저 매칭하고, 오래 기다릴수록 허용 범위를 넓힙니다.

export interface Waiter {
  id: string;
  score: number;
  /** 대기열에 들어온 시각 (ms) */
  createdAt: number;
}

/**
 * 이 시간이 지나면 점수와 상관없이 매칭.
 * 앱은 10초가 지나면 AI 대전으로 넘어가지만, 그동안에도 최대 10분까지 대기열에 남아 사람 상대를 계속 찾음.
 */
export const ANYONE_AFTER_MS = 5_000;

/** 처음 허용 점수 차 */
export const START_WINDOW = 1000;
/** 1초 기다릴 때마다 늘어나는 허용 점수 차 */
export const WINDOW_PER_SECOND = 1000;

/** 기다린 시간에 따른 허용 점수 차: 처음 ±1000, 1초마다 +1000, 5초 지나면 무제한 */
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

/**
 * 🔁 매칭을 기다리며 하던 AI 대전을, 사람 상대가 잡혀서 점수 없이 끝내도 되는지.
 * 대기열 문서가 "matched"이고, 그 게임이 이 AI 대전과 다른 진행 중인 게임이며, AI 대전보다 나중에 만들어졌을 때만.
 * (아무 때나 AI 대전을 무효로 만들어 지는 판의 점수를 피하지 못하게)
 */
export function canSwitchFromAi(
  ai: { id: string; vsAi?: unknown; status: string; createdAt?: number },
  queue: { status?: unknown; gameId?: unknown } | null,
  matched: { id: string; status: string; createdAt?: number; vsAi?: unknown } | null,
): boolean {
  if (!ai.vsAi || ai.status !== "playing") return false;
  if (!queue || queue.status !== "matched" || typeof queue.gameId !== "string") return false;
  if (!matched || matched.id !== queue.gameId || matched.id === ai.id) return false;
  if (matched.vsAi || matched.status !== "playing") return false;
  return (matched.createdAt ?? 0) >= (ai.createdAt ?? Number.POSITIVE_INFINITY);
}

/** 랜덤 매칭 판이 이만큼 멈춰 있으면 두 사람 다 나간 것으로 봄 (한 사람이라도 남아 있으면 20초쯤에 시간 초과로 끝남) */
export const ABANDONED_MS = 60_000;
export const isAbandoned = (turnStartedAt: number, now: number): boolean => now - turnStartedAt > ABANDONED_MS;

/**
 * 🎲 랜덤 매칭에서 상대가 없어 넘어온 AI 대전인지 서버가 확인: 내 대기열 문서가 아직 "기다리는 중"이고 최근 신호가 있을 때만.
 * (앱이 보낸 말만 믿으면 아무 AI 대전이나 감점 없이 할 수 있으니까)
 */
export function isMatchFallback(queue: { status?: unknown; heartbeat?: unknown } | null, now: number, staleMs: number): boolean {
  if (!queue || queue.status !== "waiting") return false;
  const hb = typeof queue.heartbeat === "number" ? queue.heartbeat : 0;
  return now - hb < staleMs;
}

// ---------- 🎲 랜덤 매칭에서 상대가 없을 때 만나는 AI의 난이도 ----------

/** users 문서의 matchAi: 지금 난이도 · 끝낸 판 수 · 연속 기록(+이긴 수, -진 수) */
export interface MatchAi { lv: "EASY" | "NORMAL"; n: number; run: number }

/** 처음 온 사람이 쉬움으로 두는 최소 판 수 */
export const MATCH_AI_WARMUP = 3;
/** 기록이 없을 때 이보다 많이 둔 계정은 하던 사람으로 보고 예전처럼 보통부터 */
const MATCH_AI_NEWCOMER_GAMES = 5;

export function matchAiOf(saved: unknown, wins: unknown, losses: unknown): MatchAi {
  const s = saved as Partial<MatchAi> | null | undefined;
  if (s && (s.lv === "EASY" || s.lv === "NORMAL")) return { lv: s.lv, n: Number(s.n) || 0, run: Number(s.run) || 0 };
  const played = (Number(wins) || 0) + (Number(losses) || 0);
  return { lv: played < MATCH_AI_NEWCOMER_GAMES ? "EASY" : "NORMAL", n: 0, run: 0 };
}

/** 한 판 끝난 뒤: 쉬움에서 3판 넘게 두고 2번 이어 이기면 보통, 보통에서 2번 이어 지면 쉬움 */
export function nextMatchAi(prev: MatchAi, won: boolean): MatchAi {
  const n = prev.n + 1;
  const run = won ? Math.max(0, prev.run) + 1 : Math.min(0, prev.run) - 1;
  if (prev.lv === "EASY" && n >= MATCH_AI_WARMUP && run >= 2) return { lv: "NORMAL", n, run: 0 };
  if (prev.lv === "NORMAL" && run <= -2) return { lv: "EASY", n, run: 0 };
  return { lv: prev.lv, n, run };
}
