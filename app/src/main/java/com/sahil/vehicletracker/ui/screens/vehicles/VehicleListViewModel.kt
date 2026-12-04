package com.sahil.vehicletracker.ui.screens.vehicles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.model.DistanceUnit
import com.sahil.vehicletracker.domain.model.VehicleCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class VehicleListUiState(
    val vehicles: List<VehicleEntity> = emptyList(),
    val selectedCategory: VehicleCategory? = null,
    val searchQuery: String = "",
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val isLoading: Boolean = true
)

class VehicleListViewModel(
    vehicleRepository: VehicleRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<VehicleCategory?>(null)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<VehicleListUiState> = combine(
        vehicleRepository.observeAllVehicles(),
        selectedCategory,
        searchQuery,
        preferencesManager.preferencesFlow
    ) { vehicles, category, query, prefs ->
        val filtered = vehicles.filter { v ->
            val matchesCategory = category == null || v.category == category
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                v.nickname.contains(q, ignoreCase = true) ||
                (v.manufacturer?.contains(q, ignoreCase = true) == true) ||
                (v.model?.contains(q, ignoreCase = true) == true) ||
                (v.registrationNumber?.contains(q, ignoreCase = true) == true)
            matchesCategory && matchesQuery
        }
        VehicleListUiState(
            vehicles = filtered,
            selectedCategory = category,
            searchQuery = query,
            distanceUnit = prefs.distanceUnit,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VehicleListUiState()
    )

    fun onCategorySelected(category: VehicleCategory?) {
        selectedCategory.value = category
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    companion object {
        fun factory(
            vehicleRepository: VehicleRepository,
            preferencesManager: PreferencesManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return VehicleListViewModel(vehicleRepository, preferencesManager) as T
            }
        }
    }
}
