package com.sahil.vehicletracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.domain.model.VehicleCategory
import com.sahil.vehicletracker.worker.DailyReminderWorker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DailyReminderWorkerTest {

    private lateinit var context: Context
    private lateinit var db: VehicleDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        db = Room.inMemoryDatabaseBuilder(context, VehicleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun doWork_postsNotificationOnceAndDeduplicatesSecondRun() = runTest {
        VehicleDatabase.seedDefaults(db)
        val docTypeId = db.documentDao().observeDocumentTypes().first().first().id
        val vehicleId = db.vehicleDao().insertVehicle(
            VehicleEntity(
                nickname = "Dad's Swift",
                category = VehicleCategory.CAR,
                createdAt = 0L,
                updatedAt = 0L
            )
        )
        db.documentDao().insertDocument(
            VehicleDocumentEntity(
                vehicleId = vehicleId,
                documentTypeId = docTypeId,
                expiryDateEpochDay = LocalDate.now().plusDays(7).toEpochDay(),
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        var postedCount = 0
        val prefs = PreferencesManager(context)

        val worker1 = TestListenableWorkerBuilder<DailyReminderWorker>(context)
            .setWorkerFactory(object : androidx.work.WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: androidx.work.WorkerParameters
                ): ListenableWorker {
                    return DailyReminderWorker(appContext, workerParameters, db, prefs) { _, _, _, _ ->
                        postedCount++
                        true
                    }
                }
            })
            .build()

        val result1 = worker1.doWork()
        assertEquals(ListenableWorker.Result.success(), result1)
        assertEquals(1, postedCount)

        // Run a second time on the same day -> should NOT post duplicate notification
        val worker2 = TestListenableWorkerBuilder<DailyReminderWorker>(context)
            .setWorkerFactory(object : androidx.work.WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: androidx.work.WorkerParameters
                ): ListenableWorker {
                    return DailyReminderWorker(appContext, workerParameters, db, prefs) { _, _, _, _ ->
                        postedCount++
                        true
                    }
                }
            })
            .build()

        val result2 = worker2.doWork()
        assertEquals(ListenableWorker.Result.success(), result2)
        assertEquals(1, postedCount)
    }
}
