package com.haooz.chedule.desktop

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import java.io.File
import org.jetbrains.skia.ColorType

/**
 * 桌面侧 Rust 像素算子绑定（C ABI，经 JNA 调用）。
 *
 * 与 Android JNI / iOS / 鸿蒙是同一份 crate；`.so` / `.dylib` / `.dll` 由
 * `:desktopApp:buildRustDesktop` 按宿主系统编译后打进 resources。
 */
internal object DesktopNative {

    /** `NexioLevel { uint32_t* pixels; uint32_t width; uint32_t height; }` 在 64 位下的对齐大小。 */
    private const val LEVEL_SIZE = 16L
    private const val WIDTH_OFFSET = 8L
    private const val HEIGHT_OFFSET = 12L

    private interface Lib : Library {
        fun nexio_build_pyramid(
            src: IntArray,
            width: Int,
            height: Int,
            levelCount: Int,
            blurRadius: Int,
            out: Pointer,
            capacity: Int,
        ): Int

        fun nexio_free_levels(levels: Pointer, count: Int)

        fun nexio_is_light_bgra(pixels: Pointer, width: Int, height: Int, stride: Int): Int

        fun nexio_is_light_rgba(pixels: Pointer, width: Int, height: Int, stride: Int): Int
    }

    private val lib: Lib? = runCatching {
        Native.load(extractLibrary(), Lib::class.java)
    }.getOrNull()

    val available: Boolean get() = lib != null

    /**
     * 生成金字塔第 1 级至第 `levelCount - 1` 级；null 表示本地库不可用或调用失败。
     */
    fun buildPyramid(
        pixels: IntArray,
        width: Int,
        height: Int,
        levelCount: Int,
        blurRadius: Int,
    ): Array<IntArray>? {
        val lib = lib ?: return null
        if (width <= 0 || height <= 0 || levelCount <= 1) return null
        if (pixels.size < width * height) return null
        val capacity = levelCount - 1
        val out = Memory(capacity * LEVEL_SIZE)
        out.clear()
        var written = 0
        try {
            written = lib.nexio_build_pyramid(
                pixels, width, height, levelCount, blurRadius, out, capacity,
            )
            if (written <= 0) return null
            return Array(written) { index ->
                val base = index * LEVEL_SIZE
                val levelWidth = out.getInt(base + WIDTH_OFFSET)
                val levelHeight = out.getInt(base + HEIGHT_OFFSET)
                out.getPointer(base).getIntArray(0, levelWidth * levelHeight)
            }
        } finally {
            if (written > 0) lib.nexio_free_levels(out, written)
        }
    }

    /**
     * 16×16 网格测光：直接读 Skia 位图内存，不复制整图。
     *
     * @return null 表示位图不可直接读、通道序不支持或本地库返回失败
     */
    fun measureLightness(image: ImageBitmap): Boolean? {
        val lib = lib ?: return null
        val pixmap = runCatching { image.asSkiaBitmap().peekPixels() }.getOrNull() ?: return null
        val address = pixmap.addr
        if (address == 0L) return null
        val pixels = Pointer(address)
        val width = pixmap.info.width
        val height = pixmap.info.height
        val stride = pixmap.rowBytes
        // Skia 的 N32 在小端即 BGRA_8888；Compose ImageBitmap 默认就是这一种。
        val result = when (pixmap.info.colorInfo.colorType) {
            ColorType.BGRA_8888 -> lib.nexio_is_light_bgra(pixels, width, height, stride)
            ColorType.RGBA_8888 -> lib.nexio_is_light_rgba(pixels, width, height, stride)
            else -> return null
        }
        return if (result < 0) null else result == 1
    }

    /** 把打进 resources 的本地库解压到临时目录：JNA 按绝对路径加载，避免依赖 java.library.path。 */
    private fun extractLibrary(): String {
        val os = System.getProperty("os.name")
        val name = when {
            os.startsWith("Windows", ignoreCase = true) -> "nexio_native.dll"
            os.startsWith("Mac", ignoreCase = true) -> "libnexio_native.dylib"
            else -> "libnexio_native.so"
        }
        val stream = DesktopNative::class.java.classLoader.getResourceAsStream("native/$name")
            ?: error("缺少 Rust 本地库 native/$name：先执行 :desktopApp:buildRustDesktop")
        val file = File.createTempFile("nexio-native-", "-$name")
        stream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
        file.deleteOnExit()
        return file.absolutePath
    }
}
