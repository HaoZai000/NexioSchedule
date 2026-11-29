package androidx.navigationevent.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState

/** 占位类型：鸿蒙不会提供实例，取值恒为 null。 */
interface NavigationEventDispatcherOwner

/**
 * 鸿蒙端始终没有返回分发器：`owner == null` 分支即平台真实情况，
 * 因此 [rememberNavigationEventState] / [NavigationBackHandler] 在运行时不会被用到。
 */
val LocalNavigationEventDispatcherOwner = compositionLocalOf<NavigationEventDispatcherOwner?> { null }

class NavigationEventState<out T : NavigationEventInfo>(
    val transitionState: NavigationEventTransitionState? = null,
)

@Composable
fun <T : NavigationEventInfo> rememberNavigationEventState(
    currentInfo: T,
): NavigationEventState<T> = remember(currentInfo) { NavigationEventState() }

@Composable
fun NavigationBackHandler(
    state: NavigationEventState<out NavigationEventInfo>,
    isBackEnabled: Boolean = true,
    onBackCancelled: () -> Unit = {},
    onBackCompleted: () -> Unit = {},
) = Unit
