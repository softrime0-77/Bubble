// 🪪 닉네임 중복 정리 + 닉네임 장부(names) 채우기 (몇 번 돌려도 안전)
// - names/{nameKey} → { uid, name } : 대소문자·띄어쓰기 무시 (functions/src/catalog.ts nameKey)
// - 먼저 가입한 사람(createdAt 작은 쪽)이 닉네임을 그대로 가짐
// - 나중에 가입한 사람은 뒤에 숫자를 붙임 (민수 → 민수2, 다 차 있으면 랜덤 4자리)
// - 바뀐 사람은 이번 주 주간 랭킹 이름도 바꾸고 adminLogs에 남김
//
// 사용: node tools/migrate/names.mjs            → 실제로 정리 (배포 워크플로가 돌림)
//       node tools/migrate/names.mjs --dry-run  → 바뀔 것만 보여줌
// ※ functions에서 npm run build(또는 npm test)를 먼저 해야 함 (lib/src/catalog.js)
// 인증: GOOGLE_APPLICATION_CREDENTIALS (Actions에서는 google-github-actions/auth가 설정)
import { createRequire } from "node:module";
const require = createRequire(new URL("../../functions/package.json", import.meta.url));
const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { nameKey, nameCandidates, withSuffix } = require("./lib/src/catalog.js");
const { weekKey } = require("./lib/src/rewards.js");

const dry = process.argv.includes("--dry-run");
initializeApp({ credential: applicationDefault(), projectId: "bubble-422ef" });
const db = getFirestore();

// 지금 장부: key → uid
const owner = new Map();
for (const d of (await db.collection("names").get()).docs) owner.set(d.id, d.get("uid"));

// 먼저 가입한 사람부터 (createdAt 없으면 맨 앞, 같으면 uid 순)
const users = (await db.collection("users").select("name", "createdAt").get()).docs
  .filter((d) => typeof d.get("name") === "string" && d.get("name").trim() !== "")
  .sort((a, b) => ((a.get("createdAt") ?? 0) - (b.get("createdAt") ?? 0)) || (a.id < b.id ? -1 : 1));

const week = weekKey(Date.now());
let claimed = 0;
let renamed = 0;
for (const u of users) {
  const name = u.get("name");
  const key = nameKey(name);
  const who = owner.get(key);
  if (who === u.id) continue; // 이미 장부에 있음
  if (who === undefined) {
    owner.set(key, u.id);
    claimed++;
    if (!dry) await db.collection("names").doc(key).set({ uid: u.id, name, at: Date.now() });
    continue;
  }
  // 다른 사람이 먼저 가진 닉네임 → 비어 있는 이름으로
  const free = nameCandidates(name, Math.random).find((c) => !owner.has(nameKey(c)))
    ?? withSuffix(name, String(Date.now()).slice(-6));
  owner.set(nameKey(free), u.id);
  renamed++;
  console.log(`  ${u.id}: "${name}" → "${free}"   (먼저 가입: ${who})`);
  if (dry) continue;
  const batch = db.batch();
  batch.update(u.ref, { name: free });
  batch.set(db.collection("names").doc(nameKey(free)), { uid: u.id, name: free, at: Date.now() });
  batch.set(db.collection("adminLogs").doc(), { by: "tools/migrate/names", uid: u.id, action: "rename", before: name, after: free, at: Date.now() });
  await batch.commit();
  await db.collection("weekly").doc(week).collection("rows").doc(u.id).update({ name: free }).catch(() => undefined);
}
console.log(`${dry ? "[미리보기] " : ""}회원 ${users.length}명 · 장부에 새로 올림 ${claimed} · 겹쳐서 이름 바꿈 ${renamed}`);
