import BubbleCore
import SwiftUI

// 계산은 모두 CGFloat로 (Double과 섞으면 컴파일러가 타입을 못 정함)
private let tau: CGFloat = .pi * 2

private func fcos(_ x: CGFloat) -> CGFloat { CGFloat(cos(Double(x))) }
private func fsin(_ x: CGFloat) -> CGFloat { CGFloat(sin(Double(x))) }
private func clamp01(_ x: CGFloat) -> CGFloat { min(1, max(0, x)) }

/// [c]에서 [ang] 방향으로 [d]만큼 간 점
private func polar(_ c: CGPoint, _ ang: CGFloat, _ d: CGFloat) -> CGPoint {
    CGPoint(x: c.x + fcos(ang) * d, y: c.y + fsin(ang) * d)
}

private func circle(_ c: CGPoint, _ r: CGFloat) -> Path {
    Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2))
}

// ======================= 캐릭터별 이펙트 테마 =======================

/// 터질 때·날아갈 때 흩뿌리는 모양
enum FxShape { case star, heart, paw, snow, coin, bone, leaf, cloud, moon, seed, ink, flame, ice, drop, flag, stamp, shuriken }

/// 캐릭터마다 다른 반짝이 색과 모양, 터질 때 붙는 이모지
struct FxTheme {
    let colors: [Color]
    let shapes: [FxShape]
    let emoji: String
    var main: Color { colors[0] }

    func color(_ k: Int) -> Color { colors[k % colors.count] }
    func shape(_ k: Int) -> FxShape { shapes[k % shapes.count] }

    static func of(_ side: Side, _ skin: Animal?) -> FxTheme {
        switch skin ?? (SideLook.of(side) == .cat ? nil : .hamster) {
        case nil:
            return FxTheme(colors: [Color(hex: 0xFF9A3C), Color(hex: 0xFFC94D), .white, Color(hex: 0xFFD3A8)], shapes: [.paw, .star], emoji: "🐾")
        case .hamster:
            return FxTheme(colors: [Color(hex: 0xB98CFF), Color(hex: 0xFF9EC7), .white, Color(hex: 0xFFE3A3)], shapes: [.seed, .heart, .star], emoji: "🌻")
        case .pinkCat:
            return FxTheme(colors: [Color(hex: 0xFF4FA0), Color(hex: 0xFFA8D2), .white, Color(hex: 0xFFD6EC)], shapes: [.heart, .star], emoji: "💗")
        case .blackCat:
            return FxTheme(colors: [Color(hex: 0x7A4DFF), Color(hex: 0xFFD54A), .white, Color(hex: 0x3B2A6B)], shapes: [.moon, .star], emoji: "🌙")
        case .snowHamster:
            return FxTheme(colors: [Color(hex: 0x5CC8FF), Color(hex: 0xBFE9FF), .white, Color(hex: 0x9AB8FF)], shapes: [.snow, .star], emoji: "❄️")
        case .octopus:
            return FxTheme(colors: [Color(hex: 0x4FC3F7), Color(hex: 0xB3E5FC), Color(hex: 0x29B6F6), .white], shapes: [.drop, .star], emoji: "💧")
        case .penguin:
            return FxTheme(colors: [Color(hex: 0x7FD3FF), .white, Color(hex: 0x5CC8FF), Color(hex: 0xBFE9FF)], shapes: [.ice, .snow, .star], emoji: "🐧")
        case .panda:
            return FxTheme(colors: [Color(hex: 0xE53935), Color(hex: 0xFFD54F), .white, Color(hex: 0xFF8A80)], shapes: [.stamp, .star, .heart], emoji: "💮")
        case .dragon:
            return FxTheme(colors: [Color(hex: 0xFF6A2B), Color(hex: 0xFFC21A), Color(hex: 0xFF2D55), .white], shapes: [.flame, .star], emoji: "🔥")
        case .rabbit:
            return FxTheme(colors: [Color(hex: 0xE53935), .white, Color(hex: 0xFFC94D), Color(hex: 0x64B5F6)], shapes: [.flag, .star], emoji: "🚩")
        case .unicorn:
            return FxTheme(colors: [Color(hex: 0xFF7EB3), Color(hex: 0xFFE066), Color(hex: 0x7FC8FF), Color(hex: 0xB98CFF), Color(hex: 0x7DDB9B), .white], shapes: [.star, .heart], emoji: "🌈")
        case .knight:
            return FxTheme(colors: [Color(hex: 0x8FB8F0), Color(hex: 0xD9E6F7), .white, Color(hex: 0xB9A3F0)], shapes: [.star, .ice], emoji: "🛡️")
        case .morph:
            return FxTheme(colors: [Color(hex: 0x8FAE6B), Color(hex: 0xC9B98A), Color(hex: 0x6E8B4E), .white], shapes: [.leaf, .star], emoji: "🍃")
        case .treasure:
            return FxTheme(colors: [Color(hex: 0xFFC21A), Color(hex: 0x9FE3FF), Color(hex: 0xD9B8FF), .white], shapes: [.coin, .star], emoji: "💎")
        case .oracle:
            return FxTheme(colors: [Color(hex: 0xB39DFF), Color(hex: 0x8FD3FF), Color(hex: 0xFFE680), .white], shapes: [.star, .moon], emoji: "🔮")
        case .twin:
            return FxTheme(colors: [Color(hex: 0xFF9EC7), Color(hex: 0xC6A8FF), Color(hex: 0xFFD7A8), .white], shapes: [.heart, .star], emoji: "💞")
        case .santa:
            return FxTheme(colors: [Color(hex: 0xE5303F), .white, Color(hex: 0x4CAF50), Color(hex: 0xFFD54F)], shapes: [.snow, .star, .heart], emoji: "🎁")
        case .newYear:
            return FxTheme(colors: [Color(hex: 0xE5303F), Color(hex: 0xFFC21A), Color(hex: 0xFF9EC7), .white], shapes: [.coin, .stamp, .star], emoji: "🧧")
        case .crown:
            return FxTheme(colors: [Color(hex: 0xFFC21A), Color(hex: 0xE5303F), Color(hex: 0xFFE680), .white], shapes: [.coin, .star, .heart], emoji: "👑")
        case .space:
            return FxTheme(colors: [Color(hex: 0xB39DFF), Color(hex: 0x8FD3FF), Color(hex: 0xFFE680), Color(hex: 0xFFB3E6), .white], shapes: [.star, .moon], emoji: "🌌")
        case .pirate:
            return FxTheme(colors: [Color(hex: 0x29B6F6), Color(hex: 0xFFC21A), Color(hex: 0xB3E5FC), .white], shapes: [.coin, .drop, .star], emoji: "🏴‍☠️")
        case .strayCat:
            return FxTheme(colors: [Color(hex: 0xFFB3C6), Color(hex: 0xFFC21A), Color(hex: 0xB8E0FF), Color(hex: 0xC8F0B8), .white], shapes: [.coin, .paw, .heart], emoji: "🪙")
        case .ninjaCat:
            return FxTheme(colors: [Color(hex: 0x6CC3A0), Color(hex: 0x3A3F4B), Color(hex: 0xFFB3D6), .white], shapes: [.star, .leaf, .cloud], emoji: "🥷")
        case .spyCat:
            return FxTheme(colors: [Color(hex: 0xB79CFF), Color(hex: 0xE8D3A2), Color(hex: 0x3A3F4B), Color(hex: 0xFFE680), .white], shapes: [.star, .moon, .paw], emoji: "🕶️")
        case .yarnCat:
            return FxTheme(colors: [Color(hex: 0xFF9EC7), Color(hex: 0x9ED8FF), Color(hex: 0xFFE07A), Color(hex: 0xB8E6B0), Color(hex: 0xC9A8FF)], shapes: [.heart, .paw, .star], emoji: "🧶")
        case .boxCat:
            return FxTheme(colors: [Color(hex: 0xE2B77A), Color(hex: 0xFFE6B8), Color(hex: 0xFFB3C6), Color(hex: 0xFFE680), .white], shapes: [.star, .heart, .paw], emoji: "📦")
        case .nightCat:
            return FxTheme(colors: [Color(hex: 0x7D6BD1), Color(hex: 0xFFE07A), Color(hex: 0xB8B0F0), .white], shapes: [.moon, .star], emoji: "🌙")
        case .nineCat:
            return FxTheme(colors: [Color(hex: 0xFF9EC7), Color(hex: 0x8FD3FF), Color(hex: 0xC9A8FF), Color(hex: 0xFFC97A), .white], shapes: [.flame, .star, .heart], emoji: "🔥")
        case .traitorCat:
            return FxTheme(colors: [Color(hex: 0xFF8C96), Color(hex: 0xFFE482), Color(hex: 0x8CC3FF), Color(hex: 0xA0E1A0), .white], shapes: [.paw, .star], emoji: "🐱")
        case .luckyCat:
            return FxTheme(colors: [Color(hex: 0xFFC21A), Color(hex: 0xE5303F), .white, Color(hex: 0xFFE680)], shapes: [.coin, .star, .heart], emoji: "💰")
        case .goldHamster:
            return FxTheme(colors: [Color(hex: 0xFFB800), Color(hex: 0xFFE680), .white, Color(hex: 0xFF9F1C)], shapes: [.coin, .star], emoji: "✨")
        case .sheep:
            return FxTheme(colors: [Color(hex: 0x9EC9FF), .white, Color(hex: 0xFFC2DE), Color(hex: 0xE8F1FF)], shapes: [.cloud, .star], emoji: "☁️")
        case .dog:
            return FxTheme(colors: [Color(hex: 0xC98A4B), Color(hex: 0x7FD3FF), .white, Color(hex: 0xFFE0B0)], shapes: [.bone, .paw, .star], emoji: "🦴")
        case .giraffe:
            return FxTheme(colors: [Color(hex: 0xFFC53D), Color(hex: 0x6CCB5F), Color(hex: 0xD9893A), .white], shapes: [.leaf, .star], emoji: "🍃")
        }
    }
}

/// 눈꽃 모양 선
private func snowPath(_ r: CGFloat) -> Path {
    var p = Path()
    for k in 0..<3 {
        let a: CGFloat = CGFloat(k) * .pi / 3
        let d = CGPoint(x: fcos(a) * r, y: fsin(a) * r)
        p.move(to: CGPoint(x: -d.x, y: -d.y))
        p.addLine(to: d)
        for s: CGFloat in [-1, 1] {
            let tip = CGPoint(x: d.x * 0.6 * s, y: d.y * 0.6 * s)
            for da: CGFloat in [0.7, -0.7] {
                let b = r * 0.32 * s
                p.move(to: tip)
                p.addLine(to: CGPoint(x: tip.x + fcos(a + da) * b, y: tip.y + fsin(a + da) * b))
            }
        }
    }
    return p
}

/// [shape]을 [c]에 반지름 [r]로 그림 ([rot]는 도 단위 회전)
func drawFx(_ ctx: inout GraphicsContext, _ shape: FxShape, _ c: CGPoint, _ r: CGFloat, _ color: Color, rot: CGFloat = 0) {
    guard r > 0.3 else { return }
    var g = ctx
    g.translateBy(x: c.x, y: c.y)
    g.rotate(by: .degrees(Double(rot)))
    let o = CGPoint.zero
    let shine = Color.white.opacity(0.75)
    switch shape {
    case .star:
        g.fill(sparklePath(o, r * 1.25), with: .color(color))
        g.fill(circle(o, r * 0.22), with: .color(.white.opacity(0.9)))
    case .heart:
        g.fill(heartPath(o, r), with: .color(color))
        g.fill(circle(CGPoint(x: -r * 0.45, y: -r * 0.35), r * 0.2), with: .color(shine))
    case .paw:
        g.fill(Path(ellipseIn: CGRect(x: -r * 0.55, y: -r * 0.05, width: r * 1.1, height: r * 0.9)), with: .color(color))
        let toes: [CGPoint] = [CGPoint(x: -0.62, y: -0.3), CGPoint(x: -0.22, y: -0.72), CGPoint(x: 0.22, y: -0.72), CGPoint(x: 0.62, y: -0.3)]
        for t in toes {
            g.fill(circle(CGPoint(x: t.x * r, y: t.y * r), r * 0.26), with: .color(color))
        }
    case .snow:
        g.stroke(snowPath(r), with: .color(color), style: StrokeStyle(lineWidth: r * 0.2, lineCap: .round))
    case .coin:
        g.fill(circle(o, r), with: .color(color))
        g.stroke(circle(o, r * 0.72), with: .color(Color(hex: 0xE08A00)), lineWidth: r * 0.16)
        g.fill(circle(CGPoint(x: -r * 0.35, y: -r * 0.35), r * 0.22), with: .color(shine))
    case .bone:
        g.fill(Path(CGRect(x: -r * 0.7, y: -r * 0.2, width: r * 1.4, height: r * 0.4)), with: .color(color))
        let ends: [CGPoint] = [CGPoint(x: -0.75, y: -0.22), CGPoint(x: -0.75, y: 0.22), CGPoint(x: 0.75, y: -0.22), CGPoint(x: 0.75, y: 0.22)]
        for e in ends {
            g.fill(circle(CGPoint(x: e.x * r, y: e.y * r), r * 0.27), with: .color(color))
        }
    case .leaf:
        var p = Path()
        p.move(to: CGPoint(x: 0, y: -r))
        p.addQuadCurve(to: CGPoint(x: 0, y: r), control: CGPoint(x: r * 0.95, y: 0))
        p.addQuadCurve(to: CGPoint(x: 0, y: -r), control: CGPoint(x: -r * 0.95, y: 0))
        g.fill(p, with: .color(color))
        var vein = Path()
        vein.move(to: CGPoint(x: 0, y: -r * 0.8))
        vein.addLine(to: CGPoint(x: 0, y: r * 0.8))
        g.stroke(vein, with: .color(.white.opacity(0.6)), lineWidth: r * 0.1)
    case .cloud:
        var p = circle(CGPoint(x: -r * 0.45, y: r * 0.12), r * 0.5)
        p.addPath(circle(CGPoint(x: 0, y: -r * 0.12), r * 0.62))
        p.addPath(circle(CGPoint(x: r * 0.48, y: r * 0.12), r * 0.48))
        p.addPath(Path(roundedRect: CGRect(x: -r * 0.9, y: 0, width: r * 1.8, height: r * 0.6), cornerRadius: r * 0.3))
        g.fill(p, with: .color(color))
    case .moon:
        let bite = circle(CGPoint(x: r * 0.45, y: -r * 0.25), r * 0.85)
        g.drawLayer { l in
            l.clip(to: bite, options: .inverse)
            l.fill(circle(o, r), with: .color(color))
        }
    case .ink:
        var p = circle(o, r * 0.75)
        p.addPath(circle(CGPoint(x: r * 0.7, y: -r * 0.35), r * 0.4))
        p.addPath(circle(CGPoint(x: -r * 0.65, y: r * 0.45), r * 0.32))
        p.addPath(circle(CGPoint(x: r * 0.2, y: r * 0.95), r * 0.2))
        g.fill(p, with: .color(color))
        g.fill(circle(CGPoint(x: -r * 0.25, y: -r * 0.3), r * 0.2), with: .color(.white.opacity(0.35)))
    case .ice:
        // 얼음 조각: 길쭉한 마름모 + 반짝 면
        var p = Path()
        p.move(to: CGPoint(x: 0, y: -r * 1.2))
        p.addLine(to: CGPoint(x: r * 0.45, y: 0))
        p.addLine(to: CGPoint(x: 0, y: r * 1.2))
        p.addLine(to: CGPoint(x: -r * 0.45, y: 0))
        p.closeSubpath()
        g.fill(p, with: .color(color))
        var face = Path()
        face.move(to: CGPoint(x: 0, y: -r * 1.2))
        face.addLine(to: CGPoint(x: r * 0.45, y: 0))
        face.addLine(to: .zero)
        face.closeSubpath()
        g.fill(face, with: .color(.white.opacity(0.55)))
    case .flame:
        var p = Path()
        p.move(to: CGPoint(x: 0, y: -r * 1.1))
        p.addCurve(to: CGPoint(x: 0, y: r * 0.9), control1: CGPoint(x: r * 0.9, y: -r * 0.2), control2: CGPoint(x: r * 0.8, y: r * 0.9))
        p.addCurve(to: CGPoint(x: 0, y: -r * 1.1), control1: CGPoint(x: -r * 0.8, y: r * 0.9), control2: CGPoint(x: -r * 0.9, y: -r * 0.2))
        g.fill(p, with: .color(color))
        g.fill(Path(ellipseIn: CGRect(x: -r * 0.32, y: 0, width: r * 0.64, height: r * 0.8)), with: .color(Color(hex: 0xFFF4B0)))
    case .seed:
        g.fill(Path(ellipseIn: CGRect(x: -r * 0.45, y: -r, width: r * 0.9, height: r * 2)), with: .color(color))
        var line = Path()
        line.move(to: CGPoint(x: 0, y: -r * 0.7))
        line.addLine(to: CGPoint(x: 0, y: r * 0.7))
        g.stroke(line, with: .color(.white.opacity(0.7)), style: StrokeStyle(lineWidth: r * 0.14, lineCap: .round))
    case .drop:
        // 💧 물방울: 위가 뾰족한 눈물 모양 + 반짝
        var p = Path()
        p.move(to: CGPoint(x: 0, y: -r * 1.1))
        p.addCurve(to: CGPoint(x: r * 0.8, y: r * 0.35), control1: CGPoint(x: r * 0.25, y: -r * 0.5), control2: CGPoint(x: r * 0.8, y: 0))
        p.addCurve(to: CGPoint(x: -r * 0.8, y: r * 0.35), control1: CGPoint(x: r * 0.8, y: r * 0.85), control2: CGPoint(x: -r * 0.8, y: r * 0.85))
        p.addCurve(to: CGPoint(x: 0, y: -r * 1.1), control1: CGPoint(x: -r * 0.8, y: 0), control2: CGPoint(x: -r * 0.25, y: -r * 0.5))
        p.closeSubpath()
        g.fill(p, with: .color(color))
        g.fill(Path(ellipseIn: CGRect(x: -r * 0.5, y: -r * 0.05, width: r * 0.4, height: r * 0.4)), with: .color(.white.opacity(0.7)))
    case .shuriken:
        // 🥷 수리검: 날 네 개짜리 별 + 날마다 밝은 면 + 가운데 구멍
        var blade = Path()
        var shineP = Path()
        for k in 0..<4 {
            let a = CGFloat(k) * .pi / 2
            let tip = CGPoint(x: fcos(a) * r * 1.2, y: fsin(a) * r * 1.2)
            let l = CGPoint(x: fcos(a - .pi / 4) * r * 0.38, y: fsin(a - .pi / 4) * r * 0.38)
            let rr = CGPoint(x: fcos(a + .pi / 4) * r * 0.38, y: fsin(a + .pi / 4) * r * 0.38)
            if k == 0 { blade.move(to: l) } else { blade.addLine(to: l) }
            blade.addLine(to: tip)
            blade.addLine(to: rr)
            shineP.move(to: o); shineP.addLine(to: tip); shineP.addLine(to: rr); shineP.closeSubpath()
        }
        blade.closeSubpath()
        g.fill(blade, with: .color(color))
        g.fill(shineP, with: .color(.white.opacity(0.35)))
        g.fill(circle(o, r * 0.2), with: .color(Color(hex: 0x2A2E38)))
        g.fill(circle(o, r * 0.09), with: .color(.white.opacity(0.8)))
    case .stamp:
        // 💮 출석 도장: 하얀 종이 위 빨간 동그라미 + 체크 (테마 색과 상관없이 도장은 빨강)
        // 테마 색으로 모양을 그린 뒤 sourceIn으로 색만 바꿈 → 사라질 때의 투명도는 그대로
        var check = Path()
        check.move(to: CGPoint(x: -r * 0.4, y: 0))
        check.addLine(to: CGPoint(x: -r * 0.1, y: r * 0.32))
        check.addLine(to: CGPoint(x: r * 0.45, y: -r * 0.35))
        let bound = Path(CGRect(x: -r * 1.2, y: -r * 1.2, width: r * 2.4, height: r * 2.4))
        g.drawLayer { l in
            l.fill(circle(o, r * 0.95), with: .color(color))
            l.blendMode = .sourceIn
            l.fill(bound, with: .color(.white.opacity(0.85)))
        }
        g.drawLayer { l in
            l.stroke(circle(o, r * 0.8), with: .color(color), lineWidth: r * 0.2)
            l.stroke(check, with: .color(color), style: StrokeStyle(lineWidth: r * 0.2, lineCap: .round))
            l.blendMode = .sourceIn
            l.fill(bound, with: .color(Color(hex: 0xE53935)))
        }
    case .flag:
        // 🚩 작은 깃발
        var pole = Path()
        pole.move(to: CGPoint(x: -r * 0.5, y: -r))
        pole.addLine(to: CGPoint(x: -r * 0.5, y: r))
        g.stroke(pole, with: .color(Color(hex: 0x8D6E63)), style: StrokeStyle(lineWidth: r * 0.16, lineCap: .round))
        var f = Path()
        f.move(to: CGPoint(x: -r * 0.45, y: -r))
        f.addLine(to: CGPoint(x: r * 0.9, y: -r * 0.6))
        f.addLine(to: CGPoint(x: -r * 0.45, y: -r * 0.15))
        f.closeSubpath()
        g.fill(f, with: .color(color))
    }
}

/// 파티클 하나의 무작위 값 (같은 seed면 같은 모양)
struct FxPart { let a: CGFloat; let s: CGFloat; let spin: CGFloat; let k: Int }

func fxParts(_ n: Int, seed: UInt64) -> [FxPart] {
    var g = SeededRandom(seed: seed)
    var out: [FxPart] = []
    for _ in 0..<n {
        let a = g.next(), s = g.next(), spin = g.next() * 2 - 1, k = Int(g.next() * 1000)
        out.append(FxPart(a: a, s: s, spin: spin, k: k))
    }
    return out
}

/// 화려한 폭발: 섬광 + 빛줄기 + 충격파 2겹 + 캐릭터 모양 파편 + 반짝이 가루. [p]는 0 → 1.
func drawBurst(_ ctx: inout GraphicsContext, _ c: CGPoint, _ radius: CGFloat, _ p: CGFloat, _ theme: FxTheme, _ ps: [FxPart], rays: Int = 12) {
    let fade: CGFloat = 1 - p
    // 섬광
    let fr: CGFloat = radius * (0.5 + p * 0.9)
    let flash = Gradient(colors: [.white.opacity(Double(fade * fade * 0.95)), theme.main.opacity(Double(fade * fade * 0.5)), .clear])
    ctx.fill(circle(c, fr), with: .radialGradient(flash, center: c, startRadius: 0, endRadius: fr))
    // 빛줄기
    if p < 0.6 {
        let rp: CGFloat = p / 0.6
        let width: CGFloat = (1 - rp) * radius * 0.09
        for i in 0..<rays {
            let ang: CGFloat = CGFloat(i) * tau / CGFloat(rays) + p * 0.6
            var ray = Path()
            ray.move(to: polar(c, ang, radius * (0.2 + rp * 0.5)))
            ray.addLine(to: polar(c, ang, radius * (0.6 + rp * 1.1)))
            ctx.stroke(ray, with: .color(theme.color(i).opacity(Double((1 - rp) * 0.9))),
                       style: StrokeStyle(lineWidth: width, lineCap: .round))
        }
    }
    // 충격파 2겹
    ctx.stroke(circle(c, radius * (0.5 + p)), with: .color(theme.main.opacity(Double(fade * 0.85))), lineWidth: fade * radius * 0.06)
    let p2: CGFloat = clamp01((p - 0.12) / 0.88)
    if p2 > 0 {
        ctx.stroke(circle(c, radius * (0.4 + p2 * 1.4)), with: .color(.white.opacity(Double((1 - p2) * 0.9))), lineWidth: (1 - p2) * radius * 0.04)
    }
    // 파편 (캐릭터 모양)
    let ease: CGFloat = 1 - fade * fade
    let n = CGFloat(ps.count)
    for (i, q) in ps.enumerated() {
        let ang: CGFloat = (CGFloat(i) / n + q.a * 0.08) * tau
        let dist: CGFloat = radius * (0.25 + ease * (0.9 + q.s * 0.9))
        var pos = polar(c, ang, dist)
        pos.y += p * p * radius * 0.5
        let sz: CGFloat = radius * (0.06 + q.s * 0.06) * (1 - p * 0.6)
        drawFx(&ctx, theme.shape(q.k), pos, sz, theme.color(q.k).opacity(Double(1 - p * p)), rot: q.spin * 360 * p)
    }
    // 반짝이 가루 (깜빡임)
    for i in 0..<ps.count {
        let q = ps[(i * 7) % ps.count]
        let ang: CGFloat = (q.a + CGFloat(i) * 0.13) * tau
        let dist: CGFloat = radius * (0.3 + p * (0.5 + q.s * 1.3))
        let tw: CGFloat = 0.5 + 0.5 * fsin(p * 30 + CGFloat(i))
        ctx.fill(circle(polar(c, ang, dist), radius * 0.025 * (1 + q.s)), with: .color(.white.opacity(Double(fade * tw))))
    }
}

// ======================= 방울 안 효과 (터짐 · 선택) =======================

/// 방울이 터질 때 캐릭터별 화려한 효과
struct PopBurst: View {
    let side: Side
    let skin: Animal?
    let p: Double
    /// 터뜨린 쪽 (상대 공격에 터지면 상대 캐릭터 모양: 👑 왕관이면 👑 펑!)
    var by: (side: Side, skin: Animal?)? = nil

    private static let parts = fxParts(30, seed: 11)

    private var textScale: CGFloat {
        let q = CGFloat(p)
        return q < 0.25 ? 0.4 + q / 0.25 * 0.9 : 1.3 - (q - 0.25) * 0.3
    }

    var body: some View {
        let theme = by.map { FxTheme.of($0.side, $0.skin) } ?? FxTheme.of(side, skin)
        let q = CGFloat(p)
        let fade: Double = min(1, (1 - p) * 1.4)
        let angle: Double = -8 + p * 10
        return ZStack {
            // 방울 밖으로도 튀어나가도록 그리는 영역을 넓힘
            Canvas { ctx, sz in
                let r: CGFloat = (min(sz.width, sz.height) - 120) / 2
                drawBurst(&ctx, CGPoint(x: sz.width / 2, y: sz.height / 2), r * 1.15, q, theme, Self.parts, rays: 14)
            }
            .padding(-60)
            .allowsHitTesting(false)
            Text(theme.emoji + " " + t("펑!"))
                .font(.system(size: 30, weight: .black))
                .foregroundColor(.white)
                .shadow(color: theme.main, radius: 8)
                .shadow(color: theme.main, radius: 3)
                .scaleEffect(textScale)
                .rotationEffect(.degrees(angle))
                .opacity(fade)
        }
    }
}

/// 고른 방울 주위를 빙글빙글 도는 반짝이
struct SelectedSparkles: View {
    let side: Side
    let skin: Animal?
    let time: Double

    private static func draw(_ ctx: inout GraphicsContext, _ sz: CGSize, _ theme: FxTheme, _ spin: CGFloat) {
        let r: CGFloat = (min(sz.width, sz.height) - 60) / 2
        let c = CGPoint(x: sz.width / 2, y: sz.height / 2)
        let glow = Gradient(colors: [.clear, UiColor.gold.opacity(0.45), .clear])
        ctx.fill(circle(c, r * 1.3), with: .radialGradient(glow, center: c, startRadius: 0, endRadius: r * 1.3))
        for i in 0..<8 {
            let fi = CGFloat(i)
            let ang: CGFloat = (spin + fi / 8) * tau
            let rr: CGFloat = r * (1.08 + 0.06 * fsin(spin * 2 * tau + fi))
            let pos = polar(c, ang, rr)
            let tw: CGFloat = 0.55 + 0.45 * fsin(spin * 3 * tau + fi * 1.7)
            if i % 2 == 0 {
                drawFx(&ctx, theme.shape(i / 2), pos, r * 0.13 * tw, theme.color(i / 2), rot: spin * 360)
            } else {
                ctx.fill(sparklePath(pos, r * 0.16 * tw), with: .color(UiColor.gold))
            }
        }
    }

    var body: some View {
        let theme = FxTheme.of(side, skin)
        let spin = CGFloat(time.truncatingRemainder(dividingBy: 2.6) / 2.6)
        return Canvas { ctx, sz in Self.draw(&ctx, sz, theme, spin) }
            .padding(-30)
            .allowsHitTesting(false)
    }
}

// ======================= 날아가서 치는 방울 =======================

/// 화면에 날아다니는 방울 하나 (좌표는 게임 화면 기준)
struct FlyingShot: Identifiable, Equatable {
    let id = UUID()
    let from: CGPoint
    var to: CGPoint
    let side: Side
    let skin: Animal?
    let power: Int
    /// 상대 방울을 침 (아니면 내 방울 키우기)
    let attack: Bool
    /// 이 방울을 치면 터짐
    let boom: Bool
    /// 분할: 가위로 싹둑 자른 절반이 옆 방울로 날아감
    var split: Bool = false
    /// 맞을 방울 원의 반지름. 0이면 날아가는 방울 크기로 대신함
    var toRadius: CGFloat = 0
    /// 맞을 방울 자리 이름 ("\(side)\(번호)") — 날아가는 동안 화면 배치가 바뀌어도 지금 자리를 다시 찾음
    var toKey: String = ""
    let start = Date()

    static let flySec = 0.52
    static let impactSec = 0.75

    /// 날아가는 곡선의 조절점 (옆으로 휘어서 날아감)
    var ctrl: CGPoint {
        let dx: CGFloat = to.x - from.x, dy: CGFloat = to.y - from.y
        let k: CGFloat = from.x <= to.x ? 0.28 : -0.28
        return CGPoint(x: (from.x + to.x) / 2 - dy * k, y: (from.y + to.y) / 2 + dx * k)
    }

    /// 곡선 방향에 수직인 단위 벡터 (꼬리 흔들림용)
    var perp: CGPoint {
        let dx: CGFloat = to.x - from.x, dy: CGFloat = to.y - from.y
        let len: CGFloat = max(1, (dx * dx + dy * dy).squareRoot())
        return CGPoint(x: -dy / len, y: dx / len)
    }

    func at(_ t: CGFloat) -> CGPoint {
        let u: CGFloat = 1 - t
        let a: CGFloat = u * u, b: CGFloat = 2 * u * t, c: CGFloat = t * t
        let cp = ctrl
        return CGPoint(x: from.x * a + cp.x * b + to.x * c, y: from.y * a + cp.y * b + to.y * c)
    }

    var orb: CGFloat { CGFloat(34 + power * 4) }
}

/// 날아가는 방울 하나: 반짝이 꼬리를 남기며 휘어서 날아가 부딪힘
struct ShotFx: View {
    private let shot: FlyingShot

    /// [live]: 맞을 방울의 지금 가운데 · 반지름 (차례 안내 글이 바뀌며 방울 줄이 움직여도 한가운데에 맞게)
    init(shot: FlyingShot, live: (CGPoint, CGFloat)? = nil) {
        var s = shot
        if let live {
            s.to = live.0
            if live.1 > 0 { s.toRadius = live.1 }
        }
        self.shot = s
    }

    private static let trail = fxParts(22, seed: 5)

    /// 살짝 뒤로 당겼다가 쓩
    private static func flyEase(_ x: CGFloat) -> CGFloat {
        let s: CGFloat = 1.2
        let back: CGFloat = x * x * ((s + 1) * x - s)
        return back * 0.5 + x * 0.5
    }

    private static func drawFlying(_ ctx: inout GraphicsContext, _ shot: FlyingShot, _ theme: FxTheme, _ f: CGFloat) {
        let orb = shot.orb
        let perp = shot.perp
        let count = CGFloat(trail.count)
        for (k, q) in trail.enumerated() {
            let tk: CGFloat = f - CGFloat(k + 1) * 0.028
            if tk <= 0 { continue }
            let fade: CGFloat = 1 - CGFloat(k) / count
            let base = shot.at(tk)
            let w: CGFloat = fsin(tk * 22 + q.a * 6) * orb * 0.35 * q.s
            let pos = CGPoint(x: base.x + perp.x * w, y: base.y + perp.y * w)
            ctx.fill(circle(base, orb * 0.5 * fade), with: .color(theme.main.opacity(Double(fade * 0.25))))
            if k % 2 == 0 {
                drawFx(&ctx, theme.shape(q.k), pos, orb * 0.22 * fade, theme.color(q.k).opacity(Double(fade)), rot: q.spin * 300 * f)
            } else {
                ctx.fill(sparklePath(pos, orb * 0.2 * fade), with: .color(.white.opacity(Double(fade))))
            }
        }
        // 🌌 우주: 별가루가 쏟아지는 꼬리 · 🏴‍☠️ 해적: 물살 꼬리
        if shot.skin == .space { drawStardustTrail(&ctx, shot.at, f, orb) }
        if shot.skin == .pirate { drawWaveTrail(&ctx, shot.at, f, orb) }
        let head = shot.at(f)
        if shot.skin == .penguin {
            // 🐧 서리 오라 + 속도선 + 날 밑에서 튀는 눈가루·얼음 조각
            let aura = Gradient(colors: [Color(hex: 0xE6F8FF).opacity(0.95), Color(hex: 0x7FD3FF).opacity(0.45), .clear])
            ctx.fill(circle(head, orb * 1.6), with: .radialGradient(aura, center: head, startRadius: 0, endRadius: orb * 1.6))
            let prev = shot.at(max(0, f - 0.05))
            let vx: CGFloat = prev.x - head.x, vy: CGFloat = prev.y - head.y
            let vl: CGFloat = max(0.01, (vx * vx + vy * vy).squareRoot())
            let back = CGPoint(x: vx / vl, y: vy / vl)
            for k in 0..<6 {
                let o: CGFloat = (CGFloat(k) - 2.5) * orb * 0.22
                let a0 = CGPoint(x: head.x + back.x * orb * 0.9 + perp.x * o, y: head.y + back.y * orb * 0.9 + perp.y * o)
                let len: CGFloat = orb * (1.2 + CGFloat(k % 3) * 0.5)
                var line = Path()
                line.move(to: a0)
                line.addLine(to: CGPoint(x: a0.x + back.x * len, y: a0.y + back.y * len))
                ctx.stroke(line, with: .color(.white.opacity(Double(0.75 - CGFloat(k) * 0.08))), style: StrokeStyle(lineWidth: orb * 0.05, lineCap: .round))
            }
            for (k, q) in trail.enumerated() where k < 12 {
                let life: CGFloat = (f * 6 + q.a).truncatingRemainder(dividingBy: 1)
                let dist: CGFloat = orb * (0.4 + life * 1.6)
                let side: CGFloat = q.spin * orb * 0.8 * life
                let spray = CGPoint(x: head.x + back.x * dist + perp.x * side,
                                    y: head.y + orb * 0.55 + back.y * dist + perp.y * side - life * orb * (0.6 + q.s))
                let a: CGFloat = 1 - life
                if k % 3 == 0 {
                    drawFx(&ctx, .ice, spray, orb * 0.16 * a, Color(hex: 0xBFE9FF).opacity(Double(a)), rot: q.spin * 200 + life * 300)
                } else {
                    ctx.fill(circle(spray, orb * (0.05 + q.s * 0.06)), with: .color(.white.opacity(Double(a * 0.9))))
                }
            }
            // 썰매: 얼음 위 두 줄 스키 자국 + 썰매
            for off: CGFloat in [-0.18, 0.18] {
                var track = Path()
                for k in 0...18 {
                    let tk: CGFloat = max(0, f - CGFloat(k) * 0.03)
                    let b = shot.at(tk)
                    let pt = CGPoint(x: b.x + perp.x * orb * off, y: b.y + perp.y * orb * off + orb * 0.55)
                    if k == 0 { track.move(to: pt) } else { track.addLine(to: pt) }
                }
                ctx.stroke(track, with: .color(Color(hex: 0xBFE9FF).opacity(0.8)), style: StrokeStyle(lineWidth: orb * 0.08, lineCap: .round))
            }
            drawSled(&ctx, CGPoint(x: head.x, y: head.y + orb * 0.15), orb * 0.62)
            return
        }
        // 빛나는 방울
        let glow = Gradient(colors: [.white, theme.main.opacity(0.7), theme.main.opacity(0)])
        ctx.fill(circle(head, orb * 1.1), with: .radialGradient(glow, center: head, startRadius: 0, endRadius: orb * 1.1))
        ctx.stroke(circle(head, orb * 0.62), with: .color(.white.opacity(0.95)), lineWidth: orb * 0.07)
        ctx.fill(circle(CGPoint(x: head.x - orb * 0.28, y: head.y - orb * 0.3), orb * 0.12), with: .color(.white.opacity(0.9)))
    }

    private static func drawImpact(_ ctx: inout GraphicsContext, _ shot: FlyingShot, _ theme: FxTheme, _ h: CGFloat) {
        let ps = fxParts(14 + shot.power * 3 + (shot.boom ? 8 : 0), seed: UInt64(shot.power * 7 + 3))
        // 맞은 방울 크기에 맞춤: 고리가 방울 안쪽에서 시작해 테두리를 지나 살짝 밖까지 퍼짐
        let radius: CGFloat = shot.toRadius > 0
            ? shot.toRadius * (shot.boom ? 1.05 : 0.9)
            : shot.orb * (1.5 + CGFloat(shot.power) * 0.08) * (shot.boom ? 1.2 : 1)
        drawBurst(&ctx, shot.to, radius, h, theme, ps, rays: shot.boom ? 18 : 12)
        // 🌌 은하수 별가루 · 🏴‍☠️ 큰 파도 (방울을 덮칠 만큼 크게)
        if shot.skin == .space && shot.attack { drawGalaxyBurst(&ctx, shot.to, radius * 1.25, h) }
        if shot.skin == .pirate && shot.attack { drawPirateWave(&ctx, shot.to, radius * 1.15, h) }
    }

    @ViewBuilder
    private func scene(_ el: Double) -> some View {
        let theme = FxTheme.of(shot.side, shot.skin)
        let flying = el < FlyingShot.flySec
        let f: CGFloat = clamp01(Self.flyEase(clamp01(CGFloat(el / FlyingShot.flySec))))
        let h: CGFloat = clamp01(CGFloat((el - FlyingShot.flySec) / FlyingShot.impactSec))
        let raw: CGFloat = clamp01(CGFloat(el / FlyingShot.flySec))
        ZStack(alignment: .topLeading) {
            Canvas { ctx, _ in
                if shot.split && flying { Self.drawSlash(&ctx, shot, theme, raw) }
                if flying {
                    Self.drawFlying(&ctx, shot, theme, f)
                } else {
                    Self.drawImpact(&ctx, shot, theme, h)
                }
            }
            if flying {
                if shot.split && raw < 0.6 { scissors(raw / 0.6) }
                critter(f)
            } else {
                plus(theme, h)
            }
        }
    }

    /// ✂️ 분할: 원래 방울을 대각선으로 싹둑 (빛나는 칼자국 + 반짝이 폭발)
    private static func drawSlash(_ ctx: inout GraphicsContext, _ shot: FlyingShot, _ theme: FxTheme, _ raw: CGFloat) {
        let orb = shot.orb
        let slashT: CGFloat = clamp01(raw / 0.3)
        let fade: CGFloat = raw < 0.55 ? 1 : clamp01(1 - (raw - 0.55) / 0.45)
        let len: CGFloat = orb * 2.2
        let a0 = CGPoint(x: shot.from.x - 0.75 * len, y: shot.from.y + 0.66 * len)
        let a1 = CGPoint(x: a0.x + 0.75 * len * 2 * slashT, y: a0.y - 0.66 * len * 2 * slashT)
        var line = Path()
        line.move(to: a0)
        line.addLine(to: a1)
        ctx.stroke(line, with: .color(theme.main.opacity(Double(0.55 * fade))), style: StrokeStyle(lineWidth: orb * 0.45, lineCap: .round))
        ctx.stroke(line, with: .color(.white.opacity(Double(fade))), style: StrokeStyle(lineWidth: orb * 0.16, lineCap: .round))
        ctx.fill(sparklePath(a1, orb * 0.55 * fade), with: .color(.white.opacity(Double(fade))))
        let sp: CGFloat = clamp01(raw / 0.55)
        if sp > 0.3 {
            drawBurst(&ctx, shot.from, orb * 1.6, clamp01((sp - 0.3) / 0.7), theme, fxParts(18, seed: 81), rays: 10)
        }
        // 💧 물햄스터: 자른 자리에서 물보라가 촤악
        if shot.skin == .octopus { drawWaterSplash(&ctx, shot.from, orb * 1.5, (raw - 0.1) / 0.85) }
    }

    /// ✂️ 가위가 휙 지나감 ([k]: 0 → 1)
    private func scissors(_ k: CGFloat) -> some View {
        let travel: CGFloat = shot.orb * 2.2
        let x: CGFloat = shot.from.x - travel * 0.75 + travel * 1.5 * k
        let y: CGFloat = shot.from.y + travel * 0.66 - travel * 1.32 * k - 30
        let angle: Double = Double(-40 + 30 * fsin(k * 12))
        let scale: CGFloat = 0.6 + 0.8 * fsin(k * .pi)
        let alpha: Double = k < 0.8 ? 1 : Double((1 - k) / 0.2)
        return Text("✂️").font(.system(size: 44))
            .rotationEffect(.degrees(angle))
            .scaleEffect(scale)
            .opacity(alpha)
            .position(x: x, y: y)
    }

    private func critter(_ f: CGFloat) -> some View {
        // 🐧 펭귄은 썰매에 탄 채 살짝 기울기만, 나머지는 빙글빙글
        let spin: Double = shot.skin == .penguin ? Double(fsin(f * 18) * 10) : Double(f) * 360 * (shot.attack ? 1 : -1)
        return Critter(side: shot.side, skin: shot.skin, happy: true)
            .frame(width: shot.orb, height: shot.orb)
            .scaleEffect(0.8 + f * 0.3)
            .rotationEffect(.degrees(spin))
            .position(shot.at(f))
    }

    /// 부딪힌 자리에 떠오르는 +N
    private func plus(_ theme: FxTheme, _ h: CGFloat) -> some View {
        let scale: CGFloat = h < 0.2 ? 0.5 + h * 4 : 1.3 - (h - 0.2) * 0.35
        let alpha: Double = h < 0.7 ? 1 : Double((1 - h) / 0.3)
        return Text(shot.split ? "✂️ +\(shot.power)" : "+\(shot.power)")
            .font(.system(size: 28, weight: .black))
            .foregroundColor(.white)
            .shadow(color: theme.main, radius: 8)
            .shadow(color: theme.main, radius: 3)
            .scaleEffect(scale)
            .opacity(alpha)
            .position(x: shot.to.x, y: shot.to.y - 36 - h * 48)
    }

    var body: some View {
        TimelineView(.animation) { tl in
            scene(tl.date.timeIntervalSince(shot.start))
        }
        .allowsHitTesting(false)
    }
}

/// 상대를 치면 화면이 살짝 흔들림 (animatableData를 1씩 올리면 한 번 흔들림)
struct ShakeEffect: GeometryEffect {
    var amount: CGFloat = 7
    var animatableData: CGFloat
    func effectValue(size: CGSize) -> ProjectionTransform {
        let k: CGFloat = 1 - (animatableData - animatableData.rounded(.down))
        let x: CGFloat = fsin(animatableData * tau * 4) * amount * k
        let y: CGFloat = fcos(animatableData * tau * 3) * amount * 0.5 * k
        return ProjectionTransform(CGAffineTransform(translationX: x, y: y))
    }
}

// ======================= 출석 완료 팝업 =======================

/// 출석 완료! 쏟아지는 색종이 · 회전하는 빛 · 도장 쾅 · 💰 숫자 올라가기
struct CheckinCelebration: View {
    let day: Int
    let coins: Int
    let potion: Bool
    var panda: Int = 0
    var harvest: Int = 0
    var sebae: Int = 0
    let onClose: () -> Void
    @State private var startedAt = Date()
    @State private var pop = false

    var body: some View {
        TimelineView(.animation) { tl in
            CheckinFrame(day: day, coins: coins, potion: potion, panda: panda, harvest: harvest, sebae: sebae, onClose: onClose,
                         el: tl.date.timeIntervalSince(startedAt), now: tl.date.timeIntervalSinceReferenceDate, pop: pop)
        }
        .contentShape(Rectangle())
        .onTapGesture(perform: onClose)
        .onAppear {
            startedAt = Date()
            withAnimation(.spring(response: 0.55, dampingFraction: 0.5)) { pop = true }
        }
    }
}

/// 출석 팝업의 한 장면 (el: 시작 후 지난 초)
private struct CheckinFrame: View {
    let day: Int
    let coins: Int
    let potion: Bool
    let panda: Int
    let harvest: Int
    let sebae: Int
    let onClose: () -> Void
    let el: Double
    let now: Double
    let pop: Bool

    private static let confetti = fxParts(70, seed: 21)
    private static let burstParts = fxParts(34, seed: 31)
    private static let confettiColors: [Color] = [UiColor.primary, UiColor.gold, UiColor.accent, Color(hex: 0x5CD6B4), Color(hex: 0x6EC1FF), Color(hex: 0xFF8A65), .white]
    private static let burstTheme = FxTheme(colors: [UiColor.gold, UiColor.primary, .white, UiColor.accent], shapes: [.star, .heart, .coin], emoji: "🎉")

    private var stamp: CGFloat { let s = clamp01(CGFloat((el - 0.38) / 0.32)); return s * s }
    private var burstP: CGFloat { clamp01(CGFloat((el - 0.7) / 1.1)) }
    private var countEase: CGFloat { let c = clamp01(CGFloat((el - 0.65) / 0.9)); return 1 - (1 - c) * (1 - c) * (1 - c) }

    /// 회전하는 빛줄기 + 떨어지는 색종이
    fileprivate static func drawBackdrop(_ ctx: inout GraphicsContext, _ size: CGSize, _ now: Double, _ shine: CGFloat) {
        let c = CGPoint(x: size.width / 2, y: size.height * 0.42)
        let big: CGFloat = max(size.width, size.height)
        let spin = CGFloat(now.truncatingRemainder(dividingBy: 9) / 9)
        let rayGrad = Gradient(colors: [UiColor.gold.opacity(Double(0.32 * shine)), .clear])
        for i in 0..<16 {
            let a0: CGFloat = (spin + CGFloat(i) / 16) * tau
            var p = Path()
            p.move(to: c)
            p.addLine(to: polar(c, a0, big))
            p.addLine(to: polar(c, a0 + .pi / 22, big))
            p.closeSubpath()
            ctx.fill(p, with: .radialGradient(rayGrad, center: c, startRadius: 0, endRadius: big * 0.6))
        }
        let fall = CGFloat(now.truncatingRemainder(dividingBy: 3.6) / 3.6)
        for (i, q) in confetti.enumerated() {
            let yy: CGFloat = (fall + q.a).truncatingRemainder(dividingBy: 1) * (size.height + 80) - 40
            let xx: CGFloat = q.s * size.width + fsin(fall * tau * (1 + q.spin) + CGFloat(i)) * 30
            let pt = CGPoint(x: xx, y: yy)
            let color = confettiColors[q.k % confettiColors.count]
            let sz: CGFloat = 5 + q.s * 4
            switch q.k % 3 {
            case 0:
                var g = ctx
                g.translateBy(x: xx, y: yy)
                g.rotate(by: .degrees(Double(fall * 720 * q.spin) + Double(q.k)))
                g.fill(Path(CGRect(x: -sz, y: -sz * 0.45, width: sz * 2, height: sz * 0.9)), with: .color(color))
            case 1:
                ctx.fill(circle(pt, sz * 0.6), with: .color(color))
            default:
                ctx.fill(sparklePath(pt, sz), with: .color(color))
            }
        }
    }

    /// 도장 뒤 폭죽 + 둘레 반짝이
    private static func drawStampFx(_ ctx: inout GraphicsContext, _ sz: CGSize, _ burstP: CGFloat, _ now: Double) {
        let c = CGPoint(x: sz.width / 2, y: sz.height / 2)
        let m: CGFloat = min(sz.width, sz.height)
        if burstP > 0 && burstP < 1 {
            drawBurst(&ctx, c, m / 2 * 0.75, burstP, burstTheme, burstParts, rays: 16)
        }
        let tw0 = CGFloat(now.truncatingRemainder(dividingBy: 1.6) / 1.6)
        let colors: [Color] = [UiColor.gold, UiColor.primary, UiColor.accent]
        for i in 0..<6 {
            let fi = CGFloat(i)
            let tw: CGFloat = 0.5 + 0.5 * fsin(tw0 * 2 * tau + fi * 1.3)
            ctx.fill(sparklePath(polar(c, (tw0 + fi / 6) * tau, m * 0.36), 9 * tw), with: .color(colors[i % 3]))
        }
    }

    var body: some View {
        ZStack {
            RadialGradient(colors: [Color(hex: 0x3A1F5C, alpha: 0.8), Color(hex: 0x140B22, alpha: 0.93)], center: .center, startRadius: 0, endRadius: 600)
                .ignoresSafeArea()
            Canvas { ctx, size in Self.drawBackdrop(&ctx, size, now, pop ? 1 : 0) }
                .ignoresSafeArea()
                .allowsHitTesting(false)
            card
                .scaleEffect(pop ? 1 : 0.6)
                .opacity(pop ? 1 : 0)
        }
    }

    private var card: some View {
        VStack(spacing: 0) {
            stampView
            title
            dayRow.padding(.top, 14)
            rewards.padding(.top, 16)
            if panda > 0 {
                // 🐼 출석 판다 보너스
                rewardChip("🐼", tr("판다 보너스 💰 +\(panda)", "Panda bonus 💰 +\(panda)", zh: "熊猫奖励 💰 +\(panda)", hi: "पांडा बोनस 💰 +\(panda)", es: "Bono panda 💰 +\(panda)",
                                   fr: "Bonus panda 💰 +\(panda)", ar: "مكافأة الباندا 💰 +\(panda)", de: "Panda-Bonus 💰 +\(panda)", pt: "Bônus panda 💰 +\(panda)", ru: "Бонус панды 💰 +\(panda)",
                                   ja: "パンダボーナス 💰 +\(panda)", th: "โบนัสแพนด้า 💰 +\(panda)", vi: "Thưởng gấu trúc 💰 +\(panda)", id: "Bonus panda 💰 +\(panda)", tw: "熊貓獎勵 💰 +\(panda)"), Color(hex: 0x6CCB5F))
                    .scaleEffect(0.6 + 0.4 * countEase)
                    .padding(.top, 8)
            }
            if sebae > 0 {
                // 🧧 신년 햄스터 세뱃돈
                rewardChip("🧧", LimitedText.sebae(sebae), Color(hex: 0xE5303F))
                    .scaleEffect(0.6 + 0.4 * countEase)
                    .padding(.top, 8)
            }
            if harvest > 0 {
                // 🌾 독립 햄스터의 땅 수확
                rewardChip("🌾", tr("우리 땅 수확 💰 +\(harvest)", "Land harvest 💰 +\(harvest)", zh: "土地收获 💰 +\(harvest)", hi: "ज़मीन की फ़सल 💰 +\(harvest)", es: "Cosecha de tu tierra 💰 +\(harvest)",
                                   fr: "Récolte de ta terre 💰 +\(harvest)", ar: "حصاد الأرض 💰 +\(harvest)", de: "Ernte deines Landes 💰 +\(harvest)", pt: "Colheita da sua terra 💰 +\(harvest)", ru: "Урожай с земли 💰 +\(harvest)",
                                   ja: "ぼくらの土地の収穫 💰 +\(harvest)", th: "เก็บเกี่ยวดินแดน 💰 +\(harvest)", vi: "Thu hoạch vùng đất 💰 +\(harvest)", id: "Panen lahan 💰 +\(harvest)", tw: "土地收穫 💰 +\(harvest)"), Color(hex: 0xE0A63A))
                    .scaleEffect(0.6 + 0.4 * countEase)
                    .padding(.top, 8)
            }
            hint.padding(.top, 10)
            okButton.padding(.top, 16)
        }
        .padding(.horizontal, 22).padding(.vertical, 24)
        .background(RoundedRectangle(cornerRadius: 30).fill(LinearGradient(colors: [Color(hex: 0xFFF7FB), Color(hex: 0xF1ECFF)], startPoint: .top, endPoint: .bottom)))
        .overlay(RoundedRectangle(cornerRadius: 30).stroke(AngularGradient(colors: [UiColor.primary, UiColor.gold, UiColor.accent, Color(hex: 0x6EC1FF), UiColor.primary], center: .center), lineWidth: 3))
        .contentShape(Rectangle())
        .onTapGesture {}
        .padding(28)
    }

    /// 도장 쾅!
    private var stampView: some View {
        let s = stamp
        let b = burstP
        let t0 = now
        let scale: CGFloat = 2.6 - 1.6 * s
        let angle: Double = Double(-14 * s)
        let alpha: Double = Double(min(1, s * 2))
        let dayText = tr("\(day)일째", "DAY \(day)", zh: "第\(day)天", hi: "दिन \(day)", es: "DÍA \(day)", fr: "JOUR \(day)", ar: "اليوم \(day)", de: "TAG \(day)",
                         pt: "DIA \(day)", ru: "ДЕНЬ \(day)", ja: "\(day)日目", th: "วันที่ \(day)", vi: "NGÀY \(day)", id: "HARI \(day)", tw: "第\(day)天")
        return ZStack {
            Canvas { ctx, sz in Self.drawStampFx(&ctx, sz, b, t0) }
                .frame(width: 220, height: 220)
                .allowsHitTesting(false)
            ZStack {
                Circle().fill(RadialGradient(colors: [UiColor.primary, UiColor.primaryDark], center: .center, startRadius: 0, endRadius: 54))
                Circle().stroke(Color.white, lineWidth: 4)
                VStack(spacing: 0) {
                    Text(dayText).font(.system(size: 20, weight: .black)).foregroundColor(.white)
                    Image(systemName: "checkmark").font(.system(size: 30, weight: .black)).foregroundColor(.white)
                }
            }
            .frame(width: 108, height: 108)
            .scaleEffect(scale)
            .rotationEffect(.degrees(angle))
            .opacity(alpha)
        }
        .frame(width: 130, height: 130)
    }

    private var title: some View {
        Text(tr("출석 완료!", "Checked in!", zh: "签到成功！", hi: "हाज़िरी लग गई!", es: "¡Asistencia lista!", fr: "Présence validée !", ar: "تم تسجيل الحضور!", de: "Eingecheckt!",
                pt: "Presença feita!", ru: "Вход отмечен!", ja: "出席完了！", th: "เช็กอินแล้ว!", vi: "Đã điểm danh!", id: "Sudah absen!", tw: "簽到成功！"))
            .font(.system(size: 30, weight: .black))
            .foregroundStyle(LinearGradient(colors: [UiColor.primaryDark, UiColor.accent], startPoint: .leading, endPoint: .trailing))
            .shadow(color: UiColor.gold.opacity(0.6), radius: 5, y: 3)
            .padding(.top, 10)
    }

    /// 7일 진행 동그라미
    private var dayRow: some View {
        let todayScale: CGFloat = min(stamp * 1.25, 1 + 0.25 * (1 - burstP))
        return HStack(spacing: 5) {
            ForEach(1...7, id: \.self) { d in
                dayDot(d).scaleEffect(d == day ? todayScale : 1)
            }
        }
    }

    private func dayDot(_ d: Int) -> some View {
        let done = d <= day
        let today = d == day
        let colors: [Color] = today ? [UiColor.gold, Color(hex: 0xFF9F1C)]
            : done ? [UiColor.primary, UiColor.primaryDark]
            : [Color.black.opacity(0.12), Color.black.opacity(0.09)]
        let label = done ? "✓" : (d == 7 ? "💖" : "\(d)")
        return ZStack {
            Circle().fill(LinearGradient(colors: colors, startPoint: .top, endPoint: .bottom))
            if today { Circle().stroke(Color.white, lineWidth: 2) }
            Text(label)
                .font(.system(size: done ? 16 : 12, weight: .black))
                .foregroundColor(done ? .white : UiColor.text.opacity(0.5))
        }
        .frame(width: 32, height: 32)
    }

    private var rewards: some View {
        let shown = Int((CGFloat(coins) * countEase).rounded())
        let potionScale: CGFloat = 0.6 + 0.4 * countEase
        return HStack(spacing: 10) {
            rewardChip("💰", "+\(shown)", UiColor.gold)
            if potion { rewardChip("💖", "+1", Color(hex: 0xFF5C8A)).scaleEffect(potionScale) }
        }
    }

    private var hint: some View {
        let next = day % 7 + 1
        let nc = OnlineService.checkinCoins[next - 1]
        let text = day == 7
            ? tr("🎉 7일 개근! 내일은 1일째부터 다시 시작해요", "🎉 7-day streak! Tomorrow starts again at day 1", zh: "🎉 连续 7 天！明天从第 1 天重新开始",
                 hi: "🎉 लगातार 7 दिन! कल फिर दिन 1 से शुरू", es: "🎉 ¡7 días seguidos! Mañana vuelves al día 1", fr: "🎉 7 jours d’affilée ! Demain, retour au jour 1",
                 ar: "🎉 7 أيام متتالية! غدًا تبدأ من اليوم 1 من جديد", de: "🎉 7 Tage am Stück! Morgen geht’s bei Tag 1 weiter", pt: "🎉 7 dias seguidos! Amanhã recomeça no dia 1",
                 ru: "🎉 7 дней подряд! Завтра снова с 1-го дня", ja: "🎉 7日皆勤！明日は1日目から", th: "🎉 ต่อเนื่อง 7 วัน! พรุ่งนี้เริ่มวันที่ 1 ใหม่", vi: "🎉 Chuỗi 7 ngày! Mai bắt đầu lại từ ngày 1", id: "🎉 Beruntun 7 hari! Besok mulai lagi dari hari 1", tw: "🎉 連續 7 天！明天從第 1 天重新開始")
            : tr("내일도 오면 💰 +\(nc)", "Come back tomorrow for 💰 +\(nc)", zh: "明天再来可得 💰 +\(nc)",
                 hi: "कल आएँ और पाएँ 💰 +\(nc)", es: "Vuelve mañana por 💰 +\(nc)", fr: "Reviens demain pour 💰 +\(nc)", ar: "عُد غدًا واحصل على 💰 +\(nc)", de: "Morgen wieder: 💰 +\(nc)",
                 pt: "Volte amanhã por 💰 +\(nc)", ru: "Завтра: 💰 +\(nc)", ja: "明日も来ると 💰 +\(nc)", th: "พรุ่งนี้กลับมารับ 💰 +\(nc)", vi: "Mai quay lại nhận 💰 +\(nc)", id: "Kembali besok untuk 💰 +\(nc)", tw: "明天再來可得 💰 +\(nc)")
        return Text(text)
            .font(.system(size: 13, weight: .semibold))
            .foregroundColor(UiColor.text.opacity(0.7))
            .multilineTextAlignment(.center)
    }

    private var okButton: some View {
        Button(action: onClose) {
            Text(tr("좋아요! 💕", "Yay! 💕", zh: "太好了！💕", hi: "वाह! 💕", es: "¡Genial! 💕", fr: "Super ! 💕", ar: "رائع! 💕", de: "Juhu! 💕", pt: "Oba! 💕", ru: "Ура! 💕", ja: "やった！💕", th: "เย้! 💕", vi: "Yay! 💕", id: "Asyik! 💕", tw: "太好了！💕"))
                .font(.system(size: 18, weight: .black))
                .foregroundColor(.white)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 12)
                .background(Capsule().fill(LinearGradient(colors: [UiColor.primary, UiColor.accent], startPoint: .leading, endPoint: .trailing)))
        }
    }

    private func rewardChip(_ icon: String, _ text: String, _ color: Color) -> some View {
        HStack(spacing: 6) {
            Text(icon).font(.system(size: 24))
            Text(text).font(.system(size: 24, weight: .black)).foregroundColor(UiColor.text).monospacedDigit()
        }
        .padding(.horizontal, 16).padding(.vertical, 8)
        .background(Capsule().fill(color.opacity(0.18)))
        .overlay(Capsule().stroke(color.opacity(0.7), lineWidth: 2))
    }
}

// ======================= 미션 완료 팝업 =======================

/// 미션 보상 받기! 과녁이 빙글 돌며 튀어나오고 팡 터짐 · 💰 숫자 올라가기
struct MissionCelebration: View {
    let label: String
    let coins: Int
    let onClose: () -> Void
    @State private var startedAt = Date()
    @State private var pop = false

    var body: some View {
        TimelineView(.animation) { tl in
            MissionFrame(label: label, coins: coins, onClose: onClose,
                         el: tl.date.timeIntervalSince(startedAt), now: tl.date.timeIntervalSinceReferenceDate, pop: pop)
        }
        .contentShape(Rectangle())
        .onTapGesture(perform: onClose)
        .onAppear {
            startedAt = Date()
            withAnimation(.spring(response: 0.55, dampingFraction: 0.5)) { pop = true }
        }
    }
}

private struct MissionFrame: View {
    let label: String
    let coins: Int
    let onClose: () -> Void
    let el: Double
    let now: Double
    let pop: Bool

    private static let burstParts = fxParts(30, seed: 41)
    private static let burstTheme = FxTheme(colors: [UiColor.gold, Color(hex: 0x5CD6B4), .white, UiColor.primary], shapes: [.coin, .star], emoji: "🎯")
    private static let mint = Color(hex: 0x5CD6B4)

    /// 과녁: 0.25초 뒤 통통 튀며 한 바퀴 돌고 나타남
    private var badge: CGFloat {
        let x = clamp01(CGFloat((el - 0.25) / 0.6))
        // 살짝 넘쳤다가 돌아오는 느낌
        let over: CGFloat = fsin(x * .pi) * 0.25 * (1 - x)
        return x + over
    }
    private var burstP: CGFloat { clamp01(CGFloat((el - 0.42) / 1.1)) }
    private var countEase: CGFloat { let c = clamp01(CGFloat((el - 0.5) / 0.8)); return 1 - (1 - c) * (1 - c) * (1 - c) }

    private static func drawBadgeFx(_ ctx: inout GraphicsContext, _ sz: CGSize, _ burstP: CGFloat, _ now: Double) {
        let c = CGPoint(x: sz.width / 2, y: sz.height / 2)
        let m: CGFloat = min(sz.width, sz.height)
        if burstP > 0 && burstP < 1 {
            drawBurst(&ctx, c, m / 2 * 0.75, burstP, burstTheme, burstParts, rays: 16)
        }
        let tw0 = CGFloat(now.truncatingRemainder(dividingBy: 1.6) / 1.6)
        let colors: [Color] = [UiColor.gold, mint, UiColor.accent]
        for i in 0..<6 {
            let fi = CGFloat(i)
            let tw: CGFloat = 0.5 + 0.5 * fsin(tw0 * 2 * tau + fi * 1.3)
            ctx.fill(sparklePath(polar(c, (tw0 + fi / 6) * tau, m * 0.36), 9 * tw), with: .color(colors[i % 3]))
        }
    }

    var body: some View {
        ZStack {
            RadialGradient(colors: [Color(hex: 0x1F3A5C, alpha: 0.8), Color(hex: 0x0B1622, alpha: 0.93)], center: .center, startRadius: 0, endRadius: 600)
                .ignoresSafeArea()
            Canvas { ctx, size in CheckinFrame.drawBackdrop(&ctx, size, now, pop ? 1 : 0) }
                .ignoresSafeArea()
                .allowsHitTesting(false)
            card
                .scaleEffect(pop ? 1 : 0.6)
                .opacity(pop ? 1 : 0)
        }
    }

    private var card: some View {
        VStack(spacing: 0) {
            badgeView
            title
            Text("✅ " + label)
                .font(.system(size: 16, weight: .bold))
                .foregroundColor(UiColor.text.opacity(0.8))
                .padding(.top, 6)
            coinChip.padding(.top, 16)
            Text(tr("상점에서 쓸 수 있는 💰 포인트가 들어왔어요", "💰 shop points added — spend them in the shop", zh: "💰 商店积分已到账", hi: "💰 शॉप पॉइंट जुड़ गए — दुकान में खर्च करें", es: "💰 Puntos de tienda añadidos",
                    fr: "💰 Points boutique ajoutés", ar: "💰 أُضيفت نقاط المتجر — أنفقها في المتجر", de: "💰 Shop-Punkte gutgeschrieben", pt: "💰 Pontos da loja adicionados", ru: "💰 Очки магазина начислены",
                    ja: "💰 ショップポイントが入りました", th: "เพิ่ม 💰 แต้มร้านค้าแล้ว — ใช้ได้ในร้านค้า", vi: "Đã cộng 💰 điểm cửa hàng — dùng trong cửa hàng", id: "💰 poin toko ditambahkan — belanjakan di toko", tw: "💰 商店積分已到帳"))
                .font(.system(size: 13, weight: .semibold))
                .foregroundColor(UiColor.text.opacity(0.7))
                .multilineTextAlignment(.center)
                .padding(.top, 10)
            okButton.padding(.top, 16)
        }
        .padding(.horizontal, 22).padding(.vertical, 24)
        .background(RoundedRectangle(cornerRadius: 30).fill(LinearGradient(colors: [Color(hex: 0xF4FFFB), Color(hex: 0xEFF3FF)], startPoint: .top, endPoint: .bottom)))
        .overlay(RoundedRectangle(cornerRadius: 30).stroke(AngularGradient(colors: [Self.mint, UiColor.gold, UiColor.accent, Color(hex: 0x6EC1FF), Self.mint], center: .center), lineWidth: 3))
        .contentShape(Rectangle())
        .onTapGesture {}
        .padding(28)
    }

    private var badgeView: some View {
        let b = badge
        let bp = burstP
        let t0 = now
        let spin: Double = Double((1 - min(1, b)) * -360)
        return ZStack {
            Canvas { ctx, sz in Self.drawBadgeFx(&ctx, sz, bp, t0) }
                .frame(width: 220, height: 220)
                .allowsHitTesting(false)
            ZStack {
                Circle().fill(RadialGradient(colors: [Color(hex: 0x7BE3C4), Color(hex: 0x2FB58F)], center: .center, startRadius: 0, endRadius: 54))
                Circle().stroke(Color.white, lineWidth: 4)
                Text("🎯").font(.system(size: 54))
            }
            .frame(width: 108, height: 108)
            .scaleEffect(max(0.01, b))
            .rotationEffect(.degrees(spin))
        }
        .frame(width: 130, height: 130)
    }

    private var title: some View {
        Text(tr("미션 완료!", "Mission complete!", zh: "任务完成！", hi: "मिशन पूरा!", es: "¡Misión cumplida!", fr: "Mission réussie !", ar: "اكتملت المهمة!", de: "Mission geschafft!",
                pt: "Missão cumprida!", ru: "Задание выполнено!", ja: "ミッション達成！", th: "ภารกิจสำเร็จ!", vi: "Hoàn thành nhiệm vụ!", id: "Misi selesai!", tw: "任務完成！"))
            .font(.system(size: 30, weight: .black))
            .foregroundStyle(LinearGradient(colors: [Color(hex: 0x1F9E7A), UiColor.accent], startPoint: .leading, endPoint: .trailing))
            .shadow(color: UiColor.gold.opacity(0.6), radius: 5, y: 3)
            .padding(.top, 10)
    }

    private var coinChip: some View {
        let shown = Int((CGFloat(coins) * countEase).rounded())
        let scale: CGFloat = 0.85 + 0.15 * countEase
        return HStack(spacing: 6) {
            Text("💰").font(.system(size: 24))
            Text("+\(shown)").font(.system(size: 24, weight: .black)).foregroundColor(UiColor.text).monospacedDigit()
        }
        .padding(.horizontal, 16).padding(.vertical, 8)
        .background(Capsule().fill(UiColor.gold.opacity(0.18)))
        .overlay(Capsule().stroke(UiColor.gold.opacity(0.7), lineWidth: 2))
        .scaleEffect(scale)
    }

    private var okButton: some View {
        Button(action: onClose) {
            Text(tr("좋아요! 💕", "Yay! 💕", zh: "太好了！💕", hi: "वाह! 💕", es: "¡Genial! 💕", fr: "Super ! 💕", ar: "رائع! 💕", de: "Juhu! 💕", pt: "Oba! 💕", ru: "Ура! 💕", ja: "やった！💕", th: "เย้! 💕", vi: "Yay! 💕", id: "Asyik! 💕", tw: "太好了！💕"))
                .font(.system(size: 18, weight: .black))
                .foregroundColor(.white)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 12)
                .background(Capsule().fill(LinearGradient(colors: [Color(hex: 0x3CC9A0), UiColor.accent], startPoint: .leading, endPoint: .trailing)))
        }
    }
}

// ======================= 💰 복냥이 동전 =======================

/// 복냥이 효과로 튀어나오는 동전 (좌표는 게임 화면 기준)
struct CoinPop: Identifiable, Equatable {
    let id = UUID()
    let at: CGPoint
    var amount: Int = 1
    let start = Date()
    static let sec = 1.7
}

/// 금화 하나 ([spin]: 1이면 정면, 0에 가까우면 옆면)
private func drawGoldCoin(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ spin: CGFloat, _ alpha: Double) {
    let w: CGFloat = r * min(1, max(0.12, spin))
    let edge = CGRect(x: c.x - w + r * 0.08, y: c.y - r + r * 0.06, width: w * 2, height: r * 2)
    ctx.fill(Path(ellipseIn: edge), with: .color(Color(hex: 0xC77800).opacity(alpha)))
    let face = CGRect(x: c.x - w, y: c.y - r, width: w * 2, height: r * 2)
    let grad = Gradient(colors: [Color(hex: 0xFFF3A0).opacity(alpha), Color(hex: 0xFFC21A).opacity(alpha), Color(hex: 0xE59A00).opacity(alpha)])
    ctx.fill(Path(ellipseIn: face), with: .linearGradient(grad, startPoint: CGPoint(x: face.minX, y: face.minY), endPoint: CGPoint(x: face.maxX, y: face.maxY)))
    let rim = CGRect(x: c.x - w * 0.72, y: c.y - r * 0.72, width: w * 1.44, height: r * 1.44)
    ctx.stroke(Path(ellipseIn: rim), with: .color(Color(hex: 0xFFF7C2).opacity(alpha * 0.9)), lineWidth: r * 0.09)
    if spin > 0.45 {
        ctx.fill(sparklePath(c, r * 0.42 * spin), with: .color(Color(hex: 0xFFFBE6).opacity(alpha)))
    }
}

/// 💰 복냥이 동전 터짐: 금빛 햇살 · 통 튀어 오르는 큰 금화 · 분수처럼 흩어지는 작은 금화 · 반짝이 가루 · "💰 +1"
struct CoinPopFx: View {
    let pop: CoinPop

    private static let theme = FxTheme(colors: [Color(hex: 0xFFC21A), Color(hex: 0xFFE680), .white, Color(hex: 0xFF8A3D)], shapes: [.star, .coin], emoji: "💰")
    private static let parts = fxParts(22, seed: 51)
    private static let dust = fxParts(26, seed: 61)
    /// 분수 금화: (방향, 세기, 회전 속도)
    private static let fountain: [(CGFloat, CGFloat, CGFloat)] = {
        var g = SeededRandom(seed: 71)
        return (0..<9).map { i in
            let dir: CGFloat = -.pi / 2 + CGFloat(i - 4) * 0.33 + (g.next() - 0.5) * 0.2
            return (dir, 0.75 + g.next() * 0.5, 10 + g.next() * 14)
        }
    }()
    private static let coinR: CGFloat = 20

    private static func headY(_ at: CGPoint, _ t: CGFloat) -> CGFloat {
        let up = min(1, t / 0.8)
        return at.y - 110 * (1 - (1 - up) * (1 - up)) + 20 * t * t
    }

    private static func draw(_ ctx: inout GraphicsContext, _ at: CGPoint, _ t: CGFloat) {
        let coinR = Self.coinR
        let head = CGPoint(x: at.x, y: headY(at, t))
        // 1) 맞은 자리 금빛 폭발
        if t < 0.6 { drawBurst(&ctx, at, coinR * 3.4, t / 0.6, theme, parts, rays: 14) }
        // 2) 큰 금화 뒤 햇살
        let glowA: CGFloat = t < 0.15 ? t / 0.15 : (t > 0.75 ? (1 - t) / 0.25 : 1)
        for i in 0..<12 {
            let a0: CGFloat = t * 2.2 + CGFloat(i) * tau / 12
            let len: CGFloat = coinR * (3.2 + 0.4 * fsin(t * 20 + CGFloat(i)))
            var ray = Path()
            ray.move(to: head)
            ray.addLine(to: polar(head, a0, len))
            ray.addLine(to: polar(head, a0 + .pi / 18, len))
            ray.closeSubpath()
            let g = Gradient(colors: [Color(hex: 0xFFE680).opacity(Double(0.75 * glowA)), .clear])
            ctx.fill(ray, with: .radialGradient(g, center: head, startRadius: 0, endRadius: len))
        }
        let haloR: CGFloat = coinR * 2.6
        let halo = Gradient(colors: [Color(hex: 0xFFF8D0).opacity(Double(0.95 * glowA)), Color(hex: 0xFFC21A).opacity(Double(0.35 * glowA)), .clear])
        ctx.fill(circle(head, haloR), with: .radialGradient(halo, center: head, startRadius: 0, endRadius: haloR))
        // 3) 분수 금화
        let ft: CGFloat = clamp01((t - 0.05) / 0.9)
        if ft > 0 {
            for (i, f) in fountain.enumerated() {
                let v: CGFloat = 210 * f.1
                let x: CGFloat = at.x + fcos(f.0) * v * ft
                let y: CGFloat = at.y + fsin(f.0) * v * ft + 260 * ft * ft
                let a: CGFloat = ft < 0.7 ? 1 : (1 - ft) / 0.3
                let spin: CGFloat = abs(fcos(ft * f.2 + CGFloat(i)))
                drawGoldCoin(&ctx, CGPoint(x: x, y: y), coinR * 0.45, spin, Double(a))
                if i % 2 == 0 {
                    ctx.fill(sparklePath(CGPoint(x: x, y: y - coinR * 0.6), coinR * 0.3 * a), with: .color(.white.opacity(Double(a))))
                }
            }
        }
        // 4) 반짝이 가루
        for (i, q) in dust.enumerated() {
            let tw: CGFloat = 0.5 + 0.5 * fsin(t * 40 + CGFloat(i))
            let a: CGFloat = (1 - t) * tw
            let pos = CGPoint(x: at.x + (q.a - 0.5) * 180 * t, y: at.y - (40 + q.s * 160) * t)
            if i % 3 == 0 {
                ctx.fill(sparklePath(pos, (4 + q.s * 5) * a), with: .color(Color(hex: 0xFFE680).opacity(Double(a))))
            } else {
                ctx.fill(circle(pos, 1.5 + q.s * 2), with: .color(.white.opacity(Double(a))))
            }
        }
        // 5) 큰 금화 + 둘레 반짝이
        if t < 0.9 {
            let a: CGFloat = t < 0.8 ? 1 : (0.9 - t) / 0.1
            let spin: CGFloat = abs(fcos(t * 16))
            let grow: CGFloat = t < 0.1 ? 0.4 + t / 0.1 * 0.8 : 1.2 - (t - 0.1) * 0.25
            drawGoldCoin(&ctx, head, coinR * grow, spin, Double(a))
            for k in 0..<4 {
                let ang: CGFloat = t * 9 + CGFloat(k) * .pi / 2
                let sz: CGFloat = coinR * 0.38 * a * (0.6 + 0.4 * fsin(t * 30 + CGFloat(k)))
                ctx.fill(sparklePath(polar(head, ang, coinR * 1.8), sz), with: .color(.white.opacity(Double(a))))
            }
        }
    }

    private func label(_ t: CGFloat) -> some View {
        let tt: CGFloat = clamp01((t - 0.08) / 0.92)
        let scale: CGFloat = tt < 0.12 ? 0.3 + tt / 0.12 * 1.1 : 1.4 - (tt - 0.12) * 0.35
        let alpha: Double = tt < 0.7 ? 1 : Double(clamp01((1 - tt) / 0.3))
        let y: CGFloat = Self.headY(pop.at, t) - 46 - tt * 24
        return Text("💰 +\(pop.amount)")
            .font(.system(size: 28, weight: .black))
            .foregroundStyle(LinearGradient(colors: [Color(hex: 0xFFFBE0), Color(hex: 0xFFD43B), Color(hex: 0xFF9F1C)], startPoint: .top, endPoint: .bottom))
            .shadow(color: Color(hex: 0x9A4A00), radius: 5, y: 3)
            .scaleEffect(scale)
            .rotationEffect(.degrees(Double(-6 + 6 * tt)))
            .opacity(alpha)
            .position(x: pop.at.x, y: y)
    }

    var body: some View {
        TimelineView(.animation) { tl in
            let t = clamp01(CGFloat(tl.date.timeIntervalSince(pop.start) / CoinPop.sec))
            ZStack(alignment: .topLeading) {
                Canvas { ctx, _ in Self.draw(&ctx, pop.at, t) }
                label(t)
            }
        }
        .allowsHitTesting(false)
    }
}


// ======================= 💖 부활 =======================

/// 부활 효과 하나 (좌표는 게임 화면 기준)
struct ReviveBurst: Identifiable, Equatable {
    let id = UUID()
    let at: CGPoint
    /// 🐈‍⬛ 물약 대신 아홉목숨냥 목숨으로 부활 · 쓰고 남은 목숨 (모르면 -1)
    var nine = false
    var nineLeft = -1
    let start = Date()
    static let sec = 1.8
    /// 물약이 떨어져 깨지기까지 (이때 살아난 방울이 보임)
    static let dropSec = 0.54
}

/// 💖 부활물약: 빛기둥이 내려오고, 물약이 떨어져 톡 깨지며 분홍 폭발 · 천사 고리 · 하트가 솟아오르고 "💖 부활!"
struct ReviveFx: View {
    let burst: ReviveBurst

    private static let pink = Color(hex: 0xFF5C8A)
    private static let theme = FxTheme(colors: [pink, Color(hex: 0xFFB3D1), .white, UiColor.gold], shapes: [.heart, .star], emoji: "💖")
    private static let parts = fxParts(28, seed: 91)
    private static let hearts = fxParts(14, seed: 101)

    private static func draw(_ ctx: inout GraphicsContext, _ size: CGSize, _ at: CGPoint, _ t: CGFloat) {
        let dropT: CGFloat = clamp01(t / 0.3)
        let after: CGFloat = clamp01((t - 0.3) / 0.7)
        // 빛기둥 (아래 끝은 방울 안에서 부드럽게 사라짐)
        let beamA: CGFloat = t < 0.15 ? t / 0.15 : 1 - clamp01((t - 0.5) / 0.5)
        let beamW: CGFloat = 90 * (0.6 + 0.4 * fsin(t * 14))
        let beamEnd: CGFloat = at.y + 30
        let outer = Gradient(stops: [
            .init(color: .clear, location: 0),
            .init(color: Color(hex: 0xFFE3EF).opacity(Double(0.7 * beamA)), location: 0.55),
            .init(color: .white.opacity(Double(0.85 * beamA)), location: 0.85),
            .init(color: .clear, location: 1),
        ])
        ctx.fill(Path(CGRect(x: at.x - beamW / 2, y: 0, width: beamW, height: beamEnd)),
                 with: .linearGradient(outer, startPoint: CGPoint(x: at.x, y: 0), endPoint: CGPoint(x: at.x, y: beamEnd)))
        let core = Gradient(stops: [
            .init(color: .clear, location: 0),
            .init(color: .white.opacity(Double(0.95 * beamA)), location: 0.85),
            .init(color: .clear, location: 1),
        ])
        ctx.fill(Path(CGRect(x: at.x - beamW * 0.15, y: 0, width: beamW * 0.3, height: beamEnd)),
                 with: .linearGradient(core, startPoint: CGPoint(x: at.x, y: 0), endPoint: CGPoint(x: at.x, y: beamEnd)))
        let pool = Gradient(colors: [.white.opacity(Double(0.8 * beamA)), Color(hex: 0xFFB3D1).opacity(Double(0.4 * beamA)), .clear])
        ctx.fill(circle(at, 80), with: .radialGradient(pool, center: at, startRadius: 0, endRadius: 80))
        // 깨질 때 분홍 폭발
        if after > 0 && after < 1 { drawBurst(&ctx, at, 95, after, theme, parts, rays: 16) }
        // 천사 고리
        if after > 0 {
            let ringA: CGFloat = after < 0.2 ? after / 0.2 : 1 - clamp01((after - 0.6) / 0.4)
            let rc = CGPoint(x: at.x, y: at.y - 78 - 8 * fsin(after * 10))
            let ring = Path(ellipseIn: CGRect(x: rc.x - 40, y: rc.y - 10, width: 80, height: 20))
            ctx.stroke(ring, with: .color(UiColor.gold.opacity(Double(0.95 * ringA))), lineWidth: 6)
            ctx.stroke(ring, with: .color(.white.opacity(Double(0.8 * ringA))), lineWidth: 2)
            for k in 0..<5 {
                let ang: CGFloat = after * 8 + CGFloat(k) * tau / 5
                let pos = CGPoint(x: rc.x + fcos(ang) * 40, y: rc.y + fsin(ang) * 10)
                ctx.fill(sparklePath(pos, 6 * ringA), with: .color(.white.opacity(Double(ringA))))
            }
        }
        // 솟아오르는 하트
        for (i, q) in hearts.enumerated() {
            let ht: CGFloat = clamp01((after - q.a * 0.3) / 0.7)
            if ht <= 0 || ht >= 1 { continue }
            let x: CGFloat = at.x + (q.s - 0.5) * 150 + fsin(ht * 9 + CGFloat(i)) * 14
            let y: CGFloat = at.y - ht * (120 + q.s * 90)
            let a: CGFloat = ht < 0.7 ? 1 : (1 - ht) / 0.3
            let color = i % 3 == 0 ? Color(hex: 0xFFB3D1) : pink
            drawFx(&ctx, .heart, CGPoint(x: x, y: y), 7 + q.s * 7, color.opacity(Double(a)), rot: q.spin * 20)
        }
        // 떨어지는 물약 병
        if t < 0.32 {
            let c = CGPoint(x: at.x, y: at.y - 170 * (1 - dropT * dropT))
            let br: CGFloat = 16
            let glow = Gradient(colors: [Color(hex: 0xFFD6E6), .clear])
            ctx.fill(circle(c, br * 2.4), with: .radialGradient(glow, center: c, startRadius: 0, endRadius: br * 2.4))
            let body = Gradient(colors: [Color(hex: 0xFF9EC0), pink])
            let hl = CGPoint(x: c.x - br * 0.3, y: c.y - br * 0.3)
            ctx.fill(circle(c, br), with: .radialGradient(body, center: hl, startRadius: 0, endRadius: br * 1.3))
            ctx.fill(Path(CGRect(x: c.x - br * 0.35, y: c.y - br * 1.55, width: br * 0.7, height: br * 0.7)), with: .color(Color(hex: 0xFFD6E6)))
            ctx.fill(Path(CGRect(x: c.x - br * 0.42, y: c.y - br * 1.85, width: br * 0.84, height: br * 0.4)), with: .color(Color(hex: 0xB07A4F)))
            drawFx(&ctx, .heart, CGPoint(x: c.x, y: c.y + br * 0.1), br * 0.45, .white.opacity(0.9))
            ctx.fill(sparklePath(CGPoint(x: c.x + br * 0.9, y: c.y - br * 0.9), br * 0.5), with: .color(.white))
        }
    }

    private func label(_ t: CGFloat) -> some View {
        let after: CGFloat = clamp01((t - 0.3) / 0.7)
        let scale: CGFloat = after < 0.12 ? 0.3 + after / 0.12 * 1.1 : 1.4 - (after - 0.12) * 0.4
        let alpha: Double = after <= 0 ? 0 : (after < 0.75 ? 1 : Double(clamp01((1 - after) / 0.25)))
        return Text("💖 " + tr("부활!", "Revived!", zh: "复活！", hi: "फिर से ज़िंदा!", es: "¡Revive!", fr: "Ressuscité !", ar: "عادت للحياة!", de: "Wiederbelebt!", pt: "Reviveu!", ru: "Ожил!", ja: "復活！", th: "ฟื้นแล้ว!", vi: "Đã hồi sinh!", id: "Hidup lagi!", tw: "復活！"))
            .font(.system(size: 26, weight: .black))
            .foregroundStyle(LinearGradient(colors: [Color(hex: 0xFF7AA8), Color(hex: 0xE0115F)], startPoint: .top, endPoint: .bottom))
            .shadow(color: .white, radius: 6)
            .scaleEffect(scale)
            .opacity(alpha)
            .position(x: burst.at.x, y: burst.at.y - 60 - after * 30)
    }

    var body: some View {
        TimelineView(.animation) { tl in
            let t = clamp01(CGFloat(tl.date.timeIntervalSince(burst.start) / ReviveBurst.sec))
            ZStack(alignment: .topLeading) {
                Canvas { ctx, size in Self.draw(&ctx, size, burst.at, t) }
                label(t)
            }
        }
        .allowsHitTesting(false)
    }
}


// ======================= 🐈‍⬛ 아홉목숨냥 목숨 부활 =======================

/// 🐈‍⬛ 아홉목숨냥 목숨 부활 (부활물약 대신 목숨을 씀):
/// 방울 위에 목숨 불꽃 9개가 아치로 켜지고(이미 쓴 목숨은 꺼진 재), 불꽃 하나가 방울로 뛰어들어 펑!
/// → 고양이 혼이 솟아오르고, 가운데 카드에 "🔥 목숨으로 부활!" · "고양이 목숨 3/9 → 2/9" · "💖 부활물약은 그대로!"
struct NineLifeFx: View {
    let burst: ReviveBurst
    static let sec = 2.6

    private static let orange = Color(hex: 0xFF8A3D)
    private static let violet = Color(hex: 0x9B6BFF)
    private static let theme = FxTheme(colors: [orange, violet, Color(hex: 0xFFC97A), .white, Color(hex: 0xFF5C8A)], shapes: [.flame, .star, .heart], emoji: "🔥")
    private static let parts = fxParts(30, seed: 909)
    private static let wisps = fxParts(14, seed: 919)

    private var lives: Int { Shop.nineLives }
    private var left: Int? { (0..<lives).contains(burst.nineLeft) ? burst.nineLeft : nil }
    private var before: Int? { left.map { $0 + 1 } }

    private static func slot(_ at: CGPoint, _ i: Int, _ lives: Int) -> CGPoint {
        let ang: CGFloat = .pi * (1.1 + 0.8 * CGFloat(i) / CGFloat(lives - 1))
        return CGPoint(x: at.x + fcos(ang) * 88, y: at.y + fsin(ang) * 88 * 0.7 - 38)
    }

    private static func catHead(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ alpha: CGFloat) {
        if alpha <= 0.01 { return }
        var p = Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r * 0.85, width: r * 2, height: r * 1.7))
        p.move(to: CGPoint(x: c.x - r * 0.95, y: c.y - r * 0.25)); p.addLine(to: CGPoint(x: c.x - r * 0.8, y: c.y - r * 1.35)); p.addLine(to: CGPoint(x: c.x - r * 0.2, y: c.y - r * 0.75)); p.closeSubpath()
        p.move(to: CGPoint(x: c.x + r * 0.95, y: c.y - r * 0.25)); p.addLine(to: CGPoint(x: c.x + r * 0.8, y: c.y - r * 1.35)); p.addLine(to: CGPoint(x: c.x + r * 0.2, y: c.y - r * 0.75)); p.closeSubpath()
        let g = Gradient(colors: [Color(hex: 0xE9DDFF).opacity(Double(alpha)), violet.opacity(Double(alpha))])
        ctx.fill(p, with: .linearGradient(g, startPoint: CGPoint(x: c.x, y: c.y - r), endPoint: CGPoint(x: c.x, y: c.y + r)))
        for dx in [-0.35, 0.35] as [CGFloat] {
            var e = Path()
            e.addArc(center: CGPoint(x: c.x + dx * r, y: c.y + r * 0.05), radius: r * 0.2, startAngle: .degrees(200), endAngle: .degrees(340), clockwise: false)
            ctx.stroke(e, with: .color(.white.opacity(Double(alpha))), style: StrokeStyle(lineWidth: r * 0.09, lineCap: .round))
        }
    }

    private static func draw(_ ctx: inout GraphicsContext, _ at: CGPoint, _ t: CGFloat, used: Int, lit: Int, lives: Int) {
        let hit: CGFloat = CGFloat(ReviveBurst.dropSec / sec)
        let intro: CGFloat = clamp01(t / 0.07)
        let dive: CGFloat = clamp01((t - 0.08) / (hit - 0.08))
        let after: CGFloat = clamp01((t - hit) / (1 - hit))
        let outA: CGFloat = t < 0.82 ? 1 : clamp01((1 - t) / 0.18)
        let a: CGFloat = intro * outA
        // 보랏빛 기운
        let aura = Gradient(colors: [violet.opacity(Double(0.45 * a)), orange.opacity(Double(0.18 * a)), .clear])
        ctx.fill(circle(at, 120), with: .radialGradient(aura, center: at, startRadius: 0, endRadius: 120))
        // 목숨 불꽃 아치
        for i in 0..<lives {
            let c = slot(at, i, lives)
            ctx.fill(circle(CGPoint(x: c.x, y: c.y + 11), 5), with: .color(Color(hex: 0x3A2E5C).opacity(Double(0.4 * a))))
            if i == used {
                if dive <= 0 {
                    let pulse: CGFloat = 1 + 0.15 * fsin(t * 90)
                    let g = Gradient(colors: [Color(hex: 0xFFE08A).opacity(Double(0.8 * a)), .clear])
                    ctx.fill(circle(c, 22), with: .radialGradient(g, center: c, startRadius: 0, endRadius: 22))
                    drawFx(&ctx, .flame, c, 14 * pulse, orange.opacity(Double(a)))
                } else {
                    let sm = after
                    ctx.fill(circle(CGPoint(x: c.x, y: c.y - sm * 26), 5 + sm * 14), with: .color(Color(hex: 0x8C8497).opacity(Double(0.5 * (1 - sm) * a))))
                    ctx.fill(circle(CGPoint(x: c.x + 6, y: c.y - 10 - sm * 36), 4 + sm * 10), with: .color(Color(hex: 0xB9B2C4).opacity(Double(0.35 * (1 - sm) * a))))
                    drawFx(&ctx, .flame, c, 5, Color(hex: 0x6E667A).opacity(Double(0.6 * a)))
                }
            } else if i < lit {
                let flick: CGFloat = 1 + 0.1 * fsin(t * 60 + CGFloat(i) * 1.7)
                let g = Gradient(colors: [Color(hex: 0xFFC97A).opacity(Double(0.55 * a)), .clear])
                ctx.fill(circle(c, 16), with: .radialGradient(g, center: c, startRadius: 0, endRadius: 16))
                drawFx(&ctx, .flame, c, 12 * flick, (i % 2 == 0 ? orange : Color(hex: 0xFF6FA8)).opacity(Double(a)))
            } else {
                // 이미 쓴 목숨: 꺼진 재
                drawFx(&ctx, .flame, c, 5, Color(hex: 0x6E667A).opacity(Double(0.5 * a)))
            }
        }
        // 뛰어드는 불꽃 (꼬리를 끌며)
        if dive > 0 && dive < 1 {
            let from = slot(at, used, lives)
            let ctrl = CGPoint(x: (from.x + at.x) / 2, y: from.y - 60)
            func bez(_ u: CGFloat) -> CGPoint {
                let a1: CGFloat = (1 - u) * (1 - u), b1: CGFloat = 2 * u * (1 - u), c1: CGFloat = u * u
                return CGPoint(x: from.x * a1 + ctrl.x * b1 + at.x * c1, y: from.y * a1 + ctrl.y * b1 + at.y * c1)
            }
            let e: CGFloat = dive * dive
            for k in stride(from: 6, through: 1, by: -1) {
                let u: CGFloat = max(0, e - CGFloat(k) * 0.06)
                drawFx(&ctx, .flame, bez(u), 12 - CGFloat(k), orange.opacity(Double(0.12 * CGFloat(7 - k))))
            }
            let c = bez(e)
            let g = Gradient(colors: [Color(hex: 0xFFE08A).opacity(0.9), .clear])
            ctx.fill(circle(c, 30), with: .radialGradient(g, center: c, startRadius: 0, endRadius: 30))
            drawFx(&ctx, .flame, c, 12 + 8 * e, orange)
        }
        // 펑! 불꽃 폭발
        if after > 0 && after < 0.6 { drawBurst(&ctx, at, 105, after / 0.6, theme, parts, rays: 18) }
        // 고양이 혼
        if after > 0 {
            let ha: CGFloat = clamp01(after < 0.12 ? after / 0.12 : 1 - (after - 0.12) / 0.55) * 0.75
            catHead(&ctx, CGPoint(x: at.x, y: at.y - after * 70), 26 + after * 10, ha)
        }
        // 둥실 솟는 작은 불꽃
        for (i, q) in wisps.enumerated() {
            let ht: CGFloat = clamp01((after - q.a * 0.35) / 0.6)
            if ht <= 0 || ht >= 1 { continue }
            let x: CGFloat = at.x + (q.s - 0.5) * 140 + fsin(ht * 8 + CGFloat(i)) * 12
            let y: CGFloat = at.y - ht * (100 + q.s * 80)
            let al: CGFloat = ht < 0.7 ? 1 : (1 - ht) / 0.3
            drawFx(&ctx, .flame, CGPoint(x: x, y: y), 5 + q.s * 5, (i % 3 == 0 ? violet : orange).opacity(Double(al)))
        }
    }

    private func card(_ t: CGFloat) -> some View {
        let hit: CGFloat = CGFloat(ReviveBurst.dropSec / Self.sec)
        let after: CGFloat = clamp01((t - hit) / (1 - hit))
        let outA: Double = t < 0.82 ? 1 : Double(clamp01((1 - t) / 0.18))
        let pop: CGFloat = after < 0.1 ? 0.4 + after / 0.1 * 0.75 : max(1, 1.15 - (after - 0.1) * 1.5)
        let cross: CGFloat = clamp01((after - 0.18) / 0.1)
        let newIn: CGFloat = clamp01((after - 0.24) / 0.1)
        let newScale: CGFloat = newIn < 1 ? 0.3 + newIn * 1.1 : min(1.4, max(1, 1.4 - (after - 0.34) * 2))
        let titleGrad = LinearGradient(colors: [Color(hex: 0xFF9A3D), Color(hex: 0xE8433A), Color(hex: 0xC2185B)], startPoint: .top, endPoint: .bottom)
        let flameGrad = LinearGradient(colors: [Color(hex: 0xFFE08A), Self.orange, Color(hex: 0xE0115F)], startPoint: .top, endPoint: .bottom)
        return VStack(spacing: 6) {
            Text("🔥 " + NewCatText.nineFxTitle)
                .font(.system(size: 24, weight: .black)).foregroundStyle(titleGrad).lineLimit(1).fixedSize()
            if let before, let left {
                HStack(spacing: 0) {
                    Text("🐾 " + NewCatText.nineFxLives + "  ").font(.system(size: 14, weight: .bold)).foregroundColor(Color(hex: 0xE9DDFF))
                    Text("\(before)/\(lives)").font(.system(size: 18, weight: .black))
                        .foregroundColor(.white.opacity(Double(1 - 0.55 * cross)))
                        .strikethrough(cross > 0.5, color: .white)
                    Text("  →  ").font(.system(size: 15, weight: .black)).foregroundColor(Self.orange.opacity(Double(cross)))
                    Text("\(left)/\(lives)").font(.system(size: 20, weight: .black)).foregroundStyle(flameGrad)
                        .scaleEffect(newScale).opacity(Double(newIn))
                }
                .lineLimit(1).fixedSize()
                .padding(.horizontal, 14).padding(.vertical, 5)
                .background(Capsule().fill(Color(hex: 0x2E2350)))
                .opacity(Double(clamp01((after - 0.06) / 0.08)))
            }
            Text(NewCatText.nineFxKept)
                .font(.system(size: 14, weight: .bold)).foregroundColor(Color(hex: 0xE0115F)).lineLimit(1).fixedSize()
                .opacity(Double(clamp01((after - 0.3) / 0.1)))
        }
        .padding(.horizontal, 18).padding(.vertical, 10)
        .frame(minWidth: 320)
        .background(RoundedRectangle(cornerRadius: 24).fill(Color.white.opacity(0.96)))
        .overlay(RoundedRectangle(cornerRadius: 24).stroke(LinearGradient(colors: [Self.orange, Self.violet, Self.orange], startPoint: .leading, endPoint: .trailing), lineWidth: 2))
        .scaleEffect(pop)
        .opacity(after > 0 ? outA : 0)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    var body: some View {
        TimelineView(.animation) { tl in
            let t = clamp01(CGFloat(tl.date.timeIntervalSince(burst.start) / Self.sec))
            let used = left ?? (lives - 1)
            let lit = before ?? lives
            ZStack(alignment: .topLeading) {
                Canvas { ctx, _ in Self.draw(&ctx, burst.at, t, used: used, lit: lit, lives: lives) }
                card(t)
            }
        }
        .allowsHitTesting(false)
    }
}


// ======================= 📦 상자냥 뽁뽁이 챙기기 =======================

/// 📦 상자냥이 막은 뽁뽁이를 챙긴 효과 하나: [at] 막은 방울 가운데, [radius] 방울 반지름, [wraps] 그대로인 보유 뽁뽁이 (모르면 -1)
struct BoxSaveBurst: Identifiable, Equatable {
    let id = UUID()
    let at: CGPoint
    let radius: CGFloat
    let wraps: Int
    let start = Date()
    static let sec = 2.4
}

/// 📦 상자냥: 뽁뽁이가 막은 뒤, 방울 아래에 상자가 나와 날개를 열고 뽁뽁이 한 장이 쏙 들어가 닫힘(통통)
/// → 가운데 카드에 "📦 상자에 쏙! 뽁뽁이 챙김" · "🫧 보유 뽁뽁이 -1(지워짐) → 3개 그대로" · "🍀 50% 확률 성공!"
struct BoxSaveFx: View {
    let burst: BoxSaveBurst

    private static let brown = Color(hex: 0xB0753A)
    private static let theme = FxTheme(colors: [Color(hex: 0xE2B77A), Color(hex: 0x8FD3FF), Color(hex: 0xFFE680), .white, Color(hex: 0xFFB3C6)], shapes: [.star, .heart, .paw], emoji: "📦")
    private static let parts = fxParts(20, seed: 515)

    private static func box(_ ctx: inout GraphicsContext, _ c: CGPoint, _ w: CGFloat, _ h: CGFloat, _ open: CGFloat, _ alpha: CGFloat) {
        if alpha <= 0.01 { return }
        let a = Double(alpha)
        let left = c.x - w / 2, top = c.y - h / 2
        ctx.fill(Path(ellipseIn: CGRect(x: left - w * 0.05, y: c.y + h / 2 - h * 0.08, width: w * 1.1, height: h * 0.22)), with: .color(.black.opacity(0.12 * a)))
        if open > 0.05 {
            ctx.fill(Path(CGRect(x: left + w * 0.04, y: top - h * 0.06, width: w * 0.92, height: h * 0.14)), with: .color(Color(hex: 0x8A5A2B).opacity(a)))
        }
        let flapH: CGFloat = open < 0.05 ? 3 : h * 0.42 * (1 - 0.98 * (1 - open))
        for sgn in [-1.0, 1.0] as [CGFloat] {
            var g = ctx
            let pivot = CGPoint(x: c.x + sgn * w / 2, y: top)
            g.translateBy(x: pivot.x, y: pivot.y)
            g.rotate(by: .degrees(Double(sgn * 130 * open)))
            g.translateBy(x: -pivot.x, y: -pivot.y)
            let x0: CGFloat = sgn < 0 ? left : c.x
            let rect = CGRect(x: x0, y: top, width: w / 2, height: flapH)
            g.fill(Path(rect), with: .color(Color(hex: 0xE7B57A).opacity(a)))
            g.stroke(Path(rect), with: .color(Color(hex: 0xA8713A).opacity(a)), lineWidth: 1)
        }
        let bodyRect = CGRect(x: left, y: top, width: w, height: h)
        ctx.fill(Path(roundedRect: bodyRect, cornerRadius: 3), with: .color(Color(hex: 0xD9A066).opacity(a)))
        ctx.stroke(Path(roundedRect: bodyRect, cornerRadius: 3), with: .color(Color(hex: 0xA8713A).opacity(a)), lineWidth: 1.5)
        ctx.fill(Path(CGRect(x: c.x - w * 0.09, y: top, width: w * 0.18, height: h * 0.5)), with: .color(Color(hex: 0xF2D3A0).opacity(a)))
        drawFx(&ctx, .paw, CGPoint(x: c.x + w * 0.27, y: c.y + h * 0.12), h * 0.16, Color(hex: 0xB07A4F).opacity(0.8 * a))
    }

    private static func sheet(_ ctx: inout GraphicsContext, _ c: CGPoint, _ s: CGFloat, _ rot: CGFloat) {
        if s <= 0.5 { return }
        var g = ctx
        g.translateBy(x: c.x, y: c.y)
        g.rotate(by: .degrees(Double(rot)))
        let rect = CGRect(x: -s, y: -s * 0.8, width: s * 2, height: s * 1.6)
        g.fill(Path(roundedRect: rect, cornerRadius: s * 0.3), with: .color(Color(hex: 0xBFE6FF).opacity(0.95)))
        g.stroke(Path(roundedRect: rect, cornerRadius: s * 0.3), with: .color(Color(hex: 0x6EC6FF)), lineWidth: s * 0.12)
        for ix in -1...1 {
            for iy in 0...1 {
                let d = CGPoint(x: CGFloat(ix) * s * 0.62, y: (CGFloat(iy) - 0.5) * s * 0.75)
                let dot = Path(ellipseIn: CGRect(x: d.x - s * 0.22, y: d.y - s * 0.22, width: s * 0.44, height: s * 0.44))
                g.fill(dot, with: .color(.white.opacity(0.95)))
                g.stroke(dot, with: .color(Color(hex: 0x6EC6FF).opacity(0.7)), lineWidth: s * 0.06)
            }
        }
    }

    private static func draw(_ ctx: inout GraphicsContext, _ b: BoxSaveBurst, _ t: CGFloat) {
        let outA: CGFloat = t < 0.82 ? 1 : clamp01((1 - t) / 0.18)
        let rise: CGFloat = clamp01(t / 0.15)
        let fly: CGFloat = clamp01((t - 0.15) / 0.27)
        let shut: CGFloat = clamp01((t - 0.42) / 0.08)
        let after: CGFloat = clamp01((t - 0.42) / 0.58)
        let r: CGFloat = b.radius > 0 ? b.radius : 60
        let boxW: CGFloat = 64, boxH: CGFloat = 44
        let bounce: CGFloat = shut > 0 ? fsin(after * 18) * max(0, 1 - after) * 6 : 0
        let boxC = CGPoint(x: b.at.x, y: b.at.y + r * 0.75 + (1 - rise * rise) * 40 - bounce)
        let glow = Gradient(colors: [Color(hex: 0xFFE6B8).opacity(Double(0.7 * rise * outA)), .clear])
        ctx.fill(circle(boxC, 90), with: .radialGradient(glow, center: boxC, startRadius: 0, endRadius: 90))
        let open: CGFloat = shut <= 0 ? rise : 1 - shut
        box(&ctx, boxC, boxW, boxH, open, rise * outA)
        if fly > 0 && fly < 1 {
            let from = CGPoint(x: b.at.x, y: b.at.y - r * 0.2)
            let ctrl = CGPoint(x: b.at.x + 30, y: b.at.y - r * 0.9)
            let to = CGPoint(x: boxC.x, y: boxC.y - boxH * 0.4)
            let e: CGFloat = fly * fly * (3 - 2 * fly)
            let a1: CGFloat = (1 - e) * (1 - e), b1: CGFloat = 2 * e * (1 - e), c1: CGFloat = e * e
            let pos = CGPoint(x: from.x * a1 + ctrl.x * b1 + to.x * c1, y: from.y * a1 + ctrl.y * b1 + to.y * c1)
            sheet(&ctx, pos, 20 - 10 * e, -20 + 380 * e)
        }
        if after > 0 && after < 0.55 {
            drawBurst(&ctx, CGPoint(x: boxC.x, y: boxC.y - boxH * 0.4), 70, after / 0.55, theme, parts, rays: 10)
        }
    }

    private func card(_ t: CGFloat) -> some View {
        let after: CGFloat = clamp01((t - 0.42) / 0.58)
        let outA: Double = t < 0.82 ? 1 : Double(clamp01((1 - t) / 0.18))
        let pop: CGFloat = after < 0.1 ? 0.4 + after / 0.1 * 0.75 : max(1, 1.15 - (after - 0.1) * 1.5)
        let cross: CGFloat = clamp01((after - 0.15) / 0.1)
        let keepIn: CGFloat = clamp01((after - 0.22) / 0.1)
        let keepScale: CGFloat = keepIn < 1 ? 0.3 + keepIn * 1.1 : min(1.4, max(1, 1.4 - (after - 0.32) * 2))
        return VStack(spacing: 6) {
            Text("📦 " + NewCatText.boxFxTitle)
                .font(.system(size: 23, weight: .black))
                .foregroundStyle(LinearGradient(colors: [Color(hex: 0xC98A3D), Color(hex: 0x8A5A2B)], startPoint: .top, endPoint: .bottom))
                .lineLimit(1).fixedSize()
            HStack(spacing: 0) {
                Text("🫧 " + NewCatText.boxFxWraps + "  ").font(.system(size: 14, weight: .bold)).foregroundColor(Color(hex: 0xD8F0FF))
                Text("-1").font(.system(size: 18, weight: .black))
                    .foregroundColor(Color(hex: 0xFF8A8A).opacity(Double(1 - 0.6 * cross)))
                    .strikethrough(cross > 0.5, color: Color(hex: 0xFF8A8A))
                Text("  →  ").font(.system(size: 15, weight: .black)).foregroundColor(Color(hex: 0xFFE07A).opacity(Double(cross)))
                Text(burst.wraps >= 0 ? NewCatText.boxFxSame(burst.wraps) : NewCatText.boxFxKept)
                    .font(.system(size: 18, weight: .black)).foregroundColor(Color(hex: 0xFFE07A))
                    .scaleEffect(keepScale).opacity(Double(keepIn))
            }
            .lineLimit(1).fixedSize()
            .padding(.horizontal, 14).padding(.vertical, 5)
            .background(Capsule().fill(Color(hex: 0x1F5E8C)))
            .opacity(Double(clamp01((after - 0.05) / 0.08)))
            Text(NewCatText.boxFxLuck(Shop.boxSavePct))
                .font(.system(size: 14, weight: .bold)).foregroundColor(Color(hex: 0x2E9E5B)).lineLimit(1).fixedSize()
                .opacity(Double(clamp01((after - 0.3) / 0.1)))
        }
        .padding(.horizontal, 18).padding(.vertical, 10)
        .frame(minWidth: 320)
        .background(RoundedRectangle(cornerRadius: 24).fill(Color(hex: 0xFFFBF2)))
        .overlay(RoundedRectangle(cornerRadius: 24).stroke(LinearGradient(colors: [Self.brown, Color(hex: 0x6EC6FF), Self.brown], startPoint: .leading, endPoint: .trailing), lineWidth: 2))
        .scaleEffect(pop)
        .opacity(after > 0 ? outA : 0)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    var body: some View {
        TimelineView(.animation) { tl in
            let t = clamp01(CGFloat(tl.date.timeIntervalSince(burst.start) / BoxSaveBurst.sec))
            ZStack(alignment: .topLeading) {
                Canvas { ctx, _ in Self.draw(&ctx, burst, t) }
                card(t)
            }
        }
        .allowsHitTesting(false)
    }
}


// ======================= 🫧 뽁뽁이 =======================

/// 뽁뽁이가 공격을 막은 효과 하나 (좌표는 게임 화면 기준). [from]: 공격이 날아온 자리
struct WrapBlock: Identifiable, Equatable {
    let id = UUID()
    let at: CGPoint
    let radius: CGFloat
    let from: CGPoint
    let start = Date()
    static let sec = 1.3
}

/// 🫧 뽁뽁이: 공격이 닿는 순간 방울을 뽁뽁이 막이 감싸고, 말랑하게 출렁이며
/// 공격을 왔던 쪽으로 튕겨 냄 → 막의 알갱이들이 톡톡 터지며 사라지고 "🫧 막았다!"
/// (안드로이드 ui/Fx.kt WrapBlockFx와 같은 모습)
struct WrapBlockFx: View {
    let block: WrapBlock

    private static let blue = Color(hex: 0x6EC6FF)
    private static let deep = Color(hex: 0x3B8FD9)
    private static let parts = fxParts(10, seed: 77)

    private static func baseR(_ w: WrapBlock) -> CGFloat { (w.radius > 0 ? w.radius : 44) * 1.22 }

    private static func dir(_ w: WrapBlock) -> (CGPoint, CGFloat) {
        let dx: CGFloat = w.from.x - w.at.x, dy: CGFloat = w.from.y - w.at.y
        let len: CGFloat = max(1, (dx * dx + dy * dy).squareRoot())
        return (CGPoint(x: dx / len, y: dy / len), len)
    }

    private static func draw(_ ctx: inout GraphicsContext, _ w: WrapBlock, _ t: CGFloat) {
        let base: CGFloat = baseR(w)
        let grow: CGFloat = t < 0.12 ? 0.55 + 0.6 * (t / 0.12) : 1.15 - 0.15 * clamp01((t - 0.12) / 0.2)
        let wobble: CGFloat = fsin(t * 38) * 0.09 * CGFloat(exp(Double(-t * 4.5)))
        let (d, len) = dir(w)
        let ang: CGFloat = CGFloat(atan2(Double(d.y), Double(d.x)))
        let fade: CGFloat = 1 - clamp01((t - 0.55) / 0.35)
        let r: CGFloat = base * grow
        let rx: CGFloat = r * (1 - wobble)
        let ry: CGFloat = r * (1 + wobble)

        if fade > 0 {
            // 공격 방향으로 돌린 좌표계 (가운데 = 0,0)
            var g = ctx
            g.translateBy(x: w.at.x, y: w.at.y)
            g.rotate(by: .radians(Double(ang)))
            let oval = Path(ellipseIn: CGRect(x: -rx, y: -ry, width: rx * 2, height: ry * 2))
            // 비닐 막
            let film = Gradient(colors: [.white.opacity(Double(0.05 * fade)), blue.opacity(Double(0.28 * fade)), .white.opacity(Double(0.55 * fade))])
            g.fill(oval, with: .radialGradient(film, center: .zero, startRadius: 0, endRadius: r))
            g.stroke(oval, with: .color(.white.opacity(Double(0.95 * fade))), lineWidth: 3.2)
            g.stroke(oval, with: .color(deep.opacity(Double(0.45 * fade))), lineWidth: 1.2)
            // 뽁뽁이 알갱이 (막 안쪽 격자, 가운데서 먼 것부터 톡톡 터짐)
            let cell: CGFloat = r * 0.36
            for row in -3...3 {
                for col in -3...3 {
                    let ox: CGFloat = (CGFloat(col) + (row % 2 == 0 ? 0 : 0.5)) * cell
                    let oy: CGFloat = CGFloat(row) * cell * 0.87
                    let nx: CGFloat = ox / rx, ny: CGFloat = oy / ry
                    let n2: CGFloat = nx * nx + ny * ny
                    if n2 >= 0.78 { continue }
                    let c = CGPoint(x: ox, y: oy)
                    let popAt: CGFloat = 0.5 + 0.3 * (1 - n2.squareRoot())
                    let pp: CGFloat = clamp01((t - popAt) / 0.08)
                    if pp < 1 {
                        let br: CGFloat = cell * 0.36 * (1 + pp * 0.5)
                        g.fill(circle(c, br), with: .color(.white.opacity(Double(0.55 * (1 - pp)))))
                        g.stroke(circle(c, br), with: .color(deep.opacity(Double(0.35 * (1 - pp)))), lineWidth: 1)
                        g.fill(circle(CGPoint(x: c.x - br * 0.3, y: c.y - br * 0.3), br * 0.3), with: .color(.white.opacity(Double(0.9 * (1 - pp)))))
                    } else if t < popAt + 0.16 {
                        // 톡! 작은 고리
                        let q: CGFloat = clamp01((t - popAt - 0.08) / 0.08)
                        g.stroke(circle(c, cell * 0.35 * (1 + q)), with: .color(.white.opacity(Double(0.8 * (1 - q)))), lineWidth: 1.5)
                    }
                }
            }
        }
        // 부딪힌 자리의 하얀 충격 고리
        let hit = CGPoint(x: w.at.x + d.x * base, y: w.at.y + d.y * base)
        if t < 0.35 {
            let q: CGFloat = t / 0.35
            ctx.stroke(circle(hit, 10 + 40 * q), with: .color(.white.opacity(Double(0.9 * (1 - q)))), lineWidth: 4 * (1 - q) + 0.5)
            for k in 0..<6 {
                let a: CGFloat = CGFloat(k) / 6 * tau + ang
                ctx.fill(sparklePath(polar(hit, a, 14 + 36 * q), 6 * (1 - q)), with: .color(.white.opacity(Double(1 - q))))
            }
        }
        // 튕겨 나가는 공격 방울: 왔던 쪽으로 포물선을 그리며 날아가 작아짐
        if t > 0.06 && t < 0.7 {
            let q: CGFloat = clamp01((t - 0.06) / 0.64)
            let dist: CGFloat = min(len * 0.55, 220) * (1 - (1 - q) * (1 - q))
            let perp = CGPoint(x: -d.y, y: d.x)
            let arc: CGFloat = fsin(q * .pi)
            let c = CGPoint(x: hit.x + d.x * dist + perp.x * arc * 46,
                            y: hit.y + d.y * dist + perp.y * arc * 46 - arc * 30)
            let br: CGFloat = 13 * (1 - q * 0.6)
            let a: CGFloat = 1 - q
            let glow = Gradient(colors: [.white.opacity(Double(a)), blue.opacity(Double(0.6 * a)), .clear])
            ctx.fill(circle(c, br * 2.2), with: .radialGradient(glow, center: c, startRadius: 0, endRadius: br * 2.2))
            ctx.stroke(circle(c, br), with: .color(.white.opacity(Double(a))), lineWidth: 2)
            for (i, pt) in parts.enumerated() {
                let fi = CGFloat(i)
                let back = CGPoint(x: c.x - d.x * fi * 7 + perp.x * (pt.s - 0.5) * 10,
                                   y: c.y - d.y * fi * 7 + perp.y * (pt.s - 0.5) * 10)
                ctx.fill(sparklePath(back, max(1, 4 - fi * 0.3) * a), with: .color(blue.opacity(Double(a * (1 - fi / 10)))))
            }
        }
    }

    private func label(_ t: CGFloat) -> some View {
        let k: CGFloat = clamp01((t - 0.08) / 0.92)
        let scale: CGFloat = k < 0.12 ? 0.3 + k / 0.12 * 1.1 : 1.4 - (k - 0.12) * 0.4
        let alpha: Double = t <= 0.08 ? 0 : (k < 0.75 ? 1 : Double(clamp01((1 - k) / 0.25)))
        return Text(WrapText.blockedPop)
            .font(.system(size: 24, weight: .black))
            .foregroundStyle(LinearGradient(colors: [Color(hex: 0x8FD8FF), Self.deep], startPoint: .top, endPoint: .bottom))
            .shadow(color: .white, radius: 6)
            .fixedSize()
            .scaleEffect(scale)
            .opacity(alpha)
            .position(x: block.at.x, y: block.at.y - Self.baseR(block) - 26 - k * 26)
    }

    var body: some View {
        TimelineView(.animation) { tl in
            let t = clamp01(CGFloat(tl.date.timeIntervalSince(block.start) / WrapBlock.sec))
            ZStack(alignment: .topLeading) {
                Canvas { ctx, _ in Self.draw(&ctx, block, t) }
                label(t)
            }
        }
        .allowsHitTesting(false)
    }
}


// ======================= 스킨별 승리 효과 · 타이머 테마 =======================

/// 타이머 테마: ❄️ 눈송이 햄스터 = 얼음 게이지 · ✨ 황금 햄스터 = 황금 게이지
struct TimerTheme {
    let icon: String
    let colors: [Color]
    let flake: FxShape

    static func of(_ skin: Animal?) -> TimerTheme? {
        switch skin {
        case .snowHamster: return TimerTheme(icon: "❄️", colors: [Color(hex: 0xBFE9FF), Color(hex: 0x5CC8FF), Color(hex: 0x3A8DFF)], flake: .snow)
        case .goldHamster: return TimerTheme(icon: "✨", colors: [Color(hex: 0xFFF4B0), Color(hex: 0xFFC21A), Color(hex: 0xFF9F1C)], flake: .coin)
        case .pinkCat: return TimerTheme(icon: "💗", colors: [Color(hex: 0xFFD6EC), Color(hex: 0xFF8FC4), Color(hex: 0xFF4FA0)], flake: .heart)
        case .santa: return TimerTheme(icon: "🎄", colors: [.white, Color(hex: 0xFF6B6B), Color(hex: 0xE5303F)], flake: .snow)
        case .newYear: return TimerTheme(icon: "🧧", colors: [Color(hex: 0xFFE680), Color(hex: 0xFF8A65), Color(hex: 0xE5303F)], flake: .coin)
        case .crown: return TimerTheme(icon: "👑", colors: [Color(hex: 0xFFF4B0), Color(hex: 0xFFC21A), Color(hex: 0xE5303F)], flake: .coin)
        case .space: return TimerTheme(icon: "🌌", colors: [Color(hex: 0xB3C7FF), Color(hex: 0x9B7BFF), Color(hex: 0x3B2A6B)], flake: .star)
        case .pirate: return TimerTheme(icon: "⚓", colors: [Color(hex: 0xB3E5FC), Color(hex: 0x29B6F6), Color(hex: 0x0277BD)], flake: .drop)
        case .strayCat: return TimerTheme(icon: "🪙", colors: [Color(hex: 0xFFE3EA), Color(hex: 0xFFB3C6), Color(hex: 0xE88AA0)], flake: .coin)
        case .ninjaCat: return TimerTheme(icon: "🥷", colors: [Color(hex: 0xD6F5E8), Color(hex: 0x6CC3A0), Color(hex: 0x3A3F4B)], flake: .leaf)
        case .spyCat: return TimerTheme(icon: "🕶️", colors: [Color(hex: 0xEDE6FF), Color(hex: 0xB79CFF), Color(hex: 0x4B3D7A)], flake: .moon)
        case .yarnCat: return TimerTheme(icon: "🧶", colors: [Color(hex: 0xFFE3F0), Color(hex: 0xFF9EC7), Color(hex: 0xE0609A)], flake: .heart)
        case .boxCat: return TimerTheme(icon: "📦", colors: [Color(hex: 0xFFF1D6), Color(hex: 0xE2B77A), Color(hex: 0xA8743A)], flake: .paw)
        case .nightCat: return TimerTheme(icon: "🌙", colors: [Color(hex: 0xE6E2FF), Color(hex: 0x9D8FE6), Color(hex: 0x4B3D8F)], flake: .moon)
        case .nineCat: return TimerTheme(icon: "🔥", colors: [Color(hex: 0xF1EAFF), Color(hex: 0xC9A8FF), Color(hex: 0x7A5BC9)], flake: .flame)
        case .blackCat: return TimerTheme(icon: "🌙", colors: [Color(hex: 0x9B8CFF), Color(hex: 0x6A4DE0), Color(hex: 0x3B2A6B)], flake: .star)
        default: return nil
        }
    }
}

/// 타이머 게이지 위로 흩날리는 눈송이 / 금화
struct TimerFlakes: View {
    let theme: TimerTheme
    let fraction: CGFloat
    let drift: Double

    var body: some View {
        Canvas { ctx, size in
            let d = CGFloat(drift)
            for i in 0..<7 {
                let fi = CGFloat(i)
                let x: CGFloat = size.width * fraction * ((fi + d) / 7)
                let y: CGFloat = size.height * (0.5 + 0.4 * fsin(d * tau + fi * 1.7))
                drawFx(&ctx, theme.flake, CGPoint(x: x, y: y), 4 + CGFloat(i % 3), theme.colors[1 + i % 2].opacity(0.9), rot: d * 360 + fi * 40)
            }
        }
        .allowsHitTesting(false)
    }
}

/// 승리 효과 겹(layer) 종류: 캐릭터마다 몇 개를 골라 씀
enum WinFx { case fireworks, storm, rainbow, night, paws, ink, sled, clouds, flames, crystal }

/// 캐릭터별 승리 효과 (테마 비는 모두 공통)
func winFx(_ side: Side, _ skin: Animal?) -> [WinFx] {
    switch skin ?? (SideLook.of(side) == .cat ? nil : .hamster) {
    case nil: return [.paws]                       // 🐾 고양이: 발자국이 콩콩
    case .hamster: return [.fireworks]             // 🌻 해바라기씨 폭죽
    case .pinkCat: return [.fireworks]             // 💗 하트 폭죽
    case .blackCat: return [.night]                // 🌙 밤하늘 + 별똥별
    case .snowHamster: return [.storm]             // ❄️ 눈보라
    case .goldHamster: return [.fireworks]         // ✨ 금가루 폭죽
    case .luckyCat: return [.fireworks, .paws]     // 💰 금화 폭죽 + 복 발자국
    case .octopus: return [.fireworks, .storm]     // 💧 물방울 폭죽 + 물보라
    case .penguin: return [.sled, .storm]          // 🐧 썰매가 쌩 + 눈
    case .panda: return [.fireworks]               // 💮 출석 도장 폭죽
    case .dragon: return [.flames, .fireworks]     // 🐉 불꽃이 활활
    case .rabbit: return [.fireworks]              // 🚩 깃발·별 폭죽
    case .unicorn: return [.rainbow, .fireworks]   // 🦄 무지개 + 별
    case .knight: return [.fireworks]              // 🛡️ 은빛 별 폭죽
    case .morph: return [.storm]                   // 🍃 나뭇잎 회오리
    case .treasure: return [.fireworks]            // 💎 보석 폭죽
    case .oracle: return [.crystal, .fireworks]    // 🔮 예언의 밤 별자리 + 별
    case .twin: return [.fireworks]                // 💞 하트 폭죽
    case .santa: return [.fireworks, .storm]       // 🎅 선물 폭죽 + 눈보라
    case .newYear: return [.fireworks]             // 🧧 복주머니 금화 폭죽
    case .crown: return [.fireworks, .rainbow]     // 👑 금빛 꽃가루 폭죽 + 왕실 무지개
    case .space: return [.night, .fireworks]       // 🌌 밤하늘 별똥별 + 은하 폭죽
    case .pirate: return [.fireworks, .storm]      // 🏴‍☠️ 금화 폭죽 + 파도 물방울
    case .traitorCat: return [.rainbow, .paws]     // 🐱 무지개 + 고양이 발자국 (햄스터 편!)
    case .strayCat: return [.fireworks, .paws]     // 🍼 동전 폭죽 + 길냥이 발자국
    case .ninjaCat: return [.storm, .paws]         // 🥷 수리검 회오리 + 닌자 발자국
    case .spyCat: return [.night, .fireworks]      // 🕶️ 밤 골목 + 불꽃놀이
    case .yarnCat: return [.rainbow, .paws]        // 🧶 알록달록 털실 무지개 + 발자국
    case .boxCat: return [.fireworks, .paws]       // 📦 상자에서 폭죽 + 발자국
    case .nightCat: return [.night]                // 🌙 달과 별이 쏟아짐
    case .nineCat: return [.flames, .rainbow]      // 🔥 목숨 불꽃 + 무지개
    case .sheep: return [.clouds]                  // ☁️ 구름이 둥실
    case .dog: return [.paws]                      // 🦴 발자국
    case .giraffe: return [.storm]                 // 🍃 잎사귀 회오리
    }
}

/// 💧 물보라 [q]: 0 → 1. 물결 고리 두 겹 + 왕관처럼 솟았다 떨어지는 물방울 + 하얀 물보라
func drawWaterSplash(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ q: CGFloat) {
    guard q > 0, q < 1 else { return }
    let water = Color(hex: 0x4FC3F7)
    let a = Double(1 - clamp01((q - 0.6) / 0.4))
    for k in 0...1 {
        let w = clamp01((q - CGFloat(k) * 0.15) / 0.75)
        guard w > 0 else { continue }
        let rr = r * (0.3 + w * 0.9)
        ctx.stroke(Path(ellipseIn: CGRect(x: c.x - rr, y: c.y - rr * 0.45, width: rr * 2, height: rr * 0.9)),
                   with: .color(water.opacity(Double(0.75 * (1 - w)))), lineWidth: 5 - CGFloat(k) * 2)
    }
    for i in 0..<14 {
        let fi = CGFloat(i)
        let ang = -CGFloat.pi * (0.08 + 0.84 * fi / 13) + fsin(fi * 2.3) * 0.12
        let sp = 0.7 + CGFloat((i * 37) % 10) / 10 * 0.6
        let x = c.x + fcos(ang) * r * 1.6 * sp * q
        let y = c.y + fsin(ang) * r * 2.1 * sp * q + q * q * r * 1.7
        let sz = (3.5 + CGFloat(i % 3) * 1.8) * (1 - q * 0.4)
        let col = i % 4 == 0 ? Color(hex: 0xB3E5FC) : water
        ctx.fill(Path(ellipseIn: CGRect(x: x - sz, y: y - sz, width: sz * 2, height: sz * 2)), with: .color(col.opacity(0.9 * a)))
        let hs = sz * 0.35
        ctx.fill(Path(ellipseIn: CGRect(x: x - sz * 0.3 - hs, y: y - sz * 0.3 - hs, width: hs * 2, height: hs * 2)), with: .color(.white.opacity(0.75 * a)))
    }
    if q < 0.45 {
        let m = q / 0.45
        for i in 0..<6 {
            let an = CGFloat(i) * tau / 6 + 0.4
            let pr = r * 0.16 * (0.6 + m)
            let p = CGPoint(x: c.x + fcos(an) * r * 0.35 * m, y: c.y + fsin(an) * r * 0.25 * m - r * 0.2 * m)
            ctx.fill(Path(ellipseIn: CGRect(x: p.x - pr, y: p.y - pr, width: pr * 2, height: pr * 2)), with: .color(.white.opacity(Double(0.7 * (1 - m)))))
        }
    }
}

/// 🐧 썰매: 빨간 판 + 휘어진 날
func drawSled(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat) {
    var runner = Path()
    runner.move(to: CGPoint(x: c.x - r * 1.1, y: c.y + r * 0.62))
    runner.addLine(to: CGPoint(x: c.x + r * 0.9, y: c.y + r * 0.62))
    runner.addQuadCurve(to: CGPoint(x: c.x + r * 1.25, y: c.y + r * 0.2), control: CGPoint(x: c.x + r * 1.35, y: c.y + r * 0.62))
    let steel = Color(hex: 0x8A9BB5)
    ctx.stroke(runner, with: .color(steel), style: StrokeStyle(lineWidth: r * 0.12, lineCap: .round))
    for dx: CGFloat in [-0.6, 0.5] {
        var leg = Path()
        leg.move(to: CGPoint(x: c.x + dx * r, y: c.y + r * 0.62))
        leg.addLine(to: CGPoint(x: c.x + dx * r, y: c.y + r * 0.35))
        ctx.stroke(leg, with: .color(steel), lineWidth: r * 0.1)
    }
    ctx.fill(Path(roundedRect: CGRect(x: c.x - r * 1.05, y: c.y + r * 0.15, width: r * 2.1, height: r * 0.28), cornerRadius: r * 0.1), with: .color(Color(hex: 0xE5303F)))
    ctx.fill(Path(roundedRect: CGRect(x: c.x - r * 0.95, y: c.y + r * 0.18, width: r * 1.9, height: r * 0.07), cornerRadius: r * 0.05), with: .color(.white.opacity(0.4)))
}

/// 이겼을 때 내 캐릭터 테마로 쏟아지는 비 + 캐릭터별 효과 (폭죽 · 눈보라 · 무지개 · 별똥별 · 발자국 · 먹물 · 썰매 · 구름 · 불꽃). 모습만
struct WinRain: View {
    let side: Side
    let skin: Animal?

    private static let drops = fxParts(46, seed: 111)
    private static let fireParts = fxParts(26, seed: 121)
    private static let flakes = fxParts(34, seed: 131)

    private static func night(_ ctx: inout GraphicsContext, _ w: CGFloat, _ h: CGFloat, _ fall: CGFloat) {
        ctx.fill(Path(CGRect(x: 0, y: 0, width: w, height: h * 0.7)),
                 with: .linearGradient(Gradient(colors: [Color(hex: 0x1B1240, alpha: 0.8), Color(hex: 0x3B2A6B, alpha: 0.33), .clear]),
                                       startPoint: .zero, endPoint: CGPoint(x: 0, y: h * 0.7)))
        for i in 0..<3 {
            let tt: CGFloat = (fall * 1.6 + CGFloat(i) / 3).truncatingRemainder(dividingBy: 1)
            let start = CGPoint(x: w * (0.95 - CGFloat(i) * 0.25), y: h * (0.05 + CGFloat(i) * 0.08))
            let head = CGPoint(x: start.x - w * 0.6 * tt, y: start.y + h * 0.35 * tt)
            let tail = CGPoint(x: head.x + w * 0.18, y: head.y - h * 0.1)
            var line = Path()
            line.move(to: tail)
            line.addLine(to: head)
            ctx.stroke(line, with: .linearGradient(Gradient(colors: [.clear, Color(hex: 0xFFE680).opacity(Double(1 - tt))]), startPoint: tail, endPoint: head),
                       style: StrokeStyle(lineWidth: 4 * (1 - tt), lineCap: .round))
            ctx.fill(sparklePath(head, 10 * (1 - tt * 0.5)), with: .color(.white.opacity(Double(1 - tt))))
        }
        drawFx(&ctx, .moon, CGPoint(x: w * 0.82, y: h * 0.12), 30, Color(hex: 0xFFE680))
    }

    /// 🔮 예언의 밤 별자리 (화면 비율 좌표, 차례로 이어짐)
    private static let oracleStars: [(CGFloat, CGFloat)] = [(0.1, 0.3), (0.22, 0.2), (0.35, 0.27), (0.47, 0.17), (0.58, 0.29), (0.66, 0.21), (0.74, 0.33)]

    // 🔮 예언의 밤: 보랏빛 하늘 + 살랑이는 초승달 + 별이 하나씩 켜지며 이어지는 별자리
    private static func crystal(_ ctx: inout GraphicsContext, _ w: CGFloat, _ h: CGFloat, _ fall: CGFloat) {
        ctx.fill(Path(CGRect(x: 0, y: 0, width: w, height: h * 0.65)),
                 with: .linearGradient(Gradient(colors: [Color(hex: 0x7C6CF2, alpha: 0.6), Color(hex: 0xB39DFF, alpha: 0.27), .clear]),
                                       startPoint: .zero, endPoint: CGPoint(x: 0, y: h * 0.65)))
        drawFx(&ctx, .moon, CGPoint(x: w * 0.82, y: h * 0.1 + fsin(fall * tau) * 6), 28, Color(hex: 0xFFE680))
        let pts = oracleStars.map { CGPoint(x: w * $0.0, y: h * $0.1) }
        let prog = fall * 1.4 * CGFloat(pts.count - 1)
        for i in 0..<(pts.count - 1) {
            let seg = min(1, max(0, prog - CGFloat(i)))
            guard seg > 0 else { continue }
            var l = Path()
            l.move(to: pts[i])
            l.addLine(to: CGPoint(x: pts[i].x + (pts[i + 1].x - pts[i].x) * seg, y: pts[i].y + (pts[i + 1].y - pts[i].y) * seg))
            ctx.stroke(l, with: .color(Color(hex: 0xEDE4FF).opacity(0.8)), style: StrokeStyle(lineWidth: 2, lineCap: .round))
        }
        for (i, pt) in pts.enumerated() where prog >= CGFloat(i) - 0.01 {
            ctx.fill(sparklePath(pt, 9 * (0.75 + 0.25 * fsin(fall * 3 * tau + CGFloat(i)))), with: .color(.white))
            ctx.fill(Path(ellipseIn: CGRect(x: pt.x - 2.5, y: pt.y - 2.5, width: 5, height: 5)), with: .color(Color(hex: 0xFFE680)))
        }
        for q in drops.prefix(18) {
            let tw = max(0, fsin((fall * 3 + q.a) * tau))
            if tw > 0.05 {
                ctx.fill(sparklePath(CGPoint(x: w * CGFloat(q.k % 997) / 997, y: h * 0.55 * q.s), 5 * tw), with: .color(.white.opacity(0.9)))
            }
        }
    }

    private static func rainbow(_ ctx: inout GraphicsContext, _ w: CGFloat, _ h: CGFloat, _ fall: CGFloat) {
        let colors: [Color] = [Color(hex: 0xFF7EB3), Color(hex: 0xFFB86B), Color(hex: 0xFFE066), Color(hex: 0x7DDB9B), Color(hex: 0x7FC8FF), Color(hex: 0xB98CFF)]
        let grow: CGFloat = min(1, fall * 2)
        for (i, c) in colors.enumerated() {
            let r: CGFloat = w * (0.62 - CGFloat(i) * 0.045)
            var arc = Path()
            arc.addArc(center: CGPoint(x: w / 2, y: h * 0.42), radius: r, startAngle: .degrees(180), endAngle: .degrees(Double(180 + 180 * grow)), clockwise: false)
            ctx.stroke(arc, with: .color(c.opacity(0.55)), lineWidth: w * 0.04)
        }
    }

    private static func storm(_ ctx: inout GraphicsContext, _ w: CGFloat, _ h: CGFloat, _ fall: CGFloat, _ theme: FxTheme, _ skin: Animal?) {
        let icy = skin == .snowHamster || skin == .penguin || skin == .octopus
        let frost: Color = icy ? Color(hex: 0xDFF4FF) : theme.main.opacity(0.6)
        ctx.fill(Path(CGRect(x: 0, y: 0, width: w, height: h * 0.22)),
                 with: .linearGradient(Gradient(colors: [frost.opacity(0.7), .clear]), startPoint: .zero, endPoint: CGPoint(x: 0, y: h * 0.22)))
        ctx.fill(Path(CGRect(x: 0, y: h * 0.8, width: w, height: h * 0.2)),
                 with: .linearGradient(Gradient(colors: [.clear, frost.opacity(0.55)]), startPoint: CGPoint(x: 0, y: h * 0.8), endPoint: CGPoint(x: 0, y: h)))
        ctx.fill(Path(CGRect(x: 0, y: 0, width: w * 0.18, height: h)),
                 with: .linearGradient(Gradient(colors: [frost.opacity(0.45), .clear]), startPoint: .zero, endPoint: CGPoint(x: w * 0.18, y: 0)))
        ctx.fill(Path(CGRect(x: w * 0.82, y: 0, width: w * 0.18, height: h)),
                 with: .linearGradient(Gradient(colors: [.clear, frost.opacity(0.45)]), startPoint: CGPoint(x: w * 0.82, y: 0), endPoint: CGPoint(x: w, y: 0)))
        // 캐릭터마다 날리는 것: 💧 문어·🏴‍☠️ 해적 = 물방울, 🥷 닌자냥 = 수리검,
        // 🎭 변신·🦒 큰 시계 햄스터 = 나뭇잎, ❄️ 눈송이·🐧 펭귄·🎅 산타 = 눈송이
        let big: FxShape
        switch skin {
        case .octopus, .pirate: big = .drop
        case .ninjaCat: big = .shuriken
        case .morph, .giraffe: big = .leaf
        default: big = .snow
        }
        // 하얀 물방울·나뭇잎은 안 보여서 테마 색 중 흰색은 뺀다 (해적은 바다색만)
        let tint: [Color] = skin == .pirate ? [Color(hex: 0x29B6F6), Color(hex: 0xB3E5FC), Color(hex: 0x0277BD)]
            : { let c = theme.colors.filter { $0 != .white }; return c.isEmpty ? theme.colors : c }()
        for (i, q) in flakes.enumerated() {
            let fi = CGFloat(i)
            let tt: CGFloat = (fall * (0.8 + q.s * 0.5) + q.a).truncatingRemainder(dividingBy: 1)
            let x: CGFloat = -60 + tt * (w + 160) + fsin(tt * 9 + fi) * 40
            let y: CGFloat = (q.spin + 1) / 2 * h * 0.9 + tt * h * 0.35 - h * 0.1 + fcos(tt * 7 + fi) * 30
            let r: CGFloat = 10 + q.s * 14
            let color: Color = big == .snow ? (i % 3 == 0 ? Color(hex: 0x7FD3FF) : .white)
                : big == .shuriken ? (i % 3 == 0 ? Color(hex: 0x3A3F4B) : Color(hex: 0x7D8799))
                : tint[i % tint.count]
            // 수리검은 훨씬 빠르게 돈다
            let spin: CGFloat = big == .shuriken ? tt * 2160 : tt * 540
            drawFx(&ctx, big, CGPoint(x: x, y: y), r, color.opacity(0.95), rot: spin + fi * 20)
            if i % 4 == 0 {
                ctx.fill(sparklePath(CGPoint(x: x + r, y: y - r), r * 0.5 * (0.5 + 0.5 * fsin(fall * 40 + fi))), with: .color(.white))
            }
        }
    }

    private static func paws(_ ctx: inout GraphicsContext, _ w: CGFloat, _ h: CGFloat, _ fall: CGFloat, _ color: Color) {
        for row in 0..<2 {
            let y0: CGFloat = h * (0.2 + CGFloat(row) * 0.62)
            let step: CGFloat = (fall * 12 + CGFloat(row) * 6).truncatingRemainder(dividingBy: 12)
            for k in 0..<12 {
                let fk = CGFloat(k)
                if fk > step { continue }
                let a: CGFloat = clamp01(1 - (step - fk) / 12)
                let p = CGPoint(x: w * (0.04 + fk * 0.085), y: y0 + (k % 2 == 0 ? -14 : 14))
                drawFx(&ctx, .paw, p, 11, color.opacity(Double(0.8 * a)), rot: 90)
            }
        }
    }

    private static func ink(_ ctx: inout GraphicsContext, _ w: CGFloat, _ h: CGFloat, _ fall: CGFloat) {
        for i in 0..<7 {
            let q = drops[i * 5]
            let p: CGFloat = (fall * 1.5 + CGFloat(i) / 7).truncatingRemainder(dividingBy: 1)
            let c = CGPoint(x: w * (0.08 + q.a * 0.84), y: h * (0.08 + q.s * 0.84))
            let grow: CGFloat = p < 0.15 ? p / 0.15 : 1
            let a: CGFloat = p < 0.7 ? 0.85 : (1 - p) / 0.3 * 0.85
            drawFx(&ctx, .ink, c, (26 + q.s * 22) * grow, Color(hex: 0x2E1F4D).opacity(Double(a)), rot: q.spin * 90)
        }
    }

    private static func flames(_ ctx: inout GraphicsContext, _ w: CGFloat, _ h: CGFloat, _ fall: CGFloat) {
        for i in 0..<14 {
            let q = drops[i * 3]
            let fi = CGFloat(i)
            let p: CGFloat = (fall * 2.2 + q.a).truncatingRemainder(dividingBy: 1)
            let x: CGFloat = w * (fi + 0.5) / 14 + fsin(p * 12 + fi) * 10
            let y: CGFloat = h - p * h * 0.45
            let r: CGFloat = (16 + q.s * 18) * (1 - p * 0.6)
            let color: Color = i % 2 == 0 ? Color(hex: 0xFF6A2B) : Color(hex: 0xFFC21A)
            drawFx(&ctx, .flame, CGPoint(x: x, y: y), r, color.opacity(Double(1 - p)), rot: fsin(p * 8 + fi) * 12)
        }
    }

    private static func clouds(_ ctx: inout GraphicsContext, _ w: CGFloat, _ h: CGFloat, _ fall: CGFloat) {
        for i in 0..<5 {
            let fi = CGFloat(i)
            let x: CGFloat = (fall * (0.6 + fi * 0.15) + fi * 0.27).truncatingRemainder(dividingBy: 1.3) * (w + 300) - 200
            drawFx(&ctx, .cloud, CGPoint(x: x, y: h * (0.08 + fi * 0.17)), (34 + fi * 6) / 2.2, .white.opacity(0.85))
        }
    }

    /// 썰매 위치 (펭귄 그림도 같은 자리에)
    static func sledPoint(_ w: CGFloat, _ h: CGFloat, _ fall: CGFloat) -> CGPoint {
        CGPoint(x: -120 + fall * (w + 240), y: h * 0.86)
    }

    private static func sled(_ ctx: inout GraphicsContext, _ w: CGFloat, _ h: CGFloat, _ fall: CGFloat) {
        let c = sledPoint(w, h, fall)
        for dy: CGFloat in [22, 30] {
            var track = Path()
            track.move(to: CGPoint(x: 0, y: c.y + dy))
            track.addLine(to: CGPoint(x: c.x, y: c.y + dy))
            ctx.stroke(track, with: .color(Color(hex: 0xBFE9FF)), style: StrokeStyle(lineWidth: 4, lineCap: .round))
        }
        drawSled(&ctx, c, 34)
        for k in 0..<6 {
            let fk = CGFloat(k)
            let puff = CGPoint(x: c.x - (fk + 1) * 26, y: c.y + 20 - fsin(fall * 30 + fk) * 8)
            drawFx(&ctx, .snow, puff, max(2, 8 - fk), .white.opacity(Double(1 - fk / 6)), rot: fall * 400)
        }
    }

    private static func draw(_ ctx: inout GraphicsContext, _ size: CGSize, _ theme: FxTheme, _ skin: Animal?, _ layers: [WinFx], _ now: Double) {
        let w = size.width, h = size.height
        let fall = CGFloat(now.truncatingRemainder(dividingBy: 4.2) / 4.2)
        if layers.contains(.night) { night(&ctx, w, h, fall) }
        if layers.contains(.crystal) { crystal(&ctx, w, h, fall) }
        if layers.contains(.rainbow) { rainbow(&ctx, w, h, fall) }
        if layers.contains(.clouds) { clouds(&ctx, w, h, fall) }
        // 공통: 테마 비
        for (i, q) in drops.enumerated() {
            let y: CGFloat = ((fall * (0.7 + q.s * 0.6) + q.a).truncatingRemainder(dividingBy: 1)) * (h + 120) - 60
            let x: CGFloat = CGFloat(q.k % 997) / 997 * w + fsin(fall * tau * (1 + q.spin) + CGFloat(i)) * 26
            let shape = theme.shape(q.k)
            // 하얀 금화는 빈 고리처럼 보여서 테마 색으로
            let color = (shape == .coin && q.k % theme.colors.count == 2) ? theme.main : theme.color(q.k)
            drawFx(&ctx, shape, CGPoint(x: x, y: y), 7 + q.s * 9, color.opacity(0.9), rot: fall * 360 * q.spin + CGFloat(q.k))
        }
        if layers.contains(.storm) { storm(&ctx, w, h, fall, theme, skin) }
        if layers.contains(.paws) { paws(&ctx, w, h, fall, skin == .luckyCat ? Color(hex: 0xFFC21A) : theme.main) }
        if layers.contains(.ink) { ink(&ctx, w, h, fall) }
        if layers.contains(.flames) { flames(&ctx, w, h, fall) }
        if layers.contains(.sled) { sled(&ctx, w, h, fall) }
        if layers.contains(.fireworks) {
            let boom = CGFloat(now.truncatingRemainder(dividingBy: 1.4) / 1.4)
            let round = Int(fall * 3)
            for k in 0..<3 {
                let p: CGFloat = (boom + CGFloat(k) / 3).truncatingRemainder(dividingBy: 1)
                let seed = (round * 7 + k * 13) % 10
                let c = CGPoint(x: w * (0.2 + 0.3 * CGFloat(k) + CGFloat(seed - 5) * 0.01),
                                y: h * (0.18 + 0.07 * CGFloat((seed + k) % 4)))
                drawBurst(&ctx, c, min(w, h) * 0.16, p, theme, fireParts, rays: 12)
            }
        }
    }

    var body: some View {
        let theme = FxTheme.of(side, skin)
        let layers = winFx(side, skin)
        return GeometryReader { geo in
            TimelineView(.animation) { tl in
                let now = tl.date.timeIntervalSinceReferenceDate
                ZStack(alignment: .topLeading) {
                    Canvas { ctx, size in Self.draw(&ctx, size, theme, skin, layers, now) }
                    // 🐧 썰매 위의 펭귄
                    if layers.contains(.sled) {
                        let fall = CGFloat(now.truncatingRemainder(dividingBy: 4.2) / 4.2)
                        let c = Self.sledPoint(geo.size.width, geo.size.height, fall)
                        Critter(side: .cat, skin: .penguin, happy: true)
                            .frame(width: 56, height: 56)
                            .position(x: c.x, y: c.y - 56 * 0.35)
                    }
                }
            }
        }
        .ignoresSafeArea()
        .allowsHitTesting(false)
    }
}


/// ⏱ 시계 햄스터 승리 효과 한 겹 (캐릭터 승리 효과 위에 겹쳐 그림, 캐릭터 색과 상관없이 원래 모양·색)
/// 🦴 작은: 발자국 + 뼈다귀 · ☁️ 중간: 구름이 둥실 · 🍃 큰: 나뭇잎 회오리 (Android ClockWinRain과 같게)
struct ClockWinRain: View {
    let clock: Animal

    private static let parts = fxParts(24, seed: 141)
    private static let leafColors: [Color] = [Color(hex: 0x6CCB5F), Color(hex: 0xFFC53D), Color(hex: 0xD9893A), Color(hex: 0x9BE07A)]

    private static func draw(_ ctx: inout GraphicsContext, _ size: CGSize, _ clock: Animal, _ now: TimeInterval) {
        let w = size.width, h = size.height
        let fall = CGFloat(now.truncatingRemainder(dividingBy: 4.6) / 4.6)
        switch clock {
        case .giraffe:
            for (i, q) in parts.enumerated() {
                let fi = CGFloat(i)
                let tt = (fall * (0.8 + q.s * 0.5) + q.a).truncatingRemainder(dividingBy: 1)
                let x = -60 + tt * (w + 160) + fsin(tt * 9 + fi) * 40
                let y = (q.spin + 1) / 2 * h * 0.9 + tt * h * 0.3 - h * 0.08 + fcos(tt * 7 + fi) * 36
                drawFx(&ctx, .leaf, CGPoint(x: x, y: y), 9 + q.s * 12, leafColors[i % leafColors.count].opacity(0.95), rot: tt * 720 + fi * 30)
            }
        case .sheep:
            for i in 0..<4 {
                let fi = CGFloat(i)
                let x: CGFloat = (fall * (0.5 + fi * 0.12) + fi * 0.31).truncatingRemainder(dividingBy: 1.3) * (w + 300) - 200
                let y = h * (0.06 + fi * 0.12) + fsin(fall * tau + fi) * 8
                drawFx(&ctx, .cloud, CGPoint(x: x, y: y), (30 + fi * 6) / 2.2, .white.opacity(0.9))
            }
        case .dog:
            let y0 = h * 0.9
            let step = (fall * 12).truncatingRemainder(dividingBy: 12)
            for k in 0..<12 {
                let fk = CGFloat(k)
                guard fk <= step else { continue }
                let a = Double(min(1, max(0, 1 - (step - fk) / 12)))
                let c = CGPoint(x: w * (0.04 + fk * 0.085), y: y0 + (k % 2 == 0 ? -12 : 12))
                if k % 4 == 3 { drawFx(&ctx, .bone, c, 12, .white.opacity(0.9 * a), rot: 20) }
                else { drawFx(&ctx, .paw, c, 10, Color(hex: 0xC98A4B).opacity(0.85 * a), rot: 90) }
            }
        default:
            break
        }
    }

    var body: some View {
        TimelineView(.animation) { tl in
            let now = tl.date.timeIntervalSinceReferenceDate
            Canvas { ctx, size in Self.draw(&ctx, size, clock, now) }
        }
        .ignoresSafeArea()
        .allowsHitTesting(false)
    }
}


// ======================= 강등 팝업 =======================

/// 계급이 내려갔을 때: 빗방울이 톡톡, 예전 배지 → 지금 배지, 얼마나 더 얻으면 돌아가는지 (응원)
struct RankDownNotice: View {
    let from: Tier
    let score: Int
    let onClose: () -> Void
    @State private var pop = false
    @State private var drop = false

    private static let drops = fxParts(40, seed: 141)

    var body: some View {
        let now = Tier.of(score)
        let need = max(1, from.minScore - score)
        return ZStack {
            LinearGradient(colors: [Color(hex: 0x303A55, alpha: 0.88), Color(hex: 0x1D2234, alpha: 0.93)], startPoint: .top, endPoint: .bottom)
                .ignoresSafeArea()
            TimelineView(.animation) { tl in
                Canvas { ctx, size in
                    let rain = CGFloat(tl.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1.8) / 1.8)
                    for q in Self.drops {
                        let y: CGFloat = ((rain * (0.8 + q.s * 0.6) + q.a).truncatingRemainder(dividingBy: 1)) * (size.height + 60) - 30
                        let x: CGFloat = CGFloat(q.k % 997) / 997 * size.width
                        let len: CGFloat = 10 + q.s * 14
                        var line = Path()
                        line.move(to: CGPoint(x: x, y: y))
                        line.addLine(to: CGPoint(x: x - len * 0.15, y: y + len))
                        ctx.stroke(line, with: .color(Color(hex: 0x9FC3FF).opacity(0.45)), style: StrokeStyle(lineWidth: 2, lineCap: .round))
                    }
                }
            }
            .ignoresSafeArea()
            .allowsHitTesting(false)
            VStack(spacing: 0) {
                Text("😢").font(.system(size: 56))
                Text(tr("계급이 내려갔어요", "Your rank went down", zh: "等级下降了", hi: "आपकी रैंक घट गई", es: "Bajaste de rango", fr: "Ton rang a baissé",
                        ar: "انخفضت رتبتك", de: "Dein Rang ist gesunken", pt: "Seu rank caiu", ru: "Ранг понизился", ja: "ランクが下がりました", th: "ระดับของคุณลดลง", vi: "Hạng của bạn bị giảm", id: "Pangkatmu turun", tw: "等級下降了"))
                    .font(.system(size: 24, weight: .black)).foregroundColor(UiColor.text).padding(.top, 6)
                HStack(spacing: 8) {
                    RankBadge(score: from.minScore).opacity(0.55)
                    Text("➜").font(.system(size: 22, weight: .black)).foregroundColor(UiColor.text.opacity(0.6))
                    // 지금 배지는 위에서 툭 떨어짐
                    RankBadge(score: score).offset(y: drop ? 0 : -24).scaleEffect(drop ? 1 : 0.8)
                }
                .padding(.top, 16)
                Text(tr("\(need)점만 더 얻으면 다시 \(from.label)!", "Just \(need) more pts to get back to \(from.label)!",
                        zh: "再得 \(need) 分就能回到\(from.label)！", hi: "\(from.label) पर लौटने के लिए बस \(need) अंक और!", es: "¡Solo \(need) pts para volver a \(from.label)!",
                        fr: "Plus que \(need) pts pour revenir en \(from.label) !", ar: "\(need) نقطة فقط وتعود إلى \(from.label)!", de: "Nur noch \(need) Pkt bis \(from.label)!",
                        pt: "Só mais \(need) pts para voltar ao \(from.label)!", ru: "Ещё \(need) очк. — и снова \(from.label)!",
                        ja: "あと\(need)点で\(from.label)に戻れます！", th: "อีกแค่ \(need) แต้มก็กลับไป \(from.label) ได้!", vi: "Chỉ cần thêm \(need) điểm để về lại \(from.label)!", id: "Tinggal \(need) poin lagi untuk kembali ke \(from.label)!", tw: "再得 \(need) 分就能回到\(from.label)！"))
                    .font(.system(size: 16, weight: .bold)).foregroundColor(UiColor.accent).multilineTextAlignment(.center).padding(.top, 16)
                Text(tr("지금은 \(now.label) 계급 · 계급 보너스 +\(now.bonusPercent)%", "Now \(now.label) · rank bonus +\(now.bonusPercent)%",
                        zh: "当前\(now.label) · 等级奖励 +\(now.bonusPercent)%", hi: "अब \(now.label) · रैंक बोनस +\(now.bonusPercent)%", es: "Ahora \(now.label) · bonus +\(now.bonusPercent)%",
                        fr: "Maintenant \(now.label) · bonus +\(now.bonusPercent)%", ar: "الآن \(now.label) · مكافأة الرتبة +\(now.bonusPercent)%", de: "Jetzt \(now.label) · Bonus +\(now.bonusPercent)%",
                        pt: "Agora \(now.label) · bônus +\(now.bonusPercent)%", ru: "Сейчас \(now.label) · бонус +\(now.bonusPercent)%",
                        ja: "今は\(now.label) · ランクボーナス +\(now.bonusPercent)%", th: "ตอนนี้ \(now.label) · โบนัสระดับ +\(now.bonusPercent)%", vi: "Hiện là \(now.label) · thưởng hạng +\(now.bonusPercent)%", id: "Sekarang \(now.label) · bonus pangkat +\(now.bonusPercent)%", tw: "當前\(now.label) · 等級獎勵 +\(now.bonusPercent)%"))
                    .font(.system(size: 13)).foregroundColor(UiColor.text.opacity(0.65)).padding(.top, 4)
                Button(action: onClose) {
                    Text(tr("다시 도전! 💪", "Let's climb back! 💪", zh: "再来挑战！💪", hi: "चलो फिर ऊपर चढ़ें! 💪", es: "¡A recuperarlo! 💪", fr: "On remonte ! 💪",
                            ar: "هيا نصعد من جديد! 💪", de: "Zurück nach oben! 💪", pt: "Bora subir! 💪", ru: "Вернём ранг! 💪", ja: "もう一度！💪", th: "ไต่กลับขึ้นไปกัน! 💪", vi: "Leo lại thôi! 💪", id: "Ayo naik lagi! 💪", tw: "再來挑戰！💪"))
                        .font(.system(size: 18, weight: .black)).foregroundColor(.white)
                        .frame(maxWidth: .infinity).padding(.vertical, 12)
                        .background(Capsule().fill(LinearGradient(colors: [UiColor.accent, UiColor.primary], startPoint: .leading, endPoint: .trailing)))
                }
                .padding(.top, 18)
            }
            .padding(.horizontal, 24).padding(.vertical, 24)
            .background(RoundedRectangle(cornerRadius: 30).fill(LinearGradient(colors: [Color(hex: 0xF4F7FF), Color(hex: 0xE9ECFA)], startPoint: .top, endPoint: .bottom)))
            .padding(28)
            .scaleEffect(pop ? 1 : 0.7)
            .opacity(pop ? 1 : 0)
        }
        .contentShape(Rectangle())
        .onTapGesture(perform: onClose)
        .onAppear {
            withAnimation(.spring(response: 0.5, dampingFraction: 0.6)) { pop = true }
            withAnimation(.spring(response: 0.5, dampingFraction: 0.4).delay(0.45)) { drop = true }
        }
    }
}
