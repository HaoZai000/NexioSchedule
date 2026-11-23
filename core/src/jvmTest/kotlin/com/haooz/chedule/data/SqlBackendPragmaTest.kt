package com.haooz.chedule.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.haooz.chedule.data.db.NexioDatabase
import com.haooz.chedule.data.storage.DesktopSqlStorage
import com.haooz.chedule.data.storage.SqlDriverBackend
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [com.haooz.chedule.data.storage.SqlDriverBackend] 开库时钉住的三条连接级 pragma（迁移带不上，只能建完 driver 立刻设）：
 * `foreign_keys` 漏则外键约束与级联删静默失效；`journal_mode` 漏则桌面/iOS 落在默认 DELETE 模式、每次 commit fsync；`synchronous` 需与 journal 配套，WAL 下留 FULL 白等磁盘。
 * 用真文件库（`:memory:` 不支持 WAL）并读驱动回出的值：sqlite-jdbc 的 `execute("PRAGMA synchronous")` 静默无效，桌面端须靠连接属性，见 [com.haooz.chedule.data.storage.DesktopSqlStorage.openDriver]。
 */
class SqlBackendPragmaTest {

    private var dbFile: File? = null
    private var driver: SqlDriver? = null

    @AfterTest
    fun tearDown() {
        driver?.close()
        dbFile?.let { db ->
            File(db.absolutePath + "-wal").delete()
            File(db.absolutePath + "-shm").delete()
            db.delete()
        }
    }

    @Test
    fun `开库即钉住 WAL 与 NORMAL，外键同时打开`() {
        val db = File.createTempFile("nexio-pragma", ".db").also { it.delete() }
        dbFile = db
        // 与桌面端同一条建库路径：三条连接属性 + backend 里的 pragma
        val d = DesktopSqlStorage.openDriver(db)
        driver = d
        NexioDatabase.Schema.create(d)

        SqlDriverBackend(d)

        assertEquals("wal", d.pragma("PRAGMA journal_mode"), "journal 必须是 WAL，否则每笔提交都 fsync")
        assertEquals("1", d.pragma("PRAGMA synchronous"), "WAL 下 synchronous 应为 NORMAL(1)")
        assertEquals("1", d.pragma("PRAGMA foreign_keys"), "外键必须打开，否则级联与 RESTRICT 全是装饰")
    }

    /**
     * 测试内存库由连接属性注入外键开关（[openInMemoryDriver]）；sqlite-jdbc 上 `PRAGMA foreign_keys = ON` 静默无效，断言会空跑。
     */
    @Test
    fun `测试用内存库真的开了外键`() {
        val d = openInMemoryDriver()
        try {
            assertEquals("1", d.pragma("PRAGMA foreign_keys"))
        } finally {
            d.close()
        }
    }

    /** 只有查询形态（返回一行）能走 query API。 */
    private fun SqlDriver.pragma(sql: String): String? =
        executeQuery(
            identifier = null,
            sql = sql,
            mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null) },
            parameters = 0,
            binders = null,
        ).value
}
