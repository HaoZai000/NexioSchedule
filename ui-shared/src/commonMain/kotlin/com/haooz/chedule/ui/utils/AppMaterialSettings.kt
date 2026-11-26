package com.haooz.chedule.ui.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.i18n.MiscStr
import com.haooz.softglass.glass.BrightTone
import com.haooz.softglass.glass.GlassFill
import com.haooz.softglass.glass.GlassTone
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.glass.ThemeFill
import com.haooz.softglass.GlassMaterialLevel
import com.haooz.softglass.liquidClear
import com.haooz.softglass.surfaceAlpha
import com.haooz.softglass.tuning
import com.haooz.softglass.platform.isRenderEffectSupported

/**
 * 应用材质质量档（柔光 / 液态 / 清透磨砂 / 无材质），玻璃模糊、折射、边光都读它；默认柔光。
 *
 * 顶栏「渐进模糊样式」是独立开关 [trueProgressiveBlur]：默认样式（true）走 AGSL 逐像素渐变，
 * COUI 样式（false）走两遍可变半径高斯。液态档共用几何与边光，折射换位移场、调色走 liquidClear，
 * 模糊降一档（见 [GlassMaterialLevel.LIQUID]）。RenderEffect 不可用（Android API < 31）锁无材质档
 * （见 [normalize]），降级分支不在此出现。
 */
object AppMaterialSettings {

    const val KEY_APP_MATERIAL = "app_material"
    /** 顶栏「渐进模糊样式」的持久化键（默认样式 true / COUI 样式 false）；键名沿用旧名，兼容已存数据。 */
    const val KEY_TRUE_PROGRESSIVE_BLUR = "true_progressive_blur"
    private const val PREFS_NAME = "app_preferences"

    const val BEST = "best"
    const val LIQUID = "liquid"
    const val BALANCED = "balanced"
    const val NONE = "none"

    /** 液态档课卡白膜的额外降幅（pp）。 */
    private const val LIQUID_CARD_SURFACE_ALPHA_DROP = 0.04f

    private fun materialLevel(): GlassMaterialLevel = when (level) {
        BEST -> GlassMaterialLevel.SOFT
        LIQUID -> GlassMaterialLevel.LIQUID
        NONE -> GlassMaterialLevel.NONE
        else -> GlassMaterialLevel.FROSTED
    }

    // Pair.first 是持久化数据键（BEST/LIQUID/BALANCED/...），Pair.second 是展示名；按当前语言取值，不缓存
    val entries: List<Pair<String, String>>
        get() = listOf(
            BEST to MiscStr.materialBest(),
            LIQUID to MiscStr.materialLiquid(),
            BALANCED to MiscStr.materialBalanced(),
            NONE to MiscStr.materialNone(),
        )

    /** 当前档位；组合期可读，写入走 [apply]。 */
    var level: String by mutableStateOf(BEST)

    /**
     * 顶栏「渐进模糊样式」（默认样式为 true）：true = 默认样式（AGSL 逐像素渐变），
     * false = COUI 样式（COUI 两遍可变半径高斯）。
     *
     * 无材质档无效（设置页置灰）；Theme 下发 `progressiveBlurUseFake()` 时读取。
     */
    var trueProgressiveBlur: Boolean by mutableStateOf(true)
        private set

    /**
     * 平台锁定的档位（null = 用户可选）。锁定后 [normalize] 一律返回它，
     * 设置页也不展示切换入口。鸿蒙锁 [BEST]：那边玻璃能力固定，不暴露档位。
     */
    var lockedLevel: String? = null
        private set

    fun lockTo(level: String) {
        lockedLevel = level
        this.level = level
    }

    fun labelOf(level: String): String =
        entries.firstOrNull { it.first == level }?.second ?: MiscStr.materialBest()

    /** 按钮 / 低栏背景板折射：柔光玻璃与液态玻璃档保留，其余档关闭。 */
    fun chromeLensEnabled(): Boolean = level == BEST || level == LIQUID

    /** 是否柔光玻璃档（折射 + 低模糊那一档）。 */
    fun isBestTier(): Boolean = level == BEST

    /** 是否液态玻璃档：折射换位移场，调色走清透口径，模糊比柔光档低一档。 */
    fun isLiquidTier(): Boolean = level == LIQUID

    /**
     * 悬浮控件的玻璃样式：基准样式套基调与填充，再按档位定折射、调色与高光。
     *
     * 磨砂档无折射且关方向光；柔光/液态两者都留，液态把折射换位移场、调色换 [liquidClear]。
     * 材质仅此处定义，调用方只传基调与填充。
     */
    fun chromeGlassStyle(
        base: SoftGlassStyle,
        isDark: Boolean,
        fill: GlassFill = ThemeFill,
        tone: GlassTone = BrightTone,
    ): SoftGlassStyle {
        val resolved = base.copy(fill = fill, tone = tone).filled(isDark)
        // liquidClear 必须排在 filled 之后：基调会把调色字段写回柔光档的值
        val glass = if (isLiquidTier()) {
            resolved.copy(liquidRefraction = true).liquidClear()
        } else {
            resolved
        }
        return if (isBestTier() || isLiquidTier()) {
            glass
        } else {
            glass.copy(refractionScale = 0f, edgeHighlight = false)
        }
    }

    /** 是否无材质档：玻璃模糊 / 折射 / vibrancy 全关，渐进模糊降级为渐变遮罩。 */
    fun isNoneTier(): Boolean = level == NONE

    /** 玻璃材质总开关（无材质档 false）：玻璃件的 vibrancy / 硬编码模糊与折射一并关闭。 */
    fun glassEffectsEnabled(): Boolean = level != NONE

    /** 玻璃件采样模糊半径（dp），档位口径由 :softglass 提供。 */
    fun glassBlurDp(): Float = materialLevel().tuning().blurDp

    /** 弹出面板展开态采样模糊半径（dp）。 */
    fun glassPanelBlurDp(): Float = materialLevel().tuning().panelBlurDp

    /** 对话框 / 贴底弹窗玻璃的采样模糊半径（dp）。 */
    fun glassDialogBlurDp(): Float = materialLevel().tuning().dialogBlurDp

    /** 玻璃底色 alpha，无材质档改实色。 */
    fun glassSurfaceAlpha(milledAlpha: Float, isLight: Boolean): Float =
        materialLevel().surfaceAlpha(milledAlpha, isLight)

    /** 无材质档玻璃面实色化：半透明底色换成不透明（[baseAlpha] 其余档原样返回）。 */
    fun solidSurfaceAlpha(baseAlpha: Float): Float = if (level == NONE) 1f else baseAlpha

    /** 课卡表面白膜：液态档再降一档以透出折射位移（白膜会压平位移场）。 */
    fun cardSurfaceAlpha(base: Float): Float =
        if (isLiquidTier()) (base - LIQUID_CARD_SURFACE_ALPHA_DROP).coerceAtLeast(0f) else base

    /** 柔光玻璃档的底色 alpha 降幅，[glassSurfaceAlpha] 与 :miuix 下发都用它。 */
    fun glassSurfaceAlphaDrop(isLight: Boolean): Float {
        val tuning = materialLevel().tuning()
        return if (isLight) tuning.surfaceAlphaDropLight else tuning.surfaceAlphaDropDark
    }

    /** 顶栏是否走 COUI 样式（两遍可变半径高斯）；默认样式为 AGSL 真渐进。与材质档无关，无材质档另有遮罩优先。 */
    fun progressiveBlurUseFake(): Boolean = !trueProgressiveBlur

    fun apply(level: String) {
        this.level = normalize(level)
    }

    /**
     * 切换「渐进模糊样式」：全局状态立即更新，Theme 的 CompositionLocal 随重组下发。
     *
     * [defaultStyle] 为 true 是默认样式（AGSL 逐像素渐变），false 是 COUI 样式。
     */
    fun applyProgressiveBlurStyle(defaultStyle: Boolean) {
        trueProgressiveBlur = defaultStyle
    }

    /**
     * 启动时从偏好载入全局状态，走 [AppStorage] 按名字取。
     *
     * 已下线的档值由 [normalize] 回落到柔光玻璃。
     */
    fun load() {
        val store = AppStorage.store(PREFS_NAME)
        level = normalize(store.getString(KEY_APP_MATERIAL, BEST))
        trueProgressiveBlur = store.getBoolean(KEY_TRUE_PROGRESSIVE_BLUR, true)
    }

    /** 旧值 / 非法值（含已下线的 "performance"）落到柔光玻璃档；模糊能力不可用（Android API < 31）一律锁进无材质档。 */
    private fun normalize(level: String): String {
        lockedLevel?.let { return it }
        val resolved = when (level) {
            BEST, LIQUID, BALANCED, NONE -> level
            else -> BEST
        }
        return if (resolved != NONE && !isRenderEffectSupported()) NONE else resolved
    }
}
