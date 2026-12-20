package com.haooz.chedule.data.platform

import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 反馈归属锚点：本机提交成功的单号记到本机存储，历史页据此判断「是不是本机提交」。
 * 服务端按同设备标识带回的他人条目不在锚点内，不能被当成自己的可删除。
 */
class FeedbackOwnershipAnchorTest {

    @BeforeTest
    fun setUp() {
        // 每个用例一份内存存储，避免单号跨用例残留造成假断言
        AppStorage.init { InMemoryKeyValueStore() }
    }

    @Test
    fun `记住提交单号后归属判断为是本机提交`() {
        FeedbackClient.rememberSubmitted("fb-abc123")
        assertTrue(FeedbackClient.isSubmittedHere("fb-abc123"))
        assertFalse(FeedbackClient.isSubmittedHere("fb-other"))
    }

    @Test
    fun `忘记单号后不再判定为本机提交`() {
        FeedbackClient.rememberSubmitted("fb-abc123")
        FeedbackClient.forgetSubmitted("fb-abc123")
        assertFalse(FeedbackClient.isSubmittedHere("fb-abc123"))
    }

    @Test
    fun `空白单号不写入锚点`() {
        FeedbackClient.rememberSubmitted("")
        assertFalse(FeedbackClient.isSubmittedHere(""))
        assertTrue(FeedbackClient.knownSubmittedIds().isEmpty())
    }
}
