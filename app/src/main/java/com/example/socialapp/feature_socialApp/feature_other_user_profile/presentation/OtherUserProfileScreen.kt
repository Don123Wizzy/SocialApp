package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.example.socialapp.databinding.OtherUserProfileBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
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
        supportActionBar?.hide()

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

        viewModel.getOtherUserMetaData(otherUserId)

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

                    }
                }
            }
        }

    }
}