package com.nearbarbers.app.presentation.appointments

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.Timestamp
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

data class AppointmentItem(
    val id: String,
    val client: String,
    val service: String,
    val startsAt: Timestamp,
    val status: String
)

data class AppointmentsState(
    val loading: Boolean = true,
    val appointments: List<AppointmentItem> = emptyList(),
    val saving: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class AppointmentsViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) : ViewModel() {
    private val state = MutableStateFlow(AppointmentsState())
    val uiState: StateFlow<AppointmentsState> = state
    private var listener: ListenerRegistration? = null
    private var loadVersion = 0
    private var clientMode = false

    fun activate(isClient: Boolean) {
        clientMode = isClient
        refresh()
    }

    fun refresh() {
        listener?.remove()
        val version = ++loadVersion
        val uid = auth.currentUser?.uid
        if (uid == null) {
            state.update { it.copy(loading = false, error = "Sign in to see appointments.") }
            return
        }
        state.update { it.copy(loading = true, error = null) }
        val query = db.collection("appointments").whereEqualTo(if (clientMode) "userId" else "barberId", uid)
        query.get(Source.SERVER).addOnFailureListener {
            if (version == loadVersion && state.value.loading) {
                Log.e("Appointments", "Appointment server check failed", it)
                state.update { current -> current.copy(loading = false, error = "Could not load appointments.") }
            }
        }
        listener = query
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (version != loadVersion) return@addSnapshotListener
                if (error != null) {
                    Log.e("Appointments", "Appointment load failed", error)
                    state.update { it.copy(loading = false, appointments = emptyList(), error = "Could not load appointments.") }
                } else if (snapshot != null && !snapshot.metadata.isFromCache) {
                    try {
                        val appointments = snapshot.documents.map { doc ->
                            val status = requireNotNull(doc.getString("status"))
                            require(status in setOf("PENDING", "APPROVED", "DECLINED", "CANCELLED", "COMPLETED"))
                            AppointmentItem(
                                doc.id, if (clientMode) doc.getString("barberName") ?: "Barber (name unavailable)"
                                    else requireNotNull(doc.getString("clientName")),
                                requireNotNull(doc.getString("serviceName")),
                                requireNotNull(doc.getTimestamp("startsAt")), status
                            ).also { require(it.client.isNotBlank() && it.service.isNotBlank()) }
                        }.sortedBy { it.startsAt }
                        state.update {
                            it.copy(loading = false, appointments = appointments,
                                error = if (it.error == "Could not load appointments.") null else it.error)
                        }
                    } catch (error: IllegalArgumentException) {
                        Log.e("Appointments", "Invalid appointment data", error)
                        state.update { it.copy(loading = false, appointments = emptyList(), error = "Invalid appointment data.") }
                    }
                }
            }
    }

    fun decide(id: String, decision: String) {
        if (state.value.saving) return
        state.update { it.copy(saving = true, error = null) }
        FirebaseFunctions.getInstance().getHttpsCallable("manageAppointmentStatus")
            .call(mapOf("id" to id, "decision" to decision))
            .addOnSuccessListener { state.update { it.copy(saving = false) } }
            .addOnFailureListener {
                Log.e("Appointments", "Appointment decision failed", it)
                state.update { current -> current.copy(saving = false, error = it.localizedMessage ?: "Appointment update failed.") }
            }
    }

    fun cancel(id: String) {
        if (state.value.saving) return
        state.update { it.copy(saving = true, error = null) }
        FirebaseFunctions.getInstance().getHttpsCallable("booking")
            .call(mapOf("operation" to "cancel", "id" to id))
            .addOnSuccessListener { state.update { it.copy(saving = false) } }
            .addOnFailureListener {
                Log.e("Appointments", "Appointment cancellation failed", it)
                state.update { current -> current.copy(saving = false, error = it.localizedMessage ?: "Cancellation failed.") }
            }
    }

    override fun onCleared() { loadVersion++; listener?.remove() }
}
