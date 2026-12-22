@file:OptIn(ExperimentalForeignApi::class)

package com.haooz.chedule.data.platform

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CFunction
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.invoke
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.toKString
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * 鸿蒙端 HTTP：走 ArkTS 的 `@ohos.net.http`（NDK sysroot 无 curl / openssl）。
 *
 * 桥两方向：发起由 C++ 交来 `HostHttpSend` 函数指针，这里调用 → ArkTS `sendHttp`；
 * 回传由 ArkTS 调 `setHttpResult` → C++ → [NexioOnHttpResult]。
 * 调 ArkTS 必须在 JS 线程（否则 `ecma_vm cannot run in multi-thread` 崩进程），故发送包在 `withContext(Dispatchers.Main)` 里。
 * `maxBytes` 只能事后截断（ArkTS 无流式接口，与 iOS 边读边计数不同），超大响应仍会先占满 ArkTS 侧内存。
 */
private data class HttpResponseMeta(
    val setCookies: List<String> = emptyList(),
    val finalUrl: String = "",
    val location: String = "",
    val headers: Map<String, String> = emptyMap(),
)

private fun parseHttpResponseMeta(json: String): HttpResponseMeta? = runCatching {
    val obj = Json.parseToJsonElement(json).jsonObject
    val headers = obj["headers"]?.jsonObject?.entries?.associate { (key, value) ->
        key.lowercase() to (value.jsonPrimitive.contentOrNull ?: "")
    }.orEmpty()
    val cookies = obj["setCookies"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
    HttpResponseMeta(
        setCookies = cookies,
        finalUrl = obj["finalUrl"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        location = obj["location"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        headers = headers,
    )
}.getOrNull()

private object HttpBridge {

    private var hostSend: ((Int, String, Double) -> Unit)? = null

    /** 请求号 → 等待者。发起与回传都在 JS 线程，不需要额外同步。 */
    private val pending = mutableMapOf<Int, CompletableDeferred<HttpResult>>()
    private val pendingMeta = mutableMapOf<Int, HttpResponseMeta>()
    private var nextId = 1

    fun onHostReady(fn: COpaquePointer?) {
        if (fn == null) return
        val cFunction: CPointer<CFunction<(Int, CPointer<ByteVar>?, Double) -> Unit>> = fn.reinterpret()
        hostSend = { id, json, maxBytes ->
            // cstr 只在 memScoped 内有效，用完即释放
            memScoped { cFunction.invoke(id, json.cstr.ptr, maxBytes) }
        }
    }

    suspend fun send(payloadJson: String, maxBytes: Long): HttpResult {
        val send = hostSend ?: throw IllegalStateException("HTTP 桥未就绪（宿主未注册 registerHttpSender）")
        return withContext(Dispatchers.Main) {
            val id = nextId++
            val deferred = CompletableDeferred<HttpResult>()
            pending[id] = deferred
            try {
                send(id, payloadJson, maxBytes.toDouble())
            } catch (t: Throwable) {
                pending.remove(id)
                throw t
            }
            // 取消时也要摘掉，别等结果回来才清
            try {
                deferred.await()
            } finally {
                pending.remove(id)
            }
        }
    }

    fun onMeta(requestId: Int, metaJson: String) {
        parseHttpResponseMeta(metaJson)?.let { pendingMeta[requestId] = it }
    }

    fun onResult(requestId: Int, code: Int, bytes: ByteArray, truncated: Boolean) {
        val meta = pendingMeta.remove(requestId)
        pending.remove(requestId)?.complete(
            HttpResult(
                code = code,
                bytes = bytes,
                truncated = truncated,
                setCookies = meta?.setCookies.orEmpty(),
                finalUrl = meta?.finalUrl.orEmpty(),
                location = meta?.location.orEmpty(),
                headers = meta?.headers.orEmpty(),
            ),
        )
    }
}

/** C++ 在模块注册时把发送入口交过来（见 `napi_init.cpp`）。 */
@CName("NexioOnHttpHostReady")
fun NexioOnHttpHostReady(fn: COpaquePointer?) {
    HttpBridge.onHostReady(fn)
}

/** ArkTS 回传响应头等元信息（JSON）；须在 [NexioOnHttpResult] 之前调用。 */
@CName("NexioOnHttpResponseMeta")
fun NexioOnHttpResponseMeta(requestId: Int, metaJson: CPointer<ByteVar>?) {
    HttpBridge.onMeta(requestId, metaJson?.toKString().orEmpty())
}

/** ArkTS 回传结果；`code <= 0` 表示失败，此时 [data] 是错误信息。 */
@CName("NexioOnHttpResult")
fun NexioOnHttpResult(
    requestId: Int,
    code: Int,
    data: CPointer<ByteVar>?,
    length: Int,
    truncated: Boolean,
) {
    val bytes = if (data == null || length <= 0) ByteArray(0) else data.readBytes(length)
    HttpBridge.onResult(requestId, code, bytes, truncated)
}

actual fun createPlatformHttpService(timeouts: HttpTimeouts): HttpService = ArkTsHttpService(timeouts)

private class ArkTsHttpService(private val timeouts: HttpTimeouts) : HttpService {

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
    ): HttpResult = execute("POST", url, body, contentType, headers, -1)

    override suspend fun request(
        method: String,
        url: String,
        body: String?,
        contentType: String?,
        headers: Map<String, String>,
    ): HttpResult = execute(method, url, body, contentType, headers, -1)

    override suspend fun requestEx(
        method: String,
        url: String,
        body: String?,
        contentType: String?,
        headers: Map<String, String>,
        followRedirects: Boolean,
        maxBytes: Long,
    ): HttpResult = execute(method, url, body, contentType, headers, maxBytes, followRedirects)

    private suspend fun execute(
        method: String,
        url: String,
        body: String?,
        contentType: String?,
        headers: Map<String, String>,
        maxBytes: Long,
        followRedirects: Boolean = true,
    ): HttpResult {
        val payload = buildJsonObject {
            put("method", method)
            put("url", url)
            if (body != null) put("body", body)
            if (contentType != null) put("contentType", contentType)
            put("connectTimeout", timeouts.connectSeconds * 1000)
            put("readTimeout", timeouts.readSeconds * 1000)
            put("followRedirects", followRedirects)
            putJsonObject("headers") {
                headers.forEach { (name, value) -> put(name, value) }
                if (contentType != null) put("Content-Type", contentType)
            }
        }.toString()
        val result = HttpBridge.send(payload, maxBytes)
        if (result.code <= 0) throw IllegalStateException("网络请求失败：${result.text}")
        return result
    }
}
