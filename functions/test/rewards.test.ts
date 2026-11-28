import { test } from "node:test";
import assert from "node:assert/strict";
import { completesAll, dailyMissions, MISSION_IDS, missionProgress, nextStreak, potionAdsToday, prevDay, weekEndsAt, weekKey, weeklyCoins } from "../src/rewards";

test("prevDay crosses month and year", () => {
  assert.equal(prevDay("2026-03-01"), "2026-02-28");
  assert.equal(prevDay("2027-01-01"), "2026-12-31");
});

test("check-in streak continues, wraps after 7, resets after a gap", () => {
  assert.equal(nextStreak(undefined, undefined, "2026-11-21"), 1);
  assert.equal(nextStreak("2026-11-21", 3, "2026-11-21"), null);
  assert.equal(nextStreak("2026-11-20", 3, "2026-11-21"), 4);
  assert.equal(nextStreak("2026-11-20", 7, "2026-11-21"), 1);
  assert.equal(nextStreak("2026-11-18", 5, "2026-11-21"), 1);
});

test("mission progress resets on a new day", () => {
  const today = "2026-11-21";
  assert.deepEqual(missionProgress({ missionDay: today, mPlay: 2, mWin: 1, mRandom: 0 }, today, { play: 1, win: 1, random: 1 }),
    { missionDay: today, mPlay: 3, mWin: 2, mRandom: 1 });
  assert.deepEqual(missionProgress({ missionDay: "2026-11-20", mPlay: 9 }, today, { play: 1, win: 0, random: 0 }),
    { missionDay: today, mPlay: 1, mWin: 0, mRandom: 0, mGift: 0, mClaimed: [] });
});

test("weekly ranking coins", () => {
  assert.deepEqual([1, 2, 3, 4, 10, 11, 100, 101].map(weeklyCoins), [1000, 700, 500, 300, 300, 100, 100, 0]);
});

test("weekKey uses ISO weeks in Korean time", () => {
  assert.equal(weekKey(Date.UTC(2026, 10, 23, 0, 0)), "2026-W48"); // 월요일 09:00 KST
  assert.equal(weekKey(Date.UTC(2026, 10, 22, 14, 59)), "2026-W47"); // 일요일 23:59 KST
  assert.equal(weekKey(Date.UTC(2027, 0, 1, 3)), "2026-W53"); // 2027-01-01 금요일은 2026년 53주
});

test("weekEndsAt is next Monday 00:00 KST", () => {
  const mon = Date.UTC(2026, 10, 22, 15, 0); // 2026-11-23 월요일 00:00 KST
  assert.equal(weekEndsAt(mon), mon + 7 * 86_400_000);
  assert.equal(weekEndsAt(mon - 1), mon); // 일요일 23:59:59 KST
  assert.equal(weekEndsAt(Date.UTC(2026, 10, 26, 3)), mon + 7 * 86_400_000); // 목요일 낮
  assert.equal(weekKey(weekEndsAt(mon) - 1), weekKey(mon));
  assert.equal(weekKey(weekEndsAt(mon)), "2026-W49");
});

test("potion ads per day", () => {
  assert.equal(potionAdsToday({ potionAdDay: "2026-11-21", potionAds: 2 }, "2026-11-21"), 2);
  assert.equal(potionAdsToday({ potionAdDay: "2026-11-20", potionAds: 3 }, "2026-11-21"), 0);
});

test("daily missions: 3 of 4, stable for the day, varies by day", () => {
  const a = dailyMissions("abc", "2026-11-28");
  assert.equal(a.length, 3);
  assert.deepEqual(dailyMissions("abc", "2026-11-28"), a);
  assert.ok(a.every((m) => MISSION_IDS.includes(m)));
  // "abc2026-11-28" 글자 코드 합 % 4 번째가 빠짐 (앱과 같은 식인지 확인용 고정값)
  let sum = 0; for (const ch of "abc2026-11-28") sum += ch.charCodeAt(0);
  assert.equal(a.includes(MISSION_IDS[sum % 4]), false);
  const days = new Set(["2026-11-28", "2026-11-29", "2026-11-30", "2026-12-01"].map((d) => dailyMissions("abc", d).join()));
  assert.ok(days.size > 1);
});

test("all-missions bonus only on the last claim", () => {
  const t = ["PLAY3", "WIN2", "GIFT3"];
  assert.equal(completesAll(t, ["PLAY3"], "WIN2"), false);
  assert.equal(completesAll(t, ["PLAY3", "WIN2"], "GIFT3"), true);
  assert.equal(completesAll(t, ["PLAY3", "WIN2", "GIFT3"], "GIFT3"), false);
});

test("gift progress counts and survives battle updates", () => {
  const today = "2026-11-21";
  assert.equal(missionProgress({ missionDay: today, mGift: 1 }, today, { play: 0, win: 0, random: 0, gift: 2 }).mGift, 3);
  assert.equal("mGift" in missionProgress({ missionDay: today, mGift: 1 }, today, { play: 1, win: 0, random: 0 }), false);
});
