package com.haooz.chedule.data

import com.haooz.chedule.data.platform.HttpTimeouts
import com.haooz.chedule.data.platform.createHttpService
import com.haooz.chedule.data.util.ignoreFailure
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/**
 * 真实平台实现的 `maxBytes` 行为验证：起本地 socket 服务器，用 JDK 原生实现（JVM 走 `HttpURLConnection`）跑端到端。
 * 分支：声明长度已知（Content-Length）→ 预检即拒绝、不读 body；声明长度未知（chunked）→ 流式读取、超限停手；正好等于上限不算截断。
 * Android 侧需真机回归，但两端共用 [com.haooz.chedule.data.platform.readAtMost] 语义，边界结论可直接参考。
 */
class HttpServiceRealImplTest {

    /** 极简 HTTP/1.1 服务器：一个连接一次响应，写完即关。 */
    private class TinyHttpServer(
        private val status: Int,
        private val headers: Map<String, String>,
        private val body: ByteArray,
        private val chunked: Boolean,
    ) : AutoCloseable {
        private val socket = ServerSocket(0)
        val port: Int get() = socket.localPort

        @Volatile
        private var closed = false

        private val worker = Thread {
            while (!closed) {
                val conn = try {
                    socket.accept()
                } catch (e: Exception) {
                    break
                }
                try {
                    conn.use { c ->
                        // 读掉请求头（GET，无请求体）
                        val reader = c.getInputStream().bufferedReader()
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                        val out = c.getOutputStream()
                        val sb = StringBuilder("HTTP/1.1 $status X\r\n")
                        headers.forEach { (k, v) -> sb.append("$k: $v\r\n") }
                        sb.append("Connection: close\r\n\r\n")
                        out.write(sb.toString().toByteArray())
                        if (chunked) {
                            // 分块传输：不带 Content-Length，客户端只能流式读。
                            // 块长度是十六进制，写成十进制会让客户端解析出错。
                            var pos = 0
                            while (pos < body.size) {
                                val n = minOf(4096, body.size - pos)
                                out.write("${Integer.toHexString(n)}\r\n".toByteArray())
                                out.write(body, pos, n)
                                out.write("\r\n".toByteArray())
                                pos += n
                            }
                            out.write("0\r\n\r\n".toByteArray())
                        } else {
                            out.write(body)
                        }
                        out.flush()
                    }
                } catch (_: Exception) {
                    // 客户端提前断开是正常情况（超限时我们会主动停手）
                }
            }
        }.apply {
            isDaemon = true
            start()
        }

        override fun close() {
            closed = true
            ignoreFailure { socket.close() }
        }
    }

    private fun server(
        body: ByteArray,
        status: Int = 200,
        chunked: Boolean = false,
    ): TinyHttpServer = TinyHttpServer(
        status = status,
        headers = if (chunked) {
            // 显式声明 chunked，否则客户端会把分块帧当成正文。
            mapOf(
                "Content-Type" to "application/octet-stream",
                "Transfer-Encoding" to "chunked",
            )
        } else {
            mapOf(
                "Content-Type" to "application/octet-stream",
                "Content-Length" to body.size.toString(),
            )
        },
        body = body,
        chunked = chunked,
    )

    private fun service() = createHttpService(
        HttpTimeouts(connectSeconds = 5, readSeconds = 5),
    )

    private fun bodyOf(size: Int) = ByteArray(size) { (it % 251).toByte() }

    @Test
    fun noRedirectRequestStopsBeforeSecondHop() = runBlocking {
        val destination = java.util.concurrent.atomic.AtomicInteger()
        val target = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        target.createContext("/") { exchange ->
            destination.incrementAndGet()
            exchange.sendResponseHeaders(204, -1)
            exchange.close()
        }
        target.start()
        try {
            val targetUrl = "http://127.0.0.1:${target.address.port}/"
            TinyHttpServer(302, mapOf("Location" to targetUrl, "Content-Length" to "0"), byteArrayOf(), false).use { redirect ->
                val url = "http://127.0.0.1:${redirect.port}/"
                assertEquals(302, service().requestWithoutRedirects("GET", url).code)
                assertEquals(0, destination.get())
                assertEquals(204, service().request("GET", url).code)
                assertEquals(1, destination.get())
            }
        } finally {
            target.stop(0)
        }
    }

    // ─────────────── 声明长度已知 ───────────────

    @Test
    fun `声明长度超限时返回空字节并标记截断`() = runBlocking {
        server(bodyOf(100_000)).use { srv ->
            val r = service().get("http://127.0.0.1:${srv.port}/big", maxBytes = 1024)
            assertTrue(r.isSuccessful)
            assertTrue(r.truncated, "声明长度 100KB > 1KB，应标记截断")
            assertEquals(0, r.bytes.size, "已声明超限就不该去读 body（与 Android 实现一致）")
        }
    }

    @Test
    fun `声明长度正好等于上限时不算截断`() = runBlocking {
        val body = bodyOf(1024)
        server(body).use { srv ->
            val r = service().get("http://127.0.0.1:${srv.port}/exact", maxBytes = 1024)
            assertFalse(r.truncated, "正好等于上限不是截断（off-by-one）")
            assertTrue(r.bytes.contentEquals(body))
        }
    }

    @Test
    fun `声明长度小于上限时原样返回`() = runBlocking {
        val body = bodyOf(500)
        server(body).use { srv ->
            val r = service().get("http://127.0.0.1:${srv.port}/small", maxBytes = 1024)
            assertFalse(r.truncated)
            assertTrue(r.bytes.contentEquals(body))
        }
    }

    // ─────────────── 声明长度未知（chunked）───────────────

    @Test
    fun `chunked 超限时流式停手并只保留到上限`() = runBlocking {
        server(bodyOf(100_000), chunked = true).use { srv ->
            val r = service().get("http://127.0.0.1:${srv.port}/chunked", maxBytes = 1024)
            assertTrue(r.isSuccessful)
            assertTrue(r.truncated, "长度未知且实际 100KB > 1KB，应标记截断")
            assertEquals(1024, r.bytes.size, "应只保留到上限为止")
        }
    }

    @Test
    fun `chunked 未超限时完整返回`() = runBlocking {
        val body = bodyOf(3000)
        server(body, chunked = true).use { srv ->
            val r = service().get("http://127.0.0.1:${srv.port}/chunked-ok", maxBytes = 8192)
            assertFalse(r.truncated)
            assertEquals(body.size, r.bytes.size, "chunked 未超限时长度应完整")
            assertTrue(r.bytes.contentEquals(body), "chunked 内容应逐字节一致")
        }
    }

    // ─────────────── 不设上限 ───────────────

    @Test
    fun `不设上限时完整返回且不标记截断`() = runBlocking {
        val body = bodyOf(50_000)
        server(body).use { srv ->
            val r = service().get("http://127.0.0.1:${srv.port}/all")
            assertFalse(r.truncated)
            assertEquals(50_000, r.bytes.size)
        }
    }

    // ─────────────── 错误响应 ───────────────

    @Test
    fun `错误响应也能拿到状态码`() = runBlocking {
        server(status = 500, body = "boom".encodeToByteArray()).use { srv ->
            val r = service().get("http://127.0.0.1:${srv.port}/err", maxBytes = 1024)
            assertEquals(500, r.code)
            assertFalse(r.isSuccessful)
        }
    }

    @Test
    fun `错误响应体超限时同样标记截断`() = runBlocking {
        server(status = 500, body = bodyOf(10_000)).use { srv ->
            val r = service().get("http://127.0.0.1:${srv.port}/err-big", maxBytes = 512)
            assertEquals(500, r.code)
            assertTrue(r.truncated)
        }
    }

    // ─────────────── POST / 任意方法 ───────────────

    @Test
    fun `POST 能正常收发`() = runBlocking {
        server(bodyOf(16)).use { srv ->
            val r = service().post("http://127.0.0.1:${srv.port}/p", body = "{\"a\":1}")
            assertTrue(r.isSuccessful)
            assertEquals(16, r.bytes.size)
        }
    }
}
