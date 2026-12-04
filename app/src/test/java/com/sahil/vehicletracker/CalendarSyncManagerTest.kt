package com.sahil.vehicletracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sahil.vehicletracker.data.calendar.CalendarProviderGateway
import com.sahil.vehicletracker.data.calendar.CalendarSyncManager
import com.sahil.vehicletracker.data.calendar.CalendarSyncResult
import com.sahil.vehicletracker.data.calendar.DeviceCalendarInfo
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.DocumentTypeEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceCategoryEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.domain.model.ScheduleType
import com.sahil.vehicletracker.domain.model.VehicleCategory
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class CalendarSyncManagerTest {

    private class FakeCalendarGateway : CalendarProviderGateway {
        var permissions = true
        private var nextId = 100L
        val events = linkedMapOf<Long, Triple<String, String, Long>>() // id -> (title, desc, epochDay)

        init {
            // Unrelated user event that must never be touched
            events[1L] = Triple("Dentist Appointment", "Personal", 20500L)
        }

        override fun hasPermissions(): Boolean = permissions

        override fun queryWritableCalendars(): List<DeviceCalendarInfo> = listOf(
            DeviceCalendarInfo(id = 10L, displayName = "Personal", accountName = "user@local", accountType = "LOCAL")
        )

        override fun eventExists(eventId: Long): Boolean = events.containsKey(eventId)

        override fun findExistingEventId(calendarId: Long, title: String, epochDay: Long): Long? =
            events.entries.firstOrNull { (_, value) ->
                value.first == title && value.third == epochDay
            }?.key

        override fun insertAllDayEvent(calendarId: Long, title: String, description: String, epochDay: Long): Long {
            val id = nextId++
            events[id] = Triple(title, description, epochDay)
            return id
        }

        override fun updateAllDayEvent(eventId: Long, title: String, description: String, epochDay: Long): Boolean {
            if (!events.containsKey(eventId)) return false
            events[eventId] = Triple(title, description, epochDay)
            return true
        }

        override fun deleteEvent(eventId: Long): Boolean = events.remove(eventId) != null
    }

    private lateinit var db: VehicleDatabase
    private lateinit var prefs: PreferencesManager
    private lateinit var gateway: FakeCalendarGateway
    private lateinit var manager: CalendarSyncManager

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, VehicleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesManager(context)
        gateway = FakeCalendarGateway()
        manager = CalendarSyncManager(db, prefs, gateway)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun syncNow_createsPreventsDuplicatesUpdatesRecoversAndDisconnectsSafely() = runTest {
        val now = System.currentTimeMillis()
        val vId = db.vehicleDao().insertVehicle(
            VehicleEntity(nickname = "City Car", category = VehicleCategory.CAR, createdAt = now, updatedAt = now)
        )
        val insId = db.documentDao().insertDocumentType(
            DocumentTypeEntity(name = "Insurance", isSystemDefault = true, createdAt = now)
        )
        val docId = db.documentDao().insertDocument(
            VehicleDocumentEntity(
                vehicleId = vId,
                documentTypeId = insId,
                expiryDateEpochDay = LocalDate.of(2026, 8, 15).toEpochDay(),
                createdAt = now,
                updatedAt = now
            )
        )
        val catId = db.maintenanceDao().insertCategory(
            MaintenanceCategoryEntity(name = "Engine Oil", isSystemDefault = true, createdAt = now)
        )
        // Distance-only schedule should NOT receive a fabricated calendar date by default
        db.maintenanceDao().insertSchedule(
            MaintenanceScheduleEntity(
                vehicleId = vId,
                categoryId = catId,
                scheduleType = ScheduleType.DISTANCE_ONLY,
                intervalDistance = 5000,
                nextDueOdometer = 25000,
                isEnabled = true,
                createdAt = now,
                updatedAt = now
            )
        )

        prefs.updateCalendarSettings(
            enabled = true,
            calendarId = 10L,
            calendarDisplayName = "Personal",
            syncInsurance = true,
            syncPucc = true,
            syncOtherDocs = false,
            syncScheduledMaint = true,
            syncCompletedMaint = false,
            estimateDistanceOnly = false,
            estimatedDistanceDays = 30
        )

        val first = manager.syncNow(today = LocalDate.of(2026, 6, 1)) as CalendarSyncResult.Success
        assertEquals(1, first.created)
        assertEquals(0, first.updated)
        assertEquals(0, first.deleted)

        // Second run with no changes creates 0 duplicates
        val second = manager.syncNow(today = LocalDate.of(2026, 6, 1)) as CalendarSyncResult.Success
        assertEquals(0, second.created)
        assertEquals(0, second.updated)

        // Update document expiry -> updates existing calendar event
        val doc = db.documentDao().getDocumentById(docId)!!
        db.documentDao().updateDocument(doc.copy(expiryDateEpochDay = LocalDate.of(2026, 9, 1).toEpochDay()))
        val third = manager.syncNow(today = LocalDate.of(2026, 6, 1)) as CalendarSyncResult.Success
        assertEquals(0, third.created)
        assertEquals(1, third.updated)

        // Simulate user deleting event externally -> gracefully recreated
        gateway.events.remove(100L)
        val fourth = manager.syncNow(today = LocalDate.of(2026, 6, 1)) as CalendarSyncResult.Success
        assertEquals(1, fourth.created)

        // Disconnect & remove synced events -> unrelated event (id=1) stays intact!
        manager.disconnect(removeSyncedEvents = true)
        assertTrue(gateway.events.containsKey(1L))
        assertFalse(gateway.events.containsKey(101L))
        assertEquals(0, db.calendarMappingDao().getAllMappings().size)
    }

    @Test
    fun syncNow_reusesExistingCalendarEventWithoutCreatingDuplicates() = runTest {
        val now = System.currentTimeMillis()
        val vId = db.vehicleDao().insertVehicle(
            VehicleEntity(nickname = "Daily Sedan", category = VehicleCategory.CAR, createdAt = now, updatedAt = now)
        )
        val insId = db.documentDao().insertDocumentType(
            DocumentTypeEntity(name = "Insurance", isSystemDefault = true, createdAt = now)
        )
        val expiryDay = LocalDate.of(2026, 10, 20).toEpochDay()
        db.documentDao().insertDocument(
            VehicleDocumentEntity(
                vehicleId = vId,
                documentTypeId = insId,
                expiryDateEpochDay = expiryDay,
                createdAt = now,
                updatedAt = now
            )
        )

        prefs.updateCalendarSettings(
            enabled = true,
            calendarId = 10L,
            calendarDisplayName = "Personal",
            syncInsurance = true,
            syncPucc = true,
            syncOtherDocs = false,
            syncScheduledMaint = false,
            syncCompletedMaint = false,
            estimateDistanceOnly = false,
            estimatedDistanceDays = 30
        )

        // First sync creates 1 event
        val first = manager.syncNow(today = LocalDate.of(2026, 6, 1)) as CalendarSyncResult.Success
        assertEquals(1, first.created)
        assertEquals(2, gateway.events.size) // id=1 (unrelated) + id=100 (Insurance)

        // Disconnect WITHOUT removing calendar events, then reconnect and sync again
        manager.disconnect(removeSyncedEvents = false)
        assertEquals(0, db.calendarMappingDao().getAllMappings().size)
        assertTrue(gateway.events.containsKey(100L))

        prefs.updateCalendarSettings(
            enabled = true,
            calendarId = 10L,
            calendarDisplayName = "Personal",
            syncInsurance = true,
            syncPucc = true,
            syncOtherDocs = false,
            syncScheduledMaint = false,
            syncCompletedMaint = false,
            estimateDistanceOnly = false,
            estimatedDistanceDays = 30
        )

        val resync = manager.syncNow(today = LocalDate.of(2026, 6, 1)) as CalendarSyncResult.Success
        assertEquals(0, resync.created)
        assertEquals(1, resync.updated)
        assertEquals(2, gateway.events.size) // Still only id=1 and id=100 — no duplicate!
        assertEquals(1, db.calendarMappingDao().getAllMappings().size)
    }
}
