package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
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
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.motion.LocalMorphSourceExclusions
import com.haooz.nexioui.motion.ParallelMorphCoordinator
import com.haooz.nexioui.motion.TransitionLayerSnapshot
import com.haooz.nexioui.motion.freezeSource
import com.haooz.nexioui.motion.rememberMorphSourceExclusions
import com.haooz.nexioui.motion.rememberParallelMorphCoordinator
import com.haooz.nexioui.theme.NexioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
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
        lateinit var open: () -> Unit
        lateinit var close: () -> Unit
        val scene = ImageComposeScene(287, 435, density = Density(1.25f)) {
            CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                NexioTheme(isDark = false) {
                    val layer = rememberGraphicsLayer()
                    source = remember(layer) { CampusSource(CampusService.Exams, TransitionLayerSnapshot(layer)) }
                    TestCampusHost(
                        onCoordinator = { coord ->
                            open = {
                                val bounds = source.bounds
                                if (!bounds.isEmpty) {
                                    coord.open(
                                        sourceIds = setOf<Any>(source.sourceId()),
                                        payload = CampusPagePayload(CampusService.Exams, source, bounds),
                                    )
                                }
                            }
                        },
                        homeBackground = Color.Black,
                        home = {
                            AppNexioTheme(CampusColors) {
                                Box(Modifier.fillMaxSize().background(Color.Black).padding(12.dp)) {
                                    Card(Modifier.size(129.dp, 87.dp).then(source.entryModifier()),
                                        cornerRadius = CampusEntryRadius) {}
                                }
                            }
                        },
                    ) { _, onBack ->
                        close = onBack
                        Box(Modifier.fillMaxSize().background(Color.White))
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
            open()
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
        lateinit var open: (CampusService) -> Unit
        lateinit var back: () -> Unit
        lateinit var coordinator: ParallelMorphCoordinator<CampusPagePayload>
        val scene = ImageComposeScene(360, 500, density = Density(1f)) {
            CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                NexioTheme(isDark = false) {
                    val sources = CampusService.entries.associateWith { service ->
                        val layer = rememberGraphicsLayer()
                        remember(layer) { CampusSource(service, TransitionLayerSnapshot(layer)) }
                    }
                    TestCampusHost(
                        onCoordinator = { coord ->
                            coordinator = coord
                            open = { service ->
                                val source = sources.getValue(service)
                                val bounds = source.bounds
                                if (!bounds.isEmpty) {
                                    coord.open(
                                        sourceIds = setOf<Any>(source.sourceId()),
                                        payload = CampusPagePayload(service, source, bounds),
                                    )
                                }
                            }
                        },
                        home = {
                            Box(Modifier.fillMaxSize().background(Color.White).padding(16.dp)) {
                                CampusEntries(emptyList(), LocalDate(2026, 12, 12),
                                    entryModifier = { sources.getValue(it).entryModifier() }, onOpen = open)
                            }
                        },
                    ) { service, onBack ->
                        assertEquals(coordinator.sessions.lastOrNull()?.payload?.service, service)
                        back = onBack
                        Box(Modifier.fillMaxSize().background(Color.Red))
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
                assertTrue(coordinator.sessions.isEmpty(), service.name)
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun secondServiceOpensWhileFirstIsStillClosing() = runBlocking {
        lateinit var open: (CampusService) -> Unit
        val backs = mutableMapOf<CampusService, () -> Unit>()
        lateinit var coordinator: ParallelMorphCoordinator<CampusPagePayload>
        val captures = mutableListOf<List<String>>()
        val scene = ImageComposeScene(360, 500, density = Density(1f)) {
            CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                NexioTheme(isDark = false) {
                    val sources = CampusService.entries.associateWith { service ->
                        val layer = rememberGraphicsLayer()
                        remember(layer) { CampusSource(service, TransitionLayerSnapshot(layer)) }
                    }
                    TestCampusHost(
                        onCoordinator = { coord ->
                            coordinator = coord
                            open = { service ->
                                val source = sources.getValue(service)
                                val bounds = source.bounds
                                if (!bounds.isEmpty) {
                                    coord.open(
                                        sourceIds = setOf<Any>(source.sourceId()),
                                        payload = CampusPagePayload(service, source, bounds),
                                    )
                                }
                            }
                        },
                        onCapture = { exclude ->
                            captures += exclude.map { it.toString() }.sorted()
                        },
                        home = {
                            Box(Modifier.fillMaxSize().background(Color.White).padding(16.dp)) {
                                CampusEntries(emptyList(), LocalDate(2026, 12, 12),
                                    entryModifier = { sources.getValue(it).entryModifier() }, onOpen = open)
                            }
                        },
                    ) { service, onBack ->
                        backs[service] = onBack
                        Box(
                            Modifier.fillMaxSize().background(
                                if (service == CampusService.Exams) Color.Red else Color.Blue
                            )
                        )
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
            open(CampusService.Exams)
            repeat(28) { frame() }
            assertEquals(listOf(CampusService.Exams), coordinator.sessions.map { it.payload.service })
            assertTrue(coordinator.sessions.single().started)
            assertEquals(listOf(listOf("campus-entry:Exams")), captures)
            // 注册到协调器的形变控制器驱动共享背景；漏注册时这里会停在 1 / 0
            assertTrue(coordinator.sessions.single().morph != null, "会话应注册形变控制器")
            assertTrue(coordinator.backdropScale() < 0.99f, "展开后背景应缩小")
            assertTrue(coordinator.backdropBlur() > 0.9f, "展开后背景应模糊")

            // A 退出途中立即点开 B：A 保持退出、B 立即加入并展开，背景先排除 {A, B}
            backs.getValue(CampusService.Exams)()
            open(CampusService.Grades)
            assertEquals(
                listOf(CampusService.Exams, CampusService.Grades),
                coordinator.sessions.map { it.payload.service },
            )
            assertTrue(coordinator.sessions.first().exiting)
            repeat(8) { frame() }
            assertTrue(coordinator.sessions.last().started, "B 的展开被放行")
            assertTrue(coordinator.sessions.first().exiting, "A 尚未播完，继续退出")
            assertTrue(captures.contains(listOf("campus-entry:Exams", "campus-entry:Grades")))

            // A 退出播完：先录只排除 B 的快照再移除 A，B 继续展开
            delay(com.haooz.nexioui.motion.MORPH_BACKGROUND_SCALE_EXIT_MILLIS + 100L)
            repeat(8) { frame() }
            assertEquals(listOf(CampusService.Grades), coordinator.sessions.map { it.payload.service })
            assertTrue(captures.contains(listOf("campus-entry:Grades")), "A 落回背景后只排除 B")
            assertFalse(coordinator.sessions.single().exiting)

            // 再把 B 收起，最后恢复实时首页
            backs.getValue(CampusService.Grades)()
            repeat(28) { frame() }
            delay(com.haooz.nexioui.motion.MORPH_BACKGROUND_SCALE_EXIT_MILLIS + 50L)
            assertEquals(Color.White.toArgb(), frame())
            assertTrue(coordinator.sessions.isEmpty())
        } finally {
            scene.close()
        }
    }
}

/**
 * 测试用校园页形变宿主：复刻 CampusScreen 的首页录制层、共享背景与会话覆盖层，
 * 让像素/时序测试直接驱动真实协调器。
 */
@Composable
private fun TestCampusHost(
    onCoordinator: (ParallelMorphCoordinator<CampusPagePayload>) -> Unit,
    onCapture: (Set<Any>) -> Unit = {},
    homeBackground: Color = CampusColors.colorScheme.surface,
    home: @Composable () -> Unit,
    content: @Composable (CampusService, onBack: () -> Unit) -> Unit,
) {
    val exclusions = rememberMorphSourceExclusions()
    val pageLayer = rememberGraphicsLayer()
    var request by remember { mutableIntStateOf(0) }
    val lastRecorded = remember { intArrayOf(-1) }
    val morph = rememberParallelMorphCoordinator<CampusPagePayload>(
        captureBackdrop = { exclude ->
            onCapture(exclude)
            if (exclude.isNotEmpty()) exclusions.excludeSources(exclude)
            try {
                request++
                while (lastRecorded[0] != request) withFrameNanos { }
                val snapshot = if (pageLayer.size.width > 0 && pageLayer.size.height > 0) {
                    TransitionLayerSnapshot(pageLayer)
                } else {
                    null
                }
                snapshot?.freezeSource()
                snapshot
            } finally {
                if (exclude.isNotEmpty()) exclusions.restoreSources()
            }
        },
    )
    onCoordinator(morph)
    CompositionLocalProvider(LocalMorphSourceExclusions provides exclusions) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize().drawWithContent {
                    if (lastRecorded[0] != request) {
                        pageLayer.record { this@drawWithContent.drawContent() }
                        lastRecorded[0] = request
                        drawLayer(pageLayer)
                    } else if (morph.backgroundSnapshot == null) {
                        drawContent()
                    }
                },
            ) { home() }
            CampusMorphBackdrop(morph = morph, backgroundColor = homeBackground)
            CampusMorphSessionHost(morph, content = content)
        }
    }
}
