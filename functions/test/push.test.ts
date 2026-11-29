import { test } from "node:test";
import assert from "node:assert/strict";
import { cleanLang, PUSH_LANGS, pushMessage, pushPlan } from "../src/push";

// 이번 주 점수 (높은 순): 1위 500 … 150위 이후까지
const ranked = Array.from({ length: 160 }, (_, i) => 500 - i * 3);

test("push plan picks the next goal and the gap", () => {
  assert.deepEqual(pushPlan(ranked, 0), { kind: "top3", rank: 1, pts: 500, coins: 1000, goal: null, gap: 0, goalCoins: 0 });
  const p7 = pushPlan(ranked, 6); // 7위 482, 3위 494 → +13
  assert.equal(p7.kind, "top10"); assert.equal(p7.goal, 3); assert.equal(p7.gap, 13); assert.equal(p7.coins, 300); assert.equal(p7.goalCoins, 500);
  const p42 = pushPlan(ranked, 41); // 42위 377, 10위 473 → +97
  assert.equal(p42.kind, "top100"); assert.equal(p42.goal, 10); assert.equal(p42.gap, 97); assert.equal(p42.coins, 100);
  const p108 = pushPlan(ranked, 107); // 108위 179, 100위 203 → +25
  assert.equal(p108.kind, "nearMiss"); assert.equal(p108.goal, 100); assert.equal(p108.gap, 25); assert.equal(p108.coins, 0);
  assert.equal(pushPlan(ranked, 155).kind, "played");
});

test("push plan: ties still need at least +1, zero or negative points get the plain message", () => {
  assert.equal(pushPlan([50, 50, 50, 50], 3).gap, 1);
  assert.equal(pushPlan([30, 0, -10], 1).kind, "played");
  assert.equal(pushPlan([30, 0, -10], 2).kind, "played");
});

test("push messages exist in every language", () => {
  for (const l of PUSH_LANGS) {
    for (const i of [0, 6, 41, 107, 155]) {
      const m = pushMessage(l, pushPlan(ranked, i));
      assert.ok(m.title.length > 0 && m.body.length > 0, `${l} ${i}`);
      assert.ok(!m.title.includes("undefined") && !m.body.includes("undefined"), `${l} ${i}`);
    }
  }
  assert.equal(pushMessage("ko", pushPlan(ranked, 6)).body, "3위까지 +13점! 한두 판이면 💰500에 도전할 수 있어요");
  assert.equal(cleanLang("xx"), "en");
  assert.equal(cleanLang("ja"), "ja");
});
