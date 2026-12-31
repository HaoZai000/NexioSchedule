package com.haooz.chedule.ui.activities.main

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.softglass.backdrop.GlassBackdrop

/** 每个录制点各自记住上次绘制的落页，避免先绘制的层把其它层的补录信号消耗掉。 */
@Composable
internal fun rememberTabLandingRecord(
    tabs: PageSwitchState?,
    mustRecord: (() -> Boolean)?,
): (() -> Boolean)? {
    if (tabs == null) return mustRecord
    return remember(tabs, mustRecord) {
        var lastPage = -1
        {
            val page = tabs.settledPage
            val changed = page != lastPage
            lastPage = page
            // 原谓词还跟踪滚动、回弹和布局变化，即使本次已确定补录也要让它更新。
            mustRecord?.invoke() == true || changed
        }
    }
}

/** 固定底栏在 draw 期追踪页面坐标；纯平移不需要重新录制页内像素。 */
internal class MainTabBackdrop(
    private val pages: GlassBackdrop,
    private val position: () -> MainTabPosition,
) : GlassBackdrop by pages {
    override val contentVersion: Int
        get() {
            val tab = position()
            return pages.contentVersion * 31 + (tab.currentPage + tab.offsetFraction).toBits()
        }
}

/** 主 tab 位置来源；口径与 [PagerState] 一致。 */
interface MainTabPosition {
    val currentPage: Int
    val offsetFraction: Float
    val pageCount: Int
    val isAnimating: Boolean

    /** 带动画切页。 */
    suspend fun animateTo(page: Int)

    /** 无动画落页。 */
    suspend fun snapTo(page: Int)

    /** 停止动画，停在当前值。 */
    suspend fun cancel()
}

/** 竖排分支：平板 rail / iOS 原生底栏。 */
class PagerMainTabPosition(private val pager: PagerState) : MainTabPosition {
    override val currentPage: Int get() = pager.currentPage
    override val offsetFraction: Float get() = pager.currentPageOffsetFraction
    override val pageCount: Int get() = pager.pageCount
    override val isAnimating: Boolean get() = pager.isScrollInProgress

    override suspend fun animateTo(page: Int) = pager.animateMainTabTo(page)
    override suspend fun snapTo(page: Int) = pager.scrollToPage(page)
    override suspend fun cancel() {
        if (pager.isScrollInProgress) pager.cancelScroll()
    }
}

/** 手机端自绘平移。 */
class SwitchMainTabPosition(private val state: PageSwitchState) : MainTabPosition {
    override val currentPage: Int get() = state.currentPage
    override val offsetFraction: Float get() = state.offsetFraction
    override val pageCount: Int get() = state.pageCount
    override val isAnimating: Boolean get() = state.isAnimating

    override suspend fun animateTo(page: Int) = state.animateTo(page)
    override suspend fun snapTo(page: Int) = state.snapTo(page)
    override suspend fun cancel() = state.cancel()
}
