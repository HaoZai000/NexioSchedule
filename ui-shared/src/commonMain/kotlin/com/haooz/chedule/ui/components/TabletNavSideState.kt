package com.haooz.chedule.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.util.ignoreFailure
import com.haooz.nexioui.tabletnav.TabletNavState
import kotlinx.coroutines.flow.drop

/**
 * 平板导航形态的持久化。
 *
 * 侧栏展开 / 折叠与「收成顶部胶囊」都只有库内按钮能切，用户切完就期待下次打开还是这个样子；
 * 不落盘的话每次冷启动都会被构造默认值顶掉。键名是落盘契约，改名即丢用户选择。
 *
 * 读不到（老版本没写过 / 存储没初始化）返回 null，交给调用方套默认值，别在这里猜。
 */
private object TabletNavPrefs {
    /** 与材质档、触感反馈共用 app_preferences。 */
    private const val PREFS_NAME = "app_preferences"

    private const val KEY_SIDEBAR_EXPANDED = "tablet_nav_sidebar_expanded"
    private const val KEY_TOP_BAR_MODE = "tablet_nav_top_bar_mode"

    /** 存过的侧栏展开态；没存过 = null。 */
    fun savedExpanded(): Boolean? = readBoolean(KEY_SIDEBAR_EXPANDED)

    /** 存过的顶部胶囊态；没存过 = null。 */
    fun savedTopBarMode(): Boolean? = readBoolean(KEY_TOP_BAR_MODE)

    /** 一次事务写两个键，避免只落一半（展开写了、胶囊没写）。 */
    fun save(expanded: Boolean, topBarMode: Boolean) {
        ignoreFailure {
            AppStorage.store(PREFS_NAME).edit {
                putBoolean(KEY_SIDEBAR_EXPANDED, expanded)
                putBoolean(KEY_TOP_BAR_MODE, topBarMode)
            }
        }
    }

    private fun readBoolean(key: String): Boolean? = runCatching {
        val store = AppStorage.store(PREFS_NAME)
        // contains 才能区分「存过 false」与「没存过」；带默认值的 getBoolean 会把两者抹平
        if (store.contains(key)) store.getBoolean(key, false) else null
    }.getOrNull()
}

/**
 * 应用侧平板导航状态。
 *
 * 状态本体由 nexioui 的 [TabletNavState] 提供，应用只保留一个全局单例，
 * 供内容避让、玻璃采样与「回到今天」按钮读取。
 *
 * 构造值直接取落盘偏好：展开进度与形变进度都在构造时按布尔量初始化，
 * 首帧就是上次离开的样子，不会先画默认值再动一下。首次安装没存过时用库的默认（展开 + 侧栏）。
 */
val TabletNavSideState: TabletNavState by lazy {
    TabletNavState(
        expanded = TabletNavPrefs.savedExpanded() ?: true,
        topBarMode = TabletNavPrefs.savedTopBarMode() ?: false,
    )
}

/**
 * 恢复窗口的帧数。库的「竖屏默认折叠」在首次组合后的下一两帧就会写入，
 * 留 8 帧足够把它顶回去，也不至于让用户的手势落在这段窗口里。
 */
private const val TABLET_NAV_RESTORE_FRAMES = 8

/**
 * 记住平板导航形态：侧栏展开 / 折叠、顶部胶囊，重启后照原样回来。
 *
 * 挂一次即可（[LiquidNavigationRail] 内），只在平板形态下组合。
 *
 * 构造期已按存档初始化，正常情况下这里什么都不用改；只有库在竖屏首帧把侧栏折掉时，
 * 才在开头几帧把存档顶回去（逐帧写，压住库内展开动画的回写），之后才开始记录用户的新选择，
 * 免得这次「强制折叠」被当成偏好存下来。
 */
@Composable
fun rememberTabletNavStatePersistence() {
    LaunchedEffect(Unit) {
        val savedExpanded = TabletNavPrefs.savedExpanded()
        if (savedExpanded != null) {
            val target = if (savedExpanded) 1f else 0f
            repeat(TABLET_NAV_RESTORE_FRAMES) {
                if (TabletNavSideState.expanded != savedExpanded) {
                    TabletNavSideState.expanded = savedExpanded
                }
                TabletNavSideState.expandProgress.floatValue = target
                withFrameNanos { }
            }
            // 收尾再对齐一次：库内展开动画可能在同一帧最后回写过进度
            if (TabletNavSideState.expanded != savedExpanded) {
                TabletNavSideState.expanded = savedExpanded
            }
            TabletNavSideState.expandProgress.floatValue = target
        }
        // drop(1) 丢掉订阅时的当前值：没有用户操作就不必写盘
        snapshotFlow { TabletNavSideState.expanded to TabletNavSideState.topBarMode }
            .drop(1)
            .collect { (expanded, topBarMode) -> TabletNavPrefs.save(expanded, topBarMode) }
    }
}

/**
 * 几何变化的唯一采样信号。
 *
 * 内容区会随展开 / 形变横移，任何按屏幕位置采样的玻璃都必须把它并进重绘信号。
 */
fun tabletNavSamplingSignal() {
    TabletNavSideState.expandProgress.floatValue
    TabletNavSideState.morphProgress.floatValue
}

/**
 * 顶栏糊层的采样轨道，返回一个可比大小的单调量。
 *
 * 语义与 [tabletNavSamplingSignal] 同源，仅可在非组合期调用。
 */
val tabletNavExpandSampleTrack: () -> Float = {
    TabletNavSideState.expandProgress.floatValue + TabletNavSideState.morphProgress.floatValue
}

/** 横移进度：不夹上界，保留弹簧过冲。 */
fun tabletNavSlideProgress(): Float =
    TabletNavSideState.morphProgress.floatValue.coerceAtLeast(0f)

/**
 * [tabletNavSamplingSignal] 的「有没有变过」版本。
 *
 * 每个消费方各持一个实例，共用会把状态互相吃掉。
 */
class TabletNavSamplingTracker {
    private var lastExpand = Float.NaN
    private var lastMorph = Float.NaN

    fun moved(): Boolean {
        val expand = TabletNavSideState.expandProgress.floatValue
        val morph = TabletNavSideState.morphProgress.floatValue
        val moved = expand != lastExpand || morph != lastMorph
        lastExpand = expand
        lastMorph = morph
        return moved
    }
}
