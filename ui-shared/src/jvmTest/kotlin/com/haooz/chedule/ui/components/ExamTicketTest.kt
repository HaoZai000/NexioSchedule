package com.haooz.chedule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.ExamInfo
import com.haooz.chedule.ui.activities.classschedule.AgendaTimelineCard
import com.haooz.chedule.ui.screens.toExpandCourse
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.nexioui.theme.NexioTheme
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ExamTicketTest {
    @Test
    fun ticketNotchesExposeTheSurfaceEvenAtMinimumWidth() {
        val scene = ImageComposeScene(120, 56, density = Density(4f)) {
            Box(Modifier.fillMaxSize().background(Color.Yellow)) {
                ExamTicket(Color(0xFF3053C1), Modifier.width(30.dp), compact = true)
            }
        }
        try {
            scene.render().use { image ->
                Bitmap.makeFromImage(image).use { pixels ->
                    assertEquals(Color.Yellow.toArgb(), pixels.getColor(2, 28))
                    assertEquals(Color.Yellow.toArgb(), pixels.getColor(117, 28))
                    assertEquals(Color(0xFF3053C1).toArgb(), pixels.getColor(2, 16))
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun timelineExamsShowTheTicketWithoutTheAgendaStripe() {
        val exam = AgendaItem("id", "高等数学", "2026-12-12", "09:00", "11:00", location = "B203",
            color = 0xFF3053C1, exam = ExamInfo(seat = "07"))
        val scene = ImageComposeScene(720, 420, density = Density(3f)) {
            CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                NexioTheme(isDark = false) {
                    Row(Modifier.fillMaxSize().background(Color.White)) {
                        listOf(130f, 72f, 38f, 22f).forEach { height ->
                            AgendaTimelineCard(exam, 540, 660, isDark = false, cardCornerRadius = 8f,
                                cardHeightDp = height, modifier = Modifier.width(60.dp)) {}
                        }
                    }
                }
            }
        }
        try {
            scene.render().use { image ->
                Bitmap.makeFromImage(image).use { pixels ->
                    val tint = Color(exam.color).toArgb()
                    assertTrue((20..360).none { y -> pixels.getColor(7, y) == tint })
                    // 空间紧凑时先让时间胶囊让位，38dp 仍能完整放下一枚票签和一行科目。
                    for ((index, height) in listOf(130, 72, 38).withIndex()) {
                        val x = 180 * index + 60
                        assertTrue((6 until height * 3 - 6).any { y -> pixels.getColor(x, y) == tint })
                    }
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun onlyOrdinaryAgendaDetailsKeepTheLeftStripe() {
        val exam = AgendaItem("id", "高等数学", "2026-12-12", "09:00", "11:00", location = "B203",
            color = 0xFF3053C1, exam = ExamInfo(seat = "07"))
        val scene = ImageComposeScene(720, 720, density = Density(2f)) {
            CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                NexioTheme(isDark = false) {
                    Column(Modifier.fillMaxSize().background(Color.LightGray).padding(12.dp)) {
                        for (item in listOf(exam, exam.copy(exam = null))) {
                            CourseInfoCard(item.toExpandCourse(5), viewingWeek = 5, onEdit = {},
                                modifier = Modifier.padding(bottom = 12.dp), agenda = item)
                        }
                    }
                }
            }
        }
        try {
            scene.render().use { image ->
                Bitmap.makeFromImage(image).use { pixels ->
                    val stripe = Color(exam.color).toArgb()
                    assertNotEquals(stripe, pixels.getColor(26, 100))
                    assertTrue((180 until 680).any { y -> pixels.getColor(26, y) == stripe })
                }
            }
        } finally {
            scene.close()
        }
    }
}
