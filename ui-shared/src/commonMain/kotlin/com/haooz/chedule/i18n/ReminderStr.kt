package com.haooz.chedule.i18n

/** 课程提醒设置页文案 */
object ReminderStr {

    // 总开关
    val enableReminders = L("开启提醒", "Enable Reminders", "開啟提醒", "開啓提醒", "リマインダーを有効にする")
    val notificationPermissionRequired =
        L("需要通知权限才能使用课程提醒功能", "Notification permission is required for course reminders", "需要通知許可權才能使用課程提醒功能", "需要通知權限才能使用課程提醒功能", "授業リマインダー機能の利用には通知権限が必要です")

    // 提醒详情
    val preClassReminder = L("下节课提醒", "Pre-class Reminder", "下節課提醒", "下節課提醒", "次の授業のリマインダー")
    val preClassReminderSummary =
        L("提供下节上课时间、地点等信息，和上课勿扰等操作建议", "Shows next class time, location, and suggestions like in-class Do Not Disturb", "提供下節上課時間、地點等資訊，和上課勿擾等操作建議", "提供下節上課時間、地點等資訊，和上課勿擾等操作建議", "次の授業の時刻や場所などの情報と、授業中の通知オフなどの操作提案を表示します")
    val reminderLeadTime = L("提前提醒时间", "Reminder Lead Time", "提前提醒時間", "提前提醒時間", "事前リマインダーの時間")
    val minutesN = L("%d分钟", "%d min", "%d分鐘", "%d分鐘", "%d分")
    val reminderSections = L("提醒节次", "Reminder periods", "提醒節次", "提醒節次", "通知する時限")
    val allSections = L("全部节次", "All periods", "全部節次", "全部節次", "すべての時限")
    val sectionRangeN = L("第%d-%d节", "Period %d-%d", "第%d-%d節", "第%d-%d節", "第%d〜%d時限")
    val sectionRangeFromN = L("第%d节起", "From period %d", "第%d節起", "第%d節起", "第%d時限から")
    val sectionRangeUntilN = L("第1-%d节", "Period 1-%d", "第1-%d節", "第1-%d節", "第1〜%d時限")
    val sectionStart = L("起始节", "From", "起始節", "起始節", "開始時限")
    val sectionEnd = L("结束节", "To", "結束節", "結束節", "終了時限")
    val sectionN = L("第%d节", "P%d", "第%d節", "第%d節", "第%d時限")
    val sectionRangeHint =
        L("只提醒上课时间在「起始节上课 ~ 结束节下课」之间的课程（含自定义时间的课）", "Reminds only classes starting between the first period's start and the last period's end (custom-time classes included)", "只提醒上課時間在「起始節上課 ~ 結束節下課」之間的課程（含自定義時間的課）", "只提醒上課時間在「起始節上課 ~ 結束節下課」之間的課程（含自定義時間的課）", "「開始時限の開始時刻〜終了時限の終了時刻」の間の授業のみ通知します（カスタム時刻の授業を含む）")
    val nextDayReminder = L("次日课程提醒", "Next-Day Class Reminder", "次日課程提醒", "次日課程提醒", "翌日の授業リマインダー")
    val nextDayReminderSummary =
        L("提供明天课程、首节时间、地点等信息，和定闹钟等操作建议", "Shows tomorrow's classes, first period time and location, with suggestions like setting an alarm", "提供明天課程、首節時間、地點等資訊，和定鬧鐘等操作建議", "提供明天課程、首節時間、地點等資訊，和定鬧鐘等操作建議", "明日の授業、最初の時限の時刻と場所などの情報と、アラーム設定などの提案を表示します")
    val reminderTime = L("提醒时间", "Reminder Time", "提醒時間", "提醒時間", "リマインダーの時間")
    val inClassReminder = L("课中提醒", "In-Class Reminder", "課中提醒", "課中提醒", "授業中のリマインダー")
    val inClassReminderSummary =
        L("上课中展示距离下课时间与课程状态", "Shows time until class ends and class status during class", "上課中展示距離下課時間與課程狀態", "上課中展示距離下課時間與課程狀態", "授業中に授業終了までの時間と授業状況を表示します")
    val reminderTiming = L("提醒时机", "Reminder Timing", "提醒時機", "提醒時機", "リマインダーのタイミング")
    val inClassTimingFull = L("全程", "Entire class", "全程", "全程", "授業全体")
    val inClassTimingBeforeEnd = L("距下课", "Until class ends", "距下課", "距下課", "授業終了まで")
    val beforeEndN = L("距下课 %d 分钟", "%d min before end", "距下課 %d 分鐘", "距下課 %d 分鐘", "授業終了まで %d 分")
    val inClassFullDesc = L("全程显示课中进度", "Show in-class progress throughout the class", "全程顯示課中進度", "全程顯示課中進度", "授業中ずっと進捗を表示します")
    val inClassBeforeEndDesc = L("距下课 %d 分钟开始显示", "Starts %d min before class ends", "距下課 %d 分鐘開始顯示", "距下課 %d 分鐘開始顯示", "授業終了の %d 分前から表示")

    // 上课勿扰
    val autoDnd = L("自动开启勿扰", "Auto Do Not Disturb", "自動開啟勿擾", "自動開啓勿擾", "おやすみモードを自動オンにする")
    val autoDndNeedsPermission =
        L("需要先授予勿扰权限才能自动开启勿扰", "Grant Do Not Disturb access first to turn this on", "需要先授予勿擾許可權才能自動開啟勿擾", "需要先授予勿擾權限才能自動開啓勿擾", "自動でおやすみモードにするには、まずアクセス許可が必要です")
    val autoDndSummary =
        L("上课时自动开启勿扰，下课后自动恢复", "Turns on Do Not Disturb during class and restores it after class", "上課時自動開啟勿擾，下課後自動恢復", "上課時自動開啓勿擾，下課後自動恢復", "授業中は自動で通知オフにし、授業終了後に自動で復元します")
    val dndModeNeedsPermission =
        L("该档位需要勿扰权限，已为你打开授权页", "This level needs Do Not Disturb access; the permission page has been opened", "該檔位需要勿擾許可權，已為你開啟授權頁", "該檔位需要勿擾權限，已為你打開授權頁", "このレベルにはおやすみモード権限が必要です。許可画面を開きました")
    val dndModeTitle = L("勿扰模式档位", "Do Not Disturb Level", "勿擾模式檔位", "勿擾模式檔位", "通知オフモードのレベル")
    val dndModeTotalSilence = L("完全勿扰 (DND)", "Total Silence (DND)", "完全勿擾 (DND)", "完全勿擾 (DND)", "完全サイレント（DND）")
    val dndModeTotalSilenceSummary = L("屏蔽全部通知与铃声", "Blocks all notifications and sounds", "遮蔽全部通知與鈴聲", "屏蔽全部通知與鈴聲", "すべての通知とサウンドをブロックします")
    val dndModeSilent = L("静音模式 (SILENT)", "Silent Mode (SILENT)", "靜音模式 (SILENT)", "靜音模式 (SILENT)", "サイレントモード (SILENT)")
    val dndModeSilentSummary = L("关闭铃声与振动", "Mutes ringtones and vibration", "關閉鈴聲與振動", "關閉鈴聲與振動", "着信音とバイブレーションをオフにします")
    val dndModePriority = L("勿扰模式 (PRIORITY)", "Priority Mode (PRIORITY)", "勿擾模式 (PRIORITY)", "勿擾模式 (PRIORITY)", "おやすみモード (PRIORITY)")
    val dndModePrioritySummary = L("只放行优先通知", "Allows priority notifications only", "只放行優先通知", "只放行優先通知", "優先度の高い通知のみ許可します")

    // 超级岛 / 灵动岛 / 实时活动
    val xiaomiSuperIsland = L("小米超级岛", "Xiaomi Super Island", "小米超級島", "小米超級島", "Xiaomi スーパーアイランド")
    val dynamicIsland = L("灵动岛", "Dynamic Island", "靈動島", "靈動島", "ダイナミックアイランド")
    val superIslandOnSummary =
        L("已开启，课程提醒将以超级岛样式显示", "On. Course reminders will appear as the Super Island", "已開啟，課程提醒將以超級島樣式顯示", "已開啓，課程提醒將以超級島樣式顯示", "オンにしました。授業リマインダーはスーパーアイランド形式で表示されます")
    val liveActivityOnSummary =
        L("已开启，点击上课提醒将启动实时活动", "On. Tapping a class reminder starts a Live Activity", "已開啟，點選上課提醒將啟動即時活動", "已開啓，點擊上課提醒將啓動實時活動", "有効です。授業リマインダーをタップするとライブアクティビティが開始されます")
    val islandOffHyperSummary = L("关闭后使用实时动态通知", "Off. Falls back to a live notification", "關閉後使用即時動態通知", "關閉後使用實時動態通知", "オフにした場合、ライブ通知を使用します")
    val islandOffIosSummary = L("关闭后点击提醒仅打开应用", "Off. Tapping a reminder only opens the app", "關閉後點擊提醒僅開啟應用", "關閉後點擊提醒僅打開應用", "オフにすると、通知をタップしてもアプリが開くだけです")
    val liveRightSide = L("实时动态右侧", "Live Notification Right Side", "即時動態右側", "實時動態右側", "ライブ通知の右側")
    val superIslandLeft = L("超级岛左侧", "Super Island Left", "超級島左側", "超級島左側", "スーパーアイランド左側")
    val dynamicIslandLeft = L("灵动岛左侧", "Dynamic Island Left", "靈動島左側", "靈動島左側", "Dynamic Island 左側")
    val superIslandRight = L("超级岛右侧", "Super Island Right", "超級島右側", "超級島右側", "スーパーアイランドの右側")
    val dynamicIslandRight = L("灵动岛右侧", "Dynamic Island Right", "靈動島右側", "靈動島右側", "ダイナミックアイランド右側")
    val inClassDynamicIslandRight = L("课中灵动岛右侧", "In-Class Dynamic Island Right", "課中靈動島右側", "課中靈動島右側", "授業中ダイナミックアイランドの右側")
    val islandAod = L("息屏显示", "Always-On Display", "息屏顯示", "息屏顯示", "常時表示")
    val islandAodSummary = L("全天候显示时无效", "No effect with the system Always-On Display", "全天候顯示時無效", "全天候顯示時無效", "常時表示（AOD）では効果がありません")

    // 岛上显示内容选项
    val courseName = L("课程名称", "Course Name", "課程名稱", "課程名稱", "授業名")
    val classLocation = L("上课地点", "Class Location", "上課地點", "上課地點", "授業の場所")
    val countdown = L("倒计时", "Countdown", "倒計時", "倒計時", "カウントダウン")
    val inClassNow = L("正在上课", "In class", "正在上課", "正在上課", "授業中")

    // Shizuku
    val shizukuStatus = L("Shizuku 状态", "Shizuku Status", "Shizuku 狀態", "Shizuku 狀態", "Shizuku の状態")
    val notRunning = L("未运行", "Not running", "未執行", "未運行", "未起動")
    val notAuthorized = L("未授权", "Not granted", "未授權", "未授權", "未許可")
    val ready = L("已就绪", "Ready", "已就緒", "已就緒", "準備完了")
    val installShizuku = L("请安装并启动 Shizuku 应用", "Install and start the Shizuku app", "請安裝並啟動 Shizuku 應用", "請安裝並啓動 Shizuku 應用", "Shizuku アプリをインストールして起動してください")
    val authorizeShizuku = L("授权 Shizuku", "Authorize Shizuku", "授權 Shizuku", "授權 Shizuku", "Shizuku を許可")
    val shizukuAuthFailed = L("Shizuku 授权失败", "Shizuku authorization failed", "Shizuku 授權失敗", "Shizuku 授權失敗", "Shizukuの認可に失敗しました")

    // 通知精简（缩略态 + 展开态的地点，缩略态的课程名）
    val thumbAbbreviation = L("通知精简", "Notification Abbreviation", "通知精簡", "通知精簡", "通知の簡略化")
    val scopeOriginal = L("原始文本", "Original text", "原始文本", "原始文本", "元のテキスト")
    val scopeClassroom = L("精简地点", "Abbreviate classroom", "精簡地點", "精簡地點", "場所を省略")
    val scopeCourse = L("精简课程", "Abbreviate course", "精簡課程", "精簡課程", "授業名を簡略化")
    val scopeBoth = L("精简地点与课程", "Abbreviate classroom and course", "精簡地點與課程", "精簡地點與課程", "場所と授業名を短縮")
    val abbreviationMethod = L("精简方式", "Method", "精簡方式", "精簡方式", "簡略方式")
    val methodRegex = L("正则精简", "Regex", "正則精簡", "正則精簡", "正規表現で短縮")
    val methodRegexSummary = L("按预设规则对地点进行精简", "Abbreviate classrooms with preset rules", "按預設規則對地點進行精簡", "按預設規則對地點進行精簡", "事前設定したルールで場所を簡略化します")
    val methodAi = L("AI 精简", "AI", "AI 精簡", "AI 精簡", "AI 簡略化")
    val methodAiSummary = L("一键按课表生成精简结果", "Generate abbreviations from the schedule in one tap", "一鍵按課表生成精簡結果", "一鍵按課表生成精簡結果", "時間割からワンタップで簡略結果を生成")
    val viewAbbreviationPreview = L("查看精简预览", "Preview Abbreviations", "檢視精簡預覽", "查看精簡預覽", "簡略化のプレビューを見る")
    val viewAbbreviationPreviewSummary =
        L("预览精简后的课程地点", "Preview the abbreviated courses and classrooms", "預覽精簡後的課程地點", "預覽精簡後的課程地點", "簡略化後の授業場所をプレビュー")
    val unknownError = L("未知错误", "Unknown error", "未知錯誤", "未知錯誤", "不明なエラー")
    val aiShrinkFailedS = L("AI 精简失败：%s", "AI abbreviation failed: %s", "AI 精簡失敗：%s", "AI 精簡失敗：%s", "AIによる短縮に失敗しました：%s")
    val alreadyShort =
        L("这些地点已经很短了，没有可精简的", "These classroom names are already short, nothing to abbreviate", "這些地點已經很短了，沒有可精簡的", "這些地點已經很短了，沒有可精簡的", "これらの場所名はもう十分短く、短縮できるものがありません")
    val aiShrinkDoneRemaining = L("已精简 %d 条，今天还能用 %d 次", "Abbreviated %d entries, %d uses left today", "已精簡 %d 條，今天還能用 %d 次", "已精簡 %d 條，今天還能用 %d 次", "%d 件を簡略化しました。本日はあと %d 回使用できます")
    val aiShrinkDone = L("已精简 %d 条", "Abbreviated %d entries", "已精簡 %d 條", "已精簡 %d 條", "%d件を短縮しました")
    val oneTapAbbreviate = L("一键精简", "One-Tap Abbreviation", "一鍵精簡", "一鍵精簡", "ワンタップで簡略化")

    // 精简预览弹窗
    val abbreviationPreview = L("精简预览", "Abbreviation Preview", "精簡預覽", "精簡預覽", "簡略プレビュー")
    val previewEditHint = L("点击右侧文字可手动修改", "Tap the text on the right to edit it", "點選右側文字可手動修改", "點擊右側文字可手動修改", "右側の文字をタップすると手動で変更できます")
    val currentMethod = L("当前方式", "Current method", "當前方式", "當前方式", "現在の方法")
    val scheduleEmpty = L("课表没有内容", "Schedule is empty", "課表沒有內容", "課表沒有內容", "時間割に内容がありません")
    val willBeRewritten = L("个会被改写", "will be rewritten", "個會被改寫", "個會被改寫", "件が上書きされます")
    val scheduleNoCourseOrClassroom =
        L("课表里还没有课程名和地点", "No course names or classrooms in the schedule yet", "課表裡還沒有課程名和地點", "課表裏還沒有課程名和地點", "時間割にはまだ授業名と場所がありません")
    val restoreAutoN = L("恢复自动（%d）", "Restore Auto (%d)", "恢復自動（%d）", "恢復自動（%d）", "自動復元（%d）")
    val allRestoredAuto = L("已全部恢复自动精简", "All restored to automatic abbreviation", "已全部恢復自動精簡", "已全部恢復自動精簡", "すべて自動短縮に戻しました")

    // 权限设置
    val notificationPermission = L("通知权限", "Notification Permission", "通知許可權", "通知權限", "通知の権限")
    val notificationPermissionSummary =
        L("用于接收课程提醒通知", "For receiving course reminder notifications", "用於接收課程提醒通知", "用於接收課程提醒通知", "授業リマインダー通知を受け取るため")
    val authorized = L("已授权", "Granted", "已授權", "已授權", "許可済み")
    val liveNotificationPermission = L("实况通知权限", "Live Notification Permission", "實況通知許可權", "實況通知權限", "ライブ通知の権限")
    val liveNotificationPermissionSummary =
        L("在状态栏和锁屏实时显示课程倒计时", "Shows a live class countdown in the status bar and on the lock screen", "在狀態列和鎖屏即時顯示課程倒計時", "在狀態欄和鎖屏實時顯示課程倒計時", "ステータスバーとロック画面に授業までのカウントダウンをリアルタイム表示")
    val exactAlarmPermission = L("精确闹钟权限", "Exact Alarm Permission", "精確鬧鐘許可權", "精確鬧鐘權限", "正確なアラームの権限")
    val exactAlarmPermissionSummary =
        L("确保提醒准时触发，不受省电策略影响", "Ensures reminders fire on time, unaffected by battery saver policies", "確保提醒準時觸發，不受省電策略影響", "確保提醒準時觸發，不受省電策略影響", "リマインダーが省電力設定に影響されず時間どおりに動作するようにします")
    val batteryOptimization = L("电池优化", "Battery Optimization", "電池最佳化", "電池優化", "バッテリー最適化")
    val batteryOptimizationSummary =
        L("关闭电池优化以确保提醒准时送达", "Turn off battery optimization so reminders arrive on time", "關閉電池最佳化以確保提醒準時送達", "關閉電池優化以確保提醒準時送達", "リマインダーを時間どおりに届けるため、バッテリー最適化をオフにしてください")
    val optimizationDisabled = L("已关闭", "Disabled", "已關閉", "已關閉", "オフ")
    val optimizationNotDisabled = L("未关闭", "Not disabled", "未關閉", "未關閉", "オフにしていない")
    val dndPermission = L("勿扰权限", "Do Not Disturb Permission", "勿擾許可權", "勿擾權限", "おやすみモードの権限")
    val dndPermissionSummary =
        L("用于上课时开启勿扰或静音", "For enabling Do Not Disturb or silent mode during class", "用於上課時開啟勿擾或靜音", "用於上課時開啓勿擾或靜音", "授業中に通知オフやサイレントを有効にするために使用します")
    val dndPermissionManual =
        L("请手动在系统设置中授予勿扰权限", "Please grant Do Not Disturb access manually in system settings", "請手動在系統設定中授予勿擾許可權", "請手動在系統設定中授予勿擾權限", "システム設定でおやすみモードへのアクセスを手動で許可してください")
    val autostartPermission = L("自启动权限", "Auto-Start Permission", "自啟動許可權", "自啓動權限", "自動起動の権限")
    val autostartPermissionSummary =
        L("在应用被系统清理后及时重启", "Lets the app restart promptly after being cleared by the system", "在應用被系統清理後及時重啟", "在應用被系統清理後及時重啓", "アプリがシステムに終了された後、すぐに再起動します")
    val goToCheck = L("前往检查", "Check", "前往檢查", "前往檢查", "確認へ")
}
