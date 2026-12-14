package com.haooz.chedule.data.util

import kotlinx.coroutines.CancellationException

/**
 * 只求别崩的副作用调用：异常丢弃，调用方拿不到结果。
 *
 * 与「`runCatching { ... }` 当语句用」语义相同，但 Kotlin 2.5 起后者会被判
 * `RETURN_VALUE_NOT_USED`（返回值没人接），所以单独给一个明确的入口。
 * 取消照常向上传播，与 [suspendRunCatching] 同一条原则。
 *
 * 不标 `inline`：:core 的 JVM 产物按 toolchain 25 编，Android 宿主按 17 编，
 * 内联进低版本字节码会直接编译失败；这几个调用点都是启动/落盘路径，不差一次 lambda 分配。
 */
fun ignoreFailure(block: () -> Unit) {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
    }
}
