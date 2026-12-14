package com.nearbarbers.app.presentation.barber

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.domain.barber.Barber
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class BarberDashboardUiState(
    val isWorkingToday: Boolean = false,
    val isTeachingToday: Boolean = false,
    val teacherApproved: Boolean = false,
    val teacherStatusLoaded: Boolean = false,
    val teacherStatusFailed: Boolean = false,
    val profileLoaded: Boolean = false,
    val profileExists: Boolean = false,
    val basicProfile: Boolean = false,
    val profileSaveVersion: Int = 0,
    val currentBarber: Barber? = null
)

private val basicProfileFields = setOf(
    "name", "shopCity", "specialties", "isWorkingToday", "isTeachingToday",
    "bio", "profileImageUrl", "coverImageUrl", "portfolioImageUrls",
    "inclusiveCareOptions", "isAtShop", "acceptsWalkIns", "publicServices"
)

private fun isBasicProfile(document: DocumentSnapshot): Boolean =
    document.data?.keys?.let { keys ->
        keys.all { it in basicProfileFields } && keys.containsAll(setOf("name", "shopCity", "specialties"))
    } == true

@HiltViewModel
class BarberDashboardViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : BaseViewModel() {
    private val state = MutableStateFlow(BarberDashboardUiState())
    val uiState: StateFlow<BarberDashboardUiState> = state
    private var profileListener: ListenerRegistration? = null

    fun refresh() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            setError("Sign in to manage your working status.")
            return
        }
        setLoading(true)
        clearError()
        state.update { it.copy(teacherStatusLoaded = false, teacherStatusFailed = false) }
        firestore.collection("teacherVerifications").document(uid).get(Source.SERVER)
            .addOnSuccessListener { verification ->
                state.update { it.copy(teacherStatusLoaded = true, teacherStatusFailed = false, teacherApproved = verification.getString("status") == "APPROVED") }
            }
            .addOnFailureListener { error ->
                Log.e("BarberDashboard", "Failed to load teacher verification", error)
                state.update { it.copy(teacherStatusFailed = true) }
            }
        profileListener?.remove()
        profileListener = null
        state.update { it.copy(profileLoaded = false) }
        val ref = firestore.collection("barbers").document(uid)
        ref.get(Source.SERVER)
            .addOnSuccessListener { document ->
                if (!updateProfile(document)) {
                    setLoading(false)
                    return@addOnSuccessListener
                }
                setLoading(false)
                var serverSnapshotSeen = false
                profileListener = ref.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    if (error != null) {
                        Log.e("BarberDashboard", "Failed to listen for profile changes", error)
                        state.update { it.copy(profileLoaded = false) }
                        setError("Could not update your public profile. Retry.")
                    } else if (snapshot != null) {
                        if (snapshot.metadata.isFromCache) {
                            if (serverSnapshotSeen) {
                                state.update { it.copy(profileLoaded = false) }
                                setError("Connection lost. Retry to update your status.")
                            }
                        } else if (!snapshot.metadata.hasPendingWrites()) {
                            serverSnapshotSeen = true
                            if (updateProfile(snapshot) && state.value.teacherStatusLoaded) clearError()
                        }
                    }
                }
            }
            .addOnFailureListener { error ->
                Log.e("BarberDashboard", "Failed to load public profile", error)
                setError("Could not load your public profile. Check your connection and retry.")
                setLoading(false)
            }
    }

    private fun updateProfile(document: DocumentSnapshot): Boolean {
        return try {
            val barber = if (document.exists()) barberFromDocument(document) else null
            state.update { current ->
                current.copy(
                    isWorkingToday = barber?.isWorkingToday == true,
                    isTeachingToday = document.getBoolean("isTeachingToday") == true,
                    profileLoaded = true,
                    profileExists = barber != null,
                    basicProfile = barber != null && isBasicProfile(document),
                    currentBarber = barber
                )
            }
            true
        } catch (error: IllegalArgumentException) {
            Log.e("BarberDashboard", "Invalid public profile", error)
            state.update { it.copy(profileLoaded = false) }
            setError("Could not read your public profile.")
            false
        }
    }

    fun savePublicProfile(name: String, city: String, specialty: String) {
        if (isLoading.value) return
        val cleanName = name.trim()
        val cleanCity = city.trim()
        val cleanSpecialty = specialty.trim()
        if (cleanName.isEmpty() || cleanName.length > 80 || cleanCity.length > 80 || cleanSpecialty.length > 80) {
            setError("Enter a name and keep each field within 80 characters.")
            return
        }
        val uid = auth.currentUser?.uid
        if (uid == null) {
            setError("Sign in to set up your public profile.")
            return
        }
        val ref = firestore.collection("barbers").document(uid)
        val data = mapOf(
            "name" to cleanName,
            "shopCity" to cleanCity,
            "specialties" to if (cleanSpecialty.isEmpty()) emptyList() else listOf(cleanSpecialty)
        )
        val editing = state.value.profileExists
        setLoading(true)
        clearError()
        firestore.runTransaction { transaction ->
            val document = transaction.get(ref)
            if (editing) {
                check(document.exists() && isBasicProfile(document)) { "Public profile changed" }
                transaction.update(ref, data)
            } else {
                check(!document.exists()) { "Public profile already exists" }
                transaction.set(ref, data + ("isWorkingToday" to false))
            }
        }.addOnSuccessListener {
            state.update { it.copy(profileSaveVersion = it.profileSaveVersion + 1) }
            refresh()
        }.addOnFailureListener { error ->
            Log.e("BarberDashboard", "Failed to save public profile", error)
            setError("Could not save your public profile. Refresh and retry.")
            setLoading(false)
        }
    }

    fun toggleWorkingStatus(isWorking: Boolean) {
        if (isLoading.value || !state.value.profileLoaded || !state.value.profileExists) return
        val uid = auth.currentUser?.uid
        if (uid == null) {
            setError("Sign in to manage your working status.")
            return
        }

        setLoading(true)
        clearError()
        val ref = firestore.collection("barbers").document(uid)
        firestore.runTransaction { transaction ->
            transaction.update(ref, "isWorkingToday", isWorking)
        }
            .addOnSuccessListener {
                state.update { current ->
                    current.copy(
                        isWorkingToday = isWorking,
                        currentBarber = current.currentBarber?.copy(isWorkingToday = isWorking)
                    )
                }
                setLoading(false)
            }
            .addOnFailureListener { error ->
                Log.e("BarberDashboard", "Failed to update working status", error)
                setError("Could not update your working status. Check your connection and retry.")
                setLoading(false)
            }
    }

    fun toggleTeachingStatus(isTeaching: Boolean) {
        if (isLoading.value || !state.value.profileLoaded || !state.value.profileExists ||
            !state.value.teacherStatusLoaded || (isTeaching && !state.value.teacherApproved)) return
        val uid = auth.currentUser?.uid
        if (uid == null) {
            setError("Sign in to manage your teaching status.")
            return
        }
        setLoading(true)
        clearError()
        val ref = firestore.collection("barbers").document(uid)
        firestore.runTransaction { transaction ->
            transaction.update(ref, "isTeachingToday", isTeaching)
        }.addOnSuccessListener {
            state.update { it.copy(isTeachingToday = isTeaching) }
            setLoading(false)
        }.addOnFailureListener { error ->
            Log.e("BarberDashboard", "Failed to update teaching status", error)
            setError("Could not update your teaching status. Check your connection and retry.")
            setLoading(false)
        }
    }

    fun dismissError() = clearError()

    override fun onCleared() {
        profileListener?.remove()
        super.onCleared()
    }
}
