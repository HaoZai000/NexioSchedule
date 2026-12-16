package com.haooz.chedule.data.campus

import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.util.jsonObjectOf
import com.haooz.chedule.data.util.parseJsonArray
import com.haooz.chedule.data.util.toJsonElement
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** 成绩查询结果（grades 能力）的本地缓存；刷新成功后整份覆盖，离线也能查看上次成绩。 */
object CampusGradeStore {
    private const val PREFS_NAME = "campus_grades"
    private const val KEY_RECORDS = "records"

    private val prefs get() = AppStorage.store(PREFS_NAME)

    fun load(): List<CampusRecord> {
        val raw = prefs.getString(KEY_RECORDS, "")
        if (raw.isBlank()) return emptyList()
        return runCatching {
            parseJsonArray(raw).mapNotNull { element ->
                val obj = element as? JsonObject ?: return@mapNotNull null
                val title = (obj["title"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                val details = (obj["details"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                    .orEmpty()
                val fields = (obj["fields"] as? JsonObject)
                    ?.mapNotNull { (key, value) ->
                        val text = (value as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                        key to text
                    }
                    ?.toMap()
                    .orEmpty()
                CampusRecord(title, details, fields)
            }
        }.getOrElse { emptyList() }
    }

    fun save(records: List<CampusRecord>) {
        val payload = records.map { record ->
            jsonObjectOf(
                "title" to record.title,
                "details" to record.details,
                "fields" to record.fields,
            )
        }
        prefs.edit { putString(KEY_RECORDS, toJsonElement(payload).toString()) }
    }

    fun clear() {
        prefs.edit { remove(KEY_RECORDS) }
    }
}
