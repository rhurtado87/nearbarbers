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
    val searchQuery: String = ""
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
                    _uiState.update {
                        it.copy(
                            barbers = barbers,
                            filteredBarbers = barbers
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

    // ✅ MOVE THIS INSIDE THE CLASS
    fun onSearchQueryChange(query: String) {
        _uiState.update { currentState ->

            val filtered = currentState.barbers.filter { barber ->
                barber.city.contains(query, ignoreCase = true) ||
                        barber.county.contains(query, ignoreCase = true) ||
                        barber.zipCode.contains(query, ignoreCase = true)
            }

            currentState.copy(
                searchQuery = query,
                filteredBarbers = filtered
            )
        }
    }
}