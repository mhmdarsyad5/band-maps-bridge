package com.bandmaps.bridge

import android.content.Context
import android.content.SharedPreferences

object BridgePrefs {
    private const val PREFS_NAME = "band_maps_bridge_prefs"
    const val KEY_ENABLED = "enabled"
    const val KEY_THROTTLE_SECONDS = "throttle_seconds" // 0 = Smart Distance
    const val KEY_LAST_TITLE = "last_title"
    const val KEY_LAST_BODY = "last_body"
    const val KEY_LAST_RAW_LOG = "last_raw_log"

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getThrottleSeconds(context: Context): Int =
        prefs(context).getInt(KEY_THROTTLE_SECONDS, 0)

    fun setThrottleSeconds(context: Context, seconds: Int) {
        prefs(context).edit().putInt(KEY_THROTTLE_SECONDS, seconds.coerceIn(0, 30)).apply()
    }

    fun saveLastPreview(context: Context, title: String, body: String) {
        prefs(context).edit()
            .putString(KEY_LAST_TITLE, title)
            .putString(KEY_LAST_BODY, body)
            .apply()
    }

    fun getLastTitle(context: Context): String =
        prefs(context).getString(KEY_LAST_TITLE, "") ?: ""

    fun getLastBody(context: Context): String =
        prefs(context).getString(KEY_LAST_BODY, "") ?: ""

    fun saveLastRawLog(context: Context, log: String) {
        prefs(context).edit().putString(KEY_LAST_RAW_LOG, log).apply()
    }

    fun getLastRawLog(context: Context): String =
        prefs(context).getString(KEY_LAST_RAW_LOG, "") ?: ""
}
