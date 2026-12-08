// 🧸 산 캐릭터(유료 스킨) 되돌리기: 한 사람의 skins를 비워서 "안 산 상태"로
// - users/{uid}.skins 비움, 장착 중인 게 유료 스킨이면 장착 해제, 쌍둥이 선택(twinPick) 지움
// - 산 값(functions/src/catalog.ts COSMETIC_SKINS 가격)만큼 💰 상점 포인트로 돌려줌
//   (살 때 상점 포인트·점수가 각각 얼마 쓰였는지는 사람별로 남지 않아서, 전부 상점 포인트로)
//   ※ 먼저 functions에서 npm run build (워크플로가 해 줌)
// - 바꾼 기록은 adminLogs에 남김
//
// 사용: node tools/admin/reset-skins.mjs <이메일|uid|닉네임>            → 미리보기
//       node tools/admin/reset-skins.mjs <이메일|uid|닉네임> --execute  → 실제로 되돌림
// 인증: GOOGLE_APPLICATION_CREDENTIALS (Actions에서는 google-github-actions/auth가 설정)
import { createRequire } from "node:module";
const require = createRequire(new URL("../../functions/package.json", import.meta.url));
const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { COSMETIC_SKINS } = require("./lib/src/catalog.js");

const execute = process.argv.includes("--execute");
const who = process.argv.slice(2).find((a) => !a.startsWith("--"))?.trim();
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

const uid = await findUid(who);
const ref = users.doc(uid);
const result = await db.runTransaction(async (tx) => {
  const u = await tx.get(ref);
  if (!u.exists) throw new Error("프로필이 없어요");
  const skins = Array.isArray(u.get("skins")) ? u.get("skins") : [];
  const equipped = u.get("equipped") ?? null;
  const refund = skins.reduce((sum, s) => sum + (COSMETIC_SKINS[s] ?? 0), 0);
  const coins = typeof u.get("coins") === "number" ? u.get("coins") : 0;
  const info = { name: u.get("name") ?? "", skins, equipped, refund, coins };
  if (!execute || skins.length === 0) return info;
  const change = { skins: [], twinPick: FieldValue.delete(), coins: coins + refund };
  if (equipped !== null && skins.includes(equipped)) change.equipped = null;
  tx.update(ref, change);
  tx.set(db.collection("adminLogs").doc(), {
    by: "tools/admin/reset-skins", uid, before: { skins, equipped, twinPick: u.get("twinPick") ?? null, coins },
    after: { skins: [], equipped: change.equipped === null ? null : equipped, coins: coins + refund }, refund, at: Date.now(),
  });
  return info;
});

console.log(`사용자: ${result.name} (${uid})`);
console.log(`산 캐릭터 ${result.skins.length}개: ${result.skins.join(", ") || "(없음)"}`);
for (const s of result.skins) console.log(`  ${s}: ${COSMETIC_SKINS[s] ?? 0}`);
console.log(`장착 중: ${result.equipped ?? "(없음)"}`);
console.log(`돌려줄 포인트: 💰 ${result.refund} (지금 ${result.coins} → ${result.coins + result.refund})`);
if (result.skins.length === 0) console.log("\n되돌릴 캐릭터가 없어요.");
else if (!execute) console.log("\n미리보기만 했어요. 실제로 되돌리려면 confirm에 RESET 입력");
else console.log("\n끝! 산 캐릭터를 모두 안 산 상태로 되돌렸어요 (산 값은 💰 상점 포인트로 돌려줌)");
