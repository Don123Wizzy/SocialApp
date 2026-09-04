package com.example.socialapp.feature_socialApp.feature_search_fragment.presentation

import com.example.socialapp.data.Users

sealed class SearchFragmentEvents {
    data class SearchInputText(val searchInput: String) : SearchFragmentEvents()
    data class SearchUsers(val query: String) : SearchFragmentEvents()

    data class ClickSearchedUser(val user : Users) : SearchFragmentEvents()
}