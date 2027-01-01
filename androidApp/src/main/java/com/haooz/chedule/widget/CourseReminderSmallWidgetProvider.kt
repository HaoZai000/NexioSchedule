/** 课程提醒桌面小组件提供者 (2×2：取「今明课程」左半边，只展示今天的课) */
package com.haooz.chedule.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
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

class CourseReminderSmallWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_UPDATE_WIDGET = "com.haooz.chedule.UPDATE_WIDGET_COURSE_REMINDER_SMALL"

        /** ColorOS 上 2×2 内容会被整体放大，按与今日课程一致的倍率反补偿 */
        private const val COLOR_OS_CONTENT_SCALE = 0.92f

        private val cardIds = intArrayOf(R.id.widget_course1, R.id.widget_course2)
        private val nameIds = intArrayOf(R.id.widget_name1, R.id.widget_name2)
        private val timeIds = intArrayOf(R.id.widget_course_time1, R.id.widget_course_time2)
        private val infoIds = intArrayOf(R.id.widget_info1, R.id.widget_info2)
        private val colorIds = intArrayOf(R.id.widget_color1, R.id.widget_color2)

        fun updateAllWidgets(context: Context) {
            val intent = Intent(context, CourseReminderSmallWidgetProvider::class.java).apply {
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

    /** 拉伸/缩放后卡片数要重算，系统不会为此再发一次 onUpdate */
    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        WidgetUpdateCache.invalidateWidget(cacheKey(appWidgetId))
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        WidgetUpdateCache.invalidateForSystemUpdate(intent, ::cacheKey)
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE_WIDGET) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, CourseReminderSmallWidgetProvider::class.java)
            )
            onUpdate(context, appWidgetManager, appWidgetIds)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetUpdateCache.invalidateWidget(cacheKey(it)) }
    }

    private fun cacheKey(appWidgetId: Int) = "course_reminder_small_$appWidgetId"

    private fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val repository = CourseRepository()
        // 与 4×2「课程提醒」同一份外观/壁纸：名字相同，自定义入口也应落在同一页
        val appearance = WidgetWallpaperStore.loadAppearance(WidgetWallpaperStore.KEY_TODAY)
        val dark = WidgetWallpaperRender.resolveDark(context, WidgetWallpaperStore.KEY_TODAY)
        val glass = XiaomiWidgetGlass.isActive(context, appWidgetManager, appWidgetId) &&
            !WidgetWallpaperRender.hasWallpaper(WidgetWallpaperStore.KEY_TODAY)
        val monet = if (glass) null else WidgetMonetColors.palette(context, dark)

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

        // 与今明版左列同一套解析：调休按映射查课，节假日末日按配置保留节次
        val resolution = CourseReminderHelper.resolveDaySchedule(forTomorrow = showTomorrow)
        val targetCourses = resolution.courses

        val totalWeeks = repository.getTotalWeeks()
        val weeksWithContent = ScheduleWeekContent.weeksWithContent(repository)
        val isHoliday = ScheduleWeekContent.isHoliday(currentWeek, totalWeeks, weeksWithContent)

        val dayNames = listOf(
            CommonStr.weekdayMon(), CommonStr.weekdayTue(), CommonStr.weekdayWed(),
            CommonStr.weekdayThu(), CommonStr.weekdayFri(), CommonStr.weekdaySat(),
            CommonStr.weekdaySun()
        )
        // 头行：左=周几（用日历日，周日补周二课也写周日）；明日提醒时与 2×2 单课程一致写「明日」
        val titleText = if (showTomorrow) {
            AndroidWidgetStr.tomorrow()
        } else {
            dayNames[resolution.calendarDayOfWeek - 1]
        }
        val weekText = when {
            isHoliday -> AndroidWidgetStr.onBreak()
            currentWeek < 1 -> AndroidWidgetStr.notStarted()
            else -> CommonStr.weekN(resolution.displayWeek)
        }

        val rowCount = widgetRowCount(appWidgetManager.getAppWidgetOptions(appWidgetId))

        val display = if (showTomorrow) {
            targetCourses.take(rowCount)
        } else {
            // 已结束的课不显示（与今明版左列一致）
            todayCourses.filter { course ->
                val end = getCourseEndTime(course, repository) ?: return@filter false
                val endParts = end.split(":")
                if (endParts.size == 2) {
                    val endMinutes = (endParts[0].toIntOrNull() ?: 0) * 60 + (endParts[1].toIntOrNull() ?: 0)
                    endMinutes > currentMinutes
                } else false
            }.take(rowCount)
        }

        data class CourseSlot(
            val id: String,
            val name: String,
            val timeText: String,
            val info: String,
            val color: Int,
            val active: Boolean
        )
        val slots = display.map { course ->
            val start = getCourseStartTime(course, repository) ?: ""
            val end = getCourseEndTime(course, repository) ?: ""
            val timeText = listOf(start, end).filter { it.isNotEmpty() }.joinToString("-")
            val startParts = start.split(":")
            val endParts = end.split(":")
            val active = if (!showTomorrow && startParts.size == 2 && endParts.size == 2) {
                CourseTimeSpan.isActiveAt(
                    (startParts[0].toIntOrNull() ?: 0) * 60 + (startParts[1].toIntOrNull() ?: 0),
                    (endParts[0].toIntOrNull() ?: 0) * 60 + (endParts[1].toIntOrNull() ?: 0),
                    currentMinutes,
                )
            } else false
            CourseSlot(course.id, course.name, timeText, buildCourseInfo(course), course.colorRes.toInt(), active)
        }

        val emptyText = if (slots.isEmpty()) {
            when {
                isHoliday -> AndroidWidgetStr.vacationNoClasses()
                currentWeek < 1 -> AndroidWidgetStr.semesterNotStarted()
                resolution.isHolidayDate -> AndroidWidgetStr.vacationNoClasses()
                showTomorrow -> AndroidWidgetStr.noClassesTomorrow()
                todayCourses.isEmpty() -> AndroidWidgetStr.noClassesToday()
                else -> AndroidWidgetStr.allClassesFinished()
            }
        } else ""

        val signature = buildString {
            append(dark).append('|').append(if (glass) "glass" else "solid").append('|').append(rowCount)
            append('|').append(titleText).append('|').append(weekText).append('|').append(emptyText)
            append('|').append(WidgetWallpaperRender.signaturePart(WidgetWallpaperStore.KEY_TODAY))
            append('|').append(WidgetMonetColors.signature(monet))
            append('|').append(
                WidgetWallpaperRender.sizeSignature(
                    appWidgetManager, appWidgetId, WidgetWallpaperRender.WidgetSize(110, 110)
                )
            )
            slots.forEach { slot ->
                append('|').append(slot.id).append(':').append(slot.name)
                    .append(':').append(slot.timeText).append(':').append(slot.info)
                    .append(':').append(slot.color).append(':').append(if (slot.active) 1 else 0)
            }
        }
        if (WidgetUpdateCache.shouldSkip(cacheKey(appWidgetId), signature)) return

        fun buildViews(size: WidgetWallpaperRender.WidgetSize): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_course_reminder_small)
            // 外层圆角：HyperOS（小米系）按系统规范 24dp，其余 20dp
            val containerBackground = if (WidgetTextSizes.isXiaomi) {
                R.drawable.widget_background_xiaomi
            } else {
                R.drawable.widget_background
            }
            views.setInt(R.id.widget_container, "setBackgroundResource", containerBackground)
            WidgetWallpaperRender.apply(
                views = views,
                context = context,
                key = WidgetWallpaperStore.KEY_TODAY,
                appWidgetId = appWidgetId,
                imageId = R.id.widget_wallpaper,
                containerId = R.id.widget_container,
                normalBackgroundRes = containerBackground,
                size = size,
                monet = monet,
                transparentBackground = glass,
            )
            val contentScale = if (WidgetTextSizes.isColorOs) COLOR_OS_CONTENT_SCALE else 1f
            WidgetTextSizes.applyCourseReminder(views, contentScale * appearance.textScale)
            if (WidgetWallpaperRender.hasWallpaper(WidgetWallpaperStore.KEY_TODAY) || monet != null) {
                WidgetTextSizes.applyTextColors(views, context, dark, courseReminder = true, monet = monet)
            }
            applyScaledMetrics(views, context, contentScale)
            views.setTextViewText(R.id.widget_title, titleText)
            views.setTextViewText(R.id.widget_week, weekText)

            val empty = slots.isEmpty()
            views.setViewVisibility(R.id.widget_empty_text, if (empty) View.VISIBLE else View.GONE)
            if (empty) views.setTextViewText(R.id.widget_empty_text, emptyText)

            cardIds.indices.forEach { index ->
                val inRange = !empty && index < rowCount
                views.setViewVisibility(cardIds[index], if (inRange) View.VISIBLE else View.GONE)
                if (!inRange) return@forEach
                val slot = slots.getOrNull(index)
                if (slot == null) {
                    // 只有一节课时第二张保留空卡片位，保证两卡布局稳定。
                    views.setViewVisibility(colorIds[index], View.GONE)
                    views.setViewVisibility(nameIds[index], View.GONE)
                    views.setViewVisibility(timeIds[index], View.GONE)
                    views.setViewVisibility(infoIds[index], View.GONE)
                    WidgetWallpaperRender.applyCardBackground(
                        views, cardIds[index], WidgetWallpaperStore.KEY_TODAY, dark,
                        active = false, monet = monet, jinming = true, translucent = glass,
                    )
                    return@forEach
                }
                views.setViewVisibility(nameIds[index], View.VISIBLE)
                views.setTextViewText(nameIds[index], slot.name)
                views.setTextViewText(timeIds[index], slot.timeText)
                views.setViewVisibility(timeIds[index], if (slot.timeText.isNotEmpty()) View.VISIBLE else View.GONE)
                views.setTextViewText(infoIds[index], slot.info)
                views.setViewVisibility(infoIds[index], if (slot.info.isNotEmpty()) View.VISIBLE else View.GONE)
                // 色条位图只有胶囊本身，四角透明；填底色会在半透明卡片上露出方角
                views.setBitmap(
                    colorIds[index], "setImageBitmap",
                    WidgetCourseHelpers.createColorBarBitmap(context, slot.color)
                )
                views.setViewVisibility(colorIds[index], View.VISIBLE)
                WidgetWallpaperRender.applyCardBackground(
                    views, cardIds[index], WidgetWallpaperStore.KEY_TODAY, dark,
                    active = slot.active, monet = monet, jinming = true, translucent = glass,
                )
            }

            // 任意位置点击 = 打开应用 + 刷新全部小部件
            views.setOnClickPendingIntent(
                android.R.id.background,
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

    /**
     * 小组件高度档位 → 卡片数：默认 2 张（2 格高实测 157dp）。
     * 低于 130dp 时三行卡片放不下，退化成 1 张拉满。
     */
    private fun widgetRowCount(options: android.os.Bundle): Int {
        val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 157)
        return if (heightDp >= 130) 2 else 1
    }

    /**
     * 间距随倍率缩放（与字号一起），用于 ColorOS 的反补偿。
     * 每次都显式下发全部数值：回到 1× 时覆盖回原始值，不残留上次的缩放。
     */
    private fun applyScaledMetrics(views: RemoteViews, context: Context, scale: Float) {
        val unit = TypedValue.COMPLEX_UNIT_DIP
        // setViewPadding 的带单位重载是 API 37 才有的，这里统一用 px 版（API 1 起即可用）
        fun px(value: Float): Int = WidgetTextSizes.dpToPx(context, value * scale).toInt()
        fun padding(id: Int, start: Float, top: Float, end: Float, bottom: Float) {
            views.setViewPadding(id, px(start), px(top), px(end), px(bottom))
        }
        fun margin(id: Int, type: Int, dp: Float) {
            views.setLayoutMarginCompat(id, type, dp * scale, unit)
        }

        padding(R.id.widget_container, 9f, 9f, 9f, 2f)
        margin(R.id.widget_header, RemoteViews.MARGIN_START, 4f)
        margin(R.id.widget_header, RemoteViews.MARGIN_END, 4f)
        margin(R.id.widget_header, RemoteViews.MARGIN_BOTTOM, 6f)

        cardIds.indices.forEach { index ->
            val card = cardIds[index]
            padding(card, 8f, 4f, 12f, 4f)
            margin(card, RemoteViews.MARGIN_BOTTOM, 7f)
            views.setLayoutWidthCompat(colorIds[index], 4f * scale, unit)
            margin(colorIds[index], RemoteViews.MARGIN_TOP, 6f)
            margin(colorIds[index], RemoteViews.MARGIN_BOTTOM, 6f)
        }
    }

    private fun getCourseStartTime(course: Course, repository: CourseRepository): String? =
        CourseTimeResolver.getStartTime(course, repository)

    private fun getCourseEndTime(course: Course, repository: CourseRepository): String? =
        CourseTimeResolver.getEndTime(course, repository)

    /** 第三行：教室｜教师，非空项间用「｜」分隔；节次信息由第二行时间承担 */
    private fun buildCourseInfo(course: Course): String = buildList {
        if (course.classroom.isNotEmpty()) add(course.classroom)
        if (course.teacher.isNotEmpty()) add(course.teacher)
    }.joinToString(AndroidWidgetStr.infoSeparator())
}
