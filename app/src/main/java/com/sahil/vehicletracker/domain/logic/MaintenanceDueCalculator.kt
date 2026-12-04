package com.sahil.vehicletracker.domain.logic

import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.domain.model.ScheduleType
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class MaintenanceDueStatus(val label: String) {
    OK("Up to Date"),
    DUE_SOON("Due Soon"),
    OVERDUE("Overdue"),
    NEEDS_ODOMETER("Odometer Needed"),
    PAUSED("Paused")
}

data class MaintenanceDueInfo(
    val status: MaintenanceDueStatus,
    val daysRemaining: Long? = null,
    val distanceRemaining: Int? = null
)

object MaintenanceDueCalculator {

    fun computeNextDueDate(
        baseEpochDay: Long,
        intervalMonths: Int?,
        intervalDays: Int?
    ): Long? {
        val baseDate = LocalDate.ofEpochDay(baseEpochDay)
        val months = (intervalMonths ?: 0).coerceAtLeast(0).toLong()
        val days = (intervalDays ?: 0).coerceAtLeast(0).toLong()
        if (months == 0L && days == 0L) return null
        return baseDate.plusMonths(months).plusDays(days).toEpochDay()
    }

    fun computeNextDueOdometer(
        baseOdometer: Int?,
        intervalDistance: Int?
    ): Int? {
        if (baseOdometer == null || intervalDistance == null || intervalDistance <= 0) return null
        return baseOdometer + intervalDistance
    }

    fun evaluate(
        schedule: MaintenanceScheduleEntity,
        currentOdometer: Int?,
        advanceDaysThreshold: Int = 15,
        advanceDistanceThreshold: Int = 500,
        today: LocalDate = LocalDate.now()
    ): MaintenanceDueInfo {
        if (!schedule.isEnabled) {
            return MaintenanceDueInfo(status = MaintenanceDueStatus.PAUSED)
        }

        val daysRemaining = schedule.nextDueDateEpochDay?.let { dueEpochDay ->
            ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(dueEpochDay))
        }
        val distanceRemaining = if (schedule.nextDueOdometer != null && currentOdometer != null) {
            schedule.nextDueOdometer - currentOdometer
        } else {
            null
        }

        val dateStatus = daysRemaining?.let { days ->
            when {
                days < 0L -> MaintenanceDueStatus.OVERDUE
                days <= advanceDaysThreshold.coerceAtLeast(0).toLong() -> MaintenanceDueStatus.DUE_SOON
                else -> MaintenanceDueStatus.OK
            }
        }

        val distanceStatus = when {
            schedule.scheduleType == ScheduleType.DATE_ONLY -> null
            schedule.nextDueOdometer == null || currentOdometer == null -> MaintenanceDueStatus.NEEDS_ODOMETER
            distanceRemaining!! <= 0 -> MaintenanceDueStatus.OVERDUE
            distanceRemaining <= advanceDistanceThreshold.coerceAtLeast(0) -> MaintenanceDueStatus.DUE_SOON
            else -> MaintenanceDueStatus.OK
        }

        val overall = when (schedule.scheduleType) {
            ScheduleType.DATE_ONLY -> dateStatus ?: MaintenanceDueStatus.OK
            ScheduleType.DISTANCE_ONLY -> distanceStatus ?: MaintenanceDueStatus.NEEDS_ODOMETER
            ScheduleType.COMBINED -> {
                when {
                    dateStatus == MaintenanceDueStatus.OVERDUE ||
                        distanceStatus == MaintenanceDueStatus.OVERDUE -> MaintenanceDueStatus.OVERDUE
                    dateStatus == MaintenanceDueStatus.DUE_SOON ||
                        distanceStatus == MaintenanceDueStatus.DUE_SOON -> MaintenanceDueStatus.DUE_SOON
                    dateStatus == MaintenanceDueStatus.OK -> MaintenanceDueStatus.OK
                    distanceStatus != null -> distanceStatus
                    else -> MaintenanceDueStatus.NEEDS_ODOMETER
                }
            }
        }

        return MaintenanceDueInfo(
            status = overall,
            daysRemaining = daysRemaining,
            distanceRemaining = distanceRemaining
        )
    }

    fun formatSummary(info: MaintenanceDueInfo, unit: DistanceUnit): String {
        if (info.status == MaintenanceDueStatus.PAUSED) return "Schedule paused"
        if (info.status == MaintenanceDueStatus.NEEDS_ODOMETER && info.daysRemaining == null) {
            return "Record odometer to calculate"
        }

        val parts = mutableListOf<String>()
        info.daysRemaining?.let { d ->
            parts += when {
                d < -1L -> "${-d} days overdue"
                d == -1L -> "1 day overdue"
                d == 0L -> "Due today"
                d == 1L -> "Due tomorrow"
                else -> "Due in $d days"
            }
        }
        info.distanceRemaining?.let { dist ->
            parts += when {
                dist < 0 -> "${-dist} ${unit.label} overdue"
                dist == 0 -> "Due now (0 ${unit.label} left)"
                else -> "$dist ${unit.label} remaining"
            }
        }
        return parts.joinToString("  •  ").ifEmpty { info.status.label }
    }
}
