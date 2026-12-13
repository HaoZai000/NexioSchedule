package com.haooz.chedule.ui.activities.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.ui.activities.campus.CampusEntries
import com.haooz.chedule.ui.activities.campus.CampusList
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.window.ScreenCornerRadiiPx
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class CampusHomeMotionTest {
    @Test
    fun campusIsVisibleBeforeReleaseAndSettlesOnItsOwnDarkSurface() {
        val pull = CampusPullState()
        val scene = ImageComposeScene(390, 800, density = Density(1f)) {
            NexioTheme(isDark = false) {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    Box(Modifier.fillMaxSize().campusHomeMotion(pull)
                        .graphicsLayer { alpha = pull.homeAlpha }.background(Color.White)) {
                        Box(Modifier.offset(180.dp, 100.dp).size(8.dp).background(Color.Red))
                        Box(Modifier.offset(180.dp, 700.dp).size(8.dp).background(Color.Blue))
                    }
                    CampusReveal(pull) {
                        CampusHomeFrame(pull) {
                            DocumentPageScaffold(title = CampusStr.title(), onBack = {}, fixedTitleOnly = true) { behavior, _ ->
                                CampusList(behavior, extraBottom = CampusReturnHeight) {
                                    item { CampusEntries(emptyList(), LocalDate(2026, 12, 12), { Modifier }) {} }
                                }
                            }
                        }
                    }
                }
            }
        }
        var nanos = 0L
        fun frame(check: ((Bitmap) -> Unit)? = null) {
            nanos += 16_666_667L
            scene.render(nanos).use { image ->
                if (check != null) Bitmap.makeFromImage(image).use(check)
            }
        }
        val surface = Color(0xFF2D3238).toArgb()
        val card = Color(0xFF3D444C).toArgb()
        try {
            frame()
            pull.begin(800f, 168f)
            pull.onPostScroll(Offset.Zero, Offset(0f, 110f), NestedScrollSource.UserInput)
            frame { pixels ->
                // 松手前左侧已经露出半透明的学校卡片，提示文字以外不是纯底色。
                assertEquals(surface, pixels.getColor(4, 36))
                assertTrue(pixels.getColor(80, 36) in (surface + 1) until card)
                assertEquals(Color.White.toArgb(), pixels.getColor(80, 120))
            }
            pull.onPostScroll(Offset.Zero, Offset(0f, 58f), NestedScrollSource.UserInput)
            frame()
            val preview = pull.fraction
            pull.finish(released = true)
            frame()
            assertEquals(preview, pull.fraction)
            repeat(3) { frame() }
            assertTrue(pull.fraction > preview && pull.fraction < 1f)
            var peak = 0f
            repeat(48) {
                frame()
                peak = maxOf(peak, pull.fraction)
                if (pull.fraction > 1f) assertEquals(CampusPhase.Campus, pull.phase)
            }
            assertTrue(peak > 1.01f)
            assertEquals(1f, pull.fraction)
            assertEquals(CampusPhase.Campus, pull.phase)
            frame { pixels ->
                // 折叠标题居中，左侧不再有返回箭头，首卡紧接顶栏。
                assertTrue((12..48).all { x -> (12..40).all { y -> Color(pixels.getColor(x, y)).red < 0.4f } })
                assertTrue((150..240).any { x -> Color(pixels.getColor(x, 26)).red > 0.8f })
                assertEquals(card, pixels.getColor(195, 68))
                assertEquals(card, pixels.getColor(20, 96))
                val handle = Color(0xFF484D53).toArgb()
                assertEquals(surface, pixels.getColor(195, 735))
                assertEquals(handle, pixels.getColor(195, 736))
                assertEquals(surface, pixels.getColor(3, 740))
                assertEquals(surface, pixels.getColor(386, 740))
                assertEquals(handle, pixels.getColor(3, 778))
            }
            val button = Offset(195f, 768f)
            scene.sendPointerEvent(PointerEventType.Press, button, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Release, button, type = PointerType.Touch)
            frame()
            assertEquals(CampusPhase.Leaving, pull.phase)
            var trough = 0f
            repeat(48) {
                frame { pixels ->
                    if (pull.fraction < 0f) {
                        // 过冲时上下标记必须移动相同距离，不能固定下沿拉伸页面。
                        val dy = (800f * pull.fraction).toInt()
                        val top = (60..110).first { pixels.getColor(184, it) == Color.Red.toArgb() }
                        val bottom = (660..710).first { pixels.getColor(184, it) == Color.Blue.toArgb() }
                        assertTrue(top - 100 in (dy - 1)..(dy + 1))
                        assertEquals(600, bottom - top)
                        assertEquals(Color.White.toArgb(), pixels.getColor(195, 799))
                    }
                }
                trough = minOf(trough, pull.fraction)
            }
            assertTrue(800f * trough < -1f, "退出弹簧应有可见的整页过冲")
            assertEquals(0f, pull.fraction)
            assertEquals(CampusPhase.Home, pull.phase)
            frame { assertEquals(Color.White.toArgb(), it.getColor(80, 36)) }
        } finally {
            scene.close()
        }
    }

    @Test
    fun fixedCampusColorsAreScopedToHomeNotServicePages() {
        for (dark in listOf(false, true)) {
            val pull = CampusPullState().apply { open() }
            val scene = ImageComposeScene(390, 800, density = Density(1f)) {
                NexioTheme(isDark = dark) {
                    val appColors = NexioTheme.colorScheme
                    CampusReveal(pull) {
                        CampusHomeFrame(pull) {
                            assertEquals(CampusColors.colorScheme, NexioTheme.colorScheme)
                            assertTrue(NexioTheme.isDark)
                        }
                        assertEquals(dark, NexioTheme.isDark)
                        assertEquals(appColors, NexioTheme.colorScheme)
                    }
                }
            }
            try {
                scene.render().close()
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun onlyTopCornersInterpolateFromPhysicalRadiiAndStopAtTarget() {
        val corners = ScreenCornerRadiiPx(topLeft = 24f, topRight = 48f, bottomRight = 18f, bottomLeft = 12f)
        assertEquals(corners, corners.campusCorners(36f, -0.02f))
        assertEquals(corners.copy(topLeft = 30f, topRight = 42f), corners.campusCorners(36f, 0.5f))
        assertEquals(corners.copy(topLeft = 36f, topRight = 36f), corners.campusCorners(36f, 1.03f))
    }

    @Test
    fun movingPixelsKeepsCardOriginStableAndClipsOnlyWhileDisplaced() {
        val fraction = mutableFloatStateOf(0f)
        val density = Density(1f)
        val shape = ScreenCornerRadiiPx(topLeft = 24f, topRight = 16f)
        lateinit var card: LayoutCoordinates
        var origin = Offset.Unspecified
        val scene = ImageComposeScene(width = 120, height = 160, density = density) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                Box(Modifier.fillMaxSize().campusHomeMotion(shape) { fraction.floatValue }
                    .graphicsLayer {}.background(Color.White)) {
                    Box(Modifier.offset(20.dp, 32.dp).size(16.dp).onGloballyPositioned { card = it }
                        .drawBehind {
                            // 模拟转场中卡片因内容变化重绘，重新读取玻璃采样原点。
                            fraction.floatValue
                            origin = card.positionInWindow()
                            drawRect(Color.Red)
                        })
                }
            }
        }
        try {
            for (dy in listOf(0, 24, 0, 40, 96, 160, 72, 0)) {
                origin = Offset.Unspecified
                fraction.floatValue = dy / 160f
                scene.render().use { image ->
                    Bitmap.makeFromImage(image).use { bitmap ->
                        if (dy == 160) {
                            assertEquals(Color.Black.toArgb(), bitmap.getColor(60, 159))
                        } else {
                            assertEquals(Offset(20f, 32f), origin)
                            assertEquals(Color.Red.toArgb(), bitmap.getColor(28, dy + 40))
                            assertEquals(Color.White.toArgb(), bitmap.getColor(60, dy + 1))
                            val corner = if (dy == 0) Color.White else Color.Black
                            assertEquals(corner.toArgb(), bitmap.getColor(1, dy + 1))
                            assertEquals(corner.toArgb(), bitmap.getColor(118, dy + 1))
                        }
                    }
                }
            }
        } finally {
            scene.close()
        }
    }
}
