package com.example.socialapp.feature_socialApp.feature_settings.presentation

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isGone
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.R
import com.example.socialapp.databinding.SettingsScreenBinding
import com.example.socialapp.databinding.SettingsSwitchRowBinding
import com.example.socialapp.feature_socialApp.config.TermsConfig
import com.example.socialapp.feature_socialApp.feature_block.presentation.BlockedUsersScreen
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.ThemeMode
import com.example.socialapp.feature_socialApp.feature_terms.presentation.TermsScreen
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SettingsScreen : AppCompatActivity() {

    private lateinit var binding: SettingsScreenBinding
    private val viewModel: SettingsScreenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = SettingsScreenBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        // Keep content clear of the status bar and the navigation bar
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(view.paddingLeft, bars.top, view.paddingRight, bars.bottom)
            insets
        }
        supportActionBar?.hide()

        setUpRows()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { render(it) } }
                launch { viewModel.events.collect { handleUiEvent(it) } }
            }
        }
    }

    // Fills in the parts of each row that never change: icon, title, subtitle, clicks
    private fun setUpRows() {
        fillSwitchRow(binding.rowFollows, R.drawable.ic_settings_follow,
            R.string.settings_follows_title, R.string.settings_follows_subtitle)
        fillSwitchRow(binding.rowLikes, R.drawable.ic_settings_like,
            R.string.settings_likes_title, R.string.settings_likes_subtitle)
        fillSwitchRow(binding.rowComments, R.drawable.ic_settings_comment,
            R.string.settings_comments_title, R.string.settings_comments_subtitle)

        binding.rowTheme.ivRowIcon.setImageResource(R.drawable.ic_settings_theme)
        binding.rowTheme.tvRowTitle.setText(R.string.settings_appearance)
        binding.rowTheme.root.setOnClickListener {
            showThemeDialog(viewModel.uiState.value.themeMode)
        }
        binding.rowBlocked.ivRowIcon.setImageResource(R.drawable.ic_settings_block)
        binding.rowBlocked.tvRowTitle.setText(R.string.blocked_people)
        binding.rowBlocked.tvRowValue.isGone = true
        binding.rowBlocked.root.setOnClickListener {
            startActivity(Intent(this, BlockedUsersScreen::class.java))
        }

        // The "danger" row: red icon and title so it can't be mistaken for a normal setting
        val danger = MaterialColors.getColor(binding.root, com.google.android.material.R.attr.colorError)
        binding.rowDeleteAccount.ivRowIcon.setImageResource(R.drawable.ic_settings_delete)
        binding.rowDeleteAccount.ivRowIcon.imageTintList = ColorStateList.valueOf(danger)
        binding.rowDeleteAccount.tvRowTitle.setText(R.string.settings_delete_account)
        binding.rowDeleteAccount.tvRowTitle.setTextColor(danger)
        binding.rowDeleteAccount.tvRowValue.isGone = true   // this row has no "current value"
        binding.rowDeleteAccount.root.setOnClickListener {
            startActivity(DeleteAccountScreen.createIntent(this, resume = false))
        }
        binding.rowTerms.ivRowIcon.setImageResource(R.drawable.ic_settings_document)
        binding.rowTerms.tvRowTitle.setText(R.string.settings_terms)
        binding.rowTerms.tvRowValue.isGone = true
        binding.rowTerms.root.setOnClickListener { TermsScreen.openPage(this, TermsConfig.TERMS_URL) }

        binding.rowPrivacy.ivRowIcon.setImageResource(R.drawable.ic_settings_document)
        binding.rowPrivacy.tvRowTitle.setText(R.string.settings_privacy)
        binding.rowPrivacy.tvRowValue.isGone = true
        binding.rowPrivacy.root.setOnClickListener { TermsScreen.openPage(this, TermsConfig.PRIVACY_URL) }
    }

    private fun fillSwitchRow(row: SettingsSwitchRowBinding, icon: Int, title: Int, subtitle: Int) {
        row.ivRowIcon.setImageResource(icon)
        row.tvRowTitle.setText(title)
        row.tvRowSubtitle.setText(subtitle)
        // Tapping anywhere on the row flips the switch (the switch's listener does the rest)
        row.root.setOnClickListener { row.rowSwitch.toggle() }
    }

    // Draws the current state. Runs every time the state changes.
    private fun render(state: SettingsScreenState) {
        val loaded = state.notificationsLoaded
        showSwitch(NotificationType.FOLLOW, binding.rowFollows, state.notifications.follows, loaded)
        showSwitch(NotificationType.LIKE, binding.rowLikes, state.notifications.likes, loaded)
        showSwitch(NotificationType.COMMENT, binding.rowComments, state.notifications.comments, loaded)

        binding.rowTheme.tvRowValue.setText(
            when (state.themeMode) {
                ThemeMode.SYSTEM -> R.string.settings_theme_system
                ThemeMode.LIGHT -> R.string.settings_theme_light
                ThemeMode.DARK -> R.string.settings_theme_dark
            }
        )
    }

    // Sets a switch to the saved value WITHOUT counting it as a user tap.
    // We remove the listener first, because setting isChecked would otherwise
    // trigger it and send a pointless "toggled" event.
    private fun showSwitch(
        type: NotificationType,
        row: SettingsSwitchRowBinding,
        checked: Boolean,
        enabled: Boolean
    ) {
        row.rowSwitch.setOnCheckedChangeListener(null)
        row.rowSwitch.isChecked = checked
        row.rowSwitch.isEnabled = enabled
        row.root.isEnabled = enabled
        row.rowSwitch.setOnCheckedChangeListener { _, isChecked ->
            viewModel.onEvents(SettingsScreenEvent.NotificationToggled(type, isChecked))
        }
    }

    // Radio-button list: the current theme is pre-selected so the choice is visible
    private fun showThemeDialog(current: ThemeMode) {
        val labels = arrayOf(
            getString(R.string.settings_theme_system),
            getString(R.string.settings_theme_light),
            getString(R.string.settings_theme_dark)
        )
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_appearance)
            .setSingleChoiceItems(labels, current.ordinal) { dialog, which ->
                viewModel.onEvents(SettingsScreenEvent.ThemeSelected(ThemeMode.values()[which]))
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun handleUiEvent(event: SettingsUiEvent) {
        when (event) {
            // Android restarts open screens itself when the theme actually changes
            is SettingsUiEvent.ApplyTheme -> ThemeApplier.apply(event.mode)
            SettingsUiEvent.ShowSaveError ->
                Snackbar.make(binding.root, R.string.settings_save_failed, Snackbar.LENGTH_LONG).show()
            SettingsUiEvent.ShowLoadError ->
                Snackbar.make(binding.root, R.string.settings_load_failed, Snackbar.LENGTH_LONG).show()
        }
    }
}