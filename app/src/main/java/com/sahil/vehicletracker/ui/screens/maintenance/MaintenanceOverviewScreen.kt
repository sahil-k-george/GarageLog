package com.sahil.vehicletracker.ui.screens.maintenance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.domain.logic.MaintenanceDueCalculator
import com.sahil.vehicletracker.domain.logic.MaintenanceDueStatus
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.ui.components.EmptyStateView
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.components.StatusBadge
import com.sahil.vehicletracker.ui.components.StatusTone
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun MaintenanceDueStatus.toTone(): StatusTone = when (this) {
    MaintenanceDueStatus.OK -> StatusTone.ACTIVE
    MaintenanceDueStatus.DUE_SOON -> StatusTone.WARNING
    MaintenanceDueStatus.OVERDUE -> StatusTone.OVERDUE
    MaintenanceDueStatus.NEEDS_ODOMETER, MaintenanceDueStatus.PAUSED -> StatusTone.NEUTRAL
}

@Composable
fun MaintenanceOverviewScreen(
    viewModel: MaintenanceOverviewViewModel,
    onAddSchedule: () -> Unit,
    onScheduleClick: (Long) -> Unit,
    onLogService: () -> Unit,
    onRecordClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedSegment by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (uiState.vehicles.isNotEmpty()) {
                FloatingActionButton(
                    onClick = if (selectedSegment == 0) onAddSchedule else onLogService,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = if (selectedSegment == 0) "Add schedule" else "Log service"
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                SegmentedButton(
                    selected = selectedSegment == 0,
                    onClick = { selectedSegment = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text("Schedules") }
                SegmentedButton(
                    selected = selectedSegment == 1,
                    onClick = { selectedSegment = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text("Service History") }
            }

            if (uiState.vehicles.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = uiState.selectedVehicleId == null,
                            onClick = { viewModel.onVehicleFilterSelected(null) },
                            label = { Text("All Vehicles") }
                        )
                    }
                    items(uiState.vehicles, key = { it.id }) { v ->
                        FilterChip(
                            selected = uiState.selectedVehicleId == v.id,
                            onClick = {
                                viewModel.onVehicleFilterSelected(
                                    if (uiState.selectedVehicleId == v.id) null else v.id
                                )
                            },
                            label = { Text(v.nickname) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            if (selectedSegment == 0) {
                if (!uiState.isLoading && uiState.schedules.isEmpty()) {
                    val hasVehicles = uiState.vehicles.isNotEmpty()
                    EmptyStateView(
                        icon = Icons.Rounded.Build,
                        title = if (hasVehicles) "No maintenance schedules" else "Add a vehicle first",
                        description = if (hasVehicles) {
                            "Configure date, distance, or combined intervals for engine oil, tyres, general service, and more."
                        } else {
                            "Register a vehicle before configuring maintenance schedules."
                        },
                        actionLabel = if (hasVehicles) "Add Schedule" else null,
                        onAction = if (hasVehicles) onAddSchedule else null,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            OutlinedButton(
                                onClick = onLogService,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Log Completed Maintenance")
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
            } else {
                if (!uiState.isLoading && uiState.records.isEmpty()) {
                    val hasVehicles = uiState.vehicles.isNotEmpty()
                    EmptyStateView(
                        icon = Icons.Rounded.History,
                        title = if (hasVehicles) "No service history" else "Add a vehicle first",
                        description = if (hasVehicles) {
                            "Record completed servicing or component replacements with optional cost, workshop, and receipt."
                        } else {
                            "Register a vehicle before logging maintenance records."
                        },
                        actionLabel = if (hasVehicles) "Log Service" else null,
                        onAction = if (hasVehicles) onLogService else null,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.records, key = { it.record.id }) { item ->
                            RecordCard(
                                item = item,
                                unit = uiState.distanceUnit,
                                onClick = { onRecordClick(item.record.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScheduleCard(
    item: ScheduleItem,
    unit: DistanceUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GarageCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.categoryName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.vehicleName}  •  ${item.schedule.scheduleType.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusBadge(
                text = item.dueInfo.status.label,
                tone = item.dueInfo.status.toTone()
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = MaintenanceDueCalculator.formatSummary(item.dueInfo, unit),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun RecordCard(
    item: RecordItem,
    unit: DistanceUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateStr = LocalDate.ofEpochDay(item.record.completionDateEpochDay)
        .format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
    GarageCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.categoryName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.vehicleName}  •  $dateStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item.record.odometerAtService?.let { odo ->
                Text(
                    text = "${NumberFormat.getIntegerInstance().format(odo)} ${unit.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item.record.workshopName?.let { workshop ->
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Workshop: $workshop",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
