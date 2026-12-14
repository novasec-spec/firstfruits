package com.novasec.firstfruits.reminder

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
import com.novasec.firstfruits.R
import com.novasec.firstfruits.bible.Bible
import com.novasec.firstfruits.data.Store
import com.novasec.firstfruits.ui.MainActivity
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object Reminder {
    const val CHANNEL = "morning"

    fun createChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Morning reminder", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A gentle reminder to read and pray"
            }
        )
    }

    private fun pending(context: Context) = PendingIntent.getBroadcast(
        context, 1, Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun schedule(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        val s = Store.current
        am.cancel(pending(context))
        if (!s.reminderOn) return
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        var at = ZonedDateTime.of(LocalDate.now(zone), LocalTime.of(s.reminderHour, s.reminderMinute), zone)
        if (!at.isAfter(now)) at = at.plusDays(1)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), pending(context))
    }

    fun show(context: Context) {
        Store.init(context)
        val s = Store.ensureToday()
        if (s.dayComplete || !s.onboarded) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        Bible.load(context)
        val ref = Bible.verseOfDay(s.todayDate())
        val open = PendingIntent.getActivity(
            context, 2,
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, "read"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_sun)
            .setContentTitle("Good morning. Your first fruits are waiting")
            .setContentText("${Bible.verse(ref)} ($ref)")
            .setStyle(NotificationCompat.BigTextStyle().bigText("${Bible.verse(ref)}\n$ref"))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(7, n) }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Store.init(context.applicationContext)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> Reminder.schedule(context)
            else -> {
                Reminder.show(context)
                Reminder.schedule(context)
            }
        }
    }
}
