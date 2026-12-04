package com.sahil.vehicletracker.data.local.db.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sahil.vehicletracker.domain.model.CalendarTargetType

@Entity(
    tableName = "calendar_event_mappings",
    indices = [
        Index(value = ["targetType", "targetId"], unique = true)
    ]
)
data class CalendarEventMappingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val targetType: CalendarTargetType,
    val targetId: Long,
    val calendarId: Long,
    val externalEventId: Long,
    val syncHash: String,
    val lastSyncedAt: Long
)
