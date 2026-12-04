package com.sahil.vehicletracker.ui.screens.documents

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.db.entities.AttachmentEntity
import com.sahil.vehicletracker.data.local.db.entities.DocumentTypeEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.local.files.AttachmentCopyResult
import com.sahil.vehicletracker.data.local.files.AttachmentFolder
import com.sahil.vehicletracker.data.local.files.AttachmentManager
import com.sahil.vehicletracker.data.local.files.CopiedAttachment
import com.sahil.vehicletracker.data.repository.DocumentRepository
import com.sahil.vehicletracker.data.repository.DocumentTypeActionResult
import com.sahil.vehicletracker.data.repository.VehicleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddEditDocumentUiState(
    val documentId: Long = 0L,
    val vehicles: List<VehicleEntity> = emptyList(),
    val documentTypes: List<DocumentTypeEntity> = emptyList(),
    val selectedVehicleId: Long? = null,
    val selectedTypeId: Long? = null,
    val customTitle: String = "",
    val documentNumber: String = "",
    val issueDateEpochDay: Long? = null,
    val expiryDateEpochDay: Long? = null,
    val notes: String = "",
    val existingAttachments: List<AttachmentEntity> = emptyList(),
    val pendingNewAttachments: List<CopiedAttachment> = emptyList(),
    val removedExistingAttachments: List<AttachmentEntity> = emptyList(),
    val vehicleError: String? = null,
    val typeError: String? = null,
    val expiryDateError: String? = null,
    val attachmentError: String? = null,
    val customTypeError: String? = null,
    val isSaving: Boolean = false,
    val isLoading: Boolean = true,
    val savedDocumentId: Long? = null
)

class AddEditDocumentViewModel(
    private val documentId: Long,
    private val preselectedVehicleId: Long,
    private val documentRepository: DocumentRepository,
    private val vehicleRepository: VehicleRepository,
    private val attachmentManager: AttachmentManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditDocumentUiState(documentId = documentId))
    val uiState: StateFlow<AddEditDocumentUiState> = _uiState.asStateFlow()

    private var existingCreatedAt: Long = 0L

    init {
        viewModelScope.launch {
            launch {
                vehicleRepository.observeAllVehicles().collect { vehicles ->
                    _uiState.update { state ->
                        val defaultVehicle = state.selectedVehicleId
                            ?: preselectedVehicleId.takeIf { it > 0L }
                            ?: vehicles.firstOrNull()?.id
                        state.copy(vehicles = vehicles, selectedVehicleId = defaultVehicle)
                    }
                }
            }
            launch {
                documentRepository.observeDocumentTypes().collect { types ->
                    _uiState.update { state ->
                        val defaultType = state.selectedTypeId ?: types.firstOrNull()?.id
                        state.copy(documentTypes = types, selectedTypeId = defaultType)
                    }
                }
            }
        }

        if (documentId > 0L) {
            viewModelScope.launch {
                val doc = documentRepository.getDocumentById(documentId)
                val attachments = documentRepository.getAttachmentsForDocument(documentId)
                if (doc != null) {
                    existingCreatedAt = doc.createdAt
                    _uiState.update {
                        it.copy(
                            selectedVehicleId = doc.vehicleId,
                            selectedTypeId = doc.documentTypeId,
                            customTitle = doc.customTitle.orEmpty(),
                            documentNumber = doc.documentNumber.orEmpty(),
                            issueDateEpochDay = doc.issueDateEpochDay,
                            expiryDateEpochDay = doc.expiryDateEpochDay,
                            notes = doc.notes.orEmpty(),
                            existingAttachments = attachments,
                            isLoading = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        } else {
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun onVehicleSelected(vehicleId: Long) {
        _uiState.update { it.copy(selectedVehicleId = vehicleId, vehicleError = null) }
    }

    fun onTypeSelected(typeId: Long) {
        _uiState.update { it.copy(selectedTypeId = typeId, typeError = null) }
    }

    fun onCustomTitleChanged(value: String) {
        _uiState.update { it.copy(customTitle = value) }
    }

    fun onDocumentNumberChanged(value: String) {
        _uiState.update { it.copy(documentNumber = value) }
    }

    fun onIssueDateChanged(epochDay: Long?) {
        _uiState.update { it.copy(issueDateEpochDay = epochDay) }
    }

    fun onExpiryDateChanged(epochDay: Long) {
        _uiState.update { it.copy(expiryDateEpochDay = epochDay, expiryDateError = null) }
    }

    fun onNotesChanged(value: String) {
        _uiState.update { it.copy(notes = value) }
    }

    fun onAttachmentPicked(uri: Uri) {
        viewModelScope.launch {
            when (val result = attachmentManager.copyFromUri(
                uri = uri,
                folder = AttachmentFolder.DOCUMENTS,
                allowedMimeTypes = AttachmentManager.SUPPORTED_DOCUMENT_MIMES
            )) {
                is AttachmentCopyResult.Success -> {
                    _uiState.update {
                        it.copy(
                            pendingNewAttachments = it.pendingNewAttachments + result.attachment,
                            attachmentError = null
                        )
                    }
                }
                is AttachmentCopyResult.Error -> {
                    _uiState.update { it.copy(attachmentError = result.message) }
                }
            }
        }
    }

    fun removePendingAttachment(attachment: CopiedAttachment) {
        _uiState.update {
            it.copy(pendingNewAttachments = it.pendingNewAttachments - attachment)
        }
        viewModelScope.launch {
            attachmentManager.deleteFile(attachment.relativePath)
        }
    }

    fun removeExistingAttachment(attachment: AttachmentEntity) {
        _uiState.update {
            it.copy(
                existingAttachments = it.existingAttachments - attachment,
                removedExistingAttachments = it.removedExistingAttachments + attachment
            )
        }
    }

    fun addCustomDocumentType(name: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (val result = documentRepository.addCustomDocumentType(name)) {
                is DocumentTypeActionResult.Success -> {
                    _uiState.update {
                        it.copy(selectedTypeId = result.id, customTypeError = null, typeError = null)
                    }
                    onSuccess()
                }
                is DocumentTypeActionResult.Error -> {
                    _uiState.update { it.copy(customTypeError = result.message) }
                }
            }
        }
    }

    fun clearCustomTypeError() {
        _uiState.update { it.copy(customTypeError = null) }
    }

    fun saveDocument() {
        val state = _uiState.value
        var hasError = false
        val vId = state.selectedVehicleId
        val tId = state.selectedTypeId
        val exp = state.expiryDateEpochDay

        if (vId == null) {
            _uiState.update { it.copy(vehicleError = "Please select a vehicle") }
            hasError = true
        }
        if (tId == null) {
            _uiState.update { it.copy(typeError = "Please select a document type") }
            hasError = true
        }
        if (exp == null) {
            _uiState.update { it.copy(expiryDateError = "Expiry date is required") }
            hasError = true
        }
        if (hasError || vId == null || tId == null || exp == null) return

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val entity = VehicleDocumentEntity(
                id = state.documentId,
                vehicleId = vId,
                documentTypeId = tId,
                customTitle = state.customTitle.trim().ifEmpty { null },
                documentNumber = state.documentNumber.trim().ifEmpty { null },
                issueDateEpochDay = state.issueDateEpochDay,
                expiryDateEpochDay = exp,
                notes = state.notes.trim().ifEmpty { null },
                createdAt = existingCreatedAt,
                updatedAt = 0L
            )
            val savedId = documentRepository.saveDocument(
                document = entity,
                newAttachments = state.pendingNewAttachments,
                removedAttachments = state.removedExistingAttachments
            )
            _uiState.update { it.copy(isSaving = false, savedDocumentId = savedId) }
        }
    }

    companion object {
        fun factory(
            documentId: Long,
            preselectedVehicleId: Long,
            documentRepository: DocumentRepository,
            vehicleRepository: VehicleRepository,
            attachmentManager: AttachmentManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AddEditDocumentViewModel(
                    documentId,
                    preselectedVehicleId,
                    documentRepository,
                    vehicleRepository,
                    attachmentManager
                ) as T
            }
        }
    }
}
