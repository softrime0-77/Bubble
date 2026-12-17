// 상점 상품과 계급. 앱의 game/Catalog.kt와 같은 값이어야 합니다.

export const POTION_PRICE = 50;
/** 관리자가 넣을 수 있는 값 범위 (실수로 엄청 큰 값을 넣지 않게) */
export const ADMIN_MAX_VALUE = 10_000_000;

/** 관리자 수정 값 확인: 0 이상 정수만, 없으면 undefined(안 바꿈), 잘못되면 null */
export function adminValue(raw: unknown): number | undefined | null {
  if (raw === undefined || raw === null) return undefined;
  if (typeof raw !== "number" || !Number.isInteger(raw) || raw < 0 || raw > ADMIN_MAX_VALUE) return null;
  return raw;
}

/** ✏️ 닉네임 변경권: 첫 변경은 무료, 그다음부터 1장씩 */
export const RENAME_PRICE = 100;

/** 닉네임 정리: 앞뒤 공백 제거, 최대 12자. 비었으면 null */
export function cleanName(raw: unknown): string | null {
  if (typeof raw !== "string") return null;
  const n = [...raw.trim()].slice(0, 12).join("");
  return n.length > 0 ? n : null;
}

/** 닉네임 최대 글자 수 */
export const NAME_MAX = 12;

/**
 * 🪪 닉네임 중복 검사용 키 (names/{key} → uid). 대소문자·띄어쓰기는 무시해서
 * "Minsu" · "minsu" · "min su"는 같은 닉네임으로 봄. 문서 ID로 쓸 수 있게 인코딩하고 앞에 n_를 붙임.
 */
export function nameKey(name: string): string {
  return "n_" + encodeURIComponent(name.normalize("NFC").replace(/\s+/g, "").toLowerCase());
}

/** 닉네임 뒤에 숫자를 붙임 (12자를 넘으면 앞부분을 줄임) */
export function withSuffix(base: string, suffix: string): string {
  return [...base].slice(0, Math.max(1, NAME_MAX - [...suffix].length)).join("") + suffix;
}

/** 겹칠 때 써 볼 닉네임 순서: 그대로 → 뒤에 2~9 → 랜덤 4자리 5개 */
export function nameCandidates(base: string, rand: () => number): string[] {
  const out = [base];
  for (let i = 2; i <= 9; i++) out.push(withSuffix(base, String(i)));
  for (let i = 0; i < 5; i++) out.push(withSuffix(base, String(1000 + Math.floor(rand() * 9000))));
  return [...new Set(out)];
}

/**
 * 🚫 닉네임 금칙어 (App Store 1.2: 부적절한 사용자 콘텐츠 거르기).
 * 공백·기호·숫자를 빼고 소문자로 바꾼 뒤 포함 여부로 봄. 더 걸러야 할 말은 여기에 추가.
 */
const BAD_WORDS = [
  // 한국어
  "시발", "씨발", "씨바", "시바", "ㅅㅂ", "ㅆㅂ", "병신", "븅신", "ㅂㅅ", "좆", "존나", "졸라", "개새", "새끼", "ㅅㄲ", "지랄", "ㅈㄹ",
  "미친놈", "미친년", "닥쳐", "꺼져", "엠창", "느금", "니애미", "니미", "애미", "애비", "보지", "자지", "섹스", "성기", "강간", "창녀", "걸레",
  "장애인", "애자", "틀딱", "한남", "김치녀", "된장녀", "일베", "운영자", "관리자",
  // English
  "fuck", "fuk", "shit", "bitch", "cunt", "dick", "cock", "pussy", "asshole", "bastard", "slut", "whore", "nigg", "fag", "retard",
  "rape", "porn", "sex", "nazi", "hitler", "admin", "moderator",
];

/** 닉네임에 금칙어가 들어 있는지 */
export function isBadName(name: string): boolean {
  const n = name.toLowerCase().normalize("NFC").replace(/[\s\d_.\-~!@#$%^&*()+=[\]{}|\\:;"'<>,?/·•♡♥★☆]/g, "");
  return BAD_WORDS.some((w) => n.includes(w));
}

/** 이번 닉네임 변경이 무료인지 / 변경권을 쓰는지 / 못 바꾸는지 */
export function renameCost(freeUsed: unknown, tickets: unknown): "free" | "ticket" | "none" {
  if (freeUsed !== true) return "free";
  return typeof tickets === "number" && tickets >= 1 ? "ticket" : "none";
}
/**
 * 🚩 땅: 고양이 왕국에서 독립하는 최종 목표. 한 번만 살 수 있고,
 * 결제로 충전한 💰 상점 포인트는 못 쓰고 계급·랭킹 점수(score)로 삽니다.
 * 사면 랭킹 점수에서 10만 점이 빠지고, 쓸 수 있는 점수(wallet)도 같이 빠짐 (0 밑으로는 안 내려감).
 * app Catalog.kt · ios Catalog.swift LAND_PRICE와 같게
 */
export const LAND_PRICE = 100_000;

/** 땅을 살 수 있는지: 이미 있으면 "owned", 점수가 모자라면 "short" */
export function landCheck(owned: unknown, score: number): "ok" | "owned" | "short" {
  if (owned === true) return "owned";
  return score >= LAND_PRICE ? "ok" : "short";
}

/** 🌾 땅 수확: 땅이 있으면 매일 출석할 때 💰 +15 (판다 보너스와 따로). app Catalog.kt LAND_HARVEST_COINS와 같게 */
export const LAND_HARVEST_COINS = 15;

/** 출석 때 받는 땅 수확 포인트 */
export function landHarvest(land: unknown): number {
  return land === true ? LAND_HARVEST_COINS : 0;
}

/** ×3 점수 부스터 (소모품): 켜둔 상태로 랜덤 매칭이 시작되면 1개 사용, 이기면 얻는 점수 3배 (AI 대전엔 안 씀) */
export const BOOST_PRICE = 100;
export const BOOST_MULTIPLIER = 3;

/** 이겼을 때 얻는 점수: (기본 + 계급 보너스) × 부스터 */
export function winPoints(base: number, bonus: number, boosted: boolean): number {
  return (base + bonus) * (boosted ? BOOST_MULTIPLIER : 1);
}
/** 한 판에서 쓸 수 있는 부활물약 최대 개수 */
export const MAX_REVIVES_PER_GAME = 3;

/** 랜덤 매칭(랭킹)에서는 한 판에 부활 1번까지 (물약을 쌓아 둔 사람만 이기지 않게) */
export const RANKED_MAX_REVIVES = 1;

/** 이번 판에서 쓸 수 있는 부활 수 = 가진 물약 수 (최대 [max], 기본 3). */
export function revivesForGame(potions: unknown, max = MAX_REVIVES_PER_GAME): number {
  const n = typeof potions === "number" && potions > 0 ? Math.floor(potions) : 0;
  return Math.min(max, n);
}

/**
 * 🫧 뽁뽁이 (소모품): 장착(`wrapOn`)해 두면 모든 대전에 1개를 들고 감.
 * 내 방울이 상대 공격에 펑 터질 때 자동으로 한 번 막아 주고, 막았을 때만 1개 줄어듦.
 * app Catalog.kt · ios Catalog.swift와 같게
 */
export const WRAP_PRICE = 70;
/** 한 판에 들고 갈 수 있는 뽁뽁이 수 */
export const MAX_WRAPS_PER_GAME = 1;

/** 이번 판에 들고 갈 뽁뽁이 수: 장착했고 가진 게 있으면 1, 아니면 0 */
export function wrapsForGame(on: unknown, wraps: unknown): number {
  if (on !== true) return 0;
  const n = typeof wraps === "number" && wraps > 0 ? Math.floor(wraps) : 0;
  return Math.min(MAX_WRAPS_PER_GAME, n);
}

/**
 * ⏱ 시계 햄스터 (소모품): 적용(`clock`)해 둔 채 랜덤 매칭이 잡히면 1개를 쓰고, 그 판에 상대의 턴 시간을 줄입니다.
 * 장착 캐릭터와 따로라서 캐릭터 효과(복햄이·기사 등)와 같이 씀. 한 판에 1개만.
 */
export const ANIMALS: Record<string, { price: number; opponentTurnMs: number }> = {
  DOG: { price: 20, opponentTurnMs: 15_000 },
  SHEEP: { price: 40, opponentTurnMs: 12_000 },
  // 5초는 너무 빡빡해서 8초로 (손이 느려 지는 판이 없게)
  GIRAFFE: { price: 70, opponentTurnMs: 8_000 },
};

/**
 * 묶음 할인: 상품 → { 개수: 가격 }. 부활물약·뽁뽁이·부스터는 1·3·5·10개, 동물은 1·3개.
 * (물약·뽁뽁이 3개 10% · 5개 20% · 10개 30% 할인, 동물 3개 약 15% 할인)
 */
export const BUNDLES: Record<string, Record<number, number>> = {
  POTION: { 1: 50, 3: 135, 5: 200, 10: 350 },
  // 🫧 뽁뽁이: 부활물약과 같은 할인율 (3개 10% · 5개 20% · 10개 30%)
  WRAP: { 1: 70, 3: 189, 5: 280, 10: 490 },
  // 🚀 ×3 점수 부스터: 부활물약과 같은 할인율 (3개 10% · 5개 20% · 10개 30%)
  BOOST: { 1: 100, 3: 270, 5: 400, 10: 700 },
  DOG: { 1: 20, 3: 50 },
  SHEEP: { 1: 40, 3: 100 },
  GIRAFFE: { 1: 70, 3: 180 },
};

/** [item]을 [qty]개 살 때 가격. 없는 묶음이면 null */
export function bundlePrice(item: string, qty: unknown): number | null {
  const table = BUNDLES[item];
  if (!table || typeof qty !== "number" || !Number.isInteger(qty)) return null;
  return table[qty] ?? null;
}

/** 무료 캐릭터 (모습만 바뀌고 효과 없음, 소모되지 않음) */
export const FREE_SKINS = ["HAMSTER"];

export function isFreeSkin(id: unknown): id is string {
  return typeof id === "string" && FREE_SKINS.includes(id);
}

/** 유료 스킨 (점수/상점 포인트로 한 번 사면 계속 씀). 모습만 바뀌고 효과 없음 */
export const COSMETIC_SKINS: Record<string, number> = {
  PINK_CAT: 300,
  BLACK_CAT: 300,
  SNOW_HAMSTER: 300,
  GOLD_HAMSTER: 500,
  // 🐱 배신냥: 고양이 왕국을 배신하고 햄스터 편이 된 고양이 (모습만)
  TRAITOR_CAT: 200,
  // 💰 복냥이: 한 번 사면 계속. 공격할 때마다 50% 확률로 상점 포인트 +1 (하루 최대 30)
  LUCKY_CAT: 1000,
  // 💧 물햄스터(예전 문어): 모습 + 분할/공격 효과만. 🐧 펭귄은 판매 중단
  OCTOPUS: 400,
  // 🐼 출석 판다: 장착하고 출석하면 💰 +10
  PANDA: 500,
  // 🐉 아기 용: 상대 방울을 터뜨리면 💰 +2 (하루 최대 10)
  DRAGON: 700,
  // 🐰 연승 토끼: 연승할수록 리본이 늘어남 (최대 5개)
  RABBIT: 600,
  // 🛡️ 기사 햄스터: 하루 첫 패배(랜덤 매칭·점수 걸린 친구 대전)는 점수가 안 깎임
  KNIGHT: 1000,
  // 🎭 변신 햄스터: 판마다 가진 캐릭터 중 하나로 랜덤 변신 (그 캐릭터의 대전 효과도 같이)
  MORPH: 2000,
  // 📦 보물 햄스터: 랜덤 매칭에서 이기면 20% 확률로 보물상자 (💰 5~30 또는 💖 1개, 하루 2번)
  TREASURE: 1000,
  // 🔮 예언 햄스터: AI 대전에서 한 판에 1번 추천 수 힌트 (힌트를 쓴 판은 이겨도 점수 절반)
  ORACLE: 2000,
  // 👯 쌍둥이 햄스터: 가진 캐릭터 2개를 골라 그 효과를 같이 씀
  TWIN: 2000,
  // 🎅 산타 햄스터 (기간 한정): 랜덤 매칭·점수 걸린 친구 대전을 이기면 산타의 선물 (하루 첫 승리 💰 +40, 그다음 💰 +5, 하루 최대 80)
  SANTA: 1500,
  // 🧧 신년 햄스터 (기간 한정): 장착하고 출석하면 세뱃돈 💰 20~100 (10% 확률로 100)
  NEW_YEAR: 1500,
  // 👑 왕관 햄스터: 랜덤 매칭·점수 걸린 친구 대전을 이기면 왕의 하사금 (하루 첫 승리 💰 +30, 그다음 💰 +3, 하루 최대 60)
  CROWN: 3000,
  // 🌌 우주 햄스터: 이기면 ⭐ 별 조각 (랜덤 매칭 2개 · 점수 걸린 친구 대전 1개), 10개 모이면 💖 부활물약 1개 (하루 최대 3개)
  SPACE: 3000,
  // 🏴‍☠️ 해적 햄스터: 랜덤 매칭을 이기면 약탈 💰 +5 (상대가 👑 왕관이면 +10), 하루 최대 40. 상대 💰는 안 줄어듦
  //    3연승마다 🗺️ 보물지도 💰 +20 (하루 2번)
  PIRATE: 2000,
  // 🍼 길냥이: 랜덤 매칭·점수 걸린 친구 대전에서 지면 동냥 💰 +5 (하루 최대 20, 기권은 빼고)
  STRAY_CAT: 1000,
  // 🥷 닌자냥: 내 차례에 3초 안에 두면 번개 손 💰 +1 (하루 최대 20, AI 대전 빼고) · 상대 화면에 내 시간이 연막으로 가려짐 (마지막 5초는 보임)
  NINJA_CAT: 2000,
  // 🕶️ 스파이냥: 랜덤 매칭을 이기면 진 상대의 캐릭터 효과를 훔쳐 다음 한 판(랜덤 매칭·점수 걸린 친구 대전) 같이 씀. 상대는 잃는 것 없음
  SPY_CAT: 2000,
  // 🧶 털실냥: 분할(✂️)할 때마다 💰 +2 (하루 최대 20)
  YARN_CAT: 1000,
  // 📦 상자냥: 내 🫧 뽁뽁이가 막았을 때 50% 확률로 뽁뽁이를 상자에 다시 챙김 (안 줄어듦, 하루 최대 2번)
  BOX_CAT: 1500,
  // 🌙 밤냥이: 밤(현지 21시~새벽 3시)에 랜덤 매칭을 이기면 💰 +8 (하루 최대 40)
  NIGHT_CAT: 2000,
  // 🐈‍⬛ 아홉목숨냥: 매주(한국 시간 월요일) 목숨 9개, 부활할 때 💖 부활물약 대신 목숨을 먼저 씀
  NINE_CAT: 3000,
};

/**
 * ⏳ 기간 한정 캐릭터: 사용자 **현지 날짜**로 [from] 0시부터 [until] 0시 직전까지 판매.
 * 앱은 폰 시간대로 보여주고 막음(Catalog.kt · Catalog.swift와 같은 날짜). 서버는 사용자 시간대를 믿을 수 없어서
 * 세계에서 가장 이른 시간대(UTC+14)의 시작 ~ 가장 늦은 시간대(UTC-12)의 끝까지 허용 ([saleWindow]).
 * 기간이 지나도 이미 산 사람은 계속 쓰고 효과도 그대로.
 */
export const LIMITED_SALES: Record<string, { from: string; until: string }> = {
  // 🎅 ~ 12월 31일 23:59 (현지)
  SANTA: { from: "2026-12-01", until: "2027-01-01" },
  // 🧧 1월 1일 ~ 2월 28일 23:59 (현지)
  NEW_YEAR: { from: "2027-01-01", until: "2027-03-01" },
};

/** 서버가 허용하는 판매 시간 (밀리초): 어느 시간대에서든 현지 날짜로 판매 중이면 살 수 있게 */
export function saleWindow(id: string): { from: number; until: number } | null {
  const w = LIMITED_SALES[id];
  if (!w) return null;
  return { from: Date.parse(`${w.from}T00:00:00+14:00`), until: Date.parse(`${w.until}T00:00:00-12:00`) };
}

/** 지금([now]) 상점에서 살 수 있는지: 기간 한정이 아니면 늘 true */
export function onSale(id: string, now: number): boolean {
  const w = saleWindow(id);
  return !w || (now >= w.from && now < w.until);
}

/** 🎅 산타 햄스터: 하루 첫 승리 💰, 그다음 승리마다 💰, 하루 최대 */
export const SANTA_SKIN = "SANTA";
export const SANTA_FIRST_WIN_COINS = 40;
export const SANTA_WIN_COINS = 5;
export const SANTA_DAILY_MAX = 80;

/** 🎅 이번 승리로 받을 산타의 선물 💰. [todayCoins]는 오늘 이미 받은 💰 (0이면 오늘 첫 승리) */
export function santaCoins(todayCoins: number): number {
  const base = todayCoins <= 0 ? SANTA_FIRST_WIN_COINS : SANTA_WIN_COINS;
  return Math.max(0, Math.min(base, SANTA_DAILY_MAX - todayCoins));
}

/** 👑 왕관 햄스터: 하루 첫 승리 💰, 그다음 승리마다 💰, 하루 최대 */
export const CROWN_SKIN = "CROWN";
export const CROWN_FIRST_WIN_COINS = 30;
export const CROWN_WIN_COINS = 3;
export const CROWN_DAILY_MAX = 60;

/** 👑 이번 승리로 받을 왕의 하사금 💰. [todayCoins]는 오늘 이미 받은 💰 (0이면 오늘 첫 승리) */
export function crownCoins(todayCoins: number): number {
  const base = todayCoins <= 0 ? CROWN_FIRST_WIN_COINS : CROWN_WIN_COINS;
  return Math.max(0, Math.min(base, CROWN_DAILY_MAX - todayCoins));
}

/** 🌌 우주 햄스터: 승리 한 번에 얻는 ⭐ (랜덤 매칭 · 점수 걸린 친구 대전), ⭐ 몇 개면 💖 1개, 하루 최대 💖 */
export const SPACE_SKIN = "SPACE";
export const SPACE_STARS_RANDOM = 2;
export const SPACE_STARS_FRIEND = 1;
export const SPACE_STARS_PER_POTION = 10;
export const SPACE_DAILY_POTIONS = 3;

/**
 * 🌌 별 조각 [add]개를 더한 결과. [stars]는 지금 모은 ⭐ (0~9), [todayPotions]는 오늘 이미 바꾼 💖.
 * 10개가 되면 💖로 바뀌고, 오늘 💖를 다 받았으면 ⭐는 9개에서 멈춤 (다음 날 이어서).
 */
export function spaceStars(stars: number, add: number, todayPotions: number): { stars: number; potions: number; gained: number } {
  const now = Math.max(0, Math.min(SPACE_STARS_PER_POTION - 1, Math.floor(stars) || 0));
  const left = Math.max(0, SPACE_DAILY_POTIONS - todayPotions);
  let total = now + Math.max(0, add);
  const potions = Math.min(left, Math.floor(total / SPACE_STARS_PER_POTION));
  total -= potions * SPACE_STARS_PER_POTION;
  const next = Math.min(SPACE_STARS_PER_POTION - 1, total);
  return { stars: next, potions, gained: next + potions * SPACE_STARS_PER_POTION - now };
}

/** 🏴‍☠️ 해적 햄스터: 랜덤 매칭 승리 약탈 💰 (상대가 비싼 캐릭터면 더), 하루 최대 */
export const PIRATE_SKIN = "PIRATE";
export const PIRATE_WIN_COINS = 5;
export const PIRATE_BIG_COINS = 10;
export const PIRATE_DAILY_MAX = 40;
/** 🏴‍☠️ "대어"로 치는 상대 캐릭터: 👑 왕관 햄스터 (왕 = 부자) */
export const PIRATE_BIG_PREY = ["CROWN"];

/** 🏴‍☠️ 이번 승리로 약탈할 💰. [preyFx]는 진 상대의 효과 목록, [todayCoins]는 오늘 이미 받은 💰 */
export function pirateCoins(preyFx: string[], todayCoins: number): number {
  const base = preyFx.some((s) => PIRATE_BIG_PREY.includes(s)) ? PIRATE_BIG_COINS : PIRATE_WIN_COINS;
  return Math.max(0, Math.min(base, PIRATE_DAILY_MAX - todayCoins));
}

/** 🏴‍☠️ 🗺️ 보물지도: 해적으로 랜덤 매칭 몇 연승마다, 💰, 하루 최대 몇 장 */
export const PIRATE_MAP_STREAK = 3;
export const PIRATE_MAP_COINS = 20;
export const PIRATE_MAP_DAILY = 2;

/** 🗺️ [streak]연승이 됐을 때 받을 보물지도 💰 ([todayMaps]는 오늘 이미 찾은 지도 수) */
export function pirateMapCoins(streak: number, todayMaps: number): number {
  return streak > 0 && streak % PIRATE_MAP_STREAK === 0 && todayMaps < PIRATE_MAP_DAILY ? PIRATE_MAP_COINS : 0;
}

/** 🍼 길냥이: 질 때 동냥 💰, 하루 최대 */
export const STRAY_SKIN = "STRAY_CAT";
export const STRAY_LOSS_COINS = 5;
export const STRAY_DAILY_MAX = 20;

/** 🍼 이번 패배로 받을 동냥 💰. [todayCoins]는 오늘 이미 받은 💰 */
export function strayCoins(todayCoins: number): number {
  return Math.max(0, Math.min(STRAY_LOSS_COINS, STRAY_DAILY_MAX - todayCoins));
}

/** 🥷 닌자냥: 차례가 온 뒤 이 시간 안에 두면 번개 손 (앱엔 "3초", 통신 지연 몫으로 0.5초 여유) */
export const NINJA_SKIN = "NINJA_CAT";
export const NINJA_QUICK_MS = 3500;
export const NINJA_DAILY_MAX = 20;

/** 🥷 이번 수로 받을 번개 손 💰. [elapsedMs]는 차례가 온 뒤 걸린 시간, [todayCoins]는 오늘 이미 받은 💰 */
export function ninjaCoins(elapsedMs: number, todayCoins: number): number {
  if (!(elapsedMs >= 0 && elapsedMs <= NINJA_QUICK_MS)) return 0;
  return todayCoins < NINJA_DAILY_MAX ? 1 : 0;
}

/** 🕶️ 스파이냥: 훔칠 수 있는 효과 (대전 중이나 대전이 끝날 때 쓰이는 효과만. 출석·AI 전용·모습만인 캐릭터는 뺌) */
export const SPY_SKIN = "SPY_CAT";
export const SPY_STEALABLE = ["LUCKY_CAT", "DRAGON", "KNIGHT", "TREASURE", "SANTA", "CROWN", "SPACE", "PIRATE", "STRAY_CAT", "NINJA_CAT", "YARN_CAT", "BOX_CAT", "NIGHT_CAT"];
export const SPY_MAX_LOOT = 2;

/** 🕶️ 진 상대의 효과 목록 [preyFx]에서 훔칠 효과 (최대 2개, 👯 쌍둥이면 그 둘) */
export function spyLoot(preyFx: string[]): string[] {
  return [...new Set(preyFx.filter((s) => SPY_STEALABLE.includes(s)))].slice(0, SPY_MAX_LOOT);
}

/** 🕶️ 저장해 둔 훔친 효과 (이상한 값은 버림) */
export function cleanLoot(v: unknown): string[] {
  return Array.isArray(v) ? spyLoot(v.filter((s): s is string => typeof s === "string")) : [];
}

/** 🧶 털실냥: 분할할 때마다 💰, 하루 최대 */
export const YARN_SKIN = "YARN_CAT";
export const YARN_SPLIT_COINS = 2;
export const YARN_DAILY_MAX = 20;

/** 🧶 이번 분할로 받을 💰. [todayCoins]는 오늘 이미 받은 💰 */
export function yarnCoins(todayCoins: number): number {
  return Math.max(0, Math.min(YARN_SPLIT_COINS, YARN_DAILY_MAX - todayCoins));
}

/** 📦 상자냥: 뽁뽁이가 막았을 때 다시 챙길 확률(%)과 하루 최대 횟수 */
export const BOX_SKIN = "BOX_CAT";
export const BOX_SAVE_PCT = 50;
export const BOX_DAILY_MAX = 2;

/** 📦 이번에 막은 뽁뽁이를 다시 챙기는지. [todaySaves]는 오늘 이미 챙긴 횟수, [roll]은 0~1 난수 */
export function boxSave(todaySaves: number, roll: number): boolean {
  return todaySaves < BOX_DAILY_MAX && roll < BOX_SAVE_PCT / 100;
}

/** 🌙 밤냥이: 밤 시간(현지 [NIGHT_FROM]시 ~ 다음 날 [NIGHT_UNTIL]시) 랜덤 매칭 승리 💰, 하루 최대 */
export const NIGHT_SKIN = "NIGHT_CAT";
export const NIGHT_FROM = 21;
export const NIGHT_UNTIL = 3;
export const NIGHT_WIN_COINS = 8;
export const NIGHT_DAILY_MAX = 40;
/** 앱이 시간대를 안 보냈으면 한국 시간으로 봄 */
export const DEFAULT_TZ_MIN = 540;

/** 앱이 보낸 UTC와의 시차(분, UTC−12 ~ UTC+14). 이상한 값이면 null */
export function cleanTz(v: unknown): number | null {
  return typeof v === "number" && Number.isInteger(v) && v >= -720 && v <= 840 ? v : null;
}

/** [now]가 시차 [tzMin]인 곳에서 밤인지 (21시 ~ 새벽 3시 전) */
export function isNight(now: number, tzMin: unknown): boolean {
  const h = new Date(now + (cleanTz(tzMin) ?? DEFAULT_TZ_MIN) * 60_000).getUTCHours();
  return h >= NIGHT_FROM || h < NIGHT_UNTIL;
}

/** 🌙 이번 승리로 받을 💰 (밤이 아니면 0). [todayCoins]는 오늘 이미 받은 💰 */
export function nightCoins(now: number, tzMin: unknown, todayCoins: number): number {
  if (!isNight(now, tzMin)) return 0;
  return Math.max(0, Math.min(NIGHT_WIN_COINS, NIGHT_DAILY_MAX - todayCoins));
}

/** 🐈‍⬛ 아홉목숨냥: 매달 1일(한국 시간) 채워지는 목숨 수 (부활물약 대신 먼저 씀) */
export const NINE_SKIN = "NINE_CAT";
export const NINE_LIVES = 9;

/** 🐈‍⬛ 한국 시간 기준 이번 달 ("2026-12") */
export function monthKey(now: number): string {
  const d = new Date(now + 9 * 3_600_000);
  return `${d.getUTCFullYear()}-${String(d.getUTCMonth() + 1).padStart(2, "0")}`;
}

/** 🐈‍⬛ 이번 달에 남은 목숨. [month]·[used]는 프로필에 저장된 달과 그 달에 쓴 수 */
export function livesLeft(month: unknown, used: unknown, thisMonth: string): number {
  if (month !== thisMonth) return NINE_LIVES;
  const n = typeof used === "number" && used > 0 ? Math.floor(used) : 0;
  return Math.max(0, NINE_LIVES - n);
}

/** 🧧 신년 햄스터: 세뱃돈 💰와 확률(%) — 20 (30%) · 30 (25%) · 40 (20%) · 50 (15%) · 100 (10%) */
export const NEW_YEAR_SKIN = "NEW_YEAR";
export const NEW_YEAR_TABLE: [number, number][] = [[20, 30], [30, 25], [40, 20], [50, 15], [100, 10]];

/** 🧧 세뱃돈: [rand](0 이상 1 미만)로 표에서 하나 */
export function newYearCoins(rand: number): number {
  let acc = 0;
  for (const [coins, pct] of NEW_YEAR_TABLE) {
    acc += pct / 100;
    if (rand < acc) return coins;
  }
  return NEW_YEAR_TABLE[NEW_YEAR_TABLE.length - 1][0];
}

/** 계급 캐릭터: 팔지 않고, 점수가 이 이상이면 장착 가능 (🦄 유니콘 = 다이아 이상) */
export const RANK_SKINS: Record<string, number> = { UNICORN: 10001 };

export function isRankSkin(id: unknown): id is string {
  return typeof id === "string" && RANK_SKINS[id] !== undefined;
}

/** 🐼 출석 판다: 출석 보너스 */
export const PANDA_SKIN = "PANDA";
export const PANDA_CHECKIN_BONUS = 10;

/** 🐉 아기 용: 상대 방울을 터뜨릴 때 💰, 하루 최대 */
export const DRAGON_SKIN = "DRAGON";
export const DRAGON_POP_COINS = 2;
export const DRAGON_DAILY_MAX = 10;

/** 🐰 연승 토끼: 리본 최대 개수 */
export const RABBIT_SKIN = "RABBIT";
export const RABBIT_MAX_RIBBONS = 5;
/** 🐰 연승 보상 하루 최대 💰 */
export const RABBIT_DAILY_MAX = 30;

/**
 * 🐰 연승 토끼가 이겨서 [streak]연승이 됐을 때 받을 💰.
 * 3연승 5 · 5연승 15 · 6연승부터 이길 때마다 2. 오늘 이미 받은 [todayCoins]까지 합쳐 하루 최대 30
 * (10연승이면 5 + 15 + 2×5 = 30). 지면 연승이 처음부터라 다시 3연승하면 또 5.
 */
export function rabbitCoins(streak: number, todayCoins: number): number {
  const base = streak === 3 ? 5 : streak === 5 ? 15 : streak > 5 ? 2 : 0;
  return Math.max(0, Math.min(base, RABBIT_DAILY_MAX - todayCoins));
}

/** 이번에 아기 용이 받을 💰 (오늘 이미 받은 [todayCoins] 기준, 하루 최대를 넘지 않게) */
export function dragonCoins(todayCoins: number): number {
  return Math.max(0, Math.min(DRAGON_POP_COINS, DRAGON_DAILY_MAX - todayCoins));
}

/** 🛡️ 기사 햄스터 */
export const KNIGHT_SKIN = "KNIGHT";

/**
 * 🛡️ 기사의 방패: 이 판을 [skin]으로 져서 점수가 깎일 때, 오늘 아직 안 썼으면 막아 줌.
 * [shieldDay]는 마지막으로 방패를 쓴 날 (dayKey).
 */
export function knightShield(skin: unknown, lostPoints: number, shieldDay: unknown, today: string): boolean {
  return skin === KNIGHT_SKIN && lostPoints < 0 && shieldDay !== today;
}

/** 🎭 변신 햄스터 */
export const MORPH_SKIN = "MORPH";

/**
 * 🎭 이번 판에 변신할 캐릭터 후보: 변신 햄스터 자신 + 가진 유료 스킨 + 계급이 되는 계급 캐릭터.
 * 그 캐릭터의 효과(복햄이·불꽃·연승·유니콘·기사)가 그대로 적용돼요. 🐼 출석 효과는 장착 기준이라 안 됨.
 */
export function morphPool(ownedSkins: unknown, score: number): string[] {
  const owned = Array.isArray(ownedSkins) ? ownedSkins.filter((s): s is string => isCosmetic(s) && s !== MORPH_SKIN && s !== TWIN_SKIN) : [];
  const rank = Object.keys(RANK_SKINS).filter((k) => score >= RANK_SKINS[k]);
  return [MORPH_SKIN, ...new Set([...owned, ...rank])];
}

/** 후보 중 하나를 고름 ([rand]는 0 이상 1 미만) */
export function morphPick(ownedSkins: unknown, score: number, rand: number): string {
  const pool = morphPool(ownedSkins, score);
  return pool[Math.min(pool.length - 1, Math.floor(rand * pool.length))];
}

/** 📦 보물 햄스터 */
export const TREASURE_SKIN = "TREASURE";
export const TREASURE_CHANCE = 0.2;
export const TREASURE_DAILY_MAX = 2;
/** 보물상자에서 💖 부활물약이 나올 확률 (아니면 💰) */
export const TREASURE_POTION_CHANCE = 0.3;
export const TREASURE_COINS = [5, 10, 15, 20, 30];

/**
 * 📦 랜덤 매칭을 이긴 뒤 보물상자 굴리기. 오늘 이미 연 [todayCount]가 하루 최대면 안 열림.
 * [r1]: 상자가 열리는지, [r2]: 물약인지, [r3]: 💰 양 (모두 0 이상 1 미만). 안 열리면 null
 */
export function treasureRoll(todayCount: number, r1: number, r2: number, r3: number): { coins: number; potions: number } | null {
  if (todayCount >= TREASURE_DAILY_MAX || r1 >= TREASURE_CHANCE) return null;
  if (r2 < TREASURE_POTION_CHANCE) return { coins: 0, potions: 1 };
  return { coins: TREASURE_COINS[Math.min(TREASURE_COINS.length - 1, Math.floor(r3 * TREASURE_COINS.length))], potions: 0 };
}

/** 🔮 예언 햄스터 */
export const ORACLE_SKIN = "ORACLE";

/** 🔮 힌트를 쓴 AI 대전은 이겨도 얻는 점수가 절반 (올림) */
export function oracleWin(points: number, hinted: boolean): number {
  return hinted && points > 0 ? Math.ceil(points / 2) : points;
}

/** 👯 쌍둥이 햄스터 */
export const TWIN_SKIN = "TWIN";
export const TWIN_COUNT = 2;

/** 👯 쌍둥이가 고를 수 있는 캐릭터: 가진 유료 스킨(쌍둥이·변신 빼고) + 계급이 되는 계급 캐릭터 */
export function twinPool(ownedSkins: unknown, score: number): string[] {
  const owned = Array.isArray(ownedSkins)
    ? ownedSkins.filter((s): s is string => isCosmetic(s) && s !== TWIN_SKIN && s !== MORPH_SKIN)
    : [];
  const rank = Object.keys(RANK_SKINS).filter((k) => score >= RANK_SKINS[k]);
  return [...new Set([...owned, ...rank])];
}

/**
 * 👯 이번 판에 쌍둥이가 쓸 효과 2개: 고른 것([pick]) 중 아직 쓸 수 있는 것.
 * 하나도 안 골랐으면 고를 수 있는 것 중 앞의 2개
 */
export function twinFx(pick: unknown, ownedSkins: unknown, score: number): string[] {
  const pool = twinPool(ownedSkins, score);
  if (!Array.isArray(pick)) return pool.slice(0, TWIN_COUNT);
  return [...new Set(pick.filter((s): s is string => typeof s === "string" && pool.includes(s)))].slice(0, TWIN_COUNT);
}

/** 🎓 튜토리얼 완료 보상 (계정당 한 번) */
export const TUTORIAL_COINS = 20;
export const TUTORIAL_POTIONS = 1;

/** 🦄 유니콘 무지개 축복: 이길 때마다 💰, 하루 최대 */
export const UNICORN_SKIN = "UNICORN";
export const UNICORN_WIN_COINS = 3;
export const UNICORN_DAILY_MAX = 30;

/** 이번 승리로 유니콘이 받을 💰 (오늘 이미 받은 [todayCoins] 기준, 하루 최대를 넘지 않게) */
export function unicornCoins(todayCoins: number): number {
  return Math.max(0, Math.min(UNICORN_WIN_COINS, UNICORN_DAILY_MAX - todayCoins));
}

/** 장착한 [skin]을 실제로 가졌는지 (👯 쌍둥이가 [skin]을 골랐어도). 출석 효과(🐼 판다 · 🧧 신년) 판정용 */
export function skinEquipped(skin: string, equipped: unknown, ownedSkins: unknown, twinPick: unknown = null): boolean {
  const owns = (s: string) => Array.isArray(ownedSkins) && ownedSkins.includes(s);
  if (equipped === TWIN_SKIN && owns(TWIN_SKIN)) return Array.isArray(twinPick) && twinPick.includes(skin) && owns(skin);
  return equipped === skin && owns(skin);
}

/** 장착한 판다를 실제로 가졌는지 (👯 쌍둥이가 판다를 골랐어도) */
export function pandaEquipped(equipped: unknown, ownedSkins: unknown, twinPick: unknown = null): boolean {
  return skinEquipped(PANDA_SKIN, equipped, ownedSkins, twinPick);
}

/** 복냥이 효과 */
export const LUCKY_SKIN = "LUCKY_CAT";
export const LUCKY_CHANCE = 0.5;
export const LUCKY_DAILY_MAX = 30;

/**
 * 복냥이 공격 한 번의 결과: 💰 +1을 받는지.
 * [todayCount]는 오늘 이미 받은 개수 (하루 최대를 넘으면 굴리지 않음), [rand]는 0 이상 1 미만.
 */
export function luckyRoll(todayCount: number, rand: number): boolean {
  return todayCount < LUCKY_DAILY_MAX && rand < LUCKY_CHANCE;
}

export function isCosmetic(id: unknown): id is string {
  return typeof id === "string" && COSMETIC_SKINS[id] !== undefined;
}

/** 장착한 캐릭터가 "모습" 스킨이면 그 ID (무료 햄스터 · 가진 유료 스킨 · 계급이 되는 계급 캐릭터), 아니면 null */
export function lookSkin(equipped: unknown, ownedSkins: unknown, score = 0): string | null {
  if (isFreeSkin(equipped)) return equipped;
  if (isRankSkin(equipped) && score >= RANK_SKINS[equipped]) return equipped;
  if (isCosmetic(equipped) && Array.isArray(ownedSkins) && ownedSkins.includes(equipped)) return equipped;
  return null;
}

/** 기본 턴 시간 (상대가 동물을 쓰면 더 짧아짐) */
export const DEFAULT_TURN_MS = 20_000;

/** ⏱ 시계 햄스터인지 (작은·중간·큰) */
export function isClock(id: unknown): id is string {
  return typeof id === "string" && Object.prototype.hasOwnProperty.call(ANIMALS, id);
}

/**
 * ⏱ 지금 적용 중인 시계 햄스터 (장착 캐릭터와 따로, 1개만).
 * - 새 앱: `clock` 칸 (null이면 적용 안 함)
 * - 예전 앱·예전 데이터: `clock` 칸이 아예 없으면, 시계 햄스터를 장착(`equipped`)해 둔 것을 적용으로 봄
 * 가진 개수가 0이면 null.
 */
export function clockOf(clock: unknown, equipped: unknown, animals: unknown): string | null {
  const id = clock === undefined ? equipped : clock;
  if (!isClock(id)) return null;
  const left = animals && typeof animals === "object" ? (animals as Record<string, unknown>)[id] : 0;
  return typeof left === "number" && left > 0 ? id : null;
}

/** 상대가 장착한 동물에 따라 정해지는 내 턴 제한 시간. */
export function turnLimitAgainst(opponentEquipped: unknown): number {
  return typeof opponentEquipped === "string" && ANIMALS[opponentEquipped]
    ? ANIMALS[opponentEquipped].opponentTurnMs
    : DEFAULT_TURN_MS;
}

/**
 * 계급과 보너스. 앱의 game/Catalog.kt Rank·Tier와 같아야 합니다.
 * 흙(~1000) 0%, 구리(1001~1400) 5%, 은(1401~2000) 10%, 금(2001~4000) 15%,
 * 루비(4001~7000) 20%, 사파이어(7001~10000) 25%,
 * 다이아 I(10001~20000) 30% · II(20001~35000) 33% · III(35001~50000) 36%,
 * 핑크다이아 I(50001~70000) 40% · II(70001~100000) 43% · III(100001~) 46%.
 * 다이아·핑크다이아는 단계(I·II·III)마다 승리 점수가 1점씩 더 붙음 (기본 30점 기준 39·40·41 / 42·43·44).
 */
export const RANKS: { name: string; min: number; bonus: number }[] = [
  { name: "PINK_DIAMOND_3", min: 100001, bonus: 46 },
  { name: "PINK_DIAMOND_2", min: 70001, bonus: 43 },
  { name: "PINK_DIAMOND", min: 50001, bonus: 40 },
  { name: "DIAMOND_3", min: 35001, bonus: 36 },
  { name: "DIAMOND_2", min: 20001, bonus: 33 },
  { name: "DIAMOND", min: 10001, bonus: 30 },
  { name: "SAPPHIRE", min: 7001, bonus: 25 },
  { name: "RUBY", min: 4001, bonus: 20 },
  { name: "GOLD", min: 2001, bonus: 15 },
  { name: "SILVER", min: 1401, bonus: 10 },
  { name: "COPPER", min: 1001, bonus: 5 },
];

export function rankBonusPercent(score: number): number {
  return RANKS.find((r) => score >= r.min)?.bonus ?? 0;
}

/** 얻는 점수 [base]에 붙는 보너스 점수 (반올림). */
export function rankBonus(base: number, score: number): number {
  return base > 0 ? Math.round((base * rankBonusPercent(score)) / 100) : 0;
}

/**
 * 상점 결제 나누기: 상점 포인트(coins)를 먼저 쓰고 모자라면 점수(score)에서.
 * 둘을 합쳐도 모자라면 null.
 */
export function splitPayment(price: number, coins: number, score: number): { fromCoins: number; fromScore: number } | null {
  const fromCoins = Math.min(Math.max(coins, 0), price);
  const fromScore = price - fromCoins;
  return fromScore > Math.max(score, 0) ? null : { fromCoins, fromScore };
}

/** 국가 코드 정리: 영문 대문자 2글자만 (아니면 null) */
export function cleanCountry(raw: unknown): string | null {
  if (typeof raw !== "string") return null;
  const c = raw.trim().toUpperCase();
  return /^[A-Z]{2}$/.test(c) ? c : null;
}

/** 첫 구매 2배는 가입 후 7일 동안만 */
export const FIRST_BUY_WINDOW_MS = 7 * 86_400_000;
/** 7일 끝 무렵에 결제했는데 영수증 확인이 늦게 오는 경우를 위한 여유 (서버만) */
export const FIRST_BUY_GRACE_MS = 86_400_000;

/**
 * 이번 포인트 결제가 첫 구매 2배인지: 아직 포인트를 산 적 없고, 가입(createdAt, ms) 후 7일(+여유) 안.
 * 가입 시각을 모르는 옛 계정은 7일이 지난 것으로 봄.
 */
export function firstBuyBonus(firstBuyDone: unknown, createdAt: unknown, now: number): boolean {
  if (firstBuyDone === true) return false;
  if (typeof createdAt !== "number" || !Number.isFinite(createdAt)) return false;
  return now - createdAt < FIRST_BUY_WINDOW_MS + FIRST_BUY_GRACE_MS;
}
