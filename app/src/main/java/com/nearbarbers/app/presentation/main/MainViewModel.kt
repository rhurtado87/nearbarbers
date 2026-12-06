package com.nearbarbers.app.presentation.main

import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.core.datastore.SettingsDataStore
import com.nearbarbers.app.domain.auth.AuthRepository
import com.nearbarbers.app.domain.auth.UserRole
import com.nearbarbers.app.domain.language.AppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val authRepository: AuthRepository
) : BaseViewModel() {

    private val _currentLanguage = MutableStateFlow(AppLanguage.ENGLISH)
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage

    private val _userRole = MutableStateFlow<UserRole?>(null)
    val userRole: StateFlow<UserRole?> = _userRole

    init {
        viewModelScope.launch {
            settingsDataStore.appLanguage.collectLatest { language ->
                _currentLanguage.value = language
            }
        }
        refreshUserRole()
    }

    fun refreshUserRole() {
        viewModelScope.launch {
            if (authRepository.isUserLoggedIn()) {
                _userRole.value = authRepository.getUserRoleForCurrentUser()
            } else {
                _userRole.value = null
            }
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsDataStore.saveLanguage(language)
        }
    }

    fun logout() {
        viewModelScope.launch {
            // 1. Clear remote auth session
            authRepository.logout()
            // 2. Clear local session data (like barber working status)
            settingsDataStore.clearSessionData()
            // 3. Reset local state
            _userRole.value = null
        }
    }
}
