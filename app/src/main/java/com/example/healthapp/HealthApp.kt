package com.example.healthapp

import android.app.Application
import com.example.healthapp.reminder.Notifications

class HealthApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        AppCheckSetup.install(this)
    }
}
