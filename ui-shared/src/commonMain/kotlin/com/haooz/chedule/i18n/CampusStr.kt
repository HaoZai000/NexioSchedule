package com.haooz.chedule.i18n

internal object CampusStr {
    val title = L("校园", "Campus", "校園", "校園", "キャンパス")
    val pull = L("下拉进入校园", "Pull down to open Campus", "下拉進入校園", "下拉進入校園", "下に引いてキャンパスを開く")
    val release = L("松开进入校园", "Release to open Campus", "放開進入校園", "放手進入校園", "指を離してキャンパスを開く")
    val open = L("进入校园", "Open Campus", "進入校園", "進入校園", "キャンパスを開く")
    val close = L("上滑收起校园", "Swipe up to close Campus", "上滑收起校園", "向上掃收起校園", "上にスワイプして閉じる")

    val school = L("学校登录", "School sign-in", "學校登入", "學校登入", "学校アカウントでログイン")
    val exams = L("考试安排", "Exam schedule", "考試安排", "考試安排", "試験日程")
    val grades = L("成绩查询", "Grades", "成績查詢", "成績查詢", "成績照会")
    val update = L("课表更新", "Timetable updates", "課表更新", "課表更新", "時間割の更新")
    val credits = L("选修学分查询", "Elective credits", "選修學分查詢", "選修學分查詢", "選択科目の単位")
    val unavailable = L("暂未开放", "Coming soon", "尚未開放", "尚未開放", "準備中")
    val preview = L("功能预览", "Preview", "功能預覽", "功能預覽", "プレビュー")
    val examsHint = L("添加的考试也会显示在「今日」和「课程表」中。", "Exams you add also appear in Today and Timetable.", "新增的考試也會顯示在「今日」和「課程表」中。", "新增的考試也會顯示在「今日」和「課程表」中。", "追加した試験は「今日」と「時間割」にも表示されます。")
    val gradesHint = L("接入学校教务系统后，可按学期查看各科成绩。", "Once your school is connected, you’ll be able to view grades by term.", "連接學校教務系統後，可依學期查看各科成績。", "連接學校教務系統後，可按學期查看各科成績。", "大学のシステムと連携後、学期ごとに各科目の成績を確認できます。")
    val updateHint = L("接入学校教务系统后，可在这里查看课表变动并更新课表。", "Once your school is connected, you’ll be able to review changes and update your timetable.", "連接學校教務系統後，可在這裡查看課表異動並更新課表。", "連接學校教務系統後，可在這裡查看課表變動並更新課表。", "大学のシステムと連携後、変更内容を確認して時間割を更新できます。")
    val creditsHint = L("接入学校教务系统后，可在这里查看已修和还需修读的选修学分。", "Once your school is connected, you’ll be able to see earned and remaining elective credits.", "連接學校教務系統後，可在這裡查看已修及尚需修讀的選修學分。", "連接學校教務系統後，可在這裡查看已修及尚需修讀的選修學分。", "大学のシステムと連携後、選択科目の修得済み単位と残りの単位を確認できます。")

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
}
