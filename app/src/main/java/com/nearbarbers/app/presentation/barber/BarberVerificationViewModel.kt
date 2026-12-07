package com.nearbarbers.app.presentation.barber

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.functions.FirebaseFunctions
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class VerificationState(
    val loading: Boolean = true,
    val status: String? = null,
    val saving: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class BarberVerificationViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) : ViewModel() {
    private val state = MutableStateFlow(VerificationState())
    val uiState: StateFlow<VerificationState> = state
    private var listener: ListenerRegistration? = null
    private var loadVersion = 0

    init { refresh() }

    fun refresh() {
        listener?.remove()
        val version = ++loadVersion
        val uid = auth.currentUser?.uid
        if (uid == null) {
            state.update { it.copy(loading = false, error = "Sign in to request verification.") }
            return
        }
        state.update { it.copy(loading = true, error = null) }
        val ref = db.collection("barberVerifications").document(uid)
        ref.get(Source.SERVER).addOnFailureListener {
            if (version == loadVersion && state.value.loading) {
                Log.e("BarberVerification", "Verification server check failed", it)
                state.update { current -> current.copy(loading = false, error = "Could not load verification status.") }
            }
        }
        listener = ref
            .addSnapshotListener(MetadataChanges.INCLUDE) { doc, error ->
                if (version != loadVersion) return@addSnapshotListener
                if (error != null) {
                    Log.e("BarberVerification", "Verification load failed", error)
                    state.update { it.copy(loading = false, error = "Could not load verification status.") }
                } else if (doc != null && !doc.metadata.isFromCache) {
                    val status = doc.getString("status")
                    if (doc.exists() && status !in setOf("PENDING", "APPROVED", "REJECTED", "REVOKED")) {
                        state.update { it.copy(loading = false, error = "Invalid verification status.") }
                    } else {
                        state.update {
                            it.copy(loading = false, status = status,
                                error = if (it.error == "Could not load verification status.") null else it.error)
                        }
                    }
                }
            }
    }

    fun submit(license: String, credentialType: String?, hasInsurance: Boolean) {
        if (state.value.saving) return
        if (credentialType !in setOf("CA_BARBER_LICENSE", "NY_BARBER_LICENSE", "MX_CONOCER_CERTIFICATE")) {
            state.update { it.copy(error = "Select a credential.") }
            return
        }
        if (license.isBlank() || license.length > 100) {
            state.update { it.copy(error = "Enter a credential number (up to 100 characters).") }
            return
        }
        state.update { it.copy(saving = true, error = null) }
        FirebaseFunctions.getInstance().getHttpsCallable("manageBarberVerification")
            .call(mapOf("operation" to "submit", "licenseNumber" to license,
                "credentialType" to credentialType, "hasInsurance" to hasInsurance))
            .addOnSuccessListener { state.update { it.copy(saving = false) } }
            .addOnFailureListener {
                Log.e("BarberVerification", "Submission failed", it)
                state.update { current -> current.copy(saving = false, error = it.localizedMessage ?: "Submission failed.") }
            }
    }

    override fun onCleared() { loadVersion++; listener?.remove() }
}

data class VerificationRequest(
    val barberId: String,
    val submissionId: String,
    val license: String,
    val credentialType: String?,
    val hasInsurance: Boolean,
    val status: String
)

data class VerificationReviewState(
    val loading: Boolean = true,
    val requests: List<VerificationRequest> = emptyList(),
    val saving: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class VerificationReviewViewModel @Inject constructor(private val db: FirebaseFirestore) : ViewModel() {
    private val state = MutableStateFlow(VerificationReviewState())
    val uiState: StateFlow<VerificationReviewState> = state
    private var listener: ListenerRegistration? = null
    private var loadVersion = 0

    init { refresh() }

    fun refresh() {
        listener?.remove()
        val version = ++loadVersion
        state.update { it.copy(loading = true, error = null) }
        val collection = db.collection("barberVerifications")
        collection.get(Source.SERVER).addOnFailureListener {
            if (version == loadVersion && state.value.loading) {
                Log.e("VerificationReview", "Review server check failed", it)
                state.update { current -> current.copy(loading = false, error = "Could not load verification requests.") }
            }
        }
        listener = collection.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (version != loadVersion) return@addSnapshotListener
            if (error != null) {
                Log.e("VerificationReview", "Review list failed", error)
                state.update { it.copy(loading = false, requests = emptyList(), error = "Could not load verification requests.") }
            } else if (snapshot != null && !snapshot.metadata.isFromCache) {
                try {
                    val requests = snapshot.documents.map {
                        VerificationRequest(
                            it.id, requireNotNull(it.getString("submissionId")),
                            requireNotNull(it.getString("licenseNumber")),
                            it.getString("credentialType"),
                            requireNotNull(it.getBoolean("hasInsurance")),
                            requireNotNull(it.getString("status"))
                        )
                    }.sortedBy { it.status != "PENDING" }
                    state.update {
                        it.copy(loading = false, requests = requests,
                            error = if (it.error == "Could not load verification requests.") null else it.error)
                    }
                } catch (error: IllegalArgumentException) {
                    Log.e("VerificationReview", "Invalid request", error)
                    state.update { it.copy(loading = false, requests = emptyList(), error = "Invalid verification data.") }
                }
            }
        }
    }

    fun decide(request: VerificationRequest, decision: String) {
        if (state.value.saving) return
        state.update { it.copy(saving = true, error = null) }
        FirebaseFunctions.getInstance().getHttpsCallable("manageBarberVerification")
            .call(mapOf("operation" to "review", "barberId" to request.barberId,
                "submissionId" to request.submissionId, "decision" to decision))
            .addOnSuccessListener { state.update { it.copy(saving = false) } }
            .addOnFailureListener {
                Log.e("VerificationReview", "Review failed", it)
                state.update { current -> current.copy(saving = false, error = it.localizedMessage ?: "Review failed.") }
            }
    }

    override fun onCleared() { loadVersion++; listener?.remove() }
}
