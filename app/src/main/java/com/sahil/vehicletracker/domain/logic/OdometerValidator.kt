package com.sahil.vehicletracker.domain.logic

sealed class OdometerValidationResult {
    data class Valid(val reading: Int) : OdometerValidationResult()
    data class Invalid(val message: String, val isLowerThanLatest: Boolean = false) : OdometerValidationResult()
}

object OdometerValidator {
    fun validate(
        rawInput: String,
        latestValidReading: Int?,
        allowLowerOverride: Boolean = false
    ): OdometerValidationResult {
        val parsed = rawInput.trim().toIntOrNull()
            ?: return OdometerValidationResult.Invalid("Enter a valid whole number")

        if (parsed < 0) {
            return OdometerValidationResult.Invalid("Odometer reading cannot be negative")
        }

        if (!allowLowerOverride && latestValidReading != null && parsed < latestValidReading) {
            return OdometerValidationResult.Invalid(
                message = "Reading ($parsed) is lower than the latest recorded reading ($latestValidReading).",
                isLowerThanLatest = true
            )
        }

        return OdometerValidationResult.Valid(parsed)
    }
}
