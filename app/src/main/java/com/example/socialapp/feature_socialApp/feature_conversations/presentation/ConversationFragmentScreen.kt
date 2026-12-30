package com.example.socialapp.feature_socialApp.feature_conversations.presentation

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.socialapp.R
import com.example.socialapp.databinding.FragmentConversationBinding
import com.example.socialapp.feature_socialApp.feature_communication.presentation.ChatActivity
import com.example.socialapp.feature_socialApp.feature_conversations.domain.error.ConversationError
import com.example.socialapp.feature_socialApp.feature_discover_users.presentation.DiscoveryScreen
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.HomeFragmentScreen
import com.example.socialapp.feature_socialApp.feature_login.presentation.LoginScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ConversationFragmentScreen : Fragment() {

    private val viewModel : ConversationViewModel by activityViewModels() //A shared viewModel
    private var _binding : FragmentConversationBinding? = null
    val binding get() = _binding!!

    private var isBottomNavVisible = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentConversationBinding.inflate(inflater, container,false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupBottomNavScrollListener()
        val conversationAdapter = ConversationAdapter(
            onClickConversationItem = { conversation ->
                viewModel.clearUnreadCount(conversation.conversationId)
                viewModel.onEvents(ConversationEvents.NavigateToChatActivity(conversation))

            }
        )

        binding.rvConversation.adapter = conversationAdapter
        binding.rvConversation.layoutManager = LinearLayoutManager(requireContext())

        binding.errorActionButton.setOnClickListener {
            when (viewModel.uiState.value.conversationError) {
                ConversationError.NetworkIssue,
                ConversationError.Unknown -> {
                    viewModel.retry()
                }

                ConversationError.UnidentifiedUser -> {
                    viewModel.onEvents(ConversationEvents.NavigateToLogin)
                }

                ConversationError.None -> Unit
            }
        }
        binding.btnDiscoverPeople.setOnClickListener {
            viewModel.onEvents(ConversationEvents.NavigateToDiscoverScreen)
        }






        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED){
                launch {
                    viewModel.uiState.collect { state ->
                        when {
                            state.isLoading -> {
                                binding.layoutLoading.visibility = View.VISIBLE
                                binding.layoutEmptyState.visibility = View.GONE
                                binding.rvConversation.visibility = View.GONE
                                binding.errorLayout.visibility = View.GONE
                            }

                            state.conversations.isEmpty() -> {
                                binding.layoutLoading.visibility = View.GONE
                                binding.layoutEmptyState.visibility = View.VISIBLE
                                binding.rvConversation.visibility = View.GONE
                                binding.errorLayout.visibility = View.GONE
                            }

                            state.conversationError == ConversationError.NetworkIssue -> {
                                binding.layoutLoading.visibility = View.GONE
                                binding.layoutEmptyState.visibility = View.GONE
                                binding.rvConversation.visibility = View.GONE
                                binding.errorLayout.visibility = View.VISIBLE
                                binding.errorTitleTextView.setText(R.string.error_network_title)
                                binding.errorMessageTextView.setText(R.string.error_network_message_conversation)
                                binding.errorActionButton.setText(R.string.error_try_again)
                            }

                            state.conversationError == ConversationError.Unknown -> {
                                binding.layoutLoading.visibility = View.GONE
                                binding.layoutEmptyState.visibility = View.GONE
                                binding.rvConversation.visibility = View.GONE
                                binding.errorLayout.visibility = View.VISIBLE
                                binding.errorTitleTextView.setText(R.string.error_unknown_title)
                                binding.errorMessageTextView.setText(R.string.error_unknown_message)
                                binding.errorActionButton.setText(R.string.error_try_again)

                            }

                            state.conversationError == ConversationError.UnidentifiedUser -> {
                                binding.layoutLoading.visibility = View.GONE
                                binding.layoutEmptyState.visibility = View.GONE
                                binding.rvConversation.visibility = View.GONE
                                binding.errorLayout.visibility = View.VISIBLE
                                binding.errorTitleTextView.setText(R.string.error_user_not_found_title)
                                binding.errorMessageTextView.setText(R.string.error_user_not_found_message)
                                binding.errorActionButton.setText(R.string.error_back_to_login)
                            }



                            else -> {
                                binding.layoutLoading.visibility = View.GONE
                                binding.layoutEmptyState.visibility = View.GONE
                                binding.rvConversation.visibility = View.VISIBLE
                                conversationAdapter.submitList(state.conversations)
                            }
                        }
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        when (event){
                            ConversationEvents.NavigateToLogin -> {
                                val intent = Intent(requireContext(), LoginScreen::class.java)
                                startActivity(intent)
                                requireActivity().finishAffinity()

                            }
                            ConversationEvents.NavigateToDiscoverScreen -> {
                                val intent = Intent(requireContext(), DiscoveryScreen:: class.java)
                                startActivity(intent)
                                requireActivity().finishAffinity()
                            }

                            is ConversationEvents.NavigateToChatActivity -> {
                                val intent = Intent(requireContext(), ChatActivity:: class.java)
                                intent.putExtra(  "conversationId", event.conversation.conversationId )
                                intent.putExtra("otherUserId", event.conversation.otherUserId)
                                intent.putExtra("otherUserName", event.conversation.userName)
                                intent.putExtra("otherUserImage", event.conversation.imagePicUrl)
                                startActivity(intent)


                            }
                        }
                    }
                }
            }
        }
    }

    private fun setupBottomNavScrollListener() {
        binding.rvConversation.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    super.onScrolled(recyclerView, dx, dy)

                    val controller = activity as? HomeFragmentScreen.BottomNavController ?: return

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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}