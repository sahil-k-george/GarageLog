package com.sahil.vehicletracker

import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.domain.logic.DocumentStatus
import com.sahil.vehicletracker.domain.logic.DocumentStatusInfo
import com.sahil.vehicletracker.domain.logic.MaintenanceDueInfo
import com.sahil.vehicletracker.domain.logic.MaintenanceDueStatus
import com.sahil.vehicletracker.domain.logic.MaintenanceTimelineBuilder
import com.sahil.vehicletracker.domain.logic.OverallVehicleStatus
import com.sahil.vehicletracker.domain.logic.TimelineEventState
import com.sahil.vehicletracker.domain.logic.VehicleStatusCalculator
import com.sahil.vehicletracker.domain.model.ScheduleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VehicleStatusAndTimelineTest {

    @Test
    fun vehicleStatusCalculator_evaluatesAllCaughtUpAttentionAndActionRequired() {
        val records = listOf(
            MaintenanceRecordEntity(
                id = 1L,
                vehicleId = 1L,
                categoryId = 2L,
                completionDateEpochDay = LocalDate.of(2026, 4, 10).toEpochDay(),
                createdAt = 100L,
                updatedAt = 100L
            )
        )
        val categories = mapOf(2L to "Engine Oil")

        val allOk = VehicleStatusCalculator.evaluate(
            documentStatuses = listOf(DocumentStatusInfo(DocumentStatus.ACTIVE, 120)),
            maintenanceStatuses = listOf(MaintenanceDueInfo(MaintenanceDueStatus.OK, 60, 2000)),
            records = records,
            categoryNamesById = categories
        )
        assertEquals(OverallVehicleStatus.ALL_CAUGHT_UP, allOk.overallStatus)
        assertEquals("Engine Oil", allOk.lastServiceCategory)

        val attention = VehicleStatusCalculator.evaluate(
            documentStatuses = listOf(DocumentStatusInfo(DocumentStatus.EXPIRING_SOON, 10)),
            maintenanceStatuses = listOf(MaintenanceDueInfo(MaintenanceDueStatus.OK, 60, 2000)),
            records = records,
            categoryNamesById = categories
        )
        assertEquals(OverallVehicleStatus.ATTENTION_NEEDED, attention.overallStatus)

        val action = VehicleStatusCalculator.evaluate(
            documentStatuses = listOf(DocumentStatusInfo(DocumentStatus.EXPIRING_SOON, 10)),
            maintenanceStatuses = listOf(MaintenanceDueInfo(MaintenanceDueStatus.OVERDUE, -3, -100)),
            records = records,
            categoryNamesById = categories
        )
        assertEquals(OverallVehicleStatus.ACTION_REQUIRED, action.overallStatus)
    }

    @Test
    fun maintenanceTimelineBuilder_ordersChronologicallyAndFiltersCorrectly() {
        val today = LocalDate.of(2026, 6, 1)
        val records = listOf(
            MaintenanceRecordEntity(
                id = 1L,
                vehicleId = 1L,
                categoryId = 1L,
                completionDateEpochDay = LocalDate.of(2026, 3, 15).toEpochDay(),
                odometerAtService = 10000,
                createdAt = 100L,
                updatedAt = 100L
            )
        )
        val schedules = listOf(
            MaintenanceScheduleEntity(
                id = 2L,
                vehicleId = 1L,
                categoryId = 2L,
                scheduleType = ScheduleType.DATE_ONLY,
                nextDueDateEpochDay = LocalDate.of(2026, 5, 25).toEpochDay(), // overdue
                isEnabled = true,
                createdAt = 100L,
                updatedAt = 100L
            ),
            MaintenanceScheduleEntity(
                id = 3L,
                vehicleId = 1L,
                categoryId = 3L,
                scheduleType = ScheduleType.DATE_ONLY,
                nextDueDateEpochDay = LocalDate.of(2026, 6, 10).toEpochDay(), // upcoming
                isEnabled = true,
                createdAt = 100L,
                updatedAt = 100L
            )
        )
        val docs = listOf(
            VehicleDocumentEntity(
                id = 4L,
                vehicleId = 1L,
                documentTypeId = 1L,
                expiryDateEpochDay = LocalDate.of(2026, 9, 1).toEpochDay(),
                createdAt = 100L,
                updatedAt = 100L
            )
        )

        val events = MaintenanceTimelineBuilder.build(
            documents = docs,
            docTypeNamesById = mapOf(1L to "Insurance"),
            schedules = schedules,
            categoryNamesById = mapOf(1L to "General Servicing", 2L to "Engine Oil", 3L to "Tyres"),
            records = records,
            currentOdometer = 11000,
            prefs = AppPreferences(),
            today = today
        )

        assertEquals(4, events.size)
        // Sorted descending by eventDateEpochDay: Sep 1 -> Jun 10 -> May 25 -> Mar 15
        assertEquals("doc_4", events[0].id)
        assertEquals("sched_3", events[1].id)
        assertEquals("sched_2", events[2].id)
        assertEquals("rec_1", events[3].id)

        val overdueOnly = MaintenanceTimelineBuilder.filter(events, stateFilter = TimelineEventState.OVERDUE)
        assertEquals(1, overdueOnly.size)
        assertEquals("Engine Oil", overdueOnly.first().title)

        val inMay = MaintenanceTimelineBuilder.filter(
            events,
            startDateEpochDay = LocalDate.of(2026, 5, 1).toEpochDay(),
            endDateEpochDay = LocalDate.of(2026, 5, 31).toEpochDay()
        )
        assertEquals(1, inMay.size)
        assertTrue(inMay.first().id == "sched_2")
    }
}
