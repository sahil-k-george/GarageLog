package com.sahil.vehicletracker.data.local.db

import androidx.room.TypeConverter
import com.sahil.vehicletracker.domain.model.CalendarTargetType
import com.sahil.vehicletracker.domain.model.FuelType
import com.sahil.vehicletracker.domain.model.OdometerSource
import com.sahil.vehicletracker.domain.model.ReminderTargetType
import com.sahil.vehicletracker.domain.model.ScheduleType
import com.sahil.vehicletracker.domain.model.VehicleCategory
import com.sahil.vehicletracker.domain.model.VehiclePhotoSource

class Converters {
    @TypeConverter
    fun fromVehicleCategory(value: VehicleCategory): String = value.name

    @TypeConverter
    fun toVehicleCategory(value: String): VehicleCategory = VehicleCategory.valueOf(value)

    @TypeConverter
    fun fromFuelType(value: FuelType?): String? = value?.name

    @TypeConverter
    fun toFuelType(value: String?): FuelType? = value?.let { FuelType.valueOf(it) }

    @TypeConverter
    fun fromScheduleType(value: ScheduleType): String = value.name

    @TypeConverter
    fun toScheduleType(value: String): ScheduleType = ScheduleType.valueOf(value)

    @TypeConverter
    fun fromOdometerSource(value: OdometerSource): String = value.name

    @TypeConverter
    fun toOdometerSource(value: String): OdometerSource = OdometerSource.valueOf(value)

    @TypeConverter
    fun fromReminderTargetType(value: ReminderTargetType): String = value.name

    @TypeConverter
    fun toReminderTargetType(value: String): ReminderTargetType = ReminderTargetType.valueOf(value)

    @TypeConverter
    fun fromVehiclePhotoSource(value: VehiclePhotoSource): String = value.name

    @TypeConverter
    fun toVehiclePhotoSource(value: String): VehiclePhotoSource =
        runCatching { VehiclePhotoSource.valueOf(value) }.getOrDefault(VehiclePhotoSource.NONE)

    @TypeConverter
    fun fromCalendarTargetType(value: CalendarTargetType): String = value.name

    @TypeConverter
    fun toCalendarTargetType(value: String): CalendarTargetType = CalendarTargetType.valueOf(value)
}
