/** 今日课程桌面小组件提供者 (2×2 标准版) */
package com.haooz.chedule.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.createBitmap
import com.haooz.chedule.R
import com.haooz.chedule.data.WidgetWallpaperStore
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.CourseTimeResolver
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.repo.ScheduleWeekContent
import com.haooz.chedule.data.util.CourseTimeSpan
import com.haooz.chedule.i18n.AndroidWidgetStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.reminder.CourseReminderHelper
import java.util.Calendar

class TodayCourseWidgetProviderStandard : AppWidgetProvider() {

    companion object {
        const val ACTION_UPDATE_WIDGET = "com.haooz.chedule.UPDATE_TODAY_WIDGET_STANDARD"

        /** ColorOS 会把 2×2 小部件内容整体放大的反补偿倍率 */
        private const val COLOR_OS_CONTENT_SCALE = 0.92f

        private val dotIds = listOf(
            R.id.widget_dot1, R.id.widget_dot2, R.id.widget_dot3, R.id.widget_dot4,
            R.id.widget_dot5, R.id.widget_dot6, R.id.widget_dot7, R.id.widget_dot8
        )

        fun updateAllWidgets(context: Context) {
            val intent = Intent(context, TodayCourseWidgetProviderStandard::class.java).apply {
                action = ACTION_UPDATE_WIDGET
            }
            context.sendBroadcast(intent)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE_WIDGET) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, TodayCourseWidgetProviderStandard::class.java)
            )
            onUpdate(context, appWidgetManager, appWidgetIds)
        }
    }

    private fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val repository = CourseRepository()
        val appearance = WidgetWallpaperStore.loadAppearance(WidgetWallpaperStore.KEY_SMALL)
        val dark = WidgetWallpaperRender.resolveDark(context, WidgetWallpaperStore.KEY_SMALL)
        val monet = WidgetMonetColors.palette(context, dark)

        val currentWeek = repository.getLiveTeachingWeek()
        val todayCourses = CourseReminderHelper.getTodayCourses()

        val calendar = Calendar.getInstance()
        val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)

        val isNextDayReminderEnabled = repository.getNextDayReminder()
        val reminderMinutes = repository.getNextDayReminderHour() * 60 + repository.getNextDayReminderMinute()
        val todayCoursesFinished = if (todayCourses.isNotEmpty()) {
            val lastEndTime = CourseReminderHelper.getLatestCourseEndTime(todayCourses, repository)
            if (lastEndTime != null) {
                val parts = lastEndTime.split(":")
                if (parts.size == 2) {
                    val endMinutes = (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0)
                    currentMinutes >= endMinutes
                } else true
            } else true
        } else true
        val showTomorrow = isNextDayReminderEnabled && currentMinutes >= reminderMinutes && todayCoursesFinished

        val dayNames = listOf(
            CommonStr.weekdayMon(), CommonStr.weekdayTue(), CommonStr.weekdayWed(),
            CommonStr.weekdayThu(), CommonStr.weekdayFri(), CommonStr.weekdaySat(),
            CommonStr.weekdaySun()
        )
        // 今日/明日统一走 resolveDaySchedule：节假日末日例外按节次保留课程、调休按映射查课
        val resolution = CourseReminderHelper.resolveDaySchedule(forTomorrow = showTomorrow)
        val targetWeek = resolution.displayWeek
        val targetCourses = resolution.courses

        val totalWeeks = repository.getTotalWeeks()
        val weeksWithContent = ScheduleWeekContent.weeksWithContent(repository)
        val isHoliday = ScheduleWeekContent.isHoliday(currentWeek, totalWeeks, weeksWithContent)

        val titleText = if (showTomorrow) {
            AndroidWidgetStr.tomorrow()
        } else {
            // 今日也用日历日，避免调休日标题写成映射星期
            dayNames[(resolution.calendarDayOfWeek - 1).coerceIn(0, 6)]
        }
        val weekText = when {
            isHoliday -> AndroidWidgetStr.onBreak()
            currentWeek < 1 -> AndroidWidgetStr.notStarted()
            else -> CommonStr.weekN(targetWeek)
        }

        val displayCourse: Course?
        val remainingCourses: List<Course>
        val allCourses: List<Course>
        val emptyText: String
        val startTime: String
        val endTime: String
        val remainingCount: Int
        val dotCourses: List<Course>

        if (showTomorrow) {
            displayCourse = targetCourses.firstOrNull()
            remainingCourses = targetCourses.drop(1)
            allCourses = targetCourses
        } else {
            val unfinishedCourses = todayCourses.filter { course ->
                val end = getCourseEndTime(course, repository) ?: return@filter false
                val endParts = end.split(":")
                if (endParts.size == 2) {
                    val endMinutes = (endParts[0].toIntOrNull() ?: 0) * 60 + (endParts[1].toIntOrNull() ?: 0)
                    endMinutes > currentMinutes
                } else false
            }
            displayCourse = unfinishedCourses.firstOrNull()
            remainingCourses = unfinishedCourses.drop(1)
            allCourses = unfinishedCourses
        }

        if (displayCourse != null) {
            emptyText = ""
            startTime = getCourseStartTime(displayCourse, repository) ?: ""
            endTime = getCourseEndTime(displayCourse, repository) ?: ""
            remainingCount = remainingCourses.size
            dotCourses = if (!showTomorrow) {
                val startParts = startTime.split(":")
                val endParts = endTime.split(":")
                if (startParts.size == 2 && endParts.size == 2) {
                    val startMin = (startParts[0].toIntOrNull() ?: 0) * 60 + (startParts[1].toIntOrNull() ?: 0)
                    val endMin = (endParts[0].toIntOrNull() ?: 0) * 60 + (endParts[1].toIntOrNull() ?: 0)
                    if (CourseTimeSpan.isActiveAt(startMin, endMin, currentMinutes)) {
                        allCourses.filter { it.id != displayCourse.id }
                    } else allCourses
                } else allCourses
            } else allCourses
        } else {
            emptyText = when {
                isHoliday -> AndroidWidgetStr.vacationNoClasses()
                currentWeek < 1 -> AndroidWidgetStr.semesterNotStarted()
                resolution.isHolidayDate -> AndroidWidgetStr.vacationNoClasses()
                showTomorrow -> AndroidWidgetStr.noClassesTomorrow()
                todayCourses.isEmpty() -> AndroidWidgetStr.noClassesToday()
                else -> AndroidWidgetStr.allClassesFinished()
            }
            startTime = ""
            endTime = ""
            remainingCount = -1
            dotCourses = emptyList()
        }

        val paddingMode = repository.getWidgetPaddingMode()
        val inCourse = displayCourse != null && run {
            val sp = startTime.split(":")
            val ep = endTime.split(":")
            sp.size == 2 && ep.size == 2 && CourseTimeSpan.isActiveAt(
                (sp[0].toIntOrNull() ?: 0) * 60 + (sp[1].toIntOrNull() ?: 0),
                (ep[0].toIntOrNull() ?: 0) * 60 + (ep[1].toIntOrNull() ?: 0),
                currentMinutes,
            )
        }
        val signature = buildString {
            append(dark).append('|').append(paddingMode)
            append('|').append(WidgetWallpaperRender.signaturePart(WidgetWallpaperStore.KEY_SMALL))
            append('|').append(WidgetMonetColors.signature(monet))
            append('|').append(
                WidgetWallpaperRender.sizeSignature(
                    appWidgetManager, appWidgetId, WidgetWallpaperRender.WidgetSize(110, 110)
                )
            )
            append('|').append(titleText).append('|').append(weekText)
            if (displayCourse != null) {
                append('|').append(displayCourse.id).append('|').append(displayCourse.name)
                append('|').append(startTime).append('|').append(endTime)
                append('|').append(displayCourse.classroom)
                append('|').append(remainingCount).append('|').append(if (inCourse) "in" else "out")
                append('|').append(dotCourses.joinToString(",") { "${it.id}:${it.colorRes}" })
            } else {
                append('|').append(emptyText)
            }
        }
        if (WidgetUpdateCache.shouldSkip("today_std_$appWidgetId", signature)) return

        fun buildViews(size: WidgetWallpaperRender.WidgetSize): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today_course_standard)
        val (insetTopDp, insetBottomDp) = applyWidgetMode(views, context, repository)
        // 外层圆角：HyperOS（小米系）按系统规范 24dp，其余 20dp
        val containerBackground = if (WidgetTextSizes.isXiaomi) {
            R.drawable.widget_today_course_background_xiaomi
        } else {
            R.drawable.widget_today_course_background
        }
        views.setInt(R.id.widget_today_container, "setBackgroundResource", containerBackground)
        WidgetWallpaperRender.apply(
            views = views,
            context = context,
            key = WidgetWallpaperStore.KEY_SMALL,
            appWidgetId = appWidgetId,
            imageId = R.id.widget_wallpaper,
            containerId = R.id.widget_today_container,
            normalBackgroundRes = containerBackground,
            insetTopDp = insetTopDp,
            insetBottomDp = insetBottomDp,
            monet = monet,
        )
        // ColorOS 上 2×2 的内容会被整体放大，按 0.85 倍反补偿（字号与间距一起）
        val contentScale = if (WidgetTextSizes.isColorOs) COLOR_OS_CONTENT_SCALE else 1f
        WidgetTextSizes.applyTodayCourse(views, contentScale * appearance.textScale)
        if (WidgetWallpaperRender.hasWallpaper(WidgetWallpaperStore.KEY_SMALL) || monet != null) {
            WidgetTextSizes.applyTextColors(views, context, dark, courseReminder = false, monet = monet)
        }
        applyScaledMetrics(views, context, contentScale)
        views.setTextViewText(R.id.widget_title, titleText)
        views.setTextViewText(R.id.widget_week, weekText)

        if (displayCourse != null) {
            views.setViewVisibility(R.id.widget_course_content, View.VISIBLE)
            views.setViewVisibility(R.id.widget_empty, View.GONE)

            views.setTextViewText(R.id.widget_course_name, displayCourse.name)
            views.setTextViewText(R.id.widget_course_time, "$startTime-$endTime")
            views.setTextViewText(R.id.widget_course_location, displayCourse.classroom)

            val remainingText = if (remainingCount > 0) AndroidWidgetStr.moreClassesN(remainingCount) else AndroidWidgetStr.noOtherClasses()
            views.setTextViewText(R.id.widget_remaining_text, remainingText)

            for (i in dotIds.indices) {
                if (i < dotCourses.size) {
                    views.setViewVisibility(dotIds[i], View.VISIBLE)
                    views.setImageViewBitmap(
                        dotIds[i],
                        createCircleBitmap(context, dotCourses[i].colorRes.toInt(), contentScale)
                    )
                } else {
                    views.setViewVisibility(dotIds[i], View.GONE)
                }
            }
        } else {
            views.setViewVisibility(R.id.widget_course_content, View.GONE)
            views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
            views.setTextViewText(R.id.widget_empty_text, emptyText)
            for (dotId in dotIds) {
                views.setViewVisibility(dotId, View.GONE)
            }
        }

        // 任意位置点击 = 打开应用 + 刷新全部小部件
        views.setOnClickPendingIntent(
            R.id.widget_standard_root,
            WidgetClickHelper.launchAndRefreshPending(context)
        )

            return views
        }
        val sizes = WidgetWallpaperRender.renderSizes(
            manager = appWidgetManager,
            appWidgetId = appWidgetId,
            fallback = WidgetWallpaperRender.WidgetSize(110, 110),
        )
        appWidgetManager.updateAppWidget(
            appWidgetId,
            WidgetWallpaperRender.responsiveViews(sizes.map { it to buildViews(it) }),
        )
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        // 拉伸/缩放：尺寸变了必须重建（签名里也带了尺寸，这里再兜一层）
        WidgetUpdateCache.invalidateWidget("today_std_$appWidgetId")
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetUpdateCache.invalidateWidget("today_std_$it") }
    }

    private fun applyWidgetMode(
        views: RemoteViews,
        context: Context,
        repository: CourseRepository
    ): Pair<Float, Float> {
        // 0=标准(0/0), 1=4×6(12/14), 2=4×7(8/10), 3=4×6无字(21/5), 4=4×7无字(17/2)
        val (top, bottom) = when (repository.getWidgetPaddingMode()) {
            1 -> 12f to 14f
            2 -> 8f to 10f
            3 -> 21f to 5f
            4 -> 17f to 2f
            else -> 0f to 0f
        }
        views.setViewPadding(
            R.id.widget_standard_root,
            0,
            WidgetTextSizes.dpToPx(context, top).toInt(),
            0,
            WidgetTextSizes.dpToPx(context, bottom).toInt()
        )
        return top to bottom
    }

    /**
     * 间距随倍率缩放（与字号一起），用于 ColorOS 的反补偿。
     * 每次都显式下发全部数值：回到 1× 时会覆盖回原始值，不残留上次的缩放。
     */
    private fun applyScaledMetrics(views: RemoteViews, context: Context, scale: Float) {
        val unit = TypedValue.COMPLEX_UNIT_DIP
        // setViewPadding 的带单位重载是 API 37 才有的，这里统一用 px 版（API 1 起即可用）
        fun px(value: Float): Int = WidgetTextSizes.dpToPx(context, value * scale).toInt()
        fun margin(id: Int, type: Int, dp: Float) {
            views.setLayoutMarginCompat(id, type, dp * scale, unit)
        }

        views.setViewPadding(R.id.widget_today_container, px(10f), px(12f), px(10f), px(12f))
        margin(R.id.widget_header, RemoteViews.MARGIN_START, 4f)
        margin(R.id.widget_header, RemoteViews.MARGIN_END, 4f)
        margin(R.id.widget_header, RemoteViews.MARGIN_BOTTOM, 8f)
        views.setViewPadding(R.id.widget_course_name, px(4f), 0, 0, px(4f))
        margin(R.id.widget_course_name, RemoteViews.MARGIN_BOTTOM, 4f)
        dotIds.forEach { dot ->
            views.setLayoutWidthCompat(dot, 7f * scale, unit)
            views.setLayoutHeightCompat(dot, 7f * scale, unit)
        }
    }

    /**
     * 色球位图：整张图就是一个圆，四角留透明。
     *
     * 以前是「整张填不透明卡片底色，再在上面画圆」—— 卡片底色是半透明的，
     * 那四个角就是四个纯色方尖，会从圆边上戳出来。
     */
    private fun createCircleBitmap(context: Context, color: Int, scale: Float = 1f): Bitmap {
        val size = (7 * scale * WidgetTextSizes.deviceDensity(context)).toInt().coerceAtLeast(1)
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        return bitmap
    }

    private fun getCourseStartTime(course: Course, repository: CourseRepository): String? =
        CourseTimeResolver.getStartTime(course, repository)

    private fun getCourseEndTime(course: Course, repository: CourseRepository): String? =
        CourseTimeResolver.getEndTime(course, repository)

    /** "HH:mm" -> 分钟数，用于排序；null/非法返回 Int.MAX_VALUE 排到末尾 */
    private fun String?.toMinutes(): Int {
        if (this.isNullOrBlank()) return Int.MAX_VALUE
        val parts = this.split(":")
        if (parts.size != 2) return Int.MAX_VALUE
        val h = parts[0].toIntOrNull() ?: return Int.MAX_VALUE
        val m = parts[1].toIntOrNull() ?: return Int.MAX_VALUE
        return h * 60 + m
    }
}
