package com.zeus.tracker.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.zeus.tracker.data.ZeusLogic

/** Schedules the local daily journal reminder with inexact Android alarms (no special permission required). */
object JournalReminderScheduler {
    internal const val CHANNEL_ID = "zeus_journal_reminder"
    const val ACTION_REMIND = "com.zeus.tracker.JOURNAL_REMINDER"
    private const val REQUEST_CODE = 1001

    /** True when the app can post local notifications on this device (permission + app-level setting). */
    fun canPostNotifications(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    /** Propagates AlarmManager/notification failures to the caller instead of swallowing them. */
    fun schedule(context: Context, hour: Int, minute: Int) {
        val triggerAt = ZeusLogic.nextReminderTime(hour, minute, System.currentTimeMillis())
        createChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent(context))
    }

    /** Propagates cancellation failures to the caller instead of swallowing them. */
    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, JournalReminderReceiver::class.java).setAction(ACTION_REMIND)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Journal reminder",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Daily local reminder to write in your ZEUS journal"
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }
}
