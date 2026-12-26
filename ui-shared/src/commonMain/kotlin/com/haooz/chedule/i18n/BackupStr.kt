package com.haooz.chedule.i18n

/**
 * 课表导入 / 导出 / 备份 / 恢复 / 迁移页面文案。
 * 术语统一：备份=Backup、恢复=Restore、迁移=Migration。
 */
object BackupStr {

    // ---- 通用 / 状态 ----

    val fileReadFailed = L("文件读取失败", "Failed to read file", "檔案讀取失敗", "檔案讀取失敗", "ファイルの読み取りに失敗しました")
    val externalFile = L("外部文件", "External file", "外部檔案", "外部檔案", "外部ファイル")
    val importing = L("导入中…", "Importing…", "匯入中…", "導入中…", "インポート中…")
    val sharing = L("分享中…", "Sharing…", "分享中…", "分享中…", "共有中…")
    val backingUp = L("备份中…", "Backing up…", "備份中…", "備份中…", "バックアップ中…")
    val scanningBackups = L("正在扫描备份文件…", "Scanning backup files…", "正在掃描備份檔案…", "正在掃描備份檔案…", "バックアップファイルをスキャン中…")

    // ---- 结果 / 错误 ----

    val backupWriteFailed = L("备份文件写入失败", "Failed to write backup file", "備份檔案寫入失敗", "備份檔案寫入失敗", "バックアップファイルの書き込みに失敗しました")
    val restoreSuccess = L("恢复成功", "Restored", "恢復成功", "恢復成功", "復元に成功しました")
    val restoreFailedN = L("恢复失败：%s", "Restore failed: %s", "恢復失敗：%s", "恢復失敗：%s", "復元に失敗しました：%s")
    val deleteFailedNotWritable = L("删除失败：文件不存在或不可写", "Delete failed: file missing or not writable", "刪除失敗：檔案不存在或不可寫", "刪除失敗：檔案不存在或不可寫", "削除に失敗しました：ファイルが存在しない、または書き込みできません")
    val noRestorableFile = L("没有可恢复的文件", "No file to restore", "沒有可恢復的檔案", "沒有可恢復的檔案", "復元できるファイルがありません")
    val formatError = L("格式错误", "Invalid format", "格式錯誤", "格式錯誤", "形式が正しくありません")
    val unrecognizedBackupN = L("无法识别备份文件：%s", "Unrecognized backup file: %s", "無法識別備份檔案：%s", "無法識別備份檔案：%s", "バックアップファイルを認識できません：%s")
    val platformNotSupportedShareCodeImport = L("当前平台不支持口令导入", "Share code import is not supported on this platform", "當前平台不支援口令匯入", "當前平台不支持口令導入", "このプラットフォームでは共有コードのインポートはサポートされていません")
    val platformNotSupportedN = L("当前平台不支持%s", "%s is not supported on this platform", "當前平台不支援%s", "當前平台不支持%s", "このプラットフォームでは %s をサポートしていません")
    val shareCodeNotFound = L("口令不存在或已过期", "Share code not found or expired", "口令不存在或已過期", "口令不存在或已過期", "共有コードが存在しない、または期限が切れています")
    val thirdPartyCodeInvalid = L("口令无效或导入失败", "Invalid code or import failed", "口令無效或匯入失敗", "口令無效或導入失敗", "共有コードが無効、またはインポートに失敗しました")
    val enterShareCode = L("请输入口令", "Enter a share code", "請輸入口令", "請輸入口令", "共有コードを入力してください")
    val enterInputN = L("请输入%s", "Enter %s", "請輸入%s", "請輸入%s", "%s を入力してください")
    val selectScheduleToBackupFirst = L("请先选择要备份的课表", "Select a schedule to back up first", "請先選擇要備份的課表", "請先選擇要備份的課表", "バックアップする時間割を先に選択してください")
    val selectScheduleToShareFirst = L("请先选择要分享的课表", "Select a schedule to share first", "請先選擇要分享的課表", "請先選擇要分享的課表", "まず共有する時間割を選択してください")

    // ---- 备份 / 恢复 ----

    val backupSection = L("备份", "Backup", "備份", "備份", "バックアップ")
    val backupModeLabel = L("备份模式", "Backup Mode", "備份模式", "備份模式", "バックアップモード")
    val backupNow = L("立即备份", "Back Up Now", "立即備份", "立即備份", "今すぐバックアップ")
    val fullBackup = L("全部备份", "Full Backup", "全部備份", "全部備份", "すべてバックアップ")
    val singleSchedule = L("单独课表", "Single Schedule", "單獨課表", "單獨課表", "単一時間割")
    val backupHistorySection = L("备份历史", "Backup History", "備份歷史", "備份歷史", "バックアップ履歴")
    val selectScheduleToBackup = L("请选择要备份的课表", "Select a schedule to back up", "請選擇要備份的課表", "請選擇要備份的課表", "バックアップする時間割を選択してください")
    val fullBackupNoSelection = L("全部备份模式下无需选择", "No selection needed for full backup", "全部備份模式下無需選擇", "全部備份模式下無需選擇", "すべてをバックアップするモードでは選択は不要です")
    val webDavBackup = L("WebDAV 云同步", "WebDAV Cloud Sync", "WebDAV 雲同步", "WebDAV 雲同步", "WebDAV クラウド同期")
    val webDavBackupSummary = L("配置服务器地址与应用密码", "Set the server address and app password", "配置伺服器地址與應用密碼", "配置伺服器地址與應用密碼", "サーバーアドレスとアプリのパスワードを設定")
    val restore = L("恢复", "Restore", "恢復", "恢復", "復元")
    val restoreBackup = L("恢复备份", "Restore Backup", "恢復備份", "恢復備份", "バックアップを復元")
    val restoreFullBackup = L("恢复全部备份", "Restore Full Backup", "恢復全部備份", "恢復全部備份", "すべてのバックアップを復元")
    val overwriteRestore = L("覆盖恢复", "Overwrite & Restore", "覆蓋恢復", "覆蓋恢復", "上書きして復元")
    val confirmRestore = L("确定恢复", "Restore", "確定恢復", "確定恢復", "復元する")
    val restoreSingleSummaryN = L(
        "「%s」\n这是单课表备份，包含 %d 门课程。\n将新建课表「%s」（重名时自动编号），不影响现有课表。",
        "\"%s\"\nThis is a single-schedule backup containing %d courses.\n" +
            "A new schedule \"%s\" will be created (auto-numbered if the name already exists); existing schedules are not affected.",
            zhTw = "「%s」\n這是單課表備份，包含 %d 門課程。\n將新建課表「%s」（重名時自動編號），不影響現有課表。",
            zhHk = "「%s」\n這是單課表備份，包含 %d 門課程。\n將新建課表「%s」（重名時自動編號），不影響現有課表。",
            ja = "「%s」\n%d 件の授業を含む単一時間割のバックアップです。\n新しい時間割「%s」を作成します（同名の場合は自動で番号を付けます）。既存の時間割には影響しません。"
    )
    val deleteBackup = L("删除备份", "Delete Backup", "刪除備份", "刪除備份", "バックアップを削除")
    val deleteBackupSummaryN = L("确定要删除备份「%s」吗？\n此操作不可恢复", "Delete backup \"%s\"?\nThis cannot be undone", "確定要刪除備份「%s」嗎？\n此操作不可恢復", "確定要刪除備份「%s」嗎？\n此操作不可恢復", "バックアップ「%s」を削除してもよろしいですか？\nこの操作は取り消せません")
    val otherOperations = L("其他操作", "Other Actions", "其他操作", "其他操作", "その他の操作")
    val manualFilePickSummary = L("从其他位置选择备份文件进行恢复", "Pick a backup file from another location to restore", "從其他位置選擇備份檔案進行恢復", "從其他位置選擇備份檔案進行恢復", "別の場所からバックアップファイルを選んで復元")

    // ---- 导出 ----

    val exportSchedule = L("导出课表", "Export Schedule", "匯出課表", "導出課表", "時間割をエクスポート")
    val selectSchedule = L("选择课表", "Select Schedule", "選擇課表", "選擇課表", "時間割を選択")
    val noScheduleForExport = L("暂无课表，请先创建或导入后再导出", "No schedules yet. Create or import one before exporting", "暫無課表，請先建立或匯入後再匯出", "暫無課表，請先創建或導入後再導出", "時間割がまだありません。作成またはインポートしてからエクスポートしてください")
    val exportFormat = L("导出格式", "Export Format", "匯出格式", "導出格式", "エクスポート形式")
    val jsonExport = L("JSON 格式导出", "Export as JSON", "JSON 格式匯出", "JSON 格式導出", "JSON 形式でエクスポート")
    val jsonExportSummary = L("导出课表为JSON格式", "Export the schedule as a JSON file", "匯出課表為JSON格式", "導出課表為JSON格式", "時間割を JSON 形式でエクスポートする")
    val icsExport = L("ICS 格式导出", "Export as ICS", "ICS 格式匯出", "ICS 格式導出", "ICS 形式でエクスポート")
    val icsExportSummary = L("导出课表为日程格式", "Export the schedule as a calendar file", "匯出課表為日程格式", "導出課表為日程格式", "時間割をカレンダー形式でエクスポートする")
    val shareCodeExport = L("口令分享导出", "Share Code Export", "口令分享匯出", "口令分享導出", "共有コードでエクスポート")
    val shareCodeExportSummary = L("生成趣味口令与分享图片", "Generate a fun share code and image", "生成趣味口令與分享圖片", "生成趣味口令與分享圖片", "面白い共有コードと共有画像を生成")
    val shareExportConfirmSummaryN = L("将课表「%s」上传生成分享口令？\n口令有效期有限，过期后可重新生成", "Upload schedule \"%s\" to generate a share code?\nThe code expires after a while; you can generate a new one anytime", "將課表「%s」上傳生成分享口令？\n口令有效期有限，過期後可重新生成", "將課表「%s」上傳生成分享口令？\n口令有效期有限，過期後可重新生成", "時間割「%s」をアップロードして共有コードを生成しますか？\nコードには有効期限があります。期限切れ後は再生成できます")
    val confirmShare = L("确认分享", "Share", "確認分享", "確認分享", "共有を確認")
    val exportToWearable = L("导出到手环", "Export to Wearable", "匯出到手環", "導出到手環", "スマートバンドにエクスポート")
    val exportToWearableSummary = L("打包JSON并推送到手表/手环", "Package as JSON and push to a watch or band", "打包JSON並推送到手錶/手環", "打包JSON並推送到手錶/手環", "JSON にまとめてウォッチ／バンドに送信")
    // ---- 导出到手环：进度弹窗 ----
    // 推送是异步的，中间态没有真正的百分比，能算出来的只有发包的分片比例。
    val wearableExportPreparing = L("正在生成课表…", "Preparing the schedule…", "正在生成課表…", "正在生成課表…", "時間割を準備しています…")
    val wearableExportConnectingN = L("已生成课表（%d KB），正在连接手环…", "Schedule ready (%d KB); connecting to the wearable…", "已生成課表（%d KB），正在連接手環…", "已生成課表（%d KB），正在連接手環…", "時間割を生成しました（%d KB）。スマートバンドに接続しています…")
    val wearableExportSending = L("正在发送课表…", "Sending the schedule…", "正在傳送課表…", "正在發送課表…", "時間割を送信しています…")
    val wearableExportChunkNK = L("正在发送第 %d/%d 片…", "Sending part %d of %d…", "正在傳送第 %d/%d 片…", "正在發送第 %d/%d 片…", "%d/%d 番目の分割を送信中…")
    val wearableExportRetrying = L("发送失败，正在重试…", "Send failed; retrying…", "傳送失敗，正在重試…", "發送失敗，正在重試…", "送信に失敗しました。再試行しています…")
    val wearableExportDoneN = L("已发送到手环（%d KB）", "Sent to the wearable (%d KB)", "已傳送到手環（%d KB）", "已發送到手環（%d KB）", "スマートバンドに送信しました（%d KB）")
    val wearableExportPercentN = L("已完成 %d%%", "%d%% done", "已完成 %d%%", "已完成 %d%%", "完了 %d%%")
    val wearableExportLogTitle = L("错误日志", "Error log", "錯誤日誌", "錯誤日誌", "エラーログ")
    val wearableExportClose = L("关闭", "Close", "關閉", "關閉", "閉じる")
    val wearableExportConfirm = L("完成", "Done", "完成", "完成", "完了")
    /** 手环没连上时排了队，重连后不擅自发送，先问一句 */
    val wearableExportAwaitConfirm = L("手环已重新连接，是否继续发送课表？", "The wearable is connected again. Continue sending the schedule?", "手環已重新連線，是否繼續傳送課表？", "手環已重新連接，是否繼續發送課表？", "スマートバンドが再接続されました。時間割の送信を続けますか？")
    val wearableExportContinue = L("继续发送", "Continue", "繼續傳送", "繼續發送", "送信を続ける")
    val wearableExportCancel = L("取消", "Cancel", "取消", "取消", "キャンセル")
    val wearableExportLogTapToCopy = L("点按复制", "Tap to copy", "點按複製", "點按複製", "タップでコピー")
    val wearableExportLogCopied = L("日志已复制", "Log copied", "日誌已複製", "日誌已複製", "ログをコピーしました")
    val exportEmptyScheduleN = L("「%s」课表为空，无法导出", "Schedule \"%s\" is empty and cannot be exported", "「%s」課表為空，無法匯出", "「%s」課表為空，無法導出", "時間割「%s」は空のためエクスポートできません")

    // ---- 导出到手表（蓝牙） ----

    val exportToWatch = L("导出到安卓手表", "Export to Android Watch", "匯出到安卓手錶", "導出到安卓手錶", "Android ウォッチにエクスポート")
    val exportToWatchSummary = L("通过蓝牙把课表发送到安卓手表", "Send the schedule to your Android watch over Bluetooth", "通過藍牙把課表傳送到安卓手錶", "通過藍牙把課表發送到安卓手錶", "Bluetooth で時間割を Android ウォッチに送信します")
    val watchSyncTitle = L("导出到安卓手表", "Export to Android Watch", "匯出到安卓手錶", "導出到安卓手錶", "Android ウォッチにエクスポート")
    val watchSyncHint = L("选择要发送到的手表", "Pick the watch to send to", "選擇要傳送到的手錶", "選擇要發送到的手錶", "送信先のウォッチを選択")
    val watchSyncHintN = L("将「%s」发送到手表", "Send \"%s\" to your watch", "將「%s」傳送到手錶", "將「%s」發送到手錶", "「%s」をウォッチに送信")
    val watchSyncScanning = L("正在搜索附近的安卓手表…", "Searching for nearby Android watches…", "正在搜尋附近的安卓手錶…", "正在搜尋附近的安卓手錶…", "近くの Android ウォッチを検索中…")
    val watchSyncEmpty = L("没有找到安卓手表。请确认手表端已打开 Nexio 并停留在首页，且两边蓝牙都已开启。", "No Android watch found. Make sure Nexio is open on the watch, and Bluetooth is on for both devices.", "沒有找到 Android 手錶。請確認手錶端已開啟 Nexio 並停留在首頁，且兩邊藍牙都已開啟。", "沒有找到 Android 手錶。請確認手錶端已開啟 Nexio 並停留在首頁，且兩邊藍牙都已開啟。", "Android ウォッチが見つかりません。ウォッチ側で Nexio を開いてホーム画面に表示したままにし、両方の Bluetooth がオンになっていることを確認してください。")
    val watchSyncRescan = L("重新搜索", "Search again", "重新搜尋", "重新搜尋", "再検索")
    val watchSyncSendAction = L("发送", "Send", "傳送", "發送", "送信")
    val watchSyncSentAction = L("已发送", "Sent", "已傳送", "已發送", "送信しました")
    val watchSyncSendingN = L("正在发送到 %s…", "Sending to %s…", "正在傳送到 %s…", "正在發送到 %s…", "%s に送信中…")
    val watchSyncSuccessN = L("已发送到「%s」，手表端会自动刷新课表", "Sent to \"%s\". The watch will refresh on its own.", "已傳送到「%s」，手錶端會自動重新整理課表", "已發送到「%s」，手錶端會自動刷新課表", "「%s」に送信しました。ウォッチ側で時間割が自動的に更新されます")
    val watchSyncScanFailed = L("搜索失败，请重试", "Search failed. Please try again.", "搜尋失敗，請重試", "搜尋失敗，請重試", "検索に失敗しました。もう一度お試しください")
    val watchSyncFailedGeneric = L("发送失败，请重试", "Send failed. Please try again.", "傳送失敗，請重試", "發送失敗，請重試", "送信に失敗しました。もう一度お試しください")
    val watchSyncUnsupported = L("当前平台不支持导出到手表", "This platform cannot export to a watch", "當前平台不支援匯出到手錶", "當前平台不支持導出到手錶", "このプラットフォームではウォッチへのエクスポートはできません")
    val watchSyncPermissionDenied = L("需要蓝牙权限才能搜索手表", "Bluetooth permission is required to find your watch", "需要藍牙權限才能搜尋手錶", "需要藍牙權限才能搜尋手錶", "ウォッチを探すには Bluetooth の権限が必要です")

    // ---- 同步到日历 ----

    val syncToCalendar = L("同步到日历", "Sync to Calendar", "同步到日曆", "同步到日曆", "カレンダーに同期")
    val syncToCalendarSummary = L("把课表逐节课写进系统日历", "Write every class into the system calendar", "把課表逐節課寫進系統日曆", "把課表逐節課寫進系統日曆", "時間割の授業を1つずつシステムカレンダーに書き込む")
    val calendarSyncSuccessN = L("已同步 %d 节课到日历", "Synced %d classes to the calendar", "已同步 %d 節課到日曆", "已同步 %d 節課到日曆", "%d 件の授業をカレンダーに同期しました")
    val calendarPermissionDenied = L("未获得日历权限，无法同步", "Calendar permission is required to sync", "未獲得日曆權限，無法同步", "未獲得日曆權限，無法同步", "カレンダーの権限がないため同期できません")
    val calendarNoWritable = L("没有可写入的日历，请先在系统日历中添加账户", "No writable calendar. Add a calendar account first", "沒有可寫入的日曆，請先在系統日曆中新增帳號", "沒有可寫入的日曆，請先在系統日曆中新增帳戶", "書き込み可能なカレンダーがありません。まずシステムのカレンダーにアカウントを追加してください")
    val calendarSyncFailed = L("同步到日历失败", "Failed to sync to the calendar", "同步到日曆失敗", "同步到日曆失敗", "カレンダーへの同期に失敗しました")

    // ---- 导入 ----

    val importMethods = L("导入方式", "Import Methods", "匯入方式", "導入方式", "インポート方法")
    val importSchedule = L("导入课表", "Import Schedule", "匯入課表", "導入課表", "時間割をインポート")
    val importScheduleConfirmSummaryN = L("是否导入课表「%s」？\n确定导入将创建一个新的课表", "Import schedule \"%s\"?\nConfirming will create a new schedule", "是否匯入課表「%s」？\n確定匯入將建立一個新的課表", "是否導入課表「%s」？\n確定導入將建立一個新的課表", "時間割「%s」をインポートしますか？\n確定すると新しい時間割が作成されます")
    val importCreatesNewSchedule = L("确定导入将创建一个新的课表", "Confirming will create a new schedule", "確定匯入將建立一個新的課表", "確定導入將創建一個新的課表", "インポートすると新しい時間割が作成されます")
    val confirmImport = L("确定导入", "Import", "確定匯入", "確定導入", "インポート")
    /** 导入弹窗内撞名时的说明：说清「谁被覆盖」，覆盖是不可逆的 */
    val importOverwriteSummaryN = L("已存在同名课表「%s」\n确定导入将覆盖它的课程与作息", "A schedule named \"%s\" already exists\nImporting will overwrite its courses and class times", "已存在同名課表「%s」\n確定匯入將覆蓋它的課程與作息", "已存在同名課表「%s」\n確定導入將覆蓋它的課程與作息", "同名の時間割「%s」がすでに存在します\nインポートするとその授業と時間設定が上書きされます")
    val overwriteImport = L("覆盖导入", "Overwrite", "覆蓋匯入", "覆蓋導入", "上書きインポート")
    val fetchSchedule = L("获取课表", "Fetch Schedule", "獲取課表", "獲取課表", "時間割を取得")
    val scheduleNameLabel = L("课表名称", "Schedule Name", "課表名稱", "課表名稱", "時間割の名前")
    val importedScheduleName = L("导入的课表", "Imported schedule", "匯入的課表", "導入的課表", "インポートした時間割")
    val icsImportedScheduleName = L("ICS导入课表", "Imported from ICS", "ICS匯入課表", "ICS導入課表", "ICS インポート時間割")
    val wakeUpImportedName = L("WakeUp导入课表", "Imported from WakeUp", "WakeUp匯入課表", "WakeUp導入課表", "WakeUp インポート時間割")
    val starLinkImportedName = L("星链导入课表", "Imported from StarLink", "星鏈匯入課表", "星鏈導入課表", "StarLink インポート時間割")
    val shareCodeSection = L("口令", "Share Code", "口令", "口令", "共有コード")
    val fileSection = L("文件", "Files", "檔案", "檔案", "ファイル")
    val fileAndCodeSection = L("文件与口令", "Files & Share Codes", "檔案與口令", "檔案與口令", "ファイルと共有コード")
    val shareCodeImport = L("分享口令导入", "Share Code Import", "分享口令匯入", "分享口令導入", "共有コードでインポート")
    val shareCodeImportSummary = L("输入好友分享的口令导入课表", "Enter a share code from a friend to import a schedule", "輸入好友分享的口令匯入課表", "輸入好友分享的口令導入課表", "友達が共有したコードを入力して時間割をインポート")
    val shareCodeImportTitle = L("口令导入", "Share Code Import", "口令匯入", "口令導入", "共有コードでインポート")
    val shareCodeDialogSummary = L("输入好友分享的口令，过期后需重新获取", "Enter a share code from a friend. Ask for a new one if it has expired", "輸入好友分享的口令，過期後需重新獲取", "輸入好友分享的口令，過期後需重新獲取", "友人が共有したコードを入力してください。期限切れの場合は再取得が必要です")
    val shareCodeLabel = L("分享口令", "Share Code", "分享口令", "分享口令", "共有コード")
    val wakeUpCodeImport = L("WakeUp课程表口令导入", "WakeUp Share Code Import", "WakeUp課程表口令匯入", "WakeUp課程表口令導入", "WakeUp 時間割の共有コードインポート")
    val wakeUpCodeImportSummary = L("输入WakeUp分享口令即可获取", "Enter a WakeUp share code to fetch the schedule", "輸入WakeUp分享口令即可獲取", "輸入WakeUp分享口令即可獲取", "WakeUp の共有コードを入力すると取得できます")
    val starLinkCodeImport = L("星链课表分享码导入", "StarLink Share Code Import", "星鏈課表分享碼匯入", "星鏈課表分享碼導入", "StarLink の共有コードをインポート")
    val starLinkCodeImportSummary = L("输入星链课表分享码即可获取", "Enter a StarLink share code to fetch the schedule", "輸入星鏈課表分享碼即可獲取", "輸入星鏈課表分享碼即可獲取", "StarLink の時間割共有コードを入力するだけで取得できます")
    val thirdPartyCodeSummaryN = L("输入%s即可导入课表", "Enter %s to import the schedule", "輸入%s即可匯入課表", "輸入%s即可導入課表", "%s を入力すると時間割をインポートできます")
    val thirdPartyConfirmSummaryN = L("是否导入「%s」课表？\n共 %d 门课程，将创建新课表", "Import schedule \"%s\"?\n%d courses in total; a new schedule will be created", "是否匯入「%s」課表？\n共 %d 門課程，將建立新課表", "是否導入「%s」課表？\n共 %d 門課程，將建立新課表", "「%s」の時間割をインポートしますか？\n合計 %d 件の授業があり、新しい時間割を作成します。")
    val aiTextImport = L("AI 文本导入", "AI Text Import", "AI 文本匯入", "AI 文本導入", "AI テキストインポート")
    val aiTextImportSummary = L("粘贴由AI解析后的课程进行导入", "Paste AI-parsed courses to import", "貼上由AI解析後的課程進行匯入", "貼上由AI解析後的課程進行導入", "AI が解析した授業データを貼り付けてインポートします")
    val educationalImport = L("教务系统导入", "Academic System Import", "教務系統匯入", "教務系統導入", "学務システムからインポート")
    val educationalImportSummary = L("从学校教务系统一键拉取课表", "Fetch your schedule from the school system in one tap", "從學校教務系統一鍵拉取課表", "從學校教務系統一鍵拉取課表", "学校の学務システムからワンタップで時間割を取得")
    val calDavImport = L("CalDAV 导入", "CalDAV Import", "CalDAV 匯入", "CalDAV 導入", "CalDAV インポート")
    val calDavImportSummary = L(
        "连接 CalDAV 服务器导入或定时同步",
        "Connect a CalDAV server to import or auto-sync",
        "連接 CalDAV 伺服器匯入或定時同步",
        "連接 CalDAV 伺服器導入或定時同步",
        "CalDAV サーバーに接続してインポートまたは定期同期",
    )
    val jsonFileImport = L("JSON 文件导入", "Import JSON File", "JSON 檔案匯入", "JSON 檔案導入", "JSON ファイルをインポート")
    val jsonFileImportSummary = L("支持拾光课程表/Nexio课程表", "Supports Shiguang Schedule/Nexio Schedule", "支援拾光課程表/Nexio課程表", "支持拾光課程表/Nexio課程表", "拾光時間割 / Nexio 時間割に対応")
    val icsFileImport = L("ICS 文件导入", "Import ICS File", "ICS 檔案匯入", "ICS 檔案導入", "ICS ファイルをインポート")
    val icsFileImportSummary = L("从日程文件导入课程", "Import courses from a calendar file", "從日程檔案匯入課程", "從日程檔案導入課程", "カレンダーファイルから授業をインポート")
    val noBackupRecords = L("暂无备份记录", "No backup records yet", "暫無備份記錄", "暫無備份記錄", "バックアップ履歴はまだありません")

    // ---- 备份中心 ----

    val restoring = L("恢复中…", "Restoring…", "恢復中…", "恢復中…", "復元中…")
    val loadingBackup = L("读取备份…", "Reading backup…", "讀取備份…", "讀取備份…", "バックアップを読み取り中…")
    val neverSynced = L("尚未同步", "Never synced", "尚未同步", "尚未同步", "まだ同期していません")
    val statusProtected = L("已保护", "Protected", "已保護", "已保護", "保護済み")
    val statusSuggested = L("建议备份", "Backup suggested", "建議備份", "建議備份", "バックアップをおすすめします")
    val statusStale = L("备份较旧", "Backup outdated", "備份較舊", "備份較舊", "バックアップが古い")
    val statusNoBackup = L("尚未备份", "No backup yet", "尚未備份", "尚未備份", "まだバックアップがありません")
    val headlineNoBackup = L("还没有备份", "No backups yet", "還沒有備份", "還沒有備份", "バックアップはまだありません")
    val headlineToday = L("今天已备份", "Backed up today", "今天已備份", "今天已備份", "今日バックアップ済み")
    val headlineYesterday = L("昨天备份", "Backed up yesterday", "昨天備份", "昨天備份", "昨日バックアップ")
    val headlineDaysN = L("%d 天前备份", "Backed up %d days ago", "%d 天前備份", "%d 天前備份", "%d日前にバックアップ")
    val statusLastBackupN = L("上次备份 %s", "Last backup %s", "上次備份 %s", "上次備份 %s", "前回のバックアップ %s")
    val statusCountsN = L("本机 %d 份 / 云端 %d 份", "%d on device / %d in cloud", "本機 %d 份 / 雲端 %d 份", "本機 %d 份 / 雲端 %d 份", "端末内 %d 件 / クラウド %d 件")
    val localRecordDetailN = L("%d 个课表 · 本机", "%d schedules · on device", "%d 個課表 · 本機", "%d 個課表 · 本機", "%d 件の時間割 · この端末")
    val cloudRecordDetail = L("全部课表 · 云端", "All schedules · in cloud", "全部課表 · 雲端", "全部課表 · 雲端", "すべての時間割 · クラウド")
    val restoreFromFile = L("从文件恢复", "Restore from file", "從檔案恢復", "從檔案恢復", "ファイルから復元")
    val backupFolder = L("备份文件夹", "Backup folder", "備份資料夾", "備份資料夾", "バックアップフォルダー")
    val backupFolderAuthorizedN = L("已授权：%s", "Authorized: %s", "已授權：%s", "已授權：%s", "許可済み：%s")
    val backupFolderUnauthorizedN = L("未授权；备份仍保存到 %s，重装后需重新授权才能自动读取", "Not authorized; backups still go to %s. Re-authorize after reinstall to list them automatically", "未授權；備份仍儲存到 %s，重灌後需重新授權才能自動讀取", "未授權；備份仍保存到 %s，重裝後需重新授權才能自動讀取", "未許可。バックアップは引き続き %s に保存されます。再インストール後は再度許可しないと自動で読み込めません")
    val backupFolderAuthorized = L("备份文件夹已授权", "Backup folder authorized", "備份資料夾已授權", "備份資料夾已授權", "バックアップフォルダーが許可されました")
    val backupFolderDenied = L("未获得文件夹写入权限", "Folder write permission not granted", "未獲得資料夾寫入權限", "未獲得資料夾寫入權限", "フォルダーへの書き込み権限がありません")
    val restoreNow = L("立即恢复", "Restore now", "立即恢復", "立即恢復", "今すぐ復元")
    val noCloudBackup = L("云端没有备份文件", "No backups in the cloud", "雲端沒有備份檔案", "雲端沒有備份檔案", "クラウドにバックアップファイルがありません")
    val cloudListFailedN = L("读取云端备份失败：%s", "Failed to load cloud backups: %s", "讀取雲端備份失敗：%s", "讀取雲端備份失敗：%s", "クラウドバックアップの読み込みに失敗しました：%s")
    val targetSection = L("备份到", "Back up to", "備份到", "備份到", "バックアップ先")
    val targetLocal = L("本机", "This device", "本機", "本機", "この端末")
    val targetCloud = L("云端", "Cloud", "雲端", "雲端", "クラウド")
    val targetBoth = L("两者都", "Both", "兩者都", "兩者都", "両方")
    val targetLocalHint = L("将写入本机存储", "Will be saved on this device", "將寫入本機儲存", "將寫入本機存儲", "この端末のストレージに保存されます")
    val targetCloudHint = L("将上传到 WebDAV", "Will be uploaded to WebDAV", "將上傳到 WebDAV", "將上傳到 WebDAV", "WebDAV にアップロードします")
    val targetBothHint = L("将同时写入本机和 WebDAV", "Will be saved on this device and uploaded to WebDAV", "將同時寫入本機和 WebDAV", "將同時寫入本機和 WebDAV", "端末と WebDAV の両方に保存されます")
    val cloudOnlyFullMode = L("云端备份固定为全部课表", "Cloud backups always include all schedules", "雲端備份固定為全部課表", "雲端備份固定為全部課表", "クラウドバックアップは常にすべての時間割を対象にします")
    val configureWebDavFirst = L("请先配置 WebDAV 服务器", "Configure the WebDAV server first", "請先配置 WebDAV 伺服器", "請先配置 WebDAV 伺服器", "先に WebDAV サーバーを設定してください")
    val backupLocalOk = L("本机：备份成功", "This device: backup saved", "本機：備份成功", "本機：備份成功", "この端末：バックアップしました")
    val backupLocalFailedN = L("本机：备份失败 %s", "This device: backup failed %s", "本機：備份失敗 %s", "本機：備份失敗 %s", "この端末：バックアップ失敗 %s")
    val backupCloudOk = L("云端：备份成功", "Cloud: upload succeeded", "雲端：備份成功", "雲端：備份成功", "クラウド：バックアップ成功")
    val backupCloudFailedN = L("云端：备份失败 %s", "Cloud: backup failed %s", "雲端：備份失敗 %s", "雲端：備份失敗 %s", "クラウド：バックアップ失敗 %s")
    val showAllN = L("查看全部 %d 份记录", "Show all %d records", "檢視全部 %d 份記錄", "查看全部 %d 份記錄", "すべての %d 件の記録を見る")
    val showLess = L("收起", "Show less", "收起", "收起", "折りたたむ")
    val localBackupUnsupported = L("当前平台不支持本机备份", "Local backups are unavailable on this platform", "當前平台不支援本機備份", "當前平台不支持本機備份", "このプラットフォームではローカルバックアップを利用できません")
    val cloudConfiguredN = L("已连接 · 上次 %s", "Connected · last %s", "已連線 · 上次 %s", "已連接 · 上次 %s", "接続済み · 前回 %s")
    val fullRestoreDiffN = L("全量备份，包含 %d 个课表。与当前数据相比：新增 %d 个、覆盖 %d 个、移除 %d 个。", "Full backup with %d schedules. Compared with current data: %d added, %d overwritten, %d removed.", "完整備份，包含 %d 個課程表。與目前資料相比：新增 %d 個、覆蓋 %d 個、移除 %d 個。", "完整備份，包含 %d 個課程表。與現有資料相比：新增 %d 個、覆蓋 %d 個、移除 %d 個。", "全件バックアップ（%d 件の時間割）。現在のデータと比較して：追加 %d 件、上書き %d 件、削除 %d 件。")
    val fullRestoreWarning = L("恢复会先清除现有全部课表与时间配置，再整体覆盖为备份内容。", "Restoring clears all current schedules and time settings, then overwrites them with the backup.", "恢復會先清除現有全部課表與時間設定，再整體覆蓋為備份內容。", "恢復會先清除現有全部課表與時間設定，再整體覆蓋為備份內容。", "復元すると、現在のすべての時間割と時間設定を削除し、バックアップの内容でまとめて上書きします")
    val fullRestoreAgendaNoteN = L(
        "备份里有 %d 条日程，恢复时会逐条写入系统日历（需要日历权限，拒绝授权则取消恢复）。",
        "The backup contains %d events. Restoring writes them into the system calendar one by one (calendar access is required; the restore is cancelled if denied).",
        "備份裡有 %d 條日程，恢復時會逐條寫入系統日曆（需要日曆權限，拒絕授權則取消恢復）。",
        "備份裡有 %d 條日程，恢復時會逐條寫入系統日曆（需要日曆權限，拒絕授權則取消恢復）。",
        "バックアップに %d 件の予定があります。復元時にシステムカレンダーへ 1 件ずつ書き込みます（カレンダー権限が必要で、拒否すると復元を中止します）。"
    )
    val snapshotNote = L("恢复前会先保存当前数据为本机备份。", "Current data will be saved as a local backup first.", "恢復前會先儲存當前資料為本機備份。", "恢復前會先保存當前數據為本機備份。", "復元前に、現在のデータを端末内のバックアップとして保存します。")
    val noSnapshotNote = L("未开启恢复前快照，恢复后不可撤销。", "No pre-restore snapshot is enabled; restoring cannot be undone.", "未開啟恢復前快照，恢復後不可撤銷。", "未開啟恢復前快照，恢復後不可撤銷。", "復元前のスナップショットが有効になっていません。復元後は取り消せません。")
    val snapshotFailedN = L("恢复前快照失败，已取消恢复：%s", "Pre-restore snapshot failed; restore cancelled: %s", "恢復前快照失敗，已取消恢復：%s", "恢復前快照失敗，已取消恢復：%s", "復元前のスナップショット作成に失敗したため、復元を取り消しました：%s")
}
