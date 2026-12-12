package com.haooz.chedule.ui.activities.campus

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** 入口和空态共用同一组轮廓，着色由各自的 Icon 提供。 */
internal object CampusIcons {
    val exams = outline(
        "ExamTicket",
        "M5 4.5 H19 Q22 4.5 22 7.5 V9.5 C18.8 9.9 18.8 14.1 22 14.5 V16.5 " +
            "Q22 19.5 19 19.5 H5 Q2 19.5 2 16.5 V14.5 C5.2 14.1 5.2 9.9 2 9.5 V7.5 Q2 4.5 5 4.5 Z " +
            "M16.4 12 A4.4 4.4 0 1 1 7.6 12 A4.4 4.4 0 1 1 16.4 12 Z M12 9.7 V12 L13.6 13",
    )

    val grades = outline(
        "GradeLookup",
        "M18.2 10.5 A7.7 7.7 0 1 1 2.8 10.5 A7.7 7.7 0 1 1 18.2 10.5 Z " +
            "M16 16 L21.2 21.2 M7.2 13.4 V11.3 M10.5 13.4 V7.6 M13.8 13.4 V9.4",
    )

    val update = outline(
        "TimetableUpdate",
        "M10.3 20.5 H6.5 Q3 20.5 3 17 V8 Q3 4.5 6.5 4.5 H17.5 Q21 4.5 21 8 V10 " +
            "M7.5 2.5 V6.5 M16.5 2.5 V6.5 M3 9.5 H21 M6.7 13 H9.6 M6.7 16.7 H8.3 " +
            "M21.4 15.8 A4.4 4.4 0 1 0 21.2 19 M21.4 12.9 V15.8 H18.5",
    )

    val credits = outline(
        "ElectiveCredits",
        "M2.5 9 Q1.5 8.5 2.5 8 L11 3.9 Q12 3.4 13 3.9 L21.5 8 Q22.5 8.5 21.5 9 " +
            "L13 13.1 Q12 13.6 11 13.1 Z M5.5 10.6 V15.8 C5.5 19.8 18.5 19.8 18.5 15.8 V10.6 " +
            "M21.5 8.6 V16.2 M21.5 18.8 V19.8",
    )

    private fun outline(name: String, path: String): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = PathParser().parsePathString(path).toNodes(),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
}
