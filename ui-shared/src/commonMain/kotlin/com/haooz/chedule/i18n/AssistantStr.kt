package com.haooz.chedule.i18n

/** 今日助手卡文案：课程状态、倒计时与天气定位提示。 */
object AssistantStr {

    // ── 卡片主行、时间口径、教室与天气定位 ──
    val inClass = L("正在上课", "In class", "正在上課", "正在上課", "授業中")
    val inClassPage = L("正在上课 · %d/%d", "In class · %d/%d", "正在上課 · %d/%d", "正在上課 · %d/%d", "授業中 · %d/%d")
    val nextClass = L("下节课", "Next class", "下節課", "下節課", "次の授業")
    val noCourseTodayRest = L("今日无课，批准躺平", "No classes today — enjoy the blank space", "今日無課，批准躺平", "今日無課，批准躺平", "今日は授業なし、ゴロゴロ許可")
    val noCourseNow = L("当前无课", "No class right now", "當前無課", "當前無課", "現在授業はありません")
    val alreadyStarted = L("已开始", "Started", "已開始", "已開始", "開始しました")
    val alreadyEnded = L("已结束", "Ended", "已結束", "已結束", "終了しました")
    val secondsToStart = L("%d 秒后", "in %d s", "%d 秒後", "%d 秒後", "%d 秒後")
    val secondsLeft = L("还剩 %d 秒", "%d s left", "還剩 %d 秒", "還剩 %d 秒", "あと %d 秒")
    val durationHourMinute = L("%d小时%d分钟", "%d hr %d min", "%d小時%d分鐘", "%d小時%d分鐘", "%d時間%d分")
    val durationHour = L("%d小时", "%d hr", "%d小時", "%d小時", "%d時間")
    val durationMinute = L("%d 分钟", "%d min", "%d 分鐘", "%d 分鐘", "%d分")
    val durationToStart = L("%s后", "in %s", "%s後", "%s後", "%s後")
    val durationLeft = L("还剩 %s", "%s left", "還剩 %s", "還剩 %s", "残り %s")
    val locationFailedTapRetry = L("定位走丢了 · 点击重试", "Location lost · Tap to retry", "定位走丟了 · 點選重試", "定位走丟了 · 點擊重試", "位置情報が取得できません · タップして再試行")
    val locationPermissionNeeded = L("需要定位权限 · 点击授权", "Location permission needed · Tap to allow", "需要定位權限 · 點選授權", "需要定位權限 · 點擊授權", "位置情報の権限が必要です · タップして許可")
    val weatherServiceTapRetry = L("天气离线中 · 点击重试", "Weather offline · Tap to retry", "天氣離線中 · 點選重試", "天氣離線中 · 點擊重試", "天気オフライン中 · タップして再試行")
}
