package com.haooz.chedule.data.campus

import com.haooz.chedule.data.util.todayLocalDate
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** 拓展 records 查询参数在客户端使用的控件样式。 */
enum class CampusQueryWidget { TEXT, DROPDOWN, DIALOG, RANGE, TIME, DATE }

/** 下拉/弹层参数的可选项；[visibleWhen] 按其他参数的当前值过滤选项（如教学楼依赖校区）。 */
data class CampusQueryOption(
    val value: String,
    val label: CampusLocalizedText,
    val visibleWhen: Map<String, String> = emptyMap(),
)

/** 动态选项来源：按其他参数当前值请求选项列表，与静态前缀 [CampusQueryParam.options] 合并展示。 */
data class CampusQueryOptionSource(
    val request: CampusRequestSpec,
    val dependsOn: List<String> = emptyList(),
    val check: CampusExpr? = null,
    val rows: CampusExpr,
    val value: CampusExpr,
    val label: CampusExpr,
)

data class CampusQueryParam(
    val key: String,
    val label: CampusLocalizedText,
    val required: Boolean = true,
    val defaultValue: String = "",
    val widget: CampusQueryWidget = CampusQueryWidget.TEXT,
    val options: List<CampusQueryOption> = emptyList(),
    /** [CampusQueryWidget.RANGE] 的起止范围（含端点）。 */
    val min: Int = 1,
    val max: Int = 1,
    /** 动态选项来源；仅 [CampusQueryWidget.DROPDOWN] / [CampusQueryWidget.DIALOG] 支持。 */
    val optionsSource: CampusQueryOptionSource? = null,
) {
    internal val dependencies = options.flatMap { it.visibleWhen.keys }.toSet() + optionsSource?.dependsOn.orEmpty()

    fun initialValue(today: LocalDate): String =
        if (widget == CampusQueryWidget.DATE && defaultValue.isEmpty()) today.toString() else defaultValue
}

private val queryRange = Regex("""(-?[0-9]+)-(-?[0-9]+)""")

fun parseQueryRange(raw: String): IntRange? {
    val (start, end) = queryRange.matchEntire(raw)?.destructured ?: return null
    val first = start.toIntOrNull() ?: return null
    val last = end.toIntOrNull() ?: return null
    return (first..last).takeUnless { it.isEmpty() }
}

private val queryParamKeyPattern = Regex("""[A-Za-z_][A-Za-z0-9_]{0,31}""")
private val queryParamKeys = setOf("key", "label", "required", "default", "widget", "options", "min", "max", "optionsSource")
private val queryOptionKeys = setOf("value", "label", "when")
private val queryOptionSourceKeys = setOf(
    "method", "url", "contentType", "vars", "body", "headers",
    "raw", "charset", "binary", "manualRedirect", "acceptHttpError",
    "dependsOn", "check", "rows", "value", "label",
)

private fun JsonElement.string(): String {
    val value = jsonPrimitive
    require(value.isString)
    return value.content.trim()
}

private fun JsonObject.label() = with(CampusPackParser) {
    requireNotNull(text("label")?.takeIf { it.resolve().isNotBlank() }) { "缺少标签" }
}

private fun JsonObject.optionSource(): CampusQueryOptionSource = with(CampusPackParser) {
    require(keys.all { it in queryOptionSourceKeys })
    val request = parseRequest(this@optionSource)
    require(request.method == "GET" && !request.binary) { "动态选项只支持只读 GET" }
    val deps = get("dependsOn")?.jsonArray.orEmpty().map { it.string() }
    require(deps.distinct() == deps) { "动态选项依赖重复" }
    CampusQueryOptionSource(
        request = request,
        dependsOn = deps,
        check = textExpr("check"),
        rows = requireNotNull(textExpr("rows")),
        value = textExpr("value") ?: CampusExpr.parse("row['value']"),
        label = textExpr("label") ?: CampusExpr.parse("row['label']"),
    )
}

private fun JsonObject.queryParam(): CampusQueryParam {
    require(keys.all { it in queryParamKeys }) { "查询参数字段非法" }
    val key = getValue("key").string()
    require(queryParamKeyPattern.matches(key) && key != "query") { "查询参数 key 不合法：$key" }
    val widget = CampusQueryWidget.valueOf((get("widget")?.string() ?: "text").uppercase())
    val options = get("options")?.jsonArray.orEmpty().map {
        val option = it.jsonObject
        require(option.keys.all { field -> field in queryOptionKeys })
        val filters = option["when"]?.jsonObject.orEmpty().mapValues { (_, v) -> v.string() }
        CampusQueryOption(option.getValue("value").string(), option.label(), filters)
    }
    val source = get("optionsSource")?.jsonObject?.optionSource()
    if (widget == CampusQueryWidget.DROPDOWN || widget == CampusQueryWidget.DIALOG) {
        require(options.isNotEmpty() || source != null) { "查询参数 $key 需要可选项" }
        require(options.distinctBy { it.value }.size == options.size) { "查询参数选项重复：$key" }
    } else {
        require("options" !in this && source == null) { "查询参数 $key 不支持选项" }
    }
    val range = if (widget == CampusQueryWidget.RANGE) {
        val min = getValue("min").jsonPrimitive
        val max = getValue("max").jsonPrimitive
        require(!min.isString && !max.isString && max.int.toLong() - min.int in 0..200)
        min.int..max.int
    } else {
        require("min" !in this && "max" !in this)
        1..1
    }
    val required = get("required")?.jsonPrimitive?.let {
        require(!it.isString)
        requireNotNull(it.booleanOrNull) { "查询参数 required 必须是布尔值：$key" }
    } ?: true
    val default = get("default")?.string().orEmpty()
    if (default.isNotEmpty()) {
        when (widget) {
            CampusQueryWidget.RANGE, CampusQueryWidget.TIME -> {
                val bounds = if (widget == CampusQueryWidget.TIME) 1..30 else range
                val initial = requireNotNull(parseQueryRange(default))
                require(initial.first in bounds && initial.last in bounds)
            }
            CampusQueryWidget.DATE -> require(LocalDate.Formats.ISO.parseOrNull(default) != null) { "默认日期无效：$key" }
            else -> Unit
        }
    }
    return CampusQueryParam(key, label(), required, default, widget, options, range.first, range.last, source)
}

internal fun JsonObject.queryParameters(): List<CampusQueryParam> {
    val params = get("parameters")?.jsonArray ?: return emptyList()
    require(params.size <= 12)
    return params.map { it.jsonObject.queryParam() }.also { it.dependencyOrder() }
}

/** 显示顺序由包决定。联动时先更新上游，一次遍历即可清理所有受影响的选项。 */
fun List<CampusQueryParam>.dependencyOrder(): List<CampusQueryParam> {
    val pending = associateBy { it.key }.toMutableMap()
    require(pending.size == size) { "查询参数重复" }
    val resolved = linkedMapOf<String, CampusQueryParam>()
    while (pending.isNotEmpty()) {
        val next = requireNotNull(pending.values.firstOrNull { resolved.keys.containsAll(it.dependencies) }) {
            "查询参数依赖不存在或循环引用：${pending.keys}"
        }
        resolved[next.key] = next
        pending.remove(next.key)
    }
    return resolved.values.toList()
}

internal fun CampusRecordsSpec.queryValues(
    inputs: Map<String, String>,
    today: LocalDate = todayLocalDate(),
): Map<String, String> {
    require(inputs.keys.all { key -> parameters.any { it.key == key } })
    return parameters.associate { param ->
        val input = inputs[param.key]?.trim()
        val value = if (input == null || param.widget == CampusQueryWidget.DATE && input.isEmpty()) {
            param.initialValue(today)
        } else input
        require(!param.required || value.isNotEmpty()) { "缺少查询参数：${param.key}" }
        param.key to value
    }
}
