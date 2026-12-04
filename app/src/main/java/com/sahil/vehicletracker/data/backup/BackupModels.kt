package com.sahil.vehicletracker.data.backup

import java.io.File

data class BackupSummary(
    val formatVersion: Int,
    val appVersionName: String,
    val databaseVersion: Int,
    val createdAtEpochMillis: Long,
    val vehicleCount: Int,
    val documentCount: Int,
    val scheduleCount: Int,
    val recordCount: Int,
    val odometerCount: Int,
    val attachmentCount: Int,
    val isEncrypted: Boolean
)

sealed class BackupInspectResult {
    data class Ready(val summary: BackupSummary, val stagedDir: File) : BackupInspectResult()
    data class PasswordRequired(val summary: BackupSummary) : BackupInspectResult()
    data class Error(val message: String) : BackupInspectResult()
}

sealed class BackupOperationResult {
    data class Success(val summary: BackupSummary) : BackupOperationResult()
    data class Error(val message: String) : BackupOperationResult()
}
