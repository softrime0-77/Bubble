import BubbleCore
import SwiftUI

/// 상점: 💰 포인트 충전(App Store), 💖 부활물약, ×3 부스터, 동물 친구들 (안드로이드 ShopScreen과 같은 구성)
struct ShopView: View {
    @ObservedObject var online = OnlineService.shared
    @ObservedObject var store = PointStore.shared
    @ObservedObject var ads = Ads.shared
    let onClose: () -> Void

    @State private var twinPicker = false
    /// 🗂 탭: 0 💰 포인트 충전 · 1 🧪 아이템(소모품) · 2 ✨ 스킨 (상점에 들어오면 스킨부터, 안드로이드와 같음)
    @State private var tab = 2
    /// ✨ 스킨 칸을 누르면 뜨는 자세한 설명 창 (안드로이드와 같음)
    @State private var detail: Animal? = nil
    @State private var confirm: (item: String, label: String, price: Int, qty: Int)? = nil

    var body: some View {
        ScrollViewReader { proxy in
        ScrollView {
            VStack(spacing: 12) {
                HStack {
                    Button(t("← 로비"), action: onClose).foregroundColor(UiColor.text)
                    Spacer()
                    if let p = online.profile {
                        // 좁은 화면 · 긴 언어: 글이 먼저 줄어들고 숫자는 그대로
                        // 상점에서도 내 점수(계급·랭킹 점수)를 보여 줌: 상점 포인트가 모자라면 여기서 빠짐
                        Text(tr("내 점수 ", "My score ", zh: "我的分数 ", hi: "मेरा स्कोर ", es: "Mi puntuación ", fr: "Mon score ", ar: "نقاطي ", de: "Mein Punktestand ", pt: "Minha pontuação ", ru: "Мои очки ", ja: "マイスコア ", th: "คะแนนของฉัน ", vi: "Điểm của tôi ", id: "Skorku ", tw: "我的分數 ")).font(.system(size: 14)).foregroundColor(UiColor.text).lineLimit(1)
                        Text(pts(p.score)).font(.system(size: 18, weight: .black)).foregroundColor(UiColor.primaryDark).fixedSize()
                        Text("  💰 \(p.coins)").font(.system(size: 18, weight: .black)).foregroundColor(Color(hex: 0xC88A00)).fixedSize()
                    }
                }
                .id("shopTop")
                Text(t("🛒 상점")).font(.system(size: 34, weight: .black)).foregroundColor(UiColor.primaryDark)
                Text(tr("💰 상점 포인트를 먼저 쓰고, 모자라면 랭킹 점수에서 빠져요", "💰 Shop points are spent first, then your rank score", zh: "先使用 💰 商店积分，不够时从排行榜分数中扣除", hi: "पहले 💰 शॉप पॉइंट खर्च होंगे, फिर रैंक स्कोर से कटेगा", es: "Primero se gastan los 💰 puntos de tienda y luego tu puntuación de rango", fr: "Les 💰 points boutique sont utilisés d’abord, puis ton score de rang", ar: "تُستخدم 💰 نقاط المتجر أولًا ثم تُخصم من نقاط رتبتك", de: "Zuerst werden 💰 Shop-Punkte verwendet, dann deine Rangpunkte", pt: "Primeiro são usados os 💰 pontos da loja, depois sua pontuação de ranking", ru: "Сначала тратятся 💰 очки магазина, потом рейтинговые очки", ja: "💰 ショップポイントから先に使い、足りない分はランキングスコアから引かれます", th: "💰 ใช้แต้มร้านค้าก่อน แล้วค่อยหักจากคะแนนแรงก์", vi: "💰 Dùng điểm cửa hàng trước, rồi trừ vào điểm hạng", id: "💰 Poin toko dipakai dulu, lalu dipotong dari skor peringkat", tw: "先使用 💰 商店積分，不夠時從排行榜分數中扣除"))
                    .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.7)).multilineTextAlignment(.center)
                if let i = online.info {
                    Text(i).font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.accent).multilineTextAlignment(.center)
                }
                if let e = online.error {
                    Text(e).font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.danger).multilineTextAlignment(.center)
                }
                if let p = online.profile {
                    // 🎓 튜토리얼에서 들어왔으면 캐릭터 안내
                    if online.shopTour { ShopTourCard { online.shopTour = false } }
                    shopTabs
                    if tab == 0 {
                        pointsCard
                    }
                    if tab == 1 {
                        itemsTab(p)
                    }
                    if tab == 2 {
                        skinsTab(p)
                    }
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
        }
        // 탭을 바꾸면 맨 위부터
        .onChange(of: tab) { _ in proxy.scrollTo("shopTop", anchor: .top) }
        }
        .overlay {
            if let d = detail, let p = online.profile { skinDetail(d, p) }
        }
        .pauseFxWhileScrolling()
        .onAppear {
            online.error = nil
            Task { await store.loadProducts() }
        }
        .sheet(isPresented: $twinPicker) {
            if let p = online.profile {
                TwinPickSheet(profile: p, onSave: { pick in
                    Task { await online.setTwinPick(pick) }
                    twinPicker = false
                }, onClose: { twinPicker = false })
            }
        }
        .alert(confirm.map { tf("{0} 살까요?", $0.label) } ?? "", isPresented: Binding(get: { confirm != nil }, set: { if !$0 { confirm = nil } })) {
            Button(t("취소"), role: .cancel) { confirm = nil }
            Button(t("살게요")) {
                if let c = confirm {
                    if c.item == "LAND" { Task { await online.buyLand() } } else { Task { await online.buy(c.item, label: c.label, qty: c.qty) } }
                }
                confirm = nil
            }
        } message: {
            Text(confirmText)
        }
    }


    // ======================= 🗂 탭 (안드로이드 ShopTabs와 같음) =======================

    private var shopTabs: some View {
        let labels = [
            tr("💰 포인트", "💰 Points", zh: "💰 积分", hi: "💰 पॉइंट", es: "💰 Puntos", fr: "💰 Points", ar: "💰 النقاط", de: "💰 Punkte", pt: "💰 Pontos", ru: "💰 Очки", ja: "💰 ポイント", th: "💰 แต้ม", vi: "💰 Điểm", id: "💰 Poin", tw: "💰 積分"),
            tr("🧪 아이템", "🧪 Items", zh: "🧪 道具", hi: "🧪 आइटम", es: "🧪 Objetos", fr: "🧪 Objets", ar: "🧪 العناصر", de: "🧪 Items", pt: "🧪 Itens", ru: "🧪 Предметы", ja: "🧪 アイテム", th: "🧪 ไอเทม", vi: "🧪 Vật phẩm", id: "🧪 Item", tw: "🧪 道具"),
            tr("✨ 스킨", "✨ Skins", zh: "✨ 皮肤", hi: "✨ स्किन", es: "✨ Aspectos", fr: "✨ Skins", ar: "✨ المظاهر", de: "✨ Skins", pt: "✨ Skins", ru: "✨ Скины", ja: "✨ スキン", th: "✨ สกิน", vi: "✨ Trang phục", id: "✨ Skin", tw: "✨ 造型"),
        ]
        return HStack(spacing: 4) {
            ForEach(0..<labels.count, id: \.self) { i in
                let on = i == tab
                Button { tab = i } label: {
                    Text(labels[i])
                        .font(.system(size: 14, weight: .black))
                        .foregroundColor(on ? .white : UiColor.text)
                        .multilineTextAlignment(.center)
                        .lineLimit(2)
                        .minimumScaleFactor(0.8)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 9)
                        .padding(.horizontal, 4)
                        .background(Capsule().fill(on ? UiColor.primary : Color.clear))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(4)
        .background(Capsule().fill(Color.white.opacity(0.7)))
    }

    /// 🧪 아이템 탭: 부활물약 · 뽁뽁이 · 닉네임 변경권 · 부스터 · 시간 동물 · 땅
    private func itemsTab(_ p: Profile) -> some View {
        VStack(spacing: 12) {
            itemUsageCard
            shopCard(title: t("💖 부활물약"),
                     desc: tf("내 차례에 터진(0마리) 방울 하나를 1마리로 살려요.\n한 판에 최대 {0}번 (랜덤 매칭 1번) · 쓸 때마다 1개 소모 · 온라인 대전 전용", Shop.maxRevivesPerGame),
                     price: Shop.potionPrice, owned: tf("보유 {0}개", p.potions), art: AnyView(PotionArt().frame(width: 84, height: 84))) {
                VStack(alignment: .leading, spacing: 6) {
                    // 묶음 할인: 1 · 3 · 5 · 10개
                    bundleButtons("POTION", t("부활물약"), p)
                    potionAdButton(p)
                }
            }
            // 🫧 뽁뽁이: 장착해 두면 모든 대전에 1개, 막았을 때만 소모
            shopCard(title: WrapText.title, desc: WrapText.desc,
                     price: Shop.wrapPrice, owned: WrapText.owned(p.wraps) + (p.wrapOn && p.wraps > 0 ? WrapText.equippedTag : ""),
                     art: AnyView(Text("🫧").font(.system(size: 54)))) {
                VStack(alignment: .leading, spacing: 6) {
                    bundleButtons("WRAP", WrapText.name, p)
                    if p.wraps > 0 {
                        outlineButton(p.wrapOn ? WrapText.unequip : WrapText.equip) { Task { await online.setWrap(!p.wrapOn) } }
                    }
                }
            }
            // ✏️ 닉네임 변경권
            shopCard(title: tr("✏️ 닉네임 변경권", "✏️ Rename Ticket", zh: "✏️ 改名券", hi: "✏️ निकनेम टिकट", es: "✏️ Cupón de cambio de apodo", fr: "✏️ Ticket de pseudo",
                               ar: "✏️ تذكرة تغيير الاسم", de: "✏️ Namensticket", pt: "✏️ Cupom de troca de apelido", ru: "✏️ Талон смены ника", ja: "✏️ ニックネーム変更券", th: "✏️ ตั๋วเปลี่ยนชื่อ", vi: "✏️ Vé đổi tên", id: "✏️ Tiket Ganti Nama", tw: "✏️ 改名券"),
                     desc: tr("닉네임을 한 번 바꿀 수 있어요. 첫 변경은 무료!", "Change your nickname once. Your first change is free!",
                              zh: "可以修改一次昵称。第一次免费！", hi: "अपना निकनेम एक बार बदलें। पहली बार मुफ़्त!", es: "Cambia tu apodo una vez. ¡El primer cambio es gratis!", fr: "Change ton pseudo une fois. Le premier est gratuit !",
                              ar: "غيّر اسمك المستعار مرة واحدة. التغيير الأول مجاني!", de: "Ändere deinen Namen einmal. Die erste Änderung ist gratis!", pt: "Troque seu apelido uma vez. A primeira é grátis!",
                              ru: "Смените ник один раз. Первая смена бесплатно!", ja: "ニックネームを1回変更できます。最初の変更は無料！", th: "เปลี่ยนชื่อเล่นได้ 1 ครั้ง ครั้งแรกฟรี!", vi: "Đổi biệt danh 1 lần. Lần đầu miễn phí!", id: "Ganti nama panggilan sekali. Ganti pertama gratis!", tw: "可以修改一次暱稱。第一次免費！")
                        + (p.freeRenameUsed ? "" : "\n" + tr("🎁 아직 무료 변경이 남아 있어요", "🎁 You still have a free change", zh: "🎁 你还有一次免费修改",
                                                             hi: "🎁 आपके पास अभी एक मुफ़्त बदलाव बाकी है", es: "🎁 Aún tienes un cambio gratis", fr: "🎁 Il te reste un changement gratuit", ar: "🎁 لا يزال لديك تغيير مجاني", de: "🎁 Du hast noch eine Gratis-Änderung",
                                                             pt: "🎁 Você ainda tem uma troca grátis", ru: "🎁 У вас ещё есть бесплатная смена", ja: "🎁 無料変更がまだ残っています", th: "🎁 คุณยังเปลี่ยนฟรีได้", vi: "🎁 Bạn vẫn còn 1 lần đổi miễn phí", id: "🎁 Kamu masih punya ganti gratis", tw: "🎁 你還有一次免費修改")),
                     price: Shop.renamePrice,
                     owned: p.renameTickets > 0 ? tr("보유 \(p.renameTickets)장", "Owned: \(p.renameTickets)", zh: "拥有 \(p.renameTickets) 张", hi: "पास में: \(p.renameTickets)", es: "Tienes: \(p.renameTickets)",
                                                    fr: "Possédés : \(p.renameTickets)", ar: "لديك: \(p.renameTickets)", de: "Im Besitz: \(p.renameTickets)", pt: "Você tem: \(p.renameTickets)", ru: "Есть: \(p.renameTickets)", ja: "所持 \(p.renameTickets)枚", th: "มี \(p.renameTickets)", vi: "Có: \(p.renameTickets)", id: "Punya: \(p.renameTickets)", tw: "擁有 \(p.renameTickets) 張") : nil,
                     art: AnyView(Text("✏️").font(.system(size: 54)))) {
                buyButton("RENAME", tr("닉네임 변경권", "Rename Ticket", zh: "改名券", hi: "निकनेम टिकट", es: "Cupón de cambio", fr: "Ticket de pseudo", ar: "تذكرة تغيير الاسم", de: "Namensticket",
                                      pt: "Cupom de troca", ru: "Талон смены ника", ja: "変更券", th: "ตั๋วเปลี่ยนชื่อ", vi: "Vé đổi tên", id: "Tiket Ganti Nama", tw: "改名券"), Shop.renamePrice, p)
            }
            shopCard(title: t("×3 점수 부스터"),
                     desc: t("켜두면 랜덤 매칭에서 이길 때 얻는 점수가 3배! 이긴 판에만 1개를 쓰고, 지면 그대로 남아요 (AI 대전에는 쓰지 않아요)"),
                     price: Shop.boostPrice,
                     owned: p.boosts > 0 ? tf("보유 {0}개", p.boosts) + (p.boostOn ? t("  ·  🔥 사용 중") : "") : nil,
                     art: AnyView(BoostArt())) {
                // 묶음 할인: 1 · 3 · 5 · 10개, 켜기/끄기는 아랫줄
                VStack(alignment: .leading, spacing: 6) { boostButtons(p) }
            }
            Text(ClockText.shopTitle).font(.system(size: 17, weight: .black)).foregroundColor(UiColor.text)
                .frame(maxWidth: .infinity, alignment: .leading).padding(.top, 8)
            Text(ClockText.shopNote).font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.7))
                .frame(maxWidth: .infinity, alignment: .leading)
            ForEach(Animal.allCases.filter { $0.consumable }, id: \.self) { a in
                let count = p.animalCount(a)
                let on = p.clock == a && count > 0
                shopCard(title: a.label,
                         desc: tf("⏱ 상대 턴 시간 {0}초 → {1}초", Shop.defaultTurnSec, a.opponentTurnSec) + (a == .sheep ? tr(" · 이기면 구름 둥실", " · win: floating clouds", zh: " · 获胜：云朵飘飘", hi: " · जीत: तैरते बादल", es: " · al ganar: nubes flotantes", fr: " · victoire : nuages flottants", ar: " · الفوز: سحب طافية", de: " · Sieg: schwebende Wolken", pt: " · vitória: nuvens flutuantes", ru: " · победа: плывущие облака", ja: " · 勝つと雲がふわふわ", th: " · ชนะ: เมฆลอยฟ่อง", vi: " · thắng: mây bồng bềnh", id: " · menang: awan melayang", tw: " · 獲勝：雲朵飄飄") : a == .dog ? tr(" · 이기면 발자국 콩콩", " · win: paw prints", zh: " · 获胜：小脚印", hi: " · जीत: पंजों के निशान", es: " · al ganar: huellas", fr: " · victoire : empreintes de pattes", ar: " · الفوز: آثار أقدام", de: " · Sieg: Pfotenabdrücke", pt: " · vitória: pegadas", ru: " · победа: следы лапок", ja: " · 勝つと足あとがぽんぽん", th: " · ชนะ: รอยเท้าป๊อกแป๊ก", vi: " · thắng: dấu chân lon ton", id: " · menang: jejak kaki", tw: " · 獲勝：小腳印") : tr(" · 이기면 잎사귀 회오리", " · win: leaf whirl", zh: " · 获胜：树叶旋风", hi: " · जीत: पत्तियों का भँवर", es: " · al ganar: remolino de hojas", fr: " · victoire : tourbillon de feuilles", ar: " · الفوز: دوّامة أوراق", de: " · Sieg: Blätterwirbel", pt: " · vitória: redemoinho de folhas", ru: " · победа: вихрь листьев", ja: " · 勝つと葉っぱがくるくる", th: " · ชนะ: ลมหมุนใบไม้", vi: " · thắng: lốc lá xoáy", id: " · menang: pusaran daun", tw: " · 獲勝：樹葉旋風")),
                         price: a.price,
                         owned: count > 0 ? (on ? ClockText.ownedApplied(count) : tf("보유 {0}개", count)) : nil,
                         art: AnyView(Critter(side: .cat, skin: a, happy: on).frame(width: 84, height: 84))) {
                    // 묶음 할인: 1 · 3개
                    bundleButtons(a.rawValue, a.label, p)
                    HStack(spacing: 6) {
                        if on {
                            outlineButton(ClockText.unapply) { Task { await online.applyClock(nil) } }
                        } else if count > 0 {
                            Button { Task { await online.applyClock(a) } } label: {
                                Text(ClockText.apply).font(.system(size: 14, weight: .bold)).foregroundColor(.white)
                                    .padding(.horizontal, 12).padding(.vertical, 8)
                                    .background(Capsule().fill(UiColor.accent))
                            }
                            .disabled(online.busy)
                        }
                    }
                }
            }
            landCard(p)
        }
    }

    /// ✨ 스킨 탭: 캐릭터 칸 (3줄 격자) — 누르면 자세한 설명과 사기·장착 버튼 (안드로이드와 같음)
    private func skinsTab(_ p: Profile) -> some View {
        VStack(spacing: 12) {
            skinsSection(p)
        }
    }

    /// 🐹 무료 햄스터 카드 (자세히 보기 창 안)
    @ViewBuilder
    private func freeHamsterCard(_ p: Profile) -> some View {
        // 무료 햄스터: 사지 않고 바로 장착 (모습만 바뀌고 효과 없음)
        let hamOn = p.equipped == .hamster
        shopCard(title: tr("🐹 햄스터", "🐹 Hamster", zh: "🐹 仓鼠", hi: "🐹 हैम्स्टर", es: "🐹 Hámster", fr: "🐹 Hamster", ar: "🐹 هامستر", de: "🐹 Hamster", pt: "🐹 Hamster", ru: "🐹 Хомяк", ja: "🐹 ハムスター", th: "🐹 แฮมสเตอร์", vi: "🐹 Hamster", id: "🐹 Hamster", tw: "🐹 倉鼠"),
                 desc: tr("🎁 무료! 내 캐릭터를 햄스터로 바꿔요.\n효과는 없고 몇 판을 해도 줄지 않아요 (모든 대전에서 모습만)",
                          "🎁 Free! Turn your character into a hamster.\nNo effect and never used up (look only, in every battle)",
                          zh: "🎁 免费！把你的角色换成仓鼠。\n没有效果，也不会消耗（所有对战中仅外观）",
                          hi: "🎁 मुफ़्त! अपने किरदार को हैम्स्टर बनाएँ।\nकोई असर नहीं, कभी खत्म नहीं होता (हर मुकाबले में सिर्फ़ रूप)", es: "🎁 ¡Gratis! Convierte tu personaje en hámster.\nSin efecto y nunca se gasta (solo aspecto, en todas las batallas)",
                          fr: "🎁 Gratuit ! Transforme ton perso en hamster.\nAucun effet, jamais consommé (look seulement, dans tous les combats)",
                          ar: "🎁 مجانًا! حوّل شخصيتك إلى هامستر.\nبلا تأثير ولا يُستهلك أبدًا (الشكل فقط في كل المعارك)", de: "🎁 Gratis! Mach deine Figur zum Hamster.\nKein Effekt, wird nie verbraucht (nur Look, in jedem Duell)",
                          pt: "🎁 Grátis! Transforme seu personagem em hamster.\nSem efeito e nunca acaba (só visual, em todas as batalhas)",
                          ru: "🎁 Бесплатно! Превратите персонажа в хомяка.\nБез эффекта и не тратится (только вид, в любом бою)",
                          ja: "🎁 無料！自分のキャラをハムスターに。\n効果なし・減りません（どの対戦でも見た目だけ）", th: "🎁 ฟรี! เปลี่ยนตัวละครเป็นแฮมสเตอร์\nไม่มีผลและไม่หมด (แค่หน้าตา ทุกการแข่ง)", vi: "🎁 Miễn phí! Biến nhân vật thành hamster.\nKhông có hiệu ứng, không bao giờ hết (chỉ ngoại hình, mọi trận)", id: "🎁 Gratis! Ubah karaktermu jadi hamster.\nTanpa efek dan tak pernah habis (tampilan saja, di semua laga)", tw: "🎁 免費！把你的角色換成倉鼠。\n沒有效果，也不會消耗（所有對戰中僅外觀）"),
                 price: nil,
                 owned: hamOn ? tr("✅ 장착 중", "✅ Equipped", zh: "✅ 已装备", hi: "✅ लगाया हुआ", es: "✅ Equipado", fr: "✅ Équipé", ar: "✅ مُجهَّز", de: "✅ Ausgerüstet", pt: "✅ Equipado", ru: "✅ Надето", ja: "✅ 装備中", th: "✅ ใส่อยู่", vi: "✅ Đang dùng", id: "✅ Dipakai", tw: "✅ 已裝備") : nil,
                 art: AnyView(Critter(side: .hamster, skin: .hamster, happy: hamOn).frame(width: 84, height: 84))) {
            if hamOn {
                outlineButton(t("장착 해제")) { Task { await online.equip(nil) } }
            } else {
                Button { Task { await online.equip(.hamster) } } label: {
                    Text(tr("무료로 장착", "Equip for free", zh: "免费装备", hi: "मुफ़्त में लगाएँ", es: "Equipar gratis", fr: "Équiper gratuitement", ar: "تجهيز مجانًا", de: "Gratis ausrüsten", pt: "Equipar grátis", ru: "Надеть бесплатно", ja: "無料で装備", th: "ใส่ฟรี", vi: "Trang bị miễn phí", id: "Pakai gratis", tw: "免費裝備"))
                        .font(.system(size: 14, weight: .bold)).foregroundColor(.white)
                        .padding(.horizontal, 12).padding(.vertical, 8)
                        .background(Capsule().fill(UiColor.accent))
                }
                .disabled(online.busy)
            }
        }
    }

    // ======================= ✨ 스킨 칸 · 자세히 보기 =======================

    /// 스킨 칸: 캐릭터 그림 + 이름 + 가격/상태
    private func skinTile(_ a: Animal, _ p: Profile, now: Date) -> some View {
        let on = p.equipped == a
        let have = a == .hamster || p.skins.contains(a) || (a.rankOnly && p.score >= a.rankMin)
        // ⏳ 지금 파는 기간 한정 캐릭터는 주황 테두리 + 노란 바탕 + "기간 한정" 띠로 눈에 띄게
        let hot = a.limited && a.onSale(now)
        let status: String
        let color: Color
        if on {
            status = tr("✅ 장착 중", "✅ Equipped", zh: "✅ 已装备", hi: "✅ लगाया हुआ", es: "✅ Equipado", fr: "✅ Équipé", ar: "✅ مُجهَّز", de: "✅ Ausgerüstet", pt: "✅ Equipado", ru: "✅ Надето", ja: "✅ 装備中", th: "✅ ใส่อยู่", vi: "✅ Đang dùng", id: "✅ Dipakai", tw: "✅ 已裝備")
            color = UiColor.primaryDark
        } else if a == .hamster {
            status = tr("무료", "Free", zh: "免费", hi: "मुफ़्त", es: "Gratis", fr: "Gratuit", ar: "مجاني", de: "Gratis", pt: "Grátis", ru: "Бесплатно", ja: "無料", th: "ฟรี", vi: "Miễn phí", id: "Gratis", tw: "免費")
            color = Color(hex: 0x2E9E5B)
        } else if have {
            status = tr("💎 보유", "💎 Owned", zh: "💎 已拥有", hi: "💎 आपका", es: "💎 Tuyo", fr: "💎 Possédé", ar: "💎 تملكه", de: "💎 Im Besitz", pt: "💎 Seu", ru: "💎 Есть", ja: "💎 所持", th: "💎 มีแล้ว", vi: "💎 Đã có", id: "💎 Dimiliki", tw: "💎 已擁有")
            color = UiColor.accent
        } else if a.rankOnly {
            status = "🔒 \(a.rankMin)"
            color = UiColor.text.opacity(0.6)
        } else if !a.onSale(now) {
            status = "⏳ —"
            color = UiColor.text.opacity(0.6)
        } else {
            status = "💰 \(a.price)"
            color = Color(hex: 0xC88A00)
        }
        return Button { detail = a } label: {
            VStack(spacing: 2) {
                ZStack(alignment: .topTrailing) {
                    Critter(side: a.looksLikeCat ? .cat : .hamster, skin: a, happy: on,
                            ribbons: a == .rabbit ? (p.skins.contains(a) ? min(p.winStreak, Shop.rabbitMaxRibbons) : 3) : 0)
                        .frame(width: 78, height: 78)
                        .opacity(a.rankOnly && !have ? 0.55 : 1)
                        // 칸 높이가 다른 칸과 같도록 그림 아래쪽에 겹쳐 띠를 올린다
                        .overlay(alignment: .bottom) {
                            if hot {
                                Text(LimitedText.badge)
                                    .font(.system(size: 11, weight: .black)).foregroundColor(.white)
                                    .lineLimit(1).minimumScaleFactor(0.6)
                                    .padding(.horizontal, 8).padding(.vertical, 2)
                                    .background(Capsule().fill(Color(hex: 0xFF7A1A)))
                                    .fixedSize()
                            }
                        }
                    if a.limited && !hot {
                        Text("⏳").font(.system(size: 13)).padding(3).background(Circle().fill(Color(hex: 0xFFF3C4)))
                    }
                }
                Text(a.label)
                    .font(.system(size: 12, weight: .black)).foregroundColor(UiColor.text)
                    .multilineTextAlignment(.center).lineLimit(2)
                    .frame(minHeight: 30)
                Text(status)
                    .font(.system(size: 12, weight: .bold)).foregroundColor(color).lineLimit(1)
            }
            .padding(.vertical, 8).padding(.horizontal, 4)
            .frame(maxWidth: .infinity)
            .background(RoundedRectangle(cornerRadius: 20).fill(on ? Color(hex: 0xFFF0F7) : hot ? Color(hex: 0xFFF8DC) : Color.white))
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(on ? UiColor.primary : hot ? Color(hex: 0xFF9F43) : Color.clear, lineWidth: 2))
            .shadow(color: .black.opacity(on || hot ? 0.12 : 0.06), radius: on || hot ? 4 : 2, y: 1)
        }
        .buttonStyle(.plain)
    }

    /// 칸을 누르면 뜨는 자세히 보기 창: 설명 + 사기·장착 버튼 (원래 카드 그대로)
    private func skinDetail(_ a: Animal, _ p: Profile) -> some View {
        ZStack {
            Color.black.opacity(0.35).ignoresSafeArea().onTapGesture { detail = nil }
            VStack(spacing: 8) {
                HStack {
                    Text(a.label).font(.system(size: 20, weight: .black)).foregroundColor(UiColor.text)
                    Spacer()
                    Button { detail = nil } label: {
                        Text("✕").font(.system(size: 18, weight: .bold)).foregroundColor(UiColor.text).padding(6)
                    }
                }
                ScrollView {
                    VStack(spacing: 12) {
                        if a == .hamster {
                            freeHamsterCard(p)
                        } else if a.rankOnly {
                            rankCard(a, p)
                        } else {
                            TimelineView(.periodic(from: .now, by: 60)) { tl in
                                skinCard(a, p, now: tl.date)
                            }
                        }
                    }
                }
                .frame(maxHeight: 560)
            }
            .padding(18)
            .background(RoundedRectangle(cornerRadius: 24).fill(Color(hex: 0xFFF6FB)))
            .padding(.horizontal, 14)
        }
    }

    /// 상점 포인트 먼저, 모자라면 점수 (서버 splitPayment와 같은 규칙)
    private var confirmText: String {
        guard let c = confirm, let p = online.profile else { return "" }
        // 🌈 땅은 점수로만
        let fromCoins = c.item == "LAND" ? 0 : min(max(p.coins, 0), c.price)
        let fromScore = c.price - fromCoins
        // 모자라는 만큼 계급·랭킹 점수에서 빠짐 (🌈 땅은 전부 랭킹 점수로)
        let after = p.score - fromScore
        var text = tf("💰 상점 포인트 {0} + 점수 {1} 사용\n남는 점수: {2}점", fromCoins, fromScore, after)
        if fromScore > 0 {
            text += "\n\n" + tr("🏅 계급·랭킹 점수에서 빠져요", "🏅 This comes out of your rank score", zh: "🏅 将从等级和排行榜分数中扣除", hi: "🏅 यह आपके रैंक स्कोर से कटेगा", es: "🏅 Se descuenta de tu puntuación de rango", fr: "🏅 C’est retiré de ton score de rang", ar: "🏅 تُخصم من نقاط رتبتك", de: "🏅 Wird von deinen Rangpunkten abgezogen", pt: "🏅 Sai da sua pontuação de ranking", ru: "🏅 Спишется с рейтинговых очков", ja: "🏅 階級・ランキングスコアから引かれます", th: "🏅 หักจากคะแนนแรงก์", vi: "🏅 Trừ vào điểm hạng", id: "🏅 Dipotong dari skor peringkat", tw: "🏅 將從等級和排行榜分數中扣除")
        }
        return text
    }

    /// 아이템이 어떤 대전에서 효과가 있는지 한눈에 (안드로이드 ItemUsageCard와 같은 내용)
    private var itemUsageCard: some View {
        let yes = Color(hex: 0x2E9E5B)
        let on = tr("✓ 효과", "✓ Works", zh: "✓ 有效", hi: "✓ असर", es: "✓ Sí", fr: "✓ Oui", ar: "✓ يعمل", de: "✓ Ja", pt: "✓ Sim", ru: "✓ Да", ja: "✓ 効果", th: "✓ มีผล", vi: "✓ Có hiệu lực", id: "✓ Berlaku", tw: "✓ 有效")
        let off = tr("— 없음", "— None", zh: "— 无", hi: "— नहीं", es: "— No", fr: "— Non", ar: "— لا", de: "— Nein", pt: "— Não", ru: "— Нет", ja: "— なし", th: "— ไม่มี", vi: "— Không", id: "— Tidak", tw: "— 無")
        let look = tr("👀 모습만", "👀 Look only", zh: "👀 仅外观", hi: "👀 सिर्फ़ रूप", es: "👀 Solo look", fr: "👀 Look seul", ar: "👀 الشكل فقط", de: "👀 Nur Look", pt: "👀 Só visual", ru: "👀 Только вид", ja: "👀 見た目だけ", th: "👀 แค่หน้าตา", vi: "👀 Chỉ ngoại hình", id: "👀 Tampilan saja", tw: "👀 僅外觀")
        let rows: [(String, [Bool?])] = [
            (tr("💖 부활물약", "💖 Potion", zh: "💖 药水", hi: "💖 पोशन", es: "💖 Poción", fr: "💖 Potion", ar: "💖 جرعة", de: "💖 Trank", pt: "💖 Poção", ru: "💖 Зелье", ja: "💖 復活薬", th: "💖 ยา", vi: "💖 Thuốc", id: "💖 Ramuan", tw: "💖 藥水"), [true, true, true]),
            (WrapText.title, [true, true, true]),
            (tr("🚀 ×3 부스터", "🚀 x3 Booster", zh: "🚀 ×3 加成", hi: "🚀 ×3 बूस्टर", es: "🚀 x3", fr: "🚀 Booster x3", ar: "🚀 ×3", de: "🚀 x3-Booster", pt: "🚀 x3", ru: "🚀 Бустер x3", ja: "🚀 ×3", th: "🚀 บูสเตอร์ x3", vi: "🚀 Booster x3", id: "🚀 Booster x3", tw: "🚀 ×3 加成"), [true, false, false]),
            (tr("🐾 동물 친구", "🐾 Animals", zh: "🐾 动物", hi: "🐾 जानवर", es: "🐾 Animales", fr: "🐾 Animaux", ar: "🐾 حيوانات", de: "🐾 Tiere", pt: "🐾 Animais", ru: "🐾 Зверята", ja: "🐾 どうぶつ", th: "🐾 สัตว์", vi: "🐾 Thú", id: "🐾 Hewan", tw: "🐾 動物"), [true, nil, false]),
        ]
        let heads = [
            tr("🎲 랜덤", "🎲 Random", zh: "🎲 随机", hi: "🎲 रैंडम", es: "🎲 Aleatoria", fr: "🎲 Aléatoire", ar: "🎲 عشوائي", de: "🎲 Zufall", pt: "🎲 Aleatória", ru: "🎲 Случайный", ja: "🎲 ランダム", th: "🎲 สุ่ม", vi: "🎲 Ngẫu nhiên", id: "🎲 Acak", tw: "🎲 隨機"),
            tr("🤖 AI", "🤖 AI", zh: "🤖 AI", hi: "🤖 AI", es: "🤖 IA", fr: "🤖 IA", ar: "🤖 AI", de: "🤖 KI", pt: "🤖 IA", ru: "🤖 ИИ", ja: "🤖 AI", th: "🤖 AI", vi: "🤖 AI", id: "🤖 AI", tw: "🤖 AI"),
            tr("👫 친구", "👫 Friend", zh: "👫 好友", hi: "👫 दोस्त", es: "👫 Amigo", fr: "👫 Ami", ar: "👫 صديق", de: "👫 Freund", pt: "👫 Amigo", ru: "👫 Друг", ja: "👫 友だち", th: "👫 เพื่อน", vi: "👫 Bạn bè", id: "👫 Teman", tw: "👫 好友"),
        ]
        func cell(_ c: Bool?) -> some View {
            let text = c == true ? on : c == false ? off : look
            let fg = c == true ? yes : c == false ? UiColor.text.opacity(0.35) : UiColor.accent
            let bg = c == true ? yes.opacity(0.13) : c == false ? UiColor.text.opacity(0.06) : UiColor.accent.opacity(0.12)
            return Text(text).font(.system(size: 12, weight: .black)).foregroundColor(fg).lineLimit(1).minimumScaleFactor(0.7)
                .frame(maxWidth: .infinity).padding(.vertical, 6)
                .background(RoundedRectangle(cornerRadius: 10).fill(bg))
                .padding(.horizontal, 3)
        }
        return card {
            Text(tr("✨ 아이템은 어디서 효과가 있나요?", "✨ Where do items work?", zh: "✨ 道具在哪里有效？", hi: "✨ आइटम कहाँ काम करते हैं?", es: "✨ ¿Dónde funcionan los objetos?",
                    fr: "✨ Où marchent les objets ?", ar: "✨ أين تعمل العناصر؟", de: "✨ Wo wirken Items?", pt: "✨ Onde os itens funcionam?", ru: "✨ Где работают предметы?",
                    ja: "✨ アイテムはどこで効く？", th: "✨ ไอเทมใช้ได้ที่ไหน?", vi: "✨ Vật phẩm dùng ở đâu?", id: "✨ Item berlaku di mana?", tw: "✨ 道具在哪裡有效？"))
                .font(.system(size: 16, weight: .black)).foregroundColor(UiColor.text)
                .frame(maxWidth: .infinity, alignment: .leading)
            HStack(spacing: 0) {
                Color.clear.frame(maxWidth: .infinity, maxHeight: 1)
                ForEach(heads, id: \.self) { h in
                    Text(h).font(.system(size: 11, weight: .bold)).foregroundColor(UiColor.text.opacity(0.75))
                        .lineLimit(1).minimumScaleFactor(0.7).frame(maxWidth: .infinity)
                }
            }
            ForEach(0..<rows.count, id: \.self) { r in
                let row = rows[r]
                HStack(spacing: 0) {
                    Text(row.0).font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.text)
                        .lineLimit(1).minimumScaleFactor(0.7).frame(maxWidth: .infinity, alignment: .leading)
                    ForEach(0..<3, id: \.self) { i in cell(row.1[i]) }
                }
            }
            Text(tr("🤖 AI 대전과 👫 친구 대전에서는 부스터와 동물이 쓰이지 않아요. 개수도 줄지 않으니 안심하세요!",
                    "🤖 AI and 👫 friend battles don't use boosters or animals, so you won't lose any!",
                    zh: "🤖 AI 对战和 👫 好友对战不会使用加成和动物，数量也不会减少，放心吧！",
                    hi: "🤖 AI और 👫 दोस्त मुकाबलों में बूस्टर और जानवर इस्तेमाल नहीं होते, इसलिए घटते भी नहीं!", es: "🤖 En batallas contra la IA y 👫 entre amigos no se usan potenciadores ni animales, ¡no pierdes ninguno!",
                    fr: "🤖 Les combats contre l’IA et 👫 entre amis n’utilisent ni boosters ni animaux : tu n’en perds aucun !",
                    ar: "🤖 معارك الذكاء الاصطناعي و👫 الأصدقاء لا تستخدم المضاعِف ولا الحيوانات، فلن تخسر شيئًا!", de: "🤖 KI- und 👫 Freundesduelle verbrauchen keine Booster oder Tiere – du verlierst also nichts!",
                    pt: "🤖 Batalhas contra a IA e 👫 entre amigos não usam impulsos nem animais, então você não perde nenhum!",
                    ru: "🤖 В боях с ИИ и 👫 с друзьями бустеры и зверята не тратятся — ничего не потеряете!",
                    ja: "🤖 AI対戦と 👫 友だち対戦ではブースターとどうぶつは使われません。数も減らないので安心！", th: "🤖 แข่ง AI และ 👫 แข่งกับเพื่อนไม่ใช้บูสเตอร์หรือสัตว์ เลยไม่เสียอะไร!", vi: "🤖 Đấu AI và 👫 đấu bạn bè không dùng booster hay thú, nên bạn không mất gì!", id: "🤖 Laga AI dan 👫 tanding teman tidak memakai booster atau hewan, jadi tak ada yang hilang!", tw: "🤖 AI 對戰和 👫 好友對戰不會使用加成和動物，數量也不會減少，放心吧！"))
                .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.75))
                .frame(maxWidth: .infinity, alignment: .leading).padding(.top, 4)
        }
    }

    private var pointsCard: some View {
        card {
            Text(t("💰 포인트 충전")).font(.system(size: 20, weight: .black)).foregroundColor(UiColor.text)
                .frame(maxWidth: .infinity, alignment: .leading)
            Text(t("결제한 포인트는 💰 상점 포인트로 들어가요. 상점 전용이라 계급·랭킹 점수와는 별개예요."))
                .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.75))
                .frame(maxWidth: .infinity, alignment: .leading)
            if firstBuy {
                Text(tr("🎁 첫 구매 2배! 처음 충전하는 포인트는 두 배로 드려요", "🎁 First purchase x2! Your first top-up is doubled",
                        zh: "🎁 首充双倍！第一次充值的积分翻倍", hi: "🎁 पहली खरीद ×2! पहली बार के अंक दोगुने", es: "🎁 ¡Primera compra x2! Tu primera recarga vale el doble",
                        fr: "🎁 Premier achat x2 ! Ta première recharge est doublée", ar: "🎁 الشراء الأول ×2! أول شحن يُضاعف", de: "🎁 Erster Kauf x2! Deine erste Aufladung wird verdoppelt",
                        pt: "🎁 Primeira compra x2! Sua primeira recarga vale em dobro", ru: "🎁 Первая покупка x2! Первое пополнение удваивается",
                        ja: "🎁 初回購入2倍！最初のチャージは2倍になります", th: "🎁 ซื้อครั้งแรก x2! เติมครั้งแรกได้สองเท่า", vi: "🎁 Lần mua đầu x2! Lần nạp đầu được gấp đôi", id: "🎁 Pembelian pertama x2! Isi ulang pertama dilipatgandakan", tw: "🎁 首儲雙倍！第一次儲值的積分翻倍") + "\n" + firstBuyLeftText)
                    .font(.system(size: 14, weight: .black)).foregroundColor(UiColor.danger)
                    .padding(8).frame(maxWidth: .infinity, alignment: .leading)
                    .background(RoundedRectangle(cornerRadius: 12).fill(UiColor.danger.opacity(0.08)))
            }
            // 상품 4개: 2칸씩 2줄
            LazyVGrid(columns: [GridItem(.flexible(), spacing: 8), GridItem(.flexible(), spacing: 8)], spacing: 8) {
                ForEach(PointStore.products, id: \.self) { prod in
                    Button { Task { await store.buy(prod.id) } } label: {
                        VStack(spacing: 2) {
                            if store.purchasing == prod.id {
                                ProgressView()
                            } else {
                                Text("💰 \(prod.points)").font(.system(size: 17, weight: .black))
                            }
                            Text(store.prices[prod.id] ?? "₩\(prod.points)").font(.system(size: 13, weight: .bold))
                            if firstBuy {
                                Text("🎁 → 💰 \(prod.points * 2)").font(.system(size: 11, weight: .black)).foregroundColor(UiColor.danger)
                            }
                        }
                        .foregroundColor(UiColor.text)
                        .frame(maxWidth: .infinity, minHeight: 56)
                        .background(RoundedRectangle(cornerRadius: 16).fill(UiColor.gold))
                    }
                    .disabled(store.purchasing != nil)
                }
            }
            removeAdsRow
        }
    }

    /// 첫 구매 2배는 가입 후 7일 동안만
    private var firstBuy: Bool { OnlineService.firstBuyLeft(online.profile) != nil }

    /// "⏰ 가입 후 7일 한정 · N일 M시간 남음"
    private var firstBuyLeftText: String {
        let sec = Int(OnlineService.firstBuyLeft(online.profile) ?? 0)
        let h = sec / 3600, d = h / 24, hh = h % 24, m = (sec / 60) % 60
        if d > 0 {
            return tr("⏰ 가입 후 7일 한정 · \(d)일 \(hh)시간 남음", "⏰ First 7 days only · \(d)d \(hh)h left", zh: "⏰ 注册后 7 天内有效 · 剩 \(d) 天 \(hh) 小时",
                      hi: "⏰ सिर्फ़ पहले 7 दिन · \(d) दिन \(hh) घंटे बाकी", es: "⏰ Solo los 7 primeros días · quedan \(d) d \(hh) h", fr: "⏰ 7 premiers jours seulement · encore \(d) j \(hh) h",
                      ar: "⏰ أول 7 أيام فقط · باقي \(d) ي \(hh) س", de: "⏰ Nur in den ersten 7 Tagen · noch \(d) T \(hh) Std", pt: "⏰ Só nos 7 primeiros dias · faltam \(d) d \(hh) h",
                      ru: "⏰ Только первые 7 дней · осталось \(d) д \(hh) ч", ja: "⏰ 登録から7日間限定 · 残り\(d)日\(hh)時間", th: "⏰ เฉพาะ 7 วันแรก · เหลือ \(d) วัน \(hh) ชม.", vi: "⏰ Chỉ 7 ngày đầu · còn \(d) ngày \(hh) giờ", id: "⏰ Hanya 7 hari pertama · sisa \(d) hr \(hh) j", tw: "⏰ 註冊後 7 天內有效 · 剩 \(d) 天 \(hh) 小時")
        }
        return tr("⏰ 가입 후 7일 한정 · \(hh)시간 \(m)분 남음!", "⏰ First 7 days only · \(hh)h \(m)m left!", zh: "⏰ 注册后 7 天内有效 · 剩 \(hh) 小时 \(m) 分！",
                  hi: "⏰ सिर्फ़ पहले 7 दिन · \(hh) घंटे \(m) मिनट बाकी!", es: "⏰ Solo los 7 primeros días · ¡quedan \(hh) h \(m) min!", fr: "⏰ 7 premiers jours seulement · plus que \(hh) h \(m) min !",
                  ar: "⏰ أول 7 أيام فقط · باقي \(hh) س \(m) د!", de: "⏰ Nur in den ersten 7 Tagen · noch \(hh) Std \(m) Min!", pt: "⏰ Só nos 7 primeiros dias · faltam \(hh) h \(m) min!",
                  ru: "⏰ Только первые 7 дней · осталось \(hh) ч \(m) мин!", ja: "⏰ 登録から7日間限定 · 残り\(hh)時間\(m)分！", th: "⏰ เฉพาะ 7 วันแรก · เหลือ \(hh) ชม. \(m) นาที!", vi: "⏰ Chỉ 7 ngày đầu · còn \(hh) giờ \(m) phút!", id: "⏰ Hanya 7 hari pertama · sisa \(hh) j \(m) m!", tw: "⏰ 註冊後 7 天內有效 · 剩 \(hh) 小時 \(m) 分！")
    }

    /// 🚫 광고 제거 (비소모품) + 구매 복원
    @ViewBuilder
    private var removeAdsRow: some View {
        if online.profile?.noAds == true {
            Text(tr("✅ 광고 제거됨 · 전면 광고가 나오지 않아요", "✅ Ads removed · no full-screen ads", zh: "✅ 已去除广告", hi: "✅ विज्ञापन हटाए गए", es: "✅ Anuncios eliminados",
                    fr: "✅ Pubs supprimées", ar: "✅ تمت إزالة الإعلانات", de: "✅ Werbung entfernt", pt: "✅ Anúncios removidos", ru: "✅ Реклама отключена", ja: "✅ 広告削除済み", th: "✅ ลบโฆษณาแล้ว · ไม่มีโฆษณาเต็มจอ", vi: "✅ Đã gỡ quảng cáo · không có quảng cáo toàn màn hình", id: "✅ Iklan dihapus · tanpa iklan layar penuh", tw: "✅ 已去除廣告"))
                .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent)
                .frame(maxWidth: .infinity, alignment: .leading).padding(.top, 6)
        } else {
            Button { Task { await store.buy(PointStore.removeAds) } } label: {
                VStack(spacing: 2) {
                    Text(tr("🚫 광고 제거", "🚫 Remove ads", zh: "🚫 去除广告", hi: "🚫 विज्ञापन हटाएँ", es: "🚫 Quitar anuncios", fr: "🚫 Supprimer les pubs",
                            ar: "🚫 إزالة الإعلانات", de: "🚫 Werbung entfernen", pt: "🚫 Remover anúncios", ru: "🚫 Убрать рекламу", ja: "🚫 広告を削除", th: "🚫 ลบโฆษณา", vi: "🚫 Gỡ quảng cáo", id: "🚫 Hapus iklan", tw: "🚫 去除廣告")
                         + "  " + (store.prices[PointStore.removeAds] ?? "₩4,900"))
                        .font(.system(size: 15, weight: .black)).foregroundColor(UiColor.text)
                    Text(tr("한 번 사면 계속 · 게임 사이 전면 광고 없음 (원할 때 보는 보상 광고는 그대로)",
                            "One-time · no ads between games (optional reward ads stay)",
                            zh: "一次购买永久有效 · 对局间不再有全屏广告（自愿观看的奖励广告保留）",
                            hi: "एक बार · गेम के बीच विज्ञापन नहीं (अपनी मर्ज़ी के इनाम वाले विज्ञापन रहेंगे)", es: "Pago único · sin anuncios entre partidas (los anuncios con recompensa opcionales siguen)",
                            fr: "Achat unique · plus de pubs entre les parties (les pubs récompensées facultatives restent)",
                            ar: "مرة واحدة · بلا إعلانات بين المباريات (تبقى إعلانات المكافأة الاختيارية)", de: "Einmalig · keine Werbung zwischen Partien (freiwillige Belohnungs-Werbung bleibt)",
                            pt: "Compra única · sem anúncios entre partidas (anúncios opcionais com recompensa continuam)",
                            ru: "Один раз · без рекламы между играми (добровольная реклама за награду остаётся)",
                            ja: "買い切り · 対戦の合間の広告なし（任意のリワード広告は残ります）", th: "ครั้งเดียว · ไม่มีโฆษณาระหว่างเกม (โฆษณารับรางวัลแบบเลือกได้ยังอยู่)", vi: "Một lần · không quảng cáo giữa các trận (quảng cáo nhận thưởng tùy chọn vẫn còn)", id: "Sekali bayar · tanpa iklan antar laga (iklan hadiah opsional tetap ada)", tw: "一次購買永久有效 · 對局間不再有全螢幕廣告（自願觀看的獎勵廣告保留）"))
                        .font(.system(size: 11)).foregroundColor(UiColor.text.opacity(0.7)).multilineTextAlignment(.center)
                }
                .frame(maxWidth: .infinity).padding(.vertical, 8)
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(UiColor.text.opacity(0.35)))
            }
            .disabled(store.purchasing != nil)
            .padding(.top, 6)
        }
        Button(tr("구매 복원", "Restore purchases", zh: "恢复购买", hi: "खरीदारी बहाल करें", es: "Restaurar compras", fr: "Restaurer les achats",
                  ar: "استعادة المشتريات", de: "Käufe wiederherstellen", pt: "Restaurar compras", ru: "Восстановить покупки", ja: "購入を復元", th: "กู้คืนการซื้อ", vi: "Khôi phục giao dịch", id: "Pulihkan pembelian", tw: "恢復購買")) {
            Task { await store.restore() }
        }
        .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6))
        .disabled(store.restoring)
        .opacity(store.restoring ? 0 : 1)
        .overlay {
            // 복원 중: App Store 확인이 몇 초 걸릴 수 있어서 진행 표시
            if store.restoring {
                HStack(spacing: 6) {
                    ProgressView().controlSize(.small)
                    Text(tr("구매 내역 확인 중…", "Checking purchases…", zh: "正在检查购买…", hi: "खरीदारी जाँची जा रही है…", es: "Comprobando compras…", fr: "Vérification des achats…",
                            ar: "جارٍ التحقق من المشتريات…", de: "Käufe werden geprüft…", pt: "Verificando compras…", ru: "Проверяем покупки…", ja: "購入を確認中…",
                            th: "กำลังตรวจสอบการซื้อ…", vi: "Đang kiểm tra giao dịch…", id: "Memeriksa pembelian…", tw: "正在檢查購買…"))
                        .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.6))
                }
            }
        }
    }

    /// 💖 부활물약: 광고 보고 1개 받기 (하루 3번). 시청 확인은 AdMob → 서버
    private func potionAdButton(_ p: Profile) -> some View {
        let used = p.potionAdDay == OnlineService.today() ? p.potionAds : 0
        let left = max(0, OnlineService.potionAdsPerDay - used)
        let total = OnlineService.potionAdsPerDay
        let label = left > 0
            ? tr("📺 광고 보고 1개 받기 (\(left)/\(total))", "📺 Watch ad for 1 (\(left)/\(total))", zh: "📺 看广告领 1 个（\(left)/\(total)）",
                 hi: "📺 विज्ञापन देखकर 1 पाएँ (\(left)/\(total))", es: "📺 Anuncio = 1 gratis (\(left)/\(total))", fr: "📺 Pub = 1 gratuite (\(left)/\(total))", ar: "📺 شاهد إعلانًا لتحصل على 1 (\(left)/\(total))", de: "📺 Werbung = 1 gratis (\(left)/\(total))",
                 pt: "📺 Anúncio = 1 grátis (\(left)/\(total))", ru: "📺 Реклама = 1 даром (\(left)/\(total))", ja: "📺 広告を見て1個もらう（\(left)/\(total)）", th: "📺 ดูโฆษณารับ 1 (\(left)/\(total))", vi: "📺 Xem quảng cáo nhận 1 (\(left)/\(total))", id: "📺 Tonton iklan dapat 1 (\(left)/\(total))", tw: "📺 看廣告領 1 個（\(left)/\(total)）")
            : tr("📺 오늘은 다 받았어요 (내일 또!)", "📺 All used today (more tomorrow!)", zh: "📺 今天已领完（明天再来！）", hi: "📺 आज के सब इस्तेमाल हो गए (कल और!)", es: "📺 Hoy ya no quedan",
                 fr: "📺 Plus rien aujourd’hui", ar: "📺 استُخدمت كلها اليوم (المزيد غدًا!)", de: "📺 Heute aufgebraucht", pt: "📺 Acabou por hoje", ru: "📺 На сегодня всё", ja: "📺 今日はもう受け取りました", th: "📺 วันนี้ใช้ครบแล้ว (พรุ่งนี้มีอีก!)", vi: "📺 Hôm nay đã dùng hết (mai có thêm!)", id: "📺 Hari ini sudah habis (besok ada lagi!)", tw: "📺 今天已領完（明天再來！）")
        return outlineButton(label) {
            guard let uid = online.uid else { return }
            ads.showRewarded(uid: uid, gameId: "potion", earned: {
                online.show(tr("📺 확인 중… 곧 💖 부활물약이 들어와요", "📺 Checking… your 💖 potion arrives soon", zh: "📺 确认中… 💖 复活药水马上到账",
                               hi: "📺 जाँच हो रही है… आपका 💖 पोशन जल्द आएगा", es: "📺 Comprobando… tu 💖 poción llega pronto", fr: "📺 Vérification… ta 💖 potion arrive", ar: "📺 جارٍ التحقق… ستصلك 💖 الجرعة قريبًا", de: "📺 Wird geprüft… dein 💖 Trank kommt gleich",
                               pt: "📺 Verificando… sua 💖 poção chega logo", ru: "📺 Проверяем… 💖 зелье скоро придёт", ja: "📺 確認中… まもなく 💖 復活薬が届きます", th: "📺 กำลังตรวจสอบ… 💖 ยาจะมาเร็วๆ นี้", vi: "📺 Đang kiểm tra… 💖 thuốc sắp tới", id: "📺 Memeriksa… 💖 ramuan segera datang", tw: "📺 確認中… 💖 復活藥水馬上到帳"))
            }, done: {})
        }
        .disabled(!ads.rewardedReady || left == 0)
    }

    /// ✨ 유료 스킨 (한 번 사면 계속, 모습만)
    @ViewBuilder
    private func skinsSection(_ p: Profile) -> some View {
        Text(tr("✨ 스킨 (한 번 사면 계속)", "✨ Skins (yours forever)", zh: "✨ 皮肤（买一次永久拥有）", hi: "✨ स्किन (हमेशा के लिए)", es: "✨ Aspectos (para siempre)",
                fr: "✨ Skins (à vie)", ar: "✨ الأشكال (لك للأبد)", de: "✨ Skins (für immer)", pt: "✨ Skins (para sempre)", ru: "✨ Скины (навсегда)", ja: "✨ スキン（買い切り）", th: "✨ สกิน (เป็นของคุณตลอดไป)", vi: "✨ Skin (của bạn mãi mãi)", id: "✨ Skin (milikmu selamanya)", tw: "✨ 造型（買一次永久擁有）"))
            .font(.system(size: 20, weight: .black)).foregroundColor(UiColor.text)
            .frame(maxWidth: .infinity, alignment: .leading).padding(.top, 6)
        Text(tr("승패에는 영향이 없어요. 💰 복햄이 · 📜 출석 햄스터 · 🔥 불꽃 햄스터는 상점 포인트 보너스가 있어요",
                "No effect on winning. 💰 Lucky, 📜 Check-in and 🔥 Fire Hamsters give shop-point bonuses",
                zh: "不影响胜负。💰 招财猫 · 🐼 熊猫 · 🔥 火焰仓鼠有商店积分奖励", hi: "जीत पर कोई असर नहीं। 💰 लकी, 📜 हाज़िरी और 🔥 आग हैम्स्टर शॉप पॉइंट बोनस देते हैं", es: "No afectan al resultado. 💰 Gato, 🐼 Panda y 🔥 Hámster de fuego dan puntos de tienda",
                fr: "Aucun effet sur la victoire. 💰 Chat, 🐼 Panda et 🔥 Hamster de feu donnent des points boutique", ar: "لا تأثير على الفوز. هامستر 💰 الحظ و📜 الحضور و🔥 النار تمنح مكافآت من نقاط المتجر", de: "Kein Einfluss auf Sieg. 💰 Katze, 🐼 Panda und 🔥 Feuerhamster geben Shop-Punkte",
                pt: "Não afetam a vitória. 💰 Gato, 🐼 Panda e 🔥 Hamster de fogo dão pontos da loja", ru: "На победу не влияют. 💰 Котик, 🐼 Панда и 🔥 Огненный хомяк дают очки магазина",
                ja: "勝敗には影響なし。💰 まねきネコ · 🐼 パンダ · 🔥 ほのおハムスターはポイントボーナスあり", th: "ไม่มีผลต่อการชนะ แฮมสเตอร์ 💰 นำโชค 📜 เช็กอิน และ 🔥 ไฟ ให้โบนัสแต้มร้านค้า", vi: "Không ảnh hưởng thắng thua. Hamster 💰 May mắn, 📜 Điểm danh và 🔥 Lửa cho thưởng điểm cửa hàng", id: "Tidak memengaruhi menang. Hamster 💰 Hoki, 📜 Absen, dan 🔥 Api memberi bonus poin toko", tw: "不影響勝負。💰 招財貓 · 🐼 熊貓 · 🔥 火焰倉鼠有商店積分獎勵"))
            .font(.system(size: 12)).foregroundColor(UiColor.text.opacity(0.7))
            .frame(maxWidth: .infinity, alignment: .leading)
        Text(tr("👆 캐릭터를 누르면 자세한 설명과 사기·장착 버튼이 나와요", "👆 Tap a character for details and to buy or equip", zh: "👆 点角色可查看详情并购买或装备", hi: "👆 विवरण और खरीदने/लगाने के लिए किरदार दबाएँ", es: "👆 Toca un personaje para ver detalles y comprar o equipar", fr: "👆 Touche un perso pour voir les détails et l’acheter ou l’équiper", ar: "👆 اضغط على شخصية لرؤية التفاصيل والشراء أو التجهيز", de: "👆 Tippe auf eine Figur für Details, Kauf oder Ausrüsten", pt: "👆 Toque num personagem para ver detalhes e comprar ou equipar", ru: "👆 Нажмите на персонажа, чтобы увидеть описание, купить или надеть", ja: "👆 キャラをタップすると詳しい説明と購入・装備ボタンが出るよ", th: "👆 แตะตัวละครเพื่อดูรายละเอียดและซื้อหรือใส่", vi: "👆 Chạm vào nhân vật để xem chi tiết và mua hoặc dùng", id: "👆 Ketuk karakter untuk detail dan beli atau pakai", tw: "👆 點角色可查看詳情並購買或裝備"))
            .font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.accent)
            .frame(maxWidth: .infinity, alignment: .leading)
        // 🐹 무료 햄스터는 처음, 그다음 판매 중인 기간 한정 → 싼 것부터, 🦄 계급 캐릭터는 맨 끝
        // ⏳ 기간 한정 캐릭터: 판매 기간에만 보이고, 기간이 지나면 가진 사람에게만 보임. 남은 시간은 1분마다 다시 그림
        TimelineView(.periodic(from: .now, by: 60)) { tl in
            let now = tl.date
            let grid: [Animal] = [.hamster] + skinList(p, now) + Animal.allCases.filter { $0.rankOnly }
            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 10), count: 3), spacing: 10) {
                ForEach(grid, id: \.self) { a in
                    skinTile(a, p, now: now)
                }
            }
        }
    }

    /// 상점 스킨 순서: 판매 중인 기간 한정 → 싼 것부터 (같은 가격은 원래 순서)
    private func skinList(_ p: Profile, _ now: Date) -> [Animal] {
        let shown: [Animal] = Animal.allCases.filter { $0.cosmetic && !$0.retired && ($0.onSale(now) || p.skins.contains($0)) }
        func key(_ i: Int, _ a: Animal) -> (Int, Int, Int) { ((a.limited && a.onSale(now)) ? 0 : 1, a.price, i) }
        return shown.enumerated().sorted { key($0.offset, $0.element) < key($1.offset, $1.element) }.map { $0.element }
    }

    private func skinCard(_ a: Animal, _ p: Profile, now: Date) -> some View {
        let have = p.skins.contains(a)
        let on = p.equipped == a
        let owned: String? = on ? tr("✅ 장착 중", "✅ Equipped", zh: "✅ 已装备", hi: "✅ लगाया हुआ", es: "✅ Equipado", fr: "✅ Équipé", ar: "✅ مُجهَّز", de: "✅ Ausgerüstet", pt: "✅ Equipado", ru: "✅ Надето", ja: "✅ 装備中", th: "✅ ใส่อยู่", vi: "✅ Đang dùng", id: "✅ Dipakai", tw: "✅ 已裝備")
            : have ? tr("💎 보유 중", "💎 Owned", zh: "💎 已拥有", hi: "💎 आपके पास है", es: "💎 Tuyo", fr: "💎 Possédé", ar: "💎 تملكه", de: "💎 Im Besitz", pt: "💎 Seu", ru: "💎 Есть", ja: "💎 所持中", th: "💎 มีแล้ว", vi: "💎 Đã có", id: "💎 Dimiliki", tw: "💎 已擁有") : nil
        return shopCard(title: a.limited ? a.label + "  " + LimitedText.badge : a.label,
                        lead: a.limited ? limitedLine(a, now) : nil,
                        desc: Self.skinCardDesc(a, p),
                        price: have ? nil : a.price, owned: owned,
                        art: AnyView(Critter(side: a.looksLikeCat ? .cat : .hamster, skin: a, happy: on,
                                             ribbons: a == .rabbit ? (have ? min(p.winStreak, Shop.rabbitMaxRibbons) : 3) : 0).frame(width: 84, height: 84))) {
            VStack(alignment: .leading, spacing: 4) {
                if on {
                    outlineButton(t("장착 해제")) { Task { await online.equip(nil) } }
                } else if have {
                    Button { Task { await online.equip(a) } } label: {
                        Text(t("장착하기")).font(.system(size: 14, weight: .bold)).foregroundColor(.white)
                            .padding(.horizontal, 12).padding(.vertical, 8)
                            .background(Capsule().fill(UiColor.accent))
                    }
                    .disabled(online.busy)
                } else {
                    buyButton(a.rawValue, a.label, a.price, p, enabled: a.onSale(now))
                }
                if have && a == .twin { outlineButton(CharText.twinPickButton) { twinPicker = true } }
                if have { LobbyMusicButton(animal: a) }
            }
        }
    }

    /// 🐙 🐧 🐼 🐉 🐰 효과 설명 (조건은 숫자 그대로)
    static func specialDesc(_ a: Animal, _ p: Profile) -> String {
        switch a {
        case .pinkCat:
            return tr("✨ 영구 스킨 · 💗 하트 타이머, 이기면 하트 비 (승패 영향 없음)", "✨ Permanent skin · 💗 Heart timer, heart rain when you win (no effect on winning)",
                      zh: "✨ 永久皮肤 · 💗 爱心计时条，获胜时下起爱心雨（不影响胜负）", hi: "✨ हमेशा की स्किन · 💗 दिल वाला टाइमर, जीतने पर दिलों की बारिश (जीत पर कोई असर नहीं)", es: "✨ Aspecto permanente · 💗 Temporizador de corazones y lluvia de corazones al ganar (no afecta al resultado)", fr: "✨ Skin permanent · 💗 Minuteur en cœurs, pluie de cœurs à la victoire (sans effet sur la victoire)",
                      ar: "✨ مظهر دائم · 💗 مؤقّت القلوب، مطر قلوب عند الفوز (لا تأثير على الفوز)", de: "✨ Dauerhafter Skin · 💗 Herz-Timer, Herzregen beim Sieg (kein Einfluss aufs Gewinnen)", pt: "✨ Skin permanente · 💗 Timer de corações e chuva de corações ao vencer (não afeta a vitória)", ru: "✨ Навсегда · 💗 Таймер-сердечко, дождь из сердечек при победе (на победу не влияет)", ja: "✨ 永久スキン · 💗 ハートのタイマー、勝つとハートの雨（勝敗に影響なし）", th: "✨ สกินถาวร · 💗 นาฬิกาหัวใจ ฝนหัวใจเมื่อชนะ (ไม่มีผลต่อการชนะ)", vi: "✨ Skin vĩnh viễn · 💗 Đồng hồ trái tim, mưa tim khi thắng (không ảnh hưởng thắng thua)", id: "✨ Skin permanen · 💗 Timer hati, hujan hati saat menang (tak memengaruhi menang)", tw: "✨ 永久造型 · 💗 愛心計時條，獲勝時下起愛心雨（不影響勝負）")
        case .blackCat:
            return tr("✨ 영구 스킨 · 🌙 밤하늘 타이머, 이기면 달과 별이 쏟아져요 (승패 영향 없음)", "✨ Permanent skin · 🌙 Night-sky timer, moons and stars rain when you win (no effect on winning)",
                      zh: "✨ 永久皮肤 · 🌙 夜空计时条，获胜时月亮星星落下（不影响胜负）", hi: "✨ हमेशा की स्किन · 🌙 रात के आसमान वाला टाइमर, जीतने पर चाँद-तारों की बारिश (जीत पर कोई असर नहीं)", es: "✨ Aspecto permanente · 🌙 Temporizador de cielo nocturno y lluvia de lunas y estrellas al ganar (no afecta al resultado)", fr: "✨ Skin permanent · 🌙 Minuteur ciel nocturne, pluie de lunes et d’étoiles à la victoire (sans effet sur la victoire)",
                      ar: "✨ مظهر دائم · 🌙 مؤقّت سماء الليل، مطر أقمار ونجوم عند الفوز (لا تأثير على الفوز)", de: "✨ Dauerhafter Skin · 🌙 Nachthimmel-Timer, Monde und Sterne beim Sieg (kein Einfluss aufs Gewinnen)", pt: "✨ Skin permanente · 🌙 Timer de céu noturno e chuva de luas e estrelas ao vencer (não afeta a vitória)", ru: "✨ Навсегда · 🌙 Таймер ночного неба, луны и звёзды при победе (на победу не влияет)", ja: "✨ 永久スキン · 🌙 夜空のタイマー、勝つと月と星が降る（勝敗に影響なし）", th: "✨ สกินถาวร · 🌙 นาฬิกาท้องฟ้ายามค่ำ ฝนดาวและพระจันทร์เมื่อชนะ (ไม่มีผลต่อการชนะ)", vi: "✨ Skin vĩnh viễn · 🌙 Đồng hồ trời đêm, mưa trăng sao khi thắng (không ảnh hưởng thắng thua)", id: "✨ Skin permanen · 🌙 Timer langit malam, hujan bulan dan bintang saat menang (tak memengaruhi menang)", tw: "✨ 永久造型 · 🌙 夜空計時條，獲勝時月亮星星落下（不影響勝負）")
        case .snowHamster:
            return tr("✨ 영구 스킨 · ❄️ 내 타이머가 얼음 게이지로, 이기면 눈송이 비 (승패 영향 없음)", "✨ Permanent skin · ❄️ Icy timer, snow rain when you win (no effect on winning)",
                      zh: "✨ 永久皮肤 · ❄️ 冰雪计时条，获胜时下雪（不影响胜负）", hi: "✨ हमेशा की स्किन · ❄️ बर्फ़ीला टाइमर, जीतने पर बर्फ़ की बारिश (जीत पर कोई असर नहीं)", es: "✨ Aspecto permanente · ❄️ Temporizador de hielo y nieve al ganar", fr: "✨ Skin permanent · ❄️ Minuteur de glace, neige à la victoire",
                      ar: "✨ مظهر دائم · ❄️ مؤقّت جليدي، مطر ثلج عند الفوز (لا تأثير على الفوز)", de: "✨ Dauerhafter Skin · ❄️ Eis-Timer, Schnee beim Sieg", pt: "✨ Skin permanente · ❄️ Timer de gelo e neve ao vencer", ru: "✨ Навсегда · ❄️ Ледяной таймер, снег при победе", ja: "✨ 永久スキン · ❄️ 氷のタイマー、勝つと雪", th: "✨ สกินถาวร · ❄️ นาฬิกาน้ำแข็ง ฝนหิมะเมื่อชนะ (ไม่มีผลต่อการชนะ)", vi: "✨ Skin vĩnh viễn · ❄️ Đồng hồ băng, mưa tuyết khi thắng (không ảnh hưởng thắng thua)", id: "✨ Skin permanen · ❄️ Timer es, hujan salju saat menang (tak memengaruhi menang)", tw: "✨ 永久造型 · ❄️ 冰雪計時條，獲勝時下雪（不影響勝負）")
        case .goldHamster:
            return tr("✨ 영구 스킨 · 🏆 황금 타이머, 이기면 금가루 폭죽이 팡팡 (승패 영향 없음)", "✨ Permanent skin · 🏆 Golden timer, gold fireworks when you win (no effect on winning)",
                      zh: "✨ 永久皮肤 · 🏆 黄金计时条，获胜时金粉烟花（不影响胜负）", hi: "✨ हमेशा की स्किन · 🏆 सुनहरा टाइमर, जीतने पर सुनहरी आतिशबाज़ी (जीत पर कोई असर नहीं)", es: "✨ Aspecto permanente · 🏆 Temporizador dorado y fuegos de oro al ganar", fr: "✨ Skin permanent · 🏆 Minuteur doré, feux d’or à la victoire",
                      ar: "✨ مظهر دائم · 🏆 مؤقّت ذهبي، ألعاب نارية ذهبية عند الفوز (لا تأثير على الفوز)", de: "✨ Dauerhafter Skin · 🏆 Gold-Timer, Goldfeuerwerk beim Sieg", pt: "✨ Skin permanente · 🏆 Timer dourado e fogos de ouro ao vencer", ru: "✨ Навсегда · 🏆 Золотой таймер, золотой салют при победе", ja: "✨ 永久スキン · 🏆 黄金タイマー、勝つと金粉の花火", th: "✨ สกินถาวร · 🏆 นาฬิกาทอง พลุทองเมื่อชนะ (ไม่มีผลต่อการชนะ)", vi: "✨ Skin vĩnh viễn · 🏆 Đồng hồ vàng, pháo hoa vàng khi thắng (không ảnh hưởng thắng thua)", id: "✨ Skin permanen · 🏆 Timer emas, kembang api emas saat menang (tak memengaruhi menang)", tw: "✨ 永久造型 · 🏆 黃金計時條，獲勝時金粉煙花（不影響勝負）")
        case .traitorCat:
            return tr("✨ 영구 스킨 · 🐱 고양이 왕국을 배신하고 햄스터 독립을 돕는 고양이! 무지개 스카프와 햄스터 배지 (승패 영향 없음)",
                      "✨ Permanent skin · 🐱 A cat who betrayed the Cat Kingdom to help the hamsters win independence! Rainbow scarf and hamster badge (no effect on winning)",
                      zh: "✨ 永久皮肤 · 🐱 背叛猫咪王国、帮助仓鼠独立的猫！彩虹围巾和仓鼠徽章（不影响胜负）", hi: "✨ हमेशा की स्किन · 🐱 बिल्ली राज्य से बगावत करके हैम्स्टरों की आज़ादी में मदद करने वाली बिल्ली! इंद्रधनुषी दुपट्टा और हैम्स्टर बैज (जीत पर कोई असर नहीं)", es: "✨ Aspecto permanente · 🐱 ¡Un gato que traicionó al Reino Gatuno para ayudar a los hámsteres! (no afecta al resultado)",
                      fr: "✨ Skin permanent · 🐱 Un chat qui a trahi le Royaume des chats pour aider les hamsters ! (sans effet)", ar: "✨ مظهر دائم · 🐱 قطّ خان مملكة القطط ليساعد الهامستر على الاستقلال! وشاح قوس قزح وشارة هامستر (لا تأثير على الفوز)", de: "✨ Dauerhafter Skin · 🐱 Eine Katze, die das Katzenreich verraten hat, um den Hamstern zu helfen! (kein Effekt)",
                      pt: "✨ Skin permanente · 🐱 Um gato que traiu o Reino dos Gatos para ajudar os hamsters! (sem efeito)", ru: "✨ Навсегда · 🐱 Кот, предавший Кошачье королевство ради хомяков! (без эффекта)",
                      ja: "✨ 永久スキン · 🐱 ネコ王国をうらぎってハムスターの独立を手伝うネコ！にじのスカーフとハムスターバッジ（勝敗に影響なし）", th: "✨ สกินถาวร · 🐱 แมวที่ทรยศอาณาจักรแมวเพื่อช่วยแฮมสเตอร์ให้ได้อิสรภาพ! ผ้าพันคอสีรุ้งและเข็มกลัดแฮมสเตอร์ (ไม่มีผลต่อการชนะ)", vi: "✨ Skin vĩnh viễn · 🐱 Chú mèo phản bội Vương quốc Mèo để giúp hamster giành độc lập! Khăn cầu vồng và huy hiệu hamster (không ảnh hưởng thắng thua)", id: "✨ Skin permanen · 🐱 Kucing yang mengkhianati Kerajaan Kucing demi membantu hamster merdeka! Syal pelangi dan lencana hamster (tidak memengaruhi kemenangan)", tw: "✨ 永久造型 · 🐱 背叛貓咪王國、幫助倉鼠獨立的貓！彩虹圍巾和倉鼠徽章（不影響勝負）")
        case .octopus:
            return tr("💧 분할하면 물보라가 촤악! · 이기면 화면에 물방울 폭죽 · 승패 영향 없음", "💧 A splash of water when you split · water-drop fireworks when you win · no effect on winning",
                      zh: "💧 分裂时水花四溅！· 赢了满屏水滴烟花 · 仅外观", hi: "💧 बाँटने पर पानी की छींटें · जीतने पर पानी की बूँदों की आतिशबाज़ी · जीत पर कोई असर नहीं", es: "💧 Salpicadura de agua al dividir · fuegos de gotas al ganar · no afecta al resultado", fr: "💧 Éclaboussure d’eau en divisant · feu d’artifice de gouttes en gagnant · sans effet sur la victoire", ar: "💧 رذاذ ماء عند التقسيم · ألعاب نارية من قطرات الماء عند الفوز · لا تأثير على الفوز", de: "💧 Wasserspritzer beim Teilen · Wassertropfen-Feuerwerk beim Sieg · kein Einfluss auf den Sieg", pt: "💧 Respingo de água ao dividir · fogos de gotas ao vencer · não afeta a vitória", ru: "💧 Брызги воды при делении · салют из капель при победе · на победу не влияет", ja: "💧 分割で水しぶきザバッ！· 勝つと水玉の花火 · 見た目だけ", th: "💧 น้ำกระเซ็นเมื่อแยก · พลุหยดน้ำเมื่อชนะ · ไม่มีผลต่อการชนะ", vi: "💧 Té nước khi chia · pháo hoa giọt nước khi thắng · không ảnh hưởng thắng thua", id: "💧 Cipratan air saat belah · kembang api tetes air saat menang · tak memengaruhi menang", tw: "💧 分裂時水花四濺！· 贏了滿螢幕水滴煙花 · 僅外觀")
        case .penguin:
            return tr("🐧 공격하면 빨간 썰매를 타고 쌩! 눈가루·얼음 조각이 튀고 부딪히면 얼음이 와장창\n이기면 썰매 퍼레이드와 눈보라 · 승패 영향 없음",
                      "🐧 Attacks ride a red sled — snow spray, ice shards and an icy crash\nWin: sled parade in a snowstorm · no effect on winning",
                      zh: "🐧 攻击时坐红色雪橇冲过去！雪粉冰片飞溅，撞上时冰块碎裂\n获胜：雪橇游行与暴风雪 · 不影响胜负",
                      hi: "🐧 हमले लाल स्लेज पर — बर्फ़ की बौछार, बर्फ़ के टुकड़े और बर्फ़ीली टक्कर\nजीत: बर्फ़ीले तूफ़ान में स्लेज परेड · जीत पर कोई असर नहीं", es: "🐧 Ataca en trineo rojo: nieve, esquirlas de hielo y choque helado\nVictoria: desfile en trineo con nevada · sin efecto",
                      fr: "🐧 Attaque en luge rouge : neige, éclats de glace et choc glacé\nVictoire : parade en luge sous la neige · aucun effet",
                      ar: "🐧 الهجمات على زلاجة حمراء — رذاذ ثلج وشظايا جليد واصطدام جليدي\nالفوز: موكب زلاجات في عاصفة ثلجية · لا تأثير على الفوز", de: "🐧 Angriff auf rotem Schlitten: Schnee, Eissplitter, eisiger Aufprall\nSieg: Schlittenparade im Schneesturm · kein Effekt",
                      pt: "🐧 Ataca de trenó vermelho: neve, lascas de gelo e choque gelado\nVitória: desfile de trenó na nevasca · sem efeito",
                      ru: "🐧 Атака на красных санках: снег, осколки льда, ледяной удар\nПобеда: парад на санках в метель · без эффекта",
                      ja: "🐧 攻撃は赤いソリでシュー！雪と氷のかけら、当たると氷がパリーン\n勝利：ソリのパレードと吹雪 · 勝敗に影響なし", th: "🐧 โจมตีด้วยเลื่อนสีแดง — หิมะฟุ้ง เศษน้ำแข็ง และชนแบบเยือกแข็ง\nชนะ: ขบวนเลื่อนกลางพายุหิมะ · ไม่มีผลต่อการชนะ", vi: "🐧 Tấn công bằng xe trượt đỏ — tuyết tung, mảnh băng và cú va băng giá\nThắng: diễu hành xe trượt trong bão tuyết · không ảnh hưởng thắng thua", id: "🐧 Serangan naik kereta salju merah — semburan salju, pecahan es, dan tabrakan beku\nMenang: parade kereta di badai salju · tak memengaruhi menang", tw: "🐧 攻擊時坐紅色雪橇衝過去！雪粉冰片飛濺，撞上時冰塊碎裂\n獲勝：雪橇遊行與暴風雪 · 不影響勝負")
        case .panda:
            let b = Shop.pandaCheckinBonus
            return tr("📜 장착하고 출석하면 💰 +\(b) 더 (하루 1번) · 이기면 출석 도장 폭죽 · 영구", "📜 Check in while equipped for 💰 +\(b) more (once a day) · check-in stamp fireworks when you win · permanent",
                      zh: "📜 装备后签到多得 💰 +\(b)（每天 1 次）· 获胜时放签到印章烟花 · 永久", hi: "📜 लगाए रखकर हाज़िरी लगाएँ और पाएँ 💰 +\(b) और (दिन में एक बार) · जीतने पर हाज़िरी मोहर की आतिशबाज़ी · हमेशा के लिए", es: "📜 Equipado: 💰 +\(b) extra al registrarte (1 al día) · fuegos de sellos de asistencia al ganar · permanente",
                      fr: "📜 Équipé : 💰 +\(b) en plus à la présence (1/jour) · feux de tampons de présence à la victoire · permanent", ar: "📜 سجّل حضورك وهو مجهّز لتحصل على 💰 +\(b) إضافية (مرة يوميًا) · ألعاب نارية بأختام الحضور عند الفوز · دائم", de: "📜 Ausgerüstet: 💰 +\(b) beim Check-in (1×/Tag) · Stempel-Feuerwerk beim Sieg · dauerhaft",
                      pt: "📜 Equipado: 💰 +\(b) na presença (1 por dia) · fogos de carimbos de presença ao vencer · permanente", ru: "📜 Надета: +\(b) 💰 за вход (1 раз в день) · салют из штампов при победе · навсегда",
                      ja: "📜 装備して出席すると 💰 +\(b)（1日1回）· 勝つと出席スタンプの花火 · 永久", th: "📜 เช็กอินขณะใส่อยู่ ได้ 💰 +\(b) เพิ่ม (วันละครั้ง) · พลุตราประทับเช็กอินเมื่อชนะ · ถาวร", vi: "📜 Điểm danh khi đang trang bị được thêm 💰 +\(b) (mỗi ngày một lần) · pháo hoa con dấu điểm danh khi thắng · vĩnh viễn", id: "📜 Absen saat dipakai dapat 💰 +\(b) lagi (sekali sehari) · kembang api stempel absen saat menang · permanen", tw: "📜 裝備後簽到多得 💰 +\(b)（每天 1 次）· 獲勝時放簽到印章煙火 · 永久")
        case .dragon:
            let today = p.dragonDay == OnlineService.today() ? p.dragonCoins : 0
            let c = Shop.dragonPopCoins, mx = Shop.dragonDailyMax
            return tr("🔥 상대 방울을 터뜨릴 때마다 💰 +\(c)\n(하루 최대 \(mx) · 오늘 \(today)/\(mx)) · 이기면 불꽃이 활활 · 영구",
                      "🔥 💰 +\(c) every time you pop a rival bubble\n(max \(mx) a day · today \(today)/\(mx)) · flames blaze when you win · permanent",
                      zh: "🔥 每次打爆对手泡泡 💰 +\(c)\n（每天最多 \(mx) · 今天 \(today)/\(mx)）· 获胜时火焰熊熊 · 永久",
                      hi: "🔥 विरोधी का बबल फोड़ने पर हर बार 💰 +\(c)\n(दिन में अधिकतम \(mx) · आज \(today)/\(mx)) · जीतने पर लपटें धधकती हैं · हमेशा के लिए", es: "🔥 💰 +\(c) cada vez que revientas una burbuja rival\n(máx. \(mx) al día · hoy \(today)/\(mx)) · llamas ardientes al ganar · permanente",
                      fr: "🔥 💰 +\(c) à chaque bulle adverse éclatée\n(max \(mx) par jour · aujourd’hui \(today)/\(mx)) · des flammes jaillissent à la victoire · permanent",
                      ar: "🔥 💰 +\(c) كلما فجّرت فقاعة للخصم\n(حتى \(mx) يوميًا · اليوم \(today)/\(mx)) · ألسنة لهب عند الفوز · دائم", de: "🔥 💰 +\(c) für jede geplatzte Gegnerblase\n(max. \(mx) pro Tag · heute \(today)/\(mx)) · Flammen lodern beim Sieg · dauerhaft",
                      pt: "🔥 💰 +\(c) a cada bolha rival estourada\n(máx. \(mx) por dia · hoje \(today)/\(mx)) · chamas ardentes ao vencer · permanente",
                      ru: "🔥 💰 +\(c) за каждый лопнутый пузырь соперника\n(макс. \(mx) в день · сегодня \(today)/\(mx)) · при победе пылает огонь · навсегда",
                      ja: "🔥 相手の泡を割るたびに 💰 +\(c)\n（1日最大\(mx) · 今日 \(today)/\(mx)）· 勝つと炎がメラメラ · 永久", th: "🔥 💰 +\(c) ทุกครั้งที่ทำฟองคู่แข่งแตก\n(สูงสุด \(mx) ต่อวัน · วันนี้ \(today)/\(mx)) · ไฟลุกโชนเมื่อชนะ · ถาวร", vi: "🔥 💰 +\(c) mỗi lần làm vỡ bong bóng đối thủ\n(tối đa \(mx) mỗi ngày · hôm nay \(today)/\(mx)) · lửa bùng cháy khi thắng · vĩnh viễn", id: "🔥 💰 +\(c) tiap memecahkan gelembung lawan\n(maks \(mx) sehari · hari ini \(today)/\(mx)) · api berkobar saat menang · permanen", tw: "🔥 每次打爆對手泡泡 💰 +\(c)\n（每天最多 \(mx) · 今天 \(today)/\(mx)）· 獲勝時火焰熊熊 · 永久")
        case .rabbit:
            let today = p.rabbitDay == OnlineService.today() ? p.rabbitCoins : 0
            let mx = Shop.rabbitDailyMax, n = p.winStreak
            let a3 = Shop.rabbit3Coins, a5 = Shop.rabbit5Coins, more = Shop.rabbitMoreCoins
            return tr("🚩 연승할수록 💰 보상!\n· 3연승 +\(a3) · 5연승 +\(a5) · 6연승부터 이길 때마다 +\(more)\n· 지면 연승이 처음부터 (다시 3연승하면 또 +\(a3))\n· 하루 최대 \(mx) (오늘 \(today)/\(mx))\n· 연승 햄스터로 이길 때만 리본이 하나씩, 5연승이면 금빛 리본\n· 랜덤 매칭·점수 걸린 친구 대전·AI 대전 · 지금 \(n)연승",
                      "🚩 Win streaks pay 💰!\n· 3 wins +\(a3) · 5 wins +\(a5) · from 6, +\(more) per win\n· A loss resets the streak (3 again = +\(a3) again)\n· Max \(mx) a day (today \(today)/\(mx))\n· A ribbon per win with the rabbit, golden at 5\n· Random, scored friend & AI matches · streak \(n)",
                      zh: "🚩 连胜越多 💰 越多！\n· 3连胜 +\(a3) · 5连胜 +\(a5) · 6连胜起每胜 +\(more)\n· 输了连胜重来（再3连胜又 +\(a3)）\n· 每天最多 \(mx)（今天 \(today)/\(mx)）\n· 每胜一个蝴蝶结，5连胜变金色\n· 随机匹配、计分好友和 AI 对战 · 当前 \(n) 连胜",
                      hi: "🚩 लगातार जीत पर 💰!\n· 3 जीत +\(a3) · 5 जीत +\(a5) · 6 से हर जीत पर +\(more)\n· हारने पर सिलसिला रीसेट (फिर 3 = फिर +\(a3))\n· दिन में अधिकतम \(mx) (आज \(today)/\(mx))\n· जीत हैम्स्टर के साथ हर जीत पर एक रिबन, 5 पर सुनहरा\n· रैंडम, अंकों वाले दोस्त और AI मैच · सिलसिला \(n)", es: "🚩 ¡Las rachas dan 💰!\n· 3 seguidas +\(a3) · 5 seguidas +\(a5) · desde 6, +\(more) por victoria\n· Perder reinicia la racha\n· Máx. \(mx) al día (hoy \(today)/\(mx))\n· Un lazo por victoria, dorados a las 5 · racha \(n)",
                      fr: "🚩 Les séries rapportent 💰 !\n· 3 victoires +\(a3) · 5 victoires +\(a5) · dès 6, +\(more) par victoire\n· Une défaite remet la série à zéro\n· Max \(mx) par jour (aujourd’hui \(today)/\(mx))\n· Un ruban par victoire, dorés à 5 · série \(n)",
                      ar: "🚩 الانتصارات المتتالية تمنح 💰!\n· 3 انتصارات +\(a3) · 5 انتصارات +\(a5) · من 6، +\(more) لكل فوز\n· الخسارة تعيد السلسلة (3 مجددًا = +\(a3) مجددًا)\n· حتى \(mx) يوميًا (اليوم \(today)/\(mx))\n· شريط مع كل فوز مع هامستر الانتصارات، ذهبي عند 5\n· المباريات العشوائية ومباريات الأصدقاء بنقاط والذكاء الاصطناعي · السلسلة \(n)", de: "🚩 Siegesserien bringen 💰!\n· 3 Siege +\(a3) · 5 Siege +\(a5) · ab 6 +\(more) pro Sieg\n· Eine Niederlage setzt die Serie zurück\n· Max. \(mx) pro Tag (heute \(today)/\(mx))\n· Eine Schleife pro Sieg, golden ab 5 · Serie \(n)",
                      pt: "🚩 Sequências dão 💰!\n· 3 vitórias +\(a3) · 5 vitórias +\(a5) · a partir de 6, +\(more) por vitória\n· Perder zera a sequência\n· Máx. \(mx) por dia (hoje \(today)/\(mx))\n· Um laço por vitória, dourados aos 5 · sequência \(n)",
                      ru: "🚩 Серии побед дают 💰!\n· 3 победы +\(a3) · 5 побед +\(a5) · с 6-й +\(more) за победу\n· Поражение обнуляет серию\n· Макс. \(mx) в день (сегодня \(today)/\(mx))\n· Бантик за победу, золотые на 5 · серия \(n)",
                      ja: "🚩 連勝するほど 💰！\n· 3連勝 +\(a3) · 5連勝 +\(a5) · 6連勝からは勝つたびに +\(more)\n· 負けると連勝はリセット（また3連勝で +\(a3)）\n· 1日最大\(mx)（今日 \(today)/\(mx)）\n· 連勝ごとにリボン、5連勝で金色 · 今\(n)連勝", th: "🚩 ชนะติดต่อกันได้ 💰!\n· 3 ชนะ +\(a3) · 5 ชนะ +\(a5) · ตั้งแต่ 6 ได้ +\(more) ต่อการชนะ\n· แพ้แล้วนับใหม่ (ครบ 3 อีกครั้ง = +\(a3) อีก)\n· สูงสุด \(mx) ต่อวัน (วันนี้ \(today)/\(mx))\n· ได้ริบบิ้นทุกครั้งที่ชนะด้วยกระต่าย เป็นสีทองที่ 5\n· จับคู่สุ่ม แข่งเพื่อนแบบนับแต้ม และ AI · ชนะรวด \(n)", vi: "🚩 Thắng liên tiếp có 💰!\n· 3 trận +\(a3) · 5 trận +\(a5) · từ 6, +\(more) mỗi trận\n· Thua là chuỗi về 0 (đủ 3 lại = +\(a3) lại)\n· Tối đa \(mx) mỗi ngày (hôm nay \(today)/\(mx))\n· Mỗi trận thắng với thỏ được 1 ruy băng, vàng ở trận 5\n· Trận ngẫu nhiên, bạn bè tính điểm & AI · chuỗi \(n)", id: "🚩 Menang beruntun dapat 💰!\n· 3 menang +\(a3) · 5 menang +\(a5) · mulai 6, +\(more) per menang\n· Kalah mengulang beruntun (3 lagi = +\(a3) lagi)\n· Maks \(mx) sehari (hari ini \(today)/\(mx))\n· Pita per menang dengan kelinci, emas di 5\n· Laga acak, teman berpoin & AI · beruntun \(n)", tw: "🚩 連勝越多 💰 越多！\n· 3連勝 +\(a3) · 5連勝 +\(a5) · 6連勝起每勝 +\(more)\n· 輸了連勝重來（再3連勝又 +\(a3)）\n· 每天最多 \(mx)（今天 \(today)/\(mx)）\n· 每勝一個蝴蝶結，5連勝變金色\n· 隨機配對、計分好友和 AI 對戰 · 當前 \(n) 連勝")
        case .knight:
            let used = p.knightDay == OnlineService.today()
            let st: String = used
                ? tr("오늘은 이미 막았어요 (내일 다시 충전)", "already used today (recharges tomorrow)", zh: "今天已使用（明天恢复）", hi: "आज इस्तेमाल हो चुकी (कल फिर मिलेगी)", es: "ya usado hoy",
                     fr: "déjà utilisé aujourd’hui", ar: "استُخدم اليوم (يُشحن غدًا)", de: "heute schon benutzt", pt: "já usado hoje", ru: "сегодня уже использован", ja: "今日はもう使用済み", th: "วันนี้ใช้ไปแล้ว (พรุ่งนี้ชาร์จใหม่)", vi: "hôm nay đã dùng (mai nạp lại)", id: "sudah dipakai hari ini (terisi lagi besok)", tw: "今天已使用（明天恢復）")
                : tr("오늘 방패 준비 완료", "shield ready today", zh: "今天的盾已就绪", hi: "आज ढाल तैयार है", es: "listo hoy",
                     fr: "prêt aujourd’hui", ar: "الدرع جاهز اليوم", de: "heute bereit", pt: "pronto hoje", ru: "сегодня готов", ja: "今日の盾は準備OK", th: "โล่พร้อมใช้วันนี้", vi: "khiên sẵn sàng hôm nay", id: "perisai siap hari ini", tw: "今天的盾已就緒")
            return tr("🛡️ 기사의 방패!\n· 하루 첫 패배는 점수가 안 깎여요 (하루 1번)\n· 랜덤 매칭·점수 걸린 친구 대전 · \(st)\n· 이기는 데는 영향 없음 · 영구",
                      "🛡️ Knight's shield!\n· Your first loss of the day costs no points (once a day)\n· Random & scored friend matches · \(st)\n· No effect on winning · permanent",
                      zh: "🛡️ 骑士之盾！\n· 每天第一次输掉不扣分（每天 1 次）\n· 随机匹配、计分好友对战 · \(st)\n· 不影响胜负 · 永久",
                      hi: "🛡️ नाइट की ढाल!\n· दिन की पहली हार पर अंक नहीं कटते (दिन में एक बार)\n· रैंडम और अंकों वाले दोस्त मैच · \(st)\n· जीत पर कोई असर नहीं · हमेशा के लिए", es: "🛡️ ¡Escudo de caballero!\n· Tu primera derrota del día no resta puntos (1 al día)\n· Partidas aleatorias y con amigos puntuadas · \(st)\n· Permanente",
                      fr: "🛡️ Bouclier du chevalier !\n· Ta première défaite du jour ne coûte aucun point (1/jour)\n· Parties aléatoires et entre amis classées · \(st)\n· Permanent",
                      ar: "🛡️ درع الفارس!\n· أول خسارة في اليوم بلا خسارة نقاط (مرة يوميًا)\n· المباريات العشوائية ومباريات الأصدقاء بنقاط · \(st)\n· لا تأثير على الفوز · دائم", de: "🛡️ Ritterschild!\n· Deine erste Niederlage am Tag kostet keine Punkte (1×/Tag)\n· Zufalls- und gewertete Freundesspiele · \(st)\n· Dauerhaft",
                      pt: "🛡️ Escudo do cavaleiro!\n· Sua primeira derrota do dia não tira pontos (1 por dia)\n· Partidas aleatórias e com amigos valendo pontos · \(st)\n· Permanente",
                      ru: "🛡️ Щит рыцаря!\n· Первое поражение за день без потери очков (1 раз в день)\n· Случайные и рейтинговые матчи с друзьями · \(st)\n· Навсегда",
                      ja: "🛡️ 騎士の盾！\n· その日最初の負けは点数が減らない（1日1回）\n· ランダムマッチ・点数ありのフレンド戦 · \(st)\n· 勝敗には影響なし · 永久", th: "🛡️ โล่อัศวิน!\n· แพ้ครั้งแรกของวันไม่เสียแต้ม (วันละครั้ง)\n· จับคู่สุ่มและแข่งเพื่อนแบบนับแต้ม · \(st)\n· ไม่มีผลต่อการชนะ · ถาวร", vi: "🛡️ Khiên hiệp sĩ!\n· Thua lần đầu trong ngày không mất điểm (mỗi ngày một lần)\n· Trận ngẫu nhiên & đấu bạn bè tính điểm · \(st)\n· Không ảnh hưởng thắng thua · vĩnh viễn", id: "🛡️ Perisai ksatria!\n· Kalah pertama tiap hari tanpa kehilangan poin (sekali sehari)\n· Laga acak & tanding teman berpoin · \(st)\n· Tidak memengaruhi menang · permanen", tw: "🛡️ 騎士之盾！\n· 每天第一次輸掉不扣分（每天 1 次）\n· 隨機配對、計分好友對戰 · \(st)\n· 不影響勝負 · 永久")
        case .morph:
            return tr("🎭 판마다 랜덤 변신!\n· 대전이 시작되면 가진 캐릭터 중 하나로 펑! (변신 햄스터 그대로일 수도)\n· 변신한 캐릭터의 대전 효과도 그대로 (복햄이 💰 · 불꽃 💰 · 연승 리본 · 기사 방패 · 💎 유니콘)\n· 📜 출석 보너스·🧧 세뱃돈은 출석 햄스터·신년 햄스터를 장착해야 받아요\n· 캐릭터를 많이 가질수록 더 재밌어요 · 영구",
                      "🎭 A random transformation every match!\n· At the start, poof! into one of the characters you own (or stays as itself)\n· That character's match effect works too (Lucky 💰 · Fire 💰 · streak ribbons · knight shield · 💎 Unicorn)\n· 📜 The check-in bonus and 🧧 New Year money still need the Check-in or New Year Hamster equipped\n· The more characters you own, the more fun · permanent",
                      zh: "🎭 每局随机变身！\n· 开局时变成你拥有的角色之一（也可能保持原样）\n· 变身角色的对战效果也会生效\n· 📜 签到奖励和 🧧 压岁钱需要装备签到仓鼠或新年仓鼠\n· 角色越多越好玩 · 永久",
                      hi: "🎭 हर मैच में अचानक रूप बदलना!\n· शुरुआत में पूफ़! आपके किसी किरदार में बदल जाता है (या वैसा ही रहता है)\n· उस किरदार का मैच असर भी चलता है (लकी 💰 · आग 💰 · जीत के रिबन · नाइट की ढाल · 💎 यूनिकॉर्न)\n· 📜 हाज़िरी बोनस और 🧧 नववर्ष उपहार के लिए हाज़िरी हैम्स्टर या नववर्ष हैम्स्टर लगा होना ज़रूरी है\n· जितने ज़्यादा किरदार, उतना ज़्यादा मज़ा · हमेशा के लिए", es: "🎭 ¡Transformación aleatoria en cada partida!\n· Al empezar, ¡puf! se convierte en uno de tus personajes\n· El efecto de ese personaje también funciona\n· 📜 El bonus de asistencia y 🧧 el dinero de Año Nuevo requieren el Hámster asistente o el Hámster de Año Nuevo\n· Permanente",
                      fr: "🎭 Transformation aléatoire à chaque partie !\n· Au début, pouf ! il devient un de tes personnages\n· L’effet de ce personnage s’applique aussi\n· 📜 Le bonus de présence et 🧧 l’argent du Nouvel An demandent le Hamster de présence ou le Hamster du Nouvel An\n· Permanent",
                      ar: "🎭 تحوّل عشوائي في كل مباراة!\n· في البداية، بوف! يتحول إلى إحدى الشخصيات التي تملكها (أو يبقى كما هو)\n· يعمل تأثير تلك الشخصية في المباراة أيضًا (الحظ 💰 · النار 💰 · أشرطة الانتصارات · درع الفارس · 💎 وحيد القرن)\n· 📜 مكافأة الحضور و🧧 عيدية رأس السنة لا تزالان تحتاجان هامستر الحضور أو هامستر رأس السنة مجهّزًا\n· كلما زادت شخصياتك زادت المتعة · دائم", de: "🎭 Zufällige Verwandlung in jedem Spiel!\n· Zu Beginn: puff! wird er zu einem deiner Charaktere\n· Dessen Spieleffekt gilt auch\n· 📜 Check-in-Bonus und 🧧 Neujahrsgeld brauchen den Check-in-Hamster bzw. Neujahrshamster\n· Dauerhaft",
                      pt: "🎭 Transformação aleatória a cada partida!\n· No início, puf! vira um dos seus personagens\n· O efeito desse personagem também vale\n· 📜 O bônus de presença e 🧧 o dinheiro de Ano Novo exigem o Hamster da presença ou o Hamster de Ano Novo\n· Permanente",
                      ru: "🎭 Случайное превращение в каждом матче!\n· В начале — пуф! — превращается в одного из ваших персонажей\n· Эффект этого персонажа тоже работает\n· 📜 Бонус за вход и 🧧 новогодние — только с Хомяком-отметкой или Новогодним хомяком\n· Навсегда",
                      ja: "🎭 毎試合ランダムにへんしん！\n· 対戦が始まると持っているキャラのどれかにポン！（そのままのことも）\n· へんしんしたキャラの対戦効果もそのまま\n· 📜 出席ボーナス・🧧 お年玉はしゅっせきハムスター・おしょうがつハムスターを装備したときだけ\n· キャラが多いほど楽しい · 永久", th: "🎭 แปลงร่างสุ่มทุกแมตช์!\n· เริ่มแข่งแล้วปุ๊บ! กลายเป็นตัวละครที่คุณมี (หรืออาจเป็นตัวเดิม)\n· ได้พลังของตัวละครนั้นด้วย (นำโชค 💰 · ไฟ 💰 · ริบบิ้นชนะรวด · โล่อัศวิน · 💎 ยูนิคอร์น)\n· 📜 โบนัสเช็กอินและ 🧧 อั่งเปายังต้องใส่แฮมสเตอร์เช็กอินหรือแฮมสเตอร์ปีใหม่\n· ยิ่งมีตัวละครมาก ยิ่งสนุก · ถาวร", vi: "🎭 Biến hình ngẫu nhiên mỗi trận!\n· Đầu trận, bùm! thành một nhân vật bạn có (hoặc giữ nguyên)\n· Hiệu ứng trận của nhân vật đó cũng có (May mắn 💰 · Lửa 💰 · ruy băng chuỗi thắng · khiên hiệp sĩ · 💎 Kỳ lân)\n· 📜 Thưởng điểm danh và 🧧 lì xì vẫn cần trang bị Hamster điểm danh hoặc Hamster năm mới\n· Càng nhiều nhân vật càng vui · vĩnh viễn", id: "🎭 Berubah acak tiap laga!\n· Saat mulai, puf! jadi salah satu karakter milikmu (atau tetap seperti semula)\n· Efek laga karakter itu ikut berlaku (Hoki 💰 · Api 💰 · pita beruntun · perisai ksatria · 💎 Unicorn)\n· 📜 Bonus absen dan 🧧 angpau tetap perlu memakai Hamster Absen atau Hamster Tahun Baru\n· Makin banyak karakter, makin seru · permanen", tw: "🎭 每局隨機變身！\n· 開局時變成你擁有的角色之一（也可能保持原樣）\n· 變身角色的對戰效果也會生效\n· 📜 簽到獎勵和 🧧 壓歲錢需要裝備簽到倉鼠或新年倉鼠\n· 角色越多越好玩 · 永久")
        case .treasure:
            return CharText.treasureDesc(Shop.treasureChancePct, Shop.treasureDailyMax,
                                         p.treasureDay == OnlineService.today() ? p.treasureCount : 0)
        case .oracle:
            return CharText.oracleDesc
        case .santa:
            return LimitedText.santaDesc(Shop.santaFirstWinCoins, Shop.santaWinCoins, Shop.santaDailyMax,
                                         p.santaDay == OnlineService.today() ? p.santaCoins : 0)
        case .newYear:
            return LimitedText.newYearDesc(Shop.newYearMin, Shop.newYearMax, Shop.newYearJackpotPct)
        case .crown:
            return PremiumText.crownDesc(Shop.crownFirstWinCoins, Shop.crownWinCoins, Shop.crownDailyMax,
                                         p.crownDay == OnlineService.today() ? p.crownCoins : 0)
        case .space:
            return PremiumText.spaceDesc(Shop.spaceStarsRandom, Shop.spaceStarsFriend, Shop.spaceStarsPerPotion, Shop.spaceDailyPotions,
                                         p.spaceStars, p.spaceDay == OnlineService.today() ? p.spacePotions : 0)
        case .pirate:
            return PremiumText.pirateDesc(Shop.pirateWinCoins, Shop.pirateBigCoins, Shop.pirateDailyMax,
                                          p.pirateDay == OnlineService.today() ? p.pirateCoins : 0,
                                          Shop.pirateMapStreak, Shop.pirateMapCoins, Shop.pirateMapDaily, p.pirateStreak)
        case .strayCat:
            return CatText.strayDesc(Shop.strayLossCoins, Shop.strayDailyMax, p.strayDay == OnlineService.today() ? p.strayCoins : 0)
        case .ninjaCat:
            return CatText.ninjaDesc(Shop.ninjaQuickSec, Shop.ninjaDailyMax, p.ninjaDay == OnlineService.today() ? p.ninjaCoins : 0, Shop.ninjaRevealSec)
        case .spyCat:
            return CatText.spyDesc(p.spyLoot.map { $0.label }.joined(separator: " + "))
        case .yarnCat:
            return NewCatText.yarnDesc(Shop.yarnSplitCoins, Shop.yarnDailyMax, p.yarnDay == OnlineService.today() ? p.yarnCoins : 0)
        case .boxCat:
            return NewCatText.boxDesc(Shop.boxSavePct, Shop.boxDailyMax, p.boxDay == OnlineService.today() ? p.boxSaves : 0)
        case .nightCat:
            return NewCatText.nightDesc(Shop.nightWinCoins, Shop.nightDailyMax, p.nightDay == OnlineService.today() ? p.nightCoins : 0,
                                        Shop.nightFrom, Shop.nightUntil)
        case .nineCat:
            return NewCatText.nineDesc(Shop.nineLives, OnlineService.livesLeft(p))
        case .twin:
            let picks = Shop.twinFx(p.twinPick, owned: p.skins, score: p.score)
            return CharText.twinDesc(picks.isEmpty ? CharText.twinNone : picks.map { $0.label }.joined(separator: " + "))
        default:
            return tr("✨ 영구 스킨 · 효과 없음", "✨ Permanent skin · no effect", zh: "✨ 永久皮肤 · 无效果", hi: "✨ हमेशा की स्किन · कोई असर नहीं", es: "✨ Aspecto permanente · sin efecto", fr: "✨ Skin permanent · aucun effet", ar: "✨ مظهر دائم · بلا تأثير", de: "✨ Dauerhafter Skin · kein Effekt", pt: "✨ Skin permanente · sem efeito", ru: "✨ Навсегда · без эффекта", ja: "✨ 永久スキン · 効果なし", th: "✨ สกินถาวร · ไม่มีผล", vi: "✨ Skin vĩnh viễn · không có hiệu ứng", id: "✨ Skin permanen · tanpa efek", tw: "✨ 永久造型 · 無效果")
        }
    }

    /// 스킨 카드 설명: 효과 설명 + 맞은 방울 흔적
    static func skinCardDesc(_ a: Animal, _ p: Profile) -> String {
        let base: String = [.octopus, .penguin, .panda, .dragon, .rabbit, .knight, .morph, .treasure, .oracle, .twin, .santa, .newYear, .crown, .space, .pirate, .strayCat, .ninjaCat, .spyCat, .yarnCat, .boxCat, .nightCat, .nineCat, .pinkCat, .blackCat, .snowHamster, .goldHamster, .traitorCat].contains(a) ? Self.specialDesc(a, p) : a.lucky ? Self.luckyDesc(p) : tr("✨ 영구 스킨 · 효과 없음", "✨ Permanent skin · no effect", zh: "✨ 永久皮肤 · 无效果", hi: "✨ हमेशा की स्किन · कोई असर नहीं", es: "✨ Aspecto permanente · sin efecto",
                                 fr: "✨ Skin permanent · aucun effet", ar: "✨ مظهر دائم · بلا تأثير", de: "✨ Dauerhafter Skin · kein Effekt", pt: "✨ Skin permanente · sem efeito",
                                 ru: "✨ Навсегда · без эффекта", ja: "✨ 永久スキン · 効果なし", th: "✨ สกินถาวร · ไม่มีผล", vi: "✨ Skin vĩnh viễn · không có hiệu ứng", id: "✨ Skin permanen · tanpa efek", tw: "✨ 永久造型 · 無效果")
        return base + "\n" + markDesc(a)
    }

    /// 🦄 계급 캐릭터 효과 설명 (상점 카드 · 로비 내 캐릭터 팝업)
    static func unicornDesc(_ a: Animal, _ p: Profile) -> String {
        let today = p.unicornDay == OnlineService.today() ? p.unicornCoins : 0
        let c = Shop.unicornWinCoins, mx = Shop.unicornDailyMax, mn = a.rankMin
        return tr("🌈 무지개 축복!\n· 이길 때마다 💰 +\(c) (하루 최대 \(mx) · 오늘 \(today)/\(mx))\n· 매칭되면 상대에게 \"다이아 전용 유니콘 등장!\"\n· 랭킹에서 닉네임이 무지개색 · 이기면 무지개와 별 폭죽\n· 판매하지 않아요: 💎 다이아 계급(\(mn)점)부터 무료로 장착\n· 랜덤 매칭·점수 걸린 친구 대전만",
                      "🌈 Rainbow blessing!\n· 💰 +\(c) per win (max \(mx) a day · today \(today)/\(mx))\n· Rivals see \"A Diamond-only Unicorn appears!\"\n· Rainbow name on the leaderboard · rainbow & star fireworks when you win\n· Not for sale: free from 💎 Diamond (\(mn) pts)\n· Random & scored friend matches",
                      zh: "🌈 彩虹祝福！\n· 每胜 💰 +\(c)（每天最多 \(mx) · 今天 \(today)/\(mx)）\n· 匹配时对手会看到“钻石专属独角兽登场！”\n· 排行榜上名字变彩虹色\n· 非卖品：💎 钻石（\(mn) 分）起免费装备",
                      hi: "🌈 इंद्रधनुषी आशीर्वाद!\n· हर जीत पर 💰 +\(c) (दिन में अधिकतम \(mx) · आज \(today)/\(mx))\n· विरोधी को दिखेगा \"सिर्फ़ डायमंड वाला यूनिकॉर्न आया!\"\n· लीडरबोर्ड पर इंद्रधनुषी नाम · जीतने पर इंद्रधनुष और तारों की आतिशबाज़ी\n· बिक्री के लिए नहीं: 💎 डायमंड (\(mn) अंक) से मुफ़्त\n· रैंडम और अंकों वाले दोस्त मैच", es: "🌈 ¡Bendición arcoíris!\n· 💰 +\(c) por victoria (máx. \(mx) al día · hoy \(today)/\(mx))\n· Tu rival verá el aviso del unicornio\n· Nombre arcoíris en la clasificación\n· No se vende: gratis desde 💎 Diamante (\(mn) pts)",
                      fr: "🌈 Bénédiction arc-en-ciel !\n· 💰 +\(c) par victoire (max \(mx) par jour · aujourd’hui \(today)/\(mx))\n· L’adversaire voit l’arrivée de la licorne\n· Pseudo arc-en-ciel au classement\n· Pas à vendre : gratuit dès 💎 Diamant (\(mn) pts)",
                      ar: "🌈 بركة قوس قزح!\n· 💰 +\(c) لكل فوز (حتى \(mx) يوميًا · اليوم \(today)/\(mx))\n· يرى الخصوم \"ظهر وحيد القرن الخاص بالماس!\"\n· اسم بألوان قوس قزح في لوحة المتصدرين · ألعاب نارية من قوس قزح ونجوم عند الفوز\n· ليس للبيع: مجاني من رتبة 💎 الماس (\(mn) نقطة)\n· المباريات العشوائية ومباريات الأصدقاء بنقاط", de: "🌈 Regenbogensegen!\n· 💰 +\(c) pro Sieg (max. \(mx) pro Tag · heute \(today)/\(mx))\n· Gegner sehen: Diamant-Einhorn erscheint\n· Regenbogenname in der Bestenliste\n· Nicht käuflich: gratis ab 💎 Diamant (\(mn) Pkt)",
                      pt: "🌈 Bênção arco-íris!\n· 💰 +\(c) por vitória (máx. \(mx) por dia · hoje \(today)/\(mx))\n· O rival vê o aviso do unicórnio\n· Nome arco-íris no ranking\n· Não vende: grátis a partir de 💎 Diamante (\(mn) pts)",
                      ru: "🌈 Радужное благословение!\n· 💰 +\(c) за победу (макс. \(mx) в день · сегодня \(today)/\(mx))\n· Соперник увидит появление единорога\n· Радужное имя в рейтинге\n· Не продаётся: бесплатно с 💎 Алмаза (\(mn) очк.)",
                      ja: "🌈 にじの祝福！\n· 勝つたびに 💰 +\(c)（1日最大\(mx) · 今日 \(today)/\(mx)）\n· マッチすると相手に「ダイヤ専用ユニコーン登場！」\n· ランキングで名前が虹色\n· 非売品：💎 ダイヤ（\(mn)点）から無料で装備", th: "🌈 พรสายรุ้ง!\n· 💰 +\(c) ต่อการชนะ (สูงสุด \(mx) ต่อวัน · วันนี้ \(today)/\(mx))\n· คู่แข่งจะเห็น \"ยูนิคอร์นเฉพาะระดับเพชรปรากฏ!\"\n· ชื่อสีรุ้งในกระดานอันดับ · พลุรุ้งและดาวเมื่อชนะ\n· ไม่ขาย: ฟรีตั้งแต่ 💎 เพชร (\(mn) แต้ม)\n· จับคู่สุ่มและแข่งเพื่อนแบบนับแต้ม", vi: "🌈 Phước lành cầu vồng!\n· 💰 +\(c) mỗi trận thắng (tối đa \(mx) mỗi ngày · hôm nay \(today)/\(mx))\n· Đối thủ thấy \"Kỳ lân chỉ dành cho Kim cương xuất hiện!\"\n· Tên cầu vồng trên bảng xếp hạng · pháo hoa cầu vồng & sao khi thắng\n· Không bán: miễn phí từ 💎 Kim cương (\(mn) điểm)\n· Trận ngẫu nhiên & đấu bạn bè tính điểm", id: "🌈 Berkah pelangi!\n· 💰 +\(c) per menang (maks \(mx) sehari · hari ini \(today)/\(mx))\n· Lawan melihat \"Unicorn khusus Berlian muncul!\"\n· Nama pelangi di papan peringkat · kembang api pelangi & bintang saat menang\n· Tidak dijual: gratis mulai 💎 Berlian (\(mn) poin)\n· Laga acak & tanding teman berpoin", tw: "🌈 彩虹祝福！\n· 每勝 💰 +\(c)（每天最多 \(mx) · 今天 \(today)/\(mx)）\n· 配對時對手會看到「鑽石專屬獨角獸登場！」\n· 排行榜上名字變彩虹色\n· 非賣品：💎 鑽石（\(mn) 分）起免費裝備")
    }

    /// 🦄 계급 캐릭터: 팔지 않고 다이아 계급이면 무료로 장착
    private func rankCard(_ a: Animal, _ p: Profile) -> some View {
        let unlocked = p.score >= a.rankMin
        let on = p.equipped == a
        let need = a.rankMin - p.score
        let owned: String = on ? tr("✅ 장착 중", "✅ Equipped", zh: "✅ 已装备", hi: "✅ लगाया हुआ", es: "✅ Equipado", fr: "✅ Équipé", ar: "✅ مُجهَّز", de: "✅ Ausgerüstet", pt: "✅ Equipado", ru: "✅ Надето", ja: "✅ 装備中", th: "✅ ใส่อยู่", vi: "✅ Đang dùng", id: "✅ Dipakai", tw: "✅ 已裝備")
            : unlocked ? tr("💎 해금됨", "💎 Unlocked", zh: "💎 已解锁", hi: "💎 खुल गया", es: "💎 Desbloqueado", fr: "💎 Débloqué", ar: "💎 مفتوح", de: "💎 Freigeschaltet", pt: "💎 Desbloqueado", ru: "💎 Открыто", ja: "💎 解放済み", th: "💎 ปลดล็อกแล้ว", vi: "💎 Đã mở khóa", id: "💎 Terbuka", tw: "💎 已解鎖")
            : tr("🔒 앞으로 \(need)점", "🔒 \(need) pts to go", zh: "🔒 还差 \(need) 分", hi: "🔒 \(need) अंक बाकी", es: "🔒 Faltan \(need) pts", fr: "🔒 Encore \(need) pts",
                 ar: "🔒 باقي \(need) نقطة", de: "🔒 Noch \(need) Pkt", pt: "🔒 Faltam \(need) pts", ru: "🔒 Ещё \(need) очк.", ja: "🔒 あと\(need)点", th: "🔒 อีก \(need) แต้ม", vi: "🔒 Còn \(need) điểm", id: "🔒 Kurang \(need) poin", tw: "🔒 還差 \(need) 分")
        let desc = Self.unicornDesc(a, p)
        return shopCard(title: a.label, desc: desc + "\n" + markDesc(a), price: nil, owned: owned,
                        art: AnyView(Critter(side: .hamster, skin: a, happy: on).frame(width: 84, height: 84).opacity(unlocked ? 1 : 0.55))) {
            if on {
                outlineButton(t("장착 해제")) { Task { await online.equip(nil) } }
            } else {
                Button { Task { await online.equip(a) } } label: {
                    Text(unlocked ? t("장착하기") : "🔒").font(.system(size: 14, weight: .bold)).foregroundColor(.white)
                        .padding(.horizontal, 12).padding(.vertical, 8)
                        .background(Capsule().fill(UiColor.accent.opacity(unlocked ? 1 : 0.4)))
                }
                .disabled(online.busy || !unlocked)
            }
        }
    }

    /// 💰 복냥이 설명: 확률·하루 최대를 숫자 그대로 (확률 정보 공개) + 오늘 받은 양
    static func luckyDesc(_ p: Profile) -> String {
        let today = p.luckyDay == OnlineService.today() ? p.luckyCoins : 0
        let pct = Shop.luckyChancePct, mx = Shop.luckyDailyMax
        return tr("💰 상대를 공격할 때마다 \(pct)% 확률로 상점 포인트 +1\n(하루 최대 \(mx) · 오늘 \(today)/\(mx)) · 이기면 금화 폭죽 · 영구 캐릭터",
                  "💰 Each attack has a \(pct)% chance to give +1 shop point\n(max \(mx) a day · today \(today)/\(mx)) · gold-coin fireworks when you win · permanent",
                  zh: "💰 每次攻击有 \(pct)% 概率获得 1 商店积分\n（每天最多 \(mx) · 今天 \(today)/\(mx)）· 获胜时金币烟花 · 永久",
                  hi: "💰 हर हमले पर \(pct)% संभावना कि +1 शॉप पॉइंट मिले\n(दिन में अधिकतम \(mx) · आज \(today)/\(mx)) · जीतने पर सोने के सिक्कों की आतिशबाज़ी · हमेशा के लिए", es: "💰 Cada ataque tiene un \(pct)% de dar +1 punto de tienda\n(máx. \(mx) al día · hoy \(today)/\(mx)) · fuegos de monedas de oro al ganar · permanente",
                  fr: "💰 Chaque attaque a \(pct)% de chances de donner +1 point boutique\n(max \(mx) par jour · aujourd’hui \(today)/\(mx)) · feux de pièces d’or à la victoire · permanent",
                  ar: "💰 لكل هجوم فرصة \(pct)% لمنح +1 من نقاط المتجر\n(حتى \(mx) يوميًا · اليوم \(today)/\(mx)) · ألعاب نارية بعملات ذهبية عند الفوز · دائم", de: "💰 Jeder Angriff: \(pct)% Chance auf +1 Shop-Punkt\n(max. \(mx) pro Tag · heute \(today)/\(mx)) · Goldmünzen-Feuerwerk beim Sieg · dauerhaft",
                  pt: "💰 Cada ataque tem \(pct)% de chance de dar +1 ponto da loja\n(máx. \(mx) por dia · hoje \(today)/\(mx)) · fogos de moedas de ouro ao vencer · permanente",
                  ru: "💰 Каждая атака: \(pct)% шанс +1 очко магазина\n(макс. \(mx) в день · сегодня \(today)/\(mx)) · салют из золотых монет при победе · навсегда",
                  ja: "💰 攻撃するたびに\(pct)%の確率でショップポイント+1\n（1日最大\(mx) · 今日 \(today)/\(mx)）· 勝つと金貨の花火 · 永久", th: "💰 ทุกการโจมตีมีโอกาส \(pct)% ได้ +1 แต้มร้านค้า\n(สูงสุด \(mx) ต่อวัน · วันนี้ \(today)/\(mx)) · พลุเหรียญทองเมื่อชนะ · ถาวร", vi: "💰 Mỗi đòn tấn công có \(pct)% cơ hội được +1 điểm cửa hàng\n(tối đa \(mx) mỗi ngày · hôm nay \(today)/\(mx)) · pháo hoa đồng vàng khi thắng · vĩnh viễn", id: "💰 Tiap serangan berpeluang \(pct)% memberi +1 poin toko\n(maks \(mx) sehari · hari ini \(today)/\(mx)) · kembang api koin emas saat menang · permanen", tw: "💰 每次攻擊有 \(pct)% 概率獲得 1 商店積分\n（每天最多 \(mx) · 今天 \(today)/\(mx)）· 獲勝時金幣煙火 · 永久")
    }

    /// 🌈 땅: 최종 목표. 점수로만 (💰 상점 포인트는 결제로 살 수 있어서 못 씀), 한 번만
    private func landCard(_ p: Profile) -> some View {
        let price = Shop.landPrice
        return shopCard(title: tr("🌈 땅", "🌈 Land", zh: "🌈 土地", hi: "🌈 ज़मीन", es: "🌈 Tierra", fr: "🌈 Terre", ar: "🌈 الأرض", de: "🌈 Land", pt: "🌈 Terra", ru: "🌈 Земля", ja: "🌈 土地", th: "🌈 ดินแดน", vi: "🌈 Vùng đất", id: "🌈 Lahan", tw: "🌈 土地"),
                        desc: tr("고양이 왕국 한가운데의 작은 땅 한 조각.\n이걸 사면… 독립을?!\n🎮 게임으로 모은 점수로만 살 수 있어요 (💰 상점 포인트 사용 불가)",
                                 "A small patch of land in the middle of the Cat Kingdom.\nIf you buy it… independence?!\n🎮 Score earned in games only (💰 shop points can't be used)",
                                 zh: "猫咪王国正中央的一小块土地。\n买下它……就能独立？！\n🎮 只能用游戏赢得的分数购买（不能用 💰 商店积分）",
                                 hi: "बिल्ली राज्य के बीचों-बीच ज़मीन का एक छोटा टुकड़ा।\nअगर इसे खरीद लें… तो आज़ादी?!\n🎮 सिर्फ़ गेम में कमाया स्कोर (💰 शॉप पॉइंट नहीं चलेंगे)", es: "Un pequeño terreno en medio del Reino Gatuno.\nSi lo compras… ¿independencia?!\n🎮 Solo con puntos ganados en partidas (no valen 💰 puntos de tienda)", fr: "Un petit bout de terre au milieu du Royaume des chats.\nSi tu l’achètes… l’indépendance ?!\n🎮 Seulement avec le score gagné en jeu (pas de 💰 points boutique)", ar: "قطعة أرض صغيرة في قلب مملكة القطط.\nإن اشتريتها… استقلال؟!\n🎮 بالنقاط المكتسبة من المباريات فقط (لا تُقبل 💰 نقاط المتجر)", de: "Ein kleines Stück Land mitten im Katzenreich.\nWenn du es kaufst … Unabhängigkeit?!\n🎮 Nur mit im Spiel verdienten Punkten (keine 💰 Shop-Punkte)", pt: "Um pedacinho de terra no meio do Reino dos Gatos.\nSe você comprar… independência?!\n🎮 Só com pontos ganhos em partidas (💰 pontos da loja não valem)", ru: "Маленький участок земли посреди Кошачьего королевства.\nКупите его… и независимость?!\n🎮 Только за очки из игр (💰 очки магазина не подходят)", ja: "ネコ王国のまんなかにある小さな土地。\nこれを買えば…独立！？\n🎮 ゲームで集めたスコアだけで買えます（💰 ショップポイントは使えません）", th: "ผืนดินเล็กๆ กลางอาณาจักรแมว\nถ้าซื้อได้… อิสรภาพ?!\n🎮 ใช้ได้แค่คะแนนจากเกม (ใช้ 💰 แต้มร้านค้าไม่ได้)", vi: "Một mảnh đất nhỏ giữa Vương quốc Mèo.\nNếu mua được… độc lập?!\n🎮 Chỉ dùng điểm kiếm từ trận (không dùng 💰 điểm cửa hàng)", id: "Sepetak lahan kecil di tengah Kerajaan Kucing.\nKalau dibeli… merdeka?!\n🎮 Hanya skor dari laga (💰 poin toko tidak bisa dipakai)", tw: "貓咪王國正中央的一小塊土地。\n買下它……就能獨立？！\n🎮 只能用遊戲贏得的分數購買（不能用 💰 商店積分）")
                            + "\n" + tr("🌾 매일 출석 때 💰 +\(Shop.landHarvestCoins) 수확 · 🚩 공격하면 무지개 깃발 · 🏳️ 대전 입장 연출",
                                        "🌾 💰 +\(Shop.landHarvestCoins) harvest every check-in · 🚩 rainbow flag on attacks · 🏳️ battle entrance",
                                        zh: "🌾 每天签到收获 💰 +\(Shop.landHarvestCoins) · 🚩 攻击时插上彩虹旗 · 🏳️ 对战入场特效",
                                        hi: "🌾 हर हाज़िरी पर 💰 +\(Shop.landHarvestCoins) फ़सल · 🚩 हमले पर इंद्रधनुषी झंडा · 🏳️ मुकाबले में खास एंट्री", es: "🌾 Cosecha 💰 +\(Shop.landHarvestCoins) en cada asistencia · 🚩 bandera arcoíris al atacar · 🏳️ entrada a la batalla", fr: "🌾 Récolte 💰 +\(Shop.landHarvestCoins) à chaque présence · 🚩 drapeau arc-en-ciel en attaque · 🏳️ entrée en combat", ar: "🌾 حصاد 💰 +\(Shop.landHarvestCoins) مع كل تسجيل حضور · 🚩 علم قوس قزح عند الهجوم · 🏳️ دخول مميز للمباراة", de: "🌾 Ernte 💰 +\(Shop.landHarvestCoins) bei jedem Check-in · 🚩 Regenbogenflagge beim Angriff · 🏳️ Auftritt zum Duellstart", pt: "🌾 Colheita 💰 +\(Shop.landHarvestCoins) a cada presença · 🚩 bandeira arco-íris ao atacar · 🏳️ entrada na batalha", ru: "🌾 Урожай 💰 +\(Shop.landHarvestCoins) за каждую отметку · 🚩 радужный флаг при атаке · 🏳️ выход на бой", ja: "🌾 毎日の出席で 💰 +\(Shop.landHarvestCoins) 収穫 · 🚩 攻撃で虹の旗 · 🏳️ 対戦入場演出", th: "🌾 💰 +\(Shop.landHarvestCoins) ทุกครั้งที่เช็กอิน · 🚩 ธงสายรุ้งเมื่อโจมตี · 🏳️ ฉากเข้าแข่ง", vi: "🌾 💰 +\(Shop.landHarvestCoins) mỗi lần điểm danh · 🚩 cờ cầu vồng khi tấn công · 🏳️ màn ra sân", id: "🌾 💰 +\(Shop.landHarvestCoins) panen tiap absen · 🚩 bendera pelangi saat menyerang · 🏳️ pintu masuk laga", tw: "🌾 每天簽到收穫 💰 +\(Shop.landHarvestCoins) · 🚩 攻擊時插上彩虹旗 · 🏳️ 對戰入場特效"),
                        price: price,
                        owned: p.land ? tr("🌈 우리 땅!", "🌈 Ours!", zh: "🌈 我们的土地！", hi: "🌈 हमारी है!", es: "🌈 ¡Es nuestra!", fr: "🌈 À nous !", ar: "🌈 أرضنا!", de: "🌈 Unser!", pt: "🌈 É nossa!", ru: "🌈 Наша!", ja: "🌈 ぼくらの土地！", th: "🌈 ของเรา!", vi: "🌈 Của ta!", id: "🌈 Milik kita!", tw: "🌈 我們的土地！") : nil,
                        art: AnyView(LandArt())) {
            if p.land {
                Button { online.landEnding = true } label: {
                    Text(tr("엔딩 다시 보기", "Watch the ending again", zh: "再看一次结局", hi: "अंत फिर से देखें", es: "Ver el final otra vez", fr: "Revoir la fin", ar: "شاهد النهاية مجددًا", de: "Ende noch mal ansehen", pt: "Ver o final de novo", ru: "Посмотреть финал снова", ja: "エンディングをもう一度", th: "ดูฉากจบอีกครั้ง", vi: "Xem lại đoạn kết", id: "Tonton ending lagi", tw: "再看一次結局"))
                        .font(.system(size: 14, weight: .bold)).foregroundColor(.white)
                        .padding(.horizontal, 12).padding(.vertical, 8)
                        .background(Capsule().fill(UiColor.accent))
                }
            } else {
                let can = p.score >= price
                Button { confirm = ("LAND", tr("땅", "Land", zh: "土地", hi: "ज़मीन", es: "Tierra", fr: "Terre", ar: "الأرض", de: "Land", pt: "Terra", ru: "Земля", ja: "土地", th: "ดินแดน", vi: "Vùng đất", id: "Lahan", tw: "土地"), price, 1) } label: {
                    Text(can ? tr("점수 \(price)점에 사기", "Buy for \(price) score", zh: "用 \(price) 分购买", hi: "\(price) स्कोर में खरीदें", es: "Comprar por \(price) puntos", fr: "Acheter pour \(price) de score", ar: "اشترِ مقابل \(price) نقطة", de: "Für \(price) Punkte kaufen", pt: "Comprar por \(price) pontos", ru: "Купить за \(price) очков", ja: "スコア\(price)点で買う", th: "ซื้อด้วยคะแนน \(price)", vi: "Mua bằng \(price) điểm hạng", id: "Beli dengan \(price) skor", tw: "用 \(price) 分購買")
                             : tr("\(price - p.score)점 더 모아요", "\(price - p.score) more to go", zh: "还差 \(price - p.score) 分", hi: "\(price - p.score) और चाहिए", es: "Faltan \(price - p.score)", fr: "Encore \(price - p.score)", ar: "باقي \(price - p.score)", de: "Noch \(price - p.score)", pt: "Faltam \(price - p.score)", ru: "Осталось \(price - p.score)", ja: "あと\(price - p.score)点", th: "อีก \(price - p.score)", vi: "Còn \(price - p.score) nữa", id: "Kurang \(price - p.score) lagi", tw: "還差 \(price - p.score) 分"))
                        .font(.system(size: 14, weight: .bold)).foregroundColor(.white)
                        .lineLimit(1).minimumScaleFactor(0.7)
                        .padding(.horizontal, 12).padding(.vertical, 8)
                        .background(Capsule().fill(UiColor.primary.opacity(can ? 1 : 0.4)))
                }
                .disabled(online.busy || !can)
            }
        }
    }

    private func buyButton(_ item: String, _ label: String, _ price: Int, _ p: Profile, enabled: Bool = true) -> some View {
        let ok = enabled && p.score + p.coins >= price
        return Button { confirm = (item, label, price, 1) } label: {
            Text(tf("{0}점에 사기", price)).font(.system(size: 14, weight: .bold)).foregroundColor(.white)
                .lineLimit(1).minimumScaleFactor(0.7)
                .padding(.horizontal, 12).padding(.vertical, 8)
                .background(Capsule().fill(UiColor.primary.opacity(ok ? 1 : 0.4)))
        }
        .disabled(online.busy || !ok)
    }

    /// ⏳ "판매 종료까지 3일 5시간" (기간이 지났으면 판매 종료 안내)
    private func limitedLine(_ a: Animal, _ now: Date) -> String {
        guard let until = a.saleUntil() else { return "" }
        if !a.onSale(now) { return "⏳ " + LimitedText.ended }
        let mins = max(1, Int(until.timeIntervalSince(now) / 60))
        let d = mins / (24 * 60), h = (mins / 60) % 24, m = mins % 60
        if d > 0 { return "⏳ " + LimitedText.leftDays(d, h) }
        if h > 0 { return "⏳ " + LimitedText.leftHours(h, m) }
        return "⏳ " + LimitedText.leftMinutes(m)
    }

    /// 묶음 할인 버튼들: "1개 · 50점", "3개 · 135점 🔥−10%" … 두 개씩 한 줄
    private func bundleButtons(_ item: String, _ label: String, _ p: Profile) -> some View {
        let list = Shop.bundles(item)
        let unit = list.first?.price ?? 1
        let rows: [[(qty: Int, price: Int)]] = stride(from: 0, to: list.count, by: 2).map { Array(list[$0..<min($0 + 2, list.count)]) }
        return VStack(alignment: .leading, spacing: 6) {
            ForEach(0..<rows.count, id: \.self) { r in
                HStack(spacing: 6) {
                    ForEach(0..<rows[r].count, id: \.self) { k in
                        bundleButton(item, label, rows[r][k].qty, rows[r][k].price, unit, p)
                    }
                }
            }
        }
    }

    private func bundleButton(_ item: String, _ label: String, _ qty: Int, _ price: Int, _ unit: Int, _ p: Profile) -> some View {
        let off = 100 - price * 100 / (unit * qty)
        let canBuy = p.score + p.coins >= price
        // 글자 크기를 키운 폰에서도 잘리지 않게: 개수 / 가격 / 할인을 줄을 나눠 표시
        let title = tr("\(qty)개", "×\(qty)", zh: "\(qty) 个", hi: "×\(qty)", es: "×\(qty)", fr: "×\(qty)", ar: "×\(qty)", de: "×\(qty)", pt: "×\(qty)", ru: "×\(qty)", ja: "\(qty)個", th: "×\(qty)", vi: "×\(qty)", id: "×\(qty)", tw: "\(qty) 個")
        let cost = tr("\(price)점", "\(price) pts", zh: "\(price) 分", hi: "\(price) अंक", es: "\(price) pts", fr: "\(price) pts", ar: "\(price) نقطة", de: "\(price) Pkt", pt: "\(price) pts", ru: "\(price) очк.", ja: "\(price)点", th: "\(price) แต้ม", vi: "\(price) điểm", id: "\(price) poin", tw: "\(price) 分")
        return Button { confirm = (item, qty == 1 ? label : "\(label) ×\(qty)", price, qty) } label: {
            VStack(spacing: 1) {
                Text(title).font(.system(size: 14, weight: .black)).lineLimit(1).minimumScaleFactor(0.7)
                Text(cost).font(.system(size: 13, weight: .bold)).lineLimit(1).minimumScaleFactor(0.7)
                if off > 0 {
                    Text("🔥 −\(off)%").font(.system(size: 11, weight: .black)).foregroundColor(UiColor.gold)
                }
            }
            .foregroundColor(.white)
            .frame(maxWidth: .infinity, minHeight: 40)
            .padding(.horizontal, 6).padding(.vertical, 4)
            .background(RoundedRectangle(cornerRadius: 14).fill((qty == 1 ? UiColor.primary : UiColor.accent).opacity(canBuy ? 1 : 0.4)))
        }
        .disabled(online.busy || !canBuy)
    }

    @ViewBuilder
    private func boostButtons(_ p: Profile) -> some View {
        bundleButtons("BOOST", t("×3 부스터"), p)
        if p.boosts > 0 {
            outlineButton(p.boostOn ? t("끄기") : t("켜기")) { Task { await online.setBoost(!p.boostOn) } }
        }
    }

    private func outlineButton(_ label: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label).font(.system(size: 14)).foregroundColor(UiColor.text).lineLimit(1).fixedSize()
                .padding(.horizontal, 12).padding(.vertical, 8)
                .overlay(Capsule().stroke(UiColor.text.opacity(0.4)))
        }
        .disabled(online.busy)
    }

    private func shopCard<A: View>(title: String, lead: String? = nil, desc: String, price: Int?, owned: String?, art: AnyView, @ViewBuilder action: () -> A) -> some View {
        card {
            HStack(alignment: .center, spacing: 12) {
                art
                    .frame(width: 96, height: 96)
                    .background(RoundedRectangle(cornerRadius: 24).fill(UiColor.bgTop))
                VStack(alignment: .leading, spacing: 4) {
                    HStack(spacing: 6) {
                        Text(title).font(.system(size: 20, weight: .black)).foregroundColor(UiColor.text).lineLimit(1).minimumScaleFactor(0.7)
                        if let price {
                            Text(pts(price)).font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.primaryDark).lineLimit(1).fixedSize()
                        }
                    }
                    // ⏳ 기간 한정 남은 판매 기간은 굵게 강조
                    if let lead, !lead.isEmpty {
                        Text(lead).font(.system(size: 14, weight: .black)).foregroundColor(UiColor.text).fixedSize(horizontal: false, vertical: true)
                    }
                    Text(desc).font(.system(size: 13)).foregroundColor(UiColor.text.opacity(0.8)).fixedSize(horizontal: false, vertical: true)
                    if let owned {
                        Text(owned).font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent)
                    }
                    action().padding(.top, 4)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }
}

/// 둥근 카드 (로비·상점 공통)
func card<C: View>(@ViewBuilder _ content: () -> C) -> some View {
    VStack(spacing: 8) { content() }
        .padding(16)
        .frame(maxWidth: .infinity)
        .background(RoundedRectangle(cornerRadius: 24).fill(UiColor.card))
        .shadow(color: .black.opacity(0.06), radius: 3, y: 1)
}

/// 하트 모양 병에 담긴 부활물약 (흔들흔들 + 반짝)
struct PotionArt: View {
    var body: some View {
        TimelineView(.animation) { tl in
            let time = tl.date.timeIntervalSinceReferenceDate
            let wobble = sin(time * 2 * .pi / 1.8) * 5
            let tw = (time / 1.2).truncatingRemainder(dividingBy: 1)
            Canvas { ctx, size in
                let w = size.width, h = size.height
                let c = CGPoint(x: w / 2, y: h * 0.6)
                let r = w * 0.3
                ctx.fill(Path(CGRect(x: w * 0.42, y: h * 0.18, width: w * 0.16, height: h * 0.2)), with: .color(Color(hex: 0xE3F2FD)))
                ctx.fill(Path(roundedRect: CGRect(x: w * 0.4, y: h * 0.1, width: w * 0.2, height: h * 0.1), cornerRadius: 3), with: .color(Color(hex: 0xB7794A)))
                let bottle = Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2))
                ctx.fill(bottle, with: .color(Color(hex: 0xE3F2FD)))
                var heart = Path()
                let hx = c.x, hy = c.y - r * 0.15, k = r * 0.7
                heart.move(to: CGPoint(x: hx, y: hy + k * 0.9))
                heart.addCurve(to: CGPoint(x: hx, y: hy - k * 0.3), control1: CGPoint(x: hx - k * 1.3, y: hy), control2: CGPoint(x: hx - k * 0.6, y: hy - k * 0.9))
                heart.addCurve(to: CGPoint(x: hx, y: hy + k * 0.9), control1: CGPoint(x: hx + k * 0.6, y: hy - k * 0.9), control2: CGPoint(x: hx + k * 1.3, y: hy))
                ctx.fill(heart, with: .color(Color(hex: 0xFF5C8A)))
                let shine = r * 0.14
                ctx.fill(Path(ellipseIn: CGRect(x: c.x - r * 0.45 - shine, y: c.y - r * 0.45 - shine, width: shine * 2, height: shine * 2)), with: .color(.white.opacity(0.8)))
                ctx.stroke(bottle, with: .color(.white), lineWidth: 2)
                let a = sin(tw * .pi)
                ctx.fill(sparklePath(CGPoint(x: c.x + r * 0.9, y: c.y - r * 0.9), 5 * a + 1), with: .color(UiColor.gold.opacity(a)))
                ctx.fill(sparklePath(CGPoint(x: c.x - r, y: c.y + r * 0.2), 3.5 * (1 - a) + 1), with: .color(.white.opacity(1 - a)))
            }
            .rotationEffect(.degrees(wobble))
        }
    }
}

/// ×3 부스터 그림 (로켓 배지)
struct BoostArt: View {
    var body: some View {
        TimelineView(.animation) { tl in
            let bob = sin(tl.date.timeIntervalSinceReferenceDate * 2 * .pi / 1.2) * 4
            ZStack {
                Circle().fill(LinearGradient(colors: [Color(hex: 0xFFE082), Color(hex: 0xFFB300)], startPoint: .top, endPoint: .bottom))
                    .frame(width: 70, height: 70)
                VStack(spacing: -4) {
                    Text("🚀").font(.system(size: 26))
                    Text("×3").font(.system(size: 22, weight: .black)).foregroundColor(Color(hex: 0xB23C00))
                }
            }
            .offset(y: bob)
        }
    }
}
