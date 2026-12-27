package com.haooz.chedule.data.campus

import kotlinx.coroutines.sync.Mutex
import com.haooz.chedule.data.platform.synchronizedOn

/**
 * 内存会话缓存（进程内、不落盘）：
 * 按功能包 id + 凭据指纹保存登录后的 Cookie 与登录步骤输出，供课表/成绩/考试等能力复用，
 * 避免同一轮刷新为每个能力都重新登录一次。
 *
 * - [keyLock] 提供按 key 的单飞互斥：并发调用同一账号时只会有一次真正登录；
 * - [invalidate] 按会话 id 失效，避免并发失败时误删其他协程刚刷新的新会话；
 * - 所有状态只在内存中，进程退出即丢失。
 */
class CampusSessionCache {
    private data class Entry(
        val id: Long,
        val cookies: List<CampusCookie>,
        val outputs: Map<String, Any?>,
        val expiresAtMillis: Long,
    )

    private val guard = Any()
    private val entries = HashMap<String, Entry>()
    private val keyLocks = HashMap<String, Mutex>()
    private var nextId = 1L

    internal fun getValid(key: String, nowMillis: Long): CachedSession? = synchronizedOn(guard) {
        val entry = entries[key] ?: return@synchronizedOn null
        if (entry.expiresAtMillis <= nowMillis) {
            entries.remove(key)
            return@synchronizedOn null
        }
        CachedSession(entry.id, entry.cookies.toList(), LinkedHashMap(entry.outputs))
    }

    internal fun put(
        key: String,
        cookies: List<CampusCookie>,
        outputs: Map<String, Any?>,
        ttlMillis: Long,
        nowMillis: Long,
        loginLock: Mutex,
    ): CachedSession = synchronizedOn(guard) {
        val entry = Entry(
            id = nextId++,
            cookies = cookies.toList(),
            outputs = LinkedHashMap(outputs),
            expiresAtMillis = nowMillis + ttlMillis,
        )
        // 重置期间仍可能有登录请求在途。已被移除的锁不再有权写回会话。
        if (keyLocks[key] === loginLock) entries[key] = entry
        CachedSession(entry.id, entry.cookies.toList(), LinkedHashMap(entry.outputs))
    }

    /** 仅当当前缓存的会话仍是 [expectedId]（或 [expectedId] 为空）时才删除，返回是否删除了缓存。 */
    internal fun invalidate(key: String, expectedId: Long?): Boolean = synchronizedOn(guard) {
        val current = entries[key] ?: return@synchronizedOn false
        if (expectedId != null && current.id != expectedId) return@synchronizedOn false
        entries.remove(key)
        true
    }

    internal fun keyLock(key: String): Mutex = synchronizedOn(guard) {
        keyLocks.getOrPut(key) { Mutex() }
    }

    fun clearPack(packId: String) {
        synchronizedOn(guard) {
            fun matches(key: String) = key.startsWith("$packId:") || key.startsWith("$packId.extension.")
            entries.keys.removeAll(::matches)
            keyLocks.keys.removeAll(::matches)
        }
    }

    internal fun clearExtensions(owner: String) = synchronizedOn(guard) {
        val prefix = "$owner.extension."
        entries.keys.removeAll { it.startsWith(prefix) }
        keyLocks.keys.removeAll { it.startsWith(prefix) }
        Unit
    }

    /** 清空全部会话（测试/账号切换时使用）。 */
    fun clear() {
        synchronizedOn(guard) {
            entries.clear()
            keyLocks.clear()
        }
    }

    companion object {
        /** 应用进程内共享的会话缓存：界面每次能力调用新建 [CampusPackRuntime] 也能复用同一会话。 */
        val shared = CampusSessionCache()
    }
}

internal data class CachedSession(
    val id: Long,
    val cookies: List<CampusCookie>,
    val outputs: Map<String, Any?>,
)