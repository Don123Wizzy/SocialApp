package com.example.socialapp.feature_socialApp.feature_discover_users.presentation.state

import com.example.socialapp.feature_socialApp.feature_discover_users.domain.error.DiscoveryError
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.model.DiscoverUser

data class DiscoveryScreenState(
    val isLoading : Boolean = false,
    val discoverUser: List<DiscoverUser> = emptyList(),
    val discoveryError: DiscoveryError = DiscoveryError.None
){
    val discoverUserEmpty : Boolean
        get() = !isLoading && discoveryError == DiscoveryError.None && discoverUser.isEmpty()
}