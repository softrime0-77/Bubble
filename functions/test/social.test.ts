import { test } from "node:test";
import assert from "node:assert/strict";
import { cleanDays, cleanPendingGifts, pendingTotal, giftTargets, canChallenge, cleanRecent, incomingOverflow, isOnline, isUid, MAX_INCOMING, ONLINE_WINDOW_MS, pushRecent, RECENT_SIZE } from "../src/social";

const e = (n: number) => ({ gameId: `g${n}`, uid: `u${n}`, name: `P${n}`, won: n % 2 === 0, at: n });

test("recent keeps the newest five games, newest first", () => {
  let list: unknown = undefined;
  for (let i = 1; i <= 7; i++) list = pushRecent(list, e(i));
  const r = list as ReturnType<typeof pushRecent>;
  assert.equal(r.length, RECENT_SIZE);
  assert.deepEqual(r.map((x) => x.gameId), ["g7", "g6", "g5", "g4", "g3"]);
});

test("recent does not duplicate the same game", () => {
  const r = pushRecent(pushRecent([], e(1)), e(1));
  assert.equal(r.length, 1);
});

test("cleanRecent drops broken rows", () => {
  assert.deepEqual(cleanRecent([null, { uid: "x" }, 3, e(1)]).map((x) => x.gameId), ["g1"]);
  assert.deepEqual(cleanRecent("nope"), []);
});

test("online window", () => {
  const now = 10_000_000;
  assert.equal(isOnline(now - 1000, now), true);
  assert.equal(isOnline(now - ONLINE_WINDOW_MS, now), false);
  assert.equal(isOnline(0, now), false);
  assert.equal(isOnline(undefined, now), false);
});

test("incoming requests overflow drops the oldest", () => {
  const m: Record<string, number> = {};
  for (let i = 0; i < MAX_INCOMING; i++) m[`u${i}`] = i;
  assert.deepEqual(incomingOverflow(m, "new"), ["u0"]);
  assert.deepEqual(incomingOverflow(m, "u3"), []);
  assert.deepEqual(incomingOverflow({ a: 1 }, "b"), []);
});

test("can challenge friends and recent opponents only", () => {
  assert.equal(canChallenge({ f: 1 }, [], "f"), true);
  assert.equal(canChallenge({}, [e(1)], "u1"), true);
  assert.equal(canChallenge({}, [e(1)], "stranger"), false);
});

test("uid check", () => {
  assert.equal(isUid("abcDEF123"), true);
  assert.equal(isUid("a/b"), false);
  assert.equal(isUid(""), false);
  assert.equal(isUid(5), false);
});

test("gift once per friend per day", () => {
  const friends = { a: 1, b: 2, c: 3 };
  const gave = { a: "2026-11-28", b: "2026-11-27" };
  assert.deepEqual(giftTargets(friends, gave, "2026-11-28").sort(), ["b", "c"]);
  assert.deepEqual(giftTargets(friends, gave, "2026-11-28", "a"), []);
  assert.deepEqual(giftTargets(friends, gave, "2026-11-28", "c"), ["c"]);
  assert.deepEqual(giftTargets(friends, gave, "2026-11-28", "stranger"), []);
  assert.deepEqual(cleanDays({ a: "x", b: 3 }), { a: "x" });
});

test("받을 선물: 이상한 값은 버리고 합계를 셈", () => {
  const m = cleanPendingGifts({
    a: { name: "토끼", points: 10, at: 5 },
    b: { name: "곰", points: 20, at: 7 },
    c: { name: "X", points: 0 },
    d: { points: -5 },
    e: "oops",
    f: { points: 10 },
  });
  assert.deepEqual(Object.keys(m).sort(), ["a", "b", "f"]);
  assert.equal(m.f.name, "Player");
  assert.equal(pendingTotal(m), 40);
  assert.deepEqual(cleanPendingGifts(null), {});
});
