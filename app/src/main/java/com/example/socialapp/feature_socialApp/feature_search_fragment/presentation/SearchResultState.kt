package com.example.socialapp.feature_socialApp.feature_search_fragment.presentation

import com.example.socialapp.data.Users


// This is sealed is for handling the various form of the state that the user can see
sealed interface SearchResultState {
    data object Initial : SearchResultState

    data object IsLoading : SearchResultState

    data class Error(val errorMessage : String) : SearchResultState

    data class Success (val users : List<Users>) : SearchResultState


}