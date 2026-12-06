package com.nearbarbers.app.presentation.barber

import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.core.datastore.SettingsDataStore
import com.nearbarbers.app.domain.auth.AuthRepository
import com.nearbarbers.app.domain.barber.AddGalleryImageUseCase
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.barber.BarberRepository
import com.nearbarbers.app.domain.barber.UpdateWorkingStatusUseCase
import com.nearbarbers.app.domain.core.StorageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BarberDashboardUiState(
    val isWorkingToday: Boolean = false,
    val barberId: String? = null,
    val currentBarber: Barber? = null,
    val isUploading: Boolean = false
)

@HiltViewModel
class BarberDashboardViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val barberRepository: BarberRepository,
    private val updateWorkingStatusUseCase: UpdateWorkingStatusUseCase,
    private val addGalleryImageUseCase: AddGalleryImageUseCase,
    private val settingsDataStore: SettingsDataStore,
    private val storageRepository: StorageRepository
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(BarberDashboardUiState())
    val uiState: StateFlow<BarberDashboardUiState> = _uiState

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            setLoading(true)
            val email = authRepository.getCurrentUserEmail()
            val storedName = authRepository.getUserName() ?: "Barber"
            
            val localStatus = settingsDataStore.barberWorkingStatus.first()
            
            if (email != null) {
                val barbersResult = barberRepository.getBarbers()
                barbersResult.onSuccess { barbers ->
                    val foundBarber = barbers.find { it.email.equals(email, ignoreCase = true) } 

                    val barberToDisplay = foundBarber ?: Barber(
                        id = "temp_${email.hashCode()}",
                        name = storedName,
                        specialty = "Professional Barber",
                        rating = 5.0,
                        availableSlots = emptyList(),
                        email = email,
                        bio = "",
                        isWorkingToday = localStatus
                    )

                    _uiState.update { it.copy(
                        isWorkingToday = localStatus,
                        barberId = barberToDisplay.id,
                        currentBarber = barberToDisplay.copy(isWorkingToday = localStatus)
                    ) }
                }
            }
            setLoading(false)
        }
    }

    fun toggleWorkingStatus(isWorking: Boolean) {
        val barberId = _uiState.value.barberId
        
        if (barberId == null) {
            setError("Could not identify barber account. Please refresh.")
            return
        }
        
        viewModelScope.launch {
            setLoading(true)
            settingsDataStore.saveBarberWorkingStatus(isWorking)
            _uiState.update { it.copy(isWorkingToday = isWorking) }
            
            if (!barberId.startsWith("temp_")) {
                updateWorkingStatusUseCase(barberId, isWorking)
                    .onSuccess {
                        _uiState.update { state ->
                            state.copy(
                                currentBarber = state.currentBarber?.copy(isWorkingToday = isWorking)
                            )
                        }
                    }
                    .onFailure { error ->
                        setError("Status updated locally, but failed to sync with server: ${error.message}")
                    }
            } else {
                _uiState.update { state ->
                    state.copy(
                        currentBarber = state.currentBarber?.copy(isWorkingToday = isWorking)
                    )
                }
            }
            setLoading(false)
        }
    }

    fun onImageSelected(uri: Uri) {
        val currentBarber = _uiState.value.currentBarber ?: return
        val barberId = currentBarber.id
        
        viewModelScope.launch {
            _uiState.update { it.copy(isUploading = true) }
            
            // Generate a unique path for the image in Firebase Storage
            val path = "barbers/$barberId/portfolio/${System.currentTimeMillis()}.jpg"
            
            storageRepository.uploadImage(uri, path).fold(
                onSuccess = { downloadUrl ->
                    onAddGalleryImage(downloadUrl)
                },
                onFailure = { error ->
                    setError("Failed to upload image: ${error.message}")
                    _uiState.update { it.copy(isUploading = false) }
                }
            )
        }
    }

    fun onAddGalleryImage(imageUrl: String) {
        val currentBarber = _uiState.value.currentBarber ?: return
        
        viewModelScope.launch {
            if (!currentBarber.id.startsWith("temp_")) {
                addGalleryImageUseCase(currentBarber.id, imageUrl)
                    .onSuccess { 
                        _uiState.update { it.copy(isUploading = false) }
                        refresh() 
                    }
                    .onFailure { error -> 
                        _uiState.update { it.copy(isUploading = false) }
                        setError(error.message ?: "Failed to add image to portfolio") 
                    }
            } else {
                val updatedUrls = currentBarber.galleryUrls + imageUrl
                _uiState.update { state ->
                    state.copy(
                        currentBarber = state.currentBarber?.copy(galleryUrls = updatedUrls),
                        isUploading = false
                    )
                }
            }
        }
    }
}
