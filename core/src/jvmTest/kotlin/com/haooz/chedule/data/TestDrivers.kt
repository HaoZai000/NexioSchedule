package com.haooz.chedule.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.haooz.chedule.data.db.NexioDatabase
import com.haooz.chedule.data.storage.CourseStorage
import com.haooz.chedule.data.storage.SqliteCourseRowStore
import java.util.Properties

/**
 * 测试用内存库：外键必须走连接属性，不能用 `driver.execute("PRAGMA foreign_keys = ON")`。
 * sqlite-jdbc 上该 pragma 静默无效（回读仍为 0），且 `foreign_keys` 不能在事务里改（SQLDelight `execute` 走事务路径）；靠 execute 开外键的测试等于没开。
 * 连接属性在建立时生效、不受事务影响；`DesktopSqlStorage.openDriver` 用同一套做法。
 */
internal fun openInMemoryDriver(): JdbcSqliteDriver =
    JdbcSqliteDriver(
        JdbcSqliteDriver.IN_MEMORY,
        Properties().apply { put("foreign_keys", "true") },
    )

/**
 * 装一套内存行表并返回。
 *
 * 恢复备份、读写课程现在都**必须**有行表（不再有「没有行表就退回 JSON」的降级），
 * 所以凡是走 importAllPreferences / 课程读写的测试都要先调它。
 */
internal fun installInMemoryCourseRows(): SqliteCourseRowStore {
    val driver = openInMemoryDriver()
    NexioDatabase.Schema.create(driver)
    return SqliteCourseRowStore(NexioDatabase(driver)).also { store ->
        CourseStorage.install { store }
    }
}
