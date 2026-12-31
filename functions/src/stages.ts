// 🗺️ 햄스터 모험: 처음 온 사람을 위한 이야기 스테이지 5개. 상대는 고양이 AI, 판·보상 판정은 모두 서버가 함.
// 순서·보상·턴 시간은 앱(Stages.kt · BubbleCore Stages.swift)과 같아야 함.

import { AiLevel, AiSkill } from "./ai";
import { BOX_SKIN, NINE_SKIN, NINJA_SKIN, STRAY_SKIN, YARN_SKIN } from "./catalog";

export interface Stage {
  /** 상대 고양이 (캐릭터 모습) */
  skin: string;
  /** 고양이 이름 (게임 문서용. 앱은 화면 언어의 캐릭터 이름을 씀) */
  name: string;
  /** 앱이 아는 AI 난이도 (생각하는 시간 · 예전 화면 호환용). 실제 실력은 skill */
  level: AiLevel;
  skill: AiSkill;
  /** 상대가 들고 시작하는 방울 · 분할 횟수 · 🫧 뽁뽁이 · 부활 */
  start: [number, number];
  splits: number;
  wraps: number;
  revives: number;
  /** 내 턴 시간 */
  turnMs: number;
  /** 처음 이겼을 때 한 번 받는 보상 */
  coins: number;
  potions: number;
  /** 🫧 뽁뽁이 보상 (상대가 들고 있는 wraps와 다름) */
  rewardWraps: number;
}

/**
 * 괄호는 실수를 자주 하는 초보(반은 아무 수나 둠)가 이기는 비율 (시뮬레이션 1000판):
 * 1 길냥이 93% · 2 털실냥 79% · 3 상자냥 66% · 4 닌자냥 59% · 5 아홉목숨냥 45%
 */
export const STAGES: Stage[] = [
  // 졸린 길냥이: 방울이 하나뿐이고 내 방울을 터뜨리려 하지 않음
  { skin: STRAY_SKIN, name: "길냥이", level: "EASY", skill: { depth: 1, mistakeRate: 1, mercyRate: 1 }, start: [1, 0], splits: 0, wraps: 0, revives: 0, turnMs: 30_000, coins: 20, potions: 1, rewardWraps: 0 },
  { skin: YARN_SKIN, name: "털실냥", level: "EASY", skill: { depth: 1, mistakeRate: 0.8, mercyRate: 0.65 }, start: [1, 1], splits: 3, wraps: 0, revives: 0, turnMs: 25_000, coins: 30, potions: 1, rewardWraps: 0 },
  // 상자 속에 뽁뽁이가 하나
  { skin: BOX_SKIN, name: "상자냥", level: "EASY", skill: { depth: 1, mistakeRate: 0.7, mercyRate: 0.7 }, start: [1, 1], splits: 3, wraps: 1, revives: 0, turnMs: 20_000, coins: 40, potions: 1, rewardWraps: 1 },
  // 재빠른 닌자: 내 턴 시간이 짧음
  { skin: NINJA_SKIN, name: "닌자냥", level: "NORMAL", skill: { depth: 2, mistakeRate: 0.45, mercyRate: 0.3 }, start: [1, 1], splits: 3, wraps: 0, revives: 0, turnMs: 12_000, coins: 60, potions: 2, rewardWraps: 0 },
  // 목숨이 많은 대장: 한 번 되살아남
  { skin: NINE_SKIN, name: "아홉목숨냥", level: "NORMAL", skill: { depth: 3, mistakeRate: 0.4, mercyRate: 0.25 }, start: [1, 1], splits: 3, wraps: 0, revives: 1, turnMs: 15_000, coins: 100, potions: 3, rewardWraps: 1 },
];

/** 지금까지 깬 스테이지 수 (users.stageClear) */
export function clearedStages(v: unknown): number {
  return typeof v === "number" && Number.isFinite(v) ? Math.max(0, Math.min(STAGES.length, Math.floor(v))) : 0;
}

/** 1번부터 차례로: 깬 스테이지는 다시, 새 스테이지는 바로 다음 것만 열림 */
export function stageOpen(n: unknown, cleared: unknown): n is number {
  return typeof n === "number" && Number.isInteger(n) && n >= 1 && n <= STAGES.length && n <= clearedStages(cleared) + 1;
}

/** 이겼을 때 보상: 처음 깬 스테이지만 (다시 이기면 없음) */
export function stageReward(n: number, cleared: unknown): { coins: number; potions: number; wraps: number; first: boolean } {
  const s = STAGES[n - 1];
  if (!s || n <= clearedStages(cleared)) return { coins: 0, potions: 0, wraps: 0, first: false };
  return { coins: s.coins, potions: s.potions, wraps: s.rewardWraps, first: true };
}
