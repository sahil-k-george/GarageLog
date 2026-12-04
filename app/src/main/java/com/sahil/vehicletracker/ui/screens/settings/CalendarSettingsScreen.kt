package com.sahil.vehicletracker.ui.screens.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.theme.LocalSemanticColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarSettingsScreen(
    viewModel: CalendarSettingsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.prefs
    var showDisconnectDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.READ_CALENDAR] == true &&
            results[Manifest.permission.WRITE_CALENDAR] == true
        viewModel.onPermissionsResult(granted)
    }

    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
            title = { Text("Disconnect Calendar?") },
            text = {
                Text(
                    "Do you also want to remove calendar events previously created by GarageLog from your calendar? Unrelated events are never touched."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDisconnectDialog = false
                        viewModel.disconnect(removeSyncedEvents = true)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Disconnect & Remove Events") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDisconnectDialog = false
                        viewModel.disconnect(removeSyncedEvents = false)
                    }
                ) { Text("Disconnect Only") }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.isSyncing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        state.statusMessage?.let { msg ->
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.isError) LocalSemanticColors.current.overdue else LocalSemanticColors.current.active
                )
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Android Calendar Integration", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Optional. Syncs selected reminders to your chosen device calendar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = prefs.calendarSyncEnabled && state.hasPermissions,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable && !state.hasPermissions) {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.READ_CALENDAR,
                                    Manifest.permission.WRITE_CALENDAR
                                )
                            )
                        } else {
                            viewModel.setEnabled(wantEnable)
                        }
                    }
                )
            }
        }

        if (!state.hasPermissions) {
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text("Calendar Permission Required", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Grant Calendar access only if you want GarageLog to create and update reminder events in your device calendar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_CALENDAR,
                                Manifest.permission.WRITE_CALENDAR
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Grant Calendar Access")
                }
            }
        } else {
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text("Destination Calendar", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                if (state.availableCalendars.isEmpty()) {
                    Text(
                        "No writable calendars found on this device. Ensure a local or account calendar app is configured.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.availableCalendars.forEach { cal ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.calendarId == cal.id,
                                onClick = { viewModel.selectCalendar(cal) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cal.displayName, style = MaterialTheme.typography.bodyMedium)
                                if (cal.accountName.isNotBlank()) {
                                    Text(
                                        cal.accountName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text("Event Categories", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                CategoryCheckRow("Insurance expiry", prefs.calendarSyncInsurance) {
                    viewModel.updateCategoryToggles(syncInsurance = it)
                }
                CategoryCheckRow("PUCC expiry", prefs.calendarSyncPucc) {
                    viewModel.updateCategoryToggles(syncPucc = it)
                }
                CategoryCheckRow("Other document expiries", prefs.calendarSyncOtherDocs) {
                    viewModel.updateCategoryToggles(syncOtherDocs = it)
                }
                CategoryCheckRow("Scheduled maintenance (date-based)", prefs.calendarSyncScheduledMaint) {
                    viewModel.updateCategoryToggles(syncScheduledMaint = it)
                }
                CategoryCheckRow("Completed maintenance history", prefs.calendarSyncCompletedMaint) {
                    viewModel.updateCategoryToggles(syncCompletedMaint = it)
                }
            }

            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Estimate Date for Distance-Only Service", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Disabled by default. When enabled, distance-only schedules without a due date receive an estimated calendar placeholder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.calendarEstimateDistanceOnly,
                        onCheckedChange = { viewModel.updateCategoryToggles(estimateDistanceOnly = it) }
                    )
                }
                if (prefs.calendarEstimateDistanceOnly) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60).forEach { days ->
                            FilterChip(
                                selected = prefs.calendarEstimatedDistanceDays == days,
                                onClick = { viewModel.updateCategoryToggles(estimatedDistanceDays = days) },
                                label = { Text("+$days days") }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = viewModel::syncNow,
                enabled = prefs.calendarSyncEnabled && prefs.calendarId != null && !state.isSyncing,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sync Calendar Events Now")
            }

            OutlinedButton(
                onClick = { showDisconnectDialog = true },
                enabled = !state.isSyncing,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Disconnect Calendar")
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Privacy & Multi-Device Behaviour", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "• GarageLog only writes event titles, dates, and brief descriptions for the categories you choose.\n" +
                    "• Account-backed calendars may synchronise events across your devices if your calendar provider supports it.\n" +
                    "• GarageLog's complete database and attachments remain strictly local on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CategoryCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
