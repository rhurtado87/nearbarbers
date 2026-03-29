package com.nearbarbers.app.presentation.payment

import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.domain.payment.PaymentStatus
import com.nearbarbers.app.domain.payment.PaymentTransaction
import com.nearbarbers.app.domain.payment.ProcessPaymentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PaymentUiState(
    val bookingId: String = "",
    val amount: Double = 0.0,
    val tipAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentStatus: PaymentStatus? = null,
    val transactionId: String? = null,
    val isProcessing: Boolean = false
)

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val processPaymentUseCase: ProcessPaymentUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState

    fun initializePayment(bookingId: String, amount: Double, tipAmount: Double) {
        val totalAmount = amount + tipAmount
        _uiState.update {
            it.copy(
                bookingId = bookingId,
                amount = amount,
                tipAmount = tipAmount,
                totalAmount = totalAmount
            )
        }
    }

    fun processPayment() {
        val state = _uiState.value

        if (state.bookingId.isBlank()) {
            setError("Booking ID is required")
            return
        }

        viewModelScope.launch {
            setLoading(true)
            _uiState.update { it.copy(isProcessing = true) }
            clearError()

            val transaction = PaymentTransaction(
                bookingId = state.bookingId,
                amount = state.amount,
                tipAmount = state.tipAmount,
                paymentMethod = "Razorpay"
            )

            val result = processPaymentUseCase(transaction)

            result
                .onSuccess { transactionId ->
                    setLoading(false)
                    _uiState.update {
                        it.copy(
                            transactionId = transactionId,
                            paymentStatus = PaymentStatus.SUCCESS,
                            isProcessing = false
                        )
                    }
                }
                .onFailure { error ->
                    setLoading(false)
                    _uiState.update {
                        it.copy(
                            paymentStatus = PaymentStatus.FAILED,
                            isProcessing = false
                        )
                    }
                    setError(error.message ?: "Payment failed")
                }
        }
    }

    fun retryPayment() {
        _uiState.update { it.copy(paymentStatus = null, transactionId = null) }
        processPayment()
    }
}
