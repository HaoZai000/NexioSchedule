package com.haooz.chedule.ui.activities.oobe

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.VertexMode
import androidx.compose.ui.graphics.Vertices
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val SEGMENTS = 12
private const val COLUMNS = 3 * SEGMENTS + 1
private const val ROWS = 4 * SEGMENTS + 1

/** 相邻曲面共用边上的顶点。光源是平滑的径向渐变，只需在顶点求值，三角形内由 Skia 插值。 */
internal class GlowMesh {
    val vertices: Vertices

    init {
        val points = List(COLUMNS * ROWS) { Offset.Zero }
        val indices = buildList {
            for (y in 0 until ROWS - 1) {
                for (x in 0 until COLUMNS - 1) {
                    val i = y * COLUMNS + x
                    add(i)
                    add(i + 1)
                    add(i + COLUMNS)
                    add(i + COLUMNS)
                    add(i + 1)
                    add(i + COLUMNS + 1)
                }
            }
        }
        vertices = Vertices(VertexMode.Triangles, points, points, List(points.size) { Color.White }, indices)
    }

    // 原网格的两端切线均为一个格宽/高，混合偏导为零，Hermite 可简化成角点插值 + 切线项。
    private val weight = FloatArray(SEGMENTS + 1) { i ->
        val t = i.toFloat() / SEGMENTS
        t * t * (3f - 2f * t)
    }

    fun update(
        control: Array<FloatArray>,
        width: Int,
        height: Int,
        lights: Array<FloatArray>,
        colors: Array<FloatArray>,
        power: Float,
        lightness: Float,
    ) {
        val brightness = 1f + power * 0.25f
        val gain = 0.75f + 0.025f * lightness
        for (y in 0 until ROWS) {
            val row = (y / SEGMENTS).coerceAtMost(3)
            val v = y - row * SEGMENTS
            val ty = weight[v]
            val dy = (v.toFloat() / SEGMENTS - ty) / 4f
            val lightY = 0.5f - y.toFloat() / (ROWS - 1)
            for (x in 0 until COLUMNS) {
                val col = (x / SEGMENTS).coerceAtMost(2)
                val u = x - col * SEGMENTS
                val tx = weight[u]
                val dx = (u.toFloat() / SEGMENTS - tx) / 3f
                val corner = row * 4 + col
                val a = control[corner]
                val b = control[corner + 1]
                val c = control[corner + 4]
                val d = control[corner + 5]
                val index = y * COLUMNS + x
                val px = mix(mix(a[0], b[0], tx), mix(c[0], d[0], tx), ty) + dx
                val py = mix(mix(a[1], b[1], tx), mix(c[1], d[1], tx), ty) + dy
                vertices.positions[2 * index] = px * width
                vertices.positions[2 * index + 1] = (1f - py) * height
                val lightX = x.toFloat() / (COLUMNS - 1) - 0.5f
                vertices.colors[index] = lightColor(lightX, lightY, lights, colors, brightness, gain)
            }
        }
    }

    private fun lightColor(
        x: Float,
        y: Float,
        lights: Array<FloatArray>,
        colors: Array<FloatArray>,
        brightness: Float,
        gain: Float,
    ): Int {
        var r = 0.949f
        var g = 0.961f
        var b = 0.984f
        for (i in lights.indices) {
            val dx = lights[i][0] - x
            val dy = lights[i][1] - y
            val dist2 = dx * dx + dy * dy
            if (dist2 >= 0.25f) continue
            val t = 1f - 2f * sqrt(dist2)
            val s = t * t * (3f - 2f * t)
            r = mix(r, colors[i][0], s)
            g = mix(g, colors[i][1], s)
            b = mix(b, colors[i][2], s)
        }
        val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
        fun channel(value: Float) = (mix(luma, value, brightness) * gain * 255f).roundToInt().coerceIn(0, 255)
        return (0xff shl 24) or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
    }

    private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
}
