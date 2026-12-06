import CryptoKit
import Foundation
import StoreKit

/// 💰 상점 포인트 충전 (App Store 인앱 결제, StoreKit 2).
/// 결제 → Apple이 서명한 거래(JWS)를 서버(verifyApplePurchase)에 보냄 → 서버가 확인하고 포인트 지급 → 거래 마무리(finish).
/// 서버 확인 전에 앱이 꺼져도 거래가 남아 있어서, 다음 실행 때 다시 보냄.
@MainActor
final class PointStore: ObservableObject {
    static let shared = PointStore()

    /// App Store Connect에 만들 소모성 상품 ID → 포인트 (안드로이드·서버와 같은 ID)
    struct Pack: Hashable {
        let id: String
        let points: Int
    }
    static let products = [Pack(id: "points_1000", points: 1000), Pack(id: "points_2000", points: 2000), Pack(id: "points_3000", points: 3000), Pack(id: "points_5000", points: 5000)]

    /// 광고 제거 (비소모성: 한 번 사면 계속). App Store Connect에 "비소모품"으로 만듦
    static let removeAds = "remove_ads"
    private static var allIds: [String] { products.map { $0.id } + [removeAds] }

    @Published private(set) var prices: [String: String] = [:]
    @Published private(set) var purchasing: String? = nil
    /// 구매 복원 중 (버튼에 "확인 중…" 표시)
    @Published private(set) var restoring = false

    private var loaded: [String: Product] = [:]
    private var updatesTask: Task<Void, Never>? = nil

    private init() {}

    /// 로그인 후 한 번: 가격 불러오기, 밀린 거래 처리, 새 거래 감시
    func start() {
        Task { await loadProducts() }
        guard updatesTask == nil else { return }
        updatesTask = Task {
            for await result in Transaction.updates { await deliver(result) }
        }
        Task {
            for await result in Transaction.unfinished { await deliver(result) }
        }
    }

    func loadProducts() async {
        guard let list = try? await Product.products(for: Self.allIds) else { return }
        for p in list {
            loaded[p.id] = p
            prices[p.id] = p.displayPrice
        }
    }

    func buy(_ id: String) async {
        let online = OnlineService.shared
        guard let uid = online.uid, purchasing == nil else { return }
        if loaded[id] == nil { await loadProducts() }
        guard let product = loaded[id] else {
            online.error = tr("지금은 App Store에서 상품을 불러올 수 없어요. 잠시 후 다시 시도해 주세요",
                              "Can't load products from the App Store right now. Please try again later",
                              zh: "暂时无法从 App Store 加载商品，请稍后再试", hi: "अभी App Store से उत्पाद लोड नहीं हो पा रहे। बाद में फिर कोशिश करें", es: "Ahora no se pueden cargar los productos de la App Store. Inténtalo más tarde",
                              fr: "Impossible de charger les produits de l’App Store pour l’instant. Réessaie plus tard",
                              ar: "تعذّر تحميل المنتجات من App Store الآن. حاول لاحقًا", de: "Produkte aus dem App Store können gerade nicht geladen werden. Bitte später erneut versuchen",
                              pt: "Não foi possível carregar os produtos da App Store agora. Tente mais tarde",
                              ru: "Сейчас не удаётся загрузить товары из App Store. Попробуйте позже",
                              ja: "現在 App Store から商品を読み込めません。しばらくしてからお試しください", th: "ตอนนี้โหลดสินค้าจาก App Store ไม่ได้ ลองใหม่ภายหลัง", vi: "Hiện không tải được sản phẩm từ App Store. Vui lòng thử lại sau", id: "Tidak bisa memuat produk dari App Store saat ini. Coba lagi nanti", tw: "暫時無法從 App Store 載入商品，請稍後再試")
            return
        }
        purchasing = id
        defer { purchasing = nil }
        do {
            switch try await product.purchase(options: [.appAccountToken(Self.accountToken(uid))]) {
            case let .success(result):
                await deliver(result)
            case .pending:
                online.show(tr("결제 승인을 기다리는 중이에요. 승인되면 포인트가 들어가요",
                               "Waiting for payment approval. Points arrive once it's approved",
                               zh: "正在等待付款批准，批准后积分到账", hi: "भुगतान की मंज़ूरी का इंतज़ार। मंज़ूरी मिलते ही अंक आ जाएँगे", es: "Esperando la aprobación del pago. Los puntos llegarán al aprobarse",
                               fr: "Paiement en attente d’approbation. Les points arriveront ensuite",
                               ar: "بانتظار الموافقة على الدفع. ستصل النقاط بعد الموافقة", de: "Zahlung wartet auf Freigabe. Die Punkte kommen danach",
                               pt: "Aguardando aprovação do pagamento. Os pontos chegam depois",
                               ru: "Ожидаем подтверждения оплаты. Очки придут после него",
                               ja: "支払いの承認待ちです。承認されるとポイントが届きます", th: "รอการอนุมัติชำระเงิน แต้มจะเข้าเมื่ออนุมัติแล้ว", vi: "Đang chờ duyệt thanh toán. Điểm sẽ vào khi được duyệt", id: "Menunggu persetujuan pembayaran. Poin masuk setelah disetujui", tw: "正在等待付款批准，批准後積分到帳"))
            case .userCancelled:
                break
            @unknown default:
                break
            }
        } catch {
            online.error = error.localizedDescription
        }
    }

    /// 서버에 거래를 보내 포인트를 받고, 성공하면 거래를 마무리. [quiet]면 완료 안내를 띄우지 않음(구매 복원이 따로 안내)
    @discardableResult
    private func deliver(_ result: VerificationResult<Transaction>, quiet: Bool = false) async -> Bool {
        let online = OnlineService.shared
        guard online.uid != nil else { return false }
        let transaction: Transaction
        switch result {
        case let .verified(t): transaction = t
        case let .unverified(t, _): transaction = t // 최종 확인은 서버가 Apple 서명으로 함
        }
        guard Self.allIds.contains(transaction.productID) else {
            await transaction.finish()
            return false
        }
        do {
            let r = try await online.call("verifyApplePurchase", ["jws": result.jwsRepresentation])
            await transaction.finish()
            if !quiet { Track.purchase(transaction) }
            let granted = (r["granted"] as? NSNumber)?.intValue ?? 0
            if quiet {
                // 구매 복원: restore()가 한 번에 안내
            } else if transaction.productID == Self.removeAds {
                online.show(tr("광고 제거 완료! 이제 전면 광고가 나오지 않아요 🎉", "Ads removed! No more full-screen ads 🎉",
                               zh: "已去除广告！不再显示全屏广告 🎉", hi: "विज्ञापन हटाए गए! अब फ़ुल-स्क्रीन विज्ञापन नहीं 🎉", es: "¡Anuncios eliminados! 🎉", fr: "Pubs supprimées ! 🎉",
                               ar: "تمت إزالة الإعلانات! لا مزيد من الإعلانات بملء الشاشة 🎉", de: "Werbung entfernt! 🎉", pt: "Anúncios removidos! 🎉", ru: "Реклама отключена! 🎉", ja: "広告を削除しました！🎉", th: "ลบโฆษณาแล้ว! ไม่มีโฆษณาเต็มจออีก 🎉", vi: "Đã gỡ quảng cáo! Không còn quảng cáo toàn màn hình 🎉", id: "Iklan dihapus! Tak ada lagi iklan layar penuh 🎉", tw: "已去除廣告！不再顯示全螢幕廣告 🎉"))
            } else if granted > 0 {
                online.show(tf("결제 완료! 💰 상점 포인트 +{0} 🎉", granted))
            }
            return true
        } catch {
            // 다른 계정의 결제 등: 다음에 같은 계정으로 로그인하면 다시 시도됨
            online.error = error.localizedDescription
            return false
        }
    }

    /// 이 Apple ID로 산 광고 제거가 있으면 서버에 다시 확인. (찾았는지, 서버 확인에 성공했는지)
    private func restoreRemoveAds() async -> (found: Bool, ok: Bool) {
        for await result in Transaction.currentEntitlements {
            guard case let .verified(t) = result, t.productID == Self.removeAds else { continue }
            return (true, await deliver(result, quiet: true))
        }
        return (false, false)
    }

    /// 구매 복원 (App Store 규정: 비소모품은 복원 버튼 필요). 광고 제거만 복원 대상 (포인트는 소모품이라 복원 없음)
    /// 1) 폰에 있는 구매 내역부터 바로 확인 (빠름)  2) 없으면 App Store와 동기화 (Apple ID 확인이 뜰 수 있어 느림)
    func restore() async {
        guard !restoring else { return }
        let online = OnlineService.shared
        restoring = true
        defer { restoring = false }
        var r = await restoreRemoveAds()
        if !r.found {
            do {
                try await AppStore.sync()
            } catch {
                // 사용자가 Apple ID 확인을 취소했거나 네트워크 문제
                online.error = tr("App Store에 연결하지 못했어요. 잠시 후 다시 시도해 주세요", "Couldn't reach the App Store. Please try again later",
                                  zh: "无法连接 App Store，请稍后再试", hi: "App Store तक नहीं पहुँच पाए। बाद में फिर कोशिश करें", es: "No se pudo conectar con la App Store. Inténtalo más tarde",
                                  fr: "Impossible de joindre l’App Store. Réessaie plus tard", ar: "تعذّر الوصول إلى App Store. حاول لاحقًا", de: "App Store nicht erreichbar. Bitte später erneut versuchen",
                                  pt: "Não foi possível acessar a App Store. Tente mais tarde", ru: "Не удалось связаться с App Store. Попробуйте позже",
                                  ja: "App Store に接続できませんでした。しばらくしてからお試しください", th: "เชื่อมต่อ App Store ไม่ได้ ลองใหม่ภายหลัง",
                                  vi: "Không kết nối được App Store. Vui lòng thử lại sau", id: "Tidak bisa terhubung ke App Store. Coba lagi nanti", tw: "無法連接 App Store，請稍後再試")
                return
            }
            r = await restoreRemoveAds()
        }
        if r.found && r.ok {
            online.show(tr("✅ 광고 제거를 복원했어요", "✅ Ad removal restored", zh: "✅ 已恢复去除广告", hi: "✅ विज्ञापन हटाना बहाल हुआ", es: "✅ Eliminación de anuncios restaurada",
                           fr: "✅ Suppression des pubs restaurée", ar: "✅ تمت استعادة إزالة الإعلانات", de: "✅ Werbefreiheit wiederhergestellt", pt: "✅ Remoção de anúncios restaurada",
                           ru: "✅ Отключение рекламы восстановлено", ja: "✅ 広告削除を復元しました", th: "✅ กู้คืนการลบโฆษณาแล้ว",
                           vi: "✅ Đã khôi phục gỡ quảng cáo", id: "✅ Hapus iklan dipulihkan", tw: "✅ 已恢復去除廣告"))
        } else if !r.found {
            online.show(tr("이 Apple ID로 복원할 구매가 없어요 (💰 포인트 충전은 바로 쓰는 상품이라 복원되지 않아요)",
                           "No purchases to restore for this Apple ID (💰 point packs are used right away and can't be restored)",
                           zh: "此 Apple ID 没有可恢复的购买（💰 积分为消耗品，无法恢复）", hi: "इस Apple ID के लिए बहाल करने लायक कोई खरीदारी नहीं (💰 पॉइंट पैक तुरंत इस्तेमाल होते हैं और बहाल नहीं होते)", es: "No hay compras que restaurar para este Apple ID (los packs de 💰 puntos no se restauran)",
                           fr: "Aucun achat à restaurer pour cet identifiant Apple (les packs de 💰 points ne se restaurent pas)",
                           ar: "لا توجد مشتريات لاستعادتها لهذا الـ Apple ID (حزم 💰 النقاط تُستخدم فورًا ولا يمكن استعادتها)", de: "Keine Käufe zum Wiederherstellen für diese Apple-ID (💰 Punktepakete können nicht wiederhergestellt werden)",
                           pt: "Nenhuma compra para restaurar neste ID Apple (pacotes de 💰 pontos não são restaurados)",
                           ru: "Нет покупок для восстановления на этом Apple ID (пакеты 💰 очков не восстанавливаются)",
                           ja: "この Apple ID で復元できる購入はありません（💰 ポイントは消耗品のため復元できません）",
                           th: "ไม่มีการซื้อที่กู้คืนได้สำหรับ Apple ID นี้ (แพ็กแต้ม 💰 กู้คืนไม่ได้)",
                           vi: "Không có giao dịch để khôi phục cho Apple ID này (gói 💰 điểm không khôi phục được)",
                           id: "Tidak ada pembelian untuk dipulihkan di Apple ID ini (paket 💰 poin tidak bisa dipulihkan)", tw: "此 Apple ID 沒有可恢復的購買（💰 積分為消耗品，無法恢復）"))
        }
        // found && !ok: deliver()가 서버 오류(예: 다른 계정으로 산 결제)를 이미 띄움
    }

    /// 결제를 계정에 묶는 표시. 서버 apple.ts appAccountToken과 같은 방법: SHA-256(uid) 앞 16바이트 → UUID v4
    static func accountToken(_ uid: String) -> UUID {
        var b = Array(SHA256.hash(data: Data(uid.utf8)).prefix(16))
        b[6] = (b[6] & 0x0F) | 0x40
        b[8] = (b[8] & 0x3F) | 0x80
        return UUID(uuid: (b[0], b[1], b[2], b[3], b[4], b[5], b[6], b[7], b[8], b[9], b[10], b[11], b[12], b[13], b[14], b[15]))
    }
}
