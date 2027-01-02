package com.haooz.chedule.wearable

import android.content.Context
import com.haooz.chedule.data.holiday.HolidayEntries
import com.haooz.chedule.data.holiday.HolidayEntry
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.holiday.toJson
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.CourseTimeResolver
import com.haooz.chedule.data.model.PeriodTimeSource
import com.haooz.chedule.data.model.TimeConfig
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.repo.AgendaRepository
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.repo.DayScheduleResolver
import com.haooz.chedule.data.util.minusDays
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.data.util.plusWeeks
import com.haooz.chedule.data.util.todayLocalDate
import kotlinx.datetime.LocalDate
import org.json.JSONArray
import org.json.JSONObject

/**
 * 手机→手表课表 JSON（协议 v4.4），一次下发整学期，手表自行推算任意日期。
 * 顶层 courses/settings/times/specialBlocks/exams/holidays 与 overrides 都是手表契约字段；
 * specialBlocks（v4.3，作息里的无编号特殊时段）与 exams（v4.4，考试日程）都不走 courses，
 * 老手表忽略。字段是与手表 sync.js 的契约，改动须两端同步；
 * holidays 数组顺序即优先级，手表只取第一条命中。
 */
object WatchPayload {

    private const val PROTOCOL = "nexio.schedule"

    /**
     * 协议版本 4.2 = 4.1 + settings 里的课前提醒开关与节次范围
     * （pre_class_reminder / _start_section / _end_section）。
     * 顶层结构、courses/settings/times/holidays 的语义与 4.1 完全一致；
     * 新增字段老手表直接忽略，所以升版本只是为了排查时能一眼看出包是新的。
     *
     * 协议版本 4.3 = 4.2 + 顶层 specialBlocks（作息里的无编号特殊时段：早读/大课间等）。
     * 正常课程走 courses，特殊课程只挂在时间配置（作息）的 specialBlocks 上、没有
     * 节次与周次；不下发时手环按「没有特殊课程」处理，永远收不到这类课。
     *
     * 协议版本 4.4 = 4.3 + 顶层 exams（考试日程）。带考试信息的日程（AgendaItem.exam）
     * 按锚点日期直推，courseId 关联课表课程 —— 手环在对应课程卡片右上角挂「考」，
     * 未关联的考试独立成卡。老手表忽略。
     */
    private const val VERSION = 4.4

    /**
     * 假期下发窗口在学期首尾 / 今天之外的额外余量（天）。
     *
     * 手表端只能线性扫数组取第一条命中，没法像手机端那样按「custom + 年份优先级」挑，
     * 所以重活只能在手机端做完（见 [HolidayEntries.forFlatPush]）；这个窗口只负责
     * 把历史年份的存量挡在包外。留 60 天足够覆盖跨年学期 + 前后翻看。
     */
    private const val HOLIDAY_WINDOW_PAD_DAYS = 60L

    /** override 条数上限：单包体积保护（手环 interconnect 有消息大小限制） */
    private const val MAX_OVERRIDE_DAYS = 90

    /**
     * 单包字节硬上限（公开给 WearableScheduleSync 做失败归因用）。
     *
     * 手环 interconnect 上限无公开契约，取保守值：正常课表约 20–30 KB 并留余量。
     * 超限不会报错而是 `sendMessage` 静默失败，故须自行裁剪（见 [fitOverridesWithinBudget]）；裁完仍超限只能由 UI 明确告知用户。
     */
    const val MAX_PAYLOAD_BYTES = 48 * 1024

    /** `,"overrides":[]` 这层信封本身的字节余量。 */
    private const val OVERRIDES_ENVELOPE_BYTES = 64

    /** 单个调休区间最多展开的天数（防脏数据把区间写成整年） */
    private const val MAX_OVERRIDE_RANGE_DAYS = 31

    /** 单包考试条数上限：考试不在字节预算裁剪链路里，超量的直接不带 */
    private const val MAX_EXAMS = 60

    /** 整表推送 JSON。课程取 Course 原始值，周次过滤与星期坐标系都交给手表端。 */
    // USELESS_ELVIS / ELVIS_ALWAYS_NULL：Course 字段声明为非空 String，但 Gson UnsafeAllocator
    // 会给旧数据塞 null，这里的 ?: 是推送兜底，不能删。与 CourseRepository.sanitizeCourses 同一处理。
    @Suppress("SENSELESS_COMPARISON", "USELESS_ELVIS", "ELVIS_ALWAYS_NULL")
    fun buildFullJson(
        repository: CourseRepository,
        context: Context,
        scheduleId: String = ""
    ): String {
        return packSchedule(repository, scheduleId, todayLocalDate())
    }

    /** 打包只读所选课表，不依赖当前界面或 Context，转交前切表不会更换数据。 */
    internal fun packSchedule(
        repository: CourseRepository,
        scheduleId: String,
        today: LocalDate,
    ): String {
        val sid = scheduleId.ifEmpty { repository.getCurrentScheduleId() }
        val all = repository.getCoursesForSchedule(sid)

        val courseArr = JSONArray()
        for (course in all) {
            if (course.dayOfWeek !in 1..7) continue
            courseArr.put(
                JSONObject()
                    .put("id", course.id)
                    .put("name", course.name)
                    .put("dayOfWeek", course.dayOfWeek)
                    .put("startSection", course.startSection)
                    .put("endSection", course.endSection)
                    .put("startWeek", course.startWeek)
                    .put("endWeek", course.endWeek)
                    .put("weekType", course.weekType)
                    .put("selectedWeeks", JSONArray(course.selectedWeeks))
                    .put("isCustomTime", course.isCustomTime)
                    .put("customStartTime", course.customStartTime ?: "")
                    .put("customEndTime", course.customEndTime ?: "")
                    .put("location", course.classroom ?: "")
                    .put("teacher", course.teacher ?: "")
            )
        }

        val settings = JSONObject()
            .put("class_start_time", repository.getClassStartTime(sid))
            .put("current_week", repository.getLiveTeachingWeek(scheduleId = sid))
            .put("total_weeks", repository.getTotalWeeks(sid))
            .put("morning_sections", repository.getMorningSections(sid))
            .put("afternoon_sections", repository.getAfternoonSections(sid))
            .put("evening_sections", repository.getEveningSections(sid))
            // 手表据此判定「快上课了」的提前量；不下发时手表端按 20 分钟兜底。
            .put("pre_class_reminder_minutes", repository.getPreClassReminderMinutes())
            // 课前提醒的开关与节次范围（v4.2 起下发；老手表忽略这三个字段，
            // 因此它们只是让手表跟随手机设置，不构成兼容性负担）。
            // 注意「开关」默认是关的（见 CourseRepository.getPreClassReminder），
            // 用户没开过课前提醒时手表也不该显示「快上课了」。
            .put("pre_class_reminder", repository.getPreClassReminder())
            .put("pre_class_reminder_start_section", repository.getPreClassReminderStartSection())
            .put("pre_class_reminder_end_section", repository.getPreClassReminderEndSection())

        val times = JSONObject()
            .put("morning", periodTimesJson(repository, "morning", sid))
            .put("afternoon", periodTimesJson(repository, "afternoon", sid))
            .put("evening", periodTimesJson(repository, "evening", sid))

        // v4.3：特殊课程（早读/大课间等）挂在时间配置（作息）的 specialBlocks 上，不在 courses 里；
        // 取当天生效作息，与 times 同源（times 内部也走 effectiveConfig）。读取异常只退化成
        // 空数组，不能拖累整包 —— 与 overrides 同一原则。
        val specialBlocksArr = buildSpecialBlocksJson(repository, sid)

        // v4.4：考试日程（AgendaItem.exam != null）按锚点日期直推；异常只退化成空数组。
        val examsArr = buildExamsJson(repository, sid, today)

        // holidays 与 overrides 共用同一份「推送专用」条目集与窗口：两边看到的假期必须一致，
        // 否则手表用 holidays 推算假、用 overrides 拿答案，两个来源打架比 v4.0 更糟。
        val (windowFirst, windowLast) = holidayWindow(repository, sid, today)
        val entriesByYear = HolidayManager.loadAllByYearFor(sid)
        val flatHolidays = HolidayEntries.forFlatPush(
            entriesByYear = entriesByYear,
            today = today,
            windowFirst = windowFirst,
            windowLast = windowLast,
        )
        val holidaysArr = buildHolidaysJson(flatHolidays)
        // 整段包 runCatching：以前 getTimeConfig / effective 抛异常会直接冒到
        // buildFullJson 外面，整包构建失败 → 手环一条都收不到。overrides 只是增强，
        // 失败就退化成老载荷（手环自己推算），不该拖累主功能。
        val overridesArr = runCatching {
            buildOverridesJson(repository, sid, today, flatHolidays, windowFirst, windowLast, entriesByYear)
        }.onFailure {
            NexioLog.w("WatchPayload", "overrides build fail, degrade to plain payload: ${it.message}")
        }.getOrDefault(JSONArray())
        NexioLog.i(
            "WatchPayload",
            "buildFull sid=$sid total=${all.size} packed=${courseArr.length()} " +
                "week=${settings.optInt("current_week")}/${settings.optInt("total_weeks")} " +
                "holidays=${holidaysArr.length()} overrides=${overridesArr.length()} " +
                "specials=${specialBlocksArr.length()} exams=${examsArr.length()}"
        )

        val payload = JSONObject()
            .put("protocol", PROTOCOL)
            .put("version", VERSION)
            .put("action", "replace")
            .put("sentAt", System.currentTimeMillis())
            .put("schedule_name", sid)
            .put("settings", settings)
            .put("times", times)
            .put("courses", courseArr)
            .put("specialBlocks", specialBlocksArr)
            .put("exams", examsArr)
            .put("holidays", holidaysArr)
        // 字节预算：手环 interconnect 有单包上限，超了 sendMessage 会失败而 UI 不知情。
        // 按 UTF-8 实际字节裁 overrides（它是最可裁的部分），主数据一条不动。
        val fittedOverrides = fitOverridesWithinBudget(payload, overridesArr)
        payload.put("overrides", fittedOverrides)
        val json = payload.toString()
        val bytes = json.toByteArray(Charsets.UTF_8).size
        NexioLog.i(
            "WatchPayload",
            "payload bytes=$bytes overrides=${fittedOverrides.length()}/${overridesArr.length()}"
        )
        // 裁完 overrides 还超限 = 课程/假期主数据本身太大，sendMessage 大概率静默失败。
        // 不在这里抛异常（真正上限没有公开契约，宁可让发送链路自己去试并如实报错），
        // 但要留一条可检索的警告，方便按用户日志定位。
        if (bytes > MAX_PAYLOAD_BYTES) {
            NexioLog.w(
                "WatchPayload",
                "payload ${bytes}B over budget ${MAX_PAYLOAD_BYTES}B: sendMessage may fail silently"
            )
        }
        return json
    }

    /**
     * 把 overrides 裁进单包字节预算内。
     *
     * 以前只限制了「天数」（[MAX_OVERRIDE_DAYS]），但每个 override 日内联完整课程对象，
     * 最坏能顶到上百 KB。超限时 sendMessage 直接失败，而导出 UI 照样提示成功 ——
     * 用户看到的就是「点了没反应」。宁可少发几天，也不要整包发不出去。
     */
    private fun fitOverridesWithinBudget(base: JSONObject, overrides: JSONArray): JSONArray {
        if (overrides.length() == 0) return overrides
        // base 还没挂 overrides，先按它的实际字节数留出余量
        val baseBytes = base.toString().toByteArray(Charsets.UTF_8).size
        var budget = MAX_PAYLOAD_BYTES - baseBytes - OVERRIDES_ENVELOPE_BYTES
        if (budget <= 0) {
            NexioLog.w("WatchPayload", "payload base already ${baseBytes}B, overrides dropped")
            return JSONArray()
        }
        val kept = JSONArray()
        for (i in 0 until overrides.length()) {
            val item = overrides.optJSONObject(i) ?: continue
            val cost = item.toString().toByteArray(Charsets.UTF_8).size + 1
            if (cost > budget) {
                NexioLog.w(
                    "WatchPayload",
                    "overrides budget hit: keep=$i/${overrides.length()} budget=${budget}B cost=${cost}B",
                )
                break
            }
            kept.put(item)
            budget -= cost
        }
        return kept
    }

    /**
     * 包里实际带出去的课表名（排障用，只读已组好的 JSON）。
     *
     * schedule_name 是打包时 [packSchedule] 定下的，之后谁都不改它 ——
     * 推送日志直接打这个字段，才能确认「手环收到的到底是哪张课表」，
     * 而不是只能相信调用链传进来的参数。
     */
    fun scheduleNameOf(json: String): String =
        runCatching { JSONObject(json).optString("schedule_name") }.getOrDefault("")

    /**
     * HolidayEntry → 手表 holidays 数组（字段与 HolidayEntry.toJson 一致）。
     * 数组顺序即优先级，手表只取第一条命中，故排序去重须在手机端（[HolidayEntries.forFlatPush]）做完。
     */
    private fun buildHolidaysJson(flatHolidays: List<HolidayEntry>): JSONArray {
        val arr = JSONArray()
        for (entry in flatHolidays) {
            // 包一层 JSONObject：toJson() 返回 kotlinx 类型，直接 put 会被转成带引号的字符串
            arr.put(JSONObject(entry.toJson().toString()))
        }
        return arr
    }

    /**
     * v4.3：时间配置里的特殊课程（无编号特殊时段）→ 手表 specialBlocks 数组。
     *
     * 字段与手表 sync.js 的 normalizeSpecialBlock 契约一致：
     *   块 { id, name, startTime:"HH:mm", endTime:"HH:mm", items[] }
     *   安排 { id, name, startDay, endDay }（手机域 1=周一..7=周日）
     * 手表按「块有 name/startTime/endTime、安排 startDay/endDay 在 1..7 且 endDay>=startDay」
     * 过滤，这里先按同一口径筛一遍，别把注定被丢的脏数据塞进包里占字节。
     * 块的 items 原样下发（手机端不改写星期安排），由手环端按自身规则判定各天是否显示。
     */
    private fun buildSpecialBlocksJson(repository: CourseRepository, scheduleId: String): JSONArray {
        val arr = JSONArray()
        val blocks = runCatching { repository.getEffectiveTimeConfig(scheduleId).safeSpecialBlocks }
            .onFailure {
                NexioLog.w("WatchPayload", "specialBlocks read fail, degrade to empty: ${it.message}")
            }
            .getOrDefault(emptyList())
        for (block in blocks) {
            val name = block.name.trim()
            val startTime = block.startTime.trim()
            val endTime = block.endTime.trim()
            if (name.isEmpty() || startTime.isEmpty() || endTime.isEmpty()) continue
            val items = JSONArray()
            for (item in block.safeItems) {
                if (item.startDay !in 1..7 || item.endDay !in 1..7 || item.endDay < item.startDay) continue
                items.put(
                    JSONObject()
                        .put("id", item.id)
                        .put("name", item.name.trim())
                        .put("startDay", item.startDay)
                        .put("endDay", item.endDay)
                )
            }
            arr.put(
                JSONObject()
                    .put("id", block.id)
                    .put("name", name)
                    .put("startTime", startTime)
                    .put("endTime", endTime)
                    .put("items", items)
            )
        }
        return arr
    }

    /**
     * v4.4：考试日程 → 手表 exams 数组。
     *
     * 来源是日程里带考试信息的条目（[AgendaItem.exam] != null，考试只在锚点当天生效）；
     * 只带与假期同一下发窗口（学期首尾 ±60 天）内的考试，超 [MAX_EXAMS] 条裁掉。
     * 字段与手表 sync.js 的 normalizeExam 契约一致：date 为 ISO `yyyy-MM-dd`，
     * courseId/courseName 是关联课表课程（手环在对应课程卡上挂「考」，未关联独立成卡）。
     */
    private fun buildExamsJson(repository: CourseRepository, scheduleId: String, today: LocalDate): JSONArray {
        val arr = JSONArray()
        val (windowFirst, windowLast) = holidayWindow(repository, scheduleId, today)
        val items = runCatching { AgendaRepository().getAll() }
            .onFailure {
                NexioLog.w("WatchPayload", "exams read fail, degrade to empty: ${it.message}")
            }
            .getOrDefault(emptyList())
            .asSequence()
            .filter { it.exam != null }
            .filter { it.date >= windowFirst.toString() && it.date <= windowLast.toString() }
            .sortedWith(compareBy({ it.date }, { it.startTime }))
            .take(MAX_EXAMS)
            .toList()
        for (item in items) {
            val exam = item.exam ?: continue
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("date", item.date)
                    .put("name", item.title)
                    .put("startTime", item.startTime)
                    .put("endTime", item.endTime)
                    .put("location", item.location)
                    .put("seat", exam.seat)
                    .put("courseId", exam.linkedCourse?.id ?: "")
                    .put("courseName", exam.linkedCourse?.name ?: "")
            )
        }
        return arr
    }

    /**
     * v4.1：手机逐日裁决 → 手表 overrides 数组，复用 [DayScheduleResolver.resolveDaySchedule]，手表拿"答案"而非材料。
     * 只覆盖假期端点日与调休日，上限 [MAX_OVERRIDE_DAYS]。
     * 课程时间默认原样下发，仅当该日作息钟点与全局 `times` 不同时才写成自定义时间。
     */
    private fun buildOverridesJson(
        repository: CourseRepository,
        scheduleId: String,
        today: LocalDate,
        flatHolidays: List<HolidayEntry>,
        windowFirst: LocalDate,
        windowLast: LocalDate,
        entriesByYear: Map<Int, List<HolidayEntry>>,
    ): JSONArray {
        val arr = JSONArray()
        val dates = overrideDates(flatHolidays, windowFirst, windowLast, today)
        if (dates.isEmpty()) return arr
        val config = repository.getTimeConfig(repository.getScheduleTimeConfigId(scheduleId))
        // 推送时刻的全局 times 就是手表收到的 `times` —— 以它为基准，只有偏差日才改写课程时间
        val pushCtx = DayContext(config.effective(today))
        for (date in dates) {
            if (arr.length() >= MAX_OVERRIDE_DAYS) {
                NexioLog.w("WatchPayload", "overrides truncated at $MAX_OVERRIDE_DAYS days")
                break
            }
            val resolution = runCatching {
                DayScheduleResolver.resolveDaySchedule(
                    date = date,
                    repository = repository,
                    holidayEntriesByYear = entriesByYear,
                    scheduleId = scheduleId,
                    timeConfig = config,
                )
            }.getOrNull() ?: continue
            // effective(date) 只是扫一遍作息列表挑方案，逐日调用开销可忽略
            arr.put(
                renderOverride(
                    date, resolution,
                    DayContext(config.effective(date)), pushCtx, entriesByYear
                )
            )
        }
        return arr
    }

    /**
     * 某个 override 日的时间来源：该日按 [TimeConfig.routineFor] 选中的作息。
     * 实现 [PeriodTimeSource] 复用 [CourseTimeResolver]；不用 repository，它按「今天」选作息，override 可能是别的日子。
     */
    private class DayContext(
        private val config: TimeConfig,
    ) : PeriodTimeSource {
        override fun getPeriodTimes(period: String): Map<Int, String> = config.getPeriodTimes(period)
        override fun getMorningSections(): Int = config.morningSections
        override fun getAfternoonSections(): Int = config.afternoonSections
    }

    private fun renderOverride(
        date: LocalDate,
        resolution: DayScheduleResolver.DayScheduleResolution,
        ctx: DayContext,
        pushCtx: DayContext,
        entriesByYear: Map<Int, List<HolidayEntry>>,
    ): JSONObject {
        val courses = JSONArray()
        for (course in resolution.courses) {
            courses.put(renderCourse(course, ctx, pushCtx))
        }
        return JSONObject()
            .put("date", date.toString())
            // 1=周一..7=周日（ISO，与顶层 courses.dayOfWeek 同域），非手表 JS 的 0=周日
            .put("weekday", resolution.displayDayOfWeek)
            .put("week", resolution.displayWeek)
            .put("holiday", resolution.isHolidayDate)
            .put("workswap", resolution.isWorkSwap)
            .put("holidayName", holidayNameForDate(entriesByYear, date))
            .put("courses", courses)
    }

    /**
     * 当天首个命中条目的名称（手表空态「今天是假期·XX」文案用）。
     *
     * v4.0 里手表按自己的 holidays 顺序查名字，与手机裁决用的那份可能不同年/不同条目；
     * override 既然已经带 holiday 标志，名字也必须同源，否则会出现「课程是手机的答案、
     * 假期名是手表自己猜的」。entriesByYear 直接复用调用方已加载的那份，不再读存储。
     */
    private fun holidayNameForDate(
        entriesByYear: Map<Int, List<HolidayEntry>>,
        date: LocalDate,
    ): String = runCatching { HolidayEntries.entriesForDate(entriesByYear, date) }
        .getOrDefault(emptyList())
        .firstOrNull { it.name.isNotBlank() }?.name
        ?: ""

    /**
     * 课程 → 手表字段（与顶层 courses 同构）。
     *
     * 唯一差异：该日作息与推送时刻作息解析出的钟点不同时，把墙钟固化为 isCustomTime / customStartTime / customEndTime
     * （手表端 `fullCourseTimes` 的「自定义时间优先」直接采用）；一致则原样下发，节次号语义保留。
     */
    // Course 字段 Gson 泛型丢失后可能为 null，与 buildFullJson 同一处理
    @Suppress("SENSELESS_COMPARISON", "USELESS_ELVIS", "ELVIS_ALWAYS_NULL")
    private fun renderCourse(course: Course, ctx: DayContext, pushCtx: DayContext): JSONObject {
        val obj = JSONObject()
            .put("id", course.id)
            .put("name", course.name)
            .put("dayOfWeek", course.dayOfWeek)
            .put("startSection", course.startSection)
            .put("endSection", course.endSection)
            .put("startWeek", course.startWeek)
            .put("endWeek", course.endWeek)
            .put("weekType", course.weekType)
            .put("selectedWeeks", JSONArray(course.selectedWeeks))
            .put("isCustomTime", course.isCustomTime)
            .put("customStartTime", course.customStartTime ?: "")
            .put("customEndTime", course.customEndTime ?: "")
            .put("location", course.classroom ?: "")
            .put("teacher", course.teacher ?: "")
        val dayStart = CourseTimeResolver.getStartTime(course, ctx)
        val dayEnd = CourseTimeResolver.getEndTime(course, ctx)
        val pushStart = CourseTimeResolver.getStartTime(course, pushCtx)
        val pushEnd = CourseTimeResolver.getEndTime(course, pushCtx)
        // 只有该日钟点与手表手上的全局 times 不一致才改写
        if (dayStart != null && dayEnd != null && (dayStart != pushStart || dayEnd != pushEnd)) {
            obj.put("isCustomTime", true)
                .put("customStartTime", dayStart)
                .put("customEndTime", dayEnd)
        }
        return obj
    }

    /**
     * 需要 override 的日期集合（升序）：
     * - 每个调休条目命中区间的全部日期（调休常是单日，几天的小长假补班也不多）
     * - 每个假期区间：首日、末日、末日+1（节次剔除作用在假期末日与假期前一天）
     * - 今天（作息切换最常在这里生效，也让手表端的 current_week 校准有个锚点）
     */
    private fun overrideDates(
        flatHolidays: List<HolidayEntry>,
        windowFirst: LocalDate,
        windowLast: LocalDate,
        today: LocalDate,
    ): List<LocalDate> {
        val set = sortedSetOf<LocalDate>()
        set.add(today)
        for (entry in flatHolidays) {
            val start = runCatching { LocalDate.parse(entry.date) }.getOrNull() ?: continue
            val end = runCatching { LocalDate.parse(if (entry.endDate.isBlank()) entry.date else entry.endDate) }
                .getOrNull() ?: start
            if (entry.type == HolidayEntry.TYPE_WORKSWAP) {
                var d = start
                var guard = 0
                while (d <= end && guard < MAX_OVERRIDE_RANGE_DAYS) {
                    set.add(d)
                    d = d.plusDays(1)
                    guard++
                }
            } else {
                set.add(start)
                set.add(end)
                set.add(end.plusDays(1))
                set.add(start.minusDays(1))
            }
        }
        return set.filter { it in windowFirst..windowLast }.toList()
    }

    /** 下发窗口 = min(学期首日, 今天) .. max(学期末日, 今天)，两端各留 [HOLIDAY_WINDOW_PAD_DAYS]。
     *
     * 取并集是必要的：学期可能还没开始（新生），也可能早已结束，
     * 但手表端仍会按今天所在的周展示课表。
     */
    private fun holidayWindow(
        repository: CourseRepository,
        scheduleId: String,
        today: LocalDate,
    ): Pair<LocalDate, LocalDate> {
        // 开学日缺失/脏值时 getClassStartTime 已回退成今天，这里再兜一层纯属防御
        val semesterStart =
            CourseRepository.parseFlexibleDate(repository.getClassStartTime(scheduleId)) ?: today
        val semesterLast = semesterStart.plusWeeks(repository.getTotalWeeks(scheduleId).toLong())
        val first = minOf(semesterStart, today).minusDays(HOLIDAY_WINDOW_PAD_DAYS)
        val last = maxOf(semesterLast, today).plusDays(HOLIDAY_WINDOW_PAD_DAYS)
        return first to last
    }

    /** 节次时间 → 手表格式 {相对节次号: 'HH:mm-HH:mm'}（getPeriodTimes 本身即此格式） */
    // 同 buildFullJson：Map 声明为 Map<Int,String>，Gson 泛型丢失后 value 仍可能是 null
    @Suppress("SENSELESS_COMPARISON", "USELESS_ELVIS", "ELVIS_ALWAYS_NULL")
    private fun periodTimesJson(
        repository: CourseRepository,
        period: String,
        scheduleId: String
    ): JSONObject {
        val obj = JSONObject()
        for ((index, time) in repository.getPeriodTimes(period, scheduleId)) {
            obj.put(index.toString(), time ?: "")
        }
        return obj
    }
}
