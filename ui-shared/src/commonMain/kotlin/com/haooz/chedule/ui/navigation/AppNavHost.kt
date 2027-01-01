package com.haooz.chedule.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.nexioui.navstack.NavStackDirection
import com.haooz.nexioui.navstack.NavTransitionConfig
import com.haooz.nexioui.navstack.NexioNavStack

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
    NexioNavStack(
        routes = router.routes,
        current = router.current,
        direction = when (router.lastDirection) {
            NavDirection.Push -> NavStackDirection.Push
            NavDirection.Pop -> NavStackDirection.Pop
        },
        lastPopped = router.lastPopped,
        routeKey = { it.id },
        mainTransition = mainTransition,
        modifier = modifier,
        transitionState = transitionState,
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
        Box(Modifier.fillMaxSize()) { content(layerKey, route) }
    }
}
