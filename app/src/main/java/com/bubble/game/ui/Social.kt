package com.bubble.game.ui

// 👥 친구 · 최근 대전 5판 · 온라인 표시 · ⚔️ 대전 요청 화면들

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bubble.game.data.Country
import com.bubble.game.data.IncomingChallenge
import com.bubble.game.data.OnlineRepository
import com.bubble.game.data.PendingGift
import com.bubble.game.data.SocialPlayer
import com.bubble.game.i18n.tr
import kotlinx.coroutines.delay

private val online = Color(0xFF3CC46B)
private val offline = Color(0xFFB9B2C4)

private fun onlineText(on: Boolean) = if (on) tr("온라인", "Online", zh = "在线", es = "En línea", ja = "オンライン", th = "ออนไลน์", vi = "Online", id = "Online", hi = "ऑनलाइन", ar = "متصل", fr = "En ligne", de = "Online", pt = "Online", ru = "В сети", tw = "線上")
else tr("오프라인", "Offline", zh = "离线", es = "Desconectado", ja = "オフライン", th = "ออฟไลน์", vi = "Offline", id = "Offline", hi = "ऑफ़लाइन", ar = "غير متصل", fr = "Hors ligne", de = "Offline", pt = "Offline", ru = "Не в сети", tw = "離線")

/**
 * 오프라인 친구 밑에 보이는 "마지막 접속 12.01 21:30 · 6일째 미접속".
 * 날짜는 휴대폰 시간대 기준, 며칠째인지는 달력 날짜로 셈 (오늘 접속했으면 "오늘 접속")
 */
private fun seenText(seen: Long, now: Long = System.currentTimeMillis()): String {
    // minSdk 24라 java.time 대신 Calendar
    val then = java.util.Calendar.getInstance().apply { timeInMillis = seen }
    val today = java.util.Calendar.getInstance().apply { timeInMillis = now }
    fun dayStart(c: java.util.Calendar) = (c.clone() as java.util.Calendar).apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    // 서머타임으로 하루가 23·25시간인 날도 맞게 반올림
    val days = Math.round((dayStart(today) - dayStart(then)) / 86_400_000.0).coerceAtLeast(0L)
    val sameYear = then.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR)
    val date = java.text.SimpleDateFormat(if (sameYear) "MM.dd HH:mm" else "yyyy.MM.dd", java.util.Locale.US).format(java.util.Date(seen))
    val last = tr("마지막 접속 $date", "Last seen $date", zh = "最后上线 $date", hi = "आख़िरी बार $date", es = "Última conexión $date", fr = "Dernière connexion $date", ar = "آخر ظهور $date", de = "Zuletzt online $date", pt = "Último acesso $date", ru = "Последний вход $date", ja = "最終ログイン $date", th = "เข้าล่าสุด $date", vi = "Truy cập lần cuối $date", id = "Terakhir aktif $date", tw = "最後上線 $date")
    val n = days.toString()
    val gap = if (days == 0L) tr("오늘 접속", "On today", zh = "今天上线过", hi = "आज आए थे", es = "Entró hoy", fr = "Venu aujourd’hui", ar = "ظهر اليوم", de = "Heute online", pt = "Entrou hoje", ru = "Заходил(а) сегодня", ja = "今日ログイン", th = "เข้าวันนี้", vi = "Hôm nay có vào", id = "Aktif hari ini", tw = "今天上線過")
    else tr("${n}일째 미접속", if (days == 1L) "Away 1 day" else "Away $n days", zh = "已 $n 天未登录", hi = "$n दिन से नहीं आए", es = if (days == 1L) "1 día sin entrar" else "$n días sin entrar", fr = if (days == 1L) "Absent depuis 1 jour" else "Absent depuis $n jours", ar = "غائب منذ $n يوم", de = if (days == 1L) "Seit 1 Tag offline" else "Seit $n Tagen offline", pt = if (days == 1L) "1 dia sem entrar" else "$n dias sem entrar", ru = "Не заходил(а) $n дн.", ja = "${n}日間ログインなし", th = "ไม่ได้เข้า $n วัน", vi = "$n ngày chưa vào", id = "$n hari tidak aktif", tw = "已 $n 天未登入")
    return "$last · $gap"
}

/** 🟢/⚪ 접속 표시 점 */
@Composable
private fun OnlineDot(on: Boolean) {
    Box(Modifier.size(10.dp).background(if (on) online else offline, CircleShape))
}

/** 작은 알약 버튼 */
@Composable
private fun Pill(text: String, enabled: Boolean = true, color: Color = Ui.accent, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1,
        color = if (enabled) Color.White else Ui.text.copy(alpha = 0.45f),
        modifier = Modifier
            .background(if (enabled) color else Ui.text.copy(alpha = 0.08f), RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/** 사람 한 줄: 접속 점 · 국기 · 닉네임(점수) · 상태 글씨 · 오른쪽 버튼들 */
@Composable
private fun PersonRow(
    p: SocialPlayer,
    sub: String? = null,
    subColor: Color = Ui.text.copy(alpha = 0.6f),
    /** 오프라인이면 그 밑에 마지막 접속 시각 · 며칠째 미접속 (내 친구 목록) */
    showSeen: Boolean = false,
    actions: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OnlineDot(p.online)
            Spacer(Modifier.width(8.dp))
            Text(Country.flag(p.country), fontSize = 15.sp)
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(Blocked.shown(p.uid, p.name), fontWeight = FontWeight.Bold, color = Ui.text, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                Text(
                    listOfNotNull(sub, p.score?.let { "$it" + tr("점", " pts", zh = "分", ja = "点", th = " แต้ม", vi = " điểm", id = " poin", hi = " अंक", ar = " نقطة", es = " pts", fr = " pts", de = " Pkt", pt = " pts", ru = " очк.", tw = "分") }, onlineText(p.online)).joinToString(" · "),
                    fontSize = 11.sp, color = if (sub != null) subColor else Ui.text.copy(alpha = 0.6f), maxLines = 1,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { actions() }
        }
        // 마지막 접속은 버튼 아래 줄로 빼서 가로 전체를 씀 (버튼 옆에 두면 잘림). 닉네임 줄 시작에 맞춰 들여쓰기
        if (showSeen && !p.online && p.seen != null) {
            Text(
                seenText(p.seen), fontSize = 10.sp, color = Ui.text.copy(alpha = 0.5f), maxLines = 2, lineHeight = 13.sp,
                modifier = Modifier.padding(start = 42.dp, top = 1.dp),
            )
        }
    }
}

private fun battleLabel() = tr("⚔️ 대전", "⚔️ Battle", zh = "⚔️ 对战", es = "⚔️ Retar", ja = "⚔️ 対戦", th = "⚔️ แข่ง", vi = "⚔️ Đấu", id = "⚔️ Tanding", hi = "⚔️ मुकाबला", ar = "⚔️ مباراة", fr = "⚔️ Combat", de = "⚔️ Duell", pt = "⚔️ Batalha", ru = "⚔️ Бой", tw = "⚔️ 對戰")

/** 로비 카드: 최근 대전 5판 (+ 친구 목록 버튼) */
@Composable
fun SocialCard(vm: AppViewModel, ui: LobbyUi) {
    var showFriends by remember { mutableStateOf(false) }
    val social = ui.social
    if (showFriends) FriendsDialog(vm, ui) { showFriends = false; vm.clearSearch() }
    Card(
        colors = CardDefaults.cardColors(containerColor = Ui.card),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("⚔️ 최근 대전", "⚔️ Recent battles", zh = "⚔️ 最近对战", es = "⚔️ Partidas recientes", ja = "⚔️ 最近の対戦", th = "⚔️ การแข่งล่าสุด", vi = "⚔️ Trận gần đây", id = "⚔️ Laga terbaru", hi = "⚔️ हाल के मुकाबले", ar = "⚔️ المباريات الأخيرة", fr = "⚔️ Combats récents", de = "⚔️ Letzte Duelle", pt = "⚔️ Batalhas recentes", ru = "⚔️ Последние бои", tw = "⚔️ 最近對戰"), fontWeight = FontWeight.Bold, color = Ui.text, modifier = Modifier.weight(1f))
                val onlineFriends = social?.friends?.count { it.online } ?: 0
                Box {
                    Button(
                        onClick = { showFriends = true; vm.refreshSocial() },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(
                            "👥 " + tr("친구", "Friends", zh = "好友", es = "Amigos", ja = "友だち", th = "เพื่อน", vi = "Bạn bè", id = "Teman", hi = "दोस्त", ar = "الأصدقاء", fr = "Amis", de = "Freunde", pt = "Amigos", ru = "Друзья", tw = "好友") +
                                " ${social?.friends?.size ?: 0}/${social?.max ?: OnlineRepository.MAX_FRIENDS}" +
                                if (onlineFriends > 0) "  🟢$onlineFriends" else "",
                            fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                    val req = social?.incoming?.size ?: 0
                    // 받은 친구 요청 수 + 오늘 아직 선물 안 한 친구가 있으면 🎁 표시
                if (req == 0 && social?.friends?.any { !it.giftedToday } == true) {
                    Text("🎁", fontSize = 13.sp, modifier = Modifier.align(Alignment.TopEnd))
                }
                if (req > 0) {
                        Text(
                            "$req", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black,
                            modifier = Modifier.align(Alignment.TopEnd).background(Ui.danger, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            when {
                social == null -> Text(tr("불러오는 중…", "Loading…", zh = "加载中…", es = "Cargando…", ja = "読み込み中…", th = "กำลังโหลด…", vi = "Đang tải…", id = "Memuat…", hi = "लोड हो रहा है…", ar = "جارٍ التحميل…", fr = "Chargement…", de = "Lädt…", pt = "Carregando…", ru = "Загрузка…", tw = "載入中…"), fontSize = 12.sp, color = Ui.text.copy(alpha = 0.6f))
                social.recent.isEmpty() -> Text(
                    tr("아직 대전 기록이 없어요. 랜덤 매칭이나 친구 대전을 해 보세요!", "No battles yet. Try a random match or a friend battle!",
                        zh = "还没有对战记录。试试随机匹配或好友对战吧！", es = "Aún no hay partidas. ¡Prueba una partida aleatoria!", ja = "まだ対戦記録がありません。ランダムマッチや友だち対戦をしてみよう！", th = "ยังไม่มีการแข่ง ลองจับคู่สุ่มหรือแข่งกับเพื่อนสิ!", vi = "Chưa có trận nào. Thử trận ngẫu nhiên hoặc đấu bạn bè nhé!", id = "Belum ada laga. Coba laga acak atau tanding teman!", hi = "अभी कोई मुकाबला नहीं। रैंडम मैच या दोस्त से मुकाबला आज़माएँ!", ar = "لا مباريات بعد. جرّب مباراة عشوائية أو مباراة صديق!", fr = "Aucun combat pour l’instant. Essaie un match aléatoire ou un combat entre amis !", de = "Noch keine Duelle. Probier ein Zufallsmatch oder ein Freundesduell!", pt = "Nenhuma batalha ainda. Tente uma partida aleatória ou com amigo!", ru = "Боёв пока нет. Попробуйте случайный матч или бой с другом!", tw = "還沒有對戰記錄。試試隨機配對或好友對戰吧！"),
                    fontSize = 12.sp, color = Ui.text.copy(alpha = 0.6f),
                )
                else -> social.recent.forEach { g ->
                    val p = g.player
                    PersonRow(
                        p,
                        sub = if (g.won) tr("🏆 승", "🏆 Won", zh = "🏆 胜", es = "🏆 Ganó", ja = "🏆 勝ち", th = "🏆 ชนะ", vi = "🏆 Thắng", id = "🏆 Menang", hi = "🏆 जीते", ar = "🏆 فوز", fr = "🏆 Gagné", de = "🏆 Gewonnen", pt = "🏆 Venceu", ru = "🏆 Победа", tw = "🏆 勝") else tr("💔 패", "💔 Lost", zh = "💔 负", es = "💔 Perdió", ja = "💔 負け", th = "💔 แพ้", vi = "💔 Thua", id = "💔 Kalah", hi = "💔 हारे", ar = "💔 خسارة", fr = "💔 Perdu", de = "💔 Verloren", pt = "💔 Perdeu", ru = "💔 Поражение", tw = "💔 負"),
                        subColor = if (g.won) Ui.accent else Ui.danger,
                    ) {
                        val blocked = p.uid in Blocked.ids
                        if (!g.gone && !p.friend && !blocked) {
                            val requested = p.requested || p.uid in social.outgoing
                            Pill(if (requested) tr("요청됨", "Sent", zh = "已申请", es = "Enviada", ja = "申請済み", th = "ส่งแล้ว", vi = "Đã gửi", id = "Terkirim", hi = "भेजा", ar = "أُرسل", fr = "Envoyé", de = "Gesendet", pt = "Enviado", ru = "Отправлено", tw = "已申請") else tr("+친구", "+Friend", zh = "+好友", es = "+Amigo", ja = "+友だち", th = "+เพื่อน", vi = "+Bạn", id = "+Teman", hi = "+दोस्त", ar = "+صديق", fr = "+Ami", de = "+Freund", pt = "+Amigo", ru = "+Друг", tw = "+好友"),
                                enabled = !requested && !ui.socialBusy, color = Ui.primary) { vm.addFriend(p) }
                        }
                        if (!blocked) Pill(battleLabel(), enabled = p.online && !g.gone) { vm.challenge(p) }
                        if (!g.gone) PlayerActionsMenu(vm, p.uid, p.name, gameId = g.gameId.ifBlank { null })
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                tr("🟢 온라인인 상대에게 1:1 대전을 신청할 수 있어요 · 승리 +${OnlineRepository.FRIEND_WIN_POINTS} · 패배 -${OnlineRepository.FRIEND_LOSE_POINTS} (같은 상대와 하루 ${OnlineRepository.FRIEND_RATED_PER_DAY}판까지)",
                    "🟢 Challenge online players to a 1:1 · Win +${OnlineRepository.FRIEND_WIN_POINTS} · Lose -${OnlineRepository.FRIEND_LOSE_POINTS} (${OnlineRepository.FRIEND_RATED_PER_DAY} scored games per person per day)",
                    zh = "🟢 可向在线玩家发起 1:1 对战 · 胜 +${OnlineRepository.FRIEND_WIN_POINTS} · 负 -${OnlineRepository.FRIEND_LOSE_POINTS}（同一对手每天 ${OnlineRepository.FRIEND_RATED_PER_DAY} 局计分）",
                    ja = "🟢 オンラインの相手に1対1を申し込めます · 勝ち +${OnlineRepository.FRIEND_WIN_POINTS} · 負け -${OnlineRepository.FRIEND_LOSE_POINTS}（同じ相手とは1日${OnlineRepository.FRIEND_RATED_PER_DAY}戦まで）", th = "🟢 ท้าผู้เล่นออนไลน์แบบ 1:1 · ชนะ +${OnlineRepository.FRIEND_WIN_POINTS} · แพ้ -${OnlineRepository.FRIEND_LOSE_POINTS} (นับแต้ม ${OnlineRepository.FRIEND_RATED_PER_DAY} เกมต่อคนต่อวัน)", vi = "🟢 Thách đấu 1:1 người đang online · Thắng +${OnlineRepository.FRIEND_WIN_POINTS} · Thua -${OnlineRepository.FRIEND_LOSE_POINTS} (${OnlineRepository.FRIEND_RATED_PER_DAY} trận tính điểm mỗi người mỗi ngày)", id = "🟢 Tantang pemain online 1:1 · Menang +${OnlineRepository.FRIEND_WIN_POINTS} · Kalah -${OnlineRepository.FRIEND_LOSE_POINTS} (${OnlineRepository.FRIEND_RATED_PER_DAY} laga berpoin per orang per hari)", hi = "🟢 ऑनलाइन खिलाड़ियों को 1:1 की चुनौती दें · जीत +${OnlineRepository.FRIEND_WIN_POINTS} · हार -${OnlineRepository.FRIEND_LOSE_POINTS} (हर व्यक्ति के साथ दिन में ${OnlineRepository.FRIEND_RATED_PER_DAY} अंकों वाले गेम)", ar = "🟢 تحدَّ اللاعبين المتصلين 1:1 · فوز +${OnlineRepository.FRIEND_WIN_POINTS} · خسارة -${OnlineRepository.FRIEND_LOSE_POINTS} (${OnlineRepository.FRIEND_RATED_PER_DAY} مباريات بنقاط مع كل شخص يوميًا)", es = "🟢 Reta a jugadores en línea 1:1 · Gana +${OnlineRepository.FRIEND_WIN_POINTS} · Pierde -${OnlineRepository.FRIEND_LOSE_POINTS} (${OnlineRepository.FRIEND_RATED_PER_DAY} partidas con puntos por persona al día)", fr = "🟢 Défie les joueurs en ligne en 1:1 · Victoire +${OnlineRepository.FRIEND_WIN_POINTS} · Défaite -${OnlineRepository.FRIEND_LOSE_POINTS} (${OnlineRepository.FRIEND_RATED_PER_DAY} parties notées par personne et par jour)", de = "🟢 Fordere Online-Spieler 1:1 heraus · Sieg +${OnlineRepository.FRIEND_WIN_POINTS} · Niederlage -${OnlineRepository.FRIEND_LOSE_POINTS} (${OnlineRepository.FRIEND_RATED_PER_DAY} gewertete Partien pro Person und Tag)", pt = "🟢 Desafie jogadores online 1:1 · Vitória +${OnlineRepository.FRIEND_WIN_POINTS} · Derrota -${OnlineRepository.FRIEND_LOSE_POINTS} (${OnlineRepository.FRIEND_RATED_PER_DAY} partidas valendo pontos por pessoa por dia)", ru = "🟢 Вызывайте игроков онлайн на бой 1:1 · Победа +${OnlineRepository.FRIEND_WIN_POINTS} · Поражение -${OnlineRepository.FRIEND_LOSE_POINTS} (${OnlineRepository.FRIEND_RATED_PER_DAY} игр на очки с каждым в день)", tw = "🟢 可向線上玩家發起 1:1 對戰 · 勝 +${OnlineRepository.FRIEND_WIN_POINTS} · 負 -${OnlineRepository.FRIEND_LOSE_POINTS}（同一對手每天 ${OnlineRepository.FRIEND_RATED_PER_DAY} 局計分）"),
                fontSize = 11.sp, color = Ui.text.copy(alpha = 0.55f), lineHeight = 15.sp,
            )
        }
    }
}

/** 👥 친구 창: 닉네임으로 찾기 · 받은 친구 요청 · 친구 목록(온라인 먼저) */
@Composable
private fun FriendsDialog(vm: AppViewModel, ui: LobbyUi, onDismiss: () -> Unit) {
    val social = ui.social
    var query by remember { mutableStateOf("") }
    var removing by remember { mutableStateOf<SocialPlayer?>(null) }
    removing?.let { p ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(tr("친구를 끊을까요?", "Remove friend?", zh = "删除好友？", es = "¿Eliminar amigo?", ja = "友だちを解除しますか？", th = "ลบเพื่อนไหม?", vi = "Hủy kết bạn?", id = "Hapus teman?", hi = "दोस्त हटाएँ?", ar = "إزالة الصديق؟", fr = "Retirer cet ami ?", de = "Freund entfernen?", pt = "Remover amigo?", ru = "Удалить из друзей?", tw = "刪除好友？"), fontWeight = FontWeight.Black) },
            text = { Text(tr("${p.name}님을 친구 목록에서 지워요", "${p.name} will be removed from your friends", zh = "将 ${p.name} 从好友中删除", es = "${p.name} se eliminará de tus amigos", ja = "${p.name}さんを友だちから外します", th = "${p.name} จะถูกลบออกจากเพื่อน", vi = "${p.name} sẽ bị xóa khỏi bạn bè", id = "${p.name} akan dihapus dari temanmu", hi = "${p.name} आपके दोस्तों से हट जाएँगे", ar = "ستتم إزالة ${p.name} من أصدقائك", fr = "${p.name} sera retiré de tes amis", de = "${p.name} wird aus deinen Freunden entfernt", pt = "${p.name} será removido dos seus amigos", ru = "${p.name} будет удалён из друзей", tw = "將 ${p.name} 從好友中刪除")) },
            confirmButton = { TextButton(onClick = { vm.removeFriend(p); removing = null }) { Text(tr("끊기", "Remove", zh = "删除", es = "Eliminar", ja = "解除", th = "ลบ", vi = "Hủy", id = "Hapus", hi = "हटाएँ", ar = "إزالة", fr = "Retirer", de = "Entfernen", pt = "Remover", ru = "Удалить", tw = "刪除"), color = Ui.danger, fontWeight = FontWeight.Black) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(tr("취소", "Cancel", zh = "取消", es = "Cancelar", ja = "キャンセル", th = "ยกเลิก", vi = "Hủy", id = "Batal", hi = "रद्द करें", ar = "إلغاء", fr = "Annuler", de = "Abbrechen", pt = "Cancelar", ru = "Отмена", tw = "取消")) } },
        )
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 640.dp),
        ) {
            Column(Modifier.padding(18.dp).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "👥 " + tr("친구", "Friends", zh = "好友", es = "Amigos", ja = "友だち", th = "เพื่อน", vi = "Bạn bè", id = "Teman", hi = "दोस्त", ar = "الأصدقاء", fr = "Amis", de = "Freunde", pt = "Amigos", ru = "Друзья", tw = "好友") + " ${social?.friends?.size ?: 0}/${social?.max ?: OnlineRepository.MAX_FRIENDS}",
                        fontWeight = FontWeight.Black, fontSize = 20.sp, color = Ui.text, modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismiss) { Text("✕", fontSize = 18.sp, color = Ui.text) }
                }

                // 🎁 친구가 준 선물 받기 + 선물 팝업 켜기/끄기
                val gifts = social?.pendingGifts.orEmpty()
                if (gifts.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("🎁 친구 선물 ${gifts.size}개 · +${social!!.pendingTotal}점", "🎁 ${gifts.size} friend gifts · +${social!!.pendingTotal} pts",
                                zh = "🎁 好友礼物 ${gifts.size} 个 · +${social.pendingTotal} 分", es = "🎁 ${gifts.size} regalos · +${social.pendingTotal} pts", ja = "🎁 友だちのプレゼント ${gifts.size}件 · +${social.pendingTotal}点", th = "🎁 ของขวัญจากเพื่อน ${gifts.size} รายการ · +${social!!.pendingTotal} แต้ม", vi = "🎁 ${gifts.size} quà từ bạn bè · +${social!!.pendingTotal} điểm", id = "🎁 ${gifts.size} hadiah teman · +${social!!.pendingTotal} poin", hi = "🎁 ${gifts.size} दोस्तों के तोहफ़े · +${social!!.pendingTotal} अंक", ar = "🎁 ${gifts.size} هدايا من الأصدقاء · +${social!!.pendingTotal} نقطة", fr = "🎁 ${gifts.size} cadeaux d’amis · +${social!!.pendingTotal} pts", de = "🎁 ${gifts.size} Geschenke von Freunden · +${social!!.pendingTotal} Pkt", pt = "🎁 ${gifts.size} presentes de amigos · +${social!!.pendingTotal} pts", ru = "🎁 Подарков от друзей: ${gifts.size} · +${social!!.pendingTotal} очк.", tw = "🎁 好友禮物 ${gifts.size} 個 · +${social.pendingTotal} 分"),
                            fontWeight = FontWeight.Bold, color = Ui.primaryDark, modifier = Modifier.weight(1f),
                        )
                        Pill(tr("받기", "Claim", zh = "领取", es = "Recibir", ja = "受け取る", th = "รับ", vi = "Nhận", id = "Ambil", hi = "लें", ar = "استلم", fr = "Prendre", de = "Holen", pt = "Pegar", ru = "Забрать", tw = "領取"), enabled = !ui.socialBusy, color = Color(0xFFE59A1A)) { vm.claimGifts() }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("🎁 선물 받으면 팝업 띄우기", "🎁 Show a popup for friend gifts", zh = "🎁 收到礼物时弹窗提醒", es = "🎁 Avisar con ventana al recibir regalos", ja = "🎁 プレゼントが届いたらポップアップ", th = "🎁 แสดงป๊อปอัปเมื่อได้ของขวัญจากเพื่อน", vi = "🎁 Hiện popup khi có quà từ bạn bè", id = "🎁 Tampilkan popup hadiah teman", hi = "🎁 दोस्तों के तोहफ़ों के लिए पॉपअप दिखाएँ", ar = "🎁 إظهار نافذة لهدايا الأصدقاء", fr = "🎁 Afficher une fenêtre pour les cadeaux d’amis", de = "🎁 Popup für Geschenke von Freunden anzeigen", pt = "🎁 Mostrar janela para presentes de amigos", ru = "🎁 Показывать окно о подарках друзей", tw = "🎁 收到禮物時彈窗提醒"),
                        fontSize = 13.sp, color = Ui.text, modifier = Modifier.weight(1f),
                    )
                    androidx.compose.material3.Switch(checked = ui.giftPopupOn, onCheckedChange = vm::setGiftPopup)
                }

                // 닉네임으로 찾기
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        query, { query = it.take(12) }, singleLine = true, modifier = Modifier.weight(1f),
                        label = { Text(tr("닉네임으로 찾기", "Find by nickname", zh = "按昵称查找", es = "Buscar por apodo", ja = "ニックネームで探す", th = "ค้นหาด้วยชื่อเล่น", vi = "Tìm theo biệt danh", id = "Cari lewat nama panggilan", hi = "निकनेम से खोजें", ar = "ابحث بالاسم المستعار", fr = "Chercher par pseudo", de = "Nach Spitzname suchen", pt = "Buscar por apelido", ru = "Найти по нику", tw = "按暱稱查找")) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { vm.searchPlayer(query) }),
                    )
                    Spacer(Modifier.width(8.dp))
                    Pill("🔍", enabled = query.isNotBlank() && !ui.socialBusy) { vm.searchPlayer(query) }
                }
                ui.search?.let { found ->
                    Spacer(Modifier.height(6.dp))
                    if (found.isEmpty()) {
                        Text(tr("그 닉네임은 없어요 (정확히 입력해 주세요)", "No one with that nickname (type it exactly)", zh = "没有这个昵称（请准确输入）", es = "Nadie con ese apodo (escríbelo exacto)", ja = "そのニックネームはいません（正確に入力してください）", th = "ไม่มีใครใช้ชื่อเล่นนี้ (พิมพ์ให้ตรงทุกตัว)", vi = "Không có ai với biệt danh đó (gõ chính xác)", id = "Tak ada yang memakai nama itu (ketik persis)", hi = "इस निकनेम का कोई नहीं (पूरा सही लिखें)", ar = "لا أحد بهذا الاسم المستعار (اكتبه بدقة)", fr = "Personne avec ce pseudo (écris-le exactement)", de = "Niemand mit diesem Spitznamen (genau eintippen)", pt = "Ninguém com esse apelido (digite exatamente)", ru = "Нет никого с таким ником (введите точно)", tw = "沒有這個暱稱（請準確輸入）"), fontSize = 12.sp, color = Ui.danger)
                    }
                    found.forEach { p ->
                        PersonRow(p) {
                            when {
                                p.friend -> Text(tr("친구", "Friend", zh = "好友", es = "Amigo", ja = "友だち", th = "เพื่อน", vi = "Bạn bè", id = "Teman", hi = "दोस्त", ar = "صديق", fr = "Ami", de = "Freund", pt = "Amigo", ru = "Друг", tw = "好友"), fontSize = 12.sp, color = Ui.accent, fontWeight = FontWeight.Bold)
                                p.requested -> Pill(tr("요청됨", "Sent", zh = "已申请", es = "Enviada", ja = "申請済み", th = "ส่งแล้ว", vi = "Đã gửi", id = "Terkirim", hi = "भेजा", ar = "أُرسل", fr = "Envoyé", de = "Gesendet", pt = "Enviado", ru = "Отправлено", tw = "已申請"), enabled = false) {}
                                else -> Pill(tr("+친구", "+Friend", zh = "+好友", es = "+Amigo", ja = "+友だち", th = "+เพื่อน", vi = "+Bạn", id = "+Teman", hi = "+दोस्त", ar = "+صديق", fr = "+Ami", de = "+Freund", pt = "+Amigo", ru = "+Друг", tw = "+好友"), enabled = !ui.socialBusy, color = Ui.primary) { vm.addFriend(p) }
                            }
                            PlayerActionsMenu(vm, p.uid, p.name)
                        }
                    }
                }

                // 받은 친구 요청
                if (!social?.incoming.isNullOrEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(tr("📨 받은 친구 요청", "📨 Friend requests", zh = "📨 好友请求", es = "📨 Solicitudes", ja = "📨 友だち申請", th = "📨 คำขอเป็นเพื่อน", vi = "📨 Lời mời kết bạn", id = "📨 Permintaan teman", hi = "📨 दोस्ती अनुरोध", ar = "📨 طلبات الصداقة", fr = "📨 Demandes d’ami", de = "📨 Freundschaftsanfragen", pt = "📨 Pedidos de amizade", ru = "📨 Заявки в друзья", tw = "📨 好友請求"), fontWeight = FontWeight.Bold, color = Ui.text)
                    social!!.incoming.forEach { p ->
                        PersonRow(p) {
                            Pill(tr("수락", "Accept", zh = "接受", es = "Aceptar", ja = "承認", th = "ยอมรับ", vi = "Chấp nhận", id = "Terima", hi = "स्वीकार करें", ar = "قبول", fr = "Accepter", de = "Annehmen", pt = "Aceitar", ru = "Принять", tw = "接受"), enabled = !ui.socialBusy, color = online) { vm.respondFriend(p, true) }
                            Pill(tr("거절", "Decline", zh = "拒绝", es = "Rechazar", ja = "拒否", th = "ปฏิเสธ", vi = "Từ chối", id = "Tolak", hi = "ठुकराएँ", ar = "رفض", fr = "Refuser", de = "Ablehnen", pt = "Recusar", ru = "Отклонить", tw = "拒絕"), enabled = !ui.socialBusy, color = offline) { vm.respondFriend(p, false) }
                            PlayerActionsMenu(vm, p.uid, p.name)
                        }
                    }
                }

                // 친구 목록 (서버가 온라인 먼저 정렬)
                Spacer(Modifier.height(12.dp))
                val friends = social?.friends.orEmpty()
                Text(
                    tr("내 친구", "My friends", zh = "我的好友", es = "Mis amigos", ja = "友だち一覧", th = "เพื่อนของฉัน", vi = "Bạn bè của tôi", id = "Temanku", hi = "मेरे दोस्त", ar = "أصدقائي", fr = "Mes amis", de = "Meine Freunde", pt = "Meus amigos", ru = "Мои друзья", tw = "我的好友") + "  🟢 ${friends.count { it.online }}",
                    fontWeight = FontWeight.Bold, color = Ui.text,
                )
                // 🎁 하루 한 번 친구에게 점수 선물 (친구에게 적립, 내 점수는 그대로)
                val pts = social?.giftPoints ?: OnlineRepository.GIFT_POINTS
                val giftLeft = friends.count { !it.giftedToday }
                if (friends.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("🎁 하루 한 번 친구에게 +${pts}점 (친구에게 적립)", "🎁 Once a day, give each friend +$pts pts (goes to them)",
                                zh = "🎁 每天可给每位好友 +${pts} 分（加给好友）", es = "🎁 Una vez al día, regala +$pts pts a cada amigo", ja = "🎁 1日1回、友だちに+${pts}点（友だちに加算）", th = "🎁 วันละครั้ง ให้เพื่อนแต่ละคน +${pts} แต้ม (เข้าที่เพื่อน)", vi = "🎁 Mỗi ngày một lần, tặng mỗi bạn +${pts} điểm (vào tài khoản của họ)", id = "🎁 Sekali sehari, beri tiap teman +${pts} poin (masuk ke mereka)", hi = "🎁 दिन में एक बार हर दोस्त को +${pts} अंक दें (उन्हें मिलते हैं)", ar = "🎁 مرة يوميًا، أهدِ كل صديق +${pts} نقطة (تذهب إليه)", fr = "🎁 Une fois par jour, offre +${pts} pts à chaque ami (ça va chez lui)", de = "🎁 Einmal am Tag jedem Freund +${pts} Pkt schenken (gehen an ihn)", pt = "🎁 Uma vez por dia, dê +${pts} pts para cada amigo (vai para ele)", ru = "🎁 Раз в день дарите каждому другу +${pts} очк. (они уходят ему)", tw = "🎁 每天可給每位好友 +${pts} 分（加給好友）"),
                            fontSize = 12.sp, color = Ui.text.copy(alpha = 0.75f), modifier = Modifier.weight(1f), lineHeight = 15.sp,
                        )
                        Spacer(Modifier.width(6.dp))
                        Pill(tr("모두 주기 ($giftLeft)", "Gift all ($giftLeft)", zh = "全部赠送 ($giftLeft)", es = "Regalar a todos ($giftLeft)", ja = "全員に ($giftLeft)", th = "ให้ทั้งหมด (${giftLeft})", vi = "Tặng tất cả (${giftLeft})", id = "Beri semua (${giftLeft})", hi = "सबको दें (${giftLeft})", ar = "أهدِ الجميع (${giftLeft})", fr = "Tout offrir (${giftLeft})", de = "Allen schenken (${giftLeft})", pt = "Dar para todos (${giftLeft})", ru = "Подарить всем (${giftLeft})", tw = "全部贈送 (${giftLeft})"),
                            enabled = giftLeft > 0 && !ui.socialBusy, color = Ui.gold.copy(red = 0.9f, green = 0.6f, blue = 0.1f)) { vm.giftAllFriends() }
                    }
                }
                if (friends.isEmpty()) {
                    Text(
                        tr("아직 친구가 없어요. 최근 대전 상대에게 +친구를 누르거나 닉네임으로 찾아보세요",
                            "No friends yet. Tap +Friend on a recent opponent or search by nickname",
                            zh = "还没有好友。在最近对手旁点 +好友，或按昵称查找", es = "Aún no tienes amigos. Toca +Amigo en un rival reciente o busca por apodo",
                            ja = "まだ友だちがいません。最近の対戦相手の +友だち か、ニックネーム検索で追加しよう", th = "ยังไม่มีเพื่อน แตะ +เพื่อน ที่คู่แข่งล่าสุดหรือค้นหาด้วยชื่อเล่น", vi = "Chưa có bạn nào. Nhấn +Bạn ở đối thủ gần đây hoặc tìm theo biệt danh", id = "Belum punya teman. Ketuk +Teman di lawan terbaru atau cari lewat nama panggilan", hi = "अभी कोई दोस्त नहीं। हाल के विरोधी पर +दोस्त दबाएँ या निकनेम से खोजें", ar = "لا أصدقاء بعد. اضغط +صديق على خصم حديث أو ابحث بالاسم المستعار", fr = "Pas encore d’amis. Touche +Ami sur un adversaire récent ou cherche par pseudo", de = "Noch keine Freunde. Tippe bei einem letzten Gegner auf +Freund oder suche nach Spitznamen", pt = "Nenhum amigo ainda. Toque em +Amigo num rival recente ou busque por apelido", ru = "Друзей пока нет. Нажмите +Друг у недавнего соперника или найдите по нику", tw = "還沒有好友。在最近對手旁點 +好友，或按暱稱查找"),
                        fontSize = 12.sp, color = Ui.text.copy(alpha = 0.6f),
                    )
                }
                friends.forEach { p ->
                    PersonRow(
                        p,
                        sub = if (p.giftedMeToday) tr("💝 나에게 +$pts", "💝 gave you +$pts", zh = "💝 送你 +$pts", es = "💝 te dio +$pts", ja = "💝 自分に+$pts", th = "💝 ให้คุณ +${pts}", vi = "💝 tặng bạn +${pts}", id = "💝 memberimu +${pts}", hi = "💝 ने आपको +${pts} दिए", ar = "💝 أهداك +${pts}", fr = "💝 t’a offert +${pts}", de = "💝 hat dir +${pts} geschenkt", pt = "💝 te deu +${pts}", ru = "💝 подарил вам +${pts}", tw = "💝 送你 +${pts}") else null,
                        subColor = Ui.primaryDark,
                        showSeen = true,
                    ) {
                        Pill(if (p.giftedToday) "🎁 ✓" else "🎁 +$pts", enabled = !p.giftedToday && !ui.socialBusy, color = Color(0xFFE59A1A)) { vm.giftFriend(p) }
                        Pill(battleLabel(), enabled = p.online) { onDismiss(); vm.challenge(p) }
                        PlayerActionsMenu(
                            vm, p.uid, p.name,
                            extra = listOf(ExtraAction(tr("친구 끊기", "Remove friend", zh = "删除好友", es = "Eliminar amigo", ja = "友だち解除", th = "ลบเพื่อน", vi = "Hủy kết bạn", id = "Hapus teman", hi = "दोस्त हटाएँ", ar = "إزالة الصديق", fr = "Retirer l’ami", de = "Freund entfernen", pt = "Remover amigo", ru = "Удалить из друзей", tw = "刪除好友")) { removing = p }),
                        )
                    }
                }
                // 🚫 차단한 사람 (해제 가능)
                val blockedList = social?.blocked.orEmpty()
                if (blockedList.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(tr("🚫 차단한 플레이어", "🚫 Blocked players", zh = "🚫 已屏蔽的玩家", hi = "🚫 ब्लॉक किए खिलाड़ी", es = "🚫 Jugadores bloqueados", fr = "🚫 Joueurs bloqués", ar = "🚫 اللاعبون المحظورون", de = "🚫 Blockierte Spieler", pt = "🚫 Jogadores bloqueados", ru = "🚫 Заблокированные", ja = "🚫 ブロックしたプレイヤー", th = "🚫 ผู้เล่นที่บล็อก", vi = "🚫 Người chơi đã chặn", id = "🚫 Pemain diblokir", tw = "🚫 已封鎖的玩家"), fontWeight = FontWeight.Bold, color = Ui.text)
                    blockedList.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(p.name, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Pill(tr("차단 해제", "Unblock", zh = "解除屏蔽", es = "Desbloquear", fr = "Débloquer", de = "Aufheben", pt = "Desbloquear", ru = "Разблокировать", ja = "解除", th = "ปลดบล็อก", vi = "Bỏ chặn", id = "Buka blokir", hi = "अनब्लॉक", ar = "إلغاء الحظر", tw = "解除封鎖"),
                                enabled = !ui.socialBusy, color = offline) { vm.unblockPlayer(p.uid) }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    tr("친구는 ${OnlineRepository.MAX_FRIENDS}명까지 · 🟢 온라인 친구에게만 대전을 신청할 수 있어요 (앱을 켜 둔 친구)",
                        "Up to ${OnlineRepository.MAX_FRIENDS} friends · You can only challenge 🟢 online friends (app open)",
                        zh = "最多 ${OnlineRepository.MAX_FRIENDS} 位好友 · 只能向 🟢 在线好友发起对战", es = "Hasta ${OnlineRepository.MAX_FRIENDS} amigos · Solo puedes retar a amigos 🟢 en línea",
                        ja = "友だちは${OnlineRepository.MAX_FRIENDS}人まで · 🟢 オンラインの友だちにだけ対戦を申し込めます", th = "เพื่อนได้สูงสุด ${OnlineRepository.MAX_FRIENDS} คน · ท้าได้เฉพาะเพื่อนที่ 🟢 ออนไลน์ (เปิดแอปอยู่)", vi = "Tối đa ${OnlineRepository.MAX_FRIENDS} bạn · Chỉ thách đấu được bạn 🟢 đang online (đang mở app)", id = "Maks ${OnlineRepository.MAX_FRIENDS} teman · Hanya bisa menantang teman yang 🟢 online (aplikasi terbuka)", hi = "अधिकतम ${OnlineRepository.MAX_FRIENDS} दोस्त · सिर्फ़ 🟢 ऑनलाइन दोस्तों (ऐप खुला हो) को चुनौती दे सकते हैं", ar = "حتى ${OnlineRepository.MAX_FRIENDS} أصدقاء · يمكنك تحدي 🟢 الأصدقاء المتصلين فقط (التطبيق مفتوح)", fr = "Jusqu’à ${OnlineRepository.MAX_FRIENDS} amis · Tu ne peux défier que les amis 🟢 en ligne (app ouverte)", de = "Bis zu ${OnlineRepository.MAX_FRIENDS} Freunde · Herausfordern kannst du nur 🟢 Online-Freunde (App offen)", pt = "Até ${OnlineRepository.MAX_FRIENDS} amigos · Só dá para desafiar amigos 🟢 online (app aberto)", ru = "До ${OnlineRepository.MAX_FRIENDS} друзей · Вызывать можно только 🟢 друзей в сети (приложение открыто)", tw = "最多 ${OnlineRepository.MAX_FRIENDS} 位好友 · 只能向 🟢 線上好友發起對戰"),
                    fontSize = 11.sp, color = Ui.text.copy(alpha = 0.55f), lineHeight = 15.sp,
                )
            }
        }
    }
}

/** 🎁 친구가 포인트를 줬어요 팝업 (여러 명이 줬어도 하나로 모아서) */
@Composable
fun GiftPopup(gifts: List<PendingGift>, busy: Boolean, onClaim: () -> Unit, onClose: () -> Unit, onTurnOff: () -> Unit) {
    val total = gifts.sumOf { it.points }
    val who = gifts.first().name.let { first ->
        if (gifts.size == 1) tr("${first}님이", "$first", zh = first, hi = first, es = first, fr = first, ar = first, de = first, pt = first, ru = first, ja = "${first}さんが", th = first, vi = first, id = first)
        else tr("${first}님 외 ${gifts.size - 1}명이", "$first and ${gifts.size - 1} more", zh = "$first 等 ${gifts.size} 人", es = "$first y ${gifts.size - 1} más", ja = "${first}さんほか${gifts.size - 1}人が", th = "${first} และอีก ${gifts.size - 1} คน", vi = "${first} và ${gifts.size - 1} người khác", id = "${first} dan ${gifts.size - 1} lainnya", hi = "${first} और ${gifts.size - 1} अन्य", ar = "${first} و${gifts.size - 1} آخرون", fr = "${first} et ${gifts.size - 1} autres", de = "${first} und ${gifts.size - 1} weitere", pt = "${first} e mais ${gifts.size - 1}", ru = "${first} и ещё ${gifts.size - 1}", tw = "${first} 等 ${gifts.size} 人")
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(tr("🎁 친구가 포인트를 줬어요!", "🎁 Friends sent you points!", zh = "🎁 好友送你积分了！", es = "🎁 ¡Tus amigos te enviaron puntos!", ja = "🎁 友だちがポイントをくれました！", th = "🎁 เพื่อนส่งแต้มมาให้!", vi = "🎁 Bạn bè gửi điểm cho bạn!", id = "🎁 Teman mengirimimu poin!", hi = "🎁 दोस्तों ने आपको अंक भेजे!", ar = "🎁 أرسل لك أصدقاؤك نقاطًا!", fr = "🎁 Tes amis t’ont envoyé des points !", de = "🎁 Freunde haben dir Punkte geschickt!", pt = "🎁 Seus amigos mandaram pontos!", ru = "🎁 Друзья прислали вам очки!", tw = "🎁 好友送你積分了！"), fontWeight = FontWeight.Black) },
        text = {
            Column {
                Text(
                    tr("$who +${total}점을 줬어요\n어서 받으러 가요!", "$who sent you +$total pts.\nGo grab them!",
                        zh = "$who 送了你 +$total 分\n快去领取吧！", es = "$who te enviaron +$total pts.\n¡Ve a recogerlos!", ja = "${who}+${total}点をくれました\nさっそく受け取ろう！", th = "${who} ส่ง +${total} แต้มให้คุณ\nไปรับเลย!", vi = "${who} đã gửi bạn +${total} điểm.\nNhận ngay nào!", id = "${who} mengirimimu +${total} poin.\nAyo ambil!", hi = "${who} ने आपको +${total} अंक भेजे।\nजाकर ले लीजिए!", ar = "أرسل لك ${who} +${total} نقطة.\nاذهب واستلمها!", fr = "${who} t’a envoyé +${total} pts.\nVa les récupérer !", de = "${who} hat dir +${total} Pkt geschickt.\nHol sie dir!", pt = "${who} te mandou +${total} pts.\nVai lá pegar!", ru = "${who} прислал вам +${total} очк.\nЗаберите их!", tw = "${who} 送了你 +${total} 分\n快去領取吧！"),
                    fontSize = 16.sp, lineHeight = 22.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("팝업 그만 보기 (친구 목록에서 다시 켤 수 있어요)", "Don't show this popup (turn it back on in Friends)",
                        zh = "不再弹出（可在好友列表重新开启）", es = "No mostrar más (actívalo en Amigos)", ja = "ポップアップを表示しない（友だち画面で戻せます）", th = "ไม่ต้องแสดงป๊อปอัปนี้ (เปิดใหม่ได้ที่เพื่อน)", vi = "Không hiện popup này (bật lại trong Bạn bè)", id = "Jangan tampilkan popup ini (nyalakan lagi di Teman)", hi = "यह पॉपअप न दिखाएँ (दोस्त में फिर से चालू करें)", ar = "لا تُظهر هذه النافذة (أعد تشغيلها من الأصدقاء)", fr = "Ne plus afficher cette fenêtre (réactivable dans Amis)", de = "Dieses Popup nicht mehr zeigen (unter Freunde wieder einschalten)", pt = "Não mostrar esta janela (reative em Amigos)", ru = "Больше не показывать (включить снова в «Друзьях»)", tw = "不再彈出（可在好友列表重新開啟）"),
                    fontSize = 12.sp, color = Ui.text.copy(alpha = 0.6f), modifier = Modifier.clickable(onClick = onTurnOff),
                )
            }
        },
        confirmButton = { TextButton(onClick = onClaim, enabled = !busy) { Text(tr("받기", "Claim", zh = "领取", es = "Recibir", ja = "受け取る", th = "รับ", vi = "Nhận", id = "Ambil", hi = "लें", ar = "استلم", fr = "Prendre", de = "Holen", pt = "Pegar", ru = "Забрать", tw = "領取"), fontWeight = FontWeight.Black) } },
        dismissButton = { TextButton(onClick = onClose) { Text(tr("나중에", "Later", zh = "稍后", es = "Luego", ja = "あとで", th = "ไว้ทีหลัง", vi = "Để sau", id = "Nanti", hi = "बाद में", ar = "لاحقًا", fr = "Plus tard", de = "Später", pt = "Depois", ru = "Позже", tw = "稍後")) } },
    )
}

/** ⚔️ 받은 대전 요청 팝업 (남은 시간이 지나면 저절로 사라짐) */
@Composable
fun ChallengePopup(c: IncomingChallenge, onAccept: () -> Unit, onDecline: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(c.code) {
        com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.MATCH)
        while (true) { delay(500); now = System.currentTimeMillis() }
    }
    val left = ((c.expiresAt - now) / 1000).coerceAtLeast(0)
    if (left <= 0) return
    AlertDialog(
        onDismissRequest = {},
        title = { Text(tr("⚔️ 대전 요청!", "⚔️ Battle request!", zh = "⚔️ 对战请求！", es = "⚔️ ¡Desafío!", ja = "⚔️ 対戦の申し込み！", th = "⚔️ คำท้าแข่ง!", vi = "⚔️ Lời thách đấu!", id = "⚔️ Tantangan tanding!", hi = "⚔️ मुकाबला अनुरोध!", ar = "⚔️ طلب مباراة!", fr = "⚔️ Demande de combat !", de = "⚔️ Duellanfrage!", pt = "⚔️ Pedido de batalha!", ru = "⚔️ Вызов на бой!", tw = "⚔️ 對戰請求！"), fontWeight = FontWeight.Black) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    tr("${c.fromName}님이 1:1 대전을 신청했어요", "${c.fromName} wants a 1:1 battle", zh = "${c.fromName} 向你发起 1:1 对战", es = "${c.fromName} te reta a un 1:1", ja = "${c.fromName}さんが1対1の対戦を申し込みました", th = "${c.fromName} อยากแข่ง 1:1", vi = "${c.fromName} muốn đấu 1:1", id = "${c.fromName} ingin tanding 1:1", hi = "${c.fromName} 1:1 मुकाबला चाहते हैं", ar = "${c.fromName} يريد مباراة 1:1", fr = "${c.fromName} veut un combat 1:1", de = "${c.fromName} will ein 1:1-Duell", pt = "${c.fromName} quer uma batalha 1:1", ru = "${c.fromName} вызывает вас на бой 1:1", tw = "${c.fromName} 向你發起 1:1 對戰"),
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = Ui.text,
                )
                c.fromScore?.let { s ->
                    Spacer(Modifier.height(6.dp))
                    RankBadge(s)
                }
                Spacer(Modifier.height(8.dp))
                Text("⏱ ${left}" + tr("초", "s", zh = "秒", ja = "秒", th = "วิ", vi = "s", id = "dtk", hi = "से", ar = "ث", es = "s", fr = " s", de = " s", pt = " s", ru = " с", tw = "秒"), color = if (left <= 10) Ui.danger else Ui.accent, fontWeight = FontWeight.Black, fontSize = 18.sp)
                Text(
                    tr("승리 +${OnlineRepository.FRIEND_WIN_POINTS} · 패배 -${OnlineRepository.FRIEND_LOSE_POINTS}", "Win +${OnlineRepository.FRIEND_WIN_POINTS} · Lose -${OnlineRepository.FRIEND_LOSE_POINTS}", th = "ชนะ +${OnlineRepository.FRIEND_WIN_POINTS} · แพ้ -${OnlineRepository.FRIEND_LOSE_POINTS}", vi = "Thắng +${OnlineRepository.FRIEND_WIN_POINTS} · Thua -${OnlineRepository.FRIEND_LOSE_POINTS}", id = "Menang +${OnlineRepository.FRIEND_WIN_POINTS} · Kalah -${OnlineRepository.FRIEND_LOSE_POINTS}", hi = "जीत +${OnlineRepository.FRIEND_WIN_POINTS} · हार -${OnlineRepository.FRIEND_LOSE_POINTS}", ar = "فوز +${OnlineRepository.FRIEND_WIN_POINTS} · خسارة -${OnlineRepository.FRIEND_LOSE_POINTS}", zh = "胜 +${OnlineRepository.FRIEND_WIN_POINTS} · 负 -${OnlineRepository.FRIEND_LOSE_POINTS}", es = "Gana +${OnlineRepository.FRIEND_WIN_POINTS} · Pierde -${OnlineRepository.FRIEND_LOSE_POINTS}", fr = "Victoire +${OnlineRepository.FRIEND_WIN_POINTS} · Défaite -${OnlineRepository.FRIEND_LOSE_POINTS}", de = "Sieg +${OnlineRepository.FRIEND_WIN_POINTS} · Niederlage -${OnlineRepository.FRIEND_LOSE_POINTS}", pt = "Vitória +${OnlineRepository.FRIEND_WIN_POINTS} · Derrota -${OnlineRepository.FRIEND_LOSE_POINTS}", ru = "Победа +${OnlineRepository.FRIEND_WIN_POINTS} · Поражение -${OnlineRepository.FRIEND_LOSE_POINTS}", ja = "勝ち +${OnlineRepository.FRIEND_WIN_POINTS} · 負け -${OnlineRepository.FRIEND_LOSE_POINTS}", tw = "勝 +${OnlineRepository.FRIEND_WIN_POINTS} · 負 -${OnlineRepository.FRIEND_LOSE_POINTS}"),
                    fontSize = 12.sp, color = Ui.text.copy(alpha = 0.6f),
                )
            }
        },
        confirmButton = {
            Button(onClick = onAccept, shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Ui.accent)) {
                Text(tr("수락", "Accept", zh = "接受", es = "Aceptar", ja = "受ける", th = "ยอมรับ", vi = "Chấp nhận", id = "Terima", hi = "स्वीकार करें", ar = "قبول", fr = "Accepter", de = "Annehmen", pt = "Aceitar", ru = "Принять", tw = "接受"), fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDecline, shape = RoundedCornerShape(18.dp)) {
                Text(tr("거절", "Decline", zh = "拒绝", es = "Rechazar", ja = "断る", th = "ปฏิเสธ", vi = "Từ chối", id = "Tolak", hi = "ठुकराएँ", ar = "رفض", fr = "Refuser", de = "Ablehnen", pt = "Recusar", ru = "Отклонить", tw = "拒絕"), color = Ui.text)
            }
        },
    )
}
