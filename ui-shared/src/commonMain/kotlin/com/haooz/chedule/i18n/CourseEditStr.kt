package com.haooz.chedule.i18n

/** 课程添加/编辑/详情页与特殊课程安排文案 */
object CourseEditStr {

    // ---- 弹窗标题 ----
    val addCourse = L("添加课程", "Add Course", "新增課程", "添加課程", "授業を追加")
    val editCourse = L("编辑课程", "Edit Course", "編輯課程", "編輯課程", "授業を編集")
    val deleteCourse = L("删除课程", "Delete Course", "刪除課程", "刪除課程", "授業を削除")
    val deleteCourseConfirm = L("确定要删除课程「%s」吗？\n此操作不可撤销。", "Delete course \"%s\"?\nThis action cannot be undone.", "確定要刪除課程「%s」嗎？\n此操作不可撤銷。", "確定要刪除課程「%s」嗎？\n此操作不可撤銷。", "授業「%s」を削除してもよろしいですか？\nこの操作は取り消せません。")
    val selectSectionTitle = L("选择上课节次", "Select Periods", "選擇上課節次", "選擇上課節次", "授業の時限を選択")
    val selectTimeTitle = L("选择上课时间", "Select Time", "選擇上課時間", "選擇上課時間", "授業の時間を選択")
    val selectColorTitle = L("选择颜色", "Select Color", "選擇顏色", "選擇顏色", "色を選択")

    // ---- 校验提示 ----
    val enterCourseName = L("请输入课程名称", "Please enter the course name", "請輸入課程名稱", "請輸入課程名稱", "授業名を入力してください")
    val selectCourseDay = L("请选择上课星期", "Please select a weekday", "請選擇上課星期", "請選擇上課星期", "授業の曜日を選択してください")
    val selectCourseWeeks = L("请选择上课周次", "Please select the course weeks", "請選擇上課周次", "請選擇上課周次", "授業の週を選択してください")
    val selectWeeksFirst = L("请先选择上课周次", "Please select the course weeks first", "請先選擇上課周次", "請先選擇上課周次", "まず授業の週次を選択してください")
    val timeSameError = L("开始与结束时间不能相同", "Start and end time cannot be the same", "開始與結束時間不能相同", "開始與結束時間不能相同", "開始時刻と終了時刻は同じにできません")

    // ---- 表单字段 ----
    val courseName = L("课程名称", "Course Name", "課程名稱", "課程名稱", "授業名")
    val required = L("必填", "Required", "必填", "必填", "必須")
    val location = L("地点", "Location", "地點", "地點", "場所")
    val teacher = L("教师", "Teacher", "教師", "教師", "担当教員")
    val classDay = L("上课星期", "Weekday", "上課星期", "上課星期", "授業の曜日")
    val customTime = L("自定义时间", "Custom time", "自定義時間", "自定義時間", "カスタム時刻")
    val classTime = L("上课时间", "Class time", "上課時間", "上課時間", "授業時間")
    val classPeriods = L("上课节次", "Periods", "上課節次", "上課節次", "授業時限")
    val periodsRange = L("第%d - %d节", "Periods %d-%d", "第%d - %d節", "第%d - %d節", "第%d〜%d時限")
    val classWeeks = L("上课周次", "Weeks", "上課周次", "上課周次", "授業週")
    val all = L("全部", "All", "全部", "全部", "すべて")
    val oddWeeks = L("单周", "Odd", "單週", "單週", "奇週")
    val evenWeeks = L("双周", "Even", "雙週", "雙週", "偶数週")
    val courseColor = L("课程颜色", "Course Color", "課程顏色", "課程顏色", "授業の色")
    val customColorLabel = L("自定义颜色", "Custom color", "自定義顏色", "自定義顏色", "カスタムカラー")
    val notSetTime = L("未设置时间", "Unscheduled", "未設定時間", "未設定時間", "時刻未設定")
    val coursesShareConfig = L("包含 %d 个相同配置的课程", "%d courses share this configuration", "包含 %d 個相同配置的課程", "包含 %d 個相同配置的課程", "同じ設定の授業が %d 件含まれています")

    // ---- 节次/时间选择弹窗 ----
    val start = L("开始", "Start", "開始", "開始", "開始")
    val end = L("结束", "End", "結束", "結束", "終了")

    /** 星期一–星期日的单字格子标签（一…日 / Mon…Sun） */
    val dayLabels: List<L10n> = listOf(
        L("一", "Mon", "一", "一", "月"),
        L("二", "Tue", "二", "二", "火"),
        L("三", "Wed", "三", "三", "水"),
        L("四", "Thu", "四", "四", "木"),
        L("五", "Fri", "五", "五", "金"),
        L("六", "Sat", "六", "六", "土"),
        L("日", "Sun", "日", "日", "日"),
    )

    // ---- 特殊课程安排 ----
    val name = L("名称", "Name", "名稱", "名稱", "名前")
    val addSpecialItem = L("添加安排", "Add Item", "新增安排", "添加安排", "予定を追加")
    val editSpecialItem = L("编辑安排", "Edit Item", "編輯安排", "編輯安排", "予定を編集")
    val deleteSpecialItem = L("删除该安排", "Delete This Item", "刪除該安排", "刪除該安排", "この予定を削除")
    val noSpecialItems = L("还没有安排，点这里添加", "No items yet. Tap to add", "還沒有安排，點這裡新增", "還沒有安排，點這裏添加", "予定はまだありません。ここをタップして追加")
    val unnamed = L("未命名", "Unnamed", "未命名", "未命名", "名未設定")
    val pickDaysHint = L("点选下方星期（不连续可分段保存）", "Tap weekdays below (non-contiguous selections are saved as separate ranges)", "點選下方星期（不連續可分段儲存）", "點擊下方星期（不連續可分段儲存）", "下の曜日をタップしてください（連続しない場合は分割して保存できます）")
    val weekDayN = L("周%s", "%s", "周%s", "周%s", "第%s週")
    val weekDayRange = L("周%s–周%s", "%s–%s", "周%s–周%s", "周%s–周%s", "%s週～%s週")
}
