package com.forensic.prepagent

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.*
import android.provider.Settings

class KeepAwakeGuardService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var isRunning = false

    private val guardRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            try {
                Settings.Global.putInt(contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 7)
                Settings.System.putInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 1800000)
                Settings.Global.putInt(contentResolver, Settings.Global.ADB_ENABLED, 1)
            } catch (_: Exception) {}
            handler.postDelayed(this, 2000)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopGuard()
            return START_NOT_STICKY
        }
        startForegroundNotification()
        acquireWakeLock()
        isRunning = true
        handler.removeCallbacks(guardRunnable)
        handler.post(guardRunnable)
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val channelId = "forensic_guard_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "UFED Oxygen Koruma", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("UFED & Oxygen Koruma Aktif")
                .setContentText("Ekran ve USB kilidi devredisi birakildi.")
                .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("UFED & Oxygen Koruma Aktif")
                .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                .build()
        }
        startForeground(1001, notification)
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            wakeLock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "Forensic:Guard")
            wakeLock?.acquire(6 * 60 * 60 * 1000L)
        } catch (_: Exception) {}
    }

    private fun stopGuard() {
        isRunning = false
        handler.removeCallbacks(guardRunnable)
        try { if (wakeLock?.isHeld == true) wakeLock?.release() } catch (_: Exception) {}
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true)
        stopSelf()
    }

    override fun onDestroy() {
        stopGuard()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
