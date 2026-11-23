package com.haooz.chedule.ui.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 排班模式切换的跨层请求：设置页写入 [pending]，主界面消费后置回 null。
 *
 * 二级设置页拿不到常驻底座的 loading 状态，故只做传递；与 [com.haooz.chedule.ui.components.TabletNavSideState] 同一模式。
 */
object ShiftModeRequest {

    /** null = 无请求；true = 进入排班；false = 退出排班 */
    var pending: Boolean? by mutableStateOf(null)
        private set

    fun enter() {
        pending = true
    }

    fun exit() {
        pending = false
    }

    /** 主界面消费：取走并清空（避免 LaunchedEffect 重复触发同一请求）。 */
    fun consume(): Boolean? {
        val value = pending
        pending = null
        return value
    }
}
