package com.haooz.chedule.i18n

import com.haooz.chedule.data.platform.FeedbackKind

/**
 * 应用内反馈与开发进度的全部文案。
 *
 * 状态标签优先用服务端下发的 `status_label`（未知状态也能显示中文），
 * 这里的本地映射只用在两处：`status_label` 缺失时的兜底、以及时间线条目
 * （服务端只给 `status` 原始 key）。
 */
object FeedbackStr {

    // ---- 页面标题 ----

    val title = L("应用内反馈", "In-App Feedback", "應用內反饋", "應用內反饋", "アプリ内フィードバック")
    val historyTitle = L("我的反馈", "My Feedback", "我的反饋", "我的反饋", "自分のフィードバック")
    val roadmapTitle = L("开发进度", "Development Progress", "開發進度", "開發進度", "開発進捗")

    // ---- 表单 ----

    val typeBug = L("Bug 反馈", "Bug report", "Bug 反饋", "Bug 反饋", "バグ報告")
    val typeFeature = L("功能建议", "Feature request", "功能建議", "功能建議", "機能のご提案")

    val titleLabel = L("标题（可选）", "Title (optional)", "標題（可選）", "標題（可選）", "タイトル（任意）")

    /**
     * 详情框的占位文案：直接给填写结构，比一句「具体内容」有用得多。
     * 多行原样显示在空输入框里，开始输入即隐藏（不留浮动 label，否则 4 行字会糊在框顶）。
     */
    val contentPlaceholder = L(
        "请详细描述您遇到的问题：\n" +
            "1. 打开了某个页面或功能\n" +
            "2. 执行某个操作遇到了什么问题\n" +
            "3. 其他附加描述",
        "Please describe the issue:\n" +
            "1. Which page or function you opened\n" +
            "2. What you did and what went wrong\n" +
            "3. Anything else worth mentioning",
            zhTw = "請詳細描述您遇到的問題：\n1. 開啟了某個頁面或功能\n2. 執行某個操作遇到了什麼問題\n3. 其他附加描述",
            zhHk = "請詳細描述您遇到的問題：\n1. 開啟了某個頁面或功能\n2. 執行某個操作遇到了什麼問題\n3. 其他附加描述",
            ja = "問題を詳しく記入してください：\n1. 開いたページや機能\n2. 行った操作と発生した問題\n3. その他補足したいこと"
    )
    val contentCounter = L("%d / %d", "%d / %d", "%d / %d", "%d / %d", "%d / %d")

    val emailLabel = L("邮箱（可选）", "Email (optional)", "郵箱（可選）", "郵箱（可選）", "メールアドレス（任意）")
    val emailInvalid = L("邮箱格式看起来不对", "That email doesn't look right", "郵箱格式看起來不對", "郵箱格式看起來不對", "メールアドレスの形式が正しくないようです")

    val submit = L("提交", "Submit", "提交", "提交", "送信")
    val submitting = L("提交中…", "Submitting…", "提交中…", "提交中…", "送信中…")
    val submitTooShort = L("再多写几个字吧（至少 5 个字）", "Please write a bit more (at least 5 characters)", "再多寫幾個字吧（至少 5 個字）", "再多寫幾個字吧（至少 5 個字）", "もう少し書いてください（5文字以上）")

    val successTitle = L("已收到你的反馈", "Feedback received", "已收到你的反饋", "已收到你的反饋", "フィードバックを受け取りました")
    val successBody = L("单号 %s", "ID %s", "單號 %s", "單號 %s", "番号 %s")
    val successHint = L("处理进展会同步到开发进度页", "Progress shows up on the roadmap page", "處理進展會同步到開發進度頁", "處理進展會同步到開發進度頁", "対応状況は開発進捗ページに反映されます")
    val writeAnother = L("再写一条", "Write another", "再寫一條", "再寫一條", "もう一件書く")
    val viewMine = L("查看我的反馈", "My feedback", "檢視我的反饋", "查看我的反饋", "自分のフィードバックを見る")
    val viewRoadmap = L("查看开发进度", "Development progress", "檢視開發進度", "查看開發進度", "開発進捗を見る")

    // ---- 删除 ----

    val delete = L("删除", "Delete", "刪除", "刪除", "削除")
    val deleteTitle = L("删除这条反馈？", "Delete this feedback?", "刪除這條反饋？", "刪除這條反饋？", "このフィードバックを削除してもよろしいですか？")
    val deleteBody = L("删除后不可恢复，开发进度里的这条也会一起移除。", "This cannot be undone and the roadmap entry will be removed too.", "刪除後不可恢復，開發進度裡的這條也會一起移除。", "刪除後不可恢復，開發進度裡的這條也會一起移除。", "削除すると元に戻せません。開発進捗のこの項目も一緒に削除されます。")
    val deleteFailed = L("删除失败", "Delete failed", "刪除失敗", "刪除失敗", "削除に失敗")

    // ---- 我的反馈 ----

    val writeFeedback = L("写反馈", "Write feedback", "撰寫意見", "提交意見", "フィードバックを書く")
    val historyEmpty = L("还没有提交过反馈", "No feedback yet", "還沒有提交過反饋", "還沒有提交過反饋", "まだフィードバックを送信したことがありません")
    val historyEmptyBody = L("在这里查看回复和处理进度", "See replies and progress here.", "在這裡查看回覆和處理進度", "在這裡查看回覆和處理進度", "返信と対応状況をここで確認できます")
    val loading = L("正在加载…", "Loading…", "正在載入…", "正在載入…", "読み込み中…")
    val loadFailed = L("加载失败", "Failed to load", "載入失敗", "載入失敗", "読み込みに失敗しました")
    val retry = L("重试", "Retry", "重試", "重試", "再試行")
    val noTitle = L("（无标题）", "(No title)", "（無標題）", "（無標題）", "（無題）")

    // ---- 开发进度 ----

    val roadmapEmpty = L("暂无公开进度", "Nothing published yet", "暫無公開進度", "暫無公開進度", "公開された進捗はありません")
    val roadmapEmptyBody = L("新功能和修复进度会显示在这里", "Track new features and fixes here.", "新功能和修正進度會顯示在這裡", "新功能和修復進度會顯示在這裡", "新機能と修正の進捗をここで確認できます")
    val filterAll = L("全部", "All", "全部", "全部", "すべて")
    val filterFeature = L("新功能", "New features", "新功能", "新功能", "新機能")
    val filterBug = L("Bug 修复", "Bug fixes", "Bug 修復", "Bug 修復", "バグ修正")
    val changeFilter = L("试试其他筛选条件", "Try a different filter.", "試試其他篩選條件", "試試其他篩選條件", "別の条件をお試しください")
    val filterEmpty = L("没有符合筛选的条目", "Nothing matches this filter", "沒有符合篩選的條目", "沒有符合篩選的條目", "フィルターに一致する項目がありません")

    val versionTag = L("版本 %s", "Version %s", "版本 %s", "版本 %s", "バージョン %s")
    /** 官方回复（对外说明）的特殊标注 */
    val officialReply = L("官方回复", "Official reply", "官方回覆", "官方回覆", "公式の返信")

    // ---- 进度条节点（5 段，与服务端 9 个状态的压缩关系见 FeedbackStage）----

    val stageReceived = L("已收到", "Received", "已收到", "已收到", "受信しました")
    val stagePending = L("待处理", "Pending", "待處理", "待處理", "処理待ち")
    val stagePlanned = L("已排期", "Planned", "已排期", "已排期", "予定済み")
    val stageInProgress = L("开发中", "In progress", "開發中", "開發中", "開発中")
    val stageFixing = L("修复中", "Fixing", "修復中", "修復中", "修正中")
    val stagePendingRelease = L("待发版", "Awaiting release", "待發版", "待發版", "リリース待ち")
    val stageReleased = L("已发布", "Released", "已釋出", "已發佈", "公開済み")
    val stageClosed = L("已关闭", "Closed", "已關閉", "已關閉", "クローズ済み")
    val stageClosedWithReason = L("已结束 · %s", "Closed · %s", "已結束 · %s", "已結束 · %s", "終了済み · %s")

    // ---- 状态标签 ----

    private val statusPending = L("待处理", "Pending", "待處理", "待處理", "処理待ち")
    private val statusReceived = L("已收到", "Received", "已收到", "已收到", "受信しました")
    private val statusReviewing = L("评估中", "Under review", "評估中", "評估中", "レビュー中")
    private val statusPlanned = L("已排期", "Planned", "已排期", "已排期", "予定済み")
    private val statusInProgress = L("开发中", "In progress", "開發中", "開發中", "開発中")
    private val statusFixing = L("修复中", "Fixing", "修復中", "修復中", "修正中")
    private val statusDone = L("开发完成", "Done", "開發完成", "開發完成", "開発完了")
    private val statusPendingRelease = L("开发完成待发版", "Awaiting release", "開發完成待發版", "開發完成待發版", "開発完了、リリース待ち")
    private val statusReleased = L("已发版", "Released", "已發版", "已發版", "公開済み")
    private val statusRejected = L("暂不采纳", "Not planned", "暫不採納", "暫不採納", "今は見送り")
    private val statusDuplicate = L("重复提交", "Duplicate", "重複提交", "重複提交", "重複送信")

    /**
     * 状态 → 展示文案。
     *
     * @param fallback 服务端下发的 `status_label`，仅在本地没有该 key 时使用；
     *   两者都没有就原样显示 key（宁可露出英文，也不显示空白）
     */
    fun statusLabel(status: String, kind: FeedbackKind = FeedbackKind.Feature, fallback: String = ""): String =
        when (status) {
            "pending" -> statusPending()
            "received" -> statusReceived()
            "reviewing" -> statusReviewing()
            "planned" -> statusPlanned()
            // 同一状态在 Bug / 新功能上措辞不同：修 Bug 说「修复中」，做功能说「开发中」
            "in_progress" -> if (kind == FeedbackKind.Bug) statusFixing() else statusInProgress()
            "done" -> statusDone()
            "pending_release" -> statusPendingRelease()
            "released" -> statusReleased()
            "rejected" -> statusRejected()
            "duplicate" -> statusDuplicate()
            else -> fallback.ifBlank { status }
        }
}
