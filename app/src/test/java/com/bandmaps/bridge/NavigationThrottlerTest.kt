package com.bandmaps.bridge

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationThrottlerTest {

    private fun nav(arrow: String, distance: String, body: String) = ParsedNav(
        arrow = arrow,
        distance = distance,
        instruction = body,
        formattedTitle = "$arrow $distance".trim(),
        formattedBody = body
    )

    @Test
    fun `suppresses identical notification within interval`() {
        val throttler = NavigationThrottler(minIntervalMs = 5000L)
        val first = nav("→", "200 m", "Belok kanan ke Jl. Sudirman")

        assertTrue(throttler.shouldSend(first, nowMs = 1000L))
        assertFalse(throttler.shouldSend(first, nowMs = 3000L))
        assertFalse(throttler.shouldSend(first, nowMs = 7000L)) // identical content still suppressed
    }

    @Test
    fun `throttles rapid 1-meter distance updates on same turn`() {
        val throttler = NavigationThrottler(minIntervalMs = 5000L)

        assertTrue(throttler.shouldSend(nav("→", "200 m", "Belok kanan ke Jl. Sudirman"), 1000L))
        assertFalse(throttler.shouldSend(nav("→", "190 m", "Belok kanan ke Jl. Sudirman"), 2500L))
        assertFalse(throttler.shouldSend(nav("→", "180 m", "Belok kanan ke Jl. Sudirman"), 4500L))
        assertTrue(throttler.shouldSend(nav("→", "150 m", "Belok kanan ke Jl. Sudirman"), 6500L))
    }

    @Test
    fun `sends immediately when turn arrow or street changes`() {
        val throttler = NavigationThrottler(minIntervalMs = 5000L)

        assertTrue(throttler.shouldSend(nav("→", "200 m", "Belok kanan ke Jl. Sudirman"), 1000L))
        // Different direction within 1 second -> must send immediately
        assertTrue(throttler.shouldSend(nav("←", "100 m", "Belok kiri ke Jl. Thamrin"), 2000L))
    }
}
