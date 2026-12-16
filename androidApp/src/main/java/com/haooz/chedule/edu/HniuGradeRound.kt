package com.haooz.chedule.edu

import java.net.URI
import java.util.UUID

internal class HniuGradeRound {
    // The request callback runs off the UI thread. Each round owns one counter.
    class Requests(private val started: Long) {
        private val count = java.util.concurrent.atomic.AtomicInteger()

        fun observe(main: Boolean, method: String, url: String) {
            if (url.substringBefore('?').substringBefore('#') != RESULT) return
            if (!main && method == "POST" && url == RESULT) count.incrementAndGet()
            else count.set(2)
        }

        fun hasSingleCandidate(now: Long) = now - started in 0L..120000L && count.get() == 1
    }

    class Ticket(val term: String, val key: String = "hniu" + UUID.randomUUID().toString())
    private var pending: Ticket? = null
    private var ready = false

    fun reset() {
        pending = null
        ready = false
    }

    fun begin(term: String): Ticket? {
        reset()
        if (!term.matches(Regex("20[0-9]{2}-20[0-9]{2}-[12]")) ||
            term.take(4).toInt() + 1 != term.substring(5, 9).toInt()) return null
        return Ticket(term).also { pending = it }
    }

    fun arm(ticket: Ticket): Boolean {
        if (pending !== ticket || ready) return false
        ready = true
        return true
    }

    fun take(): Ticket? {
        val result = pending.takeIf { ready }
        reset()
        return result
    }

    companion object {
        private const val RESULT = "https://jw.hniu.cn/jsxsd/kscj/cjcx_list"
        private val hosts = setOf("authserver.hniu.cn", "ehall.hniu.cn", "jw.hniu.cn")
        fun allowed(url: String) = runCatching {
            val uri = URI(url)
            uri.scheme == "https" && uri.host in hosts && uri.rawUserInfo == null &&
                uri.port in setOf(-1, 443) && uri.rawAuthority in setOf(uri.host, uri.host + ":443")
        }.getOrDefault(false)
    }
}
