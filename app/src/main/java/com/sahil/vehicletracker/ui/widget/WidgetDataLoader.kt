package com.sahil.vehicletracker.ui.widget

import android.content.Context
import com.sahil.vehicletracker.VehicleTrackerApp
import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.domain.logic.DocumentStatus
import com.sahil.vehicletracker.domain.logic.DocumentStatusCalculator
import com.sahil.vehicletracker.domain.logic.MaintenanceDueCalculator
import com.sahil.vehicletracker.domain.logic.MaintenanceDueStatus
import com.sahil.vehicletracker.domain.logic.OverallVehicleStatus
import com.sahil.vehicletracker.domain.logic.VehicleStatusCalculator
import com.sahil.vehicletracker.domain.logic.VehicleStatusOverview
import kotlinx.coroutines.flow.first
import java.time.LocalDate

data class UpcomingWidgetData(
    val lines: List<String>,
    val totalVehicles: Int
)

data class OverdueWidgetData(
    val overdueCount: Int,
    val label: String
)

data class VehicleStatusWidgetData(
    val vehicleId: Long,
    val nickname: String,
    val overview: VehicleStatusOverview
)

object WidgetDataLoader {

    private const val PREFS_NAME = "garagelog_widget_prefs"
    private const val KEY_PREFIX_VEHICLE_ID = "widget_vehicle_"

    fun saveSelectedVehicleId(context: Context, appWidgetId: Int, vehicleId: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong("$KEY_PREFIX_VEHICLE_ID$appWidgetId", vehicleId)
            .apply()
    }

    fun getSelectedVehicleId(context: Context, appWidgetId: Int): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong("$KEY_PREFIX_VEHICLE_ID$appWidgetId", 0L)
    }

    fun clearSelectedVehicleId(context: Context, appWidgetId: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("$KEY_PREFIX_VEHICLE_ID$appWidgetId")
            .apply()
    }

    suspend fun loadUpcoming(
        db: VehicleDatabase,
        prefs: AppPreferences,
        today: LocalDate = LocalDate.now()
    ): UpcomingWidgetData {
        val vehicles = db.vehicleDao().getAllVehicles()
        val vehiclesById = vehicles.associateBy { it.id }
        val docTypes = db.documentDao().getAllDocumentTypes().associateBy { it.id }
        val categories = db.maintenanceDao().getAllCategories().associateBy { it.id }

        val items = mutableListOf<Pair<Long, String>>()

        db.documentDao().getAllDocuments().forEach { doc ->
            val vName = vehiclesById[doc.vehicleId]?.nickname ?: return@forEach
            val typeName = docTypes[doc.documentTypeId]?.name ?: "Document"
            val info = DocumentStatusCalculator.evaluate(
                expiryDateEpochDay = doc.expiryDateEpochDay,
                expiringSoonThresholdDays = prefs.documentExpiringSoonThresholdDays,
                today = today
            )
            if (info.status != DocumentStatus.ACTIVE) {
                items += info.daysRemaining to "$vName • $typeName: ${DocumentStatusCalculator.formatRemainingText(info)}"
            }
        }

        val advanceDays = prefs.maintenanceAdvanceDays.maxOrNull() ?: 15
        db.maintenanceDao().getAllSchedules().filter { it.isEnabled }.forEach { sched ->
            val v = vehiclesById[sched.vehicleId] ?: return@forEach
            val catName = categories[sched.categoryId]?.name ?: "Service"
            val due = MaintenanceDueCalculator.evaluate(
                schedule = sched,
                currentOdometer = v.currentOdometer,
                advanceDaysThreshold = advanceDays,
                advanceDistanceThreshold = prefs.maintenanceAdvanceDistance,
                today = today
            )
            if (due.status == MaintenanceDueStatus.OVERDUE || due.status == MaintenanceDueStatus.DUE_SOON) {
                val sortKey = due.daysRemaining ?: (due.distanceRemaining?.toLong() ?: 0L)
                items += sortKey to "${v.nickname} • $catName: ${MaintenanceDueCalculator.formatSummary(due, prefs.distanceUnit)}"
            }
        }

        val lines = items.sortedBy { it.first }.take(3).map { it.second }
        return UpcomingWidgetData(lines = lines, totalVehicles = vehicles.size)
    }

    suspend fun loadOverdue(
        db: VehicleDatabase,
        prefs: AppPreferences,
        today: LocalDate = LocalDate.now()
    ): OverdueWidgetData {
        val vehiclesById = db.vehicleDao().getAllVehicles().associateBy { it.id }
        val expiredDocs = db.documentDao().getAllDocuments().count { doc ->
            DocumentStatusCalculator.evaluate(
                doc.expiryDateEpochDay,
                prefs.documentExpiringSoonThresholdDays,
                today
            ).status == DocumentStatus.EXPIRED
        }
        val advanceDays = prefs.maintenanceAdvanceDays.maxOrNull() ?: 15
        val overdueMaint = db.maintenanceDao().getAllSchedules().count { sched ->
            val v = vehiclesById[sched.vehicleId] ?: return@count false
            MaintenanceDueCalculator.evaluate(
                sched,
                v.currentOdometer,
                advanceDays,
                prefs.maintenanceAdvanceDistance,
                today
            ).status == MaintenanceDueStatus.OVERDUE
        }
        val total = expiredDocs + overdueMaint
        val label = when {
            vehiclesById.isEmpty() -> "No vehicles yet"
            total == 0 -> "All caught up"
            total == 1 -> "1 overdue item"
            else -> "$total overdue items"
        }
        return OverdueWidgetData(overdueCount = total, label = label)
    }

    suspend fun loadVehicleStatus(
        db: VehicleDatabase,
        prefs: AppPreferences,
        requestedVehicleId: Long,
        today: LocalDate = LocalDate.now()
    ): VehicleStatusWidgetData? {
        val vehicles = db.vehicleDao().getAllVehicles()
        val vehicle = vehicles.firstOrNull { it.id == requestedVehicleId } ?: vehicles.firstOrNull() ?: return null
        val categories = db.maintenanceDao().getAllCategories().associate { it.id to it.name }
        val docs = db.documentDao().getAllDocuments().filter { it.vehicleId == vehicle.id }
        val schedules = db.maintenanceDao().getAllSchedules().filter { it.vehicleId == vehicle.id }
        val records = db.maintenanceDao().getAllRecords().filter { it.vehicleId == vehicle.id }

        val docStatuses = docs.map {
            DocumentStatusCalculator.evaluate(it.expiryDateEpochDay, prefs.documentExpiringSoonThresholdDays, today)
        }
        val advanceDays = prefs.maintenanceAdvanceDays.maxOrNull() ?: 15
        val maintStatuses = schedules.map {
            MaintenanceDueCalculator.evaluate(it, vehicle.currentOdometer, advanceDays, prefs.maintenanceAdvanceDistance, today)
        }

        val overview = VehicleStatusCalculator.evaluate(
            documentStatuses = docStatuses,
            maintenanceStatuses = maintStatuses,
            records = records,
            categoryNamesById = categories
        )
        return VehicleStatusWidgetData(
            vehicleId = vehicle.id,
            nickname = vehicle.nickname,
            overview = overview
        )
    }

    suspend fun withAppContainer(context: Context): Pair<VehicleDatabase, AppPreferences> {
        val container = (context.applicationContext as VehicleTrackerApp).container
        return container.database to container.preferencesManager.preferencesFlow.first()
    }
}
