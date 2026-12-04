package com.sahil.vehicletracker.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.repository.DocumentRepository
import com.sahil.vehicletracker.data.repository.MaintenanceRepository
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.logic.DocumentStatus
import com.sahil.vehicletracker.domain.logic.DocumentStatusCalculator
import com.sahil.vehicletracker.domain.logic.MaintenanceDueCalculator
import com.sahil.vehicletracker.domain.logic.MaintenanceDueStatus
import com.sahil.vehicletracker.domain.logic.VehicleStatusCalculator
import com.sahil.vehicletracker.domain.logic.VehicleStatusOverview
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.ui.screens.documents.DocumentListItem
import com.sahil.vehicletracker.ui.screens.maintenance.RecordItem
import com.sahil.vehicletracker.ui.screens.maintenance.ScheduleItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class VehicleAspectStatus {
    UP_TO_DATE,
    ATTENTION_NEEDED,
    OVERDUE
}

data class DashboardVehicleSummary(
    val vehicle: VehicleEntity,
    val statusOverview: VehicleStatusOverview,
    val documentStatus: VehicleAspectStatus,
    val maintenanceStatus: VehicleAspectStatus,
    val expiredDocCount: Int,
    val expiringDocCount: Int,
    val overdueMaintCount: Int,
    val dueSoonMaintCount: Int
)

data class DashboardUiState(
    val vehicles: List<VehicleEntity> = emptyList(),
    val vehicleSummaries: List<DashboardVehicleSummary> = emptyList(),
    val expiredDocuments: List<DocumentListItem> = emptyList(),
    val upcomingDocuments: List<DocumentListItem> = emptyList(),
    val overdueMaintenance: List<ScheduleItem> = emptyList(),
    val upcomingMaintenance: List<ScheduleItem> = emptyList(),
    val recentMaintenance: List<RecordItem> = emptyList(),
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val isLoading: Boolean = true
) {
    val overdueCount: Int
        get() = expiredDocuments.size + overdueMaintenance.size

    val upcomingCount: Int
        get() = upcomingDocuments.size + upcomingMaintenance.size

    val totalAttentionCount: Int
        get() = overdueCount + upcomingCount
}

class DashboardViewModel(
    vehicleRepository: VehicleRepository,
    documentRepository: DocumentRepository,
    maintenanceRepository: MaintenanceRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    private val docsFlow = combine(
        documentRepository.observeAllDocuments(),
        documentRepository.observeDocumentTypes()
    ) { docs, types -> docs to types }

    private val maintFlow = combine(
        maintenanceRepository.observeAllSchedules(),
        maintenanceRepository.observeAllRecords(),
        maintenanceRepository.observeCategories()
    ) { schedules, records, cats -> Triple(schedules, records, cats) }

    val uiState: StateFlow<DashboardUiState> = combine(
        vehicleRepository.observeAllVehicles(),
        docsFlow,
        maintFlow,
        preferencesManager.preferencesFlow
    ) { vehicles, (docs, docTypes), (schedules, records, categories), prefs ->
        val vehicleMap = vehicles.associateBy { it.id }
        val docTypeMap = docTypes.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }

        val docItems = docs.map { doc ->
            DocumentListItem(
                document = doc,
                vehicleName = vehicleMap[doc.vehicleId]?.nickname ?: "Vehicle",
                typeName = docTypeMap[doc.documentTypeId]?.name ?: "Document",
                statusInfo = DocumentStatusCalculator.evaluate(
                    expiryDateEpochDay = doc.expiryDateEpochDay,
                    expiringSoonThresholdDays = prefs.documentExpiringSoonThresholdDays
                )
            )
        }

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

        val docsByVehicle = docItems.groupBy { it.document.vehicleId }
        val schedulesByVehicle = scheduleItems.groupBy { it.schedule.vehicleId }
        val recordsByVehicle = records.groupBy { it.vehicleId }

        val vehicleSummaries = vehicles.map { vehicle ->
            val vDocs = docsByVehicle[vehicle.id].orEmpty()
            val vScheds = schedulesByVehicle[vehicle.id].orEmpty()
            val vRecords = recordsByVehicle[vehicle.id].orEmpty()

            val overview = VehicleStatusCalculator.evaluate(
                documentStatuses = vDocs.map { it.statusInfo },
                maintenanceStatuses = vScheds.map { it.dueInfo },
                records = vRecords,
                categoryNamesById = categoryMap.mapValues { it.value.name }
            )

            val docStatus = when {
                overview.expiredDocumentCount > 0 -> VehicleAspectStatus.OVERDUE
                overview.upcomingDocumentCount > 0 -> VehicleAspectStatus.ATTENTION_NEEDED
                else -> VehicleAspectStatus.UP_TO_DATE
            }

            val maintStatus = when {
                overview.overdueMaintenanceCount > 0 -> VehicleAspectStatus.OVERDUE
                overview.dueSoonMaintenanceCount > 0 -> VehicleAspectStatus.ATTENTION_NEEDED
                else -> VehicleAspectStatus.UP_TO_DATE
            }

            DashboardVehicleSummary(
                vehicle = vehicle,
                statusOverview = overview,
                documentStatus = docStatus,
                maintenanceStatus = maintStatus,
                expiredDocCount = overview.expiredDocumentCount,
                expiringDocCount = overview.upcomingDocumentCount,
                overdueMaintCount = overview.overdueMaintenanceCount,
                dueSoonMaintCount = overview.dueSoonMaintenanceCount
            )
        }

        val recentRecords = records.take(5).map { rec ->
            RecordItem(
                record = rec,
                vehicleName = vehicleMap[rec.vehicleId]?.nickname ?: "Vehicle",
                categoryName = categoryMap[rec.categoryId]?.name ?: "Maintenance"
            )
        }

        DashboardUiState(
            vehicles = vehicles,
            vehicleSummaries = vehicleSummaries,
            expiredDocuments = docItems.filter { it.statusInfo.status == DocumentStatus.EXPIRED },
            upcomingDocuments = docItems.filter { it.statusInfo.status == DocumentStatus.EXPIRING_SOON },
            overdueMaintenance = scheduleItems.filter { it.dueInfo.status == MaintenanceDueStatus.OVERDUE },
            upcomingMaintenance = scheduleItems.filter { it.dueInfo.status == MaintenanceDueStatus.DUE_SOON },
            recentMaintenance = recentRecords,
            distanceUnit = prefs.distanceUnit,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    companion object {
        fun factory(
            vehicleRepository: VehicleRepository,
            documentRepository: DocumentRepository,
            maintenanceRepository: MaintenanceRepository,
            preferencesManager: PreferencesManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(
                    vehicleRepository,
                    documentRepository,
                    maintenanceRepository,
                    preferencesManager
                ) as T
            }
        }
    }
}
