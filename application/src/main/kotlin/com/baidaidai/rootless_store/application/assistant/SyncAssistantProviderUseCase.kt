package com.baidaidai.rootless_store.application.assistant

import com.baidaidai.rootless_store.data.setting.repository.SettingPreferencesRepositoryImpl
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProvider
import javax.inject.Inject

class SyncAssistantProviderUseCase @Inject constructor(
    private val settingRepositoryImpl: SettingPreferencesRepositoryImpl
) {
    operator fun invoke(
        assistantProvider: AssistantProvider
    ) {

        settingRepositoryImpl.syncAssistantProvider(
            provider = assistantProvider
        )

    }
}
