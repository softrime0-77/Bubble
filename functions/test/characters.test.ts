import { test } from "node:test";
import assert from "node:assert/strict";
import {
  COSMETIC_SKINS, DRAGON_DAILY_MAX, dragonCoins, isCosmetic, isRankSkin, lookSkin, PANDA_CHECKIN_BONUS, pandaEquipped, RANK_SKINS,
  RABBIT_DAILY_MAX, rabbitCoins, UNICORN_DAILY_MAX, unicornCoins,
  knightShield, morphPool, morphPick,
} from "../src/catalog";

test("new characters prices", () => {
  assert.deepEqual(
    ["OCTOPUS", "PANDA", "DRAGON", "RABBIT"].map((k) => COSMETIC_SKINS[k]),
    [400, 500, 700, 600],
  );
  // 🐧 펭귄은 판매 중단
  assert.equal(isCosmetic("PENGUIN"), false);
  assert.equal(isCosmetic("UNICORN"), false);
  assert.equal(isRankSkin("UNICORN"), true);
  assert.equal(RANK_SKINS.UNICORN, 10001);
});

test("unicorn shows only at diamond rank", () => {
  assert.equal(lookSkin("UNICORN", [], 10001), "UNICORN");
  assert.equal(lookSkin("UNICORN", [], 10000), null);
  assert.equal(lookSkin("UNICORN", ["UNICORN"], 5000), null);
});

test("panda bonus needs the owned panda equipped", () => {
  assert.equal(PANDA_CHECKIN_BONUS, 10);
  assert.equal(pandaEquipped("PANDA", ["PANDA"]), true);
  assert.equal(pandaEquipped("PANDA", []), false);
  assert.equal(pandaEquipped("DOG", ["PANDA"]), false);
});

test("dragon coins capped per day", () => {
  assert.equal(dragonCoins(0), 2);
  assert.equal(dragonCoins(8), 2);
  assert.equal(dragonCoins(9), 1);
  assert.equal(dragonCoins(DRAGON_DAILY_MAX), 0);
});

test("rabbit streak rewards: 3 -> 5, 5 -> 15, 6+ -> 2, daily max 30", () => {
  assert.equal(rabbitCoins(1, 0), 0);
  assert.equal(rabbitCoins(2, 0), 0);
  assert.equal(rabbitCoins(3, 0), 5);
  assert.equal(rabbitCoins(4, 0), 0);
  assert.equal(rabbitCoins(5, 0), 15);
  assert.equal(rabbitCoins(6, 0), 2);
  // 10연승: 5 + 15 + 2×5 = 30 → 하루 최대
  let got = 0;
  for (let s = 1; s <= 10; s++) got += rabbitCoins(s, got);
  assert.equal(got, RABBIT_DAILY_MAX);
  assert.equal(rabbitCoins(11, got), 0);
  // 끊겼다가 다시 3연승이면 또 5 (한도 안에서)
  assert.equal(rabbitCoins(3, 20), 5);
  assert.equal(rabbitCoins(3, 27), 3);
});

test("unicorn rainbow blessing: +3 per win, daily max 30", () => {
  assert.equal(unicornCoins(0), 3);
  assert.equal(unicornCoins(27), 3);
  assert.equal(unicornCoins(29), 1);
  assert.equal(unicornCoins(UNICORN_DAILY_MAX), 0);
});

test("knight shield: only the knight's first loss of the day", () => {
  assert.equal(COSMETIC_SKINS.KNIGHT, 1000);
  assert.equal(knightShield("KNIGHT", -10, undefined, "2026-12-01"), true);
  assert.equal(knightShield("KNIGHT", -10, "2026-11-30", "2026-12-01"), true);
  // 오늘 이미 썼으면 안 막음
  assert.equal(knightShield("KNIGHT", -10, "2026-12-01", "2026-12-01"), false);
  // 잃을 점수가 없으면(0점) 방패를 아낌
  assert.equal(knightShield("KNIGHT", 0, undefined, "2026-12-01"), false);
  assert.equal(knightShield("RABBIT", -10, undefined, "2026-12-01"), false);
  assert.equal(knightShield(null, -10, undefined, "2026-12-01"), false);
});

test("morph: picks from itself + owned skins (+ unicorn at diamond)", () => {
  assert.equal(COSMETIC_SKINS.MORPH, 2000);
  assert.deepEqual(morphPool(["MORPH"], 1000), ["MORPH"]);
  assert.deepEqual(morphPool(["MORPH", "DRAGON", "KNIGHT", "PENGUIN", "BOGUS"], 1000), ["MORPH", "DRAGON", "KNIGHT"]);
  assert.deepEqual(morphPool(["MORPH", "RABBIT"], 10001), ["MORPH", "RABBIT", "UNICORN"]);
  assert.deepEqual(morphPool(undefined, 0), ["MORPH"]);
  const owned = ["MORPH", "DRAGON", "LUCKY_CAT"];
  assert.equal(morphPick(owned, 0, 0), "MORPH");
  assert.equal(morphPick(owned, 0, 0.5), "DRAGON");
  assert.equal(morphPick(owned, 0, 0.9999), "LUCKY_CAT");
});
