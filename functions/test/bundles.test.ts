import { test } from "node:test";
import assert from "node:assert/strict";
import { ANIMALS, BOOST_PRICE, BUNDLES, bundlePrice, POTION_PRICE, WRAP_PRICE } from "../src/catalog";

test("animal prices and bundles", () => {
  assert.deepEqual([ANIMALS.DOG.price, ANIMALS.SHEEP.price, ANIMALS.GIRAFFE.price], [20, 40, 70]);
  assert.equal(bundlePrice("SHEEP", 3), 100);
  assert.equal(bundlePrice("DOG", 3), 50);
  assert.equal(bundlePrice("GIRAFFE", 3), 180);
  assert.equal(bundlePrice("GIRAFFE", 2), null);
});

test("potion bundles up to 10 with discounts", () => {
  assert.equal(bundlePrice("POTION", 1), POTION_PRICE);
  assert.equal(bundlePrice("POTION", 3), 135);
  assert.equal(bundlePrice("POTION", 5), 200);
  assert.equal(bundlePrice("POTION", 10), 350);
  assert.equal(bundlePrice("POTION", 11), null);
  assert.equal(bundlePrice("POTION", "3"), null);
  assert.equal(bundlePrice("POTION", 2.5), null);
});

test("bubble wrap costs 70 with the same discounts as revive potions", () => {
  assert.equal(WRAP_PRICE, 70);
  assert.equal(bundlePrice("WRAP", 1), 70);
  assert.equal(bundlePrice("WRAP", 3), 189);
  assert.equal(bundlePrice("WRAP", 5), 280);
  assert.equal(bundlePrice("WRAP", 10), 490);
  assert.equal(bundlePrice("WRAP", 2), null);
  // 할인율이 부활물약과 같음
  for (const q of [3, 5, 10]) {
    assert.equal(BUNDLES.WRAP[q] / (WRAP_PRICE * q), BUNDLES.POTION[q] / (POTION_PRICE * q));
  }
});

test("x3 boosters come in 1·3·5·10 bundles with the same discounts as revive potions", () => {
  assert.equal(bundlePrice("BOOST", 1), BOOST_PRICE);
  assert.equal(bundlePrice("BOOST", 3), 270);
  assert.equal(bundlePrice("BOOST", 5), 400);
  assert.equal(bundlePrice("BOOST", 10), 700);
  assert.equal(bundlePrice("BOOST", 2), null);
  for (const q of [3, 5, 10]) {
    assert.equal(BUNDLES.BOOST[q] / (BOOST_PRICE * q), BUNDLES.POTION[q] / (POTION_PRICE * q));
  }
});

test("bundles are always cheaper per item than buying one by one", () => {
  for (const [item, table] of Object.entries(BUNDLES)) {
    const one = table[1];
    for (const [q, price] of Object.entries(table)) {
      assert.ok(price <= one * Number(q), `${item} x${q}`);
    }
  }
});
