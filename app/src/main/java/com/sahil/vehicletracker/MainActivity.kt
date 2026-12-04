package com.sahil.vehicletracker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.ui.navigation.GarageLogAppShell
import com.sahil.vehicletracker.ui.theme.GarageLogTheme
import com.sahil.vehicletracker.ui.widget.WidgetUpdater

class MainActivity : ComponentActivity() {

    private var pendingWidgetRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingWidgetRoute = intent?.getStringExtra(WidgetUpdater.EXTRA_TARGET_ROUTE)
        enableEdgeToEdge()
        val preferencesManager = (application as VehicleTrackerApp).container.preferencesManager
        setContent {
            val prefs by preferencesManager.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = AppPreferences()
            )
            GarageLogTheme(themeMode = prefs.themeMode) {
                GarageLogAppShell(
                    pendingRoute = pendingWidgetRoute,
                    onPendingRouteConsumed = { pendingWidgetRoute = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(WidgetUpdater.EXTRA_TARGET_ROUTE)?.let {
            pendingWidgetRoute = it
        }
    }
}
