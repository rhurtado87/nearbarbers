package com.nearbarbers.app.presentation.barber

import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.barber.GetBarbersUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BarberListUiState(
    val barbers: List<Barber> = emptyList(),
    val filteredBarbers: List<Barber> = emptyList(),
    val selectedBarber: Barber? = null,
    val searchQuery: String = "",
    /** When true, only barbers with at least one open slot are shown. */
    val availableOnly: Boolean = false
)

@HiltViewModel
class BarberViewModel @Inject constructor(
    private val getBarbersUseCase: GetBarbersUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(BarberListUiState())
    val uiState: StateFlow<BarberListUiState> = _uiState

    init {
        loadBarbers()
    }

    fun loadBarbers() {
        viewModelScope.launch {
            setLoading(true)
            clearError()

            val result = getBarbersUseCase()

            result
                .onSuccess { barbers ->
                    setLoading(false)
                    _uiState.update { current ->
                        current.copy(
                            barbers = barbers,
                            filteredBarbers = applyFilters(
                                barbers,
                                current.searchQuery,
                                current.availableOnly
                            )
                        )
                    }
                }
                .onFailure { error ->
                    setLoading(false)
                    setError(error.message ?: "Failed to load barbers")
                }
        }
    }

    fun selectBarber(barber: Barber) {
        _uiState.update { it.copy(selectedBarber = barber) }
    }

    fun retryLoadBarbers() {
        loadBarbers()
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { current ->
            current.copy(
                searchQuery = query,
                filteredBarbers = applyFilters(
                    current.barbers,
                    query,
                    current.availableOnly
                )
            )
        }
    }

    fun onAvailableOnlyChange(enabled: Boolean) {
        _uiState.update { current ->
            current.copy(
                availableOnly = enabled,
                filteredBarbers = applyFilters(
                    current.barbers,
                    current.searchQuery,
                    enabled
                )
            )
        }
    }

    private fun applyFilters(
        barbers: List<Barber>,
        query: String,
        availableOnly: Boolean
    ): List<Barber> {
        val base = if (availableOnly) {
            barbers.filter { it.availableSlots.isNotEmpty() }
        } else {
            barbers
        }
        val q = query.trim()
        if (q.isEmpty()) return base
        return base.filter { barber ->
            barber.name.contains(q, ignoreCase = true) ||
                barber.specialty.contains(q, ignoreCase = true) ||
                barber.city.contains(q, ignoreCase = true) ||
                barber.county.contains(q, ignoreCase = true) ||
                barber.zipCode.contains(q, ignoreCase = true) ||
                barber.fullAddress.contains(q, ignoreCase = true) ||
                barber.services.any { svc -> svc.name.contains(q, ignoreCase = true) }
        }
    }
}