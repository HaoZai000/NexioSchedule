package com.haooz.chedule.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.haooz.chedule.data.platform.DisplayLang

/** 语言偏好：跟随系统，或强制指定。 */
enum class LanguagePref {
    /** 跟随系统语言（识别不了的语种回退英文）。 */
    SYSTEM,

    /** 简体中文。 */
    ZH,

    /** 繁體中文（台灣）。 */
    ZH_TW,

    /** 繁體中文（香港）。 */
    ZH_HK,

    /**
     * 旧版本持久化的繁体偏好，读取时按台灣处理；保存新选择时改用 [ZH_TW] / [ZH_HK]。
     */
    ZH_HANT,

    /** 日本語。 */
    JA,

    /** English。 */
    EN,
}

/** 解析后的应用语言。 */
enum class AppLang { ZH, ZH_TW, ZH_HK, JA, EN }

/** 系统区域：用于字标文案与语言页默认选中，区分简中/台/港/日/其它。 */
enum class SystemRegion { ZH_CN, ZH_TW, ZH_HK, JA, OTHER }

/** 按系统 locale 判定区域：优先看文字系统，再看地区。 */
fun systemRegion(): SystemRegion {
    val tag = systemLocaleTag().lowercase().replace('_', '-')
    if (tag.isEmpty()) return SystemRegion.OTHER
    if (tag.startsWith("ja")) return SystemRegion.JA
    if (tag.startsWith("zh")) {
        if (tag.contains("hant") || tag.contains("tw") || tag.contains("hk") || tag.contains("mo")) {
            return if (tag.contains("hk") || tag.contains("mo")) SystemRegion.ZH_HK else SystemRegion.ZH_TW
        }
        return SystemRegion.ZH_CN
    }
    return SystemRegion.OTHER
}

/**
 * 语言中枢：pref 为用户选择（宿主持久化，[init]/[set] 更新），resolved 为生效语言。
 * resolved 底层是 Compose 快照状态，切换自动重组；文案经 [L10n] 取值，勿缓存 isZh。
 */
object AppLanguage {

    var pref: LanguagePref by mutableStateOf(LanguagePref.SYSTEM)
        private set

    /** 当前生效语言。SYSTEM 偏好下每次读取都会重新探测系统语言。 */
    val resolved: AppLang
        get() = when (pref) {
            LanguagePref.ZH -> AppLang.ZH
            LanguagePref.ZH_TW, LanguagePref.ZH_HANT -> AppLang.ZH_TW
            LanguagePref.ZH_HK -> AppLang.ZH_HK
            LanguagePref.JA -> AppLang.JA
            LanguagePref.EN -> AppLang.EN
            LanguagePref.SYSTEM -> when (systemRegion()) {
                SystemRegion.ZH_CN -> AppLang.ZH
                SystemRegion.ZH_TW -> AppLang.ZH_TW
                SystemRegion.ZH_HK -> AppLang.ZH_HK
                SystemRegion.JA -> AppLang.JA
                SystemRegion.OTHER -> AppLang.EN
            }
        }

    /** 当前是否中文界面（简中/台繁/港繁）。 */
    val isZh: Boolean
        get() = when (resolved) {
            AppLang.ZH, AppLang.ZH_TW, AppLang.ZH_HK -> true
            AppLang.JA, AppLang.EN -> false
        }

    /** 字标区域：显式偏好优先，SYSTEM 时按系统区域。 */
    val wordmarkRegion: SystemRegion
        get() = when (pref) {
            LanguagePref.SYSTEM -> systemRegion()
            LanguagePref.ZH -> SystemRegion.ZH_CN
            LanguagePref.ZH_TW, LanguagePref.ZH_HANT -> SystemRegion.ZH_TW
            LanguagePref.ZH_HK -> SystemRegion.ZH_HK
            LanguagePref.JA -> SystemRegion.JA
            LanguagePref.EN -> SystemRegion.OTHER
        }

    /** 系统区域对应的语言偏好，供语言页默认选中。 */
    val systemPref: LanguagePref
        get() = when (systemRegion()) {
            SystemRegion.ZH_CN -> LanguagePref.ZH
            SystemRegion.ZH_TW -> LanguagePref.ZH_TW
            SystemRegion.ZH_HK -> LanguagePref.ZH_HK
            SystemRegion.JA -> LanguagePref.JA
            SystemRegion.OTHER -> LanguagePref.EN
        }

    /** 启动时恢复持久化的偏好；未初始化前按「跟随系统」。 */
    fun init(saved: LanguagePref) {
        pref = saved
        syncCoreMirror()
    }

    /** 用户切换语言；宿主负责把返回前的新值持久化。 */
    fun set(newPref: LanguagePref) {
        pref = newPref
        syncCoreMirror()
    }

    /** core 层（通知/小部件/数据类显示变体）读不到 Compose 状态，用镜像同步结果。 */
    private fun syncCoreMirror() {
        DisplayLang.tag = when (resolved) {
            AppLang.ZH -> "zh-CN"
            AppLang.ZH_TW -> "zh-TW"
            AppLang.ZH_HK -> "zh-HK"
            AppLang.JA -> "ja"
            AppLang.EN -> "en"
        }
        DisplayLang.isZh = isZh
        refreshNativeWidgetsAfterLanguageChange()
    }
}
