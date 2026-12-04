package com.sahil.vehicletracker.ui.screens.dashboard

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.domain.logic.OverallVehicleStatus
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.ui.components.EmptyStateView
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.components.SectionHeader
import com.sahil.vehicletracker.ui.components.StatusBadge
import com.sahil.vehicletracker.ui.components.StatusTone
import com.sahil.vehicletracker.ui.components.VehicleHeroImage
import com.sahil.vehicletracker.ui.screens.documents.DocumentListCard
import com.sahil.vehicletracker.ui.screens.maintenance.RecordCard
import com.sahil.vehicletracker.ui.screens.maintenance.ScheduleCard
import com.sahil.vehicletracker.ui.theme.LocalSemanticColors
import java.text.NumberFormat

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onAddVehicle: () -> Unit,
    onVehicleClick: (Long) -> Unit,
    onViewAllVehicles: () -> Unit,
    onDocumentClick: (Long) -> Unit,
    onViewAllDocuments: () -> Unit,
    onScheduleClick: (Long) -> Unit,
    onRecordClick: (Long) -> Unit,
    onViewAllMaintenance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (!state.isLoading && state.vehicles.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.DirectionsCar,
            title = "Welcome to GarageLog",
            description = "Add your personal or family vehicles to track documents, maintenance schedules, and odometer readings—100% offline.",
            actionLabel = "Add Your First Vehicle",
            onAction = onAddVehicle,
            modifier = modifier.fillMaxSize()
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .animateContentSize()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Fleet Summary Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryMetricCard(
                label = "Vehicles",
                value = "${state.vehicles.size}",
                valueColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            SummaryMetricCard(
                label = "Overdue",
                value = "${state.overdueCount}",
                valueColor = if (state.overdueCount > 0) {
                    LocalSemanticColors.current.overdue
                } else {
                    LocalSemanticColors.current.active
                },
                modifier = Modifier.weight(1f)
            )
            SummaryMetricCard(
                label = "Upcoming",
                value = "${state.upcomingCount}",
                valueColor = if (state.upcomingCount > 0) {
                    LocalSemanticColors.current.warning
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Vehicle Showcase Carousel
        if (state.vehicleSummaries.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Your Garage",
                    actionLabel = "View All",
                    onAction = onViewAllVehicles,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                val pagerState = rememberPagerState(pageCount = { state.vehicleSummaries.size })
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val summary = state.vehicleSummaries[page]
                    DashboardVehicleShowcaseCard(
                        summary = summary,
                        distanceUnit = state.distanceUnit,
                        onClick = { onVehicleClick(summary.vehicle.id) }
                    )
                }

                if (state.vehicleSummaries.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(state.vehicleSummaries.size) { index ->
                            val selected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(width = if (selected) 18.dp else 6.dp, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }

        if (state.totalAttentionCount == 0 && state.vehicles.isNotEmpty()) {
            GarageCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = LocalSemanticColors.current.active
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("All Caught Up", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "No expired documents or overdue maintenance across your garage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (state.expiredDocuments.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "Expired Documents (${state.expiredDocuments.size})",
                    actionLabel = "View All",
                    onAction = onViewAllDocuments
                )
                state.expiredDocuments.take(3).forEach { item ->
                    DocumentListCard(item = item, onClick = { onDocumentClick(item.document.id) })
                }
            }
        }

        if (state.upcomingDocuments.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "Upcoming Document Expirations",
                    actionLabel = "View All",
                    onAction = onViewAllDocuments
                )
                state.upcomingDocuments.take(3).forEach { item ->
                    DocumentListCard(item = item, onClick = { onDocumentClick(item.document.id) })
                }
            }
        }

        if (state.overdueMaintenance.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "Overdue Maintenance (${state.overdueMaintenance.size})",
                    actionLabel = "View All",
                    onAction = onViewAllMaintenance
                )
                state.overdueMaintenance.take(3).forEach { item ->
                    ScheduleCard(
                        item = item,
                        unit = state.distanceUnit,
                        onClick = { onScheduleClick(item.schedule.id) }
                    )
                }
            }
        }

        if (state.upcomingMaintenance.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "Upcoming Maintenance",
                    actionLabel = "View All",
                    onAction = onViewAllMaintenance
                )
                state.upcomingMaintenance.take(3).forEach { item ->
                    ScheduleCard(
                        item = item,
                        unit = state.distanceUnit,
                        onClick = { onScheduleClick(item.schedule.id) }
                    )
                }
            }
        }

        if (state.recentMaintenance.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "Recent Activity",
                    actionLabel = "History",
                    onAction = onViewAllMaintenance
                )
                state.recentMaintenance.forEach { item ->
                    RecordCard(
                        item = item,
                        unit = state.distanceUnit,
                        onClick = { onRecordClick(item.record.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    GarageCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = valueColor
        )
    }
}

@Composable
private fun DashboardVehicleShowcaseCard(
    summary: DashboardVehicleSummary,
    distanceUnit: DistanceUnit,
    onClick: () -> Unit
) {
    val vehicle = summary.vehicle
    val overallStatus = summary.statusOverview.overallStatus

    GarageCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            VehicleHeroImage(
                photoPath = vehicle.photoPath,
                category = vehicle.category,
                contentDescription = vehicle.nickname,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
            )
            val (badgeBg, badgeFg) = when (overallStatus) {
                OverallVehicleStatus.ALL_CAUGHT_UP ->
                    LocalSemanticColors.current.activeContainer to LocalSemanticColors.current.active
                OverallVehicleStatus.ATTENTION_NEEDED ->
                    LocalSemanticColors.current.warningContainer to LocalSemanticColors.current.warning
                OverallVehicleStatus.ACTION_REQUIRED ->
                    LocalSemanticColors.current.overdueContainer to LocalSemanticColors.current.overdue
            }
            Surface(
                color = badgeBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (overallStatus == OverallVehicleStatus.ACTION_REQUIRED) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = "Action required",
                            tint = badgeFg,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = overallStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = vehicle.nickname,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val makeModel = listOfNotNull(vehicle.manufacturer, vehicle.model)
                    .joinToString(" ")
                    .ifBlank { vehicle.category.displayName }
                Text(
                    text = makeModel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            vehicle.registrationNumber?.takeIf { it.isNotBlank() }?.let { reg ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = reg,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val docTone = when (summary.documentStatus) {
                VehicleAspectStatus.UP_TO_DATE -> StatusTone.ACTIVE
                VehicleAspectStatus.ATTENTION_NEEDED -> StatusTone.WARNING
                VehicleAspectStatus.OVERDUE -> StatusTone.OVERDUE
            }
            val docLabel = when (summary.documentStatus) {
                VehicleAspectStatus.UP_TO_DATE -> "Docs OK"
                VehicleAspectStatus.ATTENTION_NEEDED -> "${summary.expiringDocCount} Doc Soon"
                VehicleAspectStatus.OVERDUE -> "${summary.expiredDocCount} Doc Expired"
            }
            StatusBadge(text = docLabel, tone = docTone)

            val maintTone = when (summary.maintenanceStatus) {
                VehicleAspectStatus.UP_TO_DATE -> StatusTone.ACTIVE
                VehicleAspectStatus.ATTENTION_NEEDED -> StatusTone.WARNING
                VehicleAspectStatus.OVERDUE -> StatusTone.OVERDUE
            }
            val maintLabel = when (summary.maintenanceStatus) {
                VehicleAspectStatus.UP_TO_DATE -> "Service OK"
                VehicleAspectStatus.ATTENTION_NEEDED -> "${summary.dueSoonMaintCount} Due Soon"
                VehicleAspectStatus.OVERDUE -> "${summary.overdueMaintCount} Overdue"
            }
            StatusBadge(text = maintLabel, tone = maintTone)

            Spacer(Modifier.weight(1f))

            vehicle.currentOdometer?.let { odo ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${NumberFormat.getIntegerInstance().format(odo)} ${distanceUnit.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
