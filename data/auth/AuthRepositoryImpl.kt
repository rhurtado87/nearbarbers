package com.nearbarbers.app.data.auth

import com.nearbarbers.app.domain.auth.AuthRepository

class AuthRepositoryImpl(
    private val remoteDataSource: AuthRemoteDataSource
) : AuthRepository {

    override suspend fun loginWithEmail(email: String, password: String): Result<Unit> {
        return remoteDataSource.loginWithEmail(email, password)
    }

    override suspend fun registerWithEmail(email: String, password: String): Result<Unit> {
        return remoteDataSource.registerWithEmail(email, password)
    }

    override suspend fun isUserLoggedIn(): Boolean {
        return remoteDataSource.isUserLoggedIn()
    }

    override suspend fun logout() {
        remoteDataSource.logout()
    }
}

