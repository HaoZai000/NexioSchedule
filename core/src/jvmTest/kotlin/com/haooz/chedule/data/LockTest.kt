package com.haooz.chedule.data

import com.haooz.chedule.data.platform.synchronizedOn
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [com.haooz.chedule.data.platform.synchronizedOn] 的语义验证。
 * `HolidayManager` 用 @Synchronized 保护「读 prefs → 算 → 写 prefs」复合操作，下沉 `:core` 后换成 synchronizedOn；需证明 JVM/Android actual 确实「互斥 + 可重入」，红线是 Android 行为零变化。
 * Native 侧目前直通（已知缺口），见 [com.haooz.chedule.data.platform.synchronizedOn] 的 KDoc。
 */
class LockTest {

    @Test
    fun `同一把锁可重入`() {
        val lock = Any()
        val result = synchronizedOn(lock) {
            synchronizedOn(lock) {
                synchronizedOn(lock) { "ok" }
            }
        }
        assertEquals("ok", result)
    }

    @Test
    fun `多线程下复合操作不会丢更新`() {
        val lock = Any()
        var counter = 0
        val threads = 8
        val perThread = 2_000
        val start = CountDownLatch(1)
        val errors = AtomicInteger(0)

        val workers = (0 until threads).map {
            Thread {
                start.await()
                repeat(perThread) {
                    // 模拟「读 → 算 → 写」：没有锁时这里必然丢更新
                    synchronizedOn(lock) {
                        val current = counter
                        Thread.yield()
                        counter = current + 1
                    }
                }
            }.also { t -> t.setUncaughtExceptionHandler { _, _ -> errors.incrementAndGet() } }
        }
        workers.forEach(Thread::start)
        start.countDown()
        workers.forEach(Thread::join)

        assertEquals(0, errors.get())
        assertEquals(threads * perThread, counter, "有锁却丢了更新 → 锁没生效")
    }

    @Test
    fun `异常会穿透锁而不是被吞掉`() {
        val lock = Any()
        var reached = false
        val thrown = runCatching {
            synchronizedOn(lock) { error("boom") }
        }
        assertTrue(thrown.isFailure)
        // 锁必须已释放，否则下面这次会死锁
        synchronizedOn(lock) { reached = true }
        assertTrue(reached)
    }
}
