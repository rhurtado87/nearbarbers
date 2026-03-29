package com.nearbarbers.app.domain.language

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français"),
    GERMAN("de", "Deutsch"),
    PORTUGUESE("pt", "Português"),
    HINDI("hi", "हिन्दी");

    companion object {
        fun fromCode(code: String): AppLanguage {
            return values().find { it.code == code } ?: ENGLISH
        }
    }
}

data class UserLanguagePreference(
    val userId: String,
    val language: AppLanguage,
    val savedAt: Long = System.currentTimeMillis()
)
