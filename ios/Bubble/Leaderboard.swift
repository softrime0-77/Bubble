import BubbleCore
import SwiftUI

// 안드로이드 ui/Leaderboard.kt와 같은 랭킹 줄 이펙트와 프로필 카드.
// 계산은 모두 CGFloat로 (Double과 섞으면 컴파일러가 타입을 못 정함)
private let lbTau: CGFloat = .pi * 2
private func lcos(_ x: CGFloat) -> CGFloat { CGFloat(cos(Double(x))) }
private func lsin(_ x: CGFloat) -> CGFloat { CGFloat(sin(Double(x))) }

/// 랭킹 한 사람 (TOP 100 목록과 "내 주변 순위" 둘 다)
struct RankedPlayer: Identifiable, Equatable {
    var position: Int
    var uid: String
    var name: String
    var country: String?
    var score: Int
    var wins: Int?
    var losses: Int?
    /// 지금 보이는 캐릭터 (nil이면 기본 햄스터)
    var look: Animal?
    /// 🌈 땅을 사서 독립한 햄스터
    var land = false
    /// 📅 주간 랭킹이면 이번 주에 얻은 점수 (승패도 이번 주 것), 누적 랭킹이면 nil
    var weekPts: Int? = nil
    var id: String { uid }
}

/// 주간 점수 표시: +120점 / -10점
func weekPtsText(_ n: Int) -> String {
    let s = n > 0 ? "+\(n)" : "\(n)"
    return tr("\(s)점", "\(s) pts", zh: "\(s) 分", hi: "\(s) अंक", es: "\(s) pts", fr: "\(s) pts", ar: "\(s) نقطة", de: "\(s) Pkt", pt: "\(s) pts", ru: "\(s) очк.", ja: "\(s)点", th: "\(s) แต้ม", vi: "\(s) điểm", id: "\(s) poin", tw: "\(s) 分")
}

extension Profile {
    /// 다른 사람에게 보이는 캐릭터 (서버 lookSkin과 같은 규칙 + 남은 동물)
    var look: Animal? {
        guard let a = equipped else { return nil }
        if a.free { return a }
        if a.cosmetic && skins.contains(a) { return a }
        if a.rankOnly && score >= a.rankMin { return a }
        if a.consumable && animalCount(a) > 0 { return a }
        return nil
    }

    func ranked(_ position: Int) -> RankedPlayer {
        RankedPlayer(position: position, uid: uid, name: name, country: country, score: score, wins: wins, losses: losses, look: look.shownSkin, land: land)
    }
}

extension RankRow {
    var ranked: RankedPlayer {
        RankedPlayer(position: rank, uid: uid, name: name, country: country, score: score, wins: wins, losses: losses, look: look.shownSkin, land: land, weekPts: weekPts)
    }
}

/// 1위 10 → 10위 1 (빛 줄기·반짝이·테두리), 11~30위 0 (반짝이만), 그 밖은 -1 (효과 없음)
/// 랭킹 줄 반짝이는 천천히 움직이니 초당 30번이면 충분 (120Hz로 다 그리면 스크롤이 버벅임)
let rankFxFps: Double = 30

func rankFxLevel(_ position: Int) -> Int {
    if (1...10).contains(position) { return 11 - position }
    if (11...30).contains(position) { return 0 }
    return -1
}

private func medal(_ p: Int) -> String { p == 1 ? "🥇" : p == 2 ? "🥈" : p == 3 ? "🥉" : "\(p)" }

private func hsv(_ h: CGFloat, _ s: CGFloat, _ v: CGFloat) -> Color {
    Color(hue: Double(h.truncatingRemainder(dividingBy: 1)), saturation: Double(s), brightness: Double(v))
}

/// 순위별 줄 배경: 1위 금 · 2위 은 · 3위 동 · 4~10위 분홍 보라
private func rowColors(_ position: Int, _ hue: CGFloat) -> [Color] {
    switch position {
    case 1: return [Color(hex: 0xFFF6C2), Color(hex: 0xFFD54F), hsv((40 + hue * 20) / 360, 0.75, 1), Color(hex: 0xFFF0A8)]
    case 2: return [Color.white, Color(hex: 0xDCE3EA), Color(hex: 0xB8C4CF), Color(hex: 0xF1F4F8)]
    case 3: return [Color(hex: 0xFFEBD9), Color(hex: 0xFFC58F), Color(hex: 0xE59A5C), Color(hex: 0xFFE0C4)]
    default: return [Color(hex: 0xFFE6F2), Color(hex: 0xF3E6FF), Color(hex: 0xFFE6F2)]
    }
}

private func rainbow(_ hue: CGFloat) -> [Color] {
    (0..<7).map { i in hsv(hue + CGFloat(i) / 6, 0.55, 1) }
}

/// 네 갈래 반짝이
private func twinkleStar(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ color: Color) {
    var p = Path()
    let k = r * 1.6
    p.move(to: CGPoint(x: c.x, y: c.y - k))
    p.addQuadCurve(to: CGPoint(x: c.x + k, y: c.y), control: c)
    p.addQuadCurve(to: CGPoint(x: c.x, y: c.y + k), control: c)
    p.addQuadCurve(to: CGPoint(x: c.x - k, y: c.y), control: c)
    p.addQuadCurve(to: CGPoint(x: c.x, y: c.y - k), control: c)
    ctx.fill(p, with: .color(color))
}

/// 고정된 난수 (순위마다 같은 자리)
private func seeds(_ n: Int, _ seed: Int) -> [(CGFloat, CGFloat, CGFloat)] {
    var s = UInt64(seed * 2654435761 + 12345)
    func next() -> CGFloat {
        s = s &* 6364136223846793005 &+ 1442695040888963407
        return CGFloat((s >> 33) % 10_000) / 10_000
    }
    return (0..<n).map { _ in (next(), next(), next()) }
}

// MARK: - 랭킹 한 줄

/// 4~10위 테마색: 4~5위 보라 · 6~7위 하늘 · 8~10위 분홍
private func tierColor(_ position: Int) -> Color {
    switch position {
    case 1: return Color(hex: 0xFFC107)
    case 2: return Color(hex: 0xB0C4D6)
    case 3: return Color(hex: 0xFF9E57)
    case 4, 5: return Color(hex: 0xB388FF)
    case 6, 7: return Color(hex: 0x7FC8FF)
    default: return Color(hex: 0xFF8FC8)
    }
}

private func medalColor(_ position: Int) -> Color {
    switch position {
    case 4, 5: return Color(hex: 0x8A63D8)
    case 6, 7: return Color(hex: 0x4E95C8)
    case 8, 9, 10: return Color(hex: 0xC8609A)
    default: return UiColor.text
    }
}

struct RankingRowView: View {
    let p: RankedPlayer
    let me: Bool
    let onTap: () -> Void

    private var level: Int { rankFxLevel(p.position) }
    private var first: Bool { p.position == 1 }
    /// 화면 밖 줄은 반짝이를 멈춤 (TOP 100 줄이 다 같이 움직이면 스크롤이 끊김)
    @State private var onScreen = true

    var body: some View {
        Group {
            if first {
                FxTimeline(fps: rankFxFps, active: onScreen) { tl in
                    row(CGFloat(tl.date.timeIntervalSinceReferenceDate))
                }
            } else {
                row(0)
            }
        }
        .padding(.vertical, first ? 12 : level >= 8 ? 6 : level >= 1 ? 3 : 0)
        .trackOnScreen($onScreen)
    }

    private func row(_ time: CGFloat) -> some View {
        let breathe = 0.5 + 0.5 * lsin(time * 2.25)
        return Button(action: onTap) { content(time, breathe) }
            .buttonStyle(.plain)
            .scaleEffect(first ? 1 + 0.018 * breathe : 1)
    }

    private func nameText(_ time: CGFloat) -> some View {
        let name = (me ? t("(나) ") : "") + (p.land ? "🌈 " : "") + OnlineService.shared.shownName(p.uid, p.name)
        return Group {
            if first {
                // 금빛 그라데이션 글자가 흐르듯 움직임
                let x = (time / 2.2).truncatingRemainder(dividingBy: 1)
                Text(name).font(.system(size: 18, weight: .black)).lineLimit(1)
                    .foregroundColor(.clear)
                    .overlay(
                        LinearGradient(colors: [Color(hex: 0x6B3E00), Color(hex: 0xA86400), Color(hex: 0xD99A00), Color(hex: 0xA86400), Color(hex: 0x6B3E00)],
                                       startPoint: UnitPoint(x: x * 2 - 1, y: 0), endPoint: UnitPoint(x: x * 2 + 0.2, y: 0))
                            .mask(Text(name).font(.system(size: 18, weight: .black)).lineLimit(1))
                    )
                    .shadow(color: .white, radius: 3)
            } else if p.look == .unicorn {
                // 🦄 유니콘: 닉네임이 무지개색으로 흐름
                RainbowText(text: name, size: level >= 8 ? 16 : 15, lines: 1, active: onScreen)
            } else {
                Text(name).font(.system(size: level >= 8 ? 16 : 15, weight: level >= 1 ? .black : .regular))
                    .foregroundColor(UiColor.text).lineLimit(1)
            }
        }
    }

    private func content(_ time: CGFloat, _ breathe: CGFloat) -> some View {
        HStack(spacing: 6) {
            ZStack {
                if first {
                    Text("👑").font(.system(size: 16)).offset(y: -22 - 3 * breathe).rotationEffect(.degrees(Double(-12 + 8 * breathe)))
                }
                Text(medal(p.position))
                    .font(.system(size: p.position == 1 ? 30 : p.position <= 3 ? 24 : level >= 1 ? 18 : 15, weight: .black))
                    .foregroundColor(medalColor(p.position))
                    .lineLimit(1).minimumScaleFactor(0.7)
            }
            .frame(width: 44)
            Text(flag(p.country)).font(.system(size: first ? 18 : 16)).frame(width: 24)
            nameText(time)
            Spacer(minLength: 4)
            RankBadge(score: p.score).layoutPriority(1)
            // 점수는 한 줄로 끝까지 보이게 (자리가 모자라면 닉네임이 먼저 줄어들고, 그래도 모자라면 글자를 살짝 줄임)
            Text(p.weekPts.map(weekPtsText) ?? pts(p.score)).font(.system(size: first ? 16 : 15, weight: .black))
                .foregroundColor(first ? Color(hex: 0xC77700) : UiColor.primaryDark)
                .lineLimit(1).minimumScaleFactor(0.7)
                .layoutPriority(2)
        }
        .padding(.horizontal, 8).padding(.vertical, first ? 16 : level >= 8 ? 10 : level >= 1 ? 8 : 5)
        .background(RoundedRectangle(cornerRadius: level >= 1 ? 14 : 10).fill(me ? UiColor.primary.opacity(0.18) : .clear))
        .background(level >= 1 ? AnyView(RowFxView(position: p.position, level: level, active: onScreen)) : AnyView(EmptyView()))
        .overlay(level >= 0 ? AnyView(RowSparkles(position: p.position, level: level, active: onScreen).allowsHitTesting(false)) : AnyView(EmptyView()))
        .contentShape(Rectangle())
    }
}

/// 줄 뒤: 햇살(1~3위) · 후광 · 배경 · 빛 줄기 · 빛나는 테두리
private struct RowFxView: View {
    let position: Int
    let level: Int
    var active = true

    var body: some View {
        FxTimeline(fps: rankFxFps, active: active) { tl in
            let time = CGFloat(tl.date.timeIntervalSinceReferenceDate)
            ZStack {
                if level >= 8 {
                    Canvas(rendersAsynchronously: true) { ctx, size in drawRays(&ctx, size, time) }
                        .padding(-120)
                }
                Canvas(rendersAsynchronously: true) { ctx, size in drawHalo(&ctx, size, time) }.padding(-24)
                Canvas(rendersAsynchronously: true) { ctx, size in drawBody(&ctx, size, time) }
            }
        }
        .allowsHitTesting(false)
    }

    private func glow(_ time: CGFloat) -> CGFloat { 0.35 + 0.65 * (0.5 + 0.5 * lsin(time * 3.7)) }

    /// 메달 뒤에서 도는 햇살 (1위는 크고 길게). 캔버스가 사방 120 더 크니 그만큼 옮겨서 그림
    private func drawRays(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat) {
        let c = CGPoint(x: 120 + 30, y: size.height / 2)
        let rowW = size.width - 240
        let len = level == 10 ? rowW * 0.75 : rowW * 0.35
        let rays = level == 10 ? 16 : 10
        let g = glow(time)
        let alpha = level == 10 ? 0.32 + 0.18 * g : 0.18 + 0.08 * g
        let spin = time / 9 * lbTau
        let grad = Gradient(colors: [tierColor(position).opacity(Double(alpha)), .clear])
        for i in 0..<rays {
            let a0 = spin + CGFloat(i) / CGFloat(rays) * lbTau
            let w: CGFloat = i % 2 == 0 ? 0.09 : 0.05
            var path = Path()
            path.move(to: c)
            path.addLine(to: CGPoint(x: c.x + lcos(a0 - w) * len, y: c.y + lsin(a0 - w) * len))
            path.addLine(to: CGPoint(x: c.x + lcos(a0 + w) * len, y: c.y + lsin(a0 + w) * len))
            path.closeSubpath()
            ctx.fill(path, with: .radialGradient(grad, center: c, startRadius: 0, endRadius: len))
        }
    }

    /// 줄 바깥으로 번지는 빛 (위로 갈수록 크고 진하게)
    private func drawHalo(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat) {
        let g = glow(time)
        let lv = CGFloat(level)
        let a = (0.12 + lv * 0.035) * (0.6 + 0.4 * g)
        let tc = tierColor(position)
        let grow: CGFloat = level == 10 ? 6 * g : -10 + lv
        let rect = CGRect(origin: .zero, size: size).insetBy(dx: 10 - grow, dy: 14 - grow)
        let grad = Gradient(colors: [tc.opacity(Double(a)), tc.opacity(Double(a * 0.4)), .clear])
        ctx.fill(Path(roundedRect: rect, cornerRadius: 24),
                 with: .radialGradient(grad, center: CGPoint(x: size.width / 2, y: size.height / 2), startRadius: 0, endRadius: size.width * 0.55))
    }

    private func drawBody(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat) {
        let lv = CGFloat(level)
        let g = glow(time)
        let hue = (time / 3).truncatingRemainder(dividingBy: 1)
        let rect = CGRect(origin: .zero, size: size)
        let shape = Path(roundedRect: rect, cornerRadius: 14)
        let tc = tierColor(position)
        // 배경 (4~10위는 아래로 갈수록 옅게)
        let bgA: Double = position <= 3 ? 1 : Double(0.45 + lv * 0.07)
        let cols: [Color] = position <= 3 ? rowColors(position, hue) : [.white, tc.opacity(0.35), Color(hex: 0xFFE6F2), tc.opacity(0.25)]
        var body = ctx
        body.clip(to: shape)
        var bg = body
        bg.opacity = bgA
        bg.fill(Path(rect), with: .linearGradient(Gradient(colors: cols), startPoint: .zero, endPoint: CGPoint(x: size.width, y: size.height)))
        // 1위: 안쪽에서 맥박처럼 빛나는 금빛
        if level == 10 {
            body.fill(Path(rect), with: .radialGradient(Gradient(colors: [Color.white.opacity(Double(0.55 * g)), .clear]),
                                                        center: CGPoint(x: size.width * 0.3, y: size.height / 2), startRadius: 0, endRadius: size.width * 0.5))
        }
        // 빛 줄기 (1위 세 줄 · 2~3위 두 줄)
        let period = 1.2 + CGFloat(10 - level) * 0.17
        let shine = (time / period).truncatingRemainder(dividingBy: 1) * 1.8 - 0.4
        let n = level == 10 ? 3 : level >= 8 ? 2 : 1
        for k in 0..<n {
            let b = (shine + 0.4 + CGFloat(k) * 1.8 / CGFloat(n)).truncatingRemainder(dividingBy: 1.8) - 0.4
            let x = b * size.width
            let gr = Gradient(colors: [.clear, Color.white.opacity(Double(0.35 + lv * 0.05)), .clear])
            body.fill(Path(rect), with: .linearGradient(gr, startPoint: CGPoint(x: x - size.height, y: 0), endPoint: CGPoint(x: x + size.height, y: size.height)))
        }
        // 빛나는 테두리: 넓고 흐린 빛 + 선명한 선 (1위 무지개)
        let w: CGFloat = level == 10 ? 3 : level >= 8 ? 2.2 : 1 + lv * 0.15
        let shading: GraphicsContext.Shading
        if level == 10 {
            shading = .conicGradient(Gradient(colors: rainbow(hue)), center: CGPoint(x: size.width / 2, y: size.height / 2))
        } else if level >= 8 {
            shading = .linearGradient(Gradient(colors: Array(rowColors(position, hue).dropFirst())), startPoint: .zero, endPoint: CGPoint(x: size.width, y: size.height))
        } else {
            shading = .linearGradient(Gradient(colors: [tc, .white, tc]), startPoint: .zero, endPoint: CGPoint(x: size.width, y: size.height))
        }
        let inner = Path(roundedRect: rect.insetBy(dx: w / 2, dy: w / 2), cornerRadius: 14)
        var wide = ctx
        wide.opacity = Double((0.12 + lv * 0.025) * (0.5 + 0.5 * g))
        wide.stroke(inner, with: shading, lineWidth: w * 3.5)
        var line = ctx
        line.opacity = Double(0.55 + lv * 0.045)
        line.stroke(inner, with: shading, lineWidth: w)
    }
}

/// 줄 앞: 반짝이 (1위 32개 → 10위 5개, 11~30위 3개) · 떠오르는 빛가루 · 메달 주위 별빛.
/// 글자를 가리지 않게 위·아래 가장자리에만.
private struct RowSparkles: View {
    let position: Int
    let level: Int
    var active = true

    var body: some View {
        let count = level >= 1 ? 3 + level * 2 + (level == 10 ? 9 : 0) : 3
        let ss = seeds(count, position * 97 + 13)
        let motes = seeds(level >= 1 ? level * 2 - 2 + (level == 10 ? 4 : 0) : 0, position * 31 + 5)
        return FxTimeline(fps: rankFxFps, active: active) { tl in
            let time = CGFloat(tl.date.timeIntervalSinceReferenceDate)
            Canvas(rendersAsynchronously: true) { ctx, size in
                drawMotes(&ctx, size, time, motes)
                draw(&ctx, size, time, ss)
            }
        }
    }

    private func color(_ i: Int, _ hue: CGFloat) -> Color {
        if level == 10 { return [Color(hex: 0xFFF59D), .white, Color(hex: 0xFFD54F), hsv(hue + CGFloat(i) * 50 / 360, 0.45, 1)][i % 4] }
        if level >= 1 { return i % 2 == 0 ? .white : tierColor(position).opacity(0.8) }
        return i % 2 == 0 ? Color(hex: 0xFFE27A) : Color(hex: 0xFFB3D6)
    }

    private func drawMotes(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat, _ ms: [(CGFloat, CGFloat, CGFloat)]) {
        let rise = time / 2.6
        for (i, m) in ms.enumerated() {
            let q = (rise * (0.7 + m.2 * 0.6) + m.1).truncatingRemainder(dividingBy: 1)
            let x = (0.08 + m.0 * 0.88) * size.width + lsin((q * 2 + m.0) * lbTau) * 4
            let y = i % 2 == 0 ? size.height * (0.28 - q * 0.55) : size.height * (1.25 - q * 0.5)
            let a = lsin(q * .pi)
            let r = 1.4 + m.2 * 1.8 + CGFloat(level) * 0.12
            let col: Color = level == 10 ? (i % 3 == 0 ? .white : Color(hex: 0xFFD54F)) : (i % 2 == 0 ? .white : tierColor(position))
            ctx.fill(Path(ellipseIn: CGRect(x: x - r * 2.4, y: y - r * 2.4, width: r * 4.8, height: r * 4.8)), with: .color(col.opacity(Double(a * 0.35))))
            ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2)), with: .color(col.opacity(Double(a))))
        }
    }

    private func draw(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat, _ ss: [(CGFloat, CGFloat, CGFloat)]) {
        let tw = time / 1.5
        let hue = (time / 3).truncatingRemainder(dividingBy: 1)
        for (i, s) in ss.enumerated() {
            let speed = 1 + CGFloat(i % 3) * 0.2
            let p = (tw * speed + s.2).truncatingRemainder(dividingBy: 1)
            let a = lsin(p * .pi)
            let fy: CGFloat = s.1 < 0.5 ? -0.12 + s.1 * 0.4 : 0.92 + (s.1 - 0.5) * 0.4
            let pos = CGPoint(x: (0.03 + s.0 * 0.94) * size.width, y: fy * size.height)
            let base: CGFloat = level >= 1 ? 2.6 + CGFloat(level) * 0.5 : 2.6
            let maxA: CGFloat = level >= 1 ? 0.95 : 0.8
            twinkleStar(&ctx, pos, base * (0.4 + a * 0.8), color(i, hue).opacity(Double(a * maxA)))
        }
        // 1~3위: 메달 주위를 도는 별빛 (1위 5개)
        if level >= 8 {
            let n = level == 10 ? 5 : 2
            for k in 0..<n {
                let ang = (tw + CGFloat(k) / CGFloat(n)) * lbTau
                let pos = CGPoint(x: 30 + lcos(ang) * 24, y: size.height / 2 + lsin(ang) * 16)
                twinkleStar(&ctx, pos, level == 10 ? 4 : 3, Color(hex: 0xFFF8E1).opacity(0.95))
            }
        }
    }
}

// MARK: - 프로필 카드

private let confettiColors: [Color] = [Color(hex: 0xFFD54F), Color(hex: 0xFF7EB3), Color(hex: 0x7C6CF2), Color(hex: 0x6EE7B7), Color(hex: 0x7FC8FF), .white]

/// 랭킹 줄을 누르면 뜨는 작은 카드: 캐릭터 · 전체 닉네임 · 나라 · 계급 · 점수 · 전적. 순위가 높을수록 화려하게.
struct PlayerCardView: View {
    let p: RankedPlayer
    let me: Bool
    let onClose: () -> Void
    @State private var pop: CGFloat = 0

    private var level: Int { rankFxLevel(p.position) }
    private var first: Bool { p.position == 1 }
    private var tc: Color { tierColor(p.position) }

    var body: some View {
        ZStack {
            Color.black.opacity(0.35).ignoresSafeArea().onTapGesture(perform: onClose)
            TimelineView(.animation) { tl in
                let time = CGFloat(tl.date.timeIntervalSinceReferenceDate)
                ZStack {
                    Canvas { ctx, size in drawBackdrop(&ctx, size, time) }
                        .ignoresSafeArea().allowsHitTesting(false).opacity(Double(min(1, pop)))
                    cardBody(time)
                        .scaleEffect(0.6 + 0.4 * pop)
                        .opacity(Double(min(1, pop)))
                }
            }
        }
        .onAppear { withAnimation(.spring(response: 0.5, dampingFraction: 0.55)) { pop = 1 } }
    }

    private func glow(_ time: CGFloat) -> CGFloat { 0.4 + 0.6 * (0.5 + 0.5 * lsin(time * 3.5)) }

    // MARK: 배경 효과

    private func drawBackdrop(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat) {
        let c = CGPoint(x: size.width / 2, y: size.height / 2)
        let g = glow(time)
        let m = min(size.width, size.height)
        // 카드 뒤 빛 웅덩이
        let pa: CGFloat = level >= 1 ? 0.25 + CGFloat(level) * 0.04 : 0.18
        let pr = m * (0.45 + CGFloat(max(level, 0)) * 0.02)
        ctx.fill(Path(ellipseIn: CGRect(x: c.x - pr * 2, y: c.y - pr * 2, width: pr * 4, height: pr * 4)),
                 with: .radialGradient(Gradient(colors: [tc.opacity(Double(pa * g)), .clear]), center: c, startRadius: 0, endRadius: pr))
        if level >= 1 { drawRays(&ctx, c, m, time, g) }
        if level >= 8 { drawFireworks(&ctx, size, time) }
        drawStars(&ctx, size, time)
        drawMotes(&ctx, size, time)
        if level >= 8 { drawConfetti(&ctx, size, time) }
    }

    /// 도는 햇살: 1~10위, 1~3위는 반대로 도는 가는 햇살이 한 겹 더
    private func drawRays(_ ctx: inout GraphicsContext, _ c: CGPoint, _ m: CGFloat, _ time: CGFloat, _ g: CGFloat) {
        let r = m * (0.5 + CGFloat(level) * 0.03)
        let layers = level >= 8 ? 2 : 1
        for layer in 0..<layers {
            let rays = layer == 0 ? 8 + level * 2 : 12 + level
            let dir: CGFloat = layer == 0 ? 1 : -1.6
            let w: CGFloat = layer == 0 ? 0.1 : 0.035
            let col: Color = first && layer == 1 ? .white : tc
            let base: CGFloat = layer == 0 ? 0.22 + CGFloat(level) * 0.035 : 0.3
            let grad = Gradient(colors: [col.opacity(Double(base * (0.75 + 0.25 * g))), .clear])
            let spin = time / 16 * lbTau * dir
            for i in 0..<rays {
                let a0 = spin + CGFloat(i) / CGFloat(rays) * lbTau
                var path = Path()
                path.move(to: c)
                path.addLine(to: CGPoint(x: c.x + lcos(a0 - w) * r, y: c.y + lsin(a0 - w) * r))
                path.addLine(to: CGPoint(x: c.x + lcos(a0 + w) * r, y: c.y + lsin(a0 + w) * r))
                path.closeSubpath()
                ctx.fill(path, with: .radialGradient(grad, center: c, startRadius: 0, endRadius: r))
            }
        }
    }

    /// 1~3위: 카드 둘레에서 팡팡 터지는 폭죽 (1위는 셋)
    private func drawFireworks(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat) {
        let spots: [CGPoint] = [CGPoint(x: 0.18, y: 0.2), CGPoint(x: 0.84, y: 0.26), CGPoint(x: 0.5, y: 0.1)]
        let boom = (time / 1.5).truncatingRemainder(dividingBy: 3)
        let n = first ? 3 : 1
        for k in 0..<n {
            var q = boom - CGFloat(k)
            if q < 0 { q += 3 }
            guard q < 1 else { continue }
            let o = CGPoint(x: spots[k].x * size.width, y: spots[k].y * size.height)
            let rr = 30 + 60 * q
            let a = Double(1 - q)
            for i in 0..<14 {
                let ang = CGFloat(i) / 14 * lbTau
                let col = confettiColors[(i + k) % confettiColors.count]
                let pt = CGPoint(x: o.x + lcos(ang) * rr, y: o.y + lsin(ang) * rr + q * q * 30)
                let inner = CGPoint(x: o.x + lcos(ang) * rr * 0.6, y: o.y + lsin(ang) * rr * 0.6)
                var line = Path()
                line.move(to: inner)
                line.addLine(to: pt)
                ctx.stroke(line, with: .color(col.opacity(a * 0.5)), lineWidth: 1.5)
                let d = 3.2 - 1.6 * q
                ctx.fill(Path(ellipseIn: CGRect(x: pt.x - d, y: pt.y - d, width: d * 2, height: d * 2)), with: .color(col.opacity(a)))
            }
        }
    }

    private func drawStars(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat) {
        let ss = seeds(level >= 1 ? 14 + level * 5 : 10, p.position * 7 + 3)
        let tw = time / 1.6
        let hue = (time / 3).truncatingRemainder(dividingBy: 1)
        for (i, s) in ss.enumerated() {
            let q = (tw + s.2).truncatingRemainder(dividingBy: 1)
            let a = lsin(q * .pi)
            let col: Color = first ? hsv(hue + CGFloat(i) * 40 / 360, 0.4, 1) : (i % 2 == 0 ? .white : tc)
            let r = (3.5 + CGFloat(max(level, 0)) * 0.45) * (0.4 + a)
            twinkleStar(&ctx, CGPoint(x: s.0 * size.width, y: s.1 * size.height), r, col.opacity(Double(a)))
        }
    }

    private func drawMotes(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat) {
        let ms = seeds(level >= 1 ? 8 + level * 3 : 8, p.position * 11 + 1)
        let rise = time / 3.2
        for (i, m) in ms.enumerated() {
            let q = (rise * (0.6 + m.2 * 0.7) + m.1).truncatingRemainder(dividingBy: 1)
            let x = m.0 * size.width + lsin((q * 3 + m.0) * lbTau) * 8
            let y = size.height * (1.05 - q * 1.1)
            let a = lsin(q * .pi)
            let r = 2 + m.2 * 2.5
            let col: Color = first ? (i % 3 == 0 ? .white : Color(hex: 0xFFD54F)) : (i % 2 == 0 ? .white : tc)
            ctx.fill(Path(ellipseIn: CGRect(x: x - r * 2.6, y: y - r * 2.6, width: r * 5.2, height: r * 5.2)), with: .color(col.opacity(Double(a * 0.3))))
            ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2)), with: .color(col.opacity(Double(a))))
        }
    }

    /// 꽃가루 (1위 46 · 2~3위 20)
    private func drawConfetti(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat) {
        let cs = seeds(first ? 46 : 20, 41)
        let fall = time / 4.2
        for (i, s) in cs.enumerated() {
            let q = (fall * (0.7 + s.2 * 0.6) + s.1).truncatingRemainder(dividingBy: 1)
            let x = s.0 * size.width + lsin((q * 4 + s.0 * 7) * .pi) * 14
            let y = size.height * (q * 1.1 - 0.05)
            let h = 10 * (0.4 + 0.6 * abs(lcos((q * 6 + s.2) * lbTau)))
            ctx.fill(Path(CGRect(x: x - 3, y: y - h / 2, width: 6, height: h)), with: .color(confettiColors[i % confettiColors.count].opacity(0.9)))
        }
    }

    // MARK: 카드

    private var bg: [Color] {
        switch p.position {
        case 1: return [Color(hex: 0xFFFDF0), Color(hex: 0xFFEDB0), Color(hex: 0xFFD970)]
        case 2: return [Color.white, Color(hex: 0xEDF1F6), Color(hex: 0xD5DEE7)]
        case 3: return [Color(hex: 0xFFF8F1), Color(hex: 0xFFE2C8), Color(hex: 0xFFC898)]
        case 4...10: return [Color.white, tc.opacity(0.18), tc.opacity(0.35)]
        default: return [Color.white, Color(hex: 0xF6EEFF)]
        }
    }

    private func border(_ hue: CGFloat) -> AnyShapeStyle {
        if first { return AnyShapeStyle(AngularGradient(colors: rainbow(hue), center: .center)) }
        if level >= 8 { return AnyShapeStyle(LinearGradient(colors: Array(rowColors(p.position, hue).dropFirst()), startPoint: .topLeading, endPoint: .bottomTrailing)) }
        if level >= 1 { return AnyShapeStyle(LinearGradient(colors: [tc, .white, tc], startPoint: .topLeading, endPoint: .bottomTrailing)) }
        return AnyShapeStyle(LinearGradient(colors: [UiColor.primary.opacity(0.5), UiColor.accent.opacity(0.5)], startPoint: .leading, endPoint: .trailing))
    }

    private func cardBody(_ time: CGFloat) -> some View {
        let hue = (time / 3).truncatingRemainder(dividingBy: 1)
        let g = glow(time)
        let shape = RoundedRectangle(cornerRadius: 30)
        let bw: CGFloat = first ? 4 : level >= 1 ? 3 : 2
        return VStack(spacing: 4) {
            title(g)
            critter(time)
            info(time)
            if !me {
                // 🚩 신고 · 🚫 차단 (App Store 1.2)
                PlayerActionsMenu(uid: p.uid, name: p.name,
                                  label: AnyView(Text(tr("🚩 신고 · 🚫 차단", "🚩 Report · 🚫 Block", zh: "🚩 举报 · 🚫 屏蔽", hi: "🚩 रिपोर्ट · 🚫 ब्लॉक", es: "🚩 Denunciar · 🚫 Bloquear",
                                                         fr: "🚩 Signaler · 🚫 Bloquer", ar: "🚩 إبلاغ · 🚫 حظر", de: "🚩 Melden · 🚫 Blockieren", pt: "🚩 Denunciar · 🚫 Bloquear",
                                                         ru: "🚩 Жалоба · 🚫 Блок", ja: "🚩 通報 · 🚫 ブロック", th: "🚩 รายงาน · 🚫 บล็อก", vi: "🚩 Báo cáo · 🚫 Chặn", id: "🚩 Laporkan · 🚫 Blokir", tw: "🚩 檢舉 · 🚫 封鎖"))
                                    .font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.text.opacity(0.6))
                                    .padding(.horizontal, 12).padding(.vertical, 6)
                                    .overlay(Capsule().stroke(UiColor.text.opacity(0.25)))),
                                  onBlocked: onClose)
                    .padding(.top, 6)
            }
            closeButton.padding(.top, 10)
        }
        .padding(20)
        .frame(width: 290)
        .background(shape.fill(LinearGradient(colors: bg, startPoint: .top, endPoint: .bottom)))
        .overlay(Canvas { ctx, size in drawCardShine(&ctx, size, time) }.clipShape(shape).allowsHitTesting(false))
        .overlay(shape.strokeBorder(border(hue), lineWidth: bw))
        .background(level >= 1 ? AnyView(shape.stroke(border(hue), lineWidth: 8 + CGFloat(level) * 2.8).opacity(Double((0.18 + CGFloat(level) * 0.025) * g))) : AnyView(EmptyView()))
        .overlay(level >= 1 ? AnyView(Canvas { ctx, size in drawCorners(&ctx, size, time) }.allowsHitTesting(false)) : AnyView(EmptyView()))
        .onTapGesture {}
    }

    /// 카드를 훑고 지나가는 빛 줄기 (1~3위 두 줄)
    private func drawCardShine(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat) {
        let shine = (time / 2).truncatingRemainder(dividingBy: 1) * 2 - 0.5
        let n = level >= 8 ? 2 : 1
        let alpha: Double = level >= 1 ? 0.55 : 0.35
        for k in 0..<n {
            let b = (shine + 0.5 + CGFloat(k)).truncatingRemainder(dividingBy: 2) - 0.5
            let x = b * size.width
            let g = Gradient(colors: [.clear, Color.white.opacity(alpha), .clear])
            ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(g, startPoint: CGPoint(x: x - 45, y: 0), endPoint: CGPoint(x: x + 45, y: size.height * 0.4)))
        }
    }

    /// 카드 모서리에서 반짝이는 별 (1~10위)
    private func drawCorners(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat) {
        let corners = [CGPoint(x: 6, y: 6), CGPoint(x: size.width - 6, y: 8), CGPoint(x: size.width - 8, y: size.height - 6), CGPoint(x: 7, y: size.height - 8)]
        let tw = time / 1.6
        for (i, o) in corners.enumerated() {
            let q = (tw + CGFloat(i) * 0.25).truncatingRemainder(dividingBy: 1)
            let a = lsin(q * .pi)
            let col: Color = first ? Color(hex: 0xFFF59D) : .white
            twinkleStar(&ctx, o, (5 + CGFloat(level) * 0.5) * (0.5 + a * 0.7), col.opacity(Double(a)))
        }
    }

    /// 순위 리본
    @ViewBuilder private func title(_ g: CGFloat) -> some View {
        let n = p.position
        let label = tr("\(n)위", "#\(n)", zh: "第\(n)名", hi: "#\(n)", es: "#\(n)", fr: "#\(n)", ar: "#\(n)", de: "#\(n)", pt: "#\(n)", ru: "#\(n)", ja: "\(n)位", th: "#\(n)", vi: "#\(n)", id: "#\(n)", tw: "第\(n)名")
        let text = n <= 3 ? "\(medal(n)) \(label)" : label
        if level >= 1 {
            let cols: [Color] = n == 1 ? [Color(hex: 0xFFB300), Color(hex: 0xFFE082), Color(hex: 0xFFB300)]
                : n == 2 ? [Color(hex: 0x90A4AE), Color(hex: 0xECEFF1), Color(hex: 0x90A4AE)]
                : n == 3 ? [Color(hex: 0xE0803A), Color(hex: 0xFFD2A8), Color(hex: 0xE0803A)]
                : [tc, tc.opacity(0.5), tc]
            let fg: Color = n == 1 || n == 3 ? Color(hex: 0x5A3A00) : n == 2 ? Color(hex: 0x37474F) : .white
            Text(text)
                .font(.system(size: n == 1 ? 26 : 20, weight: .black)).foregroundColor(fg)
                .padding(.horizontal, 18).padding(.vertical, 4)
                .background(Capsule().fill(LinearGradient(colors: cols, startPoint: .leading, endPoint: .trailing)))
                .overlay(Capsule().stroke(Color.white.opacity(0.8), lineWidth: 2))
                .scaleEffect(1 + 0.04 * g * (n == 1 ? 1 : 0.4))
        } else {
            Text(text).font(.system(size: 18, weight: .black)).foregroundColor(UiColor.primaryDark)
        }
    }

    /// 캐릭터: 뒤에서 빛나는 후광 · 빛 고리 · 도는 별빛 · 1위 왕관
    private func critter(_ time: CGFloat) -> some View {
        let bob = lsin(time * 2.85)
        let sz: CGFloat = first ? 130 : level >= 1 ? 112 : 100
        return ZStack(alignment: .top) {
            Canvas { ctx, size in drawCritterGlow(&ctx, size, time) }.frame(width: sz + 40, height: sz + 40)
            // 랭킹에서는 장착한 게 없으면 모두 기본 햄스터 (대전 중 고양이/햄스터 보기와 상관없이)
            Critter(side: .hamster, skin: p.look ?? .hamster, happy: true)
                .frame(width: sz, height: sz).offset(y: 20 + bob * 4)
            if first {
                Text("👑").font(.system(size: 40)).offset(y: -6 + bob * 3).rotationEffect(.degrees(Double(bob * 8)))
            }
        }
        .frame(width: sz + 40, height: sz + 40)
    }

    private func drawCritterGlow(_ ctx: inout GraphicsContext, _ size: CGSize, _ time: CGFloat) {
        let c = CGPoint(x: size.width / 2, y: size.height / 2)
        let r = min(size.width, size.height) / 2
        let g = glow(time)
        let hue = (time / 3).truncatingRemainder(dividingBy: 1)
        let a: CGFloat = level >= 1 ? 0.35 + CGFloat(level) * 0.04 : 0.25
        ctx.fill(Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)),
                 with: .radialGradient(Gradient(colors: [tc.opacity(Double(a * g)), .clear]), center: c, startRadius: 0, endRadius: r))
        if level >= 8 {
            let rr = r * 0.88
            let cols: [Color] = first ? rainbow(hue) : [tc, tc.opacity(0.2), tc, tc.opacity(0.2), tc]
            var ring = ctx
            ring.opacity = 0.7
            ring.stroke(Path(ellipseIn: CGRect(x: c.x - rr, y: c.y - rr, width: rr * 2, height: rr * 2)),
                        with: .conicGradient(Gradient(colors: cols), center: c), lineWidth: 3)
        }
        let n = level >= 8 ? 6 : level >= 1 ? 3 : 0
        let tw = time / 1.6
        for k in 0..<n {
            let ang = (tw + CGFloat(k) / CGFloat(n)) * lbTau
            let pos = CGPoint(x: c.x + lcos(ang) * r * 0.88, y: c.y + lsin(ang) * r * 0.88)
            twinkleStar(&ctx, pos, first ? 6 : 4.5, (first ? Color(hex: 0xFFF59D) : Color.white).opacity(0.95))
        }
    }

    @ViewBuilder private func nameView(_ time: CGFloat) -> some View {
        let name = (me ? t("(나) ") : "") + (p.land ? "🌈 " : "") + OnlineService.shared.shownName(p.uid, p.name)
        if first {
            let x = (time / 2).truncatingRemainder(dividingBy: 1)
            Text(name).font(.system(size: 22, weight: .black)).multilineTextAlignment(.center).lineLimit(3)
                .fixedSize(horizontal: false, vertical: true)
                .foregroundColor(.clear)
                .overlay(
                    LinearGradient(colors: [Color(hex: 0x6B3E00), Color(hex: 0xA86400), Color(hex: 0xD99A00), Color(hex: 0xA86400), Color(hex: 0x6B3E00)],
                                   startPoint: UnitPoint(x: x * 2 - 1, y: 0), endPoint: UnitPoint(x: x * 2 + 0.2, y: 0))
                        .mask(Text(name).font(.system(size: 22, weight: .black)).multilineTextAlignment(.center).lineLimit(3))
                )
                .shadow(color: .white, radius: 4)
        } else {
            Text(name).font(.system(size: 20, weight: .black)).foregroundColor(UiColor.text)
                .multilineTextAlignment(.center).lineLimit(3).fixedSize(horizontal: false, vertical: true)
        }
    }

    private func info(_ time: CGFloat) -> some View {
        VStack(spacing: 4) {
            nameView(time)
            Text("\(flag(p.country)) \(countryName(p.country).isEmpty ? tr("알 수 없음", "Unknown", zh: "未知", hi: "अज्ञात", es: "Desconocido", fr: "Inconnu", ar: "غير معروف", de: "Unbekannt", pt: "Desconhecido", ru: "Неизвестно", ja: "不明", th: "ไม่ทราบ", vi: "Không rõ", id: "Tidak diketahui", tw: "未知") : countryName(p.country))")
                .font(.system(size: 15)).foregroundColor(UiColor.text.opacity(0.8))
            Text("🐾 " + (p.look?.label ?? tr("기본 햄스터", "Basic Hamster", zh: "基础仓鼠", hi: "साधारण हैम्स्टर", es: "Hámster básico", fr: "Hamster de base", ar: "هامستر عادي", de: "Standardhamster", pt: "Hamster básico", ru: "Обычный хомяк", ja: "ふつうのハムスター", th: "แฮมสเตอร์พื้นฐาน", vi: "Hamster cơ bản", id: "Hamster dasar", tw: "基礎倉鼠")))
                .font(.system(size: 13)).foregroundColor(UiColor.text.opacity(0.7))
            // 🌈 독립했는지 (땅을 샀으면 칭호, 아니면 아직 고양이 왕국)
            Group { if p.land { IndependentBadge() } else { NotIndependentBadge() } }.padding(.top, 2)
            RankBadge(score: p.score, large: true).padding(.top, 8)
            Text(pts(p.score)).font(.system(size: first ? 26 : 22, weight: .black))
                .foregroundColor(first ? Color(hex: 0xC77700) : UiColor.primaryDark).padding(.top, 4)
            if let wp = p.weekPts {
                Text(tr("📅 이번 주 ", "📅 This week ", zh: "📅 本周 ", hi: "📅 इस हफ़्ते ", es: "📅 Esta semana ", fr: "📅 Cette semaine ", ar: "📅 هذا الأسبوع ", de: "📅 Diese Woche ", pt: "📅 Esta semana ", ru: "📅 За неделю ", ja: "📅 今週 ", th: "📅 สัปดาห์นี้ ", vi: "📅 Tuần này ", id: "📅 Minggu ini ", tw: "📅 本週 ") + weekPtsText(wp))
                    .font(.system(size: 15, weight: .black)).foregroundColor(UiColor.accent)
            }
            if let w = p.wins, let l = p.losses {
                Text((p.weekPts != nil ? tr("이번 주 ", "This week ", zh: "本周 ", hi: "इस हफ़्ते ", es: "Semana: ", fr: "Semaine : ", ar: "هذا الأسبوع ", de: "Woche: ", pt: "Semana: ", ru: "Неделя: ", ja: "今週 ", th: "สัปดาห์นี้ ", vi: "Tuần này ", id: "Minggu ini ", tw: "本週 ") : "") + tr("\(w)승 \(l)패", "\(w)W \(l)L", zh: "\(w)胜 \(l)负", hi: "\(w) जीत \(l) हार", es: "\(w)V \(l)D", fr: "\(w)V \(l)D", ar: "\(w) فوز \(l) خسارة", de: "\(w)S \(l)N", pt: "\(w)V \(l)D", ru: "\(w)В \(l)П", ja: "\(w)勝 \(l)敗", th: "ชนะ \(w) แพ้ \(l)", vi: "\(w)T \(l)B", id: "\(w)M \(l)K", tw: "\(w)勝 \(l)負"))
                    .font(.system(size: 14)).foregroundColor(UiColor.text.opacity(0.7))
            }
        }
    }

    private var closeButton: some View {
        let cols: [Color] = first ? [Color(hex: 0xFFB300), Color(hex: 0xFF7EB3), Color(hex: 0x7C6CF2)] : [UiColor.primary, UiColor.accent]
        return Button(action: onClose) {
            Text(tr("닫기", "Close", zh: "关闭", hi: "बंद करें", es: "Cerrar", fr: "Fermer", ar: "إغلاق", de: "Schließen", pt: "Fechar", ru: "Закрыть", ja: "閉じる", th: "ปิด", vi: "Đóng", id: "Tutup", tw: "關閉"))
                .font(.system(size: 16, weight: .black)).foregroundColor(.white)
                .frame(maxWidth: .infinity).padding(.vertical, 11)
                .background(Capsule().fill(LinearGradient(colors: cols, startPoint: .leading, endPoint: .trailing)))
        }
        .buttonStyle(.plain)
    }
}

/// 무지개색으로 흐르는 글자 (🦄 유니콘 이름·무지개 축복)
struct RainbowText: View {
    let text: String
    var size: CGFloat = 17
    var lines: Int = 3
    var active: Bool = true

    private static let colors: [Color] = [Color(hex: 0xE5397A), Color(hex: 0xE07A00), Color(hex: 0x2E9E4F), Color(hex: 0x2B7FD6), Color(hex: 0x7B4BD8), Color(hex: 0xE5397A)]

    var body: some View {
        FxTimeline(active: active) { tl in
            let x = CGFloat(tl.date.timeIntervalSinceReferenceDate / 2.4).truncatingRemainder(dividingBy: 1)
            label.foregroundColor(.clear)
                .overlay(
                    LinearGradient(colors: Self.colors, startPoint: UnitPoint(x: x - 1, y: 0), endPoint: UnitPoint(x: x + 1, y: 0))
                        .mask(label)
                )
        }
    }

    private var label: some View {
        Text(text).font(.system(size: size, weight: .black)).lineLimit(lines).multilineTextAlignment(.center)
    }
}

// MARK: - 📅 주간 / 🏆 누적 랭킹 탭

/// 랭킹 탭: 📅 주간 · 🏆 누적
struct RankTabsView: View {
    let weekly: Bool
    let onSelect: (Bool) -> Void

    var body: some View {
        HStack(spacing: 0) {
            tab(true, tr("📅 주간 랭킹", "📅 Weekly", zh: "📅 每周排行", hi: "📅 साप्ताहिक", es: "📅 Semanal", fr: "📅 Hebdo", ar: "📅 أسبوعي", de: "📅 Woche", pt: "📅 Semanal", ru: "📅 Неделя", ja: "📅 週間", th: "📅 รายสัปดาห์", vi: "📅 Tuần", id: "📅 Mingguan", tw: "📅 每週排行"))
            tab(false, tr("🏆 누적 랭킹", "🏆 All-time", zh: "🏆 累计排行", hi: "🏆 कुल", es: "🏆 Total", fr: "🏆 Total", ar: "🏆 الإجمالي", de: "🏆 Gesamt", pt: "🏆 Geral", ru: "🏆 Всё время", ja: "🏆 累計", th: "🏆 ตลอดกาล", vi: "🏆 Mọi thời đại", id: "🏆 Sepanjang masa", tw: "🏆 累計排行"))
        }
        .padding(3)
        .background(Capsule().fill(UiColor.primary.opacity(0.10)))
    }

    private func tab(_ w: Bool, _ label: String) -> some View {
        let on = w == weekly
        return Button { onSelect(w) } label: {
            Text(label).font(.system(size: 14, weight: .black)).lineLimit(1)
                .foregroundColor(on ? .white : UiColor.text)
                .frame(maxWidth: .infinity).padding(.vertical, 8)
                .background(Capsule().fill(on ? UiColor.primary : Color.clear))
        }
        .buttonStyle(.plain)
    }
}

/// 남은 시간: "3일 4시간" / "5시간 12분" / "12분"
private func leftText(_ sec: TimeInterval) -> String {
    let m = max(0, Int(sec / 60))
    let d = m / 1440, h = (m % 1440) / 60, mm = m % 60
    if d > 0 { return tr("\(d)일 \(h)시간", "\(d)d \(h)h", zh: "\(d)天\(h)小时", hi: "\(d) दिन \(h) घंटे", es: "\(d) d \(h) h", fr: "\(d) j \(h) h", ar: "\(d) ي \(h) س", de: "\(d) T \(h) Std", pt: "\(d) d \(h) h", ru: "\(d) д \(h) ч", ja: "\(d)日\(h)時間", th: "\(d) วัน \(h) ชม.", vi: "\(d) ngày \(h) giờ", id: "\(d) hr \(h) j", tw: "\(d)天\(h)小時") }
    if h > 0 { return tr("\(h)시간 \(mm)분", "\(h)h \(mm)m", zh: "\(h)小时\(mm)分", hi: "\(h) घंटे \(mm) मिनट", es: "\(h) h \(mm) min", fr: "\(h) h \(mm) min", ar: "\(h) س \(mm) د", de: "\(h) Std \(mm) Min", pt: "\(h) h \(mm) min", ru: "\(h) ч \(mm) мин", ja: "\(h)時間\(mm)分", th: "\(h) ชม. \(mm) นาที", vi: "\(h) giờ \(mm) phút", id: "\(h) j \(mm) m", tw: "\(h)小時\(mm)分") }
    return tr("\(mm)분", "\(mm)m", zh: "\(mm)分", hi: "\(mm) मिनट", es: "\(mm) min", fr: "\(mm) min", ar: "\(mm) د", de: "\(mm) Min", pt: "\(mm) min", ru: "\(mm) мин", ja: "\(mm)分", th: "\(mm) นาที", vi: "\(mm) phút", id: "\(mm) m", tw: "\(mm)分")
}

/// 📅 주간 랭킹: 남은 시간 · 보상표 · 내 순위/예상 보상 · TOP 100
struct WeeklyRankingView: View {
    let w: WeeklyRanking?
    let myUid: String
    /// 🔔 처음 한 번 알림 허용을 물어봐도 되는지 (튜토리얼·환영 팝업이 끝난 뒤)
    var autoAskPush = false
    let onCard: (RankedPlayer) -> Void

    var body: some View {
        VStack(spacing: 8) {
            Text(tr("이번 주(월요일 0시~, 한국 시간) 대전으로 얻은 점수 순위예요. 매주 0점부터 다시 시작!",
                    "Ranked by points won in battles this week (from Monday 00:00 KST). Everyone restarts at 0 each week!",
                    zh: "按本周（韩国时间周一 0 点起）对战获得的分数排名。每周从 0 分重新开始！",
                    hi: "इस हफ़्ते मुकाबलों में जीते अंकों से रैंकिंग (सोमवार 00:00 KST से)। हर हफ़्ते सब 0 से शुरू!", es: "Puntos ganados en batallas esta semana (desde el lunes 00:00 KST). ¡Cada semana se empieza de 0!",
                    fr: "Points gagnés en combat cette semaine (depuis lundi 00h KST). Tout le monde repart de 0 chaque semaine !",
                    ar: "الترتيب حسب النقاط المكتسبة في مباريات هذا الأسبوع (من الاثنين 00:00 بتوقيت كوريا). الجميع يبدأ من 0 كل أسبوع!", de: "Punkte aus Duellen dieser Woche (ab Montag 0 Uhr KST). Jede Woche startet alle bei 0!",
                    pt: "Pontos ganhos em batalhas nesta semana (desde segunda 00h KST). Toda semana recomeça do 0!",
                    ru: "Очки за бои на этой неделе (с понедельника 00:00 KST). Каждую неделю все начинают с 0!",
                    ja: "今週（韓国時間の月曜0時から）対戦で得た点数の順位。毎週0点から再スタート！", th: "จัดอันดับตามแต้มที่ได้จากการแข่งสัปดาห์นี้ (ตั้งแต่จันทร์ 00:00 เวลาเกาหลี) ทุกคนเริ่มจาก 0 ใหม่ทุกสัปดาห์!", vi: "Xếp theo điểm thắng được trong tuần (từ 00:00 thứ Hai giờ Hàn Quốc). Mọi người về 0 mỗi tuần!", id: "Diurutkan dari poin yang didapat di laga minggu ini (sejak Senin 00:00 KST). Semua mulai dari 0 tiap minggu!", tw: "按本週（韓國時間週一 0 點起）對戰獲得的分數排名。每週從 0 分重新開始！"))
                .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.8))
                .frame(maxWidth: .infinity, alignment: .leading)
            Text(tr("🎁 보상은 월요일 0시 5분에 들어와요 · 1위 💰1000 · 2위 700 · 3위 500 · 4~10위 300 · 11~100위 100 · 그 밖에 대전 1판 이상 50",
                    "🎁 Rewards arrive Monday 00:05 (KST) · #1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100 · Everyone else with 1+ battle 50",
                    zh: "🎁 奖励在周一 0:05（韩国时间）发放 · 第1名 💰1000 · 第2名 700 · 第3名 500 · 4–10名 300 · 11–100名 100 · 其他对战 1 局以上 50",
                    hi: "🎁 इनाम सोमवार 00:05 (KST) को · #1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100 · 1+ मुकाबला खेलने वाले बाकी सभी 50", es: "🎁 Los premios llegan el lunes 00:05 (KST) · #1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100 · Resto con 1+ batalla 50",
                    fr: "🎁 Récompenses lundi 00h05 (KST) · #1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100 · Les autres avec 1+ combat 50",
                    ar: "🎁 تصل المكافآت الاثنين 00:05 (بتوقيت كوريا) · #1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100 · كل من لعب مباراة واحدة على الأقل 50", de: "🎁 Belohnung Montag 0:05 Uhr (KST) · #1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100 · Alle anderen ab 1 Duell 50",
                    pt: "🎁 Prêmios chegam segunda 00h05 (KST) · #1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100 · Demais com 1+ batalha 50",
                    ru: "🎁 Награды в пн в 00:05 (KST) · #1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100 · Остальным за 1+ бой 50",
                    ja: "🎁 報酬は月曜0時5分に届くよ · 1位💰1000 · 2位700 · 3位500 · 4〜10位300 · 11〜100位100 · それ以外も対戦1回以上で50", th: "🎁 รางวัลมาถึงวันจันทร์ 00:05 (เวลาเกาหลี) · #1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100 · คนอื่นที่แข่ง 1 ครั้งขึ้นไป 50", vi: "🎁 Thưởng phát lúc 00:05 thứ Hai (giờ Hàn) · #1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100 · Người khác chơi 1+ trận 50", id: "🎁 Hadiah tiba Senin 00:05 (KST) · #1 💰1000 · #2 700 · #3 500 · #4–10 300 · #11–100 100 · Lainnya dengan 1+ laga 50", tw: "🎁 獎勵在週一 0:05（韓國時間）發放 · 第1名 💰1000 · 第2名 700 · 第3名 500 · 4–10名 300 · 11–100名 100 · 其他對戰 1 局以上 50"))
                .font(.system(size: 11)).foregroundColor(UiColor.text.opacity(0.7))
                .frame(maxWidth: .infinity, alignment: .leading)
            if let w {
                if !w.lastTop.isEmpty { LastWeekPodium(top: w.lastTop, myUid: myUid) }
                TimelineView(.periodic(from: .now, by: 30)) { tl in
                    summary(w, left: w.endsAt.timeIntervalSince(tl.date))
                }
                PushToggleRow(autoAsk: autoAskPush)
                if w.rows.isEmpty {
                    Text(tr("이번 주 첫 1위의 주인공이 되어 보세요! 🏆", "Be this week's first #1! 🏆", zh: "成为本周第一个第 1 名吧！🏆", hi: "इस हफ़्ते के पहले #1 बनें! 🏆", es: "¡Sé el primer #1 de la semana! 🏆", fr: "Sois le premier #1 de la semaine ! 🏆", ar: "كن أول #1 هذا الأسبوع! 🏆", de: "Werde die erste Nr. 1 der Woche! 🏆", pt: "Seja o primeiro #1 da semana! 🏆", ru: "Станьте первым #1 недели! 🏆", ja: "今週最初の1位になろう！🏆", th: "มาเป็นที่ 1 คนแรกของสัปดาห์นี้! 🏆", vi: "Hãy là người #1 đầu tiên tuần này! 🏆", id: "Jadilah #1 pertama minggu ini! 🏆", tw: "成為本週第一個第 1 名吧！🏆"))
                        .font(.system(size: 13)).foregroundColor(UiColor.text.opacity(0.7))
                }
                ForEach(w.rows) { row in
                    let r = row.ranked
                    RankingRowView(p: r, me: row.uid == myUid) { onCard(r) }
                }
            } else {
                Text(tr("불러오는 중…", "Loading…", zh: "加载中…", hi: "लोड हो रहा है…", es: "Cargando…", fr: "Chargement…", ar: "جارٍ التحميل…", de: "Lädt…", pt: "Carregando…", ru: "Загрузка…", ja: "読み込み中…", th: "กำลังโหลด…", vi: "Đang tải…", id: "Memuat…", tw: "載入中…"))
                    .font(.system(size: 13)).foregroundColor(UiColor.text.opacity(0.6))
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }

    private func summary(_ w: WeeklyRanking, left: TimeInterval) -> some View {
        let lt = leftText(left)
        return VStack(alignment: .leading, spacing: 2) {
            Text(tr("⏳ 마감까지 \(lt) 남음", "⏳ Ends in \(lt)", zh: "⏳ 距离截止还有 \(lt)", hi: "⏳ \(lt) में खत्म", es: "⏳ Termina en \(lt)", fr: "⏳ Fin dans \(lt)",
                    ar: "⏳ ينتهي خلال \(lt)", de: "⏳ Endet in \(lt)", pt: "⏳ Termina em \(lt)", ru: "⏳ До конца \(lt)", ja: "⏳ 締め切りまであと\(lt)", th: "⏳ ปิดในอีก \(lt)", vi: "⏳ Kết thúc sau \(lt)", id: "⏳ Berakhir dalam \(lt)", tw: "⏳ 距離截止還有 \(lt)"))
                .font(.system(size: 14, weight: .black)).foregroundColor(Color(hex: 0x8A5A00))
            if let r = w.myRank {
                let p = weekPtsText(w.myPts)
                Text(tr("📍 내 순위: \(r)위 · \(p)", "📍 My rank: #\(r) · \(p)", zh: "📍 我的排名：第 \(r) 名 · \(p)", hi: "📍 मेरी रैंक: #\(r) · \(p)", es: "📍 Mi puesto: #\(r) · \(p)", fr: "📍 Mon rang : #\(r) · \(p)",
                        ar: "📍 ترتيبي: #\(r) · \(p)", de: "📍 Mein Platz: #\(r) · \(p)", pt: "📍 Minha posição: #\(r) · \(p)", ru: "📍 Моё место: #\(r) · \(p)", ja: "📍 自分の順位：\(r)位 · \(p)", th: "📍 อันดับของฉัน: #\(r) · \(p)", vi: "📍 Hạng của tôi: #\(r) · \(p)", id: "📍 Peringkatku: #\(r) · \(p)", tw: "📍 我的排名：第 \(r) 名 · \(p)"))
                    .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.text)
                Text(w.myCoins > 0
                     ? tr("이대로 끝나면 💰 \(w.myCoins) 받아요!", "Finish like this and get 💰 \(w.myCoins)!", zh: "保持这样就能获得 💰 \(w.myCoins)！", hi: "ऐसे ही खत्म करें और पाएँ 💰 \(w.myCoins)!", es: "¡Si terminas así, ganas 💰 \(w.myCoins)!", fr: "Finis comme ça et gagne 💰 \(w.myCoins) !",
                          ar: "أنهِ هكذا واحصل على 💰 \(w.myCoins)!", de: "So ins Ziel: 💰 \(w.myCoins)!", pt: "Terminando assim, ganha 💰 \(w.myCoins)!", ru: "Так держать — получите 💰 \(w.myCoins)!", ja: "このままなら💰 \(w.myCoins)もらえる！", th: "จบแบบนี้รับ 💰 \(w.myCoins)!", vi: "Giữ vậy đến cuối để nhận 💰 \(w.myCoins)!", id: "Selesai begini dapat 💰 \(w.myCoins)!", tw: "保持這樣就能獲得 💰 \(w.myCoins)！")
                     : tr("랜덤 매칭이나 점수 걸린 친구 대전을 1판만 해도 💰50! TOP 100(이번 주 0점 초과)이면 더 많이 받아요", "Play 1 random or ranked friend battle for 💰50! Reach the TOP 100 (over 0 pts) for more",
                          zh: "随机匹配或计分好友对战打 1 局就有 💰50！进入 TOP 100（本周分数大于 0）奖励更多", hi: "💰50 के लिए 1 रैंडम या अंकों वाला दोस्त मुकाबला खेलें! और ज़्यादा के लिए TOP 100 (0 अंक से ऊपर) में आएँ", es: "¡Juega 1 batalla aleatoria o con amigos por puntos y gana 💰50! En el TOP 100 (más de 0 pts) ganas más", fr: "Fais 1 combat aléatoire ou entre amis avec points pour 💰50 ! Dans le TOP 100 (plus de 0 pt), c'est plus",
                          ar: "العب مباراة عشوائية أو مباراة أصدقاء بنقاط واحدة لتحصل على 💰50! وادخل أفضل 100 (فوق 0 نقطة) لتحصل على أكثر", de: "1 Zufalls- oder Freundesduell um Punkte = 💰50! In den TOP 100 (über 0 Pkt) gibt's mehr", pt: "Jogue 1 batalha aleatória ou com amigo valendo pontos e ganhe 💰50! No TOP 100 (mais de 0 pts) ganha mais", ru: "Сыграйте 1 случайный бой или бой с другом на очки — 💰50! В ТОП-100 (больше 0 очков) — больше",
                          ja: "ランダムマッチかポイントを賭けた友だち対戦を1回で💰50！TOP100（今週0点より多い）ならもっと", th: "แข่งแบบสุ่มหรือแข่งเดิมพันแต้มกับเพื่อน 1 ครั้งรับ 💰50! ติด TOP 100 (แต้มมากกว่า 0) ได้มากกว่า", vi: "Chơi 1 trận ngẫu nhiên hoặc đấu bạn có cược điểm để nhận 💰50! Vào TOP 100 (hơn 0 điểm) nhận nhiều hơn", id: "Main 1 laga acak atau laga teman berpoin dapat 💰50! Masuk TOP 100 (lebih dari 0 poin) dapat lebih", tw: "隨機配對或計分好友對戰打 1 局就有 💰50！進入 TOP 100（本週分數大於 0）獎勵更多"))
                    .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.75))
            } else {
                Text(tr("📍 이번 주 아직 대전 기록이 없어요. 한 판 하고 순위에 올라 보세요!", "📍 No battles yet this week. Play one to get on the board!",
                        zh: "📍 本周还没有对战记录。打一局上榜吧！", hi: "📍 इस हफ़्ते अभी कोई मुकाबला नहीं। बोर्ड पर आने के लिए एक खेलें!", es: "📍 Aún no has jugado esta semana. ¡Juega para aparecer!", fr: "📍 Pas encore de combat cette semaine. Joue pour apparaître !",
                        ar: "📍 لا مباريات بعد هذا الأسبوع. العب واحدة لتظهر في اللوحة!", de: "📍 Diese Woche noch kein Duell. Spiel eins, um aufzutauchen!", pt: "📍 Nenhuma batalha nesta semana. Jogue para aparecer!",
                        ru: "📍 На этой неделе ещё нет боёв. Сыграйте, чтобы попасть в рейтинг!", ja: "📍 今週はまだ対戦がありません。1戦してランクインしよう！", th: "📍 สัปดาห์นี้ยังไม่ได้แข่ง เล่นสักตาเพื่อขึ้นกระดาน!", vi: "📍 Tuần này chưa đấu trận nào. Chơi một trận để lên bảng!", id: "📍 Belum ada laga minggu ini. Main satu untuk masuk papan!", tw: "📍 本週還沒有對戰記錄。打一局上榜吧！"))
                    .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.text)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 12).padding(.vertical, 10)
        .background(RoundedRectangle(cornerRadius: 16).fill(LinearGradient(colors: [Color(hex: 0xFFF3C4), Color(hex: 0xFFE1F0)], startPoint: .leading, endPoint: .trailing)))
    }
}

/// 🏆 지난주 TOP 3: 2위 · 1위 · 3위 단상 (이름 · 그 주 점수 · 받은 💰)
struct LastWeekPodium: View {
    let top: [RankRow]
    let myUid: String

    var body: some View {
        VStack(spacing: 6) {
            Text(tr("🏆 지난주 TOP 3", "🏆 Last week's TOP 3", zh: "🏆 上周 TOP 3", hi: "🏆 पिछले हफ़्ते के TOP 3", es: "🏆 TOP 3 de la semana pasada", fr: "🏆 TOP 3 de la semaine dernière", ar: "🏆 أفضل 3 الأسبوع الماضي", de: "🏆 TOP 3 der letzten Woche", pt: "🏆 TOP 3 da semana passada", ru: "🏆 ТОП-3 прошлой недели", ja: "🏆 先週のTOP3", th: "🏆 TOP 3 สัปดาห์ที่แล้ว", vi: "🏆 TOP 3 tuần trước", id: "🏆 TOP 3 minggu lalu", tw: "🏆 上週 TOP 3"))
                .font(.system(size: 14, weight: .black)).foregroundColor(Color(hex: 0x8A5A00))
            HStack(alignment: .bottom, spacing: 0) {
                // 가운데가 1위 (2위 · 1위 · 3위)
                ForEach([1, 0, 2], id: \.self) { i in
                    VStack(spacing: 1) {
                        if i < top.count {
                            let r = top[i]
                            Text(["🥇", "🥈", "🥉"][i]).font(.system(size: i == 0 ? 30 : 24))
                            Text((r.uid == myUid ? tr("(나) ", "(me) ", zh: "(我) ", hi: "(मैं) ", es: "(yo) ", fr: "(moi) ", ar: "(أنا) ", de: "(ich) ", pt: "(eu) ", ru: "(я) ", ja: "(自分) ", th: "(ฉัน) ", vi: "(tôi) ", id: "(aku) ", tw: "(我) ") : "") + (r.land ? "🌈 " : "") + OnlineService.shared.shownName(r.uid, r.name))
                                .font(.system(size: i == 0 ? 14 : 13, weight: .black)).foregroundColor(UiColor.text).lineLimit(1)
                            Text(weekPtsText(r.weekPts ?? 0)).font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.accent)
                            Text("💰\([1000, 700, 500][i])").font(.system(size: 11)).foregroundColor(UiColor.text.opacity(0.6))
                            // 단상
                            RoundedRectangle(cornerRadius: 6)
                                .fill([Color(hex: 0xFFD54F), Color(hex: 0xCFD8DC), Color(hex: 0xFFB27A)][i])
                                .frame(height: i == 0 ? 22 : i == 1 ? 14 : 8)
                                .padding(.horizontal, 10).padding(.top, 4)
                        }
                    }
                    .frame(maxWidth: .infinity)
                }
            }
        }
        .padding(.horizontal, 8).padding(.vertical, 10)
        .frame(maxWidth: .infinity)
        .background(RoundedRectangle(cornerRadius: 16).fill(LinearGradient(colors: [Color(hex: 0xFFF8E1), Color(hex: 0xFFEEF6)], startPoint: .top, endPoint: .bottom)))
    }
}
