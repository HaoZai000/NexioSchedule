/**
 * 语言卡片参数直接读 ROM（com.android.provision）的 language_list_item_view 资源。
 * 原版框架玻璃在语言页不透明背景下不可见，Compose 侧仅复刻颜色 / 圆角 / 描边 / 字号。
 */
package com.haooz.chedule.ui.activities.oobe

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal actual fun rememberHyperOSCardSpec(): HyperOSCardSpec? {
    val context = LocalContext.current
    return remember(context) { HyperOSCardSpecLoader.load(context) }
}

private object HyperOSCardSpecLoader {
    private const val TAG = "HyperOSCardSpec"
    private const val PKG = "com.android.provision"

    private var loaded = false
    private var cached: HyperOSCardSpec? = null

    fun load(context: Context): HyperOSCardSpec? {
        if (loaded) return cached
        loaded = true
        cached = try {
            val pkg = context.createPackageContext(
                PKG,
                Context.CONTEXT_INCLUDE_CODE or Context.CONTEXT_IGNORE_SECURITY,
            )
            val res = pkg.resources
            val density = res.displayMetrics.density

            fun idOf(name: String, type: String): Int = res.getIdentifier(name, type, PKG)

            // 卡片底色：bindLanguageRow 在玻璃可用时使用 miuix_default_color_container_list_light
            val bgId = idOf("miuix_default_color_container_list_light", "color")
                .takeIf { it != 0 } ?: 0x7f060504
            val bgColor = runCatching { res.getColor(bgId, null) }.getOrDefault(0xD9FFFFFF.toInt())

            // textAppearance @0x7f110114
            var textSizePx = 17f * density
            var textColor = 0xFF1A1A1A.toInt()
            runCatching {
                val a = pkg.obtainStyledAttributes(
                    0x7f110114,
                    intArrayOf(android.R.attr.textSize, android.R.attr.textColor),
                )
                textSizePx = a.getDimension(0, textSizePx)
                textColor = a.getColor(1, textColor)
                a.recycle()
            }

            val radiusDp = (res.getDimension(0x7f070499) / density).takeIf { it in 0f..40f } ?: 20f
            val strokeDp = runCatching {
                res.getDimension(idOf("provision_glass_card_stroke_width", "dimen")) / density
            }.getOrDefault(0.7f).takeIf { it in 0f..4f } ?: 0.7f
            val heightDp = (res.getDimension(0x7f0700DE) / density).takeIf { it in 40f..90f } ?: 60f
            val paddingHDp = (res.getDimension(0x7f0700D5) / density).takeIf { it in 0f..40f } ?: 18f
            val textSp = (textSizePx / density).takeIf { it in 12f..30f } ?: 17f

            HyperOSCardSpec(
                cornerRadius = radiusDp.dp,
                strokeWidth = strokeDp.dp,
                height = heightDp.dp,
                paddingH = paddingHDp.dp,
                backgroundColor = Color(bgColor),
                textSize = textSp.sp,
                textColor = Color(textColor),
            ).also { Log.d(TAG, "spec=$it") }
        } catch (t: Throwable) {
            Log.w(TAG, "load failed: ${t.message}")
            null
        }
        return cached
    }
}
