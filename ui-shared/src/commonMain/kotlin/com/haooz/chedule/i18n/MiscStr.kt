package com.haooz.chedule.i18n

/**
 * 杂项工具与页面的文案：分享编解码（ShareScheduleCodec）、玻璃材质档位（AppMaterialSettings）、
 * 隐私政策入口、第三方口令导入（ThirdPartyShare）、WebDAV 设置页。
 */
object MiscStr {

    // ---- 分享课表编解码校验（IllegalArgumentException 消息，经 Toast 展示） ----

    val shareStartWeekInvalid = L("分享课表的startWeek无效", "Invalid startWeek in shared schedule", "分享課表的startWeek無效", "分享課表的startWeek無效", "共有された時間割の startWeek が無効です")
    val shareEndWeekInvalid = L("分享课表的endWeek无效", "Invalid endWeek in shared schedule", "分享課表的endWeek無效", "分享課表的endWeek無效", "共有された時間割の endWeek が無効です")
    val shareWeekTypeInvalid = L("分享课表的weekType无效", "Invalid weekType in shared schedule", "分享課表的weekType無效", "分享課表的weekType無效", "共有された時間割の weekType が無効です")
    val shareWeekRangeInvalid = L("分享课表的课程周次范围无效", "Invalid course week range in shared schedule", "分享課表的課程週次範圍無效", "分享課表的課程週次範圍無效", "共有された時間割の授業週範囲が無効です")
    val shareOddEvenTypeInvalid = L("分享课表的课程单双周类型无效", "Invalid odd/even week type in shared schedule", "分享課表的課程單雙週型別無效", "分享課表的課程單雙週類型無效", "共有された時間割の授業の奇数週・偶数週の設定が無効です")
    val shareSemesterWeeksInvalid = L("分享课表的学期总周数无效", "Invalid semester total weeks in shared schedule", "分享課表的學期總週數無效", "分享課表的學期總週數無效", "共有された時間割の学期の総週数が無効です")
    val shareWeeksOutOfRange = L("分享课表的课程周次超出支持范围", "Course weeks exceed the supported range", "分享課表的課程週次超出支援範圍", "分享課表的課程週次超出支持範圍", "共有された時間割の授業週が対応範囲を超えています")
    val shareSelectedWeeksInvalid = L("分享课表的selectedWeeks无效", "Invalid selectedWeeks in shared schedule", "分享課表的selectedWeeks無效", "分享課表的selectedWeeks無效", "共有された時間割の selectedWeeks が無効です")
    val shareSelectedWeeksDuplicate = L("分享课表的selectedWeeks重复", "Duplicate weeks in selectedWeeks", "分享課表的selectedWeeks重複", "分享課表的selectedWeeks重複", "共有された時間割の selectedWeeks が重複しています")
    val shareSelectedWeeksOutOfRange = L("分享课表的selectedWeeks超出支持范围", "selectedWeeks exceed the supported range", "分享課表的selectedWeeks超出支援範圍", "分享課表的selectedWeeks超出支持範圍", "共有された時間割の selectedWeeks が対応範囲を超えています")
    val shareSettingsInvalid = L("分享课表的设置数据无效", "Invalid settings data in shared schedule", "分享課表的設定資料無效", "分享課表的設定數據無效", "共有された時間割の設定データが無効です")
    val shareSettingsFieldsInvalid = L("分享课表的设置字段无效", "Invalid settings fields in shared schedule", "分享課表的設定欄位無效", "分享課表的設定字段無效", "共有された時間割の設定項目が無効です")
    val shareTotalWeeksInvalid = L("分享课表的总周数无效", "Invalid total weeks in shared schedule", "分享課表的總週數無效", "分享課表的總週數無效", "共有された時間割の総週数が無効です")
    val shareMissingCourses = L("分享课表缺少课程数据", "Missing course data in shared schedule", "分享課表缺少課程資料", "分享課表缺少課程數據", "共有された時間割に授業データがありません")
    val shareNoCourses = L("分享课表没有课程", "The shared schedule has no courses", "分享課表沒有課程", "分享課表沒有課程", "共有された時間割に授業がありません")
    val shareCourseInvalid = L("分享课表中的课程数据无效", "Invalid course data in shared schedule", "分享課表中的課程資料無效", "分享課表中的課程數據無效", "共有された時間割の授業データが無効です")
    val shareCourseFieldsInvalid = L("分享课表中的课程字段无效", "Invalid course fields in shared schedule", "分享課表中的課程欄位無效", "分享課表中的課程字段無效", "共有された時間割の授業項目が無効です")
    val shareCourseNameMissing = L("分享课表中的课程缺少有效名称", "A course in the shared schedule has no valid name", "分享課表中的課程缺少有效名稱", "分享課表中的課程缺少有效名稱", "共有された時間割の授業に有効な名称がありません")
    val shareDayInvalid = L("分享课表中的星期无效", "Invalid day of week in shared schedule", "分享課表中的星期無效", "分享課表中的星期無效", "共有された時間割の曜日が無効です")
    val shareStartSectionInvalid = L("分享课表中的开始节次无效", "Invalid start section in shared schedule", "分享課表中的開始節次無效", "分享課表中的開始節次無效", "共有された時間割の開始時限が無効です")
    val shareEndSectionInvalid = L("分享课表中的结束节次无效", "Invalid end section in shared schedule", "分享課表中的結束節次無效", "分享課表中的結束節次無效", "共有された時間割の終了時限が無効です")
    val shareSectionRangeInvalid = L("分享课表中的节次范围无效", "Invalid section range in shared schedule", "分享課表中的節次範圍無效", "分享課表中的節次範圍無效", "共有された時間割の時限範囲が無効です")
    val shareStartTimeInvalid = L("分享课表中的开始时间无效", "Invalid start time in shared schedule", "分享課表中的開始時間無效", "分享課表中的開始時間無效", "共有された時間割の開始時刻が無効です")
    val shareEndTimeInvalid = L("分享课表中的结束时间无效", "Invalid end time in shared schedule", "分享課表中的結束時間無效", "分享課表中的結束時間無效", "共有された時間割の終了時刻が無効です")
    val shareTimeRangeInvalid = L("分享课表中的时间范围无效", "Invalid time range in shared schedule", "分享課表中的時間範圍無效", "分享課表中的時間範圍無效", "共有された時間割の時間範囲が無効です")

    // ---- 玻璃材质档位（AppMaterialSettings，档位常量本身是持久化数据键） ----

    val materialBest = L("柔光玻璃", "Soft Glass", "柔光玻璃", "柔光玻璃", "ソフトグローガラス")
    val materialLiquid = L("液态玻璃", "Liquid Glass", "液態玻璃", "液態玻璃", "リキッドガラス")
    val materialBalanced = L("清透磨砂", "Frosted Glass", "清透磨砂", "清透磨砂", "クリアなフロスト")
    val materialNone = L("无材质", "No Material", "無材質", "無材質", "マテリアルなし")

    // ---- 隐私政策 ----

    val privacyPolicyLink = L("《Nexio 课程表隐私政策》", "Nexio Schedule Privacy Policy", "《Nexio 課程表隱私政策》", "《Nexio 課程表隱私政策》", "『Nexio 時間割プライバシーポリシー』")

    // ---- 第三方口令导入（WakeUp / 星链） ----

    val wakeUpImportTitle = L("WakeUp课程表口令导入", "WakeUp Share Code Import", "WakeUp課程表口令匯入", "WakeUp課程表口令導入", "WakeUp 時間割の共有コードインポート")
    val starLinkImportTitle = L("星链课表分享码导入", "StarLink Share Code Import", "星鏈課表分享碼匯入", "星鏈課表分享碼導入", "StarLink の共有コードをインポート")
    val wakeUpInputLabel = L("分享口令", "Share Code", "分享口令", "分享口令", "共有コード")
    val starLinkInputLabel = L("分享码", "Share Code", "分享碼", "分享碼", "共有コード")

    // ---- WebDAV 设置页 ----

    val lastOperationN = L("上次操作：%s", "Last operation: %s", "上次操作：%s", "上次操作：%s", "前回の操作：%s")
    val connectionFailed = L("连接失败", "Connection failed", "連線失敗", "連接失敗", "接続に失敗しました")
    val serverConfigSection = L("服务器配置", "Server Configuration", "伺服器配置", "伺服器配置", "サーバー設定")
    val serverAddress = L("服务器地址", "Server address", "伺服器地址", "伺服器地址", "サーバーアドレス")
    val backupPath = L("备份路径", "Backup path", "備份路徑", "備份路徑", "バックアップ先パス")
    val accountLabel = L("用户名", "Username", "使用者名稱", "用戶名", "ユーザー名")
    val appPasswordLabel = L("应用密码", "App password", "應用密碼", "應用密碼", "アプリのパスワード")
    val hintLeaveEmptyForRoot = L("留空=根目录", "Leave empty for root", "留空=根目錄", "留空=根目錄", "空欄＝ルートディレクトリ")
    val requiredHint = L("必填", "Required", "必填", "必填", "必須")
    val configureServerFirst = L("请先配置服务器信息", "Configure the server info first", "請先配置伺服器資訊", "請先配置伺服器資訊", "先にサーバー情報を設定してください")
    val noOperationRecord = L("暂无操作记录", "No operations yet", "暫無操作記錄", "暫無操作記錄", "操作履歴はまだありません")
    val cloudBackupAfterConfig = L("配置后即可使用云同步功能", "Cloud sync is available after configuration", "配置後即可使用雲同步功能", "配置後即可使用雲同步功能", "設定後はクラウド同期機能をご利用いただけます")
    val neverOperated = L("从未操作", "Never used", "從未操作", "從未操作", "操作履歴なし")
    val nutstoreStepsTitle = L("关联坚果云步骤：", "Link Nutstore (Jianguoyun):", "關聯堅果雲步驟：", "關聯堅果雲步驟：", "Nutstore（坚果云）連携手順：")
    val nutstoreStepsDetail = L("① 下载并安装坚果云客户端\n② 登录后前往「设置 → 第三方应用管理」获取应用密码\n③ 将应用密码填入上方「应用密码」", "① Download and install the Nutstore client\n② Sign in and go to \"Settings → Third-party App Management\" to get an app password\n③ Enter the app password in \"App password\" above", "① 下載並安裝堅果雲用戶端\n② 登入後前往「設定 → 第三方應用程式管理」取得應用程式密碼\n③ 將應用程式密碼填入上方「應用程式密碼」", "① 下載並安裝堅果雲客戶端\n② 登入後前往「設定 → 第三方應用程式管理」取得應用程式密碼\n③ 將應用程式密碼填入上方「應用程式密碼」", "① Nutstore クライアントをダウンロードしてインストール\n② ログイン後、「設定 → サードパーティアプリ管理」にアクセスしてアプリパスワードを取得\n③ 上の「アプリパスワード」に入力してください")
    val backupRestoreNotesTitle = L("备份与恢复说明", "Backup and Restore Notes", "備份與恢復說明", "備份與恢復說明", "バックアップと復元の説明")
    val backupRestoreNotesDetail = L("本页只配置服务器。备份、上传与恢复都在「备份与同步」页完成，在那里可以选择备份到本机、云端或两者。", "This page only configures the server. Backups, uploads and restores happen on the Backup & Sync page, where you choose whether to save to this device, the cloud or both.", "本頁只設定伺服器。備份、上傳與恢復都在「備份與同步」頁完成，在那裡可以選擇備份到本機、雲端或兩者。", "本頁只設定伺服器。備份、上傳與恢復都在「備份與同步」頁完成，在那裡可以選擇備份到本機、雲端或兩者。", "このページではサーバーの設定のみ行います。バックアップ、アップロード、復元は「バックアップと同期」ページで行い、端末・クラウド・両方から選択できます。")
}
