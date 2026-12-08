import { test } from "node:test";
import assert from "node:assert/strict";
import { nameCandidates, nameKey, withSuffix } from "../src/catalog";

test("name key ignores case and spaces", () => {
  assert.equal(nameKey("Minsu"), nameKey("minsu"));
  assert.equal(nameKey("min su"), nameKey("Min Su"));
  assert.equal(nameKey("민수"), nameKey(" 민 수 "));
  assert.notEqual(nameKey("민수"), nameKey("민수2"));
  // 문서 ID로 쓸 수 없는 글자(/ . ..)도 안전하게
  assert.ok(!nameKey("a/b").includes("/"));
  assert.ok(nameKey("..").startsWith("n_"));
});

test("suffix keeps names within 12 characters", () => {
  assert.equal(withSuffix("민수", "2"), "민수2");
  assert.equal(withSuffix("abcdefghijkl", "2"), "abcdefghijk2");
  assert.equal(withSuffix("abcdefghijkl", "4821"), "abcdefgh4821");
});

test("candidates try the name, then 2-9, then random 4 digits", () => {
  const c = nameCandidates("Player", () => 0.5);
  assert.equal(c[0], "Player");
  assert.equal(c[1], "Player2");
  assert.equal(c[8], "Player9");
  assert.equal(c[9], "Player5500");
  assert.equal(new Set(c).size, c.length);
});
