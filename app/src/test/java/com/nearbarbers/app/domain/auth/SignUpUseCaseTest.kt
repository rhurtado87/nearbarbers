package com.nearbarbers.app.domain.auth

import android.app.Activity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignUpUseCaseTest {
    private class FakeAuthRepository : AuthRepository {
        var savedName: String? = null
        var savedPublicIdName: String? = null

        override suspend fun signUpWithEmail(
            email: String,
            password: String,
            role: UserRole,
            fullName: String,
            publicIdName: String
        ): Result<String> {
            savedName = fullName
            savedPublicIdName = publicIdName
            return Result.success("${publicIdName}_123456")
        }

        override suspend fun loginWithEmail(email: String, password: String): Result<Unit> = error("unused")
        override suspend fun getUserRoleForCurrentUser(): UserRole? = error("unused")
        override suspend fun signInWithGoogleIdToken(idToken: String): Result<Unit> = error("unused")
        override suspend fun signInWithFacebookAccessToken(accessToken: String): Result<Unit> = error("unused")
        override suspend fun signInWithApple(activity: Activity): Result<Unit> = error("unused")
        override suspend fun ensureDefaultUserRoleIfMissing() = error("unused")
        override suspend fun isUserLoggedIn(): Boolean = error("unused")
        override fun getCurrentUserEmail(): String? = error("unused")
        override suspend fun getUserName(): String? = error("unused")
        override suspend fun updateUserName(name: String): Result<Unit> = error("unused")
        override suspend fun logout() = error("unused")
    }

    @Test
    fun validNameAndThirteenCharacterIdArePassedToRepository() = runBlocking {
        val repository = FakeAuthRepository()
        val result = SignUpUseCase(repository)(
            "user@example.com", "password", UserRole.BARBER, "  Full Name  ", "abcdefghijklm"
        )

        assertEquals("abcdefghijklm_123456", result.getOrThrow())
        assertEquals("Full Name", repository.savedName)
        assertEquals("abcdefghijklm", repository.savedPublicIdName)
    }

    @Test
    fun invalidNamesIdsAndAdminAreRejectedBeforeAccountCreation() = runBlocking {
        val repository = FakeAuthRepository()
        val signUp = SignUpUseCase(repository)
        assertTrue(signUp("user@example.com", "password", UserRole.CLIENT, " ", "name").isFailure)
        for (invalidId in listOf("", "abcdefghijklmn", "Name", "with space", "name-1")) {
            assertTrue(signUp("user@example.com", "password", UserRole.CLIENT, "Name", invalidId).isFailure)
        }
        assertTrue(signUp("user@example.com", "password", UserRole.ADMIN, "Name", "name").isFailure)
        assertEquals(null, repository.savedName)
    }
}
