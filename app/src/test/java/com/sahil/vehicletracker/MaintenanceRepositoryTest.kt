package com.sahil.vehicletracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.local.files.AttachmentManager
import com.sahil.vehicletracker.data.repository.MaintenanceRepository
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.model.ScheduleType
import com.sahil.vehicletracker.domain.model.VehicleCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class MaintenanceRepositoryTest {

    private lateinit var db: VehicleDatabase
    private lateinit var vehicleRepo: VehicleRepository
    private lateinit var maintRepo: MaintenanceRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, VehicleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val am = AttachmentManager(context)
        vehicleRepo = VehicleRepository(db, am)
        maintRepo = MaintenanceRepository(db, am)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun loggingMaintenanceRecord_updatesScheduleAndVehicleOdometer() = runTest {
        VehicleDatabase.seedDefaults(db)
        val catId = maintRepo.observeCategories().first().first { it.name == "Engine Oil" }.id
        val vehicleId = vehicleRepo.saveVehicle(
            VehicleEntity(
                nickname = "Activa",
                category = VehicleCategory.TWO_WHEELER,
                currentOdometer = 5000,
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        val scheduleId = maintRepo.saveSchedule(
            MaintenanceScheduleEntity(
                vehicleId = vehicleId,
                categoryId = catId,
                scheduleType = ScheduleType.COMBINED,
                intervalMonths = 6,
                intervalDistance = 3000,
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        val serviceDate = LocalDate.of(2026, 6, 15).toEpochDay()
        maintRepo.saveRecord(
            record = MaintenanceRecordEntity(
                vehicleId = vehicleId,
                categoryId = catId,
                completionDateEpochDay = serviceDate,
                odometerAtService = 7900,
                cost = 450.0,
                createdAt = 0L,
                updatedAt = 0L
            ),
            newAttachments = emptyList(),
            removedAttachments = emptyList()
        )

        val updatedVehicle = vehicleRepo.getVehicleById(vehicleId)!!
        assertEquals(7900, updatedVehicle.currentOdometer)

        val updatedSchedule = maintRepo.getScheduleById(scheduleId)!!
        assertEquals(serviceDate, updatedSchedule.lastCompletedDateEpochDay)
        assertEquals(7900, updatedSchedule.lastCompletedOdometer)
        assertEquals(10900, updatedSchedule.nextDueOdometer)
        assertEquals(LocalDate.of(2026, 12, 15).toEpochDay(), updatedSchedule.nextDueDateEpochDay)
    }
}
