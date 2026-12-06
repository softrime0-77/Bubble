import SwiftUI

// 🚩 신고 · 🚫 차단 (App Store 가이드라인 1.2: 사용자 생성 콘텐츠 = 닉네임)
// 서버: functions/src/index.ts reportPlayer · blockPlayer · unblockPlayer
// 차단하면 친구·요청이 끊기고, 서로 친구 요청·대전 요청을 못 보내고, 랜덤 매칭에서 만나지 않음.
// 랭킹·최근 대전에서는 차단한 사람의 닉네임을 가림.

/// 신고 사유 (서버 social.ts REPORT_REASONS와 같아야 함)
enum ReportReason: String, CaseIterable, Identifiable {
    case name, cheat, abuse, other
    var id: String { rawValue }

    var label: String {
        switch self {
        case .name:
            return tr("부적절한 닉네임", "Inappropriate nickname", zh: "不当昵称", hi: "अनुचित निकनेम", es: "Apodo inapropiado", fr: "Pseudo inapproprié",
                      ar: "اسم مستعار غير لائق", de: "Unangemessener Spitzname", pt: "Apelido impróprio", ru: "Неприемлемый ник", ja: "不適切なニックネーム", th: "ชื่อเล่นไม่เหมาะสม", vi: "Biệt danh không phù hợp", id: "Nama panggilan tidak pantas", tw: "不當暱稱")
        case .cheat:
            return tr("부정행위 · 고의 지연", "Cheating or stalling", zh: "作弊或故意拖延", hi: "धोखा या जानबूझकर देर", es: "Trampas o retrasos", fr: "Triche ou obstruction",
                      ar: "غش أو مماطلة", de: "Schummeln oder Verzögern", pt: "Trapaça ou enrolação", ru: "Жульничество или затягивание", ja: "不正行為・故意の遅延", th: "โกงหรือถ่วงเวลา", vi: "Gian lận hoặc câu giờ", id: "Curang atau mengulur waktu", tw: "作弊或故意拖延")
        case .abuse:
            return tr("괴롭힘 · 스팸", "Harassment or spam", zh: "骚扰或垃圾信息", hi: "परेशान करना या स्पैम", es: "Acoso o spam", fr: "Harcèlement ou spam",
                      ar: "مضايقة أو رسائل مزعجة", de: "Belästigung oder Spam", pt: "Assédio ou spam", ru: "Травля или спам", ja: "嫌がらせ・スパム", th: "ก่อกวนหรือสแปม", vi: "Quấy rối hoặc spam", id: "Pelecehan atau spam", tw: "騷擾或垃圾訊息")
        case .other:
            return tr("기타", "Other", zh: "其他", hi: "अन्य", es: "Otro", fr: "Autre", ar: "أخرى", de: "Sonstiges", pt: "Outro", ru: "Другое", ja: "その他", th: "อื่นๆ", vi: "Khác", id: "Lainnya", tw: "其他")
        }
    }
}

/// 차단한 사람 표시 이름
var blockedPlayerName: String { tr("🚫 차단한 플레이어", "🚫 Blocked player", zh: "🚫 已屏蔽的玩家", hi: "🚫 ब्लॉक किया खिलाड़ी", es: "🚫 Jugador bloqueado", fr: "🚫 Joueur bloqué",
                           ar: "🚫 لاعب محظور", de: "🚫 Blockierter Spieler", pt: "🚫 Jogador bloqueado", ru: "🚫 Заблокированный игрок", ja: "🚫 ブロックしたプレイヤー", th: "🚫 ผู้เล่นที่บล็อก", vi: "🚫 Người chơi đã chặn", id: "🚫 Pemain diblokir", tw: "🚫 已封鎖的玩家") }

extension OnlineService {
    /// 내가 차단한 사람들
    var blockedIds: Set<String> { Set(social?.blocked.map { $0.uid } ?? []) }

    /// 남에게 보여줄 닉네임: 차단한 사람이면 가림
    func shownName(_ uid: String, _ name: String) -> String {
        blockedIds.contains(uid) ? blockedPlayerName : name
    }

    func reportPlayer(uid target: String, reason: ReportReason, gameId: String? = nil) async {
        var data: [String: Any] = ["uid": target, "reason": reason.rawValue]
        if let gameId { data["gameId"] = gameId }
        do {
            _ = try await call("reportPlayer", data)
            show(tr("🚩 신고가 접수됐어요. 운영자가 24시간 안에 확인할게요. 이 사람을 차단하려면 🚫 차단을 눌러 주세요",
                    "🚩 Report received. We'll review it within 24 hours. Tap 🚫 Block to stop seeing this player",
                    zh: "🚩 举报已提交，我们会在 24 小时内处理。要屏蔽此玩家请点 🚫 屏蔽", hi: "🚩 रिपोर्ट मिल गई। हम 24 घंटे में जाँच करेंगे। इस खिलाड़ी को न देखने के लिए 🚫 ब्लॉक दबाएँ", es: "🚩 Denuncia recibida. La revisaremos en 24 horas",
                    fr: "🚩 Signalement reçu. Nous le traiterons sous 24 h", ar: "🚩 تم استلام البلاغ. سنراجعه خلال 24 ساعة. اضغط 🚫 حظر كي لا ترى هذا اللاعب", de: "🚩 Meldung erhalten. Wir prüfen sie innerhalb von 24 Stunden",
                    pt: "🚩 Denúncia recebida. Vamos analisar em até 24 horas", ru: "🚩 Жалоба получена. Мы рассмотрим её в течение 24 часов",
                    ja: "🚩 通報を受け付けました。24時間以内に確認します", th: "🚩 รับเรื่องรายงานแล้ว จะตรวจสอบภายใน 24 ชม. แตะ 🚫 บล็อก เพื่อไม่ให้เจอผู้เล่นนี้", vi: "🚩 Đã nhận báo cáo. Sẽ xem xét trong 24 giờ. Nhấn 🚫 Chặn để không gặp người này", id: "🚩 Laporan diterima. Akan ditinjau dalam 24 jam. Ketuk 🚫 Blokir agar tak bertemu pemain ini", tw: "🚩 檢舉已提交，我們會在 24 小時內處理。要封鎖此玩家請點 🚫 封鎖"))
        } catch {
            show(error.localizedDescription)
        }
    }

    func blockPlayer(uid target: String, name: String) async {
        do {
            _ = try await call("blockPlayer", ["uid": target])
            show(tr("🚫 \(name)님을 차단했어요. 서로 만나거나 요청을 보낼 수 없어요 (친구 창에서 해제)",
                    "🚫 Blocked \(name). You won't be matched or receive requests from them (unblock in Friends)",
                    zh: "🚫 已屏蔽 \(name)。你们不会再匹配或收到请求（可在好友中解除）", hi: "🚫 \(name) को ब्लॉक किया। उनसे मैच या अनुरोध नहीं आएँगे (दोस्त में अनब्लॉक करें)", es: "🚫 Bloqueaste a \(name). No os emparejaremos (desbloquea en Amigos)",
                    fr: "🚫 \(name) est bloqué. Vous ne serez plus mis en relation (débloquer dans Amis)",
                    ar: "🚫 تم حظر \(name). لن تُطابَق معه ولن تصلك طلباته (إلغاء الحظر من الأصدقاء)", de: "🚫 \(name) blockiert. Ihr werdet nicht mehr zusammen gematcht (in Freunde aufheben)",
                    pt: "🚫 \(name) bloqueado. Vocês não serão pareados (desbloqueie em Amigos)",
                    ru: "🚫 \(name) заблокирован. Вас больше не сведут в матче (разблокировать в «Друзья»)",
                    ja: "🚫 \(name)さんをブロックしました。マッチングや申請は届きません（友だち画面で解除）", th: "🚫 บล็อก \(name) แล้ว จะไม่ถูกจับคู่หรือได้รับคำขอจากเขา (ปลดบล็อกได้ที่เพื่อน)", vi: "🚫 Đã chặn \(name). Sẽ không ghép trận hay nhận lời mời từ họ (bỏ chặn trong Bạn bè)", id: "🚫 \(name) diblokir. Kamu tak akan dipasangkan atau menerima permintaan darinya (buka blokir di Teman)", tw: "🚫 已封鎖 \(name)。你們不會再配對或收到請求（可在好友中解除）"))
        } catch {
            show(error.localizedDescription)
        }
        await refreshSocial()
    }

    func unblockPlayer(uid target: String) async {
        do {
            _ = try await call("unblockPlayer", ["uid": target])
            show(tr("차단을 해제했어요", "Unblocked", zh: "已解除屏蔽", hi: "अनब्लॉक किया", es: "Desbloqueado", fr: "Débloqué", ar: "تم إلغاء الحظر", de: "Blockierung aufgehoben",
                    pt: "Desbloqueado", ru: "Разблокировано", ja: "ブロックを解除しました", th: "ปลดบล็อกแล้ว", vi: "Đã bỏ chặn", id: "Blokir dibuka", tw: "已解除封鎖"))
        } catch {
            show(error.localizedDescription)
        }
        await refreshSocial()
    }
}

/// 다른 플레이어 옆의 ⋯ 메뉴: (추가 항목) · 🚩 신고 · 🚫 차단. 차단은 한 번 더 확인.
struct PlayerActionsMenu<Extra: View>: View {
    @ObservedObject var online = OnlineService.shared
    let uid: String
    let name: String
    var gameId: String? = nil
    var label: AnyView = AnyView(Text("⋯").font(.system(size: 20, weight: .bold)).foregroundColor(UiColor.text.opacity(0.6)).frame(minWidth: 28, minHeight: 28))
    var onBlocked: () -> Void = {}
    let extra: () -> Extra
    @State private var confirmBlock = false

    init(uid: String, name: String, gameId: String? = nil, label: AnyView? = nil, onBlocked: @escaping () -> Void = {},
         @ViewBuilder extra: @escaping () -> Extra) {
        self.uid = uid
        self.name = name
        self.gameId = gameId
        if let label { self.label = label }
        self.onBlocked = onBlocked
        self.extra = extra
    }

    var body: some View {
        let blocked = online.blockedIds.contains(uid)
        Menu {
            extra()
            Menu {
                ForEach(ReportReason.allCases) { r in
                    Button(r.label) { Task { await online.reportPlayer(uid: uid, reason: r, gameId: gameId) } }
                }
            } label: {
                Label(tr("신고하기", "Report", zh: "举报", hi: "रिपोर्ट करें", es: "Denunciar", fr: "Signaler", ar: "إبلاغ", de: "Melden", pt: "Denunciar", ru: "Пожаловаться", ja: "通報する", th: "รายงาน", vi: "Báo cáo", id: "Laporkan", tw: "檢舉"),
                      systemImage: "exclamationmark.bubble")
            }
            if blocked {
                Button { Task { await online.unblockPlayer(uid: uid) } } label: {
                    Label(tr("차단 해제", "Unblock", zh: "解除屏蔽", hi: "अनब्लॉक", es: "Desbloquear", fr: "Débloquer", ar: "إلغاء الحظر", de: "Blockierung aufheben",
                             pt: "Desbloquear", ru: "Разблокировать", ja: "ブロック解除", th: "ปลดบล็อก", vi: "Bỏ chặn", id: "Buka blokir", tw: "解除封鎖"), systemImage: "hand.raised.slash")
                }
            } else {
                Button(role: .destructive) { confirmBlock = true } label: {
                    Label(tr("차단하기", "Block", zh: "屏蔽", hi: "ब्लॉक करें", es: "Bloquear", fr: "Bloquer", ar: "حظر", de: "Blockieren", pt: "Bloquear", ru: "Заблокировать", ja: "ブロックする", th: "บล็อก", vi: "Chặn", id: "Blokir", tw: "封鎖"),
                          systemImage: "hand.raised")
                }
            }
        } label: {
            label
        }
        .alert(tr("\(name)님을 차단할까요?", "Block \(name)?", zh: "屏蔽 \(name)？", hi: "\(name) को ब्लॉक करें?", es: "¿Bloquear a \(name)?", fr: "Bloquer \(name) ?",
                  ar: "حظر \(name)؟", de: "\(name) blockieren?", pt: "Bloquear \(name)?", ru: "Заблокировать \(name)?", ja: "\(name)さんをブロックしますか？", th: "บล็อก \(name) ไหม?", vi: "Chặn \(name)?", id: "Blokir \(name)?", tw: "封鎖 \(name)？"),
               isPresented: $confirmBlock) {
            Button(tr("차단", "Block", zh: "屏蔽", hi: "ब्लॉक करें", es: "Bloquear", fr: "Bloquer", ar: "حظر", de: "Blockieren", pt: "Bloquear", ru: "Заблокировать", ja: "ブロック", th: "บล็อก", vi: "Chặn", id: "Blokir", tw: "封鎖"), role: .destructive) {
                Task { await online.blockPlayer(uid: uid, name: name); onBlocked() }
            }
            Button(t("취소"), role: .cancel) {}
        } message: {
            Text(tr("친구에서 지워지고, 서로 친구 요청·대전 요청을 보낼 수 없고, 랜덤 매칭에서도 만나지 않아요. 랭킹에서는 닉네임이 가려져요.",
                    "They'll be removed from friends, neither of you can send friend or battle requests, and you won't be matched. Their nickname is hidden in rankings.",
                    zh: "将从好友中移除，双方无法发送好友或对战请求，也不会被随机匹配。排行榜中将隐藏其昵称。",
                    hi: "वे दोस्तों से हट जाएँगे, आप दोनों दोस्ती या मुकाबला अनुरोध नहीं भेज पाएँगे और मैच नहीं होगा। रैंकिंग में उनका निकनेम छिपा रहेगा।", es: "Se eliminará de tus amigos, no podréis enviaros solicitudes ni os emparejaremos. Su apodo se ocultará en el ranking.",
                    fr: "Il sera retiré de tes amis, aucune demande ne pourra être envoyée et vous ne serez plus mis en relation. Son pseudo sera masqué dans le classement.",
                    ar: "ستتم إزالته من الأصدقاء، ولن يستطيع أيٌّ منكما إرسال طلبات صداقة أو مباراة، ولن تتم مطابقتكما. سيُخفى اسمه المستعار في الترتيب.", de: "Er wird aus deinen Freunden entfernt, ihr könnt euch keine Anfragen senden und werdet nicht gematcht. Sein Spitzname wird in der Rangliste ausgeblendet.",
                    pt: "Ele sai dos amigos, ninguém pode enviar pedidos e vocês não serão pareados. O apelido fica oculto no ranking.",
                    ru: "Игрок будет удалён из друзей, вы не сможете отправлять друг другу заявки и не встретитесь в матчах. Его ник скроется в рейтинге.",
                    ja: "友だちから外れ、お互いに申請できず、ランダムマッチでも当たりません。ランキングではニックネームが隠れます。", th: "เขาจะถูกลบจากเพื่อน ทั้งสองฝ่ายส่งคำขอเป็นเพื่อนหรือท้าแข่งไม่ได้ และจะไม่ถูกจับคู่กัน ชื่อเล่นของเขาจะถูกซ่อนในอันดับ", vi: "Họ sẽ bị xóa khỏi bạn bè, hai bên không thể gửi lời mời kết bạn hay thách đấu, và sẽ không bị ghép trận. Biệt danh của họ bị ẩn trên bảng xếp hạng.", id: "Dia akan dihapus dari teman, kalian tak bisa saling kirim permintaan teman atau tantangan, dan tak akan dipasangkan. Nama panggilannya disembunyikan di peringkat.", tw: "將從好友中移除，雙方無法發送好友或對戰請求，也不會被隨機配對。排行榜中將隱藏其暱稱。"))
        }
    }
}

extension PlayerActionsMenu where Extra == EmptyView {
    init(uid: String, name: String, gameId: String? = nil, label: AnyView? = nil, onBlocked: @escaping () -> Void = {}) {
        self.init(uid: uid, name: name, gameId: gameId, label: label, onBlocked: onBlocked) { EmptyView() }
    }
}
