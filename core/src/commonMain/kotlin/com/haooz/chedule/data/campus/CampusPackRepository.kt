package com.haooz.chedule.data.campus

import com.haooz.chedule.data.platform.AppFile
import com.haooz.chedule.data.platform.AppFiles
import com.haooz.chedule.data.platform.HttpService
import com.haooz.chedule.data.platform.HttpTimeouts
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.createHttpService
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.school.AiDockRepository
import com.haooz.chedule.data.school.AdapterData
import com.haooz.chedule.data.school.SchoolData
import com.haooz.chedule.data.school.SchoolRepository
import com.haooz.chedule.data.school.ScriptRepository
import com.haooz.chedule.data.storage.AppStorage
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlinx.coroutines.withContext

/** 自动选中的学校脚本库课表更新来源：功能包引用 + 已下载到本地的脚本路径。 */
data class CampusLibraryScriptSource(
    val packId: String,
    val schoolId: String,
    val adapterId: String,
    val assetJsPath: String,
    val importUrl: String?,
    val scriptPath: String,
    val resourceFolder: String,
    val adapterSource: Int,
    val adapterName: String = "",
) {
    fun schoolNameOrId(): String = schoolId
}

data class CampusLibraryTarget(
    val school: SchoolData,
    val adapter: AdapterData,
)

/** 解析学校专属适配引用的脚本库适配器；存在多个时按贡献者/适配器 id 精确选择。 */
object CampusLibraryResolver {
    fun resolve(library: CampusPackLibrary): CampusLibraryTarget? {
        val index = runCatching { SchoolRepository().loadIndex() }.getOrNull()
        val school = index?.schools?.firstOrNull { it.id == library.schoolId }
            ?: index?.schools?.firstOrNull { school ->
                library.schoolName.isNotBlank() && school.name == library.schoolName
            }
            ?: return null
        val adapters = school.adapters
        val maintainer = library.maintainer.trim()
        val pool = if (maintainer.isNotEmpty()) {
            adapters.filter { it.maintainer.trim() == maintainer }
        } else adapters
        val adapter = pool.firstOrNull { library.adapterId.isNotBlank() && it.adapterId == library.adapterId }
            ?: pool.firstOrNull { library.assetJsPath.isNotBlank() && it.assetJsPath == library.assetJsPath }
            ?: pool.firstOrNull()
            ?: return null
        return CampusLibraryTarget(school, adapter)
    }
}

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
        private const val TAG = "CampusPackRepository"

        const val GITHUB_BASE = "https://raw.githubusercontent.com/HaoZai000/edu-ai-dock/main/campus-packs"
        const val GITEE_BASE = "https://gitee.com/com_haooz_account/edu-ai-dock/raw/main/campus-packs"

        private const val CATALOGUE_NAME = "index.json"
        private const val MAX_DOWNLOAD_BYTES = 1L * 1024 * 1024
        private const val TIMEOUT_SECONDS = 20L

        private const val PREFS_NAME = "campus_packs"
        private const val KEY_INSTALLED = "installed"
        private const val KEY_SELECTED = "selected_pack"
        private const val KEY_LIBRARY_PACK = "library_pack"
        private const val KEY_LIBRARY_SCRIPT = "library_script_path"
        private const val KEY_CATALOGUE_UPDATED_AT = "catalogue_updated_at"
        private const val KEY_SCRIPT_CHECKED_AT = "script_checked_at"
        const val AUTO_UPDATE_INTERVAL_MS = 7L * 24 * 60 * 60 * 1000

        fun catalogueFile(): AppFile = AppFiles.root.resolve("campus/$CATALOGUE_NAME")

        fun packFile(id: String): AppFile = AppFiles.root.resolve("campus/${CampusPackParser.expectedPath(id)}")

        /** 进程内共享实例，保住「最近一次成功的远端」避免每次下载先等一次超时。 */
        val shared: CampusPackRepository by lazy { CampusPackRepository() }
    }

    private var lastGoodBase: String? = null

    /** 通过「调试功能包」从本地 JSON 临时加载的包；不落盘、不进已安装集合，进程退出即失效。 */
    private var debugPack: CampusPack? = null

    fun isDebugPack(id: String): Boolean = debugPack?.id == id

    /** 解析并临时加载本地功能包 JSON；解析失败抛异常，旧调试包保留。 */
    fun loadDebugPack(json: String): CampusPack {
        val pack = CampusPackParser.parsePack(json)
        require(pack.id.isNotBlank()) { "功能包 id 不合法" }
        debugPack = pack
        return pack
    }

    fun clearDebugPack(id: String? = null) {
        if (id == null || debugPack?.id == id) debugPack = null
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

    /** 读本地缓存的目录索引（不联网）；不存在或损坏返回 null。 */
    fun cachedCatalogue(): CampusPackCatalogue? {
        val file = catalogueFile()
        if (!file.exists()) return null
        return try {
            CampusPackParser.parseCatalogue(file.readText())
        } catch (e: Exception) {
            NexioLog.e(TAG, "功能包目录解析失败: ${e.message}")
            null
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
                NexioLog.e(TAG, "功能包目录解析失败: ${e.message}")
                continue
            }
            // 协议版本高于客户端：不覆盖本地缓存，避免把可用旧目录写成空表
            if (catalogue.protocolVersion > CampusPackParser.PROTOCOL_VERSION) continue
            if (catalogue.packs.isEmpty()) continue
            lastGoodBase = base
            catalogueFile().writeBytes(bytes)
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
        require(summary.path == CampusPackParser.expectedPath(summary.id)) { "功能包路径不合法" }
        for (base in orderedRemotes()) {
            val bytes = download("$base/${summary.path}") ?: continue
            val pack = try {
                CampusPackParser.parsePack(bytes.decodeToString())
            } catch (e: Exception) {
                NexioLog.e(TAG, "功能包解析失败: ${e.message}")
                continue
            }
            if (pack.id != summary.id) continue
            lastGoodBase = base
            if (debugPack?.id == summary.id) debugPack = null
            packFile(summary.id).writeBytes(bytes)
            val installed = installedIds() + summary.id
            AppStorage.store(PREFS_NAME).edit { putStringSet(KEY_INSTALLED, installed) }
            downloadLibraryScript(pack)
            return@withContext pack
        }
        error("功能包下载失败")
    }

    /** 检查并更新已安装功能包：目录有新版本时覆盖安装，学校专属包同时重新下载脚本库脚本。 */
    suspend fun updateInstalledPack(pack: CampusPack): CampusPack = withContext(ioDispatcher) {
        if (isDebugPack(pack.id)) return@withContext pack
        val current = installedPack(pack.id) ?: pack
        val catalogue = runCatching { refreshCatalogue() }.getOrNull() ?: cachedCatalogue()
        val summary = catalogue?.packs?.firstOrNull { it.id == current.id }
        val latest = if (summary != null && summary.version != current.version) {
            runCatching { downloadPack(summary) }.getOrNull() ?: current
        } else current
        if (latest.library != null) downloadLibraryScript(latest)
        AppStorage.store(PREFS_NAME).edit {
            putLong(KEY_SCRIPT_CHECKED_AT, Clock.System.now().toEpochMilliseconds())
        }
        latest
    }

    /** 距上次检查脚本/功能包更新超过 7 天或从未检查过时需要自动检查。 */
    fun scriptCheckNeedsRefresh(now: Long = Clock.System.now().toEpochMilliseconds()): Boolean {
        val last = AppStorage.store(PREFS_NAME).getLong(KEY_SCRIPT_CHECKED_AT, 0L)
        return last <= 0L || now - last > AUTO_UPDATE_INTERVAL_MS
    }

    /** 下载学校专属适配引用的脚本库课表脚本，并自动把它设为课表更新来源。 */
    suspend fun downloadLibraryScript(pack: CampusPack): Boolean = withContext(ioDispatcher) {
        val library = pack.library ?: return@withContext false
        val target = CampusLibraryResolver.resolve(library)
        val assetJsPath = target?.adapter?.assetJsPath?.takeIf { it.isNotBlank() } ?: library.assetJsPath
        if (assetJsPath.isBlank()) return@withContext false
        val resourceFolder = target?.school?.resourceFolder?.takeIf { it.isNotBlank() }
            ?: target?.school?.id ?: library.schoolId
        val adapterSource = target?.adapter?.source ?: AdapterData.SOURCE_AI_DOCK
        val file = ScriptRepository(ScriptRepository.getRepoUrl())
            .ensureScript(resourceFolder, assetJsPath, adapterSource)
            ?: return@withContext false
        AppStorage.store(PREFS_NAME).edit {
            putString(KEY_LIBRARY_PACK, pack.id)
            putString(KEY_LIBRARY_SCRIPT, file.path)
        }
        true
    }

    /** 解析课表更新脚本来源；已安装的学校专属包过旧时自动刷新云端包并补齐脚本下载。 */
    suspend fun ensureLibraryScriptSource(): CampusLibraryScriptSource? = withContext(ioDispatcher) {
        libraryScriptSource()?.let { return@withContext it }
        // 只有引用了脚本库脚本的包才需要脚本来源；纯声明式功能包由包运行时同步课表
        val schoolPacks = installedPacks().filter { it.library != null }
        if (schoolPacks.isEmpty()) return@withContext null
        val catalogue = runCatching { refreshCatalogue() }.getOrNull() ?: cachedCatalogue()
        for (pack in schoolPacks) {
            val summary = catalogue?.packs?.firstOrNull { it.id == pack.id }
            val latest = if (summary != null) {
                runCatching { downloadPack(summary) }.getOrNull() ?: pack
            } else pack
            if (latest.library != null) {
                downloadLibraryScript(latest)
                libraryScriptSource()?.let { return@withContext it }
            }
        }
        null
    }

    /** 当前自动选中的课表更新脚本来源；未下载完成返回 null。 */
    fun libraryScriptSource(): CampusLibraryScriptSource? {
        val prefs = AppStorage.store(PREFS_NAME)
        val packId = prefs.getString(KEY_LIBRARY_PACK, "").trim()
        val scriptPath = prefs.getString(KEY_LIBRARY_SCRIPT, "").trim()
        if (packId.isBlank() || scriptPath.isBlank()) return null
        val pack = installedPack(packId) ?: return null
        val library = pack.library ?: return null
        val target = CampusLibraryResolver.resolve(library)
        val adapter = target?.adapter
        val assetJsPath = adapter?.assetJsPath?.takeIf { it.isNotBlank() } ?: library.assetJsPath
        if (assetJsPath.isBlank()) return null
        return CampusLibraryScriptSource(
            packId = packId,
            schoolId = target?.school?.id ?: library.schoolId,
            adapterId = adapter?.adapterId ?: library.adapterId,
            assetJsPath = assetJsPath,
            importUrl = library.importUrl?.takeIf { it.isNotBlank() }
                ?: adapter?.importUrl?.takeIf { it.isNotBlank() },
            scriptPath = scriptPath,
            resourceFolder = target?.school?.resourceFolder?.takeIf { it.isNotBlank() }
                ?: target?.school?.id ?: library.schoolId,
            adapterSource = adapter?.source ?: AdapterData.SOURCE_AI_DOCK,
            adapterName = adapter?.adapterName ?: library.adapterName,
        )
    }

    /** 距上次成功更新索引已超过 7 天、从未更新过或没有本地目录时需要自动更新。 */
    fun catalogueNeedsRefresh(now: Long = Clock.System.now().toEpochMilliseconds()): Boolean {
        if (cachedCatalogue() == null) return true
        val last = AppStorage.store(PREFS_NAME).getLong(KEY_CATALOGUE_UPDATED_AT, 0L)
        return last <= 0L || now - last > AUTO_UPDATE_INTERVAL_MS
    }

    /** 上次选中的适配器 id；未安装或未选择返回 null。 */
    fun selectedPackId(): String? {
        val id = AppStorage.store(PREFS_NAME).getString(KEY_SELECTED, "").trim()
        if (!CampusPackParser.isValidId(id) || id !in installedIds()) return null
        return id
    }

    fun selectPack(id: String) {
        if (!CampusPackParser.isValidId(id) || id !in installedIds()) return
        AppStorage.store(PREFS_NAME).edit { putString(KEY_SELECTED, id) }
    }

    fun clearSelectedPack() {
        AppStorage.store(PREFS_NAME).edit { remove(KEY_SELECTED) }
    }

    fun installedIds(): Set<String> {
        val persisted = AppStorage.store(PREFS_NAME).getStringSet(KEY_INSTALLED, emptySet())
            .filter { CampusPackParser.isValidId(it) }
            .toSet()
        val debugId = debugPack?.id ?: return persisted
        return persisted + debugId
    }

    /** 读取已下载到本地的功能包；未安装或文件损坏返回 null。调试包优先于同 id 的已安装包。 */
    fun installedPack(id: String): CampusPack? {
        debugPack?.takeIf { it.id == id }?.let { return it }
        if (id !in installedIds()) return null
        val file = packFile(id)
        if (!file.exists()) return null
        return try {
            CampusPackParser.parsePack(file.readText())
        } catch (e: Exception) {
            NexioLog.e(TAG, "本地功能包解析失败: ${e.message}")
            null
        }
    }

    fun installedPacks(): List<CampusPack> = installedIds().mapNotNull(::installedPack)

    /** 卸载功能包：删本地清单并清掉该包保存的账号配置。 */
    fun uninstall(id: String) {
        if (debugPack?.id == id) debugPack = null
        if (CampusPackParser.isValidId(id)) packFile(id).delete()
        val remaining = installedIds() - id
        val prefs = AppStorage.store(PREFS_NAME)
        val selected = prefs.getString(KEY_SELECTED, "")
        prefs.edit {
            putStringSet(KEY_INSTALLED, remaining)
            if (selected == id) remove(KEY_SELECTED)
            if (prefs.getString(KEY_LIBRARY_PACK, "") == id) {
                remove(KEY_LIBRARY_PACK)
                remove(KEY_LIBRARY_SCRIPT)
            }
        }
        CampusPackStore.clear(id)
    }

    private suspend fun download(url: String): ByteArray? = try {
        val response = http.get(url, maxBytes = MAX_DOWNLOAD_BYTES)
        if (response.isSuccessful && !response.truncated && response.bytes.isNotEmpty()) response.bytes else null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}