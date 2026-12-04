package com.sahil.vehicletracker.ui.screens.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceCategoryEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.repository.MaintenanceRepository
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.logic.MaintenanceDueCalculator
import com.sahil.vehicletracker.domain.logic.MaintenanceDueInfo
import com.sahil.vehicletracker.domain.model.DistanceUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ScheduleItem(
    val schedule: MaintenanceScheduleEntity,
    val vehicleName: String,
    val categoryName: String,
    val currentOdometer: Int?,
    val dueInfo: MaintenanceDueInfo
)

data class RecordItem(
    val record: MaintenanceRecordEntity,
    val vehicleName: String,
    val categoryName: String
)

data class MaintenanceOverviewUiState(
    val schedules: List<ScheduleItem> = emptyList(),
    val records: List<RecordItem> = emptyList(),
    val vehicles: List<VehicleEntity> = emptyList(),
    val categories: List<MaintenanceCategoryEntity> = emptyList(),
    val selectedVehicleId: Long? = null,
    val selectedCategoryId: Long? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val isLoading: Boolean = true
)

class MaintenanceOverviewViewModel(
    maintenanceRepository: MaintenanceRepository,
    vehicleRepository: VehicleRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    private val selectedVehicleId = MutableStateFlow<Long?>(null)
    private val selectedCategoryId = MutableStateFlow<Long?>(null)

    private val baseFlow = combine(
        maintenanceRepository.observeAllSchedules(),
        maintenanceRepository.observeAllRecords(),
        vehicleRepository.observeAllVehicles(),
        maintenanceRepository.observeCategories(),
        preferencesManager.preferencesFlow
    ) { schedules, records, vehicles, categories, prefs ->
        val vehicleMap = vehicles.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }

        val scheduleItems = schedules.map { sched ->
            val v = vehicleMap[sched.vehicleId]
            ScheduleItem(
                schedule = sched,
                vehicleName = v?.nickname ?: "Vehicle",
                categoryName = categoryMap[sched.categoryId]?.name ?: "Maintenance",
                currentOdometer = v?.currentOdometer,
                dueInfo = MaintenanceDueCalculator.evaluate(
                    schedule = sched,
                    currentOdometer = v?.currentOdometer,
                    advanceDaysThreshold = prefs.maintenanceAdvanceDays.maxOrNull() ?: 15,
                    advanceDistanceThreshold = prefs.maintenanceAdvanceDistance
                )
            )
        }

        val recordItems = records.map { rec ->
            RecordItem(
                record = rec,
                vehicleName = vehicleMap[rec.vehicleId]?.nickname ?: "Vehicle",
                categoryName = categoryMap[rec.categoryId]?.name ?: "Maintenance"
            )
        }

        MaintenanceOverviewUiState(
            schedules = scheduleItems,
            records = recordItems,
            vehicles = vehicles,
            categories = categories,
            distanceUnit = prefs.distanceUnit,
            isLoading = false
        )
    }

    val uiState: StateFlow<MaintenanceOverviewUiState> = combine(
        baseFlow,
        selectedVehicleId,
        selectedCategoryId
    ) { base, vId, cId ->
        base.copy(
            schedules = base.schedules.filter {
                (vId == null || it.schedule.vehicleId == vId) &&
                    (cId == null || it.schedule.categoryId == cId)
            },
            records = base.records.filter {
                (vId == null || it.record.vehicleId == vId) &&
                    (cId == null || it.record.categoryId == cId)
            },
            selectedVehicleId = vId,
            selectedCategoryId = cId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MaintenanceOverviewUiState()
    )

    fun onVehicleFilterSelected(vehicleId: Long?) {
        selectedVehicleId.value = vehicleId
    }

    fun onCategoryFilterSelected(categoryId: Long?) {
        selectedCategoryId.value = categoryId
    }

    companion object {
        fun factory(
            maintenanceRepository: MaintenanceRepository,
            vehicleRepository: VehicleRepository,
            preferencesManager: PreferencesManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MaintenanceOverviewViewModel(
                    maintenanceRepository,
                    vehicleRepository,
                    preferencesManager
                ) as T
            }
        }
    }
}
