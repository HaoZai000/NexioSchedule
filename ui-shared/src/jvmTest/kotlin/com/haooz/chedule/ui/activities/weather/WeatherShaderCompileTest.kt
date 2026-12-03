package com.haooz.chedule.ui.activities.weather

import com.haooz.softglass.platform.createGlassRuntimeShader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeatherShaderCompileTest {
    @Test
    fun shadersCompile() {
        createGlassRuntimeShader(WEATHER_RAIN_SHADER)
        createGlassRuntimeShader(WEATHER_SNOW_SHADER)
    }

    /**
     * 卡片圆角遮罩必须读精确 G2 场。
     *
     * 圆弧近似比 G2 胖 0.5~1.3px，肩部会漏出水珠；同时锁住 uniform 名，缺一个在 Android 上会直接抛。
     */
    @Test
    fun rainMaskReadsTheExactG2Field() {
        assertTrue(WEATHER_RAIN_SHADER.contains("g2CornerSd("), "雨 shader 没接精确场")
        assertTrue(WEATHER_RAIN_SHADER.contains("cardCornerFade("), "缺卡片圆角遮罩入口")
        for (stale in listOf("sdRoundRect", "uCornerRadius", "cornerRadii")) {
            assertEquals(false, WEATHER_RAIN_SHADER.contains(stale), "雨 shader 里还留着圆弧近似：$stale")
        }
        val shader = createGlassRuntimeShader(WEATHER_RAIN_SHADER)
        // 缺任意 uniform 会直接抛异常
        shader.setFloatUniform("uExt", floatArrayOf(1f, 1f))
        for (name in listOf("uBezA", "uBezB", "uEnds", "uArc")) {
            shader.setFloatUniform(name, FloatArray(4))
        }
    }
}
