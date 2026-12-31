package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.sin

private object Squash {
    // 五瓣各有圆肩和圆底，瓜蒂两侧比中央高。每片的接缝靠下一片盖住。
    val outer = motifPath("M28 -26 C50 -56 96 -48 102 -6 C110 43 78 77 41 58 C17 47 12 -6 28 -26Z")
    val cheek = motifPath("M4 -30 C34 -76 73 -52 77 1 C82 51 56 84 18 66 C-5 56 -13 -5 4 -30Z")
    val belly = motifPath("M0 -39 C-23 -39 -39 -14 -39 20 C-39 58 -23 77 0 77 C24 77 39 57 39 20 C39 -14 23 -39 0 -39Z")
    val fold = motifPath("M28 -21 C43 -2 45 39 32 57 M65 -21 Q84 16 64 48")
    val glints = motifPath("M-64 -16 Q-60 -31 -46 -36 M-90 -5 Q-87 -15 -81 -19 M-23 -9 Q-17 -24 -7 -25")
    val stalk = motifPath("M-18 -34 C-6 -46 -4 -60 -13 -77 Q-8 -86 8 -82 C15 -65 7 -52 22 -35 Q0 -25 -18 -34Z")
    val stemLight = motifPath("M-3 -72 Q2 -57 -4 -44")
    val vine = motifPath("M0 -58 C-22 -89 -54 -94 -65 -74 C-74 -56 -45 -53 -45 -69 Q-45 -76 -53 -74")
    val eye = motifPath("M21 -1 Q16 -1 19 -7 L32 -25 Q36 -30 39 -24 L50 -4 Q53 2 47 2Z")
    val grin = motifPath("M-56 17 Q-46 23 -33 24 L-32 32 L-21 34 L-20 26 Q8 30 21 26 L24 34 L34 31 L34 23 Q48 22 56 15 C47 41 26 54 7 55 L6 46 L-6 46 L-7 55 Q-43 51 -56 17Z")
}

/** 万圣夜和感恩节共用扁圆的瓜身，表情与卷须各自独立。 */
internal fun DrawScope.drawAutumnPumpkin(c: Offset, r: Float, p: DecorPalette, m: DecorMotion, lit: Boolean) {
    drawInMotif(c, r) {
        val pumpkin = p.accent
        val stem = if (lit) Color(0xff634427) else p.accent2.mixWith(Color.Black, .34f)
        val shade = Color(0xff943713)
        drawOval(shade.copy(alpha = .13f), Offset(-82f, 62f), Size(164f, 23f))
        // 以底部为支点。鼓起时横向收一点，灯光和五官都随果皮变化。
        scale(1f - .012f * m.sway, 1f + .017f * m.sway, Offset(0f, 77f)) {
            paintMotif(Squash.stalk, stem)
            traceMotif(Squash.stemLight, Color(0x72ffefaa), 4f)
            if (!lit) {
                rotate(m.sway * 4f, Offset(0f, -58f)) { traceMotif(Squash.vine, p.accent2, 4f) }
                drawLeaf(Offset(5f, -64f), 55f, p.accent2, 65f + m.sway2 * 6f, .58f, stem.copy(alpha = .45f))
            }
            for (dir in -1..1 step 2) scale(dir.toFloat(), 1f, Offset.Zero) {
                paintMotif(Squash.outer, pumpkin.mixWith(shade, .16f), .23f, .19f)
                paintMotif(Squash.cheek, pumpkin.mixWith(Color(0xffffb334), .23f), .22f, .26f)
            }
            paintMotif(Squash.belly, pumpkin.mixWith(Color(0xffffbf42), .39f), .2f, .16f)
            for (dir in -1..1 step 2) scale(dir.toFloat(), 1f, Offset.Zero) {
                traceMotif(Squash.fold, shade.copy(alpha = .32f), 3.2f)
            }
            traceMotif(Squash.glints, Color(0x9bffe1a2), 5.8f)
            if (lit) {
                val glow = .71f + .17f * m.sway2 + .095f * sin(10f * PI.toFloat() * m.progress)
                val rim = p.accent2.mixWith(shade, .25f)
                val light = Color(0xfffff3a5).copy(alpha = glow)
                for (dir in -1..1 step 2) scale(dir.toFloat(), 1f, Offset.Zero) {
                    drawPath(Squash.eye, rim)
                    translate(0f, 2.4f) { drawPath(Squash.eye, light) }
                }
                drawPath(Squash.grin, rim)
                translate(0f, 2.4f) { drawPath(Squash.grin, light) }
            } else {
                drawCircle(Color(0xafffe8a7), 3f, Offset(-67f, -6f))
                drawCircle(Color(0x8ffff7be), 2.5f, Offset(-17f, -14f))
            }
        }
    }
}
