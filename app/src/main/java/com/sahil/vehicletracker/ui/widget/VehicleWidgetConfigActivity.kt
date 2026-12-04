package com.sahil.vehicletracker.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.VehicleTrackerApp
import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.ui.components.EmptyStateView
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.theme.GarageLogTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar

class VehicleWidgetConfigActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val container = (application as VehicleTrackerApp).container

        setContent {
            val prefs by container.preferencesManager.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = AppPreferences()
            )
            val vehicles by container.vehicleRepository.observeAllVehicles().collectAsStateWithLifecycle(
                initialValue = emptyList()
            )

            GarageLogTheme(themeMode = prefs.themeMode) {
                Scaffold(
                    topBar = {
                        TopAppBar(title = { Text("Select Vehicle for Widget") })
                    }
                ) { innerPadding ->
                    if (vehicles.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Rounded.DirectionsCar,
                            title = "No vehicles yet",
                            description = "Add a vehicle in GarageLog first, then configure this widget.",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(vehicles, key = { it.id }) { vehicle ->
                                GarageCard(
                                    onClick = {
                                        WidgetDataLoader.saveSelectedVehicleId(this@VehicleWidgetConfigActivity, appWidgetId, vehicle.id)
                                        val mgr = AppWidgetManager.getInstance(this@VehicleWidgetConfigActivity)
                                        VehicleStatusWidgetProvider.updateWidgets(
                                            this@VehicleWidgetConfigActivity,
                                            mgr,
                                            intArrayOf(appWidgetId)
                                        )
                                        val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                        setResult(RESULT_OK, resultIntent)
                                        finish()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(vehicle.nickname, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            vehicle.category.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
