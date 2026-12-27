package com.haooz.chedule.wearable

import android.content.Context
import android.content.pm.PackageInfo
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.i18n.BackupStr
import com.haooz.chedule.i18n.L
import com.haooz.chedule.ui.components.WearableExportProgress
import com.haooz.chedule.ui.utils.ApiCompat
import com.haooz.chedule.ui.utils.CrashLogHelper
import com.xiaomi.xms.wearable.Wearable
import com.xiaomi.xms.wearable.auth.AuthApi
import com.xiaomi.xms.wearable.auth.Permission
import com.xiaomi.xms.wearable.message.MessageApi
import com.xiaomi.xms.wearable.message.OnMessageReceivedListener
import com.xiaomi.xms.wearable.node.NodeApi
import com.xiaomi.xms.wearable.node.Node
import com.xiaomi.xms.wearable.node.DataQueryResult
import com.xiaomi.xms.wearable.Status
import com.xiaomi.xms.wearable.tasks.Task
import java.util.IdentityHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
     * 单包直发的体积上限；超过就走分片。
     *
     * 取 16 KB：明显低于实测能过的 30 KB 级整包，给「字节估算误差」留余量。
     * 分片的理由见 [splitByUtf8Bytes]。
     */
    private const val SINGLE_MESSAGE_BYTES = 16 * 1024

    /** 分片时每片的文本字节数；加上信封后单包稳定在 3 KB 出头。 */
    private const val CHUNK_TEXT_BYTES = 3 * 1024

    /** 分片信封的 action；手环端见到它先攒片，收齐后按整包解析。 */
    private const val ACTION_CHUNK = "chunk"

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

    /**
     * 「用户手动导出时排的队」那个进度回调。
     *
     * 自动同步排的队没人等结果，重连后直接补推；手动导出的弹窗还挂着，
     * 重连后要先用这个回调问用户一句（[WearableExportProgress.Stage.AwaitingConfirm]），
     * 不然用户既看不到进度，也没机会说「不发了」。
     */
    @Volatile
    private var pendingConfirmSink: ((WearableExportProgress) -> Unit)? = null

    /**
     * 是否已弹出「重连后是否继续发送」并等着用户答复。
     *
     * 没有它，节点监视器每 30 秒一次的 [tryResolveNode] 会把同一个确认框反复弹出来。
     */
    private val awaitingConfirm = AtomicBoolean(false)

    /**
     * 「导出手环」弹窗的当前状态，由 App 根部统一渲染。
     *
     * 以前这份状态是导出页自己的 `remember`，页面一走就没了 —— 用户在别的界面
     * 收到「手环已连接」，弹窗根本没地方显示，只能再点一次导出。改成放在这里，
     * 进度和确认框就跟页面生命周期解耦，任何界面都能弹。
     *
     * null 表示不显示。只有「用户手动导出」会往里写，自动同步不打扰用户。
     */
    private val _exportProgress = MutableStateFlow<WearableExportProgress?>(null)
    val exportProgress: StateFlow<WearableExportProgress?> = _exportProgress.asStateFlow()

    /** 弹窗副标题用的课表名，导出发起时记下。 */
    private val _exportScheduleName = MutableStateFlow("")
    val exportScheduleName: StateFlow<String> = _exportScheduleName.asStateFlow()

    /** 手动导出的进度统一写进 [exportProgress]；自动同步用 null 回调，不写。 */
    private val exportUiSink: (WearableExportProgress) -> Unit = { progress ->
        recordExport("manual_progress") { "stage=${progress.stage}; fraction=${progress.fraction}; message=${progress.message}" }
        _exportProgress.value = progress
    }

    /**
     * 最近一次「真正打进 payload」的课表名。
     *
     * [pendingScheduleName] 只记「谁排了队」，真正的包是在 [doPush] 里按入参重建的；
     * 入参可能是空串（手环 action=request 的补推），此时 [WatchPayload] 会回退成
     * 当前课表。所以排障时要看这个字段 —— 它才是包里的 schedule_name。
     */
    @Volatile
    private var pushedScheduleName: String = ""

    /**
     * 手环端是否声明支持分片（它的 action=request 里带 `chunk:true`）。
     *
     * 只用于日志判定，不用于决定发不发分片：手环没配新 rpk 时若据此回退成整包，
     * 大表就永远推不过去。真正要比对的是审计日志里手环侧的 chunk-part 行。
     */
    @Volatile
    private var receiverChunkCapable: Boolean = false

    private lateinit var appContext: Context
    private var nodeApi: NodeApi? = null
    private var messageApi: MessageApi? = null
    private var authApi: AuthApi? = null
    private var nodeId: String? = null

    private var scheduler: ScheduledExecutorService? = null

    /** 回调统一回主线程：推送链路大部分跑在 scheduler/回调线程上，见 [deliver] */
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    private fun recordExport(event: String, detail: (String) -> String = { "" }) {
        if (!CrashLogHelper.isRecording) return
        runCatching {
            CrashLogHelper.traceRecording("导出手环", event, detail(""))
        }.onFailure { e ->
            NexioLog.w(TAG, "wearable export trace failed: $event", e)
        }
    }

    /** xms 1.4 的异常只保留原文；不反射 SDK 私有状态，不为了采集重发数据。 */
    private fun exceptionDetail(e: Throwable): String {
        return buildString {
            var item: Throwable? = e
            val seen = java.util.Collections.newSetFromMap(IdentityHashMap<Throwable, Boolean>())
            var depth = 0
            while (item != null && seen.add(item) && depth < 4) {
                append(if (depth == 0) "error_type=${item.javaClass.name}; " else "cause_type=${item.javaClass.name}; ")
                append("error=${item.message?.replace('\n', ' ')?.take(240) ?: "<null>"}; ")
                item = item.cause
                depth++
            }
        }
    }

    private fun taskEnvelope(task: Task<*>): String {
        return runCatching {
            val done = task.isComplete
            val successful = if (done) task.isSuccessful else null
            val cancelled = if (done) task.isCanceled else null
            "complete=$done; successful=$successful; canceled=$cancelled; wrapper=${task.javaClass.name}"
        }.getOrElse { "task_probe_error=${exceptionDetail(it)}" }
    }

    private fun <T> observeDiagnosticTask(task: Task<T>): Task<T> {
        return runCatching {
            task.addOnSuccessListener { value ->
                try {
                    when (value) {
                        is Status, is DataQueryResult, is Node -> {
                            recordExport("sdk_task_done") { "class=${value.javaClass.name}; ${value.toString().replace('\n', ' ')}; ${taskEnvelope(task)}" }
                        }
                    }
                } catch (e: Throwable) {
                    // 自动调试上报绝不能把原来的成功回调变成失败。
                    NexioLog.w(TAG, "sdk task diagnostic: ${e.message}")
                }
            }.addOnFailureListener { e ->
                recordExport("sdk_task_failed") { "speaks_protocol=${receiverSpeaksProtocol()}; ${exceptionDetail(e)}" }
            }
        }.getOrElse { task }
    }

    private fun receiverSpeaksProtocol(): String = runCatching {
        // 空 action 可能来自桥接丢字段，也可能来自跨 JS 运行时读不到默认值。只记录可判定特征。
        val action = JSONObject("{}").optString("action")
        val owner = JSONObject::class.java.getMethod("optString", String::class.java).declaringClass
        // isHidden 是 API 33 才有的 Class 方法，低版本反射必然 NoSuchMethodException；
        // 这条诊断曾把真正的失败原因淹在一串「java.lang.Class.isHidden []」里，直接不探了。
        val implReadable = runCatching { owner.getMethod("isHidden").invoke(owner) as? Boolean ?: true }
            .getOrDefault(true)
        "json_impl_readable=$implReadable; json_impl=${owner.name}; action_is_default=${action.isEmpty()}"
    }.getOrElse { "receiver_probe_error=${exceptionDetail(it)}" }

    private fun packageDiagnostics(context: Context): String {
        return runCatching {
            val info: PackageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val apk = info.applicationInfo?.sourceDir?.let { java.io.File(it).length() }
            "app_version=${info.versionName}; app_version_code=${ApiCompat.longVersionCode(info)}; apk_bytes=$apk"
        }.getOrElse { "package_probe_error=${exceptionDetail(it)}" }
    }

    private fun recordPushState(reason: String, detail: String) {
        if (!CrashLogHelper.isRecording) return
        recordExport("state") {
            "reason=$reason; node=${nodeId ?: "none"}; initialized=${initialized.get()}; pushing=${pushing.get()}; pending=${pendingPush.get()}; permission=$permissionGranted; pending_schedule=${pendingScheduleName.ifEmpty { "none" }}; pushed_schedule=${pushedScheduleName.ifEmpty { "none" }}; $detail"
        }
    }

    /**
     * 把结果交回主线程再执行。
     *
     * SDK Task 监听器在主线程回调，但早退分支在 scheduler 线程回调，那里碰 UI 会抛异常中断推送，故统一回主线程执行。
     *
     * [onProgress] 只在界面发起导出时非空（自动同步传 null，全程安静）；
     * [stage] 决定弹窗收尾方式：Done 自动关、Pending 提示排队、Failed 停住并摊开日志。
     */
    private fun deliver(
        onProgress: ((WearableExportProgress) -> Unit)?,
        ok: Boolean,
        message: String,
        stage: WearableExportProgress.Stage = if (ok) WearableExportProgress.Stage.Done else WearableExportProgress.Stage.Failed,
    ) {
        if (onProgress == null) return
        val snapshot = WearableExportProgress(
            fraction = if (stage == WearableExportProgress.Stage.Done) 1f else null,
            message = message,
            stage = stage,
            errorLog = if (stage == WearableExportProgress.Stage.Failed) failureLog() else "",
        )
        emit(onProgress, snapshot)
    }

    /** 过程中的中间态（还没结论），同样回主线程。 */
    private fun emit(
        onProgress: ((WearableExportProgress) -> Unit)?,
        progress: WearableExportProgress,
    ) {
        if (onProgress == null) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            onProgress(progress)
        } else {
            mainHandler.post { onProgress(progress) }
        }
    }

    /**
     * 失败弹窗里那段日志。
     *
     * 只放「用户能原样转给开发者」的内容：推送状态 + 近期 trace（[CrashLogHelper.formatTrace]
     * 读内存环形缓冲，不做 IO，可在主线程调用）。完整审计仍写 recording 文件。
     */
    private fun failureLog(): String = buildString {
        append("node=").append(nodeId ?: "none")
        append("; pushing=").append(pushing.get())
        append("; pending=").append(pendingPush.get())
        append("; permission=").append(permissionGranted.get())
        if (pendingScheduleName.isNotEmpty()) append("; pending_schedule=").append(pendingScheduleName)
        if (pushedScheduleName.isNotEmpty()) append("; pushed_schedule=").append(pushedScheduleName)
        append('\n')
        append(CrashLogHelper.formatTrace())
    }

    private val messageListener = OnMessageReceivedListener { _, message ->
        try {
            val text = String(message, Charsets.UTF_8)
            val json = JSONObject(text)
            val protocol = json.optString("protocol")
            if (protocol.isNotEmpty() && protocol != PROTOCOL) return@OnMessageReceivedListener
            val action = json.optString("action")
            if (action.isEmpty()) recordExport("request_format") { "action=empty; keys=${json.keys().asSequence().toList()}; bytes=${message.size}" }
            if (action == "request" || action.isEmpty()) {
                if (json.optBoolean("chunk", false)) receiverChunkCapable = true
                recordExport("request") { "action=$action; chunk=${json.optBoolean("chunk", false)}; watch_chunk=$receiverChunkCapable" }
                pushSchedule(REASON_WATCH_REQUEST)
            }
        } catch (e: Exception) {
            NexioLog.w(TAG, "handle message fail: ${e.message}")
            recordExport("request_parse_failed") { "error=${e::class.java.simpleName}: ${e.message}" }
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
            Log.i(TAG, "wearable Apis initialized: auth=${authApi?.javaClass?.name}, node=${nodeApi?.javaClass?.name}, message=${messageApi?.javaClass?.name}")
        } catch (e: Exception) {
            NexioLog.w(TAG, "wearable api init fail: ${e.message}")
            recordExport("init_failed") { exceptionDetail(e) }
            initialized.set(false)
            return
        }
        tryResolveNode()
        startNodeWatcher()
        recordExport("init_ok") { "node=${nodeId ?: "none"}; ${packageDiagnostics(appContext)}; sdk_version_metadata_unknown=true" }
        NexioLog.i(TAG, "init ok")
    }

    /** 课程/课表变更后调用（可多次，内部合帧） */
    fun onScheduleChanged(reason: String = "course-change") {
        if (!initialized.get()) {
            CrashLogHelper.traceRecording("导出手环", "auto_skipped") { "reason=$reason; initialized=false" }
            return
        }
        recordPushState(reason, "stage=auto_queue")
        pendingPush.set(true)
        schedulePush(300L, reason)
    }

    /**
     * 界面「导出到手环」：打包 JSON 落盘 + 推送到手表。
     *
     * 进度不走回调，直接写进全局的 [exportProgress] —— 弹窗挂在 App 根部，
     * 用户切到任何界面、甚至把导入导出页关掉，进度和「要不要继续发」都还在。
     * 中间态（还没结论）不会打断弹窗，只有 Done / Pending / AwaitingConfirm / Failed 是终态。
     *
     * @return JSON 文件路径（打包失败返回 null）；仅表示文件写好，推送异步结果走 [exportProgress]。
     */
    fun exportToWearable(
        context: Context,
        scheduleName: String = "",
    ): String? {
        if (!initialized.get()) {
            init(context)
        }
        recordExport("manual_start") { "schedule=$scheduleName; initialized=${initialized.get()}" }
        recordPushState(REASON_MANUAL_EXPORT, "stage=manual_start; schedule=$scheduleName")
        // 弹窗副标题用这次导出的表名，不跟着用户在页面里换选中项乱跳。
        _exportScheduleName.value = scheduleName
        // 每一条中间态都记一笔，弹窗上显示什么，日志里就能对上什么（见 exportUiSink）。
        val sink: (WearableExportProgress) -> Unit = exportUiSink
        return try {
            emit(sink, WearableExportProgress(null, BackupStr.wearableExportPreparing(), WearableExportProgress.Stage.Running))
            val repo = CourseRepository.getInstance()
            val json = WatchPayload.buildFullJson(repo, context.applicationContext, scheduleName)
            val dir = java.io.File(context.applicationContext.filesDir, "wearable")
            if (!dir.exists()) dir.mkdirs()
            val file = java.io.File(dir, "nexio-watch-schedule.json")
            file.writeText(json, Charsets.UTF_8)
            val bytes = json.toByteArray(Charsets.UTF_8).size
            NexioLog.i(TAG, "export json -> ${file.absolutePath} (${bytes}B)")
            recordExport("manual_json_saved") { "file=${file.name}; bytes=$bytes" }
            ensurePermissionThenPush(REASON_MANUAL_EXPORT, scheduleName, sink)
            file.absolutePath
        } catch (e: Exception) {
            NexioLog.w(TAG, "export build fail: ${e.message}")
            val message = L("导出失败：%s", "Export failed: %s", "匯出失敗：%s", "導出失敗：%s", "書き出しに失敗しました: %s")(e.message ?: L("未知错误", "Unknown error", "未知錯誤", "未知錯誤", "不明なエラー")())
            recordExport("manual_json_failed") { "error=${e.message}" }
            recordExport("manual_result") { "ok=false; message=$message" }
            deliver(sink, false, message)
            null
        }
    }

    /** 立即推送整周课表 */
    fun pushSchedule(reason: String = "manual", scheduleName: String = "") {
        if (!initialized.get()) return
        recordExport("push_start") { "reason=$reason; schedule=$scheduleName" }
        ensurePermissionThenPush(reason, scheduleName)
    }

    /**
     * 用户在「手环已重新连接，是否继续发送课表？」里点了「继续发送」。
     *
     * 只在对应用户确认时才生效；重复点击由 [awaitingConfirm] 的 compareAndSet 挡掉，
     * 避免连点发出多包。
     */
    fun confirmPendingPush() {
        if (!awaitingConfirm.compareAndSet(true, false)) return
        val name = pendingScheduleName
        pendingPush.set(false)
        recordExport("confirm_push") { "schedule=$name" }
        NexioLog.i(TAG, "user confirmed queued push: schedule=$name")
        // 先切回「发送中」：doPush 第一帧是建链，中间有空档；
        // 不先切的话按钮还写着「继续发送」，用户会以为没点上而连点。
        _exportProgress.value = WearableExportProgress(
            fraction = null,
            message = BackupStr.wearableExportSending(),
            stage = WearableExportProgress.Stage.Running,
        )
        ensurePermissionThenPush(REASON_MANUAL_EXPORT, name, exportUiSink)
    }

    /**
     * 用户在确认弹窗里点了「取消」：放弃这次排队的推送。
     *
     * 四样东西都要清：待确认标记、排队标记、排队的表名、弹窗状态 ——
     * 少清一个，下次重连就会又冒出一个确认框。
     */
    fun cancelPendingPush() {
        val hadConfirm = awaitingConfirm.getAndSet(false)
        pendingPush.set(false)
        pendingConfirmSink = null
        pendingScheduleName = ""
        _exportProgress.value = null
        recordExport("cancel_push") { "had_confirm=$hadConfirm" }
        NexioLog.i(TAG, "user cancelled queued push")
    }

    /** 用户关掉导出弹窗（成功 / 失败 / 排队态都可以关）。 */
    fun dismissExportUi() {
        _exportProgress.value = null
    }

    /** 先确认 DEVICE_MANAGER 授权，再发消息（permission denied 的根因） */
    private fun ensurePermissionThenPush(
        reason: String,
        scheduleName: String = "",
        onResult: ((WearableExportProgress) -> Unit)? = null,
    ) {
        val exec = scheduler ?: Executors.newSingleThreadScheduledExecutor().also { scheduler = it }
        exec.execute {
            val id = resolveNodeId()
            if (id == null) {
                // 节点没就绪就只排队，不在这里 sleep 等：这条线程是单线程执行器，
                // 睡一下会把「手环主动来要数据」的推送一起卡住；节点连上后
                // tryResolveNode → "node-ready" 会立刻补推。
                NexioLog.w(TAG, "push skip ($reason): no node, queued")
                recordExport("node_missing") { "reason=$reason; schedule=$scheduleName; queued=true" }
                pendingPush.set(true)
                // 手环主动 request 时不带课表名（空串 = 用当前表）。若队列里已经有
                // 用户手动导出选的那张表，别用空串把它盖掉，否则确认后发的是另一张表。
                if (scheduleName.isNotEmpty() || pendingScheduleName.isEmpty()) {
                    pendingScheduleName = scheduleName
                }
                // 手动导出才知道「有个弹窗在等结果」。留住回调，重连后用它问用户一句。
                if (onResult != null) pendingConfirmSink = onResult
                deliver(
                    onResult,
                    false,
                    L(
                        "手环未连接，已排队；连接后请确认是否继续发送",
                        "Wearable not connected. Queued; you will be asked to continue once it reconnects",
                        "手環未連線，已排隊；連線後請確認是否繼續傳送",
                        "手環未連接，已排隊；連接後請確認是否繼續發送",
                        "スマートバンド未接続のため待機中です。再接続後に送信を続けるか確認します",
                    )(),
                    WearableExportProgress.Stage.Pending,
                )
                return@execute
            }
            if (permissionGranted.get()) {
                doPush(reason, scheduleName, id, onResult)
                return@execute
            }
            val auth = authApi ?: run {
                NexioLog.w(TAG, "authApi null")
                recordExport("auth_unavailable") { "reason=$reason; schedule=$scheduleName" }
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
                    recordExport("permission_checked") { "reason=$reason; node=$id; granted=$granted" }
                    if (granted) {
                        permissionGranted.set(true)
                        doPush(reason, scheduleName, id, onResult)
                    } else {
                        auth.requestPermission(id, Permission.DEVICE_MANAGER)
                            .addOnSuccessListener { perms ->
                                recordExport("permission_request_success") {
                                    "reason=$reason; node=$id; names=${perms.map { it.name }}"
                                }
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
                                    recordExport("permission_denied") { "reason=$reason; node=$id" }
                                    deliver(
                                        onResult,
                                        false,
                                        L("未获得手环授权，无法推送", "Wearable permission not granted; cannot push", "未取得手環授權，無法推送", "未取得手環授權，無法推送", "ウェアラブルの権限が付与されていないため、送信できません")()
                                    )
                                }
                            }
                            .addOnFailureListener { e ->
                                NexioLog.w(TAG, "requestPermission fail: ${e.message}")
                                recordExport("permission_request_failed") { "reason=$reason; node=$id; error=${e.message}" }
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
                    recordExport("permission_check_failed") { "reason=$reason; node=$id; error=${e.message}" }
                    // checkPermissions 失败 ≠ 没授权。小米运动健康还没把服务绑起来、或它那边
                    // 缓存的「手环应用安装状态」过期时，这个查询会直接抛 AppNotInstalled /
                    // permission denied，但发消息其实是通的 —— 用户反馈里就是这种情况：
                    // 手环端接收日志只有一条 connect-open，一个 recv 都没有，说明包根本没发出去。
                    // 所以这里不再当场放弃，而是一路降到「先申请授权，申请也拿不准就直接发一包」。
                    requestThenPush(reason, scheduleName, id, onResult, e.message)
                }
        }
    }

    /**
     * 授权查询失败后的兜底：再申请一次授权，申请也拿不准就直接发。
     *
     * 申请成功且拿到 DEVICE_MANAGER 就正常发；被拒、申请本身失败、穿戴服务状态不明，
     * 都直接发一包试试 —— 发不出去时 [doPush] 的失败路径会去探测「手环上装没装」并给出
     * 具体原因，比凭一个查询结果就判死刑准得多。重试次数仍是有限的：`after-launch`
     * 不在 [WAKE_ON_FAILURE_REASONS] 里，失败了不会再排下一轮。
     */
    private fun requestThenPush(
        reason: String,
        scheduleName: String,
        id: String,
        onResult: ((WearableExportProgress) -> Unit)?,
        checkError: String?,
    ) {
        val auth = authApi
        if (auth == null) {
            NexioLog.w(TAG, "authApi null")
            recordExport("auth_unavailable") { "reason=$reason; schedule=$scheduleName" }
            deliver(
                onResult,
                false,
                L("手环服务不可用，请确认已安装小米运动健康", "Wearable service unavailable. Please make sure the 小米运动健康 app is installed", "手環服務不可用，請確認已安裝小米運動健康", "手環服務不可用，請確認已安裝小米運動健康", "ウェアラブルサービスを利用できません。小米運動健康がインストールされているか確認してください")()
            )
            return
        }
        auth.requestPermission(id, Permission.DEVICE_MANAGER)
            .addOnSuccessListener { perms ->
                recordExport("permission_request_success") {
                    "reason=$reason; node=$id; names=${perms.map { it.name }}"
                }
                // 必须按权限名比较：SDK 的 Permission 没重写 equals()，
                // requestPermission 回传的是 AIDL 反序列化出的新实例。
                val ok = perms.any {
                    it.name.equals(Permission.DEVICE_MANAGER.name, ignoreCase = true)
                }
                NexioLog.i(TAG, "requestPermission result ok=$ok names=${perms.map { it.name }}")
                permissionGranted.set(ok)
                if (ok) {
                    doPush(reason, scheduleName, id, onResult)
                } else {
                    pushAnyway(reason, scheduleName, id, onResult, checkError)
                }
            }
            .addOnFailureListener { e ->
                NexioLog.w(TAG, "requestPermission fail: ${e.message}")
                recordExport("permission_request_failed") { "reason=$reason; node=$id; error=${e.message}" }
                pushAnyway(reason, scheduleName, id, onResult, checkError ?: e.message)
            }
    }

    /** 查询和申请都给不出确定答案时，直接发一包：发得出去就没事，发不出去交给失败路径解释 */
    private fun pushAnyway(
        reason: String,
        scheduleName: String,
        id: String,
        onResult: ((WearableExportProgress) -> Unit)?,
        detail: String?,
    ) {
        NexioLog.i(TAG, "push anyway ($reason): permission state unknown, detail=$detail")
        recordExport("push_blind") { "reason=$reason; node=$id; detail=$detail" }
        doPush(reason, scheduleName, id, onResult)
    }

    /**
     * 延迟推一次。
     *
     * [scheduleName] 必须一路带下去：调用方（导出界面）明确指了「推哪张表」，
     * 定时器到点后重建包头时若丢掉这个名字，[WatchPayload] 会回退成
     * `repository.getCurrentScheduleId()` —— 手环收到的就不是用户选的那张表。
     */
    private fun schedulePush(delayMs: Long, reason: String, scheduleName: String = "") {
        val exec = scheduler ?: Executors.newSingleThreadScheduledExecutor().also { scheduler = it }
        recordExport("push_scheduled") { "reason=$reason; delay_ms=$delayMs" }
        exec.schedule({
            recordExport("push_timer_fired") { "reason=$reason; schedule=$scheduleName; pending=${pendingPush.get()}; forced=${reason in FORCED_PUSH_REASONS}" }
            // 无 pending 的强制原因（手表请求 / 节点就绪 / 上一次推送刚落地）也要推；
            // 其余情况下 pending 已被前面的 compareAndSet 吃掉，就说明没什么要补的。
            if (pendingPush.compareAndSet(true, false) || reason in FORCED_PUSH_REASONS) {
                recordPushState(reason, "stage=drain")
                ensurePermissionThenPush(reason, scheduleName)
            }
        }, delayMs, TimeUnit.MILLISECONDS)
    }

    private fun doPush(
        reason: String,
        scheduleName: String,
        id: String,
        onResult: ((WearableExportProgress) -> Unit)? = null,
    ) {
        recordExport("push_attempt") { "reason=$reason; node=$id; schedule=$scheduleName" }
        if (!pushing.compareAndSet(false, true)) {
            recordExport("queued") { "reason=$reason; schedule=$scheduleName; busy=true" }
            recordPushState(reason, "stage=busy; schedule=$scheduleName")
            // 上一次还没发完就记账重排，等它落地再补一次，避免连点「推送到手环」连发多包
            pendingPush.set(true)
            pendingScheduleName = scheduleName
            deliver(
                onResult,
                false,
                L("上一次推送还在进行，已排队，稍后自动补推", "The previous push is still in progress. Queued; it will be sent automatically later", "上一次推送還在進行，已排隊，稍後自動補推", "上一次推送還在進行，已排隊，稍後自動補推", "前回の送信がまだ進行中です。キューに追加し、後で自動的に再送します")(),
                WearableExportProgress.Stage.Pending,
            )
            return
        }
        try {
            // 真的开始发了，这个回调就用完了：留着它会让下一次自动同步排的队
            // 在重连时也弹「是否继续发送」，而那次根本没有用户在等。
            pendingConfirmSink = null
            val startPushAt = System.nanoTime()
            val repo = CourseRepository.getInstance()
            // v4 整表推送：一次下发完整学期（课程+周次规则+设置+节次时间+假期），
            // 手表自行推算任意日期。
            val payload = WatchPayload.buildFullJson(repo, appContext, scheduleName)
            // 真实字节数：中文载荷按字符数算会低估 1.5–2 倍，排查「到底超没超限」时这个数字很关键
            val payloadBytes = payload.toByteArray(Charsets.UTF_8).size
            // 包里真正写进去的课表名：scheduleName 为空时 WatchPayload 会回退成当前课表，
            // 只打入参看不出「手环收到的到底是哪张表」。
            val packedName = WatchPayload.scheduleNameOf(payload)
            pushedScheduleName = packedName
            recordExport("payload_built") { "reason=$reason; schedule=$scheduleName; packed=$packedName; bytes=$payloadBytes" }
            val api = messageApi ?: run {
                recordExport("message_api_unavailable") { "reason=$reason; node=$id" }
                releasePushSlot()
                deliver(
                    onResult,
                    false,
                    L("手环消息通道不可用", "Wearable message channel unavailable", "手環訊息通道不可用", "手環訊息通道不可用", "ウェアラブルのメッセージチャネルが利用できません")()
                )
                return
            }
            val launchTask = if (reason == REASON_MANUAL_EXPORT) launchWatchApp(id) else null
            // 用户显式导出时先把手环端叫起来：interconnect 随页面建立，不唤起就发，
            // 大概率撞上「通道还没连上」。手环端起来后自己会发 action=request，
            // 所以这一包即使丢了也会被补推带回来（见下面的失败分支）。
            val payloadNow = payload.toByteArray(Charsets.UTF_8)
            // 整包一次发的体积上限：超过就走分片（理由见 splitByUtf8Bytes）
            val chunked = payloadNow.size > SINGLE_MESSAGE_BYTES
            emit(
                onResult,
                WearableExportProgress(
                    fraction = null,
                    message = BackupStr.wearableExportConnectingN(payloadBytes / 1024),
                    stage = WearableExportProgress.Stage.Running,
                )
            )
            recordExport("send_dispatched") {
                "reason=$reason; node=$id; bytes=${payloadNow.size}; manual=${reason == REASON_MANUAL_EXPORT}; packed=$packedName; encoded_chars=${payload.length}; chunked=$chunked; single_limit=$SINGLE_MESSAGE_BYTES; watch_chunk=$receiverChunkCapable; elapsed_to_dispatch_ms=${(System.nanoTime() - startPushAt) / 1_000_000L}; ${launchTask?.let { taskEnvelope(it) } ?: "no_launch_task"}; ${packageDiagnostics(appContext)}"
            }
            val sendAt = System.nanoTime()

            // 单包与分片只在「怎么发」上不同：成功/失败收尾、补推、给用户看的原因完全共用。
            fun onSent(sdkNote: String) {
                NexioLog.i(TAG, "push ok ($reason), node=$id, bytes=$payloadBytes")
                recordExport("send_succeeded") { "reason=$reason; node=$id; bytes=${payloadNow.size}; packed=$packedName; elapsed_ms=${(System.nanoTime() - sendAt) / 1_000_000L}; $sdkNote" }
                // 推送槽在 sendMessage 成功落地后释放；放 finally 会在回调前清标记，导致合帧失效、连点多包。
                releasePushSlot()
                deliver(
                    onResult,
                    true,
                    BackupStr.wearableExportDoneN(payloadBytes / 1024),
                )
            }

            fun onFailed(e: Throwable, sdkNote: String) {
                NexioLog.w(TAG, "push fail ($reason), node=$id, bytes=$payloadBytes: ${e.message}")
                recordExport("send_failed") { "reason=$reason; node=$id; bytes=${payloadNow.size}; packed=$packedName; pushing_slot=${pushing.get()}; elapsed_ms=${(System.nanoTime() - sendAt) / 1_000_000L}; $sdkNote; ${exceptionDetail(e)}" }
                Log.e(TAG, "sendMessage failed", e)
                releasePushSlot()
                // 失败多半是「手环 App 不在前台，interconnect 没连上」。
                // 这里**不再**主动唤起手环端：唤起由用户点「导出到手环」时的那一次负责
                // （doPush 里 reason == REASON_MANUAL_EXPORT 的 launchWatchApp），
                // 失败后再拉起手环会把手环界面从用户手里抢走，而多数失败是通道瞬时问题。
                // 只保留一次不唤醒的重试 —— 补推的 reason 是 REASON_AFTER_LAUNCH，
                // 不在这个集合里，所以不会无限重试。
                if (reason in WAKE_ON_FAILURE_REASONS) {
                    deliver(
                        onResult,
                        false,
                        BackupStr.wearableExportRetrying(),
                        WearableExportProgress.Stage.Running,
                    )
                    // 补推这一包必须是「刚才用户选的那张表」，不能靠 scheduleName 为空回退当前表
                    schedulePush(LAUNCH_GRACE_MS, REASON_AFTER_LAUNCH, scheduleName)
                    return
                }
                explainFailure(payloadBytes, e.message ?: "", onResult)
            }

            if (chunked && !receiverChunkCapable) {
                // 手环没声明支持分片：多半是没换新 rpk。照发不误（否则大表永远过不去），
                // 但留一条，免得下次看到「手环收到一堆不认识的包」时又从头查。
                recordExport("chunk_without_capability") { "reason=$reason; bytes=${payloadNow.size}" }
            }

            if (chunked) {
                val parts = splitByUtf8Bytes(payload, CHUNK_TEXT_BYTES)
                emit(
                    onResult,
                    WearableExportProgress(
                        fraction = 0f,
                        message = BackupStr.wearableExportChunkNK(1, parts.size),
                        stage = WearableExportProgress.Stage.Running,
                    )
                )
                sendChunkAt(
                    api = api,
                    node = id,
                    parts = parts,
                    chunkId = newChunkId(),
                    index = 0,
                    totalChars = payload.length,
                    reason = reason,
                    sendAt = sendAt,
                    onPart = { index, total ->
                        emit(
                            onResult,
                            WearableExportProgress(
                                fraction = index.toFloat() / total.toFloat(),
                                message = BackupStr.wearableExportChunkNK(index + 1, total),
                                stage = WearableExportProgress.Stage.Running,
                            )
                        )
                    },
                    onSent = { note -> onSent(note) },
                    onFailed = { err, note -> onFailed(err, note) },
                )
            } else {
                emit(
                    onResult,
                    WearableExportProgress(
                        fraction = null,
                        message = BackupStr.wearableExportSending(),
                        stage = WearableExportProgress.Stage.Running,
                    )
                )
                val sendTask = api.sendMessage(id, payloadNow)
                recordExport("send_callback_registered") { "reason=$reason; node=$id; ${taskEnvelope(sendTask)}" }
                observeDiagnosticTask(sendTask)
                    .addOnSuccessListener { onSent(taskEnvelope(sendTask)) }
                    .addOnFailureListener { e -> onFailed(e, taskEnvelope(sendTask)) }
            }
        } catch (e: Exception) {
            NexioLog.w(TAG, "push error ($reason): ${e.message}")
            recordExport("exception") { "reason=$reason; stage=doPush; ${exceptionDetail(e)}" }
            releasePushSlot()
            deliver(onResult, false, L("推送异常：%s", "Push error: %s", "推送異常：%s", "推送異常：%s", "プッシュエラー：%s")(e.message))
        }
    }

    /**
     * 把整包 JSON 按 UTF-8 字节切段（不切断代理对），每段单独发一条消息。
     *
     * 为什么要分片：整包一次性 [MessageApi.sendMessage]，体积一大就被系统消息通道
     * **同步**拒收 —— 实测 38 KB 必挂、30 KB 级能过；表现是手环侧一个字都收不到，
     * 手机侧 2–9 ms 就回调失败，而 Status 码不在 SDK 已知集合里，[ExceptionUtil]
     * 只能兜一句 `sendMessage failed`（真实码被吞了）。切成几 KB 一片可绕开阈值；
     * 失败时 `i/n` 还能说明「第几片死在路上」，把问题定位到一个 3 KB 窗口。
     */
    private fun splitByUtf8Bytes(text: String, maxBytes: Int): List<String> {
        if (text.isEmpty()) return listOf("")
        val out = ArrayList<String>()
        var start = 0
        var bytes = 0
        var i = 0
        while (i < text.length) {
            val hasPair = Character.isHighSurrogate(text[i]) &&
                i + 1 < text.length && Character.isLowSurrogate(text[i + 1])
            val codePoint = if (hasPair) Character.toCodePoint(text[i], text[i + 1]) else text[i].code
            val width = when {
                codePoint < 0x80 -> 1
                codePoint < 0x800 -> 2
                codePoint < 0x10000 -> 3
                else -> 4
            }
            if (bytes + width > maxBytes && i > start) {
                out.add(text.substring(start, i))
                start = i
                bytes = 0
            }
            bytes += width
            i += Character.charCount(codePoint)
        }
        if (start < text.length) out.add(text.substring(start))
        return out
    }

    private fun newChunkId(): String = "c" + System.currentTimeMillis().toString(36)

    /**
     * 顺序发第 [index] 片，成功后再发下一片。
     *
     * 串行是必须的：小米 interconnect 不保证顺序，且上一片失败就说明通道已断，
     * 继续灌只会让手环端反复报传输错误。
     */
    private fun sendChunkAt(
        api: MessageApi,
        node: String,
        parts: List<String>,
        chunkId: String,
        index: Int,
        totalChars: Int,
        reason: String,
        sendAt: Long,
        onPart: ((index: Int, total: Int) -> Unit)? = null,
        onSent: (String) -> Unit,
        onFailed: (Throwable, String) -> Unit,
    ) {
        if (index >= parts.size) {
            onSent("chunked=true; chunks=${parts.size}; chunk_id=$chunkId")
            return
        }
        onPart?.invoke(index, parts.size)
        val envelope = JSONObject()
            .put("protocol", PROTOCOL)
            .put("action", ACTION_CHUNK)
            .put("chunk", JSONObject().put("id", chunkId).put("i", index).put("n", parts.size).put("total", totalChars))
            .put("text", parts[index])
        val body = envelope.toString().toByteArray(Charsets.UTF_8)
        recordExport("chunk_send") { "reason=$reason; node=$node; id=$chunkId; i=${index + 1}/${parts.size}; bytes=${body.size}; total_chars=$totalChars" }
        val task = api.sendMessage(node, body)
        observeDiagnosticTask(task)
            .addOnSuccessListener {
                sendChunkAt(api, node, parts, chunkId, index + 1, totalChars, reason, sendAt, onPart, onSent, onFailed)
            }
            .addOnFailureListener { e ->
                recordExport("chunk_send_failed") { "reason=$reason; node=$node; id=$chunkId; i=${index + 1}/${parts.size}; bytes=${body.size}; elapsed_ms=${(System.nanoTime() - sendAt) / 1_000_000L}; ${exceptionDetail(e)}" }
                onFailed(e, "chunked=true; failed_at=${index + 1}/${parts.size}; bytes=${body.size}; chunk_id=$chunkId")
            }
    }

    /**
     * 推送失败时给出可执行的原因，而不是一句「推送失败」。
     *
     * 手环收不到推送有三类原因，用户动作各不相同：
     * 1. 手环没装 / 装的是别的包 —— `isWearAppInstalled` 可直接判定；
     * 2. 装了但没在前台（interconnect 随页面建立）—— 只能提示用户在手环上打开 Nexio；
     * 3. 签名 / 包名不一致 —— sendMessage 直接失败且无可读信息，只能提示装配套版本。
     *
     * 这里**不**主动唤起手环端：唤起只在用户点「导出到手环」时做一次（见 [doPush]），
     * 走到这里说明该唤醒已经发生过或这本来就是自动同步，再拉一次只会抢用户前台。
     */
    private fun explainFailure(
        bytes: Int,
        detail: String,
        onResult: ((WearableExportProgress) -> Unit)? = null,
    ) {
        val pkg = appContext.packageName
        val node = nodeApi
        val suffix = if (detail.isBlank()) "" else L("（%s）", " (%s)", "（%s）", "（%s）", "（%s）")(detail)
        // 先看是不是体积问题：这一条最确定（自己算出来的字节数），不用问系统
        if (bytes > WatchPayload.MAX_PAYLOAD_BYTES) {
            NexioLog.w(TAG, "push fail ($detail): payload ${bytes}B over limit ${WatchPayload.MAX_PAYLOAD_BYTES}B")
            recordExport("payload_over_limit") { "bytes=$bytes; limit=${WatchPayload.MAX_PAYLOAD_BYTES}; error=$detail" }
            deliver(
                onResult,
                false,
                L("课表数据 %d KB 超过单包上限 %d KB，请精简课程或调休后再推", "Schedule data %d KB exceeds the %d KB single-packet limit. Simplify courses or adjust the schedule, then try again", "課表資料 %d KB 超過單一封包上限 %d KB，請精簡課程或調整課表後再推送", "課表數據 %d KB 超過單一包裝上限 %d KB，請精簡課程或調整課表後再推送", "時間割データ %d KB が単一パケット上限 %d KB を超えています。授業を減らすか時間割を調整してから再送してください")(bytes / 1024, WatchPayload.MAX_PAYLOAD_BYTES / 1024),
            )
            return
        }
        if (node == null) {
            NexioLog.w(TAG, "push fail ($detail): node api unavailable")
            recordExport("node_api_unavailable") { "bytes=$bytes; error=$detail" }
            deliver(
                onResult,
                false,
                L("推送失败%s，请在手环上打开 Nexio 后重试", "Push failed%s. Open Nexio on the wearable and try again", "推送失敗%s，請在手環上開啟 Nexio 後重試", "推送失敗%s，請在手環上開啟 Nexio 後重試", "送信に失敗しました%s。ウェアラブルで Nexio を開いてから再試行してください")(suffix)
            )
            return
        }
        node.isWearAppInstalled(pkg)
            .addOnSuccessListener { installed ->
                recordExport("wear_app_checked") { "node=$nodeId; installed=$installed; requested_package=$pkg; device_manager_permission=$permissionGranted; ${packageDiagnostics(appContext)}" }
                if (!installed) {
                    NexioLog.w(TAG, "wear app not installed: $pkg")
                    recordExport("wear_app_not_installed") { "node=$nodeId; app_package=$pkg; error=$detail" }
                    deliver(
                        onResult,
                        false,
                        L("手环上未安装 Nexio 手环版，请先用小米运动健康安装", "The Nexio wearable app is not installed. Install it with the 小米运动健康 app first", "手環上未安裝 Nexio 手環版，請先用小米運動健康安裝", "手環上未安裝 Nexio 手環版，請先用小米運動健康安裝", "ウェアラブルに Nexio ウェアラブル版がインストールされていません。先に小米運動健康でインストールしてください")()
                    )
                    return@addOnSuccessListener
                }
                deliver(
                    onResult,
                    false,
                    L("推送失败%s，请在手环上打开 Nexio 后重试", "Push failed%s. Open Nexio on the wearable and try again", "推送失敗%s，請在手環上開啟 Nexio 後重試", "推送失敗%s，請在手環上開啟 Nexio 後重試", "送信に失敗しました%s。ウェアラブルで Nexio を開いてから再試行してください")(suffix),
                )
            }
            .addOnFailureListener { e ->
                NexioLog.w(TAG, "wear app check fail: ${e.message}")
                recordExport("wear_app_check_failed") { "node=$nodeId; ${exceptionDetail(e)}" }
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
        recordPushState("release", "stage=slot_released")
        if (pendingPush.get()) {
            // 排队的可能是「用户刚选的那张表」，补推要接着用它，不能回退成当前表
            schedulePush(0L, REASON_PUSH_DRAINED, pendingScheduleName)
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
     * @return SDK 唤起任务（无法发起时为 null），由调用方监听结果；任务派发不代表手环端一定打开了
     */
    private fun launchWatchApp(id: String?): Task<Void>? {
        val node = nodeApi ?: run {
            recordExport("launch_watch_app") { "node=${id ?: "none"}; launched=false; reason=node_api_unavailable" }
            return null
        }
        val target = id ?: run {
            recordExport("launch_watch_app") { "node=none; launched=false; reason=node_id_missing" }
            return null
        }
        val ok = runCatching {
            val task = node.launchWearApp(target, watchLaunchUri())
            recordExport("launch_requested") { "node=$target; uri=${watchLaunchUri()}; envelope=${taskEnvelope(task)}" }
            observeDiagnosticTask(task)
                .addOnSuccessListener { recordExport("launch_succeeded") { "node=$target; ${taskEnvelope(task)}" } }
                .addOnFailureListener { e ->
                    recordExport("launch_failed") { "node=$target; ${taskEnvelope(task)}; ${exceptionDetail(e)}" }
                }
        }.getOrElse { e ->
            recordExport("launch_call_exception") { "node=$target; ${exceptionDetail(e)}" }
            return null
        }
        return ok
    }

    private fun tryResolveNode() {
        val api = nodeApi ?: return
        try {
            observeDiagnosticTask(api.connectedNodes)
                .addOnSuccessListener { nodes ->
                    val first = nodes?.firstOrNull()
                    if (first != null) {
                        val changed = nodeId != first.id
                        nodeId = first.id
                        recordPushState("node-ready", "stage=node_resolved; changed=$changed; nodes_count=${nodes?.size}; node_name_present=${!first.name.isNullOrBlank()}; node_name_matches_id=${first.name == first.id}")
                        NexioLog.i(TAG, "node ready: ${first.id} changed=$changed pending=${pendingPush.get()}")
                        bindMessageListener(first.id)
                        // 连上后补推排队的课表。
                        //
                        // 但「用户手动导出时排的队」不能擅自发：那个弹窗可能早被关掉，
                        // 用户也可能已经改主意了。以前这里无条件补推，弹窗关掉后
                        // 进度回调只交给 null，界面就永远停在「已排队」—— 看起来像无限加载，
                        // 实际上包已经发出去了好几遍。现在改成交回弹窗、等用户确认。
                        val confirmSink = pendingConfirmSink
                        if (confirmSink != null && pendingPush.get()) {
                            val firstTime = awaitingConfirm.compareAndSet(false, true)
                            if (firstTime) {
                                recordPushState("node-ready", "stage=awaiting_confirm; schedule=$pendingScheduleName")
                                NexioLog.i(TAG, "node ready, awaiting user confirm: schedule=$pendingScheduleName")
                            }
                            // 每次都重发这份状态：旋转屏幕 / 进程被回收会让界面把等待态丢掉，
                            // 再发一次同样的它不会引起重组，却能让弹窗自己回来。
                            emit(
                                confirmSink,
                                WearableExportProgress(
                                    fraction = null,
                                    message = BackupStr.wearableExportAwaitConfirm(),
                                    stage = WearableExportProgress.Stage.AwaitingConfirm,
                                )
                            )
                        } else if (!awaitingConfirm.get() && (changed || pendingPush.get())) {
                            ensurePermissionThenPush("node-ready", pendingScheduleName)
                        }
                    } else {
                        NexioLog.w(TAG, "connectedNodes empty")
                        recordExport("node_empty") { "reason=connectedNodes empty" }
                        nodeId = null
                    }
                }
                .addOnFailureListener { e ->
                    NexioLog.w(TAG, "getConnectedNodes fail: ${e.message}")
                    recordExport("node_query_failed") { exceptionDetail(e) }
                }
        } catch (e: Exception) {
            NexioLog.w(TAG, "tryResolveNode fail: ${e.message}")
            recordExport("node_resolve_exception") { exceptionDetail(e) }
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
            val registered = observeDiagnosticTask(api.addListener(id, messageListener))
            recordExport("listener_registration") { "node=$id; envelope=${taskEnvelope(registered)}" }
            registered
                .addOnSuccessListener {
                    NexioLog.i(TAG, "message listener bound: $id")
                    recordExport("listener_bound") { "node=$id; successful=${registered.isSuccessful}" }
                }
                .addOnFailureListener { e ->
                    // 已注册属正常（重连/重复 bind），不刷警告
                    val msg = e.message ?: ""
                    if (msg.contains("registered")) {
                        NexioLog.i(TAG, "message listener already bound")
                        recordExport("listener_already_bound") { "node=$id; ${exceptionDetail(e)}" }
                    } else {
                        NexioLog.w(TAG, "bind listener fail: $msg")
                        recordExport("listener_bind_failed") { "node=$id; ${exceptionDetail(e)}" }
                    }
                }
        } catch (e: Exception) {
            NexioLog.w(TAG, "bind listener error: ${e.message}")
            recordExport("listener_bind_exception") { "node=$id; ${exceptionDetail(e)}" }
        }
    }

    private fun startNodeWatcher() {
        val exec = scheduler ?: Executors.newSingleThreadScheduledExecutor().also { scheduler = it }
        exec.scheduleWithFixedDelay({
            tryResolveNode()
        }, 5, 30, TimeUnit.SECONDS)
    }
}
