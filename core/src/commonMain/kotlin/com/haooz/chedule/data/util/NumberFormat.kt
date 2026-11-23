package com.haooz.chedule.data.util

import kotlin.math.abs
import kotlin.math.roundToInt

/** 一位小数展示格式：跨平台等价 %.1f（HALF_UP）；String.format 为 JVM 专有且按 Locale 输出。 */
fun Float.formatOneDecimal(): String {
    val scaled = (this * 10f).roundToInt()
    val sign = if (scaled < 0) "-" else ""
    val magnitude = abs(scaled)
    return "$sign${magnitude / 10}.${magnitude % 10}"
}
