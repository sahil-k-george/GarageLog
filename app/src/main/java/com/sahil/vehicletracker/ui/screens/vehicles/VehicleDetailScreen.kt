package com.sahil.vehicletracker.ui.screens.vehicles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.rememberDatePickerState
import com.sahil.vehicletracker.domain.logic.OverallVehicleStatus
import com.sahil.vehicletracker.domain.logic.TimelineEvent
import com.sahil.vehicletracker.domain.logic.TimelineEventKind
import com.sahil.vehicletracker.domain.logic.TimelineEventState
import com.sahil.vehicletracker.domain.logic.VehicleStatusOverview
import com.sahil.vehicletracker.ui.screens.documents.DocumentListCard
import com.sahil.vehicletracker.ui.screens.maintenance.ScheduleCard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.domain.model.VehiclePhotoSource
import com.sahil.vehicletracker.ui.components.EmptyStateView
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.components.StatusBadge
import com.sahil.vehicletracker.ui.components.StatusTone
import com.sahil.vehicletracker.ui.components.VehicleHeroImage
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun VehicleDetailScreen(
    viewModel: VehicleDetailViewModel,
    onEditVehicle: (Long) -> Unit,
    onAddDocument: (Long) -> Unit,
    onDocumentClick: (Long) -> Unit,
    onAddSchedule: (Long) -> Unit,
    onScheduleClick: (Long) -> Unit,
    onLogService: (Long) -> Unit,
    onRecordClick: (Long) -> Unit,
    onOpenOdometer: (Long) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Documents", "Service", "Timeline")

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onDeleted()
    }

    uiState.deletionImpact?.let { impact ->
        val summaryParts = buildList {
            if (impact.documentCount > 0) add("${impact.documentCount} document(s)")
            if (impact.scheduleCount > 0) add("${impact.scheduleCount} maintenance schedule(s)")
            if (impact.maintenanceRecordCount > 0) add("${impact.maintenanceRecordCount} service record(s)")
            if (impact.attachmentCount > 0) add("${impact.attachmentCount} local attachment(s)")
        }
        val impactMessage = if (summaryParts.isEmpty()) {
            "This will permanently delete this vehicle and its odometer history."
        } else {
            "Deleting this vehicle will also permanently remove ${summaryParts.joinToString(", ")}."
        }

        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteConfirmation,
            title = { Text("Delete Vehicle?") },
            text = { Text(impactMessage) },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDeleteConfirmation) {
                    Text("Cancel")
                }
            }
        )
    }

    val vehicle = uiState.vehicle
    if (vehicle == null) {
        if (!uiState.isLoading) {
            EmptyStateView(
                icon = Icons.Rounded.Delete,
                title = "Vehicle not found",
                description = "This vehicle may have been deleted."
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        VehicleHeaderCard(
            vehicle = vehicle,
            distanceUnit = uiState.distanceUnit,
            onEdit = { onEditVehicle(vehicle.id) },
            onDelete = viewModel::requestDeleteConfirmation,
            modifier = Modifier.padding(16.dp)
        )

        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title, maxLines = 1) }
                )
            }
        }

        when (selectedTab) {
            0 -> VehicleOverviewTab(
                vehicle = vehicle,
                statusOverview = uiState.statusOverview,
                distanceUnit = uiState.distanceUnit,
                onOpenOdometer = { onOpenOdometer(vehicle.id) }
            )
            1 -> {
                if (uiState.documents.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Description,
                        title = "No documents for ${vehicle.nickname}",
                        description = "Add Insurance, PUCC, RC, or other documents to track expiry dates.",
                        actionLabel = "Add Document",
                        onAction = { onAddDocument(vehicle.id) }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Button(
                                onClick = { onAddDocument(vehicle.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Add Document")
                            }
                        }
                        items(uiState.documents, key = { it.document.id }) { docItem ->
                            DocumentListCard(
                                item = docItem,
                                onClick = { onDocumentClick(docItem.document.id) }
                            )
                        }
                    }
                }
            }
            2 -> {
                if (uiState.schedules.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Build,
                        title = "No maintenance schedules",
                        description = "Configure date or distance intervals for ${vehicle.nickname}.",
                        actionLabel = "Add Schedule",
                        onAction = { onAddSchedule(vehicle.id) }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onAddSchedule(vehicle.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Add Schedule")
                                }
                                OutlinedButton(
                                    onClick = { onOpenOdometer(vehicle.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Odometer")
                                }
                            }
                        }
                        items(uiState.schedules, key = { it.schedule.id }) { item ->
                            ScheduleCard(
                                item = item,
                                unit = uiState.distanceUnit,
                                onClick = { onScheduleClick(item.schedule.id) }
                            )
                        }
                    }
                }
            }
            3 -> VehicleTimelineTab(
                vehicleId = vehicle.id,
                events = uiState.timelineEvents,
                availableCategories = uiState.availableTimelineCategories,
                filter = uiState.timelineFilter,
                onSelectCategory = viewModel::setTimelineCategory,
                onSelectState = viewModel::setTimelineState,
                onSelectDateRange = viewModel::setTimelineDateRange,
                onLogService = { onLogService(vehicle.id) },
                onEventClick = { ev ->
                    when (ev.kind) {
                        TimelineEventKind.DOCUMENT -> onDocumentClick(ev.targetId)
                        TimelineEventKind.MAINTENANCE -> {
                            if (ev.state == TimelineEventState.COMPLETED) {
                                onRecordClick(ev.targetId)
                            } else {
                                onScheduleClick(ev.targetId)
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun VehicleHeaderCard(
    vehicle: VehicleEntity,
    distanceUnit: DistanceUnit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    GarageCard(modifier = modifier.fillMaxWidth()) {
        VehicleHeroImage(
            photoPath = vehicle.photoPath,
            category = vehicle.category,
            contentDescription = vehicle.nickname,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        )

        if (vehicle.photoSource == VehiclePhotoSource.ONLINE_RETRIEVED && !vehicle.photoAttribution.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = vehicle.photoAttribution,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = vehicle.nickname,
                    style = MaterialTheme.typography.titleLarge
                )
                val makeModel = listOfNotNull(vehicle.manufacturer, vehicle.model)
                    .joinToString(" ")
                    .ifBlank { null }
                if (makeModel != null) {
                    Text(
                        text = makeModel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            vehicle.registrationNumber?.takeIf { it.isNotBlank() }?.let { reg ->
                StatusBadge(text = reg, tone = StatusTone.NEUTRAL)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusBadge(text = vehicle.category.displayName, tone = StatusTone.NEUTRAL)
            vehicle.fuelType?.let {
                StatusBadge(text = it.displayName, tone = StatusTone.ACTIVE)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onEdit,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit")
            }
            OutlinedButton(
                onClick = onDelete,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete")
            }
        }
    }
}

@Composable
private fun VehicleOverviewTab(
    vehicle: VehicleEntity,
    statusOverview: VehicleStatusOverview?,
    distanceUnit: DistanceUnit,
    onOpenOdometer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        statusOverview?.let { status ->
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vehicle Status",
                        style = MaterialTheme.typography.titleMedium
                    )
                    val tone = when (status.overallStatus) {
                        OverallVehicleStatus.ALL_CAUGHT_UP -> StatusTone.ACTIVE
                        OverallVehicleStatus.ATTENTION_NEEDED -> StatusTone.WARNING
                        OverallVehicleStatus.ACTION_REQUIRED -> StatusTone.OVERDUE
                    }
                    StatusBadge(text = status.overallStatus.label, tone = tone)
                }
                Spacer(modifier = Modifier.height(10.dp))
                SpecRow("Documents", status.documentSummaryText)
                SpecRow("Maintenance", status.maintenanceSummaryText)
                val lastService = if (status.lastServiceDateEpochDay != null) {
                    val dateStr = LocalDate.ofEpochDay(status.lastServiceDateEpochDay)
                        .format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                    "${status.lastServiceCategory ?: "Service"} ($dateStr)"
                } else {
                    "No recorded service yet"
                }
                SpecRow("Last Recorded Service", lastService)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Status reflects only the dates, schedules, and odometer readings entered in GarageLog.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Vehicle Specifications",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(10.dp))
            SpecRow("Registration Number", vehicle.registrationNumber ?: "Not set")
            SpecRow(
                "Current Odometer",
                vehicle.currentOdometer?.let {
                    "${NumberFormat.getIntegerInstance().format(it)} ${distanceUnit.label}"
                } ?: "Not recorded"
            )
            SpecRow("Engine / Motor", vehicle.engineCapacity ?: "Not set")
            SpecRow(
                "Purchase Date",
                vehicle.purchaseDateEpochDay?.let {
                    LocalDate.ofEpochDay(it).format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                } ?: "Not set"
            )
            if (!vehicle.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Notes",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = vehicle.notes,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        OutlinedButton(
            onClick = onOpenOdometer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Manage Odometer Readings")
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun VehicleTimelineTab(
    vehicleId: Long,
    events: List<TimelineEvent>,
    availableCategories: List<String>,
    filter: TimelineFilterState,
    onSelectCategory: (String?) -> Unit,
    onSelectState: (TimelineEventState?) -> Unit,
    onSelectDateRange: (Long?, Long?) -> Unit,
    onLogService: () -> Unit,
    onEventClick: (TimelineEvent) -> Unit
) {
    var pickingStart by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var pickingEnd by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val dateFormatter = androidx.compose.runtime.remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    if (pickingStart || pickingEnd) {
        val currentEpoch = if (pickingStart) filter.startEpochDay else filter.endEpochDay
        val initialMillis = currentEpoch?.let {
            LocalDate.ofEpochDay(it).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { pickingStart = false; pickingEnd = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val epoch = pickerState.selectedDateMillis?.let {
                            java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneOffset.UTC).toLocalDate().toEpochDay()
                        }
                        if (pickingStart) {
                            onSelectDateRange(epoch, filter.endEpochDay)
                        } else {
                            onSelectDateRange(filter.startEpochDay, epoch)
                        }
                        pickingStart = false
                        pickingEnd = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = false; pickingEnd = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onLogService,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Log Service")
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filter.state == null,
                        onClick = { onSelectState(null) },
                        label = { Text("All States") }
                    )
                    TimelineEventState.entries.forEach { st ->
                        FilterChip(
                            selected = filter.state == st,
                            onClick = { onSelectState(if (filter.state == st) null else st) },
                            label = { Text(st.label) }
                        )
                    }
                }

                if (availableCategories.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filter.category == null,
                                onClick = { onSelectCategory(null) },
                                label = { Text("All Categories") }
                            )
                        }
                        items(availableCategories) { cat ->
                            FilterChip(
                                selected = filter.category == cat,
                                onClick = { onSelectCategory(if (filter.category == cat) null else cat) },
                                label = { Text(cat) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickingStart = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            filter.startEpochDay?.let { "From: ${LocalDate.ofEpochDay(it).format(dateFormatter)}" }
                                ?: "From Date",
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = { pickingEnd = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            filter.endEpochDay?.let { "To: ${LocalDate.ofEpochDay(it).format(dateFormatter)}" }
                                ?: "To Date",
                            maxLines = 1
                        )
                    }
                    if (filter.startEpochDay != null || filter.endEpochDay != null) {
                        TextButton(onClick = { onSelectDateRange(null, null) }) {
                            Text("Clear")
                        }
                    }
                }
            }
        }

        if (events.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.History,
                    title = "No timeline events",
                    description = "Completed maintenance, upcoming schedules, and document renewals will appear here."
                )
            }
        } else {
            items(events, key = { it.id }) { ev ->
                GarageCard(
                    onClick = { onEventClick(ev) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, style = MaterialTheme.typography.titleSmall)
                            ev.eventDateEpochDay?.let { epoch ->
                                Text(
                                    text = LocalDate.ofEpochDay(epoch).format(dateFormatter),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        val tone = when (ev.state) {
                            TimelineEventState.COMPLETED -> StatusTone.ACTIVE
                            TimelineEventState.UPCOMING -> StatusTone.WARNING
                            TimelineEventState.OVERDUE -> StatusTone.OVERDUE
                        }
                        StatusBadge(text = ev.state.label, tone = tone)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = ev.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
