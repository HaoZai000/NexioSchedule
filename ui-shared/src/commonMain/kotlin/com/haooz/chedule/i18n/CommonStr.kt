package com.haooz.chedule.i18n

/**
 * 跨页面共用的高频文案。各页面的 Str 对象遇到语义一致的条目必须引用这里，
 * 不得重复定义；仅当语义有差别（如「取消」在某处特指某操作）才在本页面 Str 中新建。
 *
 * 本文件由公共维护，页面迁移时不修改它。
 */
object CommonStr {
    val ok = L("确定", "OK", "確定", "確定", "OK")
    val cancel = L("取消", "Cancel", "取消", "取消", "キャンセル")
    val confirm = L("确认", "Confirm", "確認", "確認", "確認")
    val save = L("保存", "Save", "儲存", "保存", "保存")
    val delete = L("删除", "Delete", "刪除", "刪除", "削除")
    val edit = L("编辑", "Edit", "編輯", "編輯", "編集")
    val add = L("添加", "Add", "新增", "添加", "追加")
    val done = L("完成", "Done", "完成", "完成", "完了")
    val back = L("返回", "Back", "返回", "返回", "戻る")
    val close = L("关闭", "Close", "關閉", "關閉", "閉じる")
    val searchHint = L("试试更短的关键词", "Try a shorter search term", "試試更短的關鍵字", "試試更短的關鍵字", "短いキーワードで検索してみてください")
    val retry = L("重试", "Retry", "重試", "重試", "再試行")
    val copy = L("复制", "Copy", "複製", "複製", "コピー")
    val copied = L("已复制", "Copied", "已複製", "已複製", "コピーしました")
    val update = L("更新", "Update", "更新", "更新", "更新")
    val other = L("其他", "Other", "其他", "其他", "その他")
    val more = L("更多", "More", "更多", "更多", "もっと見る")
    val settings = L("设置", "Settings", "設定", "設定", "設定")
    val no = L("否", "No", "否", "否", "いいえ")
    val on = L("开启", "On", "開啟", "開啟", "オン")
    val off = L("关闭", "Off", "關閉", "關閉", "オフ")
    val enable = L("启用", "Enable", "啟用", "啟用", "有効にする")
    val disable = L("停用", "Disable", "停用", "停用", "無効にする")
    val default = L("默认", "Default", "預設", "預設", "デフォルト")
    val notRequired = L("非必填", "Not required", "非必填", "非必填", "任意")
    val unknown = L("未知", "Unknown", "未知", "未知", "不明")
    val notSet = L("未设置", "Not set", "未設定", "未設定", "未設定")
    val loading = L("加载中…", "Loading…", "載入中…", "載入中…", "読み込み中…")
    val success = L("成功", "Success", "成功", "成功", "成功")
    val failed = L("失败", "Failed", "失敗", "失敗", "失敗")
    val deleteSuccess = L("删除成功", "Deleted", "刪除成功", "刪除成功", "削除しました")
    val today = L("今日", "Today", "今日", "今日", "今日")
    val week = L("周", "Week", "週", "週", "週")
    val weekdayMon = L("周一", "Mon", "週一", "週一", "月曜")
    val weekdayTue = L("周二", "Tue", "週二", "週二", "火曜")
    val weekdayWed = L("周三", "Wed", "週三", "週三", "水曜")
    val weekdayThu = L("周四", "Thu", "週四", "週四", "木曜")
    val weekdayFri = L("周五", "Fri", "週五", "週五", "金曜")
    val weekdaySat = L("周六", "Sat", "週六", "週六", "土曜")
    val weekdaySun = L("周日", "Sun", "週日", "週日", "日曜")
    val dateN = L("%d日", "%d", "%d日", "%d日", "%d日")
    val weekN = L("第%d周", "Week %d", "第%d週", "第%d週", "第%d週")
    val language = L("语言", "Language", "語言", "語言", "言語")
    val appLanguage = L("应用语言", "App Language", "應用語言", "應用語言", "アプリの言語")
    // 语言名称用各自语言的原生写法，不随界面语言变化；「跟随系统」是界面文案，照常本地化。
    // 五条语言名在每种界面语言下都写同一个原生名称：切换语言时列表只换选中项，不换写法。
    val followSystem = L("跟随系统", "Follow system", "跟隨系統", "跟隨系統", "システムに従う")
    val simplifiedChinese = L("简体中文", "简体中文")
    val traditionalChineseTw = L("繁體中文（台灣）", "繁體中文（台灣）")
    val traditionalChineseHk = L("繁體中文（香港）", "繁體中文（香港）")
    val japanese = L("日本語", "日本語")
    val english = L("English", "English")
}
