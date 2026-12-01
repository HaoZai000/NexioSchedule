package com.haooz.chedule.data.platform

import kotlin.concurrent.Volatile

/** core 层显示文案的语言镜像：由 :ui-shared 写入，默认简体中文；数据身份不走这里。 */
object DisplayLang {
    /** 兼容旧调用：是否中文系界面（简中/台繁/港繁）。 */
    @Volatile
    var isZh: Boolean = true

    /** BCP-47 风格标签：zh-CN / zh-TW / zh-HK / ja / en。 */
    @Volatile
    var tag: String = "zh-CN"
}

/**
 * core 层的最小取词，语义等同 `:ui-shared` 的 `L(zh, en)`。
 * 新增语言可在调用点补 [zhTw]/[zhHk]/[ja]；未提供时繁体回退简体、日文回退英文。
 * 供无法依赖 UI 模块、但错误信息会直接展示给用户的数据层使用。
 */
fun displayText(
    zh: String,
    en: String,
    zhTw: String = zh,
    zhHk: String = zh,
    ja: String = en
): String = when (DisplayLang.tag) {
    "zh-TW" -> zhTw
    "zh-HK" -> zhHk
    "ja" -> ja
    "en" -> en
    else -> zh
}
