import BubbleCore
import SwiftUI
import UIKit

/// 게임 규칙 (안드로이드 RulesDialog와 같은 문장)
struct RulesSheet: View {
    var onTutorial: () -> Void = {}
    let onClose: () -> Void

    private var text: String {
        t("• 고양이와 햄스터가 각자 방울(세트) 2개에 1마리씩 들고 시작해요. 고양이가 먼저!\n\n")
            + t("• 내 차례에는 내 방울 하나를 골라요. 그 방울의 마리 수만큼\n")
            + t("   ⚔️ 상대 방울에 더하거나 (공격)\n")
            + t("   💪 내 다른 방울에 더할 수 있어요 (강화)\n\n")
            + t("• 방울이 5마리 이상이 되면 💥 펑! 터져서 0마리가 돼요.\n\n")
            + t("• 0마리 방울은 공격도 강화도 못 해요. 살리는 방법은 분할뿐!\n")
            + t("   ✂️ 분할: 한 방울이 짝수(2·4마리)이고 다른 방울이 0일 때 반씩 나눠요.\n")
            + tf("   ✂️ 분할은 한 게임에 한 사람당 최대 {0}번까지!\n\n", GameLogic.maxSplits)
            + t("• 내 방울 2개가 모두 터지면 져요.\n\n")
            + t("• 💖 부활물약(상점)이 있으면 터진 방울을 1마리로 살릴 수 있어요. 한 판에 최대 3번 (랜덤 매칭 1번)!\n\n")
            + WrapText.rule + "\n"
            + tf("• 온라인 대전은 한 턴에 {0}초! 시간을 넘기면 패배예요.\n", Shop.defaultTurnSec)
    }

    var body: some View {
        sheetFrame(title: t("게임 규칙"), onClose: onClose) {
            Button(action: onTutorial) {
                Text(tr("🎮 튜토리얼 해 보기", "🎮 Play the tutorial", zh: "🎮 玩教程", hi: "🎮 ट्यूटोरियल खेलें", es: "🎮 Jugar el tutorial", fr: "🎮 Jouer le tutoriel", ar: "🎮 العب الدرس التعليمي", de: "🎮 Tutorial spielen", pt: "🎮 Jogar o tutorial", ru: "🎮 Пройти обучение", ja: "🎮 チュートリアルをやる", th: "🎮 เล่นบทสอน", vi: "🎮 Chơi hướng dẫn", id: "🎮 Main tutorial", tw: "🎮 玩教學"))
                    .font(.system(size: 16, weight: .black)).foregroundColor(.white)
                    .frame(maxWidth: .infinity).padding(.vertical, 11)
                    .background(Capsule().fill(UiColor.accent))
            }
            .buttonStyle(.plain)
            Text(text).font(.system(size: 16)).foregroundColor(UiColor.text).lineSpacing(3)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

/// 계급표: 모든 계급, 점수 범위, 보너스, 내 계급, 다음 계급까지 남은 점수
struct RanksSheet: View {
    let myScore: Int
    let onClose: () -> Void

    var body: some View {
        // 다이아·핑크다이아는 I·II·III 단계까지 한 줄씩
        let mine = Tier.of(myScore)
        let next = mine.next
        // 모든 배지를 같은 글자 크기로: 가장 긴 이름(트리플 핑크다이아…)이 한 줄에 들어가는 크기
        // (화면 폭 - 시트 바깥 여백 32 - 안쪽 여백 32 - 줄 여백 16 - 배지 둘레 여백 36)
        let chartSize = RankBadge.chartFontSize(width: UIScreen.main.bounds.width - 116)
        // 열리면 내 계급 줄이 화면 가운데 오도록 스크롤
        sheetFrame(title: t("🏅 계급표"), scrollTo: mine, onClose: onClose) {
            ForEach(Tier.all.reversed(), id: \.self) { r in
                // 배지를 한 줄 전체 폭에 두고 점수·보너스는 그 아래에 (옆에 두면 긴 이름이 잘림).
                // 반짝이·빛 고리가 배지 밖으로 퍼지므로 둘레에 여백
                VStack(alignment: .leading, spacing: 4) {
                    RankBadge(score: r.rank == .dirt ? 1000 : r.minScore, large: true, fixedSize: chartSize)
                        .padding(.horizontal, 18).padding(.vertical, 12)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(range(r)).font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text)
                        Text(r.bonusPercent > 0 ? tf("🎁 얻는 점수 +{0}% 추가", r.bonusPercent) : t("보너스 없음"))
                            .font(.system(size: 13, weight: .bold))
                            .foregroundColor(r.bonusPercent > 0 ? Color(hex: 0xD08A00) : UiColor.text.opacity(0.5))
                        if r == mine {
                            Text(t("👈 지금 내 계급")).font(.system(size: 12, weight: .black)).foregroundColor(UiColor.accent)
                        }
                    }
                    .padding(.leading, 4)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 8).padding(.vertical, 5)
                .background(RoundedRectangle(cornerRadius: 14).fill(r == mine ? UiColor.primary.opacity(0.15) : .clear))
                .id(AnyHashable(r))
            }
            Text(next.map { tf("내 점수 {0}점 · {1}까지 {2}점 남았어요!", myScore, $0.label, $0.minScore - myScore) }
                 ?? tf("내 점수 {0}점 · 최고 계급이에요! 💎", myScore))
                .font(.system(size: 15, weight: .black)).foregroundColor(UiColor.accent).multilineTextAlignment(.center)
                .padding(.top, 8)
            Text(t("🎁 계급 보너스: 이겨서 얻는 점수(랜덤 매칭·AI 대전)에 계급만큼 점수를 더 받아요. ")
                 + t("예) 다이아가 랜덤 매칭에서 이기면 30점 + 30%(9점) = 39점"))
                .font(.system(size: 13, weight: .semibold)).foregroundColor(UiColor.text)
                .padding(10)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(RoundedRectangle(cornerRadius: 12).fill(Color(hex: 0xFFC94D, alpha: 0.13)))
            Text(t("높은 계급일수록 배지가 더 반짝여요 ✨")).font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6))
        }
    }

    private func range(_ r: Tier) -> String {
        if r.rank == .dirt { return t("1000점 이하") }
        guard let n = r.next else { return tf("{0}점 이상", r.minScore) }
        return tf("{0} ~ {1}점", r.minScore, n.minScore - 1)
    }
}

/// 시트 공통 틀: 제목, 스크롤 내용, 닫기. [scrollTo]가 있으면 열릴 때 그 id의 줄을 가운데로
func sheetFrame<C: View>(title: String, scrollTo: AnyHashable? = nil, onClose: @escaping () -> Void, @ViewBuilder content: () -> C) -> some View {
    // ScrollViewReader의 클로저는 escaping이라 content를 직접 못 부름 → 먼저 만들어 둠
    let rows = content()
    return ZStack {
        LinearGradient(colors: [UiColor.bgTop, UiColor.bgBottom], startPoint: .top, endPoint: .bottom).ignoresSafeArea()
        VStack(spacing: 10) {
            Text(title).font(.system(size: 24, weight: .black)).foregroundColor(UiColor.primaryDark).padding(.top, 20)
            ScrollViewReader { proxy in
                ScrollView {
                    VStack(spacing: 6) { rows }
                        .padding(16)
                        .background(RoundedRectangle(cornerRadius: 24).fill(.white.opacity(0.9)))
                        .padding(.horizontal, 16)
                }
                .onAppear {
                    guard let scrollTo else { return }
                    // 첫 배치가 끝난 다음에 스크롤해야 위치가 맞음
                    DispatchQueue.main.async { proxy.scrollTo(scrollTo, anchor: .center) }
                }
            }
            Button(t("닫기"), action: onClose)
                .font(.system(size: 17, weight: .bold)).foregroundColor(.white)
                .padding(.horizontal, 40).padding(.vertical, 12)
                .background(Capsule().fill(UiColor.primary))
                .padding(.bottom, 12)
        }
    }
}

/// 친구 초대: 내 코드 공유 · 링크 복사 · 친구 코드 입력
struct InviteCard: View {
    @ObservedObject var online = OnlineService.shared
    let profile: Profile
    @State private var input = ""
    @State private var copied = false

    var body: some View {
        card {
            Text(t("🎁 친구 초대")).font(.system(size: 17, weight: .bold)).foregroundColor(UiColor.text)
                .frame(maxWidth: .infinity, alignment: .leading)
            Text(t("친구가 내 코드를 입력하면 나도 친구도 +30점!")).font(.system(size: 13)).foregroundColor(UiColor.text.opacity(0.75))
                .frame(maxWidth: .infinity, alignment: .leading)
            HStack {
                Text(profile.refCode ?? "······")
                    .font(.system(size: 24, weight: .black)).kerning(3).foregroundColor(UiColor.primaryDark)
                    .padding(.horizontal, 14).padding(.vertical, 6)
                    .background(RoundedRectangle(cornerRadius: 12).fill(UiColor.bgTop))
                Spacer()
                if let code = profile.refCode {
                    ShareLink(item: tf("Bubble 냥햄대전에서 같이 놀자! 🐱🐹\n추천 코드: {0}\n{1}", code, OnlineService.inviteLink(code))) {
                        Text(t("공유하기")).font(.system(size: 15, weight: .bold)).foregroundColor(.white)
                            .padding(.horizontal, 16).padding(.vertical, 9)
                            .background(Capsule().fill(UiColor.accent))
                    }
                    .simultaneousGesture(TapGesture().onEnded { Track.share("referral") })
                }
            }
            if let code = profile.refCode {
                Button {
                    UIPasteboard.general.string = OnlineService.inviteLink(code)
                    copied = true
                } label: {
                    Text(copied ? t("✅ 링크를 복사했어요") : t("🔗 초대 링크 복사"))
                        .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            if profile.referrals > 0 {
                Text(tf("초대한 친구 {0}명", profile.referrals)).font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.accent)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            if !profile.referred {
                HStack(spacing: 8) {
                    TextField(t("친구 코드 입력"), text: $input)
                        .textInputAutocapitalization(.characters)
                        .autocorrectionDisabled()
                        .padding(.horizontal, 12).padding(.vertical, 10)
                        .background(RoundedRectangle(cornerRadius: 12).stroke(UiColor.text.opacity(0.3)))
                        .onChange(of: input) { v in
                            let clean = String(v.uppercased().filter { $0.isASCII && ($0.isLetter || $0.isNumber) }.prefix(6))
                            if clean != v { input = clean }
                        }
                    Button {
                        let code = input
                        input = ""
                        Task { await online.redeemReferral(code) }
                    } label: {
                        Text(t("확인")).font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.accent)
                            .padding(.horizontal, 14).padding(.vertical, 10)
                            .overlay(Capsule().stroke(UiColor.accent.opacity(0.6)))
                    }
                    .disabled(input.count != 6 || online.busy)
                }
            }
        }
        .onAppear { online.loadReferralCode() }
    }
}

/// 승급 축하: 계급이 높을수록 반짝이가 많이, 크게 터짐 (누르면 닫힘)
struct RankUpCelebration: View {
    let score: Int
    let onClose: () -> Void
    @State private var startedAt = Date()
    @State private var pop = false

    var body: some View {
        let rank = Rank.of(score)
        let count = 16 + rank.sparkle * 14
        ZStack {
            Color(hex: 0x201530, alpha: 0.67).ignoresSafeArea()
            TimelineView(.animation) { tl in
                let p = min(1, tl.date.timeIntervalSince(startedAt) / 1.8)
                let ease = 1 - pow(1 - p, 3)
                Canvas { ctx, size in
                    var g = SeededRandom(seed: UInt64(score))
                    let center = CGPoint(x: size.width / 2, y: size.height / 2)
                    for i in 0..<count {
                        let a = g.next(), s = g.next(), h = g.next()
                        let ang = (Double(i) / Double(count) + Double(a) * 0.05) * 2 * .pi
                        let dist = min(size.width, size.height) * (0.1 + ease * (0.35 + Double(s) * 0.3))
                        let pos = CGPoint(x: center.x + cos(ang) * dist, y: center.y + sin(ang) * dist + ease * ease * 120)
                        let color: Color
                        switch rank {
                        case .pinkDiamond: color = [Color(hex: 0xFF4FA8), Color(hex: 0xFFB3E0), .white, Color(hex: 0xE3A6FF), Color(hex: 0xFFD6EC)][i % 5]
                        case .diamond: color = Color(hue: Double(h), saturation: 0.55, brightness: 1)
                        case .gold: color = [UiColor.gold, Color(hex: 0xFFF4B0), .white][i % 3]
                        case .ruby: color = [Color(hex: 0xE0115F), Color(hex: 0xFF8FB0), .white][i % 3]
                        case .sapphire: color = [Color(hex: 0x1F6FEB), Color(hex: 0x9AD7FF), .white][i % 3]
                        default: color = [Color(hex: 0xF0A36B), .white][i % 2]
                        }
                        let r = (1 - ease * 0.7) * (6 + Double(s) * (4 + Double(rank.sparkle) * 3))
                        ctx.fill(rank == .pinkDiamond && i % 3 == 0 ? heartPath(pos, r * 0.8) : sparklePath(pos, r), with: .color(color.opacity(1 - ease * 0.6)))
                    }
                }
            }
            .ignoresSafeArea()
            VStack(spacing: 18) {
                Text(t("🎉 승급! 🎉")).font(.system(size: 34, weight: .black)).foregroundColor(.white)
                RankBadge(score: score, large: true).scaleEffect(1.6).padding(.vertical, 8)
                Text(tf("{0} 계급이 되었어요!", Tier.of(score).label)).font(.system(size: 20, weight: .bold)).foregroundColor(.white)
                Text(t("화면을 누르면 닫혀요")).font(.system(size: 13)).foregroundColor(.white.opacity(0.7))
            }
            .scaleEffect(pop ? 1 : 0.2)
        }
        .contentShape(Rectangle())
        .onTapGesture(perform: onClose)
        .onAppear {
            startedAt = Date()
            withAnimation(.spring(response: 0.6, dampingFraction: 0.45)) { pop = true }
        }
    }
}

/// 보상형 광고 안내 (AdMob 정책: 광고 전에 보상을 알리고 건너뛸 수 있어야 함). 5초 뒤 자동 시작.
struct RewardIntro: View {
    let points: Int
    let onSkip: () -> Void
    let onWatch: () -> Void
    @State private var remain = 5
    @State private var done = false

    var body: some View {
        ZStack {
            Color(hex: 0x201530, alpha: 0.8).ignoresSafeArea()
            VStack(spacing: 8) {
                Text("📺").font(.system(size: 44))
                Text(tf("광고를 보면\n잃은 점수 중 {0}점을 돌려드려요", points))
                    .font(.system(size: 20, weight: .black)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                Text(tf("{0}초 후 광고가 시작돼요", remain)).font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.accent)
                Text(t("광고를 끝까지 봐야 점수가 돌아와요")).font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6))
                HStack(spacing: 10) {
                    Button { finish(onSkip) } label: {
                        Text(t("괜찮아요 (건너뛰기)")).foregroundColor(UiColor.text)
                            .padding(.horizontal, 14).padding(.vertical, 10)
                            .overlay(Capsule().stroke(UiColor.text.opacity(0.4)))
                    }
                    Button { finish(onWatch) } label: {
                        Text(t("지금 보기")).font(.system(size: 16, weight: .bold)).foregroundColor(.white)
                            .padding(.horizontal, 16).padding(.vertical, 10)
                            .background(Capsule().fill(UiColor.accent))
                    }
                }
                .padding(.top, 10)
            }
            .padding(24)
            .background(RoundedRectangle(cornerRadius: 28).fill(.white))
            .padding(28)
        }
        .task {
            while remain > 0 {
                try? await Task.sleep(nanoseconds: 1_000_000_000)
                if done { return }
                remain -= 1
            }
            finish(onWatch)
        }
    }

    private func finish(_ action: () -> Void) {
        guard !done else { return }
        done = true
        action()
    }
}


/// 로비: 📅 출석 체크(7일 주기) + 🎯 오늘의 미션 3개 (안드로이드 DailyCard와 같은 내용)
/// 로비: 🎁 스타터팩 (×3 부스터 3개 + 💖 부활물약 3개, 구글 계정당 한 번). 받으면 사라짐
struct StarterPackCard: View {
    @ObservedObject var online = OnlineService.shared

    var body: some View {
        HStack(spacing: 10) {
            TimelineView(.animation) { tl in
                let w = sin(tl.date.timeIntervalSinceReferenceDate * 2 * .pi / 1.4) * 6
                Text("🎁").font(.system(size: 38)).rotationEffect(.degrees(w))
            }
            .frame(width: 48)
            VStack(alignment: .leading, spacing: 2) {
                Text(tr("스타터팩 무료!", "Free starter pack!", zh: "免费新手礼包！", hi: "मुफ़्त स्टार्टर पैक!", es: "¡Pack de inicio gratis!", fr: "Pack de départ gratuit !", ar: "حزمة بداية مجانية!", de: "Gratis-Starterpaket!", pt: "Pacote inicial grátis!", ru: "Бесплатный стартовый набор!", ja: "スターターパック無料！", th: "แพ็กเริ่มต้นฟรี!", vi: "Gói khởi đầu miễn phí!", id: "Paket awal gratis!", tw: "免費新手禮包！"))
                    .font(.system(size: 17, weight: .black)).foregroundColor(UiColor.text)
                Text(tr("🚀 ×3 부스터 3개 + 💖 부활물약 3개 (계정당 한 번)", "🚀 3 × ×3 boosters + 💖 3 revive potions (once per account)",
                        zh: "🚀 ×3 加成 3 个 + 💖 复活药水 3 瓶（每个账号一次）", hi: "🚀 3 ×3 बूस्टर + 💖 3 रिवाइव पोशन (एक खाते में एक बार)",
                        es: "🚀 3 potenciadores ×3 + 💖 3 pociones de revivir (una vez por cuenta)", fr: "🚀 3 boosts ×3 + 💖 3 potions de résurrection (une fois par compte)",
                        ar: "🚀 3 معززات ×3 + 💖 3 جرعات إحياء (مرة لكل حساب)", de: "🚀 3 ×3-Booster + 💖 3 Wiederbelebungstränke (einmal pro Konto)",
                        pt: "🚀 3 boosters ×3 + 💖 3 poções de reviver (uma vez por conta)", ru: "🚀 3 бустера ×3 + 💖 3 зелья оживления (один раз на аккаунт)",
                        ja: "🚀 ×3ブースター3個 + 💖 復活薬3個（アカウントごとに1回）", th: "🚀 บูสเตอร์ x3 จำนวน 3 อัน + 💖 ยาชุบชีวิต 3 ขวด (บัญชีละครั้ง)", vi: "🚀 3 booster x3 + 💖 3 thuốc hồi sinh (mỗi tài khoản một lần)", id: "🚀 3 booster x3 + 💖 3 ramuan hidup (sekali per akun)", tw: "🚀 ×3 加成 3 個 + 💖 復活藥水 3 瓶（每個帳號一次）"))
                    .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.8))
                    .fixedSize(horizontal: false, vertical: true)
                Text(tr("🫧 뽁뽁이(방어막) 3개도 함께!", "🫧 Plus 3 bubble wraps (shields)!", zh: "🫧 还有 3 个泡泡膜（护盾）！", hi: "🫧 साथ में 3 बबल रैप (ढाल)!", es: "🫧 ¡Y 3 plásticos de burbujas (escudos)!", fr: "🫧 Et 3 papiers bulle (boucliers) !", ar: "🫧 ومعها 3 أغلفة فقاعات (دروع)!", de: "🫧 Dazu 3 Luftpolsterfolien (Schilde)!", pt: "🫧 E 3 plásticos-bolha (escudos)!", ru: "🫧 И ещё 3 пупырки (щиты)!", ja: "🫧 プチプチ（シールド）3個も！", th: "🫧 แถมบับเบิ้ลกันกระแทก (โล่) 3 อัน!", vi: "🫧 Kèm 3 màng bong bóng (khiên)!", id: "🫧 Plus 3 bubble wrap (perisai)!", tw: "🫧 還有 3 個泡泡紙（護盾）！"))
                    .font(.system(size: 12, weight: .black)).foregroundColor(Color(red: 0.23, green: 0.48, blue: 0.84))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Button {
                Task { await online.claimStarterPack() }
            } label: {
                Text(tr("받기", "Claim", zh: "领取", hi: "लें", es: "Recibir", fr: "Prendre", ar: "استلم", de: "Holen", pt: "Pegar", ru: "Забрать", ja: "受け取る", th: "รับ", vi: "Nhận", id: "Ambil", tw: "領取"))
                    .font(.system(size: 15, weight: .black)).foregroundColor(.white)
                    .padding(.horizontal, 14).padding(.vertical, 9)
                    .background(RoundedRectangle(cornerRadius: 14).fill(UiColor.primary))
            }
            .buttonStyle(.plain)
            .disabled(online.busy)
        }
        .padding(16)
        .background(RoundedRectangle(cornerRadius: 24).fill(LinearGradient(colors: [Color(hex: 0xFFE082), Color(hex: 0xFFB3D6), Color(hex: 0xC8B6FF)], startPoint: .leading, endPoint: .trailing)))
    }
}

struct DailyCard: View {
    let profile: Profile
    @ObservedObject var online = OnlineService.shared

    private struct Mission: Identifiable {
        let id: String
        let label: String
        let now: Int
        let goal: Int
        let coins: Int
    }

    private var today: String { OnlineService.today() }
    private var yesterday: String { OnlineService.today(Date().addingTimeInterval(-86_400)) }
    private var checkedToday: Bool { profile.checkinDay == today }
    private var streak: Int { checkedToday || profile.checkinDay == yesterday ? profile.checkinStreak : 0 }
    private var nextDay: Int? { checkedToday ? nil : (streak % 7) + 1 }

    private var missions: [Mission] {
        let same = profile.missionDay == today
        return [
            Mission(id: "PLAY3", label: tr("아무 대전 3판 하기", "Play 3 battles", zh: "进行 3 场对战", hi: "3 मुकाबले खेलें", es: "Juega 3 batallas", fr: "Joue 3 combats",
                                           ar: "العب 3 معارك", de: "Spiele 3 Duelle", pt: "Jogue 3 batalhas", ru: "Сыграйте 3 боя", ja: "対戦を3回する", th: "เล่น 3 เกม", vi: "Chơi 3 trận", id: "Main 3 laga", tw: "進行 3 場對戰"),
                    now: same ? profile.mPlay : 0, goal: 3, coins: 20),
            Mission(id: "WIN2", label: tr("2판 이기기", "Win 2 battles", zh: "赢 2 场", hi: "2 मुकाबले जीतें", es: "Gana 2 batallas", fr: "Gagne 2 combats",
                                          ar: "اربح معركتين", de: "Gewinne 2 Duelle", pt: "Vença 2 batalhas", ru: "Выиграйте 2 боя", ja: "2回勝つ", th: "ชนะ 2 เกม", vi: "Thắng 2 trận", id: "Menang 2 laga", tw: "贏 2 場"),
                    now: same ? profile.mWin : 0, goal: 2, coins: 30),
            Mission(id: "RANDOM1", label: tr("랜덤 매칭 1판 하기", "Play 1 random match", zh: "进行 1 场随机匹配", hi: "1 रैंडम मैच खेलें", es: "Juega 1 partida aleatoria",
                                             fr: "Joue 1 match aléatoire", ar: "العب مباراة عشوائية واحدة", de: "Spiele 1 Zufallsmatch", pt: "Jogue 1 partida aleatória",
                                             ru: "Сыграйте 1 случайный матч", ja: "ランダムマッチを1回する", th: "เล่นจับคู่สุ่ม 1 เกม", vi: "Chơi 1 trận ngẫu nhiên", id: "Main 1 laga acak", tw: "進行 1 場隨機配對"),
                    now: same ? profile.mRandom : 0, goal: 1, coins: 20),
            Mission(id: "GIFT3", label: tr("친구 3명에게 \(SocialRules.giftPoints)점 선물하기", "Gift \(SocialRules.giftPoints) pts to 3 friends",
                                           zh: "给 3 位好友各送 \(SocialRules.giftPoints) 分", hi: "3 दोस्तों को \(SocialRules.giftPoints) अंक तोहफ़ा दें", es: "Regala \(SocialRules.giftPoints) pts a 3 amigos", fr: "Offre \(SocialRules.giftPoints) pts à 3 amis", ar: "أهدِ \(SocialRules.giftPoints) نقطة لـ 3 أصدقاء", de: "Schenke 3 Freunden \(SocialRules.giftPoints) Pkt", pt: "Dê \(SocialRules.giftPoints) pts para 3 amigos", ru: "Подарите \(SocialRules.giftPoints) очк. 3 друзьям", ja: "友だち3人に\(SocialRules.giftPoints)点プレゼント", th: "ให้ \(SocialRules.giftPoints) แต้มแก่เพื่อน 3 คน", vi: "Tặng \(SocialRules.giftPoints) điểm cho 3 bạn", id: "Beri \(SocialRules.giftPoints) poin ke 3 teman", tw: "給 3 位好友各送 \(SocialRules.giftPoints) 分"),
                    now: same ? profile.mGift : 0, goal: 3, coins: 20),
        ]
        // 4가지 중 오늘 나오는 3가지 (사람마다·날마다 다름, 서버와 같은 식)
        .filter { SocialRules.dailyMissions(uid: profile.uid, day: today).contains($0.id) }
    }

    /// 오늘의 미션 3개를 모두 받았는지 (보너스 +30점)
    private var allDone: Bool {
        profile.missionDay == today && missions.allSatisfy { profile.mClaimed.contains($0.id) }
    }

    var body: some View {
        card {
            checkinHeader
            // 🕛 하루 기준(서버는 한국 0시)을 내 폰 시간으로, 1분마다 갱신
            TimelineView(.periodic(from: .now, by: 60)) { tl in
                let end = LocalClock.nextDay(tl.date)
                Text(LimitedText.dayReset(LocalClock.time(end), LocalClock.left(end.timeIntervalSince(tl.date))))
                    .font(.system(size: 11)).foregroundColor(UiColor.text.opacity(0.6))
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            HStack(spacing: 4) {
                ForEach(0..<7, id: \.self) { i in dayBox(i) }
            }
            Text(tr("하루라도 빠지면 1일부터 다시 시작해요 · 7일째는 💖 부활물약도!", "Miss a day and it restarts at day 1 · Day 7 adds a 💖 potion!",
                    zh: "中断一天就从第 1 天重新开始 · 第 7 天还送 💖 复活药水！", hi: "एक दिन छूटा तो दिन 1 से फिर शुरू · दिन 7 पर 💖 पोशन भी!", es: "Si fallas un día, vuelves al día 1 · ¡El día 7 trae una 💖 poción!",
                    fr: "Un jour manqué et tout recommence · Le jour 7 donne une 💖 potion !", ar: "إذا فاتك يوم تبدأ من اليوم 1 · اليوم 7 يضيف 💖 جرعة!", de: "Ein Tag verpasst – zurück zu Tag 1 · Tag 7 gibt einen 💖 Trank!",
                    pt: "Perdeu um dia, volta ao dia 1 · O dia 7 dá uma 💖 poção!", ru: "Пропустите день — начнёте с 1-го · На 7-й день ещё 💖 зелье!",
                    ja: "1日でも休むと1日目から · 7日目は 💖 復活薬も！", th: "ขาดวันเดียวจะเริ่มวันที่ 1 ใหม่ · วันที่ 7 ได้ 💖 ยาด้วย!", vi: "Bỏ một ngày là về lại ngày 1 · Ngày 7 thêm 💖 thuốc!", id: "Bolos sehari, mulai lagi dari hari 1 · Hari 7 dapat 💖 ramuan!", tw: "中斷一天就從第 1 天重新開始 · 第 7 天還送 💖 復活藥水！"))
                .font(.system(size: 11)).foregroundColor(UiColor.text.opacity(0.6))
                .frame(maxWidth: .infinity, alignment: .leading)
            Text(tr("🎯 오늘의 미션", "🎯 Today's missions", zh: "🎯 今日任务", hi: "🎯 आज के मिशन", es: "🎯 Misiones de hoy", fr: "🎯 Missions du jour",
                    ar: "🎯 مهام اليوم", de: "🎯 Heutige Missionen", pt: "🎯 Missões de hoje", ru: "🎯 Задания дня", ja: "🎯 今日のミッション", th: "🎯 ภารกิจวันนี้", vi: "🎯 Nhiệm vụ hôm nay", id: "🎯 Misi hari ini", tw: "🎯 今日任務"))
                .font(.system(size: 17, weight: .black)).foregroundColor(UiColor.text)
                .frame(maxWidth: .infinity, alignment: .leading).padding(.top, 8)
            ForEach(missions) { m in missionRow(m) }
            Text(allDone
                 ? tr("🎉 오늘의 미션 완료! 보너스 +\(SocialRules.missionAllBonus)점 받았어요", "🎉 All done! You got the +\(SocialRules.missionAllBonus) pts bonus",
                      zh: "🎉 全部完成！已获得 +\(SocialRules.missionAllBonus) 分奖励", hi: "🎉 सब पूरा! आपको +\(SocialRules.missionAllBonus) अंक बोनस मिला", es: "🎉 ¡Todo hecho! Ganaste el bono de +\(SocialRules.missionAllBonus) pts", fr: "🎉 Tout est fait ! Tu as reçu le bonus de +\(SocialRules.missionAllBonus) pts", ar: "🎉 أنجزت كل شيء! حصلت على مكافأة +\(SocialRules.missionAllBonus) نقطة", de: "🎉 Alles geschafft! Du hast den Bonus von +\(SocialRules.missionAllBonus) Pkt bekommen", pt: "🎉 Tudo feito! Você ganhou o bônus de +\(SocialRules.missionAllBonus) pts", ru: "🎉 Всё готово! Вы получили бонус +\(SocialRules.missionAllBonus) очк.", ja: "🎉 全部達成！ボーナス +\(SocialRules.missionAllBonus)点ゲット", th: "🎉 ครบแล้ว! ได้โบนัส +\(SocialRules.missionAllBonus) แต้ม", vi: "🎉 Xong hết! Bạn nhận thưởng +\(SocialRules.missionAllBonus) điểm", id: "🎉 Selesai! Kamu dapat bonus +\(SocialRules.missionAllBonus) poin", tw: "🎉 全部完成！已獲得 +\(SocialRules.missionAllBonus) 分獎勵")
                 : tr("🎁 3개 모두 받으면 보너스 +\(SocialRules.missionAllBonus)점", "🎁 Claim all 3 for a +\(SocialRules.missionAllBonus) pts bonus",
                      zh: "🎁 3 个全部领取可额外 +\(SocialRules.missionAllBonus) 分", hi: "🎁 तीनों लें और पाएँ +\(SocialRules.missionAllBonus) अंक बोनस", es: "🎁 Reclama las 3 para un bono de +\(SocialRules.missionAllBonus) pts", fr: "🎁 Récupère les 3 pour un bonus de +\(SocialRules.missionAllBonus) pts", ar: "🎁 استلم الثلاث لتحصل على مكافأة +\(SocialRules.missionAllBonus) نقطة", de: "🎁 Hol dir alle 3 für +\(SocialRules.missionAllBonus) Pkt Bonus", pt: "🎁 Resgate as 3 para ganhar bônus de +\(SocialRules.missionAllBonus) pts", ru: "🎁 Заберите все 3 — бонус +\(SocialRules.missionAllBonus) очк.", ja: "🎁 3つ全部受け取るとボーナス +\(SocialRules.missionAllBonus)点", th: "🎁 รับครบ 3 อย่างได้โบนัส +\(SocialRules.missionAllBonus) แต้ม", vi: "🎁 Nhận đủ cả 3 để được thưởng +\(SocialRules.missionAllBonus) điểm", id: "🎁 Ambil ketiganya untuk bonus +\(SocialRules.missionAllBonus) poin", tw: "🎁 3 個全部領取可額外 +\(SocialRules.missionAllBonus) 分"))
                .font(.system(size: 12, weight: .bold)).foregroundColor(allDone ? UiColor.accent : UiColor.primaryDark)
                .frame(maxWidth: .infinity, alignment: .leading).padding(.top, 6)
            Text(LimitedText.missionReset(LocalClock.time(LocalClock.nextDay())))
                .font(.system(size: 11)).foregroundColor(UiColor.text.opacity(0.6))
                .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private var checkinHeader: some View {
        HStack {
            Text(tr("📅 출석 체크", "📅 Daily check-in", zh: "📅 每日签到", hi: "📅 रोज़ की हाज़िरी", es: "📅 Asistencia diaria", fr: "📅 Présence du jour",
                    ar: "📅 تسجيل الحضور", de: "📅 Täglicher Check-in", pt: "📅 Presença diária", ru: "📅 Ежедневный вход", ja: "📅 出席チェック", th: "📅 เช็กอินรายวัน", vi: "📅 Điểm danh hằng ngày", id: "📅 Absen harian", tw: "📅 每日簽到"))
                .font(.system(size: 17, weight: .black)).foregroundColor(UiColor.text)
            Spacer()
            Button { Task { await online.claimDaily() } } label: {
                Text(nextDay.map { d in
                    tr("받기 💰+\(OnlineService.checkinCoins[d - 1])", "Claim 💰+\(OnlineService.checkinCoins[d - 1])",
                       zh: "领取 💰+\(OnlineService.checkinCoins[d - 1])", hi: "💰+\(OnlineService.checkinCoins[d - 1]) लें", es: "Recoger 💰+\(OnlineService.checkinCoins[d - 1])",
                       fr: "Prendre 💰+\(OnlineService.checkinCoins[d - 1])", ar: "استلم 💰+\(OnlineService.checkinCoins[d - 1])", de: "Holen 💰+\(OnlineService.checkinCoins[d - 1])",
                       pt: "Pegar 💰+\(OnlineService.checkinCoins[d - 1])", ru: "Забрать 💰+\(OnlineService.checkinCoins[d - 1])",
                       ja: "受け取る 💰+\(OnlineService.checkinCoins[d - 1])", th: "รับ 💰+\(OnlineService.checkinCoins[d - 1])", vi: "Nhận 💰+\(OnlineService.checkinCoins[d - 1])", id: "Ambil 💰+\(OnlineService.checkinCoins[d - 1])", tw: "領取 💰+\(OnlineService.checkinCoins[d - 1])")
                } ?? tr("✅ 내일 또!", "✅ See you tomorrow!", zh: "✅ 明天见！", hi: "✅ कल मिलते हैं!", es: "✅ ¡Hasta mañana!", fr: "✅ À demain !",
                         ar: "✅ نراك غدًا!", de: "✅ Bis morgen!", pt: "✅ Até amanhã!", ru: "✅ До завтра!", ja: "✅ また明日！", th: "✅ พรุ่งนี้เจอกัน!", vi: "✅ Mai gặp lại!", id: "✅ Sampai besok!", tw: "✅ 明天見！"))
                    .font(.system(size: 13, weight: .bold)).foregroundColor(.white)
                    .padding(.horizontal, 12).padding(.vertical, 7)
                    .background(Capsule().fill(UiColor.primary.opacity(nextDay == nil ? 0.4 : 1)))
            }
            .disabled(nextDay == nil || online.busy)
        }
    }

    private func dayBox(_ i: Int) -> some View {
        let d = i + 1
        let done = d <= streak
        let isNext = d == nextDay
        let bg: Color = done ? UiColor.primary.opacity(0.25) : isNext ? UiColor.gold.opacity(0.35) : UiColor.text.opacity(0.06)
        return VStack(spacing: 1) {
            Text(tr("\(d)일", "D\(d)", zh: "第\(d)天", hi: "D\(d)", es: "D\(d)", fr: "J\(d)", ar: "ي\(d)", de: "T\(d)", pt: "D\(d)", ru: "Д\(d)", ja: "\(d)日目", th: "D\(d)", vi: "N\(d)", id: "H\(d)", tw: "第\(d)天")).font(.system(size: 10)).foregroundColor(UiColor.text.opacity(0.7)).lineLimit(1)
            Text(done ? "✅" : d == 7 ? "💖" : "💰").font(.system(size: 14))
            Text("\(OnlineService.checkinCoins[i])").font(.system(size: 10, weight: .bold)).foregroundColor(UiColor.text).lineLimit(1)
        }
        .frame(maxWidth: .infinity).padding(.vertical, 5)
        .background(RoundedRectangle(cornerRadius: 10).fill(bg))
    }

    private func missionRow(_ m: Mission) -> some View {
        let claimed = profile.missionDay == today && profile.mClaimed.contains(m.id)
        let ready = m.now >= m.goal && !claimed
        return HStack {
            VStack(alignment: .leading, spacing: 1) {
                Text(m.label).font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.text)
                Text("\(min(m.now, m.goal))/\(m.goal) · 💰 +\(m.coins)").font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.65))
            }
            Spacer()
            if claimed {
                Text("✅").font(.system(size: 18))
            } else {
                Button { Task { await online.claimMission(m.id, label: m.label) } } label: {
                    Text(tr("받기", "Claim", zh: "领取", hi: "लें", es: "Recoger", fr: "Prendre", ar: "استلم", de: "Holen", pt: "Pegar", ru: "Забрать", ja: "受け取る", th: "รับ", vi: "Nhận", id: "Ambil", tw: "領取"))
                        .font(.system(size: 13, weight: .bold)).foregroundColor(.white)
                        .padding(.horizontal, 10).padding(.vertical, 5)
                        .background(Capsule().fill(UiColor.accent.opacity(ready ? 1 : 0.35)))
                }
                .disabled(!ready || online.busy)
            }
        }
        .padding(.top, 4)
    }
}


/// 🛠 관리자 창: 닉네임으로 찾아(빈 칸이면 나) 점수 · 💰 상점 포인트 · 💖 물약을 넣은 값으로 바꿈.
/// 서버가 관리자 이메일인지 다시 확인하고 기록(adminLogs)을 남김.
struct AdminSheet: View {
    @ObservedObject var online = OnlineService.shared
    let onClose: () -> Void
    @State private var query = ""
    @State private var found: [AdminUser] = []
    @State private var picked: AdminUser? = nil
    @State private var score = ""
    @State private var coins = ""
    @State private var potions = ""
    @State private var searched = false
    @State private var confirmBan: AdminUser? = nil

    private func pick(_ u: AdminUser) {
        picked = u
        score = String(u.score)
        coins = String(u.coins)
        potions = String(u.potions)
    }

    private func search(_ q: String) {
        Task {
            let list = await online.adminFind(q)
            found = list
            searched = !q.isEmpty
            if let first = list.first { pick(first) }
        }
    }

    private func digits(_ s: String) -> String { String(s.filter(\.isNumber).prefix(8)) }

    var body: some View {
        NavigationView {
            Form {
                Section(header: Text("찾기")) {
                    HStack {
                        TextField("닉네임 (빈 칸 = 나)", text: $query)
                        Button("찾기") { search(query) }
                    }
                    if searched && found.isEmpty { Text("찾는 사용자가 없어요").foregroundColor(UiColor.danger) }
                    ForEach(found) { u in
                        Button {
                            pick(u)
                        } label: {
                            Text((picked?.uid == u.uid ? "✅ " : "• ") + (u.banned ? "⛔ " : "") + "\(u.name) · \(u.score)점 · 💰\(u.coins) · 💖\(u.potions)")
                                .foregroundColor(UiColor.text)
                        }
                    }
                }
                Section {
                    // 🚩 신고 목록 (처리 안 된 것만)
                    NavigationLink("🚩 신고 목록", destination: AdminReportsView())
                    // 📊 무엇이 얼마나 팔렸는지
                    NavigationLink("📊 판매 통계", destination: AdminSalesView())
                    Button("🔔 주간 랭킹 알림 테스트 (나에게)") {
                        Task {
                            await online.adminTestPush()
                            onClose()
                        }
                    }
                }
                if let u = picked {
                    Section(header: Text("고칠 사람: \(u.name)"), footer: Text("넣은 값으로 바뀌어요 (0 ~ 1000만) · 기록이 남아요")) {
                        HStack { Text("점수"); TextField("0", text: $score).keyboardType(.numberPad).multilineTextAlignment(.trailing) }
                        HStack { Text("💰 상점 포인트"); TextField("0", text: $coins).keyboardType(.numberPad).multilineTextAlignment(.trailing) }
                        HStack { Text("💖 부활물약"); TextField("0", text: $potions).keyboardType(.numberPad).multilineTextAlignment(.trailing) }
                    }
                    // ✏️ 닉네임 초기화 · ⛔ 이용 정지 (내 계정은 빼고)
                    if u.uid != online.profile?.uid {
                        Section {
                            Button("✏️ 닉네임 초기화 (Player####)") {
                                Task { await online.adminResetName(u.uid, name: u.name); search(u.uid) }
                            }
                            Button(u.banned ? "✅ 정지 풀기" : "⛔ 이용 정지", role: u.banned ? nil : .destructive) { confirmBan = u }
                        }
                    }
                    if let e = online.error { Text(e).foregroundColor(UiColor.danger) }
                }
            }
            .navigationTitle("🛠 관리자 · 포인트 수정")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("닫기", action: onClose) }
                ToolbarItem(placement: .confirmationAction) {
                    Button("저장") {
                        guard let u = picked, let s = Int(digits(score)), let c = Int(digits(coins)), let p = Int(digits(potions)) else { return }
                        Task {
                            await online.adminSet(u, score: s, coins: c, potions: p)
                            onClose()
                        }
                    }
                    .disabled(picked == nil || score.isEmpty || coins.isEmpty || potions.isEmpty)
                }
            }
        }
        .onAppear { search("") }
        .confirmationDialog(confirmBan.map { $0.banned ? "\($0.name) 정지를 풀까요? 다시 로그인하고 대전할 수 있어요." : "\($0.name) 이용을 정지할까요? 로그인과 대전이 바로 막히고, 같은 구글·Apple 계정으로 다시 가입도 못 해요. 나중에 풀 수 있어요." } ?? "",
                            isPresented: Binding(get: { confirmBan != nil }, set: { if !$0 { confirmBan = nil } }), titleVisibility: .visible) {
            if let u = confirmBan {
                Button(u.banned ? "정지 풀기" : "정지", role: u.banned ? nil : .destructive) {
                    Task { await online.adminBan(u.uid, name: u.name, ban: !u.banned); search(u.uid) }
                }
            }
            Button("취소", role: .cancel) {}
        }
    }
}

/// 🛠 관리자 · 📊 판매 통계: 오늘 / 7일 / 30일 / 전체.
/// 상점 판매(💰·점수로 산 것)는 기록을 시작한 날부터, 현금 결제는 처음부터, "가진 사람"은 지금 가진 사람 수(땅·유료 스킨).
struct AdminSalesView: View {
    @ObservedObject var online = OnlineService.shared
    @State private var data: AdminSales? = nil
    @State private var period = "week"
    private static let periods = [("today", "오늘"), ("week", "7일"), ("month", "30일"), ("all", "전체")]
    private static let storeKo = ["play": "Google Play", "apple": "App Store", "onestore": "원스토어"]

    private func reload() { Task { data = await online.adminSales() } }

    /// 상품 이름 (동물·스킨은 Animal 이름)
    private func name(_ id: String) -> String {
        switch id {
        case "POTION": return "💖 부활물약"
        case "WRAP": return "🫧 뽁뽁이"
        case "BOOST": return "🚀 부스터"
        case "RENAME": return "✏️ 닉네임 변경권"
        case "LAND": return "🚩 땅"
        case "remove_ads": return "🚫 광고 제거"
        default:
            if id.hasPrefix("points_") { return "💰 \(id.dropFirst(7)) 포인트" }
            return Animal(rawValue: id)?.label ?? id
        }
    }

    var body: some View {
        List {
            if let d = data {
                Picker("기간", selection: $period) {
                    ForEach(Self.periods, id: \.0) { Text($0.1).tag($0.0) }
                }
                .pickerStyle(.segmented)

                Section {
                    let items = (d.items[period] ?? [:]).sorted { $0.value.orders > $1.value.orders }
                    if items.isEmpty { Text("판매 없음").foregroundColor(.secondary) }
                    ForEach(items, id: \.key) { e in
                        let s = e.value
                        VStack(alignment: .leading, spacing: 2) {
                            Text("\(name(e.key)) · \(s.qty)개 (\(s.orders)건)").font(.system(size: 14, weight: .bold))
                            Text("💰 \(s.coins) · 점수 \(s.score)").font(.system(size: 11)).foregroundColor(.secondary)
                        }
                    }
                    if !items.isEmpty {
                        Text("합계 \(items.reduce(0) { $0 + $1.value.orders })건 · 💰 \(items.reduce(0) { $0 + $1.value.coins }) · 점수 \(items.reduce(0) { $0 + $1.value.score })")
                            .font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.accent)
                    }
                } header: {
                    Text("🛒 상점 판매 (💰·점수로 산 것)")
                } footer: {
                    Text(d.since.map { "기록 시작: \($0) (그 전 판매는 없어요)" } ?? "아직 기록이 없어요 (서버 배포 뒤부터 쌓여요)")
                }

                Section {
                    let paid = (d.paid[period] ?? [:]).sorted { $0.value.n > $1.value.n }
                    if paid.isEmpty { Text("결제 없음").foregroundColor(.secondary) }
                    ForEach(paid, id: \.key) { e in
                        Text("\(name(e.key)) · \(e.value.n)건" + (e.value.refunded > 0 ? " (환불 \(e.value.refunded))" : "")).font(.system(size: 14))
                    }
                } header: {
                    Text("💳 현금 결제")
                } footer: {
                    if !d.stores.isEmpty {
                        Text("전체 기간 스토어별: " + d.stores.sorted { $0.value > $1.value }.map { "\(Self.storeKo[$0.key] ?? $0.key) \($0.value)" }.joined(separator: " · "))
                    }
                }

                Section {
                    ForEach(d.owners.sorted { $0.value > $1.value }, id: \.key) { e in
                        Text("\(name(e.key)) · \(e.value)명").font(.system(size: 14))
                    }
                } header: {
                    Text("👥 지금 가진 사람 (한 번 사면 계속)")
                } footer: {
                    Text("기록 전 판매까지 들어가요 · 탈퇴한 사람은 빠져요 · 기간과 상관없음")
                }

                let days = Array(d.days.prefix(14))
                if days.contains(where: { $0.orders > 0 }) {
                    Section("📈 최근 14일 상점 판매") {
                        let maxOrders = max(1, days.map(\.orders).max() ?? 1)
                        ForEach(days) { day in
                            HStack(spacing: 6) {
                                Text(String(day.day.dropFirst(5))).font(.system(size: 11)).foregroundColor(.secondary).frame(width: 44, alignment: .leading)
                                GeometryReader { g in
                                    RoundedRectangle(cornerRadius: 4).fill(UiColor.accent.opacity(0.7))
                                        .frame(width: g.size.width * CGFloat(day.orders) / CGFloat(maxOrders), height: 10)
                                        .frame(maxHeight: .infinity)
                                }
                                .frame(height: 14)
                                Text("\(day.orders)").font(.system(size: 11)).frame(width: 36, alignment: .trailing)
                            }
                        }
                    }
                }
            } else {
                Text("불러오는 중…")
            }
            if let e = online.error { Text(e).foregroundColor(UiColor.danger) }
        }
        .navigationTitle("📊 판매 통계")
        .toolbar { ToolbarItem(placement: .primaryAction) { Button("새로고침") { data = nil; reload() } } }
        .onAppear(perform: reload)
    }
}

/// 🛠 관리자 · 🚩 신고 목록: 처리 안 된 신고를 대상별로 (신고한 사람이 많은 순).
/// 문제없음 · 닉네임 초기화(Player####) · ⛔ 이용 정지. 처리하면 그 사람의 신고는 목록에서 빠져요.
struct AdminReportsView: View {
    @ObservedObject var online = OnlineService.shared
    @State private var list: [AdminReport]? = nil
    @State private var confirmBan: AdminReport? = nil
    private static let reasonKo = ["name": "닉네임", "cheat": "부정행위", "abuse": "비매너", "other": "기타"]

    private func reload() { Task { list = await online.adminReports() ?? [] } }

    private func when(_ t: Double) -> String {
        let f = DateFormatter()
        f.locale = Locale(identifier: "ko_KR")
        f.dateFormat = "M/d HH:mm"
        return f.string(from: Date(timeIntervalSince1970: t))
    }

    var body: some View {
        List {
            if let l = list {
                if l.isEmpty { Text("처리할 신고가 없어요 🎉") }
                ForEach(l) { r in
                    VStack(alignment: .leading, spacing: 4) {
                        Text((r.banned ? "⛔ " : "") + r.name + (!r.reportedName.isEmpty && r.reportedName != r.name ? "  (신고 당시: \(r.reportedName))" : ""))
                            .font(.system(size: 15, weight: .black))
                        Text("신고 \(r.reporters)명 · " + r.reasons.sorted { $0.key < $1.key }.map { "\(Self.reasonKo[$0.key] ?? $0.key) \($0.value)" }.joined(separator: " · ")
                             + " · 최근 \(when(r.lastAt))")
                            .font(.system(size: 12))
                        Text([r.score.map { "\($0)점" }, r.email, r.exists ? nil : "탈퇴한 계정"].compactMap { $0 }.joined(separator: " · "))
                            .font(.system(size: 11)).foregroundColor(.secondary)
                        if !r.gameIds.isEmpty { Text("대전: " + r.gameIds.joined(separator: ", ")).font(.system(size: 10)).foregroundColor(.secondary) }
                        Text("uid: \(r.uid)").font(.system(size: 10)).foregroundColor(.secondary).textSelection(.enabled)
                        HStack {
                            Button("문제없음") { Task { await online.adminDismiss(r.uid, name: r.name); reload() } }
                            Spacer()
                            Button("✏️ 닉네임") { Task { await online.adminResetName(r.uid, name: r.name); reload() } }.disabled(!r.exists)
                            Spacer()
                            Button("⛔ 정지", role: .destructive) { confirmBan = r }.disabled(!r.exists || r.banned)
                        }
                        .buttonStyle(.borderless).font(.system(size: 13, weight: .bold))
                    }
                    .padding(.vertical, 4)
                }
            } else {
                Text("불러오는 중…")
            }
            if let e = online.error { Text(e).foregroundColor(UiColor.danger) }
        }
        .navigationTitle("🚩 신고 목록")
        .toolbar { ToolbarItem(placement: .primaryAction) { Button("새로고침") { list = nil; reload() } } }
        .onAppear(perform: reload)
        .confirmationDialog(confirmBan.map { "\($0.name) 이용을 정지할까요? 로그인과 대전이 바로 막히고, 같은 계정으로 다시 가입도 못 해요. 관리자 창에서 닉네임으로 찾아 풀 수 있어요." } ?? "",
                            isPresented: Binding(get: { confirmBan != nil }, set: { if !$0 { confirmBan = nil } }), titleVisibility: .visible) {
            if let r = confirmBan {
                Button("정지", role: .destructive) { Task { await online.adminBan(r.uid, name: r.name, ban: true); reload() } }
            }
            Button("취소", role: .cancel) {}
        }
    }
}

/// 로비에서 장착할 수 있는 캐릭터 (nil = 기본 햄스터): 산 스킨 · 해금한 유니콘.
/// ⏱ 시계 햄스터는 장착이 아니라 따로 "적용" (CharacterPickerSheet 아래 칸).
/// 세계관상 나는 늘 햄스터라 기본과 "무료 햄스터"가 같은 모습이어서 기본 하나만. 🐧 펭귄은 판매 중단.
func equippableAnimals(_ p: Profile) -> [Animal?] {
    var list: [Animal?] = [nil]
    list += Animal.allCases.filter { $0.cosmetic && !$0.retired && p.skins.contains($0) }.map { Optional($0) }
    list += Animal.allCases.filter { $0.rankOnly && p.score >= $0.rankMin }.map { Optional($0) }
    return list
}

/// 👆 로비 캐릭터를 누르면: 지금 장착한 캐릭터의 설명 → [캐릭터 바꾸기]를 누르면 같은 시트에서 고르기 창으로
/// (시트를 닫았다 다시 여는 대신 한 시트 안에서 바꿔서, 시트가 겹쳐 안 뜨는 일이 없게)
struct CharacterInfoSheet: View {
    @ObservedObject private var online = OnlineService.shared
    let onShop: () -> Void
    let onClose: () -> Void
    @State private var picking = false

    var body: some View {
        if picking {
            CharacterPickerSheet(onShop: onShop, onClose: onClose)
        } else {
            sheetFrame(title: HeroText.title, onClose: onClose) {
                if let p = online.profile {
                    // 기본 햄스터(장착 없음 · 무료 햄스터)는 nil
                    let a: Animal? = p.equipped.shownSkin.flatMap { $0 == .hamster ? nil : $0 }
                    Critter(side: .hamster, skin: a, happy: true,
                            ribbons: a == .rabbit ? min(max(p.winStreak, 0), Shop.rabbitMaxRibbons) : 0)
                        .frame(width: 140, height: 140)
                    Text(a?.label ?? HeroText.basicName)
                        .font(.system(size: 20, weight: .black)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                    Text(HeroText.equipped).font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.primaryDark)
                    Text(desc(a, p))
                        .font(.system(size: 14)).foregroundColor(UiColor.text)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .fixedSize(horizontal: false, vertical: true)
                        .padding(.top, 6)
                    if let c = p.clock, p.animalCount(c) > 0 {
                        Text(ClockText.lobbyBadge(c.label, p.animalCount(c)))
                            .font(.system(size: 12, weight: .bold)).foregroundColor(Color(hex: 0xC77700))
                            .padding(.horizontal, 8).padding(.vertical, 2)
                            .background(RoundedRectangle(cornerRadius: 10).fill(Color(hex: 0xFFF3C4)))
                            .padding(.top, 4)
                    }
                    Button { picking = true } label: {
                        Text(HeroText.change).font(.system(size: 16, weight: .bold)).foregroundColor(.white)
                            .padding(.horizontal, 22).padding(.vertical, 10)
                            .background(Capsule().fill(UiColor.primary))
                    }
                    .padding(.top, 10)
                    if a == nil {
                        Button(action: onShop) {
                            Text(HeroText.shop).font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.accent)
                                .padding(.horizontal, 18).padding(.vertical, 8)
                                .overlay(Capsule().stroke(UiColor.accent))
                        }
                    }
                }
            }
        }
    }

    /// 상점 카드와 같은 설명 (효과 + 공격 흔적)
    private func desc(_ a: Animal?, _ p: Profile) -> String {
        guard let a else { return HeroText.basicDesc }
        if a.rankOnly { return ShopView.unicornDesc(a, p) + "\n" + markDesc(a) }
        return ShopView.skinCardDesc(a, p)
    }
}

/// 🐾 캐릭터 바꾸기: 가진 캐릭터 목록에서 골라 바로 바꾸기 (로비 캐릭터 → CharacterInfoSheet → 여기)
struct CharacterPickerSheet: View {
    @ObservedObject private var online = OnlineService.shared
    let onShop: () -> Void
    let onClose: () -> Void

    private let columns = [GridItem(.flexible(), spacing: 8), GridItem(.flexible(), spacing: 8), GridItem(.flexible(), spacing: 8)]

    var body: some View {
        sheetFrame(title: tr("🐾 캐릭터 바꾸기", "🐾 Change character", zh: "🐾 更换角色", hi: "🐾 किरदार बदलें", es: "🐾 Cambiar personaje", fr: "🐾 Changer de perso", ar: "🐾 تغيير الشخصية", de: "🐾 Figur wechseln", pt: "🐾 Trocar personagem", ru: "🐾 Сменить персонажа", ja: "🐾 キャラを変える", th: "🐾 เปลี่ยนตัวละคร", vi: "🐾 Đổi nhân vật", id: "🐾 Ganti karakter", tw: "🐾 更換角色"), onClose: onClose) {
            if let p = online.profile {
                Text(tr("눌러서 바로 바꿔요", "Tap one to switch", zh: "点一下就能更换", hi: "बदलने के लिए किसी एक को दबाएँ", es: "Toca uno para cambiar", fr: "Touche-en un pour changer", ar: "اضغط على واحدة للتبديل", de: "Tippe zum Wechseln auf eine", pt: "Toque em um para trocar", ru: "Нажмите, чтобы сменить", ja: "タップですぐ変更", th: "แตะเพื่อเปลี่ยน", vi: "Chạm để đổi", id: "Ketuk untuk ganti", tw: "點一下就能更換"))
                    .font(.system(size: 13)).foregroundColor(UiColor.text.opacity(0.7))
                LazyVGrid(columns: columns, spacing: 8) {
                    ForEach(Array(equippableAnimals(p).enumerated()), id: \.offset) { _, a in
                        cell(a, p)
                    }
                }
                clockRow(p)
                Text(tr("📖 캐릭터별 상세 설명은 상점에서 볼 수 있어요", "📖 See each character's details in the shop",
                        zh: "📖 各角色的详细说明可在商店查看", hi: "📖 हर किरदार की जानकारी दुकान में देखें", es: "📖 Mira los detalles de cada personaje en la tienda", fr: "📖 Vois les détails de chaque perso dans la boutique", ar: "📖 اطّلع على تفاصيل كل شخصية في المتجر", de: "📖 Details zu jeder Figur findest du im Shop", pt: "📖 Veja os detalhes de cada personagem na loja", ru: "📖 Подробности о каждом персонаже — в магазине", ja: "📖 キャラごとの詳しい説明はショップで見られるよ", th: "📖 ดูรายละเอียดตัวละครในร้านค้า", vi: "📖 Xem chi tiết nhân vật trong cửa hàng", id: "📖 Lihat detail karakter di toko", tw: "📖 各角色的詳細說明可在商店查看"))
                    .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent).multilineTextAlignment(.center)
                    .padding(.top, 8)
                Button(action: onShop) {
                    Text(tr("🛒 상점 가기", "🛒 Go to shop", zh: "🛒 去商店", hi: "🛒 दुकान पर जाएँ", es: "🛒 Ir a la tienda", fr: "🛒 Aller à la boutique", ar: "🛒 اذهب إلى المتجر", de: "🛒 Zum Shop", pt: "🛒 Ir à loja", ru: "🛒 В магазин", ja: "🛒 ショップへ", th: "🛒 ไปร้านค้า", vi: "🛒 Tới cửa hàng", id: "🛒 Ke toko", tw: "🛒 去商店"))
                        .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.accent)
                        .padding(.horizontal, 18).padding(.vertical, 8)
                        .overlay(Capsule().stroke(UiColor.accent))
                }
            }
        }
    }

    private func cell(_ a: Animal?, _ p: Profile) -> some View {
        let on = p.equipped == a || (a == nil && p.equipped == .hamster)
        return Button {
            guard !on, !online.busy else { return }
            Task { await online.equip(a) }
            onClose()
        } label: {
            VStack(spacing: 2) {
                Critter(side: .hamster, skin: a, happy: on,
                        ribbons: a == .rabbit ? min(max(p.winStreak, 0), Shop.rabbitMaxRibbons) : 0)
                    .frame(width: 56, height: 56)
                Text(a?.label ?? tr("기본 햄스터", "Basic hamster", zh: "基础仓鼠", hi: "साधारण हैम्स्टर", es: "Hámster básico", fr: "Hamster de base", ar: "هامستر عادي", de: "Standardhamster", pt: "Hamster básico", ru: "Обычный хомяк", ja: "ふつうのハムスター", th: "แฮมสเตอร์พื้นฐาน", vi: "Hamster cơ bản", id: "Hamster dasar", tw: "基礎倉鼠"))
                    .font(.system(size: 12, weight: on ? .black : .semibold)).foregroundColor(UiColor.text)
                    .multilineTextAlignment(.center).lineLimit(2)
                if on {
                    Text(tr("✅ 장착 중", "✅ Equipped", zh: "✅ 已装备", hi: "✅ लगाया हुआ", es: "✅ Equipado", fr: "✅ Équipé", ar: "✅ مُجهَّز", de: "✅ Ausgerüstet", pt: "✅ Equipado", ru: "✅ Надето", ja: "✅ 装備中", th: "✅ ใส่อยู่", vi: "✅ Đang dùng", id: "✅ Dipakai", tw: "✅ 已裝備"))
                        .font(.system(size: 11, weight: .bold)).foregroundColor(UiColor.primaryDark)
                }
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 8).padding(.horizontal, 4)
            .background(RoundedRectangle(cornerRadius: 16).fill(on ? UiColor.primary.opacity(0.18) : Color.white.opacity(0.6)))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(on ? UiColor.primary : UiColor.text.opacity(0.12), lineWidth: on ? 2 : 1))
        }
        .buttonStyle(.plain)
    }

    /// ⏱ 가진 시계 햄스터를 1개만 "적용" (장착 캐릭터와 따로, 다시 누르면 해제). 가진 게 없으면 안 보임
    @ViewBuilder
    private func clockRow(_ p: Profile) -> some View {
        let clocks = Animal.allCases.filter { $0.consumable && p.animalCount($0) > 0 }
        if !clocks.isEmpty {
            VStack(alignment: .leading, spacing: 4) {
                Text(ClockText.pickerTitle).font(.system(size: 14, weight: .black)).foregroundColor(UiColor.text)
                Text(ClockText.pickerHint).font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.7))
                LazyVGrid(columns: columns, spacing: 8) {
                    ForEach(clocks, id: \.self) { a in clockCell(a, p) }
                }
            }
            .padding(.top, 10)
        }
    }

    private func clockCell(_ a: Animal, _ p: Profile) -> some View {
        let on = p.clock == a
        return Button {
            guard !online.busy else { return }
            Task { await online.applyClock(on ? nil : a) }
        } label: {
            VStack(spacing: 2) {
                Critter(side: .hamster, skin: a, happy: on).frame(width: 48, height: 48)
                Text(a.label).font(.system(size: 11, weight: on ? .black : .semibold)).foregroundColor(UiColor.text)
                    .multilineTextAlignment(.center).lineLimit(2)
                Text(on ? ClockText.applied : "×\(p.animalCount(a))")
                    .font(.system(size: 11, weight: on ? .bold : .regular))
                    .foregroundColor(on ? Color(hex: 0xC77700) : UiColor.text.opacity(0.6))
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 8).padding(.horizontal, 4)
            .background(RoundedRectangle(cornerRadius: 16).fill(on ? Color(hex: 0xFFF3C4) : Color.white.opacity(0.6)))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(on ? Color(hex: 0xFFC94D) : UiColor.text.opacity(0.12), lineWidth: on ? 2 : 1))
        }
        .buttonStyle(.plain)
    }
}
