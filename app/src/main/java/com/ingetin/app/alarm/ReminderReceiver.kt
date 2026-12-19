package com.ingetin.app.alarm

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ingetin.app.data.Repo
import com.ingetin.app.data.Schedule
import com.ingetin.app.widget.IngetinWidget

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Repo.init(context)
        val id = intent.getLongExtra(EXTRA_ID, -1)
        if (id < 0) return
        when (intent.action) {
            ACTION_FIRE -> fire(context, id)
            ACTION_PAY -> Repo.markPaid(id)
            ACTION_SNOOZE -> Repo.snooze(id, 60)
        }
    }

    private fun fire(context: Context, id: Long) {
        val now = System.currentTimeMillis()
        Repo.clearSnooze(id)
        val r = Repo.get(id) ?: return
        if (r.done) return
        if (r.autoPay && now >= Schedule.dueAt(r)) {
            // Due date reached: settling posts the "paid automatically" notice and schedules the next period.
            Repo.refresh()
            IngetinWidget.updateAll(context)
            return
        }
        Notifier.reminder(context, r)
        AlarmScheduler.schedule(context, r, now + 1_000)
        Repo.refresh()
        IngetinWidget.updateAll(context)
    }

    companion object {
        const val ACTION_FIRE = "com.ingetin.app.FIRE"
        const val ACTION_PAY = "com.ingetin.app.PAY"
        const val ACTION_SNOOZE = "com.ingetin.app.SNOOZE"
        const val EXTRA_ID = "id"

        /** [slot] keeps request codes unique per reminder and action (notification vs widget). */
        fun broadcast(context: Context, id: Long, action: String, slot: Int): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                id.toInt() * 8 + slot,
                Intent(context, ReminderReceiver::class.java).setAction(action).putExtra(EXTRA_ID, id),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
