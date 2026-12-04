package com.sahil.vehicletracker.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sahil.vehicletracker.VehicleTrackerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pendingResult = goAsync()
            val container = (context.applicationContext as VehicleTrackerApp).container
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prefs = container.preferencesManager.preferencesFlow.first()
                    container.reminderScheduler.scheduleDailyCheck(prefs.preferredReminderHour)
                    container.reminderScheduler.triggerImmediateEvaluation()
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
