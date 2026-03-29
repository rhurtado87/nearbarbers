package com.nearbarbers.app.data.language

import com.google.firebase.firestore.FirebaseFirestore
import com.nearbarbers.app.domain.language.AppLanguage
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class LanguageRemoteDataSource(private val firestore: FirebaseFirestore) {

    suspend fun saveUserLanguage(userId: String, language: AppLanguage): Result<Unit> =
        suspendCancellableCoroutine { cont ->
            if (userId.isBlank()) {
                if (cont.isActive) cont.resume(Result.failure(IllegalArgumentException("User ID cannot be empty")))
                return@suspendCancellableCoroutine
            }

            firestore.collection("users").document(userId)
                .update(mapOf("preferredLanguage" to language.code))
                .addOnSuccessListener {
                    if (cont.isActive) cont.resume(Result.success(Unit))
                }
                .addOnFailureListener { error ->
                    if (cont.isActive) cont.resume(Result.failure(error))
                }
        }

    suspend fun getUserLanguage(userId: String): Result<AppLanguage> =
        suspendCancellableCoroutine { cont ->
            if (userId.isBlank()) {
                if (cont.isActive) cont.resume(Result.failure(IllegalArgumentException("User ID cannot be empty")))
                return@suspendCancellableCoroutine
            }

            firestore.collection("users").document(userId)
                .get()
                .addOnSuccessListener { document ->
                    try {
                        val languageCode = document.getString("preferredLanguage") ?: AppLanguage.ENGLISH.code
                        val language = AppLanguage.fromCode(languageCode)
                        if (cont.isActive) cont.resume(Result.success(language))
                    } catch (e: Exception) {
                        if (cont.isActive) cont.resume(Result.failure(e))
                    }
                }
                .addOnFailureListener { error ->
                    if (cont.isActive) cont.resume(Result.failure(error))
                }
        }
}
