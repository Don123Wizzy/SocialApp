package com.example.socialapp.feature_socialApp.feature_settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.ThemeMode
import com.example.socialapp.feature_socialApp.feature_settings.domain.use_case.GetThemeModeUseCase
import com.example.socialapp.feature_socialApp.feature_settings.domain.use_case.ObserveNotificationSettingsUseCase
import com.example.socialapp.feature_socialApp.feature_settings.domain.use_case.SetNotificationEnabledUseCase
import com.example.socialapp.feature_socialApp.feature_settings.domain.use_case.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsScreenViewModel @Inject constructor(
    private val observeNotificationSettingsUseCase: ObserveNotificationSettingsUseCase,
    private val setNotificationEnabledUseCase: SetNotificationEnabledUseCase,
    private val getThemeModeUseCase: GetThemeModeUseCase,
    private val setThemeModeUseCase: SetThemeModeUseCase
) : ViewModel() {

    // The theme is stored on the phone, so it's known immediately
    private val _uiState = MutableStateFlow(SettingsScreenState(themeMode = getThemeModeUseCase()))
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<SettingsUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        observeNotificationSettings()
    }

    fun onEvents(event: SettingsScreenEvent) {
        when (event) {
            is SettingsScreenEvent.NotificationToggled -> onNotificationToggled(event.type, event.enabled)
            is SettingsScreenEvent.ThemeSelected -> onThemeSelected(event.mode)
        }
    }

    // Keeps the switches in sync with Firestore: every saved change arrives here
    private fun observeNotificationSettings() {
        viewModelScope.launch {
            observeNotificationSettingsUseCase()
                .catch { sendEvent(SettingsUiEvent.ShowLoadError) }
                .collect { settings ->
                    _uiState.update { it.copy(notifications = settings, notificationsLoaded = true) }
                }
        }
    }

    // Saves one switch. We do NOT change the state here: the new value comes back through
    // the listener above, so the screen only ever shows what is really saved.
    private fun onNotificationToggled(type: NotificationType, enabled: Boolean) {
        viewModelScope.launch {
            setNotificationEnabledUseCase(type, enabled)
                .onFailure { sendEvent(SettingsUiEvent.ShowSaveError) }
        }
    }

    // Remembers the choice on the phone, then asks the screen to apply it
    private fun onThemeSelected(mode: ThemeMode) {
        if (mode == _uiState.value.themeMode) return   // same choice: nothing to do
        setThemeModeUseCase(mode)
        _uiState.update { it.copy(themeMode = mode) }
        sendEvent(SettingsUiEvent.ApplyTheme(mode))
    }

    private fun sendEvent(event: SettingsUiEvent) {
        viewModelScope.launch { _events.send(event) }
    }
}