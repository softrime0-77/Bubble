import BubbleCore
import SwiftUI

// 안드로이드 ui/PremiumFx.kt와 같은 🌌 우주 · 🏴‍☠️ 해적 햄스터 전용 큰 이펙트 (모습만)
// 계산은 모두 CGFloat로 (Double과 섞으면 컴파일러가 타입을 못 정함)

private func pcos(_ x: CGFloat) -> CGFloat { CGFloat(cos(Double(x))) }
private func psin(_ x: CGFloat) -> CGFloat { CGFloat(sin(Double(x))) }
private func pclamp(_ x: CGFloat) -> CGFloat { min(1, max(0, x)) }
private let pTau: CGFloat = .pi * 2

private let dustColors: [Color] = [Color(hex: 0xB39DFF), Color(hex: 0x8FD3FF), Color(hex: 0xFFE680), Color(hex: 0xFFB3E6), .white]

/// 의사 난수 (같은 i면 같은 값)
private func ph(_ i: Int, _ k: Int) -> CGFloat {
    let x: Double = sin(Double(i) * 12.9898 + Double(k) * 78.233) * 43758.547
    return CGFloat(x - floor(x))
}

private func dot(_ c: CGPoint, _ r: CGFloat) -> Path {
    Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2))
}

private func add(_ a: CGPoint, _ dx: CGFloat, _ dy: CGFloat) -> CGPoint { CGPoint(x: a.x + dx, y: a.y + dy) }

/// 네 꼭짓점 반짝 별
private func twinkle(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ color: Color, _ alpha: CGFloat) {
    guard r > 0.3, alpha > 0.01 else { return }
    var p = Path()
    p.move(to: CGPoint(x: c.x, y: c.y - r * 1.6))
    p.addQuadCurve(to: CGPoint(x: c.x + r * 1.6, y: c.y), control: c)
    p.addQuadCurve(to: CGPoint(x: c.x, y: c.y + r * 1.6), control: c)
    p.addQuadCurve(to: CGPoint(x: c.x - r * 1.6, y: c.y), control: c)
    p.addQuadCurve(to: CGPoint(x: c.x, y: c.y - r * 1.6), control: c)
    p.closeSubpath()
    ctx.fill(p, with: .color(color.opacity(Double(alpha))))
    ctx.fill(dot(c, r * 0.3), with: .color(.white.opacity(Double(alpha * 0.9))))
}

/// 🌌 날아가는 방울 뒤로 별가루가 쏟아지는 꼬리. [at]은 궤적, [f]는 지금 위치(0~1).
func drawStardustTrail(_ ctx: inout GraphicsContext, _ at: (CGFloat) -> CGPoint, _ f: CGFloat, _ orb: CGFloat) {
    for i in 0..<90 {
        let back: CGFloat = ph(i, 1) * 0.42
        let t: CGFloat = f - back
        if t <= 0 { continue }
        let life: CGFloat = back / 0.42
        let base = at(t)
        let pos = add(base, (ph(i, 2) - 0.5) * orb * 2.2 * life, (ph(i, 3) - 0.3) * orb * 1.6 * life)
        let tw: CGFloat = 0.75 + 0.25 * psin(f * 40 + CGFloat(i) * 1.7)
        let a: CGFloat = (1 - life) * tw
        let col = dustColors[i % dustColors.count]
        if i % 3 == 0 {
            twinkle(&ctx, pos, orb * (0.18 + ph(i, 4) * 0.2) * (1 - life * 0.5), col, a)
        } else {
            ctx.fill(dot(pos, orb * (0.06 + ph(i, 4) * 0.08)), with: .color(col.opacity(Double(a))))
        }
    }
    // 은하 안개
    let head = at(f)
    let fog = Gradient(colors: [Color(hex: 0xB39DFF).opacity(0.6), Color(hex: 0x8FD3FF).opacity(0.33), .clear])
    ctx.fill(dot(head, orb * 1.9), with: .radialGradient(fog, center: head, startRadius: 0, endRadius: orb * 1.9))
}

/// 🌌 맞은 자리에서 은하수가 빙글 돌며 별가루가 펑 퍼짐. [p]: 0 → 1
func drawGalaxyBurst(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat) {
    guard p > 0, p < 1 else { return }
    let a: CGFloat = pclamp(p / 0.1) * (1 - pclamp((p - 0.6) / 0.4))
    // 성운
    let nr: CGFloat = r * (0.8 + p * 0.7)
    let neb = Gradient(colors: [
        Color(hex: 0xEFE6FF).opacity(Double(0.8 * a)), Color(hex: 0xA58BFF).opacity(Double(0.6 * a)),
        Color(hex: 0x8FD3FF).opacity(Double(0.33 * a)), .clear,
    ])
    ctx.fill(dot(c, nr), with: .radialGradient(neb, center: c, startRadius: 0, endRadius: nr))
    // 나선 두 팔
    for arm in 0...1 {
        for j in 0..<26 {
            let u: CGFloat = CGFloat(j) / 25
            let ang: CGFloat = CGFloat(arm) * .pi + u * pTau * 0.9 + p * 5
            let d: CGFloat = r * (0.08 + u * (0.9 + p * 0.5))
            let pos = CGPoint(x: c.x + pcos(ang) * d, y: c.y + psin(ang) * d * 0.8)
            let tw: CGFloat = 0.5 + 0.5 * psin(p * 30 + CGFloat(j) * 1.3)
            let al: CGFloat = a * (1 - u * 0.4) * tw
            let col = dustColors[(j + arm) % dustColors.count]
            if j % 4 == 0 {
                twinkle(&ctx, pos, r * 0.06 * (1.2 - u * 0.5), col, al)
            } else {
                ctx.fill(dot(pos, r * (0.018 + 0.02 * (1 - u))), with: .color(col.opacity(Double(al))))
            }
        }
    }
    // 사방으로 튀는 큰 별 + 초승달
    for i in 0..<22 {
        let ang: CGFloat = ph(i, 5) * pTau
        let d: CGFloat = r * (0.3 + p * (0.9 + ph(i, 6) * 0.9))
        let pos = CGPoint(x: c.x + pcos(ang) * d, y: c.y + psin(ang) * d - p * r * 0.2)
        let sz: CGFloat = r * (0.05 + ph(i, 7) * 0.07) * (1 - p * 0.4)
        if i % 5 == 0 {
            drawFx(&ctx, .moon, pos, sz * 1.4, Color(hex: 0xFFE680).opacity(Double(a)), rot: p * 200)
        } else {
            twinkle(&ctx, pos, sz, dustColors[i % dustColors.count], a)
        }
    }
    // 가운데 반짝
    if p < 0.4 { twinkle(&ctx, c, r * 0.32 * psin(p / 0.4 * .pi), .white, 0.95) }
}

/// 🏴‍☠️ 날아가는 방울 밑으로 물살이 갈라지며 물방울이 튀는 꼬리
func drawWaveTrail(_ ctx: inout GraphicsContext, _ at: (CGFloat) -> CGPoint, _ f: CGFloat, _ orb: CGFloat) {
    let water = Color(hex: 0x29B6F6)
    var prev: CGPoint? = nil
    for k in 0...24 {
        let t: CGFloat = max(0, f - CGFloat(k) * 0.012)
        let pt = add(at(t), 0, psin(t * 40) * orb * 0.18)
        if let pv = prev {
            var seg = Path()
            seg.move(to: pv)
            seg.addLine(to: pt)
            ctx.stroke(seg, with: .color(water.opacity(Double(0.55 * (1 - CGFloat(k) / 24)))),
                       style: StrokeStyle(lineWidth: orb * (0.9 - CGFloat(k) * 0.03), lineCap: .round))
        }
        prev = pt
    }
    for i in 0..<28 {
        let back: CGFloat = ph(i, 1) * 0.3
        let t: CGFloat = f - back
        if t <= 0 { continue }
        let life: CGFloat = back / 0.3
        let pos = add(at(t), (ph(i, 2) - 0.5) * orb * 2.4 * life, -psin(life * .pi) * orb * 1.2 * ph(i, 3) + life * orb * 0.6)
        let sz: CGFloat = orb * (0.07 + ph(i, 4) * 0.08) * (1 - life * 0.5)
        let col: Color = i % 3 == 0 ? Color(hex: 0xB3E5FC) : water
        ctx.fill(dot(pos, sz), with: .color(col.opacity(Double(1 - life))))
        ctx.fill(dot(add(pos, -sz * 0.3, -sz * 0.3), sz * 0.35), with: .color(.white.opacity(Double(0.8 * (1 - life)))))
    }
    let head = at(f)
    let glow = Gradient(colors: [Color(hex: 0x4FC3F7).opacity(0.67), Color(hex: 0x29B6F6).opacity(0.33), .clear])
    ctx.fill(dot(head, orb * 1.7), with: .radialGradient(glow, center: head, startRadius: 0, endRadius: orb * 1.7))
}

/// 🏴‍☠️ 큰 파도가 옆에서 밀려와 방울을 촤악 덮치고 물보라·금화가 튐. [p]: 0 → 1
func drawPirateWave(_ ctx: inout GraphicsContext, _ c: CGPoint, _ r: CGFloat, _ p: CGFloat) {
    guard p > 0, p < 1 else { return }
    let deep = Color(hex: 0x0288D1)
    let water = Color(hex: 0x29B6F6)
    let light = Color(hex: 0xB3E5FC)
    let a: CGFloat = 1 - pclamp((p - 0.65) / 0.35)
    // 파도가 왼쪽에서 밀려와 높이 솟았다가 둥글게 말리며 덮침
    let rush: CGFloat = pclamp(p / 0.5)
    let ease: CGFloat = 1 - (1 - rush) * (1 - rush)
    let front: CGFloat = c.x - r * 1.3 + ease * r * 1.9
    let hgt: CGFloat = p < 0.5
        ? r * (0.35 + 1.25 * psin(rush * .pi / 2))
        : r * (1.6 - 1.1 * pclamp((p - 0.5) / 0.35))
    let base: CGFloat = c.y + r * 0.9
    let left: CGFloat = c.x - r * 2.2
    let wob: CGFloat = psin(p * 18) * r * 0.03

    func body(_ scale: CGFloat, _ dx: CGFloat) -> Path {
        let hh: CGFloat = hgt * scale
        let f: CGFloat = front + dx
        var path = Path()
        path.move(to: CGPoint(x: left, y: base + r * 0.35))
        path.addLine(to: CGPoint(x: left, y: base - hh * 0.2))
        path.addCurve(to: CGPoint(x: f, y: base - hh),
                      control1: CGPoint(x: left + (f - left) * 0.55, y: base - hh * 0.25 + wob),
                      control2: CGPoint(x: f - r * 0.55, y: base - hh))
        // 둥글게 앞으로 말리는 물마루
        path.addCurve(to: CGPoint(x: f + r * 0.32, y: base - hh * 0.46),
                      control1: CGPoint(x: f + r * 0.42, y: base - hh),
                      control2: CGPoint(x: f + r * 0.6, y: base - hh * 0.62))
        // 말린 끝 안쪽으로 살짝 들어갔다가 아래로 쏟아지는 앞면
        path.addQuadCurve(to: CGPoint(x: f + r * 0.12, y: base - hh * 0.2), control: CGPoint(x: f + r * 0.08, y: base - hh * 0.42))
        path.addQuadCurve(to: CGPoint(x: f + r * 0.45, y: base + r * 0.35), control: CGPoint(x: f + r * 0.2, y: base + r * 0.1))
        path.closeSubpath()
        return path
    }

    let from = CGPoint(x: left, y: base)
    let to = CGPoint(x: front, y: base)
    let back = Gradient(stops: [
        .init(color: .clear, location: 0),
        .init(color: deep.opacity(Double(0.85 * a)), location: 0.25),
        .init(color: deep.opacity(Double(0.9 * a)), location: 1),
    ])
    ctx.fill(body(1, 0), with: .linearGradient(back, startPoint: from, endPoint: to))
    let mid = Gradient(colors: [light.opacity(Double(0.9 * a)), water.opacity(Double(0.9 * a))])
    ctx.fill(body(0.86, -r * 0.12), with: .linearGradient(mid, startPoint: CGPoint(x: front, y: base - hgt), endPoint: CGPoint(x: front, y: base + r * 0.3)))
    let shine = Gradient(stops: [
        .init(color: .clear, location: 0),
        .init(color: Color.white.opacity(Double(0.35 * a)), location: 0.4),
        .init(color: light.opacity(Double(0.5 * a)), location: 1),
    ])
    ctx.fill(body(0.6, -r * 0.35), with: .linearGradient(shine, startPoint: from, endPoint: to))
    // 물마루 하얀 테두리 (말린 곡선)
    var lip = Path()
    lip.move(to: CGPoint(x: front - r * 0.6, y: base - hgt * 0.96))
    lip.addCurve(to: CGPoint(x: front + r * 0.5, y: base - hgt * 0.7),
                 control1: CGPoint(x: front - r * 0.2, y: base - hgt * 1.02),
                 control2: CGPoint(x: front + r * 0.42, y: base - hgt * 1.02))
    lip.addQuadCurve(to: CGPoint(x: front + r * 0.3, y: base - hgt * 0.47), control: CGPoint(x: front + r * 0.5, y: base - hgt * 0.5))
    ctx.stroke(lip, with: .color(.white.opacity(Double(0.95 * a))), style: StrokeStyle(lineWidth: r * 0.07, lineCap: .round))
    // 거품 방울 (물마루 위를 따라 흩날림)
    for k in 0..<12 {
        let u: CGFloat = CGFloat(k) / 11
        let x: CGFloat = front - r * 0.9 + u * r * 1.35 + (ph(k, 12) - 0.5) * r * 0.12
        let y: CGFloat = base - hgt * (0.9 + 0.18 * psin(u * .pi)) - ph(k, 13) * r * 0.25
        ctx.fill(dot(CGPoint(x: x, y: y), r * (0.035 + ph(k, 14) * 0.05)), with: .color(.white.opacity(Double(0.9 * a))))
    }
    // 덮칠 때 물보라 + 금화
    guard p > 0.35 else { return }
    let q: CGFloat = pclamp((p - 0.35) / 0.65)
    for i in 0..<26 {
        let ang: CGFloat = -CGFloat.pi * (0.05 + 0.9 * ph(i, 8)) + (ph(i, 9) - 0.5) * 0.4
        let sp: CGFloat = 0.6 + ph(i, 10) * 0.8
        let pos = CGPoint(x: c.x + pcos(ang) * r * 1.5 * sp * q, y: c.y - r * 0.1 + psin(ang) * r * 1.8 * sp * q + q * q * r * 1.5)
        let al: CGFloat = 1 - q
        if i % 6 == 0 {
            drawFx(&ctx, .coin, pos, r * 0.09, Color(hex: 0xFFC21A).opacity(Double(al)), rot: q * 360 * (ph(i, 11) - 0.5))
        } else {
            let sz: CGFloat = r * (0.04 + ph(i, 11) * 0.05)
            let col: Color = i % 3 == 0 ? light : water
            ctx.fill(dot(pos, sz), with: .color(col.opacity(Double(al))))
            ctx.fill(dot(add(pos, -sz * 0.3, -sz * 0.3), sz * 0.35), with: .color(.white.opacity(Double(0.8 * al))))
        }
    }
    // 물결 고리
    for k in 0...2 {
        let w: CGFloat = pclamp((q - CGFloat(k) * 0.12) / 0.7)
        if w <= 0 { continue }
        let rr: CGFloat = r * (0.4 + w * 1.0)
        let ring = Path(ellipseIn: CGRect(x: c.x - rr, y: c.y + r * 0.5 - rr * 0.3, width: rr * 2, height: rr * 0.6))
        ctx.stroke(ring, with: .color(water.opacity(Double(0.7 * (1 - w)))), lineWidth: r * 0.05)
    }
    if q < 0.12 { ctx.fill(dot(c, r * 0.9), with: .color(.white.opacity(Double(0.5 * (1 - q / 0.12))))) }
}
