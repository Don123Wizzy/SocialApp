package com.example.socialapp.feature_socialApp.domain.error

class FollowException(val followError : FollowError, cause : Throwable? = null) : Exception(cause)