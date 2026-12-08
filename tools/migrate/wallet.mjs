// 💰 쓸 수 있는 점수(wallet) 나누기 (몇 번 돌려도 안전)
// - users/{uid}.wallet 이 없으면 지금 점수(score)로 채움
//   (이제 상점·땅은 wallet에서만 빠지고, 계급·누적 랭킹 점수 score는 그대로)
// - 🌈 예전에 땅을 사서 score에서 100,000점이 빠진 사람은 score를 100,000점 돌려줌
//   (landRank: true 로 표시해서 한 번만. wallet은 그대로라 다시 쓸 수는 없음)
//
// 사용: node tools/migrate/wallet.mjs
// 인증: GOOGLE_APPLICATION_CREDENTIALS (Actions에서는 google-github-actions/auth가 설정)
import { createRequire } from "node:module";
const require = createRequire(new URL("../../functions/package.json", import.meta.url));
const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getFirestore, FieldPath } = require("firebase-admin/firestore");

const LAND_PRICE = 100_000; // functions/src/catalog.ts LAND_PRICE와 같게
const START_SCORE = 1000;

initializeApp({ credential: applicationDefault(), projectId: "bubble-422ef" });
const db = getFirestore();
const users = db.collection("users");

// 1) 땅 주인 점수 돌려주기: 트랜잭션으로 한 명씩 (몇 명 안 됨)
const owners = await users.where("land", "==", true).get();
let restored = 0;
for (const d of owners.docs) {
  const done = await db.runTransaction(async (tx) => {
    const u = await tx.get(d.ref);
    if (u.get("landRank") === true) return false;
    const score = typeof u.get("score") === "number" ? u.get("score") : START_SCORE;
    // wallet이 아직 없으면 지금 점수(땅값이 빠진 값)가 쓸 수 있는 점수
    const wallet = typeof u.get("wallet") === "number" ? u.get("wallet") : score;
    tx.update(d.ref, { score: score + LAND_PRICE, wallet, landRank: true });
    return true;
  });
  if (done) restored++;
}
console.log(`땅 주인 ${owners.size}명 중 계급 점수 돌려줌 ${restored}명`);

// 2) wallet 채우기
const writer = db.bulkWriter();
writer.onWriteError((e) => {
  if (e.code === 9 /* FAILED_PRECONDITION: 그 사이 바뀜 */) return false;
  return e.failedAttempts < 3;
});
let last = null;
let seen = 0;
let filled = 0;
for (;;) {
  let q = users.orderBy(FieldPath.documentId()).select("score", "wallet").limit(500);
  if (last) q = q.startAfter(last);
  const page = await q.get();
  if (page.empty) break;
  for (const d of page.docs) {
    seen++;
    if (typeof d.get("wallet") !== "number") {
      const score = typeof d.get("score") === "number" ? d.get("score") : START_SCORE;
      // 읽은 뒤 바뀌었으면(그 사이 서버가 채움) 건너뜀
      writer.update(d.ref, { wallet: score }, { lastUpdateTime: d.updateTime });
      filled++;
    }
  }
  last = page.docs[page.docs.length - 1];
}
await writer.close();
console.log(`users: ${seen}개 중 wallet 채움 ${filled}개`);
console.log("완료");
