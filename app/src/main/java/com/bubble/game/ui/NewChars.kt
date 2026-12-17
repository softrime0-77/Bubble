package com.bubble.game.ui

import android.graphics.Paint
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bubble.game.data.Profile
import com.bubble.game.game.Animal
import com.bubble.game.game.GameLogic
import com.bubble.game.game.Move
import com.bubble.game.game.Shop
import com.bubble.game.game.Side
import kotlin.math.sqrt

/** 👯 쌍둥이 햄스터가 같이 쓸 캐릭터 고르기 (최대 2개) */
@Composable
fun TwinPickDialog(p: Profile, onSave: (List<Animal>) -> Unit, onClose: () -> Unit) {
    val pool = remember(p) { Shop.twinPool(p.skins, p.score) }
    val picked = remember(p) { mutableStateListOf<Animal>().apply { addAll(Shop.twinFx(p.twinPick, p.skins, p.score)) } }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(CharText.twinPickTitle, fontWeight = FontWeight.Black, fontSize = 18.sp) },
        text = {
            if (pool.isEmpty()) {
                Text(CharText.twinPickEmpty)
            } else {
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    pool.forEach { a ->
                        val on = a in picked
                        val full = picked.size >= Shop.TWIN_COUNT
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable(enabled = on || !full) { if (on) picked.remove(a) else picked.add(a) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = on, onCheckedChange = null, enabled = on || !full)
                            Critter(Side.HAMSTER, Modifier.size(40.dp), skin = a, happy = on)
                            Spacer(Modifier.width(8.dp))
                            Text(a.label, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, color = Ui.text.copy(alpha = if (on || !full) 1f else 0.45f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (pool.isNotEmpty()) TextButton(onClick = { onSave(picked.toList()) }) { Text(CharText.save, fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(CharText.cancel) } },
    )
}

/** 🔮 예언 힌트 한 줄 설명 */
fun hintText(m: Move): String = when (m) {
    is Move.Add -> if (m.toOpponent) CharText.hintAttack(GameLogic.setName(m.from), GameLogic.setName(m.to))
    else CharText.hintBoost(GameLogic.setName(m.from), GameLogic.setName(m.to))
    is Move.Split -> CharText.hintSplit(GameLogic.setName(m.from))
    is Move.Revive -> CharText.hintRevive(GameLogic.setName(m.index))
}

/**
 * 🔮 예언 힌트: 골라야 할 내 방울에 보라빛 고리, 목표 방울까지 반짝이는 점선 화살표, 목표에 🔮.
 * [centers]는 방울 한가운데(루트 좌표), [origin]을 빼서 이 레이어 좌표로 바꿈
 */
@Composable
fun OracleHintFx(m: Move, me: Side, centers: Map<String, Offset>, radii: Map<String, Float>, origin: Offset) {
    val (fromKey, toKey) = when (m) {
        is Move.Add -> "$me${m.from}" to "${if (m.toOpponent) me.opponent else me}${m.to}"
        is Move.Split -> "$me${m.from}" to "$me${1 - m.from}"
        is Move.Revive -> "$me${m.index}" to null
    }
    val a = centers[fromKey]?.minus(origin) ?: return
    val b = toKey?.let { centers[it]?.minus(origin) }
    val ra = radii[fromKey] ?: 60f
    val rb = toKey?.let { radii[it] } ?: 60f
    val t = rememberInfiniteTransition(label = "oracle")
    val pulse by t.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse), label = "pulse")
    val flow by t.animateFloat(0f, 1f, infiniteRepeatable(tween(700, easing = LinearEasing)), label = "flow")
    val purple = Color(0xFFB39DFF)
    Canvas(Modifier.fillMaxSize()) {
        val glow = 0.45f + 0.4f * pulse
        // 골라야 할 방울: 두 겹 고리
        drawCircle(purple.copy(alpha = glow), radius = ra * (1.04f + 0.06f * pulse), center = a, style = Stroke(width = 6.dp.toPx()))
        drawCircle(Color.White.copy(alpha = glow * 0.8f), radius = ra * (1.12f + 0.06f * pulse), center = a, style = Stroke(width = 2.dp.toPx()))
        if (b != null) {
            val d = b - a
            val len = sqrt(d.x * d.x + d.y * d.y).coerceAtLeast(1f)
            val u = d / len
            val start = a + u * (ra * 1.1f)
            val end = b - u * (rb * 1.15f)
            val dash = 14.dp.toPx()
            drawLine(
                purple.copy(alpha = 0.9f), start, end, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash * 0.7f), phase = -flow * dash * 1.7f),
            )
            // 화살촉
            val perp = Offset(-u.y, u.x)
            val head = 16.dp.toPx()
            drawLine(purple, end, end - u * head + perp * (head * 0.6f), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
            drawLine(purple, end, end - u * head - perp * (head * 0.6f), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = glow), radius = rb * (1.06f + 0.05f * pulse), center = b, style = Stroke(width = 3.dp.toPx()))
        }
        // 🔮 표시: 목표 방울(없으면 고를 방울) 위쪽
        val markAt = (b ?: a) + Offset(0f, -((if (b != null) rb else ra) * 0.95f) - 6.dp.toPx() * pulse)
        val paint = Paint().apply { textSize = 30.dp.toPx(); textAlign = Paint.Align.CENTER; isAntiAlias = true }
        drawContext.canvas.nativeCanvas.drawText("🔮", markAt.x, markAt.y, paint)
    }
}

/** 🔮 예언 버튼 / 쓴 뒤 안내 / 힌트 설명 (AI 대전 · 예언 효과가 있을 때만) */
@Composable
fun OracleBar(g: GameUi, onHint: () -> Unit) {
    if (!g.canOracle) return
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 6.dp)) {
        when {
            g.hint != null -> Text(
                hintText(g.hint), fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF6A4FD8),
                modifier = Modifier.background(Color(0xFFEDE7FF), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp),
            )
            g.hintUsed -> Text(CharText.oracleUsed, fontSize = 12.sp, color = Ui.text.copy(alpha = 0.6f))
            else -> Text(
                CharText.oracleButton, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White,
                modifier = Modifier
                    .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFF9B7BFF), Color(0xFF6FB6FF))), RoundedCornerShape(50))
                    .clickable(enabled = g.myTurn) { onHint() }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

/** 결과 화면: 📦 보물상자 · 🔮 예언 점수 절반 안내 줄 */
fun newCharResultLines(g: GameUi): List<String> = listOfNotNull(
    if (g.santaCoins > 0) LimitedText.santaGift(g.santaCoins) else null,
    if (g.crownCoins > 0) PremiumText.crownGift(g.crownCoins) else null,
    if (g.spaceStars > 0) PremiumText.spaceStarsGot(g.spaceStars) else null,
    if (g.spacePotions > 0) PremiumText.spacePotion(g.spacePotions) else null,
    if (g.pirateCoins > 0) PremiumText.pirateLoot(g.pirateCoins) else null,
    if (g.pirateMap > 0) PremiumText.pirateMap(g.pirateMap) else null,
    if (g.strayCoins > 0) CatText.strayGot(g.strayCoins) else null,
    if (g.spyLoot.isNotEmpty()) CatText.spyStole(g.spyLoot.joinToString(" + ") { it.label }) else null,
    if (g.nightCoins > 0) NewCatText.nightGot(g.nightCoins) else null,
    if (g.treasureCoins > 0) CharText.treasureCoins(g.treasureCoins) else null,
    if (g.treasurePotions > 0) CharText.treasurePotion else null,
    if (g.hintUsed && g.scoredAi && g.winner == g.mySide) CharText.oracleHalf else null,
)
