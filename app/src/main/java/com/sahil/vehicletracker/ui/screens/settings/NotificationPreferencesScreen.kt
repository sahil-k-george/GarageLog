package com.sahil.vehicletracker.ui.screens.settings

import android.Manifest
import android.os.Build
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.worker.NotificationHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationPreferencesScreen(
    viewModel: NotificationPreferencesViewModel,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text("Notification Permission Required", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Allow notifications so GarageLog can remind you locally about expiring documents and due maintenance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                    Text("Enable Notifications")
                }
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            ToggleRow(
                title = "Document Expiry Reminders",
                subtitle = "Insurance, PUCC, RC, Road Tax & custom documents",
                checked = prefs.documentRemindersEnabled,
                onCheckedChange = viewModel::toggleDocumentReminders
            )
            if (prefs.documentRemindersEnabled) {
                Spacer(Modifier.height(10.dp))
                Text("Advance Reminder Days", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 15, 7, 3, 1).forEach { day ->
                        FilterChip(
                            selected = day in prefs.documentAdvanceDays,
                            onClick = { viewModel.toggleDocumentAdvanceDay(day) },
                            label = { Text("${day}d") }
                        )
                    }
                }
                ToggleRow(
                    title = "Due-Date Notification",
                    subtitle = "Notify on the exact expiry date",
                    checked = prefs.documentNotifyOnDueDate,
                    onCheckedChange = viewModel::toggleDocumentNotifyDue
                )
                ToggleRow(
                    title = "Overdue Follow-ups",
                    subtitle = "Daily reminder while documents remain expired",
                    checked = prefs.documentNotifyWhenOverdue,
                    onCheckedChange = viewModel::toggleDocumentNotifyOverdue
                )
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            ToggleRow(
                title = "Maintenance Reminders",
                subtitle = "Date-based and distance-based service schedules",
                checked = prefs.maintenanceRemindersEnabled,
                onCheckedChange = viewModel::toggleMaintenanceReminders
            )
            if (prefs.maintenanceRemindersEnabled) {
                Spacer(Modifier.height(10.dp))
                Text("Advance Date Reminder Days", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 7, 3, 1).forEach { day ->
                        FilterChip(
                            selected = day in prefs.maintenanceAdvanceDays,
                            onClick = { viewModel.toggleMaintenanceAdvanceDay(day) },
                            label = { Text("${day}d") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Distance Lead Threshold (${prefs.distanceUnit.label})",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(250, 500, 1000).forEach { dist ->
                        FilterChip(
                            selected = prefs.maintenanceAdvanceDistance == dist,
                            onClick = { viewModel.setMaintenanceAdvanceDistance(dist) },
                            label = { Text("$dist ${prefs.distanceUnit.label}") }
                        )
                    }
                }
                ToggleRow(
                    title = "Due-Date Notification",
                    subtitle = "Notify when scheduled service is due",
                    checked = prefs.maintenanceNotifyOnDue,
                    onCheckedChange = viewModel::toggleMaintenanceNotifyDue
                )
                ToggleRow(
                    title = "Overdue Alerts",
                    subtitle = "Notify when service is overdue",
                    checked = prefs.maintenanceNotifyWhenOverdue,
                    onCheckedChange = viewModel::toggleMaintenanceNotifyOverdue
                )
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Preferred Daily Check Window", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Reminders are evaluated daily via Android WorkManager around your chosen hour (delivery timing may vary with battery optimization).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(8 to "8:00 AM", 9 to "9:00 AM", 18 to "6:00 PM", 20 to "8:00 PM").forEach { (hour, label) ->
                    FilterChip(
                        selected = prefs.preferredReminderHour == hour,
                        onClick = { viewModel.setPreferredReminderHour(hour) },
                        label = { Text(label) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
