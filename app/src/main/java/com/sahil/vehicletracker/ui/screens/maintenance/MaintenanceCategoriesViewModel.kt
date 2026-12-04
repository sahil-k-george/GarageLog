package com.sahil.vehicletracker.ui.screens.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.db.entities.MaintenanceCategoryEntity
import com.sahil.vehicletracker.data.repository.CategoryActionResult
import com.sahil.vehicletracker.data.repository.MaintenanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MaintenanceCategoriesUiState(
    val categories: List<MaintenanceCategoryEntity> = emptyList(),
    val errorMessage: String? = null
)

class MaintenanceCategoriesViewModel(
    private val maintenanceRepository: MaintenanceRepository
) : ViewModel() {

    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MaintenanceCategoriesUiState> = combine(
        maintenanceRepository.observeCategories(),
        errorMessage
    ) { cats, err ->
        MaintenanceCategoriesUiState(categories = cats, errorMessage = err)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MaintenanceCategoriesUiState()
    )

    fun addCategory(name: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (val res = maintenanceRepository.addCustomCategory(name)) {
                is CategoryActionResult.Success -> {
                    errorMessage.value = null
                    onSuccess()
                }
                is CategoryActionResult.Error -> errorMessage.value = res.message
            }
        }
    }

    fun deleteCategory(category: MaintenanceCategoryEntity) {
        viewModelScope.launch {
            when (val res = maintenanceRepository.deleteCategory(category)) {
                is CategoryActionResult.Success -> errorMessage.value = null
                is CategoryActionResult.Error -> errorMessage.value = res.message
            }
        }
    }

    fun clearError() { errorMessage.value = null }

    companion object {
        fun factory(maintenanceRepository: MaintenanceRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MaintenanceCategoriesViewModel(maintenanceRepository) as T
                }
            }
    }
}
