package com.haooz.chedule.data.holiday

import com.haooz.chedule.data.model.Course
import kotlinx.datetime.LocalDate

// 节假日条目纯数据类型，查询逻辑见 [HolidayEntries]。
// 落盘 JSON（holiday_settings / entries_{年}）是持久化格式，键名/字段名须保持兼容。

/** 节假日与调休数据。假期跳过提醒，调休按配置的课表周次和星期调度。 */
data class HolidayEntry(
    val date: String,
    val endDate: String = "",
    val name: String,
    val type: Int,
    /** 调休所补课的绝对日期（yyyy-MM-dd，空=未配置）；周次随课表变化，以此为准。 */
    val followDate: String = "",
    /** 旧格式字段：1.6.8 的启动迁移已把映射换算成 [followDate]，本版本不再读取。 */
    val followWeek: Int = -1,
    /** 旧格式字段：同上。 */
    val followWeekday: Int = -1,
    val custom: Boolean = false,
) {
    companion object {
        /** 假期 */
        const val TYPE_HOLIDAY = 0

        /** 调休工作日 */
        const val TYPE_WORKSWAP = 1
    }

    fun matches(target: String): Boolean {
        val targetDate = runCatching { LocalDate.parse(target) }.getOrNull() ?: return false
        val startDate = runCatching { LocalDate.parse(date) }.getOrNull() ?: return false
        val lastDate = if (endDate.isBlank()) {
            startDate
        } else {
            runCatching { LocalDate.parse(endDate) }.getOrNull() ?: return false
        }
        return targetDate >= startDate && targetDate <= lastDate
    }

    /** 调休跟随的绝对日期；未配置/格式坏 → null */
    fun followLocalDate(): LocalDate? =
        followDate.takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    /** 是否已配好跟随日期 */
    fun hasFollowMapping(): Boolean = followLocalDate() != null
}

/**
 * 假期条目的**纯查询**逻辑：给定条目集合 → 查某天的条目，不碰任何存储或平台 API。
 */
object HolidayEntries {
    fun entriesForDate(entriesByYear: Map<Int, List<HolidayEntry>>, date: LocalDate): List<HolidayEntry> {
        val storageYearPriority = buildList {
            add(date.year)
            add(date.year - 1)
            addAll(entriesByYear.keys.filter { it < date.year - 1 }.sortedDescending())
        }.distinct()

        val yearRank = storageYearPriority.withIndex().associate { it.value to it.index }
        return storageYearPriority.flatMap { year ->
            entriesByYear[year].orEmpty()
                .filter { it.matches(date.toString()) }
                .map { year to it }
        }.sortedWith(
            compareByDescending<Pair<Int, HolidayEntry>> { it.second.custom }
                .thenBy { yearRank.getValue(it.first) }
        ).map { it.second }
    }

    /**
     * 为只能线性扫描取首条命中的弱算力端（手表）挑出可下发条目，返回顺序即优先级。
     * 按 [entriesForDate] 的优先级排序并剔除被完全遮住的条目，使对端首条与手机端一致。
     * @param today 年份优先级锚点，与手机端口径一致。
     * @param windowFirst/windowLast 只下发与该窗口有交集的条目，挡掉历史存量。
     */
    fun forFlatPush(
        entriesByYear: Map<Int, List<HolidayEntry>>,
        today: LocalDate,
        windowFirst: LocalDate,
        windowLast: LocalDate,
    ): List<HolidayEntry> {
        if (windowLast < windowFirst) return emptyList()

        // 与 entriesForDate 逐字同款：当年 > 上一年 > 更早的年份倒序。
        // 不在表里的年份（未来年份等）排到末尾。
        val yearRank = buildList {
            add(today.year)
            add(today.year - 1)
            addAll(entriesByYear.keys.filter { it < today.year - 1 }.sortedDescending())
        }.distinct().withIndex().associate { it.value to it.index }

        // 摊平顺序须与 entriesForDate 一致：yearRank 升序、同年内保持存储顺序，再按自然下标复刻 custom 降序。
        // 不引入 start/end 等排序键，否则区间重叠时会选到不同条目；跨年首条可能仍不同，故剔除须保守：只删绝不可能赢的。
        val ranked = entriesByYear.entries
            .sortedBy { yearRank[it.key] ?: yearRank.size }
            .flatMap { (year, entries) -> entries.map { year to it } }
            .withIndex()
            .mapNotNull { (naturalIndex, yearAndEntry) ->
                val (year, entry) = yearAndEntry
                val start = runCatching { LocalDate.parse(entry.date) }.getOrNull()
                    ?: return@mapNotNull null
                // 与 HolidayEntry.matches 同款语义：endDate 空 = 单日；
                // 坏值在手机端永远匹配不上，这里同样丢掉。
                val end = if (entry.endDate.isBlank()) {
                    start
                } else {
                    runCatching { LocalDate.parse(entry.endDate) }.getOrNull()
                        ?: return@mapNotNull null
                }
                if (end < windowFirst || start > windowLast) return@mapNotNull null
                Ranked(entry, naturalIndex, year, start, end)
            }
            .sortedWith(
                compareByDescending<Ranked> { it.entry.custom }.thenBy { it.naturalIndex }
            )

        val kept = mutableListOf<HolidayEntry>()
        val keptRanges = mutableListOf<Ranked>()
        for (item in ranked) {
            if (keptRanges.any { it.shadows(item) }) continue
            kept += item.entry
            keptRanges += item
        }
        return kept
    }

    /**
     * `kept` 能否把 `item` 当冗余剔掉：手环端假期无条件压倒调休、调休优先带 follow 映射。
     * 两条硬约束：调休不能遮蔽假期，跨年条目不能互相遮蔽（年份优先级随查询日变化）。
     */
    private fun Ranked.shadows(item: Ranked): Boolean {
        val typeAllowed = when {
            // 假期压倒调休：只要区间被某条假期完整盖住，调休永远用不上，可删（与年份无关）
            type == HolidayEntry.TYPE_HOLIDAY && item.type == HolidayEntry.TYPE_WORKSWAP -> true
            // 同类型之间才谈遮蔽，且必须同年 —— 不同年的优先级随查询日变化，删了会选错
            type == item.type -> year == item.year
            else -> false
        }
        return typeAllowed && start <= item.start && item.end <= end
    }

    private data class Ranked(
        val entry: HolidayEntry,
        /** 摊平后的自然下标，用来在 custom 打平时复刻稳定排序的存储顺序 */
        val naturalIndex: Int,
        /** 所属年份桶（跨年剔除判据用） */
        val year: Int,
        val start: LocalDate,
        val end: LocalDate,
    ) {
        val type: Int get() = entry.type
    }
}

// 节假日与调休的平台中立类型：只由基础类型构成，可进 commonMain；包名保持 com.haooz.chedule.data 不加子包。

/** Two consecutive weekday ranges from stable, original calendar weeks form one teaching week. */
data class TeachingWeekReorganizationRule(
    val firstOriginalWeek: Int,
    val firstStartWeekday: Int,
    val firstEndWeekday: Int,
    val secondOriginalWeek: Int,
    val secondStartWeekday: Int,
    val secondEndWeekday: Int,
)

/** A date in a reorganization gap keeps its surrounding teaching-week context but has no weekday. */
data class TeachingWeekPosition(
    val week: Long,
    val weekday: Int?,
    val isReorganizationPause: Boolean = false,
)

/** 假期最后一天的课程剔除：落在 [startSection]..[endSection] 节次内的课不上。 */
data class HolidayEndCourseExclusion(
    val enabled: Boolean = false,
    val startSection: Int = 1,
    val endSection: Int = 1,
) {
    fun isValid(): Boolean = startSection > 0 && endSection >= startSection
}

/** 假期前一天的课程剔除：与 [HolidayEndCourseExclusion] 同构，判定方向相反。 */
data class HolidayBeforeCourseExclusion(
    val enabled: Boolean = false,
    val startSection: Int = 1,
    val endSection: Int = 1,
) {
    fun isValid(): Boolean = startSection > 0 && endSection >= startSection
}

/** 某一天的逐日裁决结果：[courses] 是当天实际要上的课，两个 active 标志供 UI 提示用。 */
data class HolidayDayCourseResolution(
    val courses: List<Course>,
    val isHolidayDate: Boolean,
    val isHolidayEndCourseExclusionActive: Boolean,
    val isHolidayBeforeCourseExclusionActive: Boolean = false,
)

/** 被停掉的那批课里选一个代表展示，其余记为 [hidden]（用于课表卡片折叠）。 */
data class HolidayCourseDisplaySelection(
    val representative: Course?,
    val hidden: List<Course>,
)
