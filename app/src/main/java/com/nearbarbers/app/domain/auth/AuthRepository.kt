package com.nearbarbers.app.domain.auth

import android.app.Activity

interface AuthRepository {
    suspend fun loginWithEmail(email: String, password: String): Result<Unit>
    suspend fun signUpWithEmail(
        email: String,
        password: String,
        role: UserRole,
        fullName: String,
        publicIdName: String
    ): Result<String>
    suspend fun getUserRoleForCurrentUser(): UserRole?
    suspend fun signInWithGoogleIdToken(idToken: String): Result<Unit>
    suspend fun signInWithFacebookAccessToken(accessToken: String): Result<Unit>
    suspend fun signInWithApple(activity: Activity): Result<Unit>
    suspend fun ensureDefaultUserRoleIfMissing()
    suspend fun isUserLoggedIn(): Boolean
    fun getCurrentUserEmail(): String?
    suspend fun getUserName(): String?
    suspend fun updateUserName(name: String): Result<Unit>
    suspend fun logout()
}
