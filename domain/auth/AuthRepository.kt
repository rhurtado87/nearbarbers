package com.nearbarbers.app.domain.auth

interface AuthRepository {
    suspend fun loginWithEmail(email: String, password: String): Result<Unit>
    suspend fun registerWithEmail(email: String, password: String): Result<Unit>
    suspend fun isUserLoggedIn(): Boolean
    suspend fun logout()
}

