package com.haooz.chedule.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import com.haooz.chedule.i18n.ChromeStr

/**
 * 供深处的 Composable（如 `SettingsScreen`）发起路由跳转，**不经过 Activity 引用**。
 *
 * 在 `MainActivity.setContent` 的最外层 provide，只在主线程（组合）里用，不加锁。
 */
val LocalAppRouter = staticCompositionLocalOf<AppRouter> {
    error(ChromeStr.routerNotProvided())
}

/** 最近一次导航的方向，供转场动画判方向。 */
enum class NavDirection { Push, Pop }

/**
 * 子页叠加路由器：主界面（`CourseScheduleApp`）永远保持组合、不参与路由 save/restore，子页以叠加层压在其上；栈内子页整栈常驻，出栈才销毁组合（saveable 状态由 `SaveableStateHolder` 托管，见 [AppNavHost]）。静止时底层页暂停绘制，等价 Activity back stack。
 *
 * 主界面不塞进 `AnimatedContent` + `SaveableStateHolder`：`remember { mutableStateOf }` 状态救不回，会丢（如 pager 位置）。
 *
 * 用 [rememberAppRouter] 创建，`rememberSaveable` 保存当前栈，配置变更/进程被杀后都能回到原页面。只在主线程（组合）改。
 */
@Stable
class AppRouter {

    /** An optional platform owner can consume selected routes without changing this stack. */
    internal var nativeRouteHandler: ((AppRoute) -> Boolean)? = null

    /** A platform-owned page can consume programmatic completion/back without popping this stack. */
    internal var nativeBackHandler: (() -> Boolean)? = null

    /** 是否有子页叠加在主界面之上。false 时返回键交给 Android 宿主自己处理。 */
    val hasOverlay: Boolean get() = routes.isNotEmpty()

    // 最后一页出栈后仍在退场。视觉状态跟随实际绘制的层，返回键仍按逻辑栈处理。
    private val overlayRendered = mutableStateOf(false)
    val hasVisibleOverlay: Boolean get() = hasOverlay || overlayRendered.value

    internal fun updateOverlayRendered(rendered: Boolean) {
        overlayRendered.value = rendered
    }

    /** 当前叠加的路由；没有子页时为 null（此时主界面直接可见）。 */
    val current: AppRoute? get() = routes.lastOrNull()

    val depth: Int get() = routes.size

    var lastDirection: NavDirection = NavDirection.Push
        private set

    /**
     * 最近一次被 pop 出去的路由：已不在栈里，但退出转场还要把它画完 ——
     * [AppNavHost] 靠它在动画期间继续渲染这一层。
     */
    var lastPopped: AppRoute? = null
        private set

    /**
     * 当前路由栈的**只读视图**（下标 0 = 最深的子页，末位 = 栈顶）。
     *
     * 供 [AppNavHost] 整栈常驻渲染。直接改这个 list 是不允许的 —— 走 [navigate] / [popBack]。
     */
    val routes: List<AppRoute>
        field = mutableStateListOf<AppRoute>()

    /**
     * 入栈。只挡「已在栈顶」：A → B → A 合法，非栈顶同名路由照样入栈，
     * 故 NavStack 那边裸 id/`#2`/`#3` 的 key 去重仍需保留。
     */
    fun navigate(route: AppRoute) {
        if (nativeRouteHandler?.invoke(route) == true) return
        if (routes.lastOrNull() == route) return
        routes.add(route)
        lastDirection = NavDirection.Push
    }

    /**
     * 出栈。返回 false 表示栈已经空了 —— 此时返回键应交给 Android 宿主
     *（MainActivity 的预测性返回 /「退出即隐藏后台」）。
     */
    fun popBack(): Boolean {
        if (nativeBackHandler?.invoke() == true) return true
        if (routes.isEmpty()) return false
        lastPopped = routes.removeAt(routes.lastIndex)
        lastDirection = NavDirection.Pop
        return true
    }

    internal fun stackIds(): List<String> = routes.map { it.id }
}

/** 创建并记住一个空的叠加路由器；栈从空开始，主界面是常驻底座、不是路由。 */
@Composable
fun rememberAppRouter(): AppRouter {
    return rememberSaveable(saver = appRouterSaver) { AppRouter() }
}

/** 保存**当前栈**而不是初始值 —— 用初始值会在旋转后把用户弹回首页。 */
private val appRouterSaver: Saver<AppRouter, Any> = listSaver(
    save = { it.stackIds() },
    restore = { ids -> AppRouter().also { r -> ids.mapNotNull(AppRoute::fromId).forEach(r::navigate) } },
)
