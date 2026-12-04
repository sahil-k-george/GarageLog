package com.sahil.vehicletracker.ui.screens.settings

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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.BuildConfig
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.theme.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenNotifications: () -> Unit,
    onOpenDocumentCategories: () -> Unit,
    onOpenMaintenanceCategories: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenCalendarSettings: () -> Unit,
    onOpenLegalAndInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Appearance", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = {
                            Text(
                                when (mode) {
                                    ThemeMode.SYSTEM -> "System"
                                    ThemeMode.LIGHT -> "Light"
                                    ThemeMode.DARK -> "Dark"
                                }
                            )
                        }
                    )
                }
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Distance Unit", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DistanceUnit.entries.forEach { unit ->
                    FilterChip(
                        selected = prefs.distanceUnit == unit,
                        onClick = { viewModel.setDistanceUnit(unit) },
                        label = { Text("${unit.fullLabel} (${unit.label})") }
                    )
                }
            }
        }

        SettingsNavCard(
            icon = Icons.Rounded.Notifications,
            title = "Notification Preferences",
            subtitle = "Document & maintenance reminder schedules",
            onClick = onOpenNotifications
        )

        SettingsNavCard(
            icon = Icons.Rounded.Description,
            title = "Document Categories",
            subtitle = "Manage default and custom document types",
            onClick = onOpenDocumentCategories
        )

        SettingsNavCard(
            icon = Icons.Rounded.Build,
            title = "Maintenance Categories",
            subtitle = "Manage service and component categories",
            onClick = onOpenMaintenanceCategories
        )

        SettingsNavCard(
            icon = Icons.Rounded.Backup,
            title = "Backup & Restore",
            subtitle = "Local ZIP and password-encrypted backups",
            onClick = onOpenBackupRestore
        )

        SettingsNavCard(
            icon = Icons.Rounded.FileDownload,
            title = "Export Reports & Data",
            subtitle = "Generate PDF reports and CSV spreadsheets",
            onClick = onOpenExport
        )

        SettingsNavCard(
            icon = Icons.Rounded.CalendarMonth,
            title = "Calendar Integration",
            subtitle = "Optional sync with Android Calendar",
            onClick = onOpenCalendarSettings
        )

        SettingsNavCard(
            icon = Icons.Rounded.Info,
            title = "Legal & Information",
            subtitle = "Terms, privacy policy, disclaimer, licences & about",
            onClick = onOpenLegalAndInfo
        )

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Online Vehicle Image Lookup", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Optional. When triggered, sends only manufacturer, model, and category to Wikimedia Commons. Vehicle records and documents are never uploaded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = prefs.onlineImageLookupEnabled,
                    onCheckedChange = viewModel::setOnlineImageLookupEnabled
                )
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Offline & Private by Design", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "GarageLog v${BuildConfig.VERSION_NAME} stores all vehicles, documents, attachments, and logs locally on your device. No accounts, no cloud database, and all core features work offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsNavCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    GarageCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}
