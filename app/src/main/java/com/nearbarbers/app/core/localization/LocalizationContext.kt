package com.nearbarbers.app.core.localization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocal
import androidx.compose.runtime.compositionLocalOf
import com.nearbarbers.app.domain.language.AppLanguage

// CompositionLocal for providing language throughout the app
val LocalAppLanguage = compositionLocalOf { AppLanguage.ENGLISH }

/**
 * Get the current localized strings based on the active language
 */
@Composable
fun currentStrings(): LocalizedStrings {
    val language = LocalAppLanguage.current
    return AppStrings.getStrings(language)
}
