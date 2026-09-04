package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation

import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.config.FireStoreUserFields
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.viewPagerScreens.ViewPagerCommentFragment
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.viewPagerScreens.ViewPagerPostFragment

class OtherUserProfilePagerAdapter(
    fragmentActivity: FragmentActivity, private val otherUserId : String
) : FragmentStateAdapter(fragmentActivity) {

    override fun createFragment(position: Int): Fragment {
        // i gave the ViewPagerPostFragment and ViewPagerCommentFragment, the otherUserId to uery the searched user posts and comments
        return when (position) {
            0 -> {
                ViewPagerPostFragment().apply {
                    arguments = bundleOf(
                        NavigationArgs.OTHER_USER_ID to otherUserId
                    )
                }
            }
            1 -> {
                ViewPagerCommentFragment().apply {
                    arguments = bundleOf(
                        NavigationArgs.OTHER_USER_ID to otherUserId
                    )
                }
            }
            else -> throw IllegalArgumentException("Invalid position: $position")
        }
    }

    override fun getItemCount(): Int {
        return 2
    }
}