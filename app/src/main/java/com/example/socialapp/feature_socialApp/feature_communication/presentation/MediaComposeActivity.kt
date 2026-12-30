package com.example.socialapp.feature_socialApp.feature_communication.presentation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.widget.ViewPager2
import com.cloudinary.android.uploadwidget.utils.MediaType
import com.example.socialapp.databinding.ActivityMediaComposeBinding
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.util.MediaUtils
import kotlinx.coroutines.launch

class MediaComposeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMediaComposeBinding
    private val viewModel: MediaComposeViewModel by viewModels()
    private lateinit var mediaPreviewAdapter: MediaPreviewPagerAdapter

    /** Reopens the picker so the user can add more media. */
    private val addMoreMediaPicker = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isEmpty()) return@registerForActivityResult

        viewModel.onEvents(
            MediaComposeEvents.AddMoreMedia(
                MediaUtils.convertUrisToLocalMediaItems(this, uris)
            )
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMediaComposeBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        binding.root.applySystemBarsAndImePadding()
        supportActionBar?.hide()

        setupPreviewPager()
        setupClickListeners()
        observeUiState()

        // BUG FIX: onCreate runs again after rotation. Re-dispatching the
        // initial selection then wiped out media the user had added or deleted.
        // The ViewModel already survives rotation, so only seed it once.
        if (savedInstanceState == null) {
            val initialUris = IntentCompat.getParcelableArrayListExtra(
                intent, EXTRA_SELECTED_MEDIA_URIS, Uri::class.java
            ).orEmpty()

            viewModel.onEvents(
                MediaComposeEvents.SelectedMedia(
                    MediaUtils.convertUrisToLocalMediaItems(this, initialUris)
                )
            )
        }
    }

    // ── Setup ────────────────────────────────────────────────────────────

    private fun setupPreviewPager() {
        mediaPreviewAdapter = MediaPreviewPagerAdapter()
        binding.mediaViewPager.adapter = mediaPreviewAdapter

        binding.mediaViewPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    viewModel.onEvents(MediaComposeEvents.CurrentMediaChanged(position))
                }
            }
        )
    }

    private fun setupClickListeners() {
        binding.captionInput.addTextChangedListener {
            viewModel.onEvents(MediaComposeEvents.CaptionText(it.toString()))
        }

        binding.closeButton.setOnClickListener { finish() }

        binding.addMoreButton.setOnClickListener {
            addMoreMediaPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
            )
        }

        binding.deleteButton.setOnClickListener {
            viewModel.onEvents(MediaComposeEvents.DeleteMedia(binding.mediaViewPager.currentItem))
        }

        binding.sendButton.setOnClickListener { returnSelectionToChat() }
    }

    private fun returnSelectionToChat() {
        val state = viewModel.uiState.value
        if (state.selectedMedia.isEmpty()) return

        val result = Intent().apply {
            putParcelableArrayListExtra(
                EXTRA_SELECTED_MEDIA_URIS,
                ArrayList(state.selectedMedia.map { it.uri })
            )
            putExtra(EXTRA_CAPTION, state.caption)
        }

        setResult(RESULT_OK, result)
        finish()
    }

    // ── Rendering ────────────────────────────────────────────────────────

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: MediaComposeState) {
        val hasMedia = state.selectedMedia.isNotEmpty()
        val visibility = if (hasMedia) View.VISIBLE else View.GONE

        mediaPreviewAdapter.submitList(state.selectedMedia)

        binding.mediaCounter.visibility = visibility
        binding.deleteButtonContainer.visibility = visibility
        binding.sendButtonContainer.visibility = visibility
        binding.mediaViewPager.visibility = visibility

        if (hasMedia) {
            binding.mediaCounter.text =
                "${state.currentMediaIndex + 1}/${state.selectedMedia.size}"
        }

        if (binding.captionInput.text.toString() != state.caption) {
            binding.captionInput.setText(state.caption)
        }
    }

    // ── Contract with ChatActivity ───────────────────────────────────────

    data class Result(val uris: List<Uri>, val caption: String)

    companion object {
        private const val EXTRA_SELECTED_MEDIA_URIS = "selected_media_uris"
        private const val EXTRA_CAPTION = "media_caption"

        fun createIntent(context: Context, uris: List<Uri>): Intent =
            Intent(context, MediaComposeActivity::class.java).putParcelableArrayListExtra(
                EXTRA_SELECTED_MEDIA_URIS,
                ArrayList(uris)
            )

        /** Returns null when the user cancelled or nothing was selected. */
        fun readResult(data: Intent?): Result? {
            data ?: return null

            // IntentCompat works on every API level. The platform's typed
            // getParcelableArrayListExtra needs API 33, which forced
            // @RequiresApi(TIRAMISU) onto the whole chat screen.
            val uris = IntentCompat.getParcelableArrayListExtra(
                data, EXTRA_SELECTED_MEDIA_URIS, Uri::class.java
            ).orEmpty()

            if (uris.isEmpty()) return null

            return Result(uris, data.getStringExtra(EXTRA_CAPTION).orEmpty().trim())
        }
    }
}