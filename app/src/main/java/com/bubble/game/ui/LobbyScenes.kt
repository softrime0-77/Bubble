package com.bubble.game.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.bubble.game.R
import com.bubble.game.game.Animal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 🎨 로비 배경: 내가 장착한 캐릭터마다 다른 그림 배경 (res/drawable-nodpi/lobby_bg_*.webp).
 * 그림은 아주 천천히 숨 쉬듯 확대·축소되고, 그 위에 캐릭터별 입자(꽃잎·눈·불티…)와
 * 공통 반짝이 층을 Canvas로 덧그려서 살아 움직이는 느낌을 줌.
 * (그림 속 가운데 자리는 비워 두었고, 로비의 큰 캐릭터가 그 자리에 올라감)
 */
@Composable
fun CharacterScene(skin: Animal?, modifier: Modifier = Modifier, paused: Boolean = false) {
    // 0 → 60초를 계속 되풀이 (장면마다 이 시간으로 움직임을 계산).
    // 팝업이 떠 있으면 [paused]: 배경은 가려져 있으니 멈춰서 폰이 팝업(랭킹 등)을 그리고 터치를 받는 데 힘을 쓰게
    val secState: androidx.compose.runtime.State<Float> =
        if (paused) androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        else rememberInfiniteTransition(label = "scene").animateFloat(0f, 60f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "sec")
    val sec by secState
    Box(modifier) {
        Image(
            painterResource(sceneArt(skin)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                // 20초에 한 번 아주 살짝 다가왔다 멀어짐 (60초 주기에 딱 맞게 3번)
                val z = 1.04f + 0.03f * sin(sec * (2f * PI.toFloat() / 20f))
                scaleX = z
                scaleY = z
            },
        )
        Canvas(Modifier.fillMaxSize()) {
            sceneParticles(skin, sec)
            // ✨ 모든 장면 위에: 보케 · 캐릭터 후광 · 반짝 별 · 금가루 · 빛줄기 쓸기 · 가장자리 그늘
            magicLayer(sec, fxFor(skin))
        }
    }
}

@DrawableRes
private fun sceneArt(skin: Animal?): Int = when (skin) {
    Animal.PINK_CAT -> R.drawable.lobby_bg_pink_cat
    Animal.BLACK_CAT -> R.drawable.lobby_bg_black_cat
    Animal.TRAITOR_CAT -> R.drawable.lobby_bg_traitor_cat
    Animal.SNOW_HAMSTER, Animal.PENGUIN -> R.drawable.lobby_bg_snow_hamster
    Animal.GOLD_HAMSTER -> R.drawable.lobby_bg_gold_hamster
    Animal.LUCKY_CAT -> R.drawable.lobby_bg_lucky_cat
    Animal.OCTOPUS -> R.drawable.lobby_bg_octopus
    Animal.PANDA -> R.drawable.lobby_bg_panda
    Animal.DRAGON -> R.drawable.lobby_bg_dragon
    Animal.RABBIT -> R.drawable.lobby_bg_rabbit
    Animal.KNIGHT -> R.drawable.lobby_bg_knight
    Animal.MORPH -> R.drawable.lobby_bg_morph
    Animal.TREASURE -> R.drawable.lobby_bg_treasure
    Animal.ORACLE -> R.drawable.lobby_bg_oracle
    Animal.TWIN -> R.drawable.lobby_bg_twin
    Animal.SANTA -> R.drawable.lobby_bg_santa
    Animal.NEW_YEAR -> R.drawable.lobby_bg_new_year
    Animal.UNICORN -> R.drawable.lobby_bg_unicorn
    Animal.CROWN -> R.drawable.lobby_bg_crown
    Animal.SPACE -> R.drawable.lobby_bg_space
    Animal.PIRATE -> R.drawable.lobby_bg_pirate
    Animal.STRAY_CAT -> R.drawable.lobby_bg_stray_cat
    Animal.NINJA_CAT -> R.drawable.lobby_bg_ninja_cat
    Animal.SPY_CAT -> R.drawable.lobby_bg_spy_cat
    Animal.YARN_CAT -> R.drawable.lobby_bg_yarn_cat
    Animal.BOX_CAT -> R.drawable.lobby_bg_box_cat
    Animal.NIGHT_CAT -> R.drawable.lobby_bg_night_cat
    Animal.NINE_CAT -> R.drawable.lobby_bg_nine_cat
    else -> R.drawable.lobby_bg_default
}

// ───────────────────────── 🌟 캐릭터별 움직이는 입자 ─────────────────────────

private fun DrawScope.sceneParticles(skin: Animal?, sec: Float) {
    when (skin) {
        Animal.PINK_CAT -> petals(sec)
        Animal.BLACK_CAT, Animal.TRAITOR_CAT, Animal.ORACLE -> nightStars(sec, fireflies = skin != Animal.ORACLE)
        Animal.SNOW_HAMSTER, Animal.PENGUIN, Animal.SANTA, Animal.NEW_YEAR -> snowfall(sec)
        Animal.GOLD_HAMSTER -> goldDust(sec)
        Animal.LUCKY_CAT -> fallingCoins(sec)
        Animal.OCTOPUS -> bubbles(sec, rainbow = false)
        Animal.MORPH -> bubbles(sec, rainbow = true)
        Animal.PANDA -> bambooLeaves(sec)
        Animal.DRAGON -> emberSparks(sec)
        Animal.RABBIT -> confettiRain(sec)
        Animal.TREASURE -> gemGlints(sec)
        Animal.TWIN -> risingHearts(sec)
        Animal.UNICORN -> pastelStars(sec)
        Animal.KNIGHT, Animal.CROWN -> goldDust(sec)
        Animal.SPACE -> pastelStars(sec)
        Animal.PIRATE -> bubbles(sec, rainbow = false)
        Animal.STRAY_CAT -> fallingCoins(sec)       // 🍼 동냥 그릇에 동전이 짤랑
        Animal.NINJA_CAT -> petals(sec)             // 🥷 기와지붕 위 벚꽃잎
        Animal.SPY_CAT -> nightStars(sec, fireflies = true) // 🕶️ 밤 골목
        Animal.YARN_CAT -> confettiRain(sec)        // 🧶 알록달록 털실 조각
        Animal.BOX_CAT -> butterflies(sec)          // 📦 햇살 드는 상자 방
        Animal.NIGHT_CAT -> nightStars(sec, fireflies = true) // 🌙 별빛 테라스 · 반딧불
        Animal.NINE_CAT -> pastelStars(sec)         // 🐈‍⬛ 마법의 숲 별빛
        else -> butterflies(sec)
    }
}

/** 🌸 벚꽃잎이 팔랑팔랑 */
private fun DrawScope.petals(sec: Float) {
    scFalling(scSeeds(40, 22), sec, 0.035f, 40f) { o, p ->
        rotate(sec * 60f * p.v + p.ph * 57f, o) {
            scale(1f, 0.55f + 0.45f * abs(cos(sec * 2f + p.ph)), o) {
                drawOval(Color(0xFFFF9EC4).copy(alpha = 0.9f), o - Offset(9f, 6f), Size(18f + p.s * 8f, 12f + p.s * 5f))
            }
        }
    }
}

/** 🌙 반짝이는 별 · 별똥별 · 반딧불 */
private fun DrawScope.nightStars(sec: Float, fireflies: Boolean) {
    scSeeds(50, 31).forEach { p ->
        val o = Offset(p.x * size.width, p.y * size.height * 0.7f)
        val a = scTwinkle(sec, p, 2.5f)
        if (p.s > 0.8f) scSparkle(o, 7f + p.s * 5f, Color.White.copy(alpha = a)) else drawCircle(Color.White.copy(alpha = a * 0.9f), 1.5f + p.s * 2f, o)
    }
    for (j in 0 until 3) {
        val k = scFrac(sec / (4f + j * 1.7f) + j * 0.37f)
        if (k < 0.18f) {
            val s = Offset(size.width * (0.1f + j * 0.25f + k * 3f), size.height * (0.26f + j * 0.06f + k * 1.2f))
            val tail = s - Offset(140f, 62f)
            drawLine(Brush.linearGradient(listOf(Color.White.copy(alpha = 0f), Color.White), tail, s), tail, s, 4f, StrokeCap.Round)
            scGlow(s, 16f, Color.White.copy(alpha = 0.8f))
        }
    }
    if (fireflies) scRising(scSeeds(14, 32), sec, 0.01f, 30f) { o, p -> scGlow(o, 14f, Color(0xFFFFF59D).copy(alpha = 0.6f * scTwinkle(sec, p, 3f))) }
}

/** ❄️ 소복소복 눈 */
private fun DrawScope.snowfall(sec: Float) {
    scFalling(scSeeds(60, 41), sec, 0.025f, 24f) { o, p ->
        if (p.s > 0.7f) scSnowflake(o, 7f + p.s * 9f, Color.White.copy(alpha = 0.95f), sec * 30f * p.v + p.ph * 57f)
        else drawCircle(Color.White.copy(alpha = 0.9f), 2.5f + p.s * 4.5f, o)
    }
}

/** ✨ 떠오르는 금빛 반짝이 */
private fun DrawScope.goldDust(sec: Float) {
    scRising(scSeeds(30, 51), sec, 0.012f, 30f) { o, p ->
        scSparkle(o, 6f + p.s * 10f, Color(0xFFFFF3C4).copy(alpha = scTwinkle(sec, p, 3f)))
    }
}

/** 🪙 빙글빙글 떨어지는 금화 */
private fun DrawScope.fallingCoins(sec: Float) {
    scFalling(scSeeds(18, 62), sec, 0.025f, 18f) { o, p ->
        val r = 11f + p.s * 7f
        scale(abs(cos(sec * 3f * p.v + p.ph)).coerceAtLeast(0.15f), 1f, o) {
            drawCircle(Color(0xFFFFC928), r, o)
            drawCircle(Color(0xFFE6A100), r * 0.62f, o, style = Stroke(3f))
            drawRect(Color(0xFFE6A100), o - Offset(r * 0.18f, r * 0.18f), Size(r * 0.36f, r * 0.36f))
        }
    }
}

/** 🫧 떠오르는 물방울 (변신 햄스터는 무지갯빛) */
private fun DrawScope.bubbles(sec: Float, rainbow: Boolean) {
    scRising(scSeeds(28, 72), sec, 0.025f, 16f) { o, p ->
        val r = 5f + p.s * 16f
        val col = if (rainbow) Color.hsv((sec * 20f + p.ph * 57f) % 360f, 0.45f, 1f) else Color.White
        drawCircle(col.copy(alpha = 0.6f), r, o, style = Stroke(2.5f))
        drawCircle(Color.White.copy(alpha = 0.75f), r * 0.25f, o + Offset(-r * 0.35f, -r * 0.35f))
    }
}

/** 🎋 팔랑 떨어지는 댓잎 */
private fun DrawScope.bambooLeaves(sec: Float) {
    scFalling(scSeeds(18, 82), sec, 0.02f, 50f) { o, p ->
        rotate(sin(sec * 1.5f + p.ph) * 50f + 30f, o) {
            drawOval(Color(0xFF58B24A), o - Offset(16f, 4f), Size(32f + p.s * 10f, 9f))
        }
    }
}

/** 🔥 위로 날아오르는 불티 */
private fun DrawScope.emberSparks(sec: Float) {
    scRising(scSeeds(44, 91), sec, 0.04f, 26f) { o, p ->
        val a = scTwinkle(sec, p, 5f)
        scGlow(o, 10f + p.s * 14f, Color(0xFFFFB13B).copy(alpha = 0.7f * a))
        drawCircle(Color(0xFFFFF0B3).copy(alpha = a), 2f + p.s * 3f, o)
    }
}

/** 🎉 쏟아지는 색종이 */
private fun DrawScope.confettiRain(sec: Float) {
    val cols = listOf(Color(0xFFFF6FA8), Color(0xFF7C6CF2), Color(0xFFFFC94D), Color(0xFF4DD0A8), Color(0xFF5AB4FF))
    scFalling(scSeeds(50, 102), sec, 0.03f, 30f) { o, p ->
        rotate(sec * 120f * p.v + p.ph * 57f, o) {
            scale(1f, abs(cos(sec * 3f + p.ph)).coerceAtLeast(0.2f), o) {
                drawRect(cols[(p.s * cols.size).toInt().coerceAtMost(cols.size - 1)], o - Offset(6f, 3f), Size(14f, 7f))
            }
        }
    }
}

/** 💎 보석이 반짝반짝 */
private fun DrawScope.gemGlints(sec: Float) {
    val gems = listOf(Color(0xFFFF5A8A), Color(0xFF5AD1FF), Color(0xFF7CFF9E), Color(0xFFB98CFF))
    scSeeds(18, 132).forEach { p ->
        val o = Offset(p.x * size.width, size.height * (0.25f + p.y * 0.6f))
        val a = scTwinkle(sec, p, 2.5f)
        scGlow(o, 30f, gems[(p.s * 4).toInt().coerceAtMost(3)].copy(alpha = 0.45f * a))
        scSparkle(o, 6f + 8f * a, Color.White.copy(alpha = a))
    }
    goldDust(sec)
}

/** 💞 둥실 떠오르는 하트 */
private fun DrawScope.risingHearts(sec: Float) {
    scRising(scSeeds(22, 151), sec, 0.02f, 24f) { o, p ->
        scHeart(o, 9f + p.s * 12f, (if (p.x < 0.5f) Color(0xFFFF7EB3) else Color(0xFFFF9EC4)).copy(alpha = 0.55f + p.s * 0.35f))
    }
}

/** 🌈 파스텔 별가루 */
private fun DrawScope.pastelStars(sec: Float) {
    val cols = listOf(Color(0xFFFFB3E6), Color(0xFFB3E5FF), Color(0xFFFFF3B0), Color(0xFFD7B3FF))
    scRising(scSeeds(30, 161), sec, 0.014f, 24f) { o, p ->
        scSparkle(o, 6f + p.s * 10f, cols[(p.s * 4).toInt().coerceAtMost(3)].copy(alpha = scTwinkle(sec, p, 3f)))
    }
}

/** 🦋 기본: 나비 두 마리 + 꽃가루 */
private fun DrawScope.butterflies(sec: Float) {
    listOf(Color(0xFF8EC9FF), Color(0xFFFFC46B), Color(0xFFFF9EC4)).forEachIndexed { i, col ->
        val c = Offset(
            size.width * (0.5f + 0.38f * sin(sec * 0.13f * (i + 1) + i * 2f)),
            size.height * (0.4f + 0.14f * cos(sec * 0.21f + i * 1.3f)),
        )
        scButterfly(c, 24f, col, sin(sec * 9f + i))
    }
    scRising(scSeeds(24, 11), sec, 0.01f, 30f) { o, p -> drawCircle(Color(0xFFFFF7C2).copy(alpha = 0.8f * scTwinkle(sec, p, 3f)), 2f + p.s * 3f, o) }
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
    Animal.CROWN -> Fx(Color(0xFFFFD54F), Color(0xFFFFF8DC), false)
    Animal.SPACE -> Fx(Color(0xFFB79CFF), Color(0xFFE6F0FF), true)
    Animal.PIRATE -> Fx(Color(0xFF7FE0FF), Color.White, false)
    Animal.STRAY_CAT -> Fx(Color(0xFFFFC2CF), Color(0xFFFFF6E0), false)
    Animal.NINJA_CAT -> Fx(Color(0xFFFFB3D6), Color(0xFFE8FFF4), false)
    Animal.SPY_CAT -> Fx(Color(0xFFFFD27F), Color(0xFFEDE6FF), true)
    Animal.YARN_CAT -> Fx(Color(0xFFFF9EC7), Color(0xFFFFF0F6), false)
    Animal.BOX_CAT -> Fx(Color(0xFFFFD27F), Color(0xFFFFF6E0), false)
    Animal.NIGHT_CAT -> Fx(Color(0xFFFFE07A), Color(0xFFE6E2FF), true)
    Animal.NINE_CAT -> Fx(Color(0xFFC9A8FF), Color(0xFFF1EAFF), true)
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

private fun DrawScope.scGlow(c: Offset, r: Float, color: Color) =
    drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), c, r), r, c)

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
