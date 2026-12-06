package com.bubble.game.i18n

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * 화면 언어. 한국어 + 세계에서 많이 쓰는 언어 10개 + 동남아 3개(태국어 · 베트남어 · 인도네시아어) + 번체 중국어(대만 · 홍콩).
 * - 처음에는 기기 언어를 따르고, 목록에 없으면 영어.
 * - 로비의 언어 메뉴에서 바꾸면 저장되어 다음 실행에도 유지됩니다.
 * Compose 상태라서 바꾸는 즉시 화면이 다시 그려집니다.
 */
object Lang {
    /** 순서가 [pick]에 넘기는 목록 순서와 같아야 합니다. */
    enum class Code(val label: String, val tag: String, val rtl: Boolean = false, private val short: String? = null, private val bcp47: String? = null) {
        KO("한국어", "ko"),
        EN("English", "en"),
        ZH("中文", "zh"),
        HI("हिन्दी", "hi"),
        ES("Español", "es"),
        FR("Français", "fr"),
        AR("العربية", "ar", rtl = true),
        DE("Deutsch", "de"),
        PT("Português", "pt"),
        RU("Русский", "ru"),
        JA("日本語", "ja"),
        TH("ไทย", "th"),
        VI("Tiếng Việt", "vi", short = "Việt"),
        ID("Bahasa Indonesia", "id", short = "Indonesia"),
        /** 번체 중국어 (대만 · 홍콩 · 마카오). 간체 [ZH]와 따로. 서버 푸시 언어 코드도 "tw" */
        TW("繁體中文", "tw", bcp47 = "zh-TW"),
        ;

        /** 나라 이름 등 시스템 문구용 로캘 */
        val locale: Locale get() = Locale.forLanguageTag(bcp47 ?: tag)

        /** 로비 왼쪽 위 언어 칩에 쓰는 짧은 이름 (메뉴 목록은 [label]) */
        val chip: String get() = short ?: label
    }

    private const val PREFS = "bubble_prefs"
    private const val KEY = "lang"

    var current by mutableStateOf(detect())
        private set

    val isKo: Boolean get() = current == Code.KO

    fun detect(): Code {
        // 자바는 인도네시아어를 예전 코드 "in"으로 돌려주기도 함
        val loc = Locale.getDefault()
        val lang = loc.language.let { if (it == "in") "id" else it }
        if (lang == "zh") {
            val hant = loc.script == "Hant" || loc.country in setOf("TW", "HK", "MO")
            return if (hant) Code.TW else Code.ZH
        }
        return Code.entries.firstOrNull { it.tag == lang } ?: Code.EN
    }

    /** 앱 시작 시 저장된 선택을 불러옵니다. */
    fun init(context: Context) {
        val saved = runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        }.getOrNull()
        current = Code.entries.firstOrNull { it.name == saved } ?: detect()
    }

    fun set(context: Context, code: Code) {
        current = code
        runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, code.name).apply()
        }
        // 🔔 알림 문구도 바꾼 언어로 오게 서버에 다시 알려줌
        com.bubble.game.push.Push.syncAsync(context)
    }

    /** [names]는 [Code] 순서(ko, en, zh, hi, es, fr, ar, de, pt, ru, ja, th, vi, id, tw)의 목록. 없으면 영어 (번체는 간체). */
    fun pick(names: List<String>): String =
        names.getOrNull(current.ordinal) ?: if (current == Code.TW) names[2] else names[1]

    /** 테스트용 */
    internal fun setForTest(code: Code) {
        current = code
    }
}

/** 현재 언어에 맞는 문구. 빠진 언어는 영어로 보여줍니다. */
fun tr(
    ko: String,
    en: String,
    zh: String = en,
    hi: String = en,
    es: String = en,
    fr: String = en,
    ar: String = en,
    de: String = en,
    pt: String = en,
    ru: String = en,
    ja: String = en,
    th: String = en,
    vi: String = en,
    id: String = en,
    tw: String = zh,
): String = when (Lang.current) {
    Lang.Code.KO -> ko
    Lang.Code.EN -> en
    Lang.Code.ZH -> zh
    Lang.Code.HI -> hi
    Lang.Code.ES -> es
    Lang.Code.FR -> fr
    Lang.Code.AR -> ar
    Lang.Code.DE -> de
    Lang.Code.PT -> pt
    Lang.Code.RU -> ru
    Lang.Code.JA -> ja
    Lang.Code.TH -> th
    Lang.Code.VI -> vi
    Lang.Code.ID -> id
    Lang.Code.TW -> tw
}
