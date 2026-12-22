package io.github.alexzhirkevich.compottie

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import io.github.alexzhirkevich.compottie.dynamic.LottieDynamicProperties

/**
 * 鸿蒙端兜底（上游无 ohos 变体）：只提供引导用到的 API，占位不播放，按 modifier 占住布局。
 */
class LottieComposition

sealed interface LottieCompositionSpec {
    class JsonString(val json: String) : LottieCompositionSpec
}

private object EmptyLottiePainter : Painter() {
    override val intrinsicSize: Size = Size.Zero
    override fun DrawScope.onDraw() = Unit
}

@Composable
fun rememberLottieComposition(spec: LottieCompositionSpec): State<LottieComposition?> =
    remember(spec) { mutableStateOf(null) }

@Composable
fun rememberLottiePainter(
    composition: LottieComposition?,
    dynamicProperties: LottieDynamicProperties? = null,
    isPlaying: Boolean = true,
    restartOnPlay: Boolean = true,
    iterations: Int = 1,
    useCompositionFrameRate: Boolean = false,
    clipToCompositionBounds: Boolean = true,
): Painter = EmptyLottiePainter

@Composable
fun Lottie(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
) {
    Box(modifier)
}
