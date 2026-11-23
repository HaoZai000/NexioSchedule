package com.haooz.chedule.ui.utils

import androidx.compose.runtime.Composable
import com.haooz.nexio.ohos.OhosEnv
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

/**
 * `ui-shared` 平台抽象在鸿蒙端（ohosArm64）的实现。
 *
 * 口径：**能拿到真值的就给真值，拿不到的降级成「零/空」并写清后果** —— 不假装支持。
 * 参照的是 iOS / 桌面侧的同类实现（native 端没有 Activity/LocalViewModelStoreOwner 那一套）。
 */

/**
 * 当前平台。
 *
 * `AppPlatform` 只有 Android / Ios / Desktop 三值，鸿蒙取 [AppPlatform.Desktop]——它代表「无 Android 专属语义、也无 iOS 原生 chrome 接管」，与鸿蒙最接近。
 * 目前 UI 层无调用点，取值暂无行为影响；将来按平台分叉时应给枚举加 `Ohos` 值而非复用别的。
 */
actual fun currentAppPlatform(): AppPlatform = AppPlatform.Desktop

/** 窗口宽度（dp）。与 iOS/桌面同口径：窗口像素 ÷ 密度。 */
@Composable
actual fun screenWidthDp(): Int {
    val widthPx = LocalWindowInfo.current.containerSize.width.toFloat()
    val density = LocalDensity.current.density
    val widthDp = if (density > 0f) widthPx / density else widthPx
    return widthDp.toInt()
}

/** 窗口高度（dp）。同 [screenWidthDp]。 */
@Composable
actual fun screenHeightDp(): Int {
    val heightPx = LocalWindowInfo.current.containerSize.height.toFloat()
    val density = LocalDensity.current.density
    val heightDp = if (density > 0f) heightPx / density else heightPx
    return heightDp.toInt()
}

/**
 * 屏幕物理圆角（px）。
 *
 * 来自 ArkTS `Display.getRoundedCorner()`（API 17+，px，无需权限），经 `setAppEnv` 存入 [OhosEnv.screenCornerRadiusPx]。
 * 该 API 只给一个半径（API 23+ 的 `RoundedCorner[]` 才有分角数据，当前 SDK 拿不到），故四角同值；折叠屏 / 外接屏会有细微差别。
 * 无圆角设备返回 0 = 不裁切，消费方的 `coerceAtLeast` 兜底出最小圆角。
 */
@Composable
actual fun rememberScreenCornerRadiiPx(): ScreenCornerRadiiPx {
    val radiusPx = OhosEnv.screenCornerRadiusPx.toFloat()
    return remember(radiusPx) {
        if (radiusPx > 0f) ScreenCornerRadiiPx.uniform(radiusPx) else ScreenCornerRadiiPx.Zero
    }
}

/**
 * 收起原生键盘并清焦点。
 *
 * 空实现：鸿蒙的输入法由 ArkUI 管，Compose 里的 TextField 还没接原生 IME 桥
 * （等 `NexioApp` 真跑表单页时再接 ArkTS 的 `inputMethod`）。
 * 返回稳定的空 lambda，避免每次重组换实例导致下游 `LaunchedEffect` 重跑。
 */
@Composable
actual fun rememberNativeImeDismiss(): () -> Unit = remember { {} }

/**
 * 带原生 chrome 的屏幕快照。
 *
 * 返回 null = 「没有原生 chrome 需要额外录」，调用方沿用 Compose 自己录的 `GraphicsLayer` 快照 ——
 * 这正是 Android/桌面的口径。鸿蒙没有 ArkTS 层的外壳视图，语义与它们一致。
 */
actual fun captureScreenWithNativeChrome(): ImageBitmap? = null

/**
 * ImageBitmap → PNG。
 *
 * 与 `OhosWallpaperBackend` 同一套 skia 编解码：CMP 只能读像素，编码器走 skia。
 * 这套 skia 没有 JPEG 编码器（调用即跳飞），所以固定 PNG。
 */
internal actual fun encodeImageBitmapPng(image: ImageBitmap): ByteArray? {
    val w = image.width
    val h = image.height
    if (w <= 0 || h <= 0) return null
    return runCatching {
        val pixels = IntArray(w * h)
        image.readPixels(
            buffer = pixels,
            startX = 0,
            startY = 0,
            width = w,
            height = h,
            bufferOffset = 0,
            stride = w,
        )
        val bytes = ByteArray(w * h * 4)
        for (i in pixels.indices) {
            val p = pixels[i]
            bytes[i * 4] = (p and 0xFF).toByte()
            bytes[i * 4 + 1] = ((p shr 8) and 0xFF).toByte()
            bytes[i * 4 + 2] = ((p shr 16) and 0xFF).toByte()
            bytes[i * 4 + 3] = ((p ushr 24) and 0xFF).toByte()
        }
        val bitmap = Bitmap().apply {
            allocN32Pixels(w, h)
            installPixels(bytes)
        }
        Image.makeFromBitmap(bitmap).encodeToData(EncodedImageFormat.PNG)?.bytes
    }.getOrNull()
}

/** PNG 字节 → ImageBitmap。 */
internal actual fun decodeImageBitmapPng(bytes: ByteArray): ImageBitmap? =
    runCatching { Image.makeFromEncoded(bytes).toComposeImageBitmap() }.getOrNull()
