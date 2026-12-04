package com.sahil.vehicletracker.ui.screens.maintenance

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.db.entities.AttachmentEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceCategoryEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.local.files.AttachmentCopyResult
import com.sahil.vehicletracker.data.local.files.AttachmentFolder
import com.sahil.vehicletracker.data.local.files.AttachmentManager
import com.sahil.vehicletracker.data.local.files.CopiedAttachment
import com.sahil.vehicletracker.data.repository.CategoryActionResult
import com.sahil.vehicletracker.data.repository.MaintenanceRepository
import com.sahil.vehicletracker.data.repository.VehicleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class AddEditMaintenanceRecordUiState(
    val recordId: Long = 0L,
    val vehicles: List<VehicleEntity> = emptyList(),
    val categories: List<MaintenanceCategoryEntity> = emptyList(),
    val selectedVehicleId: Long? = null,
    val selectedCategoryId: Long? = null,
    val completionDateEpochDay: Long = LocalDate.now().toEpochDay(),
    val odometerAtService: String = "",
    val cost: String = "",
    val workshopName: String = "",
    val partsReplaced: String = "",
    val notes: String = "",
    val existingAttachments: List<AttachmentEntity> = emptyList(),
    val pendingNewAttachments: List<CopiedAttachment> = emptyList(),
    val removedExistingAttachments: List<AttachmentEntity> = emptyList(),
    val validationError: String? = null,
    val attachmentError: String? = null,
    val customCategoryError: String? = null,
    val isSaving: Boolean = false,
    val savedRecordId: Long? = null
)

class AddEditMaintenanceRecordViewModel(
    private val recordId: Long,
    private val preselectedVehicleId: Long,
    private val preselectedCategoryId: Long,
    private val maintenanceRepository: MaintenanceRepository,
    private val vehicleRepository: VehicleRepository,
    private val attachmentManager: AttachmentManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditMaintenanceRecordUiState(recordId = recordId))
    val uiState: StateFlow<AddEditMaintenanceRecordUiState> = _uiState.asStateFlow()

    private var existingCreatedAt: Long = 0L

    init {
        viewModelScope.launch {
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
                        val defC = state.selectedCategoryId
                            ?: preselectedCategoryId.takeIf { it > 0L }
                            ?: cats.firstOrNull()?.id
                        state.copy(categories = cats, selectedCategoryId = defC)
                    }
                }
            }
        }

        if (recordId > 0L) {
            viewModelScope.launch {
                val rec = maintenanceRepository.getRecordById(recordId)
                val attachments = maintenanceRepository.getAttachmentsForRecord(recordId)
                if (rec != null) {
                    existingCreatedAt = rec.createdAt
                    _uiState.update {
                        it.copy(
                            selectedVehicleId = rec.vehicleId,
                            selectedCategoryId = rec.categoryId,
                            completionDateEpochDay = rec.completionDateEpochDay,
                            odometerAtService = rec.odometerAtService?.toString().orEmpty(),
                            cost = rec.cost?.toString().orEmpty(),
                            workshopName = rec.workshopName.orEmpty(),
                            partsReplaced = rec.partsReplaced.orEmpty(),
                            notes = rec.notes.orEmpty(),
                            existingAttachments = attachments
                        )
                    }
                }
            }
        }
    }

    fun onVehicleSelected(id: Long) = _uiState.update { it.copy(selectedVehicleId = id) }
    fun onCategorySelected(id: Long) = _uiState.update { it.copy(selectedCategoryId = id) }
    fun onDateChanged(epochDay: Long) = _uiState.update { it.copy(completionDateEpochDay = epochDay) }
    fun onOdometerChanged(value: String) =
        _uiState.update { it.copy(odometerAtService = value.filter(Char::isDigit), validationError = null) }
    fun onCostChanged(value: String) =
        _uiState.update { it.copy(cost = value.filter { ch -> ch.isDigit() || ch == '.' }, validationError = null) }
    fun onWorkshopChanged(value: String) = _uiState.update { it.copy(workshopName = value) }
    fun onPartsChanged(value: String) = _uiState.update { it.copy(partsReplaced = value) }
    fun onNotesChanged(value: String) = _uiState.update { it.copy(notes = value) }

    fun onAttachmentPicked(uri: Uri) {
        viewModelScope.launch {
            when (val res = attachmentManager.copyFromUri(
                uri = uri,
                folder = AttachmentFolder.RECEIPTS,
                allowedMimeTypes = AttachmentManager.SUPPORTED_DOCUMENT_MIMES
            )) {
                is AttachmentCopyResult.Success -> _uiState.update {
                    it.copy(pendingNewAttachments = it.pendingNewAttachments + res.attachment, attachmentError = null)
                }
                is AttachmentCopyResult.Error -> _uiState.update {
                    it.copy(attachmentError = res.message)
                }
            }
        }
    }

    fun removePendingAttachment(att: CopiedAttachment) {
        _uiState.update { it.copy(pendingNewAttachments = it.pendingNewAttachments - att) }
        viewModelScope.launch { attachmentManager.deleteFile(att.relativePath) }
    }

    fun removeExistingAttachment(att: AttachmentEntity) {
        _uiState.update {
            it.copy(
                existingAttachments = it.existingAttachments - att,
                removedExistingAttachments = it.removedExistingAttachments + att
            )
        }
    }

    fun addCustomCategory(name: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (val res = maintenanceRepository.addCustomCategory(name)) {
                is CategoryActionResult.Success -> {
                    _uiState.update { it.copy(selectedCategoryId = res.id, customCategoryError = null) }
                    onSuccess()
                }
                is CategoryActionResult.Error -> _uiState.update { it.copy(customCategoryError = res.message) }
            }
        }
    }

    fun clearCustomCategoryError() = _uiState.update { it.copy(customCategoryError = null) }

    fun saveRecord() {
        val state = _uiState.value
        val vId = state.selectedVehicleId
        val cId = state.selectedCategoryId
        if (vId == null || cId == null) {
            _uiState.update { it.copy(validationError = "Vehicle and maintenance category are required.") }
            return
        }

        val parsedOdo = if (state.odometerAtService.isBlank()) null else state.odometerAtService.toIntOrNull()
        val parsedCost = if (state.cost.isBlank()) null else state.cost.toDoubleOrNull()

        if (state.cost.isNotBlank() && (parsedCost == null || parsedCost < 0.0)) {
            _uiState.update { it.copy(validationError = "Enter a valid cost.") }
            return
        }

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val entity = MaintenanceRecordEntity(
                id = state.recordId,
                vehicleId = vId,
                categoryId = cId,
                completionDateEpochDay = state.completionDateEpochDay,
                odometerAtService = parsedOdo,
                cost = parsedCost,
                workshopName = state.workshopName.trim().ifEmpty { null },
                partsReplaced = state.partsReplaced.trim().ifEmpty { null },
                notes = state.notes.trim().ifEmpty { null },
                createdAt = existingCreatedAt,
                updatedAt = 0L
            )
            val savedId = maintenanceRepository.saveRecord(
                record = entity,
                newAttachments = state.pendingNewAttachments,
                removedAttachments = state.removedExistingAttachments
            )
            _uiState.update { it.copy(isSaving = false, savedRecordId = savedId) }
        }
    }

    companion object {
        fun factory(
            recordId: Long,
            preselectedVehicleId: Long,
            preselectedCategoryId: Long,
            maintenanceRepository: MaintenanceRepository,
            vehicleRepository: VehicleRepository,
            attachmentManager: AttachmentManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AddEditMaintenanceRecordViewModel(
                    recordId,
                    preselectedVehicleId,
                    preselectedCategoryId,
                    maintenanceRepository,
                    vehicleRepository,
                    attachmentManager
                ) as T
            }
        }
    }
}
