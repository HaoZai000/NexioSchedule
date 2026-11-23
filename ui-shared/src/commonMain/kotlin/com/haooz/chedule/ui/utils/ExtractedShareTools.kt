package com.haooz.chedule.ui.utils

/**
 * 教务通用工具中已提取到课表导入页的适配器 ID。
 *
 * 常量值是与云端脚本仓库按 `adapterId` 匹配的契约。
 */
object ExtractedShareTools {
    const val WAKEUP = "WakeUp"
    const val STARLINK = "StarLink"
    val ADAPTER_IDS = setOf(WAKEUP, STARLINK)

    const val GLOBAL_TOOLS_SCHOOL_ID = "GLOBAL_TOOLS"
    const val GLOBAL_TOOLS_RESOURCE = "GLOBAL_TOOLS"
    const val WAKEUP_JS = "wake_up.js"
}
