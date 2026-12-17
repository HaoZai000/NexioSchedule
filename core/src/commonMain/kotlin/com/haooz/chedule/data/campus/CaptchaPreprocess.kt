package com.haooz.chedule.data.campus

/**
 * 验证码通用预处理：转灰度（0..255）→ 可选反色 → 可选自动对比度 → 可选二值化（阈值 / Otsu）→ 归一化 0..1。
 *
 * `threshold` 映射：`value <= threshold ? 0f : 1f`（亮=1）；`-1` 表示 Otsu 自动阈值。
 */
internal object CaptchaPreprocess {
    fun gray(bitmap: GifBitmap, model: CampusCaptchaModel): FloatArray {
        val n = bitmap.width * bitmap.height
        val values = FloatArray(n)
        var minValue = 255
        var maxValue = 0
        for (i in 0 until n) {
            val argb = bitmap.pixels[i]
            val red = (argb shr 16) and 0xFF
            val green = (argb shr 8) and 0xFF
            val blue = argb and 0xFF
            var value = ((red * 30 + green * 59 + blue * 11 + 50) / 100).toFloat()
            if (model.invert) value = 255f - value
            values[i] = value
            val v = value.toInt()
            if (v < minValue) minValue = v
            if (v > maxValue) maxValue = v
        }
        if (model.autoContrast && maxValue > minValue) {
            val scale = 255f / (maxValue - minValue).toFloat()
            for (i in 0 until n) values[i] = (values[i] - minValue) * scale
        }
        val threshold = model.threshold
        if (threshold != null) {
            val cut = if (threshold < 0) otsu(values) else threshold
            for (i in 0 until n) values[i] = if (values[i] <= cut) 0f else 255f
        }
        for (i in 0 until n) values[i] = values[i] / 255f
        return values
    }

    fun resize(gray: FloatArray, srcWidth: Int, srcHeight: Int, dstWidth: Int, dstHeight: Int): FloatArray {
        if (srcWidth == dstWidth && srcHeight == dstHeight) return gray
        val out = FloatArray(dstWidth * dstHeight)
        val scaleX = srcWidth.toFloat() / dstWidth
        val scaleY = srcHeight.toFloat() / dstHeight
        val maxX = (srcWidth - 1).toFloat()
        val maxY = (srcHeight - 1).toFloat()
        for (y in 0 until dstHeight) {
            val sy = ((y + 0.5f) * scaleY - 0.5f).coerceIn(0f, maxY)
            val y0 = sy.toInt()
            val y1 = minOf(y0 + 1, srcHeight - 1)
            val fy = sy - y0
            for (x in 0 until dstWidth) {
                val sx = ((x + 0.5f) * scaleX - 0.5f).coerceIn(0f, maxX)
                val x0 = sx.toInt()
                val x1 = minOf(x0 + 1, srcWidth - 1)
                val fx = sx - x0
                val g00 = gray[y0 * srcWidth + x0]
                val g10 = gray[y0 * srcWidth + x1]
                val g01 = gray[y1 * srcWidth + x0]
                val g11 = gray[y1 * srcWidth + x1]
                val top = g00 + (g10 - g00) * fx
                val bottom = g01 + (g11 - g01) * fx
                out[y * dstWidth + x] = top + (bottom - top) * fy
            }
        }
        return out
    }

    private fun otsu(values: FloatArray): Int {
        val hist = IntArray(256)
        for (v in values) hist[v.toInt().coerceIn(0, 255)]++
        val total = values.size
        var sumAll = 0.0
        for (i in 0..255) sumAll += i.toDouble() * hist[i]
        var weightBack = 0
        var sumBack = 0.0
        var bestVar = -1.0
        var bestThreshold = 128
        for (t in 0..255) {
            weightBack += hist[t]
            if (weightBack == 0) continue
            val weightFore = total - weightBack
            if (weightFore == 0) break
            sumBack += t.toDouble() * hist[t]
            val meanBack = sumBack / weightBack
            val meanFore = (sumAll - sumBack) / weightFore
            val diff = meanBack - meanFore
            val between = weightBack.toDouble() * weightFore * diff * diff
            if (between > bestVar) {
                bestVar = between
                bestThreshold = t
            }
        }
        return bestThreshold
    }
}
