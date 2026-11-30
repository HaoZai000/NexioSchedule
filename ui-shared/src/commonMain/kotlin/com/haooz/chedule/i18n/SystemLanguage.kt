package com.haooz.chedule.i18n

/** 系统首选语言的主子标签（如 "zh" / "en"）；无法判定时返回空串。 */
expect fun systemLanguageTag(): String

/** 系统首选 locale 的完整 BCP-47 标签（如 "zh-Hant-TW" / "ja-JP"）；无法判定时返回空串。 */
expect fun systemLocaleTag(): String
