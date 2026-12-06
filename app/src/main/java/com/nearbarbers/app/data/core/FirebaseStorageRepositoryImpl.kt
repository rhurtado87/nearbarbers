package com.nearbarbers.app.data.core

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import com.nearbarbers.app.domain.core.StorageRepository
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseStorageRepositoryImpl @Inject constructor() : StorageRepository {
    private val storage = FirebaseStorage.getInstance()

    override suspend fun uploadImage(uri: Uri, path: String): Result<String> {
        return try {
            val storageRef = storage.reference.child(path)
            storageRef.putFile(uri).await()
            val downloadUrl = storageRef.downloadUrl.await()
            Result.success(downloadUrl.toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
