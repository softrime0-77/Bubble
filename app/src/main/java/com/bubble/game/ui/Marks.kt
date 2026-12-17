package com.bubble.game.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.bubble.game.game.Animal
import com.bubble.game.game.Side
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 공격받았지만 안 터진 상대 방울에 1초 남짓 남는 캐릭터 흔적 (모습만, 승패에는 영향 없음).
 * 눈송이 얼음 · 황금 코팅 · 핑크 하트 · 까망 발톱 · 복냥이 福 도장 · 문어 먹물 · 펭귄 눈 ·
 * 판다 발도장 · 아기 용 불꽃 · 토끼 발자국 · 유니콘 별가루 · 예언 수정구슬 별가루 · 보물 보석·금화 · 쌍둥이 하트 · 기본 고양이 발도장 · 기본 햄스터 해바라기씨
 */
enum class MarkKind { ICE, GOLD, HEART, CLAW, STAMP, INK, SNOW, BAMBOO, FIRE, HOP, MAGIC, STARDUST, JEWEL, TWIN_HEART, PAW, SEED, SPLASH, CHECK, FLAG, SLASH, LEAF, GALAXY, WAVE, SHURIKEN }

fun markKind(skin: Animal?, side: Side): MarkKind = when (skin) {
    Animal.SNOW_HAMSTER -> MarkKind.ICE
    Animal.GOLD_HAMSTER -> MarkKind.GOLD
    Animal.PINK_CAT -> MarkKind.HEART
    Animal.BLACK_CAT -> MarkKind.CLAW
    Animal.LUCKY_CAT -> MarkKind.STAMP
    Animal.OCTOPUS -> MarkKind.SPLASH   // 💧 물햄스터: 물보라
    Animal.PENGUIN -> MarkKind.SNOW
    Animal.PANDA -> MarkKind.CHECK      // 💮 출석 햄스터: 참 잘했어요 도장
    Animal.DRAGON -> MarkKind.FIRE
    Animal.RABBIT -> MarkKind.FLAG      // 🚩 연승 햄스터: Win 깃발 꽂기
    Animal.UNICORN -> MarkKind.MAGIC
    Animal.KNIGHT -> MarkKind.SLASH     // 🛡️ 기사 햄스터: 칼로 쓱 베기
    Animal.MORPH -> MarkKind.LEAF       // 🎭 변신 햄스터: 나뭇잎 위장 → 펑!
    Animal.TREASURE -> MarkKind.JEWEL   // 📦 보물 햄스터: 보석·금화가 퐁퐁
    Animal.ORACLE -> MarkKind.STARDUST  // 🔮 예언 햄스터: 수정구슬 별가루
    Animal.TWIN -> MarkKind.TWIN_HEART  // 👯 쌍둥이 햄스터: 쌍둥이 하트
    Animal.SANTA -> MarkKind.SNOW       // 🎅 산타 햄스터: 눈이 소복이
    Animal.NEW_YEAR -> MarkKind.STAMP   // 🧧 신년 햄스터: 빨간 福 도장
    Animal.TRAITOR_CAT -> MarkKind.PAW  // 🐱 배신냥: 고양이 발도장
    Animal.CROWN -> MarkKind.GOLD       // 👑 왕관 햄스터: 왕실 금빛 코팅
    Animal.SPACE -> MarkKind.GALAXY     // 🌌 우주 햄스터: 은하수 별가루
    Animal.PIRATE -> MarkKind.WAVE      // 🏴‍☠️ 해적 햄스터: 큰 파도가 촤악
    Animal.STRAY_CAT -> MarkKind.PAW    // 🍼 길냥이: 고양이 발도장
    Animal.NINJA_CAT -> MarkKind.SHURIKEN // 🥷 닌자냥: 수리검이 휙 날아와 콱
    Animal.SPY_CAT -> MarkKind.CLAW     // 🕶️ 스파이냥: 몰래 할퀴기
    Animal.YARN_CAT -> MarkKind.PAW     // 🧶 털실냥: 말랑 젤리 발도장
    Animal.BOX_CAT -> MarkKind.STAMP    // 📦 상자냥: 택배 도장 쾅
    Animal.NIGHT_CAT -> MarkKind.STARDUST // 🌙 밤냥이: 별빛 가루
    Animal.NINE_CAT -> MarkKind.FIRE    // 🐈‍⬛ 아홉목숨냥: 목숨 불꽃
    Animal.HAMSTER -> MarkKind.SEED
    else -> if (com.bubble.game.game.SideLook.of(side) == Side.CAT) MarkKind.PAW else MarkKind.SEED
}

/** [landFlag]: 공격한 쪽이 🚩 독립 햄스터(🌈 땅 주인)면 캐릭터 흔적 위에 무지개 깃발을 꽂음 */
data class HitMark(val key: Long, val at: Offset, val kind: MarkKind, val landFlag: Boolean = false)

const val HIT_MARK_MS = 1_400

@Composable
fun HitMarkFx(m: HitMark, onDone: (HitMark) -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(m.key) {
        p.animateTo(1f, tween(HIT_MARK_MS, easing = LinearEasing))
        onDone(m)
    }
    val seeds = remember(m.key) { val r = Random(m.key); List(14) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) } }
    Canvas(Modifier.fillMaxSize()) {
        val r = 62.dp.toPx()
        drawMark(m.kind, m.at, r, p.value, seeds)
        if (m.landFlag) drawLandFlag(m.at, r, p.value, seeds)
    }
}

/** 🌈 파스텔 무지개 줄무늬 (Story.kt 깃발과 같은 색) */
private val LandStripes = listOf(
    Color(0xFFFFB3C7), Color(0xFFFFD1A6), Color(0xFFFFF0A8),
    Color(0xFFBDEBC1), Color(0xFFB5D8FF), Color(0xFFD6C2FF),
)

/** 🚩 독립 햄스터: 방울 오른쪽 위에 무지개 깃발이 쿵 꽂히고 펄럭, 꽂힐 때 무지개 반짝이 */
private fun DrawScope.drawLandFlag(c: Offset, r: Float, p: Float, s: List<Triple<Float, Float, Float>>) {
    val a = fadeOf(p, inEnd = 0.08f, outStart = 0.8f)
    // 위에서 떨어져 꽂힘 (살짝 튕김)
    val drop = when {
        p < 0.14f -> 1f - p / 0.14f
        p < 0.24f -> -0.08f * sin((p - 0.14f) / 0.1f * PI.toFloat())
        else -> 0f
    }
    val base = Offset(c.x + r * 0.55f, c.y - r * 0.35f - drop * r * 1.4f)
    val top = Offset(base.x, base.y - r * 0.95f)
    // 깃대 + 금색 꼭지
    drawLine(Color(0xFF9C6B3E).copy(alpha = a), base, top, 3.5f.dp.toPx(), StrokeCap.Round)
    drawCircle(Color(0xFFFFD34D).copy(alpha = a), 4.dp.toPx(), top)
    // 펄럭이는 천 (세로로 나눠 줄무늬마다 물결)
    val fw = r * 0.72f
    val fh = r * 0.46f
    val steps = 10
    val sh = fh / LandStripes.size
    LandStripes.forEachIndexed { i, col ->
        val path = Path()
        for (k in 0..steps) {
            val x = top.x + fw * k / steps
            val w = sin(p * 18f + k * 0.7f) * r * 0.05f * (k / steps.toFloat())
            val y = top.y + r * 0.04f + i * sh + w
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        for (k in steps downTo 0) {
            val x = top.x + fw * k / steps
            val w = sin(p * 18f + k * 0.7f) * r * 0.05f * (k / steps.toFloat())
            path.lineTo(x, top.y + r * 0.04f + (i + 1) * sh + w + 0.5f)
        }
        path.close()
        drawPath(path, col.copy(alpha = a))
    }
    // 꽂히는 순간 무지개 반짝이 + 작은 고리
    if (p in 0.14f..0.5f) {
        val q = (p - 0.14f) / 0.36f
        drawCircle(Color.White.copy(alpha = 0.7f * (1f - q)), r * (0.15f + q * 0.5f), base, style = Stroke(2.5f.dp.toPx()))
        s.take(6).forEachIndexed { i, (u, v, _) ->
            val ang = u * (2 * PI).toFloat()
            val d = r * (0.2f + q * (0.5f + v * 0.3f))
            star(Offset(base.x + cos(ang) * d, base.y + sin(ang) * d * 0.6f), (3f + 3f * (1f - q)) * density, LandStripes[i % LandStripes.size].copy(alpha = 1f - q))
        }
    }
}

/** 0→0.15 나타남, 끝 0.25 동안 사라짐 */
private fun fadeOf(p: Float, inEnd: Float = 0.15f, outStart: Float = 0.75f) =
    (p / inEnd).coerceIn(0f, 1f) * (1f - ((p - outStart) / (1f - outStart)).coerceIn(0f, 1f))

private fun DrawScope.drawMark(kind: MarkKind, c: Offset, r: Float, p: Float, s: List<Triple<Float, Float, Float>>) {
    val a = fadeOf(p)
    val tau = (2 * PI).toFloat()
    when (kind) {
        // ❄️ 얼음이 덮였다가 쨍! 깨져 조각이 튐
        MarkKind.ICE -> {
            if (p < 0.72f) {
                drawCircle(Brush.radialGradient(listOf(Color(0x99E6F7FF), Color(0xCCAEE2FF), Color(0x99FFFFFF)), c, r), r * (0.7f + 0.3f * (p / 0.15f).coerceAtMost(1f)), c, alpha = a)
                repeat(6) { i ->
                    val ang = i * tau / 6 + 0.3f
                    val e = Offset(c.x + cos(ang) * r * 0.85f, c.y + sin(ang) * r * 0.85f)
                    drawLine(Color.White.copy(alpha = 0.9f * a), c, e, 3.dp.toPx(), StrokeCap.Round)
                    val mid = Offset(c.x + cos(ang) * r * 0.5f, c.y + sin(ang) * r * 0.5f)
                    for (d in listOf(-0.6f, 0.6f)) drawLine(Color.White.copy(alpha = 0.8f * a), mid, Offset(mid.x + cos(ang + d) * r * 0.22f, mid.y + sin(ang + d) * r * 0.22f), 2.dp.toPx(), StrokeCap.Round)
                }
                drawCircle(Color.White, r * 0.95f, c, alpha = 0.7f * a, style = Stroke(3.dp.toPx()))
            } else {
                val q = (p - 0.72f) / 0.28f
                s.take(10).forEachIndexed { i, (u, v, w) ->
                    val ang = u * tau
                    val d = r * (0.3f + q * (0.9f + v))
                    val pos = Offset(c.x + cos(ang) * d, c.y + sin(ang) * d + q * q * r * 0.6f)
                    val sz = (5f + w * 8f) * density
                    rotate(q * 360f * (if (i % 2 == 0) 1 else -1), pos) {
                        drawRect(Color(0xFFCDEFFF).copy(alpha = 1f - q), Offset(pos.x - sz / 2, pos.y - sz / 2), Size(sz, sz * 0.7f))
                    }
                }
            }
        }
        // 🏆 금빛 코팅 + 빛 줄기 + 반짝
        MarkKind.GOLD -> {
            drawCircle(Brush.radialGradient(listOf(Color(0x88FFF3B0), Color(0xAAFFC107), Color(0x55FFB300)), c, r), r, c, alpha = a)
            val x = c.x - r + p * 2.4f * r
            drawLine(Color.White.copy(alpha = 0.7f * a), Offset(x - r * 0.4f, c.y + r * 0.7f), Offset(x + r * 0.2f, c.y - r * 0.8f), 10.dp.toPx(), StrokeCap.Round)
            s.take(6).forEach { (u, v, w) -> star(Offset(c.x + (u - 0.5f) * r * 1.8f, c.y + (v - 0.5f) * r * 1.8f), (4f + 6f * sin((p * 3 + w) * PI.toFloat()).coerceAtLeast(0f)) * density, Color(0xFFFFF59D).copy(alpha = a)) }
        }
        // 🌸 볼 빨개지고 하트가 뿅뿅
        MarkKind.HEART -> {
            for (sx in listOf(-1f, 1f)) drawOval(Color(0xFFFF7EB3).copy(alpha = 0.45f * a), Offset(c.x + sx * r * 0.45f - r * 0.18f, c.y + r * 0.1f), Size(r * 0.36f, r * 0.2f))
            s.take(5).forEachIndexed { i, (u, _, w) ->
                val q = ((p - i * 0.08f) / 0.7f).coerceIn(0f, 1f)
                if (q > 0f) heartAt(Offset(c.x + (u - 0.5f) * r * 1.2f + sin(q * 6f + w * 6f) * 8f * density, c.y - q * r * 1.3f), (9f + w * 6f) * density, Color(0xFFFF5FA2).copy(alpha = (1f - q) * a))
            }
        }
        // 🐈‍⬛ 발톱 자국 세 줄
        MarkKind.CLAW -> {
            val draw = (p / 0.25f).coerceIn(0f, 1f)
            repeat(3) { i ->
                val off = (i - 1) * r * 0.32f
                val st = Offset(c.x - r * 0.4f + off, c.y - r * 0.6f)
                val en = Offset(c.x + r * 0.4f + off, c.y + r * 0.6f)
                val e = Offset(st.x + (en.x - st.x) * draw, st.y + (en.y - st.y) * draw)
                drawLine(Color(0xFF3A2A4F).copy(alpha = 0.85f * a), st, e, 7.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFFB39DDB).copy(alpha = 0.7f * a), Offset(st.x + 3 * density, st.y), Offset(e.x + 3 * density, e.y), 2.dp.toPx(), StrokeCap.Round)
            }
        }
        // 💰 빨간 福 도장 쾅
        MarkKind.STAMP -> {
            val slam = if (p < 0.15f) 1.8f - 0.8f * (p / 0.15f) else 1f
            val sz = r * 0.95f * slam
            val al = (p / 0.1f).coerceIn(0f, 1f) * (1f - ((p - 0.75f) / 0.25f).coerceIn(0f, 1f))
            rotate(-12f, c) {
                drawRoundRect(Color(0xFFE53935).copy(alpha = 0.85f * al), Offset(c.x - sz / 2, c.y - sz / 2), Size(sz, sz), androidx.compose.ui.geometry.CornerRadius(sz * 0.18f))
                drawRoundRect(Color.White.copy(alpha = 0.8f * al), Offset(c.x - sz * 0.42f, c.y - sz * 0.42f), Size(sz * 0.84f, sz * 0.84f), androidx.compose.ui.geometry.CornerRadius(sz * 0.14f), style = Stroke(2.dp.toPx()))
                drawContext.canvas.nativeCanvas.drawText("福", c.x, c.y + sz * 0.22f, Paint().apply {
                    color = android.graphics.Color.argb((255 * al).toInt(), 255, 255, 255)
                    textSize = sz * 0.62f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
                })
            }
            if (p in 0.15f..0.4f) drawCircle(Color(0xFFE53935).copy(alpha = 0.5f * (1f - (p - 0.15f) / 0.25f)), r * (0.6f + (p - 0.15f) * 3f), c, style = Stroke(4.dp.toPx()))
        }
        // 🐙 먹물 얼룩 철퍽
        MarkKind.INK -> {
            val ink = Color(0xFF3B2557)
            drawCircle(ink.copy(alpha = 0.75f * a), r * 0.45f * (p / 0.12f).coerceAtMost(1f), c)
            s.take(9).forEach { (u, v, w) ->
                val ang = u * tau
                val d = r * (0.35f + v * 0.55f) * (p / 0.15f).coerceAtMost(1f)
                drawCircle(ink.copy(alpha = 0.7f * a), (5f + w * 10f) * density, Offset(c.x + cos(ang) * d, c.y + sin(ang) * d + p * w * r * 0.4f))
            }
            drawCircle(Color.White.copy(alpha = 0.35f * a), r * 0.12f, Offset(c.x - r * 0.15f, c.y - r * 0.15f))
        }
        // 🐧 눈이 소복이 쌓였다가 털림
        MarkKind.SNOW -> {
            val fall = p > 0.7f
            val q = ((p - 0.7f) / 0.3f).coerceIn(0f, 1f)
            if (!fall) {
                val grow = (p / 0.3f).coerceIn(0f, 1f)
                // 방울 윗부분에 눈덩이가 몽글몽글 쌓임
                for (k in -3..3) {
                    val ang = (-90f + k * 22f) * PI.toFloat() / 180f
                    val pos = Offset(c.x + cos(ang) * r * 0.82f, c.y + sin(ang) * r * 0.82f)
                    drawCircle(Color.White.copy(alpha = 0.97f), r * (0.2f + 0.05f * (3 - kotlin.math.abs(k)) / 3f) * grow, pos)
                }
                drawCircle(Color(0xFFDDEFFF).copy(alpha = 0.6f * grow), r * 0.12f, Offset(c.x - r * 0.2f, c.y - r * 0.85f))
                s.take(8).forEach { (u, v, _) -> drawCircle(Color.White.copy(alpha = 0.9f), 4f * density, Offset(c.x + (u - 0.5f) * r * 1.6f, c.y - r * 1.4f + (p * 2f + v) % 1f * r * 1.1f)) }
            } else {
                s.take(12).forEach { (u, v, w) -> drawCircle(Color.White.copy(alpha = 1f - q), (3f + w * 4f) * density, Offset(c.x + (u - 0.5f) * r * 1.6f + (u - 0.5f) * q * r, c.y - r * 0.7f + q * (0.5f + v) * r * 1.6f)) }
            }
        }
        // 🐼 판다 발도장 + 대나무 잎
        MarkKind.BAMBOO -> {
            paw(Offset(c.x, c.y + r * 0.1f), r * 0.55f * (if (p < 0.12f) 1.4f - 0.4f * p / 0.12f else 1f), Color(0xFF2B2B2B).copy(alpha = 0.8f * a))
            s.take(3).forEachIndexed { i, (u, v, _) ->
                val pos = Offset(c.x + (u - 0.5f) * r * 1.3f, c.y - r * 0.55f + v * r * 0.3f)
                rotate(-30f + i * 35f, pos) { drawOval(Color(0xFF66BB6A).copy(alpha = a), Offset(pos.x - r * 0.22f, pos.y - r * 0.08f), Size(r * 0.44f, r * 0.16f)) }
            }
        }
        // 🐉 불꽃 화르륵 + 그을림 + 연기
        MarkKind.FIRE -> {
            drawCircle(Brush.radialGradient(listOf(Color(0x55FFC107), Color(0x22FF5722), Color.Transparent), Offset(c.x, c.y + r * 0.4f), r * 1.1f), r * 1.1f, c, alpha = a)
            drawCircle(Color(0xFF3E2723).copy(alpha = 0.15f * a), r * 0.85f, Offset(c.x, c.y + r * 0.1f))
            s.take(7).forEachIndexed { i, (u, v, w) ->
                val fl = 0.75f + 0.25f * sin((p * 18f + w * 10f))
                val base = Offset(c.x + (u - 0.5f) * r * 1.3f, c.y + r * 0.6f - kotlin.math.abs(u - 0.5f) * r * 0.4f)
                flame(base, r * (0.5f + v * 0.35f) * fl * (1f - p * 0.5f), a)
            }
            s.drop(7).take(5).forEach { (u, v, w) ->
                val q = (p * 1.2f + v) % 1f
                drawCircle(Color(0xFF9E9E9E).copy(alpha = 0.45f * (1f - q) * a), (8f + q * 16f) * density, Offset(c.x + (u - 0.5f) * r + sin(q * 5f + w) * 10f, c.y - q * r * 1.5f))
            }
        }
        // 🐰 발자국 콩콩 (세 번)
        MarkKind.HOP -> {
            repeat(3) { i ->
                val t0 = i * 0.18f
                if (p >= t0) {
                    val pos = Offset(c.x - r * 0.5f + i * r * 0.5f, c.y + r * 0.35f - i * r * 0.35f)
                    val pop = if (p < t0 + 0.08f) 1.3f - 0.3f * (p - t0) / 0.08f else 1f
                    for (sx in listOf(-1f, 1f)) drawOval(Color(0xFFF48FB1).copy(alpha = 0.85f * a), Offset(pos.x + sx * r * 0.1f - r * 0.07f * pop, pos.y - r * 0.16f * pop), Size(r * 0.14f * pop, r * 0.3f * pop))
                }
            }
        }
        // 🦄 무지개 고리 + 별가루
        MarkKind.MAGIC -> {
            val ring = List(7) { i -> Color.hsv((i * 50f + p * 360f) % 360f, 0.55f, 1f) }
            drawCircle(Brush.sweepGradient(ring, c), r * 0.95f, c, alpha = a, style = Stroke(6.dp.toPx()))
            s.take(10).forEachIndexed { i, (u, v, w) ->
                val ang = u * tau + p * 4f
                val d = r * (0.6f + v * 0.5f)
                star(Offset(c.x + cos(ang) * d, c.y + sin(ang) * d), (3f + w * 5f) * density, Color.hsv((i * 36f) % 360f, 0.35f, 1f).copy(alpha = a))
            }
        }
        // 🔮 수정구슬 별가루: 보랏빛 안개가 은은히 감돌고, 별가루가 하나씩 반짝이며 살랑 떠오름 (고리 없음)
        MarkKind.STARDUST -> {
            val glow = 0.85f + 0.15f * sin(p * 4f * PI.toFloat())
            drawCircle(Brush.radialGradient(listOf(Color(0x88EFE6FF), Color(0x80A58BFF), Color(0x00A58BFF)), c, r * glow), r * glow, c, alpha = a)
            drawCircle(Brush.radialGradient(listOf(Color(0x99FFFFFF), Color(0x00FFFFFF)), Offset(c.x - r * 0.3f, c.y - r * 0.35f), r * 0.35f), r * 0.35f, Offset(c.x - r * 0.3f, c.y - r * 0.35f), alpha = a)
            val dust = listOf(Color(0xFFB39DFF), Color(0xFF8FD3FF), Color(0xFFFFE680), Color.White)
            s.forEachIndexed { i, (u, v, w) ->
                val ang = u * tau
                val d = r * (0.15f + v * 0.75f)
                val tw = sin((p * 2.5f + w * 2f) * PI.toFloat()).coerceAtLeast(0f)
                if (tw > 0.01f) star(Offset(c.x + cos(ang) * d, c.y + sin(ang) * d - p * r * 0.3f), (2.5f + w * 4.5f) * tw * density, dust[i % dust.size].copy(alpha = a))
            }
            if (p < 0.35f) star(c, r * 0.3f * sin(p / 0.35f * PI.toFloat()), Color.White.copy(alpha = 0.95f))
        }
        // 💎 보물 흔적: 금빛 후광 + 보석·금화가 퐁퐁 튀어 올랐다 떨어짐 + 반짝
        MarkKind.JEWEL -> {
            drawCircle(Brush.radialGradient(listOf(Color(0x99FFF3B0), Color(0x66FFC21A), Color(0x00FFC21A)), c, r), r, c, alpha = a)
            val gems = listOf(Color(0xFF7FD3FF), Color(0xFFC9A6FF), Color(0xFFFF8FC0), Color(0xFF6EDBA6))
            s.take(9).forEachIndexed { i, (u, v, w) ->
                val q = ((p - i * 0.04f) / 0.75f).coerceIn(0f, 1f)
                if (q <= 0f || q >= 1f) return@forEachIndexed
                val pos = Offset(c.x + (u - 0.5f) * r * 2f * q, c.y + r * 0.25f - r * (0.55f + v * 0.45f) * 4f * q * (1f - q))
                val al = a * (1f - ((q - 0.8f) / 0.2f).coerceIn(0f, 1f))
                val sz = (6f + w * 4f) * density
                if (i % 3 == 0) fxShape(FxShape.COIN, pos, sz, Color(0xFFFFC21A).copy(alpha = al), q * 360f * (w - 0.5f))
                else gem(pos, sz * 1.15f, gems[i % gems.size].copy(alpha = al), q * 120f * (u - 0.5f))
            }
            s.drop(9).forEach { (u, v, w) ->
                star(Offset(c.x + (u - 0.5f) * r * 1.6f, c.y + (v - 0.5f) * r * 1.6f), (3f + 5f * sin((p * 3f + w) * PI.toFloat()).coerceAtLeast(0f)) * density, Color(0xFFFFF59D).copy(alpha = a))
            }
        }
        // 💞 쌍둥이 하트: 분홍·보라 하트 둘이 빙글빙글 돌며 가까워지다 가운데서 콩! 겹쳐지고 작은 하트가 사방으로 뿅뿅
        MarkKind.TWIN_HEART -> {
            val pink = Color(0xFFFF8FC0)
            val lilac = Color(0xFFB99BFF)
            val meet = 0.42f
            if (p < meet) {
                val q = p / meet
                val d = r * 0.6f * (1f - q * q)
                val ang = q * tau * 1.25f
                listOf(pink, lilac).forEachIndexed { k, col ->
                    val an = ang + k * PI.toFloat()
                    fxShape(FxShape.HEART, Offset(c.x + cos(an) * d, c.y + sin(an) * d * 0.6f), 12f * density, col.copy(alpha = a), sin(an) * 15f)
                }
            } else {
                val q = (p - meet) / (1f - meet)
                val pop = if (q < 0.15f) 1.3f * q / 0.15f else 1.3f - 0.3f * ((q - 0.15f) / 0.15f).coerceAtMost(1f)
                fxShape(FxShape.HEART, Offset(c.x + r * 0.14f, c.y - r * 0.08f), r * 0.3f * pop, lilac.copy(alpha = a), 12f)
                fxShape(FxShape.HEART, Offset(c.x - r * 0.1f, c.y + r * 0.04f), r * 0.3f * pop, pink.copy(alpha = a), -8f)
                repeat(8) { i ->
                    val an = i * tau / 8 + 0.2f
                    val d = r * (0.3f + q * 0.75f)
                    fxShape(FxShape.HEART, Offset(c.x + cos(an) * d, c.y + sin(an) * d), (5f + (i % 2) * 2f) * density * (1f - q * 0.5f), (if (i % 2 == 0) pink else lilac).copy(alpha = (1f - q) * a))
                }
            }
        }
        // 🌌 우주: 은하수가 빙글 돌며 별가루가 펑
        MarkKind.GALAXY -> galaxyBurst(c, r, p)
        // 🏴‍☠️ 해적: 큰 파도가 덮치고 물보라·금화
        MarkKind.WAVE -> pirateWave(c, r * 0.95f, p)
        MarkKind.SHURIKEN -> shuriken(c, r, p, s)
        // 💧 물보라: 물결 고리 두 겹 + 사방으로 튀는 물방울
        MarkKind.SPLASH -> {
            val water = Color(0xFF4FC3F7)
            for (k in 0..1) {
                val q = ((p - k * 0.15f) / 0.7f).coerceIn(0f, 1f)
                if (q > 0f) drawCircle(water.copy(alpha = 0.7f * (1f - q) * a), r * (0.3f + q * 0.8f), c, style = Stroke((5f - k * 2f) * density))
            }
            drawCircle(Brush.radialGradient(listOf(Color(0x664FC3F7), Color.Transparent), c, r), r, c, alpha = a)
            s.take(10).forEach { (u, v, w) ->
                val ang = u * tau
                val q = (p / 0.6f).coerceIn(0f, 1f)
                val d = r * (0.25f + q * (0.6f + v * 0.5f))
                val pos = Offset(c.x + cos(ang) * d, c.y + sin(ang) * d - sin(q * PI.toFloat()) * r * 0.35f + q * q * r * 0.3f)
                drawCircle(water.copy(alpha = 0.85f * a), (3f + w * 5f) * density * (1f - q * 0.4f), pos)
                drawCircle(Color.White.copy(alpha = 0.7f * a), (1.2f + w * 1.5f) * density, pos + Offset(-1.5f * density, -1.5f * density))
            }
        }
        // 💮 출석 도장: 빨간 동그라미 쾅 + 체크
        MarkKind.CHECK -> {
            val slam = if (p < 0.15f) 1.8f - 0.8f * (p / 0.15f) else 1f
            val rr = r * 0.5f * slam
            val al = (p / 0.1f).coerceIn(0f, 1f) * (1f - ((p - 0.75f) / 0.25f).coerceIn(0f, 1f))
            val red = Color(0xFFE53935)
            rotate(-10f, c) {
                drawCircle(red.copy(alpha = 0.85f * al), rr, c, style = Stroke(5.dp.toPx()))
                drawCircle(red.copy(alpha = 0.5f * al), rr * 0.78f, c, style = Stroke(2.dp.toPx()))
                val chk = Path().apply {
                    moveTo(c.x - rr * 0.45f, c.y)
                    lineTo(c.x - rr * 0.1f, c.y + rr * 0.35f)
                    lineTo(c.x + rr * 0.5f, c.y - rr * 0.35f)
                }
                drawPath(chk, red.copy(alpha = 0.9f * al), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
            }
            if (p in 0.15f..0.4f) drawCircle(red.copy(alpha = 0.4f * (1f - (p - 0.15f) / 0.25f)), r * (0.6f + (p - 0.15f) * 3f), c, style = Stroke(3.dp.toPx()))
        }
        // 🚩 Win 깃발이 콕 꽂히고 펄럭
        MarkKind.FLAG -> {
            val drop = if (p < 0.18f) (1f - p / 0.18f) else 0f
            val base = Offset(c.x - r * 0.15f, c.y + r * 0.45f - drop * r * 1.2f)
            val top = Offset(base.x, base.y - r * 1.0f)
            drawLine(Color(0xFF8D6E63).copy(alpha = a), base, top, 4.dp.toPx(), StrokeCap.Round)
            val wave = sin(p * 20f) * r * 0.06f
            val flag = Path().apply {
                moveTo(top.x, top.y)
                quadraticBezierTo(top.x + r * 0.35f, top.y - r * 0.05f + wave, top.x + r * 0.7f, top.y + r * 0.05f + wave)
                lineTo(top.x + r * 0.7f, top.y + r * 0.42f + wave)
                quadraticBezierTo(top.x + r * 0.35f, top.y + r * 0.32f - wave, top.x, top.y + r * 0.4f)
                close()
            }
            drawPath(flag, Color(0xFFE53935).copy(alpha = a))
            drawContext.canvas.nativeCanvas.drawText("Win", top.x + r * 0.35f, top.y + r * 0.3f, Paint().apply {
                color = android.graphics.Color.argb((255 * a).toInt(), 255, 255, 255)
                textSize = r * 0.24f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
            })
            // 꽂힐 때 작은 먼지
            if (p in 0.18f..0.4f) s.take(5).forEach { (u, _, w) ->
                val q = (p - 0.18f) / 0.22f
                drawCircle(Color(0xFFBCAAA4).copy(alpha = 0.6f * (1f - q)), (3f + w * 3f) * density, Offset(base.x + (u - 0.5f) * r * q, base.y - q * r * 0.15f))
            }
        }
        // 🛡️ 은빛 칼날이 쓱-싹! 휘어진 칼 궤적 → 빛나는 X자 베인 자국 → 칼끝에서 불꽃이 튐
        MarkKind.SLASH -> {
            // 두 번 벰: 왼쪽 위→오른쪽 아래 (쓱), 조금 뒤 오른쪽 위→왼쪽 아래 (싹)
            val cuts = listOf(
                Triple(Offset(c.x - r * 0.95f, c.y - r * 0.75f), Offset(c.x + r * 0.95f, c.y + r * 0.75f), 0f),
                Triple(Offset(c.x + r * 0.8f, c.y - r * 0.85f), Offset(c.x - r * 0.7f, c.y + r * 0.8f), 0.16f),
            )
            cuts.forEachIndexed { k, (st, en, t0) ->
                if (p < t0) return@forEachIndexed
                val lp = p - t0
                val cut = (lp / 0.12f).coerceIn(0f, 1f)
                val e = Offset(st.x + (en.x - st.x) * cut, st.y + (en.y - st.y) * cut)
                val mid = Offset((st.x + en.x) / 2, (st.y + en.y) / 2)
                // 칼이 지나간 초승달 잔상 (바깥으로 불룩)
                if (lp < 0.3f) {
                    val q = lp / 0.3f
                    val nx = -(en.y - st.y) * 0.35f
                    val ny = (en.x - st.x) * 0.35f
                    val sgn = if (k == 0) 1f else -1f
                    val arc = Path().apply {
                        moveTo(st.x, st.y)
                        quadraticTo(mid.x + nx * sgn, mid.y + ny * sgn, e.x, e.y)
                        quadraticTo(mid.x + nx * sgn * 0.3f, mid.y + ny * sgn * 0.3f, st.x, st.y)
                        close()
                    }
                    drawPath(arc, Brush.linearGradient(listOf(Color(0x00B3D4FF), Color(0xDDE3F0FF), Color.White), st, e), alpha = 1f - q)
                }
                val fade = a * (1f - ((p - 0.7f) / 0.3f).coerceIn(0f, 1f))
                // 베인 자국: 넓은 파란 빛 + 하얀 심 + 가운데 어두운 틈
                drawLine(Color(0xFF6FA8FF).copy(alpha = 0.45f * fade), st, e, 18.dp.toPx(), StrokeCap.Round)
                drawLine(Color.White.copy(alpha = fade), st, e, 6.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFF5B6B9A).copy(alpha = 0.55f * fade), st, e, 1.5f.dp.toPx(), StrokeCap.Round)
                // 칼끝 불꽃 (베는 동안 칼끝을 따라, 끝나면 끝점에서 튐)
                val tip = if (cut < 1f) e else en
                val q = ((lp - 0.04f) / 0.4f).coerceIn(0f, 1f)
                if (q in 0.001f..0.999f) s.take(7).forEach { (u, v, w) ->
                    val dirX = (en.x - st.x) / r
                    val dirY = (en.y - st.y) / r
                    val ang = kotlin.math.atan2(dirY, dirX) + (u - 0.5f) * 2.0f
                    val d = r * (0.1f + q * (0.4f + v * 0.5f))
                    star(Offset(tip.x + cos(ang) * d, tip.y + sin(ang) * d), (3f + 4f * w) * (1f - q) * density, (if (w > 0.5f) Color(0xFFFFE082) else Color(0xFFE3F0FF)).copy(alpha = 1f - q))
                }
            }
            // 번쩍! 두 번째 칼이 지나간 뒤 가운데 큰 반짝
            if (p in 0.26f..0.56f) {
                val q = (p - 0.26f) / 0.3f
                star(c, r * 0.5f * sin(q * PI.toFloat()), Color.White.copy(alpha = 0.95f))
            }
        }
        // 🎭 나뭇잎이 팔랑팔랑 붙어 위장했다가 펑! 연기와 함께 흩어짐
        MarkKind.LEAF -> {
            val poof = 0.6f
            val cols = listOf(Color(0xFF7CB342), Color(0xFF9CCC65), Color(0xFFA1887F), Color(0xFFC9B98A), Color(0xFF6E8B4E))
            s.take(8).forEachIndexed { i, (u, v, w) ->
                val ang = u * tau
                val home = Offset(c.x + cos(ang) * r * (0.25f + v * 0.5f), c.y + sin(ang) * r * (0.25f + v * 0.5f))
                val pos: Offset
                val al: Float
                if (p < poof) {
                    val q = ((p / 0.32f) - i * 0.06f).coerceIn(0f, 1f)
                    val ease = 1f - (1f - q) * (1f - q)
                    val from = Offset(home.x + (u - 0.5f) * r * 1.6f, home.y - r * 1.3f)
                    pos = Offset(from.x + (home.x - from.x) * ease + sin(q * 9f + i) * r * 0.08f * (1f - q), from.y + (home.y - from.y) * ease)
                    al = q
                } else {
                    val q = (p - poof) / (1f - poof)
                    pos = Offset(home.x + cos(ang) * r * 0.9f * q, home.y + sin(ang) * r * 0.9f * q - r * 0.3f * q)
                    al = 1f - q
                }
                rotate(w * 360f + sin(p * 18f + i) * 18f, pos) { leaf(pos, r * (0.2f + w * 0.08f), cols[i % cols.size].copy(alpha = al)) }
            }
            // 펑! 하얀 연기
            if (p > poof) {
                val q = (p - poof) / (1f - poof)
                s.take(6).forEach { (u, v, _) ->
                    val ang = u * tau
                    val d = r * (0.2f + q * 0.55f)
                    drawCircle(Color.White.copy(alpha = 0.75f * (1f - q)), r * (0.22f + v * 0.15f) * (0.6f + q), Offset(c.x + cos(ang) * d, c.y + sin(ang) * d))
                }
                drawCircle(Color.White.copy(alpha = 0.8f * (1f - q)), r * (0.3f + q * 0.5f), c, style = Stroke(3.dp.toPx()))
            }
        }
        // 🐱 분홍 발바닥 도장
        MarkKind.PAW -> paw(Offset(c.x, c.y + r * 0.1f), r * 0.5f * (if (p < 0.12f) 1.4f - 0.4f * p / 0.12f else 1f), Color(0xFFFF8FB8).copy(alpha = 0.85f * a))
        // 🐹 해바라기씨 톡톡
        MarkKind.SEED -> s.take(5).forEachIndexed { i, (u, v, _) ->
            val q = ((p - i * 0.05f) / 0.5f).coerceIn(0f, 1f)
            val pos = Offset(c.x + (u - 0.5f) * r * 1.2f, c.y - r * 0.2f + (v - 0.5f) * r * 0.8f - sin(q * PI.toFloat()) * r * 0.3f)
            rotate(u * 180f, pos) {
                drawOval(Color(0xFF4E342E).copy(alpha = a), Offset(pos.x - r * 0.1f, pos.y - r * 0.17f), Size(r * 0.2f, r * 0.34f))
                drawLine(Color(0xFFEFEBE9).copy(alpha = a), Offset(pos.x, pos.y - r * 0.12f), Offset(pos.x, pos.y + r * 0.12f), 2.dp.toPx())
            }
        }
    }
}

/** 🍃 나뭇잎 하나 (가운데 잎맥) */
private fun DrawScope.leaf(c: Offset, len: Float, color: Color) {
    val path = Path().apply {
        moveTo(c.x, c.y - len)
        quadraticTo(c.x + len * 0.7f, c.y, c.x, c.y + len)
        quadraticTo(c.x - len * 0.7f, c.y, c.x, c.y - len)
        close()
    }
    drawPath(path, color)
    drawLine(Color(0xFF3E5A2A).copy(alpha = color.alpha * 0.6f), Offset(c.x, c.y - len * 0.8f), Offset(c.x, c.y + len * 1.15f), 1.5f.dp.toPx(), StrokeCap.Round)
}

/** 💎 보석: 위는 납작, 아래는 뾰족 + 밝은 면과 허리선 */
private fun DrawScope.gem(c: Offset, r: Float, color: Color, rot: Float) {
    rotate(rot, pivot = c) {
        val body = Path().apply {
            moveTo(c.x - r * 0.55f, c.y - r * 0.55f); lineTo(c.x + r * 0.55f, c.y - r * 0.55f)
            lineTo(c.x + r, c.y - r * 0.1f); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y - r * 0.1f); close()
        }
        drawPath(body, color)
        val facet = Path().apply {
            moveTo(c.x - r * 0.55f, c.y - r * 0.55f); lineTo(c.x - r * 0.15f, c.y - r * 0.1f)
            lineTo(c.x, c.y + r); lineTo(c.x - r, c.y - r * 0.1f); close()
        }
        drawPath(facet, Color.White.copy(alpha = color.alpha * 0.35f))
        drawLine(Color.White.copy(alpha = color.alpha * 0.8f), Offset(c.x - r, c.y - r * 0.1f), Offset(c.x + r, c.y - r * 0.1f), r * 0.12f)
    }
}

private fun DrawScope.star(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r * 1.6f)
        quadraticTo(c.x, c.y, c.x + r * 1.6f, c.y)
        quadraticTo(c.x, c.y, c.x, c.y + r * 1.6f)
        quadraticTo(c.x, c.y, c.x - r * 1.6f, c.y)
        quadraticTo(c.x, c.y, c.x, c.y - r * 1.6f)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.heartAt(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y + r * 0.9f)
        cubicTo(c.x - r * 1.6f, c.y - r * 0.2f, c.x - r * 0.6f, c.y - r * 1.3f, c.x, c.y - r * 0.45f)
        cubicTo(c.x + r * 0.6f, c.y - r * 1.3f, c.x + r * 1.6f, c.y - r * 0.2f, c.x, c.y + r * 0.9f)
        close()
    }
    drawPath(p, color)
}

/** 발바닥: 큰 패드 + 발가락 넷 */
private fun DrawScope.paw(c: Offset, r: Float, color: Color) {
    drawOval(color, Offset(c.x - r * 0.45f, c.y - r * 0.1f), Size(r * 0.9f, r * 0.7f))
    val toes = listOf(Offset(-0.55f, -0.35f), Offset(-0.2f, -0.65f), Offset(0.2f, -0.65f), Offset(0.55f, -0.35f))
    toes.forEach { t -> drawOval(color, Offset(c.x + t.x * r - r * 0.15f, c.y + t.y * r - r * 0.18f), Size(r * 0.3f, r * 0.36f)) }
}

private fun DrawScope.flame(base: Offset, h: Float, a: Float) {
    val outer = Path().apply {
        moveTo(base.x, base.y - h)
        cubicTo(base.x + h * 0.5f, base.y - h * 0.5f, base.x + h * 0.4f, base.y, base.x, base.y)
        cubicTo(base.x - h * 0.4f, base.y, base.x - h * 0.5f, base.y - h * 0.5f, base.x, base.y - h)
        close()
    }
    drawPath(outer, Color(0xFFFF7043).copy(alpha = 0.9f * a))
    val inner = Path().apply {
        moveTo(base.x, base.y - h * 0.6f)
        cubicTo(base.x + h * 0.25f, base.y - h * 0.3f, base.x + h * 0.2f, base.y, base.x, base.y)
        cubicTo(base.x - h * 0.2f, base.y, base.x - h * 0.25f, base.y - h * 0.3f, base.x, base.y - h * 0.6f)
        close()
    }
    drawPath(inner, Color(0xFFFFEB3B).copy(alpha = 0.95f * a))
}

/** 🥷 수리검: 왼쪽 위에서 핑글핑글 날아와 방울에 콱! 박힘 → 금 + 불티 → 살짝 흔들리다 멈춤 */
private fun DrawScope.shuriken(c: Offset, r: Float, p: Float, s: List<Triple<Float, Float, Float>>) {
    val hitAt = 0.22f
    val target = Offset(c.x + r * 0.08f, c.y - r * 0.05f)
    val from = Offset(c.x - r * 2.3f, c.y - r * 1.7f)
    val fade = 1f - ((p - 0.75f) / 0.25f).coerceIn(0f, 1f)
    val size = r * 0.58f
    if (p < hitAt) {
        // 날아오는 중: 빠르게 돌며 바람 줄 3개
        val q = p / hitAt
        val e = q * q * (3f - 2f * q)
        val pos = Offset(from.x + (target.x - from.x) * e, from.y + (target.y - from.y) * e)
        for (k in 0..2) {
            val off = (k - 1) * size * 0.45f
            val back = Offset(pos.x - (target.x - from.x) * 0.28f, pos.y - (target.y - from.y) * 0.28f)
            drawLine(Color(0xFFB8C4D6).copy(alpha = 0.55f * (1f - k * 0.25f)), Offset(back.x + off * 0.6f, back.y - off), Offset(pos.x + off * 0.6f, pos.y - off), (3f - k * 0.6f).dp.toPx(), StrokeCap.Round)
        }
        shurikenStar(pos, size, q * 1440f, 1f)
        return
    }
    val lp = p - hitAt
    // 박힌 자리: 방울에 금이 쩍
    val crack = (lp / 0.08f).coerceIn(0f, 1f)
    repeat(7) { i ->
        val (u, v, _) = s[i]
        val ang = i * (2 * PI.toFloat()) / 7 + u * 0.6f
        val len = r * (0.55f + v * 0.35f) * crack
        val mid = Offset(target.x + cos(ang) * len * 0.55f, target.y + sin(ang) * len * 0.55f)
        val bend = ang + (v - 0.5f) * 0.7f
        val end = Offset(mid.x + cos(bend) * len * 0.45f, mid.y + sin(bend) * len * 0.45f)
        drawLine(Color.White.copy(alpha = 0.85f * fade), target, mid, 2.5f.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.7f * fade), mid, end, 1.8f.dp.toPx(), StrokeCap.Round)
        drawLine(Color(0xFF6E7A90).copy(alpha = 0.35f * fade), target, mid, 0.8f.dp.toPx(), StrokeCap.Round)
    }
    // 콱! 충격 고리 + 불티
    if (lp < 0.25f) {
        val q = lp / 0.25f
        drawCircle(Color.White.copy(alpha = 0.8f * (1f - q)), size * (0.6f + q * 1.1f), target, style = Stroke((5f * (1f - q) + 1f).dp.toPx()))
        s.drop(7).take(7).forEach { (u, v, w) ->
            val ang = u * 2 * PI.toFloat()
            val d = size * (0.5f + q * (1.2f + v))
            val pt = Offset(target.x + cos(ang) * d, target.y + sin(ang) * d + q * q * r * 0.3f)
            drawCircle(Color(0xFFFFE08A).copy(alpha = 1f - q), (2.5f + w * 2.5f).dp.toPx() * (1f - q * 0.5f), pt)
        }
    }
    // 박힌 수리검: 부르르 떨다가 멈춤
    val wob = sin(lp * 70f) * 9f * (1f - (lp / 0.3f).coerceIn(0f, 1f))
    shurikenStar(target, size, 1440f + 18f + wob, fade)
}

/** 네 날 수리검 한 개 (은빛 날 + 밝은 모서리 + 가운데 구멍) */
private fun DrawScope.shurikenStar(c: Offset, size: Float, deg: Float, a: Float) {
    rotate(deg, c) {
        val blade = Path()
        for (i in 0 until 4) {
            val t = i * PI.toFloat() / 2 - PI.toFloat() / 2
            val tip = Offset(c.x + cos(t) * size, c.y + sin(t) * size)
            val l = Offset(c.x + cos(t - 0.62f) * size * 0.3f, c.y + sin(t - 0.62f) * size * 0.3f)
            val rr = Offset(c.x + cos(t + 0.62f) * size * 0.3f, c.y + sin(t + 0.62f) * size * 0.3f)
            // 날이 살짝 휘어 돌아가는 모양
            val hook = Offset(c.x + cos(t + 0.35f) * size * 0.72f, c.y + sin(t + 0.35f) * size * 0.72f)
            if (i == 0) blade.moveTo(l.x, l.y) else blade.lineTo(l.x, l.y)
            blade.lineTo(tip.x, tip.y)
            blade.quadraticTo(hook.x, hook.y, rr.x, rr.y)
        }
        blade.close()
        // 그림자
        translateShadow(blade, a)
        drawPath(blade, Brush.linearGradient(listOf(Color(0xFFE9EEF5), Color(0xFF9AA6B8), Color(0xFF4E5767)), Offset(c.x - size, c.y - size), Offset(c.x + size, c.y + size)), alpha = a)
        drawPath(blade, Color(0xFF2E3440).copy(alpha = 0.8f * a), style = Stroke(1.6f.dp.toPx()))
        // 날마다 반짝이는 칼날 선
        for (i in 0 until 4) {
            val t = i * PI.toFloat() / 2 - PI.toFloat() / 2
            drawLine(Color.White.copy(alpha = 0.75f * a), Offset(c.x + cos(t) * size * 0.25f, c.y + sin(t) * size * 0.25f), Offset(c.x + cos(t) * size * 0.85f, c.y + sin(t) * size * 0.85f), 1.4f.dp.toPx(), StrokeCap.Round)
        }
        drawCircle(Color(0xFF3B4250).copy(alpha = a), size * 0.17f, c)
        drawCircle(Color(0xFFE7E1F5).copy(alpha = a), size * 0.09f, c)
    }
}

private fun DrawScope.translateShadow(path: Path, a: Float) {
    val sh = Path().apply { addPath(path, Offset(2.5f.dp.toPx(), 3f.dp.toPx())) }
    drawPath(sh, Color.Black.copy(alpha = 0.18f * a))
}
