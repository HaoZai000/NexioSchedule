package com.haooz.chedule.data.campus

import com.haooz.chedule.data.platform.PlatformImage
import com.haooz.chedule.data.platform.decodePlatformImage
import com.haooz.chedule.data.util.optBoolean
import com.haooz.chedule.data.util.optInt
import com.haooz.chedule.data.util.optString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** `cnn_char` 模型的一层网络；权重在包内按层顺序连续存放。 */
internal sealed interface CnnLayer {
    data class Conv(
        val outChannels: Int,
        val kernelSize: Int,
        val stride: Int,
        val padding: Int,
        val activation: String,
    ) : CnnLayer

    data class MaxPool(val size: Int, val stride: Int) : CnnLayer

    data class AvgPool(val size: Int, val stride: Int) : CnnLayer

    data class GlobalPool(val mode: String) : CnnLayer

    data object Dropout : CnnLayer

    data object Flatten : CnnLayer

    data class Dense(val outSize: Int, val activation: String) : CnnLayer
}

/**
 * 功能包声明的验证码模型（协议 v2 扩展 `captcha_models`）。
 *
 * 应用只提供通用推理原语（`captcha(image, modelName)` 表达式 + 图像解码 + 通用模型推理），
 * 具体教务系统的字符集、模型结构与权重都由功能包下发，不再内嵌任何学校/厂商专属模型。
 *
 * 目前支持两类：
 * - `type: "linear_char"`：固定字符窗口灰度线性分类（兼容原有正方 GIF 验证码）；
 * - `type: "cnn_char"`：输入整图灰度，按 `layers` 顺序执行通用层（conv / maxpool / avgpool /
 *   global_pool / dropout / flatten / dense），支持 `split_slots` 与通用 `preprocess`。
 */
class CampusCaptchaModel internal constructor(
    val name: String,
    val type: String,
    val alphabet: String,
    val charCount: Int,
    val marginX: Int,
    val pad: Int,
    val top: Int,
    val bottom: Int,
    val inputWidth: Int,
    val inputHeight: Int,
    /** 仅 `cnn_char`：true 时按字符槽横向切出 `char_count` 个裁剪，共享网络逐槽输出单个字符。 */
    val splitSlots: Boolean,
    val invert: Boolean,
    /** null=不二值化；-1=Otsu 自动阈值；0..255=固定阈值。 */
    val threshold: Int?,
    val autoContrast: Boolean,
    /** 权重精度：`float32`（默认）或 `float16`。 */
    val weightsDtype: String,
    internal val layers: List<CnnLayer>,
    internal val weights: FloatArray,
) {
    /** 仅 `linear_char` 使用：每个类别的特征维度（含偏置）。 */
    val featureCount: Int = if (type == TYPE_LINEAR_CHAR) weights.size / alphabet.length else 0

    companion object {
        const val TYPE_LINEAR_CHAR = "linear_char"
        const val TYPE_CNN_CHAR = "cnn_char"
        private const val MAX_WEIGHTS_BYTES = 4 * 1024 * 1024
        private const val MAX_IMAGE_PIXELS = 4_000_000L
        private const val MAX_LAYERS = 32

        @OptIn(ExperimentalEncodingApi::class)
        fun parse(name: String, obj: JsonObject): CampusCaptchaModel {
            val type = obj.optString("type").trim().ifBlank { TYPE_LINEAR_CHAR }
            return when (type) {
                TYPE_LINEAR_CHAR -> parseLinear(name, obj)
                TYPE_CNN_CHAR -> parseCnn(name, obj)
                else -> throw IllegalArgumentException("不支持的验证码模型类型：$type")
            }
        }

        private fun parseCommon(name: String, obj: JsonObject): Pair<String, Int> {
            val alphabet = obj.optString("alphabet").trim()
            require(alphabet.isNotEmpty()) { "验证码模型 $name 缺少 alphabet" }
            require(alphabet.toSet().size == alphabet.length) { "验证码模型 $name 的 alphabet 有重复字符" }
            val charCount = obj.optInt("char_count", 0)
            require(charCount in 1..8) { "验证码模型 $name 的 char_count 不合法" }
            return alphabet to charCount
        }

        private fun parseLinear(name: String, obj: JsonObject): CampusCaptchaModel {
            val (alphabet, charCount) = parseCommon(name, obj)
            val (invert, threshold, autoContrast) = parsePreprocess(name, obj)
            val weightsDtype = parseWeightsDtype(name, obj)
            val marginX = obj.optInt("margin_x", 0).also { require(it in 0..256) }
            val pad = obj.optInt("pad", 0).also { require(it in 0..32) }
            val top = obj.optInt("top", 0).also { require(it in 0..64) }
            val bottom = obj.optInt("bottom", 0).also { require(it in 0..64) }
            val raw = obj.optString("weights_base64").trim()
            require(raw.isNotEmpty()) { "验证码模型 $name 缺少 weights_base64" }
            val bytes = runCatching { Base64.decode(raw) }.getOrElse { throw IllegalArgumentException("验证码模型 $name 的权重不是合法 base64") }
            val elementSize = if (weightsDtype == WEIGHT_FLOAT16) 2 else 4
            require(bytes.isNotEmpty() && bytes.size <= MAX_WEIGHTS_BYTES && bytes.size % elementSize == 0) {
                "验证码模型 $name 的权重长度不合法"
            }
            val totalFloats = bytes.size / elementSize
            require(totalFloats % alphabet.length == 0) { "验证码模型 $name 的权重数量与 alphabet 不匹配" }
            require(totalFloats / alphabet.length >= 2) { "验证码模型 $name 的权重过少" }
            val weights = decodeFloatWeights(bytes, weightsDtype)
            return CampusCaptchaModel(
                name = name,
                type = TYPE_LINEAR_CHAR,
                alphabet = alphabet,
                charCount = charCount,
                marginX = marginX,
                pad = pad,
                top = top,
                bottom = bottom,
                inputWidth = 0,
                inputHeight = 0,
                splitSlots = false,
                invert = invert,
                threshold = threshold,
                autoContrast = autoContrast,
                weightsDtype = weightsDtype,
                layers = emptyList(),
                weights = weights,
            )
        }

        private fun parseCnn(name: String, obj: JsonObject): CampusCaptchaModel {
            val (alphabet, charCount) = parseCommon(name, obj)
            val (invert, threshold, autoContrast) = parsePreprocess(name, obj)
            val weightsDtype = parseWeightsDtype(name, obj)
            val splitSlots = obj.optBoolean("split_slots", false)
            val inputWidth = obj.optInt("input_width", 0)
            val inputHeight = obj.optInt("input_height", 0)
            require(inputWidth in 8..512 && inputHeight in 8..512) { "验证码模型 $name 的输入尺寸不合法" }
            require(inputWidth.toLong() * inputHeight <= MAX_IMAGE_PIXELS) { "验证码模型 $name 的输入尺寸过大" }
            val arr = obj["layers"] as? JsonArray
            require(arr != null && arr.isNotEmpty()) { "验证码模型 $name 缺少 layers" }
            require(arr.size <= MAX_LAYERS) { "验证码模型 $name 的 layers 过多" }

            var channels = 1
            var height = inputHeight
            var width = inputWidth
            var flattened = false
            var vectorSize = 0
            var outputSize = 0
            var expectedFloats = 0L
            val layers = ArrayList<CnnLayer>(arr.size)
            for ((index, element) in arr.withIndex()) {
                val layerObj = element as? JsonObject
                    ?: throw IllegalArgumentException("验证码模型 $name 的 layers[$index] 必须是对象")
                val op = layerObj.optString("op").trim().lowercase()
                when (op) {
                    "conv" -> {
                        require(!flattened) { "验证码模型 $name 的卷积分层不能出现在 flatten 之后" }
                        val outChannels = layerObj.optInt("out_channels", 0)
                        val kernel = layerObj.optInt("kernel", 0)
                        val stride = layerObj.optInt("stride", 1)
                        val padding = layerObj.optInt("padding", 0)
                        val activation = parseActivation(name, layerObj)
                        require(outChannels in 1..256) { "验证码模型 $name 的 conv out_channels 不合法" }
                        require(kernel in 1..7) { "验证码模型 $name 的 conv kernel 不合法" }
                        require(stride in 1..4 && padding in 0..4) { "验证码模型 $name 的 conv stride/padding 不合法" }
                        val outH = (height + 2 * padding - kernel) / stride + 1
                        val outW = (width + 2 * padding - kernel) / stride + 1
                        require(outH > 0 && outW > 0) { "验证码模型 $name 的 layers[$index] 输出尺寸无效" }
                        expectedFloats += outChannels.toLong() * (channels.toLong() * kernel * kernel + 1)
                        layers.add(CnnLayer.Conv(outChannels, kernel, stride, padding, activation))
                        channels = outChannels
                        height = outH
                        width = outW
                    }

                    "maxpool" -> {
                        require(!flattened) { "验证码模型 $name 的池化层不能出现在 flatten 之后" }
                        val size = layerObj.optInt("size", 0)
                        val rawStride = layerObj.optInt("stride", 0)
                        val stride = if (rawStride == 0) size else rawStride
                        require(size in 1..4 && stride in 1..4) { "验证码模型 $name 的 maxpool 参数不合法" }
                        val outH = (height - size) / stride + 1
                        val outW = (width - size) / stride + 1
                        require(outH > 0 && outW > 0) { "验证码模型 $name 的 layers[$index] 输出尺寸无效" }
                        layers.add(CnnLayer.MaxPool(size, stride))
                        height = outH
                        width = outW
                    }

                    "avgpool" -> {
                        require(!flattened) { "验证码模型 $name 的池化层不能出现在 flatten 之后" }
                        val size = layerObj.optInt("size", 0)
                        val rawStride = layerObj.optInt("stride", 0)
                        val stride = if (rawStride == 0) size else rawStride
                        require(size in 1..4 && stride in 1..4) { "验证码模型 $name 的 avgpool 参数不合法" }
                        val outH = (height - size) / stride + 1
                        val outW = (width - size) / stride + 1
                        require(outH > 0 && outW > 0) { "验证码模型 $name 的 layers[$index] 输出尺寸无效" }
                        layers.add(CnnLayer.AvgPool(size, stride))
                        height = outH
                        width = outW
                    }

                    "global_pool" -> {
                        require(!flattened) { "验证码模型 $name 的 global_pool 不能出现在 flatten 之后" }
                        val mode = layerObj.optString("mode").trim().lowercase().ifBlank { "avg" }
                        require(mode == "avg" || mode == "max") { "验证码模型 $name 的 global_pool mode 不合法" }
                        layers.add(CnnLayer.GlobalPool(mode))
                        height = 1
                        width = 1
                    }

                    "dropout" -> {
                        layers.add(CnnLayer.Dropout)
                    }

                    "flatten" -> {
                        require(!flattened) { "验证码模型 $name 重复 flatten" }
                        flattened = true
                        vectorSize = channels * height * width
                        layers.add(CnnLayer.Flatten)
                    }

                    "dense" -> {
                        require(flattened) { "验证码模型 $name 的 dense 层前必须 flatten" }
                        val outSize = layerObj.optInt("out_size", 0)
                        val activation = parseActivation(name, layerObj)
                        require(outSize in 1..1024) { "验证码模型 $name 的 dense out_size 不合法" }
                        val inSize = if (outputSize > 0) outputSize else vectorSize
                        expectedFloats += outSize.toLong() * (inSize.toLong() + 1)
                        layers.add(CnnLayer.Dense(outSize, activation))
                        outputSize = outSize
                    }

                    else -> throw IllegalArgumentException("验证码模型 $name 不支持的 layer op：$op")
                }
            }
            require(flattened) { "验证码模型 $name 缺少 flatten 层" }
            val expectedOutput = if (splitSlots) alphabet.length else charCount * alphabet.length
            require(outputSize == expectedOutput) {
                if (splitSlots) {
                    "验证码模型 $name 的输出维度不是 alphabet.length（split_slots 模式）"
                } else {
                    "验证码模型 $name 的输出维度不是 char_count × alphabet.length"
                }
            }

            val raw = obj.optString("weights_base64").trim()
            require(raw.isNotEmpty()) { "验证码模型 $name 缺少 weights_base64" }
            val bytes = runCatching { Base64.decode(raw) }.getOrElse { throw IllegalArgumentException("验证码模型 $name 的权重不是合法 base64") }
            val elementSize = if (weightsDtype == WEIGHT_FLOAT16) 2 else 4
            require(bytes.isNotEmpty() && bytes.size <= MAX_WEIGHTS_BYTES && bytes.size % elementSize == 0) {
                "验证码模型 $name 的权重长度不合法"
            }
            val totalFloats = (bytes.size / elementSize).toLong()
            require(totalFloats == expectedFloats) {
                "验证码模型 $name 的权重数量不匹配：期望 $expectedFloats，实际 $totalFloats"
            }
            return CampusCaptchaModel(
                name = name,
                type = TYPE_CNN_CHAR,
                alphabet = alphabet,
                charCount = charCount,
                marginX = 0,
                pad = 0,
                top = 0,
                bottom = 0,
                inputWidth = inputWidth,
                inputHeight = inputHeight,
                splitSlots = splitSlots,
                invert = invert,
                threshold = threshold,
                autoContrast = autoContrast,
                weightsDtype = weightsDtype,
                layers = layers,
                weights = decodeFloatWeights(bytes, weightsDtype),
            )
        }

        private fun parseActivation(name: String, obj: JsonObject): String {
            val activation = obj.optString("activation").trim().lowercase().ifBlank { "linear" }
            require(activation in ACTIVATIONS) {
                "验证码模型 $name 不支持的激活函数：$activation"
            }
            return activation
        }

        private val ACTIVATIONS = setOf("linear", "relu", "leaky_relu", "sigmoid", "tanh")
        private const val WEIGHT_FLOAT32 = "float32"
        private const val WEIGHT_FLOAT16 = "float16"

        private fun parseWeightsDtype(name: String, obj: JsonObject): String {
            val dtype = obj.optString("weights_dtype").trim().lowercase().ifBlank { WEIGHT_FLOAT32 }
            require(dtype == WEIGHT_FLOAT32 || dtype == WEIGHT_FLOAT16) {
                "验证码模型 $name 不支持的 weights_dtype：$dtype"
            }
            return dtype
        }

        private fun parsePreprocess(name: String, obj: JsonObject): Triple<Boolean, Int?, Boolean> {
            val pre = obj["preprocess"] ?: return Triple(false, null, false)
            require(pre is JsonObject) { "验证码模型 $name 的 preprocess 必须是对象" }
            val invert = pre.optBoolean("invert", false)
            val autoContrast = pre.optBoolean("auto_contrast", false)
            val thresholdEl = pre["threshold"]
            val threshold: Int? = when {
                thresholdEl == null -> null
                thresholdEl is JsonPrimitive && thresholdEl.isString -> {
                    val mode = thresholdEl.content.trim().lowercase()
                    require(mode == "otsu") { "验证码模型 $name 的 preprocess.threshold 仅支持 0-255 或 otsu" }
                    -1
                }
                thresholdEl is JsonPrimitive -> {
                    val value = thresholdEl.content.trim().toIntOrNull()
                    require(value != null && value in 0..255) { "验证码模型 $name 的 preprocess.threshold 仅支持 0-255 或 otsu" }
                    value
                }
                else -> throw IllegalArgumentException("验证码模型 $name 的 preprocess.threshold 仅支持 0-255 或 otsu")
            }
            return Triple(invert, threshold, autoContrast)
        }

        private fun decodeFloatWeights(bytes: ByteArray, dtype: String): FloatArray {
            if (dtype == WEIGHT_FLOAT16) {
                val total = bytes.size / 2
                val weights = FloatArray(total)
                for (i in 0 until total) {
                    val offset = i * 2
                    val bits = (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
                    weights[i] = halfToFloat(bits)
                }
                return weights
            }
            val totalFloats = bytes.size / 4
            val weights = FloatArray(totalFloats)
            for (i in 0 until totalFloats) {
                val offset = i * 4
                val bits = (bytes[offset].toInt() and 0xFF) or
                    ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
                    ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
                    ((bytes[offset + 3].toInt() and 0xFF) shl 24)
                weights[i] = Float.fromBits(bits)
            }
            return weights
        }

        private fun halfToFloat(half: Int): Float {
            val sign = (half ushr 15) and 1
            val exp = (half ushr 10) and 0x1F
            val mant = half and 0x3FF
            val bits: Int = when {
                exp == 0 -> {
                    if (mant == 0) {
                        sign shl 31
                    } else {
                        var m = mant
                        var e = -14
                        while ((m and 0x400) == 0) {
                            m = m shl 1
                            e--
                        }
                        m = m and 0x3FF
                        (sign shl 31) or ((e + 127) shl 23) or (m shl 13)
                    }
                }
                exp == 31 -> (sign shl 31) or (if (mant == 0) 0x7F800000 else 0x7FC00000)
                else -> (sign shl 31) or ((exp - 15 + 127) shl 23) or (mant shl 13)
            }
            return Float.fromBits(bits)
        }
    }
}

/** 解码后的位图（行优先 ARGB）；验证码识别只需要基础位图解码，避免依赖平台图像库。 */
internal class GifBitmap(val width: Int, val height: Int, val pixels: IntArray)

/** 验证码图像解码入口：GIF 走纯 Kotlin 解码，JPEG/PNG 走平台解码后统一成 ARGB 像素。 */
internal object CaptchaImageDecoder {
    fun decode(bytes: ByteArray): GifBitmap? {
        if (isGif(bytes)) return GifDecoder.decode(bytes)
        if (isPng(bytes) || isJpeg(bytes)) {
            val image: PlatformImage = decodePlatformImage(bytes) ?: return null
            if (image.width <= 0 || image.height <= 0 || image.pixels.size < image.width * image.height) return null
            return GifBitmap(image.width, image.height, image.pixels)
        }
        return null
    }

    private fun isGif(bytes: ByteArray): Boolean =
        bytes.size >= 6 && bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()

    private fun isPng(bytes: ByteArray): Boolean {
        if (bytes.size < 8) return false
        val magic = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        for (i in magic.indices) if (bytes[i] != magic[i]) return false
        return true
    }

    private fun isJpeg(bytes: ByteArray): Boolean =
        bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
}

/** 统一验证码识别入口：字符串参数支持 `data:image/...;base64,...` 或裸 Base64。 */
internal object CaptchaRecognizer {
    fun recognize(image: Any?, model: CampusCaptchaModel): String {
        val bytes = when (image) {
            is ByteArray -> image
            is String -> decodeBase64Image(image)
            else -> null
        } ?: return ""
        return when (model.type) {
            CampusCaptchaModel.TYPE_LINEAR_CHAR -> LinearCaptchaRecognizer.recognize(bytes, model)
            CampusCaptchaModel.TYPE_CNN_CHAR -> CnnCaptchaRecognizer.recognize(bytes, model)
            else -> ""
        }
    }

    private fun decodeBase64Image(text: String): ByteArray? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val marker = trimmed.indexOf("base64,")
        val payload = if (marker >= 0) trimmed.substring(marker + 7) else trimmed
        val clean = buildString(payload.length) {
            for (ch in payload) if (!ch.isWhitespace()) append(ch)
        }
        return runCatching { CampusCrypto.base64Decode(clean) }.getOrNull()
    }
}

/** 通用线性字符验证码识别器：只依赖 [CampusCaptchaModel] 与图像解码。 */
internal object LinearCaptchaRecognizer {
    fun recognize(bytes: ByteArray, model: CampusCaptchaModel): String {
        val bitmap = CaptchaImageDecoder.decode(bytes) ?: return ""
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
        if (model.type != CampusCaptchaModel.TYPE_LINEAR_CHAR) return ""
        if (featureCount != 1 + windowWidth * rows) return ""

        val gray = CaptchaPreprocess.gray(bitmap, model)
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
                    x[index++] = gray[j * width + i]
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
