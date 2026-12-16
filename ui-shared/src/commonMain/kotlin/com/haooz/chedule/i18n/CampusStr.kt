package com.haooz.chedule.i18n

internal object CampusStr {
    val title = L("校园生活", "Campus Life", "校園生活", "校園生活", "キャンパスライフ")
    val pull = L("下拉进入校园生活", "Pull down to open Campus Life", "下拉進入校園生活", "下拉進入校園生活", "下に引いてキャンパスライフを開く")
    val release = L("松开进入校园生活", "Release to open Campus Life", "放開進入校園生活", "放手進入校園生活", "指を離してキャンパスライフを開く")
    val open = L("进入校园生活", "Open Campus Life", "進入校園生活", "進入校園生活", "キャンパスライフを開く")
    val returnHome = L("返回首页", "Back to Home", "返回首頁", "返回首頁", "ホームに戻る")

    val school = L("学校登录", "School sign-in", "學校登入", "學校登入", "学校アカウントでログイン")
    val exams = L("考试安排", "Exam schedule", "考試安排", "考試安排", "試験日程")
    val grades = L("成绩查询", "Grades", "成績查詢", "成績查詢", "成績照会")
    val update = L("课表更新", "Timetable updates", "課表更新", "課表更新", "時間割の更新")
    val credits = L("选修学分查询", "Elective credits", "選修學分查詢", "選修學分查詢", "選択科目の単位")
    val unavailable = L("暂未开放", "Coming soon", "尚未開放", "尚未開放", "準備中")
    val preview = L("功能预览", "Preview", "功能預覽", "功能預覽", "プレビュー")
    val examsHint = L("同步显示在「今日」和「课程表」", "Exams also appear in Today and Timetable.", "同步顯示在「今日」和「課程表」", "同步顯示在「今日」和「課程表」", "試験は「今日」と「時間割」にも表示されます")
    val gradesHint = L("按学期查看各科成绩", "View grades by term.", "按學期查看各科成績", "按學期查看各科成績", "学期ごとに成績を確認")
    val updateHint = L("同步教务系统的最新课表", "Sync your timetable with your school.", "同步教務系統的最新課表", "同步教務系統的最新課表", "学校の最新の時間割を同期")
    val creditsHint = L("查看已修和剩余选修学分", "Check earned and remaining elective credits.", "查看已修及剩餘選修學分", "查看已修及剩餘選修學分", "選択科目の修得単位と残りを確認")

    val springSummer = L("%d年 春夏学期", "Spring / Summer %d", "%d年 春夏學期", "%d年 春夏學期", "%d年 春夏学期")
    val autumnWinter = L("%d年 秋冬学期", "Autumn / Winter %d", "%d年 秋冬學期", "%d年 秋冬學期", "%d年 秋冬学期")

    val now = L("正在", "Now", "正在", "正在", "現在")
    val ongoing = L("正在考试", "In progress", "正在考試", "正在考試", "試験中")
    val upcoming = L("待考", "Upcoming", "待考", "待考", "これからの試験")
    val empty = L("还没有考试安排", "No exams yet", "還沒有考試安排", "暫無考試安排", "試験の予定はありません")
    val addFirst = L("手动添加第一场考试", "Add your first exam", "手動新增第一場考試", "手動新增首場考試", "最初の試験を追加")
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
    val packDownloading = L("下载中…", "Downloading…", "下載中…", "下載中…", "ダウンロード中…")
    val packInstalled = L("已下载", "Downloaded", "已下載", "已下載", "ダウンロード済み")
    val packUninstall = L("移除功能包", "Remove pack", "移除功能包", "移除功能包", "パックを削除")
    val packVersion = L("版本 %s", "Version %s", "版本 %s", "版本 %s", "バージョン %s")
    val packMaintainer = L("维护者：%s", "Maintainer: %s", "維護者：%s", "維護者：%s", "メンテナー：%s")
    val packCapabilities = L("支持功能", "Capabilities", "支援功能", "支援功能", "対応機能")
    val packLoadFailed = L("加载失败：%s", "Failed to load: %s", "載入失敗：%s", "載入失敗：%s", "読み込みに失敗しました：%s")
    val packDownloadFailed = L("下载失败：%s", "Download failed: %s", "下載失敗：%s", "下載失敗：%s", "ダウンロードに失敗しました：%s")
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
    val packSave = L("保存配置", "Save settings", "儲存設定", "儲存設定", "設定を保存")
    val packSaved = L("配置已保存", "Settings saved", "設定已儲存", "設定已儲存", "設定を保存しました")
    val packWorking = L("处理中…", "Working…", "處理中…", "處理中…", "処理中…")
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
    val refreshFailed = L("刷新失败：%s", "Refresh failed: %s", "重新整理失敗：%s", "重新整理失敗：%s", "更新に失敗しました：%s")
    val gradesCount = L("共 %d 门课程", "%d courses", "共 %d 門課程", "共 %d 門課程", "全 %d 科目")
    val creditsEarnedOfTotal = L(
        "已获学分 %s / 修读 %s", "Earned %s / attempted %s",
        "已獲學分 %s / 修讀 %s", "已獲學分 %s / 修讀 %s", "修得単位 %s / 履修 %s",
    )
    val creditsFailedCount = L("未通过 %d 门", "%d failed", "未通過 %d 門", "未通過 %d 門", "単位未修得 %d 件")
}
