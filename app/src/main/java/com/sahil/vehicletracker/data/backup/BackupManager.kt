package com.sahil.vehicletracker.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.sahil.vehicletracker.BuildConfig
import com.sahil.vehicletracker.data.local.datastore.AppPreferences
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.VehicleDatabase
import com.sahil.vehicletracker.data.local.db.entities.AttachmentEntity
import com.sahil.vehicletracker.data.local.db.entities.DocumentTypeEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceCategoryEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceRecordEntity
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceScheduleEntity
import com.sahil.vehicletracker.data.local.db.entities.OdometerReadingEntity
import com.sahil.vehicletracker.data.local.db.entities.ReminderLogEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleDocumentEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.domain.model.FuelType
import com.sahil.vehicletracker.domain.model.OdometerSource
import com.sahil.vehicletracker.domain.model.ReminderTargetType
import com.sahil.vehicletracker.domain.model.ScheduleType
import com.sahil.vehicletracker.domain.model.VehicleCategory
import com.sahil.vehicletracker.domain.model.VehiclePhotoSource
import com.sahil.vehicletracker.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException

class BackupManager(
    private val context: Context,
    private val db: VehicleDatabase,
    private val preferencesManager: PreferencesManager,
    private val onDataRestored: () -> Unit
) {

    companion object {
        const val FORMAT_VERSION = 1
        const val CURRENT_DB_VERSION = 3
        private const val MANIFEST_ENTRY = "manifest.json"
        private const val DATA_ENTRY = "data.json"
        private const val ENCRYPTED_PAYLOAD_ENTRY = "payload.enc"
        private const val ATTACHMENTS_PREFIX = "attachments/"
        private const val ATTACHMENTS_DIR_NAME = "attachments"
    }

    private fun attachmentsRoot(): File = File(context.filesDir, ATTACHMENTS_DIR_NAME).apply { mkdirs() }

    private fun stagingRoot(): File = File(context.cacheDir, "backup_staging").apply { mkdirs() }

    suspend fun createBackupToUri(uri: Uri, password: CharArray? = null): BackupOperationResult =
        withContext(Dispatchers.IO) {
            try {
                val out = context.contentResolver.openOutputStream(uri)
                    ?: return@withContext BackupOperationResult.Error("Unable to open destination file.")
                out.use { createBackupToStream(it, password) }
            } catch (e: Exception) {
                BackupOperationResult.Error("Backup failed: ${e.localizedMessage ?: "Unknown error"}")
            }
        }

    suspend fun createBackupToStream(
        outputStream: OutputStream,
        password: CharArray? = null
    ): BackupOperationResult = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val vehicles = db.vehicleDao().getAllVehicles()
            val docTypes = db.documentDao().getAllDocumentTypes()
            val documents = db.documentDao().getAllDocuments()
            val attachments = db.documentDao().getAllAttachments()
            val categories = db.maintenanceDao().getAllCategories()
            val schedules = db.maintenanceDao().getAllSchedules()
            val records = db.maintenanceDao().getAllRecords()
            val odometerReadings = db.odometerDao().getAllReadings()
            val reminderLogs = db.reminderLogDao().getAllLogs()
            val prefs = preferencesManager.preferencesFlow.first()

            val dataJson = serializeData(
                vehicles = vehicles,
                docTypes = docTypes,
                documents = documents,
                attachments = attachments,
                categories = categories,
                schedules = schedules,
                records = records,
                odometerReadings = odometerReadings,
                reminderLogs = reminderLogs,
                prefs = prefs
            )
            val dataBytes = dataJson.toString().toByteArray(Charsets.UTF_8)
            val dataSha256 = BackupCrypto.sha256Hex(dataBytes)

            val attachmentFiles = collectReferencedAttachmentFiles(vehicles, attachments)
            val attachmentInventory = JSONArray()
            val innerZipBytes = ByteArrayOutputStream().use { baos ->
                ZipOutputStream(baos).use { zos ->
                    for ((relPath, file) in attachmentFiles) {
                        val fileBytes = file.readBytes()
                        attachmentInventory.put(
                            JSONObject().apply {
                                put("relativePath", relPath)
                                put("sizeBytes", fileBytes.size.toLong())
                                put("sha256", BackupCrypto.sha256Hex(fileBytes))
                            }
                        )
                        zos.putNextEntry(ZipEntry("$ATTACHMENTS_PREFIX$relPath"))
                        zos.write(fileBytes)
                        zos.closeEntry()
                    }

                    val innerManifest = buildManifestJson(
                        createdAt = now,
                        encrypted = false,
                        vehicleCount = vehicles.size,
                        documentCount = documents.size,
                        scheduleCount = schedules.size,
                        recordCount = records.size,
                        odometerCount = odometerReadings.size,
                        attachmentCount = attachmentFiles.size,
                        dataSha256 = dataSha256,
                        attachmentInventory = attachmentInventory
                    )

                    zos.putNextEntry(ZipEntry(DATA_ENTRY))
                    zos.write(dataBytes)
                    zos.closeEntry()

                    zos.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                    zos.write(innerManifest.toString().toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                baos.toByteArray()
            }

            if (password != null && password.isNotEmpty()) {
                val encrypted = BackupCrypto.encrypt(innerZipBytes, password)
                val outerManifest = buildManifestJson(
                    createdAt = now,
                    encrypted = true,
                    vehicleCount = vehicles.size,
                    documentCount = documents.size,
                    scheduleCount = schedules.size,
                    recordCount = records.size,
                    odometerCount = odometerReadings.size,
                    attachmentCount = attachmentFiles.size,
                    dataSha256 = dataSha256,
                    attachmentInventory = JSONArray(),
                    encryptionMeta = JSONObject().apply {
                        put("kdf", encrypted.kdf)
                        put("iterations", encrypted.iterations)
                        put("cipher", encrypted.cipher)
                        put("saltBase64", encrypted.saltBase64)
                        put("ivBase64", encrypted.ivBase64)
                    }
                )
                ZipOutputStream(outputStream).use { zos ->
                    zos.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                    zos.write(outerManifest.toString().toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    zos.putNextEntry(ZipEntry(ENCRYPTED_PAYLOAD_ENTRY))
                    zos.write(encrypted.cipherText)
                    zos.closeEntry()
                }
            } else {
                outputStream.write(innerZipBytes)
            }
            outputStream.flush()

            preferencesManager.setLastBackupTimestamp(now)

            BackupOperationResult.Success(
                BackupSummary(
                    formatVersion = FORMAT_VERSION,
                    appVersionName = BuildConfig.VERSION_NAME,
                    databaseVersion = CURRENT_DB_VERSION,
                    createdAtEpochMillis = now,
                    vehicleCount = vehicles.size,
                    documentCount = documents.size,
                    scheduleCount = schedules.size,
                    recordCount = records.size,
                    odometerCount = odometerReadings.size,
                    attachmentCount = attachmentFiles.size,
                    isEncrypted = password != null && password.isNotEmpty()
                )
            )
        } catch (e: Exception) {
            BackupOperationResult.Error("Backup failed: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun inspectBackupFromUri(uri: Uri): BackupInspectResult = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext BackupInspectResult.Error("Unable to open selected backup file.")
            input.use { inspectBackupFromStream(it) }
        } catch (e: Exception) {
            BackupInspectResult.Error("Invalid backup archive: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun inspectBackupFromStream(inputStream: InputStream): BackupInspectResult =
        withContext(Dispatchers.IO) {
            val stageDir = File(stagingRoot(), UUID.randomUUID().toString()).apply { mkdirs() }
            try {
                extractZipSafely(inputStream, stageDir)
                val manifestFile = File(stageDir, MANIFEST_ENTRY)
                if (!manifestFile.exists()) {
                    stageDir.deleteRecursively()
                    return@withContext BackupInspectResult.Error("Missing backup manifest.")
                }

                val manifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
                val formatVersion = manifest.optInt("formatVersion", -1)
                val dbVersion = manifest.optInt("databaseVersion", -1)
                if (formatVersion != FORMAT_VERSION) {
                    stageDir.deleteRecursively()
                    return@withContext BackupInspectResult.Error("Unsupported backup format version ($formatVersion).")
                }
                if (dbVersion < 1 || dbVersion > CURRENT_DB_VERSION) {
                    stageDir.deleteRecursively()
                    return@withContext BackupInspectResult.Error("Unsupported database schema version ($dbVersion).")
                }

                val summary = parseSummary(manifest)
                if (summary.isEncrypted) {
                    val payloadFile = File(stageDir, ENCRYPTED_PAYLOAD_ENTRY)
                    if (!payloadFile.exists()) {
                        stageDir.deleteRecursively()
                        return@withContext BackupInspectResult.Error("Encrypted backup payload is missing.")
                    }
                    stageDir.deleteRecursively()
                    return@withContext BackupInspectResult.PasswordRequired(summary)
                }

                val integrityError = validateUnencryptedStage(stageDir, manifest)
                if (integrityError != null) {
                    stageDir.deleteRecursively()
                    return@withContext BackupInspectResult.Error(integrityError)
                }

                BackupInspectResult.Ready(summary = summary, stagedDir = stageDir)
            } catch (e: Exception) {
                stageDir.deleteRecursively()
                BackupInspectResult.Error("Corrupted or invalid backup file.")
            }
        }

    suspend fun decryptAndInspectFromUri(uri: Uri, password: CharArray): BackupInspectResult =
        withContext(Dispatchers.IO) {
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: return@withContext BackupInspectResult.Error("Unable to open selected backup file.")
                input.use { decryptAndInspectFromStream(it, password) }
            } catch (e: Exception) {
                BackupInspectResult.Error("Failed to read encrypted backup.")
            }
        }

    suspend fun decryptAndInspectFromStream(
        inputStream: InputStream,
        password: CharArray
    ): BackupInspectResult = withContext(Dispatchers.IO) {
        val outerDir = File(stagingRoot(), UUID.randomUUID().toString()).apply { mkdirs() }
        val innerDir = File(stagingRoot(), UUID.randomUUID().toString()).apply { mkdirs() }
        try {
            extractZipSafely(inputStream, outerDir)
            val manifestFile = File(outerDir, MANIFEST_ENTRY)
            val payloadFile = File(outerDir, ENCRYPTED_PAYLOAD_ENTRY)
            if (!manifestFile.exists() || !payloadFile.exists()) {
                return@withContext BackupInspectResult.Error("Invalid encrypted backup structure.")
            }

            val outerManifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
            val enc = outerManifest.optJSONObject("encryption")
                ?: return@withContext BackupInspectResult.Error("Missing encryption metadata.")

            val plainZipBytes = try {
                BackupCrypto.decrypt(
                    cipherText = payloadFile.readBytes(),
                    password = password,
                    saltBase64 = enc.getString("saltBase64"),
                    ivBase64 = enc.getString("ivBase64"),
                    iterations = enc.optInt("iterations", BackupCrypto.DEFAULT_ITERATIONS)
                )
            } catch (_: AEADBadTagException) {
                innerDir.deleteRecursively()
                return@withContext BackupInspectResult.Error("Incorrect password or corrupted encrypted backup.")
            }

            ByteArrayInputStream(plainZipBytes).use { extractZipSafely(it, innerDir) }
            val innerManifestFile = File(innerDir, MANIFEST_ENTRY)
            if (!innerManifestFile.exists()) {
                innerDir.deleteRecursively()
                return@withContext BackupInspectResult.Error("Decrypted archive is missing manifest.")
            }

            val innerManifest = JSONObject(innerManifestFile.readText(Charsets.UTF_8))
            val integrityError = validateUnencryptedStage(innerDir, innerManifest)
            if (integrityError != null) {
                innerDir.deleteRecursively()
                return@withContext BackupInspectResult.Error(integrityError)
            }

            BackupInspectResult.Ready(
                summary = parseSummary(outerManifest),
                stagedDir = innerDir
            )
        } catch (_: Exception) {
            innerDir.deleteRecursively()
            BackupInspectResult.Error("Failed to decrypt or validate backup.")
        } finally {
            outerDir.deleteRecursively()
        }
    }

    suspend fun restoreFromStaged(stagedDir: File): BackupOperationResult = withContext(Dispatchers.IO) {
        val rollbackAttachmentsDir = File(context.cacheDir, "rollback_attachments_${UUID.randomUUID()}")
        try {
            val manifest = JSONObject(File(stagedDir, MANIFEST_ENTRY).readText(Charsets.UTF_8))
            val dataJson = JSONObject(File(stagedDir, DATA_ENTRY).readText(Charsets.UTF_8))

            val vehicles = parseVehicles(dataJson.getJSONArray("vehicles"))
            val docTypes = parseDocTypes(dataJson.getJSONArray("documentTypes"))
            val documents = parseDocuments(dataJson.getJSONArray("documents"))
            val attachments = parseAttachments(dataJson.getJSONArray("attachments"))
            val categories = parseCategories(dataJson.getJSONArray("maintenanceCategories"))
            val schedules = parseSchedules(dataJson.getJSONArray("maintenanceSchedules"))
            val records = parseRecords(dataJson.getJSONArray("maintenanceRecords"))
            val readings = parseOdometerReadings(dataJson.getJSONArray("odometerReadings"))
            val reminderLogs = parseReminderLogs(dataJson.optJSONArray("reminderLogs") ?: JSONArray())
            val prefs = parsePreferences(dataJson.optJSONObject("preferences"))

            val liveAttachments = attachmentsRoot()
            if (liveAttachments.exists()) {
                liveAttachments.copyRecursively(rollbackAttachmentsDir, overwrite = true)
            }

            db.withTransaction {
                db.clearAllTables()
                docTypes.forEach { db.documentDao().insertDocumentType(it) }
                categories.forEach { db.maintenanceDao().insertCategory(it) }
                vehicles.forEach { db.vehicleDao().insertVehicle(it) }
                documents.forEach { db.documentDao().insertDocument(it) }
                records.forEach { db.maintenanceDao().insertRecord(it) }
                schedules.forEach { db.maintenanceDao().insertSchedule(it) }
                attachments.forEach { db.documentDao().insertAttachment(it) }
                readings.forEach { db.odometerDao().insertReading(it) }
                reminderLogs.forEach { db.reminderLogDao().insertLog(it) }
            }

            // Swap attachment files after DB transaction succeeds
            liveAttachments.deleteRecursively()
            liveAttachments.mkdirs()
            val stagedAttachments = File(stagedDir, ATTACHMENTS_DIR_NAME)
            if (stagedAttachments.exists()) {
                stagedAttachments.copyRecursively(liveAttachments, overwrite = true)
            }

            if (prefs != null) {
                preferencesManager.restorePreferences(prefs)
            }

            rollbackAttachmentsDir.deleteRecursively()
            stagedDir.deleteRecursively()
            onDataRestored()

            BackupOperationResult.Success(parseSummary(manifest))
        } catch (e: Exception) {
            // Preserve previous attachments on failure
            if (rollbackAttachmentsDir.exists()) {
                val live = attachmentsRoot()
                live.deleteRecursively()
                rollbackAttachmentsDir.copyRecursively(live, overwrite = true)
                rollbackAttachmentsDir.deleteRecursively()
            }
            stagedDir.deleteRecursively()
            BackupOperationResult.Error("Restore failed; previous data was preserved. (${e.localizedMessage ?: "Error"})")
        }
    }

    fun discardStaged(stagedDir: File) {
        stagedDir.deleteRecursively()
    }

    private fun validateUnencryptedStage(stageDir: File, manifest: JSONObject): String? {
        val dataFile = File(stageDir, DATA_ENTRY)
        if (!dataFile.exists()) return "Backup data payload is missing."
        val expectedDataHash = manifest.optString("dataSha256", "")
        if (expectedDataHash.isNotBlank()) {
            val actualHash = BackupCrypto.sha256Hex(dataFile.readBytes())
            if (!actualHash.equals(expectedDataHash, ignoreCase = true)) {
                return "Backup data integrity check failed (file may be corrupted)."
            }
        }
        val inventory = manifest.optJSONArray("attachments") ?: JSONArray()
        for (i in 0 until inventory.length()) {
            val item = inventory.getJSONObject(i)
            val relPath = item.getString("relativePath")
            val expectedSha = item.optString("sha256", "")
            val file = File(File(stageDir, ATTACHMENTS_DIR_NAME), relPath)
            if (!file.exists()) {
                return "Missing attachment in backup: $relPath"
            }
            if (expectedSha.isNotBlank() && !BackupCrypto.sha256Hex(file.readBytes()).equals(expectedSha, ignoreCase = true)) {
                return "Attachment integrity check failed: $relPath"
            }
        }
        return null
    }

    private fun extractZipSafely(inputStream: InputStream, targetDir: File) {
        val canonicalTarget = targetDir.canonicalPath
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val outFile = File(targetDir, entry.name)
                    val canonicalOut = outFile.canonicalPath
                    if (!canonicalOut.startsWith(canonicalTarget + File.separator)) {
                        throw SecurityException("Invalid ZIP entry path: ${entry.name}")
                    }
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().use { out -> zis.copyTo(out) }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    private fun collectReferencedAttachmentFiles(
        vehicles: List<VehicleEntity>,
        attachments: List<AttachmentEntity>
    ): Map<String, File> {
        val root = attachmentsRoot()
        val result = linkedMapOf<String, File>()
        vehicles.mapNotNull { it.photoPath }.forEach { rel ->
            val file = File(root, rel)
            if (file.exists() && file.canRead()) result[rel] = file
        }
        attachments.map { it.relativePath }.forEach { rel ->
            val file = File(root, rel)
            if (file.exists() && file.canRead()) result[rel] = file
        }
        return result
    }

    private fun buildManifestJson(
        createdAt: Long,
        encrypted: Boolean,
        vehicleCount: Int,
        documentCount: Int,
        scheduleCount: Int,
        recordCount: Int,
        odometerCount: Int,
        attachmentCount: Int,
        dataSha256: String,
        attachmentInventory: JSONArray,
        encryptionMeta: JSONObject? = null
    ): JSONObject {
        return JSONObject().apply {
            put("formatVersion", FORMAT_VERSION)
            put("appVersionName", BuildConfig.VERSION_NAME)
            put("appVersionCode", BuildConfig.VERSION_CODE)
            put("databaseVersion", CURRENT_DB_VERSION)
            put("createdAtEpochMillis", createdAt)
            put("encrypted", encrypted)
            put("dataSha256", dataSha256)
            put("counts", JSONObject().apply {
                put("vehicles", vehicleCount)
                put("documents", documentCount)
                put("schedules", scheduleCount)
                put("records", recordCount)
                put("odometerReadings", odometerCount)
                put("attachments", attachmentCount)
            })
            put("attachments", attachmentInventory)
            if (encryptionMeta != null) put("encryption", encryptionMeta)
        }
    }

    private fun parseSummary(manifest: JSONObject): BackupSummary {
        val counts = manifest.optJSONObject("counts") ?: JSONObject()
        return BackupSummary(
            formatVersion = manifest.optInt("formatVersion", FORMAT_VERSION),
            appVersionName = manifest.optString("appVersionName", "Unknown"),
            databaseVersion = manifest.optInt("databaseVersion", 1),
            createdAtEpochMillis = manifest.optLong("createdAtEpochMillis", 0L),
            vehicleCount = counts.optInt("vehicles", 0),
            documentCount = counts.optInt("documents", 0),
            scheduleCount = counts.optInt("schedules", 0),
            recordCount = counts.optInt("records", 0),
            odometerCount = counts.optInt("odometerReadings", 0),
            attachmentCount = counts.optInt("attachments", 0),
            isEncrypted = manifest.optBoolean("encrypted", false)
        )
    }

    private fun serializeData(
        vehicles: List<VehicleEntity>,
        docTypes: List<DocumentTypeEntity>,
        documents: List<VehicleDocumentEntity>,
        attachments: List<AttachmentEntity>,
        categories: List<MaintenanceCategoryEntity>,
        schedules: List<MaintenanceScheduleEntity>,
        records: List<MaintenanceRecordEntity>,
        odometerReadings: List<OdometerReadingEntity>,
        reminderLogs: List<ReminderLogEntity>,
        prefs: AppPreferences
    ): JSONObject {
        return JSONObject().apply {
            put("vehicles", JSONArray().apply {
                vehicles.forEach { v ->
                    put(JSONObject().apply {
                        put("id", v.id)
                        put("nickname", v.nickname)
                        put("category", v.category.name)
                        putOpt("manufacturer", v.manufacturer)
                        putOpt("model", v.model)
                        putOpt("registrationNumber", v.registrationNumber)
                        putOpt("fuelType", v.fuelType?.name)
                        putOpt("purchaseDateEpochDay", v.purchaseDateEpochDay)
                        putOpt("engineCapacity", v.engineCapacity)
                        putOpt("currentOdometer", v.currentOdometer)
                        putOpt("photoPath", v.photoPath)
                        put("photoSource", v.photoSource.name)
                        putOpt("photoAttribution", v.photoAttribution)
                        putOpt("notes", v.notes)
                        put("createdAt", v.createdAt)
                        put("updatedAt", v.updatedAt)
                    })
                }
            })
            put("documentTypes", JSONArray().apply {
                docTypes.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("name", t.name)
                        put("isSystemDefault", t.isSystemDefault)
                        put("createdAt", t.createdAt)
                    })
                }
            })
            put("documents", JSONArray().apply {
                documents.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("vehicleId", d.vehicleId)
                        put("documentTypeId", d.documentTypeId)
                        putOpt("customTitle", d.customTitle)
                        putOpt("documentNumber", d.documentNumber)
                        putOpt("issueDateEpochDay", d.issueDateEpochDay)
                        put("expiryDateEpochDay", d.expiryDateEpochDay)
                        putOpt("notes", d.notes)
                        put("createdAt", d.createdAt)
                        put("updatedAt", d.updatedAt)
                    })
                }
            })
            put("attachments", JSONArray().apply {
                attachments.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        putOpt("documentId", a.documentId)
                        putOpt("maintenanceRecordId", a.maintenanceRecordId)
                        put("relativePath", a.relativePath)
                        put("displayName", a.displayName)
                        put("mimeType", a.mimeType)
                        put("sizeBytes", a.sizeBytes)
                        put("createdAt", a.createdAt)
                    })
                }
            })
            put("maintenanceCategories", JSONArray().apply {
                categories.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("isSystemDefault", c.isSystemDefault)
                        put("createdAt", c.createdAt)
                    })
                }
            })
            put("maintenanceSchedules", JSONArray().apply {
                schedules.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("vehicleId", s.vehicleId)
                        put("categoryId", s.categoryId)
                        put("scheduleType", s.scheduleType.name)
                        putOpt("intervalMonths", s.intervalMonths)
                        putOpt("intervalDays", s.intervalDays)
                        putOpt("intervalDistance", s.intervalDistance)
                        putOpt("lastCompletedDateEpochDay", s.lastCompletedDateEpochDay)
                        putOpt("lastCompletedOdometer", s.lastCompletedOdometer)
                        putOpt("nextDueDateEpochDay", s.nextDueDateEpochDay)
                        putOpt("nextDueOdometer", s.nextDueOdometer)
                        put("isEnabled", s.isEnabled)
                        put("createdAt", s.createdAt)
                        put("updatedAt", s.updatedAt)
                    })
                }
            })
            put("maintenanceRecords", JSONArray().apply {
                records.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("vehicleId", r.vehicleId)
                        put("categoryId", r.categoryId)
                        put("completionDateEpochDay", r.completionDateEpochDay)
                        putOpt("odometerAtService", r.odometerAtService)
                        putOpt("cost", r.cost)
                        putOpt("workshopName", r.workshopName)
                        putOpt("partsReplaced", r.partsReplaced)
                        putOpt("notes", r.notes)
                        put("createdAt", r.createdAt)
                        put("updatedAt", r.updatedAt)
                    })
                }
            })
            put("odometerReadings", JSONArray().apply {
                odometerReadings.forEach { o ->
                    put(JSONObject().apply {
                        put("id", o.id)
                        put("vehicleId", o.vehicleId)
                        put("reading", o.reading)
                        put("recordedDateEpochDay", o.recordedDateEpochDay)
                        put("source", o.source.name)
                        putOpt("notes", o.notes)
                        put("createdAt", o.createdAt)
                    })
                }
            })
            put("reminderLogs", JSONArray().apply {
                reminderLogs.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("targetType", l.targetType.name)
                        put("targetId", l.targetId)
                        put("triggerKey", l.triggerKey)
                        put("sentAt", l.sentAt)
                    })
                }
            })
            put("preferences", JSONObject().apply {
                put("themeMode", prefs.themeMode.name)
                put("distanceUnit", prefs.distanceUnit.name)
                put("documentRemindersEnabled", prefs.documentRemindersEnabled)
                put("documentAdvanceDays", JSONArray(prefs.documentAdvanceDays.toList()))
                put("documentExpiringSoonThresholdDays", prefs.documentExpiringSoonThresholdDays)
                put("documentNotifyOnDueDate", prefs.documentNotifyOnDueDate)
                put("documentNotifyWhenOverdue", prefs.documentNotifyWhenOverdue)
                put("maintenanceRemindersEnabled", prefs.maintenanceRemindersEnabled)
                put("maintenanceAdvanceDays", JSONArray(prefs.maintenanceAdvanceDays.toList()))
                put("maintenanceAdvanceDistance", prefs.maintenanceAdvanceDistance)
                put("maintenanceNotifyOnDue", prefs.maintenanceNotifyOnDue)
                put("maintenanceNotifyWhenOverdue", prefs.maintenanceNotifyWhenOverdue)
                put("preferredReminderHour", prefs.preferredReminderHour)
                put("onlineImageLookupEnabled", prefs.onlineImageLookupEnabled)
            })
        }
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) getString(key) else null

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) getInt(key) else null

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (has(key) && !isNull(key)) getLong(key) else null

    private fun JSONObject.optDoubleOrNull(key: String): Double? =
        if (has(key) && !isNull(key)) getDouble(key) else null

    private fun parseVehicles(arr: JSONArray): List<VehicleEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        VehicleEntity(
            id = o.getLong("id"),
            nickname = o.getString("nickname"),
            category = VehicleCategory.valueOf(o.getString("category")),
            manufacturer = o.optStringOrNull("manufacturer"),
            model = o.optStringOrNull("model"),
            registrationNumber = o.optStringOrNull("registrationNumber"),
            fuelType = o.optStringOrNull("fuelType")?.let { FuelType.valueOf(it) },
            purchaseDateEpochDay = o.optLongOrNull("purchaseDateEpochDay"),
            engineCapacity = o.optStringOrNull("engineCapacity"),
            currentOdometer = o.optIntOrNull("currentOdometer"),
            photoPath = o.optStringOrNull("photoPath"),
            photoSource = o.optStringOrNull("photoSource")?.let {
                runCatching { VehiclePhotoSource.valueOf(it) }.getOrNull()
            } ?: VehiclePhotoSource.NONE,
            photoAttribution = o.optStringOrNull("photoAttribution"),
            notes = o.optStringOrNull("notes"),
            createdAt = o.getLong("createdAt"),
            updatedAt = o.getLong("updatedAt")
        )
    }

    private fun parseDocTypes(arr: JSONArray): List<DocumentTypeEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        DocumentTypeEntity(
            id = o.getLong("id"),
            name = o.getString("name"),
            isSystemDefault = o.getBoolean("isSystemDefault"),
            createdAt = o.getLong("createdAt")
        )
    }

    private fun parseDocuments(arr: JSONArray): List<VehicleDocumentEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        VehicleDocumentEntity(
            id = o.getLong("id"),
            vehicleId = o.getLong("vehicleId"),
            documentTypeId = o.getLong("documentTypeId"),
            customTitle = o.optStringOrNull("customTitle"),
            documentNumber = o.optStringOrNull("documentNumber"),
            issueDateEpochDay = o.optLongOrNull("issueDateEpochDay"),
            expiryDateEpochDay = o.getLong("expiryDateEpochDay"),
            notes = o.optStringOrNull("notes"),
            createdAt = o.getLong("createdAt"),
            updatedAt = o.getLong("updatedAt")
        )
    }

    private fun parseAttachments(arr: JSONArray): List<AttachmentEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        AttachmentEntity(
            id = o.getLong("id"),
            documentId = o.optLongOrNull("documentId"),
            maintenanceRecordId = o.optLongOrNull("maintenanceRecordId"),
            relativePath = o.getString("relativePath"),
            displayName = o.getString("displayName"),
            mimeType = o.getString("mimeType"),
            sizeBytes = o.getLong("sizeBytes"),
            createdAt = o.getLong("createdAt")
        )
    }

    private fun parseCategories(arr: JSONArray): List<MaintenanceCategoryEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        MaintenanceCategoryEntity(
            id = o.getLong("id"),
            name = o.getString("name"),
            isSystemDefault = o.getBoolean("isSystemDefault"),
            createdAt = o.getLong("createdAt")
        )
    }

    private fun parseSchedules(arr: JSONArray): List<MaintenanceScheduleEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        MaintenanceScheduleEntity(
            id = o.getLong("id"),
            vehicleId = o.getLong("vehicleId"),
            categoryId = o.getLong("categoryId"),
            scheduleType = ScheduleType.valueOf(o.getString("scheduleType")),
            intervalMonths = o.optIntOrNull("intervalMonths"),
            intervalDays = o.optIntOrNull("intervalDays"),
            intervalDistance = o.optIntOrNull("intervalDistance"),
            lastCompletedDateEpochDay = o.optLongOrNull("lastCompletedDateEpochDay"),
            lastCompletedOdometer = o.optIntOrNull("lastCompletedOdometer"),
            nextDueDateEpochDay = o.optLongOrNull("nextDueDateEpochDay"),
            nextDueOdometer = o.optIntOrNull("nextDueOdometer"),
            isEnabled = o.getBoolean("isEnabled"),
            createdAt = o.getLong("createdAt"),
            updatedAt = o.getLong("updatedAt")
        )
    }

    private fun parseRecords(arr: JSONArray): List<MaintenanceRecordEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        MaintenanceRecordEntity(
            id = o.getLong("id"),
            vehicleId = o.getLong("vehicleId"),
            categoryId = o.getLong("categoryId"),
            completionDateEpochDay = o.getLong("completionDateEpochDay"),
            odometerAtService = o.optIntOrNull("odometerAtService"),
            cost = o.optDoubleOrNull("cost"),
            workshopName = o.optStringOrNull("workshopName"),
            partsReplaced = o.optStringOrNull("partsReplaced"),
            notes = o.optStringOrNull("notes"),
            createdAt = o.getLong("createdAt"),
            updatedAt = o.getLong("updatedAt")
        )
    }

    private fun parseOdometerReadings(arr: JSONArray): List<OdometerReadingEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        OdometerReadingEntity(
            id = o.getLong("id"),
            vehicleId = o.getLong("vehicleId"),
            reading = o.getInt("reading"),
            recordedDateEpochDay = o.getLong("recordedDateEpochDay"),
            source = OdometerSource.valueOf(o.getString("source")),
            notes = o.optStringOrNull("notes"),
            createdAt = o.getLong("createdAt")
        )
    }

    private fun parseReminderLogs(arr: JSONArray): List<ReminderLogEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        ReminderLogEntity(
            id = o.getLong("id"),
            targetType = ReminderTargetType.valueOf(o.getString("targetType")),
            targetId = o.getLong("targetId"),
            triggerKey = o.getString("triggerKey"),
            sentAt = o.getLong("sentAt")
        )
    }

    private fun parsePreferences(obj: JSONObject?): AppPreferences? {
        if (obj == null) return null
        val docDays = obj.optJSONArray("documentAdvanceDays")?.let { a ->
            List(a.length()) { a.getInt(it) }.toSet()
        } ?: setOf(30, 15, 7, 3, 1)
        val maintDays = obj.optJSONArray("maintenanceAdvanceDays")?.let { a ->
            List(a.length()) { a.getInt(it) }.toSet()
        } ?: setOf(15, 7, 1)

        return AppPreferences(
            themeMode = runCatching { ThemeMode.valueOf(obj.optString("themeMode")) }.getOrDefault(ThemeMode.SYSTEM),
            distanceUnit = runCatching { DistanceUnit.valueOf(obj.optString("distanceUnit")) }.getOrDefault(DistanceUnit.KM),
            documentRemindersEnabled = obj.optBoolean("documentRemindersEnabled", true),
            documentAdvanceDays = docDays,
            documentExpiringSoonThresholdDays = obj.optInt("documentExpiringSoonThresholdDays", 30),
            documentNotifyOnDueDate = obj.optBoolean("documentNotifyOnDueDate", true),
            documentNotifyWhenOverdue = obj.optBoolean("documentNotifyWhenOverdue", true),
            maintenanceRemindersEnabled = obj.optBoolean("maintenanceRemindersEnabled", true),
            maintenanceAdvanceDays = maintDays,
            maintenanceAdvanceDistance = obj.optInt("maintenanceAdvanceDistance", 500),
            maintenanceNotifyOnDue = obj.optBoolean("maintenanceNotifyOnDue", true),
            maintenanceNotifyWhenOverdue = obj.optBoolean("maintenanceNotifyWhenOverdue", true),
            preferredReminderHour = obj.optInt("preferredReminderHour", 9),
            onlineImageLookupEnabled = obj.optBoolean("onlineImageLookupEnabled", false)
        )
    }
}
