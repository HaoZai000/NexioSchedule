package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.*

private val paper = listOf(honey, Color(0xff6e99ff), peach, Color(0xff45ceb5), Color(0xffaf91ff))
private val fuse = listOf(seaGold, Color(0xff659cff), peach)

internal data class Burst(val start: Offset, val end: Offset, val radius: Float) {
    fun rocket(u: Float): Offset {
        val bend = min(start.y.coerceAtLeast(0f), end.y) * .42f
        return start + (end - start) * u - Offset(0f, min(radius * .56f, bend) * u.arc(0f, 1f))
    }
}

internal fun newYearBurst(i: Int, size: Size, stage: Offset, h: Float): Burst {
    val radius = minOf(size.width * .178f, size.height * .211f, h * .441f) * if (i == 1) 1f else .894f
    val at = Offset(size.width * (.214f + .286f * i),
        max(radius * 1.23f, stage.y - h * if (i == 1) .455f else .286f))
    return Burst(stage + Outfit.Party.pose(.086f + i * .27f).prop * h, at, radius)
}

internal fun DrawScope.fireworks(t: Float, stage: Offset, h: Float, confetti: Boolean, midnight: Boolean = false) {
    val line = min(h * .0134f, 2.43.dp.toPx())
    repeat(3) { i ->
        val start = if (midnight) .567f + i * .061f else .086f + i * .27f
        val u = (t - start) / if (midnight) .31f else .371f
        if (u <= 0f || u >= 1f) return@repeat
        val target = newYearBurst(i, size, stage, h)
        val burst = if (midnight) target.copy(start = stage + Outfit.Midnight.pose(start).prop * h) else target
        val tint = fuse[i]
        if (u < .216f) {
            val f = u / .216f
            val head = burst.rocket(f)
            ribbon(f, .439f, line * 1.5f, tint, sample = burst::rocket)
            halo(head, line * 5.4f, tint)
            sparkle(head, line * 2.82f, tint)
            drawCircle(Color.White, line * .644f, head)
        } else {
            bloomBurst(burst, i, u.section(.216f, 1f), line, tint)
        }
    }
    if (confetti && t > .253f) streamers(t, h)
}

private fun DrawScope.bloomBurst(burst: Burst, index: Int, f: Float, line: Float, color: Color) {
    val radius = burst.radius
    val center = burst.end
    val flash = (1 - f.ease(0f, .496f))
    halo(center, radius * (.226f + .56f * f), color, flash)
    sparkle(center, line * 3.45f * flash, Color.White)
    if (f < .49f) {
        drawCircle(color, radius * .738f * f, center, alpha = .65f * flash, style = Stroke(line * .48f))
    }
    // 外圈是带重力的长尾，内圈错开少许时间，只在尾端闪光。
    val rays = if (index == 1) 32 else 26
    repeat(rays) { j ->
        val seed = particles[j + 8 * index]
        val short = j % 2 == 1
        val a = TURN * (j / rays.toFloat()) + .394f * index + seed.spin * .05f
        val direction = radial(a)
        val v = f.section(if (short) .061f else 0f, .742f + .257f * seed.depth)
        if (v <= 0f || v >= 1f) return@repeat
        val range = radius * (if (short) .56f else .888f) * (.87f + seed.x * .26f)
        val gravity = radius * (.246f + seed.depth * .484f)
        fun point(u: Float): Offset = center + direction * (range * u * (2 - u)) + Offset(0f, gravity * u * u)
        val dot = point(v)
        val tail = point((v - .137f * (1 - v)).coerceAtLeast(0f))
        val alpha = 1 - v.ease(.4f, 1f)
        val tint = if (j % 3 == 0) honey else color
        drawLine(tint, tail, dot, line * (1f - .723f * v), StrokeCap.Round, alpha = alpha)
        if (!short && j % 4 == 0) {
            sparkle(dot, line * 1.48f * v.pulse(.258f, .61f, 1f), tint)
        } else if (short) drawCircle(Color.White, line * .425f * alpha, dot)
    }
}

private fun DrawScope.streamers(t: Float, h: Float) {
    val scale = min(h * .038f, 7.67.dp.toPx())
    val compact = size.height < h * 1.87f
    repeat(if (compact) 27 else 57) { i ->
        val seed = particles[i]
        val f = t.section(.253f + .254f * seed.delay, .817f + .175f * seed.depth)
        if (f <= 0f || f >= 1f) return@repeat
        val x = seed.x * size.width + scale * (1.13f + 2.33f * seed.depth) * sin(seed.phase + f * 8f)
        val y = size.height * ((.36f * f + .64f * f * f) * 1.246f - .085f)
        val pos = Offset(x, y)
        val length = scale * (.52f + seed.depth * .752f)
        val width = length * (.079f + .338f * abs(cos(seed.phase + f * 12)))
        val tint = paper[i % paper.size]
        val alpha = f.window(0f, .067f, .663f, 1f)
        // 平头线段形成同样的旋转纸片。只给近景加反光，省去每片纸的画布保存和矩阵变换。
        val axis = radial((107f + seed.spin * (f * 430f + 138f)) * TURN / 360f)
        val edge = axis * (length * .5f)
        drawLine(tint, pos - edge, pos + edge, width, alpha = alpha)
        if (seed.depth > .46f) {
            drawLine(Color.White, pos - edge, pos - edge * .25f, width, alpha = alpha * .28f)
        }
    }
}
