import { test } from "node:test";
import assert from "node:assert/strict";
import { appleNotificationAction, playVoidedUrl, purchaseDocId, refundDeduction } from "../src/refunds";

test("purchase doc id keeps the old format", () => {
  assert.equal(purchaseDocId("abc.DEF-1_2:x"), "abc_DEF-1_2_x");
  assert.equal(purchaseDocId("a.b", "onestore_"), "onestore_a_b");
  assert.equal(purchaseDocId("x".repeat(2000)).length, 1400);
});

test("voided purchases url", () => {
  const u = new URL(playVoidedUrl("com.softrime.bubble", 1700000000000, "next+page"));
  assert.equal(u.pathname, "/androidpublisher/v3/applications/com.softrime.bubble/purchases/voidedpurchases");
  assert.equal(u.searchParams.get("startTime"), "1700000000000");
  assert.equal(u.searchParams.get("token"), "next+page");
  assert.equal(new URL(playVoidedUrl("p", 1)).searchParams.has("token"), false);
});

test("refund takes back points, never below zero", () => {
  assert.deepEqual(refundDeduction(1000, 5000), { deduct: 1000, shortfall: 0 });
  assert.deepEqual(refundDeduction(2000, 300), { deduct: 300, shortfall: 1700 });
  assert.deepEqual(refundDeduction(1000, -5), { deduct: 0, shortfall: 1000 });
  assert.deepEqual(refundDeduction(0, 100), { deduct: 0, shortfall: 0 });
});

test("app store notification types", () => {
  assert.equal(appleNotificationAction("REFUND"), "revoke");
  assert.equal(appleNotificationAction("REVOKE"), "revoke");
  assert.equal(appleNotificationAction("REFUND_REVERSED"), "restore");
  assert.equal(appleNotificationAction("CONSUMPTION_REQUEST"), null);
  assert.equal(appleNotificationAction(undefined), null);
});
