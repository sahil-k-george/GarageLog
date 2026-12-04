package com.sahil.vehicletracker.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.sahil.vehicletracker.ui.widget.WidgetUpdater
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    companion object {
        private const val PERIODIC_WORK_NAME = "garagelog_daily_reminder_check"
        private const val IMMEDIATE_WORK_NAME = "garagelog_immediate_reminder_check"
    }

    fun scheduleDailyCheck(preferredHour: Int = 9) {
        if (!WorkManager.isInitialized()) return
        val now = LocalDateTime.now()
        val targetToday = now.toLocalDate().atTime(LocalTime.of(preferredHour.coerceIn(0, 23), 0))
        val nextRun = if (now.isBefore(targetToday)) targetToday else targetToday.plusDays(1)
        val initialDelayMinutes = Duration.between(now, nextRun).toMinutes().coerceAtLeast(1L)

        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun triggerImmediateEvaluation() {
        runCatching { WidgetUpdater.refreshAll(context) }
        if (!WorkManager.isInitialized()) return
        val request = OneTimeWorkRequestBuilder<DailyReminderWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
