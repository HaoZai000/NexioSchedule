package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawWinterTerm(decor: BriefingDecor, p: DecorPalette, m: DecorMotion) {
    when (decor) {
        BriefingDecor.TERM_LIDONG -> drawFrozenEave(p, m)
        BriefingDecor.TERM_XIAOXUE -> drawSnowCottage(p, m)
        BriefingDecor.TERM_DAXUE -> drawSnowPine(p, m)
        BriefingDecor.TERM_XIAOHAN -> drawPlumBranch(p, m)
        BriefingDecor.TERM_DAHAN -> drawIceRosette(p, m)
        else -> Unit
    }
}

private val snow = Color(0xFFF4FAFF)

/** 立冬。瓦檐遮住冰凌根部，每根冰柱都有迎光面与背光面。 */
private fun DrawScope.drawFrozenEave(p: DecorPalette, m: DecorMotion) {
    val blue = p.accent
    val heights = floatArrayOf(.56f, .935f, .69f, 1.185f, .806f, .482f)
    heights.forEachIndexed { i, height ->
        val x = -.763f + i * .303f
        val tip = Offset(x + .031f, -.59f + height)
        paper(Path().apply {
            moveTo(x - .164f, -.59f)
            lineTo(tip.x, tip.y)
            lineTo(x + .163f, -.59f)
            close()
        }, blue)
        drawPath(Path().apply {
            moveTo(x - .132f, -.573f)
            lineTo(x + .028f, tip.y - .082f)
            lineTo(x - .022f, -.573f)
            close()
        }, snow.copy(alpha = .73f))
    }
    val eave = Path().apply {
        moveTo(-1f, -.799f)
        quadraticTo(0f, -.576f, 1f, -.799f)
        lineTo(.944f, -.503f)
        quadraticTo(0f, -.307f, -.944f, -.503f)
        close()
    }
    paper(eave, blue.ink(.47f))
    inkLine(Path().apply {
        moveTo(-.967f, -.788f)
        quadraticTo(-.64f, -.966f, -.294f, -.754f)
        cubicTo(.074f, -.701f, .597f, -.963f, .967f, -.788f)
    }, snow, .196f)
    val u = m.progress2
    drawDrop(Offset(-.429f, .44f + .511f * u * u), .16f, blue.copy(alpha = loopEnvelope(u, .1f, .25f)))
    drawSparkle(Offset(.19f, .28f), .074f + .073f * m.breath, snow)
}

/** 小雪。暖窗在墙内，烟从烟囱后升起，积雪最后压住檐口和墙脚。 */
private fun DrawScope.drawSnowCottage(p: DecorPalette, m: DecorMotion) {
    val wall = p.accent.ink(.18f)
    val roof = wall.ink(.31f)
    repeat(2) { i ->
        val t = (m.progress2 + i * .5f) % 1f
        val y = -.618f - .364f * t
        val x = .452f + .227f * t
        drawCircle(p.overlay.copy(alpha = .86f * loopEnvelope(t)), .048f + .075f * t, Offset(x, y))
    }
    drawDecorRect(roof, Offset(.351f, -.619f), Size(.218f, .663f), .033f)
    drawDecorRect(wall, Offset(-.658f, .007f), Size(1.316f, .751f), .062f)
    val window = Color(0xFFEFA950).sunlit(.2f + .42f * m.breath)
    drawDecorRect(window, Offset(-.32f, .075f), Size(.64f, .503f), .049f)
    drawLine(roof, Offset(0f, .075f), Offset(0f, .58f), .049f)
    drawLine(roof, Offset(-.32f, .31f), Offset(.32f, .31f), .044f)
    paper(Path().apply {
        moveTo(-.925f, .094f)
        lineTo(0f, -.674f)
        lineTo(.925f, .094f)
        close()
    }, roof)
    inkLine(Path().apply {
        moveTo(-.892f, .012f)
        lineTo(-.015f, -.679f)
        lineTo(.892f, .012f)
    }, snow, .149f)
    val drift = Path().apply {
        moveTo(-.968f, .796f)
        cubicTo(-.69f, .504f, -.39f, .699f, .025f, .669f)
        quadraticTo(.637f, .524f, .983f, .772f)
        quadraticTo(0f, 1.12f, -.968f, .796f)
        close()
    }
    paper(drift, snow)
    drawSnowCrystal(Offset(-.69f + .071f * m.sway, -.63f), .245f, p.accent, spin = m.spin / 3f)
}

/** 大雪。松枝按从下到上的顺序叠放，雪边沿每一层枝梢起伏。 */
private fun DrawScope.drawSnowPine(p: DecorPalette, m: DecorMotion) {
    val pine = p.accent.mixWith(Color(0xFF176A62), .63f)
    drawMatteOval(Offset(-.925f, .729f), Size(1.85f, .268f), snow)
    drawDecorRect(pine.ink(.46f), Offset(-.105f, .346f), Size(.21f, .53f), .032f)
    for (i in 0..2) {
        val base = .608f - i * .437f
        val width = .887f - i * .207f
        val x = i * .026f * m.sway
        val top = base - .743f
        val tier = Path().apply {
            moveTo(x, top)
            quadraticTo(x + width * .28f, base - .26f, x + width, base)
            quadraticTo(x + width * .63f, base + .109f, x, base + .017f)
            quadraticTo(x - width * .58f, base + .128f, x - width, base)
            quadraticTo(x - width * .37f, base - .166f, x, top)
            close()
        }
        paper(tier, pine.sunlit(.08f * i))
        val cap = Path().apply {
            moveTo(x - width * .89f, base - .069f)
            quadraticTo(x - width * .326f, base - .381f, x - .105f, top + .074f)
            quadraticTo(x, top - .097f, x + .105f, top + .074f)
            quadraticTo(x + width * .43f, base - .283f, x + width * .89f, base - .069f)
            quadraticTo(x + width * .45f, base - .009f, x + width * .18f, base - .27f)
            quadraticTo(x, base - .083f, x - width * .195f, base - .252f)
            quadraticTo(x - width * .583f, base - .041f, x - width * .89f, base - .069f)
            close()
        }
        drawPath(cap, snow)
    }
    val t = m.progress2
    drawSnowCrystal(Offset(.748f + m.sway * .075f, -.886f + 1.13f * t), .213f,
        p.accent.copy(alpha = loopEnvelope(t)), branch = false, spin = m.spin)
}

/** 小寒。梅花跟随整根枝条轻摆，花瓣由外向内收进深色花心。 */
private fun DrawScope.drawPlumBranch(p: DecorPalette, m: DecorMotion) {
    val bark = Color(0xFF76525B)
    val red = Color(0xFFE4576D)
    rotate(3f * m.sway, Offset(-.83f, .867f)) {
        val branch = Path().apply {
            moveTo(-.843f, .878f)
            cubicTo(-.561f, .203f, .477f, .309f, .702f, -.88f)
            moveTo(-.279f, .351f)
            quadraticTo(-.584f, -.028f, -.351f, -.644f)
        }
        inkLine(branch, bark.ink(), .103f)
        inkLine(branch, bark, .062f)
        inkLine(Path().apply {
            moveTo(-.755f, .633f)
            quadraticTo(-.602f, .422f, -.376f, .345f)
        }, snow, .095f)
        fun blossom(c: Offset, r: Float, tone: Color) {
            repeat(5) { i ->
                val a = i * .4f * PI.toFloat()
                val petal = c + Offset(sin(a), -cos(a)) * (.56f * r)
                drawMatteCircle(petal, .49f * r, if (i % 2 == 0) tone else tone.sunlit(.19f))
            }
            drawCircle(tone.ink(.48f), .321f * r, c)
            repeat(5) { i ->
                val a = i * .4f * PI.toFloat()
                drawCircle(Color(0xFFFFDE8B), .084f * r, c + Offset(sin(a), -cos(a)) * (.213f * r))
            }
        }
        blossom(Offset(-.421f, -.287f), .381f, red)
        blossom(Offset(.213f, .063f), .311f, red.sunlit(.24f))
        blossom(Offset(.583f, -.528f), .227f, red)
        drawMatteCircle(Offset(.704f, -.873f), .102f, red)
    }
    drawSnowCrystal(Offset(-.04f, -.795f), .195f, p.accent, spin = -m.spin / 3f)
}

/** 大寒。六片冰棱共用同一切面，里层六边形与外层晶枝反向缓转。 */
private fun DrawScope.drawIceRosette(p: DecorPalette, m: DecorMotion) {
    val blue = p.accent
    val ice = Path().apply {
        moveTo(-.092f, -.148f)
        lineTo(-.076f, -.766f)
        lineTo(0f, -1.014f)
        lineTo(.076f, -.766f)
        lineTo(.092f, -.148f)
        close()
    }
    val half = Path().apply {
        moveTo(0f, -.154f)
        lineTo(0f, -1.014f)
        lineTo(.076f, -.766f)
        lineTo(.092f, -.148f)
        close()
    }
    val crystal = Path()
    repeat(6) { i ->
        val a = i * PI.toFloat() / 3f
        val x = .35f * sin(a)
        val y = -.35f * cos(a)
        if (i == 0) crystal.moveTo(x, y) else crystal.lineTo(x, y)
        rotate(m.spin / 6f + i * 60f, Offset.Zero) {
            drawPath(ice, blue.sunlit(.36f))
            drawPath(half, blue.ink(.21f))
            inkLine(ice, blue.ink(.3f), .026f)
            for (side in -1..1 step 2) {
                drawLine(blue, Offset(0f, -.473f), Offset(.29f * side, -.733f), .078f, StrokeCap.Round)
                drawLine(blue, Offset(0f, -.65f), Offset(.16f * side, -.845f), .055f, StrokeCap.Round)
            }
        }
    }
    crystal.close()
    rotate(-m.spin / 6f, Offset.Zero) {
        drawPath(crystal, blue.ink(.17f))
        inkLine(crystal, snow, .029f)
    }
    drawSparkle(Offset.Zero, .2f + .048f * m.breath, snow)
}
