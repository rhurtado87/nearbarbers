package com.nearbarbers.app.domain.auth

interface AuthRepository {
    suspend fun loginWithEmail(email: String, password: String): Result<Unit>
    suspend fun signUpWithEmail(email: String, password: String): Result<Unit>
    suspend fun isUserLoggedIn(): Boolean
    fun getCurrentUserEmail(): String?
    suspend fun logout()
}
