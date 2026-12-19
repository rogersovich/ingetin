package com.ingetin.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ingetin.app.data.Repo

/** Alarms are wiped on reboot and become stale after clock or timezone changes: set them again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Repo.init(context)
        Repo.rescheduleAll()
        MidnightRefresh.schedule(context)
    }
}
