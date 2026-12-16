package com.haooz.chedule.edu

/** A one-shot observation, never a query result. Main thread only. */
internal class HniuEmptyCheck {
    enum class Observation { EMPTY_MARKER_ONLY, UNCONFIRMED }
    private var active: Any? = null
    private var closed = false

    fun invalidate() { active = null }
    fun close() {
        closed = true
        invalidate()
    }

    fun manual(
        eligible: () -> Boolean,
        elapsed: () -> Long,
        evaluate: ((String?) -> Unit) -> Unit,
        deliver: (Observation) -> Unit,
    ) {
        invalidate()
        if (closed || !eligible()) return
        val token = Any()
        active = token
        val started = elapsed()
        fun valid() = active === token && eligible() && elapsed() - started in 0L..1500L
        fun finish(observed: Boolean) {
            if (!valid()) return
            invalidate()
            deliver(if (observed) Observation.EMPTY_MARKER_ONLY else Observation.UNCONFIRMED)
        }
        evaluate { first ->
            if (valid()) {
                if (first == null || !first.matches(Regex(""""[0-9]{1,16}([.][0-9]+)?:[0-9]{1,16}([.][0-9]+)?""""))) {
                    finish(false)
                } else {
                    evaluate { second -> finish(first == second) }
                }
            }
        }
    }
}
