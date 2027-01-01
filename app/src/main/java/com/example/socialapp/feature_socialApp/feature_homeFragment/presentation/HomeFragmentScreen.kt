package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.adapters.ColouredSpace
import com.example.socialapp.adapters.HomeFragmentAdapter
import com.example.socialapp.data.Post
import com.example.socialapp.databinding.DialogEditCommentBinding
import com.example.socialapp.databinding.FragmentHomeBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation.CommentBottomSheetScreen
import com.example.socialapp.feature_socialApp.feature_createPost.presentation.CreatePostScreen
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.GetPostFromLinkError
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.PostFailure
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model.PostRules
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state.LoadPostFromLinkCallState
import com.example.socialapp.feature_socialApp.feature_notification.presentation.NotificationScreen
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.OtherUserProfileScreen
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportType
import com.example.socialapp.feature_socialApp.feature_report.presentation.ReportUserSheet
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HomeFragmentScreen : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeFragmentViewModel by viewModels()
    private lateinit var homeFragmentAdapter: HomeFragmentAdapter

    private lateinit var feedFooterAdapter: FeedFooterAdapter
    private var isBottomNavVisible = true

    private lateinit var layoutManager: LinearLayoutManager
    private lateinit var postIdToScroll: String

    private var commentsToOpenForPostId: String? = null

    // Comment to highlight once the sheet opens (null = none)
    private var commentToHighlightId: String? = null

    // Opens the comment sheet for a post, optionally telling it which comment to highlight
    private fun showCommentSheet(postId: String, commentId: String?) {
        val sheet = CommentBottomSheetScreen()
        sheet.arguments = bundleOf(
            NavigationArgs.DOCUMENT_ID to postId,
            NavigationArgs.COMMENT_ID to commentId
        )
        sheet.show(parentFragmentManager, "CommentBottomSheet")
    }


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return _binding!!.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (requireActivity() as AppCompatActivity).supportActionBar?.hide()


        val postIdFromLinkCall = arguments?.getString("postId")

        if (postIdFromLinkCall != null) {

            if (arguments?.getBoolean("openComments") == true) {
                // Post whose comment sheet should open once that post has loaded (null = nothing pending)
                commentsToOpenForPostId = postIdFromLinkCall
                // Consume the flag so it can't reopen when the view is recreated
                arguments?.putBoolean("openComments", false)

                commentToHighlightId = arguments?.getString("commentId")
                arguments?.putString("commentId", null)
            }

            if (viewModel.uiState.value.posts.any { it.documentId == postIdFromLinkCall }) {

                viewModel.onEvents(
                    HomeFragmentEvents.GetPostFromLinkCall(postIdFromLinkCall)
                )

            } else {
                viewModel.checkAndGetPostFromLinkCallFromNextPaginatedState(
                    postIdFromLinkCall
                )
            }
        }

        homeFragmentAdapter = HomeFragmentAdapter(
            onLikeClick = { post ->
                viewModel.onEvents(HomeFragmentEvents.LikeButton(post))
            },
            onCommentClick = { post ->
                viewModel.onEvents(HomeFragmentEvents.OpenCommentBottomSheet(post))
            },
            onProfileClick = {
                viewModel.onEvents(HomeFragmentEvents.ProfileButton(it.userId))
            },
            // The adapter passes the clicked Post and the View (three-dot icon)
            // that was clicked. The Post identifies which item was selected,
            // while the anchorView is used to position the PopupMenu beside that icon.
            onMoreClick = { post, anchorView ->
                showPopUpMenu(post, anchorView)
            },
            onShareClick = { post ->
                sharePost(post)
            },
            onReadMoreClick = {
                viewModel.onEvents(HomeFragmentEvents.ReadMoreReadLess(it.userId))
            },

            onFollowClick = { post ->
                if (post.isFollowing) {
                    viewModel.onEvents(HomeFragmentEvents.UnFollowButton(post.userId!!))
                } else {
                    viewModel.onEvents(HomeFragmentEvents.FollowButton(post.userId!!))
                }

            }
        )

        layoutManager = LinearLayoutManager(requireContext())

        binding.rvRecyclerView.layoutManager = layoutManager
        feedFooterAdapter = FeedFooterAdapter { viewModel.onEvents(HomeFragmentEvents.RefreshFeed) }
        // Joins the two: all the posts first, then the footer
        binding.rvRecyclerView.adapter = ConcatAdapter(homeFragmentAdapter, feedFooterAdapter)
        setUpPullToRefresh()
        // Home feed adapter spacing initialization
        val decoration =
            ColouredSpace(space = resources.getDimensionPixelSize(R.dimen.recycler_spacing))
        binding.rvRecyclerView.addItemDecoration(decoration)

        // A live count change shouldn't make the whole row fade out and back in
        (binding.rvRecyclerView.itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations =
            false

        setupBottomNavScrollListener()
        setUpNextPaginationPageListener()

        binding.btnFAB.setOnClickListener {
            viewModel.onEvents(HomeFragmentEvents.FloatingActionButton)
        }

        binding.btnCreateFirstPost.setOnClickListener { viewModel.onEvents(HomeFragmentEvents.FloatingActionButton) }

        binding.notificationBellContainer.setOnClickListener {
            startActivity(Intent(requireActivity(), NotificationScreen::class.java))
        }


        binding.ivHeaderProfile.setOnClickListener { openMyProfile() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.currentUserProfile.collect { profile ->
                        binding.tvHeaderTitle.text = profile.name.orEmpty()
                        homeFragmentAdapter.currentUserId = profile.userId
                        Glide.with(binding.root)
                            .load(profile.imageUrl)
                            .placeholder(R.drawable.ic_profile_icon)
                            .error(R.drawable.ic_profile_icon)
                            .circleCrop()
                            .into(binding.ivHeaderProfile)
                    }
                }
                launch {
                    viewModel.event.collect { homeFragmentEvents ->
                        when (homeFragmentEvents) {
                            is HomeFragmentEvents.FloatingActionButton -> {
                                val intent =
                                    Intent(requireActivity(), CreatePostScreen::class.java)
                                startActivity(intent)
                            }

                            is HomeFragmentEvents.ProfileButton -> openProfile(homeFragmentEvents.userId)

                            is HomeFragmentEvents.OpenCommentBottomSheet -> {
                                val commentBottomSheetScreen = CommentBottomSheetScreen()
                                //argument property is used to carry information that is used to start a fragment
                                // bundleOf() and Bundle is analogous to mutableListOf() and MutableList(My example😂)
                                // bundleOf() and mutableListOf() are factory function that is used to create and returns an objet
                                commentBottomSheetScreen.arguments =
                                    bundleOf(NavigationArgs.DOCUMENT_ID to homeFragmentEvents.post.documentId)
                                commentBottomSheetScreen.show(
                                    parentFragmentManager,
                                    "CommentBottomSheet"
                                )
                            }

                            is HomeFragmentEvents.OneTimeEvents.LikeError -> {
                                Toast.makeText(
                                    requireContext(), homeFragmentEvents.errorMessage,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            is HomeFragmentEvents.OneTimeEvents.PostActionFailed -> {
                                val message = when (homeFragmentEvents.failure) {
                                    PostFailure.NotAllowed -> R.string.post_error_not_allowed
                                    PostFailure.PostUnavailable -> R.string.post_error_unavailable
                                    PostFailure.EditQueued -> R.string.post_error_edit_queued
                                    PostFailure.EmptyText, PostFailure.TooLong -> R.string.post_error_text
                                    PostFailure.NetworkIssue -> R.string.post_error_network
                                    else -> R.string.post_error_generic
                                }
                                Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                            }

                            is HomeFragmentEvents.OneTimeEvents.FeedRefreshed -> {
                                // Go to the top once the new list is really on screen
                                homeFragmentAdapter.submitList(viewModel.uiState.value.posts) {
                                    _binding?.rvRecyclerView?.scrollToPosition(0)
                                }
                                (activity as? BottomNavController)?.showBottomNav()
                                isBottomNavVisible = true

                                val count = homeFragmentEvents.newPosts
                                showFeedMessage(
                                    when {
                                        count == 0 -> getString(R.string.feed_up_to_date)
                                        count >= 10 -> getString(R.string.feed_many_new_posts)
                                        else -> resources.getQuantityString(
                                            R.plurals.feed_new_posts,
                                            count,
                                            count
                                        )
                                    }
                                )
                            }

                            is HomeFragmentEvents.OneTimeEvents.RefreshFailed ->
                                showFeedMessage(getString(R.string.feed_refresh_failed))

                            else -> {}
                        }


                    }
                }
                launch {
                    viewModel.uiState.collect { homeFragmentState ->
                        if (homeFragmentState.isInitialLoading) {
                            binding.progressBarInitial.visibility = View.VISIBLE
                            binding.rvRecyclerView.visibility = View.GONE
                            binding.btnFAB.visibility = View.GONE
                            binding.progressBarPagination.visibility = View.GONE
                        } else {
                            binding.progressBarInitial.visibility = View.GONE
                            binding.rvRecyclerView.visibility = View.VISIBLE
                            binding.btnFAB.visibility = View.VISIBLE
                            homeFragmentAdapter.submitList(homeFragmentState.posts)
                        }

                        binding.progressBarPagination.isVisible = homeFragmentState.isLoadingMore

                        val result = homeFragmentState.loadPostFromLinkCallState
                        when (result) {
                            LoadPostFromLinkCallState.Initial -> {}
                            LoadPostFromLinkCallState.IsLoading -> {
                                binding.rvRecyclerView.visibility = View.GONE
                                binding.btnFAB.visibility = View.GONE
                                binding.progressBarPagination.visibility = View.GONE
                                binding.progressBarInitial.visibility = View.VISIBLE
                                binding.layoutPostUnavailable.visibility = View.GONE
                                binding.layoutLoadError.visibility = View.GONE
                                binding.layoutUnknownError.visibility = View.GONE

                            }

                            is LoadPostFromLinkCallState.Success -> {
                                binding.rvRecyclerView.visibility = View.VISIBLE
                                binding.btnFAB.visibility = View.GONE
                                binding.progressBarPagination.visibility = View.GONE
                                binding.progressBarInitial.visibility = View.GONE
                                binding.layoutPostUnavailable.visibility = View.GONE
                                binding.layoutLoadError.visibility = View.GONE
                                binding.layoutUnknownError.visibility = View.GONE

                                postIdToScroll = result.postId

                                if (commentsToOpenForPostId == result.postId) {
                                    commentsToOpenForPostId = null
                                    showCommentSheet(
                                        result.postId,
                                        commentToHighlightId
                                    )   // now passes the comment id
                                    commentToHighlightId =
                                        null                             // use it only once
                                }


                                homeFragmentAdapter.submitList(homeFragmentState.posts) {
                                    val position =
                                        homeFragmentState.posts.indexOfFirst { it.documentId == postIdToScroll }

                                    if (position != -1) {
                                        binding.rvRecyclerView.scrollToPosition(position)
                                    }
                                }

                            }

                            is LoadPostFromLinkCallState.Error -> {
                                when (result.error) {
                                    GetPostFromLinkError.PostNotAvailable -> {
                                        binding.rvRecyclerView.visibility = View.GONE
                                        binding.btnFAB.visibility = View.GONE
                                        binding.progressBarPagination.visibility = View.GONE
                                        binding.progressBarInitial.visibility = View.GONE
                                        binding.layoutPostUnavailable.visibility = View.VISIBLE
                                        binding.layoutLoadError.visibility = View.GONE

                                    }

                                    GetPostFromLinkError.NetworkIssue -> {
                                        binding.rvRecyclerView.visibility = View.GONE
                                        binding.btnFAB.visibility = View.GONE
                                        binding.progressBarPagination.visibility = View.GONE
                                        binding.progressBarInitial.visibility = View.GONE
                                        binding.layoutPostUnavailable.visibility = View.GONE
                                        binding.layoutLoadError.visibility = View.VISIBLE
                                    }


                                    GetPostFromLinkError.Unknown -> {
                                        binding.rvRecyclerView.visibility = View.GONE
                                        binding.btnFAB.visibility = View.GONE
                                        binding.progressBarPagination.visibility = View.GONE
                                        binding.progressBarInitial.visibility = View.GONE
                                        binding.layoutPostUnavailable.visibility = View.GONE
                                        binding.layoutLoadError.visibility = View.GONE
                                        binding.layoutUnknownError.visibility = View.VISIBLE

                                    }
                                }
                            }
                        }


                        // I exposed the followButtonState to the HomeFragment adapter lass
                        //understand the fragment screen could not display it as it contains only a recycler view
                        // The adapter is what displays the view
                        // so i have to expose the state to the adapter lass
                        homeFragmentAdapter.followButtonState = homeFragmentState.followButtonState
                        homeFragmentAdapter.likeButtonState = homeFragmentState.likeButtonState
                        showDeletingDialog(homeFragmentState.isDeletingPost)

                        // The very first user, or a feed whose last post was just deleted
                        binding.layoutEmptyFeed.isVisible = !homeFragmentState.isInitialLoading
                                && homeFragmentState.posts.isEmpty()
                                && homeFragmentState.loadPostFromLinkCallState == LoadPostFromLinkCallState.Initial


                        binding.swipeRefresh.isRefreshing = homeFragmentState.isRefreshing
                        // No pulling while the first load or an error screen is showing
                        binding.swipeRefresh.isEnabled = binding.rvRecyclerView.isVisible

                        feedFooterAdapter.update(
                            show = !homeFragmentState.hasMorePosts && homeFragmentState.posts.isNotEmpty(),
                            checking = homeFragmentState.isRefreshing
                        )

                    }
                }

                launch {
                    viewModel.unreadNotificationCount.collect { count ->
                        binding.notificationBadge.isVisible = count > 0
                        binding.notificationBadge.text = if (count > 99) "99+" else count.toString()
                    }
                }
                launch { viewModel.observeLiveUpdates() }

            }
        }
    }

    // Tapping the picture or name on a post: always the other user profile screen
    private fun openProfile(userId: String?) {
        if (userId == null) return

        startActivity(
            Intent(requireContext(), OtherUserProfileScreen::class.java)
                .putExtra(NavigationArgs.OTHER_USER_ID, userId)
        )
    }

    // Same navigation as tapping the Profile tab
    private fun openMyProfile() {
        findNavController().navigate(R.id.ProfileFragment, null, navOptions {
            popUpTo(R.id.HomeFragment) { inclusive = false }
            launchSingleTop = true
        })
    }

    private fun showPopUpMenu(post: Post, anchorView: View) {
        val isMine = post.userId == viewModel.currentUserProfile.value.userId
        PopupMenu(requireContext(), anchorView).apply {
            inflate(if (isMine) R.menu.pop_menu else R.menu.menu_other_user_actions)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.menu_edit -> {
                        showEditPostDialog(post); true
                    }

                    R.id.menu_delete -> {
                        showDeletePostDialog(post); true
                    }

                    R.id.menu_report -> {
                        reportPost(post); true
                    }

                    R.id.menu_block -> {
                        confirmBlock(post); true
                    }

                    else -> false
                }
            }
            show()
        }
    }

    private fun reportPost(post: Post) {
        val userId = post.userId ?: return
        ReportUserSheet.newInstance(
            type = ReportType.POST,
            userId = userId,
            userName = post.name,
            postId = post.documentId
        ).show(parentFragmentManager, ReportUserSheet.TAG)
    }

    private fun confirmBlock(post: Post) {
        val userId = post.userId ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.block_title, post.name))
            .setMessage(R.string.block_message)
            .setPositiveButton(R.string.block_user) { _, _ ->
                viewModel.onEvents(HomeFragmentEvents.BlockUser(userId))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // The text only. The images stay as they are. Uses the same box as the comment editor.
    private fun showEditPostDialog(post: Post) {
        val original = PostRules.normalize(post.content)
        val form = DialogEditCommentBinding.inflate(layoutInflater)
        form.tilEditComment.counterMaxLength = PostRules.MAX_LENGTH
        form.etEditComment.setText(original)
        form.etEditComment.setSelection(original.length)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.post_edit_title)
            .setView(form.root)
            .setPositiveButton(
                R.string.post_save,
                null
            )    // the real click is set below, so we control when it closes
            .setNegativeButton(android.R.string.cancel, null)
            .create()

        dialog.setOnShowListener {
            val save = dialog.getButton(AlertDialog.BUTTON_POSITIVE)

            // Save works only for a real change: not empty, not too long, not the same text
            fun refresh() {
                val text = PostRules.normalize(form.etEditComment.text.toString())
                save.isEnabled =
                    text.isNotEmpty() && text.length <= PostRules.MAX_LENGTH && text != original
            }
            refresh()
            form.etEditComment.addTextChangedListener { refresh() }

            save.setOnClickListener {
                viewModel.onEvents(
                    HomeFragmentEvents.EditPostSubmitted(
                        post.documentId,
                        form.etEditComment.text.toString()
                    )
                )
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showDeletePostDialog(post: Post) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.post_delete_title)
            .setMessage(R.string.post_delete_message)
            .setPositiveButton(R.string.post_delete) { _, _ ->
                viewModel.onEvents(HomeFragmentEvents.DeletePostConfirmed(post.documentId))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // A delete can take a few seconds on a big post: show progress, and block taps meanwhile
    private var deletingDialog: AlertDialog? = null

    private fun showDeletingDialog(show: Boolean) {
        if (show && deletingDialog == null) {
            deletingDialog = MaterialAlertDialogBuilder(requireContext())
                .setView(R.layout.dialog_deleting_post)
                .setCancelable(false)
                .show()
        } else if (!show) {
            deletingDialog?.dismiss()
            deletingDialog = null
        }
    }

    interface BottomNavController {
        fun hideBottomNav()
        fun showBottomNav()
    }

    private fun setUpPullToRefresh() {
        binding.swipeRefresh.apply {
            // The header covers the top of the list, so the spinner has to come out from under it
            val header = binding.homeHeader.layoutParams.height
            val pullDistance = (64 * resources.displayMetrics.density).toInt()
            setProgressViewOffset(false, header - progressCircleDiameter, header + pullDistance)

            setColorSchemeColors(
                MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary)
            )
            setProgressBackgroundColorSchemeColor(
                MaterialColors.getColor(
                    this,
                    com.google.android.material.R.attr.colorSurfaceContainerHigh
                )
            )
            setOnRefreshListener { viewModel.onEvents(HomeFragmentEvents.RefreshFeed) }
        }
    }

    private fun showFeedMessage(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).apply {
            if (binding.btnFAB.isVisible) setAnchorView(binding.btnFAB)   // sits above the + button
        }.show()
    }

    private fun setupBottomNavScrollListener() {
        binding.rvRecyclerView.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {


                override fun onScrolled(
                    recyclerView: RecyclerView,
                    dx: Int,
                    dy: Int
                ) {
                    super.onScrolled(recyclerView, dx, dy)

                    val controller = activity as? BottomNavController ?: return

                    if (dy > 0 && isBottomNavVisible) {
                        controller.hideBottomNav()
                        isBottomNavVisible = false
                    }

                    if (dy < 0 && !isBottomNavVisible) {
                        controller.showBottomNav()
                        isBottomNavVisible = true
                    }

                }
            }
        )
    }

    private fun setUpNextPaginationPageListener() {
        binding.rvRecyclerView.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    super.onScrolled(recyclerView, dx, dy)

                    val lastVisibleItemPosition = layoutManager.findLastVisibleItemPosition()

                    // how many items are in the list you gave to the adapter(adapter.submitList()) that is the itemCount
                    val totalItemCount = layoutManager.itemCount

                    val isNearBottom =
                        lastVisibleItemPosition >= totalItemCount - 2

                    //By default, or when the user enters the app
                    // isLoadingMore is set false
                    // !viewModel.uiState.value.isLoadingMore is true

                    if (isNearBottom && !viewModel.uiState.value.isLoadingMore
                        && viewModel.uiState.value.hasMorePosts
                    ) {
                        viewModel.getNextPaginatedPosts()
                    }

                }
            }
        )
    }

    // Handling sharing post
    private fun sharePost(post: Post) {
        val postId = post.documentId
        val intent = Intent(Intent.ACTION_SEND) // i am telling android i want to make an ation
        intent.type = "text/plain" // This is the type of data i am sending. (It is actually a URL)
        intent.putExtra(
            Intent.EXTRA_TEXT,
            "https://don-wizzy-social-app.web.app/post/$postId"
        ) // attaching the data i want to send
        startActivity(Intent.createChooser(intent, "Share post"))
    }


    override fun onDestroyView() {
        super.onDestroyView()
        showDeletingDialog(false)   // never leave a dialog attached to a destroyed screen
        _binding = null
    }


}