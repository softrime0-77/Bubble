import BubbleCore
import SwiftUI

/// 🎨 로비 배경: 내가 장착한 캐릭터마다 다른 그림 배경 (Assets의 lobby_bg_*).
/// 그림은 아주 천천히 숨 쉬듯 확대·축소되고, 그 위에 캐릭터별 입자(꽃잎·눈·불티…)와
/// 공통 반짝이 층을 Canvas로 덧그려서 살아 움직이는 느낌을 줌.
/// (그림 속 가운데 자리는 비워 두었고, 로비의 큰 캐릭터가 그 자리에 올라감)
/// 안드로이드 ui/LobbyScenes.kt와 같은 장면 · 같은 움직임
struct CharacterScene: View {
    let skin: Animal?
    /// 팝업이 떠 있으면 멈춤: 배경은 가려져 있으니 폰이 팝업을 그리는 데 힘을 쓰게
    var paused: Bool = false

    var body: some View {
        // 초당 30번이면 충분히 부드럽고 배터리를 덜 씀
        TimelineView(.animation(minimumInterval: 1.0 / 30, paused: paused)) { tl in
            // 0 → 60초를 계속 되풀이 (장면마다 이 시간으로 움직임을 계산)
            let sec = CGFloat(tl.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 60))
            ZStack {
                GeometryReader { geo in
                    Image(sceneArt(skin))
                        .resizable()
                        .scaledToFill()
                        .frame(width: geo.size.width, height: geo.size.height)
                        // 20초에 한 번 아주 살짝 다가왔다 멀어짐 (60초 주기에 딱 맞게 3번)
                        .scaleEffect(1.04 + 0.03 * sin(sec * 2 * .pi / 20))
                        .clipped()
                }
                Canvas { ctx, size in
                    let d = SceneDraw(ctx: ctx, size: size)
                    d.particles(skin, sec)
                    // ✨ 모든 장면 위에: 보케 · 캐릭터 후광 · 반짝 별 · 금가루 · 빛줄기 쓸기 · 가장자리 그늘
                    d.magicLayer(sec, fxFor(skin))
                }
            }
        }
        .ignoresSafeArea()
        .allowsHitTesting(false)
    }
}

private func sceneArt(_ skin: Animal?) -> String {
    switch skin {
    case .pinkCat: return "lobby_bg_pink_cat"
    case .blackCat: return "lobby_bg_black_cat"
    case .traitorCat: return "lobby_bg_traitor_cat"
    case .snowHamster, .penguin: return "lobby_bg_snow_hamster"
    case .goldHamster: return "lobby_bg_gold_hamster"
    case .luckyCat: return "lobby_bg_lucky_cat"
    case .octopus: return "lobby_bg_octopus"
    case .panda: return "lobby_bg_panda"
    case .dragon: return "lobby_bg_dragon"
    case .rabbit: return "lobby_bg_rabbit"
    case .knight: return "lobby_bg_knight"
    case .morph: return "lobby_bg_morph"
    case .treasure: return "lobby_bg_treasure"
    case .oracle: return "lobby_bg_oracle"
    case .twin: return "lobby_bg_twin"
    case .santa: return "lobby_bg_santa"
    case .newYear: return "lobby_bg_new_year"
    case .unicorn: return "lobby_bg_unicorn"
    case .crown: return "lobby_bg_crown"
    case .space: return "lobby_bg_space"
    case .pirate: return "lobby_bg_pirate"
    case .strayCat: return "lobby_bg_stray_cat"
    case .ninjaCat: return "lobby_bg_ninja_cat"
    case .spyCat: return "lobby_bg_spy_cat"
    case .yarnCat: return "lobby_bg_yarn_cat"
    case .boxCat: return "lobby_bg_box_cat"
    case .nightCat: return "lobby_bg_night_cat"
    case .nineCat: return "lobby_bg_nine_cat"
    default: return "lobby_bg_default"
    }
}

/// 장면마다 어울리는 빛깔: accent 보케·후광, glint 반짝이, dark 어두운 장면인지
private struct SceneFx {
    let accent: Color
    let glint: Color
    let dark: Bool
}

private func fx(_ a: UInt32, _ g: UInt32, _ dark: Bool) -> SceneFx { SceneFx(accent: Color(hex: a), glint: Color(hex: g), dark: dark) }

private func fxFor(_ skin: Animal?) -> SceneFx {
    switch skin {
    case .pinkCat: return fx(0xFF8FBF, 0xFFF0F7, false)
    case .blackCat: return fx(0x9FA8FF, 0xFFF6D8, true)
    case .traitorCat: return fx(0xD28CFF, 0xFFE6FF, true)
    case .snowHamster, .penguin: return fx(0x9FD8FF, 0xFFFFFF, false)
    case .goldHamster: return fx(0xFFD54F, 0xFFFBE6, false)
    case .luckyCat: return fx(0xFFD54F, 0xFFF4C2, true)
    case .octopus: return fx(0x8FF0FF, 0xFFFFFF, true)
    case .panda: return fx(0xC6F59B, 0xFFFFE6, false)
    case .dragon: return fx(0xFFA040, 0xFFF0B3, true)
    case .rabbit: return fx(0xFF8FBF, 0xFFFFFF, false)
    case .knight: return fx(0x9EC9FF, 0xFFFFFF, false)
    case .morph: return fx(0xC3A6FF, 0xFFFFFF, false)
    case .treasure: return fx(0xFFD36B, 0xFFF8DC, true)
    case .oracle: return fx(0xB79CFF, 0xFFF2B0, true)
    case .twin: return fx(0xFFA6CF, 0xFFFFFF, false)
    case .santa: return fx(0xFF8A80, 0xFFF8E1, true)
    case .newYear: return fx(0xFFB38A, 0xFFF4D6, false)
    case .unicorn: return fx(0xFFB3E6, 0xFFFFFF, false)
    case .crown: return fx(0xFFD54F, 0xFFF8DC, false)
    case .space: return fx(0xB79CFF, 0xE6F0FF, true)
    case .pirate: return fx(0x7FE0FF, 0xFFFFFF, false)
    case .strayCat: return fx(0xFFC2CF, 0xFFF6E0, false)
    case .ninjaCat: return fx(0xFFB3D6, 0xE8FFF4, false)
    case .spyCat: return fx(0xFFD27F, 0xEDE6FF, true)
    case .yarnCat: return fx(0xFF9EC7, 0xFFF0F6, false)
    case .boxCat: return fx(0xFFD27F, 0xFFF6E0, false)
    case .nightCat: return fx(0xFFE07A, 0xE6E2FF, true)
    case .nineCat: return fx(0xC9A8FF, 0xF1EAFF, true)
    default: return fx(0xFFB3D6, 0xFFFFF0, false)
    }
}

// ───────────────────────── 공용 도구 ─────────────────────────

/// 같은 장면에서는 늘 같은 자리에서 시작하는 입자 하나
private struct Seed {
    let x: CGFloat, y: CGFloat, s: CGFloat, v: CGFloat, ph: CGFloat
}

private var seedCache: [Int: [Seed]] = [:]

/// 같은 [key]면 늘 같은 입자들 (SplitMix64로 만든 정해진 난수)
private func seeds(_ n: Int, _ key: Int) -> [Seed] {
    let k = n * 1000 + key
    if let s = seedCache[k] { return s }
    var state = UInt64(truncatingIfNeeded: key) &* 0x9E3779B97F4A7C15 &+ 0x1234567
    func next() -> CGFloat {
        state = state &+ 0x9E3779B97F4A7C15
        var z = state
        z = (z ^ (z >> 30)) &* 0xBF58476D1CE4E5B9
        z = (z ^ (z >> 27)) &* 0x94D049BB133111EB
        z = z ^ (z >> 31)
        return CGFloat(z >> 11) / CGFloat(1 << 53)
    }
    let list = (0..<n).map { _ in Seed(x: next(), y: next(), s: next(), v: 0.6 + next() * 0.8, ph: next() * 2 * .pi) }
    seedCache[k] = list
    return list
}

private func frac(_ x: CGFloat) -> CGFloat { x - floor(x) }

private func twinkle(_ sec: CGFloat, _ p: Seed, _ speed: CGFloat = 2) -> CGFloat {
    0.35 + 0.65 * (0.5 + 0.5 * sin(sec * speed * p.v + p.ph))
}

/// Canvas 위에 그리는 도구들. 안드로이드는 픽셀(약 3배) 단위라 고정 크기는 [u]를 곱해 포인트로 맞춤
private struct SceneDraw {
    var ctx: GraphicsContext
    let size: CGSize
    /// 안드로이드 픽셀 → iOS 포인트
    let u: CGFloat = 1 / 2.8

    var w: CGFloat { size.width }
    var h: CGFloat { size.height }

    // MARK: 기본 그리기

    func circle(_ c: CGPoint, _ r: CGFloat, _ color: Color) {
        ctx.fill(Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)), with: .color(color))
    }

    func ring(_ c: CGPoint, _ r: CGFloat, _ color: Color, _ width: CGFloat) {
        ctx.stroke(Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)), with: .color(color), lineWidth: width)
    }

    func oval(_ topLeft: CGPoint, _ sz: CGSize, _ color: Color) {
        ctx.fill(Path(ellipseIn: CGRect(origin: topLeft, size: sz)), with: .color(color))
    }

    func line(_ a: CGPoint, _ b: CGPoint, _ color: Color, _ width: CGFloat) {
        var p = Path()
        p.move(to: a)
        p.addLine(to: b)
        ctx.stroke(p, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
    }

    /// 가운데가 밝고 바깥으로 사라지는 빛무리
    func glow(_ c: CGPoint, _ r: CGFloat, _ color: Color) {
        guard r > 0 else { return }
        ctx.fill(Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)),
                 with: .radialGradient(Gradient(colors: [color, color.opacity(0)]), center: c, startRadius: 0, endRadius: r))
    }

    /// [pivot]을 중심으로 돌린(도 단위) 붓으로 그리기
    func rotated(_ deg: CGFloat, _ pivot: CGPoint, _ draw: (SceneDraw) -> Void) {
        var d = self
        d.ctx.translateBy(x: pivot.x, y: pivot.y)
        d.ctx.rotate(by: .degrees(Double(deg)))
        d.ctx.translateBy(x: -pivot.x, y: -pivot.y)
        draw(d)
    }

    /// [pivot]을 중심으로 늘이거나 줄인 붓으로 그리기
    func scaled(_ sx: CGFloat, _ sy: CGFloat, _ pivot: CGPoint, _ draw: (SceneDraw) -> Void) {
        var d = self
        d.ctx.translateBy(x: pivot.x, y: pivot.y)
        d.ctx.scaleBy(x: sx, y: sy)
        d.ctx.translateBy(x: -pivot.x, y: -pivot.y)
        draw(d)
    }

    /// 위에서 아래로 떨어지는 입자 (speed: 1초에 화면 높이의 몇 배)
    func falling(_ ps: [Seed], _ sec: CGFloat, _ speed: CGFloat, _ sway: CGFloat, _ draw: (CGPoint, Seed) -> Void) {
        let hh = h + 80 * u
        for p in ps {
            let y = frac(p.y + sec * speed * p.v) * hh - 40 * u
            let x = p.x * w + sin(sec * 1.1 + p.ph) * sway * u
            draw(CGPoint(x: x, y: y), p)
        }
    }

    /// 아래에서 위로 떠오르는 입자
    func rising(_ ps: [Seed], _ sec: CGFloat, _ speed: CGFloat, _ sway: CGFloat, _ draw: (CGPoint, Seed) -> Void) {
        let hh = h + 80 * u
        for p in ps {
            let y = h + 40 * u - frac(p.y + sec * speed * p.v) * hh
            let x = p.x * w + sin(sec * 1.3 + p.ph) * sway * u
            draw(CGPoint(x: x, y: y), p)
        }
    }

    /// 반짝이 (네 갈래 별)
    func sparkle(_ c: CGPoint, _ r: CGFloat, _ color: Color) {
        var p = Path()
        p.move(to: CGPoint(x: c.x, y: c.y - r))
        p.addQuadCurve(to: CGPoint(x: c.x + r, y: c.y), control: c)
        p.addQuadCurve(to: CGPoint(x: c.x, y: c.y + r), control: c)
        p.addQuadCurve(to: CGPoint(x: c.x - r, y: c.y), control: c)
        p.addQuadCurve(to: CGPoint(x: c.x, y: c.y - r), control: c)
        p.closeSubpath()
        ctx.fill(p, with: .color(color))
    }

    func heart(_ c: CGPoint, _ r: CGFloat, _ color: Color) {
        var p = Path()
        p.move(to: CGPoint(x: c.x, y: c.y + r * 0.9))
        p.addCurve(to: CGPoint(x: c.x, y: c.y - r * 0.45),
                   control1: CGPoint(x: c.x - r * 1.6, y: c.y - r * 0.2), control2: CGPoint(x: c.x - r * 0.7, y: c.y - r * 1.3))
        p.addCurve(to: CGPoint(x: c.x, y: c.y + r * 0.9),
                   control1: CGPoint(x: c.x + r * 0.7, y: c.y - r * 1.3), control2: CGPoint(x: c.x + r * 1.6, y: c.y - r * 0.2))
        p.closeSubpath()
        ctx.fill(p, with: .color(color))
    }

    /// 🦋 나비: 날개를 팔랑팔랑
    func butterfly(_ c: CGPoint, _ r: CGFloat, _ color: Color, _ flap: CGFloat) {
        let f = 0.25 + 0.75 * abs(flap)
        scaled(f, 1, c) { d in
            d.oval(CGPoint(x: c.x - r * 1.1, y: c.y - r * 0.9), CGSize(width: r * 1.1, height: r * 0.95), color)
            d.oval(CGPoint(x: c.x, y: c.y - r * 0.9), CGSize(width: r * 1.1, height: r * 0.95), color)
            d.oval(CGPoint(x: c.x - r * 0.8, y: c.y - r * 0.05), CGSize(width: r * 0.8, height: r * 0.7), color.opacity(0.8))
            d.oval(CGPoint(x: c.x, y: c.y - r * 0.05), CGSize(width: r * 0.8, height: r * 0.7), color.opacity(0.8))
            d.circle(CGPoint(x: c.x - r * 0.55, y: c.y - r * 0.45), r * 0.18, Color.white.opacity(0.7))
            d.circle(CGPoint(x: c.x + r * 0.55, y: c.y - r * 0.45), r * 0.18, Color.white.opacity(0.7))
        }
        line(CGPoint(x: c.x, y: c.y - r * 0.7), CGPoint(x: c.x, y: c.y + r * 0.6), Color(hex: 0x5A4660), r * 0.16)
    }

    /// ❄️ 눈꽃 결정
    func snowflake(_ c: CGPoint, _ r: CGFloat, _ color: Color, _ rot: CGFloat) {
        rotated(rot, c) { d in
            for i in 0..<6 {
                let a = CGFloat(i) * .pi / 3
                let tip = CGPoint(x: c.x + cos(a) * r, y: c.y + sin(a) * r)
                d.line(c, tip, color, r * 0.12)
                let m = CGPoint(x: c.x + cos(a) * r * 0.55, y: c.y + sin(a) * r * 0.55)
                d.line(m, CGPoint(x: m.x + cos(a + 0.7) * r * 0.32, y: m.y + sin(a + 0.7) * r * 0.32), color, r * 0.1)
                d.line(m, CGPoint(x: m.x + cos(a - 0.7) * r * 0.32, y: m.y + sin(a - 0.7) * r * 0.32), color, r * 0.1)
            }
        }
    }

    /// 반짝! 하고 빛나는 별: 가운데 빛무리 + 네 갈래 별 + 길고 가는 십자 빛
    func glint(_ c: CGPoint, _ r: CGFloat, _ color: Color, _ alpha: CGFloat, _ spin: CGFloat = 0) {
        guard alpha > 0.02 else { return }
        glow(c, r * 2.6, color.opacity(0.45 * alpha))
        rotated(spin, c) { d in
            d.line(CGPoint(x: c.x - r * 2.4, y: c.y), CGPoint(x: c.x + r * 2.4, y: c.y), color.opacity(0.7 * alpha), r * 0.12)
            d.line(CGPoint(x: c.x, y: c.y - r * 2.4), CGPoint(x: c.x, y: c.y + r * 2.4), color.opacity(0.7 * alpha), r * 0.12)
            d.sparkle(c, r, color.opacity(alpha))
            d.rotated(45, c) { e in e.sparkle(c, r * 0.5, color.opacity(0.8 * alpha)) }
        }
        sparkle(c, r * 0.45, Color.white.opacity(alpha))
        circle(c, r * 0.18, Color.white.opacity(alpha))
    }

    // MARK: 🌟 캐릭터별 움직이는 입자

    func particles(_ skin: Animal?, _ sec: CGFloat) {
        switch skin {
        case .pinkCat: petals(sec)
        case .blackCat, .traitorCat, .oracle: nightStars(sec, fireflies: skin != .oracle)
        case .snowHamster, .penguin, .santa, .newYear: snowfall(sec)
        case .goldHamster: goldDust(sec)
        case .luckyCat: fallingCoins(sec)
        case .octopus: bubbles(sec, rainbow: false)
        case .morph: bubbles(sec, rainbow: true)
        case .panda: bambooLeaves(sec)
        case .dragon: emberSparks(sec)
        case .rabbit: confettiRain(sec)
        case .treasure: gemGlints(sec)
        case .twin: risingHearts(sec)
        case .unicorn: pastelStars(sec)
        case .knight, .crown: goldDust(sec)
        case .space: pastelStars(sec)
        case .pirate: bubbles(sec, rainbow: false)
        case .strayCat: fallingCoins(sec)          // 🍼 동냥 그릇에 동전이 짤랑
        case .ninjaCat: petals(sec)                // 🥷 기와지붕 위 벚꽃잎
        case .spyCat: nightStars(sec, fireflies: true) // 🕶️ 밤 골목
        case .yarnCat: confettiRain(sec)           // 🧶 알록달록 털실 조각
        case .boxCat: butterflies(sec)             // 📦 햇살 드는 상자 방
        case .nightCat: nightStars(sec, fireflies: true) // 🌙 별빛 테라스 · 반딧불
        case .nineCat: pastelStars(sec)            // 🐈‍⬛ 마법의 숲 별빛
        default: butterflies(sec)
        }
    }

    /// 🌸 벚꽃잎이 팔랑팔랑
    func petals(_ sec: CGFloat) {
        falling(seeds(40, 22), sec, 0.035, 40) { o, p in
            rotated(sec * 60 * p.v + p.ph * 57, o) { d in
                d.scaled(1, 0.55 + 0.45 * abs(cos(sec * 2 + p.ph)), o) { e in
                    e.oval(CGPoint(x: o.x - 9 * u, y: o.y - 6 * u), CGSize(width: (18 + p.s * 8) * u, height: (12 + p.s * 5) * u), Color(hex: 0xFF9EC4).opacity(0.9))
                }
            }
        }
    }

    /// 🌙 반짝이는 별 · 별똥별 · 반딧불
    func nightStars(_ sec: CGFloat, fireflies: Bool) {
        for p in seeds(50, 31) {
            let o = CGPoint(x: p.x * w, y: p.y * h * 0.7)
            let a = twinkle(sec, p, 2.5)
            if p.s > 0.8 { sparkle(o, (7 + p.s * 5) * u, Color.white.opacity(a)) } else { circle(o, (1.5 + p.s * 2) * u, Color.white.opacity(a * 0.9)) }
        }
        for j in 0..<3 {
            let jf = CGFloat(j)
            let k = frac(sec / (4 + jf * 1.7) + jf * 0.37)
            if k < 0.18 {
                let s = CGPoint(x: w * (0.1 + jf * 0.25 + k * 3), y: h * (0.26 + jf * 0.06 + k * 1.2))
                let tail = CGPoint(x: s.x - 140 * u, y: s.y - 62 * u)
                var path = Path()
                path.move(to: tail)
                path.addLine(to: s)
                ctx.stroke(path, with: .linearGradient(Gradient(colors: [Color.white.opacity(0), Color.white]), startPoint: tail, endPoint: s),
                           style: StrokeStyle(lineWidth: 4 * u, lineCap: .round))
                glow(s, 16 * u, Color.white.opacity(0.8))
            }
        }
        if fireflies {
            rising(seeds(14, 32), sec, 0.01, 30) { o, p in glow(o, 14 * u, Color(hex: 0xFFF59D).opacity(0.6 * twinkle(sec, p, 3))) }
        }
    }

    /// ❄️ 소복소복 눈
    func snowfall(_ sec: CGFloat) {
        falling(seeds(60, 41), sec, 0.025, 24) { o, p in
            if p.s > 0.7 { snowflake(o, (7 + p.s * 9) * u, Color.white.opacity(0.95), sec * 30 * p.v + p.ph * 57) } else { circle(o, (2.5 + p.s * 4.5) * u, Color.white.opacity(0.9)) }
        }
    }

    /// ✨ 떠오르는 금빛 반짝이
    func goldDust(_ sec: CGFloat) {
        rising(seeds(30, 51), sec, 0.012, 30) { o, p in
            sparkle(o, (6 + p.s * 10) * u, Color(hex: 0xFFF3C4).opacity(twinkle(sec, p, 3)))
        }
    }

    /// 🪙 빙글빙글 떨어지는 금화
    func fallingCoins(_ sec: CGFloat) {
        falling(seeds(18, 62), sec, 0.025, 18) { o, p in
            let r = (11 + p.s * 7) * u
            scaled(max(abs(cos(sec * 3 * p.v + p.ph)), 0.15), 1, o) { d in
                d.circle(o, r, Color(hex: 0xFFC928))
                d.ring(o, r * 0.62, Color(hex: 0xE6A100), 3 * u)
                d.ctx.fill(Path(CGRect(x: o.x - r * 0.18, y: o.y - r * 0.18, width: r * 0.36, height: r * 0.36)), with: .color(Color(hex: 0xE6A100)))
            }
        }
    }

    /// 🫧 떠오르는 물방울 (변신 햄스터는 무지갯빛)
    func bubbles(_ sec: CGFloat, rainbow: Bool) {
        rising(seeds(28, 72), sec, 0.025, 16) { o, p in
            let r = (5 + p.s * 16) * u
            let hue = (sec * 20 + p.ph * 57).truncatingRemainder(dividingBy: 360) / 360
            let col = rainbow ? Color(hue: Double(hue), saturation: 0.45, brightness: 1) : Color.white
            ring(o, r, col.opacity(0.6), 2.5 * u)
            circle(CGPoint(x: o.x - r * 0.35, y: o.y - r * 0.35), r * 0.25, Color.white.opacity(0.75))
        }
    }

    /// 🎋 팔랑 떨어지는 댓잎
    func bambooLeaves(_ sec: CGFloat) {
        falling(seeds(18, 82), sec, 0.02, 50) { o, p in
            rotated(sin(sec * 1.5 + p.ph) * 50 + 30, o) { d in
                d.oval(CGPoint(x: o.x - 16 * u, y: o.y - 4 * u), CGSize(width: (32 + p.s * 10) * u, height: 9 * u), Color(hex: 0x58B24A))
            }
        }
    }

    /// 🔥 위로 날아오르는 불티
    func emberSparks(_ sec: CGFloat) {
        rising(seeds(44, 91), sec, 0.04, 26) { o, p in
            let a = twinkle(sec, p, 5)
            glow(o, (10 + p.s * 14) * u, Color(hex: 0xFFB13B).opacity(0.7 * a))
            circle(o, (2 + p.s * 3) * u, Color(hex: 0xFFF0B3).opacity(a))
        }
    }

    /// 🎉 쏟아지는 색종이
    func confettiRain(_ sec: CGFloat) {
        let cols: [Color] = [Color(hex: 0xFF6FA8), Color(hex: 0x7C6CF2), Color(hex: 0xFFC94D), Color(hex: 0x4DD0A8), Color(hex: 0x5AB4FF)]
        falling(seeds(50, 102), sec, 0.03, 30) { o, p in
            rotated(sec * 120 * p.v + p.ph * 57, o) { d in
                d.scaled(1, max(abs(cos(sec * 3 + p.ph)), 0.2), o) { e in
                    let c = cols[min(Int(p.s * CGFloat(cols.count)), cols.count - 1)]
                    e.ctx.fill(Path(CGRect(x: o.x - 6 * u, y: o.y - 3 * u, width: 14 * u, height: 7 * u)), with: .color(c))
                }
            }
        }
    }

    /// 💎 보석이 반짝반짝
    func gemGlints(_ sec: CGFloat) {
        let gems: [Color] = [Color(hex: 0xFF5A8A), Color(hex: 0x5AD1FF), Color(hex: 0x7CFF9E), Color(hex: 0xB98CFF)]
        for p in seeds(18, 132) {
            let o = CGPoint(x: p.x * w, y: h * (0.25 + p.y * 0.6))
            let a = twinkle(sec, p, 2.5)
            glow(o, 30 * u, gems[min(Int(p.s * 4), 3)].opacity(0.45 * a))
            sparkle(o, (6 + 8 * a) * u, Color.white.opacity(a))
        }
        goldDust(sec)
    }

    /// 💞 둥실 떠오르는 하트
    func risingHearts(_ sec: CGFloat) {
        rising(seeds(22, 151), sec, 0.02, 24) { o, p in
            heart(o, (9 + p.s * 12) * u, Color(hex: p.x < 0.5 ? 0xFF7EB3 : 0xFF9EC4).opacity(0.55 + p.s * 0.35))
        }
    }

    /// 🌈 파스텔 별가루
    func pastelStars(_ sec: CGFloat) {
        let cols: [Color] = [Color(hex: 0xFFB3E6), Color(hex: 0xB3E5FF), Color(hex: 0xFFF3B0), Color(hex: 0xD7B3FF)]
        rising(seeds(30, 161), sec, 0.014, 24) { o, p in
            sparkle(o, (6 + p.s * 10) * u, cols[min(Int(p.s * 4), 3)].opacity(twinkle(sec, p, 3)))
        }
    }

    /// 🦋 기본: 나비 세 마리 + 꽃가루
    func butterflies(_ sec: CGFloat) {
        let cols: [Color] = [Color(hex: 0x8EC9FF), Color(hex: 0xFFC46B), Color(hex: 0xFF9EC4)]
        for (i, col) in cols.enumerated() {
            let fi = CGFloat(i)
            let c = CGPoint(x: w * (0.5 + 0.38 * sin(sec * 0.13 * (fi + 1) + fi * 2)), y: h * (0.4 + 0.14 * cos(sec * 0.21 + fi * 1.3)))
            butterfly(c, 24 * u, col, sin(sec * 9 + fi))
        }
        rising(seeds(24, 11), sec, 0.01, 30) { o, p in circle(o, (2 + p.s * 3) * u, Color(hex: 0xFFF7C2).opacity(0.8 * twinkle(sec, p, 3))) }
    }

    // MARK: ✨ 공통 반짝이 층

    func magicLayer(_ sec: CGFloat, _ fx: SceneFx) {
        let center = CGPoint(x: w * 0.5, y: h * 0.5)
        // 밝은 장면에서는 흰 빛이 묻히므로 테마 색으로 빛살·반짝 별을 그림
        let ray = fx.dark ? fx.glint : fx.accent
        let star = fx.dark ? fx.glint : fx.accent
        let bokehA: CGFloat = fx.dark ? 1 : 1.4

        // 1) 보케: 크고 흐릿한 빛방울이 천천히 떠오름 (깊이감)
        rising(seeds(12, 901), sec, 0.006, 40) { o, p in
            let r = w * (0.06 + p.s * 0.1)
            let col = (p.s > 0.5 || !fx.dark) ? fx.accent : fx.glint
            ctx.fill(Path(ellipseIn: CGRect(x: o.x - r, y: o.y - r, width: r * 2, height: r * 2)),
                     with: .radialGradient(Gradient(colors: [col.opacity(0.32 * bokehA), col.opacity(0.12 * bokehA), col.opacity(0)]), center: o, startRadius: 0, endRadius: r))
            ring(o, r * 0.92, col.opacity(0.18), 1.5 * u)
        }

        // 2) 캐릭터 후광: 천천히 도는 빛살 + 숨 쉬듯 커졌다 작아지는 오라
        let breathe = 0.5 + 0.5 * sin(sec * 1.6)
        rotated(sec * 8, center) { d in
            for i in 0..<14 {
                let a = CGFloat(i) * 2 * .pi / 14
                let len = w * (0.5 + 0.08 * sin(sec * 2 + CGFloat(i)))
                var rayPath = Path()
                rayPath.move(to: center)
                rayPath.addLine(to: CGPoint(x: center.x + cos(a - 0.07) * len, y: center.y + sin(a - 0.07) * len))
                rayPath.addLine(to: CGPoint(x: center.x + cos(a + 0.07) * len, y: center.y + sin(a + 0.07) * len))
                rayPath.closeSubpath()
                d.ctx.fill(rayPath, with: .radialGradient(Gradient(colors: [ray.opacity(fx.dark ? 0.22 : 0.3), ray.opacity(0)]), center: center, startRadius: 0, endRadius: len))
            }
        }
        glow(center, w * (0.36 + 0.05 * breathe), fx.accent.opacity(0.28 + 0.12 * breathe))
        // 반짝이 고리 (캐릭터 둘레를 도는 작은 별들)
        for i in 0..<9 {
            let fi = CGFloat(i)
            let a = sec * 0.5 + fi * 2 * .pi / 9
            let o = CGPoint(x: center.x + cos(a) * w * 0.38, y: center.y + sin(a) * w * 0.3)
            let tw = 0.5 + 0.5 * sin(sec * 4 + fi * 1.7)
            glint(o, (6 + 6 * tw) * u, star, 0.45 + 0.55 * tw, sec * 40)
        }

        // 3) 반짝 별: 한 번씩 확 빛났다 사라짐
        for p in seeds(22, 902) {
            let period = 2.2 + p.s * 2.5
            let k = frac(sec / period + p.ph)
            let flash = k < 0.3 ? sin(k / 0.3 * .pi) : 0
            let o = CGPoint(x: p.x * w, y: h * (0.08 + p.y * 0.84))
            glint(o, (9 + p.s * 14) * u, p.v > 1 ? star : fx.accent, flash, sec * 30 + p.ph * 57)
        }

        // 4) 금가루: 작은 반짝 점들이 아지랑이처럼 떠오름
        rising(seeds(55, 903), sec, 0.018, 18) { o, p in
            let a = twinkle(sec, p, 6)
            circle(o, (1.5 + p.s * 2.5) * u, ((fx.dark || p.s > 0.5) ? fx.glint : fx.accent).opacity(0.9 * a))
            if p.s > 0.7 { glow(o, 12 * u, star.opacity(0.55 * a)) }
        }

        // 5) 빛줄기 쓸기: 7초마다 사선으로 반짝 지나감
        let k = frac(sec / 7)
        if k < 0.35 {
            let x = -w * 0.6 + (w * 2.2) * (k / 0.35)
            var band = Path()
            band.move(to: CGPoint(x: x, y: 0))
            band.addLine(to: CGPoint(x: x + w * 0.25, y: 0))
            band.addLine(to: CGPoint(x: x + w * 0.25 - h * 0.35, y: h))
            band.addLine(to: CGPoint(x: x - h * 0.35, y: h))
            band.closeSubpath()
            let mid = Color.white.opacity(fx.dark ? 0.12 : 0.22)
            ctx.fill(band, with: .linearGradient(Gradient(colors: [Color.white.opacity(0), mid, Color.white.opacity(0)]),
                                                 startPoint: CGPoint(x: x - h * 0.35, y: 0), endPoint: CGPoint(x: x + w * 0.25, y: 0)))
        }

        // 6) 가장자리를 살짝 어둡게/물들여 가운데에 눈이 가게
        let edge = (fx.dark ? Color.black : fx.accent).opacity(fx.dark ? 0.35 : 0.18)
        ctx.fill(Path(CGRect(origin: .zero, size: size)),
                 with: .radialGradient(Gradient(stops: [.init(color: .clear, location: 0), .init(color: .clear, location: 0.5), .init(color: edge, location: 1)]),
                                       center: center, startRadius: 0, endRadius: max(w, h) * 0.75))
    }
}
