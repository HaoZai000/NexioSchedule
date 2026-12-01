package com.haooz.chedule.i18n

/** 关于页 / 应用更新 / 交流反馈 / 赞赏作者 / 小组件引导相关文案 */
object AboutStr {

    // ---- 通用（关于页头部与全局提示） ----

    /** 关于页标题（顶栏 / 桌面端原生标题）。 */
    val aboutApp = L("关于应用", "About", "關於應用", "關於應用", "アプリについて")

    /** 应用名（桌面/iOS 未注入时的默认值）。 */
    val appName = L("Nexio课程表", "Nexio Schedule", "Nexio課程表", "Nexio課程表", "Nexio 時間割")

    /** 版本号取不到时的默认值。 */
    val unknownVersion = L("未知版本", "Unknown version", "未知版本", "未知版本", "不明なバージョン")

    /** 页脚版权行前缀。 */
    val copyright = L("© 2026 Nexio课程表 · ", "© 2026 Nexio Schedule · ", "© 2026 Nexio課程表 · ", "© 2026 Nexio課程表 · ", "© 2026 Nexio時間割 · ")

    /** 工信部备案号（官方标识，中英文一致展示）。 */
    val icpNumber = L("闽ICP备2026037367号-2A", "闽ICP备2026037367号-2A", "閩ICP備2026037367號-2A", "閩ICP備2026037367號-2A", "闽ICP备2026037367号-2A")

    /** 日志分享按钮。 */
    val share = L("分享", "Share", "分享", "分享", "共有")

    val opFailedRetry = L("操作失败，请重试", "Operation failed, please try again", "操作失敗，請重試", "操作失敗，請重試", "操作に失敗しました。もう一度お試しください")

    // ---- 关于页 ----

    val communicationFeedback = L("问题反馈", "Report a Problem", "問題反饋", "問題反饋", "問題を報告")
    val projectRepo = L("项目仓库", "Project Repository", "專案倉庫", "項目倉庫", "プロジェクトのリポジトリ")
    val donate = L("捐赠支持", "Donate", "捐贈支援", "捐贈支持", "寄付で応援")

    /** 「捐赠支持」右侧摘要。 */
    val buyCoffee = L("请作者喝杯咖啡", "Buy the author a coffee", "請作者喝杯咖啡", "請作者喝杯咖啡", "作者にコーヒーをごちそうする")
    val changelog = L("更新日志", "Changelog", "更新日誌", "更新日誌", "更新履歴")
    val specialThanks = L("特别致谢", "Special Thanks", "特別緻謝", "特別緻謝", "特別な感謝")

    /** 页脚开源协议入口。 */
    val license = L("开源协议", "Open Source License", "開源協議", "開源協議", "オープンソースライセンス")
    val privacyPolicy = L("隐私政策", "Privacy Policy", "隱私政策", "隱私政策", "プライバシーポリシー")
    val revokeConsent = L("撤回同意", "Revoke Consent", "撤回同意", "撤回同意", "同意を取り消す")
    val revokeDialogTitle = L("撤回隐私政策同意", "Revoke Privacy Consent", "撤回隱私政策同意", "撤回隱私政策同意", "プライバシー政策への同意を取り消す")
    val revokeDialogSummary = L("撤回后将关闭应用，且需要重新同意隐私政策才能继续使用。确定撤回吗？", "Revoking will close the app, and you will need to accept the Privacy Policy again to keep using it. Revoke?", "撤回後將關閉應用，且需要重新同意隱私政策才能繼續使用。確定撤回嗎？", "撤回後將關閉應用，且需要重新同意隱私政策才能繼續使用。確定撤回嗎？", "取り消すとアプリが終了し、利用を続けるにはプライバシーポリシーに再度同意する必要があります。取り消しますか？")
    val revokeAndExit = L("撤回并退出", "Revoke & Exit", "撤回並退出", "撤回並退出", "取り消して終了")

    // ---- 功能日志录制 ----

    val diagRecording = L("功能日志录制", "Diagnostic Log Recording", "功能日誌錄製", "功能日誌錄製", "機能ログの記録")
    val recordingRemaining = L("录制中… 剩余 %s \n正在记入日志，崩溃/被杀自动结束", "Recording… %s left \nLogging in progress, ends automatically on crash or kill", "錄製中… 剩餘 %s \n正在記入日誌，崩潰/被殺自動結束", "錄製中… 剩餘 %s \n正在記入日誌，崩潰/被殺自動結束", "録画中… 残り %s \nログを記録中、クラッシュ／強制終了時に自動で停止します")
    val diagCrashSaved = L("检测到崩溃，日志已自动保存，可直接分享", "Crash detected. The log has been saved automatically and is ready to share", "檢測到崩潰，日誌已自動儲存，可直接分享", "檢測到崩潰，日誌已自動保存，可直接分享", "クラッシュを検出しました。ログは自動保存されたため、そのまま共有できます")
    val diagKilled = L("上次进程被杀，已自动结束录制，可分享", "The process was killed last time. Recording ended automatically and is ready to share", "上次程序被殺，已自動結束錄製，可分享", "上次進程被殺，已自動結束錄製，可分享", "前回プロセスが強制終了されたため、録画は自動的に終了しました。共有できます")
    val diagTimeout = L("录制已达 30 分钟上限，可分享", "Recording reached the 30-minute limit and is ready to share", "錄製已達 30 分鐘上限，可分享", "錄製已達 30 分鐘上限，可分享", "録画は 30 分の上限に達しました。共有できます")
    val diagEnded = L("录制已结束，可分享给开发者", "Recording finished. You can share it with the developer", "錄製已結束，可分享給開發者", "錄製已結束，可分享給開發者", "録画が終了しました。開発者に共有できます")
    val diagIdleHint = L("点击开始录制后请复现问题，结束后点分享。\n日志仅存本机，需你主动分享才会离开设备", "Tap Start Recording, reproduce the issue, then tap Share when done.\nThe log stays on this device and only leaves it when you share it", "點選開始錄製後請復現問題，結束後點分享。\n日誌僅存本機，需你主動分享才會離開裝置", "點擊開始錄製後請復現問題，結束後點分享。\n日誌僅存本機，需你主動分享才會離開設備", "「録画開始」をタップして問題を再現し、終わったら共有をタップしてください。\nログはこの端末にのみ保存され、あなたが共有しない限り端末の外に出ることはありません")
    val diagStart = L("开始录制", "Start Recording", "開始錄製", "開始錄製", "録画を開始")
    val diagStop = L("结束录制", "Stop Recording", "結束錄製", "結束錄製", "録音を終了")
    val diagAlreadyRecording = L("录制已在进行", "Recording is already in progress", "錄製已在進行", "錄製已在進行", "録画はすでに進行中です")
    val diagStarted = L("已开始录制，最长 30 分钟", "Recording started, up to 30 minutes", "已開始錄製，最長 30 分鐘", "已開始錄製，最長 30 分鐘", "録音を開始しました。最大30分です")
    val diagEndedShort = L("录制已结束，可分享", "Recording finished, ready to share", "錄製已結束，可分享", "錄製已結束，可分享", "録音が終了しました。共有できます")
    val shareOpened = L("已打开分享，请把日志发给开发者", "Share sheet opened. Please send the log to the developer", "已開啟分享，請把日誌發給開發者", "已打開分享，請把日誌發給開發者", "共有シートを開きました。ログを開発者に送信してください")
    val shareFailedRetry = L("分享失败，请重试", "Share failed, please try again", "分享失敗，請重試", "分享失敗，請重試", "共有に失敗しました。もう一度お試しください")

    // ---- 应用更新（设置页 + 更新弹窗共用） ----

    val currentVersion = L("当前版本", "Current Version", "當前版本", "當前版本", "現在のバージョン")
    val latestVersionN = L("最新版本：%s", "Latest version: %s", "最新版本：%s", "最新版本：%s", "最新バージョン：%s")
    val checkForUpdates = L("检查更新", "Check for Updates", "檢查更新", "檢查更新", "更新を確認")

    /** 「检查更新」右侧「有新版本」角标。 */
    val newVersionAvailable = L("有新版本", "New Version Available", "有新版本", "有新版本", "新しいバージョンがあります")

    /** 更新弹窗标题。 */
    val newVersionFound = L("发现新版本", "Update Available", "發現新版本", "發現新版本", "新しいバージョンがあります")
    val checkUpdateFailedNetwork = L("检查更新失败，请检查网络连接", "Failed to check for updates. Check your network connection", "檢查更新失敗，請檢查網路連線", "檢查更新失敗，請檢查網絡連接", "更新の確認に失敗しました。ネットワーク接続を確認してください")

    /** 更新检查异常时的日志文案。 */
    val checkUpdateFailed = L("检查更新失败", "Failed to check for updates", "檢查更新失敗", "檢查更新失敗", "更新の確認に失敗しました")
    val upToDate = L("当前已是最新版本", "Up to date", "當前已是最新版本", "當前已是最新版本", "最新バージョンです")
    /** 更新页版本卡正面：状态行（没有新版本时） */
    val heroNoUpdate = L("暂无更新", "No updates", "暫無更新", "暫無更新", "更新はありません")

    /** 更新页版本卡正面：状态行（正在检查时） */
    val heroChecking = L("检查中…", "Checking…", "檢查中…", "檢查中…", "確認中…")

    /** 更新页版本卡背面：新版本没有写更新说明时的占位 */
    val updateHasNoNotes = L("这个版本没有附更新说明", "This release has no notes", "這個版本沒有附更新說明", "這個版本沒有附更新説明", "このバージョンには更新履歴がありません")

    /** 更新页版本卡背面：跳转完整更新日志。 */
    val viewFullChangelog = L("查看全部更新日志", "View Full Changelog", "檢視全部更新日誌", "查看全部更新日誌", "すべての更新履歴を見る")

    /** 更新页版本卡背面：本次更新的条目数。 */
    val changelogItemCount = L("共 %d 项", "%d items", "共 %d 項", "共 %d 項", "計 %d 件")

    /** 更新页版本卡背面：条目超出卡片可容纳数量。 */
    val changelogMoreItems = L("还有 %d 项…", "and %d more…", "還有 %d 項…", "還有 %d 項…", "あと %d 件…")

    val moreSettings = L("更多设置", "More Settings", "更多設定", "更多設定", "その他の設定")
    val stableChannel = L("稳定版", "Stable", "穩定版", "穩定版", "安定版")
    val updateChannel = L("更新通道", "Update Channel", "更新通道", "更新通道", "更新チャンネル")
    val downloadSource = L("下载源", "Download Source", "下載源", "下載源", "ダウンロード元")
    val betaLockedGitee = L("Beta 通道已锁定 Gitee", "Gitee is locked for the Beta channel", "Beta 通道已鎖定 Gitee", "Beta 通道已鎖定 Gitee", "Beta チャンネルは Gitee に固定されています")
    val downloadSourceSummary = L("选择应用更新的下载仓库", "Choose the repository for app updates", "選擇應用更新的下載倉庫", "選擇應用更新的下載倉庫", "アプリ更新のダウンロード元リポジトリを選択")
    val autoCheckUpdates = L("自动检查更新", "Auto-Check for Updates", "自動檢查更新", "自動檢查更新", "自動で更新を確認")
    val autoCheckUpdatesSummary = L("启动时自动检查是否有新版本", "Check for new versions on launch", "啟動時自動檢查是否有新版本", "啓動時自動檢查是否有新版本", "起動時に新しいバージョンがないか確認する")
    val updateReminder = L("更新提醒", "Update Reminder", "更新提醒", "更新提醒", "更新のお知らせ")
    val updateReminderSummary = L("发现新版本时弹出提醒", "Show a reminder when a new version is found", "發現新版本時彈出提醒", "發現新版本時彈出提醒", "新しいバージョンが見つかったときに通知する")
    val installing = L("安装中", "Installing", "安裝中", "安裝中", "インストール中")
    val downloadComplete = L("下载完成", "Download Complete", "下載完成", "下載完成", "ダウンロード完了")

    /** 弹窗标题「正在获取下载地址」。 */
    val gettingDownloadUrl = L("正在获取下载地址", "Getting Download Link", "正在獲取下載地址", "正在獲取下載地址", "ダウンロード先を取得中")

    /** 弹窗正文「正在获取下载地址...」。 */
    val gettingDownloadUrlDots = L("正在获取下载地址…", "Getting download link…", "正在獲取下載地址…", "正在獲取下載地址…", "ダウンロード先を取得中…")

    /** 弹窗标题「正在获取链接」。 */
    val gettingLink = L("正在获取链接", "Getting Link", "正在獲取連結", "正在獲取鏈接", "リンクを取得中")
    val getLink = L("获取链接", "Get Link", "獲取連結", "獲取鏈接", "リンクを取得")
    val install = L("安装", "Install", "安裝", "安裝", "インストール")
    val startDownload = L("开始下载", "Start Download", "開始下載", "開始下載", "ダウンロード開始")
    val backgroundDownload = L("后台下载", "Download in Background", "後臺下載", "後台下載", "バックグラウンドでダウンロード")
    val later = L("稍后", "Later", "稍後", "稍後", "後で")
    val installingSummary = L("正在安装应用，请稍候…", "Installing the app, please wait…", "正在安裝應用，請稍候…", "正在安裝應用，請稍候…", "アプリをインストール中です。しばらくお待ちください…")
    val versionInfoNotFound = L("未找到版本信息", "Version info not found", "未找到版本資訊", "未找到版本資訊", "バージョン情報が見つかりません")

    // ---- 应用商店更新（与 Release 下载并存） ----

    /** 设置页入口：跳转应用商店更新。 */
    val updateViaStore = L("前往应用商店更新", "Update in App Store", "前往應用商店更新", "前往應用商店更新", "アプリストアで更新する")

    /** 更新弹窗里的次要按钮：改用商店更新。 */
    val openAppStore = L("应用商店更新", "Store Update", "應用商店更新", "應用商店更新", "ストアでの更新")

    /** 商店调起失败提示。 */
    val openAppStoreFailed = L("无法打开应用商店，请检查是否安装应用商店", "Could not open the app store. Check whether an app store is installed", "無法開啟應用商店，請檢查是否安裝應用商店", "無法打開應用商店，請檢查是否安裝應用商店", "アプリストアを開けません。アプリストアがインストールされているか確認してください")
    val getDownloadUrlFailedRetry = L("获取下载地址失败，请稍后重试", "Failed to get the download link. Try again later", "獲取下載地址失敗，請稍後重試", "獲取下載地址失敗，請稍後重試", "ダウンロード URL の取得に失敗しました。しばらくしてからもう一度お試しください")
    val getDownloadUrlFailedSettings = L("获取下载地址失败，请到「设置 - 更新」中重试", "Failed to get the download link. Try again in Settings - Update Settings", "獲取下載地址失敗，請到「設定 - 更新」中重試", "獲取下載地址失敗，請到「設定 - 更新」中重試", "ダウンロード先の取得に失敗しました。「設定 - 更新」で再試行してください")
    val downloadFailedN = L("下载失败：%s", "Download failed: %s", "下載失敗：%s", "下載失敗：%s", "ダウンロード失敗: %s")

    // ---- 问题反馈 ----

    val contactUs = L("联系我们", "Contact Us", "聯絡我們", "聯繫我們", "お問い合わせ")
    val joinGroup = L("加入交流群", "Join the Group Chat", "加入交流群", "加入交流羣", "交流グループに参加")
    val joinGroupSummary = L("加入QQ群与其他用户交流", "Chat with other users in the QQ group", "加入QQ群與其他使用者交流", "加入QQ羣與其他用户交流", "QQグループで他のユーザーと交流")
    val joinChannel = L("加入频道", "Join the Channel", "加入頻道", "加入頻道", "チャンネルに参加")
    val joinChannelSummary = L("加入QQ频道与其他用户交流", "Chat with other users in the QQ channel", "加入QQ頻道與其他使用者交流", "加入QQ頻道與其他用户交流", "QQ チャンネルに参加して他のユーザーと交流しよう")
    val feedbackSuggestions = L("反馈与建议", "Feedback & Suggestions", "反饋與建議", "反饋與建議", "フィードバックとご提案")
    val feedbackOnGitHub = L("前往GitHub反馈", "Feedback on GitHub", "前往GitHub反饋", "前往GitHub反饋", "GitHub でフィードバック")
    val githubIssuesSummary = L("在GitHub Issues提交反馈和建议", "Submit feedback and suggestions on GitHub Issues", "在GitHub Issues提交反饋和建議", "在GitHub Issues提交反饋和建議", "GitHub Issues でフィードバックや提案を送信")
    val feedbackForm = L("应用内反馈", "In-App Feedback", "應用內反饋", "應用內反饋", "アプリ内フィードバック")
    val feedbackFormSummary = L("在应用内提交 Bug 报告或功能建议", "Report a bug or suggest a feature in the app", "在應用內提交 Bug 報告或功能建議", "在應用內提交 Bug 報告或功能建議", "アプリ内でバグ報告や機能提案を送信できます")
    val featureProgress = L("开发进度", "Development Progress", "開發進度", "開發進度", "開発進捗")
    val featureProgressTitle = L("查看开发进度", "View Progress", "檢視開發進度", "查看開發進度", "開発進捗を見る")
    val featureProgressSummary = L("新功能开发与问题修复的进展", "What's being built and fixed", "新功能開發與問題修復的進展", "新功能開發與問題修復的進展", "新機能の開発と問題修正の進捗")

    // ---- 赞赏作者 ----

    val totalSponsorship = L("累计赞助", "Total Donations", "累計贊助", "累計贊助", "累計寄付")
    val anonymous = L("匿名", "Anonymous", "匿名", "匿名", "匿名")
    val donateQr = L("赞赏码", "Donation QR Code", "讚賞碼", "讚賞碼", "寄付用QRコード")
    val donateHeroTitle = L("名字留在这一页", "Your name belongs on this page", "名字留在這一頁", "名字留在這一頁", "名前をこのページに残そう")
    val donateHeroSubtitle = L("课表一直免费，服务器和域名不是。你的每一份支持，都会变成下一次更新。", "The schedule is free; servers and domains aren't. Every bit of support becomes the next update.", "課表一直免費，伺服器和域名不是。你的每一份支援，都會變成下一次更新。", "課表一直免費，伺服器和域名不是。你的每一份支持，都會變成下一次更新。", "時間割はずっと無料ですが、サーバーとドメインは違います。あなたのサポートが次の更新になります。")
    val donateScanAction = L("微信扫码 · 金额随意", "Scan with WeChat · Any amount", "微信掃碼 · 金額隨意", "微信掃碼 · 金額隨意", "WeChat でスキャン · 金額はご自由に")
    val donateScanHint = L("备注里留句话，名字会出现在下面的支持名单里", "Leave a note and your name will show up in the list below", "備註裡留句話，名字會出現在下面的支援名單裡", "備註裏留句話，名字會出現在下面的支持名單裏", "備考に一言残すと、名前が下のサポーターリストに表示されます")
    val recentSupport = L("最近支持", "Recent Support", "最近支援", "最近支持", "最近のサポート")
    val supportUpdated = L("持续更新", "Updated regularly", "持續更新", "持續更新", "継続的に更新")
    val supportOpenSlot = L("虚位以待", "Open spot", "虛位以待", "虛位以待", "空き枠")
    val donationEmpty = L("还没有公开的捐赠记录", "No public donations yet", "還沒有公開的捐贈記錄", "還沒有公開的捐贈記錄", "公開されている寄付記録はまだありません")
    val donationLoadFailed = L("名单暂时没拉下来", "Couldn't load the list", "名單暫時沒拉下來", "名單暫時沒拉下來", "リストをまだ取得できません")

    // ---- 小组件使用引导 ----

    val featureTodayTitle = L("今日课程一目了然", "Today's Courses at a Glance", "今日課程一目瞭然", "今日課程一目瞭然", "今日の授業がひと目でわかる")
    val featureTodayDesc = L("桌面显示当天课程、时间、地点和教师信息", "The home screen widget shows today's courses, times, locations and teachers", "桌面顯示當天課程、時間、地點和教師資訊", "桌面顯示當天課程、時間、地點和教師資訊", "ホーム画面ウィジェットに当日の授業、時刻、場所、担当教員を表示します")
    val featureTomorrowTitle = L("明日课程提前预览", "Preview Tomorrow's Courses", "明日課程提前預覽", "明日課程提前預覽", "明日の授業を事前プレビュー")
    val featureTomorrowDesc = L("开启次日课程提醒后，智能显示明日课程", "Smartly shows tomorrow's courses once the next-day course reminder is enabled", "開啟次日課程提醒後，智慧顯示明日課程", "開啓次日課程提醒後，智能顯示明日課程", "翌日の授業リマインダーをオンにすると、明日の授業をスマートに表示します")
    val featureOngoingTitle = L("进行中课程高亮", "Ongoing Course Highlight", "進行中課程高亮", "進行中課程高亮", "進行中の授業をハイライト")
    val featureOngoingDescIos = L("突出显示正在上课的课程和结束时间", "Highlights the current course and its end time", "突出顯示正在上課的課程和結束時間", "突出顯示正在上課的課程和結束時間", "授業中の科目と終了時刻をハイライト表示します")
    val featureOngoingDescAndroid = L("正在上课的课程高亮显示剩余时间", "Highlights the current course with the time remaining", "正在上課的課程高亮顯示剩餘時間", "正在上課的課程高亮顯示剩餘時間", "授業中の科目を残り時間とともにハイライト表示します")
    val featureStatusTitle = L("智能显示状态", "Smart Status Display", "智慧顯示狀態", "智能顯示狀態", "スマート表示ステータス")
    val featureStatusDesc = L("智能提醒今日课程当前状态", "Smartly indicates the current status of today's courses", "智慧提醒今日課程當前狀態", "智能提醒今日課程當前狀態", "今日の授業の現在の状態をスマートにお知らせ")
    val featureAppearanceTitle = L("跟随桌面外观", "Follow Home Screen Appearance", "跟隨桌面外觀", "跟隨桌面外觀", "ホーム画面の外観に追従")
    val featureAppearanceDesc = L("支持浅色、深色与系统着色外观", "Supports light, dark and system-tinted appearances", "支援淺色、深色與系統著色外觀", "支持淺色、深色與系統着色外觀", "ライト・ダーク・システムに合わせた配色の外観に対応")

    // 小组件预览里的示例数据（静态 mock，随语言切换展示对应文案）
    val previewHeaderToday = L("今天 / 周五", "Today / Fri", "今天 / 週五", "今天 / 週五", "今日 / 金曜")
    val previewHeaderTomorrow = L("明天 / 周六", "Tomorrow / Sat", "明天 / 週六", "明天 / 週六", "明日 / 土曜日")
    val previewCourseMath = L("高等数学", "Advanced Mathematics", "高等數學", "高等數學", "高等数学")
    val previewCourseEnglish = L("大学英语", "College English", "大學英語", "大學英語", "大学英語")
    val previewCourseLinearAlgebra = L("线性代数", "Linear Algebra", "線性代數", "線性代數", "線形代数")
    val previewCoursePhysics = L("大学物理", "College Physics", "大學物理", "大學物理", "大学物理学")
    val previewInfoMath = L("第1-2节｜A301｜张老师", "Periods 1-2 | A301 | Mr. Zhang", "第1-2節｜A301｜張老師", "第1-2節｜A301｜張老師", "第1-2時限｜A301｜張先生")
    val previewInfoEnglish = L("第5-6节｜B205｜李老师", "Periods 5-6 | B205 | Mr. Li", "第5-6節｜B205｜李老師", "第5-6節｜B205｜李老師", "第5-6限｜B205｜李さん")
    val previewEndingSoon = L("25分钟结束", "Ends in 25 min", "25分鐘結束", "25分鐘結束", "あと25分で終了")
    val previewRemainingClasses = L("还剩 2 节课", "2 classes left", "還剩 2 節課", "還剩 2 節課", "あと 2 時限")
    val previewInfoMathTeacher = L("A301｜张老师", "A301 | Mr. Zhang", "A301｜張老師", "A301｜張老師", "A301｜張先生")
    val previewInfoEnglishTeacher = L("B205｜李老师", "B205 | Mr. Li", "B205｜李老師", "B205｜李老師", "B205｜李さん")
    val previewInfoLinearTeacher = L("C102｜王老师", "C102 | Mr. Wang", "C102｜王老師", "C102｜王老師", "C102｜王先生")
    val previewInfoPhysicsTeacher = L("D203｜赵老师", "D203 | Mr. Zhao", "D203｜趙老師", "D203｜趙老師", "D203｜趙先生")
    val paddingStandard = L("标准", "Standard", "標準", "標準", "標準")
    val padding4x6NoText = L("4×6 无字", "4×6 No Text", "4×6 無字", "4×6 無字", "4×6 文字なし")
    val padding4x7NoText = L("4×7 无字", "4×7 No Text", "4×7 無字", "4×7 無字", "4×7 文字なし")
    val widgetLayoutTitle = L("小组件适应布局", "Widget Layout", "小元件適應佈局", "小組件適應佈局", "ウィジェットのレイアウト追従")
}
