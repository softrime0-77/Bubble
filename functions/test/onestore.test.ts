import { test } from "node:test";
import assert from "node:assert/strict";
import { ONESTORE_HOST, oneStorePaid, oneStorePurchaseUrl, oneStoreTokenBody, oneStoreTokenUrl, validOneStoreToken } from "../src/onestore";

test("onestore API urls", () => {
  assert.equal(oneStoreTokenUrl(ONESTORE_HOST), "https://iap-apis.onestore.net/v7/oauth/token");
  assert.equal(
    oneStorePurchaseUrl(ONESTORE_HOST, "0001014175", "points_1000", "SANDBOXT000120004476"),
    "https://iap-apis.onestore.net/v7/apps/0001014175/purchases/inapp/products/points_1000/SANDBOXT000120004476",
  );
  const body = new URLSearchParams(oneStoreTokenBody("id", "a+b/c="));
  assert.equal(body.get("grant_type"), "client_credentials");
  assert.equal(body.get("client_id"), "id");
  assert.equal(body.get("client_secret"), "a+b/c=");
});

test("only completed purchases count", () => {
  assert.equal(oneStorePaid({ purchaseState: 0 }), true);
  assert.equal(oneStorePaid({ purchaseState: 1 }), false);
  assert.equal(oneStorePaid({}), false);
  assert.equal(oneStorePaid(null), false);
});

test("token check", () => {
  assert.equal(validOneStoreToken("SANDBOXT000120004476"), true);
  assert.equal(validOneStoreToken(""), false);
  assert.equal(validOneStoreToken("a/b"), false);
  assert.equal(validOneStoreToken("a b"), false);
  assert.equal(validOneStoreToken("x".repeat(1025)), false);
});
