package com.baidaidai.rootless_store.application.assistant

import com.baidaidai.rootless_store.data.setting.repository.SettingPreferencesRepositoryImpl
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProvider
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveAssistantProviderUseCase @Inject constructor(
    private val repository: SettingPreferencesRepositoryImpl
) {
    operator fun invoke(): Flow<AssistantProvider> = repository.observeAssistantProvider()
}
