package com.sahil.vehicletracker.ui.screens.odometer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.entities.OdometerReadingEntity
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.repository.OdometerRepository
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.logic.OdometerValidationResult
import com.sahil.vehicletracker.domain.logic.OdometerValidator
import com.sahil.vehicletracker.domain.model.DistanceUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OdometerManagementUiState(
    val vehicle: VehicleEntity? = null,
    val readings: List<OdometerReadingEntity> = emptyList(),
    val inputReading: String = "",
    val inputNotes: String = "",
    val validationError: String? = null,
    val showOverridePrompt: Boolean = false,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val isLoading: Boolean = true
)

class OdometerManagementViewModel(
    private val vehicleId: Long,
    private val odometerRepository: OdometerRepository,
    vehicleRepository: VehicleRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    private val inputReading = MutableStateFlow("")
    private val inputNotes = MutableStateFlow("")
    private val validationError = MutableStateFlow<String?>(null)
    private val showOverridePrompt = MutableStateFlow(false)

    val uiState: StateFlow<OdometerManagementUiState> = combine(
        vehicleRepository.observeVehicleById(vehicleId),
        odometerRepository.observeReadingsForVehicle(vehicleId),
        preferencesManager.preferencesFlow,
        inputReading,
        inputNotes
    ) { vehicle, readings, prefs, input, notes ->
        OdometerManagementUiState(
            vehicle = vehicle,
            readings = readings,
            inputReading = input,
            inputNotes = notes,
            distanceUnit = prefs.distanceUnit,
            isLoading = false
        )
    }.combine(validationError) { state, err ->
        state.copy(validationError = err)
    }.combine(showOverridePrompt) { state, prompt ->
        state.copy(showOverridePrompt = prompt)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OdometerManagementUiState()
    )

    fun onInputChanged(value: String) {
        inputReading.value = value.filter(Char::isDigit)
        validationError.value = null
        showOverridePrompt.value = false
    }

    fun onNotesChanged(value: String) {
        inputNotes.value = value
    }

    fun submitReading(allowLowerOverride: Boolean = false) {
        val latest = uiState.value.vehicle?.currentOdometer
        when (val res = OdometerValidator.validate(inputReading.value, latest, allowLowerOverride)) {
            is OdometerValidationResult.Valid -> {
                viewModelScope.launch {
                    odometerRepository.recordManualReading(
                        vehicleId = vehicleId,
                        reading = res.reading,
                        notes = inputNotes.value
                    )
                    inputReading.value = ""
                    inputNotes.value = ""
                    validationError.value = null
                    showOverridePrompt.value = false
                }
            }
            is OdometerValidationResult.Invalid -> {
                validationError.value = res.message
                showOverridePrompt.value = res.isLowerThanLatest
            }
        }
    }

    fun dismissOverridePrompt() {
        showOverridePrompt.value = false
    }

    fun deleteReading(reading: OdometerReadingEntity) {
        viewModelScope.launch {
            odometerRepository.deleteReading(reading)
        }
    }

    companion object {
        fun factory(
            vehicleId: Long,
            odometerRepository: OdometerRepository,
            vehicleRepository: VehicleRepository,
            preferencesManager: PreferencesManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return OdometerManagementViewModel(
                    vehicleId,
                    odometerRepository,
                    vehicleRepository,
                    preferencesManager
                ) as T
            }
        }
    }
}
