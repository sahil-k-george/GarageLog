package com.sahil.vehicletracker.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.theme.LocalSemanticColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun BackupRestoreScreen(
    viewModel: BackupRestoreViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCreatePasswordDialog by remember { mutableStateOf(false) }
    var createPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var createPasswordError by remember { mutableStateOf<String?>(null) }

    var restorePassword by remember { mutableStateOf("") }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.onBackupDestinationPicked(uri)
        } else {
            viewModel.setPendingCreatePassword(null)
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onRestoreFilePicked(uri)
        }
    }

    if (showCreatePasswordDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreatePasswordDialog = false
                createPassword = ""
                confirmPassword = ""
                createPasswordError = null
            },
            title = { Text("Encrypt Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Choose a strong password. GarageLog never stores this password—if forgotten, the backup cannot be recovered.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = createPassword,
                        onValueChange = { createPassword = it; createPasswordError = null },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; createPasswordError = null },
                        label = { Text("Confirm Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        isError = createPasswordError != null,
                        supportingText = createPasswordError?.let { err -> { Text(err) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            createPassword.length < 6 -> createPasswordError = "Use at least 6 characters."
                            createPassword != confirmPassword -> createPasswordError = "Passwords do not match."
                            else -> {
                                val pwd = createPassword
                                showCreatePasswordDialog = false
                                createPassword = ""
                                confirmPassword = ""
                                createPasswordError = null
                                viewModel.setPendingCreatePassword(pwd)
                                val stamp = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")
                                    .withZone(ZoneId.systemDefault())
                                    .format(Instant.now())
                                createDocumentLauncher.launch("garagelog_encrypted_$stamp.zip")
                            }
                        }
                    }
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreatePasswordDialog = false
                        createPassword = ""
                        confirmPassword = ""
                        createPasswordError = null
                    }
                ) { Text("Cancel") }
            }
        )
    }

    state.pendingRestorePasswordPrompt?.let { summary ->
        AlertDialog(
            onDismissRequest = {
                restorePassword = ""
                viewModel.dismissPasswordPrompt()
            },
            title = { Text("Enter Backup Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This backup (${summary.vehicleCount} vehicles, ${summary.documentCount} documents) is encrypted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = restorePassword,
                        onValueChange = { restorePassword = it },
                        label = { Text("Backup Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pwd = restorePassword
                        restorePassword = ""
                        viewModel.submitRestorePassword(pwd)
                    }
                ) { Text("Decrypt") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        restorePassword = ""
                        viewModel.dismissPasswordPrompt()
                    }
                ) { Text("Cancel") }
            }
        )
    }

    state.pendingRestoreConfirm?.let { (summary, _) ->
        val createdText = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(summary.createdAtEpochMillis))

        AlertDialog(
            onDismissRequest = viewModel::cancelRestoreConfirm,
            title = { Text("Replace Existing Data?") },
            text = {
                Text(
                    "Backup from $createdText (App v${summary.appVersionName}):\n" +
                        "• ${summary.vehicleCount} vehicle(s)\n" +
                        "• ${summary.documentCount} document(s)\n" +
                        "• ${summary.scheduleCount} maintenance schedule(s)\n" +
                        "• ${summary.recordCount} service record(s)\n" +
                        "• ${summary.attachmentCount} attachment file(s)\n\n" +
                        "Restoring will replace all current vehicles, documents, maintenance records, and attachments on this device."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmRestore,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Restore & Replace") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelRestoreConfirm) { Text("Cancel") }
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
        if (state.isBusy) {
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = state.busyMessage ?: "Working...",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        state.feedbackMessage?.let { msg ->
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.isError) {
                        LocalSemanticColors.current.overdue
                    } else {
                        LocalSemanticColors.current.active
                    }
                )
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Last Local Backup", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            val lastText = state.lastBackupTimestamp?.let { ts ->
                DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")
                    .withZone(ZoneId.systemDefault())
                    .format(Instant.ofEpochMilli(ts))
            } ?: "No backup created on this device yet."
            Text(
                text = lastText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Create Backup", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Exports all vehicles, documents, maintenance schedules, service history, odometer readings, preferences, and local attachments into a single portable ZIP archive.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    viewModel.setPendingCreatePassword(null)
                    val stamp = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")
                        .withZone(ZoneId.systemDefault())
                        .format(Instant.now())
                    createDocumentLauncher.launch("garagelog_backup_$stamp.zip")
                },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Backup, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Create Standard Backup")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showCreatePasswordDialog = true },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Create Encrypted Backup")
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Restore Backup", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Select a previously created GarageLog ZIP backup. Archives are validated for integrity before any existing data is replaced.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    openDocumentLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Select Backup File to Restore")
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Recovery Guidance", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "• Store backups in a safe location (such as external storage or your personal drive).\n" +
                    "• Encrypted backups use AES-256-GCM; without the password, encrypted backups cannot be opened.\n" +
                    "• If a restore fails validation, your existing app data remains untouched.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
