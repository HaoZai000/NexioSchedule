package com.haooz.chedule.data.campus

import kotlin.time.Clock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 登录信息只按实际目标选取。无公共后缀数据库时，保守地将 Cookie 限制在签发主机。 */
internal data class CampusOrigin(val scheme: String, val authority: String, val path: String) {
    val key get() = "$scheme://$authority"

    companion object {
        private val pattern = Regex("""(?i)^(https?)://([^/?#@\\\s]+)(/[^?#]*)?(?:[?#].*)?$""")
        fun parse(url: String): CampusOrigin {
            val parts = pattern.matchEntire(url)?.groupValues ?: error("无效的 HTTP 地址")
            val scheme = parts[1].lowercase()
            // OkHttp 会把响应 URL 中的默认端口规范化省略；Cookie 归属需与之对齐，
            // 否则 WebVPN 网关 302 到 https://host:443/... 时查不到已存的会话 Cookie。
            val authority = parts[2].lowercase().let {
                when {
                    scheme == "https" && it.endsWith(":443") -> it.removeSuffix(":443")
                    scheme == "http" && it.endsWith(":80") -> it.removeSuffix(":80")
                    else -> it
                }
            }
            return CampusOrigin(scheme, authority, parts[3].ifEmpty { "/" })
        }
    }
}

internal data class CampusCookie(
    val origin: String, val path: String, val name: String, val value: String, val expires: Long,
)

internal class CookieJar(initial: List<CampusCookie> = emptyList(), private val scope: String? = null) {
    private val mutex = Mutex()
    private val entries = initial.toMutableList()

    suspend fun header(url: String): String = mutex.withLock {
        val origin = CampusOrigin.parse(url)
        val now = Clock.System.now().toEpochMilliseconds()
        entries.removeAll { it.expires <= now }
        entries.filter {
            it.origin == origin.key && (it.path == origin.path || origin.path.startsWith(it.path.trimEnd('/') + "/"))
        }.sortedByDescending { it.path.length }.joinToString("; ") { it.name + "=" + it.value }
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
                val attrs = parts.drop(1).associate { it.substringBefore('=').lowercase() to it.substringAfter('=', "") }
                if ("secure" in attrs && origin.scheme != "https") continue
                val domain = attrs["domain"]?.lowercase()?.trimStart('.')
                val host = origin.authority.substringBefore(':')
                if (domain != null && host != domain && !host.endsWith(".$domain")) continue
                val issuedPath = attrs["path"]?.takeIf { it.startsWith('/') }
                    ?: origin.path.substringBeforeLast('/').ifEmpty { "/" }
                // 门户导入只保留教务目录。服务端在父路径续期时应替换同名旧值。
                val path = if (scope != null && (scope == issuedPath.trimEnd('/') || scope.startsWith(issuedPath.trimEnd('/') + "/"))) {
                    scope
                } else issuedPath
                entries.removeAll { it.origin == origin.key && it.path == path && it.name == name }
                val age = attrs["max-age"]?.toLongOrNull()
                if (value.isBlank() || value == "deleted" || (age != null && age <= 0)) continue
                val expires = if (age == null) Long.MAX_VALUE
                    else Clock.System.now().toEpochMilliseconds() + age.coerceAtMost(86400) * 1000
                entries += CampusCookie(origin.key, path, name, value, expires)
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
                CampusCookie(target.key, scope, name, part.substringAfter('=').trim(), Long.MAX_VALUE)
            }
            require(cookies.isNotEmpty())
            return CookieJar(cookies, scope)
        }

        private val splitCookies = Regex(",(?=\\s*[A-Za-z0-9_\\-]+=)")
    }
}
