package com.sahil.vehicletracker.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sahil.vehicletracker.data.local.db.dao.CalendarMappingDao
import com.sahil.vehicletracker.data.local.db.dao.DocumentDao
import com.sahil.vehicletracker.data.local.db.dao.MaintenanceDao
import com.sahil.vehicletracker.data.local.db.dao.OdometerDao
import com.sahil.vehicletracker.data.local.db.dao.ReminderLogDao
import com.sahil.vehicletracker.data.local.db.dao.VehicleDao
import com.sahil.vehicletracker.data.local.db.entities.AttachmentEntity
import com.sahil.vehicletracker.data.local.db.entities.CalendarEventMappingEntity
import com.sahil.vehicletracker.data.local.db.entities.DocumentTypeEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceCategoryEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.OdometerReadingEntity
import com.sahil.vehicletracker.data.local.db.entities.ReminderLogEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        VehicleEntity::class,
        DocumentTypeEntity::class,
        VehicleDocumentEntity::class,
        AttachmentEntity::class,
        MaintenanceCategoryEntity::class,
        MaintenanceScheduleEntity::class,
        MaintenanceRecordEntity::class,
        OdometerReadingEntity::class,
        ReminderLogEntity::class,
        CalendarEventMappingEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class VehicleDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun documentDao(): DocumentDao
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun odometerDao(): OdometerDao
    abstract fun reminderLogDao(): ReminderLogDao
    abstract fun calendarMappingDao(): CalendarMappingDao

    companion object {
        private const val DATABASE_NAME = "garagelog.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vehicles ADD COLUMN photoSource TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE vehicles ADD COLUMN photoAttribution TEXT")
                db.execSQL(
                    "UPDATE vehicles SET photoSource = 'USER_UPLOADED' " +
                        "WHERE photoPath IS NOT NULL AND photoPath != ''"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `calendar_event_mappings` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `targetType` TEXT NOT NULL,
                        `targetId` INTEGER NOT NULL,
                        `calendarId` INTEGER NOT NULL,
                        `externalEventId` INTEGER NOT NULL,
                        `syncHash` TEXT NOT NULL,
                        `lastSyncedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_calendar_event_mappings_targetType_targetId` " +
                        "ON `calendar_event_mappings` (`targetType`, `targetId`)"
                )
            }
        }

        fun create(context: Context): VehicleDatabase {
            lateinit var instance: VehicleDatabase
            instance = Room.databaseBuilder(
                context.applicationContext,
                VehicleDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaults(instance)
                        }
                    }
                })
                .build()
            return instance
        }

        suspend fun seedDefaults(db: VehicleDatabase) {
            val now = System.currentTimeMillis()
            val docTypes = listOf(
                "Insurance",
                "PUCC",
                "Registration Certificate",
                "Road Tax",
                "Fitness Certificate"
            )
            docTypes.forEach { name ->
                db.documentDao().insertDocumentType(
                    DocumentTypeEntity(name = name, isSystemDefault = true, createdAt = now)
                )
            }

            val maintenanceCategories = listOf(
                "General Servicing",
                "Engine Oil",
                "Oil Filter",
                "Air Filter",
                "Tyres",
                "Battery",
                "Brake Pads",
                "Coolant",
                "Chain and Sprocket"
            )
            maintenanceCategories.forEach { name ->
                db.maintenanceDao().insertCategory(
                    MaintenanceCategoryEntity(name = name, isSystemDefault = true, createdAt = now)
                )
            }
        }
    }
}
