package com.haooz.chedule.data.campus

import com.haooz.chedule.data.storage.InMemoryKeyValueStore

/** 一次查询使用同一个包、身份和会话。临时包即使同名也不能读取正式配置。 */
class CampusAccount internal constructor(
    val pack: CampusPack,
    val credentials: Map<String, String>,
    internal val local: LocalCampusData? = null,
) {
    val temporary get() = local != null
    val source = local?.source ?: CampusPackStore.sourceKey(pack.id)
    // 正式包 id 不允许含点。显式导入的课程、考试保留，重复导入只更新本地包的记录。
    val importId = if (temporary) "local.${pack.id}" else pack.id

    fun runtime() = CampusPackRuntime(sessionCache = local?.sessions ?: CampusSessionCache.shared)
}

/** 随临时身份一起释放，不复用正式账号的缓存、课表绑定或自动更新频率。 */
internal class LocalCampusData(val sessions: CampusSessionCache) {
    val source = "local:" + kotlin.uuid.Uuid.random().toString()
    val updates = InMemoryKeyValueStore()
    val syncTimes = InMemoryKeyValueStore()
    val grades = InMemoryKeyValueStore()
    val credits = InMemoryKeyValueStore()
}
