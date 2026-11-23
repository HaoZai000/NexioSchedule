package com.haooz.chedule.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.material3.lightColorScheme

/**
 * Monet（壁纸取色）在鸿蒙端不可用，退到 Material3 默认色板。
 *
 * 调用方（`CourseScheduleTheme` → `rememberAppThemeController`）先用 `isMonetColorAvailable()` 判断（鸿蒙返回 0 = 不支持），
 * 正常路径不会走到这里；中性实现只为让 expect/actual 闭合。
 * 接 Monet 时改为从 ArkTS 取种子色，用 `material-color-utilities`（已在 `:sharedMiuix` vendor）生成 ColorScheme。
 */
@Composable
internal actual fun platformMonetMaterialColors(dark: Boolean): ColorScheme =
    if (dark) darkColorScheme() else lightColorScheme()
