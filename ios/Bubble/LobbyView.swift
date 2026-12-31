import AuthenticationServices
import BubbleCore
import SwiftUI

/// 로비: 언어, 상점, 로그인/프로필, 랜덤 매칭, AI 대전, 친구 초대, 랭킹
struct LobbyView: View {
    @ObservedObject var lang = LangStore.shared
    @ObservedObject var online = OnlineService.shared
    @ObservedObject var story = StoryState.shared
    @ObservedObject var ads = Ads.shared
    var onStartAi: (AiLevel) -> Void
    var onRandomMatch: () -> Void
    var onFriendBattle: () -> Void
    var onShop: () -> Void
    /// 🎓 튜토리얼 시작
    var onTutorial: () -> Void = {}
    /// ⚔️ 친구·최근 상대에게 대전 요청
    var onChallenge: (SocialPlayer) -> Void = { _ in }
    /// 🔁 AI 대전 뒤에도 사람 상대를 찾는 중이면 끝나는 시각 (랜덤 매칭 버튼 바로 위에 표시)
    var searchingUntil: Date? = nil
    var onStopSearching: () -> Void = {}
    /// 🗺️ 햄스터 모험 스테이지 시작
    var onStartStage: (Int) -> Void = { _ in }

    @State private var showRules = false
    @State private var tutorialAsked = false
    @State private var showMusic = false
    @State private var showCharacters = false
    @State private var showHeroInfo = false
    @State private var cardOf: RankedPlayer?

    /// 닉네임: 첫 변경은 무료, 그다음은 변경권이 있어야
    private var canRename: Bool {
        guard let p = online.profile else { return true }
        return !p.freeRenameUsed || p.renameTickets > 0
    }

    private var renameNote: String {
        guard let p = online.profile, p.freeRenameUsed else {
            return tr("🎁 첫 변경은 무료예요!", "🎁 Your first change is free!", zh: "🎁 第一次修改免费！", hi: "🎁 पहली बार बदलना मुफ़्त है!", es: "🎁 ¡El primer cambio es gratis!",
                      fr: "🎁 Le premier changement est gratuit !", ar: "🎁 التغيير الأول مجاني!", de: "🎁 Die erste Änderung ist gratis!", pt: "🎁 A primeira troca é grátis!", ru: "🎁 Первая смена бесплатно!", ja: "🎁 最初の変更は無料！", th: "🎁 เปลี่ยนครั้งแรกฟรี!", vi: "🎁 Lần đổi đầu tiên miễn phí!", id: "🎁 Ganti pertama gratis!", tw: "🎁 第一次修改免費！")
        }
        if p.renameTickets > 0 {
            return tr("✏️ 변경권 1장을 써요 (보유 \(p.renameTickets)장)", "✏️ Uses 1 rename ticket (you have \(p.renameTickets))",
                      zh: "✏️ 使用 1 张改名券（拥有 \(p.renameTickets) 张）", hi: "✏️ 1 निकनेम टिकट लगेगा (आपके पास \(p.renameTickets))", es: "✏️ Usa 1 cupón de cambio (tienes \(p.renameTickets))", fr: "✏️ Utilise 1 ticket (tu en as \(p.renameTickets))",
                      ar: "✏️ يستهلك تذكرة تغيير اسم واحدة (لديك \(p.renameTickets))", de: "✏️ Nutzt 1 Namensticket (du hast \(p.renameTickets))", pt: "✏️ Usa 1 cupom de troca (você tem \(p.renameTickets))", ru: "✏️ Тратится 1 талон (у вас \(p.renameTickets))", ja: "✏️ 変更券を1枚使います（所持\(p.renameTickets)枚）", th: "✏️ ใช้ตั๋วเปลี่ยนชื่อ 1 ใบ (มี \(p.renameTickets) ใบ)", vi: "✏️ Dùng 1 vé đổi tên (bạn có \(p.renameTickets))", id: "✏️ Pakai 1 tiket ganti nama (punya \(p.renameTickets))", tw: "✏️ 使用 1 張改名券（擁有 \(p.renameTickets) 張）")
        }
        let price = Shop.renamePrice
        return tr("✏️ 닉네임 변경권이 필요해요 · 상점에서 \(price)점", "✏️ You need a rename ticket · \(price) pts in the shop",
                  zh: "✏️ 需要改名券 · 商店 \(price) 分", hi: "✏️ निकनेम टिकट चाहिए · दुकान में \(price) अंक", es: "✏️ Necesitas un cupón de cambio · \(price) pts en la tienda", fr: "✏️ Il faut un ticket de pseudo · \(price) pts en boutique",
                  ar: "✏️ تحتاج تذكرة تغيير اسم · \(price) نقطة في المتجر", de: "✏️ Du brauchst ein Namensticket · \(price) Pkt im Shop", pt: "✏️ Precisa de um cupom de troca · \(price) pts na loja", ru: "✏️ Нужен талон смены ника · \(price) очк. в магазине",
                  ja: "✏️ ニックネーム変更券が必要です · ショップで\(price)点", th: "✏️ ต้องใช้ตั๋วเปลี่ยนชื่อ · \(price) แต้มในร้านค้า", vi: "✏️ Cần vé đổi tên · \(price) điểm trong cửa hàng", id: "✏️ Perlu tiket ganti nama · \(price) poin di toko", tw: "✏️ 需要改名券 · 商店 \(price) 分")
    }
    @State private var showRanks = false
    @State private var renaming = false
    @State private var newName = ""
    @State private var confirmDelete = false
    @State private var showAdmin = false
    @State private var showOnline = false
    // 🧭 로비 메뉴 팝업들
    @State private var showRanking = false
    @State private var showFriends = false
    @State private var showDaily = false
    /// 🧭 로비 안내 끝에서 모험을 시작하는 중 (서버를 기다리는 동안 📅 출석 팝업이 끼어들지 않게)
    @State private var startingStage = false
    @State private var showStarter = false
    @State private var showAi = false
    @State private var showSettings = false

    /// 👥 친구 버튼 빨간 숫자: 받은 친구 요청 + 받은 선물
    private var friendBadge: String? {
        let n = (online.social?.incoming.count ?? 0) + (online.social?.pendingGifts.count ?? 0)
        return n > 0 ? "\(n)" : nil
    }

    /// 팝업(시트)이 떠 있으면 배경·가운데 캐릭터 움직임을 멈춤 (가려져 있으니 폰이 팝업을 그리는 데 힘을 쓰게)
    private var popupOn: Bool {
        showRules || showMusic || showCharacters || showHeroInfo || showRanks || showAdmin || showOnline || cardOf != nil ||
            showRanking || showFriends || showDaily || showStarter || showAi || showSettings || renaming || confirmDelete || online.adventure != nil
    }

    /// 🗺️ 햄스터 모험 팝업이 열려 있는지
    private var adventureOn: Binding<Bool> {
        Binding(get: { online.adventure != nil }, set: { on in if !on { online.adventure = nil } })
    }

    private var adventureSheet: some View {
        sheetFrame(title: StageText.title, scrollTo: online.adventure.map { AnyHashable("stage\($0)") }, onClose: { online.adventure = nil }) {
            if let p = online.profile, let open = online.adventure {
                AdventureView(profile: p, open: open, onOpen: { online.adventure = $0 },
                              onStart: { n in online.adventure = nil; onStartStage(n) })
            }
        }
    }

    /// CI 스크린샷: "-open info" 캐릭터 설명 창, "-open picker" 캐릭터 바꾸기 창, "-open ranks" 계급표
    private func openForScreenshot() {
        let args = ProcessInfo.processInfo.arguments
        if let i = args.firstIndex(of: "-open"), i + 1 < args.count, online.profile != nil {
            DispatchQueue.main.asyncAfter(deadline: .now() + 1) {
                if args[i + 1] == "info" { showHeroInfo = true }
                if args[i + 1] == "picker" { showCharacters = true }
                if args[i + 1] == "ranks" { showRanks = true }
            }
        }
    }

    /// 🏆 랭킹 팝업
    private var rankingSheet: some View {
            sheetFrame(title: "🏆 " + LobbyText.ranking, onClose: { showRanking = false }) {
                if let me = online.profile {
                    VStack(spacing: 8) {
                        RankTabsView(weekly: online.weeklyTab) { online.selectRankTab(weekly: $0) }
                        if online.weeklyTab {
                            WeeklyRankingView(w: online.weekly, myUid: me.uid, autoAskPush: me.tutorialSeen && online.welcome == nil) { cardOf = $0 }
                        } else {
                        Text(tr("🏆 처음부터 모은 점수(계급 점수) 순위예요", "🏆 Ranked by total score (your rank points)",
                                zh: "🏆 按累计总分（段位分）排名", hi: "🏆 कुल स्कोर के हिसाब से रैंकिंग (आपके रैंक अंक)", es: "🏆 Clasificación por puntuación total", fr: "🏆 Classement au score total",
                                ar: "🏆 الترتيب حسب مجموع النقاط (نقاط رتبتك)", de: "🏆 Rangliste nach Gesamtpunkten", pt: "🏆 Ranking pela pontuação total", ru: "🏆 Рейтинг по общему счёту", ja: "🏆 累計スコア（ランク点）の順位", th: "🏆 จัดอันดับตามคะแนนรวม (แต้มระดับของคุณ)", vi: "🏆 Xếp theo tổng điểm (điểm hạng của bạn)", id: "🏆 Diurutkan berdasarkan skor total (poin pangkatmu)", tw: "🏆 按累計總分（段位分）排名"))
                            .font(.system(size: 11)).foregroundColor(UiColor.text.opacity(0.7))
                            .frame(maxWidth: .infinity, alignment: .leading)
                        Text(tr("🔄 1분마다 갱신 · 이름을 누르면 프로필 카드", "🔄 Updates every minute · tap a name for their card",
                                zh: "🔄 每分钟更新 · 点名字查看名片", hi: "🔄 हर मिनट अपडेट · कार्ड देखने के लिए नाम दबाएँ", es: "🔄 Se actualiza cada minuto · toca un nombre", fr: "🔄 Mis à jour chaque minute · touche un nom",
                                ar: "🔄 يتحدّث كل دقيقة · اضغط على اسم لرؤية بطاقته", de: "🔄 Jede Minute aktualisiert · Namen antippen", pt: "🔄 Atualiza a cada minuto · toque num nome",
                                ru: "🔄 Обновляется каждую минуту · нажмите на имя", ja: "🔄 1分ごとに更新 · 名前をタップでカード", th: "🔄 อัปเดตทุกนาที · แตะชื่อเพื่อดูการ์ด", vi: "🔄 Cập nhật mỗi phút · chạm tên để xem thẻ", id: "🔄 Diperbarui tiap menit · ketuk nama untuk lihat kartunya", tw: "🔄 每分鐘更新 · 點名字查看名片"))
                            .font(.system(size: 11)).foregroundColor(UiColor.text.opacity(0.55))
                            .frame(maxWidth: .infinity, alignment: .leading)
                        ForEach(Array(online.leaderboard.enumerated()), id: \.element.uid) { i, p in
                            let r = p.ranked(i + 1)
                            RankingRowView(p: r, me: p.uid == me.uid) { cardOf = r }
                        }
                        // TOP 100 밖이면 내 순위와 위아래 2명
                        if let r = online.myRank, !online.aroundMe.isEmpty {
                            Text(tr("📍 내 순위: \(r)위", "📍 My rank: #\(r)", zh: "📍 我的排名：第 \(r) 名", hi: "📍 मेरी रैंक: #\(r)", es: "📍 Mi puesto: #\(r)",
                                    fr: "📍 Mon rang : #\(r)", ar: "📍 ترتيبي: #\(r)", de: "📍 Mein Platz: #\(r)", pt: "📍 Minha posição: #\(r)", ru: "📍 Моё место: #\(r)",
                                    ja: "📍 自分の順位：\(r)位", th: "📍 อันดับของฉัน: #\(r)", vi: "📍 Hạng của tôi: #\(r)", id: "📍 Peringkatku: #\(r)", tw: "📍 我的排名：第 \(r) 名"))
                                .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text)
                                .frame(maxWidth: .infinity, alignment: .leading).padding(.top, 10)
                            ForEach(online.aroundMe) { row in
                                RankingRowView(p: row.ranked, me: row.uid == me.uid) { cardOf = row.ranked }
                            }
                        }
                        }
                    }
                }

            }
    }

    /// 로비 화면 본체 (팝업 제외). body가 너무 커지면 컴파일러가 타입 검사 시간 초과로 실패해서 나눔
    private var lobbyMain: some View {
        ZStack {
            // 🎨 장착한 캐릭터마다 다른 움직이는 배경
            CharacterScene(skin: online.profile?.equipped.shownSkin, paused: popupOn)
            VStack(spacing: 8) {
                // ── 윗줄: 🌐 언어 · 🔊 음악 켜기/끄기 · 🎵 음악 고르기 · ⚙️ 설정
                HStack(spacing: 8) {
                    Menu {
                        ForEach(LangCode.allCases) { code in
                            Button((code == lang.code ? "✓ " : "") + code.label) { lang.code = code }
                        }
                    } label: {
                        // 언어 이름이 길면 칩만 줄어듦 (⚙️ 설정 버튼은 그대로)
                        Text("🌐 \(lang.code.chip) ▾")
                            .font(.system(size: 13, weight: .bold))
                            .lineLimit(1).truncationMode(.tail)
                            .foregroundColor(UiColor.text)
                            .padding(.horizontal, 12).padding(.vertical, 6)
                            .background(Capsule().fill(.white.opacity(0.7)))
                    }
                    MusicToggle()
                    Button { showMusic = true } label: {
                        Text("🎵").font(.system(size: 18))
                            .padding(.horizontal, 10).padding(.vertical, 4)
                            .background(Capsule().fill(.white.opacity(0.75)))
                    }
                    .buttonStyle(.plain)
                    Spacer()
                    Button { showSettings = true } label: {
                        Text("⚙️").font(.system(size: 18))
                            .padding(.horizontal, 10).padding(.vertical, 4)
                            .background(Capsule().fill(.white.opacity(0.75)))
                    }
                    .buttonStyle(.plain)
                }
                // 관리자만: 🛠 포인트 수정 · 🟢 동시 접속자 수 (윗줄이 좁아지지 않게 아랫줄에)
                if online.profile?.admin == true || online.onlineCount != nil {
                    HStack(spacing: 8) {
                        // 관리자만: 🛠 포인트 수정
                        if online.profile?.admin == true {
                            Button { showAdmin = true } label: {
                                Text("🛠").font(.system(size: 18))
                                    .padding(.horizontal, 10).padding(.vertical, 4)
                                    .background(Capsule().fill(.white.opacity(0.75)))
                            }
                        }
                        if let n = online.onlineCount {
                            Text(tr("🟢 \(n)명 접속", "🟢 \(n) online", zh: "🟢 在线 \(n)", hi: "🟢 \(n) ऑनलाइन", es: "🟢 \(n) en línea", fr: "🟢 \(n) en ligne",
                                    ar: "🟢 \(n) متصل", de: "🟢 \(n) online", pt: "🟢 \(n) online", ru: "🟢 \(n) в сети", ja: "🟢 \(n)人接続中", th: "🟢 ออนไลน์ \(n) คน", vi: "🟢 \(n) đang online", id: "🟢 \(n) online", tw: "🟢 線上 \(n)"))
                                .font(.system(size: 13, weight: .black)).foregroundColor(Color(hex: 0x2E7D32))
                                .padding(.horizontal, 10).padding(.vertical, 6)
                                .background(Capsule().fill(.white.opacity(0.75)))
                                .onTapGesture { showOnline = true }
                        }
                        Spacer()
                    }
                }


                // ── 내 정보 (로그인 전에는 로그인/접속 상태 카드)
                card { accountSection }

                // ── 가운데: 내 캐릭터를 크게 + 양옆 메뉴
                HStack(alignment: .center, spacing: 0) {
                    VStack(spacing: 6) {
                        if online.profile != nil {
                            LobbyIconButton(emoji: "🛒", label: LobbyText.shop, bg: UiColor.gold, bob: true, paused: popupOn, action: onShop).tourSpot(.shop)
                            LobbyIconButton(emoji: "🏆", label: LobbyText.ranking, paused: popupOn) { showRanking = true }
                            if online.available {
                                LobbyIconButton(emoji: "👥", label: LobbyText.friends, badge: friendBadge, paused: popupOn) {
                                    showFriends = true
                                    Task { await online.refreshSocial() }
                                }
                                .tourSpot(.friends)
                            }
                        }
                    }
                    LobbyHero(profile: online.profile, paused: popupOn,
                              onTap: { if online.profile != nil { showHeroInfo = true } },
                              onChange: { if online.profile != nil { showCharacters = true } })
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                    VStack(spacing: 6) {
                        if let p = online.profile {
                            LobbyIconButton(emoji: "", label: LobbyText.checkin, badge: p.checkinDay != OnlineService.today() ? "!" : nil,
                                            icon: AnyView(BlankCalendarIcon()), paused: popupOn) { showDaily = true }
                                .tourSpot(.checkin)
                            // 🗺️ 햄스터 모험: 다 깰 때까지 느낌표
                            LobbyIconButton(emoji: "🗺️", label: StageText.menu, badge: p.stageClear < Stages.all.count ? "!" : nil, paused: popupOn) {
                                online.adventure = Stages.next(cleared: p.stageClear)
                            }
                            .tourSpot(.adventure)
                            if !p.starterPack {
                                LobbyIconButton(emoji: "🎁", label: LobbyText.gift, badge: "!", wiggle: true, paused: popupOn) { showStarter = true }
                            }
                        }
                    }
                }
                .frame(maxHeight: .infinity)

                // ── 아래: 🎲 랜덤 매칭 (가장 크게) · 🤖 AI 대전
                if let i = online.info {
                    Text(i).font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.accent).multilineTextAlignment(.center)
                }
                // 🔁 AI 대전 뒤에도 사람 상대를 찾는 중이면 랜덤 매칭 버튼 바로 위에 (눈에 잘 띄게)
                if let until = searchingUntil {
                    BackgroundMatchChip(until: until, compact: false, onCancel: onStopSearching)
                        .background(Capsule().fill(Color.white).shadow(radius: 3))
                }
                // 🧭 로비 안내는 두 버튼을 한 번에 짚음
                VStack(spacing: 8) {
                Button(action: onRandomMatch) {
                    VStack(spacing: 2) {
                        Text(t("🎲  랜덤 매칭")).font(.system(size: 22, weight: .black))
                        Text(tr("익명의 상대와 1:1 대결 · 승리 +\(Shop.winPoints) · 패배 -\(Shop.losePoints)", "1:1 vs an anonymous player · Win +\(Shop.winPoints) · Lose -\(Shop.losePoints)",
                                zh: "与匿名玩家 1:1 对战 · 胜 +\(Shop.winPoints) · 负 -\(Shop.losePoints)", hi: "गुमनाम खिलाड़ी से 1:1 · जीत +\(Shop.winPoints) · हार -\(Shop.losePoints)", es: "1:1 contra un jugador anónimo · Gana +\(Shop.winPoints) · Pierde -\(Shop.losePoints)",
                                fr: "1:1 contre un joueur anonyme · Victoire +\(Shop.winPoints) · Défaite -\(Shop.losePoints)", ar: "1:1 ضد لاعب مجهول · الفوز +\(Shop.winPoints) · الخسارة -\(Shop.losePoints)", de: "1:1 gegen anonyme Gegner · Sieg +\(Shop.winPoints) · Niederlage -\(Shop.losePoints)",
                                pt: "1:1 contra um jogador anônimo · Vitória +\(Shop.winPoints) · Derrota -\(Shop.losePoints)", ru: "1:1 с анонимным игроком · Победа +\(Shop.winPoints) · Поражение -\(Shop.losePoints)",
                                ja: "匿名の相手と1対1 · 勝ち +\(Shop.winPoints) · 負け -\(Shop.losePoints)", th: "1:1 กับผู้เล่นนิรนาม · ชนะ +\(Shop.winPoints) · แพ้ -\(Shop.losePoints)", vi: "1:1 với người lạ · Thắng +\(Shop.winPoints) · Thua -\(Shop.losePoints)", id: "1:1 lawan pemain anonim · Menang +\(Shop.winPoints) · Kalah -\(Shop.losePoints)", tw: "與匿名玩家 1:1 對戰 · 勝 +\(Shop.winPoints) · 負 -\(Shop.losePoints)"))
                            .font(.system(size: 12))
                        Text(tr("10초 안에 상대가 없으면 🤖 AI와 대결 · 이 판은 져도 감점 없어요", "No opponent in 10s? Face 🤖 AI · No points lost if you lose",
                                zh: "10 秒内没有对手将与 🤖 AI 对战 · 输了也不扣分", hi: "10 सेकंड में विरोधी नहीं तो 🤖 AI · हारने पर अंक नहीं कटेंगे", es: "¿Sin rival en 10 s? Juegas contra 🤖 IA · Si pierdes, no pierdes puntos",
                                fr: "Pas d’adversaire en 10 s ? 🤖 IA · Aucune perte de points", ar: "لا خصم خلال 10 ث؟ ستواجه 🤖 الذكاء الاصطناعي · بلا خسارة نقاط", de: "Kein Gegner in 10 s? 🤖 KI · Kein Punktverlust bei Niederlage",
                                pt: "Sem rival em 10 s? Enfrente 🤖 IA · Sem perder pontos", ru: "Нет соперника за 10 с? 🤖 ИИ · Очки не снимут",
                                ja: "10秒以内に相手がいなければ 🤖 AIと対戦 · 負けても減点なし", th: "ไม่มีคู่แข่งใน 10 วิ? เจอ 🤖 AI · แพ้ก็ไม่เสียแต้ม", vi: "Không có đối thủ trong 10s? Đấu 🤖 AI · Thua không bị trừ điểm", id: "Tak ada lawan dalam 10 dtk? Lawan 🤖 AI · Kalah tak kurangi poin", tw: "10 秒內沒有對手將與 🤖 AI 對戰 · 輸了也不扣分"))
                            .font(.system(size: 12))
                    }
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.horizontal, 18).padding(.vertical, 10)
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity, minHeight: 76)
                    .background(RoundedRectangle(cornerRadius: 28).fill(UiColor.primary.opacity(online.profile == nil ? 0.4 : 1)))
                }
                .disabled(online.profile == nil)
                Button { showAi = true } label: {
                    VStack(spacing: 2) {
                        Text(t("🤖 AI 대전")).font(.system(size: 19, weight: .black))
                        Text(AiLevel.allCases.map { $0.label }.joined(separator: " · ")).font(.system(size: 12))
                    }
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 18).padding(.vertical, 6)
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity, minHeight: 56)
                    .background(RoundedRectangle(cornerRadius: 24).fill(UiColor.accent))
                }
                }
                .tourSpot(.match)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 10)
        }
    }

    /// 다른 팝업·축하 화면이 없는 조용한 로비인지 (🧭 로비 안내와 📅 출석 팝업은 이때만 띄움)
    private var calm: Bool { online.lobbyCalm && !popupOn && !story.showPrologue }

    /// 🧭 새로 온 사람(아직 한 판도 안 둠)에게 처음 한 번
    private var tourOn: Bool {
        guard calm, !online.lobbyTourSeen, let p = online.profile else { return false }
        return p.wins + p.losses == 0
    }

    /// 📅 오늘 출석을 안 했으면 하루 한 번 (로비 안내가 끝난 뒤, 사람 상대를 찾는 중이 아닐 때)
    private var askCheckin: Bool { calm && !tourOn && !startingStage && searchingUntil == nil && online.checkinPopupDue }

    var body: some View {
        lobbyMain
        .overlayPreferenceValue(TourSpotKey.self) { spots in
            GeometryReader { geo in
                if tourOn {
                    LobbyTour(rects: spots.mapValues { geo[$0] }, height: geo.size.height) { play in
                        startingStage = play
                        online.finishLobbyTour(play: play)
                        if play { onStartStage(Stages.next(cleared: online.profile?.stageClear ?? 0)) }
                    }
                    .transition(.opacity)
                }
            }
        }
        .task(id: askCheckin) {
            guard askCheckin else { return }
            try? await Task.sleep(nanoseconds: 700_000_000)
            guard !Task.isCancelled else { return }
            online.checkinPopupShown()
            showDaily = true
        }
        // 🧭 로비 메뉴 팝업들
        .sheet(isPresented: $showRanking) {
            rankingSheet
            // 이름을 누르면 프로필 카드 (팝업 위에 띄움)
            .overlay {
                if let c = cardOf {
                    PlayerCardView(p: c, me: c.uid == online.profile?.uid) { cardOf = nil }
                }
            }
        }
        .sheet(isPresented: $showFriends) {
            sheetFrame(title: "👥 " + LobbyText.friends, onClose: { showFriends = false }) {
                Button(action: { showFriends = false; onFriendBattle() }) {
                    VStack(spacing: 2) {
                        Text(tr("👫  친구와 대전", "👫  Battle a Friend", zh: "👫  好友对战", hi: "👫  दोस्त से मुकाबला", es: "👫  Reta a un amigo", fr: "👫  Défier un ami",
                                ar: "👫  تحدَّ صديقًا", de: "👫  Freund herausfordern", pt: "👫  Desafiar um amigo", ru: "👫  Бой с другом", ja: "👫  友だちと対戦", th: "👫  แข่งกับเพื่อน", vi: "👫  Đấu với bạn bè", id: "👫  Tanding dengan Teman", tw: "👫  好友對戰"))
                            .font(.system(size: 19, weight: .black))
                        Text(tr("링크를 보내 1:1 · 승리 +\(Shop.friendWinPoints) · 패배 -\(Shop.friendLosePoints)",
                                "Send a link, play 1:1 · Win +\(Shop.friendWinPoints) · Lose -\(Shop.friendLosePoints)",
                                zh: "发送链接 1:1 · 胜 +\(Shop.friendWinPoints) · 负 -\(Shop.friendLosePoints)",
                                hi: "लिंक भेजें, 1:1 · जीत +\(Shop.friendWinPoints) · हार -\(Shop.friendLosePoints)", es: "Envía un enlace, 1:1 · Gana +\(Shop.friendWinPoints) · Pierde -\(Shop.friendLosePoints)",
                                fr: "Envoie un lien, 1:1 · Victoire +\(Shop.friendWinPoints) · Défaite -\(Shop.friendLosePoints)",
                                ar: "أرسل رابطًا والعب 1:1 · فوز +\(Shop.friendWinPoints) · خسارة -\(Shop.friendLosePoints)", de: "Link senden, 1:1 · Sieg +\(Shop.friendWinPoints) · Niederlage -\(Shop.friendLosePoints)",
                                pt: "Envie um link, 1:1 · Vitória +\(Shop.friendWinPoints) · Derrota -\(Shop.friendLosePoints)",
                                ru: "Отправьте ссылку, 1:1 · Победа +\(Shop.friendWinPoints) · Поражение -\(Shop.friendLosePoints)",
                                ja: "リンクを送って1対1 · 勝ち +\(Shop.friendWinPoints) · 負け -\(Shop.friendLosePoints)", th: "ส่งลิงก์ เล่น 1:1 · ชนะ +\(Shop.friendWinPoints) · แพ้ -\(Shop.friendLosePoints)", vi: "Gửi link, đấu 1:1 · Thắng +\(Shop.friendWinPoints) · Thua -\(Shop.friendLosePoints)", id: "Kirim link, main 1:1 · Menang +\(Shop.friendWinPoints) · Kalah -\(Shop.friendLosePoints)", tw: "發送連結 1:1 · 勝 +\(Shop.friendWinPoints) · 負 -\(Shop.friendLosePoints)"))
                            .font(.system(size: 12))
                    }
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.horizontal, 18).padding(.vertical, 10)
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity, minHeight: 64)
                    .background(RoundedRectangle(cornerRadius: 24).fill(UiColor.accent.opacity(online.profile == nil ? 0.4 : 1)))
                }
                .disabled(online.profile == nil)

                // 👥 최근 대전 5판 · 친구 목록 · 온라인 상대에게 대전 요청
                if online.profile != nil && online.available {
                    SocialCard(onChallenge: { p in showFriends = false; onChallenge(p) })
                }
                if let p = online.profile { InviteCard(profile: p) }
            }
        }
        .sheet(isPresented: $showDaily) {
            sheetFrame(title: LobbyText.dailyTitle, onClose: { showDaily = false }) {
                if let p = online.profile { DailyCard(profile: p) }
            }
        }
        .sheet(isPresented: $showStarter) {
            sheetFrame(title: "🎁 " + LobbyText.gift, onClose: { showStarter = false }) {
                if let p = online.profile, !p.starterPack { StarterPackCard() }
            }
        }
        // 🎁 받으면 선물 팝업은 닫음
        .onChange(of: online.profile?.starterPack ?? false) { got in
            if got { showStarter = false }
        }
        .sheet(isPresented: adventureOn) { adventureSheet }
        .sheet(isPresented: $showAi) {
            sheetFrame(title: t("🤖 AI 대전"), onClose: { showAi = false }) {
                VStack(spacing: 8) {
                    HStack(spacing: 8) {
                        ForEach(AiLevel.allCases, id: \.self) { lv in
                            VStack(spacing: 4) {
                                Button { showAi = false; onStartAi(lv) } label: {
                                    Text(lv.label)
                                        .font(.system(size: 15, weight: .medium))
                                        .foregroundColor(UiColor.accent)
                                        .lineLimit(1)
                                        .minimumScaleFactor(0.7)
                                        .frame(maxWidth: .infinity)
                                        .padding(.vertical, 12)
                                        .overlay(RoundedRectangle(cornerRadius: 16).stroke(UiColor.text.opacity(0.5)))
                                }
                                if online.profile != nil {
                                    Text("🏆 +\(lv.winPoints)   💔 \(lv.losePoints)")
                                        .font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.text.opacity(0.8)).lineLimit(1)
                                }
                                Text("⏱ " + secs(lv.turnSec))
                                    .font(.system(size: 12, weight: .bold))
                                    .foregroundColor(UiColor.accent)
                            }
                        }
                    }
                    if online.profile == nil {
                        Text(t("로그인하면 AI 대전도 점수가 걸려요"))
                            .font(.system(size: 12, weight: .semibold)).foregroundColor(UiColor.text.opacity(0.7))
                    }
                    // 🔍 사람 찾는 중에도 로비에서 고른 AI 판은 감점 (매칭에서 넘어온 판과 그 "한 판 더"만 감점 없음)
                    if online.profile != nil && searchingUntil != nil {
                        Text(tr("🔍 사람 찾는 중이어도 여기서 고른 AI 판은 지면 감점돼요", "🔍 Even while searching, AI games picked here cost points if you lose", zh: "🔍 即使正在寻找真人，在这里选的 AI 对战输了也会扣分", hi: "🔍 खोज के दौरान भी यहाँ चुना AI गेम हारने पर अंक कटेंगे", es: "🔍 Aunque sigas buscando, las partidas contra la IA elegidas aquí restan puntos si pierdes", fr: "🔍 Même pendant la recherche, les parties contre l’IA choisies ici coûtent des points en cas de défaite", ar: "🔍 حتى أثناء البحث، تُخصم النقاط عند خسارة مباريات الذكاء الاصطناعي التي تختارها هنا", de: "🔍 Auch während der Suche kosten hier gewählte KI-Partien bei Niederlage Punkte", pt: "🔍 Mesmo durante a busca, partidas contra a IA escolhidas aqui tiram pontos se você perder", ru: "🔍 Даже во время поиска за поражение в выбранной здесь игре с ИИ снимаются очки", ja: "🔍 人をさがしている間でも、ここで選んだAI対戦は負けると減点されます", th: "🔍 แม้กำลังหาผู้เล่น เกม AI ที่เลือกตรงนี้แพ้ก็เสียแต้ม", vi: "🔍 Kể cả khi đang tìm, trận AI chọn ở đây thua vẫn bị trừ điểm", id: "🔍 Meski sedang mencari, laga AI yang dipilih di sini tetap mengurangi poin jika kalah", tw: "🔍 即使正在尋找真人，在這裡選的 AI 對戰輸了也會扣分"))
                            .font(.system(size: 12, weight: .semibold)).foregroundColor(UiColor.danger).multilineTextAlignment(.center)
                    }
                }
            }
        }
        .sheet(isPresented: $showSettings) { settingsSheet }
        // 🎓 처음 한 번: 튜토리얼 권하기 (가입 환영 안내가 닫힌 뒤)
        .alert(tr("🎓 1분 튜토리얼", "🎓 1-minute tutorial", zh: "🎓 1分钟教程", hi: "🎓 1 मिनट का ट्यूटोरियल", es: "🎓 Tutorial de 1 minuto", fr: "🎓 Tutoriel d’1 minute", ar: "🎓 درس تعليمي في دقيقة", de: "🎓 1-Minuten-Tutorial", pt: "🎓 Tutorial de 1 minuto", ru: "🎓 Обучение за 1 минуту", ja: "🎓 1分チュートリアル", th: "🎓 บทสอน 1 นาที", vi: "🎓 Hướng dẫn 1 phút", id: "🎓 Tutorial 1 menit", tw: "🎓 1分鐘教學"),
               isPresented: Binding(get: { needsTutorial }, set: { if !$0 { tutorialAsked = true } })) {
            Button(tr("시작하기!", "Start!", zh: "开始！", hi: "शुरू!", es: "¡Empezar!", fr: "C’est parti !", ar: "ابدأ!", de: "Los!", pt: "Começar!", ru: "Начать!", ja: "はじめる！", th: "เริ่ม!", vi: "Bắt đầu!", id: "Mulai!", tw: "開始！")) { tutorialAsked = true; onTutorial() }
            Button(tr("나중에", "Later", zh: "以后再说", hi: "बाद में", es: "Luego", fr: "Plus tard", ar: "لاحقًا", de: "Später", pt: "Depois", ru: "Позже", ja: "あとで", th: "ไว้ทีหลัง", vi: "Để sau", id: "Nanti", tw: "以後再說"), role: .cancel) {
                tutorialAsked = true
                Task { await online.finishTutorial(completed: false) }
            }
        } message: {
            Text(tr("방울 대전, 처음이세요? 따라 하면서 금방 배워요!\n끝까지 하면 💰 +\(TutorialScript.coins) · 💖 부활물약 +1 선물!",
                    "New to bubble battles? Learn by playing along!\nFinish it for 💰 +\(TutorialScript.coins) and a 💖 revive potion!",
                    zh: "第一次玩泡泡对战？跟着做马上就会！\n完成可得 💰 +\(TutorialScript.coins) 和 💖 复活药水！",
                    hi: "बबल बैटल में नए हैं? साथ खेलकर सीखें!\nपूरा करें और पाएँ 💰 +\(TutorialScript.coins) और 💖 रिवाइव पोशन!", es: "¿Nuevo en las batallas de burbujas? ¡Aprende jugando!\n¡Termínalo y gana 💰 +\(TutorialScript.coins) y una 💖 poción de revivir!", fr: "Nouveau dans les combats de bulles ? Apprends en jouant !\nTermine-le pour 💰 +\(TutorialScript.coins) et une 💖 potion de résurrection !", ar: "جديد على معارك الفقاعات؟ تعلّم وأنت تلعب!\nأنهِه لتحصل على 💰 +\(TutorialScript.coins) و💖 جرعة إحياء!", de: "Neu bei Blasenkämpfen? Lern es beim Spielen!\nSchaff es für 💰 +\(TutorialScript.coins) und einen 💖 Wiederbelebungstrank!", pt: "Novo nas batalhas de bolhas? Aprenda jogando!\nTermine e ganhe 💰 +\(TutorialScript.coins) e uma 💖 poção de reviver!", ru: "Впервые в пузырьковых битвах? Учитесь, играя!\nПройдите и получите 💰 +\(TutorialScript.coins) и 💖 зелье оживления!", ja: "バブル対戦は初めて？やりながらすぐ覚えられるよ！\n最後までやると 💰 +\(TutorialScript.coins) と 💖 復活薬をプレゼント！", th: "เพิ่งเคยเล่นศึกฟองสบู่? เรียนรู้ด้วยการเล่นตาม!\nเล่นจบรับ 💰 +\(TutorialScript.coins) และ 💖 ยาชุบชีวิต!", vi: "Mới chơi đại chiến bong bóng? Vừa chơi vừa học nhé!\nHoàn thành để nhận 💰 +\(TutorialScript.coins) và 💖 thuốc hồi sinh!", id: "Baru main duel gelembung? Belajar sambil main!\nSelesaikan untuk dapat 💰 +\(TutorialScript.coins) dan 💖 ramuan hidup!", tw: "第一次玩泡泡對戰？跟著做馬上就會！\n完成可得 💰 +\(TutorialScript.coins) 和 💖 復活藥水！"))
        }
        .sheet(isPresented: $showAdmin) { AdminSheet { showAdmin = false } }
        .sheet(isPresented: $showOnline) { AdminOnlineSheet { showOnline = false } }
        .sheet(isPresented: $showMusic) { MusicPickerSheet { showMusic = false } }
        .onAppear { openForScreenshot() }
        .sheet(isPresented: $showCharacters) {
            CharacterPickerSheet(onShop: { showCharacters = false; onShop() }) { showCharacters = false }
        }
        .sheet(isPresented: $showHeroInfo) {
            CharacterInfoSheet(onShop: { showHeroInfo = false; onShop() }) { showHeroInfo = false }
        }
        .sheet(isPresented: $showRanks) { RanksSheet(myScore: online.profile?.score ?? 0) { showRanks = false } }
        .onChange(of: online.profile?.weeklyReward.map { !$0.seen } ?? false) { show in
            if show { Music.shared.sfx(.weekly) }
        }
        .alert(tr("🏆 주간 랭킹 보상!", "🏆 Weekly ranking reward!", zh: "🏆 每周排行奖励！", hi: "🏆 साप्ताहिक रैंकिंग इनाम!", es: "🏆 ¡Premio semanal!", fr: "🏆 Récompense hebdo !",
                  ar: "🏆 مكافأة الترتيب الأسبوعية!", de: "🏆 Wochenbelohnung!", pt: "🏆 Prêmio semanal!", ru: "🏆 Недельная награда!", ja: "🏆 週間ランキング報酬！", th: "🏆 รางวัลอันดับประจำสัปดาห์!", vi: "🏆 Thưởng xếp hạng tuần!", id: "🏆 Hadiah peringkat mingguan!", tw: "🏆 每週排行獎勵！"),
               isPresented: Binding(get: { online.profile?.weeklyReward.map { !$0.seen } ?? false }, set: { if !$0 { online.ackWeeklyReward() } })) {
            Button(tr("받았어요!", "Got it!", zh: "收到！", hi: "मिल गया!", es: "¡Genial!", fr: "Super !", ar: "تم!", de: "Danke!", pt: "Valeu!", ru: "Ура!", ja: "受け取った！", th: "รับแล้ว!", vi: "Đã nhận!", id: "Siap!", tw: "收到！")) { online.ackWeeklyReward() }
        } message: {
            let w = online.profile?.weeklyReward
            let c = w?.coins ?? 0
            if w?.play == true {
                Text(tr("지난주 주간 랭킹 참여 보상! 💰 상점 포인트 \(c)점을 드렸어요 🎉", "Thanks for playing in last week's ranking! Here are 💰 \(c) shop points 🎉",
                        zh: "上周排行参与奖励！获得 💰 \(c) 商店积分 🎉", hi: "पिछले हफ़्ते की रैंकिंग में खेलने का इनाम! 💰 \(c) शॉप पॉइंट 🎉", es: "¡Premio por participar la semana pasada! Toma 💰 \(c) puntos 🎉",
                        fr: "Merci d'avoir joué la semaine dernière ! 💰 \(c) points 🎉", ar: "مكافأة المشاركة في ترتيب الأسبوع الماضي! 💰 \(c) نقطة 🎉", de: "Teilnahmebelohnung für letzte Woche! 💰 \(c) Shop-Punkte 🎉",
                        pt: "Prêmio por participar na semana passada! 💰 \(c) pontos 🎉", ru: "Награда за участие на прошлой неделе! 💰 \(c) очков 🎉",
                        ja: "先週のランキング参加報酬！💰 ショップポイント \(c) をプレゼント 🎉", th: "รางวัลเข้าร่วมอันดับสัปดาห์ที่แล้ว! รับ 💰 \(c) แต้มร้านค้า 🎉", vi: "Thưởng tham gia xếp hạng tuần trước! Nhận 💰 \(c) điểm cửa hàng 🎉", id: "Hadiah ikut peringkat minggu lalu! Ini 💰 \(c) poin toko 🎉", tw: "上週排行參與獎勵！獲得 💰 \(c) 商店積分 🎉"))
            } else {
                Text(tr("지난주 \(w?.rank ?? 0)위! 💰 상점 포인트 \(w?.coins ?? 0)점을 드렸어요 🎉",
                        "You were #\(w?.rank ?? 0) last week! Here are 💰 \(w?.coins ?? 0) shop points 🎉",
                        zh: "上周第 \(w?.rank ?? 0) 名！获得 💰 \(w?.coins ?? 0) 商店积分 🎉", hi: "पिछले हफ़्ते #\(w?.rank ?? 0)! 💰 \(w?.coins ?? 0) शॉप पॉइंट 🎉", es: "¡Quedaste #\(w?.rank ?? 0) la semana pasada! Toma 💰 \(w?.coins ?? 0) 🎉",
                        fr: "Tu étais #\(w?.rank ?? 0) ! 💰 \(w?.coins ?? 0) points 🎉", ar: "كنت #\(w?.rank ?? 0) الأسبوع الماضي! 💰 \(w?.coins ?? 0) نقطة 🎉", de: "Letzte Woche Platz \(w?.rank ?? 0)! 💰 \(w?.coins ?? 0) 🎉",
                        pt: "Você foi #\(w?.rank ?? 0)! 💰 \(w?.coins ?? 0) pontos 🎉", ru: "На прошлой неделе #\(w?.rank ?? 0)! 💰 \(w?.coins ?? 0) 🎉",
                        ja: "先週は\(w?.rank ?? 0)位！💰 \(w?.coins ?? 0) をプレゼント 🎉", th: "สัปดาห์ที่แล้วคุณได้อันดับ #\(w?.rank ?? 0)! รับ 💰 \(w?.coins ?? 0) แต้มร้านค้าไปเลย 🎉", vi: "Tuần trước bạn hạng #\(w?.rank ?? 0)! Nhận 💰 \(w?.coins ?? 0) điểm cửa hàng 🎉", id: "Minggu lalu kamu #\(w?.rank ?? 0)! Ini 💰 \(w?.coins ?? 0) poin toko 🎉", tw: "上週第 \(w?.rank ?? 0) 名！獲得 💰 \(w?.coins ?? 0) 商店積分 🎉"))
            }
        }
        // 처음 실행이면 📜 프롤로그를 먼저 보고 환영 안내
        .alert(t("🎉 가입을 환영해요!"), isPresented: Binding(get: { online.welcome != nil && !story.showPrologue }, set: { if !$0 { online.welcome = nil } })) {
            Button(t("시작하기")) { online.welcome = nil }
        } message: {
            Text(welcomeText)
        }
    }

    /// ⚙️ 설정 팝업: 규칙 · 이야기 · 튜토리얼 · 닉네임 · 로그아웃 · 계정 삭제 · 광고 개인정보
    private var settingsSheet: some View {
        sheetFrame(title: "⚙️ " + LobbyText.settings, onClose: { showSettings = false }) {
            // 좁은 화면·긴 언어에서는 세로로
            ViewThatFits(in: .horizontal) {
                HStack(spacing: 14) { settingsLinks }
                VStack(spacing: 10) { settingsLinks }
            }
            if let p = online.profile {
                HStack {
                    Button(t("✏️ 닉네임 바꾸기")) { newName = p.name; renaming = true }
                        .font(.system(size: 14)).foregroundColor(UiColor.accent)
                    Spacer()
                    Button(t("로그아웃")) { showSettings = false; online.signOut() }.font(.system(size: 14)).foregroundColor(UiColor.text.opacity(0.6))
                }
                .padding(.top, 8)
                HStack {
                    Spacer()
                    if online.busy { ProgressView().padding(.trailing, 6) }
                    Button(t("계정 삭제")) { confirmDelete = true }
                        .font(.system(size: 12)).foregroundColor(UiColor.danger.opacity(0.7))
                        .disabled(online.busy)
                }
            }
            if ads.privacyOptionsRequired {
                Button(t("🔒 광고 개인정보 설정")) {
                    // 광고 동의 창은 팝업이 닫힌 뒤에 띄움 (팝업 위에는 안 뜸)
                    showSettings = false
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) { ads.showPrivacyOptions() }
                }
                .font(.system(size: 13)).foregroundColor(UiColor.text.opacity(0.7))
            }
        }
        .sheet(isPresented: $showRules) {
            RulesSheet(onTutorial: { showRules = false; showSettings = false; onTutorial() }) { showRules = false }
        }
        .alert(t("닉네임"), isPresented: $renaming) {
            TextField(t("최대 12자"), text: $newName)
            Button(t("취소"), role: .cancel) {}
            if canRename {
                Button(t("저장")) { online.rename(newName) }
            } else {
                Button(tr("🛒 상점 가기", "🛒 Go to shop", zh: "🛒 去商店", hi: "🛒 दुकान पर जाएँ", es: "🛒 Ir a la tienda", fr: "🛒 Aller à la boutique", ar: "🛒 اذهب إلى المتجر", de: "🛒 Zum Shop",
                          pt: "🛒 Ir à loja", ru: "🛒 В магазин", ja: "🛒 ショップへ", th: "🛒 ไปร้านค้า", vi: "🛒 Tới cửa hàng", id: "🛒 Ke toko", tw: "🛒 去商店")) { showSettings = false; onShop() }
            }
        } message: {
            Text(renameNote)
        }
        .alert(t("정말 계정을 삭제할까요?"), isPresented: $confirmDelete) {
            Button(t("취소"), role: .cancel) {}
            Button(t("삭제"), role: .destructive) { Task { await online.deleteAccount() } }
        } message: {
            Text(deleteWarning)
        }
    }

    @ViewBuilder private var settingsLinks: some View {
        Button(t("📖 게임 규칙 보기")) { showRules = true }
            .font(.system(size: 15)).foregroundColor(UiColor.text)
        // 📜 프롤로그 다시 보기
        Button(tr("📜 이야기", "📜 Story", zh: "📜 故事", hi: "📜 कहानी", es: "📜 Historia", fr: "📜 Histoire", ar: "📜 القصة", de: "📜 Geschichte", pt: "📜 História", ru: "📜 История", ja: "📜 ストーリー", th: "📜 เรื่องราว", vi: "📜 Câu chuyện", id: "📜 Cerita", tw: "📜 故事")) { showSettings = false; StoryState.shared.showPrologue = true }
            .font(.system(size: 15)).foregroundColor(UiColor.text)
        // 🎓 튜토리얼 (보상을 아직 안 받았으면 🎁 표시)
        Button(tr("🎮 튜토리얼", "🎮 Tutorial", zh: "🎮 教程", hi: "🎮 ट्यूटोरियल", es: "🎮 Tutorial", fr: "🎮 Tutoriel", ar: "🎮 الدرس التعليمي", de: "🎮 Tutorial", pt: "🎮 Tutorial", ru: "🎮 Обучение", ja: "🎮 チュートリアル", th: "🎮 บทสอน", vi: "🎮 Hướng dẫn", id: "🎮 Tutorial", tw: "🎮 教學") + (online.profile?.tutorialDone == false ? " 🎁" : "")) { showSettings = false; onTutorial() }
            .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.accent)
    }

    private var needsTutorial: Bool {
        guard let p = online.profile, !tutorialAsked, !online.guestTutorialUsed, online.welcome == nil, !story.showPrologue, !online.landEnding else { return false }
        return !p.tutorialDone && !p.tutorialSeen
    }

    private var deleteWarning: String {
        tr("점수, 계급, 승패 기록, 부활물약, 동물 친구가 모두 사라지고 되돌릴 수 없어요.\n진행 중인 대전은 기권 처리돼요.\n\n같은 계정으로 다시 로그인하면 0점부터 새로 시작해요.",
           "Your score, rank, record, potions and animal friends will be gone for good.\nAny game in progress counts as a forfeit.\n\nSigning in again with the same account starts fresh at 0 pts.",
           zh: "分数、等级、战绩、药水和动物伙伴都会永久消失。\n进行中的对战将判为弃权。\n\n用同一账号重新登录将从 0 分重新开始。",
           hi: "आपका स्कोर, रैंक, रिकॉर्ड, पोशन और जानवर दोस्त हमेशा के लिए चले जाएँगे।\nचल रहा गेम हार माना जाएगा।\n\nउसी खाते से फिर साइन इन करने पर 0 अंक से नई शुरुआत होगी।", es: "Tu puntuación, rango, récord, pociones y amigos animales desaparecerán para siempre.\nLa partida en curso contará como abandono.\n\nSi vuelves a entrar con la misma cuenta, empezarás de nuevo con 0 pts.",
           fr: "Ton score, ton rang, ton palmarès, tes potions et tes amis animaux disparaîtront pour toujours.\nUne partie en cours compte comme un abandon.\n\nEn te reconnectant avec le même compte, tu repars à 0 pt.",
           ar: "ستختفي نقاطك ورتبتك وسجلّك وجرعاتك وأصدقاؤك الحيوانات نهائيًا.\nأي مباراة جارية تُحتسب انسحابًا.\n\nإذا سجّلت الدخول بالحساب نفسه مجددًا ستبدأ من 0 نقطة.", de: "Punkte, Rang, Bilanz, Tränke und Tierfreunde sind dann für immer weg.\nEine laufende Partie zählt als Aufgabe.\n\nMeldest du dich mit demselben Konto wieder an, startest du neu mit 0 Pkt.",
           pt: "Sua pontuação, rank, histórico, poções e amigos animais vão sumir para sempre.\nUma partida em andamento conta como desistência.\n\nSe entrar de novo com a mesma conta, você recomeça com 0 pts.",
           ru: "Счёт, ранг, статистика, зелья и друзья-зверята исчезнут навсегда.\nТекущая партия засчитается как поражение.\n\nПри новом входе с тем же аккаунтом вы начнёте заново с 0 очк.",
           ja: "スコア・ランク・戦績・復活薬・どうぶつの仲間がすべて消え、元に戻せません。\n対戦中のゲームは棄権になります。\n\n同じアカウントで再ログインすると0点からやり直しです。", th: "คะแนน ระดับ สถิติ ยา และเพื่อนสัตว์ของคุณจะหายไปถาวร\nเกมที่กำลังเล่นจะนับเป็นการยอมแพ้\n\nถ้าเข้าสู่ระบบด้วยบัญชีเดิมอีกครั้ง จะเริ่มใหม่ที่ 0 แต้ม", vi: "Điểm, hạng, thành tích, thuốc và bạn thú của bạn sẽ mất vĩnh viễn.\nTrận đang chơi sẽ tính là bỏ cuộc.\n\nĐăng nhập lại bằng cùng tài khoản sẽ bắt đầu lại từ 0 điểm.", id: "Skor, pangkat, rekor, ramuan, dan teman hewanmu akan hilang selamanya.\nLaga yang sedang berjalan dihitung menyerah.\n\nMasuk lagi dengan akun yang sama akan mulai dari 0 poin.", tw: "分數、等級、戰績、藥水和動物夥伴都會永久消失。\n進行中的對戰將判為棄權。\n\n用同一帳號重新登入將從 0 分重新開始。")
    }

    private var welcomeText: String {
        guard let w = online.welcome else { return "" }
        let s = w.score
        switch w.kind {
        case "returning":
            return t("다시 오신 걸 환영해요! 탈퇴했던 계정이라 0점부터 시작해요.")
        case "admin":
            return tr("관리자 계정으로 \(s)점이 지급됐어요. 동시 접속자 수가 로비 위에 보여요.", "Admin account: you got \(s) pts. The online player count shows at the top of the lobby.", zh: "管理员账号：已获得 \(s) 分。大厅顶部会显示在线人数。", hi: "एडमिन खाता: आपको \(s) अंक मिले। ऑनलाइन खिलाड़ियों की संख्या लॉबी में ऊपर दिखेगी।", es: "Cuenta de administrador: recibiste \(s) pts. Arriba verás cuántos jugadores hay en línea.", fr: "Compte administrateur : tu as reçu \(s) pts. Le nombre de joueurs en ligne s’affiche en haut.", ar: "حساب المسؤول: حصلت على \(s) نقطة. يظهر عدد المتصلين أعلى الردهة.", de: "Admin-Konto: Du hast \(s) Pkt erhalten. Oben in der Lobby siehst du, wie viele online sind.", pt: "Conta de administrador: você recebeu \(s) pts. O número de jogadores online aparece no topo.", ru: "Аккаунт администратора: начислено \(s) очк. Число игроков в сети видно вверху лобби.", ja: "管理者アカウントとして\(s)点が付与されました。ロビー上部に同時接続数が表示されます。", th: "บัญชีแอดมิน: ได้ \(s) แต้ม จำนวนผู้เล่นออนไลน์จะแสดงที่ด้านบนของล็อบบี้", vi: "Tài khoản quản trị: bạn được \(s) điểm. Số người online hiện ở đầu sảnh.", id: "Akun admin: kamu dapat \(s) poin. Jumlah pemain online tampil di atas lobi.", tw: "管理員帳號：已獲得 \(s) 分。大廳頂部會顯示線上人數。")
        default:
            return tr("시작 점수 \(s)점을 드렸어요. 랜덤 매칭과 AI 대전으로 계급을 올려 보세요!", "You start with \(s) pts. Climb the ranks in random matches and AI battles!",
                      zh: "你获得了 \(s) 分起始分。通过随机匹配和 AI 对战提升等级吧！", hi: "आप \(s) अंकों से शुरू करते हैं। रैंडम मैच और AI मुकाबलों से रैंक बढ़ाइए!", es: "Empiezas con \(s) pts. ¡Sube de rango en partidas aleatorias y contra la IA!",
                      fr: "Tu commences avec \(s) pts. Grimpe dans les rangs en match aléatoire et contre l’IA !",
                      ar: "تبدأ بـ \(s) نقطة. ارتقِ في الرتب عبر المباريات العشوائية ومعارك الذكاء الاصطناعي!", de: "Du startest mit \(s) Pkt. Steig in Zufallsmatches und KI-Duellen im Rang auf!",
                      pt: "Você começa com \(s) pts. Suba de rank em partidas aleatórias e contra a IA!",
                      ru: "Вы начинаете с \(s) очк. Повышайте ранг в случайных матчах и боях с ИИ!",
                      ja: "スタート時に\(s)点をプレゼント！ランダムマッチとAI対戦でランクを上げよう！", th: "คุณเริ่มด้วย \(s) แต้ม ไต่ระดับในจับคู่สุ่มและแข่ง AI!", vi: "Bạn bắt đầu với \(s) điểm. Leo hạng qua trận ngẫu nhiên và đấu AI!", id: "Kamu mulai dengan \(s) poin. Naik pangkat lewat laga acak dan laga AI!", tw: "你獲得了 \(s) 分起始分。透過隨機配對和 AI 對戰提升等級吧！")
        }
    }

    @ViewBuilder private var accountSection: some View {
        if !online.available {
            Text(tr("온라인 대전은 서버 설정(GoogleService-Info.plist)이 들어간 빌드에서 열려요. 지금은 AI 연습을 즐겨 주세요!",
                    "Online play opens in builds with the server config (GoogleService-Info.plist). Enjoy AI practice for now!", zh: "带服务器配置（GoogleService-Info.plist）的版本才能在线对战。现在先享受 AI 练习吧！", hi: "सर्वर सेटिंग (GoogleService-Info.plist) वाले बिल्ड में ऑनलाइन खेल खुलेगा। तब तक AI के साथ अभ्यास का मज़ा लें!", es: "El juego en línea se abre en versiones con la configuración del servidor (GoogleService-Info.plist). ¡Por ahora disfruta practicando con la IA!", fr: "Le jeu en ligne s’ouvre dans les versions avec la config serveur (GoogleService-Info.plist). En attendant, entraîne-toi contre l’IA !", ar: "يُفتح اللعب عبر الإنترنت في الإصدارات التي تحتوي إعدادات الخادم (GoogleService-Info.plist). استمتع بالتدريب مع الذكاء الاصطناعي الآن!", de: "Online-Spiele gibt es in Builds mit Server-Konfiguration (GoogleService-Info.plist). Bis dahin viel Spaß beim KI-Training!", pt: "O jogo online abre nas versões com a configuração do servidor (GoogleService-Info.plist). Por enquanto, divirta-se treinando com a IA!", ru: "Онлайн-игра доступна в сборках с настройками сервера (GoogleService-Info.plist). Пока тренируйтесь с ИИ!", ja: "サーバー設定（GoogleService-Info.plist）入りのビルドでオンライン対戦が開きます。今はAI練習を楽しんでください！", th: "โหมดออนไลน์จะเปิดในบิลด์ที่มีการตั้งค่าเซิร์ฟเวอร์ (GoogleService-Info.plist) ตอนนี้ฝึกกับ AI ไปก่อนนะ!", vi: "Chơi online mở ở bản build có cấu hình máy chủ (GoogleService-Info.plist). Giờ hãy luyện với AI nhé!", id: "Mode online terbuka di build dengan konfigurasi server (GoogleService-Info.plist). Main latihan AI dulu ya!", tw: "帶伺服器配置（GoogleService-Info.plist）的版本才能線上對戰。現在先享受 AI 練習吧！"))
                .font(.system(size: 14)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
        } else if let p = online.profile {
            HStack(spacing: 10) {
                VStack(alignment: .leading, spacing: 4) {
                    // 🐰 연승 토끼 장착 중이면 이름 옆에 지금 연승 리본 수 (계급 배지 줄에 넣으면 줄이 깨짐)
                    HStack(spacing: 6) {
                        Text(p.name).font(.system(size: 18, weight: .bold)).foregroundColor(UiColor.text).lineLimit(1)
                        if p.equipped == .rabbit { RibbonBadge(n: p.winStreak) }
                    }
                    // 🌈 땅을 사서 독립했으면 칭호 (누르면 엔딩 다시 보기)
                    if p.land {
                        Button { online.landEnding = true } label: { IndependentBadge() }.buttonStyle(.plain)
                    }
                    Button { showRanks = true } label: {
                        HStack(spacing: 0) {
                            RankBadge(score: p.score).padding(.trailing, 4)
                            Text(t("  계급표 ›")).font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.accent).lineLimit(1).fixedSize()
                        }
                    }
                    Text(tr("\(p.wins)승 \(p.losses)패 · 💖 \(p.potions) · 💰 \(p.coins)", "\(p.wins)W \(p.losses)L · 💖 \(p.potions) · 💰 \(p.coins)",
                            zh: "\(p.wins)胜 \(p.losses)负 · 💖 \(p.potions) · 💰 \(p.coins)", hi: "\(p.wins)जीत \(p.losses)हार · 💖 \(p.potions) · 💰 \(p.coins)", es: "\(p.wins)V \(p.losses)D · 💖 \(p.potions) · 💰 \(p.coins)", fr: "\(p.wins)V \(p.losses)D · 💖 \(p.potions) · 💰 \(p.coins)", ar: "\(p.wins) فوز \(p.losses) خسارة · 💖 \(p.potions) · 💰 \(p.coins)", de: "\(p.wins)S \(p.losses)N · 💖 \(p.potions) · 💰 \(p.coins)", pt: "\(p.wins)V \(p.losses)D · 💖 \(p.potions) · 💰 \(p.coins)", ru: "\(p.wins)П \(p.losses)Пр · 💖 \(p.potions) · 💰 \(p.coins)", ja: "\(p.wins)勝 \(p.losses)敗 · 💖 \(p.potions) · 💰 \(p.coins)", th: "ชนะ \(p.wins) แพ้ \(p.losses) · 💖 \(p.potions) · 💰 \(p.coins)", vi: "\(p.wins)T \(p.losses)B · 💖 \(p.potions) · 💰 \(p.coins)", id: "\(p.wins)M \(p.losses)K · 💖 \(p.potions) · 💰 \(p.coins)", tw: "\(p.wins)勝 \(p.losses)負 · 💖 \(p.potions) · 💰 \(p.coins)"))
                        .font(.system(size: 13)).foregroundColor(UiColor.text.opacity(0.7))
                        .lineLimit(1).minimumScaleFactor(0.7)
                    // 🐈‍⬛ 아홉목숨냥을 쓰는 중이면 이번 달 남은 목숨
                    if p.equipped == .nineCat {
                        Text(NewCatText.nineLobby(OnlineService.livesLeft(p), Shop.nineLives))
                            .font(.system(size: 12, weight: .bold)).foregroundColor(Color(hex: 0xE8673A))
                            .lineLimit(1).minimumScaleFactor(0.7)
                    }
                    // ⏱ 적용 중인 시계 햄스터 (누르면 캐릭터 창에서 바꾸기)
                    if let c = p.clock {
                        Button { showCharacters = true } label: {
                            Text(ClockText.lobbyBadge(c.label, p.animalCount(c)))
                                .font(.system(size: 12, weight: .bold)).foregroundColor(Color(hex: 0xC77700))
                                .lineLimit(1).minimumScaleFactor(0.7)
                                .padding(.horizontal, 8).padding(.vertical, 2)
                                .background(RoundedRectangle(cornerRadius: 10).fill(Color(hex: 0xFFF3C4)))
                        }
                        .buttonStyle(.plain)
                    }
                }
                Spacer(minLength: 4)
                VStack(alignment: .trailing) {
                    // 점수가 커져도(예: 293,747) 줄바꿈 없이 한 줄 — 좁으면 글자를 줄여서 맞춤
                    Text("\(p.score)").font(.system(size: 26, weight: .black)).foregroundColor(UiColor.primaryDark)
                        .lineLimit(1).minimumScaleFactor(0.5)
                    Text(t("점")).font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.7))
                }
            }
            if let e = online.error {
                Text(e).font(.system(size: 12)).foregroundColor(UiColor.danger).multilineTextAlignment(.center)
            }
        } else if online.loading {
            HStack(spacing: 10) {
                ProgressView()
                Text(t("서버에 접속하는 중…")).foregroundColor(UiColor.text)
            }
        } else {
            VStack(spacing: 8) {
                // 🎓 로그인 전에 튜토리얼을 끝냈으면 받을 보상 안내
                if online.guestTutorial == .done {
                    Text(GuestText.waiting)
                        .font(.system(size: 14, weight: .black)).foregroundColor(Color(hex: 0xC88A00)).multilineTextAlignment(.center)
                        .fixedSize(horizontal: false, vertical: true)
                }
                Text(tr("로그인하면\n점수와 전적이 계정에 저장돼요", "Sign in to save\nyour score and record",
                        zh: "登录后，\n分数和战绩会保存到账号", hi: "अपना स्कोर और रिकॉर्ड\nसहेजने के लिए साइन इन करें", es: "Inicia sesión para guardar\ntu puntuación y récord",
                        fr: "Connecte-toi pour sauvegarder\nton score et ton palmarès", ar: "سجّل الدخول لحفظ\nنقاطك وسجلّك", de: "Melde dich an, um\nPunkte und Bilanz zu speichern",
                        pt: "Entre para salvar\nsua pontuação e histórico", ru: "Войдите, чтобы сохранить\nсчёт и статистику",
                        ja: "ログインすると\nスコアと戦績が保存されます", th: "เข้าสู่ระบบเพื่อบันทึก\nคะแนนและสถิติ", vi: "Đăng nhập để lưu\nđiểm và thành tích", id: "Masuk untuk menyimpan\nskor dan rekormu", tw: "登入後，\n分數和戰績會儲存到帳號"))
                    .foregroundColor(UiColor.text).multilineTextAlignment(.center)
                    // 작은 화면(SE)에서도 "로그인하면…"으로 잘리지 않게 두 줄 다 보여 줌
                    .fixedSize(horizontal: false, vertical: true)
                Text(tr("상대에게는 계정 이름 대신 닉네임만 보여요", "Opponents only see your nickname, not your account name",
                        zh: "对手只能看到你的昵称，看不到账号名", hi: "विरोधी सिर्फ़ आपका निकनेम देखते हैं, खाते का नाम नहीं", es: "Los rivales solo ven tu apodo, no el nombre de tu cuenta",
                        fr: "Les adversaires ne voient que ton pseudo, pas le nom de ton compte", ar: "يرى الخصوم اسمك المستعار فقط، لا اسم حسابك", de: "Gegner sehen nur deinen Spitznamen, nicht deinen Kontonamen",
                        pt: "Os rivais só veem seu apelido, não o nome da conta", ru: "Соперники видят только ваш ник, а не имя аккаунта",
                        ja: "相手にはアカウント名ではなくニックネームだけが表示されます", th: "คู่แข่งจะเห็นแค่ชื่อเล่น ไม่เห็นชื่อบัญชี", vi: "Đối thủ chỉ thấy biệt danh, không thấy tên tài khoản", id: "Lawan hanya melihat nama panggilan, bukan nama akun", tw: "對手只能看到你的暱稱，看不到帳號名"))
                    .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6)).multilineTextAlignment(.center)
                SignInWithAppleButton(.continue) { req in
                    online.prepareAppleRequest(req)
                } onCompletion: { result in
                    Task { await online.finishAppleSignIn(result) }
                }
                .signInWithAppleButtonStyle(.black)
                // 버튼 문구를 게임 언어에 맞춤 (안 되면 기기 언어)
                .environment(\.locale, Locale(identifier: lang.code.rawValue))
                .frame(height: 52)
                .clipShape(Capsule())
                Button { Task { await online.signInWithGoogle() } } label: {
                    HStack(spacing: 10) {
                        Text("G").font(.system(size: 20, weight: .black)).foregroundColor(Color(hex: 0x4285F4))
                        Text(t("Google로 시작하기")).font(.system(size: 16, weight: .bold)).foregroundColor(UiColor.text)
                    }
                    .frame(maxWidth: .infinity, minHeight: 52)
                    .background(Capsule().fill(.white))
                    .overlay(Capsule().stroke(Color(hex: 0xDADCE0)))
                }
                Text(GuestText.noLogin)
                    .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.75)).multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
                if let e = online.error {
                    Text(e).font(.system(size: 12)).foregroundColor(UiColor.danger).multilineTextAlignment(.center)
                }
            }
        }
    }

}

struct TitleBanner: View {
    var body: some View {
        FxTimeline { tl in
            let hop = (sin(tl.date.timeIntervalSinceReferenceDate * 2 * .pi / 1.4) + 1) / 2
            HStack(alignment: .bottom, spacing: 6) {
                Critter(side: .cat).frame(width: 64, height: 64).offset(y: -hop * 10)
                VStack(spacing: 0) {
                    Text("Bubble").font(.system(size: 44, weight: .black)).foregroundColor(UiColor.primaryDark)
                    // 부제목이 긴 언어는 잘리지 않고 두 줄로
                    Text(t("냥냥 vs 햄햄 방울 대전")).font(.system(size: 14)).foregroundColor(UiColor.text)
                        .multilineTextAlignment(.center).fixedSize(horizontal: false, vertical: true)
                }
                Critter(side: .hamster).frame(width: 64, height: 64).offset(y: -(1 - hop) * 10)
            }
        }
    }
}

/// 로비 오른쪽 위 상점 버튼 (둥실둥실)
struct ShopButton: View {
    let action: () -> Void
    var body: some View {
        FxTimeline { tl in
            let bob = sin(tl.date.timeIntervalSinceReferenceDate * 2 * .pi / 1.6) * 3
            Button(action: action) {
                Text(t("🛒 상점")).font(.system(size: 16, weight: .black)).foregroundColor(UiColor.text)
                    .padding(.horizontal, 14).padding(.vertical, 8)
                    .background(Capsule().fill(UiColor.gold))
            }
            .offset(y: bob)
        }
    }
}
