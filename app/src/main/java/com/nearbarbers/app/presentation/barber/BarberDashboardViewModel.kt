package com.nearbarbers.app.presentation.barber

import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.core.datastore.SettingsDataStore
import com.nearbarbers.app.domain.auth.AuthRepository
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.barber.BarberRepository
import com.nearbarbers.app.domain.barber.UpdateWorkingStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BarberDashboardUiState(
    val isWorkingToday: Boolean = false,
    val barberId: String? = null,
    val currentBarber: Barber? = null
)

@HiltViewModel
class BarberDashboardViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val barberRepository: BarberRepository,
    private val updateWorkingStatusUseCase: UpdateWorkingStatusUseCase,
    private val settingsDataStore: SettingsDataStore
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(BarberDashboardUiState())
    val uiState: StateFlow<BarberDashboardUiState> = _uiState

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            setLoading(true)
            val email = authRepository.getCurrentUserEmail()
            val storedName = authRepository.getUserName() ?: "Barber"
            
            val localStatus = false
            
            if (email != null) {
                val barbersResult = barberRepository.getBarbers()
                barbersResult.onSuccess { barbers ->
                    val foundBarber = barbers.find { it.email.equals(email, ignoreCase = true) } 

                    val barberToDisplay = foundBarber ?: Barber(
                        id = "temp_${email.hashCode()}",
                        name = storedName,
                        specialty = "Professional Barber",
                        rating = 5.0,
                        availableSlots = emptyList(),
                        email = email,
                        bio = "",
                        isWorkingToday = localStatus
                    )

                    _uiState.update { it.copy(
                        isWorkingToday = localStatus,
                        barberId = barberToDisplay.id,
                        currentBarber = barberToDisplay.copy(isWorkingToday = localStatus)
                    ) }
                }
            }
            setLoading(false)
        }
    }

    fun toggleWorkingStatus(isWorking: Boolean) {
        if (isWorking) {
            setError("Administrator verification is required before posting availability.")
            return
        }
        val barberId = _uiState.value.barberId
        
        if (barberId == null) {
            setError("Could not identify barber account. Please refresh.")
            return
        }
        
        viewModelScope.launch {
            setLoading(true)
            settingsDataStore.saveBarberWorkingStatus(isWorking)
            _uiState.update { it.copy(isWorkingToday = isWorking) }
            
            if (!barberId.startsWith("temp_")) {
                updateWorkingStatusUseCase(barberId, isWorking)
                    .onSuccess {
                        _uiState.update { state ->
                            state.copy(
                                currentBarber = state.currentBarber?.copy(isWorkingToday = isWorking)
                            )
                        }
                    }
                    .onFailure { error ->
                        setError("Status updated locally, but failed to sync with server: ${error.message}")
                    }
            } else {
                _uiState.update { state ->
                    state.copy(
                        currentBarber = state.currentBarber?.copy(isWorkingToday = isWorking)
                    )
                }
            }
            setLoading(false)
        }
    }

}
