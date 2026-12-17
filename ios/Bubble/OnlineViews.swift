import BubbleCore
import SwiftUI

/// 계급 배지: 흙은 효과 없음, 높을수록 반짝이가 많고 다이아는 무지개빛 (안드로이드 RankBadge와 같은 단계)
struct RankBadge: View {
    let score: Int
    var large = false
    /// 있으면 계급 이름이 긴 언어(Kim cương hồng · Berlian Pink…)에서 글자를 줄여 이 폭 안에 다 보이게
    var fitWidth: CGFloat? = nil
    /// 계급표처럼 여러 배지를 나란히 보여줄 땐 모두 같은 글자 크기로 (이름은 빼지 않고, 그래도 길면 두 줄)
    var fixedSize: CGFloat? = nil

    /// 모든 계급 이름이 [width] 안에 한 줄로 들어가는 가장 큰 글자 크기 (최소 12)
    static func chartFontSize(width: CGFloat) -> CGFloat {
        let avail = width - 28 - 12
        var size: CGFloat = 18
        func fits(_ s: CGFloat) -> Bool {
            Tier.all.allSatisfy { t in
                ("\(t.emoji) \(t.label)" as NSString).size(withAttributes: [.font: UIFont.systemFont(ofSize: s, weight: .black)]).width <= avail
            }
        }
        while size > 12, !fits(size) { size -= 1 }
        return size
    }

    private var fontSize: CGFloat {
        if let fixed = fixedSize { return fixed }
        let base: CGFloat = large ? 18 : 12
        guard let fit = fitWidth else { return base }
        let label = "\(tier.emoji) \(tier.label)" as NSString
        let avail = fit - (large ? 28 : 16)
        var size = base
        while size > 11, label.size(withAttributes: [.font: UIFont.systemFont(ofSize: size, weight: .black)]).width > avail { size -= 1 }
        return size
    }

    private var rank: Rank { Rank.of(score) }
    /// 다이아·핑크다이아는 단계까지 ("💎💎 더블다이아")
    private var tier: Tier { Tier.of(score) }
    private var pink: Bool { rank == .pinkDiamond }

    private func colors(_ hue: Double) -> [Color] {
        switch rank {
        case .dirt: return [Color(hex: 0x9C7A5B), Color(hex: 0x7A5A3E)]
        case .copper: return [Color(hex: 0xF0A36B), Color(hex: 0xB8673A), Color(hex: 0xE38B52)]
        case .silver: return [Color(hex: 0xF4F6FA), Color(hex: 0xAEB6C4), Color(hex: 0xE2E6EE)]
        case .gold: return [Color(hex: 0xFFF1A8), Color(hex: 0xFFC02E), Color(hex: 0xE59A00)]
        case .ruby: return [Color(hex: 0xFF8FB0), Color(hex: 0xE0115F), Color(hex: 0x9B0B3F)]
        case .sapphire: return [Color(hex: 0x9AD7FF), Color(hex: 0x1F6FEB), Color(hex: 0x0B3D91)]
        case .diamond:
            return (0..<6).map { i in
                Color(hue: (hue + Double(i) * 50 / 360).truncatingRemainder(dividingBy: 1), saturation: 0.32, brightness: 1)
            }
        // 핑크다이아: 분홍 → 자홍 → 라벤더 사이를 물결치듯 흐르는 빛
        case .pinkDiamond:
            return (0..<6).map { i in pinkColor(hue, i) }
        }
    }

    private func pinkColor(_ hue: Double, _ i: Int) -> Color {
        let wave: Double = sin((hue + Double(i) / 6) * 2 * Double.pi)
        let h: Double = (312 + 34 * wave) / 360
        let sat: Double = 0.36 + 0.1 * Double(i % 2)
        return Color(hue: h, saturation: sat, brightness: 1)
    }

    private var textColor: Color {
        if pink { return Color(hex: 0x9C1060) }
        return [Rank.silver, .gold, .diamond].contains(rank) ? UiColor.text : .white
    }

    private var sparkleCount: Int { [0, 2, 4, 6, 8, 11, 16, 24][rank.rawValue] }

    var body: some View {
        TimelineView(.animation) { tl in
            content(tl.date.timeIntervalSinceReferenceDate)
        }
        // 반짝이 Canvas가 남는 공간을 다 차지하지 않게 글자 크기에 맞춤
        .fixedSize()
    }

    @ViewBuilder
    private func content(_ time: Double) -> some View {
        let hue: Double = (time / 4).truncatingRemainder(dividingBy: 1)
        let glow: Double = 0.7 + 0.3 * sin(time * 2 * Double.pi / 1.8)
        ZStack {
            label(time, hue, glow)
            if sparkleCount > 0 { sparkles(time, hue) }
            if pink { pinkRing(time, glow) }
        }
    }

    private func label(_ time: Double, _ hue: Double, _ glow: Double) -> some View {
        let cs = colors(hue)
        let shadowColor: Color = rank.rawValue >= 3 ? cs[1].opacity(pink ? 0.9 * glow : 0.6) : .clear
        let radius = CGFloat(max(0, rank.rawValue - 2) * 2)
        return Text("\(tier.emoji) \(tier.label)")
            .font(.system(size: fontSize, weight: .black))
            .foregroundColor(textColor)
            .lineLimit(fixedSize == nil ? 1 : 2)
            .multilineTextAlignment(.center)
            .fixedSize(horizontal: fixedSize == nil, vertical: true)
            .padding(.horizontal, large ? 14 : 8).padding(.vertical, large ? 6 : 2)
            .background(Capsule().fill(LinearGradient(colors: cs, startPoint: .topLeading, endPoint: .bottomTrailing)))
            .overlay { if pink { shineBands(time) } }
            .shadow(color: shadowColor, radius: radius)
    }

    /// 핑크다이아: 빛 줄기 두 개가 배지를 훑고 지나감
    private func shineBands(_ time: Double) -> some View {
        GeometryReader { geo in
            ForEach(0..<2, id: \.self) { k in
                shineBand(time, k, geo.size)
            }
        }
        .clipShape(Capsule())
        .allowsHitTesting(false)
    }

    private func shineBand(_ time: Double, _ k: Int, _ size: CGSize) -> some View {
        let p: Double = (time / 1.6 + Double(k) * 0.5).truncatingRemainder(dividingBy: 1)
        let x: CGFloat = CGFloat(p * 1.8 - 0.4) * size.width - size.height * 0.7
        return LinearGradient(colors: [.clear, .white.opacity(0.75), .clear], startPoint: .leading, endPoint: .trailing)
            .frame(width: size.height * 1.4)
            .rotationEffect(.degrees(20))
            .offset(x: x)
    }

    private func sparkleColor(_ i: Int, _ hue: Double) -> Color {
        if pink { return [Color(hex: 0xFF5FB4), .white, Color(hex: 0xFFB8E2), Color(hex: 0xE6A8FF)][i % 4] }
        if rank == .diamond {
            return Color(hue: (hue + Double(i) * 47 / 360).truncatingRemainder(dividingBy: 1), saturation: 0.5, brightness: 1)
        }
        return rank.rawValue >= 3 ? Color(hex: 0xFFF4B0) : .white
    }

    private func sparkles(_ time: Double, _ hue: Double) -> some View {
        Canvas { ctx, size in
            var g = SeededRandom(seed: UInt64(rank.rawValue * 31 + 7))
            for i in 0..<sparkleCount {
                let sx = g.next(), sy = g.next(), ph = g.next()
                let p: Double = (time / 1.3 + Double(ph)).truncatingRemainder(dividingBy: 1)
                let a: Double = sin(p * Double.pi)
                // 반짝이는 배지 테두리 바깥(위·아래·양 끝)에만: 글자를 덮지 않게
                let edge: CGFloat = large ? 9 : 6
                let pos: CGPoint
                switch i % 3 {
                case 0: pos = CGPoint(x: sx < 0.5 ? -edge * (0.6 + sy * 0.6) : size.width + edge * (0.6 + sy * 0.6), y: size.height * (0.2 + ph * 0.6))
                case 1: pos = CGPoint(x: (sx * 1.1 - 0.05) * size.width, y: -edge * (0.5 + sy * 0.7))
                default: pos = CGPoint(x: (sx * 1.1 - 0.05) * size.width, y: size.height + edge * (0.5 + sy * 0.7))
                }
                let r: CGFloat = (large ? 7 : 4.5) * CGFloat(0.4 + a * 0.8)
                // 핑크다이아는 셋 중 하나가 하트
                let path = pink && i % 3 == 0 ? heartPath(pos, r * 0.75) : sparklePath(pos, r)
                ctx.fill(path, with: .color(sparkleColor(i, hue).opacity(a)))
            }
        }
        .allowsHitTesting(false)
    }

    /// 핑크다이아 전용: 숨쉬는 빛 고리 + 배지 둘레를 도는 별빛·하트
    private func pinkRing(_ time: Double, _ glow: Double) -> some View {
        Canvas { ctx, size in
            let grow: CGFloat = 1 + CGFloat(glow) * 0.12
            // 고리는 배지보다 조금만 크게 (긴 이름에서도 옆 글자·아래 줄을 덮지 않게)
            let w: CGFloat = size.width + (large ? 14 : 8) * grow
            let h: CGFloat = size.height * 1.4 * grow
            let rect = CGRect(x: (size.width - w) / 2, y: (size.height - h) / 2, width: w, height: h)
            let ringColors = [Color(hex: 0xFF6FBF), Color(hex: 0xFFD1EC), Color(hex: 0xD9A3FF), Color(hex: 0xFF6FBF)]
            let shading = GraphicsContext.Shading.linearGradient(
                Gradient(colors: ringColors),
                startPoint: CGPoint(x: rect.minX, y: rect.minY), endPoint: CGPoint(x: rect.maxX, y: rect.maxY))
            ctx.stroke(Path(roundedRect: rect, cornerRadius: h / 2), with: shading, style: StrokeStyle(lineWidth: large ? 2.5 : 1.6))
            let orbitColors = [Color.white, Color(hex: 0xFF8FCF), Color(hex: 0xE6B8FF)]
            let r: CGFloat = large ? 5.5 : 3.5
            for i in 0..<6 {
                let ang: Double = (time / 1.3 + Double(i) / 6) * 2 * Double.pi
                let pos = CGPoint(x: size.width / 2 + CGFloat(cos(ang)) * (size.width / 2 + 6),
                                  y: size.height / 2 + CGFloat(sin(ang)) * (size.height / 2 + 7))
                let path = i % 2 == 0 ? sparklePath(pos, r) : heartPath(pos, r * 0.7)
                ctx.fill(path, with: .color(orbitColors[i % 3]))
            }
        }
        .opacity(0.45 + 0.55 * glow)
        .allowsHitTesting(false)
    }
}

/// 매칭 기다리는 화면: 경과 시간 + "N초 안에 상대가 없으면 AI(보통)"
struct MatchingView: View {
    let startedAt: Date
    let onCancel: () -> Void

    var body: some View {
        TimelineView(.periodic(from: .now, by: 0.5)) { tl in
            let sec = Int(tl.date.timeIntervalSince(startedAt))
            let left = max(0, Int(OnlineService.matchTimeout) - sec)
            let swing = sin(tl.date.timeIntervalSinceReferenceDate * 2 * .pi / 1.3)
            VStack(spacing: 14) {
                Spacer()
                HStack {
                    Critter(side: .cat).frame(width: 110, height: 110).offset(x: swing * 14, y: -abs(swing) * 12)
                    Text("VS").font(.system(size: 30, weight: .black)).foregroundColor(UiColor.accent)
                    Critter(side: .hamster).frame(width: 110, height: 110).offset(x: -swing * 14, y: -abs(swing) * 12)
                }
                Text(t("상대를 찾고 있어요") + String(repeating: ".", count: sec % 4))
                    .font(.system(size: 22, weight: .bold)).foregroundColor(UiColor.text)
                Text(String(format: "%d:%02d", sec / 60, sec % 60)).foregroundColor(UiColor.text.opacity(0.7))
                Text(tr("\(left)초 안에 상대가 없으면 🤖 AI(보통)와 대결해요", "No opponent in \(left)s? You'll face 🤖 AI (Normal)",
                        zh: "\(left) 秒内没有对手，将与 🤖 AI（普通）对战", hi: "\(left) सेकंड में विरोधी नहीं मिला तो 🤖 AI (सामान्य) से मुकाबला", es: "¿Sin rival en \(left) s? Jugarás contra 🤖 IA (Normal)",
                        fr: "Pas d’adversaire dans \(left) s ? Tu affronteras 🤖 l’IA (Normal)", ar: "إذا لم يوجد خصم خلال \(left) ث ستواجه 🤖 الذكاء الاصطناعي (عادي)", de: "Kein Gegner in \(left) s? Dann spielst du gegen 🤖 KI (Normal)",
                        pt: "Sem rival em \(left) s? Você enfrentará 🤖 IA (Normal)", ru: "Нет соперника за \(left) с? Сыграете с 🤖 ИИ (Нормально)",
                        ja: "\(left)秒以内に相手がいなければ 🤖 AI（ふつう）と対戦します", th: "ไม่มีคู่แข่งใน \(left) วิ? จะเจอ 🤖 AI (ปกติ)", vi: "Không có đối thủ trong \(left)s? Bạn sẽ đấu 🤖 AI (Thường)", id: "Tak ada lawan dalam \(left) dtk? Kamu akan lawan 🤖 AI (Normal)", tw: "\(left) 秒內沒有對手，將與 🤖 AI（普通）對戰"))
                    .font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.accent).multilineTextAlignment(.center)
                Text(tr("🔁 AI와 두는 동안에도 10분까지 사람 상대를 계속 찾아요", "🔁 We'll keep looking for a real opponent for up to 10 min while you play the AI",
                        zh: "🔁 和 AI 对战时，也会继续寻找真人对手，最长 10 分钟", hi: "🔁 AI से खेलते समय भी 10 मिनट तक असली विरोधी खोजते रहेंगे", es: "🔁 Mientras juegas con la IA, seguimos buscando un rival real hasta 10 min",
                        fr: "🔁 Pendant ta partie contre l’IA, on cherche encore un vrai adversaire jusqu’à 10 min", ar: "🔁 أثناء لعبك مع الذكاء الاصطناعي نواصل البحث عن خصم حقيقي حتى 10 دقائق", de: "🔁 Während du gegen die KI spielst, suchen wir bis zu 10 Min. weiter nach einem echten Gegner",
                        pt: "🔁 Enquanto você joga com a IA, seguimos procurando um rival real por até 10 min", ru: "🔁 Пока вы играете с ИИ, мы ещё до 10 минут ищем живого соперника",
                        ja: "🔁 AIと対戦している間も、最大10分まで人の相手をさがし続けます", th: "🔁 ระหว่างเล่นกับ AI เราจะหาคู่แข่งตัวจริงต่อได้ถึง 10 นาที",
                        vi: "🔁 Trong lúc bạn đấu AI, chúng tôi vẫn tìm đối thủ thật tới 10 phút", id: "🔁 Selagi kamu lawan AI, kami terus cari lawan sungguhan hingga 10 menit", tw: "🔁 和 AI 對戰時，也會繼續尋找真人對手，最長 10 分鐘"))
                    .font(.system(size: 13)).foregroundColor(UiColor.text.opacity(0.75)).multilineTextAlignment(.center)
                Button(t("매칭 취소"), action: onCancel)
                    .foregroundColor(UiColor.text)
                    .padding(.horizontal, 22).padding(.vertical, 10)
                    .overlay(Capsule().stroke(UiColor.text.opacity(0.4)))
                    .padding(.top, 18)
                Spacer()
            }
            .padding(24)
        }
    }
}

/// 친구 대전: 대전 링크를 보내고 친구를 기다리는 화면
struct FriendWaitView: View {
    let code: String?
    let startedAt: Date
    let onCancel: () -> Void
    @State private var copied = false

    private func shareText(_ c: String) -> String {
        let link = OnlineService.battleLink(c)
        return tr("Bubble 냥햄대전에서 나랑 한 판 붙자! ⚔️🐱🐹\n대전 코드: \(c)\n\(link)",
                  "Battle me in Bubble: Cats vs Hamsters! ⚔️🐱🐹\nBattle code: \(c)\n\(link)",
                  zh: "来 Bubble 猫咪大战仓鼠和我对战吧！⚔️🐱🐹\n对战码：\(c)\n\(link)",
                  hi: "Bubble: बिल्ली बनाम हैम्स्टर में मुझसे मुकाबला करो! ⚔️🐱🐹\nमुकाबला कोड: \(c)\n\(link)", es: "¡Juega una partida conmigo en Bubble! ⚔️🐱🐹\nCódigo: \(c)\n\(link)",
                  fr: "Viens m’affronter dans Bubble ! ⚔️🐱🐹\nCode : \(c)\n\(link)",
                  ar: "نازلني في Bubble: القطط ضد الهامستر! ⚔️🐱🐹\nرمز المباراة: \(c)\n\(link)", de: "Spiel eine Runde Bubble gegen mich! ⚔️🐱🐹\nCode: \(c)\n\(link)",
                  pt: "Jogue uma partida de Bubble comigo! ⚔️🐱🐹\nCódigo: \(c)\n\(link)",
                  ru: "Сразись со мной в Bubble! ⚔️🐱🐹\nКод боя: \(c)\n\(link)",
                  ja: "Bubble で一緒に対戦しよう！⚔️🐱🐹\n対戦コード：\(c)\n\(link)", th: "มาแข่งกับฉันใน Bubble: แมว vs แฮมสเตอร์! ⚔️🐱🐹\nรหัสแข่ง: \(c)\n\(link)", vi: "Đấu với mình trong Bubble: Mèo vs Hamster! ⚔️🐱🐹\nMã trận: \(c)\n\(link)", id: "Lawan aku di Bubble: Kucing vs Hamster! ⚔️🐱🐹\nKode tanding: \(c)\n\(link)", tw: "來 Bubble 貓咪大戰倉鼠和我對戰吧！⚔️🐱🐹\n對戰碼：\(c)\n\(link)")
    }

    var body: some View {
        TimelineView(.periodic(from: .now, by: 1)) { tl in
            let sec = Int(tl.date.timeIntervalSince(startedAt))
            let left = max(0, Int(OnlineService.friendWait) - sec)
            let swing = sin(tl.date.timeIntervalSinceReferenceDate * 2 * .pi / 1.3)
            VStack(spacing: 14) {
                Spacer()
                HStack {
                    Critter(side: .cat).frame(width: 96, height: 96).offset(x: swing * 10)
                    Text("👫").font(.system(size: 34))
                    Critter(side: .hamster).frame(width: 96, height: 96).offset(x: -swing * 10)
                }
                if let code {
                    Text(tr("친구에게 링크를 보내 주세요", "Send this link to a friend", zh: "把链接发给朋友", hi: "यह लिंक दोस्त को भेजें", es: "Envía este enlace a un amigo",
                            fr: "Envoie ce lien à un ami", ar: "أرسل هذا الرابط إلى صديق", de: "Schick diesen Link an einen Freund", pt: "Envie este link para um amigo",
                            ru: "Отправьте ссылку другу", ja: "友だちにリンクを送ってください", th: "ส่งลิงก์นี้ให้เพื่อน", vi: "Gửi link này cho bạn bè", id: "Kirim link ini ke teman", tw: "把連結發給朋友"))
                        .font(.system(size: 20, weight: .bold)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                    Text(code).font(.system(size: 32, weight: .black)).kerning(4).foregroundColor(UiColor.primaryDark)
                        .padding(.horizontal, 18).padding(.vertical, 8)
                        .background(RoundedRectangle(cornerRadius: 14).fill(.white))
                    ShareLink(item: shareText(code)) {
                        Text(tr("💬 링크 보내기", "💬 Send link", zh: "💬 发送链接", hi: "💬 लिंक भेजें", es: "💬 Enviar enlace", fr: "💬 Envoyer le lien",
                                ar: "💬 إرسال الرابط", de: "💬 Link senden", pt: "💬 Enviar link", ru: "💬 Отправить ссылку", ja: "💬 リンクを送る", th: "💬 ส่งลิงก์", vi: "💬 Gửi link", id: "💬 Kirim link", tw: "💬 發送連結"))
                            .font(.system(size: 16, weight: .bold)).foregroundColor(.white)
                            .padding(.horizontal, 22).padding(.vertical, 12)
                            .background(Capsule().fill(UiColor.accent))
                    }
                    .simultaneousGesture(TapGesture().onEnded { Track.share("battle_link") })
                    Button(copied ? t("✅ 링크를 복사했어요")
                           : tr("🔗 링크 복사", "🔗 Copy link", zh: "🔗 复制链接", hi: "🔗 लिंक कॉपी करें", es: "🔗 Copiar enlace", fr: "🔗 Copier le lien",
                                ar: "🔗 نسخ الرابط", de: "🔗 Link kopieren", pt: "🔗 Copiar link", ru: "🔗 Скопировать ссылку", ja: "🔗 リンクをコピー", th: "🔗 คัดลอกลิงก์", vi: "🔗 Sao chép link", id: "🔗 Salin link", tw: "🔗 複製連結")) {
                        UIPasteboard.general.string = OnlineService.battleLink(code)
                        copied = true
                    }
                    .font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.accent)
                    Text(tr("친구를 기다리는 중", "Waiting for your friend", zh: "正在等待朋友", hi: "दोस्त का इंतज़ार", es: "Esperando a tu amigo",
                            fr: "En attente de ton ami", ar: "بانتظار صديقك", de: "Warte auf deinen Freund", pt: "Esperando seu amigo", ru: "Ждём друга",
                            ja: "友だちを待っています", th: "รอเพื่อนอยู่", vi: "Đang chờ bạn bè", id: "Menunggu temanmu", tw: "正在等待朋友") + String(repeating: ".", count: sec % 4)
                         + String(format: "  %d:%02d", left / 60, left % 60))
                        .foregroundColor(UiColor.text.opacity(0.75))
                    Text(tr("승리 +\(Shop.friendWinPoints)점 · 패배 -\(Shop.friendLosePoints)점\n같은 친구와는 하루 \(Shop.friendRatedPerDay)판까지 점수가 걸려요",
                            "Win +\(Shop.friendWinPoints) · Lose -\(Shop.friendLosePoints)\nOnly \(Shop.friendRatedPerDay) scored games per friend per day",
                            zh: "胜 +\(Shop.friendWinPoints) · 负 -\(Shop.friendLosePoints)\n同一好友每天最多 \(Shop.friendRatedPerDay) 局计分",
                            hi: "जीत +\(Shop.friendWinPoints) · हार -\(Shop.friendLosePoints)\nहर दोस्त के साथ दिन में सिर्फ़ \(Shop.friendRatedPerDay) अंकों वाले गेम", es: "Gana +\(Shop.friendWinPoints) · Pierde -\(Shop.friendLosePoints)\nSolo \(Shop.friendRatedPerDay) partidas con puntos por amigo al día",
                            fr: "Victoire +\(Shop.friendWinPoints) · Défaite -\(Shop.friendLosePoints)\n\(Shop.friendRatedPerDay) parties notées max. par ami et par jour",
                            ar: "فوز +\(Shop.friendWinPoints) · خسارة -\(Shop.friendLosePoints)\n\(Shop.friendRatedPerDay) مباريات بنقاط فقط مع كل صديق يوميًا", de: "Sieg +\(Shop.friendWinPoints) · Niederlage -\(Shop.friendLosePoints)\nNur \(Shop.friendRatedPerDay) gewertete Partien pro Freund und Tag",
                            pt: "Vitória +\(Shop.friendWinPoints) · Derrota -\(Shop.friendLosePoints)\nSó \(Shop.friendRatedPerDay) partidas valendo pontos por amigo por dia",
                            ru: "Победа +\(Shop.friendWinPoints) · Поражение -\(Shop.friendLosePoints)\nНе больше \(Shop.friendRatedPerDay) игр на очки с одним другом в день",
                            ja: "勝ち +\(Shop.friendWinPoints)点 · 負け -\(Shop.friendLosePoints)点\n同じ友だちとは1日\(Shop.friendRatedPerDay)戦まで点数がかかります", th: "ชนะ +\(Shop.friendWinPoints) · แพ้ -\(Shop.friendLosePoints)\nนับแต้มได้แค่ \(Shop.friendRatedPerDay) เกมต่อเพื่อนต่อวัน", vi: "Thắng +\(Shop.friendWinPoints) · Thua -\(Shop.friendLosePoints)\nChỉ \(Shop.friendRatedPerDay) trận tính điểm mỗi bạn mỗi ngày", id: "Menang +\(Shop.friendWinPoints) · Kalah -\(Shop.friendLosePoints)\nHanya \(Shop.friendRatedPerDay) laga berpoin per teman per hari", tw: "勝 +\(Shop.friendWinPoints) · 負 -\(Shop.friendLosePoints)\n同一好友每天最多 \(Shop.friendRatedPerDay) 局計分"))
                        .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent).multilineTextAlignment(.center)
                } else {
                    ProgressView()
                    Text(tr("대전방을 만드는 중…", "Creating a room…", zh: "正在创建房间…", hi: "कमरा बन रहा है…", es: "Creando sala…", fr: "Création de la salle…",
                            ar: "جارٍ إنشاء الغرفة…", de: "Raum wird erstellt…", pt: "Criando sala…", ru: "Создаём комнату…", ja: "ルームを作成中…", th: "กำลังสร้างห้อง…", vi: "Đang tạo phòng…", id: "Membuat ruang…", tw: "正在建立房間…"))
                        .foregroundColor(UiColor.text)
                }
                Button(t("취소"), action: onCancel)
                    .foregroundColor(UiColor.text)
                    .padding(.horizontal, 22).padding(.vertical, 10)
                    .overlay(Capsule().stroke(UiColor.text.opacity(0.4)))
                    .padding(.top, 18)
                Spacer()
            }
            .padding(24)
        }
    }
}

/// "KR" → 🇰🇷
func flag(_ code: String?) -> String {
    guard let c = code?.uppercased(), c.count == 2, c.allSatisfy({ $0.isASCII && $0.isLetter }) else { return "🌐" }
    return c.unicodeScalars.compactMap { UnicodeScalar(0x1F1E6 + $0.value - 65) }.map { String($0) }.joined()
}

func countryName(_ code: String?) -> String {
    guard let c = code else { return "" }
    return Locale(identifier: LangStore.shared.code.rawValue).localizedString(forRegionCode: c) ?? c
}

/// 매칭 직후 3초 VS 소개 (나라·계급)
struct VsIntro: View {
    @ObservedObject var game: OnlineGame
    let onClose: () -> Void

    var body: some View {
        ZStack {
            Color(hex: 0x201530, alpha: 0.94).ignoresSafeArea()
            VStack(spacing: 20) {
                Text(game.fallbackAi
                     ? tr("상대를 찾지 못해 🤖 AI(보통)와 대결해요", "No opponent found, so you'll face 🤖 AI (Normal)",
                          zh: "没有找到对手，将与 🤖 AI（普通）对战", hi: "विरोधी नहीं मिला, इसलिए 🤖 AI (सामान्य) से मुकाबला", es: "No hubo rival, así que juegas contra 🤖 IA (Normal)",
                          fr: "Aucun adversaire trouvé : tu affrontes 🤖 l’IA (Normal)", ar: "لم يُعثر على خصم، لذا ستواجه 🤖 الذكاء الاصطناعي (عادي)", de: "Kein Gegner gefunden, du spielst gegen 🤖 KI (Normal)",
                          pt: "Nenhum rival encontrado, você vai enfrentar 🤖 IA (Normal)", ru: "Соперник не найден — играете с 🤖 ИИ (Нормально)",
                          ja: "相手が見つからなかったので 🤖 AI（ふつう）と対戦します", th: "ไม่เจอคู่แข่ง จะได้เจอ 🤖 AI (ปกติ)", vi: "Không tìm thấy đối thủ nên bạn sẽ đấu 🤖 AI (Thường)", id: "Lawan tak ditemukan, jadi kamu lawan 🤖 AI (Normal)", tw: "沒有找到對手，將與 🤖 AI（普通）對戰")
                     : game.isFriend
                     ? tr("👫 친구와 대전!", "👫 Friend battle!", zh: "👫 好友对战！", hi: "👫 दोस्त से मुकाबला!", es: "👫 ¡Duelo entre amigos!", fr: "👫 Duel entre amis !",
                          ar: "👫 مباراة صديق!", de: "👫 Freundesduell!", pt: "👫 Duelo entre amigos!", ru: "👫 Бой с другом!", ja: "👫 友だちと対戦！", th: "👫 แข่งกับเพื่อน!", vi: "👫 Đấu bạn bè!", id: "👫 Tanding teman!", tw: "👫 好友對戰！")
                     : t("⚔️ 매칭 완료!"))
                    .font(.system(size: 22, weight: .black)).foregroundColor(.white).multilineTextAlignment(.center)
                if game.fallbackAi {
                    Text(tr("😌 이 판은 져도 감점 없어요", "😌 No points lost even if you lose this one", zh: "😌 这局输了也不扣分", hi: "😌 यह गेम हारने पर भी अंक नहीं कटेंगे", es: "😌 Si pierdes esta, no pierdes puntos", fr: "😌 Même en cas de défaite, tu ne perds pas de points", ar: "😌 لن تخسر نقاطًا حتى لو خسرت هذه المباراة", de: "😌 Auch bei einer Niederlage verlierst du keine Punkte", pt: "😌 Mesmo perdendo esta, você não perde pontos", ru: "😌 Даже при поражении очки не снимут", ja: "😌 この対戦は負けても減点なし", th: "😌 แพ้ตานี้ก็ไม่เสียแต้ม", vi: "😌 Thua trận này cũng không bị trừ điểm", id: "😌 Kalah di laga ini pun poin tidak berkurang", tw: "😌 這局輸了也不扣分"))
                        .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.gold).multilineTextAlignment(.center)
                    Text(tr("🔁 그동안에도 사람 상대를 찾아요. 찾으면 이 판은 점수 없이 끝나고 바로 넘어가요",
                            "🔁 Still searching meanwhile. If someone shows up, this game ends with no score change and you jump in",
                            zh: "🔁 期间仍在寻找真人。找到后本局不计分结束并立即切换", hi: "🔁 इस बीच भी खोज जारी है। कोई मिला तो यह गेम बिना अंकों के खत्म होकर सीधे वहाँ चले जाएँगे", es: "🔁 Seguimos buscando. Si aparece alguien, esta partida termina sin puntos y entras",
                            fr: "🔁 On continue de chercher. Si quelqu’un arrive, cette partie s’arrête sans points et tu le rejoins", ar: "🔁 نواصل البحث. إذا ظهر أحد تنتهي هذه المباراة بلا نقاط وتنتقل إليه", de: "🔁 Wir suchen weiter. Kommt jemand, endet diese Partie ohne Punkte und du wechselst",
                            pt: "🔁 Seguimos procurando. Se alguém aparecer, esta partida termina sem pontos e você entra", ru: "🔁 Поиск продолжается. Если кто-то найдётся, эта игра закончится без очков и вы перейдёте к нему",
                            ja: "🔁 その間も人をさがします。見つかったらこの対戦は点数なしで終わり、すぐ移ります", th: "🔁 ระหว่างนี้ยังหาคนอยู่ ถ้าเจอ เกมนี้จะจบแบบไม่นับแต้มแล้วย้ายไปทันที",
                            vi: "🔁 Vẫn đang tìm. Nếu có người, trận này kết thúc không tính điểm và bạn vào ngay", id: "🔁 Tetap mencari. Jika ada orang, laga ini selesai tanpa poin dan kamu langsung pindah", tw: "🔁 期間仍在尋找真人。找到後本局不計分結束並立即切換"))
                        .font(.system(size: 13)).foregroundColor(.white.opacity(0.8)).multilineTextAlignment(.center)
                    Text(tr("⏱ 사람 찾기가 끝나면 (10분이 지나거나 멈추면) 다음 판부터는 감점돼요", "⏱ Once the search ends (after 10 min or if you stop it), losses cost points again from the next game", zh: "⏱ 寻找结束后（10 分钟到了或手动停止），从下一局起输了会扣分", hi: "⏱ खोज खत्म होने पर (10 मिनट बाद या रोकने पर) अगले गेम से हार पर अंक कटेंगे", es: "⏱ Cuando termine la búsqueda (a los 10 min o si la detienes), desde la siguiente partida perder resta puntos", fr: "⏱ Une fois la recherche terminée (après 10 min ou si tu l’arrêtes), perdre coûte des points dès la partie suivante", ar: "⏱ عند انتهاء البحث (بعد 10 دقائق أو إذا أوقفته) ستُخصم النقاط عند الخسارة بدءًا من المباراة التالية", de: "⏱ Endet die Suche (nach 10 Min. oder wenn du sie stoppst), kosten Niederlagen ab der nächsten Partie wieder Punkte", pt: "⏱ Quando a busca terminar (após 10 min ou se você parar), perder tira pontos a partir da próxima partida", ru: "⏱ Когда поиск закончится (через 10 мин или если остановить), со следующей игры за поражение снова снимаются очки", ja: "⏱ さがすのが終わったら（10分たつか止めたら）、次の対戦から負けると減点されます", th: "⏱ เมื่อเลิกหา (ครบ 10 นาทีหรือกดหยุด) ตั้งแต่เกมถัดไปแพ้จะเสียแต้ม", vi: "⏱ Khi ngừng tìm (sau 10 phút hoặc khi bạn dừng), từ trận sau thua sẽ bị trừ điểm", id: "⏱ Setelah pencarian selesai (10 menit atau kamu hentikan), mulai laga berikutnya kalah akan mengurangi poin", tw: "⏱ 尋找結束後（10 分鐘到了或手動停止），從下一局起輸了會扣分"))
                        .font(.system(size: 12)).foregroundColor(.white.opacity(0.7)).multilineTextAlignment(.center)
                }
                HStack(spacing: 10) {
                    card(game.mySide, game.mySkin.shownSkin, game.myName, game.myCountry, game.myScore, ai: false, land: game.myLand)
                    Text("VS").font(.system(size: 30, weight: .black)).foregroundColor(UiColor.gold)
                    card(game.mySide.opponent, game.opponentSkin.shownSkin, game.opponentName, game.opponentCountry, game.opponentScore, ai: game.isAi, land: game.opponentLand)
                }
                // 👑 레드카펫이 카드 아래로 이어지는 자리
                .padding(.bottom, game.mySkin == .crown || game.opponentSkin == .crown ? 36 : 0)
                .fixedSize(horizontal: false, vertical: true)
                // 🚩 독립 햄스터 입장
                if game.myLand || game.opponentLand {
                    LandVsNotice(text: game.myLand && game.opponentLand
                        ? tr("🚩 독립 햄스터끼리의 대결!", "🚩 Free Hamster vs Free Hamster!", zh: "🚩 独立仓鼠之间的对决！", hi: "🚩 आज़ाद हैम्स्टर बनाम आज़ाद हैम्स्टर!", es: "🚩 ¡Hámster libre contra hámster libre!",
                             fr: "🚩 Hamster libre contre hamster libre !", ar: "🚩 هامستر حر ضد هامستر حر!", de: "🚩 Freier Hamster gegen freien Hamster!", pt: "🚩 Hamster livre contra hamster livre!", ru: "🚩 Свободный хомяк против свободного!", ja: "🚩 独立ハムスターどうしの対決！", th: "🚩 แฮมสเตอร์อิสระ vs แฮมสเตอร์อิสระ!", vi: "🚩 Hamster Độc lập vs Hamster Độc lập!", id: "🚩 Hamster Merdeka vs Hamster Merdeka!", tw: "🚩 獨立倉鼠之間的對決！")
                        : game.opponentLand
                        ? tr("🚩 독립 햄스터와 만났어요!", "🚩 You've met a Free Hamster!", zh: "🚩 遇到了独立仓鼠！", hi: "🚩 आपका सामना एक आज़ाद हैम्स्टर से है!", es: "🚩 ¡Te enfrentas a un hámster libre!",
                             fr: "🚩 Tu affrontes un hamster libre !", ar: "🚩 قابلت هامستر حرًّا!", de: "🚩 Du triffst einen freien Hamster!", pt: "🚩 Você encontrou um hamster livre!", ru: "🚩 Вам попался свободный хомяк!", ja: "🚩 独立ハムスターに出会った！", th: "🚩 คุณเจอแฮมสเตอร์อิสระ!", vi: "🚩 Bạn gặp một Hamster Độc lập!", id: "🚩 Kamu bertemu Hamster Merdeka!", tw: "🚩 遇到了獨立倉鼠！")
                        : tr("🚩 독립 햄스터 입장!", "🚩 A Free Hamster enters!", zh: "🚩 独立仓鼠入场！", hi: "🚩 एक आज़ाद हैम्स्टर आया!", es: "🚩 ¡Entra un hámster libre!",
                             fr: "🚩 Un hamster libre entre en scène !", ar: "🚩 دخل هامستر حر!", de: "🚩 Ein freier Hamster betritt die Arena!", pt: "🚩 Um hamster livre entrou!", ru: "🚩 Выходит свободный хомяк!", ja: "🚩 独立ハムスター入場！", th: "🚩 แฮมสเตอร์อิสระมาแล้ว!", vi: "🚩 Hamster Độc lập ra sân!", id: "🚩 Hamster Merdeka masuk!", tw: "🚩 獨立倉鼠入場！"))
                }
                // 동물(시간 줄이기)을 썼으면 크게 알려줌
                if let a = game.opponentClock {
                    notice(tr("⏱ 상대가 \(a.label)을(를) 썼어요! 내 턴이 \(a.opponentTurnSec)초로 줄어요", "⏱ Your rival used a \(a.label)! Your turn is \(a.opponentTurnSec)s",
                              zh: "⏱ 对手用了\(a.label)！你的回合缩短为 \(a.opponentTurnSec) 秒", hi: "⏱ विरोधी ने \(a.label) इस्तेमाल किया! आपकी बारी \(a.opponentTurnSec) सेकंड", es: "⏱ ¡Tu rival usó \(a.label)! Tu turno dura \(a.opponentTurnSec) s",
                              fr: "⏱ Ton adversaire a utilisé \(a.label) ! Ton tour dure \(a.opponentTurnSec) s", ar: "⏱ استخدم خصمك \(a.label)! دورك \(a.opponentTurnSec) ث", de: "⏱ Dein Gegner nutzt \(a.label)! Dein Zug: \(a.opponentTurnSec) s",
                              pt: "⏱ Seu rival usou \(a.label)! Seu turno tem \(a.opponentTurnSec) s", ru: "⏱ Соперник использовал: \(a.label)! Ваш ход — \(a.opponentTurnSec) с",
                              ja: "⏱ 相手が\(a.label)を使った！自分のターンは\(a.opponentTurnSec)秒", th: "⏱ คู่แข่งใช้ \(a.label)! ตาของคุณเหลือ \(a.opponentTurnSec) วิ", vi: "⏱ Đối thủ dùng \(a.label)! Lượt của bạn còn \(a.opponentTurnSec)s", id: "⏱ Lawan memakai \(a.label)! Giliranmu \(a.opponentTurnSec) dtk", tw: "⏱ 對手用了\(a.label)！你的回合縮短為 \(a.opponentTurnSec) 秒"), UiColor.danger)
                }
                if let a = game.myClock {
                    notice(tr("✨ 내 \(a.label) 효과! 상대 턴 \(a.opponentTurnSec)초", "✨ Your \(a.label): rival's turn is \(a.opponentTurnSec)s",
                              zh: "✨ 我的\(a.label)效果！对手回合 \(a.opponentTurnSec) 秒", hi: "✨ आपका \(a.label): विरोधी की बारी \(a.opponentTurnSec) सेकंड", es: "✨ Tu \(a.label): el turno rival dura \(a.opponentTurnSec) s",
                              fr: "✨ Ton \(a.label) : tour adverse \(a.opponentTurnSec) s", ar: "✨ \(a.label) الخاص بك: دور الخصم \(a.opponentTurnSec) ث", de: "✨ Dein \(a.label): Gegnerzug \(a.opponentTurnSec) s",
                              pt: "✨ Seu \(a.label): turno do rival \(a.opponentTurnSec) s", ru: "✨ Ваш \(a.label): ход соперника \(a.opponentTurnSec) с",
                              ja: "✨ 自分の\(a.label)効果！相手のターン\(a.opponentTurnSec)秒", th: "✨ \(a.label) ของคุณ: ตาของคู่แข่งเหลือ \(a.opponentTurnSec) วิ", vi: "✨ \(a.label) của bạn: lượt đối thủ còn \(a.opponentTurnSec)s", id: "✨ \(a.label) milikmu: giliran lawan \(a.opponentTurnSec) dtk", tw: "✨ 我的\(a.label)效果！對手回合 \(a.opponentTurnSec) 秒"), UiColor.accent)
                }
                morphKnightNotices
                rabbitNotices
            }
            .padding(20)
        }
        .onTapGesture(perform: onClose)
        // ⚔️ 매칭 성공 효과음
        .onAppear { Music.shared.sfx(.match) }
    }

    /// 🎭 변신 결과 · 🛡️ 오늘 기사의 방패가 남았는지
    @ViewBuilder private var morphKnightNotices: some View {
        if game.myMorph {
            notice(tr("🎭 첫 수를 두면 펑! 무엇으로 변신할까?", "🎭 Make your first move and — poof! What will you become?",
                      zh: "🎭 走完第一步就砰！会变成什么？", hi: "🎭 पहली चाल चलें और — पूफ़! आप क्या बनेंगे?", es: "🎭 Haz tu primera jugada y ¡puf! ¿En qué te convertirás?", fr: "🎭 Joue ton premier coup et pouf ! Que vas-tu devenir ?",
                      ar: "🎭 قم بأول حركة و— بوف! ماذا ستصبح؟", de: "🎭 Mach deinen ersten Zug – puff! Was wirst du?", pt: "🎭 Faça a primeira jogada e puf! No que vai virar?", ru: "🎭 Сделайте первый ход — пуф! В кого превратитесь?", ja: "🎭 最初の一手でポン！何にへんしんする？", th: "🎭 เดินตาแรกแล้ว — ปุ๊บ! จะกลายเป็นอะไรนะ?", vi: "🎭 Đi nước đầu tiên và — bùm! Bạn sẽ biến thành gì?", id: "🎭 Jalan pertama dan — puf! Kamu akan jadi apa?", tw: "🎭 走完第一步就砰！會變成什麼？"),
                   Color(hex: 0x6E8B4E))
        }
        if game.opponentMorph {
            notice(tr("🎭 상대도 변신 햄스터! 무엇으로 변할까?", "🎭 Your rival is a Morph Hamster! What will it become after its first move?",
                      zh: "🎭 对手是变身仓鼠！变成了什么？", hi: "🎭 विरोधी रूप बदलू हैम्स्टर है! पहली चाल के बाद क्या बनेगा?", es: "🎭 ¡Tu rival es un hámster cambiaformas!", fr: "🎭 L’adversaire est un hamster métamorphe !",
                      ar: "🎭 خصمك هامستر متحوّل! ماذا سيصبح بعد أول حركة؟", de: "🎭 Dein Gegner ist ein Verwandlungshamster!", pt: "🎭 O rival é um hamster transformista!", ru: "🎭 Соперник — хомяк-оборотень!", ja: "🎭 相手はへんしんハムスター！何になった？", th: "🎭 คู่แข่งเป็นแฮมสเตอร์แปลงร่าง! เดินตาแรกแล้วจะกลายเป็นอะไร?", vi: "🎭 Đối thủ là Hamster biến hình! Sau nước đầu sẽ thành gì?", id: "🎭 Lawan adalah Hamster Berubah! Jadi apa setelah jalan pertama?", tw: "🎭 對手是變身倉鼠！變成了什麼？"),
                   Color(hex: 0x6E8B4E))
        }
        if game.myFx.contains(.knight) && game.aiLevel == nil && !game.friendlyMatch
            && OnlineService.shared.profile?.knightDay != OnlineService.today() {
            notice(tr("🛡️ 기사의 방패: 오늘 첫 패배는 점수가 안 깎여요", "🛡️ Knight's shield: today's first loss costs no points",
                      zh: "🛡️ 骑士之盾：今天第一次输不扣分", hi: "🛡️ नाइट की ढाल: आज की पहली हार पर अंक नहीं कटेंगे", es: "🛡️ Escudo: tu primera derrota de hoy no resta puntos", fr: "🛡️ Bouclier : ta 1re défaite du jour ne coûte rien",
                      ar: "🛡️ درع الفارس: أول خسارة اليوم بلا خسارة نقاط", de: "🛡️ Ritterschild: erste Niederlage heute kostet nichts", pt: "🛡️ Escudo: a 1ª derrota de hoje não tira pontos", ru: "🛡️ Щит: первое поражение сегодня без потерь", ja: "🛡️ 騎士の盾：今日最初の負けは点数が減らない", th: "🛡️ โล่อัศวิน: แพ้ครั้งแรกของวันนี้ไม่เสียแต้ม", vi: "🛡️ Khiên hiệp sĩ: thua lần đầu hôm nay không mất điểm", id: "🛡️ Perisai ksatria: kalah pertama hari ini tanpa kehilangan poin", tw: "🛡️ 騎士之盾：今天第一次輸不扣分"),
                   Color(hex: 0x6F8FD8))
        }
    }

    /// 🐰 연승 토끼 알림: 상대가 5연승 이상이면 경고, 내가 토끼면 다음 보상
    @ViewBuilder private var rabbitNotices: some View {
        if game.mySkin == .crown || game.opponentSkin == .crown {
            notice(game.mySkin == .crown ? PremiumText.crownEnterMine : PremiumText.crownEnterRival, Color(hex: 0xC62828))
        }
        if game.opponentSkin == .unicorn {
            notice(tr("🦄 다이아 전용 유니콘 등장!", "🦄 A Diamond-only Unicorn appears!", zh: "🦄 钻石专属独角兽登场！", hi: "🦄 सिर्फ़ डायमंड वाला यूनिकॉर्न आया!", es: "🦄 ¡Aparece un unicornio exclusivo de Diamante!",
                      fr: "🦄 Une licorne réservée au Diamant apparaît !", ar: "🦄 ظهر وحيد القرن الخاص بالماس!", de: "🦄 Ein Diamant-Einhorn erscheint!", pt: "🦄 Surge um unicórnio exclusivo do Diamante!",
                      ru: "🦄 Появился единорог для Алмазов!", ja: "🦄 ダイヤ専用ユニコーン登場！", th: "🦄 ยูนิคอร์นเฉพาะระดับเพชรปรากฏ!", vi: "🦄 Kỳ lân chỉ dành cho Kim cương xuất hiện!", id: "🦄 Unicorn khusus Berlian muncul!", tw: "🦄 鑽石專屬獨角獸登場！"), Color(hex: 0x8E6CF0))
        }
        if game.mySkin == .unicorn {
            let c = Shop.unicornWinCoins
            notice(tr("🌈 무지개 축복: 이기면 💰+\(c)", "🌈 Rainbow blessing: win = 💰+\(c)", zh: "🌈 彩虹祝福：赢了 💰+\(c)",
                      hi: "🌈 इंद्रधनुषी आशीर्वाद: जीत = 💰+\(c)", es: "🌈 Bendición arcoíris: gana = 💰+\(c)", fr: "🌈 Bénédiction : victoire = 💰+\(c)", ar: "🌈 بركة قوس قزح: الفوز = 💰+\(c)", de: "🌈 Regenbogensegen: Sieg = 💰+\(c)",
                      pt: "🌈 Bênção arco-íris: vitória = 💰+\(c)", ru: "🌈 Благословение: победа = 💰+\(c)", ja: "🌈 にじの祝福：勝つと 💰+\(c)", th: "🌈 พรสายรุ้ง: ชนะ = 💰+\(c)", vi: "🌈 Phước lành cầu vồng: thắng = 💰+\(c)", id: "🌈 Berkah pelangi: menang = 💰+\(c)", tw: "🌈 彩虹祝福：贏了 💰+\(c)"), UiColor.primary)
        }
        if game.opponentSkin == .rabbit && game.opponentRibbons >= Shop.rabbitMaxRibbons {
            notice(tr("🔥 상대가 연승 햄스터로 5연승 이상 중!", "🔥 Your rival's Streak Hamster is on a 5+ win streak!",
                        zh: "🔥 对手的连胜仓鼠已经 5 连胜以上！", hi: "🔥 विरोधी का जीत हैम्स्टर लगातार 5+ जीत पर है!", es: "🔥 ¡El Hámster racha de tu rival lleva 5+ victorias seguidas!", fr: "🔥 Le Hamster série adverse est sur 5+ victoires d’affilée !", ar: "🔥 هامستر الانتصارات لدى خصمك في سلسلة 5+ انتصارات!", de: "🔥 Der Siegeshamster deines Gegners hat 5+ Siege in Folge!", pt: "🔥 O Hamster da sequência do rival está com 5+ vitórias seguidas!", ru: "🔥 Хомяк-серия соперника — серия 5+ побед!", ja: "🔥 相手のれんしょうハムスターが5連勝以上中！", th: "🔥 แฮมสเตอร์ชนะรวดของคู่แข่งชนะติดกัน 5+ ครั้ง!", vi: "🔥 Hamster chuỗi thắng của đối thủ đang thắng 5+ trận liền!", id: "🔥 Hamster Beruntun lawan sedang 5+ menang beruntun!", tw: "🔥 對手的連勝倉鼠已經 5 連勝以上！"),
                   Color(hex: 0xFF8A3D))
        }
        if game.mySkin == .rabbit && game.myRibbons > 0 {
            notice(myRabbitText(game.myRibbons), Color(hex: 0xFF7EB3))
        }
    }

    private func myRabbitText(_ n: Int) -> String {
        if n >= Shop.rabbitMaxRibbons {
            let c = Shop.rabbitMoreCoins
            return tr("🔥 내 연승 햄스터 5연승 이상! 이기면 💰+\(c)", "🔥 Your Streak Hamster is on 5+ wins! Win = 💰+\(c)",
                            zh: "🔥 我的连胜仓鼠 5 连胜以上！赢了 💰+\(c)", hi: "🔥 आपका जीत हैम्स्टर लगातार 5+ जीत पर है! जीत = 💰+\(c)", es: "🔥 ¡Tu Hámster racha lleva 5+! Gana = 💰+\(c)", fr: "🔥 Ton Hamster série est à 5+ ! Victoire = 💰+\(c)", ar: "🔥 هامستر الانتصارات لديك في 5+ انتصارات! الفوز = 💰+\(c)", de: "🔥 Dein Siegeshamster hat 5+ Siege! Sieg = 💰+\(c)", pt: "🔥 Seu Hamster da sequência está com 5+! Vitória = 💰+\(c)", ru: "🔥 Ваш Хомяк-серия: 5+ побед! Победа = 💰+\(c)", ja: "🔥 自分のれんしょうハムスターが5連勝以上！勝つと 💰+\(c)", th: "🔥 แฮมสเตอร์ชนะรวดของคุณชนะ 5+ ครั้งแล้ว! ชนะ = 💰+\(c)", vi: "🔥 Hamster chuỗi thắng của bạn đã thắng 5+ trận! Thắng = 💰+\(c)", id: "🔥 Hamster Beruntun-mu sudah 5+ menang! Menang = 💰+\(c)", tw: "🔥 我的連勝倉鼠 5 連勝以上！贏了 💰+\(c)")
        }
        let next = n < 2 ? 3 : 5
        let c = next == 3 ? Shop.rabbit3Coins : Shop.rabbit5Coins
        return tr("🐰 지금 \(n)연승 · \(next)연승이면 💰+\(c)", "🐰 \(n) in a row · \(next) wins = 💰+\(c)",
                  zh: "🐰 当前\(n)连胜 · \(next)连胜 💰+\(c)", hi: "🐰 लगातार \(n) · \(next) जीत = 💰+\(c)", es: "🐰 \(n) seguidas · \(next) = 💰+\(c)", fr: "🐰 \(n) d’affilée · \(next) = 💰+\(c)",
                  ar: "🐰 \(n) على التوالي · \(next) انتصارات = 💰+\(c)", de: "🐰 \(n) in Folge · \(next) = 💰+\(c)", pt: "🐰 \(n) seguidas · \(next) = 💰+\(c)", ru: "🐰 \(n) подряд · \(next) = 💰+\(c)", ja: "🐰 今\(n)連勝 · \(next)連勝で 💰+\(c)", th: "🐰 ชนะรวด \(n) · ชนะ \(next) = 💰+\(c)", vi: "🐰 \(n) liên tiếp · \(next) trận = 💰+\(c)", id: "🐰 \(n) beruntun · \(next) menang = 💰+\(c)", tw: "🐰 當前\(n)連勝 · \(next)連勝 💰+\(c)")
    }

    private func notice(_ text: String, _ color: Color) -> some View {
        Text(text)
            .font(.system(size: 16, weight: .black)).foregroundColor(.white).multilineTextAlignment(.center)
            .padding(.horizontal, 14).padding(.vertical, 10)
            .background(RoundedRectangle(cornerRadius: 16).fill(color))
    }

    private func card(_ side: Side, _ skin: Animal?, _ name: String, _ country: String?, _ score: Int, ai: Bool, land: Bool = false) -> some View {
        VStack(spacing: 4) {
            Critter(side: side, skin: skin, happy: true).frame(width: 72, height: 72)
            Text(ai ? "🤖" : flag(country)).font(.system(size: 30))
            if !ai, country != nil {
                Text(countryName(country)).font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.7)).lineLimit(1)
            }
            Text(name).font(.system(size: 15, weight: .black)).foregroundColor(UiColor.text).lineLimit(1)
            if !ai, score > 0 { RankBadge(score: score) }
            if land { IndependentBadge().padding(.top, 2) }
        }
        .padding(14)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(RoundedRectangle(cornerRadius: 24).fill(land ? Color(hex: 0xFFFBEF) : .white))
        .modifier(LandCardDecor(on: land))
        .modifier(RoyalCardDecor(on: skin == .crown))
    }
}

/// 👑 왕관 햄스터 VS 카드: 레드카펫이 촤르륵 펼쳐지고 왕관이 쿵, 팡파레
private struct RoyalCardDecor: ViewModifier {
    let on: Bool
    @State private var unroll: CGFloat = 0
    @State private var dropped = false

    @ViewBuilder
    func body(content: Content) -> some View {
        if on {
            content
                .background {
                    // 카드 뒤 위쪽부터 카드보다 넓게 깔려서 양옆 금테가 보이고, 카드 아래로 길게 이어짐
                    GeometryReader { geo in
                        let w = geo.size.width, h = geo.size.height
                        TimelineView(.animation) { tl in
                            Canvas { ctx, size in
                                let ox = (size.width - w) / 2
                                let top = h * 0.12
                                let full = h * 1.3
                                let len = full * unroll
                                guard len > 0 else { return }
                                let wTop = w * 1.1, wBot = w * 1.45, cx = ox + w / 2
                                let wAt = { (y: CGFloat) in wTop + (wBot - wTop) * ((y - top) / full) }
                                var p = Path()
                                p.move(to: CGPoint(x: cx - wTop / 2, y: top))
                                p.addLine(to: CGPoint(x: cx + wTop / 2, y: top))
                                p.addLine(to: CGPoint(x: cx + wAt(top + len) / 2, y: top + len))
                                p.addLine(to: CGPoint(x: cx - wAt(top + len) / 2, y: top + len))
                                p.closeSubpath()
                                ctx.fill(p, with: .linearGradient(Gradient(colors: [Color(hex: 0xB71C1C), Color(hex: 0xE53935)]),
                                                                  startPoint: CGPoint(x: cx, y: top), endPoint: CGPoint(x: cx, y: top + len)))
                                ctx.stroke(p, with: .color(Color(hex: 0xFFC94D)), lineWidth: 4)
                                let sec = tl.date.timeIntervalSinceReferenceDate
                                for i in 0..<10 {
                                    let fx = CGFloat((i * 37) % 100) / 100 - 0.5
                                    let fy = CGFloat((i * 53) % 100) / 100
                                    let y = top + len * fy
                                    let x = cx + wAt(y) * fx * 0.9
                                    let a = 0.5 + 0.5 * sin(sec * 3 + Double(i))
                                    ctx.fill(Path(ellipseIn: CGRect(x: x - 2.5, y: y - 2.5, width: 5, height: 5)), with: .color(Color(hex: 0xFFE680).opacity(a)))
                                }
                            }
                            .frame(width: w * 1.6, height: h * 1.5)
                            .offset(x: -w * 0.3)
                        }
                    }
                    .allowsHitTesting(false)
                }
                .overlay(alignment: .top) {
                    Text("👑").font(.system(size: 34))
                        .offset(y: dropped ? -26 : -160)
                        .opacity(dropped ? 1 : 0)
                }
                .onAppear {
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.2) { Music.shared.sfx(.rankUp) }
                    withAnimation(.easeOut(duration: 0.7).delay(0.2)) { unroll = 1 }
                    withAnimation(.spring(response: 0.5, dampingFraction: 0.45).delay(0.9)) { dropped = true }
                }
        } else {
            content
        }
    }
}

private let vsRainbow: [Color] = [
    Color(hex: 0xFF7FAE), Color(hex: 0xFFB86B), Color(hex: 0xFFE066), Color(hex: 0x8EDB9F),
    Color(hex: 0x7FB8FF), Color(hex: 0xB58CFF), Color(hex: 0xFF7FAE),
]

/// 🚩 독립 햄스터 VS 카드: 무지개 테두리가 빙글 돌고, 깃발이 위에서 쿵 꽂힘
private struct LandCardDecor: ViewModifier {
    let on: Bool
    @State private var dropped = false

    @ViewBuilder
    func body(content: Content) -> some View {
        if on {
            content
                .overlay(
                    TimelineView(.animation) { tl in
                        let deg = tl.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 3) / 3 * 360
                        RoundedRectangle(cornerRadius: 24)
                            .strokeBorder(AngularGradient(colors: vsRainbow, center: .center, angle: .degrees(deg)), lineWidth: 4)
                    }
                )
                .overlay(alignment: .topTrailing) {
                    RainbowFlag().frame(width: 54, height: 54)
                        .offset(x: 8, y: dropped ? -22 : -150)
                        .opacity(dropped ? 1 : 0)
                }
                .onAppear {
                    withAnimation(.spring(response: 0.5, dampingFraction: 0.4).delay(0.35)) { dropped = true }
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { Music.shared.sfx(.rankUp) }
                }
        } else {
            content
        }
    }
}

/// 🚩 독립 햄스터 안내: 무지개 띠가 흘러가는 배지
private struct LandVsNotice: View {
    let text: String
    var body: some View {
        TimelineView(.animation) { tl in
            let shift = tl.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 2) / 2
            Text(text)
                .font(.system(size: 16, weight: .black)).foregroundColor(.white).multilineTextAlignment(.center)
                .shadow(color: .black.opacity(0.4), radius: 2, y: 1)
                .padding(.horizontal, 14).padding(.vertical, 10)
                .background(
                    RoundedRectangle(cornerRadius: 16).fill(
                        LinearGradient(colors: vsRainbow + vsRainbow, startPoint: UnitPoint(x: -shift, y: 0.5), endPoint: UnitPoint(x: 2 - shift, y: 0.5))
                    )
                )
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(.white.opacity(0.8), lineWidth: 2))
        }
    }
}


/// 승리 공유 카드 내용
struct WinShare {
    let title: String
    let matchLine: String
    let scoreLine: String
    let side: Side
    let skin: Animal?
    let footer: String
    let message: String
}

/// 공유할 승리 카드 그림 (1080×1080으로 렌더링)
struct WinShareCardView: View {
    let share: WinShare

    var body: some View {
        ZStack {
            LinearGradient(colors: [Color(hex: 0xFFD6EA), Color(hex: 0xD9D2FF)], startPoint: .topLeading, endPoint: .bottomTrailing)
            RoundedRectangle(cornerRadius: 72).fill(.white.opacity(0.95)).padding(.horizontal, 80).padding(.vertical, 110)
            VStack(spacing: 18) {
                HStack(spacing: 10) {
                    Text("🏆").font(.system(size: 150))
                    Critter(side: share.side, skin: share.skin, happy: true).frame(width: 190, height: 190)
                }
                Text(share.title).font(.system(size: 110, weight: .black)).foregroundColor(Color(hex: 0xE0518F))
                Text(share.matchLine).font(.system(size: 50)).foregroundColor(Color(hex: 0x4A3B5C))
                    .lineLimit(1).minimumScaleFactor(0.5).padding(.horizontal, 130)
                Text(share.scoreLine).font(.system(size: 72, weight: .black)).foregroundColor(Color(hex: 0x7C6CF2))
                    .lineLimit(1).minimumScaleFactor(0.5).padding(.horizontal, 130)
                Text("Bubble 🐱🫧🐹").font(.system(size: 54, weight: .bold)).foregroundColor(Color(hex: 0x4A3B5C)).padding(.top, 30)
                Text(share.footer).font(.system(size: 40, weight: .bold)).foregroundColor(Color(hex: 0xE0518F))
                    .lineLimit(1).minimumScaleFactor(0.5).padding(.horizontal, 130)
            }
        }
        .frame(width: 1080, height: 1080)
    }
}

/// 결과 화면의 "📣 자랑하기": 승리 카드 이미지 + 추천 링크 메시지를 공유
struct WinShareButton: View {
    let share: WinShare
    @State private var image: Image? = nil

    var body: some View {
        Group {
            if let image {
                ShareLink(item: image, message: Text(share.message), preview: SharePreview("Bubble", image: image)) { label }
            } else {
                ShareLink(item: share.message) { label }
            }
        }
        .simultaneousGesture(TapGesture().onEnded { Track.share("win_card") })
        .onAppear(perform: render)
    }

    private var label: some View {
        Text(tr("📣 자랑하기", "📣 Share my win", zh: "📣 炫耀一下", hi: "📣 जीत शेयर करें", es: "📣 Presumir", fr: "📣 Partager ma victoire",
                ar: "📣 شارك فوزك", de: "📣 Sieg teilen", pt: "📣 Compartilhar vitória", ru: "📣 Похвастаться", ja: "📣 自慢する", th: "📣 อวดชัยชนะ", vi: "📣 Khoe chiến thắng", id: "📣 Pamerkan kemenangan", tw: "📣 炫耀一下"))
            .font(.system(size: 16, weight: .black)).foregroundColor(.white)
            .padding(.horizontal, 22).padding(.vertical, 11)
            .background(Capsule().fill(UiColor.accent))
    }

    @MainActor private func render() {
        let renderer = ImageRenderer(content: WinShareCardView(share: share))
        renderer.scale = 1
        if let ui = renderer.uiImage { image = Image(uiImage: ui) }
    }
}

/// 🔁 AI 대전·로비·상점에 있는 동안 뒤에서 사람 상대를 찾는 중 표시: 남은 시간 + ✕(그만 찾기).
/// compact면 대전 화면 위쪽 줄에 들어가는 작은 모양.
struct BackgroundMatchChip: View {
    let until: Date
    let compact: Bool
    let onCancel: () -> Void

    var body: some View {
        TimelineView(.periodic(from: .now, by: 1)) { tl in
            let left = max(0, Int(until.timeIntervalSince(tl.date)))
            let glow = Int(tl.date.timeIntervalSince1970) % 2 == 0
            HStack(spacing: 6) {
                Text(compact
                     ? tr("🔍 사람 찾는 중", "🔍 Finding player", zh: "🔍 找真人中", hi: "🔍 खिलाड़ी खोज रहे", es: "🔍 Buscando rival", fr: "🔍 Recherche",
                          ar: "🔍 نبحث عن لاعب", de: "🔍 Suche Spieler", pt: "🔍 Buscando rival", ru: "🔍 Ищем игрока", ja: "🔍 人を探し中", th: "🔍 กำลังหาผู้เล่น", vi: "🔍 Đang tìm người", id: "🔍 Cari pemain", tw: "🔍 找真人中")
                     : tr("🔍 AI랑 노는 동안 사람 상대를 찾고 있어요", "🔍 Still looking for a real opponent", zh: "🔍 仍在寻找真人对手",
                          hi: "🔍 असली विरोधी अब भी खोज रहे हैं", es: "🔍 Seguimos buscando un rival real", fr: "🔍 On cherche toujours un vrai adversaire", ar: "🔍 ما زلنا نبحث عن خصم حقيقي", de: "🔍 Suche weiter nach echtem Gegner",
                          pt: "🔍 Ainda procurando um rival de verdade", ru: "🔍 Всё ещё ищем живого соперника", ja: "🔍 人の相手をさがし中",
                          th: "🔍 ยังหาคู่แข่งตัวจริงอยู่", vi: "🔍 Vẫn đang tìm đối thủ thật", id: "🔍 Masih mencari lawan sungguhan", tw: "🔍 仍在尋找真人對手"))
                    .font(.system(size: compact ? 12 : 13, weight: .bold)).foregroundColor(UiColor.text).lineLimit(1)
                Text(String(format: "%d:%02d", left / 60, left % 60))
                    .font(.system(size: compact ? 12 : 13, weight: .black)).foregroundColor(UiColor.accent).monospacedDigit()
                Button(action: onCancel) {
                    Text("✕").font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.text.opacity(0.7))
                        .padding(.horizontal, 6).padding(.vertical, 4)
                }
            }
            .padding(.leading, 12).padding(.trailing, 4).padding(.vertical, 2)
            .background(Capsule().fill(UiColor.accent.opacity(glow ? 0.28 : 0.18)))
            .animation(.easeInOut(duration: 0.8), value: glow)
        }
    }
}
