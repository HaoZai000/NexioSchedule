package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 二十四节气的主图形。每个节气一枚，全部用 [drawBriefingDecor] 传进来的 [DecorPalette] 与 [DecorMotion]，
 * 这样节气与节日共用同一套晕染 / 光晕 / 动效口径。
 *
 * 画法与节日一致：哑光底色（[matteBrush]）、线稿细节、循环图元走 [loopEnvelope] 首尾归零。
 */
internal fun DrawScope.drawSolarTermMotif(
    decor: BriefingDecor,
    c: Offset,
    r: Float,
    p: DecorPalette,
    m: DecorMotion,
) {
    when (decor) {
        BriefingDecor.TERM_XIAOHAN -> {
            drawSnowCrystal(c + Offset(-r * 0.12f, -r * 0.05f), r * 0.66f, p.accent, spin = m.spin)
            drawSnowCrystal(c + Offset(r * 0.55f, r * 0.55f), r * 0.26f, p.overlay, branch = false, spin = -m.spin)
        }
        BriefingDecor.TERM_DAHAN -> {
            drawSnowCrystal(c, r * 0.9f, p.accent, dense = true, spin = m.spin)
            drawSnowCrystal(c + Offset(-r * 0.85f, r * 0.7f), r * 0.22f, p.overlay, branch = false, spin = m.spin)
            drawSnowCrystal(c + Offset(r * 0.85f, -r * 0.7f), r * 0.2f, p.overlay, branch = false, spin = -m.spin)
        }
        BriefingDecor.TERM_LICHUN -> {
            drawSprout(c + Offset(-r * 0.15f, r * 0.15f), r * 1.0f, p.accent, p.accent.mixWith(Color.Black, 0.2f), m.sway)
            // 枝头花苞：一根短枝 + 一枚含苞
            val twig = Path().apply {
                moveTo(c.x + r * 0.95f, c.y + r * 0.6f)
                cubicTo(c.x + r * 0.85f, c.y + r * 0.2f, c.x + r * 0.75f, c.y - r * 0.1f, c.x + r * 0.62f, c.y - r * 0.42f)
            }
            drawPath(
                twig,
                color = p.accent.mixWith(Color.Black, 0.25f),
                style = Stroke(width = r * 0.06f, cap = StrokeCap.Round),
            )
            drawLeaf(
                c = Offset(c.x + r * 0.62f, c.y - r * 0.4f),
                length = r * 0.34f,
                color = p.accent2,
                angle = -14f,
                widthRatio = 0.62f,
                vein = p.accent2.mixWith(Color.Black, 0.2f).copy(alpha = 0.5f),
                sideVeins = 0,
            )
        }
        BriefingDecor.TERM_YUSHUI -> {
            listOf(-0.5f to 0.1f, 0.1f to -0.25f, 0.6f to 0.35f).forEachIndexed { i, (dx, dy) ->
                val local = (m.progress + i * 0.37f) % 1f
                val alpha = loopEnvelope(local, fadeIn = 0.2f, fadeOut = 0.35f)
                if (alpha > 0.01f) {
                    drawDrop(
                        c + Offset(dx * r, dy * r - r * 0.5f + local * r * 0.9f),
                        r * (0.24f + 0.06f * i),
                        p.accent.copy(alpha = alpha),
                    )
                }
            }
        }
        BriefingDecor.TERM_JINGZHE -> {
            drawCloud(c + Offset(0f, -r * 0.3f), r * 0.78f, p.accent2)
            drawBolt(c + Offset(r * 0.05f, r * 0.42f), r * 0.68f, p.accent.copy(alpha = 0.5f + 0.5f * m.breath))
            // 云脚两滴雨，避开闪电
            listOf(-0.62f, 0.66f).forEachIndexed { i, dx ->
                val local = (m.progress2 + i * 0.5f) % 1f
                val alpha = loopEnvelope(local, fadeIn = 0.2f, fadeOut = 0.4f)
                if (alpha > 0.01f) {
                    val start = Offset(c.x + dx * r, c.y + r * (0.05f + local * 0.5f))
                    drawLine(
                        color = p.overlay.copy(alpha = alpha * 0.8f),
                        start = start,
                        end = Offset(start.x - r * 0.05f, start.y + r * 0.22f),
                        strokeWidth = r * 0.045f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        BriefingDecor.TERM_CHUNFEN -> drawKite(c, r, p.accent, p.accent2, m.sway)
        BriefingDecor.TERM_GUYU -> {
            drawRain(c, r, p.overlay, m.progress2, count = 5)
            val vein = p.accent.mixWith(Color.Black, 0.2f).copy(alpha = 0.55f)
            drawLeaf(c + Offset(-r * 0.05f, r * 0.6f), r * 0.92f, p.accent, -30f, 0.42f, vein)
            drawLeaf(c + Offset(-r * 0.05f, r * 0.6f), r * 0.82f, p.accent.mixWith(Color.White, 0.18f), 32f, 0.42f, vein)
        }
        BriefingDecor.TERM_LIXIA -> drawLotus(c, r, p.accent, p.accent2, m.sway)
        BriefingDecor.TERM_XIAOMAN -> drawGrainEar(c, r, p.accent, p.accent2, null, m.sway)
        BriefingDecor.TERM_MANGZHONG -> drawGrainEar(
            c = c,
            r = r,
            grain = p.accent,
            stalk = p.accent2,
            awn = p.accent.mixWith(Color.White, 0.35f),
            sway = m.sway,
        )
        BriefingDecor.TERM_XIAZHI -> drawSun(c, r * 0.95f, p.accent, p.accent2, rays = 12, rayLen = 0.34f, spin = m.spin)
        BriefingDecor.TERM_XIAOSHU -> drawWatermelon(
            c + Offset(0f, -r * 0.15f),
            r * 0.95f,
            p.accent,
            p.accent2,
            Color(0xFF3B2A20),
        )
        BriefingDecor.TERM_DASHU -> {
            drawSun(c + Offset(0f, -r * 0.2f), r * 0.7f, p.accent, p.accent2, rays = 8, rayLen = 0.3f, spin = m.spin)
            drawHeatWaves(c + Offset(0f, r * 0.45f), r, p.accent2, m.sway)
        }
        BriefingDecor.TERM_LIQIU -> drawFallingLeaf(c, r, p.accent, p.accent2, m.progress)
        BriefingDecor.TERM_CHUSHU -> drawFan(c, r, p.accent, p.accent2, m.sway)
        BriefingDecor.TERM_BAILU -> drawDew(c, r, p.accent, p.overlay, m.breath)
        BriefingDecor.TERM_QIUFEN -> drawEquinox(c, r, p.accent, p.accent2, m.breath)
        BriefingDecor.TERM_HANLU -> drawGeese(c, r, p.accent, m)
        BriefingDecor.TERM_SHUANGJIANG -> drawFrostLeaf(c, r, p.accent, p.overlay, m.breath)
        BriefingDecor.TERM_LIDONG -> {
            drawIcicles(c, r, p.accent, top = 0f)
            drawSnowCrystal(c + Offset(r * 0.2f, r * 0.5f), r * 0.3f, p.overlay, branch = false, spin = m.spin)
        }
        BriefingDecor.TERM_XIAOXUE -> {
            listOf(-0.7f to 0f, 0.1f to -0.3f, 0.75f to 0.35f).forEachIndexed { i, (dx, dy) ->
                val local = (m.progress + i * 0.33f) % 1f
                val alpha = loopEnvelope(local, fadeIn = 0.2f, fadeOut = 0.35f)
                if (alpha > 0.01f) {
                    drawSnowCrystal(
                        c + Offset(dx * r, dy * r - r * 0.5f + local * r * 0.9f),
                        r * (0.2f + 0.05f * i),
                        p.accent.copy(alpha = alpha),
                        branch = false,
                        spin = m.spin + i * 30f,
                    )
                }
            }
        }
        BriefingDecor.TERM_DAXUE -> {
            drawSnowCrystal(c + Offset(-r * 0.1f, -r * 0.1f), r * 0.8f, p.accent, dense = true, spin = m.spin)
            drawSnowCrystal(c + Offset(r * 0.75f, r * 0.6f), r * 0.28f, p.overlay, branch = false, spin = -m.spin)
            drawSnowCrystal(c + Offset(-r * 0.8f, r * 0.65f), r * 0.22f, p.overlay, branch = false, spin = m.spin)
        }
        BriefingDecor.TERM_DONGZHI -> {
            drawBowl(c, r, p.accent, p.accent2, m.progress)
            listOf(-0.42f, 0f, 0.42f).forEachIndexed { i, dx ->
                val lift = if (i == 1) r * 0.06f else 0f
                drawMatteCircle(Offset(c.x + dx * r, c.y - r * 0.04f - lift), r * 0.2f, Color.White, shade = 0.1f, lift = 0f)
            }
        }
        else -> Unit
    }
}

/** 麦 / 稻穗：[awn] 非空时每颗谷粒带一根长芒（芒种），否则是饱满的麦穗（小满）。 */
private fun DrawScope.drawGrainEar(
    c: Offset,
    r: Float,
    grain: Color,
    stalk: Color,
    awn: Color?,
    sway: Float,
) {
    val crease = grain.mixWith(Color.Black, 0.2f).copy(alpha = 0.45f)
    rotate(degrees = sway * 4f, pivot = Offset(c.x, c.y + r * 0.95f)) {
        drawLine(
            color = stalk,
            start = Offset(c.x, c.y + r * 0.95f),
            end = Offset(c.x, c.y - r * 0.25f),
            strokeWidth = r * 0.07f,
            cap = StrokeCap.Round,
        )
        // 茎叶：两片细长叶
        drawLeaf(Offset(c.x, c.y + r * 0.82f), r * 0.6f, stalk, -58f, 0.22f)
        drawLeaf(Offset(c.x, c.y + r * 0.74f), r * 0.55f, stalk.mixWith(Color.White, 0.15f), 52f, 0.22f)
        for (i in 0 until 4) {
            val y = c.y + r * 0.5f - i * r * 0.3f
            for (side in listOf(-1f, 1f)) {
                val gc = Offset(c.x + side * r * 0.16f, y)
                drawLeaf(gc, r * 0.44f, grain, side * 34f, 0.5f, crease, sideVeins = 0)
                awn?.let {
                    val rad = side * 34f * PI.toFloat() / 180f
                    val dir = Offset(sin(rad), -cos(rad))
                    val tip = gc + dir * r * 0.44f
                    drawLine(
                        color = it,
                        start = tip,
                        end = tip + dir * r * 0.4f,
                        strokeWidth = r * 0.03f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        val top = Offset(c.x, c.y - r * 0.52f)
        drawLeaf(top, r * 0.42f, grain, 0f, 0.5f, crease, sideVeins = 0)
        awn?.let {
            drawLine(
                color = it,
                start = Offset(top.x, top.y - r * 0.42f),
                end = Offset(top.x, top.y - r * 0.82f),
                strokeWidth = r * 0.03f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** 立夏：荷叶（叶心放射叶脉）+ 五瓣荷花。 */
private fun DrawScope.drawLotus(c: Offset, r: Float, petal: Color, pad: Color, sway: Float) {
    val padTopLeft = Offset(c.x - r * 0.95f, c.y + r * 0.28f)
    val padSize = Size(r * 1.9f, r * 0.52f)
    drawMatteOval(padTopLeft, padSize, pad, shade = 0.12f, lift = 0.05f)
    val padShade = pad.mixWith(Color.Black, 0.22f).copy(alpha = 0.4f)
    val padCenter = Offset(c.x, c.y + r * 0.54f)
    listOf(-155f, -120f, -60f, -25f).forEach { deg ->
        val a = deg * PI.toFloat() / 180f
        drawLine(
            color = padShade,
            start = padCenter,
            end = Offset(padCenter.x + cos(a) * r * 0.86f, padCenter.y + sin(a) * r * 0.22f),
            strokeWidth = r * 0.028f,
            cap = StrokeCap.Round,
        )
    }
    rotate(degrees = sway * 3f, pivot = Offset(c.x, c.y + r * 0.5f)) {
        val base = Offset(c.x, c.y + r * 0.5f)
        val vein = petal.mixWith(Color.Black, 0.18f).copy(alpha = 0.4f)
        drawLeaf(base, r * 1.0f, petal.mixWith(Color.White, 0.26f), -34f, 0.44f, vein)
        drawLeaf(base, r * 1.0f, petal.mixWith(Color.White, 0.26f), 34f, 0.44f, vein)
        drawLeaf(base, r * 0.86f, petal.mixWith(Color.White, 0.12f), -17f, 0.42f, vein)
        drawLeaf(base, r * 0.86f, petal.mixWith(Color.White, 0.12f), 17f, 0.42f, vein)
        drawLeaf(base, r * 1.12f, petal, 0f, 0.4f, vein)
    }
}

/** 春分：风筝。骨架十字 + 尾带上的蝴蝶结，随风轻晃。 */
private fun DrawScope.drawKite(c: Offset, r: Float, body: Color, tail: Color, drift: Float) {
    val k = c + Offset(drift * r * 0.08f, -drift * r * 0.05f)
    val top = Offset(k.x, k.y - r * 0.95f)
    val right = Offset(k.x + r * 0.58f, k.y - r * 0.2f)
    val bottom = Offset(k.x, k.y + r * 0.5f)
    val left = Offset(k.x - r * 0.58f, k.y - r * 0.2f)
    val path = Path().apply {
        moveTo(top.x, top.y)
        lineTo(right.x, right.y)
        lineTo(bottom.x, bottom.y)
        lineTo(left.x, left.y)
        close()
    }
    drawPath(path, color = body, style = Stroke(width = r * 0.12f, join = StrokeJoin.Round))
    drawPath(
        path,
        brush = matteBrush(body, Offset(k.x - r * 0.6f, k.y - r * 0.95f), Size(r * 1.2f, r * 1.45f), shade = 0.1f, lift = 0.06f),
    )
    val spar = body.mixWith(Color.Black, 0.22f).copy(alpha = 0.55f)
    drawLine(color = spar, start = top, end = bottom, strokeWidth = r * 0.035f, cap = StrokeCap.Round)
    drawLine(color = spar, start = left, end = right, strokeWidth = r * 0.035f, cap = StrokeCap.Round)
    // 尾带收在卡片内：末端最多到 k.y + r
    val tailPath = Path().apply {
        moveTo(bottom.x, bottom.y)
        cubicTo(
            k.x + r * 0.3f, k.y + r * 0.68f,
            k.x - r * 0.3f - drift * r * 0.1f, k.y + r * 0.84f,
            k.x + drift * r * 0.2f, k.y + r * 1.0f,
        )
    }
    drawPath(tailPath, color = tail, style = Stroke(width = r * 0.05f, cap = StrokeCap.Round))
    val bow = Offset(k.x + drift * r * 0.06f, k.y + r * 0.74f)
    drawLeaf(bow, r * 0.17f, tail, -68f, 0.72f)
    drawLeaf(bow, r * 0.17f, tail, 68f, 0.72f)
}

/** 小暑：西瓜切片。绿皮、浅瓤、红肉，籽用小水滴形。 */
private fun DrawScope.drawWatermelon(c: Offset, r: Float, flesh: Color, rind: Color, seed: Color) {
    drawArc(
        color = rind,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(c.x - r, c.y - r),
        size = Size(r * 2f, r * 2f),
    )
    drawArc(
        color = rind.mixWith(Color.White, 0.55f),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(c.x - r * 0.93f, c.y - r * 0.93f),
        size = Size(r * 1.86f, r * 1.86f),
    )
    drawArc(
        color = flesh,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(c.x - r * 0.85f, c.y - r * 0.85f),
        size = Size(r * 1.7f, r * 1.7f),
    )
    listOf(-0.45f to 0.3f, 0f to 0.42f, 0.45f to 0.3f, -0.22f to 0.62f, 0.22f to 0.62f).forEach { (dx, dy) ->
        drawLeaf(Offset(c.x + dx * r, c.y + dy * r), r * 0.16f, seed, 0f, 0.6f)
    }
}

/** 大暑：三道热浪，越往下越淡。 */
private fun DrawScope.drawHeatWaves(c: Offset, r: Float, color: Color, drift: Float) {
    for (i in 0..2) {
        val y = c.y + i * r * 0.22f + drift * r * 0.03f
        val half = r * (0.72f - i * 0.1f)
        val path = Path().apply {
            moveTo(c.x - half, y)
            cubicTo(c.x - half * 0.5f, y - r * 0.16f, c.x - half * 0.1f, y + r * 0.16f, c.x + half * 0.4f, y)
            cubicTo(c.x + half * 0.7f, y - r * 0.12f, c.x + half * 0.85f, y - r * 0.04f, c.x + half, y)
        }
        drawPath(
            path,
            color = color.copy(alpha = 0.7f - i * 0.18f),
            style = Stroke(width = r * 0.06f, cap = StrokeCap.Round),
        )
    }
}

/**
 * 立秋：两片落叶错开半圈，一片淡出时另一片正好淡入，任何时刻卡尾都有叶子。
 * 每片起步淡入、收尾淡出，循环处不跳。
 */
private fun DrawScope.drawFallingLeaf(c: Offset, r: Float, color: Color, vein: Color, phase: Float) {
    listOf(
        Triple(0f, 1f, -0.12f),
        Triple(0.5f, 0.64f, 0.36f),
    ).forEach { (offset, scale, xBias) ->
        val local = (phase + offset) % 1f
        val alpha = loopEnvelope(local, fadeIn = 0.18f, fadeOut = 0.28f)
        if (alpha <= 0.01f) return@forEach
        val x = c.x + xBias * r + sin(local * 2f * PI.toFloat()) * r * 0.16f
        val y = c.y - r * 0.5f + local * r * 0.9f
        drawLeaf(
            c = Offset(x, y + r * 0.35f * scale),
            length = r * 0.7f * scale,
            color = color.copy(alpha = alpha),
            angle = 20f + local * 360f + (1f - scale) * 60f,
            widthRatio = 0.5f,
            vein = vein.copy(alpha = alpha * 0.6f),
            sideVeins = 2,
        )
    }
}

/** 处暑：折扇。扇面是环形扇区（外弧 + 内弧），扇骨从扇钉撑出去。 */
private fun DrawScope.drawFan(c: Offset, r: Float, paper: Color, rib: Color, open: Float) {
    val pivot = Offset(c.x, c.y + r * 0.78f)
    val sweep = 108f + open * 22f
    val start = -90f - sweep / 2f
    val outer = r
    val inner = r * 0.42f
    val path = Path().apply {
        arcTo(Rect(pivot.x - outer, pivot.y - outer, pivot.x + outer, pivot.y + outer), start, sweep, true)
        arcTo(Rect(pivot.x - inner, pivot.y - inner, pivot.x + inner, pivot.y + inner), start + sweep, -sweep, false)
        close()
    }
    drawPath(
        path,
        brush = matteBrush(paper, Offset(c.x - r, c.y - r * 0.9f), Size(r * 2f, r * 1.7f), shade = 0.1f, lift = 0.06f),
    )
    for (i in 0..4) {
        val angle = (start + sweep * i / 4f) * PI.toFloat() / 180f
        drawLine(
            color = rib.copy(alpha = 0.55f),
            start = Offset(pivot.x + cos(angle) * inner * 0.6f, pivot.y + sin(angle) * inner * 0.6f),
            end = Offset(pivot.x + cos(angle) * outer * 0.97f, pivot.y + sin(angle) * outer * 0.97f),
            strokeWidth = r * 0.032f,
            cap = StrokeCap.Round,
        )
    }
    drawArc(
        color = rib.copy(alpha = 0.5f),
        startAngle = start,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(pivot.x - outer, pivot.y - outer),
        size = Size(outer * 2f, outer * 2f),
        style = Stroke(width = r * 0.035f, cap = StrokeCap.Round),
    )
    drawCircle(color = rib, radius = r * 0.07f, center = pivot)
    drawLine(
        color = rib.copy(alpha = 0.7f),
        start = pivot,
        end = Offset(pivot.x - r * 0.12f, pivot.y + r * 0.16f),
        strokeWidth = r * 0.045f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = rib.copy(alpha = 0.7f),
        start = pivot,
        end = Offset(pivot.x + r * 0.12f, pivot.y + r * 0.16f),
        strokeWidth = r * 0.045f,
        cap = StrokeCap.Round,
    )
}

/** 白露：草叶上的露珠。露珠只做底下一道弧影交代「坐」在叶面上，不打反光点。 */
private fun DrawScope.drawDew(c: Offset, r: Float, blade: Color, dew: Color, glint: Float) {
    rotate(degrees = -18f, pivot = c) {
        drawLeaf(
            c = Offset(c.x - r * 0.95f, c.y + r * 0.12f),
            length = r * 1.95f,
            color = blade,
            angle = 90f,
            widthRatio = 0.26f,
            vein = blade.mixWith(Color.Black, 0.2f).copy(alpha = 0.5f),
            sideVeins = 0,
        )
        listOf(-0.45f, 0.1f, 0.55f).forEachIndexed { i, dx ->
            val rr = r * (0.15f + 0.05f * i)
            val center = Offset(c.x + dx * r, c.y - rr * 0.35f)
            drawArc(
                color = blade.mixWith(Color.Black, 0.25f).copy(alpha = 0.35f),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(center.x - rr * 1.1f, center.y - rr * 0.9f),
                size = Size(rr * 2.2f, rr * 2.2f),
                style = Stroke(width = rr * 0.18f, cap = StrokeCap.Round),
            )
            drawMatteCircle(center, rr, dew.copy(alpha = 0.92f), shade = 0.08f, lift = 0.06f + 0.06f * glint)
        }
    }
}

/** 秋分：左半日、右半月，昼夜平分；夜里两颗星交替明灭。 */
private fun DrawScope.drawEquinox(c: Offset, r: Float, sun: Color, night: Color, twinkle: Float) {
    val rr = r * 0.72f
    val topLeft = Offset(c.x - rr, c.y - rr)
    val size = Size(rr * 2f, rr * 2f)
    drawArc(
        brush = matteBrush(sun, topLeft, size, shade = 0.1f, lift = 0.06f),
        startAngle = 90f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = topLeft,
        size = size,
    )
    drawArc(
        brush = matteBrush(night, topLeft, size, shade = 0.12f, lift = 0.05f),
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = topLeft,
        size = size,
    )
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = Offset(c.x, c.y - rr),
        end = Offset(c.x, c.y + rr),
        strokeWidth = r * 0.03f,
        cap = StrokeCap.Round,
    )
    for (i in 0 until 5) {
        val angle = (180f - 40f + i * 20f) * PI.toFloat() / 180f
        drawLine(
            color = sun,
            start = Offset(c.x + cos(angle) * rr * 1.12f, c.y + sin(angle) * rr * 1.12f),
            end = Offset(c.x + cos(angle) * rr * 1.34f, c.y + sin(angle) * rr * 1.34f),
            strokeWidth = r * 0.07f,
            cap = StrokeCap.Round,
        )
    }
    drawSparkle(c + Offset(rr * 0.42f, -rr * 0.3f), r * 0.13f * (0.85f + 0.3f * twinkle), Color.White.copy(alpha = 0.9f))
    drawSparkle(
        c + Offset(rr * 0.25f, rr * 0.32f),
        r * 0.09f * (0.85f + 0.3f * (1f - twinkle)),
        Color.White.copy(alpha = 0.75f),
    )
}

/** 寒露：雁阵，一行「人」字形往南；每只翅膀按整周期扇动，循环处不跳。 */
private fun DrawScope.drawGeese(c: Offset, r: Float, color: Color, m: DecorMotion) {
    val base = c + Offset(-r * 0.12f + m.sway * r * 0.1f, -m.sway * r * 0.05f)
    listOf(0f to 0f, -0.36f to 0.3f, 0.36f to 0.3f, -0.72f to 0.6f, 0.72f to 0.6f).forEachIndexed { i, (dx, dy) ->
        val g = base + Offset(dx * r, dy * r - r * 0.35f)
        val w = r * 0.2f
        val flap = sin(m.progress * 6f * PI.toFloat() + i * 1.1f)
        val tipY = g.y - w * (0.5f + 0.22f * flap)
        val path = Path().apply {
            moveTo(g.x - w, tipY)
            cubicTo(g.x - w * 0.6f, g.y - w * 0.9f, g.x - w * 0.2f, g.y - w * 0.6f, g.x, g.y)
            cubicTo(g.x + w * 0.2f, g.y - w * 0.6f, g.x + w * 0.6f, g.y - w * 0.9f, g.x + w, tipY)
        }
        drawPath(path, color = color, style = Stroke(width = r * 0.055f, cap = StrokeCap.Round))
        drawCircle(color = color, radius = r * 0.045f, center = Offset(g.x, g.y))
    }
}

/** 霜降：霜叶 + 四角霜星。 */
private fun DrawScope.drawFrostLeaf(c: Offset, r: Float, leaf: Color, frost: Color, glint: Float) {
    drawLeaf(
        c = c + Offset(0f, r * 0.5f),
        length = r * 1.3f,
        color = leaf,
        angle = 18f,
        widthRatio = 0.52f,
        vein = leaf.mixWith(Color.Black, 0.22f).copy(alpha = 0.55f),
        sideVeins = 3,
    )
    listOf(-0.7f to -0.5f, 0.55f to -0.7f, 0.8f to 0.1f, -0.45f to 0.35f).forEachIndexed { i, (dx, dy) ->
        val size = r * (0.13f + 0.04f * (i % 2)) * (0.8f + 0.4f * glint)
        drawSparkle(c + Offset(dx * r, dy * r), size, frost.copy(alpha = 0.55f + 0.4f * glint))
    }
}

/** 立冬：屋檐垂下的冰凌，从卡片上缘往下长；每根右下压一道暗面交代棱面。 */
private fun DrawScope.drawIcicles(c: Offset, r: Float, color: Color, top: Float) {
    listOf(-1.1f to 0.45f, -0.75f to 0.85f, -0.35f to 0.6f, 0.05f to 0.95f, 0.4f to 0.5f).forEach { (dx, length) ->
        val x = c.x + dx * r
        val half = r * 0.13f
        val path = Path().apply {
            moveTo(x - half, top)
            lineTo(x + half, top)
            lineTo(x, top + r * length)
            close()
        }
        drawPath(path, color = color)
        drawLine(
            color = color.mixWith(Color.Black, 0.2f).copy(alpha = 0.4f),
            start = Offset(x + half * 0.35f, top + r * 0.04f),
            end = Offset(x, top + r * length * 0.92f),
            strokeWidth = r * 0.028f,
            cap = StrokeCap.Round,
        )
    }
}
