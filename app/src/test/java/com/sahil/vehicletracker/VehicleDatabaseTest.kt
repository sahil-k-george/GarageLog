package com.sahil.vehicletracker

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.domain.model.VehicleCategory
import com.sahil.vehicletracker.domain.model.VehiclePhotoSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class VehicleDatabaseTest {

    private lateinit var db: VehicleDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, VehicleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun seedDefaults_populatesDocumentTypesAndMaintenanceCategories() = runTest {
        VehicleDatabase.seedDefaults(db)

        val docTypes = db.documentDao().observeDocumentTypes().first()
        val categories = db.maintenanceDao().observeCategories().first()

        assertEquals(5, docTypes.size)
        assertTrue(docTypes.any { it.name == "Insurance" && it.isSystemDefault })
        assertTrue(docTypes.any { it.name == "PUCC" && it.isSystemDefault })

        assertEquals(9, categories.size)
        assertTrue(categories.any { it.name == "Engine Oil" && it.isSystemDefault })
        assertTrue(categories.any { it.name == "General Servicing" && it.isSystemDefault })
    }

    @Test
    fun insertAndReadVehicle_persistsCorrectly() = runTest {
        val now = System.currentTimeMillis()
        val id = db.vehicleDao().insertVehicle(
            VehicleEntity(
                nickname = "My Activa",
                category = VehicleCategory.TWO_WHEELER,
                manufacturer = "Honda",
                model = "Activa 6G",
                createdAt = now,
                updatedAt = now
            )
        )

        val loaded = db.vehicleDao().getVehicleById(id)
        assertEquals("My Activa", loaded?.nickname)
        assertEquals(VehicleCategory.TWO_WHEELER, loaded?.category)
        assertEquals(VehiclePhotoSource.NONE, loaded?.photoSource)
    }

    @Test
    fun migrate1To2_preservesVehiclesAndSetsPhotoSource() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "migration_test_1_2.db")
        if (dbFile.exists()) dbFile.delete()

        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `vehicles` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `nickname` TEXT NOT NULL,
                                `category` TEXT NOT NULL,
                                `manufacturer` TEXT,
                                `model` TEXT,
                                `registrationNumber` TEXT,
                                `fuelType` TEXT,
                                `purchaseDateEpochDay` INTEGER,
                                `engineCapacity` TEXT,
                                `currentOdometer` INTEGER,
                                `photoPath` TEXT,
                                `notes` TEXT,
                                `createdAt` INTEGER NOT NULL,
                                `updatedAt` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqlDb = v1Helper.writableDatabase
        sqlDb.execSQL(
            "INSERT INTO vehicles (id, nickname, category, photoPath, createdAt, updatedAt) " +
                "VALUES (1, 'City Car', 'CAR', 'vehicles/car.jpg', 1000, 1000)"
        )
        sqlDb.execSQL(
            "INSERT INTO vehicles (id, nickname, category, photoPath, createdAt, updatedAt) " +
                "VALUES (2, 'Scooter', 'TWO_WHEELER', NULL, 1000, 1000)"
        )

        try {
            VehicleDatabase.MIGRATION_1_2.migrate(sqlDb)
            sqlDb.query("SELECT id, photoSource, photoAttribution FROM vehicles ORDER BY id").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1L, cursor.getLong(0))
                assertEquals("USER_UPLOADED", cursor.getString(1))
                assertTrue(cursor.isNull(2))

                assertTrue(cursor.moveToNext())
                assertEquals(2L, cursor.getLong(0))
                assertEquals("NONE", cursor.getString(1))
                assertTrue(cursor.isNull(2))
            }
        } finally {
            v1Helper.close()
            dbFile.delete()
        }
    }

    @Test
    fun migrate2To3_createsCalendarEventMappingsTable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "migration_test_2_3.db")
        if (dbFile.exists()) dbFile.delete()

        val v2Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqlDb = v2Helper.writableDatabase
        try {
            VehicleDatabase.MIGRATION_2_3.migrate(sqlDb)
            sqlDb.execSQL(
                """
                INSERT INTO calendar_event_mappings (targetType, targetId, calendarId, externalEventId, syncHash, lastSyncedAt)
                VALUES ('DOCUMENT', 10, 1, 999, 'hash1', 123456)
                """.trimIndent()
            )
            sqlDb.query("SELECT targetType, externalEventId FROM calendar_event_mappings").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("DOCUMENT", cursor.getString(0))
                assertEquals(999L, cursor.getLong(1))
            }
        } finally {
            v2Helper.close()
            dbFile.delete()
        }
    }
}
