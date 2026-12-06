package com.nearbarbers.app.presentation.auth.login

import android.app.Activity
import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.core.constants.AuthConstants
import com.nearbarbers.app.core.datastore.SettingsDataStore
import com.nearbarbers.app.core.utils.AuthErrorMapper
import com.nearbarbers.app.domain.auth.AuthRepository
import com.nearbarbers.app.domain.auth.LoginUseCase
import com.nearbarbers.app.domain.auth.UserRole
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val rememberMe: Boolean = false,
    val isLoggedIn: Boolean = false,
    val role: UserRole? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val authRepository: AuthRepository,
    private val settingsDataStore: SettingsDataStore
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState

    init {
        loadSavedCredentials()
    }

    private fun loadSavedCredentials() {
        viewModelScope.launch {
            val rememberMe = settingsDataStore.rememberMe.first()
            val savedEmail = settingsDataStore.savedEmail.first()
            
            if (rememberMe && !savedEmail.isNullOrBlank()) {
                _uiState.update { it.copy(email = savedEmail, rememberMe = true) }
            }
        }
    }

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(email = value) }
        clearError()
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value) }
        clearError()
    }

    fun onRememberMeChanged(enabled: Boolean) {
        _uiState.update { it.copy(rememberMe = enabled) }
        viewModelScope.launch {
            settingsDataStore.saveRememberMe(enabled)
            if (!enabled) {
                settingsDataStore.saveEmail(null)
            }
        }
    }

    fun onLoginClicked() {
        val current = _uiState.value

        viewModelScope.launch {
            setLoading(true)
            clearError()

            loginUseCase(current.email, current.password).fold(
                onSuccess = { finalizeSuccessfulAuth() },
                onFailure = { error ->
                    setLoading(false)
                    setError(AuthErrorMapper.getMessage(error))
                }
            )
        }
    }

    fun onGoogleSignInResult(idToken: String?) {
        viewModelScope.launch {
            if (idToken.isNullOrBlank()) {
                setLoading(false)
                setError("Google sign-in was cancelled or failed.")
                return@launch
            }
            setLoading(true)
            clearError()
            authRepository.signInWithGoogleIdToken(idToken).fold(
                onSuccess = { finalizeSuccessfulAuth() },
                onFailure = { e ->
                    setLoading(false)
                    setError(AuthErrorMapper.getMessage(e))
                }
            )
        }
    }

    fun onFacebookAccessToken(accessToken: String?) {
        viewModelScope.launch {
            if (accessToken.isNullOrBlank()) {
                setLoading(false)
                setError("Facebook sign-in failed.")
                return@launch
            }
            setLoading(true)
            clearError()
            authRepository.signInWithFacebookAccessToken(accessToken).fold(
                onSuccess = { finalizeSuccessfulAuth() },
                onFailure = { e ->
                    setLoading(false)
                    setError(AuthErrorMapper.getMessage(e))
                }
            )
        }
    }

    fun signInWithApple(activity: Activity) {
        viewModelScope.launch {
            setLoading(true)
            clearError()
            authRepository.signInWithApple(activity).fold(
                onSuccess = { finalizeSuccessfulAuth() },
                onFailure = { e ->
                    setLoading(false)
                    setError(AuthErrorMapper.getMessage(e))
                }
            )
        }
    }

    fun markSocialLoginStarted() {
        setLoading(true)
        clearError()
    }

    fun onFacebookLoginCancelled() {
        setLoading(false)
    }

    fun onFacebookLoginError(message: String?) {
        setLoading(false)
        setError(message ?: "Facebook sign-in error.")
    }

    private suspend fun finalizeSuccessfulAuth() {
        authRepository.ensureDefaultUserRoleIfMissing()
        val currentEmail = authRepository.getCurrentUserEmail()
        
        // Handle Remember Me
        if (_uiState.value.rememberMe && !currentEmail.isNullOrBlank()) {
            settingsDataStore.saveEmail(currentEmail)
        } else {
            settingsDataStore.saveEmail(null)
        }

        val role = when {
            currentEmail?.equals(AuthConstants.ADMIN_EMAIL, ignoreCase = true) == true -> UserRole.ADMIN
            else -> authRepository.getUserRoleForCurrentUser() ?: UserRole.CLIENT
        }
        setLoading(false)
        _uiState.update { it.copy(isLoggedIn = true, role = role) }
    }
}
