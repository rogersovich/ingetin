package com.ingetin.app.alarm

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import com.ingetin.app.IngetinApp
import com.ingetin.app.R
import com.ingetin.app.data.Reminder
import com.ingetin.app.data.Schedule
import com.ingetin.app.ui.Fmt
import com.ingetin.app.ui.MainActivity

object Notifier {

    /** Before or on the due date. Auto-pay bills get a heads-up with no actions: nothing to press. */
    fun reminder(context: Context, r: Reminder) {
        val days = Schedule.daysUntil(r)
        val text = buildString {
            if (r.autoPay) append("Terpotong otomatis ").append(Fmt.relative(days).lowercase())
            else append(Fmt.relative(days))
            append(" · ").append(Fmt.date(r.dueDate))
            if (r.amount > 0) append(" · ").append(Fmt.rupiah(r.amount))
        }
        val b = base(context, r, text)
        if (!r.autoPay) {
            b.addAction(action(context, r.id, ReminderReceiver.ACTION_PAY, "Sudah bayar", 1))
            b.addAction(action(context, r.id, ReminderReceiver.ACTION_SNOOZE, "Ingetin 1 jam lagi", 2))
        }
        post(context, r.id, b.build())
    }

    /** An auto-pay bill reached its date and was marked paid. */
    fun autoPaid(context: Context, r: Reminder) {
        val text = buildString {
            append("Dibayar otomatis ").append(Fmt.date(r.dueDate))
            if (r.amount > 0) append(" · ").append(Fmt.rupiah(r.amount))
        }
        post(context, r.id, base(context, r, text).build())
    }

    private fun base(context: Context, r: Reminder, text: String): Notification.Builder {
        val open = PendingIntent.getActivity(
            context, r.id.toInt(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(context, IngetinApp.CHANNEL_BILLS)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(0xFFFF6B2C.toInt())
            .setContentTitle(r.title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
    }

    private fun post(context: Context, id: Long, n: Notification) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        context.getSystemService(NotificationManager::class.java).notify(id.toInt(), n)
    }

    private fun action(context: Context, id: Long, action: String, title: String, slot: Int) =
        Notification.Action.Builder(
            Icon.createWithResource(context, R.drawable.ic_notif), title,
            ReminderReceiver.broadcast(context, id, action, slot),
        ).build()
}
