// Copyright (C) 2026 Haooz · AGPL-3.0-only

package com.haooz.chedule.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.unit.Density
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.GlassEffectScope
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.SoftGlassBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.glass.applySoftGlassLive
import com.haooz.softglass.glass.glassBlurRadiusForSigma
import com.haooz.softglass.glass.prepareSoftGlassBackdrop
import com.haooz.softglass.glass.softGlass
import com.haooz.softglass.glass.wallpaperTexMap
import com.haooz.softglass.platform.isSoftGlassShaderAvailable

/** 玻璃控件的拖动手感常量，按钮 / 菜单 / 底栏共用。 */
internal const val GlassDragStretchRatio = 0.012f
internal const val GlassDragTranslationDamping = 0.032f

/**
 * 柔光玻璃的绘制能力，供 commonMain 卡片调用。
 *
 * 平台负责背景绘制，commonMain 无法引用 GlassRuntimeShader，这里只暴露 Modifier；shader 由 SoftGlassProgramCache 按尺寸 / 圆角共享。
 */
@Stable
interface SoftGlassSurface {
    /**
     * @param origin 面板左上角的**窗口坐标**，绘制期求值。
     * @param radiusPx 圆角（px）；null = 用样式里的 `cornerRadius`。
     * @param redraw 绘制期读一次的「位置信号」，让滚动 / 翻页时按帧失效。
     */
    fun modifier(
        density: Density,
        origin: () -> Offset,
        radiusPx: Float?,
        redraw: () -> Unit = {},
    ): Modifier
}

/**
 * 页面级柔光玻璃能力，按页共享，页面样式互不影响。
 *
 * 只准备壁纸纹理与坐标映射，外观变化仅重灌 uniform；无壁纸或无 shader 时为 null，面板退回纯色。
 */
val LocalSoftGlassSurface = staticCompositionLocalOf<SoftGlassSurface?> { null }

/**
 * 课表滚动 / 翻页的位置信号。
 *
 * 卡片玻璃在自身 draw 中绘制，滚动与 Pager 用 placeWithLayer 平移不重绘；在 onDrawBehind 读取这些 State 可使绘制订阅滚动位置，逐帧更新 uOrigin。
 */
val LocalGlassRedrawSignal = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * 实时录制版柔光：采样控件脚下的真实内容；与 [SoftGlassSurface] 仅采样源不同，两路共用 [SoftGlassStyle]。
 *
 * @param shape 可见轮廓；实时路径据此裁出玻璃形状。
 * @param radiusPx 圆角（px），仅用于倒角带的光学距离。
 * @param redraw 绘制期读一次的位置信号，使平移中的浮层逐帧重采。
 * @param blurSigmaPx 模糊量口径（屏幕 px）。
 */
@Composable
fun Modifier.softGlassBackdrop(
    backdrop: GlassBackdrop,
    shape: Shape,
    style: SoftGlassStyle,
    radiusPx: Float,
    redraw: () -> Unit = {},
    blurSigmaPx: Float? = null,
): Modifier {
    val styleState = rememberUpdatedState(style)
    val redrawState = rememberUpdatedState(redraw)
    val blurSigmaState = rememberUpdatedState(blurSigmaPx)
    // lambda 引用必须稳定：drawBackdrop 按引用比较 shape，每次重组新建会让节点重录采样层
    val shapeProvider: () -> Shape = remember(shape) { { shape } }
    val effects: GlassEffectScope.() -> Unit = remember(radiusPx) {
        {
            redrawState.value()
            val s = styleState.value
            // Mirror 让边缘不退化成一圈硬边。σ 口径（浮层对齐卡片）要先换回 BlurEffect 半径
            val sigma = blurSigmaState.value
            blur(
                if (sigma != null) glassBlurRadiusForSigma(sigma) else s.smallBlurRadius,
                TileMode.Mirror,
            )
            runtimeShaderEffect(
                // key 只认字符串：尺寸 / 外扩不同必须分开，否则同帧多张卡的 uniform 会互相覆盖
                key = "NexioSoftGlassLiveCourseCard_" +
                    "${size.width.toInt()}x${size.height.toInt()}" +
                    "_p${padding.toInt()}",
                shaderString = SOFT_GLASS_LIVE_SHADER,
                uniformShaderName = "content",
            ) {
                applySoftGlassLive(
                    style = s,
                    panelWidth = size.width,
                    panelHeight = size.height,
                    padding = padding,
                    radiusPx = radiusPx,
                )
            }
        }
    }
    return drawBackdrop(
        backdrop = backdrop,
        shadow = null,
        shape = shapeProvider,
        effects = effects,
        // 网格卡片那条静态路径没有投影，浮层要当同一块材质就不能自带一层默认阴影
        onDrawSurface = null,
    )
}


/** 壁纸采样层录制延迟：亮度滑杆拖动中只重录到停手，避免整屏录制与卡片绘制抢帧。 */
internal const val WALLPAPER_BRIGHTNESS_SETTLE_MS = 120L

/** 壁纸亮度 → 采样增益：与壁纸层 ColorFilter 同口径（-50..50 → 0..2）。 */
private fun brightnessGain(brightness: Float): Float =
    (1f + brightness / 50f).coerceIn(0f, 2f)

/**
 * 准备玻璃的采样源。
 *
 * 仅 [wallpaperBitmap] 进 remember key；亮度不进烘焙，而是作为采样增益灌进 shader，
 * 拖动亮度滑杆时每帧只改一个 uniform，金字塔与程序全程不重建。
 * @param wallpaperBrightness 已生效的壁纸亮度（-50..50），与壁纸层 ColorFilter 同口径。
 * @param originTransform 绘制期求值的窗口坐标到壁纸层逻辑坐标修正。
 */
@Composable
fun rememberSoftGlassSurface(
    wallpaperBitmap: ImageBitmap?,
    wallpaperScale: Float,
    wallpaperOffset: Offset,
    screenWidthPx: Float,
    screenHeightPx: Float,
    wallpaperBrightness: Float = 0f,
    style: SoftGlassStyle = SoftGlassStyle(),
    originTransform: (Offset) -> Offset = { it },
): SoftGlassSurface? {
    val sourceBitmap = wallpaperBitmap
    if (sourceBitmap == null || !isSoftGlassShaderAvailable()) return null

    val backdrop = remember(sourceBitmap) {
        prepareSoftGlassBackdrop(sourceBitmap)
    } ?: return null

    val gain = brightnessGain(wallpaperBrightness)
    val styleState = remember { mutableStateOf(style) }
    // 绘制期读取：改亮度只失效绘制，不重组外壳、不重建每张卡的 modifier
    SideEffect { styleState.value = if (gain == 1f) style else style.copy(backdropGain = gain) }

    val texMap = remember(backdrop, wallpaperScale, wallpaperOffset, screenWidthPx, screenHeightPx) {
        wallpaperTexMap(
            textureWidth = backdrop.levels[0].width,
            textureHeight = backdrop.levels[0].height,
            wallpaperScale = wallpaperScale,
            wallpaperOffset = wallpaperOffset,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
        )
    }
    // 映射做成 State：拖壁纸时只让绘制失效，不重建 surface，也不重建每张卡的 modifier。
    val texMapState = remember { mutableStateOf(texMap) }
    SideEffect { texMapState.value = texMap }

    return remember(backdrop, originTransform) {
        DefaultSoftGlassSurface(backdrop, styleState, texMapState, originTransform)
    }
}

private class DefaultSoftGlassSurface(
    private val backdrop: SoftGlassBackdrop,
    private val styleState: State<SoftGlassStyle>,
    private val texMapState: State<FloatArray>,
    private val originTransform: (Offset) -> Offset,
) : SoftGlassSurface {
    override fun modifier(
        density: Density,
        origin: () -> Offset,
        radiusPx: Float?,
        redraw: () -> Unit,
    ): Modifier = Modifier.softGlass(
        backdrop = backdrop,
        styleProvider = { styleState.value },
        density = density,
        // positionInWindow() 含祖先 graphicsLayer 变换，先还原到壁纸层的逻辑坐标系
        origin = { originTransform(origin()) },
        texMapProvider = { texMapState.value },
        radiusPx = radiusPx,
        redraw = redraw,
    )
}
