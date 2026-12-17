import { test } from "node:test";
import assert from "node:assert/strict";
import {
  COSMETIC_SKINS, DRAGON_DAILY_MAX, dragonCoins, isCosmetic, isRankSkin, lookSkin, PANDA_CHECKIN_BONUS, pandaEquipped, RANK_SKINS,
  RABBIT_DAILY_MAX, rabbitCoins, UNICORN_DAILY_MAX, unicornCoins,
  knightShield, morphPool, morphPick,
  treasureRoll, TREASURE_DAILY_MAX, oracleWin, twinPool, twinFx,
  onSale, LIMITED_SALES, santaCoins, SANTA_WIN_COINS, crownCoins, CROWN_DAILY_MAX, spaceStars, SPACE_DAILY_POTIONS, pirateCoins, PIRATE_DAILY_MAX, pirateMapCoins, newYearCoins, skinEquipped,
  strayCoins, STRAY_DAILY_MAX, ninjaCoins, NINJA_DAILY_MAX, spyLoot, cleanLoot,
  yarnCoins, YARN_DAILY_MAX, boxSave, BOX_DAILY_MAX, isNight, nightCoins, NIGHT_DAILY_MAX, cleanTz, livesLeft, monthKey, NINE_LIVES,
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

test("treasure / oracle / twin prices", () => {
  assert.deepEqual(["TREASURE", "ORACLE", "TWIN"].map((k) => COSMETIC_SKINS[k]), [1000, 2000, 2000]);
});

test("treasure chest: 20% chance, twice a day, potion or coins", () => {
  assert.equal(treasureRoll(0, 0.2, 0, 0), null);
  assert.equal(treasureRoll(TREASURE_DAILY_MAX, 0, 0, 0), null);
  assert.deepEqual(treasureRoll(0, 0.1, 0.1, 0.9), { coins: 0, potions: 1 });
  assert.deepEqual(treasureRoll(1, 0.19, 0.5, 0), { coins: 5, potions: 0 });
  assert.deepEqual(treasureRoll(1, 0.0, 0.99, 0.999), { coins: 30, potions: 0 });
});

test("oracle hint halves the win points (rounded up)", () => {
  assert.equal(oracleWin(10, false), 10);
  assert.equal(oracleWin(11, true), 6);
  assert.equal(oracleWin(1, true), 1);
  assert.equal(oracleWin(-2, true), -2);
});

test("twin uses two owned characters' effects", () => {
  const owned = ["TWIN", "MORPH", "KNIGHT", "LUCKY_CAT", "PANDA"];
  assert.deepEqual(twinPool(owned, 1000), ["KNIGHT", "LUCKY_CAT", "PANDA"]);
  assert.deepEqual(twinPool(owned, 10001), ["KNIGHT", "LUCKY_CAT", "PANDA", "UNICORN"]);
  // 안 골랐으면 앞의 2개
  assert.deepEqual(twinFx(undefined, owned, 1000), ["KNIGHT", "LUCKY_CAT"]);
  // 고른 것 중 가진 것만, 최대 2개
  assert.deepEqual(twinFx(["PANDA", "DRAGON", "KNIGHT"], owned, 1000), ["PANDA", "KNIGHT"]);
  assert.deepEqual(twinFx(["UNICORN", "PANDA"], owned, 1000), ["PANDA"]);
  assert.deepEqual(twinFx([], owned, 1000), []);
  // 변신 후보에 쌍둥이는 안 들어감
  assert.equal(morphPool(owned, 1000).includes("TWIN"), false);
  // 쌍둥이가 판다를 고르면 출석 보너스
  assert.equal(pandaEquipped("TWIN", owned, ["PANDA", "KNIGHT"]), true);
  assert.equal(pandaEquipped("TWIN", owned, ["KNIGHT"]), false);
  assert.equal(pandaEquipped("TWIN", ["TWIN"], ["PANDA"]), false);
});

test("limited characters: sold by local date in any time zone (UTC+14 ~ UTC-12)", () => {
  const at = (s: string) => Date.parse(s);
  // 🎅 ~ 12월 31일 23:59 현지: 한국은 물론, 하와이(UTC-10)·베이커섬(UTC-12) 12월 31일 밤까지
  assert.equal(onSale("SANTA", at("2026-12-08T12:00:00+09:00")), true);
  assert.equal(onSale("SANTA", at("2026-12-31T23:59:59+09:00")), true);
  assert.equal(onSale("SANTA", at("2026-12-31T23:59:59-10:00")), true);
  assert.equal(onSale("SANTA", at("2026-12-31T23:59:59-12:00")), true);
  assert.equal(onSale("SANTA", at("2027-01-01T00:00:00-12:00")), false);
  // 판매 시작: 키리바시(UTC+14) 12월 1일 0시부터
  assert.equal(onSale("SANTA", at("2026-11-30T23:59:59+14:00")), false);
  assert.equal(onSale("SANTA", at("2026-12-01T00:00:00+14:00")), true);
  // 🧧 1월 1일 0시(현지, 가장 이른 곳은 UTC+14) ~ 2월 28일 23:59(현지, 가장 늦은 곳은 UTC-12)
  assert.equal(onSale("NEW_YEAR", at("2026-12-31T23:59:59+14:00")), false);
  assert.equal(onSale("NEW_YEAR", at("2027-01-01T00:00:00+14:00")), true);
  assert.equal(onSale("NEW_YEAR", at("2027-01-01T00:00:00+09:00")), true);
  assert.equal(onSale("NEW_YEAR", at("2027-02-28T23:59:59-12:00")), true);
  assert.equal(onSale("NEW_YEAR", at("2027-03-01T00:00:00-12:00")), false);
  // 기간 한정이 아니면 늘 판매
  assert.equal(onSale("PANDA", at("2030-01-01T00:00:00Z")), true);
  assert.deepEqual(Object.keys(LIMITED_SALES), ["SANTA", "NEW_YEAR"]);
});

test("santa gift: first win 40, then 5, max 80 a day; new year money 20~100", () => {
  assert.deepEqual(["SANTA", "NEW_YEAR"].map((k) => COSMETIC_SKINS[k]), [1500, 1500]);
  assert.equal(santaCoins(0), 40);
  assert.equal(santaCoins(40), SANTA_WIN_COINS);
  assert.equal(santaCoins(78), 2);
  assert.equal(santaCoins(80), 0);
  // 하루에 첫 승리 + 8번 더 이기면 최대
  let got = 0;
  for (let i = 0; i < 20; i++) got += santaCoins(got);
  assert.equal(got, 80);
  assert.equal(newYearCoins(0), 20);
  assert.equal(newYearCoins(0.29), 20);
  assert.equal(newYearCoins(0.3), 30);
  assert.equal(newYearCoins(0.74), 40);
  assert.equal(newYearCoins(0.89), 50);
  assert.equal(newYearCoins(0.9), 100);
  assert.equal(newYearCoins(0.9999), 100);
  assert.equal(skinEquipped("NEW_YEAR", "NEW_YEAR", ["NEW_YEAR"]), true);
  assert.equal(skinEquipped("NEW_YEAR", "NEW_YEAR", []), false);
  assert.equal(skinEquipped("NEW_YEAR", "TWIN", ["TWIN", "NEW_YEAR"], ["NEW_YEAR"]), true);
  assert.equal(skinEquipped("NEW_YEAR", "TWIN", ["TWIN"], ["NEW_YEAR"]), false);
});

test("crown / space / pirate prices", () => {
  assert.deepEqual(["CROWN", "SPACE", "PIRATE"].map((k) => COSMETIC_SKINS[k]), [3000, 3000, 2000]);
});

test("crown: first win 30, then 3, max 60 a day", () => {
  assert.equal(crownCoins(0), 30);
  assert.equal(crownCoins(30), 3);
  assert.equal(crownCoins(59), 1);
  assert.equal(crownCoins(60), 0);
  let got = 0;
  for (let i = 0; i < 30; i++) got += crownCoins(got);
  assert.equal(got, CROWN_DAILY_MAX);
});

test("space: 10 stars make a potion, max 3 potions a day, stars wait at 9", () => {
  assert.deepEqual(spaceStars(0, 2, 0), { stars: 2, potions: 0, gained: 2 });
  assert.deepEqual(spaceStars(9, 2, 0), { stars: 1, potions: 1, gained: 2 });
  assert.deepEqual(spaceStars(8, 2, 2), { stars: 0, potions: 1, gained: 2 });
  // 오늘 💖를 다 받았으면 ⭐는 9에서 멈춤
  assert.deepEqual(spaceStars(8, 2, 3), { stars: 9, potions: 0, gained: 1 });
  assert.deepEqual(spaceStars(9, 2, 3), { stars: 9, potions: 0, gained: 0 });
  // 이상한 값은 0~9로
  assert.deepEqual(spaceStars(42, 1, 0), { stars: 0, potions: 1, gained: 1 });
  let stars = 0, potions = 0;
  for (let i = 0; i < 40; i++) { const r = spaceStars(stars, 2, potions); stars = r.stars; potions += r.potions; }
  assert.equal(potions, SPACE_DAILY_POTIONS);
});

test("pirate: 5 a win, 10 against crown, max 40 a day", () => {
  assert.equal(pirateCoins(["HAMSTER"], 0), 5);
  assert.equal(pirateCoins([], 0), 5);
  assert.equal(pirateCoins(["CROWN"], 0), 10);
  assert.equal(pirateCoins(["TWIN", "SPACE"], 0), 5);
  assert.equal(pirateCoins(["CROWN"], 35), 5);
  assert.equal(pirateCoins(["HAMSTER"], 40), 0);
  assert.equal(PIRATE_DAILY_MAX, 40);
});

test("pirate treasure map: every 3rd win in a row, 20, twice a day", () => {
  assert.equal(pirateMapCoins(1, 0), 0);
  assert.equal(pirateMapCoins(3, 0), 20);
  assert.equal(pirateMapCoins(6, 1), 20);
  assert.equal(pirateMapCoins(9, 2), 0);
  assert.equal(pirateMapCoins(4, 0), 0);
});

test("cats: prices", () => {
  assert.deepEqual(["STRAY_CAT", "NINJA_CAT", "SPY_CAT"].map((k) => COSMETIC_SKINS[k]), [1000, 2000, 2000]);
});

test("stray cat: 5 a loss, max 20 a day", () => {
  assert.equal(strayCoins(0), 5);
  assert.equal(strayCoins(15), 5);
  assert.equal(strayCoins(18), 2);
  assert.equal(strayCoins(20), 0);
  assert.equal(STRAY_DAILY_MAX, 20);
});

test("ninja cat: 1 for a move within 3s, max 20 a day", () => {
  assert.equal(ninjaCoins(1200, 0), 1);
  assert.equal(ninjaCoins(3400, 19), 1);
  assert.equal(ninjaCoins(3600, 0), 0);
  assert.equal(ninjaCoins(-5, 0), 0);
  assert.equal(ninjaCoins(500, NINJA_DAILY_MAX), 0);
});

test("spy cat: steals up to 2 in-game effects", () => {
  assert.deepEqual(spyLoot(["CROWN"]), ["CROWN"]);
  assert.deepEqual(spyLoot(["TWIN", "LUCKY_CAT", "KNIGHT"]), ["LUCKY_CAT", "KNIGHT"]);
  // 출석·AI 전용·모습만·스파이 자신은 못 훔침
  assert.deepEqual(spyLoot(["PANDA", "ORACLE", "PINK_CAT", "SPY_CAT", "NEW_YEAR", "HAMSTER"]), []);
  assert.deepEqual(spyLoot(["PIRATE", "PIRATE", "SPACE", "DRAGON"]), ["PIRATE", "SPACE"]);
  assert.deepEqual(cleanLoot(["NINJA_CAT", 3, null]), ["NINJA_CAT"]);
  assert.deepEqual(cleanLoot("CROWN"), []);
});

test("new cats: prices", () => {
  assert.deepEqual(["YARN_CAT", "BOX_CAT", "NIGHT_CAT", "NINE_CAT"].map((k) => COSMETIC_SKINS[k]), [1000, 1500, 2000, 3000]);
});

test("yarn cat: 2 a split, max 20 a day", () => {
  assert.equal(yarnCoins(0), 2);
  assert.equal(yarnCoins(18), 2);
  assert.equal(yarnCoins(19), 1);
  assert.equal(yarnCoins(YARN_DAILY_MAX), 0);
});

test("box cat: keeps the wrap half the time, 2 times a day", () => {
  assert.equal(boxSave(0, 0.49), true);
  assert.equal(boxSave(0, 0.5), false);
  assert.equal(BOX_DAILY_MAX, 2);
  assert.equal(boxSave(1, 0.1), true);
  assert.equal(boxSave(BOX_DAILY_MAX, 0.1), false);
});

test("night cat: 8 a win from 21:00 to 03:00 local, max 40 a day", () => {
  const at = (h: number) => Date.UTC(2026, 11, 17, h, 30);
  // 한국(UTC+9): UTC 12시 = 21시 반 (밤), UTC 18시 = 새벽 3시 반 (아님)
  assert.equal(isNight(at(12), 540), true);
  assert.equal(isNight(at(17), 540), true);
  assert.equal(isNight(at(18), 540), false);
  assert.equal(isNight(at(11), 540), false);
  // 시간대가 없거나 이상하면 한국 시간
  assert.equal(isNight(at(12), undefined), true);
  assert.equal(isNight(at(12), 9999), true);
  // 뉴욕(UTC−5): UTC 2시 = 21시 반
  assert.equal(isNight(at(2), -300), true);
  assert.equal(isNight(at(12), -300), false);
  assert.equal(nightCoins(at(13), 540, 0), 8);
  assert.equal(nightCoins(at(13), 540, 36), 4);
  assert.equal(nightCoins(at(13), 540, NIGHT_DAILY_MAX), 0);
  assert.equal(nightCoins(at(5), 540, 0), 0);
  assert.equal(cleanTz(330), 330);
  assert.equal(cleanTz(1.5), null);
  assert.equal(cleanTz("540"), null);
});

test("nine-lives cat: 9 lives a week", () => {
  assert.equal(NINE_LIVES, 9);
  assert.equal(livesLeft(undefined, undefined, "2026-12"), NINE_LIVES);
  assert.equal(livesLeft("2026-12", 4, "2026-12"), 5);
  assert.equal(livesLeft("2026-12", 12, "2026-12"), 0);
  assert.equal(livesLeft("2026-11", 9, "2026-12"), 9);
  // 매달 1일 0시(한국 시간)에 다시 채워짐
  assert.equal(monthKey(Date.UTC(2026, 10, 30, 14, 59)), "2026-11"); // 11/30 23:59 KST
  assert.equal(monthKey(Date.UTC(2026, 10, 30, 15, 0)), "2026-12"); // 12/1 00:00 KST
  assert.equal(monthKey(Date.UTC(2026, 11, 31, 15, 0)), "2027-01"); // 2027/1/1 00:00 KST
});

test("spy cat: can steal the new in-game cat effects, not the nine lives", () => {
  assert.deepEqual(spyLoot(["NINE_CAT", "BOX_CAT", "YARN_CAT"]), ["BOX_CAT", "YARN_CAT"]);
  assert.deepEqual(spyLoot(["NIGHT_CAT"]), ["NIGHT_CAT"]);
});
