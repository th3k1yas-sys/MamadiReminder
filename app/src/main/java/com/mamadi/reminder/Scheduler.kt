package com.mamadi.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.Instant
import java.time.ZoneId

object Scheduler {
    const val EXTRA_ID = "id"
    const val EXTRA_SNOOZED = "snoozed"
    const val ACTION_SNOOZE = "com.mamadi.reminder.SNOOZE"

    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun mainPi(ctx: Context, id: Long): PendingIntent {
        val i = Intent(ctx, AlarmReceiver::class.java).putExtra(EXTRA_ID, id)
        return PendingIntent.getBroadcast(ctx, id.toInt(), i, FLAGS)
    }

    private fun snoozePi(ctx: Context, id: Long): PendingIntent {
        val i = Intent(ctx, AlarmReceiver::class.java)
            .setAction(ACTION_SNOOZE)
            .putExtra(EXTRA_ID, id)
            .putExtra(EXTRA_SNOOZED, true)
        return PendingIntent.getBroadcast(ctx, id.toInt(), i, FLAGS)
    }

    private fun showPi(ctx: Context): PendingIntent =
        PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), FLAGS)

    fun schedule(ctx: Context, r: Reminder) {
        if (!r.enabled) {
            cancel(ctx, r.id)
            return
        }
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.setAlarmClock(AlarmManager.AlarmClockInfo(r.time, showPi(ctx)), mainPi(ctx, r.id))
    }

    fun cancel(ctx: Context, id: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(mainPi(ctx, id))
        am.cancel(snoozePi(ctx, id))
    }

    fun snooze(ctx: Context, id: Long, minutes: Int = 10) {
        val at = System.currentTimeMillis() + minutes * 60_000L
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.setAlarmClock(AlarmManager.AlarmClockInfo(at, showPi(ctx)), snoozePi(ctx, id))
    }

    fun nextTime(r: Reminder): Long {
        if (r.repeat == Repeat.NONE) return r.time
        var z = Instant.ofEpochMilli(r.time).atZone(ZoneId.systemDefault())
        val now = System.currentTimeMillis()
        while (z.toInstant().toEpochMilli() <= now) {
            z = if (r.repeat == Repeat.DAILY) z.plusDays(1) else z.plusWeeks(1)
        }
        return z.toInstant().toEpochMilli()
    }

    fun rescheduleAll(ctx: Context) {
        val now = System.currentTimeMillis()
        for (r in Store.all(ctx)) {
            if (!r.enabled) continue
            if (r.time > now) {
                schedule(ctx, r)
            } else if (r.repeat != Repeat.NONE) {
                val n = r.copy(time = nextTime(r))
                Store.upsert(ctx, n)
                schedule(ctx, n)
            } else {
                Store.upsert(ctx, r.copy(enabled = false))
                Notifier.show(ctx, r)
            }
        }
    }
}
