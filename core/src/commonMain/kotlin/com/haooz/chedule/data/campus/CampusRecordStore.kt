package com.haooz.chedule.data.campus

import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.KeyValueStore
import com.haooz.chedule.data.util.jsonObjectOf
import com.haooz.chedule.data.util.parseJsonArray
import com.haooz.chedule.data.util.toJsonElement
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.time.Clock
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.ExamInfo
import kotlinx.datetime.LocalDate
import kotlin.concurrent.Volatile

/** 记录列表（成绩、学分要求等）的本地缓存；刷新成功后整份覆盖，离线也能查看上次结果。 */
private class CampusRecordCache(
    private val prefsName: String,
    private val localStore: (LocalCampusData) -> KeyValueStore,
) {
    private fun prefs(source: String): KeyValueStore? =
        if (source.startsWith("local:")) CampusPackRepository.shared.activeDebug?.takeIf { it.source == source }?.local?.let(localStore)
        else AppStorage.store(prefsName)

    @Volatile
    private var cachedKey: String? = null

    @Volatile
    private var cachedRecords: List<CampusRecord> = emptyList()

    fun load(): List<CampusRecord> {
        val key = CampusPackStore.activeSource()
        val raw = prefs(key)?.getString("$KEY_RECORDS:$key", "").orEmpty()
        val cacheKey = key + "\u0000" + raw
        if (cacheKey == cachedKey) return cachedRecords
        if (raw.isBlank()) {
            cachedRecords = emptyList()
            cachedKey = cacheKey
            return cachedRecords
        }
        val records = runCatching {
            parseJsonArray(raw).mapNotNull { element ->
                val obj = element as? JsonObject ?: return@mapNotNull null
                val title = (obj["title"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                val details = (obj["details"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                    .orEmpty()
                val fields = (obj["fields"] as? JsonObject)
                    ?.mapNotNull { (key, value) ->
                        val text = (value as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                        key to text
                    }
                    ?.toMap()
                    .orEmpty()
                CampusRecord(title, details, fields)
            }
        }.getOrElse { emptyList() }
        cachedRecords = records
        cachedKey = cacheKey
        return records
    }

    fun save(records: List<CampusRecord>) {
        val source = CampusPackStore.activeSource()
        val payload = records.map { record ->
            jsonObjectOf(
                "title" to record.title,
                "details" to record.details,
                "fields" to record.fields,
            )
        }
        prefs(source)?.edit { putString("$KEY_RECORDS:$source", toJsonElement(payload).toString()) }
    }

    fun clear(source: String) {
        prefs(source)?.edit { remove("$KEY_RECORDS:$source") }
    }

    private companion object {
        const val KEY_RECORDS = "records"
    }
}

/** 成绩查询结果（grades 能力）的本地缓存。 */
object CampusGradeStore {
    private val cache = CampusRecordCache("campus_grades") { it.grades }

    fun load(): List<CampusRecord> = cache.load()

    fun save(records: List<CampusRecord>) = cache.save(records)

    fun clear(source: String = CampusPackStore.activeSource()) = cache.clear(source)
}

/** 学分要求（credits 能力）的本地缓存。 */
object CampusCreditsStore {
    private val cache = CampusRecordCache("campus_credits") { it.credits }

    fun load(): List<CampusRecord> = cache.load()

    fun save(records: List<CampusRecord>) = cache.save(records)

    fun clear(source: String = CampusPackStore.activeSource()) = cache.clear(source)
}

/** 校园功能包各能力的最近同步时间；用于「24 小时内不重复自动刷新」判断。 */
object CampusSyncTime {
    const val GRADES = "grades_all_terms"
    const val EXAMS = "exams"
    const val CREDITS = "credits"
    const val MAX_AGE_MS = 24L * 60 * 60 * 1000

    private const val PREFS_NAME = "campus_sync"

    private val prefs get() = CampusPackRepository.shared.activeDebug?.local?.syncTimes ?: AppStorage.store(PREFS_NAME)

    private fun scoped(key: String) = CampusPackStore.activeSource() + ":" + key

    fun clearSource(source: String) {
        val store = if (source == CampusPackStore.activeSource()) prefs else AppStorage.store(PREFS_NAME)
        store.edit { listOf(GRADES, EXAMS, CREDITS).forEach { remove("$source:$it") } }
    }

    fun lastSyncedAt(key: String): Long = prefs.getLong(scoped(key), 0L)

    fun markSynced(key: String, at: Long = Clock.System.now().toEpochMilliseconds()) {
        prefs.edit { putLong(scoped(key), at) }
    }

    fun isStale(
        key: String,
        now: Long = Clock.System.now().toEpochMilliseconds(),
        maxAgeMs: Long = MAX_AGE_MS,
    ): Boolean {
        val last = lastSyncedAt(key)
        return last <= 0L || now - last >= maxAgeMs
    }

    fun clear(key: String) {
        prefs.edit { remove(scoped(key)) }
    }
}

/**
 * 把功能包 exams 能力返回的记录映射成日程仓库里的考试日程（id 带 `cp_exam_<packId>_` 前缀）。
 *
 * 优先取 columns[].key 标注的 time / location / seat / examName / note；
 * 未标 key 时按常见中英文列名从详情行读取。
 */
object CampusExamSync {
    private const val PREFIX = "cp_exam_"

    /** 功能包写入考试日程时默认提前 30 分钟提醒。 */
    const val DEFAULT_REMINDER_MINUTES = 30

    fun prefixFor(packId: String): String = "$PREFIX${packId}_"

    fun owns(id: String, packId: String): Boolean =
        id.substringBeforeLast('_', "") == "$PREFIX$packId" && id.substringAfterLast('_').isNotEmpty()

    fun toAgendaItems(
        packId: String,
        records: List<CampusRecord>,
        now: Long = Clock.System.now().toEpochMilliseconds(),
    ): List<AgendaItem> {
        val prefix = prefixFor(packId)
        return records.mapNotNull { record ->
            val timeText = record.value("time", listOf("时间", "考试时间", "Time"))
            val parsed = parseExamTime(timeText) ?: return@mapNotNull null
            val location = record.value("location", listOf("地点", "考试地点", "Location"))
            val seat = record.value("seat", listOf("座位号", "座位", "Seat"))
            val summary = record.value("summary", listOf("摘要", "Summary"))
            val examName = record.value("examName", listOf("考试", "考试类型", "考试科目", "Exam"))
            val note = listOfNotNull(
                examName.takeIf { it.isNotBlank() && !record.title.contains(it) },
                record.value("note", listOf("备注", "Note")).takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            val idSeed = listOf(packId, record.title, parsed.date, parsed.start, parsed.end, location, seat)
                .joinToString("|")
            AgendaItem(
                id = prefix + md5Hex(idSeed).take(16),
                title = record.title,
                date = parsed.date,
                startTime = parsed.start,
                endTime = parsed.end,
                location = location,
                note = note,
                reminderMinutes = DEFAULT_REMINDER_MINUTES,
                lastModified = now,
                exam = ExamInfo(seat = seat, summary = summary),
            )
        }.distinctBy { it.id }
    }

    data class ExamTime(val date: String, val start: String, val end: String)

    private val dateRegex = Regex("""(\d{4})\s*[-/.年]\s*(\d{1,2})\s*[-/.月]\s*(\d{1,2})""")
    private val rangeRegex = Regex("""(\d{1,2}):(\d{2})\s*[-~—–至到]\s*(\d{1,2}):(\d{2})""")
    private val singleRegex = Regex("""(\d{1,2}):(\d{2})""")

    /** 解析 `2026-01-10 09:00`、`2026年1月10日 09:00-11:00` 等常见考试时间写法；无日期返回 null。 */
    fun parseExamTime(raw: String): ExamTime? {
        val text = raw.trim()
            .replace('：', ':')
            .replace('～', '~')
            .replace('—', '-')
            .replace('–', '-')
            .replace('\u3000', ' ')
        val dateMatch = dateRegex.find(text) ?: return null
        val year = dateMatch.groupValues[1]
        val month = dateMatch.groupValues[2].padStart(2, '0')
        val day = dateMatch.groupValues[3].padStart(2, '0')
        val iso = "$year-$month-$day"
        if (runCatching { LocalDate.parse(iso) }.isFailure) return null
        val (startMin, endMin) = run {
            val range = rangeRegex.find(text)
            if (range != null) {
                val s = hourOf(range.groupValues[1]) * 60 + minuteOf(range.groupValues[2])
                val e = hourOf(range.groupValues[3]) * 60 + minuteOf(range.groupValues[4])
                s to e
            } else {
                val single = singleRegex.find(text)
                val s = single?.let { hourOf(it.groupValues[1]) * 60 + minuteOf(it.groupValues[2]) } ?: (8 * 60)
                s to (s + 120)
            }
        }
        val safeStart = startMin.coerceIn(0, 23 * 60 + 59)
        val safeEnd = when {
            endMin <= safeStart -> (safeStart + 120).coerceAtMost(23 * 60 + 59)
            else -> endMin.coerceAtMost(23 * 60 + 59)
        }
        return ExamTime(iso, hm(safeStart), hm(safeEnd))
    }

    private fun hourOf(value: String): Int = value.toIntOrNull()?.coerceIn(0, 23) ?: 0
    private fun minuteOf(value: String): Int = value.toIntOrNull()?.coerceIn(0, 59) ?: 0
    private fun hm(minutes: Int): String = "${(minutes / 60).toString().padStart(2, '0')}:${(minutes % 60).toString().padStart(2, '0')}"
}
