package com.haooz.chedule.data.platform

import kotlinx.coroutines.CoroutineDispatcher

/**
 * 平台必须提供的能力。actual 在各平台的 `Platform.<平台>.kt` 里。
 *
 * 这是 commonMain 唯一允许的平台分叉点：加新能力先想能不能在这里表达，
 * 不要往业务代码里塞 `if (isAndroid)`。
 */

/**
 * 跨平台互斥。
 *
 * Android / JVM 是真监视器锁；Native 用 `NSRecursiveLock` 按对象身份分发，支撑 `HolidayManager` 的「读 → 算 → 写」。
 */
expect fun <T> synchronizedOn(lock: Any, block: () -> T): T

/**
 * 阻塞式 IO 的调度器。
 *
 * `Dispatchers.IO` 不是跨平台 API（Native 上是 internal），Native 侧用
 * `Dispatchers.Default` —— 背后同样是多线程池，语义足够接近。
 */
expect val ioDispatcher: CoroutineDispatcher

/** 按中文（拼音）比较；Native 退化为码点比较，是有意的降级。 */
expect fun compareByChineseCollator(a: String, b: String): Int

/**
 * 提示条。Android 是真 Toast，桌面落日志，iOS 走宿主注入的原生 HUD。
 *
 * 用全局函数而不是 `@Composable`：调用点大量在协程 / 回调 / 非组合上下文里。
 * 语义与 `Toast.makeText` 一致：**不排队、不合并**。
 */
expect fun showToast(message: String, longDuration: Boolean = false)

/** 非 Android 端的提示条实现钩子，启动时注入一次；Android 不看这里。 */
var toastHandler: ((message: String, longDuration: Boolean) -> Unit)? = null

/**
 * 设备与系统信息。
 *
 * 字段名是上报契约（`StatsReporter` 原样发给服务端），**不许改名**。
 */
data class DeviceInfo(
    val model: String,
    val brand: String,
    val manufacturer: String,
    val osVersion: String,
    /** Android 的 `Build.VERSION.SDK_INT`；非 Android 平台为 0 */
    val sdkLevel: Int,
)

expect fun currentDeviceInfo(): DeviceInfo

/**
 * 只读系统 API 等级，供主题 / 兼容性判断。
 *
 * 与 [currentDeviceInfo] 分开是因为前者在首帧就会被调用，而那时尚未取得隐私同意；
 * 这里刻意不碰型号 / 品牌 / 厂商等标识性信息。
 */
expect fun currentSdkLevel(): Int

/**
 * 平台稳定设备标识（卸载重装后不变）：Android 派生 ANDROID_ID、iOS Keychain UUID、桌面机器码、鸿蒙退化私有文件。
 * 返回空串表示拿不到，调用方不得再生成随机 ID 兜底。
 */
expect fun stableDeviceId(): String

/** 按指定字符集解码响应字节（教务老系统常用 GBK/GB2312）；不支持时由实现回退 UTF-8。 */
expect fun decodeBytesWithCharset(bytes: ByteArray, charset: String): String

/** 按指定字符集编码文本（老教务表单的 GBK 中文参数）；不支持时由实现回退 UTF-8。 */
expect fun encodeStringWithCharset(text: String, charset: String): ByteArray

/**
 * 平台图像解码结果（行优先 ARGB，0xAARRGGBB）。
 * 验证码识别等像素级能力只认这一中间格式，不把平台 Bitmap/UIImage 泄漏进 commonMain。
 */
internal class PlatformImage(val width: Int, val height: Int, val pixels: IntArray)

/** 解码 JPEG / PNG 等平台支持的图片字节；失败返回 null。GIF 走 commonMain 的纯 Kotlin 解码。 */
internal expect fun decodePlatformImage(bytes: ByteArray): PlatformImage?
