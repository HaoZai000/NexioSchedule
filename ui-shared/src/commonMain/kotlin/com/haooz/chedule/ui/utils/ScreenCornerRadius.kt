package com.haooz.chedule.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** 屏幕物理圆角类型，由 nexioui 提供；此处以应用侧类型别名引用。 */
typealias ScreenCornerRadiiPx = com.haooz.nexioui.window.ScreenCornerRadiiPx

/**
 * 全应用唯一的屏幕圆角兜底值：平台拿不到真实值时四角都按 20dp 处理。
 *
 * 只在 [rememberScreenCornerRadiiPx] 里使用；平台层不得各自兜底。
 */
val FallbackScreenCornerRadiusDp = 20.dp

/**
 * 平台实测值（px），读不到返回 null。
 *
 * 平台只负责读取，不负责兜底；null 统一由 [rememberScreenCornerRadiiPx] 处理。
 */
@Composable
internal expect fun rememberMeasuredScreenCornerRadiiPx(): ScreenCornerRadiiPx?

/**
 * 屏幕圆角统一入口：四角实测值，读不到则四角统一 20dp。
 *
 * 所有页面、转场、原生桥接都从这里取值，不再各自读系统 API 或写兜底。
 */
@Composable
fun rememberScreenCornerRadiiPx(): ScreenCornerRadiiPx {
    val measured = rememberMeasuredScreenCornerRadiiPx()
    val density = LocalDensity.current
    val fallback = remember(density) {
        ScreenCornerRadiiPx.uniform(with(density) { FallbackScreenCornerRadiusDp.toPx() })
    }
    // 实测值至少有一个角非零才认；四个角全 0 表示本平台没读到，走统一兜底。
    return if (measured != null && measured.maxRadius > 0f) measured else fallback
}

/** Uniform-radius consumers such as dialogs use the largest physical corner. */
@Composable
fun rememberScreenCornerRadiusPx(): Float = rememberScreenCornerRadiiPx().maxRadius
