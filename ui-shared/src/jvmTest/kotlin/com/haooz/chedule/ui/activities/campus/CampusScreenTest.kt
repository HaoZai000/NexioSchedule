package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.ExamInfo
import com.haooz.chedule.ui.activities.main.CampusColors
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.TransitionLayerSnapshot
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.theme.NexioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap

class CampusScreenTest {
    @Test
    fun schoolSpansBothColumnsAndEachServiceHasItsOwnAnchor() {
        val date = LocalDate(2026, 12, 12)
        val exam = AgendaItem("id", "高等数学期末考试（上）", date.toString(), "09:00", "11:00",
            location = "第三教学楼 B203", exam = ExamInfo())
        for (width in listOf(320, 412, 840)) {
            val exams = when (width) {
                320 -> examSchedule(listOf(exam.copy(title = "大学英语I")), date, 600)
                412 -> emptyList()
                else -> examSchedule(listOf(exam), date, 420)
            }
            val anchors = mutableMapOf<CampusService, Rect>()
            val scene = ImageComposeScene(width, 600, density = Density(1f)) {
                NexioTheme(isDark = width == 412) {
                    Box(Modifier.fillMaxSize().background(NexioTheme.colorScheme.surface).padding(16.dp)) {
                        CampusEntries(exams, date, entryModifier = { service ->
                            Modifier.onGloballyPositioned { anchors[service] = it.boundsInRoot() }
                        }) {}
                    }
                }
            }
            try {
                scene.render().use { image ->
                    val anchor = anchors.getValue(CampusService.Exams)
                    val grades = anchors.getValue(CampusService.Grades)
                    val update = anchors.getValue(CampusService.Update)
                    val credits = anchors.getValue(CampusService.Credits)
                    assertEquals(anchor.right + 12f, grades.left)
                    assertEquals(anchor.top, grades.top)
                    assertEquals(anchor.bottom + 12f, update.top)
                    assertEquals(anchor.left, update.left)
                    assertEquals(grades.bottom + 12f, credits.top)
                    if (exams.isNotEmpty()) {
                        assertTrue(anchor.height > grades.height)
                        assertTrue(update.top > credits.top)
                    }
                    assertEquals(grades.left, credits.left)
                    assertEquals(16f, anchor.left)
                    assertEquals((width - 44) / 2f, anchor.width)
                    assertTrue(anchor.top > 60f)
                    Bitmap.makeFromImage(image).use { pixels ->
                        val gutter = pixels.getColor(0, 0)
                        val center = width / 2
                        val middle = anchor.center.y.toInt()
                        val card = pixels.getColor(center, 22)
                        assertTrue(card != gutter)
                        assertEquals(gutter, pixels.getColor(center, middle))
                        assertEquals(card, pixels.getColor(center + 10, middle))
                        assertEquals(card, pixels.getColor(center - 10, anchor.bottom.toInt() + 52))
                        assertEquals(card, pixels.getColor(center + 10, credits.top.toInt() + 40))
                    }
                }
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun darkCardDoesNotLeakLightDestinationAlongMorphEdges() {
        lateinit var source: CampusSource
        lateinit var close: () -> Unit
        var selected by mutableStateOf<CampusSource?>(null)
        val scene = ImageComposeScene(287, 435, density = Density(1.25f)) {
            CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                NexioTheme(isDark = false) {
                    val layer = rememberGraphicsLayer()
                    source = remember(layer) { CampusSource(CampusService.Exams, TransitionLayerSnapshot(layer)) }
                    Box(Modifier.fillMaxSize()) {
                        CampusPageTransition(selected, Unit, onClosed = { selected = null }, homeBackground = Color.Black, home = {
                            AppNexioTheme(CampusColors) {
                                Box(Modifier.fillMaxSize().background(Color.Black).padding(12.dp)) {
                                    Card(Modifier.size(129.dp, 87.dp).then(source.entryModifier(selected)),
                                        cornerRadius = CampusEntryRadius) {}
                                }
                            }
                        }) { _, onBack ->
                            close = onBack
                            Box(Modifier.fillMaxSize().background(Color.White))
                        }
                    }
                }
            }
        }
        var index = 0
        var worst = 0
        var checked = 0
        fun frame() {
            scene.render(++index * 16_666_667L).use { image ->
                Bitmap.makeFromImage(image).use { pixels ->
                    val center = pixels.getColor(96, 70) and 255
                    if (center in 65..200) {
                        checked++
                        for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
                            worst = maxOf(worst, (pixels.getColor(x, y) and 255) - center)
                        }
                    }
                }
            }
        }
        try {
            frame()
            selected = source
            repeat(48) { frame() }
            assertTrue(checked > 0)
            checked = 0
            close()
            repeat(42) { frame() }
            assertTrue(checked > 0)
            assertTrue(worst <= 3, "edge brighter than solid card by $worst")
        } finally {
            scene.close()
        }
    }

    @Test
    fun allFourCardsExpandAndReturnToTheirOwnSlot() = runBlocking {
        var selected by mutableStateOf<CampusSource?>(null)
        lateinit var open: (CampusService) -> Unit
        lateinit var back: () -> Unit
        val scene = ImageComposeScene(360, 500, density = Density(1f)) {
            CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                NexioTheme(isDark = false) {
                    val sources = CampusService.entries.associateWith { service ->
                        val layer = rememberGraphicsLayer()
                        remember(layer) { CampusSource(service, TransitionLayerSnapshot(layer)) }
                    }
                    open = { selected = sources.getValue(it) }
                    Box(Modifier.fillMaxSize()) {
                        CampusPageTransition(selected, Unit, onClosed = { selected = null }, home = {
                            Box(Modifier.fillMaxSize().background(Color.White).padding(16.dp)) {
                                CampusEntries(emptyList(), LocalDate(2026, 12, 12),
                                    entryModifier = { sources.getValue(it).entryModifier(selected) }, onOpen = open)
                            }
                        }) { service, onBack ->
                            assertEquals(selected?.service, service)
                            back = onBack
                            Box(Modifier.fillMaxSize().background(Color.Red))
                        }
                    }
                }
            }
        }
        var nanos = 0L
        fun frame(): Int {
            nanos += 50_000_000L
            return scene.render(nanos).use { image ->
                Bitmap.makeFromImage(image).use { it.getColor(180, 450) }
            }
        }
        try {
            assertEquals(Color.White.toArgb(), frame())
            for (service in CampusService.entries) {
                open(service)
                val frames = List(28) { frame() }
                assertNotEquals(Color.Red.toArgb(), frames.first())
                // 源卡和目的页之外的白色背景应先压暗，再被展开的红色页面覆盖。
                assertTrue(frames.any { argb ->
                    val red = (argb shr 16) and 255
                    red in 100..249 && red == (argb and 255)
                }, service.name)
                assertEquals(Color.Red.toArgb(), frames.last(), service.name)
                back()
                repeat(28) { frame() }
                // NexioUI 退出时会等背景缩放实际走满指定时长，离屏帧时钟不推进这段等待。
                delay(com.haooz.nexioui.motion.MORPH_BACKGROUND_SCALE_EXIT_MILLIS + 50L)
                assertEquals(Color.White.toArgb(), frame())
                assertNull(selected)
            }
        } finally {
            scene.close()
        }
    }
}
