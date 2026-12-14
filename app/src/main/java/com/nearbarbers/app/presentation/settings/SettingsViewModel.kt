package com.nearbarbers.app.presentation.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.nearbarbers.app.core.datastore.SettingsDataStore
import com.nearbarbers.app.domain.language.AppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PasswordMessage {
    CURRENT_REQUIRED, TOO_SHORT, MISMATCH, UNAVAILABLE, INVALID_CREDENTIALS, FAILED, SUCCESS
}

internal fun validatePasswordChange(current: String, new: String, confirmation: String): PasswordMessage? =
    when {
        current.isEmpty() -> PasswordMessage.CURRENT_REQUIRED
        new.isBlank() || new.length < 6 -> PasswordMessage.TOO_SHORT
        new != confirmation -> PasswordMessage.MISMATCH
        else -> null
    }

data class SettingsUiState(
    val passwordAvailable: Boolean = false,
    val changingPassword: Boolean = false,
    val passwordMessage: PasswordMessage? = null,
    val passwordChangeVersion: Int = 0,
    val languageError: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val settings: SettingsDataStore
) : ViewModel() {
    private val state = MutableStateFlow(
        SettingsUiState(passwordAvailable = hasPasswordProvider())
    )
    val uiState: StateFlow<SettingsUiState> = state

    private fun hasPasswordProvider(): Boolean =
        auth.currentUser?.let { user ->
            !user.email.isNullOrBlank() && user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
        } == true

    fun changeLanguage(language: AppLanguage) {
        viewModelScope.launch {
            try {
                settings.saveLanguage(language)
                state.update { it.copy(languageError = false) }
            } catch (error: IOException) {
                Log.e("Settings", "Could not save language", error)
                state.update { it.copy(languageError = true) }
            }
        }
    }

    fun clearPasswordMessage() {
        state.update { it.copy(passwordMessage = null) }
    }

    fun changePassword(current: String, new: String, confirmation: String) {
        if (state.value.changingPassword) return
        val validation = validatePasswordChange(current, new, confirmation)
        if (validation != null) {
            state.update { it.copy(passwordMessage = validation) }
            return
        }
        val user = auth.currentUser
        val email = user?.email
        if (user == null || email.isNullOrBlank() || !hasPasswordProvider()) {
            state.update { it.copy(passwordAvailable = false, passwordMessage = PasswordMessage.UNAVAILABLE) }
            return
        }
        state.update { it.copy(changingPassword = true, passwordMessage = null) }
        user.reauthenticate(EmailAuthProvider.getCredential(email, current))
            .addOnSuccessListener {
                if (auth.currentUser?.uid != user.uid) {
                    state.update { it.copy(changingPassword = false, passwordMessage = PasswordMessage.UNAVAILABLE) }
                } else {
                    user.updatePassword(new)
                        .addOnSuccessListener {
                            state.update {
                                it.copy(changingPassword = false, passwordMessage = PasswordMessage.SUCCESS,
                                    passwordChangeVersion = it.passwordChangeVersion + 1)
                            }
                        }
                        .addOnFailureListener { error -> passwordFailure(error, false) }
                }
            }
            .addOnFailureListener { error -> passwordFailure(error, true) }
    }

    private fun passwordFailure(error: Exception, reauthentication: Boolean) {
        Log.w("Settings", "Password change failed: ${error.javaClass.simpleName}")
        val message = if (reauthentication && error is FirebaseAuthInvalidCredentialsException) {
            PasswordMessage.INVALID_CREDENTIALS
        } else {
            PasswordMessage.FAILED
        }
        state.update { it.copy(changingPassword = false, passwordMessage = message) }
    }
}
