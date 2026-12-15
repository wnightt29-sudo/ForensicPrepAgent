package com.forensic.prepagent
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.os.*
import android.provider.Settings
import androidx.core.app.NotificationCompat
class KeepAwakeGuardService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var isRunning = false
    private val guardRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            try {
                if (Settings.Global.getInt(contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 0) != 7)
                    Settings.Global.putInt(contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 7)
                if (Settings.System.getInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30000) < 1800000)
                    Settings.System.putInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 1800000)
            } catch (_: SecurityException) {}
            handler.postDelayed(this, 2000L)
        }
    }
    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences("original_device_state", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("has_backup", false)) {
            prefs.edit().putInt("orig_stay", Settings.Global.getInt(contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 0))
                .putInt("orig_time", Settings.System.getInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30000))
                .putBoolean("has_backup", true).apply()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(NotificationChannel("fg_ch", "Koruma", NotificationManager.IMPORTANCE_LOW))
        }
        val notif = NotificationCompat.Builder(this, "fg_ch").setContentTitle("UFED & Oxygen Koruma Aktif").setContentText("Ekran uyanik tutuluyor...").setSmallIcon(android.R.drawable.ic_lock_idle_lock).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(101, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(101, notif)
        @Suppress("DEPRECATION")
        wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "Prep::Lock").apply { acquire(6*3600*1000L) }
        isRunning = true; handler.post(guardRunnable)
    }
    override fun onDestroy() { isRunning = false; handler.removeCallbacks(guardRunnable); if (wakeLock?.isHeld == true) wakeLock?.release(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
