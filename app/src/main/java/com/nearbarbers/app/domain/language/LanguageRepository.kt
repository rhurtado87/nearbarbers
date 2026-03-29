package com.nearbarbers.app.domain.language

import kotlinx.coroutines.flow.Flow

interface LanguageRepository {
    suspend fun saveUserLanguage(userId: String, language: AppLanguage): Result<Unit>
    suspend fun getUserLanguage(userId: String): Result<AppLanguage>
    fun observeUserLanguage(userId: String): Flow<AppLanguage>
    suspend fun getAllSupportedLanguages(): Result<List<AppLanguage>>
}
