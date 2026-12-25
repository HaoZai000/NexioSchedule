package com.haooz.chedule.data.campus

/** Immutable URLs from a reviewed pack. An editable form field must never choose a Cookie destination. */
data class CampusCookieCapturePolicy(val entryUrl: String, val targetUrl: String) {
    internal val scope = "$entryUrl\n$targetUrl"
    val targetOrigin = requireNotNull(httpsOrigin(targetUrl)) { "Invalid Cookie target" }
    init {
        require(httpsOrigin(entryUrl) != null) { "Invalid sign-in entry" }
        require(listOf(entryUrl, targetUrl).none { '?' in it || '#' in it }) { "Static URLs required" }
    }
    fun matchesTarget(url: String?) = httpsOrigin(url) == targetOrigin

    companion object {
        internal const val SCOPE_KEY = "@cookie_capture_scope"
        // A deliberately limited common subset of Chromium / OkHttp URL syntax: ASCII DNS,
        // default HTTPS port, no userinfo, backslashes, ambiguous authority, or controls.
        private val label = "[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?"
        private val authority = Regex("($label(?:\\.$label)+)(?::443)?")
        fun httpsOrigin(url: String?): String? {
            if (url == null || !url.startsWith("https://", ignoreCase = true) ||
                url.any { it <= ' ' || it == '\\' || it == '\u007f' }) return null
            val hostPort = url.drop(8).takeWhile { it !in "/?#" }
            val host = authority.matchEntire(hostPort)?.groupValues?.get(1)?.lowercase() ?: return null
            if (host.substringAfterLast('.').all { it.isDigit() }) return null
            return "https://$host"
        }
    }
}
