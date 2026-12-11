package com.bubble.game.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// 👑 🌌 🏴‍☠️ 프리미엄 햄스터 전용 큰 이펙트 (모습만)

private val Dust = listOf(Color(0xFFB39DFF), Color(0xFF8FD3FF), Color(0xFFFFE680), Color(0xFFFFB3E6), Color.White)

/** 네 꼭짓점 반짝 별 */
private fun DrawScope.twinkle(c: Offset, r: Float, color: Color) {
    if (r <= 0.3f || color.alpha <= 0.01f) return
    val p = Path().apply {
        moveTo(c.x, c.y - r * 1.6f)
        quadraticTo(c.x, c.y, c.x + r * 1.6f, c.y)
        quadraticTo(c.x, c.y, c.x, c.y + r * 1.6f)
        quadraticTo(c.x, c.y, c.x - r * 1.6f, c.y)
        quadraticTo(c.x, c.y, c.x, c.y - r * 1.6f)
        close()
    }
    drawPath(p, color)
    drawCircle(Color.White.copy(alpha = color.alpha * 0.9f), r * 0.3f, c)
}

/** 의사 난수 (같은 i면 같은 값) */
private fun h(i: Int, k: Int): Float {
    val x = sin(i * 12.9898f + k * 78.233f) * 43758.547f
    return x - kotlin.math.floor(x)
}

/** 🌌 날아가는 방울 뒤로 별가루가 쏟아지는 꼬리. [at]은 궤적, [f]는 지금 위치(0~1). */
fun DrawScope.stardustTrail(at: (Float) -> Offset, f: Float, orb: Float) {
    for (i in 0 until 90) {
        val back = h(i, 1) * 0.42f
        val t = f - back
        if (t <= 0f) continue
        val life = back / 0.42f
        val drift = Offset((h(i, 2) - 0.5f) * orb * 2.2f * life, (h(i, 3) - 0.3f) * orb * 1.6f * life)
        val pos = at(t) + drift
        val tw = 0.75f + 0.25f * sin(f * 40f + i * 1.7f)
        val a = (1f - life) * tw
        val col = Dust[i % Dust.size].copy(alpha = a)
        if (i % 3 == 0) twinkle(pos, orb * (0.18f + h(i, 4) * 0.2f) * (1f - life * 0.5f), col)
        else drawCircle(col, orb * (0.06f + h(i, 4) * 0.08f), pos)
    }
    // 은하 안개
    val head = at(f)
    drawCircle(Brush.radialGradient(listOf(Color(0x99B39DFF), Color(0x558FD3FF), Color.Transparent), head, orb * 1.9f), orb * 1.9f, head)
}

/** 🌌 맞은 자리에서 은하수가 빙글 돌며 별가루가 펑 퍼짐. [p]: 0 → 1 */
fun DrawScope.galaxyBurst(c: Offset, r: Float, p: Float) {
    if (p <= 0f || p >= 1f) return
    val a = (p / 0.1f).coerceIn(0f, 1f) * (1f - ((p - 0.6f) / 0.4f).coerceIn(0f, 1f))
    val tau = (2 * PI).toFloat()
    // 성운
    drawCircle(Brush.radialGradient(listOf(Color(0xCCEFE6FF), Color(0x99A58BFF), Color(0x558FD3FF), Color.Transparent), c, r * (0.8f + p * 0.7f)), r * (0.8f + p * 0.7f), c, alpha = a)
    // 나선 두 팔
    for (arm in 0..1) {
        for (j in 0 until 26) {
            val u = j / 25f
            val ang = arm * PI.toFloat() + u * tau * 0.9f + p * 5f
            val d = r * (0.08f + u * (0.9f + p * 0.5f))
            val pos = Offset(c.x + cos(ang) * d, c.y + sin(ang) * d * 0.8f)
            val tw = 0.5f + 0.5f * sin(p * 30f + j * 1.3f)
            val col = Dust[(j + arm) % Dust.size].copy(alpha = a * (1f - u * 0.4f) * tw)
            if (j % 4 == 0) twinkle(pos, r * 0.06f * (1.2f - u * 0.5f), col) else drawCircle(col, r * (0.018f + 0.02f * (1f - u)), pos)
        }
    }
    // 사방으로 튀는 큰 별 + 초승달
    for (i in 0 until 22) {
        val ang = h(i, 5) * tau
        val d = r * (0.3f + p * (0.9f + h(i, 6) * 0.9f))
        val pos = Offset(c.x + cos(ang) * d, c.y + sin(ang) * d - p * r * 0.2f)
        val col = Dust[i % Dust.size].copy(alpha = a)
        val sz = r * (0.05f + h(i, 7) * 0.07f) * (1f - p * 0.4f)
        if (i % 5 == 0) fxShape(FxShape.MOON, pos, sz * 1.4f, Color(0xFFFFE680).copy(alpha = a), p * 200f)
        else twinkle(pos, sz, col)
    }
    // 가운데 반짝
    if (p < 0.4f) twinkle(c, r * 0.32f * sin(p / 0.4f * PI.toFloat()), Color.White.copy(alpha = 0.95f))
}

/** 🏴‍☠️ 날아가는 방울 밑으로 물살이 갈라지며 물방울이 튀는 꼬리 */
fun DrawScope.waveTrail(at: (Float) -> Offset, f: Float, orb: Float) {
    val water = Color(0xFF29B6F6)
    var prev: Offset? = null
    for (k in 0..24) {
        val t = (f - k * 0.012f).coerceAtLeast(0f)
        val pt = at(t) + Offset(0f, sin(t * 40f) * orb * 0.18f)
        prev?.let { drawLine(water.copy(alpha = 0.55f * (1f - k / 24f)), it, pt, orb * (0.9f - k * 0.03f), StrokeCap.Round) }
        prev = pt
    }
    for (i in 0 until 28) {
        val back = h(i, 1) * 0.3f
        val t = f - back
        if (t <= 0f) continue
        val life = back / 0.3f
        val pos = at(t) + Offset((h(i, 2) - 0.5f) * orb * 2.4f * life, -sin(life * PI.toFloat()) * orb * 1.2f * h(i, 3) + life * orb * 0.6f)
        val sz = orb * (0.07f + h(i, 4) * 0.08f) * (1f - life * 0.5f)
        drawCircle((if (i % 3 == 0) Color(0xFFB3E5FC) else water).copy(alpha = 1f - life), sz, pos)
        drawCircle(Color.White.copy(alpha = 0.8f * (1f - life)), sz * 0.35f, pos + Offset(-sz * 0.3f, -sz * 0.3f))
    }
    val head = at(f)
    drawCircle(Brush.radialGradient(listOf(Color(0xAA4FC3F7), Color(0x5529B6F6), Color.Transparent), head, orb * 1.7f), orb * 1.7f, head)
}

/** 🏴‍☠️ 큰 파도가 옆에서 밀려와 방울을 촤악 덮치고 물보라·금화가 튐. [p]: 0 → 1 */
fun DrawScope.pirateWave(c: Offset, r: Float, p: Float) {
    if (p <= 0f || p >= 1f) return
    val deep = Color(0xFF0288D1)
    val water = Color(0xFF29B6F6)
    val light = Color(0xFFB3E5FC)
    val a = 1f - ((p - 0.65f) / 0.35f).coerceIn(0f, 1f)
    // 파도가 왼쪽에서 밀려와 높이 솟았다가 둥글게 말리며 덮침
    val rush = (p / 0.5f).coerceIn(0f, 1f)
    val ease = 1f - (1f - rush) * (1f - rush)
    val front = c.x - r * 1.3f + ease * r * 1.9f
    val hgt = r * (if (p < 0.5f) 0.35f + 1.25f * sin(rush * PI.toFloat() / 2) else 1.6f - 1.1f * ((p - 0.5f) / 0.35f).coerceIn(0f, 1f))
    val base = c.y + r * 0.9f
    val left = c.x - r * 2.2f
    val wob = sin(p * 18f) * r * 0.03f
    fun body(scale: Float, dx: Float): Path = Path().apply {
        val hh = hgt * scale
        val f = front + dx
        moveTo(left, base + r * 0.35f)
        lineTo(left, base - hh * 0.2f)
        cubicTo(left + (f - left) * 0.55f, base - hh * 0.25f + wob, f - r * 0.55f, base - hh, f, base - hh)
        // 둥글게 앞으로 말리는 물마루
        cubicTo(f + r * 0.42f, base - hh, f + r * 0.6f, base - hh * 0.62f, f + r * 0.32f, base - hh * 0.46f)
        // 말린 끝 안쪽으로 살짝 들어갔다가 아래로 쏟아지는 앞면
        quadraticTo(f + r * 0.08f, base - hh * 0.42f, f + r * 0.12f, base - hh * 0.2f)
        quadraticTo(f + r * 0.2f, base + r * 0.1f, f + r * 0.45f, base + r * 0.35f)
        close()
    }
    val fadeIn = Brush.horizontalGradient(0f to Color.Transparent, 0.25f to deep.copy(alpha = 0.85f * a), 1f to deep.copy(alpha = 0.9f * a), startX = left, endX = front)
    drawPath(body(1f, 0f), fadeIn)
    drawPath(body(0.86f, -r * 0.12f), Brush.verticalGradient(listOf(light.copy(alpha = 0.9f * a), water.copy(alpha = 0.9f * a)), startY = base - hgt, endY = base + r * 0.3f))
    drawPath(body(0.6f, -r * 0.35f), Brush.horizontalGradient(0f to Color.Transparent, 0.4f to Color.White.copy(alpha = 0.35f * a), 1f to light.copy(alpha = 0.5f * a), startX = left, endX = front))
    // 물마루 하얀 테두리 (말린 곡선)
    val lip = Path().apply {
        moveTo(front - r * 0.6f, base - hgt * 0.96f)
        cubicTo(front - r * 0.2f, base - hgt * 1.02f, front + r * 0.42f, base - hgt * 1.02f, front + r * 0.5f, base - hgt * 0.7f)
        quadraticTo(front + r * 0.5f, base - hgt * 0.5f, front + r * 0.3f, base - hgt * 0.47f)
    }
    drawPath(lip, Color.White.copy(alpha = 0.95f * a), style = Stroke(r * 0.07f, cap = StrokeCap.Round))
    // 거품 방울 (물마루 위를 따라 흩날림)
    for (k in 0 until 12) {
        val u = k / 11f
        val x = front - r * 0.9f + u * r * 1.35f + (h(k, 12) - 0.5f) * r * 0.12f
        val y = base - hgt * (0.9f + 0.18f * sin(u * PI.toFloat())) - h(k, 13) * r * 0.25f
        drawCircle(Color.White.copy(alpha = 0.9f * a), r * (0.035f + h(k, 14) * 0.05f), Offset(x, y))
    }
    // 덮칠 때 물보라 + 금화
    if (p > 0.35f) {
        val q = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
        for (i in 0 until 26) {
            val ang = -PI.toFloat() * (0.05f + 0.9f * h(i, 8)) + (h(i, 9) - 0.5f) * 0.4f
            val sp = 0.6f + h(i, 10) * 0.8f
            val pos = Offset(c.x + cos(ang) * r * 1.5f * sp * q, c.y - r * 0.1f + sin(ang) * r * 1.8f * sp * q + q * q * r * 1.5f)
            val al = (1f - q) * 1f
            if (i % 6 == 0) fxShape(FxShape.COIN, pos, r * 0.09f, Color(0xFFFFC21A).copy(alpha = al), q * 360f * (h(i, 11) - 0.5f))
            else {
                val sz = r * (0.04f + h(i, 11) * 0.05f)
                drawCircle((if (i % 3 == 0) light else water).copy(alpha = al), sz, pos)
                drawCircle(Color.White.copy(alpha = 0.8f * al), sz * 0.35f, pos + Offset(-sz * 0.3f, -sz * 0.3f))
            }
        }
        // 물결 고리
        for (k in 0..2) {
            val w = ((q - k * 0.12f) / 0.7f).coerceIn(0f, 1f)
            if (w > 0f) drawOval(water.copy(alpha = 0.7f * (1f - w)),
                Offset(c.x - r * (0.4f + w * 1.0f), c.y + r * 0.5f - r * (0.4f + w * 1.0f) * 0.3f),
                androidx.compose.ui.geometry.Size(r * (0.4f + w * 1.0f) * 2, r * (0.4f + w * 1.0f) * 0.6f), style = Stroke(r * 0.05f))
        }
        if (q < 0.12f) drawCircle(Color.White.copy(alpha = 0.5f * (1f - q / 0.12f)), r * 0.9f, c)
    }
}
