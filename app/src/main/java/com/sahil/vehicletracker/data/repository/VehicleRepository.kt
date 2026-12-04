package com.sahil.vehicletracker.data.repository

import androidx.room.withTransaction
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.OdometerReadingEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.local.files.AttachmentManager
import com.sahil.vehicletracker.domain.model.OdometerSource
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class VehicleDeletionImpact(
    val documentCount: Int,
    val scheduleCount: Int,
    val maintenanceRecordCount: Int,
    val attachmentCount: Int
)

class VehicleRepository(
    private val db: VehicleDatabase,
    private val attachmentManager: AttachmentManager,
    private val onDataChanged: () -> Unit = {}
) {
    private val vehicleDao = db.vehicleDao()
    private val documentDao = db.documentDao()
    private val maintenanceDao = db.maintenanceDao()
    private val odometerDao = db.odometerDao()

    fun observeAllVehicles(): Flow<List<VehicleEntity>> = vehicleDao.observeAllVehicles()

    fun observeVehicleById(id: Long): Flow<VehicleEntity?> = vehicleDao.observeVehicleById(id)

    suspend fun getVehicleById(id: Long): VehicleEntity? = vehicleDao.getVehicleById(id)

    suspend fun saveVehicle(vehicle: VehicleEntity): Long {
        val now = System.currentTimeMillis()
        val isNew = vehicle.id == 0L
        val oldPhotoPath = if (!isNew) vehicleDao.getVehicleById(vehicle.id)?.photoPath else null

        val savedId = db.withTransaction {
            if (isNew) {
                val newId = vehicleDao.insertVehicle(
                    vehicle.copy(createdAt = now, updatedAt = now)
                )
                vehicle.currentOdometer?.let { reading ->
                    odometerDao.insertReading(
                        OdometerReadingEntity(
                            vehicleId = newId,
                            reading = reading,
                            recordedDateEpochDay = LocalDate.now().toEpochDay(),
                            source = OdometerSource.VEHICLE_SETUP,
                            notes = "Initial odometer reading",
                            createdAt = now
                        )
                    )
                }
                newId
            } else {
                vehicleDao.updateVehicle(vehicle.copy(updatedAt = now))
                vehicle.id
            }
        }

        if (oldPhotoPath != null && oldPhotoPath != vehicle.photoPath) {
            attachmentManager.deleteFile(oldPhotoPath)
        }
        onDataChanged()
        return savedId
    }

    suspend fun getDeletionImpact(vehicleId: Long): VehicleDeletionImpact {
        val docs = vehicleDao.countDocumentsForVehicle(vehicleId)
        val schedules = vehicleDao.countSchedulesForVehicle(vehicleId)
        val records = vehicleDao.countRecordsForVehicle(vehicleId)
        val docAttachments = documentDao.getDocumentAttachmentsForVehicle(vehicleId).size
        val maintAttachments = maintenanceDao.getMaintenanceAttachmentsForVehicle(vehicleId).size
        val photoCount = if (vehicleDao.getVehicleById(vehicleId)?.photoPath != null) 1 else 0
        return VehicleDeletionImpact(
            documentCount = docs,
            scheduleCount = schedules,
            maintenanceRecordCount = records,
            attachmentCount = docAttachments + maintAttachments + photoCount
        )
    }

    suspend fun deleteVehicle(vehicle: VehicleEntity) {
        val pathsToDelete = mutableListOf<String>()
        vehicle.photoPath?.let { pathsToDelete.add(it) }
        documentDao.getDocumentAttachmentsForVehicle(vehicle.id).forEach {
            pathsToDelete.add(it.relativePath)
        }
        maintenanceDao.getMaintenanceAttachmentsForVehicle(vehicle.id).forEach {
            pathsToDelete.add(it.relativePath)
        }

        db.withTransaction {
            vehicleDao.deleteVehicle(vehicle)
        }

        attachmentManager.deleteFiles(pathsToDelete)
        onDataChanged()
    }
}
