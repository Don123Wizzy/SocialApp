package com.example.socialapp.feature_socialApp.data.remote.cloudinary

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

class MultiPartConverter @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun convert(
        uri: Uri,
        mimeType: String = "image/*"
    ): MultipartBody.Part {

        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Unable to open Uri: $uri")

        val byteArray = inputStream.use { it.readBytes() }

        val requestBody = byteArray.toRequestBody(
            mimeType.toMediaType()
        )

        return MultipartBody.Part.createFormData(
            "file",
            "media",
            requestBody
        )
    }
}