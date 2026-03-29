package com.nearbarbers.app.domain.payment

data class PaymentTransaction(
    val id: String = "",
    val bookingId: String,
    val amount: Double,
    val tipAmount: Double,
    val paymentMethod: String,
    val status: PaymentStatus = PaymentStatus.PENDING,
    val transactionId: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

enum class PaymentStatus {
    PENDING, SUCCESS, FAILED, CANCELLED
}
