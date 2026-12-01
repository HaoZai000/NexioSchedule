package com.haooz.chedule.i18n

/** 「AI 功能」页：免费额度、自带服务商设置与功能入口。 */
object AiStr {

    val freeQuota = L("免费额度", "Free Quota", "免費額度", "免費額度", "無料枠")
    val quotaShrink = L("通知精简", "Notification labels", "通知精簡", "通知精簡", "通知の簡略化")
    val quotaAgent = L("AI 教务导入", "AI academic import", "AI 教務匯入", "AI 教務導入", "AI 教務インポート")
    val quotaUsed = L("今天已用 %d / %d 次", "%d of %d used today", "今天已用 %d / %d 次", "今天已用 %d / %d 次", "本日は %d / %d 回使用済み")
    val quotaRemaining = L("剩余 %d 次", "%d left", "剩餘 %d 次", "剩餘 %d 次", "残り %d 回")
    val quotaNote = L("每天 0 点重置；使用其它服务商不用免费额度", "Resets at midnight. Using your own provider does not consume free quota.", "每天 0 點重置；使用其他服務商不用免費額度", "每天 0 點重置；使用其他服務商不用免費額度", "毎日 0 時にリセットされます。他のプロバイダーを使用する場合は無料枠を消費しません。")
    val quotaLoading = L("正在读取额度…", "Loading quota…", "正在讀取額度…", "正在讀取額度…", "クォータを読み込み中…")
    val quotaUnavailable = L("暂时拿不到额度信息", "Quota is unavailable right now", "暫時拿不到額度資訊", "暫時拿不到額度資訊", "現在、割当情報を取得できません")
    val retry = L("重试", "Retry", "重試", "重試", "再試行")
    val serverDisabled = L("Nexio 免费 AI 暂未启用", "Nexio free AI is not enabled", "Nexio 免費 AI 暫未啟用", "Nexio 免費 AI 暫未啓用", "Nexio 無料 AI はまだ有効化されていません")

    val byokSection = L("模型服务商", "Model Provider", "模型服務商", "模型服務商", "モデルプロバイダー")
    val providerLabel = L("服务商", "Provider", "服務商", "服務商", "プロバイダー")
    val providerFree = L("每日免费 AI", "Free daily AI", "每日免費 AI", "每日免費 AI", "毎日無料の AI")
    val providerCustom = L("自定义", "Custom", "自定義", "自定義", "カスタム")
    /** 免费额度且拿得到服务端模型名时用这条：显示名由服务端预设里填，可自定义 */
    val providerFreeModel = L("当前使用 Nexio 免费额度，模型：%s", "Nexio's free quota is in use · Model: %s", "目前使用 Nexio 免費額度，模型：%s", "現時使用 Nexio 免費額度，模型：%s", "Nexio の無料枠を使用中 · モデル：%s")
    val byokBaseUrl = L("接口地址", "Base URL", "介面地址", "接口地址", "接続先アドレス")
    val byokBaseUrlHint = L("https://…/v1", "https://…/v1", "https://…/v1", "https://…/v1", "https://…/v1")
    val byokModel = L("模型名", "Model", "模型名", "模型名", "モデル名")
    val byokModelHint = L("模型 ID", "Model ID", "模型 ID", "模型 ID", "モデル ID")
    val modelCustom = L("自定义模型", "Custom model", "自定義模型", "自定義模型", "カスタムモデル")
    val byokApiKey = L("API key", "API key", "API key", "API key", "API キー")
    val byokApiKeyHint = L("sk-...", "sk-...", "sk-...", "sk-...", "sk-...")
    val byokPrivacy = L("API key 只保存在本机，不会上传到服务器", "Your API key stays on this device and is never uploaded.", "API 金鑰只儲存在本機，不會上傳到伺服器", "API 金鑰只儲存在本機，不會上傳到伺服器", "API キーはこのデバイスにのみ保存され、サーバーにアップロードされません。")
    val testConnection = L("测试", "Test", "測試", "測試", "テスト")
    val testIdle = L("尚未测试", "Not tested yet", "尚未測試", "尚未測試", "未テスト")
    val testingConnection = L("测试中…", "Testing…", "測試中…", "測試中…", "テスト中…")
    val testConnectionOk = L("连接正常，耗时 %d ms", "Connected in %d ms", "連線正常，耗時 %d ms", "連接正常，耗時 %d ms", "接続正常、所要時間 %d ms")
    val testServerOk = L("Nexio 免费 AI 可用", "Nexio free AI is available", "Nexio 免費 AI 可用", "Nexio 免費 AI 可用", "Nexio の無料AIを利用できます")
    val testConnectionFailed = L("连接失败：%s", "Connection failed: %s", "連線失敗：%s", "連接失敗：%s", "接続に失敗しました：%s")

    val features = L("功能入口", "Features", "功能入口", "功能入口", "機能へのアクセス")
    val entryShrink = L("通知精简缩略语", "Shorten notification labels", "通知精簡縮略語", "通知精簡縮略語", "通知の略称を短縮")
    val entryShrinkSummary = L("AI 自动压缩课程名与上课地点", "Let AI shorten course names and locations", "AI 自動壓縮課程名與上課地點", "AI 自動壓縮課程名與上課地點", "授業名と教室をAIで自動的に短縮")
    val entryEduImport = L("AI 教务导入", "AI academic import", "AI 教務匯入", "AI 教務導入", "AI 教務インポート")
    val entryEduImportSummary = L("自动读取教务系统并生成导入脚本", "Read the academic system and generate an import script", "自動讀取教務系統並產生匯入腳本", "自動讀取教務系統並產生導入腳本", "教務システムを自動で読み取り、インポートスクリプトを生成します")
    val entryTextImport = L("AI 文本导入", "AI text import", "AI 文本匯入", "AI 文本導入", "AI テキスト読み込み")
    val entryTextImportSummary = L("用提示词把课表文本整理成导入格式", "Turn schedule text into the import format with a prompt", "用提示詞把課程表文字整理成匯入格式", "用提示詞把課程表文字整理成匯入格式", "プロンプトを使って時間割のテキストをインポート形式に整形")
}
