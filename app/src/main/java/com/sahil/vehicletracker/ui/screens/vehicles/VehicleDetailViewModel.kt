package com.sahil.vehicletracker.ui.screens.vehicles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.repository.DocumentRepository
import com.sahil.vehicletracker.data.repository.MaintenanceRepository
import com.sahil.vehicletracker.data.repository.VehicleDeletionImpact
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.logic.DocumentStatusCalculator
import com.sahil.vehicletracker.domain.logic.MaintenanceDueCalculator
import com.sahil.vehicletracker.domain.logic.MaintenanceTimelineBuilder
import com.sahil.vehicletracker.domain.logic.TimelineEvent
import com.sahil.vehicletracker.domain.logic.TimelineEventState
import com.sahil.vehicletracker.domain.logic.VehicleStatusCalculator
import com.sahil.vehicletracker.domain.logic.VehicleStatusOverview
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.ui.screens.documents.DocumentListItem
import com.sahil.vehicletracker.ui.screens.maintenance.RecordItem
import com.sahil.vehicletracker.ui.screens.maintenance.ScheduleItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TimelineFilterState(
    val category: String? = null,
    val state: TimelineEventState? = null,
    val startEpochDay: Long? = null,
    val endEpochDay: Long? = null
)

data class VehicleDetailUiState(
    val vehicle: VehicleEntity? = null,
    val statusOverview: VehicleStatusOverview? = null,
    val documents: List<DocumentListItem> = emptyList(),
    val schedules: List<ScheduleItem> = emptyList(),
    val records: List<RecordItem> = emptyList(),
    val timelineEvents: List<TimelineEvent> = emptyList(),
    val availableTimelineCategories: List<String> = emptyList(),
    val timelineFilter: TimelineFilterState = TimelineFilterState(),
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val isLoading: Boolean = true,
    val deletionImpact: VehicleDeletionImpact? = null,
    val isDeleted: Boolean = false
)

class VehicleDetailViewModel(
    private val vehicleId: Long,
    private val vehicleRepository: VehicleRepository,
    documentRepository: DocumentRepository,
    maintenanceRepository: MaintenanceRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    private val deletionImpact = MutableStateFlow<VehicleDeletionImpact?>(null)
    private val isDeleted = MutableStateFlow(false)
    private val timelineFilter = MutableStateFlow(TimelineFilterState())

    private val docsFlow = combine(
        documentRepository.observeDocumentsForVehicle(vehicleId),
        documentRepository.observeDocumentTypes()
    ) { docs, types -> docs to types }

    private val maintFlow = combine(
        maintenanceRepository.observeSchedulesForVehicle(vehicleId),
        maintenanceRepository.observeRecordsForVehicle(vehicleId),
        maintenanceRepository.observeCategories()
    ) { schedules, records, categories -> Triple(schedules, records, categories) }

    private val baseFlow = combine(
        vehicleRepository.observeVehicleById(vehicleId),
        docsFlow,
        maintFlow,
        preferencesManager.preferencesFlow,
        timelineFilter
    ) { vehicle, (docs, types), (schedules, records, categories), prefs, filter ->
        val vName = vehicle?.nickname ?: ""
        val typeMap = types.associateBy { it.id }
        val catMap = categories.associateBy { it.id }
        val catNamesById = catMap.mapValues { it.value.name }
        val typeNamesById = typeMap.mapValues { it.value.name }

        val docItems = docs.map { doc ->
            DocumentListItem(
                document = doc,
                vehicleName = vName,
                typeName = typeNamesById[doc.documentTypeId] ?: "Document",
                statusInfo = DocumentStatusCalculator.evaluate(
                    expiryDateEpochDay = doc.expiryDateEpochDay,
                    expiringSoonThresholdDays = prefs.documentExpiringSoonThresholdDays
                )
            )
        }

        val scheduleItems = schedules.map { sched ->
            ScheduleItem(
                schedule = sched,
                vehicleName = vName,
                categoryName = catNamesById[sched.categoryId] ?: "Maintenance",
                currentOdometer = vehicle?.currentOdometer,
                dueInfo = MaintenanceDueCalculator.evaluate(
                    schedule = sched,
                    currentOdometer = vehicle?.currentOdometer,
                    advanceDaysThreshold = prefs.maintenanceAdvanceDays.maxOrNull() ?: 15,
                    advanceDistanceThreshold = prefs.maintenanceAdvanceDistance
                )
            )
        }

        val recordItems = records.map { rec ->
            RecordItem(
                record = rec,
                vehicleName = vName,
                categoryName = catNamesById[rec.categoryId] ?: "Maintenance"
            )
        }

        val statusOverview = if (vehicle != null) {
            VehicleStatusCalculator.evaluate(
                documentStatuses = docItems.map { it.statusInfo },
                maintenanceStatuses = scheduleItems.map { it.dueInfo },
                records = records,
                categoryNamesById = catNamesById
            )
        } else null

        val allTimeline = MaintenanceTimelineBuilder.build(
            documents = docs,
            docTypeNamesById = typeNamesById,
            schedules = schedules,
            categoryNamesById = catNamesById,
            records = records,
            currentOdometer = vehicle?.currentOdometer,
            prefs = prefs
        )
        val availableCategories = allTimeline.map { it.categoryName }.distinct().sorted()
        val filteredTimeline = MaintenanceTimelineBuilder.filter(
            events = allTimeline,
            categoryFilter = filter.category,
            stateFilter = filter.state,
            startDateEpochDay = filter.startEpochDay,
            endDateEpochDay = filter.endEpochDay
        )

        VehicleDetailUiState(
            vehicle = vehicle,
            statusOverview = statusOverview,
            documents = docItems,
            schedules = scheduleItems,
            records = recordItems,
            timelineEvents = filteredTimeline,
            availableTimelineCategories = availableCategories,
            timelineFilter = filter,
            distanceUnit = prefs.distanceUnit,
            isLoading = false
        )
    }

    val uiState: StateFlow<VehicleDetailUiState> = combine(
        baseFlow,
        deletionImpact,
        isDeleted
    ) { base, impact, deleted ->
        base.copy(deletionImpact = impact, isDeleted = deleted)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VehicleDetailUiState()
    )

    fun setTimelineCategory(category: String?) {
        timelineFilter.value = timelineFilter.value.copy(category = category)
    }

    fun setTimelineState(state: TimelineEventState?) {
        timelineFilter.value = timelineFilter.value.copy(state = state)
    }

    fun setTimelineDateRange(startEpochDay: Long?, endEpochDay: Long?) {
        timelineFilter.value = timelineFilter.value.copy(
            startEpochDay = startEpochDay,
            endEpochDay = endEpochDay
        )
    }

    fun requestDeleteConfirmation() {
        viewModelScope.launch {
            deletionImpact.value = vehicleRepository.getDeletionImpact(vehicleId)
        }
    }

    fun dismissDeleteConfirmation() {
        deletionImpact.value = null
    }

    fun confirmDelete() {
        val currentVehicle = uiState.value.vehicle ?: return
        viewModelScope.launch {
            vehicleRepository.deleteVehicle(currentVehicle)
            deletionImpact.value = null
            isDeleted.value = true
        }
    }

    companion object {
        fun factory(
            vehicleId: Long,
            vehicleRepository: VehicleRepository,
            documentRepository: DocumentRepository,
            maintenanceRepository: MaintenanceRepository,
            preferencesManager: PreferencesManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return VehicleDetailViewModel(
                    vehicleId,
                    vehicleRepository,
                    documentRepository,
                    maintenanceRepository,
                    preferencesManager
                ) as T
            }
        }
    }
}
