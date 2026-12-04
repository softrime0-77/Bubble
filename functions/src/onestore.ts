/**
 * 원스토어 인앱 결제 서버 API (API V7) 도우미.
 * 순수 함수만 두어 테스트하기 쉽게 함. 실제 호출은 index.ts의 verifyOneStorePurchase.
 *
 * - 토큰 발급: POST {host}/v7/oauth/token (form: grant_type=client_credentials, client_id, client_secret)
 * - 구매 확인: GET  {host}/v7/apps/{clientId}/purchases/inapp/products/{productId}/{purchaseToken}
 *   헤더: Authorization: Bearer {access_token}, x-market-code: MKT_ONE(한국 원스토어)
 *   응답: purchaseState 0 = 결제 완료, 1 = 취소(환불)
 */

/** 상용 서버 */
export const ONESTORE_HOST = "https://iap-apis.onestore.net";
/** 개발(샌드박스) 서버: 원스토어 개발자센터의 "결제 테스트"로 산 영수증은 여기서만 확인됨 */
export const ONESTORE_SANDBOX_HOST = "https://sbpp.onestore.net";
/** 한국 원스토어 마켓 코드 (글로벌 원스토어는 MKT_GLB) */
export const ONESTORE_MARKET = "MKT_ONE";

export function oneStoreTokenUrl(host: string): string {
  return `${host}/v7/oauth/token`;
}

export function oneStoreTokenBody(clientId: string, clientSecret: string): string {
  return new URLSearchParams({ grant_type: "client_credentials", client_id: clientId, client_secret: clientSecret }).toString();
}

export function oneStorePurchaseUrl(host: string, clientId: string, productId: string, token: string): string {
  return (
    `${host}/v7/apps/${encodeURIComponent(clientId)}/purchases/inapp/products/` +
    `${encodeURIComponent(productId)}/${encodeURIComponent(token)}`
  );
}

/** 구매 확인 응답 중 쓰는 부분 */
export interface OneStorePurchase {
  purchaseState?: number;
  consumptionState?: number;
  acknowledgementState?: number;
  purchaseId?: string;
  quantity?: number;
}

/** 결제 완료(취소·환불 아님)인지 */
export function oneStorePaid(p: OneStorePurchase | null | undefined): boolean {
  return !!p && p.purchaseState === 0;
}

/** 공백·경로 문자가 든 이상한 토큰은 원스토어 서버에 보내지 않음 */
export function validOneStoreToken(token: string): boolean {
  return token.length > 0 && token.length <= 1024 && /^[^\s/?#%\\]+$/.test(token);
}
