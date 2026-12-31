package com.haooz.chedule.data.campus

import com.haooz.chedule.data.platform.AppFile
import com.haooz.chedule.data.platform.AppFiles
import com.haooz.chedule.data.platform.HttpService
import com.haooz.chedule.data.platform.HttpTimeouts
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.createHttpService
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.school.ScriptRepository
import com.haooz.chedule.data.storage.AppStorage
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.concurrent.Volatile
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import com.haooz.chedule.data.platform.synchronizedOn
import kotlinx.coroutines.withContext
import com.haooz.chedule.data.platform.displayText

/**
 * 校园功能包仓库：负责目录索引拉取、功能包按需下载、本地读取与卸载。
 *
 * 目录索引 `campus/index.json` 与每个包清单 `campus/packs/<id>.json` 落在应用私有目录，
 * 应用只读取已下载到本地的包；远端只用来「补充下载」，不直接驱动界面。
 * 远端顺序跟随「教务数据仓库源」设置（GitHub / Gitee），另一个平台作兜底。
 */
class CampusPackRepository(
    /** null = 跟随教务数据仓库源设置；测试可显式传一组远端 */
    private val remotes: List<String>? = null,
    private val http: HttpService = createHttpService(
        HttpTimeouts(connectSeconds = TIMEOUT_SECONDS, readSeconds = TIMEOUT_SECONDS)
    ),
) {
    companion object {
        private val installLock = Any()

        internal fun newer(candidate: String, installed: String): Boolean {
            val a = candidate.split('.').map { it.toIntOrNull() ?: return false }
            val b = installed.split('.').map { it.toIntOrNull() ?: return false }
            if (a.size != 3 || b.size != 3 || (a + b).any { it < 0 }) return false
            return a.indices.firstOrNull { a[it] != b[it] }?.let { a[it] > b[it] } ?: false
        }

        private const val TAG = "CampusPackRepository"

        const val GITHUB_BASE = "https://raw.githubusercontent.com/HaoZai000/edu-ai-dock/main/campus-packs"
        const val GITEE_BASE = "https://gitee.com/com_haooz_account/edu-ai-dock/raw/main/campus-packs"

        private const val CATALOGUE_NAME = "index.json"
        /** Release 打包进 assets 的目录副本；首次启动本地无缓存时用它引导 */
        const val BUNDLED_CATALOGUE_ASSET = "campus/$CATALOGUE_NAME"
        private const val MAX_DOWNLOAD_BYTES = 1L * 1024 * 1024
        private const val TIMEOUT_SECONDS = 20L

        private const val PREFS_NAME = "campus_packs"
        private const val KEY_INSTALLED = "installed"
        private const val KEY_SELECTED = "selected_pack"
        private const val KEY_CATALOGUE_UPDATED_AT = "catalogue_updated_at"
        private const val KEY_PACK_CHECKED_AT = "pack_checked_at"
        /** 旧版沿用脚本库时代的键名，只读一次做迁移。 */
        private const val KEY_LEGACY_PACK_CHECKED_AT = "script_checked_at"
        const val AUTO_UPDATE_INTERVAL_MS = 7L * 24 * 60 * 60 * 1000

        fun catalogueFile(): AppFile = AppFiles.root.resolve("campus/$CATALOGUE_NAME")

        fun packFile(id: String): AppFile = AppFiles.root.resolve("campus/packs/$id.json")
        private fun extensionFile(id: String) = AppFiles.root.resolve("campus/extensions/$id.json")

        /** 进程内共享实例，保住「最近一次成功的远端」避免每次下载先等一次超时。 */
        val shared: CampusPackRepository by lazy { CampusPackRepository() }
    }

    private var lastGoodBase: String? = null

    /** 通过「调试功能包」从本地 JSON 临时加载的包；不落盘、不进已安装集合，进程退出即失效。 */
    @Volatile
    private var debugPack: CampusPack? = null
    @Volatile
    var activeDebug: CampusAccount? = null
        private set
    val debugValues get() = activeDebug?.credentials.orEmpty()
    var debugSessions = CampusSessionCache()
        private set
    private val parsedPackCache = mutableMapOf<String, Pair<String, CampusPack>>()
    private val parsedExtensionCache = mutableMapOf<String, Pair<String, CampusExtension>>()

    fun saveDebug(pack: CampusPack, values: Map<String, String>) {
        check(debugPack === pack && stillApproved(pack))
        require(CampusPackStore.isConfigured(pack, values))
        activeDebug = CampusAccount(pack, values.toMap(), LocalCampusData(debugSessions))
    }

    fun resetDebug(pack: CampusPack) {
        check(debugPack === pack)
        activeDebug = null
        debugSessions.clearPack(pack.id)
    }

    fun closeDebug() {
        activeDebug = null
        debugPack = null
        debugSessions = CampusSessionCache()
    }

    fun isDebugPack(id: String): Boolean = debugPack?.id == id

    /** 解析并临时加载本地功能包 JSON；解析失败抛异常，旧调试包保留。 */
    fun loadDebugPack(json: String): CampusPack {
        require(json.encodeToByteArray().size <= MAX_DOWNLOAD_BYTES)
        val pack = CampusPackParser.parsePack(json, ::cachedCatalogue)
        require(pack.id.isNotBlank()) { "功能包 id 不合法" }
        closeDebug()
        debugPack = pack
        return pack
    }

    private fun orderedRemotes(): List<String> {
        val preferred = remotes ?: if (ScriptRepository.isGithubSource()) {
            listOf(GITHUB_BASE, GITEE_BASE)
        } else {
            listOf(GITEE_BASE, GITHUB_BASE)
        }
        val good = lastGoodBase ?: return preferred
        return listOf(good) + preferred.filter { it != good }
    }

    /** 内置目录引导：仅当本地目录不存在时，拷贝 Release 打包进 assets 的目录供首启用 */
    private fun ensureBundledCatalogue(repair: Boolean = false) {
        if (!AppFiles.hasAssetReader) return
        val file = catalogueFile()
        if (file.exists() && !repair) return
        try {
            val bytes = AppFiles.readAsset(BUNDLED_CATALOGUE_ASSET)
            val catalogue = CampusPackParser.parseCatalogue(bytes.decodeToString())
            if (catalogue.protocolVersion > CampusPackParser.PROTOCOL_VERSION || catalogue.packs.isEmpty()) return
            file.replaceBytes(bytes)
            // 构建时已拉过最新目录，视为一次成功更新，不必首启立刻再联网
            AppStorage.store(PREFS_NAME).edit {
                putLong(KEY_CATALOGUE_UPDATED_AT, Clock.System.now().toEpochMilliseconds())
            }
        } catch (e: Exception) {
            NexioLog.e(TAG, "读取内置功能包目录失败: ${e::class.simpleName}")
        }
    }

    /** 读本地缓存的目录索引（不联网）；不存在或损坏返回 null。 */
    fun cachedCatalogue(): CampusPackCatalogue? {
        ensureBundledCatalogue()
        val file = catalogueFile()
        if (!file.exists()) return null
        return try {
            CampusPackParser.parseCatalogue(file.readText()).also { check(it.packs.isNotEmpty()) }
        } catch (_: Exception) {
            ensureBundledCatalogue(repair = true)
            runCatching { CampusPackParser.parseCatalogue(file.readText()) }.getOrNull()?.takeIf { it.packs.isNotEmpty() }
        }
    }

    /**
     * 从远端拉取目录索引并写入本地缓存。
     * 远端响应非法、为空或全部失败时抛 [IllegalStateException]，由调用方决定是否回退缓存。
     */
    suspend fun refreshCatalogue(): CampusPackCatalogue = withContext(ioDispatcher) {
        for (base in orderedRemotes()) {
            val bytes = download("$base/$CATALOGUE_NAME") ?: continue
            val catalogue = try {
                CampusPackParser.parseCatalogue(bytes.decodeToString())
            } catch (e: Exception) {
                NexioLog.e(TAG, "功能包目录解析失败: ${e::class.simpleName}")
                continue
            }
            // 协议版本高于客户端：不覆盖本地缓存，避免把可用旧目录写成空表
            if (catalogue.protocolVersion > CampusPackParser.PROTOCOL_VERSION) continue
            if (catalogue.packs.isEmpty()) continue
            if (catalogue.incomplete && cachedCatalogue()?.incomplete == false) continue
            lastGoodBase = base
            catalogueFile().replaceBytes(bytes)
            AppStorage.store(PREFS_NAME).edit { putLong(KEY_CATALOGUE_UPDATED_AT, Clock.System.now().toEpochMilliseconds()) }
            return@withContext catalogue
        }
        error("功能包列表下载失败")
    }

    /**
     * 下载并落盘一个功能包，返回解析后的清单。
     * 校验包 id 与目录索引一致，避免远端把 A 包的内容当成 B 包写入本地。
     */
    suspend fun downloadPack(summary: CampusPackSummary): CampusPack = withContext(ioDispatcher) {
        require(CampusPackParser.isValidId(summary.id)) { "功能包 id 不合法" }
        require(CampusPackParser.validPath(summary.id, summary.path)) { "功能包路径不合法" }
        for (base in orderedRemotes()) {
            val bytes = download("$base/${summary.path}") ?: continue
            val pack = try {
                CampusPackParser.parsePack(bytes.decodeToString(), ::cachedCatalogue)
            } catch (e: Exception) {
                NexioLog.e(TAG, "功能包解析失败: ${e::class.simpleName}")
                continue
            }
            if (pack.id != summary.id || pack.version != summary.version || pack.category != summary.category) continue
            if (summary.capabilities.isNotEmpty() &&
                summary.capabilities.map { it.id } != pack.capabilities.map { it.id }) continue
            synchronizedOn(installLock) {
                val old = persistedPack(pack.id)
                if (old != null && old.version != pack.version && !newer(pack.version, old.version)) {
                    error("拒绝安装较旧版本")
                }
                packFile(summary.id).replaceBytes(bytes)
                if (isDebugPack(summary.id)) closeDebug()
                val installed = persistedIds() + summary.id
                AppStorage.store(PREFS_NAME).edit { putStringSet(KEY_INSTALLED, installed) }
            }
            lastGoodBase = base
            if (summary.extension != null || !summary.extensionDeclared) refreshExtension(pack, summary.extension)
            return@withContext pack
        }
        // 旧安装包内置的目录可能仍指向扁平路径。刷新后只允许转到同一学校的新路径。
        if (summary.path != CampusPackParser.expectedPath(summary.id)) {
            val migrated = refreshCatalogue().packs.firstOrNull {
                it.id == summary.id && it.path == CampusPackParser.expectedPath(summary.id)
            }
            if (migrated != null) return@withContext downloadPack(migrated)
        }
        error("功能包下载失败")
    }

    /** 检查并更新已安装功能包：目录有新版本时覆盖安装。 */
    suspend fun updateInstalledPack(pack: CampusPack): CampusPack = withContext(ioDispatcher) {
        if (isDebugPack(pack.id)) {
            check(stillApproved(pack))
            return@withContext pack
        }
        val current = installedPack(pack.id) ?: pack
        val catalogue = refreshCatalogue()
        val summary = catalogue.packs.firstOrNull { it.id == current.id }
        val latest = if (summary != null && newer(summary.version, current.version)) {
            downloadPack(summary)
        } else {
            check(stillApproved(current))
            if (summary?.version == current.version && (summary.extension != null || !summary.extensionDeclared)) {
                refreshExtension(current, summary.extension)
            }
            current
        }
        AppStorage.store(PREFS_NAME).edit {
            putLong("$KEY_PACK_CHECKED_AT:" + pack.id, Clock.System.now().toEpochMilliseconds())
            remove(KEY_LEGACY_PACK_CHECKED_AT)
        }
        latest
    }

    fun extension(pack: CampusPack): CampusExtension? {
        if (isDebugPack(pack.id) || pack.id !in persistedIds()) return null
        val file = extensionFile(pack.id)
        if (!file.exists()) return null
        val text = runCatching { file.readText() }.getOrNull() ?: return null
        val cached = synchronizedOn(installLock) {
            parsedExtensionCache[pack.id]?.let { (cachedText, cached) ->
                if (cachedText == text) {
                    val marker = AppStorage.store(PREFS_NAME).getString("ext:" + pack.id, "")
                    if (marker == pack.version + ":" + cached.version) cached else null
                } else null
            }
        }
        if (cached != null) return cached
        return runCatching {
            val ext = CampusExtension.parse(pack, text)
            val marker = AppStorage.store(PREFS_NAME).getString("ext:" + pack.id, "")
            if (marker == pack.version + ":" + ext.version) {
                synchronizedOn(installLock) { parsedExtensionCache[pack.id] = text to ext }
                ext
            } else null
        }.getOrNull()
    }

    private suspend fun refreshExtension(pack: CampusPack, summary: ExtensionSummary?) {
        val id = pack.id
        val prefs = AppStorage.store(PREFS_NAME)
        try {
            if (summary == null) {
                if (!extensionFile(id).exists() && prefs.getString("ext:$id", "").isBlank()) return
                synchronizedOn(installLock) {
                    if (persistedPack(id)?.version == pack.version) {
                        prefs.edit { remove("ext:$id") }
                        extensionFile(id).delete()
                        CampusPackStore.clearExtensions(id)
                    }
                }
                return
            }
            require(summary.path == "packs/$id/extension.json")
            val previous = extension(pack)
            if (previous != null && !newer(summary.version, previous.version)) return
            for (base in orderedRemotes()) {
                val bytes = download("$base/${summary.path}") ?: continue
                val ext = runCatching { CampusExtension.parse(pack, bytes.decodeToString()) }.getOrNull() ?: continue
                if (ext.version != summary.version || ext.actions.map { it.id } != summary.services) continue
                synchronizedOn(installLock) {
                    if (persistedPack(id)?.version != pack.version) return@synchronizedOn
                    val current = extension(pack)
                    if (current != null && !newer(ext.version, current.version)) return@synchronizedOn
                    extensionFile(id).replaceBytes(bytes)
                    if (current?.version != ext.version) CampusPackStore.clearExtensions(id)
                    prefs.edit { putString("ext:$id", pack.version + ":" + ext.version) }
                }
                return
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 可选拓展更新失败不能阻止标准包安装。
            NexioLog.e(TAG, "校园拓展更新失败")
        }
    }

    /** 距上次检查功能包更新超过 7 天或从未检查过时需要自动检查。 */
    fun packCheckNeedsRefresh(id: String, now: Long = Clock.System.now().toEpochMilliseconds()): Boolean {
        val prefs = AppStorage.store(PREFS_NAME)
        val last = prefs.getLong("$KEY_PACK_CHECKED_AT:$id", 0L)
        return last <= 0L || now - last > AUTO_UPDATE_INTERVAL_MS
    }

    /** 距上次成功更新索引已超过 7 天、从未更新过或没有本地目录时需要自动更新。 */
    fun catalogueNeedsRefresh(now: Long = Clock.System.now().toEpochMilliseconds()): Boolean {
        if (cachedCatalogue() == null) return true
        val last = AppStorage.store(PREFS_NAME).getLong(KEY_CATALOGUE_UPDATED_AT, 0L)
        return last <= 0L || now - last > AUTO_UPDATE_INTERVAL_MS
    }

    /** 临时包仅验证成功后接管前台，退出时自动恢复之前保存的学校。 */
    fun selectedPackId(): String? = activeDebug?.pack?.id ?: persistedSelection()

    fun selectedAccount(): CampusAccount? {
        activeDebug?.let { return it.takeIf { account -> stillApproved(account.pack) } }
        val id = persistedSelection() ?: return null
        val pack = persistedPack(id) ?: return null
        return CampusAccount(pack, CampusPackStore.get(id))
    }

    private fun persistedSelection(): String? {
        val id = AppStorage.store(PREFS_NAME).getString(KEY_SELECTED, "").trim()
        if (!CampusPackParser.isValidId(id) || id !in persistedIds()) return null
        return id
    }

    fun selectPack(id: String) {
        if (!CampusPackParser.isValidId(id) || id !in persistedIds() || isDebugPack(id)) return
        closeDebug()
        persistedSelection()?.takeIf { it != id }?.let(CampusPackStore::clearExtensions)
        AppStorage.store(PREFS_NAME).edit { putString(KEY_SELECTED, id) }
    }

    private fun persistedIds(): Set<String> = AppStorage.store(PREFS_NAME).getStringSet(KEY_INSTALLED, emptySet())
            .filter { CampusPackParser.isValidId(it) }
            .toSet()
    fun installedIds(): Set<String> {
        val persisted = persistedIds()
        val debugId = debugPack?.id ?: return persisted
        return persisted + debugId
    }

    /** 读取已下载到本地的功能包；未安装或文件损坏返回 null。调试包优先于同 id 的已安装包。 */
    fun installedPack(id: String): CampusPack? {
        debugPack?.takeIf { it.id == id }?.let { return it.takeIf(::stillApproved) }
        return persistedPack(id)
    }

    // 索引可能在包版本不变时撤回授权，命中内存缓存也要复核。
    private fun stillApproved(pack: CampusPack): Boolean {
        val approval = pack.webLogin?.approval ?: return true
        return cachedCatalogue()?.webLoginApprovals?.get(pack.id) == approval
    }

    private fun persistedPack(id: String): CampusPack? {
        if (id !in persistedIds()) return null
        val file = packFile(id)
        if (!file.exists()) return null
        val text = runCatching { file.readText() }.getOrNull() ?: return null
        val cached = synchronizedOn(installLock) {
            parsedPackCache[id]?.takeIf { it.first == text }?.second
        }
        if (cached != null) return cached.takeIf(::stillApproved)
        return try {
            CampusPackParser.parsePack(text, ::cachedCatalogue).takeIf { it.id == id }?.also { pack ->
                synchronizedOn(installLock) { parsedPackCache[id] = text to pack }
            }
        } catch (e: Exception) {
            NexioLog.e(TAG, "本地功能包解析失败: ${e::class.simpleName}")
            null
        }
    }

    fun installedPacks(): List<CampusPack> = installedIds().mapNotNull(::installedPack)

    /** 卸载功能包：删本地清单并清掉该包保存的账号配置。 */
    fun uninstall(id: String) {
        if (isDebugPack(id)) {
            closeDebug()
            return
        }
        synchronizedOn(installLock) { uninstallInstalled(id) }
    }

    private fun uninstallInstalled(id: String) {
        require(CampusPackParser.isValidId(id))
        packFile(id).delete()
        synchronizedOn(installLock) {
            parsedPackCache.remove(id)
            parsedExtensionCache.remove(id)
        }
        val remaining = persistedIds() - id
        val prefs = AppStorage.store(PREFS_NAME)
        val selected = prefs.getString(KEY_SELECTED, "")
        prefs.edit {
            putStringSet(KEY_INSTALLED, remaining)
            if (selected == id) remove(KEY_SELECTED)
            remove("$KEY_PACK_CHECKED_AT:$id")
            remove("ext:$id")
        }
        extensionFile(id).delete()
        CampusPackStore.clear(id)
    }

    private suspend fun download(url: String): ByteArray? = try {
        val response = http.get(url, maxBytes = MAX_DOWNLOAD_BYTES)
        if (response.isSuccessful && !response.truncated && response.bytes.isNotEmpty() && response.bytes.size <= MAX_DOWNLOAD_BYTES) response.bytes else null
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}

/** 平台密钥不进入通用数据库，平台适配层只处理已验证的配置。 */
interface CampusCredentialCipher {
    fun seal(packId: String, data: String): String
    fun open(packId: String, data: String): String
}

/**
 * 功能包账号配置的通用存储：不关心字段含义，按「包 id + 字段 key」原样存取。
 * 字段定义（key、标签、是否必填、是否密钥）全部来自云端包清单。
 */
object CampusPackStore {
    private const val PREFS_NAME = "campus_packs"
    private const val VALUE_PREFIX = "v:"
    private const val SEALED = "protected:"
    private val lock = Any()
    var cipher: CampusCredentialCipher? = null

    private val prefs get() = AppStorage.store(PREFS_NAME)

    fun activeSource(): String =
        CampusPackRepository.shared.activeDebug?.source
            ?: CampusPackRepository.shared.selectedPackId()?.let { sourceKey(it) } ?: "unbound"

    fun sourceKey(packId: String): String = packId + ":" + prefs.getString("profile:$packId", "initial")

    private fun legacy(packId: String): Map<String, String> {
        val prefix = "$VALUE_PREFIX$packId:"
        return prefs.all().mapNotNull { (key, value) ->
            if (!key.startsWith(prefix) || value !is String) return@mapNotNull null
            key.removePrefix(prefix) to value
        }.toMap()
    }

    private fun protect(platform: CampusCredentialCipher, packId: String, values: Map<String, String>): String {
        val json = Json.encodeToString(values)
        val sealed = platform.seal(packId, json)
        check(platform.open(packId, sealed) == json)
        return sealed
    }

    fun get(packId: String): Map<String, String> = synchronizedOn(lock) {
        val platform = cipher
        val sealed = prefs.getString(SEALED + packId, "")
        if (sealed.isNotEmpty()) {
            // 系统密钥失效或设备已变更时要求重新登录，不回退到旧账号。
            return@synchronizedOn try {
                if (platform == null) emptyMap() else Json.decodeFromString<Map<String, String>>(platform.open(packId, sealed))
            } catch (_: Exception) {
                emptyMap()
            }
        }
        val old = legacy(packId)
        if (platform != null && old.isNotEmpty()) {
            try {
                val next = protect(platform, packId, old)
                prefs.edit {
                    putString(SEALED + packId, next)
                    old.keys.forEach { remove("$VALUE_PREFIX$packId:$it") }
                }
            } catch (_: Exception) {
                // 迁移未成功时保留原配置，下次读取再试。
            }
        }
        old
    }

    fun save(packId: String, values: Map<String, String>) = synchronizedOn(lock) {
        write(packId, values, newProfile = get(packId) != values)
    }

    /** 登录态轮换不切换课表来源。换号、退出或其它请求已更新时丢弃迟到的结果。 */
    internal fun renew(packId: String, previous: Map<String, String>, next: String) = synchronizedOn(lock) {
        if (AppStorage.isReady && get(packId) == previous && next != previous["cookie"]) {
            write(packId, previous + ("cookie" to next), newProfile = false)
        }
    }

    private fun write(packId: String, values: Map<String, String>, newProfile: Boolean) {
        val sealed = cipher?.let { protect(it, packId, values) }
        val oldKeys = legacy(packId).keys
        if (newProfile) {
            clearCachedRecords(packId)
            if (CampusPackParser.isValidId(packId)) clearExtensions(packId)
        }
        prefs.edit {
            if (newProfile) putString("profile:$packId", kotlin.uuid.Uuid.random().toString())
            oldKeys.forEach { remove("$VALUE_PREFIX$packId:$it") }
            if (sealed != null) {
                putString(SEALED + packId, sealed)
            } else {
                check(prefs.getString(SEALED + packId, "").isEmpty())
                for ((key, value) in values) putString("$VALUE_PREFIX$packId:$key", value)
            }
        }
    }

    private fun clearCachedRecords(packId: String) {
        val source = sourceKey(packId)
        CampusGradeStore.clear(source)
        CampusCreditsStore.clear(source)
        CampusSyncTime.clearSource(source)
    }

    /** 从存储键找出所有组，拓展文件损坏、组被删除或改名时也能清理。 */
    internal fun clearExtensions(owner: String) = synchronizedOn(lock) {
        require(CampusPackParser.isValidId(owner))
        val root = "$owner.extension"
        val keys = prefs.all().keys.filter { key ->
            key.startsWith("$VALUE_PREFIX$root:") || key.startsWith("$VALUE_PREFIX$root.") ||
                key == SEALED + root || key.startsWith("$SEALED$root.") ||
                key == "profile:$root" || key.startsWith("profile:$root.")
        }
        if (keys.isNotEmpty()) prefs.edit { keys.forEach { remove(it) } }
        CampusSessionCache.shared.clearExtensions(owner)
    }

    fun clear(packId: String) = synchronizedOn(lock) {
        if (CampusPackParser.isValidId(packId)) clearExtensions(packId)
        CampusSessionCache.shared.clearPack(packId)
        clearCachedRecords(packId)
        val prefix = "$VALUE_PREFIX$packId:"
        val keys = prefs.all().keys.filter { it.startsWith(prefix) }
        prefs.edit {
            keys.forEach { remove(it) }
            remove("profile:$packId")
            remove(SEALED + packId)
        }
    }

    /** 是否已保存了该包的全部必填字段（自动拉取成绩/考试前用来跳过未配置的包）。 */
    fun isConfigured(pack: CampusPack): Boolean = isConfigured(pack, get(pack.id))

    /** 复用已读取的配置判断，避免同一轮刷新重复解密/读取。 */
    fun isConfigured(pack: CampusPack, values: Map<String, String>): Boolean {
        if (pack.webLogin != null && pack.webLogin.target != values["baseUrl"]) return false
        return pack.fields.filter { it.required }.all {
            val value = values[it.key].orEmpty()
            if (it.kind == CampusFieldKind.SECRET) value.isNotEmpty() else value.isNotBlank()
        }
    }

    /**
     * 合并已保存值与本次输入（密钥类字段留空表示沿用旧值），校验必填与 URL 格式。
     * 不合法抛 [IllegalArgumentException]，消息可直接展示。
     */
    fun resolve(pack: CampusPack, stored: Map<String, String>, draft: Map<String, String>): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for ((key, label1, kind, required, defaultValue) in pack.fields) {
            val raw = draft[key].orEmpty()
            val input = if (kind == CampusFieldKind.SECRET) raw else raw.trim()
            val value = when {
                kind == CampusFieldKind.SECRET && input.isEmpty() -> stored[key].orEmpty()
                input.isEmpty() && defaultValue.isNotEmpty() -> defaultValue
                else -> input
            }
            val label = label1.resolve()
            if (required && (if (kind == CampusFieldKind.SECRET) value.isEmpty() else value.isBlank())) {
                throw IllegalArgumentException(
                    displayText("请填写：$label", "Fill in: $label", "請填寫：$label", "請填寫：$label", "入力してください：$label")
                )
            }
            if (kind == CampusFieldKind.URL && value.isNotBlank() &&
                !Regex("""https?://[^/?#@\\\s]+(?:/[^?#\\\s]*)?""").matches(value.trimEnd('/'))
            ) {
                throw IllegalArgumentException(
                    displayText(
                        "请输入完整的 HTTP 或 HTTPS 地址", "Enter a full HTTP or HTTPS URL",
                        "請輸入完整的 HTTP 或 HTTPS 位址", "請輸入完整的 HTTP 或 HTTPS 位址",
                        "完全な HTTP または HTTPS の URL を入力してください",
                    )
                )
            }
            result[key] = value
        }
        // 学期、周数等普通选项允许修改。更换登录目标时不能把旧凭据自动送给新地址。
        val addressChanged = pack.fields.any { field ->
            field.kind == CampusFieldKind.URL &&
                stored[field.key].orEmpty().trimEnd('/') != result[field.key].orEmpty().trimEnd('/')
        }
        if (addressChanged && pack.fields.any {
                it.kind == CampusFieldKind.SECRET && draft[it.key].isNullOrEmpty() && !stored[it.key].isNullOrEmpty()
            }) {
            throw IllegalArgumentException(displayText(
                "教务地址已变更，请重新填写登录凭据", "Address changed. Enter your credentials again.",
                "教務位址已變更，請重新填寫登入資料", "教務地址已變更，請重新填寫登入資料",
                "接続先が変更されました。ログイン情報を再入力してください",
            ))
        }
        return result
    }
}
