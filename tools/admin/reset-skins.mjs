// 🧸 산 캐릭터(유료 스킨)·🚩 땅 되돌리기: 한 사람이 산 것을 "안 산 상태"로 (전부 또는 고른 것만)
// - 고른 캐릭터를 users/{uid}.skins에서 뺌, 장착 중이면 장착 해제,
//   쌍둥이 햄스터나 쌍둥이가 고른 캐릭터를 빼면 쌍둥이 선택(twinPick)도 지움
// - 🚩 땅: land를 없애고 살 때 빠진 점수를 그대로 돌려줌
//   지금 땅(landPaid 있음): 랭킹 점수(score)와 쓸 수 있는 점수(wallet)에 빠진 만큼
//   예전 땅(landPaid 없음, 10만 점을 wallet으로만 냄): wallet에 100,000
// - --sync-wallet: 쓸 수 있는 점수(wallet)를 랭킹 점수(score)와 같게 (환불 다음에)
// - 캐릭터는 산 값(functions/src/catalog.ts COSMETIC_SKINS 가격)만큼 💰 상점 포인트로 돌려줌
//   (살 때 상점 포인트·점수가 각각 얼마 쓰였는지는 사람별로 남지 않아서, 전부 상점 포인트로)
//   ※ 먼저 functions에서 npm run build (워크플로가 해 줌)
// - 바꾼 기록은 adminLogs에 남김
//
// 사용: node tools/admin/reset-skins.mjs <이메일|uid|닉네임>                       → 산 목록 보기 (미리보기)
//       node tools/admin/reset-skins.mjs <이메일|uid|닉네임> --skins=1,3          → 고른 것만 미리보기
//       node tools/admin/reset-skins.mjs <이메일|uid|닉네임> --skins=1,3 --execute → 고른 것만 되돌림
//       --skins 없이 --execute → 전부 되돌림
//   --skins: 목록 번호, 영문 ID(SANTA, LAND), 한글 이름(산타 햄스터, 땅)을 쉼표로. "없음"이면 아무것도 환불 안 함
// 인증: GOOGLE_APPLICATION_CREDENTIALS (Actions에서는 google-github-actions/auth가 설정)
import { createRequire } from "node:module";
const require = createRequire(new URL("../../functions/package.json", import.meta.url));
const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { COSMETIC_SKINS, LAND_PRICE } = require("./lib/src/catalog.js");
import { readFileSync } from "node:fs";

// 한글 이름은 앱 카탈로그(Catalog.kt)에서: PINK_CAT("핑크 햄스터", ...
const KO = {};
const kt = readFileSync(new URL("../../app/src/main/java/com/bubble/game/game/Catalog.kt", import.meta.url), "utf8");
for (const m of kt.matchAll(/^\s*([A-Z_]+)\("([^"]+)"/gm)) KO[m[1]] ??= m[2];
const LAND = "LAND";
KO[LAND] = "🚩 우리 땅";
const ALIASES = { [LAND]: ["땅", "우리땅", "land"] };
const OLD_LAND_PRICE = 100_000; // landPaid 없는 예전 땅값 (wallet에서만 빠졌음)
const landPaidOf = (u) => {
  const lp = u.get("landPaid");
  return lp && typeof lp.score === "number" ? { score: lp.score, wallet: typeof lp.wallet === "number" ? lp.wallet : 0 } : { score: 0, wallet: OLD_LAND_PRICE };
};
let landPaid = { score: 0, wallet: 0 };
const priceText = (id) => id === LAND ? `🏅 랭킹 ${landPaid.score} · 🎮 쓸 수 있는 ${landPaid.wallet}점` : `💰 ${COSMETIC_SKINS[id] ?? 0}`;
const label = (id) => `${KO[id] ?? id} (${id})`;
const norm = (x) => x.replace(/\s+/g, "").toLowerCase();

const execute = process.argv.includes("--execute");
const syncWallet = process.argv.includes("--sync-wallet");
const who = process.argv.slice(2).find((a) => !a.startsWith("--"))?.trim();
const pickArg = process.argv.find((a) => a.startsWith("--skins="))?.slice("--skins=".length).trim() ?? "";
if (!who) {
  console.error("누구인지 넣어 주세요: 이메일, uid, 또는 닉네임");
  process.exit(1);
}

initializeApp({ credential: applicationDefault(), projectId: "bubble-422ef" });
const db = getFirestore();
const users = db.collection("users");

async function findUid(q) {
  if (q.includes("@")) return (await getAuth().getUserByEmail(q)).uid;
  if ((await users.doc(q).get()).exists) return q;
  const byName = await users.where("name", "==", q).limit(2).get();
  if (byName.size > 1) throw new Error(`닉네임 "${q}"인 사람이 여러 명이에요. uid로 넣어 주세요`);
  if (byName.size === 1) return byName.docs[0].id;
  throw new Error(`"${q}" 사용자를 못 찾았어요`);
}

/** 고른 것(번호·ID·한글 이름) → 가진 스킨 ID. 비어 있으면 전부 */
function pick(owned, arg) {
  const parts = arg.split(",").map((x) => x.trim()).filter(Boolean);
  if (parts.length === 0) return [...owned];
  if (parts.length === 1 && ["없음", "none", "-"].includes(norm(parts[0]))) return [];
  const out = [];
  for (const p of parts) {
    const n = /^\d+$/.test(p) ? Number(p) : NaN;
    const id = n >= 1 && n <= owned.length ? owned[n - 1]
      : owned.find((s) => norm(s) === norm(p) || (KO[s] && norm(KO[s]) === norm(p)) || (ALIASES[s] ?? []).includes(norm(p)));
    if (!id) throw new Error(`"${p}"은(는) 산 것 목록에 없어요. 목록의 번호나 이름으로 넣어 주세요`);
    if (!out.includes(id)) out.push(id);
  }
  return out;
}

const uid = await findUid(who);
const ref = users.doc(uid);
const r = await db.runTransaction(async (tx) => {
  const u = await tx.get(ref);
  if (!u.exists) throw new Error("프로필이 없어요");
  const skins = Array.isArray(u.get("skins")) ? u.get("skins") : [];
  const equipped = u.get("equipped") ?? null;
  const twinPick = u.get("twinPick") ?? null;
  const coins = typeof u.get("coins") === "number" ? u.get("coins") : 0;
  const score = typeof u.get("score") === "number" ? u.get("score") : 1000;
  const wallet = typeof u.get("wallet") === "number" ? u.get("wallet") : score;
  const hasLand = u.get("land") === true;
  if (hasLand) landPaid = landPaidOf(u);
  const owned = hasLand ? [...skins, LAND] : skins;
  const chosen = owned.length ? pick(owned, pickArg) : [];
  if (pickArg === "" && !execute) console.log("⚠️ skins가 비어 있어서 전부 환불 대상이에요 (환불 없이 하려면 skins에 없음)");
  const chosenSkins = chosen.filter((s) => s !== LAND);
  const landBack = chosen.includes(LAND);
  const refund = chosenSkins.reduce((sum, s) => sum + (COSMETIC_SKINS[s] ?? 0), 0);
  const rankBack = landBack ? landPaid.score : 0;
  const walletBack = landBack ? landPaid.wallet : 0;
  const newScore = score + rankBack;
  const newWallet = syncWallet ? newScore : wallet + walletBack;
  const info = { name: u.get("name") ?? "", owned, equipped, coins, score, wallet, chosen, refund, rankBack, walletBack, newScore, newWallet };
  if (!execute || (chosen.length === 0 && newWallet === wallet)) return info;
  const left = skins.filter((s) => !chosen.includes(s));
  const change = { skins: left, coins: coins + refund, wallet: newWallet };
  if (rankBack) Object.assign(change, { score: newScore, scoreAt: Date.now() });
  if (landBack) Object.assign(change, { land: false, landAt: FieldValue.delete(), landPaid: FieldValue.delete() });
  if (equipped !== null && chosen.includes(equipped)) change.equipped = null;
  const twinHit = chosen.includes("TWIN") || (Array.isArray(twinPick) && twinPick.some((s) => chosen.includes(s)));
  if (twinPick !== null && twinHit) change.twinPick = FieldValue.delete();
  tx.update(ref, change);
  tx.set(db.collection("adminLogs").doc(), {
    by: "tools/admin/reset-skins", uid, refunded: chosen, refund, rankBack, walletBack, syncWallet,
    before: { skins, equipped, twinPick, coins, land: hasLand, score, wallet },
    after: {
      skins: left, equipped: "equipped" in change ? null : equipped, twinPick: twinHit ? null : twinPick, coins: coins + refund,
      land: hasLand && !landBack, score: newScore, wallet: newWallet,
    },
    at: Date.now(),
  });
  return info;
});

console.log(`사용자: ${r.name} (${uid})`);
console.log(`\n📋 산 것 ${r.owned.length}개`);
r.owned.forEach((s, i) => console.log(`  ${i + 1}. ${label(s)}  ${priceText(s)}${s === r.equipped ? "  ← 장착 중" : ""}${r.chosen.includes(s) ? "  ✅ 환불" : ""}`));
if (r.owned.length === 0) console.log("  (없음)");
else console.log(`\n환불할 것 ${r.chosen.length}개${pickArg ? "" : " (skins를 비워서 전부)"}: ${r.chosen.map(label).join(", ") || "(없음)"}`);
if (r.refund) console.log(`돌려줄 상점 포인트: 💰 ${r.refund} (지금 ${r.coins} → ${r.coins + r.refund})`);
if (r.rankBack) console.log(`돌려줄 랭킹 점수(땅값): 🏅 ${r.rankBack}`);
if (r.walletBack) console.log(`돌려줄 쓸 수 있는 점수(땅값): 🎮 ${r.walletBack}`);
if (syncWallet) console.log("쓸 수 있는 점수를 랭킹 점수와 같게 맞춰요");
console.log(`\n🏅 랭킹 점수: ${r.score} → ${r.newScore}`);
console.log(`🎮 쓸 수 있는 점수: ${r.wallet} → ${r.newWallet}`);
if (!execute) {
  console.log("\n미리보기만 했어요. 일부만 하려면 skins에 번호나 이름을 쉼표로 (예: 1,3 또는 산타 햄스터), 실제로 하려면 confirm에 RESET");
} else {
  console.log("\n끝! 위 내용대로 바꿨어요 (캐릭터 → 💰 상점 포인트, 땅 → 살 때 빠진 점수)");
}
