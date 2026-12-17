import BubbleCore
import SwiftUI

// 안드로이드 ui/Marks.kt와 같은 "맞은 방울 흔적" (모습만, 승패에는 영향 없음).
// 계산은 모두 CGFloat로 (Double과 섞으면 컴파일러가 타입을 못 정함)
private let mTau: CGFloat = .pi * 2
private func mcos(_ x: CGFloat) -> CGFloat { CGFloat(cos(Double(x))) }
private func msin(_ x: CGFloat) -> CGFloat { CGFloat(sin(Double(x))) }
private func clamp(_ x: CGFloat) -> CGFloat { min(1, max(0, x)) }

enum MarkKind: CaseIterable {
    case ice, gold, heart, claw, stamp, ink, snow, bamboo, fire, hop, magic, stardust, jewel, twinHeart, paw, seed, splash, check, flag, slash, leaf, galaxy, wave, shuriken

    static func of(_ skin: Animal?, _ side: Side) -> MarkKind {
        switch skin {
        case .snowHamster: return .ice
        case .goldHamster: return .gold
        case .pinkCat: return .heart
        case .blackCat: return .claw
        case .luckyCat: return .stamp
        case .octopus: return .splash   // 💧 물햄스터: 물보라
        case .penguin: return .snow
        case .panda: return .check      // 💮 출석 햄스터: 출석 도장
        case .dragon: return .fire
        case .rabbit: return .flag      // 🚩 연승 햄스터: Win 깃발
        case .unicorn: return .magic
        case .knight: return .slash     // 🛡️ 기사 햄스터: 칼로 쓱 베기
        case .morph: return .leaf       // 🎭 변신 햄스터: 나뭇잎 위장 → 펑!
        case .treasure: return .jewel   // 📦 보물 햄스터: 보석·금화가 퐁퐁
        case .oracle: return .stardust  // 🔮 예언 햄스터: 수정구슬 별가루
        case .twin: return .twinHeart   // 👯 쌍둥이 햄스터: 쌍둥이 하트
        case .santa: return .snow       // 🎅 산타 햄스터: 눈이 소복이
        case .newYear: return .stamp    // 🧧 신년 햄스터: 빨간 福 도장
        case .crown: return .gold       // 👑 왕관 햄스터: 왕실 금빛 코팅
        case .space: return .galaxy     // 🌌 우주 햄스터: 은하수 별가루
        case .pirate: return .wave      // 🏴‍☠️ 해적 햄스터: 큰 파도가 촤악
        case .traitorCat: return .paw   // 🐱 배신냥: 고양이 발도장
        case .strayCat: return .paw     // 🍼 길냥이: 고양이 발도장
        case .ninjaCat: return .shuriken // 🥷 닌자냥: 수리검이 휙 날아와 콱
        case .spyCat: return .claw      // 🕶️ 스파이냥: 몰래 할퀴기
        case .yarnCat: return .paw      // 🧶 털실냥: 말랑 젤리 발도장
        case .boxCat: return .stamp     // 📦 상자냥: 택배 도장 쾅
        case .nightCat: return .stardust // 🌙 밤냥이: 별빛 가루
        case .nineCat: return .fire     // 🐈‍⬛ 아홉목숨냥: 목숨 불꽃
        case .hamster: return .seed
        default: return SideLook.of(side) == .cat ? .paw : .seed
        }
    }

    /// 흔적 소리 (기본 고양이·햄스터는 통!)
    var sfx: Music.Sfx {
        switch self {
        case .ice: return .markIce
        case .gold, .jewel: return .markGold
        case .heart, .twinHeart: return .markHeart
        case .claw: return .markClaw
        case .stamp: return .markStamp
        case .ink: return .markInk
        case .snow: return .markSnow
        case .bamboo: return .markBamboo
        case .fire: return .markFire
        case .hop: return .markHop
        case .magic, .stardust, .galaxy: return .markMagic
        case .paw, .seed: return .hit
        case .splash, .wave: return .markSplash
        // 💮 출석 도장 · 🚩 깃발 (비슷한 소리 재사용)
        case .check: return .markStamp
        case .flag: return .markHop
        case .slash, .shuriken: return .markSlash
        case .leaf: return .markLeaf
        }
    }
}

struct HitMark: Identifiable, Equatable {
    let id = UUID()
    let at: CGPoint
    let kind: MarkKind
    /// 공격한 쪽이 🚩 독립 햄스터면 캐릭터 흔적 위에 무지개 깃발
    var landFlag = false
    let start = Date()
    static let sec = 1.4
}

struct HitMarkFx: View {
    let mark: HitMark
    private let seeds: [(CGFloat, CGFloat, CGFloat)]
    /// 스크린샷 데모: 이 순간(0~1)에 멈춘 모습
    var frozen: CGFloat? = nil

    init(mark: HitMark, frozen: CGFloat? = nil) {
        self.mark = mark
        self.frozen = frozen
        var g = SeededRandom(seed: UInt64(abs(mark.id.hashValue) % 100_000 + 1))
        seeds = (0..<14).map { _ in (g.next(), g.next(), g.next()) }
    }

    var body: some View {
        TimelineView(.animation) { tl in
            let p = frozen ?? clamp(CGFloat(tl.date.timeIntervalSince(mark.start) / HitMark.sec))
            Canvas { ctx, _ in draw(&ctx, p) }
        }
        .allowsHitTesting(false)
    }

    /// 0→0.15 나타남, 끝 0.25 동안 사라짐
    private func fade(_ p: CGFloat) -> CGFloat { clamp(p / 0.15) * (1 - clamp((p - 0.75) / 0.25)) }

    private func draw(_ ctx: inout GraphicsContext, _ p: CGFloat) {
        let c = mark.at
        let r: CGFloat = 62
        let a = Double(fade(p))
        switch mark.kind {
        case .ice: ice(&ctx, c, r, p, a)
        case .gold: gold(&ctx, c, r, p, a)
        case .heart: hearts(&ctx, c, r, p, a)
        case .claw: claw(&ctx, c, r, p, a)
        case .stamp: stamp(&ctx, c, r, p)
        case .ink: ink(&ctx, c, r, p, a)
        case .snow: snow(&ctx, c, r, p)
        case .bamboo: bamboo(&ctx, c, r, p, a)
        case .fire: fire(&ctx, c, r, p, a)
        case .hop: hop(&ctx, c, r, p, a)
        case .magic: magic(&ctx, c, r, p, a)
        case .stardust: stardust(&ctx, c, r, p, a)
        case .jewel: jewel(&ctx, c, r, p, a)
        case .twinHeart: twinHearts(&ctx, c, r, p, a)
        case .paw: paw(&ctx, CGPoint(x: c.x, y: c.y + r * 0.1), r * 0.5 * pop(p), Color(hex: 0xFF8FB8).opacity(0.85 * a))
        case .seed: seed(&ctx, c, r, p, a)
        case .splash: splash(&ctx, c, r, p, a)
        case .check: check(&ctx, c, r, p)
        case .flag: flag(&ctx, c, r, p, a)
        case .slash: slash(&ctx, c, r, p, a)
        case .leaf: leaves(&ctx, c, r, p)
        case .galaxy: drawGalaxyBurst(&ctx, c, r, p)
        case .wave: drawPirateWave(&ctx, c, r * 0.95, p)
        case .shuriken: shuriken(&ctx, c, r, p)
        }
        if mark.landFlag { landFlag(&ctx, c, r, p) }
    }

    private static let landStripes: [Color] = [
        Color(hex: 0xFFB3C7), Color(hex: 0xFFD1A6), Color(hex: 0xFFF0A8),
        Color(hex: 0xBDEBC1), Color(hex: 0xB5D8FF), Color(hex: 0xD6C2FF),
    ]

    // 🚩 독립 햄스터: 방울 오른쪽 위에 무지개 깃발이 쿵 꽂히고 펄럭, 꽂힐 때 무지개 반짝이
    private func landFlag(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat) {
        let a = Double(clamp(p / 0.08) * (1 - clamp((p - 0.8) / 0.2)))
        let drop: CGFloat = p < 0.14 ? 1 - p / 0.14 : (p < 0.24 ? -0.08 * msin((p - 0.14) / 0.1 * .pi) : 0)
        let base = CGPoint(x: c.x + r * 0.55, y: c.y - r * 0.35 - drop * r * 1.4)
        let top = CGPoint(x: base.x, y: base.y - r * 0.95)
        var pole = Path()
        pole.move(to: base)
        pole.addLine(to: top)
        ctx.stroke(pole, with: .color(Color(hex: 0x9C6B3E).opacity(a)), style: StrokeStyle(lineWidth: 3.5, lineCap: .round))
        ctx.fill(circle(top, 4), with: .color(Color(hex: 0xFFD34D).opacity(a)))
        let fw = r * 0.72, fh = r * 0.46
        let steps = 10
        let sh = fh / CGFloat(Self.landStripes.count)
        for (i, col) in Self.landStripes.enumerated() {
            var path = Path()
            for k in 0...steps {
                let kf = CGFloat(k) / CGFloat(steps)
                let w = msin(p * 18 + CGFloat(k) * 0.7) * r * 0.05 * kf
                let pt = CGPoint(x: top.x + fw * kf, y: top.y + r * 0.04 + CGFloat(i) * sh + w)
                if k == 0 { path.move(to: pt) } else { path.addLine(to: pt) }
            }
            for k in stride(from: steps, through: 0, by: -1) {
                let kf = CGFloat(k) / CGFloat(steps)
                let w = msin(p * 18 + CGFloat(k) * 0.7) * r * 0.05 * kf
                path.addLine(to: CGPoint(x: top.x + fw * kf, y: top.y + r * 0.04 + CGFloat(i + 1) * sh + w + 0.5))
            }
            path.closeSubpath()
            ctx.fill(path, with: .color(col.opacity(a)))
        }
        if p >= 0.14 && p <= 0.5 {
            let q = (p - 0.14) / 0.36
            ctx.stroke(circle(base, r * (0.15 + q * 0.5)), with: .color(.white.opacity(Double(0.7 * (1 - q)))), lineWidth: 2.5)
            for (i, s) in seeds.prefix(6).enumerated() {
                let ang = s.0 * mTau
                let d = r * (0.2 + q * (0.5 + s.1 * 0.3))
                let pt = CGPoint(x: base.x + mcos(ang) * d, y: base.y + msin(ang) * d * 0.6)
                let sr = 3 + 3 * (1 - q)
                ctx.fill(circle(pt, sr), with: .color(Self.landStripes[i % Self.landStripes.count].opacity(Double(1 - q))))
            }
        }
    }

    // 💧 물보라: 물결 고리 두 겹 + 사방으로 튀는 물방울
    private func splash(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        let water = Color(hex: 0x4FC3F7)
        for k in 0...1 {
            let q = clamp((p - CGFloat(k) * 0.15) / 0.7)
            if q > 0 { ctx.stroke(circle(c, r * (0.3 + q * 0.8)), with: .color(water.opacity(0.7 * Double(1 - q) * a)), lineWidth: 5 - CGFloat(k) * 2) }
        }
        ctx.fill(circle(c, r), with: .radialGradient(Gradient(colors: [water.opacity(0.4 * a), .clear]), center: c, startRadius: 0, endRadius: r))
        let q = clamp(p / 0.6)
        for (u, v, w) in seeds.prefix(10) {
            let ang = u * mTau
            let d = r * (0.25 + q * (0.6 + v * 0.5))
            let pos = CGPoint(x: c.x + mcos(ang) * d, y: c.y + msin(ang) * d - msin(q * .pi) * r * 0.35 + q * q * r * 0.3)
            let rr = (3 + w * 5) * (1 - q * 0.4)
            ctx.fill(circle(pos, rr), with: .color(water.opacity(0.85 * a)))
            ctx.fill(circle(CGPoint(x: pos.x - 1.5, y: pos.y - 1.5), 1.2 + w * 1.5), with: .color(.white.opacity(0.7 * a)))
        }
    }

    // 💮 출석 도장: 빨간 동그라미 쾅 + 체크
    private func check(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat) {
        let slam: CGFloat = p < 0.15 ? 1.8 - 0.8 * (p / 0.15) : 1
        let rr = r * 0.5 * slam
        let al = Double(clamp(p / 0.1) * (1 - clamp((p - 0.75) / 0.25)))
        let red = Color(hex: 0xE53935)
        var g = ctx
        g.translateBy(x: c.x, y: c.y)
        g.rotate(by: .degrees(-10))
        g.stroke(circle(.zero, rr), with: .color(red.opacity(0.85 * al)), lineWidth: 5)
        g.stroke(circle(.zero, rr * 0.78), with: .color(red.opacity(0.5 * al)), lineWidth: 2)
        var chk = Path()
        chk.move(to: CGPoint(x: -rr * 0.45, y: 0))
        chk.addLine(to: CGPoint(x: -rr * 0.1, y: rr * 0.35))
        chk.addLine(to: CGPoint(x: rr * 0.5, y: -rr * 0.35))
        g.stroke(chk, with: .color(red.opacity(0.9 * al)), style: StrokeStyle(lineWidth: 6, lineCap: .round, lineJoin: .round))
        if p >= 0.15 && p <= 0.4 {
            let q = (p - 0.15) / 0.25
            ctx.stroke(circle(c, r * (0.6 + (p - 0.15) * 3)), with: .color(red.opacity(Double(0.4 * (1 - q)))), lineWidth: 3)
        }
    }

    // 🚩 Win 깃발이 콕 꽂히고 펄럭
    private func flag(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        let drop: CGFloat = p < 0.18 ? 1 - p / 0.18 : 0
        let base = CGPoint(x: c.x - r * 0.15, y: c.y + r * 0.45 - drop * r * 1.2)
        let top = CGPoint(x: base.x, y: base.y - r)
        line(&ctx, base, top, Color(hex: 0x8D6E63).opacity(a), 4)
        let wave = msin(p * 20) * r * 0.06
        var f = Path()
        f.move(to: top)
        f.addQuadCurve(to: CGPoint(x: top.x + r * 0.7, y: top.y + r * 0.05 + wave), control: CGPoint(x: top.x + r * 0.35, y: top.y - r * 0.05 + wave))
        f.addLine(to: CGPoint(x: top.x + r * 0.7, y: top.y + r * 0.42 + wave))
        f.addQuadCurve(to: CGPoint(x: top.x, y: top.y + r * 0.4), control: CGPoint(x: top.x + r * 0.35, y: top.y + r * 0.32 - wave))
        f.closeSubpath()
        ctx.fill(f, with: .color(Color(hex: 0xE53935).opacity(a)))
        ctx.draw(Text("Win").font(.system(size: r * 0.24, weight: .black)).foregroundColor(.white.opacity(a)),
                 at: CGPoint(x: top.x + r * 0.35, y: top.y + r * 0.21 + wave))
        if p >= 0.18 && p <= 0.4 {
            let q = (p - 0.18) / 0.22
            for (u, _, w) in seeds.prefix(5) {
                ctx.fill(circle(CGPoint(x: base.x + (u - 0.5) * r * q, y: base.y - q * r * 0.15), 3 + w * 3),
                         with: .color(Color(hex: 0xBCAAA4).opacity(Double(0.6 * (1 - q)))))
            }
        }
    }

    private func pop(_ p: CGFloat) -> CGFloat { p < 0.12 ? 1.4 - 0.4 * p / 0.12 : 1 }

    private func circle(_ c: CGPoint, _ r: CGFloat) -> Path { Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)) }

    private func line(_ ctx: inout GraphicsContext, _ a: CGPoint, _ b: CGPoint, _ color: Color, _ w: CGFloat) {
        var p = Path()
        p.move(to: a)
        p.addLine(to: b)
        ctx.stroke(p, with: .color(color), style: StrokeStyle(lineWidth: w, lineCap: .round))
    }

    private func star(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ color: Color) {
        var p = Path()
        let k = r * 1.6
        p.move(to: CGPoint(x: c.x, y: c.y - k))
        p.addQuadCurve(to: CGPoint(x: c.x + k, y: c.y), control: c)
        p.addQuadCurve(to: CGPoint(x: c.x, y: c.y + k), control: c)
        p.addQuadCurve(to: CGPoint(x: c.x - k, y: c.y), control: c)
        p.addQuadCurve(to: CGPoint(x: c.x, y: c.y - k), control: c)
        ctx.fill(p, with: .color(color))
    }

    // ❄️ 얼음이 덮였다가 쨍! 깨져 조각이 튐
    private func ice(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        if p < 0.72 {
            let grow = 0.7 + 0.3 * min(1, p / 0.15)
            ctx.fill(circle(c, r * grow), with: .radialGradient(Gradient(colors: [Color(hex: 0xE6F7FF, alpha: 0.6 * a), Color(hex: 0xAEE2FF, alpha: 0.8 * a), Color(hex: 0xFFFFFF, alpha: 0.6 * a)]),
                                                                center: c, startRadius: 0, endRadius: r))
            for i in 0..<6 {
                let ang = CGFloat(i) * mTau / 6 + 0.3
                let e = CGPoint(x: c.x + mcos(ang) * r * 0.85, y: c.y + msin(ang) * r * 0.85)
                line(&ctx, c, e, .white.opacity(0.9 * a), 3)
                let mid = CGPoint(x: c.x + mcos(ang) * r * 0.5, y: c.y + msin(ang) * r * 0.5)
                for d: CGFloat in [-0.6, 0.6] {
                    line(&ctx, mid, CGPoint(x: mid.x + mcos(ang + d) * r * 0.22, y: mid.y + msin(ang + d) * r * 0.22), .white.opacity(0.8 * a), 2)
                }
            }
            ctx.stroke(circle(c, r * 0.95), with: .color(.white.opacity(0.7 * a)), lineWidth: 3)
        } else {
            let q = (p - 0.72) / 0.28
            for (u, v, w) in seeds.prefix(10) {
                let ang = u * mTau
                let d = r * (0.3 + q * (0.9 + v))
                let pos = CGPoint(x: c.x + mcos(ang) * d, y: c.y + msin(ang) * d + q * q * r * 0.6)
                let sz = 5 + w * 8
                ctx.fill(Path(CGRect(x: pos.x - sz / 2, y: pos.y - sz / 2, width: sz, height: sz * 0.7)), with: .color(Color(hex: 0xCDEFFF).opacity(Double(1 - q))))
            }
        }
    }

    // 🏆 금빛 코팅 + 빛 줄기 + 반짝
    private func gold(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        ctx.fill(circle(c, r), with: .radialGradient(Gradient(colors: [Color(hex: 0xFFF3B0, alpha: 0.53 * a), Color(hex: 0xFFC107, alpha: 0.67 * a), Color(hex: 0xFFB300, alpha: 0.33 * a)]),
                                                     center: c, startRadius: 0, endRadius: r))
        let x = c.x - r + p * 2.4 * r
        line(&ctx, CGPoint(x: x - r * 0.4, y: c.y + r * 0.7), CGPoint(x: x + r * 0.2, y: c.y - r * 0.8), .white.opacity(0.7 * a), 10)
        for (u, v, w) in seeds.prefix(6) {
            star(&ctx, CGPoint(x: c.x + (u - 0.5) * r * 1.8, y: c.y + (v - 0.5) * r * 1.8), 4 + 6 * max(0, msin((p * 3 + w) * .pi)), Color(hex: 0xFFF59D).opacity(a))
        }
    }

    private func heartPath(_ c: CGPoint, _ r: CGFloat) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: c.x, y: c.y + r * 0.9))
        p.addCurve(to: CGPoint(x: c.x, y: c.y - r * 0.45), control1: CGPoint(x: c.x - r * 1.6, y: c.y - r * 0.2), control2: CGPoint(x: c.x - r * 0.6, y: c.y - r * 1.3))
        p.addCurve(to: CGPoint(x: c.x, y: c.y + r * 0.9), control1: CGPoint(x: c.x + r * 0.6, y: c.y - r * 1.3), control2: CGPoint(x: c.x + r * 1.6, y: c.y - r * 0.2))
        return p
    }

    // 🌸 볼 빨개지고 하트가 뿅뿅
    private func hearts(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        for sx: CGFloat in [-1, 1] {
            ctx.fill(Path(ellipseIn: CGRect(x: c.x + sx * r * 0.45 - r * 0.18, y: c.y + r * 0.1, width: r * 0.36, height: r * 0.2)), with: .color(Color(hex: 0xFF7EB3).opacity(0.45 * a)))
        }
        for (i, s) in seeds.prefix(5).enumerated() {
            let q = clamp((p - CGFloat(i) * 0.08) / 0.7)
            guard q > 0 else { continue }
            let pos = CGPoint(x: c.x + (s.0 - 0.5) * r * 1.2 + msin(q * 6 + s.2 * 6) * 8, y: c.y - q * r * 1.3)
            ctx.fill(heartPath(pos, 9 + s.2 * 6), with: .color(Color(hex: 0xFF5FA2).opacity(Double(1 - q) * a)))
        }
    }

    // 🐈‍⬛ 발톱 자국 세 줄
    private func claw(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        let d = clamp(p / 0.25)
        for i in 0..<3 {
            let off = CGFloat(i - 1) * r * 0.32
            let st = CGPoint(x: c.x - r * 0.4 + off, y: c.y - r * 0.6)
            let en = CGPoint(x: c.x + r * 0.4 + off, y: c.y + r * 0.6)
            let e = CGPoint(x: st.x + (en.x - st.x) * d, y: st.y + (en.y - st.y) * d)
            line(&ctx, st, e, Color(hex: 0x3A2A4F).opacity(0.85 * a), 7)
            line(&ctx, CGPoint(x: st.x + 3, y: st.y), CGPoint(x: e.x + 3, y: e.y), Color(hex: 0xB39DDB).opacity(0.7 * a), 2)
        }
    }

    // 💰 빨간 福 도장 쾅
    private func stamp(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat) {
        let slam: CGFloat = p < 0.15 ? 1.8 - 0.8 * (p / 0.15) : 1
        let sz = r * 0.95 * slam
        let al = Double(clamp(p / 0.1) * (1 - clamp((p - 0.75) / 0.25)))
        var g = ctx
        g.translateBy(x: c.x, y: c.y)
        g.rotate(by: .degrees(-12))
        let rect = CGRect(x: -sz / 2, y: -sz / 2, width: sz, height: sz)
        g.fill(Path(roundedRect: rect, cornerRadius: sz * 0.18), with: .color(Color(hex: 0xE53935).opacity(0.85 * al)))
        g.stroke(Path(roundedRect: rect.insetBy(dx: sz * 0.08, dy: sz * 0.08), cornerRadius: sz * 0.14), with: .color(.white.opacity(0.8 * al)), lineWidth: 2)
        g.draw(Text("福").font(.system(size: sz * 0.62, weight: .black)).foregroundColor(.white.opacity(al)), at: .zero)
        if p >= 0.15 && p <= 0.4 {
            let q = (p - 0.15) / 0.25
            ctx.stroke(circle(c, r * (0.6 + (p - 0.15) * 3)), with: .color(Color(hex: 0xE53935).opacity(Double(0.5 * (1 - q)))), lineWidth: 4)
        }
    }

    // 🐙 먹물 얼룩 철퍽
    private func ink(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        let col = Color(hex: 0x3B2557)
        ctx.fill(circle(c, r * 0.45 * min(1, p / 0.12)), with: .color(col.opacity(0.75 * a)))
        for (u, v, w) in seeds.prefix(9) {
            let ang = u * mTau
            let d = r * (0.35 + v * 0.55) * min(1, p / 0.15)
            ctx.fill(circle(CGPoint(x: c.x + mcos(ang) * d, y: c.y + msin(ang) * d + p * w * r * 0.4), 5 + w * 10), with: .color(col.opacity(0.7 * a)))
        }
        ctx.fill(circle(CGPoint(x: c.x - r * 0.15, y: c.y - r * 0.15), r * 0.12), with: .color(.white.opacity(0.35 * a)))
    }

    // 🐧 눈이 소복이 쌓였다가 털림
    private func snow(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat) {
        if p <= 0.7 {
            let grow = clamp(p / 0.3)
            for k in -3...3 {
                let ang = (-90 + CGFloat(k) * 22) * .pi / 180
                let pos = CGPoint(x: c.x + mcos(ang) * r * 0.82, y: c.y + msin(ang) * r * 0.82)
                ctx.fill(circle(pos, r * (0.2 + 0.05 * CGFloat(3 - abs(k)) / 3) * grow), with: .color(.white.opacity(0.97)))
            }
            for (u, v, _) in seeds.prefix(8) {
                let y = c.y - r * 1.4 + (p * 2 + v).truncatingRemainder(dividingBy: 1) * r * 1.1
                ctx.fill(circle(CGPoint(x: c.x + (u - 0.5) * r * 1.6, y: y), 4), with: .color(.white.opacity(0.9)))
            }
        } else {
            let q = clamp((p - 0.7) / 0.3)
            for (u, v, w) in seeds.prefix(12) {
                let pos = CGPoint(x: c.x + (u - 0.5) * r * 1.6 + (u - 0.5) * q * r, y: c.y - r * 0.7 + q * (0.5 + v) * r * 1.6)
                ctx.fill(circle(pos, 3 + w * 4), with: .color(.white.opacity(Double(1 - q))))
            }
        }
    }

    /// 발바닥: 큰 패드 + 발가락 넷
    private func paw(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ color: Color) {
        ctx.fill(Path(ellipseIn: CGRect(x: c.x - r * 0.45, y: c.y - r * 0.1, width: r * 0.9, height: r * 0.7)), with: .color(color))
        let toes: [(CGFloat, CGFloat)] = [(-0.55, -0.35), (-0.2, -0.65), (0.2, -0.65), (0.55, -0.35)]
        for t in toes {
            ctx.fill(Path(ellipseIn: CGRect(x: c.x + t.0 * r - r * 0.15, y: c.y + t.1 * r - r * 0.18, width: r * 0.3, height: r * 0.36)), with: .color(color))
        }
    }

    // 🐼 판다 발도장 + 대나무 잎
    private func bamboo(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        paw(&ctx, CGPoint(x: c.x, y: c.y + r * 0.1), r * 0.55 * pop(p), Color(hex: 0x2B2B2B).opacity(0.8 * a))
        for (i, s) in seeds.prefix(3).enumerated() {
            let pos = CGPoint(x: c.x + (s.0 - 0.5) * r * 1.3, y: c.y - r * 0.55 + s.1 * r * 0.3)
            var g = ctx
            g.translateBy(x: pos.x, y: pos.y)
            g.rotate(by: .degrees(Double(-30 + i * 35)))
            g.fill(Path(ellipseIn: CGRect(x: -r * 0.22, y: -r * 0.08, width: r * 0.44, height: r * 0.16)), with: .color(Color(hex: 0x66BB6A).opacity(a)))
        }
    }

    private func flame(_ ctx: inout GraphicsContext, _ b: CGPoint, _ h: CGFloat, _ a: Double) {
        var o = Path()
        o.move(to: CGPoint(x: b.x, y: b.y - h))
        o.addCurve(to: b, control1: CGPoint(x: b.x + h * 0.5, y: b.y - h * 0.5), control2: CGPoint(x: b.x + h * 0.4, y: b.y))
        o.addCurve(to: CGPoint(x: b.x, y: b.y - h), control1: CGPoint(x: b.x - h * 0.4, y: b.y), control2: CGPoint(x: b.x - h * 0.5, y: b.y - h * 0.5))
        ctx.fill(o, with: .color(Color(hex: 0xFF7043).opacity(0.9 * a)))
        var i = Path()
        i.move(to: CGPoint(x: b.x, y: b.y - h * 0.6))
        i.addCurve(to: b, control1: CGPoint(x: b.x + h * 0.25, y: b.y - h * 0.3), control2: CGPoint(x: b.x + h * 0.2, y: b.y))
        i.addCurve(to: CGPoint(x: b.x, y: b.y - h * 0.6), control1: CGPoint(x: b.x - h * 0.2, y: b.y), control2: CGPoint(x: b.x - h * 0.25, y: b.y - h * 0.3))
        ctx.fill(i, with: .color(Color(hex: 0xFFEB3B).opacity(0.95 * a)))
    }

    // 🐉 불꽃 화르륵 + 그을림 + 연기
    private func fire(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        ctx.fill(circle(c, r * 1.1), with: .radialGradient(Gradient(colors: [Color(hex: 0xFFC107, alpha: 0.33 * a), Color(hex: 0xFF5722, alpha: 0.13 * a), .clear]),
                                                           center: CGPoint(x: c.x, y: c.y + r * 0.4), startRadius: 0, endRadius: r * 1.1))
        ctx.fill(circle(CGPoint(x: c.x, y: c.y + r * 0.1), r * 0.85), with: .color(Color(hex: 0x3E2723).opacity(0.15 * a)))
        for (u, v, w) in seeds.prefix(7) {
            let fl = 0.75 + 0.25 * msin(p * 18 + w * 10)
            let base = CGPoint(x: c.x + (u - 0.5) * r * 1.3, y: c.y + r * 0.6 - abs(u - 0.5) * r * 0.4)
            flame(&ctx, base, r * (0.5 + v * 0.35) * fl * (1 - p * 0.5), a)
        }
        for (u, v, w) in seeds.dropFirst(7).prefix(5) {
            let q = (p * 1.2 + v).truncatingRemainder(dividingBy: 1)
            ctx.fill(circle(CGPoint(x: c.x + (u - 0.5) * r + msin(q * 5 + w) * 10, y: c.y - q * r * 1.5), 8 + q * 16), with: .color(Color(hex: 0x9E9E9E).opacity(0.45 * Double(1 - q) * a)))
        }
    }

    // 🐰 발자국 콩콩 (세 번)
    private func hop(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        for i in 0..<3 {
            let t0 = CGFloat(i) * 0.18
            guard p >= t0 else { continue }
            let pos = CGPoint(x: c.x - r * 0.5 + CGFloat(i) * r * 0.5, y: c.y + r * 0.35 - CGFloat(i) * r * 0.35)
            let pp: CGFloat = p < t0 + 0.08 ? 1.3 - 0.3 * (p - t0) / 0.08 : 1
            for sx: CGFloat in [-1, 1] {
                ctx.fill(Path(ellipseIn: CGRect(x: pos.x + sx * r * 0.1 - r * 0.07 * pp, y: pos.y - r * 0.16 * pp, width: r * 0.14 * pp, height: r * 0.3 * pp)),
                         with: .color(Color(hex: 0xF48FB1).opacity(0.85 * a)))
            }
        }
    }

    // 🦄 무지개 고리 + 별가루
    private func magic(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        let ring = (0..<7).map { i in Color(hue: Double((CGFloat(i) * 50 + p * 360).truncatingRemainder(dividingBy: 360) / 360), saturation: 0.55, brightness: 1) }
        var g = ctx
        g.opacity = a
        g.stroke(circle(c, r * 0.95), with: .conicGradient(Gradient(colors: ring), center: c), lineWidth: 6)
        for (i, s) in seeds.prefix(10).enumerated() {
            let ang = s.0 * mTau + p * 4
            let d = r * (0.6 + s.1 * 0.5)
            star(&ctx, CGPoint(x: c.x + mcos(ang) * d, y: c.y + msin(ang) * d), 3 + s.2 * 5,
                 Color(hue: Double(i) * 36 / 360, saturation: 0.35, brightness: 1).opacity(a))
        }
    }

    // 🔮 수정구슬 별가루: 보랏빛 안개가 은은히 감돌고, 별가루가 하나씩 반짝이며 살랑 떠오름 (고리 없음)
    private func stardust(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        let glow = 0.85 + 0.15 * msin(p * 4 * .pi)
        var g = ctx
        g.opacity = a
        g.fill(circle(c, r * glow), with: .radialGradient(Gradient(colors: [Color(hex: 0xEFE6FF, alpha: 0.53), Color(hex: 0xA58BFF, alpha: 0.5), Color(hex: 0xA58BFF, alpha: 0)]), center: c, startRadius: 0, endRadius: r * glow))
        let hl = CGPoint(x: c.x - r * 0.3, y: c.y - r * 0.35)
        g.fill(circle(hl, r * 0.35), with: .radialGradient(Gradient(colors: [Color.white.opacity(0.6), Color.white.opacity(0)]), center: hl, startRadius: 0, endRadius: r * 0.35))
        let dust: [Color] = [Color(hex: 0xB39DFF), Color(hex: 0x8FD3FF), Color(hex: 0xFFE680), .white]
        for (i, s) in seeds.enumerated() {
            let ang = s.0 * mTau
            let d = r * (0.15 + s.1 * 0.75)
            let tw = max(0, msin((p * 2.5 + s.2 * 2) * .pi))
            if tw > 0.01 {
                star(&ctx, CGPoint(x: c.x + mcos(ang) * d, y: c.y + msin(ang) * d - p * r * 0.3), (2.5 + s.2 * 4.5) * tw, dust[i % dust.count].opacity(a))
            }
        }
        if p < 0.35 { star(&ctx, c, r * 0.3 * msin(p / 0.35 * .pi), Color.white.opacity(0.95)) }
    }

    // 💎 보물 흔적: 금빛 후광 + 보석·금화가 퐁퐁 튀어 올랐다 떨어짐 + 반짝
    private func jewel(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        ctx.fill(circle(c, r), with: .radialGradient(Gradient(colors: [Color(hex: 0xFFF3B0, alpha: 0.6 * a), Color(hex: 0xFFC21A, alpha: 0.4 * a), Color(hex: 0xFFC21A, alpha: 0)]),
                                                     center: c, startRadius: 0, endRadius: r))
        let gems: [Color] = [Color(hex: 0x7FD3FF), Color(hex: 0xC9A6FF), Color(hex: 0xFF8FC0), Color(hex: 0x6EDBA6)]
        for (i, s) in seeds.prefix(9).enumerated() {
            let q = clamp((p - CGFloat(i) * 0.04) / 0.75)
            if q <= 0 || q >= 1 { continue }
            let pos = CGPoint(x: c.x + (s.0 - 0.5) * r * 2 * q, y: c.y + r * 0.25 - r * (0.55 + s.1 * 0.45) * 4 * q * (1 - q))
            let al = a * Double(1 - clamp((q - 0.8) / 0.2))
            let sz = 6 + s.2 * 4
            if i % 3 == 0 {
                drawFx(&ctx, .coin, pos, sz, Color(hex: 0xFFC21A).opacity(al), rot: q * 360 * (s.2 - 0.5))
            } else {
                gem(&ctx, pos, sz * 1.15, gems[i % gems.count], al, q * 120 * (s.0 - 0.5))
            }
        }
        for (u, v, w) in seeds.dropFirst(9) {
            star(&ctx, CGPoint(x: c.x + (u - 0.5) * r * 1.6, y: c.y + (v - 0.5) * r * 1.6), 3 + 5 * max(0, msin((p * 3 + w) * .pi)), Color(hex: 0xFFF59D).opacity(a))
        }
    }

    /// 💎 보석: 위는 납작, 아래는 뾰족 + 밝은 면과 허리선
    private func gem(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ color: Color, _ al: Double, _ rot: CGFloat) {
        var g = ctx
        g.opacity = al
        g.translateBy(x: c.x, y: c.y)
        g.rotate(by: .degrees(Double(rot)))
        var body = Path()
        body.move(to: CGPoint(x: -r * 0.55, y: -r * 0.55))
        body.addLine(to: CGPoint(x: r * 0.55, y: -r * 0.55))
        body.addLine(to: CGPoint(x: r, y: -r * 0.1))
        body.addLine(to: CGPoint(x: 0, y: r))
        body.addLine(to: CGPoint(x: -r, y: -r * 0.1))
        body.closeSubpath()
        g.fill(body, with: .color(color))
        var facet = Path()
        facet.move(to: CGPoint(x: -r * 0.55, y: -r * 0.55))
        facet.addLine(to: CGPoint(x: -r * 0.15, y: -r * 0.1))
        facet.addLine(to: CGPoint(x: 0, y: r))
        facet.addLine(to: CGPoint(x: -r, y: -r * 0.1))
        facet.closeSubpath()
        g.fill(facet, with: .color(.white.opacity(0.35)))
        line(&g, CGPoint(x: -r, y: -r * 0.1), CGPoint(x: r, y: -r * 0.1), .white.opacity(0.8), r * 0.12)
    }

    // 💞 쌍둥이 하트: 분홍·보라 하트 둘이 빙글빙글 돌며 가까워지다 가운데서 콩! 겹쳐지고 작은 하트가 사방으로 뿅뿅
    private func twinHearts(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        let pink = Color(hex: 0xFF8FC0)
        let lilac = Color(hex: 0xB99BFF)
        let meet: CGFloat = 0.42
        if p < meet {
            let q = p / meet
            let d = r * 0.6 * (1 - q * q)
            let ang = q * mTau * 1.25
            for (k, col) in [pink, lilac].enumerated() {
                let an = ang + CGFloat(k) * .pi
                drawFx(&ctx, .heart, CGPoint(x: c.x + mcos(an) * d, y: c.y + msin(an) * d * 0.6), 12, col.opacity(a), rot: msin(an) * 15)
            }
        } else {
            let q = (p - meet) / (1 - meet)
            let pop: CGFloat = q < 0.15 ? 1.3 * q / 0.15 : 1.3 - 0.3 * min(1, (q - 0.15) / 0.15)
            drawFx(&ctx, .heart, CGPoint(x: c.x + r * 0.14, y: c.y - r * 0.08), r * 0.3 * pop, lilac.opacity(a), rot: 12)
            drawFx(&ctx, .heart, CGPoint(x: c.x - r * 0.1, y: c.y + r * 0.04), r * 0.3 * pop, pink.opacity(a), rot: -8)
            for i in 0..<8 {
                let an = CGFloat(i) * mTau / 8 + 0.2
                let d = r * (0.3 + q * 0.75)
                drawFx(&ctx, .heart, CGPoint(x: c.x + mcos(an) * d, y: c.y + msin(an) * d), (5 + CGFloat(i % 2) * 2) * (1 - q * 0.5),
                       (i % 2 == 0 ? pink : lilac).opacity(Double(1 - q) * a))
            }
        }
    }

    // 🥷 수리검: 왼쪽 위에서 핑글핑글 날아와 방울에 콱! 박힘 → 금 + 불티 → 살짝 흔들리다 멈춤 (안드로이드 Marks.kt shuriken과 같게)
    private func shuriken(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat) {
        let hitAt: CGFloat = 0.22
        let target = CGPoint(x: c.x + r * 0.08, y: c.y - r * 0.05)
        let from = CGPoint(x: c.x - r * 2.3, y: c.y - r * 1.7)
        let fade = Double(1 - clamp((p - 0.75) / 0.25))
        let size = r * 0.58
        if p < hitAt {
            let q = p / hitAt
            let e = q * q * (3 - 2 * q)
            let pos = CGPoint(x: from.x + (target.x - from.x) * e, y: from.y + (target.y - from.y) * e)
            for k in 0..<3 {
                let off = CGFloat(k - 1) * size * 0.45
                let back = CGPoint(x: pos.x - (target.x - from.x) * 0.28, y: pos.y - (target.y - from.y) * 0.28)
                line(&ctx, CGPoint(x: back.x + off * 0.6, y: back.y - off), CGPoint(x: pos.x + off * 0.6, y: pos.y - off),
                     Color(hex: 0xB8C4D6).opacity(0.55 * (1 - Double(k) * 0.25)), 3 - CGFloat(k) * 0.6)
            }
            shurikenStar(&ctx, pos, size, q * 1440, 1)
            return
        }
        let lp = p - hitAt
        // 박힌 자리: 방울에 금이 쩍
        let crack = clamp(lp / 0.08)
        for i in 0..<7 {
            let (u, v, _) = seeds[i]
            let ang = CGFloat(i) * mTau / 7 + u * 0.6
            let len = r * (0.55 + v * 0.35) * crack
            let mid = CGPoint(x: target.x + mcos(ang) * len * 0.55, y: target.y + msin(ang) * len * 0.55)
            let bend = ang + (v - 0.5) * 0.7
            let end = CGPoint(x: mid.x + mcos(bend) * len * 0.45, y: mid.y + msin(bend) * len * 0.45)
            line(&ctx, target, mid, Color.white.opacity(0.85 * fade), 2.5)
            line(&ctx, mid, end, Color.white.opacity(0.7 * fade), 1.8)
            line(&ctx, target, mid, Color(hex: 0x6E7A90).opacity(0.35 * fade), 0.8)
        }
        // 콱! 충격 고리 + 불티
        if lp < 0.25 {
            let q = lp / 0.25
            ctx.stroke(circle(target, size * (0.6 + q * 1.1)), with: .color(Color.white.opacity(0.8 * Double(1 - q))), lineWidth: 5 * (1 - q) + 1)
            for i in 7..<14 {
                let (u, v, w) = seeds[i]
                let ang = u * mTau
                let d = size * (0.5 + q * (1.2 + v))
                let pt = CGPoint(x: target.x + mcos(ang) * d, y: target.y + msin(ang) * d + q * q * r * 0.3)
                ctx.fill(circle(pt, (2.5 + w * 2.5) * (1 - q * 0.5)), with: .color(Color(hex: 0xFFE08A).opacity(Double(1 - q))))
            }
        }
        // 박힌 수리검: 부르르 떨다가 멈춤
        let wob = msin(lp * 70) * 9 * (1 - clamp(lp / 0.3))
        shurikenStar(&ctx, target, size, 1440 + 18 + wob, fade)
    }

    /// 네 날 수리검 한 개 (은빛 날 + 밝은 모서리 + 가운데 구멍). [deg]만큼 돌린 모양
    private func shurikenStar(_ ctx: inout GraphicsContext, _ c: CGPoint, _ size: CGFloat, _ deg: CGFloat, _ a: Double) {
        let rot = deg * .pi / 180
        func at(_ t: CGFloat, _ d: CGFloat) -> CGPoint { CGPoint(x: c.x + mcos(t + rot) * d, y: c.y + msin(t + rot) * d) }
        var blade = Path()
        for i in 0..<4 {
            let t = CGFloat(i) * .pi / 2 - .pi / 2
            let l = at(t - 0.62, size * 0.3)
            if i == 0 { blade.move(to: l) } else { blade.addLine(to: l) }
            blade.addLine(to: at(t, size))
            // 날이 살짝 휘어 돌아가는 모양
            blade.addQuadCurve(to: at(t + 0.62, size * 0.3), control: at(t + 0.35, size * 0.72))
        }
        blade.closeSubpath()
        // 그림자
        ctx.fill(blade.applying(CGAffineTransform(translationX: 2.5, y: 3)), with: .color(Color.black.opacity(0.18 * a)))
        ctx.fill(blade, with: .linearGradient(Gradient(colors: [Color(hex: 0xE9EEF5).opacity(a), Color(hex: 0x9AA6B8).opacity(a), Color(hex: 0x4E5767).opacity(a)]),
                                              startPoint: CGPoint(x: c.x - size, y: c.y - size), endPoint: CGPoint(x: c.x + size, y: c.y + size)))
        ctx.stroke(blade, with: .color(Color(hex: 0x2E3440).opacity(0.8 * a)), lineWidth: 1.6)
        // 날마다 반짝이는 칼날 선
        for i in 0..<4 {
            let t = CGFloat(i) * .pi / 2 - .pi / 2
            line(&ctx, at(t, size * 0.25), at(t, size * 0.85), Color.white.opacity(0.75 * a), 1.4)
        }
        ctx.fill(circle(c, size * 0.17), with: .color(Color(hex: 0x3B4250).opacity(a)))
        ctx.fill(circle(c, size * 0.09), with: .color(Color(hex: 0xE7E1F5).opacity(a)))
    }

    // 🛡️ 은빛 칼날이 쓱-싹! 휘어진 칼 궤적 → 빛나는 X자 베인 자국 → 칼끝에서 불꽃이 튐
    private func slash(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        let cuts: [(CGPoint, CGPoint, CGFloat)] = [
            (CGPoint(x: c.x - r * 0.95, y: c.y - r * 0.75), CGPoint(x: c.x + r * 0.95, y: c.y + r * 0.75), 0),
            (CGPoint(x: c.x + r * 0.8, y: c.y - r * 0.85), CGPoint(x: c.x - r * 0.7, y: c.y + r * 0.8), 0.16),
        ]
        let fade = a * Double(1 - clamp((p - 0.7) / 0.3))
        for (k, cutDef) in cuts.enumerated() {
            let (st, en, t0) = cutDef
            if p < t0 { continue }
            let lp = p - t0
            let cut = clamp(lp / 0.12)
            let e = CGPoint(x: st.x + (en.x - st.x) * cut, y: st.y + (en.y - st.y) * cut)
            let mid = CGPoint(x: (st.x + en.x) / 2, y: (st.y + en.y) / 2)
            // 칼이 지나간 초승달 잔상
            if lp < 0.3 {
                let q = Double(lp / 0.3)
                let sgn: CGFloat = k == 0 ? 1 : -1
                let nx = -(en.y - st.y) * 0.35 * sgn
                let ny = (en.x - st.x) * 0.35 * sgn
                var arc = Path()
                arc.move(to: st)
                arc.addQuadCurve(to: e, control: CGPoint(x: mid.x + nx, y: mid.y + ny))
                arc.addQuadCurve(to: st, control: CGPoint(x: mid.x + nx * 0.3, y: mid.y + ny * 0.3))
                arc.closeSubpath()
                let grad = Gradient(colors: [Color(hex: 0xB3D4FF, alpha: 0), Color(hex: 0xE3F0FF, alpha: 0.87 * (1 - q)), Color.white.opacity(1 - q)])
                ctx.fill(arc, with: .linearGradient(grad, startPoint: st, endPoint: e))
            }
            // 베인 자국: 넓은 파란 빛 + 하얀 심 + 가운데 어두운 틈
            line(&ctx, st, e, Color(hex: 0x6FA8FF).opacity(0.45 * fade), 18)
            line(&ctx, st, e, Color.white.opacity(fade), 6)
            line(&ctx, st, e, Color(hex: 0x5B6B9A).opacity(0.55 * fade), 1.5)
            // 칼끝 불꽃
            let tip = cut < 1 ? e : en
            let q = clamp((lp - 0.04) / 0.4)
            if q > 0.001 && q < 0.999 {
                let base = CGFloat(atan2(Double(en.y - st.y), Double(en.x - st.x)))
                for (u, v, w) in seeds.prefix(7) {
                    let ang = base + (u - 0.5) * 2.0
                    let d = r * (0.1 + q * (0.4 + v * 0.5))
                    let col: Color = w > 0.5 ? Color(hex: 0xFFE082) : Color(hex: 0xE3F0FF)
                    let pt = CGPoint(x: tip.x + mcos(ang) * d, y: tip.y + msin(ang) * d)
                    star(&ctx, pt, (3 + 4 * w) * (1 - q), col.opacity(Double(1 - q)))
                }
            }
        }
        // 번쩍! 두 번째 칼이 지나간 뒤 가운데 큰 반짝
        if p >= 0.26 && p <= 0.56 {
            let q = (p - 0.26) / 0.3
            star(&ctx, c, r * 0.5 * msin(q * .pi), Color.white.opacity(0.95))
        }
    }

    /// 🍃 나뭇잎 하나 (가운데 잎맥)
    private func leafShape(_ ctx: inout GraphicsContext, _ len: CGFloat, _ color: Color, _ alpha: Double) {
        var path = Path()
        path.move(to: CGPoint(x: 0, y: -len))
        path.addQuadCurve(to: CGPoint(x: 0, y: len), control: CGPoint(x: len * 0.7, y: 0))
        path.addQuadCurve(to: CGPoint(x: 0, y: -len), control: CGPoint(x: -len * 0.7, y: 0))
        ctx.fill(path, with: .color(color.opacity(alpha)))
        line(&ctx, CGPoint(x: 0, y: -len * 0.8), CGPoint(x: 0, y: len * 1.15), Color(hex: 0x3E5A2A).opacity(alpha * 0.6), 1.5)
    }

    // 🎭 나뭇잎이 팔랑팔랑 붙어 위장했다가 펑! 연기와 함께 흩어짐
    private func leaves(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat) {
        let poof: CGFloat = 0.6
        let cols: [Color] = [Color(hex: 0x7CB342), Color(hex: 0x9CCC65), Color(hex: 0xA1887F), Color(hex: 0xC9B98A), Color(hex: 0x6E8B4E)]
        for (i, s) in seeds.prefix(8).enumerated() {
            let (u, v, w) = s
            let ang = u * 2 * .pi
            let rad = r * (0.25 + v * 0.5)
            let home = CGPoint(x: c.x + mcos(ang) * rad, y: c.y + msin(ang) * rad)
            var pos = home
            var al: CGFloat = 1
            if p < poof {
                let q = clamp(p / 0.32 - CGFloat(i) * 0.06)
                let ease = 1 - (1 - q) * (1 - q)
                let from = CGPoint(x: home.x + (u - 0.5) * r * 1.6, y: home.y - r * 1.3)
                let wob = msin(q * 9 + CGFloat(i)) * r * 0.08 * (1 - q)
                pos = CGPoint(x: from.x + (home.x - from.x) * ease + wob, y: from.y + (home.y - from.y) * ease)
                al = q
            } else {
                let q = (p - poof) / (1 - poof)
                pos = CGPoint(x: home.x + mcos(ang) * r * 0.9 * q, y: home.y + msin(ang) * r * 0.9 * q - r * 0.3 * q)
                al = 1 - q
            }
            let deg = Double(w * 360 + msin(p * 18 + CGFloat(i)) * 18)
            var g = ctx
            g.translateBy(x: pos.x, y: pos.y)
            g.rotate(by: .degrees(deg))
            leafShape(&g, r * (0.2 + w * 0.08), cols[i % cols.count], Double(al))
        }
        // 펑! 하얀 연기
        if p > poof {
            let q = (p - poof) / (1 - poof)
            for (u, v, _) in seeds.prefix(6) {
                let ang = u * 2 * .pi
                let d = r * (0.2 + q * 0.55)
                let pr = r * (0.22 + v * 0.15) * (0.6 + q)
                let pt = CGPoint(x: c.x + mcos(ang) * d, y: c.y + msin(ang) * d)
                ctx.fill(circle(pt, pr), with: .color(Color.white.opacity(Double(0.75 * (1 - q)))))
            }
            ctx.stroke(circle(c, r * (0.3 + q * 0.5)), with: .color(Color.white.opacity(Double(0.8 * (1 - q)))), lineWidth: 3)
        }
    }

    // 🐹 해바라기씨 톡톡
    private func seed(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat, _ a: Double) {
        for (i, s) in seeds.prefix(5).enumerated() {
            let q = clamp((p - CGFloat(i) * 0.05) / 0.5)
            let pos = CGPoint(x: c.x + (s.0 - 0.5) * r * 1.2, y: c.y - r * 0.2 + (s.1 - 0.5) * r * 0.8 - msin(q * .pi) * r * 0.3)
            var g = ctx
            g.translateBy(x: pos.x, y: pos.y)
            g.rotate(by: .degrees(Double(s.0 * 180)))
            g.fill(Path(ellipseIn: CGRect(x: -r * 0.1, y: -r * 0.17, width: r * 0.2, height: r * 0.34)), with: .color(Color(hex: 0x4E342E).opacity(a)))
            line(&g, CGPoint(x: 0, y: -r * 0.12), CGPoint(x: 0, y: r * 0.12), Color(hex: 0xEFEBE9).opacity(a), 2)
        }
    }
}

/// 상점 설명: 공격받은 상대 방울에 남는 흔적 (모습만)
func markDesc(_ a: Animal) -> String {
    switch a {
    case .snowHamster: return tr("❄️ 공격하면 맞은 방울이 꽁꽁 얼었다가 쨍그랑! (모습만)", "❄️ Hit bubbles freeze over, then shatter! (look only)", zh: "❄️ 被打的泡泡结冰后啪地碎裂！（仅外观）", hi: "❄️ चोट खाए बबल जम जाते हैं, फिर चकनाचूर! (सिर्फ़ रूप)", es: "❄️ ¡Las burbujas golpeadas se congelan y luego se rompen! (solo aspecto)", fr: "❄️ Les bulles touchées gèlent puis volent en éclats ! (look seulement)", ar: "❄️ الفقاعات المصابة تتجمد ثم تتحطم! (شكل فقط)", de: "❄️ Getroffene Blasen frieren ein und zerspringen! (nur Optik)", pt: "❄️ As bolhas atingidas congelam e depois se estilhaçam! (só visual)", ru: "❄️ Пузыри после удара замерзают и разбиваются! (только вид)", ja: "❄️ 攻撃した泡がカチコチに凍ってパリン！（見た目だけ）", th: "❄️ ฟองที่โดนจะแข็งเป็นน้ำแข็งแล้วแตก! (แค่หน้าตา)", vi: "❄️ Bong bóng trúng đòn đóng băng rồi vỡ vụn! (chỉ ngoại hình)", id: "❄️ Gelembung yang kena membeku lalu pecah! (tampilan saja)", tw: "❄️ 被打的泡泡結冰後啪地碎裂！（僅外觀）")
    case .goldHamster: return tr("✨ 공격하면 맞은 방울이 금빛으로 반짝 코팅 (모습만)", "✨ Hit bubbles get a shiny gold coat (look only)", zh: "✨ 被打的泡泡镀上金光（仅外观）", hi: "✨ चोट खाए बबल पर चमकदार सुनहरी परत (सिर्फ़ रूप)", es: "✨ Las burbujas golpeadas se cubren de oro brillante (solo aspecto)", fr: "✨ Les bulles touchées se couvrent d’or brillant (look seulement)", ar: "✨ الفقاعات المصابة تكتسي بطبقة ذهبية لامعة (شكل فقط)", de: "✨ Getroffene Blasen bekommen einen glänzenden Goldüberzug (nur Optik)", pt: "✨ As bolhas atingidas ganham uma camada de ouro brilhante (só visual)", ru: "✨ Пузыри после удара покрываются блестящим золотом (только вид)", ja: "✨ 攻撃した泡が金色にキラリ（見た目だけ）", th: "✨ ฟองที่โดนจะเคลือบทองวาววับ (แค่หน้าตา)", vi: "✨ Bong bóng trúng đòn được phủ vàng óng (chỉ ngoại hình)", id: "✨ Gelembung yang kena dilapisi emas berkilau (tampilan saja)", tw: "✨ 被打的泡泡鍍上金光（僅外觀）")
    case .pinkCat: return tr("💕 공격하면 맞은 방울에 하트 뿅뿅, 볼이 발그레 (모습만)", "💕 Hit bubbles blush and float hearts (look only)", zh: "💕 被打的泡泡冒出爱心、脸红（仅外观）", hi: "💕 चोट खाए बबल शरमाते हैं और दिल उड़ते हैं (सिर्फ़ रूप)", es: "💕 Las burbujas golpeadas se sonrojan y sueltan corazones (solo aspecto)", fr: "💕 Les bulles touchées rougissent et font flotter des cœurs (look seulement)", ar: "💕 الفقاعات المصابة تخجل وتطفو منها القلوب (شكل فقط)", de: "💕 Getroffene Blasen erröten und lassen Herzen schweben (nur Optik)", pt: "💕 As bolhas atingidas coram e soltam corações (só visual)", ru: "💕 Пузыри после удара краснеют, вокруг летают сердечки (только вид)", ja: "💕 攻撃した泡にハートがポンポン（見た目だけ）", th: "💕 ฟองที่โดนจะแก้มแดงและมีหัวใจลอย (แค่หน้าตา)", vi: "💕 Bong bóng trúng đòn ửng hồng và bay tim (chỉ ngoại hình)", id: "💕 Gelembung yang kena merona dan muncul hati (tampilan saja)", tw: "💕 被打的泡泡冒出愛心、臉紅（僅外觀）")
    case .blackCat: return tr("🐾 공격하면 맞은 방울에 발톱 자국 슥슥 (모습만)", "🐾 Hit bubbles get claw marks (look only)", zh: "🐾 被打的泡泡留下爪痕（仅外观）", hi: "🐾 चोट खाए बबल पर पंजों के निशान (सिर्फ़ रूप)", es: "🐾 Las burbujas golpeadas reciben arañazos (solo aspecto)", fr: "🐾 Les bulles touchées reçoivent des griffures (look seulement)", ar: "🐾 آثار مخالب على الفقاعات المصابة (شكل فقط)", de: "🐾 Getroffene Blasen bekommen Kratzspuren (nur Optik)", pt: "🐾 As bolhas atingidas ganham arranhões (só visual)", ru: "🐾 На пузырях после удара остаются царапины (только вид)", ja: "🐾 攻撃した泡にツメあとシュッシュッ（見た目だけ）", th: "🐾 ฟองที่โดนจะมีรอยข่วน (แค่หน้าตา)", vi: "🐾 Bong bóng trúng đòn có vết cào (chỉ ngoại hình)", id: "🐾 Gelembung yang kena dapat bekas cakaran (tampilan saja)", tw: "🐾 被打的泡泡留下爪痕（僅外觀）")
    case .luckyCat: return tr("🧧 공격하면 맞은 방울에 빨간 福 도장 쾅! (모습만)", "🧧 Hit bubbles get a red 福 stamp! (look only)", zh: "🧧 被打的泡泡盖上红色「福」印章！（仅外观）", hi: "🧧 चोट खाए बबल पर लाल 福 मोहर! (सिर्फ़ रूप)", es: "🧧 ¡Las burbujas golpeadas reciben un sello rojo 福! (solo aspecto)", fr: "🧧 Les bulles touchées reçoivent un tampon rouge 福 ! (look seulement)", ar: "🧧 ختم 福 أحمر على الفقاعات المصابة! (شكل فقط)", de: "🧧 Getroffene Blasen bekommen einen roten 福-Stempel! (nur Optik)", pt: "🧧 As bolhas atingidas ganham um carimbo vermelho 福! (só visual)", ru: "🧧 На пузырях после удара — красная печать 福! (только вид)", ja: "🧧 攻撃した泡に赤い「福」のハンコ！（見た目だけ）", th: "🧧 ฟองที่โดนจะถูกประทับตรา 福 สีแดง! (แค่หน้าตา)", vi: "🧧 Bong bóng trúng đòn được đóng dấu 福 đỏ! (chỉ ngoại hình)", id: "🧧 Gelembung yang kena dapat cap 福 merah! (tampilan saja)", tw: "🧧 被打的泡泡蓋上紅色「福」印章！（僅外觀）")
    case .octopus: return tr("💧 공격하면 맞은 방울에 물보라 촤악 (모습만)", "💧 Hit bubbles get a splash of water (look only)", zh: "💧 被打的泡泡溅起水花（仅外观）", hi: "💧 चोट खाए बबल पर पानी की छींटें (सिर्फ़ रूप)", es: "💧 Las burbujas golpeadas reciben una salpicadura de agua (solo aspecto)", fr: "💧 Les bulles touchées reçoivent une éclaboussure d’eau (look seulement)", ar: "💧 رذاذ ماء على الفقاعات المصابة (شكل فقط)", de: "💧 Getroffene Blasen bekommen einen Wasserspritzer (nur Optik)", pt: "💧 As bolhas atingidas levam um respingo de água (só visual)", ru: "💧 Пузыри после удара обрызгивает водой (только вид)", ja: "💧 攻撃した泡に水しぶきザバッ（見た目だけ）", th: "💧 ฟองที่โดนจะมีน้ำกระเซ็น (แค่หน้าตา)", vi: "💧 Bong bóng trúng đòn bị té nước (chỉ ngoại hình)", id: "💧 Gelembung yang kena terciprat air (tampilan saja)", tw: "💧 被打的泡泡濺起水花（僅外觀）")
    case .penguin: return tr("☃️ 공격하면 맞은 방울에 눈이 소복이 쌓였다 털려요 (모습만)", "☃️ Snow piles up on hit bubbles, then shakes off (look only)", zh: "☃️ 被打的泡泡积满雪又抖落（仅外观）", hi: "☃️ चोट खाए बबल पर बर्फ़ जमती है, फिर झड़ जाती है (सिर्फ़ रूप)", es: "☃️ La nieve se acumula en las burbujas golpeadas y luego se sacude (solo aspecto)", fr: "☃️ La neige s’entasse sur les bulles touchées puis tombe (look seulement)", ar: "☃️ يتراكم الثلج على الفقاعات المصابة ثم ينفض (شكل فقط)", de: "☃️ Auf getroffenen Blasen türmt sich Schnee und fällt dann ab (nur Optik)", pt: "☃️ A neve se acumula nas bolhas atingidas e depois cai (só visual)", ru: "☃️ На пузырях после удара копится снег, а потом осыпается (только вид)", ja: "☃️ 攻撃した泡に雪がこんもり（見た目だけ）", th: "☃️ หิมะกองบนฟองที่โดน แล้วสะบัดหลุด (แค่หน้าตา)", vi: "☃️ Tuyết phủ lên bong bóng trúng đòn rồi rũ xuống (chỉ ngoại hình)", id: "☃️ Salju menumpuk di gelembung yang kena lalu rontok (tampilan saja)", tw: "☃️ 被打的泡泡積滿雪又抖落（僅外觀）")
    case .panda: return tr("💮 공격하면 맞은 방울에 빨간 출석 도장 쾅 (모습만)", "💮 Hit bubbles get a red check-in stamp (look only)", zh: "💮 被打的泡泡盖上红色签到章（仅外观）", hi: "💮 चोट खाए बबल पर लाल हाज़िरी मोहर (सिर्फ़ रूप)", es: "💮 Las burbujas golpeadas reciben un sello rojo de asistencia (solo aspecto)", fr: "💮 Les bulles touchées reçoivent un tampon rouge de présence (look seulement)", ar: "💮 ختم حضور أحمر على الفقاعات المصابة (شكل فقط)", de: "💮 Getroffene Blasen bekommen einen roten Check-in-Stempel (nur Optik)", pt: "💮 As bolhas atingidas ganham um carimbo vermelho de presença (só visual)", ru: "💮 На пузырях после удара — красная печать отметки (только вид)", ja: "💮 攻撃した泡に赤い出席スタンプ（見た目だけ）", th: "💮 ฟองที่โดนจะถูกประทับตราเช็กอินสีแดง (แค่หน้าตา)", vi: "💮 Bong bóng trúng đòn được đóng dấu điểm danh đỏ (chỉ ngoại hình)", id: "💮 Gelembung yang kena dapat cap absen merah (tampilan saja)", tw: "💮 被打的泡泡蓋上紅色簽到章（僅外觀）")
    case .dragon: return tr("🔥 공격하면 맞은 방울에 불꽃 화르륵, 연기 모락 (모습만)", "🔥 Hit bubbles catch fire and smoke (look only)", zh: "🔥 被打的泡泡着火冒烟（仅外观）", hi: "🔥 चोट खाए बबल में आग और धुआँ (सिर्फ़ रूप)", es: "🔥 Las burbujas golpeadas arden y echan humo (solo aspecto)", fr: "🔥 Les bulles touchées prennent feu et fument (look seulement)", ar: "🔥 الفقاعات المصابة تشتعل ويتصاعد منها الدخان (شكل فقط)", de: "🔥 Getroffene Blasen fangen Feuer und qualmen (nur Optik)", pt: "🔥 As bolhas atingidas pegam fogo e soltam fumaça (só visual)", ru: "🔥 Пузыри после удара горят и дымятся (только вид)", ja: "🔥 攻撃した泡にほのおボウッ（見た目だけ）", th: "🔥 ฟองที่โดนจะติดไฟและมีควัน (แค่หน้าตา)", vi: "🔥 Bong bóng trúng đòn bốc cháy và bốc khói (chỉ ngoại hình)", id: "🔥 Gelembung yang kena terbakar dan berasap (tampilan saja)", tw: "🔥 被打的泡泡著火冒煙（僅外觀）")
    case .rabbit: return tr("🚩 공격하면 맞은 방울에 Win 깃발이 콕! (모습만)", "🚩 A \"Win\" flag gets planted on hit bubbles (look only)", zh: "🚩 被打的泡泡插上 Win 小旗（仅外观）", hi: "🚩 चोट खाए बबल पर \"जीत\" का झंडा गड़ता है (सिर्फ़ रूप)", es: "🚩 Se clava una bandera de \"Victoria\" en las burbujas golpeadas (solo aspecto)", fr: "🚩 Un drapeau « Victoire » est planté sur les bulles touchées (look seulement)", ar: "🚩 يُغرس علم \"فوز\" على الفقاعات المصابة (شكل فقط)", de: "🚩 Auf getroffenen Blasen wird eine „Sieg“-Flagge gehisst (nur Optik)", pt: "🚩 Uma bandeira de \"Vitória\" é fincada nas bolhas atingidas (só visual)", ru: "🚩 На пузырях после удара втыкается флаг «Победа» (только вид)", ja: "🚩 攻撃した泡に「Win」の旗がグサッ（見た目だけ）", th: "🚩 ปักธง \"ชนะ\" บนฟองที่โดน (แค่หน้าตา)", vi: "🚩 Cắm cờ \"Thắng\" lên bong bóng trúng đòn (chỉ ngoại hình)", id: "🚩 Bendera \"Menang\" ditancap di gelembung yang kena (tampilan saja)", tw: "🚩 被打的泡泡插上 Win 小旗（僅外觀）")
    case .knight: return tr("⚔️ 공격하면 맞은 방울을 칼로 쓱! 베고 불꽃이 번쩍 (모습만)", "⚔️ Hit bubbles get a swift sword slash and sparks (look only)", zh: "⚔️ 被打的泡泡被剑唰地一斩，火花四溅（仅外观）", hi: "⚔️ चोट खाए बबल पर तलवार का तेज़ वार और चिंगारियाँ (सिर्फ़ रूप)", es: "⚔️ Las burbujas golpeadas reciben un rápido tajo de espada y chispas (solo aspecto)", fr: "⚔️ Les bulles touchées reçoivent un coup d’épée rapide et des étincelles (look seulement)", ar: "⚔️ ضربة سيف سريعة وشرر على الفقاعات المصابة (شكل فقط)", de: "⚔️ Getroffene Blasen bekommen einen schnellen Schwerthieb und Funken (nur Optik)", pt: "⚔️ As bolhas atingidas levam um golpe rápido de espada e faíscas (só visual)", ru: "⚔️ По пузырям после удара — быстрый взмах меча и искры (только вид)", ja: "⚔️ 攻撃した泡を剣でスパッ！火花がキラリ（見た目だけ）", th: "⚔️ ฟองที่โดนจะถูกฟันฉับพร้อมประกายไฟ (แค่หน้าตา)", vi: "⚔️ Bong bóng trúng đòn bị chém một nhát và tóe lửa (chỉ ngoại hình)", id: "⚔️ Gelembung yang kena ditebas pedang dan berpercik (tampilan saja)", tw: "⚔️ 被打的泡泡被劍唰地一斬，火花四濺（僅外觀）")
    case .traitorCat: return tr("🐾 공격하면 맞은 방울에 고양이 발도장 콩! (모습만)", "🐾 Hit bubbles get a cat paw print! (look only)", zh: "🐾 被攻击的泡泡会留下猫爪印！（仅外观）", hi: "🐾 चोट खाए बबल पर बिल्ली के पंजे की छाप! (सिर्फ़ रूप)", es: "🐾 ¡Las burbujas golpeadas reciben una huella de gato! (solo aspecto)", fr: "🐾 Les bulles touchées reçoivent une empreinte de patte de chat ! (look seulement)", ar: "🐾 أثر مخلب قطة على الفقاعات المصابة! (شكل فقط)", de: "🐾 Getroffene Blasen bekommen einen Katzenpfotenabdruck! (nur Optik)", pt: "🐾 As bolhas atingidas ganham uma marca de pata de gato! (só visual)", ru: "🐾 На пузырях после удара остаётся кошачья лапка! (только вид)", ja: "🐾 攻撃した泡にネコの足あとがポン！（見た目だけ）", th: "🐾 ฟองที่โดนโจมตีจะมีรอยเท้าแมว! (แค่หน้าตา)", vi: "🐾 Bong bóng bị đánh sẽ có dấu chân mèo! (chỉ là hình)", id: "🐾 Gelembung yang kena dapat cap kaki kucing! (hanya tampilan)", tw: "🐾 被攻擊的泡泡會留下貓爪印！（僅外觀）")
    case .morph: return tr("🍃 공격하면 맞은 방울에 나뭇잎이 팔랑 붙었다가 펑! (모습만)", "🍃 Leaves flutter onto hit bubbles, then poof! (look only)", zh: "🍃 被打的泡泡粘上树叶，然后砰！（仅外观）", hi: "🍃 चोट खाए बबल पर पत्तियाँ उड़कर गिरती हैं, फिर पूफ़! (सिर्फ़ रूप)", es: "🍃 Las hojas revolotean sobre las burbujas golpeadas y ¡puf! (solo aspecto)", fr: "🍃 Des feuilles voltigent sur les bulles touchées, puis pouf ! (look seulement)", ar: "🍃 أوراق ترفرف على الفقاعات المصابة ثم بوف! (شكل فقط)", de: "🍃 Blätter flattern auf getroffene Blasen, dann puff! (nur Optik)", pt: "🍃 Folhas caem nas bolhas atingidas e depois puf! (só visual)", ru: "🍃 На пузыри после удара слетают листья — и пуф! (только вид)", ja: "🍃 攻撃した泡に葉っぱがひらり、そしてポン！（見た目だけ）", th: "🍃 ใบไม้ปลิวมาติดฟองที่โดน แล้วปุ๊บ! (แค่หน้าตา)", vi: "🍃 Lá bay dính lên bong bóng trúng đòn rồi bùm! (chỉ ngoại hình)", id: "🍃 Daun beterbangan menempel di gelembung yang kena, lalu puf! (tampilan saja)", tw: "🍃 被打的泡泡黏上樹葉，然後砰！（僅外觀）")
    case .unicorn: return tr("🌈 공격하면 맞은 방울에 무지개 고리와 별가루 반짝 (모습만)", "🌈 Rainbow rings and stardust swirl on hit bubbles (look only)", zh: "🌈 被打的泡泡环绕彩虹和星尘（仅外观）", hi: "🌈 चोट खाए बबल पर इंद्रधनुषी छल्ले और तारों की धूल घूमती है (सिर्फ़ रूप)", es: "🌈 Anillos arcoíris y polvo de estrellas giran en las burbujas golpeadas (solo aspecto)", fr: "🌈 Anneaux arc-en-ciel et poussière d’étoiles tourbillonnent sur les bulles touchées (look seulement)", ar: "🌈 حلقات قوس قزح وغبار نجوم يدور على الفقاعات المصابة (شكل فقط)", de: "🌈 Regenbogenringe und Sternenstaub wirbeln um getroffene Blasen (nur Optik)", pt: "🌈 Anéis de arco-íris e poeira de estrelas giram nas bolhas atingidas (só visual)", ru: "🌈 Вокруг пузырей после удара кружат радужные кольца и звёздная пыль (только вид)", ja: "🌈 攻撃した泡に虹の輪と星くず（見た目だけ）", th: "🌈 วงแหวนสายรุ้งและผงดาวหมุนบนฟองที่โดน (แค่หน้าตา)", vi: "🌈 Vòng cầu vồng và bụi sao xoáy trên bong bóng trúng đòn (chỉ ngoại hình)", id: "🌈 Cincin pelangi dan debu bintang berputar di gelembung yang kena (tampilan saja)", tw: "🌈 被打的泡泡環繞彩虹和星塵（僅外觀）")
    case .treasure: return CharText.markTreasure
    case .oracle: return CharText.markOracle
    case .twin: return CharText.markTwin
    case .santa: return markDesc(.penguin)      // ☃️ 눈이 소복이 (펭귄과 같은 흔적)
    case .newYear: return markDesc(.luckyCat)   // 🧧 빨간 福 도장 (복햄이와 같은 흔적)
    case .crown: return PremiumText.markCrown
    case .space: return PremiumText.markSpace
    case .pirate: return PremiumText.markPirate
    case .strayCat: return CatText.markStray
    case .ninjaCat: return CatText.markNinja
    case .spyCat: return CatText.markSpy
    case .yarnCat: return NewCatText.markYarn
    case .boxCat: return NewCatText.markBox
    case .nightCat: return NewCatText.markNight
    case .nineCat: return NewCatText.markNine
    default: return ""
    }
}

/// 📸 CI 스크린샷 데모 ("-demo marks"): 새 고양이 흔적을 애니메이션 세 순간에 멈춰서 나란히
struct MarksDemoView: View {
    private let cats: [Animal] = [.strayCat, .ninjaCat, .spyCat]
    private let moments: [CGFloat] = [0.12, 0.3, 0.55]

    var body: some View {
        VStack(spacing: 18) {
            ForEach(cats, id: \.self) { a in
                VStack(spacing: 2) {
                    Text(a.label).font(.system(size: 18, weight: .bold)).foregroundColor(UiColor.text)
                    HStack(spacing: 0) {
                        ForEach(moments, id: \.self) { t in
                            ZStack {
                                Circle().fill(Color(hex: 0xE7D6FF)).frame(width: 96, height: 96)
                                    .overlay(Circle().stroke(Color.white, lineWidth: 3))
                                HitMarkFx(mark: HitMark(at: CGPoint(x: 65, y: 80), kind: MarkKind.of(a, .cat)), frozen: t)
                            }
                            .frame(width: 130, height: 160)
                        }
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(hex: 0xFFF1F6).ignoresSafeArea())
    }
}
