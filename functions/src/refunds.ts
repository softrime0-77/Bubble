/**
 * 💸 환불된 결제 되돌리기 도우미 (순수 함수만, 실제 처리는 index.ts).
 *
 * - Google Play: 하루 한 번 Voided Purchases API로 환불·취소된 결제를 가져옴
 * - App Store: App Store Server Notifications V2의 REFUND 알림
 * - 원스토어: 하루 한 번 최근 결제를 다시 조회해 purchaseState 1(취소·환불)이면
 *
 * 되돌리는 것: 광고 제거면 noAds 끄기(다른 스토어에서 산 광고 제거가 남아 있으면 그대로),
 * 포인트 상품이면 지급했던 포인트를 빼기(가진 것보다 많이는 빼지 않음 → 0 아래로 안 내려감).
 */

/** 영수증 문서 id (purchases/{id}): 토큰에서 문서 id에 못 쓰는 글자를 _로 */
export function purchaseDocId(token: string, prefix = ""): string {
  return prefix + token.replace(/[^A-Za-z0-9_-]/g, "_").slice(0, 1400);
}

/** Voided Purchases API는 최근 30일까지만 조회됨 */
export const PLAY_VOIDED_WINDOW_MS = 30 * 24 * 60 * 60 * 1000;

export function playVoidedUrl(pkg: string, startTime: number, pageToken?: string): string {
  const q = new URLSearchParams({ startTime: String(startTime), maxResults: "1000" });
  if (pageToken) q.set("token", pageToken);
  return `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodeURIComponent(pkg)}/purchases/voidedpurchases?${q}`;
}

export interface VoidedPurchase {
  purchaseToken?: string;
  orderId?: string;
  voidedTimeMillis?: string;
  /** 0 기타, 1 후회, 2 상품 미수령, 3 결함, 4 실수 구매, 5 사기, 6 친구 결제, 7 차지백 */
  voidedReason?: number;
  /** 0 사용자, 1 개발자, 2 Google */
  voidedSource?: number;
}

export interface VoidedPage {
  voidedPurchases?: VoidedPurchase[];
  tokenPagination?: { nextPageToken?: string };
}

/** 원스토어: 다시 조회해 볼 기간 (이보다 오래된 결제는 보지 않음) */
export const ONESTORE_RECHECK_MS = 60 * 24 * 60 * 60 * 1000;

/** App Store 알림 종류 → 할 일 */
export function appleNotificationAction(type: unknown): "revoke" | "restore" | null {
  if (type === "REFUND" || type === "REVOKE") return "revoke";
  if (type === "REFUND_REVERSED") return "restore";
  return null;
}

/**
 * 환불된 포인트 상품에서 뺄 포인트.
 * 이미 써 버려서 모자라면 가진 만큼만 빼고(0 아래로 안 내려감), 모자란 만큼은 shortfall로 기록.
 */
export function refundDeduction(granted: number, coins: number): { deduct: number; shortfall: number } {
  const g = Math.max(0, Math.floor(Number(granted) || 0));
  const have = Math.max(0, Math.floor(Number(coins) || 0));
  const deduct = Math.min(g, have);
  return { deduct, shortfall: g - deduct };
}
