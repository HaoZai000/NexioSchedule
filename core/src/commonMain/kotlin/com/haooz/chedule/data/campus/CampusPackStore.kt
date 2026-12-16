package com.haooz.chedule.data.campus

import com.haooz.chedule.data.platform.displayText
import com.haooz.chedule.data.storage.AppStorage

/**
 * 功能包账号配置的通用存储：不关心字段含义，按「包 id + 字段 key」原样存取。
 * 字段定义（key、标签、是否必填、是否密钥）全部来自云端包清单。
 */
object CampusPackStore {
    private const val PREFS_NAME = "campus_packs"
    private const val VALUE_PREFIX = "v:"

    private val prefs get() = AppStorage.store(PREFS_NAME)

    fun get(packId: String): Map<String, String> {
        val prefix = "$VALUE_PREFIX$packId:"
        return prefs.all().mapNotNull { (key, value) ->
            if (!key.startsWith(prefix) || value !is String) return@mapNotNull null
            key.removePrefix(prefix) to value
        }.toMap()
    }

    fun save(packId: String, values: Map<String, String>) {
        prefs.edit {
            for ((key, value) in values) putString("$VALUE_PREFIX$packId:$key", value)
        }
    }

    fun clear(packId: String) {
        val prefix = "$VALUE_PREFIX$packId:"
        val keys = prefs.all().keys.filter { it.startsWith(prefix) }
        prefs.edit { keys.forEach { remove(it) } }
    }

    /** 是否已保存了该包的全部必填字段（自动拉取成绩/考试前用来跳过未配置的包）。 */
    fun isConfigured(pack: CampusPack): Boolean {
        val values = get(pack.id)
        return pack.fields.filter { it.required }.all { !values[it.key].orEmpty().isBlank() }
    }

    /**
     * 合并已保存值与本次输入（密钥类字段留空表示沿用旧值），校验必填与 URL 格式。
     * 不合法抛 [IllegalArgumentException]，消息可直接展示。
     */
    fun resolve(pack: CampusPack, stored: Map<String, String>, draft: Map<String, String>): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for (field in pack.fields) {
            val input = draft[field.key]?.trim().orEmpty()
            val value = when {
                field.kind == CampusFieldKind.SECRET && input.isEmpty() -> stored[field.key].orEmpty()
                input.isEmpty() && field.defaultValue.isNotEmpty() -> field.defaultValue
                else -> input
            }
            val label = field.label.resolve()
            if (field.required && value.isBlank()) {
                throw IllegalArgumentException(
                    displayText("请填写：$label", "Fill in: $label", "請填寫：$label", "請填寫：$label", "入力してください：$label")
                )
            }
            if (field.kind == CampusFieldKind.URL && value.isNotBlank() &&
                !Regex("""https?://[^/?#\s]+(?:/[^?#\s]*)?""").matches(value.trimEnd('/'))
            ) {
                throw IllegalArgumentException(
                    displayText(
                        "请输入完整的 HTTP 或 HTTPS 地址", "Enter a full HTTP or HTTPS URL",
                        "請輸入完整的 HTTP 或 HTTPS 位址", "請輸入完整的 HTTP 或 HTTPS 位址",
                        "完全な HTTP または HTTPS の URL を入力してください",
                    )
                )
            }
            result[field.key] = value
        }
        return result
    }
}