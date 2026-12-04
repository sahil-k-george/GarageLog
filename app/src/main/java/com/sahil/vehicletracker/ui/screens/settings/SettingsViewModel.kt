package com.sahil.vehicletracker.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.ui.theme.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesManager.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppPreferences()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setDistanceUnit(unit: DistanceUnit) {
        viewModelScope.launch { preferencesManager.setDistanceUnit(unit) }
    }

    fun setOnlineImageLookupEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setOnlineImageLookupEnabled(enabled) }
    }

    companion object {
        fun factory(preferencesManager: PreferencesManager): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(preferencesManager) as T
                }
            }
    }
}
