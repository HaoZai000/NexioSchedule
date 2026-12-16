package com.haooz.chedule.data.campus

import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.ExamInfo
import kotlin.time.Clock
import kotlinx.datetime.LocalDate

/**
 * 把功能包 exams 能力返回的记录映射成日程仓库里的考试日程（id 带 `cp_exam_<packId>_` 前缀）。
 *
 * 每个功能包优先取 columns[].key 标注的 time / location / seat / examName（兼容 examType、examSubject）/ note；
 * 旧包没有 key 时退回到常见中英文列名的详情行，尽量保证通用适配可用。
 */
object CampusExamSync {
    private const val PREFIX = "cp_exam_"

    fun prefixFor(packId: String): String = "$PREFIX${packId}_"

    fun toAgendaItems(
        packId: String,
        records: List<CampusRecord>,
        now: Long = Clock.System.now().toEpochMilliseconds(),
    ): List<AgendaItem> {
        val prefix = prefixFor(packId)
        return records.mapNotNull { record ->
            val timeText = field(record, listOf("time", "examTime"), listOf("时间", "考试时间", "Time"))
            val parsed = parseExamTime(timeText) ?: return@mapNotNull null
            val location = field(record, listOf("location", "place", "examLocation"), listOf("地点", "考试地点", "Location"))
            val seat = field(record, listOf("seat", "seatNo"), listOf("座位号", "座位", "Seat"))
            val examName = field(record, listOf("examName", "examType", "examSubject"), listOf("考试", "考试类型", "考试科目", "Exam"))
            val note = listOf(
                examName.takeIf { it.isNotBlank() && !record.title.contains(it) },
                field(record, listOf("note", "remark"), listOf("备注", "Note")).takeIf { it.isNotBlank() },
            ).filterNotNull().joinToString(" · ")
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
                lastModified = now,
                exam = ExamInfo(seat = seat),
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

    private fun field(record: CampusRecord, keys: List<String>, labels: List<String>): String {
        for (key in keys) {
            record.fields[key]?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        for (label in labels) {
            val detail = record.details.firstOrNull { it.startsWith("$label ") } ?: continue
            val value = detail.removePrefix("$label ").trim()
            if (value.isNotEmpty()) return value
        }
        return ""
    }
}
