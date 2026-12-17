package com.haooz.chedule.data.campus

import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * `cnn_char` 验证码识别器：纯 Kotlin 前向推理，逐层执行
 * conv / maxpool / avgpool / global_pool / dropout / flatten / dense。
 *
 * 权重布局（小端 float32 顺序）：
 * - conv：`[out][in][kernel][kernel]` 后接 `[out]` 偏置；
 * - dense：`[out][in]` 后接 `[out]` 偏置。
 *
 * `split_slots = true` 时：把整图按字符槽横向切成 `char_count` 个宽 `input_width` 的重叠裁剪，
 * 同一套权重逐槽推理，每槽输出 `alphabet.length` 个 logits 取一个字符。
 */
internal object CnnCaptchaRecognizer {
    fun recognize(bytes: ByteArray, model: CampusCaptchaModel): String {
        val bitmap = CaptchaImageDecoder.decode(bytes) ?: return ""
        return runCatching { recognizeBitmap(bitmap, model) }.getOrElse { "" }
    }

    private fun recognizeBitmap(bitmap: GifBitmap, model: CampusCaptchaModel): String {
        if (model.type != CampusCaptchaModel.TYPE_CNN_CHAR) return ""
        val classCount = model.alphabet.length
        if (model.splitSlots) {
            val inputHeight = model.inputHeight
            val inputWidth = model.inputWidth
            val scaledWidth = if (bitmap.height == inputHeight) {
                bitmap.width
            } else {
                (bitmap.width.toFloat() * inputHeight / bitmap.height).roundToInt().coerceAtLeast(1)
            }
            val fullWidth = maxOf(inputWidth, scaledWidth)
            val source = CaptchaPreprocess.gray(bitmap, model)
            val full = CaptchaPreprocess.resize(source, bitmap.width, bitmap.height, fullWidth, inputHeight)
            val result = StringBuilder(model.charCount)
            for (slot in 0 until model.charCount) {
                val maxStart = fullWidth - inputWidth
                val start = if (model.charCount <= 1 || maxStart <= 0) {
                    0
                } else {
                    ((slot.toLong() * maxStart) / (model.charCount - 1)).toInt()
                }
                val crop = FloatArray(inputWidth * inputHeight)
                for (y in 0 until inputHeight) {
                    val srcRow = y * fullWidth + start
                    val dstRow = y * inputWidth
                    for (x in 0 until inputWidth) crop[dstRow + x] = full[srcRow + x]
                }
                val logits = forwardSingle(crop, model) ?: return ""
                if (logits.size != classCount) return ""
                result.append(model.alphabet[argmax(logits)])
            }
            return result.toString()
        }

        val source = CaptchaPreprocess.gray(bitmap, model)
        val input = CaptchaPreprocess.resize(source, bitmap.width, bitmap.height, model.inputWidth, model.inputHeight)
        val logits = forwardSingle(input, model) ?: return ""
        if (logits.size != model.charCount * classCount) return ""
        val result = StringBuilder(model.charCount)
        for (k in 0 until model.charCount) {
            val base = k * classCount
            var best = 0
            var bestScore = logits[base]
            for (c in 1 until classCount) {
                val score = logits[base + c]
                if (score > bestScore) {
                    bestScore = score
                    best = c
                }
            }
            result.append(model.alphabet[best])
        }
        return result.toString()
    }

    private fun argmax(values: FloatArray): Int {
        var best = 0
        var bestScore = values[0]
        for (i in 1 until values.size) {
            if (values[i] > bestScore) {
                bestScore = values[i]
                best = i
            }
        }
        return best
    }

    /** 对单个输入（1×inputHeight×inputWidth）执行全部层，返回最后 flatten / dense 的向量。 */
    private fun forwardSingle(input: FloatArray, model: CampusCaptchaModel): FloatArray? {
        var tensor = input
        var channels = 1
        var height = model.inputHeight
        var width = model.inputWidth
        var flat: FloatArray? = null
        var offset = 0
        val weights = model.weights

        for (layer in model.layers) {
            when (layer) {
                is CnnLayer.Conv -> {
                    val k = layer.kernelSize
                    val outH = (height + 2 * layer.padding - k) / layer.stride + 1
                    val outW = (width + 2 * layer.padding - k) / layer.stride + 1
                    if (outH <= 0 || outW <= 0) return null
                    val inPerOut = channels * k * k
                    val weightBase = offset
                    val biasBase = offset + layer.outChannels * inPerOut
                    offset = biasBase + layer.outChannels
                    if (offset > weights.size) return null
                    val out = FloatArray(layer.outChannels * outH * outW)
                    for (oc in 0 until layer.outChannels) {
                        val wChannelBase = weightBase + oc * inPerOut
                        val bias = weights[biasBase + oc]
                        for (oy in 0 until outH) {
                            val iyBase = oy * layer.stride - layer.padding
                            for (ox in 0 until outW) {
                                val ixBase = ox * layer.stride - layer.padding
                                var sum = bias
                                for (ic in 0 until channels) {
                                    val inputChannelBase = ic * height * width
                                    val wIcBase = wChannelBase + ic * k * k
                                    for (ky in 0 until k) {
                                        val iy = iyBase + ky
                                        if (iy !in 0 until height) continue
                                        val inputRowBase = inputChannelBase + iy * width
                                        val wRowBase = wIcBase + ky * k
                                        for (kx in 0 until k) {
                                            val ix = ixBase + kx
                                            if (ix !in 0 until width) continue
                                            sum += tensor[inputRowBase + ix] * weights[wRowBase + kx]
                                        }
                                    }
                                }
                                out[(oc * outH + oy) * outW + ox] = activate(sum, layer.activation)
                            }
                        }
                    }
                    tensor = out
                    channels = layer.outChannels
                    height = outH
                    width = outW
                }

                is CnnLayer.MaxPool -> {
                    val outH = (height - layer.size) / layer.stride + 1
                    val outW = (width - layer.size) / layer.stride + 1
                    if (outH <= 0 || outW <= 0) return null
                    val out = FloatArray(channels * outH * outW)
                    for (c in 0 until channels) {
                        val cBase = c * height * width
                        for (oy in 0 until outH) {
                            val iyBase = oy * layer.stride
                            for (ox in 0 until outW) {
                                val ixBase = ox * layer.stride
                                var best = -Float.MAX_VALUE
                                for (py in 0 until layer.size) {
                                    val rowBase = cBase + (iyBase + py) * width
                                    for (px in 0 until layer.size) {
                                        val v = tensor[rowBase + ixBase + px]
                                        if (v > best) best = v
                                    }
                                }
                                out[(c * outH + oy) * outW + ox] = best
                            }
                        }
                    }
                    tensor = out
                    height = outH
                    width = outW
                }

                is CnnLayer.AvgPool -> {
                    val outH = (height - layer.size) / layer.stride + 1
                    val outW = (width - layer.size) / layer.stride + 1
                    if (outH <= 0 || outW <= 0) return null
                    val out = FloatArray(channels * outH * outW)
                    val area = (layer.size * layer.size).toFloat()
                    for (c in 0 until channels) {
                        val cBase = c * height * width
                        for (oy in 0 until outH) {
                            val iyBase = oy * layer.stride
                            for (ox in 0 until outW) {
                                val ixBase = ox * layer.stride
                                var sum = 0f
                                for (py in 0 until layer.size) {
                                    val rowBase = cBase + (iyBase + py) * width
                                    for (px in 0 until layer.size) sum += tensor[rowBase + ixBase + px]
                                }
                                out[(c * outH + oy) * outW + ox] = sum / area
                            }
                        }
                    }
                    tensor = out
                    height = outH
                    width = outW
                }

                is CnnLayer.GlobalPool -> {
                    val out = FloatArray(channels)
                    val area = (height * width).toFloat()
                    for (c in 0 until channels) {
                        val cBase = c * height * width
                        if (layer.mode == "max") {
                            var best = -Float.MAX_VALUE
                            for (i in 0 until height * width) {
                                val v = tensor[cBase + i]
                                if (v > best) best = v
                            }
                            out[c] = best
                        } else {
                            var sum = 0f
                            for (i in 0 until height * width) sum += tensor[cBase + i]
                            out[c] = sum / area
                        }
                    }
                    tensor = out
                    height = 1
                    width = 1
                }

                is CnnLayer.Dropout -> Unit

                is CnnLayer.Flatten -> {
                    if (tensor.size != channels * height * width) return null
                    flat = tensor
                    channels = 0
                    height = 0
                    width = 0
                }

                is CnnLayer.Dense -> {
                    val inputVec = flat ?: return null
                    val inSize = inputVec.size
                    val weightBase = offset
                    val biasBase = offset + layer.outSize * inSize
                    offset = biasBase + layer.outSize
                    if (offset > weights.size) return null
                    val out = FloatArray(layer.outSize)
                    for (o in 0 until layer.outSize) {
                        var sum = weights[biasBase + o]
                        val rowBase = weightBase + o * inSize
                        for (i in 0 until inSize) sum += weights[rowBase + i] * inputVec[i]
                        out[o] = activate(sum, layer.activation)
                    }
                    flat = out
                }
            }
        }
        if (offset != weights.size) return null
        return flat
    }

    private fun activate(value: Float, activation: String): Float = when (activation) {
        "relu" -> if (value < 0f) 0f else value
        "leaky_relu" -> if (value < 0f) value * 0.1f else value
        "sigmoid" -> 1f / (1f + exp(-value))
        "tanh" -> tanh(value)
        else -> value
    }
}
