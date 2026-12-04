package com.sahil.vehicletracker.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sahil.vehicletracker.data.local.db.entities.AttachmentEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceCategoryEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenance_categories ORDER BY isSystemDefault DESC, name ASC")
    fun observeCategories(): Flow<List<MaintenanceCategoryEntity>>

    @Query("SELECT * FROM maintenance_categories ORDER BY id ASC")
    suspend fun getAllCategories(): List<MaintenanceCategoryEntity>

    @Query("SELECT * FROM maintenance_categories WHERE id = :id")
    suspend fun getCategoryById(id: Long): MaintenanceCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: MaintenanceCategoryEntity): Long

    @Update
    suspend fun updateCategory(category: MaintenanceCategoryEntity)

    @Delete
    suspend fun deleteCategory(category: MaintenanceCategoryEntity)

    @Query(
        """
        SELECT (SELECT COUNT(*) FROM maintenance_schedules WHERE categoryId = :categoryId) +
               (SELECT COUNT(*) FROM maintenance_records WHERE categoryId = :categoryId)
        """
    )
    suspend fun countReferencesForCategory(categoryId: Long): Int

    @Query("SELECT * FROM maintenance_schedules ORDER BY nextDueDateEpochDay ASC")
    fun observeAllSchedules(): Flow<List<MaintenanceScheduleEntity>>

    @Query("SELECT * FROM maintenance_schedules")
    suspend fun getAllSchedules(): List<MaintenanceScheduleEntity>

    @Query("SELECT * FROM maintenance_schedules WHERE vehicleId = :vehicleId ORDER BY nextDueDateEpochDay ASC")
    fun observeSchedulesForVehicle(vehicleId: Long): Flow<List<MaintenanceScheduleEntity>>

    @Query("SELECT * FROM maintenance_schedules WHERE id = :id")
    suspend fun getScheduleById(id: Long): MaintenanceScheduleEntity?

    @Query("SELECT * FROM maintenance_schedules WHERE vehicleId = :vehicleId AND categoryId = :categoryId LIMIT 1")
    suspend fun getScheduleByVehicleAndCategory(vehicleId: Long, categoryId: Long): MaintenanceScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSchedule(schedule: MaintenanceScheduleEntity): Long

    @Update
    suspend fun updateSchedule(schedule: MaintenanceScheduleEntity)

    @Delete
    suspend fun deleteSchedule(schedule: MaintenanceScheduleEntity)

    @Query("SELECT * FROM maintenance_records ORDER BY completionDateEpochDay DESC, createdAt DESC")
    fun observeAllRecords(): Flow<List<MaintenanceRecordEntity>>

    @Query("SELECT * FROM maintenance_records ORDER BY id ASC")
    suspend fun getAllRecords(): List<MaintenanceRecordEntity>

    @Query("SELECT * FROM maintenance_records WHERE vehicleId = :vehicleId ORDER BY completionDateEpochDay DESC, createdAt DESC")
    fun observeRecordsForVehicle(vehicleId: Long): Flow<List<MaintenanceRecordEntity>>

    @Query("SELECT * FROM maintenance_records WHERE id = :id")
    fun observeRecordById(id: Long): Flow<MaintenanceRecordEntity?>

    @Query("SELECT * FROM maintenance_records WHERE id = :id")
    suspend fun getRecordById(id: Long): MaintenanceRecordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRecord(record: MaintenanceRecordEntity): Long

    @Update
    suspend fun updateRecord(record: MaintenanceRecordEntity)

    @Delete
    suspend fun deleteRecord(record: MaintenanceRecordEntity)

    @Query("SELECT * FROM attachments WHERE maintenanceRecordId = :recordId ORDER BY createdAt ASC")
    fun observeAttachmentsForRecord(recordId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE maintenanceRecordId = :recordId")
    suspend fun getAttachmentsForRecord(recordId: Long): List<AttachmentEntity>

    @Query(
        """
        SELECT a.* FROM attachments a
        INNER JOIN maintenance_records r ON a.maintenanceRecordId = r.id
        WHERE r.vehicleId = :vehicleId
        """
    )
    suspend fun getMaintenanceAttachmentsForVehicle(vehicleId: Long): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAttachment(attachment: AttachmentEntity): Long

    @Delete
    suspend fun deleteAttachment(attachment: AttachmentEntity)
}
