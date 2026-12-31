package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import kotlin.math.*
import kotlin.random.Random

// 各轴、出现时机和远近独立取样，避免位置和发射时间相关造成整齐的斜线。
internal data class ParticleSeed(
    val x: Float, val delay: Float, val depth: Float, val phase: Float, val spin: Float,
)

private fun distribution(): List<ParticleSeed> {
    val rng = Random(4267)
    return List(64) { i ->
        ParticleSeed(((i * .618034f + .09f * rng.nextFloat()) % 1f), rng.nextFloat(),
            rng.nextFloat(), TURN * rng.nextFloat(), rng.nextFloat() * 2 - 1)
    }
}

internal val particles = distribution()
internal val violet = Color(0xff946cf9)
internal val ice = Color(0xff94cfff)
internal val teal = Color(0xff27b99c)
internal val ink = Color(0xff314373)
internal val peach = Color(0xffff7d9f)
internal val seaGold = Color(0xffffbe46)

internal fun DrawScope.seasonShow(outfit: Outfit, t: Float, origin: Offset) {
    val w = size.width
    val h = size.height
    val unit = min(size.minDimension * .074f, 24.dp.toPx())
    if (unit <= 0f || t <= 0f || t >= 1f) return
    val count = when (outfit) {
        Outfit.Lantern -> 10
        Outfit.Rabbit -> 24
        Outfit.Bamboo, Outfit.Graduate -> 22
        Outfit.Wizard -> 28
        Outfit.Santa -> 48
        Outfit.Lion, Outfit.Fortune, Outfit.Voyager -> 29
        Outfit.Rain, Outfit.Solstice, Outfit.Reindeer -> 32
        Outfit.Blossom, Outfit.Sprout, Outfit.Cupid, Outfit.Harvest -> 22
        Outfit.Pinwheel, Outfit.Jester, Outfit.Reader, Outfit.Magpie, Outfit.Builder -> 19
        else -> return
    }
    val compact = size.height < 270.dp.toPx()
    repeat(if (compact) (count * .66f).roundToInt() else count) { i ->
        val seed = particles[i]
        val phase = seed.phase
        val near = seed.depth
        val duration = .83f - .246f * near
        val f = (t - seed.delay * (1f - duration)) / duration
        if (f !in 0f..1f) return@repeat
        val fade = f.window(0f, .136f, .746f, 1f)
        val radius = unit * (.54f + .59f * near) * fade
        if (radius <= 0f) return@repeat
        val alpha = (.41f + .52f * near) * fade
        val x = w * seed.x + sin(TURN * f + phase) * unit * (.43f + near)
        when (outfit) {
            Outfit.Lantern -> {
                val p = Offset(x, h * (1.062f - f * (1.08f + seed.depth * .26f)))
                val r = radius * .53f
                halo(p, r * 3f, honey, .96f * alpha)
                rotate(sin(TURN * f + phase) * 9f, p) { lantern(p, r) }
                sparkle(p + Offset(1.154f, 1.35f) * r, r * .38f, honey)
            }
            Outfit.Bamboo -> {
                val p = Offset(x + (f - .5f) * w * .26f, h * (f * 1.17f - .084f))
                rotate(i * 42f + seed.spin * 375f * f, p) {
                    val r = radius * .734f
                    val half = Offset(r * (.31f + .12f * sin(phase + 12 * f)), r)
                    drawOval(if (i % 2 == 0) teal else Color(0xff77ca80), p - half,
                        Size(half.x * 2, half.y * 2), alpha = alpha)
                    drawLine(Color.White, p - Offset(0f, r * .5f), p + Offset(0f, r * .78f), r * .103f, alpha = alpha)
                }
            }
            Outfit.Santa -> {
                val p = Offset(x + unit * seed.spin * f * 2.6f, h * (f * 1.11f - .059f))
                if (i % 4 == 0) rotate(f * 168f * seed.spin, p) {
                    snowflake(p, radius * .53f, alpha)
                } else {
                    drawCircle(ice, radius * .168f, p, alpha = alpha * .78f)
                    drawCircle(Color.White, radius * .109f, p, alpha = alpha)
                }
            }
            Outfit.Graduate -> {
                val flight = 4f * f * (1f - f)
                val p = Offset(x, h * (1.066f - flight * (.594f + seed.depth * .49f)))
                rotate(seed.spin * 540f * f + phase * 33f, p) {
                    val r = radius * .69f
                    drawLine(ink, p - Offset(r * .63f, 0f), p + Offset(r * .63f, 0f), .58f * r, StrokeCap.Round, alpha = alpha)
                    drawLine(Color(0xfffff4ca), p - Offset(r * .63f, 0f), p + Offset(r * .63f, 0f),
                        .398f * r, StrokeCap.Round, alpha = alpha)
                    drawLine(peach, p - Offset(0f, r * .33f), p + Offset(0f, r * .395f), r * .26f, alpha = alpha)
                }
            }
            Outfit.Rabbit -> {
                val p = Offset(x, h * (.73f - .538f * f + .105f * sin(phase + TURN * f)))
                val r = radius * (.342f + .16f * sin(phase + 15f * f))
                if (i % 4 == 0) halo(p, r * 2.8f, honey, alpha)
                sparkle(p, r, if (i % 3 == 0) seaGold else honey)
            }
            Outfit.Wizard -> {
                val u = t.section(.662f + seed.delay * .103f, .895f + .104f * seed.delay)
                if (u <= 0f || u >= 1f) return@repeat
                val angle = phase + seed.spin * u * 1.45f
                val distance = min(w, h) * (.153f + near * .408f) * u * (2f - u)
                val p = origin + radial(angle) * distance
                val r = unit * .424f * u.pulse(0f, .36f, 1f)
                sparkle(p, r, if (i % 2 == 0) violet else honey)
            }
            Outfit.Solstice, Outfit.Reindeer -> {
                val p = Offset(x, h * (f * 1.12f - .06f))
                snowflake(p, radius * .34f, alpha)
            }
            Outfit.Rain -> {
                val at = Offset(x, h * (1.22f * f - .105f))
                drawLine(ice, at, at + Offset(-.19f, .83f) * radius, .074f * radius, StrokeCap.Round, alpha = alpha)
            }
            Outfit.Lion, Outfit.Fortune, Outfit.Voyager, Outfit.Jester -> {
                val burst = origin + radial(phase) * min(w, h) * (.23f + near * .54f) * (1f - (1f - f) * (1f - f))
                val p = burst + Offset(0f, f * f * unit * 3.5f)
                val tint = when {
                    i % 2 == 0 -> honey
                    outfit == Outfit.Jester && i % 3 == 0 -> violet
                    else -> Trinket.red
                }
                rotate(f * seed.spin * 540f, p) {
                    drawLine(tint, p, p + Offset(0f, .498f * radius), .205f * radius, StrokeCap.Round, alpha = alpha)
                }
            }
            Outfit.Cupid, Outfit.Blossom, Outfit.Sprout, Outfit.Harvest -> {
                val y = if (outfit == Outfit.Cupid) h * (1.06f - 1.14f * f) else h * (1.12f * f - .06f)
                ornament(Offset(x, y), radius * .55f) {
                    rotate(seed.spin * 247f * f, Offset.Zero) {
                        when (outfit) {
                            Outfit.Cupid -> drawPath(Trinket.heart, peach, alpha = alpha)
                            Outfit.Blossom -> drawPath(Trinket.petal, peach, alpha = alpha)
                            else -> drawPath(Trinket.leaf, if (outfit == Outfit.Harvest) seaGold else teal, alpha = alpha)
                        }
                    }
                }
            }
            Outfit.Pinwheel, Outfit.Reader, Outfit.Magpie, Outfit.Builder -> {
                val at = Offset(x, h * (1f - f) * (.48f + seed.depth * .54f))
                val tint = if (outfit == Outfit.Builder || outfit == Outfit.Magpie) honey else ice
                sparkle(at, radius * .353f, tint.copy(alpha))
            }
        }
    }
}

internal fun DrawScope.snowflake(at: Offset, r: Float, alpha: Float) {
    if (r <= 0f) return
    repeat(6) { i ->
        val ray = radial(i * TURN / 6)
        val arm = Offset(ray.y, -ray.x)
        drawLine(ice, at, at + ray * r, r * .174f, StrokeCap.Round, alpha = alpha)
        val joint = at + ray * (.56f * r)
        drawLine(ice, joint, joint + (ray + arm) * (.277f * r), r * .123f, StrokeCap.Round, alpha = alpha)
        drawLine(ice, joint, joint + (ray - arm) * (.277f * r), r * .123f, StrokeCap.Round, alpha = alpha)
    }
    drawCircle(Color.White, r * .224f, at, alpha = alpha)
}
