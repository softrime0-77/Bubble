// 안드로이드 app/src/main/java/com/bubble/game/ui/CatText.kt와 같은 문구

/// 🍼 길냥이 · 🥷 닌자냥 · 🕶️ 스파이냥 문구 (15개 언어)
enum CatText {
    static func strayDesc(_ loss: Int, _ mx: Int, _ today: Int) -> String { tr(
        "🍼 동냥 그릇!\n· 랜덤 매칭·점수 걸린 친구 대전에서 지면 💰 +\(loss)\n(하루 최대 \(mx) · 오늘 \(today)/\(mx) · 기권한 판은 빼고)\n· 고양이 왕국에서 쫓겨나 햄스터 마을에 온 길냥이 · 영구",
        "🍼 Begging bowl!\n· Lose a Random Match or scored friend match: 💰 +\(loss)\n(max \(mx) a day · today \(today)/\(mx) · not for forfeits)\n· A stray kicked out of the Cat Kingdom, now living in Hamster Town · permanent",
        zh: "🍼 讨饭碗！\n· 随机匹配或计分好友对战输了 💰 +\(loss)\n（每天最多 \(mx) · 今天 \(today)/\(mx) · 认输的局不算）\n· 被赶出猫王国、来到仓鼠村的流浪猫 · 永久",
        hi: "🍼 भीख का कटोरा!\n· रैंडम मैच या स्कोर वाले दोस्त मुकाबले में हारने पर 💰 +\(loss)\n(दिन में अधिकतम \(mx) · आज \(today)/\(mx) · हार मानने पर नहीं)\n· बिल्ली राज्य से निकाली गई आवारा बिल्ली, अब हैम्स्टर गाँव में · स्थायी",
        es: "🍼 ¡Cuenco de limosna!\n· Pierde una Partida aleatoria o amistosa puntuada: 💰 +\(loss)\n(máx. \(mx) al día · hoy \(today)/\(mx) · no al rendirte)\n· Una gata callejera expulsada del Reino Gato que vive en el pueblo hámster · permanente",
        fr: "🍼 Bol de mendiant !\n· Perds un Match aléatoire ou un match amical noté : 💰 +\(loss)\n(max \(mx) par jour · aujourd’hui \(today)/\(mx) · pas en cas d’abandon)\n· Un chat errant chassé du Royaume des chats, réfugié au village des hamsters · permanent",
        ar: "🍼 وعاء الصدقة!\n· إذا خسرت مباراة عشوائية أو مباراة صديق بنقاط: 💰 +\(loss)\n(الحد \(mx) يوميًا · اليوم \(today)/\(mx) · لا يُحتسب الانسحاب)\n· قطة شاردة طُردت من مملكة القطط وتعيش في قرية الهامستر · دائم",
        de: "🍼 Bettelschale!\n· Verlierst du ein Zufallsmatch oder ein gewertetes Freundesduell: 💰 +\(loss)\n(max. \(mx) pro Tag · heute \(today)/\(mx) · nicht bei Aufgabe)\n· Eine aus dem Katzenreich verjagte Streunerin, jetzt im Hamsterdorf · dauerhaft",
        pt: "🍼 Tigela de esmola!\n· Perdeu uma Partida aleatória ou amistosa valendo pontos: 💰 +\(loss)\n(máx. \(mx) por dia · hoje \(today)/\(mx) · desistência não conta)\n· Um gato de rua expulso do Reino dos Gatos, agora na vila dos hamsters · permanente",
        ru: "🍼 Миска для подаяний!\n· Проиграл случайный матч или рейтинговый бой с другом: 💰 +\(loss)\n(макс. \(mx) в день · сегодня \(today)/\(mx) · не за сдачу)\n· Бродячий кот, изгнанный из Кошачьего королевства, живёт в деревне хомяков · навсегда",
        ja: "🍼 おめぐみのおわん！\n· ランダムマッチ・点数ありの友だち対戦で負けると 💰 +\(loss)\n（1日最大 \(mx) · 今日 \(today)/\(mx) · 棄権はのぞく）\n· ネコ王国を追い出されてハムスター村に来たのらネコ · 永久",
        th: "🍼 ชามขอทาน!\n· แพ้แมตช์สุ่มหรือแข่งกับเพื่อนแบบนับแต้ม 💰 +\(loss)\n(สูงสุด \(mx) ต่อวัน · วันนี้ \(today)/\(mx) · ยอมแพ้ไม่นับ)\n· แมวจรที่ถูกไล่ออกจากอาณาจักรแมว มาอยู่หมู่บ้านแฮมสเตอร์ · ถาวร",
        vi: "🍼 Bát xin ăn!\n· Thua Trận ngẫu nhiên hoặc trận bạn bè tính điểm: 💰 +\(loss)\n(tối đa \(mx) mỗi ngày · hôm nay \(today)/\(mx) · bỏ cuộc không tính)\n· Chú mèo hoang bị đuổi khỏi Vương quốc Mèo, nay sống ở làng hamster · vĩnh viễn",
        id: "🍼 Mangkuk minta-minta!\n· Kalah di Laga acak atau laga teman berpoin: 💰 +\(loss)\n(maks \(mx) sehari · hari ini \(today)/\(mx) · tidak untuk menyerah)\n· Kucing jalanan yang diusir dari Kerajaan Kucing, kini tinggal di desa hamster · permanen",
        tw: "🍼 討飯碗！\n· 隨機配對或計分好友對戰輸了 💰 +\(loss)\n（每天最多 \(mx) · 今天 \(today)/\(mx) · 認輸的局不算）\n· 被趕出貓王國、來到倉鼠村的流浪貓 · 永久"
    ) }

    static func ninjaDesc(_ sec: Int, _ mx: Int, _ today: Int, _ reveal: Int) -> String { tr(
        "🥷 번개 손 · 연막!\n· 내 차례에 \(sec)초 안에 두면 💰 +1 (하루 최대 \(mx) · 오늘 \(today)/\(mx) · AI 대전 빼고)\n· 🌫️ 상대 화면에 내 남은 시간이 연막으로 가려져요 (마지막 \(reveal)초는 보여요) · 영구",
        "🥷 Lightning paws · smoke bomb!\n· Move within \(sec)s on your turn: 💰 +1 (max \(mx) a day · today \(today)/\(mx) · not vs AI)\n· 🌫️ Your time left is hidden behind smoke on the rival's screen (shown in the last \(reveal)s) · permanent",
        zh: "🥷 闪电手 · 烟雾弹！\n· 轮到我时 \(sec) 秒内落子 💰 +1（每天最多 \(mx) · 今天 \(today)/\(mx) · AI 对战除外）\n· 🌫️ 对手画面上我的剩余时间被烟雾挡住（最后 \(reveal) 秒会显示）· 永久",
        hi: "🥷 बिजली हाथ · धुआँ बम!\n· अपनी बारी में \(sec) सेकंड के अंदर चलें तो 💰 +1 (दिन में अधिकतम \(mx) · आज \(today)/\(mx) · AI के ख़िलाफ़ नहीं)\n· 🌫️ विरोधी की स्क्रीन पर आपका बचा समय धुएँ में छिपा रहता है (आख़िरी \(reveal) सेकंड दिखते हैं) · स्थायी",
        es: "🥷 ¡Zarpa relámpago · bomba de humo!\n· Mueve en menos de \(sec) s en tu turno: 💰 +1 (máx. \(mx) al día · hoy \(today)/\(mx) · no contra la IA)\n· 🌫️ Tu tiempo restante queda oculto tras humo en la pantalla del rival (se ve en los últimos \(reveal) s) · permanente",
        fr: "🥷 Patte éclair · bombe fumigène !\n· Joue en moins de \(sec) s à ton tour : 💰 +1 (max \(mx) par jour · aujourd’hui \(today)/\(mx) · pas contre l’IA)\n· 🌫️ Ton temps restant est caché par la fumée chez le rival (visible les \(reveal) dernières s) · permanent",
        ar: "🥷 مخلب البرق · قنبلة دخان!\n· العب خلال \(sec) ث في دورك: 💰 +1 (الحد \(mx) يوميًا · اليوم \(today)/\(mx) · ليس ضد الذكاء الاصطناعي)\n· 🌫️ وقتك المتبقي مخفي خلف الدخان على شاشة الخصم (يظهر في آخر \(reveal) ث) · دائم",
        de: "🥷 Blitzpfote · Rauchbombe!\n· Ziehe in deinem Zug innerhalb von \(sec) s: 💰 +1 (max. \(mx) pro Tag · heute \(today)/\(mx) · nicht gegen KI)\n· 🌫️ Deine Restzeit ist beim Gegner hinter Rauch versteckt (die letzten \(reveal) s sichtbar) · dauerhaft",
        pt: "🥷 Pata relâmpago · bomba de fumaça!\n· Jogue em até \(sec) s no seu turno: 💰 +1 (máx. \(mx) por dia · hoje \(today)/\(mx) · não contra IA)\n· 🌫️ Seu tempo restante fica escondido na fumaça na tela do rival (aparece nos últimos \(reveal) s) · permanente",
        ru: "🥷 Молниеносная лапа · дымовая шашка!\n· Ходи в свой ход за \(sec) с: 💰 +1 (макс. \(mx) в день · сегодня \(today)/\(mx) · не против ИИ)\n· 🌫️ У соперника твоё оставшееся время скрыто дымом (видно последние \(reveal) с) · навсегда",
        ja: "🥷 いなずまの手 · けむり玉！\n· 自分の番に\(sec)秒以内に置くと 💰 +1（1日最大 \(mx) · 今日 \(today)/\(mx) · AI対戦はのぞく）\n· 🌫️ 相手の画面では自分の残り時間がけむりでかくれるよ（最後の\(reveal)秒は見える）· 永久",
        th: "🥷 มือสายฟ้า · ระเบิดควัน!\n· เดินภายใน \(sec) วินาทีในตาของคุณ 💰 +1 (สูงสุด \(mx) ต่อวัน · วันนี้ \(today)/\(mx) · ยกเว้นแข่งกับ AI)\n· 🌫️ เวลาที่เหลือของคุณถูกควันบังบนจอคู่แข่ง (เห็นใน \(reveal) วินาทีสุดท้าย) · ถาวร",
        vi: "🥷 Tay chớp · bom khói!\n· Đi trong \(sec) giây ở lượt của bạn: 💰 +1 (tối đa \(mx) mỗi ngày · hôm nay \(today)/\(mx) · trừ đấu AI)\n· 🌫️ Thời gian còn lại của bạn bị khói che trên màn hình đối thủ (hiện ra ở \(reveal) giây cuối) · vĩnh viễn",
        id: "🥷 Cakar kilat · bom asap!\n· Jalan dalam \(sec) dtk di giliranmu: 💰 +1 (maks \(mx) sehari · hari ini \(today)/\(mx) · bukan lawan AI)\n· 🌫️ Sisa waktumu tertutup asap di layar lawan (terlihat di \(reveal) dtk terakhir) · permanen",
        tw: "🥷 閃電手 · 煙霧彈！\n· 輪到我時 \(sec) 秒內落子 💰 +1（每天最多 \(mx) · 今天 \(today)/\(mx) · AI 對戰除外）\n· 🌫️ 對手畫面上我的剩餘時間被煙霧擋住（最後 \(reveal) 秒會顯示）· 永久"
    ) }

    /// [loot]: 지금 훔쳐 둔 효과 이름들 (없으면 빈 문자열)
    static func spyDesc(_ loot: String) -> String {
        let base = tr(
            "🕶️ 능력 훔치기!\n· 랜덤 매칭을 이기면 진 상대의 캐릭터 효과를 훔쳐요 (최대 2개)\n· 훔친 효과는 다음 한 판(랜덤 매칭·점수 걸린 친구 대전)에 같이 써요\n· 상대는 잃는 것 없어요 · 영구",
            "🕶️ Ability heist!\n· Win a Random Match to steal the loser's character effects (up to 2)\n· Use them in your next game (Random or scored friend match)\n· The rival loses nothing · permanent",
            zh: "🕶️ 偷取能力！\n· 赢得随机匹配就偷走对手的角色效果（最多 2 个）\n· 偷来的效果在下一局（随机匹配·计分好友对战）一起使用\n· 对手不会损失任何东西 · 永久",
            hi: "🕶️ शक्ति की चोरी!\n· रैंडम मैच जीतें तो हारे हुए विरोधी के किरदार प्रभाव चुराएँ (अधिकतम 2)\n· अगले एक गेम (रैंडम या अंकों वाला दोस्त मुकाबला) में साथ इस्तेमाल करें\n· विरोधी कुछ नहीं खोता · स्थायी",
            es: "🕶️ ¡Robo de habilidades!\n· Gana una Partida aleatoria y roba los efectos del personaje del rival (hasta 2)\n· Úsalos en tu siguiente partida (aleatoria o con amigos con puntos)\n· El rival no pierde nada · permanente",
            fr: "🕶️ Vol de pouvoirs !\n· Gagne un Match aléatoire pour voler les effets du perso adverse (jusqu’à 2)\n· Utilise-les à ta prochaine partie (aléatoire ou entre amis classée)\n· Le rival ne perd rien · permanent",
            ar: "🕶️ سرقة القدرات!\n· اربح مباراة عشوائية واسرق تأثيرات شخصية الخصم (حتى 2)\n· استخدمها في مباراتك التالية (عشوائية أو مع صديق بنقاط)\n· الخصم لا يخسر شيئًا · دائم",
            de: "🕶️ Fähigkeitenraub!\n· Gewinne ein Zufallsmatch und stiehl die Charaktereffekte des Verlierers (bis zu 2)\n· Nutze sie im nächsten Spiel (Zufalls- oder gewertetes Freundesduell)\n· Der Gegner verliert nichts · dauerhaft",
            pt: "🕶️ Roubo de habilidades!\n· Vença uma Partida aleatória e roube os efeitos do personagem do rival (até 2)\n· Use-os na próxima partida (aleatória ou com amigo valendo pontos)\n· O rival não perde nada · permanente",
            ru: "🕶️ Кража способностей!\n· Победи в случайном матче и укради эффекты персонажа соперника (до 2)\n· Используй их в следующей игре (случайный матч или рейтинговый бой с другом)\n· Соперник ничего не теряет · навсегда",
            ja: "🕶️ のうりょくぬすみ！\n· ランダムマッチに勝つと負けた相手のキャラ効果をぬすむよ（最大2つ）\n· ぬすんだ効果は次の1回（ランダムマッチ・点数ありの友だち対戦）でいっしょに使えるよ\n· 相手は何もなくならないよ · 永久",
            th: "🕶️ ขโมยความสามารถ!\n· ชนะแมตช์สุ่มแล้วขโมยเอฟเฟกต์ตัวละครของคู่แข่ง (สูงสุด 2)\n· ใช้ร่วมกันในเกมถัดไป 1 เกม (แมตช์สุ่มหรือแข่งกับเพื่อนแบบนับแต้ม)\n· คู่แข่งไม่เสียอะไร · ถาวร",
            vi: "🕶️ Trộm năng lực!\n· Thắng Trận ngẫu nhiên để trộm hiệu ứng nhân vật của đối thủ (tối đa 2)\n· Dùng chung ở trận kế tiếp (ngẫu nhiên hoặc với bạn bè tính điểm)\n· Đối thủ không mất gì · vĩnh viễn",
            id: "🕶️ Curi kemampuan!\n· Menang Laga acak untuk mencuri efek karakter lawan (maks 2)\n· Pakai bersama di laga berikutnya (acak atau dengan teman berpoin)\n· Lawan tidak kehilangan apa pun · permanen",
            tw: "🕶️ 偷取能力！\n· 贏得隨機配對就偷走對手的角色效果（最多 2 個）\n· 偷來的效果在下一局（隨機配對·計分好友對戰）一起使用\n· 對手不會損失任何東西 · 永久"
        )
        return loot.isEmpty ? base : base + "\n" + spyHolding(loot)
    }

    /// 지금 훔쳐 둔 효과
    static func spyHolding(_ loot: String) -> String { tr(
        "🗝️ 훔쳐 둔 효과: \(loot) (다음 판에 같이 써요)", "🗝️ Stolen effect: \(loot) (used next game)",
        zh: "🗝️ 偷来的效果：\(loot)（下一局一起使用）", hi: "🗝️ चुराया प्रभाव: \(loot) (अगले गेम में)", es: "🗝️ Efecto robado: \(loot) (en la próxima partida)",
        fr: "🗝️ Effet volé : \(loot) (à la prochaine partie)", ar: "🗝️ التأثير المسروق: \(loot) (في المباراة التالية)", de: "🗝️ Gestohlener Effekt: \(loot) (im nächsten Spiel)",
        pt: "🗝️ Efeito roubado: \(loot) (na próxima partida)", ru: "🗝️ Украденный эффект: \(loot) (в следующей игре)", ja: "🗝️ ぬすんだ効果：\(loot)（次の対戦で使うよ）",
        th: "🗝️ เอฟเฟกต์ที่ขโมยไว้: \(loot) (ใช้ในเกมถัดไป)", vi: "🗝️ Hiệu ứng đã trộm: \(loot) (dùng ở trận sau)", id: "🗝️ Efek curian: \(loot) (dipakai di laga berikutnya)",
        tw: "🗝️ 偷來的效果：\(loot)（下一局一起使用）"
    ) }

    /// 결과 화면: 이번 승리로 훔친 효과
    static func spyStole(_ loot: String) -> String { tr(
        "🕶️ 능력 훔치기 성공! \(loot) → 다음 판에 같이 써요", "🕶️ Heist complete! \(loot) → yours next game",
        zh: "🕶️ 偷取成功！\(loot) → 下一局一起使用", hi: "🕶️ चोरी सफल! \(loot) → अगले गेम में आपका", es: "🕶️ ¡Robo completado! \(loot) → tuyo en la próxima partida",
        fr: "🕶️ Vol réussi ! \(loot) → à toi à la prochaine partie", ar: "🕶️ نجحت السرقة! \(loot) ← لك في المباراة التالية", de: "🕶️ Raub geglückt! \(loot) → im nächsten Spiel deins",
        pt: "🕶️ Roubo concluído! \(loot) → seu na próxima partida", ru: "🕶️ Кража удалась! \(loot) → твоё в следующей игре", ja: "🕶️ ぬすみ成功！\(loot) → 次の対戦でいっしょに使えるよ",
        th: "🕶️ ขโมยสำเร็จ! \(loot) → ใช้ได้ในเกมถัดไป", vi: "🕶️ Trộm thành công! \(loot) → của bạn ở trận sau", id: "🕶️ Pencurian sukses! \(loot) → milikmu di laga berikutnya",
        tw: "🕶️ 偷取成功！\(loot) → 下一局一起使用"
    ) }

    /// 결과 화면: 진 판에 받은 동냥
    static func strayGot(_ n: Int) -> String { tr(
        "🍼 길냥이 동냥 💰 +\(n) · 다음엔 이길 거야!", "🍼 Stray cat's bowl 💰 +\(n) · next time you'll win!",
        zh: "🍼 流浪猫讨到了 💰 +\(n) · 下次一定赢！", hi: "🍼 आवारा बिल्ली का कटोरा 💰 +\(n) · अगली बार जीतोगे!", es: "🍼 Cuenco de la gata callejera 💰 +\(n) · ¡la próxima ganas!",
        fr: "🍼 Bol du chat errant 💰 +\(n) · la prochaine fois, tu gagnes !", ar: "🍼 وعاء القطة الشاردة 💰 +\(n) · ستفوز في المرة القادمة!", de: "🍼 Bettelschale der Streunerin 💰 +\(n) · nächstes Mal gewinnst du!",
        pt: "🍼 Tigela do gato de rua 💰 +\(n) · na próxima você vence!", ru: "🍼 Миска бродячего кота 💰 +\(n) · в следующий раз победишь!", ja: "🍼 のらネコのおめぐみ 💰 +\(n) · 次は勝てるよ！",
        th: "🍼 ชามแมวจร 💰 +\(n) · คราวหน้าชนะแน่!", vi: "🍼 Bát của mèo hoang 💰 +\(n) · lần sau sẽ thắng!", id: "🍼 Mangkuk kucing jalanan 💰 +\(n) · lain kali menang!",
        tw: "🍼 流浪貓討到了 💰 +\(n) · 下次一定贏！"
    ) }

    static var markStray: String { tr(
        "🐾 공격하면 맞은 방울에 길냥이 발도장 콩! (모습만)", "🐾 Hit bubbles get a stray cat's paw print! (look only)",
        zh: "🐾 被攻击的泡泡留下流浪猫爪印！（仅外观）", hi: "🐾 मारे गए बुलबुलों पर आवारा बिल्ली के पंजे की छाप! (सिर्फ़ रूप)", es: "🐾 ¡Las burbujas golpeadas reciben una huella de gata callejera! (solo aspecto)",
        fr: "🐾 Les bulles touchées reçoivent une empreinte de chat errant ! (apparence)", ar: "🐾 أثر مخلب قطة شاردة على الفقاعات المصابة! (مظهر فقط)", de: "🐾 Getroffene Blasen bekommen einen Pfotenabdruck der Streunerin! (nur Optik)",
        pt: "🐾 As bolhas atingidas ganham uma pegada de gato de rua! (só visual)", ru: "🐾 На задетых пузырях — лапка бродячего кота! (только вид)", ja: "🐾 攻撃した泡にのらネコの足あとがポン！（見た目だけ）",
        th: "🐾 ฟองที่โดนโจมตีมีรอยเท้าแมวจร! (แค่หน้าตา)", vi: "🐾 Bong bóng bị đánh có dấu chân mèo hoang! (chỉ ngoại hình)", id: "🐾 Gelembung yang kena dapat cap kaki kucing jalanan! (hanya tampilan)",
        tw: "🐾 被攻擊的泡泡留下流浪貓爪印！（僅外觀）"
    ) }

    static var markNinja: String { tr(
        "🥷 공격하면 맞은 방울에 수리검이 휙 날아와 콱! (모습만)", "🥷 A shuriken whirls in and sticks into hit bubbles! (look only)",
        zh: "🥷 手里剑旋转飞来，扎进被攻击的泡泡！（仅外观）", hi: "🥷 शुरिकेन घूमता हुआ आकर मारे गए बुलबुलों में धँस जाता है! (सिर्फ़ रूप)", es: "🥷 ¡Un shuriken llega girando y se clava en las burbujas golpeadas! (solo aspecto)",
        fr: "🥷 Un shuriken arrive en tournoyant et se plante dans les bulles touchées ! (apparence)", ar: "🥷 نجمة نينجا تدور وتنغرس في الفقاعات المصابة! (مظهر فقط)", de: "🥷 Ein Shuriken wirbelt heran und steckt in getroffenen Blasen! (nur Optik)",
        pt: "🥷 Uma shuriken chega girando e crava nas bolhas atingidas! (só visual)", ru: "🥷 Сюрикен влетает, вращаясь, и вонзается в задетые пузыри! (только вид)", ja: "🥷 攻撃した泡にしゅりけんがクルクル飛んできてグサッ！（見た目だけ）",
        th: "🥷 ดาวกระจายหมุนติ้วมาปักฟองที่โดนโจมตี! (แค่หน้าตา)", vi: "🥷 Phi tiêu xoay tít bay tới cắm vào bong bóng bị đánh! (chỉ ngoại hình)", id: "🥷 Shuriken berputar datang dan menancap di gelembung yang kena! (hanya tampilan)",
        tw: "🥷 手裡劍旋轉飛來，扎進被攻擊的泡泡！（僅外觀）"
    ) }

    static var markSpy: String { tr(
        "🕶️ 공격하면 맞은 방울에 몰래 발톱 자국 슥 (모습만)", "🕶️ Hit bubbles get a sneaky claw mark (look only)",
        zh: "🕶️ 被攻击的泡泡留下偷偷的爪痕（仅外观）", hi: "🕶️ मारे गए बुलबुलों पर चुपके से पंजे का निशान (सिर्फ़ रूप)", es: "🕶️ Las burbujas golpeadas reciben un arañazo sigiloso (solo aspecto)",
        fr: "🕶️ Les bulles touchées reçoivent un coup de griffe discret (apparence)", ar: "🕶️ خدش خفي على الفقاعات المصابة (مظهر فقط)", de: "🕶️ Getroffene Blasen bekommen heimlich Kratzspuren (nur Optik)",
        pt: "🕶️ As bolhas atingidas ganham um arranhão sorrateiro (só visual)", ru: "🕶️ На задетых пузырях — тайные следы когтей (только вид)", ja: "🕶️ 攻撃した泡にこっそりツメあとシュッ（見た目だけ）",
        th: "🕶️ ฟองที่โดนโจมตีมีรอยข่วนแอบ ๆ (แค่หน้าตา)", vi: "🕶️ Bong bóng bị đánh có vết cào lén lút (chỉ ngoại hình)", id: "🕶️ Gelembung yang kena dapat cakaran diam-diam (hanya tampilan)",
        tw: "🕶️ 被攻擊的泡泡留下偷偷的爪痕（僅外觀）"
    ) }
}
