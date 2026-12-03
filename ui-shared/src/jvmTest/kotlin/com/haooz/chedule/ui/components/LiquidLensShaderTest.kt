package com.haooz.chedule.ui.components

import com.haooz.softglass.platform.createGlassRuntimeShader
import com.haooz.softglass.shape.G2CapsuleField
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 选中滑块的透镜必须贴合 `ContinuousCapsule` 的轮廓。
 *
 * 肩部是贝塞尔而非半圆，圆弧近似会裁掉折射带外侧、削平端头高光。
 */
class LiquidLensShaderTest {

    @Test
    fun lensShaderCompilesAndReadsTheCapsuleField() {
        assertTrue(LIQUID_LENS_SHADER.contains("capsuleEndSd("), "透镜没接胶囊端头场")
        for (stale in listOf("sdRoundedRect", "gradSdRoundedRect", "cornerRadii", "radiusAt")) {
            assertEquals(false, LIQUID_LENS_SHADER.contains(stale), "透镜里还留着正圆端头：$stale")
        }
        val shader = createGlassRuntimeShader(LIQUID_LENS_SHADER)
        shader.setFloatUniform("uCapEdge", 1f)
        shader.setFloatUniform("uCapR", 1f)
        shader.setFloatUniform("uCapBez", FloatArray(4))
        shader.setFloatUniform("uCapA", floatArrayOf(1f, 1f))
    }

    /**
     * 端头法线折回屏幕系时只翻 x。
     *
     * 折叠系两轴朝向相反，写成「两个都翻」会让折射与方向光整体反向。
     */
    @Test
    fun lensFoldsEndNormalBackWithASingleFlip() {
        assertTrue(
            LIQUID_LENS_SHADER.contains("p.x < 0.0 ? ln.x : -ln.x"),
            "端头法线折回屏幕系只能翻 x，写反了折射与高光都会整体反向",
        )
    }

    /**
     * 端头几何与 `ContinuousCapsule` 的 Path 一致：圆弧段正好落在半径 r 上，
     * 肩部比正圆瘦（正圆端头会在这里多画出一圈，折射带外侧就被裁掉）。
     */
    @Test
    fun capsuleEndMatchesTheCapsulePath() {
        val geom = G2CapsuleField.of(200f, 60f)
        val r = geom.radius

        assertTrue(abs(geom.distance(geom.edgeX, r)) < 0.02, "肩部切点不在轮廓上")
        assertTrue(
            abs(geom.distance(geom.arcStart.x, geom.arcStart.y)) < 0.02,
            "45° 交点不在轮廓上",
        )

        /** 沿某条射线找到轮廓所在的半径。 */
        fun boundary(deg: Double): Double {
            val rad = deg * PI / 180.0
            var lo = 0.2 * r
            var hi = 1.6 * r
            repeat(60) {
                val mid = (lo + hi) * 0.5
                if (geom.distance(mid * cos(rad), mid * sin(rad)) < 0.0) lo = mid else hi = mid
            }
            return (lo + hi) * 0.5
        }

        // 圆弧段：轮廓落在半径 r 上
        for (deg in listOf(140.0, 150.0, 165.0, 180.0)) {
            assertTrue(abs(boundary(deg) - r) < 0.05, "圆弧段 $deg° 不在半径上")
        }

        // 肩部：应比正圆内收 0.1~0.5px，为 0 即退化为正圆端头
        val sag = (100..115 step 5).map { r - boundary(it.toDouble()) }
        assertTrue(sag.all { it > 0.1 }, "肩部没有内收，等于在画正圆端头：$sag")
        assertTrue(sag.max() < 0.6, "肩部内收 ${sag.max()}px 过大，几何可能串了：$sag")
    }
}
