package com.haooz.chedule.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.chedule.ui.components.softGlassBackdrop
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.continuousBorder
import com.haooz.softglass.shape.addContinuousRoundRect

internal fun countdownPose(seconds: Int, t: Float): SmallPose? {
    if (seconds !in 1..10 || t >= 1f) return null
    val accent = if (seconds <= 3) 1f else .542f
    val dir = if (seconds % 2 == 0) -1 else 1
    val hop = t.arc(.162f, .648f)
    val settle = t.pulse(.618f, .708f, .856f)
    return SmallPose(
        gaze = dir * .418f * hop, gazeY = -.507f * hop,
        tilt = dir * 8f * hop, squash = accent * (.115f * t.pulse(0f, .11f, .181f) - .068f * hop + .108f * settle),
        lift = accent * .117f * hop, sway = -dir * 9f * t.pulse(.24f, .53f, .852f),
        mood = when {
            seconds <= 3 && hop > .242f -> Mood.Stars
            seconds % 2 == 0 && hop > .49f -> Mood.Wink
            else -> Mood.Awake
        }, t = t, shine = hop,
    )
}

private object BadgeArt {
    val envelope = Path().apply {
        addContinuousRoundRect(.586f, .401f, .056f)
        translate(Offset(-.293f, -.198f))
    }
}

@Composable
internal fun NoticeBadge(modifier: Modifier, motion: Boolean) {
    val delivery = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(motion) {
        if (motion && delivery.value < 1f) delivery.animateTo(1f, tween(713, easing = LinearEasing))
        else delivery.snapTo(1f)
    }
    Canvas(modifier.size(19.dp)) {
        val t = delivery.value
        val open = t.ease(0f, .486f) + .079f * t.pulse(.334f, .541f, .741f)
        if (open > 0f) {
            translate(center.x, center.y - size.height * .156f * t.arc(.05f, .561f)) {
                scale(open * size.width, open * size.height, Offset.Zero) {
                    drawCircle(Color(0xff3f62bd), .5f, Offset.Zero)
                    rotate(-19f * t.pulse(0f, .326f, .517f) + 9f * t.pulse(.478f, .627f, .852f), Offset.Zero) {
                        drawPath(BadgeArt.envelope, Color.White)
                        for (i in -1..1 step 2) drawLine(ink, Offset(i * .262f, -.126f),
                            Offset(0f, .035f), .041f, StrokeCap.Round)
                        drawCircle(honey, .076f, Offset(0f, .043f))
                    }
                    sparkle(Offset(.396f, -.424f), .237f * t.pulse(.344f, .633f, .989f), seaGold)
                }
            }
        }
    }
}

internal class SpeechGlass(val backdrop: GlassBackdrop, val style: SoftGlassStyle)

@Composable
internal fun SpeechPill(
    text: String,
    glass: SpeechGlass?,
    modifier: Modifier = Modifier,
    redraw: () -> Unit = {},
    onTap: (() -> Unit)? = null,
) {
    val colors = NexioTheme.colorScheme
    val surface = if (glass == null) Modifier.background(colors.surface, ContinuousCapsule) else {
        Modifier.softGlassBackdrop(glass.backdrop, ContinuousCapsule, glass.style, radiusPx = null, redraw = redraw)
            // 深色壁纸和课程文字可能正好在台词下方，给字面留一层随主题变化的衬色。
            .background(colors.surface.copy(alpha = .53f), ContinuousCapsule)
    }
    Box(
        modifier = modifier.widthIn(min = 68.dp).heightIn(min = 42.dp)
            .then(surface)
            .continuousBorder(1.dp, colors.onSurface.copy(alpha = .10f), ContinuousCapsule)
            .then(if (onTap == null) Modifier else Modifier.clickable(
                interactionSource = null, indication = null, onClick = onTap,
            ))
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 14.sp, textAlign = TextAlign.Center, color = colors.onSurface,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
}

@Composable
internal fun MascotBubble(
    center: Offset, side: Dp, text: String?, motion: Boolean, tick: State<Float>,
    glass: SpeechGlass?, onTap: () -> Unit,
) {
    val reveal = remember { Animatable(0f) }
    var last by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(text, motion) {
        if (text != null) last = text
        val goal = if (text == null) 0f else 1f
        if (!motion) reveal.snapTo(goal)
        else if (goal != reveal.value) reveal.animateTo(goal, tween(if (text == null) 146 else 262))
        if (text == null) last = null
    }
    val shown = text ?: last ?: return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val anchor = Modifier.widthIn(max = minOf((maxWidth - 16.dp).coerceAtLeast(0.dp), 286.dp))
            .graphicsLayer {
                // 以靠近小奈的角为轴打开。靠边时也从说话的位置生长，避免测量后跳一帧。
                val margin = 8.dp.toPx()
                val x = (center.x - 28.dp.toPx()).coerceIn(margin, (width - margin - size.width).coerceAtLeast(margin))
                val gap = side.toPx() / 2f + 4.dp.toPx()
                val below = center.y + gap + size.height <= height - margin
                val y = if (below) center.y + gap else (center.y - gap - size.height).coerceAtLeast(margin)
                val f = reveal.value
                transformOrigin = TransformOrigin(((center.x - x) / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f),
                    if (below) 0f else 1f)
                alpha = f
                translationX = x
                translationY = y + (if (below) -1 else 1) * 5.dp.toPx() * (1 - f)
                scaleX = .865f + .135f * f + .033f * tick.value.pulse(.08f, .337f, .594f)
                scaleY = .798f + .202f * f + .024f * f.pulse(.31f, .787f, 1f)
            }
        SpeechPill(shown, glass, anchor, redraw = { reveal.value; tick.value },
            onTap = if (text != null) onTap else null)
    }
}
