package com.sahil.vehicletracker.data.local.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sahil.vehicletracker.domain.model.ScheduleType

@Entity(
    tableName = "maintenance_categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class MaintenanceCategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val isSystemDefault: Boolean = false,
    val createdAt: Long
)

@Entity(
    tableName = "maintenance_schedules",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MaintenanceCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["vehicleId"]),
        Index(value = ["categoryId"]),
        Index(value = ["vehicleId", "categoryId"], unique = true),
        Index(value = ["nextDueDateEpochDay"]),
        Index(value = ["nextDueOdometer"])
    ]
)
data class MaintenanceScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleId: Long,
    val categoryId: Long,
    val scheduleType: ScheduleType,
    val intervalMonths: Int? = null,
    val intervalDays: Int? = null,
    val intervalDistance: Int? = null,
    val lastCompletedDateEpochDay: Long? = null,
    val lastCompletedOdometer: Int? = null,
    val nextDueDateEpochDay: Long? = null,
    val nextDueOdometer: Int? = null,
    val isEnabled: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "maintenance_records",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MaintenanceCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["vehicleId"]),
        Index(value = ["categoryId"]),
        Index(value = ["completionDateEpochDay"])
    ]
)
data class MaintenanceRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleId: Long,
    val categoryId: Long,
    val completionDateEpochDay: Long,
    val odometerAtService: Int? = null,
    val cost: Double? = null,
    val workshopName: String? = null,
    val partsReplaced: String? = null,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
