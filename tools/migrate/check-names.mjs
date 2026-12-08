// 🔍 닉네임 검색 확인 (읽기만 함): 관리자 검색(adminFindUser)과 같은 조회를 모든 회원에 대해 해 봄
// - users where name == 닉네임 → 정확히 그 사람 1명이 나오는지
// - 닉네임 장부 names/{nameKey} → 그 사람 uid인지 (대소문자·띄어쓰기 다르게 쳐도 찾을 수 있는 근거)
// - 장부에만 있고 회원이 없는 닉네임(남은 찌꺼기)
// 사용: node tools/migrate/check-names.mjs   (functions에서 npm run build 먼저)
import { createRequire } from "node:module";
const require = createRequire(new URL("../../functions/package.json", import.meta.url));
const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { nameKey } = require("./lib/src/catalog.js");

initializeApp({ credential: applicationDefault(), projectId: "bubble-422ef" });
const db = getFirestore();
const users = (await db.collection("users").select("name").get()).docs;
const names = new Map((await db.collection("names").get()).docs.map((d) => [d.id, d.get("uid")]));

let ok = 0;
const bad = [];
for (const u of users) {
  const name = u.get("name");
  if (typeof name !== "string" || !name) { bad.push(`${u.id}: 닉네임 없음`); continue; }
  const hits = await db.collection("users").where("name", "==", name).limit(10).get();
  const owner = names.get(nameKey(name));
  if (hits.size !== 1 || hits.docs[0].id !== u.id) bad.push(`${u.id} "${name}": 검색 결과 ${hits.size}명`);
  else if (owner !== u.id) bad.push(`${u.id} "${name}": 장부 주인 ${owner ?? "없음"}`);
  else ok++;
}
const userIds = new Set(users.map((u) => u.id));
const orphan = [...names.entries()].filter(([, uid]) => !userIds.has(uid));
// 대소문자·띄어쓰기를 바꿔 쳐도 장부로 찾아지는지 몇 명 예시
for (const u of users.slice(0, 3)) {
  const n = u.get("name");
  const variant = n.toUpperCase().split("").join(" ");
  console.log(`  예시: "${variant}" → 장부 ${names.get(nameKey(variant)) === u.id ? "찾음" : "못 찾음"} (${n})`);
}
console.log(`회원 ${users.length}명 · 검색 정상 ${ok}명 · 문제 ${bad.length}명 · 장부 찌꺼기 ${orphan.length}개`);
for (const b of bad) console.log("  ⚠️ " + b);
for (const [k, uid] of orphan) console.log(`  🗑 ${decodeURIComponent(k.slice(2))} → ${uid}`);
