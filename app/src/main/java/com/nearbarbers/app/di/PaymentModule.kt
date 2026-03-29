package com.nearbarbers.app.di

import com.nearbarbers.app.data.payment.PaymentRemoteDataSource
import com.nearbarbers.app.data.payment.PaymentRepositoryImpl
import com.nearbarbers.app.domain.payment.PaymentRepository
import com.nearbarbers.app.domain.payment.ProcessPaymentUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PaymentModule {

    @Provides
    @Singleton
    fun providePaymentRemoteDataSource(): PaymentRemoteDataSource = PaymentRemoteDataSource()

    @Provides
    @Singleton
    fun providePaymentRepository(
        remoteDataSource: PaymentRemoteDataSource
    ): PaymentRepository = PaymentRepositoryImpl(remoteDataSource)

    @Provides
    @Singleton
    fun provideProcessPaymentUseCase(
        paymentRepository: PaymentRepository
    ): ProcessPaymentUseCase = ProcessPaymentUseCase(paymentRepository)
}
