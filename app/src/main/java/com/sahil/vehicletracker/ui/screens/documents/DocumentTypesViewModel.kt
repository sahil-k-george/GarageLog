package com.sahil.vehicletracker.ui.screens.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.db.entities.DocumentTypeEntity
import com.sahil.vehicletracker.data.repository.DocumentRepository
import com.sahil.vehicletracker.data.repository.DocumentTypeActionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DocumentTypesUiState(
    val types: List<DocumentTypeEntity> = emptyList(),
    val errorMessage: String? = null
)

class DocumentTypesViewModel(
    private val documentRepository: DocumentRepository
) : ViewModel() {

    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DocumentTypesUiState> = combine(
        documentRepository.observeDocumentTypes(),
        errorMessage
    ) { types, error ->
        DocumentTypesUiState(types = types, errorMessage = error)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DocumentTypesUiState()
    )

    fun addType(name: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (val res = documentRepository.addCustomDocumentType(name)) {
                is DocumentTypeActionResult.Success -> {
                    errorMessage.value = null
                    onSuccess()
                }
                is DocumentTypeActionResult.Error -> errorMessage.value = res.message
            }
        }
    }

    fun deleteType(type: DocumentTypeEntity) {
        viewModelScope.launch {
            when (val res = documentRepository.deleteDocumentType(type)) {
                is DocumentTypeActionResult.Success -> errorMessage.value = null
                is DocumentTypeActionResult.Error -> errorMessage.value = res.message
            }
        }
    }

    fun clearError() {
        errorMessage.value = null
    }

    companion object {
        fun factory(documentRepository: DocumentRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DocumentTypesViewModel(documentRepository) as T
                }
            }
    }
}
