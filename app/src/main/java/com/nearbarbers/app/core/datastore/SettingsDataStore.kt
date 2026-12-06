package com.nearbarbers.app.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.nearbarbers.app.domain.language.AppLanguage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val REMEMBER_ME = booleanPreferencesKey("remember_me")
    private val SAVED_EMAIL = stringPreferencesKey("saved_email")
    private val APP_LANGUAGE = stringPreferencesKey("app_language")
    private val BARBER_WORKING_STATUS = booleanPreferencesKey("barber_working_status")

    val rememberMe: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[REMEMBER_ME] ?: false
    }

    val savedEmail: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[SAVED_EMAIL]
    }

    val appLanguage: Flow<AppLanguage> = context.dataStore.data.map { preferences ->
        val code = preferences[APP_LANGUAGE] ?: AppLanguage.ENGLISH.code
        AppLanguage.fromCode(code)
    }

    val barberWorkingStatus: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[BARBER_WORKING_STATUS] ?: false
    }

    suspend fun saveRememberMe(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[REMEMBER_ME] = enabled
        }
    }

    suspend fun saveEmail(email: String?) {
        context.dataStore.edit { preferences ->
            if (email != null) {
                preferences[SAVED_EMAIL] = email
            } else {
                preferences.remove(SAVED_EMAIL)
            }
        }
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.dataStore.edit { preferences ->
            preferences[APP_LANGUAGE] = language.code
        }
    }

    suspend fun saveBarberWorkingStatus(isWorking: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[BARBER_WORKING_STATUS] = isWorking
        }
    }

    suspend fun clearSessionData() {
        context.dataStore.edit { preferences ->
            preferences.remove(BARBER_WORKING_STATUS)
            // Note: We don't remove REMEMBER_ME or SAVED_EMAIL here as those should persist
        }
    }
}
