package com.haooz.chedule.i18n

/** 课程提醒通知 / 原生实况 / 超级岛文案（非 Composable 上下文，按调用时刻语言取值） */
object AndroidNotifStr {

    // ---- 通知渠道（名称与描述在系统设置中展示） ----
    val channelReminder = L("课程提醒通知", "Course reminders", "課程提醒通知", "課程提醒通知", "授業リマインダー通知")
    val channelLiveName = L("课程提醒实况", "Course live updates", "課程提醒實況", "課程提醒實況", "授業リマインダーのライブ表示")
    val channelLiveDesc = L("课程提醒实时进度", "Live course progress", "課程提醒即時進度", "課程提醒實時進度", "授業リマインダーのリアルタイム進捗")
    val channelIslandName = L("课程提醒超级岛", "Super Island", "課程提醒超級島", "課程提醒超級島", "授業リマインダーのスーパーアイランド")
    val channelIslandDesc = L("课程提醒超级岛通知", "Super Island notifications", "課程提醒超級島通知", "課程提醒超級島通知", "授業リマインダーのスーパーアイランド通知")

    // ---- 通知动作按钮 ----
    val viewSchedule = L("查看课表", "Schedule", "檢視課表", "查看課表", "時間割を見る")
    val dndAction = L("上课勿扰", "In-class DND", "上課勿擾", "上課勿擾", "授業中のおやすみモード")

    // ---- 课前倒计时 ----
    val classInN = L("%d分钟后上课", "Class in %d min", "%d分鐘後上課", "%d分鐘後上課", "あと%d分で授業開始")
    val classInNAt = L("%d分钟后上课 · %s", "Class in %d min · %s", "%d分鐘後上課 · %s", "%d分鐘後上課 · %s", "%d分後に授業開始 · %s")
    val minutesShort = L("%d分钟", "%d min", "%d分鐘", "%d分鐘", "%d分")

    // ---- 实况 / 课中 ----
    val endsAt = L("%s下课", "Ends at %s", "%s下課", "%s下課", "%sに授業終了")
    val infoWithRemaining = L("%s · 还剩%d分钟", "%s · %d min left", "%s · 還剩%d分鐘", "%s · 還剩%d分鐘", "%s · 残り%d分")
    val infoRemaining = L("距下课 · 还剩%d分钟", "Class ends in %d min", "距下課 · 還剩%d分鐘", "距下課 · 還剩%d分鐘", "授業終了まで · あと%d分")
    val classStartedNow = L("现在上课", "Class started", "現在上課", "現在上課", "授業開始")
    val classStarted = L("已上课", "Class started", "已上課", "已上課", "授業が始まりました")
    val inClassNow = L("正在上课", "In class", "正在上課", "正在上課", "授業中")
    val untilClassEnds = L("距离下课", "Until class ends", "距離下課", "距離下課", "授業終了まで")
    val classEnded = L("已下课", "Class ended", "已下課", "已下課", "授業終了")

    // ---- 超级岛展开态 ----
    val startsIn = L("上课", "Starts in", "上課", "上課", "授業開始")
    val endsIn = L("下课", "Ends in", "下課", "下課", "授業終了")
    val upcomingClass = L("即将上课", "Starting soon", "即將上課", "即將上課", "授業開始間近")
    val now = L("现在", "Now", "現在", "現在", "現在")
    val location = L("地点", "Location", "地點", "地點", "場所")

    // ---- 测试通知的固定示例课程 ----
    val testCourseName = L("大学英语Ⅱ", "College English II", "大學英語Ⅱ", "大學英語Ⅱ", "大学英語Ⅱ")
    val testClassroom = L("博A201", "Bo A201", "博A201", "博A201", "博 A201")
    val testSection = L("第3-4节", "Periods 3-4", "第3-4節", "第3-4節", "第3〜4時限")

    // ---- 次日提醒 / 假期提示 ----
    val holidayStartsGeneric = L("明天开始放假", "Break starts tomorrow", "明天開始放假", "明天開始放假", "明日から休みです")
    val holidayStartsWithName = L("明天起%s放假", "%s break starts tomorrow", "明天起%s放假", "明天起%s放假", "明日から %s の休暇に入ります")
    val noClassTomorrow = L("明天不用上课", "No classes tomorrow", "明天不用上課", "明天不用上課", "明日は授業なし")
    val holidayResumeN = L("共%d天，%d月%d日恢复上课", "%d days total, classes resume on %d/%d", "共%d天，%d月%d日恢復上課", "共%d天，%d月%d日恢復上課", "計%d日間、%d月%d日から授業再開")
    val tomorrowClassesN = L("明天共%d节课", "%d classes tomorrow", "明天共%d節課", "明天共%d節課", "明日は合計 %d 時限")
    val tomorrowNoClasses = L("明天没有课程安排", "No classes scheduled tomorrow", "明天沒有課程安排", "明天沒有課程安排", "明日に授業の予定はありません")
    val earlyClassTomorrow = L("明早有早%s，%s", "Early class at %s tomorrow: %s", "明早有早%s，%s", "明早有早%s，%s", "明日朝 %s の早い授業があります、%s")
    val morningClassTomorrow = L("明早有课，%s %s", "Morning class tomorrow: %s %s", "明早有課，%s %s", "明早有課，%s %s", "明日の朝に授業あり、%s %s")
    val afternoonClass = L("下午有课，%s %s", "Afternoon class: %s %s", "下午有課，%s %s", "下午有課，%s %s", "午後に授業があります、%s %s")
    val eveningClass = L("晚上有课，%s %s", "Evening class: %s %s", "晚上有課，%s %s", "晚上有課，%s %s", "夜に授業があります、%s %s")
    val defaultCourseName = L("课程", "Class", "課程", "課程", "授業")

    val shizukuNotAuthorized = L("Shizuku 未授权，超级岛通知可能无法正常显示", "Shizuku not authorized. Super Island notifications may not show properly", "Shizuku 未授權，超級島通知可能無法正常顯示", "Shizuku 未授權，超級島通知可能無法正常顯示", "Shizuku が許可されていないため、スーパーアイランド通知が正しく表示されない場合があります")

    // ---- 上课勿扰(通知/超级岛按钮的 Toast 反馈) ----
    val dndNeedReminderOn = L("请先在「课程提醒」中开启课程提醒", "Turn on course reminders in Course reminders first", "請先在「課程提醒」中開啟課程提醒", "請先在「課程提醒」中開啓課程提醒", "先に「授業リマインダー」で授業リマインダーをオンにしてください")
    val dndDisabled = L("已关闭上课勿扰", "Class mute turned off", "已關閉上課勿擾", "已關閉上課勿擾", "授業中のおやすみモードをオフにしました")
    val dndNeedPermission = L("请先在「课程提醒」中授予勿扰权限", "Grant Do Not Disturb permission in Course reminders first", "請先在「課程提醒」中授予勿擾許可權", "請先在「課程提醒」中授予勿擾權限", "先に「授業リマインダー」でおやすみモードの権限を付与してください")
    val dndEnableFailed = L("开启失败，请检查勿扰权限", "Failed to enable. Check Do Not Disturb permission", "開啟失敗，請檢查勿擾許可權", "開啓失敗，請檢查勿擾權限", "有効化に失敗しました。通知オフの権限を確認してください")
    val dndRestoreFailed = L("恢复失败，请检查勿扰权限或 Shizuku 状态", "Failed to restore. Check Do Not Disturb permission or Shizuku", "恢復失敗，請檢查勿擾許可權或 Shizuku 狀態", "恢復失敗，請檢查勿擾權限或 Shizuku 狀態", "元に戻せませんでした。通知オフの権限か Shizuku の状態を確認してください")
    val dndModeSilent = L("静音", "Silent", "靜音", "靜音", "サイレント")
    val dndModePriority = L("勿扰模式", "DND", "勿擾模式", "勿擾模式", "通知オフ")
    val dndModeNormal = L("勿扰", "Do Not Disturb", "勿擾", "勿擾", "おやすみモード")
    val dndTailInClass = L("，下课自动恢复", ", auto-restore after class", "，下課自動恢復", "，下課自動恢復", "、授業終了後に自動で戻す")
    val dndTailManual = L("，再次点击可关闭", ", tap again to turn off", "，再次點選可關閉", "，再次點擊可關閉", "、もう一度タップすると閉じます")
    val dndEnabledN = L("已开启%s%s", "Enabled: %s%s", "已開啟%s%s", "已開啓%s%s", "オンにしました：%s%s")
}
