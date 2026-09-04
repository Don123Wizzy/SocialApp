package com.example.socialapp.data

data class Users(
    val name : String? = null,
    val email : String? = null,
    var userProfileImage : String? = null,
    val jobTitle : String = "",
    val bio : String = "",
    val lowerCaseName : String? = "",
    val userId : String? = null,
    val followersSize : Int = 0
)