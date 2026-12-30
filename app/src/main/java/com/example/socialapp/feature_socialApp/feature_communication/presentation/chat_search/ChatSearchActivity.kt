package com.example.socialapp.feature_socialApp.feature_communication.presentation.chat_search

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.socialapp.databinding.ActivityChatSearchBinding
import com.example.socialapp.databinding.ItemSearchResultBinding
import com.example.socialapp.feature_socialApp.feature_communication.presentation.applySystemBarsAndImePadding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Keep your own `package ...` line at the top, plus the imports Alt+Enter offers.

/**
 * Search screen: type, see matching messages, tap one.
 * Tapping returns the message id to ChatActivity, which scrolls to it.
 */
@AndroidEntryPoint
class ChatSearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatSearchBinding
    private val viewModel: ChatSearchViewModel by viewModels()
    private lateinit var resultAdapter: SearchResultAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatSearchBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        binding.root.applySystemBarsAndImePadding()
        supportActionBar?.hide()

        val otherUserName = intent.getStringExtra(EXTRA_OTHER_USER_NAME) ?: "Other user"

        resultAdapter = SearchResultAdapter(
            currentUserId = viewModel.currentUserId,
            otherUserName = otherUserName,
            onResultClicked = ::returnSelectedMessage
        )
        binding.searchResults.layoutManager = LinearLayoutManager(this)
        binding.searchResults.adapter = resultAdapter

        binding.searchBackButton.setOnClickListener { finish() }
        binding.searchInput.addTextChangedListener { text ->
            viewModel.onQueryChanged(text?.toString().orEmpty())
        }

        showKeyboard()
        observeState()
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    resultAdapter.submitList(state.results)

                    binding.searchEmptyText.isVisible = state.results.isEmpty()
                    binding.searchEmptyText.text =
                        if (state.query.isEmpty()) "Search for messages in this conversation"
                        else "No messages found"
                }
            }
        }
    }

    private fun showKeyboard() {
        binding.searchInput.requestFocus()
        binding.searchInput.post {
            WindowCompat.getInsetsController(window, binding.searchInput)
                .show(WindowInsetsCompat.Type.ime())
        }
    }

    private fun returnSelectedMessage(messageId: String) {
        setResult(RESULT_OK, Intent().putExtra(EXTRA_MESSAGE_ID, messageId))
        finish()
    }

    companion object {
        // Same key ChatActivity uses; the ViewModel reads it through SavedStateHandle.
        const val EXTRA_OTHER_USER_ID = "otherUserId"
        const val EXTRA_OTHER_USER_NAME = "otherUserName"
        private const val EXTRA_MESSAGE_ID = "selected_message_id"

        fun createIntent(context: Context, otherUserId: String, otherUserName: String): Intent =
            Intent(context, ChatSearchActivity::class.java)
                .putExtra(EXTRA_OTHER_USER_ID, otherUserId)
                .putExtra(EXTRA_OTHER_USER_NAME, otherUserName)

        fun readSelectedMessageId(data: Intent?): String? = data?.getStringExtra(EXTRA_MESSAGE_ID)
    }
}

private class SearchResultAdapter(
    private val currentUserId: String,
    private val otherUserName: String,
    private val onResultClicked: (messageId: String) -> Unit
) : ListAdapter<SearchResultItem, SearchResultAdapter.ResultViewHolder>(DIFF_CALLBACK) {

    inner class ResultViewHolder(
        private val binding: ItemSearchResultBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SearchResultItem) {
            val message = item.message

            binding.resultSender.text =
                if (message.senderId == currentUserId) "You" else otherUserName
            binding.resultTime.text = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                .format(Date(message.timestamp))
            binding.resultText.text = highlight(message.text, item.query)

            binding.root.setOnClickListener { onResultClicked(message.messageId) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ResultViewHolder(
        ItemSearchResultBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: ResultViewHolder, position: Int) =
        holder.bind(getItem(position))

    companion object {
        /** Paints every occurrence of the query yellow (case-insensitive). */
        private fun highlight(text: String, query: String): CharSequence {
            val spannable = SpannableString(text)
            var start = text.indexOf(query, ignoreCase = true)

            while (start >= 0) {
                spannable.setSpan(
                    BackgroundColorSpan(0x66FFEB3B),
                    start,
                    start + query.length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                start = text.indexOf(query, start + query.length, ignoreCase = true)
            }
            return spannable
        }

        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<SearchResultItem>() {
            override fun areItemsTheSame(old: SearchResultItem, new: SearchResultItem) =
                old.message.messageId == new.message.messageId

            override fun areContentsTheSame(old: SearchResultItem, new: SearchResultItem) =
                old == new
        }
    }
}