// Copyright (C) 2026 Haooz · AGPL-3.0-only

package com.haooz.chedule.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.chedule.ui.components.ScheduleBottomBar
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.basic.Search
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.nexioui.material.NexioMaterialLevel
import com.haooz.nexioui.searchbar.InputField
import com.haooz.nexioui.searchbar.SearchBar
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCanvasBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.glass.GlassPressLightState
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.glass.applySoftGlass
import com.haooz.softglass.melt.GlassMeltConfig
import com.haooz.softglass.melt.GlassMeltGroup
import com.haooz.softglass.melt.glassTransform
import com.haooz.softglass.melt.solidMeltSurface
import com.haooz.softglass.shape.ContinuousCapsule
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SoftGlassRenderTest {
    private fun <T> ImageComposeScene.frame(read: (Bitmap) -> T): T =
        render().use { image -> Bitmap.makeFromImage(image).use(read) }

    @Test
    fun translucentSolidJoinKeepsOneLayerOfColorUnderStretch() {
        val stretch = mutableStateOf(0f)
        val scene = ImageComposeScene(196, 196, Density(1f)) {
            GlassMeltGroup {
                repeat(2) { i ->
                    val color = if (i == 0) Color.Blue else Color.Green
                    val offset = (20 + 58 * i).dp
                    Box(
                        Modifier.offset(offset, offset).size(80.dp)
                            .solidMeltSurface(
                                color.copy(alpha = 0.5f),
                                layerBlock = {
                                    val s = if (i == 0) stretch.value else -stretch.value
                                    scaleX = 1f + s
                                    scaleY = 1f - s
                                },
                            ),
                    )
                }
            }
        }
        try {
            for (s in listOf(0f, 0.05f, 0.1f, 0.15f, 0f)) {
                stretch.value = s
                scene.frame { pixels ->
                    // 分界线两侧也要采样，漏画和重复叠色都会改变透明度。
                    for (x in 75..104) for (y in x - 3..x + 3) {
                        val alpha = pixels.getColor(x, y) ushr 24
                        assertTrue(alpha in 126..130, "stretch=$s at ($x, $y) alpha=$alpha")
                    }
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun searchActionKeepsItsFillWithStandardAndCustomInputs() {
        val oldLevel = NexioMaterial.level
        var reads = 0
        val custom = mutableStateOf(false)
        val scene = ImageComposeScene(420, 100, Density(1f)) {
            NexioTheme(isDark = false) {
                val source = rememberCanvasBackdrop { reads++ }
                SearchBar(
                    modifier = Modifier.fillMaxSize().background(Color.Magenta),
                    inputField = {
                        if (custom.value) {
                            Box(Modifier.fillMaxWidth().height(45.dp))
                        } else {
                            InputField(
                                query = "", onQueryChange = {}, onSearch = {}, expanded = true,
                                onExpandedChange = {}, leadingIcon = {}, trailingIcon = {}, backdrop = source,
                            )
                        }
                    },
                    onExpandedChange = {},
                    expanded = true,
                    actionIcon = NexioIcons.Basic.Search,
                    actionIconSize = 8.dp,
                    onActionClick = {},
                    backdrop = source,
                    backdropAlpha = 1f,
                )
            }
        }
        try {
            NexioMaterial.level = NexioMaterialLevel.None
            repeat(80) { scene.render(it * 16_666_667L).close() }
            for (useCustom in listOf(false, true, false)) {
                custom.value = useCustom
                scene.frame { pixels ->
                    assertEquals(0xFFFAFAFA.toInt(), pixels.getColor(400, 22), "custom=$useCustom")
                    assertEquals(Color.Magenta.toArgb(), pixels.getColor(358, 22))
                }
            }
            assertEquals(0, reads)
        } finally {
            scene.close()
            NexioMaterial.level = oldLevel
        }
    }

    @Test
    fun verticalJoinPreservesOpacityAndTransitionsBetweenLocalGradients() {
        val boost = mutableStateOf(0f)
        val scene = ImageComposeScene(160, 264, Density(1f)) {
            val source = rememberCanvasBackdrop { drawRect(Color(0xFF404040)) }
            GlassMeltGroup(Modifier.fillMaxSize().background(Color.White)) {
                repeat(2) { index ->
                    Box(
                        Modifier.offset(30.dp, (30 + 104 * index).dp).size(100.dp)
                            .drawBackdrop(source, { ContinuousCapsule }, {
                                blur(10f)
                                runtimeShaderEffect("vertical", SOFT_GLASS_LIVE_SHADER, "content") {
                                    val style = SoftGlassStyle(
                                        innerBottom = boost.value, refractionScale = 0f,
                                        reflectionStrength = 0f, reflectionLighten = 0f, saturation = 1f,
                                        edgeHighlight = false, brightness = 0f, bodyDensity = 0f,
                                        usePowGate = false, luminanceAmount = 0f,
                                    )
                                    applySoftGlass(style, size.width, size.height)
                                }
                            }, shadow = null, melt = true),
                    )
                }
            }
        }
        fun samples() = scene.frame { pixels -> (116..147).map { pixels.getColor(80, it) and 255 } }
        try {
            assertTrue(samples().all { it in 62..66 })
            boost.value = 0.25f
            val bridge = samples()
            assertTrue(bridge.first() - bridge.last() > 45)
            assertTrue(bridge.zipWithNext().all { (a, b) -> abs(a - b) <= 10 })
        } finally {
            scene.close()
        }
    }

    @Test
    fun scheduleBarRespectsTheGroupReachWithoutSamplingInNone() {
        val oldApp = AppMaterialSettings.level
        val oldLibrary = NexioMaterial.level
        val reach = mutableIntStateOf(8)
        var settings = Rect.Zero
        var reads = 0
        AppMaterialSettings.apply(AppMaterialSettings.NONE)
        val scene = ImageComposeScene(400, 96, Density(1f)) {
            CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                NexioTheme(isDark = false) {
                    val source = rememberCanvasBackdrop { reads++ }
                    GlassMeltGroup(
                        Modifier.fillMaxSize().background(Color.Red),
                        GlassMeltConfig(reach = reach.intValue.dp),
                    ) {
                        ScheduleBottomBar(
                            navBarStyle = "bar",
                            isShiftMode = false,
                            selectedTab = 0,
                            onTabSelected = {},
                            onSettingsBounds = { settings = it },
                            liquidGlassBackdrop = source,
                        )
                    }
                }
            }
        }
        try {
            // 静止间隔 10dp，大于默认阈值。扩大组内阈值才应连接。
            for (dp in listOf(8, 12, 8)) {
                reach.intValue = dp
                scene.frame { pixels ->
                    assertTrue(settings.left > 10f)
                    val x = settings.left.toInt() - 5
                    val y = settings.center.y.toInt()
                    val green = (pixels.getColor(x, y) ushr 8) and 255
                    if (dp == 8) assertTrue(green < 10, "unexpected join at $x, $y")
                    else assertTrue(green > 205, "missing join at $x, $y")
                }
            }
            assertEquals(0, reads)
        } finally {
            scene.close()
            AppMaterialSettings.apply(oldApp)
            NexioMaterial.level = oldLibrary
        }
    }

    @Test
    fun materialSwitchConnectsVisibleButtonsWithoutSamplingInNone() {
        val oldLevel = NexioMaterial.level
        val ink = Color(0xFF2463AA)
        val alpha = mutableStateOf(1f)
        var reads = 0
        val scene = ImageComposeScene(204, 120, Density(1f)) {
            NexioTheme(isDark = false) {
                val source = rememberCanvasBackdrop {
                    reads++
                    drawRect(Color.Red)
                }
                GlassMeltGroup(Modifier.fillMaxSize().background(Color.White)) {
                    repeat(2) { index ->
                        IconButton(
                            onClick = {},
                            backdrop = source,
                            contentDescription = null,
                            modifier = Modifier.offset((20 + 84 * index).dp, 20.dp),
                            buttonHeight = 80.dp,
                            containerColor = ink,
                            contentAlpha = if (index == 0) 1f else alpha.value,
                            shadowAlpha = 0f,
                            performHapticFeedback = false,
                        ) {}
                    }
                }
            }
        }
        try {
            NexioMaterial.level = NexioMaterialLevel.Soft
            scene.render().close()
            assertTrue(reads > 0)
            NexioMaterial.level = NexioMaterialLevel.None
            reads = 0
            for (a in listOf(1f, 0f, 1f)) {
                alpha.value = a
                scene.frame { pixels ->
                    assertEquals(ink.toArgb(), pixels.getColor(60, 60))
                    val expected = if (a == 0f) Color.White else ink
                    for (x in 100..103) assertEquals(expected.toArgb(), pixels.getColor(x, 60), "x=$x, alpha=$a")
                    assertEquals(expected.toArgb(), pixels.getColor(144, 60))
                }
            }
            assertEquals(0, reads)
            NexioMaterial.level = NexioMaterialLevel.Soft
            scene.render().close()
            assertTrue(reads > 0)
        } finally {
            scene.close()
            NexioMaterial.level = oldLevel
        }
    }

    @Test
    fun reducedRecordingScalePreservesCoordinatesWhenOnlySourceMoves() {
        val offset = mutableIntStateOf(0)
        var logicalSize = Size.Zero
        val scene = ImageComposeScene(180, 120, Density(1f)) {
            val source = rememberLayerBackdrop(recordScale = 0.5f) {
                logicalSize = size
                drawRect(Color.Red)
                drawRect(Color.Blue, Offset(size.width / 2f, 0f), Size(size.width / 2f, size.height))
            }
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.offset(offset.intValue.dp).size(120.dp, 100.dp).layerBackdrop(source))
                Box(
                    Modifier.offset(60.dp, 58.dp).size(52.dp, 38.dp).graphicsLayer().drawBackdrop(
                        source, { RectangleShape }, { blur(3f) }, shadow = null,
                    ),
                )
            }
        }
        try {
            for (x in listOf(0, 40, 0)) {
                offset.intValue = x
                val expected = if (x == 0) Color.Blue else Color.Red
                assertEquals(expected.toArgb(), scene.frame { it.getColor(78, 82) }, "source x=$x")
                assertEquals(Size(120f, 100f), logicalSize)
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun blurWithoutLiveShaderClipsEvenWithPressLight() {
        val scene = ImageComposeScene(112, 112, Density(1f)) {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                Box(
                    Modifier.offset(24.dp, 24.dp).size(64.dp).drawBackdrop(
                        backdrop = rememberCanvasBackdrop { drawRect(Color.Blue) },
                        shape = { ContinuousCapsule },
                        effects = { blur(10f) },
                        shadow = null,
                        melt = true,
                        pressLight = GlassPressLightState(),
                    ),
                )
            }
        }
        try {
            scene.frame {
                assertEquals(Color.Blue.toArgb(), it.getColor(56, 56))
                assertEquals(Color.White.toArgb(), it.getColor(27, 27))
                assertEquals(Color.White.toArgb(), it.getColor(92, 54))
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun dragAndPressLightOnlyRebuildTheAffectedPair() {
        val offset = mutableStateOf(0f)
        val light = GlassPressLightState()
        val rebuilds = IntArray(4)
        val scene = ImageComposeScene(456, 140, Density(1f)) {
            val source = rememberCanvasBackdrop { drawRect(Color(0xFF203040)) }
            GlassMeltGroup(Modifier.fillMaxSize()) {
                repeat(4) { i ->
                    Box(
                        Modifier.offset((20 + i * 104).dp, 20.dp).size(100.dp)
                            .glassTransform { if (i == 0) translationX = offset.value }
                            .drawBackdrop(source, { ContinuousCapsule }, {
                                rebuilds[i]++
                                runtimeShaderEffect("light", SOFT_GLASS_LIVE_SHADER, "content") {
                                    applySoftGlass(SoftGlassStyle(), size.width, size.height, 50f)
                                }
                            }, shadow = null, melt = true, pressLight = if (i == 0) light else null),
                    )
                }
            }
        }
        fun neighborPatch() = scene.frame { image ->
            IntArray(12 * 16) { image.getColor(125 + it % 12, 62 + it / 12) }
        }
        try {
            repeat(4) { scene.render().close() }
            rebuilds.fill(0)
            offset.value = 2f
            val resting = neighborPatch()
            assertEquals(listOf(1, 1, 0, 0), rebuilds.toList())
            light.update(true, 45f, 0f, 120f, 0.9f, noise = 0f)
            val lit = neighborPatch()
            assertEquals(listOf(2, 2, 0, 0), rebuilds.toList())
            assertTrue(lit.indices.count { lit[it] != resting[it] } > 20)
            light.clear()
            assertTrue(resting.contentEquals(neighborPatch()))
            assertEquals(listOf(3, 3, 0, 0), rebuilds.toList())
        } finally {
            scene.close()
        }
    }

    @Test
    fun approachingNeighborLeavesOppositeEdgeUnchanged() {
        val move = mutableStateOf(0f)
        val scene = ImageComposeScene(390, 144, Density(1f)) {
            val source = rememberCanvasBackdrop {
                for (j in -4..11) for (i in -4..11) {
                    val color = if ((i + j) % 2 == 0) Color(0xFF095073) else Color(0xFFFBB532)
                    drawRect(color, Offset(i * 16f, j * 16f), Size(16f, 16f))
                }
            }
            GlassMeltGroup(Modifier.fillMaxSize().background(Color.White)) {
                repeat(2) { index ->
                    Box(
                        Modifier.offset((30 + index * 168).dp, 32.dp).size(160.dp, 80.dp)
                            .glassTransform { if (index == 1) translationX = -move.value }
                            .drawBackdrop(source, { ContinuousCapsule }, {
                                blur(10f, TileMode.Mirror)
                                runtimeShaderEffect("test", SOFT_GLASS_LIVE_SHADER, "content") {
                                    applySoftGlass(SoftGlassStyle(), size.width, size.height)
                                }
                            }, shadow = null, melt = true),
                    )
                }
            }
        }
        fun leftPixels(dx: Float): IntArray {
            move.value = dx
            return scene.frame { bitmap -> IntArray(90 * 80) { bitmap.getColor(30 + it % 90, 32 + it / 90) } }
        }
        try {
            val reference = leftPixels(0f)
            for (dx in listOf(0.1f, 4f, 0f)) {
                val current = leftPixels(dx)
                for (i in current.indices) for (shift in 0..16 step 8) {
                    val delta = abs((reference[i] shr shift and 255) - (current[i] shr shift and 255))
                    assertTrue(delta <= 2, "dx=$dx, pixel=$i, delta=$delta")
                }
            }
        } finally {
            scene.close()
        }
    }
}
