import BubbleCore
import SwiftUI

/// 👯 쌍둥이 햄스터가 같이 쓸 캐릭터 고르기 (최대 2개)
struct TwinPickSheet: View {
    let profile: Profile
    let onSave: ([Animal]) -> Void
    let onClose: () -> Void
    @State private var picked: [Animal] = []

    private var pool: [Animal] { Shop.twinPool(profile.skins, score: profile.score) }

    var body: some View {
        VStack(spacing: 12) {
            Text(CharText.twinPickTitle).font(.system(size: 18, weight: .black)).foregroundColor(UiColor.text)
                .multilineTextAlignment(.center)
            if pool.isEmpty {
                Text(CharText.twinPickEmpty).font(.system(size: 14)).foregroundColor(UiColor.text)
                    .multilineTextAlignment(.center)
            } else {
                ScrollView {
                    VStack(spacing: 4) {
                        ForEach(pool, id: \.self) { a in
                            let on = picked.contains(a)
                            let full = picked.count >= Shop.twinCount
                            Button {
                                if on { picked.removeAll { $0 == a } } else if !full { picked.append(a) }
                            } label: {
                                HStack(spacing: 10) {
                                    Image(systemName: on ? "checkmark.square.fill" : "square")
                                        .font(.system(size: 22)).foregroundColor(on ? UiColor.accent : UiColor.text.opacity(0.5))
                                    Critter(side: .hamster, skin: a, happy: on).frame(width: 40, height: 40)
                                    Text(a.label).font(.system(size: 15, weight: on ? .bold : .regular))
                                        .foregroundColor(UiColor.text.opacity(on || !full ? 1 : 0.45))
                                    Spacer(minLength: 0)
                                }
                                .padding(.vertical, 2)
                            }
                            .buttonStyle(.plain)
                            .disabled(!on && full)
                        }
                    }
                }
                .frame(maxHeight: 380)
            }
            HStack(spacing: 12) {
                Button(CharText.cancel, action: onClose).foregroundColor(UiColor.text)
                if !pool.isEmpty {
                    Button { onSave(picked) } label: { Text(CharText.save).fontWeight(.black) }
                        .foregroundColor(UiColor.accent)
                }
            }
            .padding(.top, 4)
        }
        .padding(20)
        .onAppear { picked = Shop.twinFx(profile.twinPick, owned: profile.skins, score: profile.score) }
    }
}

/// 🔮 예언 힌트 한 줄 설명
func hintText(_ m: Move) -> String {
    switch m {
    case let .add(from, toOpponent, to):
        return toOpponent ? CharText.hintAttack(setName(from), setName(to))
            : CharText.hintBoost(setName(from), setName(to))
    case let .split(from):
        return CharText.hintSplit(setName(from))
    case let .revive(index):
        return CharText.hintRevive(setName(index))
    }
}

/// 🔮 예언 힌트: 골라야 할 내 방울에 보라빛 고리, 목표 방울까지 반짝이는 점선 화살표, 목표에 🔮
struct OracleHintFx: View {
    let move: Move
    let me: Side
    let centers: [String: CGPoint]
    let radii: [String: CGFloat]

    private var keys: (String, String?) {
        switch move {
        case let .add(from, toOpponent, to): return ("\(me)\(from)", "\(toOpponent ? me.opponent : me)\(to)")
        case let .split(from): return ("\(me)\(from)", "\(me)\(1 - from)")
        case let .revive(index): return ("\(me)\(index)", nil)
        }
    }

    var body: some View {
        let (fromKey, toKey) = keys
        if let a = centers[fromKey] {
            let b = toKey.flatMap { centers[$0] }
            let ra = radii[fromKey] ?? 60
            let rb = toKey.flatMap { radii[$0] } ?? 60
            TimelineView(.animation) { tl in
                let time = tl.date.timeIntervalSinceReferenceDate
                let pulse = CGFloat((sin(time * 2 * .pi / 1.8) + 1) / 2)
                let flow = CGFloat(time.truncatingRemainder(dividingBy: 0.7) / 0.7)
                Canvas { ctx, _ in
                    let purple = Color(hex: 0xB39DFF)
                    let glow = 0.45 + 0.4 * pulse
                    func ring(_ c: CGPoint, _ r: CGFloat) -> Path { Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)) }
                    ctx.stroke(ring(a, ra * (1.04 + 0.06 * pulse)), with: .color(purple.opacity(glow)), lineWidth: 6)
                    ctx.stroke(ring(a, ra * (1.12 + 0.06 * pulse)), with: .color(.white.opacity(glow * 0.8)), lineWidth: 2)
                    if let b {
                        let dx = b.x - a.x, dy = b.y - a.y
                        let len = max(sqrt(dx * dx + dy * dy), 1)
                        let u = CGPoint(x: dx / len, y: dy / len)
                        let start = CGPoint(x: a.x + u.x * ra * 1.1, y: a.y + u.y * ra * 1.1)
                        let end = CGPoint(x: b.x - u.x * rb * 1.15, y: b.y - u.y * rb * 1.15)
                        var line = Path()
                        line.move(to: start)
                        line.addLine(to: end)
                        ctx.stroke(line, with: .color(purple.opacity(0.9)),
                                   style: StrokeStyle(lineWidth: 5, lineCap: .round, dash: [14, 10], dashPhase: -flow * 24))
                        let perp = CGPoint(x: -u.y, y: u.x)
                        let head: CGFloat = 16
                        var arrow = Path()
                        arrow.move(to: CGPoint(x: end.x - u.x * head + perp.x * head * 0.6, y: end.y - u.y * head + perp.y * head * 0.6))
                        arrow.addLine(to: end)
                        arrow.addLine(to: CGPoint(x: end.x - u.x * head - perp.x * head * 0.6, y: end.y - u.y * head - perp.y * head * 0.6))
                        ctx.stroke(arrow, with: .color(purple), style: StrokeStyle(lineWidth: 5, lineCap: .round, lineJoin: .round))
                        ctx.stroke(ring(b, rb * (1.06 + 0.05 * pulse)), with: .color(.white.opacity(glow)), lineWidth: 3)
                    }
                    // 🔮 표시: 목표 방울(없으면 고를 방울) 위쪽
                    let c = b ?? a
                    let r = b != nil ? rb : ra
                    ctx.draw(Text("🔮").font(.system(size: 30)), at: CGPoint(x: c.x, y: c.y - r * 0.95 - 6 * pulse - 15))
                }
            }
            .allowsHitTesting(false)
            // 아랍어(오른쪽→왼쪽)에서도 좌표가 뒤집히지 않게
            .environment(\.layoutDirection, .leftToRight)
        }
    }
}

/// 🔮 예언 버튼 / 쓴 뒤 안내 / 힌트 설명 (AI 대전 · 예언 효과가 있을 때만)
struct OracleBar: View {
    @ObservedObject var game: OnlineGame

    var body: some View {
        if game.canOracle {
            Group {
                if let h = game.hint {
                    Text(hintText(h)).font(.system(size: 14, weight: .black)).foregroundColor(Color(hex: 0x6A4FD8))
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 12).padding(.vertical, 6)
                        .background(Capsule().fill(Color(hex: 0xEDE7FF)))
                } else if game.hintUsed {
                    Text(CharText.oracleUsed).font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6))
                } else {
                    Button { game.oracleHint() } label: {
                        Text(CharText.oracleButton).font(.system(size: 14, weight: .bold)).foregroundColor(.white)
                            .padding(.horizontal, 14).padding(.vertical, 7)
                            .background(Capsule().fill(LinearGradient(colors: [Color(hex: 0x9B7BFF), Color(hex: 0x6FB6FF)], startPoint: .leading, endPoint: .trailing)))
                    }
                    .disabled(!game.myTurn)
                }
            }
            .padding(.top, 6)
        }
    }
}

/// 결과 화면: 📦 보물상자 · 🔮 예언 점수 절반 안내 줄
@MainActor
func newCharResultLines(_ g: OnlineGame) -> [String] {
    var out: [String] = []
    if g.santaCoins > 0 { out.append(LimitedText.santaGift(g.santaCoins)) }
    if g.crownCoins > 0 { out.append(PremiumText.crownGift(g.crownCoins)) }
    if g.spaceStars > 0 { out.append(PremiumText.spaceStarsGot(g.spaceStars)) }
    if g.spacePotions > 0 { out.append(PremiumText.spacePotion(g.spacePotions)) }
    if g.pirateCoins > 0 { out.append(PremiumText.pirateLoot(g.pirateCoins)) }
    if g.pirateMap > 0 { out.append(PremiumText.pirateMap(g.pirateMap)) }
    if g.strayCoins > 0 { out.append(CatText.strayGot(g.strayCoins)) }
    if !g.spyLoot.isEmpty { out.append(CatText.spyStole(g.spyLoot.map { $0.label }.joined(separator: " + "))) }
    if g.nightCoins > 0 { out.append(NewCatText.nightGot(g.nightCoins)) }
    if g.treasureCoins > 0 { out.append(CharText.treasureCoins(g.treasureCoins)) }
    if g.treasurePotions > 0 { out.append(CharText.treasurePotion) }
    if g.hintUsed && g.isAi && g.winner == g.mySide { out.append(CharText.oracleHalf) }
    return out
}
