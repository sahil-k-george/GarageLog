package com.sahil.vehicletracker.domain.logic

import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity

enum class OverallVehicleStatus(val label: String) {
    ALL_CAUGHT_UP("All caught up"),
    ATTENTION_NEEDED("Attention needed"),
    ACTION_REQUIRED("Action required")
}

data class VehicleStatusOverview(
    val overallStatus: OverallVehicleStatus,
    val expiredDocumentCount: Int,
    val upcomingDocumentCount: Int,
    val activeDocumentCount: Int,
    val overdueMaintenanceCount: Int,
    val dueSoonMaintenanceCount: Int,
    val upToDateMaintenanceCount: Int,
    val lastServiceDateEpochDay: Long?,
    val lastServiceCategory: String?
) {
    val documentSummaryText: String
        get() = when {
            expiredDocumentCount > 0 ->
                if (expiredDocumentCount == 1) "1 expired document" else "$expiredDocumentCount expired documents"
            upcomingDocumentCount > 0 ->
                if (upcomingDocumentCount == 1) "1 upcoming document renewal" else "$upcomingDocumentCount upcoming document renewals"
            activeDocumentCount > 0 -> "Documents up to date"
            else -> "No documents tracked"
        }

    val maintenanceSummaryText: String
        get() = when {
            overdueMaintenanceCount > 0 ->
                if (overdueMaintenanceCount == 1) "1 overdue maintenance" else "$overdueMaintenanceCount overdue maintenance items"
            dueSoonMaintenanceCount > 0 ->
                if (dueSoonMaintenanceCount == 1) "1 maintenance due soon" else "$dueSoonMaintenanceCount maintenance items due soon"
            upToDateMaintenanceCount > 0 -> "Maintenance up to date"
            else -> "No maintenance schedules"
        }
}

object VehicleStatusCalculator {

    fun evaluate(
        documentStatuses: List<DocumentStatusInfo>,
        maintenanceStatuses: List<MaintenanceDueInfo>,
        records: List<MaintenanceRecordEntity>,
        categoryNamesById: Map<Long, String>
    ): VehicleStatusOverview {
        val expiredDocs = documentStatuses.count { it.status == DocumentStatus.EXPIRED }
        val upcomingDocs = documentStatuses.count { it.status == DocumentStatus.EXPIRING_SOON }
        val activeDocs = documentStatuses.count { it.status == DocumentStatus.ACTIVE }

        val overdueMaint = maintenanceStatuses.count { it.status == MaintenanceDueStatus.OVERDUE }
        val dueSoonMaint = maintenanceStatuses.count { it.status == MaintenanceDueStatus.DUE_SOON }
        val upToDateMaint = maintenanceStatuses.count { it.status == MaintenanceDueStatus.OK }

        val overall = when {
            expiredDocs > 0 || overdueMaint > 0 -> OverallVehicleStatus.ACTION_REQUIRED
            upcomingDocs > 0 || dueSoonMaint > 0 -> OverallVehicleStatus.ATTENTION_NEEDED
            else -> OverallVehicleStatus.ALL_CAUGHT_UP
        }

        val lastRecord = records.maxByOrNull { it.completionDateEpochDay }

        return VehicleStatusOverview(
            overallStatus = overall,
            expiredDocumentCount = expiredDocs,
            upcomingDocumentCount = upcomingDocs,
            activeDocumentCount = activeDocs,
            overdueMaintenanceCount = overdueMaint,
            dueSoonMaintenanceCount = dueSoonMaint,
            upToDateMaintenanceCount = upToDateMaint,
            lastServiceDateEpochDay = lastRecord?.completionDateEpochDay,
            lastServiceCategory = lastRecord?.let { categoryNamesById[it.categoryId] ?: "Service" }
        )
    }
}
