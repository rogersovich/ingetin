package com.ingetin.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.ingetin.app.alarm.MidnightRefresh
import com.ingetin.app.data.FinanceRepo
import com.ingetin.app.data.Repo

class IngetinApp : Application() {
    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_BILLS, getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH).apply {
                description = getString(R.string.channel_desc)
            }
        )
        Repo.init(this)
        FinanceRepo.init(this)
        MidnightRefresh.schedule(this)
    }

    companion object {
        const val CHANNEL_BILLS = "bills"
    }
}
