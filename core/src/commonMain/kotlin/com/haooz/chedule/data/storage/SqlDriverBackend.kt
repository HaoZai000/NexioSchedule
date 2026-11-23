package com.haooz.chedule.data.storage

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.haooz.chedule.data.db.NexioDatabase
import com.haooz.chedule.data.db.ScheduleQueries
import com.haooz.chedule.data.db.SelectPrefNamespace
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.synchronizedOn
import kotlin.concurrent.Volatile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * [SqlBackend] 的通用实现，只依赖 [SqlDriver]：SQL 细节、类型映射、事务边界都在这里，
 * 平台侧只负责造 driver。
 */
class SqlDriverBackend(private val driver: SqlDriver) : SqlBackend {

    /** 必须与键值表共用同一个实例：两者同库同事务。 */
    val database = NexioDatabase(driver)

    private val q: ScheduleQueries get() = database.scheduleQueries

    init {
        applyPragmas()
    }

    /**
     * 连接级 pragma。`foreign_keys` 漏了外键全是装饰；`journal_mode = WAL` 会返回结果集，
     * 只能走 query API；`synchronous = NORMAL` 是 WAL 下的推荐值，失败方式是静默无效，改完回读。
     *
     * 桌面端这三条从连接属性注入（JDBC 的 execute 走事务路径，pragma 静默失效），见 `DesktopSqlStorage`。
     * 失败只记日志：库打不开会在别处以更明确的方式失败。
     */
    private fun applyPragmas() {
        driver.execute(identifier = null, sql = "PRAGMA foreign_keys = ON", parameters = 0)
        if (driver.pragmaText("PRAGMA foreign_keys") != "1") {
            NexioLog.e(TAG, "foreign_keys 没打开：级联删与 RESTRICT 都会失效")
        }

        val journal = driver.pragmaText("PRAGMA journal_mode = WAL")
        if (journal?.lowercase() != "wal") {
            NexioLog.w(TAG, "journal_mode 没切成 WAL（实际 ${journal ?: "null"}），写入会按 DELETE 模式 fsync")
        }

        if (driver.pragmaText("PRAGMA synchronous") == SYNCHRONOUS_NORMAL) return
        driver.pragmaText("PRAGMA synchronous = NORMAL")
        val applied = driver.pragmaText("PRAGMA synchronous")
        if (applied != SYNCHRONOUS_NORMAL) {
            NexioLog.w(TAG, "synchronous 没切成 NORMAL（实际 ${applied ?: "null"}），提交会 fsync 到磁盘")
        }
    }

    /** 读一行文本的 pragma。执行失败返回 null（有的驱动对不带结果集的 PRAGMA 直接抛）。 */
    private fun SqlDriver.pragmaText(sql: String): String? = runCatching {
        executeQuery(
            identifier = null,
            sql = sql,
            mapper = { cursor ->
                QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null)
            },
            parameters = 0,
            binders = null,
        ).value
    }.getOrNull()

    private val json = Json { ignoreUnknownKeys = true }

    override fun <T> transaction(block: SqlBackend.SqlTx.() -> T): T =
        database.transactionWithResult { TxImpl().block() }

    override fun loadNamespace(namespace: String): List<KvRow> =
        q.selectPrefNamespace(namespace).executeAsList().map { it.toKvRow() }

    private inner class TxImpl : SqlBackend.SqlTx {

        override fun upsert(namespace: String, row: KvRow) {
            var s: String? = null
            var i: Long? = null
            var f: Double? = null
            var b: Long? = null
            when (row.type) {
                SqliteKeyValueStore.TYPE_STRING -> s = row.value as String
                // Int 与 Long 共用 i 列，读回时按 type 标签还原
                SqliteKeyValueStore.TYPE_INT -> i = (row.value as Int).toLong()
                SqliteKeyValueStore.TYPE_LONG -> i = row.value as Long
                SqliteKeyValueStore.TYPE_FLOAT -> f = (row.value as Float).toDouble()
                SqliteKeyValueStore.TYPE_BOOL -> b = if (row.value as Boolean) 1L else 0L
                SqliteKeyValueStore.TYPE_STRING_SET -> s = encodeSet(row.value)
                else -> error("未知的键值类型标签：${row.type}")
            }
            q.upsertPref(
                ns = namespace,
                k = row.key,
                type = row.type,
                s = s,
                i = i,
                f = f,
                b = b,
            )
        }

        override fun delete(namespace: String, key: String) {
            q.deletePref(namespace, key)
        }

        override fun clearNamespace(namespace: String) {
            q.clearPrefNamespace(namespace)
        }
    }

    /** 行 → [KvRow]。类型以 `type` 列为准，不靠「哪一列非空」猜。 */
    private fun SelectPrefNamespace.toKvRow(): KvRow {
        val value: Any = when (type) {
            SqliteKeyValueStore.TYPE_STRING -> s ?: ""
            SqliteKeyValueStore.TYPE_INT -> (i ?: 0L).toInt()
            SqliteKeyValueStore.TYPE_LONG -> i ?: 0L
            SqliteKeyValueStore.TYPE_FLOAT -> (f ?: 0.0).toFloat()
            SqliteKeyValueStore.TYPE_BOOL -> (b ?: 0L) != 0L
            SqliteKeyValueStore.TYPE_STRING_SET -> decodeSet(s)
            else -> {
                NexioLog.w(TAG, "未知的类型标签 '$type'（key=$k），按字符串抢救")
                s ?: ""
            }
        }
        val safeType = if (type in KNOWN_TYPES) type else SqliteKeyValueStore.TYPE_STRING
        return KvRow(k, safeType, value)
    }

    private fun encodeSet(value: Any): String {
        @Suppress("UNCHECKED_CAST")
        val set = value as? Set<String> ?: emptySet()
        return buildJsonArray { set.forEach { add(JsonPrimitive(it)) } }.toString()
    }

    private fun decodeSet(text: String?): Set<String> {
        if (text.isNullOrEmpty()) return emptySet()
        val parsed = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonArray
            ?: return emptySet()
        return parsed.mapNotNull { it.jsonPrimitive.contentOrNull }.toCollection(LinkedHashSet())
    }

    companion object {
        const val TAG = "SqlDriverBackend"

        /** 三端统一的库文件名。改名等于把用户数据留在旧文件里读不到。 */
        const val DB_NAME = "nexio.db"

        /** `PRAGMA synchronous` 的 NORMAL 值（0=OFF, 1=NORMAL, 2=FULL）。 */
        const val SYNCHRONOUS_NORMAL = "1"

        private val KNOWN_TYPES = setOf(
            SqliteKeyValueStore.TYPE_STRING,
            SqliteKeyValueStore.TYPE_INT,
            SqliteKeyValueStore.TYPE_LONG,
            SqliteKeyValueStore.TYPE_FLOAT,
            SqliteKeyValueStore.TYPE_BOOL,
            SqliteKeyValueStore.TYPE_STRING_SET,
        )
    }
}

/**
 * 按命名空间发 [KeyValueStore]，与课程行表共用同一个 [SqlDriverBackend]。
 *
 * 每个命名空间只能有一个实例：两个实例 = 两份互相看不见的内存快照。
 */
class SqlNamespaceStorage(private val backend: SqlDriverBackend) {

    /** 只守两张表，不在持锁期间做 IO。 */
    private val registryLock = Any()
    private val namespaceLocks = mutableMapOf<String, Any>()
    private val stores = mutableMapOf<String, SqliteKeyValueStore>()

    @Volatile
    private var rows: CourseRowStore? = null

    /**
     * 取某个命名空间的存储。异常外抛，调用方没有别的存储可用。
     *
     * 按命名空间分锁：首次取实例要整份读进内存，一把全局锁会让主线程的
     * `app_preferences` 排在 IO 线程几百 KB 的课表后面。
     */
    fun store(namespace: String): KeyValueStore {
        synchronizedOn(registryLock) { stores[namespace] }?.let { return it }
        val nsLock = synchronizedOn(registryLock) { namespaceLocks.getOrPut(namespace) { Any() } }
        return synchronizedOn(nsLock) {
            synchronizedOn(registryLock) { stores[namespace] }?.let { return@synchronizedOn it }
            SqliteKeyValueStore(backend, namespace).also { created ->
                synchronizedOn(registryLock) { stores[namespace] = created }
            }
        }
    }

    /** 课程行表门面，与键值表共用同一个库连接。 */
    fun courseRows(): CourseRowStore = rows ?: synchronizedOn(registryLock) {
        rows ?: SqliteCourseRowStore(backend.database).also { rows = it }
    }
}
