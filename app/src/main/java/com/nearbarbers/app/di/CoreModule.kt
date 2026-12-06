package com.nearbarbers.app.di

import com.nearbarbers.app.data.core.FirebaseStorageRepositoryImpl
import com.nearbarbers.app.domain.core.StorageRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CoreModule {

    @Binds
    @Singleton
    abstract fun bindStorageRepository(
        storageRepositoryImpl: FirebaseStorageRepositoryImpl
    ): StorageRepository
}
