package com.sahil.vehicletracker.ui.screens.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.entities.AttachmentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.repository.DocumentRepository
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.logic.DocumentStatusCalculator
import com.sahil.vehicletracker.domain.logic.DocumentStatusInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DocumentDetailUiState(
    val document: VehicleDocumentEntity? = null,
    val vehicleName: String = "",
    val typeName: String = "",
    val statusInfo: DocumentStatusInfo? = null,
    val attachments: List<AttachmentEntity> = emptyList(),
    val isLoading: Boolean = true,
    val showDeleteDialog: Boolean = false,
    val isDeleted: Boolean = false
)

class DocumentDetailViewModel(
    private val documentId: Long,
    private val documentRepository: DocumentRepository,
    vehicleRepository: VehicleRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    private val showDeleteDialog = MutableStateFlow(false)
    private val isDeleted = MutableStateFlow(false)

    val uiState: StateFlow<DocumentDetailUiState> = combine(
        documentRepository.observeDocumentById(documentId),
        documentRepository.observeAttachmentsForDocument(documentId),
        vehicleRepository.observeAllVehicles(),
        documentRepository.observeDocumentTypes(),
        preferencesManager.preferencesFlow
    ) { doc, attachments, vehicles, types, prefs ->
        if (doc == null) {
            DocumentDetailUiState(isLoading = false)
        } else {
            val vehicleName = vehicles.firstOrNull { it.id == doc.vehicleId }?.nickname ?: "Vehicle"
            val typeName = types.firstOrNull { it.id == doc.documentTypeId }?.name ?: "Document"
            val statusInfo = DocumentStatusCalculator.evaluate(
                expiryDateEpochDay = doc.expiryDateEpochDay,
                expiringSoonThresholdDays = prefs.documentExpiringSoonThresholdDays
            )
            DocumentDetailUiState(
                document = doc,
                vehicleName = vehicleName,
                typeName = typeName,
                statusInfo = statusInfo,
                attachments = attachments,
                isLoading = false
            )
        }
    }.combine(showDeleteDialog) { state, showDialog ->
        state.copy(showDeleteDialog = showDialog)
    }.combine(isDeleted) { state, deleted ->
        state.copy(isDeleted = deleted)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DocumentDetailUiState()
    )

    fun requestDelete() {
        showDeleteDialog.value = true
    }

    fun dismissDelete() {
        showDeleteDialog.value = false
    }

    fun confirmDelete() {
        val doc = uiState.value.document ?: return
        viewModelScope.launch {
            documentRepository.deleteDocument(doc)
            showDeleteDialog.value = false
            isDeleted.value = true
        }
    }

    companion object {
        fun factory(
            documentId: Long,
            documentRepository: DocumentRepository,
            vehicleRepository: VehicleRepository,
            preferencesManager: PreferencesManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DocumentDetailViewModel(
                    documentId,
                    documentRepository,
                    vehicleRepository,
                    preferencesManager
                ) as T
            }
        }
    }
}
