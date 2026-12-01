// 🧹 서버 초기화 ("출시 첫날"로 되돌리기, 관리자 계정 포함 모두 1000점부터)
// - Firebase 로그인 계정(Auth) 전부 삭제
// - Firestore 데이터 전부 삭제 (프로필·랭킹·친구·대전·탈퇴 기록·스타터팩 기록 등)
//   → 다시 가입하면 모두 신규 가입(1000점)으로 시작
// - 남기는 것: purchases · adRewards (결제/광고 영수증 중복 지급 방지 장부, 새 가입과 무관)
//
// 사용: node tools/reset/reset.mjs           → 미리보기 (아무것도 안 지움)
//       node tools/reset/reset.mjs --execute → 실제 삭제
// 인증: GOOGLE_APPLICATION_CREDENTIALS (Actions에서는 google-github-actions/auth가 설정)
import { createRequire } from "node:module";
const require = createRequire(new URL("../../functions/package.json", import.meta.url));
const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore } = require("firebase-admin/firestore");

const PROJECT = "bubble-422ef";
const KEEP = new Set(["purchases", "adRewards"]);
const execute = process.argv.includes("--execute");

initializeApp({ credential: applicationDefault(), projectId: PROJECT });
const auth = getAuth();
const db = getFirestore();

async function allUids() {
  const uids = [];
  let token;
  do {
    const page = await auth.listUsers(1000, token);
    for (const u of page.users) uids.push(u.uid);
    token = page.pageToken;
  } while (token);
  return uids;
}

const uids = await allUids();
const cols = await db.listCollections();
console.log(`프로젝트: ${PROJECT}`);
console.log(`로그인 계정: ${uids.length}개`);
for (const c of cols) {
  const n = (await c.count().get()).data().count;
  console.log(`  ${KEEP.has(c.id) ? "남김" : "삭제"}  ${c.id}: 문서 ${n}개`);
}

if (!execute) {
  console.log("\n미리보기만 했어요. 실제로 지우려면 --execute");
  process.exit(0);
}

for (let i = 0; i < uids.length; i += 1000) {
  const r = await auth.deleteUsers(uids.slice(i, i + 1000));
  console.log(`계정 삭제: 성공 ${r.successCount} · 실패 ${r.failureCount}`);
  for (const e of r.errors) console.log(`  실패 ${uids[i + e.index]}: ${e.error.message}`);
}
for (const c of cols) {
  if (KEEP.has(c.id)) continue;
  await db.recursiveDelete(c);
  console.log(`삭제 완료: ${c.id}`);
}
const left = (await allUids()).length;
console.log(`\n끝! 남은 로그인 계정: ${left}개`);
