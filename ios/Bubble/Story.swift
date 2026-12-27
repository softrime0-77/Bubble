import BubbleCore
import SwiftUI

/*
 * 📜 세계관: 거대한 고양이 왕국에 살던 햄스터들이 "우리 땅!"을 외치며 독립을 선언했고,
 * 그래서 고양이와 햄스터의 방울 대결이 시작됐다. 점수를 모아 🌈 땅을 사면 독립 엔딩.
 * (안드로이드 Story.kt와 같은 내용)
 */

// MARK: - 🐹 나는 늘 햄스터

/// 화면에 보이는 진영. 대전 화면에서는 "나 = 햄스터, 상대 = 고양이".
/// 규칙(고양이 진영이 먼저 둠)과 서버 데이터는 그대로이고 그림·이름만 바꿔 보여줌.
enum SideLook {
    static var mySide: Side? = nil

    /// 대전 화면이 그려질 때 내 진영을 알려줌
    @discardableResult
    static func set(_ side: Side) -> Bool {
        mySide = side
        return true
    }

    /// [side]가 화면에서 어떤 동물로 보이는지
    static func of(_ side: Side) -> Side {
        guard let me = mySide else { return side }
        return side == me ? .hamster : .cat
    }
}

extension Optional where Wrapped == Animal {
    /// 보이는 모습: ⏱ 시계 햄스터(소모품)는 모습을 바꾸지 않고 시작 때 알림만 → 기본 햄스터
    var shownSkin: Animal? {
        guard let a = self, !a.consumable else { return nil }
        return a
    }
}

// MARK: - 📜 프롤로그

/// 프롤로그를 띄울지 (처음 실행할 때 한 번, 로비 "📜 이야기"로 다시)
final class StoryState: ObservableObject {
    static let shared = StoryState()
    private static let key = "prologueSeen"
    @Published var showPrologue = !UserDefaults.standard.bool(forKey: StoryState.key)

    /// 이 폰에서 아직 프롤로그를 끝까지 본 적이 없는지 (📊 기록은 이때만)
    var firstTime: Bool { !UserDefaults.standard.bool(forKey: Self.key) }

    /// 프롤로그를 닫음. 이 폰에서 처음 본 것이면 true
    @discardableResult
    func finish() -> Bool {
        let first = firstTime
        showPrologue = false
        UserDefaults.standard.set(true, forKey: Self.key)
        return first
    }
}

private func prologueText(_ page: Int) -> String {
    switch page {
    case 0:
        return tr("구름 위 거대한 고양이 왕국.\n작은 햄스터들도 그곳에서\n고양이들과 함께 살았어요.",
                  "High above the clouds lies the great Cat Kingdom.\nLittle hamsters lived there too, alongside the cats.",
                  zh: "云朵之上，有一个巨大的猫咪王国。\n小仓鼠们也和猫咪们一起住在那里。",
                  hi: "बादलों के ऊपर एक बड़ा बिल्ली राज्य है।\nवहाँ बिल्लियों के साथ छोटे हैम्स्टर भी रहते थे।", es: "Muy por encima de las nubes está el gran Reino Gatuno.\nAllí también vivían pequeños hámsteres, junto a los gatos.", fr: "Bien au-dessus des nuages se trouve le grand Royaume des chats.\nDe petits hamsters y vivaient aussi, aux côtés des chats.", ar: "فوق السحاب تقع مملكة القطط العظيمة.\nوكان يعيش فيها هامسترات صغيرة إلى جانب القطط.", de: "Hoch über den Wolken liegt das große Katzenreich.\nDort lebten auch kleine Hamster, Seite an Seite mit den Katzen.", pt: "Muito acima das nuvens fica o grande Reino dos Gatos.\nAli também viviam pequenos hamsters, ao lado dos gatos.", ru: "Высоко над облаками лежит великое Кошачье королевство.\nТам рядом с кошками жили и маленькие хомяки.", ja: "雲の上の大きなネコ王国。\n小さなハムスターたちも、ネコといっしょに暮らしていました。", th: "เหนือเมฆสูงลิบมีอาณาจักรแมวอันยิ่งใหญ่\nแฮมสเตอร์ตัวน้อยก็อาศัยอยู่ที่นั่นกับแมวด้วย", vi: "Trên những tầng mây cao là Vương quốc Mèo rộng lớn.\nNhững chú hamster nhỏ cũng sống ở đó cùng loài mèo.", id: "Jauh di atas awan ada Kerajaan Kucing yang megah.\nHamster-hamster kecil juga tinggal di sana bersama para kucing.", tw: "雲朵之上，有一個巨大的貓咪王國。\n小倉鼠們也和貓咪們一起住在那裡。")
    case 1:
        return tr("어느 날, 햄스터들이 외쳤어요.\n\"우리도 우리 땅을 갖고 싶다! 독립이다!\"",
                  "One day, the hamsters cried out:\n\"We want a land of our own! Independence!\"",
                  zh: "有一天，仓鼠们大喊：\n“我们也想要自己的土地！我们要独立！”",
                  hi: "एक दिन हैम्स्टर चिल्ला उठे:\n\"हमें अपनी ज़मीन चाहिए! आज़ादी!\"", es: "Un día, los hámsteres gritaron:\n\"¡Queremos una tierra propia! ¡Independencia!\"", fr: "Un jour, les hamsters s’écrièrent :\n« Nous voulons notre propre terre ! L’indépendance ! »", ar: "وذات يوم صرخت الهامسترات:\n\"نريد أرضًا لنا! الاستقلال!\"", de: "Eines Tages riefen die Hamster:\n„Wir wollen ein eigenes Land! Unabhängigkeit!“", pt: "Um dia, os hamsters gritaram:\n\"Queremos uma terra nossa! Independência!\"", ru: "Однажды хомяки закричали:\n«Мы хотим свою землю! Независимость!»", ja: "ある日、ハムスターたちがさけびました。\n「ぼくらも自分の土地がほしい！独立だ！」", th: "วันหนึ่ง เหล่าแฮมสเตอร์ตะโกนขึ้น:\n\"เราอยากมีดินแดนของตัวเอง! อิสรภาพ!\"", vi: "Một ngày nọ, bầy hamster hô vang:\n\"Chúng tôi muốn có vùng đất riêng! Độc lập!\"", id: "Suatu hari, para hamster berseru:\n\"Kami ingin lahan sendiri! Merdeka!\"", tw: "有一天，倉鼠們大喊：\n「我們也想要自己的土地！我們要獨立！」")
    case 2:
        return tr("깜짝 놀란 고양이 왕국!\n그렇게 고양이와 햄스터의\n💥 방울 대결이 시작됐어요.",
                  "The Cat Kingdom was shocked!\nAnd so the 💥 bubble battle between cats and hamsters began.",
                  zh: "猫咪王国大吃一惊！\n猫咪和仓鼠的 💥 泡泡对决就此开始。",
                  hi: "बिल्ली राज्य हैरान रह गया!\nऔर बिल्लियों और हैम्स्टरों के बीच 💥 बबल बैटल शुरू हो गई।", es: "¡El Reino Gatuno quedó en shock!\nY así empezó la 💥 batalla de burbujas entre gatos y hámsteres.", fr: "Le Royaume des chats fut sous le choc !\nAinsi commença la 💥 bataille de bulles entre chats et hamsters.", ar: "صُدمت مملكة القطط!\nوهكذا بدأت 💥 معركة الفقاعات بين القطط والهامستر.", de: "Das Katzenreich war geschockt!\nUnd so begann der 💥 Blasenkampf zwischen Katzen und Hamstern.", pt: "O Reino dos Gatos ficou chocado!\nE assim começou a 💥 batalha de bolhas entre gatos e hamsters.", ru: "Кошачье королевство было потрясено!\nТак началась 💥 пузырьковая битва кошек и хомяков.", ja: "びっくりしたネコ王国！\nこうしてネコとハムスターの💥バブル対決がはじまりました。", th: "อาณาจักรแมวตกตะลึง!\nศึก 💥 ฟองสบู่ระหว่างแมวกับแฮมสเตอร์จึงเริ่มขึ้น", vi: "Vương quốc Mèo bàng hoàng!\nVà thế là trận 💥 chiến bong bóng giữa mèo và hamster bắt đầu.", id: "Kerajaan Kucing terkejut!\nMaka dimulailah 💥 duel gelembung antara kucing dan hamster.", tw: "貓咪王國大吃一驚！\n貓咪和倉鼠的 💥 泡泡對決就此開始。")
    default:
        return tr("꼬마 햄스터야, 고양이들을 이기고\n점수를 모아 🌈 우리 땅을 되찾자!",
                  "Little hamster, beat the cats, collect points,\nand win back 🌈 our own land!",
                  zh: "小仓鼠，打败猫咪、收集分数，\n夺回 🌈 我们的土地吧！",
                  hi: "छोटे हैम्स्टर, बिल्लियों को हराओ, अंक जमा करो,\nऔर 🌈 अपनी ज़मीन वापस जीतो!", es: "Pequeño hámster, vence a los gatos, junta puntos\n¡y recupera 🌈 nuestra tierra!", fr: "Petit hamster, bats les chats, gagne des points\net reprends 🌈 notre terre !", ar: "أيها الهامستر الصغير، اهزم القطط واجمع النقاط،\nواستعد 🌈 أرضنا!", de: "Kleiner Hamster, besiege die Katzen, sammle Punkte\nund hol dir 🌈 unser Land zurück!", pt: "Pequeno hamster, vença os gatos, junte pontos\ne reconquiste 🌈 nossa terra!", ru: "Маленький хомяк, побеждай кошек, копи очки\nи верни 🌈 нашу землю!", ja: "ちびハムスター、ネコたちに勝ってスコアを集めて、\n🌈 ぼくらの土地を取りもどそう！", th: "แฮมสเตอร์น้อยเอ๋ย เอาชนะแมว สะสมแต้ม\nแล้วชิง 🌈 ดินแดนของเรากลับมา!", vi: "Hamster nhỏ ơi, hãy đánh bại mèo, gom điểm\nvà giành lại 🌈 vùng đất của chúng ta!", id: "Hamster kecil, kalahkan kucing, kumpulkan poin,\ndan rebut kembali 🌈 lahan kita!", tw: "小倉鼠，打敗貓咪、收集分數，\n奪回 🌈 我們的土地吧！")
    }
}

/// 꿈꾸는 밤하늘 배경 (파스텔 보라 → 분홍) + 반짝이는 별 + 아래 구름
private struct DreamSky<Content: View>: View {
    var colors: [Color] = [Color(hex: 0x8F86D9), Color(hex: 0xC6A8E8), Color(hex: 0xF6C9DE)]
    @ViewBuilder var content: Content
    var body: some View {
        ZStack {
            LinearGradient(colors: colors, startPoint: .top, endPoint: .bottom)
                .animation(.easeInOut(duration: 0.7), value: colors)
            TimelineView(.animation) { tl in
                let tw = tl.date.timeIntervalSinceReferenceDate / 2.4
                Canvas { ctx, size in
                    for i in 0..<40 {
                        let x = CGFloat((i * 73 + 17) % 101) / 101 * size.width
                        let y = CGFloat((i * 37 + 11) % 97) / 97 * size.height * 0.75
                        let a = 0.35 + 0.65 * (sin((tw + Double(i) * 0.13) * 2 * .pi) + 1) / 2
                        let r: CGFloat = i % 5 == 0 ? 2 : 1.1
                        ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2)), with: .color(.white.opacity(a)))
                    }
                    for i in 0...6 {
                        let c = CGPoint(x: size.width * CGFloat(i) / 6, y: size.height * 1.02)
                        let r = size.width * 0.16
                        ctx.fill(Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)), with: .color(.white.opacity(0.55)))
                    }
                }
            }
            content
        }
        .ignoresSafeArea()
    }
}

/// 살짝 둥실둥실
private struct Floating: ViewModifier {
    var amp: CGFloat = 8
    var period: Double = 3.6
    var flip = false
    func body(content: Content) -> some View {
        TimelineView(.animation) { tl in
            let y = sin(tl.date.timeIntervalSinceReferenceDate * 2 * .pi / period) * amp
            content.offset(y: flip ? -y : y)
        }
    }
}

private extension View {
    func floating(_ amp: CGFloat = 8, flip: Bool = false) -> some View { modifier(Floating(amp: amp, flip: flip)) }
}

private let prologuePages = 4

/// 📜 프롤로그 4컷. 화면을 누르면 다음, 건너뛰기 가능.
struct PrologueView: View {
    var onDone: () -> Void
    @State private var page = 0

    private func next() {
        if page < prologuePages - 1 { withAnimation(.easeInOut(duration: 0.4)) { page += 1 } } else { onDone() }
    }

    private func skip() {
        if StoryState.shared.firstTime { Track.prologueSkip(page + 1) }
        onDone()
    }

    private func track() {
        if StoryState.shared.firstTime { Track.prologuePage(page + 1) }
    }

    var body: some View {
        DreamSky {
            VStack(spacing: 16) {
                HStack {
                    HStack(spacing: 6) {
                        ForEach(0..<prologuePages, id: \.self) { i in
                            Circle().fill(Color.white.opacity(i <= page ? 1 : 0.45)).frame(width: i == page ? 12 : 8, height: i == page ? 12 : 8)
                        }
                    }
                    Spacer()
                    Button(tr("건너뛰기 ▶▶", "Skip ▶▶", zh: "跳过 ▶▶", hi: "छोड़ें ▶▶", es: "Saltar ▶▶", fr: "Passer ▶▶", ar: "تخطَّ ▶▶", de: "Überspringen ▶▶", pt: "Pular ▶▶", ru: "Пропустить ▶▶", ja: "スキップ ▶▶", th: "ข้าม ▶▶", vi: "Bỏ qua ▶▶", id: "Lewati ▶▶", tw: "跳過 ▶▶"), action: skip)
                        .foregroundColor(.white).font(.system(size: 15, weight: .bold))
                }
                Spacer(minLength: 0)
                PrologueArt(page: page)
                    .frame(height: 320)
                    .id(page)
                    .transition(.opacity)
                Text(prologueText(page))
                    .font(.system(size: 19, weight: .bold))
                    .foregroundColor(Color(hex: 0x4A3466))
                    .multilineTextAlignment(.center)
                    .lineSpacing(6)
                    .frame(maxWidth: .infinity)
                    .padding(.horizontal, 18).padding(.vertical, 16)
                    .background(Color.white.opacity(0.82))
                    .clipShape(RoundedRectangle(cornerRadius: 24))
                    .id("t\(page)")
                    .transition(.opacity)
                Spacer(minLength: 0)
                Button(action: next) {
                    Text(page < prologuePages - 1 ? tr("다음 ▶", "Next ▶", zh: "下一页 ▶", hi: "आगे ▶", es: "Siguiente ▶", fr: "Suivant ▶", ar: "التالي ▶", de: "Weiter ▶", pt: "Próximo ▶", ru: "Далее ▶", ja: "つぎ ▶", th: "ถัดไป ▶", vi: "Tiếp ▶", id: "Lanjut ▶", tw: "下一頁 ▶")
                                                 : tr("🐹 독립하러 가자!", "🐹 Let's go!", zh: "🐹 出发吧！", hi: "🐹 चलो चलें!", es: "🐹 ¡Vamos!", fr: "🐹 C’est parti !", ar: "🐹 هيا بنا!", de: "🐹 Los geht’s!", pt: "🐹 Vamos lá!", ru: "🐹 Вперёд!", ja: "🐹 独立しにいこう！", th: "🐹 ไปกันเลย!", vi: "🐹 Đi thôi!", id: "🐹 Ayo!", tw: "🐹 出發吧！"))
                        .font(.system(size: 18, weight: .black))
                        .foregroundColor(.white)
                        .frame(maxWidth: .infinity, minHeight: 54)
                        .background(UiColor.primary)
                        .clipShape(RoundedRectangle(cornerRadius: 20))
                }
            }
            .padding(.horizontal, 20)
            .padding(.top, 56)
            .padding(.bottom, 34)
            .contentShape(Rectangle())
            .onTapGesture(perform: next)
            .onAppear(perform: track)
            .onChange(of: page) { _ in track() }
        }
    }
}

private struct PrologueArt: View {
    let page: Int
    var body: some View {
        switch page {
        case 0:
            // 1컷: 왕관 쓴 커다란 고양이와 그 앞의 작은 햄스터들
            ZStack {
                VStack(spacing: -8) {
                    Text("👑").font(.system(size: 40))
                    Image("art_cat_idle").resizable().scaledToFit().frame(width: 240)
                }
                .floating()
                HStack(spacing: -14) {
                    Image("art_ham_idle").resizable().scaledToFit().frame(width: 72).floating(5, flip: true)
                    Image("art_ham_idle").resizable().scaledToFit().frame(width: 82).floating(5)
                    Image("art_ham_idle").resizable().scaledToFit().frame(width: 72).floating(5, flip: true)
                }
                .frame(maxHeight: .infinity, alignment: .bottom)
            }
        case 1:
            // 2컷: 햄스터들의 외침 + 무지개 깃발
            ZStack(alignment: .top) {
                HStack(alignment: .bottom, spacing: -30) {
                    Image("art_ham_happy").resizable().scaledToFit().frame(width: 120).floating(6, flip: true)
                    Image("art_ham_surprised").resizable().scaledToFit().frame(width: 170).floating()
                    Image("art_ham_happy").resizable().scaledToFit().frame(width: 120).floating(6, flip: true)
                }
                .frame(maxHeight: .infinity)
                RainbowFlag().frame(width: 90, height: 90).offset(x: 70, y: 6)
            }
        case 2:
            // 3컷: 고양이 vs 햄스터 💥
            ZStack {
                HStack(spacing: -20) {
                    Image("art_cat_surprised").resizable().scaledToFit().frame(width: 160).floating()
                    Image("art_ham_surprised").resizable().scaledToFit().frame(width: 160).floating(8, flip: true)
                }
                TimelineView(.animation) { tl in
                    let s = 1.02 + 0.17 * sin(tl.date.timeIntervalSinceReferenceDate * 2 * .pi)
                    Text("💥").font(.system(size: 56)).scaleEffect(s)
                }
            }
        default:
            // 4컷: 플레이어 햄스터 + 깃발
            ZStack(alignment: .topTrailing) {
                Image("art_ham_happy").resizable().scaledToFit().frame(width: 250).floating()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                RainbowFlag().frame(width: 84, height: 84).offset(x: -24, y: 10)
            }
        }
    }
}

// MARK: - 🌈 햄스터 나라 깃발

/// 펄럭이는 햄스터 나라 깃발 (파스텔 무지개 줄무늬)
struct RainbowFlag: View {
    private static let stripes: [Color] = [
        Color(hex: 0xFFB3C7), Color(hex: 0xFFD1A6), Color(hex: 0xFFF0A8),
        Color(hex: 0xBDEBC1), Color(hex: 0xB5D8FF), Color(hex: 0xD6C2FF),
    ]

    var body: some View {
        TimelineView(.animation) { tl in
            let phase = tl.date.timeIntervalSinceReferenceDate * 2 * .pi / 1.1
            Canvas { ctx, size in
                let w = size.width, h = size.height
                let poleX = w * 0.18
                // 깃대 + 꼭지
                ctx.fill(Path(roundedRect: CGRect(x: poleX - w * 0.03, y: h * 0.06, width: w * 0.06, height: h * 0.92), cornerRadius: 3),
                         with: .color(Color(hex: 0x9C6B3E)))
                ctx.fill(Path(ellipseIn: CGRect(x: poleX - w * 0.06, y: 0, width: w * 0.12, height: w * 0.12)), with: .color(Color(hex: 0xFFD34D)))
                // 물결치는 천
                let top = h * 0.1, fh = h * 0.42, fw = w * 0.74
                let steps = 16
                func wave(_ i: Int) -> CGFloat { CGFloat(sin(phase + Double(i) * 0.55)) * h * 0.035 * CGFloat(i) / CGFloat(steps) }
                var cloth = Path()
                cloth.move(to: CGPoint(x: poleX, y: top))
                for i in 1...steps { cloth.addLine(to: CGPoint(x: poleX + fw * CGFloat(i) / CGFloat(steps), y: top + wave(i))) }
                for i in stride(from: steps, through: 0, by: -1) { cloth.addLine(to: CGPoint(x: poleX + fw * CGFloat(i) / CGFloat(steps), y: top + fh + wave(i))) }
                cloth.closeSubpath()
                var inner = ctx
                inner.clip(to: cloth)
                let sh = (fh + h * 0.08) / CGFloat(Self.stripes.count)
                for (i, c) in Self.stripes.enumerated() {
                    inner.fill(Path(CGRect(x: poleX, y: top - h * 0.04 + CGFloat(i) * sh, width: fw + 2, height: sh + 1)), with: .color(c))
                }
                inner.fill(Path(CGRect(x: poleX, y: top - h * 0.04, width: fw, height: fh * 0.5)),
                           with: .linearGradient(Gradient(colors: [.white.opacity(0.35), .clear]), startPoint: CGPoint(x: 0, y: top), endPoint: CGPoint(x: 0, y: top + fh * 0.5)))
                ctx.stroke(cloth, with: .color(.white.opacity(0.6)), lineWidth: w * 0.012)
            }
        }
    }
}

// MARK: - 🌈 독립 엔딩
//
// 땅을 사면 나오는 7컷 엔딩 (안드로이드 Story.kt와 같은 내용). 화면을 누르면 다음 컷, 건너뛰기 가능.
// 0 고양이 왕궁에 소식 → 1 깃발 쿵 → 2 독립 축제 → 3 고양이 왕의 인정 → 4 밤의 마을
// → 5 THE END (내 기록 · 얻은 효과) → 6 쿠키 영상 (다른 왕국의 고양이들…)

private let endingPages = 7

private let endingRainbow: [Color] = [
    Color(hex: 0xFF7FAE), Color(hex: 0xFFB86B), Color(hex: 0xFFE066),
    Color(hex: 0x8EDB9F), Color(hex: 0x7FB8FF), Color(hex: 0xB58CFF),
]

private func endingSky(_ page: Int) -> [Color] {
    switch page {
    case 2: return [Color(hex: 0x2E2463), Color(hex: 0x5B3F8F), Color(hex: 0xB06AA8)]
    case 4: return [Color(hex: 0x141A3D), Color(hex: 0x2A2F6B), Color(hex: 0x4B3F7A)]
    case 6: return [Color(hex: 0x14101F), Color(hex: 0x2B2140), Color(hex: 0x4A3550)]
    default: return [Color(hex: 0x8F86D9), Color(hex: 0xC6A8E8), Color(hex: 0xF6C9DE)]
    }
}

private func endingText(_ page: Int, _ n: String) -> String {
    switch page {
    case 0:
        return tr("고양이 왕궁에 놀라운 소식이 날아들었어요.\n\"꼬마 햄스터가… 10만 점을 모았다고?!\"",
                  "Shocking news reached the Cat Palace.\n\"A little hamster collected… 100,000 points?!\"",
                  zh: "惊人的消息传到了猫咪王宫。\n“一只小仓鼠……攒到了 10 万分？！”",
                  hi: "बिल्ली महल में चौंकाने वाली ख़बर पहुँची।\n\"एक छोटे हैम्स्टर ने… 1,00,000 अंक जमा कर लिए?!\"", es: "Una noticia impactante llegó al Palacio Gatuno.\n\"¿Un pequeño hámster juntó… 100.000 puntos?!\"", fr: "Une nouvelle choc parvint au Palais des chats.\n« Un petit hamster a réuni… 100 000 points ?! »", ar: "وصل خبر صادم إلى قصر القطط.\n\"هامستر صغير جمع… 100,000 نقطة؟!\"", de: "Eine Schocknachricht erreichte den Katzenpalast.\n„Ein kleiner Hamster hat … 100.000 Punkte gesammelt?!“", pt: "Uma notícia chocante chegou ao Palácio dos Gatos.\n\"Um pequeno hamster juntou… 100.000 pontos?!\"", ru: "В Кошачий дворец пришла шокирующая весть.\n«Маленький хомяк набрал… 100 000 очков?!»", ja: "ネコ王宮におどろきの知らせが届きました。\n「ちびハムスターが…10万点を集めただと！？」", th: "ข่าวช็อกถึงวังแมว\n\"แฮมสเตอร์ตัวน้อยสะสมได้… 100,000 แต้ม?!\"", vi: "Tin sốc truyền đến Cung điện Mèo.\n\"Một chú hamster nhỏ đã gom được… 100.000 điểm?!\"", id: "Kabar mengejutkan sampai ke Istana Kucing.\n\"Seekor hamster kecil mengumpulkan… 100.000 poin?!\"", tw: "驚人的消息傳到了貓咪王宮。\n「一隻小倉鼠……攢到了 10 萬分？！」")
    case 1:
        return tr("고양이 왕국 한가운데,\n🚩 깃발을 쿵! 꽂은 건 바로 \(n)!",
                  "Right in the middle of the Cat Kingdom,\n\(n) planted the 🚩 flag with a THUD!",
                  zh: "在猫咪王国的正中央，\n“咚！”插下 🚩 旗帜的正是 \(n)！",
                  hi: "बिल्ली राज्य के ठीक बीच में\n\(n) ने धम्म से 🚩 झंडा गाड़ दिया!", es: "Justo en medio del Reino Gatuno,\n¡\(n) clavó la 🚩 bandera de un golpe!", fr: "En plein milieu du Royaume des chats,\n\(n) planta le 🚩 drapeau d’un grand coup !", ar: "في قلب مملكة القطط تمامًا،\nغرس \(n) 🚩 العلم بقوة!", de: "Mitten im Katzenreich\nrammte \(n) mit einem RUMS die 🚩 Flagge in den Boden!", pt: "Bem no meio do Reino dos Gatos,\n\(n) fincou a 🚩 bandeira com tudo!", ru: "В самом центре Кошачьего королевства\n\(n) с размаху водрузил 🚩 флаг!", ja: "ネコ王国のまんなかに\n🚩 旗をドン！と立てたのは \(n)！", th: "กลางอาณาจักรแมว\n\(n) ปัก 🚩 ธงลงไป ปึก!", vi: "Ngay giữa Vương quốc Mèo,\n\(n) cắm 🚩 lá cờ xuống, PHẬP!", id: "Tepat di tengah Kerajaan Kucing,\n\(n) menancapkan 🚩 bendera, JLEB!", tw: "在貓咪王國的正中央，\n「咚！」插下 🚩 旗幟的正是 \(n)！")
    case 2:
        return tr("숨어 있던 햄스터들이 하나둘 모여들었어요.\n밤새도록 🎆 독립 축제가 열렸답니다!",
                  "Hamsters came out of hiding one by one.\nThe 🎆 Independence Festival lasted all night!",
                  zh: "躲起来的仓鼠们一只只聚了过来。\n🎆 独立庆典热闹了一整夜！",
                  hi: "हैम्स्टर एक-एक करके छिपने की जगहों से निकले।\n🎆 आज़ादी का उत्सव पूरी रात चला!", es: "Los hámsteres salieron de sus escondites uno a uno.\n¡El 🎆 Festival de la Independencia duró toda la noche!", fr: "Les hamsters sortirent de leurs cachettes un à un.\nLa 🎆 Fête de l’indépendance dura toute la nuit !", ar: "خرجت الهامسترات من مخابئها واحدًا تلو الآخر.\nواستمر 🎆 مهرجان الاستقلال طوال الليل!", de: "Die Hamster kamen einer nach dem anderen aus ihren Verstecken.\nDas 🎆 Unabhängigkeitsfest dauerte die ganze Nacht!", pt: "Os hamsters saíram dos esconderijos um a um.\nA 🎆 Festa da Independência durou a noite toda!", ru: "Хомяки один за другим выбрались из укрытий.\n🎆 Праздник независимости длился всю ночь!", ja: "かくれていたハムスターたちが集まってきて、\n🎆 独立のお祭りは夜どおし続きました！", th: "แฮมสเตอร์ออกมาจากที่ซ่อนทีละตัว\n🎆 เทศกาลอิสรภาพจัดกันทั้งคืน!", vi: "Từng chú hamster rời chỗ trốn bước ra.\n🎆 Lễ hội Độc lập kéo dài suốt đêm!", id: "Satu per satu hamster keluar dari persembunyian.\n🎆 Pesta Kemerdekaan berlangsung semalaman!", tw: "躲起來的倉鼠們一隻隻聚了過來。\n🎆 獨立慶典熱鬧了一整夜！")
    case 3:
        return tr("고양이 왕이 왕관을 살짝 들어 인사했어요.\n\"…인정한다, 꼬마. 이제 너희 땅이다.\"",
                  "The Cat King tipped his crown.\n\"…Well played, little one. This land is yours.\"",
                  zh: "猫咪国王轻轻抬起王冠致意。\n“……我认了，小家伙。这是你们的土地了。”",
                  hi: "बिल्ली राजा ने अपना मुकुट झुकाया।\n\"…शाबाश, नन्हे। यह ज़मीन तुम्हारी है।\"", es: "El Rey Gato inclinó su corona.\n\"…Bien jugado, pequeño. Esta tierra es tuya.\"", fr: "Le Roi des chats inclina sa couronne.\n« …Bien joué, petit. Cette terre est à toi. »", ar: "أمال ملك القطط تاجه.\n\"…أحسنت أيها الصغير. هذه الأرض لك.\"", de: "Der Katzenkönig neigte seine Krone.\n„… Gut gespielt, Kleiner. Dieses Land gehört dir.“", pt: "O Rei Gato inclinou a coroa.\n\"…Muito bem, pequeno. Esta terra é sua.\"", ru: "Кошачий король склонил корону.\n«…Славно сыграно, малыш. Эта земля твоя».", ja: "ネコの王さまが王冠をちょっと上げてあいさつ。\n「…みとめよう、ちびすけ。ここはおまえたちの土地だ」", th: "ราชาแมวถอดมงกุฎคำนับ\n\"…เก่งมาก เจ้าตัวน้อย ดินแดนนี้เป็นของเจ้า\"", vi: "Vua Mèo ngả mũ miện.\n\"…Giỏi lắm, nhóc. Vùng đất này là của ngươi.\"", id: "Raja Kucing mengangkat mahkotanya.\n\"…Hebat, si kecil. Lahan ini milikmu.\"", tw: "貓咪國王輕輕抬起王冠致意。\n「……我認了，小家夥。這是你們的土地了。」")
    case 4:
        return tr("작은 집들에 하나둘 불이 켜지고…\n이곳은 이제 🏡 '\(n) 마을'이에요.",
                  "One by one, lights came on in the little houses…\nThis is now 🏡 '\(n) Village'.",
                  zh: "小房子里一盏盏亮起了灯……\n这里现在是 🏡「\(n) 村」。",
                  hi: "छोटे घरों में एक-एक करके बत्तियाँ जलीं…\nअब यह 🏡 '\(n) गाँव' है।", es: "Una a una, se encendieron las luces de las casitas…\nAhora esto es 🏡 'Aldea \(n)'.", fr: "Une à une, les lumières s’allumèrent dans les petites maisons…\nC’est désormais 🏡 « Village de \(n) ».", ar: "أُضيئت الأنوار في البيوت الصغيرة واحدًا تلو الآخر…\nهذه الآن 🏡 'قرية \(n)'.", de: "Nach und nach gingen in den kleinen Häusern die Lichter an …\nDas ist jetzt 🏡 „\(n)-Dorf“.", pt: "Uma a uma, as luzes das casinhas se acenderam…\nAgora aqui é 🏡 'Vila \(n)'.", ru: "Один за другим в домиках зажглись огни…\nТеперь это 🏡 «Деревня \(n)».", ja: "小さな家にひとつ、またひとつと明かりがともり…\nここはもう 🏡「\(n) 村」です。", th: "ไฟในบ้านหลังน้อยค่อยๆ สว่างขึ้นทีละหลัง…\nที่นี่คือ 🏡 'หมู่บ้าน\(n)' แล้ว", vi: "Từng ngọn đèn sáng lên trong những ngôi nhà nhỏ…\nNơi đây giờ là 🏡 'Làng \(n)'.", id: "Satu per satu lampu menyala di rumah-rumah kecil…\nKini inilah 🏡 'Desa \(n)'.", tw: "小房子裡一盞盞亮起了燈……\n這裡現在是 🏡「\(n) 村」。")
    case 6:
        return tr("…그런데 구름 너머 다른 고양이 왕국에도\n이 소식이 전해졌어요. 👀",
                  "…but beyond the clouds, other Cat Kingdoms\nheard the news too. 👀",
                  zh: "……然而，云的另一边，其他猫咪王国\n也听说了这个消息。👀",
                  hi: "…पर बादलों के पार, दूसरे बिल्ली राज्यों ने\nभी यह ख़बर सुन ली। 👀", es: "…pero más allá de las nubes, otros Reinos Gatunos\ntambién oyeron la noticia. 👀", fr: "…mais au-delà des nuages, d’autres Royaumes des chats\nont aussi entendu la nouvelle. 👀", ar: "…لكن خلف السحاب، سمعت ممالك قطط أخرى\nالخبر أيضًا. 👀", de: "… doch jenseits der Wolken haben auch andere Katzenreiche\ndavon gehört. 👀", pt: "…mas além das nuvens, outros Reinos dos Gatos\ntambém ouviram a notícia. 👀", ru: "…но за облаками другие Кошачьи королевства\nтоже услышали эту весть. 👀", ja: "…でも、雲の向こうのほかのネコ王国にも\nこの知らせが届いていました。👀", th: "…แต่ไกลออกไปหลังเมฆ อาณาจักรแมวอื่นๆ\nก็ได้ยินข่าวนี้เหมือนกัน 👀", vi: "…nhưng bên kia những đám mây, các Vương quốc Mèo khác\ncũng đã nghe tin. 👀", id: "…tapi di balik awan, Kerajaan Kucing lainnya\njuga mendengar kabar ini. 👀", tw: "……然而，雲的另一邊，其他貓咪王國\n也聽說了這個消息。👀")
    default:
        return ""
    }
}

/// 독립 햄스터가 받는 효과 목록 (엔딩 크레딧 · 상점 설명)
func landPerks() -> [String] {
    let h = Shop.landHarvestCoins
    return [
        tr("🌾 매일 출석하면 땅 수확 💰 +\(h)", "🌾 Land harvest: 💰 +\(h) every check-in", zh: "🌾 每天签到收获 💰 +\(h)", hi: "🌾 ज़मीन की फ़सल: हर हाज़िरी पर 💰 +\(h)", es: "🌾 Cosecha de la tierra: 💰 +\(h) en cada asistencia", fr: "🌾 Récolte : 💰 +\(h) à chaque présence", ar: "🌾 حصاد الأرض: 💰 +\(h) مع كل تسجيل حضور", de: "🌾 Landernte: 💰 +\(h) bei jedem Check-in", pt: "🌾 Colheita da terra: 💰 +\(h) a cada presença", ru: "🌾 Урожай с земли: 💰 +\(h) за каждую отметку", ja: "🌾 毎日の出席で収穫 💰 +\(h)", th: "🌾 เก็บเกี่ยวดินแดน: 💰 +\(h) ทุกครั้งที่เช็กอิน", vi: "🌾 Thu hoạch vùng đất: 💰 +\(h) mỗi lần điểm danh", id: "🌾 Panen lahan: 💰 +\(h) tiap absen", tw: "🌾 每天簽到收穫 💰 +\(h)"),
        tr("🚩 공격하면 상대 방울에 무지개 깃발", "🚩 Rainbow flag on bubbles you hit", zh: "🚩 攻击时在对方泡泡插上彩虹旗", hi: "🚩 जिन बबल पर हमला करें उन पर इंद्रधनुषी झंडा", es: "🚩 Bandera arcoíris en las burbujas que golpeas", fr: "🚩 Drapeau arc-en-ciel sur les bulles que tu touches", ar: "🚩 علم قوس قزح على الفقاعات التي تصيبها", de: "🚩 Regenbogenflagge auf Blasen, die du triffst", pt: "🚩 Bandeira arco-íris nas bolhas que você atinge", ru: "🚩 Радужный флаг на пузырях, по которым вы бьёте", ja: "🚩 攻撃した泡に虹の旗", th: "🚩 ธงสายรุ้งบนฟองที่คุณโจมตี", vi: "🚩 Cờ cầu vồng trên bong bóng bạn đánh trúng", id: "🚩 Bendera pelangi di gelembung yang kamu serang", tw: "🚩 攻擊時在對方泡泡插上彩虹旗"),
        tr("🏳️ 대전 입장 때 무지개 카드와 깃발", "🏳️ Rainbow card & flag when a battle starts", zh: "🏳️ 对战入场时的彩虹卡片和旗帜", hi: "🏳️ मुकाबला शुरू होने पर इंद्रधनुषी कार्ड और झंडा", es: "🏳️ Tarjeta y bandera arcoíris al empezar la batalla", fr: "🏳️ Carte et drapeau arc-en-ciel au début du combat", ar: "🏳️ بطاقة وعلم قوس قزح عند بدء المباراة", de: "🏳️ Regenbogenkarte und -flagge zum Duellstart", pt: "🏳️ Cartão e bandeira arco-íris no início da batalha", ru: "🏳️ Радужная карточка и флаг в начале боя", ja: "🏳️ 対戦入場で虹のカードと旗", th: "🏳️ การ์ดและธงสายรุ้งเมื่อเริ่มแข่ง", vi: "🏳️ Thẻ & cờ cầu vồng khi trận bắt đầu", id: "🏳️ Kartu & bendera pelangi saat laga dimulai", tw: "🏳️ 對戰入場時的彩虹卡片和旗幟"),
        tr("🌈 칭호 '독립 햄스터' · 랭킹 깃발", "🌈 'Free Hamster' title · flag on the ranking", zh: "🌈 称号“独立仓鼠”· 排行榜旗帜", hi: "🌈 'आज़ाद हैम्स्टर' खिताब · रैंकिंग में झंडा", es: "🌈 Título de 'Hámster Libre' · bandera en el ranking", fr: "🌈 Titre « Hamster libre » · drapeau dans le classement", ar: "🌈 لقب 'الهامستر الحر' · علم في الترتيب", de: "🌈 Titel „Freier Hamster“ · Flagge im Ranking", pt: "🌈 Título 'Hamster Livre' · bandeira no ranking", ru: "🌈 Титул «Свободный хомяк» · флаг в рейтинге", ja: "🌈 称号「独立ハムスター」· ランキングの旗", th: "🌈 ฉายา 'แฮมสเตอร์อิสระ' · ธงในกระดานอันดับ", vi: "🌈 Danh hiệu 'Hamster Độc lập' · cờ trên bảng xếp hạng", id: "🌈 Gelar 'Hamster Merdeka' · bendera di peringkat", tw: "🌈 稱號「獨立倉鼠」· 排行榜旗幟"),
    ]
}

/// 🌈 땅을 사면 나오는 독립 엔딩 (7컷)
struct LandEnding: View {
    var name: String?
    var wins: Int? = nil
    var landAt: Date? = nil
    var onDismiss: () -> Void
    @State private var page = 0

    private var n: String { name ?? tr("꼬마 햄스터", "Little Hamster", zh: "小仓鼠", hi: "नन्हा हैम्स्टर", es: "Pequeño Hámster", fr: "Petit Hamster", ar: "الهامستر الصغير", de: "Kleiner Hamster", pt: "Pequeno Hamster", ru: "Маленький хомяк", ja: "ちびハムスター", th: "แฮมสเตอร์ตัวน้อย", vi: "Hamster Nhỏ", id: "Hamster Kecil", tw: "小倉鼠") }

    private func next() {
        if page < endingPages - 1 { withAnimation(.easeInOut(duration: 0.5)) { page += 1 } } else { onDismiss() }
    }

    var body: some View {
        DreamSky(colors: endingSky(page)) {
            VStack(spacing: 16) {
                HStack {
                    HStack(spacing: 6) {
                        ForEach(0..<endingPages, id: \.self) { i in
                            Circle().fill(Color.white.opacity(i <= page ? 1 : 0.45)).frame(width: i == page ? 12 : 8, height: i == page ? 12 : 8)
                        }
                    }
                    Spacer()
                    Button(tr("건너뛰기 ▶▶", "Skip ▶▶", zh: "跳过 ▶▶", hi: "छोड़ें ▶▶", es: "Saltar ▶▶", fr: "Passer ▶▶", ar: "تخطَّ ▶▶", de: "Überspringen ▶▶", pt: "Pular ▶▶", ru: "Пропустить ▶▶", ja: "スキップ ▶▶", th: "ข้าม ▶▶", vi: "Bỏ qua ▶▶", id: "Lewati ▶▶", tw: "跳過 ▶▶"), action: onDismiss)
                        .foregroundColor(.white).font(.system(size: 15, weight: .bold))
                }
                Spacer(minLength: 0)
                Group {
                    if page == 5 {
                        EndingCredits(name: n, wins: wins, landAt: landAt)
                    } else {
                        VStack(spacing: 16) {
                            EndingArt(page: page, name: n).frame(height: 330)
                            caption
                            if page == 6 { ToBeContinued() }
                        }
                    }
                }
                .id(page)
                .transition(.opacity)
                Spacer(minLength: 0)
                Button(action: next) {
                    Text(page < endingPages - 1 ? tr("다음 ▶", "Next ▶", zh: "下一页 ▶", hi: "आगे ▶", es: "Siguiente ▶", fr: "Suivant ▶", ar: "التالي ▶", de: "Weiter ▶", pt: "Próximo ▶", ru: "Далее ▶", ja: "つぎ ▶", th: "ถัดไป ▶", vi: "Tiếp ▶", id: "Lanjut ▶", tw: "下一頁 ▶")
                                                : tr("🌈 우리 마을로", "🌈 Back to my village", zh: "🌈 回到我们的村子", hi: "🌈 अपने गाँव लौटें", es: "🌈 Volver a mi aldea", fr: "🌈 Retour à mon village", ar: "🌈 العودة إلى قريتي", de: "🌈 Zurück in mein Dorf", pt: "🌈 Voltar à minha vila", ru: "🌈 Назад в мою деревню", ja: "🌈 ぼくらの村へ", th: "🌈 กลับหมู่บ้านของฉัน", vi: "🌈 Về làng của tôi", id: "🌈 Kembali ke desaku", tw: "🌈 回到我們的村子"))
                        .font(.system(size: 18, weight: .black))
                        .foregroundColor(.white)
                        .frame(maxWidth: .infinity, minHeight: 54)
                        .background(UiColor.primary)
                        .clipShape(RoundedRectangle(cornerRadius: 20))
                }
            }
            .padding(.horizontal, 20)
            .padding(.top, 56)
            .padding(.bottom, 34)
            .contentShape(Rectangle())
            .onTapGesture(perform: next)
        }
        // 🎵 엔딩 전용 곡
        .onAppear { Music.shared.play("bgm_ending") }
        .onDisappear { Music.shared.playLobby() }
    }

    private var caption: some View {
        Text(endingText(page, n))
            .font(.system(size: 18, weight: .bold))
            .foregroundColor(Color(hex: 0x4A3466))
            .multilineTextAlignment(.center)
            .lineSpacing(6)
            .frame(maxWidth: .infinity)
            .padding(.horizontal, 18).padding(.vertical, 16)
            .background(Color.white.opacity(0.86))
            .clipShape(RoundedRectangle(cornerRadius: 24))
    }
}

private struct ToBeContinued: View {
    var body: some View {
        TimelineView(.animation) { tl in
            let a = 0.675 + 0.325 * sin(tl.date.timeIntervalSinceReferenceDate * .pi / 0.9)
            Text(tr("다음 이야기에 계속…", "To be continued…", zh: "未完待续…", hi: "कहानी जारी रहेगी…", es: "Continuará…", fr: "À suivre…", ar: "يتبع…", de: "Fortsetzung folgt…", pt: "Continua…", ru: "Продолжение следует…", ja: "つづく…", th: "โปรดติดตามตอนต่อไป…", vi: "Còn tiếp…", id: "Bersambung…", tw: "未完待續…")).font(.system(size: 20, weight: .black)).foregroundColor(.white.opacity(a))
        }
    }
}

private struct EndingArt: View {
    let page: Int
    let name: String
    var body: some View {
        switch page {
        case 0: PalaceNews()
        case 1: FlagPlant()
        case 2: Festival()
        case 3: KingBows()
        case 4: NightVillage(name: name)
        default: CloudCats()
        }
    }
}

/// 초록 언덕 + 작은 꽃 (night면 어둡게)
private struct Hill: View {
    var night = false
    var body: some View {
        Canvas { ctx, size in
            let a = night ? Color(hex: 0x3E6B5A) : Color(hex: 0x9BD58A)
            let b = night ? Color(hex: 0x4F7F69) : Color(hex: 0xB9E7A5)
            ctx.fill(Path(ellipseIn: CGRect(x: -size.width * 0.1, y: size.height * 0.25, width: size.width * 1.2, height: size.height * 1.5)), with: .color(a))
            ctx.fill(Path(ellipseIn: CGRect(x: size.width * 0.08, y: size.height * 0.32, width: size.width * 0.84, height: size.height * 0.55)), with: .color(b))
            if !night {
                for (fx, fy) in [(0.15, 0.62), (0.3, 0.48), (0.72, 0.52), (0.86, 0.66)] {
                    let c = CGPoint(x: size.width * fx, y: size.height * fy)
                    ctx.fill(Path(ellipseIn: CGRect(x: c.x - 3.5, y: c.y - 3.5, width: 7, height: 7)), with: .color(Color(hex: 0xFFB3CF)))
                    ctx.fill(Path(ellipseIn: CGRect(x: c.x - 1.5, y: c.y - 1.5, width: 3, height: 3)), with: .color(Color(hex: 0xFFE066)))
                }
            }
        }
    }
}

/// 0컷: 깜짝 놀란 고양이 왕에게 편지가 날아옴
private struct PalaceNews: View {
    @State private var flown = false
    var body: some View {
        ZStack {
            // 왕궁 기둥
            HStack {
                pillar
                Spacer()
                pillar
            }
            .padding(.horizontal, 12)
            VStack(spacing: -8) {
                Text("👑").font(.system(size: 40))
                Image("art_cat_surprised").resizable().scaledToFit().frame(width: 240)
            }
            .floating()
            TimelineView(.animation) { tl in
                let s = 1.02 + 0.13 * sin(tl.date.timeIntervalSinceReferenceDate * 2 * .pi / 0.76)
                Text("‼️").font(.system(size: 34)).scaleEffect(s)
            }
            .offset(x: 92, y: -96)
            Text("📜").font(.system(size: 44))
                .rotationEffect(.degrees(flown ? 0 : 360))
                .offset(x: flown ? -70 : -190, y: flown ? 80 : 120)
        }
        .onAppear { withAnimation(.easeOut(duration: 1.1)) { flown = true } }
    }

    private var pillar: some View {
        VStack(spacing: 0) {
            RoundedRectangle(cornerRadius: 6).fill(.white.opacity(0.35)).frame(width: 36, height: 16)
            RoundedRectangle(cornerRadius: 8).fill(.white.opacity(0.35)).frame(width: 22)
        }
        .padding(.vertical, 20)
    }
}

/// 1컷: 깃발이 하늘에서 떨어져 쿵! 화면이 흔들림
private struct FlagPlant: View {
    @State private var planted = false
    @State private var shake: CGFloat = 0
    @State private var dust = false
    var body: some View {
        ZStack(alignment: .bottom) {
            Hill().frame(height: 100)
            RainbowFlag().frame(width: 170, height: 170)
                .offset(x: 50, y: planted ? -110 : -480)
            Image("art_ham_happy").resizable().scaledToFit().frame(width: 190)
                .floating(6)
                .offset(x: -70, y: -30)
            // 먼지
            HStack(spacing: dust ? 60 : 4) {
                ForEach(0..<4, id: \.self) { _ in Circle().fill(.white.opacity(dust ? 0 : 0.7)).frame(width: 14, height: 14) }
            }
            .offset(x: 20, y: -100)
            .opacity(planted ? 1 : 0)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .modifier(Shake(amount: shake))
        .onAppear {
            withAnimation(.easeIn(duration: 0.42).delay(0.25)) { planted = true }
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.67) {
                Music.shared.sfx(.markStamp)
                withAnimation(.easeOut(duration: 0.5)) { shake = 1 }
                withAnimation(.easeOut(duration: 0.8)) { dust = true }
            }
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.9) { Music.shared.sfx(.rankUp) }
        }
    }
}

/// 쿵! 흔들림: amount가 0→1로 가는 동안 좌우로 몇 번 흔들리다 멈춤
private struct Shake: GeometryEffect {
    var amount: CGFloat
    var animatableData: CGFloat {
        get { amount }
        set { amount = newValue }
    }
    func effectValue(size: CGSize) -> ProjectionTransform {
        let x = 14 * (1 - amount) * CGFloat(sin(Double(amount) * .pi * 8))
        return ProjectionTransform(CGAffineTransform(translationX: x, y: 0))
    }
}

/// 2컷: 폭죽이 터지고 햄스터들이 줄지어 콩콩
private struct Festival: View {
    var body: some View {
        TimelineView(.animation) { tl in
            let ph = tl.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 2.4) / 2.4
            ZStack(alignment: .bottom) {
                Canvas { ctx, size in drawFireworks(&ctx, size, ph) }
                Hill(night: true).frame(height: 70)
                HStack(alignment: .bottom, spacing: -22) {
                    ForEach(0..<5, id: \.self) { i in
                        let hop = abs(sin((ph * 4 + Double(i) * 0.37) * .pi)) * 26
                        Image(i == 2 ? "art_ham_happy" : "art_ham_idle").resizable().scaledToFit()
                            .frame(width: i == 2 ? 120 : 86)
                            .offset(y: -hop)
                    }
                }
                .padding(.bottom, 18)
                RainbowFlag().frame(width: 80, height: 80)
                    .frame(maxWidth: .infinity, alignment: .trailing)
                    .offset(x: -8, y: -80)
            }
        }
        .onAppear { Music.shared.sfx(.weekly) }
    }

    private func drawFireworks(_ ctx: inout GraphicsContext, _ size: CGSize, _ ph: Double) {
        let spots: [(CGFloat, CGFloat)] = [(0.2, 0.18), (0.75, 0.12), (0.5, 0.3), (0.88, 0.38), (0.12, 0.42)]
        for (k, spot) in spots.enumerated() {
            let q = CGFloat((ph + Double(k) / Double(spots.count)).truncatingRemainder(dividingBy: 1))
            let c = CGPoint(x: size.width * spot.0, y: size.height * spot.1)
            if q < 0.18 {
                let up = q / 0.18
                let p = CGPoint(x: c.x, y: c.y + (1 - up) * size.height * 0.4)
                ctx.fill(Path(ellipseIn: CGRect(x: p.x - 3, y: p.y - 3, width: 6, height: 6)), with: .color(.white))
                continue
            }
            let b = (q - 0.18) / 0.82
            let r: CGFloat = 26 + b * 44
            for i in 0..<14 {
                let ang = CGFloat(i) / 14 * .pi * 2
                let col = endingRainbow[(i + k) % endingRainbow.count].opacity(Double(1 - b))
                let fall = b * b * 30
                let p = CGPoint(x: c.x + CGFloat(cos(Double(ang))) * r, y: c.y + CGFloat(sin(Double(ang))) * r + fall)
                let tail = CGPoint(x: c.x + CGFloat(cos(Double(ang))) * r * 0.6, y: c.y + CGFloat(sin(Double(ang))) * r * 0.6 + fall * 0.6)
                var line = Path()
                line.move(to: tail)
                line.addLine(to: p)
                ctx.stroke(line, with: .color(col.opacity(0.5)), lineWidth: 2)
                ctx.fill(Path(ellipseIn: CGRect(x: p.x - 3.5, y: p.y - 3.5, width: 7, height: 7)), with: .color(col))
            }
        }
    }
}

/// 3컷: 고양이 왕이 왕관을 들어 인사
private struct KingBows: View {
    @State private var bow = false
    var body: some View {
        ZStack {
            Text("👑").font(.system(size: 40))
                .rotationEffect(.degrees(bow ? -24 : 0))
                .offset(x: bow ? -12 : -40, y: bow ? -158 : -118)
            Image("art_cat_idle").resizable().scaledToFit().frame(width: 210)
                .rotationEffect(.degrees(bow ? -6 : 0))
                .offset(x: -40, y: -4)
            Image("art_ham_happy").resizable().scaledToFit().frame(width: 130)
                .floating(5, flip: true)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing)
                .offset(x: -10, y: -20)
            if bow {
                Text("✨").font(.system(size: 30)).offset(x: 60, y: 40).transition(.scale)
            }
        }
        .floating(4)
        .onAppear { withAnimation(.easeInOut(duration: 0.9).delay(0.5)) { bow = true } }
    }
}

/// 4컷: 밤의 마을. 집집마다 창문에 불이 하나씩 켜지고 팻말이 섬
private struct NightVillage: View {
    let name: String
    @State private var start = Date()
    private static let houses: [(CGFloat, CGFloat, CGFloat)] = [(0.06, 0.62, 0.2), (0.3, 0.52, 0.26), (0.6, 0.58, 0.22), (0.8, 0.66, 0.17)]

    var body: some View {
        TimelineView(.animation) { tl in
            let el = tl.date.timeIntervalSince(start)
            let lights = min(1, el / 2.2)
            let glow = 0.875 + 0.125 * sin(tl.date.timeIntervalSinceReferenceDate * .pi / 1.2)
            ZStack(alignment: .bottom) {
                Canvas { ctx, size in draw(&ctx, size, lights, glow) }
                Hill(night: true).frame(height: 80)
                VStack(spacing: 0) {
                    Text(tr("🏡 \(name) 마을", "🏡 \(name) Village", zh: "🏡 \(name) 村", hi: "🏡 \(name) गाँव", es: "🏡 Aldea \(name)", fr: "🏡 Village de \(name)", ar: "🏡 قرية \(name)", de: "🏡 \(name)-Dorf", pt: "🏡 Vila \(name)", ru: "🏡 Деревня \(name)", ja: "🏡 \(name) 村", th: "🏡 หมู่บ้าน\(name)", vi: "🏡 Làng \(name)", id: "🏡 Desa \(name)", tw: "🏡 \(name) 村"))
                        .font(.system(size: 15, weight: .black)).foregroundColor(Color(hex: 0x5A3A1E)).lineLimit(1)
                        .padding(.horizontal, 10).padding(.vertical, 6)
                        .background(RoundedRectangle(cornerRadius: 8).fill(Color(hex: 0xE9C38E)))
                    Rectangle().fill(Color(hex: 0x9C6B3E)).frame(width: 6, height: 30)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.leading, 18).padding(.bottom, 34)
                .opacity(min(1, max(0, (lights - 0.6) / 0.4)))
                RainbowFlag().frame(width: 70, height: 70)
                    .frame(maxWidth: .infinity, alignment: .trailing)
                    .offset(x: -14, y: -74)
            }
        }
        .onAppear { start = Date() }
    }

    private func draw(_ ctx: inout GraphicsContext, _ size: CGSize, _ lights: Double, _ glow: Double) {
        // 🌙 달
        let moon = CGPoint(x: size.width * 0.82, y: size.height * 0.14)
        func disc(_ c: CGPoint, _ r: CGFloat) -> Path { Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)) }
        ctx.fill(disc(moon, 46), with: .color(Color(hex: 0xFFF3B0).opacity(0.25)))
        ctx.fill(disc(moon, 28), with: .color(Color(hex: 0xFFF3B0)))
        ctx.fill(disc(CGPoint(x: moon.x + 12, y: moon.y - 6), 24), with: .color(Color(hex: 0x2A2F6B)))
        for (i, h) in Self.houses.enumerated() {
            let w = size.width * h.2
            let x = size.width * h.0
            let top = size.height * h.1
            let hh = w * 0.75
            var roof = Path()
            roof.move(to: CGPoint(x: x - w * 0.08, y: top))
            roof.addLine(to: CGPoint(x: x + w / 2, y: top - w * 0.5))
            roof.addLine(to: CGPoint(x: x + w * 1.08, y: top))
            roof.closeSubpath()
            ctx.fill(Path(CGRect(x: x, y: top, width: w, height: hh)), with: .color(Color(hex: 0x6E5A8F)))
            ctx.fill(roof, with: .color(Color(hex: 0xB0557E)))
            let on = lights * Double(Self.houses.count) > Double(i) + 0.3
            let win = on ? Color(hex: 0xFFE27A).opacity(glow) : Color(hex: 0x3B3160)
            if on { ctx.fill(disc(CGPoint(x: x + w * 0.3, y: top + hh * 0.38), w * 0.5), with: .color(Color(hex: 0xFFE27A).opacity(0.18 * glow))) }
            ctx.fill(Path(CGRect(x: x + w * 0.16, y: top + hh * 0.22, width: w * 0.26, height: hh * 0.3)), with: .color(win))
            ctx.fill(Path(CGRect(x: x + w * 0.58, y: top + hh * 0.22, width: w * 0.26, height: hh * 0.3)), with: .color(win))
            ctx.fill(Path(CGRect(x: x + w * 0.4, y: top + hh * 0.58, width: w * 0.2, height: hh * 0.42)), with: .color(Color(hex: 0x4A3466)))
        }
    }
}

/// 6컷 (쿠키 영상): 구름 사이로 낯선 고양이 그림자들이 빼꼼
private struct CloudCats: View {
    private static let cats: [(CGFloat, CGFloat, CGFloat)] = [(-110, -40, 120), (0, -90, 150), (110, -30, 120)]
    var body: some View {
        TimelineView(.animation) { tl in
            let bob = tl.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 2.6) / 2.6
            ZStack {
                ForEach(0..<3, id: \.self) { i in
                    let c = Self.cats[i]
                    let up = CGFloat(sin((bob + Double(i) * 0.3) * 2 * .pi)) * 8
                    let blink: CGFloat = (bob * 3 + Double(i) * 0.4).truncatingRemainder(dividingBy: 1) < 0.08 ? 0.1 : 1
                    ZStack {
                        Image("art_cat_idle").resizable().scaledToFit().frame(width: c.2)
                            .colorMultiply(.black).opacity(0.92)
                        // 뾰족 귀 (방울 그림이라 실루엣이 동그라미뿐이어서)
                        Canvas { ctx, size in
                            for sx in [CGFloat(-1), 1] {
                                var ear = Path()
                                ear.move(to: CGPoint(x: size.width * (0.5 + sx * 0.08), y: size.height * 0.3))
                                ear.addLine(to: CGPoint(x: size.width * (0.5 + sx * 0.3), y: size.height * 0.04))
                                ear.addLine(to: CGPoint(x: size.width * (0.5 + sx * 0.36), y: size.height * 0.42))
                                ear.closeSubpath()
                                ctx.fill(ear, with: .color(Color(hex: 0x0B0814)))
                            }
                        }
                        .frame(width: c.2, height: c.2)
                        HStack(spacing: c.2 * 0.14) {
                            Ellipse().fill(Color(hex: 0xFFE066)).frame(width: 10, height: 12 * blink)
                            Ellipse().fill(Color(hex: 0xFFE066)).frame(width: 10, height: 12 * blink)
                        }
                        .offset(y: -c.2 * 0.02)
                    }
                    .offset(x: c.0, y: c.1 + up)
                }
                Canvas { ctx, size in
                    let cloud = Color(hex: 0x6B5A86)
                    for i in 0...6 {
                        let r = size.width * 0.15
                        let c = CGPoint(x: size.width * CGFloat(i) / 6, y: size.height * 0.72 + CGFloat(i % 2) * 16)
                        ctx.fill(Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)), with: .color(cloud))
                    }
                    ctx.fill(Path(CGRect(x: 0, y: size.height * 0.76, width: size.width, height: size.height * 0.24)), with: .color(cloud))
                }
            }
        }
    }
}

/// 5컷: THE END. 내 기록 + 독립 햄스터가 된 뒤 얻은 효과
private struct EndingCredits: View {
    let name: String
    let wins: Int?
    let landAt: Date?
    @State private var pop = false

    private var stats: String {
        var list: [String] = []
        if let d = landAt {
            let f = DateFormatter()
            f.locale = Locale(identifier: "en_US_POSIX")
            f.dateFormat = "yyyy.MM.dd"
            let s = f.string(from: d)
            list.append(tr("🗓 독립한 날 \(s)", "🗓 Freed on \(s)", zh: "🗓 独立日 \(s)", hi: "🗓 \(s) को आज़ाद हुए", es: "🗓 Libre desde \(s)", fr: "🗓 Libéré le \(s)", ar: "🗓 تحرّرت في \(s)", de: "🗓 Befreit am \(s)", pt: "🗓 Livre desde \(s)", ru: "🗓 Свободен с \(s)", ja: "🗓 独立した日 \(s)", th: "🗓 ได้อิสรภาพเมื่อ \(s)", vi: "🗓 Độc lập ngày \(s)", id: "🗓 Merdeka pada \(s)", tw: "🗓 獨立日 \(s)"))
        }
        if let w = wins, w > 0 { list.append(tr("🏆 승리 \(w)번", "🏆 \(w) wins", zh: "🏆 胜利 \(w) 次", hi: "🏆 \(w) जीत", es: "🏆 \(w) victorias", fr: "🏆 \(w) victoires", ar: "🏆 \(w) انتصارات", de: "🏆 \(w) Siege", pt: "🏆 \(w) vitórias", ru: "🏆 Побед: \(w)", ja: "🏆 勝利 \(w)回", th: "🏆 ชนะ \(w) ครั้ง", vi: "🏆 \(w) trận thắng", id: "🏆 \(w) kemenangan", tw: "🏆 勝利 \(w) 次")) }
        return list.joined(separator: "  ·  ")
    }

    var body: some View {
        VStack(spacing: 10) {
            Text("🎉 THE END 🎉").font(.system(size: 30, weight: .black)).foregroundColor(.white)
                .scaleEffect(pop ? 1 : 0.5)
            ZStack(alignment: .bottom) {
                Hill().frame(height: 60)
                RainbowFlag().frame(width: 110, height: 110)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing)
                    .offset(x: -10, y: 4)
                Image("art_ham_happy").resizable().scaledToFit().frame(width: 140)
                    .floating(5)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .offset(x: 16, y: -18)
            }
            .frame(width: 260, height: 170)
            VStack(spacing: 6) {
                IndependentBadge()
                Text(name).font(.system(size: 22, weight: .black)).foregroundColor(Color(hex: 0x4A3466)).lineLimit(1)
                if !stats.isEmpty {
                    Text(stats).font(.system(size: 14, weight: .bold)).foregroundColor(Color(hex: 0x8A6FA8)).multilineTextAlignment(.center)
                }
                Text(tr("독립 햄스터 특권", "Free Hamster perks", zh: "独立仓鼠特权", hi: "आज़ाद हैम्स्टर के फ़ायदे", es: "Ventajas del Hámster Libre", fr: "Avantages du Hamster libre", ar: "مزايا الهامستر الحر", de: "Vorteile des freien Hamsters", pt: "Vantagens do Hamster Livre", ru: "Бонусы свободного хомяка", ja: "独立ハムスターの特典", th: "สิทธิพิเศษแฮมสเตอร์อิสระ", vi: "Đặc quyền Hamster Độc lập", id: "Keistimewaan Hamster Merdeka", tw: "獨立倉鼠特權"))
                    .font(.system(size: 15, weight: .black)).foregroundColor(Color(hex: 0x4A3466))
                    .padding(.top, 6)
                ForEach(landPerks(), id: \.self) { line in
                    Text(line).font(.system(size: 14)).foregroundColor(Color(hex: 0x4A3466)).multilineTextAlignment(.center)
                }
            }
            .frame(maxWidth: .infinity)
            .padding(18)
            .background(Color.white.opacity(0.9))
            .clipShape(RoundedRectangle(cornerRadius: 24))
            .opacity(pop ? 1 : 0)
        }
        .onAppear {
            Music.shared.sfx(.win)
            withAnimation(.spring(response: 0.5, dampingFraction: 0.5)) { pop = true }
        }
    }
}

/// "🌈 독립 햄스터" 칭호 배지
struct IndependentBadge: View {
    var body: some View {
        Text(tr("🌈 독립 햄스터", "🌈 Free Hamster", zh: "🌈 独立仓鼠", hi: "🌈 आज़ाद हैम्स्टर", es: "🌈 Hámster Libre", fr: "🌈 Hamster libre", ar: "🌈 الهامستر الحر", de: "🌈 Freier Hamster", pt: "🌈 Hamster Livre", ru: "🌈 Свободный хомяк", ja: "🌈 独立ハムスター", th: "🌈 แฮมสเตอร์อิสระ", vi: "🌈 Hamster Độc lập", id: "🌈 Hamster Merdeka", tw: "🌈 獨立倉鼠"))
            .font(.system(size: 13, weight: .black))
            .foregroundColor(.white)
            .padding(.horizontal, 10).padding(.vertical, 4)
            .background(LinearGradient(colors: [Color(hex: 0xFF7FAE), Color(hex: 0xB58CFF)], startPoint: .leading, endPoint: .trailing))
            .clipShape(Capsule())
    }
}

/// 아직 독립 전 (🌈 땅을 사지 않음) 표시
struct NotIndependentBadge: View {
    var body: some View {
        Text(tr("🏰 아직 고양이 왕국", "🏰 Not free yet", zh: "🏰 尚未独立", hi: "🏰 अभी आज़ाद नहीं", es: "🏰 Aún no eres libre", fr: "🏰 Pas encore libre", ar: "🏰 لست حرًّا بعد", de: "🏰 Noch nicht frei", pt: "🏰 Ainda não é livre", ru: "🏰 Пока не свободен", ja: "🏰 まだネコ王国", th: "🏰 ยังไม่อิสระ", vi: "🏰 Chưa độc lập", id: "🏰 Belum merdeka", tw: "🏰 尚未獨立"))
            .font(.system(size: 13, weight: .bold))
            .foregroundColor(UiColor.text.opacity(0.6))
            .padding(.horizontal, 10).padding(.vertical, 4)
            .background(UiColor.text.opacity(0.08))
            .clipShape(Capsule())
    }
}

/// 상점의 땅 그림: 작은 언덕 위 무지개 깃발 + 햄스터
struct LandArt: View {
    var body: some View {
        ZStack(alignment: .bottom) {
            Ellipse().fill(Color(hex: 0x9BD58A)).frame(height: 34).offset(y: 10)
            RainbowFlag().frame(width: 64, height: 64).offset(x: 8, y: -24)
            Image("sprite_ham_idle").resizable().scaledToFit().frame(width: 40).offset(x: -24, y: -6)
        }
        .frame(width: 88, height: 88)
    }
}

// MARK: - ⏱ 시계 햄스터 알림

/// 게임 시작 때 위에서 내려오는 알림 카드 (내 것은 노랑, 상대 것은 분홍)
struct TimeHamsterAlert: View {
    let animal: Animal
    let mine: Bool
    var body: some View {
        HStack(spacing: 10) {
            Critter(side: .hamster, skin: animal, happy: mine).frame(width: 56, height: 56)
            Text(mine
                 ? tr("⏰ \(animal.label) 사용!\n상대 턴이 \(animal.opponentTurnSec)초로 줄어요", "⏰ \(animal.label) used!\nYour rival's turn is \(animal.opponentTurnSec)s",
                      zh: "⏰ 使用了\(animal.label)！\n对手回合缩短为 \(animal.opponentTurnSec) 秒", hi: "⏰ \(animal.label) इस्तेमाल हुआ!\nविरोधी की बारी \(animal.opponentTurnSec) सेकंड", es: "⏰ ¡Usaste \(animal.label)!\nEl turno de tu rival es de \(animal.opponentTurnSec) s", fr: "⏰ \(animal.label) utilisé !\nLe tour de ton adversaire dure \(animal.opponentTurnSec) s", ar: "⏰ تم استخدام \(animal.label)!\nدور خصمك \(animal.opponentTurnSec) ث", de: "⏰ \(animal.label) eingesetzt!\nDer Zug deines Gegners dauert \(animal.opponentTurnSec) s", pt: "⏰ \(animal.label) usado!\nO turno do rival é de \(animal.opponentTurnSec) s", ru: "⏰ \(animal.label) использован!\nХод соперника — \(animal.opponentTurnSec) с", ja: "⏰ \(animal.label)を使った！\n相手のターンは\(animal.opponentTurnSec)秒", th: "⏰ ใช้ \(animal.label) แล้ว!\nตาของคู่แข่งเหลือ \(animal.opponentTurnSec) วิ", vi: "⏰ Đã dùng \(animal.label)!\nLượt đối thủ còn \(animal.opponentTurnSec)s", id: "⏰ \(animal.label) dipakai!\nGiliran lawan \(animal.opponentTurnSec) dtk", tw: "⏰ 使用了\(animal.label)！\n對手回合縮短為 \(animal.opponentTurnSec) 秒")
                 : tr("⏰ 상대가 \(animal.label)을(를) 썼어요!\n내 턴이 \(animal.opponentTurnSec)초로 줄어요", "⏰ Your rival used \(animal.label)!\nYour turn is \(animal.opponentTurnSec)s",
                      zh: "⏰ 对手用了\(animal.label)！\n你的回合缩短为 \(animal.opponentTurnSec) 秒", hi: "⏰ विरोधी ने \(animal.label) इस्तेमाल किया!\nआपकी बारी \(animal.opponentTurnSec) सेकंड", es: "⏰ ¡Tu rival usó \(animal.label)!\nTu turno es de \(animal.opponentTurnSec) s", fr: "⏰ Ton adversaire a utilisé \(animal.label) !\nTon tour dure \(animal.opponentTurnSec) s", ar: "⏰ استخدم خصمك \(animal.label)!\nدورك \(animal.opponentTurnSec) ث", de: "⏰ Dein Gegner hat \(animal.label) eingesetzt!\nDein Zug dauert \(animal.opponentTurnSec) s", pt: "⏰ O rival usou \(animal.label)!\nSeu turno é de \(animal.opponentTurnSec) s", ru: "⏰ Соперник использовал \(animal.label)!\nВаш ход — \(animal.opponentTurnSec) с", ja: "⏰ 相手が\(animal.label)を使った！\n自分のターンは\(animal.opponentTurnSec)秒", th: "⏰ คู่แข่งใช้ \(animal.label)!\nตาของคุณเหลือ \(animal.opponentTurnSec) วิ", vi: "⏰ Đối thủ dùng \(animal.label)!\nLượt của bạn còn \(animal.opponentTurnSec)s", id: "⏰ Lawan memakai \(animal.label)!\nGiliranmu \(animal.opponentTurnSec) dtk", tw: "⏰ 對手用了\(animal.label)！\n你的回合縮短為 \(animal.opponentTurnSec) 秒"))
                .font(.system(size: 16, weight: .black))
                .foregroundColor(UiColor.text)
        }
        .padding(.horizontal, 14).padding(.vertical, 10)
        .background(mine ? Color(hex: 0xFFF3C4) : Color(hex: 0xFFE0E6))
        .overlay(RoundedRectangle(cornerRadius: 24).stroke(mine ? Color(hex: 0xFFC94D) : Color(hex: 0xFF8FA3), lineWidth: 2))
        .clipShape(RoundedRectangle(cornerRadius: 24))
        .padding(.horizontal, 16)
    }
}

/// ⏱ 시계 햄스터 알림을 차례로 보여 주는 겹 (게임 화면 위). 처음 한 번만.
struct TimeHamsterAlerts: View {
    let mine: Animal?
    let theirs: Animal?
    /// VS 소개가 있으면 그다음에
    var delay: Double = 0
    @State private var current: (Animal, Bool)? = nil

    var body: some View {
        VStack {
            if let c = current {
                TimeHamsterAlert(animal: c.0, mine: c.1)
                    .transition(.move(edge: .top).combined(with: .opacity))
            }
            Spacer()
        }
        .padding(.top, 56)
        .allowsHitTesting(false)
        .task {
            let list = [mine.map { ($0, true) }, theirs.map { ($0, false) }].compactMap { $0 }.filter { $0.0.consumable }
            guard !list.isEmpty else { return }
            if delay > 0 { try? await Task.sleep(nanoseconds: UInt64(delay * 1_000_000_000)) }
            for item in list {
                withAnimation(.spring()) { current = item }
                try? await Task.sleep(nanoseconds: 2_600_000_000)
                withAnimation { current = nil }
                try? await Task.sleep(nanoseconds: 250_000_000)
            }
        }
    }
}
