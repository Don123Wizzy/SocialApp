package com.example.socialapp.feature_socialApp.feature_friend_list.domain.repository

import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListType
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendPage

interface FriendListRepository {
    // cursor = null loads the first page. Throws FriendListException on failure.
    suspend fun getPage(type: FriendListType, cursor: String?): FriendPage
}