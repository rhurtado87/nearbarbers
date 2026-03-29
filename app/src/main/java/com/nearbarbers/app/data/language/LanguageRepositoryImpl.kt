package com.nearbarbers.app.data.language

import com.nearbarbers.app.domain.language.AppLanguage
import com.nearbarbers.app.domain.language.LanguageRepository
import kotlinx.coroutines.flow.Flow

class LanguageRepositoryImpl(
    private val localDataSource: LanguageLocalDataSource,
    private val remoteDataSource: LanguageRemoteDataSource
) : LanguageRepository {

    override suspend fun saveUserLanguage(userId: String, language: AppLanguage): Result<Unit> {
        return try {
            // Save locally
            val localResult = localDataSource.saveLanguage(language)
            
            // Also save to Firebase
            remoteDataSource.saveUserLanguage(userId, language).getOrNull()
            
            localResult
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getUserLanguage(userId: String): Result<AppLanguage> {
        return try {
            // Try to get from Firebase first
            remoteDataSource.getUserLanguage(userId)
                .getOrNull()?.let { language ->
                    // Update local cache
                    localDataSource.saveLanguage(language)
                    Result.success(language)
                } ?: run {
                    // Fallback to local
                    localDataSource.getLanguage()
                }
        } catch (e: Exception) {
            // Fallback to local on error
            localDataSource.getLanguage()
        }
    }

    override fun observeUserLanguage(userId: String): Flow<AppLanguage> {
        return localDataSource.observeLanguage()
    }

    override suspend fun getAllSupportedLanguages(): Result<List<AppLanguage>> {
        return try {
            Result.success(AppLanguage.values().toList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
