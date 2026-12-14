package com.haooz.chedule.ui.activities.main

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import com.haooz.chedule.data.WallpaperStore
import com.haooz.chedule.data.WallpaperTransform
import com.haooz.chedule.data.appearance.AppearanceConfig
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.appearance.CardEdgeThickness
import com.haooz.chedule.data.appearance.CardRefractionLevel
import com.haooz.chedule.data.appearance.CardTextColor
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.chedule.ui.activities.setting.SettingsScreen
import com.haooz.chedule.ui.activities.setting.SettingsSearchState
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.chedule.viewmodel.ScheduleViewModel
import com.haooz.chedule.viewmodel.SettingsViewModel
import com.haooz.chedule.viewmodel.ShiftViewModel
import com.haooz.softglass.backdrop.GlassBackdrop
import kotlin.concurrent.Volatile
import kotlin.math.abs
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import com.haooz.nexioui.topappbar.SharedScrollBehavior

/**
 * 课表主界面用到的运行期数据模型、位图工具与小几何工具。
 *
 * 只放与界面组合无关（或仅依赖少量状态）的声明；页面级组合留在 `CourseScheduleApp.kt`。
 */

/** 释放独立快照位图；与进程级壁纸缓存或 keep 引用共用时不回收。 */
internal fun recycleSnapshot(bitmap: ImageBitmap?, vararg keep: ImageBitmap?) {
    if (bitmap == null) return
    if (bitmap === WallpaperStore.currentImageBitmap()) return
    if (keep.any { it === bitmap }) return
    bitmapRecycler?.invoke(bitmap)
}

/** 将壁纸 offset/scale 从 fromW×fromH 重映射到 toW×toH；无有效 bitmap/参考尺寸时原样返回，避免横竖屏切换算坏数据。 */
internal fun remapWallpaperForScreen(
    offset: Offset,
    scale: Float,
    bitmap: ImageBitmap?,
    fromW: Float,
    fromH: Float,
    toW: Float,
    toH: Float,
): Pair<Offset, Float> {
    if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) return offset to scale
    return WallpaperTransform.remap(
        offset, scale, bitmap.width, bitmap.height, fromW, fromH, toW, toH
    )
}

/** 运行期的外观快照（壁纸位图 + 变换 + 参数）。 */
data class ScheduleCombination(
    val bitmap: ImageBitmap?,
    val offset: Offset,
    val scale: Float,
    var snapshot: ImageBitmap? = null,
    var cardBlurRadius: Float = 12f,
    var cardAlpha: Float = 0.12f,
    var cardSurfaceAlpha: Float? = null,
    var cardHeight: Float = 54f,
    var cardCornerRadius: Float = 10f,
    var wallpaperBrightness: Float = 0f,
    var showBreakDividers: Boolean = true,
    var showWeekGridLines: Boolean = false,
    var cardContentAlignment: CardContentAlignment = CardContentAlignment.CENTER_CENTER,
    var cardTextColor: CardTextColor = CardTextColor.COLORFUL,
    var cardTextScale: Float = 1f,
    var showClassroom: Boolean = true,
    var showTeacher: Boolean = true,
    var cardRefraction: CardRefractionLevel = CardRefractionLevel.DEFAULT,
    var cardEdgeThickness: CardEdgeThickness = CardEdgeThickness.DEFAULT,
    var cardRim: Boolean = true,
    var wallpaperIsLight: Boolean? = null,
    var wallpaperBlur: Boolean = false,
)

/** [ScheduleCombination] → 外观配置。 */
fun AppearanceConfig.Companion.fromCombination(c: ScheduleCombination): AppearanceConfig =
    AppearanceConfig(
        cardBlurRadius = c.cardBlurRadius,
        cardAlpha = c.cardAlpha.coerceIn(0f, 1f),
        cardSurfaceAlpha = (c.cardSurfaceAlpha ?: 0.34f).coerceIn(0f, 1f),
        cardHeight = c.cardHeight,
        cardCornerRadius = c.cardCornerRadius,
        wallpaperBrightness = c.wallpaperBrightness,
        showBreakDividers = c.showBreakDividers,
        showWeekGridLines = c.showWeekGridLines,
        cardContentAlignment = c.cardContentAlignment,
        cardTextColor = c.cardTextColor,
        cardTextScale = c.cardTextScale,
        showClassroom = c.showClassroom,
        showTeacher = c.showTeacher,
        cardRefraction = c.cardRefraction,
        cardEdgeThickness = c.cardEdgeThickness,
        cardRim = c.cardRim,
        wallpaperBlur = c.wallpaperBlur,
    )

/** 设置页装配参数（宿主包装 AndroidSettingsScreen / iOS 自己的装配用）。 */
data class SettingsPaneArgs(
    val viewModel: CourseViewModel,
    val scheduleViewModel: ScheduleViewModel,
    val settingsViewModel: SettingsViewModel,
    val shiftViewModel: ShiftViewModel,
    val isShiftMode: Boolean,
    val onExitShiftMode: () -> Unit,
    val onEnterShiftMode: () -> Unit,
    val navBarStyle: String,
    val settingsScrollBehavior: SharedScrollBehavior?,
    val liquidGlassBackdrop: GlassBackdrop?,
    /** 设置搜索状态（搜索框挂在页面采样层外，与列表共享） */
    val searchState: SettingsSearchState? = null,
    /** 是否显示「更新」入口（iOS 走 App Store → false） */
    val showUpdateSettings: Boolean = true,
    /** 是否显示「桌面小部件」入口（鸿蒙无小组件能力） */
    val showWidgetEntry: Boolean = true,
    /** 设置列表滚动状态（由路由持有，滚动中给采样层补录用）；null 时页面自建 */
    val settingsListState: LazyListState? = null,
)

/**
 * 设置页渲染：宿主注入了 `settingsPane` 就用宿主的，
 * 否则回落共享 [SettingsScreen] 默认装配。
 */
@Composable
internal fun RenderSettingsPane(
    settingsPane: (@Composable (SettingsPaneArgs) -> Unit)?,
    args: SettingsPaneArgs,
) {
    if (settingsPane != null) {
        settingsPane(args)
    } else {
        SettingsScreen(
            viewModel = args.viewModel,
            scheduleViewModel = args.scheduleViewModel,
            settingsViewModel = args.settingsViewModel,
            shiftViewModel = args.shiftViewModel,
            isShiftMode = args.isShiftMode,
            onExitShiftMode = args.onExitShiftMode,
            onEnterShiftMode = args.onEnterShiftMode,
            navBarStyle = args.navBarStyle,
            settingsScrollBehavior = args.settingsScrollBehavior,
            liquidGlassBackdrop = args.liquidGlassBackdrop,
            searchState = args.searchState,
            showUpdateSettings = args.showUpdateSettings,
            showWidgetEntry = args.showWidgetEntry,
            listState = args.settingsListState ?: rememberLazyListState(),
        )
    }
}

/** 单调毫秒时钟（拖拽速度采样用；`SystemClock.uptimeMillis` 是 Android 专有）。 */
private val MonotonicOrigin = TimeSource.Monotonic.markNow()

internal fun monotonicNow(): Long = MonotonicOrigin.elapsedNow().inWholeMilliseconds

/** 取消进行中的 pager 滚动/惯性 */
internal suspend fun PagerState.cancelScroll() {
    scroll(MutatePriority.PreventUserInput) { }
}

/** 空白格快捷菜单锚点：高亮用列星期，添加课程用调课映射后的星期/周 */
data class EmptyCellMenuTarget(
    val columnDay: Int,
    val section: Int,
    val addDay: Int,
    val addWeek: Int,
)

/**
 * 粘贴落点：动画/高亮走列星期（几何坐标），写库走调课映射后的数据坐标。
 * 调课日列显示的是 followWeekday/followWeek 的课，只传列星期会落到错误星期/周次。
 */
data class PasteTarget(
    val columnDay: Int,
    val dataDay: Int,
    val section: Int,
    /** 数据周次；调课日 = followWeek，否则 = 正在浏览的周 */
    val dataWeek: Int,
)

/** 纵向主 tab pager 点选切页曲线（像素）。 */
private val MainTabSwitchSpec: AnimationSpec<Float> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 320f,
)

/** 跨页（今日↔设置，距离 2 页）更缓，避免长距离仍按同刚度显得急 */
private val MainTabPagerCrossPageAnimSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 240f,
)

/**
 * 长距跳转的**借位页**
 */
class PagerJumpNeighbor {
    var index by mutableIntStateOf(-1)
        private set
    var displayPage by mutableIntStateOf(-1)
        private set

    /** 页号映射：被借位的那一页显示成目标页，其余原样 */
    fun resolve(page: Int): Int = if (page == index) displayPage else page

    /** 这一页此刻是不是借位页：内容是「借来」的另一周/另一天，不是它自己的数据 */
    fun isBorrowed(page: Int): Boolean = page == index && displayPage >= 0

    internal fun borrow(index: Int, displayPage: Int) {
        this.index = index
        this.displayPage = displayPage
    }

    internal fun clear() {
        index = -1
        displayPage = -1
    }
}

/**
 * 跨周 / 跨日跳到目标页：始终有动画，且只滑一页。
 *
 * - 相邻一页：点选曲线
 * - 跨多页且给了 [neighbor]：借位后滑一页（见 [PagerJumpNeighbor]）
 * - 跨多页但没给 [neighbor]：预跳到目标隔壁 + 滑最后一页
 */
internal suspend fun PageSwitchState.jumpToPageSmoothly(
    target: Int,
    neighbor: PagerJumpNeighbor? = null,
) {
    val lastPage = (pageCount - 1).coerceAtLeast(0)
    if (lastPage <= 0) return
    val dest = target.coerceIn(0, lastPage)
    val delta = dest - currentPage

    if (abs(delta) <= 1) {
        if (delta != 0 || abs(offsetFraction) > 0.001f) animateTo(dest)
        return
    }

    // 停止吸附与越界回弹。cancel() 是挂起函数、在本次跳转之前不持有任何借位状态，
    // 所以它被取消（协程已作废）时直接往上抛即可，不用兜住。
    cancel()

    if (neighbor == null) {
        snapTo(if (delta > 0) dest - 1 else dest + 1)
        animateTo(dest)
        return
    }

    // 借位：相邻那页先变成目标页并组合出来（空等一帧），再滑一页过去
    val virtualPage = (currentPage + if (delta > 0) 1 else -1).coerceIn(0, lastPage)
    neighbor.borrow(virtualPage, dest)
    try {
        // 等一帧再滑：借位页这一帧才组合出内容，否则滑过去第一帧是空白。
        // 放在 try 里，中途被取消也能走到 finally 把借位页还原。
        withFrameNanos { }
        animateTo(virtualPage)
        // 正常走完才把落点换成真身：借位内容与真身逐像素相同，看不出切换。
        adoptBorrowedPageQuietly(dest)
    } catch (c: CancellationException) {
        // 打断时把借位页换成真身页。
        adoptBorrowedPageQuietly(dest)
        throw c
    } finally {
        // 还原借位页。
        neighbor.clear()
    }
}

/**
 * 借位跳页的收尾：把借位页换成真身页。
 *
 * `adoptBorrowedPage` 里的 `snapTo` 在**已取消**的协程上会立刻抛 `CancellationException`，
 * 在这里兜住，免得它把调用方正要往上抛的原始取消顶掉。
 */
private suspend fun PageSwitchState.adoptBorrowedPageQuietly(dest: Int) {
    try {
        adoptBorrowedPage(dest)
    } catch (_: Throwable) {
        // 收尾失败不影响结果：借位页由调用方在 finally 里还原
    }
}

/** 动画切到目标主 tab；正常结束后若未精确落页则强制吸附 */
internal suspend fun PagerState.animateMainTabTo(target: Int) {
    val distance = abs(target - currentPage)
    val spec = if (distance > 1) MainTabPagerCrossPageAnimSpec else MainTabSwitchSpec
    try {
        animateScrollToPage(target, animationSpec = spec)
    } catch (e: CancellationException) {
        throw e
    }
    if (currentPage != target || abs(currentPageOffsetFraction) > 0.001f) {
        scrollToPage(target)
    }
}

/** 拖拽速度/采样时间；只在松手 spring 时读，避开 composition */
class DragMotionHolder {
    @Volatile
    var velocityX = 0f

    @Volatile
    var velocityY = 0f

    @Volatile
    var lastTimeMs = 0L

    @Volatile
    var lastOffsetX = 0f

    @Volatile
    var lastOffsetY = 0f

    fun reset() {
        velocityX = 0f
        velocityY = 0f
        lastTimeMs = 0L
        lastOffsetX = 0f
        lastOffsetY = 0f
    }
}
