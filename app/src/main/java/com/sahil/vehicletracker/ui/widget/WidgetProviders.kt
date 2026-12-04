package com.sahil.vehicletracker.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.sahil.vehicletracker.MainActivity
import com.sahil.vehicletracker.R
import com.sahil.vehicletracker.domain.logic.OverallVehicleStatus
import com.sahil.vehicletracker.ui.navigation.Routes
import com.sahil.vehicletracker.ui.navigation.TopLevelDestination
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object WidgetUpdater {
    const val EXTRA_TARGET_ROUTE = "garagelog_widget_route"

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appContext)

        val upcomingIds = mgr.getAppWidgetIds(ComponentName(appContext, UpcomingRemindersWidgetProvider::class.java))
        if (upcomingIds.isNotEmpty()) {
            UpcomingRemindersWidgetProvider.updateWidgets(appContext, mgr, upcomingIds)
        }

        val overdueIds = mgr.getAppWidgetIds(ComponentName(appContext, OverdueSummaryWidgetProvider::class.java))
        if (overdueIds.isNotEmpty()) {
            OverdueSummaryWidgetProvider.updateWidgets(appContext, mgr, overdueIds)
        }

        val vehicleIds = mgr.getAppWidgetIds(ComponentName(appContext, VehicleStatusWidgetProvider::class.java))
        if (vehicleIds.isNotEmpty()) {
            VehicleStatusWidgetProvider.updateWidgets(appContext, mgr, vehicleIds)
        }
    }

    fun launchPendingIntent(context: Context, requestCode: Int, targetRoute: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class UpcomingRemindersWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateWidgets(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
            CoroutineScope(Dispatchers.IO).launch {
                val (db, prefs) = WidgetDataLoader.withAppContainer(context)
                val data = WidgetDataLoader.loadUpcoming(db, prefs)
                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_upcoming_reminders)
                    views.setOnClickPendingIntent(
                        R.id.widget_root,
                        WidgetUpdater.launchPendingIntent(context, widgetId, TopLevelDestination.Dashboard.route)
                    )
                    if (data.lines.isEmpty()) {
                        views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                        views.setTextViewText(
                            R.id.widget_empty,
                            if (data.totalVehicles == 0) "Add a vehicle in GarageLog to track reminders."
                            else "All caught up — no upcoming items."
                        )
                        views.setViewVisibility(R.id.widget_item_1, View.GONE)
                        views.setViewVisibility(R.id.widget_item_2, View.GONE)
                        views.setViewVisibility(R.id.widget_item_3, View.GONE)
                    } else {
                        views.setViewVisibility(R.id.widget_empty, View.GONE)
                        val slots = listOf(R.id.widget_item_1, R.id.widget_item_2, R.id.widget_item_3)
                        slots.forEachIndexed { idx, viewId ->
                            val line = data.lines.getOrNull(idx)
                            if (line != null) {
                                views.setViewVisibility(viewId, View.VISIBLE)
                                views.setTextViewText(viewId, line)
                            } else {
                                views.setViewVisibility(viewId, View.GONE)
                            }
                        }
                    }
                    manager.updateAppWidget(widgetId, views)
                }
            }
        }
    }
}

class OverdueSummaryWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateWidgets(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
            CoroutineScope(Dispatchers.IO).launch {
                val (db, prefs) = WidgetDataLoader.withAppContainer(context)
                val data = WidgetDataLoader.loadOverdue(db, prefs)
                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_overdue_summary)
                    views.setOnClickPendingIntent(
                        R.id.widget_root,
                        WidgetUpdater.launchPendingIntent(context, 1000 + widgetId, TopLevelDestination.Dashboard.route)
                    )
                    views.setTextViewText(R.id.widget_overdue_count, "${data.overdueCount}")
                    views.setTextViewText(R.id.widget_overdue_label, data.label)
                    val colorRes = if (data.overdueCount > 0) R.color.widget_overdue else R.color.widget_ok
                    views.setTextColor(R.id.widget_overdue_count, ContextCompat.getColor(context, colorRes))
                    manager.updateAppWidget(widgetId, views)
                }
            }
        }
    }
}

class VehicleStatusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetDataLoader.clearSelectedVehicleId(context, it) }
    }

    companion object {
        fun updateWidgets(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
            CoroutineScope(Dispatchers.IO).launch {
                val (db, prefs) = WidgetDataLoader.withAppContainer(context)
                appWidgetIds.forEach { widgetId ->
                    val selectedId = WidgetDataLoader.getSelectedVehicleId(context, widgetId)
                    val data = WidgetDataLoader.loadVehicleStatus(db, prefs, selectedId)
                    val views = RemoteViews(context.packageName, R.layout.widget_vehicle_status)
                    if (data == null) {
                        views.setTextViewText(R.id.widget_vehicle_name, "GarageLog")
                        views.setTextViewText(R.id.widget_vehicle_status, "No vehicle selected")
                        views.setTextViewText(R.id.widget_vehicle_docs, "Tap to open app")
                        views.setTextViewText(R.id.widget_vehicle_maint, "")
                        views.setOnClickPendingIntent(
                            R.id.widget_root,
                            WidgetUpdater.launchPendingIntent(context, 2000 + widgetId, TopLevelDestination.Vehicles.route)
                        )
                    } else {
                        views.setTextViewText(R.id.widget_vehicle_name, data.nickname)
                        views.setTextViewText(R.id.widget_vehicle_status, data.overview.overallStatus.label)
                        val colorRes = when (data.overview.overallStatus) {
                            OverallVehicleStatus.ALL_CAUGHT_UP -> R.color.widget_ok
                            OverallVehicleStatus.ATTENTION_NEEDED -> R.color.widget_accent
                            OverallVehicleStatus.ACTION_REQUIRED -> R.color.widget_overdue
                        }
                        views.setTextColor(R.id.widget_vehicle_status, ContextCompat.getColor(context, colorRes))
                        views.setTextViewText(R.id.widget_vehicle_docs, data.overview.documentSummaryText)
                        views.setTextViewText(R.id.widget_vehicle_maint, data.overview.maintenanceSummaryText)
                        views.setOnClickPendingIntent(
                            R.id.widget_root,
                            WidgetUpdater.launchPendingIntent(
                                context,
                                2000 + widgetId,
                                Routes.vehicleDetail(data.vehicleId)
                            )
                        )
                    }
                    manager.updateAppWidget(widgetId, views)
                }
            }
        }
    }
}
