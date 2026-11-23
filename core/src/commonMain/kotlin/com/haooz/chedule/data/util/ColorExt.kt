package com.haooz.chedule.data.util

/** RGB ↔ HSV 的 AOSP 纯数学移植；舍入路径须与 AOSP 一致，否则颜色差 1/255。 */

/** @param result 长度≥3：[0]色相 [1]饱和度 [2]明度，对应 AOSP RGBToHSV。 */
fun rgbToHsv(red: Int, green: Int, blue: Int, result: FloatArray) {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val v = max / 255f
    // AOSP: float delta = max - min（int 相减后转 float，后续 (g-b)/delta 是浮点除法）
    val delta = (max - min).toFloat()
    val s = if (max == 0) 0f else delta / max

    if (max == min) {
        result[0] = 0f
    } else {
        var h = if (red == max) {
            (green - blue) / delta
        } else if (green == max) {
            2f + (blue - red) / delta
        } else {
            4f + (red - green) / delta
        }
        h *= 60f
        if (h < 0f) h += 360f
        result[0] = h
    }
    result[1] = s
    result[2] = v
}

/**
 * HSV → 打包 ARGB（alpha=0xFF）。对应 AOSP `Color.HSVToColor(hsv)`。
 * 通道用 AOSP 同款向零截断（`(v * 255f).toInt()`）。
 */
fun hsvToRgb(hsv: FloatArray): Int {
    val h = hsv[0]
    val s = hsv[1]
    val v = hsv[2]

    if (s == 0f) {
        val vint = (v * 255f).toInt()
        return (0xFF shl 24) or (vint shl 16) or (vint shl 8) or vint
    }

    val h60 = h / 60f
    val i = h60.toInt()
    val f = h60 - i
    val p = v * (1f - s)
    val q = v * (1f - s * f)
    val t = v * (1f - s * (1f - f))
    val r: Int
    val g: Int
    val b: Int
    when (i) {
        0 -> { r = (v * 255f).toInt(); g = (t * 255f).toInt(); b = (p * 255f).toInt() }
        1 -> { r = (q * 255f).toInt(); g = (v * 255f).toInt(); b = (p * 255f).toInt() }
        2 -> { r = (p * 255f).toInt(); g = (v * 255f).toInt(); b = (t * 255f).toInt() }
        3 -> { r = (p * 255f).toInt(); g = (q * 255f).toInt(); b = (v * 255f).toInt() }
        4 -> { r = (t * 255f).toInt(); g = (p * 255f).toInt(); b = (v * 255f).toInt() }
        5 -> { r = (v * 255f).toInt(); g = (p * 255f).toInt(); b = (q * 255f).toInt() }
        // AOSP HSVToColor 对 i 越界直接返回 0（不透明黑之外的非法值），这里对齐
        else -> return 0
    }
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}
