package com.sahil.vehicletracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.local.files.AttachmentManager
import com.sahil.vehicletracker.data.local.files.CopiedAttachment
import com.sahil.vehicletracker.data.repository.DocumentRepository
import com.sahil.vehicletracker.data.repository.DocumentTypeActionResult
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.model.VehicleCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DocumentRepositoryTest {

    private lateinit var db: VehicleDatabase
    private lateinit var vehicleRepo: VehicleRepository
    private lateinit var docRepo: DocumentRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, VehicleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val attachmentManager = AttachmentManager(context)
        vehicleRepo = VehicleRepository(db, attachmentManager)
        docRepo = DocumentRepository(db, attachmentManager)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun customDocumentType_protectsInUseTypesFromDeletion() = runTest {
        VehicleDatabase.seedDefaults(db)
        val addRes = docRepo.addCustomDocumentType("Extended Warranty")
        assertTrue(addRes is DocumentTypeActionResult.Success)
        val typeId = (addRes as DocumentTypeActionResult.Success).id

        val vehicleId = vehicleRepo.saveVehicle(
            VehicleEntity(nickname = "Car", category = VehicleCategory.CAR, createdAt = 0L, updatedAt = 0L)
        )

        docRepo.saveDocument(
            document = VehicleDocumentEntity(
                vehicleId = vehicleId,
                documentTypeId = typeId,
                expiryDateEpochDay = LocalDate.now().plusYears(1).toEpochDay(),
                createdAt = 0L,
                updatedAt = 0L
            ),
            newAttachments = listOf(
                CopiedAttachment(
                    relativePath = "documents/test.pdf",
                    displayName = "warranty.pdf",
                    mimeType = "application/pdf",
                    sizeBytes = 1024L
                )
            ),
            removedAttachments = emptyList()
        )

        val customType = docRepo.observeDocumentTypes().first().first { it.id == typeId }
        val deleteRes = docRepo.deleteDocumentType(customType)
        assertTrue(deleteRes is DocumentTypeActionResult.Error)
    }

    @Test
    fun saveAndDeleteDocument_persistsAndCleansAttachments() = runTest {
        VehicleDatabase.seedDefaults(db)
        val typeId = docRepo.observeDocumentTypes().first().first().id
        val vehicleId = vehicleRepo.saveVehicle(
            VehicleEntity(nickname = "Bike", category = VehicleCategory.TWO_WHEELER, createdAt = 0L, updatedAt = 0L)
        )

        val docId = docRepo.saveDocument(
            document = VehicleDocumentEntity(
                vehicleId = vehicleId,
                documentTypeId = typeId,
                documentNumber = "POL-12345",
                expiryDateEpochDay = LocalDate.now().plusDays(20).toEpochDay(),
                createdAt = 0L,
                updatedAt = 0L
            ),
            newAttachments = listOf(
                CopiedAttachment(
                    relativePath = "documents/policy.pdf",
                    displayName = "policy.pdf",
                    mimeType = "application/pdf",
                    sizeBytes = 2048L
                )
            ),
            removedAttachments = emptyList()
        )

        val attachments = docRepo.getAttachmentsForDocument(docId)
        assertEquals(1, attachments.size)
        assertEquals("policy.pdf", attachments.first().displayName)

        val savedDoc = docRepo.getDocumentById(docId)!!
        docRepo.deleteDocument(savedDoc)
        assertEquals(0, docRepo.getAttachmentsForDocument(docId).size)
    }
}
