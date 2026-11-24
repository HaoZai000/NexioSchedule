@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.haooz.chedule.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.uikit.LocalUIViewController
import platform.Foundation.NSSelectorFromString
import platform.UIKit.UICornerConfiguration
import platform.UIKit.UICornerRadius
import platform.UIKit.UIRectCornerBottomLeft
import platform.UIKit.UIRectCornerBottomRight
import platform.UIKit.UIRectCornerTopLeft
import platform.UIKit.UIRectCornerTopRight
import platform.UIKit.UIView
import platform.UIKit.effectiveRadiusForCorner
import platform.UIKit.setCornerConfiguration

/**
 * iOS：返回 UIKit 实测的四角值，读不到返回 null（由公共层统一兜 20dp）。
 *
 * UIWindow 默认的 corner configuration 在圆角屏上也可能解析为 0，所以用透明子 view
 * 的 container-concentric 配置在挂载布局后解析真实几何；宿主本身不被裁剪或改配置。
 */
@Composable
internal actual fun rememberMeasuredScreenCornerRadiiPx(): ScreenCornerRadiiPx? {
    val container = LocalWindowInfo.current.containerSize
    val controller = LocalUIViewController.current
    var radiiPx by remember(controller, container) { mutableStateOf<ScreenCornerRadiiPx?>(null) }

    LaunchedEffect(controller, container) {
        // Composition may run before UIKit attaches the Compose controller to a window.
        while (controller.view.window == null) withFrameNanos { }
        val window = controller.view.window ?: return@LaunchedEffect
        val selector = NSSelectorFromString("effectiveRadiusForCorner:")
        if (selector == null || !window.respondsToSelector(selector)) {
            radiiPx = null
            return@LaunchedEffect
        }

        val probe = UIView(frame = window.bounds).apply {
            userInteractionEnabled = false
            setCornerConfiguration(
                UICornerConfiguration.configurationWithRadius(
                    UICornerRadius.containerConcentricRadius()
                )
            )
        }
        window.addSubview(probe)
        try {
            // Let UIKit commit the hierarchy and geometry before resolving concentricity.
            withFrameNanos { }
            probe.setFrame(window.bounds)
            window.layoutIfNeeded()
            val measured = ScreenCornerRadiiPx(
                topLeft = (probe.effectiveRadiusForCorner(UIRectCornerTopLeft) * window.screen.scale).toFloat(),
                topRight = (probe.effectiveRadiusForCorner(UIRectCornerTopRight) * window.screen.scale).toFloat(),
                bottomRight = (probe.effectiveRadiusForCorner(UIRectCornerBottomRight) * window.screen.scale).toFloat(),
                bottomLeft = (probe.effectiveRadiusForCorner(UIRectCornerBottomLeft) * window.screen.scale).toFloat(),
            )
            radiiPx = measured.takeIf { it.maxRadius > 0f }
        } finally {
            // Also runs on cancellation when the host is removed or resized.
            probe.removeFromSuperview()
        }
    }
    return radiiPx
}
