import SwiftUI

/// 👋 대전 중에 보낼 수 있는 이모지 (서버 규칙: 0~3). 번호 = rawValue이므로 바꾸지 말 것 (안드로이드 Emote와 같음)
enum Emote: Int, CaseIterable {
    case hi = 0, hurry, nice, yikes

    /// 보낸 뒤 다시 보낼 수 있을 때까지 (firestore.rules와 같음)
    static let cooldown: TimeInterval = 3
    /// 말풍선이 떠 있는 시간
    static let showSec: TimeInterval = 2.6

    var emoji: String {
        switch self {
        case .hi: return "👋"
        case .hurry: return "⏰"
        case .nice: return "👍"
        case .yikes: return "😱"
        }
    }

    var label: String {
        switch self {
        case .hi:
            return tr("안녕!", "Hi!", zh: "你好！", hi: "नमस्ते!", es: "¡Hola!", fr: "Salut !", ar: "مرحبًا!", de: "Hallo!", pt: "Oi!", ru: "Привет!", ja: "やあ！", th: "หวัดดี!", vi: "Xin chào!", id: "Hai!", tw: "你好！")
        case .hurry:
            return tr("빨리빨리~", "Hurry up~", zh: "快点快点~", hi: "जल्दी करो~", es: "¡Date prisa~!", fr: "Vite, vite~", ar: "أسرع~", de: "Schneller~", pt: "Anda logo~", ru: "Быстрее~", ja: "はやくはやく~", th: "เร็วๆ หน่อย~", vi: "Nhanh lên~", id: "Ayo cepat~", tw: "快點快點~")
        case .nice:
            return tr("나이스!", "Nice!", zh: "漂亮！", hi: "बढ़िया!", es: "¡Bien!", fr: "Bien joué !", ar: "رائع!", de: "Stark!", pt: "Boa!", ru: "Отлично!", ja: "ナイス！", th: "เยี่ยม!", vi: "Hay quá!", id: "Mantap!", tw: "漂亮！")
        case .yikes:
            return tr("으악!", "Yikes!", zh: "啊啊！", hi: "अरे बाप रे!", es: "¡Ay no!", fr: "Aïe !", ar: "يا إلهي!", de: "Oh nein!", pt: "Ai não!", ru: "Ой-ой!", ja: "うわっ！", th: "ว้าย!", vi: "Úi trời!", id: "Waduh!", tw: "啊啊！")
        }
    }
}

/// 화면에 띄울 이모지 한 번 (id가 바뀌면 다시 뿅)
struct EmoteShow: Equatable {
    let emote: Emote
    let id = UUID()
}

/// 이름표 옆에 뿅 하고 떴다가 사라지는 말풍선
struct EmoteBubble: View {
    let show: EmoteShow?
    let mine: Bool
    @State private var visible: EmoteShow? = nil
    @State private var wiggle: Double = 0

    var body: some View {
        ZStack {
            if let s = visible {
                HStack(spacing: 4) {
                    Text(s.emote.emoji).font(.system(size: 20)).rotationEffect(.degrees(wiggle))
                    Text(s.emote.label).font(.system(size: 14, weight: .heavy)).foregroundColor(UiColor.text).lineLimit(1)
                }
                .padding(.horizontal, 10).padding(.vertical, 4)
                .background(RoundedRectangle(cornerRadius: 16).fill(.white))
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(mine ? UiColor.primary : UiColor.accent, lineWidth: 2))
                .transition(.scale.combined(with: .opacity))
                .id(s.id)
            }
        }
        .onChange(of: show) { s in pop(s) }
        .onAppear { pop(show) }
    }

    private func pop(_ s: EmoteShow?) {
        guard let s else { return }
        withAnimation(.spring(response: 0.3, dampingFraction: 0.5)) { visible = s }
        wiggle = 18
        withAnimation(.interpolatingSpring(stiffness: 120, damping: 4)) { wiggle = 0 }
        DispatchQueue.main.asyncAfter(deadline: .now() + Emote.showSec) {
            if visible?.id == s.id { withAnimation(.easeOut(duration: 0.18)) { visible = nil } }
        }
    }
}

/// 💬 버튼: 누르면 이모지 4개 + 상대 이모지 끄기
struct EmoteButton: View {
    let myTurn: Bool
    let muted: Bool
    let onSend: (Emote) -> Void
    let onToggleMute: () -> Void
    /// 🎓 튜토리얼: 이 이모지를 반짝여 눌러 보게 함 (💬 버튼도 같이 통통)
    var highlight: Emote? = nil
    @State private var open = false
    @State private var coolUntil = Date.distantPast
    @State private var pulse = false

    var body: some View {
        Button { open = true } label: {
            Text("💬").font(.system(size: 18))
                .padding(.horizontal, 10).padding(.vertical, 4)
                .background(Capsule().fill(highlight != nil ? UiColor.gold : .white.opacity(0.75)))
                .scaleEffect(highlight != nil && pulse ? 1.12 : 1)
                .onAppear { withAnimation(.easeInOut(duration: 0.5).repeatForever(autoreverses: true)) { pulse = true } }
        }
        .buttonStyle(.plain)
        .popover(isPresented: $open) {
            // iOS 16.4 미만은 시트로 뜸
            if #available(iOS 16.4, *) { picker.presentationCompactAdaptation(.popover) } else { picker }
        }
    }

    private var picker: some View {
        TimelineView(.periodic(from: .now, by: 0.25)) { ctx in
            let cooling = ctx.date < coolUntil
            VStack(spacing: 8) {
                HStack(spacing: 6) {
                    ForEach(Emote.allCases, id: \.rawValue) { e in
                        // ⏰ 빨리빨리는 상대 차례에만
                        // 🎓 안내 중이면 고를 이모지만 누를 수 있고 금색 테두리로 반짝
                        let enabled = !cooling && !(e == .hurry && myTurn) && (highlight == nil || e == highlight)
                        let lit = e == highlight
                        Button {
                            open = false
                            coolUntil = Date().addingTimeInterval(Emote.cooldown)
                            onSend(e)
                        } label: {
                            VStack(spacing: 2) {
                                Text(e.emoji).font(.system(size: 26))
                                Text(e.label).font(.system(size: 11, weight: .bold)).foregroundColor(UiColor.text).lineLimit(1)
                            }
                            .padding(.horizontal, 8).padding(.vertical, 6)
                            .background(RoundedRectangle(cornerRadius: 14).fill(UiColor.bgTop))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(lit ? UiColor.gold : .clear, lineWidth: 3))
                            .scaleEffect(lit && pulse ? 1.1 : 1)
                        }
                        .buttonStyle(.plain)
                        .disabled(!enabled)
                        .opacity(enabled ? 1 : 0.35)
                    }
                }
                Button {
                    onToggleMute()
                    open = false
                } label: {
                    Text(muted
                         ? tr("🔈 상대 이모지 다시 보기", "🔈 Show opponent emotes", zh: "🔈 显示对手表情", hi: "🔈 विरोधी के इमोजी दिखाएँ", es: "🔈 Ver emojis del rival", fr: "🔈 Afficher les émojis adverses", ar: "🔈 إظهار رموز الخصم", de: "🔈 Gegner-Emojis zeigen", pt: "🔈 Mostrar emojis do rival", ru: "🔈 Показывать эмодзи соперника", ja: "🔈 相手のスタンプを表示", th: "🔈 แสดงอีโมจิของคู่แข่ง", vi: "🔈 Hiện biểu cảm đối thủ", id: "🔈 Tampilkan emoji lawan", tw: "🔈 顯示對手表情")
                         : tr("🔇 상대 이모지 끄기", "🔇 Mute opponent emotes", zh: "🔇 屏蔽对手表情", hi: "🔇 विरोधी के इमोजी बंद करें", es: "🔇 Silenciar emojis del rival", fr: "🔇 Masquer les émojis adverses", ar: "🔇 كتم رموز الخصم", de: "🔇 Gegner-Emojis ausblenden", pt: "🔇 Silenciar emojis do rival", ru: "🔇 Скрыть эмодзи соперника", ja: "🔇 相手のスタンプを非表示", th: "🔇 ปิดอีโมจิของคู่แข่ง", vi: "🔇 Tắt biểu cảm đối thủ", id: "🔇 Bisukan emoji lawan", tw: "🔇 封鎖對手表情"))
                        .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent)
                }
                .buttonStyle(.plain)
            }
            .padding(10)
        }
    }
}
