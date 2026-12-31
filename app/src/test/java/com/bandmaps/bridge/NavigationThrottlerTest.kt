package com.bandmaps.bridge

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationThrottlerTest {

    private fun nav(arrow: String, distance: String, body: String) = ParsedNav(
        arrow = arrow,
        distance = distance,
        instruction = body,
        formattedTitle = "10 mnt",
        formattedBody = "$arrow  $distance\n$body"
    )

    @Test
    fun `suppresses identical notification within interval`() {
        val throttler = NavigationThrottler(minIntervalMs = 5000L)
        val first = nav("→", "200 m", "BELOK KANAN\nJl. Sudirman")

        assertTrue(throttler.shouldSend(first, nowMs = 1000L))
        assertFalse(throttler.shouldSend(first, nowMs = 3000L))
        assertFalse(throttler.shouldSend(first, nowMs = 7000L))
    }

    @Test
    fun `throttles rapid 1-meter distance updates in time interval mode`() {
        val throttler = NavigationThrottler(minIntervalMs = 5000L)

        assertTrue(throttler.shouldSend(nav("→", "200 m", "BELOK KANAN"), 1000L))
        assertFalse(throttler.shouldSend(nav("→", "190 m", "BELOK KANAN"), 2500L))
        assertFalse(throttler.shouldSend(nav("→", "180 m", "BELOK KANAN"), 4500L))
        assertTrue(throttler.shouldSend(nav("→", "150 m", "BELOK KANAN"), 6500L))
    }

    @Test
    fun `smart distance mode triggers only at milestone distances`() {
        val throttler = NavigationThrottler(minIntervalMs = 0L)

        assertTrue(throttler.shouldSend(nav("→", "900 m", "BELOK KANAN"), 1000L))
        assertFalse(throttler.shouldSend(nav("→", "800 m", "BELOK KANAN"), 4000L)) // same 1000m bucket
        assertTrue(throttler.shouldSend(nav("→", "500 m", "BELOK KANAN"), 8000L))  // 500m milestone
        assertFalse(throttler.shouldSend(nav("→", "450 m", "BELOK KANAN"), 11000L)) // still 500m bucket
        assertTrue(throttler.shouldSend(nav("→", "200 m", "BELOK KANAN"), 15000L)) // 200m milestone
        assertTrue(throttler.shouldSend(nav("→", "100 m", "BELOK KANAN"), 20000L)) // 100m milestone
        assertTrue(throttler.shouldSend(nav("→", "50 m", "BELOK KANAN"), 25000L))  // 50m milestone
    }

    @Test
    fun `sends immediately when turn arrow or street changes`() {
        val throttler = NavigationThrottler(minIntervalMs = 0L)

        assertTrue(throttler.shouldSend(nav("→", "200 m", "BELOK KANAN"), 1000L))
        assertTrue(throttler.shouldSend(nav("←", "100 m", "BELOK KIRI"), 1500L))
    }
}
