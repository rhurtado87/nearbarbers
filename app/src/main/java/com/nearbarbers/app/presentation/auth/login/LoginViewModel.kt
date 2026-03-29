package com.nearbarbers.app.presentation.auth.login

import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.core.constants.AuthConstants
import com.nearbarbers.app.core.utils.AuthErrorMapper
import com.nearbarbers.app.domain.auth.AuthRepository
import com.nearbarbers.app.domain.auth.LoginUseCase
import com.nearbarbers.app.domain.auth.UserRole
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val selectedRole: UserRole = UserRole.CLIENT,
    val isLoggedIn: Boolean = false,
    val role: UserRole? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val authRepository: AuthRepository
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

    fun onRoleChanged(role: UserRole) {
        _uiState.update { it.copy(selectedRole = role) }
    }

    fun onLoginClicked() {
        val current = _uiState.value

        viewModelScope.launch {
            setLoading(true)
            clearError()

            val result = loginUseCase(current.email, current.password)

            result
                .onSuccess {
                    val currentEmail = authRepository.getCurrentUserEmail()
                    val role = when {
                        currentEmail?.equals(AuthConstants.ADMIN_EMAIL, ignoreCase = true) == true -> UserRole.ADMIN
                        // In a real app, you'd fetch the role from Firestore/Database.
                        // For now, we'll use the selectedRole from the UI if it's not Admin.
                        else -> current.selectedRole
                    }
                    setLoading(false)
                    _uiState.update { it.copy(isLoggedIn = true, role = role) }
                }
                .onFailure { error ->
                    setLoading(false)
                    setError(AuthErrorMapper.getMessage(error))
                }
        }
    }
}
