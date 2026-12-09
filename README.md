# Bubble 냥햄대전 🐱🫧🐹

고양이와 햄스터가 비눗방울 속에서 겨루는 2인 턴제 안드로이드 게임입니다.
앱을 켜면 대기방(로비)이 나오고, **랜덤 매칭**으로 익명의 상대와 1:1 대결을 합니다. 이기면 점수가 올라가요.

| 로비 | 상점 | 게임 |
|---|---|---|
| <img src="docs/lobby_ranks.png" width="240"> | <img src="docs/shop.png" width="240"> | <img src="docs/game.png" width="240"> |

## 세계관 📜

구름 위 거대한 **고양이 왕국**에 살던 햄스터들이 "우리 땅을 갖고 싶다!"며 독립을 선언했고,
그렇게 고양이와 햄스터의 방울 대결이 시작됐어요. 처음 실행하거나 새로 가입하면 프롤로그 4컷이 한 번 나오고(건너뛰기 가능, 그다음 환영 팝업 → 튜토리얼),
로비의 **📜 이야기** 버튼으로 다시 볼 수 있어요. 최종 목표는 점수를 모아 상점의 **🌈 땅**을 사서 독립하는 것!

## 게임 규칙

- 고양이와 햄스터가 각자 방울(세트) 2개에 1마리씩 들고 시작합니다. 고양이가 먼저 둡니다.
- 내 차례에는 살아있는 내 방울 하나를 고르고, 그 방울의 마리 수만큼
  - ⚔️ **공격**: 상대의 살아있는 방울에 더하거나
  - 💪 **강화**: 내 다른 살아있는 방울에 더합니다.
- 방울이 **5마리 이상**이 되면 💥 펑 터져서 0마리가 됩니다.
- 0마리 방울은 공격도 강화도 할 수 없습니다. 살리는 방법은 **분할**뿐입니다.
  - ✂️ 한 방울이 짝수(2·4마리)이고 다른 방울이 0일 때 반씩 나눕니다 (4·0 → 2·2, 2·0 → 1·1).
  - 분할은 한 게임에 한 사람당 **최대 3번**. 화면에 남은 횟수(✂️ ●●● 3/3)가 보이고, 쓰면 -1이 떠오릅니다.
- 내 방울 2개가 모두 0이 되면 집니다.
- 온라인 대전은 한 턴 **20초**(상대가 동물을 쓰면 15·12·8초). 시간을 넘기거나 나가면 패배합니다.
- 점수: 처음 1000점, 랜덤 매칭 승리 +30점(+계급 보너스), 패배 -10점.
- 친구 대전: 승리 +30점, 패배 -10점 (계급 보너스·부스터 없음). 같은 친구와는 하루(한국 시간) 5판까지만 점수가 걸리고, 그 뒤는 점수 없는 친선전.
- 💬 대전 중 이모지: 👋 안녕! · ⏰ 빨리빨리~(상대 차례에만) · 👍 나이스! · 😱 으악! (사람끼리 온라인 대전만, 3초 쿨타임, 🔇 상대 이모지 끄기 가능)

## 계급

| 점수 | 계급 | 승리 보너스 | 배지 효과 |
|---|---|---|---|
| 1000 이하 | 🟫 흙 | 0% | 없음 |
| 1001~1400 | 🟠 구리 | +5% | 반짝이 2개 |
| 1401~2000 | ⚪ 은 | +10% | 반짝이 4개 + 빛 줄기 |
| 2001~4000 | 🟡 금 | +15% | 반짝이 6개 + 빛 줄기 + 광채 |
| 4001~7000 | 🔴 루비 | +20% | 붉은 반짝이 8개 + 더 큰 광채 |
| 7001~10000 | 🔷 사파이어 | +25% | 푸른 반짝이 11개 + 더 큰 광채 |
| 10001~20000 | 💎 다이아 I | +30% | 무지개로 흐르는 배지 + 무지개 반짝이 16개 + 큰 광채 |
| 20001~35000 | 💎 다이아 II | +33% | (다이아와 같음) |
| 35001~50000 | 💎 다이아 III | +36% | (다이아와 같음) |
| 50001~70000 | 🌸 핑크다이아 I | +40% | 분홍빛으로 흐르는 배지 + 빛 줄기 2개 + 하트·별 반짝이 24개 + 배지 둘레를 도는 별빛 + 숨쉬는 빛 고리 + 가장 큰 광채 |
| 70001~100000 | 🌸 핑크다이아 II | +43% | (핑크다이아와 같음) |
| 100001 이상 | 🌸 핑크다이아 III | +46% | (핑크다이아와 같음) |

승급하면 축하 화면이 나오고, 높은 계급일수록 반짝이가 더 많이, 크게 터집니다.
다이아·핑크다이아는 단계(I·II·III)마다 랜덤 매칭 승리 점수가 1점씩 올라가요 (39·40·41 / 42·43·44). 단계가 오르거나 내려가도 승급 축하·강등 안내가 나옵니다 (서버 `RANKS`, 앱 `Tier`).

### 계급·랭킹 점수로 사요
- **계급·랭킹 점수**(`score`): 대전·선물·출석 미션 보너스 등으로 오르내리고, **상점·땅에서 점수를 쓰면 여기서 빠져요.** 계급·승리 보너스·누적 랭킹·매칭은 모두 이 점수. 상점 위쪽에도 "내 점수"로 보임.
- 상점 물건: 💰 상점 포인트를 먼저 쓰고, 모자라는 만큼 랭킹 점수에서 빠져요. 🌈 땅은 랭킹 점수로만.
- 그래서 점수로 사면 계급이 내려갈 수 있어요.
- `wallet`(예전 "쓸 수 있는 점수")은 서버가 계속 같이 바꾸지만(0 밑으로는 안 내려감) 이제 살 수 있는지 판단에는 쓰지 않아요. 예전 문서는 `tools/migrate/wallet.mjs`로 이미 채웠어요 (2026-12 완료).

## 가입과 계정

- 첫 로그인 시 서버가 프로필을 만들고 환영 팝업을 띄웁니다. 시작 점수: 보통 **1000점**, 탈퇴 후 같은 구글 계정으로 재가입 **0점**, 관리자 계정도 **1000점**.
- 관리자 계정(`functions/src/index.ts`의 `ADMIN_EMAILS`)은 로비 위쪽에 **동시 접속자 수**(최근 2분 안에 접속 신호를 보낸 사용자)가 보입니다.
- 로그인 정보가 쓸모없어지면(탈퇴·서버 초기화로 계정 삭제, 재설치 때 안드로이드 백업이 예전 로그인을 되살림 등) 오류 대신 **로그아웃 → "로그인 정보가 만료됐어요"** 안내. 인터넷 문제는 "연결이 불안정해요"로 안내
- 🔥 출석·미션·친구 선물 보상 함수는 하루 한 번꼴로만 불려 늘 잠들어 있어서(콜드 스타트) 앱이 로비에 들어올 때 `{ warm: true }`로 미리 깨워 둠 (아무것도 안 바꾸고 바로 응답)

### 🛠 관리자: 신고 처리 · 이용 정지
로비의 🛠 관리자 창(관리자 계정만 보임):
- **🚩 신고 목록**: 처리 안 된 신고를 대상별로 (서로 다른 신고자 수 많은 순). 사유별 건수(닉네임·부정행위·비매너·기타), 최근 신고 시각, 신고 당시 닉네임, 로그인 이메일, 대전 중 신고면 대전 ID
  - **문제없음** → 신고만 처리 완료 · **✏️ 닉네임** → `Player####`로 바꿈 · **⛔ 정지**
- 닉네임으로 찾은 사람에게도 **✏️ 닉네임 초기화 · ⛔ 이용 정지 / ✅ 정지 풀기**
- **⛔ 정지**하면: 프로필에 `banned` 표시(가입 확인·랜덤 매칭·친구 대전·대전 요청을 바로 막음) + 로그인 계정 사용 중지 + 로그인 토큰 무효화 + 대기열·이번 주 주간 랭킹에서 제거, 주간 보상·랭킹 목록에서 빠짐. 같은 구글/Apple 계정으로 다시 가입도 못 함. 앱에는 "⛔ 이용이 정지된 계정이에요. 문의: …" 안내
- **정지 풀기**: 표시를 지우고 로그인 계정을 다시 켬 (지운 주간 점수는 돌아오지 않음)
- 새 신고가 들어오면 관리자 폰으로 🔔 푸시 (관리자 계정이 주간 탭에서 알림을 켜 둔 경우)
- 서버: `adminReports` · `adminResolveReports` · `adminRename` · `adminBan` (`functions/src/moderation.ts`), 모든 처리는 `adminLogs`에 기록

## AI 대전 점수

로그인한 상태의 AI 대전은 서버에서 진행되고(AI의 수도 서버가 둠) 점수가 걸립니다. 승패 기록에는 들어가지 않습니다.

| 난이도 | 승리 | 패배 | 내 턴 시간 |
|---|---|---|---|
| 쉬움 | +1 | 0 | 20초 |
| 보통 | +5 | -1 | 15초 |
| 어려움 | +10 | -2 | 8초 |

시간 안에 못 두면 패배 (서버가 서버 시계로 판정, 늦게 도착한 수는 거절). 게임 화면에는 남은 시간이 큰 숫자와 줄어드는 게이지로 보이고, 마지막 5초는 빨갛게 깜빡입니다.

로그인하지 않았으면 폰 안에서 점수 없이 연습합니다.

## 상점 (점수로 구매)

| 상품 | 가격 | 효과 |
|---|---|---|
| 💖 부활물약 | 50점 (3개 135 · 5개 200 · 10개 350) | 내 차례에 터진 방울 하나를 1마리로 살림. 한 판 최대 3번(랜덤 매칭은 1번), 쓸 때마다 1개 소모 (온라인 전용) |
| ×3 점수 부스터 | 100점 | 켜두면 랜덤 매칭에서 이길 때 얻는 점수(계급 보너스 포함) 3배 · 이긴 판에만 1개 사용, 지면 그대로 (AI 대전에는 안 씀) |
| ⏱ 작은 시계 햄스터 | 20점 (3개 50) | 소모품 · 그 판의 상대 턴 시간 20초 → 15초 |
| ⏱ 중간 시계 햄스터 | 40점 (3개 100) | 소모품 · 상대 턴 시간 → 12초 |
| ⏱ 큰 시계 햄스터 | 70점 (3개 180) | 소모품 · 상대 턴 시간 → 8초 |
| 🌈 땅 | 100,000점 | **계급·랭킹 점수로** 구매 (랭킹 점수에서 10만 점이 빠짐) (💰 상점 포인트는 결제로 살 수 있어서 사용 불가) · 계정당 1번 · 7컷 독립 엔딩(전용 BGM, 크레딧, 쿠키 영상), 칭호 "독립 햄스터", 랭킹 닉네임 앞에 🌈 · **독립 햄스터 특권**: 🌾 매일 출석 때 💰 +15 수확 · 🚩 공격한 방울에 무지개 깃발 · 🏳️ 대전 입장 때 무지개 카드와 깃발 |

⏱ 시계 햄스터는 **소모품**이고, 장착 캐릭터와 따로 **"적용"** 합니다 (한 번에 1개만). 적용해 둔 채 랜덤 매칭이 잡히면 1개를 쓰고 그 판에 상대 턴이 짧아지며, 장착한 캐릭터의 모습·효과(복햄이·기사 등)도 그대로 같이 나옵니다. 이기면 캐릭터 승리 효과 위에 시계 햄스터 효과(🦴 발자국 · ☁️ 구름 · 🍃 나뭇잎)가 한 겹 더 나옵니다. 다 쓰면 적용이 풀립니다 (AI·친구 대전에서는 쓰지 않음).

구매·장착·물약 사용은 모두 서버(Cloud Functions)가 점수와 보유 여부를 검사합니다.

## 서버 배포 버튼 (PC 없이)

저장소 **Actions → Deploy server → Run workflow** 한 번이면 서버(Functions + Firestore 규칙·색인)가 배포됩니다. 휴대폰 GitHub 앱에서도 됩니다.

처음 한 번만 설정:
1. [Google Cloud 콘솔 → IAM → 서비스 계정](https://console.cloud.google.com/iam-admin/serviceaccounts?project=bubble-422ef) → **서비스 계정 만들기** (이름 예: `github-deploy`)
2. 역할: **편집자(Editor)** 와 **서비스 계정 사용자(Service Account User)** 를 줍니다
3. 만든 계정 → **키 → 키 추가 → 새 키 만들기 → JSON** → 파일이 내려받아짐
4. GitHub 저장소 → Settings → Secrets and variables → Actions → **New repository secret**
   - 이름 `FIREBASE_SERVICE_ACCOUNT`, 값: 받은 JSON 파일 내용 전체
5. 받은 JSON 파일은 지우거나 안전한 곳에 보관 (이 키로 프로젝트를 바꿀 수 있음)

## 보상 · 수익

| 기능 | 내용 |
|---|---|
| 🎁 스타터팩 | 로비 카드에서 한 번: 🚀 ×3 부스터 3개 (켜진 상태로) + 💖 부활물약 3개 무료. 구글 계정(이메일)당 한 번, 탈퇴 후 재가입해도 다시 못 받음 (`claimStarterPack`, `starterPacks/{이메일 해시}`) |
| 📅 출석 체크 | 하루 한 번(한국 시간), 7일 주기 💰 20·20·30·30·50·50·100, 7일째 💖 부활물약 +1. 하루 빠지면 1일부터 |
| 🎯 일일 미션 | 4가지 중 매일 3가지가 나옴 (사람마다·날마다 다름): 대전 3판(💰20) · 2판 이기기(💰30) · 랜덤 매칭 1판(💰20) · 친구 3명에게 3점 선물(💰20). 3개 모두 받으면 **보너스 점수 +30**. AI 대전·점수 걸린 친구 대전도 셈 |
| 📅 주간 랭킹 | 로비 랭킹 카드의 **📅 주간** 탭 (기본). 이번 주(한국 시간 월요일 0시~) 대전으로 얻고 잃은 점수의 합으로 순위, 매주 0점부터 다시 시작. 랜덤 매칭 · 점수 걸린 친구 대전 · AI 대전만 셈 (상점·선물·출석·미션 보너스는 안 셈). 보상까지 남은 시간 · 내 순위 · 이대로 끝나면 받을 💰이 보임 (`weeklyRanking`, `weekly/{주}/rows/{uid}`) |
| 🏆 주간 랭킹 보상 | 매주 월요일 0시 5분(한국 시간) 지난주 **📅 주간 랭킹** TOP 100에게 💰: 1위 1000 · 2위 700 · 3위 500 · 4~10위 300 · 11~100위 100 (그 주 점수가 0점보다 많아야 함). 그 밖에 그 주 랜덤 매칭·점수 걸린 친구 대전을 1판 이상 한 사람은 **참여 보상 50** (AI 대전만 한 사람은 없음). 수백 명씩 나눠 지급하고, 중간에 멈춰도 다시 돌리면 이미 받은 사람은 건너뜀 (`weeklyRankingRewards`, Cloud Scheduler) |
| 🔔 마감 전 알림 | 매주 일요일 19시(한국 시간) 이번 주 대전한 사람에게 푸시 (`weeklyEndingPush`). 순위별 문구: 1~3위 "지키는 중" · 4~10위 "3위까지 +N점" · 11~100위 "10위까지 +N점" · 101~150위 "100위까지 +N점" · 그 밖 "마감 N시간 전". 앱 언어로 보냄, 주간 탭의 🔔 줄로 켜고 끔, 알림을 누르면 📅 주간 탭. 토큰은 `pushTokens/{uid}` (계정당 기기 하나, 서버 전용) |
| 🏆 누적 랭킹 | 처음부터 모은 점수(계급 점수) 순위. 보상은 없고 명예용 (예전 "랭킹") |
| 🧹 데이터 정리 | 매일 4시 37분(한국 시간) `cleanupOldData`: 1년 지난 대전 기록(`games`), 하루 지난 친구 대전방, 4주보다 오래된 주간 랭킹, 60일 지난 광고 보상 기록(`adRewards`)을 지움. 30일보다 오래된 광고 보상 콜백은 거절 |
| 🏁 동점 순위 | 누적·주간 랭킹 모두 점수가 같으면 **그 점수에 먼저 도달한 사람**이 위 (`users.scoreAt` · `weekly/.../rows.ptsAt`, 점수가 바뀔 때마다 시각 저장). 주간 보상도 이 순서. 예전 문서는 `tools/migrate/score-at.mjs`로 이미 채움 (2026-12 완료) |
| 🚫 광고 제거 | `remove_ads` ₩4,900, 한 번 사면 게임 사이 전면 광고가 안 나옴 (원할 때 보는 보상형 광고는 그대로) |
| 🎁 첫 구매 2배 | 가입 후 7일 안에 하는 첫 포인트 충전은 2배 지급 |
| ✨ 유료 스킨 | 🐱 배신냥 200 (고양이 왕국을 배신하고 햄스터 독립을 돕는 고양이 · 무지개 스카프와 햄스터 배지) · 핑크 햄스터·까망 햄스터·눈송이 햄스터 300 · 황금 햄스터 500 (점수/상점 포인트, 영구, 모습·이펙트만) |
| ⏳ 기간 한정 캐릭터 | 판매 기간에만 상점 맨 위에 "⏳ 기간 한정" 표시와 **남은 판매 기간**(1분마다 갱신)이 보이고, 기간이 끝나면 상점에서 자동으로 사라짐 (서버도 `onSale`로 구매를 막음). 기간은 **사용자 폰의 현지 날짜** 기준: 산타는 각 나라 12월 31일 밤 12시까지, 신년은 각 나라 1월 1일 0시부터 2월 28일 밤 12시까지. 서버는 가장 이른 시간대(UTC+14)의 시작일 0시 ~ 가장 늦은 시간대(UTC−12)의 끝나는 날 0시 사이면 허용. 이미 산 사람은 계속 쓰고 효과도 그대로 (상점에 "판매 종료" 표시와 함께 남음). 날짜는 서버 `LIMITED_SALES` · 앱 `Animal.saleDates`(Catalog.kt · Catalog.swift)가 같아야 함 |
| 🎅 산타 햄스터 | 1500 · **~2026년 12월 31일 23:59** · 랜덤 매칭·점수 걸린 친구 대전을 이기면 산타의 선물: 하루 첫 승리 💰 +40, 그다음 승리마다 💰 +5 (하루 최대 80) · 선물 폭죽 + 눈보라, 눈 쌓이는 흔적 |
| 🧧 신년 햄스터 | 1500 · **2027년 1월 1일 ~ 2월 28일 23:59** · 장착(또는 👯 쌍둥이로 고름)하고 출석하면 세뱃돈 💰 20 (30%) · 30 (25%) · 40 (20%) · 50 (15%) · 100 (10%) · 복주머니 금화 폭죽, 福 도장 흔적 |
| 📺 광고 보고 부활물약 | 상점에서 보상형 광고를 보면 💖 +1, 하루 3번 (AdMob 서버 확인 `customData=potion`) |

보상은 모두 💰 상점 포인트라 계급·랭킹 점수에는 영향이 없습니다.

## 기능

- 구글 로그인: 점수·전적이 구글 계정에 저장 (상대에게는 닉네임만 보임)
- 로비: 닉네임(자동 생성, 첫 변경 무료 · 그다음은 ✏️ 닉네임 변경권 100점), 점수·전적, 랭킹 TOP 100 (국기 표시), 로그아웃
- 🪪 **닉네임 중복 금지**: 대소문자·띄어쓰기만 다른 것도 같은 닉네임 (`Minsu` = `min su`). 서버 장부 `names/{nameKey}` → uid
  - 가입할 때 겹치면 뒤에 숫자를 붙임 (`민수` → `민수2` … `민수9`, 다 차 있으면 랜덤 4자리)
  - 바꿀 때 겹치면 "이미 쓰는 닉네임이에요" (변경권은 안 씀) · 탈퇴하면 닉네임을 놓아 줌
  - 예전 중복은 `tools/migrate/names.mjs`로 이미 정리함 (2026-12 완료): 먼저 가입한 사람은 그대로, 나중 사람은 뒤에 숫자 (adminLogs에 기록)
- 내가 100위 밖이면 랭킹 아래에 **내 순위와 위아래 2명**이 따로 보임 (누적: 서버 `myRanking` · 📅 주간: `weeklyRanking`의 `around`)
- 👫 친구와 대전: 대전 링크(`invite.html?battle=코드`)를 카톡·문자로 보내면, 친구가 링크를 눌러 바로 1:1 대결 (방은 10분 동안 유지, 동물·부스터 없이 턴 20초, 광고 점수 환급 없음)
- ⚔️ **최근 대전 5판**: 로비에 최근 5판의 상대 닉네임·승패·🟢온라인/⚪오프라인이 보이고, 온라인인 상대에게 바로 **대전 요청**(1:1)을 보낼 수 있음. 상대 화면에 수락/거절 팝업이 60초 동안 뜨고, 수락하면 친구 대전 규칙(승리 +30 · 패배 -10, 같은 상대와 하루 5판까지 점수)으로 시작
- 👥 **친구**: 최근 대전 상대의 `+친구` 또는 닉네임 검색으로 친구 요청 → 상대가 수락하면 친구 (최대 **30명**). 친구 목록은 온라인 먼저 정렬되고, 온라인 친구에게만 대전을 신청할 수 있음. 앱이 화면에 떠 있는 동안만 온라인(45초마다 접속 신호, 앱을 내리면 바로 오프라인)
  - 🎁 친구 선물: 친구 한 명당 하루(한국 시간) 한 번 **친구 점수 +3** (내 점수는 그대로, `모두 주기` 버튼도 있음). 서버 `giftFriend`
  - 받은 선물은 바로 점수에 들어가지 않고 쌓여 있다가, **받기**를 눌러야 점수가 오름 (서버 `claimGifts`). 로비에 들어오면 "🎁 친구가 포인트를 줬어요! 어서 받으러 가요" 팝업이 **하나만** 뜸 (여러 명이 줘도 합쳐서). `나중에`를 누르면 다음 접속 때 다시 뜨고, 친구 창의 스위치로 팝업을 켜고 끌 수 있음 (꺼도 친구 창에서 받기 가능)
  - 서버: `getSocial` · `friendRequest` · `friendRespond` · `removeFriend` · `findPlayer` · `challengePlayer` · `declineChallenge` (`functions/src/social.ts`, 데이터는 서버 전용 `social/{uid}`)
  - 아이폰 앱도 같은 화면 (`ios/Bubble/Social.swift`)
- 랜덤 매칭: 비슷한 점수끼리 먼저 연결 (처음 ±1000점, 1초마다 1000점씩 범위 확대), **5초가 지나면 점수와 상관없이 아무나**, **10초가 지나도 상대가 없으면 AI(보통)와 대결** (AI라고 표시) · 이렇게 넘어온 AI 대전은 **져도 감점 없음** (서버가 그 사람이 정말 대기열에 있었는지 확인한 판만, `fromMatch`)
- 🔁 **AI와 두는 동안에도 계속 찾기**: AI 대전으로 넘어간 뒤에도 매칭 버튼을 누른 때부터 **10분까지** 대기열에 남아 사람 상대를 찾음 (5초마다 신호). 사람이 잡히면 하던 AI 대전은 **점수 없이 끝나고** 바로 사람과의 대전으로 넘어감 (서버가 대기열이 AI 대전보다 나중에 만든 게임으로 잡혔는지 확인한 뒤에만 무효 처리). 로비·상점에 있거나 AI와 "한 판 더"를 해도 계속 찾고, 화면에 "🔍 사람 찾는 중 9:41 ✕"가 보임 (✕로 그만 찾기). 친구 대전·튜토리얼을 시작하거나 앱이 내려가면 그만 찾음
- 매칭되면 VS 소개 화면에 서로의 **국기·나라·계급**이 3초 동안 보이고, 게임 중 이름표에도 국기와 계급 배지가 표시됨 (나라는 통신사/SIM 국가 기준, 위치 권한 없음)
- 온라인 대전: 실시간 동기화, 턴 타이머, 기권/시간초과 처리
- AI 연습: 쉬움 / 보통 / 어려움 (미니맥스 AI, 오프라인)
- 애니메이션: 숨쉬는 방울, 깜빡이는 캐릭터, 4마리 위험 떨림, 펑 터지는 파티클

## 기술

Kotlin · Jetpack Compose · Firebase (Google 로그인 + Cloud Firestore + Cloud Functions) · Credential Manager

```
app/src/main/java/com/bubble/game/
  game/GameLogic.kt        규칙 엔진 (순수 Kotlin, 단위 테스트 있음)
  game/Ai.kt               AI 상대
  data/OnlineRepository.kt 로그인 · 매칭 · 대전 · 점수 (Firestore)
  ui/                      화면, 캐릭터 그림, 방울 애니메이션
functions/src/index.ts     서버: 매칭 · 수 검증 · 승패 · 점수 (Cloud Functions)
functions/src/game.ts      서버용 규칙 엔진 (앱과 같은 규칙)
firestore.rules            Firestore 보안 규칙 (점수·게임은 서버만 쓰기)
```

### 점수 조작 방지

앱은 게임 판과 점수를 직접 쓸 수 없습니다. 매칭, 수 두기, 승패 판정, 점수 계산은 모두 Cloud Functions가
서버에서 검증하고 기록하며, 앱은 Firestore에서 결과를 읽기만 합니다.
- `matchmake` / `leaveQueue`: 랜덤 매칭
- `submitMove`: 차례·규칙 검증 후 판 갱신, 끝나면 두 사람 점수 반영
- `forfeit`: 기권
- `claimTimeout`: 상대가 30초(+5초 여유)를 넘기면 승리 (서버 시계 기준)

## 서버 배포 (Cloud Functions + 보안 규칙)

Cloud Functions는 Firebase **Blaze(종량제) 요금제**가 필요합니다. 무료 사용량(월 호출 200만 회 등)이 넉넉해서
작은 게임은 보통 요금이 나오지 않지만, 결제 카드 등록이 필요하고 예산 알림을 걸어두는 것을 권장합니다.

1. Firebase 콘솔 → 왼쪽 아래 **업그레이드** → Blaze 선택 (Google Cloud 콘솔에서 예산 알림 설정 권장)
2. 컴퓨터에 [Node.js 22](https://nodejs.org)를 설치하고, 이 저장소 폴더에서:

```bash
npm install -g firebase-tools
firebase login
cd functions && npm install && cd ..
firebase deploy --only functions,firestore:rules,firestore:indexes
```

배포가 끝나야 새 앱(1.1.0)에서 매칭과 대전이 동작합니다. 1.0.0 앱은 서버 배포 후 게임 판을 직접 쓰지 못해 더 이상 대전할 수 없습니다.

## 온라인 대전 켜기 (Firebase 설정)

`google-services.json`이 없어도 앱은 빌드되고 AI 연습 모드로 동작합니다. 온라인 대전을 켜려면:

1. [Firebase 콘솔](https://console.firebase.google.com)에서 프로젝트를 만듭니다.
2. **Android 앱 추가** → 패키지 이름 `com.softrime.bubble` → `google-services.json`을 내려받아 `app/` 폴더에 넣습니다.
3. **Authentication → 로그인 방법 → Google** 을 사용 설정합니다.
   그리고 프로젝트 설정 → 내 앱 → **디지털 지문 추가**에 서명 키의 SHA-1을 등록한 뒤, `google-services.json`을 다시 내려받습니다.
4. **Firestore Database** 를 만들고, **규칙** 탭에 이 저장소의 `firestore.rules` 내용을 붙여넣고 게시합니다.
5. 다시 빌드합니다.

## 서명 키 (구글 로그인에 필요)

구글 로그인은 Firebase에 등록한 SHA-1과 같은 키로 서명한 APK에서만 동작합니다.
`keystore/bubble.jks`가 있고 비밀번호가 `local.properties`의 `bubbleKeystorePassword`(또는 환경변수 `BUBBLE_KEYSTORE_PASSWORD`)에 있으면 그 키로 서명합니다.
키와 비밀번호는 저장소에 올리지 않습니다. 잃어버리면 같은 키로 다시 서명할 수 없으니 안전한 곳에 보관하세요.

## 친구 추천

- 로비의 **친구 초대**에서 내 6자리 코드나 **초대 링크**를 공유하고, 친구가 그 코드를 입력하면 **초대한 사람과 초대받은 사람 둘 다 +30점** (초대한 사람은 최대 100명까지).
- 초대 링크: `https://softrime0-77.github.io/Bubble/invite.html?code=ABC234` → 초대 페이지에서 "앱에서 열기" / "Google Play에서 받기" / "APK 받기".
  앱을 이 링크로 열거나 Play 스토어 링크로 설치하면(Install Referrer) 로그인 후 코드가 **자동으로 입력**됩니다.
- 코드 입력은 계정당 1번, 자기 코드 불가, 초대 보상은 1인당 최대 100명까지 (서버 `redeemReferral`).

## 인앱 결제 (1000점 ₩1,000 · 2000점 ₩2,000 · 3000점 ₩3,000 · 5000점 ₩5,000 · 광고 제거 ₩4,900)

상점 맨 위 **포인트 충전**. 결제로 받은 포인트는 **💰 상점 포인트**(`coins`)로 따로 쌓여 **상점 전용**입니다 — 계급·랭킹 점수(`score`)에는 들어가지 않습니다.
상점에서 살 때는 상점 포인트를 먼저 쓰고, 모자라면 계급·랭킹 점수(`score`)에서 나머지를 씁니다.
Google Play 결제 → 서버(`verifyPurchase`)가 Google Play Developer API로, App Store 결제 → 서버(`verifyApplePurchase`)가 Apple 서명으로 영수증을 확인한 뒤에만 상점 포인트 지급, 같은 영수증은 한 번만 인정.
상품 ID는 안드로이드(`BillingManager.kt`)·아이폰(`Store.swift`)·서버(`functions/src/index.ts`의 `PRODUCTS`)가 모두 같습니다.

설정 (한 번만):
1. Play Console → **수익 창출 설정**에서 판매자(결제) 프로필을 만듭니다.
2. 결제 라이브러리가 들어간 AAB(v1.10.0 이상)를 테스트 트랙에 올립니다.
3. Play Console → **수익 창출 → 제품 → 인앱 상품 → 상품 만들기**
   - 포인트 상품 4개 + 광고 제거 1개를 만듭니다 (ID는 정확히 이 이름). `points_500`은 판매 중단 (Play Console에서 **비활성화**, 서버는 예전 영수증용으로 남겨 둠):
     | 상품 ID | 이름 예시 | 한국 | 미국 (다른 나라 기준) |
     |---|---|---|---|
     | `points_1000` | 포인트 1000 | ₩1,000 | $0.99 |
     | `points_2000` | 포인트 2000 | ₩2,000 | $1.99 |
     | `points_3000` | 포인트 3000 | ₩3,000 | $2.99 |
     | `points_5000` | 포인트 5000 | ₩5,000 | $4.99 |
     | `remove_ads` | 광고 제거 | ₩4,900 (**한 번 사면 계속**: Play는 일반 인앱 상품으로 만들면 앱이 소모하지 않고 확인만 함) |
   - 다른 나라 가격: 미국 달러 가격을 기준으로 **자동 환산**(각 나라 화폐·끝자리 맞춤) → 각각 **활성화**
4. [Google Cloud 콘솔](https://console.cloud.google.com/apis/library/androidpublisher.googleapis.com?project=bubble-422ef)에서 **Google Play Android Developer API** 사용 설정
5. Play Console → **사용자 및 권한 → 새 사용자 초대**
   - 이메일: `92307501556-compute@developer.gserviceaccount.com` (Cloud Functions 서버 계정)
   - 앱 권한: Bubble 선택, **재무 데이터 보기**, **주문 및 구독 관리** 체크
   - 권한이 적용되기까지 최대 하루 걸릴 수 있습니다.
6. 테스트: Play Console → 설정 → **라이선스 테스트**에 본인 구글 계정을 넣으면 실제 돈 없이 결제를 시험할 수 있습니다.

### 💸 환불 반영

환불·취소된 결제는 서버가 계정에서 되돌립니다. 광고 제거는 `noAds`를 끄고(다른 스토어에서 산 광고 제거가 남아 있으면 그대로), 포인트 상품은 지급한 포인트를 뺍니다(이미 써서 모자라면 가진 만큼만, 0 아래로는 안 내려감). 영수증 기록(`purchases`)에 `revokedAt`·`deducted`·`shortfall`이 남습니다.

| 스토어 | 방법 | 할 일 |
|---|---|---|
| Google Play | `syncPlayRefunds`: 매일 04:17(한국) Voided Purchases API로 최근 30일 환불을 가져옴 | 위 5번의 **재무 데이터 보기** 권한 (이미 했으면 끝) |
| App Store | `appStoreNotifications`: Apple이 환불 때 바로 알려 줌 (`REFUND`·`REVOKE` 되돌림, `REFUND_REVERSED` 다시 줌) | App Store Connect → 앱 → **앱 정보 → App Store 서버 알림**의 프로덕션·샌드박스 URL에 `https://asia-northeast3-bubble-422ef.cloudfunctions.net/appStoreNotifications` 입력, 버전 **2** |
| 원스토어 | `syncOneStoreRefunds`: 매일 04:27(한국) 최근 60일 결제를 다시 조회해 취소(purchaseState 1)면 되돌림 | 없음 (`ONESTORE_CLIENT_SECRET`만 있으면 됨). 이 기능을 넣은 뒤의 결제부터 확인됨 |

구매 복원(광고 제거)도 이제 스토어에 결제 상태를 다시 물어보고, 환불된 결제면 "환불된 결제예요"로 거절합니다.

## 📊 Analytics (광고 성과 측정)

Google Ads 앱 캠페인이 설치·결제·대전을 보고 배우도록 **Firebase Analytics**를 넣었습니다 (안드로이드 `analytics/Track.kt`, iOS `Track.swift`, 이벤트 이름 같음). 닉네임·이메일·uid는 보내지 않습니다.

| 이벤트 | 언제 | 값 |
|---|---|---|
| `first_open` · `session_start` | 설치 후 첫 실행 · 실행 (자동) | |
| `in_app_purchase` | 결제 (안드로이드 구글 플레이는 자동, iOS는 서버 확인 뒤 `Analytics.logTransaction`) · 원스토어는 안 잡힘 | 상품·금액 |
| `sign_up` | 새 계정 가입 (서버가 처음 프로필을 만듦) | `method`: google · apple |
| `tutorial_begin` · `tutorial_complete` | 튜토리얼 시작 · 끝까지 함 | |
| `battle_end` | 대전 한 판 끝 (튜토리얼 빼고) | `mode`: random · friend · ai_rated · ai_practice / `result`: win · lose · none / `reason` |
| `share` | 공유 버튼 | `content_type`: battle_link · referral · win_card |

처음 한 번 할 일:
1. Firebase 콘솔 → 프로젝트 설정 → **통합 → Google Analytics 사용 설정** (안 켜면 앱은 보내도 데이터가 안 쌓임)
2. Google Ads → 도구 → 연결된 계정 → **Firebase/GA4 연결** → 목표(전환)에서 `first_open` · `in_app_purchase` 가져오기 (원하면 `tutorial_complete` · `battle_end`도)
3. 스토어 개인정보 항목 수정: Play Console **데이터 보안**에 "앱 활동(앱 상호작용) · 기기 ID — 분석 목적" 추가 / App Store Connect **앱 개인정보**에 "제품 상호작용 — 분석, 사용자와 연결 안 됨" 추가 (iOS `PrivacyInfo.xcprivacy`에는 넣어 둠). 개인정보처리방침(`docs/privacy.html`)은 고쳐 둠
4. 확인: Firebase 콘솔 → Analytics → **DebugView** (안드로이드 `adb shell setprop debug.firebase.analytics.app com.softrime.bubble`, iOS는 Xcode 실행 인수 `-FIRDebugEnabled`)

안드로이드는 광고 SDK와 Analytics가 같은 `AD_SERVICES_CONFIG` 설정을 넣어 충돌해서 `AndroidManifest.xml`에서 광고 SDK 것을 쓰게 했습니다 (구글 공식 안내). EEA 동의는 기존 광고 동의 창(UMP)의 결과를 Analytics가 자동으로 읽습니다.

## 정식 릴리스 빌드

- 릴리스 빌드는 R8로 코드 축소·난독화와 리소스 축소를 합니다.
- `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab` (Play 스토어 업로드용)
- `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk` (직접 배포용)
- 새 버전을 낼 때마다 `app/build.gradle.kts`의 `versionCode`(1씩 증가)와 `versionName`을 올리세요.
- Play 스토어에 올릴 때 **Play 앱 서명**을 쓰면 Google이 최종 서명을 다시 합니다. 그 경우 Play Console → 앱 무결성에 나오는
  **앱 서명 키 SHA-1**도 Firebase에 지문으로 추가해야 스토어에서 받은 앱의 구글 로그인이 동작합니다.

## APK 받기 / 빌드

- **GitHub Actions**: `main`에 푸시할 때마다 APK가 빌드됩니다. 저장소의 Actions 탭 → 최근 실행 → `bubble-debug-apk`를 내려받아 폰에 설치하세요.
  온라인 대전이 켜진 APK를 원하면 저장소 Settings → Secrets and variables → Actions에 다음을 추가하세요.
  - `GOOGLE_SERVICES_JSON`: 파일 내용 그대로
  - `BUBBLE_KEYSTORE_BASE64`: `keystore/bubble.jks`를 base64로 인코딩한 값
  - `BUBBLE_KEYSTORE_PASSWORD`: 서명 키 비밀번호
- **직접 빌드**: Android Studio로 열어서 실행하거나 `./gradlew assembleDebug`.

## iOS

`ios/` 폴더에 SwiftUI로 만든 아이폰 앱이 있습니다. 서버(Firebase)는 안드로이드와 같은 것을 써서 아이폰·안드로이드 사용자가 서로 매칭됩니다.

- `ios/BubbleCore`: 게임 규칙·AI·계급/상점 데이터 (Swift 패키지, 안드로이드·서버와 같은 규칙, 테스트 포함)
- `ios/Bubble`: SwiftUI 화면 (캐릭터·방울·타이머·14개 언어)
  - `Strings.swift`(고정 문장)와 `Templates.swift`(값이 들어가는 문장)는 안드로이드 번역에서 만든 표. `Templates.swift`는 `python3 ios/tools/gen_templates.py`로 다시 만듦

## 언어 🌐

한국어 · English · 中文 · हिन्दी · Español · Français · العربية · Deutsch · Português · Русский · 日本語 · ไทย · Tiếng Việt · Bahasa Indonesia (14개).
처음엔 기기 언어를 따르고(목록에 없으면 영어), 로비 왼쪽 위 🌐 메뉴로 바꿀 수 있어요. 빠진 문장은 영어로 나옵니다.

- 번역은 앱에 미리 넣어 둠 (기계 번역을 실행 중에 돌리지 않음): 안드로이드 `tr(ko, en, zh = …, th = …)`, iOS `tr(…)` · `t(…)` · `tf(…)`
- 태국어·베트남어·인도네시아어 번역 표: `tools/i18n/new_langs.json` (영어 문장 → th/vi/id, 값 자리는 `{0}`)
  - `python3 tools/i18n/l10n.py extract` → 아직 번역이 없는 문장을 `tools/i18n/missing.json`으로
  - 표에 번역을 채운 뒤 `python3 tools/i18n/l10n.py apply` → 안드로이드·iOS 코드와 `Strings.swift`에 넣음, 이어서 `python3 ios/tools/gen_templates.py`
  - 계급 · AI 난이도 · 캐릭터 이름: `tools/i18n/names.py`
- 화면 깨짐 확인: `SCREENSHOT_DIR=/tmp/shots ./gradlew :app:testDebugUnitTest --tests '*LangScreenshotTest*'` (360dp 작은 폰 기준, 언어별 로비 · 상점 · 대전 · 결과 · 팝업 스크린샷)
  - `Store.swift`: App Store 결제(StoreKit 2) · `Ads.swift`: AdMob + 광고 동의(UMP) · `AppleSignIn.swift`: Apple 로그인
- `ios/project.yml`: XcodeGen 설정 (`xcodegen generate`로 Xcode 프로젝트 생성)
- 빌드 확인: GitHub Actions **iOS** 워크플로(Mac)에서 테스트 → 시뮬레이터 빌드 → 스크린샷. 스크린샷은 `ios-screenshots` 브랜치에 올라감

진행 단계: ✅ 1단계 게임 화면·AI 연습 → ✅ 2단계 구글 로그인·온라인 대전 → ✅ 3단계 상점·결제·광고·친구 초대 → ✅ Apple 로그인·마무리 → TestFlight (Apple Developer 가입 후)

Firebase 설정은 저장소 Secrets의 `GOOGLE_SERVICE_INFO_PLIST`에서 CI가 넣습니다 (파일은 저장소에 올리지 않음).

앱 ID는 아이폰·안드로이드 모두 **`com.softrime.bubble`** 입니다 (`com.bubble.game`은 App Store·Google Play에서 이미 다른 사람이 쓰고 있어서). 코드 패키지(namespace)는 그대로 `com.bubble.game`입니다.

### 아이폰 기능

- 로그인: **Apple로 계속하기** 또는 **Google로 시작하기**. 계정 삭제 시 Apple 계정은 Apple 토큰도 취소합니다 (App Store 규정)
- 상점: 💖 부활물약 · ×3 부스터 · 동물 친구들 (안드로이드와 같은 가격·규칙) + 💰 포인트 충전(App Store 결제)
- 게임: 부활물약 버튼, 부스터 표시, 패배 후 보상형 광고로 최대 8점 돌려받기
- 로비: 게임 규칙, 계급표, 닉네임 변경, 계정 삭제, 친구 초대(공유·링크 복사·코드 입력, `bubble://invite?code=…` 링크로 열면 자동 입력), 승급 축하 화면

### Apple Developer 가입 후 할 일 (한 번만)

1. **Apple 로그인 켜기**
   - [Apple Developer](https://developer.apple.com/account/resources/identifiers/list) → Identifiers → **+** → App IDs → 번들 ID `com.softrime.bubble` (Explicit) → **Sign In with Apple** 체크
   - Firebase 콘솔 → Authentication → 로그인 방법 → **Apple** 사용 설정 (아이폰 앱만 쓰면 서비스 ID·키 입력 없이 저장해도 됨)
2. **결제 상품 만들기**: App Store Connect → 앱 → 인앱 구입 → **소모품** 4개 + **비소모품** 1개 (ID는 정확히 이 이름). `points_500`은 판매 중단 (**판매 가능 여부** 끄기)
   | 상품 ID | 포인트 | 기준 가격 (미국) | 한국 |
   |---|---|---|---|
   | `points_1000` | 1000 | $0.99 | ₩1,000 근처 단계 |
   | `points_2000` | 2000 | $1.99 | ₩2,000 근처 단계 |
   | `points_3000` | 3000 | $2.99 | ₩3,000 근처 단계 |
   | `points_5000` | 5000 | $4.99 | ₩5,000 근처 단계 |
   | `remove_ads` | 광고 제거 | ₩4,900 단계 · **비소모품**으로 만듦 (상점에 "구매 복원" 버튼 있음) |
   서버(`verifyApplePurchase`)는 Apple 서명을 직접 확인하므로 별도 API 키가 필요 없습니다. 테스트는 App Store Connect의 **샌드박스 테스터** 계정으로 합니다.
   - **처음 만든 상품은 앱 버전과 함께 심사**받아야 합니다 (버전 페이지 → "앱 내 구입 및 구독"에 추가). 이미 **승인됨**인 상품은 다음 버전 제출 때 다시 넣을 필요 없음. 지금 5개 모두 1.0 때 승인됨.
   - 수수료: [App Store Small Business Program](https://developer.apple.com/app-store/small-business-program/)을 신청해야 30% → 15% (승인 전 매출은 30%)
3. **광고**: AdMob에 iOS 앱을 추가하고, 전면 광고·보상형 전면 광고 단위를 만든 뒤
   - `ios/project.yml`의 `GADApplicationIdentifier`, `BubbleInterstitialId`, `BubbleRewardedId`에 실제 ID가 들어가 있음 (앱 ca-app-pub-4615819907336992~5224683070)
   - 보상형 광고 단위의 **서버 측 확인** URL에 안드로이드와 같은 `admobSsv` 주소를 넣고, 단위 번호(`/` 뒤 숫자)를 `functions/src/index.ts`의 `REWARDED_AD_UNITS`에 추가
4. **서버 배포**: Apple 로그인·Apple 결제를 받도록 바뀐 서버와 보안 규칙을 배포
   ```bash
   firebase deploy --only functions,firestore:rules
   ```
5. TestFlight 업로드: 저장소 Actions 탭 → **iOS TestFlight** → **Run workflow**
   - 필요한 Secrets: `GOOGLE_SERVICE_INFO_PLIST`(com.softrime.bubble용), `ASC_KEY_ID`, `ASC_ISSUER_ID`, `ASC_KEY_P8`(관리자 권한 API 키), `APPLE_TEAM_ID`
   - 서명 인증서·프로파일은 API 키로 Xcode가 자동으로 만듦 (클라우드 서명). 계정에 등록된 기기가 없으면 자리표시 기기 1개를 등록함
   - Xcode 26 이상으로 빌드 (App Store 요구 사항). 빌드 번호는 워크플로 실행 번호
   - 버전을 올릴 때는 `ios/project.yml`의 `MARKETING_VERSION`을 App Store Connect 버전과 같게
