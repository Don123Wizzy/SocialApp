package com.example.socialapp.feature_socialApp.feature_discover_users.presentation

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.socialapp.MainActivity
import com.example.socialapp.R
import com.example.socialapp.databinding.DiscoveryScreenBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.error.DiscoveryError
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.HomeFragmentScreen
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.OtherUserProfileScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DiscoveryScreen : AppCompatActivity() {
    private lateinit var binding: DiscoveryScreenBinding
    private val viewModel: DiscoveryScreenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DiscoveryScreenBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                view.paddingBottom
            )

            insets

        }
        supportActionBar?.hide()

        val discoveryScreenAdapter = DiscoveryScreenAdapter(
            onFollowClick = { discoverUser ->
                if (discoverUser.isFollowing) {
                    viewModel.onEvents(DiscoveryScreenEvent.UnFollowUser(discoverUser.userId))   // following -> unfollow
                } else {
                    viewModel.onEvents(DiscoveryScreenEvent.FollowUser(discoverUser.userId))     // not following -> follow
                }
            },
            onDiscoveryUserClick = { discoverUser ->
                viewModel.onEvents(DiscoveryScreenEvent.OpenUserProfile(discoverUser.userId))
            }
        )
        binding.discoveryFeedRecyclerView.adapter = discoveryScreenAdapter
        binding.discoveryFeedRecyclerView.layoutManager =
            LinearLayoutManager(this)

        binding.refreshDiscoveryButton.setOnClickListener {
            viewModel.getDiscoverUsers()
        }

        binding.btnContinueToHome.setOnClickListener {
            viewModel.onEvents(DiscoveryScreenEvent.ContinueToHome)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { discoveryScreenState ->
                        if (discoveryScreenState.isLoading){
                            binding.discoveryStatusContainer.visibility = View.VISIBLE
                            binding.discoveryEmptyState.visibility = View.GONE
                            binding.discoveryProgressBar.visibility = View.VISIBLE
                            binding.errorLayout.visibility = View.GONE
                        }else{
                            binding.discoveryStatusContainer.visibility = View.VISIBLE
                            discoveryScreenAdapter.submitList(discoveryScreenState.discoverUser)
                            binding.discoveryProgressBar.visibility = View.GONE
                            binding.discoveryEmptyState.visibility = View.GONE
                        }
                        if (discoveryScreenState.discoverUserEmpty){
                            binding.discoveryEmptyState.visibility = View.VISIBLE
                            binding.discoveryStatusContainer.visibility = View.VISIBLE
                            binding.discoveryProgressBar.visibility = View.GONE
                            binding.errorLayout.visibility = View.GONE
                        }
                        when (val errorResult = discoveryScreenState.discoveryError ){
                            DiscoveryError.None -> {}
                            DiscoveryError.NetworkIssue -> {
                                binding.discoveryEmptyState.visibility = View.GONE
                                binding.discoveryStatusContainer.visibility = View.GONE
                                binding.discoveryProgressBar.visibility = View.GONE
                                binding.errorLayout.visibility = View.VISIBLE
                                binding.errorTitleTextView.setText(R.string.error_network_title)
                                binding.errorMessageTextView.setText(R.string.error_network_message)
                                binding.errorActionButton.setText(R.string.error_try_again)

                            }
                            DiscoveryError.Unknown -> {
                                binding.discoveryEmptyState.visibility = View.GONE
                                binding.discoveryStatusContainer.visibility = View.GONE
                                binding.discoveryProgressBar.visibility = View.GONE
                                binding.errorLayout.visibility = View.VISIBLE
                                binding.errorTitleTextView.setText(R.string.error_unknown_title)
                                binding.errorMessageTextView.setText(R.string.error_unknown_message)
                                binding.errorActionButton.setText(R.string.error_try_again)

                            }
                            DiscoveryError.UnidentifiedUser -> {
                                binding.discoveryEmptyState.visibility = View.GONE
                                binding.discoveryStatusContainer.visibility = View.GONE
                                binding.discoveryProgressBar.visibility = View.GONE
                                binding.errorLayout.visibility = View.VISIBLE
                                binding.errorTitleTextView.setText(R.string.error_user_not_found_title)
                                binding.errorMessageTextView.setText(R.string.error_user_not_found_message)
                                binding.errorActionButton.setText(R.string.error_back_to_login)

                            }
                            DiscoveryError.SomethingWentWrong -> {
                                binding.discoveryEmptyState.visibility = View.GONE
                                binding.discoveryStatusContainer.visibility = View.GONE
                                binding.discoveryProgressBar.visibility = View.GONE
                                binding.errorLayout.visibility = View.VISIBLE
                                binding.errorTitleTextView.setText(R.string.error_something_went_wrong_title)
                                binding.errorMessageTextView.setText(R.string.error_something_went_wrong_message)
                                binding.errorActionButton.setText(R.string.error_try_again)

                            }
                        }
                    }


                }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is DiscoveryScreenEvent.OpenUserProfile -> {
                                val intent =
                                    Intent(this@DiscoveryScreen, OtherUserProfileScreen::class.java)
                                intent.putExtra(NavigationArgs.OTHER_USER_ID, event.targetUserId)

                                startActivity(intent)
                            }

                            is DiscoveryScreenEvent.FollowUser -> {

                            }

                            is DiscoveryScreenEvent.UnFollowUser -> {}
                            DiscoveryScreenEvent.ContinueToHome -> {
                                val intent = Intent(this@DiscoveryScreen, MainActivity::class.java)
                                startActivity(intent)
                            }
                        }

                    }


                }

            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.getDiscoverUsers()
    }
}