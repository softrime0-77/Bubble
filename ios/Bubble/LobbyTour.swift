import SwiftUI

/// 🧭 로비 안내에서 짚는 곳, 순서대로 (안드로이드 LobbyTour.kt와 같음)
enum TourSpot: Int, CaseIterable {
    case checkin, shop, ranks, friends, story, match

    var text: String {
        switch self {
        case .checkin: return tr("📅 매일 출석하고 선물을 받아요", "📅 Check in every day for gifts",
        zh: "📅 每天签到领礼物", hi: "📅 रोज़ हाज़िरी लगाएँ और तोहफ़े पाएँ", es: "📅 Regístrate cada día y recibe regalos", fr: "📅 Pointe chaque jour pour des cadeaux", ar: "📅 سجّل حضورك يوميًا واحصل على هدايا", de: "📅 Täglich einchecken und Geschenke holen", pt: "📅 Faça check-in todo dia e ganhe presentes", ru: "📅 Отмечайтесь каждый день и получайте подарки", ja: "📅 毎日出席してプレゼントをもらおう", th: "📅 เช็คอินทุกวันเพื่อรับของขวัญ", vi: "📅 Điểm danh mỗi ngày để nhận quà", id: "📅 Absen tiap hari dan dapatkan hadiah", tw: "📅 每天簽到領禮物")
        case .shop: return tr("🛒 모은 포인트로 캐릭터,\n뽁뽁이 아이템, 부활물약을 살 수 있어요", "🛒 Spend points on characters, Bubble Wrap and Revive Potions",
        zh: "🛒 用积分购买角色、泡泡膜和复活药水", hi: "🛒 पॉइंट से किरदार, बबल रैप और रिवाइव पोशन खरीदें", es: "🛒 Compra con tus puntos: personajes, plástico de burbujas y poción de revivir", fr: "🛒 Achète avec tes points : persos, papier bulle et potion de résurrection", ar: "🛒 اشترِ بنقاطك الشخصيات وغلاف الفقاعات وجرعة الإحياء", de: "🛒 Mit Punkten kaufen: Figuren, Luftpolster und Wiederbelebungstrank", pt: "🛒 Compre com seus pontos: personagens, plástico bolha e poção de reviver", ru: "🛒 Покупайте за очки: персонажи, пупырка и зелье оживления", ja: "🛒 ためたポイントでキャラ、プチプチ、復活薬が買えるよ", th: "🛒 ใช้แต้มซื้อตัวละคร บับเบิ้ลกันกระแทก และยาชุบชีวิต", vi: "🛒 Dùng điểm mua nhân vật, xốp nổ và thuốc hồi sinh", id: "🛒 Beli karakter, Plastik Gelembung, dan Ramuan Hidup dengan poinmu", tw: "🛒 用積分購買角色、泡泡膜和復活藥水")
        case .ranks: return tr("🎖 이기면 점수가 올라 계급도 높아져요", "🎖 Win points to climb the ranks",
        zh: "🎖 赢得分数，提升段位", hi: "🎖 जीतकर अंक पाएँ और रैंक बढ़ाएँ", es: "🎖 Gana puntos y sube de rango", fr: "🎖 Gagne des points et monte en rang", ar: "🎖 اربح النقاط وارتقِ في الرتب", de: "🎖 Gewinne Punkte und steige im Rang auf", pt: "🎖 Ganhe pontos e suba de rank", ru: "🎖 Побеждайте и повышайте ранг", ja: "🎖 勝ってスコアを上げるとランクもアップ", th: "🎖 ชนะเพื่อเก็บแต้มและเลื่อนแรงก์", vi: "🎖 Thắng để tăng điểm và lên hạng", id: "🎖 Menang, kumpulkan poin, naik pangkat", tw: "🎖 贏得分數，提升段位")
        case .friends: return tr("👥 친구와 대전하고 선물도 주고받아요", "👥 Battle friends and trade gifts",
        zh: "👥 和好友对战，互送礼物", hi: "👥 दोस्तों से खेलें और तोहफ़े दें-लें", es: "👥 Juega con amigos e intercambien regalos", fr: "👥 Affronte tes amis et échangez des cadeaux", ar: "👥 العب مع أصدقائك وتبادلوا الهدايا", de: "👥 Spiele mit Freunden und tauscht Geschenke", pt: "👥 Jogue com amigos e troquem presentes", ru: "👥 Играйте с друзьями и обменивайтесь подарками", ja: "👥 友だちと対戦してプレゼントも贈り合おう", th: "👥 สู้กับเพื่อนและแลกของขวัญกัน", vi: "👥 Đấu với bạn bè và tặng quà cho nhau", id: "👥 Main bareng teman dan saling kirim hadiah", tw: "👥 和好友對戰，互送禮物")
        case .story: return tr("📜 햄스터와 고양이의 이야기는\n여기 ⚙️ 설정에서 볼 수 있어요", "📜 Watch the hamster and cat story here, in ⚙️ Settings",
        zh: "📜 仓鼠和猫咪的故事，可以在 ⚙️ 设置里观看", hi: "📜 हैम्स्टर और बिल्लियों की कहानी यहाँ ⚙️ सेटिंग्स में देखें", es: "📜 Mira la historia de hámsters y gatos aquí, en ⚙️ Ajustes", fr: "📜 L’histoire des hamsters et des chats est ici, dans ⚙️ Réglages", ar: "📜 شاهد قصة الهامستر والقطط هنا في ⚙️ الإعدادات", de: "📜 Die Geschichte der Hamster und Katzen findest du hier in den ⚙️ Einstellungen", pt: "📜 Veja a história dos hamsters e gatos aqui, em ⚙️ Ajustes", ru: "📜 Историю хомячков и котов можно посмотреть здесь, в ⚙️ Настройках", ja: "📜 ハムスターとネコのストーリーは\nここ、⚙️ 設定で見られるよ", th: "📜 ดูเรื่องราวของแฮมสเตอร์กับแมวได้ที่นี่ ใน ⚙️ ตั้งค่า", vi: "📜 Xem câu chuyện hamster và mèo tại đây, trong ⚙️ Cài đặt", id: "📜 Lihat cerita hamster dan kucing di sini, di ⚙️ Pengaturan", tw: "📜 倉鼠和貓咪的故事，可以在 ⚙️ 設定裡觀看")
        case .match: return tr("🎲 이제 진짜 상대와 한 판 해 볼까요?", "🎲 Ready for a real opponent?",
        zh: "🎲 现在来和真正的对手打一局吧？", hi: "🎲 अब असली विरोधी से खेलें?", es: "🎲 ¿Listo para un rival de verdad?", fr: "🎲 Prêt pour un vrai adversaire ?", ar: "🎲 هل أنت مستعد لخصم حقيقي؟", de: "🎲 Bereit für einen echten Gegner?", pt: "🎲 Pronto para um rival de verdade?", ru: "🎲 Готовы к настоящему сопернику?", ja: "🎲 今度は本当の相手と勝負してみる？", th: "🎲 พร้อมสู้กับคู่แข่งจริงหรือยัง?", vi: "🎲 Sẵn sàng gặp đối thủ thật chưa?", id: "🎲 Siap lawan pemain sungguhan?", tw: "🎲 現在來和真正的對手打一局吧？")
        }
    }

    static var start: String { tr("대전 시작!", "Start battle!",
        zh: "开始对战！", hi: "मुकाबला शुरू!", es: "¡A jugar!", fr: "C’est parti !", ar: "ابدأ المعركة!", de: "Los geht’s!", pt: "Começar!", ru: "В бой!", ja: "対戦スタート！", th: "เริ่มสู้!", vi: "Vào trận!", id: "Mulai duel!", tw: "開始對戰！") }
    static var next: String { tr("다음 ›", "Next ›", zh: "下一页 ›", hi: "आगे ›", es: "Siguiente ›", fr: "Suivant ›", ar: "التالي ›", de: "Weiter ›", pt: "Próximo ›", ru: "Далее ›", ja: "次へ ›", th: "ถัดไป ›", vi: "Tiếp ›", id: "Lanjut ›", tw: "下一頁 ›") }
    static var skip: String { tr("건너뛰기 ›", "Skip ›", zh: "跳过 ›", hi: "छोड़ें ›", es: "Saltar ›", fr: "Passer ›", ar: "تخطَّ ›", de: "Überspringen ›", pt: "Pular ›", ru: "Пропустить ›", ja: "スキップ ›", th: "ข้าม ›", vi: "Bỏ qua ›", id: "Lewati ›", tw: "跳過 ›") }
}

/// 안내가 짚을 버튼들의 자리
struct TourSpotKey: PreferenceKey {
    static let defaultValue: [TourSpot: Anchor<CGRect>] = [:]
    static func reduce(value: inout [TourSpot: Anchor<CGRect>], nextValue: () -> [TourSpot: Anchor<CGRect>]) {
        value.merge(nextValue()) { $1 }
    }
}

extension View {
    func tourSpot(_ s: TourSpot) -> some View {
        anchorPreference(key: TourSpotKey.self, value: .bounds) { [s: $0] }
    }
}

/// 🧭 로그인하고 처음 온 로비에서 메뉴를 하나씩 짚어 주는 안내. 화면 아무 데나 누르면 다음.
/// 끝나면 [onDone] (true면 바로 🎲 랜덤 매칭 시작)
struct LobbyTour: View {
    let rects: [TourSpot: CGRect]
    let height: CGFloat
    let onDone: (_ play: Bool) -> Void
    @State private var step = LobbyTour.demoStep
    @Environment(\.layoutDirection) private var direction

    /// CI 스크린샷: "-step 4"면 그 단계부터
    private static var demoStep: Int {
        let args = ProcessInfo.processInfo.arguments
        guard let i = args.firstIndex(of: "-step"), i + 1 < args.count else { return 0 }
        return Int(args[i + 1]) ?? 0
    }

    private var spots: [TourSpot] { TourSpot.allCases.filter { rects[$0] != nil } }

    var body: some View {
        let all = spots
        if !all.isEmpty {
            let i = min(step, all.count - 1)
            tour(all[i], index: i, total: all.count, hole: (rects[all[i]] ?? .zero).insetBy(dx: -6, dy: -6))
        }
    }

    private func tour(_ spot: TourSpot, index i: Int, total: Int, hole: CGRect) -> some View {
        let last = i == total - 1
        // 위쪽을 짚으면 설명은 아래에, 아래쪽을 짚으면 위에
        let below = hole.midY < height * 0.55
        let next: () -> Void = {
            if last { onDone(true) } else { withAnimation(.easeInOut(duration: 0.35)) { step = i + 1 } }
        }
        return ZStack {
            // 좌표는 왼쪽 위 기준이라 아랍어(오른쪽→왼쪽)에서도 뒤집히지 않게
            ZStack {
                TourHole(hole: hole)
                    .fill(Color(hex: 0x302040, alpha: 0.65), style: FillStyle(eoFill: true))
                    .contentShape(TourHole(hole: .zero))
                    // 마지막은 실수로 대전이 시작되지 않게 🎲 버튼 자리를 눌렀을 때만
                    .onTapGesture { at in if !last || hole.contains(at) { next() } }
                TimelineView(.animation) { tl in
                    let bob = CGFloat(0.5 + 0.5 * sin(tl.date.timeIntervalSinceReferenceDate * 5))
                    ZStack {
                        RoundedRectangle(cornerRadius: TourHole.radius(hole)).stroke(UiColor.gold, lineWidth: 3 + bob * 3)
                            .frame(width: hole.width, height: hole.height)
                            .shadow(color: UiColor.gold.opacity(0.8), radius: 8)
                            .position(x: hole.midX, y: hole.midY)
                        Text(below ? "👆" : "👇").font(.system(size: 40))
                            .position(x: hole.midX, y: below ? hole.maxY + 28 + bob * 8 : hole.minY - 28 - bob * 8)
                    }
                }
                .allowsHitTesting(false)
            }
            .environment(\.layoutDirection, .leftToRight)
            VStack(spacing: 0) {
                if below { Color.clear.frame(height: max(0, hole.maxY) + 62).allowsHitTesting(false) } else { Spacer(minLength: 0) }
                card(spot, index: i, total: total, last: last, next: next)
                    .environment(\.layoutDirection, direction)
                if below { Spacer(minLength: 0) } else { Color.clear.frame(height: max(0, height - hole.minY) + 62).allowsHitTesting(false) }
            }
            .padding(.horizontal, 24)
        }
    }

    private func card(_ spot: TourSpot, index i: Int, total: Int, last: Bool, next: @escaping () -> Void) -> some View {
        VStack(spacing: 8) {
            Text("\(i + 1) / \(total)").font(.system(size: 12, weight: .black)).foregroundColor(UiColor.accent)
            Text(spot.text)
                .font(.system(size: 17, weight: .black)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)
            HStack(spacing: 8) {
                Button { onDone(false) } label: {
                    Text(TourSpot.skip)
                        .font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.text.opacity(0.6))
                        .lineLimit(1).minimumScaleFactor(0.7)
                        .frame(maxWidth: .infinity).padding(.vertical, 11)
                        .contentShape(Rectangle())
                }
                Button(action: next) {
                    Text(last ? TourSpot.start : TourSpot.next)
                        .font(.system(size: 16, weight: .black)).foregroundColor(.white)
                        .lineLimit(1).minimumScaleFactor(0.7)
                        .frame(maxWidth: .infinity).padding(.vertical, 11)
                        .background(Capsule().fill(LinearGradient(colors: [UiColor.primary, UiColor.accent], startPoint: .leading, endPoint: .trailing)))
                }
            }
            .buttonStyle(.plain)
        }
        .padding(.horizontal, 16).padding(.vertical, 14)
        .background(RoundedRectangle(cornerRadius: 22).fill(.white))
    }
}

/// 화면 전체(안전 영역 밖까지) − 둥근 네모
private struct TourHole: Shape {
    var hole: CGRect
    static func radius(_ r: CGRect) -> CGFloat { min(r.height / 2, 26) }
    var animatableData: CGRect.AnimatableData {
        get { hole.animatableData }
        set { hole.animatableData = newValue }
    }

    func path(in rect: CGRect) -> Path {
        var p = Path(rect.insetBy(dx: -300, dy: -300))
        if !hole.isEmpty { p.addRoundedRect(in: hole, cornerSize: CGSize(width: Self.radius(hole), height: Self.radius(hole))) }
        return p
    }
}
