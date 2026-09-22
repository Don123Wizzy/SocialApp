package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.socialapp.R
import com.example.socialapp.adapters.ColouredSpace
import com.example.socialapp.adapters.HomeFragmentAdapter
import com.example.socialapp.data.Post
import com.example.socialapp.databinding.FragmentHomeBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation.CommentBottomSheetScreen
import com.example.socialapp.feature_socialApp.feature_createPost.presentation.CreatePostScreen
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.GetPostFromLinkError
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state.LoadPostFromLinkCallState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HomeFragmentScreen : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeFragmentViewModel by viewModels()

    private lateinit var homeFragmentAdapter: HomeFragmentAdapter
    private var isBottomNavVisible = true

    private lateinit var layoutManager : LinearLayoutManager
    private lateinit var postIdToScroll : String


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
        binding.rvRecyclerView.adapter = homeFragmentAdapter
        // Home feed adapter spacing initialization
        val decoration =
            ColouredSpace(space = resources.getDimensionPixelSize(R.dimen.recycler_spacing))
        binding.rvRecyclerView.addItemDecoration(decoration)

        setupBottomNavScrollListener()
        setUpNextPaginationPageListener()

        binding.btnFAB.setOnClickListener {
            viewModel.onEvents(HomeFragmentEvents.FloatingActionButton)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.event.collect { homeFragmentEvents ->
                        when (homeFragmentEvents) {
                            is HomeFragmentEvents.FloatingActionButton -> {
                                val intent =
                                    Intent(requireActivity(), CreatePostScreen::class.java)
                                startActivity(intent)
                            }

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
                                Toast.makeText(requireContext(),homeFragmentEvents.errorMessage,
                                    Toast.LENGTH_SHORT).show()
                            }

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
                        when(result){
                            LoadPostFromLinkCallState.Initial ->{}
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


                                homeFragmentAdapter.submitList(homeFragmentState.posts) {
                                    val position = homeFragmentState.posts.indexOfFirst { it.documentId == postIdToScroll }

                                    if (position != -1) {
                                        binding.rvRecyclerView.scrollToPosition(position)
                                    }
                                }

                            }
                            is LoadPostFromLinkCallState.Error -> {
                               when(result.error){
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

                    }
                }

            }
        }
    }

    private fun showPopUpMenu(post: Post, anchorView: View) {
        val popOutMenu = PopupMenu(
            requireContext(),
            anchorView
        )
        popOutMenu.inflate(R.menu.pop_menu)

        popOutMenu.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.menu_edit -> {
                    viewModel.onEvents(
                        HomeFragmentEvents.EditButton(post)
                    )
                    true
                }

                R.id.menu_delete -> {
                    viewModel.onEvents(
                        HomeFragmentEvents.DeleteButton(post)
                    )
                    true
                }

                else -> false
            }
        }
        popOutMenu.show()
    }

    interface BottomNavController {
        fun hideBottomNav()
        fun showBottomNav()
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

    private fun setUpNextPaginationPageListener (){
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
                        && viewModel.uiState.value.hasMorePosts){
                        viewModel.getNextPaginatedPosts()
                    }

                }
            }
        )
    }

    // Handling sharing post
    private fun sharePost (post : Post){
        val postId = post.documentId
        val intent = Intent (Intent.ACTION_SEND) // i am telling android i want to make an ation
        intent.type = "text/plain" // This is the type of data i am sending. (It is actually a URL)
        intent.putExtra(Intent.EXTRA_TEXT,"https://don-wizzy-social-app.web.app/post/$postId") // attaching the data i want to send
        startActivity(Intent.createChooser(intent, "Share post"))
    }



    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }


}