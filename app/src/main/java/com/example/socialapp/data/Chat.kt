package com.example.socialapp.data

data class Chat(
    val imagePicUrl: String ="",
    val userName: String = "",
    val lastMessage: String = "",
    val textTime: Long = 0L,
    val unReadMessagesCount: Int = 0

)
