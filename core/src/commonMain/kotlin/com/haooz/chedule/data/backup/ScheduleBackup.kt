package com.haooz.chedule.data.backup

import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import com.haooz.chedule.data.platform.HttpTimeouts
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.createHttpService
import com.haooz.chedule.data.platform.displayText
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.synchronizedOn
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.util.formatCompactStamp
import com.haooz.chedule.data.util.formatDisplayDateTime
import com.haooz.chedule.data.util.jsonToPlainValue
import com.haooz.chedule.data.util.parseCompactStamp
import com.haooz.chedule.data.util.parseJsonElement
import com.haooz.chedule.data.util.parseJsonObject
import com.haooz.chedule.data.util.toJsonElement
import kotlin.concurrent.Volatile
import kotlin.io.encoding.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// 课表备份：SyncManager 负责手动备份/恢复状态，WebDavManager 负责 WebDAV 传输。
// 备份格式由全量序列化入口决定；prefs 键名与备份字段须保持兼容。

// ── 1. 同步管理器 ───────────────────────────────────────────

/** 同步管理器 - 备份/恢复（单例） */
class SyncManager private constructor() {

    companion object {
        private const val TAG = "SyncManager"

        @Volatile
        private var INSTANCE: SyncManager? = null

        private val lock = Any()

        fun getInstance(): SyncManager {
            return INSTANCE ?: synchronizedOn(lock) {
                INSTANCE ?: SyncManager().also { INSTANCE = it }
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private var repository: CourseRepository? = null
    private var webDavManager: WebDavManager? = null

    var onSyncCompleted: (() -> Unit)? = null

    private val _syncState = MutableStateFlow<SyncOperationState>(SyncOperationState.Idle)
    val syncState = _syncState.asStateFlow()

    sealed class SyncOperationState {
        data object Idle : SyncOperationState()
        data object Running : SyncOperationState()
        data class BackupSuccess(val backupId: String) : SyncOperationState()
        data class RestoreSuccess(val backupTime: String) : SyncOperationState()
        data class Error(val message: String) : SyncOperationState()
    }

    fun start(repository: CourseRepository, webDavManager: WebDavManager) {
        this.repository = repository
        this.webDavManager = webDavManager
        NexioLog.d(TAG, "SyncManager started")
    }

    suspend fun backupNow(): SyncOperationState {
        val mgr = webDavManager ?: return SyncOperationState.Error(displayText("未初始化", "Not initialized", "未初始化", "未初始化", "未初期化"))
        val repo = repository ?: return SyncOperationState.Error(displayText("未初始化", "Not initialized", "未初始化", "未初始化", "未初期化"))
        if (!mgr.isConfigured()) return SyncOperationState.Error(displayText("请先配置 WebDAV 服务器", "Please configure the WebDAV server first", "請先設定 WebDAV 伺服器", "請先設定 WebDAV 伺服器", "先に WebDAV サーバーを設定してください"))
        if (_syncState.value is SyncOperationState.Running) return SyncOperationState.Error(displayText("正在执行操作，请稍候", "An operation is in progress, please wait", "正在執行操作，請稍候", "正在執行操作，請稍候", "操作中です。しばらくお待ちください"))

        _syncState.value = SyncOperationState.Running
        NexioLog.d(TAG, "Starting backup...")

        try {
            val result = mgr.backupAllData(repo)

            when (result) {
                is BackupResult.Success -> {
                    _syncState.value = SyncOperationState.BackupSuccess(result.backupId)
                    onSyncCompleted?.invoke()
                    NexioLog.d(TAG, "Backup completed: ${result.backupId}")
                }
                is BackupResult.Error -> {
                    _syncState.value = SyncOperationState.Error(result.message)
                    NexioLog.e(TAG, "Backup failed: ${result.message}")
                }
            }
        } catch (e: Exception) {
            _syncState.value = SyncOperationState.Error("${displayText("备份异常", "Backup error", "備份異常", "備份異常", "バックアップエラー")}: ${e.message}")
            NexioLog.e(TAG, "Backup exception", e)
        }

        return _syncState.value
    }

    suspend fun restoreNow(): SyncOperationState {
        val mgr = webDavManager ?: return SyncOperationState.Error(displayText("未初始化", "Not initialized", "未初始化", "未初始化", "未初期化"))
        val repo = repository ?: return SyncOperationState.Error(displayText("未初始化", "Not initialized", "未初始化", "未初始化", "未初期化"))
        if (!mgr.isConfigured()) return SyncOperationState.Error(displayText("请先配置 WebDAV 服务器", "Please configure the WebDAV server first", "請先設定 WebDAV 伺服器", "請先設定 WebDAV 伺服器", "先に WebDAV サーバーを設定してください"))
        if (_syncState.value is SyncOperationState.Running) return SyncOperationState.Error(displayText("正在执行操作，请稍候", "An operation is in progress, please wait", "正在執行操作，請稍候", "正在執行操作，請稍候", "操作中です。しばらくお待ちください"))

        _syncState.value = SyncOperationState.Running
        NexioLog.d(TAG, "Starting restore...")

        try {
            val result = mgr.restoreLatestBackup(repo)

            when (result) {
                is RestoreResult.Success -> {
                    _syncState.value = SyncOperationState.RestoreSuccess(result.backupTime)
                    onSyncCompleted?.invoke()
                    NexioLog.d(TAG, "Restore completed from ${result.backupTime}")
                }
                is RestoreResult.Error -> {
                    _syncState.value = SyncOperationState.Error(result.message)
                    NexioLog.e(TAG, "Restore failed: ${result.message}")
                }
            }
        } catch (e: Exception) {
            _syncState.value = SyncOperationState.Error("${displayText("恢复异常", "Restore error", "還原異常", "還原異常", "復元エラー")}: ${e.message}")
            NexioLog.e(TAG, "Restore exception", e)
        }

        return _syncState.value
    }

    fun resetState() {
        _syncState.value = SyncOperationState.Idle
    }
}

// ── 2. WebDAV 备份 ───────────────────────────────────────────

/** WebDAV 备份/恢复管理器 */
class WebDavManager(
    /** 恢复成功后通知平台侧刷新提醒（构造时注入，避免 `:core` 反向依赖 `:app`）。 */
    private val onHolidayDataChanged: () -> Unit = {},
) {

    private val configPrefs = AppStorage.store("webdav_config")

    /** 超时对齐迁移前：connect 10s / read 30s，不设整体 callTimeout；internal 便于测试注入假实现。 */
    internal var http: HttpService = createHttpService(
        HttpTimeouts(connectSeconds = 10, readSeconds = 30),
    )

    companion object {
        private const val TAG = "WebDavManager"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"
        /** 自定义路径键；老用户无此键时走 [DEFAULT_REMOTE_PATH]。 */
        private const val KEY_REMOTE_PATH = "remote_path"
        private const val KEY_LAST_SYNC_TIME = "last_sync_time"
        private const val BACKUP_FILE_PREFIX = "backup_"
        private const val BACKUP_FILE_SUFFIX = ".json"

        /** 从未设置过路径时的兜底值：迁移前的两级目录，保证老用户的云端备份还能读到。 */
        const val DEFAULT_REMOTE_PATH = "NexioSchedule/backups"

        /** 标准 PROPFIND 请求体：显式声明 prop，避免部分 NAS 返回 400。 */
        private val PROPFIND_BODY = """
            <?xml version="1.0" encoding="utf-8"?>
            <d:propfind xmlns:d="DAV:">
              <d:prop>
                <d:displayname/>
                <d:resourcetype/>
                <d:getcontentlength/>
                <d:getlastmodified/>
              </d:prop>
            </d:propfind>
        """.trimIndent()

        /** 提取 `<...:href>` 文本：命名空间前缀不限于 d，多种前缀都出现过。 */
        private val HREF_REGEX = Regex(
            """<(?:[A-Za-z_][\w.-]*:)?href\b[^>]*>\s*([^<]+?)\s*</(?:[A-Za-z_][\w.-]*:)?href\s*>""",
            RegexOption.IGNORE_CASE,
        )
    }

    var serverUrl: String
        get() = configPrefs.getString(KEY_SERVER_URL, "")
        set(value) = configPrefs.edit { putString(KEY_SERVER_URL, value.trimEnd('/')) }

    var username: String
        get() = configPrefs.getString(KEY_USERNAME, "")
        set(value) = configPrefs.edit { putString(KEY_USERNAME, value) }

    var password: String
        get() = configPrefs.getString(KEY_PASSWORD, "")
        set(value) = configPrefs.edit { putString(KEY_PASSWORD, value) }

    /**
     * 远端备份目录，相对 [serverUrl]；空串表示根目录，未设置过走 [DEFAULT_REMOTE_PATH]。
     * 备份只按文件名识别，目录名不构成读取约束。
     */
    var remotePath: String
        get() = if (configPrefs.contains(KEY_REMOTE_PATH)) {
            configPrefs.getString(KEY_REMOTE_PATH, "")
        } else {
            DEFAULT_REMOTE_PATH
        }
        set(value) = configPrefs.edit { putString(KEY_REMOTE_PATH, normalizeRemotePath(value)) }

    var lastSyncTime: Long
        get() = configPrefs.getLong(KEY_LAST_SYNC_TIME, 0L)
        set(value) = configPrefs.edit { putLong(KEY_LAST_SYNC_TIME, value) }

    fun isConfigured(): Boolean = serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank()

    /** Basic 认证头：`Basic ` + base64("user:pass")。 */
    private fun authHeader(): String = basicAuthHeader(username, password)

    /** 备份目录的完整 URL（逐段百分号编码，中文路径可用）。 */
    fun backupDirUrl(): String = resolveWebDavDirUrl(serverUrl, remotePath)

    private fun backupFileUrl(backupId: String) = "${backupDirUrl()}/$backupId$BACKUP_FILE_SUFFIX"

    private fun authHeaders(extra: Map<String, String> = emptyMap()): Map<String, String> =
        mapOf("Authorization" to authHeader()) + extra

    // ============ WebDAV 基础操作 ============

    /** 集合 URL 补尾斜杠：否则 301 会被 OkHttp 把 PROPFIND 降级成 GET，导致列表解析为空。 */
    private fun collectionUrl(url: String): String = if (url.endsWith("/")) url else "$url/"

    private suspend fun propfind(url: String, depth: String): HttpResult = http.request(
        method = "PROPFIND",
        url = collectionUrl(url),
        body = PROPFIND_BODY,
        contentType = "application/xml; charset=utf-8",
        headers = authHeaders(mapOf("Depth" to depth)),
    )

    /** PROPFIND 的响应体必须是 multistatus（HTML 目录页说明请求被重定向成了 GET）。 */
    private fun isDavMultistatus(body: String): Boolean =
        body.isBlank() || body.contains("multistatus", ignoreCase = true)

    /** 探测备份目录本身，自定义路径填错时立即报错，而非等到备份时。 */
    suspend fun testConnection(): Result<String> = withContext(ioDispatcher) {
        try {
            val authFail = Result.failure<String>(Exception(displayText("认证失败，请检查用户名和密码", "Authentication failed. Please check your username and password", "驗證失敗，請檢查使用者名稱與密碼", "驗證失敗，請檢查用戶名稱與密碼", "認証に失敗しました。ユーザー名とパスワードを確認してください")))
            val dir = backupDirUrl()
            val response = propfind(dir, depth = "0")
            when {
                response.isSuccessful && !isDavMultistatus(response.text) ->
                    Result.failure(Exception(displayText("服务器返回的不是 WebDAV 响应，请确认地址指向 WebDAV 目录", "The server did not return a WebDAV response. Please confirm the address points to a WebDAV directory", "伺服器回傳的不是 WebDAV 回應，請確認網址指向 WebDAV 目錄", "伺服器回傳的不是 WebDAV 回應，請確認網址指向 WebDAV 目錄", "サーバーから WebDAV 応答が返されませんでした。アドレスが WebDAV ディレクトリを指していることを確認してください")))
                response.isSuccessful -> Result.success(displayText("连接成功", "Connection successful", "連線成功", "連接成功", "接続しました"))
                response.code == 401 -> authFail
                response.code == 403 -> Result.failure(Exception(displayText("无访问权限，请检查账号权限或备份路径", "Access denied. Please check your account permissions or the backup path", "無存取權限，請檢查帳號權限或備份路徑", "無存取權限，請檢查帳戶權限或備份路徑", "アクセス権限がありません。アカウントの権限またはバックアップ先を確認してください")))
                // 路径留空（= 直接放根目录）时两者是同一个 URL，没必要再探一次
                response.code == 404 && collectionUrl(dir) == collectionUrl(serverUrl) ->
                    Result.success(displayText("连接成功（目录将自动创建）", "Connection successful (the directory will be created automatically)", "連線成功（目錄將自動建立）", "連線成功（目錄將自動建立）", "接続成功（ディレクトリは自動的に作成されます）"))
                response.code == 404 -> {
                    // 再探根目录，区分「路径未建」与「地址错误」。
                    val root = propfind(serverUrl, depth = "0")
                    when {
                        root.isSuccessful || root.code == 404 || root.code == 405 ->
                            Result.success(displayText("连接成功（目录将自动创建）", "Connection successful (the directory will be created automatically)", "連線成功（目錄將自動建立）", "連線成功（目錄將自動建立）", "接続成功（ディレクトリは自動的に作成されます）"))
                        root.code == 401 -> authFail
                        // HttpResult 无 reason phrase，故省略
                        else -> Result.failure(Exception("${displayText("服务器返回", "Server returned", "伺服器回傳", "伺服器返回", "サーバーが返した値")}: ${root.code}"))
                    }
                }
                // HttpResult 无 reason phrase，故省略
                else -> Result.failure(Exception("${displayText("服务器返回", "Server returned", "伺服器回傳", "伺服器返回", "サーバーが返した値")}: ${response.code}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("${displayText("连接失败", "Connection failed", "連線失敗", "連線失敗", "接続に失敗しました")}: ${e.message}"))
        }
    }

    private suspend fun dirExists(url: String): Boolean =
        propfind(url, depth = "0").isSuccessful

    /** @param retries 与迁移前一致（共 3 次尝试，退避 1s、2s）。 */
    private suspend fun mkcol(url: String, retries: Int = 2): Boolean {
        var lastCode = -1
        for (attempt in 0..retries) {
            if (attempt > 0) {
                // 已在协程内，用 delay 而非阻塞 sleep
                delay(1000L * attempt)
            }
            val response = http.request(
                method = "MKCOL",
                // 集合地址带尾斜杠，避免服务端 301 后再把 MKCOL 改写成别的请求
                url = collectionUrl(url),
                headers = authHeaders(),
            )
            // 405 = 已存在（WebDAV 规范要求 MKCOL 对已存在资源返回 405）
            if (response.isSuccessful || response.code == 405) return true
            lastCode = response.code
        }
        NexioLog.w(TAG, "MKCOL 失败: $url -> $lastCode")
        return false
    }

    /**
     * 逐级确保备份目录存在：MKCOL 不递归，父目录缺失会返回 409。
     * @return 是否存在；false 非致命，部分网盘禁 MKCOL 但允许 PUT，调用方仍应尝试写入。
     */
    private suspend fun ensureBackupDir(): Boolean {
        for (url in remoteUrlChain()) {
            if (dirExists(url)) continue
            if (mkcol(url)) continue
            return false
        }
        return true
    }

    /** [serverUrl] 及其下每一级子目录的 URL，由浅到深。 */
    private fun remoteUrlChain(): List<String> {
        val base = serverUrl.trimEnd('/')
        val segments = normalizeRemotePath(remotePath).split('/').filter { it.isNotEmpty() }
        val chain = ArrayList<String>(segments.size + 1)
        var current = base
        chain.add(current)
        for (segment in segments) {
            current = "$current/${encodePathSegment(segment)}"
            chain.add(current)
        }
        return chain
    }

    // ============ 备份操作 ============

    suspend fun backupAllData(repository: CourseRepository): BackupResult = withContext(ioDispatcher) {
        try {
            // 目录建不出来不算致命：部分网盘禁 MKCOL 但允许直接 PUT，照样写一次再判成败。
            val dirReady = ensureBackupDir()

            val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
            val backupId = "$BACKUP_FILE_PREFIX${now.formatCompactStamp()}"
            val backupTime = now.formatDisplayDateTime()

            val allData = repository.exportAllPreferences()
            val backupData = mapOf(
                "version" to 1,
                "backupTime" to backupTime,
                "backupId" to backupId,
                "data" to allData
            )

            val json = toJsonElement(backupData).toString()
            val response = http.request(
                method = "PUT",
                url = backupFileUrl(backupId),
                body = json,
                contentType = "application/json",
                headers = authHeaders(),
            )

            if (response.isSuccessful) {
                lastSyncTime = Clock.System.now().toEpochMilliseconds()
                NexioLog.d(TAG, "Backup succeeded: $backupId")
                BackupResult.Success(backupId)
            } else {
                BackupResult.Error(
                    "${displayText("上传备份失败", "Failed to upload backup", "上傳備份失敗", "上傳備份失敗", "バックアップのアップロードに失敗しました")}: ${response.code}" +
                        if (dirReady) "" else displayText("，请确认备份路径存在且有写入权限", ". Please make sure the backup path exists and is writable", "，請確認備份路徑存在且有寫入權限", "，請確認備份路徑存在且有寫入權限", "。バックアップ先が存在し、書き込み権限があることを確認してください")
                )
            }
        } catch (e: Exception) {
            NexioLog.e(TAG, "Backup exception", e)
            BackupResult.Error("${displayText("备份异常", "Backup error", "備份異常", "備份異常", "バックアップエラー")}: ${e.message}")
        }
    }

    // ============ 恢复操作 ============

    suspend fun restoreLatestBackup(repository: CourseRepository): RestoreResult = withContext(
        ioDispatcher
    ) {
        try {
            val backups = listBackupsResult().getOrElse {
                return@withContext RestoreResult.Error(it.message ?: displayText("读取云端备份失败", "Failed to read cloud backup", "讀取雲端備份失敗", "讀取雲端備份失敗", "クラウドバックアップの読み取りに失敗しました"))
            }
            if (backups.isEmpty()) {
                return@withContext RestoreResult.Error(displayText("云端没有备份文件", "No backup files in the cloud", "雲端沒有備份檔案", "雲端沒有備份檔案", "クラウドにバックアップファイルがありません"))
            }

            val latest = backups.maxByOrNull { it.backupId }
                ?: return@withContext RestoreResult.Error(displayText("无法获取最新备份", "Unable to get the latest backup", "無法取得最新備份", "無法取得最新備份", "最新のバックアップを取得できません"))

            val response = http.request(
                method = "GET",
                url = backupFileUrl(latest.backupId),
                headers = authHeaders(),
            )

            when {
                response.isSuccessful -> {
                    val body = response.text.ifEmpty { "{}" }
                    val root = runCatching {
                        @Suppress("UNCHECKED_CAST")
                        jsonToPlainValue(parseJsonObject(body)) as? Map<String, Any>
                    }.getOrNull() ?: emptyMap()

                    // 拆云端封装 + 旧格式归一化收敛在 BackupLegacyCompat，与本机文件恢复同口径
                    val data = normalizeBackupRoot(root)

                    if (data.isEmpty()) {
                        return@withContext RestoreResult.Error(displayText("备份数据为空", "Backup data is empty", "備份資料為空", "備份資料為空", "バックアップデータが空です"))
                    }

                    // 与本机文件恢复同一条路径：结构校验 → 日历授权闸 → 写表 → 逐条写日历
                    restoreFullBackup(data, repository)
                    onHolidayDataChanged()
                    lastSyncTime = Clock.System.now().toEpochMilliseconds()
                    NexioLog.d(TAG, "Restore succeeded from ${latest.backupTime}")
                    RestoreResult.Success(latest.backupTime)
                }
                response.code == 404 -> RestoreResult.Error(displayText("备份文件不存在", "Backup file does not exist", "備份檔案不存在", "備份檔案不存在", "バックアップファイルが存在しません"))
                else -> RestoreResult.Error("${displayText("下载备份失败", "Failed to download backup", "下載備份失敗", "下載備份失敗", "バックアップのダウンロードに失敗しました")}: ${response.code}")
            }
        } catch (e: Exception) {
            NexioLog.e(TAG, "Restore exception", e)
            RestoreResult.Error("${displayText("恢复异常", "Restore error", "還原異常", "還原異常", "復元エラー")}: ${e.message}")
        }
    }

    /** 下载指定备份的 data 段，只解析不写库，供恢复前预览。 */
    suspend fun downloadBackupData(backupId: String): Result<Map<String, Any>> = withContext(ioDispatcher) {
        try {
            val response = http.request(
                method = "GET",
                url = backupFileUrl(backupId),
                headers = authHeaders(),
            )
            if (!response.isSuccessful) {
                return@withContext Result.failure<Map<String, Any>>(
                    Exception(
                        if (response.code == 404) displayText("备份文件不存在", "Backup file does not exist", "備份檔案不存在", "備份檔案不存在", "バックアップファイルが存在しません")
                        else "${displayText("下载备份失败", "Failed to download backup", "下載備份失敗", "下載備份失敗", "バックアップのダウンロードに失敗しました")}: ${response.code}"
                    )
                )
            }
            val body = response.text.ifEmpty { "{}" }
            val root = runCatching {
                @Suppress("UNCHECKED_CAST")
                jsonToPlainValue(parseJsonObject(body)) as? Map<String, Any>
            }.getOrNull() ?: emptyMap()
            val data = normalizeBackupRoot(root)
            if (data.isEmpty()) Result.failure(Exception(displayText("备份数据为空", "Backup data is empty", "備份資料為空", "備份資料為空", "バックアップデータが空です"))) else Result.success(data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** 按指定记录恢复；[restoreLatestBackup] 仍保持「只取最新一份」的原有语义。 */
    suspend fun restoreBackup(backupId: String, repository: CourseRepository): RestoreResult =
        withContext(ioDispatcher) {
            val data = downloadBackupData(backupId).getOrElse {
                return@withContext RestoreResult.Error(it.message ?: displayText("下载备份失败", "Failed to download backup", "下載備份失敗", "下載備份失敗", "バックアップのダウンロードに失敗しました"))
            }
            try {
                restoreFullBackup(data, repository)
                onHolidayDataChanged()
                lastSyncTime = Clock.System.now().toEpochMilliseconds()
                RestoreResult.Success(BackupInfo(backupId, "").backupTime)
            } catch (e: Exception) {
                NexioLog.e(TAG, "Restore exception", e)
                RestoreResult.Error("${displayText("恢复异常", "Restore error", "還原異常", "還原異常", "復元エラー")}: ${e.message}")
            }
        }

    // ============ 备份列表 ============

    /** 只要列表本身；失败时按「空列表」处理，调用方拿不到失败原因。 */
    suspend fun listBackups(): List<BackupInfo> = listBackupsResult().getOrDefault(emptyList())

    /** 列出云端备份并保留失败原因，供 UI 区分「空目录」与「请求/认证失败」。 */
    suspend fun listBackupsResult(): Result<List<BackupInfo>> = withContext(ioDispatcher) {
        try {
            val response = propfind(backupDirUrl(), depth = "1")
            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    Exception("${displayText("服务器返回", "Server returned", "伺服器回傳", "伺服器返回", "サーバーが返した値")}: ${response.code}")
                )
            }
            if (!isDavMultistatus(response.text)) {
                return@withContext Result.failure(
                    Exception("服务器返回的不是 WebDAV 响应，请确认地址指向 WebDAV 目录")
                )
            }

            val backups = mutableListOf<BackupInfo>()
            for (match in HREF_REGEX.findAll(response.text)) {
                // href 可能是绝对地址、带查询串或百分号编码；只取最后一段文件名
                val fileName = match.groupValues[1]
                    .substringBefore('?')
                    .substringAfterLast('/')
                if (fileName.startsWith(BACKUP_FILE_PREFIX) && fileName.endsWith(BACKUP_FILE_SUFFIX)) {
                    backups.add(
                        BackupInfo(
                            backupId = fileName.removeSuffix(BACKUP_FILE_SUFFIX),
                            fileName = fileName,
                        )
                    )
                }
            }
            Result.success(backups)
        } catch (e: Exception) {
            NexioLog.e(TAG, "List backups exception", e)
            Result.failure(Exception("读取云端备份失败: ${e.message}"))
        }
    }

    suspend fun deleteBackup(backupId: String): Result<Unit> = withContext(ioDispatcher) {
        try {
            val response = http.request(
                method = "DELETE",
                url = backupFileUrl(backupId),
                headers = authHeaders(),
            )
            if (response.isSuccessful || response.code == 404) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("删除备份失败: ${response.code}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("删除备份异常: ${e.message}"))
        }
    }
}

/** Basic 认证头：`Basic ` + base64("user:pass")，用 stdlib 的 [kotlin.io.encoding.Base64]。 */
internal fun basicAuthHeader(username: String, password: String): String =
    "Basic " + Base64.encode("$username:$password".encodeToByteArray())

/**
 * 归一化远端路径：去首尾斜杠、合并重复斜杠、剥掉误粘贴的完整 URL。
 * 空串是合法值（服务器根目录），默认路径兜底放在读取侧按键是否存在判断。
 */
fun normalizeRemotePath(raw: String): String {
    var value = raw.trim()
    val lower = value.lowercase()
    for (scheme in arrayOf("https://", "http://")) {
        if (lower.startsWith(scheme)) {
            // 用户整段 WebDAV 地址粘进来了 → 只留路径部分（`substringAfter` 无斜杠时返回空串）
            value = value.substring(scheme.length).substringAfter('/', "")
            break
        }
    }
    return value.split('/').filter { it.isNotBlank() }.joinToString("/") { it.trim() }
}

/** 把 [serverUrl] 与 [remotePath] 拼成备份目录 URL：路径逐段百分号编码，中文目录名可用。 */
fun resolveWebDavDirUrl(serverUrl: String, remotePath: String): String {
    val base = serverUrl.trim().trimEnd('/')
    val segments = normalizeRemotePath(remotePath).split('/').filter { it.isNotEmpty() }
    if (segments.isEmpty()) return base
    return buildString {
        append(base)
        for (segment in segments) {
            append('/')
            append(encodePathSegment(segment))
        }
    }
}

private const val HEX_DIGITS = "0123456789ABCDEF"

/**
 * 对路径段做百分号编码，保留 RFC 3986 unreserved 字符；跨平台故不用平台 API。
 * 已是 `%XX` 的序列不二次编码。
 */
internal fun encodePathSegment(segment: String): String {
    val bytes = segment.encodeToByteArray()
    val out = StringBuilder(bytes.size)
    var i = 0
    while (i < bytes.size) {
        val b = bytes[i].toInt() and 0xFF
        val c = b.toChar()
        when {
            c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' ||
                c == '-' || c == '.' || c == '_' || c == '~' -> out.append(c)
            c == '%' && i + 2 < bytes.size &&
                isHexByte(bytes[i + 1]) && isHexByte(bytes[i + 2]) -> {
                out.append(c)
                    .append((bytes[i + 1].toInt() and 0xFF).toChar())
                    .append((bytes[i + 2].toInt() and 0xFF).toChar())
                i += 2
            }
            else -> out.append('%').append(HEX_DIGITS[b shr 4]).append(HEX_DIGITS[b and 0x0F])
        }
        i++
    }
    return out.toString()
}

private fun isHexByte(byte: Byte): Boolean {
    val v = byte.toInt() and 0xFF
    return v in '0'.code..'9'.code || v in 'A'.code..'F'.code || v in 'a'.code..'f'.code
}

data class BackupInfo(
    val backupId: String,
    val fileName: String
) {
    val backupTime: String
        get() {
            return try {
                val id = backupId.removePrefix("backup_")
                // 解析 yyyyMMdd_HHmmss，格式化成 yyyy-MM-dd HH:mm:ss
                parseCompactStamp(id)?.formatDisplayDateTime() ?: id
            } catch (_: Exception) {
                backupId
            }
        }
}

sealed class BackupResult {
    data class Success(val backupId: String) : BackupResult()
    data class Error(val message: String) : BackupResult()
}

sealed class RestoreResult {
    data class Success(val backupTime: String) : RestoreResult()
    data class Error(val message: String) : RestoreResult()
}

internal fun <T> withValidatedFullScheduleBackup(
    data: Map<String, Any>,
    legacyScheduleId: String? = null,
    restore: (Map<String, HolidayManager.BackupData>) -> T,
): T {
    validateFullScheduleBackupStructure(data)
    val holidayBackup = HolidayManager.decodeAllSchedulesBackupData(data, legacyScheduleId)
    return restore(holidayBackup)
}

/** 对应 Gson 的 `x?.isJsonPrimitive == true && x.asJsonPrimitive.isString && x.asString.isNotBlank()`。 */
private fun JsonElement?.isNonBlankJsonString(): Boolean =
    this is JsonPrimitive && isString && content.isNotBlank()

/** Export an empty slot for schedules that have never had a course persisted. */
internal fun ensureEmptyScheduleCourseEntries(data: MutableMap<String, Any>, scheduleNames: List<String>) {
    scheduleNames.forEach { name ->
        val key = "schedule_${name}_courses"
        // MutableMap.putIfAbsent 是 JVM 专有，等价展开
        if (!data.containsKey(key)) data[key] = "[]"
    }
}

internal fun shouldPreserveRestoredFolderMembership(data: Map<String, Any>): Boolean =
    data.containsKey("schedule_folders")

internal fun normalizeFullScheduleBackup(data: Map<String, Any>): Map<String, Any> {
    val names = validateFullScheduleBackupStructure(data)
    return if (data.containsKey("schedule_names")) {
        data
    } else {
        data + ("schedule_names" to encodeStringList(names))
    }
}

fun validateFullScheduleBackupStructure(data: Map<String, Any>): List<String> {
    val names = if (data.containsKey("schedule_names")) {
        val rawNames = data["schedule_names"]
        when (rawNames) {
            is String -> runCatching {
                jsonToPlainValue(parseJsonElement(rawNames)) as? List<*>
            }.getOrNull()
            is List<*> -> rawNames
            else -> null
        }
    } else {
        val courseScheduleNames = data.keys.asSequence()
            .filter { it.startsWith("schedule_") && !it.startsWith("schedule_time_config_") && it.endsWith("_courses") }
            .map { it.removePrefix("schedule_").removeSuffix("_courses") }
        val boundScheduleNames = data.keys.asSequence()
            .filter { it.startsWith("schedule_time_config_") }
            .map { it.removePrefix("schedule_time_config_") }
        (courseScheduleNames + boundScheduleNames).distinct().toList()
    } ?: throw IllegalArgumentException("Invalid full schedule backup: malformed schedule names")
    require(names.isNotEmpty() && names.all { it is String && it.isNotBlank() }) {
        "Invalid full schedule backup: schedule names are empty or malformed"
    }
    val scheduleNames = names.filterIsInstance<String>()
    require(scheduleNames.distinct().size == scheduleNames.size) {
        "Invalid full schedule backup: duplicate schedule names"
    }
    require(scheduleNames.all { name ->
        data.containsKey("schedule_${name}_courses") ||
            data.containsKey("schedule_time_config_$name")
    }) { "Invalid full schedule backup: no matching schedule data" }

    // 日程只在全量备份里出现；容器坏了就整份拒绝，恢复前先暴露，不能等写到一半才发现
    if (data.containsKey(AGENDA_ITEMS_KEY)) {
        validateAgendaItemsValue(data[AGENDA_ITEMS_KEY])
    }

    if (data.containsKey("schedule_folders")) {
        val rawFolders = data["schedule_folders"] as? String
            ?: throw IllegalArgumentException("Invalid schedule folders in backup")
        // kotlinx 的 JsonElement 用类型判断 + JsonPrimitive.isString 表达与原 Gson 相同的语义。
        val folders = runCatching { parseJsonElement(rawFolders) }.getOrNull()
        require(folders is JsonArray) { "Invalid schedule folder in backup" }
        folders.forEach { folder ->
            require(folder is JsonObject) { "Invalid schedule folder in backup" }
            val id = folder["id"]
            val name = folder["name"]
            val members = folder["schedules"]
            require(
                id.isNonBlankJsonString() &&
                    name.isNonBlankJsonString() &&
                    members is JsonArray && members.all { member ->
                        member is JsonPrimitive && member.isString && member.content in scheduleNames
                    }
            ) { "Invalid schedule folder in backup" }
        }
    }

    scheduleNames.forEach { name ->
        val totalWeeksKey = "schedule_${name}_total_weeks"
        val totalWeeks = if (!data.containsKey(totalWeeksKey)) {
            20
        } else {
            val number = (data[totalWeeksKey] as? Number)?.toDouble()
                ?: throw IllegalArgumentException("Invalid schedule total weeks in backup")
            require(number.isFinite() && number % 1.0 == 0.0 &&
                number in 1.0..CourseRepository.MAX_TOTAL_WEEKS.toDouble()
            ) { "Invalid schedule total weeks in backup" }
            number.toInt()
        }
        val currentWeekKey = "schedule_${name}_current_week"
        if (data.containsKey(currentWeekKey)) {
            val week = (data[currentWeekKey] as? Number)?.toDouble()
                ?: throw IllegalArgumentException("Invalid schedule current week in backup")
            require(
                week.isFinite() && week % 1.0 == 0.0 &&
                    week >= Int.MIN_VALUE.toDouble() && week <= Int.MAX_VALUE.toDouble(),
            ) { "Invalid schedule current week in backup" }
        }
        val classStartKey = "schedule_${name}_class_start_time"
        val classStartDate = if (data.containsKey(classStartKey)) {
            val raw = data[classStartKey] as? String
            CourseRepository.normalizeClassStartDate(raw)
                ?: throw IllegalArgumentException("Invalid schedule semester start date in backup")
        } else null

        val coursesKey = "schedule_${name}_courses"
        if (data.containsKey(coursesKey)) {
            val rawCourses = data[coursesKey] as? String
                ?: throw IllegalArgumentException("Invalid full schedule backup: malformed course data")
            val courses = runCatching {
                jsonToPlainValue(parseJsonElement(rawCourses)) as? List<*>
            }.getOrNull()
            require(courses != null && courses.all { it is Map<*, *> }) {
                "Invalid full schedule backup: malformed course data"
            }
            @Suppress("UNCHECKED_CAST")
            validateSingleScheduleCourseData(
                courses.filterIsInstance<Map<String, Any>>(),
                CourseRepository.MAX_TOTAL_WEEKS,
            )
        }

        val timeConfigBindingKey = "schedule_time_config_$name"
        if (data.containsKey(timeConfigBindingKey)) {
            val binding = (data[timeConfigBindingKey] as? Number)?.toDouble()
            require(
                binding != null && binding.isFinite() && binding % 1.0 == 0.0 &&
                    binding >= 0.0 && binding < Long.MAX_VALUE.toDouble(),
            ) { "Invalid full schedule backup: malformed time configuration binding" }
        }

        val rulesKey = "schedule_${name}_teaching_week_reorganizations"
        if (data.containsKey(rulesKey)) {
            val rawRules = data[rulesKey] as? String
                ?: throw IllegalArgumentException("Invalid teaching-week reorganization backup entry")
            require(classStartDate != null) {
                "Teaching-week reorganization backup requires a valid semester start date"
            }
            TeachingWeekReorganization.decode(rawRules, Int.MAX_VALUE)
        }
    }

    if (data.containsKey("current_schedule_id")) {
        val currentScheduleId = data["current_schedule_id"] as? String
        require(currentScheduleId != null && currentScheduleId in scheduleNames) {
            "Invalid full schedule backup: current schedule id is malformed"
        }
    }

    val knownRuleSuffix = "_teaching_week_reorganizations"
    data.keys.asSequence()
        .filter { it.startsWith("schedule_") && !it.startsWith("schedule_time_config_") && it.endsWith(knownRuleSuffix) }
        .forEach { key ->
            val scheduleName = key.removePrefix("schedule_").removeSuffix(knownRuleSuffix)
            require(scheduleName in scheduleNames) {
                "Invalid full schedule backup: reorganization belongs to an unknown schedule"
            }
        }
    data.keys.asSequence()
        .filter { it.startsWith("schedule_") && !it.startsWith("schedule_time_config_") && it.endsWith("_courses") }
        .forEach { key ->
            val scheduleName = key.removePrefix("schedule_").removeSuffix("_courses")
            require(scheduleName in scheduleNames) {
                "Invalid full schedule backup: course data belongs to an unknown schedule"
            }
        }
    data.keys.asSequence()
        .filter {
            it.startsWith("schedule_") && it != "schedule_names" && it != "schedule_folders" &&
                // schedule_folder_map 遗留键由 BackupLegacyCompat 读侧归一化丢弃，到这里已不存在
                !it.startsWith("schedule_time_config_")
        }
        .forEach { key ->
            require(scheduleNames.any { key.startsWith("schedule_${it}_") }) {
                "Invalid full schedule backup: setting belongs to an unknown schedule"
            }
        }
    // 时间配置绑定名可能指向已删课表（正常残留），故只校验格式、不要求名字已知。
    data.keys.asSequence()
        .filter { it.startsWith("schedule_time_config_") }
        .map { it.removePrefix("schedule_time_config_") }
        .forEach { scheduleName ->
            require(scheduleName.isNotBlank()) {
                "Invalid full schedule backup: malformed time configuration binding"
            }
        }
    return scheduleNames
}

fun validateSingleScheduleCourseData(
    courses: List<Map<String, Any>>,
    maxWeeks: Int? = null,
) {
    courses.forEach { course ->
        require((course["name"] as? String)?.isNotBlank() == true) {
            "Invalid single-schedule course name"
        }
        fun requiredInteger(key: String): Int {
            val number = (course[key] as? Number)?.toDouble()
                ?: throw IllegalArgumentException("Invalid single-schedule course $key")
            require(number.isFinite() && number % 1.0 == 0.0 &&
                number >= Int.MIN_VALUE.toDouble() && number <= Int.MAX_VALUE.toDouble()
            ) { "Invalid single-schedule course $key" }
            return number.toInt()
        }
        require(requiredInteger("dayOfWeek") in 1..7) {
            "Invalid single-schedule course dayOfWeek"
        }
        val isCustomTime = course["isCustomTime"] as? Boolean ?: false
        // 新规范：自定义时间课不带节次键（真实时间在 customStartTime/EndTime），缺键按占位 0 读；
        // 普通课节次仍是必填整数，缺键抛错
        fun sectionInteger(key: String): Int =
            if (isCustomTime && !course.containsKey(key)) 0 else requiredInteger(key)
        val startSection = sectionInteger("startSection")
        val endSection = sectionInteger("endSection")
        val validSectionRange = if (isCustomTime) {
            startSection >= 0 && endSection >= startSection
        } else {
            startSection > 0 && endSection >= startSection
        }
        require(validSectionRange) {
            "Invalid single-schedule course section range"
        }
    }
    validateSingleScheduleCourseWeekData(courses, maxWeeks)
}

internal fun validateSingleScheduleCourseWeekData(
    courses: List<Map<String, Any>>,
    maxWeeks: Int? = null,
) {
    require(maxWeeks == null || maxWeeks in 1..CourseRepository.MAX_TOTAL_WEEKS) {
        "Invalid course-week validation horizon"
    }
    courses.forEach { course ->
        if (course.containsKey("selectedWeeks")) {
            val rawWeeks = course["selectedWeeks"] as? List<*>
                ?: throw IllegalArgumentException("Invalid single-schedule selected weeks")
            val weeks = rawWeeks.map { value ->
                val number = (value as? Number)?.toDouble()
                    ?: throw IllegalArgumentException("Invalid single-schedule selected week")
                require(number.isFinite() && number % 1.0 == 0.0 &&
                    number in 1.0..Int.MAX_VALUE.toDouble()
                ) { "Invalid single-schedule selected week" }
                number.toInt()
            }
            require(weeks.distinct().size == weeks.size) {
                "Duplicate single-schedule selected week"
            }
            require(maxWeeks == null || weeks.all { it <= maxWeeks }) {
                "Selected course week exceeds the supported schedule horizon"
            }
        }

        fun exactWeekField(key: String): Int? {
            if (!course.containsKey(key)) return null
            val number = (course[key] as? Number)?.toDouble()
                ?: throw IllegalArgumentException("Invalid single-schedule $key")
            require(number.isFinite() && number % 1.0 == 0.0 &&
                number >= Int.MIN_VALUE.toDouble() && number <= Int.MAX_VALUE.toDouble()
            ) { "Invalid single-schedule $key" }
            return number.toInt()
        }

        val startWeek = exactWeekField("startWeek")
        val endWeek = exactWeekField("endWeek")
        val weekType = exactWeekField("weekType")
        require(startWeek == null || startWeek > 0) { "Invalid single-schedule startWeek" }
        require(endWeek == null || endWeek > 0) { "Invalid single-schedule endWeek" }
        require(maxWeeks == null || startWeek == null || startWeek <= maxWeeks) {
            "Course startWeek exceeds the supported schedule horizon"
        }
        require(maxWeeks == null || endWeek == null || endWeek <= maxWeeks) {
            "Course endWeek exceeds the supported schedule horizon"
        }
        require(startWeek == null || endWeek == null || endWeek >= startWeek) {
            "Invalid single-schedule week range"
        }
        require(weekType == null || weekType in 0..2) { "Invalid single-schedule weekType" }
    }
}
