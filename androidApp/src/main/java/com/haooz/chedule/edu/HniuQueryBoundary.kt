package com.haooz.chedule.edu

/** UI-thread policy for one dedicated query view. Never share with the import view. */
internal class HniuQueryBoundary private constructor() {
    companion object {
        fun create(school: String, adapter: String): HniuQueryBoundary? =
            if (school == "HNIU" && adapter == "HNIU_01") HniuQueryBoundary() else null

        // Serialized origin only, never a URL. No alternate ports, aliases or subframes.
        private fun allowed(origin: String?) =
            origin == "https://jw.hniu.cn" || origin == "https://jw.hniu.cn:443"
    }

    // Both identities must come from a trusted host, never from page JS, URL or form fields.
    class Frame(val origin: String?, val main: Boolean, val document: Any, val session: Any)
    class Attempt internal constructor()
    private var closed = false
    private var generation = Any()
    private var current: Frame? = null
    private var pending: Attempt? = null

    fun invalidate() {
        generation = Any()
        pending = null
        current = null
    }

    fun close() {
        closed = true
        invalidate()
    }

    fun certificateError(cancel: () -> Unit) {
        close()
        cancel()
    }

    /** Only after independent proof of a visible, committed document and session. */
    fun bind(frame: Frame) {
        invalidate()
        if (!closed && frame.main && allowed(frame.origin)) current = frame
    }

    fun manualRequest(): Attempt? {
        if (current == null) return null
        generation = Any()
        return Attempt().also { pending = it }
    }

    private fun matches(frame: Frame): Boolean {
        val bound = current ?: return false
        return frame.main && allowed(frame.origin) && frame.document === bound.document &&
            frame.session === bound.session
    }

    // Consume before access. Recheck after synchronous conversion in case of reentrant teardown.
    fun <T : Any> consume(attempt: Attempt, sender: Frame, read: () -> T): T? {
        if (attempt !== pending) return null
        pending = null
        if (!matches(sender)) {
            invalidate()
            return null
        }
        val binding = generation
        val value = read()
        return value.takeIf { generation === binding && matches(sender) && pending == null }
    }
}
