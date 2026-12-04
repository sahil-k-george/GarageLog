package com.sahil.vehicletracker.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.backup.BackupInspectResult
import com.sahil.vehicletracker.data.backup.BackupManager
import com.sahil.vehicletracker.data.backup.BackupOperationResult
import com.sahil.vehicletracker.data.backup.BackupSummary
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class BackupRestoreUiState(
    val lastBackupTimestamp: Long? = null,
    val isBusy: Boolean = false,
    val busyMessage: String? = null,
    val feedbackMessage: String? = null,
    val isError: Boolean = false,
    val pendingEncryptedUri: Uri? = null,
    val pendingRestorePasswordPrompt: BackupSummary? = null,
    val pendingRestoreConfirm: Pair<BackupSummary, File>? = null
)

class BackupRestoreViewModel(
    private val backupManager: BackupManager,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupRestoreUiState())
    val uiState: StateFlow<BackupRestoreUiState> = _uiState.asStateFlow()

    private var pendingCreatePassword: CharArray? = null

    init {
        viewModelScope.launch {
            preferencesManager.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(lastBackupTimestamp = prefs.lastBackupTimestampEpochMillis) }
            }
        }
    }

    fun setPendingCreatePassword(password: String?) {
        pendingCreatePassword?.fill('\u0000')
        pendingCreatePassword = password?.toCharArray()
    }

    fun onBackupDestinationPicked(uri: Uri) {
        val password = pendingCreatePassword
        pendingCreatePassword = null
        _uiState.update {
            it.copy(
                isBusy = true,
                busyMessage = if (password != null) "Encrypting and creating backup..." else "Creating backup...",
                feedbackMessage = null,
                isError = false
            )
        }
        viewModelScope.launch {
            val result = backupManager.createBackupToUri(uri, password)
            password?.fill('\u0000')
            when (result) {
                is BackupOperationResult.Success -> {
                    val s = result.summary
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            feedbackMessage = "Backup created (${s.vehicleCount} vehicles, ${s.documentCount} documents, ${s.attachmentCount} attachments).",
                            isError = false
                        )
                    }
                }
                is BackupOperationResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            feedbackMessage = result.message,
                            isError = true
                        )
                    }
                }
            }
        }
    }

    fun onRestoreFilePicked(uri: Uri) {
        _uiState.update {
            it.copy(
                isBusy = true,
                busyMessage = "Inspecting backup archive...",
                feedbackMessage = null,
                isError = false
            )
        }
        viewModelScope.launch {
            when (val result = backupManager.inspectBackupFromUri(uri)) {
                is BackupInspectResult.Ready -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            pendingRestoreConfirm = result.summary to result.stagedDir
                        )
                    }
                }
                is BackupInspectResult.PasswordRequired -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            pendingEncryptedUri = uri,
                            pendingRestorePasswordPrompt = result.summary
                        )
                    }
                }
                is BackupInspectResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            feedbackMessage = result.message,
                            isError = true
                        )
                    }
                }
            }
        }
    }

    fun submitRestorePassword(password: String) {
        val uri = _uiState.value.pendingEncryptedUri ?: return
        val chars = password.toCharArray()
        _uiState.update {
            it.copy(
                isBusy = true,
                busyMessage = "Decrypting and verifying backup...",
                pendingRestorePasswordPrompt = null
            )
        }
        viewModelScope.launch {
            val result = backupManager.decryptAndInspectFromUri(uri, chars)
            chars.fill('\u0000')
            when (result) {
                is BackupInspectResult.Ready -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            pendingEncryptedUri = null,
                            pendingRestoreConfirm = result.summary to result.stagedDir
                        )
                    }
                }
                is BackupInspectResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            pendingEncryptedUri = null,
                            feedbackMessage = result.message,
                            isError = true
                        )
                    }
                }
                is BackupInspectResult.PasswordRequired -> Unit
            }
        }
    }

    fun dismissPasswordPrompt() {
        _uiState.update { it.copy(pendingRestorePasswordPrompt = null, pendingEncryptedUri = null) }
    }

    fun confirmRestore() {
        val pending = _uiState.value.pendingRestoreConfirm ?: return
        _uiState.update {
            it.copy(
                isBusy = true,
                busyMessage = "Restoring data and attachments...",
                pendingRestoreConfirm = null
            )
        }
        viewModelScope.launch {
            when (val result = backupManager.restoreFromStaged(pending.second)) {
                is BackupOperationResult.Success -> {
                    val s = result.summary
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            feedbackMessage = "Restore complete (${s.vehicleCount} vehicles, ${s.documentCount} documents, ${s.attachmentCount} attachments).",
                            isError = false
                        )
                    }
                }
                is BackupOperationResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            feedbackMessage = result.message,
                            isError = true
                        )
                    }
                }
            }
        }
    }

    fun cancelRestoreConfirm() {
        _uiState.value.pendingRestoreConfirm?.second?.let(backupManager::discardStaged)
        _uiState.update { it.copy(pendingRestoreConfirm = null) }
    }

    companion object {
        fun factory(
            backupManager: BackupManager,
            preferencesManager: PreferencesManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BackupRestoreViewModel(backupManager, preferencesManager) as T
            }
        }
    }
}
