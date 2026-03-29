package com.nearbarbers.app.core.utils

/**
 * Maps Firebase Auth errors to user-friendly messages.
 */
object AuthErrorMapper {

    fun getMessage(throwable: Throwable): String {
        val message = throwable.message ?: ""
        return when {
            message.contains("badly formatted", ignoreCase = true) ->
                "Please enter a valid email address."
            message.contains("no user record", ignoreCase = true) ||
            message.contains("user not found", ignoreCase = true) ->
                "No account found with this email. Please sign up first."
            message.contains("password is invalid", ignoreCase = true) ||
            message.contains("wrong password", ignoreCase = true) ->
                "Incorrect password. Please try again."
            message.contains("API key", ignoreCase = true) ||
            message.contains("API_KEY", ignoreCase = true) ->
                "App configuration error. Please check that google-services.json is from your Firebase project."
            message.contains("network", ignoreCase = true) ||
            message.contains("connection", ignoreCase = true) ->
                "Network error. Please check your internet connection."
            message.contains("not allowed", ignoreCase = true) ->
                "Email/Password sign-in is not enabled. Enable it in Firebase Console."
            message.contains("already in use", ignoreCase = true) ->
                "This email is already registered. Please log in instead."
            message.contains("weak password", ignoreCase = true) ->
                "Password must be at least 6 characters."
            else -> message.ifEmpty { "Something went wrong. Please try again." }
        }
    }
}
