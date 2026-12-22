package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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
 * 纪念日 / 民俗图形：与节日、节气同一套约定——哑光渐变、细节靠线稿、粒子靠 [loopEnvelope] 收尾。
 * 每枚都在 [c] 为心、[r] 为半径的范围内作画，图形半径由 [BriefingDecorReserve] 锁住，不会压到文案。
 */
internal fun DrawScope.drawObservanceMotif(
    decor: BriefingDecor,
    c: Offset,
    r: Float,
    p: DecorPalette,
    m: DecorMotion,
) {
    when (decor) {
        BriefingDecor.LABOR_DAY -> drawLaborDay(c, r, p, m)
        BriefingDecor.TREE_PLANTING_DAY -> drawTreePlanting(c, r, p, m)
        BriefingDecor.YOUTH_DAY -> drawYouthDay(c, r, p, m)
        BriefingDecor.CHILDRENS_DAY -> drawChildrensDay(c, r, p, m)
        BriefingDecor.TEACHERS_DAY -> drawTeachersDay(c, r, p, m)
        BriefingDecor.CHRISTMAS -> drawChristmas(c, r, p, m)
        BriefingDecor.VALENTINES_DAY -> drawValentines(c, r, p, m)
        BriefingDecor.APRIL_FOOLS_DAY -> drawAprilFools(c, r, p, m)
        BriefingDecor.MOTHERS_DAY -> drawMothersDay(c, r, p, m)
        BriefingDecor.FATHERS_DAY -> drawFathersDay(c, r, p, m)
        BriefingDecor.QIXI -> drawQixi(c, r, p, m)
        BriefingDecor.XIAONIAN -> drawXiaonian(c, r, p, m)
        BriefingDecor.LONGTAITOU -> drawLongtaitou(c, r, p, m)
        BriefingDecor.DOUBLE_ELEVEN -> drawDoubleEleven(c, r, p, m)
        BriefingDecor.HALLOWEEN -> drawHalloween(c, r, p, m)
        BriefingDecor.WOMENS_DAY -> drawWomensDay(c, r, p, m)
        BriefingDecor.NURSES_DAY -> drawNursesDay(c, r, p, m)
        BriefingDecor.CPC_FOUNDING_DAY -> drawCpcFounding(c, r, p, m)
        BriefingDecor.ARMY_DAY -> drawArmyDay(c, r, p, m)
        BriefingDecor.JOURNALISTS_DAY -> drawJournalists(c, r, p, m)
        BriefingDecor.FIRE_SAFETY_DAY -> drawFireSafety(c, r, p, m)
        BriefingDecor.MARTYRS_DAY -> drawMartyrs(c, r, p, m)
        BriefingDecor.NATIONAL_MEMORIAL_DAY -> drawMemorialCandle(c, r, p, m)
        BriefingDecor.WORLD_BOOK_DAY -> drawBookStack(c, r, p, m)
        BriefingDecor.MUSEUM_DAY -> drawMuseum(c, r, p, m)
        BriefingDecor.ZHONGYUAN -> drawWaterLantern(c, r, p, m)
        BriefingDecor.HANYI -> drawRobe(c, r, p, m)
        BriefingDecor.XIAYUAN -> drawSkyLantern(c, r, p, m)
        BriefingDecor.SHANGSI -> drawWillow(c, r, p, m)
        BriefingDecor.HANSHI -> drawQingtuan(c, r, p, m)
        BriefingDecor.THANKSGIVING -> drawPumpkin(c, r, p, m)
        else -> Unit
    }
}

// ───────────────────────── 第一批 ─────────────────────────

/** 劳动节：齿轮 + 橄榄枝。齿轮 8 齿对称，一圈只转 1/8 圈就回到原样，慢得几乎看不出在动。 */
private fun DrawScope.drawLaborDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val center = c + Offset(0f, -r * 0.14f)
    val gear = p.accent
    // 齿用一条路径画：坐标自己转，渐变方向不跟着转，否则转 45° 后明暗跟着跳
    val teeth = Path().apply {
        for (i in 0 until 8) {
            val a = (i * 45f + m.spin / 8f) * PI.toFloat() / 180f
            val ax = cos(a)
            val ay = sin(a)
            listOf(
                0.46f to -0.13f,
                0.73f to -0.1f,
                0.73f to 0.1f,
                0.46f to 0.13f,
            ).forEachIndexed { k, (radial, tangent) ->
                val x = center.x + (ax * radial - ay * tangent) * r
                val y = center.y + (ay * radial + ax * tangent) * r
                if (k == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }
    drawPath(teeth, brush = matteBrush(gear, Offset(center.x - r * 0.75f, center.y - r * 0.75f), Size(r * 1.5f, r * 1.5f), shade = 0.14f))
    drawMatteCircle(center, r * 0.58f, gear, shade = 0.14f)
    drawCircle(
        color = gear.mixWith(Color.Black, 0.25f).copy(alpha = 0.38f),
        radius = r * 0.36f,
        center = center,
        style = Stroke(width = r * 0.04f),
    )
    drawCircle(
        color = gear.mixWith(Color.Black, 0.3f).copy(alpha = 0.5f),
        radius = r * 0.15f,
        center = center,
        style = Stroke(width = r * 0.05f),
    )
    val leaf = p.accent2
    val vein = leaf.mixWith(Color.Black, 0.25f).copy(alpha = 0.4f)
    drawLeaf(c + Offset(-r * 0.08f, r * 0.95f), r * 0.6f, leaf, -56f, 0.34f, vein, sideVeins = 0)
    drawLeaf(c + Offset(r * 0.08f, r * 0.95f), r * 0.6f, leaf.mixWith(Color.White, 0.14f), 56f, 0.34f, vein, sideVeins = 0)
    drawLeaf(c + Offset(-r * 0.42f, r * 0.98f), r * 0.4f, leaf.mixWith(Color.White, 0.1f), -80f, 0.34f, vein, sideVeins = 0)
    drawLeaf(c + Offset(r * 0.42f, r * 0.98f), r * 0.4f, leaf, 80f, 0.34f, vein, sideVeins = 0)
}

/** 植树节：土堆 + 小树 + 一片落叶。 */
private fun DrawScope.drawTreePlanting(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    drawMatteOval(Offset(c.x - r * 0.78f, c.y + r * 0.6f), Size(r * 1.56f, r * 0.34f), p.accent2, shade = 0.16f)
    val trunk = p.accent2.mixWith(Color.Black, 0.28f)
    drawLine(trunk, Offset(c.x, c.y + r * 0.72f), Offset(c.x, c.y - r * 0.12f), strokeWidth = r * 0.1f, cap = StrokeCap.Round)
    drawMatteCircle(Offset(c.x - r * 0.38f, c.y - r * 0.16f), r * 0.34f, p.accent.mixWith(Color.Black, 0.1f))
    drawMatteCircle(Offset(c.x + r * 0.38f, c.y - r * 0.14f), r * 0.32f, p.accent.mixWith(Color.White, 0.12f))
    drawMatteCircle(Offset(c.x, c.y - r * 0.5f), r * 0.44f, p.accent)
    val line = p.accent.mixWith(Color.Black, 0.3f).copy(alpha = 0.32f)
    drawLine(line, Offset(c.x - r * 0.16f, c.y - r * 0.52f), Offset(c.x - r * 0.04f, c.y - r * 0.34f), strokeWidth = r * 0.035f, cap = StrokeCap.Round)
    drawLine(line, Offset(c.x + r * 0.18f, c.y - r * 0.46f), Offset(c.x + r * 0.1f, c.y - r * 0.3f), strokeWidth = r * 0.035f, cap = StrokeCap.Round)
    val local = m.progress
    val alpha = loopEnvelope(local)
    if (alpha > 0.01f) {
        drawLeaf(
            c = Offset(c.x + r * 0.88f - local * r * 0.26f, c.y - r * 0.78f + local * r * 0.86f),
            length = r * 0.24f,
            color = p.accent.mixWith(Color.White, 0.2f).copy(alpha = alpha),
            angle = 25f + local * 220f,
            widthRatio = 0.5f,
        )
    }
}

/** 青年节：火炬 + 星。火苗用两倍频摆动，读成火舌而不是整体晃动。 */
private fun DrawScope.drawYouthDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val handle = p.accent2
    val bar = Offset(c.x - r * 0.13f, c.y + r * 0.1f)
    drawRoundRect(
        brush = matteBrush(handle, bar, Size(r * 0.26f, r * 0.85f)),
        topLeft = bar,
        size = Size(r * 0.26f, r * 0.85f),
        cornerRadius = CornerRadius(r * 0.07f),
    )
    drawRoundRect(
        color = handle.mixWith(Color.Black, 0.16f),
        topLeft = Offset(c.x - r * 0.32f, c.y - r * 0.04f),
        size = Size(r * 0.64f, r * 0.17f),
        cornerRadius = CornerRadius(r * 0.06f),
    )
    drawFlame(Offset(c.x, c.y - r * 0.06f), r * 0.58f * (1f + 0.05f * m.sway2), p.accent)
    drawStar(c + Offset(r * 0.62f, -r * 0.56f), r * 0.17f * (1f + 0.12f * m.breath), p.accent2)
}

/** 儿童节：风车。整圈自转，首尾无缝。 */
private fun DrawScope.drawChildrensDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val pivot = c + Offset(0f, -r * 0.16f)
    drawLine(
        p.accent.mixWith(Color.Black, 0.22f),
        pivot,
        Offset(pivot.x, c.y + r * 0.95f),
        strokeWidth = r * 0.06f,
        cap = StrokeCap.Round,
    )
    rotate(degrees = m.spin, pivot = pivot) {
        for (i in 0 until 4) {
            rotate(degrees = i * 90f, pivot = pivot) {
                val blade = Path().apply {
                    moveTo(pivot.x, pivot.y)
                    lineTo(pivot.x + r * 0.66f, pivot.y - r * 0.66f)
                    cubicTo(pivot.x + r * 0.26f, pivot.y - r * 0.6f, pivot.x + r * 0.08f, pivot.y - r * 0.28f, pivot.x, pivot.y)
                    close()
                }
                drawPath(blade, color = if (i % 2 == 0) p.accent else p.accent2)
            }
        }
    }
    drawCircle(color = p.accent.mixWith(Color.Black, 0.32f), radius = r * 0.07f, center = pivot)
}

/** 教师节：摊开的书 + 铅笔。 */
private fun DrawScope.drawTeachersDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val book = c + Offset(-r * 0.1f, r * 0.22f)
    val halfW = r * 0.7f
    val top = r * 0.42f
    val left = Path().apply {
        moveTo(book.x, book.y + top)
        lineTo(book.x - halfW, book.y + top * 0.62f)
        lineTo(book.x - halfW, book.y - top * 0.5f)
        lineTo(book.x, book.y - top * 0.12f)
        close()
    }
    val right = Path().apply {
        moveTo(book.x, book.y + top)
        lineTo(book.x + halfW, book.y + top * 0.62f)
        lineTo(book.x + halfW, book.y - top * 0.5f)
        lineTo(book.x, book.y - top * 0.12f)
        close()
    }
    drawPath(left, brush = matteBrush(p.accent, Offset(book.x - halfW, book.y - top), Size(halfW, top * 1.5f)))
    drawPath(
        right,
        brush = matteBrush(p.accent.mixWith(Color.White, 0.12f), Offset(book.x, book.y - top), Size(halfW, top * 1.5f)),
    )
    val spine = p.accent.mixWith(Color.Black, 0.3f).copy(alpha = 0.45f)
    drawLine(spine, Offset(book.x, book.y - top * 0.12f), Offset(book.x, book.y + top), strokeWidth = r * 0.035f)
    val line = p.accent.mixWith(Color.Black, 0.3f).copy(alpha = 0.3f)
    for (i in 1..3) {
        val y = book.y - top * 0.22f + i * top * 0.28f
        drawLine(line, Offset(book.x - halfW * 0.82f, y - top * 0.1f), Offset(book.x - halfW * 0.16f, y + top * 0.08f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
        drawLine(line, Offset(book.x + halfW * 0.16f, y + top * 0.08f), Offset(book.x + halfW * 0.82f, y - top * 0.1f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    }
    // 铅笔：斜搁在书页上方，随呼吸轻抬
    val pencil = c + Offset(r * 0.5f, -r * 0.6f)
    rotate(degrees = 34f + m.sway * 2f, pivot = pencil) {
        val body = Offset(pencil.x - r * 0.09f, pencil.y - r * 0.45f)
        drawRoundRect(
            brush = matteBrush(p.accent2, body, Size(r * 0.18f, r * 0.7f)),
            topLeft = body,
            size = Size(r * 0.18f, r * 0.7f),
            cornerRadius = CornerRadius(r * 0.04f),
        )
        val tip = Path().apply {
            moveTo(pencil.x - r * 0.09f, pencil.y + r * 0.25f)
            lineTo(pencil.x + r * 0.09f, pencil.y + r * 0.25f)
            lineTo(pencil.x, pencil.y + r * 0.48f)
            close()
        }
        drawPath(tip, color = p.accent2.mixWith(Color.Black, 0.28f))
    }
}

/** 圣诞节：三层树冠 + 顶星 + 彩球。彩球错开相位明灭。 */
private fun DrawScope.drawChristmas(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val tree = p.accent
    drawRoundRect(
        color = p.accent2.mixWith(Color.Black, 0.35f),
        topLeft = Offset(c.x - r * 0.1f, c.y + r * 0.55f),
        size = Size(r * 0.2f, r * 0.36f),
        cornerRadius = CornerRadius(r * 0.04f),
    )
    val tiers = listOf(
        Triple(0.78f, 0.58f, 0.5f),
        Triple(0.6f, 0.2f, 0.46f),
        Triple(0.42f, -0.18f, 0.42f),
    )
    tiers.forEachIndexed { i, (halfW, baseY, h) ->
        val path = Path().apply {
            moveTo(c.x, c.y + (baseY - h) * r)
            lineTo(c.x + halfW * r, c.y + baseY * r)
            lineTo(c.x - halfW * r, c.y + baseY * r)
            close()
        }
        val tone = tree.mixWith(if (i % 2 == 0) Color.Black else Color.White, 0.07f)
        drawPath(
            path,
            brush = matteBrush(tone, Offset(c.x - halfW * r, c.y + (baseY - h) * r), Size(halfW * 2f * r, h * r)),
        )
    }
    drawStar(c + Offset(0f, -r * 0.8f), r * 0.17f * (1f + 0.1f * m.breath), p.accent2)
    val dots = listOf(-0.3f to 0.34f, 0.26f to 0.4f, -0.14f to -0.02f, 0.14f to -0.3f, -0.06f to 0.52f)
    dots.forEachIndexed { i, (dx, dy) ->
        val a = 0.72f + 0.28f * sin((m.progress + i * 0.2f) * 2f * PI.toFloat())
        drawCircle(color = p.accent2.copy(alpha = a), radius = r * 0.065f, center = Offset(c.x + dx * r, c.y + dy * r))
    }
}

/** 情人节：一颗心 + 两颗小的心。心跳用两倍频，一个循环跳两次。 */
private fun DrawScope.drawValentines(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val beat = 1f + 0.05f * m.sway2
    drawHeart(c + Offset(0f, r * 0.1f), r * 0.78f * beat, p.accent)
    drawHeart(c + Offset(-r * 0.74f, -r * 0.5f), r * 0.2f, p.accent2.copy(alpha = 0.85f))
    drawHeart(c + Offset(r * 0.72f, r * 0.56f), r * 0.16f, p.accent2.copy(alpha = 0.7f))
}

/** 愚人节：小丑帽 + 彩纸屑。彩纸屑各自错开相位，转着落下。 */
private fun DrawScope.drawAprilFools(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val hat = p.accent
    val path = Path().apply {
        moveTo(c.x - r * 0.55f, c.y + r * 0.42f)
        cubicTo(c.x - r * 0.8f, c.y - r * 0.05f, c.x - r * 0.6f, c.y - r * 0.5f, c.x - r * 0.88f, c.y - r * 0.72f)
        cubicTo(c.x - r * 0.4f, c.y - r * 0.78f, c.x - r * 0.12f, c.y - r * 0.4f, c.x, c.y - r * 0.08f)
        cubicTo(c.x + r * 0.12f, c.y - r * 0.4f, c.x + r * 0.4f, c.y - r * 0.78f, c.x + r * 0.88f, c.y - r * 0.72f)
        cubicTo(c.x + r * 0.6f, c.y - r * 0.5f, c.x + r * 0.8f, c.y - r * 0.05f, c.x + r * 0.55f, c.y + r * 0.42f)
        close()
    }
    drawPath(path, brush = matteBrush(hat, Offset(c.x - r * 0.9f, c.y - r * 0.8f), Size(r * 1.8f, r * 1.25f)))
    drawRoundRect(
        color = hat.mixWith(Color.Black, 0.2f),
        topLeft = Offset(c.x - r * 0.66f, c.y + r * 0.34f),
        size = Size(r * 1.32f, r * 0.2f),
        cornerRadius = CornerRadius(r * 0.08f),
    )
    drawCircle(color = p.accent2, radius = r * 0.1f, center = Offset(c.x - r * 0.88f, c.y - r * 0.7f))
    drawCircle(color = p.accent2, radius = r * 0.1f, center = Offset(c.x + r * 0.88f, c.y - r * 0.7f))
    val confetti = listOf(
        Triple(-0.72f, -0.12f, 0f),
        Triple(0.74f, 0.12f, 0.33f),
        Triple(-0.42f, 0.78f, 0.66f),
        Triple(0.52f, 0.8f, 0.5f),
    )
    confetti.forEach { (dx, dy, offset) ->
        val local = (m.progress + offset) % 1f
        val alpha = loopEnvelope(local)
        if (alpha > 0.01f) {
            val at = Offset(c.x + dx * r, c.y + dy * r)
            rotate(degrees = local * 360f, pivot = at) {
                drawRoundRect(
                    color = p.accent2.copy(alpha = alpha),
                    topLeft = Offset(at.x - r * 0.09f, at.y - r * 0.05f),
                    size = Size(r * 0.18f, r * 0.1f),
                    cornerRadius = CornerRadius(r * 0.02f),
                )
            }
        }
    }
}

// ───────────────────────── 第二批 ─────────────────────────

/** 母亲节：康乃馨。花头用两圈错开的小圆叠出锯齿边，整枝随风轻摆。 */
private fun DrawScope.drawMothersDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val stem = p.accent2
    val vein = stem.mixWith(Color.Black, 0.25f).copy(alpha = 0.4f)
    rotate(degrees = m.sway * 3f, pivot = Offset(c.x, c.y + r * 0.95f)) {
        drawLine(stem, Offset(c.x, c.y + r * 0.95f), Offset(c.x, c.y - r * 0.15f), strokeWidth = r * 0.06f, cap = StrokeCap.Round)
        drawLeaf(Offset(c.x, c.y + r * 0.62f), r * 0.5f, stem, -52f, 0.3f, vein, sideVeins = 1)
        drawLeaf(Offset(c.x, c.y + r * 0.44f), r * 0.46f, stem.mixWith(Color.White, 0.15f), 52f, 0.3f, vein, sideVeins = 1)
        val head = Offset(c.x, c.y - r * 0.4f)
        val petal = p.accent
        for (ring in 0 until 2) {
            val ringR = r * (0.3f - ring * 0.11f)
            val count = 8 - ring * 3
            for (i in 0 until count) {
                val a = (i.toFloat() / count) * 2f * PI.toFloat() + ring * 0.4f
                drawCircle(
                    color = if (ring == 0) petal else petal.mixWith(Color.White, 0.22f),
                    radius = r * 0.15f,
                    center = Offset(head.x + cos(a) * ringR, head.y + sin(a) * ringR),
                )
            }
        }
        drawCircle(color = petal.mixWith(Color.Black, 0.14f), radius = r * 0.1f, center = head)
    }
}

/** 父亲节：衬衫领 + 领带。领带身绕结微微摆动。 */
private fun DrawScope.drawFathersDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val tie = p.accent
    val collar = p.accent2
    val left = Path().apply {
        moveTo(c.x - r * 0.76f, c.y - r * 0.86f)
        lineTo(c.x - r * 0.05f, c.y - r * 0.42f)
        lineTo(c.x - r * 0.5f, c.y - r * 0.2f)
        close()
    }
    val right = Path().apply {
        moveTo(c.x + r * 0.76f, c.y - r * 0.86f)
        lineTo(c.x + r * 0.05f, c.y - r * 0.42f)
        lineTo(c.x + r * 0.5f, c.y - r * 0.2f)
        close()
    }
    drawPath(left, brush = matteBrush(collar, Offset(c.x - r * 0.76f, c.y - r * 0.86f), Size(r * 0.7f, r * 0.66f)))
    drawPath(
        right,
        brush = matteBrush(collar.mixWith(Color.Black, 0.08f), Offset(c.x + r * 0.05f, c.y - r * 0.86f), Size(r * 0.7f, r * 0.66f)),
    )
    val knot = Offset(c.x, c.y - r * 0.28f)
    rotate(degrees = m.sway * 2.5f, pivot = knot) {
        val blade = Path().apply {
            moveTo(c.x - r * 0.11f, c.y - r * 0.14f)
            lineTo(c.x + r * 0.11f, c.y - r * 0.14f)
            lineTo(c.x + r * 0.27f, c.y + r * 0.68f)
            lineTo(c.x, c.y + r * 0.95f)
            lineTo(c.x - r * 0.27f, c.y + r * 0.68f)
            close()
        }
        drawPath(blade, brush = matteBrush(tie, Offset(c.x - r * 0.27f, c.y - r * 0.14f), Size(r * 0.54f, r * 1.1f)))
        val stripe = tie.mixWith(Color.White, 0.35f).copy(alpha = 0.38f)
        for (i in 0 until 3) {
            val y = c.y + r * (0.1f + i * 0.22f)
            drawLine(stripe, Offset(c.x - r * 0.15f, y), Offset(c.x + r * 0.15f, y - r * 0.08f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
        }
    }
    val knotPath = Path().apply {
        moveTo(c.x - r * 0.17f, c.y - r * 0.42f)
        lineTo(c.x + r * 0.17f, c.y - r * 0.42f)
        lineTo(c.x + r * 0.11f, c.y - r * 0.14f)
        lineTo(c.x - r * 0.11f, c.y - r * 0.14f)
        close()
    }
    drawPath(knotPath, color = tie.mixWith(Color.Black, 0.14f))
}

/** 七夕：月 + 双鹊相向。两只鹊一上一下错开漂移。 */
private fun DrawScope.drawQixi(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    drawMatteCircle(c + Offset(r * 0.52f, -r * 0.56f), r * 0.26f, p.accent2)
    drawSparkle(c + Offset(-r * 0.62f, -r * 0.62f), r * 0.12f * (0.8f + 0.4f * m.breath), p.accent2)
    drawSparkle(c + Offset(r * 0.08f, -r * 0.82f), r * 0.09f * (0.8f + 0.4f * (1f - m.breath)), p.accent2)
    val drift = m.sway * r * 0.05f
    drawMagpie(c + Offset(-r * 0.3f, r * 0.08f + drift), r * 0.62f, p.accent, p.accent2, flip = false)
    drawMagpie(c + Offset(r * 0.32f, r * 0.64f - drift), r * 0.52f, p.accent.mixWith(Color.White, 0.16f), p.accent2, flip = true)
}

private fun DrawScope.drawMagpie(g: Offset, s: Float, body: Color, belly: Color, flip: Boolean) {
    val dir = if (flip) -1f else 1f
    val tail = Path().apply {
        moveTo(g.x - dir * s * 0.34f, g.y - s * 0.06f)
        lineTo(g.x - dir * s * 1.0f, g.y + s * 0.22f)
        lineTo(g.x - dir * s * 0.42f, g.y + s * 0.2f)
        close()
    }
    drawPath(tail, color = body.mixWith(Color.Black, 0.2f))
    drawMatteOval(Offset(g.x - s * 0.5f, g.y - s * 0.3f), Size(s, s * 0.6f), body)
    drawMatteOval(Offset(g.x - s * 0.26f, g.y - s * 0.04f), Size(s * 0.62f, s * 0.32f), belly)
    drawMatteCircle(Offset(g.x + dir * s * 0.42f, g.y - s * 0.24f), s * 0.24f, body)
    val beak = Path().apply {
        moveTo(g.x + dir * s * 0.62f, g.y - s * 0.32f)
        lineTo(g.x + dir * s * 0.9f, g.y - s * 0.22f)
        lineTo(g.x + dir * s * 0.62f, g.y - s * 0.14f)
        close()
    }
    drawPath(beak, color = body.mixWith(Color.Black, 0.3f))
    drawCircle(color = Color.Black.copy(alpha = 0.45f), radius = s * 0.04f, center = Offset(g.x + dir * s * 0.48f, g.y - s * 0.28f))
}

/** 小年：扫帚 + 糖瓜。扫帚小幅来回扫。 */
private fun DrawScope.drawXiaonian(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val bristle = p.accent
    rotate(degrees = -24f + m.sway * 4f, pivot = c) {
        drawLine(
            bristle.mixWith(Color.Black, 0.3f),
            Offset(c.x, c.y - r * 0.9f),
            Offset(c.x, c.y + r * 0.15f),
            strokeWidth = r * 0.07f,
            cap = StrokeCap.Round,
        )
        val head = Path().apply {
            moveTo(c.x - r * 0.26f, c.y + r * 0.12f)
            lineTo(c.x + r * 0.26f, c.y + r * 0.12f)
            lineTo(c.x + r * 0.44f, c.y + r * 0.9f)
            lineTo(c.x - r * 0.44f, c.y + r * 0.9f)
            close()
        }
        drawPath(head, brush = matteBrush(bristle, Offset(c.x - r * 0.44f, c.y + r * 0.12f), Size(r * 0.88f, r * 0.78f)))
        val line = bristle.mixWith(Color.Black, 0.3f).copy(alpha = 0.32f)
        for (i in -1..1) {
            drawLine(
                line,
                Offset(c.x + i * r * 0.14f, c.y + r * 0.2f),
                Offset(c.x + i * r * 0.22f, c.y + r * 0.84f),
                strokeWidth = r * 0.03f,
                cap = StrokeCap.Round,
            )
        }
    }
    val candy = p.accent2
    val first = Offset(c.x + r * 0.34f, c.y - r * 0.62f)
    drawRoundRect(
        brush = matteBrush(candy, first, Size(r * 0.42f, r * 0.25f)),
        topLeft = first,
        size = Size(r * 0.42f, r * 0.25f),
        cornerRadius = CornerRadius(r * 0.11f),
    )
    val second = Offset(c.x + r * 0.5f, c.y - r * 0.3f)
    drawRoundRect(
        brush = matteBrush(candy.mixWith(Color.White, 0.16f), second, Size(r * 0.34f, r * 0.2f)),
        topLeft = second,
        size = Size(r * 0.34f, r * 0.2f),
        cornerRadius = CornerRadius(r * 0.09f),
    )
    val sesame = candy.mixWith(Color.Black, 0.35f).copy(alpha = 0.45f)
    drawCircle(color = sesame, radius = r * 0.02f, center = Offset(c.x + r * 0.48f, c.y - r * 0.52f))
    drawCircle(color = sesame, radius = r * 0.02f, center = Offset(c.x + r * 0.62f, c.y - r * 0.46f))
    drawCircle(color = sesame, radius = r * 0.02f, center = Offset(c.x + r * 0.62f, c.y - r * 0.22f))
}

/** 龙抬头：剪刀。二月二剃头，剪刀开合用摆动推。 */
private fun DrawScope.drawLongtaitou(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val pivot = c + Offset(0f, r * 0.05f)
    val open = 10f + 7f * m.sway
    val blade = p.accent
    val ring = p.accent2
    listOf(-1f, 1f).forEach { side ->
        rotate(degrees = side * open, pivot = pivot) {
            val path = Path().apply {
                moveTo(pivot.x - r * 0.07f, pivot.y + r * 0.05f)
                lineTo(pivot.x + side * r * 0.02f, pivot.y - r * 0.9f)
                lineTo(pivot.x + r * 0.07f, pivot.y + r * 0.05f)
                close()
            }
            drawPath(path, brush = matteBrush(blade, Offset(pivot.x - r * 0.1f, pivot.y - r * 0.9f), Size(r * 0.2f, r * 0.95f)))
            val handle = Offset(pivot.x - side * r * 0.2f, pivot.y + r * 0.55f)
            drawLine(ring, pivot, handle, strokeWidth = r * 0.06f, cap = StrokeCap.Round)
            drawCircle(color = ring, radius = r * 0.17f, center = handle, style = Stroke(width = r * 0.06f))
        }
    }
    drawCircle(color = blade.mixWith(Color.Black, 0.35f), radius = r * 0.05f, center = pivot)
}

/** 双十一：购物袋 + 标签。两颗星错开呼吸。 */
private fun DrawScope.drawDoubleEleven(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val bag = p.accent
    drawArc(
        color = p.accent2,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(c.x - r * 0.32f, c.y - r * 0.7f),
        size = Size(r * 0.64f, r * 0.7f),
        style = Stroke(width = r * 0.06f, cap = StrokeCap.Round),
    )
    val body = Offset(c.x - r * 0.62f, c.y - r * 0.32f)
    drawRoundRect(
        brush = matteBrush(bag, body, Size(r * 1.24f, r * 1.2f)),
        topLeft = body,
        size = Size(r * 1.24f, r * 1.2f),
        cornerRadius = CornerRadius(r * 0.1f),
    )
    drawLine(
        bag.mixWith(Color.Black, 0.25f).copy(alpha = 0.38f),
        Offset(c.x - r * 0.56f, c.y - r * 0.14f),
        Offset(c.x + r * 0.56f, c.y - r * 0.14f),
        strokeWidth = r * 0.03f,
        cap = StrokeCap.Round,
    )
    drawRoundRect(
        color = p.accent2,
        topLeft = Offset(c.x - r * 0.2f, c.y + r * 0.1f),
        size = Size(r * 0.4f, r * 0.32f),
        cornerRadius = CornerRadius(r * 0.05f),
    )
    val tag = p.accent2.mixWith(Color.Black, 0.3f).copy(alpha = 0.45f)
    drawLine(tag, Offset(c.x - r * 0.1f, c.y + r * 0.21f), Offset(c.x + r * 0.1f, c.y + r * 0.21f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    drawLine(tag, Offset(c.x - r * 0.1f, c.y + r * 0.31f), Offset(c.x + r * 0.04f, c.y + r * 0.31f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    drawSparkle(c + Offset(-r * 0.72f, -r * 0.56f), r * 0.13f * (0.7f + 0.5f * m.breath), p.accent2)
    drawSparkle(c + Offset(r * 0.74f, r * 0.12f), r * 0.1f * (0.7f + 0.5f * (1f - m.breath)), p.accent2)
}

/** 万圣夜：南瓜灯。镂空的眼睛嘴随烛光明灭。 */
private fun DrawScope.drawHalloween(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val pumpkin = p.accent
    val dark = p.accent2
    drawMatteOval(Offset(c.x - r * 0.82f, c.y - r * 0.5f), Size(r * 1.64f, r * 1.12f), pumpkin.mixWith(Color.Black, 0.08f))
    drawMatteOval(Offset(c.x - r * 0.56f, c.y - r * 0.56f), Size(r * 1.12f, r * 1.24f), pumpkin)
    val rib = pumpkin.mixWith(Color.Black, 0.22f).copy(alpha = 0.32f)
    drawLine(rib, Offset(c.x - r * 0.28f, c.y - r * 0.5f), Offset(c.x - r * 0.3f, c.y + r * 0.6f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    drawLine(rib, Offset(c.x + r * 0.28f, c.y - r * 0.5f), Offset(c.x + r * 0.3f, c.y + r * 0.6f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    drawRoundRect(
        color = dark,
        topLeft = Offset(c.x - r * 0.09f, c.y - r * 0.8f),
        size = Size(r * 0.18f, r * 0.26f),
        cornerRadius = CornerRadius(r * 0.05f),
    )
    val glow = 0.82f + 0.18f * m.sway2
    listOf(-0.32f, 0.32f).forEach { dx ->
        val eye = Path().apply {
            moveTo(c.x + dx * r - r * 0.14f, c.y - r * 0.06f)
            lineTo(c.x + dx * r + r * 0.14f, c.y - r * 0.06f)
            lineTo(c.x + dx * r, c.y - r * 0.34f)
            close()
        }
        drawPath(eye, color = dark.copy(alpha = glow))
    }
    val mouth = Path().apply {
        moveTo(c.x - r * 0.46f, c.y + r * 0.16f)
        lineTo(c.x - r * 0.28f, c.y + r * 0.28f)
        lineTo(c.x - r * 0.12f, c.y + r * 0.16f)
        lineTo(c.x + r * 0.04f, c.y + r * 0.3f)
        lineTo(c.x + r * 0.2f, c.y + r * 0.16f)
        lineTo(c.x + r * 0.36f, c.y + r * 0.28f)
        lineTo(c.x + r * 0.46f, c.y + r * 0.16f)
        lineTo(c.x + r * 0.3f, c.y + r * 0.5f)
        lineTo(c.x - r * 0.3f, c.y + r * 0.5f)
        close()
    }
    drawPath(mouth, color = dark.copy(alpha = glow))
}

// ───────────────────────── 第三批 ─────────────────────────

/** 妇女节：五瓣花 + 茎叶。花盘五重对称，一圈转 1/5 圈即回到原样。 */
private fun DrawScope.drawWomensDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val center = c + Offset(0f, -r * 0.3f)
    val stem = p.accent2
    val vein = stem.mixWith(Color.Black, 0.25f).copy(alpha = 0.4f)
    drawLine(stem, Offset(c.x, c.y + r * 0.95f), Offset(c.x, c.y - r * 0.3f), strokeWidth = r * 0.055f, cap = StrokeCap.Round)
    drawLeaf(Offset(c.x, c.y + r * 0.84f), r * 0.42f, stem, -55f, 0.32f, vein, sideVeins = 1)
    drawLeaf(Offset(c.x, c.y + r * 0.72f), r * 0.38f, stem.mixWith(Color.White, 0.14f), 55f, 0.32f, vein, sideVeins = 1)
    rotate(degrees = m.spin / 5f, pivot = center) {
        for (i in 0 until 5) {
            rotate(degrees = i * 72f, pivot = center) {
                drawMatteOval(Offset(center.x - r * 0.17f, center.y - r * 0.6f), Size(r * 0.34f, r * 0.42f), p.accent, shade = 0.1f)
            }
        }
    }
    drawMatteCircle(center, r * 0.18f, p.accent2, shade = 0.14f)
}

/** 护士节：护士帽 + 红十字。十字跟着心跳轻缩。 */
private fun DrawScope.drawNursesDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val cap = p.accent
    val body = Path().apply {
        moveTo(c.x - r * 0.72f, c.y + r * 0.32f)
        lineTo(c.x - r * 0.56f, c.y - r * 0.4f)
        lineTo(c.x + r * 0.56f, c.y - r * 0.4f)
        lineTo(c.x + r * 0.72f, c.y + r * 0.32f)
        close()
    }
    drawPath(body, brush = matteBrush(cap, Offset(c.x - r * 0.72f, c.y - r * 0.4f), Size(r * 1.44f, r * 0.72f)))
    drawPath(
        body,
        color = cap.mixWith(Color.Black, 0.25f).copy(alpha = 0.32f),
        style = Stroke(width = r * 0.035f, join = StrokeJoin.Round),
    )
    drawRoundRect(
        color = cap.mixWith(Color.Black, 0.14f),
        topLeft = Offset(c.x - r * 0.8f, c.y + r * 0.24f),
        size = Size(r * 1.6f, r * 0.22f),
        cornerRadius = CornerRadius(r * 0.08f),
    )
    val pulse = 1f + 0.06f * m.sway2
    val cross = p.accent2
    drawRoundRect(
        color = cross,
        topLeft = Offset(c.x - r * 0.085f * pulse, c.y - r * 0.28f * pulse),
        size = Size(r * 0.17f * pulse, r * 0.46f * pulse),
        cornerRadius = CornerRadius(r * 0.03f),
    )
    drawRoundRect(
        color = cross,
        topLeft = Offset(c.x - r * 0.23f * pulse, c.y - r * 0.135f * pulse),
        size = Size(r * 0.46f * pulse, r * 0.17f * pulse),
        cornerRadius = CornerRadius(r * 0.03f),
    )
}

/** 建党节：红旗 + 镰刀锤头。旗面上下边反向起伏，读成迎风。 */
private fun DrawScope.drawCpcFounding(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val flag = p.accent
    val gold = p.accent2
    drawLine(
        gold.mixWith(Color.Black, 0.25f),
        Offset(c.x - r * 0.64f, c.y - r * 0.88f),
        Offset(c.x - r * 0.64f, c.y + r * 0.95f),
        strokeWidth = r * 0.06f,
        cap = StrokeCap.Round,
    )
    drawCircle(color = gold, radius = r * 0.07f, center = Offset(c.x - r * 0.64f, c.y - r * 0.9f))
    val wave = m.sway * r * 0.07f
    val path = Path().apply {
        moveTo(c.x - r * 0.6f, c.y - r * 0.82f)
        cubicTo(c.x - r * 0.2f, c.y - r * 0.9f + wave, c.x + r * 0.3f, c.y - r * 0.74f - wave, c.x + r * 0.84f, c.y - r * 0.82f)
        lineTo(c.x + r * 0.84f, c.y + r * 0.12f)
        cubicTo(c.x + r * 0.3f, c.y + r * 0.2f - wave, c.x - r * 0.2f, c.y + r * 0.04f + wave, c.x - r * 0.6f, c.y + r * 0.12f)
        close()
    }
    drawPath(path, brush = matteBrush(flag, Offset(c.x - r * 0.6f, c.y - r * 0.9f), Size(r * 1.44f, r * 1.1f)))
    // 徽记：镰刀月牙 + 锤头 + 锤柄，尺寸按 k 放大到读得出形
    val k = r * 1.35f
    val em = Offset(c.x - r * 0.14f, c.y - r * 0.36f)
    val sickle = Path().apply {
        moveTo(em.x - k * 0.2f, em.y + k * 0.16f)
        cubicTo(em.x - k * 0.28f, em.y - k * 0.16f, em.x + k * 0.02f, em.y - k * 0.28f, em.x + k * 0.22f, em.y - k * 0.14f)
        cubicTo(em.x + k * 0.02f, em.y - k * 0.18f, em.x - k * 0.12f, em.y - k * 0.06f, em.x - k * 0.1f, em.y + k * 0.16f)
        close()
    }
    drawPath(sickle, color = gold)
    drawRoundRect(
        color = gold,
        topLeft = Offset(em.x + k * 0.02f, em.y - k * 0.04f),
        size = Size(k * 0.22f, k * 0.1f),
        cornerRadius = CornerRadius(k * 0.02f),
    )
    drawLine(
        gold,
        Offset(em.x + k * 0.13f, em.y + k * 0.06f),
        Offset(em.x + k * 0.2f, em.y + k * 0.24f),
        strokeWidth = k * 0.045f,
        cap = StrokeCap.Round,
    )
}

/** 建军节：五角星 + 两侧麦穗。星随呼吸微涨。 */
private fun DrawScope.drawArmyDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    drawStar(c + Offset(0f, -r * 0.12f), r * 0.56f * (1f + 0.04f * m.breath), p.accent)
    val wheat = p.accent2
    for (side in listOf(-1f, 1f)) {
        for (i in 0 until 5) {
            val t = i / 4f
            val deg = 90f - side * (20f + t * 110f)
            val rad = deg * PI.toFloat() / 180f
            val pos = Offset(c.x + cos(rad) * r * 0.86f, c.y + sin(rad) * r * 0.86f)
            val angle = if (side > 0f) deg else deg + 180f
            drawLeaf(pos, r * 0.26f, if (i % 2 == 0) wheat else wheat.mixWith(Color.White, 0.16f), angle, 0.5f, null, sideVeins = 0)
        }
    }
}

/** 记者节：话筒。 */
private fun DrawScope.drawJournalists(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val mic = p.accent
    val stand = p.accent2
    val head = Offset(c.x - r * 0.28f, c.y - r * 0.88f)
    drawRoundRect(
        brush = matteBrush(mic, head, Size(r * 0.56f, r * 0.82f)),
        topLeft = head,
        size = Size(r * 0.56f, r * 0.82f),
        cornerRadius = CornerRadius(r * 0.28f),
    )
    val mesh = mic.mixWith(Color.Black, 0.28f).copy(alpha = 0.3f)
    drawLine(mesh, Offset(c.x - r * 0.24f, c.y - r * 0.6f), Offset(c.x + r * 0.24f, c.y - r * 0.6f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    drawLine(mesh, Offset(c.x - r * 0.24f, c.y - r * 0.4f), Offset(c.x + r * 0.24f, c.y - r * 0.4f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    drawArc(
        color = stand,
        startAngle = 20f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(c.x - r * 0.44f, c.y - r * 0.44f),
        size = Size(r * 0.88f, r * 0.88f),
        style = Stroke(width = r * 0.06f, cap = StrokeCap.Round),
    )
    drawLine(stand, Offset(c.x, c.y + r * 0.42f), Offset(c.x, c.y + r * 0.8f), strokeWidth = r * 0.06f, cap = StrokeCap.Round)
    drawRoundRect(
        color = stand,
        topLeft = Offset(c.x - r * 0.32f, c.y + r * 0.76f),
        size = Size(r * 0.64f, r * 0.13f),
        cornerRadius = CornerRadius(r * 0.06f),
    )
    // 声波：两段弧随呼吸明灭
    val wave = 0.4f + 0.4f * m.breath
    drawArc(
        color = mic.copy(alpha = wave),
        startAngle = -35f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(c.x + r * 0.34f, c.y - r * 0.78f),
        size = Size(r * 0.5f, r * 0.6f),
        style = Stroke(width = r * 0.045f, cap = StrokeCap.Round),
    )
    drawArc(
        color = mic.copy(alpha = 1f - wave),
        startAngle = -30f,
        sweepAngle = 60f,
        useCenter = false,
        topLeft = Offset(c.x + r * 0.5f, c.y - r * 0.92f),
        size = Size(r * 0.5f, r * 0.88f),
        style = Stroke(width = r * 0.04f, cap = StrokeCap.Round),
    )
}

/** 消防日：灭火器。 */
private fun DrawScope.drawFireSafety(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val body = p.accent
    val metal = p.accent2
    val tank = Offset(c.x - r * 0.4f, c.y - r * 0.34f)
    drawRoundRect(
        brush = matteBrush(body, tank, Size(r * 0.8f, r * 1.24f)),
        topLeft = tank,
        size = Size(r * 0.8f, r * 1.24f),
        cornerRadius = CornerRadius(r * 0.17f),
    )
    drawRoundRect(
        color = metal.mixWith(Color.Black, 0.2f),
        topLeft = Offset(c.x - r * 0.15f, c.y - r * 0.56f),
        size = Size(r * 0.3f, r * 0.24f),
        cornerRadius = CornerRadius(r * 0.05f),
    )
    drawLine(
        metal,
        Offset(c.x - r * 0.32f, c.y - r * 0.64f),
        Offset(c.x + r * 0.26f, c.y - r * 0.74f),
        strokeWidth = r * 0.07f,
        cap = StrokeCap.Round,
    )
    val hose = Path().apply {
        moveTo(c.x + r * 0.15f, c.y - r * 0.5f)
        cubicTo(c.x + r * 0.55f, c.y - r * 0.5f, c.x + r * 0.62f, c.y - r * 0.2f, c.x + r * 0.62f, c.y + r * 0.02f)
    }
    drawPath(hose, color = metal, style = Stroke(width = r * 0.06f, cap = StrokeCap.Round))
    drawRoundRect(
        color = metal.mixWith(Color.Black, 0.1f),
        topLeft = Offset(c.x + r * 0.55f, c.y - r * 0.02f),
        size = Size(r * 0.14f, r * 0.2f),
        cornerRadius = CornerRadius(r * 0.04f),
    )
    drawRoundRect(
        color = metal,
        topLeft = Offset(c.x - r * 0.26f, c.y + r * 0.06f),
        size = Size(r * 0.52f, r * 0.32f),
        cornerRadius = CornerRadius(r * 0.05f),
    )
    val stripe = body.mixWith(Color.Black, 0.3f).copy(alpha = 0.3f)
    drawLine(stripe, Offset(c.x - r * 0.26f, c.y + r * 0.22f), Offset(c.x + r * 0.26f, c.y + r * 0.22f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    // 喷出的雾：错开相位淡入淡出
    val local = m.progress
    val alpha = loopEnvelope(local)
    if (alpha > 0.01f) {
        drawCircle(
            color = metal.copy(alpha = 0.45f * alpha),
            radius = r * (0.08f + 0.1f * local),
            center = Offset(c.x + r * (0.62f + 0.1f * local), c.y + r * (0.3f + 0.2f * local)),
        )
    }
}

/** 烈士纪念日：纪念碑 + 碑前小花。 */
private fun DrawScope.drawMartyrs(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val stone = p.accent
    val obelisk = Path().apply {
        moveTo(c.x - r * 0.19f, c.y + r * 0.6f)
        lineTo(c.x - r * 0.13f, c.y - r * 0.72f)
        lineTo(c.x, c.y - r * 0.9f)
        lineTo(c.x + r * 0.13f, c.y - r * 0.72f)
        lineTo(c.x + r * 0.19f, c.y + r * 0.6f)
        close()
    }
    drawPath(obelisk, brush = matteBrush(stone, Offset(c.x - r * 0.19f, c.y - r * 0.9f), Size(r * 0.38f, r * 1.5f)))
    drawRoundRect(
        color = stone.mixWith(Color.Black, 0.14f),
        topLeft = Offset(c.x - r * 0.46f, c.y + r * 0.54f),
        size = Size(r * 0.92f, r * 0.17f),
        cornerRadius = CornerRadius(r * 0.04f),
    )
    drawRoundRect(
        color = stone.mixWith(Color.Black, 0.24f),
        topLeft = Offset(c.x - r * 0.66f, c.y + r * 0.68f),
        size = Size(r * 1.32f, r * 0.17f),
        cornerRadius = CornerRadius(r * 0.04f),
    )
    val line = stone.mixWith(Color.Black, 0.3f).copy(alpha = 0.3f)
    for (i in 0 until 3) {
        val y = c.y - r * 0.42f + i * r * 0.22f
        drawLine(line, Offset(c.x - r * 0.06f, y), Offset(c.x + r * 0.06f, y), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    }
    // 碑前两朵小白花，随呼吸轻晃
    val sway = m.sway * 3f
    listOf(-0.54f, 0.54f).forEach { dx ->
        val at = Offset(c.x + dx * r, c.y + r * 0.56f)
        rotate(degrees = sway, pivot = at) {
            drawMatteCircle(at, r * 0.16f, p.accent2, shade = 0.08f)
            drawCircle(color = p.accent2.mixWith(Color.Black, 0.22f).copy(alpha = 0.5f), radius = r * 0.05f, center = at)
        }
    }
}

/** 国家公祭日：白烛 + 烛火。 */
private fun DrawScope.drawMemorialCandle(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val wax = p.accent
    val flame = p.accent2
    val body = Offset(c.x - r * 0.2f, c.y - r * 0.16f)
    drawRoundRect(
        brush = matteBrush(wax, body, Size(r * 0.4f, r * 1.06f)),
        topLeft = body,
        size = Size(r * 0.4f, r * 1.06f),
        cornerRadius = CornerRadius(r * 0.08f),
    )
    drawLine(
        wax.mixWith(Color.Black, 0.5f),
        Offset(c.x, c.y - r * 0.16f),
        Offset(c.x, c.y - r * 0.3f),
        strokeWidth = r * 0.035f,
        cap = StrokeCap.Round,
    )
    val flicker = 1f + 0.07f * m.sway2
    drawCircle(
        brush = androidx.compose.ui.graphics.Brush.radialGradient(
            colors = listOf(flame.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(c.x, c.y - r * 0.48f),
            radius = r * 0.8f,
        ),
        radius = r * 0.8f,
        center = Offset(c.x, c.y - r * 0.48f),
    )
    drawFlame(Offset(c.x, c.y - r * 0.3f), r * 0.36f * flicker, flame)
    drawRoundRect(
        color = wax.mixWith(Color.Black, 0.16f),
        topLeft = Offset(c.x - r * 0.36f, c.y + r * 0.86f),
        size = Size(r * 0.72f, r * 0.13f),
        cornerRadius = CornerRadius(r * 0.05f),
    )
}

/** 读书日：一摞书 + 书签丝带。 */
private fun DrawScope.drawBookStack(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val books = listOf(
        Triple(-0.78f, 0.38f, 1.56f),
        Triple(-0.66f, 0.08f, 1.32f),
        Triple(-0.54f, -0.22f, 1.08f),
    )
    books.forEachIndexed { i, (x, y, w) ->
        val tone = if (i % 2 == 0) p.accent else p.accent.mixWith(Color.White, 0.22f)
        val topLeft = Offset(c.x + x * r, c.y + y * r)
        val size = Size(w * r, r * 0.26f)
        drawRoundRect(brush = matteBrush(tone, topLeft, size), topLeft = topLeft, size = size, cornerRadius = CornerRadius(r * 0.05f))
        drawLine(
            tone.mixWith(Color.Black, 0.3f).copy(alpha = 0.3f),
            Offset(topLeft.x + r * 0.08f, topLeft.y + r * 0.06f),
            Offset(topLeft.x + r * 0.08f, topLeft.y + r * 0.2f),
            strokeWidth = r * 0.03f,
            cap = StrokeCap.Round,
        )
    }
    val ribbon = p.accent2
    val sway = m.sway * 4f
    rotate(degrees = sway, pivot = Offset(c.x + r * 0.28f, c.y - r * 0.2f)) {
        drawLine(ribbon, Offset(c.x + r * 0.28f, c.y - r * 0.2f), Offset(c.x + r * 0.28f, c.y + r * 0.22f), strokeWidth = r * 0.07f, cap = StrokeCap.Round)
        val tail = Path().apply {
            moveTo(c.x + r * 0.22f, c.y + r * 0.2f)
            lineTo(c.x + r * 0.34f, c.y + r * 0.2f)
            lineTo(c.x + r * 0.28f, c.y + r * 0.34f)
            close()
        }
        drawPath(tail, color = ribbon)
    }
}

/** 博物馆日：柱廊 + 三角楣 + 台阶。 */
private fun DrawScope.drawMuseum(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val stone = p.accent
    val column = p.accent2
    val pediment = Path().apply {
        moveTo(c.x - r * 0.86f, c.y - r * 0.34f)
        lineTo(c.x, c.y - r * 0.9f)
        lineTo(c.x + r * 0.86f, c.y - r * 0.34f)
        close()
    }
    drawPath(pediment, brush = matteBrush(stone, Offset(c.x - r * 0.86f, c.y - r * 0.9f), Size(r * 1.72f, r * 0.56f)))
    for (i in 0 until 4) {
        val x = c.x - r * 0.66f + i * r * 0.44f
        val topLeft = Offset(x - r * 0.085f, c.y - r * 0.28f)
        drawRoundRect(
            brush = matteBrush(column, topLeft, Size(r * 0.17f, r * 0.82f)),
            topLeft = topLeft,
            size = Size(r * 0.17f, r * 0.82f),
            cornerRadius = CornerRadius(r * 0.03f),
        )
    }
    drawRoundRect(
        color = stone.mixWith(Color.Black, 0.16f),
        topLeft = Offset(c.x - r * 0.9f, c.y + r * 0.5f),
        size = Size(r * 1.8f, r * 0.17f),
        cornerRadius = CornerRadius(r * 0.04f),
    )
    drawRoundRect(
        color = stone.mixWith(Color.Black, 0.28f),
        topLeft = Offset(c.x - r * 0.98f, c.y + r * 0.7f),
        size = Size(r * 1.96f, r * 0.15f),
        cornerRadius = CornerRadius(r * 0.04f),
    )
    // 楣心一点微光：跟着呼吸
    drawCircle(color = column.copy(alpha = 0.35f + 0.3f * m.breath), radius = r * 0.07f, center = Offset(c.x, c.y - r * 0.58f))
}

/** 中元：河灯。灯随波上下浮。 */
private fun DrawScope.drawWaterLantern(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val bob = m.sway * r * 0.05f
    val base = Offset(c.x, c.y + r * 0.36f + bob)
    val petal = p.accent
    drawLeaf(base, r * 0.62f, petal.mixWith(Color.Black, 0.08f), -42f, 0.52f, null, sideVeins = 0)
    drawLeaf(base, r * 0.62f, petal.mixWith(Color.Black, 0.08f), 42f, 0.52f, null, sideVeins = 0)
    drawLeaf(base, r * 0.74f, petal.mixWith(Color.White, 0.16f), 0f, 0.5f, petal.mixWith(Color.Black, 0.25f).copy(alpha = 0.35f), sideVeins = 1)
    // 灯芯：暖色火苗，不能用水色
    drawFlame(Offset(c.x, c.y + r * 0.12f + bob), r * 0.24f, petal.mixWith(Color.White, 0.45f))
    // 水波两行
    val water = p.accent2
    drawWave(Offset(c.x, c.y + r * 0.62f), r * 0.85f, r * 0.07f, water.copy(alpha = 0.75f), r * 0.05f)
    drawWave(Offset(c.x, c.y + r * 0.82f), r * 0.6f, r * 0.06f, water.copy(alpha = 0.5f), r * 0.045f)
}

/** 寒衣：一件棉衣 + 月。 */
private fun DrawScope.drawRobe(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    drawMatteCircle(c + Offset(r * 0.66f, -r * 0.74f), r * 0.2f, p.accent2)
    val cloth = p.accent
    val robe = Path().apply {
        moveTo(c.x - r * 0.26f, c.y - r * 0.62f)
        lineTo(c.x + r * 0.26f, c.y - r * 0.62f)
        lineTo(c.x + r * 0.78f, c.y - r * 0.2f)
        lineTo(c.x + r * 0.6f, c.y + r * 0.06f)
        lineTo(c.x + r * 0.4f, c.y - r * 0.1f)
        lineTo(c.x + r * 0.46f, c.y + r * 0.86f)
        lineTo(c.x - r * 0.46f, c.y + r * 0.86f)
        lineTo(c.x - r * 0.4f, c.y - r * 0.1f)
        lineTo(c.x - r * 0.6f, c.y + r * 0.06f)
        lineTo(c.x - r * 0.78f, c.y - r * 0.2f)
        close()
    }
    drawPath(robe, brush = matteBrush(cloth, Offset(c.x - r * 0.78f, c.y - r * 0.62f), Size(r * 1.56f, r * 1.48f)))
    val seam = cloth.mixWith(Color.Black, 0.28f).copy(alpha = 0.42f)
    drawLine(seam, Offset(c.x - r * 0.2f, c.y - r * 0.62f), Offset(c.x + r * 0.12f, c.y + r * 0.1f), strokeWidth = r * 0.04f, cap = StrokeCap.Round)
    drawLine(seam, Offset(c.x + r * 0.2f, c.y - r * 0.62f), Offset(c.x - r * 0.04f, c.y + r * 0.02f), strokeWidth = r * 0.04f, cap = StrokeCap.Round)
    drawLine(seam, Offset(c.x - r * 0.42f, c.y + r * 0.28f), Offset(c.x + r * 0.42f, c.y + r * 0.28f), strokeWidth = r * 0.05f, cap = StrokeCap.Round)
    // 衣摆随风
    val hem = m.sway * r * 0.04f
    drawLine(seam, Offset(c.x - r * 0.46f, c.y + r * 0.86f), Offset(c.x + r * 0.46f, c.y + r * 0.86f + hem), strokeWidth = r * 0.035f, cap = StrokeCap.Round)
}

/** 下元：孔明灯。整盏慢慢上浮。 */
private fun DrawScope.drawSkyLantern(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val lift = m.sway * r * 0.06f
    val o = c + Offset(0f, lift)
    val paper = p.accent
    val body = Path().apply {
        // 顶上一道浅弧：读成灯笼的拱顶，而不是一只杯子
        moveTo(o.x - r * 0.46f, o.y - r * 0.7f)
        cubicTo(o.x - r * 0.3f, o.y - r * 0.94f, o.x + r * 0.3f, o.y - r * 0.94f, o.x + r * 0.46f, o.y - r * 0.7f)
        lineTo(o.x + r * 0.28f, o.y + r * 0.34f)
        lineTo(o.x - r * 0.28f, o.y + r * 0.34f)
        close()
    }
    drawPath(body, brush = matteBrush(paper, Offset(o.x - r * 0.46f, o.y - r * 0.76f), Size(r * 0.92f, r * 1.1f)))
    drawPath(
        body,
        color = paper.mixWith(Color.Black, 0.25f).copy(alpha = 0.32f),
        style = Stroke(width = r * 0.035f, join = StrokeJoin.Round),
    )
    drawRoundRect(
        color = paper.mixWith(Color.Black, 0.22f),
        topLeft = Offset(o.x - r * 0.33f, o.y + r * 0.28f),
        size = Size(r * 0.66f, r * 0.11f),
        cornerRadius = CornerRadius(r * 0.04f),
    )
    drawFlame(Offset(o.x, o.y + r * 0.3f), r * 0.24f * (1f + 0.08f * m.sway2), p.accent2)
    // 灯面上的竖骨
    val rib = paper.mixWith(Color.Black, 0.22f).copy(alpha = 0.28f)
    drawLine(rib, Offset(o.x, o.y - r * 0.76f), Offset(o.x, o.y + r * 0.3f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
}

/** 上巳：柳枝 + 流水。柳枝绕枝根摆。 */
private fun DrawScope.drawWillow(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val willow = p.accent
    val anchor = Offset(c.x - r * 0.72f, c.y - r * 0.88f)
    rotate(degrees = m.sway * 3.5f, pivot = anchor) {
        val branch = Path().apply {
            moveTo(anchor.x, anchor.y)
            cubicTo(c.x - r * 0.2f, c.y - r * 0.78f, c.x + r * 0.26f, c.y - r * 0.36f, c.x + r * 0.16f, c.y + r * 0.4f)
        }
        drawPath(branch, color = willow.mixWith(Color.Black, 0.25f), style = Stroke(width = r * 0.05f, cap = StrokeCap.Round))
        val leaves = listOf(
            Triple(-0.34f, -0.66f, -20f),
            Triple(-0.06f, -0.52f, 14f),
            Triple(0.14f, -0.28f, 28f),
            Triple(0.22f, 0.02f, 38f),
            Triple(0.18f, 0.3f, 48f),
        )
        leaves.forEachIndexed { i, (dx, dy, angle) ->
            val tone = if (i % 2 == 0) willow else willow.mixWith(Color.White, 0.18f)
            drawLeaf(
                Offset(c.x + dx * r, c.y + dy * r),
                r * 0.36f,
                tone,
                angle,
                0.32f,
                tone.mixWith(Color.Black, 0.25f).copy(alpha = 0.35f),
                sideVeins = 0,
            )
        }
    }
    drawWave(Offset(c.x + r * 0.1f, c.y + r * 0.68f), r * 0.7f, r * 0.07f, p.accent2.copy(alpha = 0.7f), r * 0.05f)
    drawWave(Offset(c.x - r * 0.1f, c.y + r * 0.86f), r * 0.55f, r * 0.06f, p.accent2.copy(alpha = 0.45f), r * 0.045f)
}

/** 寒食：青团 + 艾草叶。 */
private fun DrawScope.drawQingtuan(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    drawMatteOval(Offset(c.x - r * 0.88f, c.y + r * 0.3f), Size(r * 1.76f, r * 0.42f), p.accent2, shade = 0.14f)
    val balls = listOf(-0.4f to 0.14f, 0.4f to 0.14f, 0f to -0.14f)
    balls.forEachIndexed { i, (dx, dy) ->
        val tone = if (i == 2) p.accent else p.accent.mixWith(Color.Black, 0.08f)
        drawMatteCircle(Offset(c.x + dx * r, c.y + dy * r), r * 0.31f, tone, shade = 0.14f)
    }
    val leaf = p.accent.mixWith(Color.Black, 0.18f)
    drawLeaf(
        c + Offset(r * 0.52f, r * 0.42f),
        r * 0.5f,
        leaf,
        58f + m.sway * 3f,
        0.4f,
        leaf.mixWith(Color.Black, 0.3f).copy(alpha = 0.4f),
        sideVeins = 1,
    )
    val sesame = p.accent2.mixWith(Color.Black, 0.35f).copy(alpha = 0.4f)
    drawCircle(color = sesame, radius = r * 0.022f, center = Offset(c.x - r * 0.08f, c.y - r * 0.2f))
    drawCircle(color = sesame, radius = r * 0.022f, center = Offset(c.x + r * 0.06f, c.y - r * 0.12f))
}

/** 感恩节：南瓜 + 叶。 */
private fun DrawScope.drawPumpkin(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    val pumpkin = p.accent
    drawMatteOval(Offset(c.x - r * 0.84f, c.y - r * 0.48f), Size(r * 1.68f, r * 1.14f), pumpkin.mixWith(Color.Black, 0.08f))
    drawMatteOval(Offset(c.x - r * 0.58f, c.y - r * 0.56f), Size(r * 1.16f, r * 1.26f), pumpkin)
    drawMatteOval(Offset(c.x - r * 0.28f, c.y - r * 0.6f), Size(r * 0.56f, r * 1.32f), pumpkin.mixWith(Color.White, 0.1f))
    val rib = pumpkin.mixWith(Color.Black, 0.24f).copy(alpha = 0.3f)
    drawLine(rib, Offset(c.x - r * 0.29f, c.y - r * 0.54f), Offset(c.x - r * 0.3f, c.y + r * 0.66f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    drawLine(rib, Offset(c.x + r * 0.29f, c.y - r * 0.54f), Offset(c.x + r * 0.3f, c.y + r * 0.66f), strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    drawRoundRect(
        color = p.accent2.mixWith(Color.Black, 0.35f),
        topLeft = Offset(c.x - r * 0.09f, c.y - r * 0.82f),
        size = Size(r * 0.18f, r * 0.3f),
        cornerRadius = CornerRadius(r * 0.05f),
    )
    val leaf = p.accent2
    drawLeaf(
        c + Offset(r * 0.08f, c.y - r * 0.7f),
        r * 0.46f,
        leaf,
        58f + m.sway * 3f,
        0.5f,
        leaf.mixWith(Color.Black, 0.3f).copy(alpha = 0.4f),
        sideVeins = 1,
    )
}

// ───────────────────────── 通用图元 ─────────────────────────

/** 五角星：[points] 瓣，[inner] 是内圈半径占比。 */
internal fun DrawScope.drawStar(
    c: Offset,
    r: Float,
    color: Color,
    points: Int = 5,
    inner: Float = 0.46f,
) {
    val step = PI.toFloat() * 2f / (points * 2)
    val path = Path().apply {
        for (i in 0 until points * 2) {
            val rad = -PI.toFloat() / 2f + i * step
            val reach = if (i % 2 == 0) r else r * inner
            val x = c.x + cos(rad) * reach
            val y = c.y + sin(rad) * reach
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(path, brush = matteBrush(color, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), shade = 0.1f, lift = 0.08f))
}

/** 心：[c] 是心窝，尖端朝下。 */
internal fun DrawScope.drawHeart(c: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(c.x, c.y + r * 0.9f)
        cubicTo(c.x - r * 1.2f, c.y + r * 0.15f, c.x - r * 0.8f, c.y - r * 0.95f, c.x, c.y - r * 0.32f)
        cubicTo(c.x + r * 0.8f, c.y - r * 0.95f, c.x + r * 1.2f, c.y + r * 0.15f, c.x, c.y + r * 0.9f)
        close()
    }
    drawPath(path, brush = matteBrush(color, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), shade = 0.1f, lift = 0.07f))
}

/** 火苗：[c] 是焰底，焰尖朝上，高度 [r]。内焰只提亮一档，不做高光。 */
internal fun DrawScope.drawFlame(c: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(c.x, c.y - r)
        cubicTo(c.x + r * 0.62f, c.y - r * 0.4f, c.x + r * 0.55f, c.y + r * 0.1f, c.x, c.y + r * 0.1f)
        cubicTo(c.x - r * 0.55f, c.y + r * 0.1f, c.x - r * 0.62f, c.y - r * 0.4f, c.x, c.y - r)
        close()
    }
    drawPath(path, brush = matteBrush(color, Offset(c.x - r * 0.6f, c.y - r), Size(r * 1.2f, r * 1.1f), shade = 0.08f, lift = 0.08f))
    val inner = Path().apply {
        moveTo(c.x, c.y - r * 0.55f)
        cubicTo(c.x + r * 0.32f, c.y - r * 0.2f, c.x + r * 0.28f, c.y + r * 0.02f, c.x, c.y + r * 0.02f)
        cubicTo(c.x - r * 0.28f, c.y + r * 0.02f, c.x - r * 0.32f, c.y - r * 0.2f, c.x, c.y - r * 0.55f)
        close()
    }
    drawPath(inner, color = color.mixWith(Color.White, 0.28f).copy(alpha = 0.5f))
}

/** 一段水波：一个 S 形三次曲线，[halfW] 是半宽，[amp] 是起伏幅度。 */
internal fun DrawScope.drawWave(c: Offset, halfW: Float, amp: Float, color: Color, stroke: Float) {
    val path = Path().apply {
        moveTo(c.x - halfW, c.y)
        cubicTo(c.x - halfW * 0.5f, c.y - amp, c.x - halfW * 0.5f, c.y + amp, c.x, c.y)
        cubicTo(c.x + halfW * 0.5f, c.y - amp, c.x + halfW * 0.5f, c.y + amp, c.x + halfW, c.y)
    }
    drawPath(path, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round))
}
