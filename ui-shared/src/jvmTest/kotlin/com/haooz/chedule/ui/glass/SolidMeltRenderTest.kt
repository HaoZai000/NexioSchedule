// Copyright (C) 2026 Haooz · AGPL-3.0-only

package com.haooz.chedule.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.backdrop.drawMeltSurface
import com.haooz.softglass.backdrop.shadow.Shadow
import com.haooz.softglass.backdrop.shadow.glassMeltShadow
import com.haooz.softglass.melt.GlassMeltConfig
import com.haooz.softglass.melt.GlassMeltGroup
import com.haooz.softglass.melt.glassTransform
import com.haooz.softglass.melt.rememberGlassBudState
import com.haooz.softglass.melt.rememberGlassMeltBinding
import com.haooz.softglass.melt.solidMeltSurface
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SolidMeltRenderTest {
    private val ink = Color(0xFF2463AA).copy(alpha = 0.5f)
    private val mint = Color(0xFF28B596).copy(alpha = 0.5f)

    private fun <T> ImageComposeScene.frame(read: (Bitmap) -> T): T =
        render().use { image -> Bitmap.makeFromImage(image).use(read) }

    @Test
    fun overlapPreservesTheLongEdgeAndOnlyFillsSharedPixelsOnce() {
        val scene = ImageComposeScene(464, 228, Density(1f)) {
            GlassMeltGroup {
                Box(Modifier.offset(18.dp, 10.dp).size(84.dp, 200.dp).solidMeltSurface(ink))
                Box(Modifier.offset(79.dp, 86.dp).size(48.dp).solidMeltSurface(mint))
            }
            GlassMeltGroup {
                val shape = ContinuousRoundedRectangle(10.dp)
                Box(Modifier.offset(170.dp, 10.dp).size(64.dp, 120.dp).solidMeltSurface(ink, shape))
                Box(Modifier.offset(204.dp, 74.dp).size(64.dp, 120.dp).solidMeltSurface(mint, shape))
            }
            GlassMeltGroup {
                Box(Modifier.offset(310.dp, 10.dp).size(64.dp, 120.dp).solidMeltSurface(ink))
                Box(Modifier.offset(344.dp, 74.dp).size(64.dp, 120.dp).solidMeltSurface(mint))
            }
        }
        try {
            scene.frame { pixels ->
                fun checkArea(xs: IntRange, ys: IntRange) {
                    for (x in xs) for (y in ys) {
                        val alpha = pixels.getColor(x, y) ushr 24
                        assertTrue(alpha in 124..132, "($x, $y) alpha=$alpha")
                    }
                }
                checkArea(83..100, 58..161)
                checkArea(198..240, 88..114)
                checkArea(347..395, 110..155)
                assertEquals(0, pixels.getColor(110, 58) ushr 24)
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun passingThroughTheCornerCentersKeepsTheConcaveJoinSmooth() {
        val dx = mutableStateOf(-19.5f)
        val shape = ContinuousRoundedRectangle(10.dp)
        val scene = ImageComposeScene(178, 220, Density(1f)) {
            GlassMeltGroup(config = GlassMeltConfig(reach = 24.dp)) {
                Box(Modifier.offset(18.dp, 14.dp).size(64.dp, 120.dp).solidMeltSurface(ink, shape))
                Box(
                    Modifier.offset(82.dp, 78.dp).size(64.dp, 120.dp)
                        .solidMeltSurface(mint, shape, layerBlock = { translationX = dx.value }),
                )
            }
        }
        fun alpha() = scene.frame { bitmap ->
            IntArray(178 * 220) { bitmap.getColor(it % 178, it / 178) ushr 24 }
        }
        try {
            var previous = alpha()
            for (i in 1..4) {
                dx.value = -19.5f - i * 0.25f
                val now = alpha()
                // 两条直边在 (82, 78) 相交。四分之一像素的位移不应让整个内凹曲线突然消失。
                assertTrue(now[74 * 178 + 86] in 124..132)
                assertTrue(now.indices.sumOf { abs(now[it] - previous[it]) } < 11000)
                previous = now
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun endOfCapsuleUsesTheStraightShoulderInEitherDrawingOrder() {
        // 一颗直径 84 的圆和高 90 的胶囊左对齐，圆心在胶囊左端圆心外侧 3 像素。
        // 镜像、交换坐标轴及反转绘制顺序后，同一组采样点仍应落在单次填充的肩部。
        val scene = ImageComposeScene(296 * 4, 296 * 2, Density(2f)) {
            repeat(8) { i ->
                val vertical = i % 2 == 1
                val start = if (i % 4 < 2) 12 else 94
                val dx = i % 4 * 148
                val dy = i / 4 * 148
                GlassMeltGroup {
                    repeat(2) { layer ->
                        val button = layer == i / 4
                        val x = if (button) start else 12
                        val y = if (button) 30 else 75
                        val width = if (button) 42 else 124
                        val height = if (button) 42 else 45
                        val box = if (vertical) {
                            Modifier.offset((dx + y).dp, (dy + x).dp).size(height.dp, width.dp)
                        } else {
                            Modifier.offset((dx + x).dp, (dy + y).dp).size(width.dp, height.dp)
                        }
                        Box(box.solidMeltSurface(if (button) ink else mint))
                    }
                }
            }
        }
        try {
            scene.frame { pixels ->
                repeat(8) { i ->
                    for (u in 70..103) {
                        val x = if (i % 4 < 2) u else 295 - u
                        val px = i % 4 * 296 + if (i % 2 == 0) x else 149
                        val py = i / 4 * 296 + if (i % 2 == 0) 149 else x
                        val alpha = pixels.getColor(px, py) ushr 24
                        assertTrue(alpha in 124..132, "肩部缺失或叠色 ($px, $py) alpha=$alpha")
                    }
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun restingBridgeTracksColorChangesDetachmentAndReconnection() {
        val color = mutableStateOf(mint)
        val dx = mutableStateOf(0f)
        val scene = ImageComposeScene(212, 120, Density(1f)) {
            GlassMeltGroup {
                Box(Modifier.offset(20.dp, 20.dp).size(80.dp).solidMeltSurface(ink))
                Box(
                    Modifier.offset(104.dp, 20.dp).size(80.dp)
                        .solidMeltSurface(color.value, layerBlock = { translationX = dx.value }),
                )
            }
        }
        fun middle() = scene.frame { it.getColor(101, 60) }
        try {
            val initial = middle()
            assertTrue(initial ushr 24 in 126..130)
            color.value = Color.Red.copy(alpha = 0.5f)
            val changed = middle()
            assertTrue((changed shr 16 and 255) > (initial shr 16 and 255) + 30)
            assertEquals(changed, middle())
            dx.value = 5f
            assertEquals(0, middle() ushr 24)
            dx.value = 0f
            assertEquals(changed, middle())
            color.value = ink
            assertTrue(middle() ushr 24 in 126..130)
        } finally {
            scene.close()
        }
    }

    @Test
    fun layoutAndLayerMotionUpdateBothSidesInOneFrame() {
        val layout = mutableStateOf(0)
        val translation = mutableStateOf(0f)
        val scene = ImageComposeScene(228, 224, Density(1f)) {
            val source = rememberLayerBackdrop()
            repeat(2) { row ->
                GlassMeltGroup {
                    repeat(2) { side ->
                        val body = Modifier.offset((20 + 84 * side).dp, (12 + row * 108).dp)
                            .offset { IntOffset(if (side == 1) layout.value else 0, 0) }
                            .size(80.dp)
                        Box(
                            body.drawMeltSurface(
                                source, { ContinuousCapsule }, {}, if (side == 0) ink else mint,
                                shadow = if (row == 0) null else ({ Shadow.Default }),
                                layerBlock = { if (side == 1) translationX = translation.value },
                            ),
                        )
                    }
                }
            }
        }
        try {
            // 相同的最终间距可以由两种位移共同产生，也可以只变其中一种。
            val poses = listOf(0 to 0, 3 to 7, 3 to -3, 15 to -5, -4 to 4, 0 to 10, 0 to 0)
            repeat(4) {
                for ((offset, dx) in poses) {
                    layout.value = offset
                    translation.value = dx.toFloat()
                    scene.frame { pixels ->
                        for (x in 101..102) {
                            val plain = pixels.getColor(x, 52) ushr 24
                            val shadow = pixels.getColor(x, 160) ushr 24
                            if (offset + dx == 0) {
                                assertTrue(plain in 126..130, "连接断开 ($offset, $dx) x=$x")
                                assertTrue(abs(shadow - plain) <= 2, "投影没有跟随 ($offset, $dx) x=$x")
                            } else {
                                assertEquals(0, plain, "分开后连接残留 ($offset, $dx) x=$x")
                                assertTrue(shadow < 64, "分开后投影层残留 ($offset, $dx) x=$x")
                            }
                        }
                    }
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun builtInShadowLeavesSolidBridgeAndDropsTranslucent() {
        val enabled = mutableStateOf(false)
        val tint = Shadow(radius = 18.dp, color = Color.Black)
        val scene = ImageComposeScene(380, 330, Density(1f)) {
            val source = rememberLayerBackdrop { error("实色路径不应读取背景") }
            GlassMeltGroup {
                repeat(2) { i ->
                    Box(
                        Modifier.offset((48 + 104 * i).dp, 30.dp).size(100.dp)
                            .drawMeltSurface(
                                source, { ContinuousCapsule }, {}, if (i == 0) ink else mint,
                                shadow = { if (enabled.value) tint else null },
                            ),
                    )
                }
            }
            GlassMeltGroup {
                val bud = rememberGlassBudState(true, 2, 124f, 68f, 8f)
                Box(
                    Modifier.offset(48.dp, 210.dp).size(124.dp, 68.dp)
                        .drawMeltSurface(
                            source, { ContinuousCapsule }, {}, ink,
                            shadow = { if (enabled.value) tint else null }, bud = bud,
                        ),
                )
            }
        }
        try {
            repeat(3) { scene.render().close() }
            scene.frame { plain ->
                enabled.value = true
                scene.frame { shaded ->
                    // 各取一个颈部和水滴内部的点。保留外侧阴影，内部不能被两侧投影压暗。
                    val samples = listOf(150 to 80, 185 to 244)
                    for ((x, y) in samples) {
                        val alpha = plain.getColor(x, y) ushr 24
                        assertTrue(alpha in 126..130, "样点未落在实色轮廓内 ($x, $y), alpha=$alpha")
                        val actual = shaded.getColor(x, y) ushr 24
                        assertTrue(abs(actual - alpha) <= 2, "阴影进入连接或水滴 ($x, $y), $alpha → $actual")
                    }
                    assertTrue(shaded.getColor(40, 80) ushr 24 > 12)
                    assertTrue(shaded.getColor(40, 244) ushr 24 > 12)
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun shadowFollowsTheStretchedNeighborAndClearsItsOwnTranslucentBody() {
        val scene = ImageComposeScene(328, 200, Density(1f)) {
            GlassMeltGroup {
                val first = rememberGlassMeltBinding()
                val second = rememberGlassMeltBinding()
                Box(
                    Modifier.offset(48.dp, 54.dp).size(100.dp)
                        .glassTransform(first) {
                            scaleX = 0.85f
                            scaleY = 1.25f
                        }
                        .solidMeltSurface(ink, meltBinding = first),
                )
                Box(
                    Modifier.offset(149.dp, 54.dp).size(100.dp)
                        .glassMeltShadow(second, { ContinuousCapsule }, 152.dp) {
                            // 用不透明色放大漏影，外部应保留投影，两个主体内部只留自身底色。
                            drawRect(Color.Black, Offset(-152f, -152f), Size(404f, 404f))
                        }
                        .solidMeltSurface(mint, meltBinding = second),
                )
            }
        }
        try {
            scene.frame { pixels ->
                assertTrue(pixels.getColor(98, 104) ushr 24 in 126..130)
                assertTrue(pixels.getColor(199, 104) ushr 24 in 126..130)
                assertEquals(255, pixels.getColor(63, 60) ushr 24)
                assertEquals(255, pixels.getColor(265, 104) ushr 24)
            }
        } finally {
            scene.close()
        }
    }
}
