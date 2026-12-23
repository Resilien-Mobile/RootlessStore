package com.baidaidai.rootless_store.application.assistant

import com.baidaidai.rootless_store.data.assistant.repository.AssistantProvidersRepositoryImpl
import com.baidaidai.rootless_store.data.setting.repository.SettingPreferencesRepositoryImpl
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProviderConfig
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest

class ObserveAssistantSelectionUseCase @Inject constructor(
    private val assistantProvidersRepositoryImpl: AssistantProvidersRepositoryImpl,
    private val settingRepositoryImpl: SettingPreferencesRepositoryImpl
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<AssistantProviderConfig> {

        return settingRepositoryImpl
            .observeAssistantProvider()
            .mapLatest { assistantProvider ->
                requireNotNull(
                    value = assistantProvidersRepositoryImpl.getAssistantProviderConfig(
                        assistantProvider = assistantProvider
                    )
                )
            }

    }
}
