package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.cos
import kotlin.math.sin

// 路径和光晕按单位尺寸缓存。同一帧里不同半径的光点只需要变换画布。
private object Light {
    val glint = Path().apply {
        moveTo(0f, -1f)
        cubicTo(.1f, -.26f, .16f, -.14f, .77f, 0f)
        cubicTo(.16f, .12f, .1f, .26f, 0f, 1f)
        cubicTo(-.1f, .26f, -.16f, .12f, -.77f, 0f)
        cubicTo(-.16f, -.14f, -.1f, -.26f, 0f, -1f)
        close()
    }
    private fun glow(tint: Color) = Brush.radialGradient(
        0f to tint.copy(alpha = .54f), .42f to tint.copy(alpha = .22f), 1f to tint.copy(alpha = 0f),
        center = Offset.Zero, radius = 1f,
    )
    val gold = glow(Color(0xffffcd67))
    val pearl = glow(Color(0xffe8fbff))
    val lilac = glow(Color(0xffaa84ff))
    val pink = glow(Color(0xffff85aa))
    val blue = glow(Color(0xff76d5ff))

    fun glowFor(color: Color) = when {
        color.red > .89f && color.blue > .9f -> pearl
        color.red > .89f && color.blue > .5f -> pink
        color.red > .89f -> gold
        color.red > .5f && color.green < .7f -> lilac
        else -> blue
    }
}

internal fun DrawScope.sparkle(at: Offset, r: Float, color: Color) {
    if (r <= 0f || color.alpha <= 0f) return
    translate(at.x, at.y) {
        scale(r, r, Offset.Zero) {
            drawPath(Light.glint, color)
            drawCircle(Color.White, .125f, Offset.Zero, alpha = color.alpha * .92f)
        }
    }
}

internal fun DrawScope.halo(at: Offset, r: Float, color: Color, strength: Float = 1f) {
    if (r <= 0f || strength <= 0f) return
    translate(at.x, at.y) {
        scale(r, r, Offset.Zero) {
            drawCircle(Light.glowFor(color), 1f, Offset.Zero, alpha = strength * color.alpha)
        }
    }
}

// 按同一轨迹往回取样，拖尾沿速度方向收细。小段的接缝留在后方。
internal inline fun DrawScope.ribbon(
    t: Float, length: Float, width: Float, color: Color, steps: Int = 10,
    sample: (Float) -> Offset,
) {
    if (width <= 0f || t <= 0f || color.alpha <= 0f) return
    var back = sample((t - length).coerceAtLeast(0f))
    for (i in 1..steps) {
        val u = i.toFloat() / steps
        val front = sample((t - length * (1f - u)).coerceAtLeast(0f))
        drawLine(color, back, front, width * u, StrokeCap.Round, alpha = u * u)
        back = front
    }
}

internal fun radial(angle: Float) = Offset(cos(angle), sin(angle))
