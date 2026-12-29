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
import com.haooz.softglass.surfaceAlpha
import com.haooz.softglass.tuning
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.platform.isSoftGlassShaderAvailable
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.nexioui.material.NexioMaterialLevel

/**
 * 应用材质质量档（柔光 / 液态 / 清透磨砂 / 无材质），玻璃模糊、折射、边光都读它；默认柔光。
 *
 * 顶栏「渐进模糊样式」是独立开关 [trueProgressiveBlur]：默认样式（true）走 AGSL 逐像素渐变，
 * COUI 样式（false）走两遍可变半径高斯。液态档共用几何与边光，折射换位移场、调色走 liquidClear，
 * 模糊降一档（见 [GlassMaterialLevel.LIQUID]）。
 *
 * 玻璃由「模糊」与「着色」两段能力组成：RenderEffect 负责模糊（API ≥ 31），softglass 运行时
 * AGSL shader 负责着色 / 折射（API ≥ 33）。门槛按档判定，不做一刀切：
 *
 * - 柔光 / 液态：折射、边光、玻璃体都靠 AGSL → 两段能力缺一不可（[isGlassCapable]）；
 * - 清透磨砂：折射与边光已关（见 `GlassMaterialLevel.FROSTED`），只剩「模糊 + 磨砂膜」，
 *   缺着色时 blur 照常合成、底色由组件自己的表面色块顶住 → 只要模糊（[isFrostedCapable]）；
 * - 课程卡：壁纸采样面恒由 AGSL 绘制，缺着色直接没有玻璃 → 单独判 [isCardGlassAvailable]。
 *
 * [normalize] 按档降级：柔光 / 液态缺着色落到清透磨砂，连模糊都没有才落到无材质。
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

    /** 当前档位对应的 softglass 材质档，供主题一次下发。 */
    fun glassLevel(): GlassMaterialLevel = materialLevel()

    /**
     * 柔光 / 液态两档的玻璃渲染能力：模糊（RenderEffect，Android API ≥ 31）与
     * 着色 / 折射（softglass 运行时 AGSL shader，Android API ≥ 33）缺一不可。
     *
     * 这两档的折射、边光、玻璃体都由着色器画；缺着色会只剩一块没有折射的膜，
     * 与档位名不符，所以按不完整处理。清透磨砂的门槛见 [isFrostedCapable]。
     */
    fun isGlassCapable(): Boolean = isFrostedCapable() && isSoftGlassShaderAvailable()

    /**
     * 清透磨砂档的能力门槛：只要 RenderEffect 模糊（Android API ≥ 31）。
     *
     * 磨砂档已关闭折射与边光，着色器缺席时浮层的 blur 照常合成、底色由组件自己的表面色块顶住，
     * 观感就是「模糊 + 磨砂膜」；唯一退让是课程卡没有壁纸采样面（见 [isCardGlassAvailable]）。
     */
    fun isFrostedCapable(): Boolean = isRenderEffectSupported()

    /**
     * 课程卡能否挂玻璃：卡片的壁纸采样面由 AGSL 绘制，需要 API ≥ 33；无材质档自然不可用。
     *
     * 缺着色时卡片退回纯色（[com.haooz.chedule.ui.components.rememberSoftGlassSurface] 返回 null），
     * 外观页的卡片模糊 / 折射滑杆据此置灰。
     */
    fun isCardGlassAvailable(): Boolean = level != NONE && isSoftGlassShaderAvailable()

    /** 某一档在当前机器上是否可用（无材质恒可用），供设置页按档展示。 */
    fun isLevelCapable(level: String): Boolean = when (level) {
        NONE -> true
        BALANCED -> isFrostedCapable()
        BEST, LIQUID -> isGlassCapable()
        else -> false
    }

    /** 档位是否可切换：平台未锁定且本机至少支持清透磨砂。 */
    fun isMaterialSelectable(): Boolean = lockedLevel == null && isFrostedCapable()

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
        private set

    /**
     * 把已归一化的档位同步给 nexioui 的门面（按钮 / 底栏 / 弹窗等库内控件读它）。
     * 存盘 / 载入 / 平台锁定都从这里走，保证库内控件在首帧前拿到同一档位。
     */
    private fun syncGlassConsumers() {
        NexioMaterial.level = when (materialLevel()) {
            GlassMaterialLevel.SOFT -> NexioMaterialLevel.Soft
            GlassMaterialLevel.LIQUID -> NexioMaterialLevel.Liquid
            GlassMaterialLevel.FROSTED -> NexioMaterialLevel.Frosted
            GlassMaterialLevel.NONE -> NexioMaterialLevel.None
        }
    }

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
        syncGlassConsumers()
    }

    fun labelOf(level: String): String =
        entries.firstOrNull { it.first == level }?.second ?: MiscStr.materialBest()

    /** 是否柔光玻璃档（折射 + 低模糊那一档）。 */
    fun isBestTier(): Boolean = level == BEST

    /** 是否液态玻璃档：折射换位移场，调色走清透口径，模糊比柔光档低一档。 */
    fun isLiquidTier(): Boolean = level == LIQUID

    /**
     * 悬浮控件的玻璃样式：直接复用 nexioui 的唯一实现，避免两套档位规则漂移。
     *
     * 磨砂档无折射且关方向光；柔光/液态两者都留，液态把折射换位移场、调色走清透口径。
     */
    fun chromeGlassStyle(
        base: SoftGlassStyle,
        isDark: Boolean,
        fill: GlassFill = ThemeFill,
        tone: GlassTone = BrightTone,
    ): SoftGlassStyle = NexioMaterial.chromeGlassStyle(
        base = base,
        isDark = isDark,
        fill = fill,
        tone = tone,
    )

    /** 是否无材质档：玻璃模糊 / 折射 / vibrancy 全关，渐进模糊降级为渐变遮罩。 */
    fun isNoneTier(): Boolean = level == NONE

    /** 玻璃材质总开关（无材质档 false）：玻璃件的 vibrancy / 硬编码模糊与折射一并关闭。 */
    fun glassEffectsEnabled(): Boolean = level != NONE

    /** Android 12 / 12L 有模糊但没有 AGSL，主操作按钮必须自己绘制底色。 */
    fun needsSolidActionFill(): Boolean = isFrostedCapable() && !isSoftGlassShaderAvailable()

    /** 玻璃件采样模糊半径（dp），档位口径由 :softglass 提供。 */
    fun glassBlurDp(): Float = materialLevel().tuning().blurDp

    /** 玻璃底色 alpha，无材质档改实色。 */
    fun glassSurfaceAlpha(milledAlpha: Float, isLight: Boolean): Float =
        materialLevel().surfaceAlpha(milledAlpha, isLight)

    /** 无材质档玻璃面实色化：半透明底色换成不透明（[baseAlpha] 其余档原样返回）。 */
    fun solidSurfaceAlpha(baseAlpha: Float): Float = if (level == NONE) 1f else baseAlpha

    /** 课卡表面白膜：液态档再降一档以透出折射位移（白膜会压平位移场）。 */
    fun cardSurfaceAlpha(base: Float): Float =
        if (isLiquidTier()) (base - LIQUID_CARD_SURFACE_ALPHA_DROP).coerceAtLeast(0f) else base

    /** 顶栏是否走 COUI 样式（两遍可变半径高斯）；默认样式为 AGSL 真渐进。与材质档无关，无材质档另有遮罩优先。 */
    fun progressiveBlurUseFake(): Boolean = !trueProgressiveBlur

    fun apply(level: String) {
        this.level = normalize(level)
        syncGlassConsumers()
    }

    /**
     * 切换「渐进模糊样式」：全局状态立即更新，Theme 的 CompositionLocal 随重组下发。
     *
     * [defaultStyle] 为 true 是默认样式（AGSL 逐像素渐变），false 是 COUI 样式。
     */
    fun applyProgressiveBlurStyle(defaultStyle: Boolean) {
        trueProgressiveBlur = defaultStyle
    }

    private var loaded = false

    /**
     * 启动时从偏好载入全局状态，走 [AppStorage] 按名字取；重复调用无副作用。
     *
     * 已下线的档值由 [normalize] 回落到柔光玻璃。
     */
    fun load() {
        if (loaded) return
        loaded = true
        val store = AppStorage.store(PREFS_NAME)
        level = normalize(store.getString(KEY_APP_MATERIAL, BEST))
        trueProgressiveBlur = store.getBoolean(KEY_TRUE_PROGRESSIVE_BLUR, true)
        syncGlassConsumers()
    }

    /** 旧值 / 非法值（含已下线的 "performance"）落到柔光玻璃档；之后按档降级，不做一票否决。 */
    private fun normalize(level: String): String {
        lockedLevel?.let { return it }
        val resolved = when (level) {
            BEST, LIQUID, BALANCED, NONE -> level
            else -> BEST
        }
        // 柔光 / 液态缺 AGSL 着色时落到清透磨砂（磨砂只要模糊）；连模糊都没有才落到无材质。
        return when {
            isLevelCapable(resolved) -> resolved
            isFrostedCapable() -> BALANCED
            else -> NONE
        }
    }
}
