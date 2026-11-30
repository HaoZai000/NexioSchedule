/** HyperOS 4 实时背景的状态与平台入口。 */
package com.haooz.chedule.ui.activities.oobe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

internal class HyperOSBackdropState {
    /** AdmissionAnimator.mLightProgress（0 → 1，影响网格形变幅度）。 */
    var lightProgress by mutableFloatStateOf(0f)

    /** rippleMask：圆形揭示进度 / 不透明度。 */
    var rippleProgress by mutableFloatStateOf(0f)
    var rippleOpacity by mutableFloatStateOf(0f)

    /** rippleWave：白色光环扩散。 */
    var waveProgress by mutableFloatStateOf(0f)
    var waveOpacity by mutableFloatStateOf(0f)

    /** 光环中心 Y 比例：0.4425 → 0.5。 */
    var waveCenterY by mutableFloatStateOf(0.4425f)

    /** 字标（LogoOverlayView）：opacity / scale / Y（以 2608 高为参考的像素）/ 模糊半径。 */
    var logoOpacity by mutableFloatStateOf(0f)
    var logoScale by mutableFloatStateOf(0.848f)
    var logoYRef by mutableFloatStateOf(234f)
    var logoBlur by mutableFloatStateOf(0f)

    /** 进入语言页后光色收束到 #F7F7F7 的程度：0 正常流光，1 收束到位，返回时退回 0。 */
    var settingProgress by mutableFloatStateOf(0f)

    /** 玻璃按钮在根坐标系中的位置（像素），供按钮阴影/焦散使用。 */
    var buttonCenterX by mutableFloatStateOf(0f)
    var buttonCenterY by mutableFloatStateOf(0f)
    var buttonHalf by mutableFloatStateOf(0f)
    var buttonRadius by mutableFloatStateOf(0f)
    var buttonShadowAlpha by mutableFloatStateOf(1f)
}

/**
 * HyperOS 4 欢迎页实时背景入口；桌面 / iOS / 鸿蒙走 commonMain 的 SKSL 实现。
 * @param active 背景是否可见；false 时停逐帧重绘（画面已透明，视觉不变）。
 */
@Composable
internal expect fun HyperOSWelcomeBackdrop(
    state: HyperOSBackdropState,
    modifier: Modifier,
    active: Boolean = true,
)

/**
 * 平台原生玻璃按钮：反射调用 HyperOS 框架的 View.setMiGlass 等材质接口。
 * @return true 已使用平台玻璃（调用方无需 Compose 近似填充）；false 需回退。
 */
@Composable
internal expect fun HyperOSPlatformGlassButton(
    modifier: Modifier,
    alpha: Float,
    scale: Float,
    onClick: () -> Unit,
): Boolean

/** 语言卡片的 Compose 复刻参数；数值优先取 ROM 资源，失败用默认值。 */
internal data class HyperOSCardSpec(
    val cornerRadius: androidx.compose.ui.unit.Dp,
    val strokeWidth: androidx.compose.ui.unit.Dp,
    val height: androidx.compose.ui.unit.Dp,
    val paddingH: androidx.compose.ui.unit.Dp,
    val backgroundColor: androidx.compose.ui.graphics.Color,
    val textSize: androidx.compose.ui.unit.TextUnit,
    val textColor: androidx.compose.ui.graphics.Color,
)

/** 读取 ROM 卡片参数（仅 Android 返回；其他平台返回 null 用默认值）。 */
@Composable
internal expect fun rememberHyperOSCardSpec(): HyperOSCardSpec?
