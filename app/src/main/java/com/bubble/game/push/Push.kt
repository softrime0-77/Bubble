package com.bubble.game.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bubble.game.MainActivity
import com.bubble.game.R
import com.bubble.game.data.OnlineRepository
import com.bubble.game.i18n.Lang
import com.bubble.game.i18n.tr
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * 🔔 푸시 알림 (📅 주간 랭킹 마감 전, 일요일 저녁 · functions/src/index.ts weeklyEndingPush).
 * 켜고 끄기는 폰에 저장하고, 서버에는 이 기기의 토큰·언어를 알려줌 (registerPush).
 */
object Push {
    /** 서버 메시지의 android.notification.channelId와 같게 */
    const val CHANNEL = "weekly"
    /** 알림을 누르면 열 화면 (서버 data.screen) */
    const val EXTRA_SCREEN = "screen"
    const val SCREEN_WEEKLY = "weekly"

    private const val PREFS = "bubble_prefs"
    private const val KEY_ON = "push_on"
    private const val KEY_ASKED = "push_asked"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 사용자가 켜 둔 상태 (기본 켜짐) */
    fun enabled(c: Context): Boolean = prefs(c).getBoolean(KEY_ON, true)

    /** 안드로이드 13+ 알림 권한 */
    fun hasPermission(c: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** 실제로 알림을 받는 상태 */
    fun active(c: Context): Boolean = enabled(c) && hasPermission(c)

    /** 알림 권한을 한 번 물어봤는지 (처음 한 번만 자동으로 물어봄) */
    fun asked(c: Context): Boolean = prefs(c).getBoolean(KEY_ASKED, false)
    fun markAsked(c: Context) = prefs(c).edit().putBoolean(KEY_ASKED, true).apply()

    fun setEnabled(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean(KEY_ON, on).apply()
        syncAsync(c)
    }

    fun ensureChannel(c: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        val name = tr("📅 주간 랭킹", "📅 Weekly ranking", zh = "📅 每周排行", ja = "📅 週間ランキング", th = "📅 อันดับประจำสัปดาห์", vi = "📅 Xếp hạng tuần", id = "📅 Peringkat mingguan", hi = "📅 साप्ताहिक रैंकिंग", ar = "📅 الترتيب الأسبوعي", es = "📅 Ranking semanal", fr = "📅 Classement de la semaine", de = "📅 Wochenranking", pt = "📅 Ranking semanal", ru = "📅 Недельный рейтинг", tw = "📅 每週排行")
        nm.createNotificationChannel(NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = tr("주간 랭킹 마감 전 알림 (일요일 저녁)", "Reminder before the weekly ranking ends (Sunday evening)",
                zh = "每周排行截止前提醒（周日晚上）", ja = "週間ランキング締め切り前のお知らせ（日曜の夜）", th = "เตือนก่อนอันดับประจำสัปดาห์ปิด (เย็นวันอาทิตย์)", vi = "Nhắc trước khi xếp hạng tuần kết thúc (tối Chủ nhật)", id = "Pengingat sebelum peringkat mingguan berakhir (Minggu malam)", hi = "साप्ताहिक रैंकिंग खत्म होने से पहले याद दिलाना (रविवार शाम)", ar = "تذكير قبل انتهاء الترتيب الأسبوعي (مساء الأحد)", es = "Aviso antes de que termine el ranking semanal (domingo por la tarde)", fr = "Rappel avant la fin du classement de la semaine (dimanche soir)", de = "Erinnerung vor dem Ende des Wochenrankings (Sonntagabend)", pt = "Lembrete antes do fim do ranking semanal (domingo à noite)", ru = "Напоминание перед концом недельного рейтинга (вечер воскресенья)", tw = "每週排行截止前提醒（週日晚上）")
        })
    }

    /** 로그인돼 있으면 서버에 이 기기 토큰(또는 꺼짐)을 알려줌 */
    suspend fun sync(c: Context) {
        if (FirebaseAuth.getInstance().currentUser?.takeUnless { it.isAnonymous } == null) return
        val functions = FirebaseFunctions.getInstance(OnlineRepository.REGION)
        val data: Map<String, Any?> = if (active(c)) {
            ensureChannel(c)
            val token = FirebaseMessaging.getInstance().token.await()
            mapOf("token" to token, "lang" to Lang.current.tag, "platform" to "android", "enabled" to true)
        } else {
            mapOf("enabled" to false)
        }
        functions.getHttpsCallable("registerPush").call(data).await()
    }

    fun syncAsync(c: Context) {
        val app = c.applicationContext
        scope.launch { runCatching { sync(app) } }
    }

    /** 앱이 켜져 있을 때 온 알림은 직접 보여줌 (꺼져 있으면 시스템이 보여줌) */
    fun show(c: Context, title: String, body: String) {
        if (!hasPermission(c)) return
        ensureChannel(c)
        val open = Intent(c, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_SCREEN, SCREEN_WEEKLY)
        val pi = PendingIntent.getActivity(c, 7, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_bubble)
            .setColor(0xFFFF7EB3.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(c).notify(CHANNEL.hashCode(), n)
        } catch (_: SecurityException) {
        }
    }
}
