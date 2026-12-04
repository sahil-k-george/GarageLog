package com.sahil.vehicletracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.DocumentTypeEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.domain.logic.OverallVehicleStatus
import com.sahil.vehicletracker.domain.model.VehicleCategory
import com.sahil.vehicletracker.ui.widget.WidgetDataLoader
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class WidgetDataLoaderTest {

    private lateinit var context: Context
    private lateinit var db: VehicleDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VehicleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun widgetDataLoader_loadsPrivacySafeSummariesAndOverdueCounts() = runTest {
        val now = System.currentTimeMillis()
        val today = LocalDate.of(2026, 6, 1)

        val vId = db.vehicleDao().insertVehicle(
            VehicleEntity(
                nickname = "My Civic",
                category = VehicleCategory.CAR,
                registrationNumber = "SECRET-REG-999",
                createdAt = now,
                updatedAt = now
            )
        )
        val docTypeId = db.documentDao().insertDocumentType(
            DocumentTypeEntity(name = "Insurance", isSystemDefault = true, createdAt = now)
        )
        db.documentDao().insertDocument(
            VehicleDocumentEntity(
                vehicleId = vId,
                documentTypeId = docTypeId,
                documentNumber = "SECRET-POLICY-12345",
                expiryDateEpochDay = today.minusDays(2).toEpochDay(), // expired
                createdAt = now,
                updatedAt = now
            )
        )

        val prefs = AppPreferences()
        val upcoming = WidgetDataLoader.loadUpcoming(db, prefs, today)
        assertEquals(1, upcoming.lines.size)
        assertTrue(upcoming.lines.first().contains("My Civic"))
        assertTrue(upcoming.lines.first().contains("Insurance"))
        assertFalse(upcoming.lines.first().contains("SECRET-POLICY-12345"))
        assertFalse(upcoming.lines.first().contains("SECRET-REG-999"))

        val overdue = WidgetDataLoader.loadOverdue(db, prefs, today)
        assertEquals(1, overdue.overdueCount)
        assertEquals("1 overdue item", overdue.label)

        val status = WidgetDataLoader.loadVehicleStatus(db, prefs, vId, today)
        assertNotNull(status)
        assertEquals(OverallVehicleStatus.ACTION_REQUIRED, status?.overview?.overallStatus)
        assertEquals("1 expired document", status?.overview?.documentSummaryText)
    }

    @Test
    fun widgetConfigPrefs_savesAndClearsSelectedVehicleId() {
        WidgetDataLoader.saveSelectedVehicleId(context, 42, 7L)
        assertEquals(7L, WidgetDataLoader.getSelectedVehicleId(context, 42))
        WidgetDataLoader.clearSelectedVehicleId(context, 42)
        assertEquals(0L, WidgetDataLoader.getSelectedVehicleId(context, 42))
    }
}
