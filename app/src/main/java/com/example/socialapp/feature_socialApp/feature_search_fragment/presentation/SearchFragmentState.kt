package com.example.socialapp.feature_socialApp.feature_search_fragment.presentation

import com.example.socialapp.data.Users

data class SearchFragmentState (
    val searchInputText : String = "",
    val searchResultState : SearchResultState = SearchResultState.Initial
)