package com.example.socialapp.feature_socialApp.feature_search_fragment.presentation

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SearchView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.socialapp.R
import com.example.socialapp.databinding.FragmentSearchBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.OtherUserProfileScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SearchFragmentScreen : Fragment() {
    private var _binding: FragmentSearchBinding? = null
    val binding get() = _binding!!
    private val viewModel: SearchFragmentViewModel by viewModels()
    private lateinit var searchAdapter: SearchAdapter


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return _binding!!.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        searchAdapter = SearchAdapter(
            onClickSearchedUser = { searchedUser ->
                viewModel.onEvents(SearchFragmentEvents.ClickSearchedUser(searchedUser))
            }
        )


        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = searchAdapter
        }

        binding.searchBar.setOnQueryTextListener(
            object : SearchView.OnQueryTextListener {

                override fun onQueryTextSubmit(query: String?): Boolean {
                    if (!query.isNullOrBlank()) {
                        viewModel.onEvents(SearchFragmentEvents.SearchUsers(query))
                    }
                    return true
                }

                override fun onQueryTextChange(newText: String?): Boolean {
                    newText?.let {
                        viewModel.onEvents(SearchFragmentEvents.SearchInputText(it))
                    }
                    return true
                }
            }
        )

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        // Only when it differs, so the cursor doesn't jump while you type
                        if (binding.searchBar.query.toString() != state.searchInputText) {
                            binding.searchBar.setQuery(state.searchInputText, false)
                        }

                        val result = state.searchResultState
                        val users = (result as? SearchResultState.Success)?.users.orEmpty()

                        binding.progressBar.isVisible = result is SearchResultState.IsLoading
                        binding.recyclerView.isVisible = users.isNotEmpty()
                        searchAdapter.submitList(users)

                        val message = when {
                            result is SearchResultState.Error -> result.errorMessage
                            result is SearchResultState.Success && users.isEmpty() -> getString(R.string.no_users_found)
                            else -> null
                        }
                        binding.tvNoUsers.isVisible = message != null
                        binding.tvNoUsers.text = message
                    }
                }
                launch {
                    viewModel.events.collect { events ->
                        when (events){
                            is SearchFragmentEvents.ClickSearchedUser -> {
                                val otherUserId = events.user.userId
                                val intent = Intent(requireContext(), OtherUserProfileScreen::class.java)
                                intent.putExtra(NavigationArgs.OTHER_USER_ID, otherUserId)
                                startActivity(intent)


                            }
                            else -> {}
                        }
                    }

                }


            }
        }

    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}