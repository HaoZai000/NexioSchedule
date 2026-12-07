package com.haooz.chedule.data.repo

import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.truncateAgendaLocation
import com.haooz.chedule.data.model.truncateAgendaTitle
import com.haooz.chedule.data.model.truncateNote
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.synchronizedOn
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.KeyValueStore
import com.haooz.chedule.data.util.parseJsonArray
import com.haooz.chedule.data.util.parseHmMinutes
import kotlin.concurrent.Volatile
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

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

    /** 某一天的日程，按开始时间排序。 */
    fun itemsOn(date: LocalDate): List<AgendaItem> {
        val key = date.toString()
        return getAll().filter { it.date == key }
    }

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

    fun addChangedListener(listener: () -> Unit) {
        synchronizedOn(lock) { if (listener !in listeners) listeners.add(listener) }
    }

    fun removeChangedListener(listener: () -> Unit) {
        synchronizedOn(lock) { listeners.remove(listener) }
    }

    private fun commit(items: List<AgendaItem>) {
        val sorted = items.sortedWith(compareBy({ it.date }, { it.startTime }, { it.title }))
        cache = sorted
        prefs.edit { putString(ITEMS_KEY, encode(sorted)) }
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
                cache = decode(prefs.getString(ITEMS_KEY, ""))
                hydrated = true
            }
        }
    }

    private fun encode(items: List<AgendaItem>): String {
        val array = JsonArray(items.map { item ->
            JsonObject(
                mapOf(
                    "id" to JsonPrimitive(item.id),
                    "title" to JsonPrimitive(item.title),
                    "date" to JsonPrimitive(item.date),
                    "start" to JsonPrimitive(item.startTime),
                    "end" to JsonPrimitive(item.endTime),
                    // 后加字段：老数据缺键，读时兜空串
                    "location" to JsonPrimitive(item.location),
                    "note" to JsonPrimitive(item.note),
                    // 后加字段：缺键 = NO_COLOR（跟随主题）
                    "color" to JsonPrimitive(item.color),
                    // 后加字段：缺键 / null = 不提醒
                    "reminder" to (item.reminderMinutes?.let { JsonPrimitive(it) } ?: JsonNull),
                    "modified" to JsonPrimitive(item.lastModified),
                )
            )
        })
        return array.toString()
    }

    /** 读盘一律「坏一条丢一条」：日程是附加数据，不能因为它让整个今日页起不来。 */
    private fun decode(text: String): List<AgendaItem> {
        if (text.isBlank()) return emptyList()
        val parsed = runCatching { parseJsonArray(text) }.getOrElse { error ->
            NexioLog.w(TAG, "agenda decode failed: ${error.message}")
            return emptyList()
        }
        return parsed.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            obj.toAgendaItem()
        }
    }

    private fun JsonObject.toAgendaItem(): AgendaItem? {
        val id = runCatching { this["id"]!!.jsonPrimitive.content }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: return null
        val date = runCatching { this["date"]!!.jsonPrimitive.content }.getOrNull()
            ?: return null
        // 日期解析不过说明这条是脏数据，直接丢；保留它只会在分组时炸
        runCatching { LocalDate.parse(date) }.getOrNull() ?: return null
        val start = runCatching { this["start"]!!.jsonPrimitive.content }.getOrNull()
            ?.takeIf { parseHmMinutes(it) != null } ?: return null
        val end = runCatching { this["end"]!!.jsonPrimitive.content }.getOrNull()
            ?.takeIf { parseHmMinutes(it) != null } ?: start
        return AgendaItem(
            id = id,
            title = runCatching { this["title"]!!.jsonPrimitive.content }.getOrNull()
                .orEmpty().truncateAgendaTitle(),
            date = date,
            startTime = start,
            endTime = end,
            location = runCatching { this["location"]!!.jsonPrimitive.content }.getOrNull()
                .orEmpty().truncateAgendaLocation(),
            note = runCatching { this["note"]!!.jsonPrimitive.content }.getOrNull()
                .orEmpty().truncateNote(),
            // 老数据无 color 键：按 NO_COLOR，别把 0 当黑色
            color = runCatching { this["color"]!!.jsonPrimitive.content.toLong() }.getOrNull()
                ?: AgendaItem.NO_COLOR,
            // 老数据无 reminder 键，或存的是 JsonNull：都是「不提醒」
            reminderMinutes = runCatching { this["reminder"]?.jsonPrimitive?.content?.toInt() }
                .getOrNull()?.takeIf { it >= 0 },
            lastModified = runCatching { this["modified"]!!.jsonPrimitive.content.toLong() }
                .getOrNull() ?: 0L,
        )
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
private fun AgendaItem.normalized(): AgendaItem = copy(
    title = title.trim().truncateAgendaTitle(),
    location = location.trim().truncateAgendaLocation(),
    note = note.trim().truncateNote(),
    startTime = startTime.takeIf { parseHmMinutes(it) != null } ?: "08:00",
    endTime = endTime.takeIf { parseHmMinutes(it) != null } ?: "09:00",
    // 轮盘上限之外的值（导入 / 老数据）夹回 0..30 天：日历侧对超大提前量没有意义
    reminderMinutes = reminderMinutes?.coerceIn(0, AgendaItem.REMINDER_DAY_MAX * 24 * 60),
)
