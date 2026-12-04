package com.sahil.vehicletracker.domain.logic

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class DocumentStatus(val label: String) {
    ACTIVE("Active"),
    EXPIRING_SOON("Expiring Soon"),
    EXPIRED("Expired")
}

data class DocumentStatusInfo(
    val status: DocumentStatus,
    val daysRemaining: Long
)

object DocumentStatusCalculator {

    fun evaluate(
        expiryDateEpochDay: Long,
        expiringSoonThresholdDays: Int,
        today: LocalDate = LocalDate.now()
    ): DocumentStatusInfo {
        val expiryDate = LocalDate.ofEpochDay(expiryDateEpochDay)
        val daysRemaining = ChronoUnit.DAYS.between(today, expiryDate)
        val threshold = expiringSoonThresholdDays.coerceAtLeast(0).toLong()

        val status = when {
            daysRemaining < 0L -> DocumentStatus.EXPIRED
            daysRemaining <= threshold -> DocumentStatus.EXPIRING_SOON
            else -> DocumentStatus.ACTIVE
        }
        return DocumentStatusInfo(status = status, daysRemaining = daysRemaining)
    }

    fun formatRemainingText(info: DocumentStatusInfo): String {
        return when {
            info.daysRemaining < -1L -> "Expired ${-info.daysRemaining} days ago"
            info.daysRemaining == -1L -> "Expired yesterday"
            info.daysRemaining == 0L -> "Expires today"
            info.daysRemaining == 1L -> "Expires tomorrow"
            else -> "Expires in ${info.daysRemaining} days"
        }
    }
}
