package com.haooz.chedule.data

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.UIntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.cstr
import kotlinx.cinterop.get
import kotlinx.cinterop.interpretCPointer
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import nexio.NexioLevel
import nexio.nexio_build_pyramid
import nexio.nexio_copy_rows
import nexio.nexio_free_levels
import nexio.nexio_is_light_bgra
import nexio.nexio_is_light_rgba
import nexio.nexio_raw_cache_size
import nexio.nexio_read_raw_cache
import nexio.nexio_write_raw_cache
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorType
import platform.posix.memcpy

/**
 * iOS 侧 Rust 像素算子绑定（C ABI）。
 *
 * 与 Android JNI 同源同一份实现；`.a` 由 `:ui-shared` 的 Gradle 任务用 cargo 编译。
 * 接柔光玻璃金字塔、壁纸测光、像素搬运与原始缓存读写。
 */
@OptIn(ExperimentalForeignApi::class)
object NexioNative {

    /**
     * 生成金字塔第 1 级至第 `levelCount - 1` 级。
     *
     * @return null 表示参数非法或本地库返回失败，调用方应回退到 Kotlin 实现
     */
    fun buildPyramid(
        pixels: IntArray,
        width: Int,
        height: Int,
        levelCount: Int,
        blurRadius: Int,
    ): Array<IntArray>? {
        if (width <= 0 || height <= 0 || levelCount <= 1) return null
        if (pixels.size < width * height) return null
        val capacity = levelCount - 1
        return memScoped {
            val out = allocArray<NexioLevel>(capacity)
            var written = 0u
            pixels.usePinned { src ->
                written = nexio_build_pyramid(
                    src.addressOf(0).reinterpret(),
                    width.toUInt(),
                    height.toUInt(),
                    levelCount.toUInt(),
                    blurRadius.toUInt(),
                    out,
                    capacity.toUInt(),
                )
            }
            if (written == 0u) return@memScoped null
            val result = Array(written.toInt()) { index ->
                val level = out[index]
                val len = (level.width * level.height).toInt()
                IntArray(len).also { dst ->
                    dst.usePinned { pinned ->
                        memcpy(pinned.addressOf(0), level.pixels, (len * 4).toULong())
                    }
                }
            }
            nexio_free_levels(out, written)
            result
        }
    }


    /** 把 [source] 的像素拷进 [target]（尺寸须一致）；`swapRb` 用于 RGBA 来源。 */
    fun copyPixels(source: ImageBitmap, target: Bitmap, swapRb: Boolean): Boolean {
        val src = source.asSkiaBitmap()
        if (src.width != target.width || src.height != target.height) return false
        val srcPixmap = runCatching { src.peekPixels() }.getOrNull() ?: return false
        val dstPixmap = runCatching { target.peekPixels() }.getOrNull() ?: return false
        val srcAddr = interpretCPointer<UByteVar>(srcPixmap.addr) ?: return false
        val dstAddr = interpretCPointer<UByteVar>(dstPixmap.addr) ?: return false
        return nexio_copy_rows(
            srcAddr,
            srcPixmap.rowBytes.toUInt(),
            dstAddr,
            dstPixmap.rowBytes.toUInt(),
            src.width.toUInt(),
            src.height.toUInt(),
            swapRb,
        )
    }

    /** 把 [bitmap] 写成壁纸原始缓存（大端宽高 + 逐行像素）。 */
    fun writeRaw(path: String, bitmap: Bitmap): Boolean {
        val pixmap = runCatching { bitmap.peekPixels() }.getOrNull() ?: return false
        val addr = interpretCPointer<UByteVar>(pixmap.addr) ?: return false
        return memScoped {
            nexio_write_raw_cache(
                path.cstr.ptr,
                addr,
                pixmap.info.width.toUInt(),
                pixmap.info.height.toUInt(),
                pixmap.rowBytes.toUInt(),
            )
        }
    }

    /** 只读缓存头部的宽高；文件缺失或头部非法返回 null。 */
    fun rawCacheSize(path: String): Pair<Int, Int>? = memScoped {
        val width = alloc<UIntVar>()
        val height = alloc<UIntVar>()
        if (!nexio_raw_cache_size(path.cstr.ptr, width.ptr, height.ptr)) {
            return@memScoped null
        }
        width.value.toInt() to height.value.toInt()
    }

    /** 把缓存正文读进 [bitmap] 的像素内存。 */
    fun readRaw(path: String, bitmap: Bitmap): Boolean {
        val pixmap = runCatching { bitmap.peekPixels() }.getOrNull() ?: return false
        val addr = interpretCPointer<UByteVar>(pixmap.addr) ?: return false
        return memScoped {
            nexio_read_raw_cache(
                path.cstr.ptr,
                addr,
                pixmap.info.width.toUInt(),
                pixmap.info.height.toUInt(),
                pixmap.rowBytes.toUInt(),
            )
        }
    }

    /**
     * 16×16 网格测光：直接读 Skia 位图内存，不复制整图。
     *
     * @return null 表示位图不可直接读、通道序不支持或本地库返回失败
     */
    fun measureLightness(image: ImageBitmap): Boolean? {
        val pixmap = runCatching { image.asSkiaBitmap().peekPixels() }.getOrNull() ?: return null
        val addr = interpretCPointer<UByteVar>(pixmap.addr) ?: return null
        val width = pixmap.info.width.toUInt()
        val height = pixmap.info.height.toUInt()
        val stride = pixmap.rowBytes.toUInt()
        // Skia 的 N32 在小端即 BGRA_8888；Compose ImageBitmap 默认就是这一种。
        val result = when (pixmap.info.colorInfo.colorType) {
            ColorType.BGRA_8888 -> nexio_is_light_bgra(addr, width, height, stride)
            ColorType.RGBA_8888 -> nexio_is_light_rgba(addr, width, height, stride)
            else -> return null
        }
        return if (result < 0) null else result == 1
    }
}
