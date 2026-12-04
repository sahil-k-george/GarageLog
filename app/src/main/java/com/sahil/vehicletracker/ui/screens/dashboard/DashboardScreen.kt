package com.sahil.vehicletracker.ui.screens.dashboard

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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

    if (state.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    if (state.vehicles.isEmpty()) {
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

    val semantic = LocalSemanticColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .animateContentSize()
            .padding(top = 8.dp, bottom = 20.dp),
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
                icon = Icons.Rounded.DirectionsCar,
                accentColor = MaterialTheme.colorScheme.primary,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                valueColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            SummaryMetricCard(
                label = "Overdue",
                value = "${state.overdueCount}",
                icon = if (state.overdueCount > 0) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                accentColor = if (state.overdueCount > 0) semantic.overdue else semantic.active,
                iconContainerColor = if (state.overdueCount > 0) semantic.overdueContainer else semantic.activeContainer,
                valueColor = if (state.overdueCount > 0) semantic.overdue else semantic.active,
                borderColor = if (state.overdueCount > 0) {
                    semantic.overdue.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outline
                },
                modifier = Modifier.weight(1f)
            )
            SummaryMetricCard(
                label = "Upcoming",
                value = "${state.upcomingCount}",
                icon = Icons.Rounded.Event,
                accentColor = if (state.upcomingCount > 0) semantic.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                iconContainerColor = if (state.upcomingCount > 0) semantic.warningContainer else MaterialTheme.colorScheme.surfaceVariant,
                valueColor = if (state.upcomingCount > 0) semantic.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                borderColor = if (state.upcomingCount > 0) {
                    semantic.warning.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.outline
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
                val hasMultiple = state.vehicleSummaries.size > 1
                HorizontalPager(
                    state = pagerState,
                    contentPadding = if (hasMultiple) {
                        PaddingValues(start = 16.dp, end = 40.dp)
                    } else {
                        PaddingValues(horizontal = 16.dp)
                    },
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

                if (hasMultiple) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(state.vehicleSummaries.size) { index ->
                            val selected = pagerState.currentPage == index
                            val dotWidth by animateDpAsState(
                                targetValue = if (selected) 20.dp else 6.dp,
                                label = "pagerDotWidth"
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(width = dotWidth, height = 6.dp)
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
    icon: ImageVector,
    accentColor: Color,
    iconContainerColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline
) {
    GarageCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        borderColor = borderColor
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = iconContainerColor,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
                    .height(148.dp)
            )
            val (badgeBg, badgeFg, badgeIcon) = when (overallStatus) {
                OverallVehicleStatus.ALL_CAUGHT_UP -> Triple(
                    LocalSemanticColors.current.activeContainer,
                    LocalSemanticColors.current.active,
                    Icons.Rounded.CheckCircle
                )
                OverallVehicleStatus.ATTENTION_NEEDED -> Triple(
                    LocalSemanticColors.current.warningContainer,
                    LocalSemanticColors.current.warning,
                    Icons.Rounded.Schedule
                )
                OverallVehicleStatus.ACTION_REQUIRED -> Triple(
                    LocalSemanticColors.current.overdueContainer,
                    LocalSemanticColors.current.overdue,
                    Icons.Rounded.Warning
                )
            }
            Surface(
                color = badgeBg.copy(alpha = 0.94f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = overallStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = vehicle.nickname,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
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

            Spacer(Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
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
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open vehicle details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
            StatusBadge(
                text = docLabel,
                tone = docTone,
                modifier = Modifier.align(Alignment.CenterVertically)
            )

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
            StatusBadge(
                text = maintLabel,
                tone = maintTone,
                modifier = Modifier.align(Alignment.CenterVertically)
            )

            vehicle.currentOdometer?.let { odo ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(start = 2.dp)
                ) {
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
