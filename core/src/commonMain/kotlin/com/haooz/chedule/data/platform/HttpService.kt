package com.haooz.chedule.data.platform

/**
 * 跨平台 HTTP 门面：各平台给实现（OkHttp / HttpURLConnection / NSURLSession）。
 * 勿换 Ktor（会升级 coroutines）；网络异常照常抛出，响应体一次性读入内存。
 */
interface HttpService {
    /** True only on transports that enforce requestEx(followRedirects = false). */
    val supportsStrictNoRedirect: Boolean get() = false

    /**
     * GET，返回状态码与响应体。
     * @param maxBytes 响应体上限（<=0 不限制）；超出返回 [HttpResult.truncated]=true，实现须边读边计数、超限即中止。
     */
    suspend fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        maxBytes: Long = -1,
    ): HttpResult

    /** POST，body 为 UTF-8 文本。 */
    suspend fun post(
        url: String,
        body: String,
        contentType: String = "application/json",
        headers: Map<String, String> = emptyMap(),
    ): HttpResult

    /**
     * 任意方法。WebDAV 备份用到 `PROPFIND` / `MKCOL`。
     * @param body 为 null 表示无请求体
     */
    suspend fun request(
        method: String,
        url: String,
        body: String? = null,
        contentType: String? = null,
        headers: Map<String, String> = emptyMap(),
    ): HttpResult

    /**
     * 同 [request]，但可指定是否自动跟随 3xx 重定向。
     * [followRedirects] 为 false 时原样返回 3xx 响应（[HttpResult.location] 为 Location 头），
     * 供调用方逐跳吸收每一跳的 Set-Cookie 再继续请求（如 WebVPN 登录链）。
     * 默认实现忽略该参数、退化为 [request]，未覆盖的平台仍保持自动跟随。
     * @param maxBytes 响应体上限（<=0 不限制）；供 CalDAV 这类可能返回超大 XML 的请求自我保护。
     */
    suspend fun requestEx(
        method: String,
        url: String,
        body: String? = null,
        contentType: String? = null,
        headers: Map<String, String> = emptyMap(),
        followRedirects: Boolean = true,
        maxBytes: Long = -1,
    ): HttpResult = request(method, url, body, contentType, headers)

    /**
     * 流式 POST：每收到完整一行回调 [onLine]，供 AI SSE 显示思考中间态。
     * @param onLine 在 IO 线程调用，勿做耗时操作以免拖住读取；默认实现退化为一次性读完再切行（iOS）。
     */
    suspend fun streamPost(
        url: String,
        body: String,
        contentType: String = "application/json",
        headers: Map<String, String> = emptyMap(),
        onLine: suspend (String) -> Unit,
    ) {
        val result = post(url, body, contentType, headers)
        result.text.lineSequence().forEach { line ->
            if (line.isNotBlank()) onLine(line)
        }
    }
}

/**
 * 一次性读空的响应。
 *
 * @param truncated 是否因超出 `maxBytes` 而被截断。为 true 时 [bytes] 是不完整内容，
 *   调用方应视为失败，不要拿去解析。
 */
class HttpResult(
    val code: Int,
    val bytes: ByteArray,
    val truncated: Boolean = false,
    /** 响应头 `Set-Cookie` 原始值（按出现顺序），供功能包会话（Cookie）自动维护。 */
    val setCookies: List<String> = emptyList(),
    /** 跟随重定向后的最终请求地址；教务系统常用路径令牌（如 `/(token)/`）承载会话，需要从这里取。 */
    val finalUrl: String = "",
    /** 未跟随重定向时响应的 `Location` 头（关闭自动跟随才有值），其余情况为空串。 */
    val location: String = "",
    /** 全部响应头（键一律小写，同名头用 `, ` 连接），供需要读 `WWW-Authenticate` / `Retry-After` 的协议层使用。 */
    val headers: Map<String, String> = emptyMap(),
) {
    val isSuccessful: Boolean get() = code in 200..299

    /** 响应体按 UTF-8 解码。 */
    val text: String get() = bytes.decodeToString()

    override fun toString(): String =
        "HttpResult(code=$code, bytes=${bytes.size}${if (truncated) ", truncated" else ""}, cookies=${setCookies.size}, finalUrl=$finalUrl)"
}

/**
 * 在读取过程中最多读 [maxBytes]：超限立即停手，返回（已读字节, 是否被截断）。
 *
 * 抽到 commonMain 是因为各平台实现需要同一套语义。用「按块收集再拼接」而不是
 * `ByteArrayOutputStream`（JVM 专有）。超限时保留到上限为止的字节并标记截断。
 *
 * @param read 每次调用读一段到给定缓冲区，返回读到的字节数，-1 表示流结束。
 */
internal fun readAtMost(maxBytes: Long, read: (ByteArray) -> Int): Pair<ByteArray, Boolean> {
    if (maxBytes <= 0) return ByteArray(0) to false
    val buffer = ByteArray(8192)
    val chunks = ArrayList<ByteArray>()
    var total = 0L
    var truncated = false
    while (true) {
        val n = read(buffer)
        if (n == -1) break
        total += n
        if (total > maxBytes) {
            // 只保留到上限为止，多出的部分丢弃
            val keep = (n - (total - maxBytes)).toInt()
            if (keep > 0) chunks.add(buffer.copyOf(keep))
            truncated = true
            break
        }
        chunks.add(buffer.copyOf(n))
    }
    val size = chunks.sumOf { it.size }
    val out = ByteArray(size)
    var pos = 0
    for (chunk in chunks) {
        chunk.copyInto(out, pos)
        pos += chunk.size
    }
    return out to truncated
}

/**
 * 超时配置（秒）。
 *
 * 迁移前每个调用点各自配超时，实测有 4 种组合：5/5、10/30、10/10+15、12/20+30。
 * 这里保留同样的粒度，不擅自统一。
 */
data class HttpTimeouts(
    val connectSeconds: Long = 10,
    val readSeconds: Long = 10,
    /** <=0 表示不设置（对应 OkHttp 不调 callTimeout）。 */
    val callSeconds: Long = 0,
)

/** 平台实现（Android→OkHttp / JVM→UrlConnection / iOS→NSURLSession）。外部请用 [createHttpService]。 */
expect fun createPlatformHttpService(timeouts: HttpTimeouts): HttpService

/** 访问密钥请求头；App 开源，密钥可被逆向，只挡随手写脚本的，兜底靠服务端额度与预算。 */
private const val ACCESS_KEY_HEADER = "X-Nexio-Key"

/** 只看前缀会把 `nexioschedule.icu.evil.com` 也认成自家域名，必须要求主机后紧跟 `/`。 */
private fun isOwnServer(url: String): Boolean {
    if (!url.startsWith(ApiEndpoints.BASE)) return false
    val rest = url.substring(ApiEndpoints.BASE.length)
    return rest.isEmpty() || rest.startsWith("/") || rest.startsWith("?") || rest.startsWith("#")
}

/** 只给自家服务端加密钥头：BYOK / WebDAV 等第三方地址共用这个 HttpService，不能漏出去。 */
internal fun withAccessKey(url: String, headers: Map<String, String>): Map<String, String> {
    if (!isOwnServer(url)) return headers
    val key = NexioAccessKey.VALUE
    if (key.isEmpty() || headers.containsKey(ACCESS_KEY_HEADER)) return headers
    return headers + (ACCESS_KEY_HEADER to key)
}

/** 透明代理：四个方法都只做「补请求头」，其余原样转发。 */
private class AccessKeyHttpService(private val delegate: HttpService) : HttpService {
    override val supportsStrictNoRedirect get() = delegate.supportsStrictNoRedirect

    override suspend fun get(
        url: String,
        headers: Map<String, String>,
        maxBytes: Long,
    ): HttpResult = delegate.get(url, withAccessKey(url, headers), maxBytes)

    override suspend fun post(
        url: String,
        body: String,
        contentType: String,
        headers: Map<String, String>,
    ): HttpResult = delegate.post(url, body, contentType, withAccessKey(url, headers))

    override suspend fun request(
        method: String,
        url: String,
        body: String?,
        contentType: String?,
        headers: Map<String, String>,
    ): HttpResult = delegate.request(method, url, body, contentType, withAccessKey(url, headers))

    override suspend fun requestEx(
        method: String,
        url: String,
        body: String?,
        contentType: String?,
        headers: Map<String, String>,
        followRedirects: Boolean,
        maxBytes: Long,
    ): HttpResult = delegate.requestEx(method, url, body, contentType, withAccessKey(url, headers), followRedirects, maxBytes)

    /** 显式转发：用默认实现会把 SSE 变成「读完再切行」。 */
    override suspend fun streamPost(
        url: String,
        body: String,
        contentType: String,
        headers: Map<String, String>,
        onLine: suspend (String) -> Unit,
    ) = delegate.streamPost(url, body, contentType, withAccessKey(url, headers), onLine)
}

/** 全 App 统一的 HTTP 入口：平台实现外包一层访问密钥，调用方无需关心。 */
fun createHttpService(timeouts: HttpTimeouts): HttpService =
    AccessKeyHttpService(createPlatformHttpService(timeouts))
