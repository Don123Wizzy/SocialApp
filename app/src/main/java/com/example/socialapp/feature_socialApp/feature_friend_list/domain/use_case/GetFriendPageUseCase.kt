package com.example.socialapp.feature_socialApp.feature_friend_list.domain.use_case

import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListType
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendPage
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.repository.FriendListRepository
import javax.inject.Inject

class GetFriendPageUseCase @Inject constructor(
    private val friendListRepository: FriendListRepository
) {
    suspend operator fun invoke(type: FriendListType, cursor: String?): FriendPage =
        friendListRepository.getPage(type, cursor)
}