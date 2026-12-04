package com.sahil.vehicletracker.ui.screens.export

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.export.CsvReportType
import com.sahil.vehicletracker.data.export.ExportFormat
import com.sahil.vehicletracker.data.export.ExportManager
import com.sahil.vehicletracker.data.export.ExportResult
import com.sahil.vehicletracker.data.export.PdfReportType
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.repository.VehicleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class ExportUiState(
    val vehicles: List<VehicleEntity> = emptyList(),
    val selectedVehicleId: Long? = null,
    val selectedFormat: ExportFormat = ExportFormat.PDF,
    val selectedPdfType: PdfReportType = PdfReportType.VEHICLE_SUMMARY,
    val selectedCsvType: CsvReportType = CsvReportType.MAINTENANCE_RECORDS,
    val startDateEpochDay: Long? = null,
    val endDateEpochDay: Long? = null,
    val isExporting: Boolean = false,
    val feedbackMessage: String? = null,
    val isError: Boolean = false,
    val sharePayload: Triple<String, String, File>? = null
)

class ExportViewModel(
    initialVehicleId: Long,
    vehicleRepository: VehicleRepository,
    private val exportManager: ExportManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ExportUiState(selectedVehicleId = initialVehicleId.takeIf { it > 0L })
    )
    val uiState: StateFlow<ExportUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            vehicleRepository.observeAllVehicles().collect { list ->
                _uiState.update { it.copy(vehicles = list) }
            }
        }
    }

    fun selectVehicle(vehicleId: Long?) {
        _uiState.update { it.copy(selectedVehicleId = vehicleId, feedbackMessage = null) }
    }

    fun selectFormat(format: ExportFormat) {
        _uiState.update { it.copy(selectedFormat = format, feedbackMessage = null) }
    }

    fun selectPdfType(type: PdfReportType) {
        _uiState.update { it.copy(selectedPdfType = type, feedbackMessage = null) }
    }

    fun selectCsvType(type: CsvReportType) {
        _uiState.update { it.copy(selectedCsvType = type, feedbackMessage = null) }
    }

    fun setStartDate(epochDay: Long?) {
        _uiState.update { it.copy(startDateEpochDay = epochDay) }
    }

    fun setEndDate(epochDay: Long?) {
        _uiState.update { it.copy(endDateEpochDay = epochDay) }
    }

    fun suggestedFileName(): String {
        val s = _uiState.value
        return exportManager.suggestedFileName(s.selectedFormat, s.selectedPdfType, s.selectedCsvType)
    }

    fun getFileProviderUri(file: File): Uri = exportManager.getFileProviderUri(file)

    fun saveToUri(uri: Uri) {
        val s = _uiState.value
        _uiState.update { it.copy(isExporting = true, feedbackMessage = null, isError = false) }
        viewModelScope.launch {
            val result = exportManager.exportToUri(
                uri = uri,
                format = s.selectedFormat,
                pdfType = s.selectedPdfType,
                csvType = s.selectedCsvType,
                vehicleIdFilter = s.selectedVehicleId,
                startDateEpochDay = s.startDateEpochDay,
                endDateEpochDay = s.endDateEpochDay
            )
            when (result) {
                is ExportResult.Saved -> _uiState.update {
                    it.copy(isExporting = false, feedbackMessage = result.message, isError = false)
                }
                is ExportResult.Error -> _uiState.update {
                    it.copy(isExporting = false, feedbackMessage = result.message, isError = true)
                }
                is ExportResult.ShareReady -> Unit
            }
        }
    }

    fun shareExport() {
        val s = _uiState.value
        _uiState.update { it.copy(isExporting = true, feedbackMessage = null, isError = false) }
        viewModelScope.launch {
            val result = exportManager.prepareShareFile(
                format = s.selectedFormat,
                pdfType = s.selectedPdfType,
                csvType = s.selectedCsvType,
                vehicleIdFilter = s.selectedVehicleId,
                startDateEpochDay = s.startDateEpochDay,
                endDateEpochDay = s.endDateEpochDay
            )
            when (result) {
                is ExportResult.ShareReady -> _uiState.update {
                    it.copy(
                        isExporting = false,
                        sharePayload = Triple(result.fileName, result.mimeType, result.file)
                    )
                }
                is ExportResult.Error -> _uiState.update {
                    it.copy(isExporting = false, feedbackMessage = result.message, isError = true)
                }
                is ExportResult.Saved -> Unit
            }
        }
    }

    fun consumeSharePayload() {
        _uiState.update { it.copy(sharePayload = null) }
    }

    companion object {
        fun factory(
            initialVehicleId: Long,
            vehicleRepository: VehicleRepository,
            exportManager: ExportManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ExportViewModel(initialVehicleId, vehicleRepository, exportManager) as T
            }
        }
    }
}
