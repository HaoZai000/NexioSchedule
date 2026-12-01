package com.haooz.chedule.i18n

/** 节假日设置页（节假日 / 调休工作日 / 教学周重组 / 节假日课程排除）文案 */
object HolidayStr {

    // ---- 星期 ----

    /** 星期一～星期日完整称呼（周次选择器、条目摘要）。 */
    val weekdays = listOf(
        L("星期一", "Monday", "星期一", "星期一", "月曜日"),
        L("星期二", "Tuesday", "星期二", "星期二", "火曜日"),
        L("星期三", "Wednesday", "星期三", "星期三", "水曜日"),
        L("星期四", "Thursday", "星期四", "星期四", "木曜日"),
        L("星期五", "Friday", "星期五", "星期五", "金曜日"),
        L("星期六", "Saturday", "星期六", "星期六", "土曜日"),
        L("星期日", "Sunday", "星期日", "星期日", "日曜日"),
    )

    /** 星期范围选择器格子里的单字简称。 */
    val weekdayChars = listOf(
        L("一", "M", "一", "一", "月"),
        L("二", "T", "二", "二", "火"),
        L("三", "W", "三", "三", "水"),
        L("四", "T", "四", "四", "木"),
        L("五", "F", "五", "五", "金"),
        L("六", "S", "六", "六", "土"),
        L("日", "S", "日", "日", "日"),
    )

    // ---- 通用 ----
    val monthN = L("%d月", "%d", "%d月", "%d月", "%d月")
    val monthDayN = L("%d月%d日", "%d/%d", "%d月%d日", "%d月%d日", "%d月%d日")
    val prevMonth = L("上个月", "Previous month", "上個月", "上個月", "前の月")
    val nextMonth = L("下个月", "Next month", "下個月", "下個月", "次の月")
    val makeupConnector = L("补", "→", "補", "補", "補講")
    val pickDateShort = L("选择日期", "Pick date", "選擇日期", "選擇日期", "日付を選択")
    val weekWeekdayN = L("第%d周%s", "Week %d %s", "第%d周%s", "第%d周%s", "第%d週%s")
    val dateOutOfRange = L("日期超出范围", "Date out of range", "日期超出範圍", "日期超出範圍", "日付が範囲外です")
    val dateUnavailable = L("日期不可用", "Date unavailable", "日期不可用", "日期不可用", "日付を利用できません")
    val dateRangeTo = L(" 至 %s", " to %s", " 至 %s", " 至 %s", " ～ %s")
    val yearLabel = L("年份", "Year", "年份", "年份", "年")
    val nameLabel = L("名称", "Name", "名稱", "名稱", "名前")
    val adjustedDateLabel = L("调休日期", "Adjusted Workday Date", "調休日期", "調休日期", "振替休日の日付")
    val startLabel = L("开始", "Start", "開始", "開始", "開始")
    val endLabel = L("结束", "End", "結束", "結束", "終了")
    val sectionRangeLabel = L("节次范围", "Section Range", "節次範圍", "節次範圍", "時限の範囲")
    val sectionRangeN = L("第%d-%d节", "Periods %d-%d", "第%d-%d節", "第%d-%d節", "第%d-%d時限")

    // ---- 页面分段 ----
    val tabAnnual = L("年度安排", "This Year", "年度安排", "年度安排", "今年の予定")
    val tabOther = L("其他操作", "More", "其他操作", "其他操作", "その他の操作")

    // ---- 节假日 / 调休工作日 ----
    val annualTitle = L("假期与调休", "Holidays & Adjusted Days", "假期與調休", "假期與調休", "祝日と振替休日")
    val annualDesc = L("• 假期日期不会发送课程提醒\n• 调休日按补课安排调度课程", "• No course reminders are sent on holiday dates\n• Adjusted workdays follow the configured makeup classes", "• 假期日期不會傳送課程提醒\n• 補班日依補課安排調度課程", "• 假期日期不會傳送課程提醒\n• 調休日按補課安排調度課程", "• 休日には授業のリマインダーを送信しません\n• 振替出勤日は補講の設定に従って授業を調整します")
    val typeHolidayTag = L("假", "Off", "假", "假", "オフ")
    val typeWorkswapTag = L("班", "Work", "班", "班", "仕事")
    val holidayCountN = L("%d 个假期", "%d holidays", "%d 個假期", "%d 個假期", "%d 件の休暇")
    val workswapCountN = L("%d 个调休日", "%d adjusted workdays", "%d 個調休日", "%d 個調休日", "%d日分の振替休日")
    val totalDaysN = L("共 %d 天", "%d days", "共 %d 天", "共 %d 天", "合計 %d 日")
    val yearMonthN = L("%d年%d月", "%d/%d", "%d年%d月", "%d年%d月", "%d年%d月")
    val holidayDateRangeLabel = L("假期日期", "Holiday Dates", "假期日期", "假期日期", "休日")
    val rangePickHint = L("点选开始日和结束日", "Pick a start and end date", "點選開始日和結束日", "點選開始日和結束日", "開始日と終了日を選択")
    val emptyAnnualHint = L("本年度还没有假期或调休", "No holidays or adjusted days for this year", "本年度還沒有假期或調休", "本年度還沒有假期或調休", "今年はまだ休日や振替日がありません")
    val emptyAnnualDesc = L("一键导入法定节假日与补班安排", "Import statutory holidays and makeup days in one tap, editable afterwards", "一鍵匯入法定假日與補班安排", "一鍵導入法定假期與補班安排", "ワンタップで法定休日と振替出勤日をインポート")
    val importForYearN = L("导入 %d 年法定节假日", "Import %d statutory holidays", "匯入 %d 年法定節假日", "導入 %d 年法定節假日", "%d 年の法定祝日をインポート")
    val syncingLabel = L("同步中…", "Syncing…", "同步中…", "同步中…", "同期中…")
    val defaultHolidayName = L("节假日", "Holiday", "節假日", "節假日", "祝日")
    val defaultWorkswapName = L("调休工作日", "Adjusted workday", "調休工作日", "調休工作日", "振替出勤日")
    val addHoliday = L("添加节假日", "Add Holiday", "新增節假日", "添加節假日", "休日を追加")
    val addWorkswap = L("添加调休工作日", "Add Adjusted Workday", "新增調休工作日", "添加調休工作日", "振替休日（勤務日）を追加")
    val editHoliday = L("编辑节假日", "Edit Holiday", "編輯節假日", "編輯節假日", "祝日を編集")
    val editWorkswap = L("编辑调休工作日", "Edit Adjusted Workday", "編輯調休工作日", "編輯調休工作日", "振替出勤日を編集")
    val followCourseLabel = L("跟随课程", "Course to Follow", "跟隨課程", "跟隨課程", "追従する授業")
    val followPrefillNote = L("已按假期末尾推算预填，请以学校通知为准，保存后生效", "Pre-filled from the end of the holiday. Follow your school's official notice; takes effect after saving", "已依假期結束日推算預先填入，請以學校通知為準，儲存後生效", "已按假期結束日推算預先填入，請以學校通知為準，儲存後生效", "休みの最終日から推算して事前入力しました。学校の正式なお知らせを優先してください。保存後に反映されます")
    val makeupPending = L("待配置补班课程", "Makeup classes pending", "待配置補班課程", "待配置補班課程", "振替授業の設定待ち")
    val classOnN = L("上 %d月%d日 的课", "Class on %d/%d", "上 %d月%d日 的課", "上 %d月%d日 的課", "%d月%d日 の授業")
    val deleteRecord = L("删除记录", "Delete Record", "刪除記錄", "刪除記錄", "記録を削除")
    val deleteHolidayConfirm = L("确定要删除这条节假日记录吗？\n此操作不可撤销。", "Delete this holiday record?\nThis action cannot be undone.", "確定要刪除這筆節假日記錄嗎？\n此操作無法復原。", "確定要刪除這筆節假日記錄嗎？\n此操作無法復原。", "この祝日・休日の記録を削除しますか？\nこの操作は取り消せません。")
    val deleteWorkswapConfirm = L("确定要删除这条调休工作日记录吗？\n此操作不可撤销。", "Delete this adjusted workday record?\nThis action cannot be undone.", "確定要刪除這筆調休工作日記錄嗎？\n此操作無法復原。", "確定要刪除這條調休工作日記錄嗎？\n此操作無法復原。", "この振替勤務日の記録を削除してもよろしいですか？\nこの操作は取り消せません。")

    // ---- 校验 / 提示 ----
    val invalidDate = L("日期格式不正确", "Invalid date format", "日期格式不正確", "日期格式不正確", "日付の形式が正しくありません")
    val endBeforeStart = L("结束日期不能早于开始日期", "End date cannot be earlier than start date", "結束日期不能早於開始日期", "結束日期不能早於開始日期", "終了日は開始日より前に設定できません")
    val selectValidFollow = L("请明确选择有效的跟随周次和星期", "Please select a valid follow week and weekday", "請明確選擇有效的跟隨周次和星期", "請明確選擇有效的跟隨周次和星期", "有効な追従週と曜日を明示的に選択してください")
    val followWeekNoDate = L("该周次在当前课表下没有对应日期", "This week has no corresponding date in the current schedule", "該周次在當前課表下沒有對應日期", "該周次在當前課表下沒有對應日期", "この週は現在の時間割に対応する日付がありません")
    val dataReadFailedSave = L("节假日数据无法读取，未覆盖原数据", "Holiday data could not be read; original data was not overwritten", "節假日資料無法讀取，未覆蓋原資料", "節假日數據無法讀取，未覆蓋原數據", "祝日データを読み込めなかったため、元のデータは上書きしていません")
    val dataReadFailedDelete = L("节假日数据无法读取，未删除原数据", "Holiday data could not be read; original data was not deleted", "節假日資料無法讀取，未刪除原資料", "節假日數據無法讀取，未刪除原數據", "祝日データを読み込めなかったため、元のデータは削除していません")
    val saveFailedUnchanged = L("保存失败，现有规则未更改", "Save failed; existing rules remain unchanged", "儲存失敗，現有規則未更改", "保存失敗，現有規則未更改", "保存に失敗しました。既存のルールは変更されていません")
    val deleteFailedUnchanged = L("删除失败，现有规则未更改", "Delete failed; existing rules remain unchanged", "刪除失敗，現有規則未更改", "刪除失敗，現有規則未更改", "削除に失敗しました。既存のルールは変更されていません")
    val noSectionsConfigured = L("当前课表尚未配置节次", "No sections configured in the current schedule", "當前課表尚未配置節次", "當前課表尚未配置節次", "現在の時間割には時限が設定されていません")
    val sectionRangeChanged = L("当前课表节次范围已变化，请重新选择", "The section range of the current schedule has changed. Please select again", "當前課表節次範圍已變化，請重新選擇", "當前課表節次範圍已變化，請重新選擇", "現在の時間割の時限範囲が変更されました。再選択してください")
    val noWeekToReorganize = L("当前课表没有可用的原始周次可重组", "No original week is available to reorganize in the current schedule", "當前課表沒有可用的原始周次可重組", "當前課表沒有可用的原始周次可重組", "現在の時間割には再編成可能な元の週がありません")
    val enterNameFirst = L("请先填写名称", "Enter a name first", "請先填寫名稱", "請先填寫名稱", "先に名前を入力してください")
    val cannotSave = L("无法保存", "Cannot save", "無法儲存", "無法保存", "保存できません")
    val fetchFailed = L("获取节假日失败，请检查网络后重试", "Failed to fetch holidays. Check your network and try again", "取得節假日失敗，請檢查網路後重試", "獲取節假日失敗，請檢查網絡後重試", "祝日の取得に失敗しました。ネットワークを確認して再試行してください")
    val cannotSaveWithError = L("无法保存：%s", "Cannot save: %s", "無法儲存：%s", "無法保存：%s", "保存できません：%s")

    // ---- 教学周重组 ----
    val reorgTitle = L("教学周重组", "Teaching Week Reorganization", "教學周重組", "教學周重組", "教授週の再編成")
    val reorgDesc = L("• 长假可能带来教学周的重组，并引发后续教学周的顺延更改\n• 可在此进行教学周重组，后续教学周将重新分配计算", "• Long breaks may reorganize teaching weeks and shift the following ones\n• Reorganize teaching weeks here; subsequent weeks will be recalculated", "• 長假可能導致教學週重組，並造成後續教學週順延\n• 可在這裡進行教學週重組，後續教學週將重新分配計算", "• 長假可能導致教學週重組，並造成後續教學週順延\n• 可於此進行教學週重組，後續教學週將重新分配計算", "• 長期の休みにより授業週が再編成され、以降の授業週が繰り下がる場合があります\n• ここで授業週を再編成できます。以降の授業週は再計算されます")
    val reorgRuleN = L("重组规则 %d", "Rule %d", "重組規則 %d", "重組規則 %d", "再編成ルール %d")
    val originalWeekN = L("原始第%d周", "Original week %d", "原始第%d周", "原始第%d周", "元の第%d週")
    val teachingWeekN = L("教学第%d周", "Teaching week %d", "教學第%d周", "教學第%d周", "授業第 %d 週")
    val addReorgRule = L("添加教学周重组规则", "Add Reorganization Rule", "新增教學周重組規則", "添加教學周重組規則", "教授週の再編成ルールを追加")
    val editReorgRule = L("编辑教学周重组规则", "Edit Reorganization Rule", "編輯教學周重組規則", "編輯教學周重組規則", "教授週の再編成ルールを編集")
    val deleteReorgRule = L("删除教学周重组规则", "Delete Reorganization Rule", "刪除教學周重組規則", "刪除教學周重組規則", "教授週の再編成ルールを削除")
    val deleteReorgConfirm = L("删除后，受影响的后续教学周会重新计算。确定删除这条规则吗？", "After deletion, affected subsequent teaching weeks will be recalculated. Delete this rule?", "刪除後，受影響的後續教學週會重新計算。確定刪除這條規則嗎？", "刪除後，受影響的後續教學週會重新計算。確定刪除這條規則嗎？", "削除すると、影響を受ける以降の授業週が再計算されます。このルールを削除しますか？")
    val reorgPreview = L("重组预览", "Reorganization Preview", "重組預覽", "重組預覽", "再編成のプレビュー")
    val firstHalfWeeksLabel = L("上半段周次", "First Half Weeks", "上半段周次", "上半段周次", "前半の週")
    val secondHalfWeeksLabel = L("下半段周次", "Second Half Weeks", "下半段周次", "下半段周次", "後半の週次")
    val firstHalfWeekdaysLabel = L("上半段星期", "First Half Weekdays", "上半段星期", "上半段星期", "前半の曜日")
    val secondHalfWeekdaysLabel = L("下半段星期", "Second Half Weekdays", "下半段星期", "下半段星期", "後半の曜日")
    val continuousRange = L("连续范围", "Continuous range", "連續範圍", "連續範圍", "連続範囲")
    val firstHalfOriginalWeekN = L("上半段 · 原第%d周", "First half · Original week %d", "上半段 · 原第%d周", "上半段 · 原第%d周", "前半 · 元の第%d週")
    val secondHalfOriginalWeekN = L("下半段 · 原第%d周", "Second half · Original week %d", "下半段 · 原第%d周", "下半段 · 原第%d周", "後半 · 元の第%d週")
    val coursesPaused = L("课程暂停", "Classes Paused", "課程暫停", "課程暫停", "授業を一時停止")
    val pickOriginalWeek = L("选择原始周", "Select Original Week", "選擇原始周", "選擇原始周", "元の週を選択")
    val weeksShiftedN = L("后续顺延 +%d周", "Following weeks +%d", "後續順延 +%d周", "後續順延 +%d周", "以降 +%d週 順延")
    val laterUnchanged = L("后续不变", "Following weeks unchanged", "後續不變", "後續不變", "以降は変更なし")
    val mergedInto = L("合并为%s", "Merged into %s", "合併為%s", "合併為%s", "%sに統合")

    // ---- 节假日课程排除 ----
    val exclusionTitle = L("节假日课程排除", "Holiday Course Exclusion", "節假日課程排除", "節假日課程排除", "祝日の授業を除外")
    val exclusionDesc = L(
        "• 假期前一天或最后一天的几节课不用上课\n" +
            "• 可以将节假日前后的某几节课进行排除\n" +
            "「假期前一天即使是调休上班日也会照常应用该规则」",
        "• Some classes on the day before or the last day of a holiday can be skipped\n" +
            "• Exclude specific sections around holidays\n" +
            "“The rule also applies on the day before a holiday, even if it is an adjusted workday”",
    )
    val beforeExclusionTitle = L("假期前日课程排除", "Exclude Courses on Day Before Holiday", "假期前日課程排除", "假期前日課程排除", "休日前日の授業を除外")
    val endExclusionTitle = L("假期末天课程排除", "Exclude Courses on Last Day of Holiday", "假期末天課程排除", "假期末天課程排除", "休暇最終日の授業を除外する")
    val pickSections = L("选择上课节次", "Select Periods", "選擇上課節次", "選擇上課節次", "授業の時限を選択")
}
