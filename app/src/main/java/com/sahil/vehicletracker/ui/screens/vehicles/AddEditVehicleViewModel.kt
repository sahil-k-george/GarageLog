package com.sahil.vehicletracker.ui.screens.vehicles

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahil.vehicletracker.data.local.datastore.PreferencesManager
import com.sahil.vehicletracker.data.local.db.entities.VehicleEntity
import com.sahil.vehicletracker.data.local.files.AttachmentCopyResult
import com.sahil.vehicletracker.data.local.files.AttachmentFolder
import com.sahil.vehicletracker.data.local.files.AttachmentManager
import com.sahil.vehicletracker.data.remote.VehicleImageCandidate
import com.sahil.vehicletracker.data.remote.VehicleImageProvider
import com.sahil.vehicletracker.data.remote.VehicleImageSearchResult
import com.sahil.vehicletracker.data.repository.VehicleRepository
import com.sahil.vehicletracker.domain.model.FuelType
import com.sahil.vehicletracker.domain.model.VehicleCategory
import com.sahil.vehicletracker.domain.model.VehiclePhotoSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class OnlineImageOption(
    val candidate: VehicleImageCandidate,
    val previewBitmap: ImageBitmap?,
    val bytes: ByteArray?
)

data class AddEditVehicleUiState(
    val vehicleId: Long = 0L,
    val nickname: String = "",
    val category: VehicleCategory = VehicleCategory.CAR,
    val manufacturer: String = "",
    val model: String = "",
    val registrationNumber: String = "",
    val fuelType: FuelType? = null,
    val purchaseDateEpochDay: Long? = null,
    val engineCapacity: String = "",
    val currentOdometer: String = "",
    val photoPath: String? = null,
    val photoSource: VehiclePhotoSource = VehiclePhotoSource.NONE,
    val photoAttribution: String? = null,
    val notes: String = "",
    val nicknameError: String? = null,
    val odometerError: String? = null,
    val photoError: String? = null,
    val onlineImageLookupEnabled: Boolean = false,
    val showOnlineOptInDialog: Boolean = false,
    val isSearchingOnline: Boolean = false,
    val onlineSearchError: String? = null,
    val onlineOptions: List<OnlineImageOption> = emptyList(),
    val showOnlinePickerDialog: Boolean = false,
    val isSaving: Boolean = false,
    val isLoading: Boolean = false,
    val savedVehicleId: Long? = null
)

class AddEditVehicleViewModel(
    private val vehicleId: Long,
    private val vehicleRepository: VehicleRepository,
    private val attachmentManager: AttachmentManager,
    private val preferencesManager: PreferencesManager,
    private val vehicleImageProvider: VehicleImageProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditVehicleUiState(vehicleId = vehicleId))
    val uiState: StateFlow<AddEditVehicleUiState> = _uiState.asStateFlow()

    private var existingCreatedAt: Long = 0L

    init {
        viewModelScope.launch {
            preferencesManager.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(onlineImageLookupEnabled = prefs.onlineImageLookupEnabled) }
            }
        }

        if (vehicleId > 0L) {
            _uiState.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                val vehicle = vehicleRepository.getVehicleById(vehicleId)
                if (vehicle != null) {
                    existingCreatedAt = vehicle.createdAt
                    _uiState.update {
                        it.copy(
                            nickname = vehicle.nickname,
                            category = vehicle.category,
                            manufacturer = vehicle.manufacturer.orEmpty(),
                            model = vehicle.model.orEmpty(),
                            registrationNumber = vehicle.registrationNumber.orEmpty(),
                            fuelType = vehicle.fuelType,
                            purchaseDateEpochDay = vehicle.purchaseDateEpochDay,
                            engineCapacity = vehicle.engineCapacity.orEmpty(),
                            currentOdometer = vehicle.currentOdometer?.toString().orEmpty(),
                            photoPath = vehicle.photoPath,
                            photoSource = vehicle.photoSource,
                            photoAttribution = vehicle.photoAttribution,
                            notes = vehicle.notes.orEmpty(),
                            isLoading = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun onNicknameChanged(value: String) {
        _uiState.update { it.copy(nickname = value, nicknameError = null) }
    }

    fun onCategoryChanged(category: VehicleCategory) {
        _uiState.update { it.copy(category = category) }
    }

    fun onManufacturerChanged(value: String) {
        _uiState.update { it.copy(manufacturer = value) }
    }

    fun onModelChanged(value: String) {
        _uiState.update { it.copy(model = value) }
    }

    fun onRegistrationChanged(value: String) {
        _uiState.update { it.copy(registrationNumber = value) }
    }

    fun onFuelTypeChanged(fuelType: FuelType?) {
        _uiState.update { it.copy(fuelType = fuelType) }
    }

    fun onPurchaseDateChanged(epochDay: Long?) {
        _uiState.update { it.copy(purchaseDateEpochDay = epochDay) }
    }

    fun onEngineCapacityChanged(value: String) {
        _uiState.update { it.copy(engineCapacity = value) }
    }

    fun onOdometerChanged(value: String) {
        _uiState.update { it.copy(currentOdometer = value.filter { ch -> ch.isDigit() }, odometerError = null) }
    }

    fun onNotesChanged(value: String) {
        _uiState.update { it.copy(notes = value) }
    }

    fun onPhotoPicked(uri: Uri) {
        viewModelScope.launch {
            when (val result = attachmentManager.copyFromUri(
                uri = uri,
                folder = AttachmentFolder.VEHICLES,
                allowedMimeTypes = AttachmentManager.SUPPORTED_IMAGE_MIMES
            )) {
                is AttachmentCopyResult.Success -> {
                    _uiState.update {
                        it.copy(
                            photoPath = result.attachment.relativePath,
                            photoSource = VehiclePhotoSource.USER_UPLOADED,
                            photoAttribution = null,
                            photoError = null
                        )
                    }
                }
                is AttachmentCopyResult.Error -> {
                    _uiState.update { it.copy(photoError = result.message) }
                }
            }
        }
    }

    fun onRemovePhoto() {
        _uiState.update {
            it.copy(
                photoPath = null,
                photoSource = VehiclePhotoSource.NONE,
                photoAttribution = null,
                photoError = null
            )
        }
    }

    fun onFindOnlineImageClicked() {
        val state = _uiState.value
        if (state.manufacturer.isBlank() && state.model.isBlank()) {
            _uiState.update {
                it.copy(onlineSearchError = "Enter a manufacturer or model name first to search online.")
            }
            return
        }
        viewModelScope.launch {
            val enabled = preferencesManager.preferencesFlow.first().onlineImageLookupEnabled
            if (!enabled) {
                _uiState.update { it.copy(showOnlineOptInDialog = true, onlineSearchError = null) }
            } else {
                searchOnlineImages()
            }
        }
    }

    fun dismissOnlineOptInDialog() {
        _uiState.update { it.copy(showOnlineOptInDialog = false) }
    }

    fun enableOnlineLookupAndSearch() {
        viewModelScope.launch {
            preferencesManager.setOnlineImageLookupEnabled(true)
            _uiState.update { it.copy(showOnlineOptInDialog = false) }
            searchOnlineImages()
        }
    }

    fun dismissOnlinePickerDialog() {
        _uiState.update { it.copy(showOnlinePickerDialog = false) }
    }

    private fun searchOnlineImages() {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                isSearchingOnline = true,
                onlineSearchError = null,
                onlineOptions = emptyList(),
                showOnlinePickerDialog = true
            )
        }
        viewModelScope.launch {
            when (val result = vehicleImageProvider.searchModelImages(
                manufacturer = state.manufacturer,
                model = state.model,
                category = state.category
            )) {
                is VehicleImageSearchResult.Success -> {
                    val options = withContext(Dispatchers.IO) {
                        result.candidates.take(4).map { candidate ->
                            async {
                                val bytes = vehicleImageProvider.downloadImageBytes(candidate.thumbnailUrl)
                                val bitmap = bytes?.let { decodeSampledBitmap(it) }
                                OnlineImageOption(
                                    candidate = candidate,
                                    previewBitmap = bitmap,
                                    bytes = bytes
                                )
                            }
                        }.awaitAll().filter { it.previewBitmap != null && it.bytes != null }
                    }
                    if (options.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                isSearchingOnline = false,
                                showOnlinePickerDialog = false,
                                onlineSearchError = "Could not load image previews. Using generic illustration."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(isSearchingOnline = false, onlineOptions = options)
                        }
                    }
                }
                is VehicleImageSearchResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSearchingOnline = false,
                            showOnlinePickerDialog = false,
                            onlineSearchError = result.message
                        )
                    }
                }
            }
        }
    }

    fun selectOnlineOption(option: OnlineImageOption) {
        val bytes = option.bytes ?: return
        viewModelScope.launch {
            when (val saved = attachmentManager.saveImageBytes(
                bytes = bytes,
                mimeType = option.candidate.mimeType,
                folder = AttachmentFolder.VEHICLES,
                displayName = option.candidate.title
            )) {
                is AttachmentCopyResult.Success -> {
                    _uiState.update {
                        it.copy(
                            photoPath = saved.attachment.relativePath,
                            photoSource = VehiclePhotoSource.ONLINE_RETRIEVED,
                            photoAttribution = option.candidate.attribution,
                            photoError = null,
                            onlineSearchError = null,
                            showOnlinePickerDialog = false
                        )
                    }
                }
                is AttachmentCopyResult.Error -> {
                    _uiState.update {
                        it.copy(
                            photoError = saved.message,
                            showOnlinePickerDialog = false
                        )
                    }
                }
            }
        }
    }

    private fun decodeSampledBitmap(bytes: ByteArray): ImageBitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 512) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
        }.getOrNull()
    }

    fun saveVehicle() {
        val state = _uiState.value
        val trimmedNickname = state.nickname.trim()
        if (trimmedNickname.isEmpty()) {
            _uiState.update { it.copy(nicknameError = "Vehicle nickname is required") }
            return
        }

        val parsedOdometer = if (state.currentOdometer.isBlank()) {
            null
        } else {
            val odo = state.currentOdometer.toIntOrNull()
            if (odo == null || odo < 0) {
                _uiState.update { it.copy(odometerError = "Enter a valid non-negative odometer reading") }
                return
            }
            odo
        }

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val entity = VehicleEntity(
                id = state.vehicleId,
                nickname = trimmedNickname,
                category = state.category,
                manufacturer = state.manufacturer.trim().ifEmpty { null },
                model = state.model.trim().ifEmpty { null },
                registrationNumber = state.registrationNumber.trim().uppercase().ifEmpty { null },
                fuelType = state.fuelType,
                purchaseDateEpochDay = state.purchaseDateEpochDay,
                engineCapacity = state.engineCapacity.trim().ifEmpty { null },
                currentOdometer = parsedOdometer,
                photoPath = state.photoPath,
                photoSource = if (state.photoPath == null) VehiclePhotoSource.NONE else state.photoSource,
                photoAttribution = if (state.photoSource == VehiclePhotoSource.ONLINE_RETRIEVED) state.photoAttribution else null,
                notes = state.notes.trim().ifEmpty { null },
                createdAt = existingCreatedAt,
                updatedAt = 0L
            )
            val savedId = vehicleRepository.saveVehicle(entity)
            _uiState.update { it.copy(isSaving = false, savedVehicleId = savedId) }
        }
    }

    companion object {
        fun factory(
            vehicleId: Long,
            vehicleRepository: VehicleRepository,
            attachmentManager: AttachmentManager,
            preferencesManager: PreferencesManager,
            vehicleImageProvider: VehicleImageProvider
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AddEditVehicleViewModel(
                    vehicleId,
                    vehicleRepository,
                    attachmentManager,
                    preferencesManager,
                    vehicleImageProvider
                ) as T
            }
        }
    }
}
