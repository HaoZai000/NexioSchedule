package com.haooz.chedule.data.campus

import com.haooz.chedule.data.util.optJsonArray
import com.haooz.chedule.data.util.optString
import com.haooz.chedule.data.util.parseJsonObject
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private val extensionVersion = Regex("""(?:0|[1-9][0-9]{0,8})(?:\.(?:0|[1-9][0-9]{0,8})){2}""")
private val schoolUrl = Regex("""https://[A-Za-z0-9.-]+(?::[0-9]{1,5})?(?:[/?#][^\s\\]*)?""")

data class ExtensionSummary(val version: String, val path: String, val services: List<String>) {
    companion object {
        internal fun parse(id: String, obj: JsonObject): ExtensionSummary {
            val version = obj.optString("version")
            val path = obj.optString("path")
            require(extensionVersion.matches(version) && path == "packs/$id/extension.json")
            val services = obj.optJsonArray("capabilities").orEmpty().map { (it as JsonPrimitive).content }
            validateServices(services)
            return ExtensionSummary(version, path, services)
        }
    }
}

internal val extensionServices = setOf("classrooms", "water", "electricity", "utilities")

private fun validateServices(ids: List<String>) {
    require(ids.isNotEmpty() && ids.distinct() == ids)
    require(ids.all { it in extensionServices })
    require("utilities" !in ids || ("water" !in ids && "electricity" !in ids))
}

data class CampusAppEntry(
    val packageName: String,
    val name: CampusLocalizedText,
    val guide: CampusLocalizedText,
    val webAlternative: String?,
    val webTitle: CampusLocalizedText?,
)

data class ExtensionAction(
    val id: String,
    val title: CampusLocalizedText,
    val url: String? = null,
    val app: CampusAppEntry? = null,
    val auth: String? = null,
)

/** 同一身份可供多个服务使用，配置和表单只包含该组新增的字段。 */
class ExtensionAuthProfile internal constructor(
    val id: String,
    val label: CampusLocalizedText?,
    val standard: CampusPack,
    val pack: CampusPack,
    val version: String,
    val shared: Boolean,
) {
    val storageId = "${standard.id}.extension.$id"
    val needsSetup get() = pack.fields.isNotEmpty()
    private val fieldKeys = pack.fields.map { it.key }.toSet()
    private fun binding() = CampusPackStore.sourceKey(standard.id) + ":" + version

    fun saved(): Map<String, String>? {
        if (!needsSetup) return emptyMap()
        val data = CampusPackStore.get(storageId)
        if (data["@source"] != binding()) return null
        return data.filterKeys { it in fieldKeys }
    }

    fun save(values: Map<String, String>) {
        require(values.keys.all { it in fieldKeys })
        CampusPackStore.save(storageId, values + ("@source" to binding()))
    }

    fun reset() = CampusPackStore.clear(storageId)

    fun credentials(values: Map<String, String>): Map<String, String> {
        require(values.keys.all { it in fieldKeys })
        return if (shared) CampusPackStore.get(standard.id) + values else values
    }
}

class CampusExtension private constructor(
    val standard: CampusPack,
    val version: String,
    val profiles: Map<String, ExtensionAuthProfile>,
    val actions: List<ExtensionAction>,
) {
    fun profileFor(actionId: String): ExtensionAuthProfile? =
        actions.firstOrNull { it.id == actionId }?.auth?.let(profiles::get)

    companion object {
        fun parse(base: CampusPack, text: String): CampusExtension = with(CampusPackParser) {
            val root = parseJsonObject(text)
            require(root["protocol_version"] == JsonPrimitive(2) && root.optString("id") == base.id)
            val version = root.optString("version")
            require(extensionVersion.matches(version))
            require(root.keys.all { it in setOf("id", "version", "protocol_version", "authProfiles", "capabilities") })
            val groups = root["authProfiles"]?.let { requireNotNull(it as? JsonObject) }.orEmpty()
            require(groups.keys.all { isValidId(it) })
            val caps = root.optJsonArray("capabilities").orEmpty().map { it as JsonObject }
            val actions = caps.map { cap ->
                val id = cap.optString("id")
                val title = requireNotNull(cap.text("title"))
                if (cap.optString("kind") == "app") {
                    require(cap.keys.all { it in setOf("id", "kind", "title", "packageName", "appName",
                        "guide", "webAlternative", "webTitle") })
                    val target = cap.optString("packageName")
                    require(Regex("""[a-zA-Z][a-zA-Z0-9_]*(?:\.[a-zA-Z][a-zA-Z0-9_]*)+""").matches(target))
                    val page = cap.optString("webAlternative").takeIf { it.isNotBlank() }
                    val webTitle = cap.text("webTitle")
                    require((page == null) == (webTitle == null))
                    require(page == null || Regex("""https://[A-Za-z0-9.-]+(?:/[^?#\s\\]*)?""").matches(page))
                    val app = CampusAppEntry(target, requireNotNull(cap.text("appName")),
                        requireNotNull(cap.text("guide")), page, webTitle)
                    ExtensionAction(id, title, app = app)
                } else if (cap.optString("kind") == "web") {
                    val url = cap.optString("url")
                    require(cap.keys.all { it in setOf("id", "title", "kind", "url") })
                    require(schoolUrl.matches(url))
                    ExtensionAction(id, title, url)
                } else {
                    require(cap.optString("kind") == "records")
                    val auth = requireNotNull((cap["auth"] as? JsonPrimitive)?.takeIf { it.isString }?.content)
                    require(auth in groups)
                    ExtensionAction(id, title, auth = auth)
                }
            }
            validateServices(actions.map { it.id })
            require(actions.none { a -> base.capability(a.id) != null })
            val records = caps.filter { it.optString("kind") == "records" }.groupBy { it.optString("auth") }
            require(groups.keys == records.keys)
            val profiles = groups.mapValues { (name, raw) ->
                require(raw is JsonObject)
                parseProfile(base, version, name, raw, records.getValue(name))
            }
            CampusExtension(base, version, profiles, actions)
        }

        private fun parseField(obj: JsonObject) = with(CampusPackParser) {
            require(obj.text("label")?.resolve()?.isNotBlank() == true)
            require("required" !in obj || obj["required"] in setOf(JsonPrimitive(true), JsonPrimitive(false)))
            require("default" !in obj || (obj["default"] as? JsonPrimitive)?.isString == true)
            require(obj.optString("kind", "text") in setOf("text", "secret", "url"))
            obj.asField().also { require(obj["key"] == JsonPrimitive(it.key)) }
        }

        private fun parseProfile(
            base: CampusPack, version: String, name: String, group: JsonObject, records: List<JsonObject>,
        ): ExtensionAuthProfile = with(CampusPackParser) {
            val mode = group.optString("mode")
            require(mode == "standard" || mode == "independent")
            val shared = mode == "standard"
            val common = setOf("mode", "label", "fields")
            val independent = setOf("login", "prepare", "defs", "captcha_models")
            require(group.keys.all { it in common || (!shared && it in independent) })
            val label = group.text("label")
            require("label" !in group || label?.resolve()?.isNotBlank() == true)
            require("fields" !in group || group["fields"] is JsonArray)
            val fields = group.optJsonArray("fields").orEmpty().map { parseField(requireNotNull(it as? JsonObject)) }
            require(fields.distinctBy { it.key } == fields && fields.none { it.key == "query" })
            val effective = if (shared) {
                require(fields.none { f -> base.fields.any { it.key == f.key } })
                base.copy(fields = fields, capabilities = records.map { parseCapability(it) },
                    sharedLoginKeys = base.fields.map { it.key }.toSet())
            } else {
                // 白名单构造独立规格，避免从教务或相邻认证组继承登录步骤和模型。
                val spec = JsonObject(group.filterKeys { it in independent } + mapOf(
                    "protocol_version" to JsonPrimitive(2), "id" to JsonPrimitive(base.id),
                    "version" to JsonPrimitive(version), "capabilities" to JsonArray(records),
                ))
                parseSpec(spec).copy(id = "${base.id}.extension.$name", fields = fields)
            }
            require(fields.isEmpty() || effective.login != null || effective.prepare.any { it.check != null })
            require(fields.none { it.key in effective.defs } && "query" !in effective.defs)
            for (record in effective.recordsCapabilities()) {
                require(effective.timeSlotsExpr != null || record.parameters.none { it.widget == CampusQueryWidget.TIME }) {
                    "时间筛选需要共享标准包 timeSlots"
                }
                require(record.columns.isNotEmpty())
                require(record.request.method in setOf("GET", "POST") &&
                    record.prepare.all { it.request.method in setOf("GET", "POST") })
            }
            ExtensionAuthProfile(name, label, base, effective, version, shared)
        }
    }
}
