package com.example.socialapp.data
import android.os.Parcelable
import kotlinx.parcelize.Parcelize





@Parcelize
data class PostImage(
    val url: String = "",
    val width: Int = 0,
    val height: Int = 0
) : Parcelable

