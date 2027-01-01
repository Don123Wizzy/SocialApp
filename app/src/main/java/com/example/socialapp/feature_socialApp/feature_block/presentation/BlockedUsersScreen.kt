package com.example.socialapp.feature_socialApp.feature_block.presentation

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.R
import com.example.socialapp.databinding.BlockedUsersScreenBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class BlockedUsersScreen : AppCompatActivity() {

    private lateinit var binding: BlockedUsersScreenBinding
    private val viewModel: BlockedUsersViewModel by viewModels()
    private val adapter = BlockedUsersAdapter(onUnblockClick = { viewModel.unblock(it) })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = BlockedUsersScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(view.paddingLeft, bars.top, view.paddingRight, bars.bottom)
            insets
        }

        binding.btnBlockedBack.setOnClickListener { finish() }
        binding.rvBlockedUsers.adapter = adapter

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { render(it) } }
                launch {
                    viewModel.unblockFailed.collect {
                        Toast.makeText(
                            this@BlockedUsersScreen, R.string.block_failed, Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    private fun render(state: BlockedUsersState) {
        binding.blockedProgress.isVisible = state.isLoading
        adapter.submitList(state.users.map { BlockedUserRow(it, it.userId in state.unblockingIds) })

        binding.tvBlockedMessage.isVisible = state.loadFailed || (!state.isLoading && state.users.isEmpty())
        binding.tvBlockedMessage.setText(
            if (state.loadFailed) R.string.blocked_load_failed else R.string.blocked_empty
        )
    }
}