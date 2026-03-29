package com.nearbarbers.app.domain.payment

interface PaymentRepository {
    suspend fun processPayment(transaction: PaymentTransaction): Result<String>
    suspend fun savePaymentReceipt(transaction: PaymentTransaction): Result<Unit>
    suspend fun getPaymentStatus(transactionId: String): Result<PaymentStatus>
}
