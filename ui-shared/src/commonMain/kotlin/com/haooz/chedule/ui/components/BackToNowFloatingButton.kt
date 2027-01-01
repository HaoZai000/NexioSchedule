package com.haooz.chedule.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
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
import com.haooz.chedule.ui.theme.actionTextColor
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.drawMeltSurface
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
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
 *
 * [budProgress] 用惰性读取：动画期间只在绘制/图层阶段读进度，避免每帧整块重组和重建 RenderEffect 链。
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
    /** 下方有同层底栏时，等实色按钮露出底栏上沿再显现。 */
    emergeFromBottomBar: Boolean = false,
    /** 水滴登场进度 0..1（惰性读取，不进组合） */
    budProgress: () -> Float = { 1f },
) {
    val animationScope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    val isLightTheme = !isAppDarkTheme()
    val accentColor = NexioTheme.colorScheme.primary
    val accentUnshade = if (isLightTheme) 0.65f else 0.55f
    val solidFill = AppMaterialSettings.needsSolidActionFill()
    val solidBud = emergeFromBottomBar && AppMaterialSettings.isNoneTier()
    val glassEffectsOn = !solidFill && AppMaterialSettings.glassEffectsEnabled()
    val meltBinding = rememberGlassMeltBinding()
    val interactiveHighlight = remember(animationScope) {
        InteractiveHighlight(
            animationScope = animationScope,
            isDark = { GlassEnvironment.isDark },
            useGlassLight = { !solidFill && AppMaterialSettings.glassEffectsEnabled() },
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    val buttonShape: Shape = ContinuousCapsule()
    val buttonShapeBlock: () -> Shape = remember { { buttonShape } }
    val glassBlur = AppMaterialSettings.glassBlurDp()
    // 蓝色按钮：主题色直接作玻璃填充色（不再随登场进度从白渐蓝），styles 稳定不随动画重建。
    val buttonGlassStyle = AppMaterialSettings.chromeGlassStyle(
        base = ScheduleSoftGlassStyle,
        isDark = !isLightTheme,
        fill = CustomizeFill(accentColor),
        tone = BrightTone,
    ).copy(unshade = accentUnshade)
    // 稳定 effects lambda：不读登场进度，动画期间不重建 RenderEffect 链、不刷新 uniform。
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
        remember(interactiveHighlight) {
            {
                drawRect(Color.Black.copy(alpha = 0.03f * interactiveHighlight.pressProgress))
            }
        }
    Box(
        modifier = modifier
            .wrapContentSize()
            .glassTransform(meltBinding) {
                clip = false
                val progress = budProgress().coerceIn(0f, 1.1f)
                val budScale = BACK_TO_NOW_BUD_SEED_SCALE +
                    (1f - BACK_TO_NOW_BUD_SEED_SCALE) * progress
                val pivot = 1.5f
                transformOrigin = TransformOrigin(0.5f, pivot)
                scaleX = budScale
                scaleY = budScale
                val offset = interactiveHighlight.offset
                val contentMin = (size.minDimension - shadowPadding.toPx() * 2).coerceAtLeast(1f)
                translationX = contentMin * tanh(GlassDragTranslationDamping * offset.x / contentMin)
                translationY = contentMin * tanh(GlassDragTranslationDamping * offset.y / contentMin) +
                    BACK_TO_NOW_BUD_DIP_DP.dp.toPx() * (1f - progress)
                if (!adaptiveToSidebarExpand) {
                    alpha = if (solidBud) {
                        // 外层底部正对底栏上沿。由实际锚点、缩放和下沉距离算露出的高度，
                        // 避免尚被底栏包住的蓝色种子盖住图标。反向收回走同一条曲线。
                        val exposed = (size.height * pivot - shadowPadding.toPx()) * budScale -
                            size.height * (pivot - 1f) - translationY
                        // 此段文字还未出现，单次填充无需离屏合成，肩部可伸出缩小后的布局边界。
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                        val t = (exposed / 8.dp.toPx()).coerceIn(0f, 1f)
                        t * t * (3f - 2f * t)
                    } else (progress / 0.12f).coerceIn(0f, 1f)
                }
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
                .drawMeltSurface(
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
                    solidColor = if (glassEffectsOn) Color.Unspecified else accentColor.copy(alpha = 1f),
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
            Text(
                text = label,
                style = NexioTheme.textStyles.title3.copy(fontWeight = FontWeight.SemiBold),
                color = if (solidFill) actionTextColor(accentColor) else Color.White,
                modifier = Modifier
                    .graphicsLayer {
                        val progress = budProgress().coerceIn(0f, 1f)
                        val reveal = ((progress - 0.5f) / 0.4f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
                        alpha = reveal
                    },
            )
            }
        }
    }
}

/** 默认阴影外溢预留，见 ShortcutMenu */
private val ShadowPadding = 12.dp

private const val BACK_TO_NOW_BUD_SEED_SCALE = 0.32f
private const val BACK_TO_NOW_BUD_DIP_DP = 14f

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
