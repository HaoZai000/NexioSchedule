package com.haooz.chedule.data.util

import kotlinx.coroutines.CancellationException

/**
 * [runCatching] 的协程安全版本。
 *
 * `runCatching` 捕获 `Throwable`，会把 `CancellationException` 一起吞掉：协程被取消后
 * 代码继续往下跑，继续读写数据、继续 `loading = false`、继续弹 toast，调用方却已经
 * 认为这次任务结束了。suspend 路径一律用这个，取消照常向上传播。
 */
inline fun <T> suspendRunCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }
