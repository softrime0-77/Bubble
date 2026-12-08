// 🧹 쌓이기만 하는 서버 데이터 정리 기준 (cleanupOldData가 매일 씀)
import { weekKey } from "./rewards";

const DAY_MS = 86_400_000;

/** 끝난 대전 기록 보관 기간: 개인정보처리방침대로 1년 */
export const GAME_KEEP_MS = 365 * DAY_MS;
/** 친구 대전방: 10분이면 끝나지만 넉넉히 하루 뒤 정리 */
export const FRIEND_ROOM_KEEP_MS = DAY_MS;
/** 📅 주간 랭킹: 이번 주 + 지난 4주는 남김 (지난주 보상·TOP 3 표시·보상 재시도용) */
export const WEEKLY_KEEP_MS = 28 * DAY_MS;
/** 광고 보상 중복 확인 기록 보관 기간 */
export const AD_REWARD_KEEP_MS = 60 * DAY_MS;
/** 이보다 오래된 광고 보상 콜백(SSV)은 거절. 위 보관 기간보다 짧아야 지운 기록으로 다시 보상받지 못함 */
export const SSV_MAX_AGE_MS = 30 * DAY_MS;

/** 지워도 되는 주간 랭킹 주 (예: "2026-W40"). 키는 "연도-W두자리"라 문자열 비교로 순서가 맞음 */
export function oldWeeks(keys: string[], now: number): string[] {
  const keepFrom = weekKey(now - WEEKLY_KEEP_MS);
  return keys.filter((k) => /^\d{4}-W\d{2}$/.test(k) && k < keepFrom);
}

/** 광고 보상 콜백 시각이 받아 줄 만큼 최근인지 (없거나 미래로 너무 먼 것도 거절) */
export function ssvFresh(timestampMs: number, now: number): boolean {
  return Number.isFinite(timestampMs) && timestampMs > now - SSV_MAX_AGE_MS && timestampMs < now + DAY_MS;
}
