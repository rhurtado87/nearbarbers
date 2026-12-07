package com.nearbarbers.app.data.auth

import android.app.Activity
import com.nearbarbers.app.domain.auth.AuthRepository
import com.nearbarbers.app.domain.auth.UserRole

class AuthRepositoryImpl(
    private val remoteDataSource: AuthRemoteDataSource
) : AuthRepository {

    override suspend fun loginWithEmail(email: String, password: String): Result<Unit> {
        return remoteDataSource.loginWithEmail(email, password)
    }

    override suspend fun signUpWithEmail(
        email: String,
        password: String,
        role: UserRole,
        fullName: String,
        publicIdName: String
    ): Result<String> {
        return remoteDataSource.signUpWithEmail(email, password, role, fullName, publicIdName)
    }

    override suspend fun getUserRoleForCurrentUser(): UserRole? {
        return remoteDataSource.getUserRoleForCurrentUser()
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<Unit> {
        return remoteDataSource.signInWithGoogleIdToken(idToken)
    }

    override suspend fun signInWithFacebookAccessToken(accessToken: String): Result<Unit> {
        return remoteDataSource.signInWithFacebookAccessToken(accessToken)
    }

    override suspend fun signInWithApple(activity: Activity): Result<Unit> {
        return remoteDataSource.signInWithApple(activity)
    }

    override suspend fun ensureDefaultUserRoleIfMissing() {
        remoteDataSource.ensureDefaultUserRoleIfMissing()
    }

    override suspend fun isUserLoggedIn(): Boolean {
        return remoteDataSource.isUserLoggedIn()
    }

    override fun getCurrentUserEmail(): String? {
        return remoteDataSource.getCurrentUserEmail()
    }

    override suspend fun getUserName(): String? {
        return remoteDataSource.getUserName()
    }

    override suspend fun updateUserName(name: String): Result<Unit> {
        return remoteDataSource.updateUserName(name)
    }

    override suspend fun logout() {
        remoteDataSource.logout()
    }
}
