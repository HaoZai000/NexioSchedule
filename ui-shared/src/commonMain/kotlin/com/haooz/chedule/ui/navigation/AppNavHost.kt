package com.haooz.chedule.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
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
 * 打断续播、每层 saveable 状态 —— 全部在库里；这里只做三件本应用特有的事：
 * 路由类型映射、屏幕物理圆角实测值、预测性返回开关。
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
        // 最后一页离屏后，栈顶进度会复位到 1。底层已归位时禁止旧页再画一帧。
        modifier = modifier.skipDrawWhen { !router.hasOverlay && mainTransition.value <= 0f },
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
        content = content,
    )
}
