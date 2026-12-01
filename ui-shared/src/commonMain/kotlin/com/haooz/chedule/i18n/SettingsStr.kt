package com.haooz.chedule.i18n

/** 设置页（手机页 + 平板双栏页）文案 */
object SettingsStr {

    // ---- 搜索 ----
    val searchSettings = L("搜索设置项", "Search settings", "搜尋設定項", "搜尋設定項", "設定項目を検索")
    val searchNoResults = L("未找到相关设置", "No matching settings", "未找到相關設定", "未找到相關設定", "該当する設定が見つかりません")

    // ---- 分区标题 ----
    val basicSettings = L("基本设置", "General", "基本設定", "基本設定", "基本設定")
    val featuresSection = L("特色功能", "Features", "特色功能", "特色功能", "主な機能")

    // ---- 基本设置总览卡片 ----
    val scheduleSettings = L("课表管理", "Schedule Management", "課表管理", "課表管理", "時間割の管理")
    /** 折叠态摘要：开始上课日期 · 当前周 / 总周数 */
    val scheduleSettingsSummary = L("%s · 第%d周 / 共%d周", "%s · Week %d / %d weeks", "%s · 第%d周 / 共%d周", "%s · 第%d周 / 共%d周", "%s · 第%d週 / 全%d週")
    /** 未开学 / 放假中：当前周换成状态文案 */
    val scheduleSettingsIdleSummary = L("%s · %s / 共%d周", "%s · %s / %d weeks", "%s · %s / 共%d周", "%s · %s / 共%d周", "%s · %s / 全%d週")
    val selectCompareSchedules = L("选择对比课表", "Schedules to Compare", "選擇對比課表", "選擇對比課表", "比較する時間割を選択")
    /** 导入 / 导出合并页入口。 */
    val importExport: L10n get() = ChromeStr.importExport
    val otherActions = L("其他操作", "Other Actions", "其他操作", "其他操作", "その他の操作")

    // ---- 学期与周次 ----
    val startDate = L("开始上课日期", "Semester Start Date", "開始上課日期", "開始上課日期", "授業開始日")
    val currentWeek = L("当前周数", "Current Week", "當前週數", "當前週數", "現在の週番号")
    val notStarted = L("未开始", "Not started", "未開始", "未開始", "未開始")
    val onBreak = L("放假中", "On break", "放假中", "放假中", "休暇中")
    val totalWeeksTitle = L("本学期总周数", "Total Weeks", "本學期總週數", "本學期總週數", "今学期の総週数")
    val totalWeeksValue = L("共%d周", "%d weeks in total", "共%d周", "共%d周", "全%d週")
    val smartWeekend = L("智能显示周末", "Smart Weekend Display", "智慧顯示週末", "智能顯示週末", "週末をスマートに表示")
    val smartWeekendSummary = L("开启后隐藏无课的周六日", "Hide weekends with no classes when enabled", "開啟後隱藏無課的週六日", "開啓後隱藏無課的週六日", "オンにすると、授業のない土曜・日曜を非表示にします")
    val showNonCurrentWeek = L("显示非本周课程", "Show Courses from Other Weeks", "顯示非本週課程", "顯示非本週課程", "他の週の授業を表示")
    val monthN = L("%d月", "%d", "%d月", "%d月", "%d月")
    val selectCurrentWeek = L("选择当前周次", "Select Current Week", "選擇當前周次", "選擇當前周次", "現在の週を選択")
    val selectTotalWeeks = L("选择学期总周数", "Select Total Weeks", "選擇學期總週數", "選擇學期總週數", "学期の総週数を選択")

    // ---- 课程时间 ----
    val courseTimeManagement = L("上课时间", "Class Time", "上課時間", "上課時間", "授業時間")
    val classTime = L("上课时间", "Class Time", "上課時間", "上課時間", "授業時間")
    val courseTimeSummary = L("管理课表的节数与课程时间", "Manage periods and course times in your schedule", "管理課表的節數與課程時間", "管理課表的節數與課程時間", "時間割の時限数と授業時刻を管理します")

    // ---- 特色功能 ----
    val courseReminder = L("课程提醒", "Course Reminders", "課程提醒", "課程提醒", "授業リマインダー")
    val courseReminderSummary = L("课前提醒、次日课程提醒", "Before-class and next-day reminders", "課前提醒、次日課程提醒", "課前提醒、次日課程提醒", "授業前リマインダーと翌日の授業リマインダー")
    val holidayAndWorkswap = L("节假日与调休", "Holidays & Adjusted Workdays", "節假日與調休", "節假日與調休", "祝日と振替休日")
    val homeScreenWidget = L("桌面小部件", "Widgets", "桌面小部件", "桌面小部件", "ホーム画面ウィジェット")
    val aiFeatures = L("AI 功能", "AI Features", "AI 功能", "AI 功能", "AI 機能")
    val shiftMode = L("排班模式", "Shift Mode", "排班模式", "排班模式", "シフトモード")
    val shiftModeSummary = L("同时对比多个课表的排班情况", "Compare shifts across multiple schedules at once", "同時對比多個課表的排班情況", "同時對比多個課表的排班情況", "複数の時間割の編成を一度に比較できます")
    val enterShiftMode = L("进入排班模式", "Enter Shift Mode", "進入排班模式", "進入排班模式", "シフトモードに入る")
    val enterShiftModeSummary = L("将切换到排班课表模式，可同时对比多个课表的排班情况。确定进入？", "Switch to shift schedule mode to compare shifts across multiple schedules at once. Continue?", "將切換到排班課表模式，可同時比對多個課表的排班情況。確定進入嗎？", "將切換到排班課表模式，可同時對比多個課表的排班情況。確定進入？", "シフト時間割モードに切り替えます。複数の時間割のシフトを同時に比較できます。続けますか？")
    val exitShiftMode = L("退出排班模式", "Exit Shift Mode", "退出排班模式", "退出排班模式", "シフトモードを終了")

    // ---- 导入导出 / 备份 ----
    val scheduleImport = L("课表导入", "Import Schedule", "課表匯入", "課表導入", "時間割のインポート")
    val scheduleExport = L("课表导出", "Export Schedule", "課表匯出", "課表導出", "時間割の書き出し")
    val scheduleBackup = L("备份与同步", "Backup & Sync", "備份與同步", "備份與同步", "バックアップと同期")

    // ---- 开启新学期 ----
    val newSemester = L("开启新学期", "Start New Semester", "開啟新學期", "開啓新學期", "新学期を開始")
    val newSemesterSummary = L("复用当前课表设置，创建空课程的新课表", "Create an empty schedule reusing current settings", "複用當前課表設定，建立空課程的新課表", "複用當前課表設定，創建空課程的新課表", "現在の時間割設定を再利用して、授業が空の新しい時間割を作成します")
    val newSemesterDialogSummary = L("将复用当前课表的所有设置数据，创建一个清空课程的新课表", "Reuses all settings from the current schedule to create a new one with no courses", "將沿用目前課程表的所有設定資料，建立一個清空課程的新課程表", "將沿用現時課程表的所有設定資料，建立一個清空課程的新課程表", "現在の時間割の設定をすべて引き継ぎ、授業を空にした新しい時間割を作成します")
    val newScheduleNameLabel = L("新课表名称", "New Schedule Name", "新課表名稱", "新課表名稱", "新しい時間割の名前")
    val create = L("创建", "Create", "建立", "創建", "作成")
    val emptyNameToast = L("请输入课表名称", "Please enter a schedule name", "請輸入課表名稱", "請輸入課表名稱", "時間割名を入力してください")
    val duplicateNameToast = L("该课表名称已存在", "This schedule name already exists", "該課表名稱已存在", "該課表名稱已存在", "この時間割名はすでに存在します")
    val createdToast = L("「%s」创建成功", "\"%s\" created successfully", "「%s」建立成功", "「%s」創建成功", "「%s」を作成しました")

    // ---- 其他入口 ----
    val appPreferences = L("应用个性化", "Personalization", "應用個性化", "應用個性化", "アプリのパーソナライズ")
    val updateSettings = L("更新", "Update", "更新", "更新", "更新")
    val aboutApp = L("关于应用", "About", "關於應用", "關於應用", "アプリについて")

    /** 「关于应用」右侧提示：该页内含捐赠入口。 */
    val supportAuthor = L("支持作者", "Support the Author", "支援作者", "支持作者", "作者を応援する")

    // ---- 平板左栏目的地 ----
    val destSemester = L("学期与周次", "Semester & Weeks", "學期與周次", "學期與周次", "学期と週")
    val destFileCodeImport = L("文件口令导入", "File & Code Import", "檔案口令匯入", "檔案口令導入", "ファイル・共有コード読み込み")
    val destAiImport = L("AI 文本导入", "AI Text Import", "AI 文本匯入", "AI 文本導入", "AI テキスト読み込み")
    val destAcademicImport = L("教务系统导入", "Academic System Import", "教務系統匯入", "教務系統導入", "学務システムから読み込み")
    val destLocalBackup = L("本地备份", "Local Backup", "本地備份", "本地備份", "ローカルバックアップ")
    val destWebDav = L("WebDAV 云同步", "WebDAV Cloud Sync", "WebDAV 雲同步", "WebDAV 雲同步", "WebDAV クラウド同期")
    val destAppreciate = L("捐赠支持", "Donate", "捐贈支援", "捐贈支持", "寄付で応援")
    val destCommunication = L("问题反馈", "Report a Problem", "問題反饋", "問題反饋", "問題を報告")
    /** 平板左栏分组。 */
    val groupImportExport: L10n get() = ChromeStr.importExport
    val groupBackup = L("备份", "Backup", "備份", "備份", "バックアップ")

    // ---- 平板外壳 ----

    // ---- 小部件引导 ----
    val addToHomeScreen = L("添加到桌面", "Add to Home Screen", "新增到桌面", "添加到桌面", "ホーム画面に追加")
    val addWidgetDialogTitle = L("添加桌面小部件", "Add Home Screen Widget", "新增桌面小部件", "添加桌面小部件", "ホーム画面にウィジェットを追加")
    val widgetGuideSteps = L("1. 长按桌面空白处\n2. 选择「全部应用」内的「安卓小部件」\n3. 找到「Nexio课程表」并添加", "1. Touch and hold an empty area of the Home Screen\n2. Choose “Widgets” under “All apps”\n3. Find “Nexio Schedule” and add it", "1. 長按桌面空白處\n2. 選擇「全部應用」內的「安卓小部件」\n3. 找到「Nexio課程表」並新增", "1. 長按桌面空白處\n2. 選擇「全部應用」內的「安卓小部件」\n3. 找到「Nexio課程表」並添加", "1. ホーム画面の空いている場所を長押し\n2. 「すべてのアプリ」内の「ウィジェット」を選択\n3. 「Nexio時間割」を見つけて追加")

    // ---- WebDAV ----
    val backingUp = L("备份中…", "Backing up…", "備份中…", "備份中…", "バックアップ中…")
    val backupToCloud = L("同步到云端", "Sync to Cloud", "同步到雲端", "同步到雲端", "クラウドに同期")
    val restoring = L("恢复中…", "Restoring…", "恢復中…", "恢復中…", "復元中…")
    val restoreFromCloud = L("从云端恢复", "Restore from Cloud", "從雲端恢復", "從雲端恢復", "クラウドから復元")
    val connected = L("已连接", "Connected", "已連線", "已連接", "接続済み")
    val testConnection = L("测试连接", "Test Connection", "測試連線", "測試連接", "接続テスト")
    val saveFailedRetry = L("保存失败，请重试", "Save failed, please try again", "儲存失敗，請重試", "保存失敗，請重試", "保存に失敗しました。もう一度お試しください")

    // ---- 通知测试 ----
    val testXiaomiSuperIsland = L("测试小米超级岛", "Test Xiaomi Super Island", "測試小米超級島", "測試小米超級島", "Xiaomi スーパーアイランドをテスト")
    val testLiveActivity = L("测试实时活动", "Test Live Activity", "測試即時活動", "測試實時活動", "ライブアクティビティをテスト")

    // ---- 节假日面板 ----
    val fetchFailedNoData = L("获取失败或暂无数据", "Fetch failed or no data available", "獲取失敗或暫無資料", "獲取失敗或暫無數據", "取得に失敗したか、データがまだありません")
    val localDataError = L("本地数据异常，更新未保存", "Local data error, update not saved", "本地資料異常，更新未儲存", "本地數據異常，更新未保存", "ローカルデータが異常で、更新は保存されませんでした")
    val updatedNRecords = L("已更新 %d 条记录", "Updated %d records", "已更新 %d 條記錄", "已更新 %d 條記錄", "%d 件の記録を更新しました")
}
