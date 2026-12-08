package com.example.notifications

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
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object NotificationHelper {

    const val CHANNEL_REMINDERS = "growth_team_reminders"
    const val CHANNEL_STUDY_TIMER = "study_focus_alerts"

    private const val PREFS_NAME = "growth_notifications_prefs"
    private const val KEY_DAILY_ENABLED = "daily_enabled"
    private const val KEY_DAILY_HOUR = "daily_hour"
    private const val KEY_DAILY_MINUTE = "daily_minute"
    private const val KEY_DAILY_MESSAGE = "daily_message"

    const val EXTRA_TITLE = "extra_notif_title"
    const val EXTRA_BODY = "extra_notif_body"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    private const val DAILY_REMINDER_REQ_CODE = 4001

    data class DailyReminderConfig(
        val enabled: Boolean,
        val hour: Int,
        val minute: Int,
        val message: String
    )

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Growth & Study Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily check-ins and motivation from your Meri Growth Team"
            }

            val timerChannel = NotificationChannel(
                CHANNEL_STUDY_TIMER,
                "Study Focus Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when your 25-minute Pomodoro study session completes"
            }

            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(timerChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showNotification(
        context: Context,
        title: String,
        body: String,
        channelId: String = CHANNEL_REMINDERS,
        notificationId: Int = (System.currentTimeMillis() % 100_000).toInt()
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_growth_emblem)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun getDailyReminderConfig(context: Context): DailyReminderConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return DailyReminderConfig(
            enabled = prefs.getBoolean(KEY_DAILY_ENABLED, false),
            hour = prefs.getInt(KEY_DAILY_HOUR, 9),
            minute = prefs.getInt(KEY_DAILY_MINUTE, 0),
            message = prefs.getString(
                KEY_DAILY_MESSAGE,
                "Ali & Ustad: Boss! Aaj ke top 3 kaam aur 25 min study block shuru karne ka waqt ho gaya."
            ).orEmpty()
        )
    }

    fun scheduleDailyReminder(
        context: Context,
        hour: Int,
        minute: Int,
        message: String
    ) {
        ensureChannels(context)
        val safeHour = hour.coerceIn(0, 23)
        val safeMin = minute.coerceIn(0, 59)

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_DAILY_ENABLED, true)
            .putInt(KEY_DAILY_HOUR, safeHour)
            .putInt(KEY_DAILY_MINUTE, safeMin)
            .putString(KEY_DAILY_MESSAGE, message)
            .apply()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, GrowthReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, "Meri Growth Team • Daily Check-In")
            putExtra(EXTRA_BODY, message)
            putExtra(EXTRA_NOTIF_ID, DAILY_REMINDER_REQ_CODE)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            DAILY_REMINDER_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMin)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }

    fun cancelDailyReminder(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_DAILY_ENABLED, false)
            .apply()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, GrowthReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            DAILY_REMINDER_REQ_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }
}

class GrowthReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE)
            ?: "Meri Growth Team • Reminder"
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY)
            ?: "Boss! Aaj ka plan aur study target check karein."
        val id = intent.getIntExtra(NotificationHelper.EXTRA_NOTIF_ID, 4001)
        NotificationHelper.showNotification(
            context = context,
            title = title,
            body = body,
            channelId = NotificationHelper.CHANNEL_REMINDERS,
            notificationId = id
        )
    }
}
