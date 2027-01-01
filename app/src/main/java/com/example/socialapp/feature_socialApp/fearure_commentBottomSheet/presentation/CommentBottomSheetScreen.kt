package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.PopupMenu
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.socialapp.R
import com.example.socialapp.adapters.CommentFeedAdapter
import com.example.socialapp.databinding.BottomSheetCommentFragmentBinding
import com.example.socialapp.databinding.DialogEditCommentBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentFailure
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentRules
import com.example.socialapp.feature_socialApp.feature_UserProfile.presentation.UserProfileScreen
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.OtherUserProfileScreen
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportType
import com.example.socialapp.feature_socialApp.feature_report.presentation.ReportUserSheet
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlin.getValue

@AndroidEntryPoint
class CommentBottomSheetScreen : BottomSheetDialogFragment() {
    private var _binding: BottomSheetCommentFragmentBinding? = null
    private val binding get() = _binding!!
    private val viewModel : CommentBottomSheetViewModel by viewModels()

    // Comment to scroll to and flash (from a notification). Cleared once it has been found.
    private var commentIdToHighlight: String? = null

    private lateinit var documentId : String

    private var sheetCoordinator: View? = null
    private var sheetLayoutListener: View.OnLayoutChangeListener? = null

    // The reply the user was last shown. The keyboard comes up only when a NEW reply starts.
    private var shownReplyTarget: ReplyTarget? = null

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

        val commentFeedAdapter = CommentFeedAdapter(
            onProfileClick = { userId -> viewModel.onEvent(CommentBottomSheetEvents.ProfileClicked(userId)) },
            onLikeClick = { comment ->
                comment.commentId?.let { viewModel.onEvent(CommentBottomSheetEvents.LikeClicked(it, comment.parentId)) }
            },
            onMoreClick = { comment, anchor -> showCommentMenu(comment, anchor) },
            onReplyClick = { comment ->
                comment.commentId?.let { viewModel.onEvent(CommentBottomSheetEvents.ReplyClicked(it)) }
            },
            onToggleClick = { toggle ->
                viewModel.onEvent(
                    // "View more" fetches the next page. The other two open or close the replies.
                    if (toggle.mode == RepliesToggleMode.ShowMore) CommentBottomSheetEvents.MoreReplies(toggle.parentId)
                    else CommentBottomSheetEvents.ToggleReplies(toggle.parentId)
                )
            }
        )
        binding.rcCommentsRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.rcCommentsRecyclerView.adapter = commentFeedAdapter

        documentId = arguments?.getString(NavigationArgs.DOCUMENT_ID) ?: error("DocumentId is required")

        // Only on a fresh open, so rotating the phone doesn't flash it again
        if (savedInstanceState == null) {
            commentIdToHighlight = arguments?.getString(NavigationArgs.COMMENT_ID)
        }

        binding.btnSendComment.setOnClickListener {

            viewModel.onEvent(CommentBottomSheetEvents.SendComment(documentId))
        }

        binding.etUserComment.addTextChangedListener{ commentText ->
            viewModel.onEvent(CommentBottomSheetEvents.MakeComment(commentText.toString()))
        }

        viewModel.onEvent(
            CommentBottomSheetEvents.LoadComment(documentId)
        )
        binding.btnCancelReply.setOnClickListener { viewModel.onEvent(CommentBottomSheetEvents.CancelReply) }

        // After a rotation the reply is already showing: don't pop the keyboard up again
        if (savedInstanceState != null) shownReplyTarget = viewModel.uiState.value.replyTarget





        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        if (binding.etUserComment.text.toString() != state.commentText){
                            binding.etUserComment.setText(state.commentText)
                        }
                        binding.btnSendComment.isEnabled = state.commentText.isNotEmpty()
                        renderReplyBar(state.replyTarget)
                    }

                }
                launch {
                    viewModel.uiState.collect { state ->
                        // The callback runs after the list is actually displayed
                        commentFeedAdapter.submitList(state.items) {
                            highlightPendingComment(state.items, commentFeedAdapter)
                        }
                    }
                }
                launch {
                    viewModel.oneTimeEvents.collect { event ->
                        when (event) {
                            is CommentBottomSheetEvents.OneTimeEvents.OpenProfile -> {
                                val intent = if (event.isOwnProfile) {
                                    Intent(
                                        requireContext(),
                                        UserProfileScreen::class.java
                                    )     // my own profile
                                } else {
                                    Intent(requireContext(), OtherUserProfileScreen::class.java)
                                        .putExtra(NavigationArgs.OTHER_USER_ID, event.userId)
                                }
                                startActivity(intent)   // the sheet stays open underneath
                            }
                            is CommentBottomSheetEvents.OneTimeEvents.ShowMessage -> {
                                val message = when (event.failure) {
                                    CommentFailure.CommentUnavailable -> R.string.comment_error_unavailable
                                    CommentFailure.NotAllowed -> R.string.comment_error_not_allowed
                                    CommentFailure.EditQueued -> R.string.comment_error_edit_queued
                                    CommentFailure.EmptyText, CommentFailure.TooLong -> R.string.comment_error_text
                                    CommentFailure.SendFailed -> R.string.comment_error_send_failed
                                    CommentFailure.NetworkIssue -> R.string.comment_error_network
                                    else -> R.string.comment_error_generic
                                }
                                showSheetMessage(message)
                            }
                            else -> Unit
                        }
                    }
                }
            }

        }








    }

    // Shows a message INSIDE the sheet: drawn above the sheet itself, and sitting just above the comment box
    private fun showSheetMessage(@StringRes message: Int) {
        val snackbar = Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG)
            .setAnchorView(binding.etUserComment)
        // The sheet has an elevation of 16dp. A higher number draws the message on top of it.
        snackbar.view.elevation = 24f * resources.displayMetrics.density
        snackbar.show()
    }

    override fun onStart() {
        super.onStart()
        val bottomSheetDialog = dialog as? BottomSheetDialog ?: return
        val sheet = bottomSheetDialog.findViewById<View>(
            com.google.android.material.R.id.design_bottom_sheet
        ) ?: return
        val coordinator = sheet.parent as? View ?: return   // the dialog's container: as tall as the window

        // 1. Shrink the window for the keyboard. Never slide it.
        bottomSheetDialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        // 2. The gap above the sheet. This is what "90% of the screen" meant.
        val topGap = (resources.displayMetrics.heightPixels * 0.10f).toInt()

        // First frame: exactly as before, so the sheet doesn't flash at a different size
        sheet.layoutParams.height = resources.displayMetrics.heightPixels - topGap

        // 3. From now on the sheet is "the space the window has left, minus the gap".
        //    The keyboard shrinks the window, so the sheet's bottom follows the keyboard and its TOP STAYS PUT.
        fun fitSheet() {
            val wanted = coordinator.height - topGap
            if (wanted > 0 && sheet.layoutParams.height != wanted) {
                sheet.layoutParams.height = wanted
                sheet.requestLayout()
            }
        }
        val listener = View.OnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top != oldBottom - oldTop) fitSheet()      // only when the window's height changed
        }
        coordinator.addOnLayoutChangeListener(listener)
        sheetCoordinator = coordinator
        sheetLayoutListener = listener
        fitSheet()

        bottomSheetDialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
    }


    override fun onStop() {
        // Remove the listener, so a second onStart doesn't stack up a second one
        sheetLayoutListener?.let { sheetCoordinator?.removeOnLayoutChangeListener(it) }
        sheetLayoutListener = null
        sheetCoordinator = null
        super.onStop()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null

    }

    // Scrolls to the pending comment and asks the adapter to flash it.
    // If it isn't in the list yet (or was deleted), do nothing and retry on the next update.
    private fun highlightPendingComment(items: List<CommentListItem>, adapter: CommentFeedAdapter) {
        val id = commentIdToHighlight ?: return
        if (_binding == null) return
        val position = items.indexOfFirst { it is CommentListItem.Comment && it.comment.commentId == id }
        if (position == -1) return

        commentIdToHighlight = null                       // highlight only once
        adapter.highlightedCommentId = id
        binding.rcCommentsRecyclerView.scrollToPosition(position)
        adapter.notifyItemChanged(position)               // re-bind in case the row is already visible
    }

    // Shows or hides the "Replying to…" bar, and changes the hint of the comment box
    private fun renderReplyBar(target: ReplyTarget?) {
        binding.replyBar.isVisible = target != null
        binding.etUserComment.hint = getString(
            if (target != null) R.string.comment_reply_hint else R.string.comment_editText_hint
        )
        if (target != null) binding.tvReplyingTo.text = getString(R.string.comment_replying_to, target.replyToName)

        // A NEW reply was just chosen: put the cursor in the box and bring the keyboard up
        if (target != null && target != shownReplyTarget) {
            binding.etUserComment.requestFocus()
            requireContext().getSystemService(InputMethodManager::class.java)
                ?.showSoftInput(binding.etUserComment, InputMethodManager.SHOW_IMPLICIT)
        }
        shownReplyTarget = target
    }

    // "⋮": Edit and Delete on my own comments, Report and Block on everyone else's
    private fun showCommentMenu(comment: CommentModel, anchor: View) {
        PopupMenu(requireContext(), anchor).apply {
            inflate(if (comment.ownedByMe) R.menu.menu_comment_actions else R.menu.menu_other_user_actions)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.menu_comment_edit -> { showEditDialog(comment); true }
                    R.id.menu_comment_delete -> { showDeleteDialog(comment); true }
                    R.id.menu_report -> { reportComment(comment); true }
                    R.id.menu_block -> { confirmBlock(comment); true }
                    else -> false
                }
            }
            show()
        }
    }

    private fun reportComment(comment: CommentModel) {
        val userId = comment.userId ?: return
        ReportUserSheet.newInstance(
            type = ReportType.COMMENT,
            userId = userId,
            userName = comment.name.orEmpty(),
            postId = documentId,
            commentId = comment.commentId,
            parentId = comment.parentId
        ).show(childFragmentManager, ReportUserSheet.TAG)
    }

    private fun confirmBlock(comment: CommentModel) {
        val userId = comment.userId ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.block_title, comment.name.orEmpty()))
            .setMessage(R.string.block_message)
            .setPositiveButton(R.string.block_user) { _, _ ->
                viewModel.onEvent(CommentBottomSheetEvents.BlockUser(userId))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
    private fun showEditDialog(comment: CommentModel) {
        val commentId = comment.commentId ?: return
        val original = CommentRules.normalize(comment.commentText.orEmpty())
        val form = DialogEditCommentBinding.inflate(layoutInflater)
        form.tilEditComment.counterMaxLength = CommentRules.MAX_LENGTH
        form.etEditComment.setText(original)
        form.etEditComment.setSelection(original.length)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.comment_edit_title)
            .setView(form.root)
            .setPositiveButton(R.string.comment_save, null)   // the real click is set below, so we control when it closes
            .setNegativeButton(android.R.string.cancel, null)
            .create()

        dialog.setOnShowListener {
            val save = dialog.getButton(AlertDialog.BUTTON_POSITIVE)

            // Save works only for a real change: not empty, not too long, not the same text
            fun refresh() {
                val text = CommentRules.normalize(form.etEditComment.text.toString())
                save.isEnabled = text.isNotEmpty() && text.length <= CommentRules.MAX_LENGTH && text != original
            }
            refresh()
            form.etEditComment.addTextChangedListener { refresh() }

            save.setOnClickListener {
                viewModel.onEvent(CommentBottomSheetEvents.EditComment(commentId, form.etEditComment.text.toString(), comment.parentId))
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showDeleteDialog(comment: CommentModel) {
        val commentId = comment.commentId ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.comment_delete_title)
            .setMessage(
                if (comment.parentId == null && comment.replyCount > 0) R.string.comment_delete_message_has_replies
                else R.string.comment_delete_message
            )
            .setPositiveButton(R.string.comment_delete) { _, _ ->
                viewModel.onEvent(CommentBottomSheetEvents.DeleteComment(commentId, comment.parentId))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}