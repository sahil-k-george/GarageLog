package com.sahil.vehicletracker.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sahil.vehicletracker.data.local.db.entities.CalendarEventMappingEntity
import com.sahil.vehicletracker.domain.model.CalendarTargetType

@Dao
interface CalendarMappingDao {
    @Query("SELECT * FROM calendar_event_mappings")
    suspend fun getAllMappings(): List<CalendarEventMappingEntity>

    @Query("SELECT * FROM calendar_event_mappings WHERE targetType = :targetType AND targetId = :targetId LIMIT 1")
    suspend fun getMapping(targetType: CalendarTargetType, targetId: Long): CalendarEventMappingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMapping(mapping: CalendarEventMappingEntity): Long

    @Query("DELETE FROM calendar_event_mappings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calendar_event_mappings")
    suspend fun deleteAll()
}
