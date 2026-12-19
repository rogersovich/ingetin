package com.ingetin.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ingetin.app.data.Repo
import com.ingetin.app.widget.IngetinWidget
import java.time.LocalDate
import java.time.ZoneId

/**
 * Day labels ("Besok", "3 hari lagi", "Telat") change at midnight. Android no longer delivers
 * DATE_CHANGED to manifest receivers, so a daily alarm refreshes the widget just after 00:00.
 * Non-wakeup on purpose: if the phone sleeps, it runs as soon as the screen turns on.
 */
class MidnightRefresh : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Repo.init(context)
        Repo.refresh() // also settles auto-pay bills that reached their date
        IngetinWidget.updateAll(context)
        schedule(context)
    }

    companion object {
        fun schedule(context: Context) {
            val zone = ZoneId.systemDefault()
            val at = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).plusMinutes(1).toInstant().toEpochMilli()
            val pi = PendingIntent.getBroadcast(
                context, 0,
                Intent(context, MidnightRefresh::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            context.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC, at, pi)
        }
    }
}
