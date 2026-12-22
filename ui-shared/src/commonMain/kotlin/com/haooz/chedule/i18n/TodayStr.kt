package com.haooz.chedule.i18n

/**
 * 今日页（日期 pager / 课程列表 / 跳转日期弹窗）文案；简报卡文案见 TodayBriefingStr。
 * 课程行状态机内部状态键（"未开始/进行中/已结束/未知"）保留在 TodayScreen，参与多处比较与写入故不本地化；仅展示处经本命名空间取词。
 */
object TodayStr {

    // ── 课程行状态 ──
    val notStarted = L("未开始", "Not started", "未開始", "未開始", "未開始")
    val inClass = L("正在进行", "In progress", "正在進行", "正在進行", "進行中")
    val ended = L("已结束", "Ended", "已結束", "已結束", "終了しました")

    // ── 冲突课程组头（今日页完整列出冲突课，只在组前标一次） ──
    val conflictHeader = Lp("时间冲突 · %d 门", "Time conflict · %d course", "Time conflict · %d courses", "時間衝突 · %d 門", "時間衝突 · %d 門", "時間の重複 · %d 科目")

    // ── 节次时间缺省时的兜底显示 ──
    val sectionRange = L("第%d-%d节", "Periods %d–%d", "第%d-%d節", "第%d-%d節", "第%d〜%d時限")

    // ── 跳转日期弹窗 ──
    val jumpToDate = L("跳转日期", "Jump to Date", "跳轉日期", "跳轉日期", "日付に移動")
    val yearN = L("%d年", "%d", "%d年", "%d年", "%d年")
    val monthN = L("%d月", "%d", "%d月", "%d月", "%d月")

    // ── 课程分组标题 ──
    val morningClasses = L("上午课程", "Morning classes", "上午課程", "上午課程", "午前の授業")
    val afternoonClasses = L("下午课程", "Afternoon classes", "下午課程", "下午課程", "午後の授業")
    val eveningClasses = L("晚上课程", "Evening classes", "晚上課程", "晚上課程", "夜の授業")

    // ── 空态 ──
    val holidayTodayRest = L("今天是假期，好好休息吧！", "It's a holiday today — enjoy the break!", "今天是假期，好好休息吧！", "今天是假期，好好休息吧！", "今日は休日です。ゆっくり休んでください！")
    val holidayOtherDay = L("这天是假期", "It's a holiday", "這天是假期", "這天是假期", "この日は休日です")
    val noCourseTodayRest = L("今天没有课程，好好休息吧！", "No classes today — enjoy the break!", "今天沒有課程，好好休息吧！", "今天沒有課程，好好休息吧！", "今日は授業がありません。ゆっくり休んでください！")
    val noCourseOtherDay = L("这天没有课程", "No classes on this day", "這天沒有課程", "這天沒有課程", "この日に授業はありません")
}
