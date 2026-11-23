package com.haooz.chedule.data.platform

import kotlin.concurrent.Volatile

/** core 层显示文案的语言镜像：由 :ui-shared 写入，默认中文；数据身份不走这里。 */
object DisplayLang {
    @Volatile
    var isZh: Boolean = true
}

/**
 * core 层的最小双语取词，语义等同 `:ui-shared` 的 `L(zh, en)`。
 * 供无法依赖 UI 模块、但错误信息会直接展示给用户的数据层使用。
 */
fun displayText(zh: String, en: String): String = if (DisplayLang.isZh) zh else en
