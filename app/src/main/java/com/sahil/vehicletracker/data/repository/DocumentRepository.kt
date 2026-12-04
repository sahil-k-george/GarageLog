package com.sahil.vehicletracker.data.repository

import androidx.room.withTransaction
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.AttachmentEntity
import com.sahil.vehicletracker.data.local.db.entities.DocumentTypeEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.files.AttachmentManager
import com.sahil.vehicletracker.data.local.files.CopiedAttachment
import com.sahil.vehicletracker.domain.model.ReminderTargetType
import kotlinx.coroutines.flow.Flow

sealed class DocumentTypeActionResult {
    data class Success(val id: Long) : DocumentTypeActionResult()
    data class Error(val message: String) : DocumentTypeActionResult()
}

class DocumentRepository(
    private val db: VehicleDatabase,
    private val attachmentManager: AttachmentManager,
    private val onDataChanged: () -> Unit = {}
) {
    private val documentDao = db.documentDao()
    private val reminderLogDao = db.reminderLogDao()

    fun observeDocumentTypes(): Flow<List<DocumentTypeEntity>> = documentDao.observeDocumentTypes()

    fun observeAllDocuments(): Flow<List<VehicleDocumentEntity>> = documentDao.observeAllDocuments()

    fun observeDocumentsForVehicle(vehicleId: Long): Flow<List<VehicleDocumentEntity>> =
        documentDao.observeDocumentsForVehicle(vehicleId)

    fun observeDocumentById(id: Long): Flow<VehicleDocumentEntity?> = documentDao.observeDocumentById(id)

    suspend fun getDocumentById(id: Long): VehicleDocumentEntity? = documentDao.getDocumentById(id)

    fun observeAttachmentsForDocument(documentId: Long): Flow<List<AttachmentEntity>> =
        documentDao.observeAttachmentsForDocument(documentId)

    suspend fun getAttachmentsForDocument(documentId: Long): List<AttachmentEntity> =
        documentDao.getAttachmentsForDocument(documentId)

    suspend fun addCustomDocumentType(name: String): DocumentTypeActionResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return DocumentTypeActionResult.Error("Category name cannot be empty.")
        val insertedId = documentDao.insertDocumentType(
            DocumentTypeEntity(
                name = trimmed,
                isSystemDefault = false,
                createdAt = System.currentTimeMillis()
            )
        )
        return if (insertedId == -1L) {
            DocumentTypeActionResult.Error("A document category named \"$trimmed\" already exists.")
        } else {
            DocumentTypeActionResult.Success(insertedId)
        }
    }

    suspend fun deleteDocumentType(type: DocumentTypeEntity): DocumentTypeActionResult {
        if (type.isSystemDefault) {
            return DocumentTypeActionResult.Error("Default document categories cannot be deleted.")
        }
        val usageCount = documentDao.countDocumentsUsingType(type.id)
        if (usageCount > 0) {
            return DocumentTypeActionResult.Error(
                "Cannot delete \"${type.name}\" because $usageCount document(s) use it."
            )
        }
        documentDao.deleteDocumentType(type)
        return DocumentTypeActionResult.Success(type.id)
    }

    suspend fun saveDocument(
        document: VehicleDocumentEntity,
        newAttachments: List<CopiedAttachment>,
        removedAttachments: List<AttachmentEntity>
    ): Long {
        val now = System.currentTimeMillis()
        val isNew = document.id == 0L
        val existingExpiry = if (!isNew) documentDao.getDocumentById(document.id)?.expiryDateEpochDay else null

        val savedId = db.withTransaction {
            val docId = if (isNew) {
                documentDao.insertDocument(document.copy(createdAt = now, updatedAt = now))
            } else {
                documentDao.updateDocument(document.copy(updatedAt = now))
                document.id
            }

            newAttachments.forEach { copied ->
                documentDao.insertAttachment(
                    AttachmentEntity(
                        documentId = docId,
                        maintenanceRecordId = null,
                        relativePath = copied.relativePath,
                        displayName = copied.displayName,
                        mimeType = copied.mimeType,
                        sizeBytes = copied.sizeBytes,
                        createdAt = now
                    )
                )
            }

            removedAttachments.forEach { removed ->
                documentDao.deleteAttachment(removed)
            }

            if (existingExpiry != null && existingExpiry != document.expiryDateEpochDay) {
                reminderLogDao.clearLogsForTarget(ReminderTargetType.DOCUMENT, docId)
            }

            docId
        }

        if (removedAttachments.isNotEmpty()) {
            attachmentManager.deleteFiles(removedAttachments.map { it.relativePath })
        }
        onDataChanged()

        return savedId
    }

    suspend fun deleteDocument(document: VehicleDocumentEntity) {
        val attachments = documentDao.getAttachmentsForDocument(document.id)
        db.withTransaction {
            documentDao.deleteDocument(document)
            reminderLogDao.clearLogsForTarget(ReminderTargetType.DOCUMENT, document.id)
        }
        if (attachments.isNotEmpty()) {
            attachmentManager.deleteFiles(attachments.map { it.relativePath })
        }
    }
}
