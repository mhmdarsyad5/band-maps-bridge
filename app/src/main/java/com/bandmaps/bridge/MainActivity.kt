package com.bandmaps.bridge

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import com.bandmaps.bridge.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var debugVisible = false

    private val postNotifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshStatus() }

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        runOnUiThread { refreshPreviewAndLog() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        BandNotifier.ensureChannel(this)
        setupControls()
    }

    override fun onResume() {
        super.onResume()
        BridgePrefs.prefs(this).registerOnSharedPreferenceChangeListener(prefsListener)
        refreshStatus()
        refreshPreviewAndLog()
    }

    override fun onPause() {
        super.onPause()
        BridgePrefs.prefs(this).unregisterOnSharedPreferenceChangeListener(prefsListener)
    }

    private fun setupControls() {
        binding.switchEnable.isChecked = BridgePrefs.isEnabled(this)
        binding.switchEnable.setOnCheckedChangeListener { _, isChecked ->
            BridgePrefs.setEnabled(this, isChecked)
        }

        when (BridgePrefs.getThrottleSeconds(this)) {
            5 -> binding.chip5s.isChecked = true
            10 -> binding.chip10s.isChecked = true
            else -> binding.chipSmart.isChecked = true
        }

        binding.chipGroupInterval.setOnCheckedStateChangeListener { _, checkedIds ->
            val seconds = when (checkedIds.firstOrNull()) {
                R.id.chip5s -> 5
                R.id.chip10s -> 10
                else -> 0
            }
            BridgePrefs.setThrottleSeconds(this, seconds)
        }

        binding.btnListenerAccess.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        binding.btnPostNotif.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        @SuppressLint("BatteryLife")
        binding.btnBatteryOpt.setOnClickListener {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }

        binding.btnTestSend.setOnClickListener {
            if (!BandNotifier.hasPostPermission(this)) {
                Toast.makeText(this, "Aktifkan izin Notifikasi HP dulu", Toast.LENGTH_SHORT).show()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                return@setOnClickListener
            }

            val testTitle = "12 mnt (4,5 km)"
            val testBody = "←  210 m\nBELOK KIRI\nJl. Dokter Cipto"
            val sent = BandNotifier.sendToBand(this, testTitle, testBody)
            if (sent) {
                BridgePrefs.saveLastPreview(this, testTitle, testBody)
                Toast.makeText(this, "Notifikasi tes dikirim ke Band 11", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnToggleDebug.setOnClickListener {
            debugVisible = !debugVisible
            binding.tvDebugLog.visibility = if (debugVisible) View.VISIBLE else View.GONE
        }
    }

    private fun refreshStatus() {
        val hasListener = NotificationManagerCompat.getEnabledListenerPackages(this)
            .contains(packageName)
        val hasPost = BandNotifier.hasPostPermission(this)
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        val isBatteryUnrestricted = powerManager.isIgnoringBatteryOptimizations(packageName)

        binding.btnPostNotif.visibility = if (hasPost) View.GONE else View.VISIBLE
        binding.btnBatteryOpt.visibility = if (isBatteryUnrestricted) View.GONE else View.VISIBLE

        binding.tvPermissionStatus.text = when {
            hasListener && hasPost && isBatteryUnrestricted ->
                "✓ Siap dipakai: Akses notifikasi & baterai optimal"
            hasListener && hasPost ->
                "✓ Akses aktif (disarankan matikan pembatasan baterai)"
            !hasListener -> "⚠ Belum aktif: Izinkan 'Band Maps Listener' di Akses Notifikasi"
            else -> "⚠ Izinkan notifikasi HP agar bisa diteruskan ke Band 11"
        }
    }

    private fun refreshPreviewAndLog() {
        val title = BridgePrefs.getLastTitle(this)
        val body = BridgePrefs.getLastBody(this)
        if (title.isNotBlank() || body.isNotBlank()) {
            binding.tvPreviewTitle.text = title
            binding.tvPreviewBody.text = body
        } else {
            binding.tvPreviewTitle.text = "12 mnt (4,5 km)"
            binding.tvPreviewBody.text = "←  210 m\nBELOK KIRI\nJl. Dokter Cipto"
        }

        val raw = BridgePrefs.getLastRawLog(this)
        binding.tvDebugLog.text = raw.ifBlank { "Belum ada notifikasi Google Maps yang tertangkap." }
    }
}
