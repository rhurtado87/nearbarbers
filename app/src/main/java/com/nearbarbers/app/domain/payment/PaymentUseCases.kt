package com.nearbarbers.app.domain.payment

class ProcessPaymentUseCase(
    private val paymentRepository: PaymentRepository
) {
    suspend operator fun invoke(transaction: PaymentTransaction): Result<String> {
        if (transaction.bookingId.isBlank()) {
            return Result.failure(IllegalArgumentException("Booking ID is required"))
        }
        if (transaction.amount <= 0) {
            return Result.failure(IllegalArgumentException("Invalid payment amount"))
        }
        return paymentRepository.processPayment(transaction)
    }
}
