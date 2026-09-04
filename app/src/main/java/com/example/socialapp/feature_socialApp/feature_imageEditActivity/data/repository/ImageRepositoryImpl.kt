package com.example.socialapp.feature_socialApp.feature_imageEditActivity.data.repository

import android.net.Uri
import android.util.Log
import com.example.socialapp.feature_socialApp.config.CloudinaryConfig
import com.example.socialapp.feature_socialApp.data.remote.cloudinary.CloudinaryApi
import com.example.socialapp.feature_socialApp.data.remote.cloudinary.MultiPartConverter
import com.example.socialapp.feature_socialApp.feature_imageEditActivity.domain.repository.ImageRepository
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import javax.inject.Inject

// it is time to talk to cloudinary
// i have the cloudinary objet here i.e (private val cloudinaryApi: CloudinaryApi)
// however i need the following
// How did know?, check the function in cloudinaryApi interface
//@Path("cloudName") cloudName: String, (i have this)
//@Part file: MultipartBody.Part, ( i have this)
//@Part("upload_preset") uploadPreset: RequestBody ( i am doing this now )

class ImageRepositoryImpl @Inject constructor(
    private val cloudinaryApi: CloudinaryApi,
    private val multipartConverter: MultiPartConverter

    ) : ImageRepository {
    override suspend fun uploadImage(list: List<Uri>): List<String> {
        Log.d("ogo", "Repository entered")
        // This list must be created outside the loop because we are uploading multiple images.
        // Each loop iteration adds one secure URL to the same list.
        // If created inside the loop, a new empty list is created every time and return inside the loop
        // would stop the process after uploading only the first image.

        val uploadedUrls = mutableListOf<String>()




        for (uri in list) {

            val multipartConverterFile = multipartConverter.convert(uri)

            val uploadPreset = CloudinaryConfig.UPLOAD_PRESET.toRequestBody(
                "text/plain".toMediaType()
            )
            val cloudName = CloudinaryConfig.CLOUD_NAME
            try {
                val cloudinaryUpload =
                    cloudinaryApi.uploadImage(cloudName, multipartConverterFile, uploadPreset)



                uploadedUrls.add(cloudinaryUpload.secureUrl)


            } catch (e: HttpException) {
                Log.e(
                    "ogo",
                    "Error body: ${e.response()?.errorBody()?.string()}"
                )
            }
        }

        return uploadedUrls
    }
}