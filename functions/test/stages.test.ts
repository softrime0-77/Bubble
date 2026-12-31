import { test } from "node:test";
import assert from "node:assert/strict";
import { chooseMove } from "../src/ai";
import { applyMove, Board, winner } from "../src/game";
import { COSMETIC_SKINS } from "../src/catalog";
import { clearedStages, STAGES, stageOpen, stageReward } from "../src/stages";

test("5 stages, all against cat characters", () => {
  assert.equal(STAGES.length, 5);
  for (const s of STAGES) {
    assert.match(s.skin, /_CAT$/);
    assert.ok(s.skin in COSMETIC_SKINS, s.skin);
    assert.ok(s.coins > 0 && s.potions > 0);
  }
});

test("stages open one by one", () => {
  assert.ok(stageOpen(1, undefined));
  assert.ok(!stageOpen(2, undefined));
  assert.ok(stageOpen(2, 1) && stageOpen(1, 1) && !stageOpen(3, 1));
  assert.ok(stageOpen(5, 5) && !stageOpen(6, 5));
  for (const bad of [0, -1, 1.5, "1", null, NaN]) assert.ok(!stageOpen(bad, 5));
  assert.equal(clearedStages(99), 5);
});

test("reward only for the first clear", () => {
  assert.deepEqual(stageReward(1, undefined), { coins: 20, potions: 1, wraps: 0, first: true });
  assert.deepEqual(stageReward(1, 1), { coins: 0, potions: 0, wraps: 0, first: false });
  assert.deepEqual(stageReward(5, 4), { coins: 100, potions: 3, wraps: 1, first: true });
  // 🫧 뽁뽁이는 상자냥(3)과 마지막 판(5)만
  assert.deepEqual(STAGES.map((s) => s.rewardWraps), [0, 0, 1, 0, 1]);
  assert.equal(stageReward(3, 3).wraps, 0);
});

test("stages get harder for a beginner, and the first is very easy", () => {
  const beginner = { depth: 1, mistakeRate: 0.5, mercyRate: 0 };
  const N = 1500;
  const rates = STAGES.map((s) => {
    let wins = 0;
    for (let i = 0; i < N; i++) {
      let b: Board = { cat: [1, 1], ham: [...s.start], catSplits: 3, hamSplits: s.splits, catRevives: 0, hamRevives: s.revives, catWraps: 0, hamWraps: s.wraps };
      let side: "CAT" | "HAMSTER" = "CAT";
      for (let t = 0; t < 300 && !winner(b); t++) {
        b = applyMove(b, side, chooseMove(b, side, side === "CAT" ? beginner : s.skill)).board;
        side = side === "CAT" ? "HAMSTER" : "CAT";
      }
      if (winner(b) === "CAT") wins++;
    }
    return wins / N;
  });
  assert.ok(rates[0] > 0.88, `first ${rates}`);
  for (let i = 1; i < rates.length; i++) assert.ok(rates[i] < rates[i - 1], `${rates}`);
  assert.ok(rates[4] > 0.35, `last ${rates}`);
});
