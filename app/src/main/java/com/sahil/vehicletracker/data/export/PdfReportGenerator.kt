package com.sahil.vehicletracker.data.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.domain.logic.DocumentStatusCalculator
import com.sahil.vehicletracker.domain.logic.MaintenanceDueCalculator
import com.sahil.vehicletracker.domain.model.DistanceUnit
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PdfReportData(
    val reportType: PdfReportType,
    val vehicles: List<VehicleEntity>,
    val documents: List<VehicleDocumentEntity>,
    val schedules: List<MaintenanceScheduleEntity>,
    val records: List<MaintenanceRecordEntity>,
    val docTypeNamesById: Map<Long, String>,
    val categoryNamesById: Map<Long, String>,
    val distanceUnit: DistanceUnit,
    val expiringSoonThresholdDays: Int,
    val advanceDaysThreshold: Int,
    val advanceDistanceThreshold: Int,
    val startDateEpochDay: Long? = null,
    val endDateEpochDay: Long? = null,
    val generatedDate: LocalDate = LocalDate.now()
)

object PdfReportGenerator {

    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val FOOTER_Y = 812f
    private const val CONTENT_BOTTOM = 785f

    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

    interface PdfPageCanvas {
        fun drawText(text: String, x: Float, y: Float, paint: Paint)
        fun drawLine(startX: Float, startY: Float, stopX: Float, stopY: Float, paint: Paint)
    }

    interface PdfBackend {
        fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageCanvas
        fun finishPage()
        fun writeTo(outputStream: OutputStream)
        fun close()
    }

    private class AndroidPdfBackend : PdfBackend {
        private val doc = PdfDocument()
        private var activePage: PdfDocument.Page? = null

        override fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageCanvas {
            val info = PdfDocument.PageInfo.Builder(width, height, pageNumber).create()
            val page = doc.startPage(info)
            activePage = page
            val c: Canvas = page.canvas
            return object : PdfPageCanvas {
                override fun drawText(text: String, x: Float, y: Float, paint: Paint) {
                    c.drawText(text, x, y, paint)
                }

                override fun drawLine(startX: Float, startY: Float, stopX: Float, stopY: Float, paint: Paint) {
                    c.drawLine(startX, startY, stopX, stopY, paint)
                }
            }
        }

        override fun finishPage() {
            activePage?.let { doc.finishPage(it) }
            activePage = null
        }

        override fun writeTo(outputStream: OutputStream) {
            doc.writeTo(outputStream)
        }

        override fun close() {
            doc.close()
        }
    }

    fun generate(
        data: PdfReportData,
        outputStream: OutputStream,
        backendFactory: () -> PdfBackend = { AndroidPdfBackend() }
    ): Int {
        val backend = backendFactory()
        val state = PageCursor(backend, data.reportType.label, data.generatedDate)

        try {
            val rangeLabel = formatDateRange(data.startDateEpochDay, data.endDateEpochDay)
            if (rangeLabel != null) {
                state.drawMuted("Date Range: $rangeLabel")
                state.advance(8f)
            }

            if (data.vehicles.isEmpty()) {
                state.drawEmpty("No vehicles matched the selected export criteria.")
            } else {
                when (data.reportType) {
                    PdfReportType.VEHICLE_INFO -> renderVehicleInfo(state, data)
                    PdfReportType.DOCUMENT_EXPIRY -> renderDocumentExpiry(state, data)
                    PdfReportType.MAINTENANCE_HISTORY -> renderMaintenanceHistory(state, data)
                    PdfReportType.VEHICLE_SUMMARY -> renderVehicleSummary(state, data)
                }
            }

            state.finishCurrentPage()
            backend.writeTo(outputStream)
            outputStream.flush()
            return state.pageNumber
        } finally {
            backend.close()
        }
    }

    private fun renderVehicleInfo(state: PageCursor, data: PdfReportData) {
        data.vehicles.forEachIndexed { idx, v ->
            if (idx > 0) state.advance(12f)
            state.drawSectionHeader(v.nickname)
            val makeModel = listOfNotNull(v.manufacturer, v.model).joinToString(" ").ifBlank { "—" }
            state.drawKeyValue("Category", v.category.displayName)
            state.drawKeyValue("Manufacturer / Model", makeModel)
            state.drawKeyValue("Registration Number", v.registrationNumber ?: "—")
            state.drawKeyValue("Fuel Type", v.fuelType?.displayName ?: "—")
            state.drawKeyValue("Engine / Motor", v.engineCapacity ?: "—")
            state.drawKeyValue(
                "Current Odometer",
                v.currentOdometer?.let { "$it ${data.distanceUnit.label}" } ?: "—"
            )
            state.drawKeyValue(
                "Purchase Date",
                v.purchaseDateEpochDay?.let { LocalDate.ofEpochDay(it).format(dateFormatter) } ?: "—"
            )
            v.notes?.takeIf { it.isNotBlank() }?.let { state.drawKeyValue("Notes", it) }
        }
    }

    private fun renderDocumentExpiry(state: PageCursor, data: PdfReportData) {
        val vehiclesById = data.vehicles.associateBy { it.id }
        if (data.documents.isEmpty()) {
            state.drawEmpty("No documents found for the selected criteria.")
            return
        }
        data.documents.forEach { d ->
            val vName = vehiclesById[d.vehicleId]?.nickname ?: "Vehicle"
            val typeName = d.customTitle ?: data.docTypeNamesById[d.documentTypeId] ?: "Document"
            val status = DocumentStatusCalculator.evaluate(
                expiryDateEpochDay = d.expiryDateEpochDay,
                expiringSoonThresholdDays = data.expiringSoonThresholdDays,
                today = data.generatedDate
            )
            val expiryText = LocalDate.ofEpochDay(d.expiryDateEpochDay).format(dateFormatter)
            state.drawRow(
                title = "$vName — $typeName",
                subtitle = "Expires: $expiryText • ${status.status.label} (${DocumentStatusCalculator.formatRemainingText(status)})" +
                    (d.documentNumber?.let { " • No: $it" } ?: "")
            )
        }
    }

    private fun renderMaintenanceHistory(state: PageCursor, data: PdfReportData) {
        val vehiclesById = data.vehicles.associateBy { it.id }
        if (data.records.isEmpty()) {
            state.drawEmpty("No maintenance records found for the selected criteria.")
            return
        }
        data.records.forEach { rec ->
            val vName = vehiclesById[rec.vehicleId]?.nickname ?: "Vehicle"
            val catName = data.categoryNamesById[rec.categoryId] ?: "Maintenance"
            val dateText = LocalDate.ofEpochDay(rec.completionDateEpochDay).format(dateFormatter)
            val details = buildList {
                add(dateText)
                rec.odometerAtService?.let { add("$it ${data.distanceUnit.label}") }
                rec.cost?.let { add(String.format(Locale.US, "%.2f", it)) }
                rec.workshopName?.takeIf { it.isNotBlank() }?.let { add(it) }
            }.joinToString(" • ")
            state.drawRow(title = "$vName — $catName", subtitle = details)
            rec.partsReplaced?.takeIf { it.isNotBlank() }?.let {
                state.drawMuted("Parts: $it")
            }
        }
    }

    private fun renderVehicleSummary(state: PageCursor, data: PdfReportData) {
        data.vehicles.forEachIndexed { idx, v ->
            if (idx > 0) state.advance(14f)
            state.drawSectionHeader("${v.nickname} (${v.category.displayName})")
            val subtitle = listOfNotNull(v.manufacturer, v.model, v.registrationNumber).joinToString(" • ")
            if (subtitle.isNotBlank()) state.drawMuted(subtitle)

            val vDocs = data.documents.filter { it.vehicleId == v.id }
            state.drawSubHeader("Documents (${vDocs.size})")
            if (vDocs.isEmpty()) {
                state.drawMuted("No documents recorded.")
            } else {
                vDocs.forEach { d ->
                    val name = d.customTitle ?: data.docTypeNamesById[d.documentTypeId] ?: "Document"
                    val status = DocumentStatusCalculator.evaluate(
                        d.expiryDateEpochDay,
                        data.expiringSoonThresholdDays,
                        data.generatedDate
                    )
                    val expiry = LocalDate.ofEpochDay(d.expiryDateEpochDay).format(dateFormatter)
                    state.drawMuted("• $name: $expiry (${status.status.label})")
                }
            }

            val vSchedules = data.schedules.filter { it.vehicleId == v.id }
            state.drawSubHeader("Maintenance Schedules (${vSchedules.size})")
            if (vSchedules.isEmpty()) {
                state.drawMuted("No maintenance schedules configured.")
            } else {
                vSchedules.forEach { s ->
                    val cat = data.categoryNamesById[s.categoryId] ?: "Maintenance"
                    val due = MaintenanceDueCalculator.evaluate(
                        schedule = s,
                        currentOdometer = v.currentOdometer,
                        advanceDaysThreshold = data.advanceDaysThreshold,
                        advanceDistanceThreshold = data.advanceDistanceThreshold,
                        today = data.generatedDate
                    )
                    state.drawMuted("• $cat: ${due.status.label} — ${MaintenanceDueCalculator.formatSummary(due, data.distanceUnit)}")
                }
            }

            val vRecords = data.records.filter { it.vehicleId == v.id }.take(10)
            state.drawSubHeader("Service Records (${vRecords.size})")
            if (vRecords.isEmpty()) {
                state.drawMuted("No service records in range.")
            } else {
                vRecords.forEach { r ->
                    val cat = data.categoryNamesById[r.categoryId] ?: "Maintenance"
                    val dt = LocalDate.ofEpochDay(r.completionDateEpochDay).format(dateFormatter)
                    state.drawMuted("• $dt — $cat" + (r.odometerAtService?.let { " ($it ${data.distanceUnit.label})" } ?: ""))
                }
            }
        }
    }

    private fun formatDateRange(start: Long?, end: Long?): String? {
        if (start == null && end == null) return null
        val s = start?.let { LocalDate.ofEpochDay(it).format(dateFormatter) } ?: "Beginning"
        val e = end?.let { LocalDate.ofEpochDay(it).format(dateFormatter) } ?: "Present"
        return "$s to $e"
    }

    private class PageCursor(
        private val backend: PdfBackend,
        private val reportTitle: String,
        private val generatedDate: LocalDate
    ) {
        var pageNumber = 0
            private set
        private var canvas: PdfPageCanvas? = null
        private var y = MARGIN

        private val brandPaint = Paint().apply {
            color = Color.parseColor("#1E4D7B")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        private val titlePaint = Paint().apply {
            color = Color.parseColor("#111827")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        private val sectionPaint = Paint().apply {
            color = Color.parseColor("#1E4D7B")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        private val subHeaderPaint = Paint().apply {
            color = Color.parseColor("#111827")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        private val bodyPaint = Paint().apply {
            color = Color.parseColor("#1F2937")
            textSize = 10.5f
            isAntiAlias = true
        }
        private val mutedPaint = Paint().apply {
            color = Color.parseColor("#5A6577")
            textSize = 9.5f
            isAntiAlias = true
        }
        private val linePaint = Paint().apply {
            color = Color.parseColor("#D5DCE4")
            strokeWidth = 1f
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            finishCurrentPage()
            pageNumber += 1
            canvas = backend.startPage(PAGE_WIDTH, PAGE_HEIGHT, pageNumber)
            y = MARGIN

            canvas!!.drawText("GarageLog", MARGIN, y + 14f, brandPaint)
            val dateText = "Generated: ${generatedDate.format(dateFormatter)}"
            val dateWidth = mutedPaint.measureText(dateText)
            canvas!!.drawText(dateText, PAGE_WIDTH - MARGIN - dateWidth, y + 14f, mutedPaint)
            y += 22f
            canvas!!.drawText(reportTitle, MARGIN, y + 12f, titlePaint)
            y += 20f
            canvas!!.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 14f
        }

        fun finishCurrentPage() {
            val c = canvas ?: return
            c.drawLine(MARGIN, FOOTER_Y - 14f, PAGE_WIDTH - MARGIN, FOOTER_Y - 14f, linePaint)
            c.drawText("GarageLog — Local Vehicle Record", MARGIN, FOOTER_Y, mutedPaint)
            val pageLabel = "Page $pageNumber"
            val w = mutedPaint.measureText(pageLabel)
            c.drawText(pageLabel, PAGE_WIDTH - MARGIN - w, FOOTER_Y, mutedPaint)
            backend.finishPage()
            canvas = null
        }

        private fun ensureSpace(needed: Float) {
            if (y + needed > CONTENT_BOTTOM) {
                startNewPage()
            }
        }

        fun advance(amount: Float) {
            y += amount
        }

        fun drawSectionHeader(text: String) {
            ensureSpace(22f)
            canvas?.drawText(text.take(80), MARGIN, y + 12f, sectionPaint)
            y += 18f
        }

        fun drawSubHeader(text: String) {
            ensureSpace(18f)
            y += 4f
            canvas?.drawText(text.take(85), MARGIN, y + 10f, subHeaderPaint)
            y += 15f
        }

        fun drawKeyValue(key: String, value: String) {
            ensureSpace(16f)
            canvas?.drawText("$key: $value".take(95), MARGIN, y + 10f, bodyPaint)
            y += 15f
        }

        fun drawRow(title: String, subtitle: String) {
            ensureSpace(30f)
            canvas?.drawText(title.take(85), MARGIN, y + 10f, subHeaderPaint)
            y += 14f
            canvas?.drawText(subtitle.take(98), MARGIN + 8f, y + 10f, mutedPaint)
            y += 16f
        }

        fun drawMuted(text: String) {
            ensureSpace(15f)
            canvas?.drawText(text.take(98), MARGIN, y + 10f, mutedPaint)
            y += 14f
        }

        fun drawEmpty(text: String) {
            ensureSpace(24f)
            canvas?.drawText(text, MARGIN, y + 12f, mutedPaint)
            y += 22f
        }
    }
}
