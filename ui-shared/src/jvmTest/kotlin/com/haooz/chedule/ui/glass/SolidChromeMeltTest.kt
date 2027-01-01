// Copyright (C) 2027 Haooz · AGPL-3.0-only

package com.haooz.chedule.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.chedule.ui.activities.setting.SettingsSearchField
import com.haooz.chedule.ui.components.BackToNowFloatingButton
import com.haooz.chedule.ui.components.ScheduleBottomBar
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.bottomFloatingPadding
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronBackward
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCanvasBackdrop
import com.haooz.softglass.melt.GlassMeltGroup
import com.haooz.softglass.melt.glassTransform
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 用实际控件保留层级、图标、阴影和动画锚点。画布 400 × 180 dp，坐标断言用 px。 */
class SolidChromeMeltTest {
    private fun withScene(
        dark: Boolean = false,
        content: @Composable (GlassBackdrop) -> Unit,
        check: ImageComposeScene.() -> Unit,
    ) {
        val app = AppMaterialSettings.level
        val ui = NexioMaterial.level
        var reads = 0
        try {
            AppMaterialSettings.apply(AppMaterialSettings.NONE)
            val scene = ImageComposeScene(800, 360, Density(2f)) {
                CompositionLocalProvider(LocalForcedDarkTheme provides dark) {
                    NexioTheme(isDark = dark) {
                        val source = rememberCanvasBackdrop { reads++ }
                        GlassMeltGroup(Modifier.fillMaxSize().background(Color(0xFF978781))) {
                            content(source)
                        }
                    }
                }
            }
            try {
                repeat(3) { scene.render().close() }
                scene.check()
                assertEquals(0, reads)
            } finally {
                scene.close()
            }
        } finally {
            AppMaterialSettings.apply(app)
            NexioMaterial.level = ui
        }
    }

    private fun <T> ImageComposeScene.frame(read: (Bitmap) -> T): T =
        render().use { image -> Bitmap.makeFromImage(image).use(read) }

    @Test
    fun backButtonFollowsBothTheEndArcAndTheTopEdgeOfSearch() {
        val dx = mutableFloatStateOf(0f)
        val dy = mutableFloatStateOf(20f)
        val alpha = mutableFloatStateOf(1f)
        withScene(content = { source ->
            IconButton(
                onClick = {},
                icon = NexioIcons.ChevronBackward,
                contentDescription = null,
                backdrop = source,
                backdropAlpha = alpha.floatValue,
                shadowAlpha = alpha.floatValue,
                modifier = Modifier.offset(16.dp, 25.dp).glassTransform {
                    translationX = dx.floatValue
                    translationY = dy.floatValue
                },
            )
            SettingsSearchField(
                query = "",
                onQueryChange = {},
                expanded = false,
                onExpandedChange = {},
                modifier = Modifier.offset(0.dp, 80.dp).padding(horizontal = 6.dp),
                backdrop = source,
            )
        }) {
            // 返回键中心 x=74，搜索框左圆心 x=77、顶边 y=160。向右拖过圆心前后，
            // 右肩都应在到达搜索框之前展开，不能在最后一行突然拐成直角。
            var previous = 0
            for (step in 0..24) {
                dx.floatValue = step * 0.25f
                frame { pixels ->
                    fun edge(y: Int) = (76..145).last { (pixels.getColor(it, y) and 255) > 195 }
                    val right = edge(159)
                    assertTrue(right - edge(152) >= 10, "右肩未展开 dx=${dx.floatValue}")
                    if (step > 0) assertTrue(abs(right - previous) <= 2, "右肩跳变 $previous → $right")
                    previous = right
                }
            }
            dx.floatValue = 0f
            dy.floatValue = 26f
            alpha.floatValue = 0f
            fun contact() = frame { pixels ->
                IntArray(120 * 28) { pixels.getColor(24 + it % 120, 140 + it / 120) and 255 }
            }
            val hidden = contact()
            alpha.floatValue = 0.01f
            val first = contact()
            assertTrue(first.indices.maxOf { abs(first[it] - hidden[it]) } <= 6)
            alpha.floatValue = 1f
            val full = contact()
            assertTrue(full.indices.count { full[it] - hidden[it] > 80 } > 400)
        }
    }

    @Test
    fun todayEmergesWithoutCoveringTheTabsOrTintingTheFarEdge() {
        val progress = mutableFloatStateOf(0f)
        for (dark in listOf(false, true)) {
            progress.floatValue = 0f
            withScene(dark, content = { source ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    ScheduleBottomBar(
                        navBarStyle = "bar",
                        isShiftMode = false,
                        selectedTab = 0,
                        onTabSelected = {},
                        onSettingsBounds = {},
                        liquidGlassBackdrop = source,
                    )
                    Box(Modifier.padding(bottom = bottomFloatingPadding() + 56.dp)) {
                        BackToNowFloatingButton(
                            onClick = {},
                            backdrop = source,
                            label = "今",
                            emergeFromBottomBar = true,
                            budProgress = { progress.floatValue },
                        )
                    }
                }
            }) {
                // 上沿 y=204，实际露出前连阴影都应保持不变。反向收起经过同一组位置。
                fun bar() = frame { pixels ->
                    IntArray(300 * 100) { pixels.getColor(190 + it % 300, 185 + it / 300) }
                }
                val resting = bar()
                for (i in listOf(40, 41, 65, 80, 120, 165, 170, 174, 180, 200, 180, 165, 120, 65, 41, 40)) {
                    progress.floatValue = i / 200f
                    val now = bar()
                    if (i <= 41) assertTrue(now.contentEquals(resting), "藏入底栏时仍在绘制 i=$i")
                    for (y in 204..212) for (x in 220..275) {
                        val index = (y - 185) * 300 + x - 190
                        assertEquals(resting[index], now[index], "远端串色 ($x,$y), i=$i")
                    }
                    if (i == 120) {
                        val color = now[(190 - 185) * 300 + 400 - 190]
                        assertTrue((color and 255) - (color shr 16 and 255) > 90)
                    }
                }
            }
        }
    }
}
