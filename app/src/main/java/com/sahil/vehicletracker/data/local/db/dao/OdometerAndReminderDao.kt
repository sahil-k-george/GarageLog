package com.sahil.vehicletracker.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sahil.vehicletracker.data.local.db.entities.OdometerReadingEntity
import com.sahil.vehicletracker.data.local.db.entities.ReminderLogEntity
import com.sahil.vehicletracker.domain.model.ReminderTargetType
import kotlinx.coroutines.flow.Flow

@Dao
interface OdometerDao {
    @Query("SELECT * FROM odometer_readings ORDER BY id ASC")
    suspend fun getAllReadings(): List<OdometerReadingEntity>

    @Query("SELECT * FROM odometer_readings WHERE vehicleId = :vehicleId ORDER BY createdAt DESC")
    fun observeReadingsForVehicle(vehicleId: Long): Flow<List<OdometerReadingEntity>>

    @Query("SELECT * FROM odometer_readings WHERE vehicleId = :vehicleId ORDER BY reading DESC, createdAt DESC LIMIT 1")
    suspend fun getLatestValidReading(vehicleId: Long): OdometerReadingEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReading(reading: OdometerReadingEntity): Long

    @Delete
    suspend fun deleteReading(reading: OdometerReadingEntity)
}

@Dao
interface ReminderLogDao {
    @Query("SELECT EXISTS(SELECT 1 FROM reminder_logs WHERE targetType = :targetType AND targetId = :targetId AND triggerKey = :triggerKey)")
    suspend fun hasBeenSent(targetType: ReminderTargetType, targetId: Long, triggerKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLog(log: ReminderLogEntity): Long

    @Query("DELETE FROM reminder_logs WHERE targetType = :targetType AND targetId = :targetId")
    suspend fun clearLogsForTarget(targetType: ReminderTargetType, targetId: Long)

    @Query("SELECT * FROM reminder_logs ORDER BY id ASC")
    suspend fun getAllLogs(): List<ReminderLogEntity>
}
