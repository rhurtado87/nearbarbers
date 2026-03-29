package com.nearbarbers.app.data.payment

import com.nearbarbers.app.domain.payment.PaymentRepository
import com.nearbarbers.app.domain.payment.PaymentStatus
import com.nearbarbers.app.domain.payment.PaymentTransaction

class PaymentRepositoryImpl(
    private val remoteDataSource: PaymentRemoteDataSource
) : PaymentRepository {

    override suspend fun processPayment(transaction: PaymentTransaction): Result<String> {
        return remoteDataSource.processPayment(transaction)
    }

    override suspend fun savePaymentReceipt(transaction: PaymentTransaction): Result<Unit> {
        return remoteDataSource.savePaymentReceipt(transaction)
    }

    override suspend fun getPaymentStatus(transactionId: String): Result<PaymentStatus> {
        return remoteDataSource.getPaymentStatus(transactionId)
    }
}
