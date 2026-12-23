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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.nexioui.motion.ParallelMorphCoordinator
import com.haooz.nexioui.motion.ParallelMorphSession
import com.haooz.nexioui.motion.TransitionLayerSnapshot
import com.haooz.nexioui.motion.morphPage
import com.haooz.nexioui.motion.MorphExitFreeze
import com.haooz.nexioui.motion.morphSnapshotBackground
import com.haooz.nexioui.motion.rememberMorphTransition
import com.haooz.nexioui.motion.MORPH_BACKGROUND_DIM_LIGHT_CARD
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.melt.GlassMeltGroup
import com.haooz.softglass.shape.ContinuousRoundedRectangle

internal val CampusEntryRadius = 20.dp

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
 * 校园页所有并行形变会话的覆盖层宿主：会话增删只重组这里，不连带重组首页与列表。
 * 退出中的旧会话继续播完，点开的新会话在上层并行展开。
 */
@Composable
internal fun CampusMorphSessionHost(
    morph: ParallelMorphCoordinator<CampusPagePayload>,
    content: @Composable (CampusService, onBack: () -> Unit) -> Unit,
) {
    val sessions = morph.sessions
    sessions.forEach { session ->
        key(session.id) {
            GlassMeltGroup(modifier = Modifier.fillMaxSize()) {
                CampusSessionOverlay(
                    session = session,
                    morph = morph,
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun CampusSessionOverlay(
    session: ParallelMorphSession<CampusPagePayload>,
    morph: ParallelMorphCoordinator<CampusPagePayload>,
    content: @Composable (CampusService, onBack: () -> Unit) -> Unit,
) {
    val data = session.payload
    val size = LocalWindowInfo.current.containerSize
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
        autoStart = true,
        autoStartSignal = { session.started },
        predictiveBackEnabled = { PredictiveBackSettings.enabled },
        sourceScale = { morph.otherBackdropScale(session) },
        sourceIds = session.sourceIds,
        sourceBounds = { data.source.bounds.takeIf { !it.isEmpty } ?: rect },
    )
    // 形变包装每帧是新建实例，内部 state 稳定；交给协调器时按 state 判等，避免自触发重组。
    // 漏掉这一步，backdropScale()/backdropBlur() 就一直读到默认值 1/0，背景不会缩放/模糊。
    SideEffect { session.attachMorph(transition) }
    Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize()
                    .morphPage(transition, dimLightMax = MORPH_BACKGROUND_DIM_LIGHT_CARD)
                    .morphSnapshotBackground(
                    transition,
                    data.source.card,
                    NexioTheme.colorScheme.surface,
                    ContinuousRoundedRectangle(CampusEntryRadius),
                ),
            ) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = transition.state.value.contentAlpha }) {
                    // 退出动画期间页面内容冻结为静态绘制层，触摸原生落到下层校园首页
                    MorphExitFreeze(transition, Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize()) {
                            content(data.service) { transition.close() }
                        }
                    }
                }
            }
        }
}
