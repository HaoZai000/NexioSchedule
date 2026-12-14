package com.haooz.chedule.i18n

/** 课表主页 / 课表外观 / 网页导入文案 */
object SchedStr {

    // ── 课表顶栏 ──
    val onBreak = L("放假中", "On break", "放假中", "放假中", "休暇中")
    val semesterNotStarted = L("学期未开始", "Semester not started", "學期未開始", "學期未開始", "学期がまだ始まっていません")
    val scheduleAppearance = L("课表外观", "Appearance", "課表外觀", "課表外觀", "時間割の外観")
    val switchSchedule = L("课表切换", "Switch schedule", "課表切換", "課表切換", "時間割の切り替え")

    // ── 课卡徽标 ──
    val badgeHoliday = L("假", "H", "假", "假", "休")
    val badgeAdjusted = L("调", "Adj", "調", "調", "振替")

    // ── 时间轴视图 ──
    val viewAsTimeline = L("时间轴视图", "Timeline view", "時間軸檢視", "時間軸視圖", "タイムライン表示")
    val viewAsWeek = L("周视图", "Week view", "週檢視", "週視圖", "週表示")
    /** 今日页的列表视图只显示选中那一天，菜单里叫「日视图」而不是「周视图」。 */
    val viewAsDay = L("日视图", "Day view", "日檢視", "日視圖", "日表示")
    val switchView = L("切换视图", "Switch view", "切換檢視", "切換視圖", "表示を切り替え")
    val timelineFixedHeight = L("时间轴按真实时长", "Real duration", "時間軸按真即時長", "時間軸按真實時長", "タイムラインを実際の時間で表示")

    // ── 课表网格 / 课程详情 ──
    val specialCourses = L("特殊课程", "Special block", "特殊課程", "特殊課程", "特別授業")
    val unnamed = L("未命名", "Unnamed", "未命名", "未命名", "名称未設定")
    val lunchBreak = L("午休", "Lunch break", "午休", "午休", "昼休み")
    val dinnerBreak = L("晚休", "Dinner break", "晚休", "晚休", "夕食休憩")
    val addCourse = L("添加课程", "Add Course", "新增課程", "添加課程", "授業を追加")
    val nextDayTime = L("次日%s", "Next day %s", "次日%s", "次日%s", "翌日 %s")
    val enterName = L("请输入名称", "Please enter a name", "請輸入名稱", "請輸入名稱", "名前を入力してください")
    val selectAtLeastOneDay = L("请选择至少一个星期", "Please select at least one day", "請選擇至少一個星期", "請選擇至少一個星期", "曜日を1つ以上選択してください")
    val overlapHint = L("与「%s」在第 %s 周重叠", "Overlaps with \"%s\" in week(s) %s", "與「%s」在第 %s 週重疊", "與「%s」在第 %s 週重疊", "「%s」と第%s週で重複しています")
    /** 选了多天时的重叠提示：同一天的重叠要能看出是周几 */
    val overlapHintDay = L("周%s 与「%s」在第 %s 周重叠", "%s: overlaps with \"%s\" in week(s) %s", "週%s 與「%s」在第 %s 週重疊", "週%s 與「%s」在第 %s 週重疊", "%s曜：「%s」と第%s週で重複しています")
    /** 重叠展开浮层标题：本周同一处真冲突的课程数量。 */
    val overlapCoursesN = L("%d门重叠课程", "%d overlapping courses", "%d門重疊課程", "%d門重疊課程", "%d 件の授業が重複")

    // ── 课表外观 ──
    val schedule = L("课程表", "Schedule", "課程表", "課程表", "時間割")
    val applyChanges = L("应用", "Apply", "應用", "應用", "適用")
    val applying = L("正在应用", "Applying", "正在應用", "正在應用", "適用中")
    val combinationN = L("搭配 %d", "Combination %d", "搭配 %d", "搭配 %d", "組み合わせ %d")
    val wallpaper = L("壁纸", "Wallpaper", "桌布", "壁紙", "壁紙")
    val clearWallpaper = L("清除壁纸", "Remove wallpaper", "清除桌布", "清除壁紙", "壁紙を解除")
    val effects = L("效果", "Effects", "效果", "效果", "効果")
    val customize = L("自定义", "Customize", "自訂", "自訂", "カスタマイズ")
    val followApp = L("跟随应用", "Follow app", "跟隨應用", "跟隨應用", "アプリに合わせる")
    val followSystem = L("跟随系统", "Follow system", "跟隨系統", "跟隨系統", "システムに従う")
    val defaultTheme = L("默认主题", "Default theme", "預設主題", "預設主題", "デフォルトのテーマ")
    val wallpaperBrightness = L("壁纸亮度", "Wallpaper brightness", "桌布亮度", "壁紙亮度", "壁紙の明るさ")
    val wallpaperBlur = L("壁纸模糊", "Wallpaper blur", "桌布模糊", "壁紙模糊", "壁紙のぼかし")
    val cardTint = L("卡片着色程度", "Card tint", "卡片著色程度", "卡片著色程度", "カードの着色度")
    val cardOpacity = L("卡片不透明度", "Card opacity", "卡片不透明度", "卡片不透明度", "カードの不透明度")
    val cardBlur = L("卡片模糊", "Card blur", "卡片模糊", "卡片模糊", "カードのぼかし")
    val cardRefraction = L("卡片折射", "Card refraction", "卡片折射", "卡片折射", "カードの屈折")
    val cardEdgeThickness = L("边缘厚度", "Edge thickness", "邊緣厚度", "邊緣厚度", "エッジの厚み")
    val cardRim = L("高光描边", "Rim highlight", "高光描邊", "高光描邊", "ハイライトの輪郭")
    val noMaterial = L("无材质", "No Material", "無材質", "無材質", "マテリアルなし")
    val wallpaperRequired = L("需设置壁纸", "Wallpaper required", "需設定桌布", "需設定壁紙", "壁紙の設定が必要です")
    // 卡片玻璃要 AGSL 着色；Android 12 / 12L 只有模糊，卡片退纯色
    val cardGlassUnsupported = L("当前系统版本卡片不支持玻璃", "Glass cards need Android 13 or later", "當前系統版本卡片不支援玻璃", "當前系統版本卡片不支持玻璃", "この OS バージョンではカードのガラスは使えません")
    val courseCardHeight = L("课程卡片高度", "Course card height", "課程卡片高度", "課程卡片高度", "授業カードの高さ")
    val courseCardCornerRadius = L("课程卡片圆角", "Course card corner radius", "課程卡片圓角", "課程卡片圓角", "授業カードの角丸")
    val cardContentAlignment = L("卡片内容对齐方式", "Card content alignment", "卡片內容對齊方式", "卡片內容對齊方式", "カード内容の整列方法")
    val cardTextColor = L("卡片文字颜色", "Card text color", "卡片文字顏色", "卡片文字顏色", "カードの文字色")
    val cardTextScale = L("卡片文字缩放比例", "Card text scale", "卡片文字縮放比例", "卡片文字縮放比例", "カード文字の拡大縮小率")
    val showClassroom = L("显示地点", "Show classroom", "顯示地點", "顯示地點", "場所を表示")
    val showTeacher = L("显示教师", "Show teacher", "顯示教師", "顯示教師", "担当教員を表示")
    val breakDividers = L("午休晚休分界线", "Lunch/dinner break dividers", "午休晚休分界線", "午休晚休分界線", "昼休みと夕食休憩の区切り")
    val weekGridLines = L("周视图网格线", "Week view grid lines", "週檢視網格線", "週視圖網格線", "週表示のグリッド線")

    // ── 网页导入（WebView） ──
    val importDone = L("导入完成", "Import completed", "匯入完成", "導入完成", "インポート完了")
    val noImportScript = L("无导入脚本", "No import script", "無匯入腳本", "無導入腳本", "インポートスクリプトがありません")
    val webImportSubtitle = L("登入教务系统 → 按照提示进行导入", "Sign in to the school portal → follow the prompts to import", "登入教務系統 → 按照提示進行匯入", "登入教務系統 → 按照提示進行導入", "学務システムにログイン → 表示された手順に従ってインポート")
    val desktopMode = L("桌面版", "Desktop", "桌面版", "桌面版", "デスクトップ版")
    val mobileMode = L("手机版", "Mobile", "手機版", "手機版", "スマートフォン版")
    val toggleDesktopMode = L("切换手机版/桌面版", "Switch mobile/desktop", "切換手機版/桌面版", "切換手機版/桌面版", "スマホ版／デスクトップ版を切り替え")
    val runImport = L("执行导入", "Run import", "執行匯入", "執行導入", "インポートを実行")
    val runningImportScript = L("正在执行导入脚本…", "Running import script…", "正在執行匯入腳本…", "正在執行導入腳本…", "インポートスクリプトを実行中…")
    val scriptDownloadFailed = L("脚本下载失败：%s", "Failed to download script: %s", "腳本下載失敗：%s", "腳本下載失敗：%s", "スクリプトのダウンロードに失敗：%s")
    val selectScheduleToImport = L("选择要导入的课表", "Select a schedule to import", "選擇要匯入的課表", "選擇要導入的課表", "インポートする時間割を選択してください")
    val importTargetHint = L("导入的课程将写入所选课表，当前课表不会受影响", "Imported courses will be written to the selected schedule; the current one is not affected", "匯入的課程將寫入所選課表，當前課表不會受影響", "導入的課程將寫入所選課表，當前課表不會受影響", "インポートした授業は選択した時間割に書き込まれ、現在の時間割には影響しません")
    val currentTag = L("当前", "Current", "當前", "當前", "現在")
}
