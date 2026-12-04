package com.sahil.vehicletracker

import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.domain.logic.MaintenanceDueCalculator
import com.sahil.vehicletracker.domain.logic.MaintenanceDueStatus
import com.sahil.vehicletracker.domain.model.ScheduleType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class MaintenanceDueCalculatorTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun combinedSchedule_distanceOverdueBeforeDate_returnsOverdue() {
        val schedule = MaintenanceScheduleEntity(
            vehicleId = 1L,
            categoryId = 1L,
            scheduleType = ScheduleType.COMBINED,
            intervalMonths = 6,
            intervalDistance = 5000,
            nextDueDateEpochDay = today.plusDays(40).toEpochDay(),
            nextDueOdometer = 15000,
            createdAt = 0L,
            updatedAt = 0L
        )
        val info = MaintenanceDueCalculator.evaluate(schedule, currentOdometer = 15200, today = today)
        assertEquals(MaintenanceDueStatus.OVERDUE, info.status)
        assertEquals(-200, info.distanceRemaining)
    }

    @Test
    fun combinedSchedule_dateDueSoonWhileDistanceOk_returnsDueSoon() {
        val schedule = MaintenanceScheduleEntity(
            vehicleId = 1L,
            categoryId = 1L,
            scheduleType = ScheduleType.COMBINED,
            intervalMonths = 6,
            intervalDistance = 5000,
            nextDueDateEpochDay = today.plusDays(10).toEpochDay(),
            nextDueOdometer = 15000,
            createdAt = 0L,
            updatedAt = 0L
        )
        val info = MaintenanceDueCalculator.evaluate(
            schedule = schedule,
            currentOdometer = 12000,
            advanceDaysThreshold = 15,
            advanceDistanceThreshold = 500,
            today = today
        )
        assertEquals(MaintenanceDueStatus.DUE_SOON, info.status)
    }

    @Test
    fun distanceOnly_missingOdometer_returnsNeedsOdometer() {
        val schedule = MaintenanceScheduleEntity(
            vehicleId = 1L,
            categoryId = 1L,
            scheduleType = ScheduleType.DISTANCE_ONLY,
            intervalDistance = 3000,
            nextDueOdometer = 10000,
            createdAt = 0L,
            updatedAt = 0L
        )
        val info = MaintenanceDueCalculator.evaluate(schedule, currentOdometer = null, today = today)
        assertEquals(MaintenanceDueStatus.NEEDS_ODOMETER, info.status)
    }
}
