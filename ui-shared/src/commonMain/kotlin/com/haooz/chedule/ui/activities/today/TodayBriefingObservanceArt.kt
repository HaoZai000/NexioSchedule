package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
        BriefingDecor.DOUBLE_ELEVEN -> rotate(m.sway * 5f, c - Offset(0f, .7f * r)) {
            drawDoubleEleven(c, r, p, m)
        }
        BriefingDecor.HALLOWEEN -> drawAutumnPumpkin(c, r, p, m, lit = true)
        BriefingDecor.WOMENS_DAY -> drawWomensDay(c, r, p, m)
        BriefingDecor.NURSES_DAY -> drawNursesDay(c, r, p, m)
        BriefingDecor.CPC_FOUNDING_DAY -> drawCpcFounding(c, r, p, m)
        BriefingDecor.ARMY_DAY -> drawArmyDay(c, r, p, m)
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
        BriefingDecor.THANKSGIVING -> drawAutumnPumpkin(c, r, p, m, lit = false)
        else -> Unit
    }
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
