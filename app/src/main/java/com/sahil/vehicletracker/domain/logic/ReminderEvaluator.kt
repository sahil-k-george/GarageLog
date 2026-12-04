package com.sahil.vehicletracker.domain.logic

import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.domain.model.DistanceUnit
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class PendingReminder(
    val triggerKey: String,
    val title: String,
    val message: String
)

object ReminderEvaluator {

    fun evaluateDocument(
        doc: VehicleDocumentEntity,
        vehicleName: String,
        docTypeName: String,
        prefs: AppPreferences,
        today: LocalDate = LocalDate.now()
    ): PendingReminder? {
        if (!prefs.documentRemindersEnabled) return null

        val docLabel = doc.customTitle ?: docTypeName
        val expiryDate = LocalDate.ofEpochDay(doc.expiryDateEpochDay)
        val daysRemaining = ChronoUnit.DAYS.between(today, expiryDate)

        return when {
            daysRemaining < 0L -> {
                if (!prefs.documentNotifyWhenOverdue) return null
                val overdueDays = -daysRemaining
                PendingReminder(
                    triggerKey = "DOC_OVERDUE_$today",
                    title = "$docLabel Expired",
                    message = "$docLabel for $vehicleName expired $overdueDays day(s) ago."
                )
            }
            daysRemaining == 0L -> {
                if (!prefs.documentNotifyOnDueDate) return null
                PendingReminder(
                    triggerKey = "DOC_DUE",
                    title = "$docLabel Expires Today",
                    message = "$docLabel for $vehicleName expires today."
                )
            }
            daysRemaining.toInt() in prefs.documentAdvanceDays -> {
                PendingReminder(
                    triggerKey = "DOC_ADVANCE_${daysRemaining}",
                    title = "$docLabel Expiring Soon",
                    message = "$docLabel for $vehicleName expires in $daysRemaining day(s)."
                )
            }
            else -> null
        }
    }

    fun evaluateMaintenance(
        schedule: MaintenanceScheduleEntity,
        vehicleName: String,
        categoryName: String,
        currentOdometer: Int?,
        prefs: AppPreferences,
        today: LocalDate = LocalDate.now()
    ): PendingReminder? {
        if (!prefs.maintenanceRemindersEnabled || !schedule.isEnabled) return null

        val dueInfo = MaintenanceDueCalculator.evaluate(
            schedule = schedule,
            currentOdometer = currentOdometer,
            advanceDaysThreshold = prefs.maintenanceAdvanceDays.maxOrNull() ?: 15,
            advanceDistanceThreshold = prefs.maintenanceAdvanceDistance,
            today = today
        )

        val unitLabel = prefs.distanceUnit.label

        return when (dueInfo.status) {
            MaintenanceDueStatus.OVERDUE -> {
                if (!prefs.maintenanceNotifyWhenOverdue) return null
                PendingReminder(
                    triggerKey = "MAINT_OVERDUE_$today",
                    title = "$categoryName Overdue",
                    message = "$categoryName service for $vehicleName is overdue."
                )
            }
            MaintenanceDueStatus.DUE_SOON -> {
                val days = dueInfo.daysRemaining
                val dist = dueInfo.distanceRemaining
                when {
                    days != null && days == 0L && prefs.maintenanceNotifyOnDue -> {
                        PendingReminder(
                            triggerKey = "MAINT_DATE_DUE",
                            title = "$categoryName Due Today",
                            message = "$categoryName service for $vehicleName is due today."
                        )
                    }
                    days != null && days > 0L && days.toInt() in prefs.maintenanceAdvanceDays -> {
                        PendingReminder(
                            triggerKey = "MAINT_DATE_ADVANCE_$days",
                            title = "$categoryName Due Soon",
                            message = "$categoryName service for $vehicleName is due in $days day(s)."
                        )
                    }
                    dist != null && dist <= prefs.maintenanceAdvanceDistance -> {
                        PendingReminder(
                            triggerKey = "MAINT_DIST_SOON",
                            title = "$categoryName Due Soon",
                            message = "$categoryName service for $vehicleName is due in $dist $unitLabel."
                        )
                    }
                    else -> null
                }
            }
            else -> null
        }
    }
}
