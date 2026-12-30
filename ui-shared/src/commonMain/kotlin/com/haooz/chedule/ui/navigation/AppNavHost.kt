package com.haooz.chedule.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.nexioui.navstack.NavStackDirection
import com.haooz.nexioui.navstack.NavTransitionConfig
import com.haooz.nexioui.navstack.NavTransitionState
import com.haooz.nexioui.navstack.NexioNavStack
import com.haooz.nexioui.navstack.skipDrawWhen

/**
 * 把业务侧的 [AppRouter] 接到 NexioUI 的通用页面栈转场（[NexioNavStack]）上。
 *
 * 转场本体 —— 整栈常驻组合、横移 + 视差、黑幕压暗、转场中圆角裁剪、预测性返回跟手、
 * 打断续播、每层 saveable 状态均由库处理。宿主负责路由映射、物理圆角、返回开关与退场收尾。
 *
 * @param mainTransition 主界面首层进度，视差由宿主施加。
 * @param transitionState 外置栈顶进度，鸿蒙 / iOS 原生宿主逐帧读取。
 */
@Composable
fun AppNavHost(
    router: AppRouter,
    mainTransition: NavTransitionState,
    modifier: Modifier = Modifier,
    onOverlayActivityChanged: ((Boolean) -> Unit)? = null,
    transitionState: NavTransitionState? = null,
    content: @Composable (layerKey: String, AppRoute) -> Unit,
) {
    DisposableEffect(router) {
        onDispose { router.updateOverlayRendered(false) }
    }
    val progress = transitionState ?: rememberNavTransitionState(1f)
    val renderedDepth = remember { mutableIntStateOf(0) }
    val current = router.current
    // 嵌套返回时主界面进度始终为 1。仅在退场层仍挂载时保留下层页面，避免复位帧把旧页移回屏内。
    val returning = if (current != null && router.lastDirection == NavDirection.Pop &&
        renderedDepth.intValue > router.depth
    ) {
        key(router.depth, current) { rememberGraphicsLayer() }
    } else null
    val handoff = if (returning == null) Modifier else Modifier.drawWithContent {
        if (renderedDepth.intValue > router.depth && progress.value >= 1f && returning.size != IntSize.Zero) {
            drawLayer(returning)
        } else {
            drawContent()
        }
    }

    NexioNavStack(
        routes = router.routes,
        current = current,
        direction = when (router.lastDirection) {
            NavDirection.Push -> NavStackDirection.Push
            NavDirection.Pop -> NavStackDirection.Pop
        },
        lastPopped = router.lastPopped,
        routeKey = { it.id },
        mainTransition = mainTransition,
        // 最后一页离屏后，栈顶进度会复位到 1。底层已归位时禁止旧页再画一帧。
        modifier = modifier.skipDrawWhen { !router.hasOverlay && mainTransition.value <= 0f }.then(handoff),
        transitionState = progress,
        // 转场中栈顶裁成屏幕圆角卡片；实测值来自各平台 actual，读不到退 20dp。
        screenCornerRadii = rememberScreenCornerRadiiPx(),
        config = NavTransitionConfig.Default,
        onOverlayActivityChanged = { rendered ->
            router.updateOverlayRendered(rendered)
            onOverlayActivityChanged?.invoke(rendered)
        },
        onBack = { router.popBack() },
        predictiveBackEnabled = { PredictiveBackSettings.enabled },
    ) { layerKey, route ->
        DisposableEffect(layerKey) {
            renderedDepth.intValue++
            onDispose { renderedDepth.intValue-- }
        }
        // 在页面自身坐标系录制，不带栈的视差和黑幕。同名路由只有紧邻栈顶的一层会绘制。
        val capture = if (returning != null && route == current) Modifier.drawWithContent {
            returning.record { this@drawWithContent.drawContent() }
            drawLayer(returning)
        } else Modifier
        Box(Modifier.fillMaxSize().then(capture)) { content(layerKey, route) }
    }
}
