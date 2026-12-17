package com.haooz.chedule.data.platform

import java.io.EOFException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

/**
 * JVM / 桌面实现：`HttpURLConnection`（纯 JDK）。仅用于验证 commonMain 可编译。
 * 与 Android 的差异：`PROPFIND`/`MKCOL` 等方法可能抛 `ProtocolException`，4xx/5xx 走 `errorStream`。
 */
actual fun createPlatformHttpService(timeouts: HttpTimeouts): HttpService = UrlConnectionHttpService(timeouts)

/** WebVPN 等网关会返回缺少 gzip 尾部的截断 gzip 流，数据完整时宽容 EOF（与 Android 实现对齐）。 */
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

private class UrlConnectionHttpService(private val timeouts: HttpTimeouts) : HttpService {

    override suspend fun get(
        url: String,
        headers: Map<String, String>,
        maxBytes: Long,
    ): HttpResult = execute("GET", url, null, null, headers, maxBytes)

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
    ): HttpResult = execute(method, url, body, contentType, headers, followRedirects = followRedirects)

    /** 真流式（桌面调试用）：`HttpURLConnection` 直接给 InputStream，逐行读即可。 */
    override suspend fun streamPost(
        url: String,
        body: String,
        contentType: String,
        headers: Map<String, String>,
        onLine: suspend (String) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val conn = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = (timeouts.connectSeconds * 1000).toInt()
            readTimeout = (timeouts.readSeconds * 1000).toInt()
            doOutput = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            setRequestProperty("Content-Type", contentType)
            setRequestProperty("Accept", "text/event-stream")
        }
        // 协程取消要能断开连接，否则阻塞读会一直读到流结束（同 Android 实现）
        val cancelHook = coroutineContext[Job]?.invokeOnCompletion { conn.disconnect() }
        try {
            conn.outputStream.use { it.write(body.toByteArray()) }
            conn.inputStream.bufferedReader().use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isNotBlank()) onLine(line)
                }
            }
        } finally {
            cancelHook?.dispose()
            conn.disconnect()
        }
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
        val conn = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = (timeouts.connectSeconds * 1000).toInt()
            readTimeout = (timeouts.readSeconds * 1000).toInt()
            // [HttpTimeouts.callSeconds] 在 HttpURLConnection 上无法表达，此处忽略；不能拿它覆盖 readSeconds。
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (contentType != null) setRequestProperty("Content-Type", contentType)
            // 与 OkHttp 默认一致；关闭时 3xx 原样返回，由调用方逐跳处理
            instanceFollowRedirects = followRedirects
        }

        try {
            if (body != null) {
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = conn.responseCode
            var truncated = false
            val bytes: ByteArray
            // 与 Android 对齐：长度超限即返回空字节并标记 truncated，避免两平台在 truncated 分支结果不一致。
            if (maxBytes > 0 && conn.contentLengthLong > maxBytes) {
                truncated = true
                bytes = ByteArray(0)
            } else {
                // 4xx/5xx 走 errorStream，否则 HttpURLConnection 会抛 IOException
                val rawStream = if (code in 200..299) conn.inputStream else conn.errorStream
                // 部分网关（如 WebVPN）不协商也会回 gzip；OkHttp / NSURLSession 会自动解压，这里对齐
                val stream = if (rawStream != null && conn.contentEncoding.orEmpty().contains("gzip", ignoreCase = true)) {
                    LenientGzipInputStream(rawStream)
                } else {
                    rawStream
                }
                bytes = if (stream == null) {
                    ByteArray(0)
                } else {
                    stream.use { input ->
                        if (maxBytes > 0) {
                            val (b, t) = readAtMost(maxBytes) { buf -> input.read(buf) }
                            truncated = t
                            b
                        } else {
                            input.readBytes()
                        }
                    }
                }
            }
            val cookies = conn.headerFields.entries
                .filter { it.key?.equals("Set-Cookie", ignoreCase = true) == true }
                .flatMap { it.value ?: emptyList() }
            val location = if (followRedirects) "" else (conn.getHeaderField("Location") ?: "")
            HttpResult(code, bytes, truncated, cookies, finalUrl = conn.url.toString(), location = location)
        } finally {
            conn.disconnect()
        }
    }
}
