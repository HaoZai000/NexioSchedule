package com.haooz.chedule.i18n

/** 课程时间设置页（节次骨架与作息方案）文案 */
object TimeCfgStr {

    // ---- 时段 ----
    val morning = L("上午", "Morning", "上午", "上午", "午前")
    val afternoon = L("下午", "Afternoon", "下午", "下午", "午後")
    val evening = L("晚上", "Evening", "晚上", "晚上", "夜")

    // ---- 节次骨架 ----
    val sectionCountTitle = L("课表节数", "Schedule Sections", "課表節數", "課表節數", "時間割の時限数")
    val sectionCountDialogTitle = L("课表节数设置", "Set Schedule Sections", "課表節數設定", "課表節數設定", "時間割の時限数設定")
    val sectionsSummaryN = L("上午 %d 节 · 下午 %d 节 · 晚上 %d 节", "Morning: %d · Afternoon: %d · Evening: %d", "上午 %d 節 · 下午 %d 節 · 晚上 %d 節", "上午 %d 節 · 下午 %d 節 · 晚上 %d 節", "午前 %d 時限 · 午後 %d 時限 · 夜 %d 時限")
    val sectionsBriefN = L("上午%d·下午%d·晚上%d · %d 套作息", "Morning %d · Afternoon %d · Evening %d · %d routines", "上午%d·下午%d·晚上%d · %d 套作息", "上午%d·下午%d·晚上%d · %d 套作息", "午前%d·午後%d·夜%d · %d パターン")
    val sectionsCompactN = L("上%d·下%d·晚%d", "M%d·A%d·E%d", "上%d·下%d·晚%d", "上%d·下%d·晚%d", "午前%d·午後%d·夜%d")
    val sectionsNote = L("节次决定课表的行数，所有作息方案共用", "Sections determine how many rows the schedule has and are shared by all routines", "節次決定課表的行數，所有作息方案共用", "節次決定課表的行數，所有作息方案共用", "時限数は時間割の行数を決定し、すべての時間割パターンで共通です。")
    val monthN = L("%d月", "%d", "%d月", "%d月", "%d月")

    // ---- 作息方案 ----
    val routinesTitle = L("作息方案", "Routines", "作息方案", "作息方案", "日課プラン")
    val effectiveFrom = L("%s生效", "Effective: %s", "%s生效", "%s生效", "%s から有効")
    val alwaysActive = L("始终生效", "Always active", "始終生效", "始終生效", "常に有効")
    val activeNow = L("生效中", "Active", "生效中", "生效中", "有効中")
    val addRoutine = L("添加作息", "Add Routine", "新增作息", "添加作息", "ルーチンを追加")
    val addRoutineSummary = L("同一套节次，换一套时间", "Same sections, different times", "同一套節次，換一套時間", "同一套節次，換一套時間", "同じ時限構成で、違う時刻")
    val routineNameLabel = L("作息名称", "Routine Name", "作息名稱", "作息名稱", "時間設定名")
    val defaultRoutineName = L("作息", "Routine", "作息", "作息", "生活リズム")
    // 中文侧与 core TimeConfig.DEFAULT_ROUTINE_NAME 逐字一致（旧数据迁移/播种名）。
    val seededRoutineName = L("默认作息", "Default routine", "預設作息", "默認作息", "既定の生活リズム")
    val effectiveFromN = L("即「%d月%d日」起使用这套时间", "These times take effect from %d/%d", "即「%d月%d日」起使用這套時間", "即「%d月%d日」起使用這套時間", "「%d月%d日」からこの時間設定を使用します")
    val routineDateTaken = L("该日期已有作息，请换一个生效日期", "A routine already exists on this date. Choose another date", "該日期已有作息，請換一個生效日期", "該日期已有作息，請換一個生效日期", "この日にはすでにルーチンがあります。別の適用日を選んでください")

    // ---- 从其他课表复制 ----
    val copyFromSchedule = L("从其他课表复制", "Copy from Another Schedule", "從其他課表複製", "從其他課表複製", "他の時間割からコピー")
    val copyFromScheduleSummary = L("完整复制该课表的节次与全部作息", "Copy all sections and routines from that schedule", "完整複製該課程表的節次與全部作息時間", "完整複製該課程表的節次與全部作息時間", "その時間割の時限とすべてのスケジュールをそのままコピーします")
    val noScheduleToCopy = L("没有其他课表可复制", "No other schedule to copy from", "沒有其他課表可複製", "沒有其他課表可複製", "コピーできる他の時間割がありません")
    val selectSchedule = L("选择课表", "Select Schedule", "選擇課表", "選擇課表", "時間割を選択")
    val confirmCopy = L("确定复制", "Copy", "確定複製", "確定複製", "コピーを確定")
    val copiedTimeConfig = L("已复制「%s」的时间配置", "Time settings copied from “%s”", "已複製「%s」的時間配置", "已複製「%s」的時間配置", "「%s」の時間設定をコピーしました")
}
