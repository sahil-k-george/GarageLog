package com.sahil.vehicletracker.data.local.files

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class AttachmentFolder(val dirName: String) {
    VEHICLES("vehicles"),
    DOCUMENTS("documents"),
    RECEIPTS("receipts")
}

data class CopiedAttachment(
    val relativePath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long
)

sealed class AttachmentCopyResult {
    data class Success(val attachment: CopiedAttachment) : AttachmentCopyResult()
    data class Error(val message: String) : AttachmentCopyResult()
}

class AttachmentManager(private val context: Context) {

    companion object {
        private const val ROOT_DIR = "attachments"
        private const val MAX_FILE_SIZE_BYTES = 25L * 1024L * 1024L // 25 MB

        val SUPPORTED_IMAGE_MIMES = setOf(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
        )
        val SUPPORTED_DOCUMENT_MIMES = SUPPORTED_IMAGE_MIMES + setOf("application/pdf")
    }

    private fun rootDir(): File = File(context.filesDir, ROOT_DIR).apply { mkdirs() }

    suspend fun copyFromUri(
        uri: Uri,
        folder: AttachmentFolder,
        allowedMimeTypes: Set<String>
    ): AttachmentCopyResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(uri)?.lowercase()
        val displayName = queryDisplayName(uri) ?: "attachment_${System.currentTimeMillis()}"
        val resolvedMime = rawMime ?: inferMimeFromExtension(displayName)

        if (resolvedMime == null || resolvedMime !in allowedMimeTypes) {
            return@withContext AttachmentCopyResult.Error(
                "Unsupported file type. Please select a supported image or PDF."
            )
        }

        val extension = extensionForMime(resolvedMime, displayName)
        val targetFolder = File(rootDir(), folder.dirName).apply { mkdirs() }
        val fileName = "${UUID.randomUUID()}.$extension"
        val targetFile = File(targetFolder, fileName)
        val relativePath = "${folder.dirName}/$fileName"

        try {
            var totalBytes = 0L
            resolver.openInputStream(uri)?.use { input ->
                targetFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        if (totalBytes > MAX_FILE_SIZE_BYTES) {
                            output.close()
                            targetFile.delete()
                            return@withContext AttachmentCopyResult.Error(
                                "File exceeds the 25 MB size limit."
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@withContext AttachmentCopyResult.Error("Unable to read the selected file.")

            if (totalBytes == 0L) {
                targetFile.delete()
                return@withContext AttachmentCopyResult.Error("Selected file is empty.")
            }

            AttachmentCopyResult.Success(
                CopiedAttachment(
                    relativePath = relativePath,
                    displayName = displayName,
                    mimeType = resolvedMime,
                    sizeBytes = totalBytes
                )
            )
        } catch (e: Exception) {
            targetFile.delete()
            AttachmentCopyResult.Error("Failed to save file locally: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun saveImageBytes(
        bytes: ByteArray,
        mimeType: String,
        folder: AttachmentFolder,
        displayName: String
    ): AttachmentCopyResult = withContext(Dispatchers.IO) {
        val normalizedMime = mimeType.lowercase()
        if (normalizedMime !in SUPPORTED_IMAGE_MIMES) {
            return@withContext AttachmentCopyResult.Error("Unsupported image format.")
        }
        if (bytes.isEmpty()) {
            return@withContext AttachmentCopyResult.Error("Downloaded image is empty.")
        }
        if (bytes.size.toLong() > MAX_FILE_SIZE_BYTES) {
            return@withContext AttachmentCopyResult.Error("Image exceeds the 25 MB size limit.")
        }

        val extension = extensionForMime(normalizedMime, displayName)
        val targetFolder = File(rootDir(), folder.dirName).apply { mkdirs() }
        val fileName = "${UUID.randomUUID()}.$extension"
        val targetFile = File(targetFolder, fileName)
        val relativePath = "${folder.dirName}/$fileName"

        return@withContext try {
            targetFile.writeBytes(bytes)
            AttachmentCopyResult.Success(
                CopiedAttachment(
                    relativePath = relativePath,
                    displayName = displayName,
                    mimeType = normalizedMime,
                    sizeBytes = bytes.size.toLong()
                )
            )
        } catch (e: Exception) {
            targetFile.delete()
            AttachmentCopyResult.Error("Failed to save image: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    fun resolveFile(relativePath: String?): File? {
        if (relativePath.isNullOrBlank()) return null
        val file = File(rootDir(), relativePath)
        return if (file.exists() && file.canRead()) file else null
    }

    fun getFileProviderUri(file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    suspend fun deleteFile(relativePath: String?) = withContext(Dispatchers.IO) {
        if (relativePath.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(rootDir(), relativePath)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    suspend fun deleteFiles(relativePaths: List<String>) = withContext(Dispatchers.IO) {
        relativePaths.forEach { path ->
            runCatching {
                val file = File(rootDir(), path)
                if (file.exists()) {
                    file.delete()
                }
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }

    private fun inferMimeFromExtension(name: String): String? {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "pdf" -> "application/pdf"
            else -> null
        }
    }

    private fun extensionForMime(mime: String, fallbackName: String): String {
        return when (mime) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "application/pdf" -> "pdf"
            else -> fallbackName.substringAfterLast('.', "bin").lowercase()
        }
    }
}
