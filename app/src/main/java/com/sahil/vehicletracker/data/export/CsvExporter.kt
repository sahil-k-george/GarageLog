package com.sahil.vehicletracker.data.export

import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.OdometerReadingEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.domain.logic.DocumentStatusCalculator
import com.sahil.vehicletracker.domain.model.DistanceUnit
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object CsvExporter {

    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun escapeField(value: String?): String {
        if (value == null) return ""
        val needsQuoting = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        return if (needsQuoting) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    fun formatCsvRow(fields: List<String?>): String =
        fields.joinToString(",") { escapeField(it) }

    fun exportMaintenanceRecords(
        records: List<MaintenanceRecordEntity>,
        vehiclesById: Map<Long, VehicleEntity>,
        categoryNamesById: Map<Long, String>,
        unit: DistanceUnit
    ): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(
            formatCsvRow(
                listOf(
                    "Record ID",
                    "Vehicle",
                    "Registration Number",
                    "Category",
                    "Completion Date",
                    "Odometer (${unit.label})",
                    "Cost",
                    "Workshop",
                    "Parts Replaced",
                    "Notes"
                )
            )
        )
        records.forEach { rec ->
            val v = vehiclesById[rec.vehicleId]
            sb.appendLine(
                formatCsvRow(
                    listOf(
                        rec.id.toString(),
                        v?.nickname ?: "Vehicle",
                        v?.registrationNumber ?: "",
                        categoryNamesById[rec.categoryId] ?: "Maintenance",
                        LocalDate.ofEpochDay(rec.completionDateEpochDay).format(isoDateFormatter),
                        rec.odometerAtService?.toString() ?: "",
                        rec.cost?.let { String.format(Locale.US, "%.2f", it) } ?: "",
                        rec.workshopName ?: "",
                        rec.partsReplaced ?: "",
                        rec.notes ?: ""
                    )
                )
            )
        }
        return sb.toString()
    }

    fun exportOdometerHistory(
        readings: List<OdometerReadingEntity>,
        vehiclesById: Map<Long, VehicleEntity>,
        unit: DistanceUnit
    ): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(
            formatCsvRow(
                listOf(
                    "Reading ID",
                    "Vehicle",
                    "Registration Number",
                    "Recorded Date",
                    "Odometer (${unit.label})",
                    "Source",
                    "Notes"
                )
            )
        )
        readings.forEach { r ->
            val v = vehiclesById[r.vehicleId]
            sb.appendLine(
                formatCsvRow(
                    listOf(
                        r.id.toString(),
                        v?.nickname ?: "Vehicle",
                        v?.registrationNumber ?: "",
                        LocalDate.ofEpochDay(r.recordedDateEpochDay).format(isoDateFormatter),
                        r.reading.toString(),
                        r.source.name,
                        r.notes ?: ""
                    )
                )
            )
        }
        return sb.toString()
    }

    fun exportDocuments(
        documents: List<VehicleDocumentEntity>,
        vehiclesById: Map<Long, VehicleEntity>,
        docTypeNamesById: Map<Long, String>,
        expiringSoonThresholdDays: Int,
        today: LocalDate = LocalDate.now()
    ): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(
            formatCsvRow(
                listOf(
                    "Document ID",
                    "Vehicle",
                    "Registration Number",
                    "Document Type",
                    "Title",
                    "Document Number",
                    "Issue Date",
                    "Expiry Date",
                    "Status",
                    "Days Remaining",
                    "Notes"
                )
            )
        )
        documents.forEach { doc ->
            val v = vehiclesById[doc.vehicleId]
            val statusInfo = DocumentStatusCalculator.evaluate(
                expiryDateEpochDay = doc.expiryDateEpochDay,
                expiringSoonThresholdDays = expiringSoonThresholdDays,
                today = today
            )
            sb.appendLine(
                formatCsvRow(
                    listOf(
                        doc.id.toString(),
                        v?.nickname ?: "Vehicle",
                        v?.registrationNumber ?: "",
                        docTypeNamesById[doc.documentTypeId] ?: "Document",
                        doc.customTitle ?: "",
                        doc.documentNumber ?: "",
                        doc.issueDateEpochDay?.let { LocalDate.ofEpochDay(it).format(isoDateFormatter) } ?: "",
                        LocalDate.ofEpochDay(doc.expiryDateEpochDay).format(isoDateFormatter),
                        statusInfo.status.label,
                        statusInfo.daysRemaining.toString(),
                        doc.notes ?: ""
                    )
                )
            )
        }
        return sb.toString()
    }
}
