package com.haooz.chedule.edu

import android.graphics.Bitmap
import android.net.http.SslError
import android.os.SystemClock
import android.webkit.*

/** Dedicated HNIU view only. No script bridge or data-row extraction. */
internal class HniuQueryClient private constructor(
    private val boundary: HniuQueryBoundary,
) : WebViewClient() {
    companion object {
        fun create(school: String, adapter: String): HniuQueryClient? =
            HniuQueryBoundary.create(school, adapter)?.let(::HniuQueryClient)
    }

    private val check = HniuEmptyCheck()
    private val round = HniuGradeRound()
    private var observer: Pair<WebView, HniuGradeRound.Ticket>? = null
    private var active: Any? = null
    var foreground = false
    @Volatile private var posts: HniuGradeRound.Requests? = null
    private var closed = false
    var message: (String) -> Unit = {}

    private fun eligible(view: WebView) = foreground && !closed && view.webViewClient === this &&
        view.isAttachedToWindow && view.isShown && view.hasWindowFocus() && view.progress == 100 &&
        view.url == "https://jw.hniu.cn/jsxsd/kscj/cjcx_frm"

    private fun script(view: WebView, ticket: HniuGradeRound.Ticket, prepare: Boolean) =
        view.context.assets.open("hniu-grade-empty.js").bufferedReader().use { it.readText() }
            .replace("ROUND_KEY", ticket.key)
            .replace("EXPECTED_TERM", if (prepare) "" else ticket.term)

    fun resetRound() {
        if (active != null) message("请在课程成绩查询页重新准备。")
        posts = null
        active = null
        round.reset()
        check.invalidate()
        boundary.invalidate()
        detachObserver()
    }

    private fun detachObserver() {
        val (view, ticket) = observer ?: return
        observer = null
        // Exact native-generated key protects a newer registration from stale cleanup.
        runCatching {
            view.evaluateJavascript(
                "(() => { if (window === window.top && " +
                    "location.href === 'https://jw.hniu.cn/jsxsd/kscj/cjcx_frm') " +
                    "document[Symbol.for('nexio.hniu.grade.cancel')]?.('${ticket.key}'); })()",
                null,
            )
        }
    }

    fun prepare(view: WebView, term: String) {
        resetRound()
        if (closed) return message("本次浏览已停止，请关闭后重新打开。")
        if (!eligible(view)) return message("请先进入课程成绩查询页并等待加载完成。")
        val ticket = round.begin(term) ?: return message("请输入学期，例如 2026-2027-2。")
        observer = view to ticket
        active = ticket
        message("正在确认初始页面…")
        val started = SystemClock.elapsedRealtime()
        var answered = false
        view.postDelayed({ if (active === ticket && !answered) resetRound() }, 2000)
        view.evaluateJavascript(script(view, ticket, true)) { reply ->
            answered = true
            if (active === ticket) {
                if (reply == "\"armed\"" && eligible(view) &&
                    SystemClock.elapsedRealtime() - started <= 1500 && round.arm(ticket)) {
                    posts = HniuGradeRound.Requests(started)
                    message("已准备 $term。请在网页选择同一学期，点查询，等待完成后点核对。")
                } else resetRound()
            }
        }
        view.postDelayed({ if (active === ticket) resetRound() }, 120000)
    }

    fun verify(view: WebView) {
        val ticket = round.take()
        val counter = posts
        if (ticket == null || active !== ticket || !eligible(view) || counter?.hasSingleCandidate(SystemClock.elapsedRealtime()) != true) {
            resetRound()
            return message("未确认本轮提交。请重新准备并在网页点查询。")
        }
        val token = Any()
        active = token
        message("正在核对…")
        val js = script(view, ticket, false)
        check.manual({ active === token && counter.hasSingleCandidate(SystemClock.elapsedRealtime()) && eligible(view) }, SystemClock::elapsedRealtime, { reply ->
            view.evaluateJavascript(js) { value -> reply(value) }
        }) { result ->
            detachObserver()
            message(if (result == HniuEmptyCheck.Observation.EMPTY_MARKER_ONLY)
                "刚才核对的 ${ticket.term} 页面显示：未查询到数据。"
            else "未确认新空表。请查看网页，核对学期后重新准备。")
        }
        view.postDelayed({ if (active === token) resetRound() }, 5000)
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
        !HniuGradeRound.allowed(request.url.toString())

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        val url = request.url.toString()
        if (!HniuGradeRound.allowed(url)) {
            return WebResourceResponse("text/plain", "UTF-8", java.io.ByteArrayInputStream(byteArrayOf()))
        }
        // Request metadata is only a corroborating check. It cannot identify the sender frame.
        posts?.observe(request.isForMainFrame, request.method, url)
        return null
    }

    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
        boundary.certificateError { handler.cancel() }
        dispose()
        message("证书错误，已停止。请关闭此页。")
    }

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
        resetRound()
        if (url == null || !HniuGradeRound.allowed(url)) {
            view.stopLoading()
            dispose()
            message("已停止非预期页面，请关闭。")
        }
    }

    override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
        if (isReload || url != "https://jw.hniu.cn/jsxsd/kscj/cjcx_frm") resetRound()
    }

    private fun resultRequest(request: WebResourceRequest) =
        request.url.host == "jw.hniu.cn" && request.url.path == "/jsxsd/kscj/cjcx_list"

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (request.isForMainFrame || error.errorCode == ERROR_FAILED_SSL_HANDSHAKE) {
            dispose()
            message("网络或证书异常，请关闭后重试。")
        }
        else if (resultRequest(request)) resetRound()
    }

    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
        if (request.isForMainFrame) {
            dispose()
            message("页面加载失败，请关闭后重试。")
        } else if (resultRequest(request)) resetRound()
    }

    fun dispose() {
        closed = true
        resetRound()
        check.close()
        boundary.close()
    }
}
