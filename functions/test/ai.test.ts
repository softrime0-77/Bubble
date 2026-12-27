import { test } from "node:test";
import assert from "node:assert/strict";
import { chooseMove } from "../src/ai";
import { applyMove, Board, winner } from "../src/game";

const board = (cat: [number, number], ham: [number, number]): Board => ({ cat, ham, catSplits: 3, hamSplits: 3 });

test("hard AI takes an immediate win", () => {
  const b = board([4, 0], [0, 1]);
  const m = chooseMove(b, "CAT", "HARD", () => 0.5);
  assert.equal(winner(applyMove(b, "CAT", m).board), "CAT");
});

test("AI always returns a legal move through full games", () => {
  for (let g = 0; g < 20; g++) {
    let b = board([1, 1], [1, 1]);
    let side: "CAT" | "HAMSTER" = "CAT";
    for (let turn = 0; turn < 200 && !winner(b); turn++) {
      const lv = (["EASY", "NORMAL", "HARD"] as const)[(g + turn) % 3];
      b = applyMove(b, side, chooseMove(b, side, lv)).board;
      side = side === "CAT" ? "HAMSTER" : "CAT";
    }
  }
});

test("easy AI usually goes easy: rarely pops a bubble it could pop", () => {
  let popped = 0;
  for (let i = 0; i < 2000; i++) {
    const m = chooseMove(board([4, 2], [3, 3]), "CAT", "EASY");
    if (applyMove(board([4, 2], [3, 3]), "CAT", m).board.ham.includes(0)) popped++;
  }
  // 봐주지 않으면 대부분 터뜨리는 판 (봐주기 60%)
  assert.ok(popped > 200 && popped < 900, `popped ${popped}`);
});
