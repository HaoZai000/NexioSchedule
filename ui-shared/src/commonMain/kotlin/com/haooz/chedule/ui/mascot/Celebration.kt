package com.haooz.chedule.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.haooz.chedule.i18n.MascotStr
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.softglass.shape.ContinuousRoundedRectangle

// 每次触发只创建一条时钟，粒子的位置由进度直接求值，退出页面时随组合一起取消。
@Composable
internal fun Celebration(
    origin: Offset?, year: Int?, scene: Outfit = Outfit.Party, actorSize: Dp = 120.dp,
    start: ShowStart = ShowStart(scene), onEnd: () -> Unit,
) {
    val clock = remember { Animatable(0f) }
    val done by rememberUpdatedState(onEnd)
    LaunchedEffect(Unit) {
        clock.animateTo(1f, tween(scene.durationMs() + if (origin == null) 290 else 0, easing = LinearEasing))
        done()
    }
    var highFive by remember { mutableFloatStateOf(-1f) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val midpoint = Offset(constraints.maxWidth / 2f, constraints.maxHeight / 2f)
        val stageHeight = minOf(maxHeight * .927f, maxWidth * .55f, 204.dp)
        // 单独录制粒子层。击掌热区随演员的位置和大小移动，不触发布局重排。
        Canvas(Modifier.fillMaxSize().graphicsLayer { }) {
            performance(scene, clock.value, origin, actorSize.toPx(), year, highFive, start)
        }
        val label = MascotStr.highFive()
        Box(Modifier.size(48.dp).graphicsLayer {
            val frame = showFrame(scene, clock.value, midpoint, stageHeight.toPx(), origin, actorSize.toPx(), start.warp)
            translationX = frame.at.x - size.width * .5f
            translationY = frame.at.y - size.height * .5f
            scaleX = (frame.side * .923f / size.width).coerceAtLeast(1f)
            scaleY = scaleX
        }.semantics { contentDescription = label }
            .clickable(interactionSource = null, indication = null, onClickLabel = label) { highFive = clock.value })
        if (year != null && scene == Outfit.Party) {
            val compact = origin == null || maxHeight < stageHeight * 1.7f
            val card = minOf(maxWidth * .182f, stageHeight * .203f, 44.dp)
            val offset = if (compact) maxHeight * .5f - card * .79f
                else -(maxHeight * .16f) + stageHeight * .493f
            YearCards(year, card, Modifier.align(Alignment.Center).offset(y = offset)) { clock.value }
        }
    }
}

@Composable
private fun YearCards(year: Int, card: Dp, modifier: Modifier, progress: () -> Float) {
    val paint = remember {
        Brush.verticalGradient(listOf(Color(0xff779fff), Color(0xff416bd0), Color(0xff3456ad)))
    }
    val cardShape = remember(card) { ContinuousRoundedRectangle(card * .243f) }
    val fontSize = with(LocalDensity.current) { (card * .692f).toSp() }
    Row(modifier.clearAndSetSemantics { contentDescription = year.toString() }, horizontalArrangement = Arrangement.spacedBy(card * .144f)) {
        year.toString().forEachIndexed { i, digit ->
            Box(Modifier.size(card, card * 1.188f).graphicsLayer {
                val t = progress()
                val f = t.ease(.239f + i * .047f, .402f + i * .047f)
                val settle = t.pulse(.373f + i * .047f, .418f + i * .047f, .497f + i * .047f)
                val out = t.ease(.789f + i * .012f, .902f + i * .012f)
                alpha = f * (1f - out)
                rotationY = (1f - f) * 77f
                rotationZ = (i - 1.5f) * (2.4f + (1f - f) * 5f - settle)
                scaleX = 1f + .047f * settle - .14f * out
                scaleY = 1f - .069f * settle - .14f * out
                translationY = size.height * ((1f - f) * .507f - .138f * out + .04f * settle)
            }.background(paint, cardShape).drawWithContent {
                drawContent()
                val f = progress().section(.482f + i * .033f, .601f + i * .033f)
                if (f > 0f && f < 1f) {
                    val at = Offset(size.width * (.11f + .78f * f), size.height * .11f)
                    sparkle(at, size.width * .135f * f.arc(0f, 1f), honey)
                }
            }, contentAlignment = Alignment.Center) {
                Text(digit.toString(), color = Color.White, fontSize = fontSize, lineHeight = fontSize,
                    fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}
