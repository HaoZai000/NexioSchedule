package com.haooz.chedule.i18n

/** 桌面小组件（RemoteViews）文案 */
object AndroidWidgetStr {
    val requestGlassCode = L("在应用内获取解锁码", "Get code in app", "在 App 中取得解鎖碼", "在應用程式取得解鎖碼", "アプリでコードを取得")
    val glassCode = L("解锁码 %s", "Code %s", "解鎖碼 %s", "解鎖碼 %s", "コード %s")
    val checkWidget = L("请回到桌面查看新解锁码", "Check your Home screen for a new code.", "請回到主畫面查看新解鎖碼", "請返回主屏幕查看新解鎖碼", "ホーム画面で新しいコードを確認してください")
    val glassUnlocked = L("柔光玻璃已解锁", "Unlocked", "柔光玻璃已解鎖", "柔光玻璃已解鎖", "解除済み")
    val codeNotDisplayed = L(
        "还没收到小部件的请求。请先将主题商店版 Nexio 小部件添加到桌面。",
        "No widget request yet. Add the Nexio widget from Xiaomi Themes to your Home screen first.",
        "尚未收到小工具的請求。請先將主題商店版 Nexio 小工具加入主畫面。",
        "尚未收到小工具的請求。請先將主題商店版 Nexio 小工具加到主屏幕。",
        "ウィジェットからの要求がありません。先に Xiaomi テーマの Nexio ウィジェットをホーム画面に追加してください。",
    )
    val codeInvalid = L("解锁码有误，请核对桌面上的数字", "Check the code on your Home screen.", "解鎖碼有誤，請核對主畫面的數字", "解鎖碼有誤，請核對主屏幕上的數字", "ホーム画面のコードを確認してください")
    val codeExpired = L("解锁码已失效，请重新获取", "Code expired. Request a new one.", "解鎖碼已失效，請重新取得", "解鎖碼已失效，請重新取得", "コードが無効です。再取得してください")
    val unlockSaveFailed = L("无法保存解锁状态，请重试", "Couldn't save. Try again.", "無法儲存解鎖狀態，請重試", "無法儲存解鎖狀態，請重試", "保存できません。もう一度お試しください")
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
