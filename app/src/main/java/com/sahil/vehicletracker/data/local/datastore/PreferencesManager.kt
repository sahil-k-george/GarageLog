package com.sahil.vehicletracker.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val documentRemindersEnabled: Boolean = true,
    val documentAdvanceDays: Set<Int> = setOf(30, 15, 7, 3, 1),
    val documentExpiringSoonThresholdDays: Int = 30,
    val documentNotifyOnDueDate: Boolean = true,
    val documentNotifyWhenOverdue: Boolean = true,
    val maintenanceRemindersEnabled: Boolean = true,
    val maintenanceAdvanceDays: Set<Int> = setOf(15, 7, 1),
    val maintenanceAdvanceDistance: Int = 500,
    val maintenanceNotifyOnDue: Boolean = true,
    val maintenanceNotifyWhenOverdue: Boolean = true,
    val preferredReminderHour: Int = 9,
    val onlineImageLookupEnabled: Boolean = false,
    val lastBackupTimestampEpochMillis: Long? = null,
    val calendarSyncEnabled: Boolean = false,
    val calendarId: Long? = null,
    val calendarDisplayName: String? = null,
    val calendarSyncInsurance: Boolean = true,
    val calendarSyncPucc: Boolean = true,
    val calendarSyncOtherDocs: Boolean = false,
    val calendarSyncScheduledMaint: Boolean = true,
    val calendarSyncCompletedMaint: Boolean = false,
    val calendarEstimateDistanceOnly: Boolean = false,
    val calendarEstimatedDistanceDays: Int = 30
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val DOC_REMINDERS_ENABLED = booleanPreferencesKey("doc_reminders_enabled")
        val DOC_ADVANCE_DAYS = stringSetPreferencesKey("doc_advance_days")
        val DOC_EXPIRING_SOON_DAYS = intPreferencesKey("doc_expiring_soon_days")
        val DOC_NOTIFY_DUE = booleanPreferencesKey("doc_notify_due")
        val DOC_NOTIFY_OVERDUE = booleanPreferencesKey("doc_notify_overdue")
        val MAINT_REMINDERS_ENABLED = booleanPreferencesKey("maint_reminders_enabled")
        val MAINT_ADVANCE_DAYS = stringSetPreferencesKey("maint_advance_days")
        val MAINT_ADVANCE_DISTANCE = intPreferencesKey("maint_advance_distance")
        val MAINT_NOTIFY_DUE = booleanPreferencesKey("maint_notify_due")
        val MAINT_NOTIFY_OVERDUE = booleanPreferencesKey("maint_notify_overdue")
        val PREFERRED_REMINDER_HOUR = intPreferencesKey("preferred_reminder_hour")
        val ONLINE_IMAGE_LOOKUP_ENABLED = booleanPreferencesKey("online_image_lookup_enabled")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")
        val CALENDAR_SYNC_ENABLED = booleanPreferencesKey("calendar_sync_enabled")
        val CALENDAR_ID = longPreferencesKey("calendar_id")
        val CALENDAR_DISPLAY_NAME = stringPreferencesKey("calendar_display_name")
        val CALENDAR_SYNC_INSURANCE = booleanPreferencesKey("calendar_sync_insurance")
        val CALENDAR_SYNC_PUCC = booleanPreferencesKey("calendar_sync_pucc")
        val CALENDAR_SYNC_OTHER_DOCS = booleanPreferencesKey("calendar_sync_other_docs")
        val CALENDAR_SYNC_SCHEDULED_MAINT = booleanPreferencesKey("calendar_sync_scheduled_maint")
        val CALENDAR_SYNC_COMPLETED_MAINT = booleanPreferencesKey("calendar_sync_completed_maint")
        val CALENDAR_ESTIMATE_DISTANCE_ONLY = booleanPreferencesKey("calendar_estimate_distance_only")
        val CALENDAR_ESTIMATED_DISTANCE_DAYS = intPreferencesKey("calendar_estimated_distance_days")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            distanceUnit = prefs[Keys.DISTANCE_UNIT]?.let {
                runCatching { DistanceUnit.valueOf(it) }.getOrNull()
            } ?: DistanceUnit.KM,
            documentRemindersEnabled = prefs[Keys.DOC_REMINDERS_ENABLED] ?: true,
            documentAdvanceDays = prefs[Keys.DOC_ADVANCE_DAYS]
                ?.mapNotNull { it.toIntOrNull() }?.toSet()
                ?: setOf(30, 15, 7, 3, 1),
            documentExpiringSoonThresholdDays = prefs[Keys.DOC_EXPIRING_SOON_DAYS] ?: 30,
            documentNotifyOnDueDate = prefs[Keys.DOC_NOTIFY_DUE] ?: true,
            documentNotifyWhenOverdue = prefs[Keys.DOC_NOTIFY_OVERDUE] ?: true,
            maintenanceRemindersEnabled = prefs[Keys.MAINT_REMINDERS_ENABLED] ?: true,
            maintenanceAdvanceDays = prefs[Keys.MAINT_ADVANCE_DAYS]
                ?.mapNotNull { it.toIntOrNull() }?.toSet()
                ?: setOf(15, 7, 1),
            maintenanceAdvanceDistance = prefs[Keys.MAINT_ADVANCE_DISTANCE] ?: 500,
            maintenanceNotifyOnDue = prefs[Keys.MAINT_NOTIFY_DUE] ?: true,
            maintenanceNotifyWhenOverdue = prefs[Keys.MAINT_NOTIFY_OVERDUE] ?: true,
            preferredReminderHour = prefs[Keys.PREFERRED_REMINDER_HOUR] ?: 9,
            onlineImageLookupEnabled = prefs[Keys.ONLINE_IMAGE_LOOKUP_ENABLED] ?: false,
            lastBackupTimestampEpochMillis = prefs[Keys.LAST_BACKUP_TIMESTAMP],
            calendarSyncEnabled = prefs[Keys.CALENDAR_SYNC_ENABLED] ?: false,
            calendarId = prefs[Keys.CALENDAR_ID],
            calendarDisplayName = prefs[Keys.CALENDAR_DISPLAY_NAME],
            calendarSyncInsurance = prefs[Keys.CALENDAR_SYNC_INSURANCE] ?: true,
            calendarSyncPucc = prefs[Keys.CALENDAR_SYNC_PUCC] ?: true,
            calendarSyncOtherDocs = prefs[Keys.CALENDAR_SYNC_OTHER_DOCS] ?: false,
            calendarSyncScheduledMaint = prefs[Keys.CALENDAR_SYNC_SCHEDULED_MAINT] ?: true,
            calendarSyncCompletedMaint = prefs[Keys.CALENDAR_SYNC_COMPLETED_MAINT] ?: false,
            calendarEstimateDistanceOnly = prefs[Keys.CALENDAR_ESTIMATE_DISTANCE_ONLY] ?: false,
            calendarEstimatedDistanceDays = prefs[Keys.CALENDAR_ESTIMATED_DISTANCE_DAYS] ?: 30
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDistanceUnit(unit: DistanceUnit) {
        context.dataStore.edit { it[Keys.DISTANCE_UNIT] = unit.name }
    }

    suspend fun updateDocumentReminderSettings(
        enabled: Boolean,
        advanceDays: Set<Int>,
        expiringSoonThresholdDays: Int,
        notifyOnDueDate: Boolean,
        notifyWhenOverdue: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.DOC_REMINDERS_ENABLED] = enabled
            it[Keys.DOC_ADVANCE_DAYS] = advanceDays.map(Int::toString).toSet()
            it[Keys.DOC_EXPIRING_SOON_DAYS] = expiringSoonThresholdDays
            it[Keys.DOC_NOTIFY_DUE] = notifyOnDueDate
            it[Keys.DOC_NOTIFY_OVERDUE] = notifyWhenOverdue
        }
    }

    suspend fun updateMaintenanceReminderSettings(
        enabled: Boolean,
        advanceDays: Set<Int>,
        advanceDistance: Int,
        notifyOnDue: Boolean,
        notifyWhenOverdue: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.MAINT_REMINDERS_ENABLED] = enabled
            it[Keys.MAINT_ADVANCE_DAYS] = advanceDays.map(Int::toString).toSet()
            it[Keys.MAINT_ADVANCE_DISTANCE] = advanceDistance
            it[Keys.MAINT_NOTIFY_DUE] = notifyOnDue
            it[Keys.MAINT_NOTIFY_OVERDUE] = notifyWhenOverdue
        }
    }

    suspend fun setPreferredReminderHour(hour: Int) {
        context.dataStore.edit { it[Keys.PREFERRED_REMINDER_HOUR] = hour.coerceIn(0, 23) }
    }

    suspend fun setOnlineImageLookupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ONLINE_IMAGE_LOOKUP_ENABLED] = enabled }
    }

    suspend fun setLastBackupTimestamp(epochMillis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_TIMESTAMP] = epochMillis }
    }

    suspend fun updateCalendarSettings(
        enabled: Boolean,
        calendarId: Long?,
        calendarDisplayName: String?,
        syncInsurance: Boolean,
        syncPucc: Boolean,
        syncOtherDocs: Boolean,
        syncScheduledMaint: Boolean,
        syncCompletedMaint: Boolean,
        estimateDistanceOnly: Boolean,
        estimatedDistanceDays: Int
    ) {
        context.dataStore.edit {
            it[Keys.CALENDAR_SYNC_ENABLED] = enabled
            if (calendarId != null) it[Keys.CALENDAR_ID] = calendarId else it.remove(Keys.CALENDAR_ID)
            if (calendarDisplayName != null) it[Keys.CALENDAR_DISPLAY_NAME] = calendarDisplayName else it.remove(Keys.CALENDAR_DISPLAY_NAME)
            it[Keys.CALENDAR_SYNC_INSURANCE] = syncInsurance
            it[Keys.CALENDAR_SYNC_PUCC] = syncPucc
            it[Keys.CALENDAR_SYNC_OTHER_DOCS] = syncOtherDocs
            it[Keys.CALENDAR_SYNC_SCHEDULED_MAINT] = syncScheduledMaint
            it[Keys.CALENDAR_SYNC_COMPLETED_MAINT] = syncCompletedMaint
            it[Keys.CALENDAR_ESTIMATE_DISTANCE_ONLY] = estimateDistanceOnly
            it[Keys.CALENDAR_ESTIMATED_DISTANCE_DAYS] = estimatedDistanceDays.coerceIn(1, 365)
        }
    }

    suspend fun restorePreferences(prefs: AppPreferences) {
        context.dataStore.edit {
            it[Keys.THEME_MODE] = prefs.themeMode.name
            it[Keys.DISTANCE_UNIT] = prefs.distanceUnit.name
            it[Keys.DOC_REMINDERS_ENABLED] = prefs.documentRemindersEnabled
            it[Keys.DOC_ADVANCE_DAYS] = prefs.documentAdvanceDays.map(Int::toString).toSet()
            it[Keys.DOC_EXPIRING_SOON_DAYS] = prefs.documentExpiringSoonThresholdDays
            it[Keys.DOC_NOTIFY_DUE] = prefs.documentNotifyOnDueDate
            it[Keys.DOC_NOTIFY_OVERDUE] = prefs.documentNotifyWhenOverdue
            it[Keys.MAINT_REMINDERS_ENABLED] = prefs.maintenanceRemindersEnabled
            it[Keys.MAINT_ADVANCE_DAYS] = prefs.maintenanceAdvanceDays.map(Int::toString).toSet()
            it[Keys.MAINT_ADVANCE_DISTANCE] = prefs.maintenanceAdvanceDistance
            it[Keys.MAINT_NOTIFY_DUE] = prefs.maintenanceNotifyOnDue
            it[Keys.MAINT_NOTIFY_OVERDUE] = prefs.maintenanceNotifyWhenOverdue
            it[Keys.PREFERRED_REMINDER_HOUR] = prefs.preferredReminderHour.coerceIn(0, 23)
            it[Keys.ONLINE_IMAGE_LOOKUP_ENABLED] = prefs.onlineImageLookupEnabled
        }
    }
}
