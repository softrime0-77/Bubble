import { test } from "node:test";
import assert from "node:assert/strict";
import { cleanDays, cleanPendingGifts, pendingTotal, giftTargets, canChallenge, cleanRecent, incomingOverflow, isOnline, isOnlineBySavedAt, isUid, lastSeen, MAX_INCOMING, ONLINE_WINDOW_MS, pushRecent, RECENT_SIZE } from "../src/social";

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

import { blockedEither, blockedOverflow, cleanReason, MAX_BLOCKED } from "../src/social";

test("blockedEither: either side blocking stops the pair", () => {
  assert.equal(blockedEither("a", { b: 1 }, "b", {}), true);
  assert.equal(blockedEither("a", {}, "b", { a: 1 }), true);
  assert.equal(blockedEither("a", { c: 1 }, "b", { d: 1 }), false);
});

test("cleanReason accepts only known reasons", () => {
  assert.equal(cleanReason("name"), "name");
  assert.equal(cleanReason("cheat"), "cheat");
  assert.equal(cleanReason("spam!"), null);
  assert.equal(cleanReason(3), null);
});

test("blockedOverflow drops the oldest when the list is full", () => {
  const full: Record<string, number> = {};
  for (let i = 0; i < MAX_BLOCKED; i++) full[`u${i}`] = i;
  assert.deepEqual(blockedOverflow(full, "new"), ["u0"]);
  assert.deepEqual(blockedOverflow({ a: 1 }, "b"), []);
  assert.deepEqual(blockedOverflow(full, "u5"), []);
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

test("마지막 접속: seenAt과 접속 신호 중 늦은 쪽, 둘 다 없으면 null", () => {
  assert.equal(lastSeen(1000, 2000), 2000);
  assert.equal(lastSeen(3000, 0), 3000); // 앱을 내려 접속 신호가 0이어도 서버 기록이 남음
  assert.equal(lastSeen(undefined, 500), 500);
  assert.equal(lastSeen(undefined, 0), null);
  assert.equal(lastSeen("x", null), null);
});

test("admin online list: uses the server save time, not the phone clock", () => {
  const now = 1_800_000_000_000;
  // 휴대폰 시계가 하루 느려도 방금 저장됐으면 접속 중
  assert.equal(isOnlineBySavedAt(now - 86_400_000, now - 1000, now), true);
  // 시계가 빨라도 신호가 끊긴 지 오래면 아님
  assert.equal(isOnlineBySavedAt(now + 86_400_000, now - ONLINE_WINDOW_MS, now), false);
  // 앱을 내려놓음(0) · 신호 없음
  assert.equal(isOnlineBySavedAt(0, now - 1000, now), false);
  assert.equal(isOnlineBySavedAt(undefined, undefined, now), false);
});
