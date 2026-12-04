package com.sahil.vehicletracker.ui.screens.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.entities.AttachmentEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.repository.MaintenanceRepository
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.model.DistanceUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MaintenanceDetailUiState(
    val record: MaintenanceRecordEntity? = null,
    val vehicleName: String = "",
    val categoryName: String = "",
    val attachments: List<AttachmentEntity> = emptyList(),
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val isLoading: Boolean = true,
    val showDeleteDialog: Boolean = false,
    val isDeleted: Boolean = false
)

class MaintenanceDetailViewModel(
    recordId: Long,
    private val maintenanceRepository: MaintenanceRepository,
    vehicleRepository: VehicleRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    private val showDeleteDialog = MutableStateFlow(false)
    private val isDeleted = MutableStateFlow(false)

    val uiState: StateFlow<MaintenanceDetailUiState> = combine(
        maintenanceRepository.observeRecordById(recordId),
        maintenanceRepository.observeAttachmentsForRecord(recordId),
        vehicleRepository.observeAllVehicles(),
        maintenanceRepository.observeCategories(),
        preferencesManager.preferencesFlow
    ) { rec, attachments, vehicles, categories, prefs ->
        if (rec == null) {
            MaintenanceDetailUiState(isLoading = false)
        } else {
            MaintenanceDetailUiState(
                record = rec,
                vehicleName = vehicles.firstOrNull { it.id == rec.vehicleId }?.nickname ?: "Vehicle",
                categoryName = categories.firstOrNull { it.id == rec.categoryId }?.name ?: "Service",
                attachments = attachments,
                distanceUnit = prefs.distanceUnit,
                isLoading = false
            )
        }
    }.combine(showDeleteDialog) { state, show ->
        state.copy(showDeleteDialog = show)
    }.combine(isDeleted) { state, deleted ->
        state.copy(isDeleted = deleted)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MaintenanceDetailUiState()
    )

    fun requestDelete() { showDeleteDialog.value = true }
    fun dismissDelete() { showDeleteDialog.value = false }

    fun confirmDelete() {
        val rec = uiState.value.record ?: return
        viewModelScope.launch {
            maintenanceRepository.deleteRecord(rec)
            showDeleteDialog.value = false
            isDeleted.value = true
        }
    }

    companion object {
        fun factory(
            recordId: Long,
            maintenanceRepository: MaintenanceRepository,
            vehicleRepository: VehicleRepository,
            preferencesManager: PreferencesManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MaintenanceDetailViewModel(
                    recordId,
                    maintenanceRepository,
                    vehicleRepository,
                    preferencesManager
                ) as T
            }
        }
    }
}
