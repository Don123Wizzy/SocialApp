package com.example.socialapp.feature_socialApp.feature_report.presentation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.R
import com.example.socialapp.databinding.ReportUserSheetBinding
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportReason
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportType
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.radiobutton.MaterialRadioButton
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ReportUserSheet : BottomSheetDialogFragment() {

    private var _binding: ReportUserSheetBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReportUserViewModel by viewModels()

    override fun getTheme() = R.style.LinkedInBottomSheetTheme

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = ReportUserSheetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val name = arguments?.getString(ARG_USER_NAME).orEmpty()

        binding.tvReportUserTitle.text = getString(R.string.user_report_title, name)
        binding.cbAlsoBlock.text = getString(R.string.user_report_also_block, name)
        binding.cbAlsoBlock.isVisible = arguments?.getBoolean(ARG_CAN_BLOCK) ?: true

        // One radio button per reason. The id is the reason's position + 1.
        ReportReason.values().forEach { reason ->
            binding.rgReasons.addView(
                MaterialRadioButton(requireContext()).apply {
                    id = reason.ordinal + 1
                    setText(labelOf(reason))
                }
            )
        }
        binding.rgReasons.setOnCheckedChangeListener { _, checkedId ->
            ReportReason.values().getOrNull(checkedId - 1)?.let { viewModel.selectReason(it) }
        }
        binding.etReportDetails.addTextChangedListener { viewModel.changeDetails(it.toString()) }
        binding.cbAlsoBlock.setOnCheckedChangeListener { _, checked -> viewModel.setAlsoBlock(checked) }
        binding.btnSendUserReport.setOnClickListener { viewModel.send() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { render(it) } }
                launch { viewModel.results.collect { showResult(it) } }
            }
        }
    }

    private fun render(state: ReportUserState) {
        isCancelable = !state.isSending
        binding.userReportProgress.isVisible = state.isSending
        binding.btnSendUserReport.isEnabled = state.reason != null && !state.isSending
        binding.btnSendUserReport.text =
            if (state.isSending) "" else getString(R.string.user_report_send)
    }

    private fun showResult(result: ReportUserResult) {
        val message = when (result) {
            ReportUserResult.Sent -> R.string.user_report_sent
            ReportUserResult.SentButNotBlocked -> R.string.user_report_sent_not_blocked
            ReportUserResult.Failed -> R.string.user_report_failed
        }
        Toast.makeText(requireContext().applicationContext, message, Toast.LENGTH_LONG).show()
        // After a failure the form stays open, so nothing has to be typed again
        if (result != ReportUserResult.Failed) dismiss()
    }

    private fun labelOf(reason: ReportReason): Int = when (reason) {
        ReportReason.SPAM -> R.string.reason_spam
        ReportReason.HARASSMENT -> R.string.reason_harassment
        ReportReason.HATE -> R.string.reason_hate
        ReportReason.NUDITY -> R.string.reason_nudity
        ReportReason.VIOLENCE -> R.string.reason_violence
        ReportReason.CHILD_SAFETY -> R.string.reason_child_safety
        ReportReason.SCAM -> R.string.reason_scam
        ReportReason.FAKE_ACCOUNT -> R.string.reason_fake_account
        ReportReason.OTHER -> R.string.reason_other
    }

    // Open at full height, so the Send button isn't hidden
    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "ReportUserSheet"
        const val ARG_TYPE = "type"
        const val ARG_USER_ID = "userId"
        const val ARG_USER_NAME = "userName"
        const val ARG_POST_ID = "postId"
        const val ARG_COMMENT_ID = "commentId"
        const val ARG_PARENT_ID = "parentId"
        const val ARG_CAN_BLOCK = "canBlock"

        fun newInstance(
            type: ReportType,
            userId: String,
            userName: String,
            postId: String? = null,
            commentId: String? = null,
            parentId: String? = null,
            canBlock: Boolean = true          // false when this person is already blocked
        ) = ReportUserSheet().apply {
            arguments = bundleOf(
                ARG_TYPE to type.name,
                ARG_USER_ID to userId,
                ARG_USER_NAME to userName,
                ARG_POST_ID to postId,
                ARG_COMMENT_ID to commentId,
                ARG_PARENT_ID to parentId,
                ARG_CAN_BLOCK to canBlock
            )
        }
    }
}