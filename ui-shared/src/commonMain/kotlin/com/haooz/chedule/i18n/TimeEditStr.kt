package com.haooz.chedule.i18n

/** 时间配置编辑页（编辑作息：节次时间、快捷设置、特殊时间块）文案 */
object TimeEditStr {

    // ---- 页面骨架 ----
    val editRoutine = L("编辑作息", "Edit Routine", "編輯作息", "編輯作息", "時間設定を編集")
    val saveAndClose = L("保存并关闭", "Save & Close", "儲存並關閉", "保存並關閉", "保存して閉じる")

    // ---- 作息元信息 ----
    val routineNamePlaceholder = L("请输入作息名称", "Enter a routine name", "請輸入作息名稱", "請輸入作息名稱", "時間設定名を入力してください")
    val effectiveDate = L("生效日期", "Effective Date", "生效日期", "生效日期", "適用日")
    val effectiveDateSummaryN = L("每年 %d月%d日起自动切换", "Switches automatically every year starting %d/%d", "每年 %d月%d日起自動切換", "每年 %d月%d日起自動切換", "毎年 %d月%d日から自動切り替え")
    val effectiveDateDialogSummary = L("到这一天自动切换到该作息", "Switches to this routine automatically on this date", "到這一天自動切換到該作息", "到這一天自動切換到該作息", "この日になると自動的にこの時間設定に切り替わります")
    val deleteRoutine = L("删除作息", "Delete Routine", "刪除作息", "刪除作息", "時間設定を削除")
    val deleteRoutineConfirm = L("确定要删除作息「%s」吗？\n此操作不可撤销。", "Delete routine \"%s\"?\nThis action cannot be undone.", "確定要刪除作息「%s」嗎？\n此操作無法復原。", "確定要刪除作息「%s」嗎？\n此操作無法復原。", "時間設定「%s」を削除してもよろしいですか？\nこの操作は取り消せません。")

    // ---- 快捷设置时间 ----
    val quickTimeSettings = L("快捷设置时间", "Quick Time Setup", "快捷設定時間", "快捷設定時間", "時刻を簡単に設定")
    val classDurationTitle = L("每节课时长", "Class Duration", "每節課時長", "每節課時長", "1時限あたりの長さ")
    val shortBreakTitle = L("课间休息", "Short Break", "課間休息", "課間休息", "休憩時間")
    val shortBreakDurationTitle = L("小课间休息时长", "Short Break Duration", "小課間休息時長", "小課間休息時長", "短い休み時間の長さ")
    val longBreakTitle = L("大课间休息", "Long Break", "大課間休息", "大課間休息", "長い休み時間")
    val longBreakMorningTitle = L("上午大课间休息", "Morning Long Break", "上午大課間休息", "上午大課間休息", "午前の長い休み時間")
    val longBreakAfternoonTitle = L("下午大课间休息", "Afternoon Long Break", "下午大課間休息", "下午大課間休息", "午後の長い休み時間")
    val longBreakEveningTitle = L("晚上大课间休息", "Evening Long Break", "晚上大課間休息", "晚上大課間休息", "夜の長い休み時間")
    val longBreakMorningSetting = L("上午大课间设置", "Morning Long Break Settings", "上午大課間設定", "上午大課間設定", "午前の長い休み時間の設定")
    val longBreakAfternoonSetting = L("下午大课间设置", "Afternoon Long Break Settings", "下午大課間設定", "下午大課間設定", "午後の長い休み時間の設定")
    val longBreakEveningSetting = L("晚上大课间设置", "Evening Long Break Settings", "晚上大課間設定", "晚上大課間設定", "夜の長い休み時間の設定")
    val morningStartTitle = L("上午开始时间", "Morning Start", "上午開始時間", "上午開始時間", "午前の開始時刻")
    val afternoonStartTitle = L("下午开始时间", "Afternoon Start", "下午開始時間", "下午開始時間", "午後の開始時刻")
    val eveningStartTitle = L("晚上开始时间", "Evening Start", "晚上開始時間", "晚上開始時間", "夜の開始時刻")
    val minutesN = L("%d分钟", "%d min", "%d分鐘", "%d分鐘", "%d分")
    val afterSectionN = L("第%d节后", "After period %d", "第%d節後", "第%d節後", "第%d時限の後")
    val afterSectionMinutesN = L("第%d节后 %d分钟", "After period %d, %d min", "第%d節後 %d分鐘", "第%d節後 %d分鐘", "第%d時限の後、%d分")
    val apply = L("应用", "Apply", "應用", "應用", "適用")
    val timeApplied = L("课程时间已应用", "Class times applied", "課程時間已應用", "課程時間已應用", "授業時刻を適用しました")

    // ---- 节次时间 ----
    val sectionN = L("第%d节", "Period %d", "第%d節", "第%d節", "第%d時限")
    val sectionNameN = L("第%d节 %s", "Period %d: %s", "第%d節 %s", "第%d節 %s", "第%d時限 %s")
    val sectionTimeSettingsN = L("第%d节时间设置", "Set Period %d Time", "第%d節時間設定", "第%d節時間設定", "第%d時限の時間設定")
    val timeSettings = L("时间设置", "Time Settings", "時間設定", "時間設定", "時間設定")
    val customSectionName = L("自定义节次名称", "Custom period name", "自訂節次名稱", "自訂節次名稱", "時限名のカスタム")
    val morningSectionN = L("上午第%d节", "Morning period %d", "上午第%d節", "上午第%d節", "午前 第%d時限")
    val afternoonSectionN = L("下午第%d节", "Afternoon period %d", "下午第%d節", "下午第%d節", "午後 第%d時限")
    val eveningSectionN = L("晚上第%d节", "Evening period %d", "晚上第%d節", "晚上第%d節", "夜 第%d時限")
    val overlapPair = L("%s 与 %s", "%s and %s", "%s 與 %s", "%s 與 %s", "%s と %s")

    // ---- 特殊时间块 ----
    val specialBlocksTitle = L("特殊课程", "Special Blocks", "特殊課程", "特殊課程", "特別授業")
    val specialCourse = L("特殊课程", "Special block", "特殊課程", "特殊課程", "特別授業")
    val noSpecialBlocks = L("暂无特殊课程", "No special blocks yet", "暫無特殊課程", "暫無特殊課程", "特別授業はまだありません")
    val noSpecialBlocksSummary = L("点击添加早读、眼保健操等无编号时段", "Tap to add unnumbered blocks such as morning reading or eye exercises", "點選以新增早自習、眼保健操等無編號時段", "點擊以新增早讀、眼保健操等無編號時段", "タップして朝読書・目の体操などの番号なし時間帯を追加")
    val addSpecialBlock = L("添加特殊课程", "Add Special Block", "新增特殊課程", "添加特殊課程", "特別授業を追加")
    val editSpecialBlock = L("编辑特殊课程", "Edit Special Block", "編輯特殊課程", "編輯特殊課程", "特別授業を編集")
    val deleteSpecialBlock = L("删除特殊课程", "Delete Special Block", "刪除特殊課程", "刪除特殊課程", "特別授業を削除")
    val deleteSpecialBlockConfirm = L("确定要删除这条特殊课程吗？\n此操作不可撤销。", "Delete this special block?\nThis action cannot be undone.", "確定要刪除這條特殊課程嗎？\n此操作無法復原。", "確定要刪除這條特殊課程嗎？\n此操作不可撤銷。", "この特別授業を削除してもよろしいですか？\nこの操作は取り消せません。")
    val weekdaySchedule = L("按星期的安排", "Weekly Arrangement", "按星期的安排", "按星期的安排", "曜日ごとの予定")

    // ---- 时间重叠 ----
    val timeOverlap = L("时间重叠", "Time Overlap", "時間重疊", "時間重疊", "時間が重複しています")
    val timeOverlapBlocking = L("存在时间重叠，请重新设置", "There is a time overlap. Please adjust the times", "存在時間重疊，請重新設定", "存在時間重疊，請重新設定", "時間が重複しています。再設定してください")
    val timeOverlapWarningTitle = L("时间重叠（可继续保存）", "Time Overlap (Save Anyway)", "時間重疊（可繼續儲存）", "時間重疊（可繼續保存）", "時刻の重複（このまま保存可）")
    val overlapWarningBody = L("特殊课程会排在该时段之前，确认无误可继续保存", "Special blocks will be laid out before the overlapping periods. Save anyway if everything looks right", "特殊課程會排在該時段之前，確認無誤可繼續儲存", "特殊課程會排在該時段之前，確認無誤可繼續儲存", "特別授業はこの時間帯の前に配置されます。問題がなければそのまま保存できます。")
    val backToEdit = L("返回修改", "Go Back to Edit", "返回修改", "返回修改", "戻って編集")
    val saveAnyway = L("仍然保存", "Save Anyway", "仍然儲存", "仍然保存", "それでも保存")
    val everyDay = L("每天", "Every day", "每天", "每天", "毎日")
}
