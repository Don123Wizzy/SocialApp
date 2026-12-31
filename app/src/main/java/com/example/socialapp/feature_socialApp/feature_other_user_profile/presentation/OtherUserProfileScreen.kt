package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.databinding.OtherUserProfileBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.feature_communication.presentation.ChatActivity
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.events.OtherUserProfileEvents
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.FollowButtonState
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.MessageState
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.OtherUserProfileResultState
import com.google.android.material.tabs.TabLayoutMediator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch


@AndroidEntryPoint
class OtherUserProfileScreen : AppCompatActivity() {
    private lateinit var binding: OtherUserProfileBinding
    private val viewModel: OtherUserProfileViewModel by viewModels()

    private lateinit var otherUserProfilePagerAdapter: OtherUserProfilePagerAdapter
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = OtherUserProfileBinding.inflate(layoutInflater)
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
        binding.btnBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val otherUserId = intent.getStringExtra(NavigationArgs.OTHER_USER_ID) ?: run {
            Toast.makeText(
                this,
                "Unable to open user profile. Please try again.",
                Toast.LENGTH_SHORT
            )
                .show()

            finish()
            return
        }

        // You can't follow or message yourself
        val isMyProfile = viewModel.isMyProfile(otherUserId)
        binding.followButtonContainer.isVisible = !isMyProfile
        binding.btnMessage.isVisible = !isMyProfile

        viewModel.getOtherUserMetaData(otherUserId)
        viewModel.determineMessageButtonState(otherUserId)

        binding.btnRetry.setOnClickListener {
            viewModel.getOtherUserMetaData(otherUserId)
            viewModel.determineMessageButtonState(otherUserId)
        }

        otherUserProfilePagerAdapter = OtherUserProfilePagerAdapter(this, otherUserId = otherUserId)

        binding.otherUserProfileViewPager.apply {
            adapter = otherUserProfilePagerAdapter
            orientation = ViewPager2.ORIENTATION_HORIZONTAL
        }

        //connecting the TabLayout to the ViewPager
        // User the TabLayoutMediator class, it reuired a
        // tabLayout, viewPager and a tabConfigurationStrategy(an interface)
        TabLayoutMediator(
            binding.otherUserTabLayout,
            binding.otherUserProfileViewPager
        ) { tab, position ->
            when (position) {
                0 -> tab.text = "Posts"
                1 -> tab.text = "Comments"
            }

        }.attach()

        binding.btnFollow.setOnClickListener {
            viewModel.onEvents(
                OtherUserProfileEvents.ToggleFollow(otherUserId)
            )
        }

        binding.btnMessage.setOnClickListener {
            val state = viewModel.uiState.value.otherUserProfileResultState
            if (state is OtherUserProfileResultState.Success){
                val otherUser = state.user
                val otherUserName = otherUser.name
                val otherUserProfileImage = otherUser.userProfileImage
                val otherUserId = otherUser.userId


                val intent = Intent(this, ChatActivity::class.java)
                intent.putExtra("otherUserId", otherUserId)
                intent.putExtra("otherUserName", otherUserName)
                intent.putExtra("otherUserImage", otherUserProfileImage)

                startActivity(intent)
            }

        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        when (val result = state.otherUserProfileResultState) {
                            OtherUserProfileResultState.Initial -> {}
                            OtherUserProfileResultState.IsLoading -> {
                                binding.progressBar.visibility = View.VISIBLE
                                binding.profileContent.visibility = View.GONE
                                binding.errorLayout.visibility = View.GONE
                            }

                            is OtherUserProfileResultState.Success -> {
                                binding.progressBar.visibility = View.GONE
                                binding.errorLayout.visibility = View.GONE
                                binding.profileContent.visibility = View.VISIBLE

                                Glide.with(binding.root).load(result.user.userProfileImage)
                                    .into(binding.imProfileImage)

                                binding.tvUserName.text = result.user.name
                                binding.tvJobTitle.text = result.user.jobTitle
                                binding.tvShortBio.text = result.user.bio
                                binding.tvFollowersCount.text = result.user.followersSize.toString()

                            }

                            OtherUserProfileResultState.Error -> {
                                binding.progressBar.visibility = View.GONE
                                binding.profileContent.visibility = View.GONE
                                binding.errorLayout.visibility = View.VISIBLE

                            }
                        }

                        when (val result = state.messageState) {
                            MessageState.Initial -> {
                                binding.btnMessage.isEnabled = false
                            }

                            MessageState.Enable -> {
                                binding.btnMessage.isEnabled = true
                            }
                        }
                        when (state.followButtonState) {
                            FollowButtonState.Idle -> {
                                binding.btnFollow.isEnabled = true
                                binding.btnFollow.isVisible = true
                                binding.followProgressBar.isVisible = false
                            }

                            FollowButtonState.IsLoading -> {
                                binding.btnFollow.isEnabled = false
                                binding.followProgressBar.isVisible = true
                            }

                            FollowButtonState.Success -> {
                                binding.btnFollow.isVisible = true
                                binding.btnFollow.isEnabled = true
                                binding.followProgressBar.isVisible = false
                                binding.btnFollow.setText(
                                    if (state.isFollowing) {
                                        R.string.following
                                    } else {
                                        R.string.follow
                                    }
                                )
                            }

                            FollowButtonState.Error -> {
                                binding.btnFollow.isVisible = true
                                binding.btnFollow.isEnabled = true
                                binding.followProgressBar.isVisible = false
                            }
                        }

                        binding.btnFollow.setText(
                            if (state.isFollowing) {
                                R.string.following
                            } else {
                                R.string.follow
                            }
                        )

                    }
                }
            }
        }

    }
}