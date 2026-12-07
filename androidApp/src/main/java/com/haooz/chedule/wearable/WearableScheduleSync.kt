package com.haooz.chedule.wearable

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.i18n.L
import com.xiaomi.xms.wearable.Wearable
import com.xiaomi.xms.wearable.auth.AuthApi
import com.xiaomi.xms.wearable.auth.Permission
import com.xiaomi.xms.wearable.message.MessageApi
import com.xiaomi.xms.wearable.message.OnMessageReceivedListener
import com.xiaomi.xms.wearable.node.NodeApi
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONObject

/**
 * 小米穿戴（手表 rpk）课表推送。
 *
 * 通道：xms-wearable MessageApi ↔ 手表 @system.interconnect；须先 requestPermission(DEVICE_MANAGER)，否则 bind / send 会 permission denied。
 * 手表 rpk 与 APK 必须同包名（com.haooz.chedule）且同签名；签名不符时 sendMessage 失败且报错含糊（手环侧表现为一直连不上）。
 * 失败时给出可执行的原因，而不是只给一句「推送失败」。
 */
object WearableScheduleSync {

    private const val TAG = "WearableScheduleSync"
    private const val PROTOCOL = "nexio.schedule"

    /** 手环端的首页路由（拉起手环 App 用，与 rpk manifest 的 router.entry 一致） */
    private const val WATCH_ROUTE = "pages/index"

    /** 用户显式导出：推之前先唤起手环端，避免发出去时 interconnect 通道还没建立 */
    private const val REASON_MANUAL_EXPORT = "manual-export"

    /** 唤起手环端之后的补推归因；同时用作「只补推一次」的判据 */
    private const val REASON_AFTER_LAUNCH = "after-launch"

    /** 唤起手环端后给它建链的时间，到点再补推一包 */
    private const val LAUNCH_GRACE_MS = 900L

    /** 手环主动来要数据 */
    private const val REASON_WATCH_REQUEST = "watch-request"

    /**
     * 推送失败后可以唤起手环端的原因。
     *
     * 只包含「用户/手环发起」的推送：自动同步（course-change 等）失败时保持安静，
     * 否则改一条课表就会把手环界面顶到前台。
     */
    private val WAKE_ON_FAILURE_REASONS = setOf(REASON_MANUAL_EXPORT, REASON_WATCH_REQUEST)

    /** 上一包推送刚落地、期间又攒下变更，补推时用的归因名。 */
    private const val REASON_PUSH_DRAINED = "push-drained"

    /**
     * 即使没有 pending 也要推的原因。
     *
     * - `watch-request`：手表主动要数据
     * - `node-ready`：节点刚连上
     * - `push-drained`：上一包还没落地时的合并请求，必须补
     */
    private val FORCED_PUSH_REASONS =
        setOf(REASON_WATCH_REQUEST, "node-ready", REASON_PUSH_DRAINED, REASON_AFTER_LAUNCH)

    private val initialized = AtomicBoolean(false)
    private val pushing = AtomicBoolean(false)
    private val pendingPush = AtomicBoolean(false)
    private val permissionGranted = AtomicBoolean(false)
    /** 无节点时暂存的课表名，连上后补推 */
    @Volatile
    private var pendingScheduleName: String = ""

    private lateinit var appContext: Context
    private var nodeApi: NodeApi? = null
    private var messageApi: MessageApi? = null
    private var authApi: AuthApi? = null
    private var nodeId: String? = null

    private var scheduler: ScheduledExecutorService? = null

    /** 回调统一回主线程：推送链路大部分跑在 scheduler/回调线程上，见 [deliver] */
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    /**
     * 把结果交回主线程再执行。
     *
     * SDK Task 监听器在主线程回调，但早退分支在 scheduler 线程回调，那里 showToast 会抛异常中断推送，故统一回主线程执行。
     */
    private fun deliver(
        onResult: ((ok: Boolean, message: String) -> Unit)?,
        ok: Boolean,
        message: String,
    ) {
        if (onResult == null) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            onResult(ok, message)
        } else {
            mainHandler.post { onResult(ok, message) }
        }
    }

    private val messageListener = OnMessageReceivedListener { _, message ->
        try {
            val text = String(message, Charsets.UTF_8)
            val json = JSONObject(text)
            val protocol = json.optString("protocol")
            if (protocol.isNotEmpty() && protocol != PROTOCOL) return@OnMessageReceivedListener
            val action = json.optString("action")
            if (action == "request" || action.isEmpty()) {
                pushSchedule(REASON_WATCH_REQUEST)
            }
        } catch (e: Exception) {
            NexioLog.w(TAG, "handle message fail: ${e.message}")
        }
    }

    /** 应用启动时调用一次 */
    @Synchronized
    fun init(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        appContext = context.applicationContext
        try {
            nodeApi = Wearable.getNodeApi(appContext)
            messageApi = Wearable.getMessageApi(appContext)
            authApi = Wearable.getAuthApi(appContext)
        } catch (e: Exception) {
            NexioLog.w(TAG, "wearable api init fail: ${e.message}")
            initialized.set(false)
            return
        }
        tryResolveNode()
        startNodeWatcher()
        NexioLog.i(TAG, "init ok")
    }

    /** 课程/课表变更后调用（可多次，内部合帧） */
    fun onScheduleChanged(reason: String = "course-change") {
        if (!initialized.get()) return
        pendingPush.set(true)
        schedulePush(300L, reason)
    }

    /**
     * 界面「导出到手环」：打包 JSON 落盘 + 推送到手表。
     *
     * @return JSON 文件路径（打包失败返回 null）；仅表示文件写好，推送异步结果走 [onDone]。
     */
    fun exportToWearable(
        context: Context,
        scheduleName: String = "",
        onDone: ((ok: Boolean, message: String) -> Unit)? = null
    ): String? {
        if (!initialized.get()) {
            init(context)
        }
        return try {
            val repo = CourseRepository.getInstance()
            val json = WatchPayload.buildFullJson(repo, context.applicationContext, scheduleName)
            val dir = java.io.File(context.applicationContext.filesDir, "wearable")
            if (!dir.exists()) dir.mkdirs()
            val file = java.io.File(dir, "nexio-watch-schedule.json")
            file.writeText(json, Charsets.UTF_8)
            val bytes = json.toByteArray(Charsets.UTF_8).size
            NexioLog.i(TAG, "export json -> ${file.absolutePath} (${bytes}B)")
            val report: (Boolean, String) -> Unit = { ok, message ->
                onDone?.invoke(ok, message)
                showToast(message, longDuration = !ok)
            }
            report(false, L("已生成课表，正在推送到手环…", "Schedule created; pushing to the wearable…", "已產生課程表，正在推送到手環…", "已產生課程表，正在推送到手環…", "時間割を作成しました。ウェアラブルに送信中…")())
            ensurePermissionThenPush(REASON_MANUAL_EXPORT, scheduleName, report)
            file.absolutePath
        } catch (e: Exception) {
            NexioLog.w(TAG, "export build fail: ${e.message}")
            val message = L("导出失败：%s", "Export failed: %s", "匯出失敗：%s", "導出失敗：%s", "書き出しに失敗しました: %s")(e.message ?: L("未知错误", "Unknown error", "未知錯誤", "未知錯誤", "不明なエラー")())
            onDone?.invoke(false, message)
            showToast(message, longDuration = true)
            null
        }
    }

    /** 立即推送整周课表 */
    fun pushSchedule(reason: String = "manual", scheduleName: String = "") {
        if (!initialized.get()) return
        ensurePermissionThenPush(reason, scheduleName)
    }

    /** 先确认 DEVICE_MANAGER 授权，再发消息（permission denied 的根因） */
    private fun ensurePermissionThenPush(
        reason: String,
        scheduleName: String = "",
        onResult: ((ok: Boolean, message: String) -> Unit)? = null,
    ) {
        val exec = scheduler ?: Executors.newSingleThreadScheduledExecutor().also { scheduler = it }
        exec.execute {
            val id = resolveNodeId()
            if (id == null) {
                // 节点没就绪就只排队，不在这里 sleep 等：这条线程是单线程执行器，
                // 睡一下会把「手环主动来要数据」的推送一起卡住；节点连上后
                // tryResolveNode → "node-ready" 会立刻补推。
                NexioLog.w(TAG, "push skip ($reason): no node, queued")
                pendingPush.set(true)
                pendingScheduleName = scheduleName
                deliver(
                    onResult,
                    false,
                    L("手环未连接，已排队等待重连后补推", "Wearable not connected. Queued for a retry once reconnected", "手環未連線，已排隊等待重新連線後補推", "手環未連接，已排隊等待重新連接後補推", "ウェアラブルが接続されていません。再接続後に再送のためキューに追加しました")()
                )
                return@execute
            }
            if (permissionGranted.get()) {
                doPush(reason, scheduleName, id, onResult)
                return@execute
            }
            val auth = authApi ?: run {
                NexioLog.w(TAG, "authApi null")
                deliver(
                    onResult,
                    false,
                    L("手环服务不可用，请确认已安装小米运动健康", "Wearable service unavailable. Please make sure the 小米运动健康 app is installed", "手環服務不可用，請確認已安裝小米運動健康", "手環服務不可用，請確認已安裝小米運動健康", "ウェアラブルサービスを利用できません。小米運動健康がインストールされているか確認してください")()
                )
                return@execute
            }
            auth.checkPermissions(id, arrayOf(Permission.DEVICE_MANAGER))
                .addOnSuccessListener { flags ->
                    val granted = flags.isNotEmpty() && flags[0]
                    NexioLog.i(TAG, "checkPermission($id)=$granted")
                    if (granted) {
                        permissionGranted.set(true)
                        doPush(reason, scheduleName, id, onResult)
                    } else {
                        auth.requestPermission(id, Permission.DEVICE_MANAGER)
                            .addOnSuccessListener { perms ->
                                // 必须按权限名比较：SDK 的 Permission 没有重写 equals()，
                                // requestPermission 回传的是 AIDL 反序列化出的新实例
                                // （Permission(Parcel)），`it == Permission.DEVICE_MANAGER`
                                // 是引用比较、恒为 false —— 用户明明点了允许，这次推送也发不出去。
                                val ok = perms.any {
                                    it.name.equals(Permission.DEVICE_MANAGER.name, ignoreCase = true)
                                }
                                NexioLog.i(TAG, "requestPermission result ok=$ok names=${perms.map { it.name }}")
                                permissionGranted.set(ok)
                                if (ok) {
                                    doPush(reason, scheduleName, id, onResult)
                                } else {
                                    NexioLog.w(TAG, "push fail ($reason): permission not granted")
                                    deliver(
                                        onResult,
                                        false,
                                        L("未获得手环授权，无法推送", "Wearable permission not granted; cannot push", "未取得手環授權，無法推送", "未取得手環授權，無法推送", "ウェアラブルの権限が付与されていないため、送信できません")()
                                    )
                                }
                            }
                            .addOnFailureListener { e ->
                                NexioLog.w(TAG, "requestPermission fail: ${e.message}")
                                deliver(
                                    onResult,
                                    false,
                                    L("申请手环授权失败：%s", "Failed to request wearable permission: %s", "申請手環授權失敗：%s", "申請手環授權失敗：%s", "ウェアラブルの権限申請に失敗しました：%s")(e.message)
                                )
                            }
                    }
                }
                .addOnFailureListener { e ->
                    NexioLog.w(TAG, "checkPermission fail: ${e.message}")
                    deliver(
                        onResult,
                        false,
                        L("查询手环授权失败：%s", "Failed to check wearable permission: %s", "查詢手環授權失敗：%s", "查詢手環授權失敗：%s", "ウェアラブルの権限確認に失敗しました：%s")(e.message)
                    )
                }
        }
    }

    private fun schedulePush(delayMs: Long, reason: String) {
        val exec = scheduler ?: Executors.newSingleThreadScheduledExecutor().also { scheduler = it }
        exec.schedule({
            // 无 pending 的强制原因（手表请求 / 节点就绪 / 上一次推送刚落地）也要推；
            // 其余情况下 pending 已被前面的 compareAndSet 吃掉，就说明没什么要补的。
            if (pendingPush.compareAndSet(true, false) || reason in FORCED_PUSH_REASONS) {
                ensurePermissionThenPush(reason)
            }
        }, delayMs, TimeUnit.MILLISECONDS)
    }

    private fun doPush(
        reason: String,
        scheduleName: String,
        id: String,
        onResult: ((ok: Boolean, message: String) -> Unit)? = null,
    ) {
        if (!pushing.compareAndSet(false, true)) {
            // 上一次还没发完就记账重排，等它落地再补一次，避免连点「推送到手环」连发多包
            pendingPush.set(true)
            pendingScheduleName = scheduleName
            deliver(
                onResult,
                false,
                L("上一次推送还在进行，已排队，稍后自动补推", "The previous push is still in progress. Queued; it will be sent automatically later", "上一次推送還在進行，已排隊，稍後自動補推", "上一次推送還在進行，已排隊，稍後自動補推", "前回の送信がまだ進行中です。キューに追加し、後で自動的に再送します")()
            )
            return
        }
        try {
            val repo = CourseRepository.getInstance()
            // v4 整表推送：一次下发完整学期（课程+周次规则+设置+节次时间+假期），
            // 手表自行推算任意日期。
            val payload = WatchPayload.buildFullJson(repo, appContext, scheduleName)
            // 真实字节数：中文载荷按字符数算会低估 1.5–2 倍，排查「到底超没超限」时这个数字很关键
            val payloadBytes = payload.toByteArray(Charsets.UTF_8).size
            val api = messageApi ?: run {
                releasePushSlot()
                deliver(
                    onResult,
                    false,
                    L("手环消息通道不可用", "Wearable message channel unavailable", "手環訊息通道不可用", "手環訊息通道不可用", "ウェアラブルのメッセージチャネルが利用できません")()
                )
                return
            }
            // 用户显式导出时先把手环端叫起来：interconnect 随页面建立，不唤起就发，
            // 大概率撞上「通道还没连上」。手环端起来后自己会发 action=request，
            // 所以这一包即使丢了也会被补推带回来（见下面的失败分支）。
            if (reason == REASON_MANUAL_EXPORT) launchWatchApp(id)
            api.sendMessage(id, payload.toByteArray(Charsets.UTF_8))
                .addOnSuccessListener {
                    NexioLog.i(TAG, "push ok ($reason), node=$id, bytes=$payloadBytes")
                    // 推送槽在 sendMessage 成功落地后释放；放 finally 会在回调前清标记，导致合帧失效、连点多包。
                    releasePushSlot()
                    deliver(
                        onResult,
                        true,
                        L("已推送到手环（%d KB）", "Pushed to wearable (%d KB)", "已推送到手環（%d KB）", "已推送到手環（%d KB）", "ウェアラブルに送信しました（%d KB）")(payloadBytes / 1024)
                    )
                }
                .addOnFailureListener { e ->
                    NexioLog.w(TAG, "push fail ($reason), node=$id, bytes=$payloadBytes: ${e.message}")
                    releasePushSlot()
                    // 失败多半是「手环 App 不在前台，interconnect 没连上」：唤起手环端再补推一包。
                    // 只对用户/手环发起的推送这么做，自动同步不抢手环前台。
                    // 只补一次 —— 补推的 reason 是 REASON_AFTER_LAUNCH，不在这个集合里；
                    // 唤起也救不回来（没装 / 系统拒绝）时才交给 explainFailure 给可执行的原因。
                    if (reason in WAKE_ON_FAILURE_REASONS && launchWatchApp(id)) {
                        deliver(
                            onResult,
                            false,
                            L("手环端未在前台，已唤起并重推…", "The wearable app isn't in the foreground. Launched it and retrying…", "手環端未在前台，已喚起並重推…", "手環端未在前台，已喚起並重推…", "ウェアラブルアプリが前面にないため、起動して再送します…")()
                        )
                        schedulePush(LAUNCH_GRACE_MS, REASON_AFTER_LAUNCH)
                        return@addOnFailureListener
                    }
                    explainFailure(payloadBytes, e.message ?: "", onResult)
                }
        } catch (e: Exception) {
            NexioLog.w(TAG, "push error ($reason): ${e.message}")
            releasePushSlot()
            deliver(onResult, false, L("推送异常：%s", "Push error: %s", "推送異常：%s", "推送異常：%s", "プッシュエラー：%s")(e.message))
        }
    }

    /**
     * 推送失败时给出可执行的原因，而不是一句「推送失败」。
     *
     * 手环收不到推送有三类原因，用户动作各不相同：
     * 1. 手环没装 / 装的是别的包 —— `isWearAppInstalled` 可直接判定；
     * 2. 装了但没在前台（interconnect 随页面建立）—— 拉起手环 App 自愈：它打开后发 action=request，手机随即整包推送；
     * 3. 签名 / 包名不一致 —— sendMessage 直接失败且无可读信息，只能提示装配套版本。
     */
    private fun explainFailure(
        bytes: Int,
        detail: String,
        onResult: ((ok: Boolean, message: String) -> Unit)? = null,
    ) {
        val pkg = appContext.packageName
        val node = nodeApi
        val suffix = if (detail.isBlank()) "" else L("（%s）", " (%s)", "（%s）", "（%s）", "（%s）")(detail)
        // 先看是不是体积问题：这一条最确定（自己算出来的字节数），不用问系统
        if (bytes > WatchPayload.MAX_PAYLOAD_BYTES) {
            deliver(
                onResult,
                false,
                L("课表数据 %d KB 超过单包上限 %d KB，请精简课程或调休后再推", "Schedule data %d KB exceeds the %d KB single-packet limit. Simplify courses or adjust the schedule, then try again", "課表資料 %d KB 超過單一封包上限 %d KB，請精簡課程或調整課表後再推送", "課表數據 %d KB 超過單一包裝上限 %d KB，請精簡課程或調整課表後再推送", "時間割データ %d KB が単一パケット上限 %d KB を超えています。授業を減らすか時間割を調整してから再送してください")(bytes / 1024, WatchPayload.MAX_PAYLOAD_BYTES / 1024),
            )
            return
        }
        if (node == null) {
            deliver(
                onResult,
                false,
                L("推送失败%s，请在手环上打开 Nexio 后重试", "Push failed%s. Open Nexio on the wearable and try again", "推送失敗%s，請在手環上開啟 Nexio 後重試", "推送失敗%s，請在手環上開啟 Nexio 後重試", "送信に失敗しました%s。ウェアラブルで Nexio を開いてから再試行してください")(suffix)
            )
            return
        }
        node.isWearAppInstalled(pkg)
            .addOnSuccessListener { installed ->
                if (!installed) {
                    NexioLog.w(TAG, "wear app not installed: $pkg")
                    deliver(
                        onResult,
                        false,
                        L("手环上未安装 Nexio 手环版，请先用小米运动健康安装", "The Nexio wearable app is not installed. Install it with the 小米运动健康 app first", "手環上未安裝 Nexio 手環版，請先用小米運動健康安裝", "手環上未安裝 Nexio 手環版，請先用小米運動健康安裝", "ウェアラブルに Nexio ウェアラブル版がインストールされていません。先に小米運動健康でインストールしてください")()
                    )
                    return@addOnSuccessListener
                }
                val launched = launchWatchApp(nodeId)
                NexioLog.i(TAG, "wear app installed, launch=$launched")
                deliver(
                    onResult,
                    false,
                    if (launched) L("推送失败，已尝试唤起手环端，请稍候再看手环", "Push failed. Tried to launch the wearable app; check the wearable in a moment", "推送失敗，已嘗試喚起手環端，請稍候再看手環", "推送失敗，已嘗試喚起手環端，請稍候再看手環", "送信に失敗しました。ウェアラブル側の起動を試みました。しばらくしてからご確認ください")()
                    else L("推送失败%s，请在手环上打开 Nexio 后重试", "Push failed%s. Open Nexio on the wearable and try again", "推送失敗%s，請在手環上開啟 Nexio 後重試", "推送失敗%s，請在手環上開啟 Nexio 後重試", "送信に失敗しました%s。ウェアラブルで Nexio を開いてから再試行してください")(suffix),
                )
            }
            .addOnFailureListener {
                // 老版本小米运动健康没有这项查询：不阻断，退回通用文案
                deliver(
                    onResult,
                    false,
                    L("推送失败%s，请在手环上打开 Nexio 后重试", "Push failed%s. Open Nexio on the wearable and try again", "推送失敗%s，請在手環上開啟 Nexio 後重試", "推送失敗%s，請在手環上開啟 Nexio 後重試", "送信に失敗しました%s。ウェアラブルで Nexio を開いてから再試行してください")(suffix)
                )
            }
    }

    /** 释放推送槽；期间又攒下了变更就立刻补推一次。 */
    private fun releasePushSlot() {
        pushing.set(false)
        if (pendingPush.get()) {
            schedulePush(0L, REASON_PUSH_DRAINED)
        }
    }

    /** 拉起手环 App 用的 hap 链接：hap://app/<包名>/<路由>（见 Vela 文档「hap 链接」） */
    private fun watchLaunchUri(): String = "hap://app/${appContext.packageName}/$WATCH_ROUTE"

    /**
     * 调起手环上的 Nexio，让 interconnect 通道随页面建立（已在前台时空操作）。
     *
     * 手环端的 interconnect 连接随页面建立，App 不在前台时 sendMessage 必然失败；
     * 以前只能在失败后提示用户「请在手环上打开 Nexio」，现在推之前 / 失败时都能唤起它。
     *
     * @return 是否成功发起；true 也不代表手环端一定打开了（uri 由手环端自己解析）
     */
    private fun launchWatchApp(id: String?): Boolean {
        val node = nodeApi ?: return false
        val target = id ?: return false
        val ok = runCatching { node.launchWearApp(target, watchLaunchUri()) }.isSuccess
        NexioLog.i(TAG, "launchWearApp=$ok node=$target uri=${watchLaunchUri()}")
        return ok
    }

    private fun tryResolveNode() {
        val api = nodeApi ?: return
        try {
            api.connectedNodes
                .addOnSuccessListener { nodes ->
                    val first = nodes?.firstOrNull()
                    if (first != null) {
                        val changed = nodeId != first.id
                        nodeId = first.id
                        NexioLog.i(TAG, "node ready: ${first.id} changed=$changed pending=${pendingPush.get()}")
                        bindMessageListener(first.id)
                        // 连上后补推排队的课表
                        if (changed || pendingPush.get()) {
                            ensurePermissionThenPush("node-ready", pendingScheduleName)
                        }
                    } else {
                        NexioLog.w(TAG, "connectedNodes empty")
                        nodeId = null
                    }
                }
                .addOnFailureListener { e ->
                    NexioLog.w(TAG, "getConnectedNodes fail: ${e.message}")
                }
        } catch (e: Exception) {
            NexioLog.w(TAG, "tryResolveNode fail: ${e.message}")
        }
    }

    private fun resolveNodeId(): String? {
        nodeId?.let { return it }
        tryResolveNode()
        return nodeId
    }

    private fun bindMessageListener(id: String) {
        val api = messageApi ?: return
        try {
            api.addListener(id, messageListener)
                .addOnSuccessListener {
                    NexioLog.i(TAG, "message listener bound: $id")
                }
                .addOnFailureListener { e ->
                    // 已注册属正常（重连/重复 bind），不刷警告
                    val msg = e.message ?: ""
                    if (msg.contains("registered")) {
                        NexioLog.i(TAG, "message listener already bound")
                    } else {
                        NexioLog.w(TAG, "bind listener fail: $msg")
                    }
                }
        } catch (e: Exception) {
            NexioLog.w(TAG, "bind listener error: ${e.message}")
        }
    }

    private fun startNodeWatcher() {
        val exec = scheduler ?: Executors.newSingleThreadScheduledExecutor().also { scheduler = it }
        exec.scheduleWithFixedDelay({
            tryResolveNode()
        }, 5, 30, TimeUnit.SECONDS)
    }
}
