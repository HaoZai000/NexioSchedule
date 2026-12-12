package com.haooz.chedule.ui.activities.campus

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.haooz.chedule.ui.utils.MirroredSnapshotBackdrop
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.TransitionLayerImage
import com.haooz.chedule.ui.utils.TransitionLayerSnapshot
import com.haooz.chedule.ui.utils.blockTouchPassThrough
import com.haooz.chedule.ui.utils.freezeSource
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.nexioui.motion.MORPH_BACKGROUND_SCALE_EXIT_MILLIS
import com.haooz.nexioui.motion.MORPH_BACKGROUND_SCALE_OPEN_MILLIS
import com.haooz.nexioui.motion.MORPH_BACKGROUND_SHRINK
import com.haooz.nexioui.motion.MORPH_EXIT_BLUR_MILLIS
import com.haooz.nexioui.motion.MORPH_OPEN_MILLIS
import com.haooz.nexioui.motion.OobeCubicOutEasing
import com.haooz.nexioui.motion.OobeQuartOutEasing
import com.haooz.nexioui.motion.morphClip
import com.haooz.nexioui.motion.rememberMorphTransition
import com.haooz.nexioui.theme.NexioTheme
import kotlinx.coroutines.CompletableDeferred

internal val CampusEntryRadius = 16.dp

internal class CampusSource(val service: CampusService, val card: TransitionLayerSnapshot) {
    var bounds by mutableStateOf(Rect.Zero)
}

@Composable
internal fun CampusPageTransition(
    source: CampusSource?,
    pageKey: Any,
    onClosed: () -> Unit,
    home: @Composable () -> Unit,
    content: @Composable (CampusService, onBack: () -> Unit) -> Unit,
) {
    val size = LocalWindowInfo.current.containerSize
    val pageLayer = rememberGraphicsLayer()
    // 隐藏被点中的入口后再录整页。考试预览或窗口变化时更新底图，不重播形变。
    val recorded = remember(source, pageKey, size) { CompletableDeferred<Unit>() }
    var background by remember(source, pageKey, size) { mutableStateOf<TransitionLayerSnapshot?>(null) }
    Box(Modifier.fillMaxSize().then(if (source == null) Modifier else Modifier.clearAndSetSemantics {})
        .drawWithContent {
            if (source == null) {
                drawContent()
            } else if (background == null) {
                if (!recorded.isCompleted) {
                    pageLayer.record { this@drawWithContent.drawContent() }
                    recorded.complete(Unit)
                }
                drawLayer(pageLayer)
            }
        },
    ) { home() }
    if (source == null) return

    var started by remember(source) { mutableStateOf(false) }
    var closing by remember(source) { mutableStateOf(false) }
    LaunchedEffect(recorded) {
        recorded.await()
        val snapshot = TransitionLayerSnapshot(pageLayer)
        snapshot.freezeSource()
        background = snapshot
        withFrameNanos { }
        if (!closing) started = true
    }
    val expanded = started && !closing
    val shrink by animateFloatAsState(
        if (expanded) MORPH_BACKGROUND_SHRINK else 1f,
        if (expanded) tween(MORPH_BACKGROUND_SCALE_OPEN_MILLIS, easing = OobeQuartOutEasing)
        else tween(MORPH_BACKGROUND_SCALE_EXIT_MILLIS, easing = OobeCubicOutEasing),
    )
    val blur by animateFloatAsState(
        if (expanded) with(LocalDensity.current) { 12.dp.toPx() } else 0f,
        if (expanded) tween(MORPH_OPEN_MILLIS, easing = OobeQuartOutEasing)
        else tween(MORPH_EXIT_BLUR_MILLIS, easing = OobeCubicOutEasing),
    )
    background?.let {
        MirroredSnapshotBackdrop(
            snapshot = it,
            shrink = { shrink },
            backgroundColor = NexioTheme.colorScheme.surface,
            blurRadiusPx = { blur },
        )
    }
    val rect = source.bounds
    val morph = rememberMorphTransition(
        cardLeft = rect.left,
        cardTop = rect.top,
        cardWidth = rect.width,
        cardHeight = rect.height,
        screenWidth = size.width.toFloat(),
        screenHeight = size.height.toFloat(),
        screenCornerRadius = rememberScreenCornerRadiiPx(),
        startCornerRadiusDp = CampusEntryRadius.value,
        onBackStart = { closing = true },
        onBack = onClosed,
        autoStart = started,
        predictiveBackEnabled = { PredictiveBackSettings.enabled },
    )
    val dim = if (isAppDarkTheme()) Color(0xFF2C2C2C) else Color.Black
    Box(Modifier.fillMaxSize().blockTouchPassThrough().drawBehind {
        drawRect(dim, alpha = morph.state.value.bgAlpha)
    }) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val frame = morph.state.value
                transformOrigin = TransformOrigin(frame.anchorX, 0.5f)
                scaleX = frame.scale
                scaleY = frame.scale
                translationX = frame.translationX
                translationY = frame.translationY
            }.morphClip(morph).background(NexioTheme.colorScheme.surface),
        ) {
            TransitionLayerImage(
                snapshot = source.card,
                modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = morph.state.value.snapshotAlpha },
                contentScale = ContentScale.FillWidth,
                alignment = Alignment.TopStart,
            )
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = morph.state.value.contentAlpha }) {
                content(source.service) { morph.close() }
            }
        }
    }
}
