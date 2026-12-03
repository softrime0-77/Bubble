// 🚩 신고 처리 · ⛔ 이용 정지 (관리자 화면에서 씀). 순수 함수만 두어 테스트할 수 있게 함

/** reports/{신고자_대상} 문서 한 건 */
export interface ReportDoc {
  reporter: string;
  target: string;
  targetName: string;
  reason: string;
  gameId: string | null;
  at: number;
  status: string;
}

/** 관리자 화면에 보여줄, 대상 한 명에 대한 신고 묶음 */
export interface ReportGroup {
  target: string;
  targetName: string;
  /** 사유별 건수 (name · cheat · abuse · other) */
  reasons: Record<string, number>;
  /** 서로 다른 신고자 수 (같은 사람이 다시 신고하면 한 건으로 합쳐짐) */
  reporters: number;
  lastAt: number;
  /** 대전 중에 신고된 판 (최근 것부터 최대 5개) */
  gameIds: string[];
}

/** 처리 안 된(open) 신고를 대상별로 묶음. 신고한 사람이 많은 순 → 최근 순 */
export function groupReports(docs: ReportDoc[]): ReportGroup[] {
  const by = new Map<string, ReportGroup & { who: Set<string> }>();
  for (const d of [...docs].sort((a, b) => b.at - a.at)) {
    if (d.status !== "open" || !d.target) continue;
    let g = by.get(d.target);
    if (!g) {
      // 가장 최근 신고 때의 닉네임
      g = { target: d.target, targetName: d.targetName, reasons: {}, reporters: 0, lastAt: d.at, gameIds: [], who: new Set() };
      by.set(d.target, g);
    }
    g.reasons[d.reason] = (g.reasons[d.reason] ?? 0) + 1;
    g.who.add(d.reporter);
    if (d.gameId && !g.gameIds.includes(d.gameId) && g.gameIds.length < 5) g.gameIds.push(d.gameId);
  }
  return [...by.values()]
    .map(({ who, ...g }) => ({ ...g, reporters: who.size }))
    .sort((a, b) => b.reporters - a.reporters || b.lastAt - a.lastAt);
}

/** 관리자가 닉네임을 강제로 바꿀 때 기본 이름 (Player + 숫자 4자리) */
export function placeholderName(rand: number): string {
  return `Player${String(Math.floor(Math.max(0, Math.min(0.9999, rand)) * 10000)).padStart(4, "0")}`;
}

/** 신고 처리 결과 */
export const RESOLUTIONS = ["dismissed", "renamed", "banned"] as const;
export type Resolution = (typeof RESOLUTIONS)[number];

export function cleanResolution(v: unknown): Resolution | null {
  return typeof v === "string" && (RESOLUTIONS as readonly string[]).includes(v) ? (v as Resolution) : null;
}

/** 이용 정지된 계정에 돌려줄 오류 표시 (앱이 이걸 보고 안내 문구를 띄움) */
export const BANNED_DETAILS = { banned: true } as const;
