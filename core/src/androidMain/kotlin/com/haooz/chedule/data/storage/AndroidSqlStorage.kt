package com.haooz.chedule.data.storage

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.haooz.chedule.data.db.NexioDatabase
import kotlin.concurrent.Volatile

/**
 * Android 的存储装配：与其他端同一个 `nexio.db`、同一份 [SqlDriverBackend]，只是 driver 不同。
 *
 * 进程内只许有一份 backend：两个 `NexioDatabase` 实例会让「删课表 + 清课程」退回成两次提交。
 */
object AndroidSqlStorage {

    @Volatile
    private var impl: SqlNamespaceStorage? = null

    fun init(context: Context) {
        if (impl != null) return
        val appContext = context.applicationContext
        impl = SqlNamespaceStorage(
            SqlDriverBackend(
                AndroidSqliteDriver(
                    schema = NexioDatabase.Schema,
                    context = appContext,
                    name = SqlDriverBackend.DB_NAME,
                ),
            ),
        )
    }

    private fun requireStorage(): SqlNamespaceStorage =
        impl ?: error("AndroidSqlStorage 未初始化：请在 Application.onCreate() 里调用 init")

    /** 取某个命名空间的键值存储。异常外抛，没有第二套存储可退。 */
    fun store(namespace: String): KeyValueStore = requireStorage().store(namespace)

    /** 课程行表门面。 */
    fun courseRows(): CourseRowStore = requireStorage().courseRows()
}
