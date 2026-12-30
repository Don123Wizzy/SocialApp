package com.example.socialapp.data

import com.example.socialapp.feature_socialApp.feature_Interests.presentation.Interest

data class Users(
    val name : String? = null,
    var userProfileImage : String? = null,
    val jobTitle : String = "",
    val bio : String = "",
    val lowerCaseName : String? = "",
    val userId : String? = null,
    val followersSize : Int = 0,
    val userInterests: List<Interest> = emptyList(),

)