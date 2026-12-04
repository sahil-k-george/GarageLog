package com.sahil.vehicletracker.di

import android.content.Context
import com.sahil.vehicletracker.data.backup.BackupManager
import com.sahil.vehicletracker.data.calendar.AndroidCalendarProviderGateway
import com.sahil.vehicletracker.data.calendar.CalendarSyncManager
import com.sahil.vehicletracker.data.export.ExportManager
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.files.AttachmentManager
import com.sahil.vehicletracker.data.remote.VehicleImageProvider
import com.sahil.vehicletracker.data.remote.WikimediaCommonsImageProvider
import com.sahil.vehicletracker.data.repository.DocumentRepository
import com.sahil.vehicletracker.data.repository.MaintenanceRepository
import com.sahil.vehicletracker.data.repository.OdometerRepository
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.worker.ReminderScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: VehicleDatabase by lazy {
        VehicleDatabase.create(appContext)
    }

    val preferencesManager: PreferencesManager by lazy {
        PreferencesManager(appContext)
    }

    val attachmentManager: AttachmentManager by lazy {
        AttachmentManager(appContext)
    }

    val vehicleImageProvider: VehicleImageProvider by lazy {
        WikimediaCommonsImageProvider()
    }

    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(appContext)
    }

    val vehicleRepository: VehicleRepository by lazy {
        VehicleRepository(database, attachmentManager) {
            com.sahil.vehicletracker.ui.widget.WidgetUpdater.refreshAll(appContext)
        }
    }

    val documentRepository: DocumentRepository by lazy {
        DocumentRepository(database, attachmentManager) {
            reminderScheduler.triggerImmediateEvaluation()
        }
    }

    val maintenanceRepository: MaintenanceRepository by lazy {
        MaintenanceRepository(database, attachmentManager) {
            reminderScheduler.triggerImmediateEvaluation()
        }
    }

    val odometerRepository: OdometerRepository by lazy {
        OdometerRepository(database) {
            reminderScheduler.triggerImmediateEvaluation()
        }
    }

    val backupManager: BackupManager by lazy {
        BackupManager(appContext, database, preferencesManager) {
            reminderScheduler.triggerImmediateEvaluation()
        }
    }

    val exportManager: ExportManager by lazy {
        ExportManager(appContext, database, preferencesManager)
    }

    val calendarSyncManager: CalendarSyncManager by lazy {
        CalendarSyncManager(database, preferencesManager, AndroidCalendarProviderGateway(appContext))
    }
}
