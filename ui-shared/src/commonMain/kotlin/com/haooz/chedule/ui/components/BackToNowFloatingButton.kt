package com.haooz.chedule.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.BlurredEdgeTreatment
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.nexioui.interaction.InteractiveHighlight
import com.haooz.nexioui.interaction.ProvideGlassPressLight
import com.haooz.softglass.GlassEnvironment
import com.haooz.softglass.glass.BrightTone
import com.haooz.softglass.glass.CustomizeFill
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.chedule.ui.glass.ScheduleSoftGlassStyle
import com.haooz.softglass.glass.applySoftGlass
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.backdrop.shadow.glassShadow
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.melt.glassTransform
import com.haooz.softglass.melt.rememberGlassMeltBinding
import kotlin.math.roundToInt
import kotlin.math.tanh
import com.haooz.nexioui.dropdown.GlassDragTranslationDamping
import com.haooz.nexioui.dropdown.computeDragTransform
import com.haooz.nexioui.theme.NexioTheme

/** 「回到今天/本周」悬浮按钮的柔光 shader 缓存键：尺寸与其他玻璃件不同，不能共用 uniform。 */
private const val LIVE_BACK_TO_NOW_GLASS_KEY = "NexioSoftGlassLiveBackToNow"

/**
 * 底部导航栏上方的液态玻璃悬浮「返回今天/本周」按钮。
 * 结构对齐 ShortcutMenu：外层留 ShadowPadding 供阴影外溢，graphicsLayer clip=false，
 * 避免进/退动画时阴影被布局边界裁掉。
 */
@Composable
fun BackToNowFloatingButton(
    onClick: () -> Unit,
    backdrop: GlassBackdrop,
    label: String,
    modifier: Modifier = Modifier,
    /** 玻璃内文字左右内边距；侧栏折叠轨用紧凑值，避免被面板裁切 */
    horizontalTextPadding: Dp = 28.dp,
    /** 阴影外溢预留 */
    shadowPadding: Dp = 12.dp,
    /** 侧栏：内边距随折叠↔展开插值（折叠紧凑、展开饱满） */
    adaptiveToSidebarExpand: Boolean = false,
    /** 水滴登场进度 0..1 */
    budProgress: Float = 1f,
) {
    val animationScope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    val isLightTheme = !isAppDarkTheme()
    val progress = budProgress.coerceIn(0f, 1f)
    val barBaseColor = if (isLightTheme) Color.White else Color(0xFF222222)
    val barUnshade = if (isLightTheme) 0.55f else 0.45f
    val accentColor = NexioTheme.colorScheme.primary
    val accentUnshade = if (isLightTheme) 0.65f else 0.55f
    val fillColor = lerpColor(barBaseColor, accentColor, progress)
    val fillUnshade = barUnshade + (accentUnshade - barUnshade) * progress
    val resolvedContainerColor = fillColor.copy(
        alpha = com.haooz.chedule.ui.utils.AppMaterialSettings.solidSurfaceAlpha(
            if (isLightTheme) 0.72f else 0.62f
        )
    )
    val glassEffectsOn = com.haooz.chedule.ui.utils.AppMaterialSettings.glassEffectsEnabled()
    val meltBinding = rememberGlassMeltBinding(enabled = glassEffectsOn)
    val interactiveHighlight = remember(animationScope) {
        InteractiveHighlight(
            animationScope = animationScope,
            isDark = { GlassEnvironment.isDark },
            useGlassLight = { com.haooz.chedule.ui.utils.AppMaterialSettings.glassEffectsEnabled() },
        )
    }
    val shadowColor = NexioTheme.colorScheme.primary
    val shadowAlpha = 0.4f
    val interactionSource = remember { MutableInteractionSource() }
    val buttonShape: Shape = ContinuousCapsule()
    val buttonShapeBlock: () -> Shape = remember { { buttonShape } }
    val buttonShadowShapeBlock: () -> Shape = remember { { RoundedCornerShape(percent = 50) } }
    val glassBlur = com.haooz.chedule.ui.utils.AppMaterialSettings.glassBlurDp()
    // 白字按钮：主题色混进玻璃本色保证对比度；unshade 随水滴进度与底栏对齐到主题色。
    val buttonGlassStyle = com.haooz.chedule.ui.utils.AppMaterialSettings.chromeGlassStyle(
        base = ScheduleSoftGlassStyle,
        isDark = !isLightTheme,
        fill = CustomizeFill(fillColor),
        tone = BrightTone,
    ).copy(unshade = fillUnshade)
    // drawBackdrop 按引用比较 shape / effects / onDrawSurface，lambda 每帧新建会重录采样层。
    val buttonEffects: com.haooz.softglass.backdrop.GlassEffectScope.() -> Unit =
        remember(glassBlur, glassEffectsOn, buttonGlassStyle) {
            {
                if (glassEffectsOn) {
                    blur(glassBlur.dp.toPx())
                    runtimeShaderEffect(
                        key = LIVE_BACK_TO_NOW_GLASS_KEY,
                        shaderString = SOFT_GLASS_LIVE_SHADER,
                        uniformShaderName = "content",
                    ) {
                        applySoftGlass(
                            style = buttonGlassStyle,
                            width = size.width,
                            height = size.height,
                        )
                    }
                }
            }
        }
    val buttonOnDrawSurface: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit =
        remember(resolvedContainerColor, interactiveHighlight) {
            {
                drawRect(resolvedContainerColor)
                drawRect(Color.Black.copy(alpha = 0.03f * interactiveHighlight.pressProgress))
            }
        }
    Box(
        modifier = modifier
            .wrapContentSize()
            // 位移放外层：阴影(drawBehind)与玻璃一起跟手，拖动时阴影不脱落
            .glassTransform {
                clip = false
                val offset = interactiveHighlight.offset
                val contentMin = (size.minDimension - shadowPadding.toPx() * 2).coerceAtLeast(1f)
                translationX = contentMin * tanh(GlassDragTranslationDamping * offset.x / contentMin)
                translationY = contentMin * tanh(GlassDragTranslationDamping * offset.y / contentMin)
            },
        contentAlignment = Alignment.Center
    ) {
        ProvideGlassPressLight(interactiveHighlight) {
            Row(
                modifier = Modifier
                .then(
                    if (adaptiveToSidebarExpand) {
                        Modifier.adaptiveHorizontalPadding(collapsed = 6.dp, expanded = ShadowPadding)
                    } else {
                        Modifier.padding(shadowPadding)
                    }
                )
                // 不用 clip：layerBlock 的拖动/拉伸会超出原 layout bounds
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        onClick()
                    }
                )
                .glassShadow(
                    binding = meltBinding,
                    glassShape = buttonShapeBlock,
                    shadowShape = buttonShadowShapeBlock,
                    radius = 10.dp,
                    color = shadowColor.copy(alpha = shadowAlpha),
                    offset = androidx.compose.ui.unit.DpOffset.Zero,
                    padding = 24.dp,
                )
                .drawBackdrop(
                    backdrop = backdrop,
                    shadow = null,
                    shape = buttonShapeBlock,
                    effects = buttonEffects,
                    layerBlock = {
                        // 与 TextButton 同一套玻璃档手感
                        val drag = computeDragTransform(
                            width = size.width,
                            height = size.height,
                            fraction = 1f,
                            pressProgress = interactiveHighlight.pressProgress,
                            offset = interactiveHighlight.offset,
                            shapeAspectRatio = 1f,
                        )
                        scaleX = drag.scaleX
                        scaleY = drag.scaleY
                    },
                        onDrawSurface = if (glassEffectsOn) null else buttonOnDrawSurface,
                        melt = glassEffectsOn,
                        meltBinding = meltBinding,
                    )
                .then(interactiveHighlight.modifier)
                .then(interactiveHighlight.gestureModifier)
                .then(
                    if (adaptiveToSidebarExpand) {
                        Modifier.adaptiveHorizontalPadding(collapsed = 12.dp, expanded = 30.dp)
                    } else {
                        Modifier.padding(horizontal = horizontalTextPadding)
                    }
                )
                .padding(vertical = 8.dp)
                    .zIndex(0f),
                verticalAlignment = Alignment.CenterVertically
            ) {
            // 「今」字与搜索框水滴上的图标同一时序：0.5→0.9 淡入，同时从 8dp 模糊收清
            val labelReveal = (
                ((progress - 0.5f) / 0.4f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
            )
            val labelBlur = 8.dp * (1f - progress)
            Text(
                text = label,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                modifier = Modifier
                    .graphicsLayer { alpha = labelReveal }
                    .then(
                        if (labelBlur > 0.05.dp) {
                            Modifier.blur(labelBlur, BlurredEdgeTreatment.Unbounded)
                        } else {
                            Modifier
                        }
                    ),
            )
            }
        }
    }
}

/** 默认阴影外溢预留，见 ShortcutMenu */
private val ShadowPadding = 12.dp

/**
 * 左右对称水平 padding，宽度随侧栏展开进度在 [collapsed]↔[expanded] 间插值。
 * 只在 layout 读进度，不进组合。
 */
private fun Modifier.adaptiveHorizontalPadding(
    collapsed: Dp,
    expanded: Dp,
): Modifier = this then AdaptiveHorizontalPaddingElement(collapsed, expanded)

private class AdaptiveHorizontalPaddingElement(
    private val collapsed: Dp,
    private val expanded: Dp,
) : androidx.compose.ui.layout.LayoutModifier {

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val padPx = lerp(
            collapsed.toPx(),
            expanded.toPx(),
            TabletNavSideState.expandProgress.floatValue,
        )
        val padInt = padPx.roundToInt().coerceAtLeast(0)
        val placeable = measurable.measure(
            constraints.copy(
                minWidth = 0,
                maxWidth = (constraints.maxWidth - padInt * 2).coerceAtLeast(0),
            )
        )
        val width = (placeable.width + padInt * 2)
            .coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = placeable.height.coerceIn(constraints.minHeight, constraints.maxHeight)
        return layout(width, height) {
            placeable.place(padInt, 0)
        }
    }
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AdaptiveHorizontalPaddingElement) return false
        return collapsed == other.collapsed && expanded == other.expanded
    }
    override fun hashCode(): Int {
        var result = collapsed.hashCode()
        result = 31 * result + expanded.hashCode()
        return result
    }
}
