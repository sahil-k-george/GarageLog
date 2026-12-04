package com.sahil.vehicletracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.local.files.AttachmentManager
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.model.FuelType
import com.sahil.vehicletracker.domain.model.VehicleCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class VehicleRepositoryTest {

    private lateinit var db: VehicleDatabase
    private lateinit var repository: VehicleRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, VehicleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = VehicleRepository(db, AttachmentManager(context))
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun saveMultipleVehicles_minimalAndFullFields_persistsAndRecordsInitialOdometer() = runTest {
        VehicleDatabase.seedDefaults(db)

        val minimalId = repository.saveVehicle(
            VehicleEntity(
                nickname = "Dad's Scooter",
                category = VehicleCategory.TWO_WHEELER,
                createdAt = 0L,
                updatedAt = 0L
            )
        )
        val fullId = repository.saveVehicle(
            VehicleEntity(
                nickname = "Family EV",
                category = VehicleCategory.ELECTRIC_VEHICLE,
                manufacturer = "Tata",
                model = "Nexon EV",
                registrationNumber = "MH12EV0001",
                fuelType = FuelType.ELECTRIC,
                engineCapacity = "40.5 kWh",
                currentOdometer = 12450,
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        val allVehicles = repository.observeAllVehicles().first()
        assertEquals(2, allVehicles.size)

        val minimal = repository.getVehicleById(minimalId)
        assertEquals("Dad's Scooter", minimal?.nickname)
        assertNull(minimal?.currentOdometer)

        val odoLogs = db.odometerDao().observeReadingsForVehicle(fullId).first()
        assertEquals(1, odoLogs.size)
        assertEquals(12450, odoLogs.first().reading)
    }

    @Test
    fun deleteVehicle_cascadesDocumentsAndOdometerLogsWithoutOrphans() = runTest {
        VehicleDatabase.seedDefaults(db)
        val docTypeId = db.documentDao().observeDocumentTypes().first().first().id

        val vehicleId = repository.saveVehicle(
            VehicleEntity(
                nickname = "Swift",
                category = VehicleCategory.CAR,
                currentOdometer = 32000,
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        db.documentDao().insertDocument(
            VehicleDocumentEntity(
                vehicleId = vehicleId,
                documentTypeId = docTypeId,
                expiryDateEpochDay = LocalDate.now().plusDays(60).toEpochDay(),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )

        val impact = repository.getDeletionImpact(vehicleId)
        assertEquals(1, impact.documentCount)

        val vehicle = repository.getVehicleById(vehicleId)!!
        repository.deleteVehicle(vehicle)

        assertNull(repository.getVehicleById(vehicleId))
        assertEquals(0, db.documentDao().observeDocumentsForVehicle(vehicleId).first().size)
        assertEquals(0, db.odometerDao().observeReadingsForVehicle(vehicleId).first().size)
    }
}
