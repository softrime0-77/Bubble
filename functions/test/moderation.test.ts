import { test } from "node:test";
import assert from "node:assert/strict";
import { cleanResolution, groupReports, placeholderName, ReportDoc } from "../src/moderation";

const r = (reporter: string, target: string, reason: string, at: number, extra: Partial<ReportDoc> = {}): ReportDoc =>
  ({ reporter, target, targetName: `name-${target}-${at}`, reason, gameId: null, at, status: "open", ...extra });

test("groups open reports by target, most reporters first", () => {
  const g = groupReports([
    r("a", "x", "name", 1),
    r("b", "x", "abuse", 5, { gameId: "g1" }),
    r("c", "y", "cheat", 9),
    r("d", "x", "name", 3, { gameId: "g1" }),
    r("e", "z", "name", 7, { status: "dismissed" }),
  ]);
  assert.deepEqual(g.map((x) => x.target), ["x", "y"]);
  assert.equal(g[0].reporters, 3);
  assert.deepEqual(g[0].reasons, { name: 2, abuse: 1 });
  assert.equal(g[0].lastAt, 5);
  assert.equal(g[0].targetName, "name-x-5"); // 가장 최근 신고 때 닉네임
  assert.deepEqual(g[0].gameIds, ["g1"]);
});

test("same reporter counts once, ties go to the most recent", () => {
  const g = groupReports([r("a", "x", "name", 1), r("a", "x", "other", 2), r("b", "y", "name", 3)]);
  assert.deepEqual(g.map((x) => [x.target, x.reporters]), [["y", 1], ["x", 1]]);
});

test("placeholder names and resolutions", () => {
  assert.equal(placeholderName(0), "Player0000");
  assert.equal(placeholderName(0.1234), "Player1234");
  assert.equal(placeholderName(1), "Player9999");
  assert.equal(cleanResolution("banned"), "banned");
  assert.equal(cleanResolution("nope"), null);
});
