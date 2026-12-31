package com.haooz.chedule.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.haooz.softglass.shape.Continuity
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

internal enum class Mood { Awake, Smile, Wink, Sleep, Curious, Stars, Dizzy, Shy, Serious, Surprise, Drowsy, Proud }

// Icon Composer 的位置是相对画布中心的变换。保留双眼各自的比例、高光缺口与倾角。
private object Art {
    fun path(d: String) = PathParser().parsePathString(d).toPath()
    // 从 08-Class.svg 四条直边还原卡片局部坐标。先求 G2 轮廓，再放回原图标的倾角和斜切。
    // 阴影、填充、描边和流光遮罩共用这一份路径。
    private fun outline(inset: Float) = Path().apply {
        addOutline(Continuity.Default.createRoundedRectangleOutline(
            size = Size(707.1f - 2 * inset, 528.28f - 2 * inset),
            topLeft = 126f - inset, topRight = 113f - inset,
            bottomRight = 116f - inset, bottomLeft = 106f - inset,
        ))
        translate(Offset(inset, inset))
        transform(Matrix().apply {
            this[0, 0] = .985204f
            this[0, 1] = -.171386f
            this[1, 0] = .20255f
            this[1, 1] = .979272f
            this[3, 0] = 119.58f
            this[3, 1] = 379.57f
        })
    }
    val tile = outline(0f)
    val bevel = outline(12f)
    val line = path("M217 488.5 C225 488.5 232 493 235 500 L672 429 L783 370 A5.7 5.7 0 0 1 789 380 L677 440 L237 512 C235 522 227 529 217 529 A20.25 20.25 0 0 1 217 488.5Z")
    val left = path("M493 534C495 517 509 516 524 522C557 534 581 579 583 628C586 690 554 750 498 754C446 759 404 706 397 646C392 606 405 562 430 544C440 536 448 539 455 548C468 561 490 554 493 534Z").apply {
        transform(Matrix().apply { translate(53.2f, 23.2f); scale(.9f, .9f) })
    }
    val right = path("M719 506C721 489 734 488 748 493C784 505 809 550 811 604C815 668 779 723 729 726C678 729 636 678 626 618C619 575 636 533 655 517C663 510 672 511 679 520C693 535 716 525 719 506Z").apply {
        transform(Matrix().apply { translate(88.44f, 18.44f); scale(.88f, .88f) })
    }
    val smile = path("M-76 30 C-47 -43 15 -57 73 6")
    val sleep = path("M-67 7 Q4 47 68 -14")
    val crescent = path("M-51 60 C-29 92 12 103 42 69 C20 86 -17 91 -51 60Z")
    val star = path("M0 -104 L29 -34 L97 -27 L46 20 L64 86 L0 54 L-64 86 L-46 20 L-97 -27 L-29 -34Z")
    val curl = path("M0 0 C-35 -42 -60 37 0 41 C87 47 72 -86 -13 -70 C-112 -54 -97 83 -7 92")
    val heart = path("M0 68 C-140 -22 -42 -104 0 -42 C42 -104 140 -22 0 68Z")
    val blue = Brush.linearGradient(
        0f to Color(0xff82a6f9), .19f to Color(0xff769bf6), .55f to Color(0xff7faaf7),
        .78f to Color(0xff8cb9f8), 1f to Color(0xffa3d3fb), start = Offset(460f,309f), end = Offset(545f,838f)
    )
    // 两只眼的高度与倾角不同，沿用源图中各自的渐变轴，反光随视线轻微反向移动。
    private fun iris(start: Offset, end: Offset) = Brush.linearGradient(
        0f to Color(0xff233355), .30f to Color(0xff20315c), .58f to Color(0xff2d4587),
        .86f to Color(0xff405fbb), 1f to Color(0xff4c6ed3), start = start, end = end,
    )
    val leftIris = iris(Offset(476f, 497f), Offset(498f, 703f))
    val rightIris = iris(Offset(695f, 451f), Offset(723f, 657f))
    val rim = Brush.linearGradient(
        0f to Color.White, .38f to Color(0xbdffffff), .72f to Color(0x67caf0ff), 1f to Color(0xffefffff),
        start = Offset(391f, 315f), end = Offset(546f, 820f),
    )
    val bounce = Brush.linearGradient(
        0f to Color(0x9df1ffff), .33f to Color(0x00ccedff), .65f to Color(0x003769da), 1f to Color(0x483666d7),
        start = Offset(248f, 343f), end = Offset(795f, 822f),
    )
    val sky = Brush.radialGradient(
        0f to Color(0x4bdefdff), 1f to Color(0x00dcfaff), center = Offset(286f, 338f), radius = 370f,
    )
    val starlight = Brush.linearGradient(
        listOf(Color(0xfffffadd), Color(0xffffdb7a), Color(0xffffaa49)), Offset(-32f, -84f), Offset(28f, 95f),
    )
    val dark = Color(0xff22376a)
    val gold = Color(0xffffd675)
    val stroke = Stroke(36f, cap = StrokeCap.Round)
    val shadows = arrayOf(Stroke(20f), Stroke(36f), Stroke(52f), Stroke(72f))
    val shadowInks = arrayOf(Color(0x1f3054a7), Color(0x103655be), Color(0x09375ddd), Color(0x05397beb))
    val edge = Stroke(14f)
    val innerEdge = Stroke(16f)
    val fineStroke = Stroke(7.5f, cap = StrokeCap.Round)
    val lineGlow = Stroke(26f)
    val cheeks = Brush.radialGradient(
        listOf(Color(0xb6ff869b), Color(0x00ff869b)), Offset.Zero, 75f,
    )
    val highlight = Brush.linearGradient(
        0f to Color.Transparent, .52f to Color(0x64eaffff), 1f to Color.Transparent,
        start = Offset(-100f, 50f), end = Offset(100f, 92f)
    )
}

// 只记录最后画出的姿态，不触发重组。快速连击和欢迎页起飞都从这一帧接续。
internal class FaceMemory {
    var last = SmallPose()
    var clothes: Fitting? = null
}

internal data class Fitting(val outfit: Outfit, val scale: Float = 1f)

internal fun fit(from: Fitting, next: Outfit, t: Float): Fitting {
    if (from.outfit == next) return Fitting(next, mix(from.scale, 1f, t.ease(0f, 1f)))
    return if (t < .32f) from.copy(scale = from.scale * (1f - t.ease(0f, .32f)))
    else Fitting(next, t.ease(.32f, .773f) + .072f * t.pulse(.673f, .806f, .986f))
}

@Composable
private fun rememberFitting(memory: FaceMemory, outfit: Outfit): () -> Fitting {
    val settled = remember(outfit) { Fitting(outfit) }
    val previous = remember(outfit) { memory.clothes ?: settled }
    val change = remember(outfit) { Animatable(if (previous == settled) 1f else 0f) }
    LaunchedEffect(change) {
        if (change.value < 1f) change.animateTo(1f, tween(468, easing = LinearEasing))
    }
    return { if (change.value == 1f) settled else fit(previous, outfit, change.value) }
}

@Composable
internal fun MascotFace(
    modifier: Modifier,
    mood: Mood = Mood.Awake,
    motion: Boolean = true,
    outfit: Outfit = Outfit.Plain,
    reaction: Int = 0,
    touch: () -> Float = { 0f },
    animateOnMount: Boolean = true,
    smallMotion: () -> SmallPose? = { null },
    memory: FaceMemory = remember { FaceMemory() },
) {
    val fitting = if (motion) rememberFitting(memory, outfit) else null
    val blink = remember(mood) {
        val last = memory.last.mood
        val open = mood == Mood.Awake && (last == Mood.Smile || last == Mood.Sleep || last == Mood.Shy)
        Animatable(if (motion && open) .156f else 1f)
    }
    val glance = remember { Animatable(0f) }
    LaunchedEffect(motion, mood) {
        glance.snapTo(0f)
        if (motion && blink.value < 1f) blink.animateTo(1f, tween(146)) else blink.snapTo(1f)
        if (motion && (mood == Mood.Awake || mood == Mood.Curious || mood == Mood.Drowsy)) {
            while (true) {
                delay(Random.nextLong(3400, 7300))
                repeat(if (mood == Mood.Awake && Random.nextInt(5) == 0) 2 else 1) {
                    if (it != 0) delay(98)
                    blink.animateTo(.085f, tween(74))
                    blink.animateTo(1f, tween(if (mood == Mood.Drowsy) 260 else 132))
                }
                if (mood == Mood.Awake && Random.nextBoolean()) {
                    glance.animateTo(if (Random.nextBoolean()) .74f else -.74f, tween(240))
                    delay(610)
                    glance.animateTo(0f, tween(410))
                }
            }
        }
    }
    val first = remember { if (animateOnMount) 0 else reaction }
    val gesture = remember(reaction) { mood }
    val start = remember(reaction) { memory.last }
    val bounce = remember(reaction) {
        Animatable(if (motion && reaction != 0 && reaction != first) 0f else 1f)
    }
    LaunchedEffect(bounce, motion) {
        if (!motion) bounce.snapTo(1f)
        else if (bounce.value < 1f) bounce.animateTo(1f, tween(reactionDuration(gesture), easing = LinearEasing))
    }
    Canvas(modifier) {
        val local = if (motion) smallMotion() else null
        val finger = if (motion) touch().coerceIn(-1f, 1f) else 0f
        val t = if (motion && local == null) bounce.value else 1f
        val action = local ?: reactionPose(gesture, t)
        val idle = motion && local == null && t == 1f
        val base = action.copy(
            mood = action.mood ?: mood,
            gaze = (action.gaze + finger + if (idle) glance.value else 0f).coerceIn(-1f, 1f),
            slide = action.slide + finger * .046f,
            blink = if (idle) blink.value else action.blink,
            squash = if (idle) (1f - blink.value) * .019f else action.squash,
        )
        val pose = if (t < .13f) start.towards(base, t.ease(0f, .13f)) else base
        memory.last = pose
        val clothes = fitting?.invoke()
        memory.clothes = clothes
        drawPet(center, size.minDimension, pose, clothes?.outfit ?: outfit, wear = clothes?.scale ?: 1f)
        if (pose.play != null || (motion && (t < 1f || abs(finger) >= .08f))) {
            if (pose.play != null) drawExtras(pose)
            drawPetAccents(gesture, t, finger)
        }
    }
}

// 欢迎页、飞行和主页共用同一个落脚点。压扁时下沿保持不动。
internal fun DrawScope.drawPet(
    at: Offset, side: Float, pose: SmallPose, outfit: Outfit, wear: Float = 1f, lantern: Float = 1f,
) {
    val unit = side / 880f
    val squash = pose.squash
    withTransform({
        translate(at.x + pose.slide * side, at.y + (squash * .34f - pose.lift) * side)
        rotate(pose.gaze * 5.5f + pose.tilt, Offset.Zero)
        scale(unit * (1f + squash * .65f), unit * (1f - squash), Offset.Zero)
        translate(-512f, -512f)
    }) {
        drawMascotArt(outfit, pose.mood ?: Mood.Awake, pose.gaze, pose.gazeY, pose.blink,
            pose.sway - pose.gaze * 4.5f, pose.shine, pose.t,
            heart = pose.mood == Mood.Shy, wear = wear, lantern = lantern,
            detail = side.ease(32.dp.toPx(), 76.dp.toPx()))
    }
}

internal fun DrawScope.drawMascotArt(
    outfit: Outfit, mood: Mood, gaze: Float, gazeY: Float, blink: Float, sway: Float,
    wave: Float, t: Float, heart: Boolean = false, wear: Float = 1f, lantern: Float = 1f, detail: Float = 1f,
) {
    translate(-8f, -66f) {
        Art.shadows.forEachIndexed { i, stroke ->
            translate(0f, 10f + i * 4f) { drawPath(Art.tile, Art.shadowInks[i], style = stroke) }
        }
        drawPath(Art.tile, Art.blue)
        drawPath(Art.tile, Art.sky)
        drawPath(Art.bevel, Art.bounce, style = Art.innerEdge, alpha = .47f + .53f * detail)
        drawPath(Art.tile, Art.rim, style = Art.edge)
        if (detail > 0f) translate(0f, 6f) { drawPath(Art.line, Color(0x483d63c0), alpha = detail * .68f) }
        drawPath(Art.line, Color(0x44ffffff), style = Art.lineGlow)
        drawPath(Art.line, if (outfit == Outfit.Party) lerp(Color.White, Art.gold, wear.coerceIn(0f, 1f)) else Color.White)
        if (detail > 0f) {
            drawCircle(Color.White, 8f, Offset(211f, 502f), alpha = .85f * detail)
            drawArc(Color(0x9aeeffff), 158f, 101f, false, Offset(184f, 475f), Size(66f, 66f),
                alpha = detail * (.47f + .53f * wave), style = Art.fineStroke)
        }
        if (wave > .01f) {
            val x = 217f + 572f * t
            val y = 509f - (x - 217f) * .163f - max(0f, x - 675f) * .39f
            clipPath(Art.tile) {
                translate(x, 0f) {
                    drawRect(Art.highlight, Offset(-280f, 245f), Size(560f, 660f),
                        alpha = wave * .46f)
                }
            }
            val point = Offset(x, y)
            halo(point, 99f * wave, Color.White, .9f)
            sparkle(point, 52f * wave, Color.White)
        }
    }
    if (outfit != Outfit.Plain && wear > 0f) {
        scale(wear, wear, Offset(454f, 302f)) { drawOutfit(outfit, sway, lantern, detail, t) }
    }
    if (heart && wave > .01f) {
        translate(721f + 47 * wave, 285f - t * 242f) {
            rotate(16f - t * 27f, Offset.Zero) {
                scale(wave, wave, Offset.Zero) {
                    halo(Offset.Zero, 143f, Color(0xffff89a8), .7f)
                    drawPath(Art.heart, Color(0xffff7294))
                    drawCircle(Color.White, 10f, Offset(-35f, -32f))
                }
            }
        }
    }
    if (mood == Mood.Shy || mood == Mood.Smile) {
        // 腮红附着在卡片上，眼神左右移动时只轻微牵动。
        for (i in 0..1) {
            translate(391f + 392f * i + gaze * 11f, 681f - 47f * i + gazeY * 9f) {
                scale(1f, .63f, Offset.Zero) {
                    drawCircle(Art.cheeks, 75f, Offset.Zero, alpha = if (mood == Mood.Shy) 1f else .52f)
                    if (detail > 0f && mood == Mood.Shy) {
                        for (x in -1..1) drawLine(Color(0xb8ffdae4), Offset(x * 18f - 5f, 11f),
                            Offset(x * 18f + 4f, -15f), 7f, StrokeCap.Round, alpha = detail)
                    }
                }
            }
        }
    }
    translate(gaze * 46f, if (mood == Mood.Shy) 24f else gazeY * 31f) {
        eye(true, mood, blink, gaze, wave, detail)
        eye(false, mood, blink, gaze, wave, detail)
    }
}

private fun DrawScope.eye(left: Boolean, mood: Mood, blink: Float, gaze: Float, wave: Float, detail: Float) {
    val p = if (left) Offset(494f, 596f) else Offset(722f, 553f)
    val shape = if (left) Art.left else Art.right
    translate(p.x, p.y) {
        when {
            mood == Mood.Stars -> rotate((if (left) 1f else -1f) * 14f * wave, Offset.Zero) {
                drawPath(Art.star, Art.dark, style = Art.edge)
                drawPath(Art.star, Art.starlight)
                sparkle(Offset(-18f, -18f), 30f + 12f * wave, Color.White)
            }
            mood == Mood.Dizzy -> rotate((if (left) 1f else -1f) * 71f * wave, Offset.Zero) {
                drawPath(Art.curl, Art.dark, style = Art.stroke)
            }
            mood == Mood.Sleep -> drawPath(Art.sleep, Art.dark, style = Art.stroke)
            mood == Mood.Smile || mood == Mood.Shy || (mood == Mood.Wink && left) ||
                (mood == Mood.Proud && !left) -> drawPath(Art.smile, Art.dark, style = Art.stroke)
            else -> {
                val h = when (mood) {
                    Mood.Drowsy -> .42f
                    Mood.Serious -> .68f
                    Mood.Curious -> if (left) .82f else 1.05f
                    Mood.Surprise -> 1.19f
                    else -> 1f
                }
                scale(if (mood == Mood.Surprise) 1.12f else 1f, blink * h, Offset.Zero) {
                    translate(-p.x, -p.y) {
                        translate(8f, 8f) { drawPath(shape, Color(0x333557a6)) }
                        drawPath(shape, if (left) Art.leftIris else Art.rightIris)
                    }
                    // 小尺寸用原本的负形高光；放大才渐显下沿反光和次高光，眨眼时一起收拢。
                    if (detail > 0f) {
                        drawPath(Art.crescent, Color(0x969ecaff), alpha = detail)
                        val light = Offset(33f - 12f * gaze, -50f)
                        drawCircle(Color(0xb8d5f6ff), 10f + 2f * wave, light, alpha = detail)
                        drawCircle(Color.White, 4.8f, light + Offset(12f, 20f), alpha = detail * .7f)
                    }
                }
            }
        }
    }
}
