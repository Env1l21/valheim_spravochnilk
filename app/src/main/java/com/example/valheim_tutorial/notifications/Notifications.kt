package com.example.valheim_tutorial.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.valheim_tutorial.MainActivity
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.GuideRepository
import com.example.valheim_tutorial.data.ServiceLocator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

/** Local notifications: note reminders and the daily "page of the day". */
object Notifications {
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_DAILY = "daily"
    const val EXTRA_NOTE_ID = "noteId"
    const val EXTRA_ENTRY_ID = "entryId"
    private const val DAILY_REQUEST = 100_000

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_REMINDERS, "Напоминания из заметок", NotificationManager.IMPORTANCE_HIGH)
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_DAILY, "Статья дня", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    // ---------- note reminders ----------

    fun scheduleNoteReminder(context: Context, noteId: Long, title: String, at: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, reminderIntent(context, noteId, title))
    }

    fun cancelNoteReminder(context: Context, noteId: Long) {
        context.getSystemService(AlarmManager::class.java).cancel(reminderIntent(context, noteId, ""))
    }

    private fun reminderIntent(context: Context, noteId: Long, title: String): PendingIntent =
        PendingIntent.getBroadcast(
            context, noteId.toInt(),
            Intent(context, ReminderReceiver::class.java)
                .putExtra(EXTRA_NOTE_ID, noteId).putExtra("title", title),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    // ---------- daily page ----------

    /** Fires every day around 10:00. */
    fun scheduleDaily(context: Context) {
        val first = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis
        context.getSystemService(AlarmManager::class.java)
            .setInexactRepeating(AlarmManager.RTC_WAKEUP, first, AlarmManager.INTERVAL_DAY, dailyIntent(context))
    }

    fun cancelDaily(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(dailyIntent(context))
    }

    private fun dailyIntent(context: Context) = PendingIntent.getBroadcast(
        context, DAILY_REQUEST, Intent(context, DailyPageReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // ---------- showing ----------

    fun show(context: Context, id: Int, channel: String, title: String, text: String, openIntent: Intent) {
        if (!canNotify(context)) return
        val tap = PendingIntent.getActivity(
            context, id, openIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(tap)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) {
            // permission revoked between check and notify
        }
    }
}

/** Shows the reminder of a note. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getLongExtra(Notifications.EXTRA_NOTE_ID, -1)
        val title = intent.getStringExtra("title").orEmpty()
        Notifications.show(
            context, noteId.toInt(), Notifications.CHANNEL_REMINDERS,
            "Напоминание", title.ifBlank { "Заметка" },
            Intent(context, MainActivity::class.java).putExtra(Notifications.EXTRA_NOTE_ID, noteId)
        )
    }
}

/** Picks a random article and suggests reading it. */
class DailyPageReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val entry = GuideRepository.getRandom(context) ?: return
        Notifications.show(
            context, 1, Notifications.CHANNEL_DAILY,
            "Статья дня: ${entry.name}", entry.summary,
            Intent(context, MainActivity::class.java).putExtra(Notifications.EXTRA_ENTRY_ID, entry.id)
        )
    }
}

/** Alarms are cleared on reboot: restore reminders and the daily notification. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (com.example.valheim_tutorial.data.SettingsStore.dailyPage(context)) Notifications.scheduleDaily(context)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ServiceLocator.notesRepository(context).futureReminders(System.currentTimeMillis()).forEach {
                    Notifications.scheduleNoteReminder(context, it.id, it.title, it.remindAt!!)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
