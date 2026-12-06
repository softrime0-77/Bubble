#!/usr/bin/env python3
"""
📦 보물 · 🔮 예언 · 👯 쌍둥이 햄스터 문구 (14개 언어).
한 곳에 적어 두고 Android(CharText.kt)와 iOS(CharText.swift)를 같이 만듭니다.
  python3 tools/i18n/new_chars.py
문구 안의 {이름}은 함수 인자로 바뀝니다.
"""
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANGS = ["ko", "en", "zh", "hi", "es", "fr", "ar", "de", "pt", "ru", "ja", "th", "vi", "id"]

# (함수 이름, 인자 [(이름, Kotlin 타입, Swift 타입)], 문구)
T = [
    ("treasureDesc", [("pct", "Int", "Int"), ("mx", "Int", "Int"), ("today", "Int", "Int")], dict(
        ko="📦 보물찾기!\n· 랜덤 매칭에서 이기면 {pct}% 확률로 보물상자가 열려요\n· 💰 5~30 또는 💖 부활물약 1개 (하루 최대 {mx}번 · 오늘 {today}/{mx})\n· 승패에는 영향 없음 · 영구",
        en="📦 Treasure hunt!\n· Win a Random Match for a {pct}% chance to open a treasure chest\n· 💰 5–30 or 💖 1 revive potion (max {mx} a day · today {today}/{mx})\n· No effect on winning · permanent",
        zh="📦 寻宝！\n· 赢下随机匹配有 {pct}% 几率打开宝箱\n· 💰 5~30 或 💖 复活药水 1 个（每天最多 {mx} 次 · 今天 {today}/{mx}）\n· 不影响胜负 · 永久",
        hi="📦 खज़ाने की खोज!\n· रैंडम मैच जीतने पर {pct}% संभावना से खज़ाने का संदूक खुलता है\n· 💰 5–30 या 💖 1 रिवाइव पोशन (दिन में अधिकतम {mx} · आज {today}/{mx})\n· जीत पर कोई असर नहीं · हमेशा के लिए",
        es="📦 ¡Caza del tesoro!\n· Gana una partida aleatoria y tendrás un {pct}% de probabilidad de abrir un cofre\n· 💰 5–30 o 💖 1 poción de revivir (máx. {mx} al día · hoy {today}/{mx})\n· No afecta al resultado · permanente",
        fr="📦 Chasse au trésor !\n· Gagne un match aléatoire : {pct} % de chance d’ouvrir un coffre\n· 💰 5–30 ou 💖 1 potion de résurrection (max {mx} par jour · aujourd’hui {today}/{mx})\n· Sans effet sur la victoire · permanent",
        ar="📦 بحث عن الكنز!\n· اربح مباراة عشوائية لتحصل على فرصة {pct}% لفتح صندوق كنز\n· 💰 5–30 أو 💖 جرعة إحياء واحدة (حتى {mx} مرات يوميًا · اليوم {today}/{mx})\n· لا يؤثر في الفوز · دائم",
        de="📦 Schatzsuche!\n· Gewinne ein Zufallsmatch: {pct} % Chance auf eine Schatztruhe\n· 💰 5–30 oder 💖 1 Wiederbelebungstrank (max. {mx} pro Tag · heute {today}/{mx})\n· Kein Einfluss auf den Sieg · dauerhaft",
        pt="📦 Caça ao tesouro!\n· Vença uma partida aleatória e tenha {pct}% de chance de abrir um baú\n· 💰 5–30 ou 💖 1 poção de reviver (máx. {mx} por dia · hoje {today}/{mx})\n· Não afeta a vitória · permanente",
        ru="📦 Охота за сокровищами!\n· Победа в случайном матче — шанс {pct}% открыть сундук\n· 💰 5–30 или 💖 1 зелье оживления (макс. {mx} в день · сегодня {today}/{mx})\n· На победу не влияет · навсегда",
        ja="📦 たからさがし！\n· ランダムマッチで勝つと {pct}% の確率で宝箱がひらく\n· 💰 5〜30 か 💖 復活薬1つ（1日最大{mx}回 · 今日 {today}/{mx}）\n· 勝敗に影響なし · 永久",
        th="📦 ล่าสมบัติ!\n· ชนะแมตช์สุ่มมีโอกาส {pct}% เปิดหีบสมบัติ\n· 💰 5–30 หรือ 💖 ยาชุบชีวิต 1 ขวด (วันละไม่เกิน {mx} ครั้ง · วันนี้ {today}/{mx})\n· ไม่มีผลต่อการชนะ · ถาวร",
        vi="📦 Săn kho báu!\n· Thắng trận ngẫu nhiên có {pct}% cơ hội mở rương báu\n· 💰 5–30 hoặc 💖 1 thuốc hồi sinh (tối đa {mx} lần/ngày · hôm nay {today}/{mx})\n· Không ảnh hưởng thắng thua · vĩnh viễn",
        id="📦 Berburu harta!\n· Menang Match Acak: peluang {pct}% membuka peti harta\n· 💰 5–30 atau 💖 1 ramuan hidup (maks. {mx} sehari · hari ini {today}/{mx})\n· Tidak memengaruhi kemenangan · permanen",
    )),
    ("oracleDesc", [], dict(
        ko="🔮 수정구슬 예언!\n· AI 대전 내 차례에 🔮 버튼을 누르면 가장 좋은 수를 보여줘요 (한 판 1번)\n· 두는 건 내가 직접 · 예언을 쓴 판은 이겨도 점수 절반\n· 랜덤 매칭·친구 대전에서는 못 써요 · 영구",
        en="🔮 Crystal-ball prophecy!\n· In AI battles, tap 🔮 on your turn to see the best move (once per game)\n· You still make the move · if you use it, a win gives half the points\n· Not available in Random or Friend matches · permanent",
        zh="🔮 水晶球预言！\n· AI 对战中轮到你时点 🔮，显示最佳走法（每局 1 次）\n· 由你自己走 · 用过预言的对局获胜只得一半分数\n· 随机匹配和好友对战中不能用 · 永久",
        hi="🔮 क्रिस्टल बॉल की भविष्यवाणी!\n· AI मुकाबले में अपनी बारी पर 🔮 दबाएँ और सबसे अच्छी चाल देखें (हर गेम में 1 बार)\n· चाल आप खुद चलें · इस्तेमाल करने पर जीत के आधे अंक\n· रैंडम मैच और दोस्त मुकाबले में नहीं · हमेशा के लिए",
        es="🔮 ¡Profecía de la bola de cristal!\n· Contra la IA, toca 🔮 en tu turno para ver la mejor jugada (1 vez por partida)\n· La jugada la haces tú · si la usas, ganar da la mitad de puntos\n· No disponible en partidas aleatorias ni con amigos · permanente",
        fr="🔮 Prophétie de la boule de cristal !\n· Contre l’IA, touche 🔮 pendant ton tour pour voir le meilleur coup (1 fois par partie)\n· C’est toi qui joues · si tu l’utilises, une victoire rapporte moitié moins de points\n· Indisponible en match aléatoire ou entre amis · permanent",
        ar="🔮 نبوءة الكرة البلورية!\n· في معارك الذكاء الاصطناعي اضغط 🔮 في دورك لترى أفضل حركة (مرة في كل مباراة)\n· أنت من يلعب الحركة · إذا استخدمتها فالفوز يمنح نصف النقاط\n· غير متاحة في المباريات العشوائية ومباريات الأصدقاء · دائم",
        de="🔮 Kristallkugel-Prophezeiung!\n· Tippe im KI-Duell in deinem Zug auf 🔮, um den besten Zug zu sehen (1× pro Spiel)\n· Ziehen musst du selbst · nutzt du sie, bringt ein Sieg nur die halben Punkte\n· Nicht in Zufallsmatches oder Freundesduellen · dauerhaft",
        pt="🔮 Profecia da bola de cristal!\n· Contra a IA, toque 🔮 na sua vez para ver a melhor jogada (1 vez por partida)\n· Você faz a jogada · se usar, vencer dá metade dos pontos\n· Não vale em partidas aleatórias nem com amigos · permanente",
        ru="🔮 Пророчество хрустального шара!\n· В бою с ИИ нажмите 🔮 в свой ход, чтобы увидеть лучший ход (1 раз за игру)\n· Ходите вы сами · с подсказкой победа даёт половину очков\n· Не работает в случайных матчах и боях с друзьями · навсегда",
        ja="🔮 水晶玉のよげん！\n· AI対戦の自分の番に 🔮 をタップすると一番いい手を表示（1試合1回）\n· 打つのは自分 · 使った試合は勝っても点数半分\n· ランダムマッチ・友だち対戦では使えません · 永久",
        th="🔮 คำพยากรณ์ลูกแก้ว!\n· เล่นกับ AI แตะ 🔮 ตอนถึงตาเพื่อดูท่าที่ดีที่สุด (เกมละ 1 ครั้ง)\n· คุณเดินเอง · ถ้าใช้ ชนะจะได้แต้มครึ่งเดียว\n· ใช้ไม่ได้ในแมตช์สุ่มและการเล่นกับเพื่อน · ถาวร",
        vi="🔮 Lời tiên tri quả cầu pha lê!\n· Khi đấu AI, chạm 🔮 trong lượt của bạn để xem nước đi tốt nhất (1 lần mỗi ván)\n· Bạn tự đi · nếu dùng, thắng chỉ được nửa điểm\n· Không dùng trong trận ngẫu nhiên hay đấu bạn bè · vĩnh viễn",
        id="🔮 Ramalan bola kristal!\n· Di Laga AI, ketuk 🔮 saat giliranmu untuk melihat langkah terbaik (1× per game)\n· Langkahnya tetap kamu yang jalankan · kalau dipakai, menang hanya dapat setengah poin\n· Tidak bisa di Match Acak atau Tanding Teman · permanen",
    )),
    ("twinDesc", [("picks", "String", "String")], dict(
        ko="👯 둘이 함께!\n· 가진 캐릭터 중 2개를 골라 그 효과를 같이 써요\n  (예: 💰 복햄이 + 🛡️ 기사 햄스터)\n· 지금: {picks}\n· 변신 햄스터는 고를 수 없어요 · 영구",
        en="👯 Better together!\n· Pick 2 characters you own and use both of their effects\n  (e.g. 💰 Lucky + 🛡️ Knight Hamster)\n· Now: {picks}\n· The Morph Hamster can't be picked · permanent",
        zh="👯 两个一起！\n· 从拥有的角色中选 2 个，同时使用它们的效果\n  （例：💰 招财仓鼠 + 🛡️ 骑士仓鼠）\n· 当前：{picks}\n· 不能选变身仓鼠 · 永久",
        hi="👯 दोनों साथ!\n· अपने 2 किरदार चुनें और दोनों के असर एक साथ पाएँ\n  (जैसे: 💰 लकी + 🛡️ नाइट हैम्स्टर)\n· अभी: {picks}\n· रूप बदलू हैम्स्टर नहीं चुन सकते · हमेशा के लिए",
        es="👯 ¡Mejor juntos!\n· Elige 2 personajes que tengas y usa sus dos efectos\n  (ej.: 💰 Suerte + 🛡️ Caballero)\n· Ahora: {picks}\n· No se puede elegir el cambiaformas · permanente",
        fr="👯 Mieux à deux !\n· Choisis 2 personnages que tu possèdes et cumule leurs effets\n  (ex. : 💰 Porte-bonheur + 🛡️ Chevalier)\n· Actuellement : {picks}\n· Le métamorphe ne peut pas être choisi · permanent",
        ar="👯 معًا أفضل!\n· اختر شخصيتين تملكهما واستخدم تأثيرَيهما معًا\n  (مثل: 💰 الحظ + 🛡️ الفارس)\n· الآن: {picks}\n· لا يمكن اختيار الهامستر المتحوّل · دائم",
        de="👯 Zusammen stark!\n· Wähle 2 deiner Figuren und nutze beide Effekte\n  (z. B. 💰 Glück + 🛡️ Ritter)\n· Aktuell: {picks}\n· Der Verwandlungshamster ist nicht wählbar · dauerhaft",
        pt="👯 Melhor juntos!\n· Escolha 2 personagens seus e use os dois efeitos\n  (ex.: 💰 Sorte + 🛡️ Cavaleiro)\n· Agora: {picks}\n· O transformista não pode ser escolhido · permanente",
        ru="👯 Вместе веселее!\n· Выберите 2 своих персонажей и используйте оба эффекта\n  (напр.: 💰 Удача + 🛡️ Рыцарь)\n· Сейчас: {picks}\n· Хомяка-оборотня выбрать нельзя · навсегда",
        ja="👯 ふたりいっしょ！\n· 持っているキャラを2つ選んで、その効果を同時に使えます\n  （例：💰 まねき + 🛡️ きし）\n· いま：{picks}\n· へんしんハムスターは選べません · 永久",
        th="👯 สองตัวดีกว่า!\n· เลือกตัวละคร 2 ตัวที่มี แล้วใช้ผลของทั้งคู่พร้อมกัน\n  (เช่น 💰 นำโชค + 🛡️ อัศวิน)\n· ตอนนี้: {picks}\n· เลือกแฮมสเตอร์แปลงร่างไม่ได้ · ถาวร",
        vi="👯 Có đôi vui hơn!\n· Chọn 2 nhân vật bạn có và dùng cả hai hiệu ứng\n  (vd: 💰 May mắn + 🛡️ Hiệp sĩ)\n· Hiện tại: {picks}\n· Không chọn được Hamster biến hình · vĩnh viễn",
        id="👯 Berdua lebih seru!\n· Pilih 2 karakter milikmu dan pakai kedua efeknya\n  (mis. 💰 Hoki + 🛡️ Ksatria)\n· Sekarang: {picks}\n· Hamster Berubah tidak bisa dipilih · permanen",
    )),
    ("twinNone", [], dict(
        ko="아직 없음 (다른 캐릭터를 먼저 모아요)", en="none yet (collect other characters first)", zh="暂无（先收集其他角色吧）",
        hi="अभी कोई नहीं (पहले दूसरे किरदार जुटाएँ)", es="ninguno aún (consigue otros personajes primero)",
        fr="aucun pour l’instant (collectionne d’abord d’autres personnages)", ar="لا شيء بعد (اجمع شخصيات أخرى أولًا)",
        de="noch keine (sammle zuerst andere Figuren)", pt="nenhum ainda (colecione outros personagens primeiro)",
        ru="пока нет (сначала соберите других персонажей)", ja="まだなし（先にほかのキャラを集めよう）",
        th="ยังไม่มี (สะสมตัวละครอื่นก่อน)", vi="chưa có (hãy sưu tầm nhân vật khác trước)", id="belum ada (kumpulkan karakter lain dulu)",
    )),
    ("markTreasure", [], dict(
        ko="✨ 공격하면 맞은 방울이 보물처럼 금빛으로 반짝 (모습만)", en="✨ Hit bubbles sparkle gold like treasure (look only)",
        zh="✨ 被打的泡泡像宝藏一样闪着金光（仅外观）", hi="✨ चोट खाए बबल खज़ाने की तरह सुनहरे चमकते हैं (सिर्फ़ रूप)",
        es="✨ Las burbujas golpeadas brillan doradas como un tesoro (solo aspecto)", fr="✨ Les bulles touchées brillent d’or comme un trésor (look seulement)",
        ar="✨ تلمع الفقاعات المصابة بالذهب مثل الكنز (شكل فقط)", de="✨ Getroffene Blasen glänzen golden wie ein Schatz (nur Optik)",
        pt="✨ As bolhas atingidas brilham douradas como tesouro (só visual)", ru="✨ Пузыри после удара сияют золотом, как сокровище (только вид)",
        ja="✨ 攻撃した泡が宝物みたいに金色にキラリ（見た目だけ）", th="✨ ฟองที่โดนจะเป็นประกายทองเหมือนสมบัติ (แค่หน้าตา)",
        vi="✨ Bong bóng trúng đòn lấp lánh vàng như kho báu (chỉ ngoại hình)", id="✨ Gelembung yang kena berkilau emas seperti harta (tampilan saja)",
    )),
    ("markOracle", [], dict(
        ko="🌟 공격하면 맞은 방울에 별가루가 반짝 (모습만)", en="🌟 Stardust sparkles on hit bubbles (look only)",
        zh="🌟 被打的泡泡闪起星尘（仅外观）", hi="🌟 चोट खाए बबल पर तारों की धूल चमकती है (सिर्फ़ रूप)",
        es="🌟 Polvo de estrellas brilla en las burbujas golpeadas (solo aspecto)", fr="🌟 De la poussière d’étoiles scintille sur les bulles touchées (look seulement)",
        ar="🌟 غبار النجوم يتلألأ على الفقاعات المصابة (شكل فقط)", de="🌟 Sternenstaub funkelt auf getroffenen Blasen (nur Optik)",
        pt="🌟 Pó de estrelas brilha nas bolhas atingidas (só visual)", ru="🌟 На пузырях после удара мерцает звёздная пыль (только вид)",
        ja="🌟 攻撃した泡に星くずがキラキラ（見た目だけ）", th="🌟 ผงดาวระยิบบนฟองที่โดน (แค่หน้าตา)",
        vi="🌟 Bụi sao lấp lánh trên bong bóng trúng đòn (chỉ ngoại hình)", id="🌟 Debu bintang berkilau di gelembung yang kena (tampilan saja)",
    )),
    ("markTwin", [], dict(
        ko="💕 공격하면 맞은 방울에 하트 뿅뿅 (모습만)", en="💕 Hearts pop out of hit bubbles (look only)",
        zh="💕 被打的泡泡冒出爱心（仅外观）", hi="💕 चोट खाए बबल से दिल निकलते हैं (सिर्फ़ रूप)",
        es="💕 Salen corazones de las burbujas golpeadas (solo aspecto)", fr="💕 Des cœurs jaillissent des bulles touchées (look seulement)",
        ar="💕 تتطاير القلوب من الفقاعات المصابة (شكل فقط)", de="💕 Herzchen ploppen aus getroffenen Blasen (nur Optik)",
        pt="💕 Corações saltam das bolhas atingidas (só visual)", ru="💕 Из пузырей после удара вылетают сердечки (только вид)",
        ja="💕 攻撃した泡にハートがポンポン（見た目だけ）", th="💕 หัวใจเด้งออกจากฟองที่โดน (แค่หน้าตา)",
        vi="💕 Tim bay ra từ bong bóng trúng đòn (chỉ ngoại hình)", id="💕 Hati bermunculan dari gelembung yang kena (tampilan saja)",
    )),
    ("twinPickButton", [], dict(
        ko="👯 효과 고르기", en="👯 Pick effects", zh="👯 选择效果", hi="👯 असर चुनें", es="👯 Elegir efectos", fr="👯 Choisir les effets",
        ar="👯 اختر التأثيرات", de="👯 Effekte wählen", pt="👯 Escolher efeitos", ru="👯 Выбрать эффекты", ja="👯 効果をえらぶ",
        th="👯 เลือกผล", vi="👯 Chọn hiệu ứng", id="👯 Pilih efek",
    )),
    ("twinPickTitle", [], dict(
        ko="👯 같이 쓸 캐릭터 (최대 2개)", en="👯 Characters to team up (up to 2)", zh="👯 一起使用的角色（最多 2 个）",
        hi="👯 साथ इस्तेमाल होने वाले किरदार (अधिकतम 2)", es="👯 Personajes para combinar (hasta 2)", fr="👯 Personnages à associer (2 max)",
        ar="👯 الشخصيات المستخدمة معًا (حتى 2)", de="👯 Figuren fürs Team (bis zu 2)", pt="👯 Personagens para combinar (até 2)",
        ru="👯 Персонажи для пары (до 2)", ja="👯 いっしょに使うキャラ（2つまで）", th="👯 ตัวละครที่ใช้คู่กัน (สูงสุด 2)",
        vi="👯 Nhân vật dùng chung (tối đa 2)", id="👯 Karakter yang dipakai bersama (maks. 2)",
    )),
    ("twinPickEmpty", [], dict(
        ko="고를 수 있는 캐릭터가 없어요.\n상점에서 다른 캐릭터를 먼저 모아 보세요!", en="No characters to pick yet.\nCollect other characters in the shop first!",
        zh="还没有可选的角色。\n先去商店收集其他角色吧！", hi="अभी चुनने के लिए कोई किरदार नहीं।\nपहले दुकान से दूसरे किरदार जुटाएँ!",
        es="Aún no hay personajes para elegir.\n¡Consigue otros en la tienda primero!", fr="Aucun personnage à choisir pour l’instant.\nCollectionne-en d’abord dans la boutique !",
        ar="لا توجد شخصيات للاختيار بعد.\nاجمع شخصيات أخرى من المتجر أولًا!", de="Noch keine Figuren zur Auswahl.\nSammle zuerst andere im Shop!",
        pt="Ainda não há personagens para escolher.\nColecione outros na loja primeiro!", ru="Пока некого выбрать.\nСначала соберите других персонажей в магазине!",
        ja="まだ選べるキャラがいません。\n先にショップでほかのキャラを集めよう！", th="ยังไม่มีตัวละครให้เลือก\nสะสมตัวละครอื่นในร้านค้าก่อนนะ!",
        vi="Chưa có nhân vật để chọn.\nHãy sưu tầm nhân vật khác trong cửa hàng trước!", id="Belum ada karakter untuk dipilih.\nKumpulkan karakter lain di toko dulu!",
    )),
    ("save", [], dict(
        ko="저장", en="Save", zh="保存", hi="सेव करें", es="Guardar", fr="Enregistrer", ar="حفظ", de="Speichern", pt="Salvar",
        ru="Сохранить", ja="保存", th="บันทึก", vi="Lưu", id="Simpan",
    )),
    ("cancel", [], dict(
        ko="취소", en="Cancel", zh="取消", hi="रद्द करें", es="Cancelar", fr="Annuler", ar="إلغاء", de="Abbrechen", pt="Cancelar",
        ru="Отмена", ja="キャンセル", th="ยกเลิก", vi="Hủy", id="Batal",
    )),
    ("twinSaved", [], dict(
        ko="👯 쌍둥이 효과를 바꿨어요! 다음 판부터 적용돼요", en="👯 Twin effects updated! They apply from your next game",
        zh="👯 双胞胎效果已更改！下一局起生效", hi="👯 जुड़वाँ असर बदल गए! अगले गेम से लागू",
        es="👯 ¡Efectos gemelos cambiados! Se aplican desde la próxima partida", fr="👯 Effets jumeaux modifiés ! Actifs dès la prochaine partie",
        ar="👯 تم تغيير تأثيرات التوأم! تُطبَّق من المباراة التالية", de="👯 Zwillingseffekte geändert! Gilt ab dem nächsten Spiel",
        pt="👯 Efeitos gêmeos alterados! Valem a partir da próxima partida", ru="👯 Эффекты близнецов изменены! Действуют со следующей игры",
        ja="👯 ふたごの効果を変えました！次の試合から", th="👯 เปลี่ยนผลแฝดแล้ว! มีผลตั้งแต่เกมถัดไป",
        vi="👯 Đã đổi hiệu ứng sinh đôi! Áp dụng từ ván sau", id="👯 Efek kembar diubah! Berlaku mulai game berikutnya",
    )),
    ("oracleButton", [], dict(
        ko="🔮 예언 보기 (이기면 점수 절반)", en="🔮 See the prophecy (half points if you win)", zh="🔮 查看预言（获胜得一半分数）",
        hi="🔮 भविष्यवाणी देखें (जीतने पर आधे अंक)", es="🔮 Ver la profecía (mitad de puntos si ganas)", fr="🔮 Voir la prophétie (moitié des points si tu gagnes)",
        ar="🔮 شاهد النبوءة (نصف النقاط إذا فزت)", de="🔮 Prophezeiung ansehen (halbe Punkte bei Sieg)", pt="🔮 Ver a profecia (metade dos pontos se vencer)",
        ru="🔮 Пророчество (при победе половина очков)", ja="🔮 よげんを見る（勝っても点数半分）", th="🔮 ดูคำพยากรณ์ (ชนะได้แต้มครึ่งเดียว)",
        vi="🔮 Xem lời tiên tri (thắng được nửa điểm)", id="🔮 Lihat ramalan (menang dapat setengah poin)",
    )),
    ("oracleUsed", [], dict(
        ko="🔮 예언을 썼어요 · 이기면 점수 절반", en="🔮 Prophecy used · a win gives half points", zh="🔮 已使用预言 · 获胜得一半分数",
        hi="🔮 भविष्यवाणी इस्तेमाल हुई · जीत पर आधे अंक", es="🔮 Profecía usada · ganar da la mitad de puntos", fr="🔮 Prophétie utilisée · victoire à moitié des points",
        ar="🔮 تم استخدام النبوءة · الفوز يمنح نصف النقاط", de="🔮 Prophezeiung genutzt · Sieg gibt halbe Punkte", pt="🔮 Profecia usada · vencer dá metade dos pontos",
        ru="🔮 Пророчество использовано · победа даст половину очков", ja="🔮 よげんを使いました · 勝っても点数半分", th="🔮 ใช้คำพยากรณ์แล้ว · ชนะได้แต้มครึ่งเดียว",
        vi="🔮 Đã dùng lời tiên tri · thắng được nửa điểm", id="🔮 Ramalan dipakai · menang dapat setengah poin",
    )),
    ("hintAttack", [("a", "String", "String"), ("b", "String", "String")], dict(
        ko="🔮 예언: 내 {a} → 상대 {b} 공격!", en="🔮 Prophecy: attack their {b} with your {a}!", zh="🔮 预言：用你的{a}攻击对手的{b}！",
        hi="🔮 भविष्यवाणी: अपने {a} से विरोधी के {b} पर हमला!", es="🔮 Profecía: ¡ataca su {b} con tu {a}!", fr="🔮 Prophétie : attaque son {b} avec ton {a} !",
        ar="🔮 النبوءة: هاجم {b} الخصم بـ{a} الخاصة بك!", de="🔮 Prophezeiung: Greif mit deiner {a} seine {b} an!", pt="🔮 Profecia: ataque o {b} dele com seu {a}!",
        ru="🔮 Пророчество: атакуйте его «{b}» своей «{a}»!", ja="🔮 よげん：自分の{a}で相手の{b}をこうげき！", th="🔮 คำพยากรณ์: ใช้{a}ของคุณโจมตี{b}ของคู่แข่ง!",
        vi="🔮 Tiên tri: dùng {a} của bạn tấn công {b} đối thủ!", id="🔮 Ramalan: serang {b} lawan dengan {a} milikmu!",
    )),
    ("hintBoost", [("a", "String", "String"), ("b", "String", "String")], dict(
        ko="🔮 예언: 내 {a} → 내 {b} 강화!", en="🔮 Prophecy: boost your {b} with your {a}!", zh="🔮 预言：用你的{a}强化你的{b}！",
        hi="🔮 भविष्यवाणी: अपने {a} से अपना {b} मज़बूत करें!", es="🔮 Profecía: ¡refuerza tu {b} con tu {a}!", fr="🔮 Prophétie : renforce ton {b} avec ton {a} !",
        ar="🔮 النبوءة: عزّز {b} الخاصة بك بـ{a}!", de="🔮 Prophezeiung: Stärke deine {b} mit deiner {a}!", pt="🔮 Profecia: reforce seu {b} com seu {a}!",
        ru="🔮 Пророчество: усильте свою «{b}» своей «{a}»!", ja="🔮 よげん：自分の{a}で自分の{b}をパワーアップ！", th="🔮 คำพยากรณ์: ใช้{a}เสริม{b}ของคุณ!",
        vi="🔮 Tiên tri: dùng {a} tăng sức cho {b} của bạn!", id="🔮 Ramalan: perkuat {b} milikmu dengan {a}!",
    )),
    ("hintSplit", [("a", "String", "String")], dict(
        ko="🔮 예언: 내 {a} 분할!", en="🔮 Prophecy: split your {a}!", zh="🔮 预言：分裂你的{a}！", hi="🔮 भविष्यवाणी: अपना {a} स्प्लिट करें!",
        es="🔮 Profecía: ¡divide tu {a}!", fr="🔮 Prophétie : divise ton {a} !", ar="🔮 النبوءة: قسّم {a} الخاصة بك!", de="🔮 Prophezeiung: Teile deine {a}!",
        pt="🔮 Profecia: divida seu {a}!", ru="🔮 Пророчество: разделите свою «{a}»!", ja="🔮 よげん：自分の{a}をぶんかつ！", th="🔮 คำพยากรณ์: แบ่ง{a}ของคุณ!",
        vi="🔮 Tiên tri: chia {a} của bạn!", id="🔮 Ramalan: bagi {a} milikmu!",
    )),
    ("hintRevive", [("a", "String", "String")], dict(
        ko="🔮 예언: {a} 살리기!", en="🔮 Prophecy: revive your {a}!", zh="🔮 预言：复活你的{a}！", hi="🔮 भविष्यवाणी: अपना {a} वापस लाएँ!",
        es="🔮 Profecía: ¡revive tu {a}!", fr="🔮 Prophétie : ressuscite ton {a} !", ar="🔮 النبوءة: أحيِ {a} الخاصة بك!", de="🔮 Prophezeiung: Belebe deine {a} wieder!",
        pt="🔮 Profecia: reviva seu {a}!", ru="🔮 Пророчество: оживите свою «{a}»!", ja="🔮 よげん：{a}を復活！", th="🔮 คำพยากรณ์: ชุบชีวิต{a}!",
        vi="🔮 Tiên tri: hồi sinh {a}!", id="🔮 Ramalan: hidupkan {a}!",
    )),
    ("treasureCoins", [("n", "Int", "Int")], dict(
        ko="📦 보물상자가 열렸어요! 💰 +{n}", en="📦 A treasure chest opened! 💰 +{n}", zh="📦 宝箱打开了！💰 +{n}", hi="📦 खज़ाने का संदूक खुला! 💰 +{n}",
        es="📦 ¡Se abrió un cofre del tesoro! 💰 +{n}", fr="📦 Un coffre au trésor s’est ouvert ! 💰 +{n}", ar="📦 انفتح صندوق الكنز! 💰 +{n}",
        de="📦 Eine Schatztruhe ist aufgegangen! 💰 +{n}", pt="📦 Um baú do tesouro abriu! 💰 +{n}", ru="📦 Сундук открылся! 💰 +{n}",
        ja="📦 宝箱がひらいた！💰 +{n}", th="📦 หีบสมบัติเปิดแล้ว! 💰 +{n}", vi="📦 Rương báu đã mở! 💰 +{n}", id="📦 Peti harta terbuka! 💰 +{n}",
    )),
    ("treasurePotion", [], dict(
        ko="📦 보물상자가 열렸어요! 💖 부활물약 +1", en="📦 A treasure chest opened! 💖 +1 revive potion", zh="📦 宝箱打开了！💖 复活药水 +1",
        hi="📦 खज़ाने का संदूक खुला! 💖 रिवाइव पोशन +1", es="📦 ¡Se abrió un cofre del tesoro! 💖 +1 poción de revivir",
        fr="📦 Un coffre au trésor s’est ouvert ! 💖 +1 potion de résurrection", ar="📦 انفتح صندوق الكنز! 💖 +1 جرعة إحياء",
        de="📦 Eine Schatztruhe ist aufgegangen! 💖 +1 Wiederbelebungstrank", pt="📦 Um baú do tesouro abriu! 💖 +1 poção de reviver",
        ru="📦 Сундук открылся! 💖 +1 зелье оживления", ja="📦 宝箱がひらいた！💖 復活薬 +1", th="📦 หีบสมบัติเปิดแล้ว! 💖 ยาชุบชีวิต +1",
        vi="📦 Rương báu đã mở! 💖 +1 thuốc hồi sinh", id="📦 Peti harta terbuka! 💖 +1 ramuan hidup",
    )),
    ("oracleHalf", [], dict(
        ko="🔮 예언을 써서 이번 판 점수는 절반이에요", en="🔮 You used the prophecy, so this game's points are halved",
        zh="🔮 本局使用了预言，分数减半", hi="🔮 भविष्यवाणी इस्तेमाल हुई, इसलिए इस गेम के अंक आधे",
        es="🔮 Usaste la profecía: los puntos de esta partida son la mitad", fr="🔮 Tu as utilisé la prophétie : points de la partie divisés par deux",
        ar="🔮 استخدمت النبوءة، لذا نقاط هذه المباراة نصفها", de="🔮 Prophezeiung genutzt: halbe Punkte in diesem Spiel",
        pt="🔮 Você usou a profecia: os pontos desta partida caem pela metade", ru="🔮 Вы использовали пророчество — очки за игру уменьшены вдвое",
        ja="🔮 よげんを使ったので、この試合の点数は半分", th="🔮 ใช้คำพยากรณ์แล้ว เกมนี้ได้แต้มครึ่งเดียว",
        vi="🔮 Bạn đã dùng lời tiên tri nên ván này được nửa điểm", id="🔮 Kamu memakai ramalan, jadi poin game ini setengahnya",
    )),
]


def kt_str(s, args):
    s = s.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n").replace("$", "\\$")
    for a, _, _ in args:
        s = s.replace("{" + a + "}", "${" + a + "}")
    return '"' + s + '"'


def sw_str(s, args):
    s = s.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n")
    for a, _, _ in args:
        s = s.replace("{" + a + "}", "\\(" + a + ")")
    return '"' + s + '"'


def main():
    for name, args, d in T:
        assert set(d) == set(LANGS), (name, set(LANGS) ^ set(d))
        for l in LANGS:
            for a, _, _ in args:
                assert "{" + a + "}" in d[l], (name, l, a)
    kt = ["// 자동 생성: tools/i18n/new_chars.py (직접 고치지 말고 거기서 고친 뒤 다시 만드세요)",
          "package com.bubble.game.ui", "", "import com.bubble.game.i18n.tr", "",
          "/** 📦 보물 · 🔮 예언 · 👯 쌍둥이 햄스터 문구 */", "object CharText {"]
    sw = ["// 자동 생성: tools/i18n/new_chars.py (직접 고치지 말고 거기서 고친 뒤 다시 만드세요)", "",
          "/// 📦 보물 · 🔮 예언 · 👯 쌍둥이 햄스터 문구", "enum CharText {"]
    for name, args, d in T:
        kparams = ", ".join(f"{a}: {k}" for a, k, _ in args)
        sparams = ", ".join(f"_ {a}: {s}" for a, _, s in args)
        rest_k = ", ".join(f"{l} = {kt_str(d[l], args)}" for l in LANGS[2:])
        rest_s = ", ".join(f"{l}: {sw_str(d[l], args)}" for l in LANGS[2:])
        head_k = f"    fun {name}({kparams}): String = " if args else f"    val {name}: String get() = "
        kt.append(head_k + f"tr({kt_str(d['ko'], args)}, {kt_str(d['en'], args)}, {rest_k})")
        if args:
            sw.append(f"    static func {name}({sparams}) -> String {{ tr({sw_str(d['ko'], args)}, {sw_str(d['en'], args)}, {rest_s}) }}")
        else:
            sw.append(f"    static var {name}: String {{ tr({sw_str(d['ko'], args)}, {sw_str(d['en'], args)}, {rest_s}) }}")
    kt.append("}")
    sw.append("}")
    open(os.path.join(ROOT, "app/src/main/java/com/bubble/game/ui/CharText.kt"), "w").write("\n".join(kt) + "\n")
    open(os.path.join(ROOT, "ios/Bubble/CharText.swift"), "w").write("\n".join(sw) + "\n")
    print("ok", len(T))


if __name__ == "__main__":
    main()
