import BubbleCore
import Foundation
import SwiftUI

/// 화면 언어. 안드로이드 앱과 같은 14개 언어. 처음에는 기기 언어, 로비 메뉴에서 바꾸면 저장.
enum LangCode: String, CaseIterable, Identifiable {
    case ko, en, zh, hi, es, fr, ar, de, pt, ru, ja, th, vi, id, tw

    var id: String { rawValue }

    var label: String {
        switch self {
        case .ko: return "한국어"
        case .en: return "English"
        case .zh: return "中文"
        case .hi: return "हिन्दी"
        case .es: return "Español"
        case .fr: return "Français"
        case .ar: return "العربية"
        case .de: return "Deutsch"
        case .pt: return "Português"
        case .ru: return "Русский"
        case .ja: return "日本語"
        case .th: return "ไทย"
        case .vi: return "Tiếng Việt"
        case .id: return "Bahasa Indonesia"
        case .tw: return "繁體中文"
        }
    }

    /// 로비 왼쪽 위 언어 칩에 쓰는 짧은 이름 (메뉴 목록은 label)
    var chip: String {
        switch self {
        case .vi: return "Việt"
        case .id: return "Indonesia"
        default: return label
        }
    }

    var isRTL: Bool { self == .ar }

    static func detect() -> LangCode {
        let full = Locale.preferredLanguages.first ?? "en"
        let code = String(full.prefix(2))
        if code == "zh" {
            // zh-Hant, zh-TW, zh-HK, zh-MO → 번체
            let hant = ["Hant", "TW", "HK", "MO"].contains { full.contains("-\($0)") }
            return hant ? .tw : .zh
        }
        return LangCode(rawValue: code) ?? .en
    }
}

final class LangStore: ObservableObject {
    static let shared = LangStore()
    private static let key = "lang"

    @Published var code: LangCode {
        didSet { UserDefaults.standard.set(code.rawValue, forKey: Self.key) }
    }

    private init() {
        code = UserDefaults.standard.string(forKey: Self.key).flatMap(LangCode.init(rawValue:)) ?? LangCode.detect()
    }
}

/// 한국어 문장을 키로 현재 언어 번역을 찾음 (Strings.swift 표). 없으면 영어, 그것도 없으면 한국어.
func t(_ ko: String) -> String {
    let code = LangStore.shared.code
    if code == .ko { return ko }
    let row = staticStrings[ko]
    return row?[code.rawValue] ?? (code == .tw ? row?["zh"] : nil) ?? row?["en"] ?? ko
}

/// 값이 들어가는 문장용: 언어별 문장을 직접 넘김. 빠진 언어는 영어.
func tr(
    _ ko: String, _ en: String,
    zh: String? = nil, hi: String? = nil, es: String? = nil, fr: String? = nil, ar: String? = nil,
    de: String? = nil, pt: String? = nil, ru: String? = nil, ja: String? = nil,
    th: String? = nil, vi: String? = nil, id: String? = nil, tw: String? = nil
) -> String {
    switch LangStore.shared.code {
    case .ko: return ko
    case .en: return en
    case .zh: return zh ?? en
    case .hi: return hi ?? en
    case .es: return es ?? en
    case .fr: return fr ?? en
    case .ar: return ar ?? en
    case .de: return de ?? en
    case .pt: return pt ?? en
    case .ru: return ru ?? en
    case .ja: return ja ?? en
    case .th: return th ?? en
    case .vi: return vi ?? en
    case .id: return id ?? en
    case .tw: return tw ?? zh ?? en
    }
}

/// 언어 순서(ko, en, zh, hi, es, fr, ar, de, pt, ru, ja)대로 된 목록에서 고르기
func pick(_ names: [String]) -> String {
    let code = LangStore.shared.code
    let i = LangCode.allCases.firstIndex(of: code) ?? 1
    return names.indices.contains(i) ? names[i] : names[code == .tw ? 2 : 1]
}

func secs(_ n: Int) -> String {
    tr("\(n)초", "\(n)s", zh: "\(n)秒", hi: "\(n)से", es: "\(n) s", fr: "\(n) s", ar: "\(n)ث", de: "\(n) s", pt: "\(n) s", ru: "\(n)с", ja: "\(n)秒", th: "\(n) วิ", vi: "\(n)s", id: "\(n) dtk", tw: "\(n)秒")
}

func pts(_ n: Int) -> String {
    tr("\(n)점", "\(n) pts", zh: "\(n) 分", hi: "\(n) अंक", es: "\(n) pts", fr: "\(n) pts", ar: "\(n) نقطة", de: "\(n) Pkt", pt: "\(n) pts", ru: "\(n) очк.", ja: "\(n)点", th: "\(n) แต้ม", vi: "\(n) điểm", id: "\(n) poin", tw: "\(n) 分")
}

extension Side {
    /// 화면용 이름 (대전 중에는 [SideLook]: 나 = 햄스터, 상대 = 고양이)
    var label: String { SideLook.of(self) == .cat ? t("고양이") : t("햄스터") }
}

extension AiLevel {
    var label: String {
        switch self {
        case .easy: return pick(["쉬움", "Easy", "简单", "आसान", "Fácil", "Facile", "سهل", "Leicht", "Fácil", "Легко", "かんたん", "ง่าย", "Dễ", "Mudah", "簡單"])
        case .normal: return pick(["보통", "Normal", "普通", "सामान्य", "Normal", "Normal", "عادي", "Normal", "Normal", "Нормально", "ふつう", "ปกติ", "Thường", "Normal", "普通"])
        case .hard: return pick(["어려움", "Hard", "困难", "कठिन", "Difícil", "Difficile", "صعب", "Schwer", "Difícil", "Сложно", "むずかしい", "ยาก", "Khó", "Sulit", "困難"])
        }
    }
}

extension Rank {
    var label: String {
        pick([
            ["흙", "Dirt", "泥土", "मिट्टी", "Tierra", "Terre", "تراب", "Erde", "Terra", "Земля", "土", "ดิน", "Đất", "Tanah", "泥土"],
            ["구리", "Copper", "铜", "कॉपर", "Cobre", "Cuivre", "نحاس", "Kupfer", "Cobre", "Медь", "銅", "ทองแดง", "Đồng", "Tembaga", "銅"],
            ["은", "Silver", "银", "सिल्वर", "Plata", "Argent", "فضة", "Silber", "Prata", "Серебро", "銀", "เงิน", "Bạc", "Perak", "銀"],
            ["금", "Gold", "金", "गोल्ड", "Oro", "Or", "ذهب", "Gold", "Ouro", "Золото", "金", "ทอง", "Vàng", "Emas", "金"],
            ["루비", "Ruby", "红宝石", "रूबी", "Rubí", "Rubis", "ياقوت أحمر", "Rubin", "Rubi", "Рубин", "ルビー", "ทับทิม", "Hồng ngọc", "Rubi", "紅寶石"],
            ["사파이어", "Sapphire", "蓝宝石", "नीलम", "Zafiro", "Saphir", "ياقوت أزرق", "Saphir", "Safira", "Сапфир", "サファイア", "ไพลิน", "Lam ngọc", "Safir", "藍寶石"],
            ["다이아", "Diamond", "钻石", "डायमंड", "Diamante", "Diamant", "ماس", "Diamant", "Diamante", "Алмаз", "ダイヤ", "เพชร", "Kim cương", "Berlian", "鑽石"],
            ["핑크다이아", "Pink Diamond", "粉钻", "पिंक डायमंड", "Diamante rosa", "Diamant rose", "ماس وردي", "Pinker Diamant", "Diamante rosa", "Розовый алмаз", "ピンクダイヤ", "เพชรชมพู", "Kim cương hồng", "Berlian Pink", "粉鑽"],
        ][rawValue])
    }
}

extension Tier {
    /// 다이아 · 더블다이아 · 트리플다이아 / 핑크다이아 · 더블핑크다이아 · 트리플핑크다이아 (단계 없는 계급은 이름만)
    var label: String {
        switch (rank, step) {
        case (.diamond, 2): return pick(["더블다이아", "Double Diamond", "双钻", "डबल डायमंड", "Diamante doble", "Double diamant", "ماس مزدوج", "Doppeldiamant", "Diamante duplo", "Двойной алмаз", "ダブルダイヤ", "เพชรคู่", "Kim cương đôi", "Berlian Ganda", "雙鑽"])
        case (.diamond, 3): return pick(["트리플다이아", "Triple Diamond", "三钻", "ट्रिपल डायमंड", "Diamante triple", "Triple diamant", "ماس ثلاثي", "Dreifachdiamant", "Diamante triplo", "Тройной алмаз", "トリプルダイヤ", "เพชรสามดวง", "Kim cương ba", "Berlian Tripel", "三鑽"])
        case (.pinkDiamond, 2): return pick(["더블핑크다이아", "Double Pink Diamond", "双粉钻", "डबल पिंक डायमंड", "Diamante rosa doble", "Double diamant rose", "ماس وردي مزدوج", "Pinker Doppeldiamant", "Diamante rosa duplo", "Двойной розовый алмаз", "ダブルピンクダイヤ", "เพชรชมพูคู่", "Kim cương hồng đôi", "Berlian Pink Ganda", "雙粉鑽"])
        case (.pinkDiamond, 3): return pick(["트리플핑크다이아", "Triple Pink Diamond", "三粉钻", "ट्रिपल पिंक डायमंड", "Diamante rosa triple", "Triple diamant rose", "ماس وردي ثلاثي", "Pinker Dreifachdiamant", "Diamante rosa triplo", "Тройной розовый алмаз", "トリプルピンクダイヤ", "เพชรชมพูสามดวง", "Kim cương hồng ba", "Berlian Pink Tripel", "三粉鑽"])
        default: return rank.label
        }
    }
}

extension Animal {
    var label: String {
        switch self {
        case .sheep: return pick(["중간 시계 햄스터", "Medium Time Hamster", "中时间仓鼠", "मध्यम टाइम हैम्स्टर", "Hámster del tiempo mediano", "Hamster du temps moyen", "هامستر الوقت المتوسط", "Mittlerer Zeithamster", "Hamster do tempo médio", "Средний хомяк времени", "ちゅうくらいのとけいハムスター", "แฮมสเตอร์นาฬิกากลาง", "Hamster đồng hồ vừa", "Hamster Waktu Sedang", "中時間倉鼠"])
        case .dog: return pick(["작은 시계 햄스터", "Small Time Hamster", "小时间仓鼠", "छोटा टाइम हैम्स्टर", "Hámster del tiempo pequeño", "Petit hamster du temps", "هامستر الوقت الصغير", "Kleiner Zeithamster", "Hamster do tempo pequeno", "Маленький хомяк времени", "ちいさなとけいハムスター", "แฮมสเตอร์นาฬิกาเล็ก", "Hamster đồng hồ nhỏ", "Hamster Waktu Kecil", "小時間倉鼠"])
        case .giraffe: return pick(["큰 시계 햄스터", "Big Time Hamster", "大时间仓鼠", "बड़ा टाइम हैम्स्टर", "Hámster del tiempo grande", "Grand hamster du temps", "هامستر الوقت الكبير", "Großer Zeithamster", "Hamster do tempo grande", "Большой хомяк времени", "おおきなとけいハムスター", "แฮมสเตอร์นาฬิกาใหญ่", "Hamster đồng hồ lớn", "Hamster Waktu Besar", "大時間倉鼠"])
        case .hamster: return pick(["햄스터", "Hamster", "仓鼠", "हैम्स्टर", "Hámster", "Hamster", "هامستر", "Hamster", "Hamster", "Хомяк", "ハムスター", "แฮมสเตอร์", "Hamster", "Hamster", "倉鼠"])
        case .pinkCat: return pick(["핑크 햄스터", "Pink Hamster", "粉红仓鼠", "गुलाबी हैम्स्टर", "Hámster rosa", "Hamster rose", "هامستر وردي", "Pinker Hamster", "Hamster rosa", "Розовый хомяк", "ピンクハムスター", "แฮมสเตอร์ชมพู", "Hamster hồng", "Hamster Pink", "粉紅倉鼠"])
        case .blackCat: return pick(["까망 햄스터", "Black Hamster", "小黑仓鼠", "काला हैम्स्टर", "Hámster negro", "Hamster noir", "هامستر أسود", "Schwarzer Hamster", "Hamster preto", "Чёрный хомяк", "くろハムスター", "แฮมสเตอร์ดำ", "Hamster đen", "Hamster Hitam", "小黑倉鼠"])
        case .snowHamster: return pick(["눈송이 햄스터", "Snow Hamster", "雪花仓鼠", "स्नो हैम्स्टर", "Hámster nieve", "Hamster neige", "هامستر الثلج", "Schneehamster", "Hamster neve", "Снежный хомяк", "ゆきハムスター", "แฮมสเตอร์หิมะ", "Hamster tuyết", "Hamster Salju", "雪花倉鼠"])
        case .traitorCat: return pick(["배신냥", "Traitor Cat", "叛逃猫", "बागी बिल्ली", "Gato traidor", "Chat traître", "القط الخائن", "Verräterkatze", "Gato traidor", "Кот-предатель", "うらぎりネコ", "แมวทรยศ", "Mèo phản bội", "Kucing pembelot", "叛逃貓"])
        case .goldHamster: return pick(["황금 햄스터", "Golden Hamster", "黄金仓鼠", "गोल्डन हैम्स्टर", "Hámster dorado", "Hamster doré", "هامستر ذهبي", "Goldhamster", "Hamster dourado", "Золотой хомяк", "きんハムスター", "แฮมสเตอร์ทองคำ", "Hamster vàng", "Hamster Emas", "黃金倉鼠"])
        case .octopus: return pick(["물햄스터", "Water Hamster", "水仓鼠", "पानी हैम्स्टर", "Hámster de agua", "Hamster d’eau", "هامستر الماء", "Wasserhamster", "Hamster d’água", "Водяной хомяк", "みずハムスター", "แฮมสเตอร์น้ำ", "Hamster nước", "Hamster Air", "水倉鼠"])
        case .penguin: return pick(["펭귄", "Penguin", "企鹅", "पेंगुइन", "Pingüino", "Pingouin", "بطريق", "Pinguin", "Pinguim", "Пингвин", "ペンギン", "เพนกวิน", "Chim cánh cụt", "Penguin", "企鵝"])
        case .panda: return pick(["출석 햄스터", "Check-in Hamster", "签到仓鼠", "हाज़िरी हैम्स्टर", "Hámster asistente", "Hamster de présence", "هامستر الحضور", "Check-in-Hamster", "Hamster da presença", "Хомяк-отметка", "しゅっせきハムスター", "แฮมสเตอร์เช็กอิน", "Hamster điểm danh", "Hamster Absen", "簽到倉鼠"])
        case .dragon: return pick(["불꽃 햄스터", "Fire Hamster", "火焰仓鼠", "आग हैम्स्टर", "Hámster de fuego", "Hamster de feu", "هامستر النار", "Feuerhamster", "Hamster de fogo", "Огненный хомяк", "ほのおハムスター", "แฮมสเตอร์ไฟ", "Hamster lửa", "Hamster Api", "火焰倉鼠"])
        case .rabbit: return pick(["연승 햄스터", "Streak Hamster", "连胜仓鼠", "जीत हैम्स्टर", "Hámster racha", "Hamster série", "هامستر الانتصارات", "Siegeshamster", "Hamster da sequência", "Хомяк-серия", "れんしょうハムスター", "แฮมสเตอร์ชนะรวด", "Hamster chuỗi thắng", "Hamster Beruntun", "連勝倉鼠"])
        case .knight: return pick(["기사 햄스터", "Knight Hamster", "骑士仓鼠", "नाइट हैम्स्टर", "Hámster caballero", "Hamster chevalier", "هامستر الفارس", "Ritterhamster", "Hamster cavaleiro", "Хомяк-рыцарь", "きしハムスター", "แฮมสเตอร์อัศวิน", "Hamster hiệp sĩ", "Hamster Ksatria", "騎士倉鼠"])
        case .morph: return pick(["변신 햄스터", "Morph Hamster", "变身仓鼠", "रूप बदलू हैम्स्टर", "Hámster cambiaformas", "Hamster métamorphe", "هامستر المتحوّل", "Verwandlungshamster", "Hamster transformista", "Хомяк-оборотень", "へんしんハムスター", "แฮมสเตอร์แปลงร่าง", "Hamster biến hình", "Hamster Berubah", "變身倉鼠"])
        case .treasure: return pick(["보물 햄스터", "Treasure Hamster", "宝藏仓鼠", "खज़ाना हैम्स्टर", "Hámster del tesoro", "Hamster au trésor", "هامستر الكنز", "Schatzhamster", "Hamster do tesouro", "Хомяк-кладоискатель", "たからハムスター", "แฮมสเตอร์สมบัติ", "Hamster kho báu", "Hamster Harta", "寶藏倉鼠"])
        case .oracle: return pick(["예언 햄스터", "Oracle Hamster", "预言仓鼠", "भविष्यवक्ता हैम्स्टर", "Hámster oráculo", "Hamster oracle", "هامستر العرّاف", "Orakelhamster", "Hamster oráculo", "Хомяк-провидец", "よげんハムスター", "แฮมสเตอร์พยากรณ์", "Hamster tiên tri", "Hamster Peramal", "預言倉鼠"])
        case .santa: return pick(["산타 햄스터", "Santa Hamster", "圣诞老人仓鼠", "सांता हैम्स्टर", "Hámster Santa", "Hamster Père Noël", "هامستر سانتا", "Weihnachtshamster", "Hamster Papai Noel", "Хомяк-Санта", "サンタハムスター", "แฮมสเตอร์ซานต้า", "Hamster ông già Noel", "Hamster Sinterklas", "聖誕老人倉鼠"])
        case .newYear: return pick(["신년 햄스터", "New Year Hamster", "新年仓鼠", "नववर्ष हैम्स्टर", "Hámster de Año Nuevo", "Hamster du Nouvel An", "هامستر رأس السنة", "Neujahrshamster", "Hamster de Ano Novo", "Новогодний хомяк", "おしょうがつハムスター", "แฮมสเตอร์ปีใหม่", "Hamster năm mới", "Hamster Tahun Baru", "新年倉鼠"])
        case .crown: return pick(["왕관 햄스터", "Crown Hamster", "王冠仓鼠", "क्राउन हैम्स्टर", "Hámster corona", "Hamster couronne", "هامستر التاج", "Kronenhamster", "Hamster coroa", "Хомяк в короне", "おうかんハムスター", "แฮมสเตอร์มงกุฎ", "Hamster vương miện", "Hamster mahkota", "王冠倉鼠"])
        case .space: return pick(["우주 햄스터", "Space Hamster", "宇宙仓鼠", "अंतरिक्ष हैम्स्टर", "Hámster espacial", "Hamster de l’espace", "هامستر الفضاء", "Weltraumhamster", "Hamster espacial", "Космический хомяк", "うちゅうハムスター", "แฮมสเตอร์อวกาศ", "Hamster vũ trụ", "Hamster antariksa", "宇宙倉鼠"])
        case .strayCat: return pick(["길냥이", "Stray Cat", "流浪猫", "आवारा बिल्ली", "Gato callejero", "Chat errant", "القط الشارد", "Streunerkatze", "Gato de rua", "Бродячий кот", "のらネコ", "แมวจร", "Mèo hoang", "Kucing jalanan", "流浪貓"])
        case .ninjaCat: return pick(["닌자냥", "Ninja Cat", "忍者猫", "निंजा बिल्ली", "Gato ninja", "Chat ninja", "القط النينجا", "Ninjakatze", "Gato ninja", "Кот-ниндзя", "にんじゃネコ", "แมวนินจา", "Mèo ninja", "Kucing ninja", "忍者貓"])
        case .spyCat: return pick(["스파이냥", "Spy Cat", "间谍猫", "जासूस बिल्ली", "Gato espía", "Chat espion", "القط الجاسوس", "Spionkatze", "Gato espião", "Кот-шпион", "スパイネコ", "แมวสายลับ", "Mèo điệp viên", "Kucing mata-mata", "間諜貓"])
        case .yarnCat: return pick(["털실냥", "Yarn Cat", "毛线猫", "ऊन बिल्ली", "Gata ovillo", "Chat pelote", "قطة الصوف", "Wollkatze", "Gato novelo", "Кошка-клубок", "けいとネコ", "แมวไหมพรม", "Mèo len", "Kucing benang", "毛線貓"])
        case .boxCat: return pick(["상자냥", "Box Cat", "箱子猫", "डिब्बा बिल्ली", "Gata caja", "Chat carton", "قطة الصندوق", "Kistenkatze", "Gato da caixa", "Коробочная кошка", "はこネコ", "แมวกล่อง", "Mèo hộp", "Kucing kardus", "箱子貓"])
        case .nightCat: return pick(["밤냥이", "Night Cat", "夜猫子", "रात की बिल्ली", "Gata nocturna", "Chat de nuit", "قطة الليل", "Nachtkatze", "Gato noturno", "Ночная кошка", "よるネコ", "แมวราตรี", "Mèo đêm", "Kucing malam", "夜貓子"])
        case .nineCat: return pick(["아홉목숨냥", "Nine-Lives Cat", "九命猫", "नौ जानों वाली बिल्ली", "Gata de nueve vidas", "Chat aux neuf vies", "قطة الأرواح التسع", "Neun-Leben-Katze", "Gato de nove vidas", "Кошка девяти жизней", "ここのついのちネコ", "แมวเก้าชีวิต", "Mèo chín mạng", "Kucing sembilan nyawa", "九命貓"])
        case .pirate: return pick(["해적 햄스터", "Pirate Hamster", "海盗仓鼠", "समुद्री डाकू हैम्स्टर", "Hámster pirata", "Hamster pirate", "هامستر القرصان", "Piratenhamster", "Hamster pirata", "Хомяк-пират", "かいぞくハムスター", "แฮมสเตอร์โจรสลัด", "Hamster cướp biển", "Hamster bajak laut", "海盜倉鼠"])
        case .twin: return pick(["쌍둥이 햄스터", "Twin Hamsters", "双胞胎仓鼠", "जुड़वाँ हैम्स्टर", "Hámsteres gemelos", "Hamsters jumeaux", "الهامستر التوأم", "Zwillingshamster", "Hamsters gêmeos", "Хомяки-близнецы", "ふたごハムスター", "แฮมสเตอร์ฝาแฝด", "Hamster sinh đôi", "Hamster Kembar", "雙胞胎倉鼠"])
        case .unicorn: return pick(["유니콘 햄스터", "Unicorn Hamster", "独角兽仓鼠", "यूनिकॉर्न हैम्स्टर", "Hámster unicornio", "Hamster licorne", "هامستر وحيد القرن", "Einhorn-Hamster", "Hamster unicórnio", "Хомяк-единорог", "ユニコーンハムスター", "แฮมสเตอร์ยูนิคอร์น", "Hamster kỳ lân", "Hamster Unicorn", "獨角獸倉鼠"])
        case .luckyCat: return pick(["복햄이", "Lucky Hamster", "招财仓鼠", "लकी हैम्स्टर", "Hámster de la suerte", "Hamster porte-bonheur", "هامستر الحظ", "Glückshamster", "Hamster da sorte", "Хомяк удачи", "まねきハムスター", "แฮมสเตอร์นำโชค", "Hamster may mắn", "Hamster Hoki", "招財倉鼠"])
        }
    }
}

func setName(_ i: Int) -> String {
    tr("\(i + 1)번 세트", "Set \(i + 1)", zh: "第 \(i + 1) 组", hi: "सेट \(i + 1)", es: "Grupo \(i + 1)", fr: "Groupe \(i + 1)",
       ar: "المجموعة \(i + 1)", de: "Gruppe \(i + 1)", pt: "Grupo \(i + 1)", ru: "Группа \(i + 1)", ja: "\(i + 1)番セット", th: "ชุดที่ \(i + 1)", vi: "Bộ \(i + 1)", id: "Set \(i + 1)", tw: "第 \(i + 1) 組")
}

/// 한 수 설명 문장 (안드로이드 MoveText와 같은 문구)
enum MoveText {
    static func describe(_ i: MoveInfo) -> String {
        let who = i.side.label
        switch i.move {
        case let .add(from, toOpponent, to):
            let a = setName(from), b = setName(to), p = i.power
            let head = toOpponent
                ? tr("\(who): \(a)(\(p))로 상대 \(b) 공격", "\(who): \(a) (\(p)) attacks their \(b)",
                     zh: "\(who)：\(a)（\(p)）攻击对手的\(b)", hi: "\(who): \(a) (\(p)) ने विरोधी के \(b) पर हमला किया",
                     es: "\(who): \(a) (\(p)) ataca su \(b)", fr: "\(who) : \(a) (\(p)) attaque son \(b)",
                     ar: "\(who): \(a) (\(p)) يهاجم \(b) للخصم", de: "\(who): \(a) (\(p)) greift gegnerische \(b) an",
                     pt: "\(who): \(a) (\(p)) ataca o \(b) rival", ru: "\(who): \(a) (\(p)) атакует \(b) соперника",
                     ja: "\(who)：\(a)（\(p)）で相手の\(b)を攻撃", th: "\(who): \(a) (\(p)) โจมตี \(b) ของคู่แข่ง", vi: "\(who): \(a) (\(p)) tấn công \(b) của đối thủ", id: "\(who): \(a) (\(p)) menyerang \(b) lawan", tw: "\(who)：\(a)（\(p)）攻擊對手的\(b)")
                : tr("\(who): \(a)(\(p))로 내 \(b) 강화", "\(who): \(a) (\(p)) boosts own \(b)",
                     zh: "\(who)：\(a)（\(p)）强化自己的\(b)", hi: "\(who): \(a) (\(p)) ने अपने \(b) को बूस्ट किया",
                     es: "\(who): \(a) (\(p)) refuerza su propio \(b)", fr: "\(who) : \(a) (\(p)) renforce son propre \(b)",
                     ar: "\(who): \(a) (\(p)) يقوّي \(b) الخاص به", de: "\(who): \(a) (\(p)) stärkt eigene \(b)",
                     pt: "\(who): \(a) (\(p)) reforça o próprio \(b)", ru: "\(who): \(a) (\(p)) усиливает свою \(b)",
                     ja: "\(who)：\(a)（\(p)）で自分の\(b)を強化", th: "\(who): \(a) (\(p)) เสริม \(b) ของตัวเอง", vi: "\(who): \(a) (\(p)) tăng cường \(b) của mình", id: "\(who): \(a) (\(p)) memperkuat \(b) sendiri", tw: "\(who)：\(a)（\(p)）強化自己的\(b)")
            let tail = i.blocked
                ? tr(" → 🫧 뽁뽁이가 막았어요!", " → 🫧 Bubble Wrap blocked it!", zh: " → 🫧 泡泡膜挡住了！", hi: " → 🫧 बबल रैप ने रोक लिया!",
                     es: " → 🫧 ¡El plástico de burbujas lo bloqueó!", fr: " → 🫧 Le papier bulle l’a bloqué !", ar: " → 🫧 صدّه غلاف الفقاعات!",
                     de: " → 🫧 Das Luftpolster hat es geblockt!", pt: " → 🫧 O plástico bolha bloqueou!", ru: " → 🫧 Пупырка защитила!",
                     ja: " → 🫧 プチプチが防いだ！", th: " → 🫧 บับเบิ้ลกันกระแทกกันไว้!", vi: " → 🫧 Xốp nổ đã chặn!", id: " → 🫧 Plastik Gelembung menahannya!", tw: " → 🫧 泡泡膜擋住了！")
                : i.boom
                ? tr(" → 💥 펑!", " → 💥 POP!", zh: " → 💥 啪！", hi: " → 💥 फट!", es: " → 💥 ¡PUM!", fr: " → 💥 POP !",
                     ar: " → 💥 بوب!", de: " → 💥 PLOPP!", pt: " → 💥 POP!", ru: " → 💥 ХЛОП!", ja: " → 💥 パン！", th: " → 💥 ป๊อป!", vi: " → 💥 BỤP!", id: " → 💥 POP!", tw: " → 💥 啪！")
                : tr(" → \(i.sum)마리", " → \(i.sum)", zh: " → \(i.sum) 只", hi: " → \(i.sum)", es: " → \(i.sum)", fr: " → \(i.sum)", ar: " → \(i.sum)", de: " → \(i.sum)", pt: " → \(i.sum)", ru: " → \(i.sum)", ja: " → \(i.sum)匹", th: " → \(i.sum)", vi: " → \(i.sum)", id: " → \(i.sum)", tw: " → \(i.sum) 隻")
            return head + tail
        case let .split(from):
            let a = setName(from), h = i.power / 2, l = i.splitsLeft
            return tr("\(who): \(a) 분할 → \(h)마리, \(h)마리 ✂️ (분할 -1, 남은 \(l)회)", "\(who): split \(a) → \(h), \(h) ✂️ (split -1, \(l) left)",
                      zh: "\(who)：分裂\(a) → \(h) 只、\(h) 只 ✂️（分裂 -1，剩 \(l) 次）", hi: "\(who): \(a) को बाँटा → \(h), \(h) ✂️ (स्प्लिट -1, \(l) बाकी)",
                      es: "\(who): divide \(a) → \(h), \(h) ✂️ (división -1, quedan \(l))", fr: "\(who) : divise \(a) → \(h), \(h) ✂️ (division -1, \(l) restantes)",
                      ar: "\(who): قسّم \(a) ← \(h)، \(h) ✂️ (تقسيم -1، متبقٍ \(l))", de: "\(who): teilt \(a) → \(h), \(h) ✂️ (Teilung -1, noch \(l))",
                      pt: "\(who): divide \(a) → \(h), \(h) ✂️ (divisão -1, restam \(l))", ru: "\(who): делит \(a) → \(h), \(h) ✂️ (деление -1, осталось \(l))",
                      ja: "\(who)：\(a)を分割 → \(h)匹、\(h)匹 ✂️（分割 -1、残り\(l)回）", th: "\(who): แยก \(a) → \(h), \(h) ✂️ (แยก -1, เหลือ \(l))", vi: "\(who): chia \(a) → \(h), \(h) ✂️ (chia -1, còn \(l))", id: "\(who): belah \(a) → \(h), \(h) ✂️ (belah -1, sisa \(l))", tw: "\(who)：分裂\(a) → \(h) 隻、\(h) 隻 ✂️（分裂 -1，剩 \(l) 次）")
        case let .revive(index):
            let a = setName(index)
            return tr("\(who): 💖 부활물약으로 \(a) 부활!", "\(who): 💖 revived \(a) with a potion!",
                      zh: "\(who)：💖 用复活药水复活了\(a)！", hi: "\(who): 💖 पोशन से \(a) वापस आया!",
                      es: "\(who): 💖 ¡revivió \(a) con una poción!", fr: "\(who) : 💖 a ranimé \(a) avec une potion !",
                      ar: "\(who): 💖 أحيا \(a) بجرعة!", de: "\(who): 💖 hat \(a) mit einem Trank wiederbelebt!",
                      pt: "\(who): 💖 reviveu \(a) com uma poção!", ru: "\(who): 💖 оживил(а) \(a) зельем!",
                      ja: "\(who)：💖 復活薬で\(a)が復活！", th: "\(who): 💖 ชุบชีวิต \(a) ด้วยยา!", vi: "\(who): 💖 hồi sinh \(a) bằng thuốc!", id: "\(who): 💖 menghidupkan \(a) dengan ramuan!", tw: "\(who)：💖 用復活藥水復活了\(a)！")
        }
    }
}

/// 값이 들어가는 문장 (Templates.swift 표, 안드로이드 번역에서 자동 생성).
/// 예: tf("보유 {0}개", 3) → "Owned: 3". 표에 없으면 한국어 문장에 값을 넣어 돌려줌.
func tf(_ ko: String, _ args: Any...) -> String {
    let code = LangStore.shared.code
    let row = templateStrings[ko]
    let tpl = code == .ko ? ko : (row?[code.rawValue] ?? (code == .tw ? row?["zh"] : nil) ?? row?["en"] ?? ko)
    var out = ""
    var i = tpl.startIndex
    while i < tpl.endIndex {
        let c = tpl[i]
        let next = tpl.index(after: i)
        if c == "{", next < tpl.endIndex, tpl[next] == "{" {
            out.append("{"); i = tpl.index(after: next); continue
        }
        if c == "}", next < tpl.endIndex, tpl[next] == "}" {
            out.append("}"); i = tpl.index(after: next); continue
        }
        if c == "{", let close = tpl[next...].firstIndex(of: "}"), let n = Int(tpl[next..<close]), args.indices.contains(n) {
            out.append("\(args[n])"); i = tpl.index(after: close); continue
        }
        out.append(c)
        i = next
    }
    return out
}
