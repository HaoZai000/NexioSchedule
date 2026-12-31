package com.haooz.chedule.data.campus

import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.platform.decodeBytesWithCharset
import com.haooz.chedule.data.platform.encodeStringWithCharset
import com.haooz.chedule.data.platform.displayText
import com.haooz.chedule.data.util.parseJsonElement
import com.haooz.chedule.data.util.jsonToPlainValue
import com.haooz.chedule.data.util.toJsonElement
import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import com.haooz.chedule.data.platform.HttpTimeouts
import com.haooz.chedule.data.platform.createHttpService
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.coroutines.cancellation.CancellationException

/** 通用「行记录」结果（成绩、考试、等级考试等）；每行是标题 + 若干「列名 值」。 */
data class CampusRecord(
    val title: String,
    val details: List<String>,
    /** 带语义 key 的列值（key 来自功能包 columns[].key），用于日程映射、学分汇总等。 */
    val fields: Map<String, String> = emptyMap(),
) {

    /**
     * 取语义键对应的值：优先 columns[].key 写入的 [fields]，
     * 未标 key 时回退到详情行里以常见中英文列名开头的「列名 值」。
     */
    fun value(key: String, fallbackLabels: List<String> = emptyList()): String {
        fields[key]?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        for (label in fallbackLabels) {
            val detail = details.firstOrNull { it.startsWith("$label ") } ?: continue
            val text = detail.removePrefix("$label ").trim()
            if (text.isNotEmpty()) return text
        }
        return ""
    }
}

data class CampusTimeSlot(
    val number: Int,
    val start: String,
    val end: String,
) {
    val range: String get() = "$start-$end"
}

data class CampusTimetableSyncResult(
    val courseCount: Int,
    val totalWeeks: Int,
    val term: String,
    val startDate: String? = null,
    val timeSlots: List<CampusTimeSlot> = emptyList(),
    /** 因节次为空/非法或超出 maxSections 被跳过的原始行数（周次展开前），便于排查静默丢课。 */
    val skippedRows: Int = 0,
    /** 自动更新跨学期时已切换到的新课表。 */
    val newScheduleId: String? = null,
)

/** 仅本地预览版注入的假 HTTP 服务；正式包不设置，运行时走平台真实网络。 */
object CampusPreviewHooks {
    var http: HttpService? = null
}

/**
 * 通用功能包运行时：只认协议（请求规格、表达式、能力类型），不认具体教务系统。
 * 请求怎么发、字段怎么取、课表怎么聚合，全部由云端包清单里的声明式表达式决定。
 */
class CampusPackRuntime(
    private val http: com.haooz.chedule.data.platform.HttpService = CampusPreviewHooks.http ?: createHttpService(
        HttpTimeouts(connectSeconds = TIMEOUT_SECONDS, readSeconds = TIMEOUT_SECONDS)
    ),
    /** 内存会话缓存：默认全进程共享，同一账号的课表/成绩/考试可复用登录；测试可注入独立实例隔离。 */
    private val sessionCache: CampusSessionCache = CampusSessionCache.shared,
    /** 当前时间戳（毫秒），可注入用于测试会话过期。 */
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    companion object {
        private const val TIMEOUT_SECONDS = 20L
        private const val MAX_RESPONSE_BYTES = 4L * 1024 * 1024
        private const val WEEK_CONCURRENCY = 4
        private const val MAX_REDIRECT_HOPS = 12
    }

    private fun envFor(credentials: Map<String, String>): MutableMap<String, Any?> = HashMap(credentials)

    private data class Executed(val body: Any?, val finalUrl: String, val code: Int)

    private fun Map<String, Any?>.withResponse(executed: Executed): MutableMap<String, Any?> =
        HashMap(this).apply {
            put("body", executed.body)
            put("finalUrl", executed.finalUrl)
            put("httpStatus", executed.code.toLong())
        }

    /** 会话失效（401 / 被重定向回登录页 / 包内 sessionExpired 表达式命中），由外层清缓存并重登一次重试。 */
    private class SessionExpiredException(message: String) : Exception(message)

    private data class SessionHandle(
        val key: String?,
        val session: CachedSession?,
        val jar: CookieJar,
    )

    private fun sessionExpiredMessage(): String = displayText(
        "登录会话已失效，请重新登录", "Session expired, sign in again",
        "登入工作階段已失效，請重新登入", "登入工作階段已失效，請重新登入",
        "セッションの有効期限が切れました。再度ログインしてください",
    )

    private fun CampusPack.loginValues(credentials: Map<String, String>) =
        sharedLoginKeys?.let { keys -> credentials.filterKeys { it in keys } } ?: credentials

    /** 按 功能包 id + 凭据指纹（哈希，不保存明文密码）生成会话缓存键。 */
    private fun sessionKey(pack: CampusPack, credentials: Map<String, String>): String {
        val canonical = credentials.entries.sortedBy { it.key }.joinToString("\n") { "${it.key}=${it.value}" }
        return pack.id + ":" + md5Hex(pack.version + "\n" + canonical)
    }

    /**
     * 取一个可用会话：命中内存缓存直接复用；否则按 key 单飞互斥登录一次并写入缓存。
     * 并发的同一账号调用只有第一个真正走登录链，其余等待后复用其结果。
     */
    private suspend fun acquireSession(pack: CampusPack, credentials: Map<String, String>): SessionHandle {
        pack.webLogin?.let { portal ->
            require(credentials["baseUrl"] == portal.target)
            return SessionHandle(null, null, CookieJar.forWebLogin(portal.target, credentials.getValue("cookie")))
        }
        val login = pack.login ?: return SessionHandle(null, null, CookieJar())
        val loginValues = pack.loginValues(credentials)
        val key = sessionKey(pack, loginValues)
        val ttlMillis = login.sessionTtlMinutes * 60_000L
        sessionCache.getValid(key, nowMillis())?.let { cached ->
            return SessionHandle(key, cached, CookieJar(cached.cookies))
        }
        val lock = sessionCache.keyLock(key)
        return lock.withLock {
            sessionCache.getValid(key, nowMillis())?.let { cached ->
                return@withLock SessionHandle(key, cached, CookieJar(cached.cookies))
            }
            val env = envFor(loginValues)
            val jar = CookieJar()
            val outputs = HashMap<String, Any?>()
            runLogin(pack, env, jar, outputs)
            val stored = sessionCache.put(key, jar.snapshot(), outputs, ttlMillis, nowMillis(), lock)
            SessionHandle(key, stored, CookieJar(stored.cookies))
        }
    }

    /**
     * 带会话缓存的通用执行壳：登录一次 → 预请求 → 业务请求；
     * 业务/预请求遇到会话失效（401、被重定向到登录页或包内 sessionExpired 命中）时
     * 清掉失效缓存、重新登录一次并重试一次。
     */
    private suspend fun <T> withSession(
        pack: CampusPack,
        credentials: Map<String, String>,
        validating: Boolean = false,
        block: suspend (MutableMap<String, Any?>, CookieJar, Map<String, Any?>) -> T,
    ): T {
        var retried = false
        while (true) {
            val portal = pack.webLogin
            val env = envFor(credentials)
            if (portal != null) env.remove("cookie")
            val handle = acquireSession(pack, credentials)
            handle.session?.let { env.putAll(it.outputs) }
            try {
                val beforePrepare = env.toMap()
                if (portal != null && validating) {
                    runPrepareSteps(pack.prepare.take(1), pack, env, handle.jar)
                } else {
                    runPrepare(pack, env, handle.jar)
                }
                val result = block(env, handle.jar, beforePrepare)
                if (portal != null && !validating && sessionCache === CampusSessionCache.shared) {
                    val next = handle.jar.header(portal.target)
                    if (next.isNotBlank() && next != credentials["cookie"]) {
                        CampusPackStore.renew(pack.id, pack.loginValues(credentials), next)
                    }
                }
                return result
            } catch (e: SessionExpiredException) {
                if (!retried && handle.key != null) {
                    retried = true
                    sessionCache.invalidate(handle.key, handle.session?.id)
                    continue
                }
                throw IllegalStateException(e.message?.takeIf { it.isNotBlank() } ?: sessionExpiredMessage())
            }
        }
    }

    /**
     * 执行自动登录块：每次尝试从干净会话开始，按步骤取登录页、识别验证码并提交；
     * 最后用 `login.success` 判断是否成功，失败则重试，输出在成功后合并进环境供后续请求使用。
     */
    private suspend fun runLogin(
        pack: CampusPack,
        env: MutableMap<String, Any?>,
        jar: CookieJar,
        outputsOut: MutableMap<String, Any?>? = null,
    ) {
        val login = pack.login ?: return
        var lastError: String? = null
        for (attempt in 0 until login.attempts) {
            jar.clear()
            // 每次尝试都从原始凭证环境开始，失败重试不保留上一次的验证码/会话输出
            val attemptEnv = HashMap(env)
            var lastBody: Any? = null
            var lastUrl = ""
            var lastStatus = 0
            var failed = false
            var attemptError: String? = null
            var fatal = false
            for ((request, outputs, check, message, errorText) in login.steps) {
                val executed = try {
                    execute(request, pack, attemptEnv, jar, detectSession = false)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // 单次尝试内的网络抖动/WAF 拦截也按失败处理，换新会话重试
                    attemptError = e.message
                    failed = true
                    break
                }
                lastBody = executed.body
                lastUrl = executed.finalUrl
                lastStatus = executed.code
                val stepEnv = HashMap(attemptEnv).apply {
                    put("body", executed.body)
                    put("finalUrl", executed.finalUrl)
                    put("httpStatus", executed.code.toLong())
                }
                check?.let { check ->
                    if (!truthy(check.evalIn(pack, stepEnv))) {
                        val serverMessage = message?.let {
                            runCatching { toText(it.evalIn(pack, stepEnv)).trim() }.getOrNull()
                        }.orEmpty()
                        attemptError = serverMessage.ifEmpty {
                            errorText?.resolve()?.takeIf { it.isNotBlank() }
                        }
                        failed = true
                    }
                }
                if (failed) break
                for ((name, expr) in outputs) {
                    val value = expr.evalIn(pack, stepEnv)
                    stepEnv[name] = value
                    attemptEnv[name] = value
                }
            }
            if (!failed) {
                val successEnv = HashMap(attemptEnv).apply {
                    put("body", lastBody)
                    put("finalUrl", lastUrl)
                    put("httpStatus", lastStatus)
                }
                if (truthy(login.success.evalIn(pack, successEnv))) {
                    val outputNames = login.steps.flatMap { step -> step.outputs.map { it.first } }.toSet()
                    outputsOut?.let { out ->
                        for (name in outputNames) {
                            if (attemptEnv.containsKey(name)) out[name] = attemptEnv[name]
                        }
                    }
                    env.putAll(attemptEnv)
                    env.remove("body")
                    env.remove("finalUrl")
                    env.remove("httpStatus")
                    return
                }
                val serverMessage = login.message?.let {
                    runCatching { toText(it.evalIn(pack, successEnv)).trim() }.getOrNull()
                }.orEmpty()
                if (serverMessage.isNotEmpty()) attemptError = serverMessage
                fatal = login.stop?.let {
                    runCatching { truthy(it.evalIn(pack, successEnv)) }.getOrDefault(false)
                } ?: false
            } else if (lastBody != null) {
                val failEnv = HashMap(attemptEnv).apply {
                    put("body", lastBody)
                    put("finalUrl", lastUrl)
                    put("httpStatus", lastStatus.toLong())
                }
                if (login.message != null) {
                    val serverMessage = runCatching { toText(login.message.evalIn(pack, failEnv)).trim() }.getOrNull().orEmpty()
                    if (serverMessage.isNotEmpty()) attemptError = serverMessage
                }
                // step check 失败也按失败响应评估 stop（密码错误/账号锁定不再重试）
                fatal = login.stop?.let {
                    runCatching { truthy(it.evalIn(pack, failEnv)) }.getOrDefault(false)
                } ?: false
            }
            if (!attemptError.isNullOrBlank()) lastError = attemptError
            if (fatal) break
        }
        throw IllegalStateException(
            lastError?.takeIf { it.isNotBlank() } ?: login.errorText?.resolve()?.takeIf { it.isNotBlank() } ?: displayText(
                "登录失败，请检查学号密码", "Sign-in failed, check your ID and password",
                "登入失敗，請檢查學號密碼", "登入失敗，請檢查學號密碼", "ログインに失敗しました。学籍番号とパスワードを確認してください",
            )
        )
    }

    /** 按顺序执行包内预请求（如登录取 token、取当前学期），输出写入环境供后续请求引用。 */
    private suspend fun runPrepare(pack: CampusPack, env: MutableMap<String, Any?>, jar: CookieJar) {
        runPrepareSteps(pack.prepare, pack, env, jar)
    }

    private suspend fun runPrepareSteps(
        steps: List<CampusPrepareStep>,
        pack: CampusPack,
        env: MutableMap<String, Any?>,
        jar: CookieJar,
    ) {
        for ((request, outputs, check, message1, errorText) in steps) {
            val executed = execute(request, pack, env, jar)
            val stepEnv = env.withResponse(executed)
            check?.let { check ->
                if (!truthy(check.evalIn(pack, stepEnv))) {
                    val serverMessage = message1?.let {
                        runCatching { toText(it.evalIn(pack, stepEnv)).trim() }.getOrNull()
                    }.orEmpty()
                    val message = serverMessage.ifEmpty {
                        errorText?.resolve()?.takeIf { it.isNotBlank() } ?: displayText(
                            "账号校验失败，请检查账号配置", "Account check failed", "帳號驗證失敗，請檢查帳號設定",
                            "帳號驗證失敗，請檢查帳號設定", "アカウント認証に失敗しました。設定を確認してください",
                        )
                    }
                    throw IllegalStateException(message)
                }
            }
            for ((name, expr) in outputs) {
                val value = expr.evalIn(pack, stepEnv)
                stepEnv[name] = value
                env[name] = value
            }
        }
    }

    // ── 执行云端请求 ──

    private suspend fun execute(
        spec: CampusRequestSpec,
        pack: CampusPack,
        baseEnv: Map<String, Any?>,
        jar: CookieJar,
        detectSession: Boolean = true,
    ): Executed {
        val env = HashMap(baseEnv)
        env["cookies"] = ""
        for ((name, expr) in spec.vars) env[name] = expr.evalIn(pack, env)
        val rawUrl = toText(spec.url.evalIn(pack, env)).trim()
        check(rawUrl.isNotEmpty()) { "功能包请求地址为空" }
        val portal = pack.webLogin
        if (portal == null) env["cookies"] = jar.header(rawUrl)
        else require(portal.accepts(rawUrl)) { sessionExpiredMessage() }
        // 包内显式声明的头（不含 Cookie）；Cookie 每跳按 Cookie 罐现算
        val specHeaders = spec.headers.associate { (key, expr) -> key to toText(expr.evalIn(pack, env)) }
        val bodyPairs = spec.body.map { (key, expr) -> key to toText(expr.evalIn(pack, env)) }
        val method = spec.method
        val requestCharset = normalizeCharset(spec.charset)
        val url = if (method == "GET") {
            if (bodyPairs.isEmpty()) rawUrl
            else rawUrl + (if (rawUrl.contains('?')) "&" else "?") + encodeForm(bodyPairs, requestCharset)
        } else rawUrl
        val bodyText: String? = when {
            method == "GET" -> null
            // 结构化 JSON 请求体（嵌套对象/数组）：表达式直接求值为 Map/List 后序列化，不做逐值字符串化
            spec.bodyJson != null -> toJsonElement(spec.bodyJson.evalIn(pack, env)).toString()
            bodyPairs.isEmpty() -> null
            spec.contentType.contains("json", ignoreCase = true) ->
                toJsonElement(bodyPairs.toMap()).toString()
            // 老教务表单常用 GBK：先把中文按目标字符集转字节再做百分号编码，得到纯 ASCII 的请求体
            else -> encodeForm(bodyPairs, requestCharset)
        }
        val result = followRedirectsManually(
            specHeaders, method, url, bodyText, spec.contentType, jar, spec.manualRedirect, portal,
        )
        if (!result.isSuccessful && !spec.acceptHttpError) {
            if (result.code == 401 && detectSession && pack.login != null) {
                throw SessionExpiredException(sessionExpiredMessage())
            }
            throw IllegalStateException(
                displayText("网络请求失败（${result.code}）", "Request failed (${result.code})", "網路請求失敗（${result.code}）", "網路請求失敗（${result.code}）", "ネットワークリクエストに失敗しました（${result.code}）")
            )
        }
        if (result.truncated || result.bytes.size > MAX_RESPONSE_BYTES) {
            throw IllegalStateException(
                displayText("响应内容过大，已取消", "Response too large", "回應內容過大，已取消", "回應內容過大，已取消", "応答が大きすぎるため中断しました")
            )
        }
        if (spec.binary) {
            if (detectSession) throwIfSessionExpired(pack, baseEnv, result, "")
            return Executed(result.bytes, result.finalUrl, result.code)
        }
        val text = decodeResponseBody(result.bytes, spec.charset)
        if (detectSession) throwIfSessionExpired(pack, baseEnv, result, text)
        if (spec.raw) return Executed(text, result.finalUrl, result.code)
        return try {
            Executed(jsonToPlainValue(parseJsonElement(text)), result.finalUrl, result.code)
        } catch (_: Exception) {
            throw IllegalStateException(
                displayText("响应内容无法解析", "Unreadable response", "回應內容無法解析", "回應內容無法解析", "応答を解析できません")
            )
        }
    }

    /** 包内 login.sessionExpired 命中时抛出失效异常（body 为原始响应文本，便于判断登录页 HTML）。 */
    private fun throwIfSessionExpired(pack: CampusPack, baseEnv: Map<String, Any?>, result: HttpResult, rawText: String) {
        val expr = pack.login?.sessionExpired ?: return
        val env = HashMap(baseEnv).apply {
            put("body", rawText)
            put("finalUrl", result.finalUrl)
            put("httpStatus", result.code.toLong())
        }
        if (truthy(expr.evalIn(pack, env))) {
            throw SessionExpiredException(sessionExpiredMessage())
        }
    }

    private fun decodeResponseBody(bytes: ByteArray, explicitCharset: String): String {
        val charset = normalizeCharset(explicitCharset).ifEmpty {
            val head = bytes.copyOfRange(0, minOf(bytes.size, 4096)).decodeToString()
            val detected = Regex("(?i)charset\\s*=\\s*[\"']?\\s*([a-z0-9_\\-]+)")
                .find(head)?.groupValues?.getOrNull(1).orEmpty()
            normalizeCharset(detected)
        }.ifEmpty { "utf-8" }
        return if (charset == "utf-8") bytes.decodeToString() else decodeBytesWithCharset(bytes, charset)
    }

    /** 逐跳跟随 3xx：每跳把响应的 Set-Cookie 吸进 [jar] 并带最新 Cookie 请求下一跳；超过 [MAX_REDIRECT_HOPS] 跳后原样返回。 */
    private suspend fun followRedirectsManually(
        specHeaders: Map<String, String>,
        method: String,
        url: String,
        bodyText: String?,
        contentType: String?,
        jar: CookieJar,
        forceGet: Boolean,
        portal: CampusWebLogin?,
    ): HttpResult {
        var currentMethod = method
        var currentUrl = url
        var currentBody = bodyText
        var currentContentType = if (bodyText != null) contentType else null
        var hops = 0
        var allowExplicit = true
        while (true) {
            val hopHeaders = if (allowExplicit) specHeaders.toMutableMap() else mutableMapOf()
            val explicitCookie = hopHeaders.keys.any { it.equals("Cookie", ignoreCase = true) }
            require(portal == null || !explicitCookie)
            val hopCookie = jar.header(currentUrl)
            if (hopCookie.isNotEmpty() && !explicitCookie) {
                hopHeaders["Cookie"] = hopCookie
            }
            val hop = http.requestEx(
                method = currentMethod,
                url = currentUrl,
                body = currentBody,
                contentType = currentContentType,
                headers = hopHeaders,
                followRedirects = false,
                maxBytes = MAX_RESPONSE_BYTES,
            )
            if (portal != null && (hop.code in 300..399 || hop.code == 401 || hop.code == 403)) {
                throw SessionExpiredException(sessionExpiredMessage())
            }
            jar.absorb(hop.finalUrl.ifBlank { currentUrl }, hop.setCookies)
            val location = hop.location.trim()
            if (hop.code in setOf(301, 302, 303, 307, 308) && location.isNotEmpty()) {
                check(hops < MAX_REDIRECT_HOPS) { "重定向次数过多" }
                val from = CampusOrigin.parse(currentUrl)
                currentUrl = resolveRedirect(currentUrl, location)
                val to = CampusOrigin.parse(currentUrl)
                if (from.scheme == "https" && to.scheme == "http") {
                    // 部分教务系统在 HTTPS 登录后生成同主机的 HTTP 地址。只取路径和查询参数，
                    // 保留原 HTTPS 来源，禁止跨主机、非默认端口和可能重发请求体的跳转。
                    check(hop.code in 301..303 && from.authority == from.host && to.authority == from.host) {
                        "拒绝降级重定向"
                    }
                    val suffix = currentUrl.substringAfter("://").dropWhile { it !in "/?#" }
                    currentUrl = from.key + suffix
                }
                if (from.key != to.key) allowExplicit = false
                if (forceGet || hop.code !in setOf(307, 308)) {
                    currentMethod = "GET"
                    currentBody = null
                    currentContentType = null
                } else {
                    check(from.key == to.key || currentBody == null) { "拒绝跨站转发请求体" }
                }
                hops++
                continue
            }
            return hop
        }
    }

    /** 相对 Location 转绝对地址：支持绝对 URL、`//host/path`、`/path` 与相对路径。 */
    private fun resolveRedirect(baseUrl: String, location: String): String {
        if (location.startsWith("http://", true) || location.startsWith("https://", true)) return location
        val schemeEnd = baseUrl.indexOf("://")
        if (schemeEnd < 0) return location
        val slash = baseUrl.indexOf('/', schemeEnd + 3)
        val origin = if (slash < 0) baseUrl else baseUrl.substring(0, slash)
        if (location.startsWith("//")) return baseUrl.substring(0, schemeEnd + 1) + location
        if (location.startsWith("/")) return origin + location
        val basePath = baseUrl.substringBefore('?').substringBefore('#')
        if (location.startsWith("?")) return basePath + location
        val dir = if (slash < 0) origin else basePath.substringBeforeLast('/', basePath)
        return "$dir/$location"
    }

    private fun normalizeCharset(raw: String): String = when (raw.trim().lowercase()) {
        "gbk", "gb2312", "gb18030", "x-gbk" -> "gb18030"
        "utf-8", "utf8" -> "utf-8"
        else -> ""
    }

    private fun encodeForm(pairs: List<Pair<String, String>>, charset: String): String =
        pairs.joinToString("&") { (key, value) -> encodeComponent(key, charset) + "=" + encodeComponent(value, charset) }

    private fun encodeComponent(text: String, charset: String): String {
        val bytes = if (charset.isEmpty()) text.encodeToByteArray() else encodeStringWithCharset(text, charset)
        val out = StringBuilder()
        for (byte in bytes) {
            val c = byte.toInt() and 0xFF
            val plain = c in 48..57 || c in 65..90 || c in 97..122 || c == 45 || c == 95 || c == 46 || c == 126
            if (plain) out.append(c.toChar())
            else out.append('%').append(HEX[c shr 4]).append(HEX[c and 0x0F])
        }
        return out.toString()
    }

    /**
     * 测试登录/会话是否可用：执行 login 与 prepare 步骤；若包内没有显式的成功判定
     * （例如仅靠 Cookie 的网页教务），再用第一个能力的请求探测一次。
     */
    suspend fun testLogin(pack: CampusPack, credentials: Map<String, String>): Map<String, String> =
        withSession(pack, credentials, validating = true) { env, jar, _ ->
            pack.webLogin?.let { portal ->
                val cookie = jar.header(portal.target)
                check(cookie.isNotBlank()) { sessionExpiredMessage() }
                return@withSession credentials + ("cookie" to cookie)
            }
            if (pack.login != null || pack.prepare.any { it.check != null }) return@withSession credentials
            when (val capability = pack.capabilities.firstOrNull()) {
                is CampusTimetableSpec -> {
                    val probeWeek = if (capability.probe) null else 1L
                    val executed = execute(capability.request, pack, env + ("week" to probeWeek), jar)
                    val bodyEnv = env.withResponse(executed) + ("week" to probeWeek)
                    requireResponseCheck(capability, bodyEnv, pack)
                    capability.totalWeeks?.let { expr ->
                        val totalWeeks = toInt(expr.evalIn(pack, bodyEnv), "totalWeeks")
                        check(totalWeeks in 1..MAX_WEEKS) {
                            displayText("周次信息异常：$totalWeeks", "Unexpected week count: $totalWeeks", "週次資訊異常：$totalWeeks", "週次資訊異常：$totalWeeks", "週数の情報が不正です：$totalWeeks")
                        }
                    }
                }
                is CampusRecordsSpec -> {
                    val executed = execute(capability.request, pack, env, jar)
                    requireResponseCheck(capability, env.withResponse(executed), pack)
                }
                else -> Unit
            }
            credentials
        }

    /** 校验能力的响应是否为正常页面；业务拦截页按包内 message/error 抛出。 */
    private fun requireResponseCheck(spec: CampusCapabilitySpec, bodyEnv: Map<String, Any?>, pack: CampusPack) {
        val check = spec.check ?: return
        if (truthy(check.evalIn(pack, bodyEnv))) return
        val serverMessage = spec.message?.let {
            runCatching { toText(it.evalIn(pack, bodyEnv)).trim() }.getOrNull()
        }.orEmpty()
        throw IllegalStateException(
            serverMessage.ifEmpty {
                spec.errorText?.resolve()?.takeIf { it.isNotBlank() } ?: displayText(
                    "查询失败，请稍后重试", "Load failed, try again later", "查詢失敗，請稍後再試", "查詢失敗，請稍後再試", "取得に失敗しました。後でもう一度お試しください",
                )
            }
        )
    }

    // ── 课表能力 ──

    /**
     * 同步课表。首次同步传 `existingCourses = emptyList()` 直接覆盖；
     * 后续同步传入现有课程，由 [CampusCourseMerger] 保留手工添加课程与备注/颜色等用户修改，只更新同步课程。
     */
    suspend fun syncTimetable(
        pack: CampusPack,
        credentials: Map<String, String>,
        existingCourses: List<Course> = emptyList(),
        targetScheduleId: String? = null,
        importId: String = pack.id,
    ): Pair<List<Course>, CampusTimetableSyncResult> {
        val (incoming, result) = fetchTimetable(pack, credentials, importId)
        return CampusCourseMerger.merge(importId, existingCourses, incoming, targetScheduleId) to result
    }

    /** 先拿到完整学期再决定目标课表，避免把旧表的手工课、备注和课程主键带到新学期。 */
    internal suspend fun fetchTimetable(
        pack: CampusPack,
        credentials: Map<String, String>,
        importId: String,
    ): Pair<List<Course>, CampusTimetableSyncResult> {
        val spec = pack.timetableCapability()
            ?: throw IllegalStateException(
                displayText("该功能包不支持课表同步", "This pack has no timetable capability", "該功能包不支援課表同步", "該功能包不支援課表同步", "このパックは時間割に対応していません")
            )
        return withSession(pack, credentials) { baseEnv, jar, beforePrepare ->
            val probeWeek = if (spec.probe) null else 1L
            suspend fun fetch(env: Map<String, Any?>, week: Long?): Map<String, Any?> {
                val request = env + ("week" to week)
                val response = request.withResponse(execute(spec.request, pack, request, jar))
                requireResponseCheck(spec, response, pack)
                return response
            }

            var firstEnv = fetch(baseEnv, probeWeek)
            var rows = if (spec.once) evalOnceRows(spec, pack, firstEnv) else null
            val fallback = spec.fallback
            if (fallback != null && rows != null && rows.isEmpty()) {
                fun invalidFallback() = displayText(
                    "功能包的课表回退候选必须是对象列表", "Timetable fallback candidates must be a list of objects",
                    "功能包的課表回退候選必須是物件清單", "功能包的課表回退候選必須是物件清單",
                    "時間割の代替候補にはオブジェクトのリストが必要です",
                )
                val candidates = fallback.candidates.evalIn(pack, firstEnv) as? List<*> ?: error(invalidFallback())
                for (candidate in candidates.take(fallback.maxTries)) {
                    require(candidate is Map<*, *>) { invalidFallback() }
                    val candidateEnv = HashMap(beforePrepare)
                    for ((name, value) in candidate) {
                        require(name is String) { invalidFallback() }
                        require(name !in beforePrepare &&
                            name !in setOf("cookies", "body", "httpStatus", "finalUrl", "row", "week", "maxSections")) {
                            displayText(
                                "课表回退不能覆盖账号字段、登录输出或保留变量，请更新功能包",
                                "Timetable fallback cannot overwrite account fields, login outputs or reserved variables. Update the pack.",
                                "課表回退不能覆寫帳號欄位、登入輸出或保留變數，請更新功能包",
                                "課表回退不能覆寫帳戶欄位、登入輸出或保留變數，請更新功能包",
                                "時間割の代替候補でアカウント項目、ログイン結果、予約変数は上書きできません。パックを更新してください",
                            )
                        }
                        candidateEnv[name] = value
                    }
                    runPrepare(pack, candidateEnv, jar)
                    val response = fetch(candidateEnv, probeWeek)
                    val result = evalOnceRows(spec, pack, response)
                    if (result.isEmpty()) continue
                    firstEnv = response
                    rows = result
                    break
                }
            }

            val explicitTotalWeeks = spec.totalWeeks?.let { expr ->
                val value = toInt(expr.evalIn(pack, firstEnv), "totalWeeks")
                if (value !in 1..MAX_WEEKS) {
                    throw IllegalStateException(
                        displayText("周次信息异常：$value", "Unexpected week count: $value", "週次資訊異常：$value", "週次資訊異常：$value", "週数の情報が不正です：$value")
                    )
                }
                value
            }
            val maxSections = toInt(spec.maxSections.evalIn(pack, firstEnv), "maxSections").coerceIn(1, 30)
            // 后续周/行表达式可引用 maxSections（与 week、row、body 同环境）
            baseEnv["maxSections"] = maxSections.toLong()
            val term = toText(spec.term.evalIn(pack, firstEnv)).trim()
            val startDate = spec.startDate?.let { expr ->
                toText(expr.evalIn(pack, firstEnv)).trim().takeIf { it.isNotEmpty() }
            }
            val timeSlots = spec.timeSlots?.let { expr ->
                parseTimeSlots(expr.evalIn(pack, firstEnv))
            }.orEmpty()

            val timetable = CampusTimetable(pack, spec, maxSections, term)
            val totalWeeks = if (rows != null) {
                val rowEnv = firstEnv - "week" + ("maxSections" to maxSections.toLong())
                timetable.semester(rows, rowEnv, explicitTotalWeeks)
            } else {
                val total = checkNotNull(explicitTotalWeeks)
                // 保持周次顺序，每次只保留一批响应。
                for (batch in (1..total).chunked(WEEK_CONCURRENCY)) {
                    val responses = coroutineScope {
                        batch.map { week ->
                            async {
                                val env = if (week.toLong() == probeWeek) {
                                    firstEnv + ("maxSections" to maxSections.toLong())
                                } else fetch(baseEnv, week.toLong())
                                week to env
                            }
                        }.awaitAll()
                    }
                    for ((week, response) in responses) timetable.week(week, total, response)
                }
                total
            }

            val incoming = timetable.courses(nowMillis(), importId)
            if (incoming.isEmpty()) {
                throw IllegalStateException(
                    displayText("没有解析到课程，请检查账号配置", "No courses found, check your account settings", "沒有解析到課程，請檢查帳號設定", "沒有解析到課程，請檢查帳號設定", "授業が見つかりません。アカウント設定を確認してください")
                )
            }
            incoming to CampusTimetableSyncResult(
                courseCount = incoming.size,
                totalWeeks = totalWeeks,
                term = term,
                startDate = startDate,
                timeSlots = timeSlots,
                skippedRows = timetable.skippedRows,
            )
        }
    }

    private fun evalOnceRows(spec: CampusTimetableSpec, pack: CampusPack, env: Map<String, Any?>): List<Any?> {
        val rowsExpr = spec.rows ?: return emptyList()
        val limit = toInt(spec.maxSections.evalIn(pack, env), "maxSections").coerceIn(1, 30)
        return rowsExpr.evalIn(pack, env + ("maxSections" to limit.toLong())) as? List<*> ?: invalidTimetable()
    }

    // ── 行记录能力（成绩 / 考试 / …） ──

    /**
     * 按当前其他查询参数加载动态选项（如楼层随教学楼变化）。
     * 只接受包内声明为 GET 的只读选项来源；失败时由调用方保留静态前缀选项。
     */
    suspend fun loadQueryOptions(
        pack: CampusPack,
        spec: CampusRecordsSpec,
        param: CampusQueryParam,
        credentials: Map<String, String>,
        query: Map<String, String>,
    ): List<CampusQueryOption> {
        val source = param.optionsSource ?: return emptyList()
        return withSession(pack, credentials) { env, jar, _ ->
            env["query"] = query
            runPrepareSteps(spec.prepare, pack, env, jar)
            val executed = execute(source.request, pack, env, jar)
            val bodyEnv = env.withResponse(executed)
            if (source.check != null && !truthy(source.check.evalIn(pack, bodyEnv))) {
                throw IllegalStateException(displayText(
                    "选项加载失败", "Failed to load options", "選項載入失敗",
                    "選項載入失敗", "選択肢の読み込みに失敗しました",
                ))
            }
            val rows = source.rows.evalRows(pack, bodyEnv)
            val result = ArrayList<CampusQueryOption>(rows.size)
            for (item in rows) {
                val rowEnv = HashMap(bodyEnv).apply { put("row", item) }
                val value = toText(source.value.evalIn(pack, rowEnv)).trim()
                val label = toText(source.label.evalIn(pack, rowEnv)).trim()
                if (value.isNotEmpty() || label.isNotEmpty()) {
                    result += CampusQueryOption(
                        value = value,
                        label = CampusLocalizedText(mapOf("zh-CN" to label.ifEmpty { value })),
                    )
                }
            }
            result
        }
    }

    /** 加载标准包作息时间（供 records 查询的 `time` 控件把具体时间换算为节次）。 */
    suspend fun loadQueryTimeSlots(
        pack: CampusPack,
        credentials: Map<String, String>,
    ): List<CampusTimeSlot> {
        val expr = pack.timeSlotsExpr ?: return emptyList()
        return withSession(pack, credentials) { env, _, _ ->
            parseTimeSlots(expr.evalIn(pack, env))
        }
    }

    suspend fun loadRecords(
        pack: CampusPack,
        spec: CampusRecordsSpec,
        credentials: Map<String, String>,
        query: Map<String, String> = emptyMap(),
    ): List<CampusRecord> {
        val values = spec.queryValues(query)
        return withSession(pack, credentials) { env, jar, _ ->
            if (values.isNotEmpty()) env["query"] = values
            runPrepareSteps(spec.prepare, pack, env, jar)
            val pagination = spec.pagination
            val records = mutableListOf<CampusRecord>()
            var previous: List<*>? = null
            var total: Int? = null
            var received = 0
            for (page in 1..(pagination?.maxPages ?: 1)) {
                if (pagination != null) {
                    env["page"] = page.toLong()
                    env["pageSize"] = pagination.size.toLong()
                }
                val response = env.withResponse(execute(spec.request, pack, env, jar))
                requireResponseCheck(spec, response, pack)
                val rows = spec.rows.evalRows(pack, response)
                if (rows.isNotEmpty() && rows == previous) incompleteRecords()
                received += rows.size
                rows.mapNotNullTo(records) { row -> spec.record(pack, response + ("row" to row)) }
                if (pagination == null) break

                val reported = toIntOrNull(pagination.total?.evalIn(pack, response))
                if (reported != null && reported > 0) {
                    if (total != null && reported != total) incompleteRecords()
                    total = reported
                }
                if (total != null && received >= total) break
                if (total == null && rows.size < pagination.size) break
                if (rows.isEmpty() || page == pagination.maxPages) incompleteRecords()
                previous = rows
            }
            check(received == 0 || records.isNotEmpty()) {
                displayText("记录缺少标题，请检查功能包", "Records have no titles. Check the pack.",
                    "記錄缺少標題，請檢查功能包", "記錄缺少標題，請檢查功能包", "レコードのタイトルがありません")
            }
            records
        }
    }

    private fun incompleteRecords(): Nothing = error(displayText(
        "查询结果不完整，请重试", "Incomplete result, please retry", "查詢結果不完整，請重試",
        "查詢結果不完整，請重試", "結果が不完全です。再試行してください",
    ))

    private fun CampusRecordsSpec.record(pack: CampusPack, env: Map<String, Any?>): CampusRecord? {
        val name = toText(rowTitle.evalIn(pack, env)).trim()
        if (name.isEmpty()) return null
        val fields = linkedMapOf<String, String>()
        val details = columns.mapNotNull { column ->
            val raw = toText(column.expr.evalIn(pack, env)).trim()
            if (raw.isEmpty()) return@mapNotNull null
            val label = column.label?.resolve()?.trim().orEmpty()
            val value = if (isScoreColumn(column.key, label)) CampusCredits.formatScore(raw) else raw
            if (column.key.isNotEmpty()) fields[column.key] = value
            if (label.isEmpty()) value else "$label $value"
        }
        return CampusRecord(name, details, fields)
    }

    /** 成绩语义列（key=score 或「成绩」类列）统一由应用侧收敛到最多两位小数，包不必各写四舍五入。 */
    private fun isScoreColumn(key: String, label: String): Boolean {
        if (key == "score") return true
        val lower = label.lowercase()
        return label.contains("成绩") || label.contains("成績") || lower == "score" || lower == "grade" ||
            lower.startsWith("score ") || lower.startsWith("grade ")
    }

    private fun CampusExpr.evalRows(pack: CampusPack, env: Map<String, Any?>): List<*> =
        evalIn(pack, env) as? List<*> ?: error(
            displayText("数据格式不正确", "Unexpected data format", "資料格式不正確", "資料格式不正確", "データ形式が不正です")
        )
}

internal fun CampusExpr.evalIn(pack: CampusPack, env: Map<String, Any?>): Any? =
    eval(env, pack.defs, pack.captchaModels)

internal const val HEX = "0123456789ABCDEF"

/** 供表达式 `urlEncode(text, charset)` 复用：按目标字符集做 RFC 3986 百分号编码。 */
internal fun urlEncodeComponent(text: String, charset: String): String {
    val normalized = when (charset.trim().lowercase()) {
        "gbk", "gb2312", "gb18030", "x-gbk" -> "gb18030"
        else -> ""
    }
    val bytes = if (normalized.isEmpty()) text.encodeToByteArray() else encodeStringWithCharset(text, normalized)
    val out = StringBuilder()
    for (byte in bytes) {
        val c = byte.toInt() and 0xFF
        val plain = c in 48..57 || c in 65..90 || c in 97..122 || c == 45 || c == 95 || c == 46 || c == 126
        if (plain) out.append(c.toChar()) else out.append('%').append(HEX[c shr 4]).append(HEX[c and 0x0F])
    }
    return out.toString()
}

internal fun toInt(value: Any?, field: String): Int =
    toIntOrNull(value) ?: throw IllegalStateException("字段 $field 不是整数：${toText(value)}")

internal fun toIntOrNull(value: Any?): Int? = when (value) {
    is Long -> value.toInt()
    is Int -> value
    is Double -> if (value == value.toLong().toDouble()) value.toInt() else null
    is String -> value.trim().toIntOrNull()
    else -> null
}
