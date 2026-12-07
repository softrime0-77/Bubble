// 📊 판매 통계 (관리자 화면). 순수 함수만 모아 테스트하기 쉽게 분리.
//
// salesDaily/{YYYY-MM-DD (한국 날짜)}:
//   items: { [아이템]: { qty: 산 개수, orders: 구매 건수, coins: 쓴 💰 상점 포인트, score: 쓴 점수 } }
// buyItem(상점)에서 살 때마다 늘어남. 이 기록은 배포한 날부터 쌓임 (그 전 판매는 없음).
// 현금 결제는 purchases 컬렉션에 처음부터 남아 있어서 거기서 바로 셈.

export interface SaleStat {
  qty: number;
  orders: number;
  coins: number;
  score: number;
}

export interface PaidStat {
  n: number;
  refunded: number;
}

export type Period = "today" | "week" | "month" | "all";
export const PERIODS: Period[] = ["today", "week", "month", "all"];

/** 한 번 판 것을 그날 문서에 더할 값 (숫자만, 서버가 FieldValue.increment로 바꿈) */
export function saleDelta(count: number, fromCoins: number, fromScore: number): SaleStat {
  const n = (v: number) => (Number.isFinite(v) && v > 0 ? Math.floor(v) : 0);
  return { qty: n(count), orders: 1, coins: n(fromCoins), score: n(fromScore) };
}

/** [today](YYYY-MM-DD)부터 거꾸로 [n]일 (오늘 포함) */
export function daysBack(today: string, n: number): string[] {
  const base = Date.parse(`${today}T00:00:00Z`);
  return Array.from({ length: n }, (_, i) => new Date(base - i * 86_400_000).toISOString().slice(0, 10));
}

function num(v: unknown): number {
  return typeof v === "number" && Number.isFinite(v) ? v : 0;
}

/** salesDaily 문서들(id = 날짜, items)을 기간별로 합침 */
export function sumSales(docs: { id: string; items: unknown }[], today: string): Record<Period, Record<string, SaleStat>> {
  const week = new Set(daysBack(today, 7));
  const month = new Set(daysBack(today, 30));
  const out: Record<Period, Record<string, SaleStat>> = { today: {}, week: {}, month: {}, all: {} };
  for (const d of docs) {
    if (d.items === null || typeof d.items !== "object") continue;
    const periods: Period[] = ["all"];
    if (month.has(d.id)) periods.push("month");
    if (week.has(d.id)) periods.push("week");
    if (d.id === today) periods.push("today");
    for (const [item, raw] of Object.entries(d.items as Record<string, unknown>)) {
      if (raw === null || typeof raw !== "object") continue;
      const r = raw as Record<string, unknown>;
      for (const p of periods) {
        const s = (out[p][item] ??= { qty: 0, orders: 0, coins: 0, score: 0 });
        s.qty += num(r.qty);
        s.orders += num(r.orders);
        s.coins += num(r.coins);
        s.score += num(r.score);
      }
    }
  }
  return out;
}

/** 결제 기록 문서 id로 스토어 (apple_ · onestore_ · 나머지는 Google Play) */
export function storeOf(purchaseId: string): "apple" | "onestore" | "play" {
  if (purchaseId.startsWith("apple_")) return "apple";
  if (purchaseId.startsWith("onestore_")) return "onestore";
  return "play";
}

export interface PurchaseRow {
  id: string;
  productId: unknown;
  at: unknown;
  revokedAt: unknown;
}

/** 현금 결제 기록을 기간별 · 상품별로 (환불된 건 수도). 스토어별 건수는 all 기간만 */
export function sumPaid(rows: PurchaseRow[], today: string): {
  periods: Record<Period, Record<string, PaidStat>>;
  stores: Record<string, number>;
} {
  const week = new Set(daysBack(today, 7));
  const month = new Set(daysBack(today, 30));
  const periods: Record<Period, Record<string, PaidStat>> = { today: {}, week: {}, month: {}, all: {} };
  const stores: Record<string, number> = {};
  for (const r of rows) {
    const pid = typeof r.productId === "string" && r.productId ? r.productId : "?";
    const at = num(r.at);
    // 한국 날짜 (friend.ts dayKey와 같은 방식)
    const day = at > 0 ? new Date(at + 9 * 3600_000).toISOString().slice(0, 10) : "";
    const refunded = r.revokedAt ? 1 : 0;
    const ps: Period[] = ["all"];
    if (month.has(day)) ps.push("month");
    if (week.has(day)) ps.push("week");
    if (day === today) ps.push("today");
    for (const p of ps) {
      const s = (periods[p][pid] ??= { n: 0, refunded: 0 });
      s.n += 1;
      s.refunded += refunded;
    }
    const st = storeOf(r.id);
    stores[st] = (stores[st] ?? 0) + 1;
  }
  return { periods, stores };
}
