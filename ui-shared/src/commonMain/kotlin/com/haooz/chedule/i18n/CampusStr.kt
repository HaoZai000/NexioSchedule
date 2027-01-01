package com.haooz.chedule.i18n

internal object CampusStr {
    val openSchoolApp = L("打开%s", "Open %s", "開啟%s", "開啟%s", "%sを開く")
    val appMissing = L("无法打开%s，请检查是否已安装", "Cannot open %s. Check installation.", "無法開啟%s，請確認是否已安裝", "未能開啟%s，請確認是否已安裝", "%sがインストールされているか確認してください")
    val useSchoolApp = L("请在手机上打开%s", "Open %s on your phone", "請在手機上開啟%s", "請在手機上開啟%s", "スマホで%sを開いてください")
    val officialApp = L("校方应用", "School app", "校方應用程式", "校方應用程式", "学校のアプリ")
    val extraOptionalAccount = L("%s（可选）", "%s (optional)", "%s（可選）", "%s（可選）", "%s（任意）")
    val roomFloor = L("%s楼", "Floor %s", "%s樓", "%s樓", "%s階")
    val roomCapacity = L("容量 %s", "Capacity %s", "容量 %s", "容量 %s", "定員 %s")
    val filterRetry = L("筛选项加载失败，点此重试", "Retry loading filters", "篩選項載入失敗，點此重試", "篩選項載入失敗，點此重試", "絞り込み条件を再読み込み")
    val rooms = L("空教室查询", "Free rooms", "空教室查詢", "空課室查詢", "空き教室")
    val utilities = L("水电管理", "Utilities", "水電管理", "水電管理", "水道・電気")
    val utilityWater = L("水费", "Water", "水費", "水費", "水道料金")
    val utilityElectricity = L("电费", "Electricity", "電費", "電費", "電気料金")
    val utilityCombined = L("水电费", "Water & electricity", "水電費", "水電費", "水道・電気料金")
    val utilityNoBalance = L("暂无余额", "No balance", "暫無餘額", "暫無餘額", "残高なし")
    val utilityUpdatedAt = L("更新于 %s", "Updated %s", "更新於 %s", "更新於 %s", "更新 %s")
    val utilityYuan = L("元", "CNY", "元", "元", "元")
    val officialPage = L("学校官方页面", "School website", "學校官方頁面", "學校官方網頁", "学校のサイト")
    val extraVerify = L("验证账号", "Verify account", "驗證帳號", "驗證帳戶", "アカウントを確認")
    val extraReady = L("账号已验证", "Verified", "帳號已驗證", "帳戶已驗證", "確認済み")
    val extraSetup = L("请先配置拓展", "Set up services first", "請先設定拓展", "請先設定拓展", "追加設定が必要です")
    val extraOptional = L("可选配置", "Optional", "選填", "選填", "任意")
    val extraSearch = L("查询", "Search", "查詢", "查詢", "検索")
    val filterPeriods = L("节次", "Periods", "節次", "節次", "時限")
    val filterExactTime = L("具体时间", "Exact time", "具體時間", "具體時間", "具体的な時刻")
    val filterConfirm = L("确定筛选", "Apply", "確定篩選", "確定篩選", "絞り込む")
    val filterTimeInvalid = L(
        "结束时间须晚于开始时间",
        "End time must be later than start time",
        "結束時間須晚於開始時間",
        "結束時間須晚於開始時間",
        "終了時刻は開始時刻より後にしてください",
    )
    val filterTimeOutside = L(
        "所选时间不在作息时间内",
        "Selected time is outside class hours",
        "所選時間不在作息時間內",
        "所選時間不在作息時間內",
        "選択した時刻は授業時間外です",
    )
    val paramAll = L("不限", "Any", "不限", "不限", "指定なし")
    val paramRange = L("%d - %d", "%d - %d", "%d - %d", "%d - %d", "%d - %d")
    val extraReset = L("重置此账号", "Reset this account", "重設此帳號", "重設此帳戶", "このアカウントをリセット")
    val extraFailure = L("拓展加载失败，请检查更新", "Update to retry", "拓展載入失敗，請檢查更新", "拓展載入失敗，請檢查更新", "更新して再試行してください")
    val title = L("校园生活", "Campus Life", "校園生活", "校園生活", "キャンパスライフ")
    val open = L("进入校园生活", "Open Campus Life", "進入校園生活", "進入校園生活", "キャンパスライフを開く")
    val returnHome = L("返回首页", "Back to Home", "返回首頁", "返回首頁", "ホームに戻る")

    val school = L("学校登录", "School sign-in", "學校登入", "學校登入", "学校アカウントでログイン")
    val exams = L("考试安排", "Exam schedule", "考試安排", "考試安排", "試験日程")
    val grades = L("成绩查询", "Grades", "成績查詢", "成績查詢", "成績照会")
    val update = L("课表更新", "Timetable updates", "課表更新", "課表更新", "時間割の更新")
    val credits = L("学分查询", "Credits", "學分查詢", "學分查詢", "単位照会")
    val unavailable = L("暂未开放", "Coming soon", "尚未開放", "尚未開放", "準備中")
    val preview = L("功能预览", "Preview", "功能預覽", "功能預覽", "プレビュー")
    val examsHint = L("同步显示在「今日」和「课程表」", "Exams also appear in Today and Timetable.", "同步顯示在「今日」和「課程表」", "同步顯示在「今日」和「課程表」", "試験は「今日」と「時間割」にも表示されます")
    val gradesHint = L("按学期查看各科成绩", "View grades by term.", "按學期查看各科成績", "按學期查看各科成績", "学期ごとに成績を確認")
    val updateHint = L("同步教务系统的最新课表", "Sync your timetable with your school.", "同步教務系統的最新課表", "同步教務系統的最新課表", "学校の最新の時間割を同期")
    val creditsHint = L("查看已修和剩余学分", "Check earned and remaining credits.", "查看已修及剩餘學分", "查看已修及剩餘學分", "修得単位と残りを確認")

    val academicTerm = L("%d-%d 第%d学期", "%d-%d Semester %d", "%d-%d 第%d學期", "%d-%d 第%d學期", "%d-%d 第%d学期")

    val now = L("正在", "Now", "正在", "正在", "現在")
    val ongoing = L("正在考试", "In progress", "正在考試", "正在考試", "試験中")
    val examInProgress = L("进行中", "Ongoing", "進行中", "進行中", "進行中")
    val examCountdownDays = L("%d天", "%dd", "%d天", "%d天", "%d日")
    val examCountdownHours = L("%d小时", "%dh", "%d小時", "%d小時", "%d時間")
    val examCountdownMinutes = L("%d分钟", "%d min", "%d分鐘", "%d分鐘", "%d分")
    val upcoming = L("待考", "Upcoming", "待考", "待考", "これからの試験")
    val empty = L("还没有考试安排", "No exams yet", "還沒有考試安排", "暫無考試安排", "試験の予定はありません")
    val addFirst = L("添加第一场考试", "Add your first exam", "新增第一場考試", "新增首場考試", "最初の試験を追加")
    val allEnded = L("暂无待考科目", "No upcoming exams", "暫無待考科目", "暫無待考科目", "今後の試験はありません")

    // 仅在卡片上标注类型与座位，编辑、保存仍使用原始科目和座位号。
    val examLabel = L("考试", "Exam", "考試", "考試", "試験")
    val examCardSeat = L("座位 %s", "Seat %s", "座位 %s", "座位 %s", "座席 %s")
    val examsToday = Lp(
        "今天有 %d 场考试", "%d exam today", "%d exams today",
        "今天有 %d 場考試", "今天有 %d 場考試", "今日の試験は%d件です",
    )

    // ── 考试编辑 ──
    val addExam = L("添加考试", "New exam", "新增考試", "新增考試", "試験を追加")
    val editExam = L("编辑考试", "Edit exam", "編輯考試", "編輯考試", "試験を編集")
    val deleteExam = L("删除考试", "Delete exam", "刪除考試", "刪除考試", "試験を削除")
    val subject = L("科目", "Subject", "科目", "科目", "科目")
    val linkedCourse = L("关联课程", "Linked course", "關聯課程", "關聯課程", "関連する授業")
    val noLinkedCourse = L("不关联", "None", "不關聯", "不關聯", "なし")
    val courseOutsideTimetable = L("不在当前课表中", "Outside the current timetable", "不在目前課表中", "不在目前課表中", "現在の時間割にない授業です")
    val room = L("考场", "Room", "考場", "試場", "試験会場")
    val seatNumber = L("座位号", "Seat no.", "座位號碼", "座位編號", "座席番号")
    val examColor = L("考试颜色", "Exam color", "考試顏色", "考試顏色", "試験の色")
    val examReminderAtStart = L("考试开始时", "At start time", "考試開始時", "考試開始時", "試験開始時")
    val enterSubject = L("请填写考试科目", "Enter the exam subject", "請填寫考試科目", "請填寫考試科目", "試験科目を入力してください")
    val examTimeError = L(
        "结束时间须晚于开始时间，且不能跨天",
        "Choose a later end time on the same day.",
        "結束時間須晚於開始時間，且不能跨日",
        "結束時間須晚於開始時間，且不能跨日",
        "終了時刻は同じ日の開始時刻より後にしてください"
    )
    val calendarPermissionRequired = L(
        "需要日历权限才能保存考试",
        "Allow calendar access to save this exam.",
        "需要日曆權限才能儲存考試",
        "需要日曆權限才能儲存考試",
        "試験の保存にはカレンダーへのアクセス権限が必要です"
    )

    // ── 学校登录 / 可下载功能包 ──
    val loginMethods = L("选择登录方式", "Choose a sign-in method", "選擇登入方式", "選擇登入方式", "ログイン方法を選択")
    val packIntro = L(
        "登录方式以功能包形式提供，下载后由应用读取使用",
        "Sign-in methods are downloadable packs read by the app.",
        "登入方式以功能包形式提供，下載後由應用讀取使用",
        "登入方式以功能包形式提供，下載後由應用讀取使用",
        "ログイン方法は機能パックとして提供され、アプリが読み込んで使用します"
    )
    val packRefresh = L("刷新列表", "Refresh", "重新整理列表", "重新整理列表", "一覧を更新")
    val packDownload = L("下载", "Download", "下載", "下載", "ダウンロード")
    val packDownloading = L("正在下载", "Downloading", "正在下載", "正在下載", "ダウンロード中")
    val packInstalled = L("已下载", "Downloaded", "已下載", "已下載", "ダウンロード済み")
    val packConfigured = L("已配置", "Configured", "已設定", "已設定", "設定済み")
    val packNotConfigured = L("待填写账号", "Account not set", "待填寫帳號", "待填寫帳號", "アカウント未設定")
    val packUninstall = L("删除适配", "Delete adapter", "刪除適配", "刪除適配", "アダプターを削除")
    val packVersion = L("版本 %s", "Version %s", "版本 %s", "版本 %s", "バージョン %s")
    val packMaintainer = L("贡献者：%s", "Contributor: %s", "貢獻者：%s", "貢獻者：%s", "提供者：%s")
    val packDebug = L("调试功能包", "Debug pack", "除錯功能包", "除錯功能包", "デバッグ用パック")
    val packDebugHint = L(
        "验证后可手动同步课表、查询成绩和考试。退出调试或重启应用后恢复原学校。",
        "Verify to sync manually and check grades and exams. Stop debugging or restart to restore your school.",
        "驗證後可手動同步課表、查詢成績和考試。結束除錯或重新啟動後恢復原學校。",
        "驗證後可手動同步課表、查詢成績和考試。結束除錯或重新啟動後恢復原學校。",
        "認証後に時間割の手動同期、成績・試験の確認ができます。デバッグ終了時または再起動時に元の学校に戻ります。",
    )
    val packDebugExit = L("退出调试", "Stop debugging", "結束除錯", "結束除錯", "デバッグを終了")
    val packDebugFailed = L("功能包解析失败：%s", "Invalid pack: %s", "功能包解析失敗：%s", "功能包解析失敗：%s", "パックの解析に失敗しました：%s")
    val packDebugActive = L("调试中", "Debug", "除錯中", "除錯中", "デバッグ中")
    val packLoadFailed = L("加载失败：%s", "Failed to load: %s", "載入失敗：%s", "載入失敗：%s", "読み込みに失敗しました：%s")
    val packDownloadFailed = L("下载失败：%s", "Download failed: %s", "下載失敗：%s", "下載失敗：%s", "ダウンロードに失敗しました：%s")
    val packUpdateSuccess = L("更新成功", "Updated", "更新成功", "更新成功", "更新しました")
    val packUpdateFailed = L("更新失败：%s", "Update failed: %s", "更新失敗：%s", "更新失敗：%s", "更新に失敗しました：%s")
    val packEmpty = L("暂无可用的登录方式", "No sign-in methods yet", "暫無可用的登入方式", "暫無可用的登入方式", "利用できるログイン方法はまだありません")
    val packEmptyHint = L(
        "联网刷新后显示可下载的校园功能包",
        "Refresh online to see downloadable campus packs.",
        "聯網重新整理後顯示可下載的校園功能包",
        "聯網重新整理後顯示可下載的校園功能包",
        "オンラインで更新すると、ダウンロード可能なキャンパスパックが表示されます"
    )
    val tabSchoolExclusive = L("学校专属", "School only", "學校專屬", "學校專屬", "学校専用")
    val tabGeneralTools = L("通用工具", "General tools", "通用工具", "通用工具", "汎用ツール")
    val packSearch = L("搜索登录方式", "Search sign-in methods", "搜尋登入方式", "搜尋登入方式", "ログイン方法を検索")
    val packSearchEmpty = L("没有匹配的登录方式", "No matching sign-in methods", "沒有符合的登入方式", "沒有符合的登入方式", "一致するログイン方法はありません")
    val packAccount = L("账号配置", "Account settings", "帳號設定", "帳號設定", "アカウント設定")
    val packKeepSecret = L(
        "已保存，留空沿用", "Saved, leave blank to keep", "已儲存，留空沿用", "已儲存，留空沿用", "保存済み（空欄ならそのまま）"
    )
    val packActivate = L("验证并启用", "Verify and use", "驗證並啟用", "驗證並啟用", "確認して使用")
    val packActivateHint = L("验证后保存", "Save after verification", "驗證後儲存", "驗證後儲存", "確認後に保存")
    val packActive = L("尚未验证", "Not verified yet", "尚未驗證", "尚未驗證", "未認証")
    val packTest = L("测试", "Test", "測試", "測試", "テスト")
    val packTestIdle = L("尚未测试", "Not tested yet", "尚未測試", "尚未測試", "未テスト")
    val packTesting = L("登录测试中…", "Testing sign-in…", "登入測試中…", "登入測試中…", "ログインをテスト中…")
    val packTestOk = L("登录成功", "Signed in successfully", "登入成功", "登入成功", "ログインに成功しました")
    val packTestFailed = L("登录失败：%s", "Sign-in failed: %s", "登入失敗：%s", "登入失敗：%s", "ログインに失敗しました：%s")
    val packWorking = L("处理中…", "Working…", "處理中…", "處理中…", "処理中…")
    val packActionFailed = L("操作失败：%s", "Failed: %s", "操作失敗：%s", "操作失敗：%s", "失敗しました：%s")
    val recordsRefresh = L("刷新", "Refresh", "重新整理", "重新整理", "更新")
    val packSyncDone = L(
        "已同步 %1\$d 门课程", "Synced %1\$d courses", "已同步 %1\$d 門課程", "已同步 %1\$d 門課程", "%1\$d 件の授業を同期しました"
    )
    val packNoData = L("暂无数据", "No data", "暫無資料", "暫無資料", "データはありません")
    val packResultCount = L("共 %d 条", "%d items", "共 %d 條", "共 %d 條", "全 %d 件")
    val packMissingForService = L(
        "请先在「学校登录」中下载并配置支持该功能的功能包",
        "Download and configure a pack that supports this feature in School sign-in first.",
        "請先在「學校登入」中下載並設定支援此功能的機能包",
        "請先在「學校登入」中下載並設定支援此功能的機能包",
        "先に「学校アカウントでログイン」でこの機能に対応したパックを設定してください",
    )

    // ── 考试/成绩/学分自动拉取 ──
    val refreshExams = L("刷新考试安排", "Refresh exams", "重新整理考試安排", "重新整理考試安排", "試験日程を更新")
    val refreshGrades = L("刷新成绩", "Refresh grades", "重新整理成績", "重新整理成績", "成績を更新")
    val refreshFailed = L("刷新失败：%s", "Refresh failed: %s", "重新整理失敗：%s", "重新整理失敗：%s", "更新に失敗しました：%s")
    val gradesCount = L("共 %d 门课程", "%d courses", "共 %d 門課程", "共 %d 門課程", "全 %d 科目")
    val creditsEarnedOfTotal = L(
        "已获学分 %s / 修读 %s", "Earned %s / attempted %s",
        "已獲學分 %s / 修讀 %s", "已獲學分 %s / 修讀 %s", "修得単位 %s / 履修 %s",
    )
    val gradesAverage = L("平均 %s", "Avg %s", "平均 %s", "平均 %s", "平均 %s")
    val creditPreviewGraduation = L(
        "毕业学分 %s / %s", "Degree %s / %s",
        "畢業學分 %s / %s", "畢業學分 %s / %s", "卒業単位 %s / %s",
    )
    val creditPreviewPublic = L(
        "公选课 %s / %s", "Public electives %s / %s",
        "公選課 %s / %s", "公選課 %s / %s", "共通選択 %s / %s",
    )
    val creditPreviewGroup = L(
        "%1\$s %2\$s / %3\$s", "%1\$s %2\$s / %3\$s",
        "%1\$s %2\$s / %3\$s", "%1\$s %2\$s / %3\$s", "%1\$s %2\$s / %3\$s",
    )
    val creditsFailedCount = L("未通过 %d 门", "%d failed", "未通過 %d 門", "未通過 %d 門", "単位未修得 %d 件")
    val creditsValue = L("%s 学分", "%s credits", "%s 學分", "%s 學分", "%s 単位")
    val refreshCredits = L("刷新学分", "Refresh credits", "重新整理學分", "重新整理學分", "単位を更新")
    val examsKept = L("未获取到可写入的考试，已保留原日程", "No scheduled exams found. Existing events kept.", "沒有可寫入的考試，已保留原行程", "沒有可寫入的考試，已保留原行程", "登録可能な試験がないため既存の予定を保持しました")
    val examsUpdated = L("考试安排已更新", "Exam schedule updated", "考試安排已更新", "考試安排已更新", "試験日程を更新しました")
    val gradesUpdated = L("成绩已更新", "Grades updated", "成績已更新", "成績已更新", "成績を更新しました")
    val creditsUpdated = L("学分已更新", "Credits updated", "學分已更新", "學分已更新", "単位を更新しました")
    val creditRequirementSummary = L(
        "已修 %s / 要求 %s 学分", "Earned %s / required %s",
        "已修 %s / 要求 %s 學分", "已修 %s / 要求 %s 學分", "修得 %s / 必要 %s 単位",
    )
    val creditProgressValue = L(
        "%s / %s 学分", "%s / %s credits", "%s / %s 學分", "%s / %s 學分", "%s / %s 単位",
    )
    val creditsRemaining = L("还差 %s 学分", "%s credits left", "還差 %s 學分", "還差 %s 學分", "残り %s 単位")
    val creditsMet = L("已满足要求", "Requirement met", "已滿足要求", "已滿足要求", "要件を満たしています")
    val creditGroupGraduation = L("毕业学分要求", "Graduation requirements", "畢業學分要求", "畢業學分要求", "卒業単位要件")
    val creditGroupPublic = L("公选课学分要求", "Public elective requirements", "公選課學分要求", "公選課學分要求", "共通選択科目の要件")
    val updateRunning = L("正在自动更新课表…", "Updating timetable…", "正在自動更新課表…", "正在自動更新課表…", "時間割を自動更新中…")
    val updateNeedLogin = L(
        "请先登录教务系统，登录后会自动继续更新课表",
        "Sign in to the portal; the timetable will update automatically afterwards",
        "請先登入教務系統，登入後會自動繼續更新課表",
        "請先登入教務系統，登入後會自動繼續更新課表",
        "先に教務システムへログインしてください。ログイン後、時間割を自動で更新します",
    )
    val updateSuccess = L("课表已更新（%d 门课程）", "Timetable updated (%d courses)", "課表已更新（%d 門課程）", "課表已更新（%d 門課程）", "時間割を更新しました（%d 科目）")
    val updateIntervalTitle = L("自动更新频率", "Auto-update frequency", "自動更新頻率", "自動更新頻率", "自動更新の頻度")
    val switchedSemester = L(
        "已创建并切换到新学期课表「%s」",
        "Created and switched to the new timetable “%s”.",
        "已建立並切換到新學期課表「%s」",
        "已建立並切換至新學期課表「%s」",
        "新学期の時間割「%s」を作成し、切り替えました",
    )
    val updateSource = L("更新来源", "Update source", "更新來源", "更新來源", "更新元")
    val updateLastTime = L("上次更新", "Last updated", "上次更新", "上次更新", "前回の更新")
    val updateLastAt = L("上次更新 %s", "Last updated %s", "上次更新 %s", "上次更新 %s", "前回の更新 %s")
    val updateLastChanges = L("上次变化", "Last changes", "上次變化", "上次變化", "前回の変更")
    val updateNext = L("下次自动更新", "Next auto update", "下次自動更新", "下次自動更新", "次回の自動更新")
    val updateNever = L("尚未更新", "Never updated", "尚未更新", "尚未更新", "未更新")
    val updateNoChanges = L("与上次一致", "No changes", "與上次一致", "與上次一致", "変更なし")
    val updateChanges = L(
        "新增 %d · 移除 %d · 调整 %d", "Added %d · Removed %d · Changed %d",
        "新增 %d · 移除 %d · 調整 %d", "新增 %d · 移除 %d · 調整 %d", "追加 %d · 削除 %d · 変更 %d",
    )
    val updateCoursesTotal = L("当前共 %d 门课程", "%d courses in total", "目前共 %d 門課程", "目前共 %d 門課程", "現在 %d 科目")
    val updateManualMode = L("仅手动更新", "Manual only", "僅手動更新", "僅手動更新", "手動のみ")
    val updateNextPending = L("更新后开始计时", "Starts after first update", "更新後開始計時", "更新後開始計時", "初回更新後に開始")
    val updateNextAt = L("%s", "%s", "%s", "%s", "%s")
    val overwriteTitle = L("首次同步将覆盖课表", "Replace this timetable?", "首次同步將覆蓋課表", "首次同步將覆蓋課表", "初回同期で時間割を上書きします")
    val overwriteBody = L(
        "同步成功后，「%s」中现有的 %d 门课程（含手动添加的课程）将全部被替换。后续同步会保留手动课程。",
        "The first successful sync will replace all courses in “%s” (%d), including manual entries. Later syncs keep manual courses.",
        "同步成功後，「%s」中現有的 %d 門課程（含手動新增的課程）將全部被替換。後續同步會保留手動課程。",
        "同步成功後，「%s」中現有的 %d 門課程（包括手動新增的課程）將全部被取代。之後同步會保留手動課程。",
        "初回同期に成功すると「%s」の既存の授業 %d 件（手動登録を含む）を置き換えます。次回からは手動登録を保持します。",
    )
    val overwriteConfirm = L("覆盖并同步", "Replace and sync", "覆蓋並同步", "覆蓋並同步", "上書きして同期")
    val overwriteCancel = L("取消", "Cancel", "取消", "取消", "キャンセル")
    val sourceChanged = L("学校、课表或配置已变化，请重新选择后同步", "School, timetable or settings changed. Select again.", "學校、課表或設定已變更，請重新選擇", "學校、課表或設定已變更，請重新選擇", "学校、時間割または設定が変わりました。再選択してください")
    val updateNow = L("立即更新", "Update now", "立即更新", "立即更新", "今すぐ更新")
    val updateTargetTitle = L("更新到课表", "Update to timetable", "更新到課表", "更新到課表", "更新先の時間割")
    val updateNoSourceTitle = L("尚未接入课表更新", "Timetable update not configured", "尚未接入課表更新", "尚未接入課表更新", "時間割更新が未設定")
    val updateNoSourceHint = L(
        "请先在「学校登录」中验证并启用学校", "Verify and use a school in School sign-in first.",
        "請先在「學校登入」中驗證並啟用學校", "請先在「學校登入」中驗證並啟用學校",
        "先に「学校アカウントでログイン」で学校を確認して有効にしてください",
    )

    fun updateIntervalLabel(hours: Int): String {
        val label = when (hours) {
            0 -> L("仅手动", "Manual only", "僅手動", "僅手動", "手動のみ")
            6 -> L("每 6 小时", "Every 6 hours", "每 6 小時", "每 6 小時", "6 時間ごと")
            12 -> L("每 12 小时", "Every 12 hours", "每 12 小時", "每 12 小時", "12 時間ごと")
            24 -> L("每天", "Daily", "每天", "每天", "毎日")
            72 -> L("每 3 天", "Every 3 days", "每 3 天", "每 3 天", "3 日ごと")
            168 -> L("每周", "Weekly", "每週", "每週", "毎週")
            else -> L("每 %d 小时", "Every %d hours", "每 %d 小時", "每 %d 小時", "%d 時間ごと")
        }
        return label()
    }
    val packCookieFetch = L("前往获取", "Get Cookie", "前往取得", "前往取得", "取得する")
    val packCookieImport = L("导入", "Import", "匯入", "導入", "取り込む")
    val packCookieCaptureTitle = L("获取 Cookie", "Get Cookie", "取得 Cookie", "取得 Cookie", "Cookie を取得")
    val packCookieHint = L(
        "请先登录教务系统，完成后点击右下角「导入」",
        "Sign in to the academic system, then tap Import at bottom right",
        "請先登入教務系統，完成後點擊右下角「匯入」",
        "請先登入教務系統，完成後點擊右下角「導入」",
        "先に教務システムにログインし、完了後に右下の「取り込む」を押してください",
    )
    val packCookieEmpty = L(
        "未获取到 Cookie，请确认已登录教务系统",
        "No Cookie found. Make sure you are signed in.",
        "未取得 Cookie，請確認已登入教務系統",
        "未取得 Cookie，請確認已登入教務系統",
        "Cookie を取得できません。ログイン済みか確認してください",
    )
    val portalSignIn = L("网页登录", "Web sign-in", "網頁登入", "網頁登入", "Webログイン")
    val packCookieNoWeb = L(
        "当前设备不支持内嵌网页，无法自动获取 Cookie",
        "This device cannot open the embedded webpage to get Cookie",
        "目前裝置不支援內嵌網頁，無法自動取得 Cookie",
        "目前裝置不支援內嵌網頁，無法自動取得 Cookie",
        "この端末では内蔵 Web ページを開けません",
    )
    val packCookieNoUrl = L(
        "请先填写教务网址",
        "Enter the academic system URL first",
        "請先填寫教務網址",
        "請先填寫教務網址",
        "先に教務システムの URL を入力してください",
    )
    val packCookieDone = L("已填入 Cookie", "Cookie filled", "已填入 Cookie", "已填入 Cookie", "Cookie を入力しました")
    val packCookieLoading = L(
        "正在获取 Cookie…",
        "Getting Cookie…",
        "正在取得 Cookie…",
        "正在取得 Cookie…",
        "Cookie を取得中…",
    )
    val packResetData = L("重置登录数据", "Reset sign-in data", "重置登入資料", "重置登入資料", "ログイン情報をリセット")
    val packResetDone = L(
        "已重置当前学校的登录数据，请重新登录",
        "Sign-in data for this school has been reset. Please sign in again.",
        "已重置目前學校的登入資料，請重新登入",
        "已重置目前學校的登入資料，請重新登入",
        "この学校のログイン情報をリセットしました。再度ログインしてください",
    )

}
