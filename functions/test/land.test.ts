import { test } from "node:test";
import assert from "node:assert/strict";
import { LAND_HARVEST_COINS, LAND_PRICE, landCheck, landHarvest } from "../src/catalog";

test("land costs 50,000 score and can be bought once", () => {
  assert.equal(LAND_PRICE, 50_000);
  assert.equal(landCheck(undefined, 50_000), "ok");
  assert.equal(landCheck(false, 250_000), "ok");
  assert.equal(landCheck(undefined, 49_999), "short");
  assert.equal(landCheck(true, 500_000), "owned");
});

test("land owners harvest 15 points at every check-in", () => {
  assert.equal(LAND_HARVEST_COINS, 15);
  assert.equal(landHarvest(true), 15);
  assert.equal(landHarvest(false), 0);
  assert.equal(landHarvest(undefined), 0);
  assert.equal(landHarvest("yes"), 0);
});
