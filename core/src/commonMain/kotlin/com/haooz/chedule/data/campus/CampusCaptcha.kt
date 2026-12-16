package com.haooz.chedule.data.campus

import com.haooz.chedule.data.util.optInt
import com.haooz.chedule.data.util.optString
import kotlinx.serialization.json.JsonObject
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * 功能包声明的验证码模型（协议 v2 扩展 `captcha_models`）。
 *
 * 应用只提供通用推理原语（`captcha(image, modelName)` 表达式 + GIF 解码 + 线性分类），
 * 具体教务系统的字符集、切字几何参数与权重都由功能包下发，不再内嵌任何学校/厂商专属模型。
 *
 * `type: "linear_char"` 的识别算法：
 * - 按 `char_count` 个字符位置把验证码位图切成等宽窗口（窗口宽 `2*piece + 2*pad`，
 *   `piece = (width - margin_x) / (2 * char_count)`），逐行取灰度（0..1，越界补 0）；
 * - 每窗口特征为 `[1, 灰度像素...]`，与 `classes × feature_count` 的权重矩阵做点积取最大值；
 * - 输出字符取 `alphabet[最大类下标]`。
 */
class CampusCaptchaModel(
    val name: String,
    val alphabet: String,
    val charCount: Int,
    val marginX: Int,
    val pad: Int,
    val top: Int,
    val bottom: Int,
    internal val weights: FloatArray,
) {
    val featureCount: Int = weights.size / alphabet.length

    companion object {
        const val TYPE_LINEAR_CHAR = "linear_char"
        private const val MAX_WEIGHTS_BYTES = 4 * 1024 * 1024

        @OptIn(ExperimentalEncodingApi::class)
        fun parse(name: String, obj: JsonObject): CampusCaptchaModel {
            val type = obj.optString("type").trim().ifBlank { TYPE_LINEAR_CHAR }
            require(type == TYPE_LINEAR_CHAR) { "不支持的验证码模型类型：$type" }
            val alphabet = obj.optString("alphabet").trim()
            require(alphabet.isNotEmpty()) { "验证码模型 $name 缺少 alphabet" }
            require(alphabet.toSet().size == alphabet.length) { "验证码模型 $name 的 alphabet 有重复字符" }
            val charCount = obj.optInt("char_count", 0)
            require(charCount in 1..8) { "验证码模型 $name 的 char_count 不合法" }
            val marginX = obj.optInt("margin_x", 0).also { require(it in 0..256) }
            val pad = obj.optInt("pad", 0).also { require(it in 0..32) }
            val top = obj.optInt("top", 0).also { require(it in 0..64) }
            val bottom = obj.optInt("bottom", 0).also { require(it in 0..64) }
            val raw = obj.optString("weights_base64").trim()
            require(raw.isNotEmpty()) { "验证码模型 $name 缺少 weights_base64" }
            val bytes = runCatching { Base64.decode(raw) }.getOrElse { throw IllegalArgumentException("验证码模型 $name 的权重不是合法 base64") }
            require(bytes.isNotEmpty() && bytes.size <= MAX_WEIGHTS_BYTES && bytes.size % 4 == 0) {
                "验证码模型 $name 的权重长度不合法"
            }
            val totalFloats = bytes.size / 4
            require(totalFloats % alphabet.length == 0) { "验证码模型 $name 的权重数量与 alphabet 不匹配" }
            require(totalFloats / alphabet.length >= 2) { "验证码模型 $name 的权重过少" }
            val weights = FloatArray(totalFloats)
            for (i in 0 until totalFloats) {
                val offset = i * 4
                val bits = (bytes[offset].toInt() and 0xFF) or
                    ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
                    ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
                    ((bytes[offset + 3].toInt() and 0xFF) shl 24)
                weights[i] = Float.fromBits(bits)
            }
            return CampusCaptchaModel(name, alphabet, charCount, marginX, pad, top, bottom, weights)
        }
    }
}

/** 通用线性字符验证码识别器：只依赖 [CampusCaptchaModel] 与 GIF 解码。 */
internal object LinearCaptchaRecognizer {
    fun recognize(bytes: ByteArray, model: CampusCaptchaModel): String {
        val bitmap = GifDecoder.decode(bytes) ?: return ""
        return runCatching { recognizeBitmap(bitmap, model) }.getOrElse { "" }
    }

    private fun recognizeBitmap(bitmap: GifBitmap, model: CampusCaptchaModel): String {
        val width = bitmap.width
        val height = bitmap.height
        val classCount = model.alphabet.length
        val charCount = model.charCount
        val pad = model.pad
        val top = model.top
        val rows = height - top - model.bottom
        val piece = (width - model.marginX) / (2 * charCount)
        if (piece <= 0 || rows <= 1) return ""
        val windowWidth = 2 * piece + 2 * pad
        val featureCount = model.featureCount
        if (featureCount != 1 + windowWidth * rows) return ""

        val out = StringBuilder(charCount)
        val x = FloatArray(featureCount)
        for (k in 0 until charCount) {
            val center = 2 * pad + piece * (2 * k + 1)
            x[0] = 1f
            var index = 1
            for (j in top until height - model.bottom) {
                for (i in center - (piece + pad) until center + (piece + pad)) {
                    if (i !in 0 until width || j !in 0 until height) {
                        x[index++] = 0f
                        continue
                    }
                    val argb = bitmap.pixels[j * width + i]
                    val red = (argb shr 16) and 0xFF
                    val green = (argb shr 8) and 0xFF
                    val blue = argb and 0xFF
                    val grey = (red * 30 + green * 59 + blue * 11 + 50) / 100
                    x[index++] = grey / 255f
                }
            }
            var best = 0
            var bestScore = -Float.MAX_VALUE
            for (clazz in 0 until classCount) {
                val base = clazz * featureCount
                var score = 0f
                for (t in 0 until featureCount) score += model.weights[base + t] * x[t]
                if (score > bestScore) {
                    bestScore = score
                    best = clazz
                }
            }
            out.append(model.alphabet[best])
        }
        return out.toString()
    }
}