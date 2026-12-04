package com.sahil.vehicletracker.ui.screens.odometer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.ui.components.EmptyStateView
import com.sahil.vehicletracker.ui.components.GarageCard
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun OdometerManagementScreen(
    viewModel: OdometerManagementViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    if (uiState.showOverridePrompt) {
        AlertDialog(
            onDismissRequest = viewModel::dismissOverridePrompt,
            title = { Text("Lower Odometer Reading") },
            text = {
                Text(
                    uiState.validationError
                        ?: "The entered reading is lower than the current odometer. Save anyway as a correction?"
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.submitReading(allowLowerOverride = true) }) {
                    Text("Save Correction")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissOverridePrompt) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = uiState.vehicle?.nickname ?: "Vehicle",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                val currentText = uiState.vehicle?.currentOdometer?.let {
                    "${NumberFormat.getIntegerInstance().format(it)} ${uiState.distanceUnit.label}"
                } ?: "Not recorded yet"
                Text(
                    text = currentText,
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }

        item {
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text("Update Odometer", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = uiState.inputReading,
                    onValueChange = viewModel::onInputChanged,
                    label = { Text("New Reading (${uiState.distanceUnit.label})") },
                    isError = uiState.validationError != null,
                    supportingText = uiState.validationError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = uiState.inputNotes,
                    onValueChange = viewModel::onNotesChanged,
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.submitReading(allowLowerOverride = false) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Reading")
                }
            }
        }

        item {
            Text("Reading History", style = MaterialTheme.typography.titleMedium)
        }

        if (!uiState.isLoading && uiState.readings.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Speed,
                    title = "No odometer logs yet",
                    description = "Record your current odometer reading to track distance-based maintenance."
                )
            }
        } else {
            items(uiState.readings, key = { it.id }) { entry ->
                GarageCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${NumberFormat.getIntegerInstance().format(entry.reading)} ${uiState.distanceUnit.label}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${LocalDate.ofEpochDay(entry.recordedDateEpochDay).format(dateFormatter)}  •  ${entry.source.name.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            entry.notes?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        IconButton(onClick = { viewModel.deleteReading(entry) }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete reading",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
