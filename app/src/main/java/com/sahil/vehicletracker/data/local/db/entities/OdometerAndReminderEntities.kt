package com.sahil.vehicletracker.data.local.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sahil.vehicletracker.domain.model.OdometerSource
import com.sahil.vehicletracker.domain.model.ReminderTargetType

@Entity(
    tableName = "odometer_readings",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehicleId"]),
        Index(value = ["createdAt"])
    ]
)
data class OdometerReadingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleId: Long,
    val reading: Int,
    val recordedDateEpochDay: Long,
    val source: OdometerSource,
    val notes: String? = null,
    val createdAt: Long
)

@Entity(
    tableName = "reminder_logs",
    indices = [
        Index(value = ["targetType", "targetId", "triggerKey"], unique = true)
    ]
)
data class ReminderLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val targetType: ReminderTargetType,
    val targetId: Long,
    val triggerKey: String,
    val sentAt: Long
)
