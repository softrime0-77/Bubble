package com.bubble.game.ui

// 🚩 신고 · 🚫 차단 (사용자 생성 콘텐츠 = 닉네임)
// 서버: functions/src/index.ts reportPlayer · blockPlayer · unblockPlayer (아이폰 Moderation.swift와 같은 기능)
// 차단하면 친구·요청이 끊기고, 서로 친구 요청·대전 요청을 못 보내고, 랜덤 매칭에서 만나지 않음.
// 랭킹·최근 대전에서는 차단한 사람의 닉네임을 가림.

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bubble.game.data.Social
import com.bubble.game.i18n.tr

/** 신고 사유 (서버 social.ts REPORT_REASONS와 같아야 함) */
enum class ReportReason(val id: String) {
    NAME("name"), CHEAT("cheat"), ABUSE("abuse"), OTHER("other");

    val label: String
        get() = when (this) {
            NAME -> tr("부적절한 닉네임", "Inappropriate nickname", zh = "不当昵称", es = "Apodo inapropiado", fr = "Pseudo inapproprié",
                de = "Unangemessener Spitzname", pt = "Apelido impróprio", ru = "Неприемлемый ник", ja = "不適切なニックネーム", th = "ชื่อเล่นไม่เหมาะสม", vi = "Biệt danh không phù hợp", id = "Nama panggilan tidak pantas", hi = "अनुचित निकनेम", ar = "اسم مستعار غير لائق", tw = "不當暱稱")
            CHEAT -> tr("부정행위 · 고의 지연", "Cheating or stalling", zh = "作弊或故意拖延", es = "Trampas o retrasos", fr = "Triche ou obstruction",
                de = "Schummeln oder Verzögern", pt = "Trapaça ou enrolação", ru = "Жульничество или затягивание", ja = "不正行為・故意の遅延", th = "โกงหรือถ่วงเวลา", vi = "Gian lận hoặc câu giờ", id = "Curang atau mengulur waktu", hi = "धोखाधड़ी या जानबूझकर देर करना", ar = "غش أو مماطلة", tw = "作弊或故意拖延")
            ABUSE -> tr("괴롭힘 · 스팸", "Harassment or spam", zh = "骚扰或垃圾信息", es = "Acoso o spam", fr = "Harcèlement ou spam",
                de = "Belästigung oder Spam", pt = "Assédio ou spam", ru = "Травля или спам", ja = "嫌がらせ・スパム", th = "ก่อกวนหรือสแปม", vi = "Quấy rối hoặc spam", id = "Pelecehan atau spam", hi = "परेशान करना या स्पैम", ar = "مضايقة أو رسائل مزعجة", tw = "騷擾或垃圾訊息")
            OTHER -> tr("기타", "Other", zh = "其他", es = "Otro", fr = "Autre", de = "Sonstiges", pt = "Outro", ru = "Другое", ja = "その他", th = "อื่นๆ", vi = "Khác", id = "Lainnya", hi = "अन्य", ar = "أخرى", tw = "其他")
        }
}

/** 내가 차단한 사람들 (친구 목록을 불러올 때마다 갱신). 랭킹처럼 ViewModel이 없는 화면에서도 이름을 가리려고 전역으로 둠 */
object Blocked {
    var ids by mutableStateOf<Set<String>>(emptySet())
        private set

    fun set(s: Social) {
        ids = s.blocked.map { it.uid }.toSet()
    }

    /** 남에게 보여줄 닉네임: 차단한 사람이면 가림 */
    fun shown(uid: String, name: String): String = if (uid in ids) blockedName() else name

    fun blockedName() = tr("🚫 차단한 플레이어", "🚫 Blocked player", zh = "🚫 已屏蔽的玩家", es = "🚫 Jugador bloqueado", fr = "🚫 Joueur bloqué",
        de = "🚫 Blockierter Spieler", pt = "🚫 Jogador bloqueado", ru = "🚫 Заблокированный игрок", ja = "🚫 ブロックしたプレイヤー", th = "🚫 ผู้เล่นที่บล็อก", vi = "🚫 Người chơi đã chặn", id = "🚫 Pemain diblokir", hi = "🚫 ब्लॉक किया खिलाड़ी", ar = "🚫 لاعب محظور", tw = "🚫 已封鎖的玩家")
}

private fun reportText() = tr("🚩 신고하기", "🚩 Report", zh = "🚩 举报", es = "🚩 Denunciar", fr = "🚩 Signaler", de = "🚩 Melden", pt = "🚩 Denunciar", ru = "🚩 Пожаловаться", ja = "🚩 通報する", th = "🚩 รายงาน", vi = "🚩 Báo cáo", id = "🚩 Laporkan", hi = "🚩 रिपोर्ट", ar = "🚩 إبلاغ", tw = "🚩 檢舉")
private fun blockText() = tr("🚫 차단하기", "🚫 Block", zh = "🚫 屏蔽", es = "🚫 Bloquear", fr = "🚫 Bloquer", de = "🚫 Blockieren", pt = "🚫 Bloquear", ru = "🚫 Заблокировать", ja = "🚫 ブロックする", th = "🚫 บล็อก", vi = "🚫 Chặn", id = "🚫 Blokir", hi = "🚫 ब्लॉक", ar = "🚫 حظر", tw = "🚫 封鎖")
private fun unblockText() = tr("차단 해제", "Unblock", zh = "解除屏蔽", es = "Desbloquear", fr = "Débloquer", de = "Blockierung aufheben", pt = "Desbloquear", ru = "Разблокировать", ja = "ブロック解除", th = "ปลดบล็อก", vi = "Bỏ chặn", id = "Buka blokir", hi = "अनब्लॉक", ar = "إلغاء الحظر", tw = "解除封鎖")
private fun cancelText() = tr("취소", "Cancel", zh = "取消", es = "Cancelar", fr = "Annuler", de = "Abbrechen", pt = "Cancelar", ru = "Отмена", ja = "キャンセル", th = "ยกเลิก", vi = "Hủy", id = "Batal", hi = "रद्द करें", ar = "إلغاء", tw = "取消")

/** 메뉴에 더 넣을 항목 (예: 친구 끊기) */
data class ExtraAction(val label: String, val onClick: () -> Unit)

/**
 * 다른 플레이어 옆의 ⋯ 메뉴: (추가 항목) · 🚩 신고 · 🚫 차단. 신고는 사유를 고르고, 차단은 한 번 더 확인.
 * [label]을 주면 ⋯ 대신 그 글자를 누름 (랭킹 카드의 "🚩 신고 · 🚫 차단")
 */
@Composable
fun PlayerActionsMenu(
    vm: AppViewModel,
    uid: String,
    name: String,
    gameId: String? = null,
    label: String = "⋯",
    extra: List<ExtraAction> = emptyList(),
    onBlocked: () -> Unit = {},
) {
    var open by remember { mutableStateOf(false) }
    var reporting by remember { mutableStateOf(false) }
    var confirmBlock by remember { mutableStateOf(false) }
    val blocked = uid in Blocked.ids

    Box {
        Text(
            label,
            fontSize = if (label == "⋯") 20.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = Ui.text.copy(alpha = 0.6f),
            modifier = Modifier.clickable { open = true }.padding(horizontal = 6.dp, vertical = 2.dp),
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            extra.forEach { a -> DropdownMenuItem(text = { Text(a.label) }, onClick = { open = false; a.onClick() }) }
            DropdownMenuItem(text = { Text(reportText()) }, onClick = { open = false; reporting = true })
            if (blocked) {
                DropdownMenuItem(text = { Text(unblockText()) }, onClick = { open = false; vm.unblockPlayer(uid) })
            } else {
                DropdownMenuItem(text = { Text(blockText(), color = Ui.danger) }, onClick = { open = false; confirmBlock = true })
            }
        }
    }

    if (reporting) {
        AlertDialog(
            onDismissRequest = { reporting = false },
            title = { Text(tr("🚩 $name 신고", "🚩 Report $name", zh = "🚩 举报 $name", es = "🚩 Denunciar a $name", fr = "🚩 Signaler $name", de = "🚩 $name melden",
                pt = "🚩 Denunciar $name", ru = "🚩 Жалоба на $name", ja = "🚩 ${name}を通報", th = "🚩 รายงาน ${name}", vi = "🚩 Báo cáo ${name}", id = "🚩 Laporkan ${name}", hi = "🚩 ${name} की रिपोर्ट करें", ar = "🚩 الإبلاغ عن ${name}", tw = "🚩 檢舉 ${name}"), fontWeight = FontWeight.Black) },
            text = {
                Column {
                    Text(tr("이유를 골라 주세요", "Choose a reason", zh = "请选择原因", es = "Elige un motivo", fr = "Choisis un motif", de = "Grund wählen",
                        pt = "Escolha o motivo", ru = "Выберите причину", ja = "理由を選んでください", th = "เลือกเหตุผล", vi = "Chọn lý do", id = "Pilih alasan", hi = "कारण चुनें", ar = "اختر السبب", tw = "請選擇原因"), fontSize = 13.sp, color = Ui.text.copy(alpha = 0.7f))
                    ReportReason.entries.forEach { r ->
                        Text(
                            r.label, fontSize = 16.sp, color = Ui.text,
                            modifier = Modifier.fillMaxWidth().clickable { reporting = false; vm.reportPlayer(uid, r, gameId) }.padding(vertical = 10.dp),
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { reporting = false }) { Text(cancelText()) } },
        )
    }

    if (confirmBlock) {
        AlertDialog(
            onDismissRequest = { confirmBlock = false },
            title = { Text(tr("${name}님을 차단할까요?", "Block $name?", zh = "屏蔽 $name？", es = "¿Bloquear a $name?", fr = "Bloquer $name ?", de = "$name blockieren?",
                pt = "Bloquear $name?", ru = "Заблокировать $name?", ja = "${name}さんをブロックしますか？", th = "บล็อก ${name} ไหม?", vi = "Chặn ${name}?", id = "Blokir ${name}?", hi = "${name} को ब्लॉक करें?", ar = "حظر ${name}؟", tw = "封鎖 ${name}？"), fontWeight = FontWeight.Black) },
            text = {
                Text(tr("친구에서 지워지고, 서로 친구 요청·대전 요청을 보낼 수 없고, 랜덤 매칭에서도 만나지 않아요. 랭킹에서는 닉네임이 가려져요.",
                    "They'll be removed from friends, neither of you can send friend or battle requests, and you won't be matched. Their nickname is hidden in rankings.",
                    zh = "将从好友中移除，双方无法发送好友或对战请求，也不会被随机匹配。排行榜中将隐藏其昵称。",
                    es = "Se eliminará de tus amigos, no podréis enviaros solicitudes ni os emparejaremos. Su apodo se ocultará en el ranking.",
                    fr = "Il sera retiré de tes amis, aucune demande ne pourra être envoyée et vous ne serez plus mis en relation. Son pseudo sera masqué dans le classement.",
                    de = "Er wird aus deinen Freunden entfernt, ihr könnt euch keine Anfragen senden und werdet nicht gematcht. Sein Spitzname wird in der Rangliste ausgeblendet.",
                    pt = "Ele sai dos amigos, ninguém pode enviar pedidos e vocês não serão pareados. O apelido fica oculto no ranking.",
                    ru = "Игрок будет удалён из друзей, вы не сможете отправлять друг другу заявки и не встретитесь в матчах. Его ник скроется в рейтинге.",
                    ja = "友だちから外れ、お互いに申請できず、ランダムマッチでも当たりません。ランキングではニックネームが隠れます。", th = "เขาจะถูกลบจากเพื่อน ทั้งสองฝ่ายส่งคำขอเป็นเพื่อนหรือท้าแข่งไม่ได้ และจะไม่ถูกจับคู่กัน ชื่อเล่นของเขาจะถูกซ่อนในอันดับ", vi = "Họ sẽ bị xóa khỏi bạn bè, hai bên không thể gửi lời mời kết bạn hay thách đấu, và sẽ không bị ghép trận. Biệt danh của họ bị ẩn trên bảng xếp hạng.", id = "Dia akan dihapus dari teman, kalian tak bisa saling kirim permintaan teman atau tantangan, dan tak akan dipasangkan. Nama panggilannya disembunyikan di peringkat.", hi = "वे दोस्तों से हट जाएँगे, आप दोनों एक-दूसरे को दोस्ती या मुकाबले का अनुरोध नहीं भेज सकेंगे, और आपका मैच नहीं होगा। रैंकिंग में उनका निकनेम छिप जाएगा।", ar = "سيُزال من الأصدقاء، ولن يتمكن أي منكما من إرسال طلبات صداقة أو معارك، ولن تتم مطابقتكما. وسيُخفى اسمه المستعار في الترتيب.", tw = "將從好友中移除，雙方無法發送好友或對戰請求，也不會被隨機配對。排行榜中將隱藏其暱稱。"))
            },
            confirmButton = {
                TextButton(onClick = { confirmBlock = false; vm.blockPlayer(uid, name); onBlocked() }) {
                    Text(tr("차단", "Block", zh = "屏蔽", es = "Bloquear", fr = "Bloquer", de = "Blockieren", pt = "Bloquear", ru = "Заблокировать", ja = "ブロック", th = "บล็อก", vi = "Chặn", id = "Blokir", hi = "ब्लॉक", ar = "حظر", tw = "封鎖"),
                        color = Ui.danger, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = { TextButton(onClick = { confirmBlock = false }) { Text(cancelText()) } },
        )
    }
}
