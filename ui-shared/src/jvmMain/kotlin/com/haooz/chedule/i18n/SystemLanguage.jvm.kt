package com.haooz.chedule.i18n

import java.util.Locale

/** 桌面（JVM）实现：完整 BCP-47 标签，如 "zh-Hans-CN"。 */
actual fun systemLocaleTag(): String = Locale.getDefault().toLanguageTag()

actual fun systemLanguageTag(): String = Locale.getDefault().language
