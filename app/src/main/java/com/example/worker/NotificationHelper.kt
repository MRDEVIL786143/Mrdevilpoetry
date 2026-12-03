package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_DAILY = "daily_poetry_channel"
    const val CHANNEL_SYNC = "poetry_sync_channel"
    const val CHANNEL_FILL_LIBRARY = "fill_library_channel"
    const val EXTRA_POEM_ID = "extra_poem_id"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val dailyChannel = NotificationChannel(
                CHANNEL_DAILY,
                "Poetry of the Day",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily curated Urdu poetry notification at your chosen time."
            }
            val syncChannel = NotificationChannel(
                CHANNEL_SYNC,
                "Library Updates",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifies when new poetry entries are synced."
            }
            val fillChannel = NotificationChannel(
                CHANNEL_FILL_LIBRARY,
                "AI Library Generation",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Progress notifications while generating shayari in the background."
            }
            manager.createNotificationChannel(dailyChannel)
            manager.createNotificationChannel(syncChannel)
            manager.createNotificationChannel(fillChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showDailyPoetryNotification(
        context: Context,
        poemId: String,
        category: String,
        previewText: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_POEM_ID, poemId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            poemId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Poetry of the Day • $category")
            .setContentText(previewText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(previewText))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(1001, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; ignore safely
        }
    }

    fun showNewPoetrySyncedNotification(context: Context, addedCount: Int) {
        if (addedCount <= 0 || !hasNotificationPermission(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2002,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val label = if (addedCount == 1) "1 new poem added to your archive." else "$addedCount new poems added to your archive."
        val notification = NotificationCompat.Builder(context, CHANNEL_SYNC)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("New poetry added")
            .setContentText(label)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(2002, notification)
        } catch (_: SecurityException) {
            // Ignore safely
        }
    }
}
