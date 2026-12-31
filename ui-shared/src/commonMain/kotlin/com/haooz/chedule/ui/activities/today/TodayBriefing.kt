package com.haooz.chedule.ui.activities.today

import com.haooz.chedule.ui.mascot.*
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.calendar.BriefingCourseRhythm
import com.haooz.chedule.data.calendar.BriefingDateIdentity
import com.haooz.chedule.data.calendar.BriefingExamState
import com.haooz.chedule.data.calendar.BriefingSituation
import com.haooz.chedule.data.calendar.BriefingSituationResolver
import com.haooz.chedule.data.calendar.DailyBriefing
import com.haooz.chedule.data.calendar.DailyBriefingResolver
import com.haooz.chedule.data.calendar.SolarTerm
import com.haooz.chedule.data.holiday.HolidayEntries
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.util.nowLocalDateTime
import com.haooz.chedule.i18n.TodayBriefingStr
import com.haooz.chedule.ui.activities.classschedule.millisUntilNextMinute
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate

/** 所有日程（含考试），供简报卡推算「今天之后的最近考试」。 */
internal val LocalAllExams = compositionLocalOf<List<AgendaItem>> { emptyList() }

private fun examTitle(raw: String): String =
    raw.ifBlank { TodayBriefingStr.examDefaultTitle() }

private fun examLaterHeadline(state: BriefingExamState.LaterToday): String {
    val title = examTitle(state.nextExam.title)
    return if (state.remainingCount <= 1) {
        TodayBriefingStr.todayExamClause(title, state.nextExam.startTimeText)
    } else {
        TodayBriefingStr.moreExamsClause(state.remainingCount, title, state.nextExam.startTimeText)
    }
}

/**
 * 装饰层那套日期规则里能说出口的纪念日（中文键，按优先级）。文案与底纹同源，
 * 不会出现「卡片有图形、句子还写着平淡的一天」；撞车时主句说第一枚，其余补成说明。
 */
private fun observanceKeys(date: LocalDate, briefing: DailyBriefing): List<String> =
    observanceDecors(date, briefing).mapNotNull { decor ->
        when (decor) {
            BriefingDecor.LABOR_DAY -> "劳动节"
            BriefingDecor.TREE_PLANTING_DAY -> "植树节"
            BriefingDecor.YOUTH_DAY -> "青年节"
            BriefingDecor.CHILDRENS_DAY -> "儿童节"
            BriefingDecor.TEACHERS_DAY -> "教师节"
            BriefingDecor.CHRISTMAS -> "圣诞节"
            BriefingDecor.VALENTINES_DAY -> "情人节"
            BriefingDecor.APRIL_FOOLS_DAY -> "愚人节"
            BriefingDecor.MOTHERS_DAY -> "母亲节"
            BriefingDecor.FATHERS_DAY -> "父亲节"
            BriefingDecor.QIXI -> "七夕"
            BriefingDecor.XIAONIAN -> "小年"
            BriefingDecor.LONGTAITOU -> "龙抬头"
            BriefingDecor.DOUBLE_ELEVEN -> "双十一"
            BriefingDecor.HALLOWEEN -> "万圣夜"
            BriefingDecor.WOMENS_DAY -> "妇女节"
            BriefingDecor.NURSES_DAY -> "护士节"
            BriefingDecor.CPC_FOUNDING_DAY -> "建党节"
            BriefingDecor.ARMY_DAY -> "建军节"
            BriefingDecor.FIRE_SAFETY_DAY -> "消防日"
            BriefingDecor.MARTYRS_DAY -> "烈士纪念日"
            BriefingDecor.NATIONAL_MEMORIAL_DAY -> "国家公祭日"
            BriefingDecor.WORLD_BOOK_DAY -> "读书日"
            BriefingDecor.MUSEUM_DAY -> "博物馆日"
            BriefingDecor.ZHONGYUAN -> "中元节"
            BriefingDecor.HANYI -> "寒衣节"
            BriefingDecor.XIAYUAN -> "下元节"
            BriefingDecor.SHANGSI -> "上巳节"
            BriefingDecor.HANSHI -> "寒食节"
            BriefingDecor.THANKSGIVING -> "感恩节"
            else -> null
        }
    }

private fun identityLine(
    identity: BriefingDateIdentity,
    briefing: DailyBriefing,
    courseCount: Int,
    seed: Long,
): TodayBriefingStr.DayLine = when (identity) {
    BriefingDateIdentity.NewYear -> TodayBriefingStr.newYearLine
    BriefingDateIdentity.NewYearEve -> TodayBriefingStr.newYearEveLine
    is BriefingDateIdentity.LunarFestival -> TodayBriefingStr.lunarFestivalLine(identity.festival)
    is BriefingDateIdentity.Holiday -> TodayBriefingStr.holidayLine(
        name = identity.name,
        dayIndex = identity.dayIndex,
        totalDays = identity.totalDays,
        qingmingNote = if (briefing.solarTermToday == SolarTerm.QINGMING) {
            TodayBriefingStr.solarTermNote(SolarTerm.QINGMING)
        } else null,
        classesToday = courseCount > 0,
    )
    BriefingDateIdentity.Workswap -> TodayBriefingStr.workswapLine
    is BriefingDateIdentity.SolarTerm -> TodayBriefingStr.solarTermLine(identity.term)
    is BriefingDateIdentity.Weekend -> TodayBriefingStr.weekendLine(seed).let { line ->
        // 智能周末保留课程或调休映射时，周末不能再说「好好休息」。
        if (courseCount > 0) line.copy(note = TodayBriefingStr.weekendWithClassesNote()) else line
    }
    BriefingDateIdentity.Generic -> TodayBriefingStr.DayLine("", "")
}

/**
 * 把已核实的情况折叠成两行文案：主句（日期身份 / 考试紧迫态 / 时段）+ 说明（节日注、全天安排、考试信息）。
 * 非今天页只保留日期身份文案，不拿「现在几点」去描述别的日期。
 */
private fun buildBriefingText(
    situation: BriefingSituation,
    briefing: DailyBriefing,
): TodayBriefingStr.DayLine {
    val seed = situation.variantSeed
    val observanceKeys = observanceKeys(briefing.date, briefing)
    val observance = observanceKeys.firstOrNull()?.let(TodayBriefingStr::observanceLine)
    val observanceExtras = observanceKeys.drop(1).mapNotNull { TodayBriefingStr.observanceLine(it)?.statement }
    // 节日比「周末 / 调休 / 节气」更点题：撞车时底纹轮播，句子先说节日，原身份降成说明。
    val identity = situation.identity
    val weakIdentity = identity is BriefingDateIdentity.Weekend ||
        identity is BriefingDateIdentity.Workswap ||
        identity is BriefingDateIdentity.SolarTerm
    if (!situation.isToday) {
        val dateLine = when {
            identity == BriefingDateIdentity.Generic -> observance
            weakIdentity && observance != null -> observance
            else -> identityLine(identity, briefing, 0, seed)
        }
        val headline = dateLine?.statement ?: TodayBriefingStr.plainDayHeadline(seed)
        val notes = buildList {
            add(dateLine?.note ?: TodayBriefingStr.plainDayNote(seed))
            addAll(observanceExtras)
            if (situation.pageExamCount > 0) add(TodayBriefingStr.neutralPageExamClause(situation.pageExamCount))
        }
        return TodayBriefingStr.DayLine(headline, TodayBriefingStr.joinClauses(notes))
    }

    when (val exam = situation.examState) {
        is BriefingExamState.Imminent -> {
            val title = examTitle(exam.exam.title)
            return TodayBriefingStr.DayLine(
                TodayBriefingStr.imminentExamHeadline(seed),
                TodayBriefingStr.joinClauses(
                    listOfNotNull(
                        TodayBriefingStr.imminentExamNote(title, exam.exam.startTimeText, seed),
                        observance?.statement,
                    ) + observanceExtras,
                ),
            )
        }
        is BriefingExamState.Ongoing -> {
            val title = examTitle(exam.exam.title)
            return TodayBriefingStr.DayLine(
                TodayBriefingStr.ongoingExamHeadline(seed),
                TodayBriefingStr.joinClauses(
                    listOfNotNull(
                        TodayBriefingStr.ongoingExamNote(title, exam.exam.endTimeText, seed),
                        observance?.statement,
                    ) + observanceExtras,
                ),
            )
        }
        else -> Unit
    }

    val plan = situation.coursePlan
    val courseCount = plan?.totalCount ?: 0
    val notes = mutableListOf<String>()
    var headline: String
    val holidayClause = situation.upcomingHoliday?.let {
        TodayBriefingStr.upcomingHolidayClause(it.name, it.daysAway, seed)
    }

    if (identity == BriefingDateIdentity.Generic) {
        when (val exam = situation.examState) {
            is BriefingExamState.LaterToday -> {
                headline = examLaterHeadline(exam)
                holidayClause?.let { notes += it }
            }
            is BriefingExamState.FinishedToday -> {
                headline = TodayBriefingStr.examFinishedHeadline(seed)
                notes += TodayBriefingStr.examFinishedNote(seed)
                holidayClause?.let { notes += it }
            }
            else -> {
                val upcoming = situation.upcomingExam
                when {
                    // 节日优先于「下一个考试 / 下一个假期 / 时段」：考试信息降成说明，句子先点题
                    observance != null -> {
                        headline = observance.statement
                        notes += observance.note
                        notes += observanceExtras
                        upcoming?.let {
                            notes += TodayBriefingStr.upcomingExamClause(examTitle(it.title), it.daysAway)
                        }
                        holidayClause?.let { notes += it }
                    }
                    upcoming != null -> {
                        headline = TodayBriefingStr.upcomingExamClause(examTitle(upcoming.title), upcoming.daysAway)
                        holidayClause?.let { notes += it }
                    }
                    holidayClause != null -> headline = holidayClause
                    else -> headline = situation.dayPart?.let { TodayBriefingStr.dayPartHeadline(it, seed) }
                        ?: TodayBriefingStr.plainDayHeadline(seed)
                }
            }
        }
    } else {
        val line = when {
            // 弱身份（节气 / 周末 / 调休）撞上节日：主句说节日，原身份留作说明
            weakIdentity && observance != null -> TodayBriefingStr.DayLine(
                observance.statement,
                TodayBriefingStr.joinClauses(
                    listOfNotNull(
                        observance.note,
                        when (identity) {
                            is BriefingDateIdentity.SolarTerm -> TodayBriefingStr.solarTermNote(identity.term)
                            BriefingDateIdentity.Workswap -> TodayBriefingStr.workswapLine.note
                            else -> null
                        },
                    ) + observanceExtras,
                ),
            )
            else -> identityLine(identity, briefing, courseCount, seed)
        }
        headline = line.statement
        notes += line.note
        // 强身份（元旦 / 农历节日 / 假期）撞上节日：主句不动，节日补成一句说明；假期名已含节日名时不重复
        if (!weakIdentity) {
            observanceKeys.forEach { key ->
                val alreadyNamed = identity is BriefingDateIdentity.Holiday && identity.name.contains(key)
                if (!alreadyNamed) TodayBriefingStr.observanceLine(key)?.let { notes += it.statement }
            }
        }
        when (val exam = situation.examState) {
            is BriefingExamState.LaterToday -> notes += examLaterHeadline(exam)
            is BriefingExamState.FinishedToday -> notes += TodayBriefingStr.examFinishedClause(seed)
            else -> Unit
        }
        situation.upcomingExam?.let { upcoming ->
            notes += TodayBriefingStr.upcomingExamClause(examTitle(upcoming.title), upcoming.daysAway)
        }
        holidayClause?.let { notes += it }
    }

    if (plan != null) {
        val skipForWeekendRest = identity is BriefingDateIdentity.Weekend &&
            plan.rhythm == BriefingCourseRhythm.NO_COURSES
        if (!skipForWeekendRest) {
            notes += TodayBriefingStr.courseClauses(plan, seed)
        }
    }

    return TodayBriefingStr.DayLine(headline, TodayBriefingStr.joinClauses(notes))
}

@Composable
internal fun TodayBriefingCard(
    pageDate: LocalDate,
    surfaceOpacity: Float,
    courses: List<Course> = emptyList(),
    sectionTimes: Map<Int, String> = emptyMap(),
    morningSections: Int = 2,
    afternoonSections: Int = 2,
    glassBackdrop: GlassBackdrop? = null,
    glassStyle: SoftGlassStyle? = null,
) {
    var now by remember { mutableStateOf(nowLocalDateTime()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(millisUntilNextMinute().milliseconds)
            now = nowLocalDateTime()
        }
    }
    val holidayRevision by HolidayManager.dataRevision.collectAsState()
    val entriesByYear = remember(holidayRevision) { HolidayManager.loadAllByYear() }
    val holidays = remember(entriesByYear) { entriesByYear.values.flatten() }
    val todayEntries = remember(entriesByYear, pageDate) {
        HolidayEntries.entriesForDate(entriesByYear, pageDate)
    }
    val briefing = remember(pageDate, holidays, todayEntries) {
        DailyBriefingResolver.resolve(pageDate, holidays, todayEntries)
    }
    val allExams = LocalAllExams.current
    val situation = remember(
        pageDate, now, briefing, allExams, courses, sectionTimes, morningSections, afternoonSections,
    ) {
        BriefingSituationResolver.resolve(
            date = pageDate,
            now = now,
            briefing = briefing,
            exams = allExams,
            courses = courses,
            sectionTimes = sectionTimes,
            morningSections = morningSections,
            afternoonSections = afternoonSections,
        )
    }
    // 不放进 remember：L10n 在组合期读语言快照，切语言才能即时重排。
    val text = buildBriefingText(situation, briefing)
    val decors = briefingDecors(pageDate, situation.identity, briefing)
    val holiday = situation.identity as? BriefingDateIdentity.Holiday

    BlurCard(
        surfaceOpacity = surfaceOpacity,
        modifier = Modifier.fillMaxWidth(),
        glassBackdrop = glassBackdrop,
        glassStyle = glassStyle,
    ) {
        val companion = LocalMascot.current != null && MascotPrefs.enabled
        val decorated = decors.isNotEmpty()
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = if (decorated) 76.dp else 0.dp)) {
            // 只给节日插画留出卡尾，窄屏、大字号下将插画放在正文下方。
            val stacked = decorated && maxWidth - 16.dp - BriefingDecorReserve <
                with(LocalDensity.current) { 18.sp.toDp() * 9 }
            if (companion) {
                BriefingMascotAnchor(Modifier.align(Alignment.TopStart))
            }
            if (decorated) {
                BriefingDecorBackdrop(
                    decors = decors,
                    isDark = isAppDarkTheme(),
                    dayIndex = holiday?.dayIndex ?: 0,
                    totalDays = holiday?.totalDays ?: 0,
                    modifier = Modifier.matchParentSize(),
                    stacked = stacked,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        top = 16.dp,
                        end = if (decorated && !stacked) BriefingDecorReserve else 16.dp,
                        bottom = if (stacked) 76.dp else 16.dp,
                    )
            ) {
                Text(
                    text = text.statement,
                    style = NexioTheme.textStyles.body1.copy(fontSize = 18.sp),
                    fontWeight = FontWeight.Medium,
                    color = NexioTheme.colorScheme.onSurface,
                )
                if (text.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = text.note,
                        style = NexioTheme.textStyles.body2.copy(fontSize = 14.sp),
                        color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }
}

// 小奈由主页浮层绘制，这里只定位。中心压在卡片上沿，脸靠着左上圆角，正文始终整行排版。
@Composable
internal fun BriefingMascotAnchor(modifier: Modifier) {
    MascotAnchor(0, modifier.offset(x = (-7).dp, y = (-19).dp).size(40.dp),
        active = LocalTodayActive.current)
}
