package com.nearbarbers.app.presentation.settings

import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.domain.language.AppLanguage
import com.nearbarbers.app.domain.language.ChangeLanguageUseCase
import com.nearbarbers.app.domain.language.GetSupportedLanguagesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val supportedLanguages: List<AppLanguage> = emptyList(),
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    val isLanguageChanged: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val changeLanguageUseCase: ChangeLanguageUseCase,
    private val getSupportedLanguagesUseCase: GetSupportedLanguagesUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    init {
        loadSupportedLanguages()
    }

    private fun loadSupportedLanguages() {
        viewModelScope.launch {
            setLoading(true)

            val result = getSupportedLanguagesUseCase()

            result
                .onSuccess { languages ->
                    setLoading(false)
                    _uiState.update { it.copy(supportedLanguages = languages) }
                }
                .onFailure { error ->
                    setLoading(false)
                    setError(error.message ?: "Failed to load languages")
                }
        }
    }

    fun changeLanguage(userId: String, language: AppLanguage) {
        viewModelScope.launch {
            setLoading(true)
            clearError()

            val result = changeLanguageUseCase(userId, language)

            result
                .onSuccess {
                    setLoading(false)
                    _uiState.update { it.copy(selectedLanguage = language, isLanguageChanged = true) }
                }
                .onFailure { error ->
                    setLoading(false)
                    setError(error.message ?: "Failed to change language")
                }
        }
    }

    fun updateSelectedLanguage(language: AppLanguage) {
        _uiState.update { it.copy(selectedLanguage = language) }
    }

    fun resetLanguageChangeFlag() {
        _uiState.update { it.copy(isLanguageChanged = false) }
    }
}
