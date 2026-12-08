import { test } from "node:test";
import assert from "node:assert/strict";
import { oldWeeks, ssvFresh, SSV_MAX_AGE_MS, AD_REWARD_KEEP_MS } from "../src/cleanup";

test("oldWeeks keeps this week and the last four", () => {
  const now = Date.UTC(2026, 11, 8, 3); // 2026-12-08 (W50)
  const keys = ["2026-W40", "2026-W45", "2026-W46", "2026-W47", "2026-W49", "2026-W50", "2025-W52", "junk"];
  assert.deepEqual(oldWeeks(keys, now), ["2026-W40", "2026-W45", "2025-W52"]);
});

test("ssvFresh rejects old, missing and far-future callbacks", () => {
  const now = Date.UTC(2026, 11, 8);
  assert.equal(ssvFresh(now - 60_000, now), true);
  assert.equal(ssvFresh(now - SSV_MAX_AGE_MS - 1, now), false);
  assert.equal(ssvFresh(0, now), false);
  assert.equal(ssvFresh(NaN, now), false);
  assert.equal(ssvFresh(now + 2 * 86_400_000, now), false);
});

test("ad reward records outlive the SSV window", () => {
  assert.ok(AD_REWARD_KEEP_MS > SSV_MAX_AGE_MS);
});
