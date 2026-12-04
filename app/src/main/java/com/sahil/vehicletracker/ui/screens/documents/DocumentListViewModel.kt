package com.sahil.vehicletracker.ui.screens.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.entities.DocumentTypeEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.repository.DocumentRepository
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.logic.DocumentStatus
import com.sahil.vehicletracker.domain.logic.DocumentStatusCalculator
import com.sahil.vehicletracker.domain.logic.DocumentStatusInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DocumentListItem(
    val document: VehicleDocumentEntity,
    val vehicleName: String,
    val typeName: String,
    val statusInfo: DocumentStatusInfo
)

data class DocumentListUiState(
    val items: List<DocumentListItem> = emptyList(),
    val vehicles: List<VehicleEntity> = emptyList(),
    val documentTypes: List<DocumentTypeEntity> = emptyList(),
    val selectedVehicleId: Long? = null,
    val selectedStatus: DocumentStatus? = null,
    val selectedTypeId: Long? = null,
    val isLoading: Boolean = true
)

class DocumentListViewModel(
    initialVehicleId: Long?,
    documentRepository: DocumentRepository,
    vehicleRepository: VehicleRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    private val selectedVehicleId = MutableStateFlow(initialVehicleId)
    private val selectedStatus = MutableStateFlow<DocumentStatus?>(null)
    private val selectedTypeId = MutableStateFlow<Long?>(null)

    private val baseDataFlow = combine(
        documentRepository.observeAllDocuments(),
        vehicleRepository.observeAllVehicles(),
        documentRepository.observeDocumentTypes(),
        preferencesManager.preferencesFlow
    ) { docs, vehicles, types, prefs ->
        val vehicleMap = vehicles.associateBy { it.id }
        val typeMap = types.associateBy { it.id }
        val mapped = docs.map { doc ->
            DocumentListItem(
                document = doc,
                vehicleName = vehicleMap[doc.vehicleId]?.nickname ?: "Unknown Vehicle",
                typeName = typeMap[doc.documentTypeId]?.name ?: "Document",
                statusInfo = DocumentStatusCalculator.evaluate(
                    expiryDateEpochDay = doc.expiryDateEpochDay,
                    expiringSoonThresholdDays = prefs.documentExpiringSoonThresholdDays
                )
            )
        }
        Triple(mapped, vehicles, types)
    }

    val uiState: StateFlow<DocumentListUiState> = combine(
        baseDataFlow,
        selectedVehicleId,
        selectedStatus,
        selectedTypeId
    ) { (allItems, vehicles, types), filterVehicleId, filterStatus, filterTypeId ->
        val filtered = allItems.filter { item ->
            (filterVehicleId == null || item.document.vehicleId == filterVehicleId) &&
                (filterStatus == null || item.statusInfo.status == filterStatus) &&
                (filterTypeId == null || item.document.documentTypeId == filterTypeId)
        }
        DocumentListUiState(
            items = filtered,
            vehicles = vehicles,
            documentTypes = types,
            selectedVehicleId = filterVehicleId,
            selectedStatus = filterStatus,
            selectedTypeId = filterTypeId,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DocumentListUiState()
    )

    fun onVehicleFilterSelected(vehicleId: Long?) {
        selectedVehicleId.value = vehicleId
    }

    fun onStatusFilterSelected(status: DocumentStatus?) {
        selectedStatus.value = status
    }

    fun onTypeFilterSelected(typeId: Long?) {
        selectedTypeId.value = typeId
    }

    companion object {
        fun factory(
            initialVehicleId: Long?,
            documentRepository: DocumentRepository,
            vehicleRepository: VehicleRepository,
            preferencesManager: PreferencesManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DocumentListViewModel(
                    initialVehicleId,
                    documentRepository,
                    vehicleRepository,
                    preferencesManager
                ) as T
            }
        }
    }
}
