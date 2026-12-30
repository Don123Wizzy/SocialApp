package com.example.socialapp.feature_socialApp.feature_friend_list.presentation

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ConcatAdapter
import com.example.socialapp.R
import com.example.socialapp.databinding.FriendListScreenBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListType
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.OtherUserProfileScreen
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import com.google.android.material.tabs.TabLayout

@AndroidEntryPoint
class FriendListScreen : AppCompatActivity() {

    private lateinit var binding: FriendListScreenBinding
    private val viewModel: FriendListScreenViewModel by viewModels()

    // To scroll to the top only when the user switches tabs, not on every update
    private var shownTab: FriendListType? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = FriendListScreenBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(view.paddingLeft, systemBars.top, view.paddingRight, view.paddingBottom)
            insets
        }
        supportActionBar?.hide()

        val listAdapter = FriendListAdapter(
            onUserClick = { user ->
                viewModel.onEvents(FriendListScreenEvent.UserClicked(user.userId))
            },
            onFollowButtonClick = { user ->
                // The adapter only reports the tap; the current state decides which action
                if (user.isFollowing) viewModel.onEvents(FriendListScreenEvent.UnfollowClicked(user))
                else viewModel.onEvents(FriendListScreenEvent.FollowClicked(user))
            }
        )
        val footerAdapter = FriendListFooterAdapter(
            onSeeMoreClick = { viewModel.onEvents(FriendListScreenEvent.SeeMore) }
        )
        // Rows first, then the "See more" footer below them
        binding.rcFriendList.adapter = ConcatAdapter(listAdapter, footerAdapter)

        setUpTabs()

        binding.errorActionButton.setOnClickListener {
            viewModel.onEvents(FriendListScreenEvent.Retry)
        }
        binding.findPeopleButton.setOnClickListener {
            // Selecting the tab triggers the tab listener, which sends TabSelected
            binding.tabLayout.getTabAt(FriendListType.DISCOVER.ordinal)?.select()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state -> render(state, listAdapter, footerAdapter) }
                }
                launch {
                    viewModel.events.collect { event -> handleUiEvent(event) }
                }
            }
        }
    }

    // One tab per FriendListType, in enum order. The tag tells us which list a tab means.
    private fun setUpTabs() {
        val labels = mapOf(
            FriendListType.FOLLOWING to R.string.friend_tab_following,
            FriendListType.FOLLOWERS to R.string.friend_tab_followers,
            FriendListType.DISCOVER to R.string.friend_tab_discover
        )
        FriendListType.values().forEach { type ->
            binding.tabLayout.addTab(
                binding.tabLayout.newTab().setText(labels.getValue(type)).setTag(type)
            )
        }

        // Restore the selected tab (e.g. after rotation) BEFORE adding the listener,
        // so this selection doesn't send an event
        binding.tabLayout.getTabAt(viewModel.uiState.value.selectedTab.ordinal)?.select()

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                (tab.tag as? FriendListType)?.let {
                    viewModel.onEvents(FriendListScreenEvent.TabSelected(it))
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun render(
        state: FriendListScreenState,
        listAdapter: FriendListAdapter,
        footerAdapter: FriendListFooterAdapter
    ) {
        val tab = state.current
        val hasError = tab.error !is FriendListError.None

        binding.friendProgressBar.isVisible = tab.isLoading
        binding.friendEmptyState.isVisible = tab.isEmpty
        binding.errorLayout.isVisible = hasError
        binding.rcFriendList.isVisible = !hasError

        listAdapter.followLoadingIds = state.followLoadingIds
        listAdapter.submitList(tab.users)
        footerAdapter.update(visible = tab.hasMore, loading = tab.isLoadingMore)

        // Start at the top after switching tabs
        if (shownTab != state.selectedTab) {
            shownTab = state.selectedTab
            binding.rcFriendList.scrollToPosition(0)
        }

        if (tab.isEmpty) showEmptyState(state.selectedTab)

        when (tab.error) {
            FriendListError.None -> {}
            FriendListError.NetworkIssue -> {
                binding.errorTitleTextView.setText(R.string.error_network_title)
                binding.errorMessageTextView.setText(R.string.error_network_message)
            }
            FriendListError.Unknown -> {
                binding.errorTitleTextView.setText(R.string.error_unknown_title)
                binding.errorMessageTextView.setText(R.string.error_unknown_message)
            }
        }
    }

    // Each tab has its own wording; only Following offers the "Find people" button
    private fun showEmptyState(type: FriendListType) {
        val (title, message) = when (type) {
            FriendListType.FOLLOWING ->
                R.string.friend_empty_following_title to R.string.friend_empty_following_message
            FriendListType.FOLLOWERS ->
                R.string.friend_empty_followers_title to R.string.friend_empty_followers_message
            FriendListType.DISCOVER ->
                R.string.friend_empty_discover_title to R.string.friend_empty_discover_message
        }
        binding.tvEmptyTitle.setText(title)
        binding.tvEmptyMessage.setText(message)
        binding.findPeopleButton.isVisible = type == FriendListType.FOLLOWING
    }

    private fun handleUiEvent(event: FriendListUiEvent) {
        when (event) {
            is FriendListUiEvent.OpenProfile -> startActivity(
                Intent(this, OtherUserProfileScreen::class.java)
                    .putExtra(NavigationArgs.OTHER_USER_ID, event.userId)
            )
            FriendListUiEvent.ShowFollowError ->
                Snackbar.make(binding.root, R.string.friend_follow_failed, Snackbar.LENGTH_LONG).show()
            FriendListUiEvent.ShowLoadMoreError ->
                Snackbar.make(binding.root, R.string.friend_load_more_failed, Snackbar.LENGTH_LONG).show()
        }
    }
}