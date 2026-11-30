package com.haooz.chedule.i18n

/**
 * 系统首选语言（鸿蒙实现）。
 *
 * 目前返回 `"zh"`：真实值需经 NAPI 桥调 `i18n.System.getSystemLanguage()`；而 `systemLanguageTag()` 的契约是「空串 = 非中文」，
 * 空串会让界面全落到英文，故先按中文用户口径给 `"zh"`。用户在设置里的手动偏好优先于此处。
 * 接桥后改为同步查询即可，调用点不用动。
 */
actual fun systemLanguageTag(): String = "zh"

/** 鸿蒙暂未接 NAPI 语言桥，按大陆简体默认。 */
actual fun systemLocaleTag(): String = "zh-Hans-CN"
