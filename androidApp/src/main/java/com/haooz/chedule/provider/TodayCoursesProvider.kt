package com.haooz.chedule.provider

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.haooz.chedule.i18n.AndroidWidgetStr
import com.haooz.chedule.i18n.MiscStr
import com.haooz.chedule.widget.ThemeWidgetUnlock

/**
 * 已上架的主题商店小部件固定查询原课程 URI。保留列名和 MIME 类型，但不再对外提供课程。
 * /display 无行、/state 有一行时，三套旧布局都只绘制标题及居中的 empty_text。
 */
class TodayCoursesProvider : ContentProvider() {

    override fun onCreate(): Boolean = context != null

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val match = uriMatcher.match(uri)
        require(match == TODAY_COURSES || match == TOMORROW_COURSES || match == DISPLAY_COURSES || match == DISPLAY_STATE) {
            "Unsupported URI: $uri"
        }
        require(selection == null && selectionArgs == null) { "Selection is not supported" }

        val appContext = requireNotNull(context)
        val state = match == DISPLAY_STATE
        val allowed = if (state) STATE_COLUMNS else COURSE_COLUMNS
        val columns = projection?.toList() ?: allowed
        require(columns.all { it in allowed }) { "Unsupported column requested" }

        val cursor = MatrixCursor(columns.toTypedArray(), 1)
        if (state) {
            val message = if (COLUMN_EMPTY_TEXT in columns) unlockMessage(appContext) else ""
            val row = cursor.newRow()
            columns.forEach { column ->
                row.add(when (column) {
                    COLUMN_TITLE -> "Nexio"
                    COLUMN_WEEK_TEXT -> MiscStr.materialBest()
                    COLUMN_EMPTY_TEXT -> message
                    else -> 0 // show_tomorrow
                })
            }
        }
        cursor.setNotificationUri(
            appContext.contentResolver,
            Uri.parse(todayCoursesProviderCursorNotificationUri(uri.toString())),
        )
        return cursor
    }

    override fun getType(uri: Uri): String {
        val match = uriMatcher.match(uri)
        require(match == TODAY_COURSES || match == TOMORROW_COURSES || match == DISPLAY_COURSES || match == DISPLAY_STATE) {
            "Unsupported URI: $uri"
        }
        return if (match == DISPLAY_STATE) {
            "vnd.android.cursor.dir/vnd.com.haooz.chedule.course.state"
        } else {
            "vnd.android.cursor.dir/vnd.com.haooz.chedule.course"
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri = unsupportedWrite(uri)

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        unsupportedWrite(uri)

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = unsupportedWrite(uri)

    private fun <T> unsupportedWrite(uri: Uri): T =
        throw UnsupportedOperationException("$uri is read-only")

    private fun unlockMessage(context: Context): String {
        // 这个 Provider 必须导出供旧布局读取。普通应用不能靠直接查 URI 得到码或解锁状态。
        if (!isSystemWidgetHost(context)) return AndroidWidgetStr.requestGlassCode()
        if (ThemeWidgetUnlock.isUnlocked(context)) return AndroidWidgetStr.glassUnlocked()
        val code = ThemeWidgetUnlock.codeForHost() ?: return AndroidWidgetStr.requestGlassCode()
        return AndroidWidgetStr.glassCode(code)
    }

    @Suppress("DEPRECATION")
    private fun isSystemWidgetHost(context: Context): Boolean {
        val caller = callingPackage ?: return false
        if (caller != "com.miui.home" && caller != "com.miui.personalassistant") return false
        return try {
            val info = context.packageManager.getApplicationInfo(caller, 0)
            info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    companion object {
        const val AUTHORITY = "com.haooz.chedule.courses"
        const val PATH_TODAY = "today"
        const val PATH_TOMORROW = "tomorrow"
        const val PATH_DISPLAY = "display"
        const val PATH_STATE = "state"
        const val TODAY_COURSES = 1
        const val TOMORROW_COURSES = 2
        const val DISPLAY_COURSES = 3
        const val DISPLAY_STATE = 4

        const val COLUMN_ID = "id"
        const val COLUMN_NAME = "name"
        const val COLUMN_CLASSROOM = "classroom"
        const val COLUMN_TEACHER = "teacher"
        const val COLUMN_START_SECTION = "start_section"
        const val COLUMN_END_SECTION = "end_section"
        const val COLUMN_SECTION_TEXT = "section_text"
        const val COLUMN_START_TIME = "start_time"
        const val COLUMN_END_TIME = "end_time"
        const val COLUMN_COLOR = "color"
        const val COLUMN_COLOR_INDEX = "color_index"
        const val COLUMN_IS_NOW = "is_now"
        const val COLUMN_REMAINING = "remaining"
        const val COLUMN_ROW_BG = "row_bg"
        const val COLUMN_SUB_TEXT = "sub_text"
        const val COLUMN_SUB_COLOR = "sub_color"
        const val COLUMN_REMAINING_TEXT = "remaining_text"
        const val COLUMN_TIME_RANGE = "time_range"
        const val COLUMN_LOCATION_TEACHER = "location_teacher"

        const val COLUMN_TITLE = "title"
        const val COLUMN_WEEK_TEXT = "week_text"
        const val COLUMN_EMPTY_TEXT = "empty_text"
        const val COLUMN_SHOW_TOMORROW = "show_tomorrow"

        val COURSE_COLUMNS = listOf(
            COLUMN_ID,
            COLUMN_NAME,
            COLUMN_CLASSROOM,
            COLUMN_TEACHER,
            COLUMN_START_SECTION,
            COLUMN_END_SECTION,
            COLUMN_SECTION_TEXT,
            COLUMN_START_TIME,
            COLUMN_END_TIME,
            COLUMN_COLOR,
            COLUMN_COLOR_INDEX,
            COLUMN_IS_NOW,
            COLUMN_REMAINING,
            COLUMN_ROW_BG,
            COLUMN_SUB_TEXT,
            COLUMN_SUB_COLOR,
            COLUMN_REMAINING_TEXT,
            COLUMN_TIME_RANGE,
            COLUMN_LOCATION_TEACHER,
        )

        val STATE_COLUMNS = listOf(
            COLUMN_TITLE,
            COLUMN_WEEK_TEXT,
            COLUMN_EMPTY_TEXT,
            COLUMN_SHOW_TOMORROW,
        )

        val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, PATH_TODAY, TODAY_COURSES)
            addURI(AUTHORITY, PATH_TOMORROW, TOMORROW_COURSES)
            addURI(AUTHORITY, PATH_DISPLAY, DISPLAY_COURSES)
            addURI(AUTHORITY, PATH_STATE, DISPLAY_STATE)
        }

        fun notifyUnlockChanged(context: Context) {
            dispatchTodayCoursesProviderNotifications(context.packageName) { uri ->
                context.contentResolver.notifyChange(Uri.parse(uri), null)
            }
        }
    }
}

internal fun todayCoursesProviderNotificationUris(packageName: String): List<String> =
    listOf("today", "tomorrow", "display", "state").map { path ->
        "content://$packageName.courses/$path"
    }

internal fun todayCoursesProviderCursorNotificationUri(requestUri: String): String =
    requestUri.substringBefore('#').substringBefore('?')

internal fun dispatchTodayCoursesProviderNotifications(
    packageName: String,
    notifyChange: (String) -> Unit,
) {
    todayCoursesProviderNotificationUris(packageName).forEach(notifyChange)
}
