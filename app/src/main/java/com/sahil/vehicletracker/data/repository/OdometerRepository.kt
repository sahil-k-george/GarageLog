package com.sahil.vehicletracker.data.repository

import androidx.room.withTransaction
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.OdometerReadingEntity
import com.sahil.vehicletracker.domain.model.OdometerSource
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class OdometerRepository(
    private val db: VehicleDatabase,
    private val onDataChanged: () -> Unit = {}
) {
    private val odometerDao = db.odometerDao()
    private val vehicleDao = db.vehicleDao()

    fun observeReadingsForVehicle(vehicleId: Long): Flow<List<OdometerReadingEntity>> =
        odometerDao.observeReadingsForVehicle(vehicleId)

    suspend fun getLatestValidReading(vehicleId: Long): OdometerReadingEntity? =
        odometerDao.getLatestValidReading(vehicleId)

    suspend fun recordManualReading(
        vehicleId: Long,
        reading: Int,
        recordedDateEpochDay: Long = LocalDate.now().toEpochDay(),
        notes: String? = null
    ) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            odometerDao.insertReading(
                OdometerReadingEntity(
                    vehicleId = vehicleId,
                    reading = reading,
                    recordedDateEpochDay = recordedDateEpochDay,
                    source = OdometerSource.MANUAL_UPDATE,
                    notes = notes?.trim()?.ifEmpty { null },
                    createdAt = now
                )
            )
            vehicleDao.updateCurrentOdometer(vehicleId, reading, now)
        }
        onDataChanged()
    }

    suspend fun deleteReading(reading: OdometerReadingEntity) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            odometerDao.deleteReading(reading)
            val latest = odometerDao.getLatestValidReading(reading.vehicleId)
            vehicleDao.updateCurrentOdometer(reading.vehicleId, latest?.reading, now)
        }
    }
}
