package com.sahil.vehicletracker

import com.sahil.vehicletracker.domain.logic.OdometerValidationResult
import com.sahil.vehicletracker.domain.logic.OdometerValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OdometerValidatorTest {

    @Test
    fun validate_lowerThanLatestWithoutOverride_returnsInvalidWithFlag() {
        val result = OdometerValidator.validate("12000", latestValidReading = 12500, allowLowerOverride = false)
        assertTrue(result is OdometerValidationResult.Invalid)
        assertTrue((result as OdometerValidationResult.Invalid).isLowerThanLatest)
    }

    @Test
    fun validate_lowerThanLatestWithOverride_returnsValid() {
        val result = OdometerValidator.validate("12000", latestValidReading = 12500, allowLowerOverride = true)
        assertTrue(result is OdometerValidationResult.Valid)
        assertEquals(12000, (result as OdometerValidationResult.Valid).reading)
    }

    @Test
    fun validate_nonNumericOrNegative_returnsInvalid() {
        val invalid = OdometerValidator.validate("-5", latestValidReading = null)
        assertTrue(invalid is OdometerValidationResult.Invalid)
    }
}
