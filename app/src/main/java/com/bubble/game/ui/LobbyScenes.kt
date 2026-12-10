package com.bubble.game.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.bubble.game.game.Animal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 🎨 로비 배경: 내가 장착한 캐릭터마다 다른 움직이는 장면.
 * 그림 파일 없이 Canvas로 그려서 앱 크기는 그대로.
 * (가운데 캐릭터와 위아래 카드가 잘 보이도록 화면 가운데는 비교적 차분하게)
 */
@Composable
fun CharacterScene(skin: Animal?, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "scene")
    // 0 → 60초를 계속 되풀이 (장면마다 이 시간으로 움직임을 계산)
    val sec by t.animateFloat(0f, 60f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "sec")
    Canvas(modifier) {
        when (skin) {
            Animal.PINK_CAT -> sakura(sec)
            Animal.BLACK_CAT, Animal.TRAITOR_CAT -> moonNight(sec, purple = skin == Animal.TRAITOR_CAT)
            Animal.SNOW_HAMSTER, Animal.PENGUIN -> snowField(sec, aurora = skin == Animal.PENGUIN)
            Animal.GOLD_HAMSTER -> goldRays(sec)
            Animal.LUCKY_CAT -> luckyCoins(sec)
            Animal.OCTOPUS -> underwater(sec)
            Animal.PANDA -> bamboo(sec)
            Animal.DRAGON -> embers(sec)
            Animal.RABBIT -> confetti(sec)
            Animal.KNIGHT -> castle(sec)
            Animal.MORPH -> morphBlobs(sec)
            Animal.TREASURE -> treasureCave(sec)
            Animal.ORACLE -> cosmos(sec)
            Animal.TWIN -> twinHearts(sec)
            Animal.SANTA -> christmas(sec)
            Animal.NEW_YEAR -> newYearMorning(sec)
            Animal.UNICORN -> rainbowSky(sec)
            else -> meadow(sec)
        }
        // ✨ 모든 장면 위에: 보케 · 캐릭터 후광 · 반짝 별 · 금가루 · 빛줄기 쓸기 · 가장자리 그늘
        magicLayer(sec, fxFor(skin))
    }
}

// ───────────────────────── ✨ 공통 반짝이 층 ─────────────────────────

/** 장면마다 어울리는 빛깔: accent 보케·후광, glint 반짝이, dark 어두운 장면인지 */
private class Fx(val accent: Color, val glint: Color, val dark: Boolean)

private fun fxFor(skin: Animal?): Fx = when (skin) {
    Animal.PINK_CAT -> Fx(Color(0xFFFF8FBF), Color(0xFFFFF0F7), false)
    Animal.BLACK_CAT -> Fx(Color(0xFF9FA8FF), Color(0xFFFFF6D8), true)
    Animal.TRAITOR_CAT -> Fx(Color(0xFFD28CFF), Color(0xFFFFE6FF), true)
    Animal.SNOW_HAMSTER, Animal.PENGUIN -> Fx(Color(0xFF9FD8FF), Color.White, false)
    Animal.GOLD_HAMSTER -> Fx(Color(0xFFFFD54F), Color(0xFFFFFBE6), false)
    Animal.LUCKY_CAT -> Fx(Color(0xFFFFD54F), Color(0xFFFFF4C2), true)
    Animal.OCTOPUS -> Fx(Color(0xFF8FF0FF), Color.White, true)
    Animal.PANDA -> Fx(Color(0xFFC6F59B), Color(0xFFFFFFE6), false)
    Animal.DRAGON -> Fx(Color(0xFFFFA040), Color(0xFFFFF0B3), true)
    Animal.RABBIT -> Fx(Color(0xFFFF8FBF), Color.White, false)
    Animal.KNIGHT -> Fx(Color(0xFF9EC9FF), Color.White, false)
    Animal.MORPH -> Fx(Color(0xFFC3A6FF), Color.White, false)
    Animal.TREASURE -> Fx(Color(0xFFFFD36B), Color(0xFFFFF8DC), true)
    Animal.ORACLE -> Fx(Color(0xFFB79CFF), Color(0xFFFFF2B0), true)
    Animal.TWIN -> Fx(Color(0xFFFFA6CF), Color.White, false)
    Animal.SANTA -> Fx(Color(0xFFFF8A80), Color(0xFFFFF8E1), true)
    Animal.NEW_YEAR -> Fx(Color(0xFFFFB38A), Color(0xFFFFF4D6), false)
    Animal.UNICORN -> Fx(Color(0xFFFFB3E6), Color.White, false)
    else -> Fx(Color(0xFFFFB3D6), Color(0xFFFFFFF0), false)
}

/** 반짝! 하고 빛나는 별: 가운데 빛무리 + 네 갈래 별 + 길고 가는 십자 빛 */
private fun DrawScope.scGlint(c: Offset, r: Float, color: Color, alpha: Float, spin: Float = 0f) {
    if (alpha <= 0.02f) return
    scGlow(c, r * 2.6f, color.copy(alpha = 0.45f * alpha))
    rotate(spin, c) {
        drawLine(color.copy(alpha = 0.7f * alpha), c - Offset(r * 2.4f, 0f), c + Offset(r * 2.4f, 0f), r * 0.12f, StrokeCap.Round)
        drawLine(color.copy(alpha = 0.7f * alpha), c - Offset(0f, r * 2.4f), c + Offset(0f, r * 2.4f), r * 0.12f, StrokeCap.Round)
        scSparkle(c, r, color.copy(alpha = alpha))
        rotate(45f, c) { scSparkle(c, r * 0.5f, color.copy(alpha = 0.8f * alpha)) }
    }
    scSparkle(c, r * 0.45f, Color.White.copy(alpha = alpha))
    drawCircle(Color.White.copy(alpha = alpha), r * 0.18f, c)
}

private fun DrawScope.magicLayer(sec: Float, fx: Fx) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.5f)
    // 밝은 장면에서는 흰 빛이 묻히므로 테마 색으로 빛살·반짝 별을 그림
    val ray = if (fx.dark) fx.glint else fx.accent
    val star = if (fx.dark) fx.glint else fx.accent
    val bokehA = if (fx.dark) 1f else 1.4f

    // 1) 보케: 크고 흐릿한 빛방울이 천천히 떠오름 (깊이감)
    scRising(scSeeds(12, 901), sec, 0.006f, 40f) { o, p ->
        val r = w * (0.06f + p.s * 0.1f)
        val col = if (p.s > 0.5f || !fx.dark) fx.accent else fx.glint
        drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.32f * bokehA), col.copy(alpha = 0.12f * bokehA), col.copy(alpha = 0f)), o, r), r, o)
        drawCircle(col.copy(alpha = 0.18f), r * 0.92f, o, style = Stroke(1.5f))
    }

    // 2) 캐릭터 후광: 천천히 도는 빛살 + 숨 쉬듯 커졌다 작아지는 오라
    val breathe = 0.5f + 0.5f * sin(sec * 1.6f)
    rotate(sec * 8f, center) {
        for (i in 0 until 14) {
            val a = i * (2 * PI / 14).toFloat()
            val len = w * (0.5f + 0.08f * sin(sec * 2f + i))
            val rayPath = Path().apply {
                moveTo(center.x, center.y)
                lineTo(center.x + cos(a - 0.07f) * len, center.y + sin(a - 0.07f) * len)
                lineTo(center.x + cos(a + 0.07f) * len, center.y + sin(a + 0.07f) * len)
                close()
            }
            drawPath(rayPath, Brush.radialGradient(listOf(ray.copy(alpha = if (fx.dark) 0.22f else 0.3f), ray.copy(alpha = 0f)), center, len))
        }
    }
    scGlow(center, w * (0.36f + 0.05f * breathe), fx.accent.copy(alpha = 0.28f + 0.12f * breathe))
    // 반짝이 고리 (캐릭터 둘레를 도는 작은 별들)
    for (i in 0 until 9) {
        val a = sec * 0.5f + i * (2 * PI / 9).toFloat()
        val o = Offset(center.x + cos(a) * w * 0.38f, center.y + sin(a) * w * 0.3f)
        val tw = 0.5f + 0.5f * sin(sec * 4f + i * 1.7f)
        scGlint(o, 6f + 6f * tw, star, 0.45f + 0.55f * tw, sec * 40f)
    }

    // 3) 반짝 별: 한 번씩 확 빛났다 사라짐
    scSeeds(22, 902).forEach { p ->
        val period = 2.2f + p.s * 2.5f
        val k = scFrac(sec / period + p.ph)
        val flash = if (k < 0.3f) sin(k / 0.3f * PI.toFloat()) else 0f
        val o = Offset(p.x * w, h * (0.08f + p.y * 0.84f))
        scGlint(o, 9f + p.s * 14f, if (p.v > 1f) star else fx.accent, flash, sec * 30f + p.ph * 57f)
    }

    // 4) 금가루: 작은 반짝 점들이 아지랑이처럼 떠오름
    scRising(scSeeds(55, 903), sec, 0.018f, 18f) { o, p ->
        val a = scTwinkle(sec, p, 6f)
        drawCircle((if (fx.dark || p.s > 0.5f) fx.glint else fx.accent).copy(alpha = 0.9f * a), 1.5f + p.s * 2.5f, o)
        if (p.s > 0.7f) scGlow(o, 12f, star.copy(alpha = 0.55f * a))
    }

    // 5) 빛줄기 쓸기: 7초마다 사선으로 반짝 지나감
    val k = scFrac(sec / 7f)
    if (k < 0.35f) {
        val x = -w * 0.6f + (w * 2.2f) * (k / 0.35f)
        val band = Path().apply {
            moveTo(x, 0f); lineTo(x + w * 0.25f, 0f)
            lineTo(x + w * 0.25f - h * 0.35f, h); lineTo(x - h * 0.35f, h); close()
        }
        drawPath(band, Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = if (fx.dark) 0.12f else 0.22f), Color.White.copy(alpha = 0f)), x - h * 0.35f, x + w * 0.25f))
    }

    // 6) 가장자리를 살짝 어둡게/물들여 가운데에 눈이 가게
    drawRect(
        Brush.radialGradient(
            listOf(Color.Transparent, Color.Transparent, (if (fx.dark) Color.Black else fx.accent).copy(alpha = if (fx.dark) 0.35f else 0.18f)),
            center, maxOf(w, h) * 0.75f,
        ),
    )
}

// ───────────────────────── 공용 도구 ─────────────────────────

private class Seed(val x: Float, val y: Float, val s: Float, val v: Float, val ph: Float)

private val seedCache = HashMap<Int, List<Seed>>()

/** 같은 장면에서는 늘 같은 자리에서 시작하는 입자들 */
private fun scSeeds(n: Int, key: Int): List<Seed> = seedCache.getOrPut(n * 1000 + key) {
    val r = Random(key)
    List(n) { Seed(r.nextFloat(), r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 0.8f, r.nextFloat() * 2f * PI.toFloat()) }
}

private fun scFrac(x: Float) = x - kotlin.math.floor(x)

private fun DrawScope.sky(a: Color, b: Color, c: Color) = drawRect(Brush.verticalGradient(listOf(a, b, c)))

/** 위에서 아래로 떨어지는 입자 (speed: 1초에 화면 높이의 몇 배) */
private inline fun DrawScope.scFalling(
    ps: List<Seed>, sec: Float, speed: Float, sway: Float,
    draw: DrawScope.(Offset, Seed) -> Unit,
) {
    val h = size.height + 80f
    ps.forEach { p ->
        val y = scFrac(p.y + sec * speed * p.v) * h - 40f
        val x = p.x * size.width + sin(sec * 1.1f + p.ph) * sway
        draw(Offset(x, y), p)
    }
}

/** 아래에서 위로 떠오르는 입자 */
private inline fun DrawScope.scRising(
    ps: List<Seed>, sec: Float, speed: Float, sway: Float,
    draw: DrawScope.(Offset, Seed) -> Unit,
) {
    val h = size.height + 80f
    ps.forEach { p ->
        val y = size.height + 40f - scFrac(p.y + sec * speed * p.v) * h
        val x = p.x * size.width + sin(sec * 1.3f + p.ph) * sway
        draw(Offset(x, y), p)
    }
}

private fun scTwinkle(sec: Float, p: Seed, speed: Float = 2f) = 0.35f + 0.65f * (0.5f + 0.5f * sin(sec * speed * p.v + p.ph))

/** 부드러운 언덕 (아래쪽) */
private fun DrawScope.scHill(top: Float, amp: Float, waves: Float, shift: Float, color: Color) {
    val path = Path().apply {
        moveTo(0f, size.height)
        var x = 0f
        while (x <= size.width + 10f) {
            lineTo(x, size.height * top + sin(x / size.width * waves * 2f * PI.toFloat() + shift) * amp)
            x += 12f
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(path, color)
}

/** 반짝이 (네 갈래 별) */
private fun DrawScope.scSparkle(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticTo(c.x, c.y, c.x + r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y + r)
        quadraticTo(c.x, c.y, c.x - r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y - r)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.scHeart(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y + r * 0.9f)
        cubicTo(c.x - r * 1.6f, c.y - r * 0.2f, c.x - r * 0.7f, c.y - r * 1.3f, c.x, c.y - r * 0.45f)
        cubicTo(c.x + r * 0.7f, c.y - r * 1.3f, c.x + r * 1.6f, c.y - r * 0.2f, c.x, c.y + r * 0.9f)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.scCloud(c: Offset, w: Float, color: Color) {
    drawCircle(color, w * 0.22f, c + Offset(-w * 0.22f, w * 0.04f))
    drawCircle(color, w * 0.3f, c + Offset(0f, -w * 0.06f))
    drawCircle(color, w * 0.2f, c + Offset(w * 0.26f, w * 0.06f))
    drawRoundRect(color, c + Offset(-w * 0.42f, 0f), Size(w * 0.86f, w * 0.24f), androidx.compose.ui.geometry.CornerRadius(w * 0.12f))
}

private fun DrawScope.scGlow(c: Offset, r: Float, color: Color) =
    drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), c, r), r, c)

/** 구름이 천천히 옆으로 흘러감 */
private fun DrawScope.driftingClouds(sec: Float, color: Color, key: Int, n: Int = 4, top: Float = 0.08f, band: Float = 0.3f) {
    scSeeds(n, key).forEach { p ->
        val w = size.width * (0.28f + p.s * 0.22f)
        val x = scFrac(p.x + sec * 0.006f * p.v) * (size.width + w * 2) - w
        scCloud(Offset(x, size.height * (top + p.y * band)), w, color.copy(alpha = color.alpha * (0.6f + p.s * 0.4f)))
    }
}


/** 🦋 나비: 날개를 팔랑팔랑 */
private fun DrawScope.scButterfly(c: Offset, r: Float, color: Color, flap: Float) {
    val f = 0.25f + 0.75f * abs(flap)
    scale(f, 1f, c) {
        drawOval(color, c + Offset(-r * 1.1f, -r * 0.9f), Size(r * 1.1f, r * 0.95f))
        drawOval(color, c + Offset(0f, -r * 0.9f), Size(r * 1.1f, r * 0.95f))
        drawOval(color.copy(alpha = color.alpha * 0.8f), c + Offset(-r * 0.8f, -r * 0.05f), Size(r * 0.8f, r * 0.7f))
        drawOval(color.copy(alpha = color.alpha * 0.8f), c + Offset(0f, -r * 0.05f), Size(r * 0.8f, r * 0.7f))
        drawCircle(Color.White.copy(alpha = 0.7f), r * 0.18f, c + Offset(-r * 0.55f, -r * 0.45f))
        drawCircle(Color.White.copy(alpha = 0.7f), r * 0.18f, c + Offset(r * 0.55f, -r * 0.45f))
    }
    drawLine(Color(0xFF5A4660), c - Offset(0f, r * 0.7f), c + Offset(0f, r * 0.6f), r * 0.16f, StrokeCap.Round)
}

/** ❄️ 눈꽃 결정 */
private fun DrawScope.scSnowflake(c: Offset, r: Float, color: Color, rot: Float) {
    rotate(rot, c) {
        for (i in 0 until 6) {
            val a = i * (PI / 3).toFloat()
            val tip = Offset(c.x + cos(a) * r, c.y + sin(a) * r)
            drawLine(color, c, tip, r * 0.12f, StrokeCap.Round)
            val m = Offset(c.x + cos(a) * r * 0.55f, c.y + sin(a) * r * 0.55f)
            drawLine(color, m, Offset(m.x + cos(a + 0.7f) * r * 0.32f, m.y + sin(a + 0.7f) * r * 0.32f), r * 0.1f, StrokeCap.Round)
            drawLine(color, m, Offset(m.x + cos(a - 0.7f) * r * 0.32f, m.y + sin(a - 0.7f) * r * 0.32f), r * 0.1f, StrokeCap.Round)
        }
    }
}

/** 🎐 해파리: 둥근 갓 + 하늘하늘 촉수 */
private fun DrawScope.scJelly(c: Offset, r: Float, color: Color, sec: Float, ph: Float) {
    scGlow(c, r * 2.2f, color.copy(alpha = 0.35f))
    val pulse = 1f + 0.12f * sin(sec * 3f + ph)
    drawArc(color.copy(alpha = 0.75f), 180f, 180f, true, c - Offset(r * pulse, r * 0.8f), Size(r * 2 * pulse, r * 1.6f))
    for (k in 0 until 4) {
        val x0 = c.x - r * 0.6f + k * r * 0.4f
        val path = Path().apply {
            moveTo(x0, c.y)
            var t = 0f
            while (t <= 1f) { lineTo(x0 + sin(t * 6f + sec * 3f + k + ph) * r * 0.18f, c.y + t * r * 1.8f); t += 0.1f }
        }
        drawPath(path, color.copy(alpha = 0.55f), style = Stroke(r * 0.1f, cap = StrokeCap.Round))
    }
}

// ───────────────────────── 장면들 ─────────────────────────

/** 🐹 기본: 분홍 하늘 · 흘러가는 구름 · 꽃 핀 언덕 */
private fun DrawScope.meadow(sec: Float) {
    sky(Color(0xFFFFE6F2), Color(0xFFEDE3FF), Color(0xFFDDF3E4))
    scGlow(Offset(size.width * 0.82f, size.height * 0.12f), size.width * 0.35f, Color(0x66FFF3B0))
    // 오른쪽 위에서 내려오는 햇살
    val sun = Offset(size.width * 0.9f, size.height * 0.2f)
    rotate(sec * 3f, sun) {
        for (i in 0 until 10) {
            val a = i * (2 * PI / 10).toFloat()
            drawLine(Color(0x33FFF3B0), sun, sun + Offset(cos(a) * size.width, sin(a) * size.width), size.width * 0.05f)
        }
    }
    driftingClouds(sec, Color(0xCCFFFFFF), 11)
    // 🦋 나비들이 팔랑팔랑 8자로
    val wings = listOf(Color(0xDDFF9EC8), Color(0xDDB8A6FF), Color(0xDDFFD36B), Color(0xDD8FD8FF))
    scSeeds(4, 13).forEachIndexed { i, p ->
        val a = sec * 0.35f * p.v + p.ph
        val o = Offset(size.width * (0.5f + 0.4f * sin(a)), size.height * (0.42f + 0.18f * sin(a * 2f) + p.y * 0.1f))
        scButterfly(o, 13f + p.s * 6f, wings[i], sin(sec * 12f + p.ph))
    }
    scHill(0.68f, 26f, 1.2f, 0.6f, Color(0xFFC9EBC9))
    scHill(0.74f, 20f, 1.8f, 2.1f, Color(0xFFB4E2B6))
    scSeeds(26, 12).forEach { p ->
        val x = p.x * size.width
        val y = size.height * (0.76f + p.y * 0.2f)
        val bob = sin(sec * 1.5f + p.ph) * 3f
        val c = listOf(Color(0xFFFF9EC8), Color(0xFFFFFFFF), Color(0xFFFFD86B), Color(0xFFC3B2FF))[(p.s * 4).toInt().coerceAtMost(3)]
        for (k in 0 until 5) {
            val a = k * 72f * PI.toFloat() / 180f + sec * 0.2f
            drawCircle(c, 5f, Offset(x + cos(a) * 6f, y + bob + sin(a) * 6f))
        }
        drawCircle(Color(0xFFFFC24D), 3.5f, Offset(x, y + bob))
    }
}

/** 🌸 핑크: 벚꽃잎이 흩날림 */
private fun DrawScope.sakura(sec: Float) {
    sky(Color(0xFFFFD6E8), Color(0xFFFFE9F3), Color(0xFFFFF5FA))
    scGlow(Offset(size.width * 0.5f, size.height * 0.45f), size.width * 0.7f, Color(0x55FFFFFF))
    // 위쪽 가지
    val branch = Path().apply {
        moveTo(-20f, size.height * 0.33f)
        cubicTo(size.width * 0.1f, size.height * 0.29f, size.width * 0.2f, size.height * 0.36f, size.width * 0.34f, size.height * 0.31f)
    }
    drawPath(branch, Color(0xFF9C6B7E), style = Stroke(10f, cap = StrokeCap.Round))
    scSeeds(14, 21).forEach { p ->
        val x = p.x * size.width * 0.38f
        val y = size.height * (0.29f + p.y * 0.07f)
        val fc = Offset(x, y)
        val fr = 20f + p.s * 14f
        rotate(p.ph * 57f + sin(sec + p.ph) * 8f, fc) {
            for (k in 0 until 5) {
                rotate(k * 72f, fc) {
                    drawOval(Color(0xFFFFB7D3), fc - Offset(fr * 0.42f, fr * 1.1f), Size(fr * 0.84f, fr * 1.1f))
                    drawOval(Color(0xFFFFE1EE), fc - Offset(fr * 0.2f, fr * 0.95f), Size(fr * 0.4f, fr * 0.6f))
                }
            }
        }
        drawCircle(Color(0xFFFF7EB3), fr * 0.28f, fc)
        drawCircle(Color(0xFFFFE082), fr * 0.12f, fc)
    }
    scFalling(scSeeds(42, 22), sec, 0.035f, 40f) { o, p ->
        rotate(sec * 60f * p.v + p.ph * 57f, o) {
            scale(1f, 0.55f + 0.45f * abs(cos(sec * 2f + p.ph)), o) {
                drawOval(Color(0xFFFF9EC4).copy(alpha = 0.85f), o - Offset(9f, 6f), Size(18f + p.s * 8f, 12f + p.s * 5f))
            }
        }
    }
    scHill(0.76f, 14f, 1.4f, 1f, Color(0xFFFFC9DE))
}

/** 🌙 까망: 별이 반짝이는 밤 · 초승달 (배신냥은 보랏빛) */
private fun DrawScope.moonNight(sec: Float, purple: Boolean) {
    if (purple) sky(Color(0xFF2B1240), Color(0xFF55306E), Color(0xFF8A5A9E)) else sky(Color(0xFF141A3A), Color(0xFF2E3570), Color(0xFF6B6AA8))
    // 은하수: 사선으로 흐르는 성운
    scSeeds(9, 33).forEach { p ->
        val k = p.x
        val o = Offset(size.width * (-0.1f + k * 1.2f), size.height * (0.62f - k * 0.45f) + (p.y - 0.5f) * 80f)
        scGlow(o, size.width * (0.18f + p.s * 0.12f), (if (p.s > 0.5f) Color(0xFFB39DFF) else Color(0xFFFF9EC8)).copy(alpha = 0.22f))
    }
    scSeeds(70, 31).forEach { p ->
        val o = Offset(p.x * size.width, p.y * size.height * 0.75f)
        val a = scTwinkle(sec, p)
        if (p.s > 0.85f) scSparkle(o, 7f + p.s * 4f, Color.White.copy(alpha = a)) else drawCircle(Color.White.copy(alpha = a * 0.9f), 1.5f + p.s * 2f, o)
    }
    val m = Offset(size.width * 0.8f, size.height * 0.34f)
    scGlow(m, size.width * 0.28f, Color(0x55FFF2C0))
    drawCircle(Color(0xFFFFF4C9), size.width * 0.09f, m)
    drawCircle(if (purple) Color(0xFF3A1C52) else Color(0xFF1C2350), size.width * 0.085f, m + Offset(size.width * 0.04f, -size.width * 0.02f))
    // 별똥별
    for (j in 0 until 3) {
        val k = scFrac(sec / (4f + j * 1.7f) + j * 0.37f)
        if (k < 0.18f) {
            val s = Offset(size.width * (0.1f + j * 0.25f + k * 3f), size.height * (0.3f + j * 0.06f + k * 1.2f))
            val tail = s - Offset(140f, 62f)
            drawLine(Brush.linearGradient(listOf(Color.White.copy(alpha = 0f), Color.White), tail, s), tail, s, 4f, StrokeCap.Round)
            scGlow(s, 16f, Color.White.copy(alpha = 0.8f))
        }
    }
    scHill(0.76f, 18f, 1.3f, 0.4f, if (purple) Color(0xFF3A1C52) else Color(0xFF1C2350))
    // 반딧불
    scRising(scSeeds(14, 32), sec, 0.01f, 30f) { o, p -> scGlow(o, 14f, Color(0xAAFFF59D).copy(alpha = 0.6f * scTwinkle(sec, p, 3f))) }
}

/** ❄️ 눈송이: 눈 내리는 은빛 언덕 (펭귄은 오로라까지) */
private fun DrawScope.snowField(sec: Float, aurora: Boolean) {
    sky(Color(0xFFB9DDF7), Color(0xFFDCEFFF), Color(0xFFF4FAFF))
    if (aurora) {
        for (i in 0 until 3) {
            val path = Path().apply {
                moveTo(0f, size.height * (0.12f + i * 0.06f))
                var x = 0f
                while (x <= size.width) {
                    lineTo(x, size.height * (0.12f + i * 0.06f) + sin(x / size.width * 6f + sec * 0.5f + i) * 24f)
                    x += 16f
                }
            }
            drawPath(path, listOf(Color(0x8866FFCC), Color(0x6688AAFF), Color(0x55CC88FF))[i], style = Stroke(36f, cap = StrokeCap.Round))
        }
    }
    scHill(0.66f, 30f, 1.1f, 1.2f, Color(0xFFE6F3FF))
    scHill(0.74f, 18f, 1.7f, 3f, Color.White)
    scFalling(scSeeds(70, 41), sec, 0.03f, 22f) { o, p ->
        if (p.s > 0.6f) scSnowflake(o, 8f + p.s * 10f, Color.White.copy(alpha = 0.95f), sec * 30f * p.v + p.ph * 57f)
        else drawCircle(Color.White.copy(alpha = 0.9f), 2.5f + p.s * 5f, o)
    }
}

/** ✨ 황금: 빙글 도는 햇살 + 금가루 */
private fun DrawScope.goldRays(sec: Float) {
    sky(Color(0xFFFFF1C2), Color(0xFFFFE08A), Color(0xFFFFC960))
    val c = Offset(size.width * 0.5f, size.height * 0.48f)
    rotate(sec * 6f, c) {
        for (i in 0 until 16) {
            val a = i * (2 * PI / 16).toFloat()
            val p = Path().apply {
                moveTo(c.x, c.y)
                lineTo(c.x + cos(a - 0.08f) * size.height, c.y + sin(a - 0.08f) * size.height)
                lineTo(c.x + cos(a + 0.08f) * size.height, c.y + sin(a + 0.08f) * size.height)
                close()
            }
            drawPath(p, Color(0x33FFFFFF))
        }
    }
    scGlow(c, size.width * 0.6f, Color(0x88FFFBE6))
    scRising(scSeeds(40, 51), sec, 0.012f, 30f) { o, p ->
        scSparkle(o, 6f + p.s * 10f, Color(0xFFFFF8DC).copy(alpha = scTwinkle(sec, p, 3f)))
    }
}

/** 🪙 복햄이: 붉은 비단 · 등불 · 떨어지는 금화 */
private fun DrawScope.luckyCoins(sec: Float) {
    sky(Color(0xFFD9363E), Color(0xFFF2675A), Color(0xFFFFB37A))
    scSeeds(5, 61).forEachIndexed { i, p ->
        val x = size.width * (0.1f + i * 0.2f)
        val sw = sin(sec * 1.2f + p.ph) * 4f
        val top = size.height * (0.0f)
        val y = size.height * (0.29f + (i % 2) * 0.05f)
        drawLine(Color(0xFF8B1E24), Offset(x, top), Offset(x + sw, y), 3f)
        scGlow(Offset(x + sw, y + 30f), 70f, Color(0x66FFE08A))
        drawOval(Color(0xFFFF4D4D), Offset(x + sw - 26f, y), Size(52f, 62f))
        drawRect(Color(0xFFFFD54F), Offset(x + sw - 16f, y - 4f), Size(32f, 8f))
        drawRect(Color(0xFFFFD54F), Offset(x + sw - 16f, y + 58f), Size(32f, 8f))
        drawLine(Color(0xFFFFD54F), Offset(x + sw, y + 66f), Offset(x + sw, y + 90f), 3f)
    }
    scFalling(scSeeds(26, 62), sec, 0.025f, 18f) { o, p ->
        val r = 12f + p.s * 8f
        scale(abs(cos(sec * 3f * p.v + p.ph)).coerceAtLeast(0.15f), 1f, o) {
            drawCircle(Color(0xFFFFC928), r, o)
            drawCircle(Color(0xFFE6A100), r * 0.62f, o, style = Stroke(3f))
            drawRect(Color(0xFFE6A100), o - Offset(r * 0.18f, r * 0.18f), Size(r * 0.36f, r * 0.36f))
        }
    }
    scHill(0.9f, 10f, 1f, 0f, Color(0x55FFFFFF))
}

/** 🌊 물햄스터: 바닷속 빛줄기 · 해초 · 떠오르는 물방울 */
private fun DrawScope.underwater(sec: Float) {
    sky(Color(0xFF7FD3F2), Color(0xFF3FA4D8), Color(0xFF1F6FAE))
    for (i in 0 until 5) {
        val x = size.width * (0.1f + i * 0.22f) + sin(sec * 0.3f + i) * 30f
        val p = Path().apply {
            moveTo(x - 30f, 0f); lineTo(x + 30f, 0f)
            lineTo(x + 120f, size.height * 0.8f); lineTo(x + 10f, size.height * 0.8f); close()
        }
        drawPath(p, Brush.verticalGradient(listOf(Color(0x44FFFFFF), Color(0x00FFFFFF)), 0f, size.height * 0.8f))
    }
    // 일렁이는 물빛 무늬
    scSeeds(18, 73).forEach { p ->
        val o = Offset(p.x * size.width + sin(sec * 0.8f + p.ph) * 20f, size.height * (0.05f + p.y * 0.6f))
        drawOval(Color.White.copy(alpha = 0.08f + 0.06f * sin(sec * 2f + p.ph)), o - Offset(40f, 12f), Size(80f + p.s * 60f, 22f), style = Stroke(3f))
    }
    // 🎐 해파리
    scSeeds(3, 74).forEachIndexed { i, p ->
        val y = size.height * (0.72f - scFrac(sec * 0.012f * p.v + p.y) * 0.5f)
        val x = size.width * (0.15f + i * 0.35f) + sin(sec * 0.7f + p.ph) * 20f
        scJelly(Offset(x, y), 20f + p.s * 10f, listOf(Color(0xFFFFB3E6), Color(0xFFB3E5FF), Color(0xFFD7B3FF))[i], sec, p.ph)
    }
    // 모래 바닥
    scHill(0.76f, 12f, 1.2f, 0.5f, Color(0xFFF2DDA4))
    // 해초
    scSeeds(9, 71).forEach { p ->
        val bx = p.x * size.width
        val hgt = size.height * (0.14f + p.s * 0.14f)
        val path = Path().apply {
            moveTo(bx, size.height * 0.8f)
            var k = 0f
            while (k <= 1f) {
                lineTo(bx + sin(k * 5f + sec * 1.4f + p.ph) * 18f * k, size.height * 0.8f - hgt * k)
                k += 0.05f
            }
        }
        drawPath(path, Color(0xFF2FA36B).copy(alpha = 0.9f), style = Stroke(12f + p.s * 6f, cap = StrokeCap.Round))
    }
    scRising(scSeeds(36, 72), sec, 0.03f, 16f) { o, p ->
        val r = 5f + p.s * 14f
        drawCircle(Color.White.copy(alpha = 0.55f), r, o, style = Stroke(2.5f))
        drawCircle(Color.White.copy(alpha = 0.7f), r * 0.25f, o + Offset(-r * 0.35f, -r * 0.35f))
    }
}

/** 🎋 출석 햄스터: 대나무 숲 · 떨어지는 댓잎 */
private fun DrawScope.bamboo(sec: Float) {
    sky(Color(0xFFE6F7D9), Color(0xFFC9EBB8), Color(0xFFA8DB9A))
    scGlow(Offset(size.width * 0.5f, size.height * 0.4f), size.width * 0.8f, Color(0x55FFFFF0))
    scSeeds(9, 81).forEach { p ->
        val x = p.x * size.width
        val w = 16f + p.s * 18f
        val sway = sin(sec * 0.6f + p.ph) * 6f
        val col = Color(0xFF6DBE5A).copy(alpha = 0.45f + p.s * 0.45f)
        drawRect(col, Offset(x + sway - w / 2, 0f), Size(w, size.height))
        var y = p.y * 120f
        while (y < size.height) {
            drawRect(Color(0xFF4F9E40).copy(alpha = col.alpha), Offset(x + sway - w / 2 - 2f, y), Size(w + 4f, 5f))
            y += 150f
        }
    }
    scFalling(scSeeds(22, 82), sec, 0.02f, 50f) { o, p ->
        rotate(sin(sec * 1.5f + p.ph) * 50f + 30f, o) {
            drawOval(Color(0xFF58B24A), o - Offset(16f, 4f), Size(32f + p.s * 10f, 9f))
        }
    }
    scHill(0.9f, 12f, 1.5f, 0.3f, Color(0xFF8BCB7B))
}

/** 🔥 불꽃 햄스터: 노을 · 화산 실루엣 · 올라가는 불티 */
private fun DrawScope.embers(sec: Float) {
    sky(Color(0xFF3A0B1A), Color(0xFFB2262A), Color(0xFFFF8A3D))
    scGlow(Offset(size.width * 0.5f, size.height * 1.0f), size.width * 0.9f, Color(0x99FFC04D))
    val m = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, size.height * 0.86f)
        lineTo(size.width * 0.3f, size.height * 0.74f)
        lineTo(size.width * 0.42f, size.height * 0.8f)
        lineTo(size.width * 0.7f, size.height * 0.7f)
        lineTo(size.width, size.height * 0.84f)
        lineTo(size.width, size.height)
        close()
    }
    drawPath(m, Color(0xFF2A0A12))
    scRising(scSeeds(48, 91), sec, 0.04f, 26f) { o, p ->
        val a = scTwinkle(sec, p, 5f)
        scGlow(o, 10f + p.s * 14f, Color(0xFFFFB13B).copy(alpha = 0.7f * a))
        drawCircle(Color(0xFFFFF0B3).copy(alpha = a), 2f + p.s * 3f, o)
    }
}

/** 🎀 연승 햄스터: 하늘에서 쏟아지는 리본 · 꽃가루 */
private fun DrawScope.confetti(sec: Float) {
    sky(Color(0xFFFFF1F7), Color(0xFFE9F0FF), Color(0xFFFFF7E0))
    driftingClouds(sec, Color(0xAAFFFFFF), 101, n = 3)
    val cols = listOf(Color(0xFFFF6FA8), Color(0xFF7C6CF2), Color(0xFFFFC94D), Color(0xFF4DD0A8), Color(0xFF5AB4FF))
    scFalling(scSeeds(60, 102), sec, 0.03f, 30f) { o, p ->
        rotate(sec * 120f * p.v + p.ph * 57f, o) {
            scale(1f, abs(cos(sec * 3f + p.ph)).coerceAtLeast(0.2f), o) {
                drawRect(cols[(p.s * cols.size).toInt().coerceAtMost(cols.size - 1)], o - Offset(6f, 3f), Size(14f, 7f))
            }
        }
    }
}

/** 🏰 기사 햄스터: 성 실루엣 · 펄럭이는 깃발 */
private fun DrawScope.castle(sec: Float) {
    sky(Color(0xFF8EC5FF), Color(0xFFCFE6FF), Color(0xFFF2F7FF))
    driftingClouds(sec, Color(0xCCFFFFFF), 111)
    val base = size.height * 0.80f
    val stone = Color(0xFF9AA6C2)
    // 성벽 + 탑
    drawRect(stone, Offset(size.width * 0.12f, base - size.height * 0.08f), Size(size.width * 0.76f, size.height * 0.2f))
    listOf(0.1f, 0.42f, 0.74f).forEachIndexed { i, fx ->
        val tw = size.width * 0.16f
        val th = size.height * (if (i == 1) 0.2f else 0.15f)
        val x = size.width * fx
        drawRect(stone, Offset(x, base - th), Size(tw, th + size.height * 0.2f))
        // 성가퀴
        for (k in 0 until 4) drawRect(stone, Offset(x + k * tw / 3.5f, base - th - 16f), Size(tw / 7f, 16f))
        // 깃발
        val pole = Offset(x + tw / 2, base - th - 16f)
        drawLine(Color(0xFF5A5F73), pole, pole - Offset(0f, 70f), 4f)
        val wave = sin(sec * 4f + i) * 8f
        val f = Path().apply {
            moveTo(pole.x, pole.y - 70f)
            quadraticTo(pole.x + 25f, pole.y - 72f + wave, pole.x + 50f, pole.y - 62f)
            lineTo(pole.x, pole.y - 45f)
            close()
        }
        drawPath(f, listOf(Color(0xFFFF6F91), Color(0xFF7C6CF2), Color(0xFFFFC94D))[i])
        // 창문
        drawRoundRect(Color(0xFF5A6482), Offset(x + tw * 0.38f, base - th * 0.6f), Size(tw * 0.24f, th * 0.3f), androidx.compose.ui.geometry.CornerRadius(tw * 0.12f))
    }
    scHill(0.9f, 12f, 1.2f, 0.7f, Color(0xFF9ED7A0))
}

/** 🌀 변신 햄스터: 색이 계속 바뀌는 몽글몽글 방울 */
private fun DrawScope.morphBlobs(sec: Float) {
    val hue = (sec * 12f) % 360f
    sky(Color.hsv(hue, 0.25f, 1f), Color.hsv((hue + 60f) % 360f, 0.22f, 1f), Color.hsv((hue + 120f) % 360f, 0.25f, 1f))
    scSeeds(8, 121).forEach { p ->
        val c = Offset(
            size.width * (0.5f + 0.42f * sin(sec * 0.12f * p.v + p.ph)),
            size.height * (0.5f + 0.42f * cos(sec * 0.09f * p.v + p.ph * 1.3f)),
        )
        scGlow(c, size.width * (0.25f + p.s * 0.25f), Color.hsv((hue + p.s * 360f) % 360f, 0.5f, 1f, 0.55f))
    }
    scRising(scSeeds(18, 122), sec, 0.015f, 20f) { o, p -> scSparkle(o, 8f + p.s * 6f, Color.White.copy(alpha = scTwinkle(sec, p))) }
}

/** 💎 보물 햄스터: 동굴 속 보석 반짝임 */
private fun DrawScope.treasureCave(sec: Float) {
    sky(Color(0xFF3B2A4D), Color(0xFF5E456E), Color(0xFF8A6A4E))
    scGlow(Offset(size.width * 0.5f, size.height * 0.78f), size.width * 0.8f, Color(0x88FFD36B))
    // 금화 더미
    scSeeds(40, 131).forEach { p ->
        val o = Offset(size.width * (0.05f + p.x * 0.9f), size.height * (0.74f + p.y * 0.2f) - (1f - abs(p.x - 0.5f) * 2f) * 60f)
        drawOval(Color(0xFFFFC928), o - Offset(16f, 6f), Size(32f, 12f))
        drawOval(Color(0xFFE6A100), o - Offset(16f, 6f), Size(32f, 12f), style = Stroke(2f))
    }
    val gems = listOf(Color(0xFFFF5A8A), Color(0xFF5AD1FF), Color(0xFF7CFF9E), Color(0xFFB98CFF))
    scSeeds(16, 132).forEach { p ->
        val o = Offset(p.x * size.width, size.height * (0.05f + p.y * 0.6f))
        val a = scTwinkle(sec, p, 2.5f)
        scGlow(o, 30f, gems[(p.s * 4).toInt().coerceAtMost(3)].copy(alpha = 0.4f * a))
        scSparkle(o, 6f + 8f * a, Color.White.copy(alpha = a))
    }
}

/** 🔮 예언 햄스터: 우주 · 천천히 도는 별자리 고리 */
private fun DrawScope.cosmos(sec: Float) {
    sky(Color(0xFF120A2E), Color(0xFF2C1660), Color(0xFF5B2C8C))
    scGlow(Offset(size.width * 0.2f, size.height * 0.3f), size.width * 0.6f, Color(0x447C6CF2))
    scGlow(Offset(size.width * 0.85f, size.height * 0.75f), size.width * 0.5f, Color(0x44FF6FA8))
    scSeeds(90, 141).forEach { p ->
        drawCircle(Color.White.copy(alpha = scTwinkle(sec, p) * 0.9f), 1f + p.s * 2.2f, Offset(p.x * size.width, p.y * size.height))
    }
    val c = Offset(size.width * 0.5f, size.height * 0.48f)
    val r = size.width * 0.46f
    rotate(sec * 4f, c) {
        drawCircle(Color(0x55C9B6FF), r, c, style = Stroke(2f))
        drawCircle(Color(0x33C9B6FF), r * 0.8f, c, style = Stroke(1.5f))
        for (i in 0 until 12) {
            val a = i * (2 * PI / 12).toFloat()
            scSparkle(Offset(c.x + cos(a) * r, c.y + sin(a) * r), 9f, Color(0xCCFFF2B0))
        }
    }
}

/** 💞 쌍둥이 햄스터: 두 빛깔로 나뉜 하늘 · 떠오르는 하트 */
private fun DrawScope.twinHearts(sec: Float) {
    drawRect(Brush.horizontalGradient(listOf(Color(0xFFFFD1E6), Color(0xFFF3E6FF), Color(0xFFCFE4FF))))
    scRising(scSeeds(30, 151), sec, 0.02f, 24f) { o, p ->
        scHeart(o, 10f + p.s * 14f, (if (p.x < 0.5f) Color(0xFFFF7EB3) else Color(0xFF7FA8FF)).copy(alpha = 0.55f + p.s * 0.35f))
    }
    scHill(0.9f, 12f, 1f, 0f, Color(0x66FFFFFF))
}

/** 🎄 산타 햄스터: 눈 내리는 밤 · 반짝이는 전구 줄 */
private fun DrawScope.christmas(sec: Float) {
    sky(Color(0xFF16324F), Color(0xFF24507A), Color(0xFF3E78A8))
    // 전구 줄 두 가닥
    val bulbs = listOf(Color(0xFFFF5252), Color(0xFFFFD54F), Color(0xFF69F0AE), Color(0xFF40C4FF))
    for (row in 0 until 2) {
        val y0 = size.height * (0.28f + row * 0.05f)
        val n = 9
        var prev = Offset(0f, y0)
        for (i in 0..n) {
            val x = size.width * i / n
            val y = y0 + sin(i.toFloat() / n * PI.toFloat()) * 40f
            val o = Offset(x, y)
            if (i > 0) drawLine(Color(0xFF1B3A2A), prev, o, 3f)
            prev = o
            val on = ((sec * 2f).toInt() + i + row) % 2 == 0
            val c = bulbs[(i + row) % bulbs.size]
            if (on) scGlow(o + Offset(0f, 12f), 26f, c.copy(alpha = 0.6f))
            drawOval(c.copy(alpha = if (on) 1f else 0.55f), o + Offset(-6f, 4f), Size(12f, 18f))
        }
    }
    // 트리 실루엣
    scSeeds(5, 161).forEach { p ->
        val x = p.x * size.width
        val hgt = size.height * (0.12f + p.s * 0.1f)
        val b = size.height * 0.78f
        val tree = Path().apply { moveTo(x, b - hgt); lineTo(x + hgt * 0.35f, b); lineTo(x - hgt * 0.35f, b); close() }
        drawPath(tree, Color(0xFF1E5B3E))
    }
    scHill(0.76f, 14f, 1.3f, 0.5f, Color(0xFFEFF6FF))
    scFalling(scSeeds(60, 162), sec, 0.025f, 20f) { o, p -> drawCircle(Color.White.copy(alpha = 0.9f), 2f + p.s * 4.5f, o) }
}

/**
 * 🎍 신년 햄스터: 새해 아침. 분홍빛 새벽 하늘에 떠오르는 해돋이, 눈 덮인 산과 소나무,
 * 하늘 높이 나는 방패연·가오리연, 소복소복 내리는 눈
 */
private fun DrawScope.newYearMorning(sec: Float) {
    val w = size.width
    val h = size.height
    // 새벽 하늘: 맑은 하늘색 → 복숭아빛 → 노을빛
    drawRect(Brush.verticalGradient(listOf(Color(0xFF9FD4FF), Color(0xFFCFE6FF), Color(0xFFFFE3EC), Color(0xFFFFD2B0)), 0f, h * 0.72f))
    // 🌅 해돋이: 산 뒤에서 떠오르는 해 + 햇무리와 햇살
    val sun = Offset(w * 0.5f, h * 0.64f)
    rotate(sec * 2f, sun) {
        for (i in 0 until 18) {
            val a = i * (2 * PI / 18).toFloat()
            val ray = Path().apply {
                moveTo(sun.x, sun.y)
                lineTo(sun.x + cos(a - 0.05f) * h, sun.y + sin(a - 0.05f) * h)
                lineTo(sun.x + cos(a + 0.05f) * h, sun.y + sin(a + 0.05f) * h)
                close()
            }
            drawPath(ray, Brush.radialGradient(listOf(Color(0x55FFE9A8), Color(0x00FFE9A8)), sun, h * 0.7f))
        }
    }
    scGlow(sun, w * 0.75f, Color(0x88FFD59A))
    scGlow(sun, w * 0.3f, Color(0xCCFFF1C9))
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6D6), Color(0xFFFFB36B)), sun, w * 0.16f), w * 0.16f, sun)
    // 엷은 새벽 구름 띠
    scSeeds(5, 191).forEach { p ->
        val cw = w * (0.4f + p.s * 0.3f)
        val x = scFrac(p.x + sec * 0.004f * p.v) * (w + cw * 2) - cw
        drawOval(Color(0x88FFFFFF), Offset(x, h * (0.36f + p.y * 0.18f)), Size(cw, 14f + p.s * 14f))
    }
    // ⛰ 멀리 눈 덮인 산
    val far = Path().apply {
        moveTo(0f, h * 0.66f)
        lineTo(w * 0.18f, h * 0.55f); lineTo(w * 0.32f, h * 0.62f); lineTo(w * 0.62f, h * 0.5f)
        lineTo(w * 0.82f, h * 0.6f); lineTo(w, h * 0.54f); lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(far, Brush.verticalGradient(listOf(Color(0xFFB9C8EA), Color(0xFFDDE6F7)), h * 0.5f, h * 0.7f))
    listOf(Triple(0.18f, 0.55f, 0.07f), Triple(0.62f, 0.5f, 0.1f), Triple(1f, 0.54f, 0.08f)).forEach { (fx, fy, sz) ->
        val cap = Path().apply {
            moveTo(w * fx, h * fy)
            lineTo(w * (fx - sz), h * (fy + sz * 0.5f)); lineTo(w * (fx - sz * 0.4f), h * (fy + sz * 0.38f))
            lineTo(w * fx, h * (fy + sz * 0.55f)); lineTo(w * (fx + sz * 0.4f), h * (fy + sz * 0.38f))
            lineTo(w * (fx + sz), h * (fy + sz * 0.5f)); close()
        }
        drawPath(cap, Color.White)
    }
    scHill(0.70f, 22f, 1.1f, 0.8f, Color(0xFFEAF2FF))
    scHill(0.76f, 16f, 1.6f, 2.4f, Color.White)
    // 🌲 눈 쌓인 소나무 (양옆)
    listOf(0.06f to 0.17f, 0.2f to 0.12f, 0.82f to 0.16f, 0.95f to 0.12f).forEach { (fx, sz) ->
        snowyPine(Offset(w * fx, h * 0.79f), h * sz, sin(sec * 0.8f + fx * 9f) * 2f)
    }
    // 🪁 연: 줄이 아래로 늘어지고 꼬리가 바람에 살랑
    kite(sec, Offset(w * 0.22f, h * 0.38f), w * 0.07f, Color(0xFFFF6B6B), Color(0xFF4D7CFE), shield = true, ph = 0f)
    kite(sec, Offset(w * 0.8f, h * 0.32f), w * 0.06f, Color(0xFFFFC94D), Color(0xFFFF6FA8), shield = false, ph = 1.7f)
    kite(sec, Offset(w * 0.52f, h * 0.27f), w * 0.045f, Color(0xFF6BD49A), Color(0xFF4D7CFE), shield = false, ph = 3.1f)
    // ❄️ 소복소복 눈
    scFalling(scSeeds(70, 192), sec, 0.022f, 26f) { o, p ->
        if (p.s > 0.75f) scSnowflake(o, 7f + p.s * 8f, Color.White.copy(alpha = 0.95f), sec * 25f + p.ph * 57f)
        else drawCircle(Color.White.copy(alpha = 0.92f), 2.5f + p.s * 4f, o)
    }
}

/** 🌲 눈 쌓인 소나무: 세 층 잎 + 층마다 눈 */
private fun DrawScope.snowyPine(base: Offset, hgt: Float, sway: Float) {
    drawRect(Color(0xFF7A5638), Offset(base.x - hgt * 0.05f, base.y - hgt * 0.12f), Size(hgt * 0.1f, hgt * 0.14f))
    for (k in 0 until 3) {
        val top = base.y - hgt * (0.35f + k * 0.25f)
        val half = hgt * (0.36f - k * 0.08f)
        val bottom = top + hgt * 0.4f
        val tip = Offset(base.x + sway * (k + 1), top)
        val layer = Path().apply { moveTo(tip.x, tip.y); lineTo(base.x + half, bottom); lineTo(base.x - half, bottom); close() }
        drawPath(layer, Color(0xFF2F7D5B))
        val snow = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(base.x + half * 0.55f, top + hgt * 0.22f)
            quadraticTo(base.x, top + hgt * 0.3f, base.x - half * 0.55f, top + hgt * 0.22f)
            close()
        }
        drawPath(snow, Color.White)
        drawOval(Color.White, Offset(base.x - half, bottom - hgt * 0.05f), Size(half * 2, hgt * 0.08f))
    }
}

/** 🪁 연 하나: 방패연(네모 + 가운데 구멍) 또는 가오리연(마름모) + 꼬리 + 연줄 */
private fun DrawScope.kite(sec: Float, at: Offset, r: Float, main: Color, sub: Color, shield: Boolean, ph: Float) {
    val c = at + Offset(sin(sec * 0.6f + ph) * r * 0.8f, cos(sec * 0.5f + ph) * r * 0.5f)
    val tilt = sin(sec * 0.9f + ph) * 10f
    // 연줄: 화면 아래로 늘어짐
    val line = Path().apply {
        moveTo(c.x, c.y + r * 0.6f)
        quadraticTo(c.x + r * 1.5f, size.height * 0.62f, c.x + r * 0.6f, size.height * 0.85f)
    }
    drawPath(line, Color(0xAAFFFFFF), style = Stroke(2f))
    // 꼬리: 살랑이는 리본
    fun tailAt(t: Float) = Offset(c.x + sin(t * 7f - sec * 4f + ph) * r * 0.5f * t, c.y + r + t * r * 4.5f)
    val tail = Path().apply {
        moveTo(c.x, c.y + r)
        var t = 0f
        while (t <= 1f) { val o = tailAt(t); lineTo(o.x, o.y); t += 0.05f }
    }
    drawPath(tail, sub, style = Stroke(r * 0.12f, cap = StrokeCap.Round))
    if (!shield) for (k in 1..3) drawCircle(main, r * 0.14f, tailAt(k / 3.5f))
    rotate(tilt, c) {
        scGlow(c, r * 2f, Color.White.copy(alpha = 0.35f))
        if (shield) {
            drawRect(Color(0xFFFFFBF2), c - Offset(r * 0.8f, r), Size(r * 1.6f, r * 2f))
            drawRect(main, c - Offset(r * 0.8f, r), Size(r * 1.6f, r * 0.45f))
            drawCircle(sub, r * 0.38f, c + Offset(0f, r * 0.1f))
            drawCircle(Color(0xFFCFE6FF), r * 0.28f, c + Offset(0f, r * 0.1f))
            drawLine(Color(0xFF7A5638), c - Offset(r * 0.8f, r), c + Offset(r * 0.8f, r), 1.5f)
            drawLine(Color(0xFF7A5638), c + Offset(r * 0.8f, -r), c + Offset(-r * 0.8f, r), 1.5f)
            drawRect(Color(0xFF7A5638), c - Offset(r * 0.8f, r), Size(r * 1.6f, r * 2f), style = Stroke(1.5f))
        } else {
            val top = c - Offset(0f, r * 1.1f)
            val bottom = c + Offset(0f, r)
            val left = c - Offset(r, r * 0.1f)
            val right = c + Offset(r, -r * 0.1f)
            drawPath(Path().apply { moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(bottom.x, bottom.y); close() }, main)
            drawPath(Path().apply { moveTo(top.x, top.y); lineTo(left.x, left.y); lineTo(bottom.x, bottom.y); close() }, sub)
            drawLine(Color(0xFF7A5638), top, bottom, 1.5f)
            drawLine(Color(0xFF7A5638), left, right, 1.5f)
        }
    }
}

/** 🌈 유니콘 햄스터: 무지개 · 몽실 구름 · 반짝이 */
private fun DrawScope.rainbowSky(sec: Float) {
    sky(Color(0xFFFFE3F3), Color(0xFFE6E0FF), Color(0xFFDDF6FF))
    val c = Offset(size.width * 0.5f, size.height * 0.62f)
    val rainbow = listOf(Color(0xFFFF8FA3), Color(0xFFFFC27A), Color(0xFFFFEA80), Color(0xFF9EE6A0), Color(0xFF8CCBFF), Color(0xFFB79CFF))
    rainbow.forEachIndexed { i, col ->
        val r = size.width * (0.62f - i * 0.045f)
        drawArc(col.copy(alpha = 0.75f), 180f, 180f, false, c - Offset(r, r), Size(r * 2, r * 2), style = Stroke(size.width * 0.045f))
    }
    driftingClouds(sec, Color(0xEEFFFFFF), 181, n = 5, top = 0.55f, band = 0.12f)
    scFalling(scSeeds(30, 182), sec, 0.015f, 20f) { o, p ->
        scSparkle(o, 6f + p.s * 9f, listOf(Color(0xFFFFFFFF), Color(0xFFFFD6F0), Color(0xFFD9CCFF))[(p.s * 3).toInt().coerceAtMost(2)].copy(alpha = scTwinkle(sec, p)))
    }
}
