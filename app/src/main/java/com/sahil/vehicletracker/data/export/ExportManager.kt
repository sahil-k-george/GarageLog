package com.sahil.vehicletracker.data.export

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class ExportManager(
    private val context: Context,
    private val db: VehicleDatabase,
    private val preferencesManager: PreferencesManager
) {

    private fun exportsCacheDir(): File = File(context.cacheDir, "exports").apply { mkdirs() }

    fun getFileProviderUri(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun suggestedFileName(
        format: ExportFormat,
        pdfType: PdfReportType,
        csvType: CsvReportType
    ): String {
        val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
        val slug = when (format) {
            ExportFormat.PDF -> pdfType.name.lowercase()
            ExportFormat.CSV -> csvType.name.lowercase()
        }
        return "garagelog_${slug}_$stamp.${format.extension}"
    }

    suspend fun exportToUri(
        uri: Uri,
        format: ExportFormat,
        pdfType: PdfReportType,
        csvType: CsvReportType,
        vehicleIdFilter: Long?,
        startDateEpochDay: Long?,
        endDateEpochDay: Long?
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            val out = context.contentResolver.openOutputStream(uri)
                ?: return@withContext ExportResult.Error("Unable to open destination file.")
            out.use {
                writeExportToStream(
                    outputStream = it,
                    format = format,
                    pdfType = pdfType,
                    csvType = csvType,
                    vehicleIdFilter = vehicleIdFilter,
                    startDateEpochDay = startDateEpochDay,
                    endDateEpochDay = endDateEpochDay
                )
            }
            ExportResult.Saved("Export saved successfully.")
        } catch (e: Exception) {
            ExportResult.Error("Export failed: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun prepareShareFile(
        format: ExportFormat,
        pdfType: PdfReportType,
        csvType: CsvReportType,
        vehicleIdFilter: Long?,
        startDateEpochDay: Long?,
        endDateEpochDay: Long?
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            val dir = exportsCacheDir()
            dir.listFiles()?.forEach { it.delete() }
            val fileName = suggestedFileName(format, pdfType, csvType)
            val file = File(dir, fileName)
            file.outputStream().use {
                writeExportToStream(
                    outputStream = it,
                    format = format,
                    pdfType = pdfType,
                    csvType = csvType,
                    vehicleIdFilter = vehicleIdFilter,
                    startDateEpochDay = startDateEpochDay,
                    endDateEpochDay = endDateEpochDay
                )
            }
            ExportResult.ShareReady(fileName = fileName, mimeType = format.mimeType, file = file)
        } catch (e: Exception) {
            ExportResult.Error("Failed to prepare export: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    private suspend fun writeExportToStream(
        outputStream: OutputStream,
        format: ExportFormat,
        pdfType: PdfReportType,
        csvType: CsvReportType,
        vehicleIdFilter: Long?,
        startDateEpochDay: Long?,
        endDateEpochDay: Long?
    ) {
        val prefs = preferencesManager.preferencesFlow.first()
        val allVehicles = db.vehicleDao().getAllVehicles()
        val vehicles = if (vehicleIdFilter != null && vehicleIdFilter > 0L) {
            allVehicles.filter { it.id == vehicleIdFilter }
        } else {
            allVehicles
        }
        val vehicleIds = vehicles.map { it.id }.toSet()
        val vehiclesById = vehicles.associateBy { it.id }

        val docTypes = db.documentDao().getAllDocumentTypes().associate { it.id to it.name }
        val categories = db.maintenanceDao().getAllCategories().associate { it.id to it.name }

        val documents = db.documentDao().getAllDocuments().filter { doc ->
            doc.vehicleId in vehicleIds &&
                (startDateEpochDay == null || doc.expiryDateEpochDay >= startDateEpochDay) &&
                (endDateEpochDay == null || doc.expiryDateEpochDay <= endDateEpochDay)
        }

        val schedules = db.maintenanceDao().getAllSchedules().filter { it.vehicleId in vehicleIds }

        val records = db.maintenanceDao().getAllRecords().filter { rec ->
            rec.vehicleId in vehicleIds &&
                (startDateEpochDay == null || rec.completionDateEpochDay >= startDateEpochDay) &&
                (endDateEpochDay == null || rec.completionDateEpochDay <= endDateEpochDay)
        }

        val odometerReadings = db.odometerDao().getAllReadings().filter { r ->
            r.vehicleId in vehicleIds &&
                (startDateEpochDay == null || r.recordedDateEpochDay >= startDateEpochDay) &&
                (endDateEpochDay == null || r.recordedDateEpochDay <= endDateEpochDay)
        }

        when (format) {
            ExportFormat.PDF -> {
                val reportData = PdfReportData(
                    reportType = pdfType,
                    vehicles = vehicles,
                    documents = documents,
                    schedules = schedules,
                    records = records,
                    docTypeNamesById = docTypes,
                    categoryNamesById = categories,
                    distanceUnit = prefs.distanceUnit,
                    expiringSoonThresholdDays = prefs.documentExpiringSoonThresholdDays,
                    advanceDaysThreshold = prefs.maintenanceAdvanceDays.maxOrNull() ?: 15,
                    advanceDistanceThreshold = prefs.maintenanceAdvanceDistance,
                    startDateEpochDay = startDateEpochDay,
                    endDateEpochDay = endDateEpochDay
                )
                PdfReportGenerator.generate(reportData, outputStream)
            }
            ExportFormat.CSV -> {
                val csv = when (csvType) {
                    CsvReportType.MAINTENANCE_RECORDS -> CsvExporter.exportMaintenanceRecords(
                        records = records,
                        vehiclesById = vehiclesById,
                        categoryNamesById = categories,
                        unit = prefs.distanceUnit
                    )
                    CsvReportType.ODOMETER_HISTORY -> CsvExporter.exportOdometerHistory(
                        readings = odometerReadings,
                        vehiclesById = vehiclesById,
                        unit = prefs.distanceUnit
                    )
                    CsvReportType.DOCUMENT_INFO -> CsvExporter.exportDocuments(
                        documents = documents,
                        vehiclesById = vehiclesById,
                        docTypeNamesById = docTypes,
                        expiringSoonThresholdDays = prefs.documentExpiringSoonThresholdDays
                    )
                }
                outputStream.write(csv.toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }
        }
    }
}
