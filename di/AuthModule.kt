package com.nearbarbers.app.di

import com.google.firebase.auth.FirebaseAuth
import com.nearbarbers.app.data.auth.AuthRemoteDataSource
import com.nearbarbers.app.data.auth.AuthRepositoryImpl
import com.nearbarbers.app.domain.auth.AuthRepository
import com.nearbarbers.app.domain.auth.LoginUseCase
import com.nearbarbers.app.domain.auth.RegisterUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AuthModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideAuthRemoteDataSource(
        firebaseAuth: FirebaseAuth
    ): AuthRemoteDataSource = AuthRemoteDataSource(firebaseAuth)

    @Provides
    @Singleton
    fun provideAuthRepository(
        remoteDataSource: AuthRemoteDataSource
    ): AuthRepository = AuthRepositoryImpl(remoteDataSource)

    @Provides
    @Singleton
    fun provideLoginUseCase(
        authRepository: AuthRepository
    ): LoginUseCase = LoginUseCase(authRepository)

    @Provides
    @Singleton
    fun provideRegisterUseCase(
        authRepository: AuthRepository
    ): RegisterUseCase = RegisterUseCase(authRepository)
}

