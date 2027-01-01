// 发新版本时在 changelogData 顶部新增一个 ChangelogEntry，每行 L(中文, English) 中英并排填写。
package com.haooz.chedule.ui.data

import com.haooz.chedule.i18n.L
import com.haooz.chedule.i18n.L10n

data class ChangelogEntry(
    val version: String,
    val date: String,
    val changes: List<L10n>
)
val changelogData = listOf(
    ChangelogEntry(
        version = "v2.1.2-0101",
        date = "2027-01-01",
        changes = listOf(
            L("新增「小奈陪伴」，轻点小奈聊天，向右拉玩小游戏", "Meet Xiaonai! Tap to chat or drag right to play a mini-game", "新增「小奈陪伴」，輕點小奈聊天，向右拉玩小遊戲", "新增「小奈陪伴」，輕點小奈聊天，向右拉玩小遊戲", "シャオナイが登場。タップでおしゃべり、右に引くとミニゲームを楽しめます"),
            L("今日简报换上了新的节日和节气插画", "New holiday and solar term illustrations in the daily briefing", "今日簡報換上了新的節日和節氣插畫", "今日簡報換上了新的節日和節氣插畫", "今日のブリーフィングに祝日や二十四節気の新しいイラストが加わりました"),
            L("应用内新增四款小米小部件，主题商店旧版仅用于获取柔光玻璃解锁码", "Add four new Xiaomi widgets in the app. The old Xiaomi Themes widgets now only provide the Soft Glass unlock code", "App 內新增四款小米小工具，主題商店舊版僅用於取得柔光玻璃解鎖碼", "應用程式內新增四款小米小工具，主題商店舊版僅用於取得柔光玻璃解鎖碼", "アプリから追加できる Xiaomi ウィジェットが4種類登場。テーマストアの旧版はソフトグローガラスの解除コード表示専用になりました"),
            L("校园课表自动更新时会为新学期单独建表，保留旧课表", "Automatic campus updates now create a separate timetable for each new term and keep your old one", "校園課表自動更新時會為新學期另建課表，保留舊課表", "校園課表自動更新時會為新學期另建課表，保留舊課表", "キャンパスの自動更新時に新学期の時間割を別に作成し、以前の時間割も残します"),
            L("支持切换新旧桌面图标，修复课表日期消失和页面闪屏等问题", "Switch between the new and classic app icons. Fixed missing timetable dates and screen flicker", "支援切換新舊主畫面圖示，修正課表日期消失和畫面閃爍等問題", "支援切換新舊主屏幕圖示，修正課表日期消失和畫面閃爍等問題", "新旧のアプリアイコンを切り替えられるようになり、時間割の日付が消える問題や画面のちらつきを修正しました"),
        )
    ),
    ChangelogEntry(
        version = "v2.1.0-1229",
        date = "2026-12-29",
        changes = listOf(
            L("更新多家 AI 服务商的可选模型列表", "Updated the available models for several AI providers", "更新多家 AI 服務商的可選模型清單", "更新多家 AI 服務商的可選模型列表", "複数の AI サービスで選択できるモデルを更新しました"),
            L("校园功能支持临时试用通过验证的本地调试包，调试数据与日常数据分开保存", "Campus now lets you try verified local debug packages with test data stored separately", "校園功能支援暫時試用通過驗證的本機偵錯套件，測試資料與日常資料分開儲存", "校園功能支援臨時試用通過驗證的本機調試包，測試資料與日常資料分開儲存", "キャンパス機能で検証済みのローカルデバッグパッケージを一時的に試せるようになり、テストデータは通常のデータと別に保存されます"),
            L("修复编辑备注后收起键盘时，课程卡片回落位置偏移的问题", "Fixed course cards returning to the wrong position after dismissing the notes keyboard", "修正編輯備註後收起鍵盤時，課程卡片回到錯誤位置的問題", "修正編輯備註後收起鍵盤時，課程卡片位置偏移的問題", "メモの編集後にキーボードを閉じると授業カードの位置がずれる問題を修正しました"),
            L("修复从设置子页返回时旧页面闪现的问题", "Fixed a previous screen briefly flashing when leaving a settings page", "修正從設定子頁返回時舊頁面閃現的問題", "修正從設定子頁返回時舊頁面閃現的問題", "設定のサブページから戻る際に以前の画面が一瞬表示される問題を修正しました"),
            L("修复 Android 12 上模糊效果超出边界的问题，提高底部按钮和更新进度文字的对比度", "Fixed blur extending past its bounds on Android 12 and improved text contrast for bottom buttons and update progress", "修正 Android 12 上模糊效果超出邊界的問題，提高底部按鈕和更新進度文字的對比度", "修正 Android 12 上模糊效果超出邊界的問題，提高底部按鈕和更新進度文字的對比度", "Android 12 でぼかしが枠からはみ出す問題を修正し、画面下部のボタンと更新の進捗表示の文字を読みやすくしました"),
        )
    ),
    ChangelogEntry(
        version = "v2.0.8-1228",
        date = "2026-12-28",
        changes = listOf(
            L("校园新增查询扩展服务与水电管理，支持重置学校登录数据", "Campus adds query extension services and utility management, and supports resetting school sign-in data", "校園新增查詢擴充服務與水電管理，支援重設學校登入資料", "校園新增查詢擴展服務與水電管理，支持重置學校登入數據", "キャンパスにクエリ拡張サービスと水道・電気管理を追加し、学校のログインデータをリセットできるようになりました"),
            L("校园返回区支持按住上滑跟手退回课表，优化下拉阈值与触摸穿透", "The campus back area now supports press-and-slide up to return to the timetable, with tuned pull thresholds and touch-through prevention", "校園返回區支援按住上滑跟手退回課表，最佳化下拉閾值與觸控穿透", "校園返回區支持按住上滑跟手退回課表，優化下拉閾值與觸摸穿透", "キャンパスの戻るエリアを押したまま上にスライドすると、指に追従して時間割へ戻れるようになり、プルしきい値とタッチの透過も改善しました"),
            L("校园课表同步在覆盖前先确认；课表支持真实起止时间", "Campus timetable sync now asks before overwriting; timetables support real start and end times", "校園課表同步在覆蓋前先確認；課表支援真實起止時間", "校園課表同步在覆蓋前先確認；課表支持真實起止時間", "キャンパスの時間割同期は上書き前に確認するようになり、時間割は実際の開始・終了時刻に対応しました"),
            L("校园成绩统一保留最多两位小数并自动四舍五入", "Campus grades are rounded to at most two decimal places", "校園成績統一保留最多兩位小數並自動四捨五入", "校園成績統一保留最多兩位小數並自動四捨五入", "キャンパスの成績は小数点以下最大2桁に四捨五入して統一表示します"),
            L("修复非当前课表导出手环导出失败", "Fix exporting a non-current timetable to the band failing", "修復非目前課表導出手環匯出失敗", "修復非當前課表導出手環導出失敗", "現在以外の時間割をバンドへ書き出せない問題を修正"),
            L("修复自定义时间课程卡片可能被拉到列底", "Fix custom-time course cards sometimes stretching to the bottom of the column", "修復自訂時間課程卡片可能被拉到欄底", "修復自定義時間課程卡片可能被拉到列底", "カスタム時刻の授業カードが列の一番下まで引き伸ばされることがある問題を修正"),
            L("修复关闭课程浮层输入备注时，卡片回落偏移", "Fix course cards shifting back when closing the course overlay while entering notes", "修復關閉課程浮層輸入備註時，卡片回落偏移", "修復關閉課程浮層輸入備註時，卡片回落偏移", "授業オーバーレイでメモを入力中に閉じると、カードの戻り位置がずれる問題を修正"),
            L("修复 Shizuku 静默安装实际成功却提示安装失败", "Fix Shizuku silent install reporting failure even when it succeeded", "修復 Shizuku 靜默安裝實際成功卻提示安裝失敗", "修復 Shizuku 靜默安裝實際成功卻提示安裝失敗", "Shizuku のサイレントインストールが実際には成功しているのに失敗と表示される問題を修正"),
            L("优化校园首页预加载与缓存，优化全局连贯动画性能", "Improve campus home preloading and caching, and improve app-wide morph animation performance", "最佳化校園首頁預載入與快取，最佳化全域連貫動畫效能", "優化校園首頁預加載與緩存，優化全局連貫動畫性能", "キャンパスホームのプリロードとキャッシュ、およびアプリ全体の連続アニメーション性能を改善しました"),
        )
    ),
    ChangelogEntry(
        version = "v2.0.7-1225",
        date = "2026-12-25",
        changes = listOf(
            L("优化通知外观浮层，修复预测性返回与动画显示异常", "Improve the notification appearance overlay and fix predictive back and animation display issues", "最佳化通知外觀浮層，修復預測性返回與動畫顯示異常", "優化通知外觀浮層，修復預測性返回與動畫顯示異常", "通知外観オーバーレイを改善し、予測型の戻る操作とアニメーション表示の不具合を修正"),
            L("优化全局连贯动画性能，修复首次动画背景纯色与设置按钮阴影轮廓", "Improve app-wide morph animation performance, and fix the solid-color background on the first morph and the settings button shadow outline", "最佳化全域連貫動畫效能，修復首次動畫背景純色與設定按鈕陰影輪廓", "優化全局連貫動畫性能，修復首次動畫背景純色與設定按鈕陰影輪廓", "アプリ全体の連続アニメーション性能を改善し、初回アニメーション時の背景が単色になる問題と設定ボタンの影の輪郭を修正"),
            L("校园成绩、学分与考试页刷新失败改为 Toast 提示", "Campus grades, credits and exams refresh failures now show a toast only", "校園成績、學分與考試頁重新整理失敗改為 Toast 提示", "校園成績、學分與考試頁刷新失敗改為 Toast 提示", "キャンパスの成績・単位・試験ページの更新失敗を Toast 表示のみに変更"),
        )
    ),
    ChangelogEntry(
        version = "v2.0.6-1224",
        date = "2026-12-24",
        changes = listOf(
            L("优化校园失败 Toast 提示", "Improve campus failure toast prompts", "最佳化校園失敗 Toast 提示", "優化校園失敗 Toast 提示", "キャンパスのエラートーストの表示を改善"),
            L("修复课程颜色分配异常问题", "Fix abnormal course color assignment", "修復課程顏色分配異常問題", "修復課程顏色分配異常問題", "授業の色割り当てがおかしくなる問題を修正"),
            L("优化 CalDAV 日历导入", "Improve CalDAV calendar import", "最佳化 CalDAV 日曆匯入", "優化 CalDAV 日曆導入", "CalDAV カレンダーのインポートを改善"),
            L("优化全局连贯动画与展开浮层动效", "Improve app-wide shared-element animations and expanded overlay motion", "最佳化全域連貫動畫與展開浮層動效", "優化全局連貫動畫與展開浮層動效", "アプリ全体の連続アニメーションと展開オーバーレイの動きを改善"),
            L("修复 iOS 灵动岛课程提醒稳定性", "Fix the stability of iOS Dynamic Island course reminders", "修復 iOS 靈動島課程提醒穩定性", "修復 iOS 靈動島課程提醒穩定性", "iOS のダイナミックアイランド授業リマインダーの安定性を修正"),
            L("修复底部弹窗导致应用崩溃", "Fix app crashes caused by bottom dialogs", "修復底部彈窗導致應用程式崩潰", "修復底部彈窗導致應用崩潰", "画面下部のポップアップによるアプリのクラッシュを修正"),
        )
    ),
    ChangelogEntry(
        version = "v2.0.5-1222",
        date = "2026-12-22",
        changes = listOf(
            L("新增「校园生活」页，从今日与课程表页面顶部下拉即可进入，提供学校登录、考试安排、成绩查询、课表更新与学分查询", "Add the Campus Life page — pull down from the top of Today or Timetable to open it, with school sign-in, exam schedule, grades, timetable updates and credits", "新增「校園生活」頁，從今日與課程表頁面頂部下拉即可進入，提供學校登入、考試安排、成績查詢、課表更新與學分查詢", "新增「校園生活」頁，從今日與課程表頁面頂部下拉即可進入，提供學校登入、考試安排、成績查詢、課表更新與學分查詢", "「キャンパスライフ」ページを追加。今日や時間割の上部を下に引いて開け、学校ログイン、試験日程、成績照会、時間割更新、単位照会を利用できます"),
            L("新增考试安排，在今日与课程表展示", "Add exam schedules, shown in Today and Timetable", "新增考試安排，在今日與課程表展示", "新增考試安排，在今日與課程表展示", "試験日程を追加し、今日と時間割に表示します"),
            L("新增 CalDAV 日历导入与定时同步", "Add CalDAV calendar import and scheduled sync", "新增 CalDAV 日曆匯入與定時同步", "新增 CalDAV 日曆導入與定時同步", "CalDAV カレンダーのインポートと定期同期を追加"),
            L("全新材质，全新全局融球动效上线", "An all-new material and a new app-wide metaball animation", "全新材質，全新全域融球動效上線", "全新材質，全新全局融球動效上線", "マテリアルを一新し、アプリ全体のメタボールアニメーションが新登場"),
            L("全新连贯动画支持连续打断，并行动画", "Shared-element transitions now support rapid interruption and parallel animations", "全新連貫動畫支援連續打斷，並行動畫", "全新連貫動畫支持連續打斷，並行動畫", "連続アニメーションが連続的な中断と並行アニメーションに対応"),
            L("今日页格言卡升级为今日简报卡，结合农历、节气、假期与当天安排生成简报", "The Today quote card becomes a daily briefing card, combining the lunar calendar, solar terms, holidays and your day's schedule", "今日頁格言卡升級為今日簡報卡，結合農曆、節氣、假期與當天安排生成簡報", "今日頁格言卡升級為今日簡報卡，結合農曆、節氣、假期與當天安排生成簡報", "今日ページの格言カードを「今日のブリーフィング」カードに刷新。旧暦、二十四節気、休日、当日の予定を組み合わせてブリーフィングを生成します"),
            L("新增加号卡片拖拽增加课程，更便捷", "Add a plus card you can drag to add courses more easily", "新增加號卡片拖拽新增課程，更便捷", "新增加號卡片拖拽新增課程，更便捷", "プラスカードを追加。ドラッグして授業を追加でき、より手軽になりました"),
            L("周视图课程卡片支持午休、晚休与越界", "Course cards in the week view now support lunch breaks, dinner breaks and out-of-range periods", "週視圖課程卡片支援午休、晚休與越界", "週視圖課程卡片支持午休、晚休與越界", "週表示の授業カードが昼休み・夕食休憩・範囲外の時間帯に対応"),
            L("课程卡时间徽标按可容纳空间自动显隐，文字排版更稳定", "Course card time badges now show or hide based on available space, with steadier text layout", "課程卡時間徽章按可容納空間自動顯隱，文字排版更穩定", "課程卡時間徽標按可容納空間自動顯隱，文字排版更穩定", "授業カードの時刻バッジが収まるスペースに応じて自動表示・非表示になり、文字レイアウトもより安定しました"),
            L("优化课程详情浮层动画流畅度", "Improve the smoothness of the course details overlay animation", "最佳化課程詳情浮層動畫流暢度", "優化課程詳情浮層動畫流暢度", "授業詳細オーバーレイのアニメーションの滑らかさを改善"),
            L("优化材质档位按设备能力分档降级", "Material tiers now fall back based on device capabilities", "最佳化材質檔位按裝置能力分檔降級", "優化材質檔位按設備能力分檔降級", "マテリアル等級が端末の対応能力に応じて段階的にフォールバックするよう改善"),
            L("优化 Lottie 动画帧率，更流畅", "Improve Lottie animation frame rate for smoother playback", "最佳化 Lottie 動畫影格率，更流暢", "優化 Lottie 動畫幀率，更流暢", "Lottie アニメーションのフレームレートを最適化し、より滑らかに"),
            L("重写 Baseline Profile，动画进度改为绘制期惰性读取，邻页分批挂载，切页更流畅", "Rewrite the Baseline Profile, read animation progress lazily during draw, and mount adjacent pages in batches for smoother page switching", "重寫 Baseline Profile，動畫進度改為繪製期惰性讀取，鄰頁分批掛載，切頁更流暢", "重寫 Baseline Profile，動畫進度改為繪製期惰性讀取，鄰頁分批掛載，切頁更流暢", "Baseline Profile を書き直し、アニメーション進捗を描画時の遅延読み取りに変更、隣接ページを分割してマウントし、ページ切り替えをより滑らかにしました"),
            L("主页面横移不再整屏重录玻璃采样，展开浮层共享模糊改半分辨率", "Main page swipes no longer re-record glass sampling for the whole screen, and shared blur in expanded overlays now uses half resolution", "主頁面橫移不再整頁重新錄製玻璃取樣，展開浮層共享模糊改為半解析度", "主頁面橫移不再整頁重錄玻璃採樣，展開浮層共享模糊改為半解析度", "メインページの横移動時に画面全体のガラスサンプリングを再録画しなくなり、展開オーバーレイの共有ぼかしを半解像度に変更しました"),
            L("备份导出精简冗余字段，并兼容旧格式恢复", "Streamline backup export by removing redundant fields while keeping old-format restore compatible", "備份匯出精簡冗餘欄位，並相容舊格式恢復", "備份匯出精簡冗餘欄位，並兼容舊格式恢復", "バックアップ書き出しの冗長な項目を整理し、旧形式からの復元にも対応"),
            L("统一各页面空态样式，重绘考试、成绩、课表更新与学分图标", "Unify empty states across pages and redraw the icons for exams, grades, timetable updates and credits", "統一各頁面空態樣式，重繪考試、成績、課表更新與學分圖示", "統一各頁面空態樣式，重繪考試、成績、課表更新與學分圖標", "各ページの空状態のデザインを統一し、試験・成績・時間割更新・単位のアイコンを描き直しました"),
            L("统一分割线样式，修正部分文案", "Unify divider styles and fix some copy", "統一分隔線樣式，修正部分文案", "統一分割線樣式，修正部分文案", "区切り線のスタイルを統一し、一部の文言を修正"),
            L("修复从设置搜索结果进入子页后预测性返回丢失", "Fix predictive back being lost after opening a subpage from settings search results", "修復從設定搜尋結果進入子頁後預測性返回遺失", "修復從設定搜尋結果進入子頁後預測性返回遺失", "設定検索の結果からサブページへ移動した後、予測型の戻る操作が効かなくなる問題を修正"),
            L("修复未打开 App 时小组件停留在旧上课状态", "Fix widgets staying on the old class state when the app hasn't been opened", "修復未開啟 App 時小工具停留在舊上課狀態", "修復未打開 App 時小工具停留在舊上課狀態", "アプリを開いていないときにウィジェットが古い授業状態のままになる問題を修正"),
            L("修复低版本安卓课程卡显示异常", "Fix course card display issues on older Android versions", "修復低版本 Android 課程卡顯示異常", "修復低版本 Android 課程卡顯示異常", "古い Android バージョンで授業カードの表示がおかしくなる問題を修正"),
            L("修复回到前台后不重跑每日更新检查", "Fix the daily update check not re-running when returning to the foreground", "修復回到前景後不重跑每日更新檢查", "修復回到前台後不重跑每日更新檢查", "フォアグラウンドに戻っても毎日のアップデート確認が再実行されない問題を修正"),
            L("修复拖拽调课后落点可能算到错误周次", "Fix drag-to-reschedule sometimes dropping into the wrong week", "修復拖拽調課後落點可能算到錯誤週次", "修復拖拽調課後落點可能算到錯誤週次", "ドラッグで授業を振り替えた際、落下位置が別の週に計算されることがある問題を修正"),
            L("修复 WebVPN 截断 gzip 响应", "Fix truncated gzip responses over WebVPN", "修復 WebVPN 截斷 gzip 回應", "修復 WebVPN 截斷 gzip 回應", "WebVPN で gzip レスポンスが途中で切れる問題を修正"),
            L("修复手环课表分片超限写入失败", "Fix band timetable writes failing when a chunk exceeds the size limit", "修復手環課表分片超限寫入失敗", "修復手環課表分片超限寫入失敗", "スマートバンドへの時間割書き込みで分割データが上限を超えて失敗する問題を修正"),
            L("修复课程管理课程被折叠无法编辑", "Fix courses being collapsed in course management and unable to be edited", "修復課程管理課程被折疊無法編輯", "修復課程管理課程被摺疊無法編輯", "授業管理で授業が折りたたまれて編集できなくなる問題を修正"),
            L("修复 iOS 设置页搜索失效", "Fix settings search not working on iOS", "修復 iOS 設定頁搜尋失效", "修復 iOS 設定頁搜尋失效", "iOS の設定ページで検索が機能しない問題を修正"),
        )
    ),
    ChangelogEntry(
        version = "v2.0.3-1212",
        date = "2026-12-12",
        changes = listOf(
            L("日程支持重复规则，可按天／周／月／年或自定义循环，并设置结束方式", "Events now support repeat rules — daily, weekly, monthly, yearly or custom cycles, with an end condition", "日程支援重複規則，可依天／週／月／年或自訂循環，並設定結束方式", "日程支援重複規則，可按天／週／月／年或自訂循環，並設定結束方式", "予定の繰り返しルールに対応。日／週／月／年またはカスタム周期を選び、終了条件も設定できます"),
            L("全量备份与恢复带上日程，恢复时逐条写回系统日历", "Full backup and restore now include events, writing each one back to the system calendar", "全量備份與恢復帶上日程，恢復時逐條寫回系統日曆", "全量備份與恢復帶上日程，恢復時逐條寫回系統日曆", "全量バックアップと復元に予定を含め、復元時に1件ずつシステムカレンダーへ書き戻します"),
            L("周视图与时间轴支持拖拽调课", "Drag to reschedule in both the week grid and the timeline", "週視圖與時間軸支援拖拽調課", "週視圖與時間軸支持拖拽調課", "週表示とタイムラインでドラッグによる授業の振り替えに対応"),
            L("自定义时间课程支持拖拽调课", "Custom-time courses can also be dragged to reschedule", "自訂時間課程支援拖拽調課", "自訂時間課程支持拖拽調課", "カスタム時刻の授業もドラッグで振り替えできます"),
            L("新增 2×2 课程提醒小组件", "Add a 2×2 course reminder widget", "新增 2×2 課程提醒小工具", "新增 2×2 課程提醒小工具", "2×2 の授業リマインダーウィジェットを追加"),
            L("平板顶栏新增「日/时间轴」切换", "Add a Day / Timeline switch to the tablet top bar", "平板頂欄新增「日／時間軸」切換", "平板頂欄新增「日／時間軸」切換", "タブレットの上部バーに「日／タイムライン」の切り替えを追加"),
            L("平板导航形态冷启动后保持上次状态", "Tablet navigation keeps its last state after a cold start", "平板導覽形態冷啟動後保持上次狀態", "平板導航形態冷啟動後保持上次狀態", "タブレットのナビゲーション形態がコールド起動後も前回の状態を保ちます"),
            L("重构预测性返回手势，更优雅", "Rework predictive back gestures for a more graceful feel", "重構預測性返回手勢，更優雅", "重構預測性返回手勢，更優雅", "予測型の戻るジェスチャーを作り直し、より滑らかな動きに"),
            L("添加课程支持上课星期多选与滑选", "Adding a course now supports multi-select and drag-select for weekdays", "新增課程支援上課星期多選與滑選", "新增課程支持上課星期多選與滑選", "授業の追加で曜日を複数選択・スライド選択できるように"),
            L("MCP 新增支持特殊课程增删改与查询", "MCP now supports creating, editing, deleting and querying special courses", "MCP 新增支援特殊課程增刪改與查詢", "MCP 新增支持特殊課程增刪改與查詢", "MCP が特殊授業の追加・変更・削除・照会に対応"),
            L("重新设计更新页 UI 界面", "Redesign the update page UI", "重新設計更新頁 UI 介面", "重新設計更新頁 UI 介面", "アップデートページの UI を再設計"),
            L("重新设计学期课表预览页", "Redesign the semester timetable preview", "重新設計學期課表預覽頁", "重新設計學期課表預覽頁", "学期時間割のプレビュー画面を再設計"),
            L("优化学期首尾空档显示「放假中」", "Only show \"On break\" for gaps at the start or end of the semester", "最佳化學期首尾空檔顯示「放假中」", "優化學期首尾空檔顯示「放假中」", "学期の最初と最後の空き期間だけ「休み中」と表示するよう改善"),
            L("优化课程卡文字排版与稳定性", "Improve course card text layout and stability", "最佳化課程卡文字排版與穩定性", "優化課程卡文字排版與穩定性", "授業カードの文字レイアウトと安定性を改善"),
            L("优化应用静止时的功耗", "Reduce power draw while the app is idle", "最佳化應用程式靜止時的功耗", "優化應用程式靜止時的功耗", "アプリが静止しているときの消費電力を改善"),
            L("优化 Morph 连贯动画效果", "Improve the Morph shared-element animation", "最佳化 Morph 連貫動畫效果", "優化 Morph 連貫動畫效果", "Morph の連続アニメーションを改善"),
            L("修复设置搜索按本机可见性裁剪", "Fix settings search to only cover options this device actually shows", "修復設定搜尋按本機可見性裁剪", "修復設定搜尋按本機可見性裁剪", "設定検索を本機で表示される項目だけに対象を絞り込むよう修正"),
            L("统一/修正部分文本文案", "Unify and fix various text and copy", "統一／修正部分文字文案", "統一／修正部分文字文案", "一部の文言を統一・修正"),
            L("小组件预览图按布局重新渲染", "Re-render widget preview images from their layouts", "小工具預覽圖按版面重新繪製", "小工具預覽圖按佈局重新繪製", "ウィジェットのプレビュー画像をレイアウトから再描画"),
            L("修复滚动边缘跳闪与材质错位", "Fix edge flicker while scrolling and misplaced materials", "修復捲動邊緣跳閃與材質錯位", "修復滾動邊緣跳閃與材質錯位", "スクロール端のちらつきとマテリアルの位置ずれを修正"),
            L("修复时间设置页按钮重复触发触感", "Fix duplicate haptics from buttons on the time settings page", "修復時間設定頁按鈕重複觸發觸感", "修復時間設定頁按鈕重複觸發觸感", "時間設定ページでボタンの触覚フィードバックが二重に鳴る問題を修正"),
            L("修复今日页滚动跳变与多处玻璃采样异常", "Fix scroll jumping on the Today page and several glass sampling glitches", "修復今日頁捲動跳動與多處玻璃採樣異常", "修復今日頁滾動跳變與多處玻璃採樣異常", "今日ページのスクロール飛びと、複数箇所のガラスサンプリング異常を修正"),
        )
    ),
    ChangelogEntry(
        version = "v2.0.2-1209",
        date = "2026-12-09",
        changes = listOf(
            L("修复 ShortCut 菜单无法点击", "Fix the ShortCut menu not responding to taps", "修復 ShortCut 選單無法點擊", "修復 ShortCut 選單無法點擊", "ShortCut メニューがタップに反応しない問題を修正"),
            L("修复今日页翻页采样跳闪", "Fix sampling flicker when turning Today pages", "修復今日頁翻頁採樣跳閃", "修復今日頁翻頁採樣跳閃", "今日ページのページめくり時にマテリアルのサンプリングがちらつく問題を修正"),
            L("修复跳转日期弹窗内容不居中", "Fix the date-jump dialog content not being centered", "修復跳轉日期彈窗內容不置中", "修復跳轉日期彈窗內容不置中", "日付移動ダイアログの内容が中央に表示されない問題を修正"),
            L("修复部分文案错误", "Fix some incorrect copy", "修復部分文案錯誤", "修復部分文案錯誤", "一部の文言の誤りを修正"),
            L("修复今日页翻页时滚动跳变", "Fix scroll position jumping when turning Today pages", "修復今日頁翻頁時捲動跳動", "修復今日頁翻頁時捲動跳動", "今日ページのページめくり時にスクロール位置が飛ぶ問題を修正"),
            L("修复今日页卡片重叠问题", "Fix overlapping cards on the Today page", "修復今日頁卡片重疊問題", "修復今日頁卡片重疊問題", "今日ページでカードが重なる問題を修正"),
            L("修复退出设置页阴影跳显", "Fix the shadow popping in when leaving the settings page", "修復退出設定頁陰影跳顯", "修復退出設定頁陰影跳顯", "設定ページを閉じる際に影が突然表示される問題を修正"),
        )
    ),
    ChangelogEntry(
        version = "v2.0.1-1208",
        date = "2026-12-08",
        changes = listOf(
            L("新增日程，可按日期添加，支持分钟级时间与自定义地点、备注", "Add events you can schedule by date, with minute-level times and custom locations and notes", "新增日程，可依日期新增，支援分鐘級時間與自訂地點、備註", "新增日程，可按日期新增，支援分鐘級時間同自訂地點、備註", "日付ごとに追加できる予定を新設。分単位の時間と場所・メモをカスタマイズできます"),
            L("新增全新课程详情展开浮层", "Add an all-new expanded course details overlay", "新增全新課程詳情展開浮層", "新增全新課程詳情展開浮層", "全新な授業詳細の展開オーバーレイを追加"),
            L("新增课程重叠支持", "Add support for overlapping courses", "新增課程重疊支援", "新增課程重疊支援", "授業の重複表示に対応"),
            L("今日助手支持横滑查看重叠课", "Swipe horizontally in Today Assistant to view overlapping courses", "今日助理支援橫滑查看重疊課程", "今日助理支援橫滑查看重疊課程", "Today アシスタントで重複授業を横スワイプして確認できます"),
            L("新增可选云端 MCP 扩展与隐私设置", "Add optional cloud MCP extensions and privacy settings", "新增可選雲端 MCP 擴充與隱私設定", "新增可選雲端 MCP 擴充同私隱設定", "任意で有効化できるクラウド MCP 拡張とプライバシー設定を追加"),
            L("新增应用商店更新入口", "Add an app store update entry", "新增應用程式商店更新入口", "新增應用程式商店更新入口", "アプリストアへの更新導線を追加"),
            L("重写上课勿扰状态机，提升稳定性", "Rewrite the in-class Do Not Disturb state machine for better stability", "重寫上課勿擾狀態機，提升穩定性", "重寫上課勿擾狀態機，提升穩定性", "授業中のおやすみモードの状態管理を作り直し、安定性を向上"),
            L("全新欢迎页，优化部分文案", "Redesign the welcome page and refine some copy", "全新歡迎頁，最佳化部分文案", "全新歡迎頁，優化部分文案", "ウェルカムページを刷新し、一部の文言を見直しました"),
            L("新增顶栏标题点击跳转与横滑切换主页面", "Add title taps to jump and horizontal swipes to switch main pages", "新增頂欄標題點擊跳轉與橫滑切換主頁面", "新增頂欄標題點擊跳轉同橫滑切換主頁面", "上部バーのタイトルタップで移動、横スワイプでメインページを切り替えられるようにしました"),
            L("设置按钮接入 Morph 连贯动画", "Connect the Settings button to the shared-element Morph animation", "設定按鈕接入 Morph 連貫動畫", "設定按鈕接入 Morph 連貫動畫", "設定ボタンを Morph 連続アニメーションに対応"),
            L("优化时间轴 24 小时恒显，打开即定位「现在」", "Keep the timeline at a full 24-hour view and center on \"now\" when opened", "最佳化時間軸 24 小時恆顯，開啟即定位「現在」", "優化時間軸 24 小時恆顯，開啟即定位「現在」", "タイムラインを常時 24 時間表示にし、開いた時点で「現在」を中央に表示します"),
            L("重写课程提醒页 UI，更简洁易懂", "Rewrite the course reminder page UI to be simpler and clearer", "重寫課程提醒頁 UI，更簡潔易懂", "重寫課程提醒頁 UI，更簡潔易明", "授業リマインダーページの UI を作り直し、よりシンプルで分かりやすくしました"),
            L("新增更多语言适配", "Add support for more languages", "新增更多語言支援", "新增更多語言支援", "対応言語を追加しました"),
            L("优化应用材质档位下拉菜单", "Improve the app material tier dropdown menu", "最佳化應用程式材質檔位下拉選單", "優化應用程式材質檔位下拉選單", "アプリのマテリアル等級ドロップダウンを改善"),
            L("优化各页滚动材质显示稳定性", "Improve the stability of scroll-based material effects across pages", "最佳化各頁捲動材質顯示穩定性", "優化各頁捲動材質顯示穩定性", "各ページのスクロールに連動するマテリアル表示の安定性を改善"),
            L("今日页时间轴 UI 重构，更高效", "Refactor the Today page timeline UI for better efficiency", "今日頁時間軸 UI 重構，更高效", "今日頁時間軸 UI 重構，更高效", "今日ページのタイムライン UI を再構築し、効率を向上"),
            L("优化今日助手与每日语录文案", "Refine copy for Today Assistant and the daily quote", "最佳化今日助理與每日語錄文案", "優化今日助理與每日語錄文案", "Today アシスタントと毎日の言葉の文言を見直しました"),
            L("优化应用整体性能与流畅性", "Improve overall app performance and smoothness", "最佳化應用程式整體效能與流暢度", "優化應用程式整體效能同流暢度", "アプリ全体のパフォーマンスと滑らかさを改善"),
            L("优化页面转场动画的流畅性", "Improve the smoothness of page transition animations", "最佳化頁面轉場動畫的流暢度", "優化頁面轉場動畫的流暢度", "ページ遷移アニメーションの滑らかさを改善"),
            L("Rust 重构像素算子与 AI 信封加密", "Rebuild pixel operators and AI envelope encryption in Rust", "Rust 重構像素運算子與 AI 信封加密", "Rust 重構像素運算子同 AI 信封加密", "ピクセル演算と AI エンベロープ暗号を Rust で再構築"),
            L("优化鸿蒙端接入 NexioUI 与材质", "Improve HarmonyOS integration with NexioUI and materials", "最佳化鴻蒙端接入 NexioUI 與材質", "優化鴻蒙端接入 NexioUI 同材質", "HarmonyOS 版の NexioUI とマテリアル連携を改善"),
            L("优化小米超级岛通知的稳定性", "Improve the stability of Xiaomi HyperOS Super Island notifications", "最佳化小米超級島通知的穩定性", "優化小米超級島通知的穩定性", "Xiaomi スーパーアイランド通知の安定性を改善"),
            L("优化连底弹窗视觉效果", "Improve the visuals of bottom-anchored dialogs", "優化連底彈窗視覺效果", "優化連底彈窗視覺效果", "画面下部に繋がるポップアップの見た目を改善"),
            L("更新设置索引，搜索更精确", "Refresh the settings index for more precise search", "更新設定索引，搜尋更精確", "更新設定索引，搜尋更精確", "設定のインデックスを更新し、検索精度を向上"),
            L("重新设计今日页交互与界面", "Redesign the Today page interaction and interface", "重新設計今日頁互動與介面", "重新設計今日頁互動同介面", "今日ページの操作とインターフェースを再設計"),
            L("修复 3D 翻转动画中断空帧异常", "Fix empty frames when 3D flip animations are interrupted", "修復 3D 翻轉動畫中斷空幀異常", "修復 3D 翻轉動畫中斷空幀異常", "3D フリップアニメーション中断時の空フレームを修正"),
            L("修复低版本 Android 欢迎页崩溃", "Fix welcome page crashes on older Android versions", "修復低版本 Android 歡迎頁崩潰", "修復低版本 Android 歡迎頁崩潰", "古い Android でウェルカムページがクラッシュする問題を修正"),
            L("修复课程编辑页周次锁死 20 周", "Fix the course editor locking week selection to 20 weeks", "修復課程編輯頁週次鎖死 20 週", "修復課程編輯頁週次鎖死 20 週", "授業編集画面で週数が 20 週に固定される問題を修正"),
            L("修复列表开关点击失效", "Fix unresponsive switches in lists", "修復清單開關點擊失效", "修復清單開關點擊失效", "リスト内のスイッチがタップに反応しない問題を修正"),
            L("修复跨设备恢复掉回第 1 周", "Fix restores from another device falling back to week 1", "修復跨裝置恢復掉回第 1 週", "修復跨裝置恢復跌返第 1 週", "別デバイスからの復元後に第 1 週へ戻る問題を修正"),
            L("修复拾光格式导入后作息错乱", "Fix schedule mix-ups after importing Shiguang-format data", "修復拾光格式匯入後作息錯亂", "修復拾光格式導入後作息錯亂", "拾光形式のインポート後に時間割が崩れる問題を修正"),
            L("修复 Android 17+ 后台静音失效", "Fix background silent mode not working on Android 17+", "修復 Android 17+ 背景靜音失效", "修復 Android 17+ 背景靜音失效", "Android 17 以降でバックグラウンドのサイレントモードが効かない問題を修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.7.4-1122",
        date = "2026-11-22",
        changes = listOf(
            L("优化液态玻璃材质下的整体观感", "Improve the overall look of the Liquid Glass material", "最佳化液態玻璃材質下的整體觀感", "優化液態玻璃材質下的整體觀感", "Liquid Glass 素材使用時の全体的な見た目を改善"),
            L("优化外观设置页的调节体验", "Improve the tuning experience on the appearance settings page", "最佳化外觀設定頁的調節體驗", "優化外觀設定頁的調節體驗", "外観設定ページの調整操作を改善"),
            L("统一点按高光，各处触感一致", "Unify the press highlight across the app for consistent touch feedback", "統一點按高光，各處觸感一致", "統一點按高光，各處觸感一致", "タップ時のハイライトを統一し、どこでも同じ触覚フィードバックにしました"),
            L("优化备份历史的展开动画", "Improve the expand animation in backup history", "最佳化備份歷史的展開動畫", "優化備份歷史的展開動畫", "バックアップ履歴の展開アニメーションを改善"),
            L("优化返回手势与引导页的显示效果", "Improve back gesture handling and the onboarding page layout", "最佳化返回手勢與引導頁的顯示效果", "優化返回手勢與引導頁的顯示效果", "戻るジェスチャーと導入ページの表示を改善"),
            L("优化 AI 教务导入，平板端对话更顺手", "Improve AI academic import, with a smoother chat panel on tablets", "最佳化 AI 教務匯入，平板端對話更順手", "優化 AI 教務導入，平板端對話更順手", "AI による学務読み込みを最適化し、タブレットでのチャット操作をより快適に"),
            L("优化 AI 网页浏览体验", "Improve the AI web browsing experience", "最佳化 AI 網頁瀏覽體驗", "優化 AI 網頁瀏覽體驗", "AI によるウェブラウジング体験を改善"),
            L("优化开发进度的加载体验", "Improve loading in the development roadmap", "最佳化開發進度的載入體驗", "優化開發進度的載入體驗", "開発進捗ページの読み込み体験を改善"),
            L("修复时间轴模式不显示特殊课程", "Fix special courses not showing in timeline mode", "修復時間軸模式不顯示特殊課程", "修復時間軸模式不顯示特殊課程", "タイムラインモードで特別授業が表示されない問題を修正"),
            L("修复添加课程弹窗未跟随深浅色", "Fix the add-course dialog not following the light or dark theme", "修復新增課程彈窗未跟隨深淺色", "修復添加課程彈窗未跟隨深淺色", "授業追加ダイアログがライト／ダークテーマに追従しない問題を修正"),
            L("修复平板端弹窗背景显示异常", "Fix incorrect dialog backgrounds on tablets", "修復平板端彈窗背景顯示異常", "修復平板端彈窗背景顯示異常", "タブレット版でダイアログの背景がおかしく表示される問題を修正"),
            L("修复更新日志在平板端的排版", "Fix the changelog layout on tablets", "修復更新日誌在平板端的排版", "修復更新日誌在平板端的排版", "タブレット版での更新履歴のレイアウトを修正"),
            L("修复更新页残留的圆角裁切", "Fix leftover rounded clipping on the update page", "修復更新頁殘留的圓角裁切", "修復更新頁殘留的圓角裁切", "更新ページに残る角丸の切り抜きを修正"),
            L("修复液态玻璃底栏的显示异常", "Fix display glitches in the Liquid Glass bottom bar", "修復液態玻璃底欄的顯示異常", "修復液態玻璃底欄的顯示異常", "Liquid Glass ボトムバーの表示異常を修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.7.3-1120",
        date = "2026-11-20",
        changes = listOf(
            L("新增液态玻璃材质档位，底栏与滑块同步换新", "Add a Liquid Glass material tier with a matching bottom bar and sliders", "新增液態玻璃材質檔位，底欄與滑塊同步換新", "新增液態玻璃材質檔位，底欄與滑塊同步換新", "液体ガラス素材のレベルを追加し、下部バーとスライダーも一新"),
            L("新增对话式 AI 教务导入，导入脚本可保存到云端复用", "Add conversational AI academic import with cloud-saved, reusable scripts", "新增對話式 AI 教務匯入，匯入腳本可儲存到雲端複用", "新增對話式 AI 教務導入，導入腳本可保存到雲端複用", "対話型 AI 教務インポートを追加。インポートスクリプトをクラウドに保存して再利用可能"),
            L("新增本地 MCP 服务，可接入超级小爱", "Add a local MCP service that plugs into Super Xiao Ai", "新增本地 MCP 服務，可接入超級小愛", "新增本地 MCP 服務，可接入超級小愛", "Super Xiao Ai に接続できるローカル MCP サービスを追加"),
            L("AI 支持自带模型服务商与 API key，按会话计算次数", "Support your own model provider and API key, with per-session quota", "AI 支援自帶模型服務商與 API key，按會話計算次數", "AI 支持自帶模型服務商與 API key，按會話計算次數", "AI は独自のモデルプロバイダーと API キーに対応。利用回数はセッション単位で計算されます"),
            L("重写课表外观页，壁纸与玻璃调节更跟手", "Rewrite the timetable appearance page for more responsive wallpaper and glass tuning", "重寫課表外觀頁，桌布與玻璃調節更跟手", "重寫課表外觀頁，壁紙與玻璃調節更跟手", "時間割の外観ページを作り直し、壁紙とガラスの調整がより滑らかに"),
            L("优化切页与转场性能，降低每帧开销", "Improve page-turn and transition performance with lower per-frame cost", "最佳化切頁與轉場效能，降低每幀開銷", "優化切頁與轉場性能，降低每幀開銷", "ページ切り替えとトランジションの性能を改善し、1フレームあたりの負荷を低減"),
            L("优化课中岛：固定状态、倒计时，地点精简覆盖展开态", "Improve the in-class island with pinned state, countdown and shortened locations", "最佳化課中島：固定狀態、倒數計時，地點精簡覆蓋展開態", "優化課中島：固定狀態、倒數計時，地點精簡覆蓋展開態", "授業中アイランドを改善：固定表示、カウントダウン、展開時の場所表示を簡潔に"),
            L("优化天气页雨雪霜效果与整页流光", "Improve rain, snow and frost effects plus the flowing background on the weather page", "最佳化天氣頁雨雪霜效果與整頁流光", "優化天氣頁雨雪霜效果與整頁流光", "天気ページの雨・雪・霜の表現とページ全体の流れるような演出を改善"),
            L("教务索引接入 edu-ai-dock，与拾光索引合并展示", "Integrate edu-ai-dock and merge it with the Shiguang academic index", "教務索引接入 edu-ai-dock，與拾光索引合併展示", "教務索引接入 edu-ai-dock，與拾光索引合併展示", "学務インデックスを edu-ai-dock に接続し、拾光インデックスと統合して表示"),
            L("修复 AI 导入网页采色崩溃等问题", "Fix crashes when sampling colors from pages during AI import", "修復 AI 匯入網頁采色崩潰等問題", "修復 AI 導入網頁採色崩潰等問題", "AI 読み込み時のWebページからの色取得でクラッシュする問題などを修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.7.2-1116",
        date = "2026-11-16",
        changes = listOf(
            L("新增全新应用启动引导，引导页接管隐私政策同意", "Add a brand-new app onboarding flow that also takes over privacy consent", "新增全新應用啟動引導，引導頁接管隱私政策同意", "新增全新應用啟動引導，引導頁接管隱私政策同意", "全新的なアプリ起動ガイドを追加し、ガイド画面でプライバシーポリシーの同意も受け付けるようにしました"),
            L("更新应用隐私政策至 v2.0", "Update the privacy policy to v2.0", "更新應用隱私政策至 v2.0", "更新應用隱私政策至 v2.0", "アプリのプライバシーポリシーを v2.0 に更新"),
            L("优化课表卡片的地点与教师按剩余高度自动换行", "Improve the classroom and teacher lines on course cards so they wrap based on the remaining height", "最佳化課表卡片的地點與教師按剩餘高度自動換行", "優化課表卡片的地點與教師按剩餘高度自動換行", "時間割カードの教室・担当教員を残り高さに応じて自動折り返しするよう改善"),
            L("修复课前提醒的节次范围按上课时间窗判断", "Fix the period range of class reminders to follow the class time window", "修復課前提醒的節次範圍按上課時間窗判斷", "修復課前提醒的節次範圍按上課時間窗判斷", "授業前リマインダーの時限範囲を授業開始時刻の枠に基づいて判定するよう修正"),
            L("修复节次空区间导致的闪退", "Fix a crash caused by an empty period range", "修復節次空區間導致的閃退", "修復節次空區間導致的閃退", "時限の空範囲が原因でクラッシュする問題を修正"),
            L("修复部分手表连接超时，支持更多设备推送", "Fix connection timeouts on some watches and support more devices", "修復部分手錶連線超時，支援更多裝置推送", "修復部分手錶連接超時，支持更多設備推送", "一部のスマートウォッチで接続がタイムアウトする問題を修正し、より多くのデバイスへのプッシュに対応"),
            L("修复 iOS 冷启动未应用已保存的深色模式", "Fix iOS not applying the saved dark mode on cold launch", "修復 iOS 冷啟動未應用已儲存的深色模式", "修復 iOS 冷啟動未應用已保存的深色模式", "iOS でコールド起動時に保存済みのダークモードが適用されない問題を修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.7.1-1115",
        date = "2026-11-15",
        changes = listOf(
            L("新增今日页天气卡片隐藏开关", "Add a toggle to hide the weather card on the Today page", "新增今日頁天氣卡片隱藏開關", "新增今日頁天氣卡片隱藏開關", "今日ページの天気カードを非表示にするスイッチを追加"),
            L("新增上课提醒按节次范围过滤", "Add period-range filtering for class reminders", "新增上課提醒按節次範圍過濾", "新增上課提醒按節次範圍過濾", "授業リマインダーを時限範囲で絞り込めるようにしました"),
            L("新增学期课表预览页保存为固定比例图片", "Add saving the semester timetable preview as a fixed-ratio image", "新增學期課表預覽頁儲存為固定比例圖片", "新增學期課表預覽頁保存為固定比例圖片", "学期時間割のプレビュー画面を固定比率の画像として保存する機能を追加"),
            L("反馈与开发进度新增说明、官方回复展示优化", "Add descriptions to feedback and roadmap items, and improve official reply display", "反饋與開發進度新增說明、官方回覆展示最佳化", "反饋與開發進度新增說明、官方回覆展示優化", "フィードバックと開発進捗に説明を追加し、公式返信の表示を改善"),
            L("优化天气页昼夜变化的整页流光背景、半透明玻璃卡片，新增雨、雪、霜动态效果", "Improve the weather page with a full-page flowing background that follows day and night, half-transparent glass cards, and new rain, snow and frost effects", "最佳化天氣頁晝夜變化的整頁流光背景、半透明玻璃卡片，新增雨、雪、霜動態效果", "優化天氣頁晝夜變化的整頁流光背景、半透明玻璃卡片，新增雨、雪、霜動態效果", "天気ページの昼夜変化に合わせた全体の流れる背景と半透明のガラスカードを改善し、雨・雪・霜のアニメーション効果を追加"),
            L("优化时间轴视图可与课表视图独立", "Improve the timeline view so it can be switched independently from the timetable view", "最佳化時間軸檢視可與課表檢視獨立", "優化時間軸視圖可與課表視圖獨立", "タイムライン表示を時間割表示と独立して切り替えられるよう改善"),
            L("重做更新页版本卡视觉与动效", "Redesign the version card visuals and animations on the update page", "重做更新頁版本卡視覺與動效", "重做更新頁版本卡視覺與動效", "更新ページのバージョンカードの見た目とアニメーションを作り直しました"),
            L("重写页面形变与背景缩放动画", "Rewrite the page morph and background scale animations", "重寫頁面形變與背景縮放動畫", "重寫頁面形變與背景縮放動畫", "ページの変形アニメーションと背景の拡大縮小アニメーションを作り直しました"),
            L("优化课程表翻页与玻璃重绘性能", "Improve timetable page-turn and glass redraw performance", "最佳化課程表翻頁與玻璃重繪效能", "優化課程表翻頁與玻璃重繪性能", "時間割のページめくりとグラス再描画のパフォーマンスを改善"),
            L("优化课程卡片排版", "Improve course card layout", "最佳化課程卡片排版", "優化課程卡片排版", "授業カードのレイアウトを改善"),
            L("应用材质默认档位改为柔光玻璃", "Set the default app material tier to Soft Glass", "應用材質預設檔位改為柔光玻璃", "應用材質預設檔位改為柔光玻璃", "アプリのマテリアル初期設定をソフトガラスに変更"),
            L("优化本地备份，支持文件夹选择", "Improve local backup with folder selection", "最佳化本地備份，支援資料夾選擇", "優化本地備份，支持資料夾選擇", "ローカルバックアップを改善し、フォルダーの選択に対応"),
            L("恢复云端备份的入口移至 WebDAV 页", "Move the restore-from-cloud entry to the WebDAV page", "恢復雲端備份的入口移至 WebDAV 頁", "恢復雲端備份的入口移至 WebDAV 頁", "クラウドバックアップの復元入口を WebDAV ページに移動"),
            L("修复柔光玻璃卡片不跟随壁纸亮度调节", "Fix Soft Glass cards not following wallpaper brightness adjustments", "修復柔光玻璃卡片不跟隨桌布亮度調節", "修復柔光玻璃卡片不跟隨壁紙亮度調節", "ソフトガラスカードが壁紙の明るさに追従しない問題を修正"),
            L("修复切换深浅色主题时玻璃材质不跟随", "Fix glass material not updating when switching between light and dark themes", "修復切換深淺色主題時玻璃材質不跟隨", "修復切換深淺色主題時玻璃材質不跟隨", "ライトテーマとダークテーマの切り替え時にガラス素材が追従しない問題を修正"),
            L("修复部分 WebDAV 服务端解析失败", "Fix parsing failures on some WebDAV servers", "修復部分 WebDAV 服務端解析失敗", "修復部分 WebDAV 服務端解析失敗", "一部の WebDAV サーバーで解析に失敗する問題を修正"),
            L("修复长文本输入时光标跳动", "Fix the cursor jumping during long text input", "修復長文本輸入時游標跳動", "修復長文本輸入時游標跳動", "長文入力時にカーソルが飛ぶ問題を修正"),
            L("修复顶栏按钮材质回弹残留问题", "Fix lingering material rebound on top bar buttons", "修復頂欄按鈕材質回彈殘留問題", "修復頂欄按鈕材質回彈殘留問題", "上部バーのボタンでマテリアルの反発表示が残る問題を修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.7.0-1113",
        date = "2026-11-13",
        changes = listOf(
            L("应用视觉升级，全新柔光玻璃视效", "App-wide visual refresh with the all-new Soft Glass look", "應用視覺升級，全新柔光玻璃視效", "應用視覺升級，全新柔光玻璃視效", "アプリのビジュアルを刷新し、新しいソフトグロスガラス表現を導入"),
            L("新增设置页搜索，按分类快速找到设置项", "Add settings search to quickly find options by category", "新增設定頁搜尋，按分類快速找到設定項", "新增設定頁搜尋，按分類快速找到設定項", "設定ページに検索機能を追加。カテゴリ別に設定項目をすばやく見つけられます"),
            L("新增课表页顶栏天气与气象预警显示，新增天气详情页与短时降水图表", "Add weather and weather alerts to the timetable top bar, plus a weather details page with a short-term precipitation chart", "新增課表頁頂欄天氣與氣象預警顯示，新增天氣詳情頁與短時降水圖表", "新增課表頁頂欄天氣與氣象預警顯示，新增天氣詳情頁與短時降水圖表", "時間割ページの上部バーに天気と気象警報を表示。天気詳細ページと短時間降水チャートも追加"),
            L("新增应用内反馈与开发进度", "Add in-app feedback and a development roadmap", "新增應用內反饋與開發進度", "新增應用內反饋與開發進度", "アプリ内フィードバックと開発進捗を追加"),
            L("新增周视图网格线开关", "Add a grid line toggle for the week view", "新增週檢視網格線開關", "新增週視圖網格線開關", "週表示のグリッド線切り替えを追加"),
            L("新增大课间可设为 0 分钟", "Add support for setting the long break to 0 minutes", "新增大課間可設為 0 分鐘", "新增大課間可設為 0 分鐘", "長い休憩を 0 分に設定できるようにしました"),
            L("新增平板侧栏可收成顶部胶囊", "Add a tablet sidebar that collapses into a top capsule", "新增平板側欄可收成頂部膠囊", "新增平板側欄可收成頂部膠囊", "タブレットのサイドバーを上部のカプセルに折りたたむ機能を追加"),
            L("新增桌面小组件支持莫奈取色", "Add Monet color support for home screen widgets", "新增桌面小工具支援莫奈取色", "新增桌面小工具支持莫奈取色", "ホーム画面ウィジェットが Monet カラーに対応しました"),
            L("新增课程表当前上课高亮卡片", "Add a highlighted card for the course currently in progress", "新增課程表當前上課高亮卡片", "新增課程表當前上課高亮卡片", "現在授業中の科目をハイライトするカードを追加"),
            L("优化更新页界面设计与交互体验", "Improve the update page design and interaction", "最佳化更新頁介面設計與互動體驗", "優化更新頁介面設計與交互體驗", "更新ページのデザインと操作体験を改善"),
            L("优化 Pad 端动画与流畅度", "Improve animations and smoothness on tablets", "最佳化 Pad 端動畫與流暢度", "優化 Pad 端動畫與流暢度", "タブレット版のアニメーションと動作の滑らかさを改善"),
            L("优化节假日配置按课表保存，重构节假日与调休页交互与界面", "Improve holiday settings stored per timetable, and revamp the holiday and make-up day pages", "最佳化節假日配置按課表儲存，重構節假日與調休頁互動與介面", "優化節假日配置按課表保存，重構節假日與調休頁交互與介面", "祝日設定を時間割ごとに保存できるようにし、祝日・振替休日画面の操作とUIを刷新"),
            L("优化重构设置页界面与功能分布", "Revamp the settings page layout and feature grouping", "最佳化重構設定頁介面與功能分佈", "優化重構設定頁介面與功能分佈", "設定画面のUIと機能配置を刷新"),
            L("优化重新设计今日助手文案与视觉", "Redesign the Today assistant copy and visuals", "最佳化重新設計今日助手文案與視覺", "優化重新設計今日助手文案與視覺", "今日アシスタントの文言とデザインを刷新"),
            L("优化日历同步写入提醒，跟随课前提醒", "Improve calendar sync reminders to follow class reminders", "最佳化日曆同步寫入提醒，跟隨課前提醒", "優化日曆同步寫入提醒，跟隨課前提醒", "カレンダー同期時のリマインダー書き込みを改善し、授業前リマインダーに追従するように変更"),
            L("优化底栏滑块、快捷菜单与切页动画", "Improve the bottom bar slider, quick menu and page-turn animations", "最佳化底欄滑塊、快捷選單與切頁動畫", "優化底欄滑塊、快捷菜單與切頁動畫", "ボトムバーのスライダー、クイックメニュー、ページ切り替えアニメーションを改善"),
            L("优化天气页走势图与部分界面文案", "Improve the weather page chart and some interface copy", "最佳化天氣頁走勢圖與部分介面文案", "優化天氣頁走勢圖與部分介面文案", "天気ページの推移グラフと一部の画面文言を改善"),
            L("修复跨午夜课程导出 ICS 结束时间错误，自定义时间与教室教师丢失", "Fix the wrong ICS end time for courses crossing midnight, and missing custom time, classroom and teacher", "修復跨午夜課程匯出 ICS 結束時間錯誤，自訂時間與教室教師丟失", "修復跨午夜課程導出 ICS 結束時間錯誤，自訂時間與教室教師丟失", "深夜をまたぐ授業の ICS 終了時刻が誤る問題と、カスタム時間・教室・担当教員が失われる問題を修正"),
            L("修复单课表恢复时同名同时段课程互相覆盖", "Fix same-name, same-time courses overwriting each other when restoring a single timetable", "修復單課表恢復時同名同時段課程互相覆蓋", "修復單課表恢復時同名同時段課程互相覆蓋", "単一の時間割を復元する際、同名・同時限の授業が互いに上書きされる問題を修正"),
            L("修复 Pad 端部分页面显示异常与透视", "Fix display and perspective issues on some tablet pages", "修復 Pad 端部分頁面顯示異常與透視", "修復 Pad 端部分頁面顯示異常與透視", "タブレット版の一部ページで表示が崩れる問題と透けを修正"),
            L("修复部分连贯动画、弹窗与列表问题", "Fix issues with some shared-element animations, dialogs and lists", "修復部分連貫動畫、彈窗與列表問題", "修復部分連貫動畫、彈窗與列表問題", "一部の連続アニメーション・ダイアログ・リストの問題を修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.6.8-1103",
        date = "2026-11-03",
        changes = listOf(
            L("新增课表页与今日页的时间轴视图，可在课表外观里切换", "Add a timeline view for the timetable and Today pages, switchable in Appearance", "新增課表頁與今日頁的時間軸檢視，可在課表外觀裡切換", "新增課表頁與今日頁的時間軸視圖，可在課表外觀裡切換", "時間割画面と今日ページにタイムライン表示を追加し、時間割の外観設定で切り替えられます"),
            L("新增课程备注，可按周单独填写", "Add course notes, with per-week notes supported", "新增課程備註，可按週單獨填寫", "新增課程備註，可按週單獨填寫", "授業メモを追加し、週ごとに個別入力できるようにしました"),
            L("新增桌面小组件壁纸与自定义浮层，支持自定义字号与模糊", "Add widget wallpapers and a custom widget sheet with font size and blur controls", "新增桌面小工具桌布與自訂浮層，支援自訂字號與模糊", "新增桌面小工具壁紙與自訂浮層，支持自訂字號與模糊", "ホーム画面ウィジェットの壁紙とカスタムオーバーレイを追加し、文字サイズとぼかしのカスタマイズに対応"),
            L("新增「无材质」材质档，无模糊、折射", "Add a \"No material\" tier with no blur or refraction", "新增「無材質」材質檔，無模糊、折射", "新增「無材質」材質檔，無模糊、折射", "「マテリアルなし」の等級を追加。ぼかしや屈折はありません"),
            L("新增多语言支持，默认跟随系统，可切换中文 / English", "Add multi-language support: follows the system by default, switchable between Chinese and English", "新增多語言支援，預設跟隨系統，可切換中文 / English", "新增多語言支持，預設跟隨系統，可切換中文 / English", "多言語対応を追加。初期設定ではシステム言語に追随し、中国語 / English を切り替えられます"),
            L("新增导入同名课表时可覆盖，不必改名新建", "Add overwrite when importing a timetable with the same name, instead of renaming", "新增匯入同名課表時可覆蓋，不必改名新建", "新增導入同名課表時可覆蓋，不必改名新建", "同じ名前の時間割をインポートする際に上書きできるようにしました。名前を変えて新規作成する必要はありません"),
            L("新增导出页「同步到日历」，可把课表逐节课写入系统日历", "Add \"Sync to Calendar\" on the export page to write each class into the system calendar", "新增匯出頁「同步到日曆」，可把課表逐節課寫入系統日曆", "新增導出頁「同步到日曆」，可把課表逐節課寫入系統日曆", "書き出しページに「カレンダーと同期」を追加。時間割の授業を1つずつシステムカレンダーに書き込めます"),
            L("优化设置页改为独立二级页，更名为「设置」", "Move Settings to its own secondary page and rename it from \"Profile\" to \"Settings\"", "最佳化設定頁改為獨立二級頁，更名為「設定」", "優化設定頁改為獨立二級頁，更名為「設定」", "設定ページを独立したサブページに変更し、「設定」に改名しました"),
            L("优化底栏布局，加入融球动效", "Improve the bottom bar layout and add a metaball animation", "最佳化底欄佈局，加入融球動效", "優化底欄佈局，加入融球動效", "ボトムバーのレイアウトを改善し、メタボールアニメーションを追加"),
            L("优化今日助手卡排版", "Improve the Today assistant card layout", "最佳化今日助手卡排版", "優化今日助手卡排版", "今日アシスタントカードのレイアウトを改善"),
            L("优化部分页面底部按钮", "Improve the bottom buttons on some pages", "最佳化部分頁面底部按鈕", "優化部分頁面底部按鈕", "一部ページの下部ボタンを改善"),
            L("优化数据存储底层，读写更快、启动更稳", "Improve the storage layer for faster reads and writes and steadier startup", "最佳化資料儲存底層，讀寫更快、啟動更穩", "優化數據存儲底層，讀寫更快、啟動更穩", "データ保存の基盤を改善し、読み書きを高速化、起動を安定化"),
            L("优化冷启动，首帧直接是用户外观与壁纸", "Improve cold start so the first frame already shows your appearance and wallpaper", "最佳化冷啟動，首幀直接是使用者外觀與桌布", "優化冷啟動，首幀直接是用戶外觀與壁紙", "コールドスタートを改善し、最初のフレームからユーザーの外観と壁紙を表示"),
            L("优化界面文案与术语统一", "Improve wording and terminology consistency", "最佳化介面文案與術語統一", "優化介面文案與術語統一", "画面文言を見直し、用語を統一"),
            L("修复切换更新通道可能闪退", "Fix a possible crash when switching update channels", "修復切換更新通道可能閃退", "修復切換更新通道可能閃退", "更新チャンネルの切り替え時にクラッシュする可能性を修正"),
            L("修复编辑作息时误改到其他课表的作息", "Fix time scheme edits affecting another timetable's scheme", "修復編輯作息時誤改到其他課表的作息", "修復編輯作息時誤改到其他課表的作息", "時限設定を編集した際、別の時間割の時限設定まで変更される問題を修正"),
            L("修复备份恢复后仍残留已删除的课表", "Fix deleted timetables lingering after a backup restore", "修復備份恢復後仍殘留已刪除的課表", "修復備份恢復後仍殘留已刪除的課表", "バックアップ復元後に削除済みの時間割が残る問題を修正"),
            L("修复材质档切换后卡片模糊与折射不生效", "Fix card blur and refraction not applying after switching material tiers", "修復材質檔切換後卡片模糊與折射不生效", "修復材質檔切換後卡片模糊與折射不生效", "マテリアルの種類を切り替えた後、カードのぼかしと屈折が反映されない問題を修正"),
            L("修复缩放与外观页玻璃卡片错位", "Fix glass card misalignment on the scale and appearance pages", "修復縮放與外觀頁玻璃卡片錯位", "修復縮放與外觀頁玻璃卡片錯位", "拡大縮小・外観ページでガラスカードがずれる問題を修正"),
            L("修复低版本设备打开课表外观页黑屏", "Fix a black screen when opening Appearance on older Android versions", "修復低版本裝置開啟課表外觀頁黑屏", "修復低版本設備打開課表外觀頁黑屏", "Android の古いバージョンで時間割の外観ページを開くと黒画面になる問題を修正"),
            L("修复低版本设备连贯动画只显示上半截", "Fix shared-element transitions showing only the top half on older Android versions", "修復低版本裝置連貫動畫只顯示上半截", "修復低版本設備連貫動畫只顯示上半截", "古い Android バージョンで連続アニメーションの上半分しか表示されない問題を修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.6.7-1025",
        date = "2026-10-25",
        changes = listOf(
            L("新增自定义时间课程支持长按编辑与删除", "Custom-time courses: long-press to edit and delete", "新增自訂時間課程支援長按編輯與刪除", "新增自訂時間課程支持長按編輯與刪除", "任意時間の授業を長押しで編集・削除できるようにしました"),
            L("新增「今明课程」桌面小组件", "Add \"Today & Tomorrow\" home screen widget", "新增「今明課程」桌面小工具", "新增「今明課程」桌面小工具", "「今日・明日の授業」ホーム画面ウィジェットを追加"),
            L("新增全局文字变化模糊动效", "Add global text-change blur animation", "新增全域性文字變化模糊動效", "新增全局文字變化模糊動效", "テキスト変更時のぼかしアニメーションを全体に追加"),
            L("新增全局控件变化模糊动效", "Add global control-change blur animation", "新增全域性控制元件變化模糊動效", "新增全局控件變化模糊動效", "全体のコントロール変化にぼかしアニメーションを追加"),
            L("新增长按拖动课程支持跨周调课", "Add cross-week rescheduling via long-press drag", "新增長按拖動課程支援跨週調課", "新增長按拖動課程支持跨週調課", "授業を長押しドラッグして別の週へ振り替えられるようにしました"),
            L("新增课程提醒缩略态课程与地点精简", "Add condensed course and location in collapsed reminders", "新增課程提醒縮略態課程與地點精簡", "新增課程提醒縮略態課程與地點精簡", "授業リマインダーの折りたたみ表示で科目名と場所を簡潔に表示"),
            L("新增 WebDAV 自定义备份路径", "Add custom WebDAV backup path", "新增 WebDAV 自訂備份路徑", "新增 WebDAV 自訂備份路徑", "WebDAV のカスタムバックアップパスを追加"),
            L("新增手环整表推送逐日裁决", "Add per-day decision logic for band full-schedule push", "新增手環整表推送逐日裁決", "新增手環整表推送逐日裁決", "スマートバンドへの時間割一括送信で日ごとの判定を追加"),
            L("应用材质分级改版为材质选择", "Revamp app material tiers into a material picker", "應用材質分級改版為材質選擇", "應用材質分級改版為材質選擇", "アプリのマテリアル段階設定をマテリアル選択式に改めました"),
            L("优化课表星期行切换动画", "Improve weekday row switching animation", "最佳化課表星期行切換動畫", "優化課表星期行切換動畫", "時間割の曜日行の切り替えアニメーションを改善"),
            L("优化小组件页面及小组件UI", "Improve widget page and widget UI", "最佳化小工具頁面及小工具UI", "優化小工具頁面及小工具UI", "ウィジェット画面とウィジェットUIを改善"),
            L("优化翻页与调课跟手性", "Improve page-turn and reschedule responsiveness", "最佳化翻頁與調課跟手性", "優化翻頁與調課跟手性", "ページ送りと時間割変更の追従性を改善"),
            L("优化连贯动画预测性返回手感", "Improve predictive back feel of shared-element transitions", "最佳化連貫動畫預測性返回手感", "優化連貫動畫預測性返回手感", "連続アニメーションの予測型戻る操作の手触りを改善"),
            L("优化课表页渲染性能与功耗", "Improve timetable rendering performance and power draw", "最佳化課表頁渲染效能與功耗", "優化課表頁渲染性能與功耗", "時間割の描画性能と消費電力を改善"),
            L("优化玻璃材质与壁纸表现", "Improve glass material and wallpaper rendering", "最佳化玻璃材質與桌布表現", "優化玻璃材質與壁紙表現", "ガラス素材と壁紙の表示を改善"),
            L("修复部分机型页面显示不完整", "Fix pages cut off on some devices", "修復部分機型頁面顯示不完整", "修復部分機型頁面顯示不完整", "一部端末で画面が表示しきれない問題を修正"),
            L("修复课程弹窗收键盘与退出动画异常", "Fix keyboard dismiss and exit animation issues in the course dialog", "修復課程彈窗收鍵盤與退出動畫異常", "修復課程彈窗收鍵盤與退出動畫異常", "授業ダイアログでキーボードが閉じない・終了アニメーションが異常な問題を修正"),
            L("修复换周、跳周手势翻页异常", "Fix week-switch and week-jump gesture paging issues", "修復換週、跳週手勢翻頁異常", "修復換週、跳週手勢翻頁異常", "週切り替え・週ジャンプのジェスチャーでページめくりが異常になる問題を修正"),
            L("修复壁纸保存后分辨率低", "Fix low wallpaper resolution after saving", "修復桌布儲存後分辨率低", "修復壁紙保存後分辨率低", "壁紙保存後の解像度が低い問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.6.6-1017",
        date = "2026-10-17",
        changes = listOf(
            L("新增支持莫奈取色（Android 12+）", "Add Monet dynamic color (Android 12+)", "新增支援莫奈取色（Android 12+）", "新增支持莫奈取色（Android 12+）", "Monet ダイナミックカラーに対応（Android 12 以降）"),
            L("新增单色主题图标，桌面图标可跟随系统主题着色", "Add monochrome themed icons; home screen icons follow the system theme", "新增單色主題圖示，桌面圖示可跟隨系統主題著色", "新增單色主題圖標，桌面圖標可跟隨系統主題著色", "モノクロテーマアイコンを追加。ホーム画面アイコンがシステムテーマに合わせて色を変えられます"),
            L("优化部分连贯动画性能与动画表现", "Improve performance and quality of some shared-element transitions", "最佳化部分連貫動畫效能與動畫表現", "優化部分連貫動畫性能與動畫表現", "一部の連続アニメーションの性能と表現を改善"),
            L("优化课表页玻璃渲染链路，滑动更稳更省电", "Improve timetable glass rendering for steadier, more power-efficient scrolling", "最佳化課表頁玻璃渲染鏈路，滑動更穩更省電", "優化課表頁玻璃渲染鏈路，滑動更穩更省電", "時間割ページのグラス描画処理を改善し、スクロールをより安定させ、消費電力を抑えました"),
            L("优化课程管理页卡片排版，教师与地点信息更清晰", "Improve course management card layout; teacher and location info is clearer", "最佳化課程管理頁卡片排版，教師與地點資訊更清晰", "優化課程管理頁卡片排版，教師與地點資訊更清晰", "授業管理画面のカードレイアウトを改善し、担当教員と場所の情報をより見やすく"),
            L("优化教务导入页顶栏取色性能", "Improve top bar color extraction performance on the academic import page", "最佳化教務匯入頁頂欄取色效能", "優化教務導入頁頂欄取色性能", "学務インポートページのトップバー色抽出のパフォーマンスを改善"),
            L("优化底部悬浮间距，四处位置统一", "Unify bottom floating spacing across four spots", "最佳化底部懸浮間距，四處位置統一", "優化底部懸浮間距，四處位置統一", "下部のフローティング間隔を4箇所で統一"),
            L("优化底部弹窗滚动时的顶部遮罩", "Improve the top scrim while bottom sheets scroll", "最佳化底部彈窗滾動時的頂部遮罩", "優化底部彈窗滾動時的頂部遮罩", "ボトムシートスクロール時の上部マスクを改善"),
            L("优化连贯动画时长与预测性返回手感", "Improve shared-element transition timing and predictive back feel", "最佳化連貫動畫時長與預測性返回手感", "優化連貫動畫時長與預測性返回手感", "共通トランジションの時間と予測戻り操作の手触りを改善"),
            L("优化课程卡片点击反馈，去除点击水波纹", "Improve course card tap feedback and remove the tap ripple", "最佳化課程卡片點選反饋，去除點選水波紋", "優化課程卡片點擊反饋，去除點擊水波紋", "授業カードのタップフィードバックを改善し、タップ時の波紋を削除"),
            L("优化弹窗与转场圆角，跟随应用屏幕圆角", "Dialog and transition corner radii now follow the app screen corners", "最佳化彈窗與轉場圓角，跟隨應用螢幕圓角", "優化彈窗與轉場圓角，跟隨應用屏幕圓角", "ダイアログと画面遷移の角丸をアプリ画面の角丸に追従させました"),
            L("修复部分页面按压反馈与文字行高被主题覆盖", "Fix press feedback and text line height being overridden by the theme on some pages", "修復部分頁面按壓反饋與文字行高被主題覆蓋", "修復部分頁面按壓反饋與文字行高被主題覆蓋", "一部画面で押下フィードバックと文字行間がテーマに上書きされる問題を修正"),
            L("修复长按课程浮层与今日页卡片模糊偏浅", "Fix too-light blur on the long-press course overlay and Today page cards", "修復長按課程浮層與今日頁卡片模糊偏淺", "修復長按課程浮層與今日頁卡片模糊偏淺", "授業の長押しオーバーレイと今日ページのカードのぼかしが薄すぎる問題を修正"),
            L("修复二级页面返回后页面跳闪的问题", "Fix page flicker after returning from secondary pages", "修復二級頁面返回後頁面跳閃的問題", "修復二級頁面返回後頁面跳閃的問題", "サブ画面から戻った際に画面がチラつく問題を修正"),
            L("修复节次错位时本周课程被非本周课程覆盖", "Fix this week's courses being covered by other weeks' courses when periods are misaligned", "修復節次錯位時本週課程被非本週課程覆蓋", "修復節次錯位時本週課程被非本週課程覆蓋", "時限がずれた際に今週の授業が他週の授業に上書きされる問題を修正"),
            L("修复小窗模式下圆角不一致与底部悬浮贴底", "Fix inconsistent corner radii and bottom floating bar in freeform window mode", "修復小窗模式下圓角不一致與底部懸浮貼底", "修復小窗模式下圓角不一致與底部懸浮貼底", "小窓モードで角丸が揃わない・下部のフローティングバーが貼り付く問題を修正"),
            L("修复预测性返回开关需重启应用才生效", "Fix the predictive back toggle requiring an app restart to take effect", "修復預測性返回開關需重啟應用才生效", "修復預測性返回開關需重啟應用才生效", "予測戻るスイッチがアプリ再起動後にしか効かない問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.6.5-1015",
        date = "2026-10-15",
        changes = listOf(
            L("新增自定义课程时间支持跨午夜", "Add after-midnight support for custom course times", "新增自訂課程時間支援跨午夜", "新增自訂課程時間支持跨午夜", "カスタム授業時刻で日付をまたぐ設定に対応"),
            L("新增小部件任意位置点击都能打开应用并刷新", "Add tap-anywhere on widgets to open and refresh the app", "新增小工具任意位置點選都能開啟應用並重新整理", "新增小工具任意位置點擊都能打開應用並刷新", "ウィジェットのどこをタップしてもアプリが開き、更新されるようにしました"),
            L("新增课程提醒小组件支持横向缩放", "Add horizontal scaling for the course reminder widget", "新增課程提醒小工具支援橫向縮放", "新增課程提醒小工具支持橫向縮放", "授業リマインダーウィジェットの横方向スケーリングに対応"),
            L("优化主界面切页动画效果", "Improve the main page switch animation", "最佳化主介面切頁動畫效果", "優化主介面切頁動畫效果", "メイン画面のページ切り替えアニメーションを改善"),
            L("优化二级页面转场动画，更跟手且支持中途打断续播", "Improve secondary page transitions: more responsive and interruptible mid-flight", "最佳化二級頁面轉場動畫，更跟手且支援中途打斷續播", "優化二級頁面轉場動畫，更跟手且支持中途打斷續播", "サブページの遷移アニメーションを改善し、指の動きにより追従し、途中で中断して再開できるようにしました"),
            L("优化页面转场的黑幕与圆角表现，层级过渡更自然", "Improve transition scrim and corner radii for more natural depth changes", "最佳化頁面轉場的黑幕與圓角表現，層級過渡更自然", "優化頁面轉場的黑幕與圓角表現，層級過渡更自然", "ページ遷移時の暗幕と角丸の表現を改善し、階層の切り替わりをより自然にしました"),
            L("优化应用整体架构，重构为跨平台共享核心", "Rebuild the app architecture as a cross-platform shared core", "最佳化應用整體架構，重構為跨平台共享核心", "優化應用整體架構，重構為跨平台共享核心", "アプリ全体のアーキテクチャを見直し、クロスプラットフォーム共通コアに再構築"),
            L("优化非当前页面的绘制策略，降低待机功耗", "Improve off-screen page drawing to reduce idle power draw", "最佳化非當前頁面的繪製策略，降低待機功耗", "優化非當前頁面的繪製策略，降低待機功耗", "非表示ページの描画戦略を改善し、待機時の消費電力を削減"),
            L("优化关闭卡片折射时的课表性能", "Improve timetable performance with card refraction off", "最佳化關閉卡片折射時的課表效能", "優化關閉卡片折射時的課表性能", "カードの屈折演出をオフにした際の時間割パフォーマンスを改善"),
            L("优化节假日/调休编辑弹窗，改为底部弹出", "Move the holiday/adjustment editing dialog to a bottom sheet", "最佳化節假日/調休編輯彈窗，改為底部彈出", "優化節假日/調休編輯彈窗，改為底部彈出", "祝日・振替編集ダイアログを改善し、ボトムシート表示に変更"),
            L("优化顶栏回弹时的材质显示效果", "Improve material appearance during top bar overscroll", "最佳化頂欄回彈時的材質顯示效果", "優化頂欄回彈時的材質顯示效果", "トップバーの跳ね返り時のマテリアル表示を改善"),
            L("优化网络请求复用，教务导入更快更稳", "Improve network request reuse for faster, steadier academic import", "最佳化網路請求複用，教務匯入更快更穩", "優化網絡請求複用，教務導入更快更穩", "ネットワークリクエストの再利用を改善し、学務読み込みをより速く安定させました"),
            L("优化手环课表的假期与调休显示，与手机端保持一致", "Align band timetable holiday/adjustment display with the phone", "最佳化手環課表的假期與調休顯示，與手機端保持一致", "優化手環課表的假期與調休顯示，與手機端保持一致", "スマートバンドの時間割で祝日・振替の表示を改善し、スマートフォン版と統一"),
            L("优化手环推送，修改假期/调休后立即同步", "Improve band push to sync immediately after holiday/adjustment changes", "最佳化手環推送，修改假期/調休後立即同步", "優化手環推送，修改假期/調休後立即同步", "スマートバンドへの通知を改善し、休日・振替の変更後すぐに同期するように修正"),
            L("修复切换底部标签后周课表卡死、无法滑动", "Fix the weekly timetable freezing after switching bottom tabs", "修復切換底部標籤後週課表卡死、無法滑動", "修復切換底部標籤後週課表卡死、無法滑動", "下部タブの切り替え後に週時間割が固まり、スクロールできなくなる問題を修正"),
            L("修复上课勿扰开启后下课不自动恢复", "Fix in-class DND not auto-restoring after class", "修復上課勿擾開啟後下課不自動恢復", "修復上課勿擾開啟後下課不自動恢復", "授業中のおやすみモードをオンにした後、授業終了時に自動復旧しない問題を修正"),
            L("修复跨午夜课程的提醒时刻与课中倒计时显示异常", "Fix reminder times and in-class countdown for after-midnight courses", "修復跨午夜課程的提醒時刻與課中倒數計時顯示異常", "修復跨午夜課程的提醒時刻與課中倒數計時顯示異常", "深夜をまたぐ授業のリマインダー時刻と授業中カウントダウン表示の異常を修正"),
            L("修复部分学校教务导入页面只有文字、样式全无", "Fix the academic import page showing plain text without styles for some schools", "修復部分學校教務匯入頁面只有文字、樣式全無", "修復部分學校教務導入頁面只有文字、樣式全無", "一部の学校の学務システム読み込みページが文字のみでスタイルが反映されない問題を修正"),
            L("修复教务导入页面只显示左半边的问题", "Fix the academic import page showing only its left half", "修復教務匯入頁面只顯示左半邊的問題", "修復教務導入頁面只顯示左半邊的問題", "学務システムの読み込みページが左半分しか表示されない問題を修正"),
            L("修复旧版本备份、云端备份提示「无法恢复」", "Fix \"cannot restore\" prompts for legacy and cloud backups", "修復舊版本備份、雲端備份提示「無法恢復」", "修復舊版本備份、雲端備份提示「無法恢復」", "旧バージョンのバックアップやクラウドバックアップで「復元できません」と表示される問題を修正"),
            L("修复连贯动画下原课程卡片快照不显示", "Fix the original course card snapshot missing in shared-element transitions", "修復連貫動畫下原課程卡片快照不顯示", "修復連貫動畫下原課程卡片快照不顯示", "連続アニメーション時に元の授業カードのスナップショットが表示されない問題を修正"),
            L("修复部分情况长按课程浮层与调课落点错位", "Fix long-press overlay and drop target misalignment in some cases", "修復部分情況長按課程浮層與調課落點錯位", "修復部分情況長按課程浮層與調課落點錯位", "長押し時の授業オーバーレイと移動先がずれる場合がある問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.6.4-1008",
        date = "2026-10-08",
        changes = listOf(
            L("新增多作息方案，可设置某月某日起自动切换，支持从其他课表复制", "Add multiple time schemes with auto-switch from a set date and copying from other timetables", "新增多作息方案，可設定某月某日起自動切換，支援從其他課表複製", "新增多作息方案，可設定某月某日起自動切換，支持從其他課表複製", "複数の時間設定プランを追加。指定日からの自動切り替えや、他の時間割からのコピーに対応"),
            L("新增节假日数据源可切换，调休自动预填「上哪天的课」", "Add a switchable holiday data source; adjustments auto-fill which day's classes to follow", "新增節假日資料來源可切換，調休自動預填「上哪天的課」", "新增節假日數據源可切換，調休自動預填「上哪天的課」", "祝日データソースの切り替えに対応。振替授業では「どの日の授業か」を自動で入力します"),
            L("新增调休跟随绝对日期，切换课表后自动跟随对应日期的课", "Add absolute-date adjustments that auto-track the matching classes after switching timetables", "新增調休跟隨絕對日期，切換課表後自動跟隨對應日期的課", "新增調休跟隨絕對日期，切換課表後自動跟隨對應日期的課", "振替授業を絶対日付に追従するようにしました。時間割を切り替えても該当日付の授業を自動で追跡します"),
            L("新增放假与调休提醒，明天上不上课一眼看到", "Add holiday and adjustment reminders to see at a glance whether tomorrow has class", "新增放假與調休提醒，明天上不上課一眼看到", "新增放假與調休提醒，明天上不上課一眼看到", "休業・振替授業のリマインダーを追加し、翌日に授業があるかひと目で確認できます"),
            L("新增开学前一天的明日课程提醒", "Add a next-day course reminder for the day before term starts", "新增開學前一天的明日課程提醒", "新增開學前一天的明日課程提醒", "学期開始前日に翌日の授業を通知する機能を追加"),
            L("新增长按课程拖动课程时的跟手高光", "Add a touch-following highlight while long-press dragging courses", "新增長按課程拖動課程時的跟手高光", "新增長按課程拖動課程時的跟手高光", "授業を長押ししてドラッグする際、指に追従するハイライトを追加"),
            L("新增支持全局菜单滑动选择选项", "Add drag-to-select for global menu options", "新增支援全域性選單滑動選擇選項", "新增支持全局菜單滑動選擇選項", "グローバルメニューのオプションをドラッグで選択できるようにしました"),
            L("优化下拉菜单与弹窗组件，动画、回弹与跟手效果更统一", "Improve dropdown and dialog components with more unified animations, overscroll and touch feel", "最佳化下拉選單與彈窗元件，動畫、回彈與跟手效果更統一", "優化下拉菜單與彈窗組件，動畫、回彈與跟手效果更統一", "ドロップダウンとダイアログを改善し、アニメーション・跳ね返り・指への追従を統一"),
            L("优化顶部下拉菜单（课表切换 / 课表外观 / 跳转周数）的回弹与高光", "Improve overscroll and highlight of top dropdowns (timetable switch / appearance / week jump)", "最佳化頂部下拉選單（課表切換 / 課表外觀 / 跳轉週數）的回彈與高光", "優化頂部下拉菜單（課表切換 / 課表外觀 / 跳轉週數）的回彈與高光", "上部のドロップダウンメニュー（時間割切り替え／時間割の外観／週移動）のスクロール反発とハイライトを改善"),
            L("优化课程名排序，按中文拼音排，数字按大小排", "Improve course name sorting: by Chinese pinyin, numbers by value", "最佳化課程名排序，按中文拼音排，數字按大小排", "優化課程名排序，按中文拼音排，數字按大小排", "科目名の並び順を改善し、中国語のピンイン順、数字は数値順に並べるようにしました"),
            L("优化课表外观存储，不随全量备份导出", "Improve timetable appearance storage so it no longer exports with full backups", "最佳化課表外觀儲存，不隨全量備份匯出", "優化課表外觀存儲，不隨全量備份導出", "時間割の外観設定の保存方法を改善し、完全バックアップには含めないように変更"),
            L("优化课程管理与课程编辑页排序", "Improve sorting in course management and the course editor", "最佳化課程管理與課程編輯頁排序", "優化課程管理與課程編輯頁排序", "授業管理画面と授業編集画面の並び順を改善"),
            L("优化平板端主界面切页，更流畅", "Improve tablet main page switching for smoother motion", "最佳化平板端主介面切頁，更流暢", "優化平板端主介面切頁，更流暢", "タブレット版のメイン画面のページ切り替えをより滑らかに"),
            L("优化特殊课程添加与编辑流程", "Improve the special course add and edit flow", "最佳化特殊課程新增與編輯流程", "優化特殊課程添加與編輯流程", "特別授業の追加・編集フローを改善"),
            L("修复关闭大课间后课表时间不生效、节次整体错位", "Fix timetable times not applying and periods misaligning after disabling the long break", "修復關閉大課間後課表時間不生效、節次整體錯位", "修復關閉大課間後課表時間不生效、節次整體錯位", "長い休憩を無効にした後、時間割の時間が反映されず時限がずれる問題を修正"),
            L("修复调休列拖动课程动到了其他周、拖回原位置误报冲突", "Fix adjustment-column drags moving other weeks and false conflicts when dropping back", "修復調休列拖動課程動到了其他週、拖回原位置誤報衝突", "修復調休列拖動課程動到了其他週、拖回原位置誤報衝突", "振替列で授業をドラッグした際に別の週に移動してしまう問題と、元の位置に戻した際に誤って競合と報告される問題を修正"),
            L("修复冲突弹窗「覆盖」把课写到错误的星期与周次", "Fix the conflict dialog's \"Overwrite\" placing courses on the wrong weekday and week", "修復衝突彈窗「覆蓋」把課寫到錯誤的星期與週次", "修復衝突彈窗「覆蓋」把課寫到錯誤的星期與週次", "競合ダイアログの「上書き」で授業が間違った曜日・週に配置される問題を修正"),
            L("修复两节同名课程互相交换没有反应", "Fix swapping two same-named courses doing nothing", "修復兩節同名課程互相交換沒有反應", "修復兩節同名課程互相交換沒有反應", "同名の2つの授業を入れ替えても反応しない問題を修正"),
            L("修复课程卡片模糊半径默认值与设置项不一致", "Fix the course card blur radius default not matching its setting", "修復課程卡片模糊半徑預設值與設定項不一致", "修復課程卡片模糊半徑預設值與設定項不一致", "授業カードのぼかし半径の初期値が設定項目と一致しない問題を修正"),
            L("修复切换底部标签时顶栏主题瞬间变色", "Fix the top bar theme flashing when switching bottom tabs", "修復切換底部標籤時頂欄主題瞬間變色", "修復切換底部標籤時頂欄主題瞬間變色", "下部タブ切り替え時に上部バーのテーマが一瞬変わる問題を修正"),
            L("修复分享课表时缺少数据校验", "Fix missing data validation when sharing timetables", "修復分享課表時缺少資料校驗", "修復分享課表時缺少數據校驗", "時間割を共有する際のデータ検証が不足している問題を修正"),
            L("修复部分网页加载兼容性问题", "Fix web page loading compatibility issues", "修復部分網頁載入相容性問題", "修復部分網頁載入兼容性問題", "一部Webページの読み込み互換性問題を修正"),
            L("修复部分数据迁移后数据丢失的问题", "Fix data loss after some data migrations", "修復部分資料遷移後資料丟失的問題", "修復部分數據遷移後數據丟失的問題", "一部のデータ移行後にデータが失われる問題を修正"),
            L("修复部分设备上时间设置修改后保存不生效", "Fix time setting changes not saving on some devices", "修復部分裝置上時間設定修改後儲存不生效", "修復部分設備上時間設定修改後保存不生效", "一部の端末で時刻設定を変更しても保存されない問題を修正"),
            L("修复特殊课程可能存在的错位问题", "Fix possible misalignment of special courses", "修復特殊課程可能存在的錯位問題", "修復特殊課程可能存在的錯位問題", "特別授業がずれる可能性のある問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.6.3-1004",
        date = "2026-10-04",
        changes = listOf(
            L("新增小组件支持更多适应档位", "Add more widget scaling levels", "新增小工具支援更多適應檔位", "新增小工具支持更多適應檔位", "ウィジェットがより多くのサイズ調整段階に対応"),
            L("新增适配支持到安卓8.0", "Add support down to Android 8.0", "新增適配支援到安卓8.0", "新增適配支持到安卓8.0", "Android 8.0 以降に対応"),
            L("修复小组件显示异常", "Fix widget display issues", "修復小工具顯示異常", "修復小工具顯示異常", "ウィジェットの表示異常を修正"),
            L("修复部分UI界面显示异常", "Fix some UI display issues", "修復部分UI介面顯示異常", "修復部分UI介面顯示異常", "一部UI画面の表示不具合を修正"),
            L("修复更新时可能获取不到链接", "Fix update checks possibly failing to fetch the link", "修復更新時可能獲取不到連結", "修復更新時可能獲取不到鏈接", "更新時にリンクを取得できない場合がある問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.6.2-1003",
        date = "2026-10-03",
        changes = listOf(
            L("本次更新包含应用合规性优化", "This update includes app compliance improvements", "本次更新包含應用合規性最佳化", "本次更新包含應用合規性優化", "今回の更新にはアプリのコンプライアンス改善が含まれます"),
            L("优化更新安装包校验机制", "Improve update package verification", "最佳化更新安裝包校驗機制", "優化更新安裝包校驗機制", "更新パッケージの検証処理を改善"),
            L("修复应用部分已知问题", "Fix some known issues", "修復應用部分已知問題", "修復應用部分已知問題", "アプリの既知の問題を一部修正")
        )
    ),
    ChangelogEntry(
        version = "v1.6.1-1002",
        date = "2026-10-02",
        changes = listOf(
            L("新增Vela端能力支持（手环版App），来自PR提供者 @Alittlejelly", "Add Vela support for the band app, by @Alittlejelly", "新增Vela端能力支援（手環版App），來自PR提供者 @Alittlejelly", "新增Vela端能力支持（手環版App），來自PR提供者 @Alittlejelly", "Vela 対応（バンド版アプリ）の機能サポートを追加しました（PR 提供者：@Alittlejelly）"),
            L("新增支持添加教学周重组规则，来自PR提供者 @yulimfish", "Add teaching week rearrangement rules, by @yulimfish", "新增支援新增教學週重組規則，來自PR提供者 @yulimfish", "新增支持添加教學週重組規則，來自PR提供者 @yulimfish", "教授週の再編成ルールを追加できるようにしました（PR 提供：@yulimfish）"),
            L("新增支持节假日末期课程排除，来自PR提供者 @yulimfish", "Add excluding courses at the tail of holidays, by @yulimfish", "新增支援節假日末期課程排除，來自PR提供者 @yulimfish", "新增支持節假日末期課程排除，來自PR提供者 @yulimfish", "祝日期間の終わりにある授業を除外する機能を追加（PR提供：@yulimfish）"),
            L("新增假期开始/结束提醒，来自PR提供者 @yulimfish", "Add holiday start/end reminders, by @yulimfish", "新增假期開始/結束提醒，來自PR提供者 @yulimfish", "新增假期開始/結束提醒，來自PR提供者 @yulimfish", "休暇の開始・終了リマインダーを追加しました（PR 提供者：@yulimfish）"),
            L("底部导航栏支持自适应高度，来自PR提供者 @leset0ng", "Bottom navigation bar supports adaptive height, by @leset0ng", "底部導航欄支援自適應高度，來自PR提供者 @leset0ng", "底部導航欄支持自適應高度，來自PR提供者 @leset0ng", "下部ナビゲーションバーが高さの自動調整に対応（PR 提供：@leset0ng）"),
            L("重新设计Pad端布局，更简单易用", "Redesign the tablet layout for simpler use", "重新設計Pad端佈局，更簡單易用", "重新設計Pad端佈局，更簡單易用", "Pad のレイアウトを再設計し、よりシンプルで使いやすくしました"),
            L("重新设计切换课表功能，支持文件夹分类", "Redesign timetable switching with folder categories", "重新設計切換課表功能，支援資料夾分類", "重新設計切換課表功能，支持資料夾分類", "時間割の切り替え機能を再設計し、フォルダーによる分類に対応しました"),
            L("课表外观可切换页面预览编辑效果", "Timetable appearance can switch pages to preview the edit effect", "課表外觀可切換頁面預覽編輯效果", "課表外觀可切換頁面預覽編輯效果", "時間割の外観設定で画面を切り替えて編集結果をプレビューできます"),
            L("优化小组件显示效果，并支持拖动改变大小，感谢 @xiaomanjun233", "Improve widget appearance with drag-to-resize, thanks @xiaomanjun233", "最佳化小工具顯示效果，並支援拖動改變大小，感謝 @xiaomanjun233", "優化小工具顯示效果，並支持拖動改變大小，感謝 @xiaomanjun233", "ウィジェットの表示を改善し、ドラッグでのサイズ変更に対応。@xiaomanjun233 に感謝"),
            L("优化左右上下滑动页面手感", "Improve page sliding feel in all directions", "最佳化左右上下滑動頁面手感", "優化左右上下滑動頁面手感", "上下左右のページスワイプの手触りを改善"),
            L("优化实况通知样式，适配ColorOS", "Improve Live Notification styling and adapt to ColorOS", "最佳化實況通知樣式，適配ColorOS", "優化實況通知樣式，適配ColorOS", "ライブ通知のスタイルを改善し、ColorOS に対応"),
            L("优化上课勿扰状态对账逻辑", "Improve in-class DND state reconciliation", "最佳化上課勿擾狀態對賬邏輯", "優化上課勿擾狀態對賬邏輯", "授業中のおやすみモード状態の整合性チェック処理を改善"),
            L("优化切页与课程表页面流畅度", "Improve page switching and timetable smoothness", "最佳化切頁與課程表頁面流暢度", "優化切頁與課程表頁面流暢度", "ページ切り替えと時間割画面の動作を改善"),
            L("修复测试通知「上课勿扰」按钮不生效", "Fix the \"in-class DND\" button not working in test notifications", "修復測試通知「上課勿擾」按鈕不生效", "修復測試通知「上課勿擾」按鈕不生效", "テスト通知で「授業中のおやすみモード」ボタンが効かない問題を修正"),
            L("测试通知也支持上课自动开启勿扰", "Test notifications also support auto-enabling DND in class", "測試通知也支援上課自動開啟勿擾", "測試通知也支持上課自動開啟勿擾", "テスト通知でも授業中に自動でおやすみモードにできます"),
            L("修复未授予勿扰权限时静音档不生效", "Fix mute mode not working without the DND permission", "修復未授予勿擾權限時靜音檔不生效", "修復未授予勿擾權限時靜音檔不生效", "おやすみモードの権限がない場合にミュート設定が効かない問題を修正"),
            L("修复课程表页面，浮层错位、多指误触", "Fix timetable overlay misalignment and multi-touch misfires", "修復課程表頁面，浮層錯位、多指誤觸", "修復課程表頁面，浮層錯位、多指誤觸", "時間割ページでオーバーレイの位置ずれと複数指の誤操作を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.5.6-0924",
        date = "2026-09-24",
        changes = listOf(
            L("课中提醒文案支持自定义", "In-class reminder text is now customizable", "課中提醒文案支援自訂", "課中提醒文案支持自訂", "授業中のリマインダー文言をカスタマイズできるようにしました"),
            L("排班课表功能重新上线", "Shift timetable feature is back online", "排班課表功能重新上線", "排班課表功能重新上線", "シフト時間割機能が復活しました"),
            L("优化上课勿扰功能逻辑", "Improve in-class DND logic", "最佳化上課勿擾功能邏輯", "優化上課勿擾功能邏輯", "授業中のおやすみモードのロジックを改善"),
            L("重新设计捐赠支持页面", "Redesign the donation page", "重新設計捐贈支援頁面", "重新設計捐贈支持頁面", "寄付サポートページを再デザイン"),
            L("尝试优化课程提醒准时准点", "Improve course reminder punctuality", "嘗試最佳化課程提醒準時準點", "嘗試優化課程提醒準時準點", "授業リマインダーが時間どおりに届くよう改善"),
            L("修复部分已知问题", "Fix some known issues", "修復部分已知問題", "修復部分已知問題", "既知の問題をいくつか修正")
        )
    ),
    ChangelogEntry(
        version = "v1.5.5-0921",
        date = "2026-09-21",
        changes = listOf(
            L("修复部分已知问题", "Fix some known issues", "修復部分已知問題", "修復部分已知問題", "既知の問題をいくつか修正"),
            L("提升应用流畅度", "Improve app smoothness", "提升應用流暢度", "提升應用流暢度", "アプリの動作を高速化")
        )
    ),
    ChangelogEntry(
        version = "v1.5.4-0919",
        date = "2026-09-19",
        changes = listOf(
            L("优化更新下载逻辑，不重复跳转", "Improve update download logic with no duplicate redirects", "最佳化更新下載邏輯，不重複跳轉", "優化更新下載邏輯，不重複跳轉", "アップデートのダウンロード処理を改善し、重複遷移を防止"),
            L("修复部分教务导入问题", "Fix some academic import issues", "修復部分教務匯入問題", "修復部分教務導入問題", "学務システムの読み込みに関する一部の問題を修正"),
            L("修复预测性返回动画问题", "Fix predictive back animation issues", "修復預測性返回動畫問題", "修復預測性返回動畫問題", "予測戻りアニメーションの問題を修正"),
            L("修复横竖屏旋转时壁纸错位", "Fix wallpaper misalignment on orientation rotation", "修復橫豎屏旋轉時桌布錯位", "修復橫豎屏旋轉時壁紙錯位", "画面回転時に壁紙がズレる問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.5.3-0918",
        date = "2026-09-18",
        changes = listOf(
            L("新增课中提醒实时倒计时，并支持自定义", "Add a real-time in-class reminder countdown with customization", "新增課中提醒即時倒數計時，並支援自訂", "新增課中提醒實時倒數計時，並支持自訂", "授業中のリマインダーにリアルタイムのカウントダウンを追加し、カスタマイズにも対応"),
            L("新增息屏显示超级岛摘要内容", "Add Super Island summary on the always-on display", "新增全天候顯示超級島摘要內容", "新增全天候顯示超級島摘要內容", "常時表示（AOD）にスーパーアイランドの摘要を追加"),
            L("新增支持通过口令分享课表", "Add timetable sharing via passcode", "新增支援通過口令分享課表", "新增支持通過口令分享課表", "共有コードで時間割を共有できるようにしました"),
            L("新增支持全局预测性返回动画", "Add app-wide predictive back animation", "新增支援全域性預測性返回動畫", "新增支持全局預測性返回動畫", "アプリ全体で予測型戻るアニメーションに対応"),
            L("优化返回今日/今周按钮，更方便", "Improve the Back to Today/This Week buttons for convenience", "最佳化返回今日/今週按鈕，更方便", "優化返回今日/今週按鈕，更方便", "「今日へ戻る」「今週へ戻る」ボタンを使いやすく改善"),
            L("优化主页面间切换的动画，更流畅", "Improve main page switch animations for smoother motion", "最佳化主頁面間切換的動畫，更流暢", "優化主頁面間切換的動畫，更流暢", "メイン画面間の切り替えアニメーションを改善し、より滑らかに"),
            L("优化今日页UI，增强内容可读性", "Improve Today page UI and content readability", "最佳化今日頁UI，增強內容可讀性", "優化今日頁UI，增強內容可讀性", "今日ページのUIを改善し、内容の読みやすさを向上"),
            L("优化今日页格言文案与今日助手文案", "Improve Today page quote and assistant wording", "最佳化今日頁格言文案與今日助手文案", "優化今日頁格言文案與今日助手文案", "今日ページの格言と今日アシスタントの文言を改善"),
            L("优化拖拽调课课程示意遮罩的效果", "Improve the course preview overlay while drag-rescheduling", "最佳化拖拽調課課程示意遮罩的效果", "優化拖拽調課課程示意遮罩的效果", "ドラッグで授業を入れ替える際のプレビューオーバーレイを改善"),
            L("优化课程表页与今日页滑动手感", "Improve scrolling feel on the timetable and Today pages", "最佳化課程表頁與今日頁滑動手感", "優化課程表頁與今日頁滑動手感", "時間割ページと今日ページのスクロール感覚を改善"),
            L("修复今日页底部间距可能异常", "Fix possible bottom spacing issues on the Today page", "修復今日頁底部間距可能異常", "修復今日頁底部間距可能異常", "今日ページ下部の余白がおかしくなる可能性を修正"),
            L("修复课程表页底部间距可能异常", "Fix possible bottom spacing issues on the timetable page", "修復課程表頁底部間距可能異常", "修復課程表頁底部間距可能異常", "時間割ページ下部の余白が異常になる可能性を修正"),
            L("修复部分调课的动画落点异常", "Fix animation drop points for some reschedules", "修復部分調課的動畫落點異常", "修復部分調課的動畫落點異常", "一部の時間割変更におけるアニメーションの着地位置の異常を修正"),
            L("修复调课时落点可能示意错位", "Fix possible drop target misalignment while rescheduling", "修復調課時落點可能示意錯位", "修復調課時落點可能示意錯位", "振替授業の移動先表示がずれる可能性がある問題を修正"),
            L("修复调课日从网格添加课程周次错误", "Fix wrong weeks when adding courses from the grid on adjustment days", "修復調課日從網格新增課程週次錯誤", "修復調課日從網格添加課程週次錯誤", "振替授業の日にグリッドから授業を追加すると週次が正しく設定されない問題を修正"),
            L("修复调休页弹窗总是默认值的问题", "Fix adjustment page dialogs always showing default values", "修復調休頁彈窗總是預設值的問題", "修復調休頁彈窗總是預設值的問題", "振替休日ページのダイアログが常に初期値になる問題を修正"),
            L("修复部分页面切换深浅色后状态丢失", "Fix state loss after switching light/dark on some pages", "修復部分頁面切換深淺色後狀態丟失", "修復部分頁面切換深淺色後狀態丟失", "一部ページでライト／ダーク切り替え後に状態が失われる問題を修正"),
            L("修复课表外观页面部分参数无法保存", "Fix some timetable appearance parameters not saving", "修復課表外觀頁面部分引數無法儲存", "修復課表外觀頁面部分參數無法保存", "時間割外観画面の一部設定が保存されない問題を修正"),
            L("修复调课后星期行可能显示异常", "Fix possible weekday row glitches after rescheduling", "修復調課後星期行可能顯示異常", "修復調課後星期行可能顯示異常", "振替授業後に曜日行がおかしくなる可能性を修正"),
            L("修复今日页不显示调休课程的问题", "Fix the Today page not showing adjusted courses", "修復今日頁不顯示調休課程的問題", "修復今日頁不顯示調休課程的問題", "今日ページに振替授業が表示されない問題を修正"),
            L("修复滑动选择周次无法分段滑选", "Fix segmented range selection in the week slide picker", "修復滑動選擇週次無法分段滑選", "修復滑動選擇週次無法分段滑選", "週次スライダーで区間選択ができない問題を修正"),
            L("修复今日助手距离时长错误的问题", "Fix wrong time-until-class in the Today assistant", "修復今日助手距離時長錯誤的問題", "修復今日助手距離時長錯誤的問題", "今日アシスタントの授業までの時間表示が誤る問題を修正"),
            L("修复部分UI颜色显示异常的问题", "Fix some UI color issues", "修復部分UI顏色顯示異常的問題", "修復部分UI顏色顯示異常的問題", "一部の UI の色表示異常を修正"),
            L("修复Pad端小部件字体过大的问题", "Fix oversized widget fonts on tablets", "修復Pad端小工具字型過大的問題", "修復Pad端小工具字體過大的問題", "タブレット版ウィジェットのフォントが大きすぎる問題を修正"),
            L("修复关闭显示非本周课程部分日期仍显示", "Fix non-current-week courses still showing on some dates after disabling the option", "修復關閉顯示非本週課程部分日期仍顯示", "修復關閉顯示非本週課程部分日期仍顯示", "他の週の授業表示をオフにしても一部の日付に表示される問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.5.1-0913",
        date = "2026-09-13",
        changes = listOf(
            L("#1.5.0因存在数据被意外混淆，更新1.5.1后，会导致课表外观，课程时间/节数被重置！可提前备份课表，在1.5.1再还原#", "#1.5.0 data was accidentally scrambled: updating to 1.5.1 will reset timetable appearance and course times/periods! Back up your timetable in advance and restore it in 1.5.1#", "#1.5.0因存在資料被意外混淆，更新1.5.1後，會導致課表外觀，課程時間/節數被重置！可提前備份課表，在1.5.1再恢復#", "#1.5.0因存在數據被意外混淆，更新1.5.1後，會導致課表外觀，課程時間/節數被重置！可提前備份課表，在1.5.1再恢復#", "#1.5.0 でデータが意図せず混在したため、1.5.1 に更新すると時間割の外観・授業時間/時限数がリセットされます！事前に時間割をバックアップし、1.5.1 で復元してください#"),
            L("支持长按课程进行复制粘贴", "Support copy and paste via course long-press", "支援長按課程進行復制貼上", "支持長按課程進行復制貼上", "授業を長押ししてコピー＆ペーストできるようにしました"),
            L("支持滑动快速选择周次", "Support quick week selection by sliding", "支援滑動快速選擇週次", "支持滑動快速選擇週次", "スワイプで週次を素早く選択できるようにしました"),
            L("重构WebView页面，更美观", "Rebuild the WebView page with a nicer look", "重構WebView頁面，更美觀", "重構WebView頁面，更美觀", "WebView ページを再構築し、より見やすくしました"),
            L("重构页面顶部模糊为真·渐变模糊", "Rebuild the page top blur as true gradient blur", "重構頁面頂部模糊為真·漸變模糊", "重構頁面頂部模糊為真·漸變模糊", "画面上部のぼかしを真のグラデーションぼかしに刷新"),
            L("优化底部导航栏动画样式", "Improve bottom navigation bar animation styles", "最佳化底部導航欄動畫樣式", "優化底部導航欄動畫樣式", "下部ナビゲーションバーのアニメーションを改善"),
            L("优化课程详情页导向滚动动画", "Improve the guided scroll animation on the course detail page", "最佳化課程詳情頁導向滾動動畫", "優化課程詳情頁導向滾動動畫", "授業詳細ページのガイド付きスクロールアニメーションを改善"),
            L("修复课表外观无法保存居中方式", "Fix the alignment option not saving in timetable appearance", "修復課表外觀無法儲存居中方式", "修復課表外觀無法保存居中方式", "時間割の外観で中央配置の設定が保存されない問題を修正"),
            L("修复各种因空值导致的应用崩溃", "Fix various crashes caused by null values", "修復各種因空值導致的應用崩潰", "修復各種因空值導致的應用崩潰", "null 値などによるアプリのクラッシュを修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.5.0-0910",
        date = "2026-09-10",
        changes = listOf(
            L("#无缝丝滑，处处惊喜，细节更进#", "#Seamless and silky, surprises everywhere, finer details#", "#無縫絲滑，處處驚喜，細節更進#", "#無縫絲滑，處處驚喜，細節更進#", "#シームレスで滑らか、いたるところに驚き、細部もさらに進化#"),
            L("新增添加按钮根据页面显隐动画", "Add a show/hide animation for the add button per page", "新增新增按鈕根據頁面顯隱動畫", "新增添加按鈕根據頁面顯隱動畫", "追加ボタンの表示・非表示アニメーションをページごとに追加"),
            L("新增应用触感反馈开关", "Add an app haptic feedback toggle", "新增應用觸感反饋開關", "新增應用觸感反饋開關", "アプリの触覚フィードバック切り替えを追加"),
            L("特殊课程支持添加安排", "Special courses support adding arrangements", "特殊課程支援新增安排", "特殊課程支持添加安排", "特別な授業で予定の追加に対応"),
            L("上课静音升级上课勿扰，上课时自动开启静音/勿扰，支持上课自动开启或手动开启", "In-class mute upgraded to in-class DND: auto-enables mute/DND during class, either automatically or manually", "上課靜音升級上課勿擾，上課時自動開啟靜音/勿擾，支援上課自動開啟或手動開啟", "上課靜音升級上課勿擾，上課時自動開啟靜音/勿擾，支持上課自動開啟或手動開啟", "授業中のミュートを「授業中のおやすみモード」にアップグレード。授業中にミュート/おやすみモードを自動オンにし、自動・手動どちらにも対応"),
            L("更新应用图标，更精致、有质感", "Refresh the app icon for a more refined, textured look", "更新應用圖示，更精緻、有質感", "更新應用圖標，更精緻、有質素", "アプリアイコンを刷新し、より洗練された質感に"),
            L("捐赠支持升级为实时更新", "Donation support upgraded to real-time updates", "捐贈支援升級為即時更新", "捐贈支持升級為實時更新", "寄付によるサポートがリアルタイム更新にアップグレードされました"),
            L("重构课程提醒逻辑，提升稳定性", "Rebuild course reminder logic for better stability", "重構課程提醒邏輯，提升穩定性", "重構課程提醒邏輯，提升穩定性", "授業リマインダーのロジックを再構築し、安定性を向上"),
            L("更新设置新增beta版通道", "Add a beta channel to update settings", "更新設定新增beta版通道", "更新設定新增beta版通道", "更新設定に Beta チャンネルを追加"),
            L("自定义时间切换时跟随课程节次", "Custom times follow the course period when switching", "自訂時間切換時跟隨課程節次", "自訂時間切換時跟隨課程節次", "カスタム時刻は切り替え時に授業の時限に追従します"),
            L("周末无课自动跳转下周课表", "Auto-jump to next week's timetable when the weekend is free", "週末無課自動跳轉下週課表", "週末無課自動跳轉下週課表", "週末に授業がない場合、自動で翌週の時間割に移動"),
            L("AI文本导入支持增量导入", "AI text import supports incremental importing", "AI文本匯入支援增量匯入", "AI文本導入支持增量導入", "AI テキスト取り込みは差分追加に対応しています"),
            L("优化滚轮选择器选择逻辑", "Improve wheel picker selection logic", "最佳化滾輪選擇器選擇邏輯", "優化滾輪選擇器選擇邏輯", "ホイールピッカーの選択処理を改善"),
            L("课程详情页打开时定位选择周课程", "The course detail page locates the selected week's course on open", "課程詳情頁開啟時定位選擇週課程", "課程詳情頁打開時定位選擇週課程", "授業詳細ページを開いたとき、選択した週の授業に移動します"),
            L("优化天气获取失败时的提示", "Improve the prompt when weather fetching fails", "最佳化天氣獲取失敗時的提示", "優化天氣獲取失敗時的提示", "天気情報の取得失敗時のメッセージを改善"),
            L("优化课程详情弹窗内排序", "Improve ordering within the course detail dialog", "最佳化課程詳情彈窗內排序", "優化課程詳情彈窗內排序", "授業詳細ダイアログ内の並び順を改善"),
            L("优化添加页面弹出动效，更流畅", "Improve the add page pop-in animation for smoother motion", "最佳化新增頁面彈出動效，更流暢", "優化添加頁面彈出動效，更流暢", "追加ページのポップインアニメーションをより滑らかに"),
            L("优化课程表左右及上下滑动跟手性", "Improve timetable responsiveness for horizontal and vertical swipes", "最佳化課程表左右及上下滑動跟手性", "優化課程表左右及上下滑動跟手性", "時間割の横・縦スクロールの追従性を改善"),
            L("优化教务导入更新逻辑，更快更轻", "Improve academic import update logic for speed and lightness", "最佳化教務匯入更新邏輯，更快更輕", "優化教務導入更新邏輯，更快更輕", "教務インポートの更新ロジックを改善し、高速化・軽量化"),
            L("优化安装应用更新时的流程", "Improve the app update installation flow", "最佳化安裝應用更新時的流程", "優化安裝應用更新時的流程", "アプリ更新のインストール手順を改善"),
            L("修复课程时间可能被意外重置的问题", "Fix course times possibly being reset unexpectedly", "修復課程時間可能被意外重置的問題", "修復課程時間可能被意外重置的問題", "授業時間が意図せずリセットされる可能性がある問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.4.9-0905",
        date = "2026-09-05",
        changes = listOf(
            L("新增自定义选项：课程表默认主题，壁纸模糊开关，卡片折射自定义，卡片文字缩放比例自定义，显示地点开关，显示教师开关", "Add options: default timetable theme, wallpaper blur toggle, card refraction, card text scaling, show location and show teacher", "新增自訂選項：課程表預設主題，桌布模糊開關，卡片折射自訂，卡片文字縮放比例自訂，顯示地點開關，顯示教師開關", "新增自訂選項：課程表預設主題，壁紙模糊開關，卡片折射自訂，卡片文字縮放比例自訂，顯示地點開關，顯示教師開關", "カスタム項目を追加：時間割のデフォルトテーマ、壁紙ぼかしの切り替え、カード屈折のカスタマイズ、カード文字の拡大縮小、場所の表示、担当教員の表示"),
            L("优化添加页面弹出时可能出现的掉帧", "Reduce possible frame drops when the add page pops up", "最佳化新增頁面彈出時可能出現的掉幀", "優化添加頁面彈出時可能出現的掉幀", "追加ページ表示時に発生する可能性のあるフレーム落ちを改善"),
            L("修复教务导入可能无法导入开学时间", "Fix academic import possibly failing to import the term start date", "修復教務匯入可能無法匯入開學時間", "修復教務導入可能無法導入開學時間", "教務システムからの読み込みで学期開始日を取り込めない場合がある問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.4.8-0903",
        date = "2026-09-03",
        changes = listOf(
            L("精简重构课表外观功能，带来更丰富自定义选项，新增支持清除壁纸、新增支持选择文字颜色", "Streamline and rebuild timetable appearance with richer options: clear wallpaper and text color selection", "精簡重構課表外觀功能，帶來更豐富自訂選項，新增支援清除桌布、新增支援選擇文字顏色", "精簡重構課表外觀功能，帶來更豐富自訂選項，新增支持清除壁紙、新增支持選擇文字顏色", "時間割の外観機能を見直して再構築し、カスタマイズ選択肢を充実。壁紙の消去と文字色の選択にも対応しました"),
            L("新增支持设置特殊课程时间", "Add setting times for special courses", "新增支援設定特殊課程時間", "新增支持設定特殊課程時間", "特別授業の時刻を設定できるようにしました"),
            L("调休工作日不再自动获取假期", "Adjusted working days no longer auto-fetch holidays", "調休工作日不再自動獲取假期", "調休工作日不再自動獲取假期", "振替出勤日では休日情報を自動取得しないようにしました"),
            L("优化部分数据层逻辑", "Improve some data layer logic", "最佳化部分資料層邏輯", "優化部分數據層邏輯", "データ層の一部処理を改善"),
            L("优化小部件显示效果", "Improve widget appearance", "最佳化小工具顯示效果", "優化小工具顯示效果", "ウィジェットの表示を改善"),
            L("优化部分界面流畅度与性能", "Improve smoothness and performance on some screens", "最佳化部分介面流暢度與效能", "優化部分介面流暢度與性能", "一部画面の滑らかさとパフォーマンスを改善"),
            L("优化课程提醒稳定性", "Improve course reminder stability", "最佳化課程提醒穩定性", "優化課程提醒穩定性", "授業リマインダーの安定性を改善"),
            L("修复部分界面UI与颜色异常", "Fix UI and color issues on some screens", "修復部分介面UI與顏色異常", "修復部分介面UI與顏色異常", "一部の画面の UI と色の異常を修正"),
            L("修复教务导入无法导入开学时间", "Fix academic import failing to import the term start date", "修復教務匯入無法匯入開學時間", "修復教務導入無法導入開學時間", "学務インポートで学期開始日を取り込めない問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.4.6-0830",
        date = "2026-08-30",
        changes = listOf(
            L("新增课程表显示假期/调休课程状态", "Add holiday/adjustment course status on the timetable", "新增課程表顯示假期/調休課程狀態", "新增課程表顯示假期/調休課程狀態", "時間割に休日／振替授業のステータス表示を追加"),
            L("新增今日助手获取定位后自动存储", "Add auto-saving of location after the Today assistant fetches it", "新增今日助手獲取定位後自動儲存", "新增今日助手獲取定位後自動存儲", "今日アシスタントが位置情報を取得した後に自動保存する機能を追加"),
            L("优化今日助手提示内容，更生动合理", "Improve Today assistant tips to be livelier and more sensible", "最佳化今日助手提示內容，更生動合理", "優化今日助手提示內容，更生動合理", "今日アシスタントのヒントをより生き生きと自然な内容に改善"),
            L("修复添加自定义时间课程闪退的问题", "Fix crashes when adding custom-time courses", "修復新增自訂時間課程閃退的問題", "修復添加自訂時間課程閃退的問題", "カスタム時間の授業を追加するとクラッシュする問題を修正"),
            L("修复今日助手课程名称较长时显示异常", "Fix Today assistant display issues with long course names", "修復今日助手課程名稱較長時顯示異常", "修復今日助手課程名稱較長時顯示異常", "今日アシスタントで授業名が長い場合の表示異常を修正"),
            L("修复字体较大时小组件显示不全的问题", "Fix widget content clipping with larger fonts", "修復字型較大時小工具顯示不全的問題", "修復字體較大時小工具顯示不全的問題", "フォントサイズが大きい場合にウィジェットの表示が切れる問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.4.5-0828",
        date = "2026-08-28",
        changes = listOf(
            L("小部件新增Pad端版本，且小部件页改版", "Add tablet widget variants and revamp the widget page", "小工具新增Pad端版本，且小工具頁改版", "小工具新增Pad端版本，且小工具頁改版", "ウィジェットにタブレット版を追加し、ウィジェットページをリニューアル"),
            L("修复课程提醒始终不发送的问题", "Fix course reminders never sending", "修復課程提醒始終不傳送的問題", "修復課程提醒始終不發送的問題", "授業リマインダーが一切送信されない問題を修正"),
            L("修复课程位置异常导致倒计时错误的问题", "Fix wrong countdowns caused by odd course locations", "修復課程位置異常導致倒數計時錯誤的問題", "修復課程位置異常導致倒數計時錯誤的問題", "授業の位置情報が異常なためカウントダウンが正しくない問題を修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.4.4-0827",
        date = "2026-08-27",
        changes = listOf(
            L("合入 @九磅九万便士 pr，支持跳过节假日课程、假期调休补课功能", "Merge @九磅九万便士's PR: skip holiday courses and support holiday make-up classes", "合入 @九磅九萬便士 pr，支援跳過節假日課程、假期調休補課功能", "合入 @九磅九萬便士 pr，支持跳過節假日課程、假期調休補課功能", "@九磅九万便士 の PR をマージ：祝日の授業をスキップし、休日の振替授業に対応"),
            L("合入 @玖柒 pr，支持单节课展示教师/地点", "Merge @玖柒's PR: show teacher/location per course", "合入 @玖柒 pr，支援單節課展示教師/地點", "合入 @玖柒 pr，支持單節課展示教師/地點", "@玖柒 の PR をマージし、個別の授業で担当教員・場所を表示できるようにしました"),
            L("升级天气数据源，并可在「我的」-「应用个性化」中切换天气数据源", "Upgrade the weather data source, switchable in \"Me\" - \"Personalization\"", "升級天氣資料來源，並可在「我的」-「應用個性化」中切換天氣資料來源", "升級天氣數據源，並可在「我的」-「應用個性化」中切換天氣數據源", "天気データソースをアップグレード。「マイページ」-「アプリのカスタマイズ」で切り替え可能"),
            L("教务导入补齐缺失的上游仓库重要功能", "Academic import catches up on missing upstream features", "教務匯入補齊缺失的上游倉庫重要功能", "教務導入補齊缺失的上游倉庫重要功能", "教務システム読み込みで、上流リポジトリに不足していた重要機能を補完"),
            L("优化了应用个性化页面排版", "Improve the Personalization page layout", "優化了應用個性化頁面排版", "優化了應用個性化頁面排版", "アプリのパーソナライズ画面のレイアウトを改善"),
            L("修复课程提醒可能意外发送的问题", "Fix course reminders possibly firing unexpectedly", "修復課程提醒可能意外發送的問題", "修復課程提醒可能意外發送的問題", "授業リマインダーが意図せず送信される問題を修正"),
            L("修复周数没有正确简写的问题", "Fix week numbers not abbreviated correctly", "修復週數沒有正確簡寫的問題", "修復週數沒有正確簡寫的問題", "週数が正しく省略表示されない問題を修正"),
            L("修复教务导入搜索功能无法正确搜索的问题", "Fix the academic import search not working correctly", "修復教務匯入搜尋功能無法正確搜尋的問題", "修復教務導入搜尋功能無法正確搜尋的問題", "教務インポートの検索が正しく機能しない問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.4.3-0825",
        date = "2026-08-25",
        changes = listOf(
            L("新增支持后端公告能力", "Add backend announcement support", "新增支援後端公告能力", "新增支持後端公告能力", "バックエンドからのお知らせ機能に対応"),
            L("合入 @九磅九万便士 pr，支持超级岛光效，隐藏最近任务卡片", "Merge @九磅九万便士's PR: Super Island light effects and recents card hiding", "合入 @九磅九萬便士 pr，支援超級島光效，隱藏最近任務卡片", "合入 @九磅九萬便士 pr，支持超級島光效，隱藏最近任務卡片", "@九磅九万便士 の PR をマージ：スーパーアイランドの光効果、最近のタスクカードの非表示に対応"),
            L("新增支持自定义节次名称", "Add custom period names", "新增支援自訂節次名稱", "新增支持自訂節次名稱", "時限名のカスタムに対応しました"),
            L("优化课程卡片内容排版", "Improve course card content layout", "最佳化課程卡片內容排版", "優化課程卡片內容排版", "授業カードの内容レイアウトを改善"),
            L("优化部分组件视觉效果", "Improve visuals of some components", "最佳化部分元件視覺效果", "優化部分組件視覺效果", "一部のコンポーネントの表示効果を改善"),
            L("修复排班课表功能存在的各种异常", "Fix various shift timetable issues", "修復排班課表功能存在的各種異常", "修復排班課表功能存在的各種異常", "シフト時間割機能のさまざまな不具合を修正"),
            L("修复部分按钮圆角锯齿的问题", "Fix jagged corners on some buttons", "修復部分按鈕圓角鋸齒的問題", "修復部分按鈕圓角鋸齒的問題", "一部のボタンの角丸がギザギザになる問題を修正"),
            L("修复点击弹窗空白处会意外关闭的问题", "Fix dialogs closing unexpectedly when tapping blank areas", "修復點選彈窗空白處會意外關閉的問題", "修復點擊彈窗空白處會意外關閉的問題", "ダイアログの空白部分をタップして意図せず閉じる問題を修正"),
            L("修复部分弹窗内容/背景显示异常", "Fix content/background display issues in some dialogs", "修復部分彈窗內容/背景顯示異常", "修復部分彈窗內容/背景顯示異常", "一部ダイアログの内容・背景の表示不具合を修正"),
            L("修复自定义时间课程结束时间计算错误", "Fix wrong end time calculation for custom-time courses", "修復自訂時間課程結束時間計算錯誤", "修復自訂時間課程結束時間計算錯誤", "カスタム時間を設定した授業の終了時刻計算が誤る問題を修正"),
            L("修复自定义时间课程异常合并的问题", "Fix abnormal merging of custom-time courses", "修復自訂時間課程異常合併的問題", "修復自訂時間課程異常合併的問題", "カスタム時間の授業が意図せず結合される問題を修正"),
            L("修复教务导入学校列表更新失败的问题", "Fix school list update failures in academic import", "修復教務匯入學校列表更新失敗的問題", "修復教務導入學校列表更新失敗的問題", "教務システム読み込みで学校リストの更新に失敗する問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.4.1-0822",
        date = "2026-08-22",
        changes = listOf(
            L("新增支持课程自定义时间", "Add custom course times", "新增支援課程自訂時間", "新增支持課程自訂時間", "授業ごとのカスタム時刻に対応"),
            L("课程提醒功能全面进化，优化原生实况通知样式，支持上课静音，支持自定义缩略态显示内容，同时小米超级岛去除Shizuku硬性要求", "Course reminders overhauled: improved native Live Notification styling, in-class mute, customizable collapsed content, and no more mandatory Shizuku for Xiaomi Super Island", "課程提醒功能全面進化，最佳化原生實況通知樣式，支援上課靜音，支援自訂縮略態顯示內容，同時小米超級島去除Shizuku硬性要求", "課程提醒功能全面進化，優化原生實況通知樣式，支持上課靜音，支持自訂縮略態顯示內容，同時小米超級島去除Shizuku硬性要求", "授業リマインダーを大幅改善：ネイティブのライブ通知スタイルを改良し、授業中のミュート、折りたたみ表示内容のカスタマイズに対応。また、Xiaomi スーパーアイランドから Shizuku の必須要件を撤廃しました"),
            L("适配拾光教务导入仓库V2", "Adapt to the ShiGuang academic import repo V2", "適配拾光教務匯入倉庫V2", "適配拾光教務導入倉庫V2", "拾光教務読み込みリポジトリ V2 に対応"),
            L("优化部分界面深浅色效果与逻辑", "Improve light/dark styling and logic on some screens", "最佳化部分介面深淺色效果與邏輯", "優化部分介面深淺色效果與邏輯", "一部画面のライト／ダーク表示とロジックを改善"),
            L("修复下拉弹窗缩放中心错位的问题", "Fix off-center scaling of pull-down dialogs", "修復下拉彈窗縮放中心錯位的問題", "修復下拉彈窗縮放中心錯位的問題", "プルダウンダイアログの拡大縮小の中心がずれる問題を修正"),
            L("修复学期未开始，明日提醒仍发送的问题", "Fix tomorrow's reminder still firing before the term starts", "修復學期未開始，明日提醒仍傳送的問題", "修復學期未開始，明日提醒仍發送的問題", "学期開始前に翌日のリマインダーが送信される問題を修正"),
            L("修复更新学校列表时进度条丢失的问题", "Fix the progress bar disappearing when updating the school list", "修復更新學校列表時進度條丟失的問題", "修復更新學校列表時進度條丟失的問題", "学校リスト更新時にプログレスバーが消える問題を修正"),
            L("修复周次计算可能出错/显示异常的问题", "Fix possible week calculation errors and display glitches", "修復週次計算可能出錯/顯示異常的問題", "修復週次計算可能出錯/顯示異常的問題", "週番号の計算ミスや表示異常の可能性を修正"),
            L("修复今日页课程状态计算错误的问题", "Fix wrong course status calculations on the Today page", "修復今日頁課程狀態計算錯誤的問題", "修復今日頁課程狀態計算錯誤的問題", "今日ページの授業ステータス計算が誤る問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.4.0-0817",
        date = "2026-08-17",
        changes = listOf(
            L("应用风格彻底重构为HyperOS4风格", "App style fully rebuilt as HyperOS 4", "應用風格徹底重構為HyperOS4風格", "應用風格徹底重構為HyperOS4風格", "アプリのスタイルを HyperOS 4 風に全面的に作り直しました"),
            L("全新视觉体验，全局高级材质", "Brand-new visuals with advanced materials throughout", "全新視覺體驗，全域性高階材質", "全新視覺體驗，全局高級材質", "全く新しいビジュアル体験、全体に高級なマテリアルを採用"),
            L("Pad端全面焕新，更好用更易用", "Tablet experience fully refreshed for better usability", "Pad端全面煥新，更好用更易用", "Pad端全面煥新，更好用更易用", "タブレット版を全面リニューアル。より使いやすく"),
            L("今日页、课程表页将根据壁纸自动切换主题", "Today and timetable pages auto-switch themes based on the wallpaper", "今日頁、課程表頁將根據桌布自動切換主題", "今日頁、課程表頁將根據壁紙自動切換主題", "今日ページと時間割ページは壁紙に応じてテーマを自動切り替えします"),
            L("优化部分连贯动画、课程表页面的流畅度", "Improve smoothness of some shared-element transitions and the timetable page", "最佳化部分連貫動畫、課程表頁面的流暢度", "優化部分連貫動畫、課程表頁面的流暢度", "一部の連続アニメーションと時間割ページの滑らかさを改善"),
            L("修复ShortCut菜单溢出屏幕的问题", "Fix the shortcut menu overflowing the screen", "修復ShortCut選單溢位螢幕的問題", "修復ShortCut菜單溢出屏幕的問題", "ShortCut メニューが画面外に溢れる問題を修正"),
            L("修复切换外观后状态栏反色异常的问题", "Fix abnormal status bar color inversion after switching appearance", "修復切換外觀後狀態列反色異常的問題", "修復切換外觀後狀態欄反色異常的問題", "外観切り替え後にステータスバーの色が反転する問題を修正"),
            L("修复超级岛可能不稳定的问题", "Fix possible Super Island instability", "修復超級島可能不穩定的問題", "修復超級島可能不穩定的問題", "スーパーアイランドが不安定になる可能性がある問題を修正"),
            L("注意：旧搭配请手动重新设置壁纸，否则可能出现反色异常/主题异常等问题", "Note: for old setups, re-apply your wallpaper manually or you may see color inversion/theme issues", "注意：舊搭配請手動重新設定桌布，否則可能出現反色異常/主題異常等問題", "注意：舊搭配請手動重新設定壁紙，否則可能出現反色異常/主題異常等問題", "注意：以前の組み合わせでは壁紙を手動で再設定してください。色の反転やテーマの異常が発生する場合があります")
        )
    ),
    ChangelogEntry(
        version = "v1.3.8-0811",
        date = "2026-08-11",
        changes = listOf(
            L("优化课程表界面视觉效果", "Improve timetable page visuals", "最佳化課程表介面視覺效果", "優化課程表介面視覺效果", "時間割画面の見た目を改善"),
            L("优化课表外观设置逻辑", "Improve timetable appearance settings logic", "最佳化課表外觀設定邏輯", "優化課表外觀設定邏輯", "時間割の外観設定ロジックを改善"),
            L("支持长按课程快速调课", "Support quick rescheduling via course long-press", "支援長按課程快速調課", "支持長按課程快速調課", "授業を長押しして素早く振替できる機能に対応"),
            L("提示：在1.4.0版本后将不会再提供应用风格选择，将统一为类HyperOS4风格", "Note: after version 1.4.0 the app style picker will be removed; everything becomes HyperOS 4-like", "提示：在1.4.0版本後將不會再提供應用風格選擇，將統一為類HyperOS4風格", "提示：在1.4.0版本後將不會再提供應用風格選擇，將統一為類HyperOS4風格", "お知らせ：バージョン1.4.0以降はアプリのスタイル選択が廃止され、HyperOS 4 風のスタイルに統一されます")
        )
    ),
    ChangelogEntry(
        version = "v1.3.7-0806",
        date = "2026-08-06",
        changes = listOf(
            L("为Pad端进行适配", "Adapt for tablets", "為Pad端進行適配", "為Pad端進行適配", "タブレット端末に対応"),
            L("适配HyperOS无极窗口", "Adapt to HyperOS freeform windows", "適配HyperOS無極視窗", "適配HyperOS無極窗口", "HyperOS のフリーフォームウィンドウに対応"),
            L("新增今日页支持显示壁纸（可在「我的」-「应用个性化」中关闭）", "Today page can show the wallpaper (disable in \"Me\" - \"Personalization\")", "新增今日頁支援顯示桌布（可在「我的」-「應用個性化」中關閉）", "新增今日頁支持顯示壁紙（可在「我的」-「應用個性化」中關閉）", "今日ページで壁紙を表示できるようにしました（「マイページ」-「アプリのカスタマイズ」でオフにできます）"),
            L("课程管理支持长按卡片进行 [ 编辑 / 删除 ] ", "Course management: long-press a card to [ edit / delete ] ", "課程管理支援長按卡片進行 [ 編輯 / 刪除 ] ", "課程管理支持長按卡片進行 [ 編輯 / 刪除 ] ", "授業管理ではカードを長押しして [ 編集 / 削除 ] できます "),
            L("新增支持调节课程卡片内容对齐方式", "Add course card content alignment options", "新增支援調節課程卡片內容對齊方式", "新增支持調節課程卡片內容對齊方式", "授業カードの内容の整列方法を調整できるようにしました"),
            L("优化液态玻璃材质", "Improve the liquid glass material", "最佳化液態玻璃材質", "優化液態玻璃材質", "リキッドガラス素材を改善"),
            L("优化课程卡片可读性", "Improve course card readability", "最佳化課程卡片可讀性", "優化課程卡片可讀性", "授業カードの読みやすさを改善"),
        )
    ),
    ChangelogEntry(
        version = "v1.3.4-0801",
        date = "2026-08-01",
        changes = listOf(
            L("该版本注重于优化应用基础体验", "This release focuses on polishing the core experience", "該版本注重於最佳化應用基礎體驗", "該版本注重於優化應用基礎體驗", "このバージョンはアプリの基本的な体験の改善に焦点を当てています"),
            L("重构课程管理编辑页UI，并可快速添加删除/编辑课程，同时支持自动填充内容", "Rebuild the course editor UI with quick add/delete/edit and auto-fill support", "重構課程管理編輯頁UI，並可快速新增刪除/編輯課程，同時支援自動填充內容", "重構課程管理編輯頁UI，並可快速添加刪除/編輯課程，同時支持自動填充內容", "授業管理の編集ページ UI を作り直し、授業の追加・削除・編集をすばやく行えるようにしました。内容の自動入力にも対応しています"),
            L("优化应用视觉一致性", "Improve app visual consistency", "最佳化應用視覺一致性", "優化應用視覺一致性", "アプリの見た目の一貫性を改善"),
            L("优化应用部分界面UI", "Improve UI on some screens", "最佳化應用部分介面UI", "優化應用部分介面UI", "一部画面のUIを改善"),
            L("优化今日助手卡片显示内容", "Improve Today assistant card content", "最佳化今日助手卡片顯示內容", "優化今日助手卡片顯示內容", "今日のアシスタントカードの表示内容を改善"),
            L("优化应用选取壁纸时的逻辑", "Improve the wallpaper picking logic", "最佳化應用選取桌布時的邏輯", "優化應用選取壁紙時的邏輯", "壁紙選択時の処理を改善"),
            L("优化应用使用时的性能", "Improve performance during use", "最佳化應用使用時的效能", "優化應用使用時的性能", "アプリ使用中のパフォーマンスを改善"),
            L("优化组件动画/连贯动画的效果", "Improve widget animation and shared-element transition effects", "最佳化元件動畫/連貫動畫的效果", "優化組件動畫/連貫動畫的效果", "ウィジェットのアニメーションと連続アニメーションの表現を改善"),
            L("优化课程表页课程卡片显示效果", "Improve course card rendering on the timetable page", "最佳化課程表頁課程卡片顯示效果", "優化課程表頁課程卡片顯示效果", "時間割ページの授業カードの表示を改善"),
            L("优化课程表页部分判断逻辑显示", "Improve some conditional display logic on the timetable page", "最佳化課程表頁部分判斷邏輯顯示", "優化課程表頁部分判斷邏輯顯示", "時間割画面の一部の条件分岐表示を改善"),
            L("修复了一些已知问题", "Fix some known issues", "修復了一些已知問題", "修復了一些已知問題", "既知の問題をいくつか修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.3.2-0726",
        date = "2026-07-26",
        changes = listOf(
            L("课程管理编辑页支持快速删除课程", "The course editor supports quick course deletion", "課程管理編輯頁支援快速刪除課程", "課程管理編輯頁支持快速刪除課程", "授業管理の編集画面で素早く授業を削除できるようにしました"),
            L("适配支持安卓12", "Add support for Android 12", "適配支援安卓12", "適配支持安卓12", "Android 12 に対応しました"),
            L("优化ICS导入逻辑", "Improve ICS import logic", "最佳化ICS匯入邏輯", "優化ICS導入邏輯", "ICS 読み込み処理を改善"),
            L("优化导入导出功能", "Improve import/export features", "最佳化匯入匯出功能", "優化導入導出功能", "読み込み・書き出し機能を改善"),
            L("优化本地备份/云备份功能", "Improve local and cloud backup features", "最佳化本地備份/雲備份功能", "優化本地備份/雲備份功能", "ローカルバックアップ／クラウドバックアップ機能を改善"),
            L("优化编辑课程页UI", "Improve the course editor UI", "最佳化編輯課程頁UI", "優化編輯課程頁UI", "授業編集ページの UI を改善"),
            L("修复今日日期跳转弹窗问题", "Fix the today date jump dialog", "修復今日日期跳轉彈窗問題", "修復今日日期跳轉彈窗問題", "今日ページの日付ジャンプダイアログの問題を修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.3.1-0723",
        date = "2026-07-23",
        changes = listOf(
            L("优化今日页天气显示图标", "Improve the weather icon on the Today page", "最佳化今日頁天氣顯示圖示", "優化今日頁天氣顯示圖標", "今日ページの天気アイコンを改善"),
            L("优化应用部分界面流畅度", "Improve smoothness on some screens", "最佳化應用部分介面流暢度", "優化應用部分介面流暢度", "一部画面の動作を滑らかに改善"),
            L("适配Pad端显示效果", "Adapt display effects for tablets", "適配Pad端顯示效果", "適配Pad端顯示效果", "タブレット端末の表示に適応"),
            L("修复ICS导入/导出问题", "Fix ICS import/export issues", "修復ICS匯入/匯出問題", "修復ICS導入/導出問題", "ICS の読み込み・書き出しの問題を修正"),
            L("修复部分界面UI异常", "Fix some UI issues", "修復部分介面UI異常", "修復部分介面UI異常", "一部画面の UI 異常を修正"),
            L("修复部分连贯动画圆角异常", "Fix corner radius glitches in some shared-element transitions", "修復部分連貫動畫圓角異常", "修復部分連貫動畫圓角異常", "一部の連続アニメーションで角丸が崩れる問題を修正"),
            L("修复智能显示周末问题", "Fix smart weekend display", "修復智慧顯示週末問題", "修復智能顯示週末問題", "スマート表示の週末表示問題を修正"),
            L("修复课程节数与时间问题", "Fix course period count and time issues", "修復課程節數與時間問題", "修復課程節數與時間問題", "授業の時限数と時間に関する問題を修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.3.0-0722",
        date = "2026-07-22",
        changes = listOf(
            L("新增「课程节数与时间」页面，整合课程时间管理与课表节次功能，并支持保存时间配置，可在不同配置间快速切换", "Add a \"Course Periods & Times\" page combining time management and timetable periods, with savable configs for quick switching", "新增「課程節數與時間」頁面，整合課程時間管理與課表節次功能，並支援儲存時間配置，可在不同配置間快速切換", "新增「課程節數與時間」頁面，整合課程時間管理與課表節次功能，並支持保存時間配置，可在不同配置間快速切換", "「授業の時限と時刻」ページを追加。時刻管理と時間割の時限機能を統合し、時間設定の保存と設定間のクイック切り替えに対応"),
            L("「显示周末」升级为「智能显示周末」，开启后根据周课程智能显示周末", "\"Show Weekend\" upgraded to \"Smart Show Weekend\", showing weekends based on the week's courses", "「顯示週末」升級為「智慧顯示週末」，開啟後根據週課程智慧顯示週末", "「顯示週末」升級為「智能顯示週末」，開啟後根據週課程智能顯示週末", "「週末を表示」を「スマート週末表示」にアップグレード。オンにするとその週の授業状況に応じて週末を自動表示します"),
            L("新增「课程管理」页面，更方便统一管理课程，并可以点击课程进行编辑", "Add a \"Course Management\" page for centralized course management; tap a course to edit", "新增「課程管理」頁面，更方便統一管理課程，並可以點選課程進行編輯", "新增「課程管理」頁面，更方便統一管理課程，並可以點擊課程進行編輯", "「授業管理」画面を追加し、授業をまとめて管理しやすくしました。授業をタップして編集もできます"),
            L("新增「备份与迁移」页面，整合WebDAV云同步及课表导入/导出功能", "Add a \"Backup & Migration\" page combining WebDAV cloud sync and timetable import/export", "新增「備份與遷移」頁面，整合WebDAV雲同步及課表匯入/匯出功能", "新增「備份與遷移」頁面，整合WebDAV雲同步及課表導入/導出功能", "「バックアップと移行」ページを追加し、WebDAV クラウド同期と時間割の読み込み・書き出し機能を統合しました"),
            L("导出支持ICS日历格式、单独选择课表，并可自定义保存位置", "Export supports ICS calendar format, per-timetable selection and custom save locations", "匯出支援ICS日曆格式、單獨選擇課表，並可自訂儲存位置", "導出支持ICS日曆格式、單獨選擇課表，並可自訂保存位置", "書き出しは ICS カレンダー形式に対応し、時間割を個別に選択して保存先も指定できます"),
            L("新增本地备份功能，支持将课表数据备份至设备本地存储中", "Add local backup to save timetable data to device storage", "新增本地備份功能，支援將課表資料備份至裝置本地儲存中", "新增本地備份功能，支持將課表數據備份至設備本地存儲中", "ローカルバックアップ機能を追加。時間割データを端末のローカルストレージに保存できます"),
            L("今日页新增「今日助手」，智能显示课程提醒与当日信息", "Today page adds a \"Today Assistant\" with smart course reminders and daily info", "今日頁新增「今日助手」，智慧顯示課程提醒與當日資訊", "今日頁新增「今日助手」，智能顯示課程提醒與當日資訊", "今日ページに「今日アシスタント」を追加。授業のリマインダーと当日の情報をスマートに表示"),
            L("今日页新增左右滑动快速查看其他日期课程", "Today page adds horizontal swiping to quickly view other days' courses", "今日頁新增左右滑動快速檢視其他日期課程", "今日頁新增左右滑動快速查看其他日期課程", "今日ページで左右にスワイプすると、他の日の授業をすばやく確認できます"),
            L("新增今日课程/课程提醒标准版小部件", "Add standard Today courses and course reminder widgets", "新增今日課程/課程提醒標準版小工具", "新增今日課程/課程提醒標準版小工具", "今日の授業／授業リマインダーの標準ウィジェットを追加"),
            L("更新支持自定义选择下载源", "Updates support choosing a custom download source", "更新支援自訂選擇下載源", "更新支持自訂選擇下載源", "更新時にダウンロード元をカスタム選択できるようにしました"),
            L("课程表页当前课程节次新增高亮显示", "The current period is now highlighted on the timetable page", "課程表頁當前課程節次新增高亮顯示", "課程表頁當前課程節次新增高亮顯示", "時間割ページで現在の授業時限をハイライト表示するようにしました"),
            L("今日页新增跳转日期，可快速跳转日期", "Today page adds a date jump for quick navigation", "今日頁新增跳轉日期，可快速跳轉日期", "今日頁新增跳轉日期，可快速跳轉日期", "今日ページに日付ジャンプを追加。日付へすばやく移動できます"),
            L("为众多页面添加卡片入场退场动画", "Add card enter/exit animations to many pages", "為眾多頁面新增卡片入場退場動畫", "為眾多頁面添加卡片入場退場動畫", "多くの画面にカードの出入りアニメーションを追加"),
            L("优化应用防呆提示和防呆限制", "Improve foolproof prompts and guards", "最佳化應用防呆提示和防呆限制", "優化應用防呆提示和防呆限制", "誤操作を防ぐ通知と制限を改善"),
            L("优化部分界面UI效果与一致性", "Improve UI effects and consistency on some screens", "最佳化部分介面UI效果與一致性", "優化部分介面UI效果與一致性", "一部画面のUI表現と一貫性を改善"),
            L("优化底部弹窗效果，支持模糊效果", "Improve bottom sheets with blur support", "最佳化底部彈窗效果，支援模糊效果", "優化底部彈窗效果，支持模糊效果", "ボトムシートの表示を改善し、ぼかし効果に対応"),
            L("优化连贯动画的动画效果", "Improve shared-element transition effects", "最佳化連貫動畫的動畫效果", "優化連貫動畫的動畫效果", "連続したアニメーションの動きを改善"),
            L("优化部分动画的流畅度", "Improve smoothness of some animations", "最佳化部分動畫的流暢度", "優化部分動畫的流暢度", "一部のアニメーションの動作を改善"),
            L("优化部分课程表状态显示逻辑", "Improve some timetable status display logic", "最佳化部分課程表狀態顯示邏輯", "優化部分課程表狀態顯示邏輯", "時間割の一部のステータス表示ロジックを改善"),
            L("修复更新应用后仍提示更新的问题", "Fix the update prompt persisting after updating the app", "修復更新應用後仍提示更新的問題", "修復更新應用後仍提示更新的問題", "アプリを更新後も更新が促される問題を修正"),
            L("修复拾光JSON导入课程颜色分配异常", "Fix course color assignment in ShiGuang JSON import", "修復拾光JSON匯入課程顏色分配異常", "修復拾光JSON導入課程顏色分配異常", "拾光 JSON インポート時の授業色割り当て異常を修正"),
            L("修复添加卡片可能出现在课程卡片底部的问题", "Fix the add card possibly appearing at the bottom of course cards", "修復新增卡片可能出現在課程卡片底部的問題", "修復添加卡片可能出現在課程卡片底部的問題", "追加カードが授業カードの下部に表示されることがある問題を修正"),
        )
    ),
    ChangelogEntry(
        version = "v1.2.6-0716",
        date = "2026-07-16",
        changes = listOf(
            L("优化部分动画曲线", "Improve some animation curves", "最佳化部分動畫曲線", "優化部分動畫曲線", "一部のアニメーションカーブを改善"),
            L("修复重命名课表导致课表丢失的问题", "Fix timetable loss caused by renaming", "修復重新命名課表導致課表丟失的問題", "修復重命名課表導致課表丟失的問題", "時間割の名前変更で時間割が消える問題を修正"),
            L("修复关于应用页面无法全部展示的问题", "Fix About page content being cut off", "修復關於應用頁面無法全部展示的問題", "修復關於應用頁面無法全部展示的問題", "アプリ情報ページの内容がすべて表示されない問題を修正"),
            L("修复更新设置开关与实际不符的问题", "Fix the update toggle not matching the actual state", "修復更新設定開關與實際不符的問題", "修復更新設定開關與實際不符的問題", "更新設定のスイッチと実際の状態が一致しない問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.2.5-0715",
        date = "2026-07-15",
        changes = listOf(
            L("支持设置是否显示午休晚休分界线", "Add an option to show noon/evening break dividers", "支援設定是否顯示午休晚休分界線", "支持設定是否顯示午休晚休分界線", "昼休み・夕食休みの区切り線を表示するかどうか設定できます"),
            L("支持自定义调节壁纸亮度", "Support custom wallpaper brightness", "支援自訂調節桌布亮度", "支持自訂調節壁紙亮度", "壁紙の明るさを独自に調整可能"),
            L("重新设计关于应用页面", "Redesign the About page", "重新設計關於應用頁面", "重新設計關於應用頁面", "アプリについてページを再設計"),
            L("全面升级AI文本导入，更好用", "Fully upgrade AI text import for better usability", "全面升級AI文本匯入，更好用", "全面升級AI文本導入，更好用", "AI テキストインポートを全面的にアップグレードし、使いやすく"),
            L("新增今日课程2×2小部件", "Add a 2×2 Today courses widget", "新增今日課程2×2小工具", "新增今日課程2×2小工具", "今日の授業 2×2 ウィジェットを追加"),
            L("优化了部分设置使用逻辑", "Improve some settings logic", "優化了部分設定使用邏輯", "優化了部分設定使用邏輯", "一部の設定の動作ロジックを改善"),
            L("优化部分UI界面显示效果", "Improve some UI appearance", "最佳化部分UI介面顯示效果", "優化部分UI介面顯示效果", "一部 UI の表示効果を改善"),
            L("优化设置壁纸后课程卡片可读性", "Improve course card readability over wallpapers", "最佳化設定桌布後課程卡片可讀性", "優化設定壁紙後課程卡片可讀性", "壁紙を設定した際の授業カードの読みやすさを改善"),
            L("优化部分课程显示/周判断逻辑", "Improve some course display/week determination logic", "最佳化部分課程顯示/週判斷邏輯", "優化部分課程顯示/週判斷邏輯", "一部の授業表示・週判定処理を改善"),
            L("优化课程跨午晚休显示逻辑", "Improve display of courses spanning noon/evening breaks", "最佳化課程跨午晚休顯示邏輯", "優化課程跨午晚休顯示邏輯", "昼休みや夕食休みをまたぐ授業の表示処理を改善"),
            L("修复教务导入无法导入时间的问题", "Fix academic import failing to import times", "修復教務匯入無法匯入時間的問題", "修復教務導入無法導入時間的問題", "学務読み込みで時刻を取り込めない問題を修正"),
            L("修复添加课表后数据更新不及时的问题", "Fix stale data right after adding a timetable", "修復新增課表後資料更新不及時的問題", "修復添加課表後數據更新不及時的問題", "時間割追加後にデータがすぐ更新されない問題を修正"),
            L("修复删除当前课表导致的连环崩溃", "Fix a cascade crash from deleting the current timetable", "修復刪除當前課表導致的連環崩潰", "修復刪除當前課表導致的連環崩潰", "現在の時間割を削除すると連鎖的にクラッシュする問題を修正"),
            L("修复小部件页在HyperOS3风格显示异常", "Fix widget page display glitches in HyperOS 3 style", "修復小工具頁在HyperOS3風格顯示異常", "修復小工具頁在HyperOS3風格顯示異常", "HyperOS 3 スタイルでウィジェットページの表示が崩れる問題を修正"),
            L("修复部分界面显示异常问题", "Fix display issues on some screens", "修復部分介面顯示異常問題", "修復部分介面顯示異常問題", "一部画面の表示異常を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.2.2-0712",
        date = "2026-07-12",
        changes = listOf(
            L("重构云同步功能，改为手动上传下载模式", "Rebuild cloud sync as manual upload/download", "重構雲同步功能，改為手動上傳下載模式", "重構雲同步功能，改為手動上傳下載模式", "クラウド同期機能を作り直し、手動のアップロード・ダウンロード方式に変更"),
            L("修复排班课表详情异常占满全屏的问题", "Fix shift timetable details wrongly filling the whole screen", "修復排班課表詳情異常佔滿全屏的問題", "修復排班課表詳情異常佔滿全屏的問題", "シフト時間割の詳細画面が誤って全画面を占有する問題を修正"),
            L("修复关于页面信息缺失的问题", "Fix missing info on the About page", "修復關於頁面資訊缺失的問題", "修復關於頁面資訊缺失的問題", "アプリ情報ページで情報が欠落する問題を修正"),
            L("修复部分界面显示异常的问题", "Fix display issues on some screens", "修復部分介面顯示異常的問題", "修復部分介面顯示異常的問題", "一部画面の表示異常を修正"),
            L("修复教务系统导入无法使用的问题", "Fix the academic system import being unusable", "修復教務系統匯入無法使用的問題", "修復教務系統導入無法使用的問題", "教務システムからの読み込みが使えない問題を修正"),
            L("修复切换课表页面显示异常的问题", "Fix display issues on the timetable switch page", "修復切換課表頁面顯示異常的問題", "修復切換課表頁面顯示異常的問題", "時間割切り替えページの表示異常を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.2.0-0710",
        date = "2026-07-10",
        changes = listOf(
            L("新增课表外观自定义，支持自定义课程卡片透明度、模糊度、高度和圆角", "Add timetable appearance customization: card opacity, blur, height and corner radius", "新增課表外觀自訂，支援自訂課程卡片透明度、模糊度、高度和圓角", "新增課表外觀自訂，支持自訂課程卡片透明度、模糊度、高度和圓角", "時間割の外観カスタマイズを追加し、授業カードの不透明度・ぼかし・高さ・角丸を設定できるようにしました"),
            L("支持自定义背景图片", "Support custom background images", "支援自訂背景圖片", "支持自訂背景圖片", "背景画像のカスタムに対応"),
            L("支持应用风格选择，新增液态玻璃效果", "Add app style selection with a new liquid glass effect", "支援應用風格選擇，新增液態玻璃效果", "支持應用風格選擇，新增液態玻璃效果", "アプリスタイルの選択をサポートし、新しい液体ガラス効果を追加"),
            L("支持学期未开始和学期结束放假状态显示", "Support before-term and after-term holiday status display", "支援學期未開始和學期結束放假狀態顯示", "支持學期未開始和學期結束放假狀態顯示", "学期開始前と学期終了後の休業状態の表示に対応"),
            L("桌面小部件支持显示学期状态", "Home screen widgets show the term status", "桌面小工具支援顯示學期狀態", "桌面小工具支持顯示學期狀態", "ホーム画面のウィジェットで学期ステータスを表示"),
            L("为 Pad 端进行专属适配", "Dedicated adaptation for tablets", "為 Pad 端進行專屬適配", "為 Pad 端進行專屬適配", "Pad 向けの専用対応を追加"),
            L("重构应用代码结构，提高可维护性", "Rebuild the code structure for better maintainability", "重構應用程式碼結構，提高可維護性", "重構應用代碼結構，提高可維護性", "アプリのコード構造を再構築し、保守性を向上しました"),
            L("小米超级岛支持 business 参数", "Xiaomi Super Island supports the business parameter", "小米超級島支援 business 引數", "小米超級島支持 business 參數", "Xiaomi スーパーアイランドが business パラメータに対応"),
            L("修复小米超级岛通知重复发送的问题", "Fix duplicate Xiaomi Super Island notifications", "修復小米超級島通知重複傳送的問題", "修復小米超級島通知重複發送的問題", "Xiaomi スーパーアイランド通知が重複して送信される問題を修正"),
            L("修复 HyperOS 不显示小部件预览图的问题", "Fix HyperOS not showing widget preview images", "修復 HyperOS 不顯示小工具預覽圖的問題", "修復 HyperOS 不顯示小工具預覽圖的問題", "HyperOS でウィジェットのプレビュー画像が表示されない問題を修正"),
            L("修复退出排班模式后首页显示不正确的问题", "Fix incorrect home page display after exiting shift mode", "修復退出排班模式後首頁顯示不正確的問題", "修復退出排班模式後首頁顯示不正確的問題", "シフトモード終了後にホーム画面の表示が正しくならない問題を修正"),
            L("修复课程提醒页授权后提示仍然存在的问题", "Fix the permission prompt persisting on the course reminder page", "修復課程提醒頁授權後提示仍然存在的問題", "修復課程提醒頁授權後提示仍然存在的問題", "授業リマインダーページで許可後も案内が消えない問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.1.1-0704",
        date = "2026-07-04",
        changes = listOf(
            L("修复小米超级岛功能失效的问题", "Fix Xiaomi Super Island not working", "修復小米超級島功能失效的問題", "修復小米超級島功能失效的問題", "Xiaomi スーパーアイランドが機能しない問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v1.1.0-0704",
        date = "2026-07-04",
        changes = listOf(
            L("应用更名为 Nexio 课程表", "App renamed to Nexio Schedule", "應用更名為 Nexio 課程表", "應用更名為 Nexio 課程表", "アプリ名を Nexio 時間割に変更しました"),
            L("彻底重构课程提醒功能", "Fully rebuild the course reminder feature", "徹底重構課程提醒功能", "徹底重構課程提醒功能", "授業リマインダー機能を全面的に作り直しました"),
            L("课程提醒支持小米超级岛", "Course reminders support Xiaomi Super Island", "課程提醒支援小米超級島", "課程提醒支持小米超級島", "授業リマインダーが Xiaomi スーパーアイランドに対応"),
            L("小部件支持明日课程预告", "Widgets support tomorrow's course preview", "小工具支援明日課程預告", "小工具支持明日課程預告", "ウィジェットで翌日の授業をプレビューできます"),
            L("快捷设置时间支持自定义", "Quick settings times are customizable", "快捷設定時間支援自訂", "快捷設定時間支持自訂", "クイック設定の時刻をカスタマイズできます"),
            L("新增 WebDAV 云同步功能", "Add WebDAV cloud sync", "新增 WebDAV 雲同步功能", "新增 WebDAV 雲同步功能", "WebDAV クラウド同期機能を追加"),
            L("支持设置悬浮底栏", "Add a floating bottom bar setting", "支援設定懸浮底欄", "支持設定懸浮底欄", "フローティング下部バー設定を追加"),
            L("初步适配 Pad 端", "Initial tablet adaptation", "初步適配 Pad 端", "初步適配 Pad 端", "Pad 向けの初期対応を追加")
        )
    ),
    ChangelogEntry(
        version = "v1.0.0-0701",
        date = "2026-07-01",
        changes = listOf(
            L("新增教务系统导入功能", "Add academic system import", "新增教務系統匯入功能", "新增教務系統導入功能", "教務システムからのインポート機能を追加"),
            L("新增可选默认首页设置", "Add a default home page setting", "新增可選預設首頁設定", "新增可選預設首頁設定", "デフォルトのホームページ設定を追加"),
            L("新增深浅色可选跟随系统", "Add follow-system light/dark mode", "新增深淺色可選跟隨系統", "新增深淺色可選跟隨系統", "ライト／ダークテーマのシステム連動オプションを追加"),
            L("新增排班课表功能", "Add the shift timetable feature", "新增排班課表功能", "新增排班課表功能", "シフト時間割機能を追加"),
            L("支持应用内检查更新", "Support in-app update checks", "支援應用內檢查更新", "支持應用內檢查更新", "アプリ内での更新チェックに対応"),
            L("优化应用整体视觉效果", "Improve overall app visuals", "最佳化應用整體視覺效果", "優化應用整體視覺效果", "アプリ全体の見た目を改善"),
            L("优化多处 UI 表现", "Improve UI across many screens", "最佳化多處 UI 表現", "優化多處 UI 表現", "多数の画面で UI の表示を改善"),
            L("优化应用多处流畅度", "Improve smoothness in many places", "最佳化應用多處流暢度", "優化應用多處流暢度", "アプリ全体の動作を改善"),
            L("修复课程表可能的偏移问题", "Fix possible timetable offsets", "修復課程表可能的偏移問題", "修復課程表可能的偏移問題", "時間割の表示位置がずれる可能性を修正"),
            L("修复课程表可能的显示异常", "Fix possible timetable display issues", "修復課程表可能的顯示異常", "修復課程表可能的顯示異常", "時間割の表示異常が発生する可能性を修正")
        )
    ),
    ChangelogEntry(
        version = "v0.0.8-0628",
        date = "2026-06-28",
        changes = listOf(
            L("新增课程提醒功能，支持安卓原生实况通知", "Add course reminders with Android native Live Notifications", "新增課程提醒功能，支援安卓原生實況通知", "新增課程提醒功能，支持安卓原生實況通知", "授業リマインダー機能を追加し、Android のネイティブ Live Notifications に対応"),
            L("新增桌面小部件", "Add home screen widgets", "新增桌面小工具", "新增桌面小工具", "ホーム画面ウィジェットを追加"),
            L("优化应用部分交互触感", "Improve some interaction haptics", "最佳化應用部分互動觸感", "優化應用部分交互觸感", "一部の操作の触覚フィードバックを改善"),
            L("修复部分动画问题", "Fix some animation issues", "修復部分動畫問題", "修復部分動畫問題", "一部のアニメーションの問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v0.0.6-0621",
        date = "2026-06-21",
        changes = listOf(
            L("新增部分一镜到底动画效果", "Add some seamless one-take transition effects", "新增部分一鏡到底動畫效果", "新增部分一鏡到底動畫效果", "一部のシームレスな連続アニメーションを追加"),
            L("新增点击查看课程详情功能", "Add tap-to-view course details", "新增點選檢視課程詳情功能", "新增點擊查看課程詳情功能", "タップして授業の詳細を表示する機能を追加"),
            L("支持 ICS 文件导入课表", "Support importing timetables from ICS files", "支援 ICS 檔案匯入課表", "支持 ICS 檔案導入課表", "ICS ファイルからの時間割読み込みに対応"),
            L("圆角改用 kyant 库实现", "Corner radii are now implemented with the kyant library", "圓角改用 kyant 庫實現", "圓角改用 kyant 庫實現", "角丸を kyant ライブラリで実装するよう変更"),
            L("优化部分 UI 细节", "Polish some UI details", "最佳化部分 UI 細節", "優化部分 UI 細節", "一部の UI 詳細を改善"),
            L("优化部分界面流畅度", "Improve smoothness on some screens", "最佳化部分介面流暢度", "優化部分介面流暢度", "一部の画面の滑らかさを改善"),
            L("修复部分界面 UI 问题", "Fix some UI issues", "修復部分介面 UI 問題", "修復部分介面 UI 問題", "一部画面の UI の問題を修正"),
            L("修复部分功能逻辑问题", "Fix some functional logic issues", "修復部分功能邏輯問題", "修復部分功能邏輯問題", "一部の機能のロジック問題を修正")
        )
    ),
    ChangelogEntry(
        version = "v0.0.4-0616",
        date = "2026-06-16",
        changes = listOf(
            L("初版 Alpha 测试版发布", "First Alpha release", "初版 Alpha 測試版釋出", "初版 Alpha 測試版發佈", "初版 Alpha テスト版を公開"),
            L("基础功能完善，部分核心功能仍在开发中", "Basics are in place; some core features are still in development", "基礎功能完善，部分核心功能仍在開發中", "基礎功能完善，部分核心功能仍在開發中", "基本機能を整備しました。一部の主要機能はまだ開発中です")
        )
    )
)
