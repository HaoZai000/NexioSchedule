package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

/** 统一在半径 100 的局部画布里作画，轮廓复用，只有动件需要逐帧重新定位。 */
internal inline fun DrawScope.drawInMotif(c: Offset, r: Float, draw: DrawScope.() -> Unit) {
    if (r <= 0f) return
    withTransform({
        translate(c.x, c.y)
        scale(r / 100f, r / 100f, Offset.Zero)
    }, draw)
}

internal fun motifPath(data: String) = PathParser().parsePathString(data).toPath()

internal fun DrawScope.paintMotif(path: Path, color: Color, shade: Float = .17f, lift: Float = .12f) {
    val bounds = path.getBounds()
    drawPath(path, matteBrush(color, bounds.topLeft, bounds.size, shade, lift))
}

internal fun DrawScope.traceMotif(path: Path, color: Color, width: Float) {
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
