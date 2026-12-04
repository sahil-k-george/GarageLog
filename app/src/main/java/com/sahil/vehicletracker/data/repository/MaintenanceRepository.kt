package com.sahil.vehicletracker.data.repository

import androidx.room.withTransaction
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.AttachmentEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceCategoryEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.OdometerReadingEntity
import com.sahil.vehicletracker.data.local.files.AttachmentManager
import com.sahil.vehicletracker.data.local.files.CopiedAttachment
import com.sahil.vehicletracker.domain.logic.MaintenanceDueCalculator
import com.sahil.vehicletracker.domain.model.OdometerSource
import com.sahil.vehicletracker.domain.model.ReminderTargetType
import com.sahil.vehicletracker.domain.model.ScheduleType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

sealed class CategoryActionResult {
    data class Success(val id: Long) : CategoryActionResult()
    data class Error(val message: String) : CategoryActionResult()
}

class MaintenanceRepository(
    private val db: VehicleDatabase,
    private val attachmentManager: AttachmentManager,
    private val onDataChanged: () -> Unit = {}
) {
    private val maintenanceDao = db.maintenanceDao()
    private val vehicleDao = db.vehicleDao()
    private val odometerDao = db.odometerDao()
    private val reminderLogDao = db.reminderLogDao()

    fun observeCategories(): Flow<List<MaintenanceCategoryEntity>> = maintenanceDao.observeCategories()

    fun observeAllSchedules(): Flow<List<MaintenanceScheduleEntity>> = maintenanceDao.observeAllSchedules()

    fun observeSchedulesForVehicle(vehicleId: Long): Flow<List<MaintenanceScheduleEntity>> =
        maintenanceDao.observeSchedulesForVehicle(vehicleId)

    suspend fun getScheduleById(id: Long): MaintenanceScheduleEntity? = maintenanceDao.getScheduleById(id)

    fun observeAllRecords(): Flow<List<MaintenanceRecordEntity>> = maintenanceDao.observeAllRecords()

    fun observeRecordsForVehicle(vehicleId: Long): Flow<List<MaintenanceRecordEntity>> =
        maintenanceDao.observeRecordsForVehicle(vehicleId)

    fun observeRecordById(id: Long): Flow<MaintenanceRecordEntity?> = maintenanceDao.observeRecordById(id)

    suspend fun getRecordById(id: Long): MaintenanceRecordEntity? = maintenanceDao.getRecordById(id)

    fun observeAttachmentsForRecord(recordId: Long): Flow<List<AttachmentEntity>> =
        maintenanceDao.observeAttachmentsForRecord(recordId)

    suspend fun getAttachmentsForRecord(recordId: Long): List<AttachmentEntity> =
        maintenanceDao.getAttachmentsForRecord(recordId)

    suspend fun addCustomCategory(name: String): CategoryActionResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return CategoryActionResult.Error("Category name cannot be empty.")
        val id = maintenanceDao.insertCategory(
            MaintenanceCategoryEntity(
                name = trimmed,
                isSystemDefault = false,
                createdAt = System.currentTimeMillis()
            )
        )
        return if (id == -1L) {
            CategoryActionResult.Error("A category named \"$trimmed\" already exists.")
        } else {
            CategoryActionResult.Success(id)
        }
    }

    suspend fun deleteCategory(category: MaintenanceCategoryEntity): CategoryActionResult {
        if (category.isSystemDefault) {
            return CategoryActionResult.Error("Default maintenance categories cannot be deleted.")
        }
        val refs = maintenanceDao.countReferencesForCategory(category.id)
        if (refs > 0) {
            return CategoryActionResult.Error(
                "Cannot delete \"${category.name}\" because $refs schedule(s) or record(s) use it."
            )
        }
        maintenanceDao.deleteCategory(category)
        return CategoryActionResult.Success(category.id)
    }

    suspend fun saveSchedule(schedule: MaintenanceScheduleEntity): Long {
        val now = System.currentTimeMillis()
        val vehicle = vehicleDao.getVehicleById(schedule.vehicleId)
        val baseDate = schedule.lastCompletedDateEpochDay ?: LocalDate.now().toEpochDay()
        val baseOdo = schedule.lastCompletedOdometer ?: vehicle?.currentOdometer

        val nextDueDate = if (schedule.scheduleType != ScheduleType.DISTANCE_ONLY) {
            MaintenanceDueCalculator.computeNextDueDate(
                baseEpochDay = baseDate,
                intervalMonths = schedule.intervalMonths,
                intervalDays = schedule.intervalDays
            )
        } else null

        val nextDueOdo = if (schedule.scheduleType != ScheduleType.DATE_ONLY) {
            MaintenanceDueCalculator.computeNextDueOdometer(
                baseOdometer = baseOdo,
                intervalDistance = schedule.intervalDistance
            )
        } else null

        val prepared = schedule.copy(
            nextDueDateEpochDay = nextDueDate,
            nextDueOdometer = nextDueOdo,
            updatedAt = now
        )

        val savedId = db.withTransaction {
            val existingByPair = maintenanceDao.getScheduleByVehicleAndCategory(
                schedule.vehicleId,
                schedule.categoryId
            )
            val id = if (schedule.id == 0L && existingByPair == null) {
                maintenanceDao.insertSchedule(prepared.copy(createdAt = now))
            } else {
                val targetId = if (schedule.id != 0L) schedule.id else existingByPair!!.id
                val created = if (schedule.id != 0L) schedule.createdAt else existingByPair!!.createdAt
                maintenanceDao.updateSchedule(prepared.copy(id = targetId, createdAt = created))
                targetId
            }
            reminderLogDao.clearLogsForTarget(ReminderTargetType.MAINTENANCE, id)
            id
        }
        onDataChanged()
        return savedId
    }

    suspend fun toggleScheduleEnabled(schedule: MaintenanceScheduleEntity, enabled: Boolean) {
        maintenanceDao.updateSchedule(
            schedule.copy(isEnabled = enabled, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun deleteSchedule(schedule: MaintenanceScheduleEntity) {
        db.withTransaction {
            maintenanceDao.deleteSchedule(schedule)
            reminderLogDao.clearLogsForTarget(ReminderTargetType.MAINTENANCE, schedule.id)
        }
    }

    suspend fun saveRecord(
        record: MaintenanceRecordEntity,
        newAttachments: List<CopiedAttachment>,
        removedAttachments: List<AttachmentEntity>
    ): Long {
        val now = System.currentTimeMillis()
        val isNew = record.id == 0L

        val savedId = db.withTransaction {
            val recordId = if (isNew) {
                maintenanceDao.insertRecord(record.copy(createdAt = now, updatedAt = now))
            } else {
                maintenanceDao.updateRecord(record.copy(updatedAt = now))
                record.id
            }

            newAttachments.forEach { copied ->
                maintenanceDao.insertAttachment(
                    AttachmentEntity(
                        documentId = null,
                        maintenanceRecordId = recordId,
                        relativePath = copied.relativePath,
                        displayName = copied.displayName,
                        mimeType = copied.mimeType,
                        sizeBytes = copied.sizeBytes,
                        createdAt = now
                    )
                )
            }

            removedAttachments.forEach { removed ->
                maintenanceDao.deleteAttachment(removed)
            }

            // Update vehicle odometer if provided and >= current reading
            record.odometerAtService?.let { serviceOdo ->
                val vehicle = vehicleDao.getVehicleById(record.vehicleId)
                val currentOdo = vehicle?.currentOdometer
                if (currentOdo == null || serviceOdo >= currentOdo) {
                    vehicleDao.updateCurrentOdometer(record.vehicleId, serviceOdo, now)
                }
                if (isNew) {
                    odometerDao.insertReading(
                        OdometerReadingEntity(
                            vehicleId = record.vehicleId,
                            reading = serviceOdo,
                            recordedDateEpochDay = record.completionDateEpochDay,
                            source = OdometerSource.MAINTENANCE_RECORD,
                            notes = "Logged with service record",
                            createdAt = now
                        )
                    )
                }
            }

            // Update matching schedule if one exists
            val schedule = maintenanceDao.getScheduleByVehicleAndCategory(
                record.vehicleId,
                record.categoryId
            )
            if (schedule != null) {
                val baseDate = record.completionDateEpochDay
                val baseOdo = record.odometerAtService ?: schedule.lastCompletedOdometer
                val nextDate = if (schedule.scheduleType != ScheduleType.DISTANCE_ONLY) {
                    MaintenanceDueCalculator.computeNextDueDate(
                        baseEpochDay = baseDate,
                        intervalMonths = schedule.intervalMonths,
                        intervalDays = schedule.intervalDays
                    )
                } else null
                val nextOdo = if (schedule.scheduleType != ScheduleType.DATE_ONLY) {
                    MaintenanceDueCalculator.computeNextDueOdometer(
                        baseOdometer = baseOdo,
                        intervalDistance = schedule.intervalDistance
                    )
                } else null

                maintenanceDao.updateSchedule(
                    schedule.copy(
                        lastCompletedDateEpochDay = baseDate,
                        lastCompletedOdometer = baseOdo,
                        nextDueDateEpochDay = nextDate,
                        nextDueOdometer = nextOdo,
                        updatedAt = now
                    )
                )
                reminderLogDao.clearLogsForTarget(ReminderTargetType.MAINTENANCE, schedule.id)
            }

            recordId
        }

        if (removedAttachments.isNotEmpty()) {
            attachmentManager.deleteFiles(removedAttachments.map { it.relativePath })
        }
        onDataChanged()

        return savedId
    }

    suspend fun deleteRecord(record: MaintenanceRecordEntity) {
        val attachments = maintenanceDao.getAttachmentsForRecord(record.id)
        db.withTransaction {
            maintenanceDao.deleteRecord(record)
        }
        if (attachments.isNotEmpty()) {
            attachmentManager.deleteFiles(attachments.map { it.relativePath })
        }
    }
}
