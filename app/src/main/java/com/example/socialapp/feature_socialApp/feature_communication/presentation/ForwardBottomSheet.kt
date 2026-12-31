package com.example.socialapp.feature_socialApp.feature_communication.presentation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.socialapp.databinding.BottomSheetForwardBinding
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

// Keep your own `package ...` line at the top, plus the imports Alt+Enter offers.
// viewModels is androidx.fragment.app.viewModels (NOT androidx.activity.viewModels)

/** "Forward to...": people you already chat with, a checkbox each, and a Send button. */
@AndroidEntryPoint
class ForwardBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetForwardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ForwardViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetForwardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Fixed height, so the Send button is always visible under the list.
        view.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (resources.displayMetrics.heightPixels * 0.65).toInt()
        )
        val targetAdapter = ForwardTargetAdapter(onTargetClicked = viewModel::toggle)
        binding.forwardList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = targetAdapter
            itemAnimator = null // no flicker when a row is ticked
        }
        binding.forwardSendButton.setOnClickListener { viewModel.send() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        targetAdapter.submitList(state.targets)
                        render(state)
                    }
                }
                launch { viewModel.events.collect(::handleEvent) }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }
    }

    private fun render(state: ForwardUiState) {
        binding.forwardProgress.isVisible = state.isLoading || state.isSending

        binding.forwardEmptyText.isVisible = !state.isLoading && state.targets.isEmpty()
        binding.forwardEmptyText.text =
            if (state.loadFailed) "Couldn't load your chats" else "No conversations yet"

        binding.forwardSendButton.isEnabled = state.selectedCount > 0 && !state.isSending
        binding.forwardSendButton.text = when {
            state.isSending -> "Sending..."
            state.selectedCount > 0 -> "Send (${state.selectedCount})"
            else -> "Send"
        }

        // Closing the sheet cancels the sends, so block that while they run.
        isCancelable = !state.isSending
    }

    private fun handleEvent(event: ForwardEvent) {
        when (event) {
            is ForwardEvent.AllSent -> {
                showToast(if (event.count == 1) "Message forwarded" else "Forwarded to ${event.count} people")
                dismiss()
            }

            is ForwardEvent.SomeFailed ->
                showToast("${event.failedCount} not sent. Tap Send to try again.")
        }
    }

    private fun showToast(text: String) {
        Toast.makeText(requireContext(), text, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        binding.forwardList.adapter = null
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val TAG = "ForwardBottomSheet"

        // ForwardViewModel reads these through SavedStateHandle.
        const val ARG_TEXT = "forward_text"
        const val ARG_MEDIA_URLS = "forward_media_urls"
        const val ARG_MEDIA_TYPES = "forward_media_types"

        fun newInstance(message: Message) = ForwardBottomSheet().apply {
            arguments = Bundle().apply {
                putString(ARG_TEXT, message.text)
                putStringArrayList(ARG_MEDIA_URLS, ArrayList(message.mediaItems.map { it.url }))
                putStringArrayList(ARG_MEDIA_TYPES, ArrayList(message.mediaItems.map { it.type.name }))
            }
        }
    }
}