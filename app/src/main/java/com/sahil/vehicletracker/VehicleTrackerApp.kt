package com.sahil.vehicletracker

import android.app.Application
import com.sahil.vehicletracker.di.AppContainer
import com.sahil.vehicletracker.worker.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class VehicleTrackerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
        CoroutineScope(Dispatchers.IO).launch {
            val prefs = container.preferencesManager.preferencesFlow.first()
            container.reminderScheduler.scheduleDailyCheck(prefs.preferredReminderHour)
        }
    }
}
