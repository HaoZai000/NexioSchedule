package com.haooz.chedule.ui.navigation

import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.haooz.nexioui.navstack.NavTransitionConfig

/**
 * 兼容层：转场状态与主界面视差已迁入 NexioUI（[com.haooz.nexioui.navstack]），
 * 这里保留本应用既有的包名与签名，避免宿主（Android / iOS / 鸿蒙）逐个改导入。
 *
 * 新代码请直接使用 `com.haooz.nexioui.navstack` 下的定义；这些别名实例与库内是同一个。
 */

/** @see com.haooz.nexioui.navstack.NavTransitionState */
typealias NavTransitionState = com.haooz.nexioui.navstack.NavTransitionState

/** @see com.haooz.nexioui.navstack.MainLayerTranslation */
typealias MainLayerTranslation = com.haooz.nexioui.navstack.MainLayerTranslation

/** @see com.haooz.nexioui.navstack.LocalMainLayerRedrawSignal */
val LocalMainLayerRedrawSignal = com.haooz.nexioui.navstack.LocalMainLayerRedrawSignal

/** @see com.haooz.nexioui.navstack.LocalMainLayerTranslation */
val LocalMainLayerTranslation = com.haooz.nexioui.navstack.LocalMainLayerTranslation

/** @see com.haooz.nexioui.navstack.NAV_PARALLAX */
const val NAV_PARALLAX = com.haooz.nexioui.navstack.NAV_PARALLAX

// ── 转场基准手感 ──────────────────────────────────────────────────────────────
// 页面栈用 NavTransitionConfig.Default；以下常量供「自绘层级」的派生转场对齐同一套节奏
// （平板双栏、引导页策略页、iOS 原生文档壳）。改基准只改库里的 config 默认值即可。

/** 入场时长（ms），= [NavTransitionConfig.Default].enterMillis */
val NAV_ENTER_DURATION: Int = NavTransitionConfig.Default.enterMillis

/** 出场时长（ms），= [NavTransitionConfig.Default].exitMillis */
val NAV_EXIT_DURATION: Int = NavTransitionConfig.Default.exitMillis

/** 被覆盖层的黑幕峰值，= [NavTransitionConfig.Default].scrimAlpha */
val NAV_BG_DIM: Float = NavTransitionConfig.Default.scrimAlpha

/** 入场曲线 */
val NAV_ENTER_EASING: Easing = NavTransitionConfig.Default.enterEasing

/** 出场曲线 */
val NAV_EXIT_EASING: Easing = NavTransitionConfig.Default.exitEasing

/**
 * 在整段开/关曲线上截取剩余段，供自绘层级做打断续播。
 *
 * @see com.haooz.nexioui.navstack.resumeOnCurveRange
 */
fun settleOnGlobalCurve(
    fromProgress: Float,
    toProgress: Float,
    fullEasing: Easing,
    totalDuration: Int,
    invertGlobal: Boolean,
    minDuration: Int,
): Pair<Int, Easing> = com.haooz.nexioui.navstack.resumeOnCurveRange(
    fromProgress = fromProgress,
    toProgress = toProgress,
    fullEasing = fullEasing,
    totalDurationMillis = totalDuration,
    invertGlobal = invertGlobal,
    minDurationMillis = minDuration,
)

/** @see com.haooz.nexioui.navstack.rememberNavTransitionState */
@Composable
fun rememberNavTransitionState(initialValue: Float = 0f): NavTransitionState =
    com.haooz.nexioui.navstack.rememberNavTransitionState(initialValue)

/** @see com.haooz.nexioui.navstack.MainLayerTransition */
@Composable
fun MainLayerTransition(
    state: NavTransitionState,
    modifier: Modifier = Modifier,
    paused: () -> Boolean = { state.value >= 1f },
    content: @Composable () -> Unit,
) = com.haooz.nexioui.navstack.MainLayerTransition(
    state = state,
    modifier = modifier,
    paused = paused,
    content = content,
)
