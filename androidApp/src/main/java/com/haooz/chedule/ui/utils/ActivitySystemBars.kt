package com.haooz.chedule.ui.utils

import android.app.Activity
import android.content.res.Configuration
import android.view.WindowInsetsController
import com.haooz.chedule.data.storage.AppStorage

// 本文件只剩 Android 专有部分；跨平台核心（isAppDarkTheme / rememberAppSettingDark / schedulePageBackgroundColor /
// courseCardSolidBacking / LocalForcedDarkTheme / AppThemeSnapshot / PageBackdropSnapshot / rememberScheduleThemeMode）
// 已迁入 `:ui-shared` 的同包名 `ThemeUtils.kt`，调用方 import 不用改。
//
// 本文件名不能改回 `ThemeUtils.kt`：同包同名会生成相同类 FQN，打 dex 时互相覆盖，运行期 NoSuchMethodError。

fun Activity.applyThemeAwareSystemBars() {
    val themeMode = AppStorage.store("app_theme_prefs").getString("theme_mode", "system")

    val isDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> {
            val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            nightMode == Configuration.UI_MODE_NIGHT_YES
        }
    }
    // 状态栏与导航栏均跟随应用设置，不受壁纸强制主题影响
    applyThemeAwareSystemBars(isDark)
    applyNavigationBarIsDark(isDark)
}

// 按显式深色值刷新状态栏；导航栏仍跟随应用设置
fun Activity.applyThemeAwareSystemBars(isDark: Boolean) {
    window.decorView.post {
        ApiCompat.setSystemBarsAppearance(
            window,
            if (isDark) 0 else WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
        )
    }
}

// 导航栏图标始终跟随 theme_mode，不随壁纸强制主题变化
fun Activity.applyNavigationBarIsDark(isDark: Boolean) {
    window.decorView.post {
        ApiCompat.setSystemBarsAppearance(
            window,
            if (isDark) 0 else WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        )
    }
}
