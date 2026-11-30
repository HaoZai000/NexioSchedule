package com.haooz.chedule.i18n

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

/** iOS 实现：preferredLanguages 首项形如 "zh-Hant-TW"，原样返回完整标签。 */
actual fun systemLocaleTag(): String =
    (NSLocale.preferredLanguages.firstOrNull() as? String)?.replace('_', '-') ?: ""

actual fun systemLanguageTag(): String = systemLocaleTag().substringBefore('-').lowercase()
