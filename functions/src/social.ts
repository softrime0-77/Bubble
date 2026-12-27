// 친구 목록 · 최근 대전 상대 · 접속 표시 · 대전 요청. 순수 함수만 모아 테스트하기 쉽게 분리.
// 저장 위치: social/{uid} (서버 전용)
//   recent:   최근 대전 5판 [{ gameId, uid, name, won, at }] (새 판이 앞)
//   friends:  { 친구uid: 맺은 시각 }        (최대 30명)
//   incoming: { 보낸사람uid: 받은 시각 }    (나에게 온 친구 요청)
//   outgoing: { 받는사람uid: 보낸 시각 }    (내가 보낸 친구 요청)
//   pendingGifts: { 준사람uid: { name, points, at } }  (아직 '받기'를 안 누른 친구 선물)

/** 최대 친구 수 */
export const MAX_FRIENDS = 30;
/** 받은 친구 요청은 이만큼까지만 쌓임 (넘으면 오래된 요청부터 밀려남) */
export const MAX_INCOMING = 50;
/** 보여주는 최근 대전 수 */
export const RECENT_SIZE = 5;
/** 이 시간 안에 접속 신호(presence)가 있으면 온라인 */
export const ONLINE_WINDOW_MS = 2 * 60_000;
/** 대전 요청(친구·최근 상대에게 보내는 1:1 신청)은 이 시간 동안 기다림 */
export const CHALLENGE_TTL_MS = 60_000;

export interface RecentEntry {
  gameId: string;
  uid: string;
  name: string;
  /** 내가 이긴 판인지 */
  won: boolean;
  at: number;
}

/** 최근 대전 목록에 한 판을 앞에 넣고 5판만 남김 (같은 게임은 한 번만) */
export function pushRecent(list: unknown, entry: RecentEntry): RecentEntry[] {
  const old = cleanRecent(list).filter((e) => e.gameId !== entry.gameId);
  return [entry, ...old].slice(0, RECENT_SIZE);
}

/** 저장된 최근 목록을 믿을 수 있는 모양으로 */
export function cleanRecent(list: unknown): RecentEntry[] {
  if (!Array.isArray(list)) return [];
  return list
    .filter((e): e is RecentEntry =>
      e !== null && typeof e === "object" &&
      typeof (e as RecentEntry).gameId === "string" && typeof (e as RecentEntry).uid === "string")
    .map((e) => ({
      gameId: e.gameId, uid: e.uid,
      name: typeof e.name === "string" ? e.name : "Player",
      won: e.won === true,
      at: typeof e.at === "number" ? e.at : 0,
    }))
    .sort((a, b) => b.at - a.at)
    .slice(0, RECENT_SIZE);
}

/** { uid: 시각 } 맵을 믿을 수 있는 모양으로 */
export function cleanMap(m: unknown): Record<string, number> {
  const out: Record<string, number> = {};
  if (m === null || typeof m !== "object") return out;
  for (const [k, v] of Object.entries(m as Record<string, unknown>)) {
    if (typeof v === "number") out[k] = v;
  }
  return out;
}

/** 마지막 접속 신호 시각으로 온라인인지 */
export function isOnline(at: unknown, now: number): boolean {
  return typeof at === "number" && at > 0 && now - at < ONLINE_WINDOW_MS;
}

/**
 * 🟢 관리자 접속자 목록용: 신호가 서버에 저장된 시각(문서 updateTime)으로 온라인인지.
 * at은 휴대폰 시계라서 시계가 틀린 폰은 접속 중인데 빠지거나, 껐는데도 남음. at이 0이면 앱을 내려놓은 것.
 */
export function isOnlineBySavedAt(at: unknown, savedAt: number | undefined, now: number): boolean {
  return typeof at === "number" && at > 0 && savedAt !== undefined && now - savedAt < ONLINE_WINDOW_MS;
}

/** 👥 마지막 접속 시각(users.seenAt)은 이만큼 지났을 때만 다시 씀 (getSocial이 20초마다 불려서 쓰기를 줄임) */
export const SEEN_EVERY_MS = 10 * 60_000;

/** 마지막 접속 시각: 서버가 남긴 seenAt과 접속 신호(presence.at) 중 늦은 쪽. 모르면 null */
export function lastSeen(seenAt: unknown, presenceAt: unknown): number | null {
  const a = typeof seenAt === "number" && seenAt > 0 ? seenAt : 0;
  const b = typeof presenceAt === "number" && presenceAt > 0 ? presenceAt : 0;
  const t = Math.max(a, b);
  return t > 0 ? t : null;
}

/** 친구 요청 받은 목록에 넣을 때 밀려날(가장 오래된) 요청들 */
export function incomingOverflow(incoming: Record<string, number>, adding: string): string[] {
  const keys = Object.keys(incoming).filter((k) => k !== adding);
  if (keys.length < MAX_INCOMING) return [];
  return keys.sort((a, b) => incoming[a] - incoming[b]).slice(0, keys.length - MAX_INCOMING + 1);
}

/** 대전 요청을 보낼 수 있는 상대: 친구이거나 최근 5판 안의 상대 */
export function canChallenge(friends: Record<string, number>, recent: RecentEntry[], target: string): boolean {
  return target in friends || recent.some((e) => e.uid === target);
}

/** uid 형식 검사 (Firebase uid: 영숫자 1~128자) */
export function isUid(v: unknown): v is string {
  return typeof v === "string" && /^[A-Za-z0-9]{1,128}$/.test(v);
}

/** 🎁 친구 선물: 친구 한 명에게 하루(한국 시간) 한 번, 친구가 '받기'를 누르면 +3 (내 점수는 그대로) */
export const GIFT_POINTS = 3;

/** { uid: "YYYY-MM-DD" } 맵을 믿을 수 있는 모양으로 (선물한 날 기록) */
export function cleanDays(m: unknown): Record<string, string> {
  const out: Record<string, string> = {};
  if (m === null || typeof m !== "object") return out;
  for (const [k, v] of Object.entries(m as Record<string, unknown>)) {
    if (typeof v === "string") out[k] = v;
  }
  return out;
}

export interface PendingGift { name: string; points: number; at: number }

/** 받을 선물 맵을 믿을 수 있는 모양으로 (점수가 0 이하인 것은 버림) */
export function cleanPendingGifts(m: unknown): Record<string, PendingGift> {
  const out: Record<string, PendingGift> = {};
  if (m === null || typeof m !== "object") return out;
  for (const [k, v] of Object.entries(m as Record<string, unknown>)) {
    if (v === null || typeof v !== "object") continue;
    const g = v as Record<string, unknown>;
    const points = typeof g.points === "number" && Number.isFinite(g.points) ? Math.floor(g.points) : 0;
    if (points <= 0) continue;
    out[k] = { name: typeof g.name === "string" ? g.name : "Player", points, at: typeof g.at === "number" ? g.at : 0 };
  }
  return out;
}

/** 받을 선물 점수 합계 */
export function pendingTotal(m: Record<string, PendingGift>): number {
  return Object.values(m).reduce((a, g) => a + g.points, 0);
}

/** 오늘 선물할 수 있는 친구들 (친구이고, 오늘 아직 안 준 사람) */
export function giftTargets(friends: Record<string, number>, gave: Record<string, string>, today: string, only?: string): string[] {
  return Object.keys(friends).filter((f) => (only === undefined || f === only) && gave[f] !== today);
}

// ======================= 🚩 신고 · 🚫 차단 =======================
// 저장 위치: social/{uid}.blocked = { 차단한uid: 시각 }, reports/{신고자uid_대상uid} (서버 전용)
// 차단하면: 친구·친구 요청이 끊기고, 서로 친구 요청·대전 요청을 못 보내고, 랜덤 매칭에서 만나지 않음.
// 앱은 랭킹·최근 대전에서 차단한 사람의 닉네임을 가림.

/** 한 사람이 차단할 수 있는 최대 인원 */
export const MAX_BLOCKED = 200;

/** 신고 사유 (앱의 신고 메뉴와 같아야 함) */
export const REPORT_REASONS = ["name", "cheat", "abuse", "other"] as const;
export type ReportReason = (typeof REPORT_REASONS)[number];

/** 신고 사유 검사: 모르는 값이면 null */
export function cleanReason(v: unknown): ReportReason | null {
  return typeof v === "string" && (REPORT_REASONS as readonly string[]).includes(v) ? (v as ReportReason) : null;
}

/** 두 사람 중 한쪽이라도 상대를 차단했는지 */
export function blockedEither(aUid: string, aBlocked: Record<string, number>, bUid: string, bBlocked: Record<string, number>): boolean {
  return bUid in aBlocked || aUid in bBlocked;
}

/** 차단 목록에 넣을 때 밀려날(가장 오래된) 차단들 */
export function blockedOverflow(blocked: Record<string, number>, adding: string): string[] {
  const keys = Object.keys(blocked).filter((k) => k !== adding);
  if (keys.length < MAX_BLOCKED) return [];
  return keys.sort((a, b) => blocked[a] - blocked[b]).slice(0, keys.length - MAX_BLOCKED + 1);
}
