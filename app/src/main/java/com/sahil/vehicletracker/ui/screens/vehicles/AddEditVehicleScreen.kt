package com.sahil.vehicletracker.ui.screens.vehicles

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.domain.model.FuelType
import com.sahil.vehicletracker.domain.model.VehicleCategory
import com.sahil.vehicletracker.domain.model.VehiclePhotoSource
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.components.VehicleHeroImage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddEditVehicleScreen(
    viewModel: AddEditVehicleViewModel,
    onSaved: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAdditionalDetails by rememberSaveable { mutableStateOf(uiState.vehicleId > 0L) }
    var showPurchaseDatePicker by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onPhotoPicked(uri)
        }
    }

    LaunchedEffect(uiState.savedVehicleId) {
        uiState.savedVehicleId?.let(onSaved)
    }

    if (uiState.showOnlineOptInDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissOnlineOptInDialog,
            title = { Text("Enable Online Image Lookup?") },
            text = {
                Text(
                    "GarageLog will search Wikimedia Commons using only the manufacturer, model, and category you entered. " +
                        "Registration numbers, nicknames, documents, and personal data are never sent. You can disable this anytime in Settings."
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::enableOnlineLookupAndSearch) {
                    Text("Enable & Search")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissOnlineOptInDialog) {
                    Text("Keep Generic")
                }
            }
        )
    }

    if (uiState.showOnlinePickerDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissOnlinePickerDialog,
            title = { Text("Select Model Image") },
            text = {
                if (uiState.isSearchingOnline) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Searching Wikimedia Commons...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.onlineOptions, key = { it.candidate.thumbnailUrl }) { option ->
                            GarageCard(
                                onClick = { viewModel.selectOnlineOption(option) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                option.previewBitmap?.let { bmp ->
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = option.candidate.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(120.dp)
                                            .clip(MaterialTheme.shapes.small)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                Text(
                                    text = option.candidate.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = option.candidate.attribution,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissOnlinePickerDialog) {
                    Text("Keep Generic")
                }
            }
        )
    }

    if (showPurchaseDatePicker) {
        val initialMillis = uiState.purchaseDateEpochDay?.let {
            LocalDate.ofEpochDay(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPurchaseDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        val epochDay = selectedMillis?.let {
                            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        }
                        viewModel.onPurchaseDateChanged(epochDay)
                        showPurchaseDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPurchaseDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Required Details",
            style = MaterialTheme.typography.titleMedium
        )

        OutlinedTextField(
            value = uiState.nickname,
            onValueChange = viewModel::onNicknameChanged,
            label = { Text("Vehicle Nickname *") },
            placeholder = { Text("e.g., Dad's Swift, My Activa") },
            isError = uiState.nicknameError != null,
            supportingText = uiState.nicknameError?.let { err -> { Text(err) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Category *",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VehicleCategory.entries.forEach { category ->
                    FilterChip(
                        selected = uiState.category == category,
                        onClick = { viewModel.onCategoryChanged(category) },
                        label = { Text(category.displayName) }
                    )
                }
            }
        }

        Text(
            text = "Basic Information (Optional)",
            style = MaterialTheme.typography.titleMedium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = uiState.manufacturer,
                onValueChange = viewModel::onManufacturerChanged,
                label = { Text("Manufacturer") },
                placeholder = { Text("Honda, Maruti") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = uiState.model,
                onValueChange = viewModel::onModelChanged,
                label = { Text("Model") },
                placeholder = { Text("Activa 6G, Swift") },
                singleLine = true,
                keyboardOptions = KeyboardCapitalization.let {
                    KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                },
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = uiState.registrationNumber,
            onValueChange = viewModel::onRegistrationChanged,
            label = { Text("Registration Number") },
            placeholder = { Text("e.g., MH12AB1234") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.fillMaxWidth()
        )

        GarageCard(
            onClick = { showAdditionalDetails = !showAdditionalDetails },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Additional Specifications",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Fuel type, odometer, purchase date, photo & notes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (showAdditionalDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showAdditionalDetails) "Collapse" else "Expand"
                )
            }
        }

        AnimatedVisibility(visible = showAdditionalDetails) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Fuel Type",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FuelType.entries.forEach { fuel ->
                            FilterChip(
                                selected = uiState.fuelType == fuel,
                                onClick = {
                                    viewModel.onFuelTypeChanged(
                                        if (uiState.fuelType == fuel) null else fuel
                                    )
                                },
                                label = { Text(fuel.displayName) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.currentOdometer,
                    onValueChange = viewModel::onOdometerChanged,
                    label = { Text("Current Odometer Reading") },
                    placeholder = { Text("e.g., 14500") },
                    isError = uiState.odometerError != null,
                    supportingText = uiState.odometerError?.let { err -> { Text(err) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.engineCapacity,
                    onValueChange = viewModel::onEngineCapacityChanged,
                    label = { Text("Engine / Motor Capacity") },
                    placeholder = { Text("e.g., 125 cc, 1.2 L, 40 kWh") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val formattedPurchaseDate = uiState.purchaseDateEpochDay?.let {
                    LocalDate.ofEpochDay(it).format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                } ?: ""

                OutlinedTextField(
                    value = formattedPurchaseDate,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Purchase Date") },
                    placeholder = { Text("Select date") },
                    trailingIcon = {
                        Row {
                            if (uiState.purchaseDateEpochDay != null) {
                                IconButton(onClick = { viewModel.onPurchaseDateChanged(null) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Clear purchase date")
                                }
                            }
                            IconButton(onClick = { showPurchaseDatePicker = true }) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = "Pick purchase date")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPurchaseDatePicker = true }
                )

                GarageCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Vehicle Image",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(10.dp))
                    VehicleHeroImage(
                        photoPath = uiState.photoPath,
                        category = uiState.category,
                        contentDescription = "Vehicle photo preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                    if (uiState.photoSource == VehiclePhotoSource.ONLINE_RETRIEVED &&
                        !uiState.photoAttribution.isNullOrBlank()
                    ) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = uiState.photoAttribution!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(arrayOf("image/jpeg", "image/png", "image/webp"))
                            }
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (uiState.photoPath == null) "Upload Photo" else "Change Photo")
                        }
                        OutlinedButton(onClick = viewModel::onFindOnlineImageClicked) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Find Model Image")
                        }
                        if (uiState.photoPath != null) {
                            TextButton(onClick = viewModel::onRemovePhoto) {
                                Text("Use Generic Illustration")
                            }
                        }
                    }
                    uiState.photoError?.let { err ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    uiState.onlineSearchError?.let { err ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.notes,
                    onValueChange = viewModel::onNotesChanged,
                    label = { Text("Notes / Specifications") },
                    placeholder = { Text("Tyre size, battery spec, or general notes") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = viewModel::saveVehicle,
            enabled = !uiState.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = when {
                    uiState.isSaving -> "Saving..."
                    uiState.vehicleId > 0L -> "Save Changes"
                    else -> "Add Vehicle"
                }
            )
        }
    }
}
