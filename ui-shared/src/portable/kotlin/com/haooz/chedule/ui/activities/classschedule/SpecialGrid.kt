package com.haooz.chedule.ui.activities.classschedule

import com.haooz.chedule.data.model.SpecialBlock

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

/** 课表纵向几何；长度单位均为 dp，[sectionTop] 的键是全局节次号 1..n。 */
data class SpecialGridLayout(
    val totalHeight: Float,
    val sectionTop: Map<Int, Float>,
    val dividerY: List<Float>,
    val specialBands: List<SpecialGridBand>,
    val virtualRows: List<VirtualGridRow> = emptyList(),
)

/** 极短特殊块的最小可见高度。 */
private const val MIN_SPECIAL_HEIGHT_DP = 32f

/** 虚拟行最小可见高度：左侧要放下名称与起止时间，太矮会挤成一团。 */
private const val MIN_VIRTUAL_ROW_HEIGHT_DP = 32f

/** "HH:mm" → 当日分钟数；无法解析返回 -1。 */
internal fun parseClockMinutes(time: String?): Int {
    if (time.isNullOrBlank()) return -1
    val parts = time.split(":")
    if (parts.size != 2) return -1
    val hour = parts[0].toIntOrNull() ?: return -1
    val minute = parts[1].toIntOrNull() ?: return -1
    return hour * 60 + minute
}

private data class SectionTime(val start: Int, val end: Int, val section: Int)

/**
 * 把「节次 + 特殊时间块」压成一份纵向几何。
 *
 * 节次默认按固定高度排列，特殊块按起止时间插值成浮层并挤占下方节次。块锚定在
 * 「它压到的第一个节次之前」，保证块永远落在节次边界上、不会盖住课程卡。
 */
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
    val dividerAfter = setOf(morningSections, morningSections + afternoonSections)

    val originalTop = HashMap<Int, Float>(totalSections)
    var cursor = 0f
    for (section in 1..totalSections) {
        originalTop[section] = cursor
        cursor += cardHeightPerSection
        if (section in dividerAfter) cursor += dividerGap
    }

    val sectionTimesOrdered = buildList {
        for (section in 1..totalSections) {
            val raw = sectionTimes[section] ?: continue
            val parts = raw.split("-")
            if (parts.size != 2) continue
            val start = parseClockMinutes(parts[0])
            val end = parseClockMinutes(parts[1])
            if (start >= 0 && end >= 0) add(SectionTime(start, end, section))
        }
    }

    // 高度按真实时长换算，避免被午/晚休空隙压缩；虚拟行与特殊块共用这一比例
    val refCardMinutes = sectionTimesOrdered.firstOrNull()
        ?.let { (it.end - it.start).coerceAtLeast(1) } ?: 45

    // ── 虚拟行：取课程区间与休段/越界区的交集，多门课并成一行（最早开始～最晚结束） ──
    val lunchGapAfter = morningSections.takeIf { it in 1 until totalSections }
    val dinnerGapAfter = (morningSections + afternoonSections).takeIf {
        afternoonSections > 0 && it in 1 until totalSections && it != lunchGapAfter
    }
    fun gapWindow(after: Int?): Pair<Int, Int>? {
        if (after == null) return null
        val end = sectionTimesOrdered.firstOrNull { it.section == after }?.end ?: return null
        val start = sectionTimesOrdered.firstOrNull { it.section == after + 1 }?.start ?: return null
        return if (start > end) end to start else null
    }
    val ranges = timeRanges.mapNotNull { [s, e] ->
        if (s < 0 || e < 0 || s == e) null else s to if (e < s) 24 * 60 else e
    }
    fun rowHeight(minutes: Int): Float =
        maxOf(minutes * (cardHeightPerSection / refCardMinutes), MIN_VIRTUAL_ROW_HEIGHT_DP)
    fun breakRow(kind: VirtualRowKind, window: Pair<Int, Int>?): VirtualGridRow? {
        window ?: return null
        var lo = Int.MAX_VALUE
        var hi = Int.MIN_VALUE
        for ([s, e] in ranges) {
            val a = maxOf(s, window.first)
            val b = minOf(e, window.second)
            if (a < b) {
                lo = minOf(lo, a)
                hi = maxOf(hi, b)
            }
        }
        if (lo >= hi) return null
        return VirtualGridRow(kind, lo, hi, 0f, rowHeight(hi - lo))
    }
    val lunchRow = breakRow(VirtualRowKind.LUNCH, gapWindow(lunchGapAfter))
    val dinnerRow = breakRow(VirtualRowKind.DINNER, gapWindow(dinnerGapAfter))
    val firstStart = sectionTimesOrdered.firstOrNull()?.start
    val lastEnd = sectionTimesOrdered.lastOrNull()?.end
    val beforeRow = firstStart?.let { first ->
        val minStart = ranges.filter { it.first < first }.minOfOrNull { it.first }
        if (minStart != null) VirtualGridRow(VirtualRowKind.BEFORE, minStart, first, 0f, rowHeight(first - minStart)) else null
    }
    val afterRow = lastEnd?.let { last ->
        val maxEnd = ranges.filter { it.second > last }.maxOfOrNull { it.second }
        if (maxEnd != null) VirtualGridRow(VirtualRowKind.AFTER, last, maxEnd, 0f, rowHeight(maxEnd - last)) else null
    }

    // 节次起止点即时间锚点：节间与两端按边缘斜率延伸，课间时长也成比例。
    val anchors = buildList {
        sectionTimesOrdered.forEach { info ->
            val top = originalTop[info.section] ?: 0f
            add(info.start to top)
            add(info.end to top + cardHeightPerSection)
        }
    }.sortedBy { it.first }.fold(mutableListOf<Pair<Int, Float>>()) { unique, anchor ->
        // 连续节次 end == 下节 start，去重避免零宽插值区间
        if (unique.isEmpty() || unique.last().first != anchor.first) unique.add(anchor)
        unique
    }

    fun timeToY(minutes: Int): Float {
        if (anchors.isEmpty()) return 0f
        if (minutes <= anchors.first().first) {
            val a0 = anchors[0]
            val a1 = anchors.getOrElse(1) { a0 }
            val rate = if (a1.first > a0.first) (a1.second - a0.second) / (a1.first - a0.first) else 0f
            return a0.second + (minutes - a0.first) * rate
        }
        if (minutes >= anchors.last().first) {
            val a1 = anchors.last()
            val a0 = anchors.getOrElse(anchors.lastIndex - 1) { a1 }
            val rate = if (a1.first > a0.first) (a1.second - a0.second) / (a1.first - a0.first) else 0f
            return a1.second + (minutes - a1.first) * rate
        }
        for (i in 1..anchors.lastIndex) {
            if (minutes <= anchors[i].first) {
                val a0 = anchors[i - 1]
                val a1 = anchors[i]
                val span = a1.first - a0.first
                val t = if (span > 0) (minutes - a0.first).toFloat() / span else 0f
                return a0.second + (a1.second - a0.second) * t
            }
        }
        return anchors.last().second
    }

    // 块顶落在第 g 节区间内就锚到 g；晚于最后一节则贴表底依次堆叠
    fun anchorSectionOf(rawTop: Float): Int {
        for (section in 1..totalSections) {
            if (rawTop < (originalTop[section] ?: 0f) + cardHeightPerSection) return section
        }
        return totalSections + 1
    }

    data class Band(val rawIndex: Int, val anchorSection: Int, val rawTop: Float, val height: Float)

    val sortedBands = specialBlocks.mapIndexed { index, block ->
        val start = parseClockMinutes(block.startTime)
        val end = parseClockMinutes(block.endTime)
        val rawTop = timeToY(start)
        val rawHeight = if (end > start) {
            (end - start) * (cardHeightPerSection / refCardMinutes)
        } else {
            0f
        }
        Band(index, anchorSectionOf(rawTop), rawTop, maxOf(rawHeight, MIN_SPECIAL_HEIGHT_DP))
    }.sortedBy { it.rawTop }

    val sectionTop = HashMap<Int, Float>(totalSections)
    val bandTop = HashMap<Int, Float>(sortedBands.size)
    // 表前越界行置顶；休段被虚拟行撑开时取代原来的分界缝
    var y = beforeRow?.height ?: 0f
    var lunchTop = 0f
    var dinnerTop = 0f
    for (section in 1..totalSections) {
        sortedBands.forEach { band ->
            if (band.anchorSection != section) return@forEach
            bandTop[band.rawIndex] = y
            y += band.height
        }
        sectionTop[section] = y
        y += cardHeightPerSection
        if (section in dividerAfter) {
            when (section) {
                lunchGapAfter -> if (lunchRow != null) {
                    lunchTop = y
                    y += lunchRow.height
                } else {
                    y += dividerGap
                }
                dinnerGapAfter -> if (dinnerRow != null) {
                    dinnerTop = y
                    y += dinnerRow.height
                } else {
                    y += dividerGap
                }
                else -> y += dividerGap
            }
        }
    }
    // 最后一节后已补过分界缝时退回一道，避免表底悬空（虚拟行要求有后续节次，末节缝必为 dividerGap）
    val baseTotal = if (totalSections > 0 && totalSections in dividerAfter) y - dividerGap else y
    var tailY = baseTotal
    val afterTop = tailY
    if (afterRow != null) tailY += afterRow.height
    sortedBands.forEach { band ->
        if (band.anchorSection != totalSections + 1) return@forEach
        bandTop[band.rawIndex] = tailY
        tailY += band.height
    }

    val dividers = dividerAfter.map { section -> (sectionTop[section] ?: 0f) + cardHeightPerSection }

    @Suppress("USELESS_ELVIS", "SENSELESS_COMPARISON")
    val specialBands = sortedBands.map { band ->
        val block = specialBlocks[band.rawIndex]
        // Gson 旁路可能留下 null 字段
        SpecialGridBand(
            top = (bandTop[band.rawIndex] ?: 0f).coerceAtLeast(0f),
            height = band.height,
            name = block.name ?: "",
            startTime = block.startTime ?: "08:00",
            endTime = block.endTime ?: "08:40",
            blockId = block.id,
        )
    }

    val bandBottom = specialBands.maxOfOrNull { it.top + it.height } ?: 0f
    return SpecialGridLayout(
        totalHeight = maxOf(tailY, bandBottom),
        sectionTop = sectionTop,
        dividerY = dividers,
        specialBands = specialBands,
        virtualRows = listOfNotNull(
            beforeRow?.copy(top = 0f),
            lunchRow?.copy(top = lunchTop),
            dinnerRow?.copy(top = dinnerTop),
            afterRow?.copy(top = afterTop),
        ),
    )
}
