package com.haooz.chedule.ui.activities.campus

import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.L
import com.haooz.chedule.i18n.L10n

/** toast 里失败原因的最大字数，超出截断，避免把整段异常信息弹出来。 */
private const val MaxBriefReasonLength = 20

private val TimeoutError = L("请求超时", "Request timed out", "請求逾時", "請求逾時", "タイムアウトしました")
private val NetworkError = L("网络不可用", "Network unavailable", "網路不可用", "網絡不可用", "ネットワークに接続できません")
private val UnknownError = L("未知错误", "Unknown error", "未知錯誤", "未知錯誤", "不明なエラー")
private val NeedSchoolAccount = L("请先配置学校账号", "Configure a school account first", "請先設定學校帳號", "請先設定學校帳號", "先に学校アカウントを設定してください")

/**
 * 校园模块的短 toast 文案：把异常归类成一句短原因，过长时截断，
 * 避免把语言运行时 / 网络库的整段异常原样弹给用户。
 *
 * [prefix] 是带 %s 的失败模板（如「下载失败：%s」）；原因本身已说清是哪件事失败
 * （以「失败」结尾）或属于未配置提示时，直接返回原因，不再重复套前缀。
 */
internal fun briefCampusError(prefix: L10n, e: Throwable): String {
    val raw = safeCampusReason(e)
    val lower = raw.lowercase()
    val name = e::class.simpleName.orEmpty().lowercase()
    val reason = when {
        raw == CampusStr.packMissingForService() -> NeedSchoolAccount()
        "timeout" in lower || "timed out" in lower || "timeout" in name -> TimeoutError()
        isNetworkError(lower, name) -> NetworkError()
        raw.isBlank() -> UnknownError()
        raw.length > MaxBriefReasonLength -> raw.take(MaxBriefReasonLength - 1) + "…"
        else -> raw
    }
    return if (reason == NeedSchoolAccount() || reason.endsWith("失败")) reason else prefix(reason)
}

private val sensitiveResponse = Regex(
    """(?i)https?://|<(?:!doctype|html|body|form)|(?:cookie|authorization|token|ticket|password|sessionid|密码)\s*[:=]|bearer\s+""",
)

// 异常消息、cause 和 suppressed 可能包含带令牌的 URL 或响应正文。日志只保留异常类型和代码位置。
private val campusFrame = Regex("""\s*at [\w.$-]+\((?:SourceFile|[\w.$-]+\.(?:kt|java)):\d+\)""")

internal fun campusSyncTrace(error: Throwable): String = buildString {
    append(error::class.simpleName)
    error.stackTraceToString().lineSequence().filter { campusFrame.matches(it) }.take(16).forEach {
        append('\n').append(it)
    }
}

/** 不在登录页、同步页或提示中回显带凭据的地址和响应正文。 */
internal fun safeCampusReason(e: Throwable, values: Collection<String> = emptyList()): String {
    val line = normalizeErrorMessage(e).take(512)
    if (line.isBlank() || sensitiveResponse.containsMatchIn(line)) return UnknownError()
    return values.filter { it.isNotBlank() }.sortedByDescending { it.length }
        .fold(line) { message, value -> message.replace(value, "•••") }.take(120)
}

/** 取首行消息并去掉 `java.lang.IllegalStateException: ` 这类异常类前缀。 */
private fun normalizeErrorMessage(e: Throwable): String {
    val line = (e.message ?: e::class.simpleName.orEmpty()).lineSequence().firstOrNull().orEmpty().trim()
    val colon = line.indexOf(": ")
    if (colon > 0) {
        val head = line.substring(0, colon)
        if ('.' in head && ' ' !in head) return line.substring(colon + 2).trim()
    }
    return line
}

private fun isNetworkError(lower: String, name: String): Boolean =
    "unknownhost" in name || "connect" in name || "socket" in name || "ioexception" in name ||
        "unable to resolve host" in lower || "failed to connect" in lower ||
        "connection refused" in lower || "connection reset" in lower ||
        "network is unreachable" in lower || "no route to host" in lower
