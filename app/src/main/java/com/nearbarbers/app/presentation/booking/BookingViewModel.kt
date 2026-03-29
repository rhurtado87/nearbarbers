package com.nearbarbers.app.presentation.booking

import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.domain.booking.Booking
import com.nearbarbers.app.domain.booking.CreateBookingUseCase
import com.nearbarbers.app.domain.booking.Service
import com.nearbarbers.app.domain.booking.GetAvailableServicesUseCase
import com.nearbarbers.app.domain.barber.Barber
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class BookingUiState(
    val selectedBarber: Barber? = null,
    val selectedService: Service? = null,
    val selectedDate: LocalDate? = null,
    val selectedTime: LocalTime? = null,
    val tipPercentage: Float = 0.10f,
    val services: List<Service> = emptyList(),
    val isBookingCreated: Boolean = false,
    val bookingId: String? = null
)

@HiltViewModel
class BookingViewModel @Inject constructor(
    private val createBookingUseCase: CreateBookingUseCase,
    private val getAvailableServicesUseCase: GetAvailableServicesUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(BookingUiState())
    val uiState: StateFlow<BookingUiState> = _uiState

    init {
        loadServices()
    }

    private fun loadServices() {
        viewModelScope.launch {
            setLoading(true)
            val result = getAvailableServicesUseCase()
            result
                .onSuccess { services ->
                    setLoading(false)
                    _uiState.update { it.copy(services = services) }
                }
                .onFailure { error ->
                    setLoading(false)
                    setError(error.message ?: "Failed to load services")
                }
        }
    }

    fun selectBarber(barber: Barber) {
        _uiState.update { it.copy(selectedBarber = barber) }
    }

    fun selectService(service: Service) {
        _uiState.update { it.copy(selectedService = service) }
    }

    fun selectDateTime(date: LocalDate, time: LocalTime) {
        _uiState.update { it.copy(selectedDate = date, selectedTime = time) }
    }

    fun updateTipPercentage(percentage: Float) {
        _uiState.update { it.copy(tipPercentage = percentage) }
    }

    fun createBooking() {
        val state = _uiState.value
        
        if (state.selectedBarber == null || state.selectedService == null || 
            state.selectedDate == null || state.selectedTime == null) {
            setError("Please complete all required fields")
            return
        }

        viewModelScope.launch {
            setLoading(true)
            clearError()

            val tipAmount = state.selectedService.price * state.tipPercentage
            val totalAmount = state.selectedService.price + tipAmount

            val booking = Booking(
                barberId = state.selectedBarber.id,
                date = state.selectedDate,
                time = state.selectedTime,
                service = state.selectedService.name,
                price = state.selectedService.price,
                tipAmount = tipAmount,
                totalAmount = totalAmount
            )

            val result = createBookingUseCase(booking)
            result
                .onSuccess { bookingId ->
                    setLoading(false)
                    _uiState.update { it.copy(isBookingCreated = true, bookingId = bookingId) }
                }
                .onFailure { error ->
                    setLoading(false)
                    setError(error.message ?: "Failed to create booking")
                }
        }
    }
}
