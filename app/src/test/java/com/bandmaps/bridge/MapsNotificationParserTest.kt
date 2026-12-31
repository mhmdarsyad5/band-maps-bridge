package com.bandmaps.bridge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MapsNotificationParserTest {

    @Test
    fun `parses Indonesian right turn in Option A layout with ETA title`() {
        val result = MapsNotificationParser.parse(
            title = "200 m • Belok kanan ke Jalan Sudirman",
            text = "Menuju Jl. Thamrin",
            bigText = null,
            subText = "12 mnt (4,5 km)"
        )

        assertNotNull(result)
        assertEquals("→", result!!.arrow)
        assertEquals("200 m", result.distance)
        assertEquals("12 mnt (4,5 km)", result.formattedTitle)
        assertEquals("→  200 m\nBELOK KANAN\nJl. Sudirman", result.formattedBody)
    }

    @Test
    fun `parses English left turn with fallback title when subText is null`() {
        val result = MapsNotificationParser.parse(
            title = "1.2 km",
            text = "Turn left onto Main St",
            bigText = null,
            subText = null
        )

        assertNotNull(result)
        assertEquals("←", result!!.arrow)
        assertEquals("1.2 km", result.distance)
        assertEquals("Google Maps", result.formattedTitle)
        assertEquals("←  1.2 km\nTURN LEFT\nMain St", result.formattedBody)
    }

    @Test
    fun `parses U-turn and roundabout in Indonesian and English`() {
        val uturn = MapsNotificationParser.parse(
            title = "50 m",
            text = "Putar balik di Jl. Asia Afrika",
            bigText = null,
            subText = null
        )
        assertNotNull(uturn)
        assertEquals("↺", uturn!!.arrow)

        val roundabout = MapsNotificationParser.parse(
            title = "300 m",
            text = "Di bundaran, ambil jalan keluar ke-2",
            bigText = null,
            subText = null
        )
        assertNotNull(roundabout)
        assertEquals("↺", roundabout!!.arrow)
    }

    @Test
    fun `parses slight turns and straight ahead`() {
        val slightRight = MapsNotificationParser.parse(
            title = "150 m",
            text = "Belok sedikit ke kanan menuju Jl. Gatot Subroto",
            bigText = null,
            subText = null
        )
        assertEquals("↗", slightRight!!.arrow)

        val slightLeft = MapsNotificationParser.parse(
            title = "100 m",
            text = "Keep left onto Highway 1",
            bigText = null,
            subText = null
        )
        assertEquals("↖", slightLeft!!.arrow)

        val straight = MapsNotificationParser.parse(
            title = "500 m",
            text = "Jalan terus di Jl. Merdeka",
            bigText = null,
            subText = null
        )
        assertEquals("↑", straight!!.arrow)
    }

    @Test
    fun `ignores non-navigation Google Maps notifications`() {
        assertNull(
            MapsNotificationParser.parse(
                title = "Download peta offline?",
                text = "Simpan area Jakarta untuk digunakan tanpa internet",
                bigText = null,
                subText = null
            )
        )
        assertNull(
            MapsNotificationParser.parse(
                title = "Rate Warung Mbah",
                text = "Share your photos and review",
                bigText = null,
                subText = null
            )
        )
        assertNull(
            MapsNotificationParser.parse(
                title = null,
                text = null,
                bigText = null,
                subText = null
            )
        )
    }

    @Test
    fun `parses arrival notification`() {
        val arrived = MapsNotificationParser.parse(
            title = "Anda telah tiba",
            text = "Tujuan Anda berada di sebelah kanan",
            bigText = null,
            subText = null
        )
        assertNotNull(arrived)
        assertEquals("★", arrived!!.arrow)
    }
}
