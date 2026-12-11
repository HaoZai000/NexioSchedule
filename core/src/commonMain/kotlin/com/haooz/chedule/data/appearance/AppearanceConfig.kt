package com.haooz.chedule.data.appearance

import com.haooz.chedule.data.platform.displayText

/**
 * 课表外观配置：全部可调参数收敛为不可变值对象
 */
data class AppearanceConfig(
    /** 卡片模糊半径（px = 高斯 σ），直接喂 smallBlurRadius 不换算；默认 12，四处口径一致。 */
    val cardBlurRadius: Float = 12f,
    /** 课程色着色程度（有无壁纸都可调）；出厂默认 12%，与 AppearanceStyle / codec / 滑杆刻度四处一致 */
    val cardAlpha: Float = 0.12f,
    /** 有壁纸时卡片底色不透明度基准值；分发时深色先 ×0.8，再按页面 ±0.15。 */
    val cardSurfaceAlpha: Float = 0.34f,
    val cardHeight: Float = 54f,
    val cardCornerRadius: Float = 10f,
    val wallpaperBrightness: Float = 0f,
    val showBreakDividers: Boolean = true,
    /** 周视图网格分割线（节次横线 + 天列竖线） */
    val showWeekGridLines: Boolean = false,
    val cardContentAlignment: CardContentAlignment = CardContentAlignment.CENTER_CENTER,
    val cardTextColor: CardTextColor = CardTextColor.COLORFUL,
    /** 卡片文字缩放比例：作用于课程名称、教室、教师，80%~150%（按整数百分比调节） */
    val cardTextScale: Float = 1f,
    val showClassroom: Boolean = true,
    val showTeacher: Boolean = true,
    val cardRefraction: CardRefractionLevel = CardRefractionLevel.DEFAULT,
    /** 玻璃边缘厚度档位（乘在 `SoftGlassStyle.edgeWidth` 上，不改文件里的默认值） */
    val cardEdgeThickness: CardEdgeThickness = CardEdgeThickness.DEFAULT,
    /** 卡片玻璃的高光描边（倒角方向光）；课表页与今日页共用，出厂默认开 */
    val cardRim: Boolean = true,
    val wallpaperBlur: Boolean = false
) {
    companion object
}

/** 设置值 → 基准不透明度：深色模式先 ×0.8，再套各页 ±15pp，顺序不可反。 */
fun AppearanceConfig.baseSurfaceAlpha(isDark: Boolean): Float =
    (cardSurfaceAlpha * if (isDark) CombinationDefaults.DARK_SURFACE_ALPHA_FACTOR else 1f)
        .coerceIn(0f, 1f)

/** 课表页不透明度：基准 −15pp；课程卡、分界带、时间轴、拖拽浮层全走此入口。 */
fun AppearanceConfig.scheduleSurfaceAlpha(isDark: Boolean): Float =
    (baseSurfaceAlpha(isDark) + CombinationDefaults.SCHEDULE_SURFACE_ALPHA_OFFSET).coerceIn(0f, 1f)

/** 今日页高亮卡：基准 +15pp（默认亮色 34% ⇒ 49%，深色 27.2% ⇒ 42.2%）。 */
fun AppearanceConfig.highlightSurfaceAlpha(isDark: Boolean): Float =
    (baseSurfaceAlpha(isDark) + CombinationDefaults.HIGHLIGHT_SURFACE_ALPHA_BONUS).coerceIn(0f, 1f)

/** 落盘快照 → 外观配置，用于首帧兜底；字段与 fromCombination 一一对应以免闪默认值。 */
fun AppearanceConfig.Companion.fromStyle(style: AppearanceStyle): AppearanceConfig = AppearanceConfig(
    cardBlurRadius = coerceBlurPx(style.cardBlur),
    cardAlpha = style.cardAlpha.coerceIn(0f, 1f),
    cardSurfaceAlpha = style.safeCardSurfaceAlpha,
    cardHeight = style.safeCardHeight,
    cardCornerRadius = style.cardCornerRadius,
    wallpaperBrightness = style.wallpaperBrightness,
    showBreakDividers = style.showBreakDividers,
    showWeekGridLines = style.showWeekGridLines,
    cardContentAlignment = style.safeAlignment,
    cardTextColor = style.safeTextColor,
    cardTextScale = style.safeCardTextScale,
    showClassroom = style.showClassroom,
    showTeacher = style.showTeacher,
    cardRefraction = style.safeRefraction,
    cardEdgeThickness = style.safeEdgeThickness,
    cardRim = style.cardRim,
    wallpaperBlur = style.wallpaperBlur,
)

/** 外观 prefs 文件名与键名：常量下沉至此供 :app 转发，取值逐字未变以兼容老用户设置。 */
/** 卡片模糊滑杆上限（px = σ，无隐藏倍率）；取 24 是再大在课程卡上也看不出区别。 */
const val CARD_BLUR_MAX_PX = 24f

/** 只做范围钳制（滑杆调不出界，防的是手改存档 / 旧文件里的越界值）。 */
fun coerceBlurPx(value: Float): Float = value.coerceIn(0f, CARD_BLUR_MAX_PX)

object AppearancePrefs {
    /** 外观独立 prefs 文件名（`ScheduleAppearance.FILE`） */
    const val FILE = "appearance_settings"

    /** 唯一键：`CombinationStyle` 的 JSON 快照（`ScheduleAppearance.FILE_STYLE_KEY`） */
    const val FILE_STYLE_KEY = "appearance_style"
}

/** 外观参数落盘快照：JSON 键名 = 字段名，改名/删除会让老用户设置读不出来；只可新增字段。 */
data class AppearanceStyle(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f,
    /** offset/scale 保存时的屏幕宽高（px）；0=未记录，加载时不重映射 */
    val offsetRefW: Float = 0f,
    val offsetRefH: Float = 0f,
    /** 课程卡片模糊半径（**px**，直接喂 `smallBlurRadius`，不乘 density）；出厂默认 12 */
    val cardBlur: Float = 12f,
    val cardAlpha: Float = 0.12f,
    /** 有壁纸时白/黑底不透明度；null=未设置，用默认 */
    val cardSurfaceAlpha: Float? = null,
    val cardHeight: Float = 54f,
    val cardCornerRadius: Float = 10f,
    val wallpaperBrightness: Float = 0f,
    /** null=无壁纸/未测光 */
    val wallpaperIsLight: Boolean? = null,
    val showBreakDividers: Boolean = true,
    /** 周视图网格分割线（节次横线 + 天列竖线）*/
    val showWeekGridLines: Boolean = false,
    val cardContentAlignment: CardContentAlignment? = null,
    val cardTextColor: CardTextColor? = null,
    val cardTextScale: Float = 1f,
    val showClassroom: Boolean = true,
    val showTeacher: Boolean = true,
    val cardRefraction: CardRefractionLevel? = null,
    /** 边缘厚度档位；null = 未设置，用默认 */
    val cardEdgeThickness: CardEdgeThickness? = null,
    /** 卡片高光描边；缺键（老数据）按出厂默认开 */
    val cardRim: Boolean = true,
    val wallpaperBlur: Boolean = false
) {
    val safeAlignment: CardContentAlignment get() = cardContentAlignment ?: CardContentAlignment.CENTER_CENTER
    val safeTextColor: CardTextColor get() = cardTextColor ?: CardTextColor.COLORFUL
    val safeRefraction: CardRefractionLevel get() = cardRefraction ?: CardRefractionLevel.DEFAULT
    val safeEdgeThickness: CardEdgeThickness get() = cardEdgeThickness ?: CardEdgeThickness.DEFAULT

    /** 0 一律视为损坏并恢复默认（滑杆合法区间见上方的 80%~150%；0 会让网格整页静默空白） */
    val safeCardTextScale: Float get() = if (cardTextScale > 0f) cardTextScale else 1f

    val safeCardSurfaceAlpha: Float
        get() = cardSurfaceAlpha?.takeIf { it in 0f..1f }
            ?: CombinationDefaults.CARD_SURFACE_ALPHA_DEFAULT

    val safeCardHeight: Float
        get() = if (cardHeight > 0f) cardHeight else CombinationDefaults.CARD_HEIGHT_DEFAULT

    companion object {
        /** 默认值集中一处；本类 / JSON 缺省值 / UI 滑杆刻度 / 运行期快照四处必须一致 */
        fun defaults(): AppearanceStyle = AppearanceStyle()
    }
}

/** 外观默认值 —— 与滑杆默认值、JSON 缺省值保持一致。 */
object CombinationDefaults {
    const val CARD_HEIGHT_DEFAULT = 54f
    const val CARD_SURFACE_ALPHA_DEFAULT = 0.34f

    /**
     * 深色模式下白/黑底压得太实，设置值先乘这个系数再分发到各页面。
     * 默认 34% ⇒ 深色 27.2%。
     */
    const val DARK_SURFACE_ALPHA_FACTOR = 0.8f

    /**
     * 今日页高亮卡（摘要 / 格言）相对基准值的增量：默认 34% ⇒ 49%。
     */
    const val HIGHLIGHT_SURFACE_ALPHA_BONUS = 0.15f

    /** 课表页相对基准的偏移（−15pp），与今日高亮卡 +15pp 对称。 */
    const val SCHEDULE_SURFACE_ALPHA_OFFSET = -0.15f
}

// ── 课表页主题与卡片外观枚举：纯数据，供 `:ui-shared` 直接引用，不碰存储 ──

/**
 * 「默认主题」下拉取值：只决定今日/课表页跟随谁，与全局主题刻意隔离（同字面量、不同键）。
 * 落盘走 [prefsValue]，[label] 随应用语言。
 */
enum class ThemeMode(val prefsValue: String) {
    FOLLOW_WALLPAPER("follow_wallpaper"),
    FOLLOW_APP("system"),
    LIGHT("light"),
    DARK("dark");

    val label: String
        get() = when (this) {
            FOLLOW_WALLPAPER -> displayText("跟随壁纸", "Follow Wallpaper", "跟隨桌布", "跟隨桌布", "壁紙に合わせる")
            FOLLOW_APP -> displayText("跟随应用", "Follow App", "跟隨應用程式", "跟隨應用程式", "アプリに合わせる")
            LIGHT -> displayText("浅色模式", "Light Mode", "淺色模式", "淺色模式", "ライトモード")
            DARK -> displayText("深色模式", "Dark Mode", "深色模式", "深色模式", "ダークモード")
        }

    companion object {
        /** 课表页主题专用 key，与全局主题开关隔离（见 [ThemeMode]） */
        const val SCHEDULE_THEME_MODE_KEY = "schedule_theme_mode"

        fun fromPrefsValue(value: String?): ThemeMode =
            entries.find { it.prefsValue == value } ?: FOLLOW_WALLPAPER
    }
}

/* 卡片外观枚举，供 :ui-shared 做布局/配色分流；按 ordinal 落盘，顺序不能改，label 仅展示。 */

/** 卡片内容对齐方式 */
enum class CardContentAlignment {
    TOP_START,
    TOP_CENTER,
    CENTER_START,
    CENTER_CENTER;

    val label: String
        get() = when (this) {
            TOP_START -> displayText("顶部居左", "Top left", "頂部靠左", "頂部靠左", "上部左揃え")
            TOP_CENTER -> displayText("顶部居中", "Top center", "頂部置中", "頂部置中", "上部中央")
            CENTER_START -> displayText("中间居左", "Middle left", "中間靠左", "中間靠左", "中央左揃え")
            CENTER_CENTER -> displayText("中间居中", "Middle center", "中間置中", "中間置中", "中央")
        }

    companion object {
        fun fromOrdinal(ordinal: Int): CardContentAlignment =
            entries.getOrElse(ordinal) { CENTER_CENTER }
    }
}

/** 卡片文字配色 */
enum class CardTextColor {
    COLORFUL,
    SOLID;

    val label: String
        get() = when (this) {
            COLORFUL -> displayText("彩色", "Colorful", "彩色", "彩色", "カラー")
            SOLID -> displayText("纯色", "Solid", "純色", "純色", "単色")
        }

    companion object {
        fun fromOrdinal(ordinal: Int): CardTextColor =
            entries.getOrElse(ordinal) { COLORFUL }
    }
}

/**
 * 玻璃折射强度（需壁纸）：[scale] 乘在折射厚度上，反射采样偏移不缩放。
 * 按 ordinal 落盘，新档位只能往后加。
 */
enum class CardRefractionLevel(
    /** 折射厚度倍率；0 = 关（厚度与反射偏移一起归零） */
    val scale: Float,
) {
    OFF(0f),
    WEAK(0.75f),
    DEFAULT(1f),
    STRONG(1.25f),
    EXTREME(1.5f);

    val label: String
        get() = when (this) {
            OFF -> displayText("关闭", "Off", "關閉", "關閉", "オフ")
            WEAK -> displayText("较弱", "Weak", "較弱", "較弱", "弱")
            DEFAULT -> displayText("默认", "Default", "預設", "預設", "デフォルト")
            STRONG -> displayText("较强", "Strong", "較強", "較強", "強")
            EXTREME -> displayText("最强", "Strongest", "最強", "最強", "最強")
        }

    companion object {
        fun fromOrdinal(ordinal: Int): CardRefractionLevel =
            entries.getOrElse(ordinal) { DEFAULT }
    }
}

/** 玻璃边缘厚度倍率（乘在 edgeWidth 上）；只改倍率不动默认值，按 ordinal 落盘顺序不能改。 */
enum class CardEdgeThickness(val scale: Float) {
    SMALLER(0.8f),
    DEFAULT(1.0f),
    LARGER(1.2f),
    LARGEST(1.5f);

    val label: String
        get() = when (this) {
            SMALLER -> displayText("较小", "Smaller", "較小", "較小", "小さめ")
            DEFAULT -> displayText("默认", "Default", "預設", "預設", "デフォルト")
            LARGER -> displayText("较大", "Larger", "較大", "較大", "大きめ")
            LARGEST -> displayText("最大", "Largest", "最大", "最大", "最大")
        }

    companion object {
        fun fromOrdinal(ordinal: Int): CardEdgeThickness =
            entries.getOrElse(ordinal) { DEFAULT }
    }
}
