package com.sahil.vehicletracker.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sahil.vehicletracker.data.local.db.entities.AttachmentEntity
import com.sahil.vehicletracker.data.local.db.entities.DocumentTypeEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT * FROM document_types ORDER BY isSystemDefault DESC, name ASC")
    fun observeDocumentTypes(): Flow<List<DocumentTypeEntity>>

    @Query("SELECT * FROM document_types ORDER BY id ASC")
    suspend fun getAllDocumentTypes(): List<DocumentTypeEntity>

    @Query("SELECT * FROM document_types WHERE id = :id")
    suspend fun getDocumentTypeById(id: Long): DocumentTypeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDocumentType(type: DocumentTypeEntity): Long

    @Update
    suspend fun updateDocumentType(type: DocumentTypeEntity)

    @Delete
    suspend fun deleteDocumentType(type: DocumentTypeEntity)

    @Query("SELECT COUNT(*) FROM vehicle_documents WHERE documentTypeId = :typeId")
    suspend fun countDocumentsUsingType(typeId: Long): Int

    @Query("SELECT * FROM vehicle_documents ORDER BY expiryDateEpochDay ASC")
    fun observeAllDocuments(): Flow<List<VehicleDocumentEntity>>

    @Query("SELECT * FROM vehicle_documents ORDER BY expiryDateEpochDay ASC")
    suspend fun getAllDocuments(): List<VehicleDocumentEntity>

    @Query("SELECT * FROM vehicle_documents WHERE vehicleId = :vehicleId ORDER BY expiryDateEpochDay ASC")
    fun observeDocumentsForVehicle(vehicleId: Long): Flow<List<VehicleDocumentEntity>>

    @Query("SELECT * FROM vehicle_documents WHERE id = :id")
    fun observeDocumentById(id: Long): Flow<VehicleDocumentEntity?>

    @Query("SELECT * FROM vehicle_documents WHERE id = :id")
    suspend fun getDocumentById(id: Long): VehicleDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDocument(document: VehicleDocumentEntity): Long

    @Update
    suspend fun updateDocument(document: VehicleDocumentEntity)

    @Delete
    suspend fun deleteDocument(document: VehicleDocumentEntity)

    @Query("SELECT * FROM attachments WHERE documentId = :documentId ORDER BY createdAt ASC")
    fun observeAttachmentsForDocument(documentId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE documentId = :documentId")
    suspend fun getAttachmentsForDocument(documentId: Long): List<AttachmentEntity>

    @Query("SELECT * FROM attachments ORDER BY id ASC")
    suspend fun getAllAttachments(): List<AttachmentEntity>

    @Query(
        """
        SELECT a.* FROM attachments a
        INNER JOIN vehicle_documents d ON a.documentId = d.id
        WHERE d.vehicleId = :vehicleId
        """
    )
    suspend fun getDocumentAttachmentsForVehicle(vehicleId: Long): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAttachment(attachment: AttachmentEntity): Long

    @Delete
    suspend fun deleteAttachment(attachment: AttachmentEntity)
}
