@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.haooz.chedule.data

import com.haooz.chedule.data.platform.AppFiles
import com.haooz.chedule.data.platform.AppFile
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.haooz.chedule.data.util.ignoreFailure
import kotlinx.cinterop.useContents
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Rect
import platform.UIKit.UIScreen

/**
 * iOS 壁纸后端。CMP `ImageBitmap` 在 iOS 就是 skia 对象，无公开 `ImageBitmap ⇄ UIImage` 转换，
 * 故 encode 走 `ImageBitmap → skia Bitmap → encodeToData`。文件名仍是 `appearance_wallpaper.webp`（数据兼容契约，Android 同路径）
 * 但 iOS 存 JPEG：格式按内容识别不看扩展名，iOS 无存量 webp、skia WEBP 编码在 iOS 不可用。
 */
internal class IosWallpaperBackend : WallpaperBackend {

    override suspend fun decode(bytes: ByteArray): ImageBitmap? {
        if (bytes.isEmpty()) return null
        return try {
            Image.makeFromEncoded(bytes).toComposeImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * 同步取壁纸，供首帧使用（注入到 `WallpaperStore.synchronousLoader`）。
     *
     * 读盘 + skia 解码本身就是同步的，[decode] 只是为了满足接口才标 suspend。
     * 首帧前必须拿到，否则先画一帧底色再跳成用户设定。
     *
     * 解码结果按原始像素缓存一份（[RAW_CACHE]）：壁纸只在换图时变，每次启动重解 JPEG 是纯浪费。
     */
    fun loadNow(): ImageBitmap? {
        val source = AppFiles.root.resolve(WallpaperStore.FILE_NAME)
        val cache = AppFiles.root.resolve(RAW_CACHE)
        // 壁纸已被清掉但像素缓存还在：作废，否则会读回一张已经删掉的壁纸
        if (cache.exists() && !source.exists()) ignoreFailure { cache.delete() }
        decodeRaw(cache)?.let { return it }
        if (!source.exists()) return null
        return try {
            Image.makeFromEncoded(source.readBytes()).toComposeImageBitmap().also { saveRaw(it, cache) }
        } catch (_: Exception) {
            null
        }
    }

    /** 写原始像素缓存；失败静默，读取侧会按头部宽高校验，写坏只退化成重解一次。 */
    private fun saveRaw(image: ImageBitmap, file: AppFile) {
        val n32 = n32Bitmap(image) ?: return
        NexioNative.writeRaw(file.path, n32)
    }

    /** 读原始像素缓存；不存在 / 损坏 / 尺寸对不上返回 null，由调用方回落到解码。 */
    private fun decodeRaw(file: AppFile): ImageBitmap? = runCatching {
        if (!file.exists()) return@runCatching null
        val (w, h) = NexioNative.rawCacheSize(file.path) ?: return@runCatching null
        val bitmap = Bitmap().apply { allocN32Pixels(w, h) }
        if (!NexioNative.readRaw(file.path, bitmap)) return@runCatching null
        // toComposeImageBitmap 的接收者是 skia Image，不是 Bitmap（与 encode/scale 同一条转换）
        Image.makeFromBitmap(bitmap).toComposeImageBitmap()
    }.getOrNull()

    companion object {
        /** 解码结果的原始像素缓存（纯派生数据，删了只是多解一次） */
        private const val RAW_CACHE = "appearance_wallpaper.pixels"
    }

    override suspend fun encode(image: ImageBitmap, quality: Int): ByteArray? {
        val w = image.width
        val h = image.height
        if (w <= 0 || h <= 0) return null
        return try {
            val skiaBitmap = n32Bitmap(image) ?: return null
            Image.makeFromBitmap(skiaBitmap)
                .encodeToData(EncodedImageFormat.JPEG, quality.coerceIn(1, 100))
                ?.bytes
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun scale(
        image: ImageBitmap,
        width: Int,
        height: Int,
    ): ImageBitmap {
        if (width <= 0 || height <= 0) return image
        if (image.width == width && image.height == height) return image
        return try {
            val src = n32Bitmap(image) ?: return image
            val dst = Bitmap().apply { allocN32Pixels(width, height) }
            Canvas(dst).drawImageRect(
                image = Image.makeFromBitmap(src),
                src = Rect.makeWH(image.width.toFloat(), image.height.toFloat()),
                dst = Rect.makeWH(width.toFloat(), height.toFloat()),
            )
            Image.makeFromBitmap(dst).toComposeImageBitmap()
        } catch (_: Exception) {
            image
        }
    }

    override fun screenBoundsPx(): Pair<Int, Int> {
        val bounds = UIScreen.mainScreen.bounds
        val scale = UIScreen.mainScreen.scale
        // CGRect 是 C 值类型，必须用 useContents 才能读字段
        var w = 0
        var h = 0
        bounds.useContents {
            w = (size.width * scale).toInt()
            h = (size.height * scale).toInt()
        }
        // 方向感知：与 Android 同口径，横图 cover 竖屏时不再砍高度
        return w to h
    }

    /** 取 N32 视图供编码 / 缩放 / 写缓存；已是 N32 则零拷贝复用，非常规色彩类型走兜底。 */
    private fun n32Bitmap(image: ImageBitmap): Bitmap? {
        // asSkiaBitmap 对非位图支撑的实现会抛，异常一律退回兜底
        val src = runCatching { image.asSkiaBitmap() }.getOrNull() ?: return n32BitmapSlow(image)
        val colorType = runCatching { src.peekPixels() }.getOrNull()?.info?.colorInfo?.colorType
        if (colorType == ColorType.BGRA_8888) return src
        if (colorType == ColorType.RGBA_8888) {
            // 小端下 N32 即 BGRA，RGBA 来源要换 R/B
            val n32 = Bitmap().apply { allocN32Pixels(image.width, image.height) }
            return if (NexioNative.copyPixels(image, n32, swapRb = true)) n32 else null
        }
        return n32BitmapSlow(image)
    }

    /** 兜底：非常规色彩类型（F16 等）时逐像素打包，正常解码路径不会走到。 */
    private fun n32BitmapSlow(image: ImageBitmap): Bitmap? {
        val w = image.width
        val h = image.height
        if (w <= 0 || h <= 0) return null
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
        // Int 小端展开成 ByteArray：与 skia N32 的内存布局一致
        val bytes = ByteArray(w * h * 4)
        for (i in pixels.indices) {
            val p = pixels[i]
            bytes[i * 4] = (p and 0xFF).toByte()
            bytes[i * 4 + 1] = ((p shr 8) and 0xFF).toByte()
            bytes[i * 4 + 2] = ((p shr 16) and 0xFF).toByte()
            bytes[i * 4 + 3] = ((p shr 24) and 0xFF).toByte()
        }
        return Bitmap().apply {
            allocN32Pixels(w, h)
            installPixels(bytes)
        }
    }
}
