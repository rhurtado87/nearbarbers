package com.nearbarbers.app.presentation.shop

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.nearbarbers.app.domain.shop.ShopProduct
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface ShopUiState {
    data object Loading : ShopUiState
    data object Error : ShopUiState
    data class Loaded(val products: List<ShopProduct>) : ShopUiState
}

@HiltViewModel
class ShopViewModel @Inject constructor(private val firestore: FirebaseFirestore) : ViewModel() {
    private val _uiState = MutableStateFlow<ShopUiState>(ShopUiState.Loading)
    val uiState: StateFlow<ShopUiState> = _uiState

    init {
        refresh()
    }

    fun refresh() {
        _uiState.value = ShopUiState.Loading
        firestore.collection("shopProducts").whereEqualTo("published", true).get(Source.SERVER)
            .addOnSuccessListener { result ->
                try {
                    _uiState.value = ShopUiState.Loaded(result.documents.map {
                        ShopProduct.fromData(it.id, requireNotNull(it.data))
                    }.sortedBy { it.name.lowercase() })
                } catch (error: IllegalArgumentException) {
                    Log.e("ShopViewModel", "Invalid product data", error)
                    _uiState.value = ShopUiState.Error
                }
            }
            .addOnFailureListener { error ->
                Log.e("ShopViewModel", "Failed to load products", error)
                _uiState.value = ShopUiState.Error
            }
    }
}
