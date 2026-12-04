package com.sahil.vehicletracker.ui.screens.documents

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.domain.logic.DocumentStatus
import com.sahil.vehicletracker.domain.logic.DocumentStatusCalculator
import com.sahil.vehicletracker.ui.components.EmptyStateView
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.components.StatusBadge
import com.sahil.vehicletracker.ui.components.StatusTone
import com.sahil.vehicletracker.ui.theme.LocalSemanticColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun DocumentStatus.toTone(): StatusTone = when (this) {
    DocumentStatus.ACTIVE -> StatusTone.ACTIVE
    DocumentStatus.EXPIRING_SOON -> StatusTone.WARNING
    DocumentStatus.EXPIRED -> StatusTone.OVERDUE
}

@Composable
fun DocumentListScreen(
    viewModel: DocumentListViewModel,
    onAddDocument: () -> Unit,
    onDocumentClick: (Long) -> Unit,
    showVehicleFilter: Boolean = true,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (uiState.vehicles.isNotEmpty()) {
                FloatingActionButton(
                    onClick = onAddDocument,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add document")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.selectedStatus == null,
                        onClick = { viewModel.onStatusFilterSelected(null) },
                        label = { Text("All") }
                    )
                }
                items(DocumentStatus.entries) { status ->
                    FilterChip(
                        selected = uiState.selectedStatus == status,
                        onClick = {
                            viewModel.onStatusFilterSelected(
                                if (uiState.selectedStatus == status) null else status
                            )
                        },
                        label = { Text(status.label) }
                    )
                }
            }

            if (showVehicleFilter && uiState.vehicles.size > 1) {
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
                    items(uiState.vehicles, key = { it.id }) { vehicle ->
                        FilterChip(
                            selected = uiState.selectedVehicleId == vehicle.id,
                            onClick = {
                                viewModel.onVehicleFilterSelected(
                                    if (uiState.selectedVehicleId == vehicle.id) null else vehicle.id
                                )
                            },
                            label = { Text(vehicle.nickname) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (!uiState.isLoading && uiState.items.isEmpty()) {
                val hasVehicles = uiState.vehicles.isNotEmpty()
                EmptyStateView(
                    icon = Icons.Rounded.Description,
                    title = if (hasVehicles) "No documents found" else "Add a vehicle first",
                    description = if (hasVehicles) {
                        "Store Insurance, PUCC, RC, Road Tax, or custom documents with expiry reminders."
                    } else {
                        "Register a vehicle before adding vehicle documents."
                    },
                    actionLabel = if (hasVehicles) "Add Document" else null,
                    onAction = if (hasVehicles) onAddDocument else null,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.items, key = { it.document.id }) { item ->
                        DocumentListCard(
                            item = item,
                            onClick = { onDocumentClick(item.document.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentListCard(
    item: DocumentListItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val expiryText = LocalDate.ofEpochDay(item.document.expiryDateEpochDay)
        .format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
    val remainingText = DocumentStatusCalculator.formatRemainingText(item.statusInfo)
    val semantic = LocalSemanticColors.current
    val tone = item.statusInfo.status.toTone()
    val (iconBg, iconFg, leadingIcon) = when (item.statusInfo.status) {
        DocumentStatus.ACTIVE -> Triple(semantic.activeContainer, semantic.active, Icons.Rounded.VerifiedUser)
        DocumentStatus.EXPIRING_SOON -> Triple(semantic.warningContainer, semantic.warning, Icons.Rounded.Schedule)
        DocumentStatus.EXPIRED -> Triple(semantic.overdueContainer, semantic.overdue, Icons.Rounded.GppMaybe)
    }

    GarageCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = iconBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = iconFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.document.customTitle ?: item.typeName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(item.vehicleName)
                        if (item.document.customTitle != null) {
                            append(" • ")
                            append(item.typeName)
                        }
                        append(" • ")
                        append(expiryText)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                StatusBadge(
                    text = item.statusInfo.status.label,
                    tone = tone
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = remainingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.statusInfo.status == DocumentStatus.ACTIVE) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        iconFg
                    },
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
