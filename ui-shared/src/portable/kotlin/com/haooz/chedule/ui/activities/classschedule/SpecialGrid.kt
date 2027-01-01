package com.haooz.chedule.ui.activities.classschedule

import com.haooz.chedule.data.model.SpecialBlock
import kotlin.math.roundToInt

/** 特殊时间块在整列时间轴上的位置（单位 dp）。 */
data class SpecialGridBand(
    val top: Float,
    val height: Float,
    val name: String,
    val startTime: String,
    val endTime: String,
    val blockId: Long = 0L,
)

/** 虚拟行类别：表前越界（-）、午休、晚休、表后越界（+）。 */
enum class VirtualRowKind { BEFORE, LUNCH, DINNER, AFTER }

/**
 * 虚拟行：自定义时间课/日程压到午休、晚休或越出首末节时，按交集时长撑开的一行。
 * 只是 UI 示意，没有节次号；有虚拟行的休段不再画分界带。
 */
data class VirtualGridRow(
    val kind: VirtualRowKind,
    val startMinute: Int,
    val endMinute: Int,
    val top: Float,
    val height: Float,
)

/** 只有空休段才有分界带。绘制与网格线都直接使用这里预留的范围。 */
data class GridDivider(val kind: VirtualRowKind, val top: Float, val height: Float)

/** 可定位课程的时间区间。特殊横带独占空间，不接收调课落点。 */
data class GridTimeRow(val start: Int, val end: Int, val top: Float, val bottom: Float) {
    fun yAt(minute: Int): Float = top + (bottom - top) * ((minute - start).toFloat() / (end - start))
}

/** 课表纵向几何；长度单位均为 dp，[sectionTop] 的键是全局节次号 1..n。 */
data class SpecialGridLayout(
    val totalHeight: Float,
    val sectionTop: Map<Int, Float>,
    val dividers: List<GridDivider>,
    val specialBands: List<SpecialGridBand>,
    val virtualRows: List<VirtualGridRow>,
    val timeRows: List<GridTimeRow>,
) {
    fun minuteAt(y: Float): Int? {
        if (y < 0f || specialBands.any { y >= it.top && y < it.top + it.height }) return null
        val row = timeRows.firstOrNull { y >= it.top && y < it.bottom }
            ?: return timeRows.lastOrNull()?.takeIf { y >= it.bottom }?.end
        return row.start + ((row.end - row.start) * (y - row.top) / (row.bottom - row.top)).roundToInt()
    }

    // 横带两侧可能是同一分钟。开课取下行顶，结课取上行底，不能把同分钟锚点去重。
    fun yAt(minute: Int, ending: Boolean = false): Float {
        var previous: GridTimeRow? = null
        for (row in timeRows) {
            if (minute < row.start) {
                if (previous == null) {
                    return if (specialBands.any { it.top < row.top }) row.top else row.yAt(minute).coerceAtLeast(0f)
                }
                // 部分落在特殊横带里的卡，起止边贴到可见行，避免卡面和吸附中心落入横带。
                if (specialBands.any { it.top >= previous.bottom && it.top < row.top }) {
                    return if (ending) previous.bottom else row.top
                }
                if (minute == previous.end) return previous.bottom
                val fraction = (minute - previous.end).toFloat() / (row.start - previous.end)
                return previous.bottom + (row.top - previous.bottom) * fraction
            }
            if (minute < row.end || (ending && minute == row.end)) return row.yAt(minute)
            previous = row
        }
        val last = previous ?: return 0f
        return if (specialBands.any { it.top >= last.bottom }) last.bottom else last.yAt(minute).coerceAtMost(totalHeight)
    }

    fun customTimeVerticalSpanDp(startMinute: Int, endMinute: Int): Pair<Float, Float>? {
        if (timeRows.isEmpty() || startMinute < 0 || endMinute < 0 || startMinute == endMinute) return null
        val top = yAt(startMinute)
        val end = if (endMinute < startMinute) 24 * 60 else endMinute.coerceAtMost(24 * 60)
        val bottom = yAt(end, ending = true)
        return top to (bottom - top).coerceAtLeast(0f)
    }
}

internal const val BREAK_DIVIDER_HEIGHT_DP = 24
private const val MIN_ROW_HEIGHT_DP = 32f

/** "HH:mm" → 当日分钟数；无法解析返回 -1。 */
internal fun parseClockMinutes(time: String?): Int {
    if (time.isNullOrBlank()) return -1
    val parts = time.split(":")
    if (parts.size != 2) return -1
    val hour = parts[0].toIntOrNull() ?: return -1
    val minute = parts[1].toIntOrNull() ?: return -1
    return hour * 60 + minute
}

private data class TimedBlock(val block: SpecialBlock, val start: Int, val end: Int)

/** 按节次间隙统一排版。表前、休段、表后可以插入虚拟行，普通课间只排特殊横带。 */
fun computeSpecialGridLayout(
    morningSections: Int,
    afternoonSections: Int,
    eveningSections: Int,
    specialBlocks: List<SpecialBlock>,
    sectionTimes: Map<Int, String>,
    cardHeightPerSection: Float,
    dividerGap: Int,
    /** 本页可见课程/日程的时间区间（分钟，跨午夜已归一到 24:00）；节次课跨休段时同样撑开虚拟行。 */
    timeRanges: List<Pair<Int, Int>> = emptyList(),
): SpecialGridLayout {
    val totalSections = morningSections + afternoonSections + eveningSections
    val sections = (1..totalSections).mapNotNull { section ->
        val parts = sectionTimes[section]?.split("-") ?: return@mapNotNull null
        if (parts.size != 2) return@mapNotNull null
        val start = parseClockMinutes(parts[0].trim())
        val end = parseClockMinutes(parts[1].trim())
        if (start < 0 || end < 0 || start == end) return@mapNotNull null
        section to (start to if (end < start) end + 24 * 60 else end)
    }.toMap()
    val first = sections.values.firstOrNull()
    val last = sections.values.lastOrNull()
    val refMinutes = first?.let { it.second - it.first } ?: 45
    fun rowHeight(minutes: Int) = maxOf(MIN_ROW_HEIGHT_DP, minutes * (cardHeightPerSection / refMinutes))

    val ranges = timeRanges.mapNotNull { [s, e] ->
        if (s < 0 || e < 0 || s == e) null else s to if (e < s) 24 * 60 else e
    }
    // 直接按分钟锚定，关闭分界线后同一课间的不同时间也不会塌成同一个 y。
    val blocks = specialBlocks.map {
        TimedBlock(it, parseClockMinutes(it.startTime), parseClockMinutes(it.endTime))
    }.sortedWith(compareBy({ it.start }, { it.end }))
    val blocksAfter = blocks.groupBy { band ->
        if (sections.isEmpty()) 0
        else sections.entries.firstOrNull { band.start < it.value.second }?.key?.minus(1) ?: totalSections
    }

    val sectionTop = mutableMapOf<Int, Float>()
    val bands = mutableListOf<SpecialGridBand>()
    val virtualRows = mutableListOf<VirtualGridRow>()
    val dividers = mutableListOf<GridDivider>()
    val timeRows = mutableListOf<GridTimeRow>()
    var y = 0f
    var coveredUntil = 0

    @Suppress("USELESS_ELVIS", "SENSELESS_COMPARISON")
    fun placeBand(band: TimedBlock) {
        coveredUntil = maxOf(coveredUntil, band.end)
        val block = band.block
        val height = rowHeight(band.end - band.start)
        // Gson 旁路可能留下 null 字段
        bands.add(
            SpecialGridBand(
                top = y,
                height = height,
                name = block.name ?: "",
                startTime = block.startTime ?: "08:00",
                endTime = block.endTime ?: "08:40",
                blockId = block.id,
            )
        )
        y += height
    }

    fun placeVirtual(kind: VirtualRowKind, start: Int, end: Int, occupied: Boolean = false) {
        if (end <= start) return
        var lo = end
        var hi = start
        for ([s, e] in ranges) {
            // 跨过横带的卡不重复撑高。完全落入横带的独立课程仍需自己的可点击行。
            if (occupied && (s < start || e > end)) continue
            if (s < end && e > start) {
                lo = minOf(lo, maxOf(s, start))
                hi = maxOf(hi, minOf(e, end))
            }
        }
        if (lo >= hi) return
        if (!occupied && kind == VirtualRowKind.BEFORE) hi = end
        if (!occupied && kind == VirtualRowKind.AFTER) lo = start
        val height = rowHeight(hi - lo)
        virtualRows.add(VirtualGridRow(kind, lo, hi, y, height))
        timeRows.add(GridTimeRow(lo, hi, y, y + height))
        y += height
    }

    fun placeGap(after: Int) {
        val pending = blocksAfter[after].orEmpty()
        val kind = when {
            after == 0 -> VirtualRowKind.BEFORE
            after == totalSections -> VirtualRowKind.AFTER
            after == morningSections -> VirtualRowKind.LUNCH
            after == morningSections + afternoonSections -> VirtualRowKind.DINNER
            else -> null
        }
        if (kind == null) {
            pending.forEach(::placeBand)
            return
        }

        val start = when (kind) {
            VirtualRowKind.BEFORE -> 0
            VirtualRowKind.AFTER -> last?.second
            else -> sections[after]?.second
        }
        val end = when (kind) {
            VirtualRowKind.BEFORE -> first?.first
            VirtualRowKind.AFTER -> 24 * 60
            else -> sections[after + 1]?.first
        }
        val isBreak = kind == VirtualRowKind.LUNCH || kind == VirtualRowKind.DINNER
        var index = 0
        val gapTop = y
        var overlapsPrevious = false
        if (start != null && end != null && start < end) {
            // 从上一节延伸过来的特殊课已在前面排过，仍要从本段扣除它占用的时间。
            var from: Int = start
            var until = coveredUntil.coerceIn(start, end)
            overlapsPrevious = until > start
            while (index < pending.size && pending[index].start < end) {
                val band = pending[index++]
                if (band.start > until) {
                    placeVirtual(kind, from, until, occupied = true)
                    placeVirtual(kind, until, band.start)
                    from = band.start
                }
                // 重叠横带逐条画，时间取并集，避免虚拟行重复扣除。
                placeBand(band)
                until = coveredUntil.coerceIn(from, end)
            }
            placeVirtual(kind, from, until, occupied = true)
            placeVirtual(kind, until, end)
        }
        // 下一节内开始的特殊课锚在该节之前，不应误吞上一段的分界线。
        if (isBreak && dividerGap > 0 && !overlapsPrevious && gapTop == y) {
            dividers.add(GridDivider(kind, y, dividerGap.toFloat()))
            if (start != null && end != null && start < end) {
                timeRows.add(GridTimeRow(start, end, y, y + dividerGap))
            }
            y += dividerGap
        }
        while (index < pending.size) placeBand(pending[index++])
    }

    placeGap(0)
    for (section in 1..totalSections) {
        sectionTop[section] = y
        sections[section]?.let { [start, end] ->
            timeRows.add(GridTimeRow(start, end, y, y + cardHeightPerSection))
        }
        y += cardHeightPerSection
        placeGap(section)
    }
    return SpecialGridLayout(y, sectionTop, dividers, bands, virtualRows, timeRows)
}
