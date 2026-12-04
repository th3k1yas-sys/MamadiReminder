package com.mamadi.reminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

object Notifier {
    const val CH_REMIND = "remind"
    const val CH_ALARM = "alarm"
    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    fun ensureChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_REMIND, "یادآوری‌ها", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "اعلان یادآوری کارها"
                enableVibration(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_ALARM, "آلارم", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "آلارم‌های تمام‌صفحه"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
    }

    fun show(ctx: Context, r: Reminder) {
        ensureChannels(ctx)
        val open = PendingIntent.getActivity(ctx, r.id.toInt(), Intent(ctx, MainActivity::class.java), FLAGS)
        val snooze = PendingIntent.getBroadcast(
            ctx, r.id.toInt(),
            Intent(ctx, ActionReceiver::class.java)
                .setAction(Scheduler.ACTION_SNOOZE)
                .putExtra(Scheduler.EXTRA_ID, r.id),
            FLAGS
        )
        val text = r.note.ifBlank { "زمان یادآوری فرا رسیده است" }
        val n = NotificationCompat.Builder(ctx, CH_REMIND)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(r.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(0, "۱۰ دقیقه بعد", snooze)
            .build()
        ctx.getSystemService(NotificationManager::class.java).notify(r.id.toInt(), n)
    }

    fun alarmNotification(ctx: Context, r: Reminder): Notification {
        ensureChannels(ctx)
        val full = PendingIntent.getActivity(
            ctx, r.id.toInt(),
            Intent(ctx, AlarmActivity::class.java)
                .putExtra(Scheduler.EXTRA_ID, r.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            FLAGS
        )
        val stop = PendingIntent.getService(
            ctx, r.id.toInt(),
            Intent(ctx, AlarmService::class.java).setAction(AlarmService.ACTION_STOP),
            FLAGS
        )
        val snooze = PendingIntent.getService(
            ctx, r.id.toInt(),
            Intent(ctx, AlarmService::class.java)
                .setAction(AlarmService.ACTION_SNOOZE)
                .putExtra(Scheduler.EXTRA_ID, r.id),
            FLAGS
        )
        val text = r.note.ifBlank { "زمان آلارم فرا رسیده است" }
        return NotificationCompat.Builder(ctx, CH_ALARM)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(r.title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
            .addAction(0, "۱۰ دقیقه بعد", snooze)
            .addAction(0, "توقف", stop)
            .build()
    }
}
