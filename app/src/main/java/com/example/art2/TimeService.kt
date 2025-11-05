package com.example.art2

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.Action

class TimeService : Service() {

    companion object {
        const val NOTIFICATION_ID = 1
        const val CHANNEL_ID = "TimerChannel"
        const val ACTION_FINISH = "ACTION_FINISH"
    }

    private lateinit var notificationManager: NotificationManager

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val timeLeft = intent?.getLongExtra("timeLeft", 25 * 60 * 1000L) ?: 25 * 60 * 1000L
        startForeground(NOTIFICATION_ID, createNotification(timeLeft))
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.app_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Таймер в фоне"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(timeLeft: Long): Notification {
        val minutes = (timeLeft / 1000) / 60
        val seconds = (timeLeft / 1000) % 60
        val timeText = String.format("%02d:%02d", minutes, seconds)

        // Создаём Intent для кнопки "Завершить"
        val finishIntent = Intent(this, TimeService::class.java).apply {
            action = ACTION_FINISH
        }
        val pendingIntent = PendingIntent.getService(
            this,
            0,
            finishIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.timer_finished))
            .setSubText(timeText)
            .setSmallIcon(R.drawable.ic_add) // ← Используем ic_add (у вас точно есть)
            // .setSmallIcon(R.drawable.ic_timer) // ← Раскомментируйте, когда добавите ic_timer
            .setOngoing(true)
            .addAction(
                R.drawable.ic_stop, // ← Если у вас нет ic_stop, замените на R.drawable.ic_add или 0
                getString(R.string.finish_session),
                pendingIntent
            )
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Здесь можно отправить broadcast в MainActivity, чтобы остановить таймер
    }
}