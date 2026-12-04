package com.sahil.vehicletracker.data.local.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "document_types",
    indices = [Index(value = ["name"], unique = true)]
)
data class DocumentTypeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val isSystemDefault: Boolean = false,
    val createdAt: Long
)

@Entity(
    tableName = "vehicle_documents",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = DocumentTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentTypeId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["vehicleId"]),
        Index(value = ["documentTypeId"]),
        Index(value = ["expiryDateEpochDay"])
    ]
)
data class VehicleDocumentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleId: Long,
    val documentTypeId: Long,
    val customTitle: String? = null,
    val documentNumber: String? = null,
    val issueDateEpochDay: Long? = null,
    val expiryDateEpochDay: Long,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = VehicleDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MaintenanceRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["maintenanceRecordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["documentId"]),
        Index(value = ["maintenanceRecordId"])
    ]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val documentId: Long? = null,
    val maintenanceRecordId: Long? = null,
    val relativePath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val createdAt: Long
)
