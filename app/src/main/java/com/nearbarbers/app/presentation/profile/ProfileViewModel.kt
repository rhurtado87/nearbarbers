package com.nearbarbers.app.presentation.profile

import android.net.Uri
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.domain.auth.AuthRepository
import com.nearbarbers.app.domain.auth.UserRole
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.barber.BarberCareOption
import com.nearbarbers.app.domain.booking.Service
import com.nearbarbers.app.domain.language.AppLanguage
import com.nearbarbers.app.core.datastore.SettingsDataStore
import com.nearbarbers.app.domain.core.StorageRepository
import com.nearbarbers.app.presentation.barber.barberFromDocument
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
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
    val editedGalleryUrls: List<String> = emptyList(),
    val editedCareOptions: Set<BarberCareOption> = emptySet(),
    val profileReady: Boolean = false,
    val publicProfileMissing: Boolean = false,
    val saveSuccess: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val settingsDataStore: SettingsDataStore,
    private val storageRepository: StorageRepository
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState

    init {
        loadProfileData()
        observeLanguage()
    }

    fun loadProfileData() {
        viewModelScope.launch {
            setLoading(true)
            clearError()
            val role = authRepository.getUserRoleForCurrentUser()
            val email = authRepository.getCurrentUserEmail()
            val storedName = authRepository.getUserName()
            
            _uiState.update { it.copy(userRole = role, profileReady = false, publicProfileMissing = false) }

            if (role == null) {
                setError("Could not load your account. Check your connection and retry.")
                setLoading(false)
                return@launch
            }
            if (email != null || role == UserRole.BARBER) {
                val rawName = email?.substringBefore("@").orEmpty()
                val defaultName = if (rawName != "") {
                    rawName.substring(0, 1).uppercase(Locale.getDefault()) + rawName.substring(1)
                } else "User"

                val finalName = storedName ?: defaultName

                if (role == UserRole.BARBER) {
                    try {
                        val uid = checkNotNull(auth.currentUser?.uid) { "Sign in to edit your profile." }
                        val document = firestore.collection("barbers").document(uid).get(Source.SERVER).await()
                        if (document.exists()) {
                            val barber = barberFromDocument(document, strictServices = true).copy(email = email.orEmpty())
                            _uiState.update { it.copy(
                                currentBarber = barber,
                                services = barber.services,
                                editedName = barber.name,
                                editedBio = barber.bio,
                                editedProfileImage = barber.profileImageUrl,
                                editedCoverImage = barber.coverImageUrl,
                                editedGalleryUrls = barber.galleryUrls,
                                editedCareOptions = barber.careOptions,
                                profileReady = true
                            ) }
                        } else {
                            _uiState.update { it.copy(currentBarber = null, publicProfileMissing = true) }
                        }
                    } catch (error: FirebaseFirestoreException) {
                        Log.e("Profile", "Could not load public profile", error)
                        setError("Could not load your public profile. Check your connection and retry.")
                    } catch (error: IllegalArgumentException) {
                        Log.e("Profile", "Invalid public profile", error)
                        setError("Could not read your public profile.")
                    } catch (error: IllegalStateException) {
                        Log.e("Profile", "Cannot load public profile", error)
                        setError("Sign in to edit your public profile.")
                    }
                } else {
                    _uiState.update { it.copy(
                        editedName = finalName,
                        currentBarber = Barber(
                            id = "client_user",
                            name = finalName,
                            email = email.orEmpty(),
                            specialty = "",
                            rating = 0.0,
                            availableSlots = emptyList()
                        ),
                        profileReady = true
                    ) }
                }
            } else {
                setError("Sign in to edit your profile.")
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
        if (_uiState.value.editedGalleryUrls.size >= 12) {
            setError("You can add up to 12 portfolio photos.")
        } else uploadImage(uri, type = "gallery")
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
                            "gallery" -> it.copy(editedGalleryUrls = it.editedGalleryUrls + downloadUrl, isUploading = false)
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
        if (currentState.isSaving || currentState.isUploading || !currentState.profileReady) return
        val currentBarber = currentState.currentBarber
        if (currentBarber == null) {
            setError("Could not load your profile. Retry.")
            return
        }
        val name = currentState.editedName.trim()
        if (name.isBlank() || name.length > 80 ||
            (currentState.editedBio != currentBarber.bio && currentState.editedBio.length > 2000)) {
            setError("Enter a nickname of up to 80 characters and a bio of up to 2000 characters.")
            return
        }
        fun validUrl(url: String?): Boolean = url == null ||
            (url.length <= 2048 && url.startsWith("https://", ignoreCase = false) && url.length > 8)
        if ((currentState.editedProfileImage != currentBarber.profileImageUrl && !validUrl(currentState.editedProfileImage)) ||
            (currentState.editedCoverImage != currentBarber.coverImageUrl && !validUrl(currentState.editedCoverImage)) ||
            (currentState.editedGalleryUrls != currentBarber.galleryUrls &&
                (currentState.editedGalleryUrls.size > 12 || currentState.editedGalleryUrls.any { !validUrl(it) }))) {
            setError("Photo URLs must use HTTPS and the portfolio can contain up to 12 photos.")
            return
        }
        if (currentState.services != currentBarber.services && (currentState.services.size > 20 || currentState.services.any {
                it.name.isBlank() || it.name.length > 80 || !it.price.isFinite() ||
                    it.price < 0 || it.price > 100000 || it.durationMinutes !in 1..1440 || !validUrl(it.imageUrl)
            })) {
            setError("Check your services: use valid names, prices, and durations, with at most 20 services.")
            return
        }

        val updatedBarber = currentBarber.copy(
            name = name,
            bio = if (currentState.userRole == UserRole.BARBER) currentState.editedBio else "",
            profileImageUrl = currentState.editedProfileImage,
            coverImageUrl = currentState.editedCoverImage,
            galleryUrls = currentState.editedGalleryUrls,
            services = if (currentState.userRole == UserRole.BARBER) currentState.services else emptyList(),
            careOptions = if (currentState.userRole == UserRole.BARBER) currentState.editedCareOptions else emptySet()
        )

        viewModelScope.launch {
            clearError()
            _uiState.update { it.copy(isSaving = true, saveSuccess = false) }
            if (currentState.userRole == UserRole.BARBER) {
                val uid = auth.currentUser?.uid
                if (uid == null || uid != currentBarber.id) {
                    _uiState.update { it.copy(isSaving = false) }
                    setError("Sign in again to save your profile.")
                    return@launch
                }
                val changes = mutableMapOf<String, Any?>()
                if (updatedBarber.name != currentBarber.name) changes["name"] = updatedBarber.name
                if (updatedBarber.bio != currentBarber.bio) changes["bio"] = updatedBarber.bio
                if (updatedBarber.profileImageUrl != currentBarber.profileImageUrl) changes["profileImageUrl"] = updatedBarber.profileImageUrl
                if (updatedBarber.coverImageUrl != currentBarber.coverImageUrl) changes["coverImageUrl"] = updatedBarber.coverImageUrl
                if (updatedBarber.galleryUrls != currentBarber.galleryUrls) changes["portfolioImageUrls"] = updatedBarber.galleryUrls
                if (updatedBarber.careOptions != currentBarber.careOptions) {
                    changes["isAtShop"] = BarberCareOption.AT_SHOP in updatedBarber.careOptions
                    changes["acceptsWalkIns"] = BarberCareOption.WALK_INS in updatedBarber.careOptions
                    changes["inclusiveCareOptions"] = updatedBarber.careOptions
                        .filter { it != BarberCareOption.AT_SHOP && it != BarberCareOption.WALK_INS }.map { it.name }
                }
                if (updatedBarber.services != currentBarber.services) {
                    changes["publicServices"] = updatedBarber.services.map { service ->
                        mapOf("name" to service.name.trim(), "price" to service.price,
                            "durationMinutes" to service.durationMinutes, "imageUrl" to service.imageUrl)
                    }
                }
                try {
                    if (changes.isNotEmpty()) {
                        val profile = firestore.collection("barbers").document(uid)
                        val user = firestore.collection("users").document(uid)
                        firestore.runTransaction { transaction ->
                            check(transaction.get(profile).exists()) { "Public profile no longer exists" }
                            transaction.update(profile, changes)
                            if ("name" in changes) transaction.update(user, "name", name)
                        }.await()
                    }
                    _uiState.update { it.copy(isSaving = false, currentBarber = updatedBarber, editedName = name, saveSuccess = true) }
                } catch (error: FirebaseFirestoreException) {
                    Log.e("Profile", "Failed to save public profile", error)
                    _uiState.update { it.copy(isSaving = false) }
                    setError("Could not save your public profile. Check your connection and retry.")
                } catch (error: IllegalStateException) {
                    Log.e("Profile", "Public profile changed", error)
                    _uiState.update { it.copy(isSaving = false) }
                    setError("Your public profile is no longer available. Return to the dashboard.")
                }
            } else {
                authRepository.updateUserName(name).fold(
                    onSuccess = {
                        _uiState.update { it.copy(isSaving = false, currentBarber = updatedBarber, editedName = name, saveSuccess = true) }
                    },
                    onFailure = { error ->
                        Log.e("Profile", "Failed to save account name", error)
                        _uiState.update { it.copy(isSaving = false) }
                        setError("Could not save your profile. Check your connection and retry.")
                    }
                )
            }
        }
    }
}
