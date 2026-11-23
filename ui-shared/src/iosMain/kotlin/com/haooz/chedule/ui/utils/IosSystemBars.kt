@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.haooz.chedule.ui.utils

/**
 * iOS 状态栏样式桥（对应 Android `ApiCompat.setSystemBarsAppearance`）。实际调 API 在 Swift：Kotlin/Native 未生成
 * `UIApplication.setStatusBarStyle`（iOS 9 起废弃被 cinterop 剔除），VC 级 `preferredStatusBarStyle` 也不通
 * （Compose 根在 SwiftUI `UIViewControllerRepresentable` 里，父容器裁决）；Info.plist 须设 `UIViewControllerBasedStatusBarAppearance = false`。
 * `statusDark` = 状态栏底色暗（暗底亮字），`true` → Swift `.lightContent`。
 */
object IosSystemBars {

    /** 当前状态栏底色是否为暗。Swift 侧读这个值算样式。 */
    var statusBarDark: Boolean = false
        private set

    /** Swift 侧启动时注入；null（未注入）时静默跳过。 */
    var onApply: (() -> Unit)? = null

    /** 应用状态栏样式。由 `CourseScheduleApp` 的 `onSystemBarsChanged` 调用。 */
    fun update(statusDark: Boolean) {
        if (statusBarDark == statusDark) return
        statusBarDark = statusDark
        onApply?.invoke()
    }
}
