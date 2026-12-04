package com.sahil.vehicletracker

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sahil.vehicletracker.data.export.CsvExporter
import com.sahil.vehicletracker.data.export.PdfReportData
import com.sahil.vehicletracker.data.export.PdfReportGenerator
import com.sahil.vehicletracker.data.export.PdfReportType
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.OdometerReadingEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.domain.model.OdometerSource
import com.sahil.vehicletracker.domain.model.VehicleCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ExportTest {

    @Test
    fun csvExporter_escapesCommasQuotesNewlinesAndUnicode() {
        val vehicle = VehicleEntity(
            id = 1L,
            nickname = "City, \"Daily\" Car",
            category = VehicleCategory.CAR,
            registrationNumber = "MH12AB1234",
            createdAt = 1000L,
            updatedAt = 1000L
        )
        val record = MaintenanceRecordEntity(
            id = 10L,
            vehicleId = 1L,
            categoryId = 2L,
            completionDateEpochDay = LocalDate.of(2026, 5, 14).toEpochDay(),
            odometerAtService = 24500,
            cost = 4250.5,
            workshopName = "A1 Motors, Pune",
            partsReplaced = "Oil Filter, \"Synthetic\" Oil",
            notes = "Line 1\nLine 2 — ₹4250",
            createdAt = 1000L,
            updatedAt = 1000L
        )

        val csv = CsvExporter.exportMaintenanceRecords(
            records = listOf(record),
            vehiclesById = mapOf(1L to vehicle),
            categoryNamesById = mapOf(2L to "Engine Oil"),
            unit = DistanceUnit.KM
        )

        assertTrue(csv.startsWith("\uFEFFRecord ID,Vehicle,"))
        assertTrue(csv.contains("\"City, \"\"Daily\"\" Car\""))
        assertTrue(csv.contains("2026-05-14"))
        assertTrue(csv.contains("4250.50"))
        assertTrue(csv.contains("\"A1 Motors, Pune\""))
        assertTrue(csv.contains("\"Line 1\nLine 2 — ₹4250\""))
    }

    @Test
    fun csvExporter_exportsOdometerAndDocumentsWithIsoDates() {
        val vehicle = VehicleEntity(
            id = 1L,
            nickname = "Scooter",
            category = VehicleCategory.TWO_WHEELER,
            createdAt = 1000L,
            updatedAt = 1000L
        )
        val reading = OdometerReadingEntity(
            id = 5L,
            vehicleId = 1L,
            reading = 8120,
            recordedDateEpochDay = LocalDate.of(2026, 6, 1).toEpochDay(),
            source = OdometerSource.MANUAL_UPDATE,
            notes = "Monthly check",
            createdAt = 1000L
        )
        val doc = VehicleDocumentEntity(
            id = 7L,
            vehicleId = 1L,
            documentTypeId = 1L,
            documentNumber = "POL-9981",
            expiryDateEpochDay = LocalDate.of(2026, 12, 31).toEpochDay(),
            createdAt = 1000L,
            updatedAt = 1000L
        )

        val odoCsv = CsvExporter.exportOdometerHistory(listOf(reading), mapOf(1L to vehicle), DistanceUnit.KM)
        assertTrue(odoCsv.contains("2026-06-01,8120,MANUAL_UPDATE,Monthly check"))

        val docCsv = CsvExporter.exportDocuments(
            documents = listOf(doc),
            vehiclesById = mapOf(1L to vehicle),
            docTypeNamesById = mapOf(1L to "Insurance"),
            expiringSoonThresholdDays = 30,
            today = LocalDate.of(2026, 6, 1)
        )
        assertTrue(docCsv.contains("POL-9981"))
        assertTrue(docCsv.contains("2026-12-31,Active"))
    }

    @Test
    fun pdfReportGenerator_createsValidPdfForDataAndEmptyStates() {
        val drawnTexts = mutableListOf<String>()
        var closed = false
        val fakeBackendFactory = {
            object : PdfReportGenerator.PdfBackend {
                override fun startPage(width: Int, height: Int, pageNumber: Int) =
                    object : PdfReportGenerator.PdfPageCanvas {
                        override fun drawText(text: String, x: Float, y: Float, paint: android.graphics.Paint) {
                            drawnTexts += text
                        }

                        override fun drawLine(startX: Float, startY: Float, stopX: Float, stopY: Float, paint: android.graphics.Paint) = Unit
                    }

                override fun finishPage() = Unit
                override fun writeTo(outputStream: java.io.OutputStream) {
                    outputStream.write("%PDF-1.4\n".toByteArray(Charsets.US_ASCII))
                }
                override fun close() {
                    closed = true
                }
            }
        }

        val vehicle = VehicleEntity(
            id = 1L,
            nickname = "My Swift",
            category = VehicleCategory.CAR,
            manufacturer = "Maruti",
            model = "Swift",
            registrationNumber = "DL01CD4321",
            currentOdometer = 32000,
            createdAt = 1000L,
            updatedAt = 1000L
        )
        val out = ByteArrayOutputStream()
        val pages = PdfReportGenerator.generate(
            PdfReportData(
                reportType = PdfReportType.VEHICLE_SUMMARY,
                vehicles = listOf(vehicle),
                documents = emptyList(),
                schedules = emptyList(),
                records = emptyList(),
                docTypeNamesById = emptyMap(),
                categoryNamesById = emptyMap(),
                distanceUnit = DistanceUnit.KM,
                expiringSoonThresholdDays = 30,
                advanceDaysThreshold = 15,
                advanceDistanceThreshold = 500
            ),
            out,
            fakeBackendFactory
        )
        assertEquals(1, pages)
        assertTrue(closed)
        assertTrue(drawnTexts.any { it.contains("GarageLog") })
        assertTrue(drawnTexts.any { it.contains("My Swift") })
        assertTrue(drawnTexts.any { it.contains("Page 1") })

        drawnTexts.clear()
        val emptyOut = ByteArrayOutputStream()
        val emptyPages = PdfReportGenerator.generate(
            PdfReportData(
                reportType = PdfReportType.MAINTENANCE_HISTORY,
                vehicles = emptyList(),
                documents = emptyList(),
                schedules = emptyList(),
                records = emptyList(),
                docTypeNamesById = emptyMap(),
                categoryNamesById = emptyMap(),
                distanceUnit = DistanceUnit.KM,
                expiringSoonThresholdDays = 30,
                advanceDaysThreshold = 15,
                advanceDistanceThreshold = 500
            ),
            emptyOut,
            fakeBackendFactory
        )
        assertEquals(1, emptyPages)
        assertTrue(drawnTexts.any { it.contains("No vehicles matched") })
    }
}
