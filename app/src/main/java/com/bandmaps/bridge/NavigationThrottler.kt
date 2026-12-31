package com.bandmaps.bridge

class NavigationThrottler(
    private var minIntervalMs: Long = 5000L
) {
    private var lastSentNav: ParsedNav? = null
    private var lastSentTimeMs: Long = 0L

    fun setIntervalMs(ms: Long) {
        minIntervalMs = ms.coerceAtLeast(1000L)
    }

    fun reset() {
        lastSentNav = null
        lastSentTimeMs = 0L
    }

    fun shouldSend(nav: ParsedNav, nowMs: Long): Boolean {
        val prev = lastSentNav
        if (prev == null) {
            record(nav, nowMs)
            return true
        }

        // Suppress exact duplicate content
        if (prev.formattedTitle == nav.formattedTitle &&
            prev.formattedBody == nav.formattedBody
        ) {
            return false
        }

        // Always send immediately if turn direction or street/instruction changed
        val turnChanged = prev.arrow != nav.arrow || prev.instruction != nav.instruction
        if (turnChanged) {
            record(nav, nowMs)
            return true
        }

        // Same turn, only distance updated: enforce minimum interval
        if (nowMs - lastSentTimeMs >= minIntervalMs) {
            record(nav, nowMs)
            return true
        }

        return false
    }

    private fun record(nav: ParsedNav, nowMs: Long) {
        lastSentNav = nav
        lastSentTimeMs = nowMs
    }
}
