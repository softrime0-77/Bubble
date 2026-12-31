"""🗺️ 햄스터 모험 (처음 온 사람용 이야기 스테이지 5개) 문구 (15개 언어)를 안드로이드·iOS 파일로.

    python3 tools/text/stage_text.py
→ app/src/main/java/com/bubble/game/ui/StageText.kt · ios/Bubble/StageText.swift
문구 안의 {이름}은 함수 인자(Int)로 바뀜
"""
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANGS = ["ko", "en", "zh", "hi", "es", "fr", "ar", "de", "pt", "ru", "ja", "th", "vi", "id", "tw"]

# 이름: 문구 15개 (LANGS 순서). {이름}이 있으면 함수, 없으면 속성
TEXTS = {
    # ── 공통 ──
    "menu": ["모험", "Story", "冒险", "कहानी", "Historia", "Histoire", "القصة", "Story", "História", "История", "ストーリー", "เนื้อเรื่อง", "Cốt truyện", "Cerita", "冒險"],
    "title": ["🗺️ 햄스터 모험", "🗺️ Hamster Adventure", "🗺️ 仓鼠大冒险", "🗺️ हैम्स्टर का सफ़र", "🗺️ Aventura hámster", "🗺️ L’aventure du hamster", "🗺️ مغامرة الهامستر", "🗺️ Hamster-Abenteuer", "🗺️ Aventura do hamster", "🗺️ Приключение хомяка", "🗺️ ハムスターの冒険", "🗺️ การผจญภัยของแฮมสเตอร์", "🗺️ Cuộc phiêu lưu của Hamster", "🗺️ Petualangan Hamster", "🗺️ 倉鼠大冒險"],
    "intro": [
        "📜 꼬마 햄스터가 독립 편지를 들고 고양이 왕궁으로 떠나요!",
        "📜 A little hamster sets off for the Cat Palace with the letter of independence!",
        "📜 小仓鼠带着独立信，出发前往猫咪王宫！",
        "📜 नन्हा हैम्स्टर आज़ादी की चिट्ठी लेकर बिल्ली महल की ओर निकला!",
        "📜 ¡Un pequeño hámster parte hacia el Palacio Gatuno con la carta de independencia!",
        "📜 Un petit hamster part pour le palais des chats avec la lettre d’indépendance !",
        "📜 هامستر صغير ينطلق إلى قصر القطط حاملًا رسالة الاستقلال!",
        "📜 Ein kleiner Hamster bricht mit dem Unabhängigkeitsbrief zum Katzenpalast auf!",
        "📜 Um pequeno hamster parte para o Palácio dos Gatos com a carta de independência!",
        "📜 Маленький хомяк отправляется в Кошачий дворец с письмом о независимости!",
        "📜 小さなハムスターが独立の手紙を持って、ネコの王宮へ出発！",
        "📜 แฮมสเตอร์ตัวน้อยถือจดหมายประกาศอิสรภาพ มุ่งหน้าสู่วังแมว!",
        "📜 Chú hamster nhỏ mang lá thư độc lập lên đường đến cung điện Mèo!",
        "📜 Hamster kecil berangkat ke Istana Kucing membawa surat kemerdekaan!",
        "📜 小倉鼠帶著獨立信，出發前往貓咪王宮！",
    ],
    "stage": ["스테이지 {n}", "Stage {n}", "第 {n} 关", "स्टेज {n}", "Nivel {n}", "Étape {n}", "المرحلة {n}", "Stufe {n}", "Fase {n}", "Этап {n}", "ステージ {n}", "ด่าน {n}", "Màn {n}", "Tahap {n}", "第 {n} 關"],
    "start": ["대결 시작!", "Start battle!", "开始对决！", "मुकाबला शुरू!", "¡A jugar!", "C’est parti !", "ابدأ المباراة!", "Los geht’s!", "Começar!", "В бой!", "対決スタート！", "เริ่มเลย!", "Bắt đầu!", "Mulai!", "開始對決！"],
    "again": ["다시 하기", "Play again", "再玩一次", "फिर खेलें", "Jugar otra vez", "Rejouer", "العب مجددًا", "Nochmal", "Jogar de novo", "Ещё раз", "もう一度", "เล่นอีกครั้ง", "Chơi lại", "Main lagi", "再玩一次"],
    "retry": ["다시 도전", "Try again", "再挑战", "फिर कोशिश", "Reintentar", "Réessayer", "حاول مجددًا", "Neuer Versuch", "Tentar de novo", "Ещё попытка", "もう一度挑戦", "ลองอีกครั้ง", "Thử lại", "Coba lagi", "再挑戰"],
    "next": ["다음 이야기 ▶", "Next story ▶", "下一个故事 ▶", "आगे की कहानी ▶", "Continuar ▶", "La suite ▶", "التالي ▶", "Weiter ▶", "Continuar ▶", "Дальше ▶", "次のお話 ▶", "ตอนต่อไป ▶", "Tiếp theo ▶", "Lanjut ▶", "下一個故事 ▶"],
    "locked": ["🔒 앞 스테이지를 깨면 열려요", "🔒 Clear the previous stage to unlock", "🔒 通过上一关后开启", "🔒 पिछला स्टेज जीतने पर खुलेगा", "🔒 Supera el nivel anterior", "🔒 Termine l’étape précédente", "🔒 أكمل المرحلة السابقة لفتحها", "🔒 Schaffe zuerst die vorige Stufe", "🔒 Vença a fase anterior", "🔒 Сначала пройдите прошлый этап", "🔒 前のステージをクリアすると開きます", "🔒 ผ่านด่านก่อนหน้าเพื่อปลดล็อก", "🔒 Qua màn trước để mở", "🔒 Selesaikan tahap sebelumnya", "🔒 通過上一關後開啟"],
    "cleared": ["✅ 깼어요", "✅ Cleared", "✅ 已通关", "✅ जीत लिया", "✅ Superado", "✅ Réussie", "✅ اكتملت", "✅ Geschafft", "✅ Vencida", "✅ Пройдено", "✅ クリア", "✅ ผ่านแล้ว", "✅ Đã qua", "✅ Selesai", "✅ 已通關"],
    "reward": ["🎁 처음 이기면 💰{coins} · 💖{potions}", "🎁 First win: 💰{coins} · 💖{potions}", "🎁 首次获胜：💰{coins} · 💖{potions}", "🎁 पहली जीत: 💰{coins} · 💖{potions}", "🎁 Primera victoria: 💰{coins} · 💖{potions}", "🎁 Première victoire : 💰{coins} · 💖{potions}", "🎁 أول فوز: 💰{coins} · 💖{potions}", "🎁 Erster Sieg: 💰{coins} · 💖{potions}", "🎁 Primeira vitória: 💰{coins} · 💖{potions}", "🎁 Первая победа: 💰{coins} · 💖{potions}", "🎁 初勝利で 💰{coins} · 💖{potions}", "🎁 ชนะครั้งแรก: 💰{coins} · 💖{potions}", "🎁 Thắng lần đầu: 💰{coins} · 💖{potions}", "🎁 Menang pertama: 💰{coins} · 💖{potions}", "🎁 首次獲勝：💰{coins} · 💖{potions}"],
    "got": ["🎁 💰 +{coins} · 💖 부활물약 +{potions}", "🎁 💰 +{coins} · 💖 Revive potion +{potions}", "🎁 💰 +{coins} · 💖 复活药水 +{potions}", "🎁 💰 +{coins} · 💖 रिवाइव पोशन +{potions}", "🎁 💰 +{coins} · 💖 Poción de revivir +{potions}", "🎁 💰 +{coins} · 💖 Potion de résurrection +{potions}", "🎁 💰 +{coins} · 💖 جرعة الإحياء +{potions}", "🎁 💰 +{coins} · 💖 Wiederbelebungstrank +{potions}", "🎁 💰 +{coins} · 💖 Poção de reviver +{potions}", "🎁 💰 +{coins} · 💖 Зелье оживления +{potions}", "🎁 💰 +{coins} · 💖 復活薬 +{potions}", "🎁 💰 +{coins} · 💖 ยาชุบชีวิต +{potions}", "🎁 💰 +{coins} · 💖 Thuốc hồi sinh +{potions}", "🎁 💰 +{coins} · 💖 Ramuan bangkit +{potions}", "🎁 💰 +{coins} · 💖 復活藥水 +{potions}"],
    "gotBefore": ["이 스테이지 보상은 이미 받았어요", "You already got this stage’s reward", "本关奖励已经领过了", "इस स्टेज का इनाम आपको मिल चुका है", "Ya recibiste el premio de este nivel", "Tu as déjà reçu la récompense de cette étape", "لقد حصلت على مكافأة هذه المرحلة من قبل", "Belohnung dieser Stufe schon erhalten", "Você já recebeu o prêmio desta fase", "Награда за этот этап уже получена", "このステージの報酬は受け取り済みです", "รับรางวัลด่านนี้ไปแล้ว", "Bạn đã nhận thưởng màn này rồi", "Hadiah tahap ini sudah kamu terima", "本關獎勵已經領過了"],
    "lose": ["괜찮아요! 점수는 줄지 않아요.\n한 번 더 해 봐요 🐹", "That’s okay! You don’t lose any points.\nGive it another go 🐹", "没关系！不会扣分。\n再试一次吧 🐹", "कोई बात नहीं! अंक कम नहीं होते।\nएक बार और कोशिश करें 🐹", "¡No pasa nada! No pierdes puntos.\nInténtalo otra vez 🐹", "Pas grave ! Tu ne perds aucun point.\nRetente ta chance 🐹", "لا بأس! لن تخسر أي نقاط.\nجرّب مرة أخرى 🐹", "Kein Problem! Du verlierst keine Punkte.\nVersuch es noch einmal 🐹", "Tudo bem! Você não perde pontos.\nTente mais uma vez 🐹", "Ничего страшного! Очки не снимаются.\nПопробуйте ещё раз 🐹", "だいじょうぶ！点数は減りません。\nもう一度やってみよう 🐹", "ไม่เป็นไร! ไม่เสียคะแนน\nลองอีกครั้งนะ 🐹", "Không sao! Bạn không bị trừ điểm.\nThử lại lần nữa nhé 🐹", "Tidak apa-apa! Poinmu tidak berkurang.\nCoba sekali lagi 🐹", "沒關係！不會扣分。\n再試一次吧 🐹"],
    "leave": ["지금 나가면 이 스테이지는 처음부터 다시 해야 해요. 점수는 줄지 않아요.", "If you leave now, you’ll have to start this stage over. You won’t lose any points.", "现在离开，这一关要重新开始。不会扣分。", "अभी छोड़ने पर यह स्टेज शुरू से खेलना होगा। अंक कम नहीं होंगे।", "Si sales ahora, tendrás que empezar este nivel de nuevo. No pierdes puntos.", "Si tu pars maintenant, il faudra recommencer cette étape. Tu ne perds aucun point.", "إذا غادرت الآن فستبدأ هذه المرحلة من جديد. لن تخسر أي نقاط.", "Wenn du jetzt gehst, musst du diese Stufe neu beginnen. Du verlierst keine Punkte.", "Se sair agora, terá que recomeçar esta fase. Você não perde pontos.", "Если выйти сейчас, этап придётся начать заново. Очки не снимаются.", "今退出すると、このステージは最初からになります。点数は減りません。", "ถ้าออกตอนนี้ต้องเริ่มด่านนี้ใหม่ แต่ไม่เสียคะแนน", "Nếu rời đi bây giờ, bạn phải chơi lại màn này từ đầu. Không bị trừ điểm.", "Kalau keluar sekarang, tahap ini diulang dari awal. Poinmu tidak berkurang.", "現在離開，這一關要重新開始。不會扣分。"],
    "failed": ["스테이지를 시작하지 못했어요. 인터넷을 확인하고 다시 해 주세요.", "Couldn’t start the stage. Check your internet and try again.", "无法开始关卡。请检查网络后重试。", "स्टेज शुरू नहीं हो सका। इंटरनेट जाँचकर फिर कोशिश करें।", "No se pudo iniciar el nivel. Revisa tu internet e inténtalo de nuevo.", "Impossible de lancer l’étape. Vérifie ta connexion et réessaie.", "تعذّر بدء المرحلة. تحقق من الإنترنت وحاول مجددًا.", "Die Stufe konnte nicht gestartet werden. Prüfe dein Internet und versuch es erneut.", "Não foi possível iniciar a fase. Verifique a internet e tente de novo.", "Не удалось начать этап. Проверьте интернет и попробуйте снова.", "ステージを始められませんでした。通信を確認してもう一度お試しください。", "เริ่มด่านไม่ได้ ตรวจสอบอินเทอร์เน็ตแล้วลองใหม่", "Không thể bắt đầu màn chơi. Hãy kiểm tra mạng và thử lại.", "Tahap tidak bisa dimulai. Periksa internet lalu coba lagi.", "無法開始關卡。請檢查網路後重試。"],
    "finale": ["🎉 편지가 고양이 왕에게 전해졌어요!\n이제 진짜 대결로 🌈 우리 땅을 찾으러 가요!", "🎉 The letter has reached the Cat King!\nNow win real battles and find 🌈 a land of our own!", "🎉 信送到了猫咪国王手中！\n现在去真正的对决，赢得 🌈 我们自己的土地吧！", "🎉 चिट्ठी बिल्ली राजा तक पहुँच गई!\nअब असली मुकाबलों से 🌈 अपनी ज़मीन पाएँ!", "🎉 ¡La carta llegó al Rey Gato!\n¡Ahora, a los duelos de verdad para lograr 🌈 nuestra propia tierra!", "🎉 La lettre est arrivée au Roi des chats !\nPlace aux vrais duels pour gagner 🌈 notre propre terre !", "🎉 وصلت الرسالة إلى ملك القطط!\nوالآن إلى المباريات الحقيقية لنحصل على 🌈 أرضنا!", "🎉 Der Brief ist beim Katzenkönig angekommen!\nJetzt auf in echte Duelle, für 🌈 unser eigenes Land!", "🎉 A carta chegou ao Rei Gato!\nAgora é hora dos duelos de verdade por 🌈 nossa própria terra!", "🎉 Письмо дошло до Кошачьего короля!\nТеперь — в настоящие бои за 🌈 нашу собственную землю!", "🎉 手紙がネコの王さまに届きました！\n次は本当の対決で 🌈 わたしたちの土地を手に入れよう！", "🎉 จดหมายถึงมือราชาแมวแล้ว!\nต่อไปลงสนามจริงเพื่อ 🌈 ดินแดนของเรา!", "🎉 Lá thư đã đến tay Vua Mèo!\nGiờ hãy vào trận thật để giành 🌈 mảnh đất của chúng ta!", "🎉 Surat sudah sampai ke Raja Kucing!\nSekarang bertandinglah sungguhan demi 🌈 tanah kita sendiri!", "🎉 信送到了貓咪國王手中！\n現在去真正的對決，贏得 🌈 我們自己的土地吧！"],

    # ── 1. 길냥이 ──
    "place1": ["성문 밖 골목", "Alley outside the gate", "城门外的小巷", "फाटक के बाहर की गली", "Callejón junto a la puerta", "La ruelle devant la porte", "زقاق خارج البوابة", "Gasse vor dem Stadttor", "Beco fora do portão", "Переулок у ворот", "城門の外の路地", "ตรอกนอกประตูเมือง", "Con hẻm ngoài cổng thành", "Gang di luar gerbang", "城門外的小巷"],
    "cat1": ["하암… 배고프고 졸려… 여긴 내 자리야옹.", "Yaaawn… hungry and sleepy… This is my spot, meow.", "哈啊…又饿又困…这里是我的地盘喵。", "उबासी… भूख भी है, नींद भी… यह मेरी जगह है, म्याऊँ।", "Uaaah… tengo hambre y sueño… Este es mi sitio, miau.", "Ouaaah… j’ai faim et sommeil… C’est ma place, miaou.", "هاااه… أنا جائع ونعسان… هذا مكاني، مياو.", "Uaaah… hungrig und müde… Das ist mein Platz, miau.", "Uaaah… com fome e com sono… Este lugar é meu, miau.", "У-а-ах… Есть хочу и спать… Это моё место, мяу.", "ふわぁ…おなかすいたし、ねむい…ここはぼくの場所だニャ。", "หาว… หิวก็หิว ง่วงก็ง่วง… ตรงนี้ที่ของฉันนะเหมียว", "Oáp… vừa đói vừa buồn ngủ… Chỗ này của ta, meo.", "Hoaaam… lapar dan mengantuk… Ini tempatku, meong.", "哈啊…又餓又睏…這裡是我的地盤喵。"],
    "me1": ["해바라기씨 나눠 줄게! 한 판만 하자!", "I’ll share my sunflower seeds! Just one round!", "分你葵花籽！来玩一局吧！", "सूरजमुखी के बीज बाँटूँगा! बस एक बाज़ी!", "¡Te doy pipas de girasol! ¡Solo una partida!", "Je partage mes graines de tournesol ! Juste une partie !", "سأشاركك بذور دوّار الشمس! جولة واحدة فقط!", "Ich teile meine Sonnenblumenkerne! Nur eine Runde!", "Divido minhas sementes de girassol! Só uma partida!", "Поделюсь семечками! Давай один раунд!", "ひまわりの種をわけてあげる！一回だけ勝負！", "แบ่งเมล็ดทานตะวันให้! เล่นกันสักตานะ!", "Mình chia hạt hướng dương cho! Chơi một ván nhé!", "Kubagi biji bunga matahari! Satu ronde saja!", "分你葵花籽！來玩一局吧！"],
    "hint1": ["💡 상대 방울은 딱 하나! 내 방울로 톡 때려 봐요.", "💡 Just one enemy bubble! Tap it with yours.", "💡 对方只有一个泡泡！用你的泡泡打它吧。", "💡 सामने सिर्फ़ एक बबल! अपने बबल से मारें।", "💡 ¡Solo hay una burbuja rival! Golpéala con la tuya.", "💡 Une seule bulle en face ! Frappe-la avec la tienne.", "💡 لدى الخصم فقاعة واحدة فقط! اضربها بفقاعتك.", "💡 Nur eine Blase beim Gegner! Triff sie mit deiner.", "💡 Só uma bolha rival! Acerte com a sua.", "💡 У соперника всего один пузырь! Ударьте его своим.", "💡 相手のバブルはたった1つ！自分のバブルで当ててみよう。", "💡 คู่แข่งมีฟองเดียว! ใช้ฟองของคุณตีเลย", "💡 Đối thủ chỉ có một bong bóng! Hãy dùng bóng của bạn đánh nó.", "💡 Lawan cuma punya satu gelembung! Pukul dengan milikmu.", "💡 對方只有一個泡泡！用你的泡泡打它吧。"],
    "win1": ["냠냠… 고맙다옹. 털실 공방 쪽 길이 지름길이야!", "Yum… thanks, meow. The yarn workshop is a shortcut!", "嗯嗯…谢谢喵。从毛线工坊走是近路！", "यम यम… शुक्रिया, म्याऊँ। ऊन की दुकान वाला रास्ता छोटा है!", "Ñam… gracias, miau. ¡Por el taller de lana se llega antes!", "Miam… merci, miaou. L’atelier de laine est un raccourci !", "لذيذ… شكرًا، مياو. طريق ورشة الصوف أقصر!", "Mjam… danke, miau. Durch die Wollwerkstatt geht’s schneller!", "Nham… obrigado, miau. Pela oficina de lã é mais perto!", "Ням-ням… спасибо, мяу. Через мастерскую пряжи короче!", "もぐもぐ…ありがとニャ。毛糸工房を通ると近道だよ！", "งั่ม ๆ… ขอบใจนะเหมียว ทางร้านไหมพรมเป็นทางลัด!", "Măm măm… cảm ơn, meo. Đi qua xưởng len là đường tắt đó!", "Nyam… terima kasih, meong. Lewat bengkel benang lebih dekat!", "嗯嗯…謝謝喵。從毛線工坊走是近路！"],

    # ── 2. 털실냥 ──
    "place2": ["털실 공방", "Yarn workshop", "毛线工坊", "ऊन की दुकान", "Taller de lana", "L’atelier de laine", "ورشة الصوف", "Wollwerkstatt", "Oficina de lã", "Мастерская пряжи", "毛糸工房", "ร้านไหมพรม", "Xưởng len", "Bengkel benang", "毛線工坊"],
    "cat2": ["꺄, 털실이 다 엉켰잖아! 이기면 길을 비켜 줄게.", "Eek, my yarn is all tangled! Beat me and I’ll let you by.", "呀，毛线全缠在一起了！赢了我就让你过去。", "अरे, सारा ऊन उलझ गया! मुझे हराओ तो रास्ता दूँगी।", "¡Ay, se me enredó toda la lana! Gáname y te dejo pasar.", "Oh non, ma laine est tout emmêlée ! Bats-moi et tu passes.", "آه، تشابك الصوف كله! اهزمني وسأدعك تمر.", "Iiih, meine Wolle ist ganz verheddert! Besieg mich, dann lass ich dich durch.", "Ai, minha lã embolou toda! Vença e eu deixo você passar.", "Ой, вся пряжа запуталась! Победишь — пропущу.", "きゃっ、毛糸がからまっちゃった！勝ったら通してあげる。", "ว้าย ไหมพรมพันกันหมดแล้ว! ชนะฉันได้จะให้ผ่าน", "Ối, len rối hết cả rồi! Thắng ta thì ta cho qua.", "Aduh, benangku kusut semua! Kalahkan aku, baru boleh lewat.", "呀，毛線全纏在一起了！贏了我就讓你過去。"],
    "me2": ["이기고 나서 털실 푸는 거 도와줄게!", "I’ll win, then help you untangle it!", "等我赢了，就帮你解开毛线！", "जीतकर ऊन सुलझाने में मदद करूँगा!", "¡Primero gano y luego te ayudo a desenredarla!", "Je gagne, puis je t’aide à tout démêler !", "سأفوز ثم أساعدك في فكّ الخيوط!", "Erst gewinne ich, dann helfe ich dir beim Entwirren!", "Eu ganho e depois ajudo a desembolar!", "Выиграю, а потом помогу распутать!", "勝ったら、ほどくのを手伝うね！", "ชนะแล้วจะช่วยแก้ไหมพรมให้นะ!", "Mình thắng xong sẽ giúp gỡ len nhé!", "Aku menang dulu, lalu kubantu uraikan!", "等我贏了，就幫你解開毛線！"],
    "hint2": ["💡 ✂️ 분할로 큰 방울을 둘로 나누면 덜 위험해요.", "💡 ✂️ Split a big bubble in two to keep it safer.", "💡 用 ✂️ 分裂把大泡泡一分为二，会更安全。", "💡 ✂️ बड़े बबल को दो में बाँटें, ख़तरा कम होगा।", "💡 ✂️ Divide una burbuja grande en dos para estar más a salvo.", "💡 ✂️ Divise une grosse bulle en deux pour limiter le risque.", "💡 ✂️ قسّم الفقاعة الكبيرة إلى اثنتين لتكون أكثر أمانًا.", "💡 ✂️ Teile eine große Blase in zwei, dann ist sie sicherer.", "💡 ✂️ Divida uma bolha grande em duas para correr menos risco.", "💡 ✂️ Разделите большой пузырь надвое — так безопаснее.", "💡 ✂️ 分割で大きいバブルを2つに分けると安全です。", "💡 ✂️ แบ่งฟองใหญ่เป็นสองฟองจะปลอดภัยกว่า", "💡 ✂️ Chia bong bóng lớn làm đôi để an toàn hơn.", "💡 ✂️ Bagi gelembung besar jadi dua agar lebih aman.", "💡 用 ✂️ 分裂把大泡泡一分為二，會更安全。"],
    "win2": ["다 풀렸다! 고마워. 왕궁에 가려면 상자 창고를 지나야 해.", "All untangled! Thank you. The way to the palace goes through the box warehouse.", "全解开了！谢谢你。去王宫要经过箱子仓库哦。", "सब सुलझ गया! शुक्रिया। महल का रास्ता डिब्बों के गोदाम से जाता है।", "¡Desenredada! Gracias. Para ir al palacio hay que cruzar el almacén de cajas.", "Tout est démêlé ! Merci. Pour le palais, traverse l’entrepôt de cartons.", "انفكّت كلها! شكرًا. الطريق إلى القصر يمر بمستودع الصناديق.", "Alles entwirrt! Danke. Zum Palast geht es durch das Kistenlager.", "Tudo desembolado! Obrigada. O caminho do palácio passa pelo depósito de caixas.", "Всё распуталось! Спасибо. Дорога во дворец идёт через склад коробок.", "ほどけた！ありがとう。王宮へは箱の倉庫を通るんだよ。", "แก้ได้หมดแล้ว! ขอบใจนะ ไปวังต้องผ่านโกดังกล่อง", "Gỡ xong hết rồi! Cảm ơn nhé. Muốn tới cung điện phải qua kho hộp.", "Sudah terurai! Terima kasih. Ke istana harus lewat gudang kardus.", "全解開了！謝謝你。去王宮要經過箱子倉庫喔。"],

    # ── 3. 상자냥 ──
    "place3": ["상자 창고", "Box warehouse", "箱子仓库", "डिब्बों का गोदाम", "Almacén de cajas", "L’entrepôt de cartons", "مستودع الصناديق", "Kistenlager", "Depósito de caixas", "Склад коробок", "箱の倉庫", "โกดังกล่อง", "Kho hộp", "Gudang kardus", "箱子倉庫"],
    "cat3": ["여기 상자는 전부 내 집이야! 뽁뽁이도 있다옹!", "Every box here is my home! I’ve got bubble wrap too, meow!", "这里的箱子全是我的家！我还有泡泡膜喵！", "यहाँ का हर डिब्बा मेरा घर है! मेरे पास बबल रैप भी है, म्याऊँ!", "¡Todas estas cajas son mi casa! ¡Y tengo plástico de burbujas, miau!", "Tous ces cartons sont ma maison ! Et j’ai du papier bulle, miaou !", "كل صندوق هنا بيتي! ولديّ غلاف فقاعات أيضًا، مياو!", "Jede Kiste hier ist mein Zuhause! Und Luftpolsterfolie hab ich auch, miau!", "Todas as caixas daqui são minha casa! E tenho plástico-bolha, miau!", "Все коробки здесь — мой дом! И пупырка у меня есть, мяу!", "ここの箱はぜんぶ私のおうち！プチプチもあるニャ！", "กล่องทุกใบที่นี่คือบ้านของฉัน! มีบับเบิลกันกระแทกด้วยนะเหมียว!", "Hộp nào ở đây cũng là nhà ta! Ta còn có xốp bong bóng nữa, meo!", "Semua kardus di sini rumahku! Aku juga punya bubble wrap, meong!", "這裡的箱子全是我的家！我還有泡泡膜喵！"],
    "me3": ["편지만 전하면 돼! 잠깐만 지나갈게!", "I only need to deliver a letter! Just passing through!", "我只是去送信！借过一下！", "मुझे बस एक चिट्ठी पहुँचानी है! ज़रा निकलने दो!", "¡Solo tengo que entregar una carta! ¡Déjame pasar!", "Je dois juste livrer une lettre ! Je ne fais que passer !", "عليّ فقط تسليم رسالة! سأمرّ سريعًا!", "Ich muss nur einen Brief abgeben! Ich will nur kurz durch!", "Só preciso entregar uma carta! Estou só de passagem!", "Мне только письмо доставить! Я просто пройду!", "手紙を届けるだけ！ちょっと通してね！", "แค่ไปส่งจดหมาย! ขอผ่านแป๊บเดียว!", "Mình chỉ đi đưa thư thôi! Cho mình qua chút nhé!", "Aku cuma mau mengantar surat! Numpang lewat!", "我只是去送信！借過一下！"],
    "hint3": ["💡 🫧 뽁뽁이는 공격을 한 번 막아요. 한 번 더 때리면 돼요!", "💡 🫧 Bubble wrap blocks one hit. Just hit again!", "💡 🫧 泡泡膜会挡住一次攻击。再打一次就好！", "💡 🫧 बबल रैप एक वार रोकता है। बस फिर से मारें!", "💡 🫧 El plástico de burbujas para un golpe. ¡Golpea otra vez!", "💡 🫧 Le papier bulle bloque un coup. Frappe encore !", "💡 🫧 غلاف الفقاعات يصدّ ضربة واحدة. اضرب مرة أخرى!", "💡 🫧 Die Folie hält einen Treffer ab. Einfach nochmal!", "💡 🫧 O plástico-bolha segura um golpe. É só bater de novo!", "💡 🫧 Пупырка держит один удар. Просто ударьте ещё раз!", "💡 🫧 プチプチは攻撃を1回防ぎます。もう一度当てよう！", "💡 🫧 บับเบิลกันได้หนึ่งครั้ง ตีซ้ำอีกทีได้เลย!", "💡 🫧 Xốp bong bóng chặn được một đòn. Cứ đánh thêm lần nữa!", "💡 🫧 Bubble wrap menahan satu pukulan. Pukul saja lagi!", "💡 🫧 泡泡膜會擋住一次攻擊。再打一次就好！"],
    "win3": ["졌다옹… 지붕 위로 올라가면 왕궁이 보여. 밤엔 닌자를 조심해!", "I lost, meow… Climb to the roof and you’ll see the palace. Beware of the ninja at night!", "输了喵…爬上屋顶就能看到王宫。晚上小心忍者！", "मैं हार गई, म्याऊँ… छत पर चढ़ो, महल दिखेगा। रात में निंजा से बचना!", "Perdí, miau… Sube al tejado y verás el palacio. ¡Cuidado con el ninja de noche!", "J’ai perdu, miaou… Monte sur le toit, tu verras le palais. Gare au ninja la nuit !", "خسرت، مياو… اصعد إلى السطح لترى القصر. واحذر النينجا ليلًا!", "Verloren, miau… Vom Dach aus siehst du den Palast. Nachts hüte dich vor dem Ninja!", "Perdi, miau… Suba no telhado e verá o palácio. Cuidado com o ninja à noite!", "Проиграла, мяу… С крыши виден дворец. Ночью берегись ниндзя!", "負けたニャ…屋根にのぼれば王宮が見えるよ。夜は忍者に気をつけて！", "แพ้แล้วเหมียว… ขึ้นไปบนหลังคาจะเห็นวัง กลางคืนระวังนินจานะ!", "Thua rồi, meo… Leo lên mái nhà sẽ thấy cung điện. Đêm xuống coi chừng ninja!", "Aku kalah, meong… Naik ke atap, istana akan terlihat. Malam hari awas ninja!", "輸了喵…爬上屋頂就能看到王宮。晚上小心忍者！"],

    # ── 4. 닌자냥 ──
    "place4": ["달빛 지붕", "Moonlit rooftop", "月光屋顶", "चाँदनी छत", "Tejado a la luz de la luna", "Le toit au clair de lune", "سطح تحت ضوء القمر", "Dach im Mondschein", "Telhado ao luar", "Крыша в лунном свете", "月夜の屋根", "หลังคาใต้แสงจันทร์", "Mái nhà dưới trăng", "Atap di bawah bulan", "月光屋頂"],
    "cat4": ["…느리군. 내 그림자도 못 따라올 거다냥.", "…Slow. You can’t even catch my shadow, meow.", "…太慢了。你连我的影子都追不上喵。", "…धीमे हो। मेरी परछाईं भी नहीं पकड़ पाओगे, म्याऊँ।", "…Lento. No alcanzarás ni mi sombra, miau.", "…Trop lent. Tu n’attraperas même pas mon ombre, miaou.", "…بطيء. لن تلحق حتى بظلّي، مياو.", "…Langsam. Nicht mal meinen Schatten holst du ein, miau.", "…Lento. Você não alcança nem a minha sombra, miau.", "…Медленно. Тебе и тень мою не догнать, мяу.", "…おそい。拙者の影にも追いつけぬニャ。", "…ช้าไป แม้แต่เงาของข้าก็ตามไม่ทันหรอกเหมียว", "…Chậm quá. Ngươi còn không theo kịp cái bóng của ta, meo.", "…Lambat. Bayanganku pun tak akan terkejar, meong.", "…太慢了。你連我的影子都追不上喵。"],
    "me4": ["작아도 난 빨라! 쳇바퀴로 단련했거든!", "I’m small but fast! I trained on my wheel!", "我虽小但很快！我可是在跑轮上练过的！", "छोटा हूँ पर तेज़ हूँ! पहिए पर दौड़कर सीखा है!", "¡Soy pequeño pero rápido! ¡He entrenado en mi rueda!", "Petit mais rapide ! Je m’entraîne dans ma roue !", "أنا صغير لكن سريع! تدرّبت على عجلتي!", "Klein, aber schnell! Ich hab im Laufrad trainiert!", "Sou pequeno, mas rápido! Treinei na minha rodinha!", "Я маленький, но быстрый! Я тренировался в колесе!", "小さくても速いよ！回し車できたえたんだ！", "ตัวเล็กแต่เร็วนะ! ฝึกวิ่งวงล้อมาแล้ว!", "Nhỏ nhưng nhanh lắm! Mình luyện trên bánh xe rồi!", "Aku kecil tapi cepat! Aku berlatih di roda putar!", "我雖小但很快！我可是在跑輪上練過的！"],
    "hint4": ["💡 ⏱ 내 차례가 {sec}초로 짧아요. 빨리 골라요!", "💡 ⏱ You only get {sec} seconds a turn. Decide fast!", "💡 ⏱ 每回合只有 {sec} 秒。快点决定！", "💡 ⏱ हर बारी सिर्फ़ {sec} सेकंड की है। जल्दी चुनें!", "💡 ⏱ Solo tienes {sec} segundos por turno. ¡Decide rápido!", "💡 ⏱ Tu n’as que {sec} secondes par tour. Décide vite !", "💡 ⏱ لديك {sec} ثانية فقط لكل دور. قرّر بسرعة!", "💡 ⏱ Du hast nur {sec} Sekunden pro Zug. Entscheide schnell!", "💡 ⏱ Você só tem {sec} segundos por turno. Decida rápido!", "💡 ⏱ На ход всего {sec} сек. Решайте быстро!", "💡 ⏱ 自分の番は{sec}秒だけ。すばやく選ぼう！", "💡 ⏱ มีเวลาตาละ {sec} วินาทีเท่านั้น รีบเลือก!", "💡 ⏱ Mỗi lượt chỉ có {sec} giây. Chọn nhanh nhé!", "💡 ⏱ Giliranmu cuma {sec} detik. Pilih cepat!", "💡 ⏱ 每回合只有 {sec} 秒。快點決定！"],
    "win4": ["훌륭하다. 왕궁 문은 저 아래다. 문지기 대장은 쉽게 쓰러지지 않아.", "Impressive. The palace gate is below. Its captain doesn’t fall easily.", "了不起。王宫大门就在下面。守门队长可没那么容易倒下。", "शाबाश। महल का फाटक नीचे है। वहाँ का कप्तान आसानी से नहीं गिरता।", "Impresionante. La puerta del palacio está abajo. Su capitana no cae fácilmente.", "Impressionnant. La porte du palais est en bas. Son capitaine ne tombe pas facilement.", "رائع. بوابة القصر في الأسفل. قائد الحرس لا يسقط بسهولة.", "Beeindruckend. Das Palasttor liegt dort unten. Die Wache dort fällt nicht so leicht.", "Impressionante. O portão do palácio fica lá embaixo. O capitão não cai fácil.", "Впечатляет. Ворота дворца внизу. Капитана стражи так просто не свалить.", "見事だ。王宮の門はこの下。門番の隊長はそう簡単には倒れぬぞ。", "เยี่ยมมาก ประตูวังอยู่ข้างล่าง หัวหน้ายามไม่ล้มง่าย ๆ หรอกนะ", "Giỏi lắm. Cổng cung điện ở ngay dưới kia. Đội trưởng gác cổng không dễ gục đâu.", "Hebat. Gerbang istana ada di bawah. Kaptennya tidak mudah tumbang.", "了不起。王宮大門就在下面。守門隊長可沒那麼容易倒下。"],

    # ── 5. 아홉목숨냥 ──
    "place5": ["왕궁 문 앞", "Palace gate", "王宫大门前", "महल का फाटक", "La puerta del palacio", "La porte du palais", "بوابة القصر", "Vor dem Palasttor", "Portão do palácio", "Ворота дворца", "王宮の門の前", "หน้าประตูวัง", "Trước cổng cung điện", "Gerbang istana", "王宮大門前"],
    "cat5": ["나는 왕궁 문지기 대장! 쓰러져도 다시 일어난다옹!", "I’m the captain of the palace guard! Knock me down and I get back up, meow!", "我是王宫守门队长！倒下了也会再站起来喵！", "मैं महल के पहरेदारों का कप्तान हूँ! गिरकर भी फिर उठता हूँ, म्याऊँ!", "¡Mando la guardia del palacio! ¡Si caigo, me levanto otra vez, miau!", "Je commande la garde du palais ! Si je tombe, je me relève, miaou !", "أنا قائد حرس القصر! إن سقطت أنهض من جديد، مياو!", "Ich führe die Palastwache an! Falle ich um, stehe ich wieder auf, miau!", "Eu comando a guarda do palácio! Se eu cair, levanto de novo, miau!", "Я — капитан дворцовой стражи! Упаду — и снова встану, мяу!", "われは王宮の門番隊長！たおれても、また立ち上がるニャ！", "ข้าคือหัวหน้ายามประตูวัง! ล้มแล้วก็ลุกขึ้นใหม่ได้เหมียว!", "Ta là đội trưởng gác cung điện! Ngã rồi ta lại đứng dậy, meo!", "Akulah kapten penjaga istana! Jatuh pun aku bangkit lagi, meong!", "我是王宮守門隊長！倒下了也會再站起來喵！"],
    "me5": ["모두의 편지야. 여기서 돌아갈 순 없어!", "This letter is from all of us. I can’t turn back now!", "这是大家的信。我不能在这里回头！", "यह हम सबकी चिट्ठी है। अब लौट नहीं सकता!", "Esta carta es de todos. ¡No puedo volverme ahora!", "Cette lettre vient de nous tous. Pas question de faire demi-tour !", "هذه رسالة منا جميعًا. لا يمكنني التراجع الآن!", "Der Brief ist von uns allen. Ich kann jetzt nicht umkehren!", "Esta carta é de todos nós. Não posso voltar agora!", "Это письмо от всех нас. Назад пути нет!", "みんなの手紙なんだ。ここで引き返せない！", "นี่คือจดหมายของพวกเราทุกคน จะถอยตอนนี้ไม่ได้!", "Đây là lá thư của tất cả chúng mình. Không thể quay về lúc này!", "Ini surat dari kami semua. Aku tak bisa mundur sekarang!", "這是大家的信。我不能在這裡回頭！"],
    "hint5": ["💡 🐈‍⬛ 다 터뜨려도 한 번 되살아나요. 끝까지 방심하지 마요!", "💡 🐈‍⬛ It comes back to life once. Stay sharp to the end!", "💡 🐈‍⬛ 全部戳破后还会复活一次。别大意！", "💡 🐈‍⬛ सब फोड़ने पर भी एक बार जी उठता है। आख़िर तक सावधान!", "💡 🐈‍⬛ Revive una vez. ¡No te confíes hasta el final!", "💡 🐈‍⬛ Il revient à la vie une fois. Reste sur tes gardes !", "💡 🐈‍⬛ يعود إلى الحياة مرة واحدة. ابقَ حذرًا حتى النهاية!", "💡 🐈‍⬛ Steht einmal wieder auf. Bleib bis zum Schluss wachsam!", "💡 🐈‍⬛ Volta à vida uma vez. Fique atento até o fim!", "💡 🐈‍⬛ Один раз оживает. Будьте начеку до конца!", "💡 🐈‍⬛ 全部割っても1回だけ復活します。最後まで油断しないで！", "💡 🐈‍⬛ ฟื้นได้หนึ่งครั้ง อย่าประมาทจนจบ!", "💡 🐈‍⬛ Sẽ sống lại một lần. Đừng chủ quan đến phút cuối!", "💡 🐈‍⬛ Bisa hidup lagi sekali. Tetap waspada sampai akhir!", "💡 🐈‍⬛ 全部戳破後還會復活一次。別大意！"],
    "win5": ["하하, 졌다! 그 용기, 임금님께 직접 전해라. 문을 열어라!", "Ha ha, you got me! Take that courage to the King yourself. Open the gate!", "哈哈，我输了！带着这份勇气亲自去见国王吧。开门！", "हा हा, मैं हारा! यह हिम्मत ख़ुद राजा को दिखाओ। फाटक खोलो!", "¡Ja, ja, me ganaste! Lleva ese valor ante el Rey. ¡Abrid la puerta!", "Ha ha, j’ai perdu ! Va montrer ce courage au Roi. Ouvrez la porte !", "هاها، خسرت! خذ هذه الشجاعة إلى الملك بنفسك. افتحوا البوابة!", "Haha, verloren! Zeig diesen Mut dem König selbst. Öffnet das Tor!", "Ha ha, perdi! Leve essa coragem ao Rei. Abram o portão!", "Ха-ха, твоя взяла! Покажи эту смелость самому Королю. Открыть ворота!", "はっはっは、負けた！その勇気、王さまに直接見せるがよい。門を開けよ！", "ฮ่าฮ่า ข้าแพ้แล้ว! นำความกล้านี้ไปให้ราชาเห็นเองเถอะ เปิดประตู!", "Ha ha, ta thua rồi! Hãy mang lòng dũng cảm ấy đến gặp Nhà vua. Mở cổng!", "Haha, aku kalah! Bawa keberanian itu langsung ke Raja. Buka gerbang!", "哈哈，我輸了！帶著這份勇氣親自去見國王吧。開門！"],
}

# 스테이지 번호로 고르는 문구 (Int → String)
BY_STAGE = ["place", "cat", "me", "hint", "win"]


def args_of(t: list) -> list:
    return list(dict.fromkeys(re.findall(r"\{(\w+)\}", t[0])))


def esc(s: str) -> str:
    return s.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n")


def kt(s: str) -> str:
    return '"' + re.sub(r"\{(\w+)\}", r"${\1}", esc(s).replace("$", "\\$")) + '"'


def swift(s: str) -> str:
    return '"' + re.sub(r"\{(\w+)\}", r"\\(\1)", esc(s)) + '"'


def kotlin() -> str:
    out = ["package com.bubble.game.ui", "", "import com.bubble.game.i18n.tr", "",
           "/** 🗺️ 햄스터 모험 문구. tools/text/stage_text.py가 만듦 (직접 고치지 않기) */", "object StageText {"]
    for name, t in TEXTS.items():
        a = args_of(t)
        head = f"fun {name}({', '.join(x + ': Int' for x in a)}): String =" if a else f"val {name}: String get() ="
        rest = ", ".join(f"{lang} = {kt(s)}" for lang, s in zip(LANGS[2:], t[2:]))
        out.append(f"    {head} tr({kt(t[0])}, {kt(t[1])}, {rest})")
    for g in BY_STAGE:
        out += ["", f"    fun {g}(stage: Int): String = when (stage) {{"]
        for i in range(1, 6):
            call = f"{g}{i}" + ("(Stages.of(stage).turnSec)" if args_of(TEXTS[f"{g}{i}"]) else "")
            out.append(f"        {i if i < 5 else 'else'} -> {call}")
        out.append("    }")
    out.insert(2, "import com.bubble.game.game.Stages")
    return "\n".join(out + ["}", ""])


def swift_file() -> str:
    out = ["import BubbleCore", "", "/// 🗺️ 햄스터 모험 문구. tools/text/stage_text.py가 만듦 (직접 고치지 않기)", "enum StageText {"]
    for name, t in TEXTS.items():
        a = args_of(t)
        head = f"static func {name}({', '.join('_ ' + x + ': Int' for x in a)}) -> String {{" if a else f"static var {name}: String {{"
        rest = ", ".join(f"{lang}: {swift(s)}" for lang, s in zip(LANGS[2:], t[2:]))
        out.append(f"    {head} tr({swift(t[0])}, {swift(t[1])}, {rest}) }}")
    for g in BY_STAGE:
        out += ["", f"    static func {g}(_ stage: Int) -> String {{", "        switch stage {"]
        for i in range(1, 6):
            call = f"{g}{i}" + ("(Stages.of(stage).turnSec)" if args_of(TEXTS[f"{g}{i}"]) else "")
            out.append(f"        {f'case {i}' if i < 5 else 'default'}: return {call}")
        out += ["        }", "    }"]
    return "\n".join(out + ["}", ""])


if __name__ == "__main__":
    for name, t in TEXTS.items():
        assert len(t) == len(LANGS), (name, len(t))
        for lang, s in zip(LANGS, t):
            assert sorted(set(re.findall(r"\{(\w+)\}", s))) == sorted(args_of(t)), (name, lang)
    with open(os.path.join(ROOT, "app/src/main/java/com/bubble/game/ui/StageText.kt"), "w", encoding="utf-8") as f:
        f.write(kotlin())
    with open(os.path.join(ROOT, "ios/Bubble/StageText.swift"), "w", encoding="utf-8") as f:
        f.write(swift_file())
    print(len(TEXTS), "texts")
