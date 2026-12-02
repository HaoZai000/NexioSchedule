package com.haooz.chedule.data.util

/** 上课勿扰状态机里不依赖系统服务的判定，单独留出来做表驱动回归。 */
object DndSessionPolicy {

    /** 当前课堂窗口相对今天 00:00 的结束分钟偏移；不在窗口内返回 null。 */
    fun windowEndOffset(startMin: Int, endMin: Int, currentMin: Int): Int? = when {
        startMin == endMin -> null
        startMin < endMin -> if (currentMin in startMin until endMin) endMin else null
        currentMin >= startMin -> endMin + 1440
        currentMin < endMin -> endMin
        else -> null
    }
}
