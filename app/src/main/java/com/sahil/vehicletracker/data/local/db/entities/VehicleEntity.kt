package com.sahil.vehicletracker.data.local.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sahil.vehicletracker.domain.model.FuelType
import com.sahil.vehicletracker.domain.model.VehicleCategory
import com.sahil.vehicletracker.domain.model.VehiclePhotoSource

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nickname: String,
    val category: VehicleCategory,
    val manufacturer: String? = null,
    val model: String? = null,
    val registrationNumber: String? = null,
    val fuelType: FuelType? = null,
    val purchaseDateEpochDay: Long? = null,
    val engineCapacity: String? = null,
    val currentOdometer: Int? = null,
    val photoPath: String? = null,
    val photoSource: VehiclePhotoSource = VehiclePhotoSource.NONE,
    val photoAttribution: String? = null,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
