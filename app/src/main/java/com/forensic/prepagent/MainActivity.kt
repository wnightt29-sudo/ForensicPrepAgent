package com.forensic.prepagent

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import android.widget.*

class MainActivity : Activity() {
    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val scroll = ScrollView(this).apply { setBackgroundColor(Color.parseColor("#F5F7FA")) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 48, 40, 48)
        }

        val title = TextView(this).apply {
            text = "UFED & Oxygen Hazirlik Araci"
            textSize = 20f
            setTextColor(Color.parseColor("#1A202C"))
            setPadding(0, 0, 0, 24)
        }

        tvStatus = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#2D3748"))
            setBackgroundColor(Color.WHITE)
            setPadding(32, 32, 32, 32)
        }

        root.addView(title)
        root.addView(tvStatus)

        fun addBtn(label: String, colorHex: String, action: () -> Unit) {
            val btn = Button(this).apply {
                text = label
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor(colorHex))
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.setMargins(0, 24, 0, 0)
                layoutParams = lp
                setPadding(24, 32, 24, 32)
                setOnClickListener {
                    try { action() } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, "Hata: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                    refreshStatus()
                }
            }
            root.addView(btn)
        }

        addBtn("1. Korumayi Baslat (Uyanik Kal + Ayar Yedekle)", "#2B6CB0") {
            backupSettings()
            val svc = Intent(this, KeepAwakeGuardService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc) else startService(svc)
            Toast.makeText(this, "Koruma servisi baslatildi", Toast.LENGTH_SHORT).show()
        }

        addBtn("2. Tum Dosya ve Veri Izinlerini Ver", "#2F855A") {
            val perms = mutableListOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.READ_SMS,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
            if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.POST_NOTIFICATIONS)
            requestPermissions(perms.toTypedArray(), 101)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
                startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName")))
            }
        }

        addBtn("3. Pil Optimizasyonunu Kapat", "#D69E2E") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            }
        }

        addBtn("4. Durumu Yenile", "#4A5568") { }

        addBtn("5. Ayarlari Geri Yukle ve Uygulamayi Kaldir", "#C53030") {
            stopService(Intent(this, KeepAwakeGuardService::class.java))
            restoreSettings()
            startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")))
        }

        scroll.addView(root)
        setContentView(scroll)
        refreshStatus()
    }

    private fun backupSettings() {
        val prefs = getSharedPreferences("backup", Context.MODE_PRIVATE)
        if (!prefs.contains("saved")) {
            val stayOn = Settings.Global.getInt(contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 0)
            val timeout = Settings.System.getInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30000)
            prefs.edit().putBoolean("saved", true).putInt("stayOn", stayOn).putInt("timeout", timeout).apply()
        }
    }

    private fun restoreSettings() {
        val prefs = getSharedPreferences("backup", Context.MODE_PRIVATE)
        if (prefs.contains("saved")) {
            try {
                Settings.Global.putInt(contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, prefs.getInt("stayOn", 0))
                Settings.System.putInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, prefs.getInt("timeout", 30000))
            } catch (_: Exception) {}
        }
    }

    private fun refreshStatus() {
        val hasSecure = checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
        val stayOn = Settings.Global.getInt(contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 0)
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) pm.isIgnoringBatteryOptimizations(packageName) else true
        tvStatus.text = "Sistem Ayar Kilidi: ${if (hasSecure) "AKTIF" else "YETKI BEKLIYOR (ADB)"}\n" +
                "Uyanik Kal Modu: ${if (stayOn == 7) "ACIK" else "KAPALI"}\n" +
                "Pil Optimizasyonu: ${if (batteryOk) "DEVRE DISI (IYI)" else "KISITLI"}"
    }
}
