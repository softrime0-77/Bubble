import BubbleCore

/// 🧭 로비 메뉴 문구 (안드로이드 ui/Screens.kt LobbyScreen과 같은 문구)
enum LobbyText {
    /// 상점
    static var shop: String { tr("상점", "Shop", zh: "商店", hi: "दुकान", es: "Tienda", fr: "Boutique", ar: "المتجر", de: "Shop", pt: "Loja", ru: "Магазин", ja: "ショップ", th: "ร้านค้า", vi: "Cửa hàng", id: "Toko", tw: "商店") }
    /// 랭킹
    static var ranking: String { tr("랭킹", "Ranking", zh: "排行榜", hi: "रैंकिंग", es: "Ranking", fr: "Classement", ar: "الترتيب", de: "Rangliste", pt: "Ranking", ru: "Рейтинг", ja: "ランキング", th: "อันดับ", vi: "Xếp hạng", id: "Peringkat", tw: "排行榜") }
    /// 친구
    static var friends: String { tr("친구", "Friends", zh: "好友", hi: "दोस्त", es: "Amigos", fr: "Amis", ar: "الأصدقاء", de: "Freunde", pt: "Amigos", ru: "Друзья", ja: "友だち", th: "เพื่อน", vi: "Bạn bè", id: "Teman", tw: "好友") }
    /// 출석
    static var checkin: String { tr("출석", "Check-in", zh: "签到", hi: "हाज़िरी", es: "Asistencia", fr: "Présence", ar: "الحضور", de: "Check-in", pt: "Presença", ru: "Отметка", ja: "出席", th: "เช็กอิน", vi: "Điểm danh", id: "Absen", tw: "簽到") }
    /// 선물
    static var gift: String { tr("선물", "Gift", zh: "礼包", hi: "उपहार", es: "Regalo", fr: "Cadeau", ar: "هدية", de: "Geschenk", pt: "Presente", ru: "Подарок", ja: "プレゼント", th: "ของขวัญ", vi: "Quà", id: "Hadiah", tw: "禮包") }
    /// 설정
    static var settings: String { tr("설정", "Settings", zh: "设置", hi: "सेटिंग्स", es: "Ajustes", fr: "Réglages", ar: "الإعدادات", de: "Einstellungen", pt: "Ajustes", ru: "Настройки", ja: "設定", th: "ตั้งค่า", vi: "Cài đặt", id: "Pengaturan", tw: "設定") }
    /// 출석 팝업 제목
    static var dailyTitle: String { tr("✅ 출석 체크 · 🎯 미션", "🗓️ Check-in · 🎯 Missions", zh: "🗓️ 签到 · 🎯 任务", hi: "🗓️ हाज़िरी · 🎯 मिशन", es: "🗓️ Asistencia · 🎯 Misiones", fr: "🗓️ Présence · 🎯 Missions", ar: "🗓️ الحضور · 🎯 المهام", de: "🗓️ Check-in · 🎯 Missionen", pt: "🗓️ Presença · 🎯 Missões", ru: "🗓️ Отметка · 🎯 Миссии", ja: "🗓️ 出席 · 🎯 ミッション", th: "🗓️ เช็กอิน · 🎯 ภารกิจ", vi: "🗓️ Điểm danh · 🎯 Nhiệm vụ", id: "🗓️ Absen · 🎯 Misi", tw: "🗓️ 簽到 · 🎯 任務") }
    /// 가운데 캐릭터 아래 🔄 버튼
    static var changeCharacter: String { tr("🔄 캐릭터 바꾸기", "🔄 Change character", zh: "🔄 更换角色", hi: "🔄 किरदार बदलें", es: "🔄 Cambiar personaje", fr: "🔄 Changer de perso", ar: "🔄 تغيير الشخصية", de: "🔄 Figur wechseln", pt: "🔄 Trocar personagem", ru: "🔄 Сменить персонажа", ja: "🔄 キャラを変える", th: "🔄 เปลี่ยนตัวละคร", vi: "🔄 Đổi nhân vật", id: "🔄 Ganti karakter", tw: "🔄 更換角色") }
}
