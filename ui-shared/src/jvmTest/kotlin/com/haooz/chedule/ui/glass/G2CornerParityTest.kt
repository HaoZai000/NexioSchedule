// Copyright (C) 2026 Haooz · AGPL-3.0-only
//
// 形状与 shader 光学距离的一致性测试：各层必须共用同一个精确 G2 场。

package com.haooz.chedule.ui.glass

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.platform.registerSkikoComposeImplementation
import com.haooz.softglass.glass.SOFT_GLASS_BODY_SHADER
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.shape.Continuity
import com.haooz.softglass.shape.G2CapsuleField
import com.haooz.softglass.shape.G2Continuity
import com.haooz.softglass.shape.G2CornerField
import com.haooz.softglass.shape.G2Profile
import com.haooz.softglass.shape.PathSegment
import com.haooz.softglass.shape.Point
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * 圆角口径的守护测试。
 *
 * 可见形状只由 G2 Path 决定，玻璃 shader 的光学距离须与之逐点重合；
 * 圆弧近似会让玻璃胖出 1px、肩部法线偏 3.6°，自造超椭圆或 p 范数会在切点引入曲率跳变。
 */
class G2CornerParityTest {

    private val width = 1080.0
    private val height = 1800.0
    private val radius = 108.0

    /** 默认形状为 G2 连续曲率（圆弧 + 两段三次贝塞尔）。 */
    @Test
    fun defaultShapeIsOriginalG2Continuity() {
        assertTrue(Continuity.Default is G2Continuity)
    }

    /** 两条玻璃光学 shader 都只读精确 G2 场，不含圆弧近似与第二套圆角。 */
    @Test
    fun glassShadersReadTheExactG2Field() {
        for (source in listOf(SOFT_GLASS_BODY_SHADER, SOFT_GLASS_LIVE_SHADER)) {
            assertTrue(source.contains("g2CornerSd("), "玻璃 shader 没接精确场")
            assertTrue(source.contains("glassSd("), "玻璃 shader 缺世界坐标入口")
            for (stale in listOf("sdRoundRect", "roundRectGrad", "radiusAt", "uCornerRadii")) {
                assertTrue(!source.contains(stale), "玻璃 shader 里又冒出圆弧近似：$stale")
            }
        }
    }

    /**
     * 场的零等值线必须落在真实 Path 上（亚像素级）。
     *
     * 静态壁纸路径没有裁剪，偏差会直接在角上溢出。
     */
    @Test
    fun glassFieldFollowsG2Path() {
        val geom = G2CornerField.of(radius.toFloat(), Size(width.toFloat(), height.toFloat()))
        var worst = 0.0
        for (p in cornerSamples()) worst = max(worst, abs(geom.distance(p.x, p.y)))
        assertTrue(worst < 0.02, "玻璃光学场的零等值线偏离 Path ${worst}px")
    }

    /** 45° 对角点：G2 与圆弧同为 `r(1-1/√2)`，倒角带位置不变。 */
    @Test
    fun highlightDiagonalStaysAtG2Position() {
        val geom = G2CornerField.of(radius.toFloat(), Size(width.toFloat(), height.toFloat()))
        val diagonal = radius * (1.0 - 1.0 / sqrt(2.0))
        assertTrue(abs(geom.distance(diagonal, diagonal)) < 0.02, "45° 处场值不为零")
    }

    /** 符号口径：形状中心为负、包围盒角点为正。 */
    @Test
    fun fieldSignIsInsideNegative() {
        val geom = G2CornerField.of(radius.toFloat(), Size(width.toFloat(), height.toFloat()))
        assertTrue(geom.distance(radius, radius) < 0.0, "角部内侧应为负")
        assertTrue(geom.distance(0.0, 0.0) > 0.0, "包围盒角点在形状外，应为正")
    }

    /** 胶囊保持 G2 连续曲率路径，不退化成原生 RoundRect。 */
    @OptIn(InternalComposeUiApi::class)
    @Test
    fun capsuleKeepsG2ContinuousCurvature() {
        registerSkikoComposeImplementation()
        val segments = G2Continuity().createCapsulePathSegments(137.0, 42.0)
        assertTrue(segments.any { it is PathSegment.Cubic }, "胶囊丢了 G2 的贝塞尔肩部")
        assertTrue(segments.any { it is PathSegment.Arc }, "胶囊丢了 G2 的圆弧")

        val outline = G2Continuity().createCapsuleOutline(Size(137f, 42f))
        assertTrue(outline is Outline.Generic, "胶囊被降级成 Outline.Rounded（普通圆角 clip）")
    }

    @Test
    fun circularProfileHasFiniteCornersAndNoHoleAtArcCenter() {
        val profile = G2Continuity(G2Profile.Circular, G2Profile.Circular)
        val field = G2CornerField.of(32f, Size(96f, 64f), profile)
        val diagonal = 32.0 * (1.0 - 1.0 / sqrt(2.0))
        assertTrue(field.extentV.isFinite())
        assertTrue(abs(field.distance(diagonal, diagonal)) < 0.001)
        assertTrue(field.distance(32.0, 32.0) < -31.99)
    }

    @Test
    fun squareCapsuleHasRadialNormalsInEveryDirection() {
        for (r in listOf(1.0, 20.0, 64.0, 215.0)) {
            val field = G2CapsuleField.of((2 * r).toFloat(), (2 * r).toFloat())
            for (angle in 0 until 360) {
                val x = cos(angle * PI / 180)
                val y = sin(angle * PI / 180)
                val normal = field.worldNormal(x * r, y * r, r)
                assertTrue(abs(field.worldDistance(x * r, y * r, r)) < 1e-5)
                assertTrue(hypot(x - normal.first, y - normal.second) < 1e-5)
            }
        }
    }

    /** 采样右上角曲线段并换算到角部局部系（角点为原点，向内为正）。 */
    private fun cornerSamples(perSegment: Int = 96): List<Point> {
        val segments = G2Continuity().createRoundedRectanglePathSegments(
            width, height, radius, radius, radius, radius,
        )
        val raw = mutableListOf<Point>()
        for (segment in segments) {
            when (segment) {
                is PathSegment.Cubic -> repeat(perSegment + 1) { i ->
                    val t = i.toDouble() / perSegment
                    val mt = 1.0 - t
                    raw += Point(
                        mt * mt * mt * segment.p0.x + 3 * mt * mt * t * segment.p1.x +
                            3 * mt * t * t * segment.p2.x + t * t * t * segment.p3.x,
                        mt * mt * mt * segment.p0.y + 3 * mt * mt * t * segment.p1.y +
                            3 * mt * t * t * segment.p2.y + t * t * t * segment.p3.y,
                    )
                }

                is PathSegment.Arc -> repeat(perSegment + 1) { i ->
                    val angle = segment.startAngle + segment.sweepAngle * i / perSegment
                    raw += Point(
                        segment.center.x + segment.radius * cos(angle),
                        segment.center.y + segment.radius * sin(angle),
                    )
                }

                else -> Unit
            }
        }
        val geom = G2CornerField.of(radius.toFloat(), Size(width.toFloat(), height.toFloat()))
        return raw.map { Point(width - it.x, it.y) }
            .filter { it.x in 0.0..geom.extentH && it.y in 0.0..geom.extentV }
    }
}
