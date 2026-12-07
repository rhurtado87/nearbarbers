package com.nearbarbers.app.data.payment

import com.nearbarbers.app.domain.payment.PaymentTransaction
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentRemoteDataSourceTest {
    @Test
    fun paymentIsNotReportedAsSuccessfulWhileUnavailable() = runBlocking {
        val result = PaymentRemoteDataSource().processPayment(
            PaymentTransaction(
                bookingId = "booking",
                amount = 20.0,
                tipAmount = 2.0,
                paymentMethod = "cash"
            )
        )
        assertTrue(result.isFailure)
    }
}
