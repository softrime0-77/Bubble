package com.bubble.game.ui

import com.bubble.game.i18n.Lang
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

/**
 * 🕛 서버의 하루·주간 기준(한국 시간 0시, 월요일 0시, 보상은 월요일 0시 5분)을
 * **사용자 폰 시간대**의 시각으로 바꿔 보여 줌. 서버 기준 자체는 그대로 (functions/src dayKey와 같게).
 */
object LocalClock {
    private const val DAY = 86_400_000L
    private const val KST_OFFSET = 9 * 3_600_000L

    /** 지금 한국 날짜(1970-01-01부터 며칠째) */
    private fun kstDay(now: Long): Long = Math.floorDiv(now + KST_OFFSET, DAY)

    /** 다음 하루 시작 (한국 시간 0시) */
    fun nextDay(now: Long): Long = (kstDay(now) + 1) * DAY - KST_OFFSET

    /** 이번 주 시작 (한국 시간 월요일 0시). 1970-01-01은 목요일 → (일 + 3) % 7 == 0 이 월요일 */
    fun weekStart(now: Long): Long {
        val d = kstDay(now)
        return (d - Math.floorMod(d + 3, 7L)) * DAY - KST_OFFSET
    }

    /** 다음 주간 보상 (한국 시간 월요일 0시 5분) */
    fun nextWeeklyReward(now: Long): Long = weekStart(now) + 7 * DAY + 5 * 60_000L

    /** 폰 시간대 · 앱 언어로 시각만 ("오전 12:00", "4:00 PM") */
    fun time(ms: Long, tz: TimeZone = TimeZone.getDefault()): String =
        DateFormat.getTimeInstance(DateFormat.SHORT, Lang.current.locale).apply { timeZone = tz }.format(Date(ms))

    /** 폰 시간대 · 앱 언어로 요일 + 시각 ("월요일 오전 12:05", "Sunday 7:05 AM") */
    fun weekdayTime(ms: Long, tz: TimeZone = TimeZone.getDefault()): String =
        SimpleDateFormat("EEEE", Lang.current.locale).apply { timeZone = tz }.format(Date(ms)) + " " + time(ms, tz)

    /** 남은 시간 ("3시간 20분", "5분") */
    fun left(ms: Long): String {
        val min = ((ms + 59_999) / 60_000).coerceAtLeast(1)
        val h = (min / 60).toInt()
        val m = (min % 60).toInt()
        return if (h > 0) LimitedText.durHM(h, m) else LimitedText.durM(m)
    }
}
