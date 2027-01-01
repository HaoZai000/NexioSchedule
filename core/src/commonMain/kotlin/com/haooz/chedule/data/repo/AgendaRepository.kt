package com.haooz.chedule.data.repo

import com.haooz.chedule.data.backup.decodeAgendaItems
import com.haooz.chedule.data.backup.encodeAgendaItems
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.truncateAgendaLocation
import com.haooz.chedule.data.model.truncateAgendaTitle
import com.haooz.chedule.data.model.truncateNote
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.synchronizedOn
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.KeyValueStore
import com.haooz.chedule.data.util.parseHmMinutes
import kotlin.concurrent.Volatile
import kotlinx.datetime.LocalDate

/**
 * 日程仓库（单例）：整份列表序列化成一条 JSON 存在键值层。
 *
 * 不建表的原因：日程没有跨行查询需求（一次只取「这一天」或「这一周」），
 * 行表能省的那点内存抵不过 sqldelight 迁移 + 三端 baseline 的成本。
 * 写入仍是「整份替换后落库」，与 `AppearanceStore` 这类整份配置同口径。
 */
class AgendaRepository private constructor() {

    private val prefs: KeyValueStore by lazy { AppStorage.store(PREFS_NAME) }
    private val lock = Any()

    @Volatile
    private var cache: List<AgendaItem> = emptyList()

    @Volatile
    private var hydrated = false

    private val listeners = mutableListOf<() -> Unit>()

    fun getAll(): List<AgendaItem> {
        hydrateIfNeeded()
        return cache
    }

    /**
     * 某一天命中的日程（含重复规则铺到这一天的），按开始时间排序。
     *
     * 不能直接沿用缓存顺序：缓存按锚点日期排，重复日程锚点在别的日子，
     * 落到同一天时顺序会按锚点而不是时刻排。
     */
    fun itemsOn(date: LocalDate): List<AgendaItem> =
        getAll()
            .filter { it.occursOn(date) }
            .sortedWith(compareBy({ it.startTime }, { it.title }, { it.id }))

    fun upsert(item: AgendaItem) {
        val normalized = item.normalized()
        synchronizedOn(lock) {
            hydrateIfNeeded()
            val merged = cache.filter { it.id != normalized.id } + normalized
            commit(merged)
        }
    }

    fun delete(id: String) {
        synchronizedOn(lock) {
            hydrateIfNeeded()
            commit(cache.filter { it.id != id })
        }
    }

    /**
     * 全量备份用：原样返回落库的那段 JSON。
     *
     * 不再解码再编码一次：备份要的是「和库里逐字一致」的快照，
     * 二次编码会在坏数据上悄悄丢条，等于把空日程写进备份、恢复时清空用户日程。
     */
    fun rawJsonForBackup(): String {
        hydrateIfNeeded()
        return prefs.getString(ITEMS_KEY, "")
    }

    /**
     * 全量备份恢复用：**整份替换**，不逐条合并。
     *
     * 备份是一份完整快照，合并会让恢复后多出备份里没有的旧日程；
     * 传空列表即清空（备份里日程本来就是空的）。
     */
    fun replaceAll(items: List<AgendaItem>) {
        val normalized = items.map { it.normalized() }
        synchronizedOn(lock) {
            hydrateIfNeeded()
            commit(normalized)
        }
    }

    /**
     * 按 id 前缀整份替换（如功能包同步的考试 `cp_exam_<packId>_`）：
     * 旧前缀记录全部移除后写入新记录，用户手动创建的日程不受影响。
     */
    fun replacePrefix(prefix: String, items: List<AgendaItem>) {
        replaceMatching(items) { it.startsWith(prefix) }
    }

    fun replaceMatching(items: List<AgendaItem>, owns: (String) -> Boolean): Set<String> {
        val normalized = items.map { it.normalized() }
        return synchronizedOn(lock) {
            hydrateIfNeeded()
            val (previous, retained) = cache.partition { owns(it.id) }
            val previousById = previous.associateBy { it.id }
            val refreshed = normalized.map { item ->
                val exam = item.exam ?: return@map item
                val link = previousById[item.id]?.exam?.linkedCourse ?: return@map item
                if (exam.linkedCourse != null) item else item.copy(exam = exam.copy(linkedCourse = link))
            }
            commit(retained + refreshed)
            previousById.keys
        }
    }

    fun addChangedListener(listener: () -> Unit) {
        synchronizedOn(lock) { if (listener !in listeners) listeners.add(listener) }
    }

    fun removeChangedListener(listener: () -> Unit) {
        synchronizedOn(lock) { listeners.remove(listener) }
    }

    private fun commit(items: List<AgendaItem>) {
        val sorted = items.sortedWith(compareBy({ it.date }, { it.startTime }, { it.title }))
        cache = sorted
        prefs.edit { putString(ITEMS_KEY, encodeAgendaItems(sorted)) }
        listeners.toList().forEach { listener ->
            try {
                listener()
            } catch (e: Exception) {
                // 监听方是 UI 层，单个失败不能拖累其它监听方
                NexioLog.w(TAG, "agenda listener failed: ${e.message}")
            }
        }
    }

    private fun hydrateIfNeeded() {
        if (hydrated) return
        synchronizedOn(lock) {
            if (!hydrated) {
                cache = decodeAgendaItems(prefs.getString(ITEMS_KEY, ""))
                hydrated = true
            }
        }
    }

    companion object {
        private const val TAG = "AgendaRepository"
        private const val PREFS_NAME = "agenda_items"
        private const val ITEMS_KEY = "items"

        @Volatile
        private var instance: AgendaRepository? = null

        private val instanceLock = Any()

        operator fun invoke(): AgendaRepository =
            instance ?: synchronizedOn(instanceLock) {
                instance ?: AgendaRepository().also { instance = it }
            }
    }
}

/** 落库前的清洗：长度截断 + 时间格式兜底。界面入口已校验，这里是「别让脏数据进库」的最后一道。 */
private fun AgendaItem.normalized(): AgendaItem {
    if (exam != null) {
        // 不能套用普通日程的时间兜底：考试提醒必须落在用户指定的当天和时刻。
        require(anchorDate() != null && minuteRange() != null) {
            "Invalid exam date or time range"
        }
    }
    return copy(
        title = title.trim().truncateAgendaTitle(),
        location = location.trim().truncateAgendaLocation(),
        note = note.trim().truncateNote(),
        startTime = startTime.takeIf { parseHmMinutes(it) != null } ?: "08:00",
        endTime = endTime.takeIf { parseHmMinutes(it) != null } ?: "09:00",
        // 轮盘上限之外的值（导入 / 老数据）夹回 0..30 天：日历侧对超大提前量没有意义
        reminderMinutes = reminderMinutes?.coerceIn(0, AgendaItem.REMINDER_DAY_MAX * 24 * 60),
        repeat = if (exam == null) repeat?.let { rule -> anchorDate()?.let(rule::normalized) } else null,
    )
}
