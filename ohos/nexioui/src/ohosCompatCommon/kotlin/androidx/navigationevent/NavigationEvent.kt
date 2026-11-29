package androidx.navigationevent

/**
 * 鸿蒙端的空实现：系统没有预测性返回手势，也没有对应的事件源。
 *
 * 只提供 NexioUI commonMain 用到的 API 面，使弹窗 / 弹层按「宿主未提供返回分发器」
 * 的既有分支降级 —— 只保留点击外部关闭，返回键交给宿主的 `BackDispatcher`。
 */
sealed interface NavigationEventInfo {
    data object None : NavigationEventInfo
}

class NavigationEvent(val progress: Float = 0f)

sealed class NavigationEventTransitionState {
    abstract val direction: Int

    class InProgress(
        override val direction: Int,
        val latestEvent: NavigationEvent,
    ) : NavigationEventTransitionState()

    companion object {
        const val TRANSITIONING_BACK = 0
        const val TRANSITIONING_FORWARD = 1
    }
}
