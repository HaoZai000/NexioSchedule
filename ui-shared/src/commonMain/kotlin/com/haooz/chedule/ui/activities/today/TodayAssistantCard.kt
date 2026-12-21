package com.haooz.chedule.ui.activities.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.util.coursePeriodCompleted
import com.haooz.chedule.data.util.coursePeriodOngoing
import com.haooz.chedule.data.util.millisBetween
import com.haooz.chedule.data.util.nowLocalTime
import com.haooz.chedule.data.util.parseHourMinute
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.AssistantStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.ui.activities.classschedule.toCardCourse
import com.haooz.chedule.ui.components.ExamTicket
import com.haooz.nexioui.progressbar.ProgressBar
import com.haooz.chedule.ui.components.LocalNestedHorizontalPagerBounds
import com.haooz.chedule.ui.components.PagerPageIndicator
import com.haooz.chedule.ui.components.WeatherAlertBadge
import com.haooz.chedule.weather.WeatherAlert
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberWeatherVisible
import com.haooz.chedule.uishared.resources.Res
import com.haooz.chedule.uishared.resources.ic_widget_location
import com.haooz.chedule.uishared.resources.icon_cloudy
import com.haooz.chedule.uishared.resources.icon_cloudy_night
import com.haooz.chedule.uishared.resources.icon_float_dirt
import com.haooz.chedule.uishared.resources.icon_heavy_rain
import com.haooz.chedule.uishared.resources.icon_heavy_snow
import com.haooz.chedule.uishared.resources.icon_fog
import com.haooz.chedule.uishared.resources.icon_fog_night
import com.haooz.chedule.uishared.resources.icon_ice_rain
import com.haooz.chedule.uishared.resources.icon_light_rain
import com.haooz.chedule.uishared.resources.icon_light_snow
import com.haooz.chedule.uishared.resources.icon_moderate_rain
import com.haooz.chedule.uishared.resources.icon_moderate_snow
import com.haooz.chedule.uishared.resources.icon_overcast
import com.haooz.chedule.uishared.resources.icon_pm_dirt
import com.haooz.chedule.uishared.resources.icon_rain_snow
import com.haooz.chedule.uishared.resources.icon_sand
import com.haooz.chedule.uishared.resources.icon_sunny
import com.haooz.chedule.uishared.resources.icon_sunny_night
import com.haooz.chedule.uishared.resources.icon_t_storm
import com.haooz.chedule.ui.components.LocalSoftGlassSurface
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.material3.Icon
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronForward
import com.haooz.nexioui.theme.NexioTheme

/**
 * 中文现象文本 → 图标，按关键词匹配（枚举会落后于各源的词表）、强度从重到轻判断。
 * 没有风/未知图标，大风与空现象走中性云，避免兜底成"晴"。
 */
internal fun weatherIconRes(type: String, isNight: Boolean = false): DrawableResource = when {
    type.contains("冰雹") || type.contains("雷") -> Res.drawable.icon_t_storm
    // 「冻雨」「冻毛毛雨」都算冻雨；必须排在"雨"之前
    type.contains("冻") -> Res.drawable.icon_ice_rain
    type.contains("雨夹雪") -> Res.drawable.icon_rain_snow
    type.contains("霾") -> Res.drawable.icon_pm_dirt
    type.contains("沙尘") || type.contains("扬沙") -> Res.drawable.icon_sand
    type.contains("浮尘") -> Res.drawable.icon_float_dirt
    type.contains("雾") -> if (isNight) Res.drawable.icon_fog_night else Res.drawable.icon_fog
    type.contains("暴雨") || type.contains("大雨") -> Res.drawable.icon_heavy_rain
    type.contains("中雨") -> Res.drawable.icon_moderate_rain
    type.contains("小雨") || type.contains("阵雨") || type.contains("雨") -> Res.drawable.icon_light_rain
    type.contains("暴雪") || type.contains("大雪") -> Res.drawable.icon_heavy_snow
    type.contains("中雪") -> Res.drawable.icon_moderate_snow
    type.contains("小雪") || type.contains("阵雪") || type.contains("雪") -> Res.drawable.icon_light_snow
    // 国标 33（大风）手上没有风图标，用中性云顶一下，至少不像"晴"
    type.contains("风") -> Res.drawable.icon_overcast
    type.contains("阴") -> Res.drawable.icon_overcast
    type.contains("多云") -> if (isNight) Res.drawable.icon_cloudy_night else Res.drawable.icon_cloudy
    type.contains("晴") -> if (isNight) Res.drawable.icon_sunny_night else Res.drawable.icon_sunny
    else -> Res.drawable.icon_overcast
}
/** 天气图标（普通 painterResource，不依赖平台图形栈）。 */
@Composable
private fun WeatherIcon(
    resource: DrawableResource,
    size: Dp,
) {
    Image(
        painter = painterResource(resource),
        contentDescription = null,
        modifier = Modifier.size(size),
    )
}

/** 状态徽标：胶囊底 + 主题色文字。 */
@Composable
private fun StatusBadge(text: String) {
    val accent = NexioTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .background(accent.copy(alpha = 0.14f), ContinuousCapsule())
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = NexioTheme.textStyles.footnote1.copy(fontSize = 12.sp),
            fontWeight = FontWeight.Medium,
            color = accent,
            maxLines = 1
        )
    }
}

// 上下留白恒为 RULE_GAP；条本体高度与视效由 COUI 锥光组件自管
private val RULE_GAP = 10.dp
private val PagerEdgeFade = 16.dp

/**
 * 今日助手卡片的读条：COUI IntentSeekBar 锥光，1:1 移植。
 * 静止时是一条分割线，上课中长成带锥光的进度条；保留 percent(Int) 入参以贴合调用方数据。
 */
@Composable
private fun CourseRuleBar(percent: Int?) {
    ProgressBar(
        progress = percent?.let { it.coerceIn(0, 100) / 100f },
        color = NexioTheme.colorScheme.primary,
        foreground = NexioTheme.colorScheme.onSurfaceVariantActions,
        darkSurface = isAppDarkTheme(),
    )
}

private fun parseTime(timeStr: String): LocalTime? {
    return try {
        parseHourMinute(timeStr)
    } catch (_: Exception) {
        null
    }
}
data class WeatherData(
    val temperature: Float = Float.NaN,
    val weatherType: String = "",
    val sunset: String = "",
    val sunrise: String = "",
    val notice: String = "",
    /** 当前最高级别的气象预警；无预警为 null。 */
    val alert: WeatherAlert? = null,
    val loaded: Boolean = false,
    val needsLocation: Boolean = false,
    val apiError: Boolean = false
) {
    fun isNight(): Boolean {
        if (sunset.isBlank() || sunrise.isBlank()) return false
        val now = nowLocalTime()
        val sunsetTime = parseTime(sunset.substringAfter("T")) ?: return false
        val sunriseTime = parseTime(sunrise.substringAfter("T")) ?: return false
        return now > sunsetTime || now < sunriseTime
    }
}

/** 卡片的一页：进行中的课各有自己的倒计时；空档时只有一页「下节课」。 */
private data class CourseStatusPage(
    /** null = 当前无课；占位页让卡片高度与动画走同一条路径。 */
    val course: Course?,
    val label: String,
    val timeMessage: String,
    val progressPercent: Int?,
    /** 进行中课的结束时刻；下一节课页为 null。 */
    val end: LocalTime?,
    val ongoing: Boolean,
)

private data class CourseStatus(
    val pages: List<CourseStatusPage> = emptyList(),
    val currentCourse: Course? = null,
    val nextCourse: Course? = null,
    /** 最早下课的结束时刻；跨过该时刻时触发下课庆祝 */
    val currentEnd: LocalTime? = null,
)

/** 上课进度按整数百分比量化：一节课约 27 秒才跨 1%，进度条看起来仍连续。 */
private fun progressPercentOf(range: CourseTimeRange, now: LocalTime): Int {
    // 起止相同按满 24 小时处理，与 CourseTimeSpan 的口径一致
    val total = millisBetween(range.start, range.end, allowRollover = true)
        .takeIf { it > 0L } ?: (24L * 60L * 60L * 1000L)
    val elapsed = millisBetween(range.start, now, allowRollover = true)
    return ((elapsed * 100L) / total).coerceIn(0L, 100L).toInt()
}

@Composable
private fun rememberCourseStatus(
    courses: List<Course>,
    sectionTimes: Map<Int, String>
): CourseStatus {
    // 与 generateSmartTip 共用按开始时刻排序的区间，避免状态栏与提示语指向不同课程
    val ranges = remember(courses, sectionTimes) {
        buildCourseTimeRanges(courses, sectionTimes, sortByStart = true)
    }
    fun statusAt(now: LocalTime): CourseStatus {
        // 开始含、结束不含，避免整点卡在「正在上课」；跨午夜课由 coursePeriodOngoing 兜住
        // 最先下课的排在第一页，打开卡片先看到最该处理的一门
        val ongoing = ranges.filter { coursePeriodOngoing(it.start, it.end, now) }
            .sortedBy { millisBetween(now, it.end, allowRollover = true) }
        val next = ranges.find { now < it.start }
        val pages = buildList {
            ongoing.forEach { range ->
                val index = size + 1
                add(
                    CourseStatusPage(
                        course = range.course,
                        label = if (ongoing.size > 1) {
                            AssistantStr.inClassPage(index, ongoing.size)
                        } else AssistantStr.inClass(),
                        timeMessage = formatRemainingUntil(now, range.end, isCountdownToStart = false),
                        progressPercent = progressPercentOf(range, now),
                        end = range.end,
                        ongoing = true,
                    )
                )
            }
            if (ongoing.isEmpty() && next != null) {
                add(
                    CourseStatusPage(
                        course = next.course,
                        label = AssistantStr.nextClass(),
                        timeMessage = formatRemainingUntil(now, next.start, isCountdownToStart = true),
                        progressPercent = null,
                        end = null,
                        ongoing = false,
                    )
                )
            }
            // 空档也留一页：分页高度与退场动画走同一条路径，不用另一套空状态布局
            if (ongoing.isEmpty() && next == null) {
                add(CourseStatusPage(null, "", "", null, null, false))
            }
        }
        val primaryEnd = ongoing.map { it.end }.minOrNull()
        return CourseStatus(
            pages = pages,
            currentCourse = ongoing.firstOrNull()?.course,
            nextCourse = next?.course,
            currentEnd = primaryEnd,
        )
    }
    // 初值当场算出来：留空会让新组合的卡先闪一帧「当前没有课程」（借位页 / 首次进页都踩得到）
    var status by remember(courses, sectionTimes) { mutableStateOf(statusAt(nowLocalTime())) }
    LaunchedEffect(ranges) {
        while (true) {
            val newStatus = statusAt(nowLocalTime())
            // 未变化不写状态，避免每秒重组
            if (newStatus != status) status = newStatus
            delay(1000L.milliseconds)
        }
    }
    return status
}

/** 最后一分钟切换为秒级，其余仍用分钟口径。 */
private fun formatRemainingUntil(
    from: LocalTime,
    to: LocalTime,
    isCountdownToStart: Boolean
): String {
    val remainMillis = millisBetween(from, to, allowRollover = true)
    if (remainMillis < 0L) return if (isCountdownToStart) AssistantStr.alreadyStarted() else AssistantStr.alreadyEnded()
    if (remainMillis < 60_000L) {
        val seconds = ((remainMillis + 999L) / 1000L).toInt().coerceIn(1, 60)
        return if (isCountdownToStart) AssistantStr.secondsToStart(seconds) else AssistantStr.secondsLeft(seconds)
    }
    // 直接复用已算出的毫秒差，不再多算一次 millisBetween
    val duration = formatCountdownMinutes(ceilMinutesOf(remainMillis))
    return if (isCountdownToStart) AssistantStr.durationToStart(duration)
    else AssistantStr.durationLeft(duration)
}
private data class CourseTimeRange(
    val course: Course,
    val start: LocalTime,
    val end: LocalTime
)
private fun buildCourseTimeRanges(
    courses: List<Course>,
    sectionTimes: Map<Int, String>,
    sortByStart: Boolean = true
): List<CourseTimeRange> {
    val ranges = courses.mapNotNull { course ->
        val startStr = course.getEffectiveStartTime(sectionTimes) ?: return@mapNotNull null
        val endStr = course.getEffectiveEndTime(sectionTimes) ?: return@mapNotNull null
        val start = parseTime(startStr) ?: return@mapNotNull null
        val end = parseTime(endStr) ?: return@mapNotNull null
        CourseTimeRange(course, start, end)
    }
    return if (sortByStart) ranges.sortedBy { it.start } else ranges
}

// 向上取整，与顶部倒计时、系统岛倒计时共用同一套「剩余分钟」口径
private fun ceilMinutesOf(remainMillis: Long): Int =
    if (remainMillis <= 0L) 0 else ((remainMillis + 59_999L) / 60_000L).toInt()

private fun ceilMinutesUntil(from: LocalTime, to: LocalTime): Int =
    ceilMinutesOf(millisBetween(from, to, allowRollover = true))

private fun formatCountdownMinutes(minutes: Int): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return when {
        hours > 0 && mins > 0 -> AssistantStr.durationHourMinute(hours, mins)
        hours > 0 -> AssistantStr.durationHour(hours)
        else -> AssistantStr.durationMinute(minutes)
    }
}

// 同一时段内固定一条（不随每秒 tick 乱跳），种子混了日期 + 会话盐 ⇒ 换天/重进就换句
private fun pickTip(variants: List<String>, seed: Int): String {
    if (variants.isEmpty()) return ""
    // 乘法打散再取模：相邻 seed 不会落成同一下标
    val mixed = (seed.toLong() * 2_654_435_761L + 0x9E37_79B9L) and 0x7FFF_FFFFL
    return variants[(mixed % variants.size).toInt()]
}

/** 阶段标识：分钟未变但阶段切换（整点下课等）时也能触发提示重算。 */
private fun smartTipPhaseKey(
    courses: List<Course>,
    sectionTimes: Map<Int, String>,
    now: LocalTime
): String {
    val ranges = buildCourseTimeRanges(courses, sectionTimes)
    val ongoing = ranges.filter { coursePeriodOngoing(it.start, it.end, now) }
    val primary = ongoing.minByOrNull { millisBetween(now, it.end, allowRollover = true) }
    val next = ranges.find { now < it.start }
    val prev = ranges.lastOrNull { coursePeriodCompleted(it.start, it.end, now) }
    return when {
        primary != null -> "ongoing:${primary.end}:${ongoing.size}"
        prev != null && next != null -> "break:${next.start}"
        prev != null && next == null -> "done"
        next != null -> "before:${next.start}"
        ranges.isEmpty() && courses.isNotEmpty() -> "missing:${courses.size}"
        else -> "free:${now.hour}"
    }
}

/** 智能提醒文案：按时段/课间/课前分档轮换；分钟数一律交给顶部倒计时，不在这里重复。 */
private fun generateSmartTip(
    courses: List<Course>,
    tomorrowCourses: List<Course>,
    sectionTimes: Map<Int, String>,
    morningSections: Int,
    afternoonSections: Int,
    /** 会话盐：每次进入今日页换一次随机数，避免每次打开都是同一句 */
    salt: Int = 0,
    /** 明日预告是否可显示：与今日页提前翻页同一口径，未开次日提醒或未到提醒时间则不缀明日文案。 */
    tomorrowNoteVisible: Boolean = false,
): String? {
    val now = nowLocalTime()
    // 日期入种子：同样的钟点，昨天和今天不说同一句
    val dayKey = todayLocalDate().toEpochDays().toInt()
    fun seedOf(bucket: Int): Int = salt * 3607 + dayKey * 7919 + now.hour * 31 + bucket
    val ranges = buildCourseTimeRanges(courses, sectionTimes)
    val tomorrowRanges = buildCourseTimeRanges(tomorrowCourses, sectionTimes)

    fun roomOf(course: Course): String =
        course.classroom.ifBlank { AssistantStr.roomTbd() }

    fun tomorrowNote(): String {
        if (!tomorrowNoteVisible) return ""
        val n = tomorrowCourses.size
        if (n == 0) return AssistantStr.tomorrowFree()
        val first = tomorrowRanges.firstOrNull()?.course
        val firstLine = if (first != null) AssistantStr.tomorrowStartsWith(first.name) else AssistantStr.tomorrowFirstTbd()
        return AssistantStr.tomorrowCount(n, firstLine)
    }

    if (ranges.isEmpty()) {
        // 时间残缺时避免误报「今天没课」
        if (courses.isNotEmpty()) {
            return pickTip(
                listOf(
                    AssistantStr.timesMissingFillFirst(courses.size),
                    AssistantStr.timesMissingNoCountdown(courses.size),
                    AssistantStr.timesMissingFixIt(courses.size)
                ),
                seed = seedOf(0)
            )
        }
        val hour = now.hour
        val note = tomorrowNote()
        val pool = when (hour) {
            in 5..8 -> listOf(
                AssistantStr.freeMorningAlarm(),
                AssistantStr.freeMorningBed(),
                AssistantStr.freeMorningSleepIn()
            )
            in 9..11 -> listOf(
                AssistantStr.freeAmPlanIt(),
                AssistantStr.freeAmLibrary(),
                AssistantStr.freeAmPrecious()
            )
            in 12..13 -> listOf(
                AssistantStr.freeNoonMeals(),
                AssistantStr.freeNoonStomach(),
                AssistantStr.freeNoonFreedom()
            )
            in 14..17 -> listOf(
                AssistantStr.freePmRealWork(),
                AssistantStr.freePmSunshine(),
                AssistantStr.freePmProgressBar()
            )
            in 18..21 -> listOf(
                AssistantStr.freeEveUnwind(),
                AssistantStr.freeEvePhone(),
                AssistantStr.freeEveStayUp()
            )
            in 22..23 -> listOf(
                AssistantStr.freeNightWrapUp(),
                AssistantStr.freeNightSleep(),
                AssistantStr.freeNightFaceYourself()
            )
            else -> listOf(AssistantStr.noClassToday())
        }
        return pickTip(pool, seed = seedOf(0)) + note
    }

    val ongoing = ranges.filter { coursePeriodOngoing(it.start, it.end, now) }
    val primary = ongoing.minByOrNull { millisBetween(now, it.end, allowRollover = true) }
    val next = ranges.find { now < it.start }
    val prev = ranges.lastOrNull { coursePeriodCompleted(it.start, it.end, now) }

    val totalCount = courses.size
    val validCount = ranges.size
    val missingTimeCount = (totalCount - validCount).coerceAtLeast(0)

    return when {
        // 上课中：按「课上到哪一段」分档，剩余时间交给顶部倒计时
        primary != null -> {
            // 重叠时以最后下课的一门为基准，别在还有课上着时说「课间」；单门课时口径不变
            val boundary = if (ongoing.size > 1) {
                ongoing.maxByOrNull { millisBetween(now, it.end, allowRollover = true) } ?: primary
            } else primary
            val nextAfter = if (boundary.end > boundary.start) {
                ranges.find { it.start > boundary.end }
            } else null
            val gap = nextAfter?.let { ceilMinutesUntil(boundary.end, it.start) }
            val gapPart = when {
                gap != null && gap <= 3 -> AssistantStr.gapBackToBack()
                gap != null && gap <= 10 -> AssistantStr.gapQuickRefuel()
                gap != null && gap <= 15 -> AssistantStr.gapCatchBreath()
                gap != null && gap <= 30 -> AssistantStr.gapLeaveRoom()
                else -> ""
            }
            val remaining = ceilMinutesUntil(now, primary.end)
            val pool = when {
                remaining <= 1 -> listOf(
                    AssistantStr.endWrapUpNow(),
                    AssistantStr.endAtTheBell(),
                    AssistantStr.endFinalSeconds()
                )
                remaining <= 5 -> listOf(
                    AssistantStr.endWindDown(),
                    AssistantStr.endPackUp(),
                    AssistantStr.endHangIn()
                )
                remaining <= 15 -> listOf(
                    AssistantStr.ongoingSecondHalf(),
                    AssistantStr.ongoingKeyPart(),
                    AssistantStr.ongoingKeepRhythm()
                )
                remaining <= 45 -> listOf(
                    AssistantStr.ongoingMidClass(),
                    AssistantStr.ongoingOwnPace(),
                    AssistantStr.ongoingNoEarlyDone()
                )
                else -> listOf(
                    AssistantStr.ongoingJustStarted(),
                    AssistantStr.ongoingSaveFocus(),
                    AssistantStr.ongoingLongStretch()
                )
            }
            // 文案不含数字，轮换粒度粗一档：15 分钟才换一句
            pickTip(pool, seed = seedOf(remaining / 15)) + gapPart
        }

        // 课间：只说走到哪一步 + 下节去向，分钟数交给顶部倒计时
        prev != null && next != null -> {
            val remainToNext = ceilMinutesUntil(now, next.start)
            val room = roomOf(next.course)
            val name = next.course.name
            val pool = when {
                remainToNext <= 1 -> listOf(
                    AssistantStr.breakGrabSeat(),
                    AssistantStr.breakBellAboutToRing(),
                    AssistantStr.breakZeroBuffer()
                )
                remainToNext <= 5 -> listOf(
                    AssistantStr.breakHeadBack(room),
                    AssistantStr.breakDontCutClose(room),
                    AssistantStr.breakOnYourFeet(room)
                )
                remainToNext <= 10 -> listOf(
                    AssistantStr.breakWatchTheClock(room),
                    AssistantStr.breakClassWaiting(room, name),
                    AssistantStr.breakPlanRoute(room)
                )
                remainToNext <= 20 -> listOf(
                    AssistantStr.breakNextRoom(room),
                    AssistantStr.breakChill(name, room),
                    AssistantStr.breakNoNewStarts()
                )
                remainToNext <= 45 -> listOf(
                    AssistantStr.breakDontWander(room),
                    AssistantStr.breakLongBreak(name),
                    AssistantStr.breakRecover()
                )
                else -> listOf(
                    AssistantStr.breakOwnRhythm(),
                    AssistantStr.breakBigGap(name, room),
                    AssistantStr.breakTimeYours()
                )
            }
            pickTip(pool, seed = seedOf(remainToNext / 10))
        }

        // 今天课已上完：分母只算填了时间的课，缺时间单独缀一句
        prev != null && next == null -> {
            val completedCount = ranges.count { coursePeriodCompleted(it.start, it.end, now) }
            val pool = when {
                completedCount >= validCount -> listOf(
                    AssistantStr.doneClaimKnowledge(completedCount),
                    AssistantStr.doneNextLevel(completedCount),
                    AssistantStr.doneOffClock(completedCount)
                )
                else -> listOf(
                    AssistantStr.doneOnPlan(completedCount, validCount),
                    AssistantStr.doneProgress(completedCount, validCount),
                    AssistantStr.doneSteadyFinish()
                )
            }
            val missingSuffix =
                if (missingTimeCount > 0) AssistantStr.timesMissingSuffix(missingTimeCount) else ""
            pickTip(pool, seed = seedOf(0)) + tomorrowNote() + missingSuffix
        }

        // 还没上课：按「离上课还有多远」分档；冲刺用精确毫秒，避免 ceil 把 <1 分钟吞成 1
        next != null -> {
            val remainToNextMs = millisBetween(now, next.start, allowRollover = true)
            val minutes = ceilMinutesOf(remainToNextMs)
            val room = roomOf(next.course)
            val name = next.course.name
            val hour = now.hour
            val dayPlanPool = when {
                validCount >= 5 -> listOf(
                    AssistantStr.planHeavy(validCount),
                    AssistantStr.planHeavyRation(validCount),
                    AssistantStr.planHeavyBattery(validCount)
                )
                validCount >= 3 -> listOf(
                    AssistantStr.planNormal(validCount),
                    AssistantStr.planNormalPace(validCount),
                    AssistantStr.planNormalFollow(validCount)
                )
                else -> listOf(
                    AssistantStr.planFewDontFloat(validCount),
                    AssistantStr.planFewSpendWisely(validCount),
                    AssistantStr.planLightDay(validCount)
                )
            }
            val dayPlan = pickTip(dayPlanPool, seed = seedOf(1))
            val tip = when {
                remainToNextMs <= 60_000L -> pickTip(
                    listOf(
                        AssistantStr.rushHurryIn(room),
                        AssistantStr.rushBellRinging(room),
                        AssistantStr.rushStraightIn(name)
                    ),
                    seed = seedOf(0)
                )
                minutes <= 5 -> pickTip(
                    listOf(
                        AssistantStr.first1KeepPace(room),
                        AssistantStr.first1NoSprint(room),
                        AssistantStr.first1TakeSeat(room)
                    ),
                    seed = seedOf(1)
                )
                minutes <= 15 -> pickTip(
                    listOf(
                        AssistantStr.first5NoDawdle(room),
                        AssistantStr.first5SteadyWalk(room),
                        AssistantStr.first5LeaveNow(room)
                    ),
                    seed = seedOf(minutes / 5)
                )
                minutes <= 30 -> pickTip(
                    listOf(
                        AssistantStr.first15HeadOut(room),
                        AssistantStr.first15RouteSet(name),
                        AssistantStr.first15Buffer(room)
                    ),
                    seed = seedOf(minutes / 15)
                )
                minutes <= 90 -> pickTip(
                    listOf(
                        AssistantStr.first30GetReady(dayPlan, room),
                        AssistantStr.first30PackUp(dayPlan, name),
                        AssistantStr.first30WarmUp(dayPlan)
                    ),
                    seed = seedOf(minutes / 15)
                )
                minutes <= 180 -> pickTip(
                    listOf(
                        AssistantStr.first90Room(dayPlan, room),
                        AssistantStr.first90Until(dayPlan, name),
                        AssistantStr.first90NoRush(dayPlan)
                    ),
                    seed = seedOf(minutes / 15)
                )
                else -> pickTip(
                    listOf(
                        AssistantStr.firstFarHours(dayPlan),
                        AssistantStr.firstFarOwnRhythm(dayPlan),
                        AssistantStr.firstFarDontCrash(dayPlan)
                    ),
                    seed = seedOf(minutes / 15)
                )
            }
            // 后续时段预告只在候场宽裕 (>20 分钟) 时给，别在冲刺时添乱、拉长文案
            val periodHint = if (minutes > 20) {
                val afternoonCount = courses.count {
                    it.periodIndex(sectionTimes, morningSections, afternoonSections) == Course.PERIOD_AFTERNOON
                }
                val eveningCount = courses.count {
                    it.periodIndex(sectionTimes, morningSections, afternoonSections) == Course.PERIOD_EVENING
                }
                when {
                    afternoonCount > 0 && hour in 12..13 -> AssistantStr.hintAfternoonMore(afternoonCount)
                    eveningCount > 0 && hour in 14..17 -> AssistantStr.hintEveningMore(eveningCount)
                    else -> ""
                }
            } else ""
            tip + periodHint
        }

        else -> pickTip(
            listOf(
                AssistantStr.readyFollowSchedule(totalCount),
                AssistantStr.readyDayPlanned(totalCount),
                AssistantStr.readyScheduleSet(totalCount)
            ),
            seed = seedOf(0)
        )
    }
}

@Composable
private fun CoursePageContent(
    page: CourseStatusPage,
    isExam: Boolean,
    showClassroom: Boolean,
    showTeacher: Boolean,
    accent: Color,
    nameStyle: TextStyle,
    metaStyle: TextStyle,
    countdownStyle: TextStyle,
    emptyName: String,
) {
    // Pager 把 pageContent 的每个顶层节点当成一页横排，必须自己收成一个 Column
    Column(modifier = Modifier.fillMaxWidth()) {
        if (isExam || page.label.isNotBlank() || page.timeMessage.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isExam) ExamTicket(tint = accent)
                else if (page.label.isNotBlank()) StatusBadge(text = page.label)
                if (page.timeMessage.isNotBlank()) {
                    Text(
                        text = page.timeMessage,
                        style = countdownStyle,
                        fontWeight = FontWeight.Medium,
                        color = accent,
                        textAlign = TextAlign.End,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Text(
            text = page.course?.name ?: emptyName,
            style = nameStyle,
            fontWeight = FontWeight.SemiBold,
            color = NexioTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        val meta = if (isExam) page.course?.todayExamMeta(showClassroom).orEmpty() else buildString {
            val location = if (showClassroom) page.course?.classroom.orEmpty() else ""
            val teacher = if (showTeacher) page.course?.teacher.orEmpty() else ""
            if (location.isNotBlank()) append(location)
            if (location.isNotBlank() && teacher.isNotBlank()) append("｜")
            if (teacher.isNotBlank()) append(teacher)
        }
        if (meta.isNotBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = meta,
                style = metaStyle,
                color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = if (isExam) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(RULE_GAP))
        CourseRuleBar(percent = page.progressPercent)
        Spacer(modifier = Modifier.height(RULE_GAP))
    }
}

@Composable
fun TodayAssistantCard(
    /** 天气与定位状态：宿主用自己的平台能力算好后传入（Android=LocationManager，iOS=CoreLocation） */
    weather: WeatherData,
    hasLocationPermission: Boolean,
    onRequestLocation: () -> Unit,
    courses: List<Course>,
    tomorrowCourses: List<Course> = emptyList(),
    /** 明日预告是否可显示：与今日页提前翻页同一口径，未传时不缀明日文案。 */
    tomorrowNoteVisible: Boolean = false,
    sectionTimes: Map<Int, String>,
    morningSections: Int,
    afternoonSections: Int,
    showClassroom: Boolean = true,
    showTeacher: Boolean = true,
    surfaceOpacity: Float,
    /** 今日页实时采样源；从 TodayAssistantCardData 透传，null 时走原静态壁纸。 */
    glassBackdrop: GlassBackdrop? = null,
    glassStyle: SoftGlassStyle? = null,
    /** 下课烟花（Android = FireworksOverlay，依赖 LocalContext/nanoTime）；null = 该端无此效果 */
    fireworksOverlay: (@Composable (trigger: Int, modifier: Modifier) -> Unit)? = null,
    /** 点击天气行进入天气详情页；null = 该端还没接详情页（此时整行不可点） */
    onOpenWeather: (() -> Unit)? = null,
) {
    // 考试参与倒计时，但不参与「还有几节课」这类基于课程数量的提示。
    val exams = LocalTodayExams.current
    val schedule = remember(courses, exams, AppLanguage.resolved) {
        if (exams.isEmpty()) courses else courses + exams.values.map { it.toCardCourse(inlineNote = false) }
    }
    val courseStatus = rememberCourseStatus(schedule, sectionTimes)
    // 「显示天气」关闭时天气行不渲染，卡片底部留白要跟顶部对齐
    val showWeather = rememberWeatherVisible()
    // 徽标、倒计时、进度条、柔光共用同一支强调色，避免多色打架
    val accent = NexioTheme.colorScheme.primary
    val density = LocalDensity.current
    val pages = courseStatus.pages
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val pagerScope = rememberCoroutineScope()
    // 报告内层 Pager 的屏幕区域，外层翻日手势从这里经过时把手势留给内层
    val nestedPagerBounds = LocalNestedHorizontalPagerBounds.current
    DisposableEffect(nestedPagerBounds) {
        onDispose { nestedPagerBounds.bounds = null }
    }
    LaunchedEffect(pages.map { it.course?.id ?: "empty" }.joinToString()) {
        val target = pagerState.currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        if (target != pagerState.currentPage) pagerState.animateScrollToPage(target)
    }
    val pageIndex = pagerState.currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    // TextStyle.copy 会新建对象，按主题记一次，别每次重组都重建
    val textStyles = NexioTheme.textStyles
    val nameStyle = remember(textStyles) { textStyles.body1.copy(fontSize = 18.sp) }
    val metaStyle = remember(textStyles) { textStyles.body2.copy(fontSize = 13.sp) }
    val countdownStyle = remember(textStyles) { textStyles.footnote1.copy(fontSize = 13.sp) }
    // 柔光跟着当前页走；全部上完后该状态是「当前没有课程」，回落会留下散不掉的残留色
    val tintCourse = pages.getOrNull(pageIndex)?.course ?: courseStatus.currentCourse ?: courseStatus.nextCourse
    val isDarkTheme = isAppDarkTheme()
    val tintTarget = remember(tintCourse, isDarkTheme) {
        tintCourse?.let { course ->
            lerp(Color(course.colorRes), Color.White, if (isDarkTheme) 0.4f else 0.55f)
        }
    }
    // 颜色收起同理：留住最后一次颜色跟着 420ms 淡出（普通数组，不进快照）
    val tintLast = remember { arrayOfNulls<Color>(1) }
    if (tintTarget != null) tintLast[0] = tintTarget
    val tintColor = tintTarget ?: tintLast[0]
    val tintFade = animateFloatAsState(
        targetValue = if (tintTarget != null) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "assistantTintFade"
    )
    // 有玻璃时底子是从壁纸采样来的、比较杂，渐变要浓一档才立得住
    val tintAlpha = if (LocalSoftGlassSurface.current != null) 0.24f else 0.1f
    val tintBrush = remember(tintColor, tintAlpha) {
        tintColor?.let { color ->
            Brush.verticalGradient(
                0f to Color.Transparent,
                // 上半卡保持干净，只在下半段渐入
                0.4f to Color.Transparent,
                1f to color.copy(alpha = tintAlpha)
            )
        }
    }
    var smartTip by remember { mutableStateOf("") }
    // 盐放 remember：每次进今日页换一次，同一时段重进也能换句；现算会每秒跳
    val tipSalt = remember { kotlin.random.Random.nextInt() }
    // 分钟变化或阶段切换（整点下课等）任一满足就重算，避免卡在上一阶段 60 秒
    val selectedExam = pages.getOrNull(pageIndex)?.course?.id?.let { exams[it] }
    LaunchedEffect(courses, tomorrowCourses, sectionTimes, morningSections, afternoonSections, selectedExam, exams) {
        if (selectedExam != null || (courses.isEmpty() && exams.isNotEmpty())) {
            smartTip = selectedExam?.let { "${it.startTime} – ${it.endTime}" }.orEmpty()
            return@LaunchedEffect
        }
        var lastKey = ""
        while (true) {
            val now = nowLocalTime()
            val minute = now.hour * 60 + now.minute
            val key = "$minute|${smartTipPhaseKey(courses, sectionTimes, now)}"
            if (key != lastKey) {
                lastKey = key
                val newTip = generateSmartTip(
                    courses, tomorrowCourses, sectionTimes, morningSections, afternoonSections,
                    tipSalt, tomorrowNoteVisible,
                ).orEmpty()
                if (newTip != smartTip) smartTip = newTip
            }
            delay(1_000L.milliseconds)
        }
    }

    var fireworksTrigger by remember { mutableIntStateOf(0) }
    var lastCurrentEnd by remember { mutableStateOf<LocalTime?>(null) }
    // 只在「今天最后一节课」下课瞬间触发；中途下课/回看历史不触发
    LaunchedEffect(courseStatus.currentEnd) {
        val prevEnd = lastCurrentEnd
        lastCurrentEnd = courseStatus.currentEnd
        if (prevEnd == null) return@LaunchedEffect
        if (courseStatus.currentEnd == prevEnd) return@LaunchedEffect
        val justEndedMillis = millisBetween(prevEnd, nowLocalTime())
        if (justEndedMillis !in 0L..2500L) return@LaunchedEffect
        // 最后一节结束后：无当前课、也无下一节
        val isLastOfDay = courseStatus.currentCourse == null && courseStatus.nextCourse == null
        if (isLastOfDay) {
            fireworksTrigger++
        }
    }

    // 不挂 animateContentSize：它会按目标尺寸裁内容，高度变化交给各行动画收拢
    Box(modifier = Modifier.fillMaxWidth()) {
        BlurCard(
            surfaceOpacity = surfaceOpacity,
            modifier = Modifier.fillMaxWidth(),
            glassBackdrop = glassBackdrop,
            glassStyle = glassStyle,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // 渐变画在内容之下、玻璃面之上；alpha 在绘制期读，淡出只失效绘制
                    .drawBehind { tintBrush?.let { drawRect(it, alpha = tintFade.value) } }
                    .padding(
                        top = 14.dp,
                        bottom = if (showWeather) 10.dp else 14.dp,
                    )
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { nestedPagerBounds.bounds = it.boundsInRoot() }
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            // 左右各 16dp 让内容自身淡出，不画卡片色，避免玻璃下露出实色
                            val fade = with(density) { PagerEdgeFade.toPx() }
                                .coerceAtMost(size.width / 3f) / size.width.coerceAtLeast(1f)
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0f to Color.Transparent,
                                        fade * 0.5f to Color.Black.copy(alpha = 0.25f),
                                        fade to Color.Black,
                                        1f - fade to Color.Black,
                                        1f - fade * 0.5f to Color.Black.copy(alpha = 0.25f),
                                        1f to Color.Transparent,
                                    ),
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    verticalAlignment = Alignment.Top,
                    pageSpacing = 32.dp,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = pages.size > 1,
                    key = { index -> pages.getOrNull(index)?.course?.id ?: "empty-$index" },
                ) { index ->
                    pages.getOrNull(index)?.let { page ->
                        CoursePageContent(
                            page = page,
                            isExam = page.course?.id?.let { it in exams } == true,
                            showClassroom = showClassroom,
                            showTeacher = showTeacher,
                            accent = accent,
                            nameStyle = nameStyle,
                            metaStyle = metaStyle,
                            countdownStyle = countdownStyle,
                            emptyName = if (schedule.isEmpty()) {
                                AssistantStr.noCourseTodayRest()
                            } else {
                                AssistantStr.noCourseNow()
                            },
                        )
                    }
                }
                if (pages.size > 1) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        PagerPageIndicator(
                            pageCount = pages.size,
                            position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                            onSelect = { target ->
                                pagerScope.launch { pagerState.animateScrollToPage(target) }
                            },
                            modifier = Modifier.height(12.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 文案会换、行数跟着变：AnimatedContent + clip = false 让高度随字走且不裁
                    AnimatedContent(
                        targetState = smartTip,
                        transitionSpec = {
                            (fadeIn(tween(240)) togetherWith fadeOut(tween(160)))
                                .using(
                                    SizeTransform(clip = false) { _, _ ->
                                        tween(300, easing = FastOutSlowInEasing)
                                    }
                                )
                        },
                        label = "assistantTip"
                    ) { tip ->
                        if (tip.isNotBlank()) {
                            Text(
                                text = tip,
                                style = textStyles.body2,
                                color = NexioTheme.colorScheme.onSurface
                            )
                        }
                    }
                    // 整行可点 = 天气详情入口。
                    if (showWeather) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = if (onOpenWeather != null) {
                            Modifier
                                .clip(ContinuousRoundedRectangle(8.dp))
                                .clickable(onClick = onOpenWeather)
                                .padding(vertical = 2.dp, horizontal = 2.dp)
                        } else {
                            Modifier
                        }
                    ) {
                        if (weather.loaded && !weather.temperature.isNaN()) {
                            WeatherIcon(
                                resource = weatherIconRes(weather.weatherType, weather.isNight()),
                                size = 23.dp,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                // 兜底字段可能为空：别拼出「7°C 雾 · 」这种挂着的分隔符
                                text = buildString {
                                    append("${weather.temperature.toInt()}°C ${weather.weatherType}")
                                    if (weather.notice.isNotBlank()) append(" · ${weather.notice}")
                                },
                                style = textStyles.body2,
                                color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                // weight 只吃剩余空间、不撑满，箭头才会紧跟在文字尾部
                                modifier = Modifier.weight(1f, fill = false),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            weather.alert?.let { alert ->
                                Spacer(modifier = Modifier.width(6.dp))
                                WeatherAlertBadge(alert = alert)
                            }
                            if (onOpenWeather != null) {
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = NexioIcons.ChevronForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = NexioTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        } else if (weather.needsLocation) {
                            Box(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(Res.drawable.ic_widget_location),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (hasLocationPermission) {
                                            AssistantStr.locationFailedTapRetry()
                                        } else {
                                            AssistantStr.locationPermissionNeeded()
                                        },
                                        style = textStyles.body2,
                                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                        modifier = Modifier.clickable { onRequestLocation() }
                                    )
                                }
                            }
                        } else if (weather.apiError) {
                            Box(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(Res.drawable.ic_widget_location),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = AssistantStr.weatherServiceTapRetry(),
                                        style = textStyles.body2,
                                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                        modifier = Modifier.clickable { onRequestLocation() }
                                    )
                                }
                            }
                        } else {
                            WeatherIcon(
                                resource = Res.drawable.icon_overcast,
                                size = 23.dp,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = CommonStr.loading(),
                                style = textStyles.body2,
                                color = NexioTheme.colorScheme.onSurfaceVariantActions
                            )
                        }
                    }
                    }
                }
            }
        }
        fireworksOverlay?.invoke(
            fireworksTrigger,
            Modifier
                .matchParentSize()
                .graphicsLayer { clip = false },
        )
    }
}
