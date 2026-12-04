package com.sahil.vehicletracker.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.calendar.CalendarSyncManager
import com.sahil.vehicletracker.data.calendar.CalendarSyncResult
import com.sahil.vehicletracker.data.calendar.DeviceCalendarInfo
import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalendarSettingsUiState(
    val prefs: AppPreferences = AppPreferences(),
    val hasPermissions: Boolean = false,
    val availableCalendars: List<DeviceCalendarInfo> = emptyList(),
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class CalendarSettingsViewModel(
    private val preferencesManager: PreferencesManager,
    private val calendarSyncManager: CalendarSyncManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CalendarSettingsUiState(hasPermissions = calendarSyncManager.hasPermissions())
    )
    val uiState: StateFlow<CalendarSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesManager.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(prefs = prefs) }
            }
        }
        refreshCalendars()
    }

    fun refreshCalendars() {
        val granted = calendarSyncManager.hasPermissions()
        viewModelScope.launch {
            val calendars = if (granted) calendarSyncManager.getAvailableCalendars() else emptyList()
            _uiState.update {
                it.copy(hasPermissions = granted, availableCalendars = calendars)
            }
        }
    }

    fun onPermissionsResult(granted: Boolean) {
        viewModelScope.launch {
            val calendars = if (granted) calendarSyncManager.getAvailableCalendars() else emptyList()
            val firstCal = calendars.firstOrNull()
            val cur = preferencesManager.preferencesFlow.first()
            if (granted && cur.calendarId == null && firstCal != null) {
                saveSettings(
                    cur.copy(
                        calendarSyncEnabled = true,
                        calendarId = firstCal.id,
                        calendarDisplayName = firstCal.displayName
                    )
                )
            }
            _uiState.update {
                it.copy(
                    hasPermissions = granted,
                    availableCalendars = calendars,
                    statusMessage = if (!granted) "Calendar permission denied. Calendar integration remains disabled." else null,
                    isError = !granted
                )
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val cur = preferencesManager.preferencesFlow.first()
            saveSettings(cur.copy(calendarSyncEnabled = enabled))
        }
    }

    fun selectCalendar(cal: DeviceCalendarInfo) {
        viewModelScope.launch {
            val cur = preferencesManager.preferencesFlow.first()
            saveSettings(
                cur.copy(
                    calendarSyncEnabled = true,
                    calendarId = cal.id,
                    calendarDisplayName = cal.displayName
                )
            )
        }
    }

    fun updateCategoryToggles(
        syncInsurance: Boolean = _uiState.value.prefs.calendarSyncInsurance,
        syncPucc: Boolean = _uiState.value.prefs.calendarSyncPucc,
        syncOtherDocs: Boolean = _uiState.value.prefs.calendarSyncOtherDocs,
        syncScheduledMaint: Boolean = _uiState.value.prefs.calendarSyncScheduledMaint,
        syncCompletedMaint: Boolean = _uiState.value.prefs.calendarSyncCompletedMaint,
        estimateDistanceOnly: Boolean = _uiState.value.prefs.calendarEstimateDistanceOnly,
        estimatedDistanceDays: Int = _uiState.value.prefs.calendarEstimatedDistanceDays
    ) {
        viewModelScope.launch {
            val cur = preferencesManager.preferencesFlow.first()
            saveSettings(
                cur.copy(
                    calendarSyncInsurance = syncInsurance,
                    calendarSyncPucc = syncPucc,
                    calendarSyncOtherDocs = syncOtherDocs,
                    calendarSyncScheduledMaint = syncScheduledMaint,
                    calendarSyncCompletedMaint = syncCompletedMaint,
                    calendarEstimateDistanceOnly = estimateDistanceOnly,
                    calendarEstimatedDistanceDays = estimatedDistanceDays
                )
            )
        }
    }

    fun syncNow() {
        _uiState.update { it.copy(isSyncing = true, statusMessage = null, isError = false) }
        viewModelScope.launch {
            when (val res = calendarSyncManager.syncNow()) {
                is CalendarSyncResult.Success -> _uiState.update {
                    it.copy(
                        isSyncing = false,
                        statusMessage = "Sync complete: ${res.created} created, ${res.updated} updated, ${res.deleted} removed.",
                        isError = false
                    )
                }
                is CalendarSyncResult.Error -> _uiState.update {
                    it.copy(isSyncing = false, statusMessage = res.message, isError = true)
                }
            }
        }
    }

    fun disconnect(removeSyncedEvents: Boolean) {
        _uiState.update { it.copy(isSyncing = true, statusMessage = null) }
        viewModelScope.launch {
            calendarSyncManager.disconnect(removeSyncedEvents)
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    statusMessage = "Calendar integration disconnected.",
                    isError = false
                )
            }
        }
    }

    private suspend fun saveSettings(updated: AppPreferences) {
        preferencesManager.updateCalendarSettings(
            enabled = updated.calendarSyncEnabled,
            calendarId = updated.calendarId,
            calendarDisplayName = updated.calendarDisplayName,
            syncInsurance = updated.calendarSyncInsurance,
            syncPucc = updated.calendarSyncPucc,
            syncOtherDocs = updated.calendarSyncOtherDocs,
            syncScheduledMaint = updated.calendarSyncScheduledMaint,
            syncCompletedMaint = updated.calendarSyncCompletedMaint,
            estimateDistanceOnly = updated.calendarEstimateDistanceOnly,
            estimatedDistanceDays = updated.calendarEstimatedDistanceDays
        )
    }

    companion object {
        fun factory(
            preferencesManager: PreferencesManager,
            calendarSyncManager: CalendarSyncManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CalendarSettingsViewModel(preferencesManager, calendarSyncManager) as T
            }
        }
    }
}
