package com.sahil.vehicletracker.ui.screens.documents

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.ui.components.GarageCard
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddEditDocumentScreen(
    viewModel: AddEditDocumentViewModel,
    onSaved: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showIssuePicker by remember { mutableStateOf(false) }
    var showExpiryPicker by remember { mutableStateOf(false) }
    var showCustomTypeDialog by remember { mutableStateOf(false) }
    var customTypeName by remember { mutableStateOf("") }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onAttachmentPicked(uri)
        }
    }

    LaunchedEffect(uiState.savedDocumentId) {
        uiState.savedDocumentId?.let(onSaved)
    }

    if (showCustomTypeDialog) {
        AlertDialog(
            onDismissRequest = {
                showCustomTypeDialog = false
                viewModel.clearCustomTypeError()
            },
            title = { Text("New Document Category") },
            text = {
                Column {
                    OutlinedTextField(
                        value = customTypeName,
                        onValueChange = { customTypeName = it },
                        label = { Text("Category Name") },
                        placeholder = { Text("e.g., Warranty, Permit") },
                        isError = uiState.customTypeError != null,
                        supportingText = uiState.customTypeError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addCustomDocumentType(customTypeName) {
                            customTypeName = ""
                            showCustomTypeDialog = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCustomTypeDialog = false
                        viewModel.clearCustomTypeError()
                    }
                ) { Text("Cancel") }
            }
        )
    }

    if (showIssuePicker) {
        val initialMillis = uiState.issueDateEpochDay?.let {
            LocalDate.ofEpochDay(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showIssuePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val epochDay = state.selectedDateMillis?.let {
                        Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    viewModel.onIssueDateChanged(epochDay)
                    showIssuePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showIssuePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }

    if (showExpiryPicker) {
        val initialMillis = uiState.expiryDateEpochDay?.let {
            LocalDate.ofEpochDay(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showExpiryPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        val epochDay = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        viewModel.onExpiryDateChanged(epochDay)
                    }
                    showExpiryPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showExpiryPicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Vehicle *", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.vehicles.forEach { vehicle ->
                    FilterChip(
                        selected = uiState.selectedVehicleId == vehicle.id,
                        onClick = { viewModel.onVehicleSelected(vehicle.id) },
                        label = { Text(vehicle.nickname) }
                    )
                }
            }
            uiState.vehicleError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Document Category *", style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { showCustomTypeDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Custom Type")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.documentTypes.forEach { type ->
                    FilterChip(
                        selected = uiState.selectedTypeId == type.id,
                        onClick = { viewModel.onTypeSelected(type.id) },
                        label = { Text(type.name) }
                    )
                }
            }
            uiState.typeError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }

        OutlinedTextField(
            value = uiState.expiryDateEpochDay?.let { LocalDate.ofEpochDay(it).format(dateFormatter) }.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Expiry Date *") },
            placeholder = { Text("Select expiry date") },
            isError = uiState.expiryDateError != null,
            supportingText = uiState.expiryDateError?.let { err -> { Text(err) } },
            trailingIcon = {
                IconButton(onClick = { showExpiryPicker = true }) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = "Pick expiry date")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showExpiryPicker = true }
        )

        OutlinedTextField(
            value = uiState.customTitle,
            onValueChange = viewModel::onCustomTitleChanged,
            label = { Text("Custom Name / Label (Optional)") },
            placeholder = { Text("e.g., Comprehensive Policy 2026") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.documentNumber,
            onValueChange = viewModel::onDocumentNumberChanged,
            label = { Text("Document Number (Optional)") },
            placeholder = { Text("Policy or certificate number") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.issueDateEpochDay?.let { LocalDate.ofEpochDay(it).format(dateFormatter) }.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Issue Date (Optional)") },
            placeholder = { Text("Select issue date") },
            trailingIcon = {
                Row {
                    if (uiState.issueDateEpochDay != null) {
                        IconButton(onClick = { viewModel.onIssueDateChanged(null) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Clear issue date")
                        }
                    }
                    IconButton(onClick = { showIssuePicker = true }) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = "Pick issue date")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showIssuePicker = true }
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Attachments (PDF / Images)", style = MaterialTheme.typography.labelLarge)
            OutlinedButton(
                onClick = {
                    filePickerLauncher.launch(
                        arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp")
                    )
                }
            ) {
                Icon(Icons.Rounded.AttachFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Attach PDF or Image")
            }
            uiState.attachmentError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            uiState.existingAttachments.forEach { att ->
                AttachmentRow(
                    name = att.displayName,
                    isPdf = att.mimeType == "application/pdf",
                    onRemove = { viewModel.removeExistingAttachment(att) }
                )
            }
            uiState.pendingNewAttachments.forEach { att ->
                AttachmentRow(
                    name = att.displayName,
                    isPdf = att.mimeType == "application/pdf",
                    onRemove = { viewModel.removePendingAttachment(att) }
                )
            }
        }

        OutlinedTextField(
            value = uiState.notes,
            onValueChange = viewModel::onNotesChanged,
            label = { Text("Notes (Optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = viewModel::saveDocument,
            enabled = !uiState.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                when {
                    uiState.isSaving -> "Saving..."
                    uiState.documentId > 0L -> "Save Document"
                    else -> "Add Document"
                }
            )
        }
    }
}

@Composable
private fun AttachmentRow(
    name: String,
    isPdf: Boolean,
    onRemove: () -> Unit
) {
    GarageCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.AttachFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove attachment")
            }
        }
    }
}
