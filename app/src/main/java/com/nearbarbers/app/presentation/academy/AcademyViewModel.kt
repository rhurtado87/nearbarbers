package com.nearbarbers.app.presentation.academy

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.presentation.barber.barberFromDocument
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.URI
import java.net.URISyntaxException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class AcademyItem(
    val id: String,
    val type: String,
    val title: String,
    val description: String,
    val providerName: String,
    val imageUrl: String,
    val location: String,
    val dateLabel: String,
    val actionUrl: String,
    val order: Long,
    val teacherId: String? = null
) {
    companion object {
        fun fromData(id: String, data: Map<String, Any>): AcademyItem {
            fun string(field: String): String =
                requireNotNull(data[field] as? String) { "Invalid academy field: $field" }

            val type = string("type")
            require(type in listOf("SCHOOL", "COURSE", "EVENT")) { "Invalid academy type" }
            val title = string("title")
            require(title.isNotBlank()) { "Academy title is empty" }
            val actionUrl = string("actionUrl")
            val imageUrl = string("imageUrl")
            fun requireHttps(url: String, field: String) {
                if (url.isEmpty()) return
                val uri = try {
                    URI(url)
                } catch (error: URISyntaxException) {
                    throw IllegalArgumentException("Invalid academy $field", error)
                }
                require(uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
                    "Academy $field must use HTTPS"
                }
            }
            requireHttps(actionUrl, "link")
            requireHttps(imageUrl, "image URL")
            val teacherId = if ("teacherId" in data) {
                val value = requireNotNull(data["teacherId"] as? String) { "Invalid academy teacher ID" }
                require(value.isNotBlank() && '/' !in value) { "Invalid academy teacher ID" }
                value
            } else null
            return AcademyItem(
                id = id,
                type = type,
                title = title,
                description = string("description"),
                providerName = string("providerName"),
                imageUrl = imageUrl,
                location = string("location"),
                dateLabel = string("dateLabel"),
                actionUrl = actionUrl,
                order = requireNotNull(data["order"] as? Long) { "Invalid academy order" },
                teacherId = teacherId
            )
        }
    }
}

internal fun filterAcademyItems(items: List<AcademyItem>, type: String, query: String): List<AcademyItem> {
    val search = query.trim()
    return items.filter { item ->
        (type == "ALL" || item.type == type) &&
            (search.isEmpty() || listOf(item.title, item.description, item.providerName, item.location, item.dateLabel)
                .any { it.contains(search, ignoreCase = true) })
    }
}

sealed interface AcademyUiState {
    data object Loading : AcademyUiState
    data object Error : AcademyUiState
    data class Loaded(val items: List<AcademyItem>) : AcademyUiState
}

@HiltViewModel
class AcademyViewModel @Inject constructor(
    private val firestore: FirebaseFirestore
) : ViewModel() {
    private val _uiState = MutableStateFlow<AcademyUiState>(AcademyUiState.Loading)
    val uiState: StateFlow<AcademyUiState> = _uiState
    private val _loadingTeacherProfile = MutableStateFlow(false)
    val loadingTeacherProfile: StateFlow<Boolean> = _loadingTeacherProfile

    init {
        refresh()
    }

    fun refresh() {
        _uiState.value = AcademyUiState.Loading
        firestore.collection("academyContent")
            .whereEqualTo("published", true)
            .get(Source.SERVER)
            .addOnSuccessListener { snapshot ->
                try {
                    val items = snapshot.documents.map { document ->
                        AcademyItem.fromData(document.id, requireNotNull(document.data))
                    }.sortedWith(compareBy<AcademyItem> { it.order }.thenBy { it.title })
                    _uiState.value = AcademyUiState.Loaded(items)
                } catch (error: IllegalArgumentException) {
                    Log.e("AcademyViewModel", "Invalid academy content", error)
                    _uiState.value = AcademyUiState.Error
                }

            }
            .addOnFailureListener { error ->
                Log.e("AcademyViewModel", "Failed to load academy content", error)
                _uiState.value = AcademyUiState.Error
            }
    }

    fun openTeacherProfile(teacherId: String, onResult: (Result<Barber>) -> Unit) {
        if (_loadingTeacherProfile.value) return
        _loadingTeacherProfile.value = true
        firestore.collection("barbers").document(teacherId).get(Source.SERVER)
            .addOnSuccessListener { document ->
                _loadingTeacherProfile.value = false
                val result = try {
                    require(document.exists()) { "Teacher profile not found" }
                    Result.success(barberFromDocument(document))
                } catch (error: IllegalArgumentException) {
                    Log.e("AcademyViewModel", "Could not read teacher profile", error)
                    Result.failure(error)
                }
                onResult(result)
            }
            .addOnFailureListener { error ->
                _loadingTeacherProfile.value = false
                Log.e("AcademyViewModel", "Failed to load teacher profile", error)
                onResult(Result.failure(error))
            }
    }
}
