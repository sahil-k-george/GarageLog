package com.sahil.vehicletracker.ui.screens.documents

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.VehicleTrackerApp
import com.sahil.vehicletracker.domain.logic.DocumentStatusCalculator
import com.sahil.vehicletracker.ui.components.EmptyStateView
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.components.StatusBadge
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun DocumentDetailScreen(
    viewModel: DocumentDetailViewModel,
    onEditDocument: (Long) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val attachmentManager = (context.applicationContext as VehicleTrackerApp).container.attachmentManager
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var previewImageFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onDeleted()
    }

    if (uiState.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text("Delete Document?") },
            text = { Text("This will permanently remove the document and any locally attached files.") },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDelete) { Text("Cancel") }
            }
        )
    }

    previewImageFile?.let { file ->
        val bmp = remember(file.absolutePath) {
            runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
        }
        Dialog(onDismissRequest = { previewImageFile = null }) {
            GarageCard {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Attachment preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(400.dp)
                    )
                } else {
                    Text("Unable to decode image.")
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { previewImageFile = null },
                    modifier = Modifier.align(Alignment.End)
                ) { Text("Close") }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val doc = uiState.document
        if (doc == null) {
            if (!uiState.isLoading) {
                EmptyStateView(
                    icon = Icons.Rounded.Description,
                    title = "Document not found",
                    description = "This document may have been deleted.",
                    modifier = Modifier.padding(innerPadding)
                )
            }
            return@Scaffold
        }

        val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }
        val statusInfo = uiState.statusInfo

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.customTitle ?: uiState.typeName,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${uiState.vehicleName}  •  ${uiState.typeName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    statusInfo?.let {
                        StatusBadge(text = it.status.label, tone = it.status.toTone())
                    }
                }
                statusInfo?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = DocumentStatusCalculator.formatRemainingText(it),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onEditDocument(doc.id) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit")
                    }
                    OutlinedButton(
                        onClick = viewModel::requestDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete")
                    }
                }
            }

            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text("Document Information", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                DetailRow("Expiry Date", LocalDate.ofEpochDay(doc.expiryDateEpochDay).format(dateFormatter))
                DetailRow(
                    "Issue Date",
                    doc.issueDateEpochDay?.let { LocalDate.ofEpochDay(it).format(dateFormatter) } ?: "Not set"
                )
                DetailRow("Document Number", doc.documentNumber ?: "Not set")
                if (!doc.notes.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Notes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(doc.notes, style = MaterialTheme.typography.bodyMedium)
                }
            }

            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text("Attachments (${uiState.attachments.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (uiState.attachments.isEmpty()) {
                    Text(
                        text = "No files attached.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.attachments.forEach { att ->
                            val resolved = attachmentManager.resolveFile(att.relativePath)
                            val isPdf = att.mimeType == "application/pdf"
                            GarageCard(
                                onClick = {
                                    if (resolved == null) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Attachment file is missing or unreadable.")
                                        }
                                    } else if (!isPdf) {
                                        previewImageFile = resolved
                                    } else {
                                        val uri = attachmentManager.getFileProviderUri(resolved)
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, att.mimeType)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        try {
                                            context.startActivity(intent)
                                        } catch (_: ActivityNotFoundException) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("No PDF viewer app installed on this device.")
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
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
                                            imageVector = when {
                                                resolved == null -> Icons.Rounded.BrokenImage
                                                isPdf -> Icons.Rounded.PictureAsPdf
                                                else -> Icons.Rounded.Image
                                            },
                                            contentDescription = null,
                                            tint = if (resolved == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = att.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (resolved == null) "File missing" else "${(att.sizeBytes / 1024).coerceAtLeast(1)} KB",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (resolved == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (resolved != null) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open attachment")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
