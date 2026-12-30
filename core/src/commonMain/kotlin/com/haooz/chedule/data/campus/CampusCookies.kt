package com.haooz.chedule.data.campus

import kotlin.time.Clock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 重定向按完整来源隔离显式请求头，Cookie 另按协议、域和路径匹配。 */
internal data class CampusOrigin(val scheme: String, val authority: String, val path: String) {
    val key get() = "$scheme://$authority"

    /** 主机名（去掉端口，保留 IPv6 方括号）。 */
    val host: String
        get() = if (authority.startsWith("[")) authority.substringBefore(']') + "]" else authority.substringBefore(':')

    /** Cookie 归属键：按 RFC 6265 / WebView 语义只区分 scheme + 主机；端口不参与 Cookie 匹配。 */
    val cookieKey get() = "$scheme://$host"

    companion object {
        private val pattern = Regex("""(?i)^(https?)://([^/?#@\\\s]+)(/[^?#]*)?(?:[?#].*)?$""")
        fun parse(url: String): CampusOrigin {
            val parts = pattern.matchEntire(url)?.groupValues ?: error("无效的 HTTP 地址")
            val scheme = parts[1].lowercase()
            val authority = parts[2].lowercase().removeDefaultPort(scheme)
            return CampusOrigin(scheme, authority, parts[3].ifEmpty { "/" })
        }

        private fun String.removeDefaultPort(scheme: String): String = when {
            scheme == "https" && endsWith(":443") -> removeSuffix(":443")
            scheme == "http" && endsWith(":80") -> removeSuffix(":80")
            else -> this
        }
    }
}

internal data class CampusCookie(
    val origin: String, val path: String, val name: String, val value: String, val expires: Long,
    val domain: String? = null,
) {
    val scheme: String
    val effectiveHost: String

    init {
        val issuer = CampusOrigin.parse(origin)
        scheme = issuer.scheme
        effectiveHost = domain ?: issuer.host
    }

    fun matches(target: CampusOrigin): Boolean {
        if (target.scheme != scheme) return false
        if (target.host != effectiveHost && (domain == null || !target.host.endsWith(".$domain"))) return false
        return target.path == path || target.path.startsWith(if (path.endsWith('/')) path else "$path/")
    }
}

private val dnsLabel = Regex("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?")

private fun CampusOrigin.acceptsCookieDomain(domain: String): Boolean {
    if (host != domain && !host.endsWith(".$domain")) return false
    if (domain.length > 253 || '.' !in domain || domain.split('.').any { !dnsLabel.matches(it) }) return false
    // IP 地址只能使用 host-only Cookie。公共后缀还包括通配符规则及其例外。
    if (domain.substringAfterLast('.').none { it in 'a'..'z' }) return false
    val rules = campusPublicSuffixes
    return domain !in rules && ("*.${domain.substringAfter('.')}" !in rules || "!$domain" in rules)
}

internal class CookieJar(initial: List<CampusCookie> = emptyList(), private val scope: String? = null) {
    private val mutex = Mutex()
    private val entries = initial.toMutableList()

    suspend fun header(url: String): String = mutex.withLock {
        val origin = CampusOrigin.parse(url)
        val now = Clock.System.now().toEpochMilliseconds()
        entries.removeAll { it.expires <= now }
        entries.filter { it.matches(origin) }.sortedByDescending { it.path.length }
            .joinToString("; ") { it.name + "=" + it.value }
    }

    suspend fun snapshot(): List<CampusCookie> = mutex.withLock { entries.toList() }
    suspend fun clear() = mutex.withLock { entries.clear() }

    suspend fun absorb(url: String, setCookies: List<String>) {
        if (setCookies.isEmpty()) return
        val origin = CampusOrigin.parse(url)
        mutex.withLock {
            for (raw in setCookies) for (part in splitCookies.split(raw)) {
                val parts = part.split(';').map { it.trim() }
                val name = parts.first().substringBefore('=', "").trim()
                val value = parts.first().substringAfter('=', "").trim()
                if (name.isEmpty() || part.any { it == '\r' || it == '\n' }) continue
                val attrs = parts.drop(1).associate {
                    it.substringBefore('=').trim().lowercase() to it.substringAfter('=', "").trim()
                }
                if ("secure" in attrs && origin.scheme != "https") continue
                val declared = attrs["domain"]?.lowercase()?.removePrefix(".")
                if (declared != null && (!origin.acceptsCookieDomain(declared) || name.startsWith("__Host-", true))) continue
                // WebView 导入的 Cookie 没有域属性，续期仍绑定到已核验的教务主机。
                val domain = declared.takeIf { scope == null }
                val issuedPath = attrs["path"]?.takeIf { it.startsWith('/') }
                    ?: origin.path.substringBeforeLast('/').ifEmpty { "/" }
                // 门户导入只保留教务目录。服务端在父路径续期时应替换同名旧值。
                val path = if (scope != null && (scope == issuedPath.trimEnd('/') || scope.startsWith(issuedPath.trimEnd('/') + "/"))) {
                    scope
                } else issuedPath
                // 同一父域的不同子域可以续期和注销同一条 Cookie。
                val effectiveHost = domain ?: origin.host
                entries.removeAll {
                    it.scheme == origin.scheme && it.effectiveHost == effectiveHost && it.path == path && it.name == name
                }
                val age = attrs["max-age"]?.toLongOrNull()
                if (value.isBlank() || value == "deleted" || (age != null && age <= 0)) continue
                val expires = if (age == null) Long.MAX_VALUE
                    else Clock.System.now().toEpochMilliseconds() + age.coerceAtMost(86400) * 1000
                entries += CampusCookie(origin.cookieKey, path, name, value, expires, domain)
                check(entries.size <= 256) { "Cookie 数量超限" }
            }
        }
    }

    companion object {
        fun forWebLogin(url: String, header: String): CookieJar {
            val target = CampusOrigin.parse(url)
            val scope = target.path.trimEnd('/').ifEmpty { "/" }
            val cookies = header.split(';').filter { it.isNotBlank() }.map { part ->
                val name = part.substringBefore('=', "").trim()
                require(name.isNotEmpty() && '\r' !in part && '\n' !in part)
                CampusCookie(target.cookieKey, scope, name, part.substringAfter('=').trim(), Long.MAX_VALUE)
            }
            require(cookies.isNotEmpty())
            return CookieJar(cookies, scope)
        }

        private val splitCookies = Regex(",(?=\\s*[A-Za-z0-9_\\-]+=)")
    }
}
