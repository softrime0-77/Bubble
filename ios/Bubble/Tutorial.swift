import BubbleCore
import SwiftUI
import UIKit

/// 🎓 첫 접속 튜토리얼 (안드로이드 ui/Tutorial.kt와 같은 판·순서·문구).
/// 정해진 판에서 손가락 안내를 따라 5수를 둬요. 내가 두면 상대(연습 친구)도 정해진 수로 공격해요.
/// 1) 공격 → (상대도 공격) 2) 커진 방울로 펑 → (내 방울 펑) 3) ✂️ 분할 → (또 펑) 4) 💖 부활물약 → (또 펑) 5) 1마리로 상대 4를 펑 = 승리
enum TutorialScript {
    static let board = Board(cat: [1, 2], ham: [1, 4], catRevives: 1)
    /// 내가 둘 수 (손가락 안내)
    static let moves: [Move] = [
        .add(from: 1, toOpponent: true, to: 0),   // 2로 상대 1 공격 → 3
        .add(from: 0, toOpponent: true, to: 0),   // (상대 공격으로 4가 된) 4로 상대 3 공격 → 펑!
        .split(from: 1),                          // 남은 2를 1 + 1로 분할
        .revive(index: 0),                        // 💖 부활물약으로 1마리 살리기
        .add(from: 0, toOpponent: true, to: 1),   // 1로 상대 4 공격 → 펑! 승리
    ]
    /// 내 수 다음에 상대가 두는 수 (nil이면 안 둠)
    static let replies: [Move?] = [
        .add(from: 0, toOpponent: true, to: 0),   // 상대 3으로 내 1 공격 → 4
        .add(from: 1, toOpponent: true, to: 0),   // 상대 4로 내 4 공격 → 펑
        .add(from: 1, toOpponent: true, to: 0),   // 상대 4로 내 1 공격 → 펑
        .add(from: 1, toOpponent: true, to: 1),   // 상대 4로 내 1 공격 → 펑
        nil,
    ]
    static let coins = 20

    /// 이 단계에서 💖 부활 버튼을 보여 줄지 (다른 단계에선 헷갈리지 않게 숨김)
    static func allowsRevive(_ step: Int?) -> Bool {
        guard let step = step else { return true }
        guard step < moves.count, case .revive = moves[step] else { return false }
        return true
    }

    static func text(_ step: Int, selected: Bool) -> String {
        switch step {
        case 0: return selected
            ? tr("👆 이제 상대 방울을 콕! 내 방울 수만큼 더해져요 (1+2=3)", "👆 Now tap a rival bubble! Your count gets added (1+2=3)", zh: "👆 点对手的泡泡！会加上你的数量（1+2=3）", hi: "👆 अब विरोधी के बबल को दबाएँ! आपकी गिनती जुड़ जाएगी (1+2=3)", es: "👆 ¡Ahora toca una burbuja rival! Se le suma tu número (1+2=3)", fr: "👆 Touche maintenant une bulle adverse ! Ton nombre s’y ajoute (1+2=3)", ar: "👆 الآن اضغط على فقاعة الخصم! يُضاف عددك إليها (1+2=3)", de: "👆 Tippe jetzt auf eine gegnerische Blase! Deine Zahl wird addiert (1+2=3)", pt: "👆 Agora toque numa bolha do rival! Seu número é somado (1+2=3)", ru: "👆 Теперь нажмите на пузырь соперника! Ваше число прибавится (1+2=3)", ja: "👆 相手のバブルをタップ！数が足されるよ (1+2=3)", th: "👆 แตะฟองคู่แข่งเลย! จำนวนของคุณจะถูกบวกเข้าไป (1+2=3)", vi: "👆 Giờ chạm bong bóng đối thủ! Số của bạn được cộng vào (1+2=3)", id: "👆 Sekarang ketuk gelembung lawan! Jumlahmu ditambahkan (1+2=3)", tw: "👆 點對手的泡泡！會加上你的數量（1+2=3）")
            : tr("👆 내 방울(2마리)을 콕 눌러 골라요", "👆 Tap your bubble with 2 to pick it", zh: "👆 点一下自己的泡泡（2只）选中它", hi: "👆 चुनने के लिए 2 वाले अपने बबल को दबाएँ", es: "👆 Toca tu burbuja con 2 para elegirla", fr: "👆 Touche ta bulle à 2 pour la choisir", ar: "👆 اضغط على فقاعتك التي فيها 2 لاختيارها", de: "👆 Tippe auf deine Blase mit 2, um sie zu wählen", pt: "👆 Toque na sua bolha com 2 para escolhê-la", ru: "👆 Нажмите на свой пузырь с 2, чтобы выбрать его", ja: "👆 自分のバブル(2匹)をタップして選ぼう", th: "👆 แตะฟองของคุณที่มี 2 เพื่อเลือก", vi: "👆 Chạm bong bóng có 2 của bạn để chọn", id: "👆 Ketuk gelembungmu yang berisi 2", tw: "👆 點一下自己的泡泡（2隻）選中它")
        case 1: return selected
            ? tr("👆 상대 3마리 방울을 콕! 3+4=7, 5 이상이면 💥 펑!", "👆 Tap their bubble with 3! 3+4=7, 5 or more = 💥 POP!", zh: "👆 点对手3只的泡泡！3+4=7，达到5就💥砰！", hi: "👆 उनके 3 वाले बबल को दबाएँ! 3+4=7, 5 या ज़्यादा = 💥 फट!", es: "👆 ¡Toca su burbuja con 3! 3+4=7, 5 o más = 💥 ¡PUM!", fr: "👆 Touche sa bulle à 3 ! 3+4=7, 5 ou plus = 💥 POP !", ar: "👆 اضغط على فقاعتهم التي فيها 3! 3+4=7، و5 أو أكثر = 💥 انفجار!", de: "👆 Tippe auf ihre Blase mit 3! 3+4=7, ab 5 = 💥 PLOPP!", pt: "👆 Toque na bolha dele com 3! 3+4=7, 5 ou mais = 💥 POP!", ru: "👆 Нажмите на его пузырь с 3! 3+4=7, 5 и больше = 💥 ХЛОП!", ja: "👆 相手の3匹のバブルをタップ！3+4=7、5以上で💥パン！", th: "👆 แตะฟองเขาที่มี 3! 3+4=7 ตั้งแต่ 5 ขึ้นไป = 💥 ป๊อป!", vi: "👆 Chạm bong bóng có 3 của họ! 3+4=7, từ 5 trở lên = 💥 BỤP!", id: "👆 Ketuk gelembung lawan berisi 3! 3+4=7, 5 atau lebih = 💥 POP!", tw: "👆 點對手3隻的泡泡！3+4=7，達到5就💥砰！")
            : tr("😮 상대도 공격했어요! 내 방울이 1+3=4로 커졌어요.\n👆 4마리 방울을 골라요", "😮 They attacked back! Your bubble grew to 1+3=4.\n👆 Pick your bubble with 4", zh: "😮 对手也攻击了！你的泡泡变成 1+3=4。\n👆 选4只的泡泡", hi: "😮 उन्होंने पलटवार किया! आपका बबल 1+3=4 हो गया।\n👆 4 वाला अपना बबल चुनें", es: "😮 ¡Contraatacaron! Tu burbuja creció a 1+3=4.\n👆 Elige tu burbuja con 4", fr: "😮 Contre-attaque ! Ta bulle passe à 1+3=4.\n👆 Choisis ta bulle à 4", ar: "😮 ردّ الهجوم! صارت فقاعتك 1+3=4.\n👆 اختر فقاعتك التي فيها 4", de: "😮 Gegenangriff! Deine Blase ist jetzt 1+3=4.\n👆 Wähle deine Blase mit 4", pt: "😮 Contra-ataque! Sua bolha cresceu para 1+3=4.\n👆 Escolha sua bolha com 4", ru: "😮 Ответный удар! Ваш пузырь вырос до 1+3=4.\n👆 Выберите свой пузырь с 4", ja: "😮 相手も攻撃してきた！自分のバブルが1+3=4に。\n👆 4匹のバブルを選んで", th: "😮 เขาโจมตีกลับ! ฟองของคุณกลายเป็น 1+3=4\n👆 เลือกฟองของคุณที่มี 4", vi: "😮 Họ đánh trả! Bong bóng của bạn thành 1+3=4.\n👆 Chọn bong bóng có 4 của bạn", id: "😮 Lawan balas menyerang! Gelembungmu jadi 1+3=4.\n👆 Pilih gelembungmu yang berisi 4", tw: "😮 對手也攻擊了！你的泡泡變成 1+3=4。\n👆 選4隻的泡泡")
        case 2: return selected
            ? tr("✂️ 분할은 남은 방울이 짝수(2·4마리)이고 다른 방울이 비었을 때만 돼요. 한 판에 \(GameLogic.maxSplits)번까지!\n👆 아래 ✂️ 분할하기 버튼을 눌러요", "✂️ You can split only when the bubble is even (2 or 4) and the other is empty. Up to \(GameLogic.maxSplits) per game!\n👆 Tap the ✂️ Split button below", zh: "✂️ 只有剩下的泡泡是偶数（2或4只）且另一个为空时才能分裂，每局最多\(GameLogic.maxSplits)次！\n👆 点下面的 ✂️ 分裂按钮", hi: "✂️ बाँट तभी सकते हैं जब बबल सम (2 या 4) हो और दूसरा खाली हो। हर गेम में अधिकतम \(GameLogic.maxSplits)!\n👆 नीचे ✂️ बाँटें बटन दबाएँ", es: "✂️ Solo puedes dividir si la burbuja es par (2 o 4) y la otra está vacía. ¡Hasta \(GameLogic.maxSplits) por partida!\n👆 Toca el botón ✂️ Dividir de abajo", fr: "✂️ Tu ne peux diviser que si la bulle est paire (2 ou 4) et l’autre vide. Jusqu’à \(GameLogic.maxSplits) par partie !\n👆 Touche le bouton ✂️ Diviser en bas", ar: "✂️ يمكنك التقسيم فقط عندما تكون الفقاعة زوجية (2 أو 4) والأخرى فارغة. حتى \(GameLogic.maxSplits) في كل مباراة!\n👆 اضغط زر ✂️ تقسيم بالأسفل", de: "✂️ Teilen geht nur, wenn die Blase gerade ist (2 oder 4) und die andere leer. Bis zu \(GameLogic.maxSplits) pro Spiel!\n👆 Tippe unten auf ✂️ Teilen", pt: "✂️ Só dá para dividir se a bolha for par (2 ou 4) e a outra estiver vazia. Até \(GameLogic.maxSplits) por partida!\n👆 Toque no botão ✂️ Dividir abaixo", ru: "✂️ Делить можно, только если в пузыре чётное число (2 или 4), а другой пуст. До \(GameLogic.maxSplits) за игру!\n👆 Нажмите кнопку ✂️ Разделить внизу", ja: "✂️ 分割できるのは残りが偶数(2·4匹)で、もう片方が空の時だけ。1試合\(GameLogic.maxSplits)回まで！\n👆 下の✂️分割ボタンをタップ", th: "✂️ แยกได้เฉพาะตอนฟองเป็นจำนวนคู่ (2 หรือ 4) และอีกฟองว่าง สูงสุด \(GameLogic.maxSplits) ครั้งต่อเกม!\n👆 แตะปุ่ม ✂️ แยก ด้านล่าง", vi: "✂️ Chỉ chia được khi bong bóng là số chẵn (2 hoặc 4) và cái kia trống. Tối đa \(GameLogic.maxSplits) lần mỗi trận!\n👆 Nhấn nút ✂️ Chia bên dưới", id: "✂️ Belah hanya bisa saat gelembung genap (2 atau 4) dan yang lain kosong. Maks \(GameLogic.maxSplits) per laga!\n👆 Ketuk tombol ✂️ Belah di bawah", tw: "✂️ 只有剩下的泡泡是偶數（2或4隻）且另一個為空時才能分裂，每局最多\(GameLogic.maxSplits)次！\n👆 點下面的 ✂️ 分裂按鈕")
            : tr("💥 앗, 상대가 내 방울을 터뜨렸어요!\n👆 남은 2마리 방울을 골라요", "💥 Oops, they popped your bubble!\n👆 Pick your remaining bubble with 2", zh: "💥 哎呀，你的泡泡被打爆了！\n👆 选剩下的2只泡泡", hi: "💥 अरे, उन्होंने आपका बबल फोड़ दिया!\n👆 2 वाला बचा हुआ बबल चुनें", es: "💥 ¡Uy, reventaron tu burbuja!\n👆 Elige tu burbuja restante con 2", fr: "💥 Oups, ta bulle a éclaté !\n👆 Choisis ta bulle restante à 2", ar: "💥 أوه، فجّروا فقاعتك!\n👆 اختر فقاعتك المتبقية التي فيها 2", de: "💥 Hoppla, deine Blase ist geplatzt!\n👆 Wähle deine übrige Blase mit 2", pt: "💥 Ops, estouraram sua bolha!\n👆 Escolha a bolha que sobrou, com 2", ru: "💥 Ой, ваш пузырь лопнул!\n👆 Выберите оставшийся пузырь с 2", ja: "💥 あっ、自分のバブルが割られた！\n👆 残った2匹のバブルを選んで", th: "💥 แย่แล้ว เขาทำฟองคุณแตก!\n👆 เลือกฟองที่เหลือของคุณที่มี 2", vi: "💥 Ôi, họ làm vỡ bong bóng của bạn!\n👆 Chọn bong bóng còn lại có 2", id: "💥 Waduh, gelembungmu dipecahkan!\n👆 Pilih gelembungmu yang tersisa berisi 2", tw: "💥 哎呀，你的泡泡被打爆了！\n👆 選剩下的2隻泡泡")
        case 3: return tr("😱 또 터졌어요! 💖 부활물약이면 터진 방울을 1마리로 살려요.\n물약은 상점에서 사는 소모품이라 쓰면 1개 없어져요 (지금은 연습용!)\n👆 아래 💖 버튼을 눌러요", "😱 Popped again! A 💖 revive potion brings it back with 1.\nPotions are consumables bought in the shop, used up when you drink one (this one is for practice!)\n👆 Tap the 💖 button below", zh: "😱 又被打爆了！💖 复活药水能让它以1只复活。\n药水是在商店购买的消耗品，用一次少一个（这次是练习用的！）\n👆 点下面的 💖 按钮", hi: "😱 फिर फट गया! 💖 रिवाइव पोशन उसे 1 के साथ वापस लाता है।\nपोशन दुकान से खरीदी जाने वाली उपभोग्य चीज़ है, पीने पर खत्म होती है (यह वाली अभ्यास के लिए है!)\n👆 नीचे 💖 बटन दबाएँ", es: "😱 ¡Reventó otra vez! Una 💖 poción de revivir la trae de vuelta con 1.\nLas pociones son consumibles de la tienda y se gastan al usarlas (¡esta es de práctica!)\n👆 Toca el botón 💖 de abajo", fr: "😱 Encore éclatée ! Une 💖 potion de résurrection la ramène avec 1.\nLes potions sont des consommables de la boutique, utilisées une fois bues (celle-ci est pour l’entraînement !)\n👆 Touche le bouton 💖 en bas", ar: "😱 انفجرت مرة أخرى! 💖 جرعة الإحياء تعيدها بـ 1.\nالجرعات مواد استهلاكية تُشترى من المتجر وتنفد عند شربها (هذه للتدريب!)\n👆 اضغط زر 💖 بالأسفل", de: "😱 Schon wieder geplatzt! Ein 💖 Wiederbelebungstrank holt sie mit 1 zurück.\nTränke sind Verbrauchsgegenstände aus dem Shop und weg, sobald du einen trinkst (der hier ist zum Üben!)\n👆 Tippe unten auf 💖", pt: "😱 Estourou de novo! Uma 💖 poção de reviver traz a bolha de volta com 1.\nPoções são consumíveis da loja e acabam ao usar (esta é de treino!)\n👆 Toque no botão 💖 abaixo", ru: "😱 Снова лопнул! 💖 Зелье оживления вернёт его с 1.\nЗелья — расходники из магазина, тратятся при использовании (это — тренировочное!)\n👆 Нажмите кнопку 💖 внизу", ja: "😱 また割られた！💖 復活薬で1匹に戻せるよ。\n復活薬はショップで買う消耗品で、使うと1個なくなるよ（今は練習用！）\n👆 下の💖ボタンをタップ", th: "😱 แตกอีกแล้ว! 💖 ยาชุบชีวิตทำให้กลับมาพร้อม 1\nยาเป็นของใช้แล้วหมดที่ซื้อในร้านค้า ดื่มแล้วหมด (ขวดนี้ไว้ฝึก!)\n👆 แตะปุ่ม 💖 ด้านล่าง", vi: "😱 Lại vỡ rồi! 💖 Thuốc hồi sinh đưa nó trở lại với 1.\nThuốc là vật phẩm tiêu hao mua ở cửa hàng, dùng là hết (chai này để tập!)\n👆 Nhấn nút 💖 bên dưới", id: "😱 Pecah lagi! 💖 Ramuan hidup mengembalikannya dengan 1.\nRamuan dibeli di toko dan habis saat diminum (yang ini untuk latihan!)\n👆 Ketuk tombol 💖 di bawah", tw: "😱 又被打爆了！💖 復活藥水能讓它以1隻復活。\n藥水是在商店購買的消耗品，用一次少一個（這次是練習用的！）\n👆 點下面的 💖 按鈕")
        case 4: return selected
            ? tr("👆 상대 4마리 방울을 콕! 4+1=5 💥 펑! 다 터뜨리면 승리!", "👆 Tap their bubble with 4! 4+1=5 💥 POP! Pop them all to win!", zh: "👆 点对手4只的泡泡！4+1=5 💥砰！全部打爆就赢了！", hi: "👆 उनके 4 वाले बबल को दबाएँ! 4+1=5 💥 फट! सबको फोड़ो और जीतो!", es: "👆 ¡Toca su burbuja con 4! 4+1=5 💥 ¡PUM! ¡Revienta todas para ganar!", fr: "👆 Touche sa bulle à 4 ! 4+1=5 💥 POP ! Éclate-les toutes pour gagner !", ar: "👆 اضغط على فقاعتهم التي فيها 4! 4+1=5 💥 انفجار! فجّرها كلها لتفوز!", de: "👆 Tippe auf ihre Blase mit 4! 4+1=5 💥 PLOPP! Lass alle platzen, um zu gewinnen!", pt: "👆 Toque na bolha dele com 4! 4+1=5 💥 POP! Estoure todas para vencer!", ru: "👆 Нажмите на его пузырь с 4! 4+1=5 💥 ХЛОП! Лопните все, чтобы победить!", ja: "👆 相手の4匹のバブルをタップ！4+1=5 💥パン！全部割れば勝ち！", th: "👆 แตะฟองเขาที่มี 4! 4+1=5 💥 ป๊อป! ทำแตกหมดเพื่อชนะ!", vi: "👆 Chạm bong bóng có 4 của họ! 4+1=5 💥 BỤP! Làm vỡ hết để thắng!", id: "👆 Ketuk gelembung lawan berisi 4! 4+1=5 💥 POP! Pecahkan semua untuk menang!", tw: "👆 點對手4隻的泡泡！4+1=5 💥砰！全部打爆就贏了！")
            : tr("😤 또 터졌지만 괜찮아요! 상대도 4마리 하나뿐.\n👆 남은 1마리 방울을 골라요", "😤 Popped again, but it's fine! They only have one bubble of 4.\n👆 Pick your bubble with 1", zh: "😤 又被打爆了，没关系！对手也只剩一个4只的泡泡。\n👆 选剩下的1只泡泡", hi: "😤 फिर फट गया, पर कोई बात नहीं! उनके पास 4 वाला सिर्फ़ एक बबल है।\n👆 1 वाला अपना बबल चुनें", es: "😤 ¡Reventó otra vez, pero tranquilo! Solo tienen una burbuja de 4.\n👆 Elige tu burbuja con 1", fr: "😤 Encore éclatée, mais pas de souci ! Il n’a qu’une bulle à 4.\n👆 Choisis ta bulle à 1", ar: "😤 انفجرت مجددًا، لكن لا بأس! لديهم فقاعة واحدة فيها 4 فقط.\n👆 اختر فقاعتك التي فيها 1", de: "😤 Wieder geplatzt, aber kein Problem! Sie haben nur eine Blase mit 4.\n👆 Wähle deine Blase mit 1", pt: "😤 Estourou de novo, mas tudo bem! Ele só tem uma bolha de 4.\n👆 Escolha sua bolha com 1", ru: "😤 Снова лопнул, но не страшно! У него только один пузырь с 4.\n👆 Выберите свой пузырь с 1", ja: "😤 また割られたけど大丈夫！相手も4匹のバブル1つだけ。\n👆 残った1匹のバブルを選んで", th: "😤 แตกอีกแล้ว แต่ไม่เป็นไร! เขาเหลือฟองเดียวที่มี 4\n👆 เลือกฟองของคุณที่มี 1", vi: "😤 Lại vỡ, nhưng không sao! Họ chỉ còn một bong bóng có 4.\n👆 Chọn bong bóng có 1 của bạn", id: "😤 Pecah lagi, tapi tak apa! Lawan cuma punya satu gelembung berisi 4.\n👆 Pilih gelembungmu yang berisi 1", tw: "😤 又被打爆了，沒關係！對手也只剩一個4隻的泡泡。\n👆 選剩下的1隻泡泡")
        default: return ""
        }
    }

    /// 첫 단계: 💬로 👋 인사하기
    static var greetText: String {
        tr("👋 대전 시작! 먼저 상대에게 인사해 볼까요?\n👆 오른쪽 위 💬 버튼을 누르고 👋 안녕!을 골라요", "👋 The battle begins! Say hi to your opponent first.\n👆 Tap 💬 at the top right and pick 👋 Hi!", zh: "👋 对战开始！先和对手打个招呼吧\n👆 点右上角的 💬，选 👋 你好！", hi: "👋 मुकाबला शुरू! पहले विरोधी को नमस्ते कहें।\n👆 ऊपर दाईं ओर 💬 दबाएँ और 👋 नमस्ते चुनें!", es: "👋 ¡Empieza la batalla! Primero saluda a tu rival.\n👆 Toca 💬 arriba a la derecha y elige 👋 ¡Hola!", fr: "👋 Le combat commence ! Dis d’abord bonjour à ton adversaire.\n👆 Touche 💬 en haut à droite et choisis 👋 Salut !", ar: "👋 بدأت المباراة! قل مرحبًا لخصمك أولًا.\n👆 اضغط 💬 أعلى اليسار واختر 👋 مرحبًا!", de: "👋 Das Duell beginnt! Sag deinem Gegner zuerst Hallo.\n👆 Tippe oben rechts auf 💬 und wähle 👋 Hallo!", pt: "👋 A batalha começou! Primeiro diga oi ao rival.\n👆 Toque em 💬 no canto superior direito e escolha 👋 Oi!", ru: "👋 Бой начинается! Сначала поздоровайтесь с соперником.\n👆 Нажмите 💬 вверху справа и выберите 👋 Привет!", ja: "👋 対戦スタート！まず相手にあいさつしよう\n👆 右上の💬をタップして👋やあ！を選んでね", th: "👋 เริ่มแข่งแล้ว! ทักทายคู่แข่งก่อนกัน\n👆 แตะ 💬 มุมขวาบน แล้วเลือก 👋 หวัดดี!", vi: "👋 Trận đấu bắt đầu! Hãy chào đối thủ trước nhé\n👆 Nhấn 💬 góc trên bên phải rồi chọn 👋 Xin chào!", id: "👋 Laga dimulai! Sapa lawanmu dulu, yuk\n👆 Ketuk 💬 di kanan atas lalu pilih 👋 Hai!", tw: "👋 對戰開始！先和對手打個招呼吧\n👆 點右上角的 💬，選 👋 你好！")
    }

    /// 인사 단계까지 센 전체 단계 수
    static var totalSteps: Int { moves.count + 1 }

    /// 화면에 보이는 단계 번호: 인사 단계가 1번, 방울 단계는 2번부터
    static func number(_ step: Int, greet: Bool) -> Int { greet ? 1 : step + 2 }

    /// 상대 차례에 보여 줄 말
    static var opponentText: String {
        tr("🤔 이번엔 상대 차례! 상대도 나를 공격해요…", "🤔 Their turn now! They attack you too…", zh: "🤔 轮到对手了！对手也会攻击你…", hi: "🤔 अब उनकी बारी! वे भी आप पर हमला करते हैं…", es: "🤔 ¡Ahora es su turno! Ellos también te atacan…", fr: "🤔 À son tour ! Il t’attaque aussi…", ar: "🤔 الآن دورهم! سيهاجمونك أيضًا…", de: "🤔 Jetzt sind sie dran! Sie greifen dich auch an …", pt: "🤔 Agora é a vez dele! Ele também ataca você…", ru: "🤔 Теперь его ход! Он тоже атакует…", ja: "🤔 今度は相手の番！相手も攻撃してくるよ…", th: "🤔 ตาเขาแล้ว! เขาก็โจมตีคุณเหมือนกัน…", vi: "🤔 Đến lượt họ! Họ cũng tấn công bạn…", id: "🤔 Giliran lawan! Dia juga menyerangmu…", tw: "🤔 輪到對手了！對手也會攻擊你…")
    }
}

/// 게임 화면 위 안내: 말풍선 + 가리키는 손가락 + 건너뛰기.
/// [centers]의 키: 방울은 "cat0" 처럼, 버튼은 "split" · "revive".
struct TutorialGuide: View {
    let step: Int
    let mySide: Side
    let myTurn: Bool
    let selected: Int?
    let centers: [String: CGPoint]
    /// 강조할 자리의 반지름 (방울 원 · 버튼 크기)
    var radii: [String: CGFloat] = [:]
    let onSkip: () -> Void
    /// 첫 단계: 💬 버튼을 가리키며 👋 인사 안내
    var greet = false
    /// 다른 곳을 누를 때마다 늘어나서 동그라미가 다시 조여 옴
    @State private var misses = 0

    private var picked: Bool {
        switch TutorialScript.moves[step] {
        case let .add(from, _, _): return selected == from
        case let .split(from): return selected == from
        case .revive: return false
        }
    }

    private var targetKey: String? {
        if greet { return "emote" }
        guard myTurn else { return nil }
        switch TutorialScript.moves[step] {
        case let .add(from, toOpp, to): return picked ? "\(toOpp ? mySide.opponent : mySide)\(to)" : "\(mySide)\(from)"
        case let .split(from): return picked ? "split" : "\(mySide)\(from)"
        case .revive: return "revive"
        }
    }

    var body: some View {
        guard step < TutorialScript.moves.count else { return AnyView(EmptyView()) }
        let key = targetKey
        let isButton = key == "split" || key == "revive" || key == "emote"
        let total = TutorialScript.totalSteps
        let n = TutorialScript.number(step, greet: greet)
        return AnyView(ZStack(alignment: .topTrailing) {
            // 🔦 화면 밖에서 빠르게 줄어들며 눌러야 할 곳에 동그라미 (다른 곳을 누르면 다시)
            if let key, let c = centers[key] {
                Spotlight(center: c, radius: (radii[key] ?? 40) + (isButton ? 10 : 16), focusKey: key, replay: misses) {
                    misses += 1
                    UIImpactFeedbackGenerator(style: .light).impactOccurred()
                }
            }
            if let key, let c = centers[key] {
                TimelineView(.animation) { tl in
                    let bob = CGFloat(0.5 + 0.5 * sin(tl.date.timeIntervalSinceReferenceDate * 5))
                    Text("👆").font(.system(size: 52)).position(x: c.x + 4, y: c.y + (isButton ? 30 : 40) + bob * 14)
                }
                .allowsHitTesting(false)
            }
            VStack(spacing: 6) {
                Text(tr("🎓 튜토리얼 \(n)/\(total)", "🎓 Tutorial \(n)/\(total)", zh: "🎓 教程 \(n)/\(total)", hi: "🎓 ट्यूटोरियल \(n)/\(total)", es: "🎓 Tutorial \(n)/\(total)", fr: "🎓 Tutoriel \(n)/\(total)", ar: "🎓 الدرس التعليمي \(n)/\(total)", de: "🎓 Tutorial \(n)/\(total)", pt: "🎓 Tutorial \(n)/\(total)", ru: "🎓 Обучение \(n)/\(total)", ja: "🎓 チュートリアル \(n)/\(total)", th: "🎓 บทสอน \(n)/\(total)", vi: "🎓 Hướng dẫn \(n)/\(total)", id: "🎓 Tutorial \(n)/\(total)", tw: "🎓 教學 \(n)/\(total)"))
                    .font(.system(size: 13, weight: .black)).foregroundColor(.white)
                    .padding(.horizontal, 12).padding(.vertical, 4)
                    .background(Capsule().fill(UiColor.accent))
                Text(greet ? TutorialScript.greetText : myTurn ? TutorialScript.text(step, selected: picked) : TutorialScript.opponentText)
                    .font(.system(size: 17, weight: .black)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                    .padding(.horizontal, 16).padding(.vertical, 10)
                    .background(RoundedRectangle(cornerRadius: 18).fill(.white))
            }
            .frame(maxWidth: .infinity)
            .padding(.horizontal, 20).padding(.top, 290)
            .allowsHitTesting(false)
            Button(action: onSkip) {
                Text(tr("건너뛰기 ›", "Skip ›", zh: "跳过 ›", hi: "छोड़ें ›", es: "Saltar ›", fr: "Passer ›", ar: "تخطَّ ›", de: "Überspringen ›", pt: "Pular ›", ru: "Пропустить ›", ja: "スキップ ›", th: "ข้าม ›", vi: "Bỏ qua ›", id: "Lewati ›", tw: "跳過 ›"))
                    .font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.text.opacity(0.7))
                    .padding(.horizontal, 12).padding(.vertical, 6)
                    .background(Capsule().fill(.white.opacity(0.8)))
            }
            .buttonStyle(.plain)
            // 오른쪽 위 💬 · 🔊 버튼을 가리지 않게 그 왼쪽에
            .padding(.top, 4).padding(.trailing, 124)
        })
    }
}

/// 🔦 눌러야 할 곳만 동그랗게 밝히고 나머지는 어둡게.
/// 화면을 다 덮는 큰 원에서 빠르게 조여 들어와 [center]에 멈춤.
/// 원 안을 누르면 아래 버튼·방울로 그대로 전달되고, 원 밖을 누르면 막고 [onMiss] (다시 조여 옴).
private struct Spotlight: View {
    let center: CGPoint
    let radius: CGFloat
    /// 바뀌면 (다음 단계) 다시 화면 밖에서 조여 옴
    let focusKey: String
    /// 늘어나면 (다른 곳을 누름) 다시 조여 옴
    let replay: Int
    let onMiss: () -> Void
    @State private var progress: CGFloat = 0

    var body: some View {
        GeometryReader { geo in
            // 안전 영역까지 덮으므로 "game" 좌표(방울 위치)를 이 뷰 좌표로 옮김
            let o = geo.frame(in: .named("game")).origin
            let c = CGPoint(x: center.x - o.x, y: center.y - o.y)
            let far = hypot(geo.size.width, geo.size.height) + 40
            ZStack {
                SpotlightHole(center: c, radius: radius, far: far, progress: progress)
                    .fill(Color(hex: 0x302040, alpha: 0.55), style: FillStyle(eoFill: true))
                SpotlightRing(center: c, radius: radius, far: far, progress: progress)
                    .stroke(UiColor.gold, lineWidth: 4)
                    .shadow(color: UiColor.gold.opacity(0.8), radius: 8)
                // 멈춘 뒤엔 숨 쉬듯 퍼지는 고리
                TimelineView(.animation) { tl in
                    let t = CGFloat(tl.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1.2) / 1.2)
                    Circle().stroke(Color.white.opacity(Double(1 - t) * 0.8), lineWidth: 3)
                        .frame(width: (radius + t * 18) * 2, height: (radius + t * 18) * 2)
                        .position(c)
                        .opacity(progress >= 1 ? 1 : 0)
                }
                .allowsHitTesting(false)
            }
            // 원 밖만 터치를 받음 (원 안은 아래로 통과)
            .contentShape(SpotlightHole(center: c, radius: radius, far: far, progress: 1), eoFill: true)
            .onTapGesture { onMiss() }
        }
        .ignoresSafeArea()
        .onAppear(perform: focus)
        .onChange(of: focusKey) { _ in focus() }
        .onChange(of: replay) { _ in focus() }
    }

    private func focus() {
        var t = Transaction()
        t.disablesAnimations = true
        withTransaction(t) { progress = 0 }
        DispatchQueue.main.async {
            withAnimation(.easeOut(duration: 0.45)) { progress = 1 }
        }
    }
}

/// 화면 전체 − 원 (even-odd로 채우면 원만 뚫림)
private struct SpotlightHole: Shape {
    let center: CGPoint
    let radius: CGFloat
    let far: CGFloat
    var progress: CGFloat
    var animatableData: CGFloat {
        get { progress }
        set { progress = newValue }
    }

    func path(in rect: CGRect) -> Path {
        let r = far + (radius - far) * progress
        var p = Path(rect.insetBy(dx: -far, dy: -far))
        p.addEllipse(in: CGRect(x: center.x - r, y: center.y - r, width: r * 2, height: r * 2))
        return p
    }
}

/// 조여 오는 원 테두리
private struct SpotlightRing: Shape {
    let center: CGPoint
    let radius: CGFloat
    let far: CGFloat
    var progress: CGFloat
    var animatableData: CGFloat {
        get { progress }
        set { progress = newValue }
    }

    func path(in rect: CGRect) -> Path {
        let r = far + (radius - far) * progress
        return Path(ellipseIn: CGRect(x: center.x - r, y: center.y - r, width: r * 2, height: r * 2))
    }
}

/// 끝난 뒤 안내 한 장
private struct TutorialPage {
    let emoji: String
    let title: String
    let lines: [String]
    var showCritters = false
}

private func tutorialPages() -> [TutorialPage] {
    let levels = AiLevel.allCases.map { $0.label }.joined(separator: " · ")
    let splits = GameLogic.maxSplits, revives = Shop.maxRevivesPerGame
    return [
        TutorialPage(emoji: "🎉", title: tr("승리! 기본은 끝!", "Victory! You know the basics!", zh: "胜利！基础学会了！", hi: "जीत! आपने बुनियादी बातें सीख लीं!", es: "¡Victoria! ¡Ya sabes lo básico!", fr: "Victoire ! Tu connais les bases !", ar: "فوز! تعلّمت الأساسيات!", de: "Sieg! Du kennst die Grundlagen!", pt: "Vitória! Você já sabe o básico!", ru: "Победа! Основы вы знаете!", ja: "勝利！基本はばっちり！", th: "ชนะ! คุณรู้พื้นฐานแล้ว!", vi: "Chiến thắng! Bạn đã nắm cơ bản!", id: "Menang! Kamu sudah paham dasarnya!", tw: "勝利！基礎學會了！"), lines: [
            tr("⚔️ 공격하면 상대 방울에 더해져요. 상대도 똑같이 나를 공격해요", "⚔️ Attacking adds to their bubble. They attack you the same way",
               zh: "⚔️ 攻击会加到对手的泡泡上，对手也会这样攻击你", hi: "⚔️ हमला करने पर आपकी गिनती उनके बबल में जुड़ती है। वे भी ऐसे ही हमला करते हैं", es: "⚔️ Atacar suma a su burbuja. Ellos te atacan igual", fr: "⚔️ Attaquer ajoute à sa bulle. Il t’attaque de la même façon", ar: "⚔️ الهجوم يضيف عددك إلى فقاعتهم. وهم يهاجمونك بالطريقة نفسها", de: "⚔️ Angreifen addiert zu ihrer Blase. Sie greifen dich genauso an", pt: "⚔️ Atacar soma na bolha dele. Ele ataca você do mesmo jeito", ru: "⚔️ Атака прибавляет к его пузырю. Он атакует вас так же", ja: "⚔️ 攻撃すると相手のバブルに足される。相手も同じように攻撃してくるよ", th: "⚔️ โจมตีคือการบวกเข้าฟองของเขา เขาก็โจมตีคุณแบบเดียวกัน", vi: "⚔️ Tấn công là cộng vào bong bóng của họ. Họ cũng tấn công bạn như vậy", id: "⚔️ Menyerang berarti menambah ke gelembung lawan. Lawan juga menyerangmu begitu", tw: "⚔️ 攻擊會加到對手的泡泡上，對手也會這樣攻擊你"),
            tr("💥 5마리 이상이 되면 펑! 방울 2개가 다 터지면 져요", "💥 5 or more = POP! Lose both bubbles and you lose",
               zh: "💥 达到5只就砰！两个泡泡都破了就输了", hi: "💥 5 या ज़्यादा = फट! दोनों बबल गए तो आप हारे", es: "💥 ¡5 o más = PUM! Si pierdes las dos burbujas, pierdes", fr: "💥 5 ou plus = POP ! Perds tes deux bulles et tu perds", ar: "💥 5 أو أكثر = انفجار! إذا خسرت الفقاعتين تخسر", de: "💥 Ab 5 = PLOPP! Verlierst du beide Blasen, hast du verloren", pt: "💥 5 ou mais = POP! Perdeu as duas bolhas, perdeu a partida", ru: "💥 5 и больше = ХЛОП! Потеряли оба пузыря — проиграли", ja: "💥 5匹以上でパン！バブルが2つとも割れたら負け", th: "💥 5 ขึ้นไป = ป๊อป! ฟองหมดทั้ง 2 คือแพ้", vi: "💥 Từ 5 trở lên = BỤP! Mất cả 2 bong bóng là thua", id: "💥 5 atau lebih = POP! Kedua gelembung habis berarti kalah", tw: "💥 達到5隻就砰！兩個泡泡都破了就輸了"),
            tr("✂️ 분할: 남은 방울이 짝수(2·4마리)이고 다른 방울이 0일 때만 반으로 나눠요. 한 판에 \(splits)번까지!",
               "✂️ Split: only when your bubble is even (2 or 4) and the other is empty, halve it. Up to \(splits) per game!",
               zh: "✂️ 分裂：只有剩下的泡泡是偶数（2或4只）且另一个为0时才能对半分，每局最多\(splits)次！", hi: "✂️ बाँटना: सिर्फ़ तब जब आपका बबल सम (2 या 4) हो और दूसरा खाली हो, उसे आधा करें। हर गेम में अधिकतम \(splits)!", es: "✂️ Dividir: solo cuando tu burbuja es par (2 o 4) y la otra está vacía, pártela a la mitad. ¡Hasta \(splits) por partida!", fr: "✂️ Diviser : seulement si ta bulle est paire (2 ou 4) et l’autre vide, coupe-la en deux. Jusqu’à \(splits) par partie !", ar: "✂️ التقسيم: فقط عندما تكون فقاعتك زوجية (2 أو 4) والأخرى فارغة، قسّمها نصفين. حتى \(splits) في كل مباراة!", de: "✂️ Teilen: nur wenn deine Blase gerade ist (2 oder 4) und die andere leer, halbiere sie. Bis zu \(splits) pro Spiel!", pt: "✂️ Dividir: só quando sua bolha é par (2 ou 4) e a outra está vazia, divida ao meio. Até \(splits) por partida!", ru: "✂️ Деление: только если в пузыре чётное число (2 или 4), а другой пуст, — разделите пополам. До \(splits) за игру!", ja: "✂️ 分割：残りが偶数(2·4匹)で、もう片方が0の時だけ半分に。1試合\(splits)回まで！", th: "✂️ แยก: เฉพาะตอนฟองเป็นจำนวนคู่ (2 หรือ 4) และอีกฟองว่าง แบ่งครึ่ง สูงสุด \(splits) ครั้งต่อเกม!", vi: "✂️ Chia: chỉ khi bong bóng là số chẵn (2 hoặc 4) và cái kia trống, chia đôi. Tối đa \(splits) lần mỗi trận!", id: "✂️ Belah: hanya saat gelembung genap (2 atau 4) dan yang lain kosong, bagi dua. Maks \(splits) per laga!", tw: "✂️ 分裂：只有剩下的泡泡是偶數（2或4隻）且另一個為0時才能對半分，每局最多\(splits)次！"),
            tr("💖 부활물약: 상점에서 사는 소모품이에요. 쓸 때마다 1개씩 없어지고, 터진 방울을 1마리로 살려요. 한 판 최대 \(revives)번 (랜덤 매칭 1번)",
               "💖 Revive potion: a consumable you buy in the shop. Each use spends one and brings a popped bubble back with 1. Up to \(revives) per game (1 in random matches)",
               zh: "💖 复活药水：在商店购买的消耗品，每用一次少一个，让破掉的泡泡以1只复活。每局最多\(revives)次（随机匹配1次）", hi: "💖 रिवाइव पोशन: दुकान से खरीदी जाने वाली उपभोग्य चीज़। हर इस्तेमाल पर एक खर्च होता है और फटा बबल 1 के साथ लौटता है। हर गेम में अधिकतम \(revives) (रैंडम मैच में 1)", es: "💖 Poción de revivir: un consumible de la tienda. Cada uso gasta una y revive una burbuja reventada con 1. Hasta \(revives) por partida (1 en partidas aleatorias)", fr: "💖 Potion de résurrection : un consommable de la boutique. Chaque utilisation en dépense une et ramène une bulle éclatée avec 1. Jusqu’à \(revives) par partie (1 en match aléatoire)", ar: "💖 جرعة الإحياء: مادة استهلاكية تُشترى من المتجر. كل استخدام يستهلك واحدة ويعيد فقاعة منفجرة بـ 1. حتى \(revives) في كل مباراة (1 في المباريات العشوائية)", de: "💖 Wiederbelebungstrank: ein Verbrauchsgegenstand aus dem Shop. Jede Nutzung verbraucht einen und holt eine geplatzte Blase mit 1 zurück. Bis zu \(revives) pro Spiel (1 im Zufallsmatch)", pt: "💖 Poção de reviver: um consumível da loja. Cada uso gasta uma e traz uma bolha estourada de volta com 1. Até \(revives) por partida (1 em partidas aleatórias)", ru: "💖 Зелье оживления: расходник из магазина. Каждое использование тратит одно и возвращает лопнувший пузырь с 1. До \(revives) за игру (1 в случайном матче)", ja: "💖 復活薬：ショップで買う消耗品。使うたびに1個減り、割れたバブルを1匹で復活。1試合最大\(revives)回（ランダムは1回）", th: "💖 ยาชุบชีวิต: ของใช้แล้วหมดที่ซื้อในร้านค้า ใช้ครั้งละ 1 ทำให้ฟองที่แตกกลับมาพร้อม 1 สูงสุด \(revives) ครั้งต่อเกม (จับคู่สุ่ม 1 ครั้ง)", vi: "💖 Thuốc hồi sinh: vật phẩm tiêu hao mua ở cửa hàng. Mỗi lần dùng 1 chai để đưa bong bóng đã vỡ trở lại với 1. Tối đa \(revives) lần mỗi trận (1 ở trận ngẫu nhiên)", id: "💖 Ramuan hidup: barang habis pakai dari toko. Tiap pakai menghabiskan satu dan mengembalikan gelembung pecah dengan 1. Maks \(revives) per laga (1 di laga acak)", tw: "💖 復活藥水：在商店購買的消耗品，每用一次少一個，讓破掉的泡泡以1隻復活。每局最多\(revives)次（隨機配對1次）"),
            WrapText.tutorial,
            tr("⏱ 온라인 대전은 한 턴 20초! 시간을 넘기면 패배예요", "⏱ Online turns are 20s. Run out of time and you lose!",
               zh: "⏱ 在线对战每回合20秒，超时判负！", hi: "⏱ ऑनलाइन बारी 20 सेकंड की है। समय खत्म तो आप हारे!", es: "⏱ Los turnos en línea son de 20 s. ¡Si se acaba el tiempo, pierdes!", fr: "⏱ En ligne, un tour dure 20 s. Temps écoulé = défaite !", ar: "⏱ الدور عبر الإنترنت 20 ث. إذا نفد الوقت تخسر!", de: "⏱ Online dauert ein Zug 20 s. Läuft die Zeit ab, verlierst du!", pt: "⏱ Online, cada turno tem 20 s. Se o tempo acabar, você perde!", ru: "⏱ В онлайне ход длится 20 с. Время вышло — поражение!", ja: "⏱ オンライン対戦は1ターン20秒！時間切れで負け", th: "⏱ ออนไลน์ตาละ 20 วิ หมดเวลาคือแพ้!", vi: "⏱ Mỗi lượt online 20s. Hết giờ là thua!", id: "⏱ Giliran online 20 dtk. Waktu habis berarti kalah!", tw: "⏱ 線上對戰每回合20秒，超時判負！"),
        ]),
        TutorialPage(emoji: "🎮", title: tr("이렇게 대전해요", "Ways to play", zh: "对战方式", hi: "खेलने के तरीके", es: "Formas de jugar", fr: "Modes de jeu", ar: "طرق اللعب", de: "Spielarten", pt: "Modos de jogar", ru: "Как играть", ja: "対戦のしかた", th: "วิธีแข่ง", vi: "Các cách chơi", id: "Cara bermain", tw: "對戰方式"), lines: [
            tr("🎲 랜덤 매칭: 전 세계의 모르는 상대와 1:1! 이기면 +\(Shop.winPoints)점, 지면 -\(Shop.losePoints)점",
               "🎲 Random Match: 1:1 with a stranger anywhere in the world! Win +\(Shop.winPoints), lose -\(Shop.losePoints)",
               zh: "🎲 随机匹配：和世界各地的陌生人 1:1！胜 +\(Shop.winPoints)，负 -\(Shop.losePoints)", hi: "🎲 रैंडम मैच: दुनिया में कहीं के भी अजनबी से 1:1! जीत +\(Shop.winPoints), हार -\(Shop.losePoints)", es: "🎲 Partida aleatoria: ¡1:1 con un desconocido de cualquier parte del mundo! Gana +\(Shop.winPoints), pierde -\(Shop.losePoints)", fr: "🎲 Match aléatoire : 1:1 contre un inconnu du monde entier ! Victoire +\(Shop.winPoints), défaite -\(Shop.losePoints)", ar: "🎲 مباراة عشوائية: 1:1 مع غريب من أي مكان في العالم! فوز +\(Shop.winPoints)، خسارة -\(Shop.losePoints)", de: "🎲 Zufallsmatch: 1:1 gegen Fremde aus aller Welt! Sieg +\(Shop.winPoints), Niederlage -\(Shop.losePoints)", pt: "🎲 Partida aleatória: 1:1 com alguém de qualquer lugar do mundo! Vitória +\(Shop.winPoints), derrota -\(Shop.losePoints)", ru: "🎲 Случайный матч: 1:1 с незнакомцем со всего мира! Победа +\(Shop.winPoints), поражение -\(Shop.losePoints)", ja: "🎲 ランダムマッチ：世界のだれかと1対1！勝ち +\(Shop.winPoints)点、負け -\(Shop.losePoints)点", th: "🎲 จับคู่สุ่ม: 1:1 กับคนแปลกหน้าทั่วโลก! ชนะ +\(Shop.winPoints) แพ้ -\(Shop.losePoints)", vi: "🎲 Ghép ngẫu nhiên: 1:1 với người lạ khắp thế giới! Thắng +\(Shop.winPoints), thua -\(Shop.losePoints)", id: "🎲 Laga Acak: 1:1 dengan orang asing di seluruh dunia! Menang +\(Shop.winPoints), kalah -\(Shop.losePoints)", tw: "🎲 隨機配對：和世界各地的陌生人 1:1！勝 +\(Shop.winPoints)，負 -\(Shop.losePoints)"),
            tr("🔁 10초 안에 상대가 없으면 AI(보통)와 먼저 대결해요. 이 판은 져도 감점 없고, 그동안에도 10분까지 사람을 찾다가 나타나면 바로 넘어가요",
               "🔁 No opponent in 10s? You play the Normal AI first — no points lost if you lose. We keep looking for up to 10 min and switch you over as soon as someone shows up",
               zh: "🔁 10 秒内没有对手就先和 AI（普通）对战，输了也不扣分。期间最多 10 分钟继续找真人，一出现就立刻切换", hi: "🔁 10 सेकंड में विरोधी नहीं मिला तो पहले AI (सामान्य) से खेलें — हारने पर अंक नहीं कटेंगे। 10 मिनट तक खोज जारी रहती है और कोई आते ही आप वहाँ चले जाते हैं", es: "🔁 ¿Sin rival en 10 s? Juegas primero contra la IA (Normal) y, si pierdes, no pierdes puntos. Seguimos buscando hasta 10 min y te cambiamos en cuanto aparezca alguien", fr: "🔁 Pas d’adversaire en 10 s ? Tu joues d’abord contre l’IA (Normal), sans perte de points si tu perds. On cherche encore jusqu’à 10 min et on te bascule dès que quelqu’un arrive", ar: "🔁 لا خصم خلال 10 ث؟ تلعب أولًا ضد الذكاء الاصطناعي (عادي) دون خسارة نقاط إن خسرت. نواصل البحث حتى 10 دقائق وننقلك فور ظهور أحد", de: "🔁 Kein Gegner in 10 s? Du spielst zuerst gegen die KI (Normal) – ohne Punktverlust bei einer Niederlage. Wir suchen bis zu 10 Min. weiter und wechseln, sobald jemand kommt", pt: "🔁 Sem rival em 10 s? Você joga antes contra a IA (Normal), sem perder pontos se perder. Seguimos procurando por até 10 min e trocamos assim que alguém aparecer", ru: "🔁 Нет соперника за 10 с? Сначала играете с ИИ (Нормально) — без потери очков при поражении. Поиск идёт ещё до 10 минут, и как только кто-то найдётся, вас переключат", ja: "🔁 10秒以内に相手がいなければ、まずAI（ふつう）と対戦。負けても減点なし。その間も最大10分まで人をさがし、見つかったらすぐ移ります", th: "🔁 ไม่มีคู่แข่งใน 10 วิ? เล่นกับ AI (ปกติ) ไปก่อน แพ้ก็ไม่เสียแต้ม ระหว่างนั้นจะหาคนต่อได้ถึง 10 นาที เจอเมื่อไหร่ย้ายไปทันที", vi: "🔁 Không có đối thủ trong 10s? Bạn đấu AI (Thường) trước, thua cũng không bị trừ điểm. Vẫn tìm người tới 10 phút và chuyển ngay khi có người", id: "🔁 Tak ada lawan dalam 10 dtk? Kamu lawan AI (Normal) dulu, kalah pun poin tidak berkurang. Pencarian berlanjut hingga 10 menit dan langsung pindah begitu ada orang", tw: "🔁 10 秒內沒有對手就先和 AI（普通）對戰，輸了也不扣分。期間最多 10 分鐘繼續找真人，一出現就立刻切換"),
            tr("👫 친구와 대전: 링크를 보내면 친구가 눌러 바로 1:1! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints)점)",
               "👫 Battle a Friend: send a link, they tap it, and you're 1:1! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints))",
               zh: "👫 好友对战：发送链接，好友点开马上 1:1！（+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints)）", hi: "👫 दोस्त से मुकाबला: लिंक भेजें, वे दबाएँ, और आप 1:1! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints))", es: "👫 Batalla con amigo: envía un enlace, tu amigo lo toca ¡y a jugar 1:1! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints))", fr: "👫 Combat entre amis : envoie un lien, ton ami le touche, et c’est parti en 1:1 ! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints))", ar: "👫 مباراة صديق: أرسل رابطًا، يضغطه، وتلعبان 1:1! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints))", de: "👫 Freundesduell: Link schicken, antippen lassen und schon geht’s 1:1 los! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints))", pt: "👫 Batalha com amigo: mande um link, ele toca e vocês jogam 1:1! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints))", ru: "👫 Бой с другом: отправьте ссылку, друг нажмёт — и вы играете 1:1! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints))", ja: "👫 友だちと対戦：リンクを送ればタップですぐ1対1！（+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints)点）", th: "👫 แข่งกับเพื่อน: ส่งลิงก์ เพื่อนแตะ แล้วแข่ง 1:1 เลย! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints))", vi: "👫 Đấu bạn bè: gửi link, bạn nhấn vào là đấu 1:1! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints))", id: "👫 Tanding Teman: kirim link, teman mengetuknya, langsung 1:1! (+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints))", tw: "👫 好友對戰：發送連結，好友點開馬上 1:1！（+\(Shop.friendWinPoints) / -\(Shop.friendLosePoints)）"),
            tr("🤖 AI 대전: \(levels) 중에 골라 언제든! 로그인하면 점수도 걸려요", "🤖 AI Battle: pick \(levels) and play anytime! Sign in to earn points too",
               zh: "🤖 AI 对战：从 \(levels) 中选择，随时开打！登录后还能得分", hi: "🤖 AI मुकाबला: \(levels) चुनें और कभी भी खेलें! साइन इन करने पर अंक भी मिलते हैं", es: "🤖 Batalla contra la IA: ¡elige \(levels) y juega cuando quieras! Inicia sesión para ganar puntos también", fr: "🤖 Combat contre l’IA : choisis \(levels) et joue quand tu veux ! Connecte-toi pour gagner des points aussi", ar: "🤖 مباراة الذكاء الاصطناعي: اختر \(levels) والعب في أي وقت! سجّل الدخول لتكسب نقاطًا أيضًا", de: "🤖 KI-Duell: wähle \(levels) und spiel jederzeit! Melde dich an, um auch Punkte zu sammeln", pt: "🤖 Batalha contra IA: escolha \(levels) e jogue quando quiser! Entre para ganhar pontos também", ru: "🤖 Бой с ИИ: выберите \(levels) и играйте когда угодно! Войдите, чтобы получать и очки", ja: "🤖 AI対戦：\(levels) から選んでいつでも！ログインすればポイントも", th: "🤖 แข่งกับ AI: เลือก \(levels) แล้วเล่นได้ทุกเมื่อ! เข้าสู่ระบบเพื่อรับแต้มด้วย", vi: "🤖 Đấu AI: chọn \(levels) và chơi bất cứ lúc nào! Đăng nhập để nhận điểm nữa", id: "🤖 Laga AI: pilih \(levels) dan main kapan saja! Masuk untuk dapat poin juga", tw: "🤖 AI 對戰：從 \(levels) 中選擇，隨時開打！登入後還能得分"),
            tr("💬 온라인 대전 중엔 오른쪽 위 💬 버튼으로 이모지를 보낼 수 있어요 (👋 안녕 · ⏰ 빨리빨리 · 👍 나이스 · 😱 으악). 상대 이모지는 🔇로 끌 수 있어요", "💬 In online battles, tap 💬 at the top right to send an emote (👋 Hi · ⏰ Hurry · 👍 Nice · 😱 Yikes). Mute your opponent's with 🔇",
               zh: "💬 在线对战时点右上角 💬 发送表情（👋 你好 · ⏰ 快点 · 👍 漂亮 · 😱 啊啊）。可用 🔇 屏蔽对手的表情", hi: "💬 ऑनलाइन मैच में ऊपर दाईं ओर 💬 दबाकर इमोजी भेजें (👋 नमस्ते · ⏰ जल्दी · 👍 बढ़िया · 😱 अरे)। 🔇 से विरोधी के इमोजी बंद करें", es: "💬 En partidas online, toca 💬 arriba a la derecha para enviar un emoji (👋 Hola · ⏰ Prisa · 👍 Bien · 😱 Ay). Silencia los del rival con 🔇", fr: "💬 En ligne, touche 💬 en haut à droite pour envoyer un émoji (👋 Salut · ⏰ Vite · 👍 Bien joué · 😱 Aïe). Masque ceux de l’adversaire avec 🔇", ar: "💬 في المباريات عبر الإنترنت، اضغط 💬 أعلى اليسار لإرسال رمز (👋 مرحبًا · ⏰ أسرع · 👍 رائع · 😱 يا إلهي). اكتم رموز الخصم بـ 🔇", de: "💬 Online tippst du oben rechts auf 💬, um ein Emoji zu senden (👋 Hallo · ⏰ Schneller · 👍 Stark · 😱 Oh nein). Mit 🔇 blendest du die des Gegners aus", pt: "💬 Online, toque em 💬 no canto superior direito para enviar um emoji (👋 Oi · ⏰ Anda · 👍 Boa · 😱 Ai). Silencie os do rival com 🔇", ru: "💬 В онлайн-боях нажмите 💬 справа вверху, чтобы отправить эмодзи (👋 Привет · ⏰ Быстрее · 👍 Отлично · 😱 Ой). Скрыть эмодзи соперника — 🔇", ja: "💬 オンライン対戦では右上の 💬 でスタンプを送れるよ（👋 やあ · ⏰ はやく · 👍 ナイス · 😱 うわっ）。相手のスタンプは 🔇 で非表示に", th: "💬 ตอนแข่งออนไลน์ แตะ 💬 มุมขวาบนเพื่อส่งอีโมจิ (👋 หวัดดี · ⏰ เร็วๆ · 👍 เยี่ยม · 😱 ว้าย) ปิดอีโมจิของคู่แข่งได้ด้วย 🔇", vi: "💬 Khi đấu online, nhấn 💬 góc trên bên phải để gửi biểu cảm (👋 Chào · ⏰ Nhanh lên · 👍 Hay quá · 😱 Úi). Tắt biểu cảm đối thủ bằng 🔇", id: "💬 Saat laga online, ketuk 💬 di kanan atas untuk kirim emoji (👋 Hai · ⏰ Cepat · 👍 Mantap · 😱 Waduh). Bisukan emoji lawan dengan 🔇", tw: "💬 線上對戰時點右上角 💬 發送表情（👋 你好 · ⏰ 快點 · 👍 漂亮 · 😱 啊啊）。可用 🔇 封鎖對手的表情"),
            tr("💡 처음엔 AI 쉬움으로 연습하고, 자신 있으면 랜덤 매칭에 도전해 보세요!", "💡 Warm up against the Easy AI, then try a Random Match when you're ready!",
               zh: "💡 先和简单 AI 练习，有信心了再挑战随机匹配！", hi: "💡 आसान AI से अभ्यास करें, फिर तैयार होने पर रैंडम मैच आज़माएँ!", es: "💡 Calienta contra la IA fácil y, cuando estés listo, ¡prueba una partida aleatoria!", fr: "💡 Échauffe-toi contre l’IA facile, puis tente un match aléatoire quand tu es prêt !", ar: "💡 تمرّن ضد الذكاء الاصطناعي السهل، ثم جرّب مباراة عشوائية عندما تكون مستعدًا!", de: "💡 Wärm dich gegen die leichte KI auf und probier dann ein Zufallsmatch!", pt: "💡 Aqueça contra a IA fácil e, quando estiver pronto, tente uma partida aleatória!", ru: "💡 Разомнитесь с лёгким ИИ, а когда будете готовы — попробуйте случайный матч!", ja: "💡 まずはAIのやさしいで練習して、自信がついたらランダムマッチへ！", th: "💡 อุ่นเครื่องกับ AI ง่ายก่อน พร้อมแล้วค่อยลองจับคู่สุ่ม!", vi: "💡 Khởi động với AI Dễ, sẵn sàng rồi thử trận ngẫu nhiên!", id: "💡 Pemanasan lawan AI Mudah, lalu coba Laga Acak saat siap!", tw: "💡 先和簡單 AI 練習，有信心了再挑戰隨機配對！"),
        ]),
        TutorialPage(emoji: "🏆", title: tr("랭킹과 계급", "Rankings & ranks", zh: "排行榜与等级", hi: "रैंकिंग और रैंक", es: "Rankings y rangos", fr: "Classements et rangs", ar: "الترتيب والرتب", de: "Rankings und Ränge", pt: "Rankings e ranks", ru: "Рейтинги и ранги", ja: "ランキングとランク", th: "อันดับและระดับ", vi: "Xếp hạng & hạng", id: "Peringkat & pangkat", tw: "排行榜與等級"), lines: [
            tr("📈 이기면 점수가 올라 로비의 🏆 누적 랭킹에 올라가요 (1분마다 갱신)", "📈 Wins raise your score and your spot on the lobby 🏆 all-time leaderboard (updates every minute)",
               zh: "📈 获胜会提升分数，登上大厅的 🏆 累计排行榜（每分钟更新）", hi: "📈 जीतने से आपका स्कोर और लॉबी के 🏆 ऑल-टाइम लीडरबोर्ड पर जगह बढ़ती है (हर मिनट अपडेट)", es: "📈 Ganar sube tu puntuación y tu puesto en el 🏆 ranking histórico del vestíbulo (se actualiza cada minuto)", fr: "📈 Gagner augmente ton score et ta place au 🏆 classement général du lobby (mis à jour chaque minute)", ar: "📈 الفوز يرفع نقاطك ومكانك في 🏆 لوحة المتصدرين الدائمة في الردهة (تتحدّث كل دقيقة)", de: "📈 Siege erhöhen deine Punkte und deinen Platz im 🏆 Gesamtranking der Lobby (minütlich aktualisiert)", pt: "📈 Vencer aumenta seus pontos e sua posição no 🏆 ranking geral do lobby (atualiza a cada minuto)", ru: "📈 Победы повышают очки и место в 🏆 общем рейтинге в лобби (обновляется каждую минуту)", ja: "📈 勝つとスコアが上がり、ロビーの🏆累計ランキングに載るよ（1分ごとに更新）", th: "📈 ชนะแล้วคะแนนเพิ่ม อันดับใน 🏆 กระดานตลอดกาลในล็อบบี้ก็ขึ้น (อัปเดตทุกนาที)", vi: "📈 Thắng sẽ tăng điểm và thứ hạng trên 🏆 bảng mọi thời đại ở sảnh (cập nhật mỗi phút)", id: "📈 Menang menaikkan skor dan posisimu di 🏆 peringkat sepanjang masa di lobi (diperbarui tiap menit)", tw: "📈 獲勝會提升分數，登上大廳的 🏆 累計排行榜（每分鐘更新）"),
            LimitedText.tutorialWeekly(LocalClock.weekdayTime(LocalClock.nextWeeklyReward())),
            tr("🎖 점수에 따라 계급이 올라가요. 계급이 높을수록 이길 때 보너스 점수가 더 붙어요!", "🎖 Your rank goes up with your score. Higher ranks earn bonus points on every win!",
               zh: "🎖 分数越高等级越高，等级越高获胜时的奖励分越多！", hi: "🎖 स्कोर के साथ रैंक बढ़ती है। ऊँची रैंक पर हर जीत में बोनस अंक!", es: "🎖 Tu rango sube con tu puntuación. ¡Los rangos altos ganan puntos extra en cada victoria!", fr: "🎖 Ton rang monte avec ton score. Les rangs élevés gagnent des points bonus à chaque victoire !", ar: "🎖 ترتفع رتبتك مع نقاطك. الرتب الأعلى تكسب نقاطًا إضافية مع كل فوز!", de: "🎖 Dein Rang steigt mit deinen Punkten. Höhere Ränge bekommen bei jedem Sieg Bonuspunkte!", pt: "🎖 Seu rank sobe com seus pontos. Ranks altos ganham pontos extras a cada vitória!", ru: "🎖 Ранг растёт вместе с очками. На высоких рангах за каждую победу — бонусные очки!", ja: "🎖 スコアでランクが上がる。ランクが高いほど勝った時のボーナスが増えるよ！", th: "🎖 ระดับจะขึ้นตามคะแนน ระดับสูงได้แต้มโบนัสทุกครั้งที่ชนะ!", vi: "🎖 Hạng tăng theo điểm. Hạng cao được thưởng điểm mỗi trận thắng!", id: "🎖 Pangkat naik seiring skor. Pangkat tinggi dapat bonus poin tiap menang!", tw: "🎖 分數越高等級越高，等級越高獲勝時的獎勵分越多！"),
            Rank.allCases.map { $0.emoji }.joined(separator: " → "),
        ]),
        TutorialPage(emoji: "🛒", title: tr("상점과 캐릭터", "Shop & characters", zh: "商店与角色", hi: "दुकान और किरदार", es: "Tienda y personajes", fr: "Boutique et persos", ar: "المتجر والشخصيات", de: "Shop und Figuren", pt: "Loja e personagens", ru: "Магазин и персонажи", ja: "ショップとキャラ", th: "ร้านค้าและตัวละคร", vi: "Cửa hàng & nhân vật", id: "Toko & karakter", tw: "商店與角色"), lines: [
            WrapText.tutorialShop,
            tr("💖 부활물약 · 🚀 ×3 부스터 · ✏️ 닉네임 변경권을 💰 상점 포인트나 점수로 사요", "💖 Revive potions · 🚀 x3 boosters · ✏️ rename tickets, bought with 💰 shop points or score",
               zh: "💖 复活药水 · 🚀 ×3 加成 · ✏️ 改名券，可用 💰 商店积分或分数购买", hi: "💖 रिवाइव पोशन · 🚀 ×3 बूस्टर · ✏️ निकनेम टिकट, 💰 शॉप पॉइंट या स्कोर से खरीदें", es: "💖 Pociones de revivir · 🚀 potenciadores x3 · ✏️ cupones de cambio, con 💰 puntos de tienda o puntos", fr: "💖 Potions de résurrection · 🚀 boosters x3 · ✏️ tickets de pseudo, avec 💰 points boutique ou score", ar: "💖 جرعات الإحياء · 🚀 المضاعِفات ×3 · ✏️ تذاكر تغيير الاسم، تُشترى بـ 💰 نقاط المتجر أو بنقاطك", de: "💖 Wiederbelebungstränke · 🚀 x3-Booster · ✏️ Namenstickets, mit 💰 Shop-Punkten oder Punkten", pt: "💖 Poções de reviver · 🚀 boosters x3 · ✏️ cupons de troca, com 💰 pontos da loja ou pontos", ru: "💖 Зелья оживления · 🚀 бустеры x3 · ✏️ талоны на смену ника — за 💰 очки магазина или очки", ja: "💖 復活薬 · 🚀 ×3ブースター · ✏️ ニックネーム変更券を💰ポイントやスコアで買えるよ", th: "💖 ยาชุบชีวิต · 🚀 บูสเตอร์ x3 · ✏️ ตั๋วเปลี่ยนชื่อ ซื้อด้วย 💰 แต้มร้านค้าหรือคะแนน", vi: "💖 Thuốc hồi sinh · 🚀 booster x3 · ✏️ vé đổi tên, mua bằng 💰 điểm cửa hàng hoặc điểm hạng", id: "💖 Ramuan hidup · 🚀 booster x3 · ✏️ tiket ganti nama, dibeli dengan 💰 poin toko atau skor", tw: "💖 復活藥水 · 🚀 ×3 加成 · ✏️ 改名券，可用 💰 商店積分或分數購買"),
            tr("⏰ 시계 햄스터(소모품): 랜덤 매칭에서 상대의 턴 시간을 줄여요 (1판에 1개)", "⏰ Time Hamsters (consumable): shorten your opponent's turn in random matches (1 per game)",
               zh: "⏰ 时间仓鼠（消耗品）：随机匹配中缩短对手的回合时间（每局1个）", hi: "⏰ टाइम हैम्स्टर (उपभोग्य): रैंडम मैच में विरोधी की बारी छोटी करते हैं (हर गेम में 1)", es: "⏰ Hámsteres del tiempo (consumibles): acortan el turno de tu rival en partidas aleatorias (1 por partida)", fr: "⏰ Hamsters du temps (consommables) : raccourcissent le tour de l’adversaire en match aléatoire (1 par partie)", ar: "⏰ هامستر الوقت (استهلاكي): يقصّر دور خصمك في المباريات العشوائية (1 لكل مباراة)", de: "⏰ Zeithamster (Verbrauch): verkürzen den Zug deines Gegners im Zufallsmatch (1 pro Spiel)", pt: "⏰ Hamsters do tempo (consumíveis): encurtam o turno do rival em partidas aleatórias (1 por partida)", ru: "⏰ Хомяки времени (расходники): сокращают ход соперника в случайных матчах (1 за игру)", ja: "⏰ とけいハムスター（消耗品）：ランダムマッチで相手のターン時間を短く（1試合1個）", th: "⏰ แฮมสเตอร์นาฬิกา (ใช้แล้วหมด): ทำให้ตาของคู่แข่งสั้นลงในจับคู่สุ่ม (เกมละ 1)", vi: "⏰ Hamster đồng hồ (tiêu hao): rút ngắn lượt đối thủ ở trận ngẫu nhiên (1 mỗi trận)", id: "⏰ Hamster Waktu (habis pakai): memperpendek giliran lawan di laga acak (1 per laga)", tw: "⏰ 時間倉鼠（消耗品）：隨機配對中縮短對手的回合時間（每局1個）"),
            tr("✨ 스킨은 한 번 사면 계속! 💰 복햄이 · 📜 출석 햄스터 · 🔥 불꽃 햄스터는 포인트 보너스, 🚩 연승 햄스터는 연승 리본",
               "✨ Skins are yours forever! 💰 Lucky · 📜 Check-in · 🔥 Fire Hamsters give point bonuses, 🚩 Streak Hamster wears win-streak ribbons",
               zh: "✨ 皮肤买一次永久拥有！💰 招财仓鼠 · 📜 签到仓鼠 · 🔥 火焰仓鼠有积分奖励，🚩 连胜仓鼠戴连胜丝带", hi: "✨ स्किन हमेशा आपकी! 💰 लकी · 📜 हाज़िरी · 🔥 आग हैम्स्टर अंक बोनस देते हैं, 🚩 जीत हैम्स्टर लगातार जीत के रिबन पहनता है", es: "✨ ¡Los aspectos son tuyos para siempre! 💰 Suerte · 📜 Asistente · 🔥 Fuego dan bonus de puntos, y 🚩 Hámster racha luce lazos de racha", fr: "✨ Les skins sont à toi pour toujours ! 💰 Porte-bonheur · 📜 Présence · 🔥 Feu donnent des bonus de points, 🚩 Hamster série porte des rubans de séries", ar: "✨ المظاهر لك إلى الأبد! هامستر 💰 الحظ · 📜 الحضور · 🔥 النار يمنح مكافآت نقاط، و🚩 هامستر الانتصارات يرتدي أشرطة الانتصارات المتتالية", de: "✨ Skins gehören dir für immer! 💰 Glücks- · 📜 Check-in- · 🔥 Feuerhamster geben Punktebonus, 🚩 Siegeshamster trägt Siegesschleifen", pt: "✨ As skins são suas para sempre! 💰 Sorte · 📜 Presença · 🔥 Fogo dão bônus de pontos, e 🚩 Hamster da sequência usa laços de vitória", ru: "✨ Скины ваши навсегда! 💰 Удача · 📜 Отметка · 🔥 Огненный дают бонусные очки, а 🚩 Хомяк-серия носит ленточки за серии", ja: "✨ スキンは買い切り！💰 まねきハムスター · 📜 しゅっせきハムスター · 🔥 ほのおハムスターはポイントボーナス、🚩 れんしょうハムスターは連勝リボン", th: "✨ สกินเป็นของคุณตลอดไป! แฮมสเตอร์ 💰 นำโชค · 📜 เช็กอิน · 🔥 ไฟ ให้โบนัสแต้ม 🚩 แฮมสเตอร์ชนะรวดได้ริบบิ้นชนะรวด", vi: "✨ Skin là của bạn mãi mãi! Hamster 💰 May mắn · 📜 Điểm danh · 🔥 Lửa cho thưởng điểm, 🚩 Hamster chuỗi thắng đeo ruy băng chuỗi thắng", id: "✨ Skin milikmu selamanya! Hamster 💰 Hoki · 📜 Absen · 🔥 Api memberi bonus poin, 🚩 Hamster Beruntun memakai pita beruntun", tw: "✨ 造型買一次永久擁有！💰 招財倉鼠 · 📜 簽到倉鼠 · 🔥 火焰倉鼠有積分獎勵，🚩 連勝倉鼠戴連勝絲帶"),
            tr("🦄 유니콘 햄스터는 팔지 않아요. 다이아 계급이 되면 무료!", "🦄 The Unicorn Hamster isn't for sale. Reach Diamond rank to get it free!",
               zh: "🦄 独角兽仓鼠不出售，达到钻石等级即可免费获得！", hi: "🦄 यूनिकॉर्न हैम्स्टर बिक्री के लिए नहीं है। डायमंड रैंक पर पहुँचें और मुफ़्त पाएँ!", es: "🦄 El Hámster unicornio no se vende. ¡Llega al rango Diamante y consíguelo gratis!", fr: "🦄 Le Hamster licorne n’est pas à vendre. Atteins le rang Diamant pour l’avoir gratuitement !", ar: "🦄 هامستر وحيد القرن ليس للبيع. ابلغ رتبة الماس لتحصل عليه مجانًا!", de: "🦄 Den Einhorn-Hamster gibt’s nicht zu kaufen. Erreiche Diamant und hol ihn dir gratis!", pt: "🦄 O Hamster unicórnio não está à venda. Chegue ao rank Diamante e ganhe de graça!", ru: "🦄 Хомяк-единорог не продаётся. Достигните ранга «Алмаз» — и он ваш бесплатно!", ja: "🦄 ユニコーンハムスターは非売品。ダイヤランクになれば無料！", th: "🦄 แฮมสเตอร์ยูนิคอร์นไม่ขาย ถึงระดับเพชรแล้วได้ฟรี!", vi: "🦄 Hamster Kỳ lân không bán. Lên hạng Kim cương để nhận miễn phí!", id: "🦄 Hamster Unicorn tidak dijual. Capai pangkat Berlian untuk dapat gratis!", tw: "🦄 獨角獸倉鼠不出售，達到鑽石等級即可免費獲得！"),
            tr("👆 산 캐릭터는 로비에서 내 캐릭터를 눌러 바로 바꿔요", "👆 Tap your character in the lobby to switch to one you own",
               zh: "👆 在大厅点你的角色即可换成已拥有的角色", hi: "👆 अपने किरदार में बदलने के लिए लॉबी में किरदार को दबाएँ", es: "👆 Toca tu personaje en el vestíbulo para cambiar a otro que tengas", fr: "👆 Touche ton perso dans le lobby pour passer à un autre que tu possèdes", ar: "👆 اضغط على شخصيتك في الردهة لتبدّلها بشخصية تملكها", de: "👆 Tippe in der Lobby auf deine Figur, um zu einer anderen zu wechseln", pt: "👆 Toque no seu personagem no lobby para trocar por outro que você tem", ru: "👆 Нажмите на персонажа в лобби, чтобы сменить его на другого из ваших", ja: "👆 買ったキャラはロビーで自分のキャラをタップしてすぐ変更", th: "👆 แตะตัวละครในล็อบบี้เพื่อเปลี่ยนเป็นตัวที่มี", vi: "👆 Chạm nhân vật ở sảnh để đổi sang nhân vật bạn có", id: "👆 Ketuk karaktermu di lobi untuk ganti ke yang kamu punya", tw: "👆 在大廳點你的角色即可換成已擁有的角色"),
        ], showCritters: true),
    ]
}

/// 다 끝나면: 대전 방법 · 랭킹 · 상점 안내를 한 장씩 넘겨 본 뒤 보상 받기.
/// [canShop]이면 마지막 장에서 상점으로 바로 들어가 볼 수 있어요 ([onClaim]의 인자 true).
struct TutorialDone: View {
    /// 이미 보상을 받은 계정이면 보상 버튼은 비활성
    var alreadyRewarded = false
    var canShop = true
    /// 로그인 전이면: 로그인하고 보상 받기 / 로그인 없이 AI와 연습 (둘 다 있을 때만 로비 버튼 대신 나옴)
    var onLogin: (() -> Void)? = nil
    var onPractice: (() -> Void)? = nil
    let onClaim: (_ toShop: Bool) -> Void
    @State private var page = 0

    var body: some View {
        let pages = tutorialPages()
        let p = pages[min(page, pages.count - 1)]
        let last = page >= pages.count - 1
        let claim = alreadyRewarded ? "" : tr("보상 받고 ", "Claim & ", zh: "领取奖励并", hi: "लें और ", es: "Recibir e ", fr: "Récupérer et ", ar: "استلم و", de: "Abholen & ", pt: "Resgatar e ", ru: "Забрать и ", ja: "報酬を受け取って", th: "รับรางวัลแล้ว ", vi: "Nhận thưởng & ", id: "Ambil & ", tw: "領取獎勵並")
        ZStack {
            Color(hex: 0x302040, alpha: 0.8).ignoresSafeArea()
                .onAppear { Track.tutorialInfo(page + 1) }
                .onChange(of: page) { Track.tutorialInfo($0 + 1) }
            VStack(spacing: 8) {
                Text(p.emoji).font(.system(size: 44))
                Text(p.title)
                    .font(.system(size: 24, weight: .black)).foregroundColor(UiColor.primaryDark).multilineTextAlignment(.center)
                if p.showCritters {
                    HStack(spacing: 0) {
                        ForEach([Animal.luckyCat, .panda, .dragon, .rabbit, .unicorn], id: \.self) { a in
                            Critter(side: a.looksLikeCat ? .cat : .hamster, skin: a, ribbons: a == .rabbit ? 3 : 0).frame(width: 52, height: 52)
                        }
                    }
                }
                ScrollView {
                    VStack(alignment: .leading, spacing: 8) {
                        ForEach(p.lines, id: \.self) { Text($0).frame(maxWidth: .infinity, alignment: .leading) }
                    }
                    .font(.system(size: 14)).foregroundColor(UiColor.text)
                    .padding(.vertical, 6)
                }
                .frame(maxHeight: 320)
                // 몇 번째 장인지 점으로
                HStack(spacing: 6) {
                    ForEach(0..<pages.count, id: \.self) { i in
                        Circle().fill(i == page ? UiColor.primary : UiColor.text.opacity(0.2)).frame(width: 8, height: 8)
                    }
                }
                .padding(.bottom, 4)
                if !last {
                    HStack(spacing: 8) {
                        if page > 0 {
                            Button { page -= 1 } label: {
                                Text(tr("‹ 이전", "‹ Back", zh: "‹ 上一页", hi: "‹ पीछे", es: "‹ Atrás", fr: "‹ Retour", ar: "‹ رجوع", de: "‹ Zurück", pt: "‹ Voltar", ru: "‹ Назад", ja: "‹ 戻る", th: "‹ ย้อนกลับ", vi: "‹ Trước", id: "‹ Kembali", tw: "‹ 上一頁"))
                                    .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text)
                                    .frame(maxWidth: .infinity).padding(.vertical, 12)
                                    .background(Capsule().fill(Color.black.opacity(0.08)))
                            }
                            .buttonStyle(.plain)
                        }
                        Button { page += 1 } label: {
                            Text(tr("다음 ›", "Next ›", zh: "下一页 ›", hi: "आगे ›", es: "Siguiente ›", fr: "Suivant ›", ar: "التالي ›", de: "Weiter ›", pt: "Próximo ›", ru: "Далее ›", ja: "次へ ›", th: "ถัดไป ›", vi: "Tiếp ›", id: "Lanjut ›", tw: "下一頁 ›"))
                                .font(.system(size: 16, weight: .black)).foregroundColor(.white)
                                .frame(maxWidth: .infinity).padding(.vertical, 12)
                                .background(Capsule().fill(LinearGradient(colors: [UiColor.primary, UiColor.accent], startPoint: .leading, endPoint: .trailing)))
                        }
                        .buttonStyle(.plain)
                        .layoutPriority(1)
                    }
                } else {
                    if alreadyRewarded {
                        Text(tr("✅ 보상은 이미 받았어요", "✅ Reward already claimed", zh: "✅ 奖励已领取", hi: "✅ इनाम पहले ही ले लिया", es: "✅ Recompensa ya recibida", fr: "✅ Récompense déjà reçue", ar: "✅ تم استلام المكافأة من قبل", de: "✅ Belohnung schon abgeholt", pt: "✅ Recompensa já resgatada", ru: "✅ Награда уже получена", ja: "✅ 報酬は受け取り済み", th: "✅ รับรางวัลไปแล้ว", vi: "✅ Đã nhận thưởng", id: "✅ Hadiah sudah diambil", tw: "✅ 獎勵已領取"))
                            .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text.opacity(0.45))
                            .frame(maxWidth: .infinity).padding(.vertical, 12)
                            .background(Capsule().fill(Color.black.opacity(0.08)))
                    } else {
                        Text(tr("🎁 보상: 💰 +\(TutorialScript.coins) · 💖 +1", "🎁 Reward: 💰 +\(TutorialScript.coins) · 💖 +1",
                                zh: "🎁 奖励：💰 +\(TutorialScript.coins) · 💖 +1", hi: "🎁 इनाम: 💰 +\(TutorialScript.coins) · 💖 +1", es: "🎁 Recompensa: 💰 +\(TutorialScript.coins) · 💖 +1", fr: "🎁 Récompense : 💰 +\(TutorialScript.coins) · 💖 +1", ar: "🎁 المكافأة: 💰 +\(TutorialScript.coins) · 💖 +1", de: "🎁 Belohnung: 💰 +\(TutorialScript.coins) · 💖 +1", pt: "🎁 Recompensa: 💰 +\(TutorialScript.coins) · 💖 +1", ru: "🎁 Награда: 💰 +\(TutorialScript.coins) · 💖 +1", ja: "🎁 報酬：💰 +\(TutorialScript.coins) · 💖 +1", th: "🎁 รางวัล: 💰 +\(TutorialScript.coins) · 💖 +1", vi: "🎁 Thưởng: 💰 +\(TutorialScript.coins) · 💖 +1", id: "🎁 Hadiah: 💰 +\(TutorialScript.coins) · 💖 +1", tw: "🎁 獎勵：💰 +\(TutorialScript.coins) · 💖 +1"))
                            .font(.system(size: 16, weight: .black)).foregroundColor(Color(hex: 0xC88A00))
                    }
                    if let onLogin, let onPractice {
                        guestButtons(onLogin, onPractice)
                    } else {
                    if canShop {
                        Button { onClaim(true) } label: {
                            Text("🛒 " + claim + tr("상점 들어가 보기", "visit the shop", zh: "逛逛商店", hi: "दुकान देखें", es: "ir a la tienda", fr: "aller à la boutique", ar: "زُر المتجر", de: "zum Shop", pt: "ir à loja", ru: "в магазин", ja: "ショップをのぞく", th: "ไปดูร้านค้า", vi: "ghé cửa hàng", id: "kunjungi toko", tw: "逛逛商店"))
                                .font(.system(size: 16, weight: .black)).foregroundColor(.white)
                                .frame(maxWidth: .infinity).padding(.vertical, 13)
                                .background(Capsule().fill(LinearGradient(colors: [Color(hex: 0xFFB300), UiColor.primary, UiColor.accent], startPoint: .leading, endPoint: .trailing)))
                        }
                        .buttonStyle(.plain)
                    }
                    Button { onClaim(false) } label: {
                        Text(claim + tr("로비로", "back to lobby", zh: "返回大厅", hi: "लॉबी पर लौटें", es: "volver al vestíbulo", fr: "retour au lobby", ar: "عُد إلى الردهة", de: "zur Lobby", pt: "voltar ao lobby", ru: "в лобби", ja: "ロビーへ", th: "กลับล็อบบี้", vi: "về sảnh", id: "kembali ke lobi", tw: "返回大廳"))
                            .font(.system(size: 15, weight: .black)).foregroundColor(canShop ? UiColor.text : .white)
                            .frame(maxWidth: .infinity).padding(.vertical, 12)
                            .background(Capsule().fill(canShop
                                ? AnyShapeStyle(Color.black.opacity(0.08))
                                : AnyShapeStyle(LinearGradient(colors: [UiColor.primary, UiColor.accent], startPoint: .leading, endPoint: .trailing))))
                    }
                    .buttonStyle(.plain)
                    }
                }
            }
            .padding(20)
            .background(RoundedRectangle(cornerRadius: 28).fill(LinearGradient(colors: [.white, Color(hex: 0xF6EEFF)], startPoint: .top, endPoint: .bottom)))
            .padding(20)
        }
    }

    /// 로그인 전에 끝낸 튜토리얼의 마지막 버튼 두 개
    @ViewBuilder
    private func guestButtons(_ onLogin: @escaping () -> Void, _ onPractice: @escaping () -> Void) -> some View {
        Button(action: onLogin) {
            Text(GuestText.login)
                .font(.system(size: 16, weight: .black)).foregroundColor(.white).multilineTextAlignment(.center)
                .frame(maxWidth: .infinity).padding(.horizontal, 12).padding(.vertical, 13)
                .background(Capsule().fill(LinearGradient(colors: [Color(hex: 0xFFB300), UiColor.primary, UiColor.accent], startPoint: .leading, endPoint: .trailing)))
        }
        .buttonStyle(.plain)
        Button(action: onPractice) {
            Text(GuestText.practice)
                .font(.system(size: 15, weight: .black)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
                .frame(maxWidth: .infinity).padding(.horizontal, 12).padding(.vertical, 12)
                .background(Capsule().fill(Color.black.opacity(0.08)))
        }
        .buttonStyle(.plain)
    }
}

/// 로그인 전 안내 문구
enum GuestText {
    static var login: String {
        tr("🎁 로그인하고 보상 받기", "🎁 Sign in & claim reward",
        zh: "🎁 登录领取奖励", hi: "🎁 साइन इन करें और इनाम लें", es: "🎁 Inicia sesión y recibe el premio", fr: "🎁 Se connecter et récupérer", ar: "🎁 سجّل الدخول واستلم المكافأة", de: "🎁 Anmelden & Belohnung holen", pt: "🎁 Entrar e resgatar prêmio", ru: "🎁 Войти и забрать награду", ja: "🎁 ログインして報酬を受け取る", th: "🎁 เข้าสู่ระบบรับรางวัล", vi: "🎁 Đăng nhập nhận thưởng", id: "🎁 Masuk & ambil hadiah", tw: "🎁 登入領取獎勵")
    }
    static var practice: String {
        tr("🤖 로그인 없이 AI와 연습", "🤖 Practice vs AI, no sign-in",
        zh: "🤖 不登录，先和 AI 练习", hi: "🤖 बिना साइन इन AI से अभ्यास", es: "🤖 Practicar con la IA sin cuenta", fr: "🤖 S’entraîner contre l’IA sans compte", ar: "🤖 تدرّب ضد الذكاء الاصطناعي دون تسجيل", de: "🤖 Ohne Anmeldung gegen KI üben", pt: "🤖 Treinar com a IA sem entrar", ru: "🤖 Тренировка с ИИ без входа", ja: "🤖 ログインせずAIと練習", th: "🤖 ฝึกกับ AI โดยไม่ต้องเข้าสู่ระบบ", vi: "🤖 Luyện với AI, không cần đăng nhập", id: "🤖 Latihan lawan AI tanpa masuk", tw: "🤖 不登入，先和 AI 練習")
    }
    static var waiting: String {
        tr("🎁 로그인하면 튜토리얼 보상을 받아요!\n💰 +\(TutorialScript.coins) · 💖 +1", "🎁 Sign in to get your tutorial reward!\n💰 +\(TutorialScript.coins) · 💖 +1",
        zh: "🎁 登录即可领取教程奖励！\n💰 +\(TutorialScript.coins) · 💖 +1", hi: "🎁 ट्यूटोरियल का इनाम पाने के लिए साइन इन करें!\n💰 +\(TutorialScript.coins) · 💖 +1", es: "🎁 ¡Inicia sesión y recibe el premio del tutorial!\n💰 +\(TutorialScript.coins) · 💖 +1", fr: "🎁 Connecte-toi pour recevoir la récompense du tutoriel !\n💰 +\(TutorialScript.coins) · 💖 +1", ar: "🎁 سجّل الدخول لاستلام مكافأة الدرس!\n💰 +\(TutorialScript.coins) · 💖 +1", de: "🎁 Melde dich an und hol dir die Tutorial-Belohnung!\n💰 +\(TutorialScript.coins) · 💖 +1", pt: "🎁 Entre para receber o prêmio do tutorial!\n💰 +\(TutorialScript.coins) · 💖 +1", ru: "🎁 Войдите, чтобы получить награду за обучение!\n💰 +\(TutorialScript.coins) · 💖 +1", ja: "🎁 ログインするとチュートリアル報酬がもらえるよ！\n💰 +\(TutorialScript.coins) · 💖 +1", th: "🎁 เข้าสู่ระบบเพื่อรับรางวัลบทสอน!\n💰 +\(TutorialScript.coins) · 💖 +1", vi: "🎁 Đăng nhập để nhận thưởng hướng dẫn!\n💰 +\(TutorialScript.coins) · 💖 +1", id: "🎁 Masuk untuk ambil hadiah tutorial!\n💰 +\(TutorialScript.coins) · 💖 +1", tw: "🎁 登入即可領取教學獎勵！\n💰 +\(TutorialScript.coins) · 💖 +1")
    }
    static var noLogin: String {
        tr("로그인 없이도 🤖 AI 대전으로 연습할 수 있어요", "No sign-in needed to practice in 🤖 AI Battle",
        zh: "不登录也能在 🤖 AI 对战中练习", hi: "बिना साइन इन भी 🤖 AI मुकाबला में अभ्यास कर सकते हैं", es: "Puedes practicar en 🤖 Batalla contra IA sin iniciar sesión", fr: "Tu peux t’entraîner en 🤖 Combat contre l’IA sans te connecter", ar: "يمكنك التدرّب في 🤖 معركة ضد الذكاء الاصطناعي دون تسجيل الدخول", de: "Im 🤖 KI-Duell kannst du auch ohne Anmeldung üben", pt: "Dá para treinar na 🤖 Batalha contra IA sem entrar", ru: "В 🤖 бою с ИИ можно тренироваться без входа", ja: "ログインしなくても 🤖 AI対戦で練習できるよ", th: "ฝึกใน 🤖 แข่งกับ AI ได้โดยไม่ต้องเข้าสู่ระบบ", vi: "Không cần đăng nhập vẫn luyện được ở 🤖 Đấu với AI", id: "Bisa latihan di 🤖 Laga AI tanpa masuk", tw: "不登入也能在 🤖 AI 對戰中練習")
    }
}

/// 🛒 튜토리얼에서 상점으로 들어오면 맨 위에 보여 주는 캐릭터 안내
struct ShopTourCard: View {
    let onDismiss: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(tr("🎓 상점 둘러보기", "🎓 Shop tour", zh: "🎓 商店导览", hi: "🎓 दुकान की सैर", es: "🎓 Recorrido por la tienda", fr: "🎓 Visite de la boutique", ar: "🎓 جولة في المتجر", de: "🎓 Shop-Tour", pt: "🎓 Tour pela loja", ru: "🎓 Экскурсия по магазину", ja: "🎓 ショップ案内", th: "🎓 ทัวร์ร้านค้า", vi: "🎓 Tham quan cửa hàng", id: "🎓 Tur toko", tw: "🎓 商店導覽"))
                .font(.system(size: 18, weight: .black)).foregroundColor(UiColor.primaryDark)
            Group {
                Text(tr("1️⃣ 위쪽: 💖 부활물약 · ✏️ 닉네임 변경권 · 🚀 ×3 부스터", "1️⃣ Up top: 💖 revive potions · ✏️ rename tickets · 🚀 x3 boosters",
                        zh: "1️⃣ 上方：💖 复活药水 · ✏️ 改名券 · 🚀 ×3 加成", hi: "1️⃣ ऊपर: 💖 रिवाइव पोशन · ✏️ निकनेम टिकट · 🚀 ×3 बूस्टर", es: "1️⃣ Arriba: 💖 pociones de revivir · ✏️ cupones de cambio · 🚀 potenciadores x3", fr: "1️⃣ En haut : 💖 potions de résurrection · ✏️ tickets de pseudo · 🚀 boosters x3", ar: "1️⃣ في الأعلى: 💖 جرعات الإحياء · ✏️ تذاكر تغيير الاسم · 🚀 المضاعِفات ×3", de: "1️⃣ Oben: 💖 Wiederbelebungstränke · ✏️ Namenstickets · 🚀 x3-Booster", pt: "1️⃣ No topo: 💖 poções de reviver · ✏️ cupons de troca · 🚀 boosters x3", ru: "1️⃣ Вверху: 💖 зелья оживления · ✏️ талоны на ник · 🚀 бустеры x3", ja: "1️⃣ 上：💖 復活薬 · ✏️ ニックネーム変更券 · 🚀 ×3ブースター", th: "1️⃣ ด้านบน: 💖 ยาชุบชีวิต · ✏️ ตั๋วเปลี่ยนชื่อ · 🚀 บูสเตอร์ x3", vi: "1️⃣ Phía trên: 💖 thuốc hồi sinh · ✏️ vé đổi tên · 🚀 booster x3", id: "1️⃣ Di atas: 💖 ramuan hidup · ✏️ tiket ganti nama · 🚀 booster x3", tw: "1️⃣ 上方：💖 復活藥水 · ✏️ 改名券 · 🚀 ×3 加成"))
                Text(tr("2️⃣ 아래로 내리면 캐릭터들! 🐹 햄스터는 무료, ✨ 스킨은 한 번 사면 계속", "2️⃣ Scroll down for characters! 🐹 Hamster is free, ✨ skins are yours forever",
                        zh: "2️⃣ 往下滑就是角色！🐹 仓鼠免费，✨ 皮肤买一次永久拥有", hi: "2️⃣ नीचे स्क्रॉल करें, किरदार वहाँ हैं! 🐹 हैम्स्टर मुफ़्त है, ✨ स्किन हमेशा आपकी", es: "2️⃣ ¡Baja para ver los personajes! 🐹 El hámster es gratis y ✨ los aspectos son tuyos para siempre", fr: "2️⃣ Descends pour les persos ! 🐹 Le hamster est gratuit, ✨ les skins sont à toi pour toujours", ar: "2️⃣ مرّر للأسفل لترى الشخصيات! 🐹 الهامستر مجاني، و✨ المظاهر لك إلى الأبد", de: "2️⃣ Scroll runter zu den Figuren! 🐹 Der Hamster ist gratis, ✨ Skins gehören dir für immer", pt: "2️⃣ Role para baixo para ver os personagens! 🐹 O hamster é grátis e ✨ as skins são suas para sempre", ru: "2️⃣ Листайте вниз к персонажам! 🐹 Хомяк бесплатный, ✨ скины — навсегда", ja: "2️⃣ 下にスクロールするとキャラ！🐹 ハムスターは無料、✨ スキンは買い切り", th: "2️⃣ เลื่อนลงดูตัวละคร! 🐹 แฮมสเตอร์ฟรี ✨ สกินเป็นของคุณตลอดไป", vi: "2️⃣ Cuộn xuống để xem nhân vật! 🐹 Hamster miễn phí, ✨ skin là của bạn mãi mãi", id: "2️⃣ Gulir ke bawah untuk karakter! 🐹 Hamster gratis, ✨ skin milikmu selamanya", tw: "2️⃣ 往下滑就是角色！🐹 倉鼠免費，✨ 造型買一次永久擁有"))
                Text(tr("3️⃣ 카드마다 능력(💰 보너스·리본 등)과 맞은 방울에 남는 흔적이 적혀 있어요", "3️⃣ Each card lists its power (💰 bonuses, ribbons…) and the mark it leaves on bubbles",
                        zh: "3️⃣ 每张卡片都写着能力（💰 奖励、丝带等）和留在泡泡上的痕迹", hi: "3️⃣ हर कार्ड पर उसकी ताकत (💰 बोनस, रिबन…) और बबल पर छोड़ा जाने वाला निशान लिखा है", es: "3️⃣ Cada tarjeta muestra su poder (bonus 💰, lazos…) y la marca que deja en las burbujas", fr: "3️⃣ Chaque carte indique son pouvoir (bonus 💰, rubans…) et la marque qu’il laisse sur les bulles", ar: "3️⃣ كل بطاقة تذكر قوتها (مكافآت 💰، أشرطة…) والأثر الذي تتركه على الفقاعات", de: "3️⃣ Jede Karte zeigt ihre Kraft (💰-Bonus, Schleifen …) und die Spur auf den Blasen", pt: "3️⃣ Cada cartão mostra o poder (bônus 💰, laços…) e a marca que deixa nas bolhas", ru: "3️⃣ На каждой карточке — его сила (бонусы 💰, ленточки…) и след на пузырях", ja: "3️⃣ カードごとに能力（💰ボーナス・リボンなど）と残る跡が書いてあるよ", th: "3️⃣ การ์ดแต่ละใบบอกพลัง (โบนัส 💰 ริบบิ้น…) และรอยที่ทิ้งไว้บนฟอง", vi: "3️⃣ Mỗi thẻ ghi sức mạnh (thưởng 💰, ruy băng…) và dấu để lại trên bong bóng", id: "3️⃣ Tiap kartu menjelaskan kekuatannya (bonus 💰, pita…) dan tanda yang ditinggalkan di gelembung", tw: "3️⃣ 每張卡片都寫著能力（💰 獎勵、絲帶等）和留在泡泡上的痕跡"))
                Text(tr("4️⃣ ⏰ 시계 햄스터는 랜덤 매칭에서 상대 턴을 줄여요", "4️⃣ ⏰ Time Hamsters shorten your opponent's turn in random matches",
                        zh: "4️⃣ ⏰ 时间仓鼠在随机匹配中缩短对手回合", hi: "4️⃣ ⏰ टाइम हैम्स्टर रैंडम मैच में विरोधी की बारी छोटी करते हैं", es: "4️⃣ ⏰ Los hámsteres del tiempo acortan el turno de tu rival en partidas aleatorias", fr: "4️⃣ ⏰ Les hamsters du temps raccourcissent le tour de l’adversaire en match aléatoire", ar: "4️⃣ ⏰ هامستر الوقت يقصّر دور خصمك في المباريات العشوائية", de: "4️⃣ ⏰ Zeithamster verkürzen im Zufallsmatch den Zug deines Gegners", pt: "4️⃣ ⏰ Hamsters do tempo encurtam o turno do rival em partidas aleatórias", ru: "4️⃣ ⏰ Хомяки времени сокращают ход соперника в случайных матчах", ja: "4️⃣ ⏰ とけいハムスターはランダムマッチで相手のターンを短く", th: "4️⃣ ⏰ แฮมสเตอร์นาฬิกาทำให้ตาของคู่แข่งสั้นลงในจับคู่สุ่ม", vi: "4️⃣ ⏰ Hamster đồng hồ rút ngắn lượt đối thủ ở trận ngẫu nhiên", id: "4️⃣ ⏰ Hamster Waktu memperpendek giliran lawan di laga acak", tw: "4️⃣ ⏰ 時間倉鼠在隨機配對中縮短對手回合"))
                Text(tr("5️⃣ 산 캐릭터는 로비에서 내 캐릭터를 눌러 바꿀 수 있어요", "5️⃣ Tap your character in the lobby to switch to one you own",
                        zh: "5️⃣ 在大厅点你的角色即可更换已拥有的角色", hi: "5️⃣ अपने किरदार में बदलने के लिए लॉबी में किरदार को दबाएँ", es: "5️⃣ Toca tu personaje en el vestíbulo para cambiar a otro que tengas", fr: "5️⃣ Touche ton perso dans le lobby pour passer à un autre que tu possèdes", ar: "5️⃣ اضغط على شخصيتك في الردهة لتبدّلها بشخصية تملكها", de: "5️⃣ Tippe in der Lobby auf deine Figur, um zu einer anderen zu wechseln", pt: "5️⃣ Toque no seu personagem no lobby para trocar por outro que você tem", ru: "5️⃣ Нажмите на персонажа в лобби, чтобы сменить его на другого из ваших", ja: "5️⃣ 買ったキャラはロビーで自分のキャラをタップして変更", th: "5️⃣ แตะตัวละครในล็อบบี้เพื่อเปลี่ยนเป็นตัวที่มี", vi: "5️⃣ Chạm nhân vật ở sảnh để đổi sang nhân vật bạn có", id: "5️⃣ Ketuk karaktermu di lobi untuk ganti ke yang kamu punya", tw: "5️⃣ 在大廳點你的角色即可更換已擁有的角色"))
            }
            .font(.system(size: 13)).foregroundColor(UiColor.text)
            .frame(maxWidth: .infinity, alignment: .leading)
            Button(action: onDismiss) {
                Text(tr("알겠어요!", "Got it!", zh: "知道了！", hi: "मिल गया!", es: "¡Genial!", fr: "Super !", ar: "تم!", de: "Danke!", pt: "Valeu!", ru: "Ура!", ja: "わかった！", th: "รับแล้ว!", vi: "Đã nhận!", id: "Siap!", tw: "知道了！"))
                    .font(.system(size: 15, weight: .black)).foregroundColor(.white)
                    .frame(maxWidth: .infinity).padding(.vertical, 10)
                    .background(Capsule().fill(LinearGradient(colors: [UiColor.primary, UiColor.accent], startPoint: .leading, endPoint: .trailing)))
            }
            .buttonStyle(.plain)
            .padding(.top, 4)
        }
        .padding(14)
        .background(RoundedRectangle(cornerRadius: 20).fill(LinearGradient(colors: [Color(hex: 0xFFF4D6), Color(hex: 0xF6EEFF)], startPoint: .top, endPoint: .bottom)))
    }
}
