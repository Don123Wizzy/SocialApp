package com.example.socialapp.feature_socialApp.feature_profileFragment.domain.model

interface UserDetailError {
    object UserNotLoggedIn : UserDetailError
    object FetchUserDetailsFailed : UserDetailError

}