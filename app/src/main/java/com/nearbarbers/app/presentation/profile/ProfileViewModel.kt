package com.nearbarbers.app.presentation.profile

import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.domain.auth.AuthRepository
import com.nearbarbers.app.domain.auth.UserRole
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.barber.BarberCareOption
import com.nearbarbers.app.domain.barber.BarberRepository
import com.nearbarbers.app.domain.barber.UpdateBarberServicesUseCase
import com.nearbarbers.app.domain.booking.Service
import com.nearbarbers.app.domain.language.AppLanguage
import com.nearbarbers.app.core.datastore.SettingsDataStore
import com.nearbarbers.app.domain.core.StorageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class ProfileUiState(
    val userRole: UserRole? = null,
    val currentBarber: Barber? = null,
    val currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    val isSaving: Boolean = false,
    val isUploading: Boolean = false,
    val services: List<Service> = emptyList(),
    val editedName: String = "",
    val editedBio: String = "",
    val editedProfileImage: String? = null,
    val editedCoverImage: String? = null,
    val editedCareOptions: Set<BarberCareOption> = emptySet(),
    val saveSuccess: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val barberRepository: BarberRepository,
    private val updateBarberServicesUseCase: UpdateBarberServicesUseCase,
    private val settingsDataStore: SettingsDataStore,
    private val storageRepository: StorageRepository
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState

    init {
        loadProfileData()
        observeLanguage()
    }

    private fun loadProfileData() {
        viewModelScope.launch {
            setLoading(true)
            val role = authRepository.getUserRoleForCurrentUser()
            val email = authRepository.getCurrentUserEmail()
            val storedName = authRepository.getUserName()
            
            _uiState.update { it.copy(userRole = role) }

            if (email != null) {
                val atIndex = email.indexOf("@")
                val rawName = if (atIndex != -1) email.substring(0, atIndex) else email
                val defaultName = if (rawName != "") {
                    rawName.substring(0, 1).uppercase(Locale.getDefault()) + rawName.substring(1)
                } else "User"

                val finalName = storedName ?: defaultName

                if (role == UserRole.BARBER) {
                    barberRepository.getBarbers().onSuccess { barbers ->
                        val barber = barbers.find { it.email.equals(email, ignoreCase = true) }
                        if (barber != null) {
                            _uiState.update { it.copy(
                                currentBarber = barber,
                                services = barber.services,
                                editedName = barber.name,
                                editedBio = barber.bio,
                                editedProfileImage = barber.profileImageUrl,
                                editedCoverImage = barber.coverImageUrl,
                                editedCareOptions = barber.careOptions
                            ) }
                        } else {
                            val newBarber = Barber(
                                id = "temp_${email.hashCode()}",
                                name = finalName,
                                specialty = "Professional Barber",
                                rating = 5.0,
                                availableSlots = emptyList(),
                                email = email
                            )
                            _uiState.update { it.copy(
                                currentBarber = newBarber,
                                services = emptyList(),
                                editedName = finalName,
                                editedBio = "",
                                editedProfileImage = null,
                                editedCoverImage = null
                            ) }
                        }
                    }
                } else {
                    _uiState.update { it.copy(
                        editedName = finalName,
                        currentBarber = Barber(
                            id = "client_user",
                            name = finalName,
                            email = email,
                            specialty = "",
                            rating = 0.0,
                            availableSlots = emptyList()
                        )
                    ) }
                }
            }
            setLoading(false)
        }
    }

    private fun observeLanguage() {
        viewModelScope.launch {
            settingsDataStore.appLanguage.collect { language ->
                _uiState.update { it.copy(currentLanguage = language) }
            }
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsDataStore.saveLanguage(language)
        }
    }

    fun startEditing() {
        _uiState.update { state ->
            state.copy(
                editedName = state.currentBarber?.name ?: "",
                editedBio = if (state.userRole == UserRole.BARBER) state.currentBarber?.bio ?: "" else "",
                editedProfileImage = state.currentBarber?.profileImageUrl,
                editedCoverImage = state.currentBarber?.coverImageUrl
            )
        }
    }

    fun onNameChange(newName: String) {
        _uiState.update { it.copy(editedName = newName) }
    }

    fun onBioChange(newBio: String) {
        _uiState.update { it.copy(editedBio = newBio) }
    }

    fun onCareOptionChange(option: BarberCareOption, selected: Boolean) {
        _uiState.update { state ->
            state.copy(
                editedCareOptions = if (selected) state.editedCareOptions + option else state.editedCareOptions - option
            )
        }
    }

    fun onProfileImageSelected(uri: Uri) {
        uploadImage(uri, type = "profile")
    }

    fun onCoverImageSelected(uri: Uri) {
        uploadImage(uri, type = "cover")
    }

    fun onGalleryImageSelected(uri: Uri) {
        uploadImage(uri, type = "gallery")
    }

    private fun uploadImage(uri: Uri, type: String) {
        val email = authRepository.getCurrentUserEmail() ?: "unknown"
        val userId = email.hashCode().toString()
        val path = "users/$userId/$type/${System.currentTimeMillis()}.jpg"

        viewModelScope.launch {
            _uiState.update { it.copy(isUploading = true) }
            storageRepository.uploadImage(uri, path).fold(
                onSuccess = { downloadUrl ->
                    _uiState.update { 
                        when (type) {
                            "profile" -> it.copy(editedProfileImage = downloadUrl, isUploading = false)
                            "cover" -> it.copy(editedCoverImage = downloadUrl, isUploading = false)
                            "gallery" -> it.copy(
                                currentBarber = it.currentBarber?.copy(
                                    galleryUrls = it.currentBarber.galleryUrls + downloadUrl
                                ),
                                isUploading = false
                            )
                            else -> it.copy(isUploading = false)
                        }
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isUploading = false) }
                    setError("Failed to upload image: ${error.message}")
                }
            )
        }
    }

    fun onProfileImageChange(url: String) {
        _uiState.update { it.copy(editedProfileImage = url) }
    }

    fun onCoverImageChange(url: String) {
        _uiState.update { it.copy(editedCoverImage = url) }
    }

    fun addService(service: Service) {
        _uiState.update { it.copy(services = it.services + service) }
    }

    fun removeService(index: Int) {
        _uiState.update { state ->
            state.copy(services = state.services.filterIndexed { i, _ -> i != index })
        }
    }

    fun updateService(index: Int, service: Service) {
        _uiState.update { state ->
            val updatedList = state.services.toMutableList()
            updatedList[index] = service
            state.copy(services = updatedList)
        }
    }

    fun resetSaveSuccess() {
        _uiState.update { it.copy(saveSuccess = false) }
    }

    fun saveChanges() {
        val currentState = _uiState.value
        val currentBarber = currentState.currentBarber ?: return
        
        if (currentState.editedName.trim().isBlank()) {
            setError("Nickname cannot be empty")
            return
        }

        val updatedBarber = currentBarber.copy(
            name = currentState.editedName,
            bio = if (currentState.userRole == UserRole.BARBER) currentState.editedBio else "",
            profileImageUrl = currentState.editedProfileImage,
            coverImageUrl = currentState.editedCoverImage,
            services = if (currentState.userRole == UserRole.BARBER) currentState.services else emptyList(),
            careOptions = if (currentState.userRole == UserRole.BARBER) currentState.editedCareOptions else emptySet()
        )

        viewModelScope.launch {
            clearError()
            _uiState.update { it.copy(isSaving = true, saveSuccess = false) }
            
            // Update auth repository name
            authRepository.updateUserName(currentState.editedName)
            
            if (currentState.userRole == UserRole.BARBER) {
                barberRepository.updateBarber(updatedBarber)
                    .onSuccess {
                        _uiState.update { it.copy(
                            isSaving = false, 
                            currentBarber = updatedBarber,
                            editedName = updatedBarber.name,
                            saveSuccess = true
                        ) }
                    }
                    .onFailure { error ->
                        _uiState.update { it.copy(isSaving = false) }
                        setError(error.message ?: "Failed to save profile changes")
                    }
            } else {
                _uiState.update { it.copy(
                    isSaving = false,
                    currentBarber = updatedBarber,
                    editedName = updatedBarber.name,
                    saveSuccess = true
                ) }
            }
        }
    }
}
