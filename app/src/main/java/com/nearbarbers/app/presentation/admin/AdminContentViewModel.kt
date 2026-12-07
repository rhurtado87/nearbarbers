package com.nearbarbers.app.presentation.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.functions.FirebaseFunctions
import com.nearbarbers.app.domain.shop.ShopProduct
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

enum class AdminContentType(val apiValue: String) {
    EVENT("event"), PRODUCT("product")
}

data class AdminContentEntry(
    val id: String,
    val type: AdminContentType,
    val title: String,
    val description: String,
    val imageUrl: String,
    val published: Boolean,
    val provider: String = "",
    val location: String = "",
    val date: String = "",
    val actionUrl: String = "",
    val priceMinor: Long = 0,
    val currency: String = "USD"
)

data class AdminContentUiState(
    val type: AdminContentType = AdminContentType.EVENT,
    val items: List<AdminContentEntry> = emptyList(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val saveVersion: Int = 0
)

internal fun parsePriceMinor(input: String): Long {
    require(input.matches(Regex("""\d{1,7}(\.\d{1,2})?"""))) { "Enter a valid price with up to two decimal places." }
    val amount = BigDecimal(input).movePointRight(2).longValueExact()
    require(amount <= 100_000_000L) { "Price is too large." }
    return amount
}

@HiltViewModel
class AdminContentViewModel @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : ViewModel() {
    private val functions = FirebaseFunctions.getInstance()
    private val _uiState = MutableStateFlow(AdminContentUiState())
    val uiState: StateFlow<AdminContentUiState> = _uiState
    private var loadVersion = 0

    init {
        load(AdminContentType.EVENT)
    }

    fun load(type: AdminContentType = _uiState.value.type) {
        val version = ++loadVersion
        _uiState.update { it.copy(type = type, loading = true, items = emptyList(), error = null) }
        val collection = if (type == AdminContentType.EVENT) "academyContent" else "shopProducts"
        val query = firestore.collection(collection).let {
            if (type == AdminContentType.EVENT) it.whereEqualTo("type", "EVENT") else it
        }
        query.get(Source.SERVER).addOnSuccessListener { result ->
            if (version != loadVersion) return@addOnSuccessListener
            try {
                val items = result.documents.map { document ->
                    val data = requireNotNull(document.data)
                    if (type == AdminContentType.EVENT) {
                        fun string(key: String) = requireNotNull(data[key] as? String) { "Invalid event field: $key" }
                        AdminContentEntry(
                            id = document.id,
                            type = type,
                            title = string("title"),
                            description = string("description"),
                            imageUrl = string("imageUrl"),
                            published = requireNotNull(data["published"] as? Boolean),
                            provider = string("providerName"),
                            location = string("location"),
                            date = string("dateLabel"),
                            actionUrl = string("actionUrl")
                        )
                    } else {
                        val product = ShopProduct.fromData(document.id, data)
                        AdminContentEntry(
                            id = product.id,
                            type = type,
                            title = product.name,
                            description = product.description,
                            imageUrl = product.imageUrl,
                            published = product.published,
                            priceMinor = product.priceMinor,
                            currency = product.currency
                        )
                    }
                }.sortedBy { it.title.lowercase() }
                _uiState.update { it.copy(items = items, loading = false) }
            } catch (error: IllegalArgumentException) {
                Log.e("AdminContent", "Invalid content data", error)
                _uiState.update { it.copy(loading = false, error = "Content could not be read. Check the stored data.") }
            }
        }.addOnFailureListener { error ->
            if (version == loadVersion) {
                Log.e("AdminContent", "Content load failed", error)
                _uiState.update { it.copy(loading = false, error = error.localizedMessage ?: "Content could not be loaded.") }
            }
        }
    }

    fun save(type: AdminContentType, id: String?, content: Map<String, Any>) {
        val request = mutableMapOf<String, Any>(
            "type" to type.apiValue,
            "operation" to if (id == null) "create" else "update",
            "content" to content
        )
        if (id != null) request["id"] = id
        perform(request)
    }

    fun publish(item: AdminContentEntry) {
        perform(mapOf("type" to item.type.apiValue, "operation" to "publish", "id" to item.id, "published" to !item.published))
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun delete(item: AdminContentEntry) {
        perform(mapOf("type" to item.type.apiValue, "operation" to "delete", "id" to item.id))
    }

    private fun perform(request: Map<String, Any>) {
        if (_uiState.value.saving) return
        val user = auth.currentUser
        if (user == null) {
            _uiState.update { it.copy(error = "Sign in again before making changes.") }
            return
        }
        _uiState.update { it.copy(saving = true, error = null) }
        user.getIdToken(true).addOnSuccessListener {
            functions.getHttpsCallable("manageAdminContent").call(request)
                .addOnSuccessListener {
                    _uiState.update { state -> state.copy(saving = false, saveVersion = state.saveVersion + 1) }
                    load()
                }
                .addOnFailureListener { error -> operationFailed(error) }
        }.addOnFailureListener { error -> operationFailed(error) }
    }

    private fun operationFailed(error: Exception) {
        Log.e("AdminContent", "Content update failed", error)
        _uiState.update { it.copy(saving = false, error = error.localizedMessage ?: "Content update failed.") }
    }
}
