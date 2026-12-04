package com.sahil.vehicletracker

import com.sahil.vehicletracker.domain.logic.DocumentStatus
import com.sahil.vehicletracker.domain.logic.DocumentStatusCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DocumentStatusCalculatorTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun evaluate_beyondThreshold_returnsActive() {
        val expiry = today.plusDays(31).toEpochDay()
        val info = DocumentStatusCalculator.evaluate(expiry, expiringSoonThresholdDays = 30, today = today)
        assertEquals(DocumentStatus.ACTIVE, info.status)
        assertEquals(31L, info.daysRemaining)
    }

    @Test
    fun evaluate_onThresholdBoundary_returnsExpiringSoon() {
        val expiry = today.plusDays(30).toEpochDay()
        val info = DocumentStatusCalculator.evaluate(expiry, expiringSoonThresholdDays = 30, today = today)
        assertEquals(DocumentStatus.EXPIRING_SOON, info.status)
        assertEquals(30L, info.daysRemaining)
    }

    @Test
    fun evaluate_dueToday_returnsExpiringSoonWithZeroDays() {
        val expiry = today.toEpochDay()
        val info = DocumentStatusCalculator.evaluate(expiry, expiringSoonThresholdDays = 30, today = today)
        assertEquals(DocumentStatus.EXPIRING_SOON, info.status)
        assertEquals(0L, info.daysRemaining)
        assertEquals("Expires today", DocumentStatusCalculator.formatRemainingText(info))
    }

    @Test
    fun evaluate_pastDate_returnsExpired() {
        val expiry = today.minusDays(5).toEpochDay()
        val info = DocumentStatusCalculator.evaluate(expiry, expiringSoonThresholdDays = 30, today = today)
        assertEquals(DocumentStatus.EXPIRED, info.status)
        assertEquals(-5L, info.daysRemaining)
        assertEquals("Expired 5 days ago", DocumentStatusCalculator.formatRemainingText(info))
    }
}
