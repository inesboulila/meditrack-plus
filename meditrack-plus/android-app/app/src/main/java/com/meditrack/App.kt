package com.meditrack

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.meditrack.data.Session

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Session.init(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Medication reminders", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    companion object { const val CHANNEL = "medication_reminders" }
}
