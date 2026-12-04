package com.sahil.vehicletracker.ui.screens.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceCategoryEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.repository.CategoryActionResult
import com.sahil.vehicletracker.data.repository.MaintenanceRepository
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.domain.model.ScheduleType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MaintenanceScheduleConfigUiState(
    val scheduleId: Long = 0L,
    val vehicles: List<VehicleEntity> = emptyList(),
    val categories: List<MaintenanceCategoryEntity> = emptyList(),
    val selectedVehicleId: Long? = null,
    val selectedCategoryId: Long? = null,
    val scheduleType: ScheduleType = ScheduleType.COMBINED,
    val intervalMonths: String = "6",
    val intervalDays: String = "",
    val intervalDistance: String = "5000",
    val isEnabled: Boolean = true,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val intervalError: String? = null,
    val customCategoryError: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val isDeleted: Boolean = false
)

class MaintenanceScheduleConfigViewModel(
    private val scheduleId: Long,
    private val preselectedVehicleId: Long,
    private val maintenanceRepository: MaintenanceRepository,
    private val vehicleRepository: VehicleRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MaintenanceScheduleConfigUiState(scheduleId = scheduleId))
    val uiState: StateFlow<MaintenanceScheduleConfigUiState> = _uiState.asStateFlow()

    private var loadedSchedule: MaintenanceScheduleEntity? = null

    init {
        viewModelScope.launch {
            launch {
                preferencesManager.preferencesFlow.collect { prefs ->
                    _uiState.update { it.copy(distanceUnit = prefs.distanceUnit) }
                }
            }
            launch {
                vehicleRepository.observeAllVehicles().collect { vehicles ->
                    _uiState.update { state ->
                        val defV = state.selectedVehicleId
                            ?: preselectedVehicleId.takeIf { it > 0L }
                            ?: vehicles.firstOrNull()?.id
                        state.copy(vehicles = vehicles, selectedVehicleId = defV)
                    }
                }
            }
            launch {
                maintenanceRepository.observeCategories().collect { cats ->
                    _uiState.update { state ->
                        val defC = state.selectedCategoryId ?: cats.firstOrNull()?.id
                        state.copy(categories = cats, selectedCategoryId = defC)
                    }
                }
            }
        }

        if (scheduleId > 0L) {
            viewModelScope.launch {
                val sched = maintenanceRepository.getScheduleById(scheduleId)
                if (sched != null) {
                    loadedSchedule = sched
                    _uiState.update {
                        it.copy(
                            selectedVehicleId = sched.vehicleId,
                            selectedCategoryId = sched.categoryId,
                            scheduleType = sched.scheduleType,
                            intervalMonths = sched.intervalMonths?.toString().orEmpty(),
                            intervalDays = sched.intervalDays?.toString().orEmpty(),
                            intervalDistance = sched.intervalDistance?.toString().orEmpty(),
                            isEnabled = sched.isEnabled
                        )
                    }
                }
            }
        }
    }

    fun onVehicleSelected(id: Long) {
        _uiState.update { it.copy(selectedVehicleId = id) }
    }

    fun onCategorySelected(id: Long) {
        _uiState.update { it.copy(selectedCategoryId = id) }
    }

    fun onScheduleTypeSelected(type: ScheduleType) {
        _uiState.update { it.copy(scheduleType = type, intervalError = null) }
    }

    fun onIntervalMonthsChanged(value: String) {
        _uiState.update { it.copy(intervalMonths = value.filter(Char::isDigit), intervalError = null) }
    }

    fun onIntervalDaysChanged(value: String) {
        _uiState.update { it.copy(intervalDays = value.filter(Char::isDigit), intervalError = null) }
    }

    fun onIntervalDistanceChanged(value: String) {
        _uiState.update { it.copy(intervalDistance = value.filter(Char::isDigit), intervalError = null) }
    }

    fun onEnabledChanged(enabled: Boolean) {
        _uiState.update { it.copy(isEnabled = enabled) }
    }

    fun addCustomCategory(name: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (val res = maintenanceRepository.addCustomCategory(name)) {
                is CategoryActionResult.Success -> {
                    _uiState.update { it.copy(selectedCategoryId = res.id, customCategoryError = null) }
                    onSuccess()
                }
                is CategoryActionResult.Error -> {
                    _uiState.update { it.copy(customCategoryError = res.message) }
                }
            }
        }
    }

    fun clearCustomCategoryError() {
        _uiState.update { it.copy(customCategoryError = null) }
    }

    fun saveSchedule() {
        val state = _uiState.value
        val vId = state.selectedVehicleId ?: return
        val cId = state.selectedCategoryId ?: return

        val months = state.intervalMonths.toIntOrNull()
        val days = state.intervalDays.toIntOrNull()
        val distance = state.intervalDistance.toIntOrNull()

        val needsDate = state.scheduleType != ScheduleType.DISTANCE_ONLY
        val needsDistance = state.scheduleType != ScheduleType.DATE_ONLY

        if (needsDate && (months ?: 0) <= 0 && (days ?: 0) <= 0) {
            _uiState.update { it.copy(intervalError = "Enter a date interval (months or days > 0).") }
            return
        }
        if (needsDistance && (distance ?: 0) <= 0) {
            _uiState.update { it.copy(intervalError = "Enter a distance interval > 0.") }
            return
        }

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val base = loadedSchedule
            val entity = MaintenanceScheduleEntity(
                id = state.scheduleId,
                vehicleId = vId,
                categoryId = cId,
                scheduleType = state.scheduleType,
                intervalMonths = if (needsDate) months else null,
                intervalDays = if (needsDate) days else null,
                intervalDistance = if (needsDistance) distance else null,
                lastCompletedDateEpochDay = base?.lastCompletedDateEpochDay,
                lastCompletedOdometer = base?.lastCompletedOdometer,
                isEnabled = state.isEnabled,
                createdAt = base?.createdAt ?: 0L,
                updatedAt = 0L
            )
            maintenanceRepository.saveSchedule(entity)
            _uiState.update { it.copy(isSaving = false, isSaved = true) }
        }
    }

    fun deleteSchedule() {
        val sched = loadedSchedule ?: return
        viewModelScope.launch {
            maintenanceRepository.deleteSchedule(sched)
            _uiState.update { it.copy(isDeleted = true) }
        }
    }

    companion object {
        fun factory(
            scheduleId: Long,
            preselectedVehicleId: Long,
            maintenanceRepository: MaintenanceRepository,
            vehicleRepository: VehicleRepository,
            preferencesManager: PreferencesManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MaintenanceScheduleConfigViewModel(
                    scheduleId,
                    preselectedVehicleId,
                    maintenanceRepository,
                    vehicleRepository,
                    preferencesManager
                ) as T
            }
        }
    }
}
