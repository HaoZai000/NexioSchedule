package com.haooz.chedule.data.caldav

import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import com.haooz.chedule.data.platform.HttpTimeouts
import com.haooz.chedule.data.platform.createHttpService
import com.haooz.chedule.data.util.formatIcsTimestamp
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

enum class CalDavErrorKind {
    InvalidUrl,
    Network,
    Unauthorized,
    DigestAuthUnsupported,
    Forbidden,
    NotFound,
    NotCalDav,
    NoCalendars,
    NoEvents,
    ServerError,
    UnsupportedReport,
    TooLarge,
    RedirectCrossSite,
    RedirectLoop,
}

class CalDavException(
    val kind: CalDavErrorKind,
    val httpCode: Int = 0,
    val detail: String = "",
    /** 跨站重定向目标：给用户「请直接填写这个地址」用。 */
    val redirectTarget: String? = null,
) : Exception("CalDAV error $kind ($httpCode): $detail")

data class CalDavCalendar(
    val href: String,
    val displayName: String,
    val colorHex: String?,
)

data class CalDavIcsObject(
    val href: String,
    val etag: String,
    val icsText: String,
)

/**
 * 最小 CalDAV 客户端（RFC 4791 / 6764 / 6578 常用子集）：
 * Basic 预认证；3xx 手动逐跳（OkHttp 会把非 GET 的 301 降级为 GET，iCloud 还会跳到账号专属主机）；
 * 发现：当前地址 → `/.well-known/caldav` → current-user-principal → calendar-home-set → Depth:1 列日历；
 * 拉取：REPORT calendar-query（带 time-range），不支持时降级 PROPFIND 取 calendar-data。
 */
class CalDavClient(
    serverUrl: String,
    private val username: String,
    private val password: String,
    private val http: HttpService = createHttpService(HttpTimeouts(connectSeconds = 10, readSeconds = 30)),
) {
    private val baseUrl: String = normalizeCalDavServerUrl(serverUrl)
        ?: throw CalDavException(CalDavErrorKind.InvalidUrl)

    suspend fun discover(): List<CalDavCalendar> {
        val origin = calDavOrigin(baseUrl)
        val candidates = ArrayList<String>()
        candidates.add(baseUrl)
        val wellKnown = "$origin/.well-known/caldav"
        if (wellKnown != baseUrl) candidates.add(wellKnown)

        val failures = ArrayList<CalDavException>()
        for (candidate in candidates) {
            try {
                val calendars = discoverFrom(candidate)
                if (calendars.isNotEmpty()) return calendars
            } catch (e: CancellationException) {
                throw e
            } catch (e: CalDavException) {
                when (e.kind) {
                    CalDavErrorKind.Unauthorized,
                    CalDavErrorKind.DigestAuthUnsupported,
                    CalDavErrorKind.Network,
                    CalDavErrorKind.RedirectCrossSite,
                    CalDavErrorKind.RedirectLoop,
                    CalDavErrorKind.TooLarge,
                    CalDavErrorKind.InvalidUrl -> throw e
                    else -> failures.add(e)
                }
            }
        }
        val priority = listOf(
            CalDavErrorKind.NotCalDav,
            CalDavErrorKind.NoCalendars,
            CalDavErrorKind.Forbidden,
            CalDavErrorKind.NotFound,
            CalDavErrorKind.ServerError,
            CalDavErrorKind.UnsupportedReport,
        )
        val failure = priority.firstNotNullOfOrNull { kind -> failures.firstOrNull { it.kind == kind } }
            ?: failures.firstOrNull()
        throw failure ?: CalDavException(CalDavErrorKind.NoCalendars)
    }

    private suspend fun discoverFrom(startUrl: String): List<CalDavCalendar> {
        val startBody = propfindBody(
            "d:current-user-principal",
            "d:resourcetype",
            "d:displayname",
            "cs:getctag",
        )
        val (startRes, effectiveUrl) = dav("PROPFIND", startUrl, startBody, depth = "0")
        if (startRes.code in listOf(400, 405, 501)) return emptyList()
        if (startRes.code == 403) throw CalDavException(CalDavErrorKind.Forbidden, startRes.code)
        if (startRes.code == 404) throw CalDavException(CalDavErrorKind.NotFound, startRes.code)
        if (startRes.code >= 500) throw CalDavException(CalDavErrorKind.ServerError, startRes.code)
        if (startRes.code !in 200..299) throw CalDavException(CalDavErrorKind.NotCalDav, startRes.code)
        if (!looksLikeMultistatus(startRes.text)) {
            throw CalDavException(CalDavErrorKind.NotCalDav, startRes.code)
        }
        val root = parseCalDavXml(startRes.text) ?: throw CalDavException(CalDavErrorKind.NotCalDav, startRes.code)
        if (root.name != "multistatus") throw CalDavException(CalDavErrorKind.NotCalDav, startRes.code)

        // 用户填的地址本身就是日历集合：直接返回它
        for (resp in root.childrenNamed("response")) {
            val props = propNodes(resp)
            val types = resourceTypesOf(props)
            if ("calendar" in types) {
                val href = resp.childText("href")?.trim().orEmpty()
                val url = withTrailingSlash(if (href.isNotEmpty()) resolveCalDavUrl(effectiveUrl, href) else effectiveUrl)
                val display = props.firstOrNull { it.name == "displayname" }?.text?.trim().orEmpty()
                return listOf(CalDavCalendar(url, display.ifEmpty { fallbackName(url) }, calendarColor(props)))
            }
        }

        var principalUrl: String? = null
        for (resp in root.childrenNamed("response")) {
            val props = propNodes(resp)
            val cup = props.firstOrNull { it.name == "current-user-principal" }
            val href = cup?.childText("href")?.trim().orEmpty()
            if (href.isNotEmpty() && !href.equals("unauthenticated", ignoreCase = true)) {
                principalUrl = resolveCalDavUrl(effectiveUrl, href)
                break
            }
        }
        if (principalUrl == null) throw CalDavException(CalDavErrorKind.NotCalDav, startRes.code)

        val homeBody = propfindBody("c:calendar-home-set")
        val (homeRes, principalBase) = dav("PROPFIND", principalUrl, homeBody, depth = "0")
        if (homeRes.code !in 200..299) return emptyList()
        val homeRoot = parseCalDavXml(homeRes.text) ?: throw CalDavException(CalDavErrorKind.NotCalDav, homeRes.code)
        val homeHrefs = homeRoot.descendants("calendar-home-set")
            .flatMap { node -> node.childrenNamed("href").map { it.text.trim() } }
            .filter { it.isNotEmpty() }
        if (homeHrefs.isEmpty()) return emptyList()

        val listBody = propfindBody(
            "d:resourcetype",
            "d:displayname",
            "c:supported-calendar-component-set",
            "cs:getctag",
            "ical:calendar-color",
        )
        val result = ArrayList<CalDavCalendar>()
        val seen = HashSet<String>()
        for (homeHref in homeHrefs) {
            val homeUrl = withTrailingSlash(resolveCalDavUrl(principalBase, homeHref))
            val (listRes, listBase) = dav("PROPFIND", homeUrl, listBody, depth = "1")
            if (listRes.code !in 200..299) continue
            val listRoot = parseCalDavXml(listRes.text) ?: continue
            if (listRoot.name != "multistatus") continue
            for (resp in listRoot.childrenNamed("response")) {
                val href = resp.childText("href")?.trim().orEmpty()
                if (href.isEmpty()) continue
                val url = withTrailingSlash(resolveCalDavUrl(listBase, href))
                val props = propNodes(resp)
                if ("calendar" !in resourceTypesOf(props)) continue
                val components = props.firstOrNull { it.name == "supported-calendar-component-set" }
                    ?.childrenNamed("comp")
                    ?.mapNotNull { it.attrs["name"]?.uppercase() }
                    .orEmpty()
                if (components.isNotEmpty() && "VEVENT" !in components) continue
                if (!seen.add(url)) continue
                val display = props.firstOrNull { it.name == "displayname" }?.text?.trim().orEmpty()
                result.add(CalDavCalendar(url, display.ifEmpty { fallbackName(url) }, calendarColor(props)))
            }
        }
        if (result.isEmpty()) throw CalDavException(CalDavErrorKind.NoCalendars)
        return result
    }

    /** 拉取时间窗内的全部 VEVENT 资源（calendar-data 原文）。窗口必须给 UTC 时间戳。 */
    suspend fun fetchCalendarObjects(calendarHref: String, startUtcStamp: String, endUtcStamp: String): List<CalDavIcsObject> {
        val url = withTrailingSlash(calendarHref)
        val queryBody = buildString {
            append("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
            append("<c:calendar-query xmlns:d=\"DAV:\" xmlns:c=\"urn:ietf:params:xml:ns:caldav\">")
            append("<d:prop><d:getetag/><c:calendar-data/></d:prop>")
            append("<c:filter><c:comp-filter name=\"VCALENDAR\"><c:comp-filter name=\"VEVENT\">")
            append("<c:time-range start=\"").append(startUtcStamp).append("\" end=\"").append(endUtcStamp).append("\"/>")
            append("</c:comp-filter></c:comp-filter></c:filter>")
            append("</c:calendar-query>")
        }
        var queryFailure: CalDavException? = null
        try {
            val (res, _) = dav("REPORT", url, queryBody, depth = "1")
            if (res.code == 207) {
                try {
                    val parsed = parseCalendarObjects(res.text)
                    if (parsed.isNotEmpty()) return parsed
                    // 207 里没有任何 calendar-data：可能是解析失败，也可能是空日历；降级 PROPFIND 再确认一次。
                    queryFailure = CalDavException(CalDavErrorKind.UnsupportedReport, res.code)
                } catch (e: CalDavException) {
                    if (e.kind in FATAL_DAV_ERRORS) throw e
                    queryFailure = e
                }
            }
            if (res.code == 401) throw authFailure(res)
            if (res.code == 403) queryFailure = CalDavException(CalDavErrorKind.Forbidden, res.code)
            else if (res.code != 207) queryFailure = CalDavException(CalDavErrorKind.UnsupportedReport, res.code)
        } catch (e: CalDavException) {
            if (e.kind in FATAL_DAV_ERRORS) throw e
            queryFailure = e
        }

        val propfindBody = "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
            "<d:propfind xmlns:d=\"DAV:\" xmlns:c=\"urn:ietf:params:xml:ns:caldav\">" +
            "<d:prop><d:getetag/><c:calendar-data/></d:prop></d:propfind>"
        val (res, _) = dav("PROPFIND", url, propfindBody, depth = "1")
        if (res.code == 207) return parseCalendarObjects(res.text)
        if (res.code == 401) throw authFailure(res)
        if (res.code == 403) throw CalDavException(CalDavErrorKind.Forbidden, res.code)
        throw queryFailure ?: CalDavException(CalDavErrorKind.UnsupportedReport, res.code)
    }

    private fun parseCalendarObjects(xmlText: String): List<CalDavIcsObject> {
        val root = parseCalDavXml(xmlText) ?: throw CalDavException(CalDavErrorKind.NotCalDav)
        if (root.name != "multistatus") throw CalDavException(CalDavErrorKind.NotCalDav)
        val out = ArrayList<CalDavIcsObject>()
        var errorCode: Int? = null
        for (resp in root.childrenNamed("response")) {
            val responseCode = statusCodeOf(resp.childText("status"))
            if (responseCode != null && responseCode !in 200..299) {
                if (responseCode != 404) errorCode = errorCode ?: responseCode
                continue
            }
            val href = resp.childText("href")?.trim().orEmpty()
            val props = ArrayList<CalDavXmlNode>()
            for (propstat in resp.childrenNamed("propstat")) {
                val code = statusCodeOf(propstat.childText("status"))
                if (code != null && code !in 200..299) {
                    if (code != 404) errorCode = errorCode ?: code
                    continue
                }
                propstat.child("prop")?.let { props.addAll(it.children) }
            }
            val data = props.firstOrNull { it.name == "calendar-data" }?.text
            if (data.isNullOrBlank()) continue
            val etag = props.firstOrNull { it.name == "getetag" }?.text?.trim().orEmpty()
            out.add(CalDavIcsObject(href, etag, data))
        }
        // 整个 207 没有任何可用对象、却带着 response/propstat 错误（403/500 等）：绝不能当空日历吞掉，
        // 否则上层会把已有 cdav_ 课程全部清掉。
        if (out.isEmpty()) {
            errorCode?.let { code ->
                throw CalDavException(calDavErrorKindForStatus(code), code)
            }
        }
        return out
    }

    private suspend fun dav(
        method: String,
        url: String,
        body: String? = null,
        depth: String? = null,
    ): Pair<HttpResult, String> {
        var currentUrl = url
        var hops = 0
        val contentType = if (body != null) "application/xml; charset=utf-8" else null
        while (true) {
            val headers = LinkedHashMap<String, String>()
            headers["Authorization"] = basicAuthHeader(username, password)
            headers["Accept"] = "application/xml, text/xml, */*"
            if (depth != null) headers["Depth"] = depth
            val result = try {
                http.requestEx(
                    method = method,
                    url = currentUrl,
                    body = body,
                    contentType = contentType,
                    headers = headers,
                    followRedirects = false,
                    maxBytes = MAX_RESPONSE_BYTES,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                throw CalDavException(CalDavErrorKind.Network, detail = e.message.orEmpty())
            }
            if (result.truncated) throw CalDavException(CalDavErrorKind.TooLarge, result.code)
            if (result.code in listOf(301, 302, 303, 307, 308)) {
                val location = result.location.ifBlank { result.headers["location"].orEmpty() }
                if (location.isBlank() || hops >= MAX_REDIRECTS) {
                    throw CalDavException(CalDavErrorKind.RedirectLoop, result.code, location)
                }
                val next = resolveCalDavUrl(currentUrl, location)
                if (currentUrl.startsWith("https://", ignoreCase = true) && next.startsWith("http://", ignoreCase = true)) {
                    throw CalDavException(CalDavErrorKind.RedirectCrossSite, result.code, next, redirectTarget = next)
                }
                if (!isSameCalDavSite(currentUrl, next)) {
                    throw CalDavException(CalDavErrorKind.RedirectCrossSite, result.code, next, redirectTarget = next)
                }
                currentUrl = next
                hops++
                continue
            }
            if (result.code == 401) throw authFailure(result)
            return result to currentUrl
        }
    }

    private fun authFailure(result: HttpResult): CalDavException {
        val challenge = result.headers["www-authenticate"].orEmpty()
        val hasDigest = challenge.contains("digest", ignoreCase = true)
        val hasBasic = challenge.contains("basic", ignoreCase = true)
        return if (hasDigest && !hasBasic) {
            CalDavException(CalDavErrorKind.DigestAuthUnsupported, 401, challenge.take(160))
        } else {
            CalDavException(CalDavErrorKind.Unauthorized, 401, challenge.take(160))
        }
    }
}

private const val MAX_REDIRECTS = 5
private const val MAX_RESPONSE_BYTES = 8L * 1024L * 1024L

@OptIn(ExperimentalEncodingApi::class)
private fun basicAuthHeader(username: String, password: String): String =
    "Basic " + Base64.encode("$username:$password".encodeToByteArray())

private fun propfindBody(vararg props: String): String = buildString {
    append("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
    append("<d:propfind xmlns:d=\"DAV:\" xmlns:c=\"urn:ietf:params:xml:ns:caldav\" ")
    append("xmlns:cs=\"http://calendarserver.org/ns/\" xmlns:ical=\"http://apple.com/ns/ical/\">")
    append("<d:prop>")
    for (prop in props) append("<").append(prop).append("/>")
    append("</d:prop></d:propfind>")
}

private fun looksLikeMultistatus(text: String): Boolean {
    val head = text.take(400).lowercase()
    return "multistatus" in head || "<?xml" in head
}

private val FATAL_DAV_ERRORS = setOf(
    CalDavErrorKind.Unauthorized,
    CalDavErrorKind.DigestAuthUnsupported,
    CalDavErrorKind.RedirectCrossSite,
    CalDavErrorKind.RedirectLoop,
    CalDavErrorKind.Network,
    CalDavErrorKind.TooLarge,
)

private fun statusCodeOf(statusLine: String?): Int? =
    statusLine?.trim()?.split(' ')?.getOrNull(1)?.toIntOrNull()

private fun calDavErrorKindForStatus(code: Int): CalDavErrorKind = when (code) {
    401 -> CalDavErrorKind.Unauthorized
    403 -> CalDavErrorKind.Forbidden
    404 -> CalDavErrorKind.NotFound
    in 500..599 -> CalDavErrorKind.ServerError
    else -> CalDavErrorKind.UnsupportedReport
}

/** 收集 2xx propstat 里的属性节点（忽略 404 的 propstat 与整体 status）。 */
private fun propNodes(response: CalDavXmlNode): List<CalDavXmlNode> {
    val out = ArrayList<CalDavXmlNode>()
    for (propstat in response.childrenNamed("propstat")) {
        val status = propstat.childText("status").orEmpty()
        val code = status.trim().split(' ').getOrNull(1)?.toIntOrNull()
        if (code != null && code !in 200..299) continue
        propstat.child("prop")?.let { out.addAll(it.children) }
    }
    return out
}

private fun resourceTypesOf(props: List<CalDavXmlNode>): List<String> =
    props.filter { it.name == "resourcetype" }.flatMap { prop -> prop.children.map { it.name } }

private fun calendarColor(props: List<CalDavXmlNode>): String? =
    props.firstOrNull { it.name == "calendar-color" }?.text?.trim()?.takeIf { it.startsWith("#") }

private fun fallbackName(url: String): String {
    val parts = parseCalDavUrl(url)?.path?.trimEnd('/')?.split('/')?.filter { it.isNotEmpty() }.orEmpty()
    return parts.lastOrNull() ?: calDavOrigin(url)
}

/** 本地日期 00:00 → CalDAV time-range 需要的 UTC 基本格式 `yyyyMMddTHHmmssZ`。 */
fun formatCalDavUtcStamp(localDateTime: LocalDateTime, timeZone: TimeZone = TimeZone.currentSystemDefault()): String {
    val utc = localDateTime.toInstant(timeZone).toLocalDateTime(TimeZone.UTC)
    return utc.formatIcsTimestamp() + "Z"
}

// ── URL 规范化 / 解析 / 同站点判定 ──

data class CalDavUrlParts(
    val scheme: String,
    val authority: String,
    val path: String,
    val query: String,
)

fun parseCalDavUrl(url: String): CalDavUrlParts? {
    val schemeEnd = url.indexOf("://")
    if (schemeEnd <= 0) return null
    val scheme = url.substring(0, schemeEnd).lowercase()
    if (scheme != "http" && scheme != "https") return null
    var rest = url.substring(schemeEnd + 3)
    val hash = rest.indexOf('#')
    if (hash >= 0) rest = rest.substring(0, hash)
    var query = ""
    val q = rest.indexOf('?')
    if (q >= 0) {
        query = rest.substring(q)
        rest = rest.substring(0, q)
    }
    val slash = rest.indexOf('/')
    val authority: String
    val path: String
    if (slash < 0) {
        authority = rest
        path = ""
    } else {
        authority = rest.substring(0, slash)
        path = rest.substring(slash)
    }
    if (authority.isBlank()) return null
    return CalDavUrlParts(scheme, authority, path, query)
}

/** 用户填的地址补全协议、去掉尾部空白与多余斜杠；无法识别返回 null。 */
fun normalizeCalDavServerUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
    val parts = parseCalDavUrl(withScheme) ?: return null
    val path = parts.path.trimEnd('/')
    return "${parts.scheme}://${parts.authority}$path"
}

fun calDavOrigin(url: String): String {
    val p = parseCalDavUrl(url) ?: return url
    return "${p.scheme}://${p.authority}"
}

/** 相对 href 解析（RFC 3986 的常用子集：绝对 / 协议相对 / 根路径 / 相对路径 / 空）。 */
fun resolveCalDavUrl(baseUrl: String, href: String): String {
    val ref = href.trim()
    if (ref.isEmpty()) return baseUrl
    if (ref.startsWith("http://", ignoreCase = true) || ref.startsWith("https://", ignoreCase = true)) {
        return stripFragment(ref)
    }
    val base = parseCalDavUrl(baseUrl) ?: return ref
    if (ref.startsWith("//")) return "${base.scheme}:$ref"
    if (ref.startsWith("/")) return "${base.scheme}://${base.authority}${normalizePath(ref)}"
    if (ref.startsWith("?")) return "${base.scheme}://${base.authority}${base.path}$ref"
    val dir = base.path.substringBeforeLast('/', missingDelimiterValue = "").let { if (it.isEmpty()) "/" else "$it/" }
    return "${base.scheme}://${base.authority}${normalizePath(dir + ref)}"
}

private fun stripFragment(url: String): String {
    val hash = url.indexOf('#')
    return if (hash >= 0) url.substring(0, hash) else url
}

private fun normalizePath(pathWithQuery: String): String {
    val q = pathWithQuery.indexOf('?')
    val pathPart = if (q >= 0) pathWithQuery.substring(0, q) else pathWithQuery
    val query = if (q >= 0) pathWithQuery.substring(q) else ""
    val segments = ArrayList<String>()
    for (segment in pathPart.split('/')) {
        when (segment) {
            "", "." -> {}
            ".." -> if (segments.isNotEmpty()) segments.removeAt(segments.size - 1)
            else -> segments.add(segment)
        }
    }
    // 保留目录语义的尾斜杠（CalDAV 集合地址必须以 / 结尾）
    val keepTrailing = pathPart.endsWith("/") || pathPart.endsWith("/.") || pathPart.endsWith("/..")
    val joined = segments.joinToString("/")
    val suffix = if (keepTrailing && joined.isNotEmpty()) "/" else ""
    return "/" + joined + suffix + query
}

/** 集合地址统一带尾斜杠（不改变已有 query）。 */
fun withTrailingSlash(url: String): String {
    val p = parseCalDavUrl(url) ?: return url
    val path = if (p.path.endsWith("/") || p.path.isEmpty()) p.path.ifEmpty { "/" } else "${p.path}/"
    return "${p.scheme}://${p.authority}$path${p.query}"
}

/**
 * 是否同一站点：主机完全相同，或仅限 iCloud 的账号分片主机跳转
 * （caldav.icloud.com → pXX-caldav.icloud.com，Apple 官方发现流程）。
 * 不做通用「同后两段标签」判断：co.uk / github.io 这类公共后缀会把凭据带给别的站点。
 */
fun isSameCalDavSite(a: String, b: String): Boolean {
    val pa = parseCalDavUrl(a) ?: return false
    val pb = parseCalDavUrl(b) ?: return false
    // Basic 会随请求发给目标：禁止降级到 http，同协议下端口不同也算跨站（允许 http:80 → https:443 升级）。
    if (pa.scheme == "https" && pb.scheme == "http") return false
    val defaultUpgrade = pa.scheme == "http" && pb.scheme == "https" && portOf(pa) == 80 && portOf(pb) == 443
    if (!defaultUpgrade && portOf(pa) != portOf(pb)) return false
    val hostA = hostOf(pa.authority)
    val hostB = hostOf(pb.authority)
    if (hostA == hostB) return true
    if (isIpLike(hostA) || isIpLike(hostB)) return false
    return isICloudHost(hostA) && isICloudHost(hostB)
}

private fun portOf(parts: CalDavUrlParts): Int {
    val authority = parts.authority.substringAfterLast('@')
    val explicit = if (authority.startsWith("[")) {
        authority.substringAfter("]:", missingDelimiterValue = "")
    } else {
        authority.substringAfter(':', missingDelimiterValue = "")
    }.toIntOrNull()
    if (explicit != null) return explicit
    return if (parts.scheme == "https") 443 else 80
}

private fun isICloudHost(host: String): Boolean =
    host == "icloud.com" || host.endsWith(".icloud.com")

private fun hostOf(authority: String): String {
    val noUser = authority.substringAfterLast('@')
    return if (noUser.startsWith("[")) noUser.substringBefore(']').lowercase()
    else noUser.substringBefore(':').lowercase()
}

private fun isIpLike(host: String): Boolean =
    host.startsWith("[") || (host.split('.').size == 4 && host.split('.').all { it.isNotEmpty() && it.all(Char::isDigit) })

// ── CalDavXml: CalDAV XML 解析 ──

/**
 * 极简 XML 树节点：只按 localName 匹配（忽略命名空间前缀与大小写），供 CalDAV multistatus 解析使用。
 * commonMain 没有 DOM / XmlPullParser，也不值得为几个响应引入第三方库。
 */
class CalDavXmlNode(
    val name: String,
    val attrs: Map<String, String>,
    val children: List<CalDavXmlNode>,
    /** 直属文本（已做实体解码与 CDATA 合并）。 */
    val text: String,
) {
    fun child(localName: String): CalDavXmlNode? = children.firstOrNull { it.name == localName }
    fun childrenNamed(localName: String): List<CalDavXmlNode> = children.filter { it.name == localName }
    fun childText(localName: String): String? = child(localName)?.text
    fun descendants(localName: String): List<CalDavXmlNode> = buildList { collectDescendants(localName, this) }

    private fun collectDescendants(localName: String, out: MutableList<CalDavXmlNode>) {
        for (child in children) {
            if (child.name == localName) out.add(child)
            child.collectDescendants(localName, out)
        }
    }
}

private class MutableXmlNode(val name: String, val attrs: Map<String, String>) {
    val children = ArrayList<MutableXmlNode>()
    val text = StringBuilder()

    fun freeze(): CalDavXmlNode = CalDavXmlNode(
        name = name,
        attrs = attrs,
        children = children.map { it.freeze() },
        text = text.toString(),
    )
}

/** 解析 XML 文本；格式坏到无法恢复时返回 null（调用方按「不是合法 DAV 响应」处理）。 */
fun parseCalDavXml(input: String): CalDavXmlNode? {
    var i = 0
    val n = input.length
    val stack = ArrayList<MutableXmlNode>()
    var root: MutableXmlNode? = null

    while (i < n) {
        val lt = input.indexOf('<', i)
        if (lt < 0) {
            if (stack.isNotEmpty()) stack.last().text.append(decodeXmlEntities(input.substring(i)))
            break
        }
        if (lt > i && stack.isNotEmpty()) {
            stack.last().text.append(decodeXmlEntities(input.substring(i, lt)))
        }
        when {
            input.startsWith("<![CDATA[", lt) -> {
                val end = input.indexOf("]]>", lt + 9)
                val stop = if (end < 0) n else end
                if (stack.isNotEmpty()) stack.last().text.append(input.substring(lt + 9, stop))
                i = if (end < 0) n else end + 3
            }
            input.startsWith("<!--", lt) -> {
                val end = input.indexOf("-->", lt + 4)
                i = if (end < 0) n else end + 3
            }
            input.startsWith("<?", lt) -> {
                val end = input.indexOf("?>", lt + 2)
                i = if (end < 0) n else end + 2
            }
            input.startsWith("<!", lt) -> {
                val end = input.indexOf('>', lt + 2)
                i = if (end < 0) n else end + 1
            }
            else -> {
                val gt = findTagEnd(input, lt + 1)
                if (gt < 0) break
                val rawTag = input.substring(lt + 1, gt).trim()
                i = gt + 1
                if (rawTag.isEmpty()) continue
                if (rawTag.startsWith("/")) {
                    val closingName = localNameOf(rawTag.substring(1).trim().substringBefore(' '))
                    while (stack.isNotEmpty()) {
                        val popped = stack.removeAt(stack.size - 1)
                        if (popped.name == closingName) break
                    }
                } else {
                    val selfClosing = rawTag.endsWith("/")
                    val content = if (selfClosing) rawTag.dropLast(1).trim() else rawTag
                    val nameEnd = content.indexOfFirst { it.isWhitespace() }.let { if (it < 0) content.length else it }
                    if (nameEnd == 0) continue
                    val node = MutableXmlNode(localNameOf(content.substring(0, nameEnd)), parseAttributes(content, nameEnd))
                    if (stack.isNotEmpty()) {
                        stack.last().children.add(node)
                    } else if (root == null) {
                        root = node
                    }
                    if (!selfClosing) stack.add(node)
                }
            }
        }
    }
    return root?.freeze()
}

private fun localNameOf(raw: String): String = raw.substringAfterLast(':').lowercase()

/** 找到标签结束的 `>`，跳过引号内的内容（属性值里可能有 `>`）。 */
private fun findTagEnd(input: String, from: Int): Int {
    var quote = '\u0000'
    var i = from
    while (i < input.length) {
        val c = input[i]
        if (quote != '\u0000') {
            if (c == quote) quote = '\u0000'
        } else if (c == '"' || c == '\'') {
            quote = c
        } else if (c == '>') {
            return i
        }
        i++
    }
    return -1
}

private fun parseAttributes(content: String, start: Int): Map<String, String> {
    val result = LinkedHashMap<String, String>()
    var i = start
    val n = content.length
    while (i < n) {
        while (i < n && content[i].isWhitespace()) i++
        if (i >= n) break
        val nameStart = i
        while (i < n && content[i] != '=' && !content[i].isWhitespace()) i++
        val rawName = content.substring(nameStart, i)
        while (i < n && content[i].isWhitespace()) i++
        if (i >= n || content[i] != '=') continue
        i++
        while (i < n && content[i].isWhitespace()) i++
        if (i >= n) break
        val quote = content[i]
        val value: String
        if (quote == '"' || quote == '\'') {
            i++
            val valueStart = i
            while (i < n && content[i] != quote) i++
            value = decodeXmlEntities(content.substring(valueStart, i))
            if (i < n) i++
        } else {
            val valueStart = i
            while (i < n && !content[i].isWhitespace()) i++
            value = decodeXmlEntities(content.substring(valueStart, i))
        }
        result[rawName.substringAfterLast(':')] = value
    }
    return result
}

fun decodeXmlEntities(raw: String): String {
    if ('&' !in raw) return raw
    val out = StringBuilder(raw.length)
    var i = 0
    while (i < raw.length) {
        val c = raw[i]
        if (c != '&') {
            out.append(c)
            i++
            continue
        }
        val semi = raw.indexOf(';', i + 1)
        if (semi < 0 || semi - i > 12) {
            out.append(c)
            i++
            continue
        }
        val entity = raw.substring(i + 1, semi)
        val decoded = when {
            entity == "amp" -> "&"
            entity == "lt" -> "<"
            entity == "gt" -> ">"
            entity == "quot" -> "\""
            entity == "apos" -> "'"
            entity.startsWith("#x") || entity.startsWith("#X") ->
                entity.substring(2).toIntOrNull(16)?.let { codePointToString(it) }
            entity.startsWith("#") -> entity.substring(1).toIntOrNull()?.let { codePointToString(it) }
            else -> null
        }
        if (decoded != null) {
            out.append(decoded)
            i = semi + 1
        } else {
            out.append(c)
            i++
        }
    }
    return out.toString()
}

private fun codePointToString(code: Int): String? = when {
    code <= 0 || code > 0x10FFFF -> null
    code <= 0xFFFF -> Char(code).toString()
    else -> {
        val v = code - 0x10000
        buildString {
            append(Char(0xD800 + (v shr 10)))
            append(Char(0xDC00 + (v and 0x3FF)))
        }
    }
}
