package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.viewPagerScreens

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.socialapp.R
import com.example.socialapp.databinding.FragmentViewPagerPostBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.events.ViewPagerPostEvents
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.OtherPostsResultState
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.viewPagerAdapters.ViewPagerPostAdapter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ViewPagerPostFragment : Fragment() {
    private var _binding: FragmentViewPagerPostBinding? = null
    val binding get() = _binding!!

    private val viewModel : ViewPagerPostViewModel by viewModels()



    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentViewPagerPostBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val otherUserId = arguments?.getString(NavigationArgs.OTHER_USER_ID) ?: return
        viewModel.getPosts(otherUserId)

        val adapter = ViewPagerPostAdapter(
            onFollowClick = {

            },
            onProfileClick = { post ->
                viewModel.onEvents(ViewPagerPostEvents.ProfileButton(post.userId))
            },
            onLikeClick = { post ->
                viewModel.onEvents(ViewPagerPostEvents.LikeButton(post))
            },

            onShareClick = { post ->
                viewModel.onEvents(ViewPagerPostEvents.ShareButton(post.userId))
            },
            onCommentClick = { post ->
                viewModel.onEvents(ViewPagerPostEvents.OpenCommentBottomSheet(post))
            },
            onReadMoreClick = { post ->
                viewModel.onEvents(ViewPagerPostEvents.ReadMoreReadLess(post.userId))
            }

        )
        binding.otherUserProfilePostRecyclerView.adapter = adapter
        binding.otherUserProfilePostRecyclerView.layoutManager = LinearLayoutManager(requireContext())



        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED){
                viewModel.uiState.collect { state ->
                    when (val result = state.otherPostsResultState){
                        OtherPostsResultState.Initial -> {

                        }
                        OtherPostsResultState.IsLoading -> {
                            binding.otherUserProfilePostProgressBar.visibility = View.VISIBLE
                            binding.otherUserProfilePostRecyclerView.visibility = View.GONE
                            binding.otherUserProfilePostTextView.visibility = View.GONE

                        }
                        is OtherPostsResultState.Success -> {
                            binding.otherUserProfilePostProgressBar.visibility = View.GONE
                            if (result.otherUserPost.isEmpty()){
                               binding.otherUserProfilePostTextView.text = getString(R.string.No_Post_Yet)
                                binding.otherUserProfilePostRecyclerView.visibility = View.GONE

                            }else {

                                binding.otherUserProfilePostTextView.visibility = View.GONE
                                binding.otherUserProfilePostRecyclerView.visibility = View.VISIBLE
                                adapter.submitList(result.otherUserPost)
                            }

                        }
                        is OtherPostsResultState.Error -> {
                            binding.otherUserProfilePostProgressBar.visibility = View.GONE
                            binding.otherUserProfilePostRecyclerView.visibility = View.GONE
                            binding.otherUserProfilePostTextView.visibility = View.VISIBLE
                            binding.otherUserProfilePostTextView.text = result.errorMessage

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