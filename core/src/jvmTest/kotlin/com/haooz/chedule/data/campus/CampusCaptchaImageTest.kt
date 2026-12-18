package com.haooz.chedule.data.campus

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class CampusCaptchaImageTest {
    private fun pngBytes(width: Int, height: Int): ByteArray {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.color = Color.WHITE
        g.fillRect(0, 0, width, height)
        g.color = Color.BLACK
        g.fillRect(1, 1, 2, 2)
        g.dispose()
        val out = ByteArrayOutputStream()
        ImageIO.write(image, "png", out)
        return out.toByteArray()
    }

    private fun jpegBytes(width: Int, height: Int): ByteArray {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.color = Color.WHITE
        g.fillRect(0, 0, width, height)
        g.color = Color.BLACK
        g.fillRect(1, 1, 2, 2)
        g.dispose()
        val out = ByteArrayOutputStream()
        ImageIO.write(image, "jpg", out)
        return out.toByteArray()
    }

    private fun floatsBase64(values: FloatArray): String {
        val buffer = ByteBuffer.allocate(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (v in values) buffer.putFloat(v)
        return Base64.getEncoder().encodeToString(buffer.array())
    }

    private fun cnnModelJson(
        weightsBase64: String,
        inputWidth: Int = 8,
        inputHeight: Int = 8,
        layers: String = """[{"op":"flatten"},{"op":"dense","out_size":4,"activation":"linear"}]""",
        charCount: Int = 2,
    ): String = """
        {
          "type": "cnn_char",
          "alphabet": "AB",
          "char_count": $charCount,
          "input_width": $inputWidth,
          "input_height": $inputHeight,
          "layers": $layers,
          "weights_base64": "$weightsBase64"
        }
    """.trimIndent()

    @Test
    fun decoderSupportsPngJpegAndRejectsUnknownBytes() {
        assertNotNull(CaptchaImageDecoder.decode(pngBytes(8, 8)))
        assertNotNull(CaptchaImageDecoder.decode(jpegBytes(8, 8)))
        assertEquals(8, CaptchaImageDecoder.decode(pngBytes(8, 8))?.width)
        assertEquals(8, CaptchaImageDecoder.decode(jpegBytes(8, 8))?.height)
        assertEquals(null, CaptchaImageDecoder.decode(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun cnnCharModelParsesAndRecognizesPngJpegAndDataUri() {
        // flatten(16) -> dense(4)：权重 4×16 全 0，偏置 [1,0,0,1] => 两个字符位置分别选 A、B。
        val weights = FloatArray(4 * 64 + 4)
        weights[256] = 1f
        weights[259] = 1f
        val model = CampusCaptchaModel.parse(
            "m",
            Json.parseToJsonElement(cnnModelJson(floatsBase64(weights))).jsonObject,
        )
        val png = pngBytes(8, 8)
        val jpeg = jpegBytes(8, 8)
        assertEquals("AB", CaptchaRecognizer.recognize(png, model))
        assertEquals("AB", CaptchaRecognizer.recognize(jpeg, model))
        val dataUri = "data:image/png;base64," + Base64.getEncoder().encodeToString(png)
        val viaExpr = CampusExpr.parse("captcha(body, 'm')").eval(
            mapOf("body" to dataUri),
            emptyMap(),
            mapOf("m" to model),
        )
        assertEquals("AB", viaExpr)
    }

    @Test
    fun cnnCharModelValidatesWeightCountAndLayers() {
        val weights = FloatArray(4 * 64 + 4)
        assertNotNull(
            CampusCaptchaModel.parse(
                "m",
                Json.parseToJsonElement(cnnModelJson(floatsBase64(weights))).jsonObject,
            )
        )
        assertFailsWith<IllegalArgumentException> {
            CampusCaptchaModel.parse(
                "m",
                Json.parseToJsonElement(cnnModelJson(floatsBase64(FloatArray(10)))).jsonObject,
            )
        }
        assertFailsWith<IllegalArgumentException> {
            CampusCaptchaModel.parse(
                "m",
                Json.parseToJsonElement(
                    cnnModelJson(
                        floatsBase64(weights),
                        layers = """[{"op":"dense","out_size":4,"activation":"linear"}]""",
                    )
                ).jsonObject,
            )
        }
    }

    @Test
    fun splitSlotsModelCropsPerCharacterWindow() {
        val image = BufferedImage(16, 8, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.color = Color.WHITE
        g.fillRect(0, 0, 8, 8)
        g.color = Color.BLACK
        g.fillRect(8, 0, 8, 8)
        g.dispose()
        val out = ByteArrayOutputStream()
        ImageIO.write(image, "png", out)
        // flatten(64) -> dense(2)：A 对亮像素累加、B 对暗像素累加，左槽白→A、右槽黑→B
        val weights = FloatArray(2 * 64 + 2)
        for (i in 0 until 64) {
            weights[i] = 1f
            weights[64 + i] = -1f
        }
        weights[128 + 1] = 0.5f
        val json = """
            {
              "type": "cnn_char",
              "alphabet": "AB",
              "char_count": 2,
              "input_width": 8,
              "input_height": 8,
              "split_slots": true,
              "layers": [{"op":"flatten"},{"op":"dense","out_size":2,"activation":"linear"}],
              "weights_base64": "${floatsBase64(weights)}"
            }
        """.trimIndent()
        val model = CampusCaptchaModel.parse("slot", Json.parseToJsonElement(json).jsonObject)
        assertEquals("AB", CaptchaRecognizer.recognize(out.toByteArray(), model))
    }

    @Test
    fun preprocessInvertThresholdAndAutoContrast() {
        val weights = FloatArray(4) // alphabet 2 × feature 2
        val json = """
            {
              "type": "linear_char",
              "alphabet": "01",
              "char_count": 1,
              "margin_x": 0, "pad": 0, "top": 0, "bottom": 0,
              "preprocess": {"invert": true, "threshold": 128, "auto_contrast": false},
              "weights_base64": "${floatsBase64(weights)}"
            }
        """.trimIndent()
        val model = CampusCaptchaModel.parse("p", Json.parseToJsonElement(json).jsonObject)
        val bitmap = GifBitmap(2, 1, intArrayOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt()))
        val gray = CaptchaPreprocess.gray(bitmap, model)
        assertEquals(0f, gray[0])
        assertEquals(1f, gray[1])

        val otsuJson = json.replace("\"threshold\": 128", "\"threshold\": \"otsu\"")
        val otsuModel = CampusCaptchaModel.parse("p", Json.parseToJsonElement(otsuJson).jsonObject)
        assertEquals(2, CaptchaPreprocess.gray(bitmap, otsuModel).size)
    }

    @Test
    fun cnnCharSupportsAvgPoolGlobalPoolDropoutAndActivations() {
        val image = BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.color = Color.WHITE
        g.fillRect(0, 0, 8, 8)
        g.dispose()
        val out = ByteArrayOutputStream()
        ImageIO.write(image, "png", out)
        // conv(1x1,2,k2) -> avgpool(2) -> global avg -> flatten -> dense(sigmoid)
        val weights = FloatArray(1 * (1 * 4 + 1) + 2 * (1 + 1))
        weights[0] = 1f; weights[1] = 1f; weights[2] = 1f; weights[3] = 1f // conv
        weights[5] = 1f; weights[6] = -1f // dense A/B weights
        weights[7] = 0.5f // B bias
        val json = """
            {
              "type": "cnn_char",
              "alphabet": "AB",
              "char_count": 1,
              "input_width": 8,
              "input_height": 8,
              "layers": [
                {"op":"conv","out_channels":1,"kernel":2,"stride":2,"padding":0,"activation":"relu"},
                {"op":"avgpool","size":2,"stride":2},
                {"op":"global_pool","mode":"avg"},
                {"op":"dropout"},
                {"op":"flatten"},
                {"op":"dense","out_size":2,"activation":"sigmoid"}
              ],
              "weights_base64": "${floatsBase64(weights)}"
            }
        """.trimIndent()
        val model = CampusCaptchaModel.parse("ops", Json.parseToJsonElement(json).jsonObject)
        assertEquals("A", CaptchaRecognizer.recognize(out.toByteArray(), model))
    }

    @Test
    fun cnnCharSupportsFloat16Weights() {
        val image = BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.color = Color.WHITE
        g.fillRect(0, 0, 8, 8)
        g.dispose()
        val out = ByteArrayOutputStream()
        ImageIO.write(image, "png", out)
        // flatten(64) -> dense(2)，权重全 0，偏置 A=1.0(0x3C00)、B=0.0
        val bytes = ByteArray(2 * (2 * 64 + 2))
        bytes[2 * 128] = 0x00
        bytes[2 * 128 + 1] = 0x3C
        val json = """
            {
              "type": "cnn_char",
              "alphabet": "AB",
              "char_count": 1,
              "input_width": 8,
              "input_height": 8,
              "weights_dtype": "float16",
              "layers": [{"op":"flatten"},{"op":"dense","out_size":2,"activation":"linear"}],
              "weights_base64": "${Base64.getEncoder().encodeToString(bytes)}"
            }
        """.trimIndent()
        val model = CampusCaptchaModel.parse("f16", Json.parseToJsonElement(json).jsonObject)
        assertEquals("A", CaptchaRecognizer.recognize(out.toByteArray(), model))
    }
}
