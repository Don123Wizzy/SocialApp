package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.socialapp.adapters.CommentFeedAdapter
import com.example.socialapp.databinding.BottomSheetCommentFragmentBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlin.getValue

@AndroidEntryPoint
class CommentBottomSheetScreen : BottomSheetDialogFragment() {
    private var _binding: BottomSheetCommentFragmentBinding? = null
    private val binding get() = _binding!!
    private val viewModel : CommentBottomSheetViewModel by viewModels()

    private lateinit var documentId : String

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = BottomSheetCommentFragmentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val commentFeedAdapter = CommentFeedAdapter()
        binding.rcCommentsRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.rcCommentsRecyclerView.adapter = commentFeedAdapter

        documentId = arguments?.getString(NavigationArgs.DOCUMENT_ID) ?: error("DocumentId is required")

        binding.btnSendComment.setOnClickListener {

            viewModel.onEvent(CommentBottomSheetEvents.SendComment(documentId))
        }

        binding.etUserComment.addTextChangedListener{ commentText ->
            viewModel.onEvent(CommentBottomSheetEvents.MakeComment(commentText.toString()))
        }

        viewModel.onEvent(
            CommentBottomSheetEvents.LoadComment(documentId)
        )





        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        if (binding.etUserComment.text.toString() != state.commentText){
                            binding.etUserComment.setText(state.commentText)
                        }
                        binding.btnSendComment.isEnabled = state.commentText.isNotEmpty()
                    }

                }
                launch {
                    viewModel.uiState.collect {
                        commentFeedAdapter.submitList(it.commentForFeed)
                    }
                }
            }

        }








    }

    override fun onStart() {
        super.onStart()
        val bottomSheetDialog = dialog as? BottomSheetDialog ?: return

        val bottomSheet = bottomSheetDialog.findViewById<View>(
            com.google.android.material.R.id.design_bottom_sheet
        ) ?: return // This is the actual view that slides up from bottom

        val params = bottomSheet.layoutParams
        params.height = (resources.displayMetrics.heightPixels * 0.9).toInt()
        bottomSheet.layoutParams = params

        bottomSheetDialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null

    }
}