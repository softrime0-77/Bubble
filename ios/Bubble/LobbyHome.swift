import BubbleCore
import SwiftUI

/// 🐹 로비 한가운데: 내가 장착한 캐릭터를 크게 (둥실둥실). 캐릭터를 누르면 설명 팝업, 🔄 버튼은 바로 바꾸기.
/// 로그인 전에는 기본 햄스터. 안드로이드 Screens.kt LobbyHero와 같은 모양
struct LobbyHero: View {
    let profile: Profile?
    /// 팝업이 떠 있으면 둥실둥실·빛도 멈춤 (뒤 배경 [CharacterScene]과 같이)
    var paused: Bool = false
    let onTap: () -> Void
    let onChange: () -> Void

    var body: some View {
        GeometryReader { geo in
            // 옆 버튼이 없는 화면(오프라인 등)에서도 너무 커지지 않게 최대 크기를 둠
            let size = min(geo.size.width, geo.size.height, 250) * 0.92
            TimelineView(.animation(minimumInterval: 1.0 / 30, paused: paused)) { tl in
                let t = tl.date.timeIntervalSinceReferenceDate
                let bob = paused ? 0 : sin(t * 2 * .pi / 2.8) * 6
                let glow = paused ? 0.7 : 0.7 + 0.15 * sin(t * 2 * .pi / 3.6)
                ZStack {
                    // 뒤에 은은한 빛
                    Circle()
                        .fill(RadialGradient(colors: [Color.white.opacity(glow), Color.white.opacity(0)], center: .center, startRadius: 0, endRadius: size / 2))
                        .frame(width: size, height: size)
                    VStack(spacing: 4) {
                        Button(action: { if profile != nil { onTap() } }) {
                            Critter(side: .hamster, skin: profile?.equipped.shownSkin, happy: true,
                                    ribbons: profile?.equipped == .rabbit ? min(max(profile?.winStreak ?? 0, 0), Shop.rabbitMaxRibbons) : 0)
                                .frame(width: size * 0.66, height: size * 0.66)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        // 로그인 전에도 흐려지지 않게 disabled 대신 누르면 아무 일도 안 함
                        .offset(y: bob)
                        if profile != nil {
                            Button(action: onChange) {
                                Text(LobbyText.changeCharacter)
                                    .font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.text)
                                    .lineLimit(1).minimumScaleFactor(0.7)
                                    .padding(.horizontal, 10).padding(.vertical, 4)
                                    .background(Capsule().fill(Color.white.opacity(0.8)))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
                .frame(width: geo.size.width, height: geo.size.height)
            }
        }
    }
}

/// 로비 양옆의 동그란 메뉴 버튼: 이모지 + 짧은 이름 (+ 빨간 숫자/느낌표). 안드로이드 LobbyIconButton과 같은 모양
struct LobbyIconButton: View {
    let emoji: String
    let label: String
    var badge: String? = nil
    var bg: Color = .white
    /// 둥실둥실 (🛒 상점)
    var bob: Bool = false
    /// 흔들흔들 (🎁 선물)
    var wiggle: Bool = false
    var icon: AnyView? = nil
    /// 팝업이 떠 있으면 움직임을 멈춤
    var paused: Bool = false
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 3) {
                TimelineView(.animation(minimumInterval: 1.0 / 30, paused: paused || !(bob || wiggle))) { tl in
                    let t = tl.date.timeIntervalSinceReferenceDate
                    ZStack(alignment: .topTrailing) {
                        ZStack {
                            Circle().fill(bg.opacity(0.95)).shadow(color: .black.opacity(0.18), radius: 2, y: 1)
                            if let icon {
                                icon
                            } else {
                                Text(emoji).font(.system(size: 27))
                                    .rotationEffect(.degrees(wiggle && !paused ? sin(t * 2 * .pi / 1.2) * 8 : 0))
                            }
                        }
                        .frame(width: 56, height: 56)
                        if let badge {
                            Text(badge).font(.system(size: 11, weight: .black)).foregroundColor(.white)
                                .padding(.horizontal, 6).padding(.vertical, 1)
                                .background(Capsule().fill(UiColor.danger))
                        }
                    }
                    .offset(y: bob && !paused ? sin(t * 2 * .pi / 1.6) * 3 : 0)
                }
                Text(label)
                    .font(.system(size: 11, weight: .black)).foregroundColor(UiColor.text)
                    .multilineTextAlignment(.center).lineLimit(2).minimumScaleFactor(0.8)
                    .padding(.horizontal, 4)
                    .background(RoundedRectangle(cornerRadius: 8).fill(Color.white.opacity(0.7)))
            }
            .frame(width: 72)
            .padding(.vertical, 4)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

/// 📅 출석 버튼 그림: 빈 달력 (날짜 숫자 없이). 안드로이드 BlankCalendarIcon과 같은 그림
struct BlankCalendarIcon: View {
    var body: some View {
        Canvas { ctx, size in
            let w = size.width, h = size.height
            let top = h * 0.14
            let r = w * 0.14
            // 몸통 + 빨간 머리띠
            ctx.fill(Path(roundedRect: CGRect(x: w * 0.06, y: top, width: w * 0.88, height: h * 0.80), cornerRadius: r), with: .color(Color(hex: 0xE8EEF5)))
            ctx.fill(Path(roundedRect: CGRect(x: w * 0.06, y: top, width: w * 0.88, height: h * 0.26), cornerRadius: r), with: .color(Color(hex: 0xFF6B6B)))
            ctx.fill(Path(CGRect(x: w * 0.06, y: top + h * 0.13, width: w * 0.88, height: h * 0.13)), with: .color(Color(hex: 0xFF6B6B)))
            // 고리 두 개
            for x in [0.30, 0.70] as [CGFloat] {
                ctx.fill(Path(roundedRect: CGRect(x: w * x - w * 0.05, y: h * 0.04, width: w * 0.10, height: h * 0.20), cornerRadius: w * 0.05),
                         with: .color(Color(hex: 0x5B6475)))
            }
            // 칸 (3×3 점) — 하나는 체크 표시처럼 색칠
            for row in 0..<3 {
                for col in 0..<3 {
                    let on = row == 1 && col == 1
                    ctx.fill(Path(roundedRect: CGRect(x: w * (0.20 + CGFloat(col) * 0.22), y: h * (0.48 + CGFloat(row) * 0.15), width: w * 0.16, height: h * 0.10),
                                  cornerRadius: w * 0.03),
                             with: .color(Color(hex: on ? 0xFF9F43 : 0xB7C2D0)))
                }
            }
        }
        .frame(width: 32, height: 32)
    }
}
