package com.sahil.vehicletracker.ui.screens.export

import android.content.Intent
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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.data.export.CsvReportType
import com.sahil.vehicletracker.data.export.ExportFormat
import com.sahil.vehicletracker.data.export.PdfReportType
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.theme.LocalSemanticColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    viewModel: ExportViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> if (uri != null) viewModel.saveToUri(uri) }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) viewModel.saveToUri(uri) }

    LaunchedEffect(state.sharePayload) {
        val payload = state.sharePayload ?: return@LaunchedEffect
        val (fileName, mimeType, file) = payload
        val uri = viewModel.getFileProviderUri(file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share $fileName"))
        viewModel.consumeSharePayload()
    }

    if (pickingStartDate || pickingEndDate) {
        val currentEpoch = if (pickingStartDate) state.startDateEpochDay else state.endDateEpochDay
        val initialMillis = currentEpoch?.let {
            LocalDate.ofEpochDay(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = {
                pickingStartDate = false
                pickingEndDate = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val epoch = pickerState.selectedDateMillis?.let {
                            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        }
                        if (pickingStartDate) viewModel.setStartDate(epoch) else viewModel.setEndDate(epoch)
                        pickingStartDate = false
                        pickingEndDate = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pickingStartDate = false
                        pickingEndDate = false
                    }
                ) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.isExporting) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        state.feedbackMessage?.let { msg ->
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.isError) LocalSemanticColors.current.overdue else LocalSemanticColors.current.active
                )
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Export Format", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportFormat.entries.forEach { fmt ->
                    FilterChip(
                        selected = state.selectedFormat == fmt,
                        onClick = { viewModel.selectFormat(fmt) },
                        label = { Text(fmt.label) }
                    )
                }
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Report Type", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.selectedFormat == ExportFormat.PDF) {
                    PdfReportType.entries.forEach { type ->
                        FilterChip(
                            selected = state.selectedPdfType == type,
                            onClick = { viewModel.selectPdfType(type) },
                            label = { Text(type.label) }
                        )
                    }
                } else {
                    CsvReportType.entries.forEach { type ->
                        FilterChip(
                            selected = state.selectedCsvType == type,
                            onClick = { viewModel.selectCsvType(type) },
                            label = { Text(type.label) }
                        )
                    }
                }
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Vehicle Scope", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedVehicleId == null,
                    onClick = { viewModel.selectVehicle(null) },
                    label = { Text("All Vehicles") }
                )
                state.vehicles.forEach { v ->
                    FilterChip(
                        selected = state.selectedVehicleId == v.id,
                        onClick = { viewModel.selectVehicle(v.id) },
                        label = { Text(v.nickname) }
                    )
                }
            }
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Date Range (Optional)", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.startDateEpochDay?.let { LocalDate.ofEpochDay(it).format(dateFormatter) } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("From") },
                    placeholder = { Text("Any") },
                    trailingIcon = {
                        Row {
                            if (state.startDateEpochDay != null) {
                                IconButton(onClick = { viewModel.setStartDate(null) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Clear start date")
                                }
                            }
                            IconButton(onClick = { pickingStartDate = true }) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = "Pick start date")
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clickable { pickingStartDate = true }
                )
                OutlinedTextField(
                    value = state.endDateEpochDay?.let { LocalDate.ofEpochDay(it).format(dateFormatter) } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("To") },
                    placeholder = { Text("Any") },
                    trailingIcon = {
                        Row {
                            if (state.endDateEpochDay != null) {
                                IconButton(onClick = { viewModel.setEndDate(null) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Clear end date")
                                }
                            }
                            IconButton(onClick = { pickingEndDate = true }) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = "Pick end date")
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clickable { pickingEndDate = true }
                )
            }
        }

        Button(
            onClick = {
                val name = viewModel.suggestedFileName()
                if (state.selectedFormat == ExportFormat.PDF) {
                    savePdfLauncher.launch(name)
                } else {
                    saveCsvLauncher.launch(name)
                }
            },
            enabled = !state.isExporting,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.SaveAlt, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Save ${state.selectedFormat.label}")
        }

        OutlinedButton(
            onClick = viewModel::shareExport,
            enabled = !state.isExporting,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Share ${state.selectedFormat.label}")
        }
    }
}
