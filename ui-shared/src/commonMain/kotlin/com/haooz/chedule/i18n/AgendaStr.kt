package com.haooz.chedule.i18n

/**
 * 日程（事项）文案。
 *
 * 「日程」用的是系统日历里的那个词，与「课程」并列出现在添加弹窗顶部的分段控件上；
 * 不在别处另造「事项 / 待办」等同义词，避免同一个东西三个叫法。
 */
object AgendaStr {

    // ── 类型分段控件 ──
    val typeCourse = L("课程", "Class", "課程", "課程", "授業")
    val typeAgenda = L("日程", "Event", "日程", "日程", "予定")

    // ── 弹窗标题 ──
    val addAgenda = L("添加日程", "New event", "新增日程", "新增日程", "予定を追加")
    val editAgenda = L("编辑日程", "Edit event", "編輯日程", "編輯日程", "予定を編集")

    // ── 表单字段 ──
    val title = L("名称", "Title", "名稱", "名稱", "タイトル")
    val location = L("地点", "Location", "地點", "地點", "場所")
    val date = L("日期", "Date", "日期", "日期", "日付")
    val time = L("时间", "Time", "時間", "時間", "時刻")
    val note = L("备注", "Note", "備註", "備註", "メモ")
    val color = L("日程颜色", "Event Color", "日程顏色", "日程顏色", "予定の色")

    // ── 提醒：写进系统日历事件的 Reminders，本应用不另行调度通知 ──
    val reminder = L("提醒", "Reminder", "提醒", "提醒", "リマインダー")
    val reminderOff = L("不提醒", "No reminder", "不提醒", "不提醒", "通知しない")
    val reminderAtStart = L("日程开始时", "At start time", "日程開始時", "日程開始時", "予定開始時")
    val reminderCustom = L("自定义", "Custom", "自訂", "自訂", "カスタム")
    /** 轮盘右侧的单位；英文用小写单词，与 iOS 日历的写法一致。 */
    val reminderUnitMinute = L("分钟", "minute", "分鐘", "分鐘", "分")
    val reminderUnitHour = L("小时", "hour", "小時", "小時", "時間")
    val reminderUnitDay = L("天", "day", "天", "天", "日")
    // 提前量整句由语言自己拼，中英的词序与空格没法靠模板统一
    val reminderLeadMinute = L("提前 %d 分钟", "%d min before", "提前 %d 分鐘", "提前 %d 分鐘", "%d 分前")
    val reminderLeadHour = L("提前 %d 小时", "%d hr before", "提前 %d 小時", "提前 %d 小時", "%d 時間前")
    val reminderLeadDay = L("提前 %d 天", "%d days before", "提前 %d 天", "提前 %d 天", "%d 日前")

    // ── 校验与删除 ──
    val enterTitle = L("请填写日程名称", "Enter a title", "請填寫日程名稱", "請填寫日程名稱", "予定のタイトルを入力してください")
    /** 日程要落进系统日历（提醒只能挂在日历事件上），没授权就不让保存。 */
    val calendarPermissionRequired = L(
        "需要日历权限才能添加日程",
        "Calendar access is required to add events",
        "需要日曆權限才能新增日程",
        "需要日曆權限才能新增日程",
        "予定の追加にはカレンダーへのアクセス権限が必要です"
    )
    val deleteAgenda = L("删除日程", "Delete event", "刪除日程", "刪除日程", "予定を削除")
    val deleteAgendaConfirm = L(
        "删除「%s」？该操作不可撤销。",
        "Delete \"%s\"? This cannot be undone.",
        "刪除「%s」？此操作無法復原。",
        "刪除「%s」？此操作無法復原。",
        "「%s」を削除しますか？この操作は取り消せません。"
    )

    // ── 日期显示：中文「12月4日」，英文由 [dateWithWeek] 自行拼「Dec 4」 ──
    val monthDay = L("%d月%d日", "%d/%d", "%d月%d日", "%d月%d日", "%d月%d日")
    /** 日历标题「2026年12月」。 */
    val yearMonth = L("%d年%d月", "%d/%d", "%d年%d月", "%d年%d月", "%d年%d月")
    val prevMonth = L("上个月", "Previous month", "上個月", "上個月", "前の月")
    val nextMonth = L("下个月", "Next month", "下個月", "下個月", "次の月")

    /** 英文月份缩写；其它语言不用它，直接走 [monthDay]。 */
    private val enMonths = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    /**
     * 星期前缀：中文要「周五」，日文的「金」和英文的「Fri」自己就够，留空。
     *
     * 日历顶部的列头仍用单字（`CourseEditStr.dayLabels`），只有正文日期才带这个前缀。
     */
    val weekdayPrefix = L("周", "", "週", "週", "")

    /** 日期 + 星期（星期标签由调用方给出，见 `CourseEditStr.dayLabels`）。 */
    fun dateWithWeek(month: Int, day: Int, weekday: String): String {
        val md = if (AppLanguage.resolved == AppLang.EN) {
            "${enMonths[(month - 1).coerceIn(0, 11)]} $day"
        } else {
            monthDay(month, day)
        }
        return "$md $weekday"
    }
}
