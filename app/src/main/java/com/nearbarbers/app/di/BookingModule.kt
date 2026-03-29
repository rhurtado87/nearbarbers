package com.nearbarbers.app.di

import com.nearbarbers.app.data.booking.BookingRemoteDataSource
import com.nearbarbers.app.data.booking.BookingRepositoryImpl
import com.nearbarbers.app.domain.booking.BookingRepository
import com.nearbarbers.app.domain.booking.CreateBookingUseCase
import com.nearbarbers.app.domain.booking.GetAvailableServicesUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BookingModule {

    @Provides
    @Singleton
    fun provideBookingRemoteDataSource(): BookingRemoteDataSource = BookingRemoteDataSource()

    @Provides
    @Singleton
    fun provideBookingRepository(
        remoteDataSource: BookingRemoteDataSource
    ): BookingRepository = BookingRepositoryImpl(remoteDataSource)

    @Provides
    @Singleton
    fun provideCreateBookingUseCase(
        bookingRepository: BookingRepository
    ): CreateBookingUseCase = CreateBookingUseCase(bookingRepository)

    @Provides
    @Singleton
    fun provideGetAvailableServicesUseCase(
        bookingRepository: BookingRepository
    ): GetAvailableServicesUseCase = GetAvailableServicesUseCase(bookingRepository)
}
