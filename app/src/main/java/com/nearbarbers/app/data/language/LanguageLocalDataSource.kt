package com.nearbarbers.app.data.language

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nearbarbers.app.domain.language.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

class LanguageLocalDataSource(private val context: Context) {

    companion object {
        private val LANGUAGE_KEY = stringPreferencesKey("app_language")
    }

    suspend fun saveLanguage(language: AppLanguage): Result<Unit> {
        return try {
            context.dataStore.edit { preferences ->
                preferences[LANGUAGE_KEY] = language.code
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeLanguage(): Flow<AppLanguage> {
        return context.dataStore.data.map { preferences ->
            val languageCode = preferences[LANGUAGE_KEY] ?: AppLanguage.ENGLISH.code
            AppLanguage.fromCode(languageCode)
        }
    }

    suspend fun getLanguage(): Result<AppLanguage> {
        return try {
            val language = context.dataStore.data
                .map { preferences ->
                    val languageCode = preferences[LANGUAGE_KEY] ?: AppLanguage.ENGLISH.code
                    AppLanguage.fromCode(languageCode)
                }
                .firstOrNull() ?: AppLanguage.ENGLISH
            Result.success(language)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
