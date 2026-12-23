package com.baidaidai.rootless_store.ui.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baidaidai.rootless_store.application.assistant.ObserveAssistantSelectionUseCase
import com.baidaidai.rootless_store.application.assistant.SyncAssistantProviderConfigUseCase
import com.baidaidai.rootless_store.application.assistant.SyncAssistantProviderUseCase
import com.baidaidai.rootless_store.application.setting.EnableDeveloperOptionsUseCase
import com.baidaidai.rootless_store.application.setting.ObserveSettingScreenPreferencesUseCase
import com.baidaidai.rootless_store.application.setting.SetAutoUpdateEnabledUseCase
import com.baidaidai.rootless_store.application.setting.SetDotProtectedConnectionEnabledUseCase
import com.baidaidai.rootless_store.application.setting.SetInsecureConnectionAllowedUseCase
import com.baidaidai.rootless_store.application.setting.SetPluginStatusNotificationEnabledUseCase
import com.baidaidai.rootless_store.application.setting.SetThirdPartyNotificationPushEnabledUseCase
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProvider
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProviderConfig
import com.baidaidai.rootless_store.domain.setting.model.SettingScreenPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RootlessStoreSettingScreenUiState(
    val isAboutDialogVisible: Boolean = false,
    val isMenuExpanded: Boolean = false,
    val isApiKeyFocused: Boolean = false,
    val isApiKeyVisible: Boolean = false
)

@HiltViewModel
class RootlessStoreSettingScreenViewModel @Inject constructor(
    observeSettingScreenPreferencesUseCase: ObserveSettingScreenPreferencesUseCase,
    private val setPluginStatusNotificationEnabledUseCase: SetPluginStatusNotificationEnabledUseCase,
    private val setThirdPartyNotificationPushEnabledUseCase: SetThirdPartyNotificationPushEnabledUseCase,
    private val setInsecureConnectionAllowedUseCase: SetInsecureConnectionAllowedUseCase,
    private val setDotProtectedConnectionEnabledUseCase: SetDotProtectedConnectionEnabledUseCase,
    private val setAutoUpdateEnabledUseCase: SetAutoUpdateEnabledUseCase,
    private val enableDeveloperOptionsUseCase: EnableDeveloperOptionsUseCase,
    private val syncAssistantProviderUseCase: SyncAssistantProviderUseCase,
    observeAssistantSelectionUseCase: ObserveAssistantSelectionUseCase,
    private val syncAssistantProviderConfigUseCase: SyncAssistantProviderConfigUseCase
) : ViewModel() {

    private var developerOptionsTapCount = 0

    // 状态
    private val _settingScreenUiState = MutableStateFlow(RootlessStoreSettingScreenUiState())
    val settingScreenUiState = _settingScreenUiState.asStateFlow()

    val assistantProviderConfig: StateFlow<AssistantProviderConfig?> = observeAssistantSelectionUseCase().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(
            stopTimeoutMillis = 0,
            replayExpirationMillis = 0
        ),
        initialValue = null
    )

    val settingScreenPreferences: StateFlow<SettingScreenPreferences> =
        observeSettingScreenPreferencesUseCase().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(1_000),
            initialValue = SettingScreenPreferences()
        )

    // 提供商
    fun syncAssistantProvider(
        provider: AssistantProvider
    ) {

        resetAssistantInteractionState()
        syncAssistantProviderUseCase(
            assistantProvider = provider
        )

    }

    fun syncMenuExpanded(
        isExpanded: Boolean
    ) {

        _settingScreenUiState.update { state -> state.copy(isMenuExpanded = isExpanded) }

    }

    // 提供商配置
    fun syncAssistantProviderConfig(
        assistantProvider: AssistantProvider,
        apiKey: String,
        endpoint: String?,
        modelName: String?,
        onComplete: () -> Unit = {}
    ) {

        viewModelScope.launch {
            syncAssistantProviderConfigUseCase(
                assistantProvider = assistantProvider,
                apiKey = apiKey,
                endpoint = endpoint,
                modelName = modelName
            )
            onComplete()
        }

    }

    fun syncApiKeyFocused(
        isFocused: Boolean
    ) {

        _settingScreenUiState.update { state -> state.copy(isApiKeyFocused = isFocused) }

    }

    fun syncApiKeyVisible(
        isVisible: Boolean
    ) {

        _settingScreenUiState.update { state -> state.copy(isApiKeyVisible = isVisible) }

    }

    fun resetAssistantInteractionState() {

        _settingScreenUiState.update { state ->
            state.copy(
                isMenuExpanded = false,
                isApiKeyFocused = false,
                isApiKeyVisible = false
            )
        }

    }

    fun showAboutDialog() {
        _settingScreenUiState.update { uiState ->
            uiState.copy(isAboutDialogVisible = true)
        }
    }

    fun dismissAboutDialog() {
        _settingScreenUiState.update { uiState ->
            uiState.copy(isAboutDialogVisible = false)
        }
    }

    fun onAboutVersionClicked(): Int {
        if (settingScreenPreferences.value.isDeveloperOptionsEnabled ||
            developerOptionsTapCount >= 6
        ) {
            return 0
        }

        developerOptionsTapCount++
        val remainingTaps = 6 - developerOptionsTapCount
        if (remainingTaps == 0) {
            viewModelScope.launch {
                enableDeveloperOptionsUseCase()
            }
        }
        return remainingTaps
    }

    fun setPluginStatusNotificationEnabled(isEnabled: Boolean) {
        viewModelScope.launch {
            setPluginStatusNotificationEnabledUseCase(isEnabled)
        }
    }

    fun setThirdPartyNotificationPushEnabled(isEnabled: Boolean) {
        viewModelScope.launch {
            setThirdPartyNotificationPushEnabledUseCase(isEnabled)
        }
    }

    fun setInsecureConnectionAllowed(isAllowed: Boolean) {
        viewModelScope.launch {
            setInsecureConnectionAllowedUseCase(isAllowed)
        }
    }

    fun setDotProtectedConnectionEnabled(isEnabled: Boolean) {
        viewModelScope.launch {
            setDotProtectedConnectionEnabledUseCase(isEnabled)
        }
    }

    fun setAutoUpdateEnabled(isEnabled: Boolean) {
        viewModelScope.launch {
            setAutoUpdateEnabledUseCase(isEnabled)
        }
    }
}
