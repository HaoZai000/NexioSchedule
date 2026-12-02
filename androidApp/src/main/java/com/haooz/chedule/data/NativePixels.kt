package com.haooz.chedule.data

import android.graphics.Bitmap

/**
 * Rust 像素算子入口。
 *
 * 本地库是构建期强制项；[available] 只兜住 `.so` 加载异常，避免 UnsatisfiedLinkError 崩溃。
 * native 方法名须与 lib.rs 的导出符号一致。
 */
object NativePixels {

    val available: Boolean = runCatching {
        System.loadLibrary("nexio_native")
        true
    }.getOrDefault(false)

    /** JNI：直接在位图内存上就地模糊（`AndroidBitmap_lockPixels`，零拷贝）。 */
    @JvmStatic
    external fun blurBitmapInPlace(bitmap: Bitmap, radius: Int): Boolean

    /** 就地模糊；false 表示未执行，调用方保持原图。 */
    fun blur(bitmap: Bitmap, radius: Int): Boolean =
        available && runCatching {
            blurBitmapInPlace(bitmap, radius)
        }.getOrDefault(false)

    /** JNI：柔光玻璃壁纸金字塔（第 0 级 + 逐级 1/2 降采样 + 三轮盒式模糊）。 */
    @JvmStatic
    external fun backdropPyramid(
        pixels: IntArray,
        width: Int,
        height: Int,
        levelCount: Int,
        blurRadius: Int,
    ): Array<IntArray>?

    /** 生成金字塔各层；null 表示未执行。 */
    fun buildBackdropPyramid(
        pixels: IntArray,
        width: Int,
        height: Int,
        levelCount: Int,
        blurRadius: Int,
    ): Array<IntArray>? =
        if (!available) {
            null
        } else {
            runCatching {
                backdropPyramid(pixels, width, height, levelCount, blurRadius)
            }.getOrNull()
        }

    /** JNI：原始像素缓存直接读进位图。 */
    @JvmStatic
    external fun readRawCache(path: String, bitmap: Bitmap): Boolean

    /** 读取缓存；false 表示失败，调用方应作废该缓存。 */
    fun readRawInto(path: String, bitmap: Bitmap): Boolean =
        available && runCatching { readRawCache(path, bitmap) }.getOrDefault(false)

    /** JNI：位图直接写成原始像素缓存。 */
    @JvmStatic
    external fun writeRawCache(path: String, bitmap: Bitmap): Boolean

    /** 写缓存；false 只影响下次启动速度。 */
    fun writeRawFrom(path: String, bitmap: Bitmap): Boolean =
        available && runCatching { writeRawCache(path, bitmap) }.getOrDefault(false)

    /** JNI：顶栏条带主色，直读位图内存做 4bit/通道直方图。 */
    @JvmStatic
    external fun pickDominantColorNative(bitmap: Bitmap, prevColor: Int, hasPrev: Boolean): Int

    /**
     * 取主色 `0xFFRRGGBB`；0 表示未执行，调用方保持原样。
     *
     * [hasPrev] 为 false 时不做滞回：颜色作为有符号 int 恒为负（白色即 -1），没法用哨兵表示「没有上一帧」。
     */
    fun pickDominantColor(bitmap: Bitmap, prevColor: Int, hasPrev: Boolean): Int =
        if (!available) {
            0
        } else {
            runCatching { pickDominantColorNative(bitmap, prevColor, hasPrev) }.getOrDefault(0)
        }

    /** JNI：采样位图内存判断明暗（16×16 网格加权亮度）。 */
    @JvmStatic
    external fun measureLightnessIsLight(bitmap: Bitmap): Int

    /** 亮 true / 暗 false / 不可用 null。 */
    fun measureLightness(bitmap: Bitmap): Boolean? =
        if (!available) {
            null
        } else {
            runCatching { measureLightnessIsLight(bitmap) }
                .getOrNull()
                ?.takeIf { it >= 0 }
                ?.let { it == 1 }
        }
}
