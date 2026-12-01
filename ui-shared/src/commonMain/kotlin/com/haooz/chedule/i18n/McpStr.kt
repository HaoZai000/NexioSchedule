package com.haooz.chedule.i18n

/** 「MCP 服务」页：本地服务开关、地址、可选 Token 与接入说明。 */
object McpStr {

    val entry = L("MCP 服务", "MCP Service", "MCP 服務", "MCP 服務", "MCP サービス")
    val entrySummary = L("让 AI 助手直接查询或修改Nexio课程表", "Let AI assistants read or edit NexioSchedule", "讓 AI 助理直接查詢或修改 Nexio 課程表", "讓 AI 助理直接查詢或修改 Nexio 課程表", "AI アシスタントが Nexio の時間割を直接参照・編集できるようにします")
    val title = L("MCP 服务", "MCP Service", "MCP 服務", "MCP 服務", "MCP サービス")

    val enable = L("开启 MCP 服务", "Enable MCP service", "開啟 MCP 服務", "開啓 MCP 服務", "MCP サービスを有効にする")
    val enableOn = L("运行中，可在 AI 助手中添加", "Running — ready to add in your AI assistant", "執行中，可在 AI 助手中新增", "運行中，可在 AI 助手中添加", "動作中。AI アシスタントから追加できます")
    val enableOff = L("关闭时不会启动服务，也没有常驻通知", "When off, no service runs and no notification is shown", "關閉時不會啟動服務，也沒有常駐通知", "關閉時不會啓動服務，也沒有常駐通知", "オフの場合、サービスは起動せず、常駐通知も表示されません")
    val unsupported = L("当前平台暂不支持本地 MCP 服务，仅 Android 可用", "Local MCP service is currently Android-only", "目前平台暫不支援本機 MCP 服務，僅 Android 可用", "現時平台暫不支援本機 MCP 服務，僅 Android 可用", "現在のプラットフォームではローカル MCP サービスはまだサポートされていません。Android のみ利用可能です。")

    val serverAddress = L("服务器地址", "Server URL", "伺服器地址", "伺服器地址", "サーバーアドレス")
    val copy = L("复制", "Copy", "複製", "複製", "コピー")
    val copied = L("已复制", "Copied", "已複製", "已複製", "コピーしました")

    val authSection = L("鉴权（可选）", "Authentication (optional)", "鑑權（可選）", "鑑權（可選）", "認証（任意）")
    val tokenLabel = L("Token", "Token", "Token", "Token", "トークン")
    val tokenHint = L("留空则不校验", "Leave empty to skip", "留空則不校驗", "留空則不校驗", "空欄の場合は検証しません")

    val howToSection = L("在超级小爱中接入", "Add to Super Xiao AI", "在超級小愛中接入", "在超級小愛中接入", "スーパー小愛に連携")
    val steps = listOf(
        L("打开设置 → 小米澎湃 AI → 超级小爱 → MCP 服务 → 开启MCP 服务", "Open Settings → HyperOS AI → Xiao AI → MCP services → Open MCP services", "開啟設定 → 小米澎湃 AI → 超級小愛 → MCP 服務 → 開啟MCP 服務", "打開設定 → 小米澎湃 AI → 超級小愛 → MCP 服務 → 開啓MCP 服務", "設定 → Xiaomi HyperOS AI → スーパー小愛 → MCP サービス → MCP サービスをオンにする"),
        L("点右上角「+」，名称随意填写", "Tap + in the top-right corner and name it anything", "點右上角「+」，名稱隨意填寫", "點右上角「+」，名稱隨意填寫", "右上の「+」をタップし、名前は自由に入力してください"),
        L("服务器地址填写上方地址；如果设置了 Token 就填同一个值", "Paste the URL above; enter the same token if you set one", "伺服器地址填寫上方地址；如果設定了 Token 就填同一個值", "伺服器地址填寫上方地址；如果設定了 Token 就填同一個值", "サーバーアドレスには上の URL を入力。Token を設定した場合は同じ値を入力してください"),
        L("保存后对「专家」小爱提问需求即可", "After saving, simply ask Xiao Ai in Expert Mode for your request", "儲存後對「專家」小愛提問需求即可", "保存後對「專家」小愛提問需求即可", "保存後、「エキスパート」モードの小愛にやりたいことを聞くだけです"),
    )

    val toolsSection = L("提供的能力", "Available tools", "提供的能力", "提供的能力", "提供する機能")
    val toolsNote = L("查询直接返回；新增、修改、删除、调课、停课、放假等写操作会先给出摘要，确认后才生效，且可撤销", "Reads return instantly. Writes (add, edit, delete, move, cancel, holidays) show a summary first and can be undone.", "查詢直接回傳；新增、修改、刪除、調課、停課、放假等寫入操作會先給出摘要，確認後才生效，且可復原", "查詢直接回傳；新增、修改、刪除、調課、停課、放假等寫入操作會先給出摘要，確認後才生效，且可復原", "読み取りは即時返却します。追加・編集・削除・授業変更・休講・休日などの書き込み操作は、まず概要を表示し、確認後に反映され、取り消しも可能です。")
}
