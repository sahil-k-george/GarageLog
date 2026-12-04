package com.sahil.vehicletracker.domain.logic

import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import java.time.LocalDate
import java.util.Locale

enum class TimelineEventState(val label: String) {
    COMPLETED("Completed"),
    UPCOMING("Upcoming"),
    OVERDUE("Overdue")
}

enum class TimelineEventKind(val label: String) {
    MAINTENANCE("Maintenance"),
    DOCUMENT("Document")
}

data class TimelineEvent(
    val id: String,
    val kind: TimelineEventKind,
    val state: TimelineEventState,
    val title: String,
    val categoryName: String,
    val eventDateEpochDay: Long?,
    val subtitle: String,
    val targetId: Long
)

object MaintenanceTimelineBuilder {

    fun build(
        documents: List<VehicleDocumentEntity>,
        docTypeNamesById: Map<Long, String>,
        schedules: List<MaintenanceScheduleEntity>,
        categoryNamesById: Map<Long, String>,
        records: List<MaintenanceRecordEntity>,
        currentOdometer: Int?,
        prefs: AppPreferences,
        today: LocalDate = LocalDate.now()
    ): List<TimelineEvent> {
        val events = mutableListOf<TimelineEvent>()

        // Completed maintenance records from actual DB history
        records.forEach { rec ->
            val catName = categoryNamesById[rec.categoryId] ?: "Maintenance"
            val parts = buildList {
                rec.odometerAtService?.let { add("$it ${prefs.distanceUnit.label}") }
                rec.cost?.let { add(String.format(Locale.US, "%.2f", it)) }
                rec.workshopName?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            events += TimelineEvent(
                id = "rec_${rec.id}",
                kind = TimelineEventKind.MAINTENANCE,
                state = TimelineEventState.COMPLETED,
                title = catName,
                categoryName = catName,
                eventDateEpochDay = rec.completionDateEpochDay,
                subtitle = parts.joinToString(" • ").ifBlank { "Completed service" },
                targetId = rec.id
            )
        }

        // Upcoming or overdue maintenance schedules
        schedules.filter { it.isEnabled }.forEach { sched ->
            val catName = categoryNamesById[sched.categoryId] ?: "Maintenance"
            val dueInfo = MaintenanceDueCalculator.evaluate(
                schedule = sched,
                currentOdometer = currentOdometer,
                advanceDaysThreshold = prefs.maintenanceAdvanceDays.maxOrNull() ?: 15,
                advanceDistanceThreshold = prefs.maintenanceAdvanceDistance,
                today = today
            )
            val state = when (dueInfo.status) {
                MaintenanceDueStatus.OVERDUE -> TimelineEventState.OVERDUE
                MaintenanceDueStatus.DUE_SOON, MaintenanceDueStatus.OK -> TimelineEventState.UPCOMING
                else -> null
            }
            if (state != null) {
                events += TimelineEvent(
                    id = "sched_${sched.id}",
                    kind = TimelineEventKind.MAINTENANCE,
                    state = state,
                    title = catName,
                    categoryName = catName,
                    eventDateEpochDay = sched.nextDueDateEpochDay,
                    subtitle = MaintenanceDueCalculator.formatSummary(dueInfo, prefs.distanceUnit),
                    targetId = sched.id
                )
            }
        }

        // Document renewals / expiries
        documents.forEach { doc ->
            val typeName = docTypeNamesById[doc.documentTypeId] ?: "Document"
            val title = doc.customTitle ?: typeName
            val statusInfo = DocumentStatusCalculator.evaluate(
                expiryDateEpochDay = doc.expiryDateEpochDay,
                expiringSoonThresholdDays = prefs.documentExpiringSoonThresholdDays,
                today = today
            )
            val state = when (statusInfo.status) {
                DocumentStatus.EXPIRED -> TimelineEventState.OVERDUE
                DocumentStatus.EXPIRING_SOON, DocumentStatus.ACTIVE -> TimelineEventState.UPCOMING
            }
            events += TimelineEvent(
                id = "doc_${doc.id}",
                kind = TimelineEventKind.DOCUMENT,
                state = state,
                title = "$title Renewal",
                categoryName = "Document Renewal",
                eventDateEpochDay = doc.expiryDateEpochDay,
                subtitle = DocumentStatusCalculator.formatRemainingText(statusInfo),
                targetId = doc.id
            )
        }

        return events.sortedWith(
            compareByDescending<TimelineEvent> { it.eventDateEpochDay ?: Long.MAX_VALUE }
                .thenBy { it.state.ordinal }
        )
    }

    fun filter(
        events: List<TimelineEvent>,
        categoryFilter: String? = null,
        stateFilter: TimelineEventState? = null,
        startDateEpochDay: Long? = null,
        endDateEpochDay: Long? = null
    ): List<TimelineEvent> {
        return events.filter { ev ->
            val matchesCategory = categoryFilter == null || ev.categoryName == categoryFilter
            val matchesState = stateFilter == null || ev.state == stateFilter
            val matchesDate = if (startDateEpochDay == null && endDateEpochDay == null) {
                true
            } else {
                val d = ev.eventDateEpochDay
                d != null &&
                    (startDateEpochDay == null || d >= startDateEpochDay) &&
                    (endDateEpochDay == null || d <= endDateEpochDay)
            }
            matchesCategory && matchesState && matchesDate
        }
    }
}
