package com.haooz.chedule.data.platform

import java.io.EOFException
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Android 实现：OkHttp。
 *
 * 重试保持默认 true；只有显式传 [HttpTimeouts.callSeconds] 时才设 callTimeout，
 * 避免给原本无总时长的请求加上超时。OkHttpClient 按超时配置缓存复用。
 */
private val clientCache = HashMap<Pair<HttpTimeouts, Boolean>, OkHttpClient>()

private fun clientFor(timeouts: HttpTimeouts, followRedirects: Boolean = true): OkHttpClient =
    synchronized(clientCache) {
        clientCache.getOrPut(timeouts to followRedirects) {
            OkHttpClient.Builder()
                .connectTimeout(timeouts.connectSeconds, TimeUnit.SECONDS)
                .readTimeout(timeouts.readSeconds, TimeUnit.SECONDS)
                .followRedirects(followRedirects)
                .followSslRedirects(followRedirects)
                .also { builder ->
                    if (timeouts.callSeconds > 0) {
                        builder.callTimeout(timeouts.callSeconds, TimeUnit.SECONDS)
                    }
                }
                .build()
        }
    }

actual fun createPlatformHttpService(timeouts: HttpTimeouts): HttpService = OkHttpHttpService(timeouts)

/**
 * WebVPN 网关会返回缺少 gzip 尾部的截断 gzip 流（数据完整但无 CRC/ISIZE 尾），
 * 浏览器与 zlib 容错可读，而 OkHttp/Okio 的 GzipSource 会抛 "source exhausted prematurely"。
 * 这里自行读取原始字节并宽容 EOF；只有真正连响应头都不完整时才会抛异常。
 */
private class LenientGzipInputStream(raw: InputStream) : InputStream() {
    private val delegate = GZIPInputStream(raw)
    private var done = false

    override fun read(): Int {
        if (done) return -1
        return try {
            delegate.read()
        } catch (_: EOFException) {
            done = true
            -1
        }
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (done) return -1
        return try {
            delegate.read(b, off, len)
        } catch (_: EOFException) {
            done = true
            -1
        }
    }

    override fun close() {
        try {
            delegate.close()
        } catch (_: Exception) {
        }
    }
}

private class OkHttpHttpService(private val timeouts: HttpTimeouts) : HttpService {
    override val supportsStrictNoRedirect get() = true

    override suspend fun get(
        url: String,
        headers: Map<String, String>,
        maxBytes: Long,
    ): HttpResult = execute(
        method = "GET", url = url, body = null, contentType = null, headers = headers, maxBytes = maxBytes,
    )

    override suspend fun post(
        url: String,
        body: String,
        contentType: String,
        headers: Map<String, String>,
    ): HttpResult = execute("POST", url, body, contentType, headers)

    override suspend fun request(
        method: String,
        url: String,
        body: String?,
        contentType: String?,
        headers: Map<String, String>,
    ): HttpResult = execute(method, url, body, contentType, headers)

    override suspend fun requestEx(
        method: String,
        url: String,
        body: String?,
        contentType: String?,
        headers: Map<String, String>,
        followRedirects: Boolean,
        maxBytes: Long,
    ): HttpResult = execute(method, url, body, contentType, headers, maxBytes, followRedirects = followRedirects)

    /**
     * 真流式：逐行把 SSE 交出去。
     *
     * 在 IO 线程上跑，不能用 `response.body.string()` —— 那会等连接关闭，
     * 回到「想完才显示」。这里用 `source.readUtf8Line()` 阻塞读，一行到一行回调。
     */
    override suspend fun streamPost(
        url: String,
        body: String,
        contentType: String,
        headers: Map<String, String>,
        onLine: suspend (String) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url)
            .post(body.toRequestBody(contentType.toMediaType()))
            .header("Accept", "text/event-stream")
        headers.forEach { (k, v) -> builder.header(k, v) }

        val call = clientFor(timeouts).newCall(builder.build())
        // 协程取消必须能断开连接：这是阻塞读，不挂这个钩子的话「停止」之后
        // 这一轮 SSE 还会一直读到模型自己想完，delta 继续回灌给上层。
        val cancelHook = coroutineContext[Job]?.invokeOnCompletion { call.cancel() }
        val response = try {
            call.execute()
        } catch (e: Throwable) {
            cancelHook?.dispose()
            throw e
        }
        try {
            val source = response.body.source()
            while (true) {
                val line = source.readUtf8Line() ?: break
                if (line.isNotBlank()) onLine(line)
            }
        } finally {
            cancelHook?.dispose()
            response.close()
        }
    }

    private fun responseStream(response: okhttp3.Response, raw: InputStream): InputStream =
        if (response.header("Content-Encoding").orEmpty().contains("gzip", ignoreCase = true)) {
            LenientGzipInputStream(raw)
        } else {
            raw
        }

    private suspend fun execute(
        method: String,
        url: String,
        body: String?,
        contentType: String?,
        headers: Map<String, String>,
        maxBytes: Long = -1,
        followRedirects: Boolean = true,
    ): HttpResult = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url)
        headers.forEach { (k, v) -> builder.header(k, v) }
        // 显式设置 Accept-Encoding，禁用 OkHttp 的透明 gzip 解压，改由下方宽容解压处理 WebVPN 截断流
        if (headers.keys.none { it.equals("Accept-Encoding", ignoreCase = true) }) {
            builder.header("Accept-Encoding", "gzip")
        }

        // OkHttp 要求 GET/HEAD 不能带 body；其余方法按需构造。
        val requestBody = when {
            body == null -> null
            else -> body.toRequestBody(contentType?.toMediaType())
        }
        builder.method(method, requestBody)

        val response = clientFor(timeouts, followRedirects).newCall(builder.build()).execute()
        try {
            val responseBody = response.body
            val bytes: ByteArray
            var truncated = false
            if (maxBytes > 0) {
                // 先看声明的长度：明知超限就不必去分配了
                val declared = responseBody.contentLength()
                if (declared > maxBytes) {
                    bytes = ByteArray(0)
                    truncated = true
                } else {
                    // 流只能取一次，必须在 readAtMost 外面拿好
                    val stream = responseStream(response, responseBody.byteStream())
                    try {
                        val (b, t) = readAtMost(maxBytes) { buf -> stream.read(buf) }
                        bytes = b
                        truncated = t
                    } finally {
                        stream.close()
                    }
                }
            } else {
                val stream = responseStream(response, responseBody.byteStream())
                bytes = try {
                    stream.readBytes()
                } finally {
                    stream.close()
                }
            }
            HttpResult(
                code = response.code,
                bytes = bytes,
                truncated = truncated,
                setCookies = response.headers.values("Set-Cookie"),
                finalUrl = response.request.url.toString(),
                location = if (followRedirects) "" else (response.header("Location") ?: ""),
                headers = buildMap {
                    response.headers.names().forEach { name ->
                        put(name.lowercase(), response.headers.values(name).joinToString(", "))
                    }
                },
            )
        } finally {
            response.close()
        }
    }
}
