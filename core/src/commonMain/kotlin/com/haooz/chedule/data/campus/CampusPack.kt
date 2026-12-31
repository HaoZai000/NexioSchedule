package com.haooz.chedule.data.campus

import com.haooz.chedule.data.platform.DisplayLang
import com.haooz.chedule.data.util.optBoolean
import com.haooz.chedule.data.util.optInt
import com.haooz.chedule.data.util.optJsonArray
import com.haooz.chedule.data.util.optJsonObject
import com.haooz.chedule.data.util.optString
import com.haooz.chedule.data.util.parseJsonObject
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * 校园功能包（协议 v2）：应用本地只保留通用接口与求值/执行引擎，
 * 具体某套教务系统（青果、正方、强智……）的字段、接口地址、签名算法、响应映射
 * 全部写在云端下发的包清单里，由应用下载到本地后读取执行。
 *
 * 包清单字段：
 * - id / name / description / version / maintainer：基本信息（文案支持多语言）
 * - fields：账号配置项（key、标签、类型、是否必填、默认值）
 * - prepare：预请求步骤（如登录取 token、取当前学期），响应体绑定为 `body`
 * - defs：包内函数定义（[CampusExpr] 表达式），供请求与映射复用
 * - capabilities：能力列表，每项声明 kind（timetable / records）与执行规格
 */

/** 多语言文本：键为 BCP-47 标签（zh-CN / zh-TW / zh-HK / ja / en），缺省回退。 */
data class CampusLocalizedText(val values: Map<String, String>) {
    fun resolve(tag: String = DisplayLang.tag): String {
        values[tag]?.takeIf { it.isNotBlank() }?.let { return it }
        val lang = tag.substringBefore('-').lowercase()
        values.entries.firstOrNull { it.key.substringBefore('-').lowercase() == lang && it.value.isNotBlank() }
            ?.let { return it.value }
        values["zh-CN"]?.takeIf { it.isNotBlank() }?.let { return it }
        values["en"]?.takeIf { it.isNotBlank() }?.let { return it }
        return values.values.firstOrNull { it.isNotBlank() }.orEmpty()
    }
}

/** 应用认识的通用能力类型：周期课表接口、行记录列表接口。 */
object CampusCapabilityKind {
    const val TIMETABLE = "timetable"
    const val RECORDS = "records"
}

/** 功能包分类：学校专属（教务系统）或通用工具。 */
object CampusPackCategory {
    const val SCHOOL = "school"
    const val TOOL = "tool"

    fun isValid(value: String): Boolean = value == SCHOOL || value == TOOL
}

enum class CampusFieldKind { TEXT, SECRET, URL }

data class CampusPackField(
    val key: String,
    val label: CampusLocalizedText,
    val kind: CampusFieldKind = CampusFieldKind.TEXT,
    val required: Boolean = true,
    val defaultValue: String = "",
    /** 表单分组标题；同一分组字段会合并到同一张卡片的标题下，为空时归入「账号配置」。 */
    val group: CampusLocalizedText? = null,
)

/** 通用 HTTP 请求描述，url / vars / body / headers 都是表达式。 */
data class CampusRequestSpec(
    val method: String,
    val url: CampusExpr,
    val contentType: String,
    val vars: List<Pair<String, CampusExpr>>,
    val body: List<Pair<String, CampusExpr>>,
    /**
     * 可选：整个请求体的结构化表达式（对象/数组字面量或 toMap），按 JSON 序列化发送，
     * 用于嵌套 JSON 接口（如统一认证 doLogin 的 dataField 子对象）。
     * 声明后优先于 [body]，仅对非 GET 且 contentType 含 json 的请求生效。
     */
    val bodyJson: CampusExpr? = null,
    val headers: List<Pair<String, CampusExpr>>,
    /** 为 true 时响应按纯文本返回（不解析 JSON），供抓取 HTML 页面再用 regexFirst 等提取 */
    val raw: Boolean = false,
    /** 可选字符集（如 gbk）；为空时自动从响应 HTML 的 meta/Content-Type 片段识别，默认 UTF-8。 */
    val charset: String = "",
    /** 为 true 时响应按原始字节返回（如验证码图片），不做文本解码。 */
    val binary: Boolean = false,
    /**
     * 为 true 时不交给平台自动跟随 3xx，由运行时逐跳跟随并吸收每一跳的 Set-Cookie
     * （如 WebVPN SSO 链：丢弃中间跳 Cookie 会无限 302 自循环）。最多跟 12 跳。
     */
    val manualRedirect: Boolean = false,
    /** 为 true 时非 2xx 响应不直接抛错，把响应体交给步骤的 check/message 判断（如 401 页面自带错误提示）。 */
    val acceptHttpError: Boolean = false,
)

/**
 * 预请求步骤：每次同步前按顺序执行一次。
 * - 响应体绑定为 `body`；
 * - [check] 为假时中断并抛出 [errorText]（或用 [message] 从响应里取服务端错误文案）；
 * - [outputs] 求值后写入后续请求环境（如 `token`、`termId`）。
 */
data class CampusPrepareStep(
    val request: CampusRequestSpec,
    val outputs: List<Pair<String, CampusExpr>>,
    val check: CampusExpr? = null,
    val message: CampusExpr? = null,
    val errorText: CampusLocalizedText? = null,
)

/**
 * 自动登录配置（每次同步前执行，可多次尝试）：
 * 典型流程是「打开登录页取隐藏字段/会话路径 -> 下载验证码并识别 -> POST 登录」，
 * [success] 在最后一步响应上求值，为假且还有次数时清空会话重试；次数用尽抛 [errorText]。
 */
data class CampusLoginSpec(
    val attempts: Int,
    val steps: List<CampusPrepareStep>,
    val success: CampusExpr,
    /** 登录最终失败时从响应中提取的提示（如学校返回的 alert 文本）。 */
    val message: CampusExpr? = null,
    /** 失败后是否不可重试（如密码错误、账号锁定），避免重复提交把账号锁死。 */
    val stop: CampusExpr? = null,
    val errorText: CampusLocalizedText? = null,
    /** 登录成功后的内存会话缓存时长（分钟，默认 15，范围 1-120）；仅内存保存，不持久化。 */
    val sessionTtlMinutes: Int = 15,
    /**
     * 会话失效判定表达式：在后续每次请求响应上求值（变量：`body` 为原始响应文本、`finalUrl`、`httpStatus`）。
     * 为真时引擎清掉缓存会话并自动重新登录一次后重试。
     */
    val sessionExpired: CampusExpr? = null,
)

/** 课表行映射：每天桶里的一条记录（或平铺模式下的每一行）如何抽成统一字段。 */
data class CampusTimetableRowSpec(
    val name: CampusExpr,
    val code: CampusExpr,
    val group: CampusExpr,
    val teacher: CampusExpr,
    val room: CampusExpr,
    val sections: CampusExpr,
    val note: CampusExpr,
    /** 平铺模式必填：行内星期几（1=周一 … 7=周日）。 */
    val day: CampusExpr? = null,
    /** 整学期单次返回模式必填：行内周次数组（如 `weekRanges(row['zcd'])`）。 */
    val weeks: CampusExpr? = null,
    /** 可选：单课真实开始/结束时间（HH:mm）；两者同时合法且 end > start 时覆盖全局作息。 */
    val startTime: CampusExpr? = null,
    val endTime: CampusExpr? = null,
)

/** once 课表返回空结果时的通用回退：按候选变量组合（如其它候选学期）重试。 */
data class CampusTimetableFallback(
    /** 表达式：返回候选变量对象列表，如 `[{'xnm':'2026','xqm':'12'}]`；每项覆盖进环境后重跑预请求与课表请求。 */
    val candidates: CampusExpr,
    /** 最多尝试的候选数量（默认 4）。 */
    val maxTries: Int = 4,
)

data class CampusTimetableSpec(
    override val id: String,
    override val title: CampusLocalizedText,
    override val action: CampusLocalizedText,
    val request: CampusRequestSpec,
    /** 整学期一次返回（行内自带周次）：只请求一次，按每行的 `row.weeks` 展开 */
    val once: Boolean,
    /** 按单节返回的接口（如超星）把同一天连续节次合并成一段 */
    val mergeAdjacent: Boolean = false,
    /** 先不带 week 调一次探测接口拿总周数 */
    val probe: Boolean,
    /** 可选：总周数表达式；once 模式省略时按课程周次自动推断 */
    val totalWeeks: CampusExpr? = null,
    /** 响应回显的周次校验，可省略表示响应不带周次信息 */
    val weekNumber: CampusExpr?,
    val term: CampusExpr,
    val maxSections: CampusExpr,
    /** 可选：开学日期表达式（YYYY-MM-DD），同步后写入目标课表的开学日 */
    val startDate: CampusExpr? = null,
    /** 可选：作息时间表达式，返回 `["HH:mm-HH:mm", ...]` 或 `{number, start, end}` 列表，同步后写入目标课表作息 */
    val timeSlots: CampusExpr? = null,
    /** 7 个天桶在响应里的键名（周一到周日）；与 [rows] 二选一 */
    val days: List<String>,
    /** 平铺模式：响应体 -> 行数组（行内自带星期），与 [days] 二选一 */
    val rows: CampusExpr?,
    val row: CampusTimetableRowSpec,
    /** 可选：once 模式空结果时的候选回退（仅 once 模式支持）。 */
    val fallback: CampusTimetableFallback? = null,
    override val check: CampusExpr? = null,
    override val message: CampusExpr? = null,
    override val errorText: CampusLocalizedText? = null,
) : CampusCapabilitySpec {
    override val kind: String get() = CampusCapabilityKind.TIMETABLE
}

data class CampusRecordColumn(
    val label: CampusLocalizedText?,
    val expr: CampusExpr,
    /** 可选语义键（如 time/location/seat/score/credits）：供应用把记录映射成日程或汇总，不参与展示文案。 */
    val key: String = "",
)

/**
 * 记录类能力的通用分页：每页请求前把 `page`（从 1 开始）与 `pageSize` 写入表达式环境，
 * 包内请求体可用 `str(page)` / `str(pageSize)` 引用；响应 `rows` 每页都会求值并合并。
 */
data class CampusRecordsPagination(
    val size: Int = 100,
    /** 表达式：在当前响应上求总条数（如 `int(pick(body, ['totalResult']))`）；省略时按「本页不足 size 即结束」判断。 */
    val total: CampusExpr? = null,
    val maxPages: Int = 20,
)

data class CampusRecordsSpec(
    override val id: String,
    override val title: CampusLocalizedText,
    override val action: CampusLocalizedText,
    val request: CampusRequestSpec,
    /** 响应 -> 原始行数组 */
    val rows: CampusExpr,
    /** 行 -> 标题 */
    val rowTitle: CampusExpr,
    val columns: List<CampusRecordColumn>,
    /** 能力级预请求（如正方教务先取 __VIEWSTATE 再 POST 查询全部学期）。 */
    val prepare: List<CampusPrepareStep> = emptyList(),
    /** 响应是否为可解析的正常页面；为假时用 [message] 抛错，避免把教务提示页当成“暂无数据”。 */
    override val check: CampusExpr? = null,
    override val message: CampusExpr? = null,
    override val errorText: CampusLocalizedText? = null,
    /** 可选：多页拉取（如成绩列表）。 */
    val pagination: CampusRecordsPagination? = null,
    val parameters: List<CampusQueryParam> = emptyList(),
) : CampusCapabilitySpec {
    override val kind: String get() = CampusCapabilityKind.RECORDS
}

sealed interface CampusCapabilitySpec {
    val check: CampusExpr?
    val message: CampusExpr?
    val errorText: CampusLocalizedText?
    val id: String
    val title: CampusLocalizedText
    val action: CampusLocalizedText
    val kind: String
}

data class CampusCapabilitySummary(val id: String, val title: CampusLocalizedText)

data class CampusPackSummary(
    val id: String,
    val name: CampusLocalizedText,
    val description: CampusLocalizedText,
    val version: String,
    val maintainer: String,
    val capabilities: List<CampusCapabilitySummary>,
    /** 包清单在仓库里的相对路径，约定为 `packs/<id>/standard.json`。 */
    val path: String,
    val category: String = CampusPackCategory.SCHOOL,
    val extension: ExtensionSummary? = null,
    val extensionDeclared: Boolean = extension != null,
)

data class CampusPackCatalogue(
    val protocolVersion: Int,
    val packs: List<CampusPackSummary>,
    val incomplete: Boolean = false,
    val webLoginApprovals: Map<String, CampusWebLoginApproval> = emptyMap(),
)

/** 只有仓库索引可登记非 edu.cn 的地址对，标准包不能自行授权。 */
data class CampusWebLoginApproval(val entry: String, val target: String) {
    init {
        val label = "[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?"
        val directory = Regex("""https://$label\.($label\.cn)/(?:[a-zA-Z0-9_-]+/)*""")
        val school = requireNotNull(directory.matchEntire(target)).groupValues[1]
        require(school !in campusPublicSuffixes && directory.matchEntire(entry)?.groupValues?.get(1) == school)
    }
}

/** 用户在 entry 完成统一认证。只有 target 目录参与教务查询。 */
data class CampusWebLogin(
    val entry: String,
    val target: String,
    val guide: CampusLocalizedText,
    internal val approval: CampusWebLoginApproval? = null,
) {
    companion object {
        internal val eduDirectory = Regex("""https://[a-z0-9-]+\.([a-z0-9-]+\.edu\.cn)/(?:[a-zA-Z0-9_-]+/)*""")
    }

    init {
        require(guide.resolve().isNotBlank())
        if (approval != null) {
            require(entry == approval.entry && target == approval.target)
        } else {
            val school = requireNotNull(eduDirectory.matchEntire(target)).groupValues[1]
            require(eduDirectory.matchEntire(entry)?.groupValues?.get(1) == school)
        }
    }

    fun accepts(url: String): Boolean {
        val origin = runCatching { CampusOrigin.parse(url) }.getOrNull() ?: return false
        val path = "${origin.scheme}://${origin.authority}${origin.path}"
        return path.startsWith(target) && path.none { it == '\\' || it == '%' } &&
            path.split('/').none { it == "." || it == ".." }
    }
}

data class CampusPack(
    val id: String,
    val name: CampusLocalizedText,
    val description: CampusLocalizedText,
    val version: String,
    val maintainer: String,
    val fields: List<CampusPackField>,
    val login: CampusLoginSpec? = null,
    val webLogin: CampusWebLogin? = null,
    val prepare: List<CampusPrepareStep> = emptyList(),
    val defs: Map<String, CampusExpr>,
    val capabilities: List<CampusCapabilitySpec>,
    /** 功能包自带的验证码识别模型（表达式函数 `captcha(image, name)` 使用）。 */
    val captchaModels: Map<String, CampusCaptchaModel> = emptyMap(),
    val category: String = CampusPackCategory.SCHOOL,
    /** 共享认证时，新增拓展字段只用于查询，不参与教务登录和会话键。 */
    internal val sharedLoginKeys: Set<String>? = null,
    /** 标准包课表声明的作息时间表达式；共享认证的拓展包继承下来供时间筛选控件换算节次。 */
    internal val timeSlotsExpr: CampusExpr? = null,
) {
    fun capability(id: String): CampusCapabilitySpec? = capabilities.firstOrNull { it.id == id }

    fun timetableCapability(): CampusTimetableSpec? = capabilities.filterIsInstance<CampusTimetableSpec>().firstOrNull()

    fun recordsCapabilities(): List<CampusRecordsSpec> = capabilities.filterIsInstance<CampusRecordsSpec>()
}

object CampusPackParser {
    const val PROTOCOL_VERSION = 2

    private val ID_PATTERN = Regex("^[a-z0-9][a-z0-9_-]{0,63}$")
    private val FIELD_KEY_PATTERN = Regex("^[A-Za-z_][A-Za-z0-9_]{0,31}$")
    private val DEF_NAME_PATTERN = Regex("^[A-Za-z_][A-Za-z0-9_]{0,63}$")

    fun isValidId(id: String): Boolean = ID_PATTERN.matches(id)

    fun expectedPath(id: String): String = "packs/$id/standard.json"
    fun validPath(id: String, path: String) = path == expectedPath(id) || path == "packs/$id.json"

    /** 解析目录索引：单条非法跳过；协议版本过高不返回任何包，避免按旧语义解释新格式。 */
    private fun protocol(root: JsonObject): Int {
        val number = root["protocol_version"] as? JsonPrimitive
        require(number != null && !number.isString) { "缺少 protocol_version" }
        return requireNotNull(number.content.toIntOrNull()) { "protocol_version 必须为整数" }
    }

    fun parseCatalogue(text: String): CampusPackCatalogue {
        val root = parseJsonObject(text)
        val protocolVersion = protocol(root)
        if (protocolVersion > PROTOCOL_VERSION) return CampusPackCatalogue(protocolVersion, emptyList())
        require(protocolVersion == PROTOCOL_VERSION)
        val packs = root.optJsonArray("packs")?.mapNotNull { element ->
            runCatching { element.asSummary() }.getOrNull()
        }.orEmpty().distinctBy { it.id }
        val approvals = root["webLoginApprovals"]?.let { entries ->
            require(entries is JsonObject)
            entries.mapValues { (id, pair) ->
                require(isValidId(id) && pair is JsonObject && pair.keys == setOf("entry", "target"))
                CampusWebLoginApproval(pair.optString("entry"), pair.optString("target"))
            }
        }.orEmpty()
        return CampusPackCatalogue(protocolVersion, packs, packs.size != root.optJsonArray("packs")?.size, approvals)
    }

    /** 解析下载下来的功能包清单；字段缺失、表达式非法都会抛异常，保证落盘的都是可执行包。 */
    fun parsePack(text: String, catalogue: () -> CampusPackCatalogue? = { null }): CampusPack {
        val pack = parseSpec(parseJsonObject(text), catalogue)
        require(pack.timetableCapability() != null) { "缺少 timetable 能力" }
        require(pack.recordsCapabilities().none { it.id in extensionServices || it.parameters.isNotEmpty() }) {
            "拓展服务与查询参数只能在 extension.json 声明"
        }
        return pack
    }

    /** 单独测试记录、登录等片段时不要求完整发布清单。 */
    internal fun parseSpec(text: String): CampusPack = parseSpec(parseJsonObject(text))

    internal fun parseSpec(root: JsonObject, catalogue: () -> CampusPackCatalogue? = { null }): CampusPack {
        val protocolVersion = protocol(root)
        require(protocolVersion == PROTOCOL_VERSION) { "功能包协议版本过高：$protocolVersion" }
        val id = root.optString("id").trim()
        require(isValidId(id)) { "功能包 id 不合法" }
        val version = root.optString("version").trim()
        require(version.isNotBlank()) { "功能包缺少版本号" }
        val rawFields = root.optJsonArray("fields").orEmpty()
        val fields = rawFields.map { it.asField() }
        require(fields.map { it.key }.toSet().size == fields.size) { "功能包字段 key 重复" }
        val defs = parseDefs(root.optJsonObject("defs"))
        val captchaModels = parseCaptchaModels(root.optJsonObject("captcha_models"))
        val login = parseLogin(root.optJsonObject("login"))
        val prepare = parsePrepare(root.optJsonArray("prepare"))
        val webLogin = root["webLogin"]?.let { value ->
            require(value is JsonObject && value.keys == setOf("entry", "guide"))
            require(login == null && prepare.firstOrNull()?.check != null)
            require(fields.any { it.key == "cookie" && it.kind == CampusFieldKind.SECRET && it.required })
            val target = fields.single { it.key == "baseUrl" && it.kind == CampusFieldKind.URL && it.required }
            val entry = value.optString("entry")
            val approval = if (CampusWebLogin.eduDirectory.matches(target.defaultValue)) null else {
                // 通用字段解析会 trim，登记的包 id 和目录须与原文逐字相符。
                val rawTarget = rawFields[fields.indexOf(target)] as JsonObject
                require(root["id"] == JsonPrimitive(id) && rawTarget["default"] == JsonPrimitive(target.defaultValue))
                requireNotNull(catalogue()?.webLoginApprovals?.get(id))
            }
            CampusWebLogin(entry, target.defaultValue, requireNotNull(value.text("guide")), approval)
        }
        val category = root.optString("category").trim().lowercase().ifBlank { CampusPackCategory.SCHOOL }
        require(CampusPackCategory.isValid(category)) { "功能包分类不合法" }
        val capabilities = root.optJsonArray("capabilities")?.map { element ->
            parseCapability(element as? JsonObject ?: throw IllegalArgumentException("能力描述必须是对象"))
        }.orEmpty()
        require(capabilities.isNotEmpty()) { "功能包未声明能力" }
        require(capabilities.map { it.id }.toSet().size == capabilities.size) { "功能包能力 id 重复" }
        return CampusPack(
            id = id,
            name = root.text("name") ?: CampusLocalizedText(mapOf("zh-CN" to id)),
            description = root.text("description") ?: CampusLocalizedText(emptyMap()),
            version = version,
            maintainer = root.optString("maintainer").trim(),
            fields = fields,
            login = login,
            webLogin = webLogin,
            prepare = prepare,
            defs = defs,
            captchaModels = captchaModels,
            capabilities = capabilities,
            category = category,
            timeSlotsExpr = capabilities.filterIsInstance<CampusTimetableSpec>().firstOrNull()?.timeSlots,
        )
    }

    private fun parsePrepare(array: kotlinx.serialization.json.JsonArray?): List<CampusPrepareStep> {
        if (array == null) return emptyList()
        return array.map { element -> parsePrepareStep(element, requireEffect = true, owner = "prepare") }
    }

    private fun parseLogin(obj: JsonObject?): CampusLoginSpec? {
        if (obj == null) return null
        val stepsArray = obj.optJsonArray("steps") ?: error("login 缺少 steps")
        val steps = stepsArray.map { element -> parsePrepareStep(element, requireEffect = false, owner = "login") }
        require(steps.isNotEmpty()) { "login 步骤不能为空" }
        val attempts = obj.optInt("attempts", 3).coerceIn(1, 6)
        val successText = obj.optString("success").trim()
        require(successText.isNotEmpty()) { "login 缺少 success" }
        return CampusLoginSpec(
            attempts = attempts,
            steps = steps,
            success = CampusExpr.parse(successText),
            message = obj.textExpr("message"),
            stop = obj.textExpr("stop"),
            errorText = obj.text("error"),
            sessionTtlMinutes = obj.optInt("sessionTtlMinutes", 15).coerceIn(1, 120),
            sessionExpired = obj.textExpr("sessionExpired"),
        )
    }

    private fun parsePrepareStep(element: JsonElement, requireEffect: Boolean, owner: String): CampusPrepareStep {
        val obj = element as? JsonObject ?: error("$owner 步骤必须是对象")
        val request = parseRequest(obj.optJsonObject("request") ?: error("$owner 缺少 request"))
        val outputs = parsePairs(obj, "outputs")
        val check = obj.textExpr("check")
        val message = obj.textExpr("message")
        require(!requireEffect || check != null || outputs.isNotEmpty()) { "$owner 步骤没有输出也没有校验" }
        return CampusPrepareStep(request, outputs, check, message, obj.text("error"))
    }

    private fun parseDefs(obj: JsonObject?): Map<String, CampusExpr> {
        if (obj == null) return emptyMap()
        return obj.mapNotNull { (name, value) ->
            val exprText = (value as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@mapNotNull null
            if (!DEF_NAME_PATTERN.matches(name)) return@mapNotNull null
            name to CampusExpr.parse(exprText)
        }.toMap()
    }

    private fun parseCaptchaModels(obj: JsonObject?): Map<String, CampusCaptchaModel> {
        if (obj == null) return emptyMap()
        require(obj.size <= 8) { "验证码模型数量过多" }
        return obj.mapNotNull { (name, value) ->
            if (!DEF_NAME_PATTERN.matches(name)) return@mapNotNull null
            val modelObj = value as? JsonObject ?: throw IllegalArgumentException("验证码模型 $name 必须是对象")
            name to CampusCaptchaModel.parse(name, modelObj)
        }.toMap()
    }

    private fun JsonElement.asSummary(): CampusPackSummary {
        val obj = this as? JsonObject ?: error("索引条目必须是对象")
        val id = obj.optString("id").trim()
        require(isValidId(id)) { "id 不合法" }
        val path = obj.optString("path").trim()
        require(validPath(id, path)) { "路径不合法" }
        val version = obj.optString("version").trim()
        require(version.isNotBlank()) { "缺少版本号" }
        val category = obj.optString("category").trim().lowercase().ifBlank { CampusPackCategory.SCHOOL }
        require(CampusPackCategory.isValid(category)) { "分类不合法" }
        val capabilities = obj.optJsonArray("capabilities")?.mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val capId = item.optString("id").trim()
            if (capId.isBlank()) return@mapNotNull null
            CampusCapabilitySummary(capId, item.text("title") ?: CampusLocalizedText(mapOf("zh-CN" to capId)))
        }.orEmpty()
        return CampusPackSummary(
            id = id,
            name = obj.text("name") ?: CampusLocalizedText(mapOf("zh-CN" to id)),
            description = obj.text("description") ?: CampusLocalizedText(emptyMap()),
            version = version,
            maintainer = obj.optString("maintainer").trim(),
            capabilities = capabilities.distinctBy { it.id },
            path = path,
            extensionDeclared = "extension" in obj,
            extension = obj.optJsonObject("extension")?.let { runCatching { ExtensionSummary.parse(id, it) }.getOrNull() },
            category = category,
        )
    }

    internal fun JsonElement.asField(): CampusPackField {
        val obj = this as? JsonObject ?: error("字段描述必须是对象")
        val key = obj.optString("key").trim()
        require(FIELD_KEY_PATTERN.matches(key)) { "字段 key 不合法：$key" }
        val kind = when (obj.optString("kind").trim().lowercase()) {
            "secret" -> CampusFieldKind.SECRET
            "url" -> CampusFieldKind.URL
            else -> CampusFieldKind.TEXT
        }
        require(kind != CampusFieldKind.SECRET || obj.optString("default").isEmpty()) { "密钥禁止预填" }
        return CampusPackField(
            key = key,
            label = obj.text("label") ?: CampusLocalizedText(mapOf("zh-CN" to key)),
            kind = kind,
            required = obj.optBoolean("required", true),
            defaultValue = obj.optString("default").trim(),
            group = obj.text("group"),
        )
    }

    internal fun parseCapability(obj: JsonObject): CampusCapabilitySpec {
        val id = obj.optString("id").trim()
        require(id.isNotBlank()) { "能力缺少 id" }
        val kind = obj.optString("kind").trim()
        require((kind == CampusCapabilityKind.TIMETABLE) == (id == "timetable")) { "课表能力 id 必须为 timetable" }
        val action = obj.text("action")
        val title = obj.text("title") ?: action ?: CampusLocalizedText(mapOf("zh-CN" to id))
        val resolvedAction = action ?: title
        return when (kind) {
            CampusCapabilityKind.TIMETABLE -> parseTimetable(id, title, resolvedAction, obj)
            CampusCapabilityKind.RECORDS -> parseRecords(id, title, resolvedAction, obj)
            else -> throw IllegalArgumentException("不支持的能力类型：$kind")
        }
    }

    private fun parseTimetable(
        id: String, title: CampusLocalizedText, action: CampusLocalizedText, obj: JsonObject,
    ): CampusTimetableSpec {
        val days = obj.optJsonArray("days")?.mapNotNull { element ->
            (element as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.takeIf { it.isNotEmpty() }
        }.orEmpty()
        require(days.size <= 7) { "days 不能超过 7 项" }
        val rowsExpr = obj.textExpr("rows")
        require((days.isNotEmpty() && rowsExpr == null) || (days.isEmpty() && rowsExpr != null)) {
            "timetable 需要 days（按天分桶）或 rows（平铺行）之一"
        }
        val row = obj.optJsonObject("row") ?: error("timetable 缺少 row")
        val rowDay = row.textExpr("day")
        require(rowsExpr == null || rowDay != null) { "平铺模式需要 row.day" }
        val once = obj.optBoolean("once", false)
        val totalWeeksExpr = obj.textExpr("totalWeeks")
        require(once || totalWeeksExpr != null) { "非 once 模式需要 totalWeeks" }
        val rowWeeks = row.textExpr("weeks")
        require(!once || (rowsExpr != null && rowWeeks != null)) { "once 模式需要 rows 与 row.weeks" }
        val weekNumber = obj.textExpr("weekNumber")
        val fallback = obj.optJsonObject("fallback")?.let { fallbackObj ->
            require(once) { "timetable.fallback 仅支持 once 模式" }
            CampusTimetableFallback(
                candidates = requireNotNull(fallbackObj.textExpr("candidates")),
                maxTries = fallbackObj.optInt("maxTries", 4).coerceIn(1, 12),
            )
        }
        return CampusTimetableSpec(
            id = id, title = title, action = action,
            request = parseRequest(obj.optJsonObject("request") ?: error("timetable 缺少 request")),
            check = obj.textExpr("check"),
            message = obj.textExpr("message"),
            errorText = obj.text("error"),
            once = once,
            mergeAdjacent = obj.optBoolean("mergeAdjacent", false),
            probe = obj.optBoolean("probe", true),
            totalWeeks = totalWeeksExpr,
            weekNumber = weekNumber,
            term = expr(obj.optString("term"), "term"),
            maxSections = expr(obj.optString("maxSections"), "maxSections"),
            startDate = obj.textExpr("startDate"),
            timeSlots = obj.textExpr("timeSlots"),
            days = days,
            rows = rowsExpr,
            row = CampusTimetableRowSpec(
                name = expr(row.optString("name"), "row.name"),
                code = expr(row.optString("code"), "row.code"),
                group = expr(row.optString("group", "\"\""), "row.group"),
                teacher = expr(row.optString("teacher", "\"\""), "row.teacher"),
                room = expr(row.optString("room", "\"\""), "row.room"),
                sections = expr(row.optString("sections"), "row.sections"),
                note = expr(row.optString("note", "\"\""), "row.note"),
                day = rowDay,
                weeks = rowWeeks,
                startTime = row.textExpr("startTime"),
                endTime = row.textExpr("endTime"),
            ),
            fallback = fallback,
        )
    }

    internal fun JsonObject.textExpr(key: String): CampusExpr? {
        if (key !in this) return null
        val value = this[key] as? JsonPrimitive
        require(value?.isString == true) { "$key 必须为表达式" }
        return expr(value.content, key)
    }

    private fun parseRecords(
        id: String, title: CampusLocalizedText, action: CampusLocalizedText, obj: JsonObject,
    ): CampusRecordsSpec {
        val columns = obj.optJsonArray("columns")?.mapNotNull { element ->
            val column = element as? JsonObject ?: return@mapNotNull null
            val exprText = column.optString("expr").trim()
            if (exprText.isEmpty()) return@mapNotNull null
            CampusRecordColumn(column.text("label"), CampusExpr.parse(exprText), column.optString("key").trim())
        }.orEmpty()
        val rowTitleText = obj.optString("rowTitle").trim()
        val pagination = obj.optJsonObject("pagination")?.let { pageObj ->
            val totalText = pageObj.optString("total").trim()
            CampusRecordsPagination(
                size = pageObj.optInt("size", 100).coerceIn(1, 500),
                total = totalText.takeIf { it.isNotEmpty() }?.let { CampusExpr.parse(it) },
                maxPages = pageObj.optInt("maxPages", 20).coerceIn(1, 100),
            )
        }
        return CampusRecordsSpec(
            id = id, title = title, action = action,
            request = parseRequest(obj.optJsonObject("request") ?: error("records 缺少 request")),
            rows = expr(obj.optString("rows"), "rows"),
            rowTitle = expr(rowTitleText, "rowTitle"),
            columns = columns,
            prepare = parsePrepare(obj.optJsonArray("prepare")),
            check = obj.textExpr("check"),
            message = obj.textExpr("message"),
            errorText = obj.text("error"),
            pagination = pagination,
            parameters = obj.queryParameters(),
        )
    }

    internal fun parseRequest(obj: JsonObject): CampusRequestSpec {
        val method = obj.optString("method", "GET").trim().uppercase().ifBlank { "GET" }
        require(method in setOf("GET", "POST", "PUT", "DELETE")) { "不支持的请求方法：$method" }
        val body = parsePairs(obj, "body")
        val bodyJson = obj.textExpr("bodyJson")
        require(bodyJson == null || (body.isEmpty() && method != "GET" &&
            obj.optString("contentType").contains("json", ignoreCase = true))) { "bodyJson 需要独立的 JSON 请求体" }
        require(method == "GET" || body.isNotEmpty() || bodyJson != null) { "缺少请求体" }
        return CampusRequestSpec(
            method = method,
            url = expr(obj.optString("url"), "request.url"),
            contentType = obj.optString("contentType").trim().ifBlank { "application/x-www-form-urlencoded" },
            vars = parsePairs(obj, "vars"),
            body = body,
            bodyJson = bodyJson,
            headers = parsePairs(obj, "headers"),
            raw = obj.optBoolean("raw", false),
            charset = obj.optString("charset").trim(),
            binary = obj.optBoolean("binary", false),
            manualRedirect = obj.optBoolean("manualRedirect", false),
            acceptHttpError = obj.optBoolean("acceptHttpError", false),
        )
    }

    /** [`["名字", "表达式"], ...] 或 {"名字": "表达式"} 两种写法都接受。 */
    private fun parsePairs(obj: JsonObject, key: String): List<Pair<String, CampusExpr>> {
        val array = obj.optJsonArray(key)
        if (array != null) {
            return array.mapNotNull { element ->
                val pair = element as? kotlinx.serialization.json.JsonArray ?: return@mapNotNull null
                val name = (pair.getOrNull(0) as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
                    ?: return@mapNotNull null
                val exprText = (pair.getOrNull(1) as? JsonPrimitive)?.takeIf { it.isString }?.content
                    ?: return@mapNotNull null
                name to CampusExpr.parse(exprText)
            }
        }
        val map = obj.optJsonObject(key) ?: return emptyList()
        return map.mapNotNull { (name, value) ->
            val exprText = (value as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@mapNotNull null
            name to CampusExpr.parse(exprText)
        }
    }

    private fun expr(text: String, field: String): CampusExpr {
        val trimmed = text.trim()
        require(trimmed.isNotEmpty()) { "缺少表达式：$field" }
        return CampusExpr.parse(trimmed)
    }

    internal fun JsonObject.text(key: String): CampusLocalizedText? {
        val element = this[key] ?: return null
        return when (element) {
            is JsonPrimitive -> if (element.isString) CampusLocalizedText(mapOf("zh-CN" to element.content)) else null
            is JsonObject -> {
                val map = element.mapNotNull { (lang, value) ->
                    val text = (value as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@mapNotNull null
                    lang to text
                }.toMap()
                if (map.isEmpty()) null else CampusLocalizedText(map)
            }
            else -> null
        }
    }
}
