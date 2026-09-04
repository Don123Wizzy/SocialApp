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
import com.example.socialapp.databinding.FragmentViewPagerCommentBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.OtherCommentResultState
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.viewPagerAdapters.ViewPagerCommentAdapter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ViewPagerCommentFragment : Fragment() {
    private var _binding: FragmentViewPagerCommentBinding? = null
    val binding get() = _binding!!

    private val viewModel: ViewPagerCommentViewModel by viewModels()


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentViewPagerCommentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val otherUserId = arguments?.getString(NavigationArgs.OTHER_USER_ID) ?: return

        viewModel.getComment(otherUserId)

        val adapter = ViewPagerCommentAdapter()
        binding.otherUserProfileCommentRecyclerView.adapter = adapter
        binding.otherUserProfileCommentRecyclerView.layoutManager =
            LinearLayoutManager(requireContext())

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->

                        when (val result = state.otherCommentResultState) {
                            OtherCommentResultState.Initial -> {

                            }

                            OtherCommentResultState.IsLoading -> {
                                binding.otherUserProfileCommentProgressBar.visibility = View.VISIBLE
                                binding.otherUserProfileCommentRecyclerView.visibility =
                                    View.GONE
                                binding.otherUserProfileCommentTextView.visibility = View.GONE
                            }

                            is OtherCommentResultState.Success -> {
                                binding.otherUserProfileCommentProgressBar.visibility =
                                    View.GONE

                                if (result.otherUserComments.isEmpty()) {
                                    binding.otherUserProfileCommentTextView.visibility = View.VISIBLE
                                    binding.otherUserProfileCommentTextView.text =
                                        getString(com.example.socialapp.R.string.No_Comment_Yet)
                                    binding.otherUserProfileCommentRecyclerView.visibility =
                                        View.GONE

                                } else {

                                    binding.otherUserProfileCommentTextView.visibility = View.GONE
                                    binding.otherUserProfileCommentRecyclerView.visibility =
                                        View.VISIBLE
                                    adapter.submitList(result.otherUserComments)
                                }
                            }

                            is OtherCommentResultState.Error -> {
                                binding.otherUserProfileCommentProgressBar.visibility = View.GONE
                                binding.otherUserProfileCommentRecyclerView.visibility = View.GONE

                                binding.otherUserProfileCommentTextView.visibility = View.VISIBLE
                                binding.otherUserProfileCommentTextView.text = result.message


                            }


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