package com.nearbarbers.app.data.auth

import android.app.Activity
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.nearbarbers.app.domain.auth.UserRole
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AuthRemoteDataSource(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {

    suspend fun loginWithEmail(email: String, password: String): Result<Unit> =
        suspendCancellableCoroutine { cont ->
            firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    if (cont.isActive) cont.resume(Result.success(Unit))
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resume(Result.failure(e))
                }
        }

    suspend fun signInWithGoogleIdToken(idToken: String): Result<Unit> =
        suspendCancellableCoroutine { cont ->
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            firebaseAuth.signInWithCredential(credential)
                .addOnSuccessListener {
                    if (cont.isActive) cont.resume(Result.success(Unit))
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resume(Result.failure(e))
                }
        }

    suspend fun signInWithFacebookAccessToken(accessToken: String): Result<Unit> =
        suspendCancellableCoroutine { cont ->
            val credential = FacebookAuthProvider.getCredential(accessToken)
            firebaseAuth.signInWithCredential(credential)
                .addOnSuccessListener {
                    if (cont.isActive) cont.resume(Result.success(Unit))
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resume(Result.failure(e))
                }
        }

    suspend fun signInWithApple(activity: Activity): Result<Unit> =
        suspendCancellableCoroutine { cont ->
            val provider = OAuthProvider.newBuilder("apple.com").build()
            firebaseAuth.startActivityForSignInWithProvider(activity, provider)
                .addOnSuccessListener {
                    if (cont.isActive) cont.resume(Result.success(Unit))
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resume(Result.failure(e))
                }
        }

    suspend fun ensureDefaultUserRoleIfMissing() {
        val user = firebaseAuth.currentUser ?: return
        suspendCancellableCoroutine { cont ->
            val docRef = firestore.collection(USERS_COLLECTION).document(user.uid)
            docRef.get()
                .addOnSuccessListener { doc ->
                    if (!doc.exists()) {
                        val data = mapOf(
                            "email" to (user.email ?: ""),
                            "role" to UserRole.CLIENT.name
                        )
                        docRef.set(data, SetOptions.merge())
                            .addOnCompleteListener { cont.resume(Unit) }
                    } else {
                        cont.resume(Unit)
                    }
                }
                .addOnFailureListener { cont.resume(Unit) }
        }
    }

    suspend fun signUpWithEmail(email: String, password: String, role: UserRole): Result<Unit> =
        suspendCancellableCoroutine { cont ->
            firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val user = authResult.user
                    if (user == null) {
                        if (cont.isActive) cont.resume(Result.failure(IllegalStateException("No user after sign up")))
                        return@addOnSuccessListener
                    }
                    val data = mapOf(
                        "email" to email.trim(),
                        "role" to role.name
                    )
                    firestore.collection(USERS_COLLECTION).document(user.uid)
                        .set(data, SetOptions.merge())
                        .addOnSuccessListener {
                            if (cont.isActive) cont.resume(Result.success(Unit))
                        }
                        .addOnFailureListener { e ->
                            if (cont.isActive) cont.resume(Result.failure(e))
                        }
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resume(Result.failure(e))
                }
        }

    suspend fun getUserRoleForCurrentUser(): UserRole? =
        suspendCancellableCoroutine { cont ->
            val uid = firebaseAuth.currentUser?.uid
            if (uid == null) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }
            firestore.collection(USERS_COLLECTION).document(uid).get()
                .addOnSuccessListener { doc ->
                    val roleStr = doc.getString("role")
                    val role = roleStr?.let { s ->
                        try {
                            UserRole.valueOf(s)
                        } catch (_: IllegalArgumentException) {
                            null
                        }
                    }
                    cont.resume(role)
                }
                .addOnFailureListener {
                    cont.resume(null)
                }
        }

    fun isUserLoggedIn(): Boolean = firebaseAuth.currentUser != null

    fun getCurrentUserEmail(): String? = firebaseAuth.currentUser?.email

    suspend fun getUserName(): String? =
        suspendCancellableCoroutine { cont ->
            val uid = firebaseAuth.currentUser?.uid
            if (uid == null) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }
            firestore.collection(USERS_COLLECTION).document(uid).get()
                .addOnSuccessListener { doc ->
                    cont.resume(doc.getString("name"))
                }
                .addOnFailureListener {
                    cont.resume(null)
                }
        }

    suspend fun updateUserName(name: String): Result<Unit> =
        suspendCancellableCoroutine { cont ->
            val uid = firebaseAuth.currentUser?.uid
            if (uid == null) {
                cont.resume(Result.failure(IllegalStateException("No user logged in")))
                return@suspendCancellableCoroutine
            }
            val data = mapOf("name" to name)
            firestore.collection(USERS_COLLECTION).document(uid)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    cont.resume(Result.success(Unit))
                }
                .addOnFailureListener { e ->
                    cont.resume(Result.failure(e))
                }
        }

    suspend fun logout() {
        firebaseAuth.signOut()
    }

    companion object {
        private const val USERS_COLLECTION = "users"
    }
}
