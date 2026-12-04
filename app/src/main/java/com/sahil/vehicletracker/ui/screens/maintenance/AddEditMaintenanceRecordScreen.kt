package com.sahil.vehicletracker.ui.screens.maintenance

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.text.input.KeyboardType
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
fun AddEditMaintenanceRecordScreen(
    viewModel: AddEditMaintenanceRecordViewModel,
    onSaved: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var showCustomCatDialog by remember { mutableStateOf(false) }
    var customCatName by remember { mutableStateOf("") }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.onAttachmentPicked(uri)
    }

    LaunchedEffect(uiState.savedRecordId) {
        uiState.savedRecordId?.let(onSaved)
    }

    if (showCustomCatDialog) {
        AlertDialog(
            onDismissRequest = {
                showCustomCatDialog = false
                viewModel.clearCustomCategoryError()
            },
            title = { Text("New Maintenance Category") },
            text = {
                OutlinedTextField(
                    value = customCatName,
                    onValueChange = { customCatName = it },
                    label = { Text("Category Name") },
                    isError = uiState.customCategoryError != null,
                    supportingText = uiState.customCategoryError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addCustomCategory(customCatName) {
                            customCatName = ""
                            showCustomCatDialog = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCustomCatDialog = false
                        viewModel.clearCustomCategoryError()
                    }
                ) { Text("Cancel") }
            }
        )
    }

    if (showDatePicker) {
        val initialMillis = LocalDate.ofEpochDay(uiState.completionDateEpochDay)
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        val epochDay = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        viewModel.onDateChanged(epochDay)
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Vehicle *", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.vehicles.forEach { v ->
                    FilterChip(
                        selected = uiState.selectedVehicleId == v.id,
                        onClick = { viewModel.onVehicleSelected(v.id) },
                        label = { Text(v.nickname) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Maintenance Category *", style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { showCustomCatDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Custom")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.categories.forEach { cat ->
                    FilterChip(
                        selected = uiState.selectedCategoryId == cat.id,
                        onClick = { viewModel.onCategorySelected(cat.id) },
                        label = { Text(cat.name) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = LocalDate.ofEpochDay(uiState.completionDateEpochDay).format(dateFormatter),
            onValueChange = {},
            readOnly = true,
            label = { Text("Completion Date *") },
            trailingIcon = {
                IconButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = "Pick completion date")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showDatePicker = true }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = uiState.odometerAtService,
                onValueChange = viewModel::onOdometerChanged,
                label = { Text("Odometer (Optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = uiState.cost,
                onValueChange = viewModel::onCostChanged,
                label = { Text("Cost (Optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = uiState.workshopName,
            onValueChange = viewModel::onWorkshopChanged,
            label = { Text("Workshop / Mechanic (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.partsReplaced,
            onValueChange = viewModel::onPartsChanged,
            label = { Text("Parts Replaced (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.notes,
            onValueChange = viewModel::onNotesChanged,
            label = { Text("Notes (Optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Bill / Receipt Attachments (Optional)", style = MaterialTheme.typography.labelLarge)
            OutlinedButton(
                onClick = {
                    receiptPicker.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp"))
                }
            ) {
                Icon(Icons.Rounded.AttachFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Attach Receipt")
            }
            uiState.attachmentError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            uiState.existingAttachments.forEach { att ->
                ReceiptAttachmentRow(att.displayName, att.mimeType == "application/pdf") {
                    viewModel.removeExistingAttachment(att)
                }
            }
            uiState.pendingNewAttachments.forEach { att ->
                ReceiptAttachmentRow(att.displayName, att.mimeType == "application/pdf") {
                    viewModel.removePendingAttachment(att)
                }
            }
        }

        uiState.validationError?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = viewModel::saveRecord,
            enabled = !uiState.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(if (uiState.isSaving) "Saving..." else "Save Maintenance Record")
        }
    }
}

@Composable
private fun ReceiptAttachmentRow(name: String, isPdf: Boolean, onRemove: () -> Unit) {
    GarageCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.AttachFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove attachment")
            }
        }
    }
}
