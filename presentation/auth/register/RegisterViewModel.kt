package com.nearbarbers.app.presentation.auth.register

import android.util.Log
import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.domain.auth.RegisterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "RegisterViewModel"

data class RegisterUiState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isRegistered: Boolean = false
)

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val registerUseCase: RegisterUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(email = value) }
        clearError()
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value) }
        clearError()
    }

    fun onConfirmPasswordChanged(value: String) {
        _uiState.update { it.copy(confirmPassword = value) }
        clearError()
    }

    fun onRegisterClicked() {
        val current = _uiState.value
        
        // Validate passwords match
        if (current.password != current.confirmPassword) {
            setError("Passwords do not match")
            return
        }

        viewModelScope.launch {
            setLoading(true)
            clearError()

            try {
                val result = registerUseCase(current.email, current.password)

                result
                    .onSuccess {
                        Log.d(TAG, "Registration successful")
                        setLoading(false)
                        _uiState.update { it.copy(isRegistered = true) }
                    }
                    .onFailure { throwable ->
                        val errorMsg = throwable.message ?: "Registration failed"
                        Log.e(TAG, "Registration error: $errorMsg", throwable)
                        setLoading(false)
                        setError(errorMsg)
                    }
            } catch (e: Exception) {
                Log.e(TAG, "Registration exception: ${e.message}", e)
                setLoading(false)
                setError("Error: ${e.message ?: "Unknown error"}")
            }
        }
    }
}
