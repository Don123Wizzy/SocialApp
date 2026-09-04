package com.example.socialapp.data

data class Notification (
    val following : String = "true",
    val nameOfUser :String? = "",
    val userThatFollowedId : String? = "",
    val userBeingFollowedId : String? = "",
    val timeStamp : Long = 0L
)
