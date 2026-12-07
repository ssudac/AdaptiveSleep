package com.example.adaptivesleep.service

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
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.adaptivesleep.audio.DspSynthesizer
import com.example.adaptivesleep.data.model.AudioSynthesisParams

/**
 * Foreground Service guaranteeing uninterrupted real-time DSP audio synthesis and entrainment
 * overnight, even when the screen is turned off or when other apps are active.
 */
class SleepAudioService : Service() {

    private val tag = "SleepAudioService"
    private var wakeLock: PowerManager.WakeLock? = null

    companion object {
        const val CHANNEL_ID = "sleep_aid_playback_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.adaptivesleep.action.START"
        const val ACTION_STOP = "com.example.adaptivesleep.action.STOP"

        // Single shared high-priority DSP synthesizer
        val dspSynthesizer = DspSynthesizer()

        var isServiceRunning = false
            private set

        fun startService(context: Context) {
            val intent = Intent(context, SleepAudioService::class.java).apply {
                action = ACTION_START
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e("SleepAudioService", "Failed to startForegroundService", e)
                // Fallback: start direct synthesis if foreground start encounters restriction
                dspSynthesizer.start()
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, SleepAudioService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                Log.e("SleepAudioService", "Failed to stopService", e)
                dspSynthesizer.stop()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AdaptiveSleep:AudioWakeLock").apply {
            setReferenceCounted(false)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPlaybackAndService()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                startPlaybackAndForeground()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startPlaybackAndForeground() {
        if (!isServiceRunning) {
            isServiceRunning = true
            wakeLock?.acquire(8 * 3600 * 1000L) // Up to 8 hours overnight lock
            dspSynthesizer.start()
        }

        val notification = buildNotification(
            title = "AdaptiveSleep • Audio Stream Active",
            contentText = "Brainwave entrainment running continuously in background"
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(tag, "startForeground error", e)
        }
        Log.d(tag, "SleepAudioService started foreground with wake lock")
    }

    private fun stopPlaybackAndService() {
        isServiceRunning = false
        try {
            dspSynthesizer.stop()
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            Log.e(tag, "Error releasing wake lock or stopping DSP", e)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        Log.d(tag, "SleepAudioService stopped foreground and released wake lock")
    }

    override fun onDestroy() {
        stopPlaybackAndService()
        super.onDestroy()
    }

    private fun buildNotification(title: String, contentText: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, SleepAudioService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(contentText)
            .setContentIntent(openAppPendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_pause, "Stop Session", stopPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Sleep Aid Background Audio",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps adaptive brainwave audio running continuously when the screen is off"
                setShowBadge(false)
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}
