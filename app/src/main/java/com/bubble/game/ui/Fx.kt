package com.bubble.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bubble.game.data.OnlineRepository
import com.bubble.game.game.Animal
import com.bubble.game.game.Side
import com.bubble.game.i18n.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// ======================= 캐릭터별 이펙트 테마 =======================

/** 터질 때·날아갈 때 흩뿌리는 모양 */
enum class FxShape { STAR, HEART, PAW, SNOW, COIN, BONE, LEAF, CLOUD, MOON, SEED, INK, FLAME, ICE, DROP, FLAG, STAMP, SHURIKEN }

/** 캐릭터마다 다른 반짝이 색과 모양, 터질 때 붙는 이모지 */
data class FxTheme(val colors: List<Color>, val shapes: List<FxShape>, val emoji: String) {
    val main: Color get() = colors.first()
}

fun fxTheme(side: Side, skin: Animal?): FxTheme = when (skin ?: if (com.bubble.game.game.SideLook.of(side) == Side.CAT) null else Animal.HAMSTER) {
    null -> FxTheme(listOf(Color(0xFFFF9A3C), Color(0xFFFFC94D), Color.White, Color(0xFFFFD3A8)), listOf(FxShape.PAW, FxShape.STAR), "🐾")
    Animal.HAMSTER -> FxTheme(listOf(Color(0xFFB98CFF), Color(0xFFFF9EC7), Color.White, Color(0xFFFFE3A3)), listOf(FxShape.SEED, FxShape.HEART, FxShape.STAR), "🌻")
    Animal.PINK_CAT -> FxTheme(listOf(Color(0xFFFF4FA0), Color(0xFFFFA8D2), Color.White, Color(0xFFFFD6EC)), listOf(FxShape.HEART, FxShape.STAR), "💗")
    Animal.BLACK_CAT -> FxTheme(listOf(Color(0xFF7A4DFF), Color(0xFFFFD54A), Color.White, Color(0xFF3B2A6B)), listOf(FxShape.MOON, FxShape.STAR), "🌙")
    Animal.SNOW_HAMSTER -> FxTheme(listOf(Color(0xFF5CC8FF), Color(0xFFBFE9FF), Color.White, Color(0xFF9AB8FF)), listOf(FxShape.SNOW, FxShape.STAR), "❄️")
    Animal.GOLD_HAMSTER -> FxTheme(listOf(Color(0xFFFFB800), Color(0xFFFFE680), Color.White, Color(0xFFFF9F1C)), listOf(FxShape.COIN, FxShape.STAR), "✨")
    Animal.OCTOPUS -> FxTheme(listOf(Color(0xFF4FC3F7), Color(0xFFB3E5FC), Color(0xFF29B6F6), Color.White), listOf(FxShape.DROP, FxShape.STAR), "💧")
    Animal.PENGUIN -> FxTheme(listOf(Color(0xFF7FD3FF), Color.White, Color(0xFF5CC8FF), Color(0xFFBFE9FF)), listOf(FxShape.ICE, FxShape.SNOW, FxShape.STAR), "🐧")
    Animal.PANDA -> FxTheme(listOf(Color(0xFFE53935), Color(0xFFFFD54F), Color.White, Color(0xFFFF8A80)), listOf(FxShape.STAMP, FxShape.STAR, FxShape.HEART), "💮")
    Animal.DRAGON -> FxTheme(listOf(Color(0xFFFF6A2B), Color(0xFFFFC21A), Color(0xFFFF2D55), Color.White), listOf(FxShape.FLAME, FxShape.STAR), "🔥")
    Animal.RABBIT -> FxTheme(listOf(Color(0xFFE53935), Color.White, Color(0xFFFFC94D), Color(0xFF64B5F6)), listOf(FxShape.FLAG, FxShape.STAR), "🚩")
    Animal.UNICORN -> FxTheme(listOf(Color(0xFFFF7EB3), Color(0xFFFFE066), Color(0xFF7FC8FF), Color(0xFFB98CFF), Color(0xFF7DDB9B), Color.White), listOf(FxShape.STAR, FxShape.HEART), "🌈")
    Animal.KNIGHT -> FxTheme(listOf(Color(0xFF8FB8F0), Color(0xFFD9E6F7), Color.White, Color(0xFFB9A3F0)), listOf(FxShape.STAR, FxShape.ICE), "🛡️")
    Animal.MORPH -> FxTheme(listOf(Color(0xFF8FAE6B), Color(0xFFC9B98A), Color(0xFF6E8B4E), Color.White), listOf(FxShape.LEAF, FxShape.STAR), "🍃")
    Animal.TREASURE -> FxTheme(listOf(Color(0xFFFFC21A), Color(0xFF9FE3FF), Color(0xFFD9B8FF), Color.White), listOf(FxShape.COIN, FxShape.STAR), "💎")
    Animal.ORACLE -> FxTheme(listOf(Color(0xFFB39DFF), Color(0xFF8FD3FF), Color(0xFFFFE680), Color.White), listOf(FxShape.STAR, FxShape.MOON), "🔮")
    Animal.SANTA -> FxTheme(listOf(Color(0xFFE5303F), Color.White, Color(0xFF4CAF50), Color(0xFFFFD54F)), listOf(FxShape.SNOW, FxShape.STAR, FxShape.HEART), "🎁")
    Animal.NEW_YEAR -> FxTheme(listOf(Color(0xFFE5303F), Color(0xFFFFC21A), Color(0xFFFF9EC7), Color.White), listOf(FxShape.COIN, FxShape.STAMP, FxShape.STAR), "🧧")
    Animal.CROWN -> FxTheme(listOf(Color(0xFFFFC21A), Color(0xFFE5303F), Color(0xFFFFE680), Color.White), listOf(FxShape.COIN, FxShape.STAR, FxShape.HEART), "👑")
    Animal.SPACE -> FxTheme(listOf(Color(0xFFB39DFF), Color(0xFF8FD3FF), Color(0xFFFFE680), Color(0xFFFFB3E6), Color.White), listOf(FxShape.STAR, FxShape.MOON), "🌌")
    Animal.PIRATE -> FxTheme(listOf(Color(0xFF29B6F6), Color(0xFFFFC21A), Color(0xFFB3E5FC), Color.White), listOf(FxShape.COIN, FxShape.DROP, FxShape.STAR), "🏴‍☠️")
    Animal.TWIN -> FxTheme(listOf(Color(0xFFFF9EC7), Color(0xFFC6A8FF), Color(0xFFFFD7A8), Color.White), listOf(FxShape.HEART, FxShape.STAR), "💞")
    Animal.TRAITOR_CAT -> FxTheme(listOf(Color(0xFFFF8C96), Color(0xFFFFE482), Color(0xFF8CC3FF), Color(0xFFA0E1A0), Color.White), listOf(FxShape.PAW, FxShape.STAR), "🐱")
    Animal.LUCKY_CAT -> FxTheme(listOf(Color(0xFFFFC21A), Color(0xFFE5303F), Color.White, Color(0xFFFFE680)), listOf(FxShape.COIN, FxShape.STAR, FxShape.HEART), "💰")
    Animal.STRAY_CAT -> FxTheme(listOf(Color(0xFFFFB3C6), Color(0xFFFFC21A), Color(0xFFB8E0FF), Color(0xFFC8F0B8), Color.White), listOf(FxShape.COIN, FxShape.PAW, FxShape.HEART), "🪙")
    Animal.NINJA_CAT -> FxTheme(listOf(Color(0xFF6CC3A0), Color(0xFF3A3F4B), Color(0xFFFFB3D6), Color.White), listOf(FxShape.STAR, FxShape.LEAF, FxShape.CLOUD), "🥷")
    Animal.SPY_CAT -> FxTheme(listOf(Color(0xFFB79CFF), Color(0xFFE8D3A2), Color(0xFF3A3F4B), Color(0xFFFFE680), Color.White), listOf(FxShape.STAR, FxShape.MOON, FxShape.PAW), "🕶️")
    Animal.YARN_CAT -> FxTheme(listOf(Color(0xFFFF9EC7), Color(0xFF9ED8FF), Color(0xFFFFE07A), Color(0xFFB8E6B0), Color(0xFFC9A8FF)), listOf(FxShape.HEART, FxShape.PAW, FxShape.STAR), "🧶")
    Animal.BOX_CAT -> FxTheme(listOf(Color(0xFFE2B77A), Color(0xFFFFE6B8), Color(0xFFFFB3C6), Color(0xFFFFE680), Color.White), listOf(FxShape.STAR, FxShape.HEART, FxShape.PAW), "📦")
    Animal.NIGHT_CAT -> FxTheme(listOf(Color(0xFF7D6BD1), Color(0xFFFFE07A), Color(0xFFB8B0F0), Color.White), listOf(FxShape.MOON, FxShape.STAR), "🌙")
    Animal.NINE_CAT -> FxTheme(listOf(Color(0xFFFF9EC7), Color(0xFF8FD3FF), Color(0xFFC9A8FF), Color(0xFFFFC97A), Color.White), listOf(FxShape.FLAME, FxShape.STAR, FxShape.HEART), "🔥")
    Animal.SHEEP -> FxTheme(listOf(Color(0xFF9EC9FF), Color.White, Color(0xFFFFC2DE), Color(0xFFE8F1FF)), listOf(FxShape.CLOUD, FxShape.STAR), "☁️")
    Animal.DOG -> FxTheme(listOf(Color(0xFFC98A4B), Color(0xFF7FD3FF), Color.White, Color(0xFFFFE0B0)), listOf(FxShape.BONE, FxShape.PAW, FxShape.STAR), "🦴")
    Animal.GIRAFFE -> FxTheme(listOf(Color(0xFFFFC53D), Color(0xFF6CCB5F), Color(0xFFD9893A), Color.White), listOf(FxShape.LEAF, FxShape.STAR), "🍃")
}

/** [shape]을 [c]에 반지름 [r]로 그림 */
fun DrawScope.fxShape(shape: FxShape, c: Offset, r: Float, color: Color, rot: Float = 0f) {
    if (r <= 0.3f || color.alpha <= 0.01f) return
    rotate(rot, pivot = c) {
        when (shape) {
            FxShape.STAR -> {
                sparkle(c, r * 1.25f, color)
                drawCircle(Color.White.copy(alpha = color.alpha * 0.9f), r * 0.22f, c)
            }
            FxShape.HEART -> {
                val p = Path().apply {
                    moveTo(c.x, c.y + r * 0.9f)
                    cubicTo(c.x - r * 1.6f, c.y - r * 0.2f, c.x - r * 0.6f, c.y - r * 1.3f, c.x, c.y - r * 0.45f)
                    cubicTo(c.x + r * 0.6f, c.y - r * 1.3f, c.x + r * 1.6f, c.y - r * 0.2f, c.x, c.y + r * 0.9f)
                    close()
                }
                drawPath(p, color)
                drawCircle(Color.White.copy(alpha = color.alpha * 0.7f), r * 0.2f, c + Offset(-r * 0.45f, -r * 0.35f))
            }
            FxShape.PAW -> {
                drawOval(color, Offset(c.x - r * 0.55f, c.y - r * 0.05f), Size(r * 1.1f, r * 0.9f))
                for ((dx, dy) in listOf(-0.62f to -0.3f, -0.22f to -0.72f, 0.22f to -0.72f, 0.62f to -0.3f)) {
                    drawCircle(color, r * 0.26f, c + Offset(dx * r, dy * r))
                }
            }
            FxShape.SNOW -> {
                val w = r * 0.22f
                for (k in 0 until 3) {
                    val a = k * PI / 3
                    val d = Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
                    drawLine(color, c - d, c + d, w, StrokeCap.Round)
                    for (s in listOf(-1f, 1f)) {
                        val tip = c + d * (0.6f * s)
                        val b1 = Offset((cos(a + 0.7) * r * 0.32f).toFloat(), (sin(a + 0.7) * r * 0.32f).toFloat())
                        val b2 = Offset((cos(a - 0.7) * r * 0.32f).toFloat(), (sin(a - 0.7) * r * 0.32f).toFloat())
                        drawLine(color, tip, tip + b1 * s, w * 0.8f, StrokeCap.Round)
                        drawLine(color, tip, tip + b2 * s, w * 0.8f, StrokeCap.Round)
                    }
                }
            }
            FxShape.COIN -> {
                drawCircle(color, r, c)
                drawCircle(Color(0xFFE08A00).copy(alpha = color.alpha), r * 0.72f, c, style = Stroke(r * 0.16f))
                drawCircle(Color.White.copy(alpha = color.alpha * 0.8f), r * 0.22f, c + Offset(-r * 0.35f, -r * 0.35f))
            }
            FxShape.BONE -> {
                drawRoundRect(color, Offset(c.x - r * 0.7f, c.y - r * 0.2f), Size(r * 1.4f, r * 0.4f))
                for (sx in listOf(-0.75f, 0.75f)) for (sy in listOf(-0.22f, 0.22f)) {
                    drawCircle(color, r * 0.27f, c + Offset(sx * r, sy * r))
                }
            }
            FxShape.LEAF -> {
                val p = Path().apply {
                    moveTo(c.x, c.y - r)
                    quadraticBezierTo(c.x + r * 0.95f, c.y, c.x, c.y + r)
                    quadraticBezierTo(c.x - r * 0.95f, c.y, c.x, c.y - r)
                    close()
                }
                drawPath(p, color)
                drawLine(Color.White.copy(alpha = color.alpha * 0.6f), Offset(c.x, c.y - r * 0.8f), Offset(c.x, c.y + r * 0.8f), r * 0.1f)
            }
            FxShape.CLOUD -> {
                drawCircle(color, r * 0.5f, c + Offset(-r * 0.45f, r * 0.12f))
                drawCircle(color, r * 0.62f, c + Offset(0f, -r * 0.12f))
                drawCircle(color, r * 0.48f, c + Offset(r * 0.48f, r * 0.12f))
                drawRoundRect(color, Offset(c.x - r * 0.9f, c.y), Size(r * 1.8f, r * 0.6f), androidx.compose.ui.geometry.CornerRadius(r * 0.3f))
            }
            FxShape.MOON -> {
                val outer = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
                val inner = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c + Offset(r * 0.45f, -r * 0.25f), r * 0.85f)) }
                drawPath(Path().apply { op(outer, inner, PathOperation.Difference) }, color)
            }
            FxShape.INK -> {
                // 먹물 방울: 큰 덩어리 + 튄 방울들
                drawCircle(color, r * 0.75f, c)
                drawCircle(color, r * 0.4f, c + Offset(r * 0.7f, -r * 0.35f))
                drawCircle(color, r * 0.32f, c + Offset(-r * 0.65f, r * 0.45f))
                drawCircle(color, r * 0.2f, c + Offset(r * 0.2f, r * 0.95f))
                drawCircle(Color.White.copy(alpha = color.alpha * 0.35f), r * 0.2f, c + Offset(-r * 0.25f, -r * 0.3f))
            }
            FxShape.ICE -> {
                // 얼음 조각: 길쭉한 마름모 + 반짝 면
                val p = Path().apply {
                    moveTo(c.x, c.y - r * 1.2f)
                    lineTo(c.x + r * 0.45f, c.y)
                    lineTo(c.x, c.y + r * 1.2f)
                    lineTo(c.x - r * 0.45f, c.y)
                    close()
                }
                drawPath(p, color)
                val face = Path().apply {
                    moveTo(c.x, c.y - r * 1.2f)
                    lineTo(c.x + r * 0.45f, c.y)
                    lineTo(c.x, c.y)
                    close()
                }
                drawPath(face, Color.White.copy(alpha = color.alpha * 0.55f))
            }
            FxShape.FLAME -> {
                val p = Path().apply {
                    moveTo(c.x, c.y - r * 1.1f)
                    cubicTo(c.x + r * 0.9f, c.y - r * 0.2f, c.x + r * 0.8f, c.y + r * 0.9f, c.x, c.y + r * 0.9f)
                    cubicTo(c.x - r * 0.8f, c.y + r * 0.9f, c.x - r * 0.9f, c.y - r * 0.2f, c.x, c.y - r * 1.1f)
                    close()
                }
                drawPath(p, color)
                drawOval(Color(0xFFFFF4B0).copy(alpha = color.alpha), Offset(c.x - r * 0.32f, c.y), Size(r * 0.64f, r * 0.8f))
            }
            FxShape.SEED -> {
                drawOval(color, Offset(c.x - r * 0.45f, c.y - r), Size(r * 0.9f, r * 2f))
                drawLine(Color.White.copy(alpha = color.alpha * 0.7f), Offset(c.x, c.y - r * 0.7f), Offset(c.x, c.y + r * 0.7f), r * 0.14f, StrokeCap.Round)
            }
            FxShape.DROP -> {
                // 💧 물방울: 위가 뾰족한 눈물 모양 + 반짝 하이라이트
                val p = Path().apply {
                    moveTo(c.x, c.y - r * 1.1f)
                    cubicTo(c.x + r * 0.25f, c.y - r * 0.5f, c.x + r * 0.8f, c.y, c.x + r * 0.8f, c.y + r * 0.35f)
                    cubicTo(c.x + r * 0.8f, c.y + r * 0.85f, c.x - r * 0.8f, c.y + r * 0.85f, c.x - r * 0.8f, c.y + r * 0.35f)
                    cubicTo(c.x - r * 0.8f, c.y, c.x - r * 0.25f, c.y - r * 0.5f, c.x, c.y - r * 1.1f)
                    close()
                }
                drawPath(p, color)
                drawCircle(Color.White.copy(alpha = color.alpha * 0.7f), r * 0.2f, c + Offset(-r * 0.3f, r * 0.15f))
            }
            FxShape.SHURIKEN -> {
                // 🥷 수리검: 날 네 개짜리 별 + 날마다 밝은 면 + 가운데 구멍
                val blade = Path()
                val shine = Path()
                for (k in 0 until 4) {
                    val a = k * PI / 2
                    val tip = c + Offset((cos(a) * r * 1.2f).toFloat(), (sin(a) * r * 1.2f).toFloat())
                    val l = c + Offset((cos(a - PI / 4) * r * 0.38f).toFloat(), (sin(a - PI / 4) * r * 0.38f).toFloat())
                    val rr = c + Offset((cos(a + PI / 4) * r * 0.38f).toFloat(), (sin(a + PI / 4) * r * 0.38f).toFloat())
                    if (k == 0) blade.moveTo(l.x, l.y) else blade.lineTo(l.x, l.y)
                    blade.lineTo(tip.x, tip.y)
                    blade.lineTo(rr.x, rr.y)
                    shine.moveTo(c.x, c.y); shine.lineTo(tip.x, tip.y); shine.lineTo(rr.x, rr.y); shine.close()
                }
                blade.close()
                drawPath(blade, color)
                drawPath(shine, Color.White.copy(alpha = color.alpha * 0.35f))
                drawCircle(Color(0xFF2A2E38).copy(alpha = color.alpha), r * 0.2f, c)
                drawCircle(Color.White.copy(alpha = color.alpha * 0.8f), r * 0.09f, c)
            }
            FxShape.STAMP -> {
                // 💮 출석 도장: 하얀 종이 위 빨간 동그라미 + 체크 (테마 색과 상관없이 도장은 빨강)
                val ink = Color(0xFFE53935).copy(alpha = color.alpha)
                drawCircle(Color.White.copy(alpha = color.alpha * 0.85f), r * 0.95f, c)
                drawCircle(ink, r * 0.8f, c, style = Stroke(r * 0.2f))
                val check = Path().apply { moveTo(c.x - r * 0.4f, c.y); lineTo(c.x - r * 0.1f, c.y + r * 0.32f); lineTo(c.x + r * 0.45f, c.y - r * 0.35f) }
                drawPath(check, ink, style = Stroke(r * 0.2f, cap = StrokeCap.Round))
            }
            FxShape.FLAG -> {
                // 🚩 작은 깃발
                drawLine(Color(0xFF8D6E63).copy(alpha = color.alpha), Offset(c.x - r * 0.5f, c.y - r), Offset(c.x - r * 0.5f, c.y + r), r * 0.16f, StrokeCap.Round)
                val p = Path().apply {
                    moveTo(c.x - r * 0.45f, c.y - r)
                    lineTo(c.x + r * 0.9f, c.y - r * 0.6f)
                    lineTo(c.x - r * 0.45f, c.y - r * 0.15f)
                    close()
                }
                drawPath(p, color)
            }
        }
    }
}

/** 파티클 하나의 무작위 값 */
private data class Part(val a: Float, val s: Float, val spin: Float, val k: Int)

private fun parts(n: Int) = List(n) { Part(Random.nextFloat(), Random.nextFloat(), Random.nextFloat() * 2 - 1, Random.nextInt(1000)) }

/**
 * 화려한 폭발: 섬광 + 빛줄기 + 충격파 2겹 + 캐릭터 모양 파편 + 반짝이 가루.
 * [p]는 0 → 1 진행도, [scale]로 크기·양을 조절.
 */
private fun DrawScope.burst(c: Offset, radius: Float, p: Float, theme: FxTheme, ps: List<Part>, rays: Int = 12) {
    val fade = 1f - p
    // 섬광
    drawCircle(
        Brush.radialGradient(listOf(Color.White.copy(alpha = fade * fade * 0.95f), theme.main.copy(alpha = fade * fade * 0.5f), Color.Transparent), c, radius * (0.5f + p * 0.9f)),
        radius * (0.5f + p * 0.9f), c,
    )
    // 빛줄기
    if (p < 0.6f) {
        val rp = p / 0.6f
        for (i in 0 until rays) {
            val ang = i * 2 * PI / rays + p * 0.6
            val d = Offset(cos(ang).toFloat(), sin(ang).toFloat())
            drawLine(
                Brush.linearGradient(listOf(Color.White.copy(alpha = 1f - rp), theme.colors[i % theme.colors.size].copy(alpha = 0f)), c + d * radius * 0.2f, c + d * radius * (0.6f + rp * 1.1f)),
                c + d * radius * (0.2f + rp * 0.5f), c + d * radius * (0.6f + rp * 1.1f), (1f - rp) * radius * 0.09f, StrokeCap.Round,
            )
        }
    }
    // 충격파 2겹
    drawCircle(theme.main.copy(alpha = fade * 0.85f), radius * (0.5f + p * 1.0f), c, style = Stroke(fade * radius * 0.06f))
    val p2 = ((p - 0.12f) / 0.88f).coerceIn(0f, 1f)
    if (p2 > 0f) drawCircle(Color.White.copy(alpha = (1f - p2) * 0.9f), radius * (0.4f + p2 * 1.4f), c, style = Stroke((1f - p2) * radius * 0.04f))
    // 파편 (캐릭터 모양)
    ps.forEachIndexed { i, q ->
        val ang = (i / ps.size.toFloat() + q.a * 0.08f) * 2 * PI
        val ease = 1f - (1f - p) * (1f - p)
        val dist = radius * (0.25f + ease * (0.9f + q.s * 0.9f))
        val pos = c + Offset((cos(ang) * dist).toFloat(), (sin(ang) * dist).toFloat() + p * p * radius * 0.5f)
        val color = theme.colors[q.k % theme.colors.size]
        val shape = theme.shapes[q.k % theme.shapes.size]
        val sz = radius * (0.06f + q.s * 0.06f) * (1f - p * 0.6f)
        fxShape(shape, pos, sz, color.copy(alpha = (1f - p * p)), q.spin * 360f * p)
    }
    // 반짝이 가루 (깜빡임)
    for (i in 0 until ps.size) {
        val q = ps[(i * 7) % ps.size]
        val ang = (q.a + i * 0.13f) * 2 * PI
        val dist = radius * (0.3f + p * (0.5f + q.s * 1.3f))
        val pos = c + Offset((cos(ang) * dist).toFloat(), (sin(ang) * dist).toFloat())
        val tw = 0.5f + 0.5f * sin(p * 30f + i).toFloat()
        drawCircle(Color.White.copy(alpha = fade * tw), radius * 0.025f * (1f + q.s), pos)
    }
}

// ======================= 방울 안 효과 (터짐 · 선택) =======================

/** 방울이 터질 때 캐릭터별 화려한 효과. [p]가 1이면 안 보임. */
@Composable
fun PopBurst(side: Side, skin: Animal?, p: Float, bySide: Side = side, bySkin: Animal? = skin) {
    // 터뜨린 쪽 캐릭터 모양으로 (👑 왕관 햄스터가 터뜨리면 👑 펑!)
    val theme = remember(bySide, bySkin) { fxTheme(bySide, bySkin) }
    val ps = remember { parts(30) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { clip = false }) {
            burst(center, size.minDimension / 2 * 1.15f, p, theme, ps, rays = 14)
        }
        val pop = if (p < 0.25f) 0.4f + p / 0.25f * 0.9f else 1.3f - (p - 0.25f) * 0.3f
        Text(
            theme.emoji + " " + tr("펑!", "POP!", zh = "啪！", hi = "फट!", es = "¡PUM!", fr = "POP !", ar = "بوب!", de = "PLOPP!", pt = "POP!", ru = "ХЛОП!", ja = "パン！", th = "ป๊อป!", vi = "BỤP!", id = "POP!", tw = "啪！"),
            fontSize = 30.sp, fontWeight = FontWeight.Black, color = Color.White,
            style = TextStyle(shadow = Shadow(theme.main, Offset(0f, 0f), 18f)),
            modifier = Modifier.scale(pop).alpha(((1f - p) * 1.4f).coerceIn(0f, 1f)).graphicsLayer { rotationZ = -8f + p * 10f },
        )
    }
}

/** 고른 방울 주위를 빙글빙글 도는 반짝이 */
@Composable
fun SelectedSparkles(side: Side, skin: Animal?) {
    val theme = remember(side, skin) { fxTheme(side, skin) }
    val t = rememberInfiniteTransition(label = "sel")
    val spin by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2_600, easing = LinearEasing)), label = "spin")
    Canvas(Modifier.fillMaxSize()) {
        val r = size.minDimension / 2
        // 은은한 후광
        drawCircle(
            Brush.radialGradient(listOf(Color.Transparent, Ui.gold.copy(alpha = 0.45f), Color.Transparent), center, r * 1.3f),
            r * 1.3f, center,
        )
        for (i in 0 until 8) {
            val ang = (spin + i / 8f) * 2 * PI
            val rr = r * (1.08f + 0.06f * sin(spin * 4 * PI + i).toFloat())
            val pos = center + Offset((cos(ang) * rr).toFloat(), (sin(ang) * rr).toFloat())
            val tw = 0.55f + 0.45f * sin(spin * 6 * PI + i * 1.7).toFloat()
            val color = if (i % 2 == 0) theme.colors[i / 2 % theme.colors.size] else Ui.gold
            if (i % 2 == 0) {
                fxShape(theme.shapes[i / 2 % theme.shapes.size], pos, r * 0.13f * tw, color, spin * 360f)
            } else {
                sparkle(pos, r * 0.16f * tw, color)
            }
        }
    }
}

// ======================= 날아가서 치는 방울 =======================

/** 화면에 날아다니는 방울 하나 (좌표는 [ShotLayer] 기준) */
data class FlyingShot(
    val key: Long,
    val from: Offset,
    val to: Offset,
    val side: Side,
    val skin: Animal?,
    val power: Int,
    /** 상대 방울을 침 (아니면 내 방울 키우기) */
    val attack: Boolean,
    /** 이 방울을 치면 터짐 */
    val boom: Boolean,
    /** 분할: 가위로 싹둑 자른 절반이 옆 방울로 날아감 */
    val split: Boolean = false,
    /** 맞을 방울의 반지름(px). 0이면 날아가는 방울 크기로 대신함 */
    val toRadius: Float = 0f,
    /** 맞을 방울 번호 (-1이면 [to] 고정) */
    val toIndex: Int = -1,
    /** 🫧 상대의 뽁뽁이가 막는 공격 (터지지 않고 튕겨 나감) */
    val blocked: Boolean = false,
)

const val SHOT_FLY_MS = 520L
private const val SHOT_IMPACT_MS = 750

/** 날아가는 방울들. [onImpact]는 부딪히는 순간, [onDone]은 효과가 끝났을 때. */
@Composable
fun ShotLayer(
    shots: List<FlyingShot>,
    onImpact: (FlyingShot) -> Unit,
    onDone: (FlyingShot) -> Unit,
    /** 맞을 방울의 지금 자리 · 반지름. 날아가는 동안 화면 배치가 바뀌어도 방울 한가운데에 맞게 */
    target: (FlyingShot) -> Pair<Offset, Float>? = { null },
) {
    Box(Modifier.fillMaxSize()) {
        shots.forEach { s ->
            androidx.compose.runtime.key(s.key) { ShotFx(s, target, onImpact, onDone) }
        }
    }
}

@Composable
private fun ShotFx(s0: FlyingShot, target: (FlyingShot) -> Pair<Offset, Float>?, onImpact: (FlyingShot) -> Unit, onDone: (FlyingShot) -> Unit) {
    // 맞을 방울의 지금 자리로 맞춤 (차례 안내 글이 바뀌며 방울 줄이 움직여도 어긋나지 않게)
    val live = target(s0)
    val s = if (live != null) s0.copy(to = live.first, toRadius = live.second) else s0
    val latest by androidx.compose.runtime.rememberUpdatedState(s)
    val theme = remember(s.side, s.skin) { fxTheme(s.side, s.skin) }
    val fly = remember { Animatable(0f) }
    val hit = remember { Animatable(0f) }
    val ps = remember { parts(14 + s.power * 3 + if (s.boom) 8 else 0) }
    val trail = remember { parts(22) }
    LaunchedEffect(Unit) {
        // 살짝 뒤로 당겼다가 쓩 날아감
        fly.animateTo(1f, tween(SHOT_FLY_MS.toInt(), easing = CubicBezierEasing(0.45f, -0.25f, 0.75f, 1f)))
        onImpact(latest)
        hit.animateTo(1f, tween(SHOT_IMPACT_MS, easing = FastOutSlowInEasing))
        onDone(s0)
    }
    val d = s.to - s.from
    val len = sqrt(d.x * d.x + d.y * d.y).coerceAtLeast(1f)
    val perp = Offset(-d.y / len, d.x / len)
    val bend = if (s.from.x <= s.to.x) 1f else -1f
    val ctrl = (s.from + s.to) / 2f + perp * (len * 0.28f * bend)
    fun at(t: Float): Offset {
        val u = 1f - t
        return s.from * (u * u) + ctrl * (2 * u * t) + s.to * (t * t)
    }
    val f = fly.value.coerceIn(0f, 1f)
    val head = at(f)
    val density = LocalDensity.current
    val orbPx = with(density) { (34 + s.power * 4).dp.toPx() }

    Canvas(Modifier.fillMaxSize()) {
        // ✂️ 분할: 원래 방울을 대각선으로 싹둑 (빛나는 칼자국 + 반짝이)
        if (s.split) {
            val sp = (fly.value / 0.55f).coerceIn(0f, 1f)
            val slashT = (fly.value / 0.3f).coerceIn(0f, 1f)
            val fadeS = if (fly.value < 0.55f) 1f else (1f - (fly.value - 0.55f) / 0.45f).coerceIn(0f, 1f) * (if (hit.value > 0f) 0f else 1f)
            val len = orbPx * 2.2f
            val dir = Offset(0.75f, -0.66f)
            val a0 = s.from - dir * len
            val a1 = a0 + dir * (len * 2 * slashT)
            drawLine(theme.main.copy(alpha = 0.55f * fadeS), a0, a1, orbPx * 0.45f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = fadeS), a0, a1, orbPx * 0.16f, StrokeCap.Round)
            // 칼끝 반짝
            sparkle(a1, orbPx * 0.55f * fadeS, Color.White.copy(alpha = fadeS))
            if (sp > 0.3f) burst(s.from, orbPx * 1.6f, ((sp - 0.3f) / 0.7f).coerceIn(0f, 1f), theme, ps, rays = 10)
            // 💧 물햄스터: 자른 자리에서 물보라가 촤악
            if (s.skin == Animal.OCTOPUS) waterSplash(s.from, orbPx * 1.5f, (fly.value - 0.1f) / 0.85f)
        }
        if (hit.value == 0f) {
            // 꼬리: 반짝이 + 캐릭터 모양
            trail.forEachIndexed { k, q ->
                val tk = f - (k + 1) * 0.028f
                if (tk <= 0f) return@forEachIndexed
                val fade = 1f - k / trail.size.toFloat()
                val wob = perp * (sin((tk * 22f + q.a * 6f).toDouble()).toFloat() * orbPx * 0.35f * q.s)
                val pos = at(tk) + wob
                drawCircle(theme.main.copy(alpha = fade * 0.25f), orbPx * 0.5f * fade, at(tk))
                if (k % 2 == 0) {
                    fxShape(theme.shapes[q.k % theme.shapes.size], pos, orbPx * 0.22f * fade, theme.colors[q.k % theme.colors.size].copy(alpha = fade), q.spin * 300f * f)
                } else {
                    sparkle(pos, orbPx * 0.2f * fade, Color.White.copy(alpha = fade))
                }
            }
            // 🌌 우주: 별가루가 쏟아지는 꼬리 · 🏴‍☠️ 해적: 물살 꼬리
            if (s.skin == Animal.SPACE) stardustTrail(::at, f, orbPx)
            if (s.skin == Animal.PIRATE) waveTrail(::at, f, orbPx)
            if (s.skin == Animal.PENGUIN) {
                // 🐧 썰매: 서리 오라 + 속도선 + 날 밑에서 튀는 눈가루·얼음 조각 + 두 줄 스키 자국
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xFFE6F8FF).copy(alpha = 0.95f), Color(0xFF7FD3FF).copy(alpha = 0.45f), Color.Transparent), head, orbPx * 1.6f),
                    orbPx * 1.6f, head,
                )
                val back = (at((f - 0.05f).coerceAtLeast(0f)) - head).let { v ->
                    val l = kotlin.math.sqrt(v.x * v.x + v.y * v.y).coerceAtLeast(0.01f); Offset(v.x / l, v.y / l)
                }
                for (k in 0 until 6) {
                    val o = perp * ((k - 2.5f) * orbPx * 0.22f)
                    val a0 = head + back * (orbPx * 0.9f) + o
                    val a1 = a0 + back * (orbPx * (1.2f + (k % 3) * 0.5f))
                    drawLine(Color.White.copy(alpha = 0.75f - k * 0.08f), a0, a1, orbPx * 0.05f, StrokeCap.Round)
                }
                trail.forEachIndexed { k, q ->
                    if (k >= 12) return@forEachIndexed
                    val life = ((f * 6f + q.a) % 1f)
                    val spray = head + Offset(0f, orbPx * 0.55f) + back * (orbPx * (0.4f + life * 1.6f)) + Offset(0f, -life * orbPx * (0.6f + q.s)) + perp * ((q.spin) * orbPx * 0.8f * life)
                    val a = 1f - life
                    if (k % 3 == 0) fxShape(FxShape.ICE, spray, orbPx * 0.16f * a, Color(0xFFBFE9FF).copy(alpha = a), q.spin * 200f + life * 300f)
                    else drawCircle(Color.White.copy(alpha = a * 0.9f), orbPx * (0.05f + q.s * 0.06f), spray)
                }
                for (off in listOf(-0.18f, 0.18f)) {
                    var prev: Offset? = null
                    for (k in 0..18) {
                        val tk = (f - k * 0.03f).coerceAtLeast(0f)
                        val pt = at(tk) + perp * (orbPx * off) + Offset(0f, orbPx * 0.55f)
                        prev?.let { drawLine(Color(0xFFBFE9FF).copy(alpha = 1f - k / 18f), it, pt, orbPx * 0.08f, StrokeCap.Round) }
                        prev = pt
                    }
                }
                sled(head + Offset(0f, orbPx * 0.15f), orbPx * 0.62f)
            } else {
                // 빛나는 방울
                drawCircle(
                    Brush.radialGradient(listOf(Color.White, theme.main.copy(alpha = 0.7f), theme.main.copy(alpha = 0f)), head, orbPx * 1.1f),
                    orbPx * 1.1f, head,
                )
                drawCircle(Color.White.copy(alpha = 0.95f), orbPx * 0.62f, head, style = Stroke(orbPx * 0.07f))
                drawCircle(Color.White.copy(alpha = 0.9f), orbPx * 0.12f, head + Offset(-orbPx * 0.28f, -orbPx * 0.3f))
            }
        } else {
            // 맞은 방울 크기에 맞춘 터짐: 고리가 방울 안쪽에서 시작해 테두리를 지나 살짝 밖까지 퍼짐
            val br = if (s.toRadius > 0f) s.toRadius * (if (s.boom) 1.05f else 0.9f)
            else orbPx * (1.5f + s.power * 0.08f) * (if (s.boom) 1.2f else 1f)
            burst(s.to, br, hit.value, theme, ps, rays = if (s.boom) 18 else 12)
            // 🌌 은하수 별가루 · 🏴‍☠️ 큰 파도 (방울을 덮칠 만큼 크게)
            if (s.skin == Animal.SPACE && s.attack) galaxyBurst(s.to, br * 1.25f, hit.value)
            if (s.skin == Animal.PIRATE && s.attack) pirateWave(s.to, br * 1.15f, hit.value)
        }
    }
    // ✂️ 가위가 휙 지나감
    if (s.split && hit.value == 0f && fly.value < 0.6f) {
        val k = (fly.value / 0.6f).coerceIn(0f, 1f)
        val scPx = with(density) { 30.dp.toPx() }
        val travel = orbPx * 2.2f
        Text(
            "✂️", fontSize = 44.sp,
            modifier = Modifier
                .offset { IntOffset((s.from.x - travel * 0.75f + travel * 1.5f * k).roundToInt(), (s.from.y + travel * 0.66f - travel * 1.32f * k - scPx).roundToInt()) }
                .graphicsLayer { translationX = -size.width / 2; rotationZ = -40f + 30f * sin(k * 12f) }
                .scale(0.6f + 0.8f * sin(k * PI.toFloat()))
                .alpha(if (k < 0.8f) 1f else (1f - k) / 0.2f),
        )
    }
    // 방울 안의 캐릭터 (빙글빙글)
    if (hit.value == 0f) {
        val sizeDp = with(density) { (orbPx * 1.0f).toDp() }
        Critter(
            side = s.side, skin = s.skin, happy = true,
            modifier = Modifier
                .offset { IntOffset((head.x - orbPx / 2).roundToInt(), (head.y - orbPx / 2).roundToInt()) }
                .size(sizeDp)
                .graphicsLayer {
                    // 🐧 펭귄은 썰매에 탄 채 살짝 기울기만, 나머지는 빙글빙글
                    rotationZ = if (s.skin == Animal.PENGUIN) sin(f * 18f) * 10f else f * 360f * (if (s.attack) 1f else -1f)
                    scaleX = 0.8f + f * 0.3f; scaleY = 0.8f + f * 0.3f
                },
        )
    } else {
        // 부딪힌 자리에 +N
        val h = hit.value
        // 터지면 방울 쪽에서 "펑!"을 띄우니 여기선 더한 수만
        val label = if (s.split) "✂️ +${s.power}" else "+${s.power}"
        val textPx = with(density) { 40.dp.toPx() }
        Text(
            label, fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White,
            style = TextStyle(shadow = Shadow(theme.main, Offset.Zero, 16f)),
            modifier = Modifier
                .offset { IntOffset(s.to.x.roundToInt(), (s.to.y - textPx * 0.9f - h * textPx * 1.2f).roundToInt()) }
                .graphicsLayer { translationX = -size.width / 2; translationY = -size.height / 2 }
                .scale(if (h < 0.2f) 0.5f + h * 4f else 1.3f - (h - 0.2f) * 0.35f)
                .alpha(if (h < 0.7f) 1f else (1f - h) / 0.3f),
        )
    }
}

// ======================= 출석 완료 팝업 =======================

/** 출석 완료! 쏟아지는 색종이 · 회전하는 빛 · 도장 쾅 · 💰 숫자 올라가기 */
@Composable
fun CheckinCelebration(day: Int, coins: Int, potion: Boolean, panda: Int = 0, harvest: Int = 0, sebae: Int = 0, onDismiss: () -> Unit) {
    LaunchedEffect(Unit) { com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.CHECKIN) }
    val t = rememberInfiniteTransition(label = "checkin")
    val twinkle by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1_600, easing = LinearEasing)), label = "tw")

    val pop = remember { Animatable(0f) }
    val stamp = remember { Animatable(0f) }
    val count = remember { Animatable(0f) }
    val burstP = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(380)
        stamp.animateTo(1f, tween(320, easing = CubicBezierEasing(0.5f, 0f, 0.9f, 0.6f)))
        burstP.animateTo(1f, tween(1_100, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(650)
        count.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val burstTheme = FxTheme(listOf(Ui.gold, Ui.primary, Color.White, Ui.accent), listOf(FxShape.STAR, FxShape.HEART, FxShape.COIN), "🎉")
    val burstParts = remember { parts(34) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xCC3A1F5C), Color(0xEE140B22))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        CelebrationBackdrop(pop.value)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(28.dp)
                .scale(0.6f + 0.4f * pop.value)
                .alpha(pop.value.coerceIn(0f, 1f))
                .background(Brush.verticalGradient(listOf(Color(0xFFFFF7FB), Color(0xFFF1ECFF))), RoundedCornerShape(30.dp))
                .border(3.dp, Brush.sweepGradient(listOf(Ui.primary, Ui.gold, Ui.accent, Color(0xFF6EC1FF), Ui.primary)), RoundedCornerShape(30.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(horizontal = 22.dp, vertical = 24.dp),
        ) {
            // 도장 쾅!
            Box(Modifier.size(130.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(220.dp).graphicsLayer { clip = false }) {
                    if (burstP.value > 0f && burstP.value < 1f) burst(center, size.minDimension / 2 * 0.75f, burstP.value, burstTheme, burstParts, rays = 16)
                    // 반짝반짝 둘레
                    for (i in 0 until 6) {
                        val ang = (twinkle + i / 6f) * 2 * PI
                        val rr = size.minDimension * 0.36f
                        val tw = 0.5f + 0.5f * sin(twinkle * 4 * PI + i * 1.3).toFloat()
                        sparkle(center + Offset((cos(ang) * rr).toFloat(), (sin(ang) * rr).toFloat()), 9.dp.toPx() * tw, listOf(Ui.gold, Ui.primary, Ui.accent)[i % 3])
                    }
                }
                val s = stamp.value
                Box(
                    Modifier
                        .size(108.dp)
                        .graphicsLayer {
                            val k = 2.6f - 1.6f * s
                            scaleX = k; scaleY = k
                            rotationZ = -14f * s
                        }
                        .alpha((s * 2f).coerceAtMost(1f))
                        .background(Brush.radialGradient(listOf(Color(0xFFFF7EB3), Color(0xFFE0518F))), CircleShape)
                        .border(4.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(tr("${day}일째", "DAY $day", zh = "第${day}天", es = "DÍA $day", fr = "JOUR $day", de = "TAG $day", pt = "DIA $day", ru = "ДЕНЬ $day", ja = "${day}日目", th = "วันที่ ${day}", vi = "NGÀY ${day}", id = "HARI ${day}", hi = "दिन ${day}", ar = "اليوم ${day}", tw = "第${day}天"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                        Text("✔", color = Color.White, fontWeight = FontWeight.Black, fontSize = 30.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                tr("출석 완료!", "Checked in!", zh = "签到成功！", es = "¡Asistencia lista!", fr = "Présence validée !", de = "Eingecheckt!", pt = "Presença feita!", ru = "Вход отмечен!", ja = "出席完了！", th = "เช็กอินแล้ว!", vi = "Đã điểm danh!", id = "Sudah absen!", hi = "हाज़िरी लग गई!", ar = "تم تسجيل الحضور!", tw = "簽到成功！"),
                fontSize = 30.sp, fontWeight = FontWeight.Black,
                style = TextStyle(brush = Brush.horizontalGradient(listOf(Ui.primaryDark, Ui.accent)), shadow = Shadow(Ui.gold.copy(alpha = 0.6f), Offset(0f, 3f), 10f)),
            )
            Spacer(Modifier.height(14.dp))
            // 7일 진행
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (d in 1..7) {
                    val done = d <= day
                    val today = d == day
                    val todayScale = if (today) (stamp.value * 1.25f).coerceAtMost(1f + 0.25f * (1f - burstP.value)) else 1f
                    Box(
                        Modifier
                            .size(32.dp)
                            .scale(if (today) todayScale else 1f)
                            .background(
                                when {
                                    today -> Brush.radialGradient(listOf(Ui.gold, Color(0xFFFF9F1C)))
                                    done -> Brush.radialGradient(listOf(Ui.primary, Ui.primaryDark))
                                    else -> Brush.radialGradient(listOf(Color(0x22000000), Color(0x18000000)))
                                },
                                CircleShape,
                            )
                            .border(if (today) 2.dp else 0.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (done) "✓" else if (d == 7) "💖" else "$d",
                            color = if (done) Color.White else Ui.text.copy(alpha = 0.5f),
                            fontWeight = FontWeight.Black, fontSize = if (done) 16.sp else 12.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            // 보상
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RewardChip("💰", "+${(coins * count.value).roundToInt()}", Ui.gold)
                if (potion) RewardChip("💖", "+1", Color(0xFFFF5C8A), Modifier.scale(0.6f + 0.4f * count.value))
            }
            // 🐼 출석 판다 보너스 (자리가 모자라지 않게 아랫줄에)
            if (panda > 0) {
                Spacer(Modifier.height(8.dp))
                RewardChip("🐼", tr("판다 보너스 💰 +$panda", "Panda bonus 💰 +$panda", zh = "熊猫奖励 💰 +$panda", es = "Bono panda 💰 +$panda",
                    fr = "Bonus panda 💰 +$panda", de = "Panda-Bonus 💰 +$panda", pt = "Bônus panda 💰 +$panda", ru = "Бонус панды 💰 +$panda",
                    ja = "パンダボーナス 💰 +$panda", th = "โบนัสแพนด้า 💰 +${panda}", vi = "Thưởng gấu trúc 💰 +${panda}", id = "Bonus panda 💰 +${panda}", hi = "पांडा बोनस 💰 +${panda}", ar = "مكافأة الباندا 💰 +${panda}", tw = "熊貓獎勵 💰 +${panda}"), Color(0xFF6CCB5F), Modifier.scale(0.6f + 0.4f * count.value))
            }
            // 🧧 신년 햄스터 세뱃돈
            if (sebae > 0) {
                Spacer(Modifier.height(8.dp))
                RewardChip("🧧", LimitedText.sebae(sebae), Color(0xFFE5303F), Modifier.scale(0.6f + 0.4f * count.value))
            }
            // 🌾 독립 햄스터의 땅 수확
            if (harvest > 0) {
                Spacer(Modifier.height(8.dp))
                RewardChip("🌾", tr("우리 땅 수확 💰 +$harvest", "Land harvest 💰 +$harvest", zh = "土地收获 💰 +$harvest", es = "Cosecha de tu tierra 💰 +$harvest",
                    fr = "Récolte de ta terre 💰 +$harvest", de = "Ernte deines Landes 💰 +$harvest", pt = "Colheita da sua terra 💰 +$harvest", ru = "Урожай с земли 💰 +$harvest",
                    ja = "ぼくらの土地の収穫 💰 +$harvest", th = "เก็บเกี่ยวดินแดน 💰 +${harvest}", vi = "Thu hoạch vùng đất 💰 +${harvest}", id = "Panen lahan 💰 +${harvest}", hi = "ज़मीन की फ़सल 💰 +${harvest}", ar = "حصاد الأرض 💰 +${harvest}", tw = "土地收穫 💰 +${harvest}"), Color(0xFFE0A63A), Modifier.scale(0.6f + 0.4f * count.value))
            }
            Spacer(Modifier.height(10.dp))
            val nextDay = day % 7 + 1
            Text(
                if (day == 7) tr("🎉 7일 개근! 내일은 1일째부터 다시 시작해요", "🎉 7-day streak! Tomorrow starts again at day 1", zh = "🎉 连续 7 天！明天从第 1 天重新开始", es = "🎉 ¡7 días seguidos! Mañana vuelves al día 1", fr = "🎉 7 jours d’affilée ! Demain, retour au jour 1", de = "🎉 7 Tage am Stück! Morgen geht’s bei Tag 1 weiter", pt = "🎉 7 dias seguidos! Amanhã recomeça no dia 1", ru = "🎉 7 дней подряд! Завтра снова с 1-го дня", ja = "🎉 7日皆勤！明日は1日目から", th = "🎉 ต่อเนื่อง 7 วัน! พรุ่งนี้เริ่มวันที่ 1 ใหม่", vi = "🎉 Chuỗi 7 ngày! Mai bắt đầu lại từ ngày 1", id = "🎉 Beruntun 7 hari! Besok mulai lagi dari hari 1", hi = "🎉 लगातार 7 दिन! कल फिर दिन 1 से शुरू", ar = "🎉 7 أيام متتالية! غدًا تبدأ من اليوم 1 من جديد", tw = "🎉 連續 7 天！明天從第 1 天重新開始")
                else tr("내일도 오면 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", "Come back tomorrow for 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", zh = "明天再来可得 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", es = "Vuelve mañana por 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", fr = "Reviens demain pour 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", de = "Morgen wieder: 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", pt = "Volte amanhã por 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", ru = "Завтра: 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", ja = "明日も来ると 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", th = "พรุ่งนี้กลับมารับ 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", vi = "Mai quay lại nhận 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", id = "Kembali besok untuk 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", hi = "कल आएँ और पाएँ 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", ar = "عُد غدًا واحصل على 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", tw = "明天再來可得 💰 +${OnlineRepository.CHECKIN_COINS[nextDay - 1]}"),
                fontSize = 13.sp, color = Ui.text.copy(alpha = 0.7f), fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(Ui.primary, Ui.accent)), RoundedCornerShape(50))
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(tr("좋아요! 💕", "Yay! 💕", zh = "太好了！💕", es = "¡Genial! 💕", fr = "Super ! 💕", de = "Juhu! 💕", pt = "Oba! 💕", ru = "Ура! 💕", ja = "やった！💕", th = "เย้! 💕", vi = "Yay! 💕", id = "Asyik! 💕", hi = "वाह! 💕", ar = "رائع! 💕", tw = "太好了！💕"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun RewardChip(icon: String, text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(color.copy(alpha = 0.18f), RoundedCornerShape(50))
            .border(2.dp, color.copy(alpha = 0.7f), RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, fontSize = 24.sp)
        Spacer(Modifier.size(6.dp))
        Text(text, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ui.text)
    }
}

/** 축하 팝업 뒤: 회전하는 금빛 빛줄기 + 떨어지는 색종이 */
@Composable
private fun CelebrationBackdrop(shine: Float) {
    val t = rememberInfiniteTransition(label = "backdrop")
    val spin by t.animateFloat(0f, 1f, infiniteRepeatable(tween(9_000, easing = LinearEasing)), label = "spin")
    val fall by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3_600, easing = LinearEasing)), label = "fall")
    val confetti = remember { List(70) { Part(Random.nextFloat(), Random.nextFloat(), Random.nextFloat() * 2 - 1, Random.nextInt(1000)) } }
    val confettiColors = listOf(Ui.primary, Ui.gold, Ui.accent, Color(0xFF5CD6B4), Color(0xFF6EC1FF), Color(0xFFFF8A65), Color.White)
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2, size.height * 0.42f)
        val big = size.maxDimension
        for (i in 0 until 16) {
            val a0 = (spin + i / 16f) * 2 * PI
            val a1 = a0 + PI / 22
            val path = Path().apply {
                moveTo(c.x, c.y)
                lineTo(c.x + (cos(a0) * big).toFloat(), c.y + (sin(a0) * big).toFloat())
                lineTo(c.x + (cos(a1) * big).toFloat(), c.y + (sin(a1) * big).toFloat())
                close()
            }
            drawPath(path, Brush.radialGradient(listOf(Ui.gold.copy(alpha = 0.32f * shine), Color.Transparent), c, big * 0.6f))
        }
        confetti.forEachIndexed { i, q ->
            val y = ((fall + q.a) % 1f) * (size.height + 80f) - 40f
            val x = q.s * size.width + sin((fall * 2 * PI * (1 + q.spin) + i).toDouble()).toFloat() * 30f
            val color = confettiColors[q.k % confettiColors.size]
            val rot = (fall * 720f * q.spin) + q.k
            val sz = 5.dp.toPx() + q.s * 4.dp.toPx()
            when (q.k % 3) {
                0 -> rotate(rot, Offset(x, y)) { drawRect(color, Offset(x - sz, y - sz * 0.45f), Size(sz * 2, sz * 0.9f)) }
                1 -> drawCircle(color, sz * 0.6f, Offset(x, y))
                else -> sparkle(Offset(x, y), sz, color)
            }
        }
    }
}

// ======================= 미션 완료 팝업 =======================

/** 미션 보상 받기! 과녁이 빙글 돌며 튀어나오고 팡 터짐 · 💰 숫자 올라가기 */
@Composable
fun MissionCelebration(label: String, coins: Int, onDismiss: () -> Unit) {
    LaunchedEffect(Unit) { com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.MISSION) }
    val t = rememberInfiniteTransition(label = "mission")
    val twinkle by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1_600, easing = LinearEasing)), label = "tw")
    val pop = remember { Animatable(0f) }
    val badge = remember { Animatable(0f) }
    val burstP = remember { Animatable(0f) }
    val count = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(250)
        badge.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(420)
        burstP.animateTo(1f, tween(1_100, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(500)
        count.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
    }
    val burstTheme = FxTheme(listOf(Ui.gold, Color(0xFF5CD6B4), Color.White, Ui.primary), listOf(FxShape.COIN, FxShape.STAR), "🎯")
    val burstParts = remember { parts(30) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xCC1F3A5C), Color(0xEE0B1622))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        CelebrationBackdrop(pop.value)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(28.dp)
                .scale(0.6f + 0.4f * pop.value)
                .alpha(pop.value.coerceIn(0f, 1f))
                .background(Brush.verticalGradient(listOf(Color(0xFFF4FFFB), Color(0xFFEFF3FF))), RoundedCornerShape(30.dp))
                .border(3.dp, Brush.sweepGradient(listOf(Color(0xFF5CD6B4), Ui.gold, Ui.accent, Color(0xFF6EC1FF), Color(0xFF5CD6B4))), RoundedCornerShape(30.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(horizontal = 22.dp, vertical = 24.dp),
        ) {
            Box(Modifier.size(130.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(220.dp).graphicsLayer { clip = false }) {
                    if (burstP.value > 0f && burstP.value < 1f) burst(center, size.minDimension / 2 * 0.75f, burstP.value, burstTheme, burstParts, rays = 16)
                    for (i in 0 until 6) {
                        val ang = (twinkle + i / 6f) * 2 * PI
                        val rr = size.minDimension * 0.36f
                        val tw = 0.5f + 0.5f * sin(twinkle * 4 * PI + i * 1.3).toFloat()
                        sparkle(center + Offset((cos(ang) * rr).toFloat(), (sin(ang) * rr).toFloat()), 9.dp.toPx() * tw, listOf(Ui.gold, Color(0xFF5CD6B4), Ui.accent)[i % 3])
                    }
                }
                Box(
                    Modifier
                        .size(108.dp)
                        .graphicsLayer {
                            scaleX = badge.value; scaleY = badge.value
                            rotationZ = (1f - badge.value) * -360f
                        }
                        .background(Brush.radialGradient(listOf(Color(0xFF7BE3C4), Color(0xFF2FB58F))), CircleShape)
                        .border(4.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🎯", fontSize = 54.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                tr("미션 완료!", "Mission complete!", zh = "任务完成！", es = "¡Misión cumplida!", fr = "Mission réussie !", de = "Mission geschafft!", pt = "Missão cumprida!", ru = "Задание выполнено!", ja = "ミッション達成！", th = "ภารกิจสำเร็จ!", vi = "Hoàn thành nhiệm vụ!", id = "Misi selesai!", hi = "मिशन पूरा!", ar = "اكتملت المهمة!", tw = "任務完成！"),
                fontSize = 30.sp, fontWeight = FontWeight.Black,
                style = TextStyle(brush = Brush.horizontalGradient(listOf(Color(0xFF1F9E7A), Ui.accent)), shadow = Shadow(Ui.gold.copy(alpha = 0.6f), Offset(0f, 3f), 10f)),
            )
            Spacer(Modifier.height(6.dp))
            Text("✅ $label", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.8f))
            Spacer(Modifier.height(16.dp))
            RewardChip("💰", "+${(coins * count.value).roundToInt()}", Ui.gold, Modifier.scale(0.85f + 0.15f * count.value))
            Spacer(Modifier.height(10.dp))
            Text(
                tr("상점에서 쓸 수 있는 💰 포인트가 들어왔어요", "💰 shop points added — spend them in the shop", zh = "💰 商店积分已到账", es = "💰 Puntos de tienda añadidos", fr = "💰 Points boutique ajoutés", de = "💰 Shop-Punkte gutgeschrieben", pt = "💰 Pontos da loja adicionados", ru = "💰 Очки магазина начислены", ja = "💰 ショップポイントが入りました", th = "เพิ่ม 💰 แต้มร้านค้าแล้ว — ใช้ได้ในร้านค้า", vi = "Đã cộng 💰 điểm cửa hàng — dùng trong cửa hàng", id = "💰 poin toko ditambahkan — belanjakan di toko", hi = "💰 शॉप पॉइंट जुड़ गए — दुकान में खर्च करें", ar = "💰 أُضيفت نقاط المتجر — أنفقها في المتجر", tw = "💰 商店積分已到帳"),
                fontSize = 13.sp, color = Ui.text.copy(alpha = 0.7f), fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(Color(0xFF3CC9A0), Ui.accent)), RoundedCornerShape(50))
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(tr("좋아요! 💕", "Yay! 💕", zh = "太好了！💕", es = "¡Genial! 💕", fr = "Super ! 💕", de = "Juhu! 💕", pt = "Oba! 💕", ru = "Ура! 💕", ja = "やった！💕", th = "เย้! 💕", vi = "Yay! 💕", id = "Asyik! 💕", hi = "वाह! 💕", ar = "رائع! 💕", tw = "太好了！💕"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
            }
        }
    }
}

// ======================= 💰 복냥이 동전 =======================

/** 복냥이 효과로 튀어나오는 동전 하나 (좌표는 [ShotLayer]와 같은 기준) */
data class CoinPop(val key: Long, val at: Offset, val mine: Boolean, val amount: Int = 1)

/** 금화 하나 (빙글 도는 정도 [spin]: 1이면 정면, 0에 가까우면 옆면) */
private fun DrawScope.goldCoin(c: Offset, r: Float, spin: Float, alpha: Float = 1f) {
    val w = r * spin.coerceIn(0.12f, 1f)
    // 옆면 두께
    drawOval(Color(0xFFC77800).copy(alpha = alpha), Offset(c.x - w + r * 0.08f, c.y - r + r * 0.06f), Size(w * 2, r * 2))
    drawOval(
        Brush.linearGradient(listOf(Color(0xFFFFF3A0), Color(0xFFFFC21A), Color(0xFFE59A00)), Offset(c.x - w, c.y - r), Offset(c.x + w, c.y + r)),
        Offset(c.x - w, c.y - r), Size(w * 2, r * 2), alpha = alpha,
    )
    drawOval(Color(0xFFFFF7C2).copy(alpha = alpha * 0.9f), Offset(c.x - w * 0.72f, c.y - r * 0.72f), Size(w * 1.44f, r * 1.44f), style = Stroke(r * 0.09f))
    // 가운데 ₩ 대신 반짝 별
    if (spin > 0.45f) sparkle(c, r * 0.42f * spin, Color(0xFFFFFBE6).copy(alpha = alpha))
}

/**
 * 💰 복냥이 동전 터짐: 금빛 햇살이 돌고, 큰 금화가 통 튀어 오르며 빙글빙글,
 * 작은 금화들이 분수처럼 흩어졌다 떨어지고, 반짝이 가루와 "💰 +1"이 반짝.
 */
@Composable
fun CoinPopFx(c: CoinPop, onDone: (CoinPop) -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(1_700, easing = LinearEasing))
        onDone(c)
    }
    val theme = remember { FxTheme(listOf(Color(0xFFFFC21A), Color(0xFFFFE680), Color.White, Color(0xFFFF8A3D)), listOf(FxShape.STAR, FxShape.COIN), "💰") }
    val ps = remember { parts(22) }
    // 분수처럼 튀는 작은 금화들: (방향, 세기, 회전 속도)
    val fountain = remember { List(9) { i -> Triple(-PI / 2 + (i - 4) * 0.33 + (Random.nextDouble() - 0.5) * 0.2, 0.75f + Random.nextFloat() * 0.5f, 10f + Random.nextFloat() * 14f) } }
    val dust = remember { parts(26) }
    val density = LocalDensity.current
    val t = p.value
    val unit = with(density) { 1.dp.toPx() }
    val coinR = 20f * unit
    // 큰 금화: 위로 통 튀었다가 살짝 내려옴
    val upT = (t / 0.8f).coerceAtMost(1f)
    val headY = c.at.y - 110f * unit * (1f - (1f - upT) * (1f - upT)) + 20f * unit * (t * t)
    val head = Offset(c.at.x, headY)

    Canvas(Modifier.fillMaxSize()) {
        // 1) 맞은 자리 폭발 (금빛)
        if (t < 0.6f) burst(c.at, coinR * 3.4f, t / 0.6f, theme, ps, rays = 14)
        // 2) 큰 금화 뒤로 도는 금빛 햇살
        val glowA = (if (t < 0.15f) t / 0.15f else if (t > 0.75f) (1f - t) / 0.25f else 1f).coerceIn(0f, 1f)
        for (i in 0 until 12) {
            val a0 = t * 2.2 + i * 2 * PI / 12
            val a1 = a0 + PI / 18
            val len = coinR * (3.2f + 0.4f * sin(t * 20f + i))
            val ray = Path().apply {
                moveTo(head.x, head.y)
                lineTo(head.x + (cos(a0) * len).toFloat(), head.y + (sin(a0) * len).toFloat())
                lineTo(head.x + (cos(a1) * len).toFloat(), head.y + (sin(a1) * len).toFloat())
                close()
            }
            drawPath(ray, Brush.radialGradient(listOf(Color(0xFFFFE680).copy(alpha = 0.75f * glowA), Color.Transparent), head, len))
        }
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF8D0).copy(alpha = 0.95f * glowA), Color(0xFFFFC21A).copy(alpha = 0.35f * glowA), Color.Transparent), head, coinR * 2.6f), coinR * 2.6f, head)
        // 3) 분수 금화들 (중력으로 떨어지며 빙글빙글)
        fountain.forEachIndexed { i, (ang, power, spinSpeed) ->
            val ft = ((t - 0.05f) / 0.9f).coerceIn(0f, 1f)
            if (ft <= 0f) return@forEachIndexed
            val v = 210f * unit * power
            val x = c.at.x + (cos(ang) * v * ft).toFloat()
            val y = c.at.y + (sin(ang) * v * ft).toFloat() + 260f * unit * ft * ft
            val a = if (ft < 0.7f) 1f else (1f - ft) / 0.3f
            val spin = kotlin.math.abs(cos((ft * spinSpeed + i).toDouble())).toFloat()
            goldCoin(Offset(x, y), coinR * 0.45f, spin, a)
            if (i % 2 == 0) sparkle(Offset(x, y) - Offset(0f, coinR * 0.6f), coinR * 0.3f * a, Color.White.copy(alpha = a))
        }
        // 4) 반짝이 가루 (위로 날리며 깜빡)
        dust.forEachIndexed { i, q ->
            val dx = (q.a - 0.5f) * 180f * unit
            val dy = -(40f + q.s * 160f) * unit * t
            val tw = 0.5f + 0.5f * sin(t * 40f + i)
            val a = (1f - t) * tw
            val pos = c.at + Offset(dx * t, dy)
            if (i % 3 == 0) sparkle(pos, (4f + q.s * 5f) * unit * a, Color(0xFFFFE680).copy(alpha = a))
            else drawCircle(Color.White.copy(alpha = a), (1.5f + q.s * 2f) * unit, pos)
        }
        // 5) 큰 금화
        if (t < 0.9f) {
            val a = if (t < 0.8f) 1f else (0.9f - t) / 0.1f
            val spin = kotlin.math.abs(cos(t * 16.0)).toFloat()
            val pop = if (t < 0.1f) 0.4f + t / 0.1f * 0.8f else 1.2f - (t - 0.1f) * 0.25f
            goldCoin(head, coinR * pop, spin, a)
            // 금화 둘레 반짝이 4개
            for (k in 0 until 4) {
                val ang = t * 9.0 + k * PI / 2
                val rr = coinR * 1.8f
                sparkle(head + Offset((cos(ang) * rr).toFloat(), (sin(ang) * rr).toFloat()), coinR * 0.38f * a * (0.6f + 0.4f * sin(t * 30f + k)), Color.White.copy(alpha = a))
            }
        }
    }
    val tt = ((t - 0.08f) / 0.92f).coerceIn(0f, 1f)
    val textPx = 46f * unit
    Text(
        "💰 +${c.amount}",
        fontSize = 28.sp, fontWeight = FontWeight.Black,
        style = TextStyle(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFFBE0), Color(0xFFFFD43B), Color(0xFFFF9F1C))),
            shadow = Shadow(Color(0xFF9A4A00), Offset(0f, 3f), 10f),
        ),
        modifier = Modifier
            .offset { IntOffset(c.at.x.roundToInt(), (headY - textPx - tt * 24f * unit).roundToInt()) }
            .graphicsLayer {
                translationX = -size.width / 2; translationY = -size.height / 2
                rotationZ = -6f + 6f * tt
            }
            .scale(if (tt < 0.12f) 0.3f + tt / 0.12f * 1.1f else 1.4f - (tt - 0.12f) * 0.35f)
            .alpha(if (tt < 0.7f) 1f else ((1f - tt) / 0.3f).coerceIn(0f, 1f)),
    )
}


// ======================= 💖 부활 =======================

/** 물약이 떨어져 깨지기까지 (이때 살아난 방울이 보임) */
const val REVIVE_DROP_MS = 540L

/** 부활 효과 하나 (좌표는 [ShotLayer]와 같은 기준) */
data class ReviveBurst(
    val key: Long, val at: Offset, val side: Side, val skin: Animal?,
    /** 🐈‍⬛ 물약 대신 목숨으로 부활 · 쓰고 남은 목숨 (모르면 -1) · 내 부활인지 */
    val nine: Boolean = false, val nineLeft: Int = -1, val mine: Boolean = true,
)

/**
 * 💖 부활물약: 하늘에서 빛기둥이 내려오고, 물약이 떨어져 톡 깨지며
 * 분홍 충격파 · 천사 고리 · 하트가 둥실둥실 솟아오르고 "💖 부활!"
 */
@Composable
fun ReviveFx(r: ReviveBurst, onDone: (ReviveBurst) -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(1_800, easing = LinearEasing))
        onDone(r)
    }
    val pink = Color(0xFFFF5C8A)
    val theme = remember { FxTheme(listOf(pink, Color(0xFFFFB3D1), Color.White, Ui.gold), listOf(FxShape.HEART, FxShape.STAR), "💖") }
    val ps = remember { parts(28) }
    val hearts = remember { parts(14) }
    val density = LocalDensity.current
    val unit = with(density) { 1.dp.toPx() }
    val t = p.value
    // 0 ~ 0.3: 물약이 떨어짐, 0.3: 톡! 깨짐
    val dropT = (t / 0.3f).coerceIn(0f, 1f)
    val after = ((t - 0.3f) / 0.7f).coerceIn(0f, 1f)
    // (1800ms × 0.3 = 540ms = REVIVE_DROP_MS 에 깨짐)
    val bottleY = r.at.y - 170f * unit * (1f - dropT * dropT)

    Canvas(Modifier.fillMaxSize()) {
        // 빛기둥 (위에서 내려옴)
        val beamA = (if (t < 0.15f) t / 0.15f else 1f - ((t - 0.5f) / 0.5f).coerceIn(0f, 1f))
        val beamW = 90f * unit * (0.6f + 0.4f * sin(t * 14f))
        // 아래 끝은 방울 안에서 부드럽게 사라짐 + 바닥에 빛 웅덩이
        val beamEnd = r.at.y + 30f * unit
        drawRect(
            Brush.verticalGradient(
                0f to Color.Transparent, 0.55f to Color(0xFFFFE3EF).copy(alpha = 0.7f * beamA),
                0.85f to Color.White.copy(alpha = 0.85f * beamA), 1f to Color.Transparent, startY = 0f, endY = beamEnd,
            ),
            Offset(r.at.x - beamW / 2, 0f), Size(beamW, beamEnd),
        )
        drawRect(
            Brush.verticalGradient(0f to Color.Transparent, 0.85f to Color.White.copy(alpha = 0.95f * beamA), 1f to Color.Transparent, startY = 0f, endY = beamEnd),
            Offset(r.at.x - beamW * 0.15f, 0f), Size(beamW * 0.3f, beamEnd),
        )
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.8f * beamA), Color(0xFFFFB3D1).copy(alpha = 0.4f * beamA), Color.Transparent), r.at, 80f * unit), 80f * unit, r.at)
        // 깨질 때 분홍 폭발
        if (after > 0f && after < 1f) burst(r.at, 95f * unit, after, theme, ps, rays = 16)
        // 천사 고리 (방울 위에서 빙글)
        if (after > 0f) {
            val ringA = (if (after < 0.2f) after / 0.2f else 1f - ((after - 0.6f) / 0.4f).coerceIn(0f, 1f))
            val ringC = r.at + Offset(0f, -78f * unit - 8f * unit * sin(after * 10f))
            drawOval(Ui.gold.copy(alpha = 0.95f * ringA), Offset(ringC.x - 40f * unit, ringC.y - 10f * unit), Size(80f * unit, 20f * unit), style = Stroke(6f * unit))
            drawOval(Color.White.copy(alpha = 0.8f * ringA), Offset(ringC.x - 40f * unit, ringC.y - 10f * unit), Size(80f * unit, 20f * unit), style = Stroke(2f * unit))
            for (k in 0 until 5) {
                val ang = after * 8f + k * 2f * PI.toFloat() / 5
                val pos = ringC + Offset(cos(ang) * 40f * unit, sin(ang) * 10f * unit)
                sparkle(pos, 6f * unit * ringA, Color.White.copy(alpha = ringA))
            }
        }
        // 둥실둥실 솟아오르는 하트
        hearts.forEachIndexed { i, q ->
            val ht = ((after - q.a * 0.3f) / 0.7f).coerceIn(0f, 1f)
            if (ht <= 0f || ht >= 1f) return@forEachIndexed
            val x = r.at.x + (q.s - 0.5f) * 150f * unit + sin(ht * 9f + i) * 14f * unit
            val y = r.at.y - ht * (120f + q.s * 90f) * unit
            val a = if (ht < 0.7f) 1f else (1f - ht) / 0.3f
            fxShape(FxShape.HEART, Offset(x, y), (7f + q.s * 7f) * unit, (if (i % 3 == 0) Color(0xFFFFB3D1) else pink).copy(alpha = a), q.spin * 20f)
        }
        // 떨어지는 물약 병
        if (t < 0.32f) {
            val c = Offset(r.at.x, bottleY)
            val br = 16f * unit
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD6E6), Color.Transparent), c, br * 2.4f), br * 2.4f, c)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFF9EC0), pink), c - Offset(br * 0.3f, br * 0.3f), br * 1.3f), br, c)
            drawRoundRect(Color(0xFFFFD6E6), Offset(c.x - br * 0.35f, c.y - br * 1.55f), Size(br * 0.7f, br * 0.7f))
            drawRoundRect(Color(0xFFB07A4F), Offset(c.x - br * 0.42f, c.y - br * 1.85f), Size(br * 0.84f, br * 0.4f))
            fxShape(FxShape.HEART, c + Offset(0f, br * 0.1f), br * 0.45f, Color.White.copy(alpha = 0.9f))
            sparkle(c + Offset(br * 0.9f, -br * 0.9f), br * 0.5f, Color.White)
        }
    }
    // "💖 부활!"
    if (after > 0f) {
        val textPx = 60f * unit
        Text(
            "💖 " + tr("부활!", "Revived!", zh = "复活！", es = "¡Revive!", fr = "Ressuscité !", de = "Wiederbelebt!", pt = "Reviveu!", ru = "Ожил!", ja = "復活！", th = "ฟื้นแล้ว!", vi = "Đã hồi sinh!", id = "Hidup lagi!", hi = "फिर से ज़िंदा!", ar = "عادت للحياة!", tw = "復活！"),
            fontSize = 26.sp, fontWeight = FontWeight.Black,
            style = TextStyle(
                brush = Brush.verticalGradient(listOf(Color(0xFFFF7AA8), Color(0xFFE0115F))),
                shadow = Shadow(Color.White, Offset(0f, 0f), 12f),
            ),
            modifier = Modifier
                .offset { IntOffset(r.at.x.roundToInt(), (r.at.y - textPx - after * 30f * unit).roundToInt()) }
                .graphicsLayer { translationX = -size.width / 2; translationY = -size.height / 2 }
                .scale(if (after < 0.12f) 0.3f + after / 0.12f * 1.1f else 1.4f - (after - 0.12f) * 0.4f)
                .alpha(if (after < 0.75f) 1f else ((1f - after) / 0.25f).coerceIn(0f, 1f)),
        )
    }
}

// ======================= 🐈‍⬛ 아홉목숨냥 목숨 부활 =======================

/** 목숨 부활 효과 길이 (방울은 [REVIVE_DROP_MS]에 살아남) */
const val NINE_FX_MS = 2_600L

/** 고양이 머리 모양 (귀 두 개 + 둥근 얼굴) */
private fun DrawScope.catHead(c: Offset, r: Float, brush: Brush, alpha: Float) {
    if (alpha <= 0.01f) return
    val p = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(c.x - r, c.y - r * 0.85f, c.x + r, c.y + r * 0.85f))
    }
    val ears = Path().apply {
        moveTo(c.x - r * 0.95f, c.y - r * 0.25f); lineTo(c.x - r * 0.8f, c.y - r * 1.35f); lineTo(c.x - r * 0.2f, c.y - r * 0.75f); close()
        moveTo(c.x + r * 0.95f, c.y - r * 0.25f); lineTo(c.x + r * 0.8f, c.y - r * 1.35f); lineTo(c.x + r * 0.2f, c.y - r * 0.75f); close()
    }
    drawPath(ears, brush, alpha = alpha)
    drawPath(p, brush, alpha = alpha)
    // 감은 눈 (웃는 눈)
    val eye = Color.White.copy(alpha = alpha)
    drawArc(eye, 200f, 140f, false, Offset(c.x - r * 0.55f, c.y - r * 0.15f), Size(r * 0.4f, r * 0.3f), style = Stroke(r * 0.09f, cap = StrokeCap.Round))
    drawArc(eye, 200f, 140f, false, Offset(c.x + r * 0.15f, c.y - r * 0.15f), Size(r * 0.4f, r * 0.3f), style = Stroke(r * 0.09f, cap = StrokeCap.Round))
}

/**
 * 🐈‍⬛ 아홉목숨냥 목숨 부활 (부활물약 대신 목숨을 씀):
 * 방울 위에 목숨 불꽃 9개가 아치로 켜지고(이미 쓴 목숨은 꺼진 재),
 * 마지막 불꽃 하나가 방울로 뛰어들어 펑! → 고양이 혼이 빙글 솟아오르고
 * "🔥 목숨으로 부활!" · "고양이 목숨 3/9 → 2/9" · "💖 부활물약은 그대로!"
 */
@Composable
fun NineLifeFx(r: ReviveBurst, onDone: (ReviveBurst) -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(NINE_FX_MS.toInt(), easing = LinearEasing))
        onDone(r)
    }
    val lives = com.bubble.game.game.Shop.NINE_LIVES
    val left = r.nineLeft.takeIf { it in 0 until lives }
    val before = left?.plus(1)
    // 뛰어드는 불꽃 (켜진 것 중 마지막) · 켜진 불꽃 수 (모르면 다 켬)
    val used = left ?: (lives - 1)
    val lit = before ?: lives
    val orange = Color(0xFFFF8A3D)
    val violet = Color(0xFF9B6BFF)
    val theme = remember { FxTheme(listOf(orange, violet, Color(0xFFFFC97A), Color.White, Color(0xFFFF5C8A)), listOf(FxShape.FLAME, FxShape.STAR, FxShape.HEART), "🔥") }
    val ps = remember { parts(30) }
    val wisps = remember { parts(14) }
    val unit = with(LocalDensity.current) { 1.dp.toPx() }
    val t = p.value
    // 0 → hit: 불꽃 아치가 켜지고 하나가 뛰어듦 · hit: 펑! (방울이 살아남)
    val hit = REVIVE_DROP_MS / NINE_FX_MS.toFloat()
    val intro = (t / 0.07f).coerceIn(0f, 1f)
    val dive = ((t - 0.08f) / (hit - 0.08f)).coerceIn(0f, 1f)
    val after = ((t - hit) / (1f - hit)).coerceIn(0f, 1f)
    val outA = if (t < 0.82f) 1f else ((1f - t) / 0.18f).coerceIn(0f, 1f)
    val arcR = 88f * unit
    fun slot(i: Int): Offset {
        val ang = PI.toFloat() * (1.1f + 0.8f * i / (lives - 1))
        return r.at + Offset(cos(ang) * arcR, sin(ang) * arcR * 0.7f - 38f * unit)
    }
    val flameGrad = Brush.verticalGradient(listOf(Color(0xFFFFE08A), orange, Color(0xFFE0115F)))
    val titleGrad = Brush.verticalGradient(listOf(Color(0xFFFF9A3D), Color(0xFFE8433A), Color(0xFFC2185B)))

    Canvas(Modifier.fillMaxSize()) {
        // 보랏빛 기운
        drawCircle(
            Brush.radialGradient(listOf(violet.copy(alpha = 0.45f * intro * outA), orange.copy(alpha = 0.18f * intro * outA), Color.Transparent), r.at, 120f * unit),
            120f * unit, r.at,
        )
        // 목숨 불꽃 아치
        for (i in 0 until lives) {
            val c = slot(i)
            val a = intro * outA
            // 받침 (작은 등잔)
            drawCircle(Color(0xFF3A2E5C).copy(alpha = 0.4f * a), 5f * unit, c + Offset(0f, 11f * unit))
            when {
                i == used -> {
                    if (dive <= 0f) {
                        val pulse = 1f + 0.15f * sin(t * 90f)
                        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE08A).copy(alpha = 0.8f * a), Color.Transparent), c, 22f * unit), 22f * unit, c)
                        fxShape(FxShape.FLAME, c, 14f * unit * pulse, orange.copy(alpha = a))
                    } else {
                        // 빈 자리: 연기 한 줄기
                        val sm = after
                        drawCircle(Color(0xFF8C8497).copy(alpha = 0.5f * (1f - sm) * a), (5f + sm * 14f) * unit, c - Offset(0f, sm * 26f * unit))
                        drawCircle(Color(0xFFB9B2C4).copy(alpha = 0.35f * (1f - sm) * a), (4f + sm * 10f) * unit, c - Offset(-6f * unit, 10f * unit + sm * 36f * unit))
                        fxShape(FxShape.FLAME, c, 5f * unit, Color(0xFF6E667A).copy(alpha = 0.6f * a))
                    }
                }
                i < lit -> {
                    val flick = 1f + 0.1f * sin(t * 60f + i * 1.7f)
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC97A).copy(alpha = 0.55f * a), Color.Transparent), c, 16f * unit), 16f * unit, c)
                    fxShape(FxShape.FLAME, c, 12f * unit * flick, (if (i % 2 == 0) orange else Color(0xFFFF6FA8)).copy(alpha = a))
                }
                // 이미 쓴 목숨: 꺼진 재
                else -> fxShape(FxShape.FLAME, c, 5f * unit, Color(0xFF6E667A).copy(alpha = 0.5f * a))
            }
        }
        // 뛰어드는 불꽃 (꼬리를 끌며)
        if (dive > 0f && dive < 1f) {
            val from = slot(used)
            val ctrl = Offset((from.x + r.at.x) / 2f, from.y - 60f * unit)
            fun bez(u: Float) = from * ((1 - u) * (1 - u)) + ctrl * (2 * u * (1 - u)) + r.at * (u * u)
            val e = dive * dive
            for (k in 6 downTo 1) {
                val u = (e - k * 0.06f).coerceAtLeast(0f)
                fxShape(FxShape.FLAME, bez(u), (12f - k) * unit, orange.copy(alpha = 0.12f * (7 - k)))
            }
            val c = bez(e)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE08A).copy(alpha = 0.9f), Color.Transparent), c, 30f * unit), 30f * unit, c)
            fxShape(FxShape.FLAME, c, (12f + 8f * e) * unit, orange)
        }
        // 펑! 불꽃 폭발
        if (after > 0f && after < 0.6f) burst(r.at, 105f * unit, after / 0.6f, theme, ps, rays = 18)
        // 고양이 혼: 방울에서 빙글 솟아올라 사라짐
        if (after > 0f) {
            val ha = (if (after < 0.12f) after / 0.12f else 1f - ((after - 0.12f) / 0.55f)).coerceIn(0f, 1f) * 0.75f
            val hc = r.at - Offset(0f, after * 70f * unit)
            catHead(hc, (26f + after * 10f) * unit, Brush.verticalGradient(listOf(Color(0xFFE9DDFF), violet), hc.y - 30f * unit, hc.y + 30f * unit), ha)
        }
        // 둥실 솟는 작은 불꽃
        wisps.forEachIndexed { i, q ->
            val ht = ((after - q.a * 0.35f) / 0.6f).coerceIn(0f, 1f)
            if (ht <= 0f || ht >= 1f) return@forEachIndexed
            val x = r.at.x + (q.s - 0.5f) * 140f * unit + sin(ht * 8f + i) * 12f * unit
            val y = r.at.y - ht * (100f + q.s * 80f) * unit
            val a = if (ht < 0.7f) 1f else (1f - ht) / 0.3f
            fxShape(FxShape.FLAME, Offset(x, y), (5f + q.s * 5f) * unit, (if (i % 3 == 0) violet else orange).copy(alpha = a))
        }
    }
    // 글자 카드 (화면 가운데, 차례 안내 위를 덮음): "🔥 목숨으로 부활!" · "고양이 목숨 3/9 → 2/9" · "💖 부활물약은 그대로!"
    if (after > 0f) {
        val pop = if (after < 0.1f) 0.4f + after / 0.1f * 0.75f else (1.15f - (after - 0.1f) * 1.5f).coerceAtLeast(1f)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .scale(pop)
                    .alpha(outA)
                    .widthIn(min = 320.dp)
                    .background(Color.White.copy(alpha = 0.96f), RoundedCornerShape(24.dp))
                    .border(2.dp, Brush.horizontalGradient(listOf(orange, violet, orange)), RoundedCornerShape(24.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    "🔥 " + NewCatText.nineFxTitle,
                    fontSize = 24.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false,
                    style = TextStyle(brush = titleGrad),
                )
                if (before != null && left != null) {
                    val cross = ((after - 0.18f) / 0.1f).coerceIn(0f, 1f)
                    val newIn = ((after - 0.24f) / 0.1f).coerceIn(0f, 1f)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .alpha(((after - 0.06f) / 0.08f).coerceIn(0f, 1f))
                            .background(Color(0xFF2E2350), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                    ) {
                        Text("🐾 " + NewCatText.nineFxLives + "  ", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE9DDFF), maxLines = 1, softWrap = false)
                        Text(
                            "$before/$lives", fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false,
                            color = Color.White.copy(alpha = 1f - 0.55f * cross),
                            textDecoration = if (cross > 0.5f) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                        )
                        Text("  →  ", fontSize = 15.sp, fontWeight = FontWeight.Black, color = orange.copy(alpha = cross), maxLines = 1, softWrap = false)
                        Text(
                            "$left/$lives", fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false,
                            style = TextStyle(brush = flameGrad),
                            modifier = Modifier
                                .alpha(newIn)
                                .scale(if (newIn < 1f) 0.3f + newIn * 1.1f else (1.4f - (after - 0.34f) * 2f).coerceIn(1f, 1.4f)),
                        )
                    }
                }
                Text(
                    NewCatText.nineFxKept,
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE0115F), maxLines = 1, softWrap = false,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .alpha(((after - 0.3f) / 0.1f).coerceIn(0f, 1f)),
                )
            }
        }
    }
}

// ======================= 📦 상자냥 뽁뽁이 챙기기 =======================

/** 상자냥 효과 길이 */
const val BOX_FX_MS = 2_400L

/** 📦 상자냥이 막은 뽁뽁이를 챙긴 효과 하나: [at] 막은 방울 가운데, [radius] 방울 반지름, [wraps] 그대로인 보유 뽁뽁이 (모르면 -1) */
data class BoxSaveBurst(val key: Long, val at: Offset, val radius: Float, val wraps: Int)

/** 상자 그리기: [c] 상자 몸통 가운데, [open] 0(닫힘) ~ 1(활짝) */
private fun DrawScope.cardboardBox(c: Offset, w: Float, h: Float, open: Float, alpha: Float) {
    if (alpha <= 0.01f) return
    val body = Color(0xFFD9A066).copy(alpha = alpha)
    val edge = Color(0xFFA8713A).copy(alpha = alpha)
    val left = c.x - w / 2
    val top = c.y - h / 2
    // 뒤쪽 그림자 · 안쪽 (열려 있을 때)
    drawOval(Color.Black.copy(alpha = 0.12f * alpha), Offset(left - w * 0.05f, c.y + h / 2 - h * 0.08f), Size(w * 1.1f, h * 0.22f))
    if (open > 0.05f) drawRect(Color(0xFF8A5A2B).copy(alpha = alpha), Offset(left + w * 0.04f, top - h * 0.06f), Size(w * 0.92f, h * 0.14f))
    // 양쪽 날개 (윗모서리에 붙어서 바깥으로 열림)
    val flapW = w / 2
    val flapH = h * 0.42f
    for (sgn in listOf(-1f, 1f)) {
        val pivot = Offset(c.x + sgn * w / 2, top)
        rotate(sgn * 130f * open, pivot) {
            val x0 = if (sgn < 0) left else c.x
            drawRect(Color(0xFFE7B57A).copy(alpha = alpha), Offset(x0, top - flapH * 0.02f), Size(flapW, flapH * (1f - 0.98f * (1f - open))).let { if (open < 0.05f) Size(flapW, 3f) else it })
            drawRect(edge, Offset(x0, top - flapH * 0.02f), Size(flapW, if (open < 0.05f) 3f else flapH * (1f - 0.98f * (1f - open))), style = Stroke(1.5f))
        }
    }
    // 몸통
    drawRoundRect(body, Offset(left, top), Size(w, h), androidx.compose.ui.geometry.CornerRadius(4f))
    drawRoundRect(edge, Offset(left, top), Size(w, h), androidx.compose.ui.geometry.CornerRadius(4f), style = Stroke(2f))
    // 테이프 · 발바닥 도장
    drawRect(Color(0xFFF2D3A0).copy(alpha = alpha), Offset(c.x - w * 0.09f, top), Size(w * 0.18f, h * 0.5f))
    fxShape(FxShape.PAW, Offset(c.x + w * 0.27f, c.y + h * 0.12f), h * 0.16f, Color(0xFFB07A4F).copy(alpha = 0.8f * alpha))
}

/** 작은 뽁뽁이 한 장 (하늘색 판에 동글동글 알갱이) */
private fun DrawScope.wrapSheet(c: Offset, s: Float, alpha: Float, rot: Float) {
    if (alpha <= 0.01f || s <= 0.5f) return
    rotate(rot, c) {
        drawRoundRect(Color(0xFFBFE6FF).copy(alpha = 0.95f * alpha), c - Offset(s, s * 0.8f), Size(s * 2, s * 1.6f), androidx.compose.ui.geometry.CornerRadius(s * 0.3f))
        drawRoundRect(Color(0xFF6EC6FF).copy(alpha = alpha), c - Offset(s, s * 0.8f), Size(s * 2, s * 1.6f), androidx.compose.ui.geometry.CornerRadius(s * 0.3f), style = Stroke(s * 0.12f))
        for (ix in -1..1) for (iy in 0..1) {
            val d = c + Offset(ix * s * 0.62f, (iy - 0.5f) * s * 0.75f)
            drawCircle(Color.White.copy(alpha = 0.95f * alpha), s * 0.22f, d)
            drawCircle(Color(0xFF6EC6FF).copy(alpha = 0.7f * alpha), s * 0.22f, d, style = Stroke(s * 0.06f))
        }
    }
}

/**
 * 📦 상자냥: 뽁뽁이가 막은 뒤, 방울 아래에 상자가 툭 나와 날개를 열고
 * 뽁뽁이 한 장이 쏙 들어가 날개가 닫힘(통통) → 가운데 카드에
 * "📦 상자에 쏙! 뽁뽁이 챙김" · "🫧 보유 뽁뽁이 -1(지워짐) → 3개 그대로" · "🍀 50% 확률 성공!"
 */
@Composable
fun BoxSaveFx(b: BoxSaveBurst, onDone: (BoxSaveBurst) -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(BOX_FX_MS.toInt(), easing = LinearEasing))
        onDone(b)
    }
    val brown = Color(0xFFB0753A)
    val theme = remember { FxTheme(listOf(Color(0xFFE2B77A), Color(0xFF8FD3FF), Color(0xFFFFE680), Color.White, Color(0xFFFFB3C6)), listOf(FxShape.STAR, FxShape.HEART, FxShape.PAW), "📦") }
    val ps = remember { parts(20) }
    val unit = with(LocalDensity.current) { 1.dp.toPx() }
    val t = p.value
    val outA = if (t < 0.82f) 1f else ((1f - t) / 0.18f).coerceIn(0f, 1f)
    // 0 ~ 0.15 상자 등장 · 0.15 ~ 0.42 뽁뽁이가 날아 들어감 · 0.42 쏙! 닫힘
    val rise = (t / 0.15f).coerceIn(0f, 1f)
    val fly = ((t - 0.15f) / 0.27f).coerceIn(0f, 1f)
    val shut = ((t - 0.42f) / 0.08f).coerceIn(0f, 1f)
    val after = ((t - 0.42f) / 0.58f).coerceIn(0f, 1f)
    val r = if (b.radius > 0f) b.radius else 60f * unit
    val boxW = 64f * unit
    val boxH = 44f * unit
    val bounce = if (shut > 0f) sin(after * 18f) * (1f - after).coerceAtLeast(0f) * 6f * unit else 0f
    val boxC = b.at + Offset(0f, r * 0.75f + (1f - rise * rise) * 40f * unit - bounce)

    Canvas(Modifier.fillMaxSize()) {
        // 상자 뒤로 따뜻한 빛
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFE6B8).copy(alpha = 0.7f * rise * outA), Color.Transparent), boxC, 90f * unit),
            90f * unit, boxC,
        )
        val open = if (shut <= 0f) rise else 1f - shut
        cardboardBox(boxC, boxW, boxH, open, rise * outA)
        // 뽁뽁이 한 장: 방울에서 위로 살짝 떴다가 상자로 쏙
        if (fly > 0f && fly < 1f) {
            val from = b.at + Offset(0f, -r * 0.2f)
            val ctrl = Offset(b.at.x + 30f * unit, b.at.y - r * 0.9f)
            val to = boxC + Offset(0f, -boxH * 0.4f)
            val e = fly * fly * (3 - 2 * fly)
            val pos = from * ((1 - e) * (1 - e)) + ctrl * (2 * e * (1 - e)) + to * (e * e)
            wrapSheet(pos, (20f - 10f * e) * unit, 1f, -20f + 380f * e)
        }
        // 쏙! 반짝
        if (after > 0f && after < 0.55f) burst(boxC - Offset(0f, boxH * 0.4f), 70f * unit, after / 0.55f, theme, ps, rays = 10)
    }
    // 가운데 카드
    if (after > 0f) {
        val pop = if (after < 0.1f) 0.4f + after / 0.1f * 0.75f else (1.15f - (after - 0.1f) * 1.5f).coerceAtLeast(1f)
        val cross = ((after - 0.15f) / 0.1f).coerceIn(0f, 1f)
        val keepIn = ((after - 0.22f) / 0.1f).coerceIn(0f, 1f)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .scale(pop)
                    .alpha(outA)
                    .widthIn(min = 320.dp)
                    .background(Color(0xFFFFFBF2), RoundedCornerShape(24.dp))
                    .border(2.dp, Brush.horizontalGradient(listOf(brown, Color(0xFF6EC6FF), brown)), RoundedCornerShape(24.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    "📦 " + NewCatText.boxFxTitle,
                    fontSize = 23.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false,
                    style = TextStyle(brush = Brush.verticalGradient(listOf(Color(0xFFC98A3D), Color(0xFF8A5A2B)))),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .alpha(((after - 0.05f) / 0.08f).coerceIn(0f, 1f))
                        .background(Color(0xFF1F5E8C), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                ) {
                    Text("🫧 " + NewCatText.boxFxWraps + "  ", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD8F0FF), maxLines = 1, softWrap = false)
                    Text(
                        "-1", fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false,
                        color = Color(0xFFFF8A8A).copy(alpha = 1f - 0.6f * cross),
                        textDecoration = if (cross > 0.5f) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                    )
                    Text("  →  ", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color(0xFFFFE07A).copy(alpha = cross), maxLines = 1, softWrap = false)
                    Text(
                        if (b.wraps >= 0) NewCatText.boxFxSame(b.wraps) else NewCatText.boxFxKept,
                        fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, color = Color(0xFFFFE07A),
                        modifier = Modifier
                            .alpha(keepIn)
                            .scale(if (keepIn < 1f) 0.3f + keepIn * 1.1f else (1.4f - (after - 0.32f) * 2f).coerceIn(1f, 1.4f)),
                    )
                }
                Text(
                    NewCatText.boxFxLuck(com.bubble.game.game.Shop.BOX_SAVE_PCT),
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E9E5B), maxLines = 1, softWrap = false,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .alpha(((after - 0.3f) / 0.1f).coerceIn(0f, 1f)),
                )
            }
        }
    }
}

// ======================= 🫧 뽁뽁이 막기 =======================

/** 뽁뽁이 막기 효과 하나: [at] 맞을 방울 가운데, [radius] 방울 반지름, [from] 공격해 온 방울 (튕겨 나갈 방향) */
data class WrapBlock(val key: Long, val at: Offset, val radius: Float, val from: Offset)

/**
 * 🫧 뽁뽁이: 공격이 닿는 순간 방울을 뽁뽁이 막이 감싸고, 말랑하게 출렁이며
 * 공격을 왔던 쪽으로 튕겨 냄 → 막의 알갱이들이 톡톡 터지며 사라지고 "🫧 막았다!"
 */
@Composable
fun WrapBlockFx(w: WrapBlock, onDone: (WrapBlock) -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(1_300, easing = LinearEasing))
        onDone(w)
    }
    val blue = Color(0xFF6EC6FF)
    val deep = Color(0xFF3B8FD9)
    val density = LocalDensity.current
    val unit = with(density) { 1.dp.toPx() }
    val ps = remember { parts(10) }
    val t = p.value
    // 막 크기: 방울보다 조금 크게, 처음에 퐁 커졌다가 말랑하게 출렁
    val baseR = (if (w.radius > 0f) w.radius else 44f * unit) * 1.22f
    val grow = if (t < 0.12f) 0.55f + 0.6f * (t / 0.12f) else 1.15f - 0.15f * ((t - 0.12f) / 0.2f).coerceIn(0f, 1f)
    val wobble = sin(t * 38f) * 0.09f * kotlin.math.exp(-t * 4.5f)
    // 공격이 온 방향
    val d = w.from - w.at
    val len = sqrt(d.x * d.x + d.y * d.y).coerceAtLeast(1f)
    val dir = Offset(d.x / len, d.y / len)
    val ang = kotlin.math.atan2(dir.y, dir.x) * 180f / PI.toFloat()
    // 막이 사라지는 정도 (0.55 ~ 0.9 동안 알갱이가 터지며 사라짐)
    val fade = 1f - ((t - 0.55f) / 0.35f).coerceIn(0f, 1f)

    Canvas(Modifier.fillMaxSize()) {
        val r = baseR * grow
        // 맞은 쪽이 눌렸다 튀어나오는 말랑함: 공격 방향으로 납작 ↔ 길쭉
        val rx = r * (1f - wobble)
        val ry = r * (1f + wobble)
        rotate(ang, w.at) {
            val tl = Offset(w.at.x - rx, w.at.y - ry)
            val sz = Size(rx * 2, ry * 2)
            if (fade > 0f) {
                // 비닐 막
                drawOval(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.05f * fade), blue.copy(alpha = 0.28f * fade), Color.White.copy(alpha = 0.55f * fade)), w.at, r), tl, sz)
                drawOval(Color.White.copy(alpha = 0.95f * fade), tl, sz, style = Stroke(3.2f * unit))
                drawOval(deep.copy(alpha = 0.45f * fade), tl, sz, style = Stroke(1.2f * unit))
                // 뽁뽁이 알갱이 (막 안쪽 격자, 차례로 톡톡 터짐)
                val cell = r * 0.36f
                var row = -3
                while (row <= 3) {
                    var col = -3
                    while (col <= 3) {
                        val ox = (col + if (row % 2 == 0) 0f else 0.5f) * cell
                        val oy = row * cell * 0.87f
                        val nx = ox / rx
                        val ny = oy / ry
                        if (nx * nx + ny * ny < 0.78f) {
                            val c = Offset(w.at.x + ox, w.at.y + oy)
                            // 가운데서 먼 알갱이부터 터짐
                            val popAt = 0.5f + 0.3f * (1f - sqrt(nx * nx + ny * ny))
                            val pp = ((t - popAt) / 0.08f).coerceIn(0f, 1f)
                            if (pp < 1f) {
                                val br = cell * 0.36f * (1f + pp * 0.5f)
                                drawCircle(Color.White.copy(alpha = 0.55f * (1f - pp)), br, c)
                                drawCircle(deep.copy(alpha = 0.35f * (1f - pp)), br, c, style = Stroke(1f * unit))
                                drawCircle(Color.White.copy(alpha = 0.9f * (1f - pp)), br * 0.3f, c + Offset(-br * 0.3f, -br * 0.3f))
                            } else if (pp >= 1f && t < popAt + 0.16f) {
                                // 톡! 작은 고리
                                val q = ((t - popAt - 0.08f) / 0.08f).coerceIn(0f, 1f)
                                drawCircle(Color.White.copy(alpha = 0.8f * (1f - q)), cell * 0.35f * (1f + q), c, style = Stroke(1.5f * unit))
                            }
                        }
                        col++
                    }
                    row++
                }
            }
        }
        // 부딪힌 자리의 하얀 충격 고리 (공격이 온 쪽 가장자리)
        val hitPt = w.at + dir * baseR
        if (t < 0.35f) {
            val q = t / 0.35f
            drawCircle(Color.White.copy(alpha = 0.9f * (1f - q)), 10f * unit + 40f * unit * q, hitPt, style = Stroke(4f * unit * (1f - q) + 1f))
            for (k in 0 until 6) {
                val a = (k / 6f) * 2f * PI.toFloat() + ang * PI.toFloat() / 180f
                val o = hitPt + Offset(cos(a), sin(a)) * (14f * unit + 36f * unit * q)
                sparkle(o, 6f * unit * (1f - q), Color.White.copy(alpha = 1f - q))
            }
        }
        // 튕겨 나가는 공격 방울: 왔던 쪽으로 포물선을 그리며 날아가 작아짐
        if (t > 0.06f && t < 0.7f) {
            val q = ((t - 0.06f) / 0.64f).coerceIn(0f, 1f)
            val dist = (len * 0.55f).coerceAtMost(220f * unit) * (1f - (1f - q) * (1f - q))
            val perp = Offset(-dir.y, dir.x)
            val c = hitPt + dir * dist + perp * (sin(q * PI.toFloat()) * 46f * unit) - Offset(0f, sin(q * PI.toFloat()) * 30f * unit)
            val br = 13f * unit * (1f - q * 0.6f)
            val a = 1f - q
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = a), blue.copy(alpha = 0.6f * a), Color.Transparent), c, br * 2.2f), br * 2.2f, c)
            drawCircle(Color.White.copy(alpha = a), br, c, style = Stroke(2f * unit))
            // 꼬리 반짝이
            ps.forEachIndexed { i, pt ->
                val back = c - dir * (i * 7f * unit) + perp * ((pt.s - 0.5f) * 10f * unit)
                sparkle(back, (4f - i * 0.3f).coerceAtLeast(1f) * unit * a, blue.copy(alpha = a * (1f - i / 10f)))
            }
        }
    }
    // "🫧 막았다!"
    if (t > 0.08f) {
        val k = ((t - 0.08f) / 0.92f).coerceIn(0f, 1f)
        val textPx = baseR + 26f * unit
        Text(
            com.bubble.game.ui.WrapText.blockedPop,
            fontSize = 24.sp, fontWeight = FontWeight.Black,
            style = TextStyle(
                brush = Brush.verticalGradient(listOf(Color(0xFF8FD8FF), deep)),
                shadow = Shadow(Color.White, Offset(0f, 0f), 12f),
            ),
            modifier = Modifier
                .offset { IntOffset(w.at.x.roundToInt(), (w.at.y - textPx - k * 26f * unit).roundToInt()) }
                .graphicsLayer { translationX = -size.width / 2; translationY = -size.height / 2 }
                .scale(if (k < 0.12f) 0.3f + k / 0.12f * 1.1f else 1.4f - (k - 0.12f) * 0.4f)
                .alpha(if (k < 0.75f) 1f else ((1f - k) / 0.25f).coerceIn(0f, 1f)),
        )
    }
}

// ======================= 스킨별 승리 효과 · 타이머 테마 =======================

/** 승리 효과 겹(layer) 종류: 캐릭터마다 몇 개를 골라 씀 */
enum class WinFx { FIREWORKS, STORM, RAINBOW, NIGHT, PAWS, INK, SLED, CLOUDS, FLAMES, CRYSTAL }

/** 🔮 예언의 밤 별자리 (화면 비율 좌표, 차례로 이어짐) */
private val ORACLE_STARS = listOf(0.1f to 0.3f, 0.22f to 0.2f, 0.35f to 0.27f, 0.47f to 0.17f, 0.58f to 0.29f, 0.66f to 0.21f, 0.74f to 0.33f)

/** 캐릭터별 승리 효과 (테마 비는 모두 공통) */
fun winFx(side: Side, skin: Animal?): List<WinFx> = when (skin ?: if (com.bubble.game.game.SideLook.of(side) == Side.CAT) null else Animal.HAMSTER) {
    null -> listOf(WinFx.PAWS)                              // 🐾 고양이: 발자국이 콩콩
    Animal.HAMSTER -> listOf(WinFx.FIREWORKS)               // 🌻 햄스터: 해바라기씨 폭죽
    Animal.PINK_CAT -> listOf(WinFx.FIREWORKS)              // 💗 하트 폭죽
    Animal.BLACK_CAT -> listOf(WinFx.NIGHT)                 // 🌙 밤하늘 + 별똥별
    Animal.SNOW_HAMSTER -> listOf(WinFx.STORM)              // ❄️ 눈보라
    Animal.GOLD_HAMSTER -> listOf(WinFx.FIREWORKS)          // ✨ 금가루 폭죽
    Animal.LUCKY_CAT -> listOf(WinFx.FIREWORKS, WinFx.PAWS) // 💰 금화 폭죽 + 복 발자국
    Animal.OCTOPUS -> listOf(WinFx.FIREWORKS, WinFx.STORM)  // 💧 물방울 폭죽 + 물보라
    Animal.PENGUIN -> listOf(WinFx.SLED, WinFx.STORM)       // 🐧 썰매가 쌩 + 눈
    Animal.PANDA -> listOf(WinFx.FIREWORKS)                 // 💮 출석 도장 폭죽
    Animal.DRAGON -> listOf(WinFx.FLAMES, WinFx.FIREWORKS)  // 🐉 불꽃이 활활
    Animal.RABBIT -> listOf(WinFx.FIREWORKS)                // 🚩 깃발·별 폭죽
    Animal.UNICORN -> listOf(WinFx.RAINBOW, WinFx.FIREWORKS) // 🦄 무지개 + 별
    Animal.KNIGHT -> listOf(WinFx.FIREWORKS)                // 🛡️ 은빛 별 폭죽
    Animal.MORPH -> listOf(WinFx.STORM)                     // 🍃 나뭇잎 회오리
    Animal.TREASURE -> listOf(WinFx.FIREWORKS)              // 💎 보석 폭죽
    Animal.ORACLE -> listOf(WinFx.CRYSTAL, WinFx.FIREWORKS) // 🔮 예언의 밤 별자리 + 별
    Animal.TWIN -> listOf(WinFx.FIREWORKS)                  // 💞 하트 폭죽
    Animal.SANTA -> listOf(WinFx.FIREWORKS, WinFx.STORM)    // 🎅 선물 폭죽 + 눈보라
    Animal.NEW_YEAR -> listOf(WinFx.FIREWORKS)              // 🧧 복주머니 금화 폭죽
    Animal.CROWN -> listOf(WinFx.FIREWORKS, WinFx.RAINBOW)  // 👑 금빛 꽃가루 폭죽 + 왕실 무지개
    Animal.SPACE -> listOf(WinFx.NIGHT, WinFx.FIREWORKS)    // 🌌 밤하늘 별똥별 + 은하 폭죽
    Animal.PIRATE -> listOf(WinFx.FIREWORKS, WinFx.STORM)   // 🏴‍☠️ 금화 폭죽 + 파도 물방울
    Animal.TRAITOR_CAT -> listOf(WinFx.RAINBOW, WinFx.PAWS) // 🐱 무지개 + 고양이 발자국 (햄스터 편!)
    Animal.STRAY_CAT -> listOf(WinFx.FIREWORKS, WinFx.PAWS)  // 🍼 동전 폭죽 + 길냥이 발자국
    Animal.NINJA_CAT -> listOf(WinFx.STORM, WinFx.PAWS)      // 🥷 수리검 회오리 + 닌자 발자국
    Animal.SPY_CAT -> listOf(WinFx.NIGHT, WinFx.FIREWORKS)   // 🕶️ 밤 골목 + 불꽃놀이
    Animal.YARN_CAT -> listOf(WinFx.RAINBOW, WinFx.PAWS)    // 🧶 알록달록 털실 무지개 + 발자국
    Animal.BOX_CAT -> listOf(WinFx.FIREWORKS, WinFx.PAWS)    // 📦 상자에서 폭죽 + 발자국
    Animal.NIGHT_CAT -> listOf(WinFx.NIGHT)                  // 🌙 달과 별이 쏟아짐
    Animal.NINE_CAT -> listOf(WinFx.FLAMES, WinFx.RAINBOW)   // 🔥 목숨 불꽃 + 무지개
    Animal.SHEEP -> listOf(WinFx.CLOUDS)                    // ☁️ 구름이 둥실
    Animal.DOG -> listOf(WinFx.PAWS)                        // 🦴 발자국 + 뼈다귀
    Animal.GIRAFFE -> listOf(WinFx.STORM)                   // 🍃 잎사귀 회오리
}

/**
 * 이겼을 때 내 캐릭터 테마로 쏟아지는 비 + 캐릭터별 효과
 * (폭죽 · 눈보라 · 무지개 · 별똥별 · 발자국 · 먹물 · 썰매 · 구름 · 불꽃 · 예언 별자리). 승패에는 영향 없음 (모습만).
 * [clock]: 이번 판에 쓴 ⏱ 시계 햄스터 → 그 효과를 한 겹 더 ([ClockWinRain]).
 */
@Composable
fun WinRain(side: Side, skin: Animal?, clock: Animal? = null) {
    WinRainBase(side, skin)
    clock?.takeIf { it.consumable }?.let { ClockWinRain(it) }
}

/**
 * ⏱ 시계 햄스터 승리 효과 한 겹 (캐릭터 승리 효과 위에 겹쳐 그림, 캐릭터 색과 상관없이 원래 모양·색)
 * 🦴 작은: 발자국 + 뼈다귀 · ☁️ 중간: 구름이 둥실 · 🍃 큰: 나뭇잎 회오리
 */
@Composable
fun ClockWinRain(clock: Animal) {
    val t = rememberInfiniteTransition(label = "clockWin")
    val fall by t.animateFloat(0f, 1f, infiniteRepeatable(tween(4_600, easing = LinearEasing)), label = "clockFall")
    val parts = remember { parts(24) }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (clock) {
            Animal.GIRAFFE -> {
                // 🍃 나뭇잎이 왼쪽에서 오른쪽으로 빙글빙글 회오리
                val leaf = listOf(Color(0xFF6CCB5F), Color(0xFFFFC53D), Color(0xFFD9893A), Color(0xFF9BE07A))
                parts.forEachIndexed { i, q ->
                    val tt = (fall * (0.8f + q.s * 0.5f) + q.a) % 1f
                    val x = -60f + tt * (w + 160f) + sin(tt * 9f + i) * 40f
                    val y = (q.spin + 1f) / 2f * h * 0.9f + tt * h * 0.3f - h * 0.08f + cos(tt * 7f + i) * 36f
                    val r = (9f + q.s * 12f) * density
                    fxShape(FxShape.LEAF, Offset(x, y), r, leaf[i % leaf.size].copy(alpha = 0.95f), tt * 720f + i * 30f)
                }
            }
            Animal.SHEEP -> {
                // ☁️ 구름이 둥실 (위쪽에 천천히 흘러감)
                for (i in 0 until 4) {
                    val x = ((fall * (0.5f + i * 0.12f) + i * 0.31f) % 1.3f) * (w + 300f) - 200f
                    val y = h * (0.06f + i * 0.12f) + sin(fall * 2 * PI.toFloat() + i) * 8f * density
                    fxShape(FxShape.CLOUD, Offset(x, y), (30f + i * 6f).dp.toPx() / 2.2f, Color.White.copy(alpha = 0.9f))
                }
            }
            Animal.DOG -> {
                // 🦴 아래쪽을 콩콩 걸어가는 발자국 + 군데군데 뼈다귀
                val y0 = h * 0.9f
                for (k in 0 until 12) {
                    val step = (fall * 12f) % 12f
                    if (k > step) continue
                    val a = (1f - (step - k) / 12f).coerceIn(0f, 1f)
                    val x = w * (0.04f + k * 0.085f)
                    val y = y0 + (if (k % 2 == 0) -12f else 12f) * density
                    if (k % 4 == 3) fxShape(FxShape.BONE, Offset(x, y), 12.dp.toPx(), Color.White.copy(alpha = 0.9f * a), 20f)
                    else fxShape(FxShape.PAW, Offset(x, y), 10.dp.toPx(), Color(0xFFC98A4B).copy(alpha = 0.85f * a), 90f)
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun WinRainBase(side: Side, skin: Animal?) {
    val theme = remember(side, skin) { fxTheme(side, skin) }
    val layers = remember(side, skin) { winFx(side, skin) }
    val t = rememberInfiniteTransition(label = "winRain")
    val fall by t.animateFloat(0f, 1f, infiniteRepeatable(tween(4_200, easing = LinearEasing)), label = "fall")
    val boom by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1_400, easing = LinearEasing)), label = "boom")
    val drops = remember { parts(46) }
    val fireParts = remember { parts(26) }
    val flakes = remember { parts(34) }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // 밤하늘은 다른 것보다 먼저 (배경)
        if (WinFx.NIGHT in layers) {
            drawRect(Brush.verticalGradient(listOf(Color(0xCC1B1240), Color(0x553B2A6B), Color.Transparent), 0f, h * 0.7f))
            for (i in 0 until 3) {
                val tt = ((fall * 1.6f + i / 3f) % 1f)
                val start = Offset(w * (0.95f - i * 0.25f), h * (0.05f + i * 0.08f))
                val head = start + Offset(-w * 0.6f * tt, h * 0.35f * tt)
                val tail = head - Offset(-w * 0.18f, h * 0.1f)
                drawLine(Brush.linearGradient(listOf(Color.Transparent, Color(0xFFFFE680).copy(alpha = 1f - tt)), tail, head), tail, head, 4.dp.toPx() * (1f - tt), StrokeCap.Round)
                sparkle(head, 10.dp.toPx() * (1f - tt * 0.5f), Color.White.copy(alpha = 1f - tt))
            }
            fxShape(FxShape.MOON, Offset(w * 0.82f, h * 0.12f), 30.dp.toPx(), Color(0xFFFFE680))
        }
        if (WinFx.CRYSTAL in layers) {
            // 🔮 예언의 밤: 보랏빛 하늘 + 살랑이는 초승달 + 별이 하나씩 켜지며 이어지는 별자리
            drawRect(Brush.verticalGradient(listOf(Color(0x997C6CF2), Color(0x44B39DFF), Color.Transparent), 0f, h * 0.65f))
            fxShape(FxShape.MOON, Offset(w * 0.82f, h * 0.1f + sin(fall * 2 * PI.toFloat()) * 6.dp.toPx()), 28.dp.toPx(), Color(0xFFFFE680))
            val pts = ORACLE_STARS.map { (u, v) -> Offset(w * u, h * v) }
            val prog = fall * 1.4f * (pts.size - 1)
            for (i in 0 until pts.size - 1) {
                val seg = (prog - i).coerceIn(0f, 1f)
                if (seg > 0f) drawLine(Color(0xFFEDE4FF).copy(alpha = 0.8f), pts[i], pts[i] + (pts[i + 1] - pts[i]) * seg, 2.dp.toPx(), StrokeCap.Round)
            }
            pts.forEachIndexed { i, pt ->
                if (prog >= i - 0.01f) {
                    sparkle(pt, 9.dp.toPx() * (0.75f + 0.25f * sin(fall * 6 * PI.toFloat() + i)), Color.White)
                    drawCircle(Color(0xFFFFE680), 2.5f.dp.toPx(), pt)
                }
            }
            for (i in 0 until 18) {
                val q = drops[i]
                val tw = sin((fall * 3f + q.a) * 2 * PI.toFloat()).coerceAtLeast(0f)
                if (tw > 0.05f) sparkle(Offset(w * (q.k % 997) / 997f, h * 0.55f * q.s), 5.dp.toPx() * tw, Color.White.copy(alpha = 0.9f))
            }
        }
        if (WinFx.RAINBOW in layers) {
            val colors = listOf(Color(0xFFFF7EB3), Color(0xFFFFB86B), Color(0xFFFFE066), Color(0xFF7DDB9B), Color(0xFF7FC8FF), Color(0xFFB98CFF))
            val grow = (fall * 2f).coerceAtMost(1f)
            colors.forEachIndexed { i, c ->
                val r = w * (0.62f - i * 0.045f)
                drawArc(c.copy(alpha = 0.55f), 180f, 180f * grow, false, Offset(w / 2 - r, h * 0.42f - r), Size(r * 2, r * 2), style = Stroke(w * 0.04f))
            }
        }
        if (WinFx.CLOUDS in layers) {
            for (i in 0 until 5) {
                val x = ((fall * (0.6f + i * 0.15f) + i * 0.27f) % 1.3f) * (w + 300f) - 200f
                val y = h * (0.08f + i * 0.17f)
                fxShape(FxShape.CLOUD, Offset(x, y), (34f + i * 6f).dp.toPx() / 2.2f, Color.White.copy(alpha = 0.85f))
            }
        }
        // 공통: 테마 비
        drops.forEachIndexed { i, q ->
            val y = ((fall * (0.7f + q.s * 0.6f) + q.a) % 1f) * (h + 120f) - 60f
            val x = ((q.k % 997) / 997f) * w + sin(fall * 2 * PI.toFloat() * (1 + q.spin) + i) * 26f
            val r = (7f + q.s * 9f) * density
            val shape = theme.shapes[q.k % theme.shapes.size]
            val c0 = theme.colors[q.k % theme.colors.size]
            // 하얀 금화는 빈 고리처럼 보여서 테마 색으로
            val color = if (shape == FxShape.COIN && c0 == Color.White) theme.main else c0
            fxShape(shape, Offset(x, y), r, color.copy(alpha = 0.9f), fall * 360f * q.spin + q.k)
        }
        if (WinFx.STORM in layers) {
            val frost = if (skin == Animal.SNOW_HAMSTER || skin == Animal.PENGUIN || skin == Animal.OCTOPUS) Color(0xFFDFF4FF) else theme.colors[0].copy(alpha = 0.6f)
            drawRect(Brush.verticalGradient(listOf(frost.copy(alpha = 0.7f), Color.Transparent), 0f, h * 0.22f))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, frost.copy(alpha = 0.55f)), h * 0.8f, h))
            drawRect(Brush.horizontalGradient(listOf(frost.copy(alpha = 0.45f), Color.Transparent), 0f, w * 0.18f))
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, frost.copy(alpha = 0.45f)), w * 0.82f, w))
            // 캐릭터마다 날리는 것: 💧 문어·🏴‍☠️ 해적 = 물방울, 🥷 닌자냥 = 수리검,
            // 🎭 변신·🦒 큰 시계 햄스터 = 나뭇잎, ❄️ 눈송이·🐧 펭귄·🎅 산타 = 눈송이
            val big = when (skin) {
                Animal.OCTOPUS, Animal.PIRATE -> FxShape.DROP
                Animal.NINJA_CAT -> FxShape.SHURIKEN
                Animal.MORPH, Animal.GIRAFFE -> FxShape.LEAF
                else -> FxShape.SNOW
            }
            // 하얀 물방울·나뭇잎은 안 보여서 테마 색 중 흰색은 뺀다 (해적은 바다색만)
            val tint = if (skin == Animal.PIRATE) listOf(Color(0xFF29B6F6), Color(0xFFB3E5FC), Color(0xFF0277BD))
                else theme.colors.filter { it != Color.White }.ifEmpty { theme.colors }
            flakes.forEachIndexed { i, q ->
                val tt = (fall * (0.8f + q.s * 0.5f) + q.a) % 1f
                val x = -60f + tt * (w + 160f) + sin(tt * 9f + i) * 40f
                val y = (q.spin + 1f) / 2f * h * 0.9f + tt * h * 0.35f - h * 0.1f + cos(tt * 7f + i) * 30f
                val r = (10f + q.s * 14f) * density
                val c = when (big) {
                    FxShape.SNOW -> if (i % 3 == 0) Color(0xFF7FD3FF) else Color.White
                    FxShape.SHURIKEN -> if (i % 3 == 0) Color(0xFF3A3F4B) else Color(0xFF7D8799)
                    else -> tint[i % tint.size]
                }
                // 수리검은 훨씬 빠르게 돈다
                val spin = if (big == FxShape.SHURIKEN) tt * 2160f else tt * 540f
                fxShape(big, Offset(x, y), r, c.copy(alpha = 0.95f), spin + i * 20f)
                if (i % 4 == 0) sparkle(Offset(x + r, y - r), r * 0.5f * (0.5f + 0.5f * sin(fall * 40f + i)), Color.White)
            }
        }
        if (WinFx.PAWS in layers) {
            // 화면을 가로질러 콩콩 걸어가는 발자국 두 줄
            for (row in 0 until 2) {
                val y0 = h * (0.2f + row * 0.62f)
                for (k in 0 until 12) {
                    val step = (fall * 12f + row * 6f) % 12f
                    if (k > step) continue
                    val a = (1f - (step - k) / 12f).coerceIn(0f, 1f)
                    val x = w * (0.04f + k * 0.085f)
                    val y = y0 + (if (k % 2 == 0) -14f else 14f) * density
                    val c = if (skin == Animal.LUCKY_CAT) Color(0xFFFFC21A) else theme.main
                    fxShape(FxShape.PAW, Offset(x, y), 11.dp.toPx(), c.copy(alpha = 0.8f * a), 90f)
                }
            }
        }
        if (WinFx.INK in layers) {
            for (i in 0 until 7) {
                val q = drops[i * 5]
                val p = ((fall * 1.5f + i / 7f) % 1f)
                val c = Offset(w * (0.08f + (q.a * 0.84f)), h * (0.08f + q.s * 0.84f))
                val grow = if (p < 0.15f) p / 0.15f else 1f
                val a = if (p < 0.7f) 0.85f else (1f - p) / 0.3f * 0.85f
                fxShape(FxShape.INK, c, (26f + q.s * 22f).dp.toPx() * grow, Color(0xFF2E1F4D).copy(alpha = a), q.spin * 90f)
            }
        }
        if (WinFx.FLAMES in layers) {
            // 아래에서 활활 솟는 불꽃
            for (i in 0 until 14) {
                val q = drops[i * 3]
                val p = ((fall * 2.2f + q.a) % 1f)
                val x = w * (i + 0.5f) / 14f + sin(p * 12f + i) * 10f
                val y = h - p * h * 0.45f
                val r = (16f + q.s * 18f).dp.toPx() * (1f - p * 0.6f)
                fxShape(FxShape.FLAME, Offset(x, y), r, (if (i % 2 == 0) Color(0xFFFF6A2B) else Color(0xFFFFC21A)).copy(alpha = 1f - p), sin(p * 8f + i) * 12f)
            }
        }
        if (WinFx.SLED in layers) {
            // 아래쪽을 쌩 가로지르는 펭귄 썰매 + 얼음 자국
            val p = fall
            val y = h * 0.86f
            val x = -120f + p * (w + 240f)
            drawLine(Color(0xFFBFE9FF), Offset(0f, y + 22.dp.toPx()), Offset(x, y + 22.dp.toPx()), 4.dp.toPx(), StrokeCap.Round)
            drawLine(Color(0xFFBFE9FF), Offset(0f, y + 30.dp.toPx()), Offset(x, y + 30.dp.toPx()), 4.dp.toPx(), StrokeCap.Round)
            sled(Offset(x, y), 34.dp.toPx())
            for (k in 0 until 6) {
                val puff = Offset(x - (k + 1) * 26f, y + 20.dp.toPx() - sin(p * 30f + k) * 8f)
                fxShape(FxShape.SNOW, puff, (8f - k).coerceAtLeast(2f) * density, Color.White.copy(alpha = 1f - k / 6f), p * 400f)
            }
        }
        if (WinFx.FIREWORKS in layers) {
            val round = (fall * 3).toInt()
            for (k in 0 until 3) {
                val p = ((boom + k / 3f) % 1f)
                val seed = (round * 7 + k * 13) % 10
                val c = Offset(w * (0.2f + 0.3f * k + (seed - 5) * 0.01f), h * (0.18f + 0.07f * ((seed + k) % 4)))
                burst(c, size.minDimension * 0.16f, p, theme, fireParts, rays = 12)
            }
        }
    }
    // 🐧 썰매 위의 펭귄
    if (WinFx.SLED in layers) {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val x = -120f + fall * (wPx + 240f)
            val y = hPx * 0.86f
            val sz = with(LocalDensity.current) { 56.dp.toPx() }
            Critter(
                Side.CAT, Modifier.offset { IntOffset((x - sz / 2).roundToInt(), (y - sz * 0.85f).roundToInt()) }.size(56.dp),
                skin = Animal.PENGUIN, happy = true,
            )
        }
    }
}

/** 💧 물보라 [q]: 0 → 1. 물결 고리 두 겹 + 왕관처럼 솟았다 떨어지는 물방울 + 하얀 물보라 */
fun DrawScope.waterSplash(c: Offset, r: Float, q: Float) {
    if (q <= 0f || q >= 1f) return
    val water = Color(0xFF4FC3F7)
    val a = 1f - ((q - 0.6f) / 0.4f).coerceIn(0f, 1f)
    for (k in 0..1) {
        val w = ((q - k * 0.15f) / 0.75f).coerceIn(0f, 1f)
        if (w > 0f) drawOval(water.copy(alpha = 0.75f * (1f - w)), Offset(c.x - r * (0.3f + w * 0.9f), c.y - r * (0.3f + w * 0.9f) * 0.45f),
            Size(r * (0.3f + w * 0.9f) * 2, r * (0.3f + w * 0.9f) * 0.9f), style = Stroke((5f - k * 2f) * density))
    }
    val tau = (2 * PI).toFloat()
    for (i in 0 until 14) {
        val ang = -PI.toFloat() * (0.08f + 0.84f * i / 13f) + sin(i * 2.3f) * 0.12f
        val sp = 0.7f + ((i * 37) % 10) / 10f * 0.6f
        val x = c.x + cos(ang) * r * 1.6f * sp * q
        val y = c.y + sin(ang) * r * 2.1f * sp * q + q * q * r * 1.7f
        val sz = (3.5f + (i % 3) * 1.8f) * density * (1f - q * 0.4f)
        drawCircle((if (i % 4 == 0) Color(0xFFB3E5FC) else water).copy(alpha = 0.9f * a), sz, Offset(x, y))
        drawCircle(Color.White.copy(alpha = 0.75f * a), sz * 0.35f, Offset(x - sz * 0.3f, y - sz * 0.3f))
    }
    if (q < 0.45f) {
        val m = q / 0.45f
        repeat(6) { i ->
            val an = i * tau / 6 + 0.4f
            drawCircle(Color.White.copy(alpha = 0.7f * (1f - m)), r * 0.16f * (0.6f + m), c + Offset(cos(an) * r * 0.35f * m, sin(an) * r * 0.25f * m - r * 0.2f * m))
        }
    }
}

/** 🐧 썰매: 빨간 판 + 휘어진 날 (펭귄은 위에 따로 그림) */
fun DrawScope.sled(c: Offset, r: Float) {
    // 날 (앞이 위로 말림)
    val runner = Path().apply {
        moveTo(c.x - r * 1.1f, c.y + r * 0.62f)
        lineTo(c.x + r * 0.9f, c.y + r * 0.62f)
        quadraticTo(c.x + r * 1.35f, c.y + r * 0.62f, c.x + r * 1.25f, c.y + r * 0.2f)
    }
    drawPath(runner, Color(0xFF8A9BB5), style = Stroke(r * 0.12f, cap = StrokeCap.Round))
    for (dx in listOf(-0.6f, 0.5f)) drawLine(Color(0xFF8A9BB5), Offset(c.x + dx * r, c.y + r * 0.62f), Offset(c.x + dx * r, c.y + r * 0.35f), r * 0.1f)
    drawRoundRect(Color(0xFFE5303F), Offset(c.x - r * 1.05f, c.y + r * 0.15f), Size(r * 2.1f, r * 0.28f), androidx.compose.ui.geometry.CornerRadius(r * 0.1f))
    drawRoundRect(Color.White.copy(alpha = 0.4f), Offset(c.x - r * 0.95f, c.y + r * 0.18f), Size(r * 1.9f, r * 0.07f), androidx.compose.ui.geometry.CornerRadius(r * 0.05f))
}

/** 타이머 테마: ❄️ 눈송이 햄스터 = 얼음 게이지 · ✨ 황금 햄스터 = 황금 게이지. 그 외 null */
data class TimerTheme(val icon: String, val colors: List<Color>, val flake: FxShape)

fun timerTheme(skin: Animal?): TimerTheme? = when (skin) {
    Animal.SNOW_HAMSTER -> TimerTheme("❄️", listOf(Color(0xFFBFE9FF), Color(0xFF5CC8FF), Color(0xFF3A8DFF)), FxShape.SNOW)
    Animal.GOLD_HAMSTER -> TimerTheme("✨", listOf(Color(0xFFFFF4B0), Color(0xFFFFC21A), Color(0xFFFF9F1C)), FxShape.COIN)
    Animal.PINK_CAT -> TimerTheme("💗", listOf(Color(0xFFFFD6EC), Color(0xFFFF8FC4), Color(0xFFFF4FA0)), FxShape.HEART)
    Animal.SANTA -> TimerTheme("🎄", listOf(Color(0xFFFFFFFF), Color(0xFFFF6B6B), Color(0xFFE5303F)), FxShape.SNOW)
    Animal.NEW_YEAR -> TimerTheme("🧧", listOf(Color(0xFFFFE680), Color(0xFFFF8A65), Color(0xFFE5303F)), FxShape.COIN)
    Animal.CROWN -> TimerTheme("👑", listOf(Color(0xFFFFF4B0), Color(0xFFFFC21A), Color(0xFFE5303F)), FxShape.COIN)
    Animal.SPACE -> TimerTheme("🌌", listOf(Color(0xFFB3C7FF), Color(0xFF9B7BFF), Color(0xFF3B2A6B)), FxShape.STAR)
    Animal.PIRATE -> TimerTheme("⚓", listOf(Color(0xFFB3E5FC), Color(0xFF29B6F6), Color(0xFF0277BD)), FxShape.DROP)
    Animal.STRAY_CAT -> TimerTheme("🪙", listOf(Color(0xFFFFE3EA), Color(0xFFFFB3C6), Color(0xFFE88AA0)), FxShape.COIN)
    Animal.NINJA_CAT -> TimerTheme("🥷", listOf(Color(0xFFD6F5E8), Color(0xFF6CC3A0), Color(0xFF3A3F4B)), FxShape.LEAF)
    Animal.SPY_CAT -> TimerTheme("🕶️", listOf(Color(0xFFEDE6FF), Color(0xFFB79CFF), Color(0xFF4B3D7A)), FxShape.MOON)
    Animal.YARN_CAT -> TimerTheme("🧶", listOf(Color(0xFFFFE3F0), Color(0xFFFF9EC7), Color(0xFFE0609A)), FxShape.HEART)
    Animal.BOX_CAT -> TimerTheme("📦", listOf(Color(0xFFFFF1D6), Color(0xFFE2B77A), Color(0xFFA8743A)), FxShape.PAW)
    Animal.NIGHT_CAT -> TimerTheme("🌙", listOf(Color(0xFFE6E2FF), Color(0xFF9D8FE6), Color(0xFF4B3D8F)), FxShape.MOON)
    Animal.NINE_CAT -> TimerTheme("🔥", listOf(Color(0xFFF1EAFF), Color(0xFFC9A8FF), Color(0xFF7A5BC9)), FxShape.FLAME)
    Animal.BLACK_CAT -> TimerTheme("🌙", listOf(Color(0xFF9B8CFF), Color(0xFF6A4DE0), Color(0xFF3B2A6B)), FxShape.STAR)
    else -> null
}


// ======================= 강등 팝업 =======================

/** 계급이 내려갔을 때: 빗방울이 톡톡, 예전 배지 → 지금 배지, 얼마나 더 얻으면 돌아가는지 (응원) */
@Composable
fun RankDownNotice(from: com.bubble.game.game.Tier, score: Int, onDismiss: () -> Unit) {
    LaunchedEffect(Unit) { com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.RANK_DOWN) }
    val now = com.bubble.game.game.Tier.of(score)
    val need = (from.minScore - score).coerceAtLeast(1)
    val t = rememberInfiniteTransition(label = "rankDown")
    val rain by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1_800, easing = LinearEasing)), label = "rain")
    val pop = remember { Animatable(0f) }
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(450)
        drop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
    }
    val drops = remember { parts(40) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xE0303A55), Color(0xEE1D2234))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        // 톡톡 빗방울
        Canvas(Modifier.fillMaxSize()) {
            drops.forEachIndexed { i, q ->
                val y = ((rain * (0.8f + q.s * 0.6f) + q.a) % 1f) * (size.height + 60f) - 30f
                val x = ((q.k % 997) / 997f) * size.width
                val len = (10f + q.s * 14f) * density
                drawLine(Color(0xFF9FC3FF).copy(alpha = 0.45f), Offset(x, y), Offset(x - len * 0.15f, y + len), 2f * density, StrokeCap.Round)
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(28.dp)
                .scale(0.7f + 0.3f * pop.value)
                .alpha(pop.value.coerceIn(0f, 1f))
                .background(Brush.verticalGradient(listOf(Color(0xFFF4F7FF), Color(0xFFE9ECFA))), RoundedCornerShape(30.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(horizontal = 24.dp, vertical = 24.dp),
        ) {
            Text("😢", fontSize = 56.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                tr("계급이 내려갔어요", "Your rank went down", zh = "等级下降了", es = "Bajaste de rango", fr = "Ton rang a baissé",
                    de = "Dein Rang ist gesunken", pt = "Seu rank caiu", ru = "Ранг понизился", ja = "ランクが下がりました", th = "ระดับของคุณลดลง", vi = "Hạng của bạn bị giảm", id = "Pangkatmu turun", hi = "आपकी रैंक घट गई", ar = "انخفضت رتبتك", tw = "等級下降了"),
                fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ui.text,
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RankBadge(from.minScore, modifier = Modifier.alpha(0.55f))
                Text(
                    "  ➜  ", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Ui.text.copy(alpha = 0.6f),
                    modifier = Modifier.offset(y = (8f * (1f - drop.value)).dp),
                )
                // 지금 배지는 위에서 툭 떨어짐
                RankBadge(score, modifier = Modifier.offset(y = (-24f * (1f - drop.value)).dp).scale(0.8f + 0.2f * drop.value))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                tr("${need}점만 더 얻으면 다시 ${from.label}!", "Just $need more pts to get back to ${from.label}!",
                    zh = "再得 $need 分就能回到${from.label}！", es = "¡Solo $need pts para volver a ${from.label}!",
                    fr = "Plus que $need pts pour revenir en ${from.label} !", de = "Nur noch $need Pkt bis ${from.label}!",
                    pt = "Só mais $need pts para voltar ao ${from.label}!", ru = "Ещё $need очк. — и снова ${from.label}!",
                    ja = "あと${need}点で${from.label}に戻れます！", th = "อีกแค่ ${need} แต้มก็กลับไป ${from.label} ได้!", vi = "Chỉ cần thêm ${need} điểm để về lại ${from.label}!", id = "Tinggal ${need} poin lagi untuk kembali ke ${from.label}!", hi = "${from.label} पर लौटने के लिए बस ${need} अंक और!", ar = "${need} نقطة فقط وتعود إلى ${from.label}!", tw = "再得 ${need} 分就能回到${from.label}！"),
                fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ui.accent, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
                tr("지금은 ${now.label} 계급 · 계급 보너스 +${now.bonusPercent}%", "Now ${now.label} · rank bonus +${now.bonusPercent}%",
                    zh = "当前${now.label} · 等级奖励 +${now.bonusPercent}%", es = "Ahora ${now.label} · bonus +${now.bonusPercent}%",
                    fr = "Maintenant ${now.label} · bonus +${now.bonusPercent}%", de = "Jetzt ${now.label} · Bonus +${now.bonusPercent}%",
                    pt = "Agora ${now.label} · bônus +${now.bonusPercent}%", ru = "Сейчас ${now.label} · бонус +${now.bonusPercent}%",
                    ja = "今は${now.label} · ランクボーナス +${now.bonusPercent}%", th = "ตอนนี้ ${now.label} · โบนัสระดับ +${now.bonusPercent}%", vi = "Hiện là ${now.label} · thưởng hạng +${now.bonusPercent}%", id = "Sekarang ${now.label} · bonus pangkat +${now.bonusPercent}%", hi = "अब ${now.label} · रैंक बोनस +${now.bonusPercent}%", ar = "الآن ${now.label} · مكافأة الرتبة +${now.bonusPercent}%", tw = "當前${now.label} · 等級獎勵 +${now.bonusPercent}%"),
                fontSize = 13.sp, color = Ui.text.copy(alpha = 0.65f), modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(Ui.accent, Ui.primary)), RoundedCornerShape(50))
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(tr("다시 도전! 💪", "Let's climb back! 💪", zh = "再来挑战！💪", es = "¡A recuperarlo! 💪", fr = "On remonte ! 💪",
                    de = "Zurück nach oben! 💪", pt = "Bora subir! 💪", ru = "Вернём ранг! 💪", ja = "もう一度！💪", th = "ไต่กลับขึ้นไปกัน! 💪", vi = "Leo lại thôi! 💪", id = "Ayo naik lagi! 💪", hi = "चलो फिर ऊपर चढ़ें! 💪", ar = "هيا نصعد من جديد! 💪", tw = "再來挑戰！💪"),
                    color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
            }
        }
    }
}
