package com.haooz.chedule.data.campus

import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.truncateNote
import com.haooz.chedule.data.platform.decodeBytesWithCharset
import com.haooz.chedule.data.platform.encodeStringWithCharset
import com.haooz.chedule.data.platform.displayText
import com.haooz.chedule.data.util.parseJsonElement
import com.haooz.chedule.data.util.jsonToPlainValue
import com.haooz.chedule.data.util.toJsonElement
import com.haooz.chedule.data.platform.HttpResult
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
)

/**
 * 通用功能包运行时：只认协议（请求规格、表达式、能力类型），不认具体教务系统。
 * 请求怎么发、字段怎么取、课表怎么聚合，全部由云端包清单里的声明式表达式决定。
 */
class CampusPackRuntime(
    private val http: com.haooz.chedule.data.platform.HttpService = createHttpService(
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
        private const val MAX_WEEKS = 30
        private const val WEEK_CONCURRENCY = 4
        private const val MAX_REDIRECT_HOPS = 12
    }

    private fun envFor(credentials: Map<String, String>): MutableMap<String, Any?> = HashMap(credentials)

    private fun CampusExpr.evalIn(pack: CampusPack, env: Map<String, Any?>): Any? =
        eval(env, pack.defs, pack.captchaModels)

    private data class Executed(val body: Any?, val finalUrl: String, val code: Int)

    private fun Map<String, Any?>.withResponse(executed: Executed): Map<String, Any?> =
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
        val fresh: Boolean,
    )

    private fun sessionExpiredMessage(): String = displayText(
        "登录会话已失效，请重新登录", "Session expired, sign in again",
        "登入工作階段已失效，請重新登入", "登入工作階段已失效，請重新登入",
        "セッションの有効期限が切れました。再度ログインしてください",
    )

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
        val login = pack.login ?: return SessionHandle(null, null, CookieJar(), fresh = true)
        val key = sessionKey(pack, credentials)
        val ttlMillis = login.sessionTtlMinutes * 60_000L
        sessionCache.getValid(key, nowMillis())?.let { cached ->
            return SessionHandle(key, cached, CookieJar(cached.cookies), fresh = false)
        }
        val lock = sessionCache.keyLock(key)
        return lock.withLock {
            sessionCache.getValid(key, nowMillis())?.let { cached ->
                return@withLock SessionHandle(key, cached, CookieJar(cached.cookies), fresh = false)
            }
            val env = envFor(credentials)
            val jar = CookieJar()
            val outputs = HashMap<String, Any?>()
            runLogin(pack, env, jar, outputs)
            val stored = sessionCache.put(key, jar.snapshot(), outputs, ttlMillis, nowMillis())
            SessionHandle(key, stored, CookieJar(stored.cookies), fresh = true)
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
        block: suspend (MutableMap<String, Any?>, CookieJar, Map<String, Any?>) -> T,
    ): T {
        var retried = false
        while (true) {
            val env = envFor(credentials)
            val handle = acquireSession(pack, credentials)
            handle.session?.let { env.putAll(it.outputs) }
            try {
                val beforePrepare = env.toMap()
                runPrepare(pack, env, handle.jar)
                return block(env, handle.jar, beforePrepare)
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
            val body = executed.body
            val stepEnv = HashMap(env).apply {
                put("body", body)
                put("finalUrl", executed.finalUrl)
                put("httpStatus", executed.code.toLong())
            }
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
        val cookieHeader = jar.header(rawUrl)
        env["cookies"] = cookieHeader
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
            specHeaders, method, url, bodyText, spec.contentType, jar, spec.manualRedirect,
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
    ): HttpResult {
        var currentMethod = method
        var currentUrl = url
        var currentBody = bodyText
        var currentContentType = if (bodyText != null) contentType else null
        var hops = 0
        var allowExplicit = true
        while (true) {
            val hopHeaders = if (allowExplicit) specHeaders.toMutableMap() else mutableMapOf()
            val hopCookie = jar.header(currentUrl)
            if (hopCookie.isNotEmpty() && hopHeaders.keys.none { it.equals("Cookie", ignoreCase = true) }) {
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
            jar.absorb(hop.finalUrl.ifBlank { currentUrl }, hop.setCookies)
            val location = hop.location.trim()
            if (hop.code in setOf(301, 302, 303, 307, 308) && location.isNotEmpty()) {
                check(hops < MAX_REDIRECT_HOPS) { "重定向次数过多" }
                val from = CampusOrigin.parse(currentUrl)
                currentUrl = resolveRedirect(currentUrl, location)
                val to = CampusOrigin.parse(currentUrl)
                check(from.scheme != "https" || to.scheme == "https") { "拒绝降级重定向" }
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
        if (location.startsWith("http://") || location.startsWith("https://")) return location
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
    suspend fun testLogin(pack: CampusPack, credentials: Map<String, String>) {
        withSession(pack, credentials) { env, jar, _ ->
            val hasValidation = pack.login != null || pack.prepare.any { it.check != null }
            if (hasValidation) return@withSession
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
        }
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
    ): Pair<List<Course>, CampusTimetableSyncResult> {
        val spec = pack.timetableCapability()
            ?: throw IllegalStateException(
                displayText("该功能包不支持课表同步", "This pack has no timetable capability", "該功能包不支援課表同步", "該功能包不支援課表同步", "このパックは時間割に対応していません")
            )
        return withSession(pack, credentials) { baseEnv, jar, beforePrepare ->
            val probeWeek = if (spec.probe) null else 1L
            var firstExecuted = execute(spec.request, pack, baseEnv + ("week" to probeWeek), jar)
            var firstBodyEnv: Map<String, Any?> = baseEnv.withResponse(firstExecuted)
            var firstEnv: Map<String, Any?> = firstBodyEnv + ("week" to probeWeek)

            requireResponseCheck(spec, firstEnv, pack)
            // once 模式空结果回退：按包内候选变量（如其它候选学期）重跑预请求与课表请求
            val fallback = spec.fallback
            if (spec.once && fallback != null && evalOnceRows(spec, pack, firstEnv).isEmpty()) {
                val rawCandidates = fallback.candidates.evalIn(pack, firstEnv) as? List<*>
                    ?: error("fallback.candidates 必须返回数组")
                for (rawCandidate in rawCandidates.take(fallback.maxTries)) {
                    val candidate = rawCandidate as? Map<*, *> ?: continue
                    val candidateEnv = HashMap(beforePrepare)
                    for ((k, v) in candidate) {
                        val name = k?.toString() ?: continue
                        require(name !in credentials && name !in beforePrepare &&
                            name !in setOf("cookies", "body", "httpStatus", "finalUrl", "row", "week", "maxSections"))
                        candidateEnv[name] = v
                    }
                    runPrepare(pack, candidateEnv, jar)
                    val executed = execute(spec.request, pack, candidateEnv + ("week" to probeWeek), jar)
                    val candidateBodyEnv = candidateEnv.withResponse(executed)
                    val env = candidateBodyEnv + ("week" to probeWeek)
                    requireResponseCheck(spec, env, pack)
                    if (evalOnceRows(spec, pack, env).isNotEmpty()) {
                        baseEnv.clear()
                        baseEnv.putAll(candidateEnv)
                        firstExecuted = executed
                        firstBodyEnv = candidateBodyEnv
                        firstEnv = env
                        break
                    }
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

            val bodiedByWeek = HashMap<Int, Executed>()
            if (probeWeek != null) bodiedByWeek[1] = firstExecuted

            val occurrences = ArrayList<Occurrence>()
            var skippedRows = 0
            var totalWeeks: Int
            if (spec.once) {
                // 整学期一次返回（如正方课表）：响应自带每门课的周次，按行展开
                val rows = evalOnceRows(spec, pack, firstEnv)
                val pending = ArrayList<Triple<Map<String, Any?>, Int, List<Int>>>()
                for (row in rows) {
                    val rowEnv: Map<String, Any?> = baseEnv.withResponse(firstExecuted) + ("row" to row)
                    val day = spec.row.day?.let { toIntOrNull(it.evalIn(pack, rowEnv)) } ?: continue
                    if (day !in 1..7) continue
                    val rawWeeks = spec.row.weeks?.evalIn(pack, rowEnv) as? List<*> ?: emptyList<Any?>()
                    val weeks = rawWeeks.mapNotNull { toIntOrNull(it) }.filter { it in 1..MAX_WEEKS }.distinct().sorted()
                    pending += Triple(rowEnv, day, weeks)
                }
                totalWeeks = explicitTotalWeeks ?: pending.asSequence()
                    .flatMap { it.third.asSequence() }
                    .maxOrNull()
                    ?.coerceIn(1, MAX_WEEKS)
                    ?: 0
                for ((rowEnv, day, rawWeeks) in pending) {
                    val weeks = rawWeeks.filter { it in 1..totalWeeks }
                    for (week in weeks) {
                        if (!appendOccurrence(occurrences, day, week, rowEnv, spec.row, pack, maxSections)) skippedRows++
                    }
                }
            } else {
                totalWeeks = explicitTotalWeeks ?: throw IllegalStateException(
                    displayText("缺少周次信息", "Missing week count", "缺少週次資訊", "缺少週次資訊", "週数の情報がありません")
                )
                val missingWeeks = (1..totalWeeks).filter { it !in bodiedByWeek }
                for (chunk in missingWeeks.chunked(WEEK_CONCURRENCY)) {
                    val fetched = coroutineScope {
                        chunk.map { week ->
                            async {
                                val requestEnv = baseEnv + ("week" to week.toLong())
                                val response = execute(spec.request, pack, requestEnv, jar)
                                requireResponseCheck(spec, requestEnv.withResponse(response), pack)
                                week to response
                            }
                        }.awaitAll()
                    }
                    for ((week, executed) in fetched) bodiedByWeek[week] = executed
                }
                for (week in 1..totalWeeks) {
                    val executed = bodiedByWeek[week] ?: error("缺少第 $week 周响应")
                    val envWeek = baseEnv.withResponse(executed) + ("week" to week.toLong())
                    val weekNumber = spec.weekNumber?.let { toInt(it.evalIn(pack, envWeek), "weekNumber") } ?: week
                    val reportedTotal = toInt(checkNotNull(spec.totalWeeks).evalIn(pack, envWeek), "totalWeeks")
                    val reportedTerm = toText(spec.term.evalIn(pack, envWeek)).trim()
                    if (weekNumber != week || reportedTotal != totalWeeks || reportedTerm != term) {
                        throw IllegalStateException(
                            displayText("第 $week 周课表数据不一致，请稍后重试", "Week $week data is inconsistent, try again later", "第 $week 週課表資料不一致，請稍後再試", "第 $week 週課表資料不一致，請稍後再試", "第 $week 週の時間割データが一致しません。後でもう一度お試しください")
                        )
                    }
                    val rowsExpr = spec.rows
                    if (rowsExpr != null) {
                        // 平铺模式：整个响应就是一个行数组，行内各自带星期
                        val rawRows = rowsExpr.evalIn(pack, envWeek)
                        val rows = when {
                            // 强智无课周返回整个 JSON null。对象缺字段仍应报错，不能当成空周。
                            rawRows == null && executed.body == null -> emptyList<Any?>()
                            rawRows is List<*> -> rawRows
                            else -> throw IllegalStateException(
                                displayText("课表响应格式不正确", "Unexpected timetable response", "課表回應格式不正確", "課表回應格式不正確", "時間割の応答形式が不正です")
                            )
                        }
                        for (row in rows) {
                            val rowEnv: Map<String, Any?> = envWeek + ("row" to row)
                            val day = spec.row.day?.let { toIntOrNull(it.evalIn(pack, rowEnv)) } ?: continue
                            if (day !in 1..7) continue
                            if (!appendOccurrence(occurrences, day, week, rowEnv, spec.row, pack, maxSections)) skippedRows++
                        }
                    } else {
                        val body = executed.body
                        val root = body as? Map<*, *> ?: throw IllegalStateException(
                            displayText("课表响应格式不正确", "Unexpected timetable response", "課表回應格式不正確", "課表回應格式不正確", "時間割の応答形式が不正です")
                        )
                        for ((dayIndex, key) in spec.days.withIndex()) {
                            val rows = root[key] as? List<*> ?: continue
                            for (row in rows) {
                                val rowEnv: Map<String, Any?> = envWeek + ("row" to row)
                                if (!appendOccurrence(occurrences, dayIndex + 1, week, rowEnv, spec.row, pack, maxSections)) skippedRows++
                            }
                        }
                    }
                }
            }

            val finalOccurrences = if (spec.mergeAdjacent) mergeAdjacent(occurrences) else occurrences
            // 课程 id 是全库主键。同一包写入第二张表时不能搬走第一张表的课程。
            val existingIds = existingCourses.mapTo(mutableSetOf()) { it.id }
            val incoming = buildCourses(pack.id, term, finalOccurrences).map { course ->
                if (targetScheduleId == null || course.id in existingIds) course
                else course.copy(id = CampusCourseMerger.prefixFor(pack.id) +
                    md5Hex("$targetScheduleId|" + course.id).take(16))
            }
            if (incoming.isEmpty()) {
                throw IllegalStateException(
                    displayText("没有解析到课程，请检查账号配置", "No courses found, check your account settings", "沒有解析到課程，請檢查帳號設定", "沒有解析到課程，請檢查帳號設定", "授業が見つかりません。アカウント設定を確認してください")
                )
            }
            val merged = CampusCourseMerger.merge(pack.id, existingCourses, incoming)
            merged to CampusTimetableSyncResult(
                courseCount = incoming.size,
                totalWeeks = totalWeeks,
                term = term,
                startDate = startDate,
                timeSlots = timeSlots,
                skippedRows = skippedRows,
            )
        }
    }

    private fun evalOnceRows(spec: CampusTimetableSpec, pack: CampusPack, env: Map<String, Any?>): List<Any?> {
        val rowsExpr = spec.rows ?: return emptyList()
        val limit = toInt(spec.maxSections.evalIn(pack, env), "maxSections").coerceIn(1, 30)
        return when (val raw = rowsExpr.evalIn(pack, env + ("maxSections" to limit.toLong()))) {
            is List<*> -> raw
            else -> throw IllegalStateException(
                displayText("课表响应格式不正确", "Unexpected timetable response", "課表回應格式不正確", "課表回應格式不正確", "時間割の応答形式が不正です")
            )
        }
    }

    /** 支持字符串 `HH:mm-HH:mm` 与 `{number, start/startTime, end/endTime}` 两种包内格式。 */
    private fun parseTimeSlots(value: Any?): List<CampusTimeSlot> {
        val raw = value as? List<*> ?: return emptyList()
        val out = LinkedHashMap<Int, CampusTimeSlot>()
        raw.forEachIndexed { index, item ->
            val slot = when (item) {
                is String -> parseTimeSlot(index + 1, item)
                is Map<*, *> -> {
                    val number = toIntOrNull(item["number"]) ?: (index + 1)
                    val start = toText(item["start"] ?: item["startTime"]).trim()
                    val end = toText(item["end"] ?: item["endTime"]).trim()
                    normalizeTimeSlot(number, start, end)
                }
                else -> null
            }
            if (slot != null) out[slot.number] = slot
            if (out.size >= 30) return@forEachIndexed
        }
        return out.values.sortedBy { it.number }
    }

    private fun parseTimeSlot(number: Int, raw: String): CampusTimeSlot? {
        val match = Regex("^\\s*(\\d{1,2}:\\d{2})\\s*[-—~]\\s*(\\d{1,2}:\\d{2})\\s*$").find(raw) ?: return null
        return normalizeTimeSlot(number, match.groupValues[1], match.groupValues[2])
    }

    private fun normalizeTimeSlot(number: Int, rawStart: String, rawEnd: String): CampusTimeSlot? {
        val start = normalizeClock(rawStart) ?: return null
        val end = normalizeClock(rawEnd) ?: return null
        if (number !in 1..30 || clockMinutes(start) >= clockMinutes(end)) return null
        return CampusTimeSlot(number, start, end)
    }

    private fun normalizeClock(raw: String): String? {
        val match = Regex("^\\s*(\\d{1,2}):(\\d{2})\\s*$").find(raw) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour.toString().padStart(2, '0') + ":" + minute.toString().padStart(2, '0')
    }

    private fun clockMinutes(clock: String): Int {
        val parts = clock.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    /** 把同一天、同一课程且首尾相接的节次（如第 1 节与第 2 节）合并成 1-2 节；带真实时间时仅时间连续的才合并。 */
    private fun mergeAdjacent(occurrences: List<Occurrence>): List<Occurrence> {
        val keyed = occurrences.groupBy { o ->
            listOf(o.dayOfWeek, o.week, o.name, o.code, o.group, o.teacher, o.room, o.note).joinToString("|")
        }
        val out = ArrayList<Occurrence>()
        for (group in keyed.values) {
            val sorted = group.sortedWith(compareBy({ it.startSection }, { it.endSection }))
            var current: Occurrence? = null
            for (o in sorted) {
                val cur = current
                if (cur != null && o.startSection <= cur.endSection + 1 && canMergeAdjacent(cur, o)) {
                    current = cur.copy(
                        endSection = maxOf(cur.endSection, o.endSection),
                        customEndTime = o.customEndTime ?: cur.customEndTime,
                    )
                } else {
                    cur?.let { out += it }
                    current = o
                }
            }
            current?.let { out += it }
        }
        return out
    }

    /** 均无真实时间按节次直接合并；都有真实时间时要求前一段结束时刻等于后一段开始时刻。 */
    private fun canMergeAdjacent(a: Occurrence, b: Occurrence): Boolean {
        val aCustom = a.customStartTime != null && a.customEndTime != null
        val bCustom = b.customStartTime != null && b.customEndTime != null
        if (!aCustom && !bCustom) return true
        if (!aCustom || !bCustom) return false
        return a.customEndTime == b.customStartTime &&
            clockMinutes(a.customStartTime!!) < clockMinutes(b.customEndTime!!)
    }

    private fun appendOccurrence(
        occurrences: MutableList<Occurrence>,
        dayOfWeek: Int,
        week: Int,
        rowEnv: Map<String, Any?>,
        row: CampusTimetableRowSpec,
        pack: CampusPack,
        maxSections: Int,
    ): Boolean {
        val name = toText(row.name.evalIn(pack, rowEnv)).trim()
        if (name.isEmpty()) return false
        val sections = row.sections.evalIn(pack, rowEnv) as? List<*> ?: return false
        if (sections.size < 2) return false
        val start = toIntOrNull(sections[0]) ?: return false
        val end = toIntOrNull(sections[1]) ?: return false
        if (start !in 1..end || end > maxSections) return false
        val rawStart = row.startTime?.let { normalizeClock(toText(it.evalIn(pack, rowEnv)).trim()) }
        val rawEnd = row.endTime?.let { normalizeClock(toText(it.evalIn(pack, rowEnv)).trim()) }
        val customStart = rawStart?.takeIf { s -> rawEnd != null && clockMinutes(s) < clockMinutes(rawEnd) }
        val customEnd = if (customStart != null) rawEnd else null
        occurrences += Occurrence(
            dayOfWeek = dayOfWeek,
            startSection = start,
            endSection = end,
            week = week,
            name = name,
            code = toText(row.code.evalIn(pack, rowEnv)).trim(),
            group = toText(row.group.evalIn(pack, rowEnv)).trim(),
            teacher = toText(row.teacher.evalIn(pack, rowEnv)).trim(),
            room = toText(row.room.evalIn(pack, rowEnv)).trim(),
            note = toText(row.note.evalIn(pack, rowEnv)).trim().truncateNote(),
            customStartTime = customStart,
            customEndTime = customEnd,
        )
        return true
    }

    private data class Occurrence(
        val dayOfWeek: Int,
        val startSection: Int,
        val endSection: Int,
        val week: Int,
        val name: String,
        val code: String,
        val group: String,
        val teacher: String,
        val room: String,
        val note: String,
        val customStartTime: String? = null,
        val customEndTime: String? = null,
    )

    private fun buildCourses(packId: String, term: String, occurrences: List<Occurrence>): List<Course> {
        data class Slot(
            val dayOfWeek: Int,
            val startSection: Int,
            val endSection: Int,
            val name: String,
            val code: String,
            val group: String,
            val teacher: String,
            val room: String,
            val customStartTime: String? = null,
            val customEndTime: String? = null,
            val weeks: MutableSet<Int> = LinkedHashSet(),
            var note: String = "",
        )

        val slots = LinkedHashMap<String, Slot>()
        for (o in occurrences) {
            val codeKey = o.code.ifBlank { "name:${o.name}" }
            val key = listOf(term, codeKey,
                o.group,
                o.dayOfWeek,
                o.startSection,
                o.endSection,
                o.room,
                o.teacher,
                o.customStartTime.orEmpty(),
                o.customEndTime.orEmpty(),
            )
                .joinToString("|")
            val slot = slots.getOrPut(key) {
                Slot(o.dayOfWeek, o.startSection, o.endSection, o.name, codeKey, o.group, o.teacher, o.room,
                    o.customStartTime, o.customEndTime)
            }
            slot.weeks += o.week
            if (slot.note.isEmpty() && o.note.isNotEmpty()) slot.note = o.note
        }

        val now = Clock.System.now().toEpochMilliseconds()
        return slots.values.map { slot ->
            val weeks = slot.weeks.sorted()
            if (weeks.isEmpty()) return@map null
            val idSeed = listOf(packId, term, slot.code, slot.group, slot.dayOfWeek, slot.startSection, slot.endSection,
                slot.room, slot.teacher, slot.customStartTime.orEmpty(), slot.customEndTime.orEmpty())
                .joinToString("|")
            val id = "cp_${packId}_" + md5Hex(idSeed).take(16)
            val customTime = slot.customStartTime != null && slot.customEndTime != null
            Course(
                id = id,
                name = slot.name.take(60),
                classroom = slot.room.take(40),
                teacher = slot.teacher.take(40),
                dayOfWeek = slot.dayOfWeek,
                startSection = slot.startSection,
                endSection = slot.endSection,
                startWeek = weeks.first(),
                endWeek = weeks.last(),
                weekType = Course.WEEK_TYPE_ALL,
                colorRes = Course.colorForName(slot.name),
                selectedWeeks = weeks,
                lastModified = now,
                isCustomTime = customTime,
                customStartTime = slot.customStartTime,
                customEndTime = slot.customEndTime,
                note = slot.note,
            )
        }.filterNotNull()
    }

    // ── 行记录能力（成绩 / 考试 / …） ──

    suspend fun loadRecords(
        pack: CampusPack,
        spec: CampusRecordsSpec,
        credentials: Map<String, String>,
    ): List<CampusRecord> {
        return withSession(pack, credentials) { env, jar, _ ->
            if (spec.prepare.isNotEmpty()) runPrepareSteps(spec.prepare, pack, env, jar)
            val collected = ArrayList<Pair<Any?, Map<String, Any?>>>()
            val pagination = spec.pagination
            if (pagination == null) {
                val executed = execute(spec.request, pack, env, jar)
                val bodyEnv = env.withResponse(executed)
                requireResponseCheck(spec, bodyEnv, pack)
                for (row in evalRecordRows(spec, pack, bodyEnv)) collected += row to bodyEnv
            } else {
                var page = 1
                var knownTotal: Int? = null
                var previousPage: List<Any?>? = null
                fun incomplete(): Nothing = error(displayText(
                    "查询结果不完整，请重试", "Incomplete result, please retry", "查詢結果不完整，請重試",
                    "查詢結果不完整，請重試", "結果が不完全です。再試行してください",
                ))
                while (page <= pagination.maxPages) {
                    val pageEnv = HashMap(env).apply {
                        put("page", page.toLong())
                        put("pageSize", pagination.size.toLong())
                    }
                    val executed = execute(spec.request, pack, pageEnv, jar)
                    val bodyEnv = pageEnv.withResponse(executed)
                    requireResponseCheck(spec, bodyEnv, pack)
                    val rows = evalRecordRows(spec, pack, bodyEnv)
                    if (rows.isNotEmpty() && rows == previousPage) incomplete()
                    previousPage = rows
                    for (row in rows) collected += row to bodyEnv
                    val reported = pagination.total?.let { toIntOrNull(it.evalIn(pack, bodyEnv)) }
                    if (reported != null && reported > 0) {
                        if (knownTotal != null && knownTotal != reported) incomplete()
                        knownTotal = reported
                    }
                    val total = knownTotal
                    if (total != null && collected.size >= total) break
                    if (rows.isEmpty() && total != null) incomplete()
                    if (total == null && rows.size < pagination.size) break
                    if (page == pagination.maxPages) incomplete()
                    page++
                }
            }
            val out = ArrayList<CampusRecord>()
            for ((row, rowBaseEnv) in collected) {
                val rowEnv: Map<String, Any?> = rowBaseEnv + ("row" to row)
                val title = toText(spec.rowTitle.evalIn(pack, rowEnv)).trim()
                if (title.isEmpty()) continue
                val fields = LinkedHashMap<String, String>()
                val details = spec.columns.mapNotNull { column ->
                    val rawValue = toText(column.expr.evalIn(pack, rowEnv)).trim()
                    if (rawValue.isEmpty()) return@mapNotNull null
                    val label = column.label?.resolve()?.trim().orEmpty()
                    val value = if (isScoreColumn(column.key, label)) CampusCredits.formatScore(rawValue) else rawValue
                    if (column.key.isNotEmpty()) fields[column.key] = value
                    if (label.isEmpty()) value else "$label $value"
                }
                out += CampusRecord(title, details, fields)
            }
            check(collected.isEmpty() || out.isNotEmpty()) {
                displayText("记录缺少标题，请检查功能包", "Records have no titles. Check the pack.",
                    "記錄缺少標題，請檢查功能包", "記錄缺少標題，請檢查功能包", "レコードのタイトルがありません")
            }
            out
        }
    }

    /** 成绩语义列（key=score 或「成绩」类列）统一由应用侧收敛到最多两位小数，包不必各写四舍五入。 */
    private fun isScoreColumn(key: String, label: String): Boolean {
        if (key == "score") return true
        val lower = label.lowercase()
        return label.contains("成绩") || label.contains("成績") || lower == "score" || lower == "grade" ||
            lower.startsWith("score ") || lower.startsWith("grade ")
    }

    private fun evalRecordRows(spec: CampusRecordsSpec, pack: CampusPack, bodyEnv: Map<String, Any?>): List<Any?> {
        return when (val raw = spec.rows.evalIn(pack, bodyEnv)) {
            is List<*> -> raw
            else -> throw IllegalStateException(
                displayText("数据格式不正确", "Unexpected data format", "資料格式不正確", "資料格式不正確", "データ形式が不正です")
            )
        }
    }
}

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