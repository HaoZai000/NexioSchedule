package com.haooz.chedule.i18n

/** 切换课表 / 课程管理 / 排班模式相关页面文案 */
object SwitchStr {
    // 中文侧与 core CourseRepository.DEFAULT_FOLDER_NAME 逐字一致。
    val defaultFolderName = L("默认文件夹", "Default folder", "預設資料夾", "預設資料夾", "デフォルトのフォルダー")

    // —— 切换课表（列表与标题） ——
    val editSchedule = L("编辑课表", "Edit Schedule", "編輯課表", "編輯課表", "時間割を編集")
    val allSchedules = L("全部课表", "All Schedules", "全部課表", "全部課表", "すべての時間割")
    val switchSchedule = L("切换课表", "Switch Schedule", "切換課表", "切換課表", "時間割を切り替え")
    val closeEdit = L("关闭编辑", "Done Editing", "關閉編輯", "關閉編輯", "編集を終了")
    val addSchedule = L("添加课表", "Add Schedule", "新增課表", "添加課表", "時間割を追加")
    val newSchedule = L("新建课表", "New Schedule", "新建課表", "新建課表", "新しい時間割")
    val scheduleNameLabel = L("课表名称", "Schedule Name", "課表名稱", "課表名稱", "時間割の名前")
    val nameRequired = L("请输入课表名称", "Please enter a schedule name", "請輸入課表名稱", "請輸入課表名稱", "時間割名を入力してください")
    val duplicateSchedule = L("已存在同名课表", "A schedule with this name already exists", "已存在同名課表", "已存在同名課表", "同じ名前の時間割がすでに存在します")
    val currentSchedule = L("当前课表", "Current schedule", "當前課表", "當前課表", "現在の時間割")

    // —— 文件夹 ——
    val newFolder = L("新建文件夹", "New Folder", "新建資料夾", "新建資料夾", "新しいフォルダー")
    val folderNameLabel = L("文件夹名称", "Folder Name", "資料夾名稱", "資料夾名稱", "フォルダー名")
    val renameFolder = L("重命名文件夹", "Rename Folder", "重新命名資料夾", "重命名資料夾", "フォルダーの名前を変更")
    val duplicateFolder = L("已存在同名文件夹", "A folder with this name already exists", "已存在同名資料夾", "已存在同名資料夾", "同じ名前のフォルダーがすでに存在します")
    val folder = L("文件夹", "Folder", "資料夾", "資料夾", "フォルダー")
    val folderEmpty = L("文件夹内暂无课表", "No schedules in this folder", "資料夾內暫無課表", "資料夾內暫無課表", "このフォルダーには時間割がありません")
    val scheduleCountN = L("%d 个课表", "%d schedules", "%d 個課表", "%d 個課表", "%d 件の時間割")

    // —— 编辑底栏 ——
    val share = L("分享", "Share", "分享", "分享", "共有")
    val move = L("移动", "Move", "移動", "移動", "移動")
    val cannotShareEmpty = L("「%s」课表为空，无法分享", "\"%s\" is empty and cannot be shared", "「%s」課表為空，無法分享", "「%s」課表為空，無法分享", "「%s」の時間割は空のため共有できません")

    // —— 分享确认 ——
    val shareScheduleTitle = L("分享课表", "Share Schedule", "分享課表", "分享課表", "時間割を共有")
    val shareConfirmSummary =
        L("将课表「%s」上传生成分享口令？\n口令有效期有限，过期后可重新生成", "Upload schedule \"%s\" to generate a share code?\nThe code expires after a while; you can generate a new one anytime", "將課表「%s」上傳生成分享口令？\n口令有效期有限，過期後可重新生成", "將課表「%s」上傳生成分享口令？\n口令有效期有限，過期後可重新生成", "時間割「%s」をアップロードして共有コードを生成しますか？\nコードには有効期限があります。期限切れ後は再生成できます")
    val confirmShare = L("确认分享", "Share", "確認分享", "確認分享", "共有を確認")

    // —— 删除 / 解散确认 ——
    val deleteSchedulesAndFolders = L("删除课表与文件夹", "Delete Schedules and Folders", "刪除課表與資料夾", "刪除課表與資料夾", "時間割とフォルダーを削除")
    val disbandFolder = L("解散文件夹", "Disband Folder", "解散資料夾", "解散資料夾", "フォルダーを解散")
    val deleteSchedule = L("删除课表", "Delete Schedule", "刪除課表", "刪除課表", "時間割を削除")
    val deleteMixedConfirm = L("选中的 %d 个课表将被删除；选中的 %d 个文件夹将解散，其中课表移回「全部课表」。", "The %d selected schedules will be deleted; the %d selected folders will be disbanded and their schedules moved back to All Schedules.", "選中的 %d 個課表將被刪除；選中的 %d 個資料夾將解散，其中課表移回「全部課表」。", "選中的 %d 個課表將被刪除；選中的 %d 個資料夾將解散，其中課表移回「全部課表」。", "選択した %d 件の時間割を削除します。選択した %d 件のフォルダーは解散し、中の時間割は「すべての時間割」に戻ります。")
    val disbandOnlyConfirm = L("选中的文件夹将被解散，其中课表移回「全部课表」，课表不会被删除。", "The selected folders will be disbanded and their schedules moved back to All Schedules; the schedules will not be deleted.", "選中的資料夾將被解散，其中課表移回「全部課表」，課表不會被刪除。", "選中的資料夾將被解散，其中課表移回「全部課表」，課表不會被刪除。", "選択したフォルダーは解散され、中の時間割は「すべての時間割」に戻ります。時間割自体は削除されません。")
    val deleteSchedulesConfirm = L("确定要删除选中的课表吗？", "Delete the selected schedules?", "確定要刪除選中的課表嗎？", "確定要刪除選中的課表嗎？", "選択した時間割を削除してもよろしいですか？")
    val disband = L("解散", "Disband", "解散", "解散", "解散")

    // —— 移动到 ——
    val moveTo = L("移动到", "Move To", "移動到", "移動到", "移動先")
    val moveSelectedCount = L("已选中 %d 个课表", "%d schedules selected", "已選中 %d 個課表", "已選中 %d 個課表", "%d 件の時間割を選択しました")
    val moveToRoot = L("移出文件夹，回到根目录", "Remove from folder and move to root", "移出資料夾，回到根目錄", "移出資料夾，回到根目錄", "フォルダーから出してルートに移動")

    // —— 课程管理 ——
    val courseManage = L("课程管理", "Course Management", "課程管理", "課程管理", "授業の管理")
    val noCourses = L("暂无课程", "No courses", "暫無課程", "暫無課程", "授業はまだありません")
    val noCoursesHint = L("添加课程或导入课表", "Add a course or import a schedule.", "新增課程或匯入課表", "添加課程或匯入課表", "授業を追加するか、時間割をインポートしてください")
    val editCourse = L("编辑课程", "Edit Course", "編輯課程", "編輯課程", "授業を編集")
    val newCourse = L("新建课程", "New Course", "新建課程", "新建課程", "授業を新規作成")
    val courseNameLabel = L("课程名称", "Course Name", "課程名稱", "課程名稱", "授業名")
    val courseColor = L("课程颜色", "Course Color", "課程顏色", "課程顏色", "授業の色")
    val customColor = L("自定义颜色", "Custom color", "自訂顏色", "自訂顏色", "カスタムカラー")
    val selectColor = L("选择颜色", "Select Color", "選擇顏色", "選擇顏色", "色を選択")
    val duplicateCourse = L("已存在同名课程", "A course with this name already exists", "已存在同名課程", "已存在同名課程", "同名の授業がすでに存在します")
    val deleteCourse = L("删除课程", "Delete Course", "刪除課程", "刪除課程", "授業を削除")
    val deleteCourseRecordsConfirm = L("确定要删除课程「%s」的 %d 条记录吗？\n此操作不可撤销。", "Delete course \"%s\" and its %d records?\nThis action cannot be undone.", "確定要刪除課程「%s」的 %d 條記錄嗎？\n此操作不可撤銷。", "確定要刪除課程「%s」的 %d 條記錄嗎？\n此操作不可撤銷。", "授業「%s」の %d 件の記録を削除してもよろしいですか？\nこの操作は取り消せません。")
    val deleteCourseConfirm = L("确定要删除课程「%s」吗？\n此操作不可撤销。", "Delete course \"%s\"?\nThis action cannot be undone.", "確定要刪除課程「%s」嗎？\n此操作不可撤銷。", "確定要刪除課程「%s」嗎？\n此操作不可撤銷。", "授業「%s」を削除してもよろしいですか？\nこの操作は取り消せません。")
    val sectionCountN = L("%d 节", "%dP", "%d 節", "%d 節", "%d 時限")
    val tapToSetTime = L("点击设置时间", "Tap to set time", "點選設定時間", "點擊設定時間", "タップして時刻を設定")
    val selectCourseHint = L("请选择左侧课程", "Select a course on the left", "請選擇左側課程", "請選擇左側課程", "左の授業を選択してください")

    // —— 排班模式 ——
    val lunchBreak = L("午休", "Lunch break", "午休", "午休", "昼休み")
    val dinnerBreak = L("晚休", "Dinner break", "晚休", "晚休", "夕食休憩")
    val scheduleDetail = L("课表详情", "Schedule Details", "課表詳情", "課表詳情", "時間割の詳細")

    // —— 学期课表预览 / 保存为图片 ——
    val semesterPreview = L("学期课表预览", "Semester schedule preview", "學期課表預覽", "學期課表預覽", "学期時間割のプレビュー")
    val scheduleEmptyHint = L("添加课程后即可预览学期课表", "Add courses to preview the semester schedule.", "新增課程後即可預覽學期課表", "添加課程後即可預覽學期課表", "授業を追加すると学期の時間割をプレビューできます")
    val preview = L("预览", "Preview", "預覽", "預覽", "プレビュー")
    val saveAsImage = L("保存为图片", "Save as Image", "儲存為圖片", "保存為圖片", "画像として保存")
    val saveImageConfirm = L("将课表「%s」保存为图片？", "Save schedule \"%s\" as an image?", "將課表「%s」儲存為圖片？", "將課表「%s」保存為圖片？", "時間割「%s」を画像として保存しますか？")
    val saveImageFailed = L("生成课表图片失败", "Failed to generate the schedule image", "生成課表圖片失敗", "生成課表圖片失敗", "時間割画像の生成に失敗しました")
    val dayHeaderMon = L("一", "M", "一", "一", "月")
    val dayHeaderTue = L("二", "T", "二", "二", "火")
    val dayHeaderWed = L("三", "W", "三", "三", "水")
    val dayHeaderThu = L("四", "T", "四", "四", "木")
    val dayHeaderFri = L("五", "F", "五", "五", "金")
    val dayHeaderSat = L("六", "S", "六", "六", "土")
    val dayHeaderSun = L("日", "S", "日", "日", "日")
}
