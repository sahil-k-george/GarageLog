package com.sahil.vehicletracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sahil.vehicletracker.data.backup.BackupInspectResult
import com.sahil.vehicletracker.data.backup.BackupManager
import com.sahil.vehicletracker.data.backup.BackupOperationResult
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.AttachmentEntity
import com.sahil.vehicletracker.data.local.db.entities.DocumentTypeEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.domain.model.VehicleCategory
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(AndroidJUnit4::class)
class BackupManagerTest {

    private lateinit var context: Context
    private lateinit var db: VehicleDatabase
    private lateinit var prefs: PreferencesManager
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VehicleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesManager(context)
        backupManager = BackupManager(context, db, prefs) {}
    }

    @After
    fun teardown() {
        db.close()
        File(context.filesDir, "attachments").deleteRecursively()
        File(context.cacheDir, "backup_staging").deleteRecursively()
    }

    private suspend fun seedSampleDataWithAttachment() {
        val now = System.currentTimeMillis()
        val vehicleId = db.vehicleDao().insertVehicle(
            VehicleEntity(
                nickname = "Family SUV",
                category = VehicleCategory.CAR,
                manufacturer = "Tata",
                model = "Harrier",
                registrationNumber = "MH12XY9999",
                createdAt = now,
                updatedAt = now
            )
        )
        val docTypeId = db.documentDao().insertDocumentType(
            DocumentTypeEntity(name = "Insurance", isSystemDefault = true, createdAt = now)
        )
        val docId = db.documentDao().insertDocument(
            VehicleDocumentEntity(
                vehicleId = vehicleId,
                documentTypeId = docTypeId,
                expiryDateEpochDay = 21000L,
                createdAt = now,
                updatedAt = now
            )
        )
        val relPath = "documents/sample_policy.pdf"
        val file = File(File(context.filesDir, "attachments"), relPath).apply {
            parentFile?.mkdirs()
            writeText("PDF-DUMMY-CONTENT")
        }
        db.documentDao().insertAttachment(
            AttachmentEntity(
                documentId = docId,
                relativePath = relPath,
                displayName = "sample_policy.pdf",
                mimeType = "application/pdf",
                sizeBytes = file.length(),
                createdAt = now
            )
        )
    }

    @Test
    fun unencryptedBackupAndRestore_roundTripsDatabaseAndAttachments() = runTest {
        seedSampleDataWithAttachment()

        val baos = ByteArrayOutputStream()
        val backupRes = backupManager.createBackupToStream(baos, password = null)
        assertTrue(backupRes is BackupOperationResult.Success)

        // Wipe DB and attachments to simulate clean device
        db.clearAllTables()
        File(context.filesDir, "attachments").deleteRecursively()
        assertEquals(0, db.vehicleDao().getAllVehicles().size)

        val inspectRes = backupManager.inspectBackupFromStream(ByteArrayInputStream(baos.toByteArray()))
        assertTrue(inspectRes is BackupInspectResult.Ready)
        val ready = inspectRes as BackupInspectResult.Ready
        assertEquals(1, ready.summary.vehicleCount)
        assertEquals(1, ready.summary.attachmentCount)

        val restoreRes = backupManager.restoreFromStaged(ready.stagedDir)
        assertTrue(restoreRes is BackupOperationResult.Success)

        val restoredVehicles = db.vehicleDao().getAllVehicles()
        assertEquals(1, restoredVehicles.size)
        assertEquals("Family SUV", restoredVehicles.first().nickname)
        val restoredAttachment = File(File(context.filesDir, "attachments"), "documents/sample_policy.pdf")
        assertTrue(restoredAttachment.exists())
        assertEquals("PDF-DUMMY-CONTENT", restoredAttachment.readText())
    }

    @Test
    fun encryptedBackup_rejectsWrongPasswordAndRestoresWithCorrectPassword() = runTest {
        seedSampleDataWithAttachment()

        val baos = ByteArrayOutputStream()
        val backupRes = backupManager.createBackupToStream(baos, password = "MyStrongPassword123".toCharArray())
        assertTrue(backupRes is BackupOperationResult.Success)
        val archiveBytes = baos.toByteArray()

        val inspectRes = backupManager.inspectBackupFromStream(ByteArrayInputStream(archiveBytes))
        assertTrue(inspectRes is BackupInspectResult.PasswordRequired)

        val wrongRes = backupManager.decryptAndInspectFromStream(
            ByteArrayInputStream(archiveBytes),
            "WrongPassword".toCharArray()
        )
        assertTrue(wrongRes is BackupInspectResult.Error)
        assertTrue((wrongRes as BackupInspectResult.Error).message.contains("Incorrect password"))

        val rightRes = backupManager.decryptAndInspectFromStream(
            ByteArrayInputStream(archiveBytes),
            "MyStrongPassword123".toCharArray()
        )
        assertTrue(rightRes is BackupInspectResult.Ready)
        val restoreRes = backupManager.restoreFromStaged((rightRes as BackupInspectResult.Ready).stagedDir)
        assertTrue(restoreRes is BackupOperationResult.Success)
        assertEquals(1, db.vehicleDao().getAllVehicles().size)
    }

    @Test
    fun corruptedArchive_failsValidationWithoutTouchingDatabase() = runTest {
        seedSampleDataWithAttachment()
        val garbage = "not-a-valid-zip-archive".toByteArray()
        val inspectRes = backupManager.inspectBackupFromStream(ByteArrayInputStream(garbage))
        assertTrue(inspectRes is BackupInspectResult.Error)
        assertEquals(1, db.vehicleDao().getAllVehicles().size)
    }
}
