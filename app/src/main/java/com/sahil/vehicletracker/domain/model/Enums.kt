package com.sahil.vehicletracker.domain.model

enum class VehicleCategory(val displayName: String) {
    TWO_WHEELER("Two-Wheeler"),
    CAR("Car"),
    OTHER_FOUR_WHEELER("Other Four-Wheeler"),
    ELECTRIC_VEHICLE("Electric Vehicle")
}

enum class FuelType(val displayName: String) {
    PETROL("Petrol"),
    DIESEL("Diesel"),
    CNG("CNG"),
    ELECTRIC("Electric"),
    HYBRID("Hybrid"),
    OTHER("Other")
}

enum class ScheduleType(val displayName: String) {
    DATE_ONLY("Date-based"),
    DISTANCE_ONLY("Distance-based"),
    COMBINED("Combined (whichever comes first)")
}

enum class OdometerSource {
    VEHICLE_SETUP,
    MANUAL_UPDATE,
    MAINTENANCE_RECORD
}

enum class ReminderTargetType {
    DOCUMENT,
    MAINTENANCE
}

enum class DistanceUnit(val label: String, val fullLabel: String) {
    KM("km", "Kilometers"),
    MILES("mi", "Miles")
}

enum class VehiclePhotoSource {
    NONE,
    USER_UPLOADED,
    ONLINE_RETRIEVED
}

enum class CalendarTargetType {
    DOCUMENT,
    MAINTENANCE_SCHEDULE,
    MAINTENANCE_RECORD
}
