package com.sahil.vehicletracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.local.files.AttachmentManager
import com.sahil.vehicletracker.data.repository.DocumentRepository
import com.sahil.vehicletracker.data.repository.MaintenanceRepository
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.model.ScheduleType
import com.sahil.vehicletracker.domain.model.VehicleCategory
import com.sahil.vehicletracker.ui.screens.dashboard.DashboardViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class DashboardViewModelTest {

    private lateinit var db: VehicleDatabase
    private lateinit var viewModel: DashboardViewModel
    private lateinit var vehicleRepo: VehicleRepository
    private lateinit var docRepo: DocumentRepository
    private lateinit var maintRepo: MaintenanceRepository

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, VehicleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val am = AttachmentManager(context)
        vehicleRepo = VehicleRepository(db, am)
        docRepo = DocumentRepository(db, am)
        maintRepo = MaintenanceRepository(db, am)
        viewModel = DashboardViewModel(
            vehicleRepository = vehicleRepo,
            documentRepository = docRepo,
            maintenanceRepository = maintRepo,
            preferencesManager = PreferencesManager(context)
        )
    }

    @After
    fun teardown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun dashboardUiState_aggregatesExpiredDocsOverdueMaintenanceAndRecentActivity() = runTest {
        VehicleDatabase.seedDefaults(db)
        val docTypeId = docRepo.observeDocumentTypes().first().first().id
        val catId = maintRepo.observeCategories().first().first().id

        val vId = vehicleRepo.saveVehicle(
            VehicleEntity(
                nickname = "Family Car",
                category = VehicleCategory.CAR,
                currentOdometer = 20000,
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        docRepo.saveDocument(
            document = VehicleDocumentEntity(
                vehicleId = vId,
                documentTypeId = docTypeId,
                expiryDateEpochDay = LocalDate.now().minusDays(2).toEpochDay(),
                createdAt = 0L,
                updatedAt = 0L
            ),
            newAttachments = emptyList(),
            removedAttachments = emptyList()
        )

        maintRepo.saveSchedule(
            MaintenanceScheduleEntity(
                vehicleId = vId,
                categoryId = catId,
                scheduleType = ScheduleType.DISTANCE_ONLY,
                intervalDistance = 5000,
                lastCompletedOdometer = 14000,
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        maintRepo.saveRecord(
            record = MaintenanceRecordEntity(
                vehicleId = vId,
                categoryId = catId,
                completionDateEpochDay = LocalDate.now().minusDays(10).toEpochDay(),
                createdAt = 0L,
                updatedAt = 0L
            ),
            newAttachments = emptyList(),
            removedAttachments = emptyList()
        )

        val state = viewModel.uiState.first {
            !it.isLoading && it.vehicles.isNotEmpty() && it.recentMaintenance.isNotEmpty()
        }
        assertEquals(1, state.vehicles.size)
        assertEquals(1, state.expiredDocuments.size)
        assertEquals(1, state.recentMaintenance.size)
    }
}
