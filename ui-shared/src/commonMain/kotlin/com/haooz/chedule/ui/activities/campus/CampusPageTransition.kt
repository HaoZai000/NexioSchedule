package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.haooz.chedule.ui.activities.main.CampusColors
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.blockTouchPassThrough
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.nexioui.motion.MirroredSnapshotBackdrop
import com.haooz.nexioui.motion.ParallelMorphCoordinator
import com.haooz.nexioui.motion.ParallelMorphSession
import com.haooz.nexioui.motion.TransitionLayerSnapshot
import com.haooz.nexioui.motion.morphClip
import com.haooz.nexioui.motion.morphReopenOnCardTap
import com.haooz.nexioui.motion.morphSnapshotBackground
import com.haooz.nexioui.motion.rememberMorphTransition
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.shape.ContinuousRoundedRectangle

internal val CampusEntryRadius = 16.dp

@Stable
internal class CampusSource(val service: CampusService, val card: TransitionLayerSnapshot) {
    var bounds by mutableStateOf(Rect.Zero)
}

/** 一次校园服务页形变会话的业务数据：服务、源卡与打开时的源卡矩形。 */
@Stable
internal class CampusPagePayload(
    val service: CampusService,
    val source: CampusSource,
    val bounds: Rect,
)

/**
 * 校园页共享背景：整页快照缩放，露出部分用镜像补齐；缩放/模糊由所有并行会话聚合，
 * 快照切换只重组这里，不牵动首页列表。
 */
@Composable
internal fun CampusMorphBackdrop(
    morph: ParallelMorphCoordinator<CampusPagePayload>,
    backgroundColor: Color = CampusColors.colorScheme.surface,
    blurTargetPx: Float = with(LocalDensity.current) { 12.dp.toPx() },
) {
    morph.backgroundSnapshot?.let { snapshot ->
        MirroredSnapshotBackdrop(
            snapshot = snapshot,
            shrink = { morph.backdropScale() },
            modifier = Modifier.fillMaxSize(),
            backgroundColor = backgroundColor,
            blurRadiusPx = { morph.backdropBlur() * blurTargetPx },
        )
    }
}

/**
 * 校园页所有并行形变会话的覆盖层宿主：会话增删只重组这里，不连带重组首页与列表。
 * 退出中的旧会话继续播完，点开的新会话在上层并行展开。
 */
@Composable
internal fun CampusMorphSessionHost(
    morph: ParallelMorphCoordinator<CampusPagePayload>,
    onClickBackgroundCard: (Offset) -> Unit = {},
    content: @Composable (CampusService, onBack: () -> Unit) -> Unit,
) {
    val sessions = morph.sessions
    sessions.forEach { session ->
        key(session.id) {
            CampusSessionOverlay(
                session = session,
                morph = morph,
                onClickBackgroundCard = onClickBackgroundCard,
                content = content,
            )
        }
    }
}

@Composable
private fun CampusSessionOverlay(
    session: ParallelMorphSession<CampusPagePayload>,
    morph: ParallelMorphCoordinator<CampusPagePayload>,
    onClickBackgroundCard: (Offset) -> Unit,
    content: @Composable (CampusService, onBack: () -> Unit) -> Unit,
) {
    val data = session.payload
    val size = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val blurTarget = with(density) { 12.dp.toPx() }
    val rect = data.bounds
    val transition = rememberMorphTransition(
        cardLeft = rect.left,
        cardTop = rect.top,
        cardWidth = rect.width,
        cardHeight = rect.height,
        screenWidth = size.width.toFloat(),
        screenHeight = size.height.toFloat(),
        screenCornerRadius = rememberScreenCornerRadiiPx(),
        startCornerRadiusDp = CampusEntryRadius.value,
        onBackStart = { morph.onExitStart(session) },
        onBack = { morph.onExitFinished(session) },
        onReopen = { morph.onReopen(session) },
        autoStart = true,
        autoStartSignal = { session.started },
        predictiveBackEnabled = { PredictiveBackSettings.enabled },
        sourceScale = { morph.otherBackdropScale(session) },
    )
    // 形变包装每帧是新建实例，内部 state 稳定；交给协调器时按 state 判等，避免自触发重组。
    // 漏掉这一步，backdropScale()/backdropBlur() 就一直读到默认值 1/0，背景不会缩放/模糊。
    SideEffect { session.attachMorph(transition) }
    val dim = if (isAppDarkTheme()) Color(0xFF2C2C2C) else Color.Black
    Box(
        Modifier.fillMaxSize()
            // 退出中的旧页落回共享背景时会变成模糊卡片：叠其他会话的共享模糊，清晰度连续。
            .graphicsLayer {
                val radius = if (session.exiting) morph.otherBackdropBlur(session) * blurTarget else 0f
                renderEffect = if (radius > 0.01f && isRenderEffectSupported()) {
                    BlurEffect(null, radius, radius, TileMode.Clamp)
                } else null
            }
            // 收起途中点源卡按该覆盖层实际的源卡缩放判命中（与形变几何同源）；
            // 点区外交给宿主按共享背景缩放反算首页坐标，打开下层入口。
            .morphReopenOnCardTap(
                transition,
                hitTest = { position ->
                    val scale = morph.otherBackdropScale(session).coerceIn(0.01f, 1f)
                    val centerX = size.width * 0.5f
                    val centerY = size.height * 0.5f
                    val pageX = centerX + (position.x - centerX) / scale
                    val pageY = centerY + (position.y - centerY) / scale
                    rect.contains(Offset(pageX, pageY))
                },
                onMiss = { tap -> if (session.exiting) onClickBackgroundCard(tap) },
            )
            .blockTouchPassThrough()
            .drawBehind { drawRect(dim, alpha = transition.state.value.bgAlpha) },
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val frame = transition.state.value
                transformOrigin = TransformOrigin(frame.anchorX, 0.5f)
                scaleX = frame.scale
                scaleY = frame.scale
                translationX = frame.translationX
                translationY = frame.translationY
            }.morphClip(transition).morphSnapshotBackground(
                transition,
                data.source.card,
                NexioTheme.colorScheme.surface,
                ContinuousRoundedRectangle(CampusEntryRadius),
                sourceBackground = CampusColors.colorScheme.surfaceContainer,
            ),
        ) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = transition.state.value.contentAlpha }) {
                content(data.service) { transition.close() }
            }
        }
    }
}
