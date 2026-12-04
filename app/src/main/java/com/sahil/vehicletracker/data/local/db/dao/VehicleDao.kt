package com.sahil.vehicletracker.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY updatedAt DESC")
    fun observeAllVehicles(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles ORDER BY updatedAt DESC")
    suspend fun getAllVehicles(): List<VehicleEntity>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    fun observeVehicleById(id: Long): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    suspend fun getVehicleById(id: Long): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVehicle(vehicle: VehicleEntity): Long

    @Update
    suspend fun updateVehicle(vehicle: VehicleEntity)

    @Delete
    suspend fun deleteVehicle(vehicle: VehicleEntity)

    @Query("UPDATE vehicles SET currentOdometer = :reading, updatedAt = :updatedAt WHERE id = :vehicleId")
    suspend fun updateCurrentOdometer(vehicleId: Long, reading: Int?, updatedAt: Long)

    @Query("SELECT COUNT(*) FROM vehicle_documents WHERE vehicleId = :vehicleId")
    suspend fun countDocumentsForVehicle(vehicleId: Long): Int

    @Query("SELECT COUNT(*) FROM maintenance_schedules WHERE vehicleId = :vehicleId")
    suspend fun countSchedulesForVehicle(vehicleId: Long): Int

    @Query("SELECT COUNT(*) FROM maintenance_records WHERE vehicleId = :vehicleId")
    suspend fun countRecordsForVehicle(vehicleId: Long): Int
}
