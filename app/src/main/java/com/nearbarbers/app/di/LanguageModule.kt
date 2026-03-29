package com.nearbarbers.app.di

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.nearbarbers.app.data.language.LanguageLocalDataSource
import com.nearbarbers.app.data.language.LanguageRemoteDataSource
import com.nearbarbers.app.data.language.LanguageRepositoryImpl
import com.nearbarbers.app.domain.language.LanguageRepository
import com.nearbarbers.app.domain.language.ChangeLanguageUseCase
import com.nearbarbers.app.domain.language.GetUserLanguageUseCase
import com.nearbarbers.app.domain.language.GetSupportedLanguagesUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LanguageModule {

    @Provides
    @Singleton
    fun provideLanguageLocalDataSource(
        @ApplicationContext context: Context
    ): LanguageLocalDataSource = LanguageLocalDataSource(context)

    @Provides
    @Singleton
    fun provideLanguageRemoteDataSource(
        firestore: FirebaseFirestore
    ): LanguageRemoteDataSource = LanguageRemoteDataSource(firestore)

    @Provides
    @Singleton
    fun provideLanguageRepository(
        localDataSource: LanguageLocalDataSource,
        remoteDataSource: LanguageRemoteDataSource
    ): LanguageRepository = LanguageRepositoryImpl(localDataSource, remoteDataSource)

    @Provides
    @Singleton
    fun provideChangeLanguageUseCase(
        languageRepository: LanguageRepository
    ): ChangeLanguageUseCase = ChangeLanguageUseCase(languageRepository)

    @Provides
    @Singleton
    fun provideGetUserLanguageUseCase(
        languageRepository: LanguageRepository
    ): GetUserLanguageUseCase = GetUserLanguageUseCase(languageRepository)

    @Provides
    @Singleton
    fun provideGetSupportedLanguagesUseCase(
        languageRepository: LanguageRepository
    ): GetSupportedLanguagesUseCase = GetSupportedLanguagesUseCase(languageRepository)
}
