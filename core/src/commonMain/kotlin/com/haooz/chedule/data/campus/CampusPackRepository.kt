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
import kotlinx.coroutines.withContext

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

        fun catalogueFile(): AppFile = AppFiles.root.resolve("campus/$CATALOGUE_NAME")

        fun packFile(id: String): AppFile = AppFiles.root.resolve("campus/${CampusPackParser.expectedPath(id)}")

        /** 进程内共享实例，保住「最近一次成功的远端」避免每次下载先等一次超时。 */
        val shared: CampusPackRepository by lazy { CampusPackRepository() }
    }

    private var lastGoodBase: String? = null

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
            packFile(summary.id).writeBytes(bytes)
            val installed = installedIds() + summary.id
            AppStorage.store(PREFS_NAME).edit { putStringSet(KEY_INSTALLED, installed) }
            return@withContext pack
        }
        error("功能包下载失败")
    }

    fun installedIds(): Set<String> =
        AppStorage.store(PREFS_NAME).getStringSet(KEY_INSTALLED, emptySet())
            .filter { CampusPackParser.isValidId(it) }
            .toSet()

    /** 读取已下载到本地的功能包；未安装或文件损坏返回 null。 */
    fun installedPack(id: String): CampusPack? {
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
        if (CampusPackParser.isValidId(id)) packFile(id).delete()
        val remaining = installedIds() - id
        AppStorage.store(PREFS_NAME).edit { putStringSet(KEY_INSTALLED, remaining) }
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