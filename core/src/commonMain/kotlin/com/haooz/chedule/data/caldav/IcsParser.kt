package com.haooz.chedule.data.caldav

import com.haooz.chedule.data.util.localDateTimeAt
import com.haooz.chedule.data.util.minusDays
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.data.util.weeksBetween
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * RFC 5545 iCalendar 解析（CalDAV 导入与 ICS 文件导入共用）：
 * 支持折行、参数引号、TEXT 反转义、UTC / TZID / 浮动时间 / Windows 时区名 / VTIMEZONE 兜底、EXDATE / RDATE / RECURRENCE-ID 原始字段。
 * 重复展开在 [IcsRecurrence] 里做，这里只产出结构化事件；不识别任何私有 X-NEXIO 扩展字段。
 */
data class IcsProperty(
    val name: String,
    val params: Map<String, String>,
    val value: String,
)

class IcsComponent(
    val name: String,
    val properties: List<IcsProperty>,
    val children: List<IcsComponent>,
) {
    fun first(name: String): IcsProperty? = properties.firstOrNull { it.name == name }
    fun all(name: String): List<IcsProperty> = properties.filter { it.name == name }
    fun child(name: String): IcsComponent? = children.firstOrNull { it.name == name }
}

/** 解析到设备本地时区后的时间点。 */
data class IcsTimePoint(
    val local: LocalDateTime,
    val isDateOnly: Boolean,
)

data class IcsEvent(
    val uid: String,
    val summary: String,
    val location: String,
    val description: String,
    val dtStart: IcsTimePoint?,
    val durationMinutes: Int?,
    val rrule: Map<String, String>,
    val rdates: List<IcsTimePoint>,
    val exdates: List<IcsTimePoint>,
    val recurrenceId: IcsTimePoint?,
    val status: String,
    val sequence: Int,
    val isAllDay: Boolean,
)

fun parseIcsEvents(icsText: String): List<IcsEvent> {
    // 去掉 UTF-8 BOM：否则首行会变成 "\uFEFFBEGIN"，整份日历被当成空文件。
    val roots = parseIcsComponents(icsText.removePrefix("\uFEFF"))
        .filter { it.name == "VCALENDAR" }
    if (roots.isEmpty()) return emptyList()
    val events = ArrayList<IcsEvent>()
    for (root in roots) {
        val zones = parseVTimezones(root)
        val resolver = IcsTimeResolver(zones)
        events += root.children.filter { it.name == "VEVENT" }.mapNotNull { parseEvent(it, resolver) }
    }
    return events
}

private fun parseEvent(component: IcsComponent, resolver: IcsTimeResolver): IcsEvent? {
    val uid = component.first("UID")?.value?.trim().orEmpty()
    val summary = unescapeIcsText(component.first("SUMMARY")?.value.orEmpty()).trim()
    val dtStartProp = component.first("DTSTART") ?: return null
    val dtStart = resolver.resolveProperty(dtStartProp) ?: return null
    val dtEnd = component.first("DTEND")?.let { resolver.resolveProperty(it) }
    val duration: Int? = when {
        dtEnd != null -> {
            val diff = minutesBetween(dtStart.local, dtEnd.local)
            when {
                diff > 0 -> diff
                !dtStart.isDateOnly && diff <= 0 -> diff + 24 * 60
                else -> null
            }
        }
        component.first("DURATION") != null -> parseIcsDurationMinutes(component.first("DURATION")!!.value)
        else -> null
    }
    val location = unescapeIcsText(component.first("LOCATION")?.value.orEmpty())
    val description = unescapeIcsText(component.first("DESCRIPTION")?.value.orEmpty())
    val rruleText = component.first("RRULE")?.value.orEmpty()
    val rrule = parseRrule(rruleText)
    val rdates = component.all("RDATE").flatMap { expandDateListProperty(it, resolver) }
    val exdates = component.all("EXDATE").flatMap { expandDateListProperty(it, resolver) }
    val recurrenceId = component.first("RECURRENCE-ID")?.let { resolver.resolveProperty(it) }
    val status = component.first("STATUS")?.value?.trim()?.uppercase().orEmpty()
    val sequence = component.first("SEQUENCE")?.value?.trim()?.toIntOrNull() ?: 0
    return IcsEvent(
        uid = uid,
        summary = summary,
        location = location,
        description = description,
        dtStart = dtStart,
        durationMinutes = duration,
        rrule = rrule,
        rdates = rdates,
        exdates = exdates,
        recurrenceId = recurrenceId,
        status = status,
        sequence = sequence,
        isAllDay = dtStart.isDateOnly,
    )
}

private fun expandDateListProperty(prop: IcsProperty, resolver: IcsTimeResolver): List<IcsTimePoint> =
    prop.value.split(',').mapNotNull { part ->
        resolver.resolve(part.trim(), prop.params)
    }

private fun minutesBetween(from: LocalDateTime, to: LocalDateTime): Int {
    val millis = to.toInstant(TimeZone.UTC).toEpochMilliseconds() - from.toInstant(TimeZone.UTC).toEpochMilliseconds()
    return (millis / 60_000L).toInt()
}

fun parseRrule(raw: String): Map<String, String> {
    if (raw.isBlank()) return emptyMap()
    val map = LinkedHashMap<String, String>()
    for (part in raw.split(';')) {
        val eq = part.indexOf('=')
        if (eq > 0) map[part.substring(0, eq).trim().uppercase()] = part.substring(eq + 1).trim().uppercase()
    }
    return map
}

fun parseIcsDurationMinutes(raw: String): Int? {
    val text = raw.trim().uppercase()
    if (!text.startsWith("P") && !text.startsWith("+P") && !text.startsWith("-P")) return null
    var rest = text.removePrefix("+").removePrefix("-")
    if (rest.length < 2) return null
    rest = rest.substring(1)
    val weekSplit = rest.split('W')
    if (weekSplit.size == 2 && 'D' !in rest && 'T' !in rest) {
        return weekSplit[0].toIntOrNull()?.times(7 * 24 * 60)
    }
    var total = 0
    val datePart = rest.substringBefore('T')
    val timePart = if ('T' in rest) rest.substringAfter('T') else ""
    if (datePart.endsWith("D")) datePart.dropLast(1).toIntOrNull()?.let { total += it * 24 * 60 }
    var num = StringBuilder()
    for (c in timePart) {
        if (c.isDigit()) {
            num.append(c)
        } else {
            val v = num.toString().toIntOrNull()
            num = StringBuilder()
            if (v != null) {
                when (c) {
                    'H' -> total += v * 60
                    'M' -> total += v
                    'S' -> total += v / 60
                }
            }
        }
    }
    return total.takeIf { it > 0 }
}

/** TEXT 值反转义：\\n / \\N → 换行，\\, → 逗号，\\; → 分号，\\\\ → 反斜杠。 */
fun unescapeIcsText(raw: String): String {
    if ('\\' !in raw) return raw
    val out = StringBuilder(raw.length)
    var i = 0
    while (i < raw.length) {
        val c = raw[i]
        if (c == '\\' && i + 1 < raw.length) {
            when (val next = raw[i + 1]) {
                'n', 'N' -> out.append('\n')
                ',', ';', '\\', ':' -> out.append(next)
                else -> {
                    out.append(c)
                    out.append(next)
                }
            }
            i += 2
        } else {
            out.append(c)
            i++
        }
    }
    return out.toString()
}

/** TEXT 值转义（RFC 5545 §3.3.11）：反斜杠、分号、逗号、换行。 */
fun escapeIcsText(raw: String): String {
    val out = StringBuilder(raw.length)
    for (c in raw) {
        when (c) {
            '\\' -> out.append("\\\\")
            ';' -> out.append("\\;")
            ',' -> out.append("\\,")
            '\n' -> out.append("\\n")
            '\r' -> {}
            else -> out.append(c)
        }
    }
    return out.toString()
}

/** 按 RFC 5545 折行（每行最多 75 字节，续行以单个空格开头）。 */
fun foldIcsLine(line: String, maxBytes: Int = 75): String {
    if (line.encodeToByteArray().size <= maxBytes) return line
    val out = StringBuilder(line.length + 16)
    var bytes = 0
    for (c in line) {
        val size = c.toString().encodeToByteArray().size
        if (bytes + size > maxBytes) {
            out.append("\r\n ")
            bytes = 1
        }
        out.append(c)
        bytes += size
    }
    return out.toString()
}

private fun unfoldIcs(text: String): List<String> {
    val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
    val out = ArrayList<String>()
    for (line in normalized.split('\n')) {
        if (line.isEmpty()) continue
        if ((line[0] == ' ' || line[0] == '\t') && out.isNotEmpty()) {
            out[out.lastIndex] = out.last() + line.substring(1)
        } else {
            out.add(line)
        }
    }
    return out
}

private fun parseContentLine(line: String): IcsProperty? {
    var inQuote = false
    var colon = -1
    for (i in line.indices) {
        val c = line[i]
        if (c == '"') {
            inQuote = !inQuote
        } else if (c == ':' && !inQuote) {
            colon = i
            break
        }
    }
    if (colon <= 0) return null
    val left = line.substring(0, colon)
    val value = line.substring(colon + 1)
    val parts = splitUnquoted(left, ';')
    val name = parts.firstOrNull()?.trim()?.uppercase() ?: return null
    if (name.isEmpty()) return null
    val params = LinkedHashMap<String, String>()
    for (part in parts.drop(1)) {
        val eq = part.indexOf('=')
        if (eq > 0) {
            params[part.substring(0, eq).trim().uppercase()] = part.substring(eq + 1).trim().trim('"')
        }
    }
    return IcsProperty(name, params, value)
}

private fun splitUnquoted(text: String, separator: Char): List<String> {
    val out = ArrayList<String>()
    val current = StringBuilder()
    var inQuote = false
    for (c in text) {
        when {
            c == '"' -> {
                inQuote = !inQuote
                current.append(c)
            }
            c == separator && !inQuote -> {
                out.add(current.toString())
                current.clear()
            }
            else -> current.append(c)
        }
    }
    out.add(current.toString())
    return out
}

private class ComponentBuilder(val name: String) {
    val props = ArrayList<IcsProperty>()
    val children = ArrayList<ComponentBuilder>()

    fun freeze(): IcsComponent = IcsComponent(name, props.toList(), children.map { it.freeze() })
}

private fun parseIcsComponents(text: String): List<IcsComponent> {
    val stack = ArrayList<ComponentBuilder>()
    val roots = ArrayList<ComponentBuilder>()
    for (line in unfoldIcs(text)) {
        val prop = parseContentLine(line) ?: continue
        when (prop.name) {
            "BEGIN" -> {
                val name = prop.value.trim().uppercase()
                val builder = ComponentBuilder(name)
                if (stack.isNotEmpty()) stack.last().children.add(builder) else roots.add(builder)
                stack.add(builder)
            }
            "END" -> if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
            else -> if (stack.isNotEmpty()) stack.last().props.add(prop)
        }
    }
    return roots.map { it.freeze() }
}

// ── 时区 ──

class VtzComponent(
    val dtStart: LocalDateTime,
    val offsetFrom: Int,
    val offsetTo: Int,
    val rrule: Map<String, String>,
)

class VtzRule(
    val tzid: String,
    val standard: VtzComponent?,
    val daylight: VtzComponent?,
) {
    /** 给定本地墙钟时间返回该时区的 UTC 偏移（分钟）。 */
    fun offsetMinutesAt(local: LocalDateTime): Int {
        val std = standard
        val dst = daylight
        if (std == null && dst == null) return 0
        if (dst == null) return std?.offsetTo ?: 0
        if (std == null) return dst.offsetTo
        val year = local.year
        val dstStart = annualOccurrence(dst, year)
        val dstEnd = annualOccurrence(std, year)
        if (dstStart == null || dstEnd == null) return std.offsetTo
        val inDst = if (dstStart < dstEnd) {
            local >= dstStart && local < dstEnd
        } else {
            // 南半球：DST 跨年
            local >= dstStart || local < dstEnd
        }
        return if (inDst) dst.offsetTo else std.offsetTo
    }

    private fun annualOccurrence(component: VtzComponent, year: Int): LocalDateTime? {
        val rule = component.rrule
        if (rule.isEmpty()) {
            return if (component.dtStart.year == year) component.dtStart else null
        }
        val month = rule["BYMONTH"]?.toIntOrNull() ?: component.dtStart.month.number
        val time = component.dtStart.time
        val byDay = rule["BYDAY"]
        if (byDay != null) {
            val weekDay = parseWeekDayCode(byDay.substringAfterLast(',')) ?: return null
            val ordinal = byDay.takeWhile { it == '-' || it == '+' || it.isDigit() }.toIntOrNull() ?: return null
            val date = nthWeekdayOfMonth(year, month, weekDay, ordinal) ?: return null
            return LocalDateTime(date, time)
        }
        return runCatching { LocalDateTime(LocalDate(year, month, component.dtStart.day), time) }.getOrNull()
    }
}

private fun parseVTimezones(root: IcsComponent): Map<String, VtzRule> {
    val out = LinkedHashMap<String, VtzRule>()
    for (tz in root.children.filter { it.name == "VTIMEZONE" }) {
        val tzid = tz.first("TZID")?.value?.trim()?.trim('"') ?: continue
        fun part(name: String): VtzComponent? {
            val comp = tz.child(name) ?: return null
            val dtStartText = comp.first("DTSTART")?.value?.trim() ?: return null
            val dtStart = parseBasicDateTime(dtStartText, allowUtcAsLocal = true) ?: return null
            return VtzComponent(
                dtStart = dtStart,
                offsetFrom = parseUtcOffset(comp.first("TZOFFSETFROM")?.value),
                offsetTo = parseUtcOffset(comp.first("TZOFFSETTO")?.value),
                rrule = parseRrule(comp.first("RRULE")?.value.orEmpty()),
            )
        }
        out[tzid] = VtzRule(tzid, part("STANDARD"), part("DAYLIGHT"))
    }
    return out
}

private fun parseUtcOffset(raw: String?): Int {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return 0
    val sign = if (text.startsWith("-")) -1 else 1
    val digits = text.removePrefix("+").removePrefix("-").replace(":", "")
    if (digits.length < 4) return 0
    val hours = digits.substring(0, 2).toIntOrNull() ?: return 0
    val minutes = digits.substring(2, 4).toIntOrNull() ?: 0
    return sign * (hours * 60 + minutes)
}

class IcsTimeResolver(private val vtimezones: Map<String, VtzRule>) {

    fun resolveProperty(prop: IcsProperty): IcsTimePoint? = resolve(prop.value, prop.params)

    fun resolve(rawValue: String, params: Map<String, String>): IcsTimePoint? {
        val raw = rawValue.trim()
        if (raw.isEmpty()) return null
        if ('T' !in raw) {
            val date = parseBasicDate(raw) ?: return null
            return IcsTimePoint(LocalDateTime(date, LocalTime(0, 0)), true)
        }
        val utc = raw.endsWith("Z", ignoreCase = true)
        val withoutZ = if (utc) raw.dropLast(1) else raw
        val local = parseBasicDateTime(withoutZ, allowUtcAsLocal = true) ?: return null
        val systemTz = TimeZone.currentSystemDefault()
        if (utc) {
            return IcsTimePoint(local.toInstant(TimeZone.UTC).toLocalDateTime(systemTz), false)
        }
        val tzid = params["TZID"]?.trim()?.trim('"')
        if (!tzid.isNullOrEmpty()) {
            val zone = resolveTimeZone(tzid)
            if (zone != null) {
                return IcsTimePoint(local.toInstant(zone).toLocalDateTime(systemTz), false)
            }
            val rule = vtimezones[tzid] ?: vtimezones[tzid.trimStart('/')]
            if (rule != null) {
                val offset = rule.offsetMinutesAt(local)
                return IcsTimePoint(shiftFromLocalOffset(local, offset), false)
            }
        }
        // 浮动时间：按设备本地墙钟时间理解
        return IcsTimePoint(local, false)
    }
}

private fun shiftFromLocalOffset(local: LocalDateTime, offsetMinutes: Int): LocalDateTime {
    val utcMillis = local.toInstant(TimeZone.UTC).toEpochMilliseconds() - offsetMinutes * 60_000L
    return localDateTimeAt(utcMillis)
}

private fun resolveTimeZone(tzid: String): TimeZone? {
    val cleaned = tzid.trim().trim('"')
    if (cleaned.isEmpty()) return null
    windowsTimeZoneMap[cleaned]?.let { mapped ->
        runCatching { TimeZone.of(mapped) }.getOrNull()?.let { return it }
    }
    val candidates = ArrayList<String>()
    candidates.add(cleaned)
    if (cleaned.startsWith("/")) {
        // 有的生产者写成 /freeassociation.sourceforge.net/Tzfile/Asia/Shanghai
        val trimmed = cleaned.trimStart('/')
        candidates.add(trimmed)
        val labels = trimmed.split('/')
        for (take in 2..labels.size.coerceAtMost(3)) {
            candidates.add(labels.takeLast(take).joinToString("/"))
        }
    }
    for (candidate in candidates) {
        val zone = runCatching { TimeZone.of(candidate) }.getOrNull()
        if (zone != null) return zone
    }
    return null
}

/** Windows 时区名 → IANA（Outlook/Exchange 系日历常见）。 */
private val windowsTimeZoneMap = mapOf(
    "China Standard Time" to "Asia/Shanghai",
    "Taipei Standard Time" to "Asia/Taipei",
    "Tokyo Standard Time" to "Asia/Tokyo",
    "Korea Standard Time" to "Asia/Seoul",
    "Singapore Standard Time" to "Asia/Singapore",
    "India Standard Time" to "Asia/Kolkata",
    "GMT Standard Time" to "Europe/London",
    "W. Europe Standard Time" to "Europe/Berlin",
    "Central Europe Standard Time" to "Europe/Budapest",
    "Romance Standard Time" to "Europe/Paris",
    "Russian Standard Time" to "Europe/Moscow",
    "Eastern Standard Time" to "America/New_York",
    "Central Standard Time" to "America/Chicago",
    "Mountain Standard Time" to "America/Denver",
    "Pacific Standard Time" to "America/Los_Angeles",
    "AUS Eastern Standard Time" to "Australia/Sydney",
    "UTC" to "UTC",
)

fun parseBasicDate(text: String): LocalDate? {
    val digits = text.filter { it.isDigit() }
    if (digits.length < 8) return null
    val year = digits.substring(0, 4).toIntOrNull() ?: return null
    val month = digits.substring(4, 6).toIntOrNull() ?: return null
    val day = digits.substring(6, 8).toIntOrNull() ?: return null
    return runCatching { LocalDate(year, month, day) }.getOrNull()
}

/** 解析 `yyyyMMddTHHmmss`（也接受 `HHmm` 与 25 小时 `240000` 之外的常规值）。 */
fun parseBasicDateTime(text: String, allowUtcAsLocal: Boolean = false): LocalDateTime? {
    val tIndex = text.indexOf('T')
    if (tIndex < 0) {
        val date = parseBasicDate(text) ?: return null
        return LocalDateTime(date, LocalTime(0, 0))
    }
    val date = parseBasicDate(text.substring(0, tIndex)) ?: return null
    val timeText = text.substring(tIndex + 1).filter { it.isDigit() }
    if (timeText.length < 4) return null
    val hour = timeText.substring(0, 2).toIntOrNull() ?: return null
    val minute = timeText.substring(2, 4).toIntOrNull() ?: return null
    val second = if (timeText.length >= 6) timeText.substring(4, 6).toIntOrNull() ?: 0 else 0
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val safeSecond = second.coerceIn(0, 59)
    return runCatching { LocalDateTime(date, LocalTime(safeHour, safeMinute, safeSecond)) }.getOrNull()
}

fun parseWeekDayCode(code: String): Int? = when (code.trim().uppercase().takeLast(2)) {
    "MO" -> 1
    "TU" -> 2
    "WE" -> 3
    "TH" -> 4
    "FR" -> 5
    "SA" -> 6
    "SU" -> 7
    else -> null
}

/** 取某月第 ordinal 个星期 weekDay（ordinal<0 表示倒数第几个）。 */
fun nthWeekdayOfMonth(year: Int, month: Int, weekDay: Int, ordinal: Int): LocalDate? {
    if (ordinal == 0) return null
    val first = runCatching { LocalDate(year, month, 1) }.getOrNull() ?: return null
    val daysInMonth = daysInMonth(year, month) ?: return null
    if (ordinal > 0) {
        val delta = (weekDay - first.dayOfWeek.isoDayNumberOf()) % 7
        val day = 1 + (if (delta < 0) delta + 7 else delta) + (ordinal - 1) * 7
        return if (day in 1..daysInMonth) runCatching { LocalDate(year, month, day) }.getOrNull() else null
    }
    val last = runCatching { LocalDate(year, month, daysInMonth) }.getOrNull() ?: return null
    var day = daysInMonth - ((last.dayOfWeek.isoDayNumberOf() - weekDay + 7) % 7)
    day -= (-ordinal - 1) * 7
    return if (day in 1..daysInMonth) runCatching { LocalDate(year, month, day) }.getOrNull() else null
}

private fun daysInMonth(year: Int, month: Int): Int? = runCatching {
    val next = if (month == 12) LocalDate(year + 1, 1, 1) else LocalDate(year, month + 1, 1)
    val first = LocalDate(year, month, 1)
    next.toEpochDays().toInt() - first.toEpochDays().toInt()
}.getOrNull()

private fun kotlinx.datetime.DayOfWeek.isoDayNumberOf(): Int = when (this) {
    kotlinx.datetime.DayOfWeek.MONDAY -> 1
    kotlinx.datetime.DayOfWeek.TUESDAY -> 2
    kotlinx.datetime.DayOfWeek.WEDNESDAY -> 3
    kotlinx.datetime.DayOfWeek.THURSDAY -> 4
    kotlinx.datetime.DayOfWeek.FRIDAY -> 5
    kotlinx.datetime.DayOfWeek.SATURDAY -> 6
    kotlinx.datetime.DayOfWeek.SUNDAY -> 7
}

// ── LOCATION 规范化解析（导入/导出共用，详见各函数注释） ──

/** LOCATION 解析结果：教室（地点）与教师。 */
data class IcsLocationParts(
    val classroom: String,
    val teacher: String,
)

/**
 * 统一的 ICS `LOCATION` 规范化约定（导入与导出共用）：
 *
 * 1. 标准格式：`地点｜教师`，也接受半角竖线 `地点 | 教师`（竖线两侧空白会被去掉）；
 * 2. 仅地点：`地点｜` → 仅教室，教师留空；
 * 3. 仅教师：`｜教师` / ` | 教师` → 教室留空；
 * 4. 仅填写一处时也必须保留分隔符；缺少分隔符无法判断归属，教室与教师都留空，不做空格猜测。
 */
fun parseIcsLocation(raw: String): IcsLocationParts {
    if (raw.isEmpty()) return IcsLocationParts("", "")
    val barIndex = raw.indexOfFirst { it == '｜' || it == '|' }
    if (barIndex < 0) return IcsLocationParts("", "")
    return IcsLocationParts(
        classroom = raw.substring(0, barIndex).trim(),
        teacher = raw.substring(barIndex + 1).trim(),
    )
}

/**
 * 按统一标准格式化 `LOCATION`（不可省略分隔符）：
 * - 地点与教师都有 → `地点｜教师`（全角竖线、不加多余空白/额外值）
 * - 仅地点 → `地点｜`
 * - 仅教师 → `｜教师`
 * - 都为空 → 空串（调用方不写 LOCATION 行）
 */
fun formatIcsLocation(classroom: String, teacher: String): String {
    val c = classroom.trim()
    val t = teacher.trim()
    return if (c.isEmpty() && t.isEmpty()) "" else "$c｜$t"
}

// ── IcsRecurrence: ICS 重复展开与地点/教师提取 ──

/** 单次日程（一条 VEVENT 展开后的某一次发生）。startMinute/endMinute 是相对当天 0 点的分钟数，跨午夜时 endMinute > 1440。 */
data class CalDavOccurrence(
    val uid: String,
    val summary: String,
    val classroom: String,
    val teacher: String,
    val date: LocalDate,
    val startMinute: Int,
    val endMinute: Int,
)

data class IcsExpandResult(
    val occurrences: List<CalDavOccurrence> = emptyList(),
    val skippedAllDay: Int = 0,
    val skippedCancelled: Int = 0,
    val skippedUnsupported: Int = 0,
    val skippedInvalid: Int = 0,
    val truncated: Boolean = false,
)

private const val MAX_OCCURRENCES = 2000
private const val MAX_SERIES_DAYS = 5000
private const val MAX_EVENT_MINUTES = 18 * 60

/**
 * 把多条 VEVENT 展开为窗口内单次日程：
 * 按 UID 归组（master + RECURRENCE-ID 覆盖），支持 WEEKLY/DAILY、INTERVAL、BYDAY、COUNT、UNTIL、EXDATE、RDATE。
 * 全天事件与不支持的重复规则跳过并计数，不静默丢数据。
 */
fun expandIcsEvents(
    events: List<IcsEvent>,
    windowStart: LocalDate,
    windowEnd: LocalDate,
    maxOccurrences: Int = MAX_OCCURRENCES,
): IcsExpandResult {
    var skippedAllDay = 0
    var skippedCancelled = 0
    var skippedUnsupported = 0
    var skippedInvalid = 0
    var truncated = false
    val output = LinkedHashSet<CalDavOccurrence>()

    val timed = ArrayList<IcsEvent>()
    for (event in events) {
        if (event.isAllDay || event.dtStart?.isDateOnly == true) {
            skippedAllDay++
        } else {
            timed.add(event)
        }
    }

    val groups = LinkedHashMap<String, MutableList<IcsEvent>>()
    timed.forEachIndexed { index, event ->
        val key = event.uid.ifEmpty { "__no_uid_$index" }
        groups.getOrPut(key) { ArrayList() }.add(event)
    }

    fun emit(seed: LocalDateTime, event: IcsEvent, master: IcsEvent?) {
        if (output.size >= maxOccurrences) {
            truncated = true
            return
        }
        val date = seed.date
        if (date < windowStart || date > windowEnd) return
        val duration = event.durationMinutes ?: master?.durationMinutes ?: run {
            skippedInvalid++
            return
        }
        if (duration <= 0 || duration > MAX_EVENT_MINUTES) {
            skippedInvalid++
            return
        }
        val startMinute = seed.hour * 60 + seed.minute
        val endMinute = startMinute + duration
        if (endMinute <= startMinute) {
            skippedInvalid++
            return
        }
        val summary = event.summary.ifBlank { master?.summary.orEmpty() }.trim()
        if (summary.isEmpty()) {
            skippedInvalid++
            return
        }
        // 统一 LOCATION 规范：支持「地点｜教师」「地点 | 教师」，单侧留空也必须保留分隔符（见 IcsParser.kt 的 parseIcsLocation）
        val rawLocation = event.location.ifBlank { master?.location.orEmpty() }
        val locationParts = parseIcsLocation(rawLocation)
        val classroom = locationParts.classroom.trim()
        val teacher = locationParts.teacher.ifBlank {
            extractTeacher(event.description).ifBlank { extractTeacher(master?.description.orEmpty()) }
        }.trim()
        output.add(
            CalDavOccurrence(
                uid = event.uid.ifEmpty { master?.uid.orEmpty() },
                summary = summary,
                classroom = classroom,
                teacher = teacher,
                date = date,
                startMinute = startMinute,
                endMinute = endMinute,
            ),
        )
    }

    for ((_, group) in groups) {
        val masters = group.filter { it.recurrenceId == null }
        val overrides = group.filter { it.recurrenceId != null }
        val master = masters.maxByOrNull { it.sequence }

        if (master == null) {
            // 只有覆盖实例（孤儿 RECURRENCE-ID）：各自按独立事件处理
            for (event in overrides) {
                if (event.status == "CANCELLED") {
                    skippedCancelled++
                    continue
                }
                val start = event.dtStart?.takeIf { !it.isDateOnly }?.local ?: continue
                emit(start, event, null)
            }
            continue
        }

        if (master.status == "CANCELLED") {
            skippedCancelled++
            for (event in overrides) {
                if (event.status == "CANCELLED") continue
                val start = event.dtStart?.takeIf { !it.isDateOnly }?.local ?: continue
                emit(start, event, master)
            }
            continue
        }

        val startPoint = master.dtStart ?: run {
            skippedInvalid++
            continue
        }
        val seeds = ArrayList<LocalDateTime>()
        val hasRecurrence = master.rrule.isNotEmpty() || master.rdates.isNotEmpty()
        if (!hasRecurrence) {
            seeds.add(startPoint.local)
        } else {
            val expansion = expandSeries(master, windowStart, windowEnd)
            if (!expansion.supported) {
                skippedUnsupported++
                continue
            }
            seeds.addAll(expansion.starts)
            for (rd in master.rdates) {
                if (!rd.isDateOnly && rd.local.date in windowStart..windowEnd) seeds.add(rd.local)
            }
        }

        // EXDATE 剔除（日期型 EXDATE 匹配当天所有时刻）
        val working = seeds.filter { seed ->
            master.exdates.none { ex -> matchesExdate(seed, ex) }
        }.toMutableList()

        // RECURRENCE-ID 覆盖：替换原实例（改期/改教室/取消）；覆盖项自己的 SUMMARY/地点/描述/时长优先
        val overrideBySeed = HashMap<LocalDateTime, IcsEvent>()
        for (override in overrides) {
            val rid = override.recurrenceId ?: continue
            working.removeAll { seed -> matchesRecurrenceId(seed, rid) }
            if (override.status == "CANCELLED") {
                skippedCancelled++
                continue
            }
            val newStart = override.dtStart?.takeIf { !it.isDateOnly }?.local ?: continue
            working.add(newStart)
            overrideBySeed[newStart] = override
        }

        working.sort()
        for (seed in working) emit(seed, overrideBySeed[seed] ?: master, master)
        if (output.size >= maxOccurrences) {
            truncated = true
            break
        }
    }

    val sorted = output.sortedWith(compareBy<CalDavOccurrence> { it.date }.thenBy { it.startMinute }.thenBy { it.summary })
    return IcsExpandResult(
        occurrences = sorted,
        skippedAllDay = skippedAllDay,
        skippedCancelled = skippedCancelled,
        skippedUnsupported = skippedUnsupported,
        skippedInvalid = skippedInvalid,
        truncated = truncated || output.size >= maxOccurrences,
    )
}

private fun matchesExdate(seed: LocalDateTime, ex: IcsTimePoint): Boolean {
    if (seed.date != ex.local.date) return false
    if (ex.isDateOnly) return true
    return seed.hour * 60 + seed.minute == ex.local.hour * 60 + ex.local.minute
}

private fun matchesRecurrenceId(seed: LocalDateTime, rid: IcsTimePoint): Boolean {
    if (seed.date != rid.local.date) return false
    if (rid.isDateOnly) return true
    return seed.hour * 60 + seed.minute == rid.local.hour * 60 + rid.local.minute
}

private class SeriesExpansion(val starts: List<LocalDateTime>, val supported: Boolean)

private fun expandSeries(event: IcsEvent, windowStart: LocalDate, windowEnd: LocalDate): SeriesExpansion {
    val start = event.dtStart?.local ?: return SeriesExpansion(emptyList(), supported = false)
    val rule = event.rrule
    if (rule.isEmpty()) return SeriesExpansion(listOf(start), supported = true)
    val freq = rule["FREQ"]
    val interval = (rule["INTERVAL"]?.toIntOrNull() ?: 1).coerceAtLeast(1)
    val count = rule["COUNT"]?.toIntOrNull()?.takeIf { it > 0 }
    val until = parseUntil(rule["UNTIL"])
    val out = ArrayList<LocalDateTime>()

    when (freq) {
        "WEEKLY" -> {
            val byDays = rule["BYDAY"]?.split(',')?.mapNotNull { parseWeekDayCode(it) }?.distinct().orEmpty()
                .ifEmpty { listOf(start.dayOfWeek.isoDayNumber) }
            val startMonday = mondayOf(start.date)
            var day = start.date
            var emitted = 0
            var steps = 0
            while (day <= windowEnd) {
                if (++steps > MAX_SERIES_DAYS) return SeriesExpansion(out, supported = false)
                if (day.dayOfWeek.isoDayNumber in byDays) {
                    val weekIndex = weeksBetween(startMonday, mondayOf(day))
                    if (weekIndex >= 0 && weekIndex % interval == 0) {
                        val occurrence = LocalDateTime(day, start.time)
                        if (until != null && occurrence > until) break
                        emitted++
                        if (count != null && emitted > count) break
                        if (day >= windowStart) out.add(occurrence)
                        if (count != null && emitted >= count) break
                    }
                }
                day = day.plusDays(1)
            }
        }
        "DAILY" -> {
            val totalDays = start.date.daysUntilInt(windowEnd).coerceAtLeast(0)
            if (totalDays > MAX_SERIES_DAYS) return SeriesExpansion(out, supported = false)
            var emitted = 0
            var offset = 0L
            while (true) {
                val day = start.date.plusDays(offset)
                if (day > windowEnd) break
                if (offset % interval == 0L) {
                    val occurrence = LocalDateTime(day, start.time)
                    if (until != null && occurrence > until) break
                    emitted++
                    if (count != null && emitted > count) break
                    if (day >= windowStart) out.add(occurrence)
                    if (count != null && emitted >= count) break
                }
                offset += 1
            }
        }
        else -> return SeriesExpansion(emptyList(), supported = false)
    }
    return SeriesExpansion(out, supported = true)
}

private fun LocalDate.daysUntilInt(other: LocalDate): Int = (other.toEpochDays() - toEpochDays()).toInt()

private fun parseUntil(raw: String?): LocalDateTime? {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return null
    if ('T' !in text) {
        val date = parseBasicDate(text) ?: return null
        return LocalDateTime(date, kotlinx.datetime.LocalTime(23, 59, 59))
    }
    val utc = text.endsWith("Z", ignoreCase = true)
    val base = parseBasicDateTime(if (utc) text.dropLast(1) else text) ?: return null
    return if (utc) base.toInstant(TimeZone.UTC).toLocalDateTime(TimeZone.currentSystemDefault()) else base
}

fun mondayOf(date: LocalDate): LocalDate = date.minusDays((date.dayOfWeek.isoDayNumber - 1).toLong())

/** 从 DESCRIPTION 中找「教师：xxx / 老师: xxx」一行；找不到返回空串（不猜）。 */
fun extractTeacher(description: String): String {
    if (description.isBlank()) return ""
    val labels = listOf("授课教师", "任课教师", "教师", "老师")
    for (line in description.split('\n')) {
        val trimmed = line.trim()
        for (label in labels) {
            for (sep in listOf("：", ":")) {
                val prefix = label + sep
                if (trimmed.startsWith(prefix)) {
                    return trimmed.removePrefix(prefix).trim().take(20)
                }
            }
        }
    }
    return ""
}
