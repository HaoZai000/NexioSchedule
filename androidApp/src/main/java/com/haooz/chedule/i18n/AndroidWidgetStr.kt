package com.haooz.chedule.i18n

/** 桌面小组件（RemoteViews）文案 */
object AndroidWidgetStr {
    val added = L("小部件已添加到桌面", "Widget added to Home screen", "小工具已新增至主畫面", "小工具已添加至主屏幕", "ホーム画面に追加しました")
    val allowShortcut = L(
        "请允许 Nexio 创建桌面快捷方式，返回后会自动重试。",
        "Allow Nexio to create Home screen shortcuts. Adding the widget will retry when you return.",
        "請允許 Nexio 建立主畫面捷徑，返回後會自動重試。",
        "請允許 Nexio 建立桌面捷徑，返回後會自動重試。",
        "Nexio にショートカットの作成を許可してください。戻ると自動的に再試行します。",
    )
    val addManually = L(
        "无法一键添加，请长按桌面空白处，在小部件列表中选择 Nexio。",
        "To add the widget, touch and hold an empty area on your Home screen and select Nexio under Widgets.",
        "無法直接新增，請長按主畫面空白處，在小工具列表中選擇 Nexio。",
        "無法直接添加，請長按主屏幕空白處，在小工具列表中選擇 Nexio。",
        "ホーム画面の空きスペースを長押しし、ウィジェット一覧から Nexio を選択してください。",
    )
    val tomorrow = L("明天", "Tomorrow", "明天", "明天", "明日")
    val tomorrowCourses = L("明日课程", "Tomorrow's classes", "明日課程", "明日課程", "明日の授業")
    val onBreak = L("放假中", "On break", "放假中", "放假中", "休暇中")
    val notStarted = L("未开始", "Not started", "未開始", "未開始", "未開始")
    val vacationNoClasses = L("假期中，暂无课程", "On break, no classes", "假期中，暫無課程", "假期中，暫無課程", "休暇中、授業はありません")
    val semesterNotStarted = L("学期暂未开始", "Semester not started yet", "學期暫未開始", "學期暫未開始", "学期はまだ始まっていません")
    val noClassesTomorrow = L("明日无课", "No classes tomorrow", "明日無課", "明日無課", "明日は授業なし")
    val noClassesToday = L("今日无课", "No classes today", "今日無課", "今日無課", "本日授業なし")
    val allClassesFinished = L("今日课程已上完", "Done for today", "今日課程已上完", "今日課程已上完", "今日の授業はすべて終了しました")
    val endsInN = L("%d分钟结束", "Ends in %d min", "%d分鐘結束", "%d分鐘結束", "あと%d分で終了")
    val moreClassesN = L("还有%d节课", "%d more classes", "還有%d節課", "還有%d節課", "あと%d限")
    val noOtherClasses = L("没有其他课程", "No other classes", "沒有其他課程", "沒有其他課程", "他の授業はありません")

    /** 课程信息项分隔符（教室｜教师），供小组件与超级岛展开态共用 */
    val infoSeparator = L("｜", " | ", "｜", "｜", "｜")
}
