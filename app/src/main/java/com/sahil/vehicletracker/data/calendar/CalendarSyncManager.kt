package com.sahil.vehicletracker.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.CalendarEventMappingEntity
import com.sahil.vehicletracker.domain.model.CalendarTargetType
import com.sahil.vehicletracker.domain.model.ScheduleType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.TimeZone

data class DeviceCalendarInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val accountType: String
)

sealed class CalendarSyncResult {
    data class Success(val created: Int, val updated: Int, val deleted: Int) : CalendarSyncResult()
    data class Error(val message: String) : CalendarSyncResult()
}

interface CalendarProviderGateway {
    fun hasPermissions(): Boolean
    fun queryWritableCalendars(): List<DeviceCalendarInfo>
    fun eventExists(eventId: Long): Boolean
    fun findExistingEventId(calendarId: Long, title: String, epochDay: Long): Long?
    fun insertAllDayEvent(calendarId: Long, title: String, description: String, epochDay: Long): Long?
    fun updateAllDayEvent(eventId: Long, title: String, description: String, epochDay: Long): Boolean
    fun deleteEvent(eventId: Long): Boolean
}

class AndroidCalendarProviderGateway(private val context: Context) : CalendarProviderGateway {

    override fun hasPermissions(): Boolean {
        val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR)
        val write = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR)
        return read == PackageManager.PERMISSION_GRANTED && write == PackageManager.PERMISSION_GRANTED
    }

    override fun queryWritableCalendars(): List<DeviceCalendarInfo> {
        if (!hasPermissions()) return emptyList()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
        )
        val selection = "${CalendarContract.Calendars.VISIBLE} = 1 AND " +
            "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR}"

        return runCatching {
            val list = mutableListOf<DeviceCalendarInfo>()
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                null,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME + " ASC"
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    list += DeviceCalendarInfo(
                        id = cursor.getLong(0),
                        displayName = cursor.getString(1) ?: "Calendar",
                        accountName = cursor.getString(2) ?: "",
                        accountType = cursor.getString(3) ?: ""
                    )
                }
            }
            list
        }.getOrDefault(emptyList())
    }

    override fun eventExists(eventId: Long): Boolean {
        if (!hasPermissions()) return false
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(CalendarContract.Events._ID, CalendarContract.Events.DELETED),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val deleted = cursor.getInt(1)
                    deleted == 0
                } else false
            } ?: false
        }.getOrDefault(false)
    }

    override fun findExistingEventId(calendarId: Long, title: String, epochDay: Long): Long? {
        if (!hasPermissions()) return null
        val startUtcMillis = LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val selection = "${CalendarContract.Events.CALENDAR_ID} = ? AND " +
            "${CalendarContract.Events.TITLE} = ? AND " +
            "${CalendarContract.Events.DTSTART} = ? AND " +
            "(${CalendarContract.Events.DELETED} = 0 OR ${CalendarContract.Events.DELETED} IS NULL)"
        val selectionArgs = arrayOf(calendarId.toString(), title, startUtcMillis.toString())
        return runCatching {
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                arrayOf(CalendarContract.Events._ID),
                selection,
                selectionArgs,
                "${CalendarContract.Events._ID} ASC"
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else null
            }
        }.getOrNull()
    }

    override fun insertAllDayEvent(
        calendarId: Long,
        title: String,
        description: String,
        epochDay: Long
    ): Long? {
        if (!hasPermissions()) return null
        val startUtcMillis = LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val endUtcMillis = startUtcMillis + 24L * 60L * 60L * 1000L
        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DESCRIPTION, description)
            put(CalendarContract.Events.DTSTART, startUtcMillis)
            put(CalendarContract.Events.DTEND, endUtcMillis)
            put(CalendarContract.Events.ALL_DAY, 1)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getTimeZone("UTC").id)
        }
        return runCatching {
            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            uri?.lastPathSegment?.toLongOrNull()
        }.getOrNull()
    }

    override fun updateAllDayEvent(
        eventId: Long,
        title: String,
        description: String,
        epochDay: Long
    ): Boolean {
        if (!hasPermissions()) return false
        val startUtcMillis = LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val endUtcMillis = startUtcMillis + 24L * 60L * 60L * 1000L
        val values = ContentValues().apply {
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DESCRIPTION, description)
            put(CalendarContract.Events.DTSTART, startUtcMillis)
            put(CalendarContract.Events.DTEND, endUtcMillis)
            put(CalendarContract.Events.ALL_DAY, 1)
        }
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        return runCatching {
            context.contentResolver.update(uri, values, null, null) > 0
        }.getOrDefault(false)
    }

    override fun deleteEvent(eventId: Long): Boolean {
        if (!hasPermissions()) return false
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        return runCatching {
            context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }
}

class CalendarSyncManager(
    private val db: VehicleDatabase,
    private val preferencesManager: PreferencesManager,
    private val gateway: CalendarProviderGateway
) {

    private val syncMutex = Mutex()

    private data class DesiredEvent(
        val targetType: CalendarTargetType,
        val targetId: Long,
        val title: String,
        val description: String,
        val epochDay: Long
    ) {
        fun hash(calendarId: Long): String = "$calendarId|$title|$description|$epochDay"
    }

    fun hasPermissions(): Boolean = gateway.hasPermissions()

    suspend fun getAvailableCalendars(): List<DeviceCalendarInfo> = withContext(Dispatchers.IO) {
        gateway.queryWritableCalendars()
    }

    suspend fun syncNow(today: LocalDate = LocalDate.now()): CalendarSyncResult = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val prefs = preferencesManager.preferencesFlow.first()
            if (!prefs.calendarSyncEnabled) {
                return@withLock CalendarSyncResult.Error("Calendar integration is disabled.")
            }
            val calendarId = prefs.calendarId
                ?: return@withLock CalendarSyncResult.Error("No destination calendar selected.")
            if (!gateway.hasPermissions()) {
                return@withLock CalendarSyncResult.Error("Calendar permissions are not granted.")
            }

            try {
                val desired = buildDesiredEvents(prefs, today)
                val desiredByKey = desired.associateBy { it.targetType to it.targetId }
                val existingMappings = db.calendarMappingDao().getAllMappings()
                val mappingByKey = existingMappings.associateBy { it.targetType to it.targetId }

                var created = 0
                var updated = 0
                var deleted = 0

                // Delete events no longer desired or moved to another calendar
                for (mapping in existingMappings) {
                    val key = mapping.targetType to mapping.targetId
                    val stillNeeded = desiredByKey[key] != null && mapping.calendarId == calendarId
                    if (!stillNeeded) {
                        gateway.deleteEvent(mapping.externalEventId)
                        db.calendarMappingDao().deleteById(mapping.id)
                        deleted++
                    }
                }

                // Create, link, or update desired events
                val now = System.currentTimeMillis()
                for (item in desired) {
                    val key = item.targetType to item.targetId
                    val existing = mappingByKey[key]?.takeIf { it.calendarId == calendarId }
                    val desiredHash = item.hash(calendarId)

                    if (existing != null && gateway.eventExists(existing.externalEventId)) {
                        if (existing.syncHash != desiredHash) {
                            val ok = gateway.updateAllDayEvent(
                                eventId = existing.externalEventId,
                                title = item.title,
                                description = item.description,
                                epochDay = item.epochDay
                            )
                            if (ok) {
                                db.calendarMappingDao().upsertMapping(
                                    existing.copy(syncHash = desiredHash, lastSyncedAt = now)
                                )
                                updated++
                            }
                        }
                    } else {
                        val matchedEventId = gateway.findExistingEventId(
                            calendarId = calendarId,
                            title = item.title,
                            epochDay = item.epochDay
                        )
                        if (matchedEventId != null) {
                            gateway.updateAllDayEvent(
                                eventId = matchedEventId,
                                title = item.title,
                                description = item.description,
                                epochDay = item.epochDay
                            )
                            db.calendarMappingDao().upsertMapping(
                                CalendarEventMappingEntity(
                                    id = existing?.id ?: 0L,
                                    targetType = item.targetType,
                                    targetId = item.targetId,
                                    calendarId = calendarId,
                                    externalEventId = matchedEventId,
                                    syncHash = desiredHash,
                                    lastSyncedAt = now
                                )
                            )
                            updated++
                        } else {
                            val newEventId = gateway.insertAllDayEvent(
                                calendarId = calendarId,
                                title = item.title,
                                description = item.description,
                                epochDay = item.epochDay
                            )
                            if (newEventId != null) {
                                db.calendarMappingDao().upsertMapping(
                                    CalendarEventMappingEntity(
                                        id = existing?.id ?: 0L,
                                        targetType = item.targetType,
                                        targetId = item.targetId,
                                        calendarId = calendarId,
                                        externalEventId = newEventId,
                                        syncHash = desiredHash,
                                        lastSyncedAt = now
                                    )
                                )
                                created++
                            }
                        }
                    }
                }

                CalendarSyncResult.Success(created = created, updated = updated, deleted = deleted)
            } catch (e: Exception) {
                CalendarSyncResult.Error("Calendar sync failed: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    suspend fun disconnect(removeSyncedEvents: Boolean): Unit = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            if (removeSyncedEvents && gateway.hasPermissions()) {
                db.calendarMappingDao().getAllMappings().forEach { mapping ->
                    gateway.deleteEvent(mapping.externalEventId)
                }
            }
            db.calendarMappingDao().deleteAll()
            val current = preferencesManager.preferencesFlow.first()
            preferencesManager.updateCalendarSettings(
                enabled = false,
                calendarId = null,
                calendarDisplayName = null,
                syncInsurance = current.calendarSyncInsurance,
                syncPucc = current.calendarSyncPucc,
                syncOtherDocs = current.calendarSyncOtherDocs,
                syncScheduledMaint = current.calendarSyncScheduledMaint,
                syncCompletedMaint = current.calendarSyncCompletedMaint,
                estimateDistanceOnly = current.calendarEstimateDistanceOnly,
                estimatedDistanceDays = current.calendarEstimatedDistanceDays
            )
        }
    }

    private suspend fun buildDesiredEvents(prefs: AppPreferences, today: LocalDate): List<DesiredEvent> {
        val vehiclesById = db.vehicleDao().getAllVehicles().associateBy { it.id }
        val docTypesById = db.documentDao().getAllDocumentTypes().associateBy { it.id }
        val categoriesById = db.maintenanceDao().getAllCategories().associateBy { it.id }
        val list = mutableListOf<DesiredEvent>()

        db.documentDao().getAllDocuments().forEach { doc ->
            val v = vehiclesById[doc.vehicleId] ?: return@forEach
            val typeName = docTypesById[doc.documentTypeId]?.name ?: "Document"
            val shouldSync = when {
                typeName.equals("Insurance", ignoreCase = true) -> prefs.calendarSyncInsurance
                typeName.equals("PUCC", ignoreCase = true) -> prefs.calendarSyncPucc
                else -> prefs.calendarSyncOtherDocs
            }
            if (!shouldSync) return@forEach
            val docTitle = doc.customTitle ?: typeName
            list += DesiredEvent(
                targetType = CalendarTargetType.DOCUMENT,
                targetId = doc.id,
                title = "${v.nickname}: $docTitle Expiry",
                description = "GarageLog document reminder for ${v.nickname} ($docTitle).",
                epochDay = doc.expiryDateEpochDay
            )
        }

        if (prefs.calendarSyncScheduledMaint) {
            db.maintenanceDao().getAllSchedules().filter { it.isEnabled }.forEach { sched ->
                val v = vehiclesById[sched.vehicleId] ?: return@forEach
                val catName = categoriesById[sched.categoryId]?.name ?: "Maintenance"

                val targetDay: Long? = when {
                    sched.nextDueDateEpochDay != null -> sched.nextDueDateEpochDay
                    sched.scheduleType == ScheduleType.DISTANCE_ONLY && prefs.calendarEstimateDistanceOnly ->
                        today.plusDays(prefs.calendarEstimatedDistanceDays.toLong()).toEpochDay()
                    else -> null
                }
                if (targetDay == null) return@forEach

                val isEstimated = sched.nextDueDateEpochDay == null
                val titlePrefix = if (isEstimated) "[Estimated] " else ""
                val distNote = sched.nextDueOdometer?.let { " (Target: $it ${prefs.distanceUnit.label})" } ?: ""
                list += DesiredEvent(
                    targetType = CalendarTargetType.MAINTENANCE_SCHEDULE,
                    targetId = sched.id,
                    title = "$titlePrefix${v.nickname}: $catName Due",
                    description = "GarageLog maintenance schedule for ${v.nickname}$distNote.",
                    epochDay = targetDay
                )
            }
        }

        if (prefs.calendarSyncCompletedMaint) {
            db.maintenanceDao().getAllRecords().forEach { rec ->
                val v = vehiclesById[rec.vehicleId] ?: return@forEach
                val catName = categoriesById[rec.categoryId]?.name ?: "Maintenance"
                list += DesiredEvent(
                    targetType = CalendarTargetType.MAINTENANCE_RECORD,
                    targetId = rec.id,
                    title = "${v.nickname}: $catName Completed",
                    description = "Logged service in GarageLog" +
                        (rec.workshopName?.let { " at $it" } ?: "") + ".",
                    epochDay = rec.completionDateEpochDay
                )
            }
        }

        return list
    }
}
