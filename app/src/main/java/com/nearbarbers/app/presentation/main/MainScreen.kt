package com.nearbarbers.app.presentation.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.core.navigation.AppNavGraph
import com.nearbarbers.app.core.theme.NearBarbersTheme

@Composable
fun MainScreen(
    viewModel: MainViewModel = hiltViewModel()
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()

    NearBarbersTheme {
        CompositionLocalProvider(
            LocalAppLanguage provides currentLanguage
        ) {
            AppNavGraph()
        }
    }
}
