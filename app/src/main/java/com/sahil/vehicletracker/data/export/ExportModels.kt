package com.sahil.vehicletracker.data.export

enum class ExportFormat(val label: String, val mimeType: String, val extension: String) {
    PDF("PDF Report", "application/pdf", "pdf"),
    CSV("CSV Spreadsheet", "text/csv", "csv")
}

enum class PdfReportType(val label: String) {
    VEHICLE_SUMMARY("Vehicle Summary"),
    VEHICLE_INFO("Vehicle Information"),
    MAINTENANCE_HISTORY("Maintenance History"),
    DOCUMENT_EXPIRY("Document Expiry")
}

enum class CsvReportType(val label: String) {
    MAINTENANCE_RECORDS("Maintenance Records"),
    ODOMETER_HISTORY("Odometer History"),
    DOCUMENT_INFO("Document Information")
}

sealed class ExportResult {
    data class Saved(val message: String) : ExportResult()
    data class ShareReady(val fileName: String, val mimeType: String, val file: java.io.File) : ExportResult()
    data class Error(val message: String) : ExportResult()
}
