package com.sahil.vehicletracker.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sahil.vehicletracker.VehicleTrackerApp
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.ReminderLogEntity
import com.sahil.vehicletracker.domain.logic.ReminderEvaluator
import com.sahil.vehicletracker.domain.model.ReminderTargetType
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters,
    private val dbOverride: VehicleDatabase? = null,
    private val prefsOverride: PreferencesManager? = null,
    private val postNotificationFn: ((String, Int, String, String) -> Boolean)? = null
) : CoroutineWorker(appContext, params) {

    constructor(appContext: Context, params: WorkerParameters) : this(
        appContext = appContext,
        params = params,
        dbOverride = null,
        prefsOverride = null,
        postNotificationFn = null
    )

    override suspend fun doWork(): Result {
        val appContainer = (applicationContext as? VehicleTrackerApp)?.container
        val db = dbOverride ?: appContainer?.database ?: VehicleDatabase.create(applicationContext)
        val prefsManager = prefsOverride ?: appContainer?.preferencesManager ?: PreferencesManager(applicationContext)
        val prefs = prefsManager.preferencesFlow.first()
        val today = LocalDate.now()

        val vehicles = db.vehicleDao().getAllVehicles().associateBy { it.id }
        val docTypes = db.documentDao().observeDocumentTypes().first().associateBy { it.id }
        val categories = db.maintenanceDao().observeCategories().first().associateBy { it.id }
        val reminderLogDao = db.reminderLogDao()

        val documents = db.documentDao().getAllDocuments()
        for (doc in documents) {
            val vehicleName = vehicles[doc.vehicleId]?.nickname ?: continue
            val typeName = docTypes[doc.documentTypeId]?.name ?: "Document"
            val reminder = ReminderEvaluator.evaluateDocument(doc, vehicleName, typeName, prefs, today)
                ?: continue

            if (!reminderLogDao.hasBeenSent(ReminderTargetType.DOCUMENT, doc.id, reminder.triggerKey)) {
                val posted = postNotificationFn?.invoke(
                    NotificationHelper.CHANNEL_DOCUMENTS,
                    ("doc_${doc.id}".hashCode()),
                    reminder.title,
                    reminder.message
                ) ?: NotificationHelper.postNotification(
                    context = applicationContext,
                    channelId = NotificationHelper.CHANNEL_DOCUMENTS,
                    notificationId = ("doc_${doc.id}".hashCode()),
                    title = reminder.title,
                    message = reminder.message
                )
                if (posted) {
                    reminderLogDao.insertLog(
                        ReminderLogEntity(
                            targetType = ReminderTargetType.DOCUMENT,
                            targetId = doc.id,
                            triggerKey = reminder.triggerKey,
                            sentAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }

        val schedules = db.maintenanceDao().getAllSchedules()
        for (schedule in schedules) {
            val vehicle = vehicles[schedule.vehicleId] ?: continue
            val categoryName = categories[schedule.categoryId]?.name ?: "Maintenance"
            val reminder = ReminderEvaluator.evaluateMaintenance(
                schedule = schedule,
                vehicleName = vehicle.nickname,
                categoryName = categoryName,
                currentOdometer = vehicle.currentOdometer,
                prefs = prefs,
                today = today
            ) ?: continue

            if (!reminderLogDao.hasBeenSent(ReminderTargetType.MAINTENANCE, schedule.id, reminder.triggerKey)) {
                val posted = postNotificationFn?.invoke(
                    NotificationHelper.CHANNEL_MAINTENANCE,
                    ("maint_${schedule.id}".hashCode()),
                    reminder.title,
                    reminder.message
                ) ?: NotificationHelper.postNotification(
                    context = applicationContext,
                    channelId = NotificationHelper.CHANNEL_MAINTENANCE,
                    notificationId = ("maint_${schedule.id}".hashCode()),
                    title = reminder.title,
                    message = reminder.message
                )
                if (posted) {
                    reminderLogDao.insertLog(
                        ReminderLogEntity(
                            targetType = ReminderTargetType.MAINTENANCE,
                            targetId = schedule.id,
                            triggerKey = reminder.triggerKey,
                            sentAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }

        return Result.success()
    }
}
