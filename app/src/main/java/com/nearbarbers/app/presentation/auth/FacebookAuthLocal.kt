package com.nearbarbers.app.presentation.auth

import androidx.compose.runtime.staticCompositionLocalOf
import com.facebook.CallbackManager

val LocalFacebookCallbackManager = staticCompositionLocalOf<CallbackManager> {
    error("Facebook CallbackManager not provided — wrap UI in CompositionLocalProvider (see MainActivity).")
}
