package com.bubble.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bubble.game.i18n.tr
import kotlinx.coroutines.delay

/** 👋 대전 중에 보낼 수 있는 이모지 (서버 규칙: 0~3). 순서 = 번호이므로 바꾸지 말 것 (iOS Emote와 같음) */
enum class Emote(val emoji: String) {
    HI("👋"),
    HURRY("⏰"),
    NICE("👍"),
    YIKES("😱"),
    ;

    val label: String
        get() = when (this) {
            HI -> tr("안녕!", "Hi!", zh = "你好！", hi = "नमस्ते!", es = "¡Hola!", fr = "Salut !", ar = "مرحبًا!", de = "Hallo!", pt = "Oi!", ru = "Привет!", ja = "やあ！", th = "หวัดดี!", vi = "Xin chào!", id = "Hai!", tw = "你好！")
            HURRY -> tr("빨리빨리~", "Hurry up~", zh = "快点快点~", hi = "जल्दी करो~", es = "¡Date prisa~!", fr = "Vite, vite~", ar = "أسرع~", de = "Schneller~", pt = "Anda logo~", ru = "Быстрее~", ja = "はやくはやく~", th = "เร็วๆ หน่อย~", vi = "Nhanh lên~", id = "Ayo cepat~", tw = "快點快點~")
            NICE -> tr("나이스!", "Nice!", zh = "漂亮！", hi = "बढ़िया!", es = "¡Bien!", fr = "Bien joué !", ar = "رائع!", de = "Stark!", pt = "Boa!", ru = "Отлично!", ja = "ナイス！", th = "เยี่ยม!", vi = "Hay quá!", id = "Mantap!", tw = "漂亮！")
            YIKES -> tr("으악!", "Yikes!", zh = "啊啊！", hi = "अरे बाप रे!", es = "¡Ay no!", fr = "Aïe !", ar = "يا إلهي!", de = "Oh nein!", pt = "Ai não!", ru = "Ой-ой!", ja = "うわっ！", th = "ว้าย!", vi = "Úi trời!", id = "Waduh!", tw = "啊啊！")
        }

    companion object {
        /** 보낸 뒤 다시 보낼 수 있을 때까지 (firestore.rules와 같음) */
        const val COOLDOWN_MS = 3_000L
        /** 말풍선이 떠 있는 시간 */
        const val SHOW_MS = 2_600L
        fun of(i: Int): Emote? = entries.getOrNull(i)
    }
}

/** 화면에 띄울 이모지 한 번 (key가 바뀌면 다시 뿅) */
data class EmoteShow(val emote: Emote, val key: Long)

/** 이름표 옆에 뿅 하고 떴다가 사라지는 말풍선 */
@Composable
fun EmoteBubble(show: EmoteShow?, mine: Boolean, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    val wiggle = remember { Animatable(0f) }
    LaunchedEffect(show?.key) {
        if (show == null) { visible = false; return@LaunchedEffect }
        visible = true
        wiggle.snapTo(1f)
        wiggle.animateTo(0f, spring(dampingRatio = 0.25f, stiffness = Spring.StiffnessLow))
        delay(Emote.SHOW_MS)
        visible = false
    }
    AnimatedVisibility(
        visible && show != null,
        modifier = modifier,
        enter = scaleIn(spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)) + fadeIn(),
        exit = scaleOut(tween(180)) + fadeOut(tween(180)),
    ) {
        val e = show?.emote ?: return@AnimatedVisibility
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .background(Color.White, RoundedCornerShape(16.dp))
                .border(2.dp, if (mine) Ui.primary else Ui.accent, RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(e.emoji, fontSize = 20.sp, modifier = Modifier.graphicsLayer { rotationZ = wiggle.value * 18f })
            Spacer(Modifier.width(4.dp))
            Text(e.label, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Ui.text, maxLines = 1)
        }
    }
}

/** 💬 버튼: 누르면 이모지 4개 + 상대 이모지 끄기 */
@Composable
fun EmoteButton(
    myTurn: Boolean,
    muted: Boolean,
    onSend: (Emote) -> Unit,
    onToggleMute: () -> Unit,
    /** 🎓 튜토리얼: 이 이모지를 반짝여 눌러 보게 함 (💬 버튼도 같이 통통) */
    highlight: Emote? = null,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    // 보낸 뒤 3초 동안은 흐리게 (도배 방지)
    var coolUntil by remember { mutableStateOf(0L) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(coolUntil) {
        while (System.currentTimeMillis() < coolUntil) { delay(200); now = System.currentTimeMillis() }
        now = System.currentTimeMillis()
    }
    val cooling = now < coolUntil
    // 🎓 안내 중이면 💬 버튼과 고를 이모지가 통통 반짝
    val pulse by androidx.compose.animation.core.rememberInfiniteTransition(label = "emoteHint").animateFloat(
        1f, 1.12f, androidx.compose.animation.core.infiniteRepeatable(tween(500), androidx.compose.animation.core.RepeatMode.Reverse), label = "pulse",
    )
    val hinting = highlight != null
    Box(modifier) {
        Text(
            "💬", fontSize = 18.sp,
            modifier = Modifier
                .graphicsLayer { if (hinting && !open) { scaleX = pulse; scaleY = pulse } }
                .background(if (hinting) Ui.gold else Color.White.copy(alpha = 0.75f), RoundedCornerShape(50))
                .clickable { open = true }
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Column(Modifier.padding(horizontal = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (e in Emote.entries) {
                        // ⏰ 빨리빨리는 상대 차례에만
                        // 🎓 안내 중이면 고를 이모지만 누를 수 있고 금색 테두리로 반짝
                        val enabled = !cooling && !(e == Emote.HURRY && myTurn) && (highlight == null || e == highlight)
                        val lit = e == highlight
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .graphicsLayer { if (lit) { scaleX = pulse; scaleY = pulse } }
                                .alpha(if (enabled) 1f else 0.35f)
                                .background(Ui.bgTop, RoundedCornerShape(14.dp))
                                .border(if (lit) 3.dp else 0.dp, if (lit) Ui.gold else Color.Transparent, RoundedCornerShape(14.dp))
                                .clickable(enabled = enabled) {
                                    open = false
                                    coolUntil = System.currentTimeMillis() + Emote.COOLDOWN_MS
                                    now = System.currentTimeMillis()
                                    onSend(e)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(e.emoji, fontSize = 26.sp)
                            Text(e.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Ui.text, maxLines = 1)
                        }
                    }
                }
                Text(
                    if (muted) tr("🔈 상대 이모지 다시 보기", "🔈 Show opponent emotes", zh = "🔈 显示对手表情", hi = "🔈 विरोधी के इमोजी दिखाएँ", es = "🔈 Ver emojis del rival", fr = "🔈 Afficher les émojis adverses", ar = "🔈 إظهار رموز الخصم", de = "🔈 Gegner-Emojis zeigen", pt = "🔈 Mostrar emojis do rival", ru = "🔈 Показывать эмодзи соперника", ja = "🔈 相手のスタンプを表示", th = "🔈 แสดงอีโมจิของคู่แข่ง", vi = "🔈 Hiện biểu cảm đối thủ", id = "🔈 Tampilkan emoji lawan", tw = "🔈 顯示對手表情")
                    else tr("🔇 상대 이모지 끄기", "🔇 Mute opponent emotes", zh = "🔇 屏蔽对手表情", hi = "🔇 विरोधी के इमोजी बंद करें", es = "🔇 Silenciar emojis del rival", fr = "🔇 Masquer les émojis adverses", ar = "🔇 كتم رموز الخصم", de = "🔇 Gegner-Emojis ausblenden", pt = "🔇 Silenciar emojis do rival", ru = "🔇 Скрыть эмодзи соперника", ja = "🔇 相手のスタンプを非表示", th = "🔇 ปิดอีโมจิของคู่แข่ง", vi = "🔇 Tắt biểu cảm đối thủ", id = "🔇 Bisukan emoji lawan", tw = "🔇 封鎖對手表情"),
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ui.accent,
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 2.dp)
                        .clickable { onToggleMute(); open = false }
                        .padding(4.dp),
                )
            }
        }
    }
}
