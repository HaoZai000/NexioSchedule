package com.haooz.chedule.data

import com.haooz.chedule.data.util.suspendRunCatching
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException

class SuspendRunCatchingTest {

    @Test
    fun cancellationPropagatesInsteadOfBecomingFailure() {
        // 协程取消必须往上抛：吞掉之后调用方会以为任务跑完了，继续改状态。
        assertFailsWith<CancellationException> {
            suspendRunCatching<Unit> { throw CancellationException("cancelled") }
        }
    }

    @Test
    fun otherThrowablesBecomeFailure() {
        val result = suspendRunCatching { error("boom") }
        assertTrue(result.isFailure)
        assertEquals("boom", result.exceptionOrNull()?.message)
    }

    @Test
    fun successKeepsValue() {
        assertEquals(42, suspendRunCatching { 42 }.getOrNull())
    }
}
