package com.nearbarbers.app.data.auth

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

private const val TAG = "AuthRemoteDataSource"

class AuthRemoteDataSource(
    private val firebaseAuth: FirebaseAuth
) {

    suspend fun loginWithEmail(email: String, password: String): Result<Unit> =
        suspendCancellableCoroutine { cont ->
            try {
                Log.d(TAG, "Attempting login for: $email")
                firebaseAuth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener {
                        Log.d(TAG, "Login successful for: $email")
                        if (cont.isActive) cont.resume(Result.success(Unit))
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Login failed: ${e.message}", e)
                        if (cont.isActive) cont.resume(Result.failure(e))
                    }
            } catch (e: Exception) {
                Log.e(TAG, "Login exception: ${e.message}", e)
                if (cont.isActive) cont.resume(Result.failure(e))
            }
        }

    suspend fun registerWithEmail(email: String, password: String): Result<Unit> =
        suspendCancellableCoroutine { cont ->
            try {
                Log.d(TAG, "Attempting registration for: $email")
                firebaseAuth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener {
                        Log.d(TAG, "Registration successful for: $email")
                        if (cont.isActive) cont.resume(Result.success(Unit))
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Registration failed: ${e.message}", e)
                        if (cont.isActive) cont.resume(Result.failure(e))
                    }
            } catch (e: Exception) {
                Log.e(TAG, "Registration exception: ${e.message}", e)
                if (cont.isActive) cont.resume(Result.failure(e))
            }
        }

    fun isUserLoggedIn(): Boolean = firebaseAuth.currentUser != null

    suspend fun logout() {
        firebaseAuth.signOut()
        Log.d(TAG, "User logged out")
    }
}

