package com.haooz.chedule.ui.utils

import androidx.compose.runtime.Composable

/**
 * 桌面：没有可测量的屏幕物理圆角（窗口圆角由系统窗口管理器画），返回 null，
 * 由 [rememberScreenCornerRadiiPx] 按全应用统一口径兜 20dp。
 */
@Composable
internal actual fun rememberMeasuredScreenCornerRadiiPx(): ScreenCornerRadiiPx? = null
