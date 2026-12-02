// 🏁 동점 순서용 시각 채우기 (몇 번 돌려도 안전: 없는 문서만 채움)
// - users/{uid}.scoreAt 이 없으면 가입 시각(createdAt, 없으면 0)으로
// - weekly/{주}/rows/{uid}.ptsAt 이 없으면 0으로
// 랭킹은 점수 높은 순 → 동점이면 scoreAt/ptsAt 작은 쪽(먼저 도달)이 위.
// Firestore는 정렬 필드가 없는 문서를 정렬 쿼리에서 빼므로, 예전 문서에 꼭 채워야 함.
//
// 사용: node tools/migrate/score-at.mjs
// 인증: GOOGLE_APPLICATION_CREDENTIALS (Actions에서는 google-github-actions/auth가 설정)
import { createRequire } from "node:module";
const require = createRequire(new URL("../../functions/package.json", import.meta.url));
const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getFirestore, FieldPath } = require("firebase-admin/firestore");

initializeApp({ credential: applicationDefault(), projectId: "bubble-422ef" });
const db = getFirestore();
const writer = db.bulkWriter();

async function fill(col, field, valueOf) {
  let last = null;
  let seen = 0;
  let filled = 0;
  for (;;) {
    let q = col.orderBy(FieldPath.documentId()).select(field, "createdAt").limit(500);
    if (last) q = q.startAfter(last);
    const page = await q.get();
    if (page.empty) break;
    for (const d of page.docs) {
      seen++;
      if (typeof d.get(field) !== "number") {
        writer.update(d.ref, { [field]: valueOf(d) });
        filled++;
      }
    }
    last = page.docs[page.docs.length - 1];
  }
  console.log(`${col.path}: ${seen}개 중 ${field} 채움 ${filled}개`);
}

await fill(db.collection("users"), "scoreAt", (d) => (typeof d.get("createdAt") === "number" ? d.get("createdAt") : 0));
// 주간 랭킹: 모든 주(주 문서가 따로 없어도 listDocuments로 찾음)
for (const w of await db.collection("weekly").listDocuments()) {
  await fill(w.collection("rows"), "ptsAt", () => 0);
}
await writer.close();
console.log("완료");
