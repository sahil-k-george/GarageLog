package com.sahil.vehicletracker.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.worker.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotificationPreferencesViewModel(
    private val preferencesManager: PreferencesManager,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesManager.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppPreferences()
    )

    fun toggleDocumentReminders(enabled: Boolean) {
        val current = preferences.value
        viewModelScope.launch {
            preferencesManager.updateDocumentReminderSettings(
                enabled = enabled,
                advanceDays = current.documentAdvanceDays,
                expiringSoonThresholdDays = current.documentExpiringSoonThresholdDays,
                notifyOnDueDate = current.documentNotifyOnDueDate,
                notifyWhenOverdue = current.documentNotifyWhenOverdue
            )
            reminderScheduler.triggerImmediateEvaluation()
        }
    }

    fun toggleDocumentAdvanceDay(day: Int) {
        val current = preferences.value
        val updated = if (day in current.documentAdvanceDays) {
            current.documentAdvanceDays - day
        } else {
            current.documentAdvanceDays + day
        }
        viewModelScope.launch {
            preferencesManager.updateDocumentReminderSettings(
                enabled = current.documentRemindersEnabled,
                advanceDays = updated,
                expiringSoonThresholdDays = current.documentExpiringSoonThresholdDays,
                notifyOnDueDate = current.documentNotifyOnDueDate,
                notifyWhenOverdue = current.documentNotifyWhenOverdue
            )
            reminderScheduler.triggerImmediateEvaluation()
        }
    }

    fun toggleDocumentNotifyDue(enabled: Boolean) {
        val current = preferences.value
        viewModelScope.launch {
            preferencesManager.updateDocumentReminderSettings(
                enabled = current.documentRemindersEnabled,
                advanceDays = current.documentAdvanceDays,
                expiringSoonThresholdDays = current.documentExpiringSoonThresholdDays,
                notifyOnDueDate = enabled,
                notifyWhenOverdue = current.documentNotifyWhenOverdue
            )
        }
    }

    fun toggleDocumentNotifyOverdue(enabled: Boolean) {
        val current = preferences.value
        viewModelScope.launch {
            preferencesManager.updateDocumentReminderSettings(
                enabled = current.documentRemindersEnabled,
                advanceDays = current.documentAdvanceDays,
                expiringSoonThresholdDays = current.documentExpiringSoonThresholdDays,
                notifyOnDueDate = current.documentNotifyOnDueDate,
                notifyWhenOverdue = enabled
            )
        }
    }

    fun toggleMaintenanceReminders(enabled: Boolean) {
        val current = preferences.value
        viewModelScope.launch {
            preferencesManager.updateMaintenanceReminderSettings(
                enabled = enabled,
                advanceDays = current.maintenanceAdvanceDays,
                advanceDistance = current.maintenanceAdvanceDistance,
                notifyOnDue = current.maintenanceNotifyOnDue,
                notifyWhenOverdue = current.maintenanceNotifyWhenOverdue
            )
            reminderScheduler.triggerImmediateEvaluation()
        }
    }

    fun toggleMaintenanceAdvanceDay(day: Int) {
        val current = preferences.value
        val updated = if (day in current.maintenanceAdvanceDays) {
            current.maintenanceAdvanceDays - day
        } else {
            current.maintenanceAdvanceDays + day
        }
        viewModelScope.launch {
            preferencesManager.updateMaintenanceReminderSettings(
                enabled = current.maintenanceRemindersEnabled,
                advanceDays = updated,
                advanceDistance = current.maintenanceAdvanceDistance,
                notifyOnDue = current.maintenanceNotifyOnDue,
                notifyWhenOverdue = current.maintenanceNotifyWhenOverdue
            )
            reminderScheduler.triggerImmediateEvaluation()
        }
    }

    fun setMaintenanceAdvanceDistance(distance: Int) {
        val current = preferences.value
        viewModelScope.launch {
            preferencesManager.updateMaintenanceReminderSettings(
                enabled = current.maintenanceRemindersEnabled,
                advanceDays = current.maintenanceAdvanceDays,
                advanceDistance = distance,
                notifyOnDue = current.maintenanceNotifyOnDue,
                notifyWhenOverdue = current.maintenanceNotifyWhenOverdue
            )
            reminderScheduler.triggerImmediateEvaluation()
        }
    }

    fun toggleMaintenanceNotifyDue(enabled: Boolean) {
        val current = preferences.value
        viewModelScope.launch {
            preferencesManager.updateMaintenanceReminderSettings(
                enabled = current.maintenanceRemindersEnabled,
                advanceDays = current.maintenanceAdvanceDays,
                advanceDistance = current.maintenanceAdvanceDistance,
                notifyOnDue = enabled,
                notifyWhenOverdue = current.maintenanceNotifyWhenOverdue
            )
        }
    }

    fun toggleMaintenanceNotifyOverdue(enabled: Boolean) {
        val current = preferences.value
        viewModelScope.launch {
            preferencesManager.updateMaintenanceReminderSettings(
                enabled = current.maintenanceRemindersEnabled,
                advanceDays = current.maintenanceAdvanceDays,
                advanceDistance = current.maintenanceAdvanceDistance,
                notifyOnDue = current.maintenanceNotifyOnDue,
                notifyWhenOverdue = enabled
            )
        }
    }

    fun setPreferredReminderHour(hour: Int) {
        viewModelScope.launch {
            preferencesManager.setPreferredReminderHour(hour)
            reminderScheduler.scheduleDailyCheck(hour)
        }
    }

    companion object {
        fun factory(
            preferencesManager: PreferencesManager,
            reminderScheduler: ReminderScheduler
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return NotificationPreferencesViewModel(preferencesManager, reminderScheduler) as T
            }
        }
    }
}
