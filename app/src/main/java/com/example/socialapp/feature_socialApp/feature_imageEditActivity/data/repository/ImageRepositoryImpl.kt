package com.example.socialapp.feature_socialApp.feature_imageEditActivity.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.socialapp.data.PostImage
import com.example.socialapp.feature_socialApp.config.CloudinaryConfig
import com.example.socialapp.feature_socialApp.data.remote.cloudinary.CloudinaryApi
import com.example.socialapp.feature_socialApp.data.remote.cloudinary.MultiPartConverter
import com.example.socialapp.feature_socialApp.feature_imageEditActivity.domain.repository.ImageRepository
import dagger.hilt.android.qualifiers.ApplicationContext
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
    private val multipartConverter: MultiPartConverter,
    @ApplicationContext private val context : Context

    ) : ImageRepository {
    override suspend fun uploadImage(list: List<Uri>): List<PostImage> {

        // This list must be created outside the loop because we are uploading multiple images.
        // Each loop iteration adds one secure URL to the same list.
        // If created inside the loop, a new empty list is created every time and return inside the loop
        // would stop the process after uploading only the first image.

        val uploadedUrls = mutableListOf<PostImage>()





        for (uri in list) {
            val(uriWidth, uriHeight ) = getImageDimensions(uri)

            val multipartConverterFile = multipartConverter.convert(uri)

            val uploadPreset = CloudinaryConfig.UPLOAD_PRESET.toRequestBody(
                "text/plain".toMediaType()
            )
            val cloudName = CloudinaryConfig.CLOUD_NAME
            try {
                val cloudinaryUpload =
                    cloudinaryApi.uploadImage(cloudName, multipartConverterFile, uploadPreset)



                uploadedUrls.add(
                    PostImage(
                        url = cloudinaryUpload.secureUrl,
                        width = uriWidth,
                        height = uriHeight
                    )
                )


            } catch (e: HttpException) {

            }
        }

        return uploadedUrls
    }

    //The funtion job is get the dimension of the uri
    private fun getImageDimensions(uri: Uri): Pair<Int, Int> {
        val inputStream = context.contentResolver.openInputStream(uri)

        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        BitmapFactory.decodeStream(inputStream, null, options)

        inputStream?.close()

        return Pair(
            options.outWidth,
            options.outHeight
        )
    }
}