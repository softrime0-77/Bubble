import { test } from "node:test";
import assert from "node:assert/strict";
import { daysBack, saleDelta, storeOf, sumPaid, sumSales } from "../src/sales";

test("saleDelta: 음수·소수는 0·내림, 건수는 1", () => {
  assert.deepEqual(saleDelta(3, 50, 0), { qty: 3, orders: 1, coins: 50, score: 0 });
  assert.deepEqual(saleDelta(1, -5, 12.7), { qty: 1, orders: 1, coins: 0, score: 12 });
});

test("daysBack: 오늘 포함 거꾸로, 달·해 넘김", () => {
  assert.deepEqual(daysBack("2026-03-01", 3), ["2026-03-01", "2026-02-28", "2026-02-27"]);
  assert.deepEqual(daysBack("2027-01-01", 2), ["2027-01-01", "2026-12-31"]);
});

test("sumSales: 기간별로 합침, 망가진 값은 건너뜀", () => {
  const r = sumSales([
    { id: "2026-12-07", items: { DOG: { qty: 3, orders: 1, coins: 50, score: 0 }, POTION: { qty: 1, orders: 1, coins: 0, score: 50 } } },
    { id: "2026-12-02", items: { DOG: { qty: 1, orders: 1, coins: 20, score: 0 } } },
    { id: "2026-11-20", items: { DOG: { qty: 1, orders: 1, coins: 0, score: 20 } } },
    { id: "2026-01-01", items: { DOG: { qty: 2, orders: 2, coins: 40, score: "x" } } },
    { id: "2026-12-06", items: null },
  ], "2026-12-07");
  assert.deepEqual(r.today.DOG, { qty: 3, orders: 1, coins: 50, score: 0 });
  assert.equal(r.week.DOG.qty, 4);
  assert.equal(r.month.DOG.qty, 5);
  assert.deepEqual(r.all.DOG, { qty: 7, orders: 5, coins: 110, score: 20 });
  assert.equal(r.all.POTION.score, 50);
  assert.equal(r.week.POTION.qty, 1);
});

test("sumPaid: 한국 날짜로 기간 나눔, 환불·스토어 셈", () => {
  const kst = (s: string) => Date.parse(s + "+09:00");
  const r = sumPaid([
    { id: "abc", productId: "points_500", at: kst("2026-12-07T00:30:00"), revokedAt: null },
    { id: "apple_1", productId: "points_500", at: kst("2026-12-06T23:59:00"), revokedAt: 123 },
    { id: "onestore_x", productId: "remove_ads", at: kst("2026-10-01T12:00:00"), revokedAt: undefined },
    { id: "def", productId: undefined, at: undefined, revokedAt: null },
  ], "2026-12-07");
  assert.deepEqual(r.periods.today.points_500, { n: 1, refunded: 0 });
  assert.deepEqual(r.periods.week.points_500, { n: 2, refunded: 1 });
  assert.equal(r.periods.month.remove_ads, undefined);
  assert.deepEqual(r.periods.all.remove_ads, { n: 1, refunded: 0 });
  assert.equal(r.periods.all["?"].n, 1);
  assert.deepEqual(r.stores, { play: 2, apple: 1, onestore: 1 });
});

test("storeOf", () => {
  assert.equal(storeOf("apple_99"), "apple");
  assert.equal(storeOf("onestore_ab"), "onestore");
  assert.equal(storeOf("xyz"), "play");
});
