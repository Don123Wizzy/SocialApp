package com.example.socialapp.feature_socialApp.feature_notification.presentation

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import com.example.socialapp.MainActivity
import com.example.socialapp.R
import com.example.socialapp.databinding.NotificationScreenBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.feature_notification.domain.error.NotificationError
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.OtherUserProfileScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import com.google.android.material.snackbar.Snackbar
import kotlin.jvm.java

@AndroidEntryPoint
class NotificationScreen : AppCompatActivity() {

    private lateinit var binding: NotificationScreenBinding
    private val viewModel: NotificationScreenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = NotificationScreenBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(view.paddingLeft, systemBars.top, view.paddingRight, view.paddingBottom)
            insets
        }
        supportActionBar?.hide()

        val notificationAdapter = NotificationAdapter(
            onNotificationClick = { item ->
                viewModel.onEvents(NotificationScreenEvent.NotificationClicked(item))
            }
        )
        binding.RcNotification.adapter = notificationAdapter

        ItemTouchHelper(
            SwipeToDeleteCallback { position ->
                val item = notificationAdapter.currentList.getOrNull(position)
                    ?: return@SwipeToDeleteCallback
                viewModel.onEvents(NotificationScreenEvent.NotificationSwiped(item.id))
            }
        ).attachToRecyclerView(binding.RcNotification)

        binding.errorActionButton.setOnClickListener {
            viewModel.onEvents(NotificationScreenEvent.Retry)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state -> render(state, notificationAdapter) }
                }
                launch {
                    viewModel.events.collect { event -> handleUiEvent(event) }
                }
            }
        }
    }

    private fun render(state: NotificationScreenState, adapter: NotificationAdapter) {
        val hasError = state.notificationError !is NotificationError.None

        binding.notificationProgressBar.isVisible = state.isLoading
        binding.notificationEmptyState.isVisible = state.isEmpty
        binding.errorLayout.isVisible = hasError
        binding.RcNotification.isVisible = !hasError

        binding.tvNotificationTitle.text =
            if (state.unreadCount > 0) getString(R.string.notification_title_with_count, state.unreadCount)
            else getString(R.string.notification_title)


        if (!state.isLoading) adapter.submitList(state.notifications)

        when (state.notificationError) {
            NotificationError.None -> {}
            NotificationError.NetworkIssue -> {
                binding.errorTitleTextView.setText(R.string.error_network_title)
                binding.errorMessageTextView.setText(R.string.error_network_message)
                binding.errorActionButton.setText(R.string.error_try_again)
            }
            NotificationError.Unknown -> {
                binding.errorTitleTextView.setText(R.string.error_unknown_title)
                binding.errorMessageTextView.setText(R.string.error_unknown_message)
                binding.errorActionButton.setText(R.string.error_try_again)
            }
        }
    }

    private fun handleUiEvent(event: NotificationUiEvent) {
        when (event) {
            is NotificationUiEvent.ShowUndoDelete -> showUndoSnackbar(event.notificationId)
            NotificationUiEvent.ShowDeleteError -> {
                Snackbar.make(binding.root, R.string.notification_delete_failed, Snackbar.LENGTH_LONG)
                    .show()
            }
            is NotificationUiEvent.OpenProfile -> startActivity(
                Intent(this, OtherUserProfileScreen::class.java)
                    .putExtra(NavigationArgs.OTHER_USER_ID, event.userId)
            )

            // Launch MainActivity like a shared link would, and attach the comment info as extras
            is NotificationUiEvent.OpenPost -> {
                startActivity(
                    Intent(this, MainActivity::class.java).apply {
                        data = Uri.parse("https://don-wizzy-social-app.web.app/post/${event.postId}")
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP

                        // Tell Home whether to open the comment sheet (false for likes and shared links)
                        putExtra(NavigationArgs.OPEN_COMMENTS, event.openComments)

                        // Only attach commentId when there is one
                        event.commentId?.let { putExtra(NavigationArgs.COMMENT_ID, it) }
                    }
                )
            }
        }
    }

    private fun showUndoSnackbar(notificationId: String) {
        val snackbar = Snackbar.make(
            binding.root,
            R.string.notification_deleted,
            NotificationScreenViewModel.UNDO_WINDOW_MS.toInt()
        ).setAction(R.string.notification_undo) {
            viewModel.onEvents(NotificationScreenEvent.UndoDelete(notificationId))
        }

        // Material's Snackbar supports one action, so Dismiss is added next to it.
        // Dismiss only closes the Snackbar; the ViewModel's countdown keeps running.
        val undoButton = snackbar.view.findViewById<Button>(
            com.google.android.material.R.id.snackbar_action
        )
        val container = undoButton.parent as ViewGroup
        val dismissButton = Button(this, null, androidx.appcompat.R.attr.borderlessButtonStyle).apply {
            setText(R.string.notification_dismiss)
            setTextColor(undoButton.textColors)
            setOnClickListener { snackbar.dismiss() }
        }
        container.addView(dismissButton, container.indexOfChild(undoButton) + 1)

        snackbar.show()
    }


}