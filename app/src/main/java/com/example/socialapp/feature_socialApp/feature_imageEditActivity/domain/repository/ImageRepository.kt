package com.example.socialapp.feature_socialApp.feature_imageEditActivity.domain.repository

import android.net.Uri
import com.example.socialapp.data.PostImage

interface ImageRepository {
    suspend  fun uploadImage(list : List<Uri>) : List<PostImage>
}