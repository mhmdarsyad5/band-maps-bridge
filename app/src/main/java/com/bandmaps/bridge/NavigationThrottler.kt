package com.bandmaps.bridge

class NavigationThrottler(
    private var minIntervalMs: Long = 0L // 0L = Smart Distance mode
) {
    private var lastSentNav: ParsedNav? = null
    private var lastSentTimeMs: Long = 0L
    private var lastBucket: Int? = null

    fun setIntervalMs(ms: Long) {
        minIntervalMs = ms.coerceAtLeast(0L)
    }

    fun reset() {
        lastSentNav = null
        lastSentTimeMs = 0L
        lastBucket = null
    }

    fun shouldSend(nav: ParsedNav, nowMs: Long): Boolean {
        val prev = lastSentNav
        if (prev == null) {
            record(nav, nowMs)
            return true
        }

        if (prev.formattedTitle == nav.formattedTitle &&
            prev.formattedBody == nav.formattedBody
        ) {
            return false
        }

        val turnChanged = prev.arrow != nav.arrow || prev.instruction != nav.instruction
        if (turnChanged) {
            record(nav, nowMs)
            return true
        }

        if (minIntervalMs == 0L) {
            // Smart Distance Mode: alert at key milestones (500m, 200m, 100m, 50m, <=25m)
            if (nowMs - lastSentTimeMs < 2000L) return false
            val bucket = distanceBucket(nav.distance)
            if (bucket != null && bucket != lastBucket) {
                record(nav, nowMs, bucket)
                return true
            }
            return false
        }

        if (nowMs - lastSentTimeMs >= minIntervalMs) {
            record(nav, nowMs)
            return true
        }

        return false
    }

    private fun record(nav: ParsedNav, nowMs: Long, bucket: Int? = distanceBucket(nav.distance)) {
        lastSentNav = nav
        lastSentTimeMs = nowMs
        lastBucket = bucket
    }

    companion object {
        fun distanceBucket(distance: String): Int? {
            val meters = parseMeters(distance) ?: return null
            return when {
                meters <= 25 -> 25
                meters <= 65 -> 50
                meters <= 125 -> 100
                meters <= 230 -> 200
                meters <= 550 -> 500
                meters <= 1100 -> 1000
                else -> (meters / 1000) * 1000
            }
        }

        private fun parseMeters(distance: String): Int? {
            val clean = distance.trim().lowercase().replace(",", ".")
            val num = Regex("""(\d+(?:\.\d+)?)""").find(clean)?.groupValues?.get(1)?.toDoubleOrNull()
                ?: return null
            return when {
                clean.endsWith("km") -> (num * 1000).toInt()
                clean.endsWith("mi") -> (num * 1609).toInt()
                clean.endsWith("ft") -> (num * 0.3048).toInt()
                clean.endsWith("yd") -> (num * 0.9144).toInt()
                else -> num.toInt()
            }
        }
    }
}
