package com.nearbarbers.app.presentation.teacher

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.URI
import java.net.URISyntaxException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class TeacherClass(
    val id: String,
    val title: String,
    val description: String,
    val providerName: String,
    val location: String,
    val dateLabel: String,
    val actionUrl: String,
    val published: Boolean,
    val createdAtMillis: Long
)

data class TeacherState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val status: String? = null,
    val country: String? = null,
    val classes: List<TeacherClass> = emptyList(),
    val error: String? = null,
    val saveVersion: Int = 0
)

@HiltViewModel
class TeacherViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) : ViewModel() {
    private val state = MutableStateFlow(TeacherState())
    val uiState: StateFlow<TeacherState> = state

    init { refresh() }

    fun refresh() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            state.update { it.copy(loading = false, error = "Sign in to access the teacher dashboard.") }
            return
        }
        state.update { it.copy(loading = true, error = null) }
        db.collection("teacherVerifications").document(uid).get(Source.SERVER)
            .addOnSuccessListener { doc ->
                val status = doc.getString("status")
                if (doc.exists() && status !in setOf("PENDING", "APPROVED", "REJECTED")) {
                    state.update { it.copy(loading = false, error = "Invalid teacher verification status.") }
                } else if (status == "APPROVED") {
                    db.collection("academyContent").whereEqualTo("teacherId", uid).get(Source.SERVER)
                        .addOnSuccessListener { result ->
                            try {
                                val classes = result.documents.map { item ->
                                    TeacherClass(
                                        item.id, requireNotNull(item.getString("title")),
                                        requireNotNull(item.getString("description")),
                                        requireNotNull(item.getString("providerName")),
                                        requireNotNull(item.getString("location")),
                                        requireNotNull(item.getString("dateLabel")),
                                        requireNotNull(item.getString("actionUrl")),
                                        requireNotNull(item.getBoolean("published")),
                                        requireNotNull(item.getLong("createdAtMillis"))
                                    )
                                }
                                state.update { it.copy(loading = false, status = status, country = doc.getString("countryCode"), classes = classes) }
                            } catch (error: IllegalArgumentException) {
                                Log.e("Teacher", "Invalid class data", error)
                                state.update { it.copy(loading = false, error = "Invalid class data.") }
                            }
                        }.addOnFailureListener { fail("Could not load classes.", it) }
                } else {
                    state.update { it.copy(loading = false, status = status, country = doc.getString("countryCode"), classes = emptyList()) }
                }
            }.addOnFailureListener { fail("Could not load teacher verification.", it) }
    }

    fun apply(country: String, license: String) {
        if (state.value.saving) return
        val uid = auth.currentUser?.uid ?: return fail("Sign in to apply.")
        if (country !in setOf("US", "MX") || (country == "MX" && license.trim().isEmpty()) || license.length > 100) {
            return fail("Choose a country and enter a Mexico teaching license number (up to 100 characters).")
        }
        save(db.collection("teacherVerifications").document(uid).set(
            mapOf("countryCode" to country, "licenseNumber" to if (country == "MX") license.trim() else "",
                "status" to "PENDING", "submissionId" to db.collection("teacherVerifications").document().id)
        ))
    }

    fun saveClass(item: TeacherClass?, title: String, description: String, provider: String, location: String, date: String, url: String) {
        if (state.value.saving) return
        val uid = auth.currentUser?.uid ?: return fail("Sign in to manage classes.")
        val country = state.value.country
        if (state.value.status != "APPROVED" || country !in setOf("US", "MX")) {
            return fail("Teacher approval is required to manage classes.")
        }
        val link = url.trim()
        val safeLink = Regex("^https://([A-Za-z0-9]+(-?[A-Za-z0-9]+)*\\.)*[A-Za-z]+(-?[A-Za-z0-9]+)*(:[0-9]+)?(/[A-Za-z0-9._~/-]*)?(\\?[A-Za-z0-9._~=&+-]*)?(#[A-Za-z0-9._~-]*)?$")
        val validLink = if (link.isEmpty()) true else try {
            safeLink.matches(link) && !URI(link).host.isNullOrEmpty()
        } catch (_: URISyntaxException) {
            false
        }
        if (title.isBlank() || title.length > 100 || description.length > 1500 || provider.length > 100 ||
            location.length > 160 || date.length > 80 || url.length > 2048 ||
            !validLink) {
            return fail("Enter a title and valid class details. Links must use HTTPS.")
        }
        val ref = if (item == null) db.collection("academyContent").document()
            else db.collection("academyContent").document(item.id)
        val now = System.currentTimeMillis()
        val fields = mapOf(
            "title" to title.trim(), "description" to description.trim(), "providerName" to provider.trim(),
            "location" to location.trim(), "dateLabel" to date.trim(), "actionUrl" to link,
            "updatedAtMillis" to now
        )
        if (item == null) {
            save(ref.set(fields + mapOf(
                "type" to "COURSE", "teacherId" to uid, "teacherCountry" to country, "imageUrl" to "", "tags" to emptyList<String>(),
                "published" to false, "order" to 0, "createdAtMillis" to now
            )))
        } else {
            save(ref.update(fields))
        }
    }

    fun publish(item: TeacherClass) {
        if (state.value.saving) return
        save(db.collection("academyContent").document(item.id).update(
            mapOf("published" to !item.published, "updatedAtMillis" to System.currentTimeMillis())
        ))
    }

    fun delete(item: TeacherClass) {
        if (state.value.saving) return
        save(db.collection("academyContent").document(item.id).delete())
    }

    private fun save(task: com.google.android.gms.tasks.Task<Void>) {
        state.update { it.copy(saving = true, error = null) }
        task.addOnSuccessListener {
            state.update { it.copy(saving = false, saveVersion = it.saveVersion + 1) }
            refresh()
        }.addOnFailureListener { fail("Could not save. Please try again.", it) }
    }

    private fun fail(message: String, error: Exception? = null) {
        if (error != null) Log.e("Teacher", message, error)
        state.update { it.copy(loading = false, saving = false, error = message) }
    }
}

data class TeacherRequest(val id: String, val country: String, val license: String, val status: String, val submissionId: String)
data class TeacherReviewState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val requests: List<TeacherRequest> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class TeacherReviewViewModel @Inject constructor(private val db: FirebaseFirestore) : ViewModel() {
    private val state = MutableStateFlow(TeacherReviewState())
    val uiState: StateFlow<TeacherReviewState> = state

    init { refresh() }

    fun refresh() {
        state.update { it.copy(loading = true, error = null) }
        db.collection("teacherVerifications").get(Source.SERVER).addOnSuccessListener { result ->
            try {
                val requests = result.documents.map {
                    TeacherRequest(it.id, requireNotNull(it.getString("countryCode")),
                        requireNotNull(it.getString("licenseNumber")), requireNotNull(it.getString("status")),
                        requireNotNull(it.getString("submissionId")))
                }.sortedBy { it.status != "PENDING" }
                state.update { it.copy(loading = false, requests = requests) }
            } catch (error: IllegalArgumentException) {
                Log.e("TeacherReview", "Invalid request", error)
                state.update { it.copy(loading = false, error = "Invalid teacher request.") }
            }
        }.addOnFailureListener {
            Log.e("TeacherReview", "Failed to load requests", it)
            state.update { current -> current.copy(loading = false, error = "Could not load teacher requests.") }
        }
    }

    fun decide(request: TeacherRequest, decision: String) {
        if (state.value.saving) return
        state.update { it.copy(saving = true, error = null) }
        val ref = db.collection("teacherVerifications").document(request.id)
        db.runTransaction { transaction ->
            val current = transaction.get(ref)
            check(current.getString("submissionId") == request.submissionId && current.getString("status") == "PENDING") {
                "The request has changed."
            }
            transaction.update(ref, "status", decision)
        }
            .addOnSuccessListener { state.update { it.copy(saving = false) }; refresh() }
            .addOnFailureListener {
                Log.e("TeacherReview", "Review failed", it)
                state.update { current -> current.copy(saving = false, error = "Could not save the decision. Refresh and retry.") }
            }
    }
}
