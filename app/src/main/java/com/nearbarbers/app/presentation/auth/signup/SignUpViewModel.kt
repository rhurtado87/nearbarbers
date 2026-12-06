package com.nearbarbers.app.presentation.auth.signup

import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.core.utils.AuthErrorMapper
import com.nearbarbers.app.domain.auth.SignUpUseCase
import com.nearbarbers.app.domain.auth.UserRole
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignUpUiState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val selectedRole: UserRole = UserRole.CLIENT,
    val isSignedUp: Boolean = false,
    val completedRole: UserRole? = null
)

@HiltViewModel
class SignUpViewModel @Inject constructor(
    private val signUpUseCase: SignUpUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(SignUpUiState())
    val uiState: StateFlow<SignUpUiState> = _uiState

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

    fun onRoleChanged(role: UserRole) {
        _uiState.update { it.copy(selectedRole = role) }
    }

    fun onSignUpClicked() {
        val current = _uiState.value

        if (current.password != current.confirmPassword) {
            setError("Passwords don't match")
            return
        }

        viewModelScope.launch {
            setLoading(true)
            clearError()

            val result = signUpUseCase(current.email, current.password, current.selectedRole)

            result
                .onSuccess {
                    setLoading(false)
                    _uiState.update {
                        it.copy(isSignedUp = true, completedRole = current.selectedRole)
                    }
                }
                .onFailure { error ->
                    setLoading(false)
                    setError(AuthErrorMapper.getMessage(error))
                }
        }
    }
}
