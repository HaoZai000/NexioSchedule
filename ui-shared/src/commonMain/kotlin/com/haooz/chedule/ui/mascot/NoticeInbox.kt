package com.haooz.chedule.ui.mascot

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.haooz.chedule.data.platform.Notice

/** 收到公告只点亮信封。弹窗关闭和用户确认阅读是两个独立操作。 */
internal class NoticeInbox(private val markSeen: (Notice) -> Unit) {
    var pending by mutableStateOf<Notice?>(null)
    var dialog by mutableStateOf<Notice?>(null)
        private set

    fun open() {
        pending?.let { dialog = it }
    }

    fun presentFallback() {
        // 没有信封时沿用原逻辑，取消后本次启动不重弹，下次拉取仍是未读。
        open()
        pending = null
    }

    fun dismiss() {
        dialog = null
    }

    fun confirm() {
        val shown = dialog ?: return
        markSeen(shown)
        if (pending?.id == shown.id) pending = null
        dismiss()
    }
}
