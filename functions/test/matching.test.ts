import { test } from "node:test";
import assert from "node:assert/strict";
import { isAbandoned, matchAiOf, nextMatchAi, canSwitchFromAi, isMatchFallback, pickOpponent, rankOpponents, scoreWindow } from "../src/matching";

const now = 1_000_000;
const w = (id: string, score: number, waitedMs: number) => ({ id, score, createdAt: now - waitedMs });

test("window widens with waiting time and opens after 20 seconds", () => {
  assert.equal(scoreWindow(0), 1000);
  assert.equal(scoreWindow(1_000), 2000);
  assert.equal(scoreWindow(4_999), 5000);
  assert.equal(scoreWindow(5_000), Number.POSITIVE_INFINITY);
  assert.equal(scoreWindow(20_000), Number.POSITIVE_INFINITY);
});

test("picks the closest score within the window", () => {
  const me = w("me", 1200, 0);
  const pick = pickOpponent(me, [w("a", 1900, 0), w("b", 1260, 0), w("c", 1100, 0)], now);
  assert.equal(pick?.id, "b");
});

test("does not match far scores until someone has waited long enough", () => {
  const me = w("me", 1000, 0);
  assert.equal(pickOpponent(me, [w("far", 5500, 3_000)], now), null); // 3초: ±4000
  assert.equal(pickOpponent(me, [w("far", 5500, 4_000)], now)?.id, "far"); // 4초: ±5000
  assert.equal(pickOpponent(me, [w("very far", 50000, 5_000)], now)?.id, "very far"); // 5초: 아무나
});

test("never matches yourself", () => {
  const me = w("me", 1000, 0);
  assert.equal(pickOpponent(me, [w("me", 1000, 0)], now), null);
});

test("ranks every eligible opponent, closest first, earlier arrival breaks ties", () => {
  const me = w("me", 1500, 0);
  const ranked = rankOpponents(me, [
    w("far", 9000, 0), // 범위 밖
    w("late", 1600, 1_000),
    w("early", 1400, 3_000),
    w("near", 1520, 0),
    w("near", 1520, 0), // 같은 사람이 여러 조회에 겹쳐 나와도 한 번만
  ], now);
  assert.deepEqual(ranked.map((c) => c.id), ["near", "early", "late"]);
});

test("a long waiter's wide window lets them be matched with me", () => {
  const me = w("me", 1000, 0);
  assert.deepEqual(rankOpponents(me, [w("old", 15000, 20_000)], now).map((c) => c.id), ["old"]);
});

test("AI game can be voided only when a newer human game was matched", () => {
  const ai = { id: "ai", vsAi: "HARD", status: "playing", createdAt: 100 };
  const q = { status: "matched", gameId: "g" };
  const g = { id: "g", status: "playing", createdAt: 200 };
  assert.equal(canSwitchFromAi(ai, q, g), true);
  assert.equal(canSwitchFromAi({ ...ai, vsAi: undefined }, q, g), false); // 사람끼리 대전은 안 됨
  assert.equal(canSwitchFromAi({ ...ai, status: "finished" }, q, g), false);
  assert.equal(canSwitchFromAi(ai, { status: "waiting", gameId: null }, g), false); // 아직 안 잡힘
  assert.equal(canSwitchFromAi(ai, null, g), false);
  assert.equal(canSwitchFromAi(ai, q, { ...g, createdAt: 50 }), false); // AI 대전 전에 잡힌 옛 게임
  assert.equal(canSwitchFromAi(ai, q, { ...g, status: "finished" }), false);
  assert.equal(canSwitchFromAi(ai, q, { ...g, vsAi: "HARD" }), false);
  assert.equal(canSwitchFromAi(ai, { status: "matched", gameId: "ai" }, { ...g, id: "ai" }), false);
});

test("AI game counts as a match fallback only while really waiting in the queue", () => {
  assert.equal(isMatchFallback({ status: "waiting", heartbeat: 990 }, 1000, 15), true);
  assert.equal(isMatchFallback({ status: "waiting", heartbeat: 900 }, 1000, 15), false); // 신호가 끊긴 지 오래
  assert.equal(isMatchFallback({ status: "matched", heartbeat: 999 }, 1000, 15), false);
  assert.equal(isMatchFallback({ status: "waiting" }, 1000, 15), false);
  assert.equal(isMatchFallback(null, 1000, 15), false);
});

test("random-match AI: newcomers start on easy, existing players on normal", () => {
  assert.equal(matchAiOf(undefined, 0, 0).lv, "EASY");
  assert.equal(matchAiOf(undefined, undefined, undefined).lv, "EASY");
  assert.equal(matchAiOf(undefined, 3, 2).lv, "NORMAL");
  assert.deepEqual(matchAiOf({ lv: "NORMAL", n: 4, run: -1 }, 0, 0), { lv: "NORMAL", n: 4, run: -1 });
});

test("random-match AI: goes up after 2 straight wins (from the 3rd game), down after 2 straight losses", () => {
  const play = (from: ReturnType<typeof matchAiOf>, r: string) => [...r].reduce((s, c) => nextMatchAi(s, c === "W"), from);
  const start = matchAiOf(undefined, 0, 0);
  assert.equal(play(start, "WW").lv, "EASY");
  assert.equal(play(start, "WWW").lv, "NORMAL");
  assert.equal(play(start, "LWW").lv, "NORMAL");
  assert.equal(play(start, "LLLLWLW").lv, "EASY");
  const normal = play(start, "WWW");
  assert.equal(play(normal, "L").lv, "NORMAL");
  assert.equal(play(normal, "LWL").lv, "NORMAL");
  assert.equal(play(normal, "LL").lv, "EASY");
  assert.equal(play(normal, "LLWW").lv, "NORMAL");
});

test("a random match nobody has moved in for over a minute is abandoned", () => {
  assert.equal(isAbandoned(1_000, 1_000 + 25_000), false);
  assert.equal(isAbandoned(1_000, 1_000 + 61_000), true);
});
