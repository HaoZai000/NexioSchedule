package com.haooz.chedule.data.storage

import android.content.Context

/**
 * 建库、按命名空间发 [com.haooz.chedule.data.storage.KeyValueStore]。
 *
 * 运行时只有 `nexio.db` 一份数据：SharedPreferences 已不再是任何路径的存储或迁移源。
 * 老版本（1.6.7 及更早）的 prefs 文件在很久以前的一次性迁移里就已经搬空并删除，
 * 那条导入链路随「旧数据兼容」一起下线了。
 */
object SqliteStorage {

    /** 整个应用的库连接。[backendOf] 懒建，[backendLock] 守。 */
    @Volatile
    private var backend: AndroidSqlBackend? = null

    /** 建库 / 取库。只在首次创建 backend 时短暂持有。 */
    private val backendLock = Any()

    /**
     * 「这个命名空间首次取实例」的锁，按命名空间分。
     * 一把全局锁的后果是：主线程要读 `app_preferences`，得排在 IO 线程几百 KB 的课表后面。
     */
    private val namespaceLocksLock = Any()
    private val namespaceLocks = HashMap<String, Any>()

    /** 课程行表门面，与键值表共用同一个 [AndroidSqlBackend]。 */
    @Volatile
    private var courseStore: CourseRowStore? = null

    /** 每个命名空间唯一的实例。两个实例 = 两份互相看不见的快照。 */
    private val stores = java.util.concurrent.ConcurrentHashMap<String, SqliteKeyValueStore>()

    private fun lockOf(namespace: String): Any = synchronized(namespaceLocksLock) {
        namespaceLocks.getOrPut(namespace) { Any() }
    }

    private fun backendOf(context: Context): AndroidSqlBackend =
        backend ?: synchronized(backendLock) {
            backend ?: AndroidSqlBackend(context.applicationContext).also { backend = it }
        }

    /** 取某个命名空间的存储。异常外抛，调用方没有别的存储可用。 */
    fun store(context: Context, namespace: String): KeyValueStore {
        stores[namespace]?.let { return it }
        return synchronized(lockOf(namespace)) {
            stores.getOrPut(namespace) { SqliteKeyValueStore(backendOf(context), namespace) }
        }
    }

    /** 课程行表门面。异常外抛。 */
    fun courseRows(context: Context): CourseRowStore = courseStore ?: synchronized(backendLock) {
        courseStore ?: SqliteCourseRowStore(backendOf(context).database).also { courseStore = it }
    }
}
