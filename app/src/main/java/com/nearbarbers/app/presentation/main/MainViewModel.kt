package com.nearbarbers.app.presentation.main

import androidx.lifecycle.viewModelScope
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.domain.language.AppLanguage
import com.nearbarbers.app.domain.language.LanguageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    private val languageRepository: LanguageRepository
) : BaseViewModel() {

    private val _currentLanguage = MutableStateFlow(AppLanguage.ENGLISH)
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage

    init {
        // Observe language changes
        viewModelScope.launch {
            // For now, just use default. In production, observe from languageRepository
            _currentLanguage.value = AppLanguage.ENGLISH
        }
    }

    fun updateLanguage(language: AppLanguage) {
        _currentLanguage.value = language
    }
}
