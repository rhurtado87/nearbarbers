package com.nearbarbers.app.domain.language

class ChangeLanguageUseCase(
    private val languageRepository: LanguageRepository
) {
    suspend operator fun invoke(userId: String, language: AppLanguage): Result<Unit> {
        if (userId.isBlank()) {
            return Result.failure(IllegalArgumentException("User ID cannot be empty"))
        }
        return languageRepository.saveUserLanguage(userId, language)
    }
}

class GetUserLanguageUseCase(
    private val languageRepository: LanguageRepository
) {
    suspend operator fun invoke(userId: String): Result<AppLanguage> {
        if (userId.isBlank()) {
            return Result.failure(IllegalArgumentException("User ID cannot be empty"))
        }
        return languageRepository.getUserLanguage(userId)
    }
}

class GetSupportedLanguagesUseCase(
    private val languageRepository: LanguageRepository
) {
    suspend operator fun invoke(): Result<List<AppLanguage>> {
        return languageRepository.getAllSupportedLanguages()
    }
}
