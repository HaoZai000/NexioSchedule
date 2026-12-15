package com.haooz.chedule.ui.activities.campus

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.haooz.nexioui.motion.morphReopenOnCardTap
import com.haooz.nexioui.motion.MirroredSnapshotBackdrop
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.activities.main.CampusColors
import com.haooz.nexioui.motion.TransitionLayerSnapshot
import com.haooz.chedule.ui.utils.blockTouchPassThrough
import com.haooz.nexioui.motion.freezeSource
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.nexioui.motion.morphSnapshotBackground
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.nexioui.motion.morphClip
import com.haooz.nexioui.motion.rememberMorphTransition
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.shape.ContinuousRoundedRectangle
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
    onBackgroundCaptured: () -> Unit = {},
    homeBackground: Color = NexioTheme.colorScheme.surface,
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
        // 快照冻结后才解除源排除；等待录制期间若因 pageKey 变化被取消，排除保持，
        // 下一次录制的整页背景仍不会把源卡录进去
        try {
            snapshot.freezeSource()
            background = snapshot
        } finally {
            onBackgroundCaptured()
        }
        withFrameNanos { }
        if (!closing) started = true
    }
    val blurTarget = with(LocalDensity.current) { 12.dp.toPx() }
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
        onReopen = { closing = false },
        autoStart = started,
        predictiveBackEnabled = { PredictiveBackSettings.enabled },
    )
    // 背景缩放/模糊由 morph 自己驱动（含续开、打断），这里只取当前值。
    background?.let {
        MirroredSnapshotBackdrop(
            snapshot = it,
            shrink = { morph.backgroundScale.value },
            backgroundColor = homeBackground,
            blurRadiusPx = { morph.backgroundBlur.value * blurTarget },
        )
    }
    val dim = if (isAppDarkTheme()) Color(0xFF2C2C2C) else Color.Black
    Box(Modifier.fillMaxSize().morphReopenOnCardTap(morph).blockTouchPassThrough().drawBehind {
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
            }.morphClip(morph).morphSnapshotBackground(
                morph, source.card, NexioTheme.colorScheme.surface, ContinuousRoundedRectangle(CampusEntryRadius),
                sourceBackground = CampusColors.colorScheme.surfaceContainer,
            ),
        ) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = morph.state.value.contentAlpha }) {
                content(source.service) { morph.close() }
            }
        }
    }
}
