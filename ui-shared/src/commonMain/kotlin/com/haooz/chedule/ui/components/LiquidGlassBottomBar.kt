package com.haooz.chedule.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.haooz.nexioui.dropdown.GlassDragPressScale
import com.haooz.nexioui.interaction.DampedDragAnimation
import com.haooz.nexioui.interaction.InteractiveHighlight
import com.haooz.nexioui.interaction.ProvideGlassPressLight
import com.haooz.softglass.GlassEnvironment
import com.haooz.chedule.ui.glass.ScheduleSoftGlassStyle
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.GlassEffectScope
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCombinedBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.backdrop.shadow.Shadow
import com.haooz.softglass.glass.BarFill
import com.haooz.softglass.glass.BrightLargeTone
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.applySoftGlassLive
import com.haooz.softglass.melt.glassTransform
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.G2CapsuleField
import com.haooz.softglass.shape.G2CapsuleGeometry
import com.haooz.softglass.shape.G2SdfCommon
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * 液态玻璃档底栏：可见栏与选中滑块共用同一录制层做玻璃采样。
 */
@Composable
fun LiquidGlassBottomBar(
    selectedTabIndex: () -> Int,
    onTabSelected: (Int) -> Unit,
    backdrop: GlassBackdrop,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    barHeight: Dp = 56.dp,
    sliderHeight: Dp = 48.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val isLightTheme = !isAppDarkTheme()
    val containerColor =
        if (isLightTheme) Color(0xFFFAFAFA).copy(alpha = 0.4f) else Color(0xFF121212).copy(alpha = 0.4f)
    val tabsBackdrop = rememberLayerBackdrop()
    val sliderBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)
    val shape: () -> androidx.compose.ui.graphics.Shape = remember { { ContinuousCapsule() } }

    // 底栏背景复用应用液态玻璃材质（与顶栏按钮、下拉面板同一套）
    val glassBlur = AppMaterialSettings.glassBlurDp()
    val glassEffectsOn = AppMaterialSettings.glassEffectsEnabled()
    val barGlassStyle = AppMaterialSettings.chromeGlassStyle(
        base = ScheduleSoftGlassStyle,
        isDark = !isLightTheme,
        fill = BarFill,
        tone = BrightLargeTone,
    )
    val barEffects: GlassEffectScope.() -> Unit =
        remember(glassBlur, glassEffectsOn, barGlassStyle) {
            {
                if (glassEffectsOn) {
                    blur(glassBlur.dp.toPx())
                    runtimeShaderEffect(
                        // 可见栏与录制副本尺寸差一圈，key 必须带尺寸，否则两边的 uniform 会互相覆盖
                        key = "${LIQUID_BAR_GLASS_KEY}_" +
                            "${size.width.toInt()}x${size.height.toInt()}_p${padding.toInt()}",
                        shaderString = SOFT_GLASS_LIVE_SHADER,
                        uniformShaderName = "content",
                    ) {
                        applySoftGlassLive(
                            style = barGlassStyle,
                            panelWidth = size.width,
                            panelHeight = size.height,
                            padding = padding,
                        )
                    }
                }
            }
        }
    // 无材质档才需要实色底；玻璃档由材质自己画
    val surface: DrawScope.() -> Unit = remember(containerColor) { { drawRect(containerColor) } }
    BoxWithConstraints(modifier, contentAlignment = Alignment.CenterStart) {
        val density = LocalDensity.current
        val densityScale = density.density
        val tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8f.dp.toPx()) / tabsCount
        }
        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / constraints.maxWidth).fastCoerceIn(-1f, 1f)
                with(density) {
                    4f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        val maxTabIndex = (tabsCount - 1).coerceAtLeast(0)
        // selectedTabIndex 不能作 remember key：调用方每次重组传新 lambda，会冲掉 currentIndex，
        // 并使 snapshotFlow 持有旧对象。
        val latestSelectedIndex by rememberUpdatedState(selectedTabIndex)
        var currentIndex by remember(tabsCount) {
            mutableIntStateOf(latestSelectedIndex().coerceIn(0, maxTabIndex))
        }
        val dampedDragAnimation = remember(animationScope, tabsCount) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = latestSelectedIndex().coerceIn(0, maxTabIndex).toFloat(),
                valueRange = 0f..maxTabIndex.toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 78f / 56f,
                onDragStarted = {},
                onDragStopped = {
                    val targetIndex = targetValue.fastRoundToInt().fastCoerceIn(0, maxTabIndex)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    updateValue(
                        (targetValue + dragAmount.x / tabWidth * if (isLtr) 1f else -1f)
                            .fastCoerceIn(0f, maxTabIndex.toFloat())
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                }
            )
        }
        LaunchedEffect(tabsCount) {
            snapshotFlow { latestSelectedIndex() }
                .collectLatest { index -> currentIndex = index.coerceIn(0, maxTabIndex) }
        }
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    dampedDragAnimation.animateToValue(index.toFloat())
                    onTabSelected(index)
                }
        }
        val interactiveHighlight = remember(animationScope) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        if (isLtr) {
                            (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                        } else {
                            size.width - (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                        },
                        size.height / 2f
                    )
                },
                isDark = { GlassEnvironment.isDark },
                useGlassLight = { AppMaterialSettings.glassEffectsEnabled() },
            )
        }

        // ② 录制副本的录制时机：静止时绝不重录。无 key 逐帧重录会让 contentVersion 自增，
        // 采样它的滑块玻璃每帧失效，整条底栏逐帧重绘。
        val recordKey = remember(currentIndex, isLightTheme, glassBlur, glassEffectsOn) {
            listOf(currentIndex, isLightTheme, glassBlur, glassEffectsOn)
        }
        val recordProbe = remember { FloatArray(4) }
        val mustRecord: () -> Boolean = {
            val p = recordProbe
            val value = dampedDragAnimation.value
            val press = dampedDragAnimation.pressProgress
            val highlight = interactiveHighlight.pressProgress
            val offset = panelOffset
            val changed = value != p[0] || press != p[1] || highlight != p[2] || offset != p[3]
            p[0] = value
            p[1] = press
            p[2] = highlight
            p[3] = offset
            changed
        }

        // ① 录制副本：与可见底栏同位置，`tabsBackdrop` 仅它使用。
        // 玻璃四边各减 [CAPTURE_GLASS_INSET_X] / [CAPTURE_GLASS_INSET_Y] 画小一圈
        // （减高减宽而非缩放，缩放会把两端胶囊拉成椭圆）；图标几何不动，只放大。
        // 副本须真实绘制，不能 alpha(0) 蒙掉：图层录制依赖这一帧确实画过。
        Box(
            Modifier
                .clearAndSetSemantics {}
                // 拖动位移留在录制层外面，否则内容会在录制缓冲里被自己截掉一条边
                .graphicsLayer { translationX = panelOffset }
                .layerBackdrop(tabsBackdrop, recordKey, mustRecord)
                .height(barHeight)
                .fillMaxWidth()
        ) {
            // 玻璃：只画进收进来一圈的那块，按压高光跟着画在裁剪内
            ProvideGlassPressLight(interactiveHighlight) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = CAPTURE_GLASS_INSET_X,
                            vertical = CAPTURE_GLASS_INSET_Y,
                        )
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = shape,
                            effects = barEffects,
                            onDrawSurface = if (glassEffectsOn) null else surface,
                        )
                        .then(interactiveHighlight.modifier)
                )
            }
            // 图标：列宽与位置跟可见底栏逐项一致，只差缩放
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(
                    LocalLiquidBottomTabScale provides {
                        lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
                    }
                ) {
                    content()
                }
            }
        }

        // ② 可见底栏：玻璃按压时微微放大，图标保持原尺寸（放大交给滑块里那份）
        ProvideGlassPressLight(interactiveHighlight) {
            Row(
                Modifier
                    .glassTransform { translationX = panelOffset }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = shape,
                        effects = barEffects,
                        // 与柔光档一致：底栏整体不画投影，只留选中滑块的阴影
                        shadow = null,
                        layerBlock = {
                            val progress = dampedDragAnimation.pressProgress
                            val scale = 1f + GlassDragPressScale * progress
                            scaleX = scale
                            scaleY = scale
                        },
                        onDrawSurface = if (glassEffectsOn) null else surface,
                        // 可见底栏只在材质开启时参与融球；上面的录制副本不参与
                        melt = glassEffectsOn,
                    )
                    .then(interactiveHighlight.modifier)
                    .height(barHeight)
                    .fillMaxWidth()
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }

        // 选中滑块：采样 combined(page, tabs)，按按压进度做透镜 + 色散
        val sliderEffects: GlassEffectScope.() -> Unit = remember(glassEffectsOn, densityScale) {
            {
                if (glassEffectsOn) {
                    val progress = dampedDragAnimation.pressProgress
                    liquidLens(
                        key = LIQUID_SLIDER_LENS_KEY,
                        heightPx = 10f * densityScale * progress,
                        amountPx = 14f * densityScale * progress,
                        dispersion = progress,
                    )
                }
            }
        }
        val sliderModifier = Modifier
            .padding(horizontal = 4.dp)
            .glassTransform {
                translationX = if (isLtr) {
                    dampedDragAnimation.value * tabWidth + panelOffset
                } else {
                    size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                }
            }
            .then(interactiveHighlight.gestureModifier)
            .then(dampedDragAnimation.modifier)
            .drawBackdrop(
                backdrop = sliderBackdrop,
                shape = shape,
                effects = sliderEffects,
                shadow = {
                    val progress = dampedDragAnimation.pressProgress
                    if (progress > 0.001f) Shadow(
                        radius = 24.dp,
                        offset = androidx.compose.ui.unit.DpOffset.Zero,
                        color = Color.Black.copy(alpha = 0.1f),
                        alpha = progress,
                    ) else null
                },
                // 选中滑块也是控件层（嵌在底栏里，嵌套不互融）
                melt = glassEffectsOn,
                layerBlock = {
                    scaleX = dampedDragAnimation.scaleX
                    scaleY = dampedDragAnimation.scaleY
                    val velocity = dampedDragAnimation.velocity / 10f
                    scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                    scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                },
                onDrawSurface = {
                    val progress = dampedDragAnimation.pressProgress
                    drawRect(
                        if (isLightTheme) Color.Black.copy(alpha = 0.06f)
                        else Color.White.copy(alpha = 0.1f),
                        alpha = 1f - progress,
                    )
                    drawRect(Color.Black.copy(alpha = 0.03f * progress))
                },
            )
            // 滑块描边：浅色模式用白色描边，只在长按 / 拖动（pressProgress > 0）时出现
            .sliderBorder(
                width = 1.2.dp,
                color = if (isLightTheme) Color.White else Color.Gray,
                progress = { dampedDragAnimation.pressProgress },
                shape = ContinuousCapsule(),
            )
            .height(sliderHeight)
            .fillMaxWidth(1f / tabsCount)
        Box(sliderModifier)
    }
}

/** 液态档底栏 tab：点击选中 + 按下时随滑块一起放大。 */
internal val LocalLiquidBottomTabScale = staticCompositionLocalOf { { 1f } }

@Composable
fun RowScope.LiquidGlassBottomTab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scale = LocalLiquidBottomTabScale.current
    Column(
        modifier
            .clip(ContinuousCapsule())
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .fillMaxHeight()
            .weight(1f)
            .graphicsLayer {
                val current = scale()
                scaleX = current
                scaleY = current
            },
        verticalArrangement = Arrangement.spacedBy(2f.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/**
 * 只能在绘制期读进度的描边：静态 alpha 的 `Modifier.border` 没法跟着按压渐显。
 */
private fun Modifier.sliderBorder(
    width: Dp,
    color: Color,
    progress: () -> Float,
    shape: Shape,
): Modifier = drawWithContent {
    drawContent()
    val alpha = 0.5f * progress()
    if (alpha <= 0.001f) return@drawWithContent
    val path = when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Generic -> outline.path
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    }
    drawPath(path, color = color, alpha = alpha, style = Stroke(width.toPx()))
}

private const val LIQUID_BAR_GLASS_KEY = "NexioLiquidBottomBarGlass"
private const val LIQUID_SLIDER_LENS_KEY = "NexioLiquidBottomBarSliderLens"

/**
 * 录制副本的玻璃四边内缩：按「减高减宽」画小一圈
 */
private val CAPTURE_GLASS_INSET_X = 2.5.dp
private val CAPTURE_GLASS_INSET_Y = 2.5.dp

/**
 * 端头几何只由尺寸决定，但求值要解肩部贝塞尔（三角函数 + 开方）。
 *
 * uniform 块是逐帧求值的，而底栏与滑块的尺寸在动画之外是稳定的；这里按尺寸记下最近几个结果，
 * 命中就复用同一份几何 —— 数值不变，只是不再每帧重算。条目数覆盖「底栏 + 滑块」的常见组合。
 */
private object LensCapCache {
    private const val MAX_ENTRIES = 4
    private val widths = FloatArray(MAX_ENTRIES)
    private val heights = FloatArray(MAX_ENTRIES)
    private val values = arrayOfNulls<G2CapsuleGeometry>(MAX_ENTRIES)
    private var count = 0
    private var cursor = 0
    private var hint = -1
    fun of(width: Float, height: Float): G2CapsuleGeometry {
        val last = hint
        if (last >= 0 && widths[last] == width && heights[last] == height) {
            return values[last]!!
        }
        for (i in 0 until count) {
            if (widths[i] == width && heights[i] == height) {
                hint = i
                return values[i]!!
            }
        }
        val geometry = G2CapsuleField.of(width, height)
        val slot = if (count < MAX_ENTRIES) count++ else (cursor++ % MAX_ENTRIES)
        widths[slot] = width
        heights[slot] = height
        values[slot] = geometry
        hint = slot
        return geometry
    }
}

/**
 * 底栏与滑块共用的 lens（移植自 AndroidLiquidGlass 的 `RoundedRectRefractionShaderString`）。
 *
 * 只做折射位移与色散，不调色；静止时 `height` 为 0，等价于原样输出。
 */
private fun GlassEffectScope.liquidLens(
    key: String,
    heightPx: Float,
    amountPx: Float,
    dispersion: Float,
) {
    runtimeShaderEffect(
        key = key,
        shaderString = LIQUID_LENS_SHADER,
        uniformShaderName = "content",
    ) {
        // 端头几何与裁剪用的 ContinuousCapsule 同源：肩部是贝塞尔而不是半圆
        val cap = LensCapCache.of(size.width, size.height)
        setFloatUniform("size", size.width, size.height)
        setFloatUniform("uCapEdge", cap.edgeUniform)
        setFloatUniform("uCapR", cap.radiusUniform)
        setFloatUniform("uCapBez", cap.bezierUniform)
        setFloatUniform("uCapA", cap.arcStartUniform)
        setFloatUniform("refractionHeight", heightPx)
        setFloatUniform("refractionAmount", -amountPx)
        setFloatUniform("depthEffect", 1f)
        setFloatUniform("dispersion", dispersion)
    }
}

internal val LIQUID_LENS_SHADER = """
uniform shader content;
uniform float2 size;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;
uniform float dispersion;
uniform float uCapEdge;
uniform float4 uCapBez;
uniform float2 uCapA;
uniform float uCapR;
""" + G2SdfCommon.HELPERS_GLSL + G2CapsuleField.SDF_GLSL + """
// 端心为原点、y 按中轴折叠后的坐标（滑块是水平胶囊）
float lensSd(float2 p, float2 halfSize, out float2 nrm) {
    float2 q = float2(halfSize.x - uCapR - abs(p.x), abs(p.y));
    float2 ln;
    float sd = capsuleEndSd(q, ln);
    // x 折反过、y 没有：折回屏幕系时只翻 x。写反了折射会朝外采样，端头整片凸出去。
    nrm = float2(p.x < 0.0 ? ln.x : -ln.x, p.y < 0.0 ? -ln.y : ln.y);
    return sd;
}

float circleMap(float x) {
    return 1.0 - sqrt(max(1.0 - x * x, 0.0));
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centered = coord - halfSize;
    float h = max(refractionHeight, 1e-3);

    float2 nrm;
    float sd = lensSd(centered, halfSize, nrm);
    if (-sd >= h) {
        return content.eval(coord);
    }

    float ramp = circleMap(clamp(1.0 + sd / h, 0.0, 1.0));
    float d = ramp * refractionAmount;
    float2 dir = nrm + depthEffect * centered / max(length(centered), 1e-4);
    dir = dir / max(length(dir), 1e-4);
    float2 uv = coord + d * dir;

    if (dispersion <= 0.0) {
        return content.eval(uv);
    }

    float2 spread = d * dir * (dispersion * centered.x * centered.y /
        max(halfSize.x * halfSize.y, 1e-3));
    half4 color = half4(0.0);
    half4 s0 = content.eval(uv + spread);
    color.r += s0.r / 3.5; color.a += s0.a / 7.0;
    half4 s1 = content.eval(uv + spread * (2.0 / 3.0));
    color.r += s1.r / 3.5; color.g += s1.g / 7.0; color.a += s1.a / 7.0;
    half4 s2 = content.eval(uv + spread * (1.0 / 3.0));
    color.r += s2.r / 3.5; color.g += s2.g / 3.5; color.a += s2.a / 7.0;
    half4 s3 = content.eval(uv);
    color.g += s3.g / 3.5; color.a += s3.a / 7.0;
    half4 s4 = content.eval(uv - spread * (1.0 / 3.0));
    color.g += s4.g / 3.5; color.b += s4.b / 3.0; color.a += s4.a / 7.0;
    half4 s5 = content.eval(uv - spread * (2.0 / 3.0));
    color.b += s5.b / 3.0; color.a += s5.a / 7.0;
    half4 s6 = content.eval(uv - spread);
    color.r += s6.r / 7.0; color.b += s6.b / 3.0; color.a += s6.a / 7.0;
    return color;
}
"""
