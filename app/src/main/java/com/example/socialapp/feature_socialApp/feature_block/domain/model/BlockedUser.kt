package com.example.socialapp.feature_socialApp.feature_block.domain.model

data class BlockedUser(
    val userId: String,
    val name: String?,            // null = they deleted their account
    val profileImage: String?
)