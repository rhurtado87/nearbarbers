package com.nearbarbers.app.presentation.auth.login

import android.util.Log
import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.domain.auth.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "LoginViewModel"

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val rememberMe: Boolean = false,
    val isLoggedIn: Boolean = false
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(email = value) }
        clearError()
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value) }
        clearError()
    }

    fun onRememberMeChanged(value: Boolean) {
        _uiState.update { it.copy(rememberMe = value) }
    }

    fun onLoginClicked() {
        val current = _uiState.value

        viewModelScope.launch {
            setLoading(true)
            clearError()

            try {
                val result = loginUseCase(current.email, current.password)

                result
                    .onSuccess {
                        Log.d(TAG, "Login successful")
                        setLoading(false)
                        _uiState.update { it.copy(isLoggedIn = true) }
                    }
                    .onFailure { throwable ->
                        val errorMsg = throwable.message ?: "Login failed"
                        Log.e(TAG, "Login error: $errorMsg", throwable)
                        setLoading(false)
                        setError(errorMsg)
                    }
            } catch (e: Exception) {
                Log.e(TAG, "Login exception: ${e.message}", e)
                setLoading(false)
                setError("Error: ${e.message ?: "Unknown error"}")
            }
        }
    }
}

