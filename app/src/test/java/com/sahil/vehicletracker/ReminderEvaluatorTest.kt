package com.sahil.vehicletracker

import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.domain.logic.ReminderEvaluator
import com.sahil.vehicletracker.domain.model.ScheduleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderEvaluatorTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun evaluateDocument_advanceDayMatch_generatesVehicleSpecificMessage() {
        val doc = VehicleDocumentEntity(
            id = 10L,
            vehicleId = 1L,
            documentTypeId = 1L,
            expiryDateEpochDay = today.plusDays(7).toEpochDay(),
            createdAt = 0L,
            updatedAt = 0L
        )
        val reminder = ReminderEvaluator.evaluateDocument(
            doc = doc,
            vehicleName = "Dad's Swift",
            docTypeName = "Insurance",
            prefs = AppPreferences(),
            today = today
        )
        assertNotNull(reminder)
        assertEquals("DOC_ADVANCE_7", reminder?.triggerKey)
        assertTrue(reminder!!.message.contains("Dad's Swift"))
        assertTrue(reminder.message.contains("7 day"))
    }

    @Test
    fun evaluateDocument_disabledInPrefs_returnsNull() {
        val doc = VehicleDocumentEntity(
            id = 10L,
            vehicleId = 1L,
            documentTypeId = 1L,
            expiryDateEpochDay = today.toEpochDay(),
            createdAt = 0L,
            updatedAt = 0L
        )
        val reminder = ReminderEvaluator.evaluateDocument(
            doc = doc,
            vehicleName = "Activa",
            docTypeName = "PUCC",
            prefs = AppPreferences(documentRemindersEnabled = false),
            today = today
        )
        assertNull(reminder)
    }

    @Test
    fun evaluateMaintenance_distanceThresholdReached_returnsDistSoonKey() {
        val schedule = MaintenanceScheduleEntity(
            id = 5L,
            vehicleId = 1L,
            categoryId = 2L,
            scheduleType = ScheduleType.DISTANCE_ONLY,
            intervalDistance = 3000,
            nextDueOdometer = 10000,
            createdAt = 0L,
            updatedAt = 0L
        )
        val reminder = ReminderEvaluator.evaluateMaintenance(
            schedule = schedule,
            vehicleName = "My Activa",
            categoryName = "Engine Oil",
            currentOdometer = 9650,
            prefs = AppPreferences(maintenanceAdvanceDistance = 500),
            today = today
        )
        assertNotNull(reminder)
        assertEquals("MAINT_DIST_SOON", reminder?.triggerKey)
        assertTrue(reminder!!.message.contains("My Activa"))
        assertTrue(reminder.message.contains("350 km"))
    }
}
