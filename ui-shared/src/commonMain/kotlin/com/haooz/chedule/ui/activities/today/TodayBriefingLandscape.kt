package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.haooz.chedule.ui.activities.today.BriefingDecor.*
import kotlin.math.PI
import kotlin.math.sin

/** 远景只占插画区，水面、云层和山脊始终先于主体绘制。 */
internal fun DrawScope.drawDecorLandscape(
    decor: BriefingDecor,
    c: Offset,
    r: Float,
    p: DecorPalette,
    m: DecorMotion,
) {
    val end = size.width
    val left = c.x - r * 1.12f
    val span = end - left
    val floor = c.y + r * .96f
    val ink = p.accent.mixWith(p.wash, .35f)
    when (decor) {
        NEW_YEAR, NEW_YEARS_EVE, NATIONAL_DAY -> {
            // 屋顶高低错落，窗灯逐段亮起。跨年夜用蓝紫天幕下的冷色剪影。
            val skyline = p.wash.mixWith(Color.Black, .27f)
            val blocks = 8
            val step = span / blocks
            repeat(blocks) { i ->
                val roof = floor - r * (.12f + (i * 7 % 5) * .073f)
                val x = left + i * step
                drawRect(skyline.copy(alpha = .13f), Offset(x, roof), Size(step, size.height - roof))
                if (i % 3 != 0) {
                    val lit = sin((m.progress2 + i * .23f) * 2f * PI.toFloat())
                    drawCircle(p.accent2.copy(alpha = .42f + .22f * lit), r * .035f, Offset(x + step * .5f, roof + r * .1f))
                }
            }
        }
        DRAGON_BOAT, QINGMING, TERM_YUSHUI, TERM_GUYU, TERM_LIXIA, TERM_BAILU,
        ZHONGYUAN, SHANGSI -> {
            repeat(4) { i ->
                val u = (m.progress2 + i * .38f) % 1f
                val x = left + span * (.23f + (i * .37f) % .56f)
                val width = r * (.16f + u * .55f)
                drawOval(
                    ink.copy(alpha = .44f * loopEnvelope(u)),
                    Offset(x - width * .5f, floor - r * (.08f + .11f * (i % 3))),
                    Size(width, width * .22f),
                    style = Stroke(r * .025f),
                )
            }
        }
        TERM_XIAOHAN, TERM_DAHAN, TERM_XIAOXUE, TERM_DAXUE, TERM_LIDONG, TERM_DONGZHI,
        CHRISTMAS, HANYI -> {
            val snow = p.overlay.mixWith(p.accent, .24f)
            drawHill(left, span, floor, r * .36f, snow.copy(alpha = .26f))
            repeat(6) { i ->
                val t = (m.progress2 + i * .31f) % 1f
                val x = left + span * (.09f + (i * .57f) % .83f) + m.sway * r * .11f
                drawCircle(snow.copy(alpha = loopEnvelope(t) * .82f), r * (.033f + i % 3 * .013f),
                    Offset(x, c.y + (t * 2.24f - 1.18f) * r))
            }
        }
        LUNAR_EVE, SPRING_FESTIVAL, LANTERN, MID_AUTUMN, QIXI, XIAYUAN, HALLOWEEN,
        TERM_QIUFEN -> {
            repeat(4) { i ->
                val t = (m.progress2 + i * .37f) % 1f
                val x = left + span * (.13f + (i * .39f) % .8f)
                val y = c.y - r * (.71f + (i * .29f) % .34f + .11f * t)
                drawSparkle(Offset(x, y), r * (.05f + .06f * loopEnvelope(t)), p.accent2.copy(alpha = .8f * loopEnvelope(t)))
            }
            drawCloud(Offset(c.x + r * (.5f + m.sway * .09f), floor), r * .49f, p.overlay, .37f)
        }
        TERM_LICHUN, TERM_CHUNFEN, TERM_XIAOMAN, TERM_MANGZHONG, TERM_XIAZHI,
        TERM_LIQIU, TERM_HANLU, TERM_SHUANGJIANG, DOUBLE_NINTH, TREE_PLANTING_DAY,
        CHILDRENS_DAY, HANSHI, THANKSGIVING, WOMENS_DAY, MOTHERS_DAY -> {
            drawHill(left, span, floor, r * .68f, ink.copy(alpha = .12f))
            drawHill(left + span * .14f, span * .86f, floor + r * .12f, r * .42f, p.accent2.copy(alpha = .2f))
            val root = Offset(c.x + .84f * r, floor + .06f * r)
            drawLeaf(root, .32f * r, ink.copy(alpha = .42f), -48f + m.sway * 7f, .34f)
            drawLeaf(root, .44f * r, ink.copy(alpha = .3f), -8f + m.sway * 5f, .32f)
        }
        TERM_JINGZHE, TERM_XIAOSHU, TERM_DASHU, TERM_CHUSHU, YOUTH_DAY, CPC_FOUNDING_DAY,
        ARMY_DAY, APRIL_FOOLS_DAY -> {
            val x = c.x + .5f * r
            drawCloud(Offset(x + m.sway * .12f * r, c.y - .74f * r), r * .46f, p.overlay, .6f)
        }
        // 纪念日和静物只保留克制的接地阴影。
        HOLIDAY, LABA, LABOR_DAY, TEACHERS_DAY, VALENTINES_DAY, FATHERS_DAY,
        XIAONIAN, LONGTAITOU, DOUBLE_ELEVEN, NURSES_DAY, FIRE_SAFETY_DAY, MARTYRS_DAY,
        NATIONAL_MEMORIAL_DAY, WORLD_BOOK_DAY, MUSEUM_DAY -> {
            drawOval(ink.copy(alpha = .14f), Offset(c.x - .77f * r, floor - .08f * r), Size(1.54f * r, .15f * r))
        }
    }
}

private fun DrawScope.drawHill(left: Float, width: Float, y: Float, h: Float, color: Color) {
    drawPath(Path().apply {
        moveTo(left, size.height)
        cubicTo(left + width * .18f, y - h, left + width * .42f, y + h, left + width, y - h * .5f)
        lineTo(left + width, size.height)
        close()
    }, color)
}
