package com.mamadi.reminder

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getLongExtra(Scheduler.EXTRA_ID, -1L)
        val snoozed = intent.getBooleanExtra(Scheduler.EXTRA_SNOOZED, false)
        val r = Store.get(ctx, id) ?: return

        if (!snoozed) {
            if (r.repeat != Repeat.NONE) {
                val n = r.copy(time = Scheduler.nextTime(r))
                Store.upsert(ctx, n)
                Scheduler.schedule(ctx, n)
            } else {
                Store.upsert(ctx, r.copy(enabled = false))
            }
        }

        if (r.kind == Kind.ALARM) {
            ContextCompat.startForegroundService(
                ctx, Intent(ctx, AlarmService::class.java).putExtra(Scheduler.EXTRA_ID, id)
            )
        } else {
            Notifier.show(ctx, r)
        }
    }
}

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Scheduler.ACTION_SNOOZE) {
            val id = intent.getLongExtra(Scheduler.EXTRA_ID, -1L)
            if (id != -1L) {
                Scheduler.snooze(ctx, id)
                ctx.getSystemService(NotificationManager::class.java).cancel(id.toInt())
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Scheduler.rescheduleAll(ctx)
    }
}
