package com.nearbarbers.app.domain.core

import android.net.Uri

interface StorageRepository {
    /**
     * Uploads an image to storage and returns the public URL.
     * @param uri The local URI of the image to upload.
     * @param path The path in storage where the image should be stored (e.g., "barbers/id/gallery").
     */
    suspend fun uploadImage(uri: Uri, path: String): Result<String>
}
