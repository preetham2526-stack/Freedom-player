package com.freedom.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.network.fcast.FCastReceiverManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val CHANNEL_ID = "freedom_fcast_receiver_channel"
private const val NOTIFICATION_ID = 2049
private const val ACTION_START = "com.freedom.player.FCAST_RECEIVER_START"
private const val ACTION_STOP = "com.freedom.player.FCAST_RECEIVER_STOP"

/**
 * Lightweight Foreground Service allowing FreedomPlayer to receive incoming FCast
 * video streams continuously in the background when "Listen in background" is enabled.
 */
class FCastReceiverService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                isStartRequested = false
                isServiceRunning = false
                FCastReceiverManager.getInstance(applicationContext).stopListening()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                CoroutineScope(Dispatchers.IO).launch {
                    val store = MediaLibraryStore.getInstance(applicationContext)
                    val cur = store.getAppSettings()
                    if (cur.fcastReceiverEnabled || cur.fcastReceiverBackground) {
                        store.setAppSettings(cur.copy(fcastReceiverEnabled = false, fcastReceiverBackground = false))
                    }
                }
                return START_NOT_STICKY
            }
            else -> {
                isStartRequested = false
                isServiceRunning = true
                val notification = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                CoroutineScope(Dispatchers.IO).launch {
                    val cur = MediaLibraryStore.getInstance(applicationContext).getAppSettings()
                    if (!cur.fcastReceiverEnabled || cur.privacyMode || !NetworkPrivacyGate.isAllowed()) {
                        isServiceRunning = false
                        FCastReceiverManager.getInstance(applicationContext).stopListening()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        val customName = cur.fcastDeviceName.ifBlank { null }
                        FCastReceiverManager.getInstance(applicationContext).startListening(customName)
                    }
                }
                return START_STICKY
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // User swiped FreedomPlayer away from Recent Apps list — clean teardown
        isStartRequested = false
        isServiceRunning = false
        FCastReceiverManager.getInstance(applicationContext).stopListening()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "FCast Receiver",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows when FreedomPlayer is actively listening for incoming cast connections"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FCastReceiverService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FCast Receiver Active")
            .setContentText("Ready to receive cast on Wi-Fi")
            .setSmallIcon(android.R.drawable.ic_menu_upload)
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Turn Off", stopPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        isStartRequested = false
        isServiceRunning = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isServiceRunning: Boolean = false
            private set

        @Volatile
        private var isStartRequested: Boolean = false

        fun start(context: Context) {
            isStartRequested = true
            val intent = Intent(context, FCastReceiverService::class.java).apply {
                action = ACTION_START
            }
            val result = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
            if (result.isFailure) {
                isStartRequested = false
            }
        }

        fun stop(context: Context) {
            if (!isServiceRunning && !isStartRequested) {
                return
            }
            isStartRequested = false
            val intent = Intent(context, FCastReceiverService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching {
                context.startService(intent)
            }
        }
    }
}
