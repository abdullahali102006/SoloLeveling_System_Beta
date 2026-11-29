package com.hunter.system.system

import android.Manifest
import android.annotation.SuppressLint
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
import com.hunter.system.MainActivity
import com.hunter.system.R

object NotificationHelper {

    const val CHANNEL_WARNING = "system_warning"
    const val CHANNEL_PENALTY = "system_penalty"

    private const val ID_WARNING = 2200
    private const val ID_PENALTY = 6660

    private const val COLOR_VIOLET = 0xFFA855F7.toInt()
    private const val COLOR_CRIMSON = 0xFFFF1E42.toInt()

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val warning = NotificationChannel(
            CHANNEL_WARNING,
            "Daily Quest Warnings",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "10:00 PM reminder when daily quests are still incomplete"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 250, 120, 250)
        }
        val penalty = NotificationChannel(
            CHANNEL_PENALTY,
            "Penalty Zone Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when the Penalty Zone is activated"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
        }
        manager.createNotificationChannels(listOf(warning, penalty))
    }

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun canNotify(context: Context): Boolean =
        hasPermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun showWarning(context: Context, incompleteCount: Int) {
        val body = "$incompleteCount daily quest" + (if (incompleteCount == 1) " remains" else "s remain") +
            " incomplete. Clear them before midnight or the Penalty Zone activates."
        notify(
            context = context,
            id = ID_WARNING,
            channel = CHANNEL_WARNING,
            title = "[! SYSTEM WARNING: 2 HOURS REMAINING TO COMPLETE DAILY QUESTS !]",
            text = body,
            color = COLOR_VIOLET
        )
    }

    fun showPenalty(context: Context, taskTitle: String) {
        notify(
            context = context,
            id = ID_PENALTY,
            channel = CHANNEL_PENALTY,
            title = "[! PENALTY ZONE ACTIVE !]",
            text = "Daily quests were not cleared. Mandatory penalty quest assigned: $taskTitle. " +
                "Normal quests are locked until it is completed.",
            color = COLOR_CRIMSON
        )
    }

    @SuppressLint("MissingPermission")
    private fun notify(context: Context, id: Int, channel: String, title: String, text: String, color: Int) {
        if (!canNotify(context)) return
        createChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_system)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setColor(color)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            // Permission revoked between the check and the call; nothing else to do.
        }
    }
}
