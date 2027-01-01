package com.example.socialapp.feature_socialApp.feature_friend_list.domain.use_case

import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.ObserveBlockedUserIdsUseCase
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListType
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendPage
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.repository.FriendListRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class GetFriendPageUseCase @Inject constructor(
    private val friendListRepository: FriendListRepository,
    private val observeBlockedUserIds: ObserveBlockedUserIdsUseCase
) {
    suspend operator fun invoke(type: FriendListType, cursor: String?): FriendPage {
        val blocked = observeBlockedUserIds().first()
        val page = friendListRepository.getPage(type, cursor)
        return page.copy(users = page.users.filterNot { it.userId in blocked })
    }
}