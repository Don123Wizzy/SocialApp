package com.example.socialapp.feature_socialApp.feature_communication.domain.util

import javax.inject.Inject

//userIdA + userIdB
//        ↓
//      sort
//        ↓
//   combine them
//        ↓
// conversationId

class ConversationIdGenerator @Inject constructor() {
    operator fun invoke (user1Id : String, user2Id : String) : String{
        return listOf(user1Id,user2Id).sorted().joinToString("_")

    }
}