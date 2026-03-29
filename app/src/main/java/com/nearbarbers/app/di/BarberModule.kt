package com.nearbarbers.app.di

import com.nearbarbers.app.data.barber.BarberRemoteDataSource
import com.nearbarbers.app.data.barber.BarberRepositoryImpl
import com.nearbarbers.app.domain.barber.BarberRepository
import com.nearbarbers.app.domain.barber.GetBarbersUseCase
import com.nearbarbers.app.domain.barber.GetBarbersFilteredUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BarberModule {

    @Provides
    @Singleton
    fun provideBarberRemoteDataSource(): BarberRemoteDataSource = BarberRemoteDataSource()

    @Provides
    @Singleton
    fun provideBarberRepository(
        remoteDataSource: BarberRemoteDataSource
    ): BarberRepository = BarberRepositoryImpl(remoteDataSource)

    @Provides
    @Singleton
    fun provideGetBarbersUseCase(
        barberRepository: BarberRepository
    ): GetBarbersUseCase = GetBarbersUseCase(barberRepository)

    @Provides
    @Singleton
    fun provideGetBarbersFilteredUseCase(
        barberRepository: BarberRepository
    ): GetBarbersFilteredUseCase = GetBarbersFilteredUseCase(barberRepository)
}
