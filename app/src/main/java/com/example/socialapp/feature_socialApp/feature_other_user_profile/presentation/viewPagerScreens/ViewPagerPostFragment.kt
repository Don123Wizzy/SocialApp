package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.viewPagerScreens

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.SimpleItemAnimator
import com.example.socialapp.R
import com.example.socialapp.adapters.ColouredSpace
import com.example.socialapp.adapters.HomeFragmentAdapter
import com.example.socialapp.data.Post
import com.example.socialapp.databinding.FragmentViewPagerPostBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation.CommentBottomSheetScreen
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.events.ViewPagerPostEvents
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.OtherPostsResultState
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportType
import com.example.socialapp.feature_socialApp.feature_report.presentation.ReportUserSheet
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ViewPagerPostFragment : Fragment() {
    private var _binding: FragmentViewPagerPostBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ViewPagerPostViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentViewPagerPostBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val otherUserId = arguments?.getString(NavigationArgs.OTHER_USER_ID) ?: return
        viewModel.getPosts(otherUserId)

        // The same post row and adapter as the Home feed: same images, counts and buttons
        val adapter = HomeFragmentAdapter(
            onLikeClick = { post -> viewModel.onEvents(ViewPagerPostEvents.LikeButton(post)) },
            onCommentClick = { post -> openComments(post) },
            onShareClick = { post -> sharePost(post) },
            onProfileClick = { },          // you are already on this person's profile
            onMoreClick = { post, anchor -> showPostMenu(post, anchor) },     // edit and delete are only for your own posts
            onReadMoreClick = { },
            onFollowClick = { },
            showFollowButton = false
        )

        adapter.currentUserId = viewModel.currentUserId

        binding.otherUserProfilePostRecyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = adapter
            addItemDecoration(
                ColouredSpace(space = resources.getDimensionPixelSize(R.dimen.recycler_spacing))
            )
            // A like shouldn't make the whole row fade out and back in
            (itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        showPosts(state.otherPostsResultState, adapter)
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        if (event is ViewPagerPostEvents.LikeFailed) {
                            Toast.makeText(
                                requireContext(),
                                "Couldn't update like. Please try again.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }
    }

    private fun showPostMenu(post: Post, anchor: View) {
        val userId = post.userId ?: return
        PopupMenu(requireContext(), anchor).apply {
            menu.add(R.string.user_report)
            setOnMenuItemClickListener {
                ReportUserSheet.newInstance(
                    type = ReportType.POST,
                    userId = userId,
                    userName = post.name,
                    postId = post.documentId
                ).show(parentFragmentManager, ReportUserSheet.TAG)
                true
            }
            show()
        }
    }

    private fun showPosts(result: OtherPostsResultState, adapter: HomeFragmentAdapter) {
        binding.otherUserProfilePostProgressBar.isVisible = result is OtherPostsResultState.IsLoading

        when (result) {
            OtherPostsResultState.Initial -> Unit

            OtherPostsResultState.IsLoading -> {
                binding.otherUserProfilePostRecyclerView.isVisible = false
                binding.otherUserProfilePostTextView.isVisible = false
            }

            is OtherPostsResultState.Success -> {
                if (result.otherUserPost.isEmpty()) {
                    binding.otherUserProfilePostRecyclerView.isVisible = false
                    binding.otherUserProfilePostTextView.text = getString(R.string.No_Post_Yet)
                    binding.otherUserProfilePostTextView.isVisible = true
                } else {
                    binding.otherUserProfilePostTextView.isVisible = false
                    binding.otherUserProfilePostRecyclerView.isVisible = true
                    adapter.submitList(result.otherUserPost)
                }
            }

            is OtherPostsResultState.Error -> {
                binding.otherUserProfilePostRecyclerView.isVisible = false
                binding.otherUserProfilePostTextView.text = result.errorMessage
                binding.otherUserProfilePostTextView.isVisible = true
            }
        }
    }

    private fun openComments(post: Post) {
        CommentBottomSheetScreen().apply {
            arguments = bundleOf(NavigationArgs.DOCUMENT_ID to post.documentId)
        }.show(parentFragmentManager, "CommentBottomSheet")
    }

    private fun sharePost(post: Post) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "https://don-wizzy-social-app.web.app/post/${post.documentId}")
        }
        startActivity(Intent.createChooser(intent, "Share post"))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}