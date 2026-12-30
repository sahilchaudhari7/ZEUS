package com.zeus.tracker.reminders

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.zeus.tracker.MainActivity
import com.zeus.tracker.R
import com.zeus.tracker.data.ZeusStore

class JournalReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Intent.ACTION_BOOT_COMPLETED == intent.action) {
            val data = runCatching { ZeusStore(context).load() }.getOrNull() ?: return
            if (data.journalReminderEnabled) {
                reschedule(context, data.journalReminderHour, data.journalReminderMinute)
            }
            return
        }

        if (JournalReminderScheduler.ACTION_REMIND != intent.action) return

        if (!JournalReminderScheduler.canPostNotifications(context)) {
            Log.w(TAG, "Journal reminder skipped: notifications are unavailable")
            return
        }

        JournalReminderScheduler.createChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, JournalReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_zeus_notification)
            .setContentTitle("ZEUS · Journal")
            .setContentText("Take a moment to write today's entry.")
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }.onFailure { error ->
            Log.e(TAG, "Could not post the journal reminder notification", error)
        }

        // setAndAllowWhileIdle is one-shot; schedule the next day's reminder.
        val data = runCatching { ZeusStore(context).load() }.getOrNull() ?: return
        if (data.journalReminderEnabled) {
            reschedule(context, data.journalReminderHour, data.journalReminderMinute)
        }
    }

    /** Receiver has no UI when the app is closed, so failures are logged rather than silently ignored. */
    private fun reschedule(context: Context, hour: Int, minute: Int) {
        runCatching { JournalReminderScheduler.schedule(context, hour, minute) }
            .onFailure { error -> Log.e(TAG, "Could not reschedule the daily journal reminder", error) }
    }

    companion object {
        private const val TAG = "ZeusReminder"
        private const val NOTIFICATION_ID = 4101
    }
}
