import { test } from "node:test";
import assert from "node:assert/strict";
import { clockOf, isClock, lookSkin, turnLimitAgainst } from "../src/catalog";

test("⏱ 시계 햄스터 종류", () => {
  assert.deepEqual(["DOG", "SHEEP", "GIRAFFE"].map(isClock), [true, true, true]);
  assert.equal(isClock("KNIGHT"), false);
  assert.equal(isClock(null), false);
  assert.equal(isClock("toString"), false);
});

test("⏱ 적용 칸(clock)은 장착 캐릭터와 따로", () => {
  // 기사 햄스터 장착 + 큰 시계 햄스터 적용 → 둘 다
  assert.equal(clockOf("GIRAFFE", "KNIGHT", { GIRAFFE: 2 }), "GIRAFFE");
  assert.equal(lookSkin("KNIGHT", ["KNIGHT"]), "KNIGHT");
  assert.equal(turnLimitAgainst(clockOf("GIRAFFE", "KNIGHT", { GIRAFFE: 2 })), 8_000);
  // 다 썼으면 적용 안 됨
  assert.equal(clockOf("GIRAFFE", "KNIGHT", { GIRAFFE: 0 }), null);
  assert.equal(clockOf("GIRAFFE", "KNIGHT", {}), null);
  // 해제(null)하면 예전 장착이 남아 있어도 안 씀
  assert.equal(clockOf(null, "SHEEP", { SHEEP: 3 }), null);
});

test("⏱ 예전 데이터: clock 칸이 없으면 장착한 시계 햄스터를 적용으로 봄", () => {
  assert.equal(clockOf(undefined, "SHEEP", { SHEEP: 3 }), "SHEEP");
  assert.equal(clockOf(undefined, "KNIGHT", { SHEEP: 3 }), null);
  assert.equal(clockOf(undefined, null, undefined), null);
  // 시계 햄스터는 모습 칸(lookSkin)에 안 들어감
  assert.equal(lookSkin("SHEEP", []), null);
});
