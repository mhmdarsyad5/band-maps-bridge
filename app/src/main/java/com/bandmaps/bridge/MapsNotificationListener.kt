package com.bandmaps.bridge

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MapsNotificationListener : NotificationListenerService() {

    private val mapsPackages = setOf(
        "com.google.android.apps.maps",
        "com.google.android.apps.mapslite"
    )

    private val throttler = NavigationThrottler()

    override fun onListenerConnected() {
        super.onListenerConnected()
        BandNotifier.ensureChannel(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName !in mapsPackages) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()

        val rawLog = buildString {
            appendLine("pkg: ${sbn.packageName}")
            appendLine("title: ${title ?: "-"}")
            appendLine("text: ${text ?: "-"}")
            if (!bigText.isNullOrBlank()) appendLine("bigText: $bigText")
            if (!subText.isNullOrBlank()) appendLine("subText: $subText")
        }.trim()
        BridgePrefs.saveLastRawLog(this, rawLog)

        if (!BridgePrefs.isEnabled(this)) return

        val parsed = MapsNotificationParser.parse(title, text, bigText, subText) ?: return
        throttler.setIntervalMs(BridgePrefs.getThrottleSeconds(this) * 1000L)

        if (!throttler.shouldSend(parsed, System.currentTimeMillis())) return

        val sent = BandNotifier.sendToBand(
            context = this,
            title = parsed.formattedTitle,
            body = parsed.formattedBody
        )
        if (sent) {
            BridgePrefs.saveLastPreview(this, parsed.formattedTitle, parsed.formattedBody)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn != null && sbn.packageName in mapsPackages) {
            throttler.reset()
            BandNotifier.clearAll(this)
        }
    }
}
